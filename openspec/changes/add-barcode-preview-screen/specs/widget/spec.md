# Spec Delta: widget

## ADDED Requirements

### Requirement: 點擊小工具條碼區 Deep Link 至高亮預覽頁
當 `KardoWidget` 顯示已選取的條碼時，點擊上方條碼區 MUST 透過 `kardo://barcode/{id}?boostBrightness=true` Deep Link 直接導覽至 `BarcodePreviewScreen` 顯示該條碼的高亮掃描預覽畫面；使用者於預覽頁點擊返回後 SHALL 回到 App 主畫面（`KardoHomeScreen`）或離開 App，不破壞返回堆疊。

#### Scenario: 點擊小工具條碼區開啟對應條碼的高亮預覽頁
- **WHEN** `KardoWidget` 目前顯示任一有效條碼項目，且使用者點擊上方純白底條碼區時
- **THEN** 系統觸發 `kardo://barcode/{id}?boostBrightness=true` Deep Link，開啟 Kardo App 並直接呈現該條碼對應的 `BarcodePreviewScreen`（最大亮度與放大純白條碼卡）
