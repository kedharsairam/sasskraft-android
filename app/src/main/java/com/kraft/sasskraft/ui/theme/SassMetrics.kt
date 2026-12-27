/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Component geometry for the custom-drawn controls (switch, slider, day toggles) and
 * layout constraints (max content width, sheet grabber, large-title collapse, status
 * bars). These numbers are control metrics, not layout spacing, so they live apart
 * from the spacing rhythm — the lint gate recognises a file shaped like this one.
 */
internal object SassMetrics {
    val SwitchWidth = 52.dp
    val SwitchHeight = 31.dp
    val SwitchThumb = 27.dp
    val SwitchInset = 2.dp
    val ThumbElevation = 2.dp
    val SliderThumb = 28.dp
    val DayToggle = 36.dp
    val SheetHandleHeight = 5.dp
    val HeroRing = 1.5.dp
    val LargeTitleCollapse = 44.dp
    val ContentMaxWidth = 600.dp
}
