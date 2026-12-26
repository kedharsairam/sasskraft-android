# SassKraft

A pocket companion that talks back. It speaks from the device's own offline text-to-speech when the battery runs low, fills up, or runs hot, when the charger goes in or comes out, when you unlock at morning or at midnight, when the screen goes dark — or when you tap the button. Pre-rendered clips ship in the APK, so most lines play without touching the system voice at all.

**No network permission.** Four permissions, all explained in the manifest: notifications (the foreground notification), foreground service + media playback (keeps the companion alive), and battery-optimization exemption (the in-app "Allow background running" button). No accounts, no telemetry.

<p align="center">
  <a href="https://github.com/kedharsairam/sasskraft-android/releases/latest"><img src="https://img.shields.io/github/v/release/kedharsairam/sasskraft-android?style=for-the-badge&label=Download" alt="Download APK"></a>
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License">
  <img src="https://img.shields.io/badge/Permissions-4%2C%20no%20INTERNET-blue?style=for-the-badge" alt="No INTERNET">
</p>

<p align="center">
  <img src="docs/companion-on.png" alt="SassKraft running on Android" width="280">
</p>

---

## What it does

| Trigger | Pool | Lines | Pool cooldown | Notes |
|---|---|---:|---|---|
| Battery low (level ≤ 15%, unplugged) | `battery_low` | 14 | 30 min | Edge-detected from the sticky battery broadcast |
| Battery full (status FULL edge) | `battery_full` | 12 | 30 min | Edge-detected |
| Battery hot (≥ 40 °C edge) | `battery_hot` | 12 | 30 min | Fires when the temperature crosses 40 °C; re-arms after cooling below |
| Charger plugged in | `charging_started` | 12 | 15 min | Edge-detected |
| Charging stopped (unplugged, not full) | `charging_stopped` | 12 | 15 min | Silent when unplugging at 100% |
| Morning unlock (05:00–10:59 by default) | `morning` | 14 | 10 h | Window editable; quiet hours still apply |
| Late-night unlock (23:00–04:59 by default) | `late_night` | 14 | 4 h | Window editable; overrides quiet hours, mute still silences it |
| Unlock (any other time) | `unlock` | 14 | 4 h | From `ACTION_USER_PRESENT` |
| Screen off | `idle` | 14 | 4 h | The "put it down" nudge |
| "Say something" button | `manual` | 14 | — | Bypasses mute, pause, quiet hours and cooldowns |

Battery triggers are edge-detected from the sticky `ACTION_BATTERY_CHANGED` broadcast by the pure `batteryTrigger()` in `domain/BatterySignal.kt` — several OEM builds (including the ColorOS test device) never send `ACTION_BATTERY_LOW`. `ACTION_BATTERY_LOW` and `ACTION_POWER_CONNECTED` are still listened to as backups; cooldowns dedupe them.

Unlock events are classified by the clock in the pure `unlockTrigger()` (`domain/UnlockSignal.kt`): morning, late night, or a plain unlock, using the windows set in Settings. The screen/unlock receiver is registered **exported** on purpose — `ACTION_USER_PRESENT` is sent by SystemUI (a separate uid), so an unexported filter silently never sees it.

### Controls in the app

- **Snooze / pause** — Snooze 1h from the app or the notification action, Pause until the quiet-hours end time, Resume. While paused, automatic triggers stay quiet; the "Say something" button still speaks. The notification shows "Paused until HH:mm".
- **Per-trigger switches** — every pool has a switch; a disabled pool is skipped before any cooldown is touched.
- **Windows and cooldown** — morning and late-night unlock windows are time pickers; global cooldown is 30 s / 1 min / 2 min / 5 min. Quiet hours remain editable (default 22:00–07:00).
- **Voice** — pick an installed offline English voice, set base pitch (0.7–1.3) and base rate (0.6–1.4), toggle pre-rendered clips, and press **Test voice**.

The engine never repeats a line until the pool cycles. Each line carries a `Tone` (deadpan, cheeky, warm, blunt); the system voice bends pitch and rate per tone, and each clip was rendered with the tone's rate baked in.

### Pre-rendered clips

Every one of the 132 lines has a clip at `app/src/main/assets/clips/<line id>.ogg` (Vorbis, 22.05 kHz mono, ~4 MB total). They are rendered offline from the library JSON by `tools/render_clips.py` using [piper-tts](https://github.com/OHF-Voice/piper1-gpl) and the `en_US-amy-medium` voice, with the tone applied as a `length_scale` offset. `ClipVoiceEngine` plays the bundled clip with `MediaPlayer`; the `.ogg` assets are stored uncompressed (`androidResources { noCompress += "ogg" }`) so `AssetFileDescriptor` playback works. If a clip is missing, clips are switched off, or playback fails, `AndroidTtsEngine` speaks the line instead. "Test voice" always goes through the system voice so you can hear the voice picker and sliders.

The companion runs as a foreground service (`mediaPlayback`) with a low-importance notification. On aggressive battery managers the **Background** card asks once to exempt the app from battery optimization, so the watcher survives the night.

## Architecture (one direction: presentation → domain → data)

```
app/src/main/java/com/kraft/sasskraft/
├── domain/        pure Kotlin, no Android imports
│   ├── CompanionEngine.kt   next(state, settings, event) -> Pick?
│   ├── EngineState.kt       recent ids per pool, last-spoken times
│   ├── Settings.kt          mute, quiet hours, cooldown, pause, pool switches, windows
│   ├── Trigger.kt           TriggerKind (pool id) + TriggerEvent
│   ├── BatterySignal.kt     batteryTrigger(): reading edge -> TriggerKind?
│   ├── UnlockSignal.kt      unlockTrigger(): minute of day -> morning / late night / unlock
│   ├── TimeWindow.kt        inMinuteWindow(): midnight-wrapping window check
│   ├── Snooze.kt            pauseUntilNextMinute(): next occurrence of a wall-clock minute
│   ├── Tone.kt              pitch + rate multipliers per tone
│   ├── VoiceProfile.kt      base pitch/rate, chosen voice, clip toggle
│   ├── SassLibrary.kt / Pool.kt / SassLine.kt
├── data/          Android only
│   ├── LibraryLoader.kt     assets/sass_library.json -> SassLibrary
│   ├── SassStore.kt         DataStore: settings, engine state, last line
│   └── voice/               VoiceEngine + AndroidTtsEngine + ClipVoiceEngine
│                            + TtsVoiceCatalog + VoiceEngines
├── service/
│   └── CompanionService.kt  foreground service, battery + screen receivers, notification
├── presentation/  Compose UI + MainViewModel
└── ui/theme/      SassKraftColors (coral accent) + SassKraftTheme on Kraft type scale
tools/render_clips.py        offline clip renderer (piper-tts + soundfile)
```

Built on the shared [kraft-foundation](https://github.com/kedharsairam/kraft-foundation) (kraft-ui + kraft-core) at Kraft Standard **1.0.0**.

### Why it is built this way

- **Adding a trigger** = one `TriggerKind` value + one pool in `assets/sass_library.json`. Battery, screen and unlock are wired in the service; a new broadcast is one receiver case calling the same `emit(kind)`.
- **Voice is one seam** — `VoiceEngine` (`speak(line, profile)`, `say(text, profile)`). `ClipVoiceEngine` wraps `AndroidTtsEngine` and falls back to it whenever a clip is unavailable.
- **Content changes without code** — lines, tones, cooldowns and pool ids live in the JSON asset (currently 132 lines across 10 pools). Re-run `tools/render_clips.py` after editing it; `LibraryAssetTest` fails if any line lacks a clip or any clip is orphaned.
- **Line ids are stable** — they key the no-repeat history and name the clip files, so they never change once shipped.

## Build & install

Requires JDK 21 + Android SDK (compileSdk 37, minSdk 26). `local.properties` must point at the SDK.

```bash
./gradlew testDebugUnitTest      # 57 domain unit tests
./gradlew assembleDebug          # debug APK
./gradlew assembleRelease        # R8-minified, signed APK (needs keystore.properties)
./gradlew installDebug           # device install via adb
node ../kraft-foundation/tools/kraft-lint/kraft-lint.js .   # quality gate
```

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) from the repo root — never committed, gitignored; release builds fail without it. On Linux, on-device `adb` needs the device in the `plugdev` group (or a udev rule).

Pushing a `vX.Y.Z` tag runs `.github/workflows/release.yml`: checks the tag matches `versionName`, runs the quality gate and unit tests, signs the release APK from repository secrets, verifies the signature with `apksigner`, and publishes `SassKraft-<version>.apk` plus `SHA256SUMS.txt`.

Re-rendering clips (needs network once to fetch the voice model):

```bash
pip install --target /tmp/opencode/clip-py piper-tts soundfile
PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
    --model /tmp/opencode/piper-voices/en_US-amy-medium.onnx
```

## Verified on device

Realme RMX3998 / Android 16 (API 36), 2026-12-26 (0.2.0 unless noted):

- Battery low, battery full and charging started fired and spoke via `adb shell cmd battery` simulation.
- Quiet hours blocked battery low and charging inside 22:00–07:00 and let battery low through at noon.
- Notification **Mute** action toggled mute; the background exemption dialog was granted and confirmed in `dumpsys deviceidle whitelist`.
- Screen off fired `idle` and spoke with the BLUNT pitch/rate offsets applied.
- Unlock fired `unlock` after `wm dismiss-keyguard` (USER_PRESENT from SystemUI).
- Late-night unlock at 23:53 (inside quiet hours) fired `late_night` and spoke `late_night_02`.
- Morning unlock at 07:15 fired `morning` and spoke `morning_06`.
- The signed 0.2.0 release APK (R8, 1.1 MB) installed on the phone: notification permission granted, background exemption granted, companion running and speaking.
