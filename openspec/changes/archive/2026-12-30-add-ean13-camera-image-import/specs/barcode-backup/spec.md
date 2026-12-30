# Spec Delta

## MODIFIED Requirements

### Requirement: 版本化 JSON 備份格式與匯出
系統 MUST 將本地資料庫中的所有條碼項目匯出為帶版本號的 JSON 檔案（維持 `schemaVersion = 1`），並包含 `exportedAtEpochMillis` 與每筆條碼的完整欄位（`id`、`title`、`code`、`iconKey`、`toneKey`、`isSelectedForWidget`、`createdAtEpochMillis`，以及可空欄位 `formatKey`）；備份檔 MUST NOT 包含外觀設定或贊助解鎖狀態。當本地尚無任何條碼時，系統 MUST 阻止匯出空備份並回報空清單錯誤。

#### Scenario: 成功匯出多筆條碼為版本化 JSON
- **WHEN** 本地資料庫存在一筆以上的發票載具或會員條碼，且使用者觸發匯出備份時
- **THEN** 系統產生包含 `schemaVersion = 1`、`exportedAtEpochMillis` 與所有條碼欄位（依建立順序或現有排序）的 UTF-8 JSON 內容，其中已鎖定格式之項目寫入對應 `formatKey`（未鎖定者為 `null`），且不包含 `ThemeMode`、`AppThemePack`、`WidgetBrandPillConfig`、`AppIcon` 或贊助解鎖狀態

#### Scenario: 本地無條碼時拒絕匯出空備份
- **WHEN** 本地資料庫中沒有任何條碼項目（筆數為 0）且使用者嘗試匯出備份時
- **THEN** 系統不寫入空白備份檔，並回傳「無可匯出條碼」之型別化錯誤提示使用者

### Requirement: 匯入 JSON 驗證與容錯回退
系統 SHALL 以 `ignoreUnknownKeys = true` 寬鬆解析匯入的 JSON 內容（包含缺乏 `formatKey` 的舊版 `schemaVersion = 1` 備份檔）。若 JSON 格式損毀或 `schemaVersion` 不等於 `1`，系統 MUST 拒絕整份匯入且不更動任何本地資料。針對格式正確的備份檔，系統 SHALL 逐筆驗證條碼標題、內容與 `formatKey`：未知 `formatKey` 回退為 `null`（自動偵測）；已知 `formatKey` 若與內容驗證不符，先丟棄 `formatKey` 改以自動偵測再驗證一次，仍不合法才略過並計數；未知的 `iconKey` 與 `toneKey` 自動回退至預設值（`BarcodeIconKey.INVOICE` / `BarcodeToneKey.YELLOW`）；空白 `id` 自動產生新 UUID；非正數的 `createdAtEpochMillis` 回退為目前時間戳記。

#### Scenario: JSON 格式損毀或版本不支援時拒絕匯入
- **WHEN** 使用者選取內容非合法 JSON、缺少必要結構或 `schemaVersion != 1` 的檔案進行匯入時
- **THEN** 系統回傳對應的型別化錯誤（格式無效或不支援的備份版本），且本地資料庫與小工具狀態維持完全不變

#### Scenario: 匯入舊版不含 formatKey 之備份檔時相容自動偵測
- **WHEN** 匯入之 `schemaVersion = 1` 備份檔內條碼項目未包含 `formatKey` 欄位（或值為 `null`）且標題與內容合法時
- **THEN** 系統正常匯入該筆條碼並將 `explicitFormat` 設為 `null`（讀取與顯示時回退至自動偵測規則）

#### Scenario: 匯入包含合法 formatKey 之條碼時還原鎖定格式
- **WHEN** 匯入項目之 `formatKey` 為支援格式（如 `"CODE_128"`、`"CODE_39"`、`"EAN_13"`）且內容通過該格式驗證時
- **THEN** 系統保留該筆條碼並將 `explicitFormat` 還原為對應的 `BarcodeFormat`（例如 13 碼純數字之 `CODE_128` 仍維持 `CODE_128`）

#### Scenario: 未知 formatKey 安全回退為自動偵測
- **WHEN** 匯入項目包含目前版本不支援的 `formatKey`（例如 `"QR_CODE"`），但其 `title` 與 `code` 可通過自動偵測格式驗證時
- **THEN** 系統保留該筆條碼並將 `explicitFormat` 設為 `null`（自動偵測），不會導致該筆略過或整份匯入失敗

#### Scenario: 已知 formatKey 與條碼內容驗證衝突時丟棄 formatKey 改用自動偵測重試
- **WHEN** 匯入項目指定已知的 `formatKey`（例如 `"EAN_13"`），但 `code` 不符合該格式規則（例如僅 10 碼數字）時
- **THEN** 系統先丟棄 `formatKey`（設為 `null`）並改以自動偵測格式重新驗證一次；若驗證通過則保留該筆條碼，否則才略過並累加 `skippedInvalidCount`

#### Scenario: 未知圖示或色票 key 自動回退預設值
- **WHEN** 匯入項目包含目前版本不存在的 `iconKey` 或 `toneKey`，但其 `title` 與 `code` 皆合法時
- **THEN** 系統保留該筆條碼資料，並分別將 `iconKey` 回退為 `BarcodeIconKey.INVOICE`、`toneKey` 回退為 `BarcodeToneKey.YELLOW`

#### Scenario: 略過無效標題或條碼字元之單筆項目
- **WHEN** 備份檔中同時包含合法條碼與標題為空、內容為空或不符合 `BarcodeValidator`（Code 39 / Code 128 / EAN-13）字元規則的項目時
- **THEN** 系統僅匯入合法項目，將不合法項目略過並計入 `skippedInvalidCount`，不會導致整份匯入失敗

#### Scenario: 空白 ID 或無效建立時間自動補齊
- **WHEN** 匯入項目的 `id` 為空白字串或 `createdAtEpochMillis <= 0` 且其餘欄位合法時
- **THEN** 系統分別自動產生新的 UUID 與填入目前 epoch 毫秒時間戳記後繼續處理該筆項目
