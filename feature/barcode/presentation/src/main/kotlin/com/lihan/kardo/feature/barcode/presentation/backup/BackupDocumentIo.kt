package com.lihan.kardo.feature.barcode.presentation.backup

import android.net.Uri
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError

/**
 * 透過 Android SAF [Uri] 讀寫備份文件純文字內容的抽象介面，
 * 用於將框架 I/O 與 ViewModel / UI 邏輯解耦。
 */
interface BackupDocumentIo {
    suspend fun writeText(uri: Uri, content: String): Result<Unit, BarcodeBackupError>
    suspend fun readText(uri: Uri): Result<String, BarcodeBackupError>
}
