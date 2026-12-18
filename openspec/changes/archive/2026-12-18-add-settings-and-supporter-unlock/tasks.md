# Tasks

## 1. 領域模型與移除 5 張選取上限 (`:core:domain`)

- [x] 1.1 於 `:core:domain` 新增 `WidgetBrandPillConfig`（含 `showBrandPill: Boolean`、`customText: String`、`MAX_LENGTH = 16`、`DEFAULT_TEXT = "KARDO"`、`sanitize(raw)` 與 `resolvedText(defaultText)`），並新增 `WidgetBrandPillConfigTest` 驗證單行正規化、16 字元截斷與留白回退行為（執行 `./gradlew :core:domain:test` 通過）
- [x] 1.2 於 `:core:domain` 新增 `WidgetAppearancePreferencesRepository`、`SupporterEntitlement`、`SupporterPurchaseState`、`SupporterRefreshOutcome` 與 `SupporterRepository` 介面，並將 `SubscriptionPlan.FREE` 的 `maxSelectedBarcodes` 更新為 `null`（更新 `SubscriptionPlanTest` 並執行 `./gradlew :core:domain:test` 通過）

## 2. Google Play Billing 與 DataStore 資料層 (`:core:data`)

- [x] 2.1 於 `gradle/libs.versions.toml` 與 `:core:data/build.gradle.kts` 加入 `com.android.billingclient:billing-ktx` 依賴，並確認 `:core:data` Gradle 同步與編譯成功（執行 `./gradlew :core:data:compileDebugKotlin`）
- [x] 2.2 於 `:core:data` 實作 `DataStoreWidgetAppearancePreferencesRepository`（共用 `kardo_theme_prefs.preferences_pb` DataStore，支援 `observeBrandPillConfig`、`setShowBrandPill`、`setBrandPillText` 與 `resetToDefault`），並撰寫單元測試驗證讀寫與重設行為（執行 `./gradlew :core:data:testDebugUnitTest` 通過）
- [x] 2.3 於 `:core:data` 實作 `PlayBillingSupporterRepository` 與 `SupporterPurchaseLauncher`（支援商品 `kardo_supporter_unlock` 查價、購買、`PendingPurchasesParams.enableOneTimeProducts()`、`acknowledgePurchase`、Pending 狀態不提前解鎖、DataStore 本地快取與 `BuildConfig.DEBUG` 模擬開關），並透過 Fake 測試驗證離線快取保留與連網確認退費時自動降級（退回 `AppThemePack.CLASSIC` 與重設膠囊）（執行 `./gradlew :core:data:testDebugUnitTest` 通過）
- [x] 2.4 更新 `CoreDataModule.kt` 註冊 `WidgetAppearancePreferencesRepository`、`SupporterRepository` 與 `SupporterPurchaseLauncher`，確認 Koin 依賴可正確解析

## 3. 設計系統圖示與共用條碼卡 (`:core:designsystem`、`:feature:barcode:presentation`)

- [x] 3.1 於 `:core:designsystem` 新增 `ic_settings.xml`、`ic_lock.xml` 向量資源與 `KardoIcons.Settings`、`KardoIcons.Lock` 存取屬性，並確認 `:core:designsystem:compileDebugKotlin` 通過
- [x] 3.2 更新 `BarcodeDisplayCard` 支援 `showBrandPill: Boolean = true` 與 `brandPillText: String? = null`（留白回退顯示 `"KARDO"`），並更新或新增 Compose `@Preview` 驗證顯示自訂文字與隱藏膠囊狀態

## 4. 主畫面與條碼清單頁更新 (`:feature:barcode:presentation`)

- [x] 4.1 更新 `KardoListViewModel` 移除 5 張選取上限檢查並固定輸出 `maxSelectedCount = null`，同步更新 `KardoListViewModelTest` 驗證可勾選超過 5 張條碼且 `KardoSyncChip` 僅顯示已選張數（執行 `:feature:barcode:presentation:testDebugUnitTest` 通過）
- [x] 4.2 更新 `KardoHomeViewModel` 與 `KardoHomeContract` 觀察 `WidgetAppearancePreferencesRepository`，並移除主畫面主題選擇相關狀態／事件；更新 `KardoHomeViewModelTest` 驗證膠囊設定即時同步（執行 `:feature:barcode:presentation:testDebugUnitTest` 通過）
- [x] 4.3 更新 `KardoHomeScreen` 右上角並排顯示「深淺色切換」與「設定」兩顆 `KardoIconButton`、移除底部 `ThemeStylePickerCard`，並將 `showBrandPill` 與 `brandPillText` 傳入 `BarcodeDisplayCard` 達成所見即所得

## 5. 設定頁、導覽與贊助引導 UI (`:feature:barcode:presentation`)

- [x] 5.1 於 `BarcodeNavigation.kt` 新增 `SettingsRoute` 並串接 `KardoHomeRoot` 的 `onNavigateToSettings` 導覽事件與返回堆疊
- [x] 5.2 建立 `SettingsContract` 與 `SettingsViewModel`，實作贊助狀態觀察、深淺色三段切換（`SYSTEM`/`LIGHT`/`DARK`）、5 套主題切換（鎖定時觸發贊助彈窗）、膠囊開關與 16 字元文字輸入、`Restore Purchase`、Debug 模擬開關及即時呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()`；撰寫 `SettingsViewModelTest` 覆蓋所有操作與未解鎖／Pending／退費降級邊界（執行 `:feature:barcode:presentation:testDebugUnitTest` 通過）
- [x] 5.3 建立 `SettingsScreen` 與 `SettingsRoot`（含贊助介紹 `ModalBottomSheet` / `Dialog`、贊助卡片與恢復購買、深淺色三段切換、5 套主題色票預覽卡片、膠囊自訂開關與輸入框、純版本號顯示、以及僅於 `BuildConfig.DEBUG` 可見之模擬已贊助開關），並補齊 Light/Dark `@Preview`

## 6. 桌面小工具同步與 App 啟動查驗 (`:feature:widget`、`:app`)

- [x] 6.1 更新 `KardoWidget`、`KardoWidgetContent` 與 `BarcodeSection` 觀察 `WidgetAppearancePreferencesRepository`，依 `showBrandPill` 與 `brandPillText` 渲染頂部膠囊（維持 `< 140dp` 高度自動隱藏規則），並更新 `feature/widget` 相關單元測試驗證小工具解析與渲染行為（執行 `./gradlew :feature:widget:testDebugUnitTest` 通過）
- [x] 6.2 更新 `MainActivity` 於啟動（`onCreate`）時觸發 `SupporterRepository.refreshEntitlement(isUserInitiated = false)`，若回傳 `SupporterRefreshOutcome.Downgraded` 則呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()` 同步桌面小工具

## 7. 全專案建置與規格文件同步驗證

- [x] 7.1 執行全專案單元測試與除錯／釋出建置驗證：`./gradlew testDebugUnitTest` 與 `./gradlew assembleDebug` 皆無錯誤通過
- [x] 7.2 同步更新 `KardoSpec.md` 中對應 `KardoScreen`、`KardoListScreen`、`SettingsScreen`、`KardoWidget` 與贊助解鎖機制的規格描述，確保單一真實來源一致
