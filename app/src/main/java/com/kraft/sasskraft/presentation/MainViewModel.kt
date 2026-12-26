/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.data.voice.TtsVoiceCatalog
import com.kraft.sasskraft.domain.SNOOZE_ONE_HOUR_MILLIS
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.pauseUntilNextMinute
import com.kraft.sasskraft.service.CompanionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class UiState(
    val settings: Settings = Settings(),
    val lastLine: String = "",
    val running: Boolean = false,
    val batteryExempt: Boolean = false,
    val availableVoices: List<String> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SassStore(application)
    private val running = MutableStateFlow(false)
    private val batteryExempt = MutableStateFlow(false)
    private val availableVoices = MutableStateFlow<List<String>>(emptyList())

    val uiState: StateFlow<UiState> =
        combine(
            store.settings,
            store.lastLine,
            running,
            batteryExempt,
            availableVoices,
        ) { settings, lastLine, isRunning, exempt, voices ->
            UiState(
                settings = settings,
                lastLine = lastLine,
                running = isRunning,
                batteryExempt = exempt,
                availableVoices = voices,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private val app: Application get() = getApplication()

    init {
        viewModelScope.launch {
            availableVoices.value = TtsVoiceCatalog.offlineEnglishVoices(app)
        }
    }

    fun setMuted(value: Boolean) = updateSettings { it.copy(muted = value) }

    fun setQuietHoursEnabled(value: Boolean) = updateSettings { it.copy(quietHoursEnabled = value) }

    fun setQuietStart(minuteOfDay: Int) =
        updateSettings { it.copy(quietStartMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setQuietEnd(minuteOfDay: Int) =
        updateSettings { it.copy(quietEndMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setMorningStart(minuteOfDay: Int) =
        updateSettings { it.copy(morningStartMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setMorningEnd(minuteOfDay: Int) =
        updateSettings { it.copy(morningEndMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setLateNightStart(minuteOfDay: Int) =
        updateSettings { it.copy(lateNightStartMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setLateNightEnd(minuteOfDay: Int) =
        updateSettings { it.copy(lateNightEndMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setGlobalCooldown(seconds: Int) =
        updateSettings { it.copy(globalCooldownSeconds = seconds.coerceAtLeast(0)) }

    fun setPoolEnabled(poolId: String, enabled: Boolean) = updateSettings { current ->
        if (enabled) {
            current.copy(disabledPools = current.disabledPools - poolId)
        } else {
            current.copy(disabledPools = current.disabledPools + poolId)
        }
    }

    fun setUseClips(value: Boolean) =
        updateSettings { it.copy(voice = it.voice.copy(useClips = value)) }

    fun setBasePitch(value: Float) =
        updateSettings { it.copy(voice = it.voice.copy(basePitch = value.coerceIn(0.7f, 1.3f))) }

    fun setBaseRate(value: Float) =
        updateSettings { it.copy(voice = it.voice.copy(baseRate = value.coerceIn(0.6f, 1.4f))) }

    fun setVoiceName(name: String) =
        updateSettings { it.copy(voice = it.voice.copy(voiceName = name)) }

    fun snoozeOneHour() = updateSettings {
        it.copy(pausedUntilMillis = System.currentTimeMillis() + SNOOZE_ONE_HOUR_MILLIS)
    }

    /** Pauses automatic triggers until the end of the quiet-hours window (the morning). */
    fun pauseUntilMorning() {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        updateSettings {
            it.copy(pausedUntilMillis = pauseUntilNextMinute(now, minute, it.quietEndMinuteOfDay))
        }
    }

    fun resume() = updateSettings { it.copy(pausedUntilMillis = 0L) }

    fun saySomething() {
        ContextCompat.startForegroundService(app, CompanionService.intent(app, CompanionService.ACTION_SAY))
        running.value = true
    }

    fun testVoice() {
        ContextCompat.startForegroundService(app, CompanionService.intent(app, CompanionService.ACTION_TEST_VOICE))
        running.value = true
    }

    fun startCompanion() {
        ContextCompat.startForegroundService(app, CompanionService.intent(app))
        running.value = true
    }

    fun stopCompanion() {
        app.stopService(CompanionService.intent(app))
        running.value = false
    }

    /** Re-reads the system's battery-optimization exemption. Call from onResume. */
    fun refreshBatteryExemption() {
        val power = app.getSystemService(PowerManager::class.java)
        batteryExempt.value = power?.isIgnoringBatteryOptimizations(app.packageName) == true
    }

    /** Opens the system dialog asking to exempt this app from battery optimization. */
    fun requestBatteryExemption() {
        val direct = Intent(
            AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${app.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { app.startActivity(direct) }.isFailure) {
            runCatching { app.startActivity(fallback) }
        }
    }

    private fun updateSettings(transform: (Settings) -> Settings) {
        viewModelScope.launch {
            store.saveSettings(transform(store.settings.first()))
        }
    }
}
