package com.example.ui.components.decor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WuxiaTheme

/**
 * Draws four gilded imperial key-fret L-brackets on the corners of an important card.
 */
@Composable
fun CornerOrnament(
    modifier: Modifier = Modifier,
    color: Color = WuxiaTheme.colors.accentGold.copy(alpha = 0.75f),
    bracketSize: Dp = 14.dp,
    inset: Dp = 6.dp,
    strokeWidth: Dp = 1.2.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .matchParentSize()
                .clearAndSetSemantics { }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val ins = inset.toPx()
                    val len = bracketSize.toPx().coerceAtMost(minOf(w, h) * 0.3f)
                    val notch = len * 0.34f
                    val stroke = Stroke(
                        width = strokeWidth.toPx(),
                        cap = StrokeCap.Square,
                        join = StrokeJoin.Miter
                    )
                    val dotRadius = 1.1.dp.toPx()

                    val combinedPath = Path().apply {
                        // Top-Left bracket + inner key-fret step
                        moveTo(ins, ins + len)
                        lineTo(ins, ins)
                        lineTo(ins + len, ins)
                        moveTo(ins + notch, ins + notch * 1.4f)
                        lineTo(ins + notch, ins + notch)
                        lineTo(ins + notch * 1.4f, ins + notch)

                        // Top-Right bracket
                        moveTo(w - ins - len, ins)
                        lineTo(w - ins, ins)
                        lineTo(w - ins, ins + len)
                        moveTo(w - ins - notch * 1.4f, ins + notch)
                        lineTo(w - ins - notch, ins + notch)
                        lineTo(w - ins - notch, ins + notch * 1.4f)

                        // Bottom-Left bracket
                        moveTo(ins, h - ins - len)
                        lineTo(ins, h - ins)
                        lineTo(ins + len, h - ins)
                        moveTo(ins + notch, h - ins - notch * 1.4f)
                        lineTo(ins + notch, h - ins - notch)
                        lineTo(ins + notch * 1.4f, h - ins - notch)

                        // Bottom-Right bracket
                        moveTo(w - ins - len, h - ins)
                        lineTo(w - ins, h - ins)
                        lineTo(w - ins, h - ins - len)
                        moveTo(w - ins - notch * 1.4f, h - ins - notch)
                        lineTo(w - ins - notch, h - ins - notch)
                        lineTo(w - ins - notch, h - ins - notch * 1.4f)
                    }
                    val tl = Offset(ins, ins)
                    val tr = Offset(w - ins, ins)
                    val bl = Offset(ins, h - ins)
                    val br = Offset(w - ins, h - ins)

                    onDrawBehind {
                        drawPath(path = combinedPath, color = color, style = stroke)
                        drawCircle(color = color, radius = dotRadius, center = tl)
                        drawCircle(color = color, radius = dotRadius, center = tr)
                        drawCircle(color = color, radius = dotRadius, center = bl)
                        drawCircle(color = color, radius = dotRadius, center = br)
                    }
                }
        )
    }
}
