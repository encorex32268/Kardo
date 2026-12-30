package com.lihan.kardo.feature.barcode.presentation.list

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeBackupRepository
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeImageDecoder
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeRepository
import com.lihan.kardo.feature.barcode.presentation.FakeSubscriptionRepository
import com.lihan.kardo.feature.barcode.presentation.R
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
        val viewModel = KardoListViewModel(
            repository,
            FakeSubscriptionRepository(),
            FakeBarcodeBackupRepository(),
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(1)

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "2", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(2)
    }

    @Test
    fun `navigation actions emit expected events`() = runTest {
        val viewModel = KardoListViewModel(
            FakeBarcodeRepository(),
            FakeSubscriptionRepository(),
            FakeBarcodeBackupRepository(),
            FakeBarcodeImageDecoder()
        )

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
    fun `free plan has no selection limit and allows selecting more than 5 barcodes`() = runTest {
        val repository = FakeBarcodeRepository(
            (1..6).map { i -> sampleItem(id = "$i", selected = i <= 5, index = i.toLong()) }
        )
        val viewModel = KardoListViewModel(
            repository,
            FakeSubscriptionRepository(SubscriptionPlan.FREE),
            FakeBarcodeBackupRepository(),
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(5)
        assertThat(viewModel.state.value.maxSelectedCount).isNull()
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(6)
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()
        assertThat(repository.currentItems.first { it.id == "6" }.isSelectedForWidget).isTrue()
    }

    @Test
    fun `pro plan has no limit and allows selecting more than 5 barcodes`() = runTest {
        val repository = FakeBarcodeRepository(
            (1..6).map { i -> sampleItem(id = "$i", selected = i <= 5, index = i.toLong()) }
        )
        val viewModel = KardoListViewModel(
            repository,
            FakeSubscriptionRepository(SubscriptionPlan.PRO),
            FakeBarcodeBackupRepository(),
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.maxSelectedCount).isNull()
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "6", isSelected = true))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(6)
        assertThat(viewModel.state.value.isSelectionLimitReached).isFalse()
    }

    @Test
    fun `empty state import launches SAF guards busy state and reports summary or errors`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            importResult = Result.Success(
                BarcodeImportSummary(importedCount = 3, skippedDuplicateCount = 0, skippedInvalidCount = 0)
            )
        )
        val viewModel = KardoListViewModel(
            FakeBarcodeRepository(),
            FakeSubscriptionRepository(SubscriptionPlan.FREE),
            backupRepo,
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(KardoListAction.OnImportBackupClick)
        assertThat(viewModel.state.value.isImportingBackup).isTrue()
        // Busy guard ignores duplicate trigger
        viewModel.onAction(KardoListAction.OnImportBackupClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.LaunchImportDocument)

        // Cancel clears busy state without error
        viewModel.onAction(KardoListAction.OnImportCancelled)
        assertThat(viewModel.state.value.isImportingBackup).isFalse()

        // Successful import emits summary
        viewModel.onAction(KardoListAction.OnImportBackupClick)
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.LaunchImportDocument)
        viewModel.onAction(KardoListAction.OnImportContentLoaded("""{"schemaVersion":1,"barcodes":[]}"""))
        assertThat(viewModel.state.value.isImportingBackup).isFalse()
        val successMsg = (viewModel.events.first() as KardoListEvent.ShowMessage).message as UiText.StringResource
        assertThat(successMsg.id).isEqualTo(R.string.backup_message_import_success)
        assertThat(successMsg.args.toList()).isEqualTo(listOf<Any>(3))

        // Invalid format error
        backupRepo.importResult = Result.Error(BarcodeBackupError.INVALID_FORMAT)
        viewModel.onAction(KardoListAction.OnImportContentLoaded("bad"))
        val formatErrMsg = (viewModel.events.first() as KardoListEvent.ShowMessage).message as UiText.StringResource
        assertThat(formatErrMsg.id).isEqualTo(R.string.backup_error_invalid_format)

        // IO error
        viewModel.onAction(KardoListAction.OnImportIoError(BarcodeBackupError.IO_ERROR))
        val ioErrMsg = (viewModel.events.first() as KardoListEvent.ShowMessage).message as UiText.StringResource
        assertThat(ioErrMsg.id).isEqualTo(R.string.backup_error_io)
    }

    @Test
    fun `unselecting a selected barcode decrements selectedCount and persists false`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                sampleItem(id = "1", selected = true, index = 1L),
                sampleItem(id = "2", selected = true, index = 2L)
            )
        )
        val viewModel = KardoListViewModel(
            repository,
            FakeSubscriptionRepository(SubscriptionPlan.FREE),
            FakeBarcodeBackupRepository(),
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.selectedCount).isEqualTo(2)

        viewModel.onAction(KardoListAction.OnToggleSelected(id = "2", isSelected = false))
        assertThat(viewModel.state.value.selectedCount).isEqualTo(1)
        assertThat(repository.currentItems.first { it.id == "2" }.isSelectedForWidget).isFalse()
    }

    @Test
    fun `import unsupported version and all-skipped summary clear busy state and emit expected messages`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            importResult = Result.Error(BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION)
        )
        val viewModel = KardoListViewModel(
            FakeBarcodeRepository(),
            FakeSubscriptionRepository(SubscriptionPlan.FREE),
            backupRepo,
            FakeBarcodeImageDecoder()
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(KardoListAction.OnImportBackupClick)
        assertThat(viewModel.state.value.isImportingBackup).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.LaunchImportDocument)

        viewModel.onAction(KardoListAction.OnImportContentLoaded("""{"schemaVersion":99,"barcodes":[]}"""))
        assertThat(viewModel.state.value.isImportingBackup).isFalse()
        val versionErrMsg = (viewModel.events.first() as KardoListEvent.ShowMessage).message as UiText.StringResource
        assertThat(versionErrMsg.id).isEqualTo(R.string.backup_error_unsupported_version)

        backupRepo.importResult = Result.Success(
            BarcodeImportSummary(importedCount = 0, skippedDuplicateCount = 1, skippedInvalidCount = 2)
        )
        viewModel.onAction(KardoListAction.OnImportBackupClick)
        assertThat(viewModel.state.value.isImportingBackup).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(KardoListEvent.LaunchImportDocument)

        viewModel.onAction(KardoListAction.OnImportContentLoaded("""{"schemaVersion":1,"barcodes":[]}"""))
        assertThat(viewModel.state.value.isImportingBackup).isFalse()
        val noneMsg = (viewModel.events.first() as KardoListEvent.ShowMessage).message as UiText.StringResource
        assertThat(noneMsg.id).isEqualTo(R.string.backup_message_import_none)
        assertThat(noneMsg.args.toList()).isEqualTo(listOf<Any>(1, 2))
    }

    @Test
    fun `quick camera scan and image import navigate to create with prefill without blocking duplicates`() = runTest {
        val existing = BarcodeItem(
            id = "dup-1",
            title = "Existing",
            code = "4710088431233",
            icon = BarcodeIconKey.STORE,
            tone = BarcodeToneKey.YELLOW,
            isSelectedForWidget = true,
            createdAtEpochMillis = 100L
        )
        val decoder = FakeBarcodeImageDecoder()
        val viewModel = KardoListViewModel(
            FakeBarcodeRepository(listOf(existing)),
            FakeSubscriptionRepository(SubscriptionPlan.FREE),
            FakeBarcodeBackupRepository(),
            decoder
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        // Camera scan with duplicate code still navigates to create with explicit format
        viewModel.onAction(
            KardoListAction.OnCameraScanResult(
                ScannedBarcodeCandidate("4710088431233", BarcodeFormat.CODE_128)
            )
        )
        assertThat(viewModel.events.first()).isEqualTo(
            KardoListEvent.NavigateToCreateWithPrefill("4710088431233", "CODE_128")
        )

        // Single image decode navigates directly
        decoder.result = Result.Success(
            listOf(ScannedBarcodeCandidate("/ab12cd", BarcodeFormat.CODE_39))
        )
        viewModel.onAction(KardoListAction.OnImagePicked("content://img/1"))
        assertThat(viewModel.state.value.isDecodingImage).isFalse()
        assertThat(viewModel.events.first()).isEqualTo(
            KardoListEvent.NavigateToCreateWithPrefill("/AB12CD", "CODE_39")
        )

        // Multi-candidate opens sheet and selection navigates
        val candidates = listOf(
            ScannedBarcodeCandidate("/7K9P2M8", BarcodeFormat.CODE_39),
            ScannedBarcodeCandidate("4710088431233", BarcodeFormat.EAN_13)
        )
        decoder.result = Result.Success(candidates)
        viewModel.onAction(KardoListAction.OnImagePicked("content://img/2"))
        assertThat(viewModel.state.value.showCandidatePickerSheet).isTrue()
        assertThat(viewModel.state.value.detectedCandidates).isEqualTo(candidates)

        viewModel.onAction(KardoListAction.OnSelectScannedCandidate(candidates[1]))
        assertThat(viewModel.state.value.showCandidatePickerSheet).isFalse()
        assertThat(viewModel.events.first()).isEqualTo(
            KardoListEvent.NavigateToCreateWithPrefill("4710088431233", "EAN_13")
        )

        // Empty / error emit ShowMessage
        decoder.result = Result.Error(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND)
        viewModel.onAction(KardoListAction.OnImagePicked("content://img/3"))
        assertThat(viewModel.events.first() is KardoListEvent.ShowMessage).isTrue()

        viewModel.onAction(KardoListAction.OnCameraScanError(BarcodeScanError.SCANNER_UNAVAILABLE))
        assertThat(viewModel.events.first() is KardoListEvent.ShowMessage).isTrue()
    }
}
