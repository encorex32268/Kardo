package com.lihan.kardo.feature.widget

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import kotlin.test.Test

class WidgetBrandPillResolutionTest {

    @Test
    fun `pill is visible when height is at least 140dp and showBrandPill is true`() {
        val layout = WidgetLayoutConfig.fromSize(widthDp = 300f, heightDp = 140f)
        val config = WidgetBrandPillConfig(showBrandPill = true, customText = "VIP")

        assertThat(layout.showBarcodeText).isTrue()
        assertThat(layout.showBarcodeText && config.showBrandPill).isTrue()
        assertThat(config.resolvedText("KARDO")).isEqualTo("VIP")
    }

    @Test
    fun `pill is hidden when height is below 140dp even if showBrandPill is true`() {
        val layout = WidgetLayoutConfig.fromSize(widthDp = 300f, heightDp = 120f)
        val config = WidgetBrandPillConfig(showBrandPill = true, customText = "VIP")

        assertThat(layout.showBarcodeText).isFalse()
        assertThat(layout.showBarcodeText && config.showBrandPill).isFalse()
    }

    @Test
    fun `pill falls back to default text when blank and hides when showBrandPill is false`() {
        val hiddenConfig = WidgetBrandPillConfig(showBrandPill = false, customText = "VIP")
        val blankConfig = WidgetBrandPillConfig(showBrandPill = true, customText = "   ")

        assertThat(hiddenConfig.showBrandPill).isFalse()
        assertThat(blankConfig.resolvedText("KARDO")).isEqualTo("KARDO")
    }
}
