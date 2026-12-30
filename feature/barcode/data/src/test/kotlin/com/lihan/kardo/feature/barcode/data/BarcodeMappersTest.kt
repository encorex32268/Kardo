package com.lihan.kardo.feature.barcode.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.lihan.kardo.core.database.entity.BarcodeEntity
import com.lihan.kardo.feature.barcode.data.mapper.toDomain
import com.lihan.kardo.feature.barcode.data.mapper.toEntity
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import kotlin.test.Test

class BarcodeMappersTest {

    @Test
    fun `round-trip domain and entity mapping preserves fields`() {
        val domain = BarcodeItem(
            id = "id-1",
            title = "7-ELEVEN",
            code = "OP98210473",
            icon = BarcodeIconKey.SEVEN_ELEVEN,
            tone = BarcodeToneKey.YELLOW,
            isSelectedForWidget = true,
            createdAtEpochMillis = 1234L
        )
        val roundTripped = domain.toEntity().toDomain()
        assertThat(roundTripped).isEqualTo(domain)
    }

    @Test
    fun `unknown enum keys fall back safely to INVOICE and YELLOW`() {
        val entity = BarcodeEntity(
            id = "id-2",
            title = "Unknown",
            code = "/7K9P2M8",
            iconKey = "NON_EXISTENT_ICON",
            toneKey = "NON_EXISTENT_TONE",
            isSelectedForWidget = false,
            createdAtEpochMillis = 5678L
        )
        val domain = entity.toDomain()
        assertThat(domain.icon).isEqualTo(BarcodeIconKey.INVOICE)
        assertThat(domain.tone).isEqualTo(BarcodeToneKey.YELLOW)
        assertThat(domain.explicitFormat).isNull()
    }

    @Test
    fun `round-trip preserves explicitFormat for CODE_39, CODE_128, EAN_13, and null`() {
        listOf(
            BarcodeFormat.CODE_39,
            BarcodeFormat.CODE_128,
            BarcodeFormat.EAN_13,
            null
        ).forEach { explicit ->
            val domain = BarcodeItem(
                id = "fmt-$explicit",
                title = "Card",
                code = "4710088431233",
                icon = BarcodeIconKey.STORE,
                tone = BarcodeToneKey.AQUA,
                isSelectedForWidget = true,
                createdAtEpochMillis = 100L,
                explicitFormat = explicit
            )
            val entity = domain.toEntity()
            assertThat(entity.formatKey).isEqualTo(explicit?.name)
            assertThat(entity.toDomain().explicitFormat).isEqualTo(explicit)
        }
    }

    @Test
    fun `unknown formatKey falls back safely to null explicitFormat`() {
        val entity = BarcodeEntity(
            id = "id-3",
            title = "Legacy Future",
            code = "4710088431233",
            iconKey = "STORE",
            toneKey = "YELLOW",
            isSelectedForWidget = true,
            createdAtEpochMillis = 9999L,
            formatKey = "QR_CODE"
        )
        assertThat(entity.toDomain().explicitFormat).isNull()
    }
}
