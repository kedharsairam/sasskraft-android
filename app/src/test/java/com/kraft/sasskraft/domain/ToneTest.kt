/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneTest {

    @Test
    fun every_tone_has_sane_voice_offsets() {
        for (tone in Tone.entries) {
            assertTrue("${tone.name} pitch", tone.pitch in 0.8f..1.2f)
            assertTrue("${tone.name} rate", tone.rate in 0.8f..1.2f)
        }
    }

    @Test
    fun no_two_tones_sound_the_same() {
        val pairs = Tone.entries.map { it.pitch to it.rate }
        assertEquals("pitch/rate pairs must be distinct", pairs.size, pairs.toSet().size)
    }

    @Test
    fun cheeky_is_higher_and_warm_is_lower_than_deadpan() {
        assertTrue(Tone.CHEEKY.pitch > Tone.DEADPAN.pitch)
        assertTrue(Tone.WARM.pitch < Tone.DEADPAN.pitch)
        assertTrue(Tone.WARM.rate < Tone.DEADPAN.rate)
        assertTrue(Tone.BLUNT.rate > Tone.DEADPAN.rate)
    }
}
