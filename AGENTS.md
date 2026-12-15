# Kardo — AGENTS.md

本文件為 AI Coding Agents 在 **Kardo** 專案中協作、設計與實作的統一指引，整合了產品規格、設計系統（Design System）、專案內建 Skills 與開發驗證規範。

---

## 1. 專案概述 (Project Overview)

- **專案名稱**：Kardo (`com.lihan.kardo`)
- **產品定位**：專注於顯示「**發票載具條碼**」與「**會員條碼**」的 Android 應用程式，核心價值在於透過 **桌面小工具（Home Screen Widget / `KardoWidget`）** 讓使用者無需開啟 App，即可直接在手機桌面快速切換種類並出示條碼。
- **目前技術棧**（依據 `gradle/libs.versions.toml` 與 `app/build.gradle.kts`）：
  - **語言與建置**：Kotlin `2.2.10`、AGP `9.5.3`、Java `11`
  - **SDK 版本**：`minSdk = 24`、`compileSdk = 37`、`targetSdk = 37`
  - **UI 框架**：Jetpack Compose（Compose BOM `2026.02.01`、Material 3）

---

## 2. 產品規格 (Product Specification)

- **核心規格來源**：`KardoSpec.md`
- **規格管理目錄**：`openspec/`（包含 `openspec/config.yaml`、`openspec/specs/`、`openspec/changes/`）

### 核心畫面與元件
| 名稱 | 角色與職責 |
| :--- | :--- |
| `KardoScreen` | 主畫面／小工具配置預覽頁（所見即所得，預覽「上條碼、下選單」並可點擊 `+` 槽位進入清單） |
| `KardoListScreen` | 條碼清單管理頁（勾選／選擇要顯示於主畫面與小工具的項目、點擊項目編輯、右下角 FAB `+` 新增） |
| `CreateEditScreen` | 新增／編輯條碼頁（由上而下：Icon 選擇區 → 內容輸入區 → 即時預覽區，支援儲存與刪除） |
| `KardoWidget` | 桌面小工具（長方形卡片，點擊下方可水平滾動的圓角正方形 Icon 即時切換上方顯示的條碼） |

### 不可違反的產品規則
1. **「上條碼、下選單」版面配置**：`KardoScreen` 與 `KardoWidget` 皆固定採用上方顯示條碼、下方配置可水平滾動圓角正方形 Icon 槽位。
2. **自動判斷條碼類型（無手動分類選擇器）**：不提供「發票載具 / 會員條碼」手動切換器；依條碼內容是否帶有前導斜線 `/` 自動判斷（以 `/` 開頭判定為發票載具 `Code 39`，否則為一般會員條碼 `Code 128`）。
3. **條碼顯示區不顯示分類 Tag**：上方條碼區不顯示載具或會員分類標籤；當版面空間允許時，於**右上角**顯示條碼文字內容。
4. **App 與桌面小工具即時同步**：在 `KardoScreen`、`KardoListScreen` 或 `CreateEditScreen` 的資料或選取異動，必須同步反映至 `KardoWidget`。

---

## 3. 設計系統 (Design System)

- **採用風格**：**Tactile Neo-Pop（新普普實體卡匣設計系統）**
- **參考檔案清單**：
  - `design/tactile-pop/DESIGN_SYSTEM.md`（完整設計規範）
  - `design/tactile-pop/tokens.json`（結構化 Design Tokens）
  - `design/tactile-pop/tokens.css`（CSS 變數對照）
  - `design/tactile-pop/design-system.html`（互動元件展示頁）
  - `design/style-3-tactile-pop.html`（視覺原型基準）

### 關鍵視覺與互動規範
1. **零模糊硬陰影 ＋ 深墨邊框**：禁止使用高斯模糊陰影（blur = 0），統一使用 `#18181B` 實心硬陰影與 `2dp` / `1.5dp` 深墨實線邊框；按鈕或互動元件按下（Pressed）時向右下位移 `2dp` 並收起陰影，模擬實體按壓回饋。
2. **掃描優先條碼框**：條碼區塊固定維持純白底色（`#FFFFFF`）搭配極深墨黑（`#18181B`）條碼線條，確保商店掃描器穩定讀取。
3. **暖奶油畫布 ＋ 10 色自選糖果色盤**：
   - 畫布底色使用暖奶油色系（`#F6F0DF` / `#FFFDF7`）。
   - **圖示與顏色解耦**：Icon 不綁定預設顏色，使用者可從 10 種高對比粉彩糖果色中自由選擇：`yellow` (`#FFD43B`)、`peach` (`#FDBA74`)、`coral` (`#FDA4AF`)、`pink` (`#F9A8D4`)、`lilac` (`#D8B4FE`)、`sky` (`#93C5FD`)、`aqua` (`#67E8F9`)、`mint` (`#6EE7B7`)、`lime` (`#BEF264`)、`cloud` (`#E2E8F0`)。
4. **文字對比規則**：在所有 10 種糖果色表面上**禁止使用白色文字**，一律使用深墨色 `#18181B`（次要說明文字 `#52525B`、停用/Placeholder `#A1A1AA`）。
5. **字體規範**：一般 UI 與標題使用 `Outfit` + `Noto Sans TC`，條碼字串與自動偵測徽章使用 `Space Mono`。
6. **圖示系統（Lucide Icons ＋ 品牌自製 SVG）**：
   - 一般 UI 與通用分類圖示統一採用 **[Lucide Icons](https://lucide.dev/icons/)** 作為圖示庫。
   - 台灣在地通路／品牌圖示（例如 **7-ELEVEN、全家 FamilyMart、全聯** 等）不在 Lucide Icons 涵蓋範圍內；開發時需另行尋找合適圖示資源，或依 Tactile Neo-Pop 線條風格自行繪製 SVG（轉為 Android Vector Drawable / Compose `ImageVector`）。

---

## 4. 專案 Skills 清單與使用規範 (Skills Guide)

在設計、撰寫程式碼、重構或撰寫測試前，**必須先閱讀對應領域的 `.agents/skills/<skill-name>/SKILL.md`** 並遵循其規範。

### Android 開發與架構 Skills（`.agents/skills/`）

| Skill 名稱 | 路徑 | 適用時機 |
| :--- | :--- | :--- |
| `android-module-structure` | `.agents/skills/android-module-structure/SKILL.md` | 模組結構、依賴規則、Gradle convention plugins、Version Catalog、Compose 設定 |
| `android-presentation-mvi` | `.agents/skills/android-presentation-mvi/SKILL.md` | MVI 架構（State / Action / Event / ViewModel / Root-Screen split / `UiText` / `SavedStateHandle`） |
| `android-compose-architecture` | `.agents/skills/android-compose-architecture/SKILL.md` | Screen 層級 Compose 架構、Stability、Recomposition 最佳化、State ownership、Side effects、Lazy layouts |
| `android-compose-components` | `.agents/skills/android-compose-components/SKILL.md` | 可重用 Compose UI 元件、Design System 封裝、Previews per state、String resources、`graphicsLayer` 動畫 |
| `android-navigation` | `.agents/skills/android-navigation/SKILL.md` | Type-safe Jetpack Compose Navigation、Route 定義、NavGraph 與跨模組導覽 |
| `android-data-layer` | `.agents/skills/android-data-layer/SKILL.md` | Repository、Data Source、Room Entity/DAO、DTO、Mapper、Offline-first 模式 |
| `android-di-koin` | `.agents/skills/android-di-koin/SKILL.md` | Koin DI 模組定義、ViewModel 注入、`koinViewModel()`、`:app` 模組組裝 |
| `android-error-handling` | `.agents/skills/android-error-handling/SKILL.md` | `Result<T, E>`、`DataError`、`EmptyResult`、`map` / `onSuccess` / `onFailure` 型別安全錯誤處理 |
| `android-unit-testing` | `.agents/skills/android-unit-testing/SKILL.md` | 對抗式單元測試方法論、`kotlin.test`、AssertK、Turbine、Fake 取代 Mock、`UnconfinedTestDispatcher` |
| `glance-appwidget-updates-and-memory` | `.agents/skills/glance-appwidget-updates-and-memory/SKILL.md` | Jetpack Glance 桌面小工具狀態更新、背景同步、Android 17 (API 37) `RemoteViews` Bitmap 記憶體限制與 `ActionCallback` 最佳實踐 |
| `glance-canonical-layouts` | `.agents/skills/glance-canonical-layouts/SKILL.md` | Jetpack Glance 官方標準小工具版型與響應式排版（`SizeMode` 與互動元件實作參考） |
| `edge-to-edge` | `.agents/skills/edge-to-edge/SKILL.md` | Edge-to-Edge 適配、系統狀態列／導覽列與鍵盤 IME insets 處理（對應 `targetSdk = 37`） |

### 規劃與 OpenSpec 規格驅動工作流 Skills（`.agents/skills/` & `.agents/workflows/`）

| Skill 名稱 | 路徑 | 適用時機 |
| :--- | :--- | :--- |
| `careful-planning` | `.agents/skills/careful-planning/SKILL.md` | 撰寫 OpenSpec proposal 或規格前，透過單選／多選訪談逐一收斂需求決策並產出 `decisions.md` |
| `openspec-explore` | `.agents/skills/openspec-explore/SKILL.md` | 探索需求、釐清架構與問題（對應 `.agents/workflows/opsx-explore.md`） |
| `openspec-propose` | `.agents/skills/openspec-propose/SKILL.md` | 建立新變更（產生 proposal、design、specs、tasks；對應 `.agents/workflows/opsx-propose.md`） |
| `openspec-apply-change` | `.agents/skills/openspec-apply-change/SKILL.md` | 依 OpenSpec tasks 實作變更（對應 `.agents/workflows/opsx-apply.md`） |
| `openspec-update-change` | `.agents/skills/openspec-update-change/SKILL.md` | 修訂與同步既有變更的規劃文件（對應 `.agents/workflows/opsx-update.md`） |
| `openspec-sync-specs` | `.agents/skills/openspec-sync-specs/SKILL.md` | 將變更的 delta specs 同步回主規格（對應 `.agents/workflows/opsx-sync.md`） |
| `openspec-archive-change` | `.agents/skills/openspec-archive-change/SKILL.md` | 封存已完成的變更（對應 `.agents/workflows/opsx-archive.md`） |

---

## 5. 開發與驗證原則 (Development & Verification Conventions)

1. **實作前對齊規格與設計**：撰寫 UI 或功能邏輯前，務必先確認 `KardoSpec.md` 與 `design/tactile-pop/DESIGN_SYSTEM.md`，確保版面配置、自動判斷規則、色彩與硬陰影規範完全一致。
2. **建置與單元測試驗證**：完成程式碼修改後，執行以下指令驗證建置與單元測試：
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```
3. **文件同步維護**：當產品需求或設計決策演進時，應同步更新 `KardoSpec.md`、`openspec/` 與 `design/tactile-pop/`，維持單一真實來源（Single Source of Truth）。
