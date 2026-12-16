package com.lihan.kardo.feature.widget

import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import kotlin.math.max

/**
 * Responsive layout parameters derived from the widget's current [DpSize].
 */
data class WidgetLayoutConfig(
    val showBarcodeText: Boolean,
    val isCompactSlot: Boolean,
    val slotSizeDp: Int,
    val maxVisibleSlots: Int
) {
    companion object {
        const val TEXT_VISIBILITY_HEIGHT_THRESHOLD_DP = 140f
        const val COMPACT_WIDTH_THRESHOLD_DP = 240f
        const val COMPACT_SLOT_SIZE_DP = 38
        const val STANDARD_SLOT_SIZE_DP = 48
        private const val HORIZONTAL_PADDING_DP = 28f
        private const val PAGINATION_CONTROLS_RESERVE_DP = 76f
        private const val SLOT_GAP_DP = 8f
        private const val MIN_VISIBLE_SLOTS = 2

        fun fromSize(widthDp: Float, heightDp: Float): WidgetLayoutConfig {
            val showBarcodeText = heightDp >= TEXT_VISIBILITY_HEIGHT_THRESHOLD_DP
            val isCompactSlot =
                heightDp < TEXT_VISIBILITY_HEIGHT_THRESHOLD_DP || widthDp < COMPACT_WIDTH_THRESHOLD_DP
            val slotSizeDp = if (isCompactSlot) COMPACT_SLOT_SIZE_DP else STANDARD_SLOT_SIZE_DP
            val editButtonReserve = slotSizeDp + SLOT_GAP_DP
            val availableWidth =
                (widthDp - HORIZONTAL_PADDING_DP - PAGINATION_CONTROLS_RESERVE_DP - editButtonReserve)
                    .coerceAtLeast(0f)
            val slotWithGap = slotSizeDp + SLOT_GAP_DP
            val computedSlots = ((availableWidth + SLOT_GAP_DP) / slotWithGap).toInt()
            return WidgetLayoutConfig(
                showBarcodeText = showBarcodeText,
                isCompactSlot = isCompactSlot,
                slotSizeDp = slotSizeDp,
                maxVisibleSlots = max(MIN_VISIBLE_SLOTS, computedSlots)
            )
        }
    }
}

/**
 * Resolved widget UI state including active barcode fallback and current page slice.
 */
data class WidgetResolvedState(
    val activeItem: BarcodeItem?,
    val visibleItems: List<BarcodeItem>,
    val currentPage: Int,
    val totalPages: Int,
    val hasPrevPage: Boolean,
    val hasNextPage: Boolean
)

/**
 * Pure state resolver for selecting the active barcode and paginating bottom slots.
 */
object WidgetStateResolver {
    fun resolve(
        items: List<BarcodeItem>,
        savedSelectedId: String?,
        savedPageIndex: Int,
        maxVisibleSlots: Int
    ): WidgetResolvedState {
        if (items.isEmpty()) {
            return WidgetResolvedState(
                activeItem = null,
                visibleItems = emptyList(),
                currentPage = 0,
                totalPages = 0,
                hasPrevPage = false,
                hasNextPage = false
            )
        }

        val activeItem = items.firstOrNull { it.id == savedSelectedId } ?: items.first()
        val pageSize = max(1, maxVisibleSlots)
        val totalPages = (items.size + pageSize - 1) / pageSize
        val clampedPage = savedPageIndex.coerceIn(0, totalPages - 1)
        val startIndex = clampedPage * pageSize
        val endIndex = minOf(startIndex + pageSize, items.size)

        return WidgetResolvedState(
            activeItem = activeItem,
            visibleItems = items.subList(startIndex, endIndex),
            currentPage = clampedPage,
            totalPages = totalPages,
            hasPrevPage = clampedPage > 0,
            hasNextPage = clampedPage < totalPages - 1
        )
    }
}
