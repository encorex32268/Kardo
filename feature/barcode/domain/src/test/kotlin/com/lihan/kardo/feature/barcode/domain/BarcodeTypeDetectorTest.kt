package com.lihan.kardo.feature.barcode.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import kotlin.test.Test

class BarcodeTypeDetectorTest {

    @Test
    fun `leading slash after trimming detects carrier and CODE_39`() {
        assertThat(BarcodeTypeDetector.isCarrier("/7K9P2M8")).isTrue()
        assertThat(BarcodeTypeDetector.isCarrier("  /ab12 ")).isTrue()
        assertThat(BarcodeTypeDetector.detectFormat(" /7K9P2M8")).isEqualTo(BarcodeFormat.CODE_39)
    }

    @Test
    fun `non-slash code detects member barcode and CODE_128`() {
        assertThat(BarcodeTypeDetector.isCarrier("OP98210473")).isFalse()
        assertThat(BarcodeTypeDetector.isCarrier("7-11/123")).isFalse()
        assertThat(BarcodeTypeDetector.detectFormat("OP98210473")).isEqualTo(BarcodeFormat.CODE_128)
    }

    @Test
    fun `normalizeCode uppercases carrier only and preserves case for member code`() {
        assertThat(BarcodeTypeDetector.normalizeCode(" /ab12c34 ")).isEqualTo("/AB12C34")
        assertThat(BarcodeTypeDetector.normalizeCode(" Op9821aB ")).isEqualTo("Op9821aB")
    }

    @Test
    fun `valid 13-digit ASCII code passing Mod-10 check digit detects EAN_13`() {
        assertThat(BarcodeTypeDetector.isValidEan13("4710088431233")).isTrue()
        assertThat(BarcodeTypeDetector.isValidEan13("4006381333931")).isTrue()
        assertThat(BarcodeTypeDetector.isValidEan13("0000000000000")).isTrue()
        assertThat(BarcodeTypeDetector.isValidEan13("  4710088431233  ")).isTrue()
        assertThat(BarcodeTypeDetector.detectFormat("4710088431233")).isEqualTo(BarcodeFormat.EAN_13)
        assertThat(BarcodeTypeDetector.detectFormat(" 4710088431233 ")).isEqualTo(BarcodeFormat.EAN_13)
    }

    @Test
    fun `invalid length, bad check digit, letters, leading slash, and full-width digits are not EAN_13`() {
        assertThat(BarcodeTypeDetector.isValidEan13("471008843123")).isFalse()
        assertThat(BarcodeTypeDetector.isValidEan13("47100884312330")).isFalse()
        assertThat(BarcodeTypeDetector.isValidEan13("4710088431234")).isFalse()
        assertThat(BarcodeTypeDetector.isValidEan13("471008843123A")).isFalse()
        assertThat(BarcodeTypeDetector.isValidEan13("/710088431233")).isFalse()
        assertThat(BarcodeTypeDetector.isValidEan13("４７１００８８４３１２３３")).isFalse()

        assertThat(BarcodeTypeDetector.detectFormat("471008843123")).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(BarcodeTypeDetector.detectFormat("47100884312330")).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(BarcodeTypeDetector.detectFormat("4710088431234")).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(BarcodeTypeDetector.detectFormat("471008843123A")).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(BarcodeTypeDetector.detectFormat("/710088431233")).isEqualTo(BarcodeFormat.CODE_39)
        assertThat(BarcodeTypeDetector.detectFormat("４７１００８８４３１２３３")).isEqualTo(BarcodeFormat.CODE_128)
    }
}
