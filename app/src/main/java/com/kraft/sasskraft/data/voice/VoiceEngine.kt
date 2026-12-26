/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import com.kraft.sasskraft.domain.Tone

/**
 * The one seam between "what to say" and "how it is heard".
 *
 * Today the only implementation is [AndroidTtsEngine] (system TTS, offline voice).
 * When pre-rendered clips arrive, add a ClipVoiceEngine implementing this interface
 * and switch in [VoiceEngines] — the service and the domain do not change.
 */
interface VoiceEngine {
    /** Speaks [text]. Returns true when it finished, false on failure. */
    suspend fun speak(text: String, tone: Tone): Boolean

    fun shutdown()
}
