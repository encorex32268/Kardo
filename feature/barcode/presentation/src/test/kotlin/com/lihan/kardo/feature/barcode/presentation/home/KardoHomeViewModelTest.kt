package com.lihan.kardo.feature.barcode.presentation.home

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEmpty
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.feature.barcode.domain.BarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeValidationError
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeRepository
import com.lihan.kardo.feature.barcode.presentation.FakeHomePreferencesRepository
import com.lihan.kardo.feature.barcode.presentation.FakeWidgetAppearancePreferencesRepository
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
class KardoHomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        barcodeRepository: FakeBarcodeRepository = FakeBarcodeRepository(),
        barcodeMatrixEncoder: BarcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
        homePreferencesRepository: FakeHomePreferencesRepository = FakeHomePreferencesRepository(),
        widgetAppearancePreferencesRepository: FakeWidgetAppearancePreferencesRepository =
            FakeWidgetAppearancePreferencesRepository()
    ) = KardoHomeViewModel(
        barcodeRepository = barcodeRepository,
        barcodeMatrixEncoder = barcodeMatrixEncoder,
        homePreferencesRepository = homePreferencesRepository,
        widgetAppearancePreferencesRepository = widgetAppearancePreferencesRepository
    )

    private fun sampleItem(id: String, code: String, selected: Boolean = true) = BarcodeItem(
        id = id,
        title = id,
        code = code,
        icon = BarcodeIconKey.INVOICE,
        tone = BarcodeToneKey.YELLOW,
        isSelectedForWidget = selected,
        createdAtEpochMillis = 100L
    )

    @Test
    fun `empty selected list yields empty slots and null activeSlot`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(sampleItem(id = "1", code = "/7K9P2M8", selected = false))
        )
        val viewModel = createViewModel(barcodeRepository = repository)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.slots).isEmpty()
        assertThat(viewModel.state.value.activeSlot).isNull()
    }

    @Test
    fun `selecting slot updates activeSlot and falls back when active slot is unselected`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                sampleItem(id = "1", code = "/7K9P2M8", selected = true),
                sampleItem(id = "2", code = "OP98210473", selected = true)
            )
        )
        val viewModel = createViewModel(barcodeRepository = repository)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.slots.map { it.id }).containsExactly("1", "2")
        assertThat(viewModel.state.value.activeSlot?.id).isEqualTo("1")
        assertThat(viewModel.state.value.activeBarcodeModules.toList()).isNotEmpty()

        viewModel.onAction(KardoHomeAction.OnSelectSlot("2"))
        assertThat(viewModel.state.value.activeSlot?.id).isEqualTo("2")

        repository.setSelectedForWidget("2", false)
        assertThat(viewModel.state.value.activeSlot?.id).isEqualTo("1")
    }

    @Test
    fun `add slot and settings clicks emit navigation events`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(KardoHomeAction.OnAddSlotClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoHomeEvent.NavigateToList)

        viewModel.onAction(KardoHomeAction.OnSettingsClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoHomeEvent.NavigateToSettings)
    }

    @Test
    fun `barcode click emits NavigateToPreview for active slot and does nothing when empty`() = runTest {
        val emptyViewModel = createViewModel()
        backgroundScope.launch(testDispatcher) { emptyViewModel.state.collect {} }
        emptyViewModel.onAction(KardoHomeAction.OnBarcodeClick)

        val repository = FakeBarcodeRepository(
            listOf(
                sampleItem(id = "1", code = "/7K9P2M8", selected = true),
                sampleItem(id = "2", code = "OP98210473", selected = true)
            )
        )
        val viewModel = createViewModel(barcodeRepository = repository)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(KardoHomeAction.OnBarcodeClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoHomeEvent.NavigateToPreview("1"))

        viewModel.onAction(KardoHomeAction.OnSelectSlot("2"))
        viewModel.onAction(KardoHomeAction.OnBarcodeClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoHomeEvent.NavigateToPreview("2"))
    }

    @Test
    fun `dismissing preview note updates state and persists across initial collection`() = runTest {
        val prefsRepository = FakeHomePreferencesRepository(initialDismissed = false)
        val viewModel = createViewModel(homePreferencesRepository = prefsRepository)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.isPreviewNoteDismissed).isFalse()
        viewModel.onAction(KardoHomeAction.OnDismissPreviewNote)
        assertThat(viewModel.state.value.isPreviewNoteDismissed).isTrue()

        val alreadyDismissedVm = createViewModel(
            homePreferencesRepository = FakeHomePreferencesRepository(initialDismissed = true)
        )
        backgroundScope.launch(testDispatcher) { alreadyDismissedVm.state.collect {} }
        assertThat(alreadyDismissedVm.state.value.isPreviewNoteDismissed).isTrue()
    }

    @Test
    fun `brand pill preferences sync immediately to home state`() = runTest {
        val appearancePrefs = FakeWidgetAppearancePreferencesRepository()
        val viewModel = createViewModel(
            widgetAppearancePreferencesRepository = appearancePrefs
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.showBrandPill).isTrue()
        assertThat(viewModel.state.value.brandPillText).isEqualTo("KARDO")

        appearancePrefs.setBrandPillText("MY CARD")
        assertThat(viewModel.state.value.brandPillText).isEqualTo("MY CARD")

        appearancePrefs.setShowBrandPill(false)
        assertThat(viewModel.state.value.showBrandPill).isFalse()
    }

    @Test
    fun `encoder error yields empty activeBarcodeModules while preserving activeSlot`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(sampleItem(id = "1", code = "/7K9P2M8", selected = true))
        )
        val viewModel = createViewModel(
            barcodeRepository = repository,
            barcodeMatrixEncoder = FakeBarcodeMatrixEncoder(error = BarcodeValidationError.ENCODING_FAILED)
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.activeSlot?.id).isEqualTo("1")
        assertThat(viewModel.state.value.activeBarcodeModules.toList()).isEmpty()
    }

    @Test
    fun `unknown selected slot falls back to first and unselecting all clears activeSlot and modules`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                sampleItem(id = "1", code = "/7K9P2M8", selected = true),
                sampleItem(id = "2", code = "OP98210473", selected = true)
            )
        )
        val viewModel = createViewModel(barcodeRepository = repository)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(KardoHomeAction.OnSelectSlot("unknown-id"))
        assertThat(viewModel.state.value.activeSlot?.id).isEqualTo("1")

        repository.setSelectedForWidget("1", false)
        repository.setSelectedForWidget("2", false)
        assertThat(viewModel.state.value.slots).isEmpty()
        assertThat(viewModel.state.value.activeSlot).isNull()
        assertThat(viewModel.state.value.activeBarcodeModules.toList()).isEmpty()
    }
}
