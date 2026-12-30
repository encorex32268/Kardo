package com.lihan.kardo.feature.barcode.domain

import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat

object BarcodeTypeDetector {
    private const val EAN13_LENGTH = 13

    fun isCarrier(rawCode: String): Boolean {
        return rawCode.trim().startsWith('/')
    }

    /**
     * 嚴格驗證是否為合法的 EAN-13 條碼：修剪空白後長度剛好 13、僅含 ASCII 數字 `'0'..'9'`，
     * 且通過 Mod-10 檢查碼（前 12 位偶數索引權重 1、奇數索引權重 3）。
     */
    fun isValidEan13(rawCode: String): Boolean {
        val trimmed = rawCode.trim()
        if (trimmed.length != EAN13_LENGTH) return false
        if (trimmed.any { it !in '0'..'9' }) return false

        var sum = 0
        for (i in 0 until EAN13_LENGTH - 1) {
            val digit = trimmed[i] - '0'
            sum += if (i % 2 == 0) digit else digit * 3
        }
        val expectedCheckDigit = (10 - (sum % 10)) % 10
        val actualCheckDigit = trimmed[EAN13_LENGTH - 1] - '0'
        return actualCheckDigit == expectedCheckDigit
    }

    fun detectFormat(rawCode: String): BarcodeFormat {
        return when {
            isCarrier(rawCode) -> BarcodeFormat.CODE_39
            isValidEan13(rawCode) -> BarcodeFormat.EAN_13
            else -> BarcodeFormat.CODE_128
        }
    }

    fun normalizeCode(rawCode: String): String {
        val trimmed = rawCode.trim()
        return if (isCarrier(trimmed)) trimmed.uppercase() else trimmed
    }
}
