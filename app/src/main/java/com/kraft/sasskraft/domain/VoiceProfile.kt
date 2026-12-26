/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * The user's voice choices, applied on top of each line's [Tone].
 *
 * [basePitch] and [baseRate] multiply the tone's own offsets for the system voice.
 * [voiceName] is an installed TextToSpeech voice, or blank for the automatic offline
 * pick. [useClips] plays the pre-rendered clip for a line when one is bundled; when it
 * is off (or a clip is missing) the system voice speaks instead.
 */
data class VoiceProfile(
    val basePitch: Float = 1.0f,
    val baseRate: Float = 1.0f,
    val voiceName: String = "",
    val useClips: Boolean = true,
)
