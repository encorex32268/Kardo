package com.lihan.kardo.core.designsystem.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.em
import kotlin.test.Test
import kotlin.test.assertEquals

class KardoColorsTest {

    @Test
    fun `scan-first barcode colors stay pure white background and dark ink in both modes`() {
        listOf(LightKardoColors, DarkKardoColors).forEach { colors ->
            assertEquals(KardoPalette.White, colors.surfaceBarcode)
            assertEquals(KardoPalette.Zinc900, colors.textBarcode)
        }
    }

    @Test
    fun `candy surface foreground ink stays dark ink in both modes`() {
        listOf(LightKardoColors, DarkKardoColors).forEach { colors ->
            assertEquals(KardoPalette.Zinc900, colors.textOnCandy)
        }
    }

    @Test
    fun `card tones have 10 unique colors matching specification`() {
        val tones = KardoCardTone.entries
        assertEquals(10, tones.size)
        assertEquals(10, tones.map { it.color }.toSet().size)
        assertEquals(KardoPalette.Yellow400, KardoCardTone.Yellow.color)
        assertEquals(KardoPalette.Peach300, KardoCardTone.Peach.color)
        assertEquals(KardoPalette.Coral300, KardoCardTone.Coral.color)
        assertEquals(KardoPalette.Pink300, KardoCardTone.Pink.color)
        assertEquals(KardoPalette.Lilac300, KardoCardTone.Lilac.color)
        assertEquals(KardoPalette.Sky300, KardoCardTone.Sky.color)
        assertEquals(KardoPalette.Aqua300, KardoCardTone.Aqua.color)
        assertEquals(KardoPalette.Mint300, KardoCardTone.Mint.color)
        assertEquals(KardoPalette.Lime300, KardoCardTone.Lime.color)
        assertEquals(KardoPalette.Cloud200, KardoCardTone.Cloud.color)
    }

    @Test
    fun `light and dark palettes match expected surface and border tokens`() {
        assertEquals(KardoPalette.Cream100, LightKardoColors.surfacePage)
        assertEquals(KardoPalette.Cream50, LightKardoColors.surfaceCanvas)
        assertEquals(KardoPalette.Zinc900, LightKardoColors.border)
        assertEquals(KardoPalette.Zinc900, LightKardoColors.shadow)

        assertEquals(KardoPalette.DarkPage, DarkKardoColors.surfacePage)
        assertEquals(KardoPalette.DarkCanvas, DarkKardoColors.surfaceCanvas)
        assertEquals(KardoPalette.DarkTextPrimary, DarkKardoColors.border)
        assertEquals(KardoPalette.Black, DarkKardoColors.shadow)
    }

    @Test
    fun `all theme styles preserve scan-first white barcode and dark candy ink in light and dark modes`() {
        KardoThemeStyle.entries.forEach { style ->
            listOf(false, true).forEach { darkTheme ->
                val colors = style.colorsFor(darkTheme)
                assertEquals(KardoPalette.White, colors.surfaceBarcode)
                assertEquals(KardoPalette.Zinc900, colors.textBarcode)
                assertEquals(KardoPalette.Zinc900, colors.textOnCandy)
            }
        }
    }

    @Test
    fun `classic theme style matches default light and dark tokens`() {
        assertEquals(LightKardoColors, KardoThemeStyle.Classic.colorsFor(darkTheme = false))
        assertEquals(DarkKardoColors, KardoThemeStyle.Classic.colorsFor(darkTheme = true))
    }

    @Test
    fun `theme styles apply expected font families across display and mono tokens`() {
        assertEquals(DefaultKardoTypography, KardoThemeStyle.Classic.typography())
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.Classic.typography().monoTop.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.Classic.typography().inputMono.fontFamily)

        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.RetroReceipt.typography().appBarTitle.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.RetroReceipt.typography().monoTop.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.RetroReceipt.typography().inputMono.fontFamily)

        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.PocketConsole.typography().appBarTitle.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.PocketConsole.typography().monoTop.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.PocketConsole.typography().inputMono.fontFamily)

        assertEquals(FontFamily.Serif, KardoThemeStyle.MatchaPaper.typography().appBarTitle.fontFamily)
        assertEquals(FontFamily.Serif, KardoThemeStyle.MatchaPaper.typography().bodyLead.fontFamily)
        assertEquals(FontFamily.Serif, KardoThemeStyle.MatchaPaper.typography().monoTop.fontFamily)
        assertEquals(FontFamily.Serif, KardoThemeStyle.MatchaPaper.typography().inputMono.fontFamily)

        assertEquals(OutfitFontFamily, KardoThemeStyle.CyberPop.typography().appBarTitle.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.CyberPop.typography().monoTop.fontFamily)
        assertEquals(SpaceMonoFontFamily, KardoThemeStyle.CyberPop.typography().inputMono.fontFamily)
        assertEquals(0.10.em, KardoThemeStyle.CyberPop.typography().appBarTitle.letterSpacing)
    }
}
