# Decisions: add-ean13-camera-image-import

> 狀態：已與使用者確認並定案（Careful Planning 完成）  
> 日期：2026-12-30  
> 參考文件：
> - [Kardo-CameraScan_ImageInput-EAN-13.md](../../../Kardo-CameraScan_ImageInput-EAN-13.md)
> - [openspec/specs/barcode/spec.md](../../specs/barcode/spec.md)
> - [openspec/specs/barcode-backup/spec.md](../../specs/barcode-backup/spec.md)

---

## 1. 範圍與技術選型

- **支援條碼格式**：在既有 `CODE_39`（發票載具）與 `CODE_128`（一般／會員條碼）之外新增 `EAN_13`，維持**零手動格式選擇器**。
- **核心技術與零權限原則**：
  - **EAN-13 編碼**：沿用既有 `com.google.zxing:core:3.5.3`（`EAN13Writer`），零新增依賴。
  - **相機掃碼**：採用 **Google Code Scanner**（`com.google.android.gms:play-services-code-scanner`），免 `CAMERA` 權限。
  - **相簿選圖**：採用系統 **Photo Picker**（`ActivityResultContracts.PickVisualMedia(ImageOnly)`），免儲存空間／媒體權限。
  - **截圖條碼辨識**：採用 **ML Kit Barcode Scanning**（`com.google.android.gms:play-services-mlkit-barcode-scanning`），Play Services 動態下載離線模型（unbundled）。
  - **Coroutine 橋接**：`org.jetbrains.kotlinx:kotlinx-coroutines-play-services`。
  - **Manifest 預下載**：在 `app/src/main/AndroidManifest.xml` 加入 `com.google.mlkit.vision.DEPENDENCIES` = `barcode_ui,barcode`。
- **雙層格式判定策略（`explicitFormat` vs. 自動偵測）**：
  - 來自**相機掃碼**或**截圖辨識**的結果會寫入 `code` 並鎖定 `explicitFormat`（解決 13 碼純數字但實為 `CODE_128` 湊巧通過 EAN-13 檢查碼而誤判的問題）。
  - 只要使用者**手動修改**條碼內容，立刻清除 `explicitFormat = null`，改回自動偵測。
  - 自動偵測優先順序：
    1. `trim()` 以 `/` 開頭 → `CODE_39`（發票載具）
    2. `trim()` 為 13 碼**嚴格 ASCII 數字**（`ch in '0'..'9'`，禁用 `Char.isDigit()`）且通過 EAN-13 Mod-10 檢查碼 → `EAN_13`
    3. 其餘 → `CODE_128`

---

## 2. 資料層、Migration 與備份相容性

- **Room Schema v1 → v2**：
  - `BarcodeEntity` 新增可空欄位 `formatKey: String? = null`。
  - `KardoDatabase` 版本由 `1` 升為 `2`，維持 `exportSchema = true`（並將 `2.json` 納入版控）。
  - 新增並註冊 `MIGRATION_1_2`：`ALTER TABLE barcodes ADD COLUMN formatKey TEXT DEFAULT NULL`。
  - **禁止使用 `fallbackToDestructiveMigration()`**，保留既有使用者資料。
  - `BarcodeMappers` 讀取時，若 `formatKey` 為 `null` 或未知字串，安全回退為 `null`（自動偵測），不閃退。
- **備份匯出與匯入（`BarcodeBackupItemDto` / `BarcodeBackupJsonCodec`）**：
  - **納入備份並維持 `schemaVersion = 1`**：新增可選欄位 `formatKey: String? = null`，保留與舊版備份檔的完全相容（無破壞性變更）。
  - **匯入容錯規則**：
    - 未知的 `formatKey` 安全回退為 `null`（改走自動偵測）。
    - 若已知的 `formatKey` 與條碼內容驗證不符（例如標記為 `EAN_13` 但內容僅 10 碼），先丟棄 `formatKey` 改以自動偵測再驗證一次，盡可能保留該筆資料；若自動偵測仍不合法，才略過並計入 `skippedInvalidCount`。
- **Process Death**：
  - `CreateEditViewModel` 透過 `SavedStateHandle` 保存 `draft_explicit_format`，確保程序重建後維持已掃描鎖定的格式。

---

## 3. `CreateEditScreen` 入口與互動流程

- **按鈕位置**：將「掃描條碼」與「從相簿匯入」兩顆 icon 放在條碼內容輸入框（`KardoTextField`）內的**最右側（`trailingIcon`）**；輸入框左側維持單行可水平滾動的文字輸入區。
- **顯示時機**：新增模式與編輯模式皆顯示這兩顆 icon，方便重掃換卡或修正手動輸入的條碼格式。
- **欄位更新與覆蓋確認**：
  - 掃碼或辨識匯入**僅更新條碼內容（`code`）與鎖定格式（`explicitFormat`）**，不更動名稱、圖示與色票。
  - 若條碼欄位已有非空白內容，於掃描／辨識**取得有效條碼之後**（若新舊 `code` 與 `format` 完全相同則略過確認），跳出「確認覆蓋」對話框再套用；若使用者取消掃描／選圖或未辨識到支援條碼，不跳出對話框打擾。
- **截圖辨識 Loading 狀態**：
  - 停用輸入框內兩顆 icon（掃碼與相簿），並於條碼輸入框下方顯示一行「正在辨識圖片條碼…」狀態文字。
- **多條碼候選與錯誤處理**：
  - **0 筆支援條碼／解碼失敗／掃描器不可用**：透過 `ShowMessage` 事件顯示 Snackbar 提示。
  - **1 筆候選**：直接套用（若條碼欄位非空且內容或格式不同，則觸發覆蓋確認對話框）。
  - **2 筆以上候選**：開啟 `ModalBottomSheet` 列出候選條碼（`Space Mono` 數值 ＋ 對應偵測徽章）供點選。
  - **使用者主動取消**：靜默忽略，不顯示錯誤訊息。
- **自動偵測徽章文案（`KardoAutoDetectBadge`）**：
  - 延續現行風格：
    - `CODE_39` → `載具 · Code 39`
    - `CODE_128` → `條碼 · Code 128`
    - `EAN_13` → `條碼 · EAN-13`

---

## 4. `KardoListScreen` 快速入口流程

- **入口配置**：右下角由下而上垂直堆疊 3 顆按鈕，每顆單擊直接觸發：
  1. 最下方：`+`（手動新增）
  2. 中間：「從相簿匯入」
  3. 最上方：「相機掃碼」
- **辨識與跳轉**：
  - 支援相機掃碼與從相簿匯入截圖；若截圖偵測到 2 筆以上候選條碼，在 `KardoListScreen` 彈出 `ModalBottomSheet` 選擇。
  - 取得目標條碼後，直接帶入 `CreateEditScreen`（新增模式），預填條碼內容與鎖定 `explicitFormat`。
- **重複條碼處理**：
  - 掃到清單中已存在的條碼時**不主動阻擋**，直接帶入 `CreateEditScreen`（新增模式），與現行手動新增行為一致。
- **Loading 狀態**：
  - 在 `KardoListScreen` 進行相簿圖片離線辨識期間，於**觸發的按鈕上顯示小型轉圈 Loading**，並暫時停用掃碼與匯入按鈕，完成後自動跳轉或彈出多條碼選擇 Sheet。

---

## 5. Widget 相容性與 Out of Scope

- **Widget 相容性**：`KardoWidget` 透過 `item.format`（`explicitFormat ?: detectFormat(code)`）自動支援 `EAN_13`（95 modules）編碼與 `RGB_565` 記憶體上限繪製；不修改既有「上條碼、下選單」版面與分頁邏輯，亦不在 `BarcodePreviewScreen` 或 `KardoWidget` 顯示分類 Tag。
- **明確 Out of Scope**：
  - QR Code、PDF417、Aztec 等 2D 條碼。
  - EAN-8、UPC-A 等其他 1D 規格。
  - 自建 CameraX 掃描預覽與取景框 UI。
  - 任何手動條碼格式選擇器。
  - `KardoHomeScreen` 新增掃描／匯入快捷入口。

---

## 6. 覆蓋度檢查（Coverage Verification）

| 面向 | 狀態 | 說明 |
| :--- | :--- | :--- |
| Main flow and who can trigger it | 已定案 | `CreateEditScreen`（新增／編輯皆有，位於輸入框內右側）與 `KardoListScreen`（右下角垂直 3 按鈕） |
| Input validation and limits | 已定案 | 嚴格 ASCII 數字與 Mod-10 檢查碼（`EAN_13`）、保留 `CODE_39`／`CODE_128` 規則、零手動切換 |
| Error, empty and edge states | 已定案 | 0 筆／失敗 Snackbar、多筆 `ModalBottomSheet`、取消靜默、覆蓋確認、非 ASCII 數字防呆、13 碼 `CODE_128` 鎖定格式 |
| Loading, offline and slow-network behavior | 已定案 | 裝置端離線辨識；`CreateEditScreen` 停用 icon＋框下文字、`KardoListScreen` 按鈕內轉圈並停用；Play Services 不可用提示 |
| Authentication and permissions | 已定案 | 零帳號、零 `CAMERA` 權限（Google Code Scanner）、零儲存權限（Photo Picker） |
| Data lifecycle & migration | 已定案 | Room v1→v2 `MIGRATION_1_2` 可空 `formatKey`、禁用 destructive migration、備份 `schemaVersion = 1` 相容容錯、`SavedStateHandle` 保存草稿格式 |
| Backend / web / mobile differences | 不適用 | 純本地 Android App，無後端與 Web |
| Side effects (notifications, analytics, other systems) | 已定案 | 沿用既有儲存後觸發 `WidgetSyncNotifier` 同步桌面小工具；不新增推播或分析事件 |
| Backward compatibility & breaking changes | 已定案 | 舊資料庫資料 `formatKey = NULL` 自動回退偵測；舊版與新版備份維持 `schemaVersion = 1` 雙向相容 |
| Out of scope | 已定案 | 2D 條碼、EAN-8/UPC-A、自建 CameraX UI、手動格式切換器、`KardoHomeScreen` 入口 |
