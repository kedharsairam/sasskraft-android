# SassKraft

A pocket companion that talks back. It speaks from the device's own offline text-to-speech when the battery runs low, when it fills, when the charger goes in — or when you tap the button. Pre-rendered sass is the end goal; for v0.1 the system voice does the talking.

**No network permission.** Four permissions, all explained in the manifest: notifications (the foreground notification), foreground service + media playback (keeps the companion alive), and battery-optimization exemption (the in-app "Allow background running" button). No accounts, no telemetry.

<p align="center">
  <a href="https://github.com/kedharsairam/sasskraft-android/releases/latest"><img src="https://img.shields.io/github/v/release/kedharsairam/sasskraft-android?style=for-the-badge&label=Download" alt="Download APK"></a>
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License">
  <img src="https://img.shields.io/badge/Permissions-4%2C%20no%20INTERNET-blue?style=for-the-badge" alt="No INTERNET">
</p>

---

## What it does

| Trigger | Pool | Notes |
|---|---|---|
| Battery low (level ≤ 15%, unplugged) | `battery_low` | 8 lines, 30 min pool cooldown |
| Battery full (status FULL edge) | `battery_full` | 6 lines, 30 min pool cooldown |
| Charger plugged in | `charging_started` | 6 lines, 15 min pool cooldown |
| "Say something" button | `manual` | 10 lines, bypasses mute / quiet hours |

Battery triggers are edge-detected from the sticky `ACTION_BATTERY_CHANGED` broadcast by the pure `batteryTrigger()` in `domain/BatterySignal.kt` — several OEM builds (including the ColorOS test device) never send `ACTION_BATTERY_LOW`. `ACTION_BATTERY_LOW` and `ACTION_POWER_CONNECTED` are still listened to as backups; cooldowns dedupe them.

Global cooldown 2 minutes. Quiet hours default 22:00–07:00 (editable). Mute switch in the app and in the notification. The engine never repeats a line until the pool cycles.

The companion runs as a foreground service (`mediaPlayback`) with a low-importance notification. On aggressive battery managers the **Background** card asks once to exempt the app from battery optimization, so the battery watcher survives the night.

## Architecture (one direction: presentation → domain → data)

```
app/src/main/java/com/kraft/sasskraft/
├── domain/        pure Kotlin, no Android imports
│   ├── CompanionEngine.kt   next(state, settings, event) -> Pick?
│   ├── EngineState.kt       recent ids per pool, last-spoken times
│   ├── Settings.kt          mute, quiet hours, global cooldown
│   ├── Trigger.kt           TriggerKind (pool id) + TriggerEvent
│   ├── BatterySignal.kt     batteryTrigger(): reading edge -> TriggerKind?
│   ├── SassLibrary.kt / Pool.kt / SassLine.kt / Tone.kt
├── data/          Android only
│   ├── LibraryLoader.kt     assets/sass_library.json -> SassLibrary
│   ├── SassStore.kt         DataStore: settings, engine state, last line
│   └── voice/               VoiceEngine (interface) + AndroidTtsEngine + VoiceEngines
├── service/
│   └── CompanionService.kt  foreground service, battery receiver, notification
├── presentation/  Compose UI + MainViewModel
└── ui/theme/      SassKraftColors (coral accent) + SassKraftTheme on Kraft type scale
```

Built on the shared [kraft-foundation](https://github.com/kedharsairam/kraft-foundation) (kraft-ui + kraft-core) at Kraft Standard **1.0.0**.

### Why it is built for what comes next

- **Adding a trigger** = one `TriggerKind` value + one pool in `assets/sass_library.json`. Battery/charging are wired in the service; idle, unlock, late-night slot in as new receivers calling the same `emit(kind)`.
- **Switching from TTS to pre-rendered clips** = implement `VoiceEngine` with a clip engine and return it from `VoiceEngines.create()`. Nothing else moves: line ids are stable, so `clip_id` can simply be the line id; `Tone` is already carried through.
- **Content changes without code** — lines, tones, cooldowns and pool ids live in the JSON asset.

## Build & install

Requires JDK 21 + Android SDK (compileSdk 37, minSdk 26). `local.properties` must point at the SDK.

```bash
./gradlew testDebugUnitTest      # 17 domain unit tests
./gradlew assembleDebug          # debug APK
./gradlew assembleRelease        # R8-minified, signed APK (needs keystore.properties)
./gradlew installDebug           # device install via adb
node ../kraft-foundation/tools/kraft-lint/kraft-lint.js .   # quality gate
```

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) from the repo root — never committed, gitignored; release builds fail without it. On Linux, on-device `adb` needs the device in the `plugdev` group (or a udev rule).

## Verified on device

Realme RMX3998 / Android 16 (API 36), 2026-12-26: all four triggers fired and spoke via `adb shell cmd battery` simulation; quiet hours blocked battery low and charging inside 22:00–07:00 and let battery low through at noon; the notification's Mute action toggled mute; the background exemption dialog was granted and confirmed in `dumpsys deviceidle whitelist`; the signed release APK (1.1 MB) installed and spoke.
