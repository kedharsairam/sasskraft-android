/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kraft.sasskraft.domain.EngineState
import com.kraft.sasskraft.domain.Settings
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
        val state = stringPreferencesKey("engine_state")
        val lastLine = stringPreferencesKey("last_line")
    }

    val settings: Flow<Settings> = appContext.sassDataStore.data.map { prefs ->
        Settings(
            muted = prefs[Keys.muted] ?: false,
            quietHoursEnabled = prefs[Keys.quietEnabled] ?: true,
            quietStartMinuteOfDay = prefs[Keys.quietStart] ?: (22 * 60),
            quietEndMinuteOfDay = prefs[Keys.quietEnd] ?: (7 * 60),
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
