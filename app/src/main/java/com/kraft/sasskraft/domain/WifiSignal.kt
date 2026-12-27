/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * Turns two consecutive "is the default network Wi-Fi" readings into at most one trigger.
 *
 * [previousConnected] is null for the first reading (the state at registration), which
 * is the baseline and never fires. Only the edge counts, mirroring [headsetTrigger].
 */
fun wifiTrigger(previousConnected: Boolean?, currentConnected: Boolean): TriggerKind? {
    if (previousConnected == null || previousConnected == currentConnected) return null
    return if (currentConnected) TriggerKind.WIFI_CONNECTED else TriggerKind.WIFI_DISCONNECTED
}
