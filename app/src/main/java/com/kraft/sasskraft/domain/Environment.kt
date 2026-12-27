/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** The phone's ringer mode, free of Android constants so the gate is testable. */
enum class SoundMode { NORMAL, VIBRATE, SILENT }

/**
 * The phone's audio mode, free of Android constants. [RINGING] is an incoming call the
 * user has not answered yet; [IN_CALL] is a carrier call; [IN_COMMUNICATION] is a VoIP
 * call. The companion must not talk over any of them.
 */
enum class AudioMode { NORMAL, RINGING, IN_CALL, IN_COMMUNICATION }

/**
 * True when the phone is deliberately quiet: on silent or vibrate, or under Do Not
 * Disturb. The service treats this as a gate for automatic triggers only — the manual
 * button and voice tests are things the user asked for out loud.
 */
fun isPhoneQuiet(soundMode: SoundMode, dndActive: Boolean): Boolean =
    soundMode != SoundMode.NORMAL || dndActive

/**
 * True while a call is ringing or in progress. Speech is skipped entirely then — talking
 * into someone's call is worse than saying nothing.
 */
fun isCallMode(mode: AudioMode): Boolean =
    mode == AudioMode.RINGING || mode == AudioMode.IN_CALL || mode == AudioMode.IN_COMMUNICATION
