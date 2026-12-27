/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** The language a rendered voice pack speaks. */
enum class VoiceLanguage { ENGLISH, TELUGU }

/**
 * Which rendered voice reads the clips. Each pack is a directory under `assets/clips/`
 * holding one clip per line, rendered offline from the same library — English packs
 * speak the English text, Telugu packs speak the Telugu text (`text_te`).
 */
enum class VoicePack(val assetDir: String, val language: VoiceLanguage) {
    AMY("amy", VoiceLanguage.ENGLISH),
    RYAN("ryan", VoiceLanguage.ENGLISH),
    ALAN("alan", VoiceLanguage.ENGLISH),
    CORI("cori", VoiceLanguage.ENGLISH),
    MAYA("te_maya", VoiceLanguage.TELUGU),
    PADMAVATHI("te_padmavathi", VoiceLanguage.TELUGU),
    VENKATESH("te_venkatesh", VoiceLanguage.TELUGU),
}

/**
 * Which tone of line the selector prefers. The library tags every line with a [Tone] and
 * every pool carries all four, so a persona is a filter on existing content — no separate
 * copy of the library to keep in sync. [BALANCED] keeps the whole pool.
 */
enum class Persona(val tone: Tone?) {
    BALANCED(null),
    DEADPAN(Tone.DEADPAN),
    CHEEKY(Tone.CHEEKY),
    WARM(Tone.WARM),
    BLUNT(Tone.BLUNT),
}

/**
 * The user's voice choices, applied on top of each line's [Tone].
 *
 * [basePitch] and [baseRate] multiply the tone's own offsets for the system voice.
 * [voiceName] is an installed TextToSpeech voice, or blank for the automatic offline
 * pick. [useClips] plays the pre-rendered clip for a line when one is bundled; when it
 * is off (or a clip is missing) the system voice speaks instead. [voicePack] picks which
 * rendered voice the clips use; [persona] narrows the pool to one tone. [speechVolume]
 * is the relative playback volume (1.0 = media volume as set on the phone); lower it so
 * a line arrives quieter than whatever is playing, without touching system volume.
 */
data class VoiceProfile(
    val basePitch: Float = 1.0f,
    val baseRate: Float = 1.0f,
    val voiceName: String = "",
    val useClips: Boolean = true,
    val voicePack: VoicePack = VoicePack.AMY,
    val persona: Persona = Persona.BALANCED,
    val speechVolume: Float = 1.0f,
)
