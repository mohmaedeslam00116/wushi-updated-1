package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.LifeLogEntry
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
    val axes = listOf(
        RadarAxisPoint(stringResource(R.string.stat_qi), (character.stats.qi / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.qi, arabicNumerals), semantic.qi),
        RadarAxisPoint(stringResource(R.string.stat_health), (character.stats.health / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.health, arabicNumerals), palette.dangerText),
        RadarAxisPoint(stringResource(R.string.stat_smarts), (character.stats.smarts / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.smarts, arabicNumerals), palette.warningText),
        RadarAxisPoint(stringResource(R.string.stat_looks), (character.stats.looks / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.looks, arabicNumerals), semantic.charm),
        RadarAxisPoint(stringResource(R.string.stat_reputation), (character.stats.reputation / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.reputation, arabicNumerals), palette.accentGold),
        RadarAxisPoint(stringResource(R.string.stat_charisma), (character.stats.charisma / 100f).coerceIn(0.05f, 1f), formatNumber(character.stats.charisma, arabicNumerals), palette.textPrimary),
        RadarAxisPoint(stringResource(R.string.stat_wealth), (character.stats.wealth.toFloat() / 2500f).coerceIn(0.08f, 1f), formatNumber(character.stats.wealth, arabicNumerals), palette.accentGold),
        RadarAxisPoint(stringResource(R.string.stat_karma), ((character.stats.karma + 100f) / 200f).coerceIn(0.05f, 1f), formatNumber(character.stats.karma, arabicNumerals), palette.positiveText)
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
    if (character.traits.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        character.traits.forEach { t ->
            val tName = when (lang) {
                AppLanguage.ARABIC -> t.labelAr
                AppLanguage.ENGLISH -> t.labelEn
                AppLanguage.CHINESE -> t.labelZh
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.elevated,
                shadowElevation = 0.dp,
                border = BorderStroke(0.6.dp, CinnabarPrimary.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SealStamp(text = t.labelZh.take(1).ifEmpty { "命" }, size = 22.dp, rotationDeg = -4f)
                    Text(
                        text = tName,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentGold
                    )
                }
            }
        }
    }
}

enum class AchievementRarity(val labelEn: String, val labelAr: String, val labelZh: String) {
    COMMON("Common", "عادي", "凡品"),
    RARE("Rare", "نادر", "灵品"),
    MYTHIC("Mythic", "أسطوري", "仙品");

    @Composable
    fun accentColor(): Color {
        val palette = WuxiaTheme.colors
        return when (this) {
            COMMON -> palette.positiveText
            RARE -> palette.accentGold
            MYTHIC -> if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
        }
    }
}

data class AchievementCatalogEntry(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descEn: String,
    val descAr: String,
    val descZh: String,
    val rarity: AchievementRarity,
    val sealGlyph: String,
    val progressEvaluator: (Character) -> Float
)

val ACHIEVEMENT_CATALOG: List<AchievementCatalogEntry> = listOf(
    AchievementCatalogEntry(
        id = "ach_first_breath",
        titleEn = "First Breath", titleAr = "النفس الأول", titleZh = "初感气机",
        descEn = "Reach 20 Qi or awaken your first breath of Qi.",
        descAr = "الوصول إلى ٢٠ تشي أو إيقاظ أنفاسك الأولى.",
        descZh = "真气达到20或首次感应天地灵气。",
        rarity = AchievementRarity.COMMON, sealGlyph = "气",
        progressEvaluator = { c -> if (c.achievements.any { it.id == "ach_first_breath" } || "first_qi_felt" in c.flags) 1f else (c.stats.qi / 20f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_sect",
        titleEn = "Sect Initiate", titleAr = "منتسب لطائفة", titleZh = "拜入宗门",
        descEn = "Earn admission into a martial sect.",
        descAr = "الانتساب إلى إحدى الطوائف القتالية.",
        descZh = "成功拜入任意武林门派。",
        rarity = AchievementRarity.COMMON, sealGlyph = "门",
        progressEvaluator = { c -> if (c.sectId != null || c.achievements.any { it.id == "ach_sect" }) 1f else 0f }
    ),
    AchievementCatalogEntry(
        id = "ach_breakthrough",
        titleEn = "Mortal Breakthrough", titleAr = "الاختراق الأول", titleZh = "破境入气",
        descEn = "Break through to the Qi Accumulation realm.",
        descAr = "العبور إلى مقام تراكم التشي.",
        descZh = "突破至聚气境。",
        rarity = AchievementRarity.RARE, sealGlyph = "破",
        progressEvaluator = { c -> if (c.cultivation.realm.order >= 2) 1f else (c.cultivation.progress / 100f).coerceIn(0f, 0.95f) }
    ),
    AchievementCatalogEntry(
        id = "ach_tycoon",
        titleEn = "Jade Merchant", titleAr = "تاجر اليشم الثري", titleZh = "富甲一方",
        descEn = "Accumulate 2,000 Yin Bi silver in personal wealth.",
        descAr = "جمع ٢٠٠٠ قطعة فضية في ثروتك الخاصة.",
        descZh = "积攒2000银两财富。",
        rarity = AchievementRarity.RARE, sealGlyph = "富",
        progressEvaluator = { c -> (c.stats.wealth / 2000f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_legendary",
        titleEn = "Jianghu Legend", titleAr = "أسطورة الجيانغهو", titleZh = "威震江湖",
        descEn = "Reach 60 Reputation across the realm.",
        descAr = "الوصول إلى ٦٠ نقطة سمعة في أنحاء الإمبراطورية.",
        descZh = "声望达到60，名动九州。",
        rarity = AchievementRarity.RARE, sealGlyph = "名",
        progressEvaluator = { c -> (c.stats.reputation / 60f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_sect_master",
        titleEn = "Sect Leader", titleAr = "زعيم الطائفة", titleZh = "一派掌门",
        descEn = "Ascend to rank 4 leadership within your sect.",
        descAr = "الصعود إلى مرتبة القيادة الرابعة في طائفتك.",
        descZh = "晋升至门派第四阶高位。",
        rarity = AchievementRarity.MYTHIC, sealGlyph = "掌",
        progressEvaluator = { c -> (c.sectRankIndex / 4f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_origin",
        titleEn = "Origin Cultivator", titleAr = "زارع الأصل", titleZh = "踏入元道",
        descEn = "Attain the Origin Palace cultivation realm.",
        descAr = "بلوغ مقام قصر الأصل الروحي.",
        descZh = "修为踏入元宫境（第5境）。",
        rarity = AchievementRarity.MYTHIC, sealGlyph = "元",
        progressEvaluator = { c -> (c.cultivation.realm.order / 5f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_bloodline",
        titleEn = "Unbroken Bloodline", titleAr = "سلالة متصلة", titleZh = "血脉相承",
        descEn = "Continue your family legacy into Generation 2+.",
        descAr = "مواصلة إرث العائلة إلى الجيل الثاني وما بعده.",
        descZh = "家族血脉传承至第二代及以上。",
        rarity = AchievementRarity.RARE, sealGlyph = "嗣",
        progressEvaluator = { c -> if (c.generation >= 2) 1f else 0.5f }
    ),
    AchievementCatalogEntry(
        id = "ach_scholar",
        titleEn = "Imperial Scholar", titleAr = "عالم البلاط", titleZh = "博古通今",
        descEn = "Raise Smarts to 80 through study and insight.",
        descAr = "رفع الذكاء إلى ٨٠ عبر الدراسة والتأمل.",
        descZh = "智慧属性提升至80。",
        rarity = AchievementRarity.COMMON, sealGlyph = "智",
        progressEvaluator = { c -> (c.stats.smarts / 80f).coerceIn(0f, 1f) }
    ),
    AchievementCatalogEntry(
        id = "ach_tech_master",
        titleEn = "Hundred Styles", titleAr = "سيد الأساليب", titleZh = "武学宗师",
        descEn = "Master 3 or more martial techniques.",
        descAr = "إتقان ٣ تقنيات قتالية أو أكثر.",
        descZh = "习得3门及以上武学招式。",
        rarity = AchievementRarity.RARE, sealGlyph = "技",
        progressEvaluator = { c -> (c.techniques.size / 3f).coerceIn(0f, 1f) }
    )
)

@Composable
fun AchievementsCatalogTab(character: Character) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val unlockedMap = remember(character.achievements) { character.achievements.associateBy { it.id } }
    val recentUnlocked = remember(character.achievements) {
        character.achievements.sortedByDescending { it.unlockedAge }.take(4)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (recentUnlocked.isNotEmpty()) {
            item(key = "recent_achievements") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "المفتوحة حديثاً"
                            AppLanguage.ENGLISH -> "Recently Unlocked"
                            AppLanguage.CHINESE -> "近期解锁"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentUnlocked, key = { it.id }) { ach ->
                            val meta = ACHIEVEMENT_CATALOG.find { it.id == ach.id }
                            val glowColor = meta?.rarity?.accentColor() ?: palette.accentGold
                            val isBrandNew = ach.unlockedAge >= character.currentAge - 1
                            val ageLabel = when (lang) {
                                AppLanguage.ARABIC -> "عمر ${formatNumber(ach.unlockedAge, arabicNumerals)}"
                                AppLanguage.ENGLISH -> "Age ${formatNumber(ach.unlockedAge, arabicNumerals)}"
                                AppLanguage.CHINESE -> "${formatNumber(ach.unlockedAge, arabicNumerals)}岁"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.8.dp, glowColor.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .width(176.dp)
                                    .wuxiaShimmer(enabled = isBrandNew, shimmerColor = glowColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SealStamp(text = meta?.sealGlyph ?: "功", size = 28.dp, rotationDeg = -5f)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ach.title(lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glowColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ageLabel,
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
        }

        val pairs = ACHIEVEMENT_CATALOG.chunked(2)
        itemsIndexed(pairs, key = { idx, _ -> "ach_row_$idx" }) { _, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { entry ->
                    val unlocked = unlockedMap[entry.id]
                    val progress = if (unlocked != null) 1f else entry.progressEvaluator(character)
                    val isUnlocked = unlocked != null || progress >= 1f
                    val isNewlyUnlocked = unlocked != null && unlocked.unlockedAge >= character.currentAge - 1
                    val glow = entry.rarity.accentColor()
                    val title = when (lang) {
                        AppLanguage.ARABIC -> entry.titleAr
                        AppLanguage.ENGLISH -> entry.titleEn
                        AppLanguage.CHINESE -> entry.titleZh
                    }
                    val desc = when (lang) {
                        AppLanguage.ARABIC -> entry.descAr
                        AppLanguage.ENGLISH -> entry.descEn
                        AppLanguage.CHINESE -> entry.descZh
                    }
                    val rarityLabel = when (lang) {
                        AppLanguage.ARABIC -> entry.rarity.labelAr
                        AppLanguage.ENGLISH -> entry.rarity.labelEn
                        AppLanguage.CHINESE -> entry.rarity.labelZh
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUnlocked) palette.elevated else palette.surface,
                        shadowElevation = 0.dp,
                        border = BorderStroke(
                            width = if (isUnlocked) 1.dp else 0.5.dp,
                            color = if (isUnlocked) glow.copy(alpha = 0.72f) else palette.hairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (isUnlocked) 1f else 0.78f)
                            .wuxiaShimmer(enabled = isNewlyUnlocked, shimmerColor = glow)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isUnlocked) {
                                    SealStamp(text = entry.sealGlyph, size = 28.dp, rotationDeg = -6f)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.base)
                                            .border(0.5.dp, palette.hairline, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = when (lang) {
                                                AppLanguage.ARABIC -> "مغلق"
                                                AppLanguage.ENGLISH -> "Locked"
                                                AppLanguage.CHINESE -> "未解锁"
                                            },
                                            tint = palette.textTertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = rarityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUnlocked) glow else palette.textTertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isUnlocked) palette.textPrimary else palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isUnlocked) glow else palette.accentGold.copy(alpha = 0.55f),
                                trackColor = palette.base
                            )
                            Text(
                                text = if (unlocked != null) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "عمر ${formatNumber(unlocked.unlockedAge, arabicNumerals)}"
                                        AppLanguage.ENGLISH -> "Age ${formatNumber(unlocked.unlockedAge, arabicNumerals)}"
                                        AppLanguage.CHINESE -> "${formatNumber(unlocked.unlockedAge, arabicNumerals)}岁"
                                    }
                                } else {
                                    "${formatNumber((progress * 100).toInt(), arabicNumerals)}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) glow else palette.textTertiary
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegacyChronicleTab(
    character: Character,
    savedCharacters: Collection<Character>,
    onOpenFamilyTree: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val deceasedSaves = remember(savedCharacters) {
        savedCharacters.filter { !it.isAlive }.sortedByDescending { it.birthYear + it.currentAge }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bloodline Summary Stats + Family Tree Launcher
        item(key = "lineage_summary") {
            WuxiaSurfaceCard(
                borderColor = palette.accentGold.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.profile_lineage),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = formatNumber(character.generation, arabicNumerals),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.accentGold
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الجيل الحالي"
                                    AppLanguage.ENGLISH -> "Generation"
                                    AppLanguage.CHINESE -> "当前世代"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary
                            )
                        }
                        Column {
                            Text(
                                text = formatNumber(character.bloodlineHistory.size + deceasedSaves.size, arabicNumerals),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.positiveText
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الأسلاف"
                                    AppLanguage.ENGLISH -> "Past Lives"
                                    AppLanguage.CHINESE -> "前世先祖"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary
                            )
                        }
                        Column {
                            Text(
                                text = formatNumber(character.ribbons.size + character.techniques.size, arabicNumerals),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.warningText
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الموروثات"
                                    AppLanguage.ENGLISH -> "Heirlooms"
                                    AppLanguage.CHINESE -> "传世家宝"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary
                            )
                        }
                    }

                    WuxiaButton(
                        onClick = onOpenFamilyTree,
                        text = when (lang) {
                            AppLanguage.ARABIC -> "استعراض شجرة العائلة التفاعلية"
                            AppLanguage.ENGLISH -> "Open Interactive Family Tree"
                            AppLanguage.CHINESE -> "查看交互式家族世系图"
                        },
                        icon = Icons.Default.AccountTree,
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier.fillMaxWidth().testTag("open_legacy_family_tree")
                    )
                }
            }
        }

        // Heirlooms Card
        item(key = "heirlooms") {
            WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الموروثات والأوسمة العائلية"
                            AppLanguage.ENGLISH -> "Heirlooms & Lineage Ribbons"
                            AppLanguage.CHINESE -> "传家信物与世系勋带"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (character.ribbons.isEmpty() && character.inventory.isEmpty()) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "لم تُورَّث مقتنيات أو أوسمة بعد."
                                AppLanguage.ENGLISH -> "No heirloom ribbons or relics recorded yet."
                                AppLanguage.CHINESE -> "尚未留存传家勋带或信物。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textTertiary
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            character.ribbons.forEach { r ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.elevated,
                                    border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(14.dp))
                                        Text(r, style = MaterialTheme.typography.labelSmall, color = palette.accentGold)
                                    }
                                }
                            }
                            character.inventory.take(6).forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.elevated,
                                    border = BorderStroke(0.5.dp, palette.hairline)
                                ) {
                                    Text(
                                        text = "${item.displayName(lang)} ×${formatNumber(item.quantity, arabicNumerals)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Past Lives Gallery (Tombstones)
        item(key = "tombstones_header") {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "معرض الحيوات السابقة (شواهد الذكرى)"
                    AppLanguage.ENGLISH -> "Past Lives Gallery"
                    AppLanguage.CHINESE -> "往世英灵碑廊"
                },
                style = MaterialTheme.typography.titleLarge,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (character.bloodlineHistory.isEmpty() && deceasedSaves.isEmpty()) {
            item(key = "tombstones_empty") {
                EmptyState(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "لم تُطوَ صفحات الأسلاف بعد"
                        AppLanguage.ENGLISH -> "No Ancestral Tombstones Yet"
                        AppLanguage.CHINESE -> "尚无先祖碑文记录"
                    },
                    message = when (lang) {
                        AppLanguage.ARABIC -> "عند إكمال حياة وتوريثها ستظهر شواهدهم هنا."
                        AppLanguage.ENGLISH -> "Complete a life or pass the torch to an heir to enshrine their tombstone here."
                        AppLanguage.CHINESE -> "完成一世江湖并传宗接代后，先祖碑刻将永载于此。"
                    },
                    sealChar = "碑"
                )
            }
        } else {
            val reversedBloodline = character.bloodlineHistory.reversed()
            itemsIndexed(reversedBloodline, key = { idx, rec -> "blood_${rec.generation}_${rec.name}_$idx" }) { _, rec ->
                val genStr = formatNumber(rec.generation, arabicNumerals)
                TombstoneRecordCard(
                    name = rec.name,
                    years = "${formatNumber(rec.birthYear, arabicNumerals)}–${formatNumber(rec.deathYear, arabicNumerals)}",
                    realmLabel = rec.realmLabel,
                    epitaph = when (lang) {
                        AppLanguage.ARABIC -> "الجيل $genStr · ${rec.ribbon}"
                        AppLanguage.ENGLISH -> "Gen $genStr · ${rec.ribbon}"
                        AppLanguage.CHINESE -> "第${genStr}代 · ${rec.ribbon}"
                    },
                    avatarCharacter = null
                )
            }
            items(deceasedSaves, key = { it.id }) { past ->
                val epitaph = past.achievements.maxByOrNull { it.unlockedAge }?.title(lang)
                    ?: (past.causeOfDeath ?: past.cultivation.displayName(lang))
                TombstoneRecordCard(
                    name = past.name,
                    years = "${formatNumber(past.birthYear, arabicNumerals)}–${formatNumber(past.birthYear + past.currentAge, arabicNumerals)}",
                    realmLabel = past.cultivation.displayName(lang),
                    epitaph = epitaph,
                    avatarCharacter = past
                )
            }
        }
    }
}

@Composable
fun TombstoneRecordCard(
    name: String,
    years: String,
    realmLabel: String,
    epitaph: String,
    avatarCharacter: Character?
) {
    val palette = WuxiaTheme.colors
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.8.dp, palette.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (avatarCharacter != null) {
                WuxiaAvatar(character = avatarCharacter, size = 50.dp, inkFadeProgress = 0.72f)
            } else {
                SealStamp(text = "碑", size = 40.dp, rotationDeg = -4f)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "$name · $years",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold
                )
                Text(
                    text = realmLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "\"$epitaph\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary
                )
            }
        }
    }
}

private enum class JournalTag(val labelEn: String, val labelAr: String, val labelZh: String) {
    ALL("All", "الكل", "全部"),
    MILESTONE("Milestone", "معلم", "里程碑"),
    CULTIVATION("Cultivation", "زراعة", "修行"),
    COMBAT("Combat", "قتال", "交锋"),
    BOND("Bond", "رابطة", "情义"),
    FORTUNE("Fortune", "حظ", "奇遇")
}

private fun classifyJournalTag(entry: LifeLogEntry): JournalTag {
    val t = "${entry.textEn} ${entry.textZh} ${entry.textAr}".lowercase()
    return when {
        entry.isMilestone -> JournalTag.MILESTONE
        "breakthrough" in t || "qi" in t || "realm" in t || "突破" in t || "真气" in t -> JournalTag.CULTIVATION
        "duel" in t || "combat" in t || "bandit" in t || "defeat" in t || "比武" in t || "交手" in t -> JournalTag.COMBAT
        "marriage" in t || "child" in t || "friend" in t || "master" in t || "宗门" in t || "结交" in t -> JournalTag.BOND
        else -> JournalTag.FORTUNE
    }
}

@Composable
fun JournalTimelineTab(character: Character) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    var query by remember(character.id) { mutableStateOf("") }
    var selectedTag by remember(character.id) { mutableStateOf(JournalTag.ALL) }

    val memorable = remember(character.lifeLog) {
        character.lifeLog.filter { it.isMilestone }.takeLast(5).reversed()
    }

    val filtered = remember(character.lifeLog, query, selectedTag, lang) {
        val q = query.trim()
        character.lifeLog.reversed().filter { entry ->
            val tagOk = selectedTag == JournalTag.ALL || classifyJournalTag(entry) == selectedTag
            val qOk = q.isEmpty() || entry.text(lang).contains(q, ignoreCase = true)
            tagOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (memorable.isNotEmpty()) {
            item(key = "memorable_moments") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "محطات خالدة"
                                AppLanguage.ENGLISH -> "Memorable Moments"
                                AppLanguage.CHINESE -> "难忘时刻"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        memorable.forEach { m ->
                            val mAgeLabel = when (lang) {
                                AppLanguage.ARABIC -> "عمر ${formatNumber(m.age, arabicNumerals)}"
                                AppLanguage.ENGLISH -> "Age ${formatNumber(m.age, arabicNumerals)}"
                                AppLanguage.CHINESE -> "${formatNumber(m.age, arabicNumerals)}岁"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.6f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = mAgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = m.text(lang),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        when (lang) {
                            AppLanguage.ARABIC -> "ابحث في اليوميات..."
                            AppLanguage.ENGLISH -> "Search journal entries..."
                            AppLanguage.CHINESE -> "搜索江湖日志..."
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                feedback.tapTick()
                                query = ""
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = when (lang) {
                                    AppLanguage.ARABIC -> "مسح البحث"
                                    AppLanguage.ENGLISH -> "Clear"
                                    AppLanguage.CHINESE -> "清除"
                                }
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("journal_search_input")
            )
        }

        item(key = "tag_filters") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                JournalTag.entries.forEach { tag ->
                    val label = when (lang) {
                        AppLanguage.ARABIC -> tag.labelAr
                        AppLanguage.ENGLISH -> tag.labelEn
                        AppLanguage.CHINESE -> tag.labelZh
                    }
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = {
                            feedback.tapTick()
                            selectedTag = tag
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "journal_empty") {
                Text(
                    text = stringResource(R.string.life_feed_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                )
            }
        } else {
            itemsIndexed(filtered, key = { idx, entry -> "${idx}_${entry.age}_${entry.textEn.hashCode()}" }) { _, entry ->
                val tag = classifyJournalTag(entry)
                val tagLabel = when (lang) {
                    AppLanguage.ARABIC -> tag.labelAr
                    AppLanguage.ENGLISH -> tag.labelEn
                    AppLanguage.CHINESE -> tag.labelZh
                }
                val entryAgeLabel = when (lang) {
                    AppLanguage.ARABIC -> "عمر ${formatNumber(entry.age, arabicNumerals)}"
                    AppLanguage.ENGLISH -> "Age ${formatNumber(entry.age, arabicNumerals)}"
                    AppLanguage.CHINESE -> "${formatNumber(entry.age, arabicNumerals)}岁"
                }
                WuxiaSurfaceCard(
                    borderColor = if (entry.isMilestone) palette.accentGold.copy(alpha = 0.5f) else palette.hairline,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$entryAgeLabel (${formatNumber(character.birthYear + entry.age, arabicNumerals)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tagLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isMilestone) palette.accentGold else palette.positiveText
                            )
                        }
                        Text(
                            text = entry.text(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}
