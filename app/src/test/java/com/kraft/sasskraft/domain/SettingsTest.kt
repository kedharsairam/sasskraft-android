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

    @Test
    fun pause_is_active_until_its_deadline_only() {
        val settings = Settings(pausedUntilMillis = 5_000L)
        assertTrue(settings.isPausedAt(4_999L))
        assertFalse(settings.isPausedAt(5_000L))
        assertFalse(Settings().isPausedAt(1L))
    }

    @Test
    fun pool_switch_defaults_on_and_can_be_toggled_off() {
        val settings = Settings(disabledPools = setOf("late_night"))
        assertTrue(settings.isPoolEnabled("battery_low"))
        assertFalse(settings.isPoolEnabled("late_night"))
    }
}
