package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wuxialife.wushi.core.designsystem.R

val WuxiaDisplayFont = FontFamily(
    Font(R.font.noto_serif_sc, FontWeight.Normal),
    Font(R.font.noto_serif_sc, FontWeight.Medium),
    Font(R.font.noto_serif_sc, FontWeight.SemiBold),
    Font(R.font.noto_serif_sc, FontWeight.Bold)
)

val WuxiaBodyFont = FontFamily(
    Font(R.font.noto_sans_sc, FontWeight.Normal),
    Font(R.font.noto_sans_sc, FontWeight.Medium),
    Font(R.font.noto_sans_sc, FontWeight.SemiBold),
    Font(R.font.noto_sans_sc, FontWeight.Bold)
)

// Dedicated Cairo font family for Arabic so it never falls back to Chinese fonts
val ArabicCairoFont = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

// High-clarity open-counter dyslexia-friendly font (bundled via font-util)
val LexendFontFamily = FontFamily(
    Font(R.font.lexend, FontWeight.Normal),
    Font(R.font.lexend, FontWeight.Medium),
    Font(R.font.lexend, FontWeight.SemiBold),
    Font(R.font.lexend, FontWeight.Bold)
)

fun wuxiaTypography(
    isArabic: Boolean,
    palette: WuxiaPalette = DarkWuxiaPalette,
    textScale: Float = 1.0f,
    dyslexiaFriendly: Boolean = false
): Typography {
    val display = when {
        isArabic -> ArabicCairoFont
        dyslexiaFriendly -> LexendFontFamily
        else -> WuxiaDisplayFont
    }
    val body = when {
        isArabic -> ArabicCairoFont
        dyslexiaFriendly -> LexendFontFamily
        else -> WuxiaBodyFont
    }
    val scale = textScale.coerceIn(0.85f, 1.30f)
    val extraLs = if (dyslexiaFriendly && !isArabic) 0.35f else 0f
    val extraLh = if (dyslexiaFriendly) 2.5f else 0f
    fun ls(spVal: Float) = if (isArabic) 0.sp else (spVal + extraLs).sp
    fun sz(spVal: Float) = (spVal * scale).sp
    fun lh(spVal: Float) = ((spVal + extraLh) * scale).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = sz(32f),
            lineHeight = lh(40f),
            letterSpacing = ls(-0.25f),
            color = palette.accentGold
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = sz(26f),
            lineHeight = lh(34f),
            letterSpacing = ls(0f),
            color = palette.accentGold
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = sz(24f),
            lineHeight = lh(32f),
            letterSpacing = ls(0f),
            color = palette.textPrimary
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = sz(20f),
            lineHeight = lh(28f),
            letterSpacing = ls(0.1f),
            color = palette.textPrimary
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(18f),
            lineHeight = lh(26f),
            letterSpacing = ls(0.15f),
            color = palette.textPrimary
        ),
        titleMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(16f),
            lineHeight = lh(24f),
            letterSpacing = ls(0.15f),
            color = palette.textPrimary
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = sz(16f),
            lineHeight = lh(25f),
            letterSpacing = ls(0.25f),
            color = palette.textPrimary
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = sz(14f),
            lineHeight = lh(21f),
            letterSpacing = ls(0.2f),
            color = palette.textSecondary
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(14f),
            lineHeight = lh(20f),
            letterSpacing = ls(0.25f),
            color = palette.textPrimary
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = sz(11f),
            lineHeight = lh(16f),
            letterSpacing = ls(0.4f),
            color = palette.textTertiary
        )
    )
}

fun ornamentalNumeralStyle(
    isArabic: Boolean,
    palette: WuxiaPalette = DarkWuxiaPalette,
    dyslexiaFriendly: Boolean = false
): TextStyle = TextStyle(
    fontFamily = when {
        isArabic -> ArabicCairoFont
        dyslexiaFriendly -> LexendFontFamily
        else -> WuxiaDisplayFont
    },
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = if (isArabic) 0.sp else 0.5.sp,
    fontFeatureSettings = "tnum",
    color = palette.accentGold
)
