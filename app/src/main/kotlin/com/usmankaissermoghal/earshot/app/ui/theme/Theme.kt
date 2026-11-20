package com.usmankaissermoghal.earshot.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

internal val EarshotLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = LightTokens.primary,
        onPrimary = LightTokens.onPrimary,
        primaryContainer = LightTokens.primaryContainer,
        onPrimaryContainer = LightTokens.onPrimaryContainer,
        inversePrimary = LightTokens.inversePrimary,
        secondary = LightTokens.secondary,
        onSecondary = LightTokens.onSecondary,
        secondaryContainer = LightTokens.secondaryContainer,
        onSecondaryContainer = LightTokens.onSecondaryContainer,
        tertiary = LightTokens.tertiary,
        onTertiary = LightTokens.onTertiary,
        tertiaryContainer = LightTokens.tertiaryContainer,
        onTertiaryContainer = LightTokens.onTertiaryContainer,
        background = LightTokens.background,
        onBackground = LightTokens.onBackground,
        surface = LightTokens.surface,
        onSurface = LightTokens.onSurface,
        surfaceVariant = LightTokens.surfaceVariant,
        onSurfaceVariant = LightTokens.onSurfaceVariant,
        surfaceTint = LightTokens.surfaceTint,
        inverseSurface = LightTokens.inverseSurface,
        inverseOnSurface = LightTokens.inverseOnSurface,
        error = LightTokens.error,
        onError = LightTokens.onError,
        errorContainer = LightTokens.errorContainer,
        onErrorContainer = LightTokens.onErrorContainer,
        outline = LightTokens.outline,
        outlineVariant = LightTokens.outlineVariant,
        scrim = LightTokens.scrim,
        surfaceBright = LightTokens.surfaceBright,
        surfaceDim = LightTokens.surfaceDim,
        surfaceContainerLowest = LightTokens.surfaceContainerLowest,
        surfaceContainerLow = LightTokens.surfaceContainerLow,
        surfaceContainer = LightTokens.surfaceContainer,
        surfaceContainerHigh = LightTokens.surfaceContainerHigh,
        surfaceContainerHighest = LightTokens.surfaceContainerHighest,
    )

internal val EarshotDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = DarkTokens.primary,
        onPrimary = DarkTokens.onPrimary,
        primaryContainer = DarkTokens.primaryContainer,
        onPrimaryContainer = DarkTokens.onPrimaryContainer,
        inversePrimary = DarkTokens.inversePrimary,
        secondary = DarkTokens.secondary,
        onSecondary = DarkTokens.onSecondary,
        secondaryContainer = DarkTokens.secondaryContainer,
        onSecondaryContainer = DarkTokens.onSecondaryContainer,
        tertiary = DarkTokens.tertiary,
        onTertiary = DarkTokens.onTertiary,
        tertiaryContainer = DarkTokens.tertiaryContainer,
        onTertiaryContainer = DarkTokens.onTertiaryContainer,
        background = DarkTokens.background,
        onBackground = DarkTokens.onBackground,
        surface = DarkTokens.surface,
        onSurface = DarkTokens.onSurface,
        surfaceVariant = DarkTokens.surfaceVariant,
        onSurfaceVariant = DarkTokens.onSurfaceVariant,
        surfaceTint = DarkTokens.surfaceTint,
        inverseSurface = DarkTokens.inverseSurface,
        inverseOnSurface = DarkTokens.inverseOnSurface,
        error = DarkTokens.error,
        onError = DarkTokens.onError,
        errorContainer = DarkTokens.errorContainer,
        onErrorContainer = DarkTokens.onErrorContainer,
        outline = DarkTokens.outline,
        outlineVariant = DarkTokens.outlineVariant,
        scrim = DarkTokens.scrim,
        surfaceBright = DarkTokens.surfaceBright,
        surfaceDim = DarkTokens.surfaceDim,
        surfaceContainerLowest = DarkTokens.surfaceContainerLowest,
        surfaceContainerLow = DarkTokens.surfaceContainerLow,
        surfaceContainer = DarkTokens.surfaceContainer,
        surfaceContainerHigh = DarkTokens.surfaceContainerHigh,
        surfaceContainerHighest = DarkTokens.surfaceContainerHighest,
    )

/**
 * Project theme over Material 3. Follows the system light/dark setting; there is no in-app theme
 * switch because ADR 0010 makes depth, not theme, the user's choice.
 */
@Composable
fun EarshotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EarshotDarkColorScheme else EarshotLightColorScheme,
        typography = EarshotTypography,
        content = content,
    )
}

// Material 3's own scale (body 16sp, secondary 14sp, labels 12sp), per docs/03-design-system.md
// "Sizing is Material 3's". The Outfit family on the canvas is deferred: shipping a font adds a file
// and a licence line to THIRD-PARTY.md, and no text exists yet to set in it.
internal val EarshotTypography: Typography = Typography()
