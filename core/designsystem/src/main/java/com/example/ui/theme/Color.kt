package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.Realm

// Layered Ink-Stone Backgrounds (Dark Mode - 0dp shadow, luminance-stepped)
val InkBase = Color(0xFF0A0A0A)
val InkSurface = Color(0xFF141210)
val InkElevated = Color(0xFF1E1A16)
val ScrollRollerWood = Color(0xFF2B241E)

// Warm Xuan-Paper Backgrounds (Light Mode for @Preview & theme parity)
val XuanLightBase = Color(0xFFF4EDE0)
val XuanLightSurface = Color(0xFFECE3D0)
val XuanLightElevated = Color(0xFFE2D6BE)
val XuanInkText = Color(0xFF221D18)
val XuanInkText75 = Color(0xCC221D18)
val XuanInkText55 = Color(0xBD221D18) // ~74% ink for >= 5.5:1 AA contrast on warm paper
val XuanGoldAccent = Color(0xFF7D5D0A)
val XuanGoldHairline = Color(0x529C7A16)

// Backwards-compatible aliases
val ObsidianBlack = InkBase
val InkSurfaceVariant = InkElevated

// Cinnabar Seal & Primary CTA Tokens
val CinnabarPrimary = Color(0xFFB3261E)
val CinnabarDeep = Color(0xFF7A0F0F)
val CinnabarBright = Color(0xFFC9382F)
val CrimsonPrimary = CinnabarPrimary
val CrimsonBright = CinnabarBright

val CinnabarGradientBrush = Brush.linearGradient(
    colors = listOf(CinnabarPrimary, CinnabarDeep)
)

val CinnabarVerticalBrush = Brush.verticalGradient(
    colors = listOf(CinnabarPrimary, CinnabarDeep)
)

// Antique Gold Accents & Hairlines
val AntiqueGold = Color(0xFFD4AF37)
val GoldGlow = Color(0xFFF0D57A)
val GoldSoftGlow = Color(0x38D4AF37)
val GoldHairline = Color(0x4DD4AF37) // 30% alpha #D4AF37
val GoldHairlineBorder = BorderStroke(0.5.dp, GoldHairline)

// Backwards-compatible aliases
val ImperialGold = AntiqueGold
val WarmGoldMuted = Color(0xFFB8962E)
val InkBorder = GoldHairline

// Rice Paper Text Hierarchy (all >= 4.5:1 AA against InkBase / InkSurface / InkElevated)
val RicePaper = Color(0xFFEDE6D3)       // 100% primary (~14.5:1 on InkSurface)
val RicePaper75 = Color(0xCFEDE6D3)     // ~81% secondary (~10.5:1 on InkElevated)
val RicePaper55 = Color(0xB3EDE6D3)     // ~70% tertiary (~7.3:1 on InkElevated)
val RicePaper80 = RicePaper75
val RicePaper60 = RicePaper55

// High-Contrast Text-Safe Semantic Tokens (>= 4.5:1 on dark & light surfaces)
val DangerTextDark = Color(0xFFF28B82)
val DangerTextLight = Color(0xFF9E1C16)
val PositiveTextLight = Color(0xFF0E6B63)
val WarningTextLight = Color(0xFF8A5200)

// Semantic Stat Colors
val QiJadeCyan = Color(0xFF3FB8AF)
val HealthCinnabar = CinnabarPrimary
val SmartsAmber = Color(0xFFE09F3E)
val LooksPlum = Color(0xFFA871EB)
val KarmaLight = Color(0xFFF2EDE0)
val KarmaDark = Color(0xFF1B1917)
val ReputationGold = AntiqueGold

// Backwards-compatible aliases
val HealthCrimson = HealthCinnabar
val QiAzure = QiJadeCyan
val LooksOrchid = LooksPlum
val JadeGreen = QiJadeCyan
val WarmEmber = Color(0xFFE57A35)

// Nine Cultivation Realm Aura Colors
val RealmBloodAura = Color(0xFFE36B5E)
val RealmQiAura = Color(0xFF3FB8AF)
val RealmFurnaceAura = Color(0xFFE57A35)
val RealmAnasravaAura = Color(0xFFE6DFC5)
val RealmGrainAura = Color(0xFF52B788)
val RealmOriginAura = Color(0xFFD4AF37)
val RealmStarsAura = Color(0xFF7D90E8)
val RealmSpiritAura = Color(0xFFA871EB)
val RealmProfoundAura = Color(0xFF8AE8DF)

fun Realm.auraColor(): Color = when (this) {
    Realm.QI_CONDENSATION -> RealmQiAura
    Realm.FOUNDATION_ESTABLISHMENT -> RealmBloodAura
    Realm.GOLDEN_CORE -> RealmOriginAura
    Realm.NASCENT_SOUL -> RealmFurnaceAura
    Realm.SPIRIT_SEVERING -> RealmSpiritAura
    Realm.VOID_REFINEMENT -> RealmStarsAura
    Realm.BODY_INTEGRATION -> RealmGrainAura
    Realm.MAHAYANA -> RealmAnasravaAura
    Realm.TRIBULATION_IMMORTAL -> RealmProfoundAura
}

@Immutable
data class WuxiaPalette(
    val isDark: Boolean,
    val base: Color,
    val surface: Color,
    val elevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentGold: Color,
    val hairline: Color,
    val cinnabar: Color,
    val cinnabarDeep: Color,
    val dangerText: Color,
    val positiveText: Color,
    val warningText: Color
)

val DarkWuxiaPalette = WuxiaPalette(
    isDark = true,
    base = InkBase,
    surface = InkSurface,
    elevated = InkElevated,
    textPrimary = RicePaper,
    textSecondary = RicePaper75,
    textTertiary = RicePaper55,
    accentGold = AntiqueGold,
    hairline = GoldHairline,
    cinnabar = CinnabarPrimary,
    cinnabarDeep = CinnabarDeep,
    dangerText = DangerTextDark,
    positiveText = QiJadeCyan,
    warningText = SmartsAmber
)

val LightXuanPalette = WuxiaPalette(
    isDark = false,
    base = XuanLightBase,
    surface = XuanLightSurface,
    elevated = XuanLightElevated,
    textPrimary = XuanInkText,
    textSecondary = XuanInkText75,
    textTertiary = XuanInkText55,
    accentGold = XuanGoldAccent,
    hairline = XuanGoldHairline,
    cinnabar = CinnabarPrimary,
    cinnabarDeep = CinnabarDeep,
    dangerText = DangerTextLight,
    positiveText = PositiveTextLight,
    warningText = WarningTextLight
)

@Immutable
data class WuxiaSemanticColors(
    val positive: Color,
    val danger: Color,
    val dangerText: Color,
    val warning: Color,
    val qi: Color,
    val charm: Color,
    val isColorblind: Boolean
)

val StandardSemanticColors = WuxiaSemanticColors(
    positive = QiJadeCyan,
    danger = HealthCinnabar,
    dangerText = DangerTextDark,
    warning = SmartsAmber,
    qi = QiJadeCyan,
    charm = LooksPlum,
    isColorblind = false
)

// Okabe-Ito high-contrast palette for deuteranopia/protanopia clarity
val ColorblindSemanticColors = WuxiaSemanticColors(
    positive = Color(0xFF56B4E9),
    danger = Color(0xFFD55E00),
    dangerText = Color(0xFFFF9E5E),
    warning = Color(0xFFF0E442),
    qi = Color(0xFF56B4E9),
    charm = Color(0xFFCC79A7),
    isColorblind = true
)

