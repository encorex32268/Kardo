# design-system Specification

## Purpose

定義 Kardo App 的 Tactile Neo-Pop（新普普實體卡匣）設計系統規範，提供一致的 Light/Dark 雙模式語意色彩、與圖示解耦的 10 色糖果色盤、字型排版、零模糊硬陰影與按壓物理回饋、集中式圖示資源，以及基於 Material 3 的可重用 UI 元件。

## Requirements

### Requirement: 雙模式語意主題與停用 Dynamic Color
`:core:designsystem` 的 `KardoTheme` MUST 停用 Material You Dynamic Color，並依 `darkTheme` 參數提供一致的 Tactile Neo-Pop 語意色票與預設 Token 存取介面（`KardoTheme.colors`、`KardoTheme.typography`、`KardoTheme.shapes`、`KardoTheme.spacing`、`KardoTheme.elevation`）。

#### Scenario: 淺色模式套用暖奶油畫布色票
- **WHEN** `KardoTheme(darkTheme = false)` 被套用時
- **THEN** `KardoTheme.colors.surfacePage` 為 `#F6F0DF`、`surfaceCanvas` 為 `#FFFDF7`、`surfaceElevated` 為 `#FFFFFF`，且 `border` 與 `shadow` 為 `#18181B`

#### Scenario: 深色模式套用深色實體卡匣色票
- **WHEN** `KardoTheme(darkTheme = true)` 被套用時
- **THEN** `KardoTheme.colors.surfacePage` 為 `#141316`、`surfaceCanvas` 為 `#1C1B20`、`surfaceElevated` 為 `#27262C`，`border` 為 `#FAF7F0`，且 `shadow` 為 `#000000`

#### Scenario: 不受系統 Dynamic Color 覆蓋
- **WHEN** App 運行於 Android 12+ 並啟用系統桌布動態取色時
- **THEN** `KardoTheme` 仍固定使用 Tactile Neo-Pop 色票而不被系統桌布色彩取代

### Requirement: 掃描優先不變量與糖果色高對比規範
設計系統 MUST 確保條碼顯示區塊在所有主題下維持純白底與深墨線條，且所有 10 種糖果色表面上皆不得使用白色文字。

#### Scenario: 深色模式下條碼區塊維持純白底與深墨線條
- **WHEN** `KardoTheme(darkTheme = true)` 啟用並渲染條碼顯示容器時
- **THEN** `KardoTheme.colors.surfaceBarcode` 維持 `#FFFFFF`，且 `KardoTheme.colors.textBarcode` 維持 `#18181B`

#### Scenario: 糖果色表面強制使用深墨文字
- **WHEN** 任何元件使用 5 種強調色（`primary`、`success`、`info`、`danger`、`preview`）或 10 種 `KardoCardTone` 作為底色時
- **THEN** 該表面上的前景文字與圖示一律使用 `KardoTheme.colors.textOnCandy`（`#18181B`），禁止使用白色文字

### Requirement: 與圖示解耦的 10 色自選卡片色盤
設計系統 SHALL 提供 `KardoCardTone`（`Yellow`、`Peach`、`Coral`、`Pink`、`Lilac`、`Sky`、`Aqua`、`Mint`、`Lime`、`Cloud`）作為使用者自選卡片識別色，且不與任何圖示形狀綁定。

#### Scenario: 任意圖示搭配任意色票
- **WHEN** 呼叫端將任一 `KardoCardIcon` 與任一 `KardoCardTone` 組合傳入卡片或槽位元件時
- **THEN** 元件獨立套用該 `KardoCardTone` 對應的糖果色底色並顯示深墨色（`#18181B`）圖示

### Requirement: 靜態字型打包與角色排版系統
`:core:designsystem` SHALL 內建 `Outfit` 與 `Space Mono` 靜態字型資源（中文沿用系統 `Noto Sans TC`），並提供符合規格的 `KardoTypography` 角色樣式。

#### Scenario: 條碼字串與偵測徽章使用等寬字型
- **WHEN** 元件使用 `KardoTypography.monoTop`、`KardoTypography.badge` 或 `KardoTypography.inputMono` 時
- **THEN** 文字以 `Space Mono` 等寬字型渲染，確保條碼字元對齊清晰

#### Scenario: 標題與一般介面使用幾何無襯線字型
- **WHEN** 元件使用 `KardoTypography.pageTitle`（`22sp`, `ExtraBold`）、`appBarTitle`（`21sp`, `Black`）或 `bodyLead`（`14sp`, `Medium`）時
- **THEN** 英數字以 `Outfit` 渲染且繁體中文由系統 `Noto Sans TC` 正確回退顯示

### Requirement: 零模糊硬陰影與實體按壓物理回饋
設計系統 MUST 提供零模糊實心偏移陰影、虛線邊框與實體按壓位移效果，禁止使用高斯模糊陰影。

#### Scenario: 標準互動元件按下時產生實體按壓位移
- **WHEN** 使用者按住支援 `tactilePressEffect` 的按鈕或槽位元件時
- **THEN** 元件在 100ms 內向右下位移 `(2dp, 2dp)` 並將偏移陰影收起至 `0dp`

#### Scenario: FAB 按下時保留次級硬陰影
- **WHEN** 使用者按住 `KardoFloatingActionButton` 時
- **THEN** 元件向右下位移 `(2dp, 2dp)` 且硬陰影從 `4dp` 縮減至 `2dp`

### Requirement: 集中式圖示與單色卡片圖示資源
`:core:designsystem` SHALL 透過 `KardoIcons` 提供所有共用 UI 圖示（包含主題切換用之 `Sun` 與 `Moon`），並透過 `KardoCardIcon` 提供 24 種內建單色卡片圖示（涵蓋既有 6 種：`Invoice`、`SevenEleven`、`FamilyMart`、`PxMart`、`Coffee`、`Fuel`，以及新增 18 種日常分類圖示：`ShoppingBag`、`Supermarket`、`Store`、`Tag`、`Utensils`、`CupSoda`、`Cake`、`Car`、`Train`、`Bike`、`Pill`、`Heart`、`Dumbbell`、`PawPrint`、`Film`、`BookOpen`、`Gamepad`、`Gift`）。

#### Scenario: 透過 KardoIcons 取得通用與卡片向量圖示
- **WHEN** 元件需要顯示新增、勾選、刪除、返回、編輯、關閉、同步、亮暗主題切換（太陽／月亮）或 24 種內建卡片圖示時
- **THEN** 元件從 `KardoIcons` 或 `KardoCardIcon` 取得對應的向量圖示資源，且通用與卡片圖示皆為可著色的單色向量圖

### Requirement: Tactile Neo-Pop 核心元件庫與多狀態預覽
`:core:designsystem` SHALL 提供基於 Material 3 封裝的標準元件（`KardoButton`、`KardoFloatingActionButton`、`KardoIconButton`、`KardoTextField`、`KardoKeytagSlot`、`KardoAddSlot`、`KardoCard`、`KardoCheckbox`、`KardoSyncChip`、`KardoAutoDetectBadge`、`KardoColorPicker`、`KardoTopAppBar`），且每個元件均須包含所有視覺狀態的 Light 與 Dark `@Preview`。

#### Scenario: KardoButton 支援 7 種變體與停用狀態
- **WHEN** `KardoButton` 切換 `Primary`、`Secondary`、`Success`、`Danger`、`Info`、`Preview`、`Dashed` 變體或 `enabled = false` 時
- **THEN** 元件依規格呈現對應底色、實線或虛線邊框與硬陰影，停用時切換為 `surfaceDisabled` 與 `borderDisabled` 且無陰影

#### Scenario: KardoTextField 呈現 Focus 與 Error 狀態
- **WHEN** `KardoTextField` 獲得焦點（`isFocused`）或處於錯誤狀態（`isError = true`）時
- **THEN** 獲得焦點時切換為 `surfaceFocus` 底色、`2dp` 邊框與 `2dp` 硬陰影；錯誤時切換為 `accentDangerTint` 底色並顯示錯誤訊息

#### Scenario: KardoKeytagSlot 支援 Standard 與 Compact 尺寸切換
- **WHEN** `KardoKeytagSlot` 設定為 `Standard` 或 `Compact` 尺寸並切換 `isSelected` 時
- **THEN** `Standard`（`48dp`、`14dp` 圓角）顯示精簡名稱標籤，`Compact`（`38dp`、`11dp` 圓角）隱藏名稱標籤；選中時套用指定 `KardoCardTone` 並浮起 `(-1dp, -1dp)` 搭配 `3dp` 硬陰影

#### Scenario: KardoColorPicker 呈現 5x2 網格並支援單選打勾
- **WHEN** `KardoColorPicker` 渲染 10 種 `KardoCardTone` 色票並選中其中一色時
- **THEN** 色票以 `5 × 2` 等寬網格排列，選中色票浮起 `(-1dp, -1dp)`、具 `2dp` 邊框與 `2dp` 硬陰影，並在中央顯示深墨色打勾圖示
