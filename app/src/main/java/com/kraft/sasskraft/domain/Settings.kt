/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** User preferences. The data layer stores this; the domain only interprets it. */
data class Settings(
    val muted: Boolean = false,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinuteOfDay: Int = 22 * 60,
    val quietEndMinuteOfDay: Int = 7 * 60,
    val globalCooldownSeconds: Int = 120,
) {
    /** True when [minuteOfDay] (0..1439) falls inside the quiet window, wrapping midnight. */
    fun isQuietAt(minuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val m = minuteOfDay.coerceIn(0, 1439)
        return if (quietStartMinuteOfDay <= quietEndMinuteOfDay) {
            m >= quietStartMinuteOfDay && m < quietEndMinuteOfDay
        } else {
            m >= quietStartMinuteOfDay || m < quietEndMinuteOfDay
        }
    }
}
