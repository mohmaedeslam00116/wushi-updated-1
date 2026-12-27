package com.example.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.hypot

/**
 * Central motion specification for WuxiaLife.
 * Reduced motion disables particles, slides, rotations, and shimmers while preserving gentle fades.
 */
object WuxiaMotion {
    const val FastMs = 120
    const val NormalMs = 250
    const val SlowMs = 450
    const val InkSpreadMs = 600
    const val ReducedFadeMs = 160

    val FastEasing: Easing = FastOutSlowInEasing
    val NormalEasing: Easing = FastOutSlowInEasing
    val SlowEasing: Easing = CubicBezierEasing(0.16f, 0.84f, 0.28f, 1.0f)
    val InkSpreadEasing: Easing = CubicBezierEasing(0.18f, 0.88f, 0.24f, 1.0f)

    fun duration(ms: Int, reducedMotion: Boolean): Int = if (reducedMotion) 0 else ms

    /** Preserves gentle opacity fades even when reducedMotion is active. */
    fun fadeDuration(ms: Int, reducedMotion: Boolean): Int =
        if (reducedMotion) ReducedFadeMs.coerceAtMost(ms.coerceAtLeast(ReducedFadeMs)) else ms

    fun <T> fadeSpec(reducedMotion: Boolean, ms: Int = NormalMs): FiniteAnimationSpec<T> =
        tween(durationMillis = fadeDuration(ms, reducedMotion), easing = FastEasing)

    fun <T> fastSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(FastMs, reducedMotion), easing = FastEasing)

    fun <T> normalSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(NormalMs, reducedMotion), easing = NormalEasing)

    fun <T> slowSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(SlowMs, reducedMotion), easing = SlowEasing)

    fun <T> inkSpreadSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = duration(InkSpreadMs, reducedMotion), easing = InkSpreadEasing)
}

/**
 * Smoothly counts integer values (wealth, stats, realm progress) while collapsing immediately
 * if [LocalReducedMotion] is enabled.
 */
@Composable
fun rememberAnimatedInt(
    targetValue: Int,
    durationMs: Int = WuxiaMotion.SlowMs
): State<Int> {
    val reducedMotion = LocalReducedMotion.current
    return animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(
            durationMillis = WuxiaMotion.duration(durationMs, reducedMotion),
            easing = WuxiaMotion.NormalEasing
        ),
        label = "animated_int"
    )
}

@Composable
fun rememberAnimatedLong(
    targetValue: Long,
    durationMs: Int = WuxiaMotion.SlowMs
): Long {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember { Animatable(targetValue.toFloat()) }
    LaunchedEffect(targetValue, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(targetValue.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(durationMs, easing = WuxiaMotion.NormalEasing)
            )
        }
    }
    return anim.value.toLong()
}

/**
 * Consistent tactile press micro-interaction (subtle scale + alpha dip) usable on cards, chips, and list rows.
 */
fun Modifier.wuxiaPressFeedback(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.975f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = WuxiaMotion.fastSpec(reducedMotion),
        label = "wuxia_press_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs),
        label = "wuxia_press_alpha"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Gold highlight shimmer for newly unlocked achievements, techniques, paths, or heirlooms.
 * Disabled when [LocalReducedMotion] is true. Caches gradient Brush to avoid per-frame allocations.
 */
fun Modifier.wuxiaShimmer(
    enabled: Boolean,
    shimmerColor: Color = AntiqueGold
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (!enabled || reducedMotion) return@composed this

    val inf = rememberInfiniteTransition(label = "wuxia_unlock_shimmer")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )

    this.drawWithCache {
        val band = (size.width * 0.45f).coerceAtLeast(1f)
        val brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                shimmerColor.copy(alpha = 0.22f),
                Color.Transparent
            ),
            start = Offset(-band, 0f),
            end = Offset(0f, size.height)
        )
        onDrawWithContent {
            drawContent()
            val travel = (size.width + band * 1.7f) * phase - band * 0.35f
            translate(left = travel) {
                drawRect(
                    brush = brush,
                    topLeft = Offset(-band, 0f),
                    size = androidx.compose.ui.geometry.Size(band, size.height)
                )
            }
        }
    }
}

/**
 * Radial "ink spread" 600ms reveal from center with cached Path (zero draw allocations).
 * Uses a gentle opacity fade when [LocalReducedMotion] is enabled.
 */
@Composable
fun InkSpreadReveal(
    triggerKey: Any? = Unit,
    modifier: Modifier = Modifier,
    ringColor: Color = AntiqueGold,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val progress = remember(triggerKey, reducedMotion) {
        Animatable(0f)
    }
    val clipCircle = remember { Path() }
    val ringStroke = remember { Stroke(width = 2.5f) }

    LaunchedEffect(triggerKey, reducedMotion) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) WuxiaMotion.ReducedFadeMs else WuxiaMotion.InkSpreadMs,
                easing = WuxiaMotion.InkSpreadEasing
            )
        )
    }

    Box(
        modifier = modifier.drawWithContent {
            val p = progress.value
            if (reducedMotion) {
                drawContent()
            } else if (p >= 0.999f) {
                drawContent()
            } else if (p > 0.001f) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxRadius = hypot(cx, cy) * 1.08f
                val radius = maxRadius * p
                clipCircle.reset()
                clipCircle.addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                clipPath(clipCircle) {
                    this@drawWithContent.drawContent()
                }
                val ringAlpha = (1f - p).coerceIn(0f, 1f) * 0.45f
                drawCircle(
                    color = ringColor.copy(alpha = ringAlpha),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = ringStroke
                )
            }
        }
    ) {
        content()
    }
}
