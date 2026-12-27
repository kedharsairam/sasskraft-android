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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.ui.tokens.KraftSpacing

private val cooldownChoices = listOf(30, 60, 120, 300)

/** Morning and late-night windows plus the global cooldown. */
@Composable
internal fun WindowsSection(state: UiState, actions: MainActions) {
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
}
