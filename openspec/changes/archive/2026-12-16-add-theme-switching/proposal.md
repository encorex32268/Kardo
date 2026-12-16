# Proposal

## Why

Kardo 的 Tactile Neo-Pop 設計系統（`:core:designsystem`）已定義完整的亮色與暗色語意色票，但目前 `MainActivity` 僅固定跟隨系統深淺色（未傳入使用者覆寫設定），且 App 內未提供任何手動切換入口。使用者希望能在主畫面右上角直接一鍵切換亮暗色主題，並於重啟 App 後保留偏好設定。

## What Changes

- 於 `:core:domain` 新增 `ThemeMode`（`SYSTEM`、`LIGHT`、`DARK`）與 `ThemePreferencesRepository` 介面，並於 `:core:data` 實作基於 DataStore 的持久化儲存（`DataStoreThemePreferencesRepository`）。
- 於 `:core:designsystem` 的 `KardoIcons` 新增 `Sun` 與 `Moon` 單色向量圖示資源。
- 於 `:app`（`MainActivity`）訂閱 `ThemePreferencesRepository.observeThemeMode()`，依目前設定與 `isSystemInDarkTheme()` 計算實際 `darkTheme` 傳入 `KardoTheme`，並動態更新 `enableEdgeToEdge` 的系統狀態列與導覽列圖示對比色。
- 於 `KardoHomeScreen` 右上角 `KardoTopAppBar` 的 `actions`（`KardoSyncChip` 右側）新增主題切換 `KardoIconButton`（亮色模式顯示月亮圖示、暗色模式顯示太陽圖示），透過 `KardoHomeContract` 與 `KardoHomeViewModel` 點擊後立即在亮色與暗色間切換並寫入偏好設定。

## Capabilities

### New Capabilities

（無）

### Modified Capabilities

- `design-system`: 於 `KardoIcons` 擴充主題切換用單色向量圖示 `Sun` 與 `Moon`。
- `barcode`: 於 `KardoHomeScreen` 右上角新增亮暗色主題切換按鈕與本地偏好持久化行為。

## Impact

- 受影響模組：`:core:domain`、`:core:data`、`:core:designsystem`、`:feature:barcode:presentation`、`:app`。
- **Out of Scope**：桌面小工具 `KardoWidget` 維持依系統深淺色（`drawable-night`）與掃描優先純白條碼盒渲染，不受 App 內手動主題切換影響；本變更不另設獨立的設定頁面。
