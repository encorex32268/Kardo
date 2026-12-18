# 決策紀錄：設定頁、贊助解鎖與小工具頂部膠囊客製（`add-settings-and-supporter-unlock`）

## 1. 變更背景 (Context)

本文件紀錄 **Kardo**（`com.lihan.kardo`）針對以下四個面向的產品與技術規劃共識，作為後續 `/opsx-propose` 產出 OpenSpec 規格與實作計畫的單一真實來源：

1. 付費／贊助模式轉型與 Google Play Billing 串接
2. 設定頁入口與主畫面（`KardoHomeScreen`）版面職責整理
3. 5 套主題風格的保留與解鎖邊界
4. 桌面小工具（`KardoWidget`）與主畫面條碼卡的頂部膠囊客製化

---

## 2. 既有程式碼事實 (Verified Codebase Facts)

- **方案與選取上限**：`core/domain/.../SubscriptionPlan.kt` 目前定義 `FREE(maxSelectedBarcodes = 5)` 與 `PRO(maxSelectedBarcodes = null)`；`core/data/.../LocalSubscriptionRepository.kt` 目前固定回傳 `SubscriptionPlan.FREE`；`KardoListViewModel` 依此限制最多勾選 5 張條碼，而 `KardoListScreen` 在 `maxSelectedCount == null` 時已支援僅顯示已選張數。
- **主題與設計系統**：`core/domain/.../AppThemePack.kt` 與 `core/designsystem/.../KardoThemeStyle.kt` 已實作 5 套主題（`Classic`、`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`）及各自的 Light/Dark 配色與字體，皆維持掃描優先不變量（純白條碼底 `#FFFFFF`、深墨條碼線 `#18181B`）。
- **主畫面現況**：`KardoHomeScreen` 目前頂部右上角僅有深淺色切換按鈕，底部包含 `ThemeStylePickerCard`，條碼顯示卡目前未顯示頂部 `KARDO` 膠囊。
- **桌面小工具現況**：`KardoWidgetContent` 頂部固定顯示 `KardoBrandPill`（`"KARDO"`），並在小工具高度 `< 140dp` 時自動隱藏膠囊與底部文字；條碼高度固定 `40dp`。

---

## 3. 已確認決策 (Settled Decisions)

### 3.1 付費／贊助模式與 Google Play Billing
- **核心免費，移除 5 張上限**：移除所有使用者的 5 張條碼選取上限，核心條碼新增、編輯、管理與小工具顯示功能完全免費；`KardoListScreen` 右上角 `KardoSyncChip` 改為僅顯示已選張數。
- **贊助解鎖範圍**：改以一次性贊助解鎖「進階主題風格（4 套）」與「小工具頂部膠囊客製」。
- **商品架構**：單一固定金額一次性買斷（Non-consumable），商品 ID 暫定為 `kardo_supporter_unlock`。
- **計費串接範圍**：本次直接串接 **Google Play Billing Library**，包含：
  - 查詢商品本地化價格
  - 啟動購買流程與處理交易 Acknowledge
  - App 啟動時自動查驗已購狀態
  - 設定頁提供手動「恢復購買（Restore Purchase）」按鈕
- **待付款（Pending）處理**：遇到 Pending 狀態（例如超商代碼繳費）時，顯示「付款處理中，完成後將自動解鎖」，且在交易正式完成前**不提前解鎖**。
- **離線快取與退費降級**：購買後於本地 DataStore 快取解鎖狀態以確保離線時可正常使用；連網向 Google Play 查驗確認未擁有（例如退費或交易撤銷）時，自動退回 `Classic` 主題與預設 `"KARDO"` 膠囊（顯示開啟），並同步更新桌面小工具。

### 3.2 設定頁入口與主畫面簡化
- **主畫面右上角配置**：`KardoHomeScreen` 右上角**並排顯示**「深淺色切換」與「設定」兩顆按鈕，保留一鍵切換深淺色的便利性並提供設定頁入口。
- **主畫面主題切換卡移出**：移除 `KardoHomeScreen` 底部的 `ThemeStylePickerCard`，將主題選擇移入設定頁，使主畫面維持純粹的「小工具所見即所得預覽」。

### 3.3 主題風格與贊助引導
- **保留 5 套主題**：保留既有的 5 套主題（`Classic`、`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`），本次不增刪或調整配色與字體。
- **免費與解鎖邊界**：僅 `Classic` 免費開放，其餘 4 套（`RetroReceipt`、`PocketConsole`、`MatchaPaper`、`CyberPop`）需贊助後解鎖。未贊助使用者在設定頁可預覽色票縮圖。
- **贊助引導互動**：未贊助者在設定頁點擊鎖定主題或膠囊客製項目時，彈出贊助介紹 Dialog / BottomSheet（列出解鎖項目、即時查詢的商品價格與購買按鈕）。

### 3.4 小工具頂部膠囊客製化
- **客製化項目**：僅實作「自訂頂部 `KARDO` 膠囊文字（可改字或隱藏）」。
- **輸入與顯示規則**：
  - 提供獨立的「顯示頂部膠囊」開關 ＋ 單行文字輸入框。
  - 文字上限為 **16 字元**（單行）；若欄位留白或僅輸入空白字元，回退顯示預設文字 `"KARDO"`。
  - `KardoWidget` 在小工具高度 `< 140dp` 時，仍維持既有的自動隱藏膠囊規則以保護掃描區空間。
- **所見即所得同步顯示**：頂部膠囊同步顯示於桌面小工具（`KardoWidget`）與 App 主畫面（`KardoHomeScreen`）條碼卡頂部；在設定頁變更開關或文字後，即時同步兩端顯示。

### 3.5 設定頁完整結構
設定頁由上而下包含以下區塊：
1. **贊助解鎖卡片**：未解鎖時顯示商品價格與購買入口；已解鎖時顯示感謝支持狀態；另附「恢復購買（Restore Purchase）」按鈕。
2. **外觀設定**：深淺色模式三段切換（跟隨系統 / 淺色 / 深色）＋ 5 套主題選擇。
3. **小工具頂部膠囊自訂**：「顯示頂部膠囊」開關 ＋ 自訂文字輸入框。
4. **基本資訊**：僅顯示 App 版本號（不含意見回饋信箱或外部網頁連結）。
5. **Debug 專屬區塊（僅 `BuildConfig.DEBUG` 可見）**：「模擬已贊助」切換開關，供開發與截圖測試使用（Release Build 隱藏）。

---

## 4. 涵蓋面檢查 (Coverage Check)

| 檢查面向 | 決策與處理方式 |
| :--- | :--- |
| **主流程與觸發者** | 使用者可自由於 `KardoListScreen` 勾選任意數量條碼；從 `KardoHomeScreen` 右上角進入設定頁管理外觀、膠囊與贊助狀態。 |
| **輸入驗證與限制** | 膠囊自訂文字限制單行、最多 16 字元；空白或全空白字串回退顯示 `"KARDO"`；開關關閉時隱藏膠囊但保留先前輸入文字（或維持可編輯狀態）。 |
| **錯誤、待付款與離線狀態** | Pending 交易顯示處理中提示且不提前解鎖；離線或 Play 服務暫不可用時顯示友善錯誤提示；已購使用者離線時依本地快取維持解鎖。 |
| **帳號與權限** | 不自建帳號系統，購買權限完全綁定使用者的 Google Play 帳號。 |
| **資料生命週期與既有資料遷移** | 既有使用者升級後自動解除 5 張選取限制；若升級前曾選取非 `Classic` 主題但未擁有贊助權限，於檢查後自動退回 `Classic` 主題。 |
| **副作用與系統連動** | 主題、深淺色、膠囊開關／文字與退費降級變更後，皆需即時觸發 `KardoWidget`（透過 `GlanceWidgetSyncNotifier`）與 `KardoHomeScreen` 同步更新。 |
| **向後相容性** | 保留 `Classic` 預設外觀與掃描優先不變量（純白條碼底 `#FFFFFF` 與深墨條碼線 `#18181B`）；`< 140dp` 小工具高度自動隱藏膠囊行為維持不變。 |

---

## 5. 明確排除項目 (Out of Scope)

以下項目明確排除於本次變更之外：
- 多級距贊助方案或可重複購買的消耗型打賞（Consumable）
- 自建後端驗證伺服器或帳號登入系統
- 小工具條碼高度段數調整、小工具背景透明度、手動開關條碼下方名稱與號碼文字
- 新增主題或修改現有 5 套主題的配色與字體
- 設定頁內的意見回饋信箱（`mailto:`）或外部網頁連結
