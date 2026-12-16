# Design

## Context

`MainActivity` 目前直接呼叫 `KardoTheme {}`（預設依 `isSystemInDarkTheme()` 決定深淺色），並於 `onCreate` 呼叫一次 `enableEdgeToEdge()`。`:core:designsystem` 已具備完整的 Light/Dark 語意色票與 `KardoIconButton` 元件；`:core:data` 目前僅有空的 `coreDataModule`，而 `androidx-datastore-preferences-core` 已納入 `gradle/libs.versions.toml`。變更動機見 `proposal.md`。

## Goals / Non-Goals

**Goals:**
- 在 `:core:domain` 定義純 Kotlin 的 `ThemeMode` 與 `ThemePreferencesRepository` 契約，供 `:app` 與 `:feature:barcode:presentation` 共用而不產生循環依賴。
- 在 `:core:data` 以 Preferences DataStore 實作主題偏好持久化，並註冊於 `coreDataModule`。
- 在 `MainActivity` 即時反應 `ThemeMode` 變更，並同步調整 `enableEdgeToEdge` 的狀態列與導覽列圖示明暗對比。
- 在 `KardoHomeScreen` 右上角提供單鍵切換按鈕，依目前實際顯示的視覺主題立即切換為相反模式。

**Non-Goals:**
- 不提供三段式選單（設定頁或下拉選單讓使用者手動選回「跟隨系統」）；首次啟動預設為 `SYSTEM`，點擊後直接於 `LIGHT` 與 `DARK` 之間切換。
- 不修改 `KardoWidget` 的深淺色行為（維持依系統夜間模式資源渲染）。

## Decisions

### 1. 主題模式定義與單鍵切換邏輯
- **決定**：於 `core/domain/src/main/kotlin/com/lihan/kardo/core/domain/ThemeMode.kt` 定義 `enum class ThemeMode { SYSTEM, LIGHT, DARK }`，並於 `ThemePreferencesRepository` 提供 `observeThemeMode(): Flow<ThemeMode>` 與 `setThemeMode(mode: ThemeMode)`。
- **切換行為**：在 `KardoHomeScreen` 讀取目前實際呈現的暗色狀態（由 `ThemeMode` 與 `isSystemInDarkTheme()` 解析出的 `isDarkTheme: Boolean`），點擊時送出 `KardoHomeAction.OnToggleTheme(currentlyDark = isDarkTheme)`；`KardoHomeViewModel` 收到後寫入 `if (action.currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK`。
- **替代方案**：若採 `SYSTEM -> LIGHT -> DARK` 三態循環，在系統剛好為暗色時，從 `SYSTEM` 切到 `DARK` 會讓使用者感覺「點了沒反應」；採依當前視覺狀態直接切換可確保每次點擊皆有即時回饋。

### 2. DataStore 持久化置於 `:core:data`
- **決定**：於 `core/data/build.gradle.kts` 加入 `libs.androidx.datastore.preferences.core`，實作 `DataStoreThemePreferencesRepository`（儲存於 `kardo_theme_prefs.preferences_pb`，key 為 `stringPreferencesKey("theme_mode")`），並於 `coreDataModule` 提供單例綁定。讀取時若遇 `IOException` 或未知字串則回退為 `ThemeMode.SYSTEM`。
- **原因**：`:app` 與 `:feature:barcode` 皆已依賴 `:core:domain`／`:core:data`，集中於 `:core:data` 可讓 `MainActivity` 與 `KardoHomeViewModel` 共享同一份 DataStore 實例，避免多實例讀寫衝突。

### 3. Edge-to-Edge 系統列圖示動態對比
- **決定**：在 `MainActivity` 透過 `koinInject<ThemePreferencesRepository>()` 並以 `collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)` 取得 `themeMode`，計算 `darkTheme = when (themeMode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }`，再透過 `DisposableEffect(darkTheme)` 呼叫 `enableEdgeToEdge(statusBarStyle = ..., navigationBarStyle = ...)`（深色主題使用 `SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)`，淺色主題使用 `SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)`）。
- **原因**：手動切至與系統相反的主題時，若未同步更新 `SystemBarStyle`，狀態列時間與圖示會與背景同色而難以辨識。

### 4. 主畫面右上角工具列配置與圖示
- **決定**：於 `:core:designsystem` 新增單色向量圖 `ic_sun.xml` 與 `ic_moon.xml` 並公開為 `KardoIcons.Sun` 與 `KardoIcons.Moon`。在 `KardoHomeScreen` 的 `KardoTopAppBar` `actions` 區塊中，將 `KardoSyncChip` 與主題切換 `KardoIconButton` 並排呈現（`KardoIconButton` 位於最右側），依目前視覺主題顯示 `KardoIcons.Sun`（目前為暗色，提示切換至淺色）或 `KardoIcons.Moon`（目前為亮色，提示切換至深色）。
- **原因**：沿用現有 `KardoIconButton` 可直接獲得 Tactile Neo-Pop 邊框、硬陰影、48dp 觸控熱區與深淺色文字對比。

## Risks / Trade-offs

- [冷啟動瞬間短暫顯示系統主題] DataStore 非同步讀取完成前，`initialValue = ThemeMode.SYSTEM` 可能在「系統與使用者設定相反」時出現極短暫閃動 → 本機 Preferences DataStore 檔案極小且讀取快速，後續如有需要可於 SplashScreen 階段預讀，現階段不額外阻塞首幀繪製。
- [重複點擊競態] 快速連點切換按鈕時可能觸發多次 DataStore 寫入 → `DataStore.edit` 具序列化保證，且每次皆依當下 `currentlyDark` 寫入目標枚舉值，狀態最終一致。
