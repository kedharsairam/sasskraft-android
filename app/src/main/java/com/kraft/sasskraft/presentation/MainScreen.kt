/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.TimePickerDialog
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.Persona
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.VoicePack
import com.kraft.ui.tokens.KraftSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

/** Every action the screen can trigger; grouped so the composable signature stays readable. */
data class MainActions(
    val toggleMute: (Boolean) -> Unit,
    val saySomething: () -> Unit,
    val start: () -> Unit,
    val stop: () -> Unit,
    val snoozeOneHour: () -> Unit,
    val pauseUntilMorning: () -> Unit,
    val resume: () -> Unit,
    val quietEnabled: (Boolean) -> Unit,
    val quietStart: (Int) -> Unit,
    val quietEnd: (Int) -> Unit,
    val poolEnabled: (String, Boolean) -> Unit,
    val morningStart: (Int) -> Unit,
    val morningEnd: (Int) -> Unit,
    val lateNightStart: (Int) -> Unit,
    val lateNightEnd: (Int) -> Unit,
    val globalCooldown: (Int) -> Unit,
    val useClips: (Boolean) -> Unit,
    val voicePack: (VoicePack) -> Unit,
    val persona: (Persona) -> Unit,
    val voiceName: (String) -> Unit,
    val basePitch: (Float) -> Unit,
    val baseRate: (Float) -> Unit,
    val testVoice: () -> Unit,
    val testSystemVoice: () -> Unit,
    val allowBackground: () -> Unit,
    val obeyRinger: (Boolean) -> Unit,
    val lowBattery: (Int) -> Unit,
    val hotBattery: (Float) -> Unit,
    val scheduledMorning: (Int) -> Unit,
    val scheduledNight: (Int) -> Unit,
    val clearHistory: () -> Unit,
)

private data class TriggerRow(val poolId: String, @param:StringRes val label: Int)

private val triggerRows: List<TriggerRow> = listOf(
    TriggerRow("battery_low", R.string.trigger_battery_low),
    TriggerRow("battery_full", R.string.trigger_battery_full),
    TriggerRow("battery_hot", R.string.trigger_battery_hot),
    TriggerRow("charging_started", R.string.trigger_charging_started),
    TriggerRow("charging_stopped", R.string.trigger_charging_stopped),
    TriggerRow("headset_plugged", R.string.trigger_headset_plugged),
    TriggerRow("headset_unplugged", R.string.trigger_headset_unplugged),
    TriggerRow("morning", R.string.trigger_morning),
    TriggerRow("late_night", R.string.trigger_late_night),
    TriggerRow("unlock", R.string.trigger_unlock),
    TriggerRow("idle", R.string.trigger_idle),
    TriggerRow("scheduled_morning", R.string.trigger_scheduled_morning),
    TriggerRow("scheduled_night", R.string.trigger_scheduled_night),
)

private val cooldownChoices = listOf(30, 60, 120, 300)
private val lowBatteryChoices = listOf(5, 10, 15, 20, 25)
private val hotBatteryChoices = listOf(35f, 38f, 40f, 45f)
private const val HISTORY_VISIBLE = 20

@Composable
fun MainScreen(
    state: UiState,
    actions: MainActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val paused = state.settings.isPausedAt(System.currentTimeMillis())

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(KraftSpacing.ScreenEdge),
        verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing16),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
        )
        Text(
            text = stringResource(R.string.automation_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Text(
                    text = stringResource(if (state.running) R.string.status_running else R.string.status_stopped),
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.muted_label), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.settings.muted, onCheckedChange = actions.toggleMute)
                }
                if (paused) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.paused_until,
                                formatClockMillis(state.settings.pausedUntilMillis),
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        OutlinedButton(
                            onClick = actions.resume,
                            modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                        ) {
                            Text(stringResource(R.string.resume))
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8)) {
                        OutlinedButton(
                            onClick = actions.snoozeOneHour,
                            modifier = Modifier.weight(1f).heightIn(min = KraftSpacing.TouchTarget),
                        ) {
                            Text(stringResource(R.string.snooze_one_hour))
                        }
                        OutlinedButton(
                            onClick = actions.pauseUntilMorning,
                            modifier = Modifier.weight(1f).heightIn(min = KraftSpacing.TouchTarget),
                        ) {
                            Text(
                                stringResource(
                                    R.string.pause_until,
                                    formatMinute(state.settings.quietEndMinuteOfDay),
                                )
                            )
                        }
                    }
                }
                Button(
                    onClick = actions.saySomething,
                    modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(stringResource(R.string.say_something))
                }
                OutlinedButton(
                    onClick = if (state.running) actions.stop else actions.start,
                    modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(stringResource(if (state.running) R.string.stop_companion else R.string.start_companion))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
            ) {
                Text(stringResource(R.string.last_line_label), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = state.lastLine.ifBlank { stringResource(R.string.nothing_yet) },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        HistoryCard(state = state, actions = actions)

        if (!state.batteryExempt) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                    verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
                ) {
                    Text(stringResource(R.string.background_label), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.background_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = actions.allowBackground,
                        modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                    ) {
                        Text(stringResource(R.string.allow_background))
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
            ) {
                Text(stringResource(R.string.triggers_label), style = MaterialTheme.typography.titleLarge)
                for (row in triggerRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(row.label), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.settings.isPoolEnabled(row.poolId),
                            onCheckedChange = { actions.poolEnabled(row.poolId, it) },
                        )
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Text(stringResource(R.string.thresholds_label), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.low_battery_threshold), style = MaterialTheme.typography.bodyLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
                ) {
                    for (percent in lowBatteryChoices) {
                        FilterChip(
                            selected = state.settings.lowBatteryPercent == percent,
                            onClick = { actions.lowBattery(percent) },
                            label = { Text(stringResource(R.string.percent_value, percent)) },
                            modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                        )
                    }
                }
                Text(stringResource(R.string.hot_battery_threshold), style = MaterialTheme.typography.bodyLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
                ) {
                    for (celsius in hotBatteryChoices) {
                        FilterChip(
                            selected = state.settings.hotBatteryC == celsius,
                            onClick = { actions.hotBattery(celsius) },
                            label = { Text(stringResource(R.string.celsius_value, celsius.toInt())) },
                            modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                        )
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Text(stringResource(R.string.windows_label), style = MaterialTheme.typography.titleLarge)
                WindowRow(
                    label = stringResource(R.string.morning_window),
                    start = state.settings.morningStartMinuteOfDay,
                    end = state.settings.morningEndMinuteOfDay,
                    onStart = actions.morningStart,
                    onEnd = actions.morningEnd,
                )
                WindowRow(
                    label = stringResource(R.string.late_night_window),
                    start = state.settings.lateNightStartMinuteOfDay,
                    end = state.settings.lateNightEndMinuteOfDay,
                    onStart = actions.lateNightStart,
                    onEnd = actions.lateNightEnd,
                )
                Text(stringResource(R.string.global_cooldown), style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8)) {
                    for (seconds in cooldownChoices) {
                        FilterChip(
                            selected = state.settings.globalCooldownSeconds == seconds,
                            onClick = { actions.globalCooldown(seconds) },
                            label = { Text(formatCooldown(seconds)) },
                            modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                        )
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Text(stringResource(R.string.schedule_label), style = MaterialTheme.typography.titleLarge)
                WindowRow(
                    label = stringResource(R.string.schedule_morning),
                    start = state.settings.scheduledMorningMinuteOfDay,
                    end = state.settings.scheduledMorningMinuteOfDay,
                    showEnd = false,
                    onStart = actions.scheduledMorning,
                    onEnd = {},
                )
                WindowRow(
                    label = stringResource(R.string.schedule_night),
                    start = state.settings.scheduledNightMinuteOfDay,
                    end = state.settings.scheduledNightMinuteOfDay,
                    showEnd = false,
                    onStart = actions.scheduledNight,
                    onEnd = {},
                )
                Text(
                    text = stringResource(R.string.schedule_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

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
                    Text(stringResource(R.string.quiet_hours_label), style = MaterialTheme.typography.titleLarge)
                    Switch(checked = state.settings.quietHoursEnabled, onCheckedChange = actions.quietEnabled)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12)) {
                    OutlinedButton(
                        onClick = {
                            openTimePicker(context, state.settings.quietStartMinuteOfDay, actions.quietStart)
                        },
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                    ) {
                        Text(
                            stringResource(R.string.quiet_hours_from) + " " +
                                formatMinute(state.settings.quietStartMinuteOfDay)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            openTimePicker(context, state.settings.quietEndMinuteOfDay, actions.quietEnd)
                        },
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                    ) {
                        Text(
                            stringResource(R.string.quiet_hours_to) + " " +
                                formatMinute(state.settings.quietEndMinuteOfDay)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.obey_ringer_label), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.settings.obeyRingerMode, onCheckedChange = actions.obeyRinger)
                }
                Text(
                    text = stringResource(R.string.obey_ringer_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        VoiceCard(state = state, actions = actions)
    }
}

@Composable
private fun HistoryCard(state: UiState, actions: MainActions) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
        ) {
            Text(stringResource(R.string.history_label), style = MaterialTheme.typography.titleLarge)
            if (state.history.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (entry in state.history.take(HISTORY_VISIBLE)) {
                    HistoryRow(entry = entry)
                }
                OutlinedButton(
                    onClick = actions.clearHistory,
                    modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(stringResource(R.string.clear_history))
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry) {
    val labelRes = when (entry.kind) {
        TriggerKind.MANUAL -> R.string.say_something
        else -> triggerRows.firstOrNull { it.poolId == entry.kind.poolId }?.label
    }
    Column(verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2)) {
        Text(
            text = formatHistoryTime(entry.atMillis) + "  ·  " +
                (if (labelRes != null) stringResource(labelRes) else entry.kind.name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = entry.text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun WindowRow(
    label: String,
    start: Int,
    end: Int,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    showEnd: Boolean = true,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8)) {
            OutlinedButton(
                onClick = { openTimePicker(context, start, onStart) },
                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
            ) {
                Text(formatMinute(start))
            }
            if (showEnd) {
                OutlinedButton(
                    onClick = { openTimePicker(context, end, onEnd) },
                    modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(formatMinute(end))
                }
            }
        }
    }
}

@Composable
private fun VoiceCard(state: UiState, actions: MainActions) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8)) {
                for (pack in VoicePack.entries) {
                    FilterChip(
                        selected = state.settings.voice.voicePack == pack,
                        onClick = { actions.voicePack(pack) },
                        label = { Text(stringResource(voicePackLabel(pack))) },
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                    )
                }
            }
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

@StringRes
private fun voicePackLabel(pack: VoicePack): Int = when (pack) {
    VoicePack.AMY -> R.string.voice_pack_amy
    VoicePack.RYAN -> R.string.voice_pack_ryan
}

@StringRes
private fun personaLabel(persona: Persona): Int = when (persona) {
    Persona.BALANCED -> R.string.persona_balanced
    Persona.DEADPAN -> R.string.persona_deadpan
    Persona.CHEEKY -> R.string.persona_cheeky
    Persona.WARM -> R.string.persona_warm
    Persona.BLUNT -> R.string.persona_blunt
}

private fun formatMinute(minuteOfDay: Int): String =
    String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)

private fun formatClockMillis(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

private fun formatHistoryTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US))

private fun formatFloat(value: Float): String = String.format(Locale.US, "%.2f", value)

private fun round2(value: Float): Float = round(value * 100f) / 100f

private fun formatCooldown(seconds: Int): String =
    if (seconds >= 60 && seconds % 60 == 0) "${seconds / 60}m" else "${seconds}s"

private fun openTimePicker(context: Context, minuteOfDay: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minuteOfDay / 60,
        minuteOfDay % 60,
        true,
    ).show()
}
