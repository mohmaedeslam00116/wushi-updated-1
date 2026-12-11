package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.InnateTalentId
import com.example.data.model.InnateTalentSpec
import com.example.data.model.MeridianStage
import com.example.data.model.PhysiqueRarity
import com.example.data.model.RootCategory
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.TalentRarity
import com.example.domain.engine.BirthDestinyEngine
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
data class TalentRarityVisualStyle(
    val borderColor: Color,
    val badgeBg: Color,
    val cardTint: Color,
    val secondaryGlow: Color,
    val borderWidthDp: Float,
    val sealGlyph: String
)

@Composable
fun talentRarityStyle(rarity: TalentRarity): TalentRarityVisualStyle {
    val palette = WuxiaTheme.colors
    return when (rarity) {
        TalentRarity.MORTAL -> TalentRarityVisualStyle(
            borderColor = palette.textTertiary.copy(alpha = 0.52f),
            badgeBg = palette.textTertiary.copy(alpha = 0.14f),
            cardTint = palette.elevated,
            secondaryGlow = Color.Transparent,
            borderWidthDp = 0.8f,
            sealGlyph = "凡"
        )
        TalentRarity.UNCOMMON -> TalentRarityVisualStyle(
            borderColor = Color(0xFF34A873),
            badgeBg = Color(0xFF34A873).copy(alpha = 0.16f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFF34A873), 0.05f),
            secondaryGlow = Color(0xFF34A873).copy(alpha = 0.12f),
            borderWidthDp = 1.05f,
            sealGlyph = "良"
        )
        TalentRarity.RARE -> TalentRarityVisualStyle(
            borderColor = Color(0xFF3B9EFF),
            badgeBg = Color(0xFF3B9EFF).copy(alpha = 0.18f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFF3B9EFF), 0.07f),
            secondaryGlow = Color(0xFF3B9EFF).copy(alpha = 0.15f),
            borderWidthDp = 1.3f,
            sealGlyph = "灵"
        )
        TalentRarity.PROFOUND -> TalentRarityVisualStyle(
            borderColor = Color(0xFFA855F7),
            badgeBg = Color(0xFFA855F7).copy(alpha = 0.20f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFFA855F7), 0.09f),
            secondaryGlow = Color(0xFFA855F7).copy(alpha = 0.18f),
            borderWidthDp = 1.6f,
            sealGlyph = "玄"
        )
        TalentRarity.EARTH -> TalentRarityVisualStyle(
            borderColor = Color(0xFFD97706),
            badgeBg = Color(0xFFD97706).copy(alpha = 0.22f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFFD97706), 0.11f),
            secondaryGlow = Color(0xFFD97706).copy(alpha = 0.20f),
            borderWidthDp = 1.9f,
            sealGlyph = "地"
        )
        TalentRarity.HEAVEN -> TalentRarityVisualStyle(
            borderColor = Color(0xFFF5C542),
            badgeBg = Color(0xFFF5C542).copy(alpha = 0.24f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFFF5C542), 0.13f),
            secondaryGlow = Color(0xFFF5C542).copy(alpha = 0.24f),
            borderWidthDp = 2.2f,
            sealGlyph = "天"
        )
        TalentRarity.APEX -> TalentRarityVisualStyle(
            borderColor = Color(0xFFE63946),
            badgeBg = Color(0xFFFFD166).copy(alpha = 0.26f),
            cardTint = androidx.compose.ui.graphics.lerp(palette.elevated, Color(0xFFE63946), 0.15f),
            secondaryGlow = Color(0xFFE63946).copy(alpha = 0.28f),
            borderWidthDp = 2.6f,
            sealGlyph = "巅"
        )
    }
}

@Composable
fun TalentDetailDialog(
    spec: InnateTalentSpec,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val rStyle = talentRarityStyle(spec.rarity)
    val isApex = spec.rarity == TalentRarity.APEX

    WuxiaDialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("talent_detail_dialog"),
            contentAlignment = Alignment.Center
        ) {
            ScrollCard(
                accentColor = rStyle.borderColor,
                backgroundColor = palette.surface,
                showCorners = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(rStyle.secondaryGlow, Color.Transparent)
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SealStamp(text = rStyle.sealGlyph, size = 34.dp, rotationDeg = -5f)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.name(lang),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = rStyle.badgeBg,
                                border = BorderStroke(0.7.dp, rStyle.borderColor.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${spec.rarity.label(lang)} · x${spec.rarity.powerMultiplier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (lang == AppLanguage.ARABIC) spec.visibleDescAr else spec.visibleDescEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )

                    CloudDivider(color = rStyle.borderColor.copy(alpha = 0.55f))

                    val numericBonuses = buildList {
                        if (spec.cultivationSpeedMod > 0) add(if (lang == AppLanguage.ARABIC) "سرعة الزراعة +${(spec.cultivationSpeedMod * 100).toInt()}%" else "Cultivation +${(spec.cultivationSpeedMod * 100).toInt()}%")
                        if (spec.combatPowerMod > 0) add(if (lang == AppLanguage.ARABIC) "قوة القتال +${(spec.combatPowerMod * 100).toInt()}%" else "Combat +${(spec.combatPowerMod * 100).toInt()}%")
                        if (spec.breakthroughBonus > 0) add(if (lang == AppLanguage.ARABIC) "فرصة الاختراق +${(spec.breakthroughBonus * 100).toInt()}%" else "Breakthrough +${(spec.breakthroughBonus * 100).toInt()}%")
                        if (spec.alchemyBonus > 0) add(if (lang == AppLanguage.ARABIC) "نجاح الخيمياء +${(spec.alchemyBonus * 100).toInt()}%" else "Alchemy +${(spec.alchemyBonus * 100).toInt()}%")
                        if (spec.dodgeBonus > 0) add(if (lang == AppLanguage.ARABIC) "تفادي +${(spec.dodgeBonus * 100).toInt()}%" else "Dodge +${(spec.dodgeBonus * 100).toInt()}%")
                        if (spec.eventSuccessBonus > 0) add(if (lang == AppLanguage.ARABIC) "نجاح الأحداث +${(spec.eventSuccessBonus * 100).toInt()}%" else "Events +${(spec.eventSuccessBonus * 100).toInt()}%")
                        if (spec.smartsTrainingBonus > 0) add(if (lang == AppLanguage.ARABIC) "الذكاء +${spec.smartsTrainingBonus}" else "Smarts +${spec.smartsTrainingBonus}")
                        if (spec.healthTrainingBonus > 0) add(if (lang == AppLanguage.ARABIC) "الصحة +${spec.healthTrainingBonus}" else "Body +${spec.healthTrainingBonus}")
                        if (spec.deviationReduction > 0) add(if (lang == AppLanguage.ARABIC) "تثبيت التشي -${(spec.deviationReduction * 100).toInt()}%" else "Deviation -${(spec.deviationReduction * 100).toInt()}%")
                    }
                    if (numericBonuses.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.7.dp, semantic.positive.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = numericBonuses.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.positive,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    val fields = if (lang == AppLanguage.ARABIC) {
                        listOf(
                            "الأثر الميكانيكي" to spec.mechanicalEffectAr,
                            "شرط التفعيل" to spec.activationConditionAr,
                            "الحدود والعيوب" to spec.limitsAndFlawsAr,
                            "مسار التطور" to spec.evolutionPathAr,
                            "مع الجذر الروحي" to spec.rootInteractionAr,
                            "مع خطوط الطول" to spec.meridianInteractionAr,
                            "مع البنية الجسدية" to spec.physiqueInteractionAr,
                            "مع نجم المصير" to spec.fateStarInteractionAr,
                            "خيارات قصصية مفتوحة" to spec.unlockedOptionsAr
                        )
                    } else {
                        listOf(
                            "Mechanical Effect" to spec.mechanicalEffectEn,
                            "Activation Condition" to spec.activationConditionEn,
                            "Limits & Flaws" to spec.limitsAndFlawsEn,
                            "Evolution Path" to spec.evolutionPathEn,
                            "Root Interaction" to spec.rootInteractionEn,
                            "Meridian Interaction" to spec.meridianInteractionEn,
                            "Physique Interaction" to spec.physiqueInteractionEn,
                            "Fate Star Interaction" to spec.fateStarInteractionEn,
                            "Unlocked Options" to spec.unlockedOptionsEn
                        )
                    }

                    fields.forEach { (k, v) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (k.contains("الحدود") || k.contains("Limits")) semantic.warning else rStyle.borderColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = v,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }

                    WuxiaButton(
                        onClick = onDismiss,
                        text = if (lang == AppLanguage.ARABIC) "إغلاق" else "Close",
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("talent_detail_close_button")
                    )
                }
            }
        }
    }
}

@Composable
fun InnateTalentDetailCards(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val ids = remember(character.expansion.innateTalentIds, character.traits) {
        if (character.expansion.innateTalentIds.isNotEmpty()) {
            character.expansion.innateTalentIds
        } else {
            character.traits.map { InnateTalentId.fromTrait(it) }
        }
    }
    if (ids.isEmpty()) return

    var inspectedSpec by remember { mutableStateOf<InnateTalentSpec?>(null) }

    inspectedSpec?.let { spec ->
        TalentDetailDialog(spec = spec, onDismiss = { inspectedSpec = null })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("innate_talents_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> "المواهب الفطرية (اضغط لعرض التفاصيل)"
                AppLanguage.ENGLISH -> "Innate Talents (Tap for Dossier)"
                AppLanguage.CHINESE -> "先天命格天赋（点击查看详情）"
            },
            style = MaterialTheme.typography.titleMedium,
            color = palette.accentGold,
            modifier = Modifier.semantics { heading() }
        )
        ids.forEach { id ->
            val spec = BirthAndPhysiqueCatalog.specFor(id)
            SingleInnateTalentCard(
                spec = spec,
                lang = lang,
                onClick = { inspectedSpec = spec }
            )
        }
    }
}

@Composable
private fun SingleInnateTalentCard(
    spec: InnateTalentSpec,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val rStyle = talentRarityStyle(spec.rarity)
    val isApex = spec.rarity == TalentRarity.APEX

    Surface(
        shape = RoundedCornerShape(if (isApex) 14.dp else 11.dp),
        color = rStyle.cardTint,
        border = BorderStroke(rStyle.borderWidthDp.dp, rStyle.borderColor.copy(alpha = if (isApex) 0.92f else 0.72f)),
        shadowElevation = if (spec.rarity.tierOrder >= TalentRarity.EARTH.tierOrder) 3.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("talent_card_${spec.id.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isApex) {
                            listOf(
                                rStyle.secondaryGlow,
                                Color(0xFFFFD166).copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        } else {
                            listOf(rStyle.secondaryGlow, Color.Transparent)
                        }
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SealStamp(text = rStyle.sealGlyph, size = 26.dp, rotationDeg = -4f)
                    Column {
                        Text(
                            text = spec.name(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isApex) Color(0xFFFFD166) else palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = rStyle.badgeBg,
                            border = BorderStroke(0.5.dp, rStyle.borderColor.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = spec.rarity.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = if (lang == AppLanguage.ARABIC) "عرض تفاصيل الموهبة" else "Open talent details",
                    tint = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = if (lang == AppLanguage.ARABIC) spec.visibleDescAr else spec.visibleDescEn,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.surface.copy(alpha = 0.72f),
                border = BorderStroke(0.5.dp, rStyle.borderColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "التأثير الفعلي: ${spec.mechanicalEffectAr}"
                        } else {
                            "Mechanical Effect: ${spec.mechanicalEffectEn}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.positive,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "القيد: ${spec.limitsAndFlawsAr}"
                        } else {
                            "Limitation: ${spec.limitsAndFlawsEn}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.warning
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpecialResourcesAndCraftingCard(
    character: Character,
    onCraftSpecialRoot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val owned = character.expansion.specialResources

    WuxiaSurfaceCard(
        elevated = false,
        borderColor = palette.accentGold.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("special_root_crafting_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "الموارد النادرة وتشكيل الجذور التسعة"
                    AppLanguage.ENGLISH -> "Rare Resources & 9 Special Roots"
                    AppLanguage.CHINESE -> "奇珍异宝与九大特殊灵根"
                },
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )

            if (owned.isEmpty()) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "لا تملك موارد خاصة بعد. اجمعها من المسارات الـ ٩ الخاصة ومسار إيقاظ الجذر ومسارات البنيات السرية."
                    } else {
                        "No rare awakening reagents gathered yet. Obtain them through the 9 Special Root and Secret Physique arcs."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    owned.entries.filter { it.value > 0 }.forEach { (id, qty) ->
                        val spec = BirthAndPhysiqueCatalog.resourcesById[id]
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.5.dp, semantic.positive.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${spec?.name(lang) ?: id} ×${formatNumber(qty, arabicNumerals)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.positive,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            CloudDivider()

            BirthAndPhysiqueCatalog.specialRootRecipes.forEach { recipe ->
                val requiredIds = listOf(recipe.primaryResourceId) + recipe.supportingResourceIds
                val hasAllReagents = requiredIds.all { (owned[it] ?: 0) > 0 }
                val hasRealmAboveThree = character.cultivation.realm.order > 3
                val st = character.stats
                val hasAll150Stats = st.qi >= 150 && st.smarts >= 150 &&
                    st.looks >= 150 && st.reputation >= 150 && st.charisma >= 150
                val hasStats = st.health >= recipe.minBodyHealth &&
                    character.cultivation.comprehension >= recipe.minComprehension
                val hasDantian = character.expansion.dantian.dantianOpened
                val hasHarmoniousMeridians = character.expansion.meridianProfile.stage.order >=
                    com.example.data.model.MeridianStage.HARMONIOUS.order
                val alreadyHasThis = character.expansion.rootProfile.specialRootId == recipe.id
                val ready = hasRealmAboveThree && hasAll150Stats &&
                    hasAllReagents && hasStats && hasDantian && hasHarmoniousMeridians && !alreadyHasThis

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.elevated,
                    border = BorderStroke(
                        width = 0.6.dp,
                        color = if (alreadyHasThis || ready) semantic.positive.copy(alpha = 0.6f) else palette.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) recipe.nameAr else recipe.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = recipe.quality.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold
                            )
                        }
                        Text(
                            text = if (lang == AppLanguage.ARABIC) recipe.descAr else recipe.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            requiredIds.forEach { rid ->
                                val rSpec = BirthAndPhysiqueCatalog.resourcesById[rid]
                                val rName = rSpec?.name(lang) ?: rid
                                val hasItem = (owned[rid] ?: 0) > 0
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasItem) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = if (hasItem) semantic.positive else palette.textTertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = rName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasItem) semantic.positive else palette.textTertiary
                                    )
                                }
                            }
                        }
                        val gates = listOf(
                            hasRealmAboveThree to when (lang) {
                                AppLanguage.ARABIC -> "العالم > ٣ (الروح الوليدة+)"
                                AppLanguage.ENGLISH -> "Realm > 3 (Nascent Soul+)"
                                AppLanguage.CHINESE -> "境界>3(元婴及以上)"
                            },
                            hasAll150Stats to when (lang) {
                                AppLanguage.ARABIC -> "كل الإحصائيات الخمسة ١٥٠+"
                                AppLanguage.ENGLISH -> "All 5 Stats 150+"
                                AppLanguage.CHINESE -> "五维属性全150+"
                            },
                            hasDantian to when (lang) {
                                AppLanguage.ARABIC -> "الدانتيان مفتوح"
                                AppLanguage.ENGLISH -> "Dantian Open"
                                AppLanguage.CHINESE -> "丹田已辟"
                            },
                            hasHarmoniousMeridians to when (lang) {
                                AppLanguage.ARABIC -> "مسارات متناغمة (٣+)"
                                AppLanguage.ENGLISH -> "Harmonious+ Meridians"
                                AppLanguage.CHINESE -> "经脉融通(3阶+)"
                            },
                            hasStats to when (lang) {
                                AppLanguage.ARABIC -> "الجسد ${formatNumber(recipe.minBodyHealth, arabicNumerals)}+ / الاستيعاب ${formatNumber(recipe.minComprehension, arabicNumerals)}+"
                                AppLanguage.ENGLISH -> "Body ${formatNumber(recipe.minBodyHealth, arabicNumerals)}+ / Comp ${formatNumber(recipe.minComprehension, arabicNumerals)}+"
                                AppLanguage.CHINESE -> "体魄${formatNumber(recipe.minBodyHealth, arabicNumerals)}+ / 悟性${formatNumber(recipe.minComprehension, arabicNumerals)}+"
                            }
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            gates.forEach { (met, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = if (met) semantic.positive else semantic.warning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (met) semantic.positive else semantic.warning
                                    )
                                }
                            }
                        }
                        WuxiaButton(
                            onClick = { onCraftSpecialRoot(recipe.id) },
                            text = when {
                                alreadyHasThis -> when (lang) {
                                    AppLanguage.ARABIC -> "مُفعَّل حالياً"
                                    AppLanguage.ENGLISH -> "Active"
                                    AppLanguage.CHINESE -> "已激活"
                                }
                                lang == AppLanguage.ARABIC -> "تنفيذ طقس التشكيل"
                                lang == AppLanguage.ENGLISH -> "Forge Special Root"
                                else -> "凝炼特殊灵根"
                            },
                            enabled = ready,
                            showDisabledSeal = !ready && !alreadyHasThis,
                            variant = if (ready) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("craft_special_root_${recipe.id}")
                        )
                    }
                }
            }
        }
    }
}
