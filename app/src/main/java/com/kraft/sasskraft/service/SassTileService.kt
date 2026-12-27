/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.kraft.sasskraft.R
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.domain.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings tile: tap starts the companion when it is off, or toggles mute while it
 * is on. The subtitle and active state mirror the same settings the notification uses.
 */
class SassTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store by lazy { SassStore(this) }

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { updateTile(store.settings.first()) }
    }

    override fun onClick() {
        val action = { handleClick() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isLocked) {
            unlockAndRun(action)
        } else {
            action()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun handleClick() {
        scope.launch {
            val current = store.settings.first()
            if (!current.companionEnabled) {
                store.saveSettings(current.copy(companionEnabled = true))
                runCatching {
                    ContextCompat.startForegroundService(
                        this@SassTileService,
                        CompanionService.intent(this@SassTileService),
                    )
                }
            } else {
                store.saveSettings(current.copy(muted = !current.muted))
            }
            updateTile(store.settings.first())
        }
    }

    private fun updateTile(current: Settings) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.app_name)
        val paused = current.isPausedAt(System.currentTimeMillis())
        val subtitle = when {
            !current.companionEnabled -> getString(R.string.tile_off)
            current.muted -> getString(R.string.tile_muted)
            paused -> getString(R.string.tile_paused)
            else -> getString(R.string.tile_on)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.state = if (current.companionEnabled && !current.muted && !paused) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.updateTile()
    }
}
