# Spec Delta

## ADDED Requirements

### Requirement: App 亮暗色主題切換與持久化
App MUST 支援亮色與暗色主題即時切換並持久化使用者偏好，首次啟動預設跟隨系統深淺色（`ThemeMode.SYSTEM`）；切換控制項位於 `KardoHomeScreen` 頂部工具列右上角，且於任何主題下皆維持條碼掃描優先的純白底與深墨線條不變量。

#### Scenario: 首次啟動預設跟隨系統主題
- **WHEN** 使用者尚未手動切換過主題並開啟 App 時
- **THEN** App 依裝置系統深淺色設定套用對應的 `KardoTheme(darkTheme = ...)` 主題

#### Scenario: 主畫面右上角依目前主題顯示對應切換圖示
- **WHEN** `KardoHomeScreen` 處於淺色主題或深色主題顯示時
- **THEN** 頂部工具列右上角顯示 `KardoIconButton`；淺色主題下顯示月亮圖示並提供切換至深色之無障礙說明，深色主題下顯示太陽圖示並提供切換至淺色之無障礙說明

#### Scenario: 點擊右上角按鈕即時切換亮暗色並更新系統列對比
- **WHEN** 使用者在 `KardoHomeScreen` 點擊右上角主題切換按鈕時
- **THEN** 系統立即切換至相反的視覺主題（淺色切為深色，或深色切為淺色）、同步更新狀態列與導覽列圖示明暗對比，並將選擇寫入本地偏好持久化儲存，且條碼顯示區仍維持純白底（`#FFFFFF`）與深墨線條（`#18181B`）

#### Scenario: 重啟 App 後保留使用者切換的主題
- **WHEN** 使用者手動切換主題後關閉並重新啟動 App 時
- **THEN** App 讀取已儲存的 `ThemeMode` 偏好設定並套用先前選擇的亮色或暗色主題
