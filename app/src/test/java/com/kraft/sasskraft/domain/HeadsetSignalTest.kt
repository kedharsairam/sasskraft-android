/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadsetSignalTest {

    @Test
    fun first_reading_is_a_baseline_and_never_fires() {
        assertNull(headsetTrigger(previousPlugged = null, currentPlugged = true))
        assertNull(headsetTrigger(previousPlugged = null, currentPlugged = false))
    }

    @Test
    fun unchanged_state_never_fires() {
        assertNull(headsetTrigger(previousPlugged = false, currentPlugged = false))
        assertNull(headsetTrigger(previousPlugged = true, currentPlugged = true))
    }

    @Test
    fun plugging_in_fires_plugged() {
        assertEquals(
            TriggerKind.HEADSET_PLUGGED,
            headsetTrigger(previousPlugged = false, currentPlugged = true),
        )
    }

    @Test
    fun unplugging_fires_unplugged() {
        assertEquals(
            TriggerKind.HEADSET_UNPLUGGED,
            headsetTrigger(previousPlugged = true, currentPlugged = false),
        )
    }
}
