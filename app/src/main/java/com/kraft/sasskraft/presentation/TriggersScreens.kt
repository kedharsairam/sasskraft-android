/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.ui.icons.SassIcons
import com.kraft.ui.tokens.KraftColors
import com.kraft.ui.tokens.KraftIconSize
import com.kraft.ui.tokens.KraftSpacing

/** Choices for a single pool's cooldown override, in seconds; 0 = off. */
private val poolCooldownChoices = listOf(0, 60, 300, 900, 1800, 3600, 14400, 36000, 86400)
private val globalCooldownChoices = listOf(30, 60, 120, 300)
private val lowBatteryChoices = listOf(5, 10, 15, 20, 25)
private val hotBatteryChoices = listOf(35f, 38f, 40f, 45f)

/** The Triggers tab: global cooldown, then one row per category. */
@Composable
internal fun TriggersScreen(
    state: UiState,
    actions: MainActions,
    onOpenCategory: (Page) -> Unit,
) {
    var cooldownOpen by remember { mutableStateOf(false) }

    RootScreen(title = stringResource(R.string.triggers_label)) {
        item {
            Group {
                SettingsRow(
                    title = stringResource(R.string.global_cooldown),
                    value = formatCooldown(state.settings.globalCooldownSeconds),
                    leading = { IconTile(SassIcons.Clock, KraftColors.AuroraOrange) },
                    onClick = { cooldownOpen = true },
                )
            }
        }
        item { Footnote(stringResource(R.string.triggers_hint)) }

        item { SectionHeader(stringResource(R.string.trigger_section)) }
        item {
            Group {
                CategoryRow(
                    title = stringResource(R.string.category_battery),
                    icon = Icons.Filled.BatteryStd,
                    color = KraftColors.AuroraGreen,
                    poolIds = batteryPools,
                    state = state,
                    onClick = { onOpenCategory(Page.BATTERY) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.category_connections),
                    icon = Icons.Filled.Bluetooth,
                    color = KraftColors.AuroraBlue,
                    poolIds = connectionPools,
                    state = state,
                    onClick = { onOpenCategory(Page.CONNECTIONS) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.category_screen),
                    icon = Icons.Filled.Lock,
                    color = KraftColors.AuroraPurple,
                    poolIds = screenPools,
                    state = state,
                    onClick = { onOpenCategory(Page.SCREEN_UNLOCK) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.schedule_label),
                    icon = Icons.Filled.Schedule,
                    color = KraftColors.AuroraIndigo,
                    poolIds = schedulePools,
                    state = state,
                    onClick = { onOpenCategory(Page.SCHEDULE) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.category_storage),
                    icon = Icons.Filled.Storage,
                    color = KraftColors.AuroraRed,
                    poolIds = storagePools,
                    state = state,
                    onClick = { onOpenCategory(Page.STORAGE) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.category_sensors),
                    icon = Icons.Filled.Sensors,
                    color = KraftColors.AuroraTeal,
                    poolIds = sensorPools,
                    state = state,
                    onClick = { onOpenCategory(Page.SENSORS) },
                )
                GroupDivider(inset = IconRowDividerInset)
                CategoryRow(
                    title = stringResource(R.string.category_device),
                    icon = Icons.Filled.RestartAlt,
                    color = KraftColors.AuroraPink,
                    poolIds = devicePools,
                    state = state,
                    onClick = { onOpenCategory(Page.DEVICE) },
                )
            }
        }
    }

    if (cooldownOpen) {
        ChoiceSheet(
            title = stringResource(R.string.global_cooldown),
            options = globalCooldownChoices,
            selected = state.settings.globalCooldownSeconds,
            optionLabel = { formatCooldown(it) },
            onSelect = actions.globalCooldown,
            onDismiss = { cooldownOpen = false },
        )
    }
}

/** A category row with an "All on" / "2 of 6 on" summary on the trailing edge. */
@Composable
private fun CategoryRow(
    title: String,
    icon: ImageVector,
    color: Color,
    poolIds: List<String>,
    state: UiState,
    onClick: () -> Unit,
) {
    val on = poolIds.count { state.settings.isPoolEnabled(it) }
    val summary = if (on == poolIds.size) {
        stringResource(R.string.category_all_on)
    } else {
        stringResource(R.string.category_on_of, on, poolIds.size)
    }
    SettingsRow(
        title = title,
        value = summary,
        leading = { IconTile(icon, color) },
        onClick = onClick,
    )
}

/** Battery thresholds and the battery/charging trigger rows. */
@Composable
internal fun BatteryScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    var sheet by remember { mutableStateOf<BatterySheet?>(null) }

    DetailScreen(title = stringResource(R.string.category_battery), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.thresholds_label)) }
        item {
            Group {
                ValueRow(
                    title = stringResource(R.string.low_battery_threshold),
                    value = stringResource(R.string.percent_value, state.settings.lowBatteryPercent),
                    onClick = { sheet = BatterySheet.LOW },
                )
                GroupDivider()
                ValueRow(
                    title = stringResource(R.string.hot_battery_threshold),
                    value = stringResource(R.string.celsius_value, state.settings.hotBatteryC.toInt()),
                    onClick = { sheet = BatterySheet.HOT },
                )
            }
        }
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = batteryPools, state = state, actions = actions) }
    }

    when (sheet) {
        BatterySheet.LOW -> ChoiceSheet(
            title = stringResource(R.string.low_battery_threshold),
            options = lowBatteryChoices,
            selected = state.settings.lowBatteryPercent,
            optionLabel = { stringResource(R.string.percent_value, it) },
            onSelect = actions.lowBattery,
            onDismiss = { sheet = null },
        )
        BatterySheet.HOT -> ChoiceSheet(
            title = stringResource(R.string.hot_battery_threshold),
            options = hotBatteryChoices,
            selected = state.settings.hotBatteryC,
            optionLabel = { stringResource(R.string.celsius_value, it.toInt()) },
            onSelect = actions.hotBattery,
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

private enum class BatterySheet { LOW, HOT }

@Composable
internal fun ConnectionsScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.category_connections), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = connectionPools, state = state, actions = actions) }
    }
}

/** Morning/late-night windows plus the screen and unlock trigger rows. */
@Composable
internal fun ScreenUnlockScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.category_screen), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.windows_label)) }
        item {
            Group {
                WindowRow(
                    label = stringResource(R.string.morning_window),
                    start = state.settings.morningStartMinuteOfDay,
                    end = state.settings.morningEndMinuteOfDay,
                    onStart = actions.morningStart,
                    onEnd = actions.morningEnd,
                )
                GroupDivider()
                WindowRow(
                    label = stringResource(R.string.late_night_window),
                    start = state.settings.lateNightStartMinuteOfDay,
                    end = state.settings.lateNightEndMinuteOfDay,
                    onStart = actions.lateNightStart,
                    onEnd = actions.lateNightEnd,
                )
            }
        }
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = screenPools, state = state, actions = actions) }
    }
}

/** The two daily clock nudges: time and day mask each, plus their trigger rows. */
@Composable
internal fun ScheduleScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    val context = LocalContext.current
    DetailScreen(title = stringResource(R.string.schedule_label), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.schedule_morning)) }
        item {
            Group {
                ValueRow(
                    title = stringResource(R.string.schedule_time),
                    value = formatMinute(state.settings.scheduledMorningMinuteOfDay),
                    onClick = {
                        openTimePicker(context, state.settings.scheduledMorningMinuteOfDay, actions.scheduledMorning)
                    },
                )
                GroupDivider()
                DayToggles(
                    kind = TriggerKind.SCHEDULED_MORNING,
                    mask = state.settings.scheduledMorningDays,
                    actions = actions,
                )
            }
        }
        item { SectionHeader(stringResource(R.string.schedule_night)) }
        item {
            Group {
                ValueRow(
                    title = stringResource(R.string.schedule_time),
                    value = formatMinute(state.settings.scheduledNightMinuteOfDay),
                    onClick = {
                        openTimePicker(context, state.settings.scheduledNightMinuteOfDay, actions.scheduledNight)
                    },
                )
                GroupDivider()
                DayToggles(
                    kind = TriggerKind.SCHEDULED_NIGHT,
                    mask = state.settings.scheduledNightDays,
                    actions = actions,
                )
            }
        }
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = schedulePools, state = state, actions = actions) }
        item { Footnote(stringResource(R.string.schedule_hint)) }
    }
}

@Composable
internal fun StorageScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.category_storage), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { TriggerList(poolIds = storagePools, state = state, actions = actions) }
    }
}

/** Accelerometer, proximity and light triggers; rows without their sensor are marked. */
@Composable
internal fun SensorsScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.category_sensors), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = sensorPools, state = state, actions = actions) }
        item { Footnote(stringResource(R.string.sensors_hint)) }
    }
}

@Composable
internal fun DeviceScreen(state: UiState, actions: MainActions, onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.category_device), backLabel = stringResource(R.string.tab_triggers), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.triggers_label)) }
        item { TriggerList(poolIds = devicePools, state = state, actions = actions) }
    }
}

// ─── Shared trigger row ─────────────────────────────────────────────────────────────

/**
 * A group of trigger rows. Tapping a row opens a cooldown sheet for that pool; the play
 * button previews a line and the switch turns the pool on or off.
 */
@Composable
internal fun TriggerList(poolIds: List<String>, state: UiState, actions: MainActions) {
    var editing by remember { mutableStateOf<String?>(null) }

    Group {
        poolIds.forEachIndexed { index, poolId ->
            val row = triggerRows.first { it.poolId == poolId }
            TriggerSwitchRow(
                row = row,
                state = state,
                actions = actions,
                onOpenCooldown = { editing = poolId },
            )
            if (index != poolIds.lastIndex) GroupDivider()
        }
    }

    val poolId = editing
    if (poolId != null) {
        val row = triggerRows.first { it.poolId == poolId }
        val defaultCooldown = state.poolCooldownDefaults[poolId] ?: 0
        ChoiceSheet(
            title = stringResource(row.label),
            options = poolCooldownChoices,
            selected = state.settings.cooldownFor(poolId, defaultCooldown),
            optionLabel = { cooldownLabel(it) },
            onSelect = { actions.poolCooldown(poolId, it) },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun TriggerSwitchRow(
    row: TriggerRow,
    state: UiState,
    actions: MainActions,
    onOpenCooldown: () -> Unit,
) {
    // A sensor row on hardware without that sensor is informational, not switchable.
    val sensor = row.sensor
    if (sensor != null && !state.sensors.has(sensor)) {
        SettingsRow(
            title = stringResource(row.label),
            subtitle = stringResource(R.string.sensor_unavailable),
            chevron = false,
        )
        return
    }
    val defaultCooldown = state.poolCooldownDefaults[row.poolId] ?: 0
    val cooldown = state.settings.cooldownFor(row.poolId, defaultCooldown)
    val cooldownText = cooldownLabel(cooldown)
    SettingsRow(
        title = stringResource(row.label),
        subtitle = stringResource(R.string.cooldown_value, cooldownText),
        onClick = onOpenCooldown,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing4),
            ) {
                IconButton(
                    onClick = { actions.previewPool(row.poolId) },
                    modifier = Modifier.size(KraftSpacing.TouchTarget),
                ) {
                    Box(
                        modifier = Modifier
                            .size(KraftSpacing.Spacing32)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SassIcons.Play,
                            contentDescription = stringResource(R.string.hear_trigger, stringResource(row.label)),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(KraftIconSize.Medium),
                        )
                    }
                }
                SassSwitch(
                    checked = state.settings.isPoolEnabled(row.poolId),
                    onCheckedChange = { actions.poolEnabled(row.poolId, it) },
                    contentDescription = stringResource(row.label),
                )
            }
        },
    )
}
