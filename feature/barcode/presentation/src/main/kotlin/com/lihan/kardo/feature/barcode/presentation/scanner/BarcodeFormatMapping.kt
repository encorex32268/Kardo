package com.lihan.kardo.feature.barcode.presentation.scanner

import com.google.mlkit.vision.barcode.common.Barcode
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat

/**
 * 將 ML Kit / Google Code Scanner 回傳的條碼格式常數映射至 Domain [BarcodeFormat]。
 * 僅支援 `CODE_39`、`CODE_128` 與 `EAN_13`，其餘格式一律回傳 `null`。
 */
fun mapMlKitBarcodeFormat(mlKitFormat: Int): BarcodeFormat? = when (mlKitFormat) {
    Barcode.FORMAT_CODE_39 -> BarcodeFormat.CODE_39
    Barcode.FORMAT_CODE_128 -> BarcodeFormat.CODE_128
    Barcode.FORMAT_EAN_13 -> BarcodeFormat.EAN_13
    else -> null
}
