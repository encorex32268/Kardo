# Spec Delta

## MODIFIED Requirements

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
