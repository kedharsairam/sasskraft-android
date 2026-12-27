/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.VoiceLanguage
import com.kraft.sasskraft.domain.VoicePack
import com.kraft.ui.tokens.KraftSpacing
import kotlin.math.roundToInt

private const val MIN_VOLUME = 0.2f

/** Clips on/off, voice pack (English and Telugu groups), persona, speech volume, fallback TTS. */
@Composable
internal fun VoiceSection(state: UiState, actions: MainActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val ttsAlpha = if (state.settings.voice.useClips) 0.55f else 1f
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.voice_label), style = MaterialTheme.typography.titleLarge)
                Switch(checked = state.settings.voice.useClips, onCheckedChange = actions.useClips)
            }
            Text(
                text = stringResource(R.string.use_clips_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.voice_pack_label), style = MaterialTheme.typography.bodyLarge)
            VoicePackGroup(
                label = stringResource(R.string.language_english),
                language = VoiceLanguage.ENGLISH,
                state = state,
                actions = actions,
            )
            VoicePackGroup(
                label = stringResource(R.string.language_telugu),
                language = VoiceLanguage.TELUGU,
                state = state,
                actions = actions,
            )
            Text(stringResource(R.string.persona_label), style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
            ) {
                for (persona in Persona.entries) {
                    FilterChip(
                        selected = state.settings.voice.persona == persona,
                        onClick = { actions.persona(persona) },
                        label = { Text(stringResource(personaLabel(persona))) },
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                    )
                }
            }
            Text(
                stringResource(R.string.speech_volume_label) + " " +
                    "${(state.settings.voice.speechVolume * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = state.settings.voice.speechVolume,
                onValueChange = { actions.speechVolume(round2(it)) },
                valueRange = MIN_VOLUME..1f,
            )
            if (state.settings.voice.useClips) {
                Text(
                    text = stringResource(R.string.tts_fallback_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.alpha(ttsAlpha),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Text(stringResource(R.string.system_voice), style = MaterialTheme.typography.bodyLarge)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                    ) {
                        Text(state.settings.voice.voiceName.ifBlank { stringResource(R.string.automatic) })
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.automatic)) },
                            onClick = {
                                actions.voiceName("")
                                menuOpen = false
                            },
                        )
                        for (name in state.availableVoices) {
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    actions.voiceName(name)
                                    menuOpen = false
                                },
                            )
                        }
                    }
                }
                Text(
                    stringResource(R.string.base_pitch) + " " + formatFloat(state.settings.voice.basePitch),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Slider(
                    value = state.settings.voice.basePitch,
                    onValueChange = { actions.basePitch(round2(it)) },
                    valueRange = 0.7f..1.3f,
                )
                Text(
                    stringResource(R.string.base_rate) + " " + formatFloat(state.settings.voice.baseRate),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Slider(
                    value = state.settings.voice.baseRate,
                    onValueChange = { actions.baseRate(round2(it)) },
                    valueRange = 0.6f..1.4f,
                )
            }
            OutlinedButton(
                onClick = actions.testVoice,
                modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
            ) {
                Text(stringResource(R.string.test_voice))
            }
            if (state.settings.voice.useClips) {
                OutlinedButton(
                    onClick = actions.testSystemVoice,
                    modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(stringResource(R.string.test_system_voice))
                }
            }
        }
    }
}

@Composable
private fun VoicePackGroup(
    label: String,
    language: VoiceLanguage,
    state: UiState,
    actions: MainActions,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
    ) {
        for (pack in VoicePack.entries.filter { it.language == language }) {
            FilterChip(
                selected = state.settings.voice.voicePack == pack,
                onClick = { actions.voicePack(pack) },
                label = { Text(stringResource(voicePackLabel(pack))) },
                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
            )
        }
    }
}

@StringRes
private fun voicePackLabel(pack: VoicePack): Int = when (pack) {
    VoicePack.AMY -> R.string.voice_pack_amy
    VoicePack.RYAN -> R.string.voice_pack_ryan
    VoicePack.ALAN -> R.string.voice_pack_alan
    VoicePack.CORI -> R.string.voice_pack_cori
    VoicePack.MAYA -> R.string.voice_pack_maya
    VoicePack.PADMAVATHI -> R.string.voice_pack_padmavathi
    VoicePack.VENKATESH -> R.string.voice_pack_venkatesh
}

@StringRes
private fun personaLabel(persona: Persona): Int = when (persona) {
    Persona.BALANCED -> R.string.persona_balanced
    Persona.DEADPAN -> R.string.persona_deadpan
    Persona.CHEEKY -> R.string.persona_cheeky
    Persona.WARM -> R.string.persona_warm
    Persona.BLUNT -> R.string.persona_blunt
}
