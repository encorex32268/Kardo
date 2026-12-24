# settings Specification

## Purpose

定義 Kardo App 設定頁（`SettingsScreen`）的導覽入口、版面結構、深淺色三段模式切換、5 套主題風格選擇與鎖定引導、小工具頂部膠囊自訂，以及版本資訊與 Debug 測試開關行為。

## Requirements

### Requirement: 設定頁導覽入口與區塊結構
系統 SHALL 從 `KardoHomeScreen` 右上角設定按鈕導覽至 `SettingsScreen`，並由上而下依序呈現贊助解鎖卡片、外觀設定、小工具頂部膠囊自訂、資料備份、App 版本號，以及僅於 `BuildConfig.DEBUG` 顯示的模擬已贊助開關。

#### Scenario: 從主畫面右上角進入設定頁
- **WHEN** 使用者在 `KardoHomeScreen` 點擊右上角的設定圖示按鈕時
- **THEN** 系統導覽至 `SettingsScreen`，且頂部工具列提供返回按鈕以回到 `KardoHomeScreen`

#### Scenario: Release 建置隱藏 Debug 模擬開關
- **WHEN** 應用程式以 `BuildConfig.DEBUG == false` 的 Release 模式建置並開啟 `SettingsScreen` 時
- **THEN** 畫面僅顯示贊助解鎖卡片、外觀設定、小工具頂部膠囊自訂、資料備份與 App 版本號，不顯示模擬已贊助開關

### Requirement: 贊助卡片雙態與開發者感謝彈窗
`SettingsScreen` 的贊助卡片 SHALL 依解鎖狀態呈現不同操作：未贊助時點擊開啟贊助解鎖彈窗（內含低調的「恢復購買」文字按鈕）；已贊助時隱藏「恢復購買」，並顯示「來自開發者的一句話」入口，點擊後開啟 `★ KARDO SUPPORTER` 已解鎖感謝 `ModalBottomSheet`。

#### Scenario: 未贊助時於贊助解鎖彈窗顯示恢復購買入口
- **WHEN** 未解鎖贊助的使用者點擊設定頁贊助卡片或任一鎖定功能開啟贊助解鎖彈窗時
- **THEN** 彈窗於購買主按鈕下方顯示低調的「恢復購買」文字按鈕，點擊後主動向 Google Play 查驗並同步解鎖狀態

#### Scenario: 已贊助時隱藏恢復購買並提供開發者感謝彈窗
- **WHEN** 使用者已取得贊助資格（透過購買或恢復購買）並點擊設定頁贊助卡片或「來自開發者的一句話」按鈕時
- **THEN** 贊助卡片不顯示「恢復購買」，並開啟顯示 `★ KARDO SUPPORTER`、`已解鎖` 與簡潔感謝文案的 `ModalBottomSheet`

### Requirement: 深淺色三段模式切換
`SettingsScreen` SHALL 提供「跟隨系統（`ThemeMode.SYSTEM`）」、「淺色（`ThemeMode.LIGHT`）」、「深色（`ThemeMode.DARK`）」三段切換控制項，切換後即時更新 App 與桌面小工具。

#### Scenario: 切換深淺色模式並同步小工具
- **WHEN** 使用者在 `SettingsScreen` 選擇任一 `ThemeMode` 選項時
- **THEN** 系統持久化該偏好設定，App 主題與系統列對比立即更新，並通知 `KardoWidget` 同步重繪

### Requirement: 5 套主題風格選擇與未贊助鎖定引導
`SettingsScreen` MUST 保留並顯示 5 套主題（`Classic`、`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`）；僅 `Classic` 免費開放，其餘 4 套須具備贊助權限方能套用，未贊助者可預覽色票縮圖。

#### Scenario: 未贊助者點擊鎖定主題觸發贊助引導
- **WHEN** 未解鎖贊助的使用者瀏覽設定頁看到 5 套主題色票縮圖，並點擊 `Classic` 以外的任一鎖定主題時
- **THEN** 系統維持目前套用主題不變，並彈出贊助介紹 Dialog / BottomSheet 引導購買

#### Scenario: 已贊助者切換進階主題並同步小工具
- **WHEN** 已解鎖贊助的使用者在 `SettingsScreen` 點擊任一主題時
- **THEN** 系統持久化該 `AppThemePack` 選擇，App 全域主題立即切換並通知 `KardoWidget` 同步套用新主題

### Requirement: 小工具頂部膠囊開關與自訂文字驗證
`SettingsScreen` SHALL 提供小工具頂部膠囊客製控制項，包含獨立的「顯示頂部膠囊」開關與單行文字輸入框；輸入上限為 16 字元，留白或全空白回退顯示 `"KARDO"`，未贊助者點擊鎖定控制項時彈出贊助引導。

#### Scenario: 未贊助者操作膠囊客製彈出贊助引導
- **WHEN** 未解鎖贊助的使用者點擊小工具頂部膠囊開關或文字輸入框時
- **THEN** 系統不變更膠囊設定，並彈出贊助介紹 Dialog / BottomSheet

#### Scenario: 已贊助者自訂膠囊文字並限制 16 字元
- **WHEN** 已解鎖贊助的使用者在膠囊文字輸入框輸入超過 16 字元或包含換行符的字串時
- **THEN** 系統自動正規化為單行並截斷至最多 16 字元，即時持久化並同步更新 `KardoHomeScreen` 與 `KardoWidget`

#### Scenario: 留白或關閉顯示開關時的膠囊呈現
- **WHEN** 已解鎖贊助的使用者將膠囊文字清空（或僅輸入空白），或將「顯示頂部膠囊」開關切為關閉時
- **THEN** 留白且開關開啟時兩端膠囊顯示預設 `"KARDO"`；開關關閉時兩端皆隱藏頂部膠囊，且原輸入文字仍保留於設定欄位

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

### Requirement: 設定頁基本資訊與 Debug 模擬已贊助開關
`SettingsScreen` SHALL 於底部僅顯示 App 版本號（不含外部連結或意見回饋信箱），並於 `BuildConfig.DEBUG` 下提供「模擬已贊助」開關以利開發與測試。

#### Scenario: 底部僅顯示版本號且無外部連結
- **WHEN** 使用者捲動至 `SettingsScreen` 底部基本資訊區塊時
- **THEN** 畫面顯示目前的 App 版本名稱（例如 `v1.0.4`），且不顯示任何郵件或外部網頁連結按鈕

#### Scenario: Debug 模式下切換模擬已贊助狀態
- **WHEN** 開發者於 `BuildConfig.DEBUG == true` 建置中開啟「模擬已贊助」開關時
- **THEN** 系統立即將本地權限狀態視為已贊助，解鎖 4 套進階主題與小工具頂部膠囊客製功能
