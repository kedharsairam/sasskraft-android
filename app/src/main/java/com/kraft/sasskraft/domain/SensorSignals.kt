/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import kotlin.math.abs
import kotlin.math.sqrt

/** Standard gravity in m/s², the resting magnitude of an accelerometer reading. */
private const val GRAVITY_MPS2 = 9.81f

// ─── Face down ──────────────────────────────────────────────────────────────────────

/** Low-pass weight for the gravity estimate: a smaller value follows the reading faster. */
const val FACE_DOWN_FILTER_ALPHA = 0.2f

/** The gravity vector's z component must be at most this fraction of its norm (screen down). */
const val FACE_DOWN_Z_RATIO = -0.85f

/** The in-plane components may be at most this fraction of the gravity norm (flat, not tilted). */
const val FACE_DOWN_XY_RATIO = 0.35f

/** How long the face-down orientation must hold before it is confirmed. */
const val FACE_DOWN_CONFIRM_MILLIS = 300L

/**
 * Detects a phone laid face-down on a flat surface from accelerometer samples.
 *
 * The accelerometer axes are the device frame: x right, y up in portrait, z out of the
 * screen. Lying face-down means gravity points into the screen (z ≈ −g) with almost no
 * in-plane component, which is what the normalized ratios test. A low-pass filter turns
 * the raw samples into a gravity estimate so a single bump while waving the phone does
 * not look like a new orientation. Pure: the caller supplies the sample and the clock.
 */
class FaceDownDetector(
    private val alpha: Float = FACE_DOWN_FILTER_ALPHA,
    private val confirmMillis: Long = FACE_DOWN_CONFIRM_MILLIS,
) {
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var started = false
    private var candidateSinceMillis: Long? = null
    private var down = false

    /** Forgets the filtered gravity; call when the listener is (re)started or stopped. */
    fun reset() {
        started = false
        candidateSinceMillis = null
        down = false
    }

    /** Feeds one accelerometer sample; returns true on the upright-to-face-down edge. */
    fun onSample(x: Float, y: Float, z: Float, nowMillis: Long): Boolean {
        if (!started) {
            gravityX = x
            gravityY = y
            gravityZ = z
            started = true
        } else {
            gravityX += (x - gravityX) * alpha
            gravityY += (y - gravityY) * alpha
            gravityZ += (z - gravityZ) * alpha
        }
        val norm = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        val faceDown = norm > 1f &&
            gravityZ / norm <= FACE_DOWN_Z_RATIO &&
            abs(gravityX) / norm <= FACE_DOWN_XY_RATIO &&
            abs(gravityY) / norm <= FACE_DOWN_XY_RATIO
        if (!faceDown) {
            candidateSinceMillis = null
            down = false
            return false
        }
        val since = candidateSinceMillis ?: nowMillis.also { candidateSinceMillis = it }
        if (!down && nowMillis - since >= confirmMillis) {
            down = true
            return true
        }
        return false
    }
}

// ─── Shake ──────────────────────────────────────────────────────────────────────────

/** A shake spike is an acceleration magnitude above this (roughly 2 g). */
const val SHAKE_THRESHOLD_MPS2 = 2f * GRAVITY_MPS2

/** The second spike must land within this window of the first to count as a shake. */
const val SHAKE_WINDOW_MILLIS = 700L

/** Samples closer together than this belong to the same spike, not a second one. */
const val SHAKE_MIN_GAP_MILLIS = 250L

/**
 * Detects a deliberate shake: two acceleration spikes inside [windowMillis], with at
 * least [minGapMillis] between them so consecutive samples from one spike do not count
 * twice. A single spike only arms the detector; when the window passes it is forgotten.
 * Pure; the service only registers the accelerometer while the screen is on.
 */
class ShakeDetector(
    private val threshold: Float = SHAKE_THRESHOLD_MPS2,
    private val windowMillis: Long = SHAKE_WINDOW_MILLIS,
    private val minGapMillis: Long = SHAKE_MIN_GAP_MILLIS,
) {
    private var lastSpikeAtMillis: Long? = null

    fun reset() {
        lastSpikeAtMillis = null
    }

    /** Feeds one accelerometer sample; returns true when a shake completes. */
    fun onSample(x: Float, y: Float, z: Float, nowMillis: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (magnitude < threshold) return false
        val last = lastSpikeAtMillis
        if (last == null) {
            lastSpikeAtMillis = nowMillis
            return false
        }
        val gap = nowMillis - last
        if (gap < minGapMillis) return false
        if (gap <= windowMillis) {
            lastSpikeAtMillis = null
            return true
        }
        lastSpikeAtMillis = nowMillis
        return false
    }
}

// ─── Wave over the proximity sensor ─────────────────────────────────────────────────

/** How long the hand may stay over the sensor and still count as a wave. */
const val WAVE_MAX_MILLIS = 1500L

/**
 * Detects a hand passed over the proximity sensor: far → near → far, with the near phase
 * lasting at most [maxMillis]. A hand resting on the sensor for longer is not a wave, and
 * a baseline that starts "near" is ignored until the sensor has gone far once. Pure; the
 * service only registers the proximity sensor while the screen is on.
 */
class WaveDetector(private val maxMillis: Long = WAVE_MAX_MILLIS) {
    private var lastNear: Boolean? = null
    private var nearSinceMillis: Long? = null

    fun reset() {
        lastNear = null
        nearSinceMillis = null
    }

    /** Feeds one proximity sample; `near` is true when an object is within range. */
    fun onSample(near: Boolean, nowMillis: Long): Boolean {
        val wasNear = lastNear
        lastNear = near
        if (wasNear == null) return false
        if (near && !wasNear) {
            nearSinceMillis = nowMillis
            return false
        }
        if (!near && wasNear) {
            val since = nearSinceMillis
            nearSinceMillis = null
            return since != null && nowMillis - since in 0..maxMillis
        }
        return false
    }
}

// ─── Ambient light ──────────────────────────────────────────────────────────────────

/** At or below this illuminance (lux) the room counts as dark. */
const val DARK_LUX = 3f

/** At or above this illuminance (lux) the room counts as bright. */
const val BRIGHT_LUX = 50f

/**
 * Turns ambient-light readings into the lights-off and lights-on edges with hysteresis:
 * dark is below [darkLux], bright is above [brightLux], and anything in between keeps
 * the previous state. The first reading is the baseline and never fires. Pure.
 */
class LightDetector(
    private val darkLux: Float = DARK_LUX,
    private val brightLux: Float = BRIGHT_LUX,
) {
    private var bright: Boolean? = null

    fun reset() {
        bright = null
    }

    /** Feeds one illuminance reading in lux; returns a trigger only on a hysteresis edge. */
    fun onSample(lux: Float): TriggerKind? {
        return when {
            lux < darkLux -> {
                val wasBright = bright == true
                bright = false
                if (wasBright) TriggerKind.LIGHTS_OFF else null
            }
            lux > brightLux -> {
                val wasDark = bright == false
                bright = true
                if (wasDark) TriggerKind.LIGHTS_ON else null
            }
            else -> null
        }
    }
}

// ─── Stillness ──────────────────────────────────────────────────────────────────────

/** Stillness at least this long turns the next motion into "moved after still". */
const val MOVED_AFTER_STILL_MILLIS = 60L * 60L * 1000L

/** Stillness at least this long fires "still too long" once per still period. */
const val STILL_TOO_LONG_MILLIS = 2L * 60L * 60L * 1000L

/** A sample deviates from gravity by more than this (m/s²) to count as motion. */
const val MOTION_DEVIATION_MPS2 = 1.5f

/** True when an accelerometer sample is moving rather than resting at 1 g. */
fun isMotionSample(x: Float, y: Float, z: Float): Boolean {
    val magnitude = sqrt(x * x + y * y + z * z)
    return abs(magnitude - GRAVITY_MPS2) > MOTION_DEVIATION_MPS2
}

/**
 * Tracks how long the phone has been still from accelerometer samples.
 *
 * Motion after at least [movedAfterMillis] of stillness returns MOVED_AFTER_STILL;
 * stillness lasting at least [stillTooLongMillis] returns STILL_TOO_LONG once, and the
 * next motion re-arms it. Both are only reported from samples the caller actually saw —
 * the accelerometer is streamed only while the screen is on, and [resetBaseline] is
 * called when that stream starts so time nobody watched never counts as stillness.
 */
class StillnessTracker(
    startMillis: Long,
    private val movedAfterMillis: Long = MOVED_AFTER_STILL_MILLIS,
    private val stillTooLongMillis: Long = STILL_TOO_LONG_MILLIS,
) {
    private var lastMotionAtMillis = startMillis
    private var reportedStill = false

    fun resetBaseline(nowMillis: Long) {
        lastMotionAtMillis = nowMillis
        reportedStill = false
    }

    /** Records a motion event; returns MOVED_AFTER_STILL when it ended a long stillness. */
    fun onMotion(nowMillis: Long): TriggerKind? {
        val trigger = if (!reportedStill && nowMillis - lastMotionAtMillis >= movedAfterMillis) {
            TriggerKind.MOVED_AFTER_STILL
        } else {
            null
        }
        lastMotionAtMillis = nowMillis
        reportedStill = false
        return trigger
    }

    /** Feeds one accelerometer sample: either motion, or a chance to report stillness. */
    fun onAccelerometer(x: Float, y: Float, z: Float, nowMillis: Long): TriggerKind? {
        val moved = if (isMotionSample(x, y, z)) onMotion(nowMillis) else null
        return moved ?: checkStill(nowMillis)
    }

    /** Returns STILL_TOO_LONG once per still period, when it has lasted long enough. */
    fun checkStill(nowMillis: Long): TriggerKind? {
        if (reportedStill) return null
        if (nowMillis - lastMotionAtMillis < stillTooLongMillis) return null
        reportedStill = true
        return TriggerKind.STILL_TOO_LONG
    }
}
