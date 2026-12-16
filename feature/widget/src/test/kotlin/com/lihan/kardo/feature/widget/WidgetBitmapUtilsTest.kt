package com.lihan.kardo.feature.widget

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThanOrEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlin.test.Test

class WidgetBitmapUtilsTest {

    @Test
    fun `calculateMemoryCapBytes guards non-positive dimensions and avoids int overflow`() {
        assertThat(WidgetBitmapUtils.calculateMemoryCapBytes(0, 1920)).isEqualTo(0L)
        assertThat(WidgetBitmapUtils.calculateMemoryCapBytes(1080, -1)).isEqualTo(0L)
        assertThat(WidgetBitmapUtils.calculateMemoryCapBytes(1440, 3120))
            .isEqualTo(6L * 1440L * 3120L)
        assertThat(WidgetBitmapUtils.calculateMemoryCapBytes(50_000, 50_000))
            .isEqualTo(6L * 50_000L * 50_000L)
    }

    @Test
    fun `calculateBarcodeBitmapSpec returns null for invalid inputs or impossible cap`() {
        assertThat(
            WidgetBitmapUtils.calculateBarcodeBitmapSpec(
                moduleCount = 0,
                targetWidthPx = 640,
                targetHeightPx = 144,
                maxMemoryCapBytes = 1_000_000L
            )
        ).isNull()

        assertThat(
            WidgetBitmapUtils.calculateBarcodeBitmapSpec(
                moduleCount = 95,
                targetWidthPx = 0,
                targetHeightPx = 144,
                maxMemoryCapBytes = 1_000_000L
            )
        ).isNull()

        assertThat(
            WidgetBitmapUtils.calculateBarcodeBitmapSpec(
                moduleCount = 95,
                targetWidthPx = 640,
                targetHeightPx = 144,
                maxMemoryCapBytes = 1L
            )
        ).isNull()
    }

    @Test
    fun `calculateBarcodeBitmapSpec aligns width to module count when target is larger`() {
        val spec = WidgetBitmapUtils.calculateBarcodeBitmapSpec(
            moduleCount = 100,
            targetWidthPx = 650,
            targetHeightPx = 140,
            maxMemoryCapBytes = 10_000_000L
        )

        assertThat(spec).isNotNull()
        assertThat(spec!!.widthPx).isEqualTo(600)
        assertThat(spec.heightPx).isEqualTo(140)
        assertThat(spec.estimatedBytes).isEqualTo(600L * 140L * 2L)
    }

    @Test
    fun `calculateBarcodeBitmapSpec downscales within tight per-image memory cap`() {
        val maxCap = 60_000L
        val distinctImages = 3
        val perImageCap = maxCap / distinctImages

        val spec = WidgetBitmapUtils.calculateBarcodeBitmapSpec(
            moduleCount = 95,
            targetWidthPx = 1200,
            targetHeightPx = 300,
            maxMemoryCapBytes = maxCap,
            distinctImageCount = distinctImages
        )

        assertThat(spec).isNotNull()
        assertThat(spec!!.estimatedBytes).isLessThanOrEqualTo(perImageCap)
    }
}
