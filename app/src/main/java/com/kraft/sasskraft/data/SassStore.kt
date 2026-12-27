/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kraft.sasskraft.domain.EngineState
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.VoicePack
import com.kraft.sasskraft.domain.VoiceProfile
import com.kraft.sasskraft.domain.withHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.sassDataStore by preferencesDataStore(name = "sasskraft")

@Serializable
private data class EngineStateDto(
    val recentByPool: Map<String, List<String>> = emptyMap(),
    val lastSpokenByPool: Map<String, Long> = emptyMap(),
    val lastSpokenAt: Long = 0L,
)

@Serializable
private data class HistoryDto(
    val atMillis: Long,
    val kind: String,
    val lineId: String,
    val text: String,
)

@Serializable
private data class HistoryListDto(
    val entries: List<HistoryDto> = emptyList(),
)

@Serializable
private data class PoolCooldownDto(
    val seconds: Map<String, Int> = emptyMap(),
)

/** Single local store: user settings, engine state, history and the last line spoken. No network. */
class SassStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val muted = booleanPreferencesKey("muted")
        val companionEnabled = booleanPreferencesKey("companion_enabled")
        val quietEnabled = booleanPreferencesKey("quiet_enabled")
        val quietStart = intPreferencesKey("quiet_start_minute")
        val quietEnd = intPreferencesKey("quiet_end_minute")
        val cooldown = intPreferencesKey("global_cooldown_seconds")
        val pausedUntil = longPreferencesKey("paused_until_millis")
        val disabledPools = stringSetPreferencesKey("disabled_pools")
        val morningStart = intPreferencesKey("morning_start_minute")
        val morningEnd = intPreferencesKey("morning_end_minute")
        val lateNightStart = intPreferencesKey("late_night_start_minute")
        val lateNightEnd = intPreferencesKey("late_night_end_minute")
        val obeyRinger = booleanPreferencesKey("obey_ringer_mode")
        val lowBatteryPercent = intPreferencesKey("low_battery_percent")
        val hotBatteryC = floatPreferencesKey("hot_battery_celsius")
        val scheduledMorning = intPreferencesKey("scheduled_morning_minute")
        val scheduledNight = intPreferencesKey("scheduled_night_minute")
        val scheduledMorningDays = intPreferencesKey("scheduled_morning_days")
        val scheduledNightDays = intPreferencesKey("scheduled_night_days")
        val poolCooldowns = stringPreferencesKey("pool_cooldown_seconds")
        val basePitch = floatPreferencesKey("voice_base_pitch")
        val baseRate = floatPreferencesKey("voice_base_rate")
        val speechVolume = floatPreferencesKey("voice_speech_volume")
        val voiceName = stringPreferencesKey("voice_name")
        val useClips = booleanPreferencesKey("voice_use_clips")
        val voicePack = stringPreferencesKey("voice_pack")
        val persona = stringPreferencesKey("voice_persona")
        val state = stringPreferencesKey("engine_state")
        val lastLine = stringPreferencesKey("last_line")
        val history = stringPreferencesKey("history")
    }

    val settings: Flow<Settings> = appContext.sassDataStore.data.map { prefs ->
        val defaults = Settings()
        Settings(
            muted = prefs[Keys.muted] ?: defaults.muted,
            companionEnabled = prefs[Keys.companionEnabled] ?: defaults.companionEnabled,
            quietHoursEnabled = prefs[Keys.quietEnabled] ?: defaults.quietHoursEnabled,
            quietStartMinuteOfDay = prefs[Keys.quietStart] ?: defaults.quietStartMinuteOfDay,
            quietEndMinuteOfDay = prefs[Keys.quietEnd] ?: defaults.quietEndMinuteOfDay,
            globalCooldownSeconds = prefs[Keys.cooldown] ?: defaults.globalCooldownSeconds,
            pausedUntilMillis = prefs[Keys.pausedUntil] ?: defaults.pausedUntilMillis,
            disabledPools = prefs[Keys.disabledPools] ?: defaults.disabledPools,
            morningStartMinuteOfDay = prefs[Keys.morningStart] ?: defaults.morningStartMinuteOfDay,
            morningEndMinuteOfDay = prefs[Keys.morningEnd] ?: defaults.morningEndMinuteOfDay,
            lateNightStartMinuteOfDay = prefs[Keys.lateNightStart] ?: defaults.lateNightStartMinuteOfDay,
            lateNightEndMinuteOfDay = prefs[Keys.lateNightEnd] ?: defaults.lateNightEndMinuteOfDay,
            obeyRingerMode = prefs[Keys.obeyRinger] ?: defaults.obeyRingerMode,
            lowBatteryPercent = prefs[Keys.lowBatteryPercent] ?: defaults.lowBatteryPercent,
            hotBatteryC = prefs[Keys.hotBatteryC] ?: defaults.hotBatteryC,
            scheduledMorningMinuteOfDay = prefs[Keys.scheduledMorning] ?: defaults.scheduledMorningMinuteOfDay,
            scheduledNightMinuteOfDay = prefs[Keys.scheduledNight] ?: defaults.scheduledNightMinuteOfDay,
            scheduledMorningDays = prefs[Keys.scheduledMorningDays] ?: defaults.scheduledMorningDays,
            scheduledNightDays = prefs[Keys.scheduledNightDays] ?: defaults.scheduledNightDays,
            poolCooldownSeconds = decodeCooldowns(prefs[Keys.poolCooldowns]),
            voice = VoiceProfile(
                basePitch = prefs[Keys.basePitch] ?: defaults.voice.basePitch,
                baseRate = prefs[Keys.baseRate] ?: defaults.voice.baseRate,
                voiceName = prefs[Keys.voiceName] ?: defaults.voice.voiceName,
                useClips = prefs[Keys.useClips] ?: defaults.voice.useClips,
                voicePack = prefs[Keys.voicePack]?.let { name -> VoicePack.entries.firstOrNull { it.name == name } }
                    ?: defaults.voice.voicePack,
                persona = prefs[Keys.persona]?.let { name -> Persona.entries.firstOrNull { it.name == name } }
                    ?: defaults.voice.persona,
                speechVolume = (prefs[Keys.speechVolume] ?: defaults.voice.speechVolume).coerceIn(0.1f, 1.0f),
            ),
        )
    }

    val state: Flow<EngineState> = appContext.sassDataStore.data.map { prefs ->
        decodeState(prefs[Keys.state])
    }

    val lastLine: Flow<String> = appContext.sassDataStore.data.map { it[Keys.lastLine] ?: "" }

    val history: Flow<List<HistoryEntry>> = appContext.sassDataStore.data.map { prefs ->
        decodeHistory(prefs[Keys.history])
    }

    suspend fun saveSettings(settings: Settings) {
        appContext.sassDataStore.edit { prefs ->
            prefs[Keys.muted] = settings.muted
            prefs[Keys.companionEnabled] = settings.companionEnabled
            prefs[Keys.quietEnabled] = settings.quietHoursEnabled
            prefs[Keys.quietStart] = settings.quietStartMinuteOfDay
            prefs[Keys.quietEnd] = settings.quietEndMinuteOfDay
            prefs[Keys.cooldown] = settings.globalCooldownSeconds
            prefs[Keys.pausedUntil] = settings.pausedUntilMillis
            prefs[Keys.disabledPools] = settings.disabledPools
            prefs[Keys.morningStart] = settings.morningStartMinuteOfDay
            prefs[Keys.morningEnd] = settings.morningEndMinuteOfDay
            prefs[Keys.lateNightStart] = settings.lateNightStartMinuteOfDay
            prefs[Keys.lateNightEnd] = settings.lateNightEndMinuteOfDay
            prefs[Keys.obeyRinger] = settings.obeyRingerMode
            prefs[Keys.lowBatteryPercent] = settings.lowBatteryPercent
            prefs[Keys.hotBatteryC] = settings.hotBatteryC
            prefs[Keys.scheduledMorning] = settings.scheduledMorningMinuteOfDay
            prefs[Keys.scheduledNight] = settings.scheduledNightMinuteOfDay
            prefs[Keys.scheduledMorningDays] = settings.scheduledMorningDays
            prefs[Keys.scheduledNightDays] = settings.scheduledNightDays
            prefs[Keys.poolCooldowns] = encodeCooldowns(settings.poolCooldownSeconds)
            prefs[Keys.basePitch] = settings.voice.basePitch
            prefs[Keys.speechVolume] = settings.voice.speechVolume
            prefs[Keys.baseRate] = settings.voice.baseRate
            prefs[Keys.voiceName] = settings.voice.voiceName
            prefs[Keys.useClips] = settings.voice.useClips
            prefs[Keys.voicePack] = settings.voice.voicePack.name
            prefs[Keys.persona] = settings.voice.persona.name
        }
    }

    suspend fun saveState(state: EngineState) {
        val dto = EngineStateDto(
            recentByPool = state.recentByPool,
            lastSpokenByPool = state.lastSpokenByPool,
            lastSpokenAt = state.lastSpokenAt,
        )
        val encoded = json.encodeToString(EngineStateDto.serializer(), dto)
        appContext.sassDataStore.edit { prefs -> prefs[Keys.state] = encoded }
    }

    suspend fun setLastLine(text: String) {
        appContext.sassDataStore.edit { prefs -> prefs[Keys.lastLine] = text }
    }

    suspend fun addHistory(entry: HistoryEntry) {
        appContext.sassDataStore.edit { prefs ->
            val updated = withHistoryEntry(decodeHistory(prefs[Keys.history]), entry)
            prefs[Keys.history] = encodeHistory(updated)
        }
    }

    suspend fun clearHistory() {
        appContext.sassDataStore.edit { prefs -> prefs.remove(Keys.history) }
    }

    private fun decodeState(raw: String?): EngineState {
        if (raw.isNullOrBlank()) return EngineState()
        return try {
            val dto = json.decodeFromString(EngineStateDto.serializer(), raw)
            EngineState(
                recentByPool = dto.recentByPool,
                lastSpokenByPool = dto.lastSpokenByPool,
                lastSpokenAt = dto.lastSpokenAt,
            )
        } catch (e: Exception) {
            EngineState()
        }
    }

    private fun decodeCooldowns(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            json.decodeFromString(PoolCooldownDto.serializer(), raw).seconds
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun encodeCooldowns(seconds: Map<String, Int>): String {
        val dto = PoolCooldownDto(seconds = seconds)
        return json.encodeToString(PoolCooldownDto.serializer(), dto)
    }

    private fun decodeHistory(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val dto = json.decodeFromString(HistoryListDto.serializer(), raw)
            dto.entries.mapNotNull { entry ->
                val kind = TriggerKind.entries.firstOrNull { it.name == entry.kind }
                    ?: return@mapNotNull null
                HistoryEntry(atMillis = entry.atMillis, kind = kind, lineId = entry.lineId, text = entry.text)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun encodeHistory(entries: List<HistoryEntry>): String {
        val dto = HistoryListDto(
            entries = entries.map { HistoryDto(it.atMillis, it.kind.name, it.lineId, it.text) }
        )
        return json.encodeToString(HistoryListDto.serializer(), dto)
    }
}
