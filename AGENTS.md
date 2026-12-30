# Kardo — AGENTS.md

本文件為 AI Coding Agents 在 **Kardo** 專案中協作、設計與實作的統一指引，整合了產品規格、設計系統（Design System）、專案內建 Skills 與開發驗證規範。

---

## 1. 專案概述 (Project Overview)

- **專案名稱**：Kardo (`com.lihan.kardo`)
- **產品定位**：專注於顯示「**發票載具條碼**」與「**會員條碼**」的 Android 應用程式，核心價值在於透過 **桌面小工具（Home Screen Widget / `KardoWidget`）** 讓使用者無需開啟 App，即可直接在手機桌面快速切換種類並出示條碼。
- **目前技術棧**（依據 `gradle/libs.versions.toml`、`settings.gradle.kts` 與 `app/build.gradle.kts`）：
  - **語言與建置**：Kotlin `2.2.10`、AGP `9.5.3`、Java `11`、`build-logic` Convention Plugins
  - **SDK 版本**：`minSdk = 24`、`compileSdk = 37`、`targetSdk = 37`
  - **多模組架構**：`:app`、`:core:domain`、`:core:data`、`:core:database`、`:core:presentation`、`:core:designsystem`、`:feature:barcode:domain`、`:feature:barcode:data`、`:feature:barcode:presentation`、`:feature:widget`
  - **UI 與小工具**：Jetpack Compose（Compose BOM `2026.02.01`、Material 3）、Jetpack Glance `1.1.1`、Core Splashscreen `1.0.1`
  - **資料與依賴注入**：Room `2.7.2` + KSP `2.3.6`、DataStore Preferences `1.1.1`、Koin `4.1.0`
  - **導覽與條碼編碼**：Navigation Compose `2.9.0` + Kotlinx Serialization `1.8.1`、ZXing Core `3.5.3`
  - **單元測試**：`kotlin.test`、AssertK `0.28.1`、`kotlinx-coroutines-test` `1.10.2`

---

## 2. 產品規格 (Product Specification)

- **核心規格來源**：`KardoSpec.md`
- **規格管理目錄**：`openspec/`（包含 `openspec/config.yaml`、`openspec/specs/`、`openspec/changes/`）

### 核心畫面與元件
| 名稱 | 角色與職責 |
| :--- | :--- |
| `KardoHomeScreen` (`KardoHomeRoot` / `KardoHomeRoute`) | 主畫面／小工具配置預覽頁（所見即所得）：右上角提供 Light/Dark 主題切換按鈕（`ThemeMode`）；上方顯示 `BarcodeDisplayCard`（點擊導覽至 `BarcodePreviewScreen`）；下方配置水平 `LazyRow` 圓角方塊槽位與 `+` 槽位；下方另附可關閉的黃色 `DeckNote` 提示卡 |
| `KardoListScreen` (`KardoListRoot` / `KardoListRoute`) | 條碼清單管理頁：右上角顯示 `KardoSyncChip`（已選張數），勾選 Checkbox 同步顯示於主畫面與小工具、點擊項目列進入 `CreateEditScreen` 編輯，右下角 FAB `+` 新增 |
| `BarcodePreviewScreen` (`BarcodePreviewRoot` / `BarcodePreviewRoute`) | 直向高亮掃描預覽頁：透過 `ScreenBrightnessEffect` 於進入／回到前景時自動將螢幕亮度調至最大，暫停或離開時還原；支援找不到條碼時的回退提示；可從 `KardoHomeScreen` 或桌面小工具 Deep Link（`kardo://barcode/{id}?boostBrightness=true`）開啟 |
| `CreateEditScreen` (`CreateEditRoot` / `CreateEditRoute`) | 新增／編輯條碼頁：頂部右側提供儲存按鈕與（編輯模式）刪除按鈕（附確認對話框）；內容由上而下為：圖示與 10 色選擇（5 個快速圖示 + `+` 開啟 4 欄 `ModalBottomSheet` 挑選全部 24 款圖示）→ 內容輸入與自動偵測徽章 → 即時預覽卡匣 |
| `KardoWidget` (`feature:widget`) | Jetpack Glance（`SizeMode.Exact`）桌面小工具：上方純白掃描條碼區頂部附黃色 `KARDO` Brand Pill，中央顯示置中限寬 `40dp` 條碼，底部左側顯示名稱、右側顯示條碼文字，點擊條碼區透過 Deep Link 開啟 `BarcodePreviewScreen`；下方將第一張發票載具固定於最左側並以垂直分隔線區隔，其餘卡片依小工具寬高響應式計算每頁槽位數，並以循環分頁按鈕（`1/N`）切換（空狀態時顯示 `+` 槽位以 `kardo://list` 開啟條碼清單） |

### 不可違反的產品規則
1. **「上條碼、下選單」版面配置**：`KardoHomeScreen` 與 `KardoWidget` 皆固定採用上方顯示條碼、下方配置圓角正方形 Icon 槽位（`KardoHomeScreen` 為水平 `LazyRow` + `+` 槽位；`KardoWidget` 將第一張載具釘選於左側並搭配分隔線，其餘卡片採用響應式循環分頁）。
2. **自動判斷條碼類型（無手動分類選擇器）**：不提供「發票載具 / 會員條碼」手動切換器；依條碼內容是否帶有前導斜線 `/` 自動判斷（以 `/` 開頭判定為發票載具 `Code 39`，否則為一般會員條碼 `Code 128`）。
3. **條碼顯示區不顯示分類 Tag**：上方條碼區不顯示載具或會員分類標籤；於條碼**下方左側顯示名稱、下方右側顯示條碼文字內容**（小工具在高度 `< 140dp` 時自動隱藏 Brand Pill 與底部文字）。
4. **App 與桌面小工具即時同步與 Deep Link**：在 `KardoHomeScreen`、`KardoListScreen` 或 `CreateEditScreen` 的資料或選取異動，必須同步反映至 `KardoWidget`；小工具支援透過 `kardo://barcode/{id}?boostBrightness=true` 開啟高亮掃描預覽，以及 `kardo://list` 開啟條碼清單。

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
3. **暖奶油畫布 ＋ 深色模式 ＋ 10 色自選糖果色盤**：
   - Light Mode 畫布底色使用暖奶油色系（`#F6F0DF` / `#FFFDF7`）；Dark Mode（`DarkKardoColors`）使用深墨畫布（`#141316` 頁面底色、`#1C1B20` 畫布、`#FAF7F0` 邊框、`#000000` 硬陰影），並刻意停用 Dynamic Color 以維持品牌視覺一致性。
   - **掃描優先不變量**：即使在 Dark Mode，條碼區仍強制維持 `surfaceBarcode = #FFFFFF`、`textBarcode = #18181B`（`BarcodeBox` 邊框維持 `#18181B`），所有 10 種糖果色表面維持 `textOnCandy = #18181B`。
   - **圖示與顏色解耦**：Icon 不綁定預設顏色，使用者可從 10 種高對比粉彩糖果色中自由選擇：`yellow` (`#FFD43B`)、`peach` (`#FDBA74`)、`coral` (`#FDA4AF`)、`pink` (`#F9A8D4`)、`lilac` (`#D8B4FE`)、`sky` (`#93C5FD`)、`aqua` (`#67E8F9`)、`mint` (`#6EE7B7`)、`lime` (`#BEF264`)、`cloud` (`#E2E8F0`)。
4. **文字對比規則**：在所有 10 種糖果色表面上**禁止使用白色文字**，一律使用深墨色 `#18181B`（Light Mode 次要說明文字 `#52525B`、停用/Placeholder `#A1A1AA`；Dark Mode 主文字 `#FAF7F0`、次要文字 `#B4B4BC`、停用 `#71717A`）。
5. **字體規範**：一般 UI 與標題使用 `Outfit` + `Noto Sans TC`（Android 內建 `Outfit` 與 `Space Mono` 字型檔，繁體中文使用系統 CJK 回退），條碼字串、Monospace 輸入與自動偵測徽章使用 `Space Mono`。
6. **圖示系統與啟動圖示（24 款內建單色 `KardoCardIcon` ＋ Kardo v1 App Icon）**：
   - `core:designsystem` 內建 24 款單色 `KardoCardIcon` 向量圖示：4 款載具與台灣在地通路／品牌自製 SVG（發票載具、7-ELEVEN、全家 FamilyMart、全聯 PX Mart）搭配 20 款 **[Lucide Icons](https://lucide.dev/icons/)** 通用生活消費分類圖示。
   - 應用程式啟動圖示（`design/appicon/`）採用 Kardo v1 Tactile Neo-Pop 設計，並搭配同底色的 Android Splash Screen。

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
2. **功能新增或修 Bug 後完整測試與建置驗證**：當新增功能或修復 Bug 完成後，依序執行以下指令驗證建置與所有測試：
   ```bash
   # 全部 Unit Test（含純 JVM 模組）
   ./gradlew testDebugUnitTest :core:domain:test :feature:barcode:domain:test

   # 全部 UI / E2E Test（需已連線模擬器或裝置；若無裝置則主動提示使用者）
   ./gradlew :app:connectedDebugAndroidTest

   # Debug 建置驗證
   ./gradlew assembleDebug
   ```
3. **測試保護與開發紀律**：
   - **既有測試唯讀原則**：新增功能或修改既有程式碼時，不得預先修改既有 Test Code；完成修改後先執行既有測試。若測試失敗，預設視為產品碼回歸並優先修復產品碼，僅在產品規格明確變更時才更新既有測試。
   - **修 Bug 採 TDD**：修復 Bug 時，先撰寫能重現問題的失敗測試（Red），再修改產品碼使其通過（Green）。
   - **新功能補測試**：純邏輯／Domain／ViewModel 優先以規格驅動（可採 TDD）補齊單元測試；UI 流程於畫面穩定後補齊 E2E 測試。
4. **文件同步維護**：當產品需求或設計決策演進時，應同步更新 `KardoSpec.md`、`openspec/` 與 `design/tactile-pop/`，維持單一真實來源（Single Source of Truth）。
5. **Release / R8 Full Mode 防禦檢查（新增 SDK／反射元件必檢）**：
   - Debug 建置關閉 R8，**Debug 測試通過不代表 Release 不會閃退**；Release 啟用 `isMinifyEnabled = true`（R8 Full Mode），舊版套件的無 body `-keep class * implements/extends ...` consumer 規則不會保留無參數建構子 `<init>()`（已知案例：`WorkManager InputMerger`、`Glance ActionCallback`、`firebase-components ComponentRegistrar` / ML Kit）。
   - 凡新增或升級涉及反射、自動探索（`ContentProvider` / `Service` / `ComponentDiscovery`）、WorkManager、Glance、Firebase / ML Kit、GMS SDK 或序列化路由的依賴，發布前必須：
     1. 執行 `./gradlew :app:assembleRelease`，檢查 `app/build/outputs/mapping/release/configuration.txt` 是否有缺少 `{ <init>(); }` 的 consumer `-keep class` 規則，並於 `app/proguard-rules.pro` 補上明確建構子 keep 規則。
     2. 檢查 `app/build/outputs/mapping/release/seeds.txt` 與 `mapping.txt`，確認關鍵反射類別保留 `<init>()`。
     3. 以簽章後的 Release APK 安裝到模擬器或實機走過受影響流程，並確認 `adb logcat` 無 `FATAL EXCEPTION`、`ComponentDiscovery` 或 `NoSuchMethodException` 警告。

### 程式碼組織與可讀性規範 (Code Organization & Readability)
適用於所有層級（`domain`、`data`、`presentation`、`widget`）：
1. **Interface 與實作分離**：`interface` 與其具體實作類別（implementation）必須放在不同的 `.kt` 檔案中（例如 `BackupDocumentIo.kt` 與 `ContentResolverBackupDocumentIo.kt`），禁止合併於同一檔案。
2. **Model 拆分獨立檔案**：當有多個 Model（`data class`、`enum class`、DTO）時，避免全部集中在同一個 `*Models.kt` 或與 Codec / Repository 混放，應依職責拆分為獨立檔案。
3. **不直覺的 Model 加上簡短註解**：若 Model、DTO 或欄位的命名與語意不夠直覺明確（例如單位、回退規則、狀態邊界或欄位用途），應加上簡短的 KDoc 或行內註解說明。
