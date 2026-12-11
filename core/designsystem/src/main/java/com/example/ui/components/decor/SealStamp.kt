package com.example.ui.components.decor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicCairoFont
import com.example.ui.theme.CinnabarGradientBrush
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaDisplayFont

/**
 * Carved square imperial cinnabar seal stamp with slight rotation and inner etched frame.
 */
@Composable
fun SealStamp(
    text: String,
    modifier: Modifier = Modifier,
    rotationDeg: Float = -6f,
    size: Dp = 36.dp,
    carvedTextColor: Color = RicePaper
) {
    val isArabicText = text.any { it in '\u0600'..'\u06FF' }
    val fontFamily = if (isArabicText) ArabicCairoFont else WuxiaDisplayFont
    val fontSizeSp = (size.value * (if (text.length <= 1) 0.50f else 0.34f)).sp

    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) { }
            .graphicsLayer { rotationZ = rotationDeg },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val outerCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    val inset = 2.5.dp.toPx()
                    val innerTopLeft = Offset(inset, inset)
                    val innerSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                    val innerCorner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    val innerStroke = Stroke(width = 0.9.dp.toPx())
                    val frameColor = carvedTextColor.copy(alpha = 0.72f)
                    onDrawBehind {
                        drawRoundRect(brush = CinnabarGradientBrush, cornerRadius = outerCorner)
                        drawRoundRect(
                            color = frameColor,
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke
                        )
                    }
                }
        )
        Text(
            text = text,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp,
            lineHeight = fontSizeSp,
            color = carvedTextColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
