package com.lihan.kardo.feature.barcode.presentation.createedit

import androidx.lifecycle.SavedStateHandle
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.domain.DataError
import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeValidationError
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeMatrixEncoder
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
class CreateEditViewModelTest {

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
    fun `invalid input blocks save and sets field errors`() = runTest {
        val repository = FakeBarcodeRepository()
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("   "))
        viewModel.onAction(CreateEditAction.OnCodeChange("/中文"))
        viewModel.onAction(CreateEditAction.OnSaveClick)

        assertThat(viewModel.state.value.titleError).isNotNull()
        assertThat(viewModel.state.value.codeError).isNotNull()
        assertThat(repository.currentItems).isEmpty()
    }

    @Test
    fun `valid carrier input auto-detects carrier, normalizes uppercase, saves, and navigates back`() = runTest {
        val repository = FakeBarcodeRepository()
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        viewModel.onAction(CreateEditAction.OnIconSelect(KardoCardIcon.Invoice))
        viewModel.onAction(CreateEditAction.OnToneSelect(KardoCardTone.Coral))
        viewModel.onAction(CreateEditAction.OnTitleChange(" 手機條碼 "))
        viewModel.onAction(CreateEditAction.OnCodeChange(" /7k9p2m8 "))

        assertThat(viewModel.state.value.isCarrierDetected).isTrue()
        assertThat(viewModel.state.value.previewModules.toList()).isNotEmpty()

        viewModel.onAction(CreateEditAction.OnSaveClick)

        assertThat(repository.currentItems.size).isEqualTo(1)
        val saved = repository.currentItems.first()
        assertThat(saved.title).isEqualTo("手機條碼")
        assertThat(saved.code).isEqualTo("/7K9P2M8")
        assertThat(saved.isCarrier).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(CreateEditEvent.NavigateBack)
    }

    @Test
    fun `edit mode loads existing item and delete confirmation removes item`() = runTest {
        val existing = BarcodeItem(
            id = "edit-1",
            title = "7-ELEVEN",
            code = "OP98210473",
            icon = BarcodeIconKey.SEVEN_ELEVEN,
            tone = BarcodeToneKey.YELLOW,
            isSelectedForWidget = true,
            createdAtEpochMillis = 123L
        )
        val repository = FakeBarcodeRepository(listOf(existing))
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "edit-1")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        assertThat(viewModel.state.value.isEditMode).isTrue()
        assertThat(viewModel.state.value.title).isEqualTo("7-ELEVEN")
        assertThat(viewModel.state.value.isCarrierDetected).isFalse()

        viewModel.onAction(CreateEditAction.OnDeleteClick)
        assertThat(viewModel.state.value.showDeleteConfirmation).isTrue()

        viewModel.onAction(CreateEditAction.OnConfirmDelete)
        assertThat(repository.currentItems).isEmpty()
        assertThat(viewModel.events.first()).isEqualTo(CreateEditEvent.NavigateBack)
    }

    @Test
    fun `icon picker sheet opens, dismisses, and closes automatically on icon selection`() = runTest {
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        assertThat(viewModel.state.value.showIconPickerSheet).isFalse()

        viewModel.onAction(CreateEditAction.OnOpenIconPicker)
        assertThat(viewModel.state.value.showIconPickerSheet).isTrue()

        viewModel.onAction(CreateEditAction.OnDismissIconPicker)
        assertThat(viewModel.state.value.showIconPickerSheet).isFalse()

        viewModel.onAction(CreateEditAction.OnOpenIconPicker)
        assertThat(viewModel.state.value.showIconPickerSheet).isTrue()

        viewModel.onAction(CreateEditAction.OnIconSelect(KardoCardIcon.Dumbbell))
        assertThat(viewModel.state.value.selectedIcon).isEqualTo(KardoCardIcon.Dumbbell)
        assertThat(viewModel.state.value.showIconPickerSheet).isFalse()
    }

    private fun selectedItem(id: String, selected: Boolean = true) = BarcodeItem(
        id = id,
        title = "Card $id",
        code = "CODE$id",
        icon = BarcodeIconKey.SHOPPING_BAG,
        tone = BarcodeToneKey.YELLOW,
        isSelectedForWidget = selected,
        createdAtEpochMillis = 100L
    )

    @Test
    fun `creating new barcode on free plan when 5 already selected still saves it selected`() = runTest {
        val repository = FakeBarcodeRepository((1..5).map { selectedItem("$it") })
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE)
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("6th Card"))
        viewModel.onAction(CreateEditAction.OnCodeChange("CODE666"))
        viewModel.onAction(CreateEditAction.OnSaveClick)

        assertThat(repository.currentItems.size).isEqualTo(6)
        val saved = repository.currentItems.first { it.title == "6th Card" }
        assertThat(saved.isSelectedForWidget).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(CreateEditEvent.NavigateBack)
    }

    @Test
    fun `creating new barcode below free limit saves it selected`() = runTest {
        val repository = FakeBarcodeRepository((1..4).map { selectedItem("$it") })
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE)
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("5th Card"))
        viewModel.onAction(CreateEditAction.OnCodeChange("CODE555"))
        viewModel.onAction(CreateEditAction.OnSaveClick)

        val saved = repository.currentItems.first { it.title == "5th Card" }
        assertThat(saved.isSelectedForWidget).isTrue()
    }

    @Test
    fun `editing existing barcodes at free limit preserves selection state`() = runTest {
        val items = (1..4).map { selectedItem("$it", selected = true) } +
            selectedItem("5", selected = true) +
            selectedItem("6", selected = false)
        val repository = FakeBarcodeRepository(items)

        val editSelectedVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "5")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE)
        )
        editSelectedVm.onAction(CreateEditAction.OnTitleChange("Updated 5"))
        editSelectedVm.onAction(CreateEditAction.OnSaveClick)
        assertThat(repository.currentItems.first { it.id == "5" }.isSelectedForWidget).isTrue()

        val editUnselectedVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "6")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE)
        )
        editUnselectedVm.onAction(CreateEditAction.OnTitleChange("Updated 6"))
        editUnselectedVm.onAction(CreateEditAction.OnSaveClick)
        assertThat(repository.currentItems.first { it.id == "6" }.isSelectedForWidget).isFalse()
    }

    @Test
    fun `creating new barcode on pro plan above 5 selected saves it selected`() = runTest {
        val repository = FakeBarcodeRepository((1..5).map { selectedItem("$it") })
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.PRO)
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("6th Pro Card"))
        viewModel.onAction(CreateEditAction.OnCodeChange("PRO666"))
        viewModel.onAction(CreateEditAction.OnSaveClick)

        val saved = repository.currentItems.first { it.title == "6th Pro Card" }
        assertThat(saved.isSelectedForWidget).isTrue()
    }

    @Test
    fun `saved state handle restores draft without overwriting and falls back on unknown enums`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                BarcodeItem(
                    id = "edit-1",
                    title = "DB Title",
                    code = "DB123456",
                    icon = BarcodeIconKey.COFFEE,
                    tone = BarcodeToneKey.MINT,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 123L
                )
            )
        )
        val savedStateHandle = SavedStateHandle(
            mapOf(
                "barcodeId" to "edit-1",
                "draft_title" to "Draft Title",
                "draft_code" to "DRAFT99",
                "draft_icon" to "NOT_A_REAL_ICON",
                "draft_tone" to "NOT_A_REAL_TONE",
                "draft_loaded" to true
            )
        )
        val viewModel = CreateEditViewModel(
            savedStateHandle = savedStateHandle,
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.title).isEqualTo("Draft Title")
        assertThat(viewModel.state.value.code).isEqualTo("DRAFT99")
        assertThat(viewModel.state.value.selectedIcon).isEqualTo(KardoCardIcon.Invoice)
        assertThat(viewModel.state.value.selectedTone).isEqualTo(KardoCardTone.Yellow)
    }

    @Test
    fun `editing title and code clears only the corresponding validation error`() = runTest {
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("   "))
        viewModel.onAction(CreateEditAction.OnCodeChange("/中文"))
        viewModel.onAction(CreateEditAction.OnSaveClick)
        assertThat(viewModel.state.value.titleError).isNotNull()
        assertThat(viewModel.state.value.codeError).isNotNull()

        viewModel.onAction(CreateEditAction.OnTitleChange("Valid"))
        assertThat(viewModel.state.value.titleError).isNull()
        assertThat(viewModel.state.value.codeError).isNotNull()

        viewModel.onAction(CreateEditAction.OnCodeChange("VALID123"))
        assertThat(viewModel.state.value.codeError).isNull()
    }

    @Test
    fun `unicode and emoji title is trimmed without corrupting grapheme clusters`() = runTest {
        val repository = FakeBarcodeRepository()
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        viewModel.onAction(CreateEditAction.OnTitleChange(" ☕ 咖啡卡 👨‍👩‍👧‍👦 "))
        viewModel.onAction(CreateEditAction.OnCodeChange("MEM12345"))
        viewModel.onAction(CreateEditAction.OnSaveClick)

        assertThat(repository.currentItems.single().title).isEqualTo("☕ 咖啡卡 👨‍👩‍👧‍👦")
    }

    @Test
    fun `encoder error clears preview modules and blocks save`() = runTest {
        val repository = FakeBarcodeRepository()
        val encoder = FakeBarcodeMatrixEncoder(error = BarcodeValidationError.ENCODING_FAILED)
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = repository,
            barcodeMatrixEncoder = encoder,
            subscriptionRepository = FakeSubscriptionRepository()
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("Card"))
        viewModel.onAction(CreateEditAction.OnCodeChange("VALID123"))
        assertThat(viewModel.state.value.previewModules.toList()).isEmpty()

        viewModel.onAction(CreateEditAction.OnSaveClick)
        assertThat(viewModel.state.value.codeError).isNotNull()
        assertThat(viewModel.state.value.isSaving).isFalse()
        assertThat(repository.currentItems).isEmpty()
    }

    @Test
    fun `repository write failure on save and delete resets isSaving and emits no navigation event`() = runTest {
        val createRepo = FakeBarcodeRepository().apply {
            upsertError = DataError.Local.DISK_FULL
        }
        val createVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = createRepo,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )
        val createEvents = mutableListOf<CreateEditEvent>()
        backgroundScope.launch(testDispatcher) { createVm.events.collect { createEvents += it } }

        createVm.onAction(CreateEditAction.OnTitleChange("Card"))
        createVm.onAction(CreateEditAction.OnCodeChange("VALID123"))
        createVm.onAction(CreateEditAction.OnSaveClick)

        assertThat(createVm.state.value.isSaving).isFalse()
        assertThat(createRepo.currentItems).isEmpty()
        assertThat(createEvents).isEmpty()

        val existing = selectedItem("edit-1")
        val editRepo = FakeBarcodeRepository(listOf(existing)).apply {
            deleteError = DataError.Local.DISK_FULL
        }
        val editVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "edit-1")),
            barcodeRepository = editRepo,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )
        val editEvents = mutableListOf<CreateEditEvent>()
        backgroundScope.launch(testDispatcher) { editVm.events.collect { editEvents += it } }

        editVm.onAction(CreateEditAction.OnDeleteClick)
        editVm.onAction(CreateEditAction.OnConfirmDelete)

        assertThat(editVm.state.value.showDeleteConfirmation).isFalse()
        assertThat(editVm.state.value.isSaving).isFalse()
        assertThat(editRepo.currentItems).isEqualTo(listOf(existing))
        assertThat(editEvents).isEmpty()
    }

    @Test
    fun `edit mode missing item stops loading`() = runTest {
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "missing-id")),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )

        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `create mode ignores delete actions, dismiss hides dialog, and back click navigates back`() = runTest {
        val createVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )
        createVm.onAction(CreateEditAction.OnDeleteClick)
        assertThat(createVm.state.value.showDeleteConfirmation).isFalse()
        createVm.onAction(CreateEditAction.OnConfirmDelete)
        assertThat(createVm.state.value.isSaving).isFalse()

        createVm.onAction(CreateEditAction.OnBackClick)
        assertThat(createVm.events.first()).isEqualTo(CreateEditEvent.NavigateBack)

        val existing = selectedItem("edit-1")
        val editRepo = FakeBarcodeRepository(listOf(existing))
        val editVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "edit-1")),
            barcodeRepository = editRepo,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository()
        )
        editVm.onAction(CreateEditAction.OnDeleteClick)
        assertThat(editVm.state.value.showDeleteConfirmation).isTrue()
        editVm.onAction(CreateEditAction.OnDismissDelete)
        assertThat(editVm.state.value.showDeleteConfirmation).isFalse()
        assertThat(editRepo.currentItems).isEqualTo(listOf(existing))
    }
}
