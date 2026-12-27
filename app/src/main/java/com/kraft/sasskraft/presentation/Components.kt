/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kraft.sasskraft.R
import com.kraft.sasskraft.domain.TriggerKind
import com.kraft.sasskraft.domain.dayLetterLabel
import com.kraft.sasskraft.domain.dayShortLabel
import com.kraft.sasskraft.domain.maskHasDay
import com.kraft.sasskraft.ui.icons.SassIcons
import com.kraft.sasskraft.ui.theme.SassKraftColors
import com.kraft.sasskraft.ui.theme.SassMetrics
import com.kraft.ui.motion.KraftSprings
import com.kraft.ui.motion.rememberReduceMotion
import com.kraft.ui.tokens.KraftConstants
import com.kraft.ui.tokens.KraftIconSize
import com.kraft.ui.tokens.KraftRadius
import com.kraft.ui.tokens.KraftSpacing
import java.time.DayOfWeek
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ─── Screen scaffolds ────────────────────────────────────────────────────────────────

/**
 * A tab-root screen: a large title that scrolls away, a compact inline bar that fades in
 * once it has (the large-title pattern), then grouped sections.
 */
@Composable
internal fun RootScreen(
    title: String,
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    val collapsePx = with(LocalDensity.current) { SassMetrics.LargeTitleCollapse.roundToPx() }
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > collapsePx
        }
    }
    val reduceMotion = rememberReduceMotion()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = KraftSpacing.Spacing8, bottom = KraftSpacing.Spacing32),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
        ) {
            item(key = "large-title") {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.padding(
                        horizontal = KraftSpacing.ScreenEdge,
                        vertical = KraftSpacing.Spacing4,
                    ),
                )
            }
            content()
        }
        AnimatedVisibility(
            visible = collapsed,
            enter = if (reduceMotion) {
                fadeIn(tween(120))
            } else {
                fadeIn(tween(160)) + slideInVertically(tween(160)) { -it / 4 }
            },
            exit = fadeOut(tween(100)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = KraftSpacing.TouchTarget)
                        .padding(horizontal = KraftSpacing.ScreenEdge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(
                    thickness = KraftSpacing.BorderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
    }
}

/** True on the dark scheme; the state colours and tile glyphs adapt to it. */
@Composable
internal fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * A pushed screen: an inline title centred in the nav bar and, on the leading edge, the
 * back control — a chevron plus the name of the parent tab, coral, dimming on press. The
 * bar stays put while the list scrolls.
 */
@Composable
internal fun DetailScreen(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val backTint = MaterialTheme.colorScheme.primary.copy(
        alpha = if (pressed) PRESSED_LABEL_ALPHA else 1f,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KraftSpacing.Spacing8, vertical = KraftSpacing.Spacing4)
                .heightIn(min = KraftSpacing.TouchTarget),
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .heightIn(min = KraftSpacing.TouchTarget)
                    .clip(RoundedCornerShape(KraftRadius.Standard))
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.back),
                        onClick = onBack,
                    )
                    .padding(start = KraftSpacing.Spacing4, end = KraftSpacing.Spacing8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
            ) {
                Icon(
                    imageVector = SassIcons.Back,
                    contentDescription = null,
                    tint = backTint,
                    modifier = Modifier.size(KraftIconSize.Medium),
                )
                Text(
                    text = backLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = backTint,
                    maxLines = 1,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = KraftSpacing.Spacing64),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = KraftSpacing.Spacing8, bottom = KraftSpacing.Spacing32),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
            content = content,
        )
    }
}

/** Alpha a pressed nav-bar label drops to (the iOS-style dim in place of a ripple). */
private const val PRESSED_LABEL_ALPHA = 0.4f

/** Faint overlay a row shows while it is held down, in place of a Material ripple. */
private const val PRESSED_ROW_ALPHA = 0.08f

/** Left inset of a group divider when the rows above it carry a 32dp leading icon tile. */
internal val IconRowDividerInset =
    KraftSpacing.Spacing16 + KraftSpacing.Spacing32 + KraftSpacing.Spacing12

// ─── Grouped-list building blocks ────────────────────────────────────────────────────

/** An inset grouped card: the surface every list of settings rows sits on. */
@Composable
internal fun Group(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(KraftRadius.Standard)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KraftSpacing.ScreenEdge)
            .clip(shape)
            .background(containerColor),
        content = content,
    )
}

/** Hairline divider between rows, inset to line up with the row text. */
@Composable
internal fun GroupDivider(inset: Dp = KraftSpacing.Spacing16) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(KraftSpacing.BorderWidth)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    )
}

/** Small grey header above a group. */
@Composable
internal fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = KraftSpacing.ScreenEdge + KraftSpacing.Spacing16,
            end = KraftSpacing.ScreenEdge,
            top = KraftSpacing.Spacing8,
        ),
    )
}

/** Grey explanatory text under a group. */
@Composable
internal fun Footnote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = KraftSpacing.ScreenEdge + KraftSpacing.Spacing16,
            end = KraftSpacing.ScreenEdge + KraftSpacing.Spacing16,
        ),
    )
}

/** Coloured square with a white glyph — the settings-style leading icon. */
@Composable
internal fun IconTile(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(KraftSpacing.Spacing32)
            .clip(RoundedCornerShape(KraftRadius.Small))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SassKraftColors.tileGlyph(color),
            modifier = Modifier.size(KraftIconSize.Medium),
        )
    }
}

/**
 * One row: optional leading tile, title and subtitle, optional trailing value and control.
 * With an [onClick] and no [trailing], a chevron is added as the affordance. Pressing the
 * row fades a faint overlay instead of throwing a ripple, the way a table row highlights.
 */
@Composable
internal fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    chevron: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateColorAsState(
        targetValue = if (pressed && onClick != null) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = PRESSED_ROW_ALPHA)
        } else {
            Color.Transparent
        },
        label = "rowHighlight",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .background(highlight)
            .heightIn(min = KraftSpacing.TouchTarget)
            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
    ) {
        if (leading != null) leading()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null && chevron) {
            Icon(
                imageVector = SassIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(KraftIconSize.Medium),
            )
        }
    }
}

/**
 * A row with a switch on the trailing edge. The whole row is the switch: tapping anywhere
 * toggles it, and accessibility services announce the title, subtitle, and on/off state
 * as one control (the visual switch itself is not a second focus target).
 */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateColorAsState(
        targetValue = if (pressed) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = PRESSED_ROW_ALPHA)
        } else {
            Color.Transparent
        },
        label = "rowHighlight",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
            )
            .background(highlight)
            .heightIn(min = KraftSpacing.TouchTarget)
            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing12),
    ) {
        if (leading != null) leading()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SassSwitchVisual(checked = checked)
    }
}

/** A row that shows a current value and opens a picker or sub-screen; the iOS "detail" row. */
@Composable
internal fun ValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    SettingsRow(title = title, subtitle = subtitle, value = value, leading = leading, onClick = onClick)
}

/** A row that marks the selected choice with a coral checkmark. */
@Composable
internal fun CheckmarkRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SettingsRow(
        title = title,
        onClick = onClick,
        trailing = {
            if (selected) {
                Icon(
                    imageVector = SassIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(KraftIconSize.Medium),
                )
            }
        },
    )
}

/** A full-width filled capsule button for the main action on a screen. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KraftSpacing.Spacing48),
        shape = RoundedCornerShape(KraftRadius.Large),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(KraftIconSize.Medium),
            )
            Spacer(Modifier.width(KraftSpacing.Spacing8))
        }
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

// ─── Custom controls (HIG proportions; M3 defaults replaced) ─────────────────────────

/**
 * The iOS-style switch: 52×31 track, white knob with a hairline shadow, coral when on,
 * visible neutral when off. Drawn here because the M3 switch's off state vanishes on a dark card.
 */
@Composable
internal fun SassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = KraftSpacing.TouchTarget)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        SassSwitchVisual(checked = checked)
    }
}

/** The drawn switch, without interaction semantics; [SassSwitch] or a [SwitchRow] owns those. */
@Composable
private fun SassSwitchVisual(checked: Boolean) {
    val reduceMotion = rememberReduceMotion()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) {
            SassMetrics.SwitchWidth - SassMetrics.SwitchThumb - SassMetrics.SwitchInset * 2
        } else {
            SassMetrics.SwitchInset
        },
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.8f, stiffness = 700f)
        },
        label = "switchThumb",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
        },
        label = "switchTrack",
    )
    Box(
        modifier = Modifier
            .size(width = SassMetrics.SwitchWidth, height = SassMetrics.SwitchHeight)
            .clip(CircleShape)
            .background(trackColor),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(SassMetrics.SwitchThumb)
                .shadow(SassMetrics.ThumbElevation, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/**
 * The iOS-style slider: 4dp track, white knob with a shadow, coral filled half. Custom-drawn
 * because the M3 slider's expressive thumb reads as a clipped bar at the range ends.
 */
@Composable
internal fun SassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(range)
    var widthPx by remember { mutableIntStateOf(0) }
    val thumbPx = with(LocalDensity.current) { SassMetrics.SliderThumb.roundToPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KraftSpacing.TouchTarget)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(span) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val travel = (widthPx - thumbPx).coerceAtLeast(1)
                    fun valueAt(x: Float): Float {
                        val f = ((x - thumbPx / 2f) / travel).coerceIn(0f, 1f)
                        return latestRange.start + f * (latestRange.endInclusive - latestRange.start)
                    }
                    if (widthPx > 0) latestOnChange(valueAt(down.position.x))
                    drag(down.id) { change ->
                        if (widthPx > 0) latestOnChange(valueAt(change.position.x))
                        change.consume()
                    }
                }
            }
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { target ->
                    latestOnChange(target.coerceIn(range.start, range.endInclusive))
                    true
                }
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(KraftSpacing.Spacing4)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(fraction)
                .height(KraftSpacing.Spacing4)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(((widthPx - thumbPx) * fraction).roundToInt(), 0) }
                .size(SassMetrics.SliderThumb)
                .shadow(SassMetrics.ThumbElevation, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** A title and current value above a slider. */
@Composable
internal fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SassSlider(
            value = value,
            onValueChange = onValueChange,
            range = range,
            contentDescription = title,
        )
    }
}

/** Circular Mon–Sun toggles for a scheduled nudge's day mask. */
@Composable
internal fun DayToggles(kind: TriggerKind, mask: Int, actions: MainActions) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = KraftSpacing.Spacing8, vertical = KraftSpacing.Spacing8),
        horizontalArrangement = Arrangement.Start,
    ) {
        for (day in DayOfWeek.entries) {
            val on = maskHasDay(mask, day)
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (pressed) 0.88f else 1f,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 700f),
                label = "dayPress",
            )
            val background by animateColorAsState(
                targetValue = if (on) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
                },
                label = "dayBg",
            )
            val foreground by animateColorAsState(
                targetValue = if (on) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                label = "dayFg",
            )
            Box(
                modifier = Modifier
                    .size(KraftSpacing.TouchTarget)
                    .clip(CircleShape)
                    .toggleable(
                        value = on,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            actions.scheduledDay(kind, day, it)
                        },
                    )
                    .semantics { contentDescription = dayShortLabel(day) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(SassMetrics.DayToggle)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(CircleShape)
                        .background(background),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = dayLetterLabel(day),
                        style = MaterialTheme.typography.titleMedium,
                        color = foreground,
                    )
                }
            }
        }
    }
}

// ─── Time rows ───────────────────────────────────────────────────────────────────────

/** A label with one or two time-picker buttons; used for the trigger windows. */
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KraftSpacing.TouchTarget)
            .padding(horizontal = KraftSpacing.Spacing16, vertical = KraftSpacing.Spacing4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing4)) {
            TimeButton(minute = start, onClick = { openTimePicker(context, start, onStart) })
            if (showEnd) {
                TimeButton(minute = end, onClick = { openTimePicker(context, end, onEnd) })
            }
        }
    }
}

@Composable
private fun TimeButton(minute: Int, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = KraftSpacing.TouchTarget),
        contentPadding = PaddingValues(horizontal = KraftSpacing.Spacing8),
    ) {
        Text(
            text = formatMinute(minute),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

// ─── Voice visualizer ────────────────────────────────────────────────────────────────

private const val BAR_COUNT = 7
private val StaticBars = listOf(0.35f, 0.65f, 0.45f, 0.9f, 0.55f, 0.4f, 0.7f)

/**
 * A row of voice bars.
 *
 * While a line is being spoken the bar heights follow the engine's real loudness signal
 * ([amplitude] — the clip's volume envelope at the player's position, or the current TTS
 * word's weight from the engine's word-boundary callback), so the shape moves with the
 * words being heard. While the companion is only listening they breathe in a slow wave.
 * Otherwise they sit at a fixed landscape. Reduce Motion keeps the static shape.
 */
@Composable
internal fun VoiceBars(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    amplitude: Float = 0f,
) {
    val reduceMotion = rememberReduceMotion()
    val targets: List<Float> = when {
        !active || reduceMotion -> StaticBars
        speaking -> List(BAR_COUNT) { index ->
            val shape = StaticBars[index]
            val ripple = 0.72f + 0.28f * abs(cos(index * 0.9f + amplitude * 4.2f))
            (0.16f + 0.84f * amplitude * ripple * (0.55f + 0.45f * shape)).coerceIn(0.12f, 1f)
        }
        else -> {
            val transition = rememberInfiniteTransition(label = "voiceBars")
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "phase",
            )
            List(BAR_COUNT) { index ->
                val wave = abs(sin((phase + index * 0.21f) * PI)).toFloat()
                (0.3f + 0.7f * wave).coerceAtMost(1f)
            }
        }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing2),
    ) {
        for (index in 0 until BAR_COUNT) {
            val height by animateFloatAsState(
                targetValue = targets[index],
                animationSpec = if (reduceMotion) {
                    snap()
                } else {
                    spring(dampingRatio = 0.7f, stiffness = 800f)
                },
                label = "bar",
            )
            Box(
                modifier = Modifier
                    .width(KraftSpacing.Spacing4)
                    .fillMaxHeight(height.coerceAtLeast(0.08f))
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// ─── Sheet picker ────────────────────────────────────────────────────────────────────

/**
 * The sheet shell: rounded top, a quiet grabber, a bold title, then grouped rows on the
 * grouped background (so the cards inside the sheet still read as cards).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SassSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = KraftRadius.Modal, topEnd = KraftRadius.Modal),
        dragHandle = { SheetGrabber() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = KraftSpacing.Spacing24),
            verticalArrangement = Arrangement.spacedBy(KraftSpacing.Spacing4),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = KraftSpacing.ScreenEdge),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = KraftSpacing.ScreenEdge),
                )
            }
            Spacer(Modifier.height(KraftSpacing.Spacing8))
            content()
        }
    }
}

@Composable
private fun SheetGrabber() {
    Box(
        modifier = Modifier
            .padding(top = KraftSpacing.Spacing8, bottom = KraftSpacing.Spacing4)
            .size(width = KraftSpacing.DragHandleWidth, height = SassMetrics.SheetHandleHeight)
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = KraftConstants.OverlayDragHandleAlpha,
                ),
            ),
    )
}

/** A modal sheet listing choices with a checkmark on the current one. */
@Composable
internal fun <T> ChoiceSheet(
    title: String,
    options: List<T>,
    selected: T?,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    SassSheet(title = title, onDismiss = onDismiss) {
        Group {
            options.forEachIndexed { index, option ->
                SettingsRow(
                    title = optionLabel(option),
                    onClick = {
                        onSelect(option)
                        onDismiss()
                    },
                    chevron = false,
                    trailing = {
                        if (option == selected) {
                            Icon(
                                imageVector = SassIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(KraftIconSize.Medium),
                            )
                        }
                    },
                )
                if (index != options.lastIndex) GroupDivider()
            }
        }
    }
}

// ─── Bottom tab bar ──────────────────────────────────────────────────────────────────

/** The four top-level destinations. Icons follow the filled-when-selected convention. */
internal enum class SassTab(
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    NOW(R.string.tab_now, SassIcons.Waveform, SassIcons.WaveformSelected),
    TRIGGERS(R.string.tab_triggers, SassIcons.Bolt, SassIcons.BoltSelected),
    VOICE(R.string.tab_voice, SassIcons.Mic, SassIcons.MicSelected),
    SETTINGS(R.string.tab_settings, SassIcons.Sliders, SassIcons.SlidersSelected),
}

/** Opaque tab bar with a hairline top edge, 44dp tabs, coral active state, selection haptic. */
@Composable
internal fun SassTabBar(current: SassTab, onSelect: (SassTab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(
            thickness = KraftSpacing.BorderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Row(
            modifier = Modifier
                .widthIn(max = SassMetrics.ContentMaxWidth)
                .fillMaxWidth()
                .heightIn(min = KraftSpacing.Spacing56)
                .padding(horizontal = KraftSpacing.Spacing8, vertical = KraftSpacing.Spacing4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (tab in SassTab.entries) {
                val selected = tab == current
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val pressAlpha by animateFloatAsState(
                    targetValue = if (pressed) PRESSED_LABEL_ALPHA else 1f,
                    animationSpec = tween(120),
                    label = "tabPress",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = KraftSpacing.TouchTarget)
                        .selectable(
                            selected = selected,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelect(tab)
                            },
                        )
                        .graphicsLayer { alpha = pressAlpha }
                        .padding(vertical = KraftSpacing.Spacing4),
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(KraftIconSize.TabBar),
                    )
                    Text(
                        text = stringResource(tab.label),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
