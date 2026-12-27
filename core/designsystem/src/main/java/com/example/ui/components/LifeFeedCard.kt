package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsMartialArts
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.LifeLogEntry
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.theme.CinnabarBright
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle

enum class FeedEntryCategory(
    val icon: ImageVector,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    CULTIVATION(Icons.Default.SelfImprovement, "Cultivation", "زراعة روحية", "修炼"),
    COMBAT(Icons.Default.SportsMartialArts, "Combat", "قتال", "战斗"),
    CRIME(Icons.Default.Gavel, "Outlaw", "مخالفة", "江湖风云"),
    FAMILY(Icons.Default.FamilyRestroom, "Lineage", "عائلة", "家眷"),
    SOCIAL(Icons.Default.Groups, "Jianghu", "علاقات", "社交"),
    WEALTH(Icons.Default.MonetizationOn, "Fortune", "ثروة", "财富"),
    SPIRITUAL(Icons.Default.AutoAwesome, "Destiny", "قدر", "机缘"),
    GENERAL(Icons.Default.HistoryEdu, "Chronicle", "سجل", "记事")
}

/**
 * ScrollCard chronicle feed card featuring a side timeline age node,
 * semantic category icon & tint, derived headline, inline keyword highlighting
 * (names gold, stat deltas colored, items underlined), and expandable details.
 */
@Composable
fun LifeFeedCard(
    entry: LifeLogEntry,
    modifier: Modifier = Modifier,
    highlightNames: List<String> = emptyList()
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    var expanded by remember(entry) { mutableStateOf(false) }

    val category = remember(entry) { classifyEntry(entry) }
    val tint = categoryTint(category, palette)
    val rawText = entry.text(lang)
    val title = remember(rawText, category, lang) { deriveTitle(rawText, category, lang) }
    val styledBody = remember(rawText, highlightNames, palette) {
        buildHighlightedChronicleText(rawText, highlightNames, palette)
    }
    val expandStateLabel = when (lang) {
        AppLanguage.ARABIC -> if (expanded) "مفتوح" else "مطوي"
        AppLanguage.ENGLISH -> if (expanded) "Expanded" else "Collapsed"
        AppLanguage.CHINESE -> if (expanded) "已展开" else "已折叠"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Side timeline node with continuous ink spine
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(6.dp)
                    .background(palette.hairline)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (entry.isMilestone) palette.accentGold else palette.elevated)
                    .border(
                        width = 1.dp,
                        color = if (entry.isMilestone) palette.accentGold else tint.copy(alpha = 0.7f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatNumber(entry.age, arabicNumerals),
                    style = ornamentalNumeralStyle(lang == AppLanguage.ARABIC, palette).copy(
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        color = if (entry.isMilestone) com.example.ui.theme.InkBase else palette.textPrimary
                    ),
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .weight(1f)
                    .background(palette.hairline)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Compact 2-line expandable card
        ScrollCard(
            modifier = Modifier
                .weight(1f)
                .semantics { stateDescription = expandStateLabel }
                .clickable {
                    feedback.tapTick()
                    expanded = !expanded
                }
                .testTag("life_feed_card_${entry.age}"),
            accentColor = if (entry.isMilestone) palette.accentGold else tint,
            backgroundColor = if (entry.isMilestone) palette.elevated else palette.surface,
            showCorners = entry.isMilestone
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.isMilestone) palette.accentGold else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = expandStateLabel,
                        tint = palette.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = styledBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(WuxiaMotion.fastSpec(reducedMotion)) + expandVertically(WuxiaMotion.fastSpec(reducedMotion)),
                    exit = fadeOut(WuxiaMotion.fastSpec(reducedMotion)) + shrinkVertically(WuxiaMotion.fastSpec(reducedMotion))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CloudDivider(color = tint.copy(alpha = 0.45f))
                        val catLabel = when (lang) {
                            AppLanguage.ARABIC -> category.labelAr
                            AppLanguage.ENGLISH -> category.labelEn
                            AppLanguage.CHINESE -> category.labelZh
                        }
                        val formattedAge = formatNumber(entry.age, arabicNumerals)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tint.copy(alpha = 0.15f),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, tint.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = catLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = if (entry.isMilestone) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "محطة بارزة · العمر $formattedAge"
                                        AppLanguage.ENGLISH -> "Milestone · Age $formattedAge"
                                        AppLanguage.CHINESE -> "重要节点 · ${formattedAge}岁"
                                    }
                                } else {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "سجل سنوي · العمر $formattedAge"
                                        AppLanguage.ENGLISH -> "Annual Record · Age $formattedAge"
                                        AppLanguage.CHINESE -> "年岁纪事 · ${formattedAge}岁"
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

fun classifyEntry(entry: LifeLogEntry): FeedEntryCategory {
    val text = "${entry.textEn} ${entry.textZh}".lowercase()
    return when {
        listOf("breakthrough", "realm", "qi", "meditat", "cultivat", "meridian", "突破", "修炼", "真气").any { it in text } ->
            FeedEntryCategory.CULTIVATION
        listOf("duel", "combat", "strike", "defeat", "bandit", "tournament", "battle", "战", "比武", "击败").any { it in text } ->
            FeedEntryCategory.COMBAT
        listOf("prison", "bounty", "crime", "steal", "arrest", "assassin", "狱", "通缉", "盗").any { it in text } ->
            FeedEntryCategory.CRIME
        listOf("born", "child", "marri", "spouse", "parent", "heir", "family", "成亲", "子女", "生").any { it in text } ->
            FeedEntryCategory.FAMILY
        listOf("sect", "master", "friend", "rival", "gossip", "rumor", "门派", "师父", "传闻").any { it in text } ->
            FeedEntryCategory.SOCIAL
        listOf("silver", "wealth", "property", "salary", "debt", "coin", "银", "财", "产").any { it in text } ->
            FeedEntryCategory.WEALTH
        entry.isMilestone -> FeedEntryCategory.SPIRITUAL
        else -> FeedEntryCategory.GENERAL
    }
}

fun categoryTint(cat: FeedEntryCategory, palette: WuxiaPalette): Color = when (cat) {
    FeedEntryCategory.CULTIVATION -> palette.positiveText
    FeedEntryCategory.COMBAT -> if (palette.isDark) CinnabarBright else palette.dangerText
    FeedEntryCategory.CRIME -> palette.dangerText
    FeedEntryCategory.FAMILY -> if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
    FeedEntryCategory.SOCIAL -> palette.accentGold
    FeedEntryCategory.WEALTH -> palette.warningText
    FeedEntryCategory.SPIRITUAL -> palette.accentGold
    FeedEntryCategory.GENERAL -> palette.textSecondary
}

private fun deriveTitle(text: String, cat: FeedEntryCategory, lang: AppLanguage): String {
    val catLabel = when (lang) {
        AppLanguage.ARABIC -> cat.labelAr
        AppLanguage.ENGLISH -> cat.labelEn
        AppLanguage.CHINESE -> cat.labelZh
    }
    val colonIdx = text.indexOf(':').takeIf { it in 3..32 } ?: text.indexOf('：').takeIf { it in 2..20 }
    return if (colonIdx != null) text.substring(0, colonIdx).trim() else catLabel
}

private fun buildHighlightedChronicleText(
    text: String,
    highlightNames: List<String>,
    palette: WuxiaPalette
): AnnotatedString = buildAnnotatedString {
    append(text)

    // 1. Highlight character / NPC / sect names in antique gold
    highlightNames.filter { it.length >= 2 }.forEach { name ->
        var idx = text.indexOf(name, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(color = palette.accentGold, fontWeight = FontWeight.SemiBold),
                idx,
                idx + name.length
            )
            idx = text.indexOf(name, startIndex = idx + name.length, ignoreCase = true)
        }
    }

    // 2. Highlight stat deltas (+10, -5, +12%)
    val deltaRegex = Regex("""[+\-]\d+%?""")
    deltaRegex.findAll(text).forEach { m ->
        val isPos = m.value.startsWith("+")
        addStyle(
            SpanStyle(
                color = if (isPos) palette.positiveText else palette.dangerText,
                fontWeight = FontWeight.Bold
            ),
            m.range.first,
            m.range.last + 1
        )
    }

    // 3. Highlight stat keywords
    val statKeywords = listOf(
        "Qi" to palette.positiveText, "تشي" to palette.positiveText, "真气" to palette.positiveText,
        "Health" to palette.dangerText, "صحة" to palette.dangerText, "生命" to palette.dangerText,
        "Smarts" to palette.warningText, "ذكاء" to palette.warningText,
        "Silver" to palette.accentGold, "فضة" to palette.accentGold, "银两" to palette.accentGold,
        "Reputation" to palette.accentGold, "السمعة" to palette.accentGold
    )
    statKeywords.forEach { (kw, col) ->
        var idx = text.indexOf(kw, ignoreCase = true)
        while (idx >= 0) {
            addStyle(SpanStyle(color = col, fontWeight = FontWeight.SemiBold), idx, idx + kw.length)
            idx = text.indexOf(kw, startIndex = idx + kw.length, ignoreCase = true)
        }
    }

    // 4. Underline items / pills / relics / weapons
    val itemKeywords = listOf(
        "Qi Pill", "Qi Condensation Pill", "Sword", "Blade", "Robe", "Manual", "Elixir", "Relic",
        "حبة", "سيف", "رداء", "مخطوطة", "دواء",
        "丹", "剑", "袍", "秘籍"
    )
    itemKeywords.forEach { itemKw ->
        var idx = text.indexOf(itemKw, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium),
                idx,
                idx + itemKw.length
            )
            idx = text.indexOf(itemKw, startIndex = idx + itemKw.length, ignoreCase = true)
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun LifeFeedCardPreview() {
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LifeFeedCard(
                entry = LifeLogEntry(
                    age = 18,
                    textEn = "Breakthrough Trial: Lin Feng consumed a Qi Condensation Pill, gaining +18 Qi and +120 Silver from Sect Master Wei.",
                    textAr = "اختراق روحي: تناول لين فنغ حبة التشي واكتسب +18 تشي و +120 فضة.",
                    textZh = "突破成功：林枫服下聚气丹，真气+18，获赠+120银两。",
                    isMilestone = true
                ),
                highlightNames = listOf("Lin Feng", "Wei", "لين فنغ", "林枫")
            )
            LifeFeedCard(
                entry = LifeLogEntry(
                    age = 19,
                    textEn = "Sparring Injury: Took -8 Health during a forest ambush.",
                    textAr = "إصابة قتالية: فقد -8 صحة في كمين الغابة.",
                    textZh = "林间遇袭：生命-8。",
                    isMilestone = false
                )
            )
        }
    }
}
