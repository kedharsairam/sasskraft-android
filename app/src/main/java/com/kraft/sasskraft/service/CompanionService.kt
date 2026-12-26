/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kraft.core.KraftResult
import com.kraft.sasskraft.MainActivity
import com.kraft.sasskraft.R
import com.kraft.sasskraft.data.LibraryLoader
import com.kraft.sasskraft.data.SassStore
import com.kraft.sasskraft.data.voice.VoiceEngine
import com.kraft.sasskraft.data.voice.VoiceEngines
import com.kraft.sasskraft.domain.BatteryReading
import com.kraft.sasskraft.domain.CompanionEngine
import com.kraft.sasskraft.domain.SassLibrary
import com.kraft.sasskraft.domain.TriggerEvent
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.batteryTrigger
import com.kraft.sasskraft.domain.unlockTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * The companion's body on Android: a foreground service that listens for battery,
 * charging, screen and unlock broadcasts, asks the [CompanionEngine] whether to say
 * anything, and speaks the line through the [VoiceEngine].
 *
 * All mutable state lives inside the service instance. The engine is stateless; what
 * it remembers is persisted in [SassStore], so a restart resumes cleanly.
 */
class CompanionService : Service() {

    companion object {
        const val ACTION_SAY = "com.kraft.sasskraft.action.SAY"
        const val ACTION_TOGGLE_MUTE = "com.kraft.sasskraft.action.TOGGLE_MUTE"
        private const val CHANNEL_ID = "companion"
        private const val NOTIFICATION_ID = 1


        fun intent(context: Context, action: String? = null): Intent =
            Intent(context, CompanionService::class.java).apply {
                if (action != null) this.action = action
            }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var store: SassStore
    private lateinit var voice: VoiceEngine
    private lateinit var engine: CompanionEngine
    private var inForeground = false
    private var muted = false
    private var lastReading: BatteryReading? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_LOW -> emit(TriggerKind.BATTERY_LOW)
                Intent.ACTION_POWER_CONNECTED -> emit(TriggerKind.CHARGING_STARTED)
                Intent.ACTION_BATTERY_CHANGED -> onBatteryChanged(intent)
            }
        }
    }

    /**
     * Screen and lock events. ACTION_USER_PRESENT fires when the keyguard is dismissed,
     * so unlock is classified by the clock ([unlockTrigger]): morning, late night, or a
     * plain unlock. ACTION_SCREEN_OFF is the "put it down" idle trigger.
     */
    private val deviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_USER_PRESENT -> emit(unlockTrigger(minuteOfDayNow()))
                Intent.ACTION_SCREEN_OFF -> emit(TriggerKind.IDLE)
            }
        }
    }

    /**
     * Battery events are derived from the sticky BATTERY_CHANGED broadcast rather than
     * relying on ACTION_BATTERY_LOW: several OEM builds (including this phone's) do not
     * send the low broadcast reliably. The edge logic lives in the domain
     * ([batteryTrigger]); the first delivery is the baseline and never speaks.
     */
    private fun onBatteryChanged(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val reading = BatteryReading(
            percent = level * 100 / scale,
            plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0,
            full = status == BatteryManager.BATTERY_STATUS_FULL,
        )
        batteryTrigger(lastReading, reading)?.let { emit(it) }
        lastReading = reading
    }

    override fun onCreate() {
        super.onCreate()
        store = SassStore(this)
        val library = when (val loaded = LibraryLoader(assets).load()) {
            is KraftResult.Success -> loaded.data
            is KraftResult.Failure -> SassLibrary(version = 1, pools = emptyMap())
        }
        engine = CompanionEngine(library)
        voice = VoiceEngines.create(this)
        createChannel()
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this,
            deviceReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_OFF)
            },
            // EXPORTED, not NOT_EXPORTED: SystemUI (a separate uid) sends USER_PRESENT, so an
            // unexported filter never sees it. Both actions are protected system broadcasts,
            // so no third-party app can spoof them.
            ContextCompat.RECEIVER_EXPORTED,
        )
        scope.launch {
            store.settings.collect { settings ->
                muted = settings.muted
                if (inForeground) refreshNotification()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        inForeground = true
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        when (intent?.action) {
            ACTION_SAY -> emit(TriggerKind.MANUAL)
            ACTION_TOGGLE_MUTE -> scope.launch {
                val current = store.settings.first()
                store.saveSettings(current.copy(muted = !current.muted))
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(deviceReceiver) }
        scope.cancel()
        voice.shutdown()
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun emit(kind: TriggerKind) {
        val event = TriggerEvent(
            kind = kind,
            atMillis = System.currentTimeMillis(),
            minuteOfDay = minuteOfDayNow(),
        )
        scope.launch { handle(event) }
    }

    private fun minuteOfDayNow(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private suspend fun handle(event: TriggerEvent) {
        val settings = store.settings.first()
        val state = store.state.first()
        val pick = engine.next(state, settings, event) ?: return
        store.saveState(pick.state)
        store.setLastLine(pick.line.text)
        voice.speak(pick.line.text, pick.line.tone)
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = android.app.PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val muteIntent = android.app.PendingIntent.getService(
            this,
            1,
            intent(this, ACTION_TOGGLE_MUTE),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val muteLabel = getString(if (muted) R.string.unmute else R.string.mute)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(if (muted) R.string.notification_muted else R.string.notification_listening))
            .setContentIntent(openIntent)
            .addAction(0, muteLabel, muteIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun refreshNotification() {
        getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification())
    }
}
