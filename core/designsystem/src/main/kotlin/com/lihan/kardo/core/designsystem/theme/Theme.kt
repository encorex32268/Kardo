package com.lihan.kardo.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember

private fun KardoColors.toLightColorScheme() = lightColorScheme(
    primary = accentPrimary,
    onPrimary = textOnCandy,
    primaryContainer = accentPrimaryTint,
    onPrimaryContainer = textPrimary,
    secondary = accentSuccess,
    onSecondary = textOnCandy,
    secondaryContainer = accentSuccessTint,
    onSecondaryContainer = textPrimary,
    tertiary = accentPreview,
    onTertiary = textOnCandy,
    tertiaryContainer = accentPreviewTint,
    onTertiaryContainer = textPrimary,
    error = accentDanger,
    onError = textOnCandy,
    errorContainer = accentDangerTint,
    onErrorContainer = textPrimary,
    background = surfacePage,
    onBackground = textPrimary,
    surface = surfaceCanvas,
    onSurface = textPrimary,
    surfaceVariant = surfaceMuted,
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = borderDisabled
)

private fun KardoColors.toDarkColorScheme() = darkColorScheme(
    primary = accentPrimary,
    onPrimary = textOnCandy,
    primaryContainer = accentPrimaryTint,
    onPrimaryContainer = textPrimary,
    secondary = accentSuccess,
    onSecondary = textOnCandy,
    secondaryContainer = accentSuccessTint,
    onSecondaryContainer = textPrimary,
    tertiary = accentPreview,
    onTertiary = textOnCandy,
    tertiaryContainer = accentPreviewTint,
    onTertiaryContainer = textPrimary,
    error = accentDanger,
    onError = textOnCandy,
    errorContainer = accentDangerTint,
    onErrorContainer = textPrimary,
    background = surfacePage,
    onBackground = textPrimary,
    surface = surfaceCanvas,
    onSurface = textPrimary,
    surfaceVariant = surfaceMuted,
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = borderDisabled
)

/**
 * Convenience accessor for Kardo's Tactile Neo-Pop design tokens.
 */
object KardoTheme {
    val colors: KardoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoColors.current

    val typography: KardoTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoTypography.current

    val shapes: KardoShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoShapes.current

    val spacing: KardoSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoSpacing.current

    val borderWidth: KardoBorderWidth
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoBorderWidth.current

    val elevation: KardoElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalKardoElevation.current
}

/**
 * Root theme for Kardo. Dynamic Color is intentionally disabled to preserve the
 * Tactile Neo-Pop warm cream and candy-pop visual identity.
 */
@Composable
fun KardoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: KardoThemeStyle = KardoThemeStyle.Classic,
    content: @Composable () -> Unit
) {
    val kardoColors = style.colorsFor(darkTheme)
    val kardoTypography = style.typography()
    val materialColorScheme = remember(darkTheme, style) {
        if (darkTheme) {
            kardoColors.toDarkColorScheme()
        } else {
            kardoColors.toLightColorScheme()
        }
    }
    val materialTypography = remember(style) {
        kardoTypography.toMaterialTypography()
    }

    CompositionLocalProvider(
        LocalKardoColors provides kardoColors,
        LocalKardoTypography provides kardoTypography,
        LocalKardoShapes provides DefaultKardoShapes,
        LocalKardoSpacing provides DefaultKardoSpacing,
        LocalKardoBorderWidth provides DefaultKardoBorderWidth,
        LocalKardoElevation provides DefaultKardoElevation
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            content = content
        )
    }
}
