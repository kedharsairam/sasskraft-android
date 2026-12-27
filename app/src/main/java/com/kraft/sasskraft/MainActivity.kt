/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.kraft.sasskraft.presentation.MainActions
import com.kraft.sasskraft.presentation.MainScreen
import com.kraft.sasskraft.presentation.MainViewModel
import com.kraft.sasskraft.ui.theme.SassKraftTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    private val actions get() = MainActions(
        toggleMute = viewModel::setMuted,
        saySomething = viewModel::saySomething,
        start = viewModel::startCompanion,
        stop = viewModel::stopCompanion,
        snooze = viewModel::snooze,
        pauseUntilMorning = viewModel::pauseUntilMorning,
        resume = viewModel::resume,
        quietEnabled = viewModel::setQuietHoursEnabled,
        quietStart = viewModel::setQuietStart,
        quietEnd = viewModel::setQuietEnd,
        poolEnabled = viewModel::setPoolEnabled,
        poolCooldown = viewModel::setPoolCooldown,
        previewPool = viewModel::previewPool,
        morningStart = viewModel::setMorningStart,
        morningEnd = viewModel::setMorningEnd,
        lateNightStart = viewModel::setLateNightStart,
        lateNightEnd = viewModel::setLateNightEnd,
        globalCooldown = viewModel::setGlobalCooldown,
        useClips = viewModel::setUseClips,
        voicePack = viewModel::setVoicePack,
        persona = viewModel::setPersona,
        voiceName = viewModel::setVoiceName,
        basePitch = viewModel::setBasePitch,
        baseRate = viewModel::setBaseRate,
        speechVolume = viewModel::setSpeechVolume,
        testVoice = viewModel::testVoice,
        testSystemVoice = viewModel::testSystemVoice,
        allowBackground = viewModel::requestBatteryExemption,
        obeyRinger = viewModel::setObeyRinger,
        lowBattery = viewModel::setLowBatteryPercent,
        hotBattery = viewModel::setHotBatteryC,
        scheduledMorning = viewModel::setScheduledMorning,
        scheduledNight = viewModel::setScheduledNight,
        scheduledDay = viewModel::setScheduledDay,
        clearHistory = viewModel::clearHistory,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val notificationPermission =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SassKraftTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    MainScreen(
                        state = state,
                        actions = actions,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBatteryExemption()
    }
}
