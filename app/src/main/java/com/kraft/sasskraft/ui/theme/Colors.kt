/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kraft.ui.theme.KraftColorSchemes
import com.kraft.ui.tokens.KraftConstants

/**
 * The app's palette. The one place in the app where a colour literal is allowed.
 *
 * Accent: loud coral. SassKraft is a voice that talks back — the accent is warm and
 * cheeky rather than utility blue, so it reads as a character and not as another
 * instrument app. Every surface, separator and text colour comes from the foundation
 * (systemGrouped light, true-black OLED dark), so the grouped-list layout reads like an
 * Apple app in both schemes.
 *
 * The accent has two values. On the dark scheme #FF6B4A is 6.0:1 on the surface, so it
 * passes as text and as a fill. On the light scheme that same coral is only 2.8:1 on
 * white — fine for a decoration, unreadable for a chevron, a time button or a switch —
 * so the light scheme deepens the same hue to #C2411F (5.2:1 on white, 4.6:1 on the
 * grouped background, white label on top 5.2:1).
 */
object SassKraftColors {
    val Accent = Color(0xFFFF6B4A)
    val OnAccent = Color(0xFF260A04)
    val AccentLight = Color(0xFFC2411F)
    val OnAccentLight = Color(0xFFFFFFFF)

    /** Glyph colour on the coloured square icon tiles (settings-style leading icons). */
    val TileGlyph = Color(0xFFFFFFFF)

    /** Glyph for the bright tiles (green, orange, teal) where white is only ~2:1. */
    val TileGlyphOnBright = Color(0xFF1C1C1E)

    /**
     * State colours with a dark and a light value. The aurora tones are tuned for the
     * black OLED background; on white they wash out, so the light variants deepen the
     * hue until the visualizer and state copy clear 4.5:1.
     */
    fun listening(dark: Boolean) = if (dark) Color(0xFF30D158) else Color(0xFF1E7B34)

    fun paused(dark: Boolean) = if (dark) Color(0xFFFF9F0A) else Color(0xFFA85A00)

    fun muted(dark: Boolean) = if (dark) Color(0xFFFF453A) else Color(0xFFC9302A)

    /** Picks the glyph for an icon tile by the tile's own luminance. */
    fun tileGlyph(color: Color): Color =
        if (color.luminance() > TILE_BRIGHT_LUMINANCE) TileGlyphOnBright else TileGlyph

    private const val TILE_BRIGHT_LUMINANCE = 0.3f

    fun dark() = darkColorScheme(
        primary = Accent,
        onPrimary = OnAccent,
        primaryContainer = Accent.copy(alpha = KraftConstants.ContainerAlpha),
        onPrimaryContainer = Accent,
        secondary = Accent,
        onSecondary = OnAccent,
        secondaryContainer = Accent.copy(alpha = KraftConstants.ContainerAlpha),
        onSecondaryContainer = Accent,
        tertiary = KraftColorSchemes.Dark.tertiary,
        onTertiary = KraftColorSchemes.Dark.onTertiary,
        error = KraftColorSchemes.Dark.error,
        onError = KraftColorSchemes.Dark.onError,
        errorContainer = KraftColorSchemes.Dark.errorContainer,
        onErrorContainer = KraftColorSchemes.Dark.onErrorContainer,
        background = KraftColorSchemes.Dark.background,
        onBackground = KraftColorSchemes.Dark.onBackground,
        surface = KraftColorSchemes.Dark.surface,
        onSurface = KraftColorSchemes.Dark.onSurface,
        surfaceVariant = KraftColorSchemes.Dark.surfaceVariant,
        onSurfaceVariant = KraftColorSchemes.Dark.onSurfaceVariant,
        surfaceContainerLowest = KraftColorSchemes.Dark.surfaceContainerLowest,
        surfaceContainerLow = KraftColorSchemes.Dark.surfaceContainerLow,
        surfaceContainer = KraftColorSchemes.Dark.surfaceContainer,
        surfaceContainerHigh = KraftColorSchemes.Dark.surfaceContainerHigh,
        surfaceContainerHighest = KraftColorSchemes.Dark.surfaceContainerHighest,
        outline = KraftColorSchemes.Dark.outline,
        outlineVariant = KraftColorSchemes.Dark.outlineVariant,
        inverseSurface = KraftColorSchemes.Dark.inverseSurface,
        inverseOnSurface = KraftColorSchemes.Dark.inverseOnSurface,
        inversePrimary = Accent,
        scrim = KraftColorSchemes.Dark.scrim,
    )

    fun light() = lightColorScheme(
        primary = AccentLight,
        onPrimary = OnAccentLight,
        primaryContainer = AccentLight.copy(alpha = KraftConstants.ContainerAlpha),
        onPrimaryContainer = AccentLight,
        secondary = AccentLight,
        onSecondary = OnAccentLight,
        secondaryContainer = AccentLight.copy(alpha = KraftConstants.ContainerAlpha),
        onSecondaryContainer = AccentLight,
        tertiary = KraftColorSchemes.Light.tertiary,
        onTertiary = KraftColorSchemes.Light.onTertiary,
        error = KraftColorSchemes.Light.error,
        onError = KraftColorSchemes.Light.onError,
        errorContainer = KraftColorSchemes.Light.errorContainer,
        onErrorContainer = KraftColorSchemes.Light.onErrorContainer,
        background = KraftColorSchemes.Light.background,
        onBackground = KraftColorSchemes.Light.onBackground,
        surface = KraftColorSchemes.Light.surface,
        onSurface = KraftColorSchemes.Light.onSurface,
        surfaceVariant = KraftColorSchemes.Light.surfaceVariant,
        onSurfaceVariant = KraftColorSchemes.Light.onSurfaceVariant,
        surfaceContainerLowest = KraftColorSchemes.Light.surfaceContainerLowest,
        surfaceContainerLow = KraftColorSchemes.Light.surfaceContainerLow,
        surfaceContainer = KraftColorSchemes.Light.surfaceContainer,
        surfaceContainerHigh = KraftColorSchemes.Light.surfaceContainerHigh,
        surfaceContainerHighest = KraftColorSchemes.Light.surfaceContainerHighest,
        outline = KraftColorSchemes.Light.outline,
        outlineVariant = KraftColorSchemes.Light.outlineVariant,
        inverseSurface = KraftColorSchemes.Light.inverseSurface,
        inverseOnSurface = KraftColorSchemes.Light.inverseOnSurface,
        inversePrimary = AccentLight,
        scrim = KraftColorSchemes.Light.scrim,
    )

    fun scheme(dark: Boolean) = if (dark) dark() else light()
}
