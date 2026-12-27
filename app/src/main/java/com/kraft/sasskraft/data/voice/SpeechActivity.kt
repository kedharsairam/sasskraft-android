/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide "a line is being spoken right now" flag and its loudness, set by the
 * voice engines from real playback callbacks and read by the UI so the status
 * visualizer moves with actual speech output rather than with a timer:
 *
 *  - [speaking] comes from the TTS utterance lifecycle (start/done/error/stop) and the
 *    clip player around playback.
 *  - [amplitude] is the clip's precomputed loudness envelope at the player's current
 *    position (see [ClipEnvelopes]), or the current word's length from the TTS
 *    `onRangeStart` word-boundary callback.
 *
 * The service and the activity share one process, so a plain singleton is enough; no
 * binder or broadcast is needed.
 */
object SpeechActivity {
    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    internal fun set(value: Boolean) {
        _speaking.value = value
        if (!value) _amplitude.value = 0f
    }

    internal fun setAmplitude(value: Float) {
        _amplitude.value = value.coerceIn(0f, 1f)
    }
}
