# SassKraft

A pocket companion that talks back. It speaks from the device's own offline text-to-speech when the battery runs low, when it fills, when the charger goes in, when you unlock at morning or at midnight, when the screen goes dark — or when you tap the button. Pre-rendered sass is the end goal; for now the system voice does the talking.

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
| Battery low (level ≤ 15%, unplugged) | `battery_low` | 8 | 30 min | Edge-detected from the sticky battery broadcast |
| Battery full (status FULL edge) | `battery_full` | 6 | 30 min | Edge-detected |
| Charger plugged in | `charging_started` | 6 | 15 min | Edge-detected |
| Morning unlock (05:00–10:59) | `morning` | 8 | 10 h | Quiet hours still apply |
| Late-night unlock (23:00–04:59) | `late_night` | 8 | 4 h | Overrides quiet hours; mute still silences it |
| Unlock (any other time) | `unlock` | 8 | 4 h | From `ACTION_USER_PRESENT` |
| Screen off | `idle` | 8 | 4 h | The "put it down" nudge |
| "Say something" button | `manual` | 10 | — | Bypasses mute, quiet hours and cooldowns |

Battery triggers are edge-detected from the sticky `ACTION_BATTERY_CHANGED` broadcast by the pure `batteryTrigger()` in `domain/BatterySignal.kt` — several OEM builds (including the ColorOS test device) never send `ACTION_BATTERY_LOW`. `ACTION_BATTERY_LOW` and `ACTION_POWER_CONNECTED` are still listened to as backups; cooldowns dedupe them.

Unlock events are classified by the clock in the pure `unlockTrigger()` (`domain/UnlockSignal.kt`): morning, late night, or a plain unlock. The screen/unlock receiver is registered **exported** on purpose — `ACTION_USER_PRESENT` is sent by SystemUI (a separate uid), so an unexported filter silently never sees it.

Global cooldown 2 minutes. Quiet hours default 22:00–07:00 (editable). Mute switch in the app and in the notification. The engine never repeats a line until the pool cycles. Each line carries a `Tone` (deadpan, cheeky, warm, blunt); the voice engine bends pitch and rate per tone so the lines do not all land the same.

The companion runs as a foreground service (`mediaPlayback`) with a low-importance notification. On aggressive battery managers the **Background** card asks once to exempt the app from battery optimization, so the watcher survives the night.

## Architecture (one direction: presentation → domain → data)

```
app/src/main/java/com/kraft/sasskraft/
├── domain/        pure Kotlin, no Android imports
│   ├── CompanionEngine.kt   next(state, settings, event) -> Pick?
│   ├── EngineState.kt       recent ids per pool, last-spoken times
│   ├── Settings.kt          mute, quiet hours, global cooldown
│   ├── Trigger.kt           TriggerKind (pool id) + TriggerEvent
│   ├── BatterySignal.kt     batteryTrigger(): reading edge -> TriggerKind?
│   ├── UnlockSignal.kt      unlockTrigger(): minute of day -> morning / late night / unlock
│   ├── Tone.kt              pitch + rate multipliers per tone
│   ├── SassLibrary.kt / Pool.kt / SassLine.kt
├── data/          Android only
│   ├── LibraryLoader.kt     assets/sass_library.json -> SassLibrary
│   ├── SassStore.kt         DataStore: settings, engine state, last line
│   └── voice/               VoiceEngine (interface) + AndroidTtsEngine + VoiceEngines
├── service/
│   └── CompanionService.kt  foreground service, battery + screen receivers, notification
├── presentation/  Compose UI + MainViewModel
└── ui/theme/      SassKraftColors (coral accent) + SassKraftTheme on Kraft type scale
```

Built on the shared [kraft-foundation](https://github.com/kedharsairam/kraft-foundation) (kraft-ui + kraft-core) at Kraft Standard **1.0.0**.

### Why it is built for what comes next

- **Adding a trigger** = one `TriggerKind` value + one pool in `assets/sass_library.json`. Battery, screen and unlock are wired in the service; a new broadcast is one receiver case calling the same `emit(kind)`.
- **Switching from TTS to pre-rendered clips** = implement `VoiceEngine` with a clip engine and return it from `VoiceEngines.create()`. Nothing else moves: line ids are stable, so `clip_id` can simply be the line id; `Tone` is already carried through.
- **Content changes without code** — lines, tones, cooldowns and pool ids live in the JSON asset (currently 62 lines across 8 pools).

## Build & install

Requires JDK 21 + Android SDK (compileSdk 37, minSdk 26). `local.properties` must point at the SDK.

```bash
./gradlew testDebugUnitTest      # 33 domain unit tests
./gradlew assembleDebug          # debug APK
./gradlew assembleRelease        # R8-minified, signed APK (needs keystore.properties)
./gradlew installDebug           # device install via adb
node ../kraft-foundation/tools/kraft-lint/kraft-lint.js .   # quality gate
```

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) from the repo root — never committed, gitignored; release builds fail without it. On Linux, on-device `adb` needs the device in the `plugdev` group (or a udev rule).

## Verified on device

Realme RMX3998 / Android 16 (API 36), 2026-12-26:

- Battery low, battery full and charging started fired and spoke via `adb shell cmd battery` simulation.
- Quiet hours blocked battery low and charging inside 22:00–07:00 and let battery low through at noon.
- Notification **Mute** action toggled mute; the background exemption dialog was granted and confirmed in `dumpsys deviceidle whitelist`.
- Screen off fired `idle` and spoke with the BLUNT pitch/rate offsets applied.
- Unlock fired `unlock` after `wm dismiss-keyguard` (USER_PRESENT from SystemUI).
- Late-night unlock at 23:53 (inside quiet hours) fired `late_night` and spoke `late_night_02`.
- Morning unlock at 07:15 fired `morning` and spoke `morning_06`.
- The signed 0.2.0 release APK (R8, 1.1 MB) installed on the phone: notification permission granted, background exemption granted, companion running and speaking.
