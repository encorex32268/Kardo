# Spec Delta

## ADDED Requirements

### Requirement: CreateEditScreen 圖示快速選擇列、BottomSheet 選擇器與排序規則
`CreateEditScreen` 的「圖示與顏色」區塊 SHALL 呈現 5 個快速圖示槽位與尾端 1 個 `+` 虛線方框（點擊開啟 BottomSheet 選擇器顯示全部 24 種圖示）；無論於快速選擇列或 BottomSheet 內，圖示皆 MUST 依「載具第一 ＞ 使用者選的 ＞ 其他」順序排列。

#### Scenario: 快速圖示列顯示前 5 個圖示與尾端加號方框
- **WHEN** 使用者開啟 `CreateEditScreen`（新增或編輯模式）時
- **THEN** 「圖示與顏色」區塊的圖示列依序顯示排序後的前 5 個 `KardoCardIcon` 槽位，並於最右側顯示 1 個 `+` 虛線方框

#### Scenario: 圖示依「載具第一 ＞ 使用者選的 ＞ 其他」排序
- **WHEN** 目前選中圖示為非載具圖示（例如 `Coffee` 或 `Gym`）時
- **THEN** 排序後第 1 個固定為 `Invoice`（載具），第 2 個為使用者當前選中的圖示，第 3 個起為其餘圖示依預設順序排列；當目前選中圖示為 `Invoice` 時，維持預設順序且 `Invoice` 仍位於第 1 個

#### Scenario: 點擊尾端加號方框開啟 BottomSheet 並顯示全部圖示
- **WHEN** 使用者點擊圖示列尾端的 `+` 虛線方框時
- **THEN** 畫面彈出 `ModalBottomSheet` 以 4 欄網格展示全部 24 種排序後的圖示（僅顯示圖示槽位，不顯示文字標籤），並標示當前選中圖示的選中態與對應卡片色票

#### Scenario: 於 BottomSheet 點選圖示後更新選取並即時反映於快速列
- **WHEN** 使用者在 BottomSheet 中點擊任一圖示（例如 `Dumbbell`）時
- **THEN** 系統將 `selectedIcon` 更新為該圖示、關閉 BottomSheet，並將該圖示立即顯示於快速圖示列的第 2 位（`Invoice` 之後）
