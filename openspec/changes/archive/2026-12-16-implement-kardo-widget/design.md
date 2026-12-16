# Design

## Context

本設計承接 `proposal.md` 的動機與 `specs/widget/spec.md` 的行為規格，針對 `:feature:widget`、`:app` 與設計系統資源進行技術實作規劃。目前專案現況如下：

- **現有模組與依賴**：`:feature:widget` 已引入 `androidx.glance:glance-appwidget`、`androidx.glance:glance-material3`，並依賴 `:core:designsystem`（提供 `KardoPalette`、`KardoCardTone`、`KardoCardIcon` 與 `ic_card_*` 向量圖示）及 `:feature:barcode:domain`（提供 `BarcodeRepository`、`BarcodeMatrixEncoder`、`WidgetSyncNotifier`、`BarcodeItem`）。
- **既有同步管線**：`OfflineFirstBarcodeRepository` 於每次 `upsertBarcode`、`deleteBarcode`、`setSelectedForWidget` 成功後皆會呼叫 `WidgetSyncNotifier.notifyWidgetDataChanged()`，目前僅由 `NoOpWidgetSyncNotifier` 佔位。
- **系統與 Skills 約束**：專案 `compileSdk = 37`、`targetSdk = 37`、`minSdk = 24`。需同時遵循 `glance-canonical-layouts` 的 `SizeMode.Exact` 響應式規範與 `glance-appwidget-updates-and-memory` 的 Android 17 `RemoteViews` Bitmap 記憶體上限、狀態更新與無參數 `ActionCallback` 規範。

## Goals / Non-Goals

**Goals:**
- 以 Jetpack Glance 實作符合 Tactile Neo-Pop 風格的「上條碼、下選單」`KardoWidget`，並支援淺色／深色模式與掃描優先純白底條碼盒。
- 透過 `SizeMode.Exact` 依桌面網格實際尺寸動態調整文字顯示門檻、Compact/Standard 槽位與單頁可見槽位數。
- 在 Android 17 (API 37) 下確保條碼 `Bitmap` 記憶體用量受控（`RGB_565`、目標尺寸縮放、`WindowMetrics` 推估 `6 * W * H` 上限），並在 `provideGlance` 層級快取去重。
- 完成 App 與小工具即時同步（`GlanceWidgetSyncNotifier`），以及點擊槽位切換、分頁瀏覽與空狀態開啟 App。

**Non-Goals:**
- 不引入 WorkManager 定期背景同步（所有資料皆為本機 Room 離線資料，由 `WidgetSyncNotifier` 主動觸發更新即可）。
- 不使用 `FileProvider` `content://` URI 傳遞條碼圖檔（依 `glance-appwidget-updates-and-memory` 規範，改採記憶體 `ImageProvider(bitmap)` 避免 Work Profile 權限問題）。
- 不變更 `:feature:barcode:domain` 介面、`BarcodeRepository` 實作或 App 內既有導覽畫面。

## Decisions

### 1. `SizeMode.Exact` 與響應式版面斷點（參考 `glance-canonical-layouts`）
- **決策**：`KardoWidget` 設定 `override val sizeMode: SizeMode = SizeMode.Exact`，於 `provideContent` 中讀取 `LocalSize.current`，並透過純函式 `WidgetLayoutConfig.fromSize(size: DpSize)` 決定佈局參數：
  - **條碼文字顯示門檻**：當 `size.height >= 140.dp` 時顯示左下項目名稱與右下條碼字串；`< 140.dp` 時隱藏文字以最大化條碼掃描高度，並切換下方槽位為 Compact 樣式（`38.dp` 槽位、`11.dp` 圓角）；`>= 140.dp` 採用 Standard 樣式（`48.dp` 槽位、`14.dp` 圓角）。
  - **單頁可見槽位數計算**：扣除左右內距與分頁箭頭按鈕保留寬度後，依槽位寬度與間距動態計算 `maxVisibleSlots`（至少保留 2 個槽位）。
- **替代方案**：使用 `SizeMode.Responsive(buckets)` 僅支援固定離散斷點，在各家 Android Launcher（4×2、4×3、5×2 等）上容易出現留白或截斷；依 `glance-canonical-layouts` 規範選用 `SizeMode.Exact`。

### 2. 底部選單的分頁瀏覽與狀態解算（`WidgetStateResolver`）
- **決策**：由於 Android `RemoteViews` 原生不支援水平捲動容器（Glance 無 `LazyRow`），下方槽位列採用 Glance `Row` 呈現當前分頁切片；當 `items.size > maxVisibleSlots` 時，於槽位列兩側或右側顯示上一頁／下一頁按鈕（觸發 `ChangePageAction`）。抽取純 Kotlin 物件 `WidgetStateResolver` 負責：
  - 驗證 `selectedId` 是否仍存在於已排序（載具優先）的清單中，若無效或為空則自動回退至 `items.firstOrNull()?.id`。
  - 計算 `totalPages`、鉗制 `currentPage` 於有效範圍 `0 until totalPages`，並切出該頁應顯示的 `visibleItems`。
- **替代方案**：使用直向 `LazyColumn` 雖可捲動，但會違反 `KardoSpec` 不可違背的「上條碼、下水平選單」人體工學配置，故採分頁 `Row` 方案。

### 3. Android 17 Bitmap 記憶體上限防禦與 `provideGlance` 快取（參考 `glance-appwidget-updates-and-memory`）
- **決策**：
  - 實作 `WidgetBitmapUtils.calculateWidgetMemoryCapBytes(context)`：API 30+ 讀取 `WindowManager.currentWindowMetrics.bounds` 計算 `6L * width * height`；API 24–29 或 `WindowManager` 不可用時回退 `resources.displayMetrics`。
  - 實作 `BarcodeBitmapRenderer`：接收 `BarcodeMatrixEncoder` 產出的 `BooleanArray` 模組，先計算符合目標容器寬高（`maxWidthDp x maxHeightDp`，預設 `320.dp x 80.dp`）的整數倍模組寬度或縮放寬高，再確認總位元組數（`width * height * 2L`）不超過 `calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)`，最終以 `Bitmap.Config.RGB_565` 繪製純白底（`#FFFFFF`）與深墨黑（`#18181B`）條碼。
  - **多尺寸快取去重**：由於 `SizeMode.Exact` 會針對直向與橫向多次執行 `provideContent`，且活躍 Glance Session（~45 秒）內呼叫 `update()` 不會重啟 `provideGlance`，在 `provideGlance` 中透過記憶體快照快取 `cachedKey = Triple(revision, activeId, code)` 與對應 `cachedBitmap: Bitmap?`，僅當 key 變更時才重新讀取或繪製 `Bitmap`，並以 `androidx.glance.ImageProvider(bitmap)` 傳入 `provideContent`（不將 `Bitmap` 繪製邏輯放入 `provideContent` 內部）。
- **替代方案**：若在 `provideContent` 內依每個 `DpSize` 重新產生 `Bitmap`，會在單次更新中配置多份 `Bitmap` 而大幅增加超過 `6 * W * H` IPC 上限的風險，故嚴格禁止。

### 4. Glance DataStore 狀態、Koin 依賴與即時同步
- **決策**：
  - `KardoWidget` 使用 `PreferencesGlanceStateDefinition`，儲存三個 Key：`KEY_SELECTED_BARCODE_ID`（`stringPreferencesKey`）、`KEY_PAGE_INDEX`（`intPreferencesKey`）與 `KEY_WIDGET_REVISION`（`intPreferencesKey`）。
  - `GlanceWidgetSyncNotifier` 取代 `NoOpWidgetSyncNotifier` 並於 `widgetModule` 綁定為 `WidgetSyncNotifier` 單例；當 `notifyWidgetDataChanged()` 被呼叫時，透過 `GlanceAppWidgetManager(context).getGlanceIds(KardoWidget::class.java)` 走訪所有實例，使用 `updateAppWidgetState` 遞增 `KEY_WIDGET_REVISION` 並立即呼叫 `KardoWidget().update(context, glanceId)`。
  - `KardoWidget` 於 `provideGlance` 透過 `GlobalContext.get()`（搭配 `KoinComponent`）取得 `BarcodeRepository` 與 `BarcodeMatrixEncoder`，以 `barcodeRepository.observeSelectedBarcodes().first()` 取得最新排序清單快照（避免長期掛載 Flow）。若在極端情況下 Koin 尚未初始化，則捕獲例外並安全回退空清單或觸發錯誤保護。

### 5. Tactile Neo-Pop 視覺實作與導覽啟動
- **決策**：
  - Glance 不支援 Compose `Modifier.drawBehind` 繪製動態硬陰影位移，改於 `:feature:widget/res/drawable/` 建立對應 XML `layer-list` / `shape` drawable（`2dp` 深墨實線邊框、硬偏移陰影、圓角 `22dp` 外框與 `16dp` 純白條碼盒），並以 `ColorProvider(day, night)` 區分淺深模式外框底色；條碼盒背景則固定純白 `#FFFFFF`。
  - 糖果色槽位使用 `KardoCardTone` 對應色，搭配 `ColorFilter.tint(ColorProvider(KardoPalette.Zinc900))` 著色 `:core:designsystem` 的 `ic_card_*` 向量圖示，確保深墨高對比。
  - 空狀態或 `+` 槽位點擊時，透過 `context.packageManager.getLaunchIntentForPackage(context.packageName)` 取得啟動 `Intent`，搭配 `actionStartActivity(launchIntent)` 開啟 App，維持 `:feature:widget` 不依賴 `:app`。

### 6. 零參數 `ActionCallback`、`onCompositionError` 與 R8 Keep Rules
- **決策**：
  - `SelectBarcodeAction`（傳入 `ActionParameters.Key<String>("barcode_id")`）與 `ChangePageAction`（傳入 `ActionParameters.Key<Int>("page_delta")`）皆實作公開無參數建構子；執行時透過 `updateAppWidgetState` 更新對應 Key（切換條碼時亦更新選取 ID），並立即呼叫 `KardoWidget().update(context, glanceId)`。
  - 覆寫 `KardoWidget.onCompositionError`，建立僅含純文字的 `RemoteViews`（`android.R.layout.simple_list_item_1`，0 Bitmap）透過 `AppWidgetManager.updateAppWidget` 更新。
  - 於 `app/src/main/keepRules/rules.keep` 加入 `-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }` 確保 Release R8 不會移除建構子。
  - 於 `app/src/main/AndroidManifest.xml` 註冊 `KardoWidgetReceiver`（`android:exported="true"`，包含 `APPWIDGET_UPDATE` intent-filter 與指向 `@xml/kardo_widget_info` 的 meta-data）。

## Risks / Trade-offs

- **[Risk] Android `RemoteViews` 不支援水平 `LazyRow` 連續捲動** → **Mitigation**：於下方槽位列採分頁 `Row` 搭配上一頁／下一頁 `ChangePageAction` 按鈕，並依 `LocalSize.current.width` 自動計算單頁可容納數量，確保不截斷且不限項目總數。
- **[Risk] `SizeMode.Exact` 在多方向組合時多次呼叫 `provideContent`** → **Mitigation**：將 `BarcodeRepository` 查詢與 `BarcodeBitmapRenderer` 繪製完全置於 `provideGlance` 層級，並以 `(revision, activeId, code)` 快取單一 `Bitmap`，透過記憶體 `ImageProvider(bitmap)` 共用。
- **[Risk] API 30+ 非 UI Context 讀取 `WindowManager.currentWindowMetrics` 產生非致命 `StrictMode` 警告** → **Mitigation**：依 `glance-appwidget-updates-and-memory` 規範，此為推估系統 `6 * W * H` 上限的預期行為，僅作容錯上限計算之用，不影響執行正確性。
- **[Risk] Glance `ImageProvider` 使用矢量圖與 `Bitmap` 混用** → **Mitigation**：向量圖示（`ic_card_*`）僅以固定小尺寸繪製且不涉及高解析度點陣圖；主要大面積圖形僅為單一 `RGB_565` 條碼 `Bitmap` 且受嚴格位元組上限控制。
