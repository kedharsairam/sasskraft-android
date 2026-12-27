/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** Morning window: an unlock here is the start of the day. */
const val MORNING_START_MINUTE = 5 * 60
const val MORNING_END_MINUTE = 11 * 60

/** Late-night window: an unlock here means someone should be asleep. */
const val LATE_NIGHT_START_MINUTE = 23 * 60
const val LATE_NIGHT_END_MINUTE = 5 * 60

/**
 * Classifies a screen unlock by the time of day it happened.
 *
 * Morning and late night are windows the user can move in Settings; the defaults are
 * 05:00-10:59 and 23:00-04:59. A window where end <= start wraps midnight. Everything
 * else is a plain unlock. Pure, so the boundaries are unit-tested instead of
 * discovered at 2 a.m.
 */
fun unlockTrigger(
    minuteOfDay: Int,
    morningStartMinute: Int = MORNING_START_MINUTE,
    morningEndMinute: Int = MORNING_END_MINUTE,
    lateNightStartMinute: Int = LATE_NIGHT_START_MINUTE,
    lateNightEndMinute: Int = LATE_NIGHT_END_MINUTE,
): TriggerKind {
    return when {
        inMinuteWindow(minuteOfDay, morningStartMinute, morningEndMinute) -> TriggerKind.MORNING
        inMinuteWindow(minuteOfDay, lateNightStartMinute, lateNightEndMinute) -> TriggerKind.LATE_NIGHT
        else -> TriggerKind.UNLOCK
    }
}

/**
 * Classifies a screen-on by the clock: only a screen waking inside the late-night window
 * fires ([TriggerKind.SCREEN_ON_LATE]); a daytime screen-on is silent. Uses the same
 * user-movable late-night window as [unlockTrigger].
 */
fun screenOnTrigger(
    minuteOfDay: Int,
    lateNightStartMinute: Int = LATE_NIGHT_START_MINUTE,
    lateNightEndMinute: Int = LATE_NIGHT_END_MINUTE,
): TriggerKind? {
    return if (inMinuteWindow(minuteOfDay, lateNightStartMinute, lateNightEndMinute)) {
        TriggerKind.SCREEN_ON_LATE
    } else {
        null
    }
}
