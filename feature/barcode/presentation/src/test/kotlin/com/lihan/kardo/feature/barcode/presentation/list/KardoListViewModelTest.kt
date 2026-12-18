package com.lihan.kardo.feature.barcode.presentation.list

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeRepository
import com.lihan.kardo.feature.barcode.presentation.FakeSubscriptionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KardoListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `toggling selection updates repository and selectedCount`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                BarcodeItem(
                    id = "1",
                    title = "手機條碼",
                    code = "/7K9P2M8",
                    icon = BarcodeIconKey.INVOICE,
                    tone = BarcodeToneKey.CORAL,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 100L
                ),
                BarcodeItem(
                    id = "2",
                    title = "7-11",
                    code = "OP98210473",
                    icon = BarcodeIconKey.SEVEN_ELEVEN,
                    tone = BarcodeToneKey.YELLOW,
                    isSelectedForWidget = false,
                    createdAtEpochMillis = 200L
                )
            )
        )
        val viewModel = KardoListViewModel(repository, FakeSubscriptionRepository())
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(1)

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "2", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(2)
    }

    @Test
    fun `navigation actions emit expected events`() = runTest {
        val viewModel = KardoListViewModel(FakeBarcodeRepository(), FakeSubscriptionRepository())

        viewModel.onAction(KardoListAction.OnAddClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.NavigateToCreate)

        viewModel.onAction(KardoListAction.OnItemClick("42"))
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.NavigateToEdit("42"))

        viewModel.onAction(KardoListAction.OnBackClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.NavigateBack)
    }

    private fun sampleItem(id: String, selected: Boolean, index: Long): BarcodeItem = BarcodeItem(
        id = id,
        title = "Card $id",
        code = if (index == 1L) "/CARRIER" else "CODE$id",
        icon = BarcodeIconKey.INVOICE,
        tone = BarcodeToneKey.YELLOW,
        isSelectedForWidget = selected,
        createdAtEpochMillis = index * 100L
    )

    @Test
    fun `free plan blocks selecting a 6th barcode and allows swapping after unchecking`() = runTest {
        val repository = FakeBarcodeRepository(
            (1..6).map { i -> sampleItem(id = "$i", selected = i <= 5, index = i.toLong()) }
        )
        val viewModel = KardoListViewModel(repository, FakeSubscriptionRepository(SubscriptionPlan.FREE))
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(5)
        assertThat(viewModel.state.value.maxSelectedCount).isEqualTo(5)
        assertThat(viewModel.state.value.isSelectionLimitReached).isTrue()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(5)
        assertThat(repository.currentItems.first { it.id == "6" }.isSelectedForWidget).isFalse()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "5", isSelected = false))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(4)
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(5)
        assertThat(viewModel.state.value.isSelectionLimitReached).isTrue()
        assertThat(repository.currentItems.first { it.id == "6" }.isSelectedForWidget).isTrue()
    }

    @Test
    fun `free plan with legacy over-limit selection blocks adding 7th but allows unchecking`() = runTest {
        val repository = FakeBarcodeRepository(
            (1..7).map { i -> sampleItem(id = "$i", selected = i <= 6, index = i.toLong()) }
        )
        val viewModel = KardoListViewModel(repository, FakeSubscriptionRepository(SubscriptionPlan.FREE))
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(6)
        assertThat(viewModel.state.value.isSelectionLimitReached).isTrue()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "7", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(6)

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = false))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(5)
        assertThat(viewModel.state.value.isSelectionLimitReached).isTrue()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "5", isSelected = false))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(4)
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()
    }

    @Test
    fun `pro plan has no limit and allows selecting more than 5 barcodes`() = runTest {
        val repository = FakeBarcodeRepository(
            (1..6).map { i -> sampleItem(id = "$i", selected = i <= 5, index = i.toLong()) }
        )
        val viewModel = KardoListViewModel(repository, FakeSubscriptionRepository(SubscriptionPlan.PRO))
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.maxSelectedCount).isNull()
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(6)
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()
    }
}
