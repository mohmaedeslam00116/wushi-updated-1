package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.SectInfo
import com.example.domain.engine.MarketEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

/**
 * Phase 2: regional markets, for the activities screen.
 *
 * Read-only over [Character] except the trade buttons, which report
 * through [onTradeCommodity] as (commodityName, qty, isBuy) — the
 * integrator/ViewModel owns MarketEngine.buy/sell. The tradable
 * row shows the exact charged/paid unit prices
 * ([MarketEngine.buyPriceSilver] / [MarketEngine.sellPriceSilver],
 * tax and spread included), owned quantity is
 * [MarketEngine.holdings] (the engine's own item ids — HERBS is
 * the existing herb item), buttons enable on the trade TOTAL and
 * the BLUE action-point cost (1 per 10 units), and that cost is
 * stated on the card. Other regions are read-only price rows.
 */
@Composable
fun MarketSection(
    character: Character,
    sects: List<SectInfo>,
    onTradeCommodity: (String, Int, Boolean) -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val ai = character.expansion.ai

    val currentRegion = remember(character.location.region) {
        character.location.region.canonical()
    }
    val currentMarket = remember(ai.markets, currentRegion) {
        ai.markets.firstOrNull { it.regionId == currentRegion.name }
    }
    val otherMarkets = remember(ai.markets, currentRegion) {
        ai.markets.filter { it.regionId != currentRegion.name }
            .sortedBy { it.regionId }
    }
    val sectNames = remember(sects, lang) { sects.associate { it.id to it.name(lang) } }
    val owned = remember(character.inventory) {
        Commodity.entries.associate { commodity ->
            commodity to MarketEngine.holdings(character, commodity)
        }
    }
    val blueRemaining = character.expansion.actionPoints.blueRemaining

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "市", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = marketTri(lang, "Regional Markets", "أسواق المناطق", "各地市集"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = marketTri(
                        lang,
                        "Prices move with supply, demand, sect taxes, and the safety of the roads.",
                        "الأسعار تتحرك مع العرض والطلب وضرائب الطوائف وأمان الطرق.",
                        "价格随供需、门派赋税与道路安危而动。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.Storefront,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        // ---- Current region: tradable.
        WuxiaSurfaceCard(
            elevated = true,
            borderColor = palette.accentGold.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("market_current_${currentRegion.name}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = character.location.displayName(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val controller = currentMarket?.controllingSectId
                            ?.takeIf { it.isNotBlank() }
                            ?.let { sectNames[it] ?: marketHumanize(it) }
                        Text(
                            text = buildString {
                                append(
                                    if (controller != null) {
                                        marketTri(lang, "Taxed by $controller", "تفرض الضريبة: $controller", "由${controller}征税")
                                    } else {
                                        marketTri(lang, "No sect taxes this market", "لا طائفة تفرض ضريبة هنا", "无门派在此征税")
                                    }
                                )
                                append(" · ")
                                append(marketTri(lang, "Tax", "الضريبة", "税率"))
                                append(" ")
                                append(formatNumber((currentMarket?.taxPercent ?: 0).coerceIn(0, MarketEngine.TAX_CAP_PERCENT), arabicNumerals))
                                append("%")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    MarketPill(
                        text = marketTri(lang, "Your silver", "فضتك", "你的银两") + ": " +
                            formatNumber(character.stats.wealth, arabicNumerals),
                        color = palette.accentGold,
                        palette = palette
                    )
                }

                val safety = (currentMarket?.routeSafety ?: 70).coerceIn(0, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = marketSafetyColor(safety, palette),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = marketTri(lang, "Route safety", "أمان الطرق", "道路安危"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    MarketBar(
                        fraction = safety / 100f,
                        color = marketSafetyColor(safety, palette),
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatNumber(safety, arabicNumerals),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if ((currentMarket?.shockYearsLeft ?: 0) > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = palette.cinnabar,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = marketTri(
                                lang,
                                "Market shock — prices are far from normal for " +
                                    "${formatNumber(currentMarket?.shockYearsLeft ?: 0, arabicNumerals)} more year(s).",
                                "صدمة سوق — الأسعار بعيدة عن طبيعتها لعامٍ آخر أو أكثر.",
                                "市集震荡——价格远离常态，还将持续数年。"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.cinnabar
                        )
                    }
                }

                if (currentMarket == null) {
                    Text(
                        text = marketTri(
                            lang,
                            "This region's market has not stirred yet — base prices shown.",
                            "سوق هذه المنطقة لم يتحرك بعد — تُعرض الأسعار الأساسية.",
                            "此地市集尚未运转——显示基础价格。"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary
                    )
                }

                Text(
                    text = marketTri(
                        lang,
                        "Each trade costs 1 BLUE action point per 10 units " +
                            "(you have ${formatNumber(blueRemaining, arabicNumerals)}). " +
                            "Buy price includes tax; sell price is what you receive.",
                        "كل صفقة تكلّف نقطة تفاعل زرقاء واحدة لكل ١٠ وحدات " +
                            "(لديك ${formatNumber(blueRemaining, arabicNumerals)}). " +
                            "سعر الشراء شامل الضريبة؛ وسعر البيع هو ما تقبضه.",
                        "每笔交易每 10 单位耗 1 点蓝色行动点" +
                            "（你有 ${formatNumber(blueRemaining, arabicNumerals)} 点）。" +
                            "买价含税；卖价为实收。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary
                )

                Commodity.entries.forEach { commodity ->
                    MarketCommodityRow(
                        character = character,
                        commodity = commodity,
                        regionId = currentRegion.name,
                        market = currentMarket,
                        ownedQty = owned[commodity] ?: 0,
                        blueRemaining = blueRemaining,
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        palette = palette,
                        onTrade = { qty, isBuy ->
                            feedback.tapTick()
                            onTradeCommodity(commodity.name, qty, isBuy)
                        }
                    )
                }
            }
        }

        // ---- Other regions: read-only prices.
        if (otherMarkets.isNotEmpty()) {
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
            Text(
                text = marketTri(lang, "Prices Elsewhere", "الأسعار في مناطق أخرى", "其他地区价格"),
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            otherMarkets.forEach { market ->
                MarketOtherRegionCard(
                    character = character,
                    market = market,
                    sectName = market.controllingSectId
                        .takeIf { it.isNotBlank() }
                        ?.let { sectNames[it] ?: marketHumanize(it) },
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun MarketCommodityRow(
    character: Character,
    commodity: Commodity,
    regionId: String,
    market: MarketState?,
    ownedQty: Int,
    blueRemaining: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette,
    onTrade: (Int, Boolean) -> Unit
) {
    // Remember on the markets list, not the whole character: prices
    // only move when market state does.
    val markets = character.expansion.ai.markets
    val buyPrice = remember(markets, commodity, regionId) {
        MarketEngine.buyPriceSilver(character, commodity, regionId)
    }
    val sellPrice = remember(markets, commodity, regionId) {
        MarketEngine.sellPriceSilver(character, commodity, regionId)
    }
    val permille = remember(markets, commodity, regionId) {
        MarketEngine.pricePermille(character, regionId, commodity)
    }
    val supply = (market?.supply?.get(commodity.name) ?: 50).coerceIn(0, 100)
    val demand = (market?.demand?.get(commodity.name) ?: 50).coerceIn(0, 100)
    val trendColor = when {
        permille > 1050 -> palette.cinnabar
        permille < 950 -> palette.positiveText
        else -> palette.textSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_commodity_${commodity.name}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = marketCommodityName(commodity, lang),
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = when {
                    permille > 1050 -> Icons.Default.TrendingUp
                    permille < 950 -> Icons.Default.TrendingDown
                    else -> Icons.Default.TrendingFlat
                },
                contentDescription = null,
                tint = trendColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = marketTri(lang, "Buy", "شراء", "买") + " " +
                    formatNumber(buyPrice, arabicNumerals) + " · " +
                    marketTri(lang, "Sell", "بيع", "卖") + " " +
                    formatNumber(sellPrice, arabicNumerals) + " " +
                    marketTri(lang, "silver", "فضة", "两银"),
                style = MaterialTheme.typography.titleSmall,
                color = palette.accentGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = marketIndexLabel(permille, arabicNumerals),
                style = MaterialTheme.typography.labelSmall,
                color = trendColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = marketTri(lang, "Supply", "العرض", "供应"),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
            MarketBar(supply / 100f, palette.positiveText, palette, Modifier.weight(1f))
            Text(
                text = marketTri(lang, "Demand", "الطلب", "需求"),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
            MarketBar(demand / 100f, palette.warningText, palette, Modifier.weight(1f))
            Text(
                text = marketTri(lang, "Owned", "تملك", "持有") + ": " +
                    formatNumber(ownedQty, arabicNumerals),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Enable on the trade total (exact unit price x qty)
            // and the BLUE action-point cost, mirroring the engine.
            MarketTradeButton(
                label = marketTri(lang, "Buy 1", "شراء ١", "买 1"),
                enabled = character.stats.wealth >= buyPrice &&
                    blueRemaining >= MarketEngine.tradeActionPointCost(1),
                palette = palette,
                modifier = Modifier.weight(1f).testTag("market_buy1_${commodity.name}")
            ) { onTrade(1, true) }
            MarketTradeButton(
                label = marketTri(lang, "Buy 10", "شراء ١٠", "买 10"),
                enabled = character.stats.wealth >= buyPrice * 10 &&
                    blueRemaining >= MarketEngine.tradeActionPointCost(10),
                palette = palette,
                modifier = Modifier.weight(1f).testTag("market_buy10_${commodity.name}")
            ) { onTrade(10, true) }
            MarketTradeButton(
                label = marketTri(lang, "Sell 1", "بيع ١", "卖 1"),
                enabled = ownedQty >= 1 &&
                    blueRemaining >= MarketEngine.tradeActionPointCost(1),
                palette = palette,
                modifier = Modifier.weight(1f).testTag("market_sell1_${commodity.name}")
            ) { onTrade(1, false) }
            MarketTradeButton(
                label = marketTri(lang, "Sell 10", "بيع ١٠", "卖 10"),
                enabled = ownedQty >= 10 &&
                    blueRemaining >= MarketEngine.tradeActionPointCost(10),
                palette = palette,
                modifier = Modifier.weight(1f).testTag("market_sell10_${commodity.name}")
            ) { onTrade(10, false) }
        }
    }
}

@Composable
private fun MarketOtherRegionCard(
    character: Character,
    market: MarketState,
    sectName: String?,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val prices = remember(market) {
        Commodity.entries.associateWith { commodity ->
            MarketEngine.priceSilver(character, commodity, market.regionId)
        }
    }
    WuxiaSurfaceCard(
        borderColor = palette.hairline,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_other_${market.regionId}")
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
                Text(
                    text = marketRegionLabel(market.regionId, lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (market.shockYearsLeft > 0) {
                    MarketPill(
                        text = marketTri(lang, "Shock", "صدمة", "震荡"),
                        color = palette.cinnabar,
                        palette = palette
                    )
                }
                Text(
                    text = marketTri(lang, "Tax", "الضريبة", "税率") + " " +
                        formatNumber(market.taxPercent.coerceIn(0, MarketEngine.TAX_CAP_PERCENT), arabicNumerals) + "%" +
                        (sectName?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Commodity.entries.forEach { commodity ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = marketCommodityName(commodity, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatNumber(prices[commodity] ?: 0L, arabicNumerals),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = marketSafetyColor(market.routeSafety, palette),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = marketTri(lang, "Route safety", "أمان الطرق", "道路安危"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
                MarketBar(
                    fraction = market.routeSafety.coerceIn(0, 100) / 100f,
                    color = marketSafetyColor(market.routeSafety, palette),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatNumber(market.routeSafety.coerceIn(0, 100), arabicNumerals),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun MarketTradeButton(
    label: String,
    enabled: Boolean,
    palette: WuxiaPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(36.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) palette.accentGold else palette.textTertiary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MarketBar(
    fraction: Float,
    color: Color,
    palette: WuxiaPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(palette.elevated)
    ) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun MarketPill(text: String, color: Color, palette: WuxiaPalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        contentColor = color
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun marketTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private fun marketCommodityName(commodity: Commodity, lang: AppLanguage): String = when (commodity) {
    Commodity.GRAIN -> marketTri(lang, "Grain", "حبوب", "粮食")
    Commodity.HERBS -> marketTri(lang, "Herbs", "أعشاب", "药材")
    Commodity.ORE -> marketTri(lang, "Ore", "خام", "矿石")
    Commodity.WEAPONS -> marketTri(lang, "Weapons", "أسلحة", "兵器")
}

/** Permille index as a signed percent vs base, e.g. 1250 -> "+25%". */
private fun marketIndexLabel(permille: Int, arabicNumerals: Boolean): String {
    val percent = (permille - 1000) / 10
    val sign = when {
        percent > 0 -> "+"
        percent < 0 -> "−"
        else -> ""
    }
    return sign + formatNumber(kotlin.math.abs(percent), arabicNumerals) + "%"
}

private fun marketSafetyColor(safety: Int, palette: WuxiaPalette): Color = when {
    safety >= 70 -> palette.positiveText
    safety >= 40 -> palette.warningText
    else -> palette.cinnabar
}

private fun marketRegionLabel(regionId: String, lang: AppLanguage): String {
    val region = runCatching { RegionId.valueOf(regionId.trim().uppercase()) }
        .getOrNull()?.canonical() ?: return marketHumanize(regionId)
    return when (lang) {
        AppLanguage.ARABIC -> region.labelAr
        AppLanguage.ENGLISH -> region.labelEn
        AppLanguage.CHINESE -> region.labelZh
    }
}

private fun marketHumanize(id: String): String =
    id.split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        .ifBlank { id }
