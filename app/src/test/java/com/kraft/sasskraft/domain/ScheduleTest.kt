/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleTest {

    // Fixed offset zone, no DST, so the arithmetic is exact.
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun later_today_when_the_minute_is_still_ahead() {
        val now = at(2026, 12, 27, 7, 0)
        assertEquals(at(2026, 12, 27, 8, 0), nextScheduleOccurrence(now, 8 * 60, zone))
    }

    @Test
    fun tomorrow_when_the_minute_has_passed() {
        val now = at(2026, 12, 27, 8, 1)
        assertEquals(at(2026, 12, 28, 8, 0), nextScheduleOccurrence(now, 8 * 60, zone))
    }

    @Test
    fun exactly_at_the_minute_schedules_the_next_day() {
        val now = at(2026, 12, 27, 8, 0)
        assertEquals(at(2026, 12, 28, 8, 0), nextScheduleOccurrence(now, 8 * 60, zone))
    }

    @Test
    fun late_night_slot_rolls_over_midnight() {
        val before = at(2026, 12, 27, 22, 0)
        assertEquals(at(2026, 12, 27, 23, 30), nextScheduleOccurrence(before, 23 * 60 + 30, zone))
        val after = at(2026, 12, 27, 23, 45)
        assertEquals(at(2026, 12, 28, 23, 30), nextScheduleOccurrence(after, 23 * 60 + 30, zone))
    }

    @Test
    fun out_of_range_minutes_are_clamped() {
        val noon = at(2026, 12, 27, 12, 0)
        assertEquals(at(2026, 12, 28, 0, 0), nextScheduleOccurrence(noon, -5, zone))
        assertEquals(at(2026, 12, 27, 23, 59), nextScheduleOccurrence(noon, 5000, zone))
    }

    @Test
    fun grace_accepts_on_time_and_late_within_the_limit() {
        assertTrue(withinScheduleGrace(at(2026, 12, 27, 8, 0), 8 * 60, zone))
        assertTrue(withinScheduleGrace(at(2026, 12, 27, 8, 30), 8 * 60, zone))
        assertFalse(withinScheduleGrace(at(2026, 12, 27, 8, 31), 8 * 60, zone))
        assertFalse(withinScheduleGrace(at(2026, 12, 27, 7, 59), 8 * 60, zone))
    }

    @Test
    fun grace_window_wraps_midnight() {
        assertTrue(withinScheduleGrace(at(2026, 12, 27, 23, 55), 23 * 60 + 30, zone))
        assertTrue(withinScheduleGrace(at(2026, 12, 28, 0, 0), 23 * 60 + 30, zone))
        assertFalse(withinScheduleGrace(at(2026, 12, 28, 0, 1), 23 * 60 + 30, zone))
        assertFalse(withinScheduleGrace(at(2026, 12, 27, 23, 0), 23 * 60 + 30, zone))
    }

    @Test
    fun slots_come_from_the_settings() {
        val settings = Settings(scheduledMorningMinuteOfDay = 6 * 60 + 15, scheduledNightMinuteOfDay = 22 * 60)
        val slots = scheduleSlots(settings)
        assertEquals(
            listOf(TriggerKind.SCHEDULED_MORNING, TriggerKind.SCHEDULED_NIGHT),
            slots.map { it.kind },
        )
        assertEquals(listOf(6 * 60 + 15, 22 * 60), slots.map { it.minuteOfDay })
    }

    @Test
    fun defaults_are_eight_and_half_past_eleven() {
        val slots = scheduleSlots(Settings())
        assertEquals(8 * 60, SCHEDULED_MORNING_MINUTE)
        assertEquals(23 * 60 + 30, SCHEDULED_NIGHT_MINUTE)
        assertEquals(listOf(8 * 60, 23 * 60 + 30), slots.map { it.minuteOfDay })
        assertEquals(listOf(ALL_DAYS_MASK, ALL_DAYS_MASK), slots.map { it.daysMask })
    }

    @Test
    fun slots_carry_the_configured_day_masks() {
        val monday = dayBit(java.time.DayOfWeek.MONDAY)
        val settings = Settings(scheduledMorningDays = monday, scheduledNightDays = dayBit(java.time.DayOfWeek.SUNDAY))
        val slots = scheduleSlots(settings)
        assertEquals(listOf(monday, dayBit(java.time.DayOfWeek.SUNDAY)), slots.map { it.daysMask })
    }

    @Test
    fun day_bits_follow_iso_order() {
        assertEquals(0b000_0001, dayBit(java.time.DayOfWeek.MONDAY))
        assertEquals(0b000_0010, dayBit(java.time.DayOfWeek.TUESDAY))
        assertEquals(0b100_0000, dayBit(java.time.DayOfWeek.SUNDAY))
        assertEquals(ALL_DAYS_MASK, java.time.DayOfWeek.entries.fold(0) { mask, day -> mask or dayBit(day) })
    }

    @Test
    fun mask_has_day_reads_the_right_bit() {
        val monWed = dayBit(java.time.DayOfWeek.MONDAY) or dayBit(java.time.DayOfWeek.WEDNESDAY)
        assertTrue(maskHasDay(monWed, java.time.DayOfWeek.MONDAY))
        assertFalse(maskHasDay(monWed, java.time.DayOfWeek.TUESDAY))
        assertTrue(maskHasDay(monWed, java.time.DayOfWeek.WEDNESDAY))
        assertFalse(maskHasDay(0, java.time.DayOfWeek.MONDAY))
    }

    @Test
    fun scheduled_day_check_uses_the_local_day() {
        // 2026-12-28 is a Monday, 2026-12-27 is a Sunday.
        val monday = dayBit(java.time.DayOfWeek.MONDAY)
        assertTrue(isScheduledDay(at(2026, 12, 28, 0, 0), monday, zone))
        assertFalse(isScheduledDay(at(2026, 12, 27, 23, 59), monday, zone))
        assertTrue(isScheduledDay(at(2026, 12, 27, 23, 59), ALL_DAYS_MASK, zone))
    }

    @Test
    fun a_weekday_only_slot_skips_the_weekend() {
        // Sunday 07:00, slot 08:00 Monday-Friday: next is Monday 2026-12-28 08:00.
        val weekdays = dayBit(java.time.DayOfWeek.MONDAY) or
            dayBit(java.time.DayOfWeek.TUESDAY) or
            dayBit(java.time.DayOfWeek.WEDNESDAY) or
            dayBit(java.time.DayOfWeek.THURSDAY) or
            dayBit(java.time.DayOfWeek.FRIDAY)
        val now = at(2026, 12, 27, 7, 0)
        assertEquals(
            at(2026, 12, 28, 8, 0),
            nextScheduleOccurrence(now, 8 * 60, zone, weekdays),
        )
    }

    @Test
    fun a_same_day_slot_still_fires_today_when_the_day_is_switched_on() {
        val monday = dayBit(java.time.DayOfWeek.MONDAY)
        // Monday 2026-12-28 07:00 → Monday 08:00.
        assertEquals(
            at(2026, 12, 28, 8, 0),
            nextScheduleOccurrence(at(2026, 12, 28, 7, 0), 8 * 60, zone, monday),
        )
        // Monday 09:00 → next Monday 2027-01-04 08:00.
        assertEquals(
            at(2027, 1, 4, 8, 0),
            nextScheduleOccurrence(at(2026, 12, 28, 9, 0), 8 * 60, zone, monday),
        )
    }

    @Test
    fun mid_week_mask_skips_the_days_not_selected() {
        val wednesday = dayBit(java.time.DayOfWeek.WEDNESDAY)
        // Monday 2026-12-28 07:00, Wednesday only → Wednesday 2026-12-30 08:00.
        assertEquals(
            at(2026, 12, 30, 8, 0),
            nextScheduleOccurrence(at(2026, 12, 28, 7, 0), 8 * 60, zone, wednesday),
        )
    }

    @Test
    fun an_empty_mask_has_no_next_occurrence() {
        assertEquals(Long.MAX_VALUE, nextScheduleOccurrence(at(2026, 12, 27, 7, 0), 8 * 60, zone, 0))
    }
}
