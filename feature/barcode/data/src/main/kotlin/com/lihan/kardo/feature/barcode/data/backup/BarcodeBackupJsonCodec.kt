package com.lihan.kardo.feature.barcode.data.backup

import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.BarcodeTypeDetector
import com.lihan.kardo.feature.barcode.domain.BarcodeValidator
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

internal fun normalizeBarcodeCode(rawCode: String): String {
    val trimmed = rawCode.trim()
    return if (BarcodeTypeDetector.isCarrier(trimmed)) {
        trimmed.uppercase()
    } else {
        trimmed
    }
}

class BarcodeBackupJsonCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(items: List<BarcodeItem>, exportedAtEpochMillis: Long): String {
        val document = BarcodeBackupDocumentDto(
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            exportedAtEpochMillis = exportedAtEpochMillis,
            barcodes = items.map { item ->
                BarcodeBackupItemDto(
                    id = item.id,
                    title = item.title,
                    code = item.code,
                    iconKey = item.icon.name,
                    toneKey = item.tone.name,
                    isSelectedForWidget = item.isSelectedForWidget,
                    createdAtEpochMillis = item.createdAtEpochMillis,
                    formatKey = item.explicitFormat?.name
                )
            }
        )
        return json.encodeToString(document)
    }

    fun decode(
        rawJson: String,
        nowEpochMillis: Long,
        idGenerator: () -> String = { UUID.randomUUID().toString() }
    ): Result<DecodedBackupBatch, BarcodeBackupError> {
        if (rawJson.isBlank()) {
            return Result.Error(BarcodeBackupError.INVALID_FORMAT)
        }

        val document = try {
            json.decodeFromString<BarcodeBackupDocumentDto>(rawJson)
        } catch (_: SerializationException) {
            return Result.Error(BarcodeBackupError.INVALID_FORMAT)
        } catch (_: IllegalArgumentException) {
            return Result.Error(BarcodeBackupError.INVALID_FORMAT)
        }

        val schemaVersion = document.schemaVersion
            ?: return Result.Error(BarcodeBackupError.INVALID_FORMAT)

        if (schemaVersion != CURRENT_BACKUP_SCHEMA_VERSION) {
            return Result.Error(BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION)
        }

        val rawBarcodes = document.barcodes
            ?: return Result.Error(BarcodeBackupError.INVALID_FORMAT)

        val validItems = mutableListOf<BarcodeItem>()
        var skippedInvalidCount = 0

        for (dto in rawBarcodes) {
            val title = dto.title.trim()
            val trimmedCode = dto.code.trim()
            if (BarcodeValidator.validateTitle(title) != null) {
                skippedInvalidCount++
                continue
            }

            val parsedExplicitFormat = dto.formatKey?.let { key ->
                BarcodeFormat.entries.firstOrNull { it.name == key }
            }
            val resolvedExplicitFormat: BarcodeFormat?
            val isCodeValid: Boolean
            if (parsedExplicitFormat != null) {
                if (BarcodeValidator.validateCode(trimmedCode, parsedExplicitFormat) == null) {
                    resolvedExplicitFormat = parsedExplicitFormat
                    isCodeValid = true
                } else {
                    resolvedExplicitFormat = null
                    isCodeValid = BarcodeValidator.validateCode(trimmedCode, null) == null
                }
            } else {
                resolvedExplicitFormat = null
                isCodeValid = BarcodeValidator.validateCode(trimmedCode, null) == null
            }

            if (!isCodeValid) {
                skippedInvalidCount++
                continue
            }

            val normalizedCode = normalizeBarcodeCode(trimmedCode)
            val icon = BarcodeIconKey.entries.firstOrNull { it.name == dto.iconKey }
                ?: BarcodeIconKey.INVOICE
            val tone = BarcodeToneKey.entries.firstOrNull { it.name == dto.toneKey }
                ?: BarcodeToneKey.YELLOW
            val resolvedId = dto.id.trim().ifBlank { idGenerator() }
            val resolvedCreatedAt = if (dto.createdAtEpochMillis > 0L) {
                dto.createdAtEpochMillis
            } else {
                nowEpochMillis
            }

            validItems += BarcodeItem(
                id = resolvedId,
                title = title,
                code = normalizedCode,
                icon = icon,
                tone = tone,
                isSelectedForWidget = dto.isSelectedForWidget,
                createdAtEpochMillis = resolvedCreatedAt,
                explicitFormat = resolvedExplicitFormat
            )
        }

        return Result.Success(
            DecodedBackupBatch(
                validItems = validItems,
                skippedInvalidCount = skippedInvalidCount
            )
        )
    }
}
