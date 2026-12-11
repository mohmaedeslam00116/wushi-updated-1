package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.LifeLogEntry
import com.example.data.model.Realm
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import kotlin.math.abs

private fun resolveDesignedPortraitRes(name: String): Int? {
    val n = name.trim().lowercase()
    return when {
        n in setOf("shen qingxiao", "شين تشينغشياو", "沈清霄", "shen wuji") -> R.drawable.portrait_shen_qingxiao
        n in setOf("su wanqing", "سو وان تشينغ", "苏婉清", "su yuerong") -> R.drawable.portrait_su_wanqing
        n in setOf("lin yuehan", "لين يوهان", "林月寒", "ye lingxi", "lin qingfeng", "mu lian") -> R.drawable.portrait_lin_yuehan
        n in setOf("gu chen", "غو تشين", "顾尘", "lu tiequan") -> R.drawable.portrait_gu_chen
        n in setOf("bai moxuan", "باي موشوان", "白墨轩", "bai yutang", "wen shizhong") -> R.drawable.portrait_bai_moxuan
        n in setOf("tie lang", "تيه لانغ", "铁狼", "zhao zhanying", "tang moyu") -> R.drawable.portrait_tie_lang
        else -> null
    }
}

private data class AvatarGenes(
    val faceVariant: Int,
    val hairVariant: Int,
    val eyeVariant: Int,
    val baseHairColor: Color,
    val skinTone: Color,
    val irisTint: Color
)

private fun sectOutfitColors(sectId: String?, realm: Realm, fallbackCinnabar: Color): Pair<Color, Color> {
    val primary = when {
        sectId == null -> Color(0xFF2B2825)
        sectId.contains("wudang", ignoreCase = true) -> Color(0xFF22364C)
        sectId.contains("shaolin", ignoreCase = true) -> Color(0xFF9C541A)
        sectId.contains("emei", ignoreCase = true) -> Color(0xFF6B283C)
        sectId.contains("beggar", ignoreCase = true) -> Color(0xFF4A433B)
        sectId.contains("tang", ignoreCase = true) -> Color(0xFF25443C)
        sectId.contains("kunlun", ignoreCase = true) -> Color(0xFF2B4A54)
        sectId.contains("huashan", ignoreCase = true) || sectId.contains("hua", ignoreCase = true) -> Color(0xFF3A2D4A)
        else -> fallbackCinnabar.copy(alpha = 0.85f)
    }
    val trim = when {
        realm.order >= 7 -> AntiqueGold
        realm.order >= 4 -> realm.auraColor()
        sectId?.contains("wudang", ignoreCase = true) == true -> Color(0xFFE5DFD0)
        else -> AntiqueGold.copy(alpha = 0.85f)
    }
    return primary to trim
}

private fun countEventScars(character: Character): Int {
    val scars = if (Trait.UGLY in character.traits) 1 else 0
    val flagScars = character.consequenceFlags.count {
        val id = it.id.lowercase()
        val desc = it.descriptionEn.lowercase()
        "scar" in id || "wound" in id || "scar" in desc || "wound" in desc
    }
    val logScars = character.lifeLog.count { entry ->
        val txt = "${entry.textEn} ${entry.textZh}".lowercase()
        "scar" in txt || "slash" in txt || "wounded" in txt || "伤疤" in txt || "重伤" in txt
    }
    return (scars + flagScars + if (logScars > 0) 1 else 0).coerceIn(0, 2)
}

/**
 * Pure Compose Canvas procedural Wuxia avatar generated deterministically from character seed,
 * dynamically reflecting realm aura, sect/realm outfit, event scars, idle breathing, and aging.
 */
@Composable
fun WuxiaAvatar(
    character: Character,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    inkFadeProgress: Float = 0f
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val aura = character.cultivation.realm.auraColor()
    val scarCount = remember(character.traits, character.consequenceFlags, character.lifeLog.size) {
        countEventScars(character)
    }
    val genes = remember(character.seed, character.name, character.cultivation.realm) {
        val h = abs((character.seed xor (character.name.hashCode().toLong() * 31L)))
        val hairColors = listOf(
            Color(0xFF141312),
            Color(0xFF1D2230),
            Color(0xFF33231B),
            Color(0xFF28201E)
        )
        val skinTones = listOf(
            Color(0xFFEBD9C3),
            Color(0xFFE4CCB0),
            Color(0xFFD9BC9C),
            Color(0xFFF0E2CE)
        )
        AvatarGenes(
            faceVariant = (h % 4).toInt(),
            hairVariant = ((h / 7) % 4).toInt(),
            eyeVariant = ((h / 19) % 4).toInt(),
            baseHairColor = hairColors[((h / 31) % hairColors.size).toInt()],
            skinTone = skinTones[((h / 53) % skinTones.size).toInt()],
            irisTint = if (character.cultivation.realm.order >= 6) aura else Color(0xFF1B1917)
        )
    }
    val (robePrimary, robeTrim) = remember(character.sectId, character.cultivation.realm, palette.cinnabar) {
        sectOutfitColors(character.sectId, character.cultivation.realm, palette.cinnabar)
    }
    val age = character.currentAge
    val agingFactor = ((age - 50).coerceAtLeast(0) / 26f).coerceIn(0f, 1f)
    val hairColor = lerp(genes.baseHairColor, Color(0xFFE8E4DC), agingFactor)
    val fade = inkFadeProgress.coerceIn(0f, 1f)

    // Subtle idle breathing pulse disabled when deceased, faded, or reduced-motion
    val breathingScale = if (!reducedMotion && character.isAlive && fade < 0.05f) {
        val inf = rememberInfiniteTransition(label = "avatar_breath_${character.id}")
        val s by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.022f,
            animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
            label = "avatar_breath_scale"
        )
        s
    } else 1.0f

    val avatarDescription = remember(character.name, character.cultivation.realm, character.isAlive, lang) {
        when (lang) {
            AppLanguage.ARABIC -> "صورة ${character.name} — ${character.cultivation.realm.labelAr}"
            AppLanguage.ENGLISH -> "${character.name} portrait — ${character.cultivation.realm.labelEn}"
            AppLanguage.CHINESE -> "${character.name} 头像 — ${character.cultivation.realm.labelZh}"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = avatarDescription }
            .clip(CircleShape)
            .background(palette.elevated)
            .border(
                width = if (character.cultivation.realm.order >= 5) 1.6.dp else 1.1.dp,
                color = lerp(aura.copy(alpha = 0.82f), InkBase.copy(alpha = 0.5f), fade),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        val portraitRes = remember(character.name) { resolveDesignedPortraitRes(character.name) }
        if (portraitRes != null) {
            val matrix = remember(fade) {
                ColorMatrix().apply { setToSaturation(1f - fade * 0.85f) }
            }
            Image(
                painter = painterResource(id = portraitRes),
                contentDescription = avatarDescription,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(matrix),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = breathingScale
                        scaleY = breathingScale
                        transformOrigin = TransformOrigin(0.5f, 0.85f)
                    }
            )
            if (fade > 0.05f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(InkBase.copy(alpha = fade * 0.55f))
                )
            }
        } else {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleY = breathingScale
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                }
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val cx = w * 0.5f
                    val circleClip = Path().apply { addOval(Rect(0f, 0f, w, h)) }
                    val bgBrush = Brush.verticalGradient(
                        listOf(
                            lerp(palette.surface, InkBase, fade),
                            lerp(palette.elevated, InkBase, fade)
                        )
                    )
                    val auraStrength = (0.22f + character.cultivation.realm.order * 0.04f) * (1f - fade * 0.8f)
                    val auraBrush = Brush.radialGradient(
                        colors = listOf(aura.copy(alpha = auraStrength), Color.Transparent),
                        center = Offset(cx, h * 0.44f),
                        radius = w * 0.56f
                    )
                    val mtn = Path().apply {
                        moveTo(0f, h * 0.86f)
                        lineTo(w * 0.24f, h * 0.64f)
                        lineTo(w * 0.52f, h * 0.77f)
                        lineTo(w * 0.80f, h * 0.59f)
                        lineTo(w, h * 0.84f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val resolvedHair = lerp(hairColor, InkBase, fade * 0.7f)
                    val backHair = if (character.gender == Gender.FEMALE || genes.hairVariant == 1 || genes.hairVariant == 3) {
                        Path().apply {
                            moveTo(cx - w * 0.27f, h * 0.38f)
                            quadraticTo(cx - w * 0.33f, h * 0.66f, cx - w * 0.24f, h * 0.86f)
                            lineTo(cx + w * 0.24f, h * 0.86f)
                            quadraticTo(cx + w * 0.33f, h * 0.66f, cx + w * 0.27f, h * 0.38f)
                            close()
                        }
                    } else null
                    val shoulders = Path().apply {
                        moveTo(w * 0.08f, h * 1.02f)
                        quadraticTo(w * 0.16f, h * 0.68f, cx - w * 0.11f, h * 0.64f)
                        lineTo(cx + w * 0.11f, h * 0.64f)
                        quadraticTo(w * 0.84f, h * 0.68f, w * 0.92f, h * 1.02f)
                        close()
                    }
                    val lapelLeft = Path().apply {
                        moveTo(cx - w * 0.13f, h * 0.64f)
                        lineTo(cx + w * 0.07f, h * 0.96f)
                    }
                    val lapelRight = Path().apply {
                        moveTo(cx + w * 0.13f, h * 0.64f)
                        lineTo(cx - w * 0.04f, h * 0.84f)
                    }
                    val facePath = Path().apply {
                        when (genes.faceVariant) {
                            0 -> addOval(Rect(cx - w * 0.19f, h * 0.24f, cx + w * 0.19f, h * 0.63f))
                            1 -> {
                                moveTo(cx, h * 0.24f)
                                quadraticTo(cx + w * 0.20f, h * 0.26f, cx + w * 0.19f, h * 0.45f)
                                lineTo(cx + w * 0.12f, h * 0.59f)
                                lineTo(cx, h * 0.64f)
                                lineTo(cx - w * 0.12f, h * 0.59f)
                                lineTo(cx - w * 0.19f, h * 0.45f)
                                quadraticTo(cx - w * 0.20f, h * 0.26f, cx, h * 0.24f)
                                close()
                            }
                            2 -> addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    rect = Rect(cx - w * 0.20f, h * 0.25f, cx + w * 0.20f, h * 0.62f),
                                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                                )
                            )
                            else -> {
                                moveTo(cx, h * 0.24f)
                                quadraticTo(cx + w * 0.22f, h * 0.26f, cx + w * 0.18f, h * 0.47f)
                                quadraticTo(cx + w * 0.11f, h * 0.60f, cx, h * 0.64f)
                                quadraticTo(cx - w * 0.11f, h * 0.60f, cx - w * 0.18f, h * 0.47f)
                                quadraticTo(cx - w * 0.22f, h * 0.26f, cx, h * 0.24f)
                                close()
                            }
                        }
                    }
                    val beard = if (character.gender == Gender.MALE && age >= 58) {
                        Path().apply {
                            moveTo(cx - w * 0.05f, h * 0.60f)
                            quadraticTo(cx, h * 0.74f, cx + w * 0.05f, h * 0.60f)
                            close()
                        }
                    } else null
                    val crown = Path().apply {
                        moveTo(cx - w * 0.21f, h * 0.38f)
                        quadraticTo(cx - w * 0.22f, h * 0.21f, cx, h * 0.20f)
                        quadraticTo(cx + w * 0.22f, h * 0.21f, cx + w * 0.21f, h * 0.38f)
                        quadraticTo(cx + w * 0.12f, h * 0.28f, cx, h * 0.31f)
                        quadraticTo(cx - w * 0.12f, h * 0.28f, cx - w * 0.21f, h * 0.38f)
                        close()
                    }
                    val fadeVeilBrush = if (fade > 0.02f) {
                        Brush.radialGradient(
                            colors = listOf(
                                InkBase.copy(alpha = fade * 0.65f),
                                InkBase.copy(alpha = fade * 0.92f)
                            ),
                            center = Offset(cx, h * 0.45f),
                            radius = w * 0.58f
                        )
                    } else null
                    val haloStroke = Stroke(width = 1.2.dp.toPx())
                    val lapelLeftStroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    val lapelRightStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    val mantleStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    val faceOutlineStroke = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
                    val sageEyeStroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
                    val outerHairlineStroke = Stroke(width = 0.7.dp.toPx())
                    val resolvedRobe = lerp(robePrimary, Color(0xFF1A1918), fade * 0.85f)
                    val resolvedTrim = lerp(robeTrim, Color(0xFF4F4B46), fade * 0.85f)
                    val resolvedSkin = lerp(genes.skinTone, Color(0xFF7D7871), fade * 0.85f)
                    val eyeColor = lerp(genes.irisTint, InkBase, fade * 0.7f)
                    val eyeY = h * 0.43f
                    val eyeDx = w * 0.078f

                    onDrawBehind {
                        clipPath(circleClip) {
                            drawRect(brush = bgBrush)
                            drawCircle(
                                brush = auraBrush,
                                radius = w * 0.56f,
                                center = Offset(cx, h * 0.44f)
                            )
                            if (character.cultivation.realm.order >= 4 && fade < 0.8f) {
                                drawCircle(
                                    color = aura.copy(alpha = 0.35f * (1f - fade)),
                                    radius = w * 0.36f,
                                    center = Offset(cx, h * 0.42f),
                                    style = haloStroke
                                )
                            }
                            drawPath(mtn, color = InkBase.copy(alpha = 0.32f + fade * 0.4f))
                            backHair?.let { drawPath(it, color = resolvedHair) }
                            drawPath(shoulders, color = resolvedRobe)
                            drawPath(lapelLeft, color = resolvedTrim, style = lapelLeftStroke)
                            drawPath(lapelRight, color = resolvedTrim.copy(alpha = 0.85f), style = lapelRightStroke)
                            if (character.cultivation.realm.order >= 5) {
                                drawArc(
                                    color = resolvedTrim.copy(alpha = 0.65f),
                                    startAngle = 20f,
                                    sweepAngle = 140f,
                                    useCenter = false,
                                    topLeft = Offset(cx - w * 0.25f, h * 0.56f),
                                    size = Size(w * 0.50f, h * 0.26f),
                                    style = mantleStroke
                                )
                            }
                            drawRect(
                                color = resolvedSkin.copy(alpha = 0.90f),
                                topLeft = Offset(cx - w * 0.07f, h * 0.56f),
                                size = Size(w * 0.14f, h * 0.12f)
                            )
                            drawPath(facePath, color = resolvedSkin)
                            drawPath(
                                facePath,
                                color = InkBase.copy(alpha = 0.55f),
                                style = faceOutlineStroke
                            )
                            when (genes.eyeVariant) {
                                0 -> {
                                    drawLine(eyeColor, Offset(cx - eyeDx - w * 0.03f, eyeY + 1.dp.toPx()), Offset(cx - eyeDx + w * 0.03f, eyeY - 1.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                    drawLine(eyeColor, Offset(cx + eyeDx - w * 0.03f, eyeY - 1.dp.toPx()), Offset(cx + eyeDx + w * 0.03f, eyeY + 1.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                }
                                1 -> {
                                    drawCircle(eyeColor, radius = w * 0.022f, center = Offset(cx - eyeDx, eyeY))
                                    drawCircle(eyeColor, radius = w * 0.022f, center = Offset(cx + eyeDx, eyeY))
                                }
                                2 -> {
                                    drawOval(eyeColor, topLeft = Offset(cx - eyeDx - w * 0.028f, eyeY - h * 0.015f), size = Size(w * 0.056f, h * 0.03f))
                                    drawOval(eyeColor, topLeft = Offset(cx + eyeDx - w * 0.028f, eyeY - h * 0.015f), size = Size(w * 0.056f, h * 0.03f))
                                }
                                else -> {
                                    drawArc(eyeColor, startAngle = 195f, sweepAngle = 150f, useCenter = false, topLeft = Offset(cx - eyeDx - w * 0.032f, eyeY - h * 0.015f), size = Size(w * 0.064f, h * 0.035f), style = sageEyeStroke)
                                    drawArc(eyeColor, startAngle = 195f, sweepAngle = 150f, useCenter = false, topLeft = Offset(cx + eyeDx - w * 0.032f, eyeY - h * 0.015f), size = Size(w * 0.064f, h * 0.035f), style = sageEyeStroke)
                                }
                            }
                            drawLine(resolvedHair, Offset(cx - eyeDx - w * 0.038f, eyeY - h * 0.045f), Offset(cx - eyeDx + w * 0.032f, eyeY - h * 0.058f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(resolvedHair, Offset(cx + eyeDx - w * 0.032f, eyeY - h * 0.058f), Offset(cx + eyeDx + w * 0.038f, eyeY - h * 0.045f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(InkBase.copy(alpha = 0.35f), Offset(cx, h * 0.45f), Offset(cx - w * 0.008f, h * 0.51f), strokeWidth = 0.9.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(InkBase.copy(alpha = 0.55f), Offset(cx - w * 0.042f, h * 0.555f), Offset(cx + w * 0.042f, h * 0.555f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                            if (Trait.BEAUTIFUL in character.traits || Trait.BEAUTIFUL in character.traits) {
                                val blush = HealthCinnabar.copy(alpha = 0.16f * (1f - fade))
                                drawCircle(blush, radius = w * 0.036f, center = Offset(cx - w * 0.105f, h * 0.495f))
                                drawCircle(blush, radius = w * 0.036f, center = Offset(cx + w * 0.105f, h * 0.495f))
                            }

                            if (age >= 50) {
                                val wrinkleAlpha = (0.28f + agingFactor * 0.35f) * (1f - fade * 0.4f)
                                val wrinkleColor = InkBase.copy(alpha = wrinkleAlpha)
                                drawLine(wrinkleColor, Offset(cx - w * 0.07f, h * 0.33f), Offset(cx + w * 0.07f, h * 0.33f), strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(wrinkleColor, Offset(cx - eyeDx - w * 0.045f, eyeY), Offset(cx - eyeDx - w * 0.07f, eyeY - h * 0.015f), strokeWidth = 0.7.dp.toPx())
                                drawLine(wrinkleColor, Offset(cx + eyeDx + w * 0.045f, eyeY), Offset(cx + eyeDx + w * 0.07f, eyeY - h * 0.015f), strokeWidth = 0.7.dp.toPx())
                                drawLine(wrinkleColor, Offset(cx - w * 0.075f, h * 0.51f), Offset(cx - w * 0.055f, h * 0.57f), strokeWidth = 0.8.dp.toPx())
                                drawLine(wrinkleColor, Offset(cx + w * 0.075f, h * 0.51f), Offset(cx + w * 0.055f, h * 0.57f), strokeWidth = 0.8.dp.toPx())
                                beard?.let { drawPath(it, color = resolvedHair.copy(alpha = 0.9f)) }
                            }

                            if (scarCount >= 1) {
                                val scarColor = lerp(HealthCinnabar.copy(alpha = 0.78f), InkBase.copy(alpha = 0.6f), fade)
                                drawLine(scarColor, Offset(cx + w * 0.04f, h * 0.38f), Offset(cx + w * 0.12f, h * 0.50f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            }
                            if (scarCount >= 2) {
                                val scarColor = lerp(HealthCinnabar.copy(alpha = 0.72f), InkBase.copy(alpha = 0.6f), fade)
                                drawLine(scarColor, Offset(cx - w * 0.11f, h * 0.48f), Offset(cx - w * 0.04f, h * 0.55f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                            }

                            drawPath(crown, color = resolvedHair)
                            when {
                                character.gender == Gender.FEMALE && genes.hairVariant % 2 == 0 -> {
                                    drawCircle(resolvedHair, radius = w * 0.085f, center = Offset(cx - w * 0.17f, h * 0.22f))
                                    drawCircle(resolvedHair, radius = w * 0.085f, center = Offset(cx + w * 0.17f, h * 0.22f))
                                    drawLine(resolvedTrim, Offset(cx - w * 0.24f, h * 0.19f), Offset(cx - w * 0.10f, h * 0.25f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                                    drawLine(resolvedTrim, Offset(cx + w * 0.24f, h * 0.19f), Offset(cx + w * 0.10f, h * 0.25f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                                }
                                genes.hairVariant == 2 -> {
                                    drawLine(resolvedTrim, Offset(cx - w * 0.20f, h * 0.31f), Offset(cx + w * 0.20f, h * 0.31f), strokeWidth = 2.0.dp.toPx(), cap = StrokeCap.Round)
                                }
                                else -> {
                                    drawCircle(resolvedHair, radius = w * 0.095f, center = Offset(cx, h * 0.165f))
                                    drawLine(resolvedTrim, Offset(cx - w * 0.15f, h * 0.15f), Offset(cx + w * 0.15f, h * 0.18f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                    if (Trait.GENIUS in character.traits) {
                                        drawCircle(lerp(Color(0xFF3FA88C), InkBase, fade), radius = w * 0.028f, center = Offset(cx, h * 0.165f))
                                    }
                                }
                            }
                            if (Trait.BRAVE in character.traits || Trait.AMBITIOUS in character.traits) {
                                val bandColor = lerp(HealthCinnabar.copy(alpha = 0.85f), InkBase, fade * 0.7f)
                                drawLine(bandColor, Offset(cx - w * 0.20f, h * 0.295f), Offset(cx + w * 0.20f, h * 0.295f), strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
                            }
                            fadeVeilBrush?.let { drawRect(brush = it) }
                        }
                        drawCircle(
                            color = palette.hairline,
                            radius = (w * 0.5f) - 2.dp.toPx(),
                            center = center,
                            style = outerHairlineStroke
                        )
                    }
                }
        )
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun WuxiaAvatarPreview() {
    val youngHero = Character(
        id = "av_1",
        name = "Lin Feng",
        gender = Gender.MALE,
        birthYear = 1120,
        currentAge = 22,
        seed = 44219L,
        sectId = "wudang",
        stats = Stats(qi = 75, health = 90),
        cultivation = Cultivation(realm = Realm.QI_ACCUMULATION, progress = 60)
    )
    val elderHeroine = Character(
        id = "av_2",
        name = "Su Qing",
        gender = Gender.FEMALE,
        birthYear = 1060,
        currentAge = 68,
        seed = 91823L,
        sectId = "emei",
        traits = listOf(Trait.UGLY),
        lifeLog = listOf(LifeLogEntry(45, "Took a sword scar defending the pass.", "", "")),
        cultivation = Cultivation(realm = Realm.GATHERING_STARS, progress = 80)
    )
    WuxiaPreviewBox {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            WuxiaAvatar(character = youngHero, size = 64.dp)
            WuxiaAvatar(character = elderHeroine, size = 64.dp)
            WuxiaAvatar(character = youngHero, size = 64.dp, inkFadeProgress = 0.72f)
        }
    }
}
