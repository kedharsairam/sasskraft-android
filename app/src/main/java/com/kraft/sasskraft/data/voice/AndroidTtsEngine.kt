/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.kraft.sasskraft.domain.SassLine
import com.kraft.sasskraft.domain.Tone
import com.kraft.sasskraft.domain.VoiceProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

/**
 * Voice via the platform TextToSpeech engine, preferring an installed offline English
 * voice so speaking never needs the network.
 *
 * Each line's [Tone] offsets are multiplied by the user's base pitch and rate, and the
 * user can pick a specific installed voice instead of the automatic offline pick.
 */
class AndroidTtsEngine(context: Context) : VoiceEngine {
    private val appContext = context.applicationContext
    private val ready = CompletableDeferred<Boolean>()
    private val mutex = Mutex()
    private val main = Handler(Looper.getMainLooper())
    private var pending: CompletableDeferred<Boolean>? = null
    private var tts: TextToSpeech? = null
    private var autoVoice: Voice? = null
    private var voicesByName: Map<String, Voice> = emptyMap()
    private var currentVoiceName: String? = null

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
            voicesByName = runCatching { instance.voices }.getOrNull()
                ?.filter { it.locale.language == "en" && !it.isNetworkConnectionRequired }
                ?.associateBy { it.name }
                .orEmpty()
            val voice = pickOfflineEnglishVoice(instance)
            autoVoice = voice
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
                override fun onStart(utteranceId: String?) {
                    SpeechActivity.set(true)
                    SpeechActivity.setAmplitude(WORD_START_AMPLITUDE)
                }

                // Word-boundary callback: the engine tells us where in the line it is, so
                // the visualizer's bars follow the words actually being spoken.
                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    SpeechActivity.setAmplitude(wordAmplitude(end - start))
                }

                override fun onDone(utteranceId: String?) {
                    SpeechActivity.set(false)
                    pending?.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    SpeechActivity.set(false)
                    pending?.complete(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    SpeechActivity.set(false)
                    pending?.complete(false)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    SpeechActivity.set(false)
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

    override suspend fun speak(line: SassLine, profile: VoiceProfile): Boolean =
        speakText(line.text, line.tone, profile)

    override suspend fun say(text: String, profile: VoiceProfile): Boolean =
        speakText(text, Tone.DEADPAN, profile)

    private suspend fun speakText(text: String, tone: Tone, profile: VoiceProfile): Boolean = mutex.withLock {
        if (!ready.await()) return@withLock false
        val instance = tts ?: return@withLock false
        val deferred = CompletableDeferred<Boolean>()
        pending = deferred
        try {
            applyVoice(instance, profile.voiceName)
            // Tone offsets multiply the user's base pitch and rate, so a deadpan line and
            // a cheeky one still sound different through one system voice.
            val pitch = (tone.pitch * profile.basePitch.coerceIn(MIN_BASE, MAX_BASE)).coerceIn(MIN_TTS, MAX_TTS)
            val rate = (tone.rate * profile.baseRate.coerceIn(MIN_BASE, MAX_BASE)).coerceIn(MIN_TTS, MAX_TTS)
            runCatching {
                instance.setPitch(pitch)
                instance.setSpeechRate(rate)
            }
            Log.i(TAG, "speak tone=${tone.name} pitch=$pitch rate=$rate voice=${profile.voiceName.ifBlank { "auto" }}")
            val params = Bundle().apply {
                putFloat(
                    TextToSpeech.Engine.KEY_PARAM_VOLUME,
                    profile.speechVolume.coerceIn(0f, 1f),
                )
            }
            val id = "sass-${System.nanoTime()}"
            val result = instance.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
            if (result != TextToSpeech.SUCCESS) {
                Log.w(TAG, "speak() returned $result")
                return@withLock false
            }
            deferred.await()
        } finally {
            pending = null
            SpeechActivity.set(false)
        }
    }

    /**
     * Longer words get a fuller bar: the word's length in characters is the only
     * per-word intensity the TTS API exposes, and it tracks stress closely enough.
     */
    private fun wordAmplitude(wordLength: Int): Float =
        (WORD_BASE_AMPLITUDE + WORD_CHAR_AMPLITUDE * wordLength).coerceIn(0f, 1f)

    private fun applyVoice(instance: TextToSpeech, wanted: String) {
        val target = when {
            wanted.isBlank() -> autoVoice
            else -> voicesByName[wanted]
        }
        if (target == null) return
        val targetName = target.name
        if (currentVoiceName == targetName) return
        runCatching { instance.setVoice(target) }.onSuccess { currentVoiceName = targetName }
    }

    companion object {
        private const val TAG = "SassKraftVoice"
        private const val WORD_START_AMPLITUDE = 0.5f
        private const val WORD_BASE_AMPLITUDE = 0.35f
        private const val WORD_CHAR_AMPLITUDE = 0.075f
        private const val MIN_BASE = 0.7f
        private const val MAX_BASE = 1.4f
        private const val MIN_TTS = 0.4f
        private const val MAX_TTS = 2.2f
    }

    override fun shutdown() {
        SpeechActivity.set(false)
        pending?.complete(false)
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
    }
}
