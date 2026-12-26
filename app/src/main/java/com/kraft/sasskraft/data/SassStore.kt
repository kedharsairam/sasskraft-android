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
import com.kraft.sasskraft.domain.Settings
import com.kraft.sasskraft.domain.VoiceProfile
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

/** Single local store: user settings, engine state and the last line spoken. No network. */
class SassStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val muted = booleanPreferencesKey("muted")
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
        val basePitch = floatPreferencesKey("voice_base_pitch")
        val baseRate = floatPreferencesKey("voice_base_rate")
        val voiceName = stringPreferencesKey("voice_name")
        val useClips = booleanPreferencesKey("voice_use_clips")
        val state = stringPreferencesKey("engine_state")
        val lastLine = stringPreferencesKey("last_line")
    }

    val settings: Flow<Settings> = appContext.sassDataStore.data.map { prefs ->
        val defaults = Settings()
        Settings(
            muted = prefs[Keys.muted] ?: defaults.muted,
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
            voice = VoiceProfile(
                basePitch = prefs[Keys.basePitch] ?: defaults.voice.basePitch,
                baseRate = prefs[Keys.baseRate] ?: defaults.voice.baseRate,
                voiceName = prefs[Keys.voiceName] ?: defaults.voice.voiceName,
                useClips = prefs[Keys.useClips] ?: defaults.voice.useClips,
            ),
        )
    }

    val state: Flow<EngineState> = appContext.sassDataStore.data.map { prefs ->
        decodeState(prefs[Keys.state])
    }

    val lastLine: Flow<String> = appContext.sassDataStore.data.map { it[Keys.lastLine] ?: "" }

    suspend fun saveSettings(settings: Settings) {
        appContext.sassDataStore.edit { prefs ->
            prefs[Keys.muted] = settings.muted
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
            prefs[Keys.basePitch] = settings.voice.basePitch
            prefs[Keys.baseRate] = settings.voice.baseRate
            prefs[Keys.voiceName] = settings.voice.voiceName
            prefs[Keys.useClips] = settings.voice.useClips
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
}
