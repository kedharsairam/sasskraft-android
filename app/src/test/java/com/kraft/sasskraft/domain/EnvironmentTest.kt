/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvironmentTest {

    @Test
    fun normal_mode_without_dnd_is_not_quiet() {
        assertFalse(isPhoneQuiet(SoundMode.NORMAL, dndActive = false))
    }

    @Test
    fun silent_or_vibrate_is_quiet() {
        assertTrue(isPhoneQuiet(SoundMode.SILENT, dndActive = false))
        assertTrue(isPhoneQuiet(SoundMode.VIBRATE, dndActive = false))
    }

    @Test
    fun do_not_disturb_is_quiet_even_in_normal_mode() {
        assertTrue(isPhoneQuiet(SoundMode.NORMAL, dndActive = true))
    }

    @Test
    fun ringing_and_in_call_modes_are_call_modes() {
        assertTrue(isCallMode(AudioMode.RINGING))
        assertTrue(isCallMode(AudioMode.IN_CALL))
        assertTrue(isCallMode(AudioMode.IN_COMMUNICATION))
        assertFalse(isCallMode(AudioMode.NORMAL))
    }
}
