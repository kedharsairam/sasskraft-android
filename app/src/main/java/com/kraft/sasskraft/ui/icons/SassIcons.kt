/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import com.kraft.ui.tokens.KraftSpacing

/**
 * SassKraft's own glyphs: the four tab destinations (a waveform — the app's mark — a bolt,
 * a microphone and three sliders) and the interface marks the Apple-style layout leans on
 * (back chevron, row chevron, checkmark, clock, moon, play).
 *
 * Drawn on the same 24-unit grid as the rest of the icon set, with rounded caps and joins,
 * and a thin outline state that turns solid when its tab is selected — the same convention
 * the status visualizer already uses for voice bars. Replacing the stock Material vectors
 * here keeps the whole interface at one line weight.
 */
internal object SassIcons {
    val Waveform: ImageVector = glyph("Waveform") { waveform(THIN) }
    val WaveformSelected: ImageVector = glyph("WaveformSelected") { waveform(THICK) }

    val Bolt: ImageVector = glyph("Bolt") { bolt(filled = false) }
    val BoltSelected: ImageVector = glyph("BoltSelected") { bolt(filled = true) }

    val Mic: ImageVector = glyph("Mic") { mic(filled = false) }
    val MicSelected: ImageVector = glyph("MicSelected") { mic(filled = true) }

    val Sliders: ImageVector = glyph("Sliders") { sliders(filled = false) }
    val SlidersSelected: ImageVector = glyph("SlidersSelected") { sliders(filled = true) }

    /** Navigation bar back chevron (points left). */
    val Back: ImageVector = glyph("Back") {
        stroke(2.2f) {
            moveTo(14.6f, 5.4f)
            lineTo(8f, 12f)
            lineTo(14.6f, 18.6f)
        }
    }

    /** The quieter disclosure chevron on a navigable row. */
    val ChevronRight: ImageVector = glyph("ChevronRight") {
        stroke(1.9f) {
            moveTo(9.4f, 5.4f)
            lineTo(16f, 12f)
            lineTo(9.4f, 18.6f)
        }
    }

    /** Selection checkmark. */
    val Check: ImageVector = glyph("Check") {
        stroke(2.4f) {
            moveTo(4.8f, 12.8f)
            lineTo(9.6f, 17.6f)
            lineTo(19.2f, 6.6f)
        }
    }

    /** Clock face, for snooze and cooldowns. */
    val Clock: ImageVector = glyph("Clock") {
        stroke(1.7f) {
            circle(12f, 12f, 8.6f)
            moveTo(12f, 7.2f)
            lineTo(12f, 12.2f)
            lineTo(15.2f, 14.1f)
        }
    }

    /** Crescent moon, for quiet hours. */
    val Moon: ImageVector = glyph("Moon") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20.36f, 13.53f)
            arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 10.47f, y1 = 3.64f)
            arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 20.36f, y1 = 13.53f)
            close()
        }
    }

    /** Solid play triangle with softened corners, for a trigger preview. */
    val Play: ImageVector = glyph("Play") {
        path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8f, 5.4f)
            lineTo(18.6f, 12f)
            lineTo(8f, 18.6f)
            close()
        }
    }
}

/** A single stroke path in the shared outline style. */
private fun ImageVector.Builder.stroke(width: Float, block: PathBuilder.() -> Unit) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}

private const val THIN = 1.6f
private const val THICK = 2.8f
private const val LINE = 1.6f
private const val LINE_BOLD = 2.2f

private fun glyph(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = KraftSpacing.Spacing24,
        defaultHeight = KraftSpacing.Spacing24,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

/** Five rounded bars, the same silhouette as the status visualizer. */
private fun ImageVector.Builder.waveform(strokeWidth: Float) {
    val bars = listOf(
        Triple(5f, 10f, 14f),
        Triple(8.5f, 7.5f, 16.5f),
        Triple(12f, 5f, 19f),
        Triple(15.5f, 7.5f, 16.5f),
        Triple(19f, 10f, 14f),
    )
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
    ) {
        for ((x, top, bottom) in bars) {
            moveTo(x, top)
            lineTo(x, bottom)
        }
    }
}

private fun ImageVector.Builder.bolt(filled: Boolean) {
    path(
        fill = if (filled) SolidColor(Color.Black) else null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = if (filled) 1.2f else THIN,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(14.8f, 2.8f)
        lineTo(5.6f, 13.6f)
        lineTo(11.0f, 13.6f)
        lineTo(9.2f, 21.2f)
        lineTo(18.4f, 10.4f)
        lineTo(13.0f, 10.4f)
        close()
    }
}

private fun ImageVector.Builder.mic(filled: Boolean) {
    // Capsule
    path(
        fill = if (filled) SolidColor(Color.Black) else null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = if (filled) 0.8f else THIN,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(9f, 6f)
        arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15f, y1 = 6f)
        lineTo(15f, 10f)
        arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 9f, y1 = 10f)
        close()
    }
    // Stand and stem
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = if (filled) 1.9f else THIN,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(5.5f, 11.5f)
        lineTo(5.5f, 12f)
        arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.5f, y1 = 12f)
        lineTo(18.5f, 11.5f)
        moveTo(12f, 18.5f)
        lineTo(12f, 21f)
    }
}

private fun ImageVector.Builder.sliders(filled: Boolean) {
    val tracks = listOf(
        Triple(6f, 9.5f, 3.6f),
        Triple(12f, 15.5f, 3.6f),
        Triple(18f, 7.5f, 3.6f),
    )
    val radius = if (filled) 2.5f else 2.1f
    val lineWidth = if (filled) LINE_BOLD else LINE
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = lineWidth,
        strokeLineCap = StrokeCap.Round,
    ) {
        for ((y, knob, gap) in tracks) {
            moveTo(4f, y)
            lineTo(knob - gap, y)
            moveTo(knob + gap, y)
            lineTo(20f, y)
        }
    }
    path(
        fill = if (filled) SolidColor(Color.Black) else null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = lineWidth,
    ) {
        for ((y, knob, _) in tracks) {
            circle(knob, y, radius)
        }
    }
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx + r, cy)
    arcToRelative(r, r, 0f, false, true, -2 * r, 0f)
    arcToRelative(r, r, 0f, false, true, 2 * r, 0f)
    close()
}
