# Proposal

## Why

目前在 `KardoListScreen` 點擊條碼項目會直接進入編輯頁（`CreateEditScreen`），無法一鍵開啟高亮放大條碼讓店員掃描；同時當桌面小工具（`KardoWidget`）在螢幕過暗或尺寸較小導致掃描器難以讀取時，點擊小工具條碼僅導向 `KardoHomeScreen`，缺乏獨立、專注且全螢幕高亮的掃描預覽畫面。新增共用的 `BarcodePreviewScreen` 可同時解決清單快速出示條碼與小工具掃描備援的痛點。

## What Changes

- 新增獨立直向全螢幕高亮掃描預覽頁 `BarcodePreviewScreen`（對應路由 `BarcodePreviewRoute(val barcodeId: String)`）：
  - 進入與回到前景（`ON_RESUME`）時自動將視窗亮度調至最大（`BRIGHTNESS_OVERRIDE_FULL`），離開或暫停（`ON_PAUSE`）時還原原本亮度。
  - 畫面中央呈現放大版掃描優先純白底條碼卡（`#FFFFFF` 底色、`#18181B` 條碼線條、條碼高度放大、顯示名稱與等寬條碼文字、不顯示載具／會員分類 Tag），深淺色模式皆維持純白條碼盒。
  - 維持純掃描介面（不放置編輯按鈕），僅於頂部提供返回操作；若 `barcodeId` 無效或已被刪除，顯示找不到條碼提示與返回按鈕。
- 調整 `KardoListScreen` 互動分工：
  - 點擊條碼項目列改為導覽至 `BarcodePreviewScreen`。
  - 於每個清單列右側新增獨立的「編輯」圖示按鈕（`KardoIconButton` + `KardoIcons.Edit`）進入 `CreateEditScreen` 編輯模式；複選框與右下角 FAB `+` 維持不變。
- 調整 `KardoHomeScreen` 互動：
  - 點擊上方 `BarcodeDisplayCard`（有選中條碼時）導覽至 `BarcodePreviewScreen`。
  - 移除 `KardoHomeRoute` 與 `KardoHomeRoot` 原本承擔的 `barcodeId` 與 `boostBrightness` Deep Link 處理邏輯。
- **BREAKING** 調整桌面小工具 Deep Link 導向目標：`MainActivity` 收到 `KardoDeepLink.Barcode`（`kardo://barcode/{id}?boostBrightness=true`）時，改為直接導覽至 `BarcodePreviewRoute(barcodeId)`，不再導向 `KardoHomeRoute`。
- 同步更新 `KardoSpec.md` 反映新增的高亮掃描預覽頁與導覽流程。

## Capabilities

### New Capabilities
- （無新增獨立 capability；相關規格納入既有的 `barcode` 與 `widget` capability 中）

### Modified Capabilities
- `barcode`: 新增 `BarcodePreviewScreen` 高亮掃描預覽頁需求，並修改 `KardoListScreen`（點擊列進預覽、獨立編輯按鈕進編輯）與 `KardoScreen`（點擊條碼卡進預覽）需求。
- `widget`: 新增點擊小工具條碼區透過 Deep Link 直接導覽至 `BarcodePreviewScreen` 並自動調高亮度之需求。

## Impact

- **`app` 模組**：`MainActivity.kt` 的 `KardoDeepLink.Barcode` 導覽目標由 `KardoHomeRoute` 改為 `BarcodePreviewRoute`。
- **`feature:barcode:presentation` 模組**：
  - 新增 `preview/` 套件（`BarcodePreviewContract.kt`、`BarcodePreviewViewModel.kt`、`BarcodePreviewScreen.kt`）並於 `BarcodePresentationModule.kt` 註冊 ViewModel。
  - 共用 `ScreenBrightnessEffect` 與擴充 `BarcodeDisplayCard` 支援 `onClick` 及可調條碼高度。
  - 更新 `KardoListContract.kt`、`KardoListViewModel.kt`、`KardoListScreen.kt`、`KardoHomeContract.kt`、`KardoHomeViewModel.kt`、`KardoHomeScreen.kt`、`BarcodeNavigation.kt`、字串資源與單元測試。
- **`feature:widget` 模組**：確認 `KardoWidgetContent.kt` 既有 `kardo://barcode/{id}?boostBrightness=true` Deep Link 與新導覽目標一致，並補齊相關規格與測試驗證。
- **專案文件**：同步更新 `KardoSpec.md`。
