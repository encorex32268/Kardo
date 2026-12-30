package com.lihan.kardo.feature.barcode.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SubscriptionRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeBackupRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeValidator
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.backup.BarcodeBackupUiMessageMapper
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardIcon
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardTone
import com.lihan.kardo.feature.barcode.presentation.mapper.toUiText
import com.lihan.kardo.feature.barcode.presentation.scanner.BarcodeImageDecoder
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KardoListViewModel(
    private val barcodeRepository: BarcodeRepository,
    subscriptionRepository: SubscriptionRepository,
    private val barcodeBackupRepository: BarcodeBackupRepository,
    private val barcodeImageDecoder: BarcodeImageDecoder
) : ViewModel() {

    private val isImportingBackup = MutableStateFlow(false)
    private val isDecodingImage = MutableStateFlow(false)
    private val detectedCandidates = MutableStateFlow<List<ScannedBarcodeCandidate>>(emptyList())
    private val showCandidatePickerSheet = MutableStateFlow(false)
    private val _events = Channel<KardoListEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state = combine(
        barcodeRepository.observeAllBarcodes(),
        subscriptionRepository.observePlan(),
        isImportingBackup,
        isDecodingImage,
        combine(detectedCandidates, showCandidatePickerSheet) { candidates, showSheet ->
            candidates to showSheet
        }
    ) { items, _, isImporting, isDecoding, sheetState ->
        KardoListState(
            items = items.map { item ->
                KardoListItemUi(
                    id = item.id,
                    title = item.title,
                    code = item.code,
                    icon = item.icon.toCardIcon(),
                    tone = item.tone.toCardTone(),
                    isSelectedForWidget = item.isSelectedForWidget
                )
            },
            maxSelectedCount = null,
            isLoading = false,
            isImportingBackup = isImporting,
            isDecodingImage = isDecoding,
            detectedCandidates = sheetState.first,
            showCandidatePickerSheet = sheetState.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KardoListState()
    )

    fun onAction(action: KardoListAction) {
        when (action) {
            is KardoListAction.OnToggleSelected -> {
                viewModelScope.launch {
                    barcodeRepository.setSelectedForWidget(
                        id = action.id,
                        isSelected = action.isSelected
                    )
                }
            }

            is KardoListAction.OnItemClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateToEdit(action.id))
                }
            }

            KardoListAction.OnAddClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateToCreate)
                }
            }

            KardoListAction.OnBackClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateBack)
                }
            }

            KardoListAction.OnImportBackupClick -> {
                if (isImportingBackup.value) return
                isImportingBackup.value = true
                viewModelScope.launch {
                    _events.send(KardoListEvent.LaunchImportDocument)
                }
            }

            is KardoListAction.OnImportContentLoaded -> {
                viewModelScope.launch {
                    val message = when (val result = barcodeBackupRepository.importBarcodes(action.rawJson)) {
                        is Result.Success -> BarcodeBackupUiMessageMapper.formatImportSummary(result.data)
                        is Result.Error -> BarcodeBackupUiMessageMapper.formatError(result.error)
                    }
                    isImportingBackup.value = false
                    _events.send(KardoListEvent.ShowMessage(message))
                }
            }

            KardoListAction.OnImportCancelled -> {
                isImportingBackup.value = false
            }

            is KardoListAction.OnImportIoError -> {
                isImportingBackup.value = false
                viewModelScope.launch {
                    _events.send(
                        KardoListEvent.ShowMessage(
                            BarcodeBackupUiMessageMapper.formatError(action.error)
                        )
                    )
                }
            }

            is KardoListAction.OnCameraScanResult -> {
                navigateWithScannedCandidate(action.candidate)
            }

            is KardoListAction.OnCameraScanError -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.ShowMessage(action.error.toUiText()))
                }
            }

            is KardoListAction.OnImagePicked -> {
                decodePickedImage(action.uriString)
            }

            is KardoListAction.OnSelectScannedCandidate -> {
                detectedCandidates.value = emptyList()
                showCandidatePickerSheet.value = false
                navigateWithScannedCandidate(action.candidate)
            }

            KardoListAction.OnDismissCandidatePicker -> {
                detectedCandidates.value = emptyList()
                showCandidatePickerSheet.value = false
            }
        }
    }

    private fun decodePickedImage(uriString: String) {
        if (isDecodingImage.value) return
        isDecodingImage.value = true
        viewModelScope.launch {
            val result = barcodeImageDecoder.decode(uriString)
            isDecodingImage.value = false
            when (result) {
                is Result.Success -> {
                    when (result.data.size) {
                        0 -> _events.send(
                            KardoListEvent.ShowMessage(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND.toUiText())
                        )

                        1 -> navigateWithScannedCandidate(result.data.first())
                        else -> {
                            detectedCandidates.value = result.data
                            showCandidatePickerSheet.value = true
                        }
                    }
                }

                is Result.Error -> {
                    _events.send(KardoListEvent.ShowMessage(result.error.toUiText()))
                }
            }
        }
    }

    private fun navigateWithScannedCandidate(candidate: ScannedBarcodeCandidate) {
        val validationError = BarcodeValidator.validateCode(candidate.rawValue, candidate.format)
        if (validationError != null) {
            viewModelScope.launch {
                _events.send(KardoListEvent.ShowMessage(validationError.toUiText()))
            }
            return
        }
        val trimmed = candidate.rawValue.trim()
        val normalized = if (candidate.format == BarcodeFormat.CODE_39) {
            trimmed.uppercase()
        } else {
            trimmed
        }
        viewModelScope.launch {
            _events.send(
                KardoListEvent.NavigateToCreateWithPrefill(
                    code = normalized,
                    formatKey = candidate.format.name
                )
            )
        }
    }
}
