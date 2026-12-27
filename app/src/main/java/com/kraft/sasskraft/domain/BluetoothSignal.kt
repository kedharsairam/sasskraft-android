/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * Turns two consecutive "is any Bluetooth audio device connected" readings into at most
 * one trigger.
 *
 * [previousConnected] is null for the first reading (the devices present at
 * registration), which is the baseline and never fires. Only the edge counts, mirroring
 * [headsetTrigger].
 */
fun bluetoothTrigger(previousConnected: Boolean?, currentConnected: Boolean): TriggerKind? {
    if (previousConnected == null || previousConnected == currentConnected) return null
    return if (currentConnected) TriggerKind.BLUETOOTH_CONNECTED else TriggerKind.BLUETOOTH_DISCONNECTED
}
