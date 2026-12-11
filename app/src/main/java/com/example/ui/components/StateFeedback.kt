package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme

@Composable
fun LoadingState(
    message: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val reducedMotion = LocalReducedMotion.current

    val dropProgress: Float
    if (reducedMotion) {
        dropProgress = 0.55f
    } else {
        val inf = rememberInfiniteTransition(label = "ink_drop_loading")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
            label = "ink_drop_progress"
        )
        dropProgress = p
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = message ?: "Loading"
            }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val maxR = size.minDimension * 0.46f
            val dropY = if (dropProgress < 0.25f) {
                center.y * 0.35f + (dropProgress / 0.25f) * (center.y * 0.65f)
            } else center.y
            val dropAlpha = if (dropProgress < 0.28f) 1f else (1f - (dropProgress - 0.28f) / 0.3f).coerceIn(0f, 1f)
            if (dropAlpha > 0f) {
                drawCircle(
                    color = palette.accentGold.copy(alpha = dropAlpha),
                    radius = 4.5.dp.toPx(),
                    center = Offset(center.x, dropY)
                )
            }

            if (!reducedMotion) {
                for (ring in 0 until 3) {
                    val localP = ((dropProgress - 0.20f - ring * 0.16f) / 0.65f).coerceIn(0f, 1f)
                    if (localP > 0f) {
                        val alpha = (1f - localP) * 0.72f
                        drawCircle(
                            color = (if (ring == 0) palette.accentGold else palette.textPrimary).copy(alpha = alpha),
                            radius = maxR * localP,
                            center = center,
                            style = Stroke(width = (2.2f - localP * 1.3f).dp.toPx())
                        )
                    }
                }
            }
        }
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    sealChar: String = "空",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = WuxiaTheme.colors
    WuxiaSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        borderColor = palette.hairline
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = sealChar, size = 34.dp, rotationDeg = -6f)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                textAlign = TextAlign.Center
            )
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                WuxiaButton(
                    text = actionLabel,
                    variant = WuxiaButtonVariant.Secondary,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val palette = WuxiaTheme.colors
    WuxiaSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        borderColor = palette.dangerText.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "警", size = 34.dp, rotationDeg = 5f)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.dangerText,
                textAlign = TextAlign.Center
            )
            CloudDivider(color = palette.dangerText.copy(alpha = 0.45f))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (retryLabel != null && onRetry != null) {
                WuxiaButton(
                    text = retryLabel,
                    variant = WuxiaButtonVariant.Danger,
                    onClick = onRetry
                )
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun StateFeedbackPreviews() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LoadingState(message = "Inscribing destiny...")
            EmptyState(
                title = "Silent Chronicle",
                message = "Your scroll awaits its first ink stroke.",
                actionLabel = "Begin",
                onAction = {}
            )
            ErrorState(
                title = "Meridian Disruption",
                message = "Unable to gather ambient Qi in this chamber.",
                retryLabel = "Retry",
                onRetry = {}
            )
        }
    }
}
