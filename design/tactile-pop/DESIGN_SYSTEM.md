# Kardo — Tactile Neo-Pop Design System（新普普實體卡匣設計系統）

> 來源基準：`design/style-3-tactile-pop.html`  
> 適用產品：Kardo Android App、桌面小工具（Glance Widget）、設計原型與元件庫

---

## 1. 設計理念（Design Philosophy）

**Tactile Neo-Pop（新普普實體卡匣）** 結合了復古遊戲卡匣、實體鑰匙圈吊牌（Keytag）與現代新粗獷主義（Neo-Brutalism）的清晰結構：

1. **實體觸感（Physical Tactility）**：所有可互動元素皆擁有 `2px` 深墨實線邊框與 **零模糊硬陰影（Zero-Blur Hard Offset Shadow）**；點擊時元件向右下位移 `2px` 並收起陰影，模擬實體按鍵「被按下去」的物理回饋。
2. **高對比掃描優先（Scan-First High Contrast）**：條碼區塊固定使用純白底（`#FFFFFF`）與極深墨黑（`#18181B`），確保商店條碼掃描器在任何環境都能穩定讀取。
3. **暖奶油畫布與糖果色識別（Warm Cream & Candy-Pop）**：以暖奶油米色（`#F6F0DF` / `#FFFDF7`）取代刺眼純白或冷灰（並支援深色實體卡匣 Dark Mode，停用 Dynamic Color），搭配 **10 種高對比粉彩糖果色（圖示與顏色解耦）** 與 **5 種語意強調色（黃、薄荷綠、天空藍、珊瑚粉、丁香紫）** 作為通路與功能識別色。
4. **上條碼、下選單（Top Barcode, Bottom Strip）**：桌面小工具與主預覽卡匣將條碼置於上方（方便遞出掃描），圓角方塊槽位（Squircle Slots）置於下方（單手拇指秒切）。

---

## 2. 色彩系統（Color System）

### 2.1 Primitive Palette（原始色票）

| Token | HEX | Compose Reference | 用途說明 |
| :--- | :--- | :--- | :--- |
| `cream-100` | `#F6F0DF` | `Color(0xFFF6F0DF)` | 全頁暖奶油背景底色 (`--bg-page`) |
| `cream-50` | `#FFFDF7` | `Color(0xFFFFFDF7)` | 手機畫布、小工具外框、輸入框底色 (`--surface-canvas`) |
| `white` | `#FFFFFF` | `Color(0xFFFFFFFF)` | 條碼底盒、列表卡片、未選中槽位 (`--surface-elevated`) |
| `zinc-100` | `#F4F4F5` | `Color(0xFFF4F4F5)` | 虛線新增槽位 / 弱化背景 (`--surface-muted`) |
| `zinc-200` | `#E4E4E7` | `Color(0xFFE4E4E7)` | 禁用（Disabled）元件底色 (`--surface-disabled`) |
| `zinc-400` | `#A1A1AA` | `Color(0xFFA1A1AA)` | Placeholder、禁用文字與禁用邊框 (`--text-muted`) |
| `zinc-600` | `#52525B` | `Color(0xFF52525B)` | 次要說明文字、列表副標 (`--text-secondary`) |
| `zinc-900` | `#18181B` | `Color(0xFF18181B)` | 主文字、邊框、硬陰影、條碼線條 (`--text-primary`) |
| `yellow-400` | `#FFD43B` | `Color(0xFFFFD43B)` | 主行動黃：Primary CTA、FAB、預設選中、DeckNote |
| `yellow-100` | `#FEF9C3` | `Color(0xFFFEF9C3)` | 編輯中列表項目底色、Input Focus 底色 |
| `peach-300` | `#FDBA74` | `Color(0xFFFDBA74)` | 蜜桃橘：使用者自選卡片色票 |
| `coral-300` | `#FDA4AF` | `Color(0xFFFDA4AF)` | 警示珊瑚粉：刪除按鈕、空狀態切換、自選卡片色票 |
| `coral-100` | `#FFE4E6` | `Color(0xFFFFE4E6)` | 錯誤輸入框淡底 |
| `pink-300` | `#F9A8D4` | `Color(0xFFF9A8D4)` | 莓果粉：使用者自選卡片色票 |
| `lilac-300` | `#D8B4FE` | `Color(0xFFD8B4FE)` | 預覽丁香紫：即時預覽外框 (`preview-card`)、自選卡片色票 |
| `lilac-100` | `#F3E8FF` | `Color(0xFFF3E8FF)` | 預覽淡底 |
| `sky-300` | `#93C5FD` | `Color(0xFF93C5FD)` | 資訊天空藍：資訊按鈕、自選卡片色票 |
| `sky-100` | `#DBEAFE` | `Color(0xFFDBEAFE)` | 資訊淡底 |
| `aqua-300` | `#67E8F9` | `Color(0xFF67E8F9)` | 水藍：使用者自選卡片色票 |
| `mint-300` | `#6EE7B7` | `Color(0xFF6EE7B7)` | 成功薄荷綠：同步狀態、打勾按鈕、自選卡片色票 |
| `mint-100` | `#D1FAE5` | `Color(0xFFD1FAE5)` | 成功提示淡底 |
| `lime-300` | `#BEF264` | `Color(0xFFBEF264)` | 萊姆綠：使用者自選卡片色票 |
| `cloud-200` | `#E2E8F0` | `Color(0xFFE2E8F0)` | 雲霧灰：使用者自選卡片中性色票 |
| `indigo-200` | `#C7D2FE` | `Color(0xFFC7D2FE)` | 桌面小工具模擬桌布底色 |
| `indigo-400` | `#818CF8` | `Color(0xFF818CF8)` | 桌面小工具模擬桌布點陣（Dot Grid） |

### 2.2 使用者自選卡片色盤（10-Color User-Selectable Card Palette）

> **圖示與顏色解耦原則（Decoupled Icon & Tone）**：Icon 僅代表形狀與類型，**不綁定預設顏色**。使用者在新增或編輯卡片時，可從以下 10 種高對比粉彩糖果色中自由選擇任何顏色，與 `#18181B` 深墨文字皆達 `AAA` 對比度：

| Tone Key | Token | HEX | Compose Reference | 名稱 |
| :--- | :--- | :--- | :--- | :--- |
| `yellow` | `--tone-yellow` | `#FFD43B` | `Color(0xFFFFD43B)` | 亮黃 Yellow |
| `peach` | `--tone-peach` | `#FDBA74` | `Color(0xFFFDBA74)` | 蜜桃橘 Peach |
| `coral` | `--tone-coral` | `#FDA4AF` | `Color(0xFFFDA4AF)` | 珊瑚粉 Coral |
| `pink` | `--tone-pink` | `#F9A8D4` | `Color(0xFFF9A8D4)` | 莓果粉 Pink |
| `lilac` | `--tone-lilac` | `#D8B4FE` | `Color(0xFFD8B4FE)` | 丁香紫 Lilac |
| `sky` | `--tone-sky` | `#93C5FD` | `Color(0xFF93C5FD)` | 天空藍 Sky |
| `aqua` | `--tone-aqua` | `#67E8F9` | `Color(0xFF67E8F9)` | 水藍 Aqua |
| `mint` | `--tone-mint` | `#6EE7B7` | `Color(0xFF6EE7B7)` | 薄荷綠 Mint |
| `lime` | `--tone-lime` | `#BEF264` | `Color(0xFFBEF264)` | 萊姆綠 Lime |
| `cloud` | `--tone-cloud` | `#E2E8F0` | `Color(0xFFE2E8F0)` | 雲霧灰 Cloud |

### 2.3 Semantic Mapping（語意對應與對比度規範）

- **文字必須全部使用深墨色系**：在所有 10 種糖果色上，禁止使用白色文字，一律使用 `--text-on-candy (#18181B)` 以維持極高可讀性。
- **文字層級（Light Mode）**：
  - 主標題／元件文字：`#18181B`
  - 說明文字／副標：`#52525B`
  - Placeholder／停用文字：`#A1A1AA`

### 2.4 Dark Mode 語意色票與掃描優先不變量

> 深色模式（深色實體卡匣）維持高辨識糖果色與實體硬陰影，同時嚴守**掃描優先不變量**：

| 語意角色 | Light Mode | Dark Mode | 備註 |
| :--- | :--- | :--- | :--- |
| `surface.page` | `#F6F0DF` | `#141316` | 全頁背景底色 |
| `surface.canvas` | `#FFFDF7` | `#1C1B20` | 小工具／輸入框底色 |
| `surface.elevated` | `#FFFFFF` | `#27262C` | 列表卡片、未選中槽位 |
| `surface.muted` | `#F4F4F5` | `#323138` | 虛線新增槽位底色 |
| `surface.disabled` | `#E4E4E7` | `#2E2D33` | 禁用元件底色 |
| `surface.focus` / `editing` | `#FEF9C3` | `#3B341E` | Focus 與編輯中淡底 |
| `surface.barcode` | `#FFFFFF` | `#FFFFFF` | **不變量**：深色模式仍強制純白底（`BarcodeBox` 邊框亦維持 `#18181B`） |
| `text.primary` | `#18181B` | `#FAF7F0` | 主文字 |
| `text.secondary` | `#52525B` | `#B4B4BC` | 次要說明文字 |
| `text.muted` | `#A1A1AA` | `#71717A` | Placeholder / 禁用文字 |
| `text.onCandy` | `#18181B` | `#18181B` | **不變量**：10 色糖果色上固定深墨字 |
| `text.barcode` | `#18181B` | `#18181B` | **不變量**：條碼線條與文字固定深墨 |
| `border` | `#18181B` | `#FAF7F0` | 實線邊框 |
| `borderDisabled` | `#A1A1AA` | `#52525B` | 禁用邊框 |
| `shadow` | `#18181B` | `#000000` | 零模糊實心硬陰影 |
| `accent.*Tint` | `100` 淡底 | `#3B341E` / `#16362A` / `#1A2F4A` / `#421D24` / `#322147` | 深色模式強調色淡底 |

---

## 3. 文字系統（Typography）

> Android 端內建 `Outfit` 與 `Space Mono` 字型資源，繁體中文採用系統 CJK 字型回退（Web 原型對照 `Noto Sans TC`）。

| 角色 | 字體族 | 大小 | 字重 | 行高 | 字距 | Compose `TextStyle` 參考 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Desktop Clock** | `Outfit` | `44px` | `800` | `1.0` | `-0.02em` | `44.sp, FontWeight.ExtraBold` |
| **FAB Symbol** | `Outfit` | `28px` | `800` | `1.0` | `0` | `28.sp, FontWeight.ExtraBold` |
| **Page Title** | `Outfit` + `Noto Sans TC` | `22px` | `800` | `1.2` | `-0.02em` | `22.sp, FontWeight.ExtraBold` |
| **App Bar Title** | `Outfit` + `Noto Sans TC` | `21px` | `900` | `1.2` | `-0.02em` | `21.sp, FontWeight.Black` |
| **Section Title** | `Outfit` + `Noto Sans TC` | `15px` | `800` | `1.3` | `0` | `15.sp, FontWeight.ExtraBold` |
| **Body Lead** | `Outfit` + `Noto Sans TC` | `14px` | `500` | `1.5` | `0` | `14.sp, FontWeight.Medium` |
| **Button / Input / List Title** | `Outfit` + `Noto Sans TC` | `13px` | `700–800` | `1.3` | `0` | `13.sp, FontWeight.Bold/ExtraBold` |
| **Input Mono** | `Space Mono` | `12px` | `700` | `1.4` | `0.05em` | `12.sp, FontWeight.Bold` |
| **Card Label / Hint / Mono Top** | `Outfit` / `Space Mono` | `12px` | `600–800` | `1.4` | `0` (`0.05em` mono) | `12.sp, FontWeight.Bold` |
| **List Sub / Micro Label** | `Space Mono` / `Noto Sans TC` | `11px` | `700–800` | `1.3` | `0` | `11.sp, FontWeight.Bold` |
| **Auto-Detect Badge** | `Space Mono` | `10px` | `700` | `1.2` | `0` | `10.sp, FontWeight.Bold` |
| **Slot Mini Tag** | `Outfit` + `Noto Sans TC` | `9px` | `800` | `1.0` | `0` | `9.sp, FontWeight.ExtraBold` |

---

## 4. 邊框、圓角與硬陰影（Borders, Radii & Hard Shadows）

### 4.1 邊框規範（Borders）
- `--border-default`: `2px solid #18181B`（所有按鈕、卡片、槽位、小工具標準邊框）
- `--border-subtle`: `1.5px solid #18181B`（輸入框、Sync Chip、List Icon、Preview 內框）
- `--border-dashed`: `2px dashed #18181B`（空狀態／新增按鈕槽位）
- `--border-frame`: `6px solid #18181B`（裝置外框模擬）

### 4.2 圓角規範（Corner Radii）
- `8px` (`--tp-radius-xs`): Checkbox、Preview 小徽章
- `10px` (`--tp-radius-sm`): Input 輸入框、Icon Picker 方格、SM 按鈕
- `11px` (`--tp-radius-compact-slot` / `KardoShapes.compactSlot`): 緊湊型 Keytag 槽位
- `12px` (`--tp-radius-md`): 標準按鈕（Primary / Delete / Toggle）、List Icon
- `14px` (`--tp-radius-squircle`): Keytag 切圓角方塊槽位（`sq-slot`）、Dock Icon
- `16px` (`--tp-radius-lg`): 列表卡片、Barcode Box、Form Block、Preview Card、DeckNote、FAB
- `20px` (`--tp-radius-xl`): 頁面頂部簡介卡片
- `22px` (`--tp-radius-widget`): KardoWidget 桌面小工具主容器
- `38px` (`--tp-radius-device`): 手機模擬外框
- `999px` (`--tp-radius-pill`): Nav Pill、Sync Chip、Auto-Detect Badge

### 4.3 硬陰影與按壓物理公式（Hard Offset Shadow & Press Physics）

> 核心原則：**禁止使用任何模糊半徑（blur = 0）**，Light Mode 陰影與邊框固定為 `#18181B`；Dark Mode 邊框切換為 `#FAF7F0`、硬陰影切換為 `#000000`。

| 層級 | Token | 值 | 適用元件 |
| :--- | :--- | :--- | :--- |
| Level 0 | `--elevation-none` | `none` | Pressed 狀態、Disabled、虛線槽位 |
| Level 1 (Chip) | `--elevation-chip` | `1.5px 1.5px 0 #18181B` | Sync Chip |
| Level 2 (Control) | `--elevation-control` | `2px 2px 0 #18181B` | 按鈕、槽位、列表項、表單塊、預覽卡 |
| Level 3 (Hover/Active Slot) | `--elevation-hover` | `3px 3px 0 #18181B` | 滑鼠懸停按鈕、選中狀態的 `sq-slot` |
| Level 4 (Card) | `--elevation-card` | `4px 4px 0 #18181B` | `kardo-widget`、`brief-header`、`fab` |
| Level 5 (Device) | `--elevation-device` | `7px 7px 0 #18181B` | 模擬手機外框 |

**互動位移公式（100ms ease）**：
- **Hover（浮起）**：`transform: translate(-1px, -1px)` + 陰影從 `2px 2px` 增至 `3px 3px`。
- **Active / Pressed（按下）**：`transform: translate(2px, 2px)` + 陰影歸零（`none`）；FAB 按下時陰影從 `4px 4px` 降至 `2px 2px`。

---

## 5. 元件規格與狀態矩陣（Component Specifications）

### 5.1 按鈕系統（Buttons）

| 變體 | 底色 | 文字色 | 邊框 | Default 陰影 | Hover | Active (Pressed) | Disabled |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Primary (`.tp-btn--primary`)** | `#FFD43B` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | `#E4E4E7` / `#A1A1AA` / `2px solid #A1A1AA` |
| **Secondary (`.tp-btn--secondary`)** | `#FFFFFF` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | 同上 |
| **Success (`.tp-btn--success`)** | `#6EE7B7` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | 同上 |
| **Danger (`.tp-btn--danger`)** | `#FDA4AF` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | 同上 |
| **Info (`.tp-btn--info`)** | `#93C5FD` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | 同上 |
| **Preview (`.tp-btn--preview`)** | `#D8B4FE` | `#18181B` | `2px solid #18181B` | `2px 2px 0` | `translate(-1,-1)` / `3px 3px` | `translate(2,2)` / `none` | 同上 |
| **Dashed (`.tp-btn--dashed`)** | `#F4F4F5` | `#18181B` | `2px dashed #18181B` | `none` | 底色 `#FFFFFF` / `2px 2px` | `translate(2,2)` / `none` | 同上 |
| **FAB (`.tp-fab`)** | `#FFD43B` | `#18181B` | `2px solid #18181B` | `4px 4px 0` | `translate(-1,-1)` / `5px 5px` | `translate(2,2)` / `2px 2px` | `54×54px`, radius `16px` |

### 5.2 Keytag 槽位（`sq-slot` / `KardoKeytagSlot`）
- **App Compose (`KardoKeytagSlot`)**：
  - **Standard**：`56 × 56dp`，圓角 `14dp`（`shapes.squircle`），內含 `24dp` 圖示 + `9sp` 精簡名稱（`mini-tag`）。
  - **Compact**：`38 × 38dp`，圓角 `11dp`（`shapes.compactSlot`），內含 `17dp` 圖示，隱藏 `mini-tag`（用於 `CreateEditScreen` 快速挑選列）。
- **Glance Widget (`KardoWidget`)**：
  - **Standard**：`48 × 48dp`，圓角 `14dp`，內含 `20dp` 圖示（無文字標籤）。
  - **Compact**：`36 × 36dp`，圓角 `11dp`，內含 `18dp` 圖示（當 `height < 140dp` 或 `width < 240dp` 時啟用）。
- **Active 選中態**：依卡片使用者自選的 `tone` 套用對應的 10 種色票之一，並向左上浮起 `(-1dp, -1dp)`、陰影強化為 `3dp 3dp 0`。
- **Add Slot（新增槽位）**：`surfaceMuted` 底色 + `2dp dashed` 邊框 + 無陰影。

### 5.3 輸入框（`pop-input`）
- **Default**：底色 `#FFFDF7`、邊框 `1.5px solid #18181B`、圓角 `10px`、內距 `9px 11px`。
- **Focus**：底色切換為 `#FEF9C3`、邊框升為 `2px solid #18181B`、加上 `2px 2px 0 #18181B` 陰影。
- **Mono Variant**：條碼內容專用，字體切換為 `Space Mono` `12px`。
- **自動類型識別邏輯**：若輸入內容以 `/` 開頭，自動判定為 **載具 · Code 39**；否則判定為 **條碼 · Code 128**。

### 5.4 複選框與清單項目（`check-btn` & `list-item`）
- **`check-btn`**：`26 × 26px`，圓角 `8px`，未選為 `#FFFFFF` 透明勾，選中後切換為 `#6EE7B7` 並顯示 `#18181B` 打勾符號。
- **`list-item`**：`#FFFFFF` 底色，圓角 `16px`，若正在編輯該卡片則底色切換為 `#FEF9C3`（`.editing-target`）。

### 5.5 色彩選擇器（`color-picker` / `.tp-color-swatch`）
- **版面配置**：`5 × 2` 等寬網格（`grid-template-columns: repeat(5, 1fr)`，間距 `8px`），共 10 個使用者自選色票。
- **尺寸與圓角**：高度 `30px–32px`，圓角 `8px`（`--tp-radius-xs`）。
- **狀態矩陣**：
  - **Default**：`1.5px solid #18181B` 邊框、無陰影、無打勾。
  - **Hover**：向左上浮起 `(-1px, -1px)` + `2px 2px 0 #18181B` 硬陰影。
  - **Selected**：`2px solid #18181B` 邊框 + `2px 2px 0 #18181B` 硬陰影 + `(-1px, -1px)` 位移 + 中央顯示 `#18181B` 的 `✓` 打勾符號。

### 5.6 新增實作元件補充（Android Codebase）
- **`KardoIconButton`**：包覆 Material 3 `FilledTonalIconButton`，將 `48dp` 最小觸控目標與 `40dp` 視覺方框分離，使 `2dp` 硬陰影緊貼視覺外框（支援 `surfaceElevated` 預設底色與糖果色自訂底色，如儲存黃、刪除珊瑚粉）。
- **`BarcodeDisplayCard`**：掃描優先條碼展示卡匣，頂部附黃色 `KARDO` Brand Pill（`#FFD43B` 底色、`1.5dp` `#18181B` 邊框、全圓角），中央為固定 `40dp` 高、最寬 `298dp`（單模組上限 `2.4dp`）置中排列的純白底（`#FFFFFF`）＋深墨線條（`#18181B`）1D 條碼，下方左側顯示卡片名稱、右側顯示 Monospace 條碼字串，絕不顯示分類 Tag（`KardoWidget` 條碼框亦採 `1.5dp` 邊框與一致的 Brand Pill 及限寬置中版面）。
- **24 款單色圖示系統（`KardoCardIcon`）**：`CreateEditScreen` 頂部顯示 5 個快速圖示槽位（將目前選中圖示排於首位）搭配 `+` 槽位開啟 4 欄 `ModalBottomSheet` 挑選全部 24 款內建單色圖示（4 款在地通路／載具 + 20 款 Lucide 分類圖示）。

---

## 6. 設計禁忌（Do's & Don'ts）

| 應該這樣做（Do） | 禁止這樣做（Don't） |
| :--- | :--- |
| 使用 `0` 模糊的實心硬陰影（`2px 2px 0 #18181B`） | 使用模糊高斯陰影（如 `0 8px 24px rgba(...)`） |
| 在糖果色背景上使用 `#18181B` 深墨文字 | 在黃色、薄荷綠、粉紅等淺糖果色上放白色文字 |
| 條碼區塊固定維持純白 `#FFFFFF` 底色與高對比黑條 | 讓條碼直接畫在奶油色或糖果色背景上影響掃描 |
| 點擊按鈕時使用位移 `translate(2px, 2px)` 與收起陰影 | 使用半透明 Ripple 卻沒有實體按壓位移回饋 |
| 嚴格遵守 `2px` / `1.5px` 墨黑實線邊框 | 移除邊框或改用淺灰微弱分隔線 |
