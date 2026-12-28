# SassKraft

A pocket companion that talks back. It speaks from bundled offline clips (or the device's own text-to-speech as fallback) when the battery gets critical, low, full, hot, cooled, or recovered, when the battery saver, airplane mode, or a VPN is switched, when the charger, headset, or Bluetooth audio device goes in or out, when Wi-Fi comes or goes, when storage runs low or is cleared, when the phone boots, when you put it face down, shake it, wave at it, move it after sitting still, leave it still too long, or turn the lights on or off, when you unlock at morning or at midnight, when the screen wakes late at night or goes dark, on a daily schedule you set — or when you tap the button. Pre-rendered clips ship in the APK in one female English voice, rendered with the line's tone (deadpan, cheeky, warm or blunt) baked in, so most lines play without touching the system voice at all.

**No network permission.** Seven permissions, all explained in the manifest: notifications (the foreground notification), foreground service + media playback + special use (keeps the companion alive and lets boot resume it), battery-optimization exemption (the in-app "Allow background running" button), boot completed (resume the companion after a reboot only if you left it on), and network state (`ACCESS_NETWORK_STATE`, only so the Wi-Fi and VPN triggers can see network switches — it grants no ability to open a connection). No INTERNET permission, no accounts, no telemetry.

<p align="center">
  <a href="https://github.com/kedharsairam/sasskraft-android/releases/latest"><img src="https://img.shields.io/github/v/release/kedharsairam/sasskraft-android?style=for-the-badge&label=Download" alt="Download APK"></a>
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License">
  <img src="https://img.shields.io/badge/Permissions-7%2C%20no%20INTERNET-blue?style=for-the-badge" alt="No INTERNET">
</p>

<p align="center">
  <img src="docs/companion-on.png" alt="SassKraft running on Android" width="280">
</p>

<p align="center">
  <img src="docs/triggers.png" alt="Trigger categories" width="210">
  <img src="docs/schedule.png" alt="Daily schedule" width="210">
  <img src="docs/voice.png" alt="Voice settings and persona" width="210">
</p>

---

## What it does

Every pool carries 24 lines (6 per tone). Cooldowns below are the library defaults; each trigger's cooldown can be overridden in the app.

| Trigger | Pool | Lines | Pool cooldown | Notes |
|---|---|---:|---|---|
| Battery critical (level ≤ 5%, unplugged) | `battery_critical` | 24 | 5 min | Outranks battery low when both thresholds cross at once |
| Battery low (level ≤ threshold, unplugged) | `battery_low` | 24 | 30 min | Threshold pickable in Settings (default 15%) |
| Battery full (status FULL edge) | `battery_full` | 24 | 30 min | Edge-detected |
| Battery hot (≥ threshold edge) | `battery_hot` | 24 | 30 min | Threshold pickable (default 40 °C); re-arms after cooling below |
| Battery cooled (hysteresis edge) | `battery_cooled` | 24 | 30 min | Fires after a hot reading once the temperature falls 3 °C below the hot threshold |
| Battery recovered (crossed above low) | `battery_recovered` | 24 | 15 min | Fires when the level climbs back above the low threshold |
| Battery saver on | `battery_saver_on` | 24 | 15 min | `ACTION_POWER_SAVE_MODE_CHANGED`; state read from `PowerManager` |
| Battery saver off | `battery_saver_off` | 24 | 15 min | Edge-detected; the first state at registration is the baseline |
| Charger plugged in | `charging_started` | 24 | 15 min | Edge-detected |
| Charging stopped (unplugged, not full) | `charging_stopped` | 24 | 15 min | Silent when unplugging at 100% |
| Headset plugged in | `headset_plugged` | 24 | 5 min | Edge from the sticky `ACTION_HEADSET_PLUG` broadcast |
| Headset unplugged | `headset_unplugged` | 24 | 5 min | Edge-detected; first reading is the baseline |
| Bluetooth audio connected | `bluetooth_connected` | 24 | 5 min | `AudioDeviceCallback`: any Bluetooth audio output appears (A2DP, SCO, BLE headset/speaker) |
| Bluetooth audio disconnected | `bluetooth_disconnected` | 24 | 5 min | Last Bluetooth audio output disappears; first reading is the baseline |
| Wi-Fi connected | `wifi_connected` | 24 | 15 min | Default-network callback: default network becomes Wi-Fi |
| Wi-Fi disconnected | `wifi_disconnected` | 24 | 15 min | Default network stops being Wi-Fi; needs `ACCESS_NETWORK_STATE` |
| VPN connected | `vpn_connected` | 24 | 15 min | `TRANSPORT_VPN` network appears via `registerNetworkCallback` |
| VPN disconnected | `vpn_disconnected` | 24 | 15 min | Last VPN transport disappears; first reading is the baseline |
| Airplane mode on | `airplane_mode_on` | 24 | 15 min | `ACTION_AIRPLANE_MODE_CHANGED`; baseline from `Settings.Global.AIRPLANE_MODE_ON` |
| Airplane mode off | `airplane_mode_off` | 24 | 15 min | Edge-detected |
| Storage low | `storage_low` | 24 | 1 h | `ACTION_DEVICE_STORAGE_LOW`; the sticky value at registration is the baseline |
| Storage cleared | `storage_cleared` | 24 | 1 h | `ACTION_DEVICE_STORAGE_OK` only after this service saw the low broadcast |
| Morning unlock (05:00–10:59 by default) | `morning` | 24 | 10 h | Window editable; quiet hours still apply |
| Late-night unlock (23:00–04:59 by default) | `late_night` | 24 | 4 h | Window editable; overrides quiet hours, mute still silences it |
| Screen on, late night (23:00–04:59 by default) | `screen_on_late` | 24 | 4 h | `ACTION_SCREEN_ON` inside the late-night window; overrides quiet hours |
| Unlock (any other time) | `unlock` | 24 | 4 h | From `ACTION_USER_PRESENT` |
| Screen off | `idle` | 24 | 4 h | The "put it down" nudge |
| Daily schedule — morning (default 08:00) | `scheduled_morning` | 24 | 10 h | AlarmManager allow-while-idle; quiet hours apply; per-weekday day mask |
| Daily schedule — night (default 23:30) | `scheduled_night` | 24 | 10 h | Overrides quiet hours, mute still silences it; per-weekday day mask |
| Phone booted | `device_booted` | 24 | 1 h | `BootReceiver` hands the service a boot extra so it speaks after starting up |
| Phone face down | `face_down` | 24 | 30 min | Accelerometer (screen on only); low-pass gravity points into the screen ~300 ms |
| Shaken | `shaken` | 24 | 5 min | Accelerometer (screen on only); two > 2 g spikes within 0.7 s |
| Moved after sitting still | `moved_after_still` | 24 | 1 h | Accelerometer (screen on only); motion after ≥ 1 h of stillness |
| Still too long | `still_too_long` | 24 | 1 h | Accelerometer (screen on only); stillness ≥ 2 h, once per still period |
| Wave over sensor | `wave` | 24 | 5 min | Proximity sensor (screen on only); far → near → far within 1.5 s |
| Lights off | `lights_off` | 24 | 5 min | Ambient light on-change sensor; drops below 3 lx from a bright state |
| Lights on | `lights_on` | 24 | 5 min | Ambient light on-change sensor; rises above 50 lx from a dark state |
| "Say something" button | `manual` | 24 | — | Bypasses mute, pause, quiet hours and cooldowns |

Battery triggers are edge-detected from the sticky `ACTION_BATTERY_CHANGED` broadcast by the pure `batteryTrigger()` in `domain/BatterySignal.kt` — several OEM builds (including the ColorOS test device) never send `ACTION_BATTERY_LOW`. `ACTION_BATTERY_LOW` and `ACTION_POWER_CONNECTED` are still listened to as backups; cooldowns dedupe them. Battery cooled needs a previous hot reading and 3 °C of hysteresis; battery recovered is the edge from at or below the low threshold to above it.

Unlock events are classified by the clock in the pure `unlockTrigger()` (`domain/UnlockSignal.kt`): morning, late night, or a plain unlock, using the windows set in Settings. The screen/unlock receiver is registered **exported** on purpose — `ACTION_USER_PRESENT` is sent by SystemUI (a separate uid), so an unexported filter silently never sees it.

Headset edges use the sticky `ACTION_HEADSET_PLUG` broadcast: the first value read at registration is the baseline and never fires; the pure `headsetTrigger()` in `domain/HeadsetSignal.kt` turns later state changes into plug/unplug triggers.

Wi-Fi and Bluetooth edges work the same way: `wifiTrigger()` (`domain/WifiSignal.kt`) reads the default network's Wi-Fi transport from `ConnectivityManager.registerDefaultNetworkCallback`, and `bluetoothTrigger()` (`domain/BluetoothSignal.kt`) asks `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` via `AudioDeviceCallback` whether any Bluetooth audio output is present. The reading at registration is the baseline. Storage-low listens for `ACTION_DEVICE_STORAGE_LOW`; the sticky value returned at registration is the baseline, so only an actual crossing fires. Storage-cleared (`ACTION_DEVICE_STORAGE_OK`) only speaks if this service saw the low broadcast first, so a device that was never low never announces it. Battery-saver and airplane-mode edges come from their sticky system broadcasts with the state read at registration as the baseline (`powerSaveTrigger()`/`airplaneTrigger()` in `domain/ToggleSignal.kt`), and VPN edges track `TRANSPORT_VPN` networks through a separate network callback (`vpnTrigger()` in `domain/VpnSignal.kt`). `device_booted` rides an extra on the service intent that `BootReceiver` sends when the companion resumes after a reboot.

Sensor triggers use only the three sensors every Android phone has — accelerometer, proximity and ambient light — and need no permission. Their pure detectors live in `domain/SensorSignals.kt` (`FaceDownDetector`, `ShakeDetector`, `WaveDetector`, `LightDetector`, `StillnessTracker`). The accelerometer and proximity listeners are registered only while the screen is on (started on `ACTION_SCREEN_ON`, removed on `ACTION_SCREEN_OFF`), so screen-off time never counts as stillness and nothing is sampled in the background; the light sensor is a low-power on-change sensor registered for the service's lifetime. Time spent with the screen off does not count toward the stillness triggers, and the stillness baseline resets when the screen comes back on. Rows for a sensor this phone lacks are shown as unavailable instead of a switch.

A screen-on only counts when it happens inside the late-night window (`screenOnTrigger()` in `domain/UnlockSignal.kt`); a daytime screen-on is silent. Speech is skipped entirely while the phone is ringing or in a call (`isCallMode()` in `domain/Environment.kt`, from `AudioManager.mode`) — for automatic triggers, the manual button, pool previews and voice tests alike.

### Controls in the app

Four tabs — **Now** (status, Say something, Companion, Mute, snooze, last said, History), **Triggers** (global cooldown and seven categories), **Voice** and **Settings** — with detail pages pushed inside each tab (History, Battery & charging, Connections, Screen & unlock, Daily schedule, Storage, Motion & sensors, Device, Persona, System voice, About). Grouped inset cards on the system grouped background with a large title that collapses to an inline bar on scroll; the coral accent is `#FF6B4A` on the dark scheme and `#C2411F` on light (5.2:1 on white); grouped switches, sliders, day chips and action sheets are drawn in-house in the Apple HIG proportions (`SassSwitch`, `SassSlider`, `DayToggles`, `SassSheet`), navigation and tab glyphs are the app's own (`SassIcons`), and content is capped at 600dp and centred on wide windows. Reduce Motion collapses transitions to a fade.

- **Snooze / pause** — Snooze 15 min, 1 h or 4 h from the app, "Pause until HH:mm" (the quiet-hours end), Resume; the notification action is Snooze 1h. While paused, automatic triggers stay quiet; the "Say something" button still speaks. The notification shows "Paused until HH:mm", and its second action becomes **Resume** while paused (it is Snooze otherwise).
- **Notification actions** — Mute/Unmute, Snooze 1h/Resume, and Say something.
- **Per-trigger controls** — every trigger row has a switch (a disabled pool is skipped before any cooldown is touched), a cooldown button showing the effective cooldown (tap to override: Off, 1m, 5m, 15m, 30m, 1h, 4h, 10h, 1d — Off means no per-pool cooldown), and a play button that speaks a random line from that pool through the active voice without touching engine state or history.
- **Thresholds** — battery low (5 / 10 / 15 / 20 / 25%) and battery hot (35 / 38 / 40 / 45 °C).
- **Daily schedule** — morning and night nudge times, each with a Mon–Sun day-chip row. The running companion sets two allow-while-idle alarms and only speaks if the alarm lands within 30 minutes of its time (Doze can delay it), on a day switched on in the mask; an empty mask cancels that alarm. The night nudge is exempt from quiet hours; mute still silences it.
- **Quiet when phone is silent** — automatic triggers stay silent while the phone is in silent or vibrate mode or under Do Not Disturb (the phone's own silence wins), and nothing speaks while the phone is ringing or in a call. Manual, pool previews and voice tests are explicit requests and bypass the silent-phone gate.
- **Windows and cooldown** — morning and late-night unlock windows are time pickers; global cooldown is 30 s / 1 min / 2 min / 5 min. Quiet hours remain editable (default 22:00–07:00).
- **Voice** — one bundled female voice (Kokoro `af_heart`) whose every clip is rendered with the line's tone; a persona (Balanced, Deadpan, Cheeky, Warm, Blunt — a tone filter over the existing library), a speech volume (20–100%, scales the line so it arrives quieter than what is playing without touching media volume), an installed offline English system voice, base pitch (0.7–1.3) and base rate (0.6–1.4), toggle pre-rendered clips, and press **Test voice** (exercises the clip path when clips are on) or **Test system voice** (always system TTS). When clips are on, the System voice page notes that it is only used as a fallback.
- **History** — the last 50 spoken lines with their time, trigger and text; clear it with one button.
- **Quick Settings tile** — tap the SassKraft tile to start the companion when it is off, or to toggle mute while it is on. Subtitle shows Off / Listening / Muted / Paused.
- **Background** — on aggressive battery managers the Background card asks once to exempt the app from battery optimization, so the watcher survives the night.

Audio playback requests transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`), so music ducks for the line and resumes afterwards; the line is skipped if focus is refused.

The engine never repeats a line until the pool cycles. Each line carries a `Tone` (deadpan, cheeky, warm, blunt); the system voice bends pitch and rate per tone, and each clip was rendered with the tone directed in (pitch, rate and a clause gap). The persona is a filter on tone, not a separate library — every pool carries all four tones.

### Pre-rendered clips

Every one of the 912 lines has a clip in the bundled female voice pack:

| Voice | Model | Voice id | Asset dir |
|---|---|---|---|
| Female (English US) | `kokoro-v1.0.fp16.onnx` | `af_heart` | `female` |

Clips live at `app/src/main/assets/clips/female/<line id>.ogg` (Ogg Opus, 24 kHz mono, `compression_level=0.95`, about 7 KiB / 21 kbps each). They are rendered offline from the library JSON by `tools/render_clips.py` using [Kokoro-82M](https://github.com/thewh1teagle/kokoro-onnx) (`kokoro-onnx`), one voice for every line so the timbre stays consistent. Each line's tone is directed at render time: DEADPAN 1.00× pitch / 1.00× rate / 0.30 s clause gap, CHEEKY 1.12 / 1.06 / 0.18 s, WARM 0.94 / 0.92 / 0.26 s, BLUNT 0.88 / 1.08 / 0.20 s (the pitch and rate multipliers match `domain/Tone.kt`). Sentences are synthesized separately with Kokoro speed `rate / pitch`, pitch-shifted by resampling, trimmed, faded 4 ms and peak-normalised to 0.95. `ClipVoiceEngine` plays `assets/clips/female/<line>.ogg` with `MediaPlayer`; the `.ogg` assets are stored uncompressed (`androidResources { noCompress += "ogg" }`) so `AssetFileDescriptor` playback works. If a clip is missing, clips are switched off, or playback fails, `AndroidTtsEngine` speaks the line instead.

Each clip also ships a 48-step RMS loudness envelope in `app/src/main/assets/envelopes/female.txt` (`lineId,base64(48 bytes)`, computed from the clip audio by `tools/make_envelopes.py` with `soundfile`: 48 equal segments, each segment's RMS relative to the clip's loudest segment, square-rooted and scaled to 0..255). `ClipEnvelopes` samples the envelope at the player's position so the voice bars on the Now tab follow the loudness of the line actually being spoken; `AndroidTtsEngine` uses the TTS `onRangeStart` word-boundary callback as its fallback. `SpeechActivity` carries the speaking flag and amplitude to the UI, which adds the **Speaking** state alongside Listening, Paused and Muted.

Re-rendering clips (needs network once to fetch the Kokoro model files from the `thewh1teagle/kokoro-onnx` GitHub releases):

```bash
pip install --target /tmp/opencode/kokoro-py kokoro-onnx
pip install --target /tmp/opencode/clip-py soundfile scipy numpy
curl -L -o /tmp/opencode/kokoro/kokoro-v1.0.fp16.onnx \
    https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/kokoro-v1.0.fp16.onnx
curl -L -o /tmp/opencode/kokoro/voices-v1.0.bin \
    https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/voices-v1.0.bin
PYTHONPATH=/tmp/opencode/kokoro-py:/tmp/opencode/clip-py python3 tools/render_clips.py \
    --model /tmp/opencode/kokoro/kokoro-v1.0.fp16.onnx \
    --voices /tmp/opencode/kokoro/voices-v1.0.bin --force --jobs 6
PYTHONPATH=/tmp/opencode/clip-py python3 tools/make_envelopes.py
```

`--jobs N` runs N worker processes (each loads the model once, ~300 MB; 6 is comfortable on a 12-core machine). `tools/make_envelopes.py` rewrites the `assets/envelopes/female.txt` file from the rendered clips.

The companion runs as a foreground service — `mediaPlayback` below Android 14, `specialUse` from API 34 (Android 15 forbids `BOOT_COMPLETED` receivers from starting a `mediaPlayback` foreground service, and the boot receiver must be able to resume the companion). The boot receiver resumes it only if the user had it switched on (`companionEnabled`), and the scheduled alarms similarly check that flag.

## Architecture (one direction: presentation → domain → data)

```
app/src/main/java/com/kraft/sasskraft/
├── domain/        pure Kotlin, no Android imports
│   ├── CompanionEngine.kt   next(state, settings, event) -> Pick? (incl. persona tone filter)
│   ├── EngineState.kt       recent ids per pool, last-spoken times
│   ├── Settings.kt          mute, quiet hours, cooldown, pause, pool switches, windows,
│   │                        thresholds, schedules, ringer gate, companion flag
│   ├── Trigger.kt           TriggerKind (pool id) + TriggerEvent
│   ├── BatterySignal.kt     batteryTrigger(): reading edge -> TriggerKind? (low/hot/critical,
│   │                        cooled/recovered)
│   ├── UnlockSignal.kt      unlockTrigger(), screenOnTrigger(): minute of day -> trigger
│   ├── HeadsetSignal.kt     headsetTrigger(): plug edge -> TriggerKind?
│   ├── WifiSignal.kt        wifiTrigger(): default-network edge -> TriggerKind?
│   ├── BluetoothSignal.kt   bluetoothTrigger(): Bluetooth audio edge -> TriggerKind?
│   ├── ToggleSignal.kt      powerSaveTrigger(), airplaneTrigger(): toggle edges -> TriggerKind?
│   ├── VpnSignal.kt         vpnTrigger(): VPN transport edge -> TriggerKind?
│   ├── SensorSignals.kt     FaceDownDetector, ShakeDetector, WaveDetector, LightDetector,
│   │                        StillnessTracker + isMotionSample()
│   ├── Schedule.kt          nextScheduleOccurrence() with day masks, withinScheduleGrace(),
│   │                        scheduleSlots(), dayBit/maskHasDay
│   ├── Environment.kt       SoundMode + isPhoneQuiet(), AudioMode + isCallMode()
│   ├── History.kt           HistoryEntry + withHistoryEntry() (capped at 50)
│   ├── TimeWindow.kt        inMinuteWindow(): midnight-wrapping window check
│   ├── Snooze.kt            pauseUntilNextMinute(), SNOOZE_DURATIONS
│   ├── Tone.kt              pitch + rate multipliers per tone
│   ├── VoiceProfile.kt      base pitch/rate, voice, clip toggle, speech volume,
│   │                        VoicePack + Persona
│   ├── SassLibrary.kt / Pool.kt / SassLine.kt
├── data/          Android only
│   ├── LibraryLoader.kt     assets/sass_library.json -> SassLibrary
│   ├── SassStore.kt         DataStore: settings, engine state, last line, history
│   └── voice/               VoiceEngine + AndroidTtsEngine + ClipVoiceEngine
│                            + TtsVoiceCatalog + VoiceEngines + ClipEnvelopes
│                            (48-step RMS envelopes from assets/envelopes/) + SpeechActivity
├── service/
│   ├── CompanionService.kt  foreground service, receivers, notification, alarms, audio focus
│   ├── BootReceiver.kt      resumes the companion after boot when the user left it on
│   ├── ScheduleReceiver.kt  receives daily schedule alarms and hands them to the service
│   └── SassTileService.kt   Quick Settings tile (start / mute)
├── presentation/  Compose UI: MainScreen (four tabs + Page stack), NowScreen,
│                  TriggersScreens, VoiceScreens, SettingsScreens, HistoryScreen,
│                  Components (RootScreen/DetailScreen scaffolds, grouped rows, SassSwitch,
│                  SassSlider, DayToggles, VoiceBars, SassSheet, SassTabBar), TriggerRows,
│                  Formats, MainActions, MainViewModel
└── ui/            theme/ SassKraftColors (coral accent) + SassKraftTheme on the Kraft type
                   scale + SassMetrics; icons/ SassIcons (in-house tab and nav glyphs)
tools/render_clips.py        offline clip renderer (Kokoro-82M / kokoro-onnx + soundfile + scipy)
tools/make_envelopes.py      rebuilds the 48-step loudness envelopes from rendered clips
app/src/main/assets/envelopes/   48-step RMS loudness envelopes, one file per voice pack
```

Built on the shared [kraft-foundation](https://github.com/kedharsairam/kraft-foundation) (kraft-ui + kraft-core) at Kraft Standard **1.0.0**.

### Why it is built this way

- **Adding a trigger** = one `TriggerKind` value + one pool in `assets/sass_library.json`. Battery, screen, unlock, headset, Wi-Fi, Bluetooth, VPN, airplane mode, battery saver, storage, schedule, boot and the accelerometer/proximity/light sensor triggers are wired in the service; a new broadcast or callback is one case calling the same `emit(kind)`.
- **Voice is one seam** — `VoiceEngine` (`speak(line, profile)`, `say(text, profile)`). `ClipVoiceEngine` wraps `AndroidTtsEngine` and falls back to it whenever a clip is unavailable.
- **Content changes without code** — lines, tones, cooldowns and pool ids live in the JSON asset (currently 912 lines across 38 pools; every pool has 24 lines, 6 per tone). Re-run `tools/render_clips.py` and then `tools/make_envelopes.py` after editing it; `LibraryAssetTest` fails if any line lacks a clip, any clip is orphaned, or any pool is not 24 lines with 6 per tone.
- **Line ids are stable** — they key the no-repeat history and name the clip files, so they never change once shipped.

## Build & install

Requires JDK 21 + Android SDK (compileSdk 37.1, minSdk 26). `local.properties` must point at the SDK.

```bash
./gradlew testDebugUnitTest      # domain unit tests + Robolectric service/receiver tests
./gradlew assembleDebug          # debug APK
./gradlew assembleRelease        # R8-minified, signed APK (needs keystore.properties)
./gradlew installDebug           # device install via adb
node ../kraft-foundation/tools/kraft-lint/kraft-lint.js .   # quality gate
```

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) from the repo root — never committed, gitignored; release builds fail without it. On Linux, on-device `adb` needs the device in the `plugdev` group (or a udev rule).

Pushing a `vX.Y.Z` tag runs `.github/workflows/release.yml`: checks the tag matches `versionName`, runs the quality gate and unit tests, signs the release APK from repository secrets, verifies the signature with `apksigner`, and publishes `SassKraft-<version>.apk`, `SHA256SUMS.txt` and `RELEASE-VERIFY.txt` (APK SHA-256 + signer certificate SHA-256 + verify commands).

## Verified on device

Realme RMX3998 / Android 16 (API 36):

- 0.8.0 (2026-12-28): installed in place over 0.7.0 (versionCode 10, data preserved; APK 35.1 → 7.9 MB, 912 clips in one female voice). The Voice tab shows the single voice with the pack picker gone (Voice clips, Persona, Speech volume, Test voice, System voice); `docs/voice.png` refreshed. Test voice and a Motion & sensors pool preview logged `clip pack=female line=manual_01` and `clip pack=female line=face_down_13`; the pack value saved by 0.7.0 fell back to the bundled female voice without a reset. A uiautomator sweep of the Voice tab found every target at least 48dp and the slider labelled. `testDebugUnitTest` 179/179, `lintDebug` two accepted warnings (BatteryLife, ObsoleteSdkInt), kraft-lint 0 errors.

- 0.7.0 (2026-12-28): installed in place over 0.6.0 (versionCode 9, data preserved; APK 62.8 → 35.1 MB after the Telugu clips were removed). Triggers tab shows the two new category cards (Motion & sensors with all seven sensor rows and their cooldown/preview controls, Device with Phone booted); `docs/triggers.png` and `docs/voice.png` refreshed, and the Voice tab lists only Amy, Ryan, Alan and Cori. `dumpsys sensorservice` showed the service's sensor connection holding accelerometer, proximity and light while the screen was on, and only the light sensor once the screen went off (accelerometer and proximity unregistered). Toggling airplane mode off and on through `cmd connectivity` logged and played the new clips (`airplane_mode_off_01`, `airplane_mode_on_17`). On-device checks with `settings put global low_power` and `dumpsys battery set` / `unplug`: battery saver on/off (`battery_saver_on_04`, `battery_saver_off_04`), hot then cooled (`battery_hot_15`, `battery_cooled_06`), unplug then low then recovered (`charging_stopped_13`, `battery_low_08`, `battery_recovered_03`), with the battery reset afterwards and the global cooldown put back to 2m. Light-theme walk of Motion & sensors and Device; uiautomator audit of the sensor screen showed every clickable/checkable target at least 48dp (44dp minimum) and every preview/switch carrying a content label. Physical shake/face-down/wave/light events cannot be injected from adb on this phone; those detectors and the service wiring are covered by `SensorSignalsTest` (pure logic) and `CompanionServiceTest` (Robolectric `ShadowSensorManager`: accelerometer/proximity/light events reach their triggers, screen-off unregisters the motion sensors while light keeps running, and starting with no sensors works). `testDebugUnitTest` 179/179, `lintDebug` two accepted warnings (BatteryLife, ObsoleteSdkInt), kraft-lint 0 errors.

- 0.6.0 (2026-12-28): installed in place over 0.5.0 (versionCode 8, data preserved). The four-tab redesign was checked screen by screen in dark and light themes (Now, Triggers and every category, History, Voice, Persona, System voice, Settings, About, the snooze and picker sheets): the status hero switches between Listening, Paused, Muted, Stopped and Speaking, and its voice bars follow the precomputed clip envelope (frame-by-frame bar heights tracked a 3 s clip). A uiautomator audit of labels and 44dp targets reported 0 findings; TalkBack traversal with focus highlight and `SpeechControllerImpl` speech events verified on Now, Voice and the Snooze sheet. Landscape (2400×1080) and an 800×1280dp tablet window both keep content and tab bar capped at 600dp and centred. `testDebugUnitTest` 136/136, `lintDebug` two accepted warnings (BatteryLife, ObsoleteSdkInt), kraft-lint 0 errors.

- 0.4.2 (2026-12-27): installed in place over 0.4.1 (versionCode 6, data preserved). Companion running as a `specialUse` foreground service with the 23:30 / 08:00 alarms armed and the notification actions intact. A simulated battery-low (`adb shell dumpsys battery set level 5`) fired a line; `dumpsys audio` logged `requestAudioFocus ... req=3` (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) followed by `abandonAudioFocus()` about 4 seconds later. Ducking against actually playing music and physical headset plug/unplug still need a hardware pass — the phone was on the lock screen and shell cannot send the protected `HEADSET_PLUG` broadcast.

- 0.4.1 (2026-12-27): installed in place over 0.4.0. Pause/snooze armed the `ACTION_PAUSE_REFRESH` alarm (visible in `dumpsys alarm`) at the pause end; with the screen off the alarm fired while the device was sleeping and the notification flipped from **Resume** back to **Snooze 1h**; the alarm can arrive up to ~2 minutes after its target (inexact `setAndAllowWhileIdle` window), so an unlock also clears an expired pause immediately (`ACTION_USER_PRESENT` → `refreshExpiredPause`). With the device awake, the alarm fired 2 minutes later on its window edge, logged `pause refresh fired`, and the notification flipped to Snooze 1h. The adaptive icon in the APK carries the `<monochrome>` layer. Quiet-hours end restored to 07:00 and the other defaults re-checked after the test.

- 0.2.0 (2026-12-26): battery low, battery full and charging started fired and spoke via `adb shell cmd battery` simulation; quiet hours blocked battery low and charging inside 22:00–07:00 and let battery low through at noon; notification Mute action toggled mute; background exemption granted; screen off fired `idle`; unlock fired `unlock` after `wm dismiss-keyguard`; late-night unlock at 23:53 fired `late_night`; morning unlock at 07:15 fired `morning`; signed 0.2.0 release APK installed and speaking.
- 0.3.0 (2026-12-26): shipped with clips, pause/snooze, windows.
- 0.4.0 (2026-12-27): installed in place over 0.3.0 (data preserved). Service starts as `specialUse` (`types=0x40000000`) and arms the 08:00 / 23:30 alarms; Opus clips played from both packs (`clip pack=amy line=manual_03`, `clip pack=ryan line=manual_01`); switching to Ryan + Deadpan filtered the manual pool to its DEADPAN lines; history persisted across a force-stop; Do Not Disturb and silent ringer mode made automatic triggers log `phone quiet; skipped BATTERY_LOW` while manual speech still worked; a simulated unplug and battery-low edge fired after the cooldown; setting the hot threshold to 45 °C stayed silent at 43 °C and fired `battery_hot_02` at 46 °C; a night nudge rescheduled to 03:17 fired inside quiet hours (`scheduled_night_02`); notification actions Mute↔Unmute, Snooze 1h (text "Paused until 04:22.", second action becomes Resume), Resume, and Say something (spoke while paused); the Quick Settings tile was added, toggled mute, and started the companion from stopped; after `am force-stop` a relaunch restarted the service; a real reboot had `BootReceiver` resume the companion as a `specialUse` foreground service after unlock and re-arm the alarms. Headset plug/unplug was not exercised on hardware (the sticky-broadcast edge logic is unit-tested in `HeadsetSignalTest`).
