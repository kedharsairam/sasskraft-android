/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import java.time.Instant
import java.time.ZoneId

/** Default times for the two daily clock triggers: 08:00 and 23:30. */
const val SCHEDULED_MORNING_MINUTE = 8 * 60
const val SCHEDULED_NIGHT_MINUTE = 23 * 60 + 30

/**
 * How late a scheduled alarm may arrive and still speak. AlarmManager's allow-while-idle
 * alarm can slip during Doze; a nudge half an hour late still reads as "it's 08:00" or
 * "it's 23:30", an hour late does not.
 */
const val SCHEDULE_GRACE_MINUTES = 30

/** One daily clock trigger and the minute of day it fires at. */
data class ScheduleSlot(val kind: TriggerKind, val minuteOfDay: Int)

fun scheduleSlots(settings: Settings): List<ScheduleSlot> = listOf(
    ScheduleSlot(TriggerKind.SCHEDULED_MORNING, settings.scheduledMorningMinuteOfDay),
    ScheduleSlot(TriggerKind.SCHEDULED_NIGHT, settings.scheduledNightMinuteOfDay),
)

/**
 * The next wall-clock instant strictly after [nowMillis] at [minuteOfDay] in [zone].
 * Pure, so the "tomorrow" wrap is unit-tested instead of discovered at midnight.
 */
fun nextScheduleOccurrence(
    nowMillis: Long,
    minuteOfDay: Int,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val minute = minuteOfDay.coerceIn(0, 1439)
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val today = now.toLocalDate().atTime(minute / 60, minute % 60).atZone(zone)
    val candidate = if (today.toInstant().toEpochMilli() > nowMillis) today else today.plusDays(1)
    return candidate.toInstant().toEpochMilli()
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
