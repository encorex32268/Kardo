# Spec Delta: barcode

## ADDED Requirements

### Requirement: BarcodePreviewScreen 高亮掃描預覽頁
系統 MUST 提供獨立的直向全螢幕高亮掃描預覽頁 `BarcodePreviewScreen`，於進入與回到前景時自動將視窗螢幕亮度調至最大，並在暫停或離開頁面時還原原本亮度；畫面中央 MUST 顯示放大版純白底（`#FFFFFF`）與深墨線條（`#18181B`）條碼卡片（含名稱與條碼文字，不顯示載具或會員分類 Tag，且不放置編輯按鈕）。

#### Scenario: 進入預覽頁顯示放大純白條碼並調至最大亮度
- **WHEN** 使用者由條碼清單、主畫面條碼卡或桌面小工具 Deep Link 進入 `BarcodePreviewScreen` 且該條碼存在時
- **THEN** 系統將視窗亮度設為最大，並於畫面中央顯示放大版純白底條碼卡片（上方一維條碼、左下名稱、右下等寬條碼文字，無分類 Tag 與編輯按鈕），且頂部顯示返回按鈕

#### Scenario: 暫停或離開預覽頁時還原螢幕亮度
- **WHEN** `BarcodePreviewScreen` 進入背景（`ON_PAUSE`）或使用者點擊返回離開預覽頁時
- **THEN** 系統將視窗螢幕亮度還原為進入預覽頁前的原始設定

#### Scenario: 傳入無效或已刪除的條碼識別碼時顯示容錯狀態
- **WHEN** 進入 `BarcodePreviewScreen` 時指定的 `barcodeId` 在本地資料庫中不存在或已被刪除
- **THEN** 系統顯示找不到該條碼的提示訊息與返回按鈕，且不發生崩潰

## MODIFIED Requirements

### Requirement: KardoScreen 上條碼下選單與空狀態預覽
`KardoScreen` MUST 呈現「上條碼、下選單」的所見即所得預覽版面，上方條碼區將一維條碼置於上方、名稱置於左下角、條碼文字置於右下角（不顯示分類 Tag），下方提供水平滾動圓角正方形槽位與 `+` 新增槽位；當上方條碼區有選中條碼時，點擊上方條碼卡片 MUST 導覽至 `BarcodePreviewScreen`。

#### Scenario: 尚未選取任何項目時顯示空狀態與加號槽位
- **WHEN** 已選取用於小工具顯示的條碼清單為空時
- **THEN** 上方條碼區顯示空狀態提示，下方顯示 `+` 新增槽位，點擊 `+` 後導覽至 `KardoListScreen`

#### Scenario: 點擊下方槽位即時切換上方條碼顯示
- **WHEN** 使用者在 `KardoScreen` 下方點擊任一已選取的圓角正方形槽位時
- **THEN** 上方純白底條碼盒即時切換顯示該項目的一維條碼圖形（上方）、名稱（左下）與條碼文字（右下），且不顯示分類 Tag

#### Scenario: 點擊上方條碼卡片開啟高亮掃描預覽頁
- **WHEN** `KardoScreen` 上方條碼區目前有選中條碼且使用者點擊該條碼卡片時
- **THEN** 系統帶入該項目識別碼導覽至 `BarcodePreviewScreen`

### Requirement: KardoListScreen 條碼清單管理
`KardoListScreen` SHALL 顯示所有已建立的條碼項目，支援切換勾選狀態、點擊清單項目開啟高亮掃描預覽頁、點擊項目獨立編輯按鈕進入編輯，以及透過右下角 FAB `+` 新增條碼。

#### Scenario: 勾選狀態變更即時同步至預覽與小工具
- **WHEN** 使用者在 `KardoListScreen` 點擊項目的複選框時
- **THEN** 該項目的選取狀態立即更新於資料庫並通知小工具同步，且上方選取計數徽章同步更新

#### Scenario: 點擊既有項目列開啟高亮掃描預覽頁
- **WHEN** 使用者點擊 `KardoListScreen` 中的既有條碼項目列時
- **THEN** 系統帶入該項目識別碼導覽至 `BarcodePreviewScreen` 顯示高亮掃描預覽

#### Scenario: 點擊既有項目或右下角 FAB 導覽至新增編輯頁
- **WHEN** 使用者點擊清單項目右側的獨立編輯按鈕或右下角 `+` FAB 時
- **THEN** 點擊編輯按鈕時帶入該項目識別碼導覽至 `CreateEditScreen`（編輯模式），點擊 FAB 時導覽至 `CreateEditScreen`（新增模式）
