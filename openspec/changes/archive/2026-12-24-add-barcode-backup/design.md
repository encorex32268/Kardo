# Design

## Context

Kardo 目前的條碼資料儲存在 `:core:database` 的 Room `barcodes` 資料表（`BarcodeEntity`：`id`、`title`、`code`、`iconKey`、`toneKey`、`isSelectedForWidget`、`createdAtEpochMillis`）。`BarcodeDao` 目前提供單筆 `getById` / `upsert` / `deleteById` / `updateSelectedForWidget` 與 `Flow` 觀察方法，尚未支援單次批次讀取（`getAll`）與批次寫入（`upsertAll`）。

專案既有的 `kotlinx-serialization-json`（`1.8.1`）與 `kotlin-serialization` plugin 已定義於 `gradle/libs.versions.toml`，但 `:feature:barcode:data` 尚未啟用。設定頁 `SettingsScreen` 採 MVI 架構（`SettingsState` / `SettingsAction` / `SettingsEvent` / `SettingsViewModel`），並透過 `WidgetSyncNotifier` 同步更新桌面小工具 `KardoWidget`。

動機與範圍請見 [proposal.md](proposal.md)，可觀察行為契約請見 [specs/barcode-backup/spec.md](specs/barcode-backup/spec.md)、[specs/settings/spec.md](specs/settings/spec.md) 與 [specs/barcode/spec.md](specs/barcode/spec.md)。

## Goals / Non-Goals

**Goals:**
- 以純 Kotlin 分離 JSON 編解碼／驗證／去重合併邏輯與 Android `ContentResolver` I/O，確保所有核心邏輯可在無 Robolectric / Android Context 環境下進行完整單元測試。
- 零額外權限、零新增第三方依賴（重用既有 `kotlinx-serialization-json` 與 Android SAF）。
- 嚴格遵循專案既有的 `Result<T, E>` 錯誤處理、`BarcodeValidator` 驗證規則、Koin DI 與 Tactile Neo-Pop 設計系統。

**Non-Goals:**
- 不實作外觀偏好或贊助權限的匯出與還原。
- 不實作跨裝置雲端同步、排程備份或密碼加密格式。
- 不修改既有 `BarcodeEntity` Schema 或 Room Migration。

## Decisions

### 1. 模組分層與職責配置

- **`:core:database`**
  - 在 `BarcodeDao` 新增：
    - `suspend fun getAll(): List<BarcodeEntity>`（`SELECT * FROM barcodes ORDER BY createdAtEpochMillis ASC`）
    - `@Upsert suspend fun upsertAll(entities: List<BarcodeEntity>)`
- **`:feature:barcode:domain`**
  - 新增 `BarcodeBackupError`（實作 `com.lihan.kardo.core.domain.Error`）：
    - `EMPTY_EXPORT`
    - `INVALID_FORMAT`
    - `UNSUPPORTED_SCHEMA_VERSION`
    - `IO_ERROR`
  - 新增 `BarcodeImportSummary(val importedCount: Int, val skippedDuplicateCount: Int, val skippedInvalidCount: Int)`
  - 新增 `BarcodeExportResult(val json: String, val exportedCount: Int)`（或直接回傳字串＋由 repository/ViewModel 取得筆數；採 `BarcodeExportPayload(json: String, count: Int)` 可直接供 Snackbar 顯示匯出筆數）
  - 新增 `BarcodeBackupRepository` 介面：
    - `suspend fun exportBarcodes(): Result<BarcodeExportPayload, BarcodeBackupError>`
    - `suspend fun importBarcodes(rawJson: String): Result<BarcodeImportSummary, BarcodeBackupError>`
- **`:feature:barcode:data`**
  - 在 `feature/barcode/data/build.gradle.kts` 加入 `alias(libs.plugins.kotlin.serialization)` 與 `implementation(libs.kotlinx.serialization.json)`。
  - 新增 `@Serializable` DTO：
    - `BarcodeBackupDocumentDto(schemaVersion: Int = 1, exportedAtEpochMillis: Long, barcodes: List<BarcodeBackupItemDto>)`
    - `BarcodeBackupItemDto(id: String, title: String, code: String, iconKey: String, toneKey: String, isSelectedForWidget: Boolean = false, createdAtEpochMillis: Long = 0L)`
  - 新增純 Kotlin `BarcodeBackupJsonCodec`：
    - `Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }`
    - `encode(items: List<BarcodeItem>, exportedAtEpochMillis: Long): String`
    - `decode(rawJson: String, nowEpochMillis: Long, idGenerator: () -> String): Result<DecodedBackupBatch, BarcodeBackupError>`
      - 驗證 JSON 結構與 `schemaVersion == 1`。
      - 逐筆執行 `BarcodeValidator.validateTitle` 與 `BarcodeValidator.validateCode`；失敗則累加 `skippedInvalidCount`。
      - 未知 `iconKey` / `toneKey` 分別回退 `BarcodeIconKey.INVOICE` / `BarcodeToneKey.YELLOW`。
      - `id.isBlank()` 時呼叫 `idGenerator()`（預設 `UUID.randomUUID().toString()`）；`createdAtEpochMillis <= 0L` 時填入 `nowEpochMillis`。
      - `title` 與 `code` 執行 `trim()`；若為 Code 39 載具（`/` 開頭）則將 `code` 統一轉大寫，與既有儲存行為一致。
  - 新增 `DefaultBarcodeBackupRepository(barcodeDao, codec, widgetSyncNotifier, clock, idGenerator)`：
    - 匯出：呼叫 `barcodeDao.getAll()`，若為空回傳 `Result.Error(BarcodeBackupError.EMPTY_EXPORT)`；否則透過 `BarcodeSorter.sort` 排序後編碼為 JSON。
    - 匯入：先呼叫 `codec.decode(rawJson, ...)`；失敗直接回傳錯誤不碰 DB。成功後讀取 `barcodeDao.getAll()` 建立既有的 `existingIds` 與 `existingNormalizedCodes` 集合，再依序過濾本批合法項目（同時將已接受的新項目 `id` 與正規化 `code` 加入集合以攔截檔內重複）。
    - 若新項目非空，呼叫 `barcodeDao.upsertAll(newEntities)` 並觸發 `widgetSyncNotifier.notifyWidgetDataChanged()`。
    - 捕捉 `CancellationException` 直接拋出，其餘例外映射為 `BarcodeBackupError.IO_ERROR`。
  - 在 `BarcodeDataModule` 註冊 `BarcodeBackupJsonCodec` 與 `BarcodeBackupRepository`。
- **`:feature:barcode:presentation`**
  - 新增輕量檔案 I/O 介面 `BackupDocumentIo`（於 `settings/` 或 `backup/` 套件）與 Android `ContentResolverBackupDocumentIo`（於 `Dispatchers.IO` 使用 `contentResolver.openOutputStream(uri)` / `openInputStream(uri)` 進行 UTF-8 讀寫，並妥善捕捉例外回傳 `Result<..., BarcodeBackupError>`），透過 Koin 注入至 `SettingsRoot`（而非直接把 `ContentResolver` 耦合進 `SettingsViewModel`）。
  - 在 `SettingsContract`：
    - `SettingsState` 新增 `val isBackupOperationInProgress: Boolean = false`
    - `SettingsAction` 新增 `OnExportBackupClick`、`OnExportJsonReady(val result: Result<String, BarcodeBackupError>)` 或由 `SettingsViewModel` 暫存待寫入 JSON，並在 `SettingsRoot` 完成 `CreateDocument` 後回報寫入結果：
      - 採用「**匯出先確認非空並產生 JSON → 發送 `LaunchExportDocument(suggestedFileName)` → 使用者選路徑後呼叫 `BackupDocumentIo.writeText(uri, pendingJson)` → 回報 `OnExportFinished`**」流程，優點是：本地 0 筆條碼時連 SAF 系統介面都不會跳出，直接顯示提示訊息。
      - 採用「**匯入直接發送 `LaunchImportDocument` → 使用者選檔後透過 `BackupDocumentIo.readText(uri)` 讀取 → 交給 `SettingsViewModel.onAction(OnImportContentLoaded(content))` → 呼叫 `barcodeBackupRepository.importBarcodes(content)`**」流程。
    - `SettingsEvent` 新增 `LaunchExportDocument(val suggestedFileName: String)` 與 `LaunchImportDocument`。
  - 新增共用 `BarcodeBackupUiMessageMapper`（將 `BarcodeImportSummary` 與 `BarcodeBackupError` 映射為 `UiText`），供 `SettingsViewModel` 與 `KardoListViewModel` 重用，避免重複撰寫匯入結果與錯誤文案轉換邏輯。
  - 在 `KardoListContract` / `KardoListViewModel` / `KardoListScreen`：
    - `KardoListState` 新增 `val isImportingBackup: Boolean = false`
    - `KardoListAction` 新增 `OnImportBackupClick`、`OnImportContentLoaded(val rawJson: String)`、`OnImportCancelled`、`OnImportIoError(val error: BarcodeBackupError)`
    - `KardoListEvent` 新增 `LaunchImportDocument` 與 `ShowMessage(val message: UiText)`
    - `KardoListViewModel` 注入 `BarcodeBackupRepository`（並於 `BarcodePresentationModule` 更新 DI 定義），處理忙碌狀態防連點與呼叫合併匯入；`KardoListRoot` 注入 `BackupDocumentIo`、加入 `SnackbarHost` 與 `ActivityResultContracts.OpenDocument()` launcher（接受相同的 `application/json`、`text/plain`、`application/octet-stream`）。
    - `KardoListScreen` 僅在 `!state.isLoading && state.items.isEmpty()` 時，於空狀態畫面顯示免費的「從備份檔匯入」`KardoButton`（不加鎖定或贊助檢查）；一旦有任何條碼即自動隱藏。
  - 在 `SettingsScreen` 於「小工具頂部膠囊自訂」卡片與底部版本資訊之間加入 Tactile Neo-Pop 風格的「資料備份」卡片（`KardoCard` + 並排或堆疊的「匯出備份」/「匯入備份」`KardoButton` + 忙碌指示器），不加任何鎖定標示或贊助判斷。

**替代方案考量：**
- *方案 B：匯入採覆蓋模式或讓使用者選擇模式* — 使用者已確認僅需「合併模式」，保留最簡 UI 與最低誤刪風險。
- *方案 C：直接把 `ContentResolver` 注入 `SettingsViewModel`* — 會讓 `SettingsViewModel` 依賴 Android Framework 且測試困難；改用 `BackupDocumentIo` 在 `SettingsRoot` 呼叫，讓 ViewModel 保持純粹可測。

### 2. 重複比對正規化規則

- `normalizeCodeForDedup(rawCode: String): String`：
  - `val trimmed = rawCode.trim()`
  - 若 `BarcodeTypeDetector.isCarrier(trimmed)` 為 `true`（即以 `/` 開頭），回傳 `trimmed.uppercase()`
  - 否則回傳 `trimmed`（Code 128 大小寫有意義，保留原大小寫）
- 比對條件：`item.id in existingIds || normalizedCode in existingCodes`
- 衝突處理：保留既有項目不覆蓋，避免使用者手動調整過的名稱、圖示或色票被舊備份蓋掉。

### 3. SAF MIME Type 與檔名策略

- 匯出：`ActivityResultContracts.CreateDocument("application/json")`，預設檔名 `kardo-backup-YYYYMMDD.json`（使用本地時區日期格式，例如 `kardo-backup-20261224.json`）。
- 匯入：`ActivityResultContracts.OpenDocument()`，傳入 `arrayOf("application/json", "text/plain", "application/octet-stream")`。
  - *理由*：Android 部分檔案管理員、Google Drive 或通訊軟體（如 LINE）下載的 `.json` 檔常被標記為 `text/plain` 或 `application/octet-stream`，放寬 MIME type 可避免檔案反灰無法選取。

### 4. ViewModel 待匯出狀態與防連點

- `SettingsViewModel` 以 `pendingExportJson: String?` 暫存剛產生的 JSON（於 `OnExportCancelled` / 寫入完成後立即清空），並透過 `isBackupOperationInProgress` 狀態鎖定兩個按鈕避免同時啟動多個 SAF 流程或重複寫入。
- 若匯出寫入期間 Activity 重建，SAF callback 不再觸發，`pendingExportJson` 清空且使用者可無副作用地重按匯出。

## Risks / Trade-offs

- **[損毀或非 UTF-8 檔案／超大檔案導致 OOM 或解析異常]** → 在 `BackupDocumentIo.readText` 限制最大讀取位元組上限（例如 5 MB），超過上限或發生 `IOException` 時直接回傳 `BarcodeBackupError.IO_ERROR`；所有 JSON 解析例外皆捕捉並轉為 `INVALID_FORMAT`，絕不崩潰。
- **[`kotlinx-serialization` 解析未預期 JSON 型別（如物件根節點錯誤或欄位為 null）]** → 以 `runCatching`（重新拋出 `CancellationException`）包覆 `decodeFromString`，並確保 `BarcodeBackupItemDto` 必填欄位有清晰驗證與 fallback 機制。
- **[備份檔含舊版本或未來版本的 `iconKey`/`toneKey`]** → 依設計回退至 `BarcodeIconKey.INVOICE` / `BarcodeToneKey.YELLOW`，確保向下／向上相容。
- **[使用者誤解「匯出不包含主題與贊助狀態」]** → 在「資料備份」卡片下方加上簡短副標說明（僅備份條碼清單；主題與贊助資格可於設定頁重新套用或透過恢復購買還原）。
