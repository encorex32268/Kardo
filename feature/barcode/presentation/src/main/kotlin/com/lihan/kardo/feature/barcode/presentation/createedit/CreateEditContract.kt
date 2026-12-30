package com.lihan.kardo.feature.barcode.presentation.createedit

import androidx.compose.runtime.Immutable
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate

@Immutable
data class CreateEditState(
    val barcodeId: String? = null,
    val title: String = "",
    val code: String = "",
    val selectedIcon: KardoCardIcon = KardoCardIcon.Invoice,
    val selectedTone: KardoCardTone = KardoCardTone.Yellow,
    val detectedFormat: BarcodeFormat = BarcodeFormat.CODE_128,
    val explicitFormat: BarcodeFormat? = null,
    val previewModules: BooleanArray = BooleanArray(0),
    val titleError: UiText? = null,
    val codeError: UiText? = null,
    val showDeleteConfirmation: Boolean = false,
    val showIconPickerSheet: Boolean = false,
    val isDecodingImage: Boolean = false,
    val detectedCandidates: List<ScannedBarcodeCandidate> = emptyList(),
    val showCandidatePickerSheet: Boolean = false,
    val pendingOverwriteCandidate: ScannedBarcodeCandidate? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false
) {
    val isEditMode: Boolean
        get() = barcodeId != null

    val isCarrierDetected: Boolean
        get() = detectedFormat == BarcodeFormat.CODE_39

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CreateEditState) return false
        if (barcodeId != other.barcodeId) return false
        if (title != other.title) return false
        if (code != other.code) return false
        if (selectedIcon != other.selectedIcon) return false
        if (selectedTone != other.selectedTone) return false
        if (detectedFormat != other.detectedFormat) return false
        if (explicitFormat != other.explicitFormat) return false
        if (!previewModules.contentEquals(other.previewModules)) return false
        if (titleError != other.titleError) return false
        if (codeError != other.codeError) return false
        if (showDeleteConfirmation != other.showDeleteConfirmation) return false
        if (showIconPickerSheet != other.showIconPickerSheet) return false
        if (isDecodingImage != other.isDecodingImage) return false
        if (detectedCandidates != other.detectedCandidates) return false
        if (showCandidatePickerSheet != other.showCandidatePickerSheet) return false
        if (pendingOverwriteCandidate != other.pendingOverwriteCandidate) return false
        if (isSaving != other.isSaving) return false
        if (isLoading != other.isLoading) return false
        return true
    }

    override fun hashCode(): Int {
        var result = barcodeId?.hashCode() ?: 0
        result = 31 * result + title.hashCode()
        result = 31 * result + code.hashCode()
        result = 31 * result + selectedIcon.hashCode()
        result = 31 * result + selectedTone.hashCode()
        result = 31 * result + detectedFormat.hashCode()
        result = 31 * result + (explicitFormat?.hashCode() ?: 0)
        result = 31 * result + previewModules.contentHashCode()
        result = 31 * result + (titleError?.hashCode() ?: 0)
        result = 31 * result + (codeError?.hashCode() ?: 0)
        result = 31 * result + showDeleteConfirmation.hashCode()
        result = 31 * result + showIconPickerSheet.hashCode()
        result = 31 * result + isDecodingImage.hashCode()
        result = 31 * result + detectedCandidates.hashCode()
        result = 31 * result + showCandidatePickerSheet.hashCode()
        result = 31 * result + (pendingOverwriteCandidate?.hashCode() ?: 0)
        result = 31 * result + isSaving.hashCode()
        result = 31 * result + isLoading.hashCode()
        return result
    }
}

sealed interface CreateEditAction {
    data class OnTitleChange(val title: String) : CreateEditAction
    data class OnCodeChange(val code: String) : CreateEditAction
    data class OnIconSelect(val icon: KardoCardIcon) : CreateEditAction
    data class OnToneSelect(val tone: KardoCardTone) : CreateEditAction
    data object OnOpenIconPicker : CreateEditAction
    data object OnDismissIconPicker : CreateEditAction
    data class OnCameraScanResult(val candidate: ScannedBarcodeCandidate) : CreateEditAction
    data class OnCameraScanError(val error: BarcodeScanError) : CreateEditAction
    data class OnImagePicked(val uriString: String) : CreateEditAction
    data class OnSelectScannedCandidate(val candidate: ScannedBarcodeCandidate) : CreateEditAction
    data object OnDismissCandidatePicker : CreateEditAction
    data object OnConfirmOverwrite : CreateEditAction
    data object OnDismissOverwrite : CreateEditAction
    data object OnSaveClick : CreateEditAction
    data object OnDeleteClick : CreateEditAction
    data object OnConfirmDelete : CreateEditAction
    data object OnDismissDelete : CreateEditAction
    data object OnBackClick : CreateEditAction
}

sealed interface CreateEditEvent {
    data object NavigateBack : CreateEditEvent
    data class ShowMessage(val message: UiText) : CreateEditEvent
}
