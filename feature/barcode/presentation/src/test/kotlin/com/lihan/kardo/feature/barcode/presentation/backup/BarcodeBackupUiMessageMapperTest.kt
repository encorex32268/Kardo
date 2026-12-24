package com.lihan.kardo.feature.barcode.presentation.backup

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.matches
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import com.lihan.kardo.feature.barcode.presentation.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.test.Test

class BarcodeBackupUiMessageMapperTest {

    @Test
    fun `formatExportSuccess maps count to backup_message_export_success`() {
        listOf(0, 5).forEach { count ->
            val result = BarcodeBackupUiMessageMapper.formatExportSuccess(count) as UiText.StringResource
            assertThat(result.id, name = "count=$count").isEqualTo(R.string.backup_message_export_success)
            assertThat(result.args.toList(), name = "count=$count").isEqualTo(listOf<Any>(count))
        }
    }

    @Test
    fun `formatImportSummary selects exact resource for every summary branch`() {
        val none = BarcodeBackupUiMessageMapper.formatImportSummary(
            BarcodeImportSummary(importedCount = 0, skippedDuplicateCount = 2, skippedInvalidCount = 1)
        ) as UiText.StringResource
        assertThat(none.id).isEqualTo(R.string.backup_message_import_none)
        assertThat(none.args.toList()).isEqualTo(listOf<Any>(2, 1))

        val successOnly = BarcodeBackupUiMessageMapper.formatImportSummary(
            BarcodeImportSummary(importedCount = 3, skippedDuplicateCount = 0, skippedInvalidCount = 0)
        ) as UiText.StringResource
        assertThat(successOnly.id).isEqualTo(R.string.backup_message_import_success)
        assertThat(successOnly.args.toList()).isEqualTo(listOf<Any>(3))

        val successWithDup = BarcodeBackupUiMessageMapper.formatImportSummary(
            BarcodeImportSummary(importedCount = 3, skippedDuplicateCount = 4, skippedInvalidCount = 0)
        ) as UiText.StringResource
        assertThat(successWithDup.id).isEqualTo(R.string.backup_message_import_success_with_dup)
        assertThat(successWithDup.args.toList()).isEqualTo(listOf<Any>(3, 4))

        val successWithInvalidOnly = BarcodeBackupUiMessageMapper.formatImportSummary(
            BarcodeImportSummary(importedCount = 3, skippedDuplicateCount = 0, skippedInvalidCount = 2)
        ) as UiText.StringResource
        assertThat(successWithInvalidOnly.id).isEqualTo(R.string.backup_message_import_success_with_all)
        assertThat(successWithInvalidOnly.args.toList()).isEqualTo(listOf<Any>(3, 0, 2))

        val successWithAll = BarcodeBackupUiMessageMapper.formatImportSummary(
            BarcodeImportSummary(importedCount = 3, skippedDuplicateCount = 1, skippedInvalidCount = 2)
        ) as UiText.StringResource
        assertThat(successWithAll.id).isEqualTo(R.string.backup_message_import_success_with_all)
        assertThat(successWithAll.args.toList()).isEqualTo(listOf<Any>(3, 1, 2))
    }

    @Test
    fun `formatError maps every BarcodeBackupError variant to its dedicated string resource`() {
        val expected = mapOf(
            BarcodeBackupError.EMPTY_EXPORT to R.string.backup_error_empty_export,
            BarcodeBackupError.INVALID_FORMAT to R.string.backup_error_invalid_format,
            BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION to R.string.backup_error_unsupported_version,
            BarcodeBackupError.IO_ERROR to R.string.backup_error_io
        )

        BarcodeBackupError.entries.forEach { error ->
            val result = BarcodeBackupUiMessageMapper.formatError(error) as UiText.StringResource
            assertThat(result.id, name = "error=$error").isEqualTo(expected.getValue(error))
        }
    }

    @Test
    fun `buildDefaultBackupFileName formats deterministic epoch millis as kardo-backup-yyyyMMdd json`() {
        val epochMillis = 1_700_000_000_000L
        val expectedDate = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(epochMillis))

        val fileName = buildDefaultBackupFileName(epochMillis)
        assertThat(fileName).matches(Regex("^kardo-backup-\\d{8}\\.json$"))
        assertThat(fileName).isEqualTo("kardo-backup-$expectedDate.json")
    }
}
