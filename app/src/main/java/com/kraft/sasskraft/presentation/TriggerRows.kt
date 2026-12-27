/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.annotation.StringRes
import com.kraft.sasskraft.R

/** One row in the Triggers list: the pool it switches and its label. */
internal data class TriggerRow(val poolId: String, @param:StringRes val label: Int)

/** Every automatic pool, with the label the app shows for it. Manual is not a switch. */
internal val triggerRows: List<TriggerRow> = listOf(
    TriggerRow("battery_critical", R.string.trigger_battery_critical),
    TriggerRow("battery_low", R.string.trigger_battery_low),
    TriggerRow("battery_full", R.string.trigger_battery_full),
    TriggerRow("battery_hot", R.string.trigger_battery_hot),
    TriggerRow("charging_started", R.string.trigger_charging_started),
    TriggerRow("charging_stopped", R.string.trigger_charging_stopped),
    TriggerRow("headset_plugged", R.string.trigger_headset_plugged),
    TriggerRow("headset_unplugged", R.string.trigger_headset_unplugged),
    TriggerRow("bluetooth_connected", R.string.trigger_bluetooth_connected),
    TriggerRow("bluetooth_disconnected", R.string.trigger_bluetooth_disconnected),
    TriggerRow("wifi_connected", R.string.trigger_wifi_connected),
    TriggerRow("wifi_disconnected", R.string.trigger_wifi_disconnected),
    TriggerRow("storage_low", R.string.trigger_storage_low),
    TriggerRow("morning", R.string.trigger_morning),
    TriggerRow("late_night", R.string.trigger_late_night),
    TriggerRow("screen_on_late", R.string.trigger_screen_on_late),
    TriggerRow("unlock", R.string.trigger_unlock),
    TriggerRow("idle", R.string.trigger_idle),
    TriggerRow("scheduled_morning", R.string.trigger_scheduled_morning),
    TriggerRow("scheduled_night", R.string.trigger_scheduled_night),
)

/** Pool ids grouped by the trigger category screen that owns them. */
internal val batteryPools = listOf(
    "battery_critical", "battery_low", "battery_full", "battery_hot",
    "charging_started", "charging_stopped",
)
internal val connectionPools = listOf(
    "headset_plugged", "headset_unplugged", "bluetooth_connected",
    "bluetooth_disconnected", "wifi_connected", "wifi_disconnected",
)
internal val screenPools = listOf("morning", "late_night", "screen_on_late", "unlock", "idle")
internal val schedulePools = listOf("scheduled_morning", "scheduled_night")
internal val storagePools = listOf("storage_low")
