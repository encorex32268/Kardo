package com.lihan.kardo.feature.barcode.presentation.scanner

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.google.mlkit.vision.barcode.common.Barcode
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import kotlin.test.Test

class BarcodeFormatMappingTest {

    @Test
    fun `maps supported ML Kit formats to domain BarcodeFormat`() {
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_CODE_39)).isEqualTo(BarcodeFormat.CODE_39)
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_CODE_128)).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_EAN_13)).isEqualTo(BarcodeFormat.EAN_13)
    }

    @Test
    fun `maps unsupported formats to null`() {
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_QR_CODE)).isNull()
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_EAN_8)).isNull()
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_UPC_A)).isNull()
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_PDF417)).isNull()
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_AZTEC)).isNull()
        assertThat(mapMlKitBarcodeFormat(Barcode.FORMAT_UNKNOWN)).isNull()
    }
}
