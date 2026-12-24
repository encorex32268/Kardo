package com.lihan.kardo.feature.barcode.domain.model

import com.lihan.kardo.core.domain.Error

/**
 * 條碼備份匯出／匯入流程的型別化錯誤。
 */
enum class BarcodeBackupError : Error {
    /** 本地資料庫沒有任何條碼可供匯出。 */
    EMPTY_EXPORT,

    /** JSON 結構損毀、為空白或缺少必要欄位（如 `schemaVersion`、`barcodes`）。 */
    INVALID_FORMAT,

    /** 備份檔的 `schemaVersion` 非目前支援的版本。 */
    UNSUPPORTED_SCHEMA_VERSION,

    /** 檔案或資料庫讀寫失敗（含超過大小上限）。 */
    IO_ERROR
}
