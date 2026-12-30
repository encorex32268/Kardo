package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.scanner.BarcodeImageDecoder

class FakeBarcodeImageDecoder(
    var result: Result<List<ScannedBarcodeCandidate>, BarcodeScanError> =
        Result.Error(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND)
) : BarcodeImageDecoder {
    val decodedUris = mutableListOf<String>()

    override suspend fun decode(
        uriString: String
    ): Result<List<ScannedBarcodeCandidate>, BarcodeScanError> {
        decodedUris += uriString
        return result
    }
}
