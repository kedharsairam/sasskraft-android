/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToggleSignalTest {

    @Test
    fun power_saver_first_reading_is_a_baseline_and_never_fires() {
        assertNull(powerSaveTrigger(previousOn = null, currentOn = true))
        assertNull(powerSaveTrigger(previousOn = null, currentOn = false))
    }

    @Test
    fun power_saver_unchanged_state_never_fires() {
        assertNull(powerSaveTrigger(previousOn = false, currentOn = false))
        assertNull(powerSaveTrigger(previousOn = true, currentOn = true))
    }

    @Test
    fun power_saver_turning_on_fires_saver_on() {
        assertEquals(TriggerKind.BATTERY_SAVER_ON, powerSaveTrigger(previousOn = false, currentOn = true))
    }

    @Test
    fun power_saver_turning_off_fires_saver_off() {
        assertEquals(TriggerKind.BATTERY_SAVER_OFF, powerSaveTrigger(previousOn = true, currentOn = false))
    }

    @Test
    fun airplane_first_reading_is_a_baseline_and_never_fires() {
        assertNull(airplaneTrigger(previousOn = null, currentOn = true))
        assertNull(airplaneTrigger(previousOn = null, currentOn = false))
    }

    @Test
    fun airplane_unchanged_state_never_fires() {
        assertNull(airplaneTrigger(previousOn = false, currentOn = false))
        assertNull(airplaneTrigger(previousOn = true, currentOn = true))
    }

    @Test
    fun airplane_turning_on_fires_airplane_on() {
        assertEquals(TriggerKind.AIRPLANE_MODE_ON, airplaneTrigger(previousOn = false, currentOn = true))
    }

    @Test
    fun airplane_turning_off_fires_airplane_off() {
        assertEquals(TriggerKind.AIRPLANE_MODE_OFF, airplaneTrigger(previousOn = true, currentOn = false))
    }

    @Test
    fun vpn_first_reading_is_a_baseline_and_never_fires() {
        assertNull(vpnTrigger(previousConnected = null, currentConnected = true))
        assertNull(vpnTrigger(previousConnected = null, currentConnected = false))
    }

    @Test
    fun vpn_unchanged_state_never_fires() {
        assertNull(vpnTrigger(previousConnected = false, currentConnected = false))
        assertNull(vpnTrigger(previousConnected = true, currentConnected = true))
    }

    @Test
    fun vpn_connecting_fires_connected() {
        assertEquals(TriggerKind.VPN_CONNECTED, vpnTrigger(previousConnected = false, currentConnected = true))
    }

    @Test
    fun vpn_dropping_fires_disconnected() {
        assertEquals(TriggerKind.VPN_DISCONNECTED, vpnTrigger(previousConnected = true, currentConnected = false))
    }
}
