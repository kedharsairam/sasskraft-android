/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.SNOOZE_DURATIONS
import com.kraft.ui.tokens.KraftSpacing

/** Status, mute, snooze/pause controls, Say something, start/stop, and the last said line. */
@Composable
internal fun CompanionSection(state: UiState, actions: MainActions) {
    val paused = state.settings.isPausedAt(System.currentTimeMillis())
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
                Text(stringResource(R.string.snooze_label), style = MaterialTheme.typography.bodyLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
                ) {
                    for (duration in SNOOZE_DURATIONS) {
                        OutlinedButton(
                            onClick = { actions.snooze(duration) },
                            modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                        ) {
                            Text(formatSnooze(duration))
                        }
                    }
                    OutlinedButton(
                        onClick = actions.pauseUntilMorning,
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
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
            Text(stringResource(R.string.last_line_label), style = MaterialTheme.typography.titleLarge)
            Text(
                text = state.lastLine.ifBlank { stringResource(R.string.nothing_yet) },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
