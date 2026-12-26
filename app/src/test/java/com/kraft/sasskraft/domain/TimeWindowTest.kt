/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeWindowTest {

    @Test
    fun same_day_window_is_half_open() {
        assertTrue(inMinuteWindow(9 * 60, 9 * 60, 17 * 60))
        assertTrue(inMinuteWindow(16 * 60 + 59, 9 * 60, 17 * 60))
        assertFalse(inMinuteWindow(17 * 60, 9 * 60, 17 * 60))
        assertFalse(inMinuteWindow(8 * 60 + 59, 9 * 60, 17 * 60))
    }

    @Test
    fun wrapping_window_crosses_midnight() {
        assertTrue(inMinuteWindow(23 * 60, 23 * 60, 5 * 60))
        assertTrue(inMinuteWindow(0, 23 * 60, 5 * 60))
        assertTrue(inMinuteWindow(4 * 60 + 59, 23 * 60, 5 * 60))
        assertFalse(inMinuteWindow(5 * 60, 23 * 60, 5 * 60))
        assertFalse(inMinuteWindow(12 * 60, 23 * 60, 5 * 60))
    }

    @Test
    fun out_of_range_minutes_are_clamped() {
        assertTrue(inMinuteWindow(-1, 23 * 60, 5 * 60))
        assertFalse(inMinuteWindow(99999, 9 * 60, 17 * 60))
        assertTrue(inMinuteWindow(12 * 60, -100, 99999))
    }
}
