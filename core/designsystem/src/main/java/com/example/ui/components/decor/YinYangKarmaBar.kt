package com.example.ui.components.decor

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.ui.animation.WuxiaMotion
import com.example.ui.theme.KarmaDark
import com.example.ui.theme.KarmaLight
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.abs

/**
 * Dual-tone Yin-Yang split bar radiating from the center (-100..+100).
 * Positive karma extends ivory-white (#F2EDE0) toward the leading-end side from center;
 * negative karma extends shadow-obsidian (#1B1917) toward the trailing/opposite side from center.
 */
@Composable
fun YinYangKarmaBar(
    karma: Int,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val palette = WuxiaTheme.colors
    val clamped = karma.coerceIn(-100, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = WuxiaMotion.normalSpec(reducedMotion),
        label = "yin_yang_karma"
    )

    val alignmentTitle = when {
        clamped >= 25 -> when (lang) {
            AppLanguage.ARABIC -> "بار / مستقيم"
            AppLanguage.ENGLISH -> "Righteous Yang"
            AppLanguage.CHINESE -> "正道阳善"
        }
        clamped <= -25 -> when (lang) {
            AppLanguage.ARABIC -> "ظلام / شيطاني"
            AppLanguage.ENGLISH -> "Shadow Yin"
            AppLanguage.CHINESE -> "魔道阴煞"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "متوازن"
            AppLanguage.ENGLISH -> "Balanced"
            AppLanguage.CHINESE -> "阴阳平衡"
        }
    }

    val karmaLabel = stringResource(R.string.stat_karma)
    val formattedValue = "${if (clamped > 0) "+" else ""}${formatNumber(clamped, arabicNumerals)}"
    val karmaA11y = "$karmaLabel: $alignmentTitle, $formattedValue"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = karmaA11y
            }
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$karmaLabel · $alignmentTitle",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = formattedValue,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (clamped >= 0) palette.textPrimary else palette.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        val trackColor = palette.elevated
        val hairlineColor = palette.hairline
        val yinBorderColor = if (palette.isDark) KarmaLight.copy(alpha = 0.45f) else KarmaDark.copy(alpha = 0.55f)
        val goldColor = palette.accentGold

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val barH = 8.dp.toPx()
                    val top = (h - barH) * 0.5f
                    val cx = w * 0.5f
                    val trackTopLeft = Offset(0f, top)
                    val trackSize = Size(w, barH)
                    val radius = CornerRadius(barH * 0.5f, barH * 0.5f)
                    val fillRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val trackStroke = Stroke(width = 0.5.dp.toPx())
                    val yinStroke = Stroke(width = 0.75.dp.toPx())
                    val emblemRadius = 5.5.dp.toPx()
                    val centerOffset = Offset(cx, h * 0.5f)
                    val arcTopLeft = Offset(cx - emblemRadius, h * 0.5f - emblemRadius)
                    val arcSize = Size(emblemRadius * 2f, emblemRadius * 2f)
                    val emblemStroke = Stroke(width = 0.9.dp.toPx())

                    onDrawBehind {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = trackTopLeft,
                            size = trackSize,
                            cornerRadius = radius
                        )
                        drawRoundRect(
                            color = hairlineColor,
                            topLeft = trackTopLeft,
                            size = trackSize,
                            cornerRadius = radius,
                            style = trackStroke
                        )

                        val magnitude = abs(animatedFraction).coerceIn(0f, 1f)
                        val fillWidth = (w * 0.5f) * magnitude
                        val extendsRight = if (isRtl) animatedFraction < 0f else animatedFraction >= 0f
                        if (fillWidth > 0.5f) {
                            val leftX = if (extendsRight) cx else cx - fillWidth
                            val fillTopLeft = Offset(leftX, top)
                            val fillSize = Size(fillWidth, barH)
                            if (animatedFraction >= 0f) {
                                drawRoundRect(
                                    color = KarmaLight,
                                    topLeft = fillTopLeft,
                                    size = fillSize,
                                    cornerRadius = fillRadius
                                )
                                if (!palette.isDark) {
                                    drawRoundRect(
                                        color = hairlineColor,
                                        topLeft = fillTopLeft,
                                        size = fillSize,
                                        cornerRadius = fillRadius,
                                        style = trackStroke
                                    )
                                }
                            } else {
                                drawRoundRect(
                                    color = KarmaDark,
                                    topLeft = fillTopLeft,
                                    size = fillSize,
                                    cornerRadius = fillRadius
                                )
                                drawRoundRect(
                                    color = yinBorderColor,
                                    topLeft = fillTopLeft,
                                    size = fillSize,
                                    cornerRadius = fillRadius,
                                    style = yinStroke
                                )
                            }
                        }

                        // Center Taiji divider marker (mirrored in RTL)
                        drawCircle(
                            color = KarmaDark,
                            radius = emblemRadius,
                            center = centerOffset
                        )
                        drawArc(
                            color = KarmaLight,
                            startAngle = if (isRtl) 90f else -90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = arcTopLeft,
                            size = arcSize
                        )
                        drawCircle(
                            color = goldColor,
                            radius = emblemRadius,
                            center = centerOffset,
                            style = emblemStroke
                        )
                    }
                }
        )
    }
}
