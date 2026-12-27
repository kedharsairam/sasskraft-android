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

private val lowBatteryChoices = listOf(5, 10, 15, 20, 25)
private val hotBatteryChoices = listOf(35f, 38f, 40f, 45f)

@Composable
internal fun ThresholdsSection(state: UiState, actions: MainActions) {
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
}
