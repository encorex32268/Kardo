# Tasks

## 1. 依賴設定與 Domain 層實作 (`:feature:barcode:domain`)

- [x] 1.1 於 `gradle/libs.versions.toml` 新增 `zxing-core`（`com.google.zxing:core:3.5.3`）並於 `feature/barcode/domain/build.gradle.kts` 加入依賴，確認 `./gradlew :feature:barcode:domain:compileKotlin` 建置成功。
- [x] 1.2 於 `:feature:barcode:domain`（`com.lihan.kardo.feature.barcode.domain.model`）實作 `BarcodeItem`、`BarcodeFormat`（`CODE_39`、`CODE_128`）、`BarcodeIconKey`（6 種）、`BarcodeToneKey`（10 種）與 `BarcodeValidationError : Error`，並移除佔位檔 `BarcodePlaceholder.kt`。
- [x] 1.3 於 `:feature:barcode:domain` 實作 `BarcodeTypeDetector`、`BarcodeValidator`、`BarcodeSorter`、`BarcodeMatrixEncoder` 與 `ZxingBarcodeMatrixEncoder`，並以對抗式單元測試（`BarcodeTypeDetectorTest`、`BarcodeValidatorTest`、`BarcodeSorterTest`、`ZxingBarcodeMatrixEncoderTest`，含空白、中文、Emoji、大小寫、非法字元與超長字串）驗證 `./gradlew :feature:barcode:domain:test` 全部通過。
- [x] 1.4 於 `:feature:barcode:domain` 定義 `BarcodeRepository` 與 `WidgetSyncNotifier` 介面契約，確認純 JVM 模組無任何 Android 或 Compose 依賴。

## 2. Room 資料庫與 Data 層 (`:core:database`、`:feature:barcode:data`、`:feature:widget`)

- [x] 2.1 於 `:core:database` 實作 `BarcodeEntity`（`barcodes` 資料表）、`BarcodeDao`、`KardoDatabase`（v1）並更新 `CoreDatabaseModule.kt` 註冊 Room DB 與 DAO，確認 `./gradlew :core:database:compileDebugKotlin` 成功。
- [x] 2.2 於 `:feature:barcode:data` 實作 `BarcodeMappers`（含未知 key 安全回退）與 `OfflineFirstBarcodeRepository`（整合 `BarcodeSorter`、以 `Result<T, DataError.Local>` 封裝錯誤並於異動後呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()`），並更新 `BarcodeDataModule.kt` 註冊綁定。
- [x] 2.3 使用 `FakeBarcodeDao` 與 `FakeWidgetSyncNotifier` 撰寫 `BarcodeMappersTest` 與 `OfflineFirstBarcodeRepositoryTest`，驗證排序規則、錯誤包裝、未知 enum key 回退與同步通知觸發次數，確認 `./gradlew :feature:barcode:data:testDebugUnitTest` 通過。
- [x] 2.4 於 `:feature:widget` 新增 `NoOpWidgetSyncNotifier` 實作並於 `WidgetModule.kt` 綁定為 `WidgetSyncNotifier`，確保全 App Koin DI 依賴可完整解析。

## 3. Presentation 層共用元件、Strings 與 MVI 畫面 (`:feature:barcode:presentation`)

- [x] 3.1 於 `feature/barcode/presentation/src/main/res/values/strings.xml` 建立所有 UI 與無障礙字串資源，並實作 `BarcodeIconMapper` / `BarcodeToneMapper`、`BarcodeCanvas` 與 `BarcodeDisplayCard`（純白底 `#FFFFFF`＋深墨線條 `#18181B`、右上角顯示條碼文字、不顯示分類 Tag），附帶 Light/Dark `@Preview`。
- [x] 3.2 實作 `KardoHomeState`、`KardoHomeAction`、`KardoHomeEvent`、`KardoHomeViewModel` 與 `KardoHomeRoot`/`KardoHomeScreen`（上條碼下選單水平滾動槽位、尾端 `+` 槽位、空狀態導覽至清單、點擊槽位即時切換），附帶空狀態／有項目／多槽位 Light/Dark `@Preview`。
- [x] 3.3 實作 `KardoListState`、`KardoListAction`、`KardoListEvent`、`KardoListViewModel` 與 `KardoListRoot`/`KardoListScreen`（不限數量勾選、`KardoSyncChip` 已選數量、點擊項目編輯、右下角 FAB `+` 新增），附帶空清單／多項目 Light/Dark `@Preview`。
- [x] 3.4 實作 `CreateEditState`、`CreateEditAction`、`CreateEditEvent`、`CreateEditViewModel`（搭配 `SavedStateHandle` 保留 `barcodeId` 與表單草稿）與 `CreateEditRoot`/`CreateEditScreen`（Icon 與 10 色自選 → 內容輸入與 `KardoAutoDetectBadge` → `PreviewCard` 即時條碼預覽、編輯模式刪除確認對話框），附帶新增／編輯／錯誤狀態 Light/Dark `@Preview`。
- [x] 3.5 更新 `BarcodeNavigation.kt` 替換既有 3 個 Placeholder 畫面為 `KardoHomeRoot`、`KardoListRoot`、`CreateEditRoot`，並更新 `BarcodePresentationModule.kt` 註冊 3 個 ViewModel 與 `ZxingBarcodeMatrixEncoder`。

## 4. Presentation 層單元測試與全專案驗證

- [x] 4.1 使用 `FakeBarcodeRepository`、`UnconfinedTestDispatcher` 與 `SavedStateHandle` 撰寫 `KardoHomeViewModelTest`、`KardoListViewModelTest` 與 `CreateEditViewModelTest`（涵蓋空狀態、槽位切換與回退、選取同步、自動偵測、驗證錯誤阻止儲存、編輯與刪除流程），確認 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。
- [x] 4.2 執行 `./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug`，確認全專案所有單元測試通過且 `:app` 建置成功。
