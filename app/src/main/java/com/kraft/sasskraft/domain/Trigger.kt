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

    /**
     * The battery cooled back below the hot threshold minus hysteresis after having been
     * hot, or climbed back above the low threshold after having been at or below it.
     * Both are edges in [batteryTrigger], so the existing hot/low warnings are not repeated.
     */
    BATTERY_COOLED("battery_cooled"),
    BATTERY_RECOVERED("battery_recovered"),

    /** The system battery saver was switched on or off (ACTION_POWER_SAVE_MODE_CHANGED). */
    BATTERY_SAVER_ON("battery_saver_on"),
    BATTERY_SAVER_OFF("battery_saver_off"),

    /** Airplane mode was switched on or off (ACTION_AIRPLANE_MODE_CHANGED). */
    AIRPLANE_MODE_ON("airplane_mode_on"),
    AIRPLANE_MODE_OFF("airplane_mode_off"),

    /** A VPN network appeared or disappeared (ConnectivityManager TRANSPORT_VPN callback). */
    VPN_CONNECTED("vpn_connected"),
    VPN_DISCONNECTED("vpn_disconnected"),

    /** Storage space was reclaimed after a low-storage warning (ACTION_DEVICE_STORAGE_OK). */
    STORAGE_CLEARED("storage_cleared"),

    /** The companion resumed after a reboot (BootReceiver hands the service this event). */
    DEVICE_BOOTED("device_booted"),

    /**
     * Sensor triggers. The accelerometer and proximity sensor are only read while the
     * screen is on; the light sensor is an on-change sensor listened to at its natural
     * rate. Hardware without the sensor shows its rows as unavailable in the app.
     */
    FACE_DOWN("face_down"),
    SHAKEN("shaken"),
    MOVED_AFTER_STILL("moved_after_still"),
    STILL_TOO_LONG("still_too_long"),
    WAVE("wave"),
    LIGHTS_OFF("lights_off"),
    LIGHTS_ON("lights_on"),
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
