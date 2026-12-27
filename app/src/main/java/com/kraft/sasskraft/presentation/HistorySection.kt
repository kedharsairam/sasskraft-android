/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.ui.tokens.KraftSpacing

private const val HISTORY_VISIBLE = 20

@Composable
internal fun HistorySection(state: UiState, actions: MainActions) {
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
