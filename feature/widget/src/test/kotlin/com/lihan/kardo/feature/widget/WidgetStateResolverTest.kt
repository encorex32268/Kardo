package com.lihan.kardo.feature.widget

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeItem
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import kotlin.test.Test

class WidgetStateResolverTest {

    @Test
    fun `empty items returns null activeItem and zero pages`() {
        val resolved = WidgetStateResolver.resolve(
            items = emptyList(),
            savedSelectedId = "missing",
            savedPageIndex = 2,
            maxVisibleSlots = 4
        )

        assertThat(resolved.activeItem).isNull()
        assertThat(resolved.visibleItems).isEmpty()
        assertThat(resolved.currentPage).isEqualTo(0)
        assertThat(resolved.totalPages).isEqualTo(0)
        assertThat(resolved.hasPrevPage).isFalse()
        assertThat(resolved.hasNextPage).isFalse()
    }

    @Test
    fun `invalid or deleted savedSelectedId falls back to first item`() {
        val items = sampleItems(3)
        val resolved = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "deleted-id",
            savedPageIndex = 0,
            maxVisibleSlots = 4
        )

        assertThat(resolved.activeItem).isEqualTo(items.first())
    }

    @Test
    fun `valid savedSelectedId is preserved`() {
        val items = sampleItems(3)
        val resolved = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "id-2",
            savedPageIndex = 0,
            maxVisibleSlots = 4
        )

        assertThat(resolved.activeItem).isEqualTo(items[1])
    }

    @Test
    fun `exact boundary items fitting single page has no prev or next`() {
        val items = sampleItems(4)
        val resolved = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "id-1",
            savedPageIndex = 0,
            maxVisibleSlots = 4
        )

        assertThat(resolved.visibleItems).containsExactly(items[0], items[1], items[2], items[3])
        assertThat(resolved.totalPages).isEqualTo(1)
        assertThat(resolved.hasPrevPage).isFalse()
        assertThat(resolved.hasNextPage).isFalse()
    }

    @Test
    fun `multi-page slicing clamps negative and out-of-bounds page indices`() {
        val items = sampleItems(7)

        val negativePage = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "id-1",
            savedPageIndex = -3,
            maxVisibleSlots = 3
        )
        assertThat(negativePage.currentPage).isEqualTo(0)
        assertThat(negativePage.totalPages).isEqualTo(3)
        assertThat(negativePage.visibleItems).containsExactly(items[0], items[1], items[2])
        assertThat(negativePage.hasPrevPage).isFalse()
        assertThat(negativePage.hasNextPage).isTrue()

        val middlePage = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "id-1",
            savedPageIndex = 1,
            maxVisibleSlots = 3
        )
        assertThat(middlePage.visibleItems).containsExactly(items[3], items[4], items[5])
        assertThat(middlePage.hasPrevPage).isTrue()
        assertThat(middlePage.hasNextPage).isTrue()

        val overflowPage = WidgetStateResolver.resolve(
            items = items,
            savedSelectedId = "id-1",
            savedPageIndex = 99,
            maxVisibleSlots = 3
        )
        assertThat(overflowPage.currentPage).isEqualTo(2)
        assertThat(overflowPage.visibleItems).containsExactly(items[6])
        assertThat(overflowPage.hasPrevPage).isTrue()
        assertThat(overflowPage.hasNextPage).isFalse()
    }

    @Test
    fun `layout config switches text visibility and compact slot at thresholds`() {
        val compact = WidgetLayoutConfig.fromSize(widthDp = 250f, heightDp = 139.9f)
        assertThat(compact.showBarcodeText).isFalse()
        assertThat(compact.isCompactSlot).isTrue()
        assertThat(compact.slotSizeDp).isEqualTo(WidgetLayoutConfig.COMPACT_SLOT_SIZE_DP)
        assertThat(compact.maxVisibleSlots).isEqualTo(2)

        val standard = WidgetLayoutConfig.fromSize(widthDp = 360f, heightDp = 140f)
        assertThat(standard.showBarcodeText).isTrue()
        assertThat(standard.isCompactSlot).isFalse()
        assertThat(standard.slotSizeDp).isEqualTo(WidgetLayoutConfig.STANDARD_SLOT_SIZE_DP)
        assertThat(standard.maxVisibleSlots).isEqualTo(3)

        val narrowTall = WidgetLayoutConfig.fromSize(widthDp = 180f, heightDp = 180f)
        assertThat(narrowTall.showBarcodeText).isTrue()
        assertThat(narrowTall.isCompactSlot).isTrue()
        assertThat(narrowTall.maxVisibleSlots).isEqualTo(2)
    }

    private fun sampleItems(count: Int): List<BarcodeItem> {
        return (1..count).map { index ->
            BarcodeItem(
                id = "id-$index",
                title = "Card $index",
                code = if (index == 1) "/7K9P2M8" else "CODE$index",
                icon = BarcodeIconKey.INVOICE,
                tone = BarcodeToneKey.YELLOW,
                isSelectedForWidget = true,
                createdAtEpochMillis = index * 1000L
            )
        }
    }
}
