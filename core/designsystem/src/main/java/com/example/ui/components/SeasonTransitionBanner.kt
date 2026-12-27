package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.RegionId
import com.example.ui.animation.WuxiaMotion
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.sin

enum class WuxiaSeason(
    val sealZh: String,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val tintColor: Color,
    val particleColor: Color
) {
    SPRING(
        sealZh = "春",
        labelEn = "Spring Blossoms",
        labelAr = "ربيع الأزهار",
        labelZh = "春风拂柳",
        tintColor = Color(0xFF4BA67D),
        particleColor = Color(0xFFF3B8C8) // Peach petals
    ),
    SUMMER(
        sealZh = "夏",
        labelEn = "Summer Radiance",
        labelAr = "صيف السطوع",
        labelZh = "夏木阴阴",
        tintColor = Color(0xFFD4AF37),
        particleColor = Color(0xFFF7E28B) // Golden motes / fireflies
    ),
    AUTUMN(
        sealZh = "秋",
        labelEn = "Autumn Maple",
        labelAr = "خريف القيقب",
        labelZh = "秋叶辞枝",
        tintColor = Color(0xFFB34B26),
        particleColor = Color(0xFFD96B38) // Maple leaves
    ),
    WINTER(
        sealZh = "冬",
        labelEn = "Winter Snow",
        labelAr = "شتاء الثلج",
        labelZh = "冬雪寒梅",
        tintColor = Color(0xFF7DA8C4),
        particleColor = Color(0xFFEAF2F8) // Snowflakes
    );

    companion object {
        fun forAge(age: Int): WuxiaSeason = entries[age.coerceAtLeast(0) % entries.size]
    }
}

private data class ParticleSpec(
    val xFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val sizeDp: Float
)

/**
 * Full-width Year Transition Banner with horizontal calligraphic brush-wipe entrance
 * and falling petals / motes / autumn leaves / snow tailored to season and region.
 */
@Composable
fun SeasonTransitionBanner(
    visible: Boolean,
    age: Int,
    year: Int,
    region: RegionId,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val season = remember(age) { WuxiaSeason.forAge(age) }

    val wipeProgress = remember(age, visible) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(visible, age, reducedMotion) {
        if (visible && !reducedMotion) {
            wipeProgress.snapTo(0f)
            wipeProgress.animateTo(1f, tween(WuxiaMotion.InkSpreadMs))
        } else if (visible) {
            wipeProgress.snapTo(1f)
        }
    }

    val particleFlow = if (!reducedMotion && visible) {
        val inf = rememberInfiniteTransition(label = "season_particles")
        val f by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "particle_t"
        )
        f
    } else 0f

    val particles = remember {
        listOf(
            ParticleSpec(0.08f, 0.10f, 1.0f, 4.5f),
            ParticleSpec(0.18f, 0.55f, 1.2f, 3.8f),
            ParticleSpec(0.28f, 0.25f, 0.9f, 5.2f),
            ParticleSpec(0.39f, 0.80f, 1.1f, 4.0f),
            ParticleSpec(0.51f, 0.40f, 1.3f, 4.6f),
            ParticleSpec(0.62f, 0.65f, 0.95f, 5.0f),
            ParticleSpec(0.73f, 0.15f, 1.15f, 3.6f),
            ParticleSpec(0.84f, 0.50f, 1.05f, 4.8f),
            ParticleSpec(0.93f, 0.72f, 1.25f, 4.1f)
        )
    }

    val effectiveParticleColor = when (region) {
        RegionId.COLD_LANDS -> Color(0xFFEAF2F8)
        RegionId.DESERTS -> if (season != WuxiaSeason.WINTER) Color(0xFFE6BE6A) else season.particleColor
        // Phase 3 regions: green pollen, grey ash, pale jade sea-spray.
        RegionId.VERDANT_BASIN -> Color(0xFF8FD694)
        RegionId.ASHEN_WASTES -> Color(0xFFB8B2A7)
        RegionId.JADE_ARCHIPELAGO -> Color(0xFF9ADBC8)
        RegionId.IMMORTAL_SKY_DOMINION -> Color(0xFFFFD166)
        RegionId.ABYSSAL_DEMON_SEA -> Color(0xFFE63946)
        RegionId.EASTERN_SPIRIT_CONTINENT, RegionId.HEAVENLY_SOUTH_EXPANSE -> Color(0xFF4BA67D)
        else -> season.particleColor
    }
    val petalPath = remember { Path() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(WuxiaMotion.fastSpec(reducedMotion)) + expandVertically(WuxiaMotion.normalSpec(reducedMotion)),
        exit = fadeOut(WuxiaMotion.normalSpec(reducedMotion)) + shrinkVertically(WuxiaMotion.normalSpec(reducedMotion)),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .semantics(mergeDescendants = true) { },
            color = palette.elevated,
            shadowElevation = 0.dp,
            border = BorderStroke(0.6.dp, season.tintColor.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val washColors = listOf(
                                season.tintColor.copy(alpha = 0.24f),
                                season.tintColor.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                            val wipeBrush = Brush.horizontalGradient(
                                colors = if (isRtl) washColors.reversed() else washColors,
                                startX = 0f,
                                endX = w.coerceAtLeast(1f)
                            )

                            onDrawBehind {
                                val progress = wipeProgress.value.coerceIn(0f, 1f)
                                val wipeW = w * progress
                                val clipLeft = if (isRtl) (w - wipeW) else 0f
                                val clipRight = if (isRtl) w else wipeW
                                clipRect(left = clipLeft, top = 0f, right = clipRight, bottom = h) {
                                    drawRect(brush = wipeBrush, topLeft = Offset.Zero, size = Size(w, h))
                                }

                                // Falling petals / leaves / snow / desert sand motes (disabled under reducedMotion)
                                if (!reducedMotion) {
                                    particles.forEachIndexed { idx, p ->
                                        val t = (particleFlow * p.speed + p.phaseOffset) % 1f
                                        val py = t * (h + 14f) - 7f
                                        val drift = sin((t * 6.28f + idx).toDouble()).toFloat() * 9.dp.toPx()
                                        val px = (w * p.xFraction + drift).coerceIn(4f, w - 4f)
                                        val alpha = ((1f - t * 0.45f) * progress).coerceIn(0f, 1f)
                                        val pSizePx = p.sizeDp.dp.toPx()

                                        when {
                                            region == RegionId.COLD_LANDS || season == WuxiaSeason.WINTER -> {
                                                drawCircle(
                                                    color = effectiveParticleColor.copy(alpha = alpha * 0.88f),
                                                    radius = pSizePx * 0.55f,
                                                    center = Offset(px, py)
                                                )
                                            }
                                            season == WuxiaSeason.SPRING || season == WuxiaSeason.AUTUMN -> {
                                                rotate(degrees = (t * 220f + idx * 35f), pivot = Offset(px, py)) {
                                                    petalPath.reset()
                                                    petalPath.moveTo(px, py - pSizePx)
                                                    petalPath.quadraticTo(px + pSizePx * 0.9f, py, px, py + pSizePx)
                                                    petalPath.quadraticTo(px - pSizePx * 0.9f, py, px, py - pSizePx)
                                                    petalPath.close()
                                                    drawPath(
                                                        petalPath,
                                                        color = effectiveParticleColor.copy(alpha = alpha * 0.85f)
                                                    )
                                                }
                                            }
                                            else -> {
                                                drawCircle(
                                                    color = effectiveParticleColor.copy(alpha = alpha * 0.75f),
                                                    radius = pSizePx * 0.5f,
                                                    center = Offset(px, py)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SealStamp(text = season.sealZh, size = 34.dp, rotationDeg = -6f)
                    Column(modifier = Modifier.weight(1f)) {
                        val seasonLabel = when (lang) {
                            AppLanguage.ARABIC -> season.labelAr
                            AppLanguage.ENGLISH -> season.labelEn
                            AppLanguage.CHINESE -> season.labelZh
                        }
                        val regionLabel = when (lang) {
                            AppLanguage.ARABIC -> region.labelAr
                            AppLanguage.ENGLISH -> region.labelEn
                            AppLanguage.CHINESE -> region.labelZh
                        }
                        Text(
                            text = seasonLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatNumber(year, arabicNumerals)} · ${formatNumber(age, arabicNumerals)}岁 · $regionLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold
                        )
                    }
                }
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun SeasonTransitionBannerPreview() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SeasonTransitionBanner(
                visible = true,
                age = 20,
                year = 1140,
                region = RegionId.FORESTS
            )
            SeasonTransitionBanner(
                visible = true,
                age = 22,
                year = 1142,
                region = RegionId.MOUNTAINS
            )
        }
    }
}
