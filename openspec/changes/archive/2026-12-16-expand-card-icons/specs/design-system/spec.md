# Spec Delta

## MODIFIED Requirements

### Requirement: 集中式圖示與單色卡片圖示資源
`:core:designsystem` SHALL 透過 `KardoIcons` 提供所有共用 UI 圖示（包含主題切換用之 `Sun` 與 `Moon`），並透過 `KardoCardIcon` 提供 24 種內建單色卡片圖示（涵蓋既有 6 種：`Invoice`、`SevenEleven`、`FamilyMart`、`PxMart`、`Coffee`、`Fuel`，以及新增 18 種日常分類圖示：`ShoppingBag`、`Supermarket`、`Store`、`Tag`、`Utensils`、`CupSoda`、`Cake`、`Car`、`Train`、`Bike`、`Pill`、`Heart`、`Dumbbell`、`PawPrint`、`Film`、`BookOpen`、`Gamepad`、`Gift`）。

#### Scenario: 透過 KardoIcons 取得通用與卡片向量圖示
- **WHEN** 元件需要顯示新增、勾選、刪除、返回、編輯、關閉、同步、亮暗主題切換（太陽／月亮）或 24 種內建卡片圖示時
- **THEN** 元件從 `KardoIcons` 或 `KardoCardIcon` 取得對應的向量圖示資源，且通用與卡片圖示皆為可著色的單色向量圖
