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
}
