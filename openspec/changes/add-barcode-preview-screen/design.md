# Design

## Context

目前專案已具備完整的三層模組結構（`app`、`feature:barcode:presentation`、`feature:widget`、`core:designsystem`），並於 `KardoHomeScreen.kt` 內建有 `ScreenBrightnessEffect` 與 `KardoDeepLink`（`kardo://barcode/{id}?boostBrightness=true`）的 Deep Link 機制（參閱 `proposal.md`）。然而現有架構將 Deep Link 導向 `KardoHomeRoute`、`KardoListScreen` 點擊列直接導向 `CreateEditScreen`，導致清單與小工具皆缺乏專注的高亮全螢幕掃描預覽體驗。本設計依據專案既有 MVI（`android-presentation-mvi`）、Compose 元件規範（`android-compose-components`）與 Type-Safe Navigation（`android-navigation`）規範，規劃 `BarcodePreviewScreen` 及其三處入口的整合方式。

## Goals / Non-Goals

**Goals:**
- 建立獨立直向全螢幕 `BarcodePreviewScreen`，共用 `BarcodeDisplayCard` 與抽離後的 `ScreenBrightnessEffect`，提供一致的高亮放大條碼掃描體驗。
- 統一由 `KardoListScreen`、`KardoHomeScreen` 與 `KardoWidget` Deep Link 導覽至 `BarcodePreviewRoute(barcodeId)`。
- 保持 `KardoListScreen` 清單列的編輯可達性（新增獨立 `KardoIconButton` 編輯按鈕），並維持 `BarcodePreviewScreen` 為純掃描無編輯按鈕的簡潔介面。

**Non-Goals:**
- 不新增橫向旋轉或手勢縮放條碼功能。
- 不修改 `KardoWidget` 的小工具 UI 版面或 Deep Link URI 格式（繼續沿用既有的 `kardo://barcode/{id}?boostBrightness=true`）。
- 不變更資料庫 Schema、Repository 介面或條碼編碼演算法。

## Decisions

### 1. 獨立路由 `BarcodePreviewRoute` 與簡化 `KardoHomeRoute`
- **決策**：在 `BarcodeNavigation.kt` 新增 `@Serializable data class BarcodePreviewRoute(val barcodeId: String)`，並將 `KardoHomeRoute` 簡化為 `@Serializable data object KardoHomeRoute`（移除 `barcodeId` 與 `boostBrightness` 參數）。
- **替代方案**：在 `KardoHomeScreen` 內以 Dialog 或全螢幕 Overlay 實作預覽。但此方式會讓 `KardoListScreen` 必須先回到 `KardoHomeScreen` 才能預覽，且破壞獨立頁面的返回堆疊語意，故不採用。
- **理由**：獨立路由可讓 `KardoHomeScreen`、`KardoListScreen` 與 `MainActivity` Deep Link 以相同方式導覽至預覽頁，返回時自然回到原本頁面（從小工具 Deep Link 進入時則以 `popUpTo<KardoHomeRoute> { inclusive = false }` 確保返回鍵能回到 `KardoHomeScreen`）。

### 2. 共用 `ScreenBrightnessEffect` 與擴充 `BarcodeDisplayCard`
- **決策**：
  - 將 `ScreenBrightnessEffect` 從 `KardoHomeScreen.kt` 移至 `feature/barcode/presentation/component/ScreenBrightnessEffect.kt`，於 `BarcodePreviewRoot` 無條件啟用（進入與 `ON_RESUME` 設為 `BRIGHTNESS_OVERRIDE_FULL`，`ON_PAUSE` 與 `onDispose` 還原原亮度）。
  - 為 `BarcodeDisplayCard` 增加可選參數 `barcodeHeight: Dp = 64.dp` 與 `onClick: (() -> Unit)? = null`（直接透傳至內部 `KardoCard(onClick = onClick)`），使 `KardoHomeScreen` 可點擊預覽、`BarcodePreviewScreen` 可放大條碼高度（如 `120.dp`）。
- **理由**：避免複製貼上亮度控制與條碼卡片繪製邏輯，同時維持 `KardoCard` 既有的 Tactile Neo-Pop 按壓位移與硬陰影回饋。

### 3. `BarcodePreviewViewModel` 與 MVI 狀態設計
- **決策**：於 `com.lihan.kardo.feature.barcode.presentation.preview` 套件建立 `BarcodePreviewContract.kt`、`BarcodePreviewViewModel.kt`、`BarcodePreviewScreen.kt`（含 `BarcodePreviewRoot` 與無狀態 `BarcodePreviewScreen`），並於 `BarcodePresentationModule.kt` 註冊。
  - `BarcodePreviewViewModel` 透過 `SavedStateHandle.toRoute<BarcodePreviewRoute>()` 取得 `barcodeId`，呼叫 `BarcodeRepository.getBarcodeById(barcodeId)` 讀取資料並以 `BarcodeTypeDetector` + `BarcodeMatrixEncoder` 編碼產生 `BooleanArray`。
  - State 區分 `isLoading`、條碼資料（`title`、`code`、`modules`）與 `isNotFound`，確保若條碼已被刪除或帶入無效 ID 時顯示清楚的找不到提示與返回按鈕。
- **替代方案**：改由 `observeAllBarcodes()` 持續監聽。但 `BarcodePreviewScreen` 為純掃描頁（無編輯功能），單次載入 `getBarcodeById` 已足夠且邏輯更單純；`SavedStateHandle` 亦能自然應對 Process Death。

### 4. `KardoListScreen` 清單列交互與 `KardoIconButton` 編輯按鈕
- **決策**：
  - `KardoListAction.OnItemClick(id)` 改為觸發 `KardoListEvent.NavigateToPreview(id)`；新增 `KardoListAction.OnEditClick(id)` 觸發 `KardoListEvent.NavigateToEdit(id)`。
  - `KardoListRow` 保持整列 `KardoCard(onClick = onClick)` 開啟預覽，右側依序配置 `KardoIconButton(icon = KardoIcons.Edit, ...)` 與 `KardoCheckbox`。
- **理由**：`KardoIconButton` 已內建 `48.dp` 最小觸控目標與獨立 `clickable`，可避免誤觸整列預覽事件，並符合 Tactile Neo-Pop 觸控元件規範。

### 5. `MainActivity` 與 `KardoDeepLink` 相容性
- **決策**：`MainActivity.kt` 處理 `KardoDeepLink.Barcode` 時改為 `navController.navigate(BarcodePreviewRoute(barcodeId = deepLink.barcodeId))`（搭配 `popUpTo<KardoHomeRoute> { inclusive = false }` 與 `launchSingleTop = true`）。保留 `KardoDeepLink.parse` 對 `boostBrightness` 參數的解析以維持既有單元測試與小工具 URI 相容性。
- **理由**：`KardoWidgetContent.kt` 既有的 `kardo://barcode/{id}?boostBrightness=true` 無需更動即可直接對應至新預覽頁（`BarcodePreviewScreen` 本身即預設啟用最大亮度）。

## Risks / Trade-offs

- **清單列空間緊縮** → `KardoListRow` 右側同時放置 `KardoIconButton`（48dp 觸控區）與 `KardoCheckbox`，在窄螢幕裝置上可能壓縮標題文字寬度。需為標題與條碼文字維持 `Modifier.weight(1f)` 搭配 `maxLines = 1` 與 `TextOverflow.Ellipsis`，並透過 Light/Dark `@Preview` 檢查版面。
- **小工具 Deep Link 多次點擊切換條碼** → 若使用者已透過小工具開啟 `BarcodePreviewRoute("A")`，回到桌面再點擊小工具上的條碼 `"B"`，因使用 `launchSingleTop = true` 搭配 `popUpTo<KardoHomeRoute>`，新舊路由參數不同會正確建立對應 `"B"` 的實例並從 `SavedStateHandle` 讀取新 ID。
