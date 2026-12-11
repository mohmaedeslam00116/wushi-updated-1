package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.rememberAnimatedInt
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.SmartsAmber
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * StatBar v2: tapered calligraphic brush-stroke gauge with animated fill & count-up,
 * RTL-aware rising/fading floating delta indicator, low-stat (<20%) pulse,
 * zero draw-scope allocations, and tap-to-toggle tooltip explaining the attribute.
 */
@Composable
fun StatBar(
    label: String,
    value: Int,
    color: Color,
    icon: ImageVector,
    maxValue: Int = 100,
    modifier: Modifier = Modifier,
    tooltipText: String? = null,
    previewDelta: Int? = null,
    compact: Boolean = false
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val arabicNumerals = LocalArabicNumerals.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val feedback = rememberWuxiaFeedback()
    val targetFraction = (value.toFloat() / maxValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val isLow = targetFraction < 0.20f

    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = WuxiaMotion.normalSpec(reducedMotion),
        label = "stat_bar_v2_$label"
    )
    val animatedDisplayValue by rememberAnimatedInt(value)

    var prevValue by remember { mutableIntStateOf(value) }
    var activeDelta by remember { mutableStateOf(previewDelta) }
    val deltaRise = remember { Animatable(0f) }
    val deltaAlpha = remember { Animatable(if (previewDelta != null) 1f else 0f) }
    var showTooltip by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        val diff = value - prevValue
        if (diff != 0) {
            prevValue = value
            activeDelta = diff
            if (diff > 0) feedback.statUp() else feedback.statDown()
            if (reducedMotion) {
                deltaAlpha.snapTo(1f)
                delay(700L)
                deltaAlpha.snapTo(0f)
                activeDelta = null
            } else {
                deltaRise.snapTo(0f)
                deltaAlpha.snapTo(1f)
                launch {
                    deltaRise.animateTo(-22f, tween(WuxiaMotion.SlowMs + 200))
                }
                delay(180L)
                deltaAlpha.animateTo(0f, tween(WuxiaMotion.SlowMs))
                activeDelta = null
            }
        }
    }

    val lowPulseAlpha = if (isLow && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "low_stat_pulse_$label")
        val a by inf.animateFloat(
            initialValue = 0.48f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "low_pulse_alpha"
        )
        a
    } else 1f

    val valueTextColor by animateColorAsState(
        targetValue = when {
            activeDelta != null && activeDelta!! > 0 -> semantic.positive
            activeDelta != null && activeDelta!! < 0 -> palette.dangerText
            isLow -> palette.dangerText
            else -> color
        },
        animationSpec = WuxiaMotion.fastSpec(reducedMotion),
        label = "stat_v2_color_$label"
    )

    val resolvedTooltip = tooltipText ?: defaultStatTooltip(label, lang, arabicNumerals)
    val interactionSource = remember { MutableInteractionSource() }
    val trackPath = remember { Path() }
    val fillPath = remember { Path() }
    val barBaseColor = if (isLow) palette.dangerText else color
    val accessibleDesc = "$label: ${formatNumber(value, arabicNumerals)} / ${formatNumber(maxValue, arabicNumerals)}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = accessibleDesc }
            .wuxiaPressFeedback(interactionSource = interactionSource, pressedScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                feedback.tapTick()
                showTooltip = !showTooltip
            }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isLow) palette.dangerText else color,
                        modifier = Modifier
                            .size(if (compact) 13.dp else 15.dp)
                            .alpha(lowPulseAlpha)
                    )
                    Spacer(modifier = Modifier.width(if (compact) 3.dp else 5.dp))
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                }

                Text(
                    text = formatNumber(animatedDisplayValue, arabicNumerals),
                    style = ornamentalNumeralStyle(lang == AppLanguage.ARABIC, palette).copy(
                        fontSize = if (compact) MaterialTheme.typography.labelSmall.fontSize else MaterialTheme.typography.labelLarge.fontSize,
                        color = valueTextColor
                    )
                )
            }

            // Floating rising/fading delta badge (RTL-aware X offset)
            activeDelta?.let { delta ->
                if (delta != 0 && deltaAlpha.value > 0.01f) {
                    val sign = if (delta > 0) "+" else ""
                    Text(
                        text = "$sign${formatNumber(delta, arabicNumerals)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (delta > 0) semantic.positive else palette.dangerText,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(if (isRtl) 16 else -16, deltaRise.value.roundToInt() - 10) }
                            .alpha(deltaAlpha.value)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))

        // Tapered Brush-Stroke Track & Fill (zero draw allocations)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 8.dp else 11.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    buildTaperedBrushPath(trackPath, w = w, h = h, fillFraction = 1f)
                    val barBrush = Brush.horizontalGradient(
                        colors = listOf(barBaseColor.copy(alpha = 0.72f), barBaseColor),
                        startX = 0f,
                        endX = w.coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawPath(path = trackPath, color = palette.elevated)
                        if (animatedFraction > 0.01f) {
                            buildTaperedBrushPath(fillPath, w = w, h = h, fillFraction = animatedFraction)
                            drawPath(
                                path = fillPath,
                                brush = barBrush,
                                alpha = lowPulseAlpha
                            )
                        }
                    }
                }
        )

        AnimatedVisibility(
            visible = showTooltip,
            enter = fadeIn(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs)) +
                expandVertically(WuxiaMotion.fastSpec(reducedMotion)),
            exit = fadeOut(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs)) +
                shrinkVertically(WuxiaMotion.fastSpec(reducedMotion))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(8.dp),
                color = palette.elevated,
                shadowElevation = 0.dp,
                border = BorderStroke(0.5.dp, palette.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = resolvedTooltip,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

private fun buildTaperedBrushPath(path: Path, w: Float, h: Float, fillFraction: Float) {
    path.reset()
    val span = (w * fillFraction).coerceIn(4f, w.coerceAtLeast(4f))
    val cy = h * 0.5f
    val maxHalf = h * 0.44f
    val tipHalf = h * 0.14f
    path.apply {
        moveTo(0f, cy)
        quadraticTo(span * 0.06f, cy - maxHalf, span * 0.18f, cy - maxHalf * 0.92f)
        cubicTo(
            span * 0.48f, cy - maxHalf * 1.05f,
            span * 0.78f, cy - maxHalf * 0.86f,
            span, cy - tipHalf
        )
        lineTo(span, cy + tipHalf)
        cubicTo(
            span * 0.78f, cy + maxHalf * 0.86f,
            span * 0.48f, cy + maxHalf * 1.02f,
            span * 0.18f, cy + maxHalf * 0.92f
        )
        quadraticTo(span * 0.06f, cy + maxHalf, 0f, cy)
        close()
    }
}

private fun defaultStatTooltip(label: String, lang: AppLanguage, arabicNumerals: Boolean): String {
    val key = label.lowercase()
    return when {
        key.contains("qi") || key.contains("تشي") || key.contains("真气") -> when (lang) {
            AppLanguage.ARABIC -> "طاقة التشي الداخلية؛ تغذي التقنيات القتالية والاختراق الروحي."
            AppLanguage.ENGLISH -> "Internal Qi reserve; fuels martial techniques and realm breakthroughs."
            AppLanguage.CHINESE -> "体内真气储备，用于施展武学与突破境界。"
        }
        key.contains("health") || key.contains("صح") || key.contains("体魄") || key.contains("生命") -> {
            val pct = formatNumber(20, arabicNumerals)
            when (lang) {
                AppLanguage.ARABIC -> "الحيوية الجسدية؛ انخفاضها دون $pct٪ ينذر بالخطر الشديد."
                AppLanguage.ENGLISH -> "Physical vitality; dropping below 20% signals grave danger."
                AppLanguage.CHINESE -> "气血与体魄强度，低于20%时极度危险。"
            }
        }
        key.contains("smart") || key.contains("ذكاء") || key.contains("悟") || key.contains("智") -> when (lang) {
            AppLanguage.ARABIC -> "الفطنة والإدراك؛ يسرّع تعلم الفنون وفهم التشي."
            AppLanguage.ENGLISH -> "Intellect and comprehension; speeds technique mastery and study."
            AppLanguage.CHINESE -> "悟性与才智，提升武学领悟与研习速度。"
        }
        key.contains("look") || key.contains("مظهر") || key.contains("容") -> when (lang) {
            AppLanguage.ARABIC -> "الهيبة والمظهر؛ يعزز الانطباع الأول والعلاقات."
            AppLanguage.ENGLISH -> "Poise and appearance; improves first impressions and romance."
            AppLanguage.CHINESE -> "仪态与容貌，影响社交好感与情缘。"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "سمة أساسية تؤثر على مسارك في عالم الجيانغهو."
            AppLanguage.ENGLISH -> "Core martial attribute shaping your path across the Jianghu."
            AppLanguage.CHINESE -> "影响江湖历练与命运走向的核心属性。"
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun StatBarV2Preview() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBar(
                label = "Qi",
                value = 74,
                color = QiJadeCyan,
                icon = Icons.Default.Bolt,
                previewDelta = 8
            )
            StatBar(
                label = "Health",
                value = 16,
                color = HealthCinnabar,
                icon = Icons.Default.Favorite,
                previewDelta = -12
            )
            StatBar(
                label = "Smarts",
                value = 58,
                color = SmartsAmber,
                icon = Icons.Default.Info
            )
        }
    }
}
