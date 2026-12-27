package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarDeep
import com.example.ui.theme.CinnabarGradientBrush
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme

enum class WuxiaButtonVariant {
    Primary,
    Secondary,
    Ghost,
    Danger
}

/**
 * Core WuxiaLife action button with Primary (cinnabar gradient + gold hairline),
 * Secondary (ink outline), Ghost, and Danger variants, ink-ripple press feedback,
 * scale 0.97f, gated haptic/SFX pulse, optional "封" disabled seal, and inline loading state.
 */
@Composable
fun WuxiaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    variant: WuxiaButtonVariant = WuxiaButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    showDisabledSeal: Boolean = false,
    icon: ImageVector? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    content: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = WuxiaTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val interactive = enabled && !loading

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && interactive && !reducedMotion) 0.97f else 1f,
        animationSpec = tween(durationMillis = WuxiaMotion.duration(WuxiaMotion.FastMs, reducedMotion)),
        label = "wuxia_btn_scale"
    )
    val dangerBrush = remember {
        Brush.linearGradient(
            listOf(
                HealthCinnabar.copy(alpha = 0.24f),
                CinnabarDeep.copy(alpha = 0.38f)
            )
        )
    }

    val backgroundModifier = when (variant) {
        WuxiaButtonVariant.Primary -> {
            if (interactive) Modifier.background(CinnabarGradientBrush, shape)
            else Modifier.background(colors.elevated.copy(alpha = 0.75f), shape)
        }
        WuxiaButtonVariant.Secondary -> Modifier.background(colors.surface, shape)
        WuxiaButtonVariant.Ghost -> Modifier.background(Color.Transparent, shape)
        WuxiaButtonVariant.Danger -> {
            if (interactive) Modifier.background(dangerBrush, shape)
            else Modifier.background(colors.elevated.copy(alpha = 0.6f), shape)
        }
    }

    val borderStroke: BorderStroke? = when (variant) {
        WuxiaButtonVariant.Primary -> BorderStroke(0.5.dp, AntiqueGold.copy(alpha = if (interactive) 0.72f else 0.25f))
        WuxiaButtonVariant.Secondary -> BorderStroke(0.8.dp, if (interactive) colors.accentGold.copy(alpha = 0.55f) else colors.hairline)
        WuxiaButtonVariant.Ghost -> null
        WuxiaButtonVariant.Danger -> BorderStroke(0.8.dp, colors.dangerText.copy(alpha = if (interactive) 0.85f else 0.35f))
    }

    val contentColor = when (variant) {
        WuxiaButtonVariant.Primary -> if (interactive) RicePaper else colors.textTertiary
        WuxiaButtonVariant.Secondary -> if (interactive) colors.accentGold else colors.textTertiary
        WuxiaButtonVariant.Ghost -> if (interactive) colors.textPrimary else colors.textTertiary
        WuxiaButtonVariant.Danger -> if (interactive) colors.dangerText else colors.textTertiary
    }

    val rippleColor = when (variant) {
        WuxiaButtonVariant.Primary -> AntiqueGold
        WuxiaButtonVariant.Danger -> CinnabarPrimary
        else -> colors.accentGold
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .alpha(
                when {
                    !enabled -> 0.62f
                    isPressed && interactive -> 0.88f
                    else -> 1f
                }
            )
            .heightIn(min = 48.dp)
            .clip(shape)
            .then(backgroundModifier)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .clickable(
                enabled = interactive,
                interactionSource = interactionSource,
                indication = ripple(color = rippleColor),
                role = Role.Button,
                onClick = {
                    feedback.tapTick()
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                InkButtonSpinner(color = contentColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                if (text != null || content != null) Spacer(modifier = Modifier.width(8.dp))
            }

            if (content != null) {
                content()
            } else if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!enabled && showDisabledSeal) {
            SealStamp(
                text = "封",
                size = 20.dp,
                rotationDeg = -10f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
            )
        }
    }
}

@Composable
private fun InkButtonSpinner(color: Color, modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        Canvas(modifier = modifier) {
            drawCircle(
                color = color.copy(alpha = 0.65f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    } else {
        androidx.compose.material3.CircularProgressIndicator(
            modifier = modifier,
            color = color,
            strokeWidth = 2.dp,
            strokeCap = StrokeCap.Round
        )
    }
}

@WuxiaComponentPreviews
@Composable
private fun WuxiaButtonPreview() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WuxiaButton(
                text = "Primary Breakthrough",
                variant = WuxiaButtonVariant.Primary,
                icon = Icons.Default.Bolt,
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WuxiaButton(
                    text = "Secondary",
                    variant = WuxiaButtonVariant.Secondary,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                WuxiaButton(
                    text = "Ghost",
                    variant = WuxiaButtonVariant.Ghost,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WuxiaButton(
                    text = "Danger",
                    variant = WuxiaButtonVariant.Danger,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                WuxiaButton(
                    text = "Sealed",
                    variant = WuxiaButtonVariant.Primary,
                    enabled = false,
                    showDisabledSeal = true,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
            WuxiaButton(
                text = "Channeling Qi...",
                variant = WuxiaButtonVariant.Primary,
                loading = true,
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
