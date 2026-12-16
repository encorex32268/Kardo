# Design

## Context

目前 `KardoCardIcon`（`:core:designsystem`）與 `BarcodeIconKey`（`:feature:barcode:domain`）僅定義 6 個圖示，`CreateEditScreen` 直接以 `Row` 橫向平均排列所有 `KardoCardIcon.entries`（6 顆 `Compact` 槽位）。`BarcodeEntity` 以字串 `iconKey` 儲存圖示鍵值，`BarcodeMappers` 已使用 `BarcodeIconKey.entries.firstOrNull { it.name == iconKey } ?: BarcodeIconKey.INVOICE` 解析。變更動機見 `proposal.md`。

## Goals / Non-Goals

**Goals:**
- 將 `KardoCardIcon` 與 `BarcodeIconKey` 擴充至 24 種單色向量圖示，所有圖示遵循 Tactile Neo-Pop Lucide 線條風格（`24dp` viewport、`strokeWidth = 2.2`、`#18181B`、round cap/join）。
- 提供純函式排序工具 `orderCardIcons(selectedIcon, allIcons)`，確保「載具（`Invoice`）第一 ＞ 使用者選的 ＞ 其他」，並可獨立單元測試。
- 於 `CreateEditScreen` 將圖示列改為「5 個排序後快速槽位 ＋ 尾端 1 個 `+` 虛線方框」，點擊 `+` 開啟 `ModalBottomSheet` 4 欄網格選擇器。
- 維持 `BarcodeUiMappers` 與 `KardoWidgetContent` 的列舉窮舉映射，確保編譯期型別安全與桌面小工具正確顯示。

**Non-Goals:**
- 不實作自訂圖片匯入、搜尋框、多分類分頁或「最近使用」持久化排序（排序完全由當前 `selectedIcon` 決定）。
- 不修改 Room `BarcodeEntity` Schema 或新增資料庫 Migration。

## Decisions

### 1. 24 種圖示清單與命名對照
在既有 6 種圖示後依序新增 18 種日常分類圖示（皆為 `24dp` 單色向量圖 `ic_card_*.xml`）：

| `BarcodeIconKey` | `KardoCardIcon` | Drawable | 中文標籤 |
| :--- | :--- | :--- | :--- |
| `INVOICE` | `Invoice` | `ic_card_invoice` | 載具 |
| `SEVEN_ELEVEN` | `SevenEleven` | `ic_card_seven_eleven` | 7-11 |
| `FAMILY_MART` | `FamilyMart` | `ic_card_family_mart` | 全家 |
| `PX_MART` | `PxMart` | `ic_card_px_mart` | 全聯 |
| `COFFEE` | `Coffee` | `ic_card_coffee` | 咖啡 |
| `FUEL` | `Fuel` | `ic_card_fuel` | 中油 |
| `SHOPPING_BAG` | `ShoppingBag` | `ic_card_shopping_bag` | 購物 |
| `SUPERMARKET` | `Supermarket` | `ic_card_supermarket` | 量販 |
| `STORE` | `Store` | `ic_card_store` | 商店 |
| `TAG` | `Tag` | `ic_card_tag` | 會員 |
| `UTENSILS` | `Utensils` | `ic_card_utensils` | 餐飲 |
| `CUP_SODA` | `CupSoda` | `ic_card_cup_soda` | 飲品 |
| `CAKE` | `Cake` | `ic_card_cake` | 甜點 |
| `CAR` | `Car` | `ic_card_car` | 停車 |
| `TRAIN` | `Train` | `ic_card_train` | 交通 |
| `BIKE` | `Bike` | `ic_card_bike` | 單車 |
| `PILL` | `Pill` | `ic_card_pill` | 藥妝 |
| `HEART` | `Heart` | `ic_card_heart` | 健康 |
| `DUMBBELL` | `Dumbbell` | `ic_card_dumbbell` | 健身 |
| `PAW_PRINT` | `PawPrint` | `ic_card_paw_print` | 寵物 |
| `FILM` | `Film` | `ic_card_film` | 電影 |
| `BOOK_OPEN` | `BookOpen` | `ic_card_book_open` | 書店 |
| `GAMEPAD` | `Gamepad` | `ic_card_gamepad` | 遊戲 |
| `GIFT` | `Gift` | `ic_card_gift` | 禮物 |

### 2. 「載具第一 ＞ 使用者選的 ＞ 其他」純函式排序設計
- **決定**：於 `CreateEditIconOrder.kt` 定義 `orderCardIcons(selectedIcon: KardoCardIcon, allIcons: List<KardoCardIcon> = KardoCardIcon.entries): List<KardoCardIcon>`：
  1. 若 `allIcons` 包含 `KardoCardIcon.Invoice`，固定放在第 1 位。
  2. 若 `selectedIcon != KardoCardIcon.Invoice` 且存在於 `allIcons`，放在第 2 位。
  3. 其餘項目保留 `allIcons` 原始宣告順序依序接在後面（不重複）。
- **快速列顯示**：`CreateEditScreen` 圖示列取 `orderedIcons.take(5)` 以 `KardoKeytagSlot(slotSize = KardoSlotSize.Compact)` 顯示，第 6 個位置固定放置 `KardoAddSlot(slotSize = KardoSlotSize.Compact)`，維持原本 6 格等距寬度（`Arrangement.SpaceBetween`），不會擠壓畫面或需要水平捲動。
- **替代方案**：若快速列只放固定前 5 個而不把 `selectedIcon` 移到第 2 位，當使用者從 BottomSheet 選了第 10 個圖示後，關閉 Sheet 時在快速列上看不到自己剛選的圖示；此排序規則可確保已選圖示永遠在快速列第 1 或第 2 位清晰可見。

### 3. BottomSheet 狀態管理與 UI 結構
- **決定**：在 `CreateEditState` 新增 `val showIconPickerSheet: Boolean = false`（同步更新 `equals` 與 `hashCode`），於 `CreateEditAction` 新增 `OnOpenIconPicker` 與 `OnDismissIconPicker`。`CreateEditViewModel` 收到 `OnIconSelect` 時同時更新 `selectedIcon` 並將 `showIconPickerSheet` 重設為 `false`。
- **UI 設計**：於 `CreateEditScreen` 當 `state.showIconPickerSheet` 為 `true` 時顯示 Material 3 `ModalBottomSheet`（底色使用 `colors.surfaceCanvas`），標題為「選擇圖示」，下方使用 `LazyVerticalGrid(columns = GridCells.Fixed(4))` 呈現全部 24 個 `orderedIcons`；每個網格項目由 `KardoKeytagSlot(slotSize = KardoSlotSize.Standard, label = iconLabel, ...)` 或圖示槽位搭配下方名稱文字組成，點擊後送出 `CreateEditAction.OnIconSelect(icon)`。

### 4. 跨模組窮舉與向下相容
- **決定**：`BarcodeUiMappers.kt` 與 `KardoWidgetContent.kt` 皆使用 Kotlin `when` 窮舉映射所有 `BarcodeIconKey` / `KardoCardIcon`，編譯器可確保無遺漏；Room 資料庫以字串儲存 `icon.name`，新增列舉值無需遷移，既有資料可無縫讀取。

## Risks / Trade-offs

- [VectorDrawable 路徑繪製複雜度] 手工編寫 18 個 SVG Path 若有座標誤差可能影響視覺美感 → 嚴格採用 Lucide 24x24 標準網格座標與 `strokeWidth="2.2"`、round cap/join，確保線條一致且清晰。
- [BottomSheet 與鍵盤衝突] 若使用者先點輸入框展開鍵盤再點 `+` → `ModalBottomSheet` 預設支援系統 Insets 與獨立視窗層級，可正常顯示並操作；選完關閉後回到編輯狀態不遺失輸入內容。
