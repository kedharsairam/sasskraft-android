/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.HistoryEntry
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.ui.tokens.KraftIconSize
import com.kraft.ui.tokens.KraftSpacing

private const val HISTORY_VISIBLE = 50

/** Every line the companion has spoken recently, newest first, with a clear action. */
@Composable
internal fun HistoryScreen(
    state: UiState,
    actions: MainActions,
    onBack: () -> Unit,
) {
    DetailScreen(title = stringResource(R.string.history_label), backLabel = stringResource(R.string.tab_now), onBack = onBack) {
        if (state.history.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KraftSpacing.ScreenEdge, vertical = KraftSpacing.Spacing48),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
                ) {
                    Box(
                        modifier = Modifier
                            .size(KraftSpacing.Spacing64)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(KraftIconSize.Large),
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val entries = state.history.take(HISTORY_VISIBLE)
            item(key = "history") {
                Group {
                    entries.forEachIndexed { index, entry ->
                        HistoryRow(entry = entry)
                        if (index != entries.lastIndex) GroupDivider()
                    }
                }
            }
            item(key = "clear") {
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val highlight by animateColorAsState(
                    targetValue = if (pressed) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    } else {
                        Color.Transparent
                    },
                    label = "clearHighlight",
                )
                Group {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = KraftSpacing.TouchTarget)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = actions.clearHistory,
                            )
                            .background(highlight),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.clear_history),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = KraftSpacing.Spacing12),
                        )
                    }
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
    val source = if (labelRes != null) stringResource(labelRes) else entry.kind.name
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing12),
        verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
    ) {
        Text(
            text = source + "  ·  " + formatHistoryTime(entry.atMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = entry.text, style = MaterialTheme.typography.bodyLarge)
    }
}
