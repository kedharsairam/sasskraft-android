/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.kraft.sasskraft.data.SassStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Resumes the companion after a reboot, but only if the user had it switched on
 * ([com.kraft.sasskraft.domain.Settings.companionEnabled]). A user who tapped Stop
 * meant it; a reboot does not get to overrule that.
 *
 * The service starts as a `specialUse` foreground service on API 34+ because Android 15
 * forbids BOOT_COMPLETED from launching `mediaPlayback`.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = SassStore(appContext).settings.first().companionEnabled
                if (enabled) {
                    runCatching {
                        val intent = CompanionService.intent(appContext)
                            .putExtra(CompanionService.EXTRA_FROM_BOOT, true)
                        ContextCompat.startForegroundService(appContext, intent)
                    }.onFailure { Log.w(TAG, "boot autostart failed", it) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "SassKraftBoot"
    }
}
