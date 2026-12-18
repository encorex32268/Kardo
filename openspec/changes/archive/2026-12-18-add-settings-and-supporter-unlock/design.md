# Design

## Context

本設計文件承接 [proposal.md](file:///Users/lihan/SideProject/Kardo/openspec/changes/add-settings-and-supporter-unlock/proposal.md) 與 [decisions.md](file:///Users/lihan/SideProject/Kardo/openspec/changes/add-settings-and-supporter-unlock/decisions.md)，針對 Kardo 現有多模組架構（`:core:domain`、`:core:data`、`:core:designsystem`、`:feature:barcode:presentation`、`:feature:widget`、`:app`）進行跨模組整合設計。

目前程式碼現況：
- `:core:domain` 定義了 `ThemePreferencesRepository`（管理 `ThemeMode` 與 `AppThemePack`）與 `SubscriptionRepository`（目前由 `LocalSubscriptionRepository` 固定回傳 `SubscriptionPlan.FREE(maxSelectedBarcodes = 5)`）。
- `:feature:barcode:presentation` 的 `KardoListViewModel` 依 `SubscriptionPlan` 限制最多 5 張選取；`KardoHomeScreen` 右上角僅有深淺色按鈕、底部放有 `ThemeStylePickerCard`，且 `BarcodeDisplayCard` 固定顯示 `R.string.barcode_card_brand_name`。
- `:feature:widget` 的 `KardoWidget` 目前透過 `ThemePreferencesRepository` 讀取主題與深淺色，頂部固定顯示 `"KARDO"` 膠囊（高度 `< 140dp` 時自動隱藏）。

## Goals / Non-Goals

**Goals:**
- 以純領域模型與 Repository 介面隔離 Google Play Billing SDK（`:core:data` 實作），讓 ViewModel 與測試保持無 Android 依賴與可 Fake 化。
- 透過單一 `WidgetAppearancePreferencesRepository`（共用偏好 DataStore）讓 `KardoHomeViewModel`、`SettingsViewModel` 與 `KardoWidget` 即時同步頂部膠囊設定。
- 在 `MainActivity` 啟動與設定頁「恢復購買」時執行連網查驗，並於明確確認退費／撤銷時安全降級外觀並同步小工具。

**Non-Goals:**
- 不自建後端驗證伺服器或帳號登入系統（購買權限綁定 Google Play 帳號）。
- 不包含多級距贊助、消耗型打賞（Consumable）、小工具條碼高度段數、背景透明度、或設定頁外部連結／意見回饋信箱。
- 不新增或修改現有 5 套主題（`Classic`、`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`）的色票與字體定義。

## Decisions

### 1. 領域模型與移除 5 張上限（`:core:domain`）
- **頂部膠囊設定模型 `WidgetBrandPillConfig`**：
  - 定義 `WidgetBrandPillConfig(showBrandPill: Boolean = true, customText: String = "")`，常數 `MAX_LENGTH = 16`、`DEFAULT_TEXT = "KARDO"`。
  - 提供 `sanitize(raw: String): String` 將換行／控制字元壓縮為單行並截斷至 16 字元，以及 `resolvedText(defaultText: String = DEFAULT_TEXT): String`（當 `customText.trim()` 為空時回退 `defaultText`）。
  - *替代方案*：僅以空字串代表隱藏膠囊。因使用者可能想清空欄位回退 `"KARDO"`，採用獨立 `showBrandPill` 布林旗標能避免誤觸隱藏，意圖更明確。
- **小工具外觀偏好介面 `WidgetAppearancePreferencesRepository`**：
  - 新增 `observeBrandPillConfig(): Flow<WidgetBrandPillConfig>`、`setShowBrandPill(show: Boolean)`、`setBrandPillText(text: String)`、`resetToDefault()`。
  - *替代方案*：直接擴充 `ThemePreferencesRepository`。拆出獨立介面可維持單一職責（SRP），且在 `:core:data` 中與 `DataStoreThemePreferencesRepository` 共用同一份 `kardo_theme_prefs.preferences_pb` DataStore 實例，無需多開檔案。
- **贊助權限模型 `SupporterEntitlement` 與 `SupporterRepository`**：
  - 新增 `SupporterEntitlement(isSupporter: Boolean, localizedPrice: String?, purchaseState: SupporterPurchaseState, isDebugOverrideEnabled: Boolean)`，其中 `SupporterPurchaseState` 涵蓋 `IDLE`、`LOADING`、`PENDING`、`PURCHASED`、`ERROR`。
  - 新增 `SupporterRepository` 介面，提供 `observeEntitlement(): Flow<SupporterEntitlement>`、`refreshEntitlement(isUserInitiated: Boolean): SupporterRefreshOutcome`、`setDebugSupporterOverride(enabled: Boolean)` 等方法。
  - 將既有 `SubscriptionPlan.FREE` 的 `maxSelectedBarcodes` 改為 `null`（或移除 `KardoListViewModel` 中對上限的檢查並固定輸出 `maxSelectedCount = null`），讓所有使用者無上限勾選條碼。

### 2. Google Play Billing 與離線快取／退費降級（`:core:data`）
- **依賴與啟動設定**：
  - 於 `gradle/libs.versions.toml` 與 `:core:data/build.gradle.kts` 加入 `com.android.billingclient:billing-ktx`。
  - 初始化 `BillingClient` 時必須設定 `PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()`，以支援台灣超商代碼等 `PurchaseState.PENDING` 交易。
- **商品與購買流程解耦 (`SupporterPurchaseLauncher`)**：
  - 商品 ID 常數定為 `kardo_supporter_unlock`（`BillingClient.ProductType.INAPP`）。
  - 定義 `SupporterPurchaseLauncher` 介面接受 `Activity`（由 `SettingsRoot` 透過 `LocalActivity.current` 或 `Context` 查找取得並回應 `SettingsEvent.LaunchSupporterPurchase`），避免 `SettingsViewModel` 持有 `Activity` 參考。
- **交易處理與 Acknowledge**：
  - 收到 `PurchasesUpdatedListener` 回呼時：
    - `PurchaseState.PURCHASED`：若尚未 `isAcknowledged`，呼叫 `acknowledgePurchase`；成功後將 `is_supporter = true` 寫入本地 DataStore（`kardo_supporter_prefs.preferences_pb`）。
    - `PurchaseState.PENDING`：更新狀態為 `SupporterPurchaseState.PENDING`，顯示「付款處理中，完成後將自動解鎖」，**不寫入** `is_supporter = true`。
- **離線快取與退費自動降級**：
  - `PlayBillingSupporterRepository` 以本地 DataStore 的 `is_supporter` 作為離線來源（加上 `BuildConfig.DEBUG` 時的 `debug_supporter_override`）。
  - 當 `refreshEntitlement()` 連網呼叫 `queryPurchasesAsync` 取得 `BillingResponseCode.OK` 且清單中**未包含**已購（`PURCHASED`）的 `kardo_supporter_unlock`，且 `debugOverride` 為關閉時：
    1. 清除本地 `is_supporter` 快取（設為 `false`）。
    2. 呼叫 `ThemePreferencesRepository.setThemePack(AppThemePack.CLASSIC)`。
    3. 呼叫 `WidgetAppearancePreferencesRepository.resetToDefault()`（恢復 `showBrandPill = true`、`customText = ""`）。
    4. 回傳 `SupporterRefreshOutcome.Downgraded`，由呼叫端（`MainActivity` 或 `SettingsViewModel`）立即觸發 `WidgetSyncNotifier.notifyWidgetDataChanged()`。
  - 若 `queryPurchasesAsync` 回傳 `SERVICE_UNAVAILABLE`、`NETWORK_ERROR` 或連線失敗，**不得**清除本地快取，確保離線不誤鎖。

### 3. 設定頁 UI、贊助引導與主畫面同步（`:core:designsystem`、`:feature:barcode:presentation`）
- **圖示擴充 (`:core:designsystem`)**：
  - 新增 `KardoIcons.Settings`（齒輪）與 `KardoIcons.Lock`（鎖頭）單色向量圖示。
- **共用條碼顯示卡 (`BarcodeDisplayCard`)**：
  - 擴充參數 `showBrandPill: Boolean = true`、`brandPillText: String? = null`；當 `showBrandPill == true` 時顯示膠囊，文字優先使用 `brandPillText?.takeIf { it.isNotBlank() }`，否則回退 `stringResource(R.string.barcode_card_brand_name)`（`"KARDO"`）。
- **主畫面 (`KardoHomeScreen`)**：
  - 頂部工具列 `actions` 並排放置深淺色切換 `KardoIconButton` 與設定 `KardoIconButton`。
  - 移除底部 `ThemeStylePickerCard`。
  - `KardoHomeViewModel` 合併觀察 `WidgetAppearancePreferencesRepository.observeBrandPillConfig()`，將 `showBrandPill` 與 `brandPillText` 傳入 `BarcodeDisplayCard`，達成與小工具 100% 所見即所得。
- **設定頁 (`SettingsScreen` / `SettingsViewModel`)**：
  - 新增 `SettingsRoute` 至 `BarcodeNavigation.kt`。
  - 版面由上而下：贊助解鎖卡片（含「恢復購買」按鈕）→ 外觀設定（深淺色三段切換 ＋ 5 套主題色票卡片）→ 小工具頂部膠囊自訂（`Switch` ＋ `KardoTextField`）→ App 版本號（從 `PackageManager` 或建置參數傳入顯示，不含外部連結）→ `if (BuildConfig.DEBUG)` 模擬已贊助開關。
  - 未贊助者點擊鎖定主題或膠囊客製控制項時，開啟贊助介紹 `ModalBottomSheet`（或 `Dialog`），顯示解鎖項目、即時本地化價格與「立即贊助解鎖」按鈕；若處於 `PENDING` 狀態則顯示處理中提示。
  - 變更主題、深淺色或膠囊設定後，即時呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()` 同步桌面小工具。

### 4. 桌面小工具同步（`:feature:widget`）
- `KardoWidget.provideGlance` 透過 Koin 取得 `WidgetAppearancePreferencesRepository`，收集 `observeBrandPillConfig()`，並傳遞 `showBrandPill` 與 `brandPillText` 至 `KardoWidgetContent` → `BarcodeSection`。
- `BarcodeSection` 僅在 `showBarcodeText == true`（即高度 `>= 140dp`）**且** `showBrandPill == true` 時渲染 `KardoBrandPill`，文字為 `brandPillConfig.resolvedText(context.getString(R.string.kardo_widget_brand_name))`。

## Risks / Trade-offs

- **[Play Console 商品尚未建立導致實機測試查價為空]** → 透過 `BuildConfig.DEBUG` 模擬已贊助開關與 Fake `SupporterRepository` 確保開發與 UI 驗證不阻塞；於未取得價格時在彈窗顯示載入／暫無法取得價格的防呆狀態。
- **[BillingClient 連線非同步生命週期與背景重試]** → 將 `BillingClient` 封裝於單例 `PlayBillingSupporterRepository` 並依需要自動重連，避免重複建立多個實例或造成記憶體洩漏。
- **[R8 / ProGuard 混淆影響 Play Billing 類別]** → 使用官方 `com.android.billingclient:billing-ktx` 內建 consumer ProGuard 規則，並在 Release 建置（`assembleRelease` / `testDebugUnitTest`）驗證無誤。
