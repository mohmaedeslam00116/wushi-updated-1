package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiCoreState
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.DisasterState
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.RegionPopulation
import com.example.data.model.SectInfo
import com.example.data.model.TerritoryState
import com.example.domain.engine.MarketEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

/**
 * WP-E (AI Phase 3): the territory map — who holds the eight regions,
 * who is contesting them, what calamity is unfolding where, and how
 * the people of each region are faring, under the current era.
 *
 * Read-only over [Character] (`character.expansion.ai`): era banner,
 * then one card per [RegionId.activeRegions] entry in that order.
 * [sects] only resolves sect ids to localized names (humanized when
 * the catalog is not supplied), exactly like [SectDiplomacySection]
 * and [MarketSection]. Grain/herb buy prices come from the real
 * [MarketEngine.buyPriceSilver] and only render when a market state
 * exists for the region, so an unseeded world never shows invented
 * prices.
 *
 * Travel is optional and real: pass [regions] + [onTravelRegion]
 * (the existing `(RegionInfo, cityIndex)` callback the regions UI
 * already uses) and non-current cards grow a travel button gated
 * exactly like the region inspector (red AP, silver, Nascent Soul +
 * region realm, not imprisoned). Without them the cards are purely
 * read-only — no dummy buttons. Embeddable plain [Column].
 */
@Composable
fun TerritoryMapSection(
    character: Character,
    sects: List<SectInfo> = emptyList(),
    regions: List<RegionInfo> = emptyList(),
    onTravelRegion: ((RegionInfo, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val ai = character.expansion.ai

    val sectNames = remember(sects, lang) { sects.associate { it.id to it.name(lang) } }
    val cards = remember(
        ai.territories, ai.populations, ai.disasters, ai.migrations,
        character.location.region
    ) {
        territoryCards(ai, character.location.region.canonical())
    }
    // Old save / before the first Phase 3 tick: nothing has been
    // seeded yet, and the default era (PROSPERITY from age 0) would
    // be a lie, so the whole section is one honest empty state.
    val unseeded = ai.territories.isEmpty() &&
        ai.populations.isEmpty() && ai.disasters.isEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("territory_map_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "图", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = territoryTri(lang, "Territory Map", "خريطة الأقاليم", "天下舆图"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = territoryTri(
                        lang,
                        "Who holds each region, who contests it, and how its people fare.",
                        "من يمسك بكل إقليم، ومن ينازعه عليه، وكيف حال أهله.",
                        "何派据何地、何人来争、百姓安否，尽在此图。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        if (unseeded) {
            EmptyState(
                title = territoryTri(lang, "The Map Is Still Uninked", "الخريطة لم تُرسم بعد", "舆图未绘"),
                message = territoryTri(
                    lang,
                    "No sect has yet staked a claim the teahouses can name. As years pass, " +
                        "control, contests, calamities, and the temper of the age will be charted here.",
                    "لم تطالب أي طائفة بعد بأرضٍ تستطيع المقاهي تسميتها. مع مرور السنوات " +
                        "ستُرسم هنا السيطرة والمنازعات والكوارث ومزاج العصر.",
                    "尚无门派据地之名传到茶馆。岁月流转，控制、争夺、灾祸与时代风气将在此呈现。"
                ),
                sealChar = "图"
            )
        } else {
            TerritoryEraBanner(
                ai = ai,
                currentAge = character.currentAge,
                lang = lang,
                arabicNumerals = arabicNumerals,
                palette = palette
            )
            cards.forEach { card ->
                // One card per active region, so the region is a
                // stable unique key.
                key(card.region) {
                    TerritoryRegionCard(
                        character = character,
                        card = card,
                        sectNames = sectNames,
                        regionInfo = regions.firstOrNull {
                            it.id == card.region.name
                        },
                        onTravelRegion = onTravelRegion,
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        palette = palette
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Era banner
// ---------------------------------------------------------------------------

@Composable
private fun TerritoryEraBanner(
    ai: AiCoreState,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val era = ai.era
    val years = territoryEraYearsIn(era.startedAge, currentAge)
    val accent = territoryEraAccent(era.kind, palette)
    ScrollCard(
        accentColor = accent,
        backgroundColor = palette.elevated,
        modifier = Modifier.testTag("territory_era_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SealStamp(text = "世", size = 32.dp, rotationDeg = -5f)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = territoryEraLabel(era.kind, lang),
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = when {
                            years <= 0 -> territoryTri(
                                lang,
                                "The age has just turned.",
                                "العصر قد انقلب للتو.",
                                "时代刚刚转折。"
                            )
                            years == 1 -> territoryTri(
                                lang,
                                "One year into this age.",
                                "عام واحد في هذا العصر.",
                                "此世已历一年。"
                            )
                            else -> when (lang) {
                                AppLanguage.ARABIC ->
                                    "${formatNumber(years, arabicNumerals)} سنوات في هذا العصر."
                                AppLanguage.ENGLISH ->
                                    "${formatNumber(years, arabicNumerals)} years into this age."
                                AppLanguage.CHINESE ->
                                    "此世已历${formatNumber(years, arabicNumerals)}年。"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            CloudDivider(color = accent.copy(alpha = 0.45f))
            TerritoryMeterRow(
                label = territoryTri(lang, "Turmoil", "الاضطراب", "动荡"),
                value = era.turmoilIndex,
                fraction = era.turmoilIndex.coerceIn(0, 100) / 100f,
                color = palette.dangerText,
                arabicNumerals = arabicNumerals,
                palette = palette
            )
            TerritoryMeterRow(
                label = territoryTri(lang, "Prosperity", "الرخاء", "繁荣"),
                value = era.prosperityIndex,
                fraction = era.prosperityIndex.coerceIn(0, 100) / 100f,
                color = palette.positiveText,
                arabicNumerals = arabicNumerals,
                palette = palette
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Region card
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TerritoryRegionCard(
    character: Character,
    card: TerritoryCardModel,
    sectNames: Map<String, String>,
    regionInfo: RegionInfo?,
    onTravelRegion: ((RegionInfo, Int) -> Unit)?,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val feedback = rememberWuxiaFeedback()
    val territory = card.territory
    val controllerId = territory?.controllerSectId?.takeIf { it.isNotBlank() }
    val contestedById = territory?.contestedBySectId?.takeIf { it.isNotBlank() }
    val controllerName = controllerId?.let { sectNames[it] ?: territoryHumanize(it) }
    val contestedName = contestedById?.let { sectNames[it] ?: territoryHumanize(it) }
    val heldByPlayerSect = controllerId != null && controllerId == character.sectId
    val truceYears = territory?.let {
        territoryTruceYearsLeft(it.truceUntilAge, character.currentAge)
    }
    val accent = when {
        card.isCurrentRegion -> palette.positiveText
        contestedById != null -> palette.cinnabar
        heldByPlayerSect -> palette.accentGold
        else -> palette.hairline
    }

    // Real buy prices, only when this region's market has seeded.
    val markets = character.expansion.ai.markets
    val hasMarket = remember(markets, card.region) {
        markets.any { it.regionId == card.region.name }
    }
    val grainPrice = remember(markets, card.region) {
        if (hasMarket) {
            MarketEngine.buyPriceSilver(character, Commodity.GRAIN, card.region.name)
        } else {
            null
        }
    }
    val herbPrice = remember(markets, card.region) {
        if (hasMarket) {
            MarketEngine.buyPriceSilver(character, Commodity.HERBS, card.region.name)
        } else {
            null
        }
    }

    WuxiaSurfaceCard(
        elevated = card.isCurrentRegion || heldByPlayerSect,
        borderColor = accent.copy(alpha = if (card.isCurrentRegion) 0.75f else 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("territory_card_${card.region.name}")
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
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = if (card.isCurrentRegion) palette.positiveText else palette.accentGold,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = territoryRegionLabel(card.region, lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (card.isCurrentRegion) {
                    TerritoryPill(
                        text = territoryTri(lang, "You are here", "أنت هنا", "你在此地"),
                        color = palette.positiveText,
                        palette = palette
                    )
                }
                if (heldByPlayerSect) {
                    TerritoryPill(
                        text = territoryTri(lang, "Your sect", "طائفتك", "你的门派"),
                        color = palette.accentGold,
                        palette = palette
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (controllerName != null) {
                        when (lang) {
                            AppLanguage.ARABIC -> "بيد $controllerName"
                            AppLanguage.ENGLISH -> "Held by $controllerName"
                            AppLanguage.CHINESE -> "由${controllerName}掌控"
                        }
                    } else {
                        territoryTri(
                            lang,
                            "Unclaimed — local powers answer to no sect",
                            "بلا صاحب — القوى المحلية لا تخضع لطائفة",
                            "无主之地——地方势力不听命于任何门派"
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (controllerName != null) palette.textPrimary else palette.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (territory != null) {
                TerritoryMeterRow(
                    label = territoryTri(lang, "Control", "السيطرة", "控制"),
                    value = territory.control,
                    fraction = territory.control.coerceIn(0, 100) / 100f,
                    color = when {
                        contestedById != null -> palette.cinnabar
                        controllerId == null -> palette.textTertiary
                        else -> palette.accentGold
                    },
                    arabicNumerals = arabicNumerals,
                    palette = palette,
                    valueSuffix = "%"
                )
            }

            // War / truce / calamity badges.
            val badges = buildList {
                if (contestedName != null) {
                    add(
                        TerritoryBadge(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "متنازع عليه: $contestedName يزحف"
                                AppLanguage.ENGLISH -> "Contested — $contestedName marches"
                                AppLanguage.CHINESE -> "争夺中——${contestedName}进犯"
                            } + territoryWarWearinessSuffix(territory, lang, arabicNumerals),
                            color = palette.cinnabar
                        )
                    )
                }
                if (truceYears != null && truceYears > 0) {
                    add(
                        TerritoryBadge(
                            text = when (lang) {
                                AppLanguage.ARABIC ->
                                    "هدنة: ${formatNumber(truceYears, arabicNumerals)} سنوات متبقية"
                                AppLanguage.ENGLISH ->
                                    "Truce — ${formatNumber(truceYears, arabicNumerals)} year(s) left"
                                AppLanguage.CHINESE ->
                                    "停战——尚余${formatNumber(truceYears, arabicNumerals)}年"
                            },
                            color = palette.positiveText
                        )
                    )
                }
                card.disasters.forEach { disaster ->
                    add(
                        TerritoryBadge(
                            text = territoryDisasterBadge(disaster, lang, arabicNumerals),
                            color = if (disaster.severity >= 60) {
                                palette.cinnabar
                            } else {
                                palette.warningText
                            }
                        )
                    )
                }
            }
            if (badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    badges.forEach { badge ->
                        TerritoryPill(text = badge.text, color = badge.color, palette = palette)
                    }
                }
            }

            // Safety / law / people, two meters per row.
            val meters = buildList {
                if (territory != null) {
                    add(
                        TerritoryMeter(
                            territoryTri(lang, "Safety", "الأمان", "安危"),
                            territory.safety,
                            territory.safety.coerceIn(0, 100) / 100f,
                            territorySafetyColor(territory.safety, palette)
                        )
                    )
                    add(
                        TerritoryMeter(
                            territoryTri(lang, "Law", "القانون", "法度"),
                            territory.lawStrictness,
                            territory.lawStrictness.coerceIn(0, 100) / 100f,
                            palette.accentGold.copy(alpha = 0.85f)
                        )
                    )
                }
                card.population?.let { population ->
                    add(
                        TerritoryMeter(
                            territoryTri(lang, "People", "السكان", "人口"),
                            population.populationIndex,
                            population.populationIndex.coerceIn(0, 200) / 200f,
                            palette.positiveText
                        )
                    )
                    add(
                        TerritoryMeter(
                            territoryTri(lang, "Prosperity", "الرخاء", "繁荣"),
                            population.prosperity,
                            population.prosperity.coerceIn(0, 100) / 100f,
                            palette.accentGold.copy(alpha = 0.85f)
                        )
                    )
                }
            }
            meters.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { meter ->
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = meter.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(58.dp)
                            )
                            TerritoryBar(
                                fraction = meter.fraction,
                                color = meter.color,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatNumber(meter.value, arabicNumerals),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    if (pair.size == 1) Box(modifier = Modifier.weight(1f))
                }
            }
            if (card.population != null) {
                Text(
                    text = territoryTri(
                        lang,
                        "People 100 = this region's ordinary headcount.",
                        "السكان ١٠٠ = العدد المعتاد لهذا الإقليم.",
                        "人口 100 为此地常数。"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
            }

            if (grainPrice != null && herbPrice != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = palette.accentGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = territoryTri(lang, "Buy prices", "أسعار الشراء", "买价") + ": " +
                            territoryTri(lang, "Grain", "حبوب", "粮食") + " " +
                            formatNumber(grainPrice, arabicNumerals) + " · " +
                            territoryTri(lang, "Herbs", "أعشاب", "药材") + " " +
                            formatNumber(herbPrice, arabicNumerals) + " " +
                            territoryTri(lang, "silver", "فضة", "两银"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            card.latestMigration?.let { migration ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = territoryMigrationLine(migration, card.region, lang, arabicNumerals),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Real travel, only when the integrator supplied the
            // existing callback + catalog; gated like the inspector.
            if (onTravelRegion != null && regionInfo != null && !card.isCurrentRegion) {
                val blocker = territoryTravelBlocker(character, regionInfo, lang)
                OutlinedButton(
                    onClick = {
                        feedback.tapTick()
                        onTravelRegion(regionInfo, 0)
                    },
                    enabled = blocker == null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("territory_travel_${card.region.name}")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = if (blocker == null) palette.accentGold else palette.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = " " + territoryTri(lang, "Travel here", "السفر إلى هنا", "前往此地") +
                            " (${formatNumber(regionInfo.travelCost, arabicNumerals)} " +
                            territoryTri(lang, "silver", "فضة", "两银") + ")",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (blocker == null) palette.accentGold else palette.textTertiary,
                        maxLines = 1
                    )
                }
                if (blocker != null) {
                    Text(
                        text = blocker,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.warningText
                    )
                }
            }
        }
    }
}

private data class TerritoryBadge(val text: String, val color: Color)

private data class TerritoryMeter(
    val label: String,
    val value: Int,
    val fraction: Float,
    val color: Color
)

@Composable
private fun TerritoryMeterRow(
    label: String,
    value: Int,
    fraction: Float,
    color: Color,
    arabicNumerals: Boolean,
    palette: WuxiaPalette,
    valueSuffix: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(76.dp)
        )
        TerritoryBar(
            fraction = fraction,
            color = color,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatNumber(value.coerceAtLeast(0), arabicNumerals) + valueSuffix,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun TerritoryBar(
    fraction: Float,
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
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun TerritoryPill(text: String, color: Color, palette: WuxiaPalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.13f),
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Pure helpers (internal so a future feature test source set can cover
// them; the feature modules currently have no test harness — see the
// WP-E report. No Compose, no state: inputs in, labels/models out.)
// ---------------------------------------------------------------------------

/** One region's joined Phase 3 state, in [RegionId.activeRegions] order. */
internal data class TerritoryCardModel(
    val region: RegionId,
    val territory: TerritoryState?,
    val population: RegionPopulation?,
    val disasters: List<DisasterState>,
    val latestMigration: MigrationRecord?,
    val isCurrentRegion: Boolean
)

/**
 * Joins territories / populations / disasters / migrations onto the
 * eight active regions. Stored region ids are canonicalized first
 * (a legacy id names the same place as its canonical region), the
 * first entry per region wins, disasters sort gravest-first, and
 * the latest migration touching the region (in or out) is kept.
 * Missing pieces stay null/empty — the card renders what exists.
 */
internal fun territoryCards(
    ai: AiCoreState,
    currentRegion: RegionId
): List<TerritoryCardModel> {
    fun canonicalOf(regionId: String): RegionId? =
        runCatching { RegionId.valueOf(regionId.trim().uppercase()) }
            .getOrNull()?.canonical()

    val territoryByRegion = LinkedHashMap<RegionId, TerritoryState>()
    ai.territories.forEach { territory ->
        canonicalOf(territory.regionId)?.let { region ->
            if (region !in territoryByRegion) territoryByRegion[region] = territory
        }
    }
    val populationByRegion = LinkedHashMap<RegionId, RegionPopulation>()
    ai.populations.forEach { population ->
        canonicalOf(population.regionId)?.let { region ->
            if (region !in populationByRegion) populationByRegion[region] = population
        }
    }
    return RegionId.activeRegions.map { region ->
        TerritoryCardModel(
            region = region,
            territory = territoryByRegion[region],
            population = populationByRegion[region],
            disasters = ai.disasters
                .filter { canonicalOf(it.regionId) == region }
                .sortedByDescending { it.severity },
            latestMigration = ai.migrations
                .filter {
                    canonicalOf(it.fromRegionId) == region ||
                        canonicalOf(it.toRegionId) == region
                }
                .maxByOrNull { it.age },
            isCurrentRegion = region == currentRegion
        )
    }
}

/** Years the current era has run; never negative (heir rebases). */
internal fun territoryEraYearsIn(startedAge: Int, currentAge: Int): Int =
    (currentAge - startedAge).coerceAtLeast(0)

/** Years of truce left, or null when no truce is in force. */
internal fun territoryTruceYearsLeft(truceUntilAge: Int, currentAge: Int): Int? =
    if (truceUntilAge > currentAge) truceUntilAge - currentAge else null

internal fun territoryTri(lang: AppLanguage, en: String, ar: String, zh: String): String =
    when (lang) {
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
        AppLanguage.CHINESE -> zh
    }

/** "sect_azure_cloud" -> "Azure Cloud"; fallback when no catalog name. */
internal fun territoryHumanize(id: String): String =
    id.removePrefix("sect_").removePrefix("npc_").removePrefix("fam_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { id }

internal fun territoryRegionLabel(region: RegionId, lang: AppLanguage): String = when (lang) {
    AppLanguage.ARABIC -> region.labelAr
    AppLanguage.ENGLISH -> region.labelEn
    AppLanguage.CHINESE -> region.labelZh
}

/** EraKind vocabulary -> trilingual age name; unknown kinds humanize. */
internal fun territoryEraLabel(kind: String, lang: AppLanguage): String =
    when (kind.trim().uppercase()) {
        "PROSPERITY" -> territoryTri(lang, "Age of Prosperity", "عصر الرخاء", "盛世")
        "TURMOIL" -> territoryTri(lang, "Age of Turmoil", "عصر الاضطراب", "乱世")
        "STAGNATION" -> territoryTri(lang, "Age of Stagnation", "عصر الركود", "停滞之世")
        "RECOVERY" -> territoryTri(lang, "Age of Recovery", "عصر التعافي", "复苏之世")
        else -> territoryHumanize(kind)
    }

private fun territoryEraAccent(kind: String, palette: WuxiaPalette): Color =
    when (kind.trim().uppercase()) {
        "TURMOIL" -> palette.cinnabar
        "PROSPERITY" -> palette.positiveText
        "RECOVERY" -> palette.accentGold
        else -> palette.warningText
    }

/** DisasterKind vocabulary -> trilingual label; unknown kinds humanize. */
internal fun territoryDisasterKindLabel(kind: String, lang: AppLanguage): String =
    when (kind.trim().uppercase()) {
        "DROUGHT" -> territoryTri(lang, "Drought", "جفاف", "干旱")
        "FLOOD" -> territoryTri(lang, "Flood", "فيضان", "洪水")
        "PLAGUE" -> territoryTri(lang, "Plague", "وباء", "瘟疫")
        "MINE_COLLAPSE" -> territoryTri(lang, "Mine collapse", "انهيار منجم", "矿难")
        "FAMINE" -> territoryTri(lang, "Famine", "مجاعة", "饥荒")
        "HARSH_WINTER" -> territoryTri(lang, "Harsh winter", "شتاء قاسٍ", "严冬")
        else -> territoryHumanize(kind)
    }

/** DisasterPhase vocabulary -> trilingual label; unknown phases humanize. */
internal fun territoryDisasterPhaseLabel(phase: String, lang: AppLanguage): String =
    when (phase.trim().uppercase()) {
        "WARNING" -> territoryTri(lang, "warning signs", "علامات تحذير", "预兆")
        "ACTIVE" -> territoryTri(lang, "raging now", "جارية الآن", "肆虐中")
        "RECOVERY" -> territoryTri(lang, "recovering", "في التعافي", "恢复中")
        else -> territoryHumanize(phase)
    }

internal fun territoryDisasterBadge(
    disaster: DisasterState,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val kind = territoryDisasterKindLabel(disaster.kind, lang)
    val phase = territoryDisasterPhaseLabel(disaster.phase, lang)
    val severity = formatNumber(disaster.severity.coerceIn(0, 100), arabicNumerals)
    return when (lang) {
        AppLanguage.ARABIC -> "$kind — $phase · الشدة $severity"
        AppLanguage.ENGLISH -> "$kind — $phase · severity $severity"
        AppLanguage.CHINESE -> "$kind——$phase · 烈度 $severity"
    }
}

private fun territoryWarWearinessSuffix(
    territory: TerritoryState?,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val exhaustion = territory?.warExhaustion?.coerceIn(0, 100) ?: return ""
    if (exhaustion < 40) return ""
    val value = formatNumber(exhaustion, arabicNumerals)
    return when (lang) {
        AppLanguage.ARABIC -> " · إنهاك الحرب $value"
        AppLanguage.ENGLISH -> " · war weariness $value"
        AppLanguage.CHINESE -> " · 战疲 $value"
    }
}

/** Migration reason vocabulary -> trilingual label; fallback humanizes. */
internal fun territoryMigrationReasonLabel(reason: String, lang: AppLanguage): String =
    when (reason.trim().uppercase()) {
        "DISASTER" -> territoryTri(lang, "fleeing calamity", "هرباً من كارثة", "避灾")
        "WAR" -> territoryTri(lang, "fleeing war", "هرباً من الحرب", "避战")
        "PROSPERITY" -> territoryTri(lang, "seeking better lives", "طلباً لحياة أفضل", "谋生")
        "FAMINE" -> territoryTri(lang, "fleeing famine", "هرباً من المجاعة", "避饥")
        "PLAGUE" -> territoryTri(lang, "fleeing plague", "هرباً من الوباء", "避疫")
        "TAX" -> territoryTri(lang, "fleeing heavy levies", "هرباً من الجبايات", "避重税")
        else -> territoryHumanize(reason)
    }

internal fun territoryMigrationLine(
    migration: MigrationRecord,
    region: RegionId,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val households = formatNumber(migration.households.coerceAtLeast(0), arabicNumerals)
    val reason = territoryMigrationReasonLabel(migration.reason, lang)
    val incoming = runCatching {
        RegionId.valueOf(migration.toRegionId.trim().uppercase()).canonical()
    }.getOrNull() == region
    return if (incoming) {
        when (lang) {
            AppLanguage.ARABIC -> "وصلت $households أسرة، $reason."
            AppLanguage.ENGLISH -> "$households households settled here, $reason."
            AppLanguage.CHINESE -> "$households 户人家迁入此地，$reason。"
        }
    } else {
        when (lang) {
            AppLanguage.ARABIC -> "رحلت $households أسرة، $reason."
            AppLanguage.ENGLISH -> "$households households left, $reason."
            AppLanguage.CHINESE -> "$households 户人家迁离此地，$reason。"
        }
    }
}

private fun territorySafetyColor(safety: Int, palette: WuxiaPalette): Color = when {
    safety >= 70 -> palette.positiveText
    safety >= 40 -> palette.warningText
    else -> palette.cinnabar
}

/**
 * Why travel to [regionInfo] is blocked right now, or null when it
 * is open. Mirrors the region inspector's gate and the engine's
 * checks (imprisonment, Nascent Soul, region realm, silver) plus
 * the red action point the inspector requires.
 */
internal fun territoryTravelBlocker(
    character: Character,
    regionInfo: RegionInfo,
    lang: AppLanguage
): String? {
    val ap = character.expansion.actionPoints
    val hasRedAp = ap.redRemaining > 0 ||
        (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
    return when {
        character.prisonYearsLeft > 0 -> territoryTri(
            lang,
            "You cannot travel while imprisoned.",
            "لا يمكنك السفر أثناء السجن.",
            "身陷囹圄，无法出行。"
        )
        !character.cultivation.realm.allowsInterRegionTravel -> territoryTri(
            lang,
            "Inter-region travel opens at Nascent Soul (realm 4).",
            "السفر بين الأقاليم يُفتح عند الروح الوليدة (الرتبة ٤).",
            "跨地区旅行需达元婴境（第四境）。"
        )
        character.cultivation.realm.order < regionInfo.requiredRealmOrder -> territoryTri(
            lang,
            "This region demands a higher cultivation realm.",
            "هذا الإقليم يتطلب رتبة زراعة أعلى.",
            "此地需要更高的修为境界。"
        )
        character.stats.wealth < regionInfo.travelCost -> territoryTri(
            lang,
            "Not enough silver for the road.",
            "فضتك لا تكفي لتكاليف الطريق.",
            "银两不足以支付路费。"
        )
        !hasRedAp -> territoryTri(
            lang,
            "Needs 1 red exploration point.",
            "يحتاج نقطة استكشاف حمراء واحدة.",
            "需要 1 点红色探索点。"
        )
        else -> null
    }
}
