# Tasks

## 1. 依賴設定、Widget Info 與 Tactile Neo-Pop 資源配置

- [x] 1.1 更新 `gradle/libs.versions.toml` 與 `feature/widget/build.gradle.kts`，補齊 `androidx-glance-preview`、`androidx-glance-appwidget-preview` 與 `androidx-datastore-preferences-core`（維持既有 AGP `9.5.3`、Kotlin `2.2.10`、Glance `1.1.1` 與 `compileSdk = 37`），並驗證 `:feature:widget:compileDebugKotlin` 可通過 Gradle 同步與編譯。
- [x] 1.2 於 `:feature:widget/src/main/res/` 建立 `values/dimens.xml`、`values/strings.xml`、`xml/kardo_widget_info.xml`（使用 `@dimen` 與 `@integer` 定義 4×2 預設尺寸與調整範圍），以及 Tactile Neo-Pop 風格背景與槽位 XML drawables（純白條碼盒、深墨邊框、圓角外框與硬陰影樣式），並驗證資源編譯無誤。
- [x] 1.3 於 `app/src/main/AndroidManifest.xml` 註冊 `KardoWidgetReceiver`（含 `APPWIDGET_UPDATE` intent-filter 與 `@xml/kardo_widget_info` meta-data），並於 `app/src/main/keepRules/rules.keep` 加入保留所有 `ActionCallback` 公開無參數建構子之 R8 規則，確認合併 Manifest 與設定檔正確。

## 2. 狀態解算、分頁與 Android 17 Bitmap 記憶體安全工具

- [x] 2.1 於 `:feature:widget` 實作 `WidgetStateResolver` 與 `WidgetLayoutConfig`（處理 `SizeMode.Exact` 高度門檻 `140.dp` 判斷、Compact/Standard 槽位尺寸切換、單頁可見槽位數計算、無效選取自動回退至第一筆項目及分頁切片邏輯），並撰寫 `WidgetStateResolverTest` 驗證空清單、失效 ID 回退、單頁與多頁邊界案例，執行 `./gradlew :feature:widget:testDebugUnitTest` 通過。
- [x] 2.2 於 `:feature:widget` 實作 `WidgetBitmapUtils`（依 `WindowMetrics` API 30+ 與 `DisplayMetrics` API 24–29 推估 `6 * W * H` 記憶體上限）與 `BarcodeBitmapRenderer`（以 `Bitmap.Config.RGB_565` 將 `BooleanArray` 繪製為符合目標寬高與單圖記憶體上限的純白底深墨條碼 `Bitmap`），並撰寫 `WidgetBitmapUtilsTest` 與 `BarcodeBitmapRendererTest` 驗證極端寬度、空白模組與記憶體上限防禦邏輯，執行 `./gradlew :feature:widget:testDebugUnitTest` 通過。

## 3. `KardoWidget`、Glance 版面元件與 `ActionCallback`

- [x] 3.1 於 `:feature:widget` 實作零參數 `SelectBarcodeAction`（`ActionParameters.Key<String>`）與 `ChangePageAction`（`ActionParameters.Key<Int>`），於執行時更新 `PreferencesGlanceStateDefinition` 並立即呼叫 `KardoWidget().update(context, glanceId)`，確認無任何建構子參數。
- [x] 3.2 於 `:feature:widget` 實作 `KardoWidget`（設定 `SizeMode.Exact`、`PreferencesGlanceStateDefinition`，於 `provideGlance` 透過 Koin 取得 `BarcodeRepository` 與 `BarcodeMatrixEncoder` 並以 `(revision, activeId, code)` 快取單一 `Bitmap`）、`KardoWidgetReceiver` 與零 Bitmap 純文字 `onCompositionError` 回退。
- [x] 3.3 於 `:feature:widget` 實作 Glance UI 元件（`KardoWidgetContent`：上條碼下選單版面、深淺色適配與強制純白底條碼盒、10 色 `KardoCardTone` 糖果色槽位、`+` 與分頁切換按鈕、空狀態點擊啟動 `MainActivity`）並補齊 `WidgetPreviewAnnotations` 多尺寸 `@Preview`（Light/Dark 與 Small/Medium/Large），驗證 `:feature:widget:compileDebugKotlin` 通過。

## 4. 即時雙向資料同步與 Koin DI 接線

- [x] 4.1 於 `:feature:widget` 實作 `GlanceWidgetSyncNotifier` 取代 `NoOpWidgetSyncNotifier`（走訪 `GlanceAppWidgetManager.getGlanceIds(KardoWidget::class.java)` 遞增 `KEY_WIDGET_REVISION` 並呼叫 `KardoWidget().update(context, glanceId)`），並更新 `widgetModule` 綁定 `GlanceWidgetSyncNotifier` 為 `WidgetSyncNotifier`。
- [x] 4.2 為 `GlanceWidgetSyncNotifier` 或相關狀態同步邏輯撰寫單元測試（驗證未放置小工具或多個實例情境下的安全執行），執行 `./gradlew :feature:widget:testDebugUnitTest` 通過。

## 5. 全專案整合驗證

- [x] 5.1 執行 `./gradlew testDebugUnitTest` 確認全專案所有單元測試通過且無失敗或略過之斷言。
- [x] 5.2 執行 `./gradlew assembleDebug` 確認 `:app` 與 `:feature:widget` 完成整包建置且無資源或 Manifest 合併錯誤。
