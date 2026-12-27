/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.ui.tokens.KraftSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

/** A label with one or two time-picker buttons; shared by the windows and schedule cards. */
@Composable
internal fun WindowRow(
    label: String,
    start: Int,
    end: Int,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    showEnd: Boolean = true,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing8)) {
            OutlinedButton(
                onClick = { openTimePicker(context, start, onStart) },
                modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
            ) {
                Text(formatMinute(start))
            }
            if (showEnd) {
                OutlinedButton(
                    onClick = { openTimePicker(context, end, onEnd) },
                    modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
                ) {
                    Text(formatMinute(end))
                }
            }
        }
    }
}

internal fun formatMinute(minuteOfDay: Int): String =
    String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)

internal fun formatClockMillis(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

internal fun formatHistoryTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US))

internal fun formatFloat(value: Float): String = String.format(Locale.US, "%.2f", value)

internal fun round2(value: Float): Float = round(value * 100f) / 100f

internal fun formatCooldown(seconds: Int): String =
    if (seconds >= 60 && seconds % 60 == 0) "${seconds / 60}m" else "${seconds}s"

/** Human label for a snooze duration: "15m", "1h", "4h". */
internal fun formatSnooze(durationMillis: Long): String {
    val minutes = (durationMillis / 60_000L).toInt()
    return if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m"
}

internal fun openTimePicker(context: Context, minuteOfDay: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minuteOfDay / 60,
        minuteOfDay % 60,
        true,
    ).show()
}

/** Label for a cooldown choice; 0 seconds is "Off" (no per-pool cooldown). */
@Composable
internal fun cooldownLabel(seconds: Int): String =
    if (seconds == 0) stringResource(R.string.cooldown_off) else formatCooldown(seconds)
