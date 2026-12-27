package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.PersonalityAxis
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.abs

/**
 * WP-E (AI Phase 1): sect goals/moves + diplomacy, for the activities
 * sects UI.
 *
 * Read-only over [Character]: renders from `character.expansion.ai` —
 * each [SectAgentState] (last strategic move whispered as a hint,
 * ambition target, attention fixed on the player, institutional stats,
 * dominant doctrine) and the `diplomacy` map ("sectA|sectB" -> -100..100)
 * as allied / friendly / neutral / hostile / war relations. A relation
 * also reads as war when either side's last move was DECLARE_WAR aimed
 * at the other, whatever the score says.
 *
 * The allied/hostile/war chips are working filters over the relations
 * list, not decoration. Embeddable plain [Column] (not a lazy list);
 * [sects] only resolves sect ids to localized names.
 */
@Composable
fun SectDiplomacySection(
    character: Character,
    sects: List<SectInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val ai = character.expansion.ai

    var filter by remember(character.id) { mutableStateOf(DiplomacyFilter.ALL) }
    var showAllRelations by remember(character.id) { mutableStateOf(false) }

    val sectNames = remember(sects, lang) { sects.associate { it.id to it.name(lang) } }
    fun sectName(id: String): String = sectNames[id] ?: humanizeSectDiplomacyId(id)

    val orderedAgents = remember(ai.sectAgents, character.sectId) {
        ai.sectAgents.sortedWith(
            compareByDescending<SectAgentState> { it.sectId == character.sectId }
                .thenByDescending { it.playerAttention }
                .thenByDescending { it.influence }
        )
    }

    val relations = remember(ai.diplomacy, ai.sectAgents) {
        ai.diplomacy.entries.mapNotNull { (key, score) ->
            val parts = key.split("|")
            if (parts.size != 2 || parts.any { it.isBlank() }) return@mapNotNull null
            val (a, b) = parts
            val atWar = ai.sectAgents.any { agent ->
                agent.lastMove.equals("DECLARE_WAR", ignoreCase = true) &&
                    ((agent.sectId == a && agent.ambitionTargetId == b) ||
                        (agent.sectId == b && agent.ambitionTargetId == a))
            }
            SectRelation(a, b, score.coerceIn(-100, 100), atWar)
        }.sortedWith(
            compareByDescending<SectRelation> { it.atWar }
                .thenByDescending { abs(it.score) }
        )
    }
    val filteredRelations = remember(relations, filter) {
        relations.filter { filter.accepts(it) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sect_diplomacy_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "盟", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = sectDiplomacyTri(lang, "Sect Moves & Diplomacy", "تحركات الطوائف والدبلوماسية", "门派动向与外交"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = sectDiplomacyTri(
                        lang,
                        "What the great sects are doing — and how they stand with each other.",
                        "ما تفعله الطوائف الكبرى — وكيف تقف كل منها تجاه الأخرى.",
                        "各大门派的动向——以及彼此之间的关系。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        if (orderedAgents.isEmpty()) {
            EmptyState(
                title = sectDiplomacyTri(lang, "The Sects Have Not Stirred", "الطوائف لم تتحرك بعد", "各派尚未有动静"),
                message = sectDiplomacyTri(
                    lang,
                    "When sects recruit, raid, court, or declare war, their moves and alliances will be charted here.",
                    "حين تستقطب الطوائف أو تغير أو تتودد أو تعلن الحرب، ستُرسم تحركاتها وتحالفاتها هنا.",
                    "当各派招徒、突袭、拉拢或宣战时，其动向与盟约将在此呈现。"
                ),
                sealChar = "派"
            )
        } else {
            orderedAgents.forEach { agent ->
                SectAgentCard(
                    agent = agent,
                    sectName = sectName(agent.sectId),
                    ambitionName = agent.ambitionTargetId
                        .takeIf { it.isNotBlank() }
                        ?.let { sectName(it) },
                    isPlayerSect = agent.sectId == character.sectId,
                    currentAge = character.currentAge,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
        }

        if (relations.isNotEmpty()) {
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
            Text(
                text = sectDiplomacyTri(lang, "Relations Between Sects", "العلاقات بين الطوائف", "门派间关系"),
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiplomacyFilter.entries.forEach { option ->
                    val count = relations.count { option.accepts(it) }
                    FilterChip(
                        selected = filter == option,
                        onClick = {
                            feedback.tapTick()
                            filter = option
                        },
                        label = {
                            Text(
                                text = "${option.label(lang)} · ${formatNumber(count, arabicNumerals)}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == option,
                            borderColor = palette.hairline,
                            selectedBorderColor = CinnabarPrimary,
                            borderWidth = 0.5.dp,
                            selectedBorderWidth = 0.8.dp
                        ),
                        modifier = Modifier.testTag("sect_diplomacy_filter_${option.name}")
                    )
                }
            }
            if (filteredRelations.isEmpty()) {
                Text(
                    text = sectDiplomacyTri(
                        lang,
                        "No relations of this kind — the map is quieter than the rumors.",
                        "لا علاقات من هذا النوع — الخريطة أهدأ من الشائعات.",
                        "暂无此类关系——局势比传闻平静。"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val displayedRelations = if (showAllRelations) {
                        filteredRelations
                    } else {
                        filteredRelations.take(12)
                    }
                    displayedRelations.forEach { relation ->
                        SectRelationRow(
                            relation = relation,
                            nameA = sectName(relation.sectA),
                            nameB = sectName(relation.sectB),
                            involvesPlayerSect = relation.sectA == character.sectId ||
                                relation.sectB == character.sectId,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            palette = palette
                        )
                    }
                    if (filteredRelations.size > 12) {
                        TextButton(
                            onClick = {
                                feedback.tapTick()
                                showAllRelations = !showAllRelations
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sect_diplomacy_show_all")
                        ) {
                            Text(
                                text = if (showAllRelations) {
                                    sectDiplomacyTri(lang, "Show less", "عرض أقل", "收起")
                                } else {
                                    sectDiplomacyTri(
                                        lang,
                                        "Show all ${formatNumber(filteredRelations.size, arabicNumerals)} relations",
                                        "عرض كل العلاقات (${formatNumber(filteredRelations.size, arabicNumerals)})",
                                        "显示全部 ${formatNumber(filteredRelations.size, arabicNumerals)} 组关系"
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentGold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sect agent card
// ---------------------------------------------------------------------------

@Composable
private fun SectAgentCard(
    agent: SectAgentState,
    sectName: String,
    ambitionName: String?,
    isPlayerSect: Boolean,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val move = agent.lastMove.uppercase()
    val accent = sectMoveAccent(move, palette)
    val doctrine = remember(agent.doctrine) {
        agent.doctrine.entries
            .mapNotNull { (name, score) ->
                runCatching { PersonalityAxis.valueOf(name) }.getOrNull()?.let { it to score }
            }
            .maxByOrNull { it.second }
            ?.takeIf { it.second >= 65 }
            ?.first
    }

    WuxiaSurfaceCard(
        elevated = isPlayerSect,
        borderColor = if (isPlayerSect) palette.accentGold.copy(alpha = 0.7f) else accent.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sect_agent_card_${agent.sectId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = if (isPlayerSect) palette.accentGold else palette.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = sectName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isPlayerSect) palette.accentGold else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isPlayerSect) {
                    SectDiplomacyPill(
                        text = sectDiplomacyTri(lang, "Your sect", "طائفتك", "你的门派"),
                        color = palette.accentGold,
                        palette = palette
                    )
                }
                doctrine?.let { axis ->
                    SectDiplomacyPill(
                        text = doctrineLabel(axis, lang),
                        color = palette.textSecondary,
                        palette = palette
                    )
                }
            }

            // Last strategic move, whispered; honest quiet line when none.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (move.isBlank()) {
                            sectDiplomacyTri(
                                lang,
                                "$sectName keeps its own counsel; no move has reached the teahouses.",
                                "$sectName تحتفظ بخططها لنفسها؛ لا تحرك وصل إلى المقاهي.",
                                "${sectName}深藏不露；尚无动静传到茶馆。"
                            )
                        } else {
                            sectMoveWhisper(sectName, move, lang)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    val since = sectMoveSinceLabel(agent.lastMoveAge, currentAge, lang, arabicNumerals)
                    if (move.isNotBlank() && since.isNotBlank()) {
                        Text(
                            text = since,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary
                        )
                    }
                }
            }

            ambitionName?.let { target ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = palette.warningText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "عينها على: $target"
                            AppLanguage.ENGLISH -> "Its eyes are on: $target"
                            AppLanguage.CHINESE -> "其目光所向：$target"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.warningText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Attention fixed on the player.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = sectDiplomacyTri(lang, "Attention on you", "انتباهها إليك", "对你的关注"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    modifier = Modifier.width(104.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SectDiplomacyMeter(
                    value = agent.playerAttention,
                    color = when {
                        agent.playerAttention >= 70 -> palette.dangerText
                        agent.playerAttention >= 40 -> palette.warningText
                        else -> palette.positiveText
                    },
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = attentionWord(agent.playerAttention, lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
            }

            // Institutional stats, two per row.
            val stats = listOf(
                sectDiplomacyTri(lang, "Power", "القوة", "实力") to agent.power,
                sectDiplomacyTri(lang, "Wealth", "الثروة", "财力") to agent.wealth,
                sectDiplomacyTri(lang, "Aggression", "العدوانية", "锋芒") to agent.aggression,
                sectDiplomacyTri(lang, "Stability", "الاستقرار", "安定") to agent.stability,
                sectDiplomacyTri(lang, "Influence", "النفوذ", "影响") to agent.influence
            )
            stats.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(62.dp)
                            )
                            SectDiplomacyMeter(
                                value = value,
                                color = palette.accentGold.copy(alpha = 0.85f),
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatNumber(value.coerceIn(0, 100), arabicNumerals),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    if (pair.size == 1) Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectDiplomacyPill(text: String, color: Color, palette: WuxiaPalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SectDiplomacyMeter(
    value: Int,
    color: Color,
    palette: WuxiaPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(palette.base)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth((value.coerceIn(0, 100)) / 100f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
    }
}

// ---------------------------------------------------------------------------
// Diplomacy relations
// ---------------------------------------------------------------------------

private data class SectRelation(
    val sectA: String,
    val sectB: String,
    val score: Int,
    val atWar: Boolean
)

private enum class DiplomacyFilter {
    ALL, ALLIED, HOSTILE, WAR;

    fun accepts(relation: SectRelation): Boolean = when (this) {
        ALL -> true
        ALLIED -> !relation.atWar && relation.score >= 25
        HOSTILE -> !relation.atWar && relation.score <= -25
        WAR -> relation.atWar || relation.score <= -60
    }

    fun label(lang: AppLanguage): String = when (this) {
        ALL -> sectDiplomacyTri(lang, "All", "الكل", "全部")
        ALLIED -> sectDiplomacyTri(lang, "Allied", "متحالفة", "结盟")
        HOSTILE -> sectDiplomacyTri(lang, "Hostile", "عدائية", "敌对")
        WAR -> sectDiplomacyTri(lang, "At war", "في حرب", "交战")
    }
}

@Composable
private fun SectRelationRow(
    relation: SectRelation,
    nameA: String,
    nameB: String,
    involvesPlayerSect: Boolean,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val status = relationStatus(relation, lang)
    val accent = relationAccent(relation, palette)
    val icon: ImageVector = when {
        relation.atWar || relation.score <= -60 -> Icons.Default.MilitaryTech
        relation.score >= 25 -> Icons.Default.Groups
        relation.score <= -25 -> Icons.Default.Campaign
        else -> Icons.Default.AccountBalance
    }
    WuxiaSurfaceCard(
        elevated = involvesPlayerSect,
        borderColor = accent.copy(alpha = if (involvesPlayerSect) 0.75f else 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sect_relation_${relation.sectA}_${relation.sectB}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = status,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "$nameA و$nameB"
                        AppLanguage.ENGLISH -> "$nameA & $nameB"
                        AppLanguage.CHINESE -> "$nameA 与 $nameB"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = "${if (relation.score > 0) "+" else ""}${formatNumber(relation.score, arabicNumerals)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

private fun relationStatus(relation: SectRelation, lang: AppLanguage): String = when {
    relation.atWar -> sectDiplomacyTri(lang, "At war — banners in the field", "في حرب — الرايات في الميدان", "交战中——旌旗已出")
    relation.score >= 60 -> sectDiplomacyTri(lang, "Sworn allies", "حلفاء بالعهد", "生死同盟")
    relation.score >= 25 -> sectDiplomacyTri(lang, "Allied", "متحالفة", "结盟友好")
    relation.score > -25 -> sectDiplomacyTri(lang, "Wary neutrality", "حياد حذر", "戒备中立")
    relation.score > -60 -> sectDiplomacyTri(lang, "Hostile", "عدائية", "敌对")
    else -> sectDiplomacyTri(lang, "Blood feud — war in all but name", "ثأر دموي — حرب بلا إعلان", "血海深仇——只差宣战")
}

private fun relationAccent(relation: SectRelation, palette: WuxiaPalette): Color = when {
    relation.atWar || relation.score <= -60 -> palette.dangerText
    relation.score >= 25 -> palette.positiveText
    relation.score <= -25 -> palette.warningText
    else -> palette.accentGold
}

// ---------------------------------------------------------------------------
// Trilingual labels (existing pattern: inline when(lang), no string resources)
// ---------------------------------------------------------------------------

private fun sectDiplomacyTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private fun humanizeSectDiplomacyId(id: String): String =
    id.removePrefix("sect_").removePrefix("npc_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { id }

private fun sectMoveSinceLabel(
    sinceAge: Int,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    if (sinceAge < 0) return ""
    val years = (currentAge - sinceAge).coerceAtLeast(0)
    return when {
        years == 0 -> sectDiplomacyTri(lang, "Moved this year", "تحركت هذا العام", "今年有所动作")
        years == 1 -> sectDiplomacyTri(lang, "Moved last year", "تحركت العام الماضي", "去年有所动作")
        else -> when (lang) {
            AppLanguage.ARABIC -> "تحركت قبل ${formatNumber(years, arabicNumerals)} سنوات"
            AppLanguage.ENGLISH -> "Moved ${formatNumber(years, arabicNumerals)} years ago"
            AppLanguage.CHINESE -> "${formatNumber(years, arabicNumerals)}年前有所动作"
        }
    }
}

private fun attentionWord(attention: Int, lang: AppLanguage): String = when {
    attention >= 70 -> sectDiplomacyTri(lang, "Fixated", "مهووسة بك", "紧盯不放")
    attention >= 40 -> sectDiplomacyTri(lang, "Watching", "تراقبك", "留意着你")
    attention >= 15 -> sectDiplomacyTri(lang, "Aware", "تعرفك", "略有耳闻")
    else -> sectDiplomacyTri(lang, "Beneath notice", "دون انتباهها", "未入其眼")
}

private fun doctrineLabel(axis: PersonalityAxis, lang: AppLanguage): String = when (axis) {
    PersonalityAxis.AMBITION -> sectDiplomacyTri(lang, "Ambitious doctrine", "عقيدة طموحة", "进取之道")
    PersonalityAxis.COMPASSION -> sectDiplomacyTri(lang, "Compassionate doctrine", "عقيدة رحيمة", "仁慈之道")
    PersonalityAxis.CUNNING -> sectDiplomacyTri(lang, "Cunning doctrine", "عقيدة دهية", "谋略之道")
    PersonalityAxis.PRIDE -> sectDiplomacyTri(lang, "Proud doctrine", "عقيدة فخورة", "傲骨之道")
    PersonalityAxis.LOYALTY -> sectDiplomacyTri(lang, "Loyal doctrine", "عقيدة وفية", "忠义之道")
    PersonalityAxis.VENGEANCE -> sectDiplomacyTri(lang, "Vengeful doctrine", "عقيدة حقودة", "复仇之道")
    PersonalityAxis.GREED -> sectDiplomacyTri(lang, "Greedy doctrine", "عقيدة طمّاعة", "贪婪之道")
}

private fun sectMoveAccent(move: String, palette: WuxiaPalette): Color = when (move) {
    "DECLARE_WAR", "RAID_RIVAL", "SANCTION_PLAYER" -> palette.dangerText
    "BREAK_ALLIANCE", "RAISE_TAXES" -> palette.warningText
    "COURT_PLAYER", "MAKE_PEACE", "FORGE_ALLIANCE", "LOWER_TAXES" -> palette.positiveText
    else -> palette.accentGold
}

// Keys are SectMoveKind names; phrasing stays a whisper, never a certainty.
private fun sectMoveWhisper(name: String, move: String, lang: AppLanguage): String =
    when (move) {
        "DECLARE_WAR" -> sectDiplomacyTri(lang, "$name has declared open war — banners are moving.", "$name أعلنت حرباً مفتوحة — الرايات تتحرك.", "${name}已公开宣战——旌旗正在移动。")
        "RAID_RIVAL" -> sectDiplomacyTri(lang, "$name raided a rival's grounds; the Jianghu holds its breath.", "$name أغارت على أراضي منافس؛ والجيانغهو يحبس أنفاسه.", "${name}突袭了对手地盘；江湖屏息。")
        "SANCTION_PLAYER" -> sectDiplomacyTri(lang, "$name has moved to sanction you — doors there are closing.", "$name تحركت لمعاقبتك — أبوابها تُغلق في وجهك.", "${name}已着手惩戒你——其门正对你关闭。")
        "COURT_PLAYER" -> sectDiplomacyTri(lang, "$name is courting you openly; envoys carry gifts and flattery.", "$name تتودد إليك علناً؛ مبعوثوها يحملون الهدايا والإطراء.", "${name}正公开拉拢你；使者带着礼物与恭维。")
        "FORGE_ALLIANCE" -> sectDiplomacyTri(lang, "$name forged a new alliance — the map of loyalties shifted.", "$name عقدت تحالفاً جديداً — خريطة الولاءات تغيّرت.", "${name}缔结了新盟约——势力版图为之一变。")
        "BREAK_ALLIANCE" -> sectDiplomacyTri(lang, "$name broke an old alliance; former friends now watch each other.", "$name نقضت تحالفاً قديماً؛ الأصدقاء القدامى يترقبون بعضهم.", "${name}撕毁了旧盟约；昔日盟友彼此戒备。")
        "MAKE_PEACE" -> sectDiplomacyTri(lang, "$name sued for peace — swords are being sheathed, for now.", "$name طلبت الصلح — السيوف تُغمَد، مؤقتاً.", "${name}求和了——刀剑暂且入鞘。")
        "EXPAND_TERRITORY" -> sectDiplomacyTri(lang, "$name is expanding its territory, hall by hall.", "$name توسّع أراضيها قاعةً بعد قاعة.", "${name}正在扩张地盘，一堂接一堂。")
        "RECRUIT" -> sectDiplomacyTri(lang, "$name is recruiting widely — gates open to promising youths.", "$name تستقطب على نطاق واسع — أبوابها مفتوحة للواعدين.", "${name}大开山门，广招弟子。")
        "HOST_TOURNAMENT" -> sectDiplomacyTri(lang, "$name will host a tournament; invitations are being written.", "$name ستستضيف بطولة؛ الدعوات تُكتب.", "${name}将举办比武大会；请柬正在书写。")
        "SEEK_RELIC" -> sectDiplomacyTri(lang, "$name hunts a lost relic — its scouts are everywhere.", "$name تطارد أثراً مفقوداً — كشّافتها في كل مكان.", "${name}在寻觅失落的宝物——探子遍布各处。")
        "PURGE_CORRUPTION" -> sectDiplomacyTri(lang, "$name is purging corruption within its own halls.", "$name تطهّر الفساد داخل قاعاتها.", "${name}正在清理门内腐败。")
        "RAISE_TAXES" -> sectDiplomacyTri(lang, "$name raised its levies — merchants grumble, coffers fill.", "$name رفعت جباياتها — التجار يتذمرون والخزائن تمتلئ.", "${name}提高了赋税——商贾抱怨，库房渐满。")
        "LOWER_TAXES" -> sectDiplomacyTri(lang, "$name lowered its levies to win the people's hearts.", "$name خفّضت جباياتها لكسب قلوب الناس.", "${name}降低赋税以收民心。")
        "LIE_LOW" -> sectDiplomacyTri(lang, "$name has gone quiet behind its gates.", "$name صمتت خلف أبوابها.", "${name}闭门沉寂。")
        else -> sectDiplomacyTri(lang, "$name is moving — the teahouses are guessing why.", "$name تتحرك — والمقاهي تخمّن السبب.", "${name}有所动作——茶馆里众说纷纭。")
    }
