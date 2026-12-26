/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.Context

/** Factory for the active voice. The only place that names a concrete implementation. */
object VoiceEngines {
    fun create(context: Context): VoiceEngine =
        ClipVoiceEngine(context, AndroidTtsEngine(context))
}
