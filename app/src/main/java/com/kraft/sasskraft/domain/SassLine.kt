/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * One sassy line.
 *
 * [id] is stable and unique across the library — it is the key the selector remembers
 * and the filename a pre-rendered clip uses, so it never changes once shipped.
 * [textTe] is the Telugu rendering the Telugu voice packs speak; [text] stays the
 * English line the UI and system-TTS fallback use.
 */
data class SassLine(
    val id: String,
    val text: String,
    val tone: Tone,
    val textTe: String? = null,
)

/**
 * The text to show for this line under [profile]: the Telugu text while a Telugu clip
 * pack is selected and clips are on, the English line otherwise. History and "Last said"
 * use this so the words on screen match the words spoken.
 */
fun SassLine.displayText(profile: VoiceProfile): String {
    val telugu = profile.useClips && profile.voicePack.language == VoiceLanguage.TELUGU
    return if (telugu) textTe?.takeIf { it.isNotBlank() } ?: text else text
}
