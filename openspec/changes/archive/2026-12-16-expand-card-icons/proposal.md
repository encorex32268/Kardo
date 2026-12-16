# Proposal

## Why

目前 Kardo 僅提供 6 種卡片圖示（`Invoice`、`SevenEleven`、`FamilyMart`、`PxMart`、`Coffee`、`Fuel`），不足以涵蓋藥妝、量販、手搖飲、交通、健身、電影、書店等日常會員條碼情境；若將所有新增圖示直接塞進單列會導致畫面擁擠。因此需要擴充單色向量圖示庫，並在新增／編輯頁的圖示列尾端新增 `+` 方框彈出 BottomSheet 供選擇，同時維持「載具第一 ＞ 使用者選的 ＞ 其他」的排序直覺，確保已選圖示永遠可見。

## What Changes

- 擴充 `BarcodeIconKey`（`:feature:barcode:domain`）與 `KardoCardIcon`（`:core:designsystem`），在既有 6 種圖示之外新增 18 種 Lucide 風格單色向量圖示（共 24 種：購物袋、超市/量販、商店、優惠/會員、餐飲、手搖飲、甜點、汽車/停車、交通、單車、藥妝、健康、健身、寵物、電影、書店、遊戲、禮物）。
- 同步更新 `BarcodeUiMappers`（`:feature:barcode:presentation`）與 `KardoWidgetContent`（`:feature:widget`）的圖示映射，確保 App 內與桌面小工具皆能正確渲染全部 24 種圖示，並維持既有 Room 資料庫字串鍵值向下相容（無需資料庫遷移）。
- 建立純函式排序規則：無論於快速選擇列（顯示 5 個圖示槽位 ＋ 尾端 1 個 `+` 方框）或 BottomSheet 完整圖示網格中，皆依「**載具第一 ＞ 使用者選的 ＞ 其他**」排序。
- 於 `CreateEditScreen` 圖示列尾端新增 `+` 虛線方框（`KardoAddSlot(Compact)`），點擊後彈出 Material 3 `ModalBottomSheet` 以 4 欄網格展示全部 24 種圖示（含圖示與名稱標籤），點擊任一圖示後立即選取、關閉 BottomSheet 並反映於快速列與即時預覽。

## Capabilities

### New Capabilities

（無）

### Modified Capabilities

- `design-system`: 擴充 `KardoCardIcon` 與 `KardoIcons` 至 24 種內建單色向量卡片圖示。
- `barcode`: 新增 `CreateEditScreen` 快速圖示列尾端 `+` 方框、BottomSheet 圖示選擇器，以及「載具第一 ＞ 使用者選的 ＞ 其他」排序規則。
- `widget`: 更新 `KardoWidget` 支援渲染全部 24 種 `BarcodeIconKey` 對應之單色向量圖示。

## Impact

- 受影響模組：`:core:designsystem`、`:feature:barcode:domain`、`:feature:barcode:presentation`、`:feature:widget`。
- **Out of Scope**：不支援使用者自訂上傳圖片、Emoji 圖示、關鍵字搜尋或分類分頁標籤（24 個圖示於 4 欄 6 列網格內可一次瀏覽）；不變更既有 Room `BarcodeEntity` Schema。
