# Proposal

## Why

目前 `:core:designsystem` 模組僅包含預設的 Material 3 佔位主題（`Purple80`/`Purple40` 與系統預設字體）且啟用了 Dynamic Color，無法呈現 `design/tactile-pop/DESIGN_SYSTEM.md` 所定義的 **Tactile Neo-Pop（新普普實體卡匣）** 視覺語言與觸感物理回饋。在開發 `KardoScreen`、`KardoListScreen`、`CreateEditScreen` 等功能畫面之前，必須先建立完整、可重用且同時支援淺色（暖奶油）與深色（深色實體卡匣）模式的設計系統，作為全 App 的單一視覺與元件真實來源（Single Source of Truth）。

## What Changes

- **替換佔位主題並停用 Dynamic Color**：**BREAKING** — 移除 `KardoTheme` 的 `dynamicColor` 參數與 Material 預設紫色色票，改為固定套用 Tactile Neo-Pop 語意色票，並同時支援 Light Mode（暖奶油畫布 `#F6F0DF`）與 Dark Mode（深色實體卡匣 `#141316`）。
- **建立完整 Design Tokens 層**：於 `:core:designsystem` 實作 `KardoColors`（含 `LocalKardoColors`）、`KardoCardTone`（10 色與 Icon 解耦的自選糖果色盤）、`KardoTypography`、`KardoShapes`、`KardoSpacing`、`KardoBorderWidth` 與 `KardoElevation`。
- **打包自訂靜態字型**：於 `core/designsystem/src/main/res/font/` 加入 `Outfit` 與 `Space Mono` 靜態 `.ttf` 字型檔（中文由系統 `Noto Sans TC` 渲染）。
- **實作零模糊硬陰影與實體按壓物理修飾器**：提供 `Modifier.tactileShadow`、`Modifier.dashedBorder` 與 `Modifier.tactilePressEffect`，實現點擊時向右下位移 `2dp` 並收起硬陰影的實體回饋。
- **建立圖示系統 (`KardoIcons` & `KardoCardIcon`)**：於 `res/drawable/` 納入 Lucide 風格 UI 通用圖示及 6 大內建卡片圖示（載具、7-11、全家、全聯、咖啡、中油），確保圖示形狀與卡片色票完全解耦。
- **建立 10 項核心可重用 Compose 元件**：`KardoButton`、`KardoFloatingActionButton`、`KardoIconButton`、`KardoTextField`、`KardoKeytagSlot` / `KardoAddSlot`、`KardoCard`、`KardoCheckbox`、`KardoSyncChip` / `KardoAutoDetectBadge`、`KardoColorPicker`、`KardoTopAppBar`，均基於 Material 3 元件封裝並附帶完整狀態的 Light / Dark `@Preview`。
- **同步設計規範文件**：將新增的 Dark Mode tokens 同步更新至 `design/tactile-pop/DESIGN_SYSTEM.md` 與 `design/tactile-pop/tokens.json`。

## Capabilities

### New Capabilities
- `design-system`: 定義 Kardo App 的 Tactile Neo-Pop 設計系統規範，涵蓋 Light/Dark 雙模式語意色彩、10 色自選卡片色盤、字型排版、形狀與間距、零模糊硬陰影與按壓物理修飾器、集中式圖示系統 (`KardoIcons`)，以及所有共用的 `:core:designsystem` Compose UI 元件與多狀態預覽規範。

### Modified Capabilities
<!-- 無既有規格需修改 -->

## Impact

- **受影響模組**：主要為 `:core:designsystem`（`com.lihan.kardo.core.designsystem`）及其資源目錄 `core/designsystem/src/main/res/`（`font/`、`drawable/`、`values/strings.xml`）。
- **下游模組**：`:app`（`MainActivity.kt` 呼叫的 `KardoTheme()` 維持相容，但若傳入 `dynamicColor` 需移除）；未來 `:feature:barcode:presentation` 與 `:feature:widget` 將直接消費 `:core:designsystem` 的 Tokens、圖示資源與元件。
- **設計文件**：`design/tactile-pop/DESIGN_SYSTEM.md` 與 `design/tactile-pop/tokens.json` 將補充 Dark Mode 對應 tokens。
- **依賴項**：不新增額外第三方函式庫或 Glance 依賴，維持純 Android Compose Library 結構。
