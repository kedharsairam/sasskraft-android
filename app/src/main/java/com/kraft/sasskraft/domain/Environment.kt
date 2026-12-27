/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** The phone's ringer mode, free of Android constants so the gate is testable. */
enum class SoundMode { NORMAL, VIBRATE, SILENT }

/**
 * True when the phone is deliberately quiet: on silent or vibrate, or under Do Not
 * Disturb. The service treats this as a gate for automatic triggers only — the manual
 * button and voice tests are things the user asked for out loud.
 */
fun isPhoneQuiet(soundMode: SoundMode, dndActive: Boolean): Boolean =
    soundMode != SoundMode.NORMAL || dndActive
