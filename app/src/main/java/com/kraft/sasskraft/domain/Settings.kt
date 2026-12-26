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
    /** Time until which automatic triggers are paused (0 = not paused). Manual still speaks. */
    val pausedUntilMillis: Long = 0L,
    /** Pools the user switched off in the app; skipped before any cooldown is considered. */
    val disabledPools: Set<String> = emptySet(),
    val morningStartMinuteOfDay: Int = MORNING_START_MINUTE,
    val morningEndMinuteOfDay: Int = MORNING_END_MINUTE,
    val lateNightStartMinuteOfDay: Int = LATE_NIGHT_START_MINUTE,
    val lateNightEndMinuteOfDay: Int = LATE_NIGHT_END_MINUTE,
    val voice: VoiceProfile = VoiceProfile(),
) {
    /** True when [minuteOfDay] (0..1439) falls inside the quiet window, wrapping midnight. */
    fun isQuietAt(minuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        return inMinuteWindow(minuteOfDay, quietStartMinuteOfDay, quietEndMinuteOfDay)
    }

    /** True while a snooze or pause set from the app has not expired yet. */
    fun isPausedAt(atMillis: Long): Boolean = atMillis < pausedUntilMillis

    /** False when the user switched this trigger's pool off in the app. */
    fun isPoolEnabled(poolId: String): Boolean = poolId !in disabledPools
}
