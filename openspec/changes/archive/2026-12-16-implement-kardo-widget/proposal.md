# Proposal

## Why

Kardo 的核心價值在於桌面小工具（`KardoWidget`），讓使用者無需開啟 App 即可在手機桌面快速切換種類並出示發票載具或會員條碼。目前 `:feature:widget` 僅有 `NoOpWidgetSyncNotifier` 佔位實作，缺乏實質的小工具 UI、互動與資料同步能力；因此需要結合 Jetpack Glance 的 `glance-canonical-layouts`（`SizeMode.Exact` 響應式版面與標準 Widget Info XML）與 `glance-appwidget-updates-and-memory`（Android 17 / API 37 `RemoteViews` Bitmap 記憶體上限防禦、狀態更新與無參數 `ActionCallback`）完成正式桌面小工具。

## What Changes

- 於 `:feature:widget` 實作 `KardoWidget`（`GlanceAppWidget`）與 `KardoWidgetReceiver`（`GlanceAppWidgetReceiver`），採 Tactile Neo-Pop「上條碼、下選單」版面配置與掃描優先純白底條碼盒。
- 採用 `SizeMode.Exact`（依 `glance-canonical-layouts` 規範）讀取 `LocalSize.current`，依小工具實際可用寬高動態調整條碼文字顯示門檻、Standard / Compact 槽位尺寸與單列可見槽位數，並以分頁切換按鈕支援超過單列寬度的項目瀏覽。
- 實作 `WidgetBitmapUtils` 與 `BarcodeBitmapRenderer`（依 `glance-appwidget-updates-and-memory` 規範），以 `RGB_565` 繪製一維條碼 `Bitmap` 並依目標 Widget 尺寸與 `WindowMetrics` 推估之 `6 * W * H` 記憶體上限進行防禦；於 `provideGlance` 層級快取共用 `Bitmap` 並透過記憶體 `ImageProvider(bitmap)` 傳遞（不使用 `FileProvider` URI），避免多尺寸重複配置與 Work Profile 權限失敗。
- 實作 `GlanceWidgetSyncNotifier` 取代 `NoOpWidgetSyncNotifier`，於資料異動時更新 `PreferencesGlanceStateDefinition` 的 `widget_revision` 並立即呼叫 `update(context, glanceId)`，確保活躍 Glance Session（~45 秒內）即時刷新。
- 實作零參數 `ActionCallback`（`SelectBarcodeAction`、`ChangePageAction`）搭配 `ActionParameters.Key`、零 Bitmap 的 `onCompositionError` 錯誤回退，以及於 `app/src/main/AndroidManifest.xml` 註冊 Receiver 與 `app/src/main/keepRules/rules.keep` 保留 R8 規則。
- 補齊 Glance 多尺寸 `@Preview` 與純邏輯單元測試（狀態解算、分頁邊界、Bitmap 尺寸與記憶體上限計算）。

## Capabilities

### New Capabilities

- `widget`: 定義 `KardoWidget` 桌面小工具的「上條碼、下選單」版面、`SizeMode.Exact` 響應式尺寸適配與分頁瀏覽、空狀態啟動 App、與 App 的即時同步機制、Android 17 (API 37) Bitmap 記憶體上限防禦與多尺寸快取去重，以及零 Bitmap 錯誤回退與系統註冊規範。

### Modified Capabilities

<!-- 無既有 capability 的 spec 層級需求變更 -->

## Impact

- **影響模組與檔案**：
  - `:feature:widget`（主要實作 `KardoWidget`、`KardoWidgetReceiver`、`GlanceWidgetSyncNotifier`、`WidgetStateResolver`、`WidgetBitmapUtils`、`BarcodeBitmapRenderer`、Glance UI 元件、`ActionCallback`、XML 資源與單元測試）
  - `:app`（`app/src/main/AndroidManifest.xml` 註冊 `KardoWidgetReceiver`、`app/src/main/keepRules/rules.keep` 新增 `ActionCallback` R8 保留規則）
  - `gradle/libs.versions.toml` 與 `feature/widget/build.gradle.kts`（補齊 `androidx-glance-preview`、`androidx-glance-appwidget-preview`、`androidx-datastore-preferences-core`，維持既有 AGP `9.5.3`、Kotlin `2.2.10`、Glance `1.1.1`、`minSdk = 24`、`compileSdk/targetSdk = 37`）
- **不受影響範圍**：不變更 `:feature:barcode:domain`、`BarcodeRepository`、`WidgetSyncNotifier` 介面或既有 `KardoHomeScreen`、`KardoListScreen`、`CreateEditScreen` 導覽流程。
