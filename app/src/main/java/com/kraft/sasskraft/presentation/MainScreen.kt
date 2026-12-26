/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.ui.tokens.KraftSpacing
import java.util.Locale

@Composable
fun MainScreen(
    state: UiState,
    onToggleMute: (Boolean) -> Unit,
    onSaySomething: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onQuietEnabled: (Boolean) -> Unit,
    onQuietStart: (Int) -> Unit,
    onQuietEnd: (Int) -> Unit,
    onAllowBackground: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()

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
                    Switch(checked = state.settings.muted, onCheckedChange = onToggleMute)
                }
                Button(
                    onClick = onSaySomething,
                    modifier = Modifier.fillMaxWidth().heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(stringResource(R.string.say_something))
                }
                OutlinedButton(
                    onClick = if (state.running) onStop else onStart,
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
                        onClick = onAllowBackground,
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
                verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.quiet_hours_label), style = MaterialTheme.typography.titleLarge)
                    Switch(checked = state.settings.quietHoursEnabled, onCheckedChange = onQuietEnabled)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12)) {
                    OutlinedButton(
                        onClick = {
                            openTimePicker(context, state.settings.quietStartMinuteOfDay, onQuietStart)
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
                            openTimePicker(context, state.settings.quietEndMinuteOfDay, onQuietEnd)
                        },
                        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                    ) {
                        Text(
                            stringResource(R.string.quiet_hours_to) + " " +
                                formatMinute(state.settings.quietEndMinuteOfDay)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMinute(minuteOfDay: Int): String =
    String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)

private fun openTimePicker(context: Context, minuteOfDay: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minuteOfDay / 60,
        minuteOfDay % 60,
        true,
    ).show()
}
