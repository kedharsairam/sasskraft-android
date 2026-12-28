/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatterySignalTest {

    private fun reading(
        percent: Int,
        plugged: Boolean = false,
        full: Boolean = false,
        tempC: Float? = 30f,
    ) = BatteryReading(percent = percent, plugged = plugged, full = full, temperatureC = tempC)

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
    fun unplugging_while_not_full_fires_charging_stopped() {
        assertEquals(
            TriggerKind.CHARGING_STOPPED,
            batteryTrigger(reading(40, plugged = true), reading(40, plugged = false)),
        )
        assertNull(batteryTrigger(reading(40, plugged = false), reading(39, plugged = false)))
    }

    @Test
    fun unplugging_when_full_is_silent() {
        assertNull(
            batteryTrigger(
                reading(100, plugged = true, full = true),
                reading(100, plugged = false),
            ),
        )
    }

    @Test
    fun dropping_to_critical_while_unplugged_fires_once() {
        val critical = reading(5, plugged = false)
        assertEquals(TriggerKind.BATTERY_CRITICAL, batteryTrigger(reading(6), critical))
        assertNull(batteryTrigger(critical, reading(4, plugged = false)))
    }

    @Test
    fun critical_outranks_low_when_both_thresholds_cross_in_one_reading() {
        // 20% → 5% crosses the low (15%) and critical (5%) thresholds at once.
        assertEquals(TriggerKind.BATTERY_CRITICAL, batteryTrigger(reading(20), reading(5, plugged = false)))
        assertEquals(TriggerKind.BATTERY_LOW, batteryTrigger(reading(20), reading(6, plugged = false)))
    }

    @Test
    fun critical_while_plugged_does_not_fire() {
        assertNull(batteryTrigger(reading(10, plugged = true), reading(5, plugged = true)))
    }

    @Test
    fun custom_critical_threshold_moves_the_floor() {
        assertEquals(
            TriggerKind.BATTERY_CRITICAL,
            batteryTrigger(reading(12), reading(9), criticalPercent = 10),
        )
        assertEquals(
            TriggerKind.BATTERY_LOW,
            batteryTrigger(reading(16), reading(9), lowPercent = 15, criticalPercent = 5),
        )
    }

    @Test
    fun crossing_the_hot_threshold_fires_once() {
        assertEquals(
            TriggerKind.BATTERY_HOT,
            batteryTrigger(reading(60, tempC = 39.9f), reading(60, tempC = 40f)),
        )
        assertNull(batteryTrigger(reading(60, tempC = 40f), reading(60, tempC = 41.5f)))
    }

    @Test
    fun hot_fires_again_after_cooling_below_the_threshold() {
        val hot = reading(60, tempC = 41f)
        val cool = reading(60, tempC = 38f)
        assertNull(batteryTrigger(hot, cool))
        assertEquals(TriggerKind.BATTERY_HOT, batteryTrigger(cool, reading(60, tempC = 40.2f)))
    }

    @Test
    fun missing_temperature_is_not_hot_but_the_first_hot_reading_fires() {
        assertNull(batteryTrigger(reading(60, tempC = null), reading(60, tempC = null)))
        assertEquals(TriggerKind.BATTERY_HOT, batteryTrigger(reading(60, tempC = null), reading(60, tempC = 45f)))
    }

    @Test
    fun custom_low_threshold_fires_earlier() {
        assertEquals(
            TriggerKind.BATTERY_LOW,
            batteryTrigger(reading(30), reading(25), lowPercent = 25),
        )
        assertNull(batteryTrigger(reading(30), reading(25), lowPercent = 15))
    }

    @Test
    fun custom_hot_threshold_fires_later() {
        val warm = reading(60, tempC = 44.9f)
        assertNull(batteryTrigger(reading(60, tempC = 39f), warm, hotC = 45f))
        assertEquals(
            TriggerKind.BATTERY_HOT,
            batteryTrigger(reading(60, tempC = 39f), reading(60, tempC = 45f), hotC = 45f),
        )
    }

    @Test
    fun hot_outranks_other_edges_in_the_same_reading() {
        val hotAndFull = reading(100, plugged = true, full = true, tempC = 42f)
        assertEquals(
            TriggerKind.BATTERY_HOT,
            batteryTrigger(reading(99, plugged = true, tempC = 39f), hotAndFull),
        )
    }

    @Test
    fun cooling_below_the_hysteresis_fires_cooled() {
        val hot = reading(60, tempC = 41f)
        assertEquals(TriggerKind.BATTERY_COOLED, batteryTrigger(hot, reading(60, tempC = 36.9f)))
        // Inside the hysteresis band (above hotC - 3) the battery is not "cooled" yet.
        assertNull(batteryTrigger(hot, reading(60, tempC = 38f)))
        assertNull(batteryTrigger(reading(60, tempC = 40.5f), reading(60, tempC = 39.5f)))
    }

    @Test
    fun cooling_requires_a_previous_hot_reading() {
        assertNull(batteryTrigger(reading(60, tempC = 30f), reading(60, tempC = 20f)))
    }

    @Test
    fun hot_fires_again_after_the_cooled_edge() {
        val hot = reading(50, tempC = 42f)
        val cooled = reading(50, tempC = 36f)
        assertEquals(TriggerKind.BATTERY_COOLED, batteryTrigger(hot, cooled))
        assertEquals(TriggerKind.BATTERY_HOT, batteryTrigger(cooled, reading(50, tempC = 40f)))
    }

    @Test
    fun cooling_uses_the_configured_hot_threshold() {
        // Hot threshold moved to 45 °C: cooled fires at or below 42 °C, not at 43 °C.
        val hot = reading(50, tempC = 46f)
        assertNull(batteryTrigger(hot, reading(50, tempC = 43f), hotC = 45f))
        assertEquals(
            TriggerKind.BATTERY_COOLED,
            batteryTrigger(hot, reading(50, tempC = 42f), hotC = 45f),
        )
    }

    @Test
    fun climbing_back_over_the_low_threshold_fires_recovered_once() {
        val low = reading(15, plugged = false)
        assertEquals(TriggerKind.BATTERY_RECOVERED, batteryTrigger(low, reading(16, plugged = false)))
        assertNull(batteryTrigger(reading(16, plugged = false), reading(17, plugged = false)))
    }

    @Test
    fun recovery_after_charging_past_low_fires_when_the_line_is_crossed() {
        assertEquals(TriggerKind.CHARGING_STARTED, batteryTrigger(reading(10), reading(10, plugged = true)))
        assertNull(batteryTrigger(reading(10, plugged = true), reading(15, plugged = true)))
        assertEquals(
            TriggerKind.BATTERY_RECOVERED,
            batteryTrigger(reading(15, plugged = true), reading(16, plugged = true)),
        )
    }

    @Test
    fun recovery_uses_the_configured_low_threshold() {
        assertEquals(
            TriggerKind.BATTERY_RECOVERED,
            batteryTrigger(reading(25), reading(26), lowPercent = 25),
        )
        assertNull(batteryTrigger(reading(26), reading(27), lowPercent = 25))
    }

    @Test
    fun dropping_further_while_low_is_not_a_recovery() {
        assertNull(batteryTrigger(reading(12), reading(11)))
    }
}
