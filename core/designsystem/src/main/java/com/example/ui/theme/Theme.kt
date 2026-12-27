package com.example.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.AppLanguage
import kotlin.random.Random

val LocalReducedMotion = compositionLocalOf { false }
val LocalAppLanguage = compositionLocalOf { AppLanguage.ARABIC }
val LocalArabicNumerals = compositionLocalOf { false }
val LocalDyslexiaFontEnabled = compositionLocalOf { false }
val LocalWuxiaPalette = compositionLocalOf { DarkWuxiaPalette }
val LocalWuxiaSemanticColors = compositionLocalOf { StandardSemanticColors }
val LocalTextScale = compositionLocalOf { 1.0f }

object WuxiaTheme {
    val colors: WuxiaPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalWuxiaPalette.current

    val semanticColors: WuxiaSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWuxiaSemanticColors.current
}

private val WuxiaDarkColorScheme = darkColorScheme(
    primary = CinnabarPrimary,
    onPrimary = RicePaper,
    primaryContainer = CinnabarDeep,
    onPrimaryContainer = RicePaper,
    secondary = AntiqueGold,
    onSecondary = InkBase,
    secondaryContainer = InkElevated,
    onSecondaryContainer = GoldGlow,
    tertiary = QiJadeCyan,
    onTertiary = InkBase,
    background = InkBase,
    onBackground = RicePaper,
    surface = InkSurface,
    onSurface = RicePaper,
    surfaceVariant = InkElevated,
    onSurfaceVariant = RicePaper75,
    outline = GoldHairline,
    outlineVariant = GoldHairline,
    surfaceContainerLowest = InkBase,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurface,
    surfaceContainerHigh = InkElevated,
    surfaceContainerHighest = InkElevated,
    error = HealthCinnabar,
    onError = RicePaper
)

private val WuxiaLightColorScheme = lightColorScheme(
    primary = CinnabarPrimary,
    onPrimary = RicePaper,
    primaryContainer = CinnabarDeep,
    onPrimaryContainer = RicePaper,
    secondary = XuanGoldAccent,
    onSecondary = RicePaper,
    secondaryContainer = XuanLightElevated,
    onSecondaryContainer = XuanInkText,
    tertiary = QiJadeCyan,
    onTertiary = InkBase,
    background = XuanLightBase,
    onBackground = XuanInkText,
    surface = XuanLightSurface,
    onSurface = XuanInkText,
    surfaceVariant = XuanLightElevated,
    onSurfaceVariant = XuanInkText75,
    outline = XuanGoldHairline,
    outlineVariant = XuanGoldHairline,
    surfaceContainerLowest = XuanLightBase,
    surfaceContainerLow = XuanLightSurface,
    surfaceContainer = XuanLightSurface,
    surfaceContainerHigh = XuanLightElevated,
    surfaceContainerHighest = XuanLightElevated,
    error = HealthCinnabar,
    onError = RicePaper
)

@Composable
fun WuxiaLifeTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    reducedMotion: Boolean = false,
    arabicNumerals: Boolean = false,
    dyslexiaFontEnabled: Boolean = false,
    darkTheme: Boolean = true,
    textScale: Float = 1.0f,
    colorblindMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkWuxiaPalette else LightXuanPalette
    val baseSemantic = if (colorblindMode) ColorblindSemanticColors else StandardSemanticColors
    val semantic = if (darkTheme) baseSemantic else baseSemantic.copy(
        positive = PositiveTextLight,
        dangerText = DangerTextLight,
        warning = WarningTextLight
    )
    val darkScheme = if (colorblindMode) {
        WuxiaDarkColorScheme.copy(
            tertiary = semantic.qi,
            error = semantic.danger
        )
    } else WuxiaDarkColorScheme
    val lightScheme = if (colorblindMode) {
        WuxiaLightColorScheme.copy(
            tertiary = semantic.qi,
            error = semantic.danger
        )
    } else WuxiaLightColorScheme

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalAppLanguage provides language,
        LocalArabicNumerals provides arabicNumerals,
        LocalDyslexiaFontEnabled provides dyslexiaFontEnabled,
        LocalWuxiaPalette provides palette,
        LocalWuxiaSemanticColors provides semantic,
        LocalTextScale provides textScale
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme else lightScheme,
            typography = wuxiaTypography(
                isArabic = language == AppLanguage.ARABIC,
                palette = palette,
                textScale = textScale,
                dyslexiaFriendly = dyslexiaFontEnabled
            ),
            shapes = WuxiaShapes,
            content = content
        )
    }
}

@Composable
fun rememberPaperGrainImageBitmap(sizePx: Int = 256): ImageBitmap {
    return remember(sizePx) {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(sizePx * sizePx)
        val rng = Random(20260711L)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                val fiber = if ((y + (x / 16)) % 11 == 0) 14 else 0
                val speckle = rng.nextInt(0, 255)
                val v = ((speckle * 0.85f) + fiber).toInt().coerceIn(0, 255)
                val alpha = if (rng.nextFloat() < 0.65f) (90 + (v / 3)).coerceIn(0, 255) else 45
                val r = (v * 0.93f).toInt().coerceIn(0, 255)
                val g = (v * 0.90f).toInt().coerceIn(0, 255)
                val b = (v * 0.82f).toInt().coerceIn(0, 255)
                pixels[y * sizePx + x] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        bitmap.asImageBitmap()
    }
}

@Composable
fun InkWashBackground(
    modifier: Modifier = Modifier,
    grainAlpha: Float = 0.04f,
    realmAura: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = WuxiaTheme.colors
    val grainBitmap = rememberPaperGrainImageBitmap()
    val grainBrush = remember(grainBitmap) {
        ShaderBrush(ImageShader(grainBitmap, TileMode.Repeated, TileMode.Repeated))
    }

    val resolvedGrainAlpha = if (palette.isDark) grainAlpha else grainAlpha * 1.4f
    val radialColor = (realmAura ?: palette.accentGold).copy(alpha = if (palette.isDark) 0.055f else 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.base)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val radialBrush = Brush.radialGradient(
                        colors = listOf(radialColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.72f
                    )
                    onDrawBehind {
                        drawRect(brush = radialBrush)
                        drawRect(brush = grainBrush, alpha = resolvedGrainAlpha)
                    }
                }
        )
        content()
    }
}

fun formatNumber(value: Number, useArabicNumerals: Boolean): String {
    val raw = value.toString()
    if (!useArabicNumerals) return raw
    val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString {
        for (ch in raw) {
            if (ch in '0'..'9') append(eastern[ch - '0'])
            else append(ch)
        }
    }
}
