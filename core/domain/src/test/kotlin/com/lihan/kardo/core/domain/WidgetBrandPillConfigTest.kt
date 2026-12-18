package com.lihan.kardo.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class WidgetBrandPillConfigTest {

    @Test
    fun `resolvedText falls back to default when customText is empty or blank`() {
        assertThat(WidgetBrandPillConfig(customText = "").resolvedText()).isEqualTo("KARDO")
        assertThat(WidgetBrandPillConfig(customText = "   ").resolvedText()).isEqualTo("KARDO")
        assertThat(WidgetBrandPillConfig(customText = "\t ").resolvedText("DEFAULT")).isEqualTo("DEFAULT")
    }

    @Test
    fun `resolvedText returns customText when non-blank`() {
        assertThat(WidgetBrandPillConfig(customText = "LIHAN").resolvedText()).isEqualTo("LIHAN")
        assertThat(WidgetBrandPillConfig(customText = "  MY CARD ").resolvedText()).isEqualTo("MY CARD")
    }

    @Test
    fun `sanitize collapses newlines into single line and caps at 16 characters`() {
        assertThat(WidgetBrandPillConfig.sanitize("HELLO\nWORLD")).isEqualTo("HELLO WORLD")
        assertThat(WidgetBrandPillConfig.sanitize("A\r\nB")).isEqualTo("A  B")
        assertThat(WidgetBrandPillConfig.sanitize("12345678901234567890"))
            .isEqualTo("1234567890123456")
        assertThat(WidgetBrandPillConfig.sanitize("12345678901234567890").length)
            .isEqualTo(WidgetBrandPillConfig.MAX_LENGTH)
    }
}
