/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * What happened.
 *
 * Adding a trigger later means one new value here and a matching pool in the library —
 * nothing else in the engine changes. [poolId] is the bridge between the two.
 *
 * [bypassesGates] skips mute, quiet hours and every cooldown (the manual button).
 * [exemptFromQuietHours] skips only the quiet-hours window — the late-night nudge is
 * pointless if quiet hours swallow it; mute still silences it.
 */
enum class TriggerKind(
    val poolId: String,
    val bypassesGates: Boolean = false,
    val exemptFromQuietHours: Boolean = false,
) {
    BATTERY_LOW("battery_low"),
    BATTERY_FULL("battery_full"),
    BATTERY_HOT("battery_hot"),
    CHARGING_STARTED("charging_started"),
    CHARGING_STOPPED("charging_stopped"),
    HEADSET_PLUGGED("headset_plugged"),
    HEADSET_UNPLUGGED("headset_unplugged"),
    MORNING("morning"),
    LATE_NIGHT("late_night", exemptFromQuietHours = true),
    UNLOCK("unlock"),
    IDLE("idle"),

    /**
     * Scheduled daily triggers, fired by the alarm the running companion sets. The night
     * nudge is exempt from quiet hours for the same reason late-night unlock is: the point
     * is to say goodnight, so a 22:00-07:00 window must not swallow it. Mute still applies.
     */
    SCHEDULED_MORNING("scheduled_morning"),
    SCHEDULED_NIGHT("scheduled_night", exemptFromQuietHours = true),

    /** Battery dropped to the critical floor (5% by default) while unplugged. */
    BATTERY_CRITICAL("battery_critical"),

    /** The device's storage dropped below the platform's low-storage threshold. */
    STORAGE_LOW("storage_low"),

    /** The default network became, or stopped being, a Wi-Fi network. */
    WIFI_CONNECTED("wifi_connected"),
    WIFI_DISCONNECTED("wifi_disconnected"),

    /** A Bluetooth audio device connected or disconnected. */
    BLUETOOTH_CONNECTED("bluetooth_connected"),
    BLUETOOTH_DISCONNECTED("bluetooth_disconnected"),

    /**
     * The screen woke up inside the late-night window. Exempt from quiet hours for the
     * same reason late-night unlock is — a nudge that quiet hours swallow is pointless —
     * and mute still silences it.
     */
    SCREEN_ON_LATE("screen_on_late", exemptFromQuietHours = true),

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
