/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kraft.ui.tokens.KraftTypeScale

/**
 * The app's theme: foundation surfaces plus the coral accent, on the Kraft type scale
 * (SF Pro sizes on the system font, the Apple HIG hierarchy).
 */
@Composable
fun SassKraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SassKraftColors.scheme(darkTheme),
        typography = SassKraftTypography,
        content = content,
    )
}

private val SassKraftTypography = Typography(
    // Large Title — 34/41 Bold. Display sizes tighten slightly, the way the SF display
    // cut does: the larger the type, the closer the tracking.
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = KraftTypeScale.LargeTitle,
        lineHeight = 41.sp,
        letterSpacing = (-0.5).sp,
    ),
    // Title 1 — 28/34 Bold
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = KraftTypeScale.Title1,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp,
    ),
    // Title 2 — 22/28 SemiBold
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = KraftTypeScale.Title2,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    // Title 3 — 20/25 SemiBold
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = KraftTypeScale.Title3,
        lineHeight = 25.sp,
    ),
    // Headline — 17/22 SemiBold (inline nav title)
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = KraftTypeScale.Headline,
        lineHeight = 22.sp,
    ),
    // Callout — 16/21 SemiBold
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = KraftTypeScale.Callout,
        lineHeight = 21.sp,
    ),
    // Subheadline — 15/20 SemiBold
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = KraftTypeScale.Subheadline,
        lineHeight = 20.sp,
    ),
    // Body — 17/22 Normal
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = KraftTypeScale.Body,
        lineHeight = 22.sp,
    ),
    // Callout — 16/21 Normal
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = KraftTypeScale.Callout,
        lineHeight = 21.sp,
    ),
    // Subheadline — 15/20 Normal (footnotes, secondary text)
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = KraftTypeScale.Subheadline,
        lineHeight = 20.sp,
    ),
    // 15 Medium
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = KraftTypeScale.Subheadline,
        letterSpacing = 0.2.sp,
    ),
    // Footnote — 13 Medium (section headers)
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = KraftTypeScale.Footnote,
        letterSpacing = KraftTypeScale.LabelSpacing,
    ),
    // Caption 2 — 11 Medium (tab labels)
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = KraftTypeScale.Caption2,
        letterSpacing = 0.2.sp,
    ),
)
