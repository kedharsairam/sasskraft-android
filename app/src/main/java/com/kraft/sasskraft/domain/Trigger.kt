/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * What happened.
 *
 * Adding a trigger later (idle, unlock, late night) means one new value here and a
 * matching pool in the library — nothing else in the engine changes. [poolId] is the
 * bridge between the two.
 */
enum class TriggerKind(val poolId: String, val bypassesGates: Boolean = false) {
    BATTERY_LOW("battery_low"),
    BATTERY_FULL("battery_full"),
    CHARGING_STARTED("charging_started"),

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
