/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Lists the installed offline English voices so the app can offer a real voice picker. */
object TtsVoiceCatalog {
    suspend fun offlineEnglishVoices(context: Context): List<String> = withTimeoutOrNull(INIT_TIMEOUT_MILLIS) {
        val result = CompletableDeferred<List<String>>()
        val holder = arrayOfNulls<TextToSpeech>(1)
        val engine = TextToSpeech(context.applicationContext) { status ->
            Handler(Looper.getMainLooper()).post {
                val tts = holder[0]
                if (status != TextToSpeech.SUCCESS || tts == null) {
                    result.complete(emptyList())
                    return@post
                }
                val voices = runCatching { tts.voices }.getOrNull().orEmpty()
                result.complete(
                    voices
                        .filter { it.locale.language == "en" && !it.isNetworkConnectionRequired }
                        .map { it.name }
                        .sorted()
                )
            }
        }
        holder[0] = engine
        try {
            result.await()
        } finally {
            runCatching { engine.shutdown() }
        }
    } ?: emptyList()

    private const val INIT_TIMEOUT_MILLIS = 6_000L
}
