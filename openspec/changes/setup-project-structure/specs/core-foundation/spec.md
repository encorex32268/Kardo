# Spec Delta

## Purpose

定義跨 `:core:*`、`:feature:*` 與 `:app` 的基礎共用契約與執行期接線，包含型別安全錯誤處理、UI 文字與事件工具、佈景主題殼層、相依性注入組裝與型別安全導覽。

## ADDED Requirements

### Requirement: Typed Result and DataError contract in core domain
`:core:domain` SHALL 提供泛型的 `Result<D, E : Error>` 包裝型別、`EmptyResult<E>`、`DataError`（包含 `Network` 與 `Local` 錯誤類別），以及可串接的輔助函式（`map`、`onSuccess`、`onFailure`、`asEmptyResult`）。

#### Scenario: Result 轉換保留錯誤並映射成功數值
- **WHEN** 對 `Result.Success` 或 `Result.Error` 呼叫 `map`、`onSuccess`、`onFailure` 或 `asEmptyResult`
- **THEN** `Result.Success` 會執行 `map`／`onSuccess` 並回傳轉換後資料同時略過 `onFailure`；`Result.Error` 會執行 `onFailure` 並原封不動傳遞原始錯誤，不會執行 `map`／`onSuccess`

### Requirement: Shared UI text and one-time event utilities in core presentation
`:core:presentation` SHALL 提供 `UiText`（支援動態字串與 Android 字串資源）、用於生命週期感知 `Flow` 收集的 `ObserveAsEvents`，以及將所有 `DataError` 映射至本地化字串資源的 `DataError.toUiText()`。

#### Scenario: DataError 值映射至使用者可見的字串資源
- **WHEN** 對任一 `DataError.Network` 或 `DataError.Local` 呼叫 `toUiText()`
- **THEN** 回傳參照 `:core:presentation` 中有效字串資源的 `UiText.StringResource`

### Requirement: Shared theme shell in core designsystem
`:core:designsystem` SHALL 擁有共用的 `KardoTheme` Compose 佈景主題殼層，使 `:app` 與各 Feature 的 presentation 模組共用單一主題進入點。

#### Scenario: App 與 Feature 模組從 core designsystem 取得 KardoTheme
- **WHEN** `:app` 繪製根層 UI
- **THEN** 從 `:core:designsystem` 匯入 `KardoTheme`，且 `:app` 內不再保留重複的 theme 套件

### Requirement: Koin dependency injection assembly at app startup
`:app` SHALL 於 `KardoApplication.onCreate()` 初始化 Koin 一次，並組裝來自 `:core:data`、`:core:database`、`:feature:barcode:data`、`:feature:barcode:presentation` 與 `:feature:widget` 的 Koin 模組。

#### Scenario: 應用程式啟動時完成 Koin 容器初始化
- **WHEN** Android 應用程式啟動 `KardoApplication`（於 `AndroidManifest.xml` 中透過 `android:name=".KardoApplication"` 註冊）
- **THEN** `startKoin` 會註冊 `coreDataModule`、`coreDatabaseModule`、`barcodeDataModule`、`barcodePresentationModule` 與 `widgetModule`，且不發生缺少定義的錯誤

### Requirement: Type-safe Compose Navigation shell
`:feature:barcode:presentation` SHALL 定義 `@Serializable` 導覽路由（`BarcodeGraphRoute`、`KardoHomeRoute`、`KardoListRoute`、`CreateEditRoute`）與 `NavGraphBuilder.barcodeGraph` 擴充函式，並接線至 `:app` 的根層 `NavHost`。

#### Scenario: App 啟動並進入條碼導覽圖
- **WHEN** `MainActivity` 繪製其根層 `NavHost`
- **THEN** `NavHost` 以 `BarcodeGraphRoute` 作為起點，並透過 `barcodeGraph` 解析 `KardoHomeRoute`、`KardoListRoute` 與 `CreateEditRoute(barcodeId: String? = null)`
