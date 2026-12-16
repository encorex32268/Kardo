# Tasks

## 1. 主題領域模型與持久化儲存（`:core:domain` & `:core:data`）

- [x] 1.1 於 `core/domain/src/main/kotlin/com/lihan/kardo/core/domain/` 建立 `ThemeMode.kt`（`SYSTEM`、`LIGHT`、`DARK`）與 `ThemePreferencesRepository.kt`（`observeThemeMode()`、`setThemeMode(mode)`），確認 `:core:domain` 編譯通過。
- [x] 1.2 於 `core/data/build.gradle.kts` 加入 `libs.androidx.datastore.preferences.core` 依賴，並於 `core/data/src/main/kotlin/com/lihan/kardo/core/data/repository/` 實作 `DataStoreThemePreferencesRepository`（含 `IOException` 與未知字串回退 `ThemeMode.SYSTEM`）及綁定至 `CoreDataModule.kt`。
- [x] 1.3 為 `DataStoreThemePreferencesRepository`（或 `ThemeMode` 解析邏輯）補上單元測試，驗證預設值、寫入讀取與無效字串回退 `ThemeMode.SYSTEM` 通過 `./gradlew :core:data:testDebugUnitTest`。

## 2. 設計系統圖示擴充（`:core:designsystem`）

- [x] 2.1 於 `core/designsystem/src/main/res/drawable/` 新增單色向量圖 `ic_sun.xml` 與 `ic_moon.xml`，並於 `KardoIcons.kt` 公開 `KardoIcons.Sun` 與 `KardoIcons.Moon`，確認 `:core:designsystem` 編譯與既有測試通過。

## 3. App 主題套用與 Edge-to-Edge 對比（`:app`）

- [x] 3.1 更新 `app/src/main/java/com/lihan/kardo/MainActivity.kt`：注入 `ThemePreferencesRepository`，依 `themeMode` 與 `isSystemInDarkTheme()` 計算 `darkTheme` 傳入 `KardoTheme(darkTheme = darkTheme)`，並透過 `DisposableEffect(darkTheme)` 呼叫 `enableEdgeToEdge` 更新 `statusBarStyle` 與 `navigationBarStyle`。

## 4. 主畫面右上角切換控制與單元測試（`:feature:barcode:presentation`）

- [x] 4.1 於 `feature/barcode/presentation/src/main/res/values/strings.xml` 新增 `cd_switch_to_light_theme` 與 `cd_switch_to_dark_theme` 無障礙說明字串。
- [x] 4.2 更新 `KardoHomeContract.kt`（新增 `themeMode: ThemeMode = ThemeMode.SYSTEM` 至 `KardoHomeState` 並同步更新 `equals`/`hashCode`，新增 `KardoHomeAction.OnToggleTheme(val currentlyDark: Boolean)`）與 `KardoHomeViewModel.kt`（注入 `ThemePreferencesRepository` 並處理切換寫入）。
- [x] 4.3 更新 `KardoHomeScreen.kt`：於 `KardoTopAppBar` 的 `actions` 右側（`KardoSyncChip` 旁）加入主題切換 `KardoIconButton`，依目前實際亮暗狀態顯示 `KardoIcons.Sun` 或 `KardoIcons.Moon` 並觸發 `OnToggleTheme`。
- [x] 4.4 建立 `FakeThemePreferencesRepository` 並更新 `KardoHomeViewModelTest.kt`，驗證預設 `ThemeMode.SYSTEM` 及 `OnToggleTheme` 切換亮色／暗色偏好，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。

## 5. 整合驗證

- [x] 5.1 執行 `./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug`，確認全部單元測試通過且 Debug APK 建置成功（exit code `0`）。
