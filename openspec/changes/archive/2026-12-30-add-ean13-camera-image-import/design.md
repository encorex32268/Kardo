# Design

## Context

本設計承接 [proposal.md](proposal.md) 的動機與範圍，以及已完成訪談確認的 [decisions.md](decisions.md)。

目前專案現況與關鍵約束：
- **條碼核心（`:feature:barcode:domain`）**：`BarcodeFormat` 僅有 `CODE_39` 與 `CODE_128`，`BarcodeItem` 無 `explicitFormat` 欄位；`ZxingBarcodeMatrixEncoder` 依賴既有 `com.google.zxing:core:3.5.3`（`Code39Writer`、`Code128Writer`）。
- **資料庫（`:core:database`）**：`KardoDatabase` 為 `version = 1`、`exportSchema = true`，`BarcodeEntity` 欄位為 `id`、`title`、`code`、`iconKey`、`toneKey`、`isSelectedForWidget`、`createdAtEpochMillis`；`coreDatabaseModule` 尚未註冊任何 Migration。
- **備份（`:feature:barcode:data`）**：`BarcodeBackupItemDto` 與 `BarcodeBackupJsonCodec` 使用 `schemaVersion = 1` 與 `ignoreUnknownKeys = true`。
- **UI 與導覽（`:feature:barcode:presentation`）**：
  - `KardoTextField`（`:core:designsystem`）已原生支援 `trailingIcon: @Composable (() -> Unit)?`。
  - `CreateEditRoute(val barcodeId: String? = null)` 尚未支援掃碼／辨識預填參數。
  - `KardoListScreen` 右下角目前僅有單一 `KardoFloatingActionButton`（`+`），且空狀態提供免費的「從備份檔匯入」按鈕。
- **權限與離線原則**：App 不申請 `CAMERA` 與儲存空間權限，所有辨識均於裝置端離線完成。
- **專案程式碼組織規範（`AGENTS.md`）**：Interface 與實作分離為不同 `.kt` 檔；多個 Model 拆分獨立檔案；不直覺的 Model／欄位補簡短 KDoc。

## Goals / Non-Goals

**Goals:**
- 以最小 APK 增幅與零額外權限支援 `EAN_13` 編碼、相機掃碼與相簿截圖離線辨識。
- 透過雙層格式判定（`explicitFormat` 優先、手動編輯即清除回復自動偵測）杜絕 13 碼純數字 `CODE_128` 誤判為 `EAN_13` 的 10% 碰撞問題。
- 安全升級 Room Schema `v1 → v2` 並維持備份檔 `schemaVersion = 1` 雙向相容與驗證容錯。
- 在 `CreateEditScreen`（框內右側雙 icon）與 `KardoListScreen`（右下角垂直三按鈕）提供一致、可測試且支援多條碼候選選擇的匯入體驗。
- 確保 `KardoWidget` 在既有 `RGB_565` 記憶體上限下正確渲染 95-module `EAN_13` 條碼。

**Non-Goals:**
- 不新增 QR Code、PDF417、Aztec 等 2D 條碼，也不新增 EAN-8、UPC-A 等其他 1D 規格。
- 不自建 CameraX 掃描預覽畫面與取景框。
- 不新增任何手動格式切換器。
- 不在 `KardoHomeScreen` 增加掃描或相簿匯入入口。
- 不修改 `KardoWidget` 既有的「上條碼、下選單」版面、分頁邏輯與不顯示分類 Tag 規則。

## Decisions

### 1. EAN-13 偵測、驗證與編碼沿用 ZXing
- **決策**：在 `:feature:barcode:domain` 擴充 `BarcodeFormat.EAN_13` 與 `BarcodeValidationError.INVALID_EAN13`，於 `BarcodeTypeDetector` 新增 `isValidEan13(rawCode)`，嚴格檢查 `trim()` 後長度為 13、字元屬於 ASCII `'0'..'9'`（禁止 `Char.isDigit()`），並通過 Mod-10 檢查碼（偶數索引權重 1、奇數索引權重 3）。`ZxingBarcodeMatrixEncoder` 新增 `EAN13Writer` 分支並傳入 `EncodeHintType.MARGIN to 0`，產生長度 95 的 `BooleanArray`。
- **理由**：`zxing-core:3.5.3` 已存在於專案依賴中，零新增函式庫成本且與既有 `Code39Writer`／`Code128Writer` 行為一致。嚴格 ASCII 檢查避免全形數字（如 `４７１００００００００００`）誤過驗證導致編碼失敗。
- **替代方案**：自行實作 EAN-13 編碼表（維護成本高、易出錯，故不採用）。

### 2. 雙層格式判定（`explicitFormat` vs. 自動偵測）與 Process Death 保存
- **決策**：`BarcodeItem` 新增 `val explicitFormat: BarcodeFormat? = null`，`format` 改為 `explicitFormat ?: BarcodeTypeDetector.detectFormat(code)`。`BarcodeValidator.validateCode(rawCode, explicitFormat)` 與 `ZxingBarcodeMatrixEncoder.encode(code, format)` 改為將目標 `format` 傳入驗證。相機掃碼與截圖辨識帶入時鎖定 `explicitFormat`；只要觸發 `OnCodeChange`（使用者手動修改輸入框），立刻將 `explicitFormat` 與 `SavedStateHandle["draft_explicit_format"]` 清空為 `null`。
- **理由**：13 碼純數字的 `CODE_128` 會員卡有 10% 機率剛好通過 EAN-13 檢查碼，唯有保存掃描／辨識來源的原始格式才能 100% 忠實還原；而手動修改內容時清空可避免舊格式與新字串衝突。
- **替代方案**：提供手動格式切換器（違反 Kardo「零手動格式選擇器」產品原則，故不採用）。

### 3. Room Schema v1 → v2 非破壞性遷移
- **決策**：`BarcodeEntity` 新增 `val formatKey: String? = null`；`KardoDatabase` 升版 `version = 2`（維持 `exportSchema = true` 並將 `2.json` 提交版控）；`CoreDatabaseModule` 定義並註冊 `MIGRATION_1_2` 執行 `ALTER TABLE barcodes ADD COLUMN formatKey TEXT DEFAULT NULL`，**禁止使用 `fallbackToDestructiveMigration()`**。`BarcodeMappers.toDomain()` 使用 `BarcodeFormat.entries.firstOrNull { it.name == key }` 安全映射。
- **理由**：既有資料自動為 `NULL`，讀取時自然回退自動偵測，無須資料回填也不遺失任何條碼；遇到未知字串（如未來降版）也不會拋出例外。
- **替代方案**：使用 `fallbackToDestructiveMigration()`（會清空使用者條碼，嚴重違反離線優先資料安全原則）。

### 4. 備份 JSON 維持 `schemaVersion = 1` 並採寬鬆容錯重試
- **決策**：`BarcodeBackupItemDto` 新增可選欄位 `val formatKey: String? = null`，`CURRENT_BACKUP_SCHEMA_VERSION` 維持 `1`。匯出時寫入 `explicitFormat?.name`；匯入時：
  1. 未知的 `formatKey` 安全回退為 `null`（走自動偵測）。
  2. 已知的 `formatKey` 若對 `trimmedCode` 驗證失敗（例如 `formatKey = "EAN_13"` 但內容只有 10 碼），先丟棄 `formatKey` 改以 `null`（自動偵測）重新驗證一次。
  3. 重試後仍不合法，才略過並累加 `skippedInvalidCount`。
- **理由**：新增可空欄位搭配既有的 `ignoreUnknownKeys = true` 屬非破壞性擴充，舊版備份可無縫匯入、新版備份亦能保留鎖定格式；二次回退驗證符合使用者「盡可能保留資料」的決策。
- **替代方案**：升版 `schemaVersion = 2`（會導致舊版 App 無法匯入新備份，不必要地破壞相容性）。

### 5. 掃碼與截圖辨識基礎設施（零權限 + 介面／實作分離）
- **決策**：
  - 在 `gradle/libs.versions.toml` 與 `feature/barcode/presentation/build.gradle.kts` 新增：
    - `com.google.android.gms:play-services-code-scanner`（Google Code Scanner，免 `CAMERA` 權限）
    - `com.google.android.gms:play-services-mlkit-barcode-scanning`（Play Services 動態離線模型，unbundled）
    - `org.jetbrains.kotlinx:kotlinx-coroutines-play-services`（`.await()` 橋接）
  - `app/src/main/AndroidManifest.xml` 加入 `com.google.mlkit.vision.DEPENDENCIES` = `"barcode_ui,barcode"`，利於 Play Store 安裝時預下載模型。
  - 依 `AGENTS.md` 組織規範拆分獨立檔案：
    - Domain Models（`:feature:barcode:domain/.../model/`）：`ScannedBarcodeCandidate.kt`、`BarcodeScanError.kt`
    - Presentation Scanner（`:feature:barcode:presentation/.../scanner/`）：
      - `BarcodeFormatMapping.kt`（將 GMS/ML Kit 的 `FORMAT_CODE_39`、`FORMAT_CODE_128`、`FORMAT_EAN_13` 映射至 `BarcodeFormat`，其餘回傳 `null`）
      - `BarcodeImageDecoder.kt`（interface）
      - `MlKitBarcodeImageDecoder.kt`（實作：於 `Dispatchers.IO` 透過 `InputImage.fromFilePath` 解碼、`.process(image).await()`、在 `finally` 釋放資源、過濾空白與不支援格式並依 `(rawValue, format)` 去重）
      - `CameraBarcodeScanner.kt`（封裝 `GmsBarcodeScanning` 並啟用 `enableAutoZoom()`，明確區分成功／不支援格式、取消靜默、Play Services 不可用／一般失敗）
  - `BarcodePresentationModule` 註冊 `single<BarcodeImageDecoder> { MlKitBarcodeImageDecoder(androidContext()) }`，讓 ViewModel 單元測試可直接使用 Fake。
- **理由**：免申請 `CAMERA` 與媒體權限、大幅縮小 APK 體積，且離線執行符合產品原則；介面與實作分離讓 ViewModel 測試可純 JVM 執行。
- **替代方案**：自建 CameraX + Bundled ML Kit（需申請 `CAMERA` 權限且 APK 暴增，列為 Non-Goal）。

### 6. `CreateEditScreen` 框內雙 icon、覆蓋確認與辨識中回饋
- **決策**：
  - 於條碼內容 `KardoTextField` 的 `trailingIcon` 放置並排的「掃描條碼」與「從相簿匯入」兩顆精簡圖示按鈕（保留觸控可及性與左側水平單行可滾動空間），新增與編輯模式皆顯示。
  - 辨識狀態（`isDecodingImage = true`）時停用兩顆 icon，並在條碼輸入框下方顯示一行「正在辨識圖片條碼…」狀態文字。
  - 覆蓋確認邏輯置於 ViewModel：當取得有效候選條碼時，若 `current.code.isNotBlank()` 且 `(candidate.rawValue != current.code.trim() || candidate.format != current.effectiveFormat)`，先暫存 `pendingOverwriteCandidate` 並開啟確認對話框；若欄位為空或與目前內容＋格式完全相同，則直接套用／略過確認。套用時**僅更新 `code` 與 `explicitFormat`**，絕不覆寫 `title`、`selectedIcon` 與 `selectedTone`。
  - 自動偵測徽章依 `detectedFormat` 顯示：`載具 · Code 39`、`條碼 · Code 128`、`條碼 · EAN-13`。
  - 共用一個 `ScannedBarcodeCandidatePickerSheet` composable 元件，供 `CreateEditScreen` 與 `KardoListScreen` 重用。
- **理由**：將快捷入口整合進條碼輸入框不增加額外表單區塊，維持緊湊的垂直節奏；取得有效結果後才確認覆蓋避免誤取消打擾使用者。
- **替代方案**：點擊按鈕前即彈覆蓋確認（若使用者隨後取消掃描或辨識失敗會造成多餘干擾，故不採用）。

### 7. `KardoListScreen` 右下角垂直三按鈕與導覽預填參數
- **決策**：
  - `KardoListScreen` 的 `floatingActionButton` 區塊改為由下而上垂直堆疊（`Column` + `spacedBy`）3 顆按鈕：最下方 `KardoFloatingActionButton`（`+` 手動新增）、中間「從相簿匯入」按鈕、上方「相機掃碼」按鈕。
  - 圖片辨識期間於「從相簿匯入」按鈕內顯示小型 `CircularProgressIndicator`，並暫時停用掃碼與相簿匯入兩顆按鈕。
  - `KardoListViewModel` 注入 `BarcodeImageDecoder`，管理 `isDecodingImage`、`detectedCandidates`、`showCandidatePickerSheet`，於取得單一候選或點選候選後發送 `NavigateToCreate(prefilledCode, prefilledFormatKey)`。
  - `CreateEditRoute` 擴充兩個可空預設參數：
    ```kotlin
    data class CreateEditRoute(
        val barcodeId: String? = null,
        val prefilledCode: String? = null,
        val prefilledFormatKey: String? = null
    )
    ```
    `CreateEditViewModel` 僅在 `barcodeId == null && !savedStateHandle.contains(KEY_LOADED)` 且 `prefilledCode != null` 時讀取初始預填值，並寫入 `KEY_CODE`、`KEY_EXPLICIT_FORMAT` 與 `KEY_LOADED = true`（避免後續手動修改並發生 Process Death 後被路由參數重新覆蓋）。
- **理由**：單擊即觸發掃碼／選圖，零多餘選單步驟；透過 `CreateEditRoute` 參數傳遞維持 type-safe Navigation 且避免引入全域暫存狀態；重複條碼不阻擋，與現行手動新增行為一致。
- **替代方案**：兩顆按鈕搭配選擇 Sheet（使用者明確要求直接垂直堆疊 3 顆按鈕單擊觸發）。

### 8. Widget 與 95-module EAN-13 相容性
- **決策**：`KardoWidget` 既有流程已呼叫 `barcodeMatrixEncoder.encode(item.code, item.format)`，因此 `item.format` 改為 `explicitFormat ?: detectFormat(code)` 後自動生效。實作階段僅需新增／確認 95-module `EAN_13` 在 `BarcodeBitmapRenderer`、`RGB_565` 記憶體上限與寬度計算下的表現，不改動版面配置與分頁邏輯。

## Risks / Trade-offs

- **[Unicode 全形／非 ASCII 數字誤判]** → `isValidEan13` 嚴格使用 `it in '0'..'9'`，搭配對抗式單元測試覆蓋全形數字與混合字元。
- **[13 碼純數字 `CODE_128` 碰撞 EAN-13 檢查碼]** → 掃碼、相簿辨識、資料庫 `formatKey` 與備份 `formatKey` 全程保留 `explicitFormat`，僅於手動編輯時清除。
- **[單張截圖包含多個條碼（如載具＋會員）]** → 去重後若大於 1 筆，統一彈出 `ModalBottomSheet` 供使用者明確選擇，避免靜默抓錯筆。
- **[無 Google Play Services 或首次離線未下載模型]** → `CameraBarcodeScanner` 與 `MlKitBarcodeImageDecoder` 捕捉異常並映射為 `SCANNER_UNAVAILABLE`／`IMAGE_DECODE_FAILED`，提示稍後再試或手動輸入；Manifest 宣告 `barcode_ui,barcode` 預下載。
- **[Room Migration v1 → v2 遺失舊資料]** → 使用可空 `DEFAULT NULL` 欄位與顯式 `MIGRATION_1_2`，禁用 destructive migration，並以 migration 測試驗證。
- **[Process Death 遺失 `explicitFormat` 或還原舊預填參數]** → `CreateEditViewModel` 將 `draft_explicit_format` 與 `draft_loaded` 寫入 `SavedStateHandle`。
- **[`KardoListScreen` 右下角 3 按鈕遮擋最後一列清單]** → 調整 `LazyColumn` 的 `contentPadding.bottom`，保留足夠捲動底部留白，並於橫向與小螢幕 Preview 確認無重疊。
- **[`KardoTextField` 內嵌雙 icon 擠壓條碼文字]** → 限制單行輸入（`singleLine = true`）並使用緊湊圖示按鈕尺寸（同時維持適當觸控目標），於長條碼與窄螢幕 Preview 驗證左側文字可正常水平捲動。

## Migration Plan

1. **資料庫升級**：既有 v1 使用者更新 App 後，Room 自動執行 `MIGRATION_1_2` 新增 `formatKey TEXT DEFAULT NULL`，所有既有條碼保留原狀並在讀取時自動回退偵測（既有 `CODE_39`／`CODE_128` 行為不變；若舊有 13 碼會員卡原本剛好符合 EAN-13 檢查碼且未重掃，可能會被自動判定為 EAN-13——此風險與需求設計一致，使用者亦可重掃修正並鎖定為 `CODE_128`）。
2. **備份相容**：舊版備份檔（不含 `formatKey`）可直接匯入；新版備份檔維持 `schemaVersion = 1`，舊版 App 以 `ignoreUnknownKeys = true` 仍可讀取。
3. **回滾策略**：若掃描或辨識元件發生環境問題，可停用相關入口按鈕而不影響既有手動輸入、儲存、備份與桌面小工具顯示功能；資料庫新增的可空欄位無破壞性結構變更。
