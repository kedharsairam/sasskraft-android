/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.annotation.StringRes
import com.kraft.sasskraft.R

/** The sensor a trigger row depends on, so hardware without it can say so up front. */
enum class SensorRequirement { ACCELEROMETER, PROXIMITY, LIGHT }

/** Which of the phone's sensors exist, read once from SensorManager (no permission). */
data class SensorAvailability(
    val accelerometer: Boolean = true,
    val proximity: Boolean = true,
    val light: Boolean = true,
) {
    fun has(requirement: SensorRequirement): Boolean = when (requirement) {
        SensorRequirement.ACCELEROMETER -> accelerometer
        SensorRequirement.PROXIMITY -> proximity
        SensorRequirement.LIGHT -> light
    }
}

/** One row in the Triggers list: the pool it switches and its label. */
internal data class TriggerRow(
    val poolId: String,
    @param:StringRes val label: Int,
    val sensor: SensorRequirement? = null,
)

/** Every automatic pool, with the label the app shows for it. Manual is not a switch. */
internal val triggerRows: List<TriggerRow> = listOf(
    TriggerRow("battery_critical", R.string.trigger_battery_critical),
    TriggerRow("battery_low", R.string.trigger_battery_low),
    TriggerRow("battery_full", R.string.trigger_battery_full),
    TriggerRow("battery_hot", R.string.trigger_battery_hot),
    TriggerRow("battery_cooled", R.string.trigger_battery_cooled),
    TriggerRow("battery_recovered", R.string.trigger_battery_recovered),
    TriggerRow("battery_saver_on", R.string.trigger_battery_saver_on),
    TriggerRow("battery_saver_off", R.string.trigger_battery_saver_off),
    TriggerRow("charging_started", R.string.trigger_charging_started),
    TriggerRow("charging_stopped", R.string.trigger_charging_stopped),
    TriggerRow("headset_plugged", R.string.trigger_headset_plugged),
    TriggerRow("headset_unplugged", R.string.trigger_headset_unplugged),
    TriggerRow("bluetooth_connected", R.string.trigger_bluetooth_connected),
    TriggerRow("bluetooth_disconnected", R.string.trigger_bluetooth_disconnected),
    TriggerRow("wifi_connected", R.string.trigger_wifi_connected),
    TriggerRow("wifi_disconnected", R.string.trigger_wifi_disconnected),
    TriggerRow("vpn_connected", R.string.trigger_vpn_connected),
    TriggerRow("vpn_disconnected", R.string.trigger_vpn_disconnected),
    TriggerRow("airplane_mode_on", R.string.trigger_airplane_mode_on),
    TriggerRow("airplane_mode_off", R.string.trigger_airplane_mode_off),
    TriggerRow("storage_low", R.string.trigger_storage_low),
    TriggerRow("storage_cleared", R.string.trigger_storage_cleared),
    TriggerRow("morning", R.string.trigger_morning),
    TriggerRow("late_night", R.string.trigger_late_night),
    TriggerRow("screen_on_late", R.string.trigger_screen_on_late),
    TriggerRow("unlock", R.string.trigger_unlock),
    TriggerRow("idle", R.string.trigger_idle),
    TriggerRow("scheduled_morning", R.string.trigger_scheduled_morning),
    TriggerRow("scheduled_night", R.string.trigger_scheduled_night),
    TriggerRow("device_booted", R.string.trigger_device_booted),
    TriggerRow("face_down", R.string.trigger_face_down, SensorRequirement.ACCELEROMETER),
    TriggerRow("shaken", R.string.trigger_shaken, SensorRequirement.ACCELEROMETER),
    TriggerRow(
        "moved_after_still",
        R.string.trigger_moved_after_still,
        SensorRequirement.ACCELEROMETER,
    ),
    TriggerRow("still_too_long", R.string.trigger_still_too_long, SensorRequirement.ACCELEROMETER),
    TriggerRow("wave", R.string.trigger_wave, SensorRequirement.PROXIMITY),
    TriggerRow("lights_off", R.string.trigger_lights_off, SensorRequirement.LIGHT),
    TriggerRow("lights_on", R.string.trigger_lights_on, SensorRequirement.LIGHT),
)

/** Pool ids grouped by the trigger category screen that owns them. */
internal val batteryPools = listOf(
    "battery_critical", "battery_low", "battery_full", "battery_hot",
    "battery_cooled", "battery_recovered", "battery_saver_on", "battery_saver_off",
    "charging_started", "charging_stopped",
)
internal val connectionPools = listOf(
    "headset_plugged", "headset_unplugged", "bluetooth_connected",
    "bluetooth_disconnected", "wifi_connected", "wifi_disconnected",
    "vpn_connected", "vpn_disconnected", "airplane_mode_on", "airplane_mode_off",
)
internal val screenPools = listOf("morning", "late_night", "screen_on_late", "unlock", "idle")
internal val schedulePools = listOf("scheduled_morning", "scheduled_night")
internal val storagePools = listOf("storage_low", "storage_cleared")
internal val sensorPools = listOf(
    "face_down", "shaken", "moved_after_still", "still_too_long",
    "wave", "lights_off", "lights_on",
)
internal val devicePools = listOf("device_booted")
