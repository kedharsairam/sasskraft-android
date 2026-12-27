/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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

/** Quiet hours window and the "quiet when the phone is silent" gate. */
@Composable
internal fun QuietHoursSection(state: UiState, actions: MainActions) {
    val context = LocalContext.current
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
}
