package com.lihan.kardo.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em

/**
 * Tactile Neo-Pop color style presets, each with distinct Light/Dark palettes
 * while keeping unified corner radii, border widths, and hard-shadow offsets.
 *
 * All styles preserve the scan-first invariants:
 * - [KardoColors.surfaceBarcode] == [KardoPalette.White]
 * - [KardoColors.textBarcode] == [KardoPalette.Zinc900]
 * - [KardoColors.textOnCandy] == [KardoPalette.Zinc900]
 */
enum class KardoThemeStyle(
    val previewSurface: Color,
    val previewAccent: Color,
    val previewBorder: Color
) {
    Classic(
        previewSurface = KardoPalette.Cream100,
        previewAccent = KardoPalette.Yellow400,
        previewBorder = KardoPalette.Zinc900
    ),
    RetroReceipt(
        previewSurface = Color(0xFFEFECE6),
        previewAccent = Color(0xFFFF8A70),
        previewBorder = Color(0xFF1E293B)
    ),
    PocketConsole(
        previewSurface = Color(0xFFE4E1D8),
        previewAccent = Color(0xFFB8E959),
        previewBorder = Color(0xFF1F2421)
    ),
    MatchaPaper(
        previewSurface = Color(0xFFEBF0E8),
        previewAccent = Color(0xFFA7D7A9),
        previewBorder = Color(0xFF243028)
    ),
    CyberPop(
        previewSurface = Color(0xFFEDE9FE),
        previewAccent = Color(0xFF67E8F9),
        previewBorder = Color(0xFF17152B)
    ),
    BerrySoda(
        previewSurface = Color(0xFFFCE7F3),
        previewAccent = Color(0xFFF9A8D4),
        previewBorder = Color(0xFF2D1624)
    );

    fun colorsFor(darkTheme: Boolean): KardoColors {
        return when (this) {
            Classic -> if (darkTheme) DarkKardoColors else LightKardoColors
            RetroReceipt -> if (darkTheme) RetroReceiptDarkColors else RetroReceiptLightColors
            PocketConsole -> if (darkTheme) PocketConsoleDarkColors else PocketConsoleLightColors
            MatchaPaper -> if (darkTheme) MatchaPaperDarkColors else MatchaPaperLightColors
            CyberPop -> if (darkTheme) CyberPopDarkColors else CyberPopLightColors
            BerrySoda -> if (darkTheme) BerrySodaDarkColors else BerrySodaLightColors
        }
    }

    fun typography(): KardoTypography {
        return when (this) {
            Classic -> DefaultKardoTypography
            RetroReceipt -> RetroReceiptTypography
            PocketConsole -> PocketConsoleTypography
            MatchaPaper -> MatchaPaperTypography
            CyberPop -> CyberPopTypography
            BerrySoda -> DefaultKardoTypography
        }
    }
}

private val RetroReceiptTypography = DefaultKardoTypography.themed(
    displayFamily = SpaceMonoFontFamily,
    monoFamily = SpaceMonoFontFamily,
    maxDisplayWeight = FontWeight.Bold
)

private val PocketConsoleTypography = DefaultKardoTypography.themed(
    displayFamily = SpaceMonoFontFamily,
    monoFamily = SpaceMonoFontFamily,
    titleLetterSpacing = 0.08.em,
    labelLetterSpacing = 0.04.em,
    maxDisplayWeight = FontWeight.Bold
)

private val MatchaPaperTypography = DefaultKardoTypography.themed(
    displayFamily = FontFamily.Serif,
    monoFamily = FontFamily.Serif,
    titleLetterSpacing = 0.02.em
)

private val CyberPopTypography = DefaultKardoTypography.themed(
    displayFamily = OutfitFontFamily,
    monoFamily = SpaceMonoFontFamily,
    titleLetterSpacing = 0.10.em,
    labelLetterSpacing = 0.05.em
)

private val RetroReceiptLightColors = LightKardoColors.copy(
    surfacePage = Color(0xFFEFECE6),
    surfaceCanvas = Color(0xFFFAFAF7),
    surfaceElevated = KardoPalette.White,
    surfaceFocus = Color(0xFFFFE6DF),
    surfaceEditing = Color(0xFFFFE6DF),
    textPrimary = Color(0xFF1E293B),
    textSecondary = Color(0xFF475569),
    border = Color(0xFF1E293B),
    shadow = Color(0xFF1E293B),
    accentPrimary = Color(0xFFFF8A70),
    accentPrimaryTint = Color(0xFFFFE6DF)
)

private val RetroReceiptDarkColors = DarkKardoColors.copy(
    surfacePage = Color(0xFF11151C),
    surfaceCanvas = Color(0xFF1A202B),
    surfaceElevated = Color(0xFF242C3A),
    surfaceFocus = Color(0xFF3E221D),
    surfaceEditing = Color(0xFF3E221D),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    border = Color(0xFFE2E8F0),
    shadow = KardoPalette.Black,
    accentPrimary = Color(0xFFFF8A70),
    accentPrimaryTint = Color(0xFF3E221D)
)

private val PocketConsoleLightColors = LightKardoColors.copy(
    surfacePage = Color(0xFFE4E1D8),
    surfaceCanvas = Color(0xFFF3F1EA),
    surfaceElevated = Color(0xFFFBFBF8),
    surfaceFocus = Color(0xFFEBF8C8),
    surfaceEditing = Color(0xFFEBF8C8),
    textPrimary = Color(0xFF1F2421),
    textSecondary = Color(0xFF4E5651),
    border = Color(0xFF1F2421),
    shadow = Color(0xFF1F2421),
    accentPrimary = Color(0xFFB8E959),
    accentPrimaryTint = Color(0xFFEBF8C8)
)

private val PocketConsoleDarkColors = DarkKardoColors.copy(
    surfacePage = Color(0xFF101715),
    surfaceCanvas = Color(0xFF18221F),
    surfaceElevated = Color(0xFF222F2B),
    surfaceFocus = Color(0xFF293617),
    surfaceEditing = Color(0xFF293617),
    textPrimary = Color(0xFFEDF9F2),
    textSecondary = Color(0xFF9BB3A6),
    border = Color(0xFFD8F3E5),
    shadow = KardoPalette.Black,
    accentPrimary = Color(0xFFB8E959),
    accentPrimaryTint = Color(0xFF293617)
)

private val MatchaPaperLightColors = LightKardoColors.copy(
    surfacePage = Color(0xFFEBF0E8),
    surfaceCanvas = Color(0xFFF7FAF5),
    surfaceElevated = KardoPalette.White,
    surfaceFocus = Color(0xFFE1F2E2),
    surfaceEditing = Color(0xFFE1F2E2),
    textPrimary = Color(0xFF243028),
    textSecondary = Color(0xFF546359),
    border = Color(0xFF243028),
    shadow = Color(0xFF243028),
    accentPrimary = Color(0xFFA7D7A9),
    accentPrimaryTint = Color(0xFFE1F2E2)
)

private val MatchaPaperDarkColors = DarkKardoColors.copy(
    surfacePage = Color(0xFF121814),
    surfaceCanvas = Color(0xFF1A231D),
    surfaceElevated = Color(0xFF243028),
    surfaceFocus = Color(0xFF1E3323),
    surfaceEditing = Color(0xFF1E3323),
    textPrimary = Color(0xFFF2F7F2),
    textSecondary = Color(0xFF9EB0A3),
    border = Color(0xFFDCE8DC),
    shadow = KardoPalette.Black,
    accentPrimary = Color(0xFFA7D7A9),
    accentPrimaryTint = Color(0xFF1E3323)
)

private val CyberPopLightColors = LightKardoColors.copy(
    surfacePage = Color(0xFFEDE9FE),
    surfaceCanvas = Color(0xFFFAF8FF),
    surfaceElevated = KardoPalette.White,
    surfaceFocus = Color(0xFFCFFAFE),
    surfaceEditing = Color(0xFFCFFAFE),
    textPrimary = Color(0xFF17152B),
    textSecondary = Color(0xFF4C496B),
    border = Color(0xFF17152B),
    shadow = Color(0xFF17152B),
    accentPrimary = Color(0xFF67E8F9),
    accentPrimaryTint = Color(0xFFCFFAFE)
)

private val CyberPopDarkColors = DarkKardoColors.copy(
    surfacePage = Color(0xFF09090D),
    surfaceCanvas = Color(0xFF12121A),
    surfaceElevated = Color(0xFF1B1B26),
    surfaceFocus = Color(0xFF102F38),
    surfaceEditing = Color(0xFF102F38),
    textPrimary = Color(0xFFF5F3FF),
    textSecondary = Color(0xFFA5A2C4),
    border = Color(0xFF67E8F9),
    shadow = KardoPalette.Black,
    accentPrimary = Color(0xFF67E8F9),
    accentPrimaryTint = Color(0xFF102F38)
)

private val BerrySodaLightColors = LightKardoColors.copy(
    surfacePage = Color(0xFFFCE7F3),
    surfaceCanvas = Color(0xFFFFF5FA),
    surfaceElevated = KardoPalette.White,
    surfaceFocus = Color(0xFFFDE2F0),
    surfaceEditing = Color(0xFFFDE2F0),
    textPrimary = Color(0xFF2D1624),
    textSecondary = Color(0xFF6B4258),
    border = Color(0xFF2D1624),
    shadow = Color(0xFF2D1624),
    accentPrimary = Color(0xFFF9A8D4),
    accentPrimaryTint = Color(0xFFFDE2F0)
)

private val BerrySodaDarkColors = DarkKardoColors.copy(
    surfacePage = Color(0xFF191018),
    surfaceCanvas = Color(0xFF241723),
    surfaceElevated = Color(0xFF31202F),
    surfaceFocus = Color(0xFF47213B),
    surfaceEditing = Color(0xFF47213B),
    textPrimary = Color(0xFFFDF2F8),
    textSecondary = Color(0xFFC4A2B7),
    border = Color(0xFFFBCFE8),
    shadow = KardoPalette.Black,
    accentPrimary = Color(0xFFF9A8D4),
    accentPrimaryTint = Color(0xFF47213B)
)
