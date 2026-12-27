/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkSignalsTest {

    @Test
    fun wifi_first_reading_is_a_baseline_and_never_fires() {
        assertNull(wifiTrigger(previousConnected = null, currentConnected = true))
        assertNull(wifiTrigger(previousConnected = null, currentConnected = false))
    }

    @Test
    fun wifi_unchanged_state_never_fires() {
        assertNull(wifiTrigger(previousConnected = false, currentConnected = false))
        assertNull(wifiTrigger(previousConnected = true, currentConnected = true))
    }

    @Test
    fun wifi_connecting_fires_connected() {
        assertEquals(
            TriggerKind.WIFI_CONNECTED,
            wifiTrigger(previousConnected = false, currentConnected = true),
        )
    }

    @Test
    fun wifi_dropping_fires_disconnected() {
        assertEquals(
            TriggerKind.WIFI_DISCONNECTED,
            wifiTrigger(previousConnected = true, currentConnected = false),
        )
    }

    @Test
    fun bluetooth_first_reading_is_a_baseline_and_never_fires() {
        assertNull(bluetoothTrigger(previousConnected = null, currentConnected = true))
        assertNull(bluetoothTrigger(previousConnected = null, currentConnected = false))
    }

    @Test
    fun bluetooth_unchanged_state_never_fires() {
        assertNull(bluetoothTrigger(previousConnected = false, currentConnected = false))
        assertNull(bluetoothTrigger(previousConnected = true, currentConnected = true))
    }

    @Test
    fun bluetooth_connecting_fires_connected() {
        assertEquals(
            TriggerKind.BLUETOOTH_CONNECTED,
            bluetoothTrigger(previousConnected = false, currentConnected = true),
        )
    }

    @Test
    fun bluetooth_dropping_fires_disconnected() {
        assertEquals(
            TriggerKind.BLUETOOTH_DISCONNECTED,
            bluetoothTrigger(previousConnected = true, currentConnected = false),
        )
    }

    @Test
    fun screen_on_only_fires_inside_the_late_night_window() {
        assertNull(screenOnTrigger(12 * 60))
        assertNull(screenOnTrigger(22 * 60 + 59))
        assertNull(screenOnTrigger(5 * 60))
        assertEquals(TriggerKind.SCREEN_ON_LATE, screenOnTrigger(23 * 60))
        assertEquals(TriggerKind.SCREEN_ON_LATE, screenOnTrigger(0))
        assertEquals(TriggerKind.SCREEN_ON_LATE, screenOnTrigger(4 * 60 + 59))
    }

    @Test
    fun screen_on_honours_a_moved_late_night_window() {
        // Late night narrowed to 01:00-03:00.
        assertNull(screenOnTrigger(0, lateNightStartMinute = 60, lateNightEndMinute = 180))
        assertEquals(
            TriggerKind.SCREEN_ON_LATE,
            screenOnTrigger(2 * 60, lateNightStartMinute = 60, lateNightEndMinute = 180),
        )
    }
}
