/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.SNOOZE_FOUR_HOURS_MILLIS
import com.kraft.sasskraft.domain.SNOOZE_ONE_HOUR_MILLIS
import com.kraft.sasskraft.domain.SNOOZE_QUARTER_HOUR_MILLIS
import com.kraft.sasskraft.ui.icons.SassIcons
import com.kraft.sasskraft.ui.theme.SassKraftColors
import com.kraft.sasskraft.ui.theme.SassMetrics
import com.kraft.ui.motion.rememberReduceMotion
import com.kraft.ui.tokens.KraftColors
import com.kraft.ui.tokens.KraftSpacing

/** The Now tab: status, the big "Say something" action, companion/mute, snooze, last said. */
@Composable
internal fun NowScreen(
    state: UiState,
    actions: MainActions,
    onOpenHistory: () -> Unit,
) {
    val paused = state.settings.isPausedAt(System.currentTimeMillis())
    var snoozeOpen by remember { mutableStateOf(false) }

    RootScreen(title = stringResource(R.string.app_name)) {
        item { StatusHero(state = state, paused = paused) }

        item {
            PrimaryButton(
                text = stringResource(R.string.say_something),
                onClick = actions.saySomething,
                modifier = Modifier.padding(horizontal = KraftSpacing.ScreenEdge),
                icon = SassIcons.Mic,
            )
        }

        item {
            Group {
                SwitchRow(
                    title = stringResource(R.string.companion_label),
                    subtitle = stringResource(
                        if (state.running) R.string.companion_running_note else R.string.companion_stopped_note,
                    ),
                    leading = { IconTile(SassIcons.Waveform, KraftColors.AuroraGreen) },
                    checked = state.running,
                    onCheckedChange = { on -> if (on) actions.start() else actions.stop() },
                )
                GroupDivider(inset = IconRowDividerInset)
                SwitchRow(
                    title = stringResource(R.string.muted_label),
                    leading = { IconTile(Icons.Filled.VolumeOff, KraftColors.AuroraPink) },
                    checked = state.settings.muted,
                    onCheckedChange = actions.toggleMute,
                )
            }
        }

        item {
            Group {
                if (paused) {
                    SettingsRow(
                        title = stringResource(
                            R.string.paused_until,
                            formatClockMillis(state.settings.pausedUntilMillis),
                        ),
                        trailing = {
                            TextButton(
                                onClick = actions.resume,
                                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                            ) {
                                Text(stringResource(R.string.resume))
                            }
                        },
                    )
                } else {
                    SettingsRow(
                        title = stringResource(R.string.snooze_label),
                        subtitle = stringResource(R.string.snooze_hint),
                        leading = { IconTile(SassIcons.Clock, KraftColors.AuroraTeal) },
                        onClick = { snoozeOpen = true },
                    )
                }
            }
        }

        item { SectionHeader(stringResource(R.string.last_line_label)) }
        item {
            Group {
                Text(
                    text = state.lastLine.ifBlank { stringResource(R.string.nothing_yet) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (state.lastLine.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(KraftSpacing.Spacing16),
                )
            }
        }

        item {
            Group {
                SettingsRow(
                    title = stringResource(R.string.history_label),
                    leading = { IconTile(Icons.Filled.History, KraftColors.AuroraIndigo) },
                    onClick = onOpenHistory,
                )
            }
        }

        if (!state.batteryExempt) {
            item { SectionHeader(stringResource(R.string.background_section)) }
            item {
                Group {
                    Text(
                        text = stringResource(R.string.background_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing12),
                    )
                    GroupDivider()
                    SettingsRow(
                        title = stringResource(R.string.allow_background),
                        leading = { IconTile(Icons.Filled.BatterySaver, KraftColors.AuroraOrange) },
                        onClick = actions.allowBackground,
                    )
                }
            }
        }
    }

    if (snoozeOpen) {
        SassSheet(
            title = stringResource(R.string.snooze_label),
            subtitle = stringResource(R.string.snooze_hint),
            onDismiss = { snoozeOpen = false },
        ) {
            Group {
                SettingsRow(
                    title = stringResource(R.string.snooze_15m),
                    chevron = false,
                    onClick = {
                        actions.snooze(SNOOZE_QUARTER_HOUR_MILLIS)
                        snoozeOpen = false
                    },
                )
                GroupDivider()
                SettingsRow(
                    title = stringResource(R.string.snooze_1h),
                    chevron = false,
                    onClick = {
                        actions.snooze(SNOOZE_ONE_HOUR_MILLIS)
                        snoozeOpen = false
                    },
                )
                GroupDivider()
                SettingsRow(
                    title = stringResource(R.string.snooze_4h),
                    chevron = false,
                    onClick = {
                        actions.snooze(SNOOZE_FOUR_HOURS_MILLIS)
                        snoozeOpen = false
                    },
                )
                GroupDivider()
                SettingsRow(
                    title = stringResource(
                        R.string.pause_until,
                        formatMinute(state.settings.quietEndMinuteOfDay),
                    ),
                    chevron = false,
                    onClick = {
                        actions.pauseUntilMorning()
                        snoozeOpen = false
                    },
                )
            }
        }
    }
}

/** The hero status card: a voice visualizer, state title, and one line on what it means. */
@Composable
private fun StatusHero(state: UiState, paused: Boolean) {
    val dark = isDarkScheme()
    val speaking = state.speaking
    val listening = state.running && !state.settings.muted && !paused
    val title: String
    val subtitle: String
    val tint: Color
    when {
        speaking -> {
            title = stringResource(R.string.state_speaking)
            subtitle = stringResource(R.string.state_speaking_subtitle)
            tint = MaterialTheme.colorScheme.primary
        }
        !state.running -> {
            title = stringResource(R.string.state_stopped)
            subtitle = stringResource(R.string.status_stopped)
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        }
        state.settings.muted -> {
            title = stringResource(R.string.state_muted)
            subtitle = stringResource(R.string.notification_muted)
            tint = SassKraftColors.muted(dark)
        }
        paused -> {
            title = stringResource(R.string.state_paused)
            subtitle = stringResource(
                R.string.notification_paused,
                formatClockMillis(state.settings.pausedUntilMillis),
            )
            tint = SassKraftColors.paused(dark)
        }
        else -> {
            title = stringResource(R.string.state_listening)
            subtitle = stringResource(R.string.notification_listening)
            tint = SassKraftColors.listening(dark)
        }
    }
    val reduceMotion = rememberReduceMotion()
    val container by animateColorAsState(
        targetValue = lerp(MaterialTheme.colorScheme.surface, tint, 0.10f),
        animationSpec = if (reduceMotion) snap() else tween(260),
        label = "heroContainer",
    )
    // The ring around the visualizer breathes while listening, follows the voice while
    // speaking, and sits still otherwise (or under Reduce Motion).
    val ringAlpha: Float = when {
        reduceMotion -> 0.22f
        speaking -> (0.18f + 0.55f * state.speechAmplitude).coerceIn(0.18f, 0.7f)
        listening -> {
            val transition = rememberInfiniteTransition(label = "heroRing")
            val pulse by transition.animateFloat(
                initialValue = 0.16f,
                targetValue = 0.46f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1400, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "ring",
            )
            pulse
        }
        else -> 0.16f
    }
    Group(containerColor = container) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(KraftSpacing.Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing16),
        ) {
            Box(
                modifier = Modifier
                    .size(KraftSpacing.Spacing64)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f))
                    .border(SassMetrics.HeroRing, tint.copy(alpha = ringAlpha), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                VoiceBars(
                    active = listening || speaking,
                    color = tint,
                    modifier = Modifier.height(KraftSpacing.Spacing32),
                    speaking = speaking,
                    amplitude = state.speechAmplitude,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
            ) {
                Text(text = title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
