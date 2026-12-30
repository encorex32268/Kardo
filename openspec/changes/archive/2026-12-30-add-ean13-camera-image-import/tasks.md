# Tasks

## 1. Domain 層：EAN-13 偵測、驗證、編碼與掃描抽象（`:feature:barcode:domain`）

- [x] 1.1 更新 `feature/barcode/domain/src/main/kotlin/com/lihan/kardo/feature/barcode/domain/model/BarcodeItem.kt`，新增 `BarcodeFormat.EAN_13`、`BarcodeValidationError.INVALID_EAN13`、`BarcodeItem.explicitFormat: BarcodeFormat? = null` 與 `format` 優先回傳 `explicitFormat` 的邏輯，並建立獨立檔案 `ScannedBarcodeCandidate.kt` 與 `BarcodeScanError.kt`（含簡短 KDoc）；驗證 `:feature:barcode:domain:compileKotlin` 通過。
- [x] 1.2 更新 `BarcodeTypeDetector.kt` 新增嚴格 ASCII `'0'..'9'` 與 Mod-10 檢查碼之 `isValidEan13(rawCode)`，並調整 `detectFormat` 順序為 `CODE_39` → `EAN_13` → `CODE_128`；補齊 `BarcodeTypeDetectorTest`（涵蓋合法 EAN-13、12/14 碼、錯誤檢查碼、英文字母、前導 `/`、全形數字 `４７１００００００００００`、前後空白），執行 `./gradlew :feature:barcode:domain:test` 通過。
- [x] 1.3 更新 `BarcodeValidator.kt`（`validateCode(rawCode, explicitFormat = null)`）與 `ZxingBarcodeMatrixEncoder.kt`（新增 `EAN13Writer` 並將 `format` 傳入驗證）；補齊 `BarcodeValidatorTest` 與 `ZxingBarcodeMatrixEncoderTest`（涵蓋 `EAN_13` 固定 95 modules、`explicitFormat = EAN_13` 非法檢查碼回傳 `INVALID_EAN13`、`explicitFormat = CODE_128` 搭配 13 碼純數字通過驗證），執行 `./gradlew :feature:barcode:domain:test` 通過。

## 2. Database 與 Data 層：Room v2 Migration 與備份格式相容（`:core:database` & `:feature:barcode:data`）

- [x] 2.1 更新 `BarcodeEntity.kt` 新增 `val formatKey: String? = null`，將 `KardoDatabase.kt` 升版至 `version = 2`（維持 `exportSchema = true`），並於 `CoreDatabaseModule.kt` 註冊 `MIGRATION_1_2`（禁止使用 `fallbackToDestructiveMigration()`）；編譯 `:core:database` 確認產出 `schemas/.../2.json` 並納入版控，補齊或執行 Room migration 驗證確認 v1 舊資料完整保留且 `formatKey` 為 `NULL`。
- [x] 2.2 更新 `feature/barcode/data/src/main/kotlin/com/lihan/kardo/feature/barcode/data/mapper/BarcodeMappers.kt` 雙向映射 `formatKey` 與 `explicitFormat`（未知字串安全回退 `null`）；補齊 `BarcodeMappersTest` 覆蓋 `EAN_13`、`CODE_128`、`CODE_39`、`null` 與未知字串（如 `"QR_CODE"`），執行 `./gradlew :feature:barcode:data:testDebugUnitTest` 通過。
- [x] 2.3 更新 `BarcodeBackupItemDto.kt` 與 `BarcodeBackupJsonCodec.kt`，新增可選欄位 `formatKey: String? = null` 並維持 `schemaVersion = 1`；實作匯入容錯規則（未知 `formatKey` 回退 `null`；已知 `formatKey` 驗證失敗時先丟棄 `formatKey` 改以自動偵測再驗證一次）；補齊 `BarcodeBackupJsonCodecTest` 覆蓋舊版無 `formatKey` 匯入、合法 `formatKey` 還原、未知 `formatKey` 回退與已知 `formatKey` 衝突重試，執行 `./gradlew :feature:barcode:data:testDebugUnitTest` 通過。

## 3. 掃碼與相簿辨識基礎設施（`:core:designsystem`、`:feature:barcode:presentation`、`:app`）

- [x] 3.1 於 `gradle/libs.versions.toml` 與 `feature/barcode/presentation/build.gradle.kts` 新增 `play-services-code-scanner`、`play-services-mlkit-barcode-scanning` 與 `kotlinx-coroutines-play-services`，並於 `app/src/main/AndroidManifest.xml` 加入 `com.google.mlkit.vision.DEPENDENCIES` = `barcode_ui,barcode`；執行 `./gradlew :app:processDebugManifest :feature:barcode:presentation:compileDebugKotlin` 確認無新增 `CAMERA` 或儲存權限且編譯通過。
- [x] 3.2 於 `:core:designsystem` 新增相機掃碼與相簿匯入單色向量圖示並註冊於 `KardoIcons.kt`；執行 `./gradlew :core:designsystem:compileDebugKotlin` 通過。
- [x] 3.3 於 `feature/barcode/presentation/src/main/kotlin/com/lihan/kardo/feature/barcode/presentation/scanner/` 建立 `BarcodeFormatMapping.kt`、`BarcodeImageDecoder.kt`（介面）、`MlKitBarcodeImageDecoder.kt`（實作：離線解碼、去重、資源釋放）、`CameraBarcodeScanner.kt`（Google Code Scanner 封裝）與共用 `ScannedBarcodeCandidatePickerSheet.kt`，並於 `BarcodePresentationModule.kt` 註冊 `BarcodeImageDecoder`；補齊 `BarcodeFormatMappingTest` 覆蓋三種支援格式與不支援格式（如 QR、EAN-8、UPC-A）映射為 `null`，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。

## 4. `CreateEditScreen` 整合與狀態流（`:feature:barcode:presentation`）

- [x] 4.1 擴充 `CreateEditRoute`（`BarcodeNavigation.kt`）支援可空 `prefilledCode` 與 `prefilledFormatKey`，並更新 `CreateEditContract.kt`（新增 `detectedFormat`、`explicitFormat`、`isDecodingImage`、`detectedCandidates`、`showCandidatePickerSheet`、`pendingOverwriteCandidate`、掃碼／選圖／覆蓋確認／候選選擇 Action 與 `ShowMessage` Event）；執行 `./gradlew :feature:barcode:presentation:compileDebugKotlin` 通過。
- [x] 4.2 更新 `CreateEditViewModel.kt` 注入 `BarcodeImageDecoder`，支援 `SavedStateHandle` 保存 `draft_explicit_format` 與初始預填僅載入一次、編輯模式還原 `explicitFormat`、`OnCodeChange` 清空 `explicitFormat`、取得有效且不同的新條碼時於欄位非空情境觸發覆蓋確認（只更新 `code` 與 `explicitFormat`）、以及 0/1/多筆候選與錯誤訊息處理；補齊 `CreateEditViewModelTest`（使用 Fake `BarcodeImageDecoder`）覆蓋上述全部案例，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。
- [x] 4.3 更新 `CreateEditScreen.kt` 與 `strings.xml`：在條碼內容 `KardoTextField` 的 `trailingIcon` 內嵌「掃描條碼」與「從相簿匯入」icon（新增與編輯模式皆顯示）、辨識期間停用兩顆 icon 並於框下顯示「正在辨識圖片條碼…」文字、更新 `KardoAutoDetectBadge` 為「`載具 · Code 39`」／「`條碼 · Code 128`」／「`條碼 · EAN-13`」、接上覆蓋確認對話框與共用 `ScannedBarcodeCandidatePickerSheet`、處理 `ShowMessage` Snackbar，並補齊 EAN-13、多候選 Sheet、辨識中、深色與橫向 `@Preview`；執行 `./gradlew :feature:barcode:presentation:compileDebugKotlin` 通過。

## 5. `KardoListScreen` 快速掃碼與相簿匯入入口（`:feature:barcode:presentation`）

- [x] 5.1 更新 `KardoListContract.kt` 與 `KardoListViewModel.kt`（注入 `BarcodeImageDecoder`），實作相機掃碼結果／錯誤、相簿圖片辨識 Loading 與 0/1/多筆候選處理、取消靜默，以及取得條碼後發送 `NavigateToCreate(prefilledCode, prefilledFormatKey)`（不阻擋重複條碼）；補齊 `KardoListViewModelTest` 覆蓋單筆直跳、多筆開 Sheet 點選跳轉、重複條碼照常跳轉、0 筆／失敗 Snackbar 與取消靜默，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。
- [x] 5.2 更新 `KardoListScreen.kt` 與 `BarcodeNavigation.kt`，將右下角改為由下而上垂直堆疊 3 顆按鈕（下方 `+`、中間相簿匯入、上方相機掃碼）、調整 `LazyColumn` 底部留白避免遮擋、相簿辨識期間於觸發按鈕內顯示小型轉圈並停用掃碼與匯入按鈕、接上 `CameraBarcodeScanner`、`PickVisualMedia`、`ScannedBarcodeCandidatePickerSheet` 與導覽預填參數，並補齊 `@Preview`（含辨識中、深色與橫向）；執行 `./gradlew :feature:barcode:presentation:compileDebugKotlin` 通過。

## 6. Widget 相容性驗證、文件同步與全專案建置測試（`:feature:widget` & Docs）

- [x] 6.1 檢查並驗證 `:feature:widget` 透過 `item.format` 處理 `explicitFormat` 與 95-module `EAN_13` 條碼的寬度計算、靜區與 `RGB_565` 記憶體上限，補齊或更新 `BarcodeBitmapRendererTest`／`WidgetStateResolverTest`，執行 `./gradlew :feature:widget:testDebugUnitTest` 通過。
- [x] 6.2 同步更新 `KardoSpec.md`，記錄 `EAN_13` 自動偵測規則、`explicitFormat` 記憶策略、相機掃碼與相簿截圖匯入流程（含 `CreateEditScreen` 與 `KardoListScreen` 入口）及備份 `formatKey` 相容性；確認文件內容與 `openspec/changes/add-ean13-camera-image-import/` 一致。
- [x] 6.3 執行全專案單元測試與 Debug 建置：`./gradlew testDebugUnitTest :core:domain:test :feature:barcode:domain:test && ./gradlew assembleDebug`，確認全部通過且無回歸錯誤。

## Workflow follow-up

- 若有已連線之實機或模擬器，依 [Kardo-CameraScan_ImageInput-EAN-13.md](../../../Kardo-CameraScan_ImageInput-EAN-13.md) 手動驗收清單完成相機掃碼（無權限彈窗）、單／多條碼截圖匯入、無支援條碼提示、13 碼 `CODE_128` 鎖定保留、覆蓋確認與桌面 `KardoWidget` 實機掃描器讀取驗證。
- 審查與驗收完成後執行 OpenSpec 封存（`/opsx-archive`），將 delta specs 同步回 `openspec/specs/barcode/spec.md` 與 `openspec/specs/barcode-backup/spec.md`。
