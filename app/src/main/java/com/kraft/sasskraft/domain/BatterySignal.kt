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
    /** Battery temperature in degrees Celsius, or null when the platform did not report it. */
    val temperatureC: Float? = null,
)

/**
 * Turns two consecutive battery readings into at most one trigger.
 *
 * The first reading ([previous] == null) is the baseline and never fires. After that,
 * only edges count: overheating, becoming full, dropping to the critical floor or to
 * [lowPercent] while unplugged, the charger going in or coming out. Deriving
 * low-battery here instead of trusting ACTION_BATTERY_LOW matters because several OEM
 * builds never send that broadcast.
 *
 * Hot outranks everything else in the same reading: it is the one warning worth
 * interrupting for. Critical outranks low — crossing both in one reading means the
 * battery is at the floor, and "plug in now" is the useful thing to say. Low outranks
 * unplugging at the same moment for the same reason.
 */
fun batteryTrigger(
    previous: BatteryReading?,
    current: BatteryReading,
    lowPercent: Int = DEFAULT_LOW_PERCENT,
    hotC: Float = DEFAULT_HOT_C,
    criticalPercent: Int = CRITICAL_BATTERY_PERCENT,
): TriggerKind? {
    if (previous == null) return null
    val wasHot = previous.temperatureC != null && previous.temperatureC >= hotC
    val isHot = current.temperatureC != null && current.temperatureC >= hotC
    if (isHot && !wasHot) return TriggerKind.BATTERY_HOT
    // A few degrees of hysteresis stop the "cooled" edge from chattering around hotC.
    if (wasHot && current.temperatureC != null && current.temperatureC <= hotC - HOT_COOL_HYSTERESIS_C) {
        return TriggerKind.BATTERY_COOLED
    }
    if (current.full && !previous.full) return TriggerKind.BATTERY_FULL
    if (!current.plugged && previous.percent > criticalPercent && current.percent <= criticalPercent) {
        return TriggerKind.BATTERY_CRITICAL
    }
    if (!current.plugged && previous.percent > lowPercent && current.percent <= lowPercent) {
        return TriggerKind.BATTERY_LOW
    }
    if (current.plugged && !previous.plugged) return TriggerKind.CHARGING_STARTED
    // Unplugging at 100% is the expected follow-up to "battery full", not a warning.
    if (!current.plugged && previous.plugged && current.percent < 100) return TriggerKind.CHARGING_STOPPED
    // Climbing back over the low threshold is the counterpart of the low warning. One
    // reading at or below the threshold followed by one above is the edge, so no extra
    // margin is needed — the next reading already has a previous above the threshold.
    if (previous.percent <= lowPercent && current.percent > lowPercent) {
        return TriggerKind.BATTERY_RECOVERED
    }
    return null
}

const val DEFAULT_LOW_PERCENT = 15
const val CRITICAL_BATTERY_PERCENT = 5
const val DEFAULT_HOT_C = 40f

/** Degrees below [DEFAULT_HOT_C] the battery must fall before the cooled edge fires. */
const val HOT_COOL_HYSTERESIS_C = 3f
