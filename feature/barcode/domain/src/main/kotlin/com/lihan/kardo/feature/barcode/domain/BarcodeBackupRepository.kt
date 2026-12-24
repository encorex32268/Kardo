package com.lihan.kardo.feature.barcode.domain

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeExportPayload
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary

interface BarcodeBackupRepository {
    suspend fun exportBarcodes(): Result<BarcodeExportPayload, BarcodeBackupError>
    suspend fun importBarcodes(rawJson: String): Result<BarcodeImportSummary, BarcodeBackupError>
}
