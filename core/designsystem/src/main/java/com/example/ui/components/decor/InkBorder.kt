package com.example.ui.components.decor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.WuxiaTheme
import kotlin.math.sin

/**
 * Draws a hand-brushed calligraphy perimeter path with subtle organic irregularity
 * and a faint secondary dry-brush ink stroke.
 */
fun Modifier.inkBrushBorder(
    color: Color = GoldHairline,
    strokeWidth: Dp = 1.2.dp,
    cornerRadius: Dp = 10.dp,
    irregularityDp: Dp = 1.1.dp
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) {
        return@drawWithCache onDrawBehind { }
    }

    val strokePx = strokeWidth.toPx()
    val inset = strokePx * 0.7f
    val r = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.25f)
    val jitter = irregularityDp.toPx()

    val primaryPath = buildBrushPath(w, h, inset, r, jitter, phase = 0.0f)
    val dryBrushPath = buildBrushPath(w, h, inset + strokePx * 0.45f, r, jitter * 1.2f, phase = 1.7f)
    val dryColor = color.copy(alpha = (color.alpha * 0.45f).coerceIn(0f, 1f))
    val dryStroke = Stroke(width = strokePx * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val primaryStroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

    onDrawBehind {
        drawPath(path = dryBrushPath, color = dryColor, style = dryStroke)
        drawPath(path = primaryPath, color = color, style = primaryStroke)
    }
}

private fun buildBrushPath(
    w: Float,
    h: Float,
    inset: Float,
    r: Float,
    jitter: Float,
    phase: Float
): Path {
    val left = inset
    val top = inset
    val right = (w - inset).coerceAtLeast(left + 2f)
    val bottom = (h - inset).coerceAtLeast(top + 2f)
    val steps = 10

    return Path().apply {
        moveTo(left + r, top)
        // Top edge
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val x = (left + r) + ((right - r) - (left + r)) * t
            val y = top + sin(t * 9.5f + phase) * jitter * (if (i == steps) 0f else 1f)
            lineTo(x, y)
        }
        quadraticTo(right, top, right, top + r)
        // Right edge
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val y = (top + r) + ((bottom - r) - (top + r)) * t
            val x = right + sin(t * 8.2f + phase + 0.9f) * jitter * (if (i == steps) 0f else 1f)
            lineTo(x, y)
        }
        quadraticTo(right, bottom, right - r, bottom)
        // Bottom edge
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val x = (right - r) - ((right - r) - (left + r)) * t
            val y = bottom + sin(t * 10.1f + phase + 2.1f) * jitter * (if (i == steps) 0f else 1f)
            lineTo(x, y)
        }
        quadraticTo(left, bottom, left, bottom - r)
        // Left edge
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val y = (bottom - r) - ((bottom - r) - (top + r)) * t
            val x = left + sin(t * 7.7f + phase + 3.4f) * jitter * (if (i == steps) 0f else 1f)
            lineTo(x, y)
        }
        quadraticTo(left, top, left + r, top)
        close()
    }
}

@Composable
fun InkBorder(
    modifier: Modifier = Modifier,
    borderColor: Color = WuxiaTheme.colors.accentGold.copy(alpha = 0.55f),
    backgroundColor: Color = WuxiaTheme.colors.surface,
    strokeWidth: Dp = 1.2.dp,
    cornerRadius: Dp = 10.dp,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val radius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                onDrawBehind {
                    drawRoundRect(color = backgroundColor, cornerRadius = radius)
                }
            }
            .inkBrushBorder(
                color = borderColor,
                strokeWidth = strokeWidth,
                cornerRadius = cornerRadius
            )
            .background(Color.Transparent)
            .padding(contentPadding),
        content = content
    )
}
