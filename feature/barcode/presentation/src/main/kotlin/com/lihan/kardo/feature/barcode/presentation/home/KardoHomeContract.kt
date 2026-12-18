package com.lihan.kardo.feature.barcode.presentation.home

import androidx.compose.runtime.Immutable
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.theme.KardoCardTone

@Immutable
data class KardoHomeSlotUi(
    val id: String,
    val title: String,
    val code: String,
    val icon: KardoCardIcon,
    val tone: KardoCardTone
)

@Immutable
data class KardoHomeState(
    val slots: List<KardoHomeSlotUi> = emptyList(),
    val activeSlotId: String? = null,
    val activeBarcodeModules: BooleanArray = BooleanArray(0),
    val isPreviewNoteDismissed: Boolean = false,
    val showBrandPill: Boolean = true,
    val brandPillText: String = "",
    val isLoading: Boolean = true
) {
    val activeSlot: KardoHomeSlotUi?
        get() = slots.firstOrNull { it.id == activeSlotId } ?: slots.firstOrNull()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KardoHomeState) return false
        if (slots != other.slots) return false
        if (activeSlotId != other.activeSlotId) return false
        if (!activeBarcodeModules.contentEquals(other.activeBarcodeModules)) return false
        if (isPreviewNoteDismissed != other.isPreviewNoteDismissed) return false
        if (showBrandPill != other.showBrandPill) return false
        if (brandPillText != other.brandPillText) return false
        if (isLoading != other.isLoading) return false
        return true
    }

    override fun hashCode(): Int {
        var result = slots.hashCode()
        result = 31 * result + (activeSlotId?.hashCode() ?: 0)
        result = 31 * result + activeBarcodeModules.contentHashCode()
        result = 31 * result + isPreviewNoteDismissed.hashCode()
        result = 31 * result + showBrandPill.hashCode()
        result = 31 * result + brandPillText.hashCode()
        result = 31 * result + isLoading.hashCode()
        return result
    }
}

sealed interface KardoHomeAction {
    data class OnSelectSlot(val id: String) : KardoHomeAction
    data object OnAddSlotClick : KardoHomeAction
    data object OnBarcodeClick : KardoHomeAction
    data object OnDismissPreviewNote : KardoHomeAction
    data object OnSettingsClick : KardoHomeAction
}

sealed interface KardoHomeEvent {
    data object NavigateToList : KardoHomeEvent
    data class NavigateToPreview(val barcodeId: String) : KardoHomeEvent
    data object NavigateToSettings : KardoHomeEvent
}
