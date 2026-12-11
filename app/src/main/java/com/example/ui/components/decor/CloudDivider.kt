package com.example.ui.components.decor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold

/**
 * Horizontal divider using a traditional auspicious cloud (祥云) centerpiece motif
 * flanked by fading antique-gold hairline strokes, cached for zero draw allocations.
 */
@Composable
fun CloudDivider(
    modifier: Modifier = Modifier,
    color: Color = AntiqueGold.copy(alpha = 0.65f)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .drawWithCache {
                val w = size.width
                val cy = size.height * 0.5f
                val cx = w * 0.5f
                val cloudSpan = 26.dp.toPx().coerceAtMost(w * 0.24f)
                val strokePx = 1.dp.toPx()
                val hairlinePx = 0.65.dp.toPx()
                val leftEnd = cx - cloudSpan * 1.15f
                val rightStart = cx + cloudSpan * 1.15f

                val leftBrush = if (leftEnd > 0f) {
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, color.copy(alpha = 0.35f), color),
                        startX = 0f,
                        endX = leftEnd
                    )
                } else null

                val rightBrush = if (rightStart < w) {
                    Brush.horizontalGradient(
                        colors = listOf(color, color.copy(alpha = 0.35f), Color.Transparent),
                        startX = rightStart,
                        endX = w
                    )
                } else null

                val u = cloudSpan * 0.38f
                val cloudPath = Path().apply {
                    moveTo(cx - cloudSpan, cy)
                    cubicTo(
                        cx - cloudSpan * 0.72f, cy - u * 0.9f,
                        cx - cloudSpan * 0.35f, cy - u * 0.95f,
                        cx - cloudSpan * 0.28f, cy - u * 0.15f
                    )
                    cubicTo(
                        cx - cloudSpan * 0.18f, cy - u * 1.25f,
                        cx + cloudSpan * 0.18f, cy - u * 1.25f,
                        cx + cloudSpan * 0.28f, cy - u * 0.15f
                    )
                    cubicTo(
                        cx + cloudSpan * 0.35f, cy - u * 0.95f,
                        cx + cloudSpan * 0.72f, cy - u * 0.9f,
                        cx + cloudSpan, cy
                    )
                }
                val lowerCurlPath = Path().apply {
                    moveTo(cx - cloudSpan * 0.68f, cy + u * 0.22f)
                    cubicTo(
                        cx - cloudSpan * 0.42f, cy + u * 0.92f,
                        cx + cloudSpan * 0.42f, cy + u * 0.92f,
                        cx + cloudSpan * 0.68f, cy + u * 0.22f
                    )
                }
                val mainStroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val lowerStroke = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dotR = 1.6.dp.toPx()

                onDrawBehind {
                    leftBrush?.let {
                        drawLine(brush = it, start = Offset(0f, cy), end = Offset(leftEnd, cy), strokeWidth = hairlinePx)
                    }
                    rightBrush?.let {
                        drawLine(brush = it, start = Offset(rightStart, cy), end = Offset(w, cy), strokeWidth = hairlinePx)
                    }
                    drawPath(path = cloudPath, color = color, style = mainStroke)
                    drawPath(path = lowerCurlPath, color = color.copy(alpha = color.alpha * 0.75f), style = lowerStroke)
                    drawCircle(color = color, radius = dotR, center = Offset(cx, cy))
                }
            }
    )
}
