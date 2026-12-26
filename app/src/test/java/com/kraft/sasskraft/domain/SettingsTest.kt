/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {

    private val wrap = Settings(quietStartMinuteOfDay = 22 * 60, quietEndMinuteOfDay = 7 * 60)

    @Test
    fun quiet_window_wraps_midnight() {
        assertTrue(wrap.isQuietAt(22 * 60))
        assertTrue(wrap.isQuietAt(23 * 60 + 59))
        assertTrue(wrap.isQuietAt(0))
        assertTrue(wrap.isQuietAt(6 * 60 + 59))
        assertFalse(wrap.isQuietAt(7 * 60))
        assertFalse(wrap.isQuietAt(12 * 60))
        assertFalse(wrap.isQuietAt(21 * 60 + 59))
    }

    @Test
    fun quiet_window_daytime() {
        val day = Settings(quietStartMinuteOfDay = 9 * 60, quietEndMinuteOfDay = 17 * 60)
        assertTrue(day.isQuietAt(9 * 60))
        assertFalse(day.isQuietAt(17 * 60))
        assertFalse(day.isQuietAt(8 * 60 + 59))
    }

    @Test
    fun disabled_quiet_hours_never_quiet() {
        assertFalse(Settings(quietHoursEnabled = false).isQuietAt(0))
        assertFalse(Settings(quietHoursEnabled = false).isQuietAt(23 * 60))
    }
}
