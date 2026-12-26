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
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.service.CompanionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val settings: Settings = Settings(),
    val lastLine: String = "",
    val running: Boolean = false,
    val batteryExempt: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SassStore(application)
    private val running = MutableStateFlow(false)
    private val batteryExempt = MutableStateFlow(false)

    val uiState: StateFlow<UiState> =
        combine(store.settings, store.lastLine, running, batteryExempt) { settings, lastLine, isRunning, exempt ->
            UiState(settings = settings, lastLine = lastLine, running = isRunning, batteryExempt = exempt)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private val app: Application get() = getApplication()

    fun setMuted(value: Boolean) = updateSettings { it.copy(muted = value) }

    fun setQuietHoursEnabled(value: Boolean) = updateSettings { it.copy(quietHoursEnabled = value) }

    fun setQuietStart(minuteOfDay: Int) =
        updateSettings { it.copy(quietStartMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun setQuietEnd(minuteOfDay: Int) =
        updateSettings { it.copy(quietEndMinuteOfDay = minuteOfDay.coerceIn(0, 1439)) }

    fun saySomething() {
        ContextCompat.startForegroundService(app, CompanionService.intent(app, CompanionService.ACTION_SAY))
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
