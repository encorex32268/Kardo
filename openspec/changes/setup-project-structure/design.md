# Design

## Context

動機請參閱 [proposal.md](file:///Users/lihan/AndroidStudioProjects/Kardo/openspec/changes/setup-project-structure/proposal.md)，規範性需求請參閱 [specs/project-structure/spec.md](file:///Users/lihan/AndroidStudioProjects/Kardo/openspec/changes/setup-project-structure/specs/project-structure/spec.md) 與 [specs/core-foundation/spec.md](file:///Users/lihan/AndroidStudioProjects/Kardo/openspec/changes/setup-project-structure/specs/core-foundation/spec.md)。

目前專案使用 Gradle `9.6.0`、AGP `9.5.3`、Kotlin `2.2.10`、Compose BOM `2026.02.01`、Daemon JVM `25`、`minSdk = 24`、`compileSdk = 37`、`targetSdk = 37`、`applicationId = "com.lihan.kardo"`，且僅有單一 `:app` 範本模組。

## Goals / Non-Goals

**Goals:**
- 建立完整的 `:build-logic`、`:core:*`、`:feature:barcode:*`、`:feature:widget` 與 `:app` 模組配置及嚴格的相依性邊界。
- 提供相容於 AGP 9.x 的 Convention Plugins 與集中管理的 `gradle/libs.versions.toml`（搭配 `TYPESAFE_PROJECT_ACCESSORS`）。
- 接線基礎執行期設施（`Result`/`DataError`、`UiText`/`ObserveAsEvents`、`KardoTheme` 殼層、`KardoApplication` Koin 組裝與 `NavHost` + `barcodeGraph` 導覽殼層），確保應用程式可建置、通過單元測試並正常啟動。

**Non-Goals:**
- 實作 Tactile Neo-Pop 設計 Tokens、自訂字體或 UI 元件（將於專屬的 Design System 變更中處理）。
- 定義 Room `@Entity`、`@Dao` 或 `@Database` 資料表綱要（將於條碼持久化變更中處理）。
- 實作條碼產生／繪製、完整畫面的 MVI ViewModel／UI，或 Glance `AppWidget` UI／Receiver。

## Decisions

### 1. 共用 `:core:database` 而非 `:feature:barcode:database`
- **決策**：將 Room 資料庫基礎設施放置於 `:core:database`，而非 `:feature:barcode:database`。
- **理由**：`:feature:barcode:data` 與 `:feature:widget` 皆需要讀取或觀察條碼資料，以維持桌面小工具與 App 的即時同步。由於 Feature 模組之間不可互相依賴，透過 `:core:database` 共用持久化層可確保 Feature 隔離性。
- **替代方案**：建立 `:feature:barcode:database` 並讓 `:feature:widget` 相依於它 — 因會造成跨 Feature 相依而排除。

### 2. Convention Plugins 適配 AGP 9.5.3 Built-in Kotlin
- **決策**：在 `AndroidApplicationConventionPlugin` 與 `AndroidLibraryConventionPlugin` 中不套用 `org.jetbrains.kotlin.android`；使用非泛型的 `com.android.build.api.dsl.CommonExtension`，並從 `com.android.build.api.dsl.LibraryExtension` 匯入 `LibraryExtension`。
- **理由**：AGP 9.x 預設啟用 Built-in Kotlin，若同時套用 `org.jetbrains.kotlin.android` 會導致 Plugin 衝突錯誤；同時 AGP 9.x 已移除 `CommonExtension` 的 6 個泛型參數。純 JVM 模組（`JvmLibraryConventionPlugin`）則維持套用 `org.jetbrains.kotlin.jvm`。
- **替代方案**：透過 `gradle.properties` 關閉 AGP Built-in Kotlin — 為符合 AGP 9.x 預設行為而排除。

### 3. Java 17 位元組碼目標與 Core Library Desugaring
- **決策**：全模組統一設定 `JavaVersion.VERSION_17`、`JvmTarget.JVM_17` 與 `isCoreLibraryDesugaringEnabled = true`（搭配 `android-desugarJdkLibs`），並維持 `minSdk = 24`、`compileSdk = 37`、`targetSdk = 37`。
- **理由**：符合 `android-module-structure` skill 規範，並確保在 Daemon JVM 25 環境下，`minSdk = 24` 仍可使用現代 `java.time` 與 JDK API。

### 4. 離線優先的 `:core:data`（不引入 Ktor）
- **決策**：本次變更不在 `libs.versions.toml` 或 `:core:data` 加入 Ktor HTTP 客戶端相依套件。
- **理由**：Kardo 為離線優先的本地條碼與桌面小工具應用程式，無後端 API 需求，加入 Ktor 只會產生未使用的相依性。

### 5. 套件命名、DI 模組與導覽殼層
- **決策**：
  - 透過 `pathToPackageName()` 統一命名空間：`com.lihan.kardo.<module.path>`（例如 `com.lihan.kardo.core.domain`、`com.lihan.kardo.feature.barcode.presentation`）。
  - Koin 模組：`coreDataModule`、`coreDatabaseModule`、`barcodeDataModule`、`barcodePresentationModule`、`widgetModule`，於 `:app` 的 `KardoApplication` 統一組裝。
  - `:feature:barcode:presentation` 的導覽路由：`@Serializable data object BarcodeGraphRoute`、`KardoHomeRoute`、`KardoListRoute` 與 `@Serializable data class CreateEditRoute(val barcodeId: String? = null)`，透過 `NavGraphBuilder.barcodeGraph(navController)` 暴露並搭配最小佔位 Composable 畫面。
- **理由**：建立符合 `KardoSpec.md` 的畫面導覽圖（`KardoScreen` -> `KardoListScreen` -> `CreateEditScreen`），同時維持 `:app` 與具體畫面實作解耦。

### 6. `:feature:widget` 模組組態
- **決策**：`:feature:widget` 套用 `convention.android.library.compose`，加入 `androidx-glance-appwidget`、`androidx-glance-material3` 與 `koin-android`，且僅相依於 `:core:domain`、`:core:data`、`:core:database` 與 `:core:designsystem`。
- **理由**：Glance 使用專屬的 Compose 執行期（`androidx.glance.*`），不需要 `:feature:barcode:presentation` 或 `navigation-compose`。

## Risks / Trade-offs

- **AGP 9.5.3 + Kotlin 2.2.10 + KSP / Room Plugin 相容性** → 在實作階段透過 `./gradlew assembleDebug` 驗證 `:build-logic` 與 `:core:database` 可正常編譯，並於 `libs.versions.toml` 鎖定相容的 `ksp` 與 `room` 版本。
- **Plugin 驗證（`:build-logic:convention` 啟用 `validatePlugins` 嚴格模式）** → 確保 Convention Plugin 類別的套件宣告與 `build-logic/convention/build.gradle.kts` 中的 `implementationClass` 一致，使 Gradle plugin 驗證無警告通過。

## Migration Plan

1. 新增 `build-logic/`，並更新 `gradle/libs.versions.toml`、`settings.gradle.kts` 與根目錄 `build.gradle.kts`。
2. 建立 `:core:*` 模組，並將 `app/src/main/java/com/lihan/kardo/ui/theme/{Color,Theme,Type}.kt` 搬移至 `:core:designsystem` 的 `com.lihan.kardo.core.designsystem.theme`。
3. 建立 `:feature:barcode:*` 與 `:feature:widget` 模組骨架。
4. 更新 `:app`（`build.gradle.kts`、`KardoApplication.kt`、`AndroidManifest.xml`、`MainActivity.kt`），並移除舊的 `app/src/main/java/com/lihan/kardo/ui/theme/` 檔案。
5. 執行 `./gradlew :core:domain:test`、`./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug` 進行驗證。
