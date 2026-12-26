/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import com.kraft.sasskraft.domain.SassLine
import com.kraft.sasskraft.domain.VoiceProfile

/**
 * The one seam between "what to say" and "how it is heard".
 *
 * [ClipVoiceEngine] plays the bundled pre-rendered clip for a line when one exists and
 * falls back to [AndroidTtsEngine] (system TTS, offline voice) for anything missing,
 * when clips are switched off, or for arbitrary text like the "Test voice" button.
 */
interface VoiceEngine {
    /** Speaks [line]. Returns true when it finished, false on failure. */
    suspend fun speak(line: SassLine, profile: VoiceProfile): Boolean

    /** Speaks arbitrary text through the system voice (the in-app "Test voice" button). */
    suspend fun say(text: String, profile: VoiceProfile): Boolean

    fun shutdown()
}
