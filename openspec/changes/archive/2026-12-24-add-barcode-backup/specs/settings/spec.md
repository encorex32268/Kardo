# Spec Delta

## MODIFIED Requirements

### Requirement: 設定頁導覽入口與區塊結構
系統 SHALL 從 `KardoHomeScreen` 右上角設定按鈕導覽至 `SettingsScreen`，並由上而下依序呈現贊助解鎖卡片、外觀設定、小工具頂部膠囊自訂、資料備份、App 版本號，以及僅於 `BuildConfig.DEBUG` 顯示的模擬已贊助開關。

#### Scenario: 從主畫面右上角進入設定頁
- **WHEN** 使用者在 `KardoHomeScreen` 點擊右上角的設定圖示按鈕時
- **THEN** 系統導覽至 `SettingsScreen`，且頂部工具列提供返回按鈕以回到 `KardoHomeScreen`

#### Scenario: Release 建置隱藏 Debug 模擬開關
- **WHEN** 應用程式以 `BuildConfig.DEBUG == false` 的 Release 模式建置並開啟 `SettingsScreen` 時
- **THEN** 畫面僅顯示贊助解鎖卡片、外觀設定、小工具頂部膠囊自訂、資料備份與 App 版本號，不顯示模擬已贊助開關

## ADDED Requirements

### Requirement: 免費條碼資料備份與還原入口
`SettingsScreen` SHALL 在「資料備份」區塊提供「匯出備份」與「匯入備份」操作按鈕，對所有使用者完全免費開放（不受贊助狀態限制，無鎖定圖示或付費牆）。檔案存取 MUST 使用 Android Storage Access Framework（`CreateDocument("application/json")` 搭配預設檔名 `kardo-backup-YYYYMMDD.json`，以及 `OpenDocument` 支援 `application/json`、`text/plain`、`application/octet-stream`），無需申請任何儲存權限。操作期間 MUST 顯示進行中狀態並防止重複點擊；完成後透過 Snackbar 回報結果，使用者取消系統檔案選擇器時則安靜結束不顯示錯誤。

#### Scenario: 未贊助使用者可直接使用匯出與匯入備份
- **WHEN** 未解鎖贊助的使用者進入 `SettingsScreen` 並點擊「匯出備份」或「匯入備份」時
- **THEN** 系統直接啟動對應的備份或還原流程（不彈出贊助解鎖引導），並提供完整的匯出與合併匯入功能

#### Scenario: 匯出備份啟動 SAF 建立文件並顯示結果訊息
- **WHEN** 使用者點擊「匯出備份」且本地至少有一筆條碼時
- **THEN** 系統開啟 SAF `CreateDocument("application/json")`（預設檔名為 `kardo-backup-YYYYMMDD.json`），寫入完成後透過 Snackbar 顯示匯出成功與匯出筆數

#### Scenario: 匯入備份啟動 SAF 選取文件並顯示統計摘要
- **WHEN** 使用者點擊「匯入備份」並選取有效的 JSON 備份檔時
- **THEN** 系統透過 SAF `OpenDocument`（接受 `application/json`、`text/plain`、`application/octet-stream`）讀取檔案、執行合併匯入，並透過 Snackbar 顯示新增、重複略過與無效略過筆數

#### Scenario: 使用者取消檔案選擇器不顯示錯誤
- **WHEN** 使用者在匯出或匯入過程中取消系統檔案選擇器（未回傳 URI）時
- **THEN** 系統結束進行中狀態，不顯示任何錯誤 Snackbar 且維持原本資料不變

#### Scenario: 操作進行中防止重複觸發
- **WHEN** 匯出或匯入檔案讀寫正在進行中時
- **THEN** 「匯出備份」與「匯入備份」按鈕呈現忙碌／停用狀態並忽略重複點擊
