package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.FateStarId
import com.example.data.model.InnateTalentId
import com.example.data.model.MeridianStage
import com.example.data.model.RootElement
import com.example.data.model.StoryChoice
import com.example.data.model.StoryNode
import com.example.data.story.StoryCatalog
import com.example.domain.engine.BirthDestinyEngine
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.InkBorder
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenStoryView(
    character: Character,
    node: StoryNode,
    onSelectChoice: (nodeId: String, choiceId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Player cannot skip or back out of a surfaced destiny crossroads until a choice is committed
    BackHandler(enabled = true) {}

    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val birthEngine = remember { BirthDestinyEngine() }
    val arcDef = StoryCatalog.arcsById[node.arcId]
    val backdropInteraction = remember { MutableInteractionSource() }
    val sceneCategory = remember(node.id, node.arcId) { storySceneCategory(node) }
    val catTint = remember(sceneCategory) { eventCategoryTint(sceneCategory) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        catTint.copy(alpha = 0.14f),
                        palette.surface,
                        palette.base
                    )
                )
            )
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("full_screen_story_view"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Unified Wuxia/Xianxia scroll header matching EventDialog
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = catTint.copy(alpha = 0.50f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SealStamp(text = "章", size = 40.dp, rotationDeg = -5f)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        val bgLabel = when (lang) {
                            AppLanguage.ARABIC -> character.expansion.background.labelAr
                            AppLanguage.ENGLISH -> character.expansion.background.labelEn
                            AppLanguage.CHINESE -> character.expansion.background.labelZh
                        }
                        Text(
                            text = arcDef?.title(lang) ?: bgLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = node.title(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accentGold.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "العمر ${formatNumber(character.currentAge, arabicNumerals)} سنة"
                                        AppLanguage.ENGLISH -> "Age ${formatNumber(character.currentAge, arabicNumerals)}"
                                        AppLanguage.CHINESE -> "${formatNumber(character.currentAge, arabicNumerals)} 岁"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.base.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "المشهد ${formatNumber(node.nodeNumber, arabicNumerals)} / ${formatNumber(node.totalNodes, arabicNumerals)}"
                                        AppLanguage.ENGLISH -> "Chapter ${formatNumber(node.nodeNumber, arabicNumerals)} / ${formatNumber(node.totalNodes, arabicNumerals)}"
                                        AppLanguage.CHINESE -> "第 ${formatNumber(node.nodeNumber, arabicNumerals)} / ${formatNumber(node.totalNodes, arabicNumerals)} 幕"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "story_scene_illustration") {
                    ProceduralEventScene(
                        category = sceneCategory,
                        region = character.location.region,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_scene_illustration")
                    )
                }

                item(key = "story_body_scroll") {
                    ScrollCard(
                        accentColor = palette.accentGold,
                        backgroundColor = palette.surface.copy(alpha = 0.96f),
                        showCorners = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (node.presentCharacters.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    node.presentCharacters.forEach { person ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.elevated,
                                            border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.35f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = palette.accentGold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = person,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = palette.hairline)
                            }

                            val paragraphs = remember(node.id, lang) {
                                node.text(lang)
                                    .split("\n\n")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                            }
                            paragraphs.forEachIndexed { pIdx, para ->
                                Text(
                                    text = para,
                                    style = if (pIdx == 0) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                    color = if (pIdx == 0) palette.textPrimary else palette.textSecondary,
                                    fontWeight = if (pIdx == 1 && paragraphs.size >= 3) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                item(key = "story_choices_divider") {
                    CloudDivider(color = catTint.copy(alpha = 0.55f))
                }

                item(key = "story_choices_header") {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = palette.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مفترق القرار — اختر خطوتك"
                                AppLanguage.ENGLISH -> "Crossroads — Choose Your Course"
                                AppLanguage.CHINESE -> "命途抉择"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                node.choices.forEachIndexed { idx, choice ->
                    item(key = "choice_${choice.id}") {
                        val unmetReason = remember(character, choice, lang) {
                            evaluateChoiceBlocker(character, choice, birthEngine, lang)
                        }
                        val isEnabled = unmetReason == null
                        val hasCombat = choice.effects.triggerCombatEncounterId != null
                        val cardInteraction = remember { MutableInteractionSource() }
                        val badges = remember(choice, hasCombat, lang, arabicNumerals) {
                            buildChoiceBadges(choice, hasCombat, lang, arabicNumerals)
                        }

                        InkBorder(
                            borderColor = when {
                                !isEnabled -> palette.hairline
                                hasCombat -> CinnabarPrimary.copy(alpha = 0.72f)
                                else -> palette.accentGold.copy(alpha = 0.62f)
                            },
                            backgroundColor = when {
                                !isEnabled -> palette.surface.copy(alpha = 0.7f)
                                hasCombat -> CinnabarPrimary.copy(alpha = 0.12f)
                                else -> palette.elevated
                            },
                            strokeWidth = if (isEnabled) 1.0.dp else 0.7.dp,
                            cornerRadius = 10.dp,
                            contentPadding = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .alpha(if (isEnabled) 1f else 0.72f)
                                .wuxiaPressFeedback(interactionSource = cardInteraction, enabled = isEnabled)
                                .clickable(
                                    enabled = isEnabled,
                                    interactionSource = cardInteraction,
                                    indication = null,
                                    onClick = {
                                        feedback.sealPress()
                                        onSelectChoice(node.id, choice.id)
                                    }
                                )
                                .testTag("story_choice_${choice.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isEnabled) {
                                            if (hasCombat) CinnabarPrimary.copy(alpha = 0.24f) else palette.accentGold.copy(alpha = 0.16f)
                                        } else palette.surface,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when {
                                                    !isEnabled -> Icons.Default.Lock
                                                    hasCombat -> Icons.Default.Gavel
                                                    else -> Icons.Default.CheckCircle
                                                },
                                                contentDescription = null,
                                                tint = when {
                                                    !isEnabled -> palette.textTertiary
                                                    hasCombat -> CinnabarPrimary
                                                    else -> palette.accentGold
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${formatNumber(idx + 1, arabicNumerals)}. ${choice.text(lang)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isEnabled) palette.textPrimary else palette.textTertiary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (badges.isNotEmpty() || unmetReason != null) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        badges.forEach { badge ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.base.copy(alpha = 0.75f),
                                                border = BorderStroke(0.5.dp, palette.hairline)
                                            ) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (unmetReason != null) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.dangerText.copy(alpha = 0.12f),
                                                border = BorderStroke(0.5.dp, palette.dangerText.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = unmetReason,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.dangerText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
    }
}

private fun storySceneCategory(node: StoryNode): String {
    if (node.choices.any { it.effects.triggerCombatEncounterId != null }) return "combat"
    val id = node.arcId.lowercase()
    return when {
        id.contains("root") || id.contains("meridian") || id.contains("physique") || id.contains("alchemy") -> "cultivation"
        id.contains("fate") || id.contains("spirit") || id.contains("wanderer") || id.contains("temple") -> "spirit"
        id.contains("noble") || id.contains("merchant") || id.contains("scholar") || id.contains("disciple") -> "wealth"
        id.contains("bandit") || id.contains("sect") || id.contains("criminal") -> "combat"
        else -> "adventure"
    }
}

private fun buildChoiceBadges(
    choice: StoryChoice,
    hasCombat: Boolean,
    lang: AppLanguage,
    arabicNumerals: Boolean
): List<String> = buildList {
    if (hasCombat) {
        add(
            when (lang) {
                AppLanguage.ARABIC -> "مواجهة قتالية"
                AppLanguage.ENGLISH -> "Martial Clash"
                AppLanguage.CHINESE -> "触发战斗"
            }
        )
    }
    choice.minSilver?.let { s ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "${formatNumber(s, arabicNumerals)} فضة"
                AppLanguage.ENGLISH -> "${formatNumber(s, arabicNumerals)} Silver"
                AppLanguage.CHINESE -> "${formatNumber(s, arabicNumerals)} 银两"
            }
        )
    }
    choice.minSmarts?.let { v ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "ذكاء ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.ENGLISH -> "Smarts ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.CHINESE -> "悟性 ${formatNumber(v, arabicNumerals)}+"
            }
        )
    }
    choice.minHealth?.let { v ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "جسد ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.ENGLISH -> "Body ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.CHINESE -> "体魄 ${formatNumber(v, arabicNumerals)}+"
            }
        )
    }
    choice.minQi?.let { v ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "تشي ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.ENGLISH -> "Qi ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.CHINESE -> "真气 ${formatNumber(v, arabicNumerals)}+"
            }
        )
    }
    choice.minComprehension?.let { v ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "استيعاب ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.ENGLISH -> "Comprehension ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.CHINESE -> "灵悟 ${formatNumber(v, arabicNumerals)}+"
            }
        )
    }
    choice.minReputation?.let { v ->
        add(
            when (lang) {
                AppLanguage.ARABIC -> "سمعة ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.ENGLISH -> "Reputation ${formatNumber(v, arabicNumerals)}+"
                AppLanguage.CHINESE -> "声望 ${formatNumber(v, arabicNumerals)}+"
            }
        )
    }
}

private fun evaluateChoiceBlocker(
    character: Character,
    choice: StoryChoice,
    birthEngine: BirthDestinyEngine,
    lang: AppLanguage
): String? {
    if (choice.minSmarts != null && character.stats.smarts < choice.minSmarts) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب ذكاء ${choice.minSmarts}+ (لديك ${character.stats.smarts})"
            AppLanguage.ENGLISH -> "Requires Smarts ${choice.minSmarts}+"
            AppLanguage.CHINESE -> "需要悟性 ${choice.minSmarts}+"
        }
    }
    if (choice.minHealth != null && character.stats.health < choice.minHealth) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب جسد ${choice.minHealth}+ (لديك ${character.stats.health})"
            AppLanguage.ENGLISH -> "Requires Body ${choice.minHealth}+"
            AppLanguage.CHINESE -> "需要体魄 ${choice.minHealth}+"
        }
    }
    if (choice.minComprehension != null && character.cultivation.comprehension < choice.minComprehension) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب استيعاب ${choice.minComprehension}+"
            AppLanguage.ENGLISH -> "Requires Comprehension ${choice.minComprehension}+"
            AppLanguage.CHINESE -> "需要领悟 ${choice.minComprehension}+"
        }
    }
    if (choice.minQi != null && character.stats.qi < choice.minQi) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب تشي ${choice.minQi}+"
            AppLanguage.ENGLISH -> "Requires Qi ${choice.minQi}+"
            AppLanguage.CHINESE -> "需要真气 ${choice.minQi}+"
        }
    }
    if (choice.minSilver != null && character.stats.wealth < choice.minSilver) {
        return when (lang) {
            AppLanguage.ARABIC -> "تحتاج ${choice.minSilver} فضة"
            AppLanguage.ENGLISH -> "Needs ${choice.minSilver} Silver"
            AppLanguage.CHINESE -> "需要 ${choice.minSilver} 银两"
        }
    }
    if (choice.minReputation != null && character.stats.reputation < choice.minReputation) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب سمعة ${choice.minReputation}+"
            AppLanguage.ENGLISH -> "Requires Reputation ${choice.minReputation}+"
            AppLanguage.CHINESE -> "需要声望 ${choice.minReputation}+"
        }
    }
    if (choice.minRelationMeter != null && character.relationships.none { it.isAlive && it.meter >= choice.minRelationMeter }) {
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب علاقة حليف ${choice.minRelationMeter}+"
            AppLanguage.ENGLISH -> "Requires ally bond ${choice.minRelationMeter}+"
            AppLanguage.CHINESE -> "需要挚友羁绊 ${choice.minRelationMeter}+"
        }
    }
    if (choice.requiredTalentId != null) {
        val reqTalent = runCatching { InnateTalentId.valueOf(choice.requiredTalentId) }.getOrNull()
        val hasTalent = reqTalent != null && (
            reqTalent in character.expansion.innateTalentIds ||
                character.traits.any { it.name == reqTalent.name }
            )
        if (!hasTalent) {
            val name = reqTalent?.let { BirthAndPhysiqueCatalog.specFor(it).name(lang) } ?: choice.requiredTalentId
            return when (lang) {
                AppLanguage.ARABIC -> "يتطلب موهبة: $name"
                AppLanguage.ENGLISH -> "Requires talent: $name"
                AppLanguage.CHINESE -> "需要天赋：$name"
            }
        }
    }
    if (choice.requiredMeridianStage != null) {
        val reqStage = runCatching { MeridianStage.valueOf(choice.requiredMeridianStage) }.getOrNull()
        if (reqStage != null && character.expansion.meridianProfile.stage.order < reqStage.order) {
            return when (lang) {
                AppLanguage.ARABIC -> "يتطلب: ${reqStage.labelAr}"
                AppLanguage.ENGLISH -> "Requires: ${reqStage.labelEn}"
                AppLanguage.CHINESE -> "需要：${reqStage.labelZh}"
            }
        }
    }
    if (choice.requiredRootElements.isNotEmpty()) {
        val root = birthEngine.effectiveRootProfile(character)
        val matches = root.hasRoot() && choice.requiredRootElements.any { elName ->
            runCatching { RootElement.valueOf(elName) }.getOrNull() in root.elements
        }
        if (!matches) {
            return when (lang) {
                AppLanguage.ARABIC -> "يتطلب جذراً روحياً متوافقاً"
                AppLanguage.ENGLISH -> "Requires matching Spirit Root"
                AppLanguage.CHINESE -> "需要对应灵根"
            }
        }
    }
    if (choice.requiredPhysiqueId != null && character.expansion.specialPhysique?.physiqueId != choice.requiredPhysiqueId) {
        val physName = BirthAndPhysiqueCatalog.physiquesById[choice.requiredPhysiqueId]?.name(lang) ?: choice.requiredPhysiqueId
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب بنية: $physName"
            AppLanguage.ENGLISH -> "Requires physique: $physName"
            AppLanguage.CHINESE -> "需要体质：$physName"
        }
    }
    if (choice.requiredFateStar != null && character.expansion.fateStar?.name != choice.requiredFateStar) {
        val starName = runCatching { FateStarId.valueOf(choice.requiredFateStar).nameAr }.getOrDefault(choice.requiredFateStar)
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب نجم: $starName"
            AppLanguage.ENGLISH -> "Requires Fate Star"
            AppLanguage.CHINESE -> "需要命星"
        }
    }
    if (choice.requiredResourceId != null && (character.expansion.specialResources[choice.requiredResourceId] ?: 0) <= 0) {
        val resName = BirthAndPhysiqueCatalog.resourcesById[choice.requiredResourceId]?.let {
            if (lang == AppLanguage.ARABIC) it.nameAr else it.nameEn
        } ?: choice.requiredResourceId
        return when (lang) {
            AppLanguage.ARABIC -> "يتطلب مورد: $resName"
            AppLanguage.ENGLISH -> "Requires: $resName"
            AppLanguage.CHINESE -> "需要资源：$resName"
        }
    }
    if (choice.requiredFlag != null && character.consequenceFlags.none { it.id == choice.requiredFlag }) {
        return when (lang) {
            AppLanguage.ARABIC -> "شرط مسار سابق غير مكتمل"
            AppLanguage.ENGLISH -> "Prior path condition unmet"
            AppLanguage.CHINESE -> "前置条件未达成"
        }
    }
    return null
}
