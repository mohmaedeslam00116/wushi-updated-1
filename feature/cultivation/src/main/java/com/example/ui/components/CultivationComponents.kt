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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.CombatStatusEffect
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.LearnedTechnique
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.Stage
import com.example.data.model.TalentRarity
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
 * Pure combat techniques grid with Category, 7-Rarity, and Secret Arts filters,
 * circular Mastery Rings, dodge/status badges, and Canvas combo link connectors.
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
    val gameEngine = androidx.compose.runtime.remember { com.example.domain.engine.GameEngine() }
    var selectedCategory by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.data.model.TechniqueCategory?>(null)
    }
    var selectedRarity by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<TalentRarity?>(null)
    }
    var secretOnly by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }

    val filteredTechniques = androidx.compose.runtime.remember(
        allTechniques,
        selectedCategory,
        selectedRarity,
        secretOnly
    ) {
        allTechniques.filter { tech ->
            val catOk = selectedCategory == null || tech.category.equals(selectedCategory!!.name, ignoreCase = true)
            val rarityOk = selectedRarity == null || tech.rarity == selectedRarity
            val secretOk = !secretOnly || tech.isSecret
            catOk && rarityOk && secretOk
        }
    }

    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "موسوعة التقنيات القتالية (١٢٠)"
                        AppLanguage.ENGLISH -> "Combat Techniques Compendium (120)"
                        AppLanguage.CHINESE -> "战斗武学秘籍 (120)"
                    },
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

            // Category filter chips
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                androidx.compose.material3.FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الكل"
                                AppLanguage.ENGLISH -> "All"
                                AppLanguage.CHINESE -> "全部"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = com.example.ui.theme.CinnabarPrimary,
                        selectedLabelColor = com.example.ui.theme.RicePaper,
                        containerColor = palette.elevated,
                        labelColor = palette.textSecondary
                    )
                )
                com.example.data.model.TechniqueCategory.entries.forEach { cat ->
                    val label = when (lang) {
                        AppLanguage.ARABIC -> cat.labelAr
                        AppLanguage.ENGLISH -> cat.labelEn
                        AppLanguage.CHINESE -> cat.labelZh
                    }
                    androidx.compose.material3.FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = com.example.ui.theme.CinnabarPrimary,
                            selectedLabelColor = com.example.ui.theme.RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        )
                    )
                }
                androidx.compose.material3.FilterChip(
                    selected = secretOnly,
                    onClick = { secretOnly = !secretOnly },
                    label = {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تقنيات سرية فقط"
                                AppLanguage.ENGLISH -> "Secret Arts Only"
                                AppLanguage.CHINESE -> "仅隐世秘术"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF7B2CBF),
                        selectedLabelColor = com.example.ui.theme.RicePaper,
                        containerColor = palette.elevated,
                        labelColor = palette.textSecondary
                    ),
                    modifier = Modifier.testTag("tech_filter_secret")
                )
            }

            // 7-Rarity filter chips
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                androidx.compose.material3.FilterChip(
                    selected = selectedRarity == null,
                    onClick = { selectedRarity = null },
                    label = {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) "كل الندرات (٧)" else "All Rarities (7)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentGold,
                        selectedLabelColor = InkBase,
                        containerColor = palette.elevated,
                        labelColor = palette.textSecondary
                    )
                )
                TalentRarity.entries.forEach { rarity ->
                    val rStyle = talentRarityStyle(rarity)
                    androidx.compose.material3.FilterChip(
                        selected = selectedRarity == rarity,
                        onClick = { selectedRarity = if (selectedRarity == rarity) null else rarity },
                        label = { Text(rarity.label(lang), style = MaterialTheme.typography.labelSmall) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = rStyle.borderColor,
                            selectedLabelColor = InkBase,
                            containerColor = palette.elevated,
                            labelColor = rStyle.borderColor
                        ),
                        modifier = Modifier.testTag("tech_rarity_filter_${rarity.name.lowercase()}")
                    )
                }
            }

            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "عرض ${formatNumber(filteredTechniques.size, arabicNumerals)} من ${formatNumber(allTechniques.size, arabicNumerals)} تقنية قتالية (ترفع إجمالي القوة فقط)"
                } else {
                    "Showing ${filteredTechniques.size}/${allTechniques.size} pure combat techniques (boosts Total Power)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )

            // Two-column paired rows with cached combo bridges when techniques combo together
            val pageSize = 6
    val totalPages = ((filteredTechniques.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    var currentPage by androidx.compose.runtime.saveable.rememberSaveable(filteredTechniques.size) { androidx.compose.runtime.mutableIntStateOf(0) }
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val pagedTechniques = filteredTechniques.drop(safePage * pageSize).take(pageSize)

    // Separated Player-Created Techniques Section
    if (character.expansion.customTechniques.isNotEmpty() || character.cultivation.realm.order >= 4) {
        WuxiaSurfaceCard(
            borderColor = palette.accentGold.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "تقنياتك الخاصة المصنوعة (منفصلة عن تقنيات اللعبة)" else "Your Custom Techniques (Separated)",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accentGold
                )
                if (character.expansion.customTechniques.isEmpty()) {
                    val cdLeft = (character.expansion.customTechniqueCooldownUntilAge - character.currentAge).coerceAtLeast(0)
                    Text(
                        text = if (cdLeft > 0) {
                            if (lang == AppLanguage.ARABIC) "متبقي $cdLeft سنة لصناعة تقنية جديدة (انتظار 50 سنة)." else "$cdLeft years until next custom technique."
                        } else {
                            if (lang == AppLanguage.ARABIC) "وصلتَ إلى العالم ${character.cultivation.realm.order} — يمكنك ابتكار تقنية خاصة بحد أقصى عالمين أعلى من عالمك." else "Realm ${character.cultivation.realm.order} reached — you can forge a custom technique up to +2 realms."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                } else {
                    character.expansion.customTechniques.forEach { ct ->
                        Text(
                            text = "• ${ct.name(lang)} (${ct.rarity.label(lang)}) — ${if (lang == AppLanguage.ARABIC) ct.specialEffectAr else ct.specialEffectEn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.TextButton(
            onClick = { if (safePage > 0) currentPage = safePage - 1 },
            enabled = safePage > 0
        ) {
            Text(if (lang == AppLanguage.ARABIC) "السابق" else "Prev")
        }
        Text(
            text = if (lang == AppLanguage.ARABIC) "صفحة ${safePage + 1} / $totalPages (٦ تقنيات)" else "Page ${safePage + 1} / $totalPages",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accentGold
        )
        androidx.compose.material3.TextButton(
            onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
            enabled = safePage < totalPages - 1
        ) {
            Text(if (lang == AppLanguage.ARABIC) "التالي" else "Next")
        }
    }

    val rows = pagedTechniques.chunked(2)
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
                            val cost = gameEngine.techniqueSilverCost(tech, character)
                            val blocker = gameEngine.techniqueLearnBlocker(character, tech)
                            TechniqueMasteryCard(
                                tech = tech,
                                character = character,
                                learned = learned,
                                cost = cost,
                                blocker = blocker,
                                comboTargets = tech.combos.mapNotNull { cid ->
                                    allTechniques.find { it.id == cid }?.name(lang)
                                },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TechniqueMasteryCard(
    tech: TechniqueInfo,
    character: Character,
    learned: LearnedTechnique?,
    cost: Long,
    blocker: String?,
    comboTargets: List<String>,
    onLearn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val rStyle = talentRarityStyle(tech.rarity)
    val isApex = tech.rarity == TalentRarity.APEX
    val ringColor = if (learned != null) palette.positiveText else rStyle.borderColor.copy(alpha = 0.7f)
    val isSectTech = tech.style.startsWith("sect_")
    val isOwnSect = isSectTech && character.sectId == tech.style
    val catEnum = com.example.data.model.TechniqueCategory.entries.find {
        it.name.equals(tech.category, ignoreCase = true)
    }
    val catLabel = when (lang) {
        AppLanguage.ARABIC -> catEnum?.labelAr ?: tech.category
        AppLanguage.ENGLISH -> catEnum?.labelEn ?: tech.category
        AppLanguage.CHINESE -> catEnum?.labelZh ?: tech.category
    }

    val accessBadge = when {
        isOwnSect -> when (lang) {
            AppLanguage.ARABIC -> "مجاني لطائفتك"
            AppLanguage.ENGLISH -> "Own Sect · Free"
            AppLanguage.CHINESE -> "本门免费"
        }
        isSectTech -> when (lang) {
            AppLanguage.ARABIC -> "حصرية لطائفة"
            AppLanguage.ENGLISH -> "Sect Exclusive"
            AppLanguage.CHINESE -> "门派秘传"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "${formatNumber(cost, arabicNumerals)} فضة"
            AppLanguage.ENGLISH -> "${formatNumber(cost, arabicNumerals)} Ag"
            AppLanguage.CHINESE -> "${formatNumber(cost, arabicNumerals)}银"
        }
    }

    val blockerHint = when (blocker) {
        "SECT_LOCKED" -> when (lang) {
            AppLanguage.ARABIC -> "حصرية للطائفة المالكة"
            AppLanguage.ENGLISH -> "Requires Sect Membership"
            AppLanguage.CHINESE -> "需加入对应门派"
        }
        "SECT_RANK_LOCKED" -> when (lang) {
            AppLanguage.ARABIC -> "يتطلب ترقية في الطائفة"
            AppLanguage.ENGLISH -> "Higher Sect Rank"
            AppLanguage.CHINESE -> "需更高门派位阶"
        }
        "NO_ROOT" -> when (lang) {
            AppLanguage.ARABIC -> "يتطلب جذراً روحياً"
            AppLanguage.ENGLISH -> "Needs Spiritual Root"
            AppLanguage.CHINESE -> "需具备灵根"
        }
        "MERIDIAN_CLOSED" -> when (lang) {
            AppLanguage.ARABIC -> "يتطلب فتح المسارات"
            AppLanguage.ENGLISH -> "Open Meridians First"
            AppLanguage.CHINESE -> "需先打通经脉"
        }
        "MERIDIAN_HARMONIOUS" -> when (lang) {
            AppLanguage.ARABIC -> "يتطلب مسارات متناغمة"
            AppLanguage.ENGLISH -> "Needs Harmonious Meridians"
            AppLanguage.CHINESE -> "需融通经脉"
        }
        "STATS" -> when (lang) {
            AppLanguage.ARABIC -> "تشي ${formatNumber(tech.minQi, arabicNumerals)}+ · ذكاء ${formatNumber(tech.minSmarts, arabicNumerals)}+"
            AppLanguage.ENGLISH -> "Qi ${formatNumber(tech.minQi, arabicNumerals)}+ · Smarts ${formatNumber(tech.minSmarts, arabicNumerals)}+"
            AppLanguage.CHINESE -> "真气${formatNumber(tech.minQi, arabicNumerals)}+ · 智慧${formatNumber(tech.minSmarts, arabicNumerals)}+"
        }
        "SILVER" -> when (lang) {
            AppLanguage.ARABIC -> "نقص الفضة (${formatNumber(cost, arabicNumerals)})"
            AppLanguage.ENGLISH -> "Need ${formatNumber(cost, arabicNumerals)} Ag"
            AppLanguage.CHINESE -> "银两不足 (${formatNumber(cost, arabicNumerals)})"
        }
        else -> null
    }

    Surface(
        modifier = modifier.wuxiaShimmer(
            enabled = isApex || (learned != null && learned.proficiency >= 80),
            shimmerColor = if (isApex) Color(0xFFFFD166) else rStyle.borderColor
        ),
        shape = RoundedCornerShape(if (isApex) 14.dp else 12.dp),
        color = if (learned != null) palette.elevated else rStyle.cardTint,
        shadowElevation = 0.dp,
        border = BorderStroke(
            if (learned != null) 1.2.dp else rStyle.borderWidthDp.dp,
            if (learned != null) palette.positiveText.copy(alpha = 0.72f) else rStyle.borderColor.copy(alpha = 0.72f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = rStyle.badgeBg,
                            border = BorderStroke(0.5.dp, rStyle.borderColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = tech.rarity.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (tech.isSecret) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFF7B2CBF).copy(alpha = 0.22f),
                                border = BorderStroke(0.5.dp, Color(0xFFC77DFF))
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "سرية" else "Secret",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE0AAFF),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = tech.name(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (learned != null) palette.accentGold else palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$catLabel · $accessBadge",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSectTech && !isOwnSect) palette.warningText else palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        text = if (learned != null) formatNumber(learned.proficiency, arabicNumerals) else rStyle.sealGlyph,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (learned != null) palette.positiveText else rStyle.borderColor
                    )
                }
            }

            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "هجوم ${formatNumber(tech.power, arabicNumerals)} · تشي ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.ENGLISH -> "PWR ${formatNumber(tech.power, arabicNumerals)} · Qi ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.CHINESE -> "威力 ${formatNumber(tech.power, arabicNumerals)} · 真气 ${formatNumber(tech.qiCost, arabicNumerals)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )

            // Dodge & Status Effect pills
            if (tech.dodgeBonus > 0.0 || tech.statusEffect != null) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (tech.dodgeBonus > 0.0) {
                        val dodgePct = (tech.dodgeBonus * 100).toInt()
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF00B4D8).copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, Color(0xFF48CAE4))
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "تفادٍ +$dodgePct%" else "Dodge +$dodgePct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF90E0EF),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    tech.statusEffect?.let { status ->
                        val chancePct = (tech.statusChance * 100).toInt()
                        val stColor = when (status) {
                            com.example.data.model.CombatStatusEffect.BURN -> Color(0xFFFF6B35)
                            com.example.data.model.CombatStatusEffect.BLEED -> Color(0xFFE63946)
                            com.example.data.model.CombatStatusEffect.FREEZE -> Color(0xFF4CC9F0)
                            com.example.data.model.CombatStatusEffect.STUN -> Color(0xFFFFBE0B)
                            com.example.data.model.CombatStatusEffect.POISON -> Color(0xFF80ED99)
                            com.example.data.model.CombatStatusEffect.SHIELD -> Color(0xFFA8DADC)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, stColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "${status.label(lang)} $chancePct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = stColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Rich Technique Description
            Text(
                text = tech.description(lang),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            tech.buff?.takeIf { it.isNotBlank() }?.let { buffText ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.positiveText, modifier = Modifier.size(13.dp))
                    Text(
                        text = buffText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.positiveText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            tech.debuff?.takeIf { it.isNotBlank() }?.let { debuffText ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText, modifier = Modifier.size(13.dp))
                    Text(
                        text = debuffText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dangerText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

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
                val buttonText = blockerHint ?: when (lang) {
                    AppLanguage.ARABIC -> if (cost == 0L) "تعلّم مجاناً" else "تعلّم (${formatNumber(cost, arabicNumerals)} فضة)"
                    AppLanguage.ENGLISH -> if (cost == 0L) "Learn Free" else "Learn (${formatNumber(cost, arabicNumerals)} Ag)"
                    AppLanguage.CHINESE -> if (cost == 0L) "免费研习" else "研习 (${formatNumber(cost, arabicNumerals)}银)"
                }
                WuxiaButton(
                    onClick = onLearn,
                    text = buttonText,
                    variant = if (blocker == null) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                    enabled = blocker == null,
                    showDisabledSeal = blocker != null,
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
                cultivation = Cultivation(realm = Realm.FOUNDATION_ESTABLISHMENT, meridians = 58, bodyPurity = 64, comprehension = 42),
                wealth = 200L,
                onTreatDeviation = {}
            )
        }
    }
}
