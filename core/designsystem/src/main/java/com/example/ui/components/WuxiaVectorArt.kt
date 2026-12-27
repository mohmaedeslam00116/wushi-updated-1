package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.RootElement
import com.example.data.model.SpiritualRootProfile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class RootThemePalette(
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val badgeBg: Color
)

/**
 * Dynamic elemental color palette for Spiritual Roots.
 * Adapts border, radial aura, and elemental chips to the rolled Spiritual Root.
 */
fun rootThemePalette(profile: SpiritualRootProfile): RootThemePalette {
    if (!profile.hasRoot()) {
        return RootThemePalette(
            primary = Color(0xFF8C867B),
            secondary = Color(0xFF645E55),
            glow = Color(0xFF78716C).copy(alpha = 0.14f),
            badgeBg = Color(0xFF78716C).copy(alpha = 0.16f)
        )
    }
    val mainElement = profile.elements.firstOrNull()
    val secondaryElement = profile.elements.getOrNull(1)
    val primaryColor = elementColor(mainElement)
    val secondaryColor = if (secondaryElement != null) elementColor(secondaryElement) else primaryColor.copy(alpha = 0.72f)
    return RootThemePalette(
        primary = primaryColor,
        secondary = secondaryColor,
        glow = primaryColor.copy(alpha = 0.22f),
        badgeBg = primaryColor.copy(alpha = 0.16f)
    )
}

fun elementColor(element: RootElement?): Color = when (element) {
    RootElement.WATER -> Color(0xFF38BDF8)      // Vibrant Sapphire Blue
    RootElement.ICE -> Color(0xFF67E8F9)        // Frost Cyan Blue
    RootElement.VOID -> Color(0xFF60A5FA)       // Deep Astral Blue
    RootElement.FIRE -> Color(0xFFEF4444)       // Crimson Flame
    RootElement.BLOOD -> Color(0xFFDC2626)      // Blood Ruby
    RootElement.YANG -> Color(0xFFF59E0B)       // Solar Amber
    RootElement.WOOD -> Color(0xFF10B981)       // Jade Emerald
    RootElement.LIFE -> Color(0xFF34D399)       // Spring Viridian
    RootElement.WIND -> Color(0xFF2DD4BF)       // Gale Teal
    RootElement.METAL -> Color(0xFFE2E8F0)      // Tempered Silver
    RootElement.EARTH -> Color(0xFFD97706)      // Warm Ochre Gold
    RootElement.LIGHT -> Color(0xFFFBBF24)      // Radiant Gold
    RootElement.LIGHTNING -> Color(0xFFA855F7)  // Violet Thunder
    RootElement.STARS -> Color(0xFF818CF8)      // Indigo Starlight
    RootElement.TIME -> Color(0xFFC084FC)       // Chronos Lavender
    RootElement.DARK -> Color(0xFF94A3B8)       // Twilight Slate
    RootElement.YIN -> Color(0xFF7DD3FC)        // Lunar Azure
    RootElement.POISON -> Color(0xFF84CC16)     // Venom Chartreuse
    RootElement.DEATH -> Color(0xFFA3A3A3)      // Ash Pewter
    RootElement.SOUND -> Color(0xFFF472B6)      // Resonance Rose
    null -> Color(0xFF8C867B)
}

@Composable
fun BirthOmenVectorIcon(
    omenId: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.08f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Subtle aura ring behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.5f
            ),
            radius = w * 0.5f,
            center = Offset(cx, cy)
        )

        when (omenId) {
            "omen_crane" -> {
                // Winged crane silhouette path
                val wing = Path().apply {
                    moveTo(w * 0.14f, h * 0.54f)
                    cubicTo(w * 0.28f, h * 0.24f, w * 0.44f, h * 0.26f, cx, h * 0.48f)
                    cubicTo(w * 0.58f, h * 0.22f, w * 0.76f, h * 0.24f, w * 0.88f, h * 0.42f)
                    cubicTo(w * 0.72f, h * 0.52f, w * 0.62f, h * 0.60f, cx, h * 0.68f)
                    cubicTo(w * 0.36f, h * 0.62f, w * 0.26f, h * 0.58f, w * 0.14f, h * 0.54f)
                    close()
                }
                drawPath(wing, color = tint.copy(alpha = 0.25f))
                drawPath(wing, color = tint, style = stroke)
                // Neck & head
                val neck = Path().apply {
                    moveTo(cx, h * 0.48f)
                    quadraticTo(w * 0.54f, h * 0.22f, w * 0.66f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.21f)
                }
                drawPath(neck, color = tint, style = stroke)
            }
            "omen_comet" -> {
                // Blazing diagonal comet + tail streaks
                val tail1 = Path().apply {
                    moveTo(w * 0.16f, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.62f)
                    moveTo(w * 0.30f, h * 0.14f)
                    lineTo(w * 0.68f, h * 0.50f)
                    moveTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.68f)
                }
                drawPath(tail1, color = tint.copy(alpha = 0.75f), style = stroke)
                drawCircle(color = tint, radius = w * 0.16f, center = Offset(w * 0.70f, h * 0.70f))
                drawCircle(color = Color.White.copy(alpha = 0.7f), radius = w * 0.06f, center = Offset(w * 0.68f, h * 0.68f))
            }
            "omen_lotus" -> {
                // Multi-petal lotus blossom
                val centerPetal = Path().apply {
                    moveTo(cx, h * 0.16f)
                    cubicTo(w * 0.66f, h * 0.36f, w * 0.64f, h * 0.66f, cx, h * 0.78f)
                    cubicTo(w * 0.36f, h * 0.66f, w * 0.34f, h * 0.36f, cx, h * 0.16f)
                    close()
                }
                val leftPetal = Path().apply {
                    moveTo(w * 0.16f, h * 0.42f)
                    cubicTo(w * 0.30f, h * 0.42f, w * 0.42f, h * 0.60f, cx, h * 0.78f)
                    cubicTo(w * 0.28f, h * 0.76f, w * 0.18f, h * 0.62f, w * 0.16f, h * 0.42f)
                    close()
                }
                val rightPetal = Path().apply {
                    moveTo(w * 0.84f, h * 0.42f)
                    cubicTo(w * 0.70f, h * 0.42f, w * 0.58f, h * 0.60f, cx, h * 0.78f)
                    cubicTo(w * 0.72f, h * 0.76f, w * 0.82f, h * 0.62f, w * 0.84f, h * 0.42f)
                    close()
                }
                drawPath(leftPetal, color = tint.copy(alpha = 0.25f))
                drawPath(rightPetal, color = tint.copy(alpha = 0.25f))
                drawPath(centerPetal, color = tint.copy(alpha = 0.38f))
                drawPath(leftPetal, color = tint, style = stroke)
                drawPath(rightPetal, color = tint, style = stroke)
                drawPath(centerPetal, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.26f, h * 0.84f), Offset(w * 0.74f, h * 0.84f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "omen_thunder" -> {
                // Crisp lightning bolt inside orbital ring
                drawCircle(color = tint.copy(alpha = 0.45f), radius = w * 0.40f, center = Offset(cx, cy), style = stroke)
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.30f, h * 0.52f)
                    lineTo(w * 0.48f, h * 0.52f)
                    lineTo(w * 0.38f, h * 0.86f)
                    lineTo(w * 0.70f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(bolt, color = tint.copy(alpha = 0.32f))
                drawPath(bolt, color = tint, style = stroke)
            }
            "omen_jade_mist" -> {
                // Swirling cloud / jade mist curves
                val mistTop = Path().apply {
                    moveTo(w * 0.16f, h * 0.40f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.48f, h * 0.22f, w * 0.56f, h * 0.36f)
                    cubicTo(w * 0.66f, h * 0.24f, w * 0.82f, h * 0.30f, w * 0.84f, h * 0.44f)
                }
                val mistMid = Path().apply {
                    moveTo(w * 0.14f, h * 0.58f)
                    cubicTo(w * 0.34f, h * 0.50f, w * 0.58f, h * 0.66f, w * 0.86f, h * 0.56f)
                }
                val mistBot = Path().apply {
                    moveTo(w * 0.24f, h * 0.74f)
                    cubicTo(w * 0.44f, h * 0.68f, w * 0.62f, h * 0.78f, w * 0.76f, h * 0.72f)
                }
                drawPath(mistTop, color = tint, style = stroke)
                drawPath(mistMid, color = tint, style = stroke)
                drawPath(mistBot, color = tint.copy(alpha = 0.75f), style = stroke)
            }
            else -> {
                // Ember Phoenix rising plume
                val plume = Path().apply {
                    moveTo(cx, h * 0.14f)
                    cubicTo(w * 0.74f, h * 0.34f, w * 0.76f, h * 0.64f, cx, h * 0.84f)
                    cubicTo(w * 0.24f, h * 0.64f, w * 0.26f, h * 0.34f, cx, h * 0.14f)
                    close()
                }
                val inner = Path().apply {
                    moveTo(cx, h * 0.36f)
                    cubicTo(w * 0.60f, h * 0.50f, w * 0.58f, h * 0.68f, cx, h * 0.78f)
                    cubicTo(w * 0.42f, h * 0.68f, w * 0.40f, h * 0.50f, cx, h * 0.36f)
                    close()
                }
                drawPath(plume, color = tint.copy(alpha = 0.28f))
                drawPath(plume, color = tint, style = stroke)
                drawPath(inner, color = tint)
            }
        }
    }
}

@Composable
fun RootElementVectorEmblem(
    element: RootElement?,
    hasRoot: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.075f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = if (hasRoot) 0.28f else 0.10f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.5f
            ),
            radius = w * 0.5f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = tint.copy(alpha = if (hasRoot) 0.65f else 0.32f),
            radius = w * 0.42f,
            center = Offset(cx, cy),
            style = stroke
        )

        if (!hasRoot) {
            // Sealed meridian lock cross
            drawLine(tint.copy(alpha = 0.7f), Offset(w * 0.32f, h * 0.32f), Offset(w * 0.68f, h * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(tint.copy(alpha = 0.7f), Offset(w * 0.68f, h * 0.32f), Offset(w * 0.32f, h * 0.68f), stroke.width, StrokeCap.Round)
            return@Canvas
        }

        when (element) {
            RootElement.WATER, RootElement.ICE, RootElement.YIN -> {
                val drop = Path().apply {
                    moveTo(cx, h * 0.20f)
                    cubicTo(w * 0.72f, h * 0.48f, w * 0.70f, h * 0.76f, cx, h * 0.78f)
                    cubicTo(w * 0.30f, h * 0.76f, w * 0.28f, h * 0.48f, cx, h * 0.20f)
                    close()
                }
                drawPath(drop, color = tint.copy(alpha = 0.32f))
                drawPath(drop, color = tint, style = stroke)
            }
            RootElement.FIRE, RootElement.BLOOD, RootElement.YANG -> {
                val flame = Path().apply {
                    moveTo(cx, h * 0.20f)
                    cubicTo(w * 0.74f, h * 0.40f, w * 0.70f, h * 0.74f, cx, h * 0.80f)
                    cubicTo(w * 0.30f, h * 0.74f, w * 0.26f, h * 0.42f, cx, h * 0.20f)
                    close()
                }
                drawPath(flame, color = tint.copy(alpha = 0.35f))
                drawPath(flame, color = tint, style = stroke)
            }
            RootElement.WOOD, RootElement.LIFE -> {
                val leaf = Path().apply {
                    moveTo(w * 0.70f, h * 0.24f)
                    cubicTo(w * 0.32f, h * 0.26f, w * 0.24f, h * 0.58f, w * 0.34f, h * 0.74f)
                    cubicTo(w * 0.66f, h * 0.70f, w * 0.76f, h * 0.46f, w * 0.70f, h * 0.24f)
                    close()
                }
                drawPath(leaf, color = tint.copy(alpha = 0.30f))
                drawPath(leaf, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.30f, h * 0.78f), Offset(w * 0.64f, h * 0.32f), stroke.width, StrokeCap.Round)
            }
            RootElement.METAL -> {
                val diamond = Path().apply {
                    moveTo(cx, h * 0.18f)
                    lineTo(w * 0.72f, cy)
                    lineTo(cx, h * 0.82f)
                    lineTo(w * 0.28f, cy)
                    close()
                }
                drawPath(diamond, color = tint.copy(alpha = 0.28f))
                drawPath(diamond, color = tint, style = stroke)
                drawLine(tint, Offset(cx, h * 0.24f), Offset(cx, h * 0.76f), stroke.width, StrokeCap.Round)
            }
            RootElement.EARTH -> {
                val peaks = Path().apply {
                    moveTo(w * 0.20f, h * 0.72f)
                    lineTo(w * 0.44f, h * 0.32f)
                    lineTo(w * 0.56f, h * 0.50f)
                    lineTo(w * 0.68f, h * 0.38f)
                    lineTo(w * 0.80f, h * 0.72f)
                    close()
                }
                drawPath(peaks, color = tint.copy(alpha = 0.28f))
                drawPath(peaks, color = tint, style = stroke)
            }
            RootElement.LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.20f)
                    lineTo(w * 0.34f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.80f)
                    lineTo(w * 0.68f, h * 0.46f)
                    lineTo(w * 0.52f, h * 0.46f)
                    close()
                }
                drawPath(bolt, color = tint.copy(alpha = 0.35f))
                drawPath(bolt, color = tint, style = stroke)
            }
            else -> {
                // 8-point Daoist Starburst for Stars / Void / Time / Light / Wind / Poison / Sound
                val star = Path()
                for (i in 0 until 8) {
                    val angle = i * PI / 4.0
                    val r = if (i % 2 == 0) w * 0.30f else w * 0.14f
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = tint.copy(alpha = 0.35f))
                drawPath(star, color = tint, style = stroke)
            }
        }
    }
}

@Composable
fun FateStarVectorEmblem(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.075f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color = tint.copy(alpha = 0.35f), radius = w * 0.40f, center = Offset(cx, cy), style = stroke)
        val star = Path()
        for (i in 0 until 8) {
            val angle = i * PI / 4.0 - PI / 2.0
            val r = if (i % 2 == 0) w * 0.34f else w * 0.13f
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, color = tint.copy(alpha = 0.35f))
        drawPath(star, color = tint, style = stroke)
    }
}

@Composable
fun MeridianVectorEmblem(
    stageOrder: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.08f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        // Central channel + nodes
        drawLine(tint.copy(alpha = 0.55f), Offset(cx, h * 0.14f), Offset(cx, h * 0.86f), stroke.width, StrokeCap.Round)
        val nodeYs = listOf(h * 0.78f, h * 0.58f, h * 0.38f, h * 0.18f)
        nodeYs.forEachIndexed { idx, ny ->
            val active = idx < stageOrder
            drawCircle(
                color = if (active) tint else tint.copy(alpha = 0.25f),
                radius = if (active) w * 0.10f else w * 0.07f,
                center = Offset(cx, ny)
            )
        }
        if (stageOrder >= 3) {
            drawArc(
                color = tint.copy(alpha = 0.6f),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.22f),
                size = Size(w * 0.68f, h * 0.56f),
                style = stroke
            )
        }
    }
}

@Composable
fun TournamentVectorIcon(
    categoryKey: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.08f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawRoundRect(
            color = tint.copy(alpha = 0.14f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )

        when (categoryKey) {
            "SECT_ASSEMBLY" -> {
                // Pagoda / Sect banner crest
                val roof1 = Path().apply {
                    moveTo(w * 0.18f, h * 0.38f)
                    lineTo(cx, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.38f)
                    close()
                }
                drawPath(roof1, color = tint.copy(alpha = 0.32f))
                drawPath(roof1, color = tint, style = stroke)
                drawRect(color = tint, topLeft = Offset(w * 0.28f, h * 0.40f), size = Size(w * 0.44f, h * 0.38f), style = stroke)
            }
            "BLOOD_ARENA" -> {
                // Fanged crescent ring
                drawCircle(color = tint, radius = w * 0.32f, center = Offset(cx, cy), style = stroke)
                val fang = Path().apply {
                    moveTo(cx, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.72f)
                    lineTo(cx, h * 0.58f)
                    lineTo(w * 0.36f, h * 0.72f)
                    close()
                }
                drawPath(fang, color = tint.copy(alpha = 0.45f))
                drawPath(fang, color = tint, style = stroke)
            }
            "IMMORTAL_DAO_PEAK" -> {
                // Crowned mountain peak + halo
                val peak = Path().apply {
                    moveTo(w * 0.16f, h * 0.78f)
                    lineTo(cx, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.78f)
                    close()
                }
                drawPath(peak, color = tint.copy(alpha = 0.28f))
                drawPath(peak, color = tint, style = stroke)
                drawCircle(color = tint, radius = w * 0.12f, center = Offset(cx, h * 0.20f), style = stroke)
            }
            else -> {
                // Crossed swords (YOUTH_ARENA)
                rotate(-38f, pivot = Offset(cx, cy)) {
                    drawLine(tint, Offset(cx, h * 0.16f), Offset(cx, h * 0.84f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.36f, h * 0.66f), Offset(w * 0.64f, h * 0.66f), stroke.width, StrokeCap.Round)
                }
                rotate(38f, pivot = Offset(cx, cy)) {
                    drawLine(tint, Offset(cx, h * 0.16f), Offset(cx, h * 0.84f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.36f, h * 0.66f), Offset(w * 0.64f, h * 0.66f), stroke.width, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun BlackMarketVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.08f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Ancient square-hole coin inside shadow crescent
        drawCircle(color = tint.copy(alpha = 0.20f), radius = w * 0.40f, center = Offset(cx, cy))
        drawCircle(color = tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
        drawRect(
            color = tint,
            topLeft = Offset(cx - w * 0.12f, cy - h * 0.12f),
            size = Size(w * 0.24f, h * 0.24f),
            style = stroke
        )
    }
}

@Composable
fun AlchemyCauldronVectorIcon(
    tint: Color,
    flameTint: Color = Color(0xFFEF4444),
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val stroke = Stroke(width = (w * 0.075f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Subtle cauldron lid & ears
        drawLine(tint, Offset(w * 0.26f, h * 0.28f), Offset(w * 0.74f, h * 0.28f), stroke.width, StrokeCap.Round)
        drawCircle(color = tint, radius = w * 0.06f, center = Offset(cx, h * 0.19f), style = stroke)

        // Belly of tripod cauldron
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.32f)
            cubicTo(w * 0.14f, h * 0.62f, w * 0.28f, h * 0.76f, cx, h * 0.76f)
            cubicTo(w * 0.72f, h * 0.76f, w * 0.86f, h * 0.62f, w * 0.76f, h * 0.32f)
            close()
        }
        drawPath(body, color = tint.copy(alpha = 0.22f))
        drawPath(body, color = tint, style = stroke)

        // Cauldron legs
        drawLine(tint, Offset(w * 0.30f, h * 0.74f), Offset(w * 0.24f, h * 0.88f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.70f, h * 0.74f), Offset(w * 0.76f, h * 0.88f), stroke.width, StrokeCap.Round)

        // Inner elixir flame
        val flame = Path().apply {
            moveTo(cx, h * 0.42f)
            cubicTo(w * 0.60f, h * 0.52f, w * 0.58f, h * 0.66f, cx, h * 0.68f)
            cubicTo(w * 0.42f, h * 0.66f, w * 0.40f, h * 0.52f, cx, h * 0.42f)
            close()
        }
        drawPath(flame, color = flameTint.copy(alpha = 0.85f))
    }
}

@Composable
fun AuctionHammerVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = (w * 0.08f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawCircle(color = tint.copy(alpha = 0.14f), radius = w * 0.44f, center = Offset(cx, cy))
        // Sounding block base
        drawRoundRect(
            color = tint.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.20f, h * 0.74f),
            size = Size(w * 0.60f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, h * 0.74f),
            size = Size(w * 0.60f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = stroke
        )
        // Angled gavel head & handle
        rotate(-35f, pivot = Offset(w * 0.44f, h * 0.44f)) {
            drawRoundRect(
                color = tint.copy(alpha = 0.30f),
                topLeft = Offset(w * 0.26f, h * 0.26f),
                size = Size(w * 0.34f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.26f, h * 0.26f),
                size = Size(w * 0.34f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                style = stroke
            )
            drawLine(tint, Offset(w * 0.43f, h * 0.44f), Offset(w * 0.43f, h * 0.72f), stroke.width, StrokeCap.Round)
        }
    }
}

@Composable
fun ForgeAnvilVectorIcon(
    tint: Color,
    sparkTint: Color = Color(0xFFF59E0B),
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {}
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = (w * 0.078f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val anvil = Path().apply {
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.72f, h * 0.58f)
            lineTo(w * 0.64f, h * 0.58f)
            lineTo(w * 0.72f, h * 0.82f)
            lineTo(w * 0.26f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.58f)
            cubicTo(w * 0.22f, h * 0.56f, w * 0.16f, h * 0.50f, w * 0.14f, h * 0.44f)
            close()
        }
        drawPath(anvil, color = tint.copy(alpha = 0.28f))
        drawPath(anvil, color = tint, style = stroke)

        // Forge sparks above anvil
        drawCircle(color = sparkTint, radius = w * 0.05f, center = Offset(w * 0.42f, h * 0.24f))
        drawCircle(color = sparkTint.copy(alpha = 0.85f), radius = w * 0.04f, center = Offset(w * 0.58f, h * 0.20f))
        drawCircle(color = sparkTint.copy(alpha = 0.75f), radius = w * 0.035f, center = Offset(w * 0.50f, h * 0.30f))
    }
}
