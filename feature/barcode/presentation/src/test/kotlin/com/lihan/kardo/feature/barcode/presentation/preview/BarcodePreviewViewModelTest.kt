package com.lihan.kardo.feature.barcode.presentation.preview

import androidx.lifecycle.SavedStateHandle
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEmpty
import assertk.assertions.isTrue
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.domain.DataError
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeValidationError
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BarcodePreviewViewModelTest {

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
    fun `loads carrier and member barcodes and encodes modules`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                BarcodeItem(
                    id = "carrier-1",
                    title = "手機條碼",
                    code = "/7K9P2M8",
                    icon = BarcodeIconKey.INVOICE,
                    tone = BarcodeToneKey.CORAL,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 100L
                ),
                BarcodeItem(
                    id = "member-1",
                    title = "7-ELEVEN",
                    code = "OP98210473",
                    icon = BarcodeIconKey.SEVEN_ELEVEN,
                    tone = BarcodeToneKey.YELLOW,
                    isSelectedForWidget = false,
                    createdAtEpochMillis = 200L
                )
            )
        )

        val carrierVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "carrier-1")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(carrierVm.state.value.isLoading).isFalse()
        assertThat(carrierVm.state.value.isNotFound).isFalse()
        assertThat(carrierVm.state.value.title).isEqualTo("手機條碼")
        assertThat(carrierVm.state.value.code).isEqualTo("/7K9P2M8")
        assertThat(carrierVm.state.value.barcodeModules.toList()).isNotEmpty()

        val memberVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "member-1")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(memberVm.state.value.isLoading).isFalse()
        assertThat(memberVm.state.value.isNotFound).isFalse()
        assertThat(memberVm.state.value.title).isEqualTo("7-ELEVEN")
        assertThat(memberVm.state.value.code).isEqualTo("OP98210473")
        assertThat(memberVm.state.value.barcodeModules.toList()).isNotEmpty()
    }

    @Test
    fun `missing or blank barcodeId sets isNotFound true`() = runTest {
        val repository = FakeBarcodeRepository()

        val missingVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "does-not-exist")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(missingVm.state.value.isLoading).isFalse()
        assertThat(missingVm.state.value.isNotFound).isTrue()

        val blankVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "  ")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(blankVm.state.value.isLoading).isFalse()
        assertThat(blankVm.state.value.isNotFound).isTrue()
    }

    @Test
    fun `back click emits NavigateBack event`() = runTest {
        val viewModel = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "1")),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )

        viewModel.onAction(BarcodePreviewAction.OnBackClick)
        assertThat(viewModel.events.first()).isEqualTo(BarcodePreviewEvent.NavigateBack)
    }

    @Test
    fun `null barcodeId and repository read error both set isNotFound true`() = runTest {
        val emptyHandleVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(),
            barcodeRepository = FakeBarcodeRepository(),
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(emptyHandleVm.state.value.isLoading).isFalse()
        assertThat(emptyHandleVm.state.value.isNotFound).isTrue()

        val failingRepo = FakeBarcodeRepository(
            listOf(
                BarcodeItem(
                    id = "1",
                    title = "Card",
                    code = "OP98210473",
                    icon = BarcodeIconKey.INVOICE,
                    tone = BarcodeToneKey.YELLOW,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 100L
                )
            )
        ).apply {
            getByIdError = DataError.Local.UNKNOWN
        }
        val readErrorVm = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "1")),
            barcodeRepository = failingRepo,
            barcodeMatrixEncoder = ZxingBarcodeMatrixEncoder()
        )
        assertThat(readErrorVm.state.value.isLoading).isFalse()
        assertThat(readErrorVm.state.value.isNotFound).isTrue()
    }

    @Test
    fun `encoder error preserves emoji metadata icon and tone while yielding empty modules`() = runTest {
        val repository = FakeBarcodeRepository(
            listOf(
                BarcodeItem(
                    id = "emoji-1",
                    title = "🎟️ 會員卡",
                    code = "OP98210473",
                    icon = BarcodeIconKey.COFFEE,
                    tone = BarcodeToneKey.MINT,
                    isSelectedForWidget = true,
                    createdAtEpochMillis = 100L
                )
            )
        )
        val viewModel = BarcodePreviewViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BarcodePreviewViewModel.KEY_BARCODE_ID to "emoji-1")),
            barcodeRepository = repository,
            barcodeMatrixEncoder = FakeBarcodeMatrixEncoder(error = BarcodeValidationError.ENCODING_FAILED)
        )

        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.isNotFound).isFalse()
        assertThat(viewModel.state.value.title).isEqualTo("🎟️ 會員卡")
        assertThat(viewModel.state.value.icon).isEqualTo(KardoCardIcon.Coffee)
        assertThat(viewModel.state.value.tone).isEqualTo(KardoCardTone.Mint)
        assertThat(viewModel.state.value.barcodeModules.toList()).isEmpty()
    }
}
