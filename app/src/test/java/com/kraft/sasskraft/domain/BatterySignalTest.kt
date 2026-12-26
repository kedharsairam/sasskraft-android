/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatterySignalTest {

    private fun reading(percent: Int, plugged: Boolean = false, full: Boolean = false) =
        BatteryReading(percent = percent, plugged = plugged, full = full)

    @Test
    fun first_reading_is_baseline() {
        assertNull(batteryTrigger(null, reading(5, plugged = false)))
        assertNull(batteryTrigger(null, reading(100, plugged = true, full = true)))
    }

    @Test
    fun dropping_to_low_while_unplugged_fires_once() {
        val low = reading(15, plugged = false)
        assertEquals(TriggerKind.BATTERY_LOW, batteryTrigger(reading(16), low))
        assertNull(batteryTrigger(low, reading(14, plugged = false)))
    }

    @Test
    fun low_while_plugged_does_not_fire() {
        assertNull(batteryTrigger(reading(20, plugged = true), reading(5, plugged = true)))
    }

    @Test
    fun becoming_full_fires() {
        assertEquals(
            TriggerKind.BATTERY_FULL,
            batteryTrigger(reading(99, plugged = true), reading(100, plugged = true, full = true)),
        )
        assertNull(
            batteryTrigger(
                reading(100, plugged = true, full = true),
                reading(100, plugged = true, full = true),
            ),
        )
    }

    @Test
    fun charger_going_in_fires() {
        assertEquals(
            TriggerKind.CHARGING_STARTED,
            batteryTrigger(reading(40, plugged = false), reading(40, plugged = true)),
        )
        assertNull(batteryTrigger(reading(40, plugged = true), reading(41, plugged = true)))
    }

    @Test
    fun unplugging_is_silent() {
        assertNull(batteryTrigger(reading(40, plugged = true), reading(40, plugged = false)))
    }
}
