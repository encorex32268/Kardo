package com.lihan.kardo.feature.barcode.presentation.list

import androidx.compose.runtime.Immutable
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.domain.SubscriptionPlan
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate

@Immutable
data class KardoListItemUi(
    val id: String,
    val title: String,
    val code: String,
    val icon: KardoCardIcon,
    val tone: KardoCardTone,
    val isSelectedForWidget: Boolean
)

@Immutable
data class KardoListState(
    val items: List<KardoListItemUi> = emptyList(),
    val maxSelectedCount: Int? = SubscriptionPlan.FREE.maxSelectedBarcodes,
    val isLoading: Boolean = true,
    val isImportingBackup: Boolean = false,
    val isDecodingImage: Boolean = false,
    val detectedCandidates: List<ScannedBarcodeCandidate> = emptyList(),
    val showCandidatePickerSheet: Boolean = false
) {
    val selectedCount: Int
        get() = items.count { it.isSelectedForWidget }

    val isSelectionLimitReached: Boolean
        get() = maxSelectedCount != null && selectedCount >= maxSelectedCount
}

sealed interface KardoListAction {
    data class OnToggleSelected(val id: String, val isSelected: Boolean) : KardoListAction
    data class OnItemClick(val id: String) : KardoListAction
    data object OnAddClick : KardoListAction
    data object OnBackClick : KardoListAction
    data object OnImportBackupClick : KardoListAction
    data class OnImportContentLoaded(val rawJson: String) : KardoListAction
    data object OnImportCancelled : KardoListAction
    data class OnImportIoError(val error: BarcodeBackupError) : KardoListAction
    data class OnCameraScanResult(val candidate: ScannedBarcodeCandidate) : KardoListAction
    data class OnCameraScanError(val error: BarcodeScanError) : KardoListAction
    data class OnImagePicked(val uriString: String) : KardoListAction
    data class OnSelectScannedCandidate(val candidate: ScannedBarcodeCandidate) : KardoListAction
    data object OnDismissCandidatePicker : KardoListAction
}

sealed interface KardoListEvent {
    data object NavigateBack : KardoListEvent
    data object NavigateToCreate : KardoListEvent
    data class NavigateToCreateWithPrefill(val code: String, val formatKey: String) : KardoListEvent
    data class NavigateToEdit(val barcodeId: String) : KardoListEvent
    data object LaunchImportDocument : KardoListEvent
    data class ShowMessage(val message: UiText) : KardoListEvent
}
