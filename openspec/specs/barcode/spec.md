# barcode Specification

## Purpose

定義 Kardo App 的發票載具與會員條碼核心功能規格，涵蓋條碼自動判斷與驗證、一維條碼矩陣編碼、離線優先本地儲存與載具優先排序、小工具資料同步通知，以及 `KardoScreen`、`KardoListScreen` 與 `CreateEditScreen` 的使用者操作流程。

## Requirements

### Requirement: 條碼類型自動判斷與無手動切換器
系統 MUST 依條碼內容修剪前後空白後是否以 `/` 開頭自動判斷為「發票載具（Code 39）」或「一般會員條碼（Code 128）」，且不得提供手動分類選擇器。

#### Scenario: 以斜線開頭判定為發票載具 Code 39
- **WHEN** 使用者輸入修剪空白後以 `/` 開頭的條碼內容（例如 `/7K9P2M8` 或 ` /ab12 `）時
- **THEN** 系統自動判定該條碼為發票載具（`isCarrier = true`）且編碼格式為 `CODE_39`

#### Scenario: 非斜線開頭判定為一般會員條碼 Code 128
- **WHEN** 使用者輸入非 `/` 開頭的條碼內容（例如 `OP98210473`）時
- **THEN** 系統自動判定該條碼為一般會員條碼（`isCarrier = false`）且編碼格式為 `CODE_128`

### Requirement: 條碼內容驗證與一維矩陣編碼
系統 SHALL 依自動判定的格式驗證條碼字元合法性，並於通過驗證時產生可供繪製的一維黑白模組陣列。

#### Scenario: 發票載具採寬鬆 Code 39 字元驗證並轉大寫編碼
- **WHEN** 條碼以 `/` 開頭且僅包含 Code 39 合法字元（`0-9`、`A-Z`、`-`、`.`、空白、`$`、`/`、`+`、`%`，小寫自動轉大寫，不強制 8 碼）時
- **THEN** 系統通過驗證並產生有效的 `CODE_39` 一維條碼模組陣列

#### Scenario: 會員條碼驗證可列印 ASCII 字元並以 Code 128 編碼
- **WHEN** 會員條碼僅包含可列印 ASCII 字元（`0x20..0x7E`）時
- **THEN** 系統通過驗證並產生有效的 `CODE_128` 一維條碼模組陣列

#### Scenario: 空白或包含不支援字元時拒絕儲存
- **WHEN** 條碼名稱或內容為空、或條碼內容包含中文、Emoji 或該格式不支援的字元時
- **THEN** 系統回傳明確驗證錯誤並阻止儲存

### Requirement: 不限數量選取與載具優先排序
系統 SHALL 允許所有使用者在清單中選取任意數量的條碼顯示於主畫面與小工具（完全移除既有 5 張選取上限），並以「發票載具優先、其餘依建立順序」排列。

#### Scenario: 發票載具自動排於列表最前方
- **WHEN** 已選取清單同時包含一般會員條碼（較早建立）與發票載具（較晚建立）時
- **THEN** 系統將發票載具排在最前方，其餘項目依建立時間由早到晚排列

#### Scenario: 不限制勾選項目數量
- **WHEN** 使用者在 `KardoListScreen` 勾選超過 5 個以上的條碼項目時
- **THEN** 系統允許全部選取而不阻擋操作，右上角 `KardoSyncChip` 僅顯示已選張數（例如「已選 6 張」），並於 `KardoScreen` 下方水平滾動列完整顯示所有已勾選項目

### Requirement: 本地持久化與小工具資料異動同步
系統 MUST 將條碼資料持久化於本地資料庫，並在每次新增、更新、刪除或切換選取狀態成功後即時通知桌面小工具同步更新。

#### Scenario: 資料異動後觸發小工具同步通知
- **WHEN** 條碼項目被新增、修改、刪除或切換小工具選取狀態並寫入本地資料庫成功時
- **THEN** 系統立即呼叫 `WidgetSyncNotifier` 通知桌面小工具更新顯示內容

### Requirement: KardoScreen 上條碼下選單與空狀態預覽
`KardoScreen` MUST 呈現「上條碼、下選單」的所見即所得預覽版面，移除底部的主題切換卡（`ThemeStylePickerCard`）；上方條碼區依使用者之膠囊顯示設定呈現或隱藏頂部膠囊（預設 `"KARDO"`），並將一維條碼置於上方、名稱置於左下角、條碼文字置於右下角（不顯示分類 Tag）；下方僅種類槽位可水平滾動，`+` 新增槽位固定於最右側；小工具即時預覽提示卡匣支援關閉按鈕，關閉後永久隱藏。

#### Scenario: 尚未選取任何項目時顯示空狀態與加號槽位
- **WHEN** 已選取用於小工具顯示的條碼清單為空時
- **THEN** 上方條碼區顯示空狀態提示，下方顯示 `+` 新增槽位，點擊 `+` 後導覽至 `KardoListScreen`

#### Scenario: 點擊下方槽位即時切換上方條碼顯示
- **WHEN** 使用者在 `KardoScreen` 下方點擊任一已選取的圓角正方形槽位時
- **THEN** 上方純白底條碼盒即時切換顯示該項目的一維條碼圖形、名稱（左下）與條碼文字（右下），並依設定同步顯示或隱藏頂部品牌／自訂膠囊（與桌面小工具所見即所得），且不顯示分類 Tag

#### Scenario: 主畫面不再顯示主題切換卡
- **WHEN** 使用者瀏覽 `KardoHomeScreen` 時
- **THEN** 畫面僅呈現所見即所得小工具預覽卡與可關閉提示卡，不再於底部顯示 `ThemeStylePickerCard`

### Requirement: KardoListScreen 條碼清單管理
`KardoListScreen` SHALL 顯示所有已建立的條碼項目，支援切換勾選狀態、點擊項目進入編輯，以及透過右下角 FAB `+` 新增條碼。當清單為空（尚未有任何條碼且已完成載入）時，空狀態畫面 SHALL 提供免費的「從備份檔匯入」快捷按鈕（不受贊助狀態限制），透過 Android Storage Access Framework `OpenDocument`（接受 `application/json`、`text/plain`、`application/octet-stream`）選取備份檔並執行合併匯入；匯入期間顯示忙碌狀態並防止重複點擊，完成或失敗時透過 Snackbar 回報結果，取消選取時安靜結束不顯示錯誤。當清單非空（已存在至少一筆條碼）時，MUST 隱藏該空狀態匯入捷徑。

#### Scenario: 勾選狀態變更即時同步至預覽與小工具
- **WHEN** 使用者在 `KardoListScreen` 點擊項目的複選框時
- **THEN** 該項目的選取狀態立即更新於資料庫並通知小工具同步，且上方選取計數徽章同步更新

#### Scenario: 點擊既有項目或右下角 FAB 導覽至新增編輯頁
- **WHEN** 使用者點擊清單項目或右下角 `+` FAB 時
- **THEN** 點擊項目時帶入該項目識別碼導覽至 `CreateEditScreen`（編輯模式），點擊 FAB 時導覽至 `CreateEditScreen`（新增模式）

#### Scenario: 清單為空時顯示從備份檔匯入捷徑並可還原條碼
- **WHEN** 使用者開啟 `KardoListScreen` 且目前本地資料庫尚無任何條碼（非載入中），並點擊空狀態的「從備份檔匯入」按鈕選取有效備份檔時
- **THEN** 系統執行合併匯入、期間顯示忙碌狀態並防止重複點擊、透過 Snackbar 顯示新增／重複略過／無效略過統計摘要；匯入成功後清單即時顯示還原的條碼並同步通知 `KardoWidget`

#### Scenario: 清單非空時不顯示空狀態匯入捷徑
- **WHEN** `KardoListScreen` 已包含至少一筆條碼項目（例如剛新增或剛完成匯入）時
- **THEN** 畫面不再顯示「從備份檔匯入」空狀態快捷按鈕，匯出與匯入入口維持在 `SettingsScreen`

#### Scenario: 於空狀態匯入過程取消檔案選擇器不顯示錯誤
- **WHEN** 使用者在 `KardoListScreen` 空狀態點擊「從備份檔匯入」後取消系統檔案選擇器（未回傳 URI）時
- **THEN** 系統結束忙碌狀態，不顯示任何錯誤 Snackbar 且畫面維持原本空狀態

### Requirement: CreateEditScreen 新增編輯與即時預覽
`CreateEditScreen` MUST 由上而下依序呈現「Icon 與 10 色自選區 → 內容輸入區 → 即時預覽區」，儲存圖示按鈕置於頂部工具列右上角，編輯模式下刪除圖示按鈕並列於儲存按鈕左側並支援刪除確認。

#### Scenario: 編輯內容時即時更新自動偵測徽章與條碼預覽
- **WHEN** 使用者在 `CreateEditScreen` 更改名稱、條碼內容、圖示或 10 色卡片色票時
- **THEN** 內容輸入區旁即時更新「載具 · Code 39」或「條碼 · Code 128」徽章，且下方預覽區即時重繪對應樣貌的條碼卡片（不顯示分類 Tag）

#### Scenario: 編輯模式下刪除項目需經確認並返回清單
- **WHEN** 使用者在編輯模式點擊刪除按鈕並於確認對話框確認刪除時
- **THEN** 系統從資料庫移除該項目、通知小工具同步並返回 `KardoListScreen`

### Requirement: App 亮暗色主題切換與持久化
App MUST 支援亮色與暗色主題即時切換並持久化使用者偏好，首次啟動預設跟隨系統深淺色（`ThemeMode.SYSTEM`）；`KardoHomeScreen` 頂部工具列右上角並排顯示「深淺色切換」與「設定」兩顆 `KardoIconButton`，且於任何主題下皆維持條碼掃描優先的純白底與深墨線條不變量。

#### Scenario: 首次啟動預設跟隨系統主題
- **WHEN** 使用者尚未手動切換過主題並開啟 App 時
- **THEN** App 依裝置系統深淺色設定套用對應的 `KardoTheme(darkTheme = ...)` 主題

#### Scenario: 主畫面右上角依目前主題顯示對應切換圖示
- **WHEN** `KardoHomeScreen` 處於淺色主題或深色主題顯示時
- **THEN** 頂部工具列右上角並排顯示深淺色切換 `KardoIconButton`（淺色主題下顯示月亮圖示並提供切換至深色之無障礙說明，深色主題下顯示太陽圖示並提供切換至淺色之無障礙說明）與設定 `KardoIconButton`（點擊導覽至 `SettingsScreen`）

#### Scenario: 點擊右上角按鈕即時切換亮暗色並更新系統列對比
- **WHEN** 使用者在 `KardoHomeScreen` 點擊右上角主題切換按鈕時
- **THEN** 系統立即切換至相反的視覺主題（淺色切為深色，或深色切為淺色）、同步更新狀態列與導覽列圖示明暗對比，並將選擇寫入本地偏好持久化儲存，且條碼顯示區仍維持純白底（`#FFFFFF`）與深墨線條（`#18181B`）

#### Scenario: 重啟 App 後保留使用者切換的主題
- **WHEN** 使用者手動切換主題後關閉並重新啟動 App 時
- **THEN** App 讀取已儲存的 `ThemeMode` 偏好設定並套用先前選擇的亮色或暗色主題

### Requirement: CreateEditScreen 圖示快速選擇列、BottomSheet 選擇器與排序規則
`CreateEditScreen` 的「圖示與顏色」區塊 SHALL 呈現 5 個快速圖示槽位與尾端 1 個 `+` 虛線方框（點擊開啟 BottomSheet 選擇器顯示全部 24 種圖示）；無論於快速選擇列或 BottomSheet 內，圖示皆 MUST 依「載具第一 ＞ 使用者選的 ＞ 其他」順序排列。

#### Scenario: 快速圖示列顯示前 5 個圖示與尾端加號方框
- **WHEN** 使用者開啟 `CreateEditScreen`（新增或編輯模式）時
- **THEN** 「圖示與顏色」區塊的圖示列依序顯示排序後的前 5 個 `KardoCardIcon` 槽位，並於最右側顯示 1 個 `+` 虛線方框

#### Scenario: 圖示依「載具第一 ＞ 使用者選的 ＞ 其他」排序
- **WHEN** 目前選中圖示為非載具圖示（例如 `Coffee` 或 `Gym`）時
- **THEN** 排序後第 1 個固定為 `Invoice`（載具），第 2 個為使用者當前選中的圖示，第 3 個起為其餘圖示依預設順序排列；當目前選中圖示為 `Invoice` 時，維持預設順序且 `Invoice` 仍位於第 1 個

#### Scenario: 點擊尾端加號方框開啟 BottomSheet 並顯示全部圖示
- **WHEN** 使用者點擊圖示列尾端的 `+` 虛線方框時
- **THEN** 畫面彈出 `ModalBottomSheet` 以 4 欄網格展示全部 24 種排序後的圖示（僅顯示圖示槽位，不顯示文字標籤），並標示當前選中圖示的選中態與對應卡片色票

#### Scenario: 於 BottomSheet 點選圖示後更新選取並即時反映於快速列
- **WHEN** 使用者在 BottomSheet 中點擊任一圖示（例如 `Dumbbell`）時
- **THEN** 系統將 `selectedIcon` 更新為該圖示、關閉 BottomSheet，並將該圖示立即顯示於快速圖示列的第 2 位（`Invoice` 之後）
