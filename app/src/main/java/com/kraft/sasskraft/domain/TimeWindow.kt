/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * True when [minuteOfDay] lies in the half-open window [start, end).
 *
 * When end <= start the window wraps midnight (22:00 to 07:00 is the typical case).
 * Minutes outside 0..1439 are clamped so a bad preference can never crash a trigger.
 */
fun inMinuteWindow(minuteOfDay: Int, start: Int, end: Int): Boolean {
    val m = minuteOfDay.coerceIn(0, 1439)
    val s = start.coerceIn(0, 1439)
    val e = end.coerceIn(0, 1439)
    return if (s <= e) m in s until e else m >= s || m < e
}
