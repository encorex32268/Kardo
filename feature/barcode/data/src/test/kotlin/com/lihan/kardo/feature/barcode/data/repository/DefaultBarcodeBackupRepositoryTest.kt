package com.lihan.kardo.feature.barcode.data.repository

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.lihan.kardo.core.database.entity.BarcodeEntity
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.data.FakeBarcodeDao
import com.lihan.kardo.feature.barcode.data.FakeWidgetSyncNotifier
import com.lihan.kardo.feature.barcode.data.backup.BarcodeBackupJsonCodec
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultBarcodeBackupRepositoryTest {

    private fun createSubject(
        dao: FakeBarcodeDao = FakeBarcodeDao(),
        notifier: FakeWidgetSyncNotifier = FakeWidgetSyncNotifier(),
        clock: () -> Long = { 5000L }
    ) = DefaultBarcodeBackupRepository(
        barcodeDao = dao,
        codec = BarcodeBackupJsonCodec(),
        widgetSyncNotifier = notifier,
        clock = clock,
        idGenerator = { "generated-id" }
    )

    @Test
    fun `exportBarcodes returns EMPTY_EXPORT when database is empty`() = runTest {
        val repository = createSubject()
        assertThat(repository.exportBarcodes())
            .isEqualTo(Result.Error(BarcodeBackupError.EMPTY_EXPORT))
    }

    @Test
    fun `exportBarcodes exports sorted barcodes without appearance or supporter keys`() = runTest {
        val dao = FakeBarcodeDao()
        dao.upsertAll(
            listOf(
                BarcodeEntity(
                    id = "m1",
                    title = "會員",
                    code = "OP12345",
                    iconKey = "SEVEN_ELEVEN",
                    toneKey = "YELLOW",
                    isSelectedForWidget = false,
                    createdAtEpochMillis = 100L
                ),
                BarcodeEntity(
                    id = "c1",
                    title = "載具",
                    code = "/7K9P2M8",
                    iconKey = "INVOICE",
                    toneKey = "CORAL",
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 200L
                )
            )
        )
        val repository = createSubject(dao = dao, clock = { 12345L })

        val result = repository.exportBarcodes()
        assertThat(result).isInstanceOf(Result.Success::class)
        val payload = (result as Result.Success).data
        assertThat(payload.exportedCount).isEqualTo(2)
        assertThat(payload.json).contains("\"schemaVersion\": 1")
        assertThat(payload.json).contains("\"exportedAtEpochMillis\": 12345")
        assertThat(payload.json).doesNotContain("themePack")
        assertThat(payload.json).doesNotContain("isSupporter")
        // Carrier sorted before member
        assertThat(payload.json.indexOf("/7K9P2M8") < payload.json.indexOf("OP12345")).isEqualTo(true)
    }

    @Test
    fun `importBarcodes merges new items skips db and in-file duplicates and notifies widget`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        dao.upsert(
            BarcodeEntity(
                id = "existing-carrier",
                title = "本地載具",
                code = "/AB12",
                iconKey = "INVOICE",
                toneKey = "CORAL",
                isSelectedForWidget = true,
                createdAtEpochMillis = 10L
            )
        )
        val repository = createSubject(dao = dao, notifier = notifier)

        val rawJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 100,
              "barcodes": [
                { "id": "dup-code", "title": "重複載具", "code": " /ab12 ", "iconKey": "COFFEE", "toneKey": "SKY", "isSelectedForWidget": false, "createdAtEpochMillis": 20 },
                { "id": "existing-carrier", "title": "重複ID", "code": "OTHER1", "iconKey": "STORE", "toneKey": "MINT", "isSelectedForWidget": false, "createdAtEpochMillis": 30 },
                { "id": "new-1", "title": "全家", "code": "FM001", "iconKey": "FAMILY_MART", "toneKey": "AQUA", "isSelectedForWidget": true, "createdAtEpochMillis": 40 },
                { "id": "new-1-dup-in-file", "title": "全家重複", "code": "FM001", "iconKey": "STORE", "toneKey": "PINK", "isSelectedForWidget": false, "createdAtEpochMillis": 50 },
                { "id": "invalid-1", "title": "壞條碼", "code": "/BAD@", "iconKey": "INVOICE", "toneKey": "YELLOW", "isSelectedForWidget": false, "createdAtEpochMillis": 60 },
                { "id": "new-2", "title": "咖啡", "code": "CF999", "iconKey": "COFFEE", "toneKey": "PEACH", "isSelectedForWidget": false, "createdAtEpochMillis": 70 }
              ]
            }
        """.trimIndent()

        val result = repository.importBarcodes(rawJson)
        assertThat(result).isEqualTo(
            Result.Success(
                BarcodeImportSummary(
                    importedCount = 2,
                    skippedDuplicateCount = 3,
                    skippedInvalidCount = 1
                )
            )
        )
        assertThat(notifier.notifyCount).isEqualTo(1)
        val stored = dao.getAll()
        assertThat(stored).hasSize(3)
        // Existing item preserved untouched
        assertThat(stored.first { it.id == "existing-carrier" }.title).isEqualTo("本地載具")
        assertThat(stored.first { it.id == "existing-carrier" }.toneKey).isEqualTo("CORAL")
        // First in-file occurrence preserved
        assertThat(stored.first { it.id == "new-1" }.title).isEqualTo("全家")
    }

    @Test
    fun `importBarcodes does not notify widget when nothing new is imported`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        dao.upsert(
            BarcodeEntity(
                id = "1",
                title = "會員",
                code = "OP123",
                iconKey = "SEVEN_ELEVEN",
                toneKey = "YELLOW",
                isSelectedForWidget = false,
                createdAtEpochMillis = 10L
            )
        )
        val repository = createSubject(dao = dao, notifier = notifier)

        val rawJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 100,
              "barcodes": [
                { "id": "2", "title": "重複", "code": "OP123", "iconKey": "STORE", "toneKey": "SKY", "isSelectedForWidget": true, "createdAtEpochMillis": 20 },
                { "id": "3", "title": "", "code": "BAD", "iconKey": "STORE", "toneKey": "SKY", "isSelectedForWidget": false, "createdAtEpochMillis": 30 }
              ]
            }
        """.trimIndent()

        val result = repository.importBarcodes(rawJson)
        assertThat(result).isEqualTo(
            Result.Success(
                BarcodeImportSummary(
                    importedCount = 0,
                    skippedDuplicateCount = 1,
                    skippedInvalidCount = 1
                )
            )
        )
        assertThat(notifier.notifyCount).isEqualTo(0)
        assertThat(dao.getAll()).hasSize(1)
    }

    @Test
    fun `importBarcodes does not touch db or notify widget on invalid format or unsupported version`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        dao.shouldThrowOnRead = true
        val repository = createSubject(dao = dao, notifier = notifier)

        assertThat(repository.importBarcodes("broken"))
            .isEqualTo(Result.Error(BarcodeBackupError.INVALID_FORMAT))
        assertThat(repository.importBarcodes("""{"schemaVersion": 2, "barcodes": []}"""))
            .isEqualTo(Result.Error(BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION))
        assertThat(notifier.notifyCount).isEqualTo(0)
    }

    @Test
    fun `export and import return IO_ERROR when dao throws`() = runTest {
        val dao = FakeBarcodeDao().apply { shouldThrowOnRead = true }
        val repository = createSubject(dao = dao)

        assertThat(repository.exportBarcodes())
            .isEqualTo(Result.Error(BarcodeBackupError.IO_ERROR))
        assertThat(repository.importBarcodes("""{"schemaVersion": 1, "barcodes": []}"""))
            .isEqualTo(Result.Error(BarcodeBackupError.IO_ERROR))
    }
}
