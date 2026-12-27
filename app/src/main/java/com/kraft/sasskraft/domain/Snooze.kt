/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** The three fixed snooze durations offered in the app (the notification keeps 1h). */
const val SNOOZE_QUARTER_HOUR_MILLIS = 15 * 60 * 1000L
const val SNOOZE_ONE_HOUR_MILLIS = 60 * 60 * 1000L
const val SNOOZE_FOUR_HOURS_MILLIS = 4 * 60 * 60 * 1000L

/** Every fixed snooze choice, shortest first. */
val SNOOZE_DURATIONS: List<Long> = listOf(
    SNOOZE_QUARTER_HOUR_MILLIS,
    SNOOZE_ONE_HOUR_MILLIS,
    SNOOZE_FOUR_HOURS_MILLIS,
)

/**
 * When a pause should end: the next time the clock reaches [untilMinuteOfDay].
 *
 * [minuteOfDay] is the current minute of the day and [atMillis] is the current wall
 * clock. The result is the top of that minute. If the clock is already at the target
 * minute, the pause runs until tomorrow's — "pause until 07:00" at 07:00 means a full
 * day, not zero seconds.
 */
fun pauseUntilNextMinute(atMillis: Long, minuteOfDay: Int, untilMinuteOfDay: Int): Long {
    val now = minuteOfDay.coerceIn(0, 1439)
    val until = untilMinuteOfDay.coerceIn(0, 1439)
    val delta = ((until - now) % 1440 + 1440) % 1440
    val minutes = if (delta == 0) 1440 else delta
    val minuteStart = atMillis - atMillis % 60_000L
    return minuteStart + minutes * 60_000L
}
