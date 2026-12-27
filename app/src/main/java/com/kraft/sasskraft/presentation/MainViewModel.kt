/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.data.voice.TtsVoiceCatalog
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.SNOOZE_ONE_HOUR_MILLIS
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.VoicePack
import com.kraft.sasskraft.domain.pauseUntilNextMinute
import com.kraft.sasskraft.service.CompanionService
import com.kraft.sasskraft.service.SassTileService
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
    val history: List<HistoryEntry> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SassStore(application)
    private val batteryExempt = MutableStateFlow(false)
    private val availableVoices = MutableStateFlow<List<String>>(emptyList())

    private val baseState =
        combine(
            store.settings,
            store.lastLine,
            batteryExempt,
            availableVoices,
        ) { settings, lastLine, exempt, voices ->
            UiState(
                settings = settings,
                lastLine = lastLine,
                running = settings.companionEnabled,
                batteryExempt = exempt,
                availableVoices = voices,
            )
        }

    val uiState: StateFlow<UiState> =
        combine(baseState, store.history) { state, history ->
            state.copy(history = history)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private val app: Application get() = getApplication()

    init {
        viewModelScope.launch {
            availableVoices.value = TtsVoiceCatalog.offlineEnglishVoices(app)
            // After a system or user "force stop" the process dies without changing the flag.
            // Reopening the app is an explicit foreground action, so restart the companion to
            // match the state the UI reports.
            if (store.settings.first().companionEnabled) {
                ContextCompat.startForegroundService(app, CompanionService.intent(app))
                requestTileRefresh()
            }
        }
    }

    fun setMuted(value: Boolean) = updateSettings { it.copy(muted = value) }

    fun setQuietHoursEnabled(value: Boolean) = updateSettings { it.copy(quietHoursEnabled = value) }

    fun setObeyRinger(value: Boolean) = updateSettings { it.copy(obeyRingerMode = value) }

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

    fun setScheduledMorning(minuteOfDay: Int) =
        updateSettings { it.copy(scheduledMorningMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setScheduledNight(minuteOfDay: Int) =
        updateSettings { it.copy(scheduledNightMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setGlobalCooldown(seconds: Int) =
        updateSettings { it.copy(globalCooldownSeconds = seconds.coerceAtLeast(0)) }

    fun setLowBatteryPercent(percent: Int) =
        updateSettings { it.copy(lowBatteryPercent = percent.coerceIn(1, 99)) }

    fun setHotBatteryC(celsius: Float) =
        updateSettings { it.copy(hotBatteryC = celsius.coerceIn(20f, 70f)) }

    fun setPoolEnabled(poolId: String, enabled: Boolean) = updateSettings { current ->
        if (enabled) {
            current.copy(disabledPools = current.disabledPools - poolId)
        } else {
            current.copy(disabledPools = current.disabledPools + poolId)
        }
    }

    fun setUseClips(value: Boolean) =
        updateSettings { it.copy(voice = it.voice.copy(useClips = value)) }

    fun setVoicePack(pack: VoicePack) =
        updateSettings { it.copy(voice = it.voice.copy(voicePack = pack)) }

    fun setPersona(persona: Persona) =
        updateSettings { it.copy(voice = it.voice.copy(persona = persona)) }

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

    fun clearHistory() {
        viewModelScope.launch { store.clearHistory() }
    }

    fun saySomething() = startCompanionService(CompanionService.ACTION_SAY)

    fun testVoice() = startCompanionService(CompanionService.ACTION_TEST_VOICE)

    fun testSystemVoice() = startCompanionService(CompanionService.ACTION_TEST_SYSTEM_VOICE)

    fun startCompanion() = startCompanionService()

    /**
     * Every path that starts the service marks the companion enabled, so the boot receiver and
     * the tile agree with the UI about whether the user left it running.
     */
    private fun startCompanionService(action: String? = null) {
        viewModelScope.launch {
            store.saveSettings(store.settings.first().copy(companionEnabled = true))
            ContextCompat.startForegroundService(app, CompanionService.intent(app, action))
            requestTileRefresh()
        }
    }

    fun stopCompanion() {
        viewModelScope.launch {
            store.saveSettings(store.settings.first().copy(companionEnabled = false))
            app.stopService(CompanionService.intent(app))
            requestTileRefresh()
        }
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
            "package:${app.packageName}".toUri(),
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
            requestTileRefresh()
        }
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(app, ComponentName(app, SassTileService::class.java))
        }
    }
}
