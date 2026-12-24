# Proposal

## Why

雖然 Kardo 目前在 `AndroidManifest.xml` 開啟了 `android:allowBackup="true"`，但在跨 Google 帳號、更換不同廠牌手機或手動清除資料重新安裝時，系統自動備份並不保證一定能還原。使用者需要一套透明、離線優先且可自行掌控的手動「匯出／匯入」備份機制，方便在換機或重裝 App 時快速還原發票載具與會員條碼。

## What Changes

- 新增版本化 JSON 條碼備份格式（`schemaVersion = 1`），**僅備份條碼清單資料**（`id`、`title`、`code`、`iconKey`、`toneKey`、`isSelectedForWidget`、`createdAtEpochMillis`），不含外觀主題設定與贊助解鎖狀態（贊助資格維持由 Google Play「恢復購買」處理）。
- 新增匯出與匯入邏輯，匯入採**合併模式（Merge）**：
  - 以正規化後的條碼內容（前後去空白，`/` 開頭的 Code 39 載具轉大寫）或 `id` 比對重複項目，略過重複並保留本地既有資料。
  - 對每筆匯入項目執行 `BarcodeValidator` 驗證；不合法項目略過並計入統計摘要。
  - 未知的 `iconKey` / `toneKey` 自動回退至預設值（`BarcodeIconKey.INVOICE` / `BarcodeToneKey.YELLOW`），以容錯未來版本新增圖示或色票。
  - 匯入有新增資料時自動呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()` 同步 `KardoHomeScreen` 與 `KardoWidget`。
- 在 `SettingsScreen` 新增**完全免費**的「資料備份」區塊（無贊助鎖定），使用 Android Storage Access Framework（`CreateDocument` / `OpenDocument`），不需申請額外儲存權限。
- 在 `KardoListScreen` 尚無任何條碼的**空狀態畫面**中，額外提供免費的「從備份檔匯入」快捷按鈕，方便換機或重裝 App 的使用者立即還原既有條碼；清單非空時不顯示該捷徑。
- **Out of Scope**：
  - 不備份外觀設定（`ThemeMode`、`AppThemePack`、`WidgetBrandPillConfig`、`AppIcon`）與贊助解鎖狀態（`SupporterEntitlement`）。
  - 不包含雲端同步、排程自動備份或備份檔密碼加密。
  - 不提供「完全覆蓋（Overwrite All）」匯入模式，本次僅支援合併匯入。

## Capabilities

### New Capabilities
- `barcode-backup`: 定義版本化 JSON 條碼備份的匯出、驗證與容錯回退、合併匯入去重、統計摘要回傳與桌面小工具同步行為。

### Modified Capabilities
- `settings`: 更新 `SettingsScreen` 區塊結構，於「小工具頂部膠囊自訂」與「App 版本號」之間新增免費的「資料備份」區塊，提供匯出備份與匯入備份操作入口。
- `barcode`: 更新 `KardoListScreen` 條碼清單管理規格，在空狀態提供免費「從備份檔匯入」快捷入口。

## Impact

- `:core:database`: `BarcodeDao` 新增批次讀取與批次 upsert 方法（`getAll()`、`upsertAll()`）。
- `:feature:barcode:domain`: 新增備份錯誤型別、匯入摘要模型與 `BarcodeBackupRepository` 介面。
- `:feature:barcode:data`: 啟用 `kotlin-serialization` plugin 與加入 `kotlinx-serialization-json` 依賴，實作 JSON DTO、codec、合併匯入 repository 並於 `BarcodeDataModule` 註冊 DI。
- `:feature:barcode:presentation`: 更新 `SettingsContract`、`SettingsViewModel`、`SettingsScreen`、`KardoListContract`、`KardoListViewModel`、`KardoListScreen`、字串資源與相關 DI，加入共用備份訊息映射器、SAF 檔案存取整合、設定頁免費「資料備份」卡片與清單空狀態「從備份檔匯入」快捷按鈕。
- 單元測試：新增 codec、repository 合併／容錯、`SettingsViewModel` 備份流程與 `KardoListViewModel` 空狀態匯入測試。
- 相關文件：實作完成後同步更新 `KardoSpec.md`。
