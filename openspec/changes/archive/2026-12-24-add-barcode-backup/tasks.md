# Tasks

## 1. 資料庫層 (`:core:database`)

- [x] 1.1 在 `BarcodeDao.kt` 新增 `suspend fun getAll(): List<BarcodeEntity>` 與 `@Upsert suspend fun upsertAll(entities: List<BarcodeEntity>)`，並執行 `./gradlew :core:database:compileDebugKotlin` 驗證編譯通過

## 2. 領域層 (`:feature:barcode:domain`)

- [x] 2.1 新增 `BarcodeBackupError`（`EMPTY_EXPORT`、`INVALID_FORMAT`、`UNSUPPORTED_SCHEMA_VERSION`、`IO_ERROR`）、`BarcodeExportPayload`、`BarcodeImportSummary` 與 `BarcodeBackupRepository` 介面，並執行 `./gradlew :feature:barcode:domain:compileKotlin` 驗證編譯通過

## 3. 資料層 (`:feature:barcode:data`)

- [x] 3.1 在 `feature/barcode/data/build.gradle.kts` 啟用 `libs.plugins.kotlin.serialization` 並新增 `implementation(libs.kotlinx.serialization.json)`，驗證 `./gradlew :feature:barcode:data:compileDebugKotlin` 通過
- [x] 3.2 實作 `@Serializable` DTO（`BarcodeBackupDocumentDto`、`BarcodeBackupItemDto`）與純 Kotlin `BarcodeBackupJsonCodec`（含 `ignoreUnknownKeys = true`、`schemaVersion == 1` 驗證、`BarcodeValidator` 逐筆驗證、未知 `iconKey`/`toneKey` 回退 `BarcodeIconKey.INVOICE`/`BarcodeToneKey.YELLOW`、空白 `id` 產生 UUID、非正數 `createdAtEpochMillis` 回退當前時間、`trim` 與 Code 39 轉大寫），並撰寫 `BarcodeBackupJsonCodecTest` 覆蓋 Unicode/Emoji 標題、無效 Code 39/128、未知 key 回退、損毀 JSON 與不支援版本，執行 `./gradlew :feature:barcode:data:testDebugUnitTest` 驗證通過
- [x] 3.3 實作 `DefaultBarcodeBackupRepository`（匯出空清單回傳 `EMPTY_EXPORT`、匯出不含外觀與贊助欄位；匯入依正規化 `code` 或 `id` 合併去重且保留本地既有項目、攔截檔內重複、僅在 `importedCount > 0` 時批次寫入並呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()`），於 `BarcodeDataModule` 註冊 DI，並撰寫 `DefaultBarcodeBackupRepositoryTest`（覆蓋檔內重複、與 DB 重複、統計摘要、空匯出與 `importedCount == 0` 不通知小工具），執行 `./gradlew :feature:barcode:data:testDebugUnitTest` 驗證通過

## 4. 表現層整合（設定頁與條碼清單空狀態）(`:feature:barcode:presentation`)

- [x] 4.1 新增 `BackupDocumentIo` 介面、`ContentResolverBackupDocumentIo`（於 `Dispatchers.IO` 處理 UTF-8 讀寫、5 MB 檔案上限保護與例外轉換為 `BarcodeBackupError.IO_ERROR`）與共用 `BarcodeBackupUiMessageMapper`（將 `BarcodeImportSummary` / `BarcodeBackupError` 轉為 `UiText`），並於 `BarcodePresentationModule` 註冊 DI，驗證 `./gradlew :feature:barcode:presentation:compileDebugKotlin` 通過
- [x] 4.2 更新 `SettingsContract`（`isBackupOperationInProgress`、匯出／匯入相關 `SettingsAction` 與 `SettingsEvent.LaunchExportDocument` / `LaunchImportDocument`）與 `SettingsViewModel`（支援空匯出不開啟 SAF、待匯出 JSON 暫存與清理、取消靜默結束、防連點鎖定與透過共用 mapper 產生結果 Snackbar 訊息），並擴充 `SettingsViewModelTest` 覆蓋未贊助免費可用、匯出成功／空清單／取消／I/O 錯誤、匯入成功摘要／格式錯誤／版本錯誤／取消與忙碌狀態防連點，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 驗證通過
- [x] 4.3 在 `feature/barcode/presentation/src/main/res/values/strings.xml` 新增「資料備份」區塊標題、說明、按鈕（「匯出備份」、「匯入備份」、「從備份檔匯入」）、預設檔名與各類結果／錯誤訊息字串資源，並於 `SettingsScreen` / `SettingsRoot`（含 SAF `CreateDocument("application/json")` 與 `OpenDocument` MIME types `application/json`、`text/plain`、`application/octet-stream`）實作免費的 Tactile Neo-Pop「資料備份」卡片（置於「小工具頂部膠囊自訂」與「App 版本號」之間）及對應 Preview，驗證 `./gradlew :feature:barcode:presentation:compileDebugKotlin` 通過
- [x] 4.4 更新 `KardoListContract`（`isImportingBackup`、`OnImportBackupClick` / `OnImportContentLoaded` / `OnImportCancelled` / `OnImportIoError`、`LaunchImportDocument` / `ShowMessage`）、`KardoListViewModel`（注入 `BarcodeBackupRepository` 並透過共用 mapper 回報訊息）、`BarcodePresentationModule` 與 `KardoListScreen` / `KardoListRoot`（僅於 `!isLoading && items.isEmpty()` 顯示免費「從備份檔匯入」按鈕、整合 SAF `OpenDocument` 與 `SnackbarHost`、新增空狀態 Preview），並撰寫／擴充 `KardoListViewModelTest` 覆蓋匯入成功摘要、格式／版本錯誤、取消不報錯與忙碌防連點，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 驗證通過

## 5. 規格文件同步與整合驗證

- [x] 5.1 同步更新 `KardoSpec.md` 的 `SettingsScreen` 與 `KardoListScreen` 說明，加入免費條碼資料備份、合併還原行為與清單空狀態「從備份檔匯入」捷徑，確認敘述與 `specs/` 一致
- [x] 5.2 執行完整單元測試與建置驗證（`./gradlew testDebugUnitTest && ./gradlew assembleDebug`），確認所有測試與 Debug APK 建置皆成功通過
