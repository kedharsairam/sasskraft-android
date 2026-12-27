/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data.voice

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.kraft.sasskraft.domain.SassLine
import com.kraft.sasskraft.domain.VoiceProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Plays the pre-rendered clip bundled for a line at
 * `assets/clips/<voice pack>/<line id>.ogg` (Ogg Opus).
 *
 * Line ids are stable, so the file name is simply the id and no index is needed. Each
 * clip was rendered with the line's [com.kraft.sasskraft.domain.Tone] baked in (pitch
 * and rate offsets applied when the audio was made), so there is nothing to tune at
 * playback time. [VoiceProfile.voicePack] selects which rendered voice speaks. When a
 * clip is missing, clips are switched off in [VoiceProfile], or playback fails, the
 * [fallback] system voice speaks the line instead.
 */
class ClipVoiceEngine(
    context: Context,
    private val fallback: VoiceEngine,
) : VoiceEngine {
    private val assets: AssetManager = context.applicationContext.assets
    private val envelopes = ClipEnvelopes(context.applicationContext.assets)
    private val mutex = Mutex()

    override suspend fun speak(line: SassLine, profile: VoiceProfile): Boolean {
        if (!profile.useClips) return fallback.speak(line, profile)
        return mutex.withLock {
            val played = playClip(profile.voicePack.assetDir, line.id, profile.speechVolume)
            if (played == true) true else fallback.speak(line, profile)
        }
    }

    override suspend fun say(text: String, profile: VoiceProfile): Boolean = fallback.say(text, profile)

    /** True when the clip played, false when playback failed, null when there is no clip. */
    private suspend fun playClip(pack: String, lineId: String, volume: Float): Boolean? =
        withContext(Dispatchers.Main.immediate) {
        val fd = try {
            assets.openFd(CLIP_DIR + pack + "/" + lineId + CLIP_EXT)
        } catch (e: Exception) {
            return@withContext null
        }
        val done = CompletableDeferred<Boolean>()
        val player = MediaPlayer()
        try {
            fd.use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setOnCompletionListener { done.complete(true) }
            player.setOnErrorListener { _, _, _ ->
                done.complete(false)
                true
            }
            player.prepare()
            val level = volume.coerceIn(0f, 1f)
            player.setVolume(level, level)
            val durationMs = player.duration
            Log.i(TAG, "clip pack=$pack line=$lineId ms=$durationMs")
            val envelope = envelopes.envelope(pack, lineId)
            player.start()
            SpeechActivity.set(true)
            withTimeoutOrNull(CLIP_TIMEOUT_MILLIS) {
                while (!done.isCompleted) {
                    val position = runCatching { player.currentPosition }.getOrDefault(0)
                    SpeechActivity.setAmplitude(amplitudeAt(envelope, position, durationMs))
                    delay(AMPLITUDE_POLL_MILLIS)
                }
                true
            } ?: false
        } catch (e: Exception) {
            Log.w(TAG, "clip failed line=$lineId", e)
            false
        } finally {
            SpeechActivity.set(false)
            runCatching { player.release() }
        }
    }

    /** Loudness 0..1 at [positionMs] into a clip of [durationMs], from the precomputed envelope. */
    private fun amplitudeAt(envelope: ByteArray?, positionMs: Int, durationMs: Int): Float {
        if (envelope == null || envelope.isEmpty() || durationMs <= 0) return FALLBACK_AMPLITUDE
        val fraction = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        val index = (fraction * (envelope.size - 1)).toInt().coerceIn(0, envelope.size - 1)
        return (envelope[index].toInt() and 0xFF) / 255f
    }

    override fun shutdown() {
        fallback.shutdown()
    }

    companion object {
        private const val TAG = "SassKraftVoice"
        private const val CLIP_DIR = "clips/"
        private const val CLIP_EXT = ".ogg"
        private const val CLIP_TIMEOUT_MILLIS = 20_000L
        private const val AMPLITUDE_POLL_MILLIS = 48L
        private const val FALLBACK_AMPLITUDE = 0.6f
    }
}
