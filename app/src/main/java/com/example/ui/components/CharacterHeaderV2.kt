package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.ReputationTier
import com.example.data.model.Stats
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.rememberAnimatedLong
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarBright
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle
import kotlin.math.abs

/**
 * Deterministic procedural ink-wash martial portrait placeholder with cached Canvas geometry.
 */
@Composable
fun ProceduralPortrait(
    name: String,
    gender: Gender,
    realm: Realm,
    seed: Long,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val palette = WuxiaTheme.colors
    val aura = realm.auraColor()
    val seedHash = remember(name, seed) { abs((name.hashCode().toLong() * 31L) xor seed) }
    val robeAccent = if (seedHash % 2L == 0L) palette.cinnabar else aura

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$name · ${realm.labelEn}" }
            .clip(CircleShape)
            .background(palette.elevated)
            .border(1.2.dp, aura.copy(alpha = 0.78f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val circleClip = Path().apply { addOval(Rect(0f, 0f, w, h)) }
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(aura.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = w * 0.55f
                    )
                    val ridge = Path().apply {
                        moveTo(0f, h * 0.85f)
                        lineTo(w * 0.25f, h * 0.65f)
                        lineTo(w * 0.52f, h * 0.78f)
                        lineTo(w * 0.82f, h * 0.58f)
                        lineTo(w, h * 0.82f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val shoulders = Path().apply {
                        moveTo(w * 0.14f, h * 1.02f)
                        quadraticTo(w * 0.24f, h * 0.66f, w * 0.5f, h * 0.66f)
                        quadraticTo(w * 0.76f, h * 0.66f, w * 0.86f, h * 1.02f)
                        close()
                    }
                    val ringStroke = Stroke(width = 0.7.dp.toPx())
                    onDrawBehind {
                        clipPath(circleClip) {
                            drawCircle(brush = haloBrush, radius = w * 0.55f, center = Offset(w * 0.5f, h * 0.42f))
                            drawPath(ridge, color = palette.textTertiary.copy(alpha = 0.16f))
                            drawPath(shoulders, color = palette.base.copy(alpha = 0.88f))
                            drawLine(robeAccent.copy(alpha = 0.88f), Offset(w * 0.36f, h * 0.70f), Offset(w * 0.54f, h * 0.96f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(palette.accentGold.copy(alpha = 0.75f), Offset(w * 0.64f, h * 0.70f), Offset(w * 0.48f, h * 0.94f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(palette.textPrimary.copy(alpha = 0.90f), radius = w * 0.165f, center = Offset(w * 0.5f, h * 0.43f))
                            if (gender == Gender.MALE) {
                                drawCircle(palette.base, radius = w * 0.085f, center = Offset(w * 0.5f, h * 0.23f))
                                drawLine(palette.accentGold, Offset(w * 0.36f, h * 0.23f), Offset(w * 0.64f, h * 0.23f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            } else {
                                drawCircle(palette.base, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.24f))
                                drawLine(palette.accentGold, Offset(w * 0.32f, h * 0.20f), Offset(w * 0.68f, h * 0.27f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                        drawCircle(color = palette.hairline, radius = (w * 0.5f) - 2.dp.toPx(), center = center, style = ringStroke)
                    }
                }
        )
    }
}

/**
 * CharacterHeader v2: portrait slot, serif/Cairo hero name, age with "岁" suffix,
 * realm badge with SealStamp, CultivationOrb, location chip, animated wealth coin chip,
 * and collapsible slim bar mode when scrolled.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterHeader(
    character: Character,
    sectName: String?,
    canBreakthrough: Boolean,
    breakthroughBlocker: String? = null,
    onBreakthroughClick: () -> Unit,
    onTreatDeviationClick: () -> Unit,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    portrait: (@Composable () -> Unit)? = null
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val realmAura = character.cultivation.realm.auraColor()
    val animatedWealth = rememberAnimatedLong(character.stats.wealth)

    val repTier = ReputationTier.fromStats(character.stats.reputation, character.stats.karma)
    val repLabel = when (lang) {
        AppLanguage.ARABIC -> repTier.labelAr
        AppLanguage.ENGLISH -> repTier.labelEn
        AppLanguage.CHINESE -> repTier.labelZh
    }
    val realmSealChar = character.cultivation.realm.labelZh.take(1).ifEmpty { "武" }

    AnimatedContent(
        targetState = collapsed,
        transitionSpec = {
            fadeIn(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs)) togetherWith
                fadeOut(WuxiaMotion.fadeSpec(reducedMotion, WuxiaMotion.FastMs))
        },
        modifier = modifier,
        label = "character_header_collapse"
    ) { isCollapsed ->
        if (isCollapsed) {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = if (canBreakthrough) palette.accentGold.copy(alpha = 0.75f) else realmAura.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (portrait != null) {
                        Box(modifier = Modifier.size(36.dp)) { portrait() }
                    } else {
                        WuxiaAvatar(character = character, size = 38.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${character.name} · ${formatNumber(character.currentAge, arabicNumerals)}岁",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = character.cultivation.displayName(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CultivationOrb(
                        realm = character.cultivation.realm,
                        progressPercent = character.cultivation.progress,
                        qiCurrent = character.cultivation.qiCurrent,
                        qiPool = character.cultivation.qiPool,
                        isBreakthroughReady = canBreakthrough,
                        size = 40.dp
                    )
                    if (canBreakthrough) {
                        WuxiaButton(
                            onClick = onBreakthroughClick,
                            variant = WuxiaButtonVariant.Primary,
                            icon = Icons.Default.Bolt,
                            modifier = Modifier.testTag("breakthrough_button")
                        )
                    }
                }
            }
        } else {
            ScrollCard(
                accentColor = if (canBreakthrough) CinnabarBright else realmAura,
                backgroundColor = palette.surface,
                showCorners = true
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_jianghu_banner),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp),
                        contentScale = ContentScale.Crop,
                        alpha = if (palette.isDark) 0.25f else 0.14f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                            .drawWithCache {
                                val grad = Brush.verticalGradient(
                                    colors = listOf(
                                        realmAura.copy(alpha = 0.08f),
                                        palette.surface.copy(alpha = 0.94f)
                                    )
                                )
                                onDrawBehind { drawRect(grad) }
                            }
                    )

                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (portrait != null) {
                                portrait()
                            } else {
                                WuxiaAvatar(character = character, size = 60.dp)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = character.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.accentGold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                FlowRow(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.cinnabar,
                                        shadowElevation = 0.dp
                                    ) {
                                        Text(
                                            text = "${formatNumber(character.currentAge, arabicNumerals)}岁",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RicePaper,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${formatNumber(stringResource(R.string.generation_label, character.generation), arabicNumerals)} · $repLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            CultivationOrb(
                                realm = character.cultivation.realm,
                                progressPercent = character.cultivation.progress,
                                qiCurrent = character.cultivation.qiCurrent,
                                qiPool = character.cultivation.qiPool,
                                isBreakthroughReady = canBreakthrough,
                                size = 60.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        CloudDivider(color = realmAura.copy(alpha = 0.55f))
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, realmAura.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SealStamp(text = realmSealChar, size = 22.dp, rotationDeg = -5f)
                                    Column {
                                        Text(
                                            text = character.cultivation.displayName(lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary
                                        )
                                        if (!sectName.isNullOrBlank()) {
                                            Text(
                                                text = sectName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, palette.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = when (lang) {
                                            AppLanguage.ARABIC -> "الموقع"
                                            AppLanguage.ENGLISH -> "Location"
                                            AppLanguage.CHINESE -> "地点"
                                        },
                                        tint = palette.accentGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = character.location.displayName(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, palette.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MonetizationOn,
                                        contentDescription = stringResource(R.string.stat_wealth),
                                        tint = palette.accentGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = formatNumber(animatedWealth, arabicNumerals),
                                        style = ornamentalNumeralStyle(lang == AppLanguage.ARABIC, palette).copy(
                                            fontSize = MaterialTheme.typography.labelLarge.fontSize
                                        )
                                    )
                                }
                            }
                        }

                        if (character.prisonYearsLeft > 0 || character.debt > 0L || character.bounty > 0L) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (character.prisonYearsLeft > 0) {
                                    StatusTag(
                                        text = formatNumber(stringResource(R.string.status_prison_badge, character.prisonYearsLeft), arabicNumerals),
                                        color = palette.dangerText
                                    )
                                }
                                if (character.debt > 0L) {
                                    StatusTag(
                                        text = formatNumber(stringResource(R.string.status_debt_badge, character.debt.toInt()), arabicNumerals),
                                        color = palette.warningText
                                    )
                                }
                                if (character.bounty > 0L) {
                                    StatusTag(
                                        text = formatNumber(stringResource(R.string.status_bounty_badge, character.bounty.toInt()), arabicNumerals),
                                        color = palette.dangerText
                                    )
                                }
                            }
                        }

                        if (canBreakthrough) {
                            Spacer(modifier = Modifier.height(10.dp))
                            WuxiaButton(
                                text = stringResource(R.string.cultivation_breakthrough),
                                variant = WuxiaButtonVariant.Primary,
                                icon = Icons.Default.Bolt,
                                onClick = onBreakthroughClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("breakthrough_button")
                            )
                        } else if (breakthroughBlocker in setOf("PILL", "QI", "STAT_QI", "MAX")) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = palette.elevated,
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                            ) {
                                val blockerRes = when (breakthroughBlocker) {
                                    "PILL" -> R.string.breakthrough_need_pill
                                    "STAT_QI" -> R.string.breakthrough_need_stat_qi
                                    "MAX" -> R.string.breakthrough_max_realm
                                    else -> R.string.breakthrough_need_qi
                                }
                                Text(
                                    text = stringResource(blockerRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (character.cultivation.deviation != QiDeviationSeverity.NONE) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = palette.dangerText.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, palette.dangerText)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> character.cultivation.deviation.labelAr
                                                AppLanguage.ENGLISH -> character.cultivation.deviation.labelEn
                                                AppLanguage.CHINESE -> character.cultivation.deviation.labelZh
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary
                                        )
                                    }
                                    if (character.stats.wealth >= 100L) {
                                        WuxiaButton(
                                            text = formatNumber(stringResource(R.string.qi_deviation_treat), arabicNumerals),
                                            variant = WuxiaButtonVariant.Secondary,
                                            onClick = onTreatDeviationClick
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

private fun formatNumber(text: String, useArabicNumerals: Boolean): String {
    if (!useArabicNumerals) return text
    val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString {
        for (ch in text) {
            if (ch in '0'..'9') append(eastern[ch - '0']) else append(ch)
        }
    }
}

@Composable
private fun StatusTag(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, color)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = WuxiaTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@WuxiaComponentPreviews
@Composable
private fun CharacterHeaderV2Preview() {
    val sampleChar = Character(
        id = "preview_hero",
        name = "Lin Feng",
        gender = Gender.MALE,
        birthYear = 1120,
        currentAge = 24,
        seed = 98765L,
        generation = 2,
        stats = Stats(qi = 82, health = 92, smarts = 68, looks = 74, reputation = 48, karma = 30, wealth = 1280L),
        cultivation = Cultivation(realm = Realm.QI_ACCUMULATION, progress = 100, qiCurrent = 120, qiPool = 120)
    )
    WuxiaPreviewBox {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CharacterHeader(
                character = sampleChar,
                sectName = "Mount Hua Sword Sect",
                canBreakthrough = true,
                onBreakthroughClick = {},
                onTreatDeviationClick = {}
            )
            CharacterHeader(
                character = sampleChar,
                sectName = "Mount Hua Sword Sect",
                canBreakthrough = false,
                collapsed = true,
                onBreakthroughClick = {},
                onTreatDeviationClick = {}
            )
        }
    }
}
