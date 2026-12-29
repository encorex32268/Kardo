<div align="center">

<img src="design/appicon/kardo-icon-v1-playstore-512.png" alt="Kardo App Icon" width="120" />

<br />

<a href="https://play.google.com/store/apps/details?id=com.lihan.kardo"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="200" /></a>

# Kardo

**結帳不開 App，桌面小工具一秒切換載具與會員條碼。**

[![Android CI](https://github.com/encorex32268/Kardo/actions/workflows/android-ci.yml/badge.svg)](https://github.com/encorex32268/Kardo/actions/workflows/android-ci.yml)
[![Release](https://img.shields.io/github/v/release/encorex32268/Kardo)](https://github.com/encorex32268/Kardo/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.02.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Jetpack Glance](https://img.shields.io/badge/Jetpack%20Glance-1.1.1-3DDC84?logo=android&logoColor=white)](https://developer.android.com/develop/ui/compose/glance)
[![Android API](https://img.shields.io/badge/API-24%20--%2037-18181B)](https://developer.android.com/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

</div>

---

**Kardo**（`com.lihan.kardo`）是一款專注於顯示「**台灣電子發票載具**」與「**會員條碼**」的離線優先 Android 應用程式。採用 **Tactile Neo-Pop（新普普實體卡匣）** 設計系統，透過 **桌面小工具（`KardoWidget`）** 讓使用者免開 App 即可在桌面快速切換通路並出示條碼。

---

## 影片

<p align="center">
  <img src="docs/media/kardo-promo-16x9.gif" alt="Kardo 宣傳影片" width="720" />
</p>

---

## 畫面截圖 (Screenshots)

### 應用程式畫面

| 主畫面／小工具預覽 | 條碼清單管理 | 新增／編輯條碼 | 高亮掃描預覽 |
| :---: | :---: | :---: | :---: |
| <img src="docs/media/screenshot-home.png" alt="Kardo Home Screen" width="220" /> | <img src="docs/media/screenshot-list.png" alt="Kardo List Screen" width="220" /> | <img src="docs/media/screenshot-create.png" alt="Create Edit Screen" width="220" /> | <img src="docs/media/screenshot-preview.png" alt="Barcode Preview Screen" width="220" /> |

### 桌面小工具 (`KardoWidget`)

| 發票載具（固定首欄） | 7-ELEVEN 會員條碼 | 全家 FamilyMart 會員條碼 |
| :---: | :---: | :---: |
| <img src="docs/media/screenshot-widget-carrier.jpg" alt="KardoWidget Carrier" width="220" /> | <img src="docs/media/screenshot-widget-711.jpg" alt="KardoWidget 7-ELEVEN" width="220" /> | <img src="docs/media/screenshot-widget-familymart.jpg" alt="KardoWidget FamilyMart" width="220" /> |

---

## 核心功能 (Features)

- **桌面小工具即時切換（Jetpack Glance）**：
  - 採用「**上條碼、下選單**」人體工學配置，方便結帳時將手機頂端朝前遞給店員掃描。
  - **第一張發票載具固定於左下首欄**並以分隔線區隔，其餘會員卡依小工具尺寸響應式計算每頁槽位數（`1`–`6` 格），並透過循環分頁按鈕（`1/N`）快速換頁。
  - 上方附 `KARDO` 品牌膠囊與置中限寬條碼，點擊條碼區透過 Deep Link 直接開啟高亮掃描預覽；空狀態時可由 `+` 槽位（`kardo://list`）直達清單。
- **自動判斷條碼格式（無手動分類器）**：
  - 依輸入內容是否帶有前導斜線 `/` 自動識別：以 `/` 開頭判定為電子發票載具（**Code 39**），其餘判定為一般會員條碼（**Code 128**）。
- **高亮掃描預覽頁（`BarcodePreviewScreen`）**：
  - 進入或回到前景時自動將螢幕亮度調至最大，離開或暫停時自動還原原本亮度，並強制維持純白底（`#FFFFFF`）與深墨線條（`#18181B`）。
- **Tactile Neo-Pop 設計系統與多款主題**：
  - 支援 **Light Mode（暖奶油畫布）** 與 **Dark Mode（深墨實體卡匣）** 一鍵切換（停用 Dynamic Color 以保持品牌識別與掃描對比）。
  - 內建 **6 款主題包**（`Classic` 預設免費，以及 5 款贊助者主題：`Retro Receipt`、`Pocket Console`、`Matcha Paper`、`Cyber Pop`、`Berry Soda`），所有主題皆維持掃描優先白底條碼區。
  - 提供 **24 款單色圖示**（發票載具、7-ELEVEN、全家 FamilyMart、全聯 PX Mart 與 20 款 Lucide 生活分類圖示）與 **10 種高對比糖果色票** 自由搭配。
- **設定頁與贊助者方案（`SettingsScreen` / Google Play Billing）**：
  - 免費方案可於主畫面與桌面小工具同時顯示最多 5 張卡片；一次買斷贊助即可解鎖無上限顯示、5 款額外主題包、**6 款限定 App Icon**（透過 `activity-alias` 動態切換）與**自訂桌面小工具品牌膠囊**（文字與顏色），並支援恢復購買與開發者筆記。
- **JSON 備份匯出與合併匯入**：
  - 支援於設定頁將所有條碼匯出為 JSON 備份檔，並可匯入既有備份進行合併（保留既有資料並回報匯入結果）。
- **橫向與平板響應式排版**：
  - 支援橫向螢幕與平板裝置的最大寬度約束與捲動操作。
- **離線優先本地儲存與即時同步**：
  - 所有條碼資料皆儲存於本地 Room 資料庫，主題與小工具選取狀態透過 DataStore 持久化；App 內異動即時同步至桌面小工具。

---

## 技術棧 (Tech Stack)

| 類別 | 技術與版本 |
| :--- | :--- |
| **語言與建置** | Kotlin `2.2.10` · AGP `9.5.3` · Java `11` · `build-logic` Convention Plugins |
| **SDK 範圍** | `minSdk = 24` · `compileSdk = 37` · `targetSdk = 37` |
| **UI 框架** | Jetpack Compose（BOM `2026.02.01` · Material 3）· Core Splashscreen `1.0.1` |
| **桌面小工具** | Jetpack Glance `1.1.1`（`SizeMode.Exact` · RGB_565 Bitmap 快取） |
| **架構與導覽** | MVI + Clean Architecture · Navigation Compose `2.9.0`（Type-safe + Kotlinx Serialization `1.8.1`） |
| **資料與 DI** | Room `2.7.2`（KSP `2.3.6`）· DataStore Preferences `1.1.1` · Koin `4.1.0` |
| **條碼編碼** | ZXing Core `3.5.3`（Code 39 / Code 128） |
| **內購與贊助** | Google Play Billing `9.2.1`（`billing-ktx`） |
| **測試** | `kotlin.test` · AssertK `0.28.1` · `kotlinx-coroutines-test` `1.10.2` · Compose UI Test · Espresso `3.7.0` |

---

## 專案模組架構 (Architecture & Modules)

```text
Kardo
├── app                         # Application 進入點、Koin 初始化、MainActivity、Deep Link 路由、動態 App Icon（activity-alias）
├── build-logic/convention      # 共用 Gradle Convention Plugins（Android / Compose / Feature / Room）
├── core
│   ├── domain                  # Result<T, E>、DataError、ThemeMode、AppThemePack、AppIcon、WidgetBrandPillConfig、SupporterEntitlement
│   ├── data                    # DataStoreThemePreferencesRepository、DataStoreWidgetAppearancePreferencesRepository、PlayBillingSupporterRepository
│   ├── database                # Room KardoDatabase、BarcodeDao、BarcodeEntity
│   ├── presentation            # UiText、ObserveAsEvents、DataErrorToText
│   └── designsystem            # Tactile Neo-Pop 色彩/字體/圓角/陰影 Tokens、基礎元件與 24 款圖示
└── feature
    ├── barcode
    │   ├── domain              # BarcodeItem、格式自動偵測、驗證器、ZXing 編碼介面、BarcodeBackupRepository
    │   ├── data                # OfflineFirstBarcodeRepository、DataStoreHomePreferencesRepository、DefaultBarcodeBackupRepository（JSON 編解碼）、Mappers
    │   └── presentation        # KardoHomeScreen、KardoListScreen、CreateEditScreen、BarcodePreviewScreen、SettingsScreen
    └── widget                  # KardoWidget、KardoWidgetContent、WidgetStateResolver、Bitmap 渲染與同步
```

### 支援的 Deep Links

| URI | 用途 |
| :--- | :--- |
| `kardo://barcode/{id}?boostBrightness=true` | 從桌面小工具點擊條碼區，直接開啟對應條碼的高亮掃描預覽頁 |
| `kardo://list` | 從桌面小工具空狀態新增槽位，開啟條碼清單管理頁 |

---

## 下載安裝 (Download)

- **Google Play 商店**：[前往 Google Play 下載 Kardo](https://play.google.com/store/apps/details?id=com.lihan.kardo)
- **GitHub Releases**：亦可前往 [GitHub Releases](https://github.com/encorex32268/Kardo/releases/latest) 下載最新版本的 APK。

---

## 開發與建置 (Getting Started)

```bash
# 複製專案
git clone https://github.com/encorex32268/Kardo.git
cd Kardo

# 建置 Debug APK
./gradlew assembleDebug

# 執行全部單元測試（含純 JVM 模組）
./gradlew testDebugUnitTest :core:domain:test :feature:barcode:domain:test

# 執行 UI / E2E 測試（需連線模擬器或實體裝置）
./gradlew :app:connectedDebugAndroidTest
```

---

## 相關文件 (Documentation)

- [產品規格書 (`KardoSpec.md`)](KardoSpec.md)
- [AI Coding Agent 協作指引 (`AGENTS.md`)](AGENTS.md)
- [Tactile Neo-Pop 設計系統規範 (`design/tactile-pop/DESIGN_SYSTEM.md`)](design/tactile-pop/DESIGN_SYSTEM.md)
- [OpenSpec 規格與變更記錄 (`openspec/`)](openspec/)

---

## 授權與聲明 (License & Acknowledgments)

- **授權條款**：本專案採用 [Apache License 2.0](LICENSE) 授權。
- **第三方資源致謝**：
  - **字型**：`Outfit` 與 `Space Mono`（SIL Open Font License 1.1，來源：Google Fonts）
  - **圖示**：20 款生活消費分類圖示來自 [Lucide Icons](https://lucide.dev/)（ISC License）
  - **條碼編碼**：[ZXing Core](https://github.com/zxing/zxing)（Apache License 2.0）
- **商標免責聲明**：本專案內建之 7-ELEVEN、全家 FamilyMart、全聯 PX Mart 等名稱與單色圖示，其商標及相關權利皆歸原所屬公司所有。本專案僅供使用者管理與辨識個人會員條碼之用，與上述品牌無任何官方合作、贊助或授權關係。
