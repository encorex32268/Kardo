# Tasks

## 1. 字型與圖示資源準備

- [x] 1.1 於 `core/designsystem/src/main/res/font/` 加入 `Outfit`（`outfit_medium.ttf`、`outfit_semibold.ttf`、`outfit_bold.ttf`、`outfit_extrabold.ttf`、`outfit_black.ttf`）與 `Space Mono`（`space_mono_regular.ttf`、`space_mono_bold.ttf`）靜態字型檔，確認檔名皆為小寫底線格式且可通過 Android 資源編譯。
- [x] 1.2 於 `core/designsystem/src/main/res/drawable/` 建立 Lucide 風格 UI 通用向量圖示（`ic_add.xml`、`ic_check.xml`、`ic_delete.xml`、`ic_arrow_back.xml`、`ic_edit.xml`、`ic_close.xml`、`ic_sync.xml`）與 6 大內建單色卡片圖示（`ic_card_invoice.xml`、`ic_card_seven_eleven.xml`、`ic_card_family_mart.xml`、`ic_card_px_mart.xml`、`ic_card_coffee.xml`、`ic_card_fuel.xml`），確認皆使用 `24dp` viewport 與一致的描邊寬度。
- [x] 1.3 於 `core/designsystem/src/main/res/values/strings.xml` 建立設計系統元件所需的名稱與無障礙 `contentDescription` 字串資源（含 6 大卡片圖示名稱、10 種糖果色名稱、`cd_back`、`cd_sync`、`cd_add_slot`、`cd_color_selected` 等），並於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/icon/KardoIcons.kt` 實作 `object KardoIcons` 與 `enum class KardoCardIcon`，確認無硬編碼字串。

## 2. Design Tokens 與雙模式主題 (`KardoTheme`)

- [x] 2.1 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/theme/Color.kt` 實作 Primitive 色票、Light/Dark 雙模式 `KardoColors`（`@Immutable` + `LocalKardoColors`，含 `surfaceBarcode = #FFFFFF` 與 `textOnCandy = #18181B` 不變量）以及 `KardoCardTone`（10 色與 Icon 解耦），並撰寫單元測試驗證 Light/Dark 掃描區白底黑字與糖果色文字對比不變量。
- [x] 2.2 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/theme/Type.kt` 定義 `OutfitFontFamily`、`SpaceMonoFontFamily`、`KardoTypography`（`@Immutable` + `LocalKardoTypography`）與對應的 Material 3 `Typography`，確認字級、字重、行高與字距符合 `DESIGN_SYSTEM.md`。
- [x] 2.3 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/theme/Shapes.kt`、`Spacing.kt` 與 `Elevation.kt` 實作 `KardoShapes`（`xs`～`widget`、`pill`）、`KardoSpacing`、`KardoBorderWidth`（`thin`、`default`、`heavy`）與 `KardoElevation`（`none`～`card`），並提供對應 `CompositionLocal`。
- [x] 2.4 更新 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/theme/Theme.kt` 實作 `KardoTheme(darkTheme: Boolean, content: @Composable () -> Unit)` 與 `object KardoTheme`（`colors`、`typography`、`shapes`、`spacing`、`elevation`），停用 `dynamicColor` 並將 `KardoColors` 映射至 `MaterialTheme.colorScheme`，確認 `:app` `MainActivity.kt` 呼叫編譯無誤。

## 3. 零模糊硬陰影與按壓物理修飾器

- [x] 3.1 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/modifier/TactileModifier.kt` 實作純 `Modifier` 工廠函式：`Modifier.tactileShadow`（零模糊實心偏移陰影）、`Modifier.dashedBorder`（虛線邊框）與 `Modifier.tactilePressEffect`（100ms 按壓位移 `(2dp, 2dp)` 並將動畫讀取延遲至 `graphicsLayer {}` / `drawBehind {}`），確認無 `@Composable` modifier 擴充函式。

## 4. 核心可重用元件與多狀態預覽

- [x] 4.1 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoButton.kt` 實作基於 M3 `Button`/`OutlinedButton` 的 `KardoButton`（7 種變體：`Primary`、`Secondary`、`Success`、`Danger`、`Info`、`Preview`、`Dashed`，`Small`/`Medium` 尺寸，支援 `enabled` 與按壓位移）與 `KardoFloatingActionButton`（`54dp`、`4dp -> 2dp` 硬陰影），並為所有變體與停用態提供 Light/Dark `@Preview`。
- [x] 4.2 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoIconButton.kt` 實作基於 M3 `FilledTonalIconButton`/`OutlinedIconButton` 的 `KardoIconButton`，保留 48dp 觸控目標與 `contentDescription`，並提供 Light/Dark 與 Enabled/Disabled `@Preview`。
- [x] 4.3 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoTextField.kt` 實作基於 M3 `OutlinedTextField` 風格化的 `KardoTextField`，支援 Default / Focus（`surfaceFocus` + `2dp` 邊框 + 硬陰影）/ Error（`accentDangerTint` + 錯誤訊息）/ Disabled 與 `isMono`（`Space Mono`），並提供各狀態的 Light/Dark `@Preview`。
- [x] 4.4 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoKeytagSlot.kt` 實作 `KardoKeytagSlot`（`Standard` `48dp` 含 `9sp` mini-tag、`Compact` `38dp` 隱藏標籤，選中套用 `KardoCardTone` 與 `(-1dp, -1dp)` 浮起＋`3dp` 陰影）與 `KardoAddSlot`（虛線無陰影新增槽位），並提供所有狀態 Light/Dark `@Preview`。
- [x] 4.5 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoCard.kt` 實作 `KardoCard`（支援 `WidgetContainer`、`BarcodeBox`、`ListItem`、`FormBlock`、`PreviewCard`、`DeckNote` 變體與 `ListItem` 的 `isEditing` 高亮態，且 `BarcodeBox` 在深色模式下強制白底黑框），並提供各變體與編輯態 Light/Dark `@Preview`。
- [x] 4.6 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoCheckbox.kt` 與 `KardoChip.kt` 實作 `KardoCheckbox`（`26dp` 視覺方塊＋48dp 觸控目標、選中顯示 `accentSuccess` 與 `Check`）、`KardoSyncChip`（`1.5dp` 邊框與硬陰影）與 `KardoAutoDetectBadge`（`Space Mono` `10sp`），並提供選中/未選 Light/Dark `@Preview`。
- [x] 4.7 於 `core/designsystem/src/main/kotlin/com/lihan/kardo/core/designsystem/component/KardoColorPicker.kt` 與 `KardoTopAppBar.kt` 實作 `KardoColorPicker`（`5 × 2` 網格渲染 10 種 `KardoCardTone`，選中浮起 `(-1dp, -1dp)`＋`2dp` 硬陰影＋中央打勾）與 `KardoTopAppBar`（基於 M3 `TopAppBar` 支援返回按鈕與右側動作槽位），並提供 Light/Dark `@Preview`。

## 5. 設計文件同步與全專案驗證

- [x] 5.1 將 Dark Mode 語意色票與對比不變量同步更新至 `design/tactile-pop/DESIGN_SYSTEM.md` 與 `design/tactile-pop/tokens.json`，確保設計文件與實作維持單一真實來源。
- [x] 5.2 執行 `./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug`，確認所有單元測試通過且 `:core:designsystem` 與 `:app` 建置成功。
