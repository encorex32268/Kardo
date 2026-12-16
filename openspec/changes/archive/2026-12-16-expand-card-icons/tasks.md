# Tasks

## 1. 擴充設計系統圖示資源（`:core:designsystem`）

- [x] 1.1 於 `core/designsystem/src/main/res/drawable/` 新增 18 個 Lucide 風格單色向量圖（`ic_card_shopping_bag.xml`、`ic_card_supermarket.xml`、`ic_card_store.xml`、`ic_card_tag.xml`、`ic_card_utensils.xml`、`ic_card_cup_soda.xml`、`ic_card_cake.xml`、`ic_card_car.xml`、`ic_card_train.xml`、`ic_card_bike.xml`、`ic_card_pill.xml`、`ic_card_heart.xml`、`ic_card_dumbbell.xml`、`ic_card_paw_print.xml`、`ic_card_film.xml`、`ic_card_book_open.xml`、`ic_card_gamepad.xml`、`ic_card_gift.xml`），並於 `core/designsystem/src/main/res/values/strings.xml` 新增對應的 18 筆 `card_icon_*` 中文標籤。
- [x] 1.2 更新 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/icon/KardoIcons.kt`：擴充 `KardoCardIcon` 至 24 個列舉項目（既有 6 種維持在前，新增 18 種接續其後）並於 `KardoIcons` 補齊對應 `Painter` 屬性，執行 `./gradlew :core:designsystem:testDebugUnitTest` 通過。

## 2. 領域鍵值與桌面小工具同步映射（`:feature:barcode:domain`、`:feature:barcode:presentation`、`:feature:widget`）

- [x] 2.1 於 `feature/barcode/domain/src/main/kotlin/com/lihan/kardo/feature/barcode/domain/model/BarcodeItem.kt` 擴充 `BarcodeIconKey` 至 24 個列舉項目，並更新 `BarcodeUiMappers.kt` 的 `toCardIcon()` 與 `toDomainKey()` 窮舉映射；執行 `./gradlew :feature:barcode:domain:test :feature:barcode:data:testDebugUnitTest` 通過。
- [x] 2.2 更新 `feature/widget/src/main/kotlin/com/lihan/kardo/feature/widget/KardoWidgetContent.kt` 的 `BarcodeIconKey.toDrawableRes()` 窮舉映射全部 24 種圖示資源，並於 `WidgetStateResolverTest.kt`（或 `BarcodeBitmapRendererTest.kt`）確認 `:feature:widget:testDebugUnitTest` 通過。

## 3. 圖示排序邏輯與 BottomSheet 選擇器（`:feature:barcode:presentation`）

- [x] 3.1 建立 `CreateEditIconOrder.kt` 實作純函式 `orderCardIcons(selectedIcon, allIcons)`（「載具第一 ＞ 使用者選的 ＞ 其他」），並建立 `CreateEditIconOrderTest.kt` 驗證選中載具、選中預設列內圖示、選中擴充圖示與去重邊界條件。
- [x] 3.2 更新 `feature/barcode/presentation/src/main/res/values/strings.xml` 新增 BottomSheet 標題與開啟按鈕無障礙字串（`icon_picker_title`、`cd_more_icons`）。
- [x] 3.3 更新 `CreateEditContract.kt`（新增 `showIconPickerSheet: Boolean = false` 並同步更新 `equals`/`hashCode`，新增 `OnOpenIconPicker` 與 `OnDismissIconPicker`）與 `CreateEditViewModel.kt`（處理開啟／關閉 BottomSheet，且 `OnIconSelect` 自動關閉 BottomSheet）。
- [x] 3.4 更新 `CreateEditScreen.kt`：圖示列改為 5 個排序後 `KardoKeytagSlot(Compact)` ＋ 尾端 1 個 `KardoAddSlot(Compact)`；當 `showIconPickerSheet = true` 時顯示 `ModalBottomSheet` 4 欄網格（展示全部 24 種排序後圖示與名稱標籤）。
- [x] 3.5 更新 `CreateEditViewModelTest.kt` 驗證 `OnOpenIconPicker`、`OnDismissIconPicker` 與 `OnIconSelect` 關閉 BottomSheet 行為，執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 通過。

## 4. 整合驗證

- [x] 4.1 執行 `./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug`，確認全部單元測試通過且 Debug APK 建置成功（exit code `0`）。
