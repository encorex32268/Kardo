# Proposal

## Why

目前 `:feature:barcode` 各層模組與 `:core:database` 僅為空殼佔位實作，`BarcodeNavigation.kt` 也僅顯示文字 Placeholder，無法讓使用者建立、管理或預覽發票載具與會員條碼。在 `:core:designsystem` 已完成 Tactile Neo-Pop 設計系統的基礎上，現在必須實作完整的 Barcode Feature（包含領域邏輯、Room 本地持久化、MVI 畫面與桌面小工具同步介面），以交付 Kardo App 完整可操作的核心功能。

## What Changes

- **領域模型、自動偵測與 ZXing 條碼編碼（`:feature:barcode:domain`）**：
  - 新增 `BarcodeItem`、`BarcodeFormat`（`CODE_39`、`CODE_128`）、`BarcodeIconKey`（6 種）、`BarcodeToneKey`（10 種）與 `BarcodeValidationError`。
  - 實作 `BarcodeTypeDetector`（依前導 `/` 自動判斷發票載具或會員條碼，不提供手動切換器）、`BarcodeValidator`（Code 39 寬鬆字元驗證、Code 128 可列印 ASCII 驗證）、`BarcodeSorter`（載具優先排於前方，其餘依建立時間排序）與 `ZxingBarcodeMatrixEncoder`（基於純 JVM `com.google.zxing:core` 產生一維條碼模組陣列）。
  - 定義 `BarcodeRepository` 與 `WidgetSyncNotifier` 介面。
- **Room 資料庫與離線優先資料層（`:core:database`、`:feature:barcode:data`、`:feature:widget`）**：
  - 於 `:core:database` 建立 `BarcodeEntity`、`BarcodeDao`、`KardoDatabase`（v1）並註冊 Koin 依賴。
  - 於 `:feature:barcode:data` 實作 `BarcodeMappers` 與 `OfflineFirstBarcodeRepository`（套用 `BarcodeSorter`、以 `Result<T, DataError.Local>` 封裝本地錯誤，並在每次資料異動成功後通知 `WidgetSyncNotifier`）。
  - 於 `:feature:widget` 提供 `NoOpWidgetSyncNotifier` 預設 Koin 綁定，作為後續實作 Glance 桌面小工具前的最小同步介面。
- **MVI 三大畫面、條碼畫布與導覽整合（`:feature:barcode:presentation`）**：
  - **BREAKING** — 替換 `BarcodeNavigation.kt` 中的 Placeholder 畫面為完整的 `KardoHomeRoot`/`KardoHomeScreen`（上條碼、下選單水平滾動槽位與 `+` 槽位）、`KardoListRoot`/`KardoListScreen`（不限數量勾選、點擊編輯、右下角 FAB `+`）與 `CreateEditRoot`/`CreateEditScreen`（Icon 與 10 色自選 → 內容輸入與自動偵測徽章 → 即時預覽與刪除確認）。
  - 實作 `BarcodeCanvas` 與 `BarcodeDisplayCard`（強制純白底 `#FFFFFF`＋深墨線條 `#18181B`，不顯示分類 Tag，右上角顯示條碼字串）。
  - 於各層補齊對抗式單元測試（Domain、Data、Presentation ViewModel）。

## Capabilities

### New Capabilities
- `barcode`: 定義 Kardo App 的發票載具與會員條碼管理能力，涵蓋自動格式判斷（`/` 前導判定 Code 39 / Code 128）、字元驗證與一維矩陣編碼、本地 Room 持久化與載具優先排序、小工具同步通知契約，以及 `KardoScreen`、`KardoListScreen`、`CreateEditScreen` 的互動行為與畫面規格。

### Modified Capabilities
<!-- 無既有規格需修改 -->

## Impact

- **受影響模組**：`:feature:barcode:domain`、`:core:database`、`:feature:barcode:data`、`:feature:barcode:presentation`、`:feature:widget`（僅新增 `NoOpWidgetSyncNotifier` 綁定）。
- **依賴項更新**：於 `gradle/libs.versions.toml` 新增 `com.google.zxing:core:3.5.3`（純 JVM 函式庫，供 `:feature:barcode:domain` 編碼使用）。
- **下游整合**：`:app` 既有 `KardoApplication` 與 `MainActivity` 已接入各模組 Koin modules 與 `barcodeGraph`，無需修改 `:app` 結構即可整合上線；未來 Glance 桌面小工具將直接消費 `BarcodeRepository`、`BarcodeMatrixEncoder` 並替換 `WidgetSyncNotifier` 實作。
