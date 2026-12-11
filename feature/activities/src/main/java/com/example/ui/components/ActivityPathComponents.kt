package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityCategory
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.Stats
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.animation.wuxiaShimmer
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.DarkWuxiaPalette
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaDisplayFont
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

enum class ActivityFilterMode {
    ALL,
    AVAILABLE,
    LOCKED,
    FAVORITES
}

fun isActivityRunnable(character: Character, act: ActivityInfo): Boolean {
    val cd = character.activityCooldowns[act.id] ?: 0
    return character.prisonYearsLeft == 0 &&
        cd == 0 &&
        character.currentAge >= act.minAge &&
        character.stats.wealth >= act.wealthCost &&
        character.cultivation.qiCurrent >= act.qiCost &&
        (act.debtPayAmount <= 0L || (character.debt > 0L && character.stats.wealth > 0L))
}

fun computeActivityRisk(
    act: ActivityInfo,
    lang: AppLanguage,
    palette: WuxiaPalette = DarkWuxiaPalette
): Triple<Float, String, Color> {
    val riskScore = when {
        act.triggersTournament -> 0.85f
        act.triggersCombat -> 0.72f
        act.category == ActivityCategory.CRIME.name -> 0.65f
        act.healthDelta < 0 -> 0.45f
        act.qiCost >= 15 || act.wealthCost >= 100L -> 0.28f
        else -> 0.08f
    }
    val (label, color) = when {
        riskScore >= 0.70f -> when (lang) {
            AppLanguage.ARABIC -> "مخاطرة عالية"
            AppLanguage.ENGLISH -> "High Peril"
            AppLanguage.CHINESE -> "凶险极高"
        } to palette.dangerText
        riskScore >= 0.40f -> when (lang) {
            AppLanguage.ARABIC -> "مخاطرة متوسطة"
            AppLanguage.ENGLISH -> "Moderate Risk"
            AppLanguage.CHINESE -> "颇具风险"
        } to palette.warningText
        else -> when (lang) {
            AppLanguage.ARABIC -> "آمن نسبياً"
            AppLanguage.ENGLISH -> "Calm & Safe"
            AppLanguage.CHINESE -> "稳妥安泰"
        } to palette.positiveText
    }
    return Triple(riskScore, label, color)
}

fun activityCategoryIcon(cat: ActivityCategory): ImageVector = when (cat) {
    ActivityCategory.CULTIVATION -> Icons.Default.SelfImprovement
    ActivityCategory.SOCIAL -> Icons.Default.Groups
    ActivityCategory.CAREER -> Icons.Default.Work
    ActivityCategory.CRIME -> Icons.Default.LocalPolice
    ActivityCategory.HEALTH -> Icons.Default.Favorite
    ActivityCategory.TRAVEL -> Icons.Default.Explore
    ActivityCategory.KNOWLEDGE -> Icons.AutoMirrored.Filled.MenuBook
    ActivityCategory.COMBAT -> Icons.Default.SportsMartialArts
    ActivityCategory.WEALTH -> Icons.Default.MonetizationOn
    ActivityCategory.SPIRITUALITY -> Icons.Default.AutoAwesome
}

@Composable
fun activityCategoryTint(cat: ActivityCategory): Color {
    val palette = WuxiaTheme.colors
    val lightSafePlum = if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
    return when (cat) {
        ActivityCategory.CULTIVATION -> palette.positiveText
        ActivityCategory.SOCIAL -> lightSafePlum
        ActivityCategory.CAREER -> palette.accentGold
        ActivityCategory.CRIME -> palette.dangerText
        ActivityCategory.HEALTH -> palette.dangerText
        ActivityCategory.TRAVEL -> palette.positiveText
        ActivityCategory.KNOWLEDGE -> palette.warningText
        ActivityCategory.COMBAT -> if (palette.isDark) CinnabarPrimary else palette.dangerText
        ActivityCategory.WEALTH -> palette.accentGold
        ActivityCategory.SPIRITUALITY -> lightSafePlum
    }
}

private fun categorySealChar(cat: ActivityCategory): String = when (cat) {
    ActivityCategory.CULTIVATION -> "修"
    ActivityCategory.SOCIAL -> "交"
    ActivityCategory.CAREER -> "业"
    ActivityCategory.CRIME -> "盗"
    ActivityCategory.HEALTH -> "养"
    ActivityCategory.TRAVEL -> "行"
    ActivityCategory.KNOWLEDGE -> "学"
    ActivityCategory.COMBAT -> "战"
    ActivityCategory.WEALTH -> "财"
    ActivityCategory.SPIRITUALITY -> "灵"
}

/**
 * Displays annual action slot capacity ("Years remaining this action slot") cleanly in the UI layer
 * so multiple actions per year can scale naturally without altering core GameEngine turn rules.
 */
@Composable
fun AnnualActionSlotBanner(
    character: Character,
    practicedThisYear: Int,
    slotCapacity: Int = 3,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val remaining = (slotCapacity - practicedThisYear).coerceAtLeast(0)
    val slotYearsRemaining = if (character.prisonYearsLeft > 0) 0 else if (remaining > 0) 1 else 0

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = if (character.prisonYearsLeft > 0) palette.dangerText.copy(alpha = 0.55f) else palette.accentGold.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accentGold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "السنوات المتبقية في خانة الفعل: ${formatNumber(slotYearsRemaining, arabicNumerals)} سنة"
                            AppLanguage.ENGLISH -> "Years remaining this action slot: ${formatNumber(slotYearsRemaining, arabicNumerals)} yr"
                            AppLanguage.CHINESE -> "本时段剩余年数：${formatNumber(slotYearsRemaining, arabicNumerals)} 年"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تم تنفيذ ${formatNumber(practicedThisYear, arabicNumerals)} من ${formatNumber(slotCapacity, arabicNumerals)} ممارسات في عمر ${formatNumber(character.currentAge, arabicNumerals)}"
                            AppLanguage.ENGLISH -> "Focused ${formatNumber(practicedThisYear, arabicNumerals)}/${formatNumber(slotCapacity, arabicNumerals)} paths at age ${formatNumber(character.currentAge, arabicNumerals)}"
                            AppLanguage.CHINESE -> "${formatNumber(character.currentAge, arabicNumerals)}岁已修行 ${formatNumber(practicedThisYear, arabicNumerals)}/${formatNumber(slotCapacity, arabicNumerals)} 项"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(slotCapacity) { idx ->
                    val filled = idx < practicedThisYear
                    Box(
                        modifier = Modifier
                            .size(width = 12.dp, height = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (filled) CinnabarPrimary else palette.accentGold.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

/**
 * "Map of Paths" category tile with custom layered mountain/brush Canvas art,
 * annual practice progress bar, and "New" badge for newly unlocked paths.
 */
@Composable
fun MapOfPathsTile(
    category: ActivityCategory,
    totalCount: Int,
    availableCount: Int,
    practicedThisYearCount: Int,
    hasNewUnlock: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val tint = activityCategoryTint(category)
    val catLabel = when (lang) {
        AppLanguage.ARABIC -> category.labelAr
        AppLanguage.ENGLISH -> category.labelEn
        AppLanguage.CHINESE -> category.labelZh
    }
    val progressFraction = if (totalCount > 0) (practicedThisYearCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f

    WuxiaSurfaceCard(
        borderColor = if (hasNewUnlock) tint.copy(alpha = 0.65f) else palette.hairline,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .wuxiaPressFeedback(interactionSource)
            .wuxiaShimmer(enabled = hasNewUnlock, shimmerColor = tint)
            .clickable(interactionSource = interactionSource, indication = null) {
                feedback.tapTick()
                onClick()
            }
            .testTag("activity_cat_${category.name}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Cached ink-wash mountain ridge + glow backdrop (zero draw allocations)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val glowCenter = Offset(w * 0.84f, h * 0.24f)
                        val glowRadius = (w * 0.45f).coerceAtLeast(1f)
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.14f), Color.Transparent),
                            center = glowCenter,
                            radius = glowRadius
                        )
                        val ridge = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.84f)
                            lineTo(w * 0.34f, h * 0.72f)
                            lineTo(w * 0.68f, h * 0.82f)
                            lineTo(w, h * 0.66f)
                            lineTo(w, h)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                            drawPath(ridge, color = tint.copy(alpha = 0.08f))
                        }
                    }
            )

            // Large subtle Kanji watermark
            Text(
                text = categorySealChar(category),
                fontFamily = WuxiaDisplayFont,
                color = tint.copy(alpha = 0.14f),
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 2.dp)
                    .clearAndSetSemantics {}
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activityCategoryIcon(category),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (hasNewUnlock) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CinnabarPrimary,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "جديد"
                                    AppLanguage.ENGLISH -> "NEW"
                                    AppLanguage.CHINESE -> "新"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RicePaper,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = catLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "${formatNumber(availableCount, arabicNumerals)}/${formatNumber(totalCount, arabicNumerals)} متاح"
                        AppLanguage.ENGLISH -> "${formatNumber(availableCount, arabicNumerals)}/${formatNumber(totalCount, arabicNumerals)} ready"
                        AppLanguage.CHINESE -> "${formatNumber(availableCount, arabicNumerals)}/${formatNumber(totalCount, arabicNumerals)} 可行"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )

                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = tint,
                    trackColor = palette.elevated,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Circular Canvas cooldown gauge showing remaining cooldown years or ready state.
 */
@Composable
fun CooldownRing(
    cooldownRemaining: Int,
    maxCooldown: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val ready = cooldownRemaining <= 0
    val denom = maxCooldown.coerceAtLeast(1)
    val sweepFraction = if (ready) 1f else (1f - (cooldownRemaining.toFloat() / denom)).coerceIn(0.1f, 0.92f)
    val ringColor = if (ready) palette.positiveText else palette.dangerText
    val desc = if (ready) {
        when (lang) {
            AppLanguage.ARABIC -> "جاهز للتنفيذ"
            AppLanguage.ENGLISH -> "Ready"
            AppLanguage.CHINESE -> "已就绪"
        }
    } else {
        when (lang) {
            AppLanguage.ARABIC -> "فترة التهدئة ${formatNumber(cooldownRemaining, arabicNumerals)} سنة"
            AppLanguage.ENGLISH -> "${formatNumber(cooldownRemaining, arabicNumerals)} years cooldown"
            AppLanguage.CHINESE -> "冷却 ${formatNumber(cooldownRemaining, arabicNumerals)} 年"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val stroke = 3.dp.toPx()
                    val trackStroke = Stroke(width = stroke)
                    val arcStroke = Stroke(width = stroke, cap = StrokeCap.Round)
                    onDrawBehind {
                        drawCircle(color = palette.hairline, style = trackStroke)
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepFraction,
                            useCenter = false,
                            style = arcStroke
                        )
                    }
                }
        )
        if (ready) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = ringColor,
                modifier = Modifier.size(15.dp)
            )
        } else {
            Text(
                text = "${formatNumber(cooldownRemaining, arabicNumerals)}${if (lang == AppLanguage.CHINESE) "年" else if (lang == AppLanguage.ARABIC) "س" else "y"}",
                style = MaterialTheme.typography.labelSmall,
                color = ringColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Before → After outcome preview chips inside the Activity Detail sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityBeforeAfterGrid(
    character: Character,
    act: ActivityInfo,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current

    data class PreviewEntry(val label: String, val before: String, val after: String, val positive: Boolean)

    val entries = buildList {
        if (act.wealthCost != 0L || act.wealthDelta != 0L) {
            val before = character.stats.wealth
            val after = (before - act.wealthCost + act.wealthDelta).coerceAtLeast(0L)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الفضة"
                        AppLanguage.ENGLISH -> "Silver"
                        AppLanguage.CHINESE -> "银两"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = after >= before
                )
            )
        }
        if (act.qiCost != 0 || act.qiDelta != 0) {
            val before = character.cultivation.qiCurrent
            val after = (before - act.qiCost + act.qiDelta).coerceIn(0, character.cultivation.qiPool)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "التشي"
                        AppLanguage.ENGLISH -> "Qi"
                        AppLanguage.CHINESE -> "真气"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = after >= before
                )
            )
        }
        if (act.healthDelta != 0) {
            val before = character.stats.health
            val after = (before + act.healthDelta).coerceIn(0, 100)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الصحة"
                        AppLanguage.ENGLISH -> "Health"
                        AppLanguage.CHINESE -> "健康"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = act.healthDelta > 0
                )
            )
        }
        if (act.cultivationProgressDelta != 0) {
            val before = character.cultivation.progress
            val after = (before + act.cultivationProgressDelta).coerceAtMost(120)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الزراعة"
                        AppLanguage.ENGLISH -> "Cultivation"
                        AppLanguage.CHINESE -> "修为"
                    },
                    before = "${formatNumber(before, arabicNumerals)}%",
                    after = "${formatNumber(after, arabicNumerals)}%",
                    positive = act.cultivationProgressDelta > 0
                )
            )
        }
        if (act.smartsDelta != 0) {
            val before = character.stats.smarts
            val after = (before + act.smartsDelta).coerceIn(0, 100)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الذكاء"
                        AppLanguage.ENGLISH -> "Smarts"
                        AppLanguage.CHINESE -> "智慧"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = act.smartsDelta > 0
                )
            )
        }
        if (act.reputationDelta != 0) {
            val before = character.stats.reputation
            val after = (before + act.reputationDelta).coerceIn(0, 100)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "السمعة"
                        AppLanguage.ENGLISH -> "Reputation"
                        AppLanguage.CHINESE -> "声望"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = act.reputationDelta > 0
                )
            )
        }
        if (act.karmaDelta != 0) {
            val before = character.stats.karma
            val after = (before + act.karmaDelta).coerceIn(-100, 100)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الكارما"
                        AppLanguage.ENGLISH -> "Karma"
                        AppLanguage.CHINESE -> "业力"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = act.karmaDelta > 0
                )
            )
        }
        if (act.debtPayAmount > 0L) {
            val before = character.debt
            val after = (before - act.debtPayAmount).coerceAtLeast(0L)
            add(
                PreviewEntry(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الدين"
                        AppLanguage.ENGLISH -> "Debt"
                        AppLanguage.CHINESE -> "债务"
                    },
                    before = formatNumber(before, arabicNumerals),
                    after = formatNumber(after, arabicNumerals),
                    positive = true
                )
            )
        }
    }

    if (entries.isNotEmpty()) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEach { entry ->
                val accent = if (entry.positive) palette.positiveText else palette.dangerText
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.elevated,
                    shadowElevation = 0.dp,
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(entry.label, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                        Text(
                            text = "${entry.before} → ${entry.after}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityRequirementChecklist(
    character: Character,
    act: ActivityInfo,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val cd = character.activityCooldowns[act.id] ?: 0

    val checks = buildList {
        add(
            (character.currentAge >= act.minAge) to when (lang) {
                AppLanguage.ARABIC -> "العمر ${formatNumber(act.minAge, arabicNumerals)}+ (الحالي ${formatNumber(character.currentAge, arabicNumerals)})"
                AppLanguage.ENGLISH -> "Age ${formatNumber(act.minAge, arabicNumerals)}+ (Current ${formatNumber(character.currentAge, arabicNumerals)})"
                AppLanguage.CHINESE -> "年龄需达 ${formatNumber(act.minAge, arabicNumerals)} 岁（当前 ${formatNumber(character.currentAge, arabicNumerals)}）"
            }
        )
        if (act.wealthCost > 0L) {
            add(
                (character.stats.wealth >= act.wealthCost) to when (lang) {
                    AppLanguage.ARABIC -> "الفضة ${formatNumber(act.wealthCost, arabicNumerals)}+ (معك ${formatNumber(character.stats.wealth, arabicNumerals)})"
                    AppLanguage.ENGLISH -> "Silver ${formatNumber(act.wealthCost, arabicNumerals)}+ (Have ${formatNumber(character.stats.wealth, arabicNumerals)})"
                    AppLanguage.CHINESE -> "银两 ${formatNumber(act.wealthCost, arabicNumerals)}+（现有 ${formatNumber(character.stats.wealth, arabicNumerals)}）"
                }
            )
        }
        if (act.qiCost > 0) {
            add(
                (character.cultivation.qiCurrent >= act.qiCost) to when (lang) {
                    AppLanguage.ARABIC -> "التشي الحالي ${formatNumber(act.qiCost, arabicNumerals)}+ (${formatNumber(character.cultivation.qiCurrent, arabicNumerals)})"
                    AppLanguage.ENGLISH -> "Current Qi ${formatNumber(act.qiCost, arabicNumerals)}+ (${formatNumber(character.cultivation.qiCurrent, arabicNumerals)})"
                    AppLanguage.CHINESE -> "真气 ${formatNumber(act.qiCost, arabicNumerals)}+（现有 ${formatNumber(character.cultivation.qiCurrent, arabicNumerals)}）"
                }
            )
        }
        add(
            (character.prisonYearsLeft == 0) to when (lang) {
                AppLanguage.ARABIC -> "طليق خارج السجن"
                AppLanguage.ENGLISH -> "Not imprisoned"
                AppLanguage.CHINESE -> "未在天牢服刑"
            }
        )
        if (cd > 0) {
            add(
                false to when (lang) {
                    AppLanguage.ARABIC -> "التهدئة متبقية: ${formatNumber(cd, arabicNumerals)} سنة"
                    AppLanguage.ENGLISH -> "Cooldown remaining: ${formatNumber(cd, arabicNumerals)} yr"
                    AppLanguage.CHINESE -> "冷却剩余：${formatNumber(cd, arabicNumerals)} 年"
                }
            )
        }
        if (act.debtPayAmount > 0L) {
            add(
                (character.debt > 0L && character.stats.wealth > 0L) to when (lang) {
                    AppLanguage.ARABIC -> "وجود دين مستحق للسداد"
                    AppLanguage.ENGLISH -> "Active debt to repay"
                    AppLanguage.CHINESE -> "存在待偿债务"
                }
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        checks.forEach { (met, text) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = if (met) palette.positiveText else palette.dangerText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (met) palette.textPrimary else palette.dangerText
                )
            }
        }
    }
}

@Composable
fun ActivityRiskMeter(act: ActivityInfo, modifier: Modifier = Modifier) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val (score, label, color) = computeActivityRisk(act, lang, palette)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "مؤشر المخاطرة"
                        AppLanguage.ENGLISH -> "Risk Meter"
                        AppLanguage.CHINESE -> "风险评估"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { score },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = palette.elevated,
            strokeCap = StrokeCap.Round
        )
    }
}

@WuxiaComponentPreviews
@Composable
private fun ActivityPathComponentsPreview() {
    val sampleChar = Character(
        id = "act_prev",
        name = "Lin Feng",
        gender = Gender.MALE,
        birthYear = 1120,
        currentAge = 18,
        seed = 123L,
        stats = Stats(qi = 45, health = 90, wealth = 150L),
        cultivation = Cultivation(progress = 60, qiPool = 80, qiCurrent = 70)
    )
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AnnualActionSlotBanner(character = sampleChar, practicedThisYear = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MapOfPathsTile(
                    category = ActivityCategory.CULTIVATION,
                    totalCount = 4,
                    availableCount = 3,
                    practicedThisYearCount = 2,
                    hasNewUnlock = true,
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )
                CooldownRing(cooldownRemaining = 2, maxCooldown = 4)
            }
        }
    }
}
