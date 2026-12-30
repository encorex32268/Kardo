package com.lihan.kardo.feature.barcode.domain.model

/**
 * 相機掃碼或相簿圖片辨識所取得的單筆支援條碼候選結果。
 *
 * @property rawValue 辨識到的原始條碼內容字串。
 * @property format 辨識器回傳並映射至領域模型的原始條碼格式（用於鎖定 `explicitFormat`）。
 */
data class ScannedBarcodeCandidate(
    val rawValue: String,
    val format: BarcodeFormat
)
