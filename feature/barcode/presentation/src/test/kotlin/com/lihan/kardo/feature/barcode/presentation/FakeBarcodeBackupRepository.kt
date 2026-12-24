package com.lihan.kardo.feature.barcode.presentation

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.BarcodeBackupRepository
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeExportPayload
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary

class FakeBarcodeBackupRepository(
    var exportResult: Result<BarcodeExportPayload, BarcodeBackupError> = Result.Success(
        BarcodeExportPayload(json = """{"schemaVersion":1,"barcodes":[]}""", exportedCount = 2)
    ),
    var importResult: Result<BarcodeImportSummary, BarcodeBackupError> = Result.Success(
        BarcodeImportSummary(importedCount = 2, skippedDuplicateCount = 1, skippedInvalidCount = 0)
    )
) : BarcodeBackupRepository {
    var exportCallCount: Int = 0
        private set
    var importCallCount: Int = 0
        private set
    var lastImportedRawJson: String? = null
        private set

    override suspend fun exportBarcodes(): Result<BarcodeExportPayload, BarcodeBackupError> {
        exportCallCount++
        return exportResult
    }

    override suspend fun importBarcodes(
        rawJson: String
    ): Result<BarcodeImportSummary, BarcodeBackupError> {
        importCallCount++
        lastImportedRawJson = rawJson
        return importResult
    }
}
