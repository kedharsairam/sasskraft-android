/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.service.quicksettings.TileService
import android.util.Log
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
import com.kraft.sasskraft.domain.ALL_DAYS_MASK
import com.kraft.sasskraft.domain.AudioMode
import com.kraft.sasskraft.domain.BatteryReading
import com.kraft.sasskraft.domain.CompanionEngine
import com.kraft.sasskraft.domain.FaceDownDetector
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.LightDetector
import com.kraft.sasskraft.domain.SNOOZE_ONE_HOUR_MILLIS
import com.kraft.sasskraft.domain.SassLibrary
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.ShakeDetector
import com.kraft.sasskraft.domain.SoundMode
import com.kraft.sasskraft.domain.StillnessTracker
import com.kraft.sasskraft.domain.TriggerEvent
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.WaveDetector
import com.kraft.sasskraft.domain.airplaneTrigger
import com.kraft.sasskraft.domain.batteryTrigger
import com.kraft.sasskraft.domain.bluetoothTrigger
import com.kraft.sasskraft.domain.headsetTrigger
import com.kraft.sasskraft.domain.isCallMode
import com.kraft.sasskraft.domain.isPhoneQuiet
import com.kraft.sasskraft.domain.isScheduledDay
import com.kraft.sasskraft.domain.nextScheduleOccurrence
import com.kraft.sasskraft.domain.powerSaveTrigger
import com.kraft.sasskraft.domain.scheduleSlots
import com.kraft.sasskraft.domain.screenOnTrigger
import com.kraft.sasskraft.domain.unlockTrigger
import com.kraft.sasskraft.domain.vpnTrigger
import com.kraft.sasskraft.domain.wifiTrigger
import com.kraft.sasskraft.domain.withinScheduleGrace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/**
 * The companion's body on Android: a foreground service that listens for battery,
 * charging, headset, screen, unlock and daily-schedule events, asks the [CompanionEngine]
 * whether to say anything, and speaks the line through the [VoiceEngine].
 *
 * All mutable state lives inside the service instance. The engine is stateless; what
 * it remembers is persisted in [SassStore], so a restart resumes cleanly.
 *
 * Foreground type: on Android 14+ the service runs as `specialUse` rather than
 * `mediaPlayback` because Android 15 forbids BOOT_COMPLETED receivers from starting a
 * `mediaPlayback` service — and the whole point of the boot receiver is to resume a
 * companion the user had switched on. Below API 34 it keeps `mediaPlayback`.
 */
class CompanionService : Service() {

    companion object {
        const val ACTION_SAY = "com.kraft.sasskraft.action.SAY"
        const val ACTION_TOGGLE_MUTE = "com.kraft.sasskraft.action.TOGGLE_MUTE"
        const val ACTION_SNOOZE = "com.kraft.sasskraft.action.SNOOZE"
        const val ACTION_RESUME = "com.kraft.sasskraft.action.RESUME"
        const val ACTION_TEST_VOICE = "com.kraft.sasskraft.action.TEST_VOICE"
        const val ACTION_TEST_SYSTEM_VOICE = "com.kraft.sasskraft.action.TEST_SYSTEM_VOICE"
        const val ACTION_SCHEDULE_TICK = "com.kraft.sasskraft.action.SCHEDULE_TICK"
        const val ACTION_PAUSE_REFRESH = "com.kraft.sasskraft.action.PAUSE_REFRESH"
        const val ACTION_PREVIEW_POOL = "com.kraft.sasskraft.action.PREVIEW_POOL"
        const val EXTRA_SCHEDULE_KIND = "schedule_kind"
        const val EXTRA_POOL_ID = "pool_id"

        /** Set by [BootReceiver] so the service announces the reboot once it is up. */
        const val EXTRA_FROM_BOOT = "from_boot"

        private const val TAG = "SassKraftService"
        private const val CHANNEL_ID = "companion"
        private const val NOTIFICATION_ID = 1
        private const val TEST_PHRASE = "Testing, testing. This is how I sound."
        private const val MANUAL_POOL = "manual"
        private const val EXTRA_HEADPHONE_STATE = "state"
        private const val HEADPHONE_UNPLUGGED = 0
        private const val HEADPHONE_PLUGGED = 1
        private const val EXTRA_AIRPLANE_STATE = "state"
        private const val SCHEDULE_REQUEST_BASE = 1000
        private const val PAUSE_REFRESH_REQUEST_CODE = 2000

        fun intent(context: Context, action: String? = null): Intent =
            Intent(context, CompanionService::class.java).apply {
                if (action != null) this.action = action
            }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var store: SassStore
    private lateinit var library: SassLibrary
    private lateinit var voice: VoiceEngine
    private lateinit var engine: CompanionEngine
    private var inForeground = false
    private var settings = Settings()
    private var lastReading: BatteryReading? = null
    private var headsetPlugged: Boolean? = null
    private var wifiConnected: Boolean? = null
    private var bluetoothConnected: Boolean? = null
    private var powerSaveOn: Boolean? = null
    private var airplaneModeOn: Boolean? = null
    private var vpnConnected: Boolean? = null

    /** True after the low-storage broadcast; gates storage-cleared so a sticky OK is ignored. */
    private var storageLow = false

    /** The networks the default-network callback currently considers default, and whether each is Wi-Fi. */
    private val defaultNetworks = mutableMapOf<Network, Boolean>()

    /** VPN networks currently reported by the VPN transport callback. */
    private val vpnNetworks = mutableSetOf<Network>()

    // Sensor triggers. The accelerometer and proximity listeners run only while the
    // screen is on; the light sensor (on-change) is registered for the service's lifetime.
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null
    private var lightSensor: Sensor? = null
    private var screenSensorsRegistered = false
    private val faceDownDetector = FaceDownDetector()
    private val shakeDetector = ShakeDetector()
    private val waveDetector = WaveDetector()
    private val lightDetector = LightDetector()
    private var stillnessTracker = StillnessTracker(System.currentTimeMillis())

    private val audioManager: AudioManager? by lazy { getSystemService(AudioManager::class.java) }
    private val focusRequest: AudioFocusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setWillPauseWhenDucked(false)
            .build()
    }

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
     * Storage-low is a regular sticky broadcast (no permission). The sticky value returned
     * at registration is the baseline and does not call onReceive, so only the device
     * actually crossing the low-storage threshold fires. Storage-cleared only fires when
     * this service saw the low broadcast first, so a device that was never low (or a sticky
     * OK delivered at registration) never announces "storage cleared".
     */
    private val storageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_DEVICE_STORAGE_LOW -> {
                    storageLow = true
                    emit(TriggerKind.STORAGE_LOW)
                }
                Intent.ACTION_DEVICE_STORAGE_OK -> if (storageLow) {
                    storageLow = false
                    emit(TriggerKind.STORAGE_CLEARED)
                }
            }
        }
    }

    /**
     * Default-network changes: onCapabilitiesChanged reports the current default network,
     * onLost removes one. Whenever the set of tracked default networks stops or starts
     * being Wi-Fi, the edge function decides whether to speak. Mapping by network avoids
     * firing "disconnected" on the stale onLost that follows a switch to Wi-Fi.
     */
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            defaultNetworks[network] = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            updateWifi(defaultNetworks.values.any { it })
        }

        override fun onLost(network: Network) {
            defaultNetworks.remove(network)
            updateWifi(defaultNetworks.values.any { it })
        }
    }

    /**
     * Any network with the VPN transport appearing or disappearing. Tracking the set of
     * networks avoids a false "disconnected" when one of several VPN networks goes away.
     * No permission beyond ACCESS_NETWORK_STATE is needed; the callback observes state
     * only and cannot route or inspect traffic.
     */
    private val vpnCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            vpnNetworks += network
            updateVpn(vpnNetworks.isNotEmpty())
        }

        override fun onLost(network: Network) {
            vpnNetworks -= network
            updateVpn(vpnNetworks.isNotEmpty())
        }
    }

    /** System battery-saver switch; PowerManager is the source of the current state. */
    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) return
            val on = getSystemService(PowerManager::class.java)?.isPowerSaveMode ?: return
            powerSaveTrigger(powerSaveOn, on)?.let { emit(it) }
            powerSaveOn = on
        }
    }

    /** Airplane mode is a sticky system broadcast; the baseline is read from Settings.Global. */
    private val airplaneReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_AIRPLANE_MODE_CHANGED) return
            val on = intent.getBooleanExtra(EXTRA_AIRPLANE_STATE, false)
            airplaneTrigger(airplaneModeOn, on)?.let { emit(it) }
            airplaneModeOn = on
        }
    }

    /**
     * Accelerometer, proximity and light samples. The accelerometer feeds face-down,
     * shake and stillness detection; proximity feeds the hand-wave detector; light feeds
     * the dark/bright edges. Every detector is pure and lives in the domain, and the
     * accelerometer/proximity registrations are removed when the screen turns off.
     */
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val now = System.currentTimeMillis()
            val values = event.values ?: return
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    if (values.size < 3) return
                    val x = values[0]
                    val y = values[1]
                    val z = values[2]
                    stillnessTracker.onAccelerometer(x, y, z, now)?.let { emit(it) }
                    if (faceDownDetector.onSample(x, y, z, now)) emit(TriggerKind.FACE_DOWN)
                    if (shakeDetector.onSample(x, y, z, now)) emit(TriggerKind.SHAKEN)
                }
                Sensor.TYPE_PROXIMITY -> {
                    if (values.isEmpty()) return
                    val near = values[0] < event.sensor.maximumRange
                    if (waveDetector.onSample(near, now)) emit(TriggerKind.WAVE)
                }
                Sensor.TYPE_LIGHT -> {
                    if (values.isEmpty()) return
                    lightDetector.onSample(values[0])?.let { emit(it) }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /**
     * Bluetooth audio device changes via [AudioDeviceCallback]: no permission needed.
     * "Connected" means at least one Bluetooth audio output is present; the first read
     * at registration is the baseline.
     */
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshBluetoothAudio()

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshBluetoothAudio()
    }

    /**
     * Screen, lock and clock events. ACTION_USER_PRESENT fires when the keyguard is
     * dismissed, so unlock is classified by the clock ([unlockTrigger]) using the user's
     * morning and late-night windows: morning, late night, or a plain unlock.
     * ACTION_SCREEN_OFF is the "put it down" idle trigger; clock changes re-arm the
     * daily schedule alarms.
     */
    private val deviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_USER_PRESENT -> {
                    refreshExpiredPause()
                    scope.launch {
                        val current = store.settings.first()
                        emit(
                            unlockTrigger(
                                minuteOfDay = minuteOfDayNow(),
                                morningStartMinute = current.morningStartMinuteOfDay,
                                morningEndMinute = current.morningEndMinuteOfDay,
                                lateNightStartMinute = current.lateNightStartMinuteOfDay,
                                lateNightEndMinute = current.lateNightEndMinuteOfDay,
                            )
                        )
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    stopScreenSensors()
                    emit(TriggerKind.IDLE)
                }
                Intent.ACTION_SCREEN_ON -> {
                    startScreenSensors()
                    scope.launch {
                        val current = store.settings.first()
                        screenOnTrigger(
                            minuteOfDay = minuteOfDayNow(),
                            lateNightStartMinute = current.lateNightStartMinuteOfDay,
                            lateNightEndMinute = current.lateNightEndMinuteOfDay,
                        )?.let { emit(it) }
                    }
                }
                Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> scheduleAlarms()
            }
        }
    }

    /**
     * Headset plug/unplug, derived from the sticky ACTION_HEADSET_PLUG broadcast: the
     * first value read at registration is the baseline and never fires, then only edges
     * count ([headsetTrigger]).
     */
    private val headsetReceiver = object : BroadcastReceiver() {
        @Suppress("DEPRECATION")
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != AudioManager.ACTION_HEADSET_PLUG) return
            val state = intent.getIntExtra(EXTRA_HEADPHONE_STATE, -1)
            val plugged = when (state) {
                HEADPHONE_PLUGGED -> true
                HEADPHONE_UNPLUGGED -> false
                else -> return
            }
            headsetTrigger(headsetPlugged, plugged)?.let { emit(it) }
            headsetPlugged = plugged
        }
    }

    /**
     * Battery events are derived from the sticky BATTERY_CHANGED broadcast rather than
     * relying on ACTION_BATTERY_LOW: several OEM builds (including this phone's) do not
     * send the low broadcast reliably. The edge logic lives in the domain
     * ([batteryTrigger]); the first delivery is the baseline and never speaks. The
     * thresholds come from Settings.
     */
    private fun onBatteryChanged(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val reading = BatteryReading(
            percent = level * 100 / scale,
            plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0,
            full = status == BatteryManager.BATTERY_STATUS_FULL,
            temperatureC = if (rawTemp == Int.MIN_VALUE) null else rawTemp / 10f,
        )
        batteryTrigger(
            lastReading,
            reading,
            lowPercent = settings.lowBatteryPercent,
            hotC = settings.hotBatteryC,
        )?.let { emit(it) }
        lastReading = reading
    }

    override fun onCreate() {
        super.onCreate()
        store = SassStore(this)
        library = when (val loaded = LibraryLoader(assets).load()) {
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
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            // EXPORTED, not NOT_EXPORTED: SystemUI (a separate uid) sends USER_PRESENT, so an
            // unexported filter never sees it. Both actions are protected system broadcasts,
            // so no third-party app can spoof them.
            ContextCompat.RECEIVER_EXPORTED,
        )
        registerHeadsetReceiver()
        ContextCompat.registerReceiver(
            this,
            storageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_DEVICE_STORAGE_LOW)
                addAction(Intent.ACTION_DEVICE_STORAGE_OK)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        powerSaveOn = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        ContextCompat.registerReceiver(
            this,
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        airplaneModeOn = AndroidSettings.Global.getInt(
            contentResolver,
            AndroidSettings.Global.AIRPLANE_MODE_ON,
            0,
        ) != 0
        ContextCompat.registerReceiver(
            this,
            airplaneReceiver,
            IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        registerNetworkCallback()
        registerVpnCallback()
        registerAudioDeviceCallback()
        registerSensors()
        scope.launch {
            store.settings.collect { current ->
                settings = current
                if (inForeground) refreshNotification()
                scheduleAlarms()
                schedulePauseRefresh(current)
                requestTileRefresh()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun registerHeadsetReceiver() {
        val sticky = ContextCompat.registerReceiver(
            this,
            headsetReceiver,
            IntentFilter(AudioManager.ACTION_HEADSET_PLUG),
            // Protected system broadcast; exported so it is delivered regardless of the sender.
            ContextCompat.RECEIVER_EXPORTED,
        )
        headsetPlugged = sticky?.let { intent ->
            when (intent.getIntExtra(EXTRA_HEADPHONE_STATE, -1)) {
                HEADPHONE_PLUGGED -> true
                HEADPHONE_UNPLUGGED -> false
                else -> null
            }
        }
    }

    private fun registerNetworkCallback() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        val active = manager.activeNetwork
        val capabilities = active?.let { runCatching { manager.getNetworkCapabilities(it) }.getOrNull() }
        val activeIsWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (active != null) defaultNetworks[active] = activeIsWifi
        wifiConnected = activeIsWifi
        runCatching { manager.registerDefaultNetworkCallback(networkCallback, Handler(Looper.getMainLooper())) }
    }

    private fun updateWifi(current: Boolean) {
        wifiTrigger(wifiConnected, current)?.let { emit(it) }
        wifiConnected = current
    }

    private fun registerVpnCallback() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        // The default request includes NET_CAPABILITY_NOT_VPN; removing it lets the
        // callback match VPN networks, whose transport is TRANSPORT_VPN.
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        runCatching { manager.registerNetworkCallback(request, vpnCallback, Handler(Looper.getMainLooper())) }
    }

    private fun updateVpn(current: Boolean) {
        vpnTrigger(vpnConnected, current)?.let { emit(it) }
        vpnConnected = current
    }

    private fun registerSensors() {
        val manager = getSystemService(SensorManager::class.java) ?: return
        accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = manager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        lightSensor = manager.getDefaultSensor(Sensor.TYPE_LIGHT)
        stillnessTracker = StillnessTracker(System.currentTimeMillis())
        // The light sensor is on-change and costs nothing to keep registered: it only
        // reports when the reading actually moves.
        lightSensor?.let { manager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_NORMAL) }
        if (getSystemService(PowerManager::class.java)?.isInteractive == true) startScreenSensors()
    }

    /**
     * Registers the accelerometer and proximity listeners for the screen-on session and
     * resets the detectors (and the stillness baseline) so an hour of screen-off time or
     * an old orientation never leaks into the next reading.
     */
    private fun startScreenSensors() {
        if (screenSensorsRegistered) return
        val manager = getSystemService(SensorManager::class.java) ?: return
        faceDownDetector.reset()
        shakeDetector.reset()
        waveDetector.reset()
        stillnessTracker.resetBaseline(System.currentTimeMillis())
        accelerometer?.let { manager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI) }
        proximitySensor?.let { manager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI) }
        screenSensorsRegistered = true
    }

    private fun stopScreenSensors() {
        if (!screenSensorsRegistered) return
        screenSensorsRegistered = false
        val manager = getSystemService(SensorManager::class.java) ?: return
        // Unregister per sensor: the light listener must stay registered.
        accelerometer?.let { manager.unregisterListener(sensorListener, it) }
        proximitySensor?.let { manager.unregisterListener(sensorListener, it) }
    }

    private fun registerAudioDeviceCallback() {
        val manager = audioManager ?: return
        bluetoothConnected = hasBluetoothAudio(manager)
        runCatching { manager.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper())) }
    }

    private fun refreshBluetoothAudio() {
        val manager = audioManager ?: return
        val connected = hasBluetoothAudio(manager)
        bluetoothTrigger(bluetoothConnected, connected)?.let { emit(it) }
        bluetoothConnected = connected
    }

    @Suppress("InlinedApi")
    private fun hasBluetoothAudio(manager: AudioManager): Boolean =
        manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                -> true
                else -> false
            }
        }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        inForeground = true
        enterForeground()
        when (intent?.action) {
            ACTION_SAY -> emit(TriggerKind.MANUAL)
            ACTION_TOGGLE_MUTE -> scope.launch {
                val current = store.settings.first()
                store.saveSettings(current.copy(muted = !current.muted))
            }
            ACTION_SNOOZE -> scope.launch {
                val current = store.settings.first()
                store.saveSettings(
                    current.copy(pausedUntilMillis = System.currentTimeMillis() + SNOOZE_ONE_HOUR_MILLIS)
                )
            }
            ACTION_RESUME -> scope.launch {
                val current = store.settings.first()
                store.saveSettings(current.copy(pausedUntilMillis = 0L))
            }
            ACTION_TEST_VOICE -> scope.launch { previewVoice(useClipWhenOn = true) }
            ACTION_TEST_SYSTEM_VOICE -> scope.launch { previewVoice(useClipWhenOn = false) }
            ACTION_SCHEDULE_TICK -> scope.launch { handleScheduleTick(intent.getStringExtra(EXTRA_SCHEDULE_KIND)) }
            ACTION_PREVIEW_POOL -> scope.launch { previewPool(intent.getStringExtra(EXTRA_POOL_ID)) }
            ACTION_PAUSE_REFRESH -> {
                Log.i(TAG, "pause refresh fired")
                if (inForeground) refreshNotification()
                requestTileRefresh()
            }
        }
        if (intent?.getBooleanExtra(EXTRA_FROM_BOOT, false) == true) emit(TriggerKind.DEVICE_BOOTED)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(deviceReceiver) }
        runCatching { unregisterReceiver(headsetReceiver) }
        runCatching { unregisterReceiver(storageReceiver) }
        runCatching { unregisterReceiver(powerSaveReceiver) }
        runCatching { unregisterReceiver(airplaneReceiver) }
        runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(networkCallback) }
        runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(vpnCallback) }
        runCatching { getSystemService(SensorManager::class.java)?.unregisterListener(sensorListener) }
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { getSystemService(AlarmManager::class.java)?.cancel(pauseRefreshPendingIntent()) }
        scope.cancel()
        voice.shutdown()
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun enterForeground() {
        // On Android 14+ the companion declares itself specialUse: Android 15 forbids
        // BOOT_COMPLETED from starting a mediaPlayback foreground service, and the boot
        // receiver must be able to resume the companion. Short lines still play fine.
        val type = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else -> 0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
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
        // Never talk over a ringing phone or a call, whatever the trigger asked for.
        if (phoneInCall()) {
            Log.i(TAG, "call in progress; skipped ${event.kind.name}")
            return
        }
        val current = store.settings.first()
        // The phone's own silence wins over the companion for automatic triggers: silent or
        // vibrate, or Do Not Disturb, and the companion keeps quiet. Manual and voice tests
        // are explicit user requests and bypass this gate.
        if (!event.kind.bypassesGates && current.obeyRingerMode && phoneIsQuiet()) {
            Log.i(TAG, "phone quiet; skipped ${event.kind.name}")
            return
        }
        val state = store.state.first()
        val pick = engine.next(state, current, event) ?: return
        store.saveState(pick.state)
        val spoke = speakWithFocus { voice.speak(pick.line, current.voice) }
        if (spoke) {
            val display = pick.line.text
            store.setLastLine(display)
            store.addHistory(
                HistoryEntry(
                    atMillis = event.atMillis,
                    kind = event.kind,
                    lineId = pick.line.id,
                    text = display,
                )
            )
        }
    }

    /**
     * "Hear a line" from the app's trigger rows: plays a random line from the pool through
     * the active voice, ignoring gates and cooldowns, without touching engine state or
     * history — an audition, not a trigger.
     */
    private suspend fun previewPool(poolId: String?) {
        if (poolId.isNullOrBlank() || phoneInCall()) return
        val current = store.settings.first()
        val pool = library.pool(poolId) ?: return
        val personaTone = current.voice.persona.tone
        val eligible = if (personaTone == null) pool.lines else pool.lines.filter { it.tone == personaTone }
        val line = eligible.ifEmpty { pool.lines }.randomOrNull() ?: return
        speakWithFocus { voice.speak(line, current.voice) }
    }

    /**
     * "Test voice" plays a bundled clip when clips are on (so it actually tests the path
     * the companion uses) and falls back to the system voice phrase when clips are off.
     * The separate "Test system voice" always exercises system TTS.
     */
    private suspend fun previewVoice(useClipWhenOn: Boolean) {
        if (phoneInCall()) return
        val current = store.settings.first()
        if (useClipWhenOn && current.voice.useClips) {
            val preview = library.pool(MANUAL_POOL)?.lines?.firstOrNull()
            if (preview != null) {
                speakWithFocus { voice.speak(preview, current.voice) }
                return
            }
        }
        speakWithFocus { voice.say(TEST_PHRASE, current.voice) }
    }

    private suspend fun handleScheduleTick(kindName: String?) {
        val kind = TriggerKind.entries.firstOrNull { it.name == kindName } ?: return
        val current = store.settings.first()
        settings = current
        val minute = when (kind) {
            TriggerKind.SCHEDULED_MORNING -> current.scheduledMorningMinuteOfDay
            TriggerKind.SCHEDULED_NIGHT -> current.scheduledNightMinuteOfDay
            else -> return
        }
        val daysMask = when (kind) {
            TriggerKind.SCHEDULED_MORNING -> current.scheduledMorningDays
            TriggerKind.SCHEDULED_NIGHT -> current.scheduledNightDays
            else -> return
        }
        val now = System.currentTimeMillis()
        if (current.companionEnabled && isScheduledDay(now, daysMask) && withinScheduleGrace(now, minute)) {
            emit(kind)
        } else {
            Log.i(TAG, "schedule ${kind.name} skipped: disabled, off-day, or outside its grace window")
        }
        scheduleAlarms()
    }

    private fun phoneInCall(): Boolean {
        val mode = when (audioManager?.mode) {
            AudioManager.MODE_RINGTONE -> AudioMode.RINGING
            AudioManager.MODE_IN_CALL -> AudioMode.IN_CALL
            AudioManager.MODE_IN_COMMUNICATION -> AudioMode.IN_COMMUNICATION
            else -> AudioMode.NORMAL
        }
        return isCallMode(mode)
    }

    private fun phoneIsQuiet(): Boolean {
        val manager = audioManager ?: return false
        val mode = when (manager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> SoundMode.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> SoundMode.VIBRATE
            else -> SoundMode.NORMAL
        }
        val notifications = getSystemService(NotificationManager::class.java)
        val filter = runCatching { notifications?.currentInterruptionFilter }.getOrNull()
        val dnd = filter != null &&
            filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        return isPhoneQuiet(mode, dnd)
    }

    /** Requests transient audio focus so music ducks for the line, and abandons it after. */
    private suspend fun speakWithFocus(block: suspend () -> Boolean): Boolean {
        val manager = audioManager ?: return block()
        val granted = manager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!granted) {
            Log.i(TAG, "audio focus not granted; skipped")
            return false
        }
        return try {
            block()
        } finally {
            manager.abandonAudioFocusRequest(focusRequest)
        }
    }

    private fun scheduleAlarms() {
        val manager = getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        for (slot in scheduleSlots(settings)) {
            val pending = schedulePendingIntent(slot.kind)
            val noDays = slot.daysMask and ALL_DAYS_MASK == 0
            if (!settings.companionEnabled || !settings.isPoolEnabled(slot.kind.poolId) || noDays) {
                manager.cancel(pending)
                continue
            }
            val next = nextScheduleOccurrence(now, slot.minuteOfDay, daysMask = slot.daysMask)
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            Log.i(TAG, "scheduled ${slot.kind.name} at $next (days=${slot.daysMask})")
        }
    }

    private fun schedulePendingIntent(kind: TriggerKind): PendingIntent = PendingIntent.getBroadcast(
        this,
        SCHEDULE_REQUEST_BASE + kind.ordinal,
        Intent(this, ScheduleReceiver::class.java)
            .setAction(ScheduleReceiver.ACTION_SCHEDULE_DUE)
            .putExtra(ScheduleReceiver.EXTRA_KIND, kind.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun schedulePauseRefresh(current: Settings) {
        val manager = getSystemService(AlarmManager::class.java) ?: return
        val pending = pauseRefreshPendingIntent()
        val until = current.pausedUntilMillis
        if (until <= System.currentTimeMillis()) {
            manager.cancel(pending)
            return
        }
        // An alarm rather than a coroutine delay: a Handler delay only counts awake time, so
        // a one-hour snooze would flip the notification long after it expired if the phone slept.
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until + 250L, pending)
        Log.i(TAG, "pause refresh at $until")
    }

    /**
     * If a pause or snooze ran out while the phone slept, the expiry alarm may still be
     * waiting out its Doze window; refresh as soon as the user unlocks so the notification
     * and tile never show a stale "Resume".
     */
    private fun refreshExpiredPause() {
        val until = settings.pausedUntilMillis
        if (until == 0L || until > System.currentTimeMillis()) return
        if (inForeground) refreshNotification()
        schedulePauseRefresh(settings)
        requestTileRefresh()
    }

    private fun pauseRefreshPendingIntent(): PendingIntent = PendingIntent.getService(
        this,
        PAUSE_REFRESH_REQUEST_CODE,
        intent(this, ACTION_PAUSE_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(this, ComponentName(this, SassTileService::class.java))
        }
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
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            flags,
        )
        val muteIntent = PendingIntent.getService(this, 1, intent(this, ACTION_TOGGLE_MUTE), flags)
        val snoozeIntent = PendingIntent.getService(this, 2, intent(this, ACTION_SNOOZE), flags)
        val resumeIntent = PendingIntent.getService(this, 3, intent(this, ACTION_RESUME), flags)
        val sayIntent = PendingIntent.getService(this, 4, intent(this, ACTION_SAY), flags)
        val paused = settings.isPausedAt(System.currentTimeMillis())
        val muteLabel = getString(if (settings.muted) R.string.unmute else R.string.mute)
        val text = when {
            paused -> getString(R.string.notification_paused, formatClock(settings.pausedUntilMillis))
            settings.muted -> getString(R.string.notification_muted)
            else -> getString(R.string.notification_listening)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
        builder.addAction(0, muteLabel, muteIntent)
        if (paused) {
            builder.addAction(0, getString(R.string.resume), resumeIntent)
        } else {
            builder.addAction(0, getString(R.string.snooze_one_hour), snoozeIntent)
        }
        builder.addAction(0, getString(R.string.say_something), sayIntent)
        return builder.build()
    }

    private fun formatClock(millis: Long): String =
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

    private fun refreshNotification() {
        getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification())
    }
}
