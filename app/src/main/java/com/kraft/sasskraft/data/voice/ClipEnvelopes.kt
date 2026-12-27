/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.res.AssetManager
import android.util.Base64

/**
 * Loudness envelopes for the bundled clips, precomputed at build time from the actual
 * audio and shipped as `assets/envelopes/<pack>.txt` (`lineId,base64(48 bytes)`).
 *
 * Each byte is the clip's RMS level over that 1/48th of its duration, scaled 0..255.
 * Playing a clip maps its playback position onto this array so the status visualizer
 * moves with the audio being heard — a real signal, with no RECORD_AUDIO permission
 * (the platform Visualizer API would require one) and no network.
 */
internal class ClipEnvelopes(private val assets: AssetManager) {
    private val packs = mutableMapOf<String, Map<String, ByteArray>>()

    fun envelope(pack: String, lineId: String): ByteArray? =
        packs.getOrPut(pack) { load(pack) }[lineId]

    private fun load(pack: String): Map<String, ByteArray> = runCatching {
        assets.open(ENVELOPE_DIR + pack + ENVELOPE_EXT).bufferedReader().useLines { rows ->
            rows.mapNotNull { row ->
                val comma = row.indexOf(',')
                if (comma <= 0) return@mapNotNull null
                val bytes = runCatching {
                    Base64.decode(row.substring(comma + 1), Base64.NO_WRAP)
                }.getOrNull() ?: return@mapNotNull null
                row.substring(0, comma) to bytes
            }.toMap()
        }
    }.getOrDefault(emptyMap())

    private companion object {
        const val ENVELOPE_DIR = "envelopes/"
        const val ENVELOPE_EXT = ".txt"
    }
}
