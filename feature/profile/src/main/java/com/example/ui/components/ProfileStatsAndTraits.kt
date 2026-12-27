package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.InnateTalentId
import com.example.data.model.InnateTalentSpec
import com.example.data.model.LifeLogEntry
import com.example.data.model.TalentRarity
import com.example.ui.animation.wuxiaShimmer
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.components.decor.YinYangKarmaBar
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class RadarAxisPoint(
    val label: String,
    val normalized: Float,
    val displayValue: String,
    val color: Color
)

@Composable
fun StatRadarChart(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val qiLabel = when (lang) { AppLanguage.ARABIC -> "التشي"; AppLanguage.ENGLISH -> "Qi"; AppLanguage.CHINESE -> "真气" }
    val healthLabel = when (lang) { AppLanguage.ARABIC -> "الصحة"; AppLanguage.ENGLISH -> "Health"; AppLanguage.CHINESE -> "体魄" }
    val smartsLabel = when (lang) { AppLanguage.ARABIC -> "الذكاء"; AppLanguage.ENGLISH -> "Smarts"; AppLanguage.CHINESE -> "智慧" }
    val looksLabel = when (lang) { AppLanguage.ARABIC -> "المظهر"; AppLanguage.ENGLISH -> "Looks"; AppLanguage.CHINESE -> "容貌" }
    val repLabel = when (lang) { AppLanguage.ARABIC -> "السمعة"; AppLanguage.ENGLISH -> "Reputation"; AppLanguage.CHINESE -> "声望" }
    val charismaLabel = when (lang) { AppLanguage.ARABIC -> "الجاذبية"; AppLanguage.ENGLISH -> "Charisma"; AppLanguage.CHINESE -> "魅力" }
    val wealthLabel = when (lang) { AppLanguage.ARABIC -> "الثروة"; AppLanguage.ENGLISH -> "Wealth"; AppLanguage.CHINESE -> "银两" }
    val karmaLabel = when (lang) { AppLanguage.ARABIC -> "الكارما"; AppLanguage.ENGLISH -> "Karma"; AppLanguage.CHINESE -> "因果" }
    val axes = listOf(
        RadarAxisPoint(qiLabel, (character.stats.qi / 150f).coerceIn(0.05f, 1f), formatNumber(character.stats.qi, arabicNumerals), semantic.qi),
        RadarAxisPoint(healthLabel, (character.stats.health / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.health, arabicNumerals), palette.dangerText),
        RadarAxisPoint(smartsLabel, (character.stats.smarts / 150f).coerceIn(0.05f, 1f), formatNumber(character.stats.smarts, arabicNumerals), palette.warningText),
        RadarAxisPoint(looksLabel, (character.stats.looks / 150f).coerceIn(0.05f, 1f), formatNumber(character.stats.looks, arabicNumerals), semantic.charm),
        RadarAxisPoint(repLabel, (character.stats.reputation / 150f).coerceIn(0.05f, 1f), formatNumber(character.stats.reputation, arabicNumerals), palette.accentGold),
        RadarAxisPoint(charismaLabel, (character.stats.charisma / 150f).coerceIn(0.05f, 1f), formatNumber(character.stats.charisma, arabicNumerals), palette.textPrimary),
        RadarAxisPoint(wealthLabel, (character.stats.wealth.toFloat() / 2500f).coerceIn(0.08f, 1f), formatNumber(character.stats.wealth, arabicNumerals), palette.accentGold),
        RadarAxisPoint(karmaLabel, ((character.stats.karma + 100f) / 200f).coerceIn(0.05f, 1f), formatNumber(character.stats.karma, arabicNumerals), palette.positiveText)
    )
    val radarSummary = axes.joinToString(", ") { "${it.label} ${it.displayValue}" }
    val radarLabel = when (lang) {
        AppLanguage.ARABIC -> "مخطط رادار القدرات: $radarSummary"
        AppLanguage.ENGLISH -> "Attributes radar chart: $radarSummary"
        AppLanguage.CHINESE -> "属性雷达图：$radarSummary"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .semantics { contentDescription = radarLabel },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(185.dp)
                    .drawWithCache {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val maxR = (size.minDimension * 0.44f).coerceAtLeast(1f)
                        val count = axes.size

                        val ringRatios = listOf(0.25f, 0.5f, 0.75f, 1f)
                        val ringPaths = ringRatios.map { ratio ->
                            Path().apply {
                                for (i in 0 until count) {
                                    val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                                    val px = cx + (maxR * ratio * cos(angle)).toFloat()
                                    val py = cy + (maxR * ratio * sin(angle)).toFloat()
                                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                                }
                                close()
                            }
                        }
                        val outerRingStroke = Stroke(width = 1.dp.toPx())
                        val innerRingStroke = Stroke(width = 0.6.dp.toPx())
                        val spokeStrokeW = 0.7.dp.toPx()
                        val spokeEnds = List(count) { i ->
                            val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                            Offset(cx + (maxR * cos(angle)).toFloat(), cy + (maxR * sin(angle)).toFloat())
                        }

                        val vertices = axes.mapIndexed { i, axis ->
                            val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                            Offset(
                                x = cx + (maxR * axis.normalized * cos(angle)).toFloat(),
                                y = cy + (maxR * axis.normalized * sin(angle)).toFloat()
                            )
                        }
                        val polyPath = Path().apply {
                            vertices.forEachIndexed { idx, pt ->
                                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        val fillBrush = Brush.radialGradient(
                            colors = listOf(semantic.qi.copy(alpha = 0.36f), palette.accentGold.copy(alpha = 0.20f)),
                            center = Offset(cx, cy),
                            radius = maxR
                        )
                        val polyStroke = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
                        val vertexRadius = 3.5.dp.toPx()

                        onDrawBehind {
                            ringPaths.forEachIndexed { idx, path ->
                                val isOuter = idx == ringPaths.lastIndex
                                drawPath(
                                    path = path,
                                    color = palette.hairline.copy(alpha = if (isOuter) 0.55f else 0.25f),
                                    style = if (isOuter) outerRingStroke else innerRingStroke
                                )
                            }
                            spokeEnds.forEach { end ->
                                drawLine(
                                    color = palette.hairline.copy(alpha = 0.28f),
                                    start = Offset(cx, cy),
                                    end = end,
                                    strokeWidth = spokeStrokeW
                                )
                            }
                            drawPath(path = polyPath, brush = fillBrush)
                            drawPath(path = polyPath, color = palette.accentGold, style = polyStroke)
                            vertices.forEachIndexed { i, pt ->
                                drawCircle(color = axes[i].color, radius = vertexRadius, center = pt)
                            }
                        }
                    }
            )
        }

        // Compact 2-column attribute sparklines grid
        val rows = axes.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEachIndexed { colIdx, axis ->
                        val seedOffset = rowIdx * 2 + colIdx
                        StatSparklineTile(
                            axis = axis,
                            seed = character.seed + seedOffset * 97L,
                            age = character.currentAge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        YinYangKarmaBar(karma = character.stats.karma)
    }
}

@Composable
private fun StatSparklineTile(
    axis: RadarAxisPoint,
    seed: Long,
    age: Int,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val points = remember(axis.normalized, seed, age) {
        val steps = 6
        val base = (axis.normalized * 0.45f).coerceIn(0.1f, 0.85f)
        List(steps) { idx ->
            if (idx == steps - 1) axis.normalized
            else {
                val frac = idx / (steps - 1f)
                val jitter = (((seed + idx * 31L) % 17) - 8) * 0.015f
                (base + (axis.normalized - base) * frac + jitter).coerceIn(0.08f, 1f)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, palette.hairline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = axis.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = axis.displayValue,
                    style = MaterialTheme.typography.titleMedium,
                    color = axis.color,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 22.dp)
                    .clearAndSetSemantics {}
                    .drawWithCache {
                        val path = Path().apply {
                            points.forEachIndexed { idx, norm ->
                                val px = (idx / (points.size - 1f)) * size.width
                                val py = size.height * (1f - norm * 0.85f) - 2f
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                        }
                        val lineStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val lastPt = Offset(size.width, size.height * (1f - points.last() * 0.85f) - 2f)
                        val dotRadius = 2.4.dp.toPx()
                        onDrawBehind {
                            drawPath(path = path, color = axis.color, style = lineStroke)
                            drawCircle(color = axis.color, radius = dotRadius, center = lastPt)
                        }
                    }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TraitSealsRow(character: Character) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val feedback = rememberWuxiaFeedback()
    val allIds = remember(character.traits, character.expansion.innateTalentIds) {
        (character.traits.map { InnateTalentId.fromTrait(it) } + character.expansion.innateTalentIds).distinct()
    }
    if (allIds.isEmpty()) return

    var selectedSpec by remember { mutableStateOf<InnateTalentSpec?>(null) }
    selectedSpec?.let { spec ->
        TalentDetailDialog(spec = spec, onDismiss = { selectedSpec = null })
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        allIds.forEach { tid ->
            val spec = BirthAndPhysiqueCatalog.specFor(tid)
            val rStyle = talentRarityStyle(spec.rarity)
            val isApex = spec.rarity == TalentRarity.APEX
            Surface(
                shape = RoundedCornerShape(if (isApex) 13.dp else 10.dp),
                color = rStyle.cardTint,
                shadowElevation = if (spec.rarity.tierOrder >= TalentRarity.EARTH.tierOrder) 2.dp else 0.dp,
                border = BorderStroke(rStyle.borderWidthDp.dp, rStyle.borderColor.copy(alpha = 0.85f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable {
                        feedback.tapTick()
                        selectedSpec = spec
                    }
                    .testTag("profile_trait_chip_${tid.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(rStyle.secondaryGlow, Color.Transparent)
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SealStamp(text = rStyle.sealGlyph, size = 24.dp, rotationDeg = -4f)
                    Column {
                        Text(
                            text = spec.name(lang),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isApex) Color(0xFFFFD166) else palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = spec.rarity.label(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun UnifiedCharacterBiographyCard(
    character: Character,
    sect: com.example.data.model.SectInfo? = null,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val exp = character.expansion
    val omen = com.example.data.model.BirthOmenCatalog.findOrDefault(exp.birthOmenId)

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.58f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("character_biography_panel")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "السيرة الذاتية وأصل المولد"
                        AppLanguage.ENGLISH -> "Unified Character Biography"
                        AppLanguage.CHINESE -> "完整人物生平志传"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                SealStamp(text = "传", size = 26.dp, rotationDeg = -5f)
            }
            CloudDivider()

            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "الاسم والجنس"; AppLanguage.ENGLISH -> "Identity"; AppLanguage.CHINESE -> "姓名性别" },
                value = "${character.name} · ${when (lang) { AppLanguage.ARABIC -> character.gender.labelAr; AppLanguage.ENGLISH -> character.gender.labelEn; AppLanguage.CHINESE -> character.gender.labelZh }} (${formatNumber(character.currentAge, arabicNumerals)})"
            )
            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "موطن النشأة"; AppLanguage.ENGLISH -> "Birthplace & Region"; AppLanguage.CHINESE -> "出身地域" },
                value = character.location.displayName(lang)
            )
            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "الخلفية العائلية"; AppLanguage.ENGLISH -> "Background"; AppLanguage.CHINESE -> "身世背景" },
                value = when (lang) {
                    AppLanguage.ARABIC -> exp.background.labelAr
                    AppLanguage.ENGLISH -> exp.background.labelEn
                    AppLanguage.CHINESE -> exp.background.labelZh
                }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> exp.background.summaryAr
                    else -> exp.background.summaryEn
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (lang) { AppLanguage.ARABIC -> "طابع الميلاد"; AppLanguage.ENGLISH -> "Birth Omen"; AppLanguage.CHINESE -> "出生天兆" },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BirthOmenVectorIcon(
                        omenId = omen.id,
                        tint = palette.accentGold,
                        size = 20.dp
                    )
                    Text(
                        text = omen.name(lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = omen.effectSummary(lang),
                style = MaterialTheme.typography.labelSmall,
                color = palette.positiveText
            )

            if (sect != null) {
                BiographyFieldRow(
                    label = when (lang) { AppLanguage.ARABIC -> "الطائفة والرتبة"; AppLanguage.ENGLISH -> "Sect & Rank"; AppLanguage.CHINESE -> "所属门派" },
                    value = "${sect.name(lang)} · ${sect.rankLabel(character.sectRankIndex, lang)}"
                )
            }
            val careerLabel = when (lang) {
                AppLanguage.ARABIC -> character.careerTitleAr
                AppLanguage.ENGLISH -> character.careerTitleEn
                AppLanguage.CHINESE -> character.careerTitleZh
            }
            if (!careerLabel.isNullOrBlank()) {
                BiographyFieldRow(
                    label = when (lang) { AppLanguage.ARABIC -> "المهنة الحالية"; AppLanguage.ENGLISH -> "Career"; AppLanguage.CHINESE -> "当前职业" },
                    value = careerLabel
                )
            }

            CloudDivider()

            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "الجذر الروحي"; AppLanguage.ENGLISH -> "Spiritual Root"; AppLanguage.CHINESE -> "灵根资质" },
                value = "${exp.rootProfile.displayName(lang)} · ${exp.rootProfile.quality.label(lang)} (${formatNumber(exp.rootProfile.purity, arabicNumerals)}%)"
            )
            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "خطوط الطول"; AppLanguage.ENGLISH -> "Meridians"; AppLanguage.CHINESE -> "经脉阶段" },
                value = exp.meridianProfile.stage.label(lang)
            )
            BiographyFieldRow(
                label = when (lang) { AppLanguage.ARABIC -> "بحر الدانتيان"; AppLanguage.ENGLISH -> "Dantian Sea"; AppLanguage.CHINESE -> "丹田气海" },
                value = if (exp.dantian.dantianOpened) {
                    when (lang) { AppLanguage.ARABIC -> "مفتوح (${formatNumber(exp.dantian.purity, arabicNumerals)}% نقاء)"; AppLanguage.ENGLISH -> "Opened (${formatNumber(exp.dantian.purity, arabicNumerals)}% purity)"; AppLanguage.CHINESE -> "已辟 (纯净${formatNumber(exp.dantian.purity, arabicNumerals)}%)" }
                } else {
                    when (lang) { AppLanguage.ARABIC -> "مغلق"; AppLanguage.ENGLISH -> "Locked"; AppLanguage.CHINESE -> "未辟" }
                }
            )
            exp.fateStar?.let { star ->
                BiographyFieldRow(
                    label = when (lang) { AppLanguage.ARABIC -> "نجم المصير"; AppLanguage.ENGLISH -> "Fate Star"; AppLanguage.CHINESE -> "命宫星宿" },
                    value = star.name(lang)
                )
            }
            exp.specialPhysique?.let { phys ->
                val physName = com.example.data.model.BirthAndPhysiqueCatalog.physiquesById[phys.physiqueId]?.name(lang) ?: phys.physiqueId
                BiographyFieldRow(
                    label = when (lang) { AppLanguage.ARABIC -> "البنية الجسدية"; AppLanguage.ENGLISH -> "Special Physique"; AppLanguage.CHINESE -> "特殊体质" },
                    value = physName
                )
            }
            if (exp.innateTalentIds.isNotEmpty()) {
                BiographyFieldRow(
                    label = when (lang) { AppLanguage.ARABIC -> "المواهب الفطرية"; AppLanguage.ENGLISH -> "Innate Talents"; AppLanguage.CHINESE -> "先天禀赋" },
                    value = exp.innateTalentIds.joinToString(" · ") {
                        com.example.data.model.BirthAndPhysiqueCatalog.specFor(it).name(lang)
                    }
                )
            }
        }
    }
}

@Composable
private fun BiographyFieldRow(label: String, value: String) {
    val palette = WuxiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.62f)
        )
    }
}
