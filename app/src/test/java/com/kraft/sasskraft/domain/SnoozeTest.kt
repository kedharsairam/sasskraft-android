/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SnoozeTest {

    private val at = 10 * 60 * 60 * 1000L + 30_000L // 10:00:30

    @Test
    fun earlier_target_wraps_to_tomorrow_from_the_top_of_the_minute() {
        val until = pauseUntilNextMinute(at, minuteOfDay = 10 * 60, untilMinuteOfDay = 7 * 60 + 30)
        // 7:30 is earlier than 10:00, so it wraps to tomorrow: 21 h 30 min from 10:00.
        val expected = at - at % 60_000L + (21 * 60 + 30) * 60_000L
        assertEquals(expected, until)
    }

    @Test
    fun evening_target_stays_on_the_same_day() {
        val until = pauseUntilNextMinute(at, minuteOfDay = 10 * 60, untilMinuteOfDay = 21 * 60)
        val expected = at - at % 60_000L + 11 * 60 * 60_000L
        assertEquals(expected, until)
    }

    @Test
    fun target_equal_to_now_means_a_full_day() {
        val until = pauseUntilNextMinute(at, minuteOfDay = 10 * 60, untilMinuteOfDay = 10 * 60)
        assertEquals(at - at % 60_000L + 24 * 60 * 60_000L, until)
    }

    @Test
    fun target_wrapping_past_midnight_lands_tomorrow() {
        val late = 23 * 60 * 60 * 1000L
        val until = pauseUntilNextMinute(late, minuteOfDay = 23 * 60, untilMinuteOfDay = 2 * 60)
        assertEquals(late + 3 * 60 * 60_000L, until)
    }
}
