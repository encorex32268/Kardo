# supporter-billing Specification

## Purpose

定義 Kardo 的一次性贊助解鎖（`kardo_supporter_unlock`）與 Google Play Billing 整合規範，涵蓋商品查價、購買與 Acknowledge、贊助引導彈窗、Pending 待付款處理、啟動查驗與恢復購買、離線快取及退費自動降級。

## Requirements

### Requirement: 單一買斷商品與 Google Play Billing 結帳流程
系統 MUST 透過 Google Play Billing Library 串接單一非消耗型（Non-consumable）商品 `kardo_supporter_unlock`，支援查詢本地化價格、啟動購買流程與完成交易 Acknowledge。

#### Scenario: 查詢商品本地化價格並顯示於贊助介面
- **WHEN** App 連線至 Google Play Billing 服務並查詢 `kardo_supporter_unlock` 商品詳情成功時
- **THEN** 系統將商品的本地化價格字串提供給設定頁贊助卡片與贊助介紹彈窗顯示

#### Scenario: 完成購買與 Acknowledge 後立即解鎖
- **WHEN** 使用者完成 `kardo_supporter_unlock` 的 Google Play 結帳流程且交易狀態為 `PURCHASED`，系統成功執行 `acknowledgePurchase` 時
- **THEN** 系統立即將本地快取更新為已贊助，解鎖 4 套進階主題與小工具頂部膠囊客製並關閉贊助引導彈窗

### Requirement: 贊助引導彈窗與服務異常提示
當未贊助使用者點擊鎖定功能或贊助購買按鈕時，系統 SHALL 顯示贊助介紹 Dialog / BottomSheet（列出解鎖項目、即時價格與購買按鈕）；當 Play 服務離線或暫不可用時顯示友善錯誤訊息。

#### Scenario: 開啟贊助介紹彈窗檢視解鎖項目
- **WHEN** 未贊助使用者在設定頁點擊贊助卡片購買入口或任一鎖定功能時
- **THEN** 畫面彈出贊助介紹 Dialog / BottomSheet，清楚列出「4 套進階主題」與「小工具頂部膠囊客製」及目前本地化價格與確認購買按鈕

#### Scenario: Play 服務不可用時顯示友善錯誤訊息
- **WHEN** 裝置離線或 Google Play Billing 服務無法連線，導致查價或啟動結帳失敗時
- **THEN** 系統不崩潰並於介面顯示清楚的連線錯誤提示，供使用者稍後重試

### Requirement: 待付款 Pending 交易處理
當 Google Play 回傳交易狀態為 `PENDING`（例如台灣超商代碼繳費）時，系統 MUST 顯示等待付款提示且不得提前解鎖付費功能。

#### Scenario: 遇到 Pending 交易時不提前解鎖
- **WHEN** 使用者選擇超商繳費等延遲付款方式，且 Google Play 回傳 `PurchaseState.PENDING` 時
- **THEN** 系統顯示「付款處理中，完成後將自動解鎖」訊息，並維持未解鎖狀態直到後續查驗確認轉為 `PURCHASED`

### Requirement: 啟動查驗、手動恢復購買與離線快取
系統 MUST 於 App 啟動時自動向 Google Play 查驗已購狀態，並於未贊助狀態的贊助解鎖彈窗底部提供低調的手動「恢復購買」按鈕；已贊助狀態則隱藏「恢復購買」並於設定頁贊助卡片改為「來自開發者的一句話」入口。離線時依本地 DataStore 快取維持已解鎖狀態不誤鎖。

#### Scenario: 離線狀態下保留已贊助使用者之解鎖權限
- **WHEN** 已贊助使用者在無網路連線的情況下開啟 App 或進入設定頁時
- **THEN** 系統讀取本地快取的已解鎖狀態，維持進階主題與小工具膠囊客製的正常使用，不因無法連線而鎖定

#### Scenario: 點擊恢復購買主動同步 Google Play 權限
- **WHEN** 未贊助使用者在贊助解鎖彈窗底部點擊「恢復購買」按鈕且 Google Play 查驗回傳擁有 `kardo_supporter_unlock` 時
- **THEN** 系統立即關閉解鎖彈窗、更新本地快取為已贊助，解鎖全部進階功能，贊助卡片隱藏「恢復購買」並改顯示「來自開發者的一句話」，同時顯示恢復成功提示

### Requirement: 連網確認退費或撤銷時自動降級
當系統連網向 Google Play 查驗且明確取得「未擁有 `kardo_supporter_unlock`」結果（例如退費或交易撤銷），且未啟用 Debug 模擬開關時，MUST 自動降級回免費預設狀態並同步小工具。

#### Scenario: 退費後自動退回 Classic 主題與預設 KARDO 膠囊
- **WHEN** 使用者先前已解鎖並套用 `RetroReceipt` 主題或自訂膠囊文字，隨後退費並於 App 啟動或恢復購買時連網向 Google Play 查驗確認未擁有該商品時
- **THEN** 系統清除本地解鎖快取、將主題重設為 `AppThemePack.CLASSIC`、將膠囊重設為顯示預設 `"KARDO"`，並立即通知 `KardoWidget` 同步重繪
