/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun threshold_defaults_match_the_domain_constants() {
        val settings = Settings()
        assertEquals(DEFAULT_LOW_PERCENT, settings.lowBatteryPercent)
        assertEquals(DEFAULT_HOT_C, settings.hotBatteryC, 0.0001f)
    }

    @Test
    fun schedule_and_ringer_defaults() {
        val settings = Settings()
        assertEquals(SCHEDULED_MORNING_MINUTE, settings.scheduledMorningMinuteOfDay)
        assertEquals(SCHEDULED_NIGHT_MINUTE, settings.scheduledNightMinuteOfDay)
        assertTrue(settings.obeyRingerMode)
        assertFalse(settings.companionEnabled)
    }

    @Test
    fun voice_defaults_are_female_and_balanced() {
        val settings = Settings()
        assertEquals(VoicePack.FEMALE, settings.voice.voicePack)
        assertEquals(Persona.BALANCED, settings.voice.persona)
        assertNull(settings.voice.persona.tone)
        assertEquals(1.0f, settings.voice.speechVolume, 0.0001f)
    }

    @Test
    fun schedule_days_default_to_every_day() {
        val settings = Settings()
        assertEquals(ALL_DAYS_MASK, settings.scheduledMorningDays)
        assertEquals(ALL_DAYS_MASK, settings.scheduledNightDays)
    }

    @Test
    fun cooldown_for_uses_the_override_when_present_and_the_default_otherwise() {
        val settings = Settings(poolCooldownSeconds = mapOf("battery_low" to 45))
        assertEquals(45, settings.cooldownFor("battery_low", defaultSeconds = 1800))
        assertEquals(900, settings.cooldownFor("wifi_connected", defaultSeconds = 900))
    }

    @Test
    fun cooldown_for_never_goes_negative() {
        val settings = Settings(
            poolCooldownSeconds = mapOf("battery_low" to -10),
            globalCooldownSeconds = -5,
        )
        assertEquals(0, settings.cooldownFor("battery_low", defaultSeconds = 1800))
        assertEquals(0, settings.cooldownFor("wifi_connected", defaultSeconds = -5))
    }

    @Test
    fun a_zero_override_switches_the_pool_cooldown_off() {
        val settings = Settings(poolCooldownSeconds = mapOf("unlock" to 0))
        assertEquals(0, settings.cooldownFor("unlock", defaultSeconds = 14400))
    }

}
