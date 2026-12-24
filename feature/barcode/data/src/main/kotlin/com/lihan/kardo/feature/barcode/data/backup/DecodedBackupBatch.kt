package com.lihan.kardo.feature.barcode.data.backup

import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem

/**
 * 備份 JSON 解碼與單筆驗證後的中間結果（尚未進行資料庫去重合併）。
 */
data class DecodedBackupBatch(
    val validItems: List<BarcodeItem>,
    val skippedInvalidCount: Int
)
