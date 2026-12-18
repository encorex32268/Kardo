# widget Specification

## Purpose

定義 Kardo 桌面小工具（`KardoWidget`）的使用者介面與系統行為規格，涵蓋「上條碼、下選單」掃描優先版面、`SizeMode.Exact` 響應式尺寸適配與分頁瀏覽、空狀態啟動 App、與 App 資料即時同步、Android 17 (API 37) Bitmap 記憶體上限防禦與多尺寸快取去重，以及零 Bitmap 錯誤回退與系統註冊規範。

## Requirements

### Requirement: 上條碼下選單與掃描優先呈現
`KardoWidget` MUST 呈現「上條碼、下選單」長方形卡匣版面；上方條碼盒在淺色與深色模式下皆強制維持純白底（`#FFFFFF`）與深墨條碼線條（`#18181B`），且絕不顯示載具或會員分類標籤；下方為圓角正方形 Icon 槽位列，支援渲染全部 24 種 `BarcodeIconKey` 對應之單色向量圖示，選中槽位套用該項目對應之 10 色 `KardoCardTone` 底色並使用深墨前景色（`#18181B`）。

#### Scenario: 渲染選中條碼與下方糖果色槽位
- **WHEN** `KardoWidget` 至少有一筆已選取的條碼項目（含擴充後之任一 `BarcodeIconKey`）時
- **THEN** 上方純白底條碼盒顯示當前選中項目的一維條碼圖形（不顯示分類 Tag），下方槽位列顯示對應的單色向量圖示，且選中槽位套用該項目自選之 `KardoCardTone` 底色與深墨色圖示（禁止使用白色文字或白色圖示）

#### Scenario: 深色模式下維持掃描優先純白底
- **WHEN** 裝置啟用系統深色模式並渲染 `KardoWidget` 時
- **THEN** 小工具外框與未選中槽位切換為深色卡匣語意色票，但上方條碼盒仍維持 `#FFFFFF` 純白底與 `#18181B` 深墨條碼及文字

### Requirement: SizeMode.Exact 響應式尺寸適配與文字顯示門檻
`KardoWidget` MUST 採用 `SizeMode.Exact` 讀取 `LocalSize.current` 實際尺寸；當高度充裕（`>= 140dp`）時於條碼下方顯示左下角名稱與右下角條碼文字，緊湊高度（`< 140dp`）時隱藏文字以保留掃描區高度；當寬度較窄時自動切換 Compact 槽位樣式並動態計算單頁可見槽位數。

#### Scenario: 高度充裕時顯示名稱與條碼文字
- **WHEN** `LocalSize.current.height >= 140.dp` 時
- **THEN** 上方條碼盒於條碼圖形下方左側顯示項目名稱、右側顯示條碼字串

#### Scenario: 高度緊湊時隱藏條碼文字保留掃描區
- **WHEN** `LocalSize.current.height < 140.dp` 時
- **THEN** 上方條碼盒僅顯示一維條碼圖形並隱藏名稱與條碼字串，下方槽位切換為 Compact 樣式

### Requirement: 即時切換條碼與多項目分頁瀏覽
點擊下方任一槽位 MUST 透過零參數 `ActionCallback` 更新該小工具實例的選取項目識別碼並立即刷新上方條碼顯示；當已選取項目數量超過單列可容納寬度時，小工具 SHALL 提供上一頁與下一頁切換控制以瀏覽全部項目。

#### Scenario: 點擊槽位即時切換上方條碼
- **WHEN** 使用者在 `KardoWidget` 下方點擊任一非當前選中的條碼槽位時
- **THEN** 系統將該項目 ID 寫入該小工具實例的偏好狀態並立即刷新，使上方條碼盒切換顯示該項目條碼且對應槽位呈現選中態

#### Scenario: 超過單列容量時透過分頁按鈕瀏覽項目
- **WHEN** 已選取的條碼數量超過當前小工具寬度可容納的單頁槽位數，且使用者點擊「下一頁」或「上一頁」按鈕時
- **THEN** 系統更新該小工具實例的分頁索引並刷新下方槽位列，顯示對應分頁的條碼項目切片

### Requirement: 空狀態與快速開啟 App
當使用者尚未選取任何條碼項目時，`KardoWidget` 上方條碼區 MUST 顯示空狀態引導文案且下方顯示 `+` 新增槽位，點擊空狀態區塊或 `+` 槽位 MUST 啟動 Kardo App 主畫面；當目前選中的項目被刪除或取消勾選時，系統 MUST 自動回退至排序後的第一筆項目（發票載具優先）。

#### Scenario: 無已選取項目時顯示空狀態並可啟動 App
- **WHEN** 已選取用於小工具顯示的條碼清單為空，且使用者點擊空狀態提示或 `+` 槽位時
- **THEN** 小工具顯示「點擊開啟 Kardo 加入條碼」引導文案，並在點擊時啟動 Kardo App

#### Scenario: 原選中項目失效時自動回退至第一筆項目
- **WHEN** 原本選中的條碼項目在 App 內被刪除或取消勾選，且清單仍存有其他已選取項目時
- **THEN** 小工具自動選取依載具優先排序後的第一筆項目並重新繪製條碼

### Requirement: App 與小工具即時雙向資料同步
`GlanceWidgetSyncNotifier` MUST 取代 `NoOpWidgetSyncNotifier`，於 App 內條碼資料或勾選狀態異動時遞增所有已放置 `KardoWidget` 實例的 DataStore `revision` 並立即呼叫 `update(context, glanceId)`，確保即使在活躍 Glance Session 期間也能重新讀取資料庫並重繪小工具。

#### Scenario: 資料異動後活躍與非活躍小工具皆立即更新
- **WHEN** 使用者在 App 內新增、修改、刪除或切換條碼的小工具選取狀態並寫入資料庫成功時
- **THEN** `GlanceWidgetSyncNotifier` 更新所有 `KardoWidget` 實例的 DataStore `revision` 並呼叫 `update`，使桌面小工具立即反映最新資料與排序

### Requirement: Android 17 (API 37) Bitmap 記憶體上限防禦與多尺寸去重
條碼圖片 MUST 以 `RGB_565` 繪製並先縮放至目標 Widget 尺寸，再依 `WindowMetrics`（API 30+）或 `DisplayMetrics`（API 24–29）推估之 `6 * W * H / distinctImageCount` 位元組上限進行防禦；共用條碼 `Bitmap` MUST 在 `provideContent` 之外依 `(revision, selectedId)` 快取並透過記憶體 `ImageProvider(bitmap)` 傳遞，禁止使用未縮放圖檔或 `FileProvider` URI。

#### Scenario: 多尺寸組合共用單一快取條碼 Bitmap
- **WHEN** `SizeMode.Exact` 在單次更新中為多個螢幕方向尺寸呼叫 `provideContent` 時
- **THEN** 系統僅在 `provideGlance` 階段依 `(revision, selectedId)` 解碼或繪製一次條碼 `Bitmap` 並以記憶體 `ImageProvider(bitmap)` 傳遞給各尺寸版面

#### Scenario: 條碼 Bitmap 尺寸受限於目標尺寸與記憶體上限
- **WHEN** 繪製一維條碼 `Bitmap` 時
- **THEN** 輸出 `Bitmap` 採用 `Bitmap.Config.RGB_565` 且其總位元組數不超過推估的單圖記憶體上限（`calculateWidgetMemoryCapBytes(context) / distinctImageCount`）

### Requirement: 零 Bitmap 錯誤回退與系統註冊及 R8 相容性
`KardoWidget` MUST 覆寫 `onCompositionError` 提供純文字（0 Bitmap）`RemoteViews` 錯誤回退畫面；`KardoWidgetReceiver` MUST 註冊於 `AndroidManifest.xml` 並指向以 `@dimen` 與 `@integer` 定義尺寸的 `kardo_widget_info.xml`；ProGuard / R8 規則 MUST 保留所有 `ActionCallback` 實作類別的公開無參數建構子。

#### Scenario: 組合失敗時顯示零 Bitmap 純文字回退
- **WHEN** `KardoWidget` 在 Glance 組合過程中拋出例外並觸發 `onCompositionError` 時
- **THEN** 系統使用僅包含文字且不含任何 Bitmap 的 `RemoteViews` 更新該小工具，避免閃退或觸發記憶體上限例外

#### Scenario: Release 建置保留 ActionCallback 無參數建構子
- **WHEN** 專案以啟用 R8 最佳化的 Release 模式建置並於小工具點擊觸發 `ActionCallback` 時
- **THEN** `SelectBarcodeAction` 與 `ChangePageAction` 的公開無參數建構子未被混淆或移除，可正常實例化執行

### Requirement: 頂部品牌膠囊自訂顯示與即時同步
`KardoWidget` MUST 讀取使用者儲存的頂部膠囊顯示開關與自訂文字設定（上限 16 字元，留白時顯示預設 `"KARDO"`）；當膠囊顯示開關關閉或小工具高度 `< 140dp` 時 MUST 隱藏頂部膠囊，且於設定變更或退費降級時透過 `GlanceWidgetSyncNotifier` 即時刷新所有已放置的小工具實例。

#### Scenario: 高度充裕且開啟顯示時呈現自訂膠囊文字
- **WHEN** `LocalSize.current.height >= 140.dp`、頂部膠囊開關為開啟，且使用者自訂文字為 `"MY CARD"` 時
- **THEN** `KardoWidget` 條碼區頂部膠囊顯示 `"MY CARD"`（若自訂文字為空或純空白則顯示 `"KARDO"`）

#### Scenario: 關閉膠囊顯示開關或高度緊湊時隱藏膠囊
- **WHEN** 頂部膠囊顯示開關為關閉，或 `LocalSize.current.height < 140.dp` 時
- **THEN** `KardoWidget` 不顯示頂部品牌膠囊以保留掃描區空間

#### Scenario: 膠囊設定變更或退費降級後即時同步小工具
- **WHEN** 使用者在設定頁變更頂部膠囊開關、自訂文字，或系統執行退費自動降級時
- **THEN** `GlanceWidgetSyncNotifier` 立即通知所有 `KardoWidget` 實例重繪並反映最新膠囊狀態
