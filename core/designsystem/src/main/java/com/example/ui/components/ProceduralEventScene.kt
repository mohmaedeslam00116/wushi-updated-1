package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.data.model.RegionId
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.InkBase
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.SmartsAmber
import com.example.ui.theme.WuxiaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SceneKind {
    MOUNTAIN,
    BAMBOO,
    CITY,
    DESERT,
    SEA,
    CELESTIAL,
    VOID
}

fun resolveEventSceneKind(category: String, region: RegionId): SceneKind {
    val cat = category.lowercase()
    return when {
        region == RegionId.IMMORTAL_SKY_DOMINION || region == RegionId.EASTERN_SPIRIT_CONTINENT || region == RegionId.HEAVENLY_SOUTH_EXPANSE -> SceneKind.CELESTIAL
        region == RegionId.ABYSSAL_DEMON_SEA || region == RegionId.COASTS ||
            region == RegionId.JADE_ARCHIPELAGO -> SceneKind.SEA
        region == RegionId.DESERTS || region == RegionId.ASHEN_WASTES -> SceneKind.DESERT
        region == RegionId.FORESTS || region == RegionId.VERDANT_BASIN ||
            "social" in cat || "romance" in cat || "family" in cat -> SceneKind.BAMBOO
        region == RegionId.MOUNTAINS || region == RegionId.COLD_LANDS || "cultiv" in cat || "spirit" in cat -> SceneKind.MOUNTAIN
        else -> SceneKind.CITY
    }
}

fun eventCategoryTint(category: String): Color {
    val cat = category.lowercase()
    return when {
        "cultiv" in cat || "spirit" in cat || "alchemy" in cat -> QiJadeCyan
        "combat" in cat || "crime" in cat || "danger" in cat -> HealthCinnabar
        "family" in cat || "romance" in cat || "social" in cat -> LooksPlum
        "wealth" in cat || "career" in cat -> SmartsAmber
        else -> AntiqueGold
    }
}

/**
 * Pure Compose Canvas procedural Xianxia cultivation & Wuxia landscape illustration.
 */
@Composable
fun ProceduralEventScene(
    category: String,
    region: RegionId,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val sceneKind = resolveEventSceneKind(category, region)
    val tint = eventCategoryTint(category)
    val snowy = region == RegionId.COLD_LANDS
    val catLower = category.lowercase()
    val isCultivationMotif = "cultiv" in catLower || "spirit" in catLower || "alchemy" in catLower || "breakthrough" in catLower
    val isCombatMotif = "combat" in catLower || "crime" in catLower || "danger" in catLower

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(136.dp)
            .clearAndSetSemantics {},
        shape = RoundedCornerShape(12.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.50f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val skyBrush = Brush.verticalGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.24f),
                            palette.surface.copy(alpha = 0.92f),
                            InkBase.copy(alpha = 0.55f)
                        )
                    )
                    val moonCenter = Offset(w * 0.78f, h * 0.28f)
                    val moonGlowBrush = Brush.radialGradient(
                        colors = listOf(AntiqueGold.copy(alpha = 0.50f), Color.Transparent),
                        center = moonCenter,
                        radius = (h * 0.42f).coerceAtLeast(1f)
                    )

                    val mountainBack = if (sceneKind == SceneKind.MOUNTAIN || sceneKind == SceneKind.CELESTIAL || sceneKind == SceneKind.VOID) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.62f)
                            lineTo(w * 0.18f, h * 0.28f)
                            lineTo(w * 0.36f, h * 0.56f)
                            lineTo(w * 0.56f, h * 0.20f)
                            lineTo(w * 0.78f, h * 0.54f)
                            lineTo(w, h * 0.34f)
                            lineTo(w, h)
                            close()
                        }
                    } else null

                    val mountainFront = if (sceneKind == SceneKind.MOUNTAIN || sceneKind == SceneKind.CELESTIAL || sceneKind == SceneKind.VOID) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.76f)
                            lineTo(w * 0.26f, h * 0.48f)
                            lineTo(w * 0.48f, h * 0.75f)
                            lineTo(w * 0.72f, h * 0.44f)
                            lineTo(w, h * 0.72f)
                            lineTo(w, h)
                            close()
                        }
                    } else null

                    val seaWaves = if (sceneKind == SceneKind.SEA) {
                        (0..2).map { row ->
                            val yBase = h * (0.58f + row * 0.14f)
                            Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, yBase)
                                quadraticTo(w * 0.25f, yBase - 12.dp.toPx(), w * 0.50f, yBase)
                                quadraticTo(w * 0.75f, yBase + 12.dp.toPx(), w, yBase - 4.dp.toPx())
                                lineTo(w, h)
                                close()
                            }
                        }
                    } else emptyList()

                    val bambooLeaves = if (sceneKind == SceneKind.BAMBOO) {
                        val stalks = listOf(0.14f, 0.26f, 0.42f, 0.68f, 0.85f)
                        Path().apply {
                            stalks.forEachIndexed { idx, xFrac ->
                                val x = w * xFrac
                                val lean = if (idx % 2 == 0) 8f else -6f
                                for (seg in 1..3) {
                                    val sy = h * (seg * 0.25f)
                                    val sx = x + lean * (1f - seg * 0.25f)
                                    moveTo(sx, sy)
                                    quadraticTo(sx + 18.dp.toPx(), sy - 10.dp.toPx(), sx + 24.dp.toPx(), sy + 2.dp.toPx())
                                    quadraticTo(sx + 12.dp.toPx(), sy + 3.dp.toPx(), sx, sy)
                                }
                            }
                        }
                    } else null

                    val desertBack = if (sceneKind == SceneKind.DESERT) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.60f)
                            quadraticTo(w * 0.28f, h * 0.36f, w * 0.56f, h * 0.58f)
                            quadraticTo(w * 0.82f, h * 0.72f, w, h * 0.46f)
                            lineTo(w, h)
                            close()
                        }
                    } else null

                    val desertFront = if (sceneKind == SceneKind.DESERT) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.75f)
                            quadraticTo(w * 0.35f, h * 0.86f, w * 0.65f, h * 0.62f)
                            quadraticTo(w * 0.85f, h * 0.50f, w, h * 0.68f)
                            lineTo(w, h)
                            close()
                        }
                    } else null

                    val cityRoofs = if (sceneKind == SceneKind.CITY) {
                        val px = w * 0.36f
                        (0..2).map { tier ->
                            val ty = h * (0.68f - tier * 0.16f)
                            val halfW = (52f - tier * 12f).dp.toPx()
                            Path().apply {
                                moveTo(px - halfW * 1.15f, ty - 4.dp.toPx())
                                quadraticTo(px - halfW * 0.4f, ty + 4.dp.toPx(), px, ty - 10.dp.toPx())
                                quadraticTo(px + halfW * 0.4f, ty + 4.dp.toPx(), px + halfW * 1.15f, ty - 4.dp.toPx())
                                lineTo(px + halfW * 0.75f, ty + 8.dp.toPx())
                                lineTo(px - halfW * 0.75f, ty + 8.dp.toPx())
                                close()
                            }
                        }
                    } else emptyList()

                    // Xianxia Cultivation Motif Paths (Dantian Spirit Lotus + Flying Spirit Swords + Astral Ring)
                    val lotusCenter = Offset(w * 0.28f, h * 0.64f)
                    val lotusRadius = h * 0.24f
                    val lotusGlow = Brush.radialGradient(
                        colors = listOf(QiJadeCyan.copy(alpha = 0.42f), AntiqueGold.copy(alpha = 0.16f), Color.Transparent),
                        center = lotusCenter,
                        radius = (lotusRadius * 2.1f).coerceAtLeast(1f)
                    )
                    val lotusPetals = (-2..2).map { pIdx ->
                        val angle = (-PI / 2.0) + pIdx * 0.42
                        val tipX = lotusCenter.x + (lotusRadius * cos(angle)).toFloat()
                        val tipY = lotusCenter.y + (lotusRadius * sin(angle)).toFloat()
                        Path().apply {
                            moveTo(lotusCenter.x, lotusCenter.y + 4.dp.toPx())
                            quadraticTo(
                                (lotusCenter.x + tipX) * 0.5f - 8.dp.toPx(),
                                (lotusCenter.y + tipY) * 0.5f - 4.dp.toPx(),
                                tipX,
                                tipY
                            )
                            quadraticTo(
                                (lotusCenter.x + tipX) * 0.5f + 8.dp.toPx(),
                                (lotusCenter.y + tipY) * 0.5f + 4.dp.toPx(),
                                lotusCenter.x,
                                lotusCenter.y + 4.dp.toPx()
                            )
                            close()
                        }
                    }

                    val flyingSwords = listOf(
                        Offset(w * 0.48f, h * 0.34f),
                        Offset(w * 0.57f, h * 0.25f),
                        Offset(w * 0.64f, h * 0.42f)
                    )

                    val ringStroke = Stroke(0.9.dp.toPx())
                    val cityRoofStroke = Stroke(0.8.dp.toPx())

                    onDrawBehind {
                        drawRect(brush = skyBrush)
                        drawCircle(
                            brush = moonGlowBrush,
                            radius = h * 0.38f,
                            center = moonCenter
                        )
                        drawCircle(
                            color = palette.textPrimary.copy(alpha = 0.85f),
                            radius = h * 0.11f,
                            center = moonCenter
                        )
                        // Astral cultivation array rings around celestial moon/sun
                        drawCircle(
                            color = AntiqueGold.copy(alpha = 0.30f),
                            radius = h * 0.19f,
                            center = moonCenter,
                            style = ringStroke
                        )
                        for (starIdx in 0..7) {
                            val a = starIdx * (PI / 4.0)
                            val sx = moonCenter.x + (h * 0.23f * cos(a)).toFloat()
                            val sy = moonCenter.y + (h * 0.23f * sin(a)).toFloat()
                            drawCircle(
                                color = AntiqueGold.copy(alpha = 0.55f),
                                radius = 1.6.dp.toPx(),
                                center = Offset(sx, sy)
                            )
                        }

                        when (sceneKind) {
                            SceneKind.MOUNTAIN, SceneKind.CELESTIAL, SceneKind.VOID -> {
                                val backTint = if (sceneKind == SceneKind.VOID) LooksPlum.copy(alpha = 0.36f) else InkBase.copy(alpha = 0.42f)
                                val frontTint = if (sceneKind == SceneKind.CELESTIAL) Color(0xFF1F3A4D).copy(alpha = 0.80f) else InkBase.copy(alpha = 0.78f)
                                mountainBack?.let { drawPath(it, color = backTint) }
                                mountainFront?.let { drawPath(it, color = frontTint) }
                                if (snowy) {
                                    drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.52f, h * 0.28f), Offset(w * 0.56f, h * 0.20f), 2.dp.toPx())
                                    drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.56f, h * 0.20f), Offset(w * 0.61f, h * 0.28f), 2.dp.toPx())
                                }
                                // Floating immortal mist band
                                drawLine(
                                    color = tint.copy(alpha = 0.34f),
                                    start = Offset(w * 0.10f, h * 0.66f),
                                    end = Offset(w * 0.78f, h * 0.66f),
                                    strokeWidth = 6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            SceneKind.SEA -> {
                                seaWaves.forEachIndexed { idx, wavePath ->
                                    drawPath(
                                        wavePath,
                                        color = if (idx % 2 == 0) QiJadeCyan.copy(alpha = 0.24f) else InkBase.copy(alpha = 0.65f)
                                    )
                                }
                            }
                            SceneKind.BAMBOO -> {
                                val stalks = listOf(0.14f, 0.26f, 0.42f, 0.68f, 0.85f)
                                stalks.forEachIndexed { idx, xFrac ->
                                    val x = w * xFrac
                                    val lean = if (idx % 2 == 0) 8f else -6f
                                    drawLine(
                                        color = tint.copy(alpha = 0.42f + (idx % 2) * 0.18f),
                                        start = Offset(x, h),
                                        end = Offset(x + lean, 0f),
                                        strokeWidth = (3.5f + idx % 2).dp.toPx()
                                    )
                                    for (seg in 1..3) {
                                        val sy = h * (seg * 0.25f)
                                        val sx = x + lean * (1f - seg * 0.25f)
                                        drawLine(InkBase.copy(alpha = 0.55f), Offset(sx - 4f, sy), Offset(sx + 4f, sy), 1.4.dp.toPx())
                                    }
                                }
                                bambooLeaves?.let { drawPath(it, color = tint.copy(alpha = 0.55f)) }
                            }
                            SceneKind.DESERT -> {
                                desertBack?.let { drawPath(it, color = SmartsAmber.copy(alpha = 0.28f)) }
                                desertFront?.let { drawPath(it, color = InkBase.copy(alpha = 0.75f)) }
                                drawLine(tint.copy(alpha = 0.45f), Offset(0f, h * 0.62f), Offset(w * 0.55f, h * 0.58f), 1.2.dp.toPx())
                            }
                            SceneKind.CITY -> {
                                drawRect(
                                    color = InkBase.copy(alpha = 0.72f),
                                    topLeft = Offset(0f, h * 0.72f),
                                    size = Size(w, h * 0.28f)
                                )
                                val px = w * 0.36f
                                cityRoofs.forEach { roof ->
                                    drawPath(roof, color = InkBase.copy(alpha = 0.86f))
                                    drawPath(roof, color = tint.copy(alpha = 0.45f), style = cityRoofStroke)
                                }
                                drawCircle(
                                    color = CinnabarPrimary.copy(alpha = 0.85f),
                                    radius = 4.dp.toPx(),
                                    center = Offset(px + 26.dp.toPx(), h * 0.66f)
                                )
                            }
                        }

                        // Cultivation Dantian Qi Lotus & Rising Spirit Orbs (emphasized on cultivation/celestial/mountain scenes)
                        if (isCultivationMotif || sceneKind == SceneKind.CELESTIAL || sceneKind == SceneKind.MOUNTAIN) {
                            drawCircle(brush = lotusGlow, radius = lotusRadius * 2f, center = lotusCenter)
                            lotusPetals.forEach { petal ->
                                drawPath(petal, color = QiJadeCyan.copy(alpha = 0.42f))
                                drawPath(petal, color = AntiqueGold.copy(alpha = 0.65f), style = ringStroke)
                            }
                            drawCircle(
                                color = QiJadeCyan.copy(alpha = 0.90f),
                                radius = 4.5.dp.toPx(),
                                center = lotusCenter
                            )
                        }

                        // Hovering Flying Spirit Swords (Cultivation & Martial Clash scenes)
                        if (isCultivationMotif || isCombatMotif || sceneKind == SceneKind.CELESTIAL) {
                            flyingSwords.forEachIndexed { sIdx, pos ->
                                val sLen = 22.dp.toPx()
                                val glowColor = if (isCombatMotif) CinnabarPrimary else QiJadeCyan
                                drawLine(
                                    color = glowColor.copy(alpha = 0.45f),
                                    start = Offset(pos.x - sLen * 0.9f, pos.y + 6.dp.toPx()),
                                    end = Offset(pos.x, pos.y),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = AntiqueGold.copy(alpha = 0.90f),
                                    start = Offset(pos.x - sLen * 0.45f, pos.y + 3.dp.toPx()),
                                    end = Offset(pos.x + sLen * 0.55f, pos.y - 3.dp.toPx()),
                                    strokeWidth = (2.0f - sIdx * 0.2f).dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
        )
    }
}

@WuxiaComponentPreviews
@Composable
private fun ProceduralEventScenePreview() {
    WuxiaPreviewBox {
        ProceduralEventScene(
            category = "cultivation",
            region = RegionId.MOUNTAINS
        )
    }
}
