# SassKraft

A pocket companion that talks back. It speaks from bundled offline clips (or the device's own text-to-speech as fallback) when the battery gets critical, low, full, or hot, when the charger goes in or comes out, when a headset or Bluetooth audio device is plugged or unplugged, when Wi-Fi comes or goes, when storage runs low, when you unlock at morning or at midnight, when the screen wakes late at night or goes dark, on a daily schedule you set — or when you tap the button. Pre-rendered clips ship in the APK in four English and three Telugu voices, so most lines play without touching the system voice at all.

**No network permission.** Seven permissions, all explained in the manifest: notifications (the foreground notification), foreground service + media playback + special use (keeps the companion alive and lets boot resume it), battery-optimization exemption (the in-app "Allow background running" button), boot completed (resume the companion after a reboot only if you left it on), and network state (`ACCESS_NETWORK_STATE`, only so the Wi-Fi triggers can see the default network switch — it grants no ability to open a connection). No INTERNET permission, no accounts, no telemetry.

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
  <img src="docs/voice.png" alt="Voice packs and persona" width="210">
</p>

---

## What it does

Every pool carries 24 lines (6 per tone) and every line has a Telugu rendering (`text_te`). Cooldowns below are the library defaults; each trigger's cooldown can be overridden in the app.

| Trigger | Pool | Lines | Pool cooldown | Notes |
|---|---|---:|---|---|
| Battery critical (level ≤ 5%, unplugged) | `battery_critical` | 24 | 5 min | Outranks battery low when both thresholds cross at once |
| Battery low (level ≤ threshold, unplugged) | `battery_low` | 24 | 30 min | Threshold pickable in Settings (default 15%) |
| Battery full (status FULL edge) | `battery_full` | 24 | 30 min | Edge-detected |
| Battery hot (≥ threshold edge) | `battery_hot` | 24 | 30 min | Threshold pickable (default 40 °C); re-arms after cooling below |
| Charger plugged in | `charging_started` | 24 | 15 min | Edge-detected |
| Charging stopped (unplugged, not full) | `charging_stopped` | 24 | 15 min | Silent when unplugging at 100% |
| Headset plugged in | `headset_plugged` | 24 | 5 min | Edge from the sticky `ACTION_HEADSET_PLUG` broadcast |
| Headset unplugged | `headset_unplugged` | 24 | 5 min | Edge-detected; first reading is the baseline |
| Bluetooth audio connected | `bluetooth_connected` | 24 | 5 min | `AudioDeviceCallback`: any Bluetooth audio output appears (A2DP, SCO, BLE headset/speaker) |
| Bluetooth audio disconnected | `bluetooth_disconnected` | 24 | 5 min | Last Bluetooth audio output disappears; first reading is the baseline |
| Wi-Fi connected | `wifi_connected` | 24 | 15 min | Default-network callback: default network becomes Wi-Fi |
| Wi-Fi disconnected | `wifi_disconnected` | 24 | 15 min | Default network stops being Wi-Fi; needs `ACCESS_NETWORK_STATE` |
| Storage low | `storage_low` | 24 | 1 h | `ACTION_DEVICE_STORAGE_LOW`; the sticky value at registration is the baseline |
| Morning unlock (05:00–10:59 by default) | `morning` | 24 | 10 h | Window editable; quiet hours still apply |
| Late-night unlock (23:00–04:59 by default) | `late_night` | 24 | 4 h | Window editable; overrides quiet hours, mute still silences it |
| Screen on, late night (23:00–04:59 by default) | `screen_on_late` | 24 | 4 h | `ACTION_SCREEN_ON` inside the late-night window; overrides quiet hours |
| Unlock (any other time) | `unlock` | 24 | 4 h | From `ACTION_USER_PRESENT` |
| Screen off | `idle` | 24 | 4 h | The "put it down" nudge |
| Daily schedule — morning (default 08:00) | `scheduled_morning` | 24 | 10 h | AlarmManager allow-while-idle; quiet hours apply; per-weekday day mask |
| Daily schedule — night (default 23:30) | `scheduled_night` | 24 | 10 h | Overrides quiet hours, mute still silences it; per-weekday day mask |
| "Say something" button | `manual` | 24 | — | Bypasses mute, pause, quiet hours and cooldowns |

Battery triggers are edge-detected from the sticky `ACTION_BATTERY_CHANGED` broadcast by the pure `batteryTrigger()` in `domain/BatterySignal.kt` — several OEM builds (including the ColorOS test device) never send `ACTION_BATTERY_LOW`. `ACTION_BATTERY_LOW` and `ACTION_POWER_CONNECTED` are still listened to as backups; cooldowns dedupe them.

Unlock events are classified by the clock in the pure `unlockTrigger()` (`domain/UnlockSignal.kt`): morning, late night, or a plain unlock, using the windows set in Settings. The screen/unlock receiver is registered **exported** on purpose — `ACTION_USER_PRESENT` is sent by SystemUI (a separate uid), so an unexported filter silently never sees it.

Headset edges use the sticky `ACTION_HEADSET_PLUG` broadcast: the first value read at registration is the baseline and never fires; the pure `headsetTrigger()` in `domain/HeadsetSignal.kt` turns later state changes into plug/unplug triggers.

Wi-Fi and Bluetooth edges work the same way: `wifiTrigger()` (`domain/WifiSignal.kt`) reads the default network's Wi-Fi transport from `ConnectivityManager.registerDefaultNetworkCallback`, and `bluetoothTrigger()` (`domain/BluetoothSignal.kt`) asks `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` via `AudioDeviceCallback` whether any Bluetooth audio output is present. The reading at registration is the baseline. Storage-low listens for `ACTION_DEVICE_STORAGE_LOW`; the sticky value returned at registration is the baseline, so only an actual crossing fires.

A screen-on only counts when it happens inside the late-night window (`screenOnTrigger()` in `domain/UnlockSignal.kt`); a daytime screen-on is silent. Speech is skipped entirely while the phone is ringing or in a call (`isCallMode()` in `domain/Environment.kt`, from `AudioManager.mode`) — for automatic triggers, the manual button, pool previews and voice tests alike.

### Controls in the app

Four tabs — **Now** (status, Say something, Companion, Mute, snooze, last said, History), **Triggers** (global cooldown and five categories), **Voice** and **Settings** — with detail pages pushed inside each tab (History, Battery & charging, Connections, Screen & unlock, Daily schedule, Storage, Persona, System voice, About). Grouped inset cards on the system grouped background with a large title that collapses to an inline bar on scroll; the coral accent is `#FF6B4A` on the dark scheme and `#C2411F` on light (5.2:1 on white); grouped switches, sliders, day chips and action sheets are drawn in-house in the Apple HIG proportions (`SassSwitch`, `SassSlider`, `DayToggles`, `SassSheet`), navigation and tab glyphs are the app's own (`SassIcons`), and content is capped at 600dp and centred on wide windows. Reduce Motion collapses transitions to a fade.

- **Snooze / pause** — Snooze 15 min, 1 h or 4 h from the app, "Pause until HH:mm" (the quiet-hours end), Resume; the notification action is Snooze 1h. While paused, automatic triggers stay quiet; the "Say something" button still speaks. The notification shows "Paused until HH:mm", and its second action becomes **Resume** while paused (it is Snooze otherwise).
- **Notification actions** — Mute/Unmute, Snooze 1h/Resume, and Say something.
- **Per-trigger controls** — every trigger row has a switch (a disabled pool is skipped before any cooldown is touched), a cooldown button showing the effective cooldown (tap to override: Off, 1m, 5m, 15m, 30m, 1h, 4h, 10h, 1d — Off means no per-pool cooldown), and a play button that speaks a random line from that pool through the active voice without touching engine state or history.
- **Thresholds** — battery low (5 / 10 / 15 / 20 / 25%) and battery hot (35 / 38 / 40 / 45 °C).
- **Daily schedule** — morning and night nudge times, each with a Mon–Sun day-chip row. The running companion sets two allow-while-idle alarms and only speaks if the alarm lands within 30 minutes of its time (Doze can delay it), on a day switched on in the mask; an empty mask cancels that alarm. The night nudge is exempt from quiet hours; mute still silences it.
- **Quiet when phone is silent** — automatic triggers stay silent while the phone is in silent or vibrate mode or under Do Not Disturb (the phone's own silence wins), and nothing speaks while the phone is ringing or in a call. Manual, pool previews and voice tests are explicit requests and bypass the silent-phone gate.
- **Windows and cooldown** — morning and late-night unlock windows are time pickers; global cooldown is 30 s / 1 min / 2 min / 5 min. Quiet hours remain editable (default 22:00–07:00).
- **Voice** — pick a rendered voice pack (English: Amy, Ryan, Alan, Cori; Telugu: Maya, Padmavathi, Venkatesh), a persona (Balanced, Deadpan, Cheeky, Warm, Blunt — a tone filter over the existing library), a speech volume (20–100%, scales the line so it arrives quieter than what is playing without touching media volume), an installed offline English system voice, base pitch (0.7–1.3) and base rate (0.6–1.4), toggle pre-rendered clips, and press **Test voice** (exercises the clip path when clips are on) or **Test system voice** (always system TTS). When clips are on, the System voice page notes that it is only used as a fallback. With a Telugu pack selected and clips on, "Last said" and history show the Telugu line (`text_te`) that was spoken.
- **History** — the last 50 spoken lines with their time, trigger and text; clear it with one button.
- **Quick Settings tile** — tap the SassKraft tile to start the companion when it is off, or to toggle mute while it is on. Subtitle shows Off / Listening / Muted / Paused.
- **Background** — on aggressive battery managers the Background card asks once to exempt the app from battery optimization, so the watcher survives the night.

Audio playback requests transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`), so music ducks for the line and resumes afterwards; the line is skipped if focus is refused.

The engine never repeats a line until the pool cycles. Each line carries a `Tone` (deadpan, cheeky, warm, blunt); the system voice bends pitch and rate per tone, and each clip was rendered with the tone's rate baked in. The persona is a filter on tone, not a separate library — every pool carries all four tones.

### Pre-rendered clips

Every one of the 504 lines has a clip in each of seven voice packs:

| Pack | Language | Model | Asset dir |
|---|---|---|---|
| Amy | English (US, female) | `en_US-amy-medium` | `amy` |
| Ryan | English (US, male) | `en_US-ryan-medium` | `ryan` |
| Alan | English (GB, male) | `en_GB-alan-medium` | `alan` |
| Cori | English (GB, female) | `en_GB-cori-high` | `cori` |
| Maya | Telugu (female) | `te_IN-maya-medium` | `te_maya` |
| Padmavathi | Telugu (female) | `te_IN-padmavathi-medium` | `te_padmavathi` |
| Venkatesh | Telugu (male) | `te_IN-venkatesh-medium` | `te_venkatesh` |

Clips live at `app/src/main/assets/clips/<asset dir>/<line id>.ogg` (Ogg Opus, 48 kHz mono, `compression_level=0.95`). English packs speak the English `text`, Telugu packs speak `text_te`. They are rendered offline from the library JSON by `tools/render_clips.py` using [piper-tts](https://github.com/OHF-Voice/piper1-gpl) with the models above, the tone applied as a `length_scale` offset, and the native 22.05 kHz audio resampled to 48 kHz (Opus only accepts 8/12/16/24/48 kHz). `ClipVoiceEngine` plays `assets/clips/<voice pack>/<line>.ogg` with `MediaPlayer`; the `.ogg` assets are stored uncompressed (`androidResources { noCompress += "ogg" }`) so `AssetFileDescriptor` playback works. If a clip is missing, clips are switched off, or playback fails, `AndroidTtsEngine` speaks the line instead.

Each clip also ships a 48-step RMS loudness envelope in `app/src/main/assets/envelopes/<pack>.txt` (`lineId,base64(48 bytes)`, computed from the clip audio with `soundfile`). `ClipEnvelopes` samples the envelope at the player's position so the voice bars on the Now tab follow the loudness of the line actually being spoken; `AndroidTtsEngine` uses the TTS `onRangeStart` word-boundary callback as its fallback. `SpeechActivity` carries the speaking flag and amplitude to the UI, which adds the **Speaking** state alongside Listening, Paused and Muted.

Re-rendering clips (needs network once to fetch the voice models from `huggingface.co/rhasspy/piper-voices`):

```bash
pip install --target /tmp/opencode/clip-py piper-tts soundfile scipy
PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
    --pack amy --model /tmp/opencode/piper-voices/en_US-amy-medium.onnx --force --jobs 4
PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
    --pack te_maya --lang te --model /tmp/opencode/piper-voices/te_IN-maya-medium.onnx --force --jobs 4
# ... and likewise for ryan, alan, cori, te_padmavathi, te_venkatesh
```

`--lang te` reads `text_te`; `--jobs N` runs N worker processes (keep it at 4 or below on a 4 GB machine).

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
│   ├── BatterySignal.kt     batteryTrigger(): reading edge -> TriggerKind? (low/hot/critical)
│   ├── UnlockSignal.kt      unlockTrigger(), screenOnTrigger(): minute of day -> trigger
│   ├── HeadsetSignal.kt     headsetTrigger(): plug edge -> TriggerKind?
│   ├── WifiSignal.kt        wifiTrigger(): default-network edge -> TriggerKind?
│   ├── BluetoothSignal.kt   bluetoothTrigger(): Bluetooth audio edge -> TriggerKind?
│   ├── Schedule.kt          nextScheduleOccurrence() with day masks, withinScheduleGrace(),
│   │                        scheduleSlots(), dayBit/maskHasDay
│   ├── Environment.kt       SoundMode + isPhoneQuiet(), AudioMode + isCallMode()
│   ├── History.kt           HistoryEntry + withHistoryEntry() (capped at 50)
│   ├── TimeWindow.kt        inMinuteWindow(): midnight-wrapping window check
│   ├── Snooze.kt            pauseUntilNextMinute(), SNOOZE_DURATIONS
│   ├── Tone.kt              pitch + rate multipliers per tone
│   ├── VoiceProfile.kt      base pitch/rate, voice, clip toggle, speech volume,
│   │                        VoicePack + VoiceLanguage, Persona
│   ├── SassLibrary.kt / Pool.kt / SassLine.kt (incl. displayText(profile))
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
tools/render_clips.py        offline clip renderer (piper-tts + soundfile + scipy)
app/src/main/assets/envelopes/   48-step RMS loudness envelopes, one file per voice pack
```

Built on the shared [kraft-foundation](https://github.com/kedharsairam/kraft-foundation) (kraft-ui + kraft-core) at Kraft Standard **1.0.0**.

### Why it is built this way

- **Adding a trigger** = one `TriggerKind` value + one pool in `assets/sass_library.json`. Battery, screen, unlock, headset, Wi-Fi, Bluetooth, storage, schedule and boot are wired in the service; a new broadcast or callback is one case calling the same `emit(kind)`.
- **Voice is one seam** — `VoiceEngine` (`speak(line, profile)`, `say(text, profile)`). `ClipVoiceEngine` wraps `AndroidTtsEngine` and falls back to it whenever a clip is unavailable.
- **Content changes without code** — lines, tones, Telugu text, cooldowns and pool ids live in the JSON asset (currently 504 lines across 21 pools; every pool has 24 lines, 6 per tone, and every line has a `text_te`). Re-run `tools/render_clips.py` for every pack (English packs read `text`, Telugu packs `--lang te` read `text_te`) after editing it; `LibraryAssetTest` fails if any line lacks a clip in any pack, any clip is orphaned, any pool is not 24 lines with 6 per tone, or any line lacks Telugu script in `text_te`.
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

- 0.6.0 (2026-12-28): installed in place over 0.5.0 (versionCode 8, data preserved). The four-tab redesign was checked screen by screen in dark and light themes (Now, Triggers and every category, History, Voice, Persona, System voice, Settings, About, the snooze and picker sheets): the status hero switches between Listening, Paused, Muted, Stopped and Speaking, and its voice bars follow the precomputed clip envelope (frame-by-frame bar heights tracked a 3 s clip). A uiautomator audit of labels and 44dp targets reported 0 findings; TalkBack traversal with focus highlight and `SpeechControllerImpl` speech events verified on Now, Voice and the Snooze sheet. Landscape (2400×1080) and an 800×1280dp tablet window both keep content and tab bar capped at 600dp and centred. `testDebugUnitTest` 136/136, `lintDebug` two accepted warnings (BatteryLife, ObsoleteSdkInt), kraft-lint 0 errors.

- 0.4.2 (2026-12-27): installed in place over 0.4.1 (versionCode 6, data preserved). Companion running as a `specialUse` foreground service with the 23:30 / 08:00 alarms armed and the notification actions intact. A simulated battery-low (`adb shell dumpsys battery set level 5`) fired a line; `dumpsys audio` logged `requestAudioFocus ... req=3` (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) followed by `abandonAudioFocus()` about 4 seconds later. Ducking against actually playing music and physical headset plug/unplug still need a hardware pass — the phone was on the lock screen and shell cannot send the protected `HEADSET_PLUG` broadcast.

- 0.4.1 (2026-12-27): installed in place over 0.4.0. Pause/snooze armed the `ACTION_PAUSE_REFRESH` alarm (visible in `dumpsys alarm`) at the pause end; with the screen off the alarm fired while the device was sleeping and the notification flipped from **Resume** back to **Snooze 1h**; the alarm can arrive up to ~2 minutes after its target (inexact `setAndAllowWhileIdle` window), so an unlock also clears an expired pause immediately (`ACTION_USER_PRESENT` → `refreshExpiredPause`). With the device awake, the alarm fired 2 minutes later on its window edge, logged `pause refresh fired`, and the notification flipped to Snooze 1h. The adaptive icon in the APK carries the `<monochrome>` layer. Quiet-hours end restored to 07:00 and the other defaults re-checked after the test.

- 0.2.0 (2026-12-26): battery low, battery full and charging started fired and spoke via `adb shell cmd battery` simulation; quiet hours blocked battery low and charging inside 22:00–07:00 and let battery low through at noon; notification Mute action toggled mute; background exemption granted; screen off fired `idle`; unlock fired `unlock` after `wm dismiss-keyguard`; late-night unlock at 23:53 fired `late_night`; morning unlock at 07:15 fired `morning`; signed 0.2.0 release APK installed and speaking.
- 0.3.0 (2026-12-26): shipped with clips, pause/snooze, windows.
- 0.4.0 (2026-12-27): installed in place over 0.3.0 (data preserved). Service starts as `specialUse` (`types=0x40000000`) and arms the 08:00 / 23:30 alarms; Opus clips played from both packs (`clip pack=amy line=manual_03`, `clip pack=ryan line=manual_01`); switching to Ryan + Deadpan filtered the manual pool to its DEADPAN lines; history persisted across a force-stop; Do Not Disturb and silent ringer mode made automatic triggers log `phone quiet; skipped BATTERY_LOW` while manual speech still worked; a simulated unplug and battery-low edge fired after the cooldown; setting the hot threshold to 45 °C stayed silent at 43 °C and fired `battery_hot_02` at 46 °C; a night nudge rescheduled to 03:17 fired inside quiet hours (`scheduled_night_02`); notification actions Mute↔Unmute, Snooze 1h (text "Paused until 04:22.", second action becomes Resume), Resume, and Say something (spoke while paused); the Quick Settings tile was added, toggled mute, and started the companion from stopped; after `am force-stop` a relaunch restarted the service; a real reboot had `BootReceiver` resume the companion as a `specialUse` foreground service after unlock and re-arm the alarms. Headset plug/unplug was not exercised on hardware (the sticky-broadcast edge logic is unit-tested in `HeadsetSignalTest`).
