/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** A snapshot of the battery as the platform reports it. */
data class BatteryReading(
    val percent: Int,
    val plugged: Boolean,
    val full: Boolean,
)

/**
 * Turns two consecutive battery readings into at most one trigger.
 *
 * The first reading ([previous] == null) is the baseline and never fires. After that,
 * only edges count: becoming full, dropping to [lowPercent] while unplugged, or the
 * charger going in. Deriving low-battery here instead of trusting ACTION_BATTERY_LOW
 * matters because several OEM builds never send that broadcast.
 */
fun batteryTrigger(
    previous: BatteryReading?,
    current: BatteryReading,
    lowPercent: Int = DEFAULT_LOW_PERCENT,
): TriggerKind? {
    if (previous == null) return null
    if (current.full && !previous.full) return TriggerKind.BATTERY_FULL
    if (!current.plugged && previous.percent > lowPercent && current.percent <= lowPercent) {
        return TriggerKind.BATTERY_LOW
    }
    if (current.plugged && !previous.plugged) return TriggerKind.CHARGING_STARTED
    return null
}

const val DEFAULT_LOW_PERCENT = 15
