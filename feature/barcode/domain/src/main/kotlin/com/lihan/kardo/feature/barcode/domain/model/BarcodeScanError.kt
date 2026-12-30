package com.lihan.kardo.feature.barcode.domain.model

import com.lihan.kardo.core.domain.Error

/**
 * 相機掃碼與相簿截圖離線條碼辨識的型別化錯誤。
 */
enum class BarcodeScanError : Error {
    /** 未偵測到任何支援格式（`CODE_39`、`CODE_128`、`EAN_13`）的條碼。 */
    NO_SUPPORTED_BARCODE_FOUND,
    /** 圖片無法讀取或離線條碼解碼失敗。 */
    IMAGE_DECODE_FAILED,
    /** 裝置缺乏掃描服務或模型尚未就緒。 */
    SCANNER_UNAVAILABLE,
    /** 相機掃碼流程發生一般性錯誤。 */
    SCAN_FAILED
}
