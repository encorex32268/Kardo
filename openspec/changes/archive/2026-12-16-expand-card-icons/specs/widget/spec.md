# Spec Delta

## MODIFIED Requirements

### Requirement: 上條碼下選單與掃描優先呈現
`KardoWidget` MUST 呈現「上條碼、下選單」長方形卡匣版面；上方條碼盒在淺色與深色模式下皆強制維持純白底（`#FFFFFF`）與深墨條碼線條（`#18181B`），且絕不顯示載具或會員分類標籤；下方為圓角正方形 Icon 槽位列，支援渲染全部 24 種 `BarcodeIconKey` 對應之單色向量圖示，選中槽位套用該項目對應之 10 色 `KardoCardTone` 底色並使用深墨前景色（`#18181B`）。

#### Scenario: 渲染選中條碼與下方糖果色槽位
- **WHEN** `KardoWidget` 至少有一筆已選取的條碼項目（含擴充後之任一 `BarcodeIconKey`）時
- **THEN** 上方純白底條碼盒顯示當前選中項目的一維條碼圖形（不顯示分類 Tag），下方槽位列顯示對應的單色向量圖示，且選中槽位套用該項目自選之 `KardoCardTone` 底色與深墨色圖示（禁止使用白色文字或白色圖示）

#### Scenario: 深色模式下維持掃描優先純白底
- **WHEN** 裝置啟用系統深色模式並渲染 `KardoWidget` 時
- **THEN** 小工具外框與未選中槽位切換為深色卡匣語意色票，但上方條碼盒仍維持 `#FFFFFF` 純白底與 `#18181B` 深墨條碼及文字
