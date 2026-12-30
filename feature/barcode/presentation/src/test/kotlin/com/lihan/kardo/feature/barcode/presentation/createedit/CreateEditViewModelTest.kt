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
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeValidationError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeImageDecoder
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )
        editSelectedVm.onAction(CreateEditAction.OnTitleChange("Updated 5"))
        editSelectedVm.onAction(CreateEditAction.OnSaveClick)
        assertThat(repository.currentItems.first { it.id == "5" }.isSelectedForWidget).isTrue()

        val editUnselectedVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf("barcodeId" to "6")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.FREE),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(SubscriptionPlan.PRO),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )

        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `create mode ignores delete actions, dismiss hides dialog, and back click navigates back`() = runTest {
        val createVm = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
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
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )
        editVm.onAction(CreateEditAction.OnDeleteClick)
        assertThat(editVm.state.value.showDeleteConfirmation).isTrue()
        editVm.onAction(CreateEditAction.OnDismissDelete)
        assertThat(editVm.state.value.showDeleteConfirmation).isFalse()
        assertThat(editRepo.currentItems).isEqualTo(listOf(existing))
    }

    @Test
    fun `camera scan locks 13-digit CODE_128 and manual edit clears explicitFormat`() = runTest {
        val repository = FakeBarcodeRepository()
        val savedStateHandle = SavedStateHandle()
        val viewModel = CreateEditViewModel(
            savedStateHandle = savedStateHandle,
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )

        viewModel.onAction(
            CreateEditAction.OnCameraScanResult(
                ScannedBarcodeCandidate("4710088431233", BarcodeFormat.CODE_128)
            )
        )

        assertThat(viewModel.state.value.code).isEqualTo("4710088431233")
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(viewModel.state.value.detectedFormat).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(savedStateHandle.get<String>("draft_explicit_format")).isEqualTo("CODE_128")

        viewModel.onAction(CreateEditAction.OnTitleChange("Locked Card"))
        viewModel.onAction(CreateEditAction.OnSaveClick)
        assertThat(repository.currentItems.single().explicitFormat).isEqualTo(BarcodeFormat.CODE_128)

        viewModel.onAction(CreateEditAction.OnCodeChange("4710088431233"))
        assertThat(viewModel.state.value.explicitFormat).isNull()
        assertThat(viewModel.state.value.detectedFormat).isEqualTo(BarcodeFormat.EAN_13)
        assertThat(savedStateHandle.get<String>("draft_explicit_format")).isNull()
    }

    @Test
    fun `non-empty code triggers overwrite confirmation only when differing, and preserves title and icon`() = runTest {
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )

        viewModel.onAction(CreateEditAction.OnTitleChange("My Card"))
        viewModel.onAction(CreateEditAction.OnIconSelect(KardoCardIcon.Coffee))
        viewModel.onAction(CreateEditAction.OnToneSelect(KardoCardTone.Mint))
        viewModel.onAction(CreateEditAction.OnCodeChange("4710088431233"))

        // Same code and same effective format -> skips confirmation
        viewModel.onAction(
            CreateEditAction.OnCameraScanResult(
                ScannedBarcodeCandidate("4710088431233", BarcodeFormat.EAN_13)
            )
        )
        assertThat(viewModel.state.value.pendingOverwriteCandidate).isNull()
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.EAN_13)

        // Same code but different format -> asks confirmation
        val differentFormat = ScannedBarcodeCandidate("4710088431233", BarcodeFormat.CODE_128)
        viewModel.onAction(CreateEditAction.OnCameraScanResult(differentFormat))
        assertThat(viewModel.state.value.pendingOverwriteCandidate).isEqualTo(differentFormat)
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.EAN_13)

        // Dismiss keeps original
        viewModel.onAction(CreateEditAction.OnDismissOverwrite)
        assertThat(viewModel.state.value.pendingOverwriteCandidate).isNull()
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.EAN_13)

        // Confirm applies only code & explicitFormat
        val newCandidate = ScannedBarcodeCandidate("/ab12cd", BarcodeFormat.CODE_39)
        viewModel.onAction(CreateEditAction.OnCameraScanResult(newCandidate))
        assertThat(viewModel.state.value.pendingOverwriteCandidate?.rawValue).isEqualTo("/AB12CD")
        viewModel.onAction(CreateEditAction.OnConfirmOverwrite)
        assertThat(viewModel.state.value.code).isEqualTo("/AB12CD")
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.CODE_39)
        assertThat(viewModel.state.value.title).isEqualTo("My Card")
        assertThat(viewModel.state.value.selectedIcon).isEqualTo(KardoCardIcon.Coffee)
        assertThat(viewModel.state.value.selectedTone).isEqualTo(KardoCardTone.Mint)
    }

    @Test
    fun `image decoding handles single candidate, multi candidates, empty, and error`() = runTest {
        val decoder = FakeBarcodeImageDecoder()
        val viewModel = CreateEditViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = decoder
        )

        // Single candidate applies directly when field empty
        decoder.result = Result.Success(
            listOf(ScannedBarcodeCandidate("4710088431233", BarcodeFormat.EAN_13))
        )
        viewModel.onAction(CreateEditAction.OnImagePicked("content://img/1"))
        assertThat(viewModel.state.value.isDecodingImage).isFalse()
        assertThat(viewModel.state.value.code).isEqualTo("4710088431233")
        assertThat(viewModel.state.value.explicitFormat).isEqualTo(BarcodeFormat.EAN_13)

        // Multiple candidates open picker sheet
        val multi = listOf(
            ScannedBarcodeCandidate("/7K9P2M8", BarcodeFormat.CODE_39),
            ScannedBarcodeCandidate("OP98210473", BarcodeFormat.CODE_128)
        )
        decoder.result = Result.Success(multi)
        viewModel.onAction(CreateEditAction.OnImagePicked("content://img/2"))
        assertThat(viewModel.state.value.showCandidatePickerSheet).isTrue()
        assertThat(viewModel.state.value.detectedCandidates).isEqualTo(multi)

        viewModel.onAction(CreateEditAction.OnSelectScannedCandidate(multi[1]))
        assertThat(viewModel.state.value.showCandidatePickerSheet).isFalse()
        assertThat(viewModel.state.value.pendingOverwriteCandidate).isEqualTo(multi[1])
        viewModel.onAction(CreateEditAction.OnDismissOverwrite)

        // Empty list emits ShowMessage
        decoder.result = Result.Success(emptyList())
        viewModel.onAction(CreateEditAction.OnImagePicked("content://img/3"))
        assertThat(viewModel.events.first() is CreateEditEvent.ShowMessage).isTrue()

        // Decode error emits ShowMessage
        decoder.result = Result.Error(BarcodeScanError.IMAGE_DECODE_FAILED)
        viewModel.onAction(CreateEditAction.OnImagePicked("content://img/4"))
        assertThat(viewModel.events.first() is CreateEditEvent.ShowMessage).isTrue()
    }

    @Test
    fun `prefill route args and process death restore explicitFormat`() = runTest {
        val prefillHandle = SavedStateHandle(
            mapOf(
                "prefilledCode" to "4710088431233",
                "prefilledFormatKey" to "CODE_128"
            )
        )
        val prefillVm = CreateEditViewModel(
            savedStateHandle = prefillHandle,
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )
        assertThat(prefillVm.state.value.code).isEqualTo("4710088431233")
        assertThat(prefillVm.state.value.explicitFormat).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(prefillVm.state.value.detectedFormat).isEqualTo(BarcodeFormat.CODE_128)
        assertThat(prefillHandle.get<Boolean>("draft_loaded")).isEqualTo(true)

        // Recreate with saved state handle after process death keeps draft_explicit_format
        val recreatedVm = CreateEditViewModel(
            savedStateHandle = prefillHandle,
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder(),
            subscriptionRepository = FakeSubscriptionRepository(),
            barcodeImageDecoder = FakeBarcodeImageDecoder()
        )
        assertThat(recreatedVm.state.value.explicitFormat).isEqualTo(BarcodeFormat.CODE_128)
    }
}
