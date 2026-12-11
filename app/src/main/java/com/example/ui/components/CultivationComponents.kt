package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.LearnedTechnique
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.Stage
import com.example.data.model.TechniqueInfo
import com.example.ui.animation.wuxiaShimmer
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaDisplayFont
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber

/**
 * Vertical "Ascending Mountain Path" across all 9 Cultivation Realms:
 * - Passed realms glow on the lower ridges
 * - Current realm & rank pulse at the active ridge marker
 * - Future realms appear as shrouded dark ink silhouettes
 */
@Composable
fun MountainPathLadder(
    currentRealm: Realm,
    currentStage: Stage,
    currentRank: Int,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val realms = Realm.entries.reversed() // Highest realm at summit
    val activeAura = currentRealm.auraColor()

    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "مسار القمم الصاعد"
                    AppLanguage.ENGLISH -> "Ascending Mountain Path"
                    AppLanguage.CHINESE -> "登峰问道阶"
                },
                style = MaterialTheme.typography.titleLarge,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                // Cached mountain spine + winding trail behind the realm nodes
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(start = 18.dp, top = 16.dp, bottom = 16.dp)
                        .clearAndSetSemantics {}
                        .drawWithCache {
                            val xTrail = 10.dp.toPx()
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            val trackStroke = 2.dp.toPx()
                            val activeStroke = 3.dp.toPx()
                            val currentRatio = (currentRealm.order.toFloat() / Realm.entries.size).coerceIn(0.08f, 1f)
                            val activeTopY = size.height * (1f - currentRatio)
                            onDrawBehind {
                                drawLine(
                                    color = palette.hairline,
                                    start = Offset(xTrail, 0f),
                                    end = Offset(xTrail, size.height),
                                    strokeWidth = trackStroke,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = activeAura,
                                    start = Offset(xTrail, size.height),
                                    end = Offset(xTrail, activeTopY),
                                    strokeWidth = activeStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    realms.forEach { realm ->
                        val isCurrent = realm == currentRealm
                        val isUnlocked = realm.order < currentRealm.order
                        val isLocked = realm.order > currentRealm.order
                        val realmAura = if (isCurrent && !palette.isDark) palette.accentGold else realm.auraColor()
                        val realmName = when (lang) {
                            AppLanguage.ARABIC -> realm.labelAr
                            AppLanguage.ENGLISH -> realm.labelEn
                            AppLanguage.CHINESE -> realm.labelZh
                        }
                        val daoName = when (lang) {
                            AppLanguage.ARABIC -> realm.dao.labelAr
                            AppLanguage.ENGLISH -> realm.dao.labelEn
                            AppLanguage.CHINESE -> realm.dao.labelZh
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Peak beacon node
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> realmAura.copy(alpha = 0.25f)
                                            isUnlocked -> palette.positiveText.copy(alpha = 0.16f)
                                            else -> palette.elevated
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLocked) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        text = realm.labelZh.take(1),
                                        fontFamily = WuxiaDisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) realmAura else palette.positiveText
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isCurrent -> palette.elevated
                                    isLocked -> palette.base.copy(alpha = 0.55f)
                                    else -> palette.surface
                                },
                                shadowElevation = 0.dp,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.dp else 0.5.dp,
                                    color = if (isCurrent) realmAura else palette.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${formatNumber(realm.order, arabicNumerals)}. $realmName",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = when {
                                                isCurrent -> realmAura
                                                isLocked -> palette.textTertiary
                                                else -> palette.textPrimary
                                            }
                                        )
                                        Text(
                                            text = if (isCurrent) {
                                                val sName = when (lang) {
                                                    AppLanguage.ARABIC -> currentStage.labelAr
                                                    AppLanguage.ENGLISH -> currentStage.labelEn
                                                    AppLanguage.CHINESE -> currentStage.labelZh
                                                }
                                                "$daoName · $sName (${formatNumber(currentRank, arabicNumerals)}/${formatNumber(9, arabicNumerals)})"
                                            } else daoName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textTertiary
                                        )
                                    }
                                    if (isCurrent) {
                                        Text(
                                            text = "★",
                                            color = palette.accentGold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Techniques grid with circular Mastery Rings and Canvas combo link connectors drawn
 * between cards whose IDs link via TechniqueInfo.combos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechniquesComboGrid(
    character: Character,
    allTechniques: List<TechniqueInfo>,
    onLearnTechnique: (TechniqueInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val learnedMap = character.techniques.associateBy { it.techniqueId }

    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_techniques),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "${formatNumber(character.techniques.size, arabicNumerals)}/${formatNumber(allTechniques.size, arabicNumerals)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.positiveText
                )
            }

            // Two-column paired rows with cached combo bridges when techniques combo together
            val rows = allTechniques.chunked(2)
            rows.forEach { pair ->
                val left = pair.getOrNull(0)
                val right = pair.getOrNull(1)
                val rowHasCombo = left != null && right != null && (right.id in left.combos || left.id in right.combos)

                Box(modifier = Modifier.fillMaxWidth()) {
                    if (rowHasCombo) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clearAndSetSemantics {}
                                .drawWithCache {
                                    val bridgeColor = palette.accentGold.copy(alpha = 0.72f)
                                    val strokeW = 2.4.dp.toPx()
                                    val start = Offset(size.width * 0.44f, size.height * 0.5f)
                                    val end = Offset(size.width * 0.56f, size.height * 0.5f)
                                    onDrawBehind {
                                        drawLine(
                                            color = bridgeColor,
                                            start = start,
                                            end = end,
                                            strokeWidth = strokeW,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tech ->
                            val learned = learnedMap[tech.id]
                            TechniqueMasteryCard(
                                tech = tech,
                                learned = learned,
                                comboTargets = tech.combos.mapNotNull { cid ->
                                    allTechniques.find { it.id == cid }?.name(lang)
                                },
                                canAffordLearn = character.stats.wealth >= 100L &&
                                    character.stats.qi >= tech.minQi &&
                                    character.stats.smarts >= tech.minSmarts,
                                onLearn = { onLearnTechnique(tech) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TechniqueMasteryCard(
    tech: TechniqueInfo,
    learned: LearnedTechnique?,
    comboTargets: List<String>,
    canAffordLearn: Boolean,
    onLearn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val ringColor = if (learned != null) palette.positiveText else palette.hairline

    Surface(
        modifier = modifier.wuxiaShimmer(
            enabled = learned != null && learned.proficiency >= 80,
            shimmerColor = palette.accentGold
        ),
        shape = RoundedCornerShape(12.dp),
        color = if (learned != null) palette.elevated else palette.surface,
        shadowElevation = 0.dp,
        border = BorderStroke(0.6.dp, if (learned != null) palette.positiveText.copy(alpha = 0.55f) else palette.hairline)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tech.name(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (learned != null) palette.accentGold else palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                // Circular Mastery Ring
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val stroke = 3.dp.toPx()
                                val trackStroke = Stroke(width = stroke)
                                val arcStroke = Stroke(width = stroke, cap = StrokeCap.Round)
                                val sweep = if (learned != null) 360f * (learned.proficiency / 100f).coerceIn(0.05f, 1f) else 0f
                                onDrawBehind {
                                    drawCircle(color = palette.hairline, style = trackStroke)
                                    if (learned != null) {
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = arcStroke
                                        )
                                    }
                                }
                            }
                    )
                    Text(
                        text = if (learned != null) formatNumber(learned.proficiency, arabicNumerals) else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (learned != null) palette.positiveText else palette.textTertiary
                    )
                }
            }

            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "القوة ${formatNumber(tech.power, arabicNumerals)} · تشي ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.ENGLISH -> "PWR ${formatNumber(tech.power, arabicNumerals)} · Qi ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.CHINESE -> "威力 ${formatNumber(tech.power, arabicNumerals)} · 真气 ${formatNumber(tech.qiCost, arabicNumerals)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )

            if (comboTargets.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(13.dp))
                    Text(
                        text = comboTargets.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (learned != null) {
                Text(
                    text = learned.masteryTier(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.positiveText,
                    fontWeight = FontWeight.Bold
                )
            } else {
                WuxiaButton(
                    onClick = onLearn,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "${formatNumber(100, arabicNumerals)} فضة · تشي ${formatNumber(tech.minQi, arabicNumerals)}+"
                        AppLanguage.ENGLISH -> "${formatNumber(100, arabicNumerals)} Ag · Qi ${formatNumber(tech.minQi, arabicNumerals)}+"
                        AppLanguage.CHINESE -> "${formatNumber(100, arabicNumerals)}银 · 真气 ${formatNumber(tech.minQi, arabicNumerals)}+"
                    },
                    variant = WuxiaButtonVariant.Secondary,
                    enabled = canAffordLearn,
                    showDisabledSeal = !canAffordLearn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("learn_technique_${tech.id}")
                )
            }
        }
    }
}

/**
 * Pure Compose Canvas Meridian & Acupoint silhouette showing unlocked meridian pathways,
 * 12 glowing acupoints, body purity, and Qi Deviation warning/treatment trigger.
 */
@Composable
fun MeridianBodySilhouette(
    cultivation: Cultivation,
    wealth: Long,
    onTreatDeviation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val hasDeviation = cultivation.deviation != QiDeviationSeverity.NONE

    val pulseAlpha: Float = if (reducedMotion) 0.85f else {
        val inf = rememberInfiniteTransition(label = "meridian_pulse")
        val a by inf.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
            label = "acupoint_glow"
        )
        a
    }

    val litCount = ((cultivation.meridians / 100f) * 12).toInt().coerceIn(1, 12)
    val silhouetteDesc = when (lang) {
        AppLanguage.ARABIC -> "خريطة المسارات: ${formatNumber(litCount, arabicNumerals)} من ١٢ نقطة مضاءة"
        AppLanguage.ENGLISH -> "Meridian map: ${formatNumber(litCount, arabicNumerals)} of 12 acupoints lit"
        AppLanguage.CHINESE -> "经脉穴位图：已点亮 ${formatNumber(litCount, arabicNumerals)} / 12 处穴位"
    }

    WuxiaSurfaceCard(
        borderColor = if (hasDeviation) palette.dangerText.copy(alpha = 0.7f) else palette.hairline,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "خريطة المسارات والنقاط الروحية"
                    AppLanguage.ENGLISH -> "Meridians & Acupoints"
                    AppLanguage.CHINESE -> "周天经脉穴位图"
                },
                style = MaterialTheme.typography.titleLarge,
                color = if (hasDeviation) palette.dangerText else palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 140.dp, height = 210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.base.copy(alpha = 0.6f))
                        .semantics { contentDescription = silhouetteDesc }
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val cx = w * 0.5f
                            val aura = if (hasDeviation) palette.dangerText else palette.positiveText
                            val bodyPath = Path().apply {
                                moveTo(cx - w * 0.14f, h * 0.27f)
                                lineTo(cx + w * 0.14f, h * 0.27f)
                                quadraticTo(cx + w * 0.34f, h * 0.54f, cx + w * 0.38f, h * 0.76f)
                                quadraticTo(cx + w * 0.26f, h * 0.88f, cx, h * 0.86f)
                                quadraticTo(cx - w * 0.26f, h * 0.88f, cx - w * 0.38f, h * 0.76f)
                                quadraticTo(cx - w * 0.34f, h * 0.54f, cx - w * 0.14f, h * 0.27f)
                                close()
                            }
                            val bodyStroke = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                            val spineStrokeW = 2.dp.toPx()
                            val lateralStrokeW = 1.1.dp.toPx()
                            val glowRadius = 9.dp.toPx().coerceAtLeast(1f)
                            val litPointRadius = 3.2.dp.toPx()
                            val unlitPointRadius = 2.6.dp.toPx()

                            val acupoints = listOf(
                                Offset(cx, h * 0.12f),
                                Offset(cx, h * 0.22f),
                                Offset(cx, h * 0.36f),
                                Offset(cx, h * 0.52f),
                                Offset(cx, h * 0.67f),
                                Offset(cx - w * 0.16f, h * 0.31f),
                                Offset(cx + w * 0.16f, h * 0.31f),
                                Offset(cx - w * 0.24f, h * 0.49f),
                                Offset(cx + w * 0.24f, h * 0.49f),
                                Offset(cx - w * 0.22f, h * 0.74f),
                                Offset(cx + w * 0.22f, h * 0.74f),
                                Offset(cx, h * 0.78f)
                            )
                            val unlockedCount = ((cultivation.meridians / 100f) * acupoints.size)
                                .toInt()
                                .coerceIn(1, acupoints.size)
                            val glowBrushes = acupoints.map { pt ->
                                Brush.radialGradient(
                                    colors = listOf(aura.copy(alpha = 0.7f), Color.Transparent),
                                    center = pt,
                                    radius = glowRadius
                                )
                            }

                            onDrawBehind {
                                drawCircle(
                                    color = palette.textTertiary.copy(alpha = 0.22f),
                                    radius = w * 0.12f,
                                    center = Offset(cx, h * 0.14f)
                                )
                                drawPath(bodyPath, color = palette.textTertiary.copy(alpha = 0.18f))
                                drawPath(bodyPath, color = palette.hairline, style = bodyStroke)

                                drawLine(
                                    color = aura.copy(alpha = 0.55f * pulseAlpha),
                                    start = Offset(cx, h * 0.12f),
                                    end = Offset(cx, h * 0.76f),
                                    strokeWidth = spineStrokeW,
                                    cap = StrokeCap.Round
                                )

                                for (i in 5 until unlockedCount.coerceAtMost(acupoints.size)) {
                                    drawLine(
                                        color = aura.copy(alpha = 0.35f),
                                        start = Offset(cx, h * 0.36f),
                                        end = acupoints[i],
                                        strokeWidth = lateralStrokeW
                                    )
                                }

                                acupoints.forEachIndexed { idx, pt ->
                                    if (idx < unlockedCount) {
                                        drawCircle(
                                            brush = glowBrushes[idx],
                                            radius = glowRadius,
                                            center = pt,
                                            alpha = pulseAlpha
                                        )
                                        drawCircle(color = palette.accentGold, radius = litPointRadius, center = pt)
                                    } else {
                                        drawCircle(color = InkBase.copy(alpha = 0.65f), radius = unlitPointRadius, center = pt)
                                    }
                                }
                            }
                        }
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBar(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "انفتاح المسارات"
                            AppLanguage.ENGLISH -> "Meridians"
                            AppLanguage.CHINESE -> "经脉贯通"
                        },
                        value = cultivation.meridians,
                        color = palette.positiveText,
                        icon = Icons.Default.Bolt,
                        maxValue = 100
                    )
                    StatBar(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "نقاء الجسد"
                            AppLanguage.ENGLISH -> "Body Purity"
                            AppLanguage.CHINESE -> "洗髓纯度"
                        },
                        value = cultivation.bodyPurity,
                        color = palette.accentGold,
                        icon = Icons.Default.AutoAwesome,
                        maxValue = 100
                    )
                    StatBar(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الفهم الروحي"
                            AppLanguage.ENGLISH -> "Comprehension"
                            AppLanguage.CHINESE -> "悟性灵犀"
                        },
                        value = cultivation.comprehension,
                        color = palette.warningText,
                        icon = Icons.Default.Psychology,
                        maxValue = 100
                    )
                    if (hasDeviation) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText, modifier = Modifier.size(16.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> cultivation.deviation.labelAr
                                    AppLanguage.ENGLISH -> cultivation.deviation.labelEn
                                    AppLanguage.CHINESE -> cultivation.deviation.labelZh
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.dangerText
                            )
                        }
                        WuxiaButton(
                            onClick = onTreatDeviation,
                            text = stringResource(R.string.qi_deviation_treat),
                            variant = WuxiaButtonVariant.Danger,
                            enabled = wealth >= 100L,
                            showDisabledSeal = wealth < 100L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meridian_treat_deviation")
                        )
                    } else {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "النقاط المضاءة: ${formatNumber(litCount, arabicNumerals)}/${formatNumber(12, arabicNumerals)}"
                                AppLanguage.ENGLISH -> "Acupoints Lit: ${formatNumber(litCount, arabicNumerals)}/${formatNumber(12, arabicNumerals)}"
                                AppLanguage.CHINESE -> "已点亮穴位：${formatNumber(litCount, arabicNumerals)}/${formatNumber(12, arabicNumerals)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.positiveText
                        )
                    }
                }
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun CultivationComponentsPreview() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MeridianBodySilhouette(
                cultivation = Cultivation(realm = Realm.QI_ACCUMULATION, meridians = 58, bodyPurity = 64, comprehension = 42),
                wealth = 200L,
                onTreatDeviation = {}
            )
        }
    }
}
