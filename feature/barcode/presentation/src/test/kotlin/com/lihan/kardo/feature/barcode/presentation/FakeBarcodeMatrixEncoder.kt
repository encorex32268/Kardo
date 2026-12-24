package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.BarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeValidationError

class FakeBarcodeMatrixEncoder(
    var error: BarcodeValidationError? = null,
    private val delegate: BarcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
) : BarcodeMatrixEncoder {
    override fun encode(
        code: String,
        format: BarcodeFormat
    ): Result<BooleanArray, BarcodeValidationError> {
        return error?.let { Result.Error(it) } ?: delegate.encode(code, format)
    }
}
