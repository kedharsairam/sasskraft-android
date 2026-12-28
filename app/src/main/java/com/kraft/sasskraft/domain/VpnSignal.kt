/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * Turns two consecutive "is a VPN network present" readings into at most one trigger.
 *
 * [previousConnected] is null for the first reading (the state at registration), which
 * is the baseline and never fires. Only the edge counts, mirroring [headsetTrigger].
 */
fun vpnTrigger(previousConnected: Boolean?, currentConnected: Boolean): TriggerKind? {
    if (previousConnected == null || previousConnected == currentConnected) return null
    return if (currentConnected) TriggerKind.VPN_CONNECTED else TriggerKind.VPN_DISCONNECTED
}
