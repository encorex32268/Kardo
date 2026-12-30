package com.lihan.kardo.feature.barcode.presentation.scanner

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate

/**
 * 離線解碼單張圖片 URI 中支援的一維條碼候選清單（`CODE_39`、`CODE_128`、`EAN_13`）。
 */
interface BarcodeImageDecoder {
    suspend fun decode(uriString: String): Result<List<ScannedBarcodeCandidate>, BarcodeScanError>
}
