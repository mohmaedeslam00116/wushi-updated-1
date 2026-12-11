package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.Realm
import com.example.ui.animation.WuxiaMotion
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaDisplayFont
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Circular Qi gauge with cached paths/brushes, swirling inner particles tinted by the realm
 * (disabled cleanly when reducedMotion is enabled), and accessible progress readout.
 */
@Composable
fun CultivationOrb(
    realm: Realm,
    progressPercent: Int,
    qiCurrent: Int,
    qiPool: Int,
    isBreakthroughReady: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    showRealmGlyph: Boolean = true
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val aura = realm.auraColor()
    val clampedProgress = progressPercent.coerceIn(0, 100)
    val targetFill = (clampedProgress / 100f).coerceIn(0.08f, 1f)

    val animatedFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = WuxiaMotion.slowSpec(reducedMotion),
        label = "orb_fill"
    )

    val orbitAngle: Float
    val pulseGlow: Float
    if (reducedMotion) {
        orbitAngle = 0f
        pulseGlow = if (isBreakthroughReady) 0.85f else 0.35f
    } else {
        val inf = rememberInfiniteTransition(label = "cultivation_orb")
        val angle by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "orb_orbit"
        )
        val glow by inf.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "orb_glow"
        )
        orbitAngle = angle
        pulseGlow = glow
    }

    val sphereClip = remember { Path() }
    val orbDescription = remember(realm, clampedProgress, qiCurrent, qiPool, isBreakthroughReady, lang, arabicNumerals) {
        val pct = formatNumber(clampedProgress, arabicNumerals)
        val qiCur = formatNumber(qiCurrent, arabicNumerals)
        val qiMax = formatNumber(qiPool, arabicNumerals)
        when (lang) {
            AppLanguage.ARABIC -> "${realm.labelAr} · التقدم $pct٪ · التشي $qiCur/$qiMax"
            AppLanguage.ENGLISH -> "${realm.labelEn} · $pct% progress · Qi $qiCur/$qiMax"
            AppLanguage.CHINESE -> "${realm.labelZh} · 进度 $pct% · 真气 $qiCur/$qiMax"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) { contentDescription = orbDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val r = this.size.minDimension * 0.42f
                    val cx = center.x
                    val cy = center.y
                    sphereClip.reset()
                    sphereClip.addOval(Rect(cx - r, cy - r, cx + r, cy + r))

                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            AntiqueGold.copy(alpha = 0.42f),
                            aura.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = this.size.minDimension * 0.54f
                    )
                    val liquidBrush = Brush.verticalGradient(
                        colors = listOf(
                            aura.copy(alpha = 0.46f),
                            aura.copy(alpha = 0.78f)
                        ),
                        startY = cy - r,
                        endY = cy + r
                    )
                    val haloStroke = Stroke(width = 1.6.dp.toPx())
                    val ringStroke = Stroke(width = 0.8.dp.toPx())
                    val arcStroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)

                    onDrawBehind {
                        if (isBreakthroughReady) {
                            drawCircle(
                                brush = haloBrush,
                                radius = this.size.minDimension * 0.54f,
                                center = center,
                                alpha = pulseGlow
                            )
                            drawCircle(
                                color = AntiqueGold.copy(alpha = 0.78f * pulseGlow),
                                radius = r + 3.5.dp.toPx(),
                                center = center,
                                style = haloStroke
                            )
                        }

                        drawCircle(color = palette.elevated, radius = r, center = center)

                        clipPath(sphereClip) {
                            val fillTop = cy + r - (2f * r * animatedFill)
                            drawRect(
                                brush = liquidBrush,
                                topLeft = Offset(cx - r, fillTop),
                                size = androidx.compose.ui.geometry.Size(r * 2f, (cy + r - fillTop).coerceAtLeast(0f))
                            )

                            // Swirling particles disabled cleanly in reduced-motion mode
                            if (!reducedMotion) {
                                val particleCount = 7
                                for (i in 0 until particleCount) {
                                    val phase = (orbitAngle + i * (360f / particleCount)) * (PI / 180.0)
                                    val orbitR = r * (0.28f + (i % 3) * 0.21f)
                                    val px = cx + (cos(phase) * orbitR).toFloat()
                                    val py = cy + (sin(phase * 1.25) * orbitR * 0.78f).toFloat()
                                    val dotRadius = (1.3f + (i % 2) * 0.9f).dp.toPx()
                                    drawCircle(
                                        color = if (i % 2 == 0) Color.White.copy(alpha = 0.75f) else aura.copy(alpha = 0.95f),
                                        radius = dotRadius,
                                        center = Offset(px, py)
                                    )
                                }
                            }
                        }

                        drawCircle(
                            color = palette.hairline,
                            radius = r,
                            center = center,
                            style = ringStroke
                        )
                        drawArc(
                            color = if (isBreakthroughReady) AntiqueGold else aura,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedFill,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            style = arcStroke
                        )
                    }
                }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showRealmGlyph) {
                Text(
                    text = realm.labelZh.take(1).ifEmpty { "氣" },
                    fontFamily = WuxiaDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.26f).sp,
                    color = palette.textPrimary
                )
            }
            if (size >= 58.dp) {
                Text(
                    text = "${formatNumber(clampedProgress, arabicNumerals)}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.145f).sp,
                        lineHeight = (size.value * 0.16f).sp
                    ),
                    color = if (isBreakthroughReady) palette.accentGold else palette.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun CultivationOrbPreview() {
    val lang = LocalAppLanguage.current
    WuxiaPreviewBox {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CultivationOrb(
                realm = Realm.QI_ACCUMULATION,
                progressPercent = 65,
                qiCurrent = 82,
                qiPool = 120,
                isBreakthroughReady = false,
                size = 76.dp
            )
            CultivationOrb(
                realm = Realm.ORIGIN_PALACE,
                progressPercent = 100,
                qiCurrent = 260,
                qiPool = 260,
                isBreakthroughReady = true,
                size = 76.dp
            )
            Column {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "مقياس التشي الدوار"
                        AppLanguage.ENGLISH -> "Swirling Qi Gauge"
                        AppLanguage.CHINESE -> "旋气灵珠"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = WuxiaTheme.colors.accentGold
                )
                Text(
                    text = "Ready Halo · 100%",
                    style = MaterialTheme.typography.labelSmall,
                    color = WuxiaTheme.colors.textSecondary
                )
            }
        }
    }
}
