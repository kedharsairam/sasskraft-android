/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.VoicePack
import java.time.DayOfWeek

/** Every action the screen can trigger; grouped so the composable signature stays readable. */
data class MainActions(
    val toggleMute: (Boolean) -> Unit,
    val saySomething: () -> Unit,
    val start: () -> Unit,
    val stop: () -> Unit,
    val snooze: (Long) -> Unit,
    val pauseUntilMorning: () -> Unit,
    val resume: () -> Unit,
    val quietEnabled: (Boolean) -> Unit,
    val quietStart: (Int) -> Unit,
    val quietEnd: (Int) -> Unit,
    val poolEnabled: (String, Boolean) -> Unit,
    val poolCooldown: (String, Int) -> Unit,
    val previewPool: (String) -> Unit,
    val morningStart: (Int) -> Unit,
    val morningEnd: (Int) -> Unit,
    val lateNightStart: (Int) -> Unit,
    val lateNightEnd: (Int) -> Unit,
    val globalCooldown: (Int) -> Unit,
    val useClips: (Boolean) -> Unit,
    val voicePack: (VoicePack) -> Unit,
    val persona: (Persona) -> Unit,
    val voiceName: (String) -> Unit,
    val basePitch: (Float) -> Unit,
    val baseRate: (Float) -> Unit,
    val speechVolume: (Float) -> Unit,
    val testVoice: () -> Unit,
    val testSystemVoice: () -> Unit,
    val allowBackground: () -> Unit,
    val obeyRinger: (Boolean) -> Unit,
    val lowBattery: (Int) -> Unit,
    val hotBattery: (Float) -> Unit,
    val scheduledMorning: (Int) -> Unit,
    val scheduledNight: (Int) -> Unit,
    val scheduledDay: (TriggerKind, DayOfWeek, Boolean) -> Unit,
    val clearHistory: () -> Unit,
)
