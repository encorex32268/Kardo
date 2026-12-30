package com.lihan.kardo.feature.barcode.domain.model

import com.lihan.kardo.core.domain.Error
import com.lihan.kardo.feature.barcode.domain.BarcodeTypeDetector

enum class BarcodeFormat {
    CODE_39,
    CODE_128,
    EAN_13
}

enum class BarcodeIconKey {
    INVOICE,
    SEVEN_ELEVEN,
    FAMILY_MART,
    PX_MART,
    COFFEE,
    FUEL,
    SHOPPING_BAG,
    SUPERMARKET,
    STORE,
    TAG,
    UTENSILS,
    CUP_SODA,
    CAKE,
    CAR,
    TRAIN,
    BIKE,
    PILL,
    HEART,
    DUMBBELL,
    PAW_PRINT,
    FILM,
    BOOK_OPEN,
    GAMEPAD,
    GIFT
}

enum class BarcodeToneKey {
    YELLOW,
    PEACH,
    CORAL,
    PINK,
    LILAC,
    SKY,
    AQUA,
    MINT,
    LIME,
    CLOUD
}

enum class BarcodeValidationError : Error {
    EMPTY_TITLE,
    EMPTY_CODE,
    INVALID_CODE39_CHAR,
    INVALID_CODE128_CHAR,
    INVALID_EAN13,
    ENCODING_FAILED
}

data class BarcodeItem(
    val id: String,
    val title: String,
    val code: String,
    val icon: BarcodeIconKey,
    val tone: BarcodeToneKey,
    val isSelectedForWidget: Boolean,
    val createdAtEpochMillis: Long,
    /**
     * 掃碼、截圖辨識或還原備份時明確記錄的原始條碼格式。
     * 為 null 時表示依 [code] 內容自動偵測（使用者手動修改條碼內容時應重設為 null）。
     */
    val explicitFormat: BarcodeFormat? = null
) {
    val isCarrier: Boolean
        get() = BarcodeTypeDetector.isCarrier(code)

    val format: BarcodeFormat
        get() = explicitFormat ?: BarcodeTypeDetector.detectFormat(code)
}
