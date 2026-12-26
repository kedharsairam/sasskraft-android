/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * What happened.
 *
 * Adding a trigger later means one new value here and a matching pool in the library —
 * nothing else in the engine changes. [poolId] is the bridge between the two.
 *
 * [bypassesGates] skips mute, quiet hours and every cooldown (the manual button).
 * [exemptFromQuietHours] skips only the quiet-hours window — the late-night nudge is
 * pointless if quiet hours swallow it; mute still silences it.
 */
enum class TriggerKind(
    val poolId: String,
    val bypassesGates: Boolean = false,
    val exemptFromQuietHours: Boolean = false,
) {
    BATTERY_LOW("battery_low"),
    BATTERY_FULL("battery_full"),
    BATTERY_HOT("battery_hot"),
    CHARGING_STARTED("charging_started"),
    CHARGING_STOPPED("charging_stopped"),
    MORNING("morning"),
    LATE_NIGHT("late_night", exemptFromQuietHours = true),
    UNLOCK("unlock"),
    IDLE("idle"),

    /** The user tapped "Say something": speaks even when muted or in quiet hours. */
    MANUAL("manual", bypassesGates = true),
}

/**
 * A trigger with the clock facts the engine needs, handed in rather than read from
 * the device so the domain stays testable and timezone-free.
 */
data class TriggerEvent(
    val kind: TriggerKind,
    val atMillis: Long,
    val minuteOfDay: Int,
)
