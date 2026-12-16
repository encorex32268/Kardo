# Tasks

## 1. 共用元件與亮度控制

- [x] 1.1 將 `ScreenBrightnessEffect` 從 `KardoHomeScreen.kt` 抽離至 `feature/barcode/presentation/src/main/kotlin/com/lihan/kardo/feature/barcode/presentation/component/ScreenBrightnessEffect.kt`，維持進入與 `ON_RESUME` 時調至最大亮度（`BRIGHTNESS_OVERRIDE_FULL`）、`ON_PAUSE` 與 `onDispose` 時還原原亮度，並確認模組編譯通過。
- [x] 1.2 擴充 `feature/barcode/presentation/src/main/kotlin/com/lihan/kardo/feature/barcode/presentation/component/BarcodeDisplayCard.kt`，新增可選 `onClick: (() -> Unit)? = null` 與 `barcodeHeight: Dp = 64.dp` 參數（透傳至 `KardoCard` 與 `BarcodeCanvas`），並透過既有與新增的 Compose `@Preview` 確認渲染正確。

## 2. 新增 BarcodePreviewScreen 與單元測試

- [x] 2.1 於 `feature/barcode/presentation/src/main/kotlin/com/lihan/kardo/feature/barcode/presentation/preview/` 建立 `BarcodePreviewContract.kt`（定義 `BarcodePreviewState`、`BarcodePreviewAction`、`BarcodePreviewEvent`）與 `BarcodePreviewViewModel.kt`（透過 `SavedStateHandle.toRoute<BarcodePreviewRoute>()` 取得 `barcodeId`、讀取 `BarcodeRepository.getBarcodeById` 並以 `BarcodeTypeDetector` 與 `BarcodeMatrixEncoder` 編碼），並於 `BarcodePresentationModule.kt` 註冊 `viewModelOf(::BarcodePreviewViewModel)`。
- [x] 2.2 新增 `BarcodePreviewScreen.kt`（含 `BarcodePreviewRoot`、無狀態 `BarcodePreviewScreen` 與 Light/Dark/NotFound `@Preview`）及對應字串資源（`strings.xml`），確保進入時無條件啟用 `ScreenBrightnessEffect(enabled = true)`、中央呈現放大純白底條碼卡（`120.dp` 高度、無分類 Tag、無編輯按鈕）、頂部提供返回按鈕，且 `isNotFound` 時顯示找不到條碼提示與返回按鈕。
- [x] 2.3 新增 `BarcodePreviewViewModelTest.kt`（涵蓋有效載具與會員條碼載入編碼、無效或已刪除 ID 回傳 `isNotFound = true`、以及點擊返回觸發 `NavigateBack`），執行 `./gradlew :feature:barcode:presentation:testDebugUnitTest` 驗證通過。

## 3. 調整 KardoListScreen 與 KardoHomeScreen

- [x] 3.1 更新 `KardoListContract.kt`、`KardoListViewModel.kt` 與 `KardoListScreen.kt`：`OnItemClick` 改為發送 `NavigateToPreview(id)`、新增 `OnEditClick(id)` 發送 `NavigateToEdit(id)`，並於 `KardoListRow` 右側（複選框旁）新增 `KardoIconButton(icon = KardoIcons.Edit, ...)` 作為獨立編輯入口，同時更新 `KardoListViewModelTest.kt` 並執行單元測試驗證通過。
- [x] 3.2 更新 `KardoHomeContract.kt`、`KardoHomeViewModel.kt` 與 `KardoHomeScreen.kt`：新增 `OnBarcodeClick` 與 `NavigateToPreview(barcodeId)` 事件讓上方 `BarcodeDisplayCard` 可點擊進入預覽，並移除 `KardoHomeRoot` 原本的 `initialBarcodeId`、`boostBrightness` 與 `ScreenBrightnessEffect`，同時更新 `KardoHomeViewModelTest.kt` 並執行單元測試驗證通過。

## 4. 導覽路由與 Deep Link 串接

- [x] 4.1 更新 `BarcodeNavigation.kt`：新增 `@Serializable data class BarcodePreviewRoute(val barcodeId: String)` 並接線 `BarcodePreviewRoot`；將 `KardoHomeRoute` 簡化為 `@Serializable data object KardoHomeRoute`；接線 `KardoHomeRoot` 與 `KardoListRoot` 的 `onNavigateToPreview` 回呼。
- [x] 4.2 更新 `app/src/main/java/com/lihan/kardo/MainActivity.kt`：收到 `KardoDeepLink.Barcode` 時改為導覽至 `BarcodePreviewRoute(barcodeId = deepLink.barcodeId)`（搭配 `popUpTo<KardoHomeRoute> { inclusive = false }` 與 `launchSingleTop = true`），並確認 `KardoWidgetContent.kt` 既有的 `kardo://barcode/{id}?boostBrightness=true` 與 `KardoDeepLinkTest.kt` 測試皆維持通過。

## 5. 文件同步與整體驗證

- [x] 5.1 同步更新 `KardoSpec.md` 的導覽流程圖與畫面規格，補上 `BarcodePreviewScreen` 與 `KardoListScreen`／`KardoHomeScreen`／`KardoWidget` 導向預覽頁的說明。
- [x] 5.2 執行 `./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug` 確認所有單元測試通過且 Debug APK 建置成功。
