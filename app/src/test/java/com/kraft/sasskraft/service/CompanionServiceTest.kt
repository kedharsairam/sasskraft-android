/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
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
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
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

    private fun spokenPools(): Map<String, Long> = runBlocking { store.state.first().lastSpokenByPool }

    private fun sensorManager(): SensorManager = app.getSystemService(SensorManager::class.java)

    private fun addSensor(type: Int, range: Float): Sensor {
        val sensor = SensorBuilder.newBuilder()
            .setType(type)
            .setName("test-sensor-$type")
            .setMaximumRange(range)
            .setMinDelay(0)
            .build()
        shadowOf(sensorManager()).addSensor(sensor)
        return sensor
    }

    private fun sendSensor(sensor: Sensor, vararg values: Float) {
        // The two-argument overload delivers only to listeners registered for this sensor,
        // matching what the real SensorManager does.
        shadowOf(sensorManager()).sendSensorEventToListeners(
            SensorEventBuilder.newBuilder(sensor, values).build(),
            sensor,
        )
    }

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

    @Test
    fun boot_extra_emits_device_booted() {
        save(Settings(companionEnabled = true, quietHoursEnabled = false, globalCooldownSeconds = 0))
        val bootIntent = CompanionService.intent(app)
            .putExtra(CompanionService.EXTRA_FROM_BOOT, true)
        val c = Robolectric.buildService(CompanionService::class.java, bootIntent).create()
        controller = c
        c.startCommand(0, 1)
        waitFor { spokenPools().containsKey("device_booted") }
    }

    @Test
    fun storage_cleared_fires_only_after_a_low_warning() {
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf("storage_low" to 0, "storage_cleared" to 0),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }

        app.sendBroadcast(Intent(Intent.ACTION_DEVICE_STORAGE_OK))
        settle()
        assertTrue(
            "storage cleared must not fire without a low warning first",
            !spokenPools().containsKey("storage_cleared"),
        )

        app.sendBroadcast(Intent(Intent.ACTION_DEVICE_STORAGE_LOW))
        waitFor { spokenPools().containsKey("storage_low") }
        app.sendBroadcast(Intent(Intent.ACTION_DEVICE_STORAGE_OK))
        waitFor { spokenPools().containsKey("storage_cleared") }
    }

    @Test
    fun power_save_broadcast_fires_saver_on_and_off() {
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(false)
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf("battery_saver_on" to 0, "battery_saver_off" to 0),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }

        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(true)
        app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        waitFor { spokenPools().containsKey("battery_saver_on") }

        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(false)
        app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        waitFor { spokenPools().containsKey("battery_saver_off") }
    }

    @Test
    fun airplane_mode_broadcast_fires_on_and_off() {
        AndroidSettings.Global.putInt(
            app.contentResolver,
            AndroidSettings.Global.AIRPLANE_MODE_ON,
            0,
        )
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf("airplane_mode_on" to 0, "airplane_mode_off" to 0),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }

        app.sendBroadcast(
            Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).putExtra("state", true),
        )
        waitFor { spokenPools().containsKey("airplane_mode_on") }

        app.sendBroadcast(
            Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).putExtra("state", false),
        )
        waitFor { spokenPools().containsKey("airplane_mode_off") }
    }

    @Test
    fun accelerometer_and_proximity_events_reach_their_triggers() {
        val accel = addSensor(Sensor.TYPE_ACCELEROMETER, 19.6f)
        val proximity = addSensor(Sensor.TYPE_PROXIMITY, 5f)
        addSensor(Sensor.TYPE_LIGHT, 40000f)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf(
                    "face_down" to 0,
                    "shaken" to 0,
                    "wave" to 0,
                ),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }

        // Face down: gravity into the screen holds for the 300 ms confirm window.
        sendSensor(accel, 0f, 0f, -9.81f)
        Thread.sleep(320)
        sendSensor(accel, 0f, 0f, -9.81f)
        waitFor { spokenPools().containsKey("face_down") }

        // Shake: two spikes above 2 g with at least 250 ms between them.
        sendSensor(accel, 0f, 0f, 25f)
        Thread.sleep(300)
        sendSensor(accel, 0f, 0f, 25f)
        waitFor { spokenPools().containsKey("shaken") }

        // Wave: far -> near -> far inside 1.5 s.
        sendSensor(proximity, 5f)
        sendSensor(proximity, 0f)
        Thread.sleep(60)
        sendSensor(proximity, 5f)
        waitFor { spokenPools().containsKey("wave") }
    }

    @Test
    fun light_sensor_events_emit_lights_off_and_on() {
        val light = addSensor(Sensor.TYPE_LIGHT, 40000f)
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf("lights_off" to 0, "lights_on" to 0),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }

        sendSensor(light, 100f) // bright baseline, never fires
        sendSensor(light, 0.5f)
        waitFor { spokenPools().containsKey("lights_off") }

        sendSensor(light, 80f)
        waitFor { spokenPools().containsKey("lights_on") }
    }

    @Test
    fun screen_off_unregisters_motion_sensors_and_keeps_light_running() {
        val accel = addSensor(Sensor.TYPE_ACCELEROMETER, 19.6f)
        val proximity = addSensor(Sensor.TYPE_PROXIMITY, 5f)
        val light = addSensor(Sensor.TYPE_LIGHT, 40000f)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        save(
            Settings(
                companionEnabled = true,
                quietHoursEnabled = false,
                globalCooldownSeconds = 0,
                poolCooldownSeconds = mapOf("face_down" to 0, "lights_off" to 0),
            ),
        )
        startService(null)
        waitFor { alarms().isNotEmpty() }
        val shadow = shadowOf(sensorManager())
        val listener = shadow.listeners.single()
        assertTrue(shadow.hasListener(listener, accel))
        assertTrue(shadow.hasListener(listener, proximity))
        assertTrue(shadow.hasListener(listener, light))

        sendSensor(light, 100f) // bright baseline before the screen goes off
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        waitFor { !shadow.hasListener(listener, accel) && !shadow.hasListener(listener, proximity) }
        assertTrue("the light sensor stays registered", shadow.hasListener(listener, light))

        // Motion events while the screen is off must not reach the detector.
        sendSensor(accel, 0f, 0f, -9.81f)
        Thread.sleep(320)
        sendSensor(accel, 0f, 0f, -9.81f)
        settle()
        assertTrue(!spokenPools().containsKey("face_down"))

        sendSensor(light, 0.5f)
        waitFor { spokenPools().containsKey("lights_off") }

        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON))
        waitFor { shadow.hasListener(listener, accel) && shadow.hasListener(listener, proximity) }
    }

    @Test
    fun service_starts_without_sensor_hardware() {
        save(Settings(companionEnabled = true, quietHoursEnabled = false))
        startService(null)
        waitFor { alarms().isNotEmpty() }
        assertEquals(0, shadowOf(sensorManager()).listeners.size)
    }
}
