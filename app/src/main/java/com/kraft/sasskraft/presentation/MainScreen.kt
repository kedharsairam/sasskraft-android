/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.ui.tokens.KraftSpacing

/**
 * The one screen: a scrolling column of cards. Each card lives in its own file under this
 * package (CompanionSection, TriggersSection, …) so a change to one section never digs
 * through the whole screen.
 */
@Composable
fun MainScreen(
    state: UiState,
    actions: MainActions,
    modifier: Modifier = Modifier,
) {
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

        CompanionSection(state = state, actions = actions)
        HistorySection(state = state, actions = actions)
        if (!state.batteryExempt) {
            BackgroundSection(actions = actions)
        }
        TriggersSection(state = state, actions = actions)
        ThresholdsSection(state = state, actions = actions)
        WindowsSection(state = state, actions = actions)
        ScheduleSection(state = state, actions = actions)
        QuietHoursSection(state = state, actions = actions)
        VoiceSection(state = state, actions = actions)
    }
}
