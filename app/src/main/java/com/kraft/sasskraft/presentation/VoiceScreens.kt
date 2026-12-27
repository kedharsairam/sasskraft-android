/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.VoiceLanguage
import com.kraft.sasskraft.domain.VoicePack
import com.kraft.sasskraft.ui.icons.SassIcons
import com.kraft.ui.tokens.KraftColors
import com.kraft.ui.tokens.KraftSpacing
import kotlin.math.roundToInt

private const val MIN_VOLUME = 0.2f

/** The Voice tab: clips switch, voice packs, persona, speech volume, test voice. */
@Composable
internal fun VoiceScreen(
    state: UiState,
    actions: MainActions,
    onOpenPersona: () -> Unit,
    onOpenSystemVoice: () -> Unit,
) {
    val voice = state.settings.voice
    RootScreen(title = stringResource(R.string.tab_voice)) {
        item {
            Group {
                SwitchRow(
                    title = stringResource(R.string.voice_clips_label),
                    subtitle = stringResource(R.string.use_clips_hint),
                    leading = { IconTile(SassIcons.Waveform, KraftColors.AuroraBlue) },
                    checked = voice.useClips,
                    onCheckedChange = actions.useClips,
                )
            }
        }

        item { SectionHeader(stringResource(R.string.language_english)) }
        item {
            Group {
                val packs = VoicePack.entries.filter { it.language == VoiceLanguage.ENGLISH }
                packs.forEachIndexed { index, pack ->
                    CheckmarkRow(
                        title = stringResource(voicePackLabel(pack)),
                        selected = voice.voicePack == pack,
                        onClick = { actions.voicePack(pack) },
                    )
                    if (index != packs.lastIndex) GroupDivider()
                }
            }
        }

        item { SectionHeader(stringResource(R.string.language_telugu)) }
        item {
            Group {
                val packs = VoicePack.entries.filter { it.language == VoiceLanguage.TELUGU }
                packs.forEachIndexed { index, pack ->
                    CheckmarkRow(
                        title = stringResource(voicePackLabel(pack)),
                        selected = voice.voicePack == pack,
                        onClick = { actions.voicePack(pack) },
                    )
                    if (index != packs.lastIndex) GroupDivider()
                }
            }
        }

        item {
            Group {
                ValueRow(
                    title = stringResource(R.string.persona_label),
                    value = stringResource(personaLabel(voice.persona)),
                    onClick = onOpenPersona,
                )
                GroupDivider()
                SliderRow(
                    title = stringResource(R.string.speech_volume_label),
                    valueText = "${(voice.speechVolume * 100).roundToInt()}%",
                    value = voice.speechVolume,
                    range = MIN_VOLUME..1f,
                    onValueChange = { actions.speechVolume(round2(it)) },
                )
            }
        }

        item {
            PrimaryButton(
                text = stringResource(R.string.test_voice),
                onClick = actions.testVoice,
                modifier = Modifier.padding(horizontal = KraftSpacing.ScreenEdge),
            )
        }

        item {
            Group {
                SettingsRow(
                    title = stringResource(R.string.system_voice),
                    subtitle = voice.voiceName.ifBlank { stringResource(R.string.automatic) },
                    leading = { IconTile(Icons.Filled.RecordVoiceOver, KraftColors.AuroraTeal) },
                    onClick = onOpenSystemVoice,
                )
            }
        }
    }
}

/** Persona picker: one checkmark row per persona. */
@Composable
internal fun PersonaScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.persona_label), backLabel = stringResource(R.string.tab_voice), onBack = onBack) {
        item {
            Group {
                Persona.entries.forEachIndexed { index, persona ->
                    CheckmarkRow(
                        title = stringResource(personaLabel(persona)),
                        selected = state.settings.voice.persona == persona,
                        onClick = { actions.persona(persona) },
                    )
                    if (index != Persona.entries.lastIndex) GroupDivider()
                }
            }
        }
    }
}

/** The system text-to-speech fallback: voice, pitch, rate, and a test button. */
@Composable
internal fun SystemVoiceScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    val voice = state.settings.voice
    var voiceSheetOpen by remember { mutableStateOf(false) }

    DetailScreen(title = stringResource(R.string.system_voice), backLabel = stringResource(R.string.tab_voice), onBack = onBack) {
        item {
            Group {
                ValueRow(
                    title = stringResource(R.string.system_voice),
                    value = voice.voiceName.ifBlank { stringResource(R.string.automatic) },
                    onClick = { voiceSheetOpen = true },
                )
            }
        }
        item {
            Group {
                SliderRow(
                    title = stringResource(R.string.base_pitch),
                    valueText = formatFloat(voice.basePitch),
                    value = voice.basePitch,
                    range = 0.7f..1.3f,
                    onValueChange = { actions.basePitch(round2(it)) },
                )
                GroupDivider()
                SliderRow(
                    title = stringResource(R.string.base_rate),
                    valueText = formatFloat(voice.baseRate),
                    value = voice.baseRate,
                    range = 0.6f..1.4f,
                    onValueChange = { actions.baseRate(round2(it)) },
                )
            }
        }
        item {
            PrimaryButton(
                text = stringResource(R.string.test_system_voice),
                onClick = actions.testSystemVoice,
                modifier = Modifier.padding(horizontal = KraftSpacing.ScreenEdge),
            )
        }
        item { Footnote(stringResource(R.string.tts_fallback_hint)) }
    }

    if (voiceSheetOpen) {
        ChoiceSheet(
            title = stringResource(R.string.system_voice),
            options = listOf("") + state.availableVoices,
            selected = voice.voiceName,
            optionLabel = { name ->
                if (name.isBlank()) stringResource(R.string.automatic) else name
            },
            onSelect = actions.voiceName,
            onDismiss = { voiceSheetOpen = false },
        )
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
