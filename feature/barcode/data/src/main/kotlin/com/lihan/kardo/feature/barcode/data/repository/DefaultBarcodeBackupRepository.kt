package com.lihan.kardo.feature.barcode.data.repository

import com.lihan.kardo.core.database.dao.BarcodeDao
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.data.backup.BarcodeBackupJsonCodec
import com.lihan.kardo.feature.barcode.data.backup.normalizeBarcodeCode
import com.lihan.kardo.feature.barcode.data.mapper.toDomain
import com.lihan.kardo.feature.barcode.data.mapper.toEntity
import com.lihan.kardo.feature.barcode.domain.BarcodeBackupRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeSorter
import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeExportPayload
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import kotlinx.coroutines.CancellationException
import java.util.UUID

class DefaultBarcodeBackupRepository(
    private val barcodeDao: BarcodeDao,
    private val codec: BarcodeBackupJsonCodec,
    private val widgetSyncNotifier: WidgetSyncNotifier,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() }
) : BarcodeBackupRepository {

    override suspend fun exportBarcodes(): Result<BarcodeExportPayload, BarcodeBackupError> {
        return try {
            val entities = barcodeDao.getAll()
            if (entities.isEmpty()) {
                return Result.Error(BarcodeBackupError.EMPTY_EXPORT)
            }
            val sortedItems = BarcodeSorter.sort(entities.map { it.toDomain() })
            val json = codec.encode(
                items = sortedItems,
                exportedAtEpochMillis = clock()
            )
            Result.Success(
                BarcodeExportPayload(
                    json = json,
                    exportedCount = sortedItems.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Error(BarcodeBackupError.IO_ERROR)
        }
    }

    override suspend fun importBarcodes(
        rawJson: String
    ): Result<BarcodeImportSummary, BarcodeBackupError> {
        val batch = when (
            val decodeResult = codec.decode(
                rawJson = rawJson,
                nowEpochMillis = clock(),
                idGenerator = idGenerator
            )
        ) {
            is Result.Error -> return decodeResult
            is Result.Success -> decodeResult.data
        }

        return try {
            val existingEntities = barcodeDao.getAll()
            val seenIds = existingEntities.map { it.id }.toMutableSet()
            val seenNormalizedCodes = existingEntities
                .map { normalizeBarcodeCode(it.code) }
                .toMutableSet()

            val newEntities = mutableListOf<com.lihan.kardo.core.database.entity.BarcodeEntity>()
            var skippedDuplicateCount = 0

            for (item in batch.validItems) {
                val normalizedCode = normalizeBarcodeCode(item.code)
                if (item.id in seenIds || normalizedCode in seenNormalizedCodes) {
                    skippedDuplicateCount++
                    continue
                }
                seenIds += item.id
                seenNormalizedCodes += normalizedCode
                newEntities += item.toEntity()
            }

            if (newEntities.isNotEmpty()) {
                barcodeDao.upsertAll(newEntities)
                widgetSyncNotifier.notifyWidgetDataChanged()
            }

            Result.Success(
                BarcodeImportSummary(
                    importedCount = newEntities.size,
                    skippedDuplicateCount = skippedDuplicateCount,
                    skippedInvalidCount = batch.skippedInvalidCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Error(BarcodeBackupError.IO_ERROR)
        }
    }
}
