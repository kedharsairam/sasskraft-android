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
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.dayLetterLabel
import com.kraft.sasskraft.domain.maskHasDay
import com.kraft.ui.tokens.KraftSpacing
import java.time.DayOfWeek

/** The two daily clock triggers: time picker plus a Mon–Sun day mask for each. */
@Composable
internal fun ScheduleSection(state: UiState, actions: MainActions) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KraftSpacing.Spacing16),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
        ) {
            Text(stringResource(R.string.schedule_label), style = MaterialTheme.typography.titleLarge)
            WindowRow(
                label = stringResource(R.string.schedule_morning),
                start = state.settings.scheduledMorningMinuteOfDay,
                end = state.settings.scheduledMorningMinuteOfDay,
                showEnd = false,
                onStart = actions.scheduledMorning,
                onEnd = {},
            )
            DayChips(
                kind = TriggerKind.SCHEDULED_MORNING,
                mask = state.settings.scheduledMorningDays,
                actions = actions,
            )
            WindowRow(
                label = stringResource(R.string.schedule_night),
                start = state.settings.scheduledNightMinuteOfDay,
                end = state.settings.scheduledNightMinuteOfDay,
                showEnd = false,
                onStart = actions.scheduledNight,
                onEnd = {},
            )
            DayChips(
                kind = TriggerKind.SCHEDULED_NIGHT,
                mask = state.settings.scheduledNightDays,
                actions = actions,
            )
            Text(
                text = stringResource(R.string.schedule_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayChips(kind: TriggerKind, mask: Int, actions: MainActions) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8),
    ) {
        for (day in DayOfWeek.entries) {
            val on = maskHasDay(mask, day)
            FilterChip(
                selected = on,
                onClick = { actions.scheduledDay(kind, day, !on) },
                label = { Text(dayLetterLabel(day)) },
                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
            )
        }
    }
}
