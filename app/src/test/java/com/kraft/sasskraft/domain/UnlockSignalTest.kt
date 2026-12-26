/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class UnlockSignalTest {

    @Test
    fun morning_boundaries() {
        assertEquals(TriggerKind.MORNING, unlockTrigger(5 * 60))
        assertEquals(TriggerKind.MORNING, unlockTrigger(7 * 60 + 30))
        assertEquals(TriggerKind.MORNING, unlockTrigger(10 * 60 + 59))
        assertEquals(TriggerKind.UNLOCK, unlockTrigger(11 * 60))
    }

    @Test
    fun late_night_boundaries() {
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(23 * 60))
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(23 * 60 + 59))
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(0))
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(4 * 60 + 59))
        assertEquals(TriggerKind.MORNING, unlockTrigger(5 * 60))
    }

    @Test
    fun daytime_is_plain_unlock() {
        assertEquals(TriggerKind.UNLOCK, unlockTrigger(11 * 60))
        assertEquals(TriggerKind.UNLOCK, unlockTrigger(15 * 60))
        assertEquals(TriggerKind.UNLOCK, unlockTrigger(22 * 60 + 59))
    }

    @Test
    fun out_of_range_minutes_are_clamped() {
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(-10))
        assertEquals(TriggerKind.LATE_NIGHT, unlockTrigger(99999))
    }

    @Test
    fun custom_windows_move_the_boundaries() {
        // Morning moved to 06:00-08:00, late night to 00:00-03:00.
        assertEquals(
            TriggerKind.MORNING,
            unlockTrigger(6 * 60, morningStartMinute = 6 * 60, morningEndMinute = 8 * 60),
        )
        assertEquals(
            TriggerKind.UNLOCK,
            unlockTrigger(5 * 60 + 30, morningStartMinute = 6 * 60, morningEndMinute = 8 * 60),
        )
        assertEquals(
            TriggerKind.UNLOCK,
            unlockTrigger(8 * 60, morningStartMinute = 6 * 60, morningEndMinute = 8 * 60),
        )
        assertEquals(
            TriggerKind.LATE_NIGHT,
            unlockTrigger(2 * 60 + 59, lateNightStartMinute = 0, lateNightEndMinute = 3 * 60),
        )
        assertEquals(
            TriggerKind.UNLOCK,
            unlockTrigger(3 * 60, lateNightStartMinute = 0, lateNightEndMinute = 3 * 60),
        )
    }
}
