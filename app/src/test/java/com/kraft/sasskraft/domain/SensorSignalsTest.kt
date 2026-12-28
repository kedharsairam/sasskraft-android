/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorSignalsTest {

    private fun feedFaceDown(
        detector: FaceDownDetector,
        x: Float,
        y: Float,
        z: Float,
        startMillis: Long,
        samples: Int,
        intervalMillis: Long = 60L,
    ): List<Long> {
        val firedAt = mutableListOf<Long>()
        for (i in 0 until samples) {
            val at = startMillis + i * intervalMillis
            if (detector.onSample(x, y, z, at)) firedAt += at
        }
        return firedAt
    }

    // ─── Face down ──────────────────────────────────────────────────────────────

    @Test
    fun face_down_fires_once_when_the_phone_is_laid_face_down() {
        val detector = FaceDownDetector()
        assertEquals(emptyList<Long>(), feedFaceDown(detector, 0f, 9.8f, 0f, 0L, 10))
        val fired = feedFaceDown(detector, 0f, 0f, -9.8f, 1000L, 30)
        assertEquals("face-down should be confirmed once", 1, fired.size)
    }

    @Test
    fun face_down_needs_a_delay_before_confirming() {
        // A baseline that is already face-down still waits out the confirmation window.
        val detector = FaceDownDetector()
        assertFalse(detector.onSample(0f, 0f, -9.8f, 1000L))
        assertFalse(detector.onSample(0f, 0f, -9.8f, 1299L))
        assertTrue(detector.onSample(0f, 0f, -9.8f, 1300L))
    }

    @Test
    fun face_down_ignores_a_tilted_phone() {
        val detector = FaceDownDetector()
        // 45 degrees: z is about −0.71 g, outside the flat-face-down ratios.
        assertEquals(emptyList<Long>(), feedFaceDown(detector, 0f, 6.93f, -6.93f, 0L, 40))
    }

    @Test
    fun face_down_rearms_after_the_phone_is_turned_back_over() {
        val detector = FaceDownDetector()
        feedFaceDown(detector, 0f, 9.8f, 0f, 0L, 10)
        assertEquals(1, feedFaceDown(detector, 0f, 0f, -9.8f, 1000L, 30).size)
        assertEquals(emptyList<Long>(), feedFaceDown(detector, 0f, 9.8f, 0f, 4000L, 20))
        assertEquals(1, feedFaceDown(detector, 0f, 0f, -9.8f, 6000L, 30).size)
    }

    // ─── Shake ──────────────────────────────────────────────────────────────────

    @Test
    fun shake_needs_two_spikes_inside_the_window() {
        val detector = ShakeDetector()
        assertFalse(detector.onSample(0f, 0f, 25f, 0L))
        assertTrue(detector.onSample(0f, 0f, 25f, 300L))
    }

    @Test
    fun shake_ignores_consecutive_samples_of_the_same_spike() {
        val detector = ShakeDetector()
        assertFalse(detector.onSample(0f, 0f, 25f, 0L))
        assertFalse(detector.onSample(0f, 0f, 25f, 100L))
        assertFalse(detector.onSample(0f, 0f, 25f, 200L))
        assertTrue("the spaced second spike completes the shake", detector.onSample(0f, 0f, 25f, 300L))
    }

    @Test
    fun shake_forgets_a_lone_spike_after_the_window() {
        val detector = ShakeDetector()
        assertFalse(detector.onSample(0f, 0f, 25f, 0L))
        assertFalse(detector.onSample(0f, 0f, 25f, 900L))
        assertFalse(detector.onSample(0f, 0f, 25f, 1100L))
        assertTrue(detector.onSample(0f, 0f, 25f, 1500L))
    }

    @Test
    fun shake_ignores_resting_and_ordinary_movement() {
        val detector = ShakeDetector()
        for (i in 0 until 50) {
            assertFalse(detector.onSample(0f, 9.81f, 0f, i * 60L))
            assertFalse(detector.onSample(0f, 14f, 0f, i * 60L + 30))
        }
    }

    // ─── Wave ───────────────────────────────────────────────────────────────────

    @Test
    fun wave_fires_on_a_quick_far_near_far_pass() {
        val detector = WaveDetector()
        assertFalse(detector.onSample(near = false, nowMillis = 0L))
        assertFalse(detector.onSample(near = true, nowMillis = 100L))
        assertTrue(detector.onSample(near = false, nowMillis = 500L))
    }

    @Test
    fun wave_ignores_a_hand_resting_on_the_sensor() {
        val detector = WaveDetector()
        assertFalse(detector.onSample(near = false, nowMillis = 0L))
        assertFalse(detector.onSample(near = true, nowMillis = 100L))
        assertFalse(detector.onSample(near = false, nowMillis = 2000L))
    }

    @Test
    fun wave_ignores_a_baseline_that_starts_near() {
        val detector = WaveDetector()
        assertFalse(detector.onSample(near = true, nowMillis = 0L))
        assertFalse(detector.onSample(near = false, nowMillis = 100L))
        assertFalse(detector.onSample(near = true, nowMillis = 200L))
        assertTrue(detector.onSample(near = false, nowMillis = 600L))
    }

    // ─── Light ──────────────────────────────────────────────────────────────────

    @Test
    fun light_baseline_never_fires() {
        val detector = LightDetector()
        assertNull(detector.onSample(200f))
        assertNull(LightDetector().onSample(0f))
        assertNull(LightDetector().onSample(20f))
    }

    @Test
    fun light_fires_off_below_the_dark_threshold_and_on_above_the_bright_one() {
        val detector = LightDetector()
        assertNull(detector.onSample(200f))
        assertNull(detector.onSample(20f)) // in the hysteresis band, state unchanged
        assertEquals(TriggerKind.LIGHTS_OFF, detector.onSample(2f))
        assertNull(detector.onSample(1f))
        assertNull(detector.onSample(30f)) // still between, still dark
        assertEquals(TriggerKind.LIGHTS_ON, detector.onSample(80f))
        assertNull(detector.onSample(500f))
    }

    @Test
    fun light_from_middle_baseline_fires_on_the_next_bright_edge() {
        val detector = LightDetector()
        assertNull(detector.onSample(20f))
        assertNull(detector.onSample(0f))
        assertEquals(TriggerKind.LIGHTS_ON, detector.onSample(60f))
    }

    // ─── Stillness ──────────────────────────────────────────────────────────────

    @Test
    fun moved_after_still_fires_only_after_an_hour_of_stillness() {
        val tracker = StillnessTracker(startMillis = 0L)
        val half = MOVED_AFTER_STILL_MILLIS / 2
        assertNull(tracker.onAccelerometer(0f, 14f, 0f, half))
        assertNull(tracker.onAccelerometer(0f, 9.81f, 0f, half + 1000L))
        assertEquals(
            TriggerKind.MOVED_AFTER_STILL,
            tracker.onAccelerometer(0f, 16f, 0f, half + 1000L + MOVED_AFTER_STILL_MILLIS),
        )
    }

    @Test
    fun resting_samples_are_not_motion() {
        assertFalse(isMotionSample(0f, 9.81f, 0f))
        assertFalse(isMotionSample(0.3f, 9.7f, 0.4f))
        assertTrue(isMotionSample(0f, 14f, 0f))
        assertTrue(isMotionSample(0f, 0f, 25f))
    }

    @Test
    fun still_too_long_fires_once_per_still_period_and_motion_rearms_it() {
        val tracker = StillnessTracker(startMillis = 0L)
        assertNull(tracker.checkStill(STILL_TOO_LONG_MILLIS - 1))
        assertEquals(TriggerKind.STILL_TOO_LONG, tracker.checkStill(STILL_TOO_LONG_MILLIS))
        assertNull(tracker.checkStill(STILL_TOO_LONG_MILLIS + 1000L))
        // The move that ends the still period does not also fire "moved after still".
        assertNull(tracker.onMotion(STILL_TOO_LONG_MILLIS + 5000L))
        assertNull(tracker.checkStill(STILL_TOO_LONG_MILLIS + 5000L + 1000L))
        assertEquals(
            TriggerKind.STILL_TOO_LONG,
            tracker.checkStill(STILL_TOO_LONG_MILLIS + 5000L + STILL_TOO_LONG_MILLIS),
        )
    }

    @Test
    fun accelerometer_samples_report_still_too_long_when_no_motion_comes() {
        val tracker = StillnessTracker(startMillis = 0L)
        assertNull(tracker.onAccelerometer(0f, 9.81f, 0f, STILL_TOO_LONG_MILLIS - 1))
        assertEquals(
            TriggerKind.STILL_TOO_LONG,
            tracker.onAccelerometer(0f, 9.81f, 0f, STILL_TOO_LONG_MILLIS),
        )
    }

    @Test
    fun resetting_the_baseline_starts_stillness_over() {
        val tracker = StillnessTracker(startMillis = 0L)
        val resetAt = STILL_TOO_LONG_MILLIS * 2
        tracker.resetBaseline(resetAt)
        assertNull(tracker.checkStill(resetAt + STILL_TOO_LONG_MILLIS - 1))
        assertEquals(TriggerKind.STILL_TOO_LONG, tracker.checkStill(resetAt + STILL_TOO_LONG_MILLIS))
    }
}
