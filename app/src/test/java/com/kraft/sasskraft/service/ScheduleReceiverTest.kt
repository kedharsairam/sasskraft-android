/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.core.content.ContextCompat
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.domain.EngineState
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.TriggerKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBroadcastPendingResult
import java.util.concurrent.TimeUnit

/**
 * The daily alarm lands on [ScheduleReceiver], which checks the companion is on and hands
 * the tick to the running service. The receiver is registered and fired through the real
 * broadcast path so the goAsync background read of the persisted settings is exercised.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduleReceiverTest {

    private lateinit var app: Application
    private lateinit var store: SassStore

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        store = SassStore(app)
        runBlocking {
            store.saveSettings(Settings(companionEnabled = false))
            store.saveState(EngineState())
            store.clearHistory()
        }
    }

    /**
     * Broadcasts [intent] to a registered receiver and, when the receiver went async,
     * waits for its background settings read to finish and call `finish()`.
     */
    private fun dispatch(intent: Intent, expectAsync: Boolean = true) {
        val receiver = ScheduleReceiver()
        val filter = IntentFilter().apply {
            addAction(ScheduleReceiver.ACTION_SCHEDULE_DUE)
            addAction("com.example.SOMETHING_ELSE")
        }
        ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        try {
            app.sendBroadcast(intent)
            shadowOf(Looper.getMainLooper()).idle()
            val shadow = shadowOf(receiver)
            if (expectAsync) {
                assertTrue("the receiver should use goAsync for its settings read", shadow.wentAsync())
                val pending = shadow.originalPendingResult!!
                Shadow.extract<ShadowBroadcastPendingResult>(pending).future.get(5, TimeUnit.SECONDS)
            } else {
                assertFalse("the receiver should bail out before going async", shadow.wentAsync())
            }
            shadowOf(Looper.getMainLooper()).idle()
        } finally {
            app.unregisterReceiver(receiver)
        }
    }

    private fun setCompanionEnabled(enabled: Boolean) {
        runBlocking { store.saveSettings(Settings(companionEnabled = enabled)) }
        val deadline = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < deadline) {
            if (runBlocking { store.settings.first().companionEnabled == enabled }) return
            Thread.sleep(10)
        }
        error("settings never reported companionEnabled=$enabled")
    }

    @Test
    fun enabled_companion_forwards_the_schedule_tick_to_the_service() {
        setCompanionEnabled(true)
        dispatch(
            Intent(ScheduleReceiver.ACTION_SCHEDULE_DUE)
                .putExtra(ScheduleReceiver.EXTRA_KIND, TriggerKind.SCHEDULED_MORNING.name),
        )
        val started = shadowOf(app).nextStartedService
        assertEquals(CompanionService.ACTION_SCHEDULE_TICK, started?.action)
        assertEquals(CompanionService::class.java.name, started?.component?.className)
        assertEquals(
            TriggerKind.SCHEDULED_MORNING.name,
            started?.getStringExtra(CompanionService.EXTRA_SCHEDULE_KIND),
        )
    }

    @Test
    fun disabled_companion_starts_nothing() {
        setCompanionEnabled(false)
        dispatch(
            Intent(ScheduleReceiver.ACTION_SCHEDULE_DUE)
                .putExtra(ScheduleReceiver.EXTRA_KIND, TriggerKind.SCHEDULED_NIGHT.name),
        )
        assertNull("no service should start while the companion is off", shadowOf(app).nextStartedService)
    }

    @Test
    fun a_foreign_action_is_ignored() {
        setCompanionEnabled(true)
        dispatch(
            Intent("com.example.SOMETHING_ELSE").putExtra(ScheduleReceiver.EXTRA_KIND, "SCHEDULED_MORNING"),
            expectAsync = false,
        )
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test
    fun a_tick_without_a_kind_is_ignored() {
        setCompanionEnabled(true)
        dispatch(Intent(ScheduleReceiver.ACTION_SCHEDULE_DUE), expectAsync = false)
        assertNull(shadowOf(app).nextStartedService)
    }
}
