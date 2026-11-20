package com.usmankaissermoghal.earshot.app.ui.theme

import androidx.compose.ui.graphics.Color

// Design tokens, one file (docs/03-design-system.md "Implementation").
//
// Generated, not hand-picked: Material's own colour algorithm (the one behind Material Theme
// Builder, 2021 tonal-spot spec) run on one seed, #4C56A8, the primary accent of the Expressive
// direction on the design canvas. Its onSurface (#1B1B21) is the canvas's text colour exactly, which
// is the check that this mirrors the canvas rather than inventing a second palette.
//
// ADR 0010 asks for a restrained theme: a calm neutral ground and one accent. Dynamic colour from the
// wallpaper is therefore not used; it would make the certainty marks mean something different on
// every phone.
//
// NOT here yet, on purpose: the certainty-state colours (proposed, unsure, conflict, gap) and the
// category palette. They are specified by the design canvas work package (D1) and need a contrast
// check against both surfaces before they exist.

internal object LightTokens {
    val primary = Color(0xFF535A92)
    val onPrimary = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFFDFE0FF)
    val onPrimaryContainer = Color(0xFF3C4279)
    val inversePrimary = Color(0xFFBCC2FF)
    val secondary = Color(0xFF5B5D72)
    val onSecondary = Color(0xFFFFFFFF)
    val secondaryContainer = Color(0xFFE0E0F9)
    val onSecondaryContainer = Color(0xFF444559)
    val tertiary = Color(0xFF77536C)
    val onTertiary = Color(0xFFFFFFFF)
    val tertiaryContainer = Color(0xFFFFD7EF)
    val onTertiaryContainer = Color(0xFF5E3C54)
    val background = Color(0xFFFBF8FF)
    val onBackground = Color(0xFF1B1B21)
    val surface = Color(0xFFFBF8FF)
    val onSurface = Color(0xFF1B1B21)
    val surfaceVariant = Color(0xFFE3E1EC)
    val onSurfaceVariant = Color(0xFF46464F)
    val surfaceTint = Color(0xFF535A92)
    val inverseSurface = Color(0xFF303036)
    val inverseOnSurface = Color(0xFFF2EFF7)
    val error = Color(0xFFBA1A1A)
    val onError = Color(0xFFFFFFFF)
    val errorContainer = Color(0xFFFFDAD6)
    val onErrorContainer = Color(0xFF93000A)
    val outline = Color(0xFF777680)
    val outlineVariant = Color(0xFFC7C5D0)
    val scrim = Color(0xFF000000)
    val surfaceBright = Color(0xFFFBF8FF)
    val surfaceDim = Color(0xFFDBD9E0)
    val surfaceContainerLowest = Color(0xFFFFFFFF)
    val surfaceContainerLow = Color(0xFFF5F2FA)
    val surfaceContainer = Color(0xFFEFEDF4)
    val surfaceContainerHigh = Color(0xFFEAE7EF)
    val surfaceContainerHighest = Color(0xFFE4E1E9)
}

internal object DarkTokens {
    val primary = Color(0xFFBCC2FF)
    val onPrimary = Color(0xFF252B61)
    val primaryContainer = Color(0xFF3C4279)
    val onPrimaryContainer = Color(0xFFDFE0FF)
    val inversePrimary = Color(0xFF535A92)
    val secondary = Color(0xFFC4C5DD)
    val onSecondary = Color(0xFF2D2F42)
    val secondaryContainer = Color(0xFF444559)
    val onSecondaryContainer = Color(0xFFE0E0F9)
    val tertiary = Color(0xFFE7B9D6)
    val onTertiary = Color(0xFF45263C)
    val tertiaryContainer = Color(0xFF5E3C54)
    val onTertiaryContainer = Color(0xFFFFD7EF)
    val background = Color(0xFF131318)
    val onBackground = Color(0xFFE4E1E9)
    val surface = Color(0xFF131318)
    val onSurface = Color(0xFFE4E1E9)
    val surfaceVariant = Color(0xFF46464F)
    val onSurfaceVariant = Color(0xFFC7C5D0)
    val surfaceTint = Color(0xFFBCC2FF)
    val inverseSurface = Color(0xFFE4E1E9)
    val inverseOnSurface = Color(0xFF303036)
    val error = Color(0xFFFFB4AB)
    val onError = Color(0xFF690005)
    val errorContainer = Color(0xFF93000A)
    val onErrorContainer = Color(0xFFFFDAD6)
    val outline = Color(0xFF91909A)
    val outlineVariant = Color(0xFF46464F)
    val scrim = Color(0xFF000000)
    val surfaceBright = Color(0xFF39393F)
    val surfaceDim = Color(0xFF131318)
    val surfaceContainerLowest = Color(0xFF0D0E13)
    val surfaceContainerLow = Color(0xFF1B1B21)
    val surfaceContainer = Color(0xFF1F1F25)
    val surfaceContainerHigh = Color(0xFF29292F)
    val surfaceContainerHighest = Color(0xFF34343A)
}
