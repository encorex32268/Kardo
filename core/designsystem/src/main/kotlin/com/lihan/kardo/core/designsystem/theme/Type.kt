package com.lihan.kardo.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lihan.kardo.core.designsystem.R

val OutfitFontFamily = FontFamily(
    Font(resId = R.font.outfit_medium, weight = FontWeight.Medium),
    Font(resId = R.font.outfit_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.outfit_bold, weight = FontWeight.Bold),
    Font(resId = R.font.outfit_extrabold, weight = FontWeight.ExtraBold),
    Font(resId = R.font.outfit_black, weight = FontWeight.Black)
)

val SpaceMonoFontFamily = FontFamily(
    Font(resId = R.font.space_mono_regular, weight = FontWeight.Normal),
    Font(resId = R.font.space_mono_bold, weight = FontWeight.Bold)
)

/**
 * Role-based typography tokens for the Kardo Tactile Neo-Pop Design System.
 */
@Immutable
data class KardoTypography(
    val desktopClock: TextStyle,
    val fabSymbol: TextStyle,
    val pageTitle: TextStyle,
    val appBarTitle: TextStyle,
    val sectionTitle: TextStyle,
    val bodyLead: TextStyle,
    val button: TextStyle,
    val input: TextStyle,
    val inputMono: TextStyle,
    val listTitle: TextStyle,
    val cardLabel: TextStyle,
    val monoTop: TextStyle,
    val listSub: TextStyle,
    val badge: TextStyle,
    val slotMiniTag: TextStyle
)

val DefaultKardoTypography = KardoTypography(
    desktopClock = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.02).em
    ),
    fabSymbol = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.em
    ),
    pageTitle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.02).em
    ),
    appBarTitle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 21.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.02).em
    ),
    sectionTitle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.em
    ),
    bodyLead = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.em
    ),
    button = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.em
    ),
    input = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.em
    ),
    inputMono = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.05.em
    ),
    listTitle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.em
    ),
    cardLabel = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.em
    ),
    monoTop = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.05.em
    ),
    listSub = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.em
    ),
    badge = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.em
    ),
    slotMiniTag = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 9.sp,
        lineHeight = 9.sp,
        letterSpacing = 0.em
    )
)

val KardoMaterialTypography = DefaultKardoTypography.toMaterialTypography()

fun KardoTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = desktopClock,
    headlineSmall = pageTitle,
    titleLarge = appBarTitle,
    titleMedium = sectionTitle,
    titleSmall = listTitle,
    bodyLarge = bodyLead,
    bodyMedium = input,
    bodySmall = cardLabel,
    labelLarge = button,
    labelMedium = listSub,
    labelSmall = badge
)

fun KardoTypography.themed(
    displayFamily: FontFamily,
    monoFamily: FontFamily = SpaceMonoFontFamily,
    titleLetterSpacing: TextUnit? = null,
    labelLetterSpacing: TextUnit? = null,
    maxDisplayWeight: FontWeight? = null
): KardoTypography {
    fun TextStyle.withDisplayStyle(
        family: FontFamily = displayFamily,
        letterSpacingOverride: TextUnit? = null
    ): TextStyle {
        val cappedWeight = if (maxDisplayWeight != null && (fontWeight ?: FontWeight.Normal) > maxDisplayWeight) {
            maxDisplayWeight
        } else {
            fontWeight
        }
        return copy(
            fontFamily = family,
            fontWeight = cappedWeight,
            letterSpacing = letterSpacingOverride ?: letterSpacing
        )
    }

    return copy(
        desktopClock = desktopClock.withDisplayStyle(letterSpacingOverride = titleLetterSpacing),
        fabSymbol = fabSymbol.withDisplayStyle(),
        pageTitle = pageTitle.withDisplayStyle(letterSpacingOverride = titleLetterSpacing),
        appBarTitle = appBarTitle.withDisplayStyle(letterSpacingOverride = titleLetterSpacing),
        sectionTitle = sectionTitle.withDisplayStyle(letterSpacingOverride = titleLetterSpacing),
        bodyLead = bodyLead.withDisplayStyle(),
        button = button.withDisplayStyle(letterSpacingOverride = labelLetterSpacing),
        input = input.withDisplayStyle(),
        inputMono = inputMono.withDisplayStyle(family = monoFamily),
        listTitle = listTitle.withDisplayStyle(letterSpacingOverride = labelLetterSpacing),
        cardLabel = cardLabel.withDisplayStyle(letterSpacingOverride = labelLetterSpacing),
        monoTop = monoTop.withDisplayStyle(family = monoFamily),
        listSub = listSub.withDisplayStyle(family = monoFamily),
        badge = badge.withDisplayStyle(family = monoFamily),
        slotMiniTag = slotMiniTag.withDisplayStyle(letterSpacingOverride = labelLetterSpacing)
    )
}

val LocalKardoTypography = staticCompositionLocalOf { DefaultKardoTypography }
