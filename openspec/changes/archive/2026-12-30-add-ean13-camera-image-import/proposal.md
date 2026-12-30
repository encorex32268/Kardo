# Proposal

## Why

目前 Kardo 僅支援手動輸入 `CODE_39`（發票載具）與 `CODE_128`（一般會員條碼），缺乏通路會員卡與商品常見的 `EAN_13` 支援，也讓使用者在新增卡片時必須逐字輸入長串條碼。同時，若僅靠純文字自動偵測，13 碼純數字但實際格式為 `CODE_128` 的會員卡有 10% 機率湊巧通過 EAN-13 Mod-10 檢查碼而誤判。透過支援 `EAN_13`、免權限相機掃碼與離線相簿截圖辨識，並持久化記錄掃描／辨識鎖定的 `explicitFormat`，能大幅降低建卡摩擦力並確保條碼格式與原卡一致。

## What Changes

- **Domain 層新增 `EAN_13` 與 `explicitFormat` 雙層判定（`:feature:barcode:domain`）**：
  - `BarcodeFormat` 新增 `EAN_13`，`BarcodeValidationError` 新增 `INVALID_EAN13`。
  - `BarcodeItem` 新增可空欄位 `explicitFormat: BarcodeFormat? = null`，`format` 改為優先採用 `explicitFormat`，否則回退 `BarcodeTypeDetector.detectFormat(code)`。
  - `BarcodeTypeDetector` 新增嚴格 ASCII 數字（`'0'..'9'`）之 `isValidEan13` Mod-10 檢查碼驗證，自動偵測順序為 `/` 開頭 → `CODE_39`、合法 13 碼檢查碼 → `EAN_13`、其餘 → `CODE_128`。
  - `BarcodeValidator.validateCode` 與 `ZxingBarcodeMatrixEncoder` 支援 `explicitFormat` 指定驗證與 `EAN13Writer`（95 modules）編碼。
  - 新增掃描候選與錯誤模型（`ScannedBarcodeCandidate`、`BarcodeScanError`）。
- **資料庫 Migration v1 → v2（`:core:database` & `:feature:barcode:data`）**：
  - `BarcodeEntity` 新增可空欄位 `formatKey: String? = null`。
  - `KardoDatabase` 升版至 `version = 2`（維持 `exportSchema = true` 並納入 `2.json`），註冊非破壞性 `MIGRATION_1_2`（禁止使用 `fallbackToDestructiveMigration()`）。
  - `BarcodeMappers` 安全映射 `formatKey`，遇 `null` 或未知字串回退為 `null`（自動偵測）。
- **備份匯出與匯入格式相容（維持 `schemaVersion = 1`）**：
  - `BarcodeBackupItemDto` 與 `BarcodeBackupJsonCodec` 新增可選欄位 `formatKey: String? = null`，維持 `schemaVersion = 1` 以保持與舊版備份檔向後相容。
  - 匯入時未知的 `formatKey` 回退為 `null`；若已知 `formatKey` 與條碼內容驗證不符，先丟棄 `formatKey` 改以自動偵測再驗證一次，盡可能保留合法條碼資料。
- **免權限相機掃碼與離線相簿截圖辨識（`:feature:barcode:presentation` & `:app`）**：
  - 導入 Google Code Scanner（`play-services-code-scanner`，免 `CAMERA` 權限）、系統 Photo Picker（`PickVisualMedia(ImageOnly)`，免儲存權限）、ML Kit Barcode Scanning（`play-services-mlkit-barcode-scanning`，Play Services 動態離線模型）與 `kotlinx-coroutines-play-services`。
  - `app/src/main/AndroidManifest.xml` 加入 `com.google.mlkit.vision.DEPENDENCIES`（`barcode_ui,barcode`）預下載設定。
  - 依介面與實作分離規範建立 `BarcodeFormatMapping`、`BarcodeImageDecoder`／`MlKitBarcodeImageDecoder` 與 `CameraBarcodeScanner`，僅支援 `CODE_39`、`CODE_128`、`EAN_13`。
- **`CreateEditScreen` 條碼輸入框內匯入與互動流程**：
  - 新增與編輯模式皆於條碼內容 `KardoTextField` 的 `trailingIcon` 右側內嵌「掃描條碼」與「從相簿匯入」兩顆 icon，左側維持單行水平可滾動輸入。
  - 僅更新條碼內容與鎖定 `explicitFormat`（不動名稱、圖示與色票）；若欄位已有非空白內容，於取得有效且與現有內容或格式不同的條碼後跳出「確認覆蓋」對話框再套用。
  - 圖片辨識期間停用兩顆 icon 並於條碼輸入框下方顯示「正在辨識圖片條碼…」狀態文字。
  - 自動偵測徽章延續現行風格顯示「`載具 · Code 39`」、「`條碼 · Code 128`」、「`條碼 · EAN-13`」。
  - 偵測到 2 筆以上候選條碼時彈出 `ModalBottomSheet` 供點選；0 筆或失敗顯示 Snackbar；取消掃描／選圖靜默忽略。
  - `CreateEditViewModel` 透過 `SavedStateHandle` 保存 `draft_explicit_format`，防止 Process Death 遺失鎖定格式。
- **`KardoListScreen` 快速掃碼與相簿匯入入口**：
  - 右下角改為由下而上垂直堆疊 3 顆按鈕：**下方 `+`（手動新增）、中間「從相簿匯入」、上方「相機掃碼」**，單擊直接觸發。
  - 支援相機掃碼與相簿截圖辨識（含 2 筆以上候選時於清單頁彈出 `ModalBottomSheet` 選擇），完成後直接帶入 `CreateEditScreen`（新增模式）並預填條碼內容與鎖定格式。
  - 掃到清單既有重複條碼時不阻擋，與現行手動新增一致；圖片辨識期間於觸發按鈕顯示小型轉圈 Loading 並停用掃碼與匯入按鈕。
- **Widget 相容性驗證與文件同步**：
  - 驗證 `KardoWidget` 透過 `item.format` 正確編碼與繪製 95-module `EAN_13` 條碼且符合 `RGB_565` 記憶體上限，不更動既定版面與分頁邏輯。
  - 同步更新 `KardoSpec.md`。
- **明確 Out of Scope**：QR Code / PDF417 / Aztec 等 2D 條碼、EAN-8 / UPC-A 等其他 1D 格式、自建 CameraX 掃描 UI、任何手動條碼格式選擇器、`KardoHomeScreen` 新增掃描／匯入入口。

## Capabilities

### New Capabilities
- （無新增獨立 capability；相關規格納入既有的 `barcode` 與 `barcode-backup` capability 中）

### Modified Capabilities
- `barcode`: 擴充自動判斷與編碼支援 `EAN_13` 及 `explicitFormat` 鎖定、新增免權限相機掃碼與相簿截圖離線辨識需求、更新 `CreateEditScreen`（框內雙 icon、覆蓋確認、三格式徽章、辨識中狀態）與 `KardoListScreen`（右下角垂直三按鈕快速入口）需求。
- `barcode-backup`: 備份 JSON（維持 `schemaVersion = 1`）納入可選 `formatKey` 欄位與匯入驗證失敗回退自動偵測之容錯規則。

## Impact

- **`:feature:barcode:domain`**：`BarcodeItem.kt`、`BarcodeScanModels.kt`（或獨立 Model 檔）、`BarcodeTypeDetector.kt`、`BarcodeValidator.kt`、`ZxingBarcodeMatrixEncoder.kt` 及對應單元測試。
- **`:core:database`**：`BarcodeEntity.kt`、`KardoDatabase.kt`、`CoreDatabaseModule.kt`（`MIGRATION_1_2`）、產出 `schemas/.../2.json` 與 migration 測試。
- **`:feature:barcode:data`**：`BarcodeMappers.kt`、`BarcodeBackupItemDto.kt`、`BarcodeBackupJsonCodec.kt` 及對應單元測試。
- **`:core:designsystem`**：新增相機掃描與相簿匯入圖示資源（於 `KardoIcons`）。
- **`:feature:barcode:presentation`**：`build.gradle.kts`、新增 `scanner/` 套件、`BarcodePresentationModule.kt`、`BarcodeNavigation.kt`、`CreateEditContract.kt` / `CreateEditViewModel.kt` / `CreateEditScreen.kt`、`KardoListContract.kt` / `KardoListViewModel.kt` / `KardoListScreen.kt`、共用候選條碼 `ModalBottomSheet`、`strings.xml` 及單元測試。
- **`:feature:widget`**：確認 `EAN_13`（95 modules）於 `BarcodeBitmapRenderer` / `WidgetStateResolver` 的繪製與記憶體上限相容性。
- **`:app`**：`AndroidManifest.xml` 加入 `com.google.mlkit.vision.DEPENDENCIES` meta-data。
- **依賴管理（`gradle/libs.versions.toml`）**：新增 `play-services-code-scanner`、`play-services-mlkit-barcode-scanning`、`kotlinx-coroutines-play-services`。
- **專案文件**：更新 `KardoSpec.md`。
