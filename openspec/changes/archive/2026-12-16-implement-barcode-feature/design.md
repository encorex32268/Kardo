# Design

## Context

請參閱 `proposal.md` 的背景動機與 `specs/barcode/spec.md` 的功能規格。現有專案已完成：
- 多模組依賴與 Convention Plugins（`:core:domain`、`:core:data`、`:core:database`、`:core:presentation`、`:core:designsystem`、`:feature:barcode:domain`、`:feature:barcode:data`、`:feature:barcode:presentation`、`:feature:widget`、`:app`）。
- `:core:domain` 定義了 `Result<D, E>`、`EmptyResult<E>`、`DataError.Local`；`:core:presentation` 定義了 `UiText` 與 `ObserveAsEvents`。
- `:core:designsystem` 已實作 Tactile Neo-Pop 主題與所有共用元件（`KardoTheme`、`KardoTopAppBar`、`KardoCard`、`KardoKeytagSlot`、`KardoAddSlot`、`KardoCheckbox`、`KardoTextField`、`KardoButton`、`KardoFloatingActionButton`、`KardoColorPicker`、`KardoSyncChip`、`KardoAutoDetectBadge`、`KardoCardIcon`、`KardoCardTone`）。
- `BarcodeNavigation.kt` 已定義 Type-safe routes（`BarcodeGraphRoute`、`KardoHomeRoute`、`KardoListRoute`、`CreateEditRoute(val barcodeId: String? = null)`），但目前僅掛載文字 Placeholder。

## Goals / Non-Goals

**Goals:**
- 於 `:feature:barcode:domain`（純 JVM 模組）建立領域模型、條碼類型自動偵測、寬鬆 Code 39 / Code 128 驗證、載具優先排序、ZXing 一維條碼矩陣編碼器，以及 `BarcodeRepository` / `WidgetSyncNotifier` 契約。
- 於 `:core:database` 建立 Room `KardoDatabase`（`BarcodeEntity`、`BarcodeDao`），並於 `:feature:barcode:data` 實作離線優先 `OfflineFirstBarcodeRepository`。
- 於 `:feature:widget` 註冊 `NoOpWidgetSyncNotifier` 作為最小 Koin 綁定，確保全 App DI 圖可完整解析。
- 於 `:feature:barcode:presentation` 依照 MVI 規範實作 `KardoHome`、`KardoList`、`CreateEdit` 三個畫面（Root/Screen 拆分、State/Action/Event、ViewModel + `SavedStateHandle`）、`BarcodeCanvas` / `BarcodeDisplayCard` 共用元件，以及 `BarcodeNavigation.kt` 整合。
- 依照 `.agents/skills/android-unit-testing/SKILL.md` 對抗式測試方法論，使用 Fake 取代 Mock 撰寫 Domain / Data / Presentation 單元測試。

**Non-Goals:**
- 不實作 Glance 桌面小工具 UI（`KardoWidget`）與 `GlanceAppWidget` 更新邏輯（將由獨立的 widget change 實作）。
- 不實作相機條碼掃描（CameraX / ML Kit）；條碼內容由使用者輸入。
- 不實作拖曳排序或雲端同步。

## Decisions

### 1. 條碼編碼引擎選用純 JVM `com.google.zxing:core`
- **決策**：於 `gradle/libs.versions.toml` 加入 `com.google.zxing:core:3.5.3`（供 `:feature:barcode:domain` 依賴），透過 `Code39Writer` 與 `Code128Writer` 實作 `ZxingBarcodeMatrixEncoder`，輸出 `BooleanArray`（`true` 代表深墨線條、`false` 代表純白間隔）。
- **理由**：`zxing:core` 為純 JVM 函式庫，不依賴 Android `Bitmap`，可直接於 `:feature:barcode:domain` 的 JVM 單元測試中驗證，且未來 `:feature:widget` 也能共用同一份編碼邏輯產出 Bitmap。
- **替代方案**：手寫 Code 39 / Code 128 編碼查表（開發與驗證校驗碼成本高且易出錯）。

### 2. 自動判斷與寬鬆格式驗證（`BarcodeTypeDetector` & `BarcodeValidator`）
- **決策**：
  - `BarcodeTypeDetector` 先執行 `trim()`，以 `/` 開頭判定為 `BarcodeFormat.CODE_39`（`isCarrier = true`），否則為 `BarcodeFormat.CODE_128`（`isCarrier = false`）。
  - `BarcodeValidator` 驗證規則：
    - `title` 修剪後不可為空（`EMPTY_TITLE`）。
    - `code` 修剪後不可為空（`EMPTY_CODE`）。
    - `CODE_39`：轉大寫後驗證每字元皆屬於 Code 39 合法字元集（`0-9`、`A-Z`、`-`、`.`、空白、`$`、`/`、`+`、`%`），**不強制 8 碼**（`INVALID_CODE39_CHAR`）。
    - `CODE_128`：驗證每字元皆屬於可列印 ASCII（`0x20..0x7E`），排除中文與 Emoji（`INVALID_CODE128_CHAR`）。
- **理由**：台灣電子發票載具標準格式為 `/` 開頭的 Code 39，寬鬆字元驗證可相容測試碼與不同長度載具，同時防止無法編碼的字元導致 ZXing 拋出例外。

### 3. 排序規則與資料庫設計（`BarcodeSorter` & Room `KardoDatabase`）
- **決策**：
  - `:core:database` 建立 `BarcodeEntity`（`barcodes` 資料表，欄位：`id: String` PK、`title: String`、`code: String`、`iconKey: String`、`toneKey: String`、`isSelectedForWidget: Boolean`、`createdAtEpochMillis: Long`）與 `BarcodeDao`（`Flow<List<BarcodeEntity>>`、`upsert`、`deleteById`、`updateSelectedForWidget`）。
  - **不儲存 `isCarrier` 或 `barcodeFormat` 於資料庫**：由 `BarcodeMappers` 於讀取時透過 `BarcodeTypeDetector` 衍生，維持單一真實來源；未知的 `iconKey` / `toneKey` 安全回退至預設值（`Invoice` / `Yellow`）。
  - `BarcodeSorter` 於 `OfflineFirstBarcodeRepository` 輸出前統一排序：發票載具（`isCarrier == true`）優先，其餘依 `createdAtEpochMillis` 升冪排列（不限勾選數量）。
- **理由**：`isCarrier` 完全衍生自 `code`，不冗餘儲存可避免資料不一致；`BarcodeSorter` 集中於 Repository 可確保 App 與未來 Widget 讀到完全一致的順序。

### 4. 小工具同步通知契約（`WidgetSyncNotifier`）
- **決策**：於 `:feature:barcode:domain` 定義 `interface WidgetSyncNotifier { suspend fun notifyWidgetDataChanged() }`，由 `OfflineFirstBarcodeRepository` 在 `upsertBarcode`、`deleteBarcode`、`setSelectedForWidget` 成功後呼叫；於 `:feature:widget` 暫時以 `NoOpWidgetSyncNotifier` 實作並綁定至 `widgetModule`。
- **理由**：解耦 `:feature:barcode:data` 與 Glance 實作細節，讓 Barcode Feature 可獨立完成並通過 Koin DI 整合。

### 5. MVI 架構、狀態保留與共用條碼畫布（`:feature:barcode:presentation`）
- **決策**：
  - 遵循 `android-presentation-mvi`、`android-compose-architecture` 與 `android-compose-components`：
    - 每個畫面拆分為 `*Root`（注入 `koinViewModel()`、收集 `StateFlow` 與 `ObserveAsEvents`）與無狀態 `*Screen`（接收 `State` 與 `onAction` lambda）。
    - **條碼畫布元件**：`BarcodeCanvas` 接收 `BooleanArray` 模組陣列並以 Compose `Canvas` 繪製（純白底＋深墨 `#18181B` 長條，無左右靜默區裁切問題）；`BarcodeDisplayCard` 封裝 `KardoCard(variant = KardoCardVariant.BarcodeBox)`，左上顯示 `title`、右上顯示 `code`（`Space Mono`）、下方顯示 `BarcodeCanvas`，**不顯示分類 Tag**。
    - **Icon / Tone 映射**：於 `:feature:barcode:presentation` 提供純映射函式將 `BarcodeIconKey` ↔ `KardoCardIcon`、`BarcodeToneKey` ↔ `KardoCardTone`，維持 `:feature:barcode:domain` 純 JVM 無 Android/Compose 依賴。
    - **`CreateEditViewModel` 與 `SavedStateHandle`**：透過 `SavedStateHandle.toRoute<CreateEditRoute>()` 取得 `barcodeId`（或直接讀取 `barcodeId` 鍵），並將表單草稿欄位保存於 `SavedStateHandle` 以支援 Process Death 還原。
    - **`KardoHomeViewModel`**：記住使用者當前選中的 `activeBarcodeId`；當清單更新或當前選中項目被移除／取消勾選時，自動回退至第一個已選取項目（若清單為空則為 `null`）。

## Risks / Trade-offs

- **[Risk] ZXing `Code128Writer` / `Code39Writer` 對特定超長字串或邊界字元可能拋出 `IllegalArgumentException`** → Mitigation：`BarcodeValidator` 在進入編碼前先行攔截非法字元與空白；`ZxingBarcodeMatrixEncoder` 內部以 `runCatching` 保護並於失敗時回傳 `Result.Error(BarcodeValidationError.ENCODING_FAILED)`，確保不會閃退。
- **[Risk] `BarcodeKeytagSlot` 與 `KardoCheckbox` 需嚴格對齊 `:core:designsystem` 既有 API** → Mitigation：實作前先確認 `KardoCardIcon`、`KardoCardTone`、`KardoKeytagSlot`、`KardoAddSlot`、`KardoCard`、`KardoCheckbox` 等簽章，完全重用而不重複造輪子。
- **[Risk] `KardoDatabase` 採 `exportSchema = false` 或需設定 schema 目錄** → Mitigation：先檢查 `AndroidRoomConventionPlugin.kt` 的 Room 設定，遵循專案既有的 Room convention plugin 配置。
