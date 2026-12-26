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
 * 05:00-10:59 is the morning, 23:00-04:59 is late night, everything else is a plain
 * unlock. Pure, so the boundaries are unit-tested instead of discovered at 2 a.m.
 */
fun unlockTrigger(minuteOfDay: Int): TriggerKind {
    val m = minuteOfDay.coerceIn(0, 1439)
    return when {
        m in MORNING_START_MINUTE until MORNING_END_MINUTE -> TriggerKind.MORNING
        m >= LATE_NIGHT_START_MINUTE || m < LATE_NIGHT_END_MINUTE -> TriggerKind.LATE_NIGHT
        else -> TriggerKind.UNLOCK
    }
}
