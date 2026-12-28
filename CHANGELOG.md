# Changelog

## 0.8.0 — 2026-12-28

- **One female voice, rendered with emotion.** The four piper packs (Amy, Ryan, Alan,
  Cori) are replaced by a single voice rendered with Kokoro-82M (`af_heart`): 912 clips,
  Ogg Opus 24 kHz mono, about 7 KiB each. Every line's tone (deadpan, cheeky, warm,
  blunt) is directed at render time — pitch and rate from `Tone.kt` plus a per-tone
  clause gap — so one consistent timbre covers all four emotions. The persona filter
  still narrows a pool to one tone, and Balanced mixes all four. The APK drops from
  35.1 MB to 7.9 MB (912 clips instead of 3,648).
- **Voice tab simplified.** The voice-pack picker is gone (there is one voice); a pack
  saved by an earlier version falls back to the bundled female voice.
- **Renderer rewritten.** `tools/render_clips.py` now drives Kokoro (one voice, tone
  direction, per-sentence synthesis with a clause gap, silence trimming, 4 ms fades,
  peak normalisation to 0.95). The 48-step envelopes were rebuilt for the `female`
  pack; `tools/make_envelopes.py` is unchanged.
- **Tests** — `VoicePackTest` pins the single `female` pack, `SettingsTest` checks the
  new default, and `LibraryAssetTest` validates 912 clips and envelopes in `female`
  with no orphans.
- Version 0.8.0 / versionCode 10.

## 0.7.0 — 2026-12-28

- **Seventeen new triggers.** Ten from existing signals: `battery_cooled` (hot battery
  falls 3 °C below the hot threshold), `battery_recovered` (level climbs back above the
  low threshold), `battery_saver_on` / `battery_saver_off`
  (`ACTION_POWER_SAVE_MODE_CHANGED`), `airplane_mode_on` / `airplane_mode_off`
  (`ACTION_AIRPLANE_MODE_CHANGED`, baseline from `Settings.Global.AIRPLANE_MODE_ON`),
  `vpn_connected` / `vpn_disconnected` (`TRANSPORT_VPN` network callback),
  `storage_cleared` (`ACTION_DEVICE_STORAGE_OK` only after a low warning) and
  `device_booted` (boot extra on the service intent). Seven from the common phone sensors:
  `face_down`, `shaken`, `moved_after_still`, `still_too_long` (accelerometer),
  `wave` (proximity) and `lights_off` / `lights_on` (ambient light). New pure edge
  functions in `ToggleSignal.kt` and `VpnSignal.kt`, and new pure detectors in
  `SensorSignals.kt` (`FaceDownDetector`, `ShakeDetector`, `WaveDetector`,
  `LightDetector`, `StillnessTracker`), all unit-tested.
- **Battery-conscious sensors.** Accelerometer and proximity listeners are registered
  only while the screen is on and removed on `ACTION_SCREEN_OFF`; the light sensor is an
  on-change sensor registered for the service's lifetime. Stillness only counts time
  observed while the screen is on and resets its baseline at screen-on. No new
  permissions: sensors need none, and the manifest still pins the same seven.
- **Telugu voices removed.** The three Telugu voice packs (Maya, Padmavathi, Venkatesh),
  the `text_te` field on every line, `VoiceLanguage`, `SassLine.displayText()`, the
  Telugu strings and the `--lang` option in `render_clips.py` are gone. A saved Telugu
  pack selection falls back to Amy.
- **Motion & sensors and Device categories.** The Triggers tab gains two category cards:
  Motion & sensors (the seven sensor pools) and Device (`device_booted`). A sensor row on
  hardware without that sensor shows "Not on this phone" and no switch; availability is
  read once from `SensorManager`.
- **Content: 408 new lines.** Every new pool carries 24 lines (6 per tone) and there are
  still 24 in every existing pool: 21 → 38 pools, 504 → 912 lines, with clips in all four
  voice packs: 4 × 408 = 1,632 new clips (Ogg Opus, 48 kHz mono). All four pack envelopes
  were extended to 912 rows. `tools/make_envelopes.py` now rebuilds those envelopes
  reproducibly from the rendered clips.
- **Tests** — new `ToggleSignalTest` and `SensorSignalsTest`; `BatterySignalTest` adds
  cooled/recovered cases, and `CompanionServiceTest` covers the boot extra, storage
  cleared gating, battery-saver and airplane-mode edges, and the sensor wiring
  (accelerometer/proximity/light events reach their triggers, screen-off unregisters
  motion sensors while keeping light, and missing sensor hardware starts clean).
- Version 0.7.0 / versionCode 9.

## 0.6.0 — 2026-12-28

- **Redesigned UI — four tabs, Apple HIG-inspired.** The single scroll screen is gone:
  Now, Triggers, Voice and Settings are separate top-level pages with push/pop detail
  navigation (`Page`), large titles that collapse to an inline bar on scroll, grouped
  inset cards on the system background, and a centred 600dp content cap on wide windows.
- **Custom controls and sheets.** `SassSwitch`, `SassSlider`, day-chip toggles, the
  status voice bars, an opaque tab bar, and `SassSheet` (thin grabber, bold title,
  grouped-background container) replace Material defaults; picker rows show a checkmark
  instead of a navigation chevron. The tab bar, navigation and selection glyphs are
  drawn in-house (`SassIcons`: waveform, bolt, mic, sliders, back and row chevrons,
  checkmark, clock, moon, play) at one line weight; only the coloured settings-tile
  icons still come from the Material set.
- **Apple-style navigation and press feedback.** Detail pages get the HIG back control —
  a coral chevron with the parent tab's name (`‹ Triggers`, `‹ Now`) beside a centred
  title. Rows highlight with a faint fade while held instead of a Material ripple; back,
  tab and day-chip controls dim or shrink in place; committed presses still tick the
  haptic. Rows that carry icon tiles (Now's Companion and Mute, quiet hours, trigger
  categories) get aligned dividers and indented sub-rows, plus leading icon tiles on
  Companion, Mute, Snooze, Global cooldown and Voice clips; trigger previews sit in a
  tinted circle. The status hero adds a ring that breathes while listening and follows
  the speech amplitude while speaking, and display sizes carry slightly tighter
  tracking.
- **Contrast fixes.** Light theme primary deepened to `#C2411F` (5.2:1 on white; was
  2.8:1), icon-tile glyphs picked by tile luminance, and Listening / Paused / Muted
  colours adapted per theme so text and graphics clear WCAG AA in both themes.
- **Speech-driven visualizer.** The status bars now follow real loudness: every bundled
  clip has a precomputed 48-step RMS envelope (`assets/envelopes/<pack>.txt`,
  `ClipEnvelopes`) sampled at the player's position, system TTS uses the `onRangeStart`
  word-boundary callback, and a process-wide `SpeechActivity` flag drives the
  **Speaking** state alongside Listening, Paused and Muted.
- **Accessibility.** Switch rows are single merged toggle targets (whole row tappable;
  title, subtitle and state announced once), stand-alone switches and sliders carry
  content descriptions, day chips announce full day names, and every screen and sheet
  was audited for labels and 44dp targets (0 findings). TalkBack traversal verified on
  device across Now, Voice and the Snooze sheet, with speech confirmed.
- **Wide-screen layout.** Pages and the tab bar are capped at 600dp and centred in
  landscape and tablet-sized windows; verified in landscape and at 800x1280dp.
- **Screenshots** (`docs/companion-on.png`, `docs/triggers.png`, `docs/schedule.png`,
  `docs/voice.png`) refreshed for the new UI.

## 0.5.0 — 2026-12-27

- **Seven new triggers** — `battery_critical` (battery at or below 5% while unplugged;
  outranks the low warning when both thresholds are crossed in one reading),
  `storage_low` (`ACTION_DEVICE_STORAGE_LOW`), `wifi_connected` / `wifi_disconnected`
  (default-network callback: the default network becoming or ceasing to be Wi-Fi),
  `bluetooth_connected` / `bluetooth_disconnected` (Bluetooth audio output appearing or
  disappearing via `AudioDeviceCallback`), and `screen_on_late` (screen waking inside the
  late-night window; exempt from quiet hours like the late-night unlock, mute still
  applies). Edges are computed by pure functions in `domain/WifiSignal.kt`,
  `domain/BluetoothSignal.kt` and `screenOnTrigger()` in `domain/UnlockSignal.kt`; the
  baseline reading at registration never fires.
- **ACCESS_NETWORK_STATE permission** — needed for the connectivity callback. The manifest
  now declares seven permissions and still no INTERNET; the comment above the permission
  says so, `ManifestTest` pins the exact allowlist, and `ci.yml` greps the merged manifest
  for INTERNET after `assembleDebug`.
- **Calls are silent** — speech is skipped while the phone is ringing or in a call
  (`AudioManager` mode `MODE_RINGTONE` / `MODE_IN_CALL` / `MODE_IN_COMMUNICATION`, pure
  `isCallMode()` in `domain/Environment.kt`). Applies to automatic triggers, the manual
  button, pool previews and voice tests.
- **Schedule day masks** — each daily nudge gets a Mon–Sun chip row; the mask is stored as
  a seven-bit int (`ScheduleSlot.daysMask`, bit 0 = Monday). `nextScheduleOccurrence()`
  skips days that are switched off, an empty mask cancels that alarm, and an alarm that
  fires on an off-day (e.g. after a timezone change) is skipped.
- **Per-pool cooldown overrides** — every trigger row shows its cooldown; tapping it opens
  a menu (Off, 1m, 5m, 15m, 30m, 1h, 4h, 10h, 1d). Overrides live in
  `Settings.poolCooldownSeconds`; `Settings.cooldownFor()` falls back to the library
  default.
- **Hear a line** — a play button on every trigger row plays a random line from that pool
  through the active voice (respecting the persona filter), ignoring gates and cooldowns
  and without touching engine state or history. New `ACTION_PREVIEW_POOL` in
  `CompanionService`.
- **More snooze choices** — 15 min, 1 h and 4 h buttons plus "Pause until HH:mm" (the
  quiet-hours end) in the app; the notification keeps Snooze 1h.
- **Speech volume** — a slider (20–100%) scales clip playback volume (`MediaPlayer`
  `setVolume`) and the system TTS volume (`KEY_PARAM_VOLUME`) without touching the
  phone's media volume.
- **Voice packs: seven, two languages** — English: Amy, Ryan (US), Alan (GB), Cori (GB).
  Telugu: Maya, Padmavathi, Venkatesh. The voice card groups packs by language and shows
  the Telugu line in "Last said" and history while a Telugu pack is active with clips on
  (`SassLine.displayText()`). `tools/render_clips.py` gained `--lang te` (reads
  `text_te`) and `--jobs N` parallel workers.
- **Content: 504 lines, 24 per pool** — every existing pool grew to 24 lines (6 per
  tone: deadpan, cheeky, warm, blunt) and seven new pools were added; all 504 lines carry
  a Telugu `text_te` field. 14 → 21 pools, 180 → 504 lines. All 3,528 clips re-rendered
  offline (7 packs × 504 lines, Opus 48 kHz mono).
- **MainScreen split** — the single 676-line `MainScreen.kt` is now one file per card
  (`CompanionSection`, `HistorySection`, `BackgroundSection`, `TriggersSection`,
  `ThresholdsSection`, `WindowsSection`, `ScheduleSection`, `QuietHoursSection`,
  `VoiceSection`, `TriggerRows`) plus shared `Components.kt` and `MainActions.kt`.
- **Release notes from the CHANGELOG** — `release.yml` extracts the `## <version>`
  section of `CHANGELOG.md` and uses it as the GitHub release body.
- **Tests** — Robolectric 4.18.1 (`testImplementation`, `unitTests.isIncludeAndroidResources`)
  for `ScheduleReceiverTest` (goAsync settings check, forwarding to the service) and
  `CompanionServiceTest` (call gate, silent-ringer gate, snooze command, alarm day
  masks); new unit tests for the Wi-Fi/Bluetooth/screen-on signals, day masks, critical
  battery tier, `isCallMode`, `cooldownFor`, pool-cooldown overrides, `displayText`;
  `ManifestTest` pins the seven permissions and no INTERNET; `LibraryAssetTest` now
  requires 24 lines per pool, exactly 6 per tone, and Telugu script in `text_te`.
- Version 0.5.0 / versionCode 7.

## 0.4.2 — 2026-12-27

- **Dependency refresh** — Kotlin 2.5.0 (Android + Compose + serialization plugins),
  Compose BOM 2026.12.00, core-ktx 1.20.0, lifecycle 2.11.1, activity-compose 1.13.1,
  datastore-preferences 1.3.0, kotlinx-serialization-json 1.13.0, and the androidTest
  libraries (junit 1.3.0, runner 1.7.0). Needs the compileSdk 37.1 bump from 0.4.1.
  Only the two accepted lint warnings remain (battery-optimization exemption,
  `mipmap-anydpi-v26` folder).
- Version 0.4.2 / versionCode 6.

## 0.4.1 — 2026-12-27

- **Snooze / pause expiry survives Doze** — the notification and tile refresh at the end of
  a pause or snooze is now an `AlarmManager.setAndAllowWhileIdle` alarm
  (`ACTION_PAUSE_REFRESH`) instead of a coroutine `delay`, which only counts awake time.
  A one-hour snooze on a sleeping phone used to leave the notification on "Resume" long
  after the pause had expired; the alarm re-renders it. Because Doze may flex
  `setAndAllowWhileIdle` by a few minutes, unlock (`ACTION_USER_PRESENT`) also clears an
  expired pause immediately. Cancelled in `onDestroy` and when the pause is cleared.
- **Themed icon** — the adaptive icon gains a `<monochrome>` layer
  (`drawable/ic_launcher_monochrome.xml`) so Android 13+ themed icons follow the wallpaper.
- **compileSdk 37.1** — `compileSdkMinor = 1` (minor SDK version supported by AGP 9.x).
- **Lint cleanup** — `InlinedApi` on the `mediaPlayback` foreground service type (now
  guarded to API 29+), `Uri.parse` → `toUri()`, and the unused `background_exempt` string
  removed. Remaining lint warnings are dependency-version notices and the deliberate
  battery-optimization exemption.
- Version 0.4.1 / versionCode 5.

## 0.4.0 — 2026-12-27

- **Boot auto-start** — `BootReceiver` resumes the companion after a reboot, but only when
  the user had left it on. `Settings.companionEnabled` is persisted so the boot receiver
  and the Quick Settings tile agree with the app; `BootReceiver` checks it before starting.
  On API 34+ the foreground service runs as `specialUse` (with
  `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`) because Android 15 forbids `BOOT_COMPLETED` from
  starting a `mediaPlayback` foreground service; below 34 it stays `mediaPlayback`. New
  `RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE_SPECIAL_USE` permissions, both
  justified in the manifest.
- **Silent / vibrate / DND gate** — automatic triggers stay silent while the phone is on
  silent or vibrate or under Do Not Disturb (`domain/Environment.kt`), toggleable with
  "Quiet when phone is silent". Manual and voice tests bypass the gate. Speech requests
  transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) so music ducks for the
  line; the line is skipped if focus is refused.
- **Notification actions** — Mute/Unmute, Snooze 1h ↔ Resume (shows Resume while paused),
  and Say something.
- **Voice tests split** — "Test voice" exercises the bundled clip path when clips are on
  (falls back to system TTS when clips are off or missing); "Test system voice" always
  exercises TTS. System-voice controls are dimmed while clips are on, with a note that
  they are only fallback.
- **Quick Settings tile** — `SassTileService`: tap starts the companion when off, or
  toggles mute while on. Subtitle shows Off / Listening / Muted / Paused; the service and
  the app request a tile refresh when state changes.
- **Daily schedule** — morning (default 08:00) and night (default 23:30) nudges set as
  `AlarmManager.setAndAllowWhileIdle` alarms while the companion is on, delivered through
  `ScheduleReceiver`; a late alarm is skipped after a 30-minute grace window
  (`domain/Schedule.kt`). Night nudge is exempt from quiet hours; mute still applies;
  clock/timezone changes re-arm the alarms.
- **Configurable thresholds** — battery low (5/10/15/20/25%, default 15) and battery hot
  (35/38/40/45 °C, default 40) pickable in the Thresholds card; the service passes them
  to `batteryTrigger()`.
- **History** — the last 50 spoken lines (time, trigger, text) persisted in `SassStore`,
  shown in a History card with Clear history. Capped by pure `withHistoryEntry()`.
- **Voice packs and persona** — two rendered packs, Amy and Ryan, at
  `assets/clips/<pack>/<line id>.ogg` (`VoicePack`); persona (Balanced, Deadpan, Cheeky,
  Warm, Blunt) is a tone filter applied by `CompanionEngine` over the existing library —
  every pool now carries all four tones.
- **Headset triggers** — `HEADSET_PLUGGED` / `HEADSET_UNPLUGGED` from the sticky
  `ACTION_HEADSET_PLUG` broadcast; the first reading is the baseline (pure
  `domain/HeadsetSignal.kt`).
- **Clip size reduction** — clips are now Ogg Opus at 48 kHz mono (~20 kbps,
  `compression_level=0.95`) resampled from the voice's native 22.05 kHz. Both packs for
  180 lines total ~3.8 MB, about the size of the old single-pack Vorbis set (4 MB).
  `tools/render_clips.py` gained `--pack`, scipy resampling and Opus output.
- **Content expansion** — 132 → 180 lines across 14 pools: `headset_plugged`,
  `headset_unplugged`, `scheduled_morning`, `scheduled_night` (12 lines each, 3 per tone).
- **Docs and release assets** — README rewritten for 0.4.0; `release.yml` writes
  `RELEASE-VERIFY.txt` (APK SHA-256, signer certificate SHA-256, verify commands) and
  attaches it with the APK and `SHA256SUMS.txt`.
- Tests 57 → 88 (`HeadsetSignalTest`, `ScheduleTest`, `EnvironmentTest`, `HistoryTest`,
  persona/tone cases, custom thresholds, new pool triggers, multi-pack clip/tone asset
  checks, new Settings defaults).
- Version 0.4.0 / versionCode 4.

## 0.3.0 — 2026-12-26

- **Snooze and pause** — Snooze 1h from the app and from a new notification action, Pause
  until the quiet-hours end time, Resume. Automatic triggers stay silent while paused;
  "Say something" still speaks. The notification shows "Paused until HH:mm".
- **Per-trigger switches** — every pool has a switch in the Triggers card. A disabled pool
  is skipped before any cooldown is touched.
- **Configurable windows and cooldown** — morning and late-night unlock windows are time
  pickers (defaults unchanged: 05:00–10:59, 23:00–04:59); global cooldown is selectable
  (30 s / 1 min / 2 min / 5 min, default 2 min).
- **Content expansion** — 62 → 132 lines across 10 pools (12–14 lines per pool).
- **New triggers** — battery hot (temperature crossing 40 °C, re-arms after cooling) and
  charging stopped (unplugged while not full; unplugging at 100% stays silent).
- **Pre-rendered clips** — all 132 lines rendered offline with piper-tts
  (`tools/render_clips.py`, `en_US-amy-medium` voice) to `assets/clips/<line id>.ogg`
  (Vorbis, 22.05 kHz mono, ~4 MB). `ClipVoiceEngine` plays the clip via `MediaPlayer`
  with the `.ogg` assets stored uncompressed; falls back to system TTS when a clip is
  missing, clips are off, or playback fails.
- **Voice settings** — pick an installed offline English voice, base pitch (0.7–1.3) and
  base rate (0.6–1.4) sliders, clips on/off toggle, and a "Test voice" button. Tone
  offsets multiply the user's base pitch and rate.
- **Release automation** — `.github/workflows/release.yml` gates, tests, signs from
  repository secrets, verifies with `apksigner`, and attaches `SassKraft-<version>.apk`
  plus `SHA256SUMS.txt` on a `v*` tag.
- Tests 33 → 57 (`TimeWindowTest`, `SnoozeTest`, clip coverage and orphan checks,
  battery-hot/charging-stopped/pause/switch/window cases).
- Version 0.3.0 / versionCode 3.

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
