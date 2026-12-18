# Spec Delta

## ADDED Requirements

### Requirement: 頂部品牌膠囊自訂顯示與即時同步
`KardoWidget` MUST 讀取使用者儲存的頂部膠囊顯示開關與自訂文字設定（上限 16 字元，留白時顯示預設 `"KARDO"`）；當膠囊顯示開關關閉或小工具高度 `< 140dp` 時 MUST 隱藏頂部膠囊，且於設定變更或退費降級時透過 `GlanceWidgetSyncNotifier` 即時刷新所有已放置的小工具實例。

#### Scenario: 高度充裕且開啟顯示時呈現自訂膠囊文字
- **WHEN** `LocalSize.current.height >= 140.dp`、頂部膠囊開關為開啟，且使用者自訂文字為 `"MY CARD"` 時
- **THEN** `KardoWidget` 條碼區頂部膠囊顯示 `"MY CARD"`（若自訂文字為空或純空白則顯示 `"KARDO"`）

#### Scenario: 關閉膠囊顯示開關或高度緊湊時隱藏膠囊
- **WHEN** 頂部膠囊顯示開關為關閉，或 `LocalSize.current.height < 140.dp` 時
- **THEN** `KardoWidget` 不顯示頂部品牌膠囊以保留掃描區空間

#### Scenario: 膠囊設定變更或退費降級後即時同步小工具
- **WHEN** 使用者在設定頁變更頂部膠囊開關、自訂文字，或系統執行退費自動降級時
- **THEN** `GlanceWidgetSyncNotifier` 立即通知所有 `KardoWidget` 實例重繪並反映最新膠囊狀態
