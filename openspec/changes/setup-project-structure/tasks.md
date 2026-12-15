# Tasks

## 1. Version Catalog 與根目錄 Gradle 組態

- [x] 1.1 更新 `gradle/libs.versions.toml`，加入專案 SDK／App 中繼資料（`projectApplicationId`、`projectVersionName`、`projectMinSdkVersion`、`projectTargetSdkVersion`、`projectCompileSdkVersion`、`projectVersionCode`）、函式庫座標（Koin BOM/core/android/compose、Navigation Compose、Lifecycle Compose/SavedState、KotlinX Serialization 與 Coroutines、Room、KSP、Glance AppWidget/Material3、`android-desugarJdkLibs`、`kotlin-test`、`assertk`、`kotlinx-coroutines-test`）、`-gradlePlugin` 建置邏輯相依、Bundles（`koin`）與 Convention Plugin ID（`convention-*`），並確認 TOML 語法正確。
- [x] 1.2 更新 `settings.gradle.kts`，啟用 `TYPESAFE_PROJECT_ACCESSORS`，透過 `pluginManagement { includeBuild("build-logic") }` 納入 `build-logic`，並納入 `:app`、`:core:domain`、`:core:data`、`:core:database`、`:core:presentation`、`:core:designsystem`、`:feature:barcode:domain`、`:feature:barcode:data`、`:feature:barcode:presentation` 與 `:feature:widget`。
- [x] 1.3 更新根目錄 `build.gradle.kts`，以 `apply false` 宣告所有 Gradle plugins（`android.application`、`android.library`、`kotlin.jvm`、`kotlin.compose`、`kotlin.serialization`、`ksp`、`room`），並省略 `kotlin.android` 以配合 AGP 9.x Built-in Kotlin。

## 2. Build-Logic Convention Plugins

- [x] 2.1 建立 `build-logic/settings.gradle.kts`、`build-logic/gradle.properties` 與 `build-logic/convention/build.gradle.kts`，設定 `kotlin-dsl`、`compileOnly` Gradle plugin 相依、`validatePlugins { enableStricterValidation = true; failOnWarning = true }`，以及 `com.lihan.kardo.convention.*` plugin 註冊。
- [x] 2.2 在 `build-logic/convention/src/main/kotlin/com/lihan/kardo/convention/` 實作輔助工具（`ProjectExt.kt`、`PathUtil.kt`、`KotlinAndroid.kt`、`AndroidCompose.kt`），使用非泛型 `com.android.build.api.dsl.CommonExtension`、`JavaVersion.VERSION_17`、`JvmTarget.JVM_17` 與 `coreLibraryDesugaring`。
- [x] 2.3 實作 `JvmLibraryConventionPlugin`、`AndroidLibraryConventionPlugin`、`AndroidLibraryComposeConventionPlugin`、`AndroidFeatureConventionPlugin`、`AndroidApplicationConventionPlugin`、`AndroidApplicationComposeConventionPlugin` 與 `AndroidRoomConventionPlugin`（不套用 `org.jetbrains.kotlin.android`，並使用 `com.android.build.api.dsl.LibraryExtension`／`ApplicationExtension`），透過 `./gradlew :build-logic:convention:check` 驗證編譯通過。

## 3. Core 模組與基礎契約

- [x] 3.1 建立 `:core:domain`（`convention.jvm.library`），於 `com.lihan.kardo.core.domain` 實作 `Error`、`Result<D, E>`、`EmptyResult<E>`、`DataError`（`Network` 與 `Local`）與 `map`／`onSuccess`／`onFailure`／`asEmptyResult` 輔助函式，並在 `core/domain/src/test/kotlin` 撰寫所有 `Result` 輔助函式的單元測試；執行 `./gradlew :core:domain:test` 驗證通過。
- [x] 3.2 建立 `:core:data`（`convention.android.library`），於 `com.lihan.kardo.core.data.di` 建立 `coreDataModule` Koin 模組殼層。
- [x] 3.3 建立 `:core:database`（`convention.android.library` + `convention.android.room`），於 `com.lihan.kardo.core.database.di` 建立 `coreDatabaseModule` Koin 模組殼層。
- [x] 3.4 建立 `:core:designsystem`（`convention.android.library.compose`），將 `Color.kt`、`Theme.kt` 與 `Type.kt`（`KardoTheme` 殼層）從 `:app` 搬移至 `com.lihan.kardo.core.designsystem.theme`。
- [x] 3.5 建立 `:core:presentation`（`convention.android.library.compose`），實作 `UiText`、`ObserveAsEvents`、`DataError.toUiText()` 與對應的 `res/values/strings.xml` 錯誤字串資源；撰寫單元測試驗證 `DataError.Network` 與 `DataError.Local` 各項目皆映射至非零字串資源 ID，並透過 `./gradlew :core:presentation:testDebugUnitTest` 驗證通過。

## 4. Feature 模組骨架

- [x] 4.1 建立 `:feature:barcode:domain`（`convention.jvm.library`），僅相依於 `projects.core.domain`。
- [x] 4.2 建立 `:feature:barcode:data`（`convention.android.library`），相依於 `projects.core.domain`、`projects.core.data`、`projects.core.database` 與 `projects.feature.barcode.domain`，並於 `com.lihan.kardo.feature.barcode.data.di` 建立 `barcodeDataModule` Koin 殼層。
- [x] 4.3 建立 `:feature:barcode:presentation`（`convention.android.feature`），相依於 `projects.core.domain` 與 `projects.feature.barcode.domain`，建立 `barcodePresentationModule`、`@Serializable` 路由（`BarcodeGraphRoute`、`KardoHomeRoute`、`KardoListRoute`、`CreateEditRoute`），以及含佔位畫面的 `NavGraphBuilder.barcodeGraph(navController)`。
- [x] 4.4 建立 `:feature:widget`（`convention.android.library.compose`），相依於 `projects.core.domain`、`projects.core.data`、`projects.core.database`、`projects.core.designsystem`、`androidx-glance-appwidget`、`androidx-glance-material3` 與 `koin-android`，並於 `com.lihan.kardo.feature.widget.di` 建立 `widgetModule` Koin 殼層。

## 5. App 模組遷移、DI 與導覽接線

- [x] 5.1 更新 `app/build.gradle.kts`，套用 `libs.plugins.convention.android.application.compose` 並相依於 `:core:*`、`:feature:barcode:*`、`:feature:widget`、`libs.bundles.koin` 與 `libs.androidx.navigation.compose`；移除舊的 `app/src/main/java/com/lihan/kardo/ui/theme/` 目錄。
- [x] 5.2 在 `:app` 建立 `KardoApplication`，呼叫 `startKoin` 並設定 `androidLogger()`、`androidContext()` 與所有核心／功能 Koin 模組（`coreDataModule`、`coreDatabaseModule`、`barcodeDataModule`、`barcodePresentationModule`、`widgetModule`），並於 `app/src/main/AndroidManifest.xml` 註冊 `android:name=".KardoApplication"`。
- [x] 5.3 更新 `:app` 的 `MainActivity.kt`，使用來自 `:core:designsystem` 的 `KardoTheme` 包裹內容，並繪製以 `BarcodeGraphRoute` 為起點、掛載 `barcodeGraph(navController)` 的 `NavHost`。

## 6. 端對端驗證

- [x] 6.1 執行 `./gradlew :core:domain:test :core:presentation:testDebugUnitTest testDebugUnitTest` 並確認所有單元測試通過。
- [x] 6.2 執行 `./gradlew assembleDebug`，確認多模組專案可順利建置為 Debug APK，且無任何 Gradle／AGP 9.x Plugin 或相依邊界錯誤。
