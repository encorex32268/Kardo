# Proposal

## Why

Kardo 目前僅包含單一預設的 `:app` 範本模組，缺乏模組邊界、Convention Plugins、相依性注入（DI）與導覽基礎架構。在實作條碼儲存、Tactile Neo-Pop 介面與 Glance 桌面小工具之前，先行建立依功能分層的 Clean Architecture 多模組架構與基礎框架接線，能確保嚴格的層級隔離、零跨 Feature 耦合，並維持一致的建置組態。

## What Changes

- 新增 `:build-logic`（`:build-logic:convention`），提供適用於 AGP 9.x Built-in Kotlin 的 Gradle Convention Plugins（`jvm.library`、`android.library`、`android.library.compose`、`android.feature`、`android.application`、`android.application.compose`、`android.room`）。
- 將所有 SDK／專案版本、函式庫座標、相依性 Bundles 與 Plugin 別名集中管理於 `gradle/libs.versions.toml`，並在 `settings.gradle.kts` 啟用 `TYPESAFE_PROJECT_ACCESSORS`。
- 建立 `:core` 模組：
  - `:core:domain`（純 JVM：`Error`、`Result`、`EmptyResult`、`DataError` 與 `Result` 擴充輔助函式）
  - `:core:data`（Android 函式庫：`coreDataModule` Koin 模組殼層）
  - `:core:database`（Android 函式庫 + Room：`coreDatabaseModule` Koin 模組殼層）
  - `:core:presentation`（Android Compose 函式庫：`UiText`、`ObserveAsEvents`、`DataError.toUiText()` 與錯誤訊息字串資源）
  - `:core:designsystem`（Android Compose 函式庫：將基礎 `KardoTheme` 殼層從 `:app` 搬移至此）
- 建立 `:feature` 模組骨架：
  - `:feature:barcode:domain`（純 JVM）
  - `:feature:barcode:data`（Android 函式庫，含 `barcodeDataModule` Koin 模組殼層）
  - `:feature:barcode:presentation`（Android feature 模組，含 `barcodePresentationModule`、`@Serializable` 路由 `BarcodeGraphRoute`、`KardoHomeRoute`、`KardoListRoute`、`CreateEditRoute`，以及 `NavGraphBuilder.barcodeGraph`）
  - `:feature:widget`（Android Compose 函式庫 + Jetpack Glance 相依性，含 `widgetModule` Koin 模組殼層）
- 將 `:app` 遷移至 `convention.android.application.compose`，新增 `KardoApplication`（以 `startKoin` 組裝所有核心與功能模組）並於 `AndroidManifest.xml` 註冊，同時在 `MainActivity` 中接線 `NavHost` 與 `barcodeGraph`。
- **超出範圍（Out of Scope）**：完整的 Tactile Neo-Pop 設計 Tokens／UI 元件、Room `@Entity`／`@Dao`／`@Database` 資料表綱要定義、條碼產生／繪製邏輯、完整畫面 UI／ViewModel 實作，以及 Jetpack Glance `AppWidget` UI／Receiver 實作。

## Capabilities

### New Capabilities
- `project-structure`: 多模組 Gradle 專案配置（`:build-logic`、`:core:*`、`:feature:*`、`:app`）、嚴格的層級與 Feature 依賴邊界、AGP 9.x Convention Plugins，以及支援型別安全專案存取子的集中式 Version Catalog。
- `core-foundation`: 共用型別安全錯誤處理（`Result<D, E>`、`DataError`）、Presentation 工具（`UiText`、`ObserveAsEvents`、`DataError.toUiText()`）、搬移後的 `KardoTheme` 殼層、`KardoApplication` Koin DI 啟動組裝，以及型別安全 Compose Navigation 殼層（`barcodeGraph`）。

### Modified Capabilities
<!-- 無：openspec/specs/ 目前尚無既有規格 -->

## Impact

- **建置與組態**：`settings.gradle.kts`、根目錄 `build.gradle.kts`、`gradle/libs.versions.toml` 與新增的 `build-logic/` included build。
- **App 模組**：`app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`、`MainActivity.kt`、新增 `KardoApplication.kt`，以及將 `com.lihan.kardo.ui.theme` 搬移至 `:core:designsystem`。
- **新增相依套件**：Koin（`koin-bom`、`koin-core`、`koin-android`、`koin-androidx-compose`）、Compose Navigation（`navigation-compose`）、Lifecycle（`lifecycle-viewmodel-compose`、`lifecycle-runtime-compose`、`lifecycle-viewmodel-savedstate`）、KotlinX Serialization 與 Coroutines、Room + KSP、Jetpack Glance（`glance-appwidget`、`glance-material3`）、`android-desugarJdkLibs`，以及 `kotlin-test`／`assertk`／`kotlinx-coroutines-test`。
