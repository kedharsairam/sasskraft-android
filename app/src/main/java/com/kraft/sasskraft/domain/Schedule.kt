/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** Default times for the two daily clock triggers: 08:00 and 23:30. */
const val SCHEDULED_MORNING_MINUTE = 8 * 60
const val SCHEDULED_NIGHT_MINUTE = 23 * 60 + 30

/**
 * How late a scheduled alarm may arrive and still speak. AlarmManager's allow-while-idle
 * alarm can slip during Doze; a nudge half an hour late still reads as "it's 08:00" or
 * "it's 23:30", an hour late does not.
 */
const val SCHEDULE_GRACE_MINUTES = 30

/**
 * A seven-bit day mask, bit 0 = Monday … bit 6 = Sunday (ISO order, matching
 * [DayOfWeek.getValue]). [ALL_DAYS_MASK] is the default: every day.
 */
const val ALL_DAYS_MASK = 0b111_1111

/** The bit for [day] inside a day mask, e.g. Monday is `0b000_0001`. */
fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

/** True when [day] is switched on in [daysMask]. */
fun maskHasDay(daysMask: Int, day: DayOfWeek): Boolean = (daysMask and dayBit(day)) != 0

/**
 * One daily clock trigger: the minute of day it fires at and the days it fires on.
 * [daysMask] == 0 means the slot is switched off for every day.
 */
data class ScheduleSlot(val kind: TriggerKind, val minuteOfDay: Int, val daysMask: Int = ALL_DAYS_MASK)

fun scheduleSlots(settings: Settings): List<ScheduleSlot> = listOf(
    ScheduleSlot(
        TriggerKind.SCHEDULED_MORNING,
        settings.scheduledMorningMinuteOfDay,
        settings.scheduledMorningDays,
    ),
    ScheduleSlot(
        TriggerKind.SCHEDULED_NIGHT,
        settings.scheduledNightMinuteOfDay,
        settings.scheduledNightDays,
    ),
)

/** True when [nowMillis] falls on a day switched on in [daysMask]. */
fun isScheduledDay(
    nowMillis: Long,
    daysMask: Int,
    zone: ZoneId = ZoneId.systemDefault(),
): Boolean = maskHasDay(daysMask, Instant.ofEpochMilli(nowMillis).atZone(zone).dayOfWeek)

/**
 * The next wall-clock instant strictly after [nowMillis] at [minuteOfDay] in [zone] on a
 * day allowed by [daysMask]. Pure, so the "tomorrow" wrap and the weekday skip are
 * unit-tested instead of discovered at midnight. Returns [Long.MAX_VALUE] when no day is
 * switched on — callers are expected to check the mask and cancel the alarm first.
 */
fun nextScheduleOccurrence(
    nowMillis: Long,
    minuteOfDay: Int,
    zone: ZoneId = ZoneId.systemDefault(),
    daysMask: Int = ALL_DAYS_MASK,
): Long {
    if (daysMask and ALL_DAYS_MASK == 0) return Long.MAX_VALUE
    val minute = minuteOfDay.coerceIn(0, 1439)
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    for (offset in 0..7) {
        val date = now.toLocalDate().plusDays(offset.toLong())
        if (!maskHasDay(daysMask, date.dayOfWeek)) continue
        val candidate = date.atTime(minute / 60, minute % 60).atZone(zone)
        if (candidate.toInstant().toEpochMilli() > nowMillis) return candidate.toInstant().toEpochMilli()
    }
    return Long.MAX_VALUE
}

/**
 * True when [nowMillis] is within [graceMinutes] after [minuteOfDay] (wrapping midnight).
 * Used by the service to ignore an alarm that Doze delayed past the point of being useful.
 */
fun withinScheduleGrace(
    nowMillis: Long,
    minuteOfDay: Int,
    zone: ZoneId = ZoneId.systemDefault(),
    graceMinutes: Int = SCHEDULE_GRACE_MINUTES,
): Boolean {
    val minute = minuteOfDay.coerceIn(0, 1439)
    val local = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalTime()
    val nowMinute = local.hour * 60 + local.minute
    val delta = ((nowMinute - minute) % 1440 + 1440) % 1440
    return delta <= graceMinutes.coerceAtLeast(0)
}

/** Short day label for the day-chips row: "Mon", "Tue", … in the given locale. */
fun dayShortLabel(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
    day.getDisplayName(TextStyle.SHORT, locale)

/** A single-letter day label, for the compact day-chips row. */
fun dayLetterLabel(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
    day.getDisplayName(TextStyle.NARROW, locale)
