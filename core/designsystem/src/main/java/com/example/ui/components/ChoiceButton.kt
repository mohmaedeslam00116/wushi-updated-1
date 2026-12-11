package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.Gender
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.InkBorder
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private data class ChoiceRequirement(
    val label: String,
    val met: Boolean
)

/**
 * Event ChoiceButton displaying choice copy, cached circular success-chance ring,
 * localized requirement chips, Safe/Risky/Deadly risk badge, press feedback,
 * and long-press consequences preview.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChoiceButton(
    choice: EventChoice,
    character: Character,
    isAvailable: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val interactionSource = remember { MutableInteractionSource() }

    val chancePct = (choice.chance * 100).toInt().coerceIn(0, 100)
    val hasInsight = Trait.GENIUS in character.traits || character.cultivation.comprehension >= 40
    var showPreview by remember(choice) { mutableStateOf(false) }
    var showRequirements by remember(choice) { mutableStateOf(false) }

    val (riskLabel, riskColor) = when {
        chancePct >= 75 -> when (lang) {
            AppLanguage.ARABIC -> "آمن"
            AppLanguage.ENGLISH -> "Safe"
            AppLanguage.CHINESE -> "稳妥"
        } to semantic.positive
        chancePct >= 40 -> when (lang) {
            AppLanguage.ARABIC -> "محفوف"
            AppLanguage.ENGLISH -> "Risky"
            AppLanguage.CHINESE -> "险中求"
        } to palette.warningText
        else -> when (lang) {
            AppLanguage.ARABIC -> "مميت"
            AppLanguage.ENGLISH -> "Deadly"
            AppLanguage.CHINESE -> "九死一生"
        } to palette.dangerText
    }

    val hideNumbers = choice.hideRequirementsInUi
    val requirements = remember(choice, character, lang, arabicNumerals, hideNumbers) {
        if (hideNumbers) return@remember emptyList<ChoiceRequirement>()
        buildList {
            choice.minQi?.let {
                val n = formatNumber(it, arabicNumerals)
                val lbl = when (lang) {
                    AppLanguage.ARABIC -> "تشي $n+"
                    AppLanguage.ENGLISH -> "Qi $n+"
                    AppLanguage.CHINESE -> "真气 $n+"
                }
                add(ChoiceRequirement(lbl, character.stats.qi >= it || character.cultivation.qiCurrent >= it))
            }
            choice.minSmarts?.let {
                val n = formatNumber(it, arabicNumerals)
                val lbl = when (lang) {
                    AppLanguage.ARABIC -> "ذكاء $n+"
                    AppLanguage.ENGLISH -> "Smarts $n+"
                    AppLanguage.CHINESE -> "智慧 $n+"
                }
                add(ChoiceRequirement(lbl, character.stats.smarts >= it))
            }
            choice.minHealth?.let {
                val n = formatNumber(it, arabicNumerals)
                val lbl = when (lang) {
                    AppLanguage.ARABIC -> "صحة $n+"
                    AppLanguage.ENGLISH -> "HP $n+"
                    AppLanguage.CHINESE -> "生命 $n+"
                }
                add(ChoiceRequirement(lbl, character.stats.health >= it))
            }
            choice.minWealth?.let {
                val n = formatNumber(it, arabicNumerals)
                val lbl = when (lang) {
                    AppLanguage.ARABIC -> "$n فضة"
                    AppLanguage.ENGLISH -> "$n Silver"
                    AppLanguage.CHINESE -> "$n 银两"
                }
                add(ChoiceRequirement(lbl, character.stats.wealth >= it))
            }
        }
    }

    val choiceCopy = choice.text(lang)
    val pctLabel = "${formatNumber(chancePct, arabicNumerals)}%"

    val allReqMet = remember(requirements) { requirements.all { it.met } }
    val reqToggleDesc = when (lang) {
        AppLanguage.ARABIC -> if (showRequirements) "إخفاء المتطلبات" else "عرض المتطلبات"
        AppLanguage.ENGLISH -> if (showRequirements) "Hide requirements" else "Show requirements"
        AppLanguage.CHINESE -> if (showRequirements) "收起条件" else "查看条件"
    }

    InkBorder(
        borderColor = if (isAvailable) palette.accentGold.copy(alpha = 0.62f) else palette.hairline,
        backgroundColor = palette.elevated,
        strokeWidth = if (isAvailable) 1.0.dp else 0.7.dp,
        cornerRadius = 10.dp,
        contentPadding = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .alpha(if (isAvailable) 1f else 0.72f)
            .wuxiaPressFeedback(interactionSource = interactionSource, enabled = isAvailable || hasInsight)
            .semantics {
                contentDescription = "$choiceCopy · $riskLabel ($pctLabel)"
            }
            .combinedClickable(
                enabled = isAvailable || hasInsight,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (isAvailable) {
                        feedback.sealPress()
                        onSelect()
                    } else {
                        feedback.statDown()
                    }
                },
                onLongClick = {
                    if (hasInsight) {
                        feedback.scrollOpen()
                        showPreview = !showPreview
                    }
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Small circular chance ring (32dp)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .drawWithCache {
                            val bgStroke = Stroke(width = 2.2.dp.toPx())
                            val arcStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            val sweep = 360f * (chancePct / 100f)
                            onDrawBehind {
                                drawCircle(color = palette.hairline, style = bgStroke)
                                drawArc(
                                    color = riskColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = arcStroke
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hideNumbers) "؟" else pctLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hideNumbers) palette.accentGold else riskColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = choiceCopy,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAvailable) palette.textPrimary else palette.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hideNumbers) when (lang) {
                                AppLanguage.ARABIC -> "قرار مصيري"
                                AppLanguage.ENGLISH -> "Fateful Choice"
                                AppLanguage.CHINESE -> "宿命抉择"
                            } else riskLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hideNumbers) palette.accentGold else riskColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (hasInsight) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = when (lang) {
                                    AppLanguage.ARABIC -> "معاينة العواقب متاحة بالضغط المطول"
                                    AppLanguage.ENGLISH -> "Insight preview available on long press"
                                    AppLanguage.CHINESE -> "长按可洞悉后果"
                                },
                                tint = palette.accentGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                if (requirements.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            feedback.tapTick()
                            showRequirements = !showRequirements
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("choice_requirements_toggle")
                    ) {
                        Icon(
                            imageVector = if (allReqMet) Icons.Default.VerifiedUser else Icons.Default.Lock,
                            contentDescription = reqToggleDesc,
                            tint = if (allReqMet) semantic.positive else palette.dangerText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = requirements.isNotEmpty() && showRequirements,
                enter = fadeIn(WuxiaMotion.fastSpec(reducedMotion)) +
                    expandVertically(WuxiaMotion.fastSpec(reducedMotion)),
                exit = fadeOut(WuxiaMotion.fastSpec(reducedMotion)) +
                    shrinkVertically(WuxiaMotion.fastSpec(reducedMotion))
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("choice_requirements_expanded")
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        requirements.forEach { req ->
                            val chipColor = if (req.met) semantic.positive else palette.dangerText
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = chipColor.copy(alpha = if (req.met) 0.14f else 0.12f),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, chipColor.copy(alpha = if (req.met) 0.55f else 0.50f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (req.met) Icons.Default.CheckCircle else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = chipColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = req.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (req.met) semantic.positive else palette.dangerText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showPreview && hasInsight,
                enter = fadeIn(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs)) +
                    expandVertically(WuxiaMotion.fastSpec(reducedMotion)),
                exit = fadeOut(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs)) +
                    shrinkVertically(WuxiaMotion.fastSpec(reducedMotion))
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "بصيرة العاقبة:"
                            AppLanguage.ENGLISH -> "Insight Consequences Preview:"
                            AppLanguage.CHINESE -> "洞悉后果："
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                    val successSummary = summarizeConsequences(choice.successConsequences, lang, arabicNumerals)
                    val failSummary = summarizeConsequences(choice.failureConsequences, lang, arabicNumerals)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = semantic.positive,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = successSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.positive
                        )
                    }
                    if (chancePct < 100) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = null,
                                tint = palette.dangerText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = failSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.dangerText
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun summarizeConsequences(c: EventConsequences, lang: AppLanguage, arabicNumerals: Boolean): String {
    fun fmtDelta(v: Int): String = (if (v > 0) "+" else "") + formatNumber(v, arabicNumerals)
    fun fmtDeltaLong(v: Long): String = (if (v > 0L) "+" else "") + formatNumber(v, arabicNumerals)
    val parts = buildList {
        if (c.qi != 0) add("${when (lang) { AppLanguage.ARABIC -> "تشي"; AppLanguage.ENGLISH -> "Qi"; AppLanguage.CHINESE -> "真气" }} ${fmtDelta(c.qi)}")
        if (c.health != 0) add("${when (lang) { AppLanguage.ARABIC -> "صحة"; AppLanguage.ENGLISH -> "HP"; AppLanguage.CHINESE -> "生命" }} ${fmtDelta(c.health)}")
        if (c.smarts != 0) add("${when (lang) { AppLanguage.ARABIC -> "ذكاء"; AppLanguage.ENGLISH -> "Smarts"; AppLanguage.CHINESE -> "智慧" }} ${fmtDelta(c.smarts)}")
        if (c.reputation != 0) add("${when (lang) { AppLanguage.ARABIC -> "سمعة"; AppLanguage.ENGLISH -> "Rep"; AppLanguage.CHINESE -> "声望" }} ${fmtDelta(c.reputation)}")
        if (c.karma != 0) add("${when (lang) { AppLanguage.ARABIC -> "كارما"; AppLanguage.ENGLISH -> "Karma"; AppLanguage.CHINESE -> "因果" }} ${fmtDelta(c.karma)}")
        if (c.wealth != 0L) add("${when (lang) { AppLanguage.ARABIC -> "فضة"; AppLanguage.ENGLISH -> "Silver"; AppLanguage.CHINESE -> "银两" }} ${fmtDeltaLong(c.wealth)}")
        if (c.cultivationProgress != 0) add("${when (lang) { AppLanguage.ARABIC -> "زراعة"; AppLanguage.ENGLISH -> "Cultivation"; AppLanguage.CHINESE -> "修为" }} +${formatNumber(c.cultivationProgress, arabicNumerals)}%")
        if (c.prisonYears > 0) add("${when (lang) { AppLanguage.ARABIC -> "سجن"; AppLanguage.ENGLISH -> "Prison"; AppLanguage.CHINESE -> "牢狱" }} +${formatNumber(c.prisonYears, arabicNumerals)}")
    }
    return if (parts.isEmpty()) {
        when (lang) {
            AppLanguage.ARABIC -> "تفرّع سردي"
            AppLanguage.ENGLISH -> "Narrative branch"
            AppLanguage.CHINESE -> "剧情分支"
        }
    } else parts.joinToString(" · ")
}

@WuxiaComponentPreviews
@Composable
private fun ChoiceButtonPreview() {
    val hero = Character(
        id = "c1",
        name = "Lin Feng",
        gender = Gender.MALE,
        birthYear = 1100,
        currentAge = 20,
        seed = 1L,
        stats = Stats(qi = 60, smarts = 55, wealth = 80L),
        traits = listOf(Trait.GENIUS),
        cultivation = Cultivation(comprehension = 45)
    )
    val safeChoice = EventChoice(
        textEn = "Channel calm breath and parry cleanly",
        textAr = "وجّه أنفاسك وصد الضربة بهدوء",
        textZh = "凝神聚气，从容格挡",
        minQi = 40,
        chance = 0.85,
        successConsequences = EventConsequences(qi = 8, reputation = 4)
    )
    val lockedChoice = EventChoice(
        textEn = "Force secret meridian reversal",
        textAr = "نفّذ عكس المسارات الخفي",
        textZh = "强行逆转经脉",
        minQi = 90,
        minWealth = 200L,
        chance = 0.25,
        failureConsequences = EventConsequences(health = -25)
    )
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceButton(choice = safeChoice, character = hero, isAvailable = true, onSelect = {})
            ChoiceButton(choice = lockedChoice, character = hero, isAvailable = false, onSelect = {})
        }
    }
}
