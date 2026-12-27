/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.ui.tokens.KraftSpacing

/** Choices for a single pool's cooldown override, in seconds; 0 = off. */
private val poolCooldownChoices = listOf(0, 60, 300, 900, 1800, 3600, 14400, 36000, 86400)

/**
 * One row per trigger: the label, its per-pool cooldown (tap to change, shows the library
 * default until overridden), a "hear a line" play button, and the on/off switch.
 */
@Composable
internal fun TriggersSection(state: UiState, actions: MainActions) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
        ) {
            Text(stringResource(R.string.triggers_label), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.triggers_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (row in triggerRows) {
                TriggerSwitchRow(row = row, state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun TriggerSwitchRow(row: TriggerRow, state: UiState, actions: MainActions) {
    val defaultCooldown = state.poolCooldownDefaults[row.poolId] ?: 0
    val cooldown = state.settings.cooldownFor(row.poolId, defaultCooldown)
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing4),
    ) {
        Text(
            text = stringResource(row.label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box {
            TextButton(
                onClick = { menuOpen = true },
                contentPadding = PaddingValues(horizontal = KraftSpacing.Spacing8),
                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
            ) {
                Text(cooldownLabel(cooldown), style = MaterialTheme.typography.labelLarge)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                for (seconds in poolCooldownChoices) {
                    DropdownMenuItem(
                        text = { Text(cooldownLabel(seconds)) },
                        onClick = {
                            actions.poolCooldown(row.poolId, seconds)
                            menuOpen = false
                        },
                    )
                }
            }
        }
        IconButton(onClick = { actions.previewPool(row.poolId) }) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.hear_trigger, stringResource(row.label)),
            )
        }
        Switch(
            checked = state.settings.isPoolEnabled(row.poolId),
            onCheckedChange = { actions.poolEnabled(row.poolId, it) },
        )
    }
}
