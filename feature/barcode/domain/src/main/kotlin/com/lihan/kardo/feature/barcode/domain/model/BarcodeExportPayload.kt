package com.lihan.kardo.feature.barcode.domain.model

/**
 * 匯出條碼後產生的 JSON 字串與實際匯出筆數，供寫檔與 Snackbar 提示使用。
 */
data class BarcodeExportPayload(
    val json: String,
    val exportedCount: Int
)
