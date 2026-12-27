/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceTextTest {

    private val line = SassLine(
        id = "battery_low_01",
        text = "Plug in. You're at fifteen percent.",
        tone = Tone.BLUNT,
        textTe = "ప్లగ్ చేయ్. నువ్వు పదిహేను శాతంలో ఉన్నావ్.",
    )

    @Test
    fun english_packs_show_the_english_line() {
        val profile = VoiceProfile(voicePack = VoicePack.AMY)
        assertEquals(line.text, line.displayText(profile))
    }

    @Test
    fun telugu_packs_show_the_telugu_line_when_clips_are_on() {
        val profile = VoiceProfile(voicePack = VoicePack.MAYA, useClips = true)
        assertEquals(line.textTe, line.displayText(profile))
    }

    @Test
    fun telugu_pack_with_clips_off_falls_back_to_the_english_line() {
        // Clips off means the system TTS voice reads `text`, so the screen must show `text`.
        val profile = VoiceProfile(voicePack = VoicePack.MAYA, useClips = false)
        assertEquals(line.text, line.displayText(profile))
    }

    @Test
    fun a_line_without_telugu_falls_back_to_english() {
        val englishOnly = line.copy(textTe = null)
        val blankTelugu = line.copy(textTe = "   ")
        val profile = VoiceProfile(voicePack = VoicePack.VENKATESH)
        assertEquals(line.text, englishOnly.displayText(profile))
        assertEquals(line.text, blankTelugu.displayText(profile))
    }

    @Test
    fun every_voice_pack_declares_a_language() {
        val english = VoicePack.entries.filter { it.language == VoiceLanguage.ENGLISH }
        val telugu = VoicePack.entries.filter { it.language == VoiceLanguage.TELUGU }
        assertEquals(4, english.size)
        assertEquals(3, telugu.size)
        assertEquals(
            english.size + telugu.size,
            VoicePack.entries.map { it.assetDir }.toSet().size,
        )
    }
}
