package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.InkBase
import com.example.ui.theme.WuxiaTheme

/**
 * Applies ink-blur behind modal sheets/dialogs on Android 12+ while remaining a no-op below API 31.
 */
fun Modifier.wuxiaBackdropBlur(active: Boolean): Modifier =
    if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(6.dp)
    } else {
        this
    }

/**
 * Applies grayscale desaturation to the screen content without per-frame Paint/ColorMatrix allocations.
 */
fun Modifier.wuxiaDesaturate(saturation: Float): Modifier {
    val clamped = saturation.coerceIn(0f, 1f)
    if (clamped >= 0.99f) return this
    return this.composed {
        val paint = remember(clamped) {
            Paint().apply {
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply { setToSaturation(clamped) }
                )
            }
        }
        drawWithContent {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), paint)
                drawContent()
                canvas.restore()
            }
        }
    }
}

/**
 * Calligraphic brush-stroke drag handle for WuxiaBottomSheet with cached Path.
 */
@Composable
fun BrushDragHandle(
    modifier: Modifier = Modifier,
    color: Color = WuxiaTheme.colors.accentGold.copy(alpha = 0.72f)
) {
    Box(
        modifier = modifier.padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(8.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    val path = Path().apply {
                        moveTo(0f, cy)
                        quadraticTo(w * 0.14f, cy - h * 0.44f, w * 0.5f, cy - h * 0.34f)
                        quadraticTo(w * 0.86f, cy - h * 0.44f, w, cy)
                        quadraticTo(w * 0.86f, cy + h * 0.44f, w * 0.5f, cy + h * 0.32f)
                        quadraticTo(w * 0.14f, cy + h * 0.44f, 0f, cy)
                        close()
                    }
                    onDrawBehind {
                        drawPath(path = path, color = color)
                    }
                }
        )
    }
}

/**
 * Styled BottomSheet with ink-tinted scrim, zero tonal shadow, 14dp rounded top corners,
 * and a brush-stroke drag handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuxiaBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = WuxiaTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = InkBase.copy(alpha = 0.74f),
        dragHandle = { BrushDragHandle() },
        content = content
    )
}

/**
 * Shared Dialog wrapper enforcing consistent ink-wash scrim discipline.
 */
@Composable
fun WuxiaDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
        content = content
    )
}

@WuxiaComponentPreviews
@Composable
private fun WuxiaOverlayContainersPreview() {
    val palette = WuxiaTheme.colors
    WuxiaPreviewBox {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrushDragHandle()
            Text(
                text = "Ink-Scrim BottomSheet",
                style = MaterialTheme.typography.titleLarge,
                color = palette.accentGold
            )
            CloudDivider()
            Text(
                text = "Uses RenderEffect ink blur on supported APIs and a calligraphic brush drag handle.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            WuxiaButton(
                text = "Confirm Action",
                variant = WuxiaButtonVariant.Primary,
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
