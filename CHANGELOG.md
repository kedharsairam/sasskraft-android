# Changelog

## 0.2.0 — 2026-12-26

- Verified on a Realme RMX3998 (Android 16): screen-off idle, unlock, late-night unlock
  (quiet hours overridden), morning unlock; signed release APK installed with the
  companion running (33 tests, kraft-lint 0 errors).

- Four new triggers: morning unlock (05:00–10:59), late-night unlock (23:00–04:59,
  overrides quiet hours but not mute), plain unlock, and screen-off idle.
- Four new pools (62 lines total, 8 pools): `morning` 8, `late_night` 8, `unlock` 8,
  `idle` 8.
- `Tone` now changes the voice: each tone carries pitch and rate offsets, applied by
  `AndroidTtsEngine` (`DEADPAN` neutral, `CHEEKY` higher/faster, `WARM` lower/slower,
  `BLUNT` lower/faster).
- `TriggerKind` gained `exemptFromQuietHours`; `LATE_NIGHT` uses it.
- Fixed `ACTION_USER_PRESENT` delivery: the screen/unlock receiver is registered
  `RECEIVER_EXPORTED` because SystemUI (not system_server) sends it.
- Tests 17 → 33 (`ToneTest`, `UnlockSignalTest`, `LibraryAssetTest`, six new engine
  cases).
- README screenshot and badge links.

## 0.1.0 — 2026-12-26

- First Android build of the SassKraft companion (Kotlin + Compose, offline, zero cost).
- Foreground service (`mediaPlayback`) with a mute action in the notification.
- Triggers in v1: battery low, battery full, charger plugged in, and a manual "Say something".
- Battery triggers are edge-detected from `ACTION_BATTERY_CHANGED` (`domain/BatterySignal.kt`),
  because some OEM builds never send `ACTION_BATTERY_LOW`.
- 30 bundled lines across four pools (`battery_low` 8, `battery_full` 6, `charging_started` 6,
  `manual` 10) in `assets/sass_library.json` with tones.
- Engine: per-pool and global cooldowns, no-repeat-until-exhausted, quiet hours (22:00–07:00,
  editable), mute.
- "Allow background running" button asks the system to exempt the app from battery
  optimization, so the companion survives aggressive battery managers.
- Voice: platform TextToSpeech, preferring an installed offline English voice.
  `VoiceEngine` interface leaves the seam for pre-rendered clips later.
- Consumes the shared `kraft-foundation` (kraft-ui + kraft-core), standard 1.0.0.
- Verified on a Realme RMX3998 (Android 16): all triggers, quiet hours, mute action,
  background exemption, signed release APK (1.1 MB).
- Release signed with SassKraft's own release keystore (not committed).
