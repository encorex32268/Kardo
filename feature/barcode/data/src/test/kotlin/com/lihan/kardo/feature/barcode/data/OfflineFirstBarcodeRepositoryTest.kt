package com.lihan.kardo.feature.barcode.data

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.lihan.kardo.core.domain.DataError
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.data.repository.OfflineFirstBarcodeRepository
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class OfflineFirstBarcodeRepositoryTest {

    private fun sampleItem(
        id: String,
        code: String,
        selected: Boolean = true,
        createdAt: Long = 100L
    ) = BarcodeItem(
        id = id,
        title = id,
        code = code,
        icon = BarcodeIconKey.INVOICE,
        tone = BarcodeToneKey.CORAL,
        isSelectedForWidget = selected,
        createdAtEpochMillis = createdAt
    )

    @Test
    fun `observeSelectedBarcodes sorts carriers first and filters unselected`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        val repository = OfflineFirstBarcodeRepository(dao, notifier)

        repository.upsertBarcode(sampleItem(id = "member", code = "OP123", selected = true, createdAt = 10L))
        repository.upsertBarcode(sampleItem(id = "unselected", code = "/HIDDEN", selected = false, createdAt = 20L))
        repository.upsertBarcode(sampleItem(id = "carrier", code = "/7K9P2M8", selected = true, createdAt = 30L))

        val selected = repository.observeSelectedBarcodes().first()
        assertThat(selected.map { it.id }).containsExactly("carrier", "member")
    }

    @Test
    fun `mutations notify widget sync only when persistence succeeds`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        val repository = OfflineFirstBarcodeRepository(dao, notifier)

        assertThat(repository.upsertBarcode(sampleItem("1", "/ABC"))).isEqualTo(Result.Success(Unit))
        assertThat(repository.setSelectedForWidget("1", false)).isEqualTo(Result.Success(Unit))
        assertThat(repository.deleteBarcode("1")).isEqualTo(Result.Success(Unit))
        assertThat(notifier.notifyCount).isEqualTo(3)

        dao.shouldThrowOnWrite = true
        val failed = repository.upsertBarcode(sampleItem("2", "OP999"))
        assertThat(failed).isEqualTo(Result.Error(DataError.Local.UNKNOWN))
        assertThat(notifier.notifyCount).isEqualTo(3)
    }

    @Test
    fun `getBarcodeById returns NOT_FOUND when missing and Success when present`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        val repository = OfflineFirstBarcodeRepository(dao, notifier)

        assertThat(repository.getBarcodeById("missing")).isEqualTo(Result.Error(DataError.Local.NOT_FOUND))

        val item = sampleItem("1", "/7K9P2M8")
        repository.upsertBarcode(item)
        val found = repository.getBarcodeById("1")
        assertThat(found).isInstanceOf<Result.Success<BarcodeItem>>()
        assertThat((found as Result.Success).data).isEqualTo(item)
    }

    @Test
    fun `observeAllBarcodes returns both selected and unselected sorted carriers first`() = runTest {
        val dao = FakeBarcodeDao()
        val repository = OfflineFirstBarcodeRepository(dao, FakeWidgetSyncNotifier())

        repository.upsertBarcode(sampleItem(id = "member", code = "OP123", selected = false, createdAt = 10L))
        repository.upsertBarcode(sampleItem(id = "carrier-unselected", code = "/HIDDEN", selected = false, createdAt = 30L))
        repository.upsertBarcode(sampleItem(id = "carrier-selected", code = "/7K9P2M8", selected = true, createdAt = 20L))

        val all = repository.observeAllBarcodes().first()
        assertThat(all.map { it.id }).containsExactly("carrier-selected", "carrier-unselected", "member")
    }

    @Test
    fun `setSelectedForWidget and deleteBarcode return UNKNOWN without notifying widget when dao write fails`() = runTest {
        val dao = FakeBarcodeDao()
        val notifier = FakeWidgetSyncNotifier()
        val repository = OfflineFirstBarcodeRepository(dao, notifier)
        repository.upsertBarcode(sampleItem("1", "/ABC"))
        assertThat(notifier.notifyCount).isEqualTo(1)

        dao.shouldThrowOnWrite = true
        assertThat(repository.setSelectedForWidget("1", false))
            .isEqualTo(Result.Error(DataError.Local.UNKNOWN))
        assertThat(repository.deleteBarcode("1"))
            .isEqualTo(Result.Error(DataError.Local.UNKNOWN))
        assertThat(notifier.notifyCount).isEqualTo(1)
    }

    @Test
    fun `getBarcodeById returns UNKNOWN when dao read throws`() = runTest {
        val dao = FakeBarcodeDao().apply { shouldThrowOnRead = true }
        val repository = OfflineFirstBarcodeRepository(dao, FakeWidgetSyncNotifier())

        assertThat(repository.getBarcodeById("1"))
            .isEqualTo(Result.Error(DataError.Local.UNKNOWN))
    }
}
