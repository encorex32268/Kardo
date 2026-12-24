package com.lihan.kardo.feature.barcode.data.backup

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import kotlin.test.Test

class BarcodeBackupJsonCodecTest {

    private val codec = BarcodeBackupJsonCodec()

    @Test
    fun `encode and decode round trip preserves unicode emoji title and normalizes carrier code`() {
        val items = listOf(
            BarcodeItem(
                id = "carrier-1",
                title = "  手機條碼 🧾  ",
                code = " /ab12cd ",
                icon = BarcodeIconKey.INVOICE,
                tone = BarcodeToneKey.CORAL,
                isSelectedForWidget = true,
                createdAtEpochMillis = 1000L
            ),
            BarcodeItem(
                id = "member-1",
                title = "7-ELEVEN 會員",
                code = "Op98210473",
                icon = BarcodeIconKey.SEVEN_ELEVEN,
                tone = BarcodeToneKey.YELLOW,
                isSelectedForWidget = false,
                createdAtEpochMillis = 2000L
            )
        )

        val encoded = codec.encode(items, exportedAtEpochMillis = 9999L)
        assertThat(encoded).contains("\"schemaVersion\": 1")
        assertThat(encoded).contains("\"exportedAtEpochMillis\": 9999")
        assertThat(encoded).doesNotContain("themeMode")
        assertThat(encoded).doesNotContain("themePack")
        assertThat(encoded).doesNotContain("brandPill")
        assertThat(encoded).doesNotContain("appIcon")
        assertThat(encoded).doesNotContain("supporter")

        val decoded = codec.decode(encoded, nowEpochMillis = 5000L)
        assertThat(decoded).isInstanceOf(Result.Success::class)
        val batch = (decoded as Result.Success).data
        assertThat(batch.skippedInvalidCount).isEqualTo(0)
        assertThat(batch.validItems).hasSize(2)
        assertThat(batch.validItems[0]).isEqualTo(
            BarcodeItem(
                id = "carrier-1",
                title = "手機條碼 🧾",
                code = "/AB12CD",
                icon = BarcodeIconKey.INVOICE,
                tone = BarcodeToneKey.CORAL,
                isSelectedForWidget = true,
                createdAtEpochMillis = 1000L
            )
        )
        assertThat(batch.validItems[1].code).isEqualTo("Op98210473")
    }

    @Test
    fun `decode ignores unknown keys and falls back unknown icon and tone keys`() {
        val rawJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 100,
              "futureRootFlag": true,
              "barcodes": [
                {
                  "id": "   ",
                  "title": "新商店",
                  "code": "ABC123",
                  "iconKey": "FUTURE_ICON",
                  "toneKey": "FUTURE_TONE",
                  "isSelectedForWidget": true,
                  "createdAtEpochMillis": -5,
                  "futureItemField": "hello"
                }
              ]
            }
        """.trimIndent()

        var generatedCount = 0
        val result = codec.decode(
            rawJson = rawJson,
            nowEpochMillis = 4242L,
            idGenerator = { "gen-${++generatedCount}" }
        )

        assertThat(result).isInstanceOf(Result.Success::class)
        val batch = (result as Result.Success).data
        assertThat(batch.skippedInvalidCount).isEqualTo(0)
        assertThat(batch.validItems).containsExactlyEquivalentTo(
            listOf(
                BarcodeItem(
                    id = "gen-1",
                    title = "新商店",
                    code = "ABC123",
                    icon = BarcodeIconKey.INVOICE,
                    tone = BarcodeToneKey.YELLOW,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 4242L
                )
            )
        )
    }

    @Test
    fun `decode skips invalid title and barcode items and keeps valid ones`() {
        val rawJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 100,
              "barcodes": [
                { "id": "ok-1", "title": "有效載具", "code": "/7K9P2M8", "iconKey": "INVOICE", "toneKey": "YELLOW", "isSelectedForWidget": true, "createdAtEpochMillis": 1 },
                { "id": "bad-title", "title": "   ", "code": "ABC123", "iconKey": "STORE", "toneKey": "SKY", "isSelectedForWidget": false, "createdAtEpochMillis": 2 },
                { "id": "bad-code-empty", "title": "空條碼", "code": "  ", "iconKey": "STORE", "toneKey": "SKY", "isSelectedForWidget": false, "createdAtEpochMillis": 3 },
                { "id": "bad-code39", "title": "壞載具", "code": "/ABC@123", "iconKey": "INVOICE", "toneKey": "CORAL", "isSelectedForWidget": false, "createdAtEpochMillis": 4 },
                { "id": "bad-code128", "title": "壞會員", "code": "會員123", "iconKey": "STORE", "toneKey": "MINT", "isSelectedForWidget": false, "createdAtEpochMillis": 5 },
                { "id": "ok-2", "title": "有效會員", "code": "MEM-001", "iconKey": "COFFEE", "toneKey": "PEACH", "isSelectedForWidget": false, "createdAtEpochMillis": 6 }
              ]
            }
        """.trimIndent()

        val result = codec.decode(rawJson, nowEpochMillis = 999L)
        assertThat(result).isInstanceOf(Result.Success::class)
        val batch = (result as Result.Success).data
        assertThat(batch.skippedInvalidCount).isEqualTo(4)
        assertThat(batch.validItems.map { it.id }).isEqualTo(listOf("ok-1", "ok-2"))
    }

    @Test
    fun `decode rejects malformed json blank string and missing barcodes field`() {
        val cases = listOf(
            "",
            "   ",
            "not json",
            "[]",
            """{"foo": "bar"}""",
            """{"schemaVersion": 1}""",
            """{"schemaVersion": 1, "barcodes": null}"""
        )

        cases.forEach { input ->
            assertThat(codec.decode(input, nowEpochMillis = 1L))
                .isEqualTo(Result.Error(BarcodeBackupError.INVALID_FORMAT))
        }
    }

    @Test
    fun `decode rejects unsupported schema versions`() {
        listOf(0, -1, 2, 99).forEach { version ->
            val rawJson = """{"schemaVersion": $version, "barcodes": []}"""
            assertThat(codec.decode(rawJson, nowEpochMillis = 1L))
                .isEqualTo(Result.Error(BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION))
        }
    }

    private fun <T> assertk.Assert<List<T>>.containsExactlyEquivalentTo(expected: List<T>) {
        isEqualTo(expected)
    }
}
