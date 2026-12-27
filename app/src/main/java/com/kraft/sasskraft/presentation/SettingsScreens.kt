/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kraft.sasskraft.BuildConfig
import com.kraft.sasskraft.R
import com.kraft.sasskraft.ui.icons.SassIcons
import com.kraft.sasskraft.ui.theme.SassKraftColors
import com.kraft.ui.tokens.KraftColors
import com.kraft.ui.tokens.KraftIconSize
import com.kraft.ui.tokens.KraftSpacing

/** The Settings tab: quiet hours, silence gate, background running, about. */
@Composable
internal fun SettingsScreen(
    state: UiState,
    actions: MainActions,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    val settings = state.settings

    RootScreen(title = stringResource(R.string.tab_settings)) {
        item {
            Group {
                SwitchRow(
                    title = stringResource(R.string.quiet_hours_label),
                    leading = { IconTile(SassIcons.Moon, KraftColors.AuroraIndigo) },
                    checked = settings.quietHoursEnabled,
                    onCheckedChange = actions.quietEnabled,
                )
                // Sub-rows line up with the switch title above, not with its icon tile.
                GroupDivider(inset = IconRowDividerInset)
                ValueRow(
                    title = stringResource(R.string.quiet_hours_from),
                    value = formatMinute(settings.quietStartMinuteOfDay),
                    leading = { Spacer(Modifier.size(KraftSpacing.Spacing32)) },
                    onClick = { openTimePicker(context, settings.quietStartMinuteOfDay, actions.quietStart) },
                )
                GroupDivider(inset = IconRowDividerInset)
                ValueRow(
                    title = stringResource(R.string.quiet_hours_to),
                    value = formatMinute(settings.quietEndMinuteOfDay),
                    leading = { Spacer(Modifier.size(KraftSpacing.Spacing32)) },
                    onClick = { openTimePicker(context, settings.quietEndMinuteOfDay, actions.quietEnd) },
                )
            }
        }

        item { SectionHeader(stringResource(R.string.silence_label)) }
        item {
            Group {
                SwitchRow(
                    title = stringResource(R.string.obey_ringer_label),
                    subtitle = stringResource(R.string.obey_ringer_hint),
                    leading = { IconTile(Icons.Filled.VolumeOff, KraftColors.AuroraPink) },
                    checked = settings.obeyRingerMode,
                    onCheckedChange = actions.obeyRinger,
                )
            }
        }

        item { SectionHeader(stringResource(R.string.background_label)) }
        item {
            Group {
                if (state.batteryExempt) {
                    SettingsRow(
                        title = stringResource(R.string.background_section),
                        subtitle = stringResource(R.string.background_hint),
                        leading = { IconTile(Icons.Filled.BatterySaver, KraftColors.AuroraOrange) },
                        trailing = {
                            Icon(
                                imageVector = SassIcons.Check,
                                contentDescription = stringResource(R.string.background_allowed),
                                tint = SassKraftColors.listening(isDarkScheme()),
                                modifier = Modifier.size(KraftIconSize.Medium),
                            )
                        },
                    )
                } else {
                    Text(
                        text = stringResource(R.string.background_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing12),
                    )
                    GroupDivider()
                    SettingsRow(
                        title = stringResource(R.string.allow_background),
                        leading = { IconTile(Icons.Filled.BatterySaver, KraftColors.AuroraOrange) },
                        onClick = actions.allowBackground,
                    )
                }
            }
        }

        item { SectionHeader(stringResource(R.string.about_label)) }
        item {
            Group {
                SettingsRow(
                    title = stringResource(R.string.app_name),
                    subtitle = stringResource(R.string.version_label) + " " + BuildConfig.VERSION_NAME,
                    leading = { IconTile(Icons.Filled.Info, KraftColors.AuroraBlue) },
                    onClick = onOpenAbout,
                )
            }
        }
    }
}

/** About: version and the privacy promise. */
@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    DetailScreen(title = stringResource(R.string.about_label), backLabel = stringResource(R.string.tab_settings), onBack = onBack) {
        item {
            Group {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(KraftSpacing.Spacing24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing4),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Text(
                        text = stringResource(R.string.version_label) + " " + BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Group {
                SettingsRow(
                    title = stringResource(R.string.privacy_label),
                    subtitle = stringResource(R.string.privacy_value),
                    leading = { IconTile(Icons.Filled.Lock, KraftColors.AuroraGreen) },
                )
            }
        }
    }
}
