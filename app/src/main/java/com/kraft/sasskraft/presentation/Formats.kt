/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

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

/** Short human cooldown: "30s", "2m", "4h", "1d". */
internal fun formatCooldown(seconds: Int): String = when {
    seconds > 0 && seconds % 86_400 == 0 -> "${seconds / 86_400}d"
    seconds > 0 && seconds % 3_600 == 0 -> "${seconds / 3_600}h"
    seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60}m"
    else -> "${seconds}s"
}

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
