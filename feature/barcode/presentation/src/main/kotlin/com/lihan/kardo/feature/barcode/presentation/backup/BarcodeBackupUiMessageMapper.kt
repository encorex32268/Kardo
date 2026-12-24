package com.lihan.kardo.feature.barcode.presentation.backup

import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import com.lihan.kardo.feature.barcode.presentation.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val BACKUP_IMPORT_MIME_TYPES: Array<String> = arrayOf(
    "application/json",
    "text/plain",
    "application/octet-stream"
)

fun buildDefaultBackupFileName(epochMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyyMMdd", Locale.US)
    return "kardo-backup-${formatter.format(Date(epochMillis))}.json"
}

object BarcodeBackupUiMessageMapper {
    fun formatExportSuccess(exportedCount: Int): UiText {
        return UiText.StringResource(R.string.backup_message_export_success, exportedCount)
    }

    fun formatImportSummary(summary: BarcodeImportSummary): UiText {
        return when {
            summary.importedCount == 0 -> UiText.StringResource(
                R.string.backup_message_import_none,
                summary.skippedDuplicateCount,
                summary.skippedInvalidCount
            )

            summary.skippedDuplicateCount == 0 && summary.skippedInvalidCount == 0 -> {
                UiText.StringResource(
                    R.string.backup_message_import_success,
                    summary.importedCount
                )
            }

            summary.skippedInvalidCount == 0 -> UiText.StringResource(
                R.string.backup_message_import_success_with_dup,
                summary.importedCount,
                summary.skippedDuplicateCount
            )

            else -> UiText.StringResource(
                R.string.backup_message_import_success_with_all,
                summary.importedCount,
                summary.skippedDuplicateCount,
                summary.skippedInvalidCount
            )
        }
    }

    fun formatError(error: BarcodeBackupError): UiText {
        val stringRes = when (error) {
            BarcodeBackupError.EMPTY_EXPORT -> R.string.backup_error_empty_export
            BarcodeBackupError.INVALID_FORMAT -> R.string.backup_error_invalid_format
            BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION -> R.string.backup_error_unsupported_version
            BarcodeBackupError.IO_ERROR -> R.string.backup_error_io
        }
        return UiText.StringResource(stringRes)
    }
}
