/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.kraft.sasskraft.domain.Tone
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

/**
 * Voice via the platform TextToSpeech engine, preferring an installed offline English
 * voice so speaking never needs the network. The tone is accepted for parity with the
 * future clip engine; system TTS has one voice.
 */
class AndroidTtsEngine(context: Context) : VoiceEngine {
    private val appContext = context.applicationContext
    private val ready = CompletableDeferred<Boolean>()
    private val mutex = Mutex()
    private val main = Handler(Looper.getMainLooper())
    private var pending: CompletableDeferred<Boolean>? = null
    private var tts: TextToSpeech? = null

    init {
        val instance = TextToSpeech(appContext) { status -> onInit(status) }
        tts = instance
    }

    private fun onInit(status: Int) {
        val instance = tts
        if (status != TextToSpeech.SUCCESS || instance == null) {
            ready.complete(false)
            return
        }
        // configure on the main thread: the init callback can fire before the
        // constructor returns on some engines
        main.post {
            val result = instance.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ready.complete(false)
                return@post
            }
            val voice = pickOfflineEnglishVoice(instance)
            if (voice != null) {
                runCatching { instance.setVoice(voice) }
                Log.i(TAG, "voice=${voice.name} locale=${voice.locale} offline=${!voice.isNetworkConnectionRequired} quality=${voice.quality}")
            } else {
                Log.i(TAG, "no offline English voice; using engine default")
            }
            instance.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    pending?.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    pending?.complete(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    pending?.complete(false)
                }
            })
            ready.complete(true)
        }
    }

    private fun pickOfflineEnglishVoice(instance: TextToSpeech): Voice? {
        val voices = runCatching { instance.voices }.getOrNull() ?: return null
        return voices
            .filter { it.locale.language == "en" && !it.isNetworkConnectionRequired }
            .sortedWith(
                compareByDescending<Voice> { it.locale.country == "US" }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )
            .firstOrNull()
    }

    override suspend fun speak(text: String, tone: Tone): Boolean = mutex.withLock {
        if (!ready.await()) return@withLock false
        val instance = tts ?: return@withLock false
        val deferred = CompletableDeferred<Boolean>()
        pending = deferred
        try {
            // The tone is the only thing that makes a deadpan line and a cheeky one sound
            // different through one system voice: small, deliberate pitch / rate offsets.
            runCatching {
                instance.setPitch(tone.pitch)
                instance.setSpeechRate(tone.rate)
            }
            Log.i(TAG, "speak tone=${tone.name} pitch=${tone.pitch} rate=${tone.rate}")
            val id = "sass-${System.nanoTime()}"
            val result = instance.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
            if (result != TextToSpeech.SUCCESS) {
                Log.w(TAG, "speak() returned $result")
                return@withLock false
            }
            deferred.await()
        } finally {
            pending = null
        }
    }

    companion object {
        private const val TAG = "SassKraftVoice"
    }

    override fun shutdown() {
        pending?.complete(false)
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
    }
}
