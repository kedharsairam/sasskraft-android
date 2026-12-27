/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * Turns two consecutive headset states into at most one trigger.
 *
 * [previousPlugged] is null for the first reading (the sticky broadcast at registration),
 * which is the baseline and never fires. Only the edge counts, mirroring [batteryTrigger].
 */
fun headsetTrigger(previousPlugged: Boolean?, currentPlugged: Boolean): TriggerKind? {
    if (previousPlugged == null || previousPlugged == currentPlugged) return null
    return if (currentPlugged) TriggerKind.HEADSET_PLUGGED else TriggerKind.HEADSET_UNPLUGGED
}
