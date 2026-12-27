/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Looper
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.domain.ALL_DAYS_MASK
import com.kraft.sasskraft.domain.EngineState
import com.kraft.sasskraft.domain.SNOOZE_ONE_HOUR_MILLIS
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.dayBit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/**
 * Service-level wiring that the pure domain tests cannot see: persisted settings drive
 * alarm scheduling, the call and quiet-phone gates compare real AudioManager state before
 * anything is spoken, and service commands reach the store.
 *
 * Nothing here is allowed to actually reach a speech engine: the gates are asserted by
 * checking the engine state was never written, and the one test that opens the gate stops
 * at the state write that happens immediately before playback.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CompanionServiceTest {

    private lateinit var app: Application
    private lateinit var store: SassStore
    private var controller: ServiceController<CompanionService>? = null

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

    @After
    fun tearDown() {
        controller?.destroy()
        controller = null
    }

    private fun save(settings: Settings) {
        runBlocking { store.saveSettings(settings) }
    }

    private fun waitFor(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("condition was not met within ${timeoutMs}ms", condition())
    }

    private fun settle(millis: Long = 300) {
        val deadline = System.currentTimeMillis() + millis
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    private fun startService(
        action: String?,
        beforeStart: (CompanionService) -> Unit = {},
    ): CompanionService {
        val c = Robolectric.buildService(CompanionService::class.java, CompanionService.intent(app, action))
            .create()
        controller = c
        beforeStart(c.get())
        c.startCommand(0, 1)
        return c.get()
    }

    private fun alarms(): List<ShadowAlarmManager.ScheduledAlarm> =
        shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms

    private fun lastSpokenAt(): Long = runBlocking { store.state.first().lastSpokenAt }

    private fun sendBatteryChanged(level: Int, plugged: Boolean = false) {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_LEVEL, level)
            .putExtra(BatteryManager.EXTRA_SCALE, 100)
            .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
            .putExtra(BatteryManager.EXTRA_PLUGGED, if (plugged) BatteryManager.BATTERY_PLUGGED_USB else 0)
            .putExtra(BatteryManager.EXTRA_TEMPERATURE, 300)
        app.sendBroadcast(intent)
    }

    @Test
    fun snooze_command_pauses_automatic_triggers_for_an_hour() {
        val before = System.currentTimeMillis()
        startService(CompanionService.ACTION_SNOOZE)
        waitFor { runBlocking { store.settings.first().pausedUntilMillis } > before }
        val pausedUntil = runBlocking { store.settings.first().pausedUntilMillis }
        assertTrue(pausedUntil >= before + SNOOZE_ONE_HOUR_MILLIS)
        assertTrue(pausedUntil <= System.currentTimeMillis() + SNOOZE_ONE_HOUR_MILLIS)
    }

    @Test
    fun a_call_in_progress_blocks_even_the_manual_trigger() {
        save(Settings(companionEnabled = true, quietHoursEnabled = false))
        // Set the mode before the command runs: emit() launches on Main.immediate, so the
        // gate is checked on the same thread the command is delivered on.
        startService(CompanionService.ACTION_SAY) { service ->
            service.getSystemService(AudioManager::class.java).setMode(AudioManager.MODE_IN_CALL)
        }
        settle()
        assertEquals("the engine must not run while a call is active", 0L, lastSpokenAt())
    }

    @Test
    fun silent_ringer_blocks_an_automatic_trigger() {
        save(
            Settings(
                companionEnabled = true,
                obeyRingerMode = true,
                quietHoursEnabled = false,
                muted = false,
                globalCooldownSeconds = 0,
            ),
        )
        val service = startService(null)
        // Wait until the service has loaded the saved settings: companion on → two alarms.
        waitFor { alarms().isNotEmpty() }
        val audio = service.getSystemService(AudioManager::class.java)
        audio.setRingerMode(AudioManager.RINGER_MODE_SILENT)

        sendBatteryChanged(100) // baseline reading, never fires
        sendBatteryChanged(10) // low battery edge while the phone is silent
        settle()
        assertEquals("a silent phone must swallow the automatic trigger", 0L, lastSpokenAt())

        // Control: with the ringer back to normal the same edge reaches the engine, which
        // writes its state before speaking. The line is never awaited here.
        audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL)
        sendBatteryChanged(60)
        sendBatteryChanged(10)
        waitFor { lastSpokenAt() > 0L }
    }

    @Test
    fun schedule_alarms_follow_the_configured_day_masks() {
        val monday = dayBit(DayOfWeek.MONDAY)
        save(
            Settings(
                companionEnabled = true,
                scheduledMorningDays = monday,
                scheduledNightDays = 0,
                scheduledMorningMinuteOfDay = 8 * 60,
                scheduledNightMinuteOfDay = 23 * 60 + 30,
            ),
        )
        startService(null)
        waitFor { alarms().size == 1 }

        val alarm = alarms().single()
        assertTrue("the alarm should be allow-while-idle", alarm.isAllowWhileIdle)
        @Suppress("DEPRECATION")
        val pendingIntent = shadowOf(alarm.operation)
        val scheduled = pendingIntent.savedIntent
        assertEquals(ScheduleReceiver.ACTION_SCHEDULE_DUE, scheduled.action)
        assertEquals(TriggerKind.SCHEDULED_MORNING.name, scheduled.getStringExtra(ScheduleReceiver.EXTRA_KIND))
        val at = Instant.ofEpochMilli(alarm.triggerAtMs).atZone(ZoneId.systemDefault())
        assertEquals(DayOfWeek.MONDAY, at.dayOfWeek)
        assertEquals(8, at.hour)
        assertEquals(0, at.minute)

        // Switching the night slot back on arms a second alarm for it.
        val current = runBlocking { store.settings.first() }
        runBlocking { store.saveSettings(current.copy(scheduledNightDays = ALL_DAYS_MASK)) }
        waitFor { alarms().size == 2 }
    }
}
