# Proposal

## Why

目前 Kardo 將免費使用者的桌面小工具選取上限限制為 5 張條碼，卻尚未提供實際的購買解鎖機制；同時所有主題預覽與切換都直接堆疊在主畫面底部，導致主畫面無法專注於「小工具所見即所得預覽」，也缺乏集中管理外觀與小工具客製的入口。本次變更將核心條碼與小工具選取功能全面免費開放，改由單次贊助解鎖進階外觀與小工具頂部膠囊客製，並新增專屬設定頁統一承載主題、深淺色、膠囊自訂與 Google Play Billing 贊助流程。

## What Changes

- **核心功能免費開放（移除 5 張選取上限）**：移除 `KardoListScreen` 與 `KardoListViewModel` 的 5 張條碼選取上限限制，所有使用者皆可自由勾選任意數量的條碼同步至主畫面與桌面小工具，右上角 `KardoSyncChip` 統一僅顯示已選張數。
- **Google Play Billing 單次買斷贊助解鎖**：導入單一非消耗型（Non-consumable）商品 `kardo_supporter_unlock`，支援查詢本地化價格、啟動購買、Acknowledge、Pending 待付款提示、App 啟動自動查驗、設定頁手動恢復購買、離線快取維持解鎖，以及連網確認退費或撤銷時自動降級回預設外觀。
- **新增設定頁 (`SettingsScreen`)**：
  - 於 `KardoHomeScreen` 右上角並排顯示「深淺色切換」與「設定」兩顆 `KardoIconButton`。
  - 移除 `KardoHomeScreen` 底部的 `ThemeStylePickerCard`，將 5 套主題選擇移入設定頁。
  - 設定頁由上而下包含：贊助解鎖卡片（含恢復購買按鈕）、外觀設定（深淺色三段切換 ＋ 5 套主題選擇）、小工具頂部膠囊自訂、App 版本號（不含外部連結），以及僅在 `BuildConfig.DEBUG` 顯示的「模擬已贊助」開關。
- **主題與小工具膠囊解鎖邊界**：保留現有 5 套主題（`Classic`、`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`）；僅 `Classic` 免費，其餘 4 套與小工具頂部膠囊客製需贊助解鎖；未贊助者點擊鎖定項目時彈出贊助介紹 Dialog / BottomSheet。
- **頂部品牌膠囊客製與雙端所見即所得同步**：新增「顯示頂部膠囊」獨立開關與單行文字輸入框（上限 16 字元，留白回退顯示 `"KARDO"`），並同步顯示於 `KardoWidget`（高度 `< 140dp` 時維持既有自動隱藏規則）與 `KardoHomeScreen` 條碼卡頂部。

## Capabilities

### New Capabilities
- `settings`: 設定頁導覽與結構、深淺色三段模式切換、5 套主題選擇與鎖定引導、小工具頂部膠囊開關與文字驗證、版本號顯示與 Debug 模擬開關。
- `supporter-billing`: Google Play Billing 單次買斷贊助流程（`kardo_supporter_unlock`）、本地化價格查詢、贊助引導彈窗、Pending 待付款處理、啟動查驗與恢復購買、離線快取以及退費自動降級。

### Modified Capabilities
- `barcode`: 移除 5 張條碼選取上限、`KardoHomeScreen` 右上角並排設定按鈕、移除主畫面底部 `ThemeStylePickerCard`，並於 `BarcodeDisplayCard` 同步反映頂部膠囊顯示與自訂文字。
- `widget`: `KardoWidget` 讀取並渲染頂部品牌膠囊顯示開關與自訂文字（留白回退 `"KARDO"`，高度 `< 140dp` 仍自動隱藏），並於設定變更或退費降級時即時刷新所有小工具實例。

## Impact

- **模組影響**：`:core:domain`、`:core:data`、`:core:designsystem`、`:feature:barcode:presentation`、`:feature:widget`、`:app`（`MainActivity` 啟動查驗與同步）。
- **外部依賴**：新增 Google Play Billing Library（`com.android.billingclient:billing-ktx`）至版本目錄 `gradle/libs.versions.toml` 與 `:core:data`。
- **本地持久化**：新增／擴充 DataStore Preferences 儲存小工具頂部膠囊設定與贊助解鎖本地快取狀態。
- **向後相容與資料遷移**：既有使用者升級後自動解除 5 張選取上限；若曾選用非 `Classic` 主題但未擁有贊助權限，於啟動查驗後自動退回 `Classic` 主題並同步桌面小工具。
