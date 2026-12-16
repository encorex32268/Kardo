# Design

## Context

請參閱 `proposal.md` 的動機說明與 `specs/design-system/spec.md` 的行為規格。目前 `:core:designsystem`（`core/designsystem/build.gradle.kts`）採用 `convention.android.library.compose` 外掛且無額外依賴，僅含有預設產生的 `Color.kt`、`Theme.kt`（啟用 `dynamicColor = true`）與 `Type.kt`。同時，`app/src/main/java/com/lihan/kardo/MainActivity.kt` 已直接呼叫 `KardoTheme { ... }`。本設計需在維持純 Compose Library 架構的前提下，將 `design/tactile-pop/DESIGN_SYSTEM.md` 與 `tokens.json` 轉化為可被 `:app`、`:feature:barcode:presentation` 與 `:feature:widget` 共用的 Android 實作。

## Goals / Non-Goals

**Goals:**
- 建立分層的 Design Tokens（`KardoColors`、`KardoCardTone`、`KardoTypography`、`KardoShapes`、`KardoSpacing`、`KardoBorderWidth`、`KardoElevation`），並透過 `CompositionLocal`（`LocalKardoColors` 等）與 `object KardoTheme` 提供一致存取。
- 同時支援 Light Mode（暖奶油畫布）與 Dark Mode（深色實體卡匣），並於深色模式下嚴格維持條碼區純白底與糖果色深墨文字等掃描／對比不變量。
- 以純 `Modifier` 工廠函式實作零模糊實心硬陰影（`tactileShadow`）、虛線邊框（`dashedBorder`）與實體按壓位移（`tactilePressEffect`），並將動畫讀取延遲至 `graphicsLayer {}` / `drawBehind {}` 以避免每幀重組。
- 依照 `.agents/skills/android-compose-components/SKILL.md` 規範，優先基於 Material 3 元件封裝 10 項核心元件，並為每個視覺狀態提供獨立 Light/Dark `@Preview`。
- 將通用圖示與 6 大內建卡片圖示集中於 `core/designsystem/src/main/res/drawable/` 與 `KardoIcons`。

**Non-Goals:**
- 不實作功能畫面（`KardoScreen`、`KardoListScreen`、`CreateEditScreen`）與條碼產生演算法（ZXing / Code 39 / Code 128 渲染）。
- 不在 `:core:designsystem` 引入 `androidx.glance` 依賴；桌面小工具的 Glance UI 元件將於 `:feature:widget` 實作，僅共用 `:core:designsystem` 的色彩常數與向量圖示資源。
- 不保留 Material You Dynamic Color。

## Decisions

### 1. 雙層主題架構：`KardoColors`（`CompositionLocal`）＋ `MaterialTheme.colorScheme` 映射
- **決策**：定義 `@Immutable data class KardoColors(...)`，透過 `LocalKardoColors` 提供完整語意色票，同時將對應色彩映射至 Material 3 `lightColorScheme` / `darkColorScheme` 傳入 `MaterialTheme`。對外暴露 `KardoTheme.colors`、`KardoTheme.typography`、`KardoTheme.shapes`、`KardoTheme.spacing`、`KardoTheme.elevation`。
- **理由**：Material 3 僅有單一 `primary`/`surface` 等槽位，無法完整表達 Tactile Neo-Pop 的 `surfaceBarcode`、`surfaceFocus`、`surfaceEditing`、`accentPreview`、`textOnCandy` 與 `shadow` 等語意。保留 `MaterialTheme` 映射則可確保直接封裝的 M3 元件（如 `TopAppBar`、`TextField`、Ripple/Focus 預設行為）仍能正確繼承色彩與字體。
- **替代方案**：僅使用 `MaterialTheme.colorScheme` 擴充屬性，但無法直接區分 `surfacePage`、`surfaceCanvas`、`surfaceBarcode` 等細粒度語意且缺乏獨立不可變快照。

### 2. 停用 Dynamic Color 並定義 Dark Mode 實體卡匣色票
- **決策**：移除 `KardoTheme` 的 `dynamicColor` 參數。Light Mode 完全對應 `tokens.json`；Dark Mode 採用深墨基底（`page = #141316`、`canvas = #1C1B20`、`elevated = #27262C`、`border = #FAF7F0`、`shadow = #000000`），而 5 種強調色與 10 種 `KardoCardTone` 維持高飽和粉彩糖果色，搭配 `textOnCandy = #18181B`。條碼顯示區強制維持 `surfaceBarcode = #FFFFFF` 與 `textBarcode = #18181B`。
- **理由**：Dynamic Color 會以系統桌布覆蓋暖奶油與糖果識別色，破壞品牌識別。Dark Mode 下維持條碼白底黑條是實體商店光學掃描器讀取的必要條件。

### 3. 圖示與顏色完全解耦（`KardoCardIcon` vs `KardoCardTone`）
- **決策**：`KardoCardIcon`（`Invoice`、`SevenEleven`、`FamilyMart`、`PxMart`、`Coffee`、`Fuel`）僅代表單色向量形狀（`res/drawable/ic_card_*.xml`），`KardoCardTone`（10 色）獨立管理色票與名稱。UI 通用圖示（`Add`、`Check`、`Delete`、`ArrowBack`、`Edit`、`Close`、`Sync`）以 Lucide 線條風格繪製並集中於 `object KardoIcons`。
- **理由**：符合規格書「圖示與顏色解耦」原則，且集中於 `KardoIcons` 方便 `:feature:barcode:presentation` 與 `:feature:widget` 共用。

### 4. 靜態字型打包至 `res/font/`（`Outfit` + `Space Mono`）
- **決策**：將 `Outfit`（500/600/700/800/900）與 `Space Mono`（400/700）的靜態 `.ttf` 檔打包至 `core/designsystem/src/main/res/font/`，透過 `FontFamily(Font(...))` 載入，繁體中文由 Android 系統內建 `Noto Sans TC` 回退處理。
- **理由**：完全離線可用、無首次啟動網路下載延遲或 Google Play Services 依賴，且 `.ttf` 體積可控（不打包龐大的 CJK 字型檔）。
- **替代方案**：`ui-text-google-fonts` Downloadable Fonts（需額外依賴且初次載入有閃爍風險）；系統預設字體（無法呈現 Outfit 幾何感與 Space Mono 等寬條碼風格）。

### 5. 零模糊硬陰影與按壓物理回饋以純 `Modifier` 工廠實作
- **決策**：於 `TactileModifier.kt` 實作非 `@Composable` 的 `Modifier.tactileShadow`、`Modifier.dashedBorder` 與 `Modifier.tactilePressEffect`。其中 `tactilePressEffect` 接收 `InteractionSource`，以 `animateDpAsState`（`tween(100, easing = FastOutSlowInEasing)`）驅動位移動畫，並在 `graphicsLayer { translationX = ...; translationY = ... }` 與 `drawBehind { ... }` 中讀取動畫值。
- **理由**：遵守 `android-compose-components` 規範——動畫讀取延遲至 Draw/Graphics 階段可避免每幀觸發 Recomposition，同時正確模擬 `DESIGN_SYSTEM.md` 定義的 `100ms` 實體按壓位移與陰影收起（FAB 則由 `4dp` 縮至 `2dp`）。

### 6. 基於 Material 3 封裝設計系統元件
- **決策**：
  - `KardoButton`：基於 M3 `Button` / `OutlinedButton`（自訂 `contentPadding`、`shape`、`border`、`colors` 與 `tactileShadow`/`tactilePressEffect`），支援 7 種變體與 `Small`/`Medium` 尺寸。
  - `KardoFloatingActionButton`：基於 M3 `FloatingActionButton`（`54.dp`、`KardoShapes.lg`、`2.dp` 邊框、`4.dp -> 2.dp` 硬陰影）。
  - `KardoIconButton`：基於 M3 `FilledTonalIconButton` / `OutlinedIconButton`，保留預設 `48.dp` 觸控目標。
  - `KardoTextField`：基於 M3 `OutlinedTextField`（或 `BasicTextField` 搭配 `OutlinedTextFieldDefaults`），支援 Default / Focus / Error / Disabled 與 `isMono`。
  - `KardoTopAppBar`：基於 M3 `TopAppBar`。
  - `KardoKeytagSlot`、`KardoAddSlot`、`KardoCard`、`KardoCheckbox`、`KardoSyncChip`、`KardoAutoDetectBadge`、`KardoColorPicker`：無直接對應的 M3 容器結構者，使用 `Surface` / `Box` / `Row` 搭配 M3 語意角色（`Role.Checkbox`、`Role.RadioButton`、`minimumInteractiveComponentSize()`）實作。
- **理由**：直接獲得 M3 的無障礙語意、最小觸控目標（48dp）與標準鍵盤／焦點處理，同時完整套用 Tactile Neo-Pop 外觀。

### 7. 設計文件同步
- **決策**：在完成程式碼實作後，將 Dark Mode tokens 補齊至 `design/tactile-pop/DESIGN_SYSTEM.md` 與 `design/tactile-pop/tokens.json`。
- **理由**：遵守 `AGENTS.md` 維護單一真實來源（Single Source of Truth）之開發原則。

## Risks / Trade-offs

- **[Risk] 自訂靜態字型 `.ttf` 檔案需取得並放入 `res/font/`** → Mitigation：使用 SIL Open Font License (OFL) 的 Google Fonts `Outfit` 與 `Space Mono` 官方 `.ttf` 檔案，於 `tasks.md` 明確列出所需字重檔案清單。
- **[Risk] `MainActivity.kt` 或測試若傳入舊的 `dynamicColor` 參數將導致編譯錯誤** → Mitigation：在 `tasks.md` 中檢查所有 `KardoTheme` 呼叫點（目前 `MainActivity.kt` 未傳入 `dynamicColor`，僅無參數呼叫 `KardoTheme { ... }`，因此可無痛切換）。
- **[Risk] `tactileShadow` 在圓角元件上的偏移繪製若未使用相同的 `Shape` / `Outline` 會導致陰影邊角不齊** → Mitigation：`Modifier.tactileShadow` 統一接收 `shape: Shape` 參數，透過 `shape.createOutline(size, layoutDirection, density)` 繪製與元件完全一致的實心偏移輪廓。
- **[Risk] `KardoKeytagSlot`（`48dp` / `38dp`）或 `KardoCheckbox`（`26dp`）視覺尺寸小於無障礙建議的 48dp** → Mitigation：視覺外框維持規格尺寸，並透過外層 `IconButton` / `Modifier.minimumInteractiveComponentSize()` 或適當 `padding` 確保觸控熱區不低於 `48dp`（Compact Widget 除外）。
