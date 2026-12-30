package com.lihan.kardo.feature.barcode.presentation.createedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SubscriptionRepository
import com.lihan.kardo.core.domain.onSuccess
import com.lihan.kardo.feature.barcode.domain.BarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.BarcodeRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeTypeDetector
import com.lihan.kardo.feature.barcode.domain.BarcodeValidator
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardIcon
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardTone
import com.lihan.kardo.feature.barcode.presentation.mapper.toDomainKey
import com.lihan.kardo.feature.barcode.presentation.mapper.toUiText
import com.lihan.kardo.feature.barcode.presentation.scanner.BarcodeImageDecoder
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class CreateEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val barcodeRepository: BarcodeRepository,
    private val barcodeMatrixEncoder: BarcodeMatrixEncoder,
    private val subscriptionRepository: SubscriptionRepository,
    private val barcodeImageDecoder: BarcodeImageDecoder
) : ViewModel() {

    private val barcodeId: String? = savedStateHandle.get<String>(KEY_BARCODE_ID)
    private var existingCreatedAt: Long? = null
    private var existingSelectedForWidget: Boolean = true

    private val _state = MutableStateFlow(
        CreateEditState(
            barcodeId = barcodeId,
            title = savedStateHandle.get<String>(KEY_TITLE).orEmpty(),
            code = savedStateHandle.get<String>(KEY_CODE).orEmpty(),
            selectedIcon = savedStateHandle.get<String>(KEY_ICON)?.let { name ->
                KardoCardIcon.entries.firstOrNull { it.name == name }
            } ?: KardoCardIcon.Invoice,
            selectedTone = savedStateHandle.get<String>(KEY_TONE)?.let { name ->
                KardoCardTone.entries.firstOrNull { it.name == name }
            } ?: KardoCardTone.Yellow,
            explicitFormat = parseFormat(savedStateHandle.get<String>(KEY_EXPLICIT_FORMAT)),
            isLoading = barcodeId != null && !savedStateHandle.contains(KEY_LOADED)
        )
    )
    val state = _state.asStateFlow()

    private val _events = Channel<CreateEditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (barcodeId != null && !savedStateHandle.contains(KEY_LOADED)) {
            loadExistingBarcode(barcodeId)
        } else if (barcodeId == null && !savedStateHandle.contains(KEY_LOADED)) {
            val prefilledCode = savedStateHandle.get<String>(KEY_PREFILLED_CODE)
            if (prefilledCode != null) {
                val prefilledFormat = parseFormat(savedStateHandle.get<String>(KEY_PREFILLED_FORMAT_KEY))
                val normalized = normalizeScannedCode(prefilledCode, prefilledFormat)
                savedStateHandle[KEY_LOADED] = true
                savedStateHandle[KEY_CODE] = normalized
                savedStateHandle[KEY_EXPLICIT_FORMAT] = prefilledFormat?.name
                _state.update {
                    it.copy(
                        code = normalized,
                        explicitFormat = prefilledFormat
                    )
                }
                refreshPreview(normalized, prefilledFormat)
            } else {
                refreshPreview(_state.value.code, _state.value.explicitFormat)
            }
        } else {
            refreshPreview(_state.value.code, _state.value.explicitFormat)
        }
    }

    private fun loadExistingBarcode(id: String) {
        viewModelScope.launch {
            barcodeRepository.getBarcodeById(id).onSuccess { item ->
                existingCreatedAt = item.createdAtEpochMillis
                existingSelectedForWidget = item.isSelectedForWidget
                savedStateHandle[KEY_LOADED] = true
                savedStateHandle[KEY_TITLE] = item.title
                savedStateHandle[KEY_CODE] = item.code
                savedStateHandle[KEY_EXPLICIT_FORMAT] = item.explicitFormat?.name
                val cardIcon = item.icon.toCardIcon()
                val cardTone = item.tone.toCardTone()
                savedStateHandle[KEY_ICON] = cardIcon.name
                savedStateHandle[KEY_TONE] = cardTone.name

                _state.update {
                    it.copy(
                        title = item.title,
                        code = item.code,
                        selectedIcon = cardIcon,
                        selectedTone = cardTone,
                        explicitFormat = item.explicitFormat,
                        isLoading = false
                    )
                }
                refreshPreview(item.code, item.explicitFormat)
            }
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun onAction(action: CreateEditAction) {
        when (action) {
            is CreateEditAction.OnTitleChange -> {
                savedStateHandle[KEY_TITLE] = action.title
                _state.update { it.copy(title = action.title, titleError = null) }
            }

            is CreateEditAction.OnCodeChange -> {
                savedStateHandle[KEY_CODE] = action.code
                savedStateHandle[KEY_EXPLICIT_FORMAT] = null
                _state.update {
                    it.copy(
                        code = action.code,
                        explicitFormat = null,
                        codeError = null
                    )
                }
                refreshPreview(action.code, null)
            }

            is CreateEditAction.OnIconSelect -> {
                savedStateHandle[KEY_ICON] = action.icon.name
                _state.update {
                    it.copy(
                        selectedIcon = action.icon,
                        showIconPickerSheet = false
                    )
                }
            }

            CreateEditAction.OnOpenIconPicker -> {
                _state.update { it.copy(showIconPickerSheet = true) }
            }

            CreateEditAction.OnDismissIconPicker -> {
                _state.update { it.copy(showIconPickerSheet = false) }
            }

            is CreateEditAction.OnToneSelect -> {
                savedStateHandle[KEY_TONE] = action.tone.name
                _state.update { it.copy(selectedTone = action.tone) }
            }

            is CreateEditAction.OnCameraScanResult -> {
                handleScannedCandidate(action.candidate)
            }

            is CreateEditAction.OnCameraScanError -> {
                viewModelScope.launch {
                    _events.send(CreateEditEvent.ShowMessage(action.error.toUiText()))
                }
            }

            is CreateEditAction.OnImagePicked -> {
                decodePickedImage(action.uriString)
            }

            is CreateEditAction.OnSelectScannedCandidate -> {
                _state.update {
                    it.copy(
                        detectedCandidates = emptyList(),
                        showCandidatePickerSheet = false
                    )
                }
                handleScannedCandidate(action.candidate)
            }

            CreateEditAction.OnDismissCandidatePicker -> {
                _state.update {
                    it.copy(
                        detectedCandidates = emptyList(),
                        showCandidatePickerSheet = false
                    )
                }
            }

            CreateEditAction.OnConfirmOverwrite -> {
                val pending = _state.value.pendingOverwriteCandidate ?: return
                _state.update { it.copy(pendingOverwriteCandidate = null) }
                applyScannedCandidate(pending)
            }

            CreateEditAction.OnDismissOverwrite -> {
                _state.update { it.copy(pendingOverwriteCandidate = null) }
            }

            CreateEditAction.OnSaveClick -> saveBarcode()
            CreateEditAction.OnDeleteClick -> {
                if (_state.value.isEditMode) {
                    _state.update { it.copy(showDeleteConfirmation = true) }
                }
            }

            CreateEditAction.OnDismissDelete -> {
                _state.update { it.copy(showDeleteConfirmation = false) }
            }

            CreateEditAction.OnConfirmDelete -> deleteBarcode()
            CreateEditAction.OnBackClick -> {
                viewModelScope.launch {
                    _events.send(CreateEditEvent.NavigateBack)
                }
            }
        }
    }

    private fun decodePickedImage(uriString: String) {
        if (_state.value.isDecodingImage) return
        _state.update { it.copy(isDecodingImage = true) }
        viewModelScope.launch {
            val result = barcodeImageDecoder.decode(uriString)
            _state.update { it.copy(isDecodingImage = false) }
            when (result) {
                is Result.Success -> {
                    when (result.data.size) {
                        0 -> _events.send(
                            CreateEditEvent.ShowMessage(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND.toUiText())
                        )

                        1 -> handleScannedCandidate(result.data.first())
                        else -> _state.update {
                            it.copy(
                                detectedCandidates = result.data,
                                showCandidatePickerSheet = true
                            )
                        }
                    }
                }

                is Result.Error -> {
                    _events.send(CreateEditEvent.ShowMessage(result.error.toUiText()))
                }
            }
        }
    }

    private fun handleScannedCandidate(candidate: ScannedBarcodeCandidate) {
        val validationError = BarcodeValidator.validateCode(candidate.rawValue, candidate.format)
        if (validationError != null) {
            viewModelScope.launch {
                _events.send(CreateEditEvent.ShowMessage(validationError.toUiText()))
            }
            return
        }

        val normalizedCode = normalizeScannedCode(candidate.rawValue, candidate.format)
        val normalizedCandidate = candidate.copy(rawValue = normalizedCode)
        val current = _state.value

        if (current.code.isNotBlank()) {
            val currentEffectiveFormat = current.explicitFormat
                ?: BarcodeTypeDetector.detectFormat(current.code)
            val isIdentical = normalizedCode == current.code.trim() &&
                normalizedCandidate.format == currentEffectiveFormat
            if (isIdentical) {
                applyScannedCandidate(normalizedCandidate)
            } else {
                _state.update { it.copy(pendingOverwriteCandidate = normalizedCandidate) }
            }
        } else {
            applyScannedCandidate(normalizedCandidate)
        }
    }

    private fun applyScannedCandidate(candidate: ScannedBarcodeCandidate) {
        savedStateHandle[KEY_CODE] = candidate.rawValue
        savedStateHandle[KEY_EXPLICIT_FORMAT] = candidate.format.name
        _state.update {
            it.copy(
                code = candidate.rawValue,
                explicitFormat = candidate.format,
                codeError = null
            )
        }
        refreshPreview(candidate.rawValue, candidate.format)
    }

    private fun refreshPreview(rawCode: String, explicitFormat: BarcodeFormat?) {
        val trimmed = rawCode.trim()
        val codeToEncode = trimmed.ifEmpty { DEFAULT_PREVIEW_CODE }
        val encodeFormat = explicitFormat ?: BarcodeTypeDetector.detectFormat(codeToEncode)
        val modules = when (val encoded = barcodeMatrixEncoder.encode(codeToEncode, encodeFormat)) {
            is Result.Success -> encoded.data
            is Result.Error -> BooleanArray(0)
        }
        val detectedFormat = explicitFormat ?: if (trimmed.isEmpty()) {
            BarcodeFormat.CODE_128
        } else {
            BarcodeTypeDetector.detectFormat(trimmed)
        }
        _state.update {
            it.copy(
                detectedFormat = detectedFormat,
                previewModules = modules
            )
        }
    }

    private fun saveBarcode() {
        val current = _state.value
        if (current.isSaving) return

        val titleError = BarcodeValidator.validateTitle(current.title)
        val codeError = BarcodeValidator.validateCode(current.code, current.explicitFormat)
        if (titleError != null || codeError != null) {
            _state.update {
                it.copy(
                    titleError = titleError?.toUiText(),
                    codeError = codeError?.toUiText()
                )
            }
            return
        }

        val normalizedCode = BarcodeTypeDetector.normalizeCode(current.code)
        val effectiveFormat = current.explicitFormat ?: BarcodeTypeDetector.detectFormat(normalizedCode)
        val encodeResult = barcodeMatrixEncoder.encode(normalizedCode, effectiveFormat)
        if (encodeResult is Result.Error) {
            _state.update { it.copy(codeError = encodeResult.error.toUiText()) }
            return
        }

        _state.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val isSelectedForWidget = if (current.isEditMode) {
                existingSelectedForWidget
            } else {
                val plan = subscriptionRepository.observePlan().first()
                val selectedCount = barcodeRepository.observeSelectedBarcodes().first().size
                plan.canSelectMore(selectedCount)
            }
            val item = BarcodeItem(
                id = current.barcodeId ?: UUID.randomUUID().toString(),
                title = current.title.trim(),
                code = normalizedCode,
                icon = current.selectedIcon.toDomainKey(),
                tone = current.selectedTone.toDomainKey(),
                isSelectedForWidget = isSelectedForWidget,
                createdAtEpochMillis = existingCreatedAt ?: System.currentTimeMillis(),
                explicitFormat = current.explicitFormat
            )
            barcodeRepository.upsertBarcode(item)
                .onSuccess {
                    _events.send(CreateEditEvent.NavigateBack)
                }
            _state.update { it.copy(isSaving = false) }
        }
    }

    private fun deleteBarcode() {
        val id = _state.value.barcodeId ?: return
        _state.update { it.copy(showDeleteConfirmation = false, isSaving = true) }
        viewModelScope.launch {
            barcodeRepository.deleteBarcode(id)
                .onSuccess {
                    _events.send(CreateEditEvent.NavigateBack)
                }
            _state.update { it.copy(isSaving = false) }
        }
    }

    private fun normalizeScannedCode(rawCode: String, format: BarcodeFormat?): String {
        val trimmed = rawCode.trim()
        return if (format == BarcodeFormat.CODE_39) {
            trimmed.uppercase()
        } else {
            trimmed
        }
    }

    private fun parseFormat(key: String?): BarcodeFormat? {
        return key?.let { value -> BarcodeFormat.entries.firstOrNull { it.name == value } }
    }

    private companion object {
        const val KEY_BARCODE_ID = "barcodeId"
        const val KEY_PREFILLED_CODE = "prefilledCode"
        const val KEY_PREFILLED_FORMAT_KEY = "prefilledFormatKey"
        const val KEY_TITLE = "draft_title"
        const val KEY_CODE = "draft_code"
        const val KEY_ICON = "draft_icon"
        const val KEY_TONE = "draft_tone"
        const val KEY_EXPLICIT_FORMAT = "draft_explicit_format"
        const val KEY_LOADED = "draft_loaded"
        const val DEFAULT_PREVIEW_CODE = "/KARDO01"
    }
}
