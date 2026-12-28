/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * Turns two consecutive battery-saver states into at most one trigger.
 *
 * [previousOn] is null for the first reading (the state read at registration), which is
 * the baseline and never fires. Only the edge counts, mirroring [headsetTrigger].
 */
fun powerSaveTrigger(previousOn: Boolean?, currentOn: Boolean): TriggerKind? {
    if (previousOn == null || previousOn == currentOn) return null
    return if (currentOn) TriggerKind.BATTERY_SAVER_ON else TriggerKind.BATTERY_SAVER_OFF
}

/**
 * Turns two consecutive airplane-mode states into at most one trigger.
 *
 * [previousOn] is null for the first reading (the state read at registration), which is
 * the baseline and never fires. Only the edge counts, mirroring [headsetTrigger].
 */
fun airplaneTrigger(previousOn: Boolean?, currentOn: Boolean): TriggerKind? {
    if (previousOn == null || previousOn == currentOn) return null
    return if (currentOn) TriggerKind.AIRPLANE_MODE_ON else TriggerKind.AIRPLANE_MODE_OFF
}
