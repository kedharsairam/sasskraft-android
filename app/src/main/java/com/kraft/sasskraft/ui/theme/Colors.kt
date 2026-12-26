/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.kraft.ui.theme.KraftColorSchemes

/**
 * The app's palette. The one place in the app where a colour literal is allowed.
 *
 * Accent: loud coral. SassKraft is a voice that talks back — the accent is warm and
 * cheeky rather than utility blue, so it reads as a character and not as another
 * instrument app. Surfaces come from the foundation.
 */
object SassKraftColors {
    val Accent = Color(0xFFFF6B4A)
    val OnAccent = Color(0xFF260A04)

    fun scheme(dark: Boolean) = if (dark) {
        darkColorScheme(
            primary = Accent,
            onPrimary = OnAccent,
            background = KraftColorSchemes.Dark.background,
            surface = KraftColorSchemes.Dark.surface,
            surfaceVariant = KraftColorSchemes.Dark.surfaceVariant,
            onSurface = KraftColorSchemes.Dark.onSurface,
            onSurfaceVariant = KraftColorSchemes.Dark.onSurfaceVariant,
            outline = KraftColorSchemes.Dark.outline,
            error = KraftColorSchemes.Dark.error,
        )
    } else {
        lightColorScheme(
            primary = Accent,
            onPrimary = OnAccent,
            background = KraftColorSchemes.Light.background,
            surface = KraftColorSchemes.Light.surface,
            surfaceVariant = KraftColorSchemes.Light.surfaceVariant,
            onSurface = KraftColorSchemes.Light.onSurface,
            onSurfaceVariant = KraftColorSchemes.Light.onSurfaceVariant,
            outline = KraftColorSchemes.Light.outline,
            error = KraftColorSchemes.Light.error,
        )
    }
}
