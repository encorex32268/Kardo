package com.lihan.kardo.feature.barcode.domain.model

/**
 * 合併匯入完成後的統計摘要。
 *
 * @property importedCount 實際新增寫入本地資料庫的筆數
 * @property skippedDuplicateCount 與本地既有資料或同檔案內重複而被略過的筆數
 * @property skippedInvalidCount 未通過標題或條碼格式驗證而被略過的筆數
 */
data class BarcodeImportSummary(
    val importedCount: Int,
    val skippedDuplicateCount: Int,
    val skippedInvalidCount: Int
)
