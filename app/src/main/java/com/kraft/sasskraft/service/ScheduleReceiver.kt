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
 * Receives the daily schedule alarms set by [CompanionService] and hands the trigger to
 * the running service. The alarm only fires for a companion the user left on; the
 * service checks the grace window before speaking.
 */
class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SCHEDULE_DUE) return
        val kindName = intent.getStringExtra(EXTRA_KIND) ?: return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = SassStore(appContext).settings.first().companionEnabled
                if (!enabled) return@launch
                val serviceIntent = CompanionService.intent(appContext, CompanionService.ACTION_SCHEDULE_TICK)
                    .putExtra(CompanionService.EXTRA_SCHEDULE_KIND, kindName)
                runCatching {
                    ContextCompat.startForegroundService(appContext, serviceIntent)
                }.onFailure { Log.w(TAG, "could not deliver schedule $kindName", it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SCHEDULE_DUE = "com.kraft.sasskraft.action.SCHEDULE_DUE"
        const val EXTRA_KIND = "kind"
        private const val TAG = "SassKraftSchedule"
    }
}
