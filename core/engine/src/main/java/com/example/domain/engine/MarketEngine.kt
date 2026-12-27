package com.example.domain.engine

import com.example.data.model.ActionPointType
import com.example.data.model.AiWorldAdjustments
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.Commodity
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.InventoryItem
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.SectInfo
import com.example.data.model.SectMoveKind
import kotlin.math.abs

/**
 * What one yearly market tick did (Phase 2, WP0 contract). Mirrors
 * [AiNpcEffects]: [chronicle] already appended (capped),
 * [salientBeats] the player-visible subset, [gossipSeeds] merged by
 * the caller via [AiCoreEngine.mergeGossip] exactly once.
 * [routeSafetyDelta] / [taxSilverCollected] / [wealthDelta] are
 * already applied to the returned character, do NOT re-apply;
 * [dangerDelta] feeds the director only.
 */
data class AiMarketEffects(
    val chronicle: List<ChronicleEntry> = emptyList(),
    val salientBeats: List<ChronicleEntry> = emptyList(),
    val gossipSeeds: List<GossipItem> = emptyList(),
    val routeSafetyDelta: Int = 0,
    val taxSilverCollected: Long = 0L,
    val wealthDelta: Long = 0L,
    val dangerDelta: Int = 0
)

/**
 * Regional markets (Phase 2): one market per canonical region
 * ([RegionId.activeRegions], cap [AiTuning.MAX_MARKETS]), four
 * commodities, permille price indices (1000 = base) hard-clamped
 * 400..2500 ([AiTuning.PRICE_INDEX_MIN_PERMILLE]..MAX). Int math
 * only; silver is Long at the boundary.
 *
 * Yearly price formation per region/commodity: supply/demand drift
 * (fork `ai-market-<region>-<age>`) and revert halfway toward the
 * levels implied by the regional equilibrium; the index
 * mean-reverts [MEAN_REVERSION_PERCENT]% toward equilibrium
 * (scarcity/abundance table: desert grain dear, southern herbs
 * cheap, ...); then an imbalance move capped at
 * ±[MAX_PRICE_MOVE_PERCENT_PER_YEAR]%, where imbalance is the
 * DEVIATION from equilibrium levels —
 * ((demand-eqDemand) - (supply-eqSupply)) / 4 percent — never raw
 * demand-minus-supply: at equilibrium levels the move is zero in
 * every region, so a dear-but-balanced desert grain market does not
 * inflate forever (the old raw formula diverged to the clamp).
 * Sect-move shocks and the folded
 * [AiSectEffects.priceDeltaPercent]/regionSafetyDelta in the
 * player's region add on top; the total yearly step is additionally
 * capped at [AiTuning.PRICE_INDEX_MAX_STEP_PER_YEAR] permille.
 * Quiet years keep every index within ~±15% of equilibrium
 * (pinned by test).
 *
 * Sect moves land here (Phase 1 computed, never applied):
 * DECLARE_WAR/RAID_RIVAL cut route safety by 8 and lift indices 6%
 * in BOTH sects' canonical regions with a 3-year shock (war year +
 * two more); RAISE_TAXES +3 tax (engine cap [TAX_CAP_PERCENT]) and
 * +3% indices in the actor's region, LOWER_TAXES inverse;
 * HOST_TOURNAMENT raises demand; MAKE_PEACE restores safety and
 * ends shocks. Ongoing war campaigns are not moves, so they reach
 * the player region only via the folded deltas (bounded overlap).
 * Controlling sect = highest-influence sect agent seated in the
 * region (legacy names canonicalized), (re)assigned only while
 * unclaimed or when the holder leaves the catalog AND the catalog
 * seats a replacement in that region (per-region proof, not a
 * sect homed in all 8 regions — the real catalog seats none in
 * the Phase 3 regions, whose authority is the territory layer:
 * a JADE_ARCHIPELAGO claim by a coast sect stands via territory
 * even though no sect is homed there) — stable control.
 * Tax cannot ratchet: in a region with no open territory contest,
 * taxPercent above the holder rate (3 + aggression/10,
 * 2 unclaimed) decays toward it by [TAX_PEACE_DECAY_PER_YEAR]
 * points a year after that year's tax deltas, so war levies and
 * RAISE_TAXES bumps unwind in peace instead of pinning at the
 * cap (a rate below the holder's is left alone — LOWER_TAXES
 * persists until someone raises it).
 * Population is real demand: each region's populationIndex /
 * prosperity shift its demand equilibrium by
 * ((index-100)/8 + (prosperity-50)/10) capped ±10 and its supply
 * equilibrium by ((index-100)/20 + (prosperity-50)/25) capped
 * ±4 (more people eat more than they produce); the price
 * imbalance still reads against the unshifted equilibrium, so a
 * crowded prosperous region prices dearer than a sparse poor one.
 *
 * Trade ([buy]/[sell], player's region) prices from the single
 * source [priceSilver]: buy unit =
 * ceil(ceil(priceSilver x (100+tax)/100) x 106/100), sell unit =
 * floor(priceSilver x 88/100); [buyPriceSilver]/[sellPriceSilver]
 * are exactly what is charged/paid, tax clamped to
 * [TAX_CAP_PERCENT] at charge time whatever a save carries.
 * Spread + tax + price impact (±2 index points per unit beyond 10,
 * capped [MAX_TRADE_IMPACT_POINTS]; hoarding lifts, dumping sinks)
 * make buy-then-sell a guaranteed loss. Depth caps, enforced
 * engine-side: qty <= [MAX_TRADE_QTY] per trade, buy qty <=
 * supply x2, sell qty <= demand x2, holdings <= [MAX_HOLDINGS];
 * wealth/stock never negative; rejects return the character
 * unchanged with an Arabic message (black-market buy style).
 * Action points scale with size: 1 BLUE per [UNITS_PER_ACTION_POINT]
 * units or part thereof (the market-negotiation pattern) — the UI
 * must surface that. Repeated same-year trades also burn market
 * depth: a trade moves supply/demand by qty/2 against the trader
 * (see [applyTradeShock]), and the yearly tick only reverts half
 * of it, so depth is a per-year budget, not a faucet. A buy's tax
 * slice is credited to the controlling sect agent's wealth stat
 * (bounded +1..3).
 *
 * Manipulation deeds are NOT recorded here: buy/sell carry no RNG
 * and no manipulation DeedKind exists, so the integrator should
 * record a CRIME/NEUTRAL deed via AiCoreEngine when a trade moves
 * the index materially (qty > 10); [applyTradeShock] is the hook
 * for scripted shocks.
 *
 * Determinism: pure Character -> Character; sorted by regionId;
 * [SeededRNG] fork-only (`ai-market-seed-<region>`,
 * `ai-market-<region>-<age>`); [ensureSeeded] idempotent, old-save
 * safe; [tickYear] no-ops if every market already ticked this age.
 */
object MarketEngine {

    /** Demand/supply price move cap, percent per year. */
    const val MAX_PRICE_MOVE_PERCENT_PER_YEAR = 18

    /** Mean-reversion pull toward equilibrium, percent per year. */
    const val MEAN_REVERSION_PERCENT = 15

    /** Tax cap, percent; mirrors AiTuning.MARKET_TAX_MAX_PERCENT. */
    const val TAX_CAP_PERCENT = 30

    /** Hard cap on units in a single buy/sell, whatever the depth. */
    const val MAX_TRADE_QTY = 20

    /** Units per BLUE action point a trade costs (rounded up). */
    const val UNITS_PER_ACTION_POINT = 10

    /** Max units of one commodity the player may hold. */
    const val MAX_HOLDINGS = 999

    /** Units per trade that move no price; beyond this, impact applies. */
    const val IMPACT_FREE_UNITS = 10

    /** Index points of price impact per unit beyond [IMPACT_FREE_UNITS]. */
    const val IMPACT_POINTS_PER_UNIT = 2

    /** Market-depth cap on one trade's price impact, index points. */
    const val MAX_TRADE_IMPACT_POINTS = 100

    private const val BUY_MARKUP_PERCENT = 106
    private const val SELL_FACTOR_PERCENT = 88
    private const val WAR_SAFETY_CUT = 8
    private const val WAR_PRICE_PERCENT = 6
    private const val WAR_SHOCK_YEARS = 3
    private const val TAX_MOVE_POINTS = 3
    private const val TAX_PRICE_PERCENT = 3
    private const val TOURNAMENT_DEMAND = 12
    private const val PEACE_SAFETY_GAIN = 6
    private const val PEACE_PRICE_PERCENT = -4
    private const val SEED_JITTER_POINTS = 40
    private const val DEFAULT_TAX_CONTROLLED = 5
    private const val DEFAULT_TAX_UNCLAIMED = 2
    private const val SALIENT_PRICE_MOVE_PERCENT = 10

    /** Tax points unwound per peaceful year toward the holder rate. */
    const val TAX_PEACE_DECAY_PER_YEAR = 2

    private val actionPoints = ActionPointEngine()

    /**
     * Equilibrium permille index per canonical region/commodity —
     * long-run price gravity. Central plains grow grain and host
     * the trade hub; the north has grain/ore but few herbs; the
     * desert imports grain/herbs dear and hungers for weapons; the
     * southern border is herb country; the coast forges/trades
     * weapons cheaply and imports ore.
     */
    private val EQUILIBRIUM: Map<RegionId, Map<Commodity, Int>> = mapOf(
        RegionId.CENTRAL_PLAINS to mapOf(
            Commodity.GRAIN to 900, Commodity.HERBS to 1050,
            Commodity.ORE to 1100, Commodity.WEAPONS to 950
        ),
        RegionId.NORTHERN_PLAINS to mapOf(
            Commodity.GRAIN to 850, Commodity.HERBS to 1150,
            Commodity.ORE to 800, Commodity.WEAPONS to 900
        ),
        RegionId.DESERTS to mapOf(
            Commodity.GRAIN to 1500, Commodity.HERBS to 1300,
            Commodity.ORE to 950, Commodity.WEAPONS to 1200
        ),
        RegionId.SOUTHERN_BORDER to mapOf(
            Commodity.GRAIN to 950, Commodity.HERBS to 650,
            Commodity.ORE to 1150, Commodity.WEAPONS to 1100
        ),
        RegionId.COASTS to mapOf(
            Commodity.GRAIN to 1050, Commodity.HERBS to 1000,
            Commodity.ORE to 1250, Commodity.WEAPONS to 850
        ),
        // Phase 3 regions. Verdant Basin: cheapest grain in the
        // world and rich herb gardens, but no mines. Ashen Wastes:
        // cheapest ore and earth-fire forged weapons, imports nearly
        // all food and herbs. Jade Archipelago: sea herbs and trade
        // keep herbs/weapons fair, islands import grain and ore.
        RegionId.VERDANT_BASIN to mapOf(
            Commodity.GRAIN to 700, Commodity.HERBS to 750,
            Commodity.ORE to 1200, Commodity.WEAPONS to 1050
        ),
        RegionId.ASHEN_WASTES to mapOf(
            Commodity.GRAIN to 1400, Commodity.HERBS to 1350,
            Commodity.ORE to 650, Commodity.WEAPONS to 750
        ),
        RegionId.JADE_ARCHIPELAGO to mapOf(
            Commodity.GRAIN to 1100, Commodity.HERBS to 800,
            Commodity.ORE to 1150, Commodity.WEAPONS to 900
        )
    )

    private val ROUTE_SAFETY_SEED: Map<RegionId, Int> = mapOf(
        RegionId.CENTRAL_PLAINS to 80,
        RegionId.NORTHERN_PLAINS to 70,
        RegionId.DESERTS to 55,
        RegionId.SOUTHERN_BORDER to 60,
        RegionId.COASTS to 75,
        // Canal towns are safe; ash roads are the most dangerous in
        // the world; island straits sit between (pirates, squalls).
        RegionId.VERDANT_BASIN to 78,
        RegionId.ASHEN_WASTES to 45,
        RegionId.JADE_ARCHIPELAGO to 68
    )

    // ------------------------------------------------------------ seeding

    /**
     * Seeds missing regional markets (8 canonical regions x 4
     * commodities at equilibrium ± seeded jitter) and fills gaps in
     * existing ones without resetting them; idempotent, old-save
     * safe, dead character unchanged. Controlling sect =
     * highest-influence sect agent whose catalog region
     * canonicalizes to the market region (none = unclaimed).
     */
    fun ensureSeeded(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive) return character
        val existing = character.expansion.ai.markets
            .mapNotNull { market ->
                val region = AiSanitizer.canonicalRegionId(market.regionId)
                    ?: return@mapNotNull null
                market.copy(regionId = region)
            }
            .groupBy { it.regionId }
            .values
            .map { group ->
                group.maxWithOrNull(
                    compareBy<MarketState> { it.lastTickAge }
                        .thenBy { it.priceIndex.size }
                )!!
            }
            .associateBy { it.regionId }

        val markets = RegionId.activeRegions
            .sortedBy { it.name }
            .map { region ->
                val current = existing[region.name]
                if (current == null) {
                    seedMarket(character, region, allSects, rng)
                } else {
                    fillMarket(character, region, current, allSects)
                }
            }
            .take(AiTuning.MAX_MARKETS)

        if (markets == character.expansion.ai.markets) return character
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(ai = ai.copy(markets = markets))
        )
    }

    private fun seedMarket(
        character: Character,
        region: RegionId,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): MarketState {
        val fork = rng.fork("ai-market-seed-${region.name}")
        val priceIndex = sortedMapOf<String, Int>()
        val supply = sortedMapOf<String, Int>()
        val demand = sortedMapOf<String, Int>()
        for (commodity in Commodity.entries) {
            val eq = equilibriumOf(region, commodity)
            priceIndex[commodity.name] = (eq + fork.nextInt(
                -SEED_JITTER_POINTS..SEED_JITTER_POINTS
            )).coerceIn(
                AiTuning.PRICE_INDEX_MIN_PERMILLE,
                AiTuning.PRICE_INDEX_MAX_PERMILLE
            )
            supply[commodity.name] = (equilibriumSupply(eq) + fork.nextInt(-5..5))
                .coerceIn(0, 100)
            demand[commodity.name] = (equilibriumDemand(eq) + fork.nextInt(-5..5))
                .coerceIn(0, 100)
        }
        val controller = territoryController(character, region.name)
            ?: controllingSect(character, region.name, allSects)
        return MarketState(
            regionId = region.name,
            priceIndex = priceIndex,
            supply = supply,
            demand = demand,
            routeSafety = ROUTE_SAFETY_SEED[region] ?: AiTuning.ROUTE_SAFETY_RESTING,
            controllingSectId = controller,
            taxPercent = if (controller.isEmpty()) {
                DEFAULT_TAX_UNCLAIMED
            } else {
                DEFAULT_TAX_CONTROLLED
            },
            shockYearsLeft = 0,
            lastTickAge = -1
        )
    }

    /** Fill/clamp an existing market; never resets its state. */
    private fun fillMarket(
        character: Character,
        region: RegionId,
        market: MarketState,
        allSects: List<SectInfo>
    ): MarketState {
        val priceIndex = sortedMapOf<String, Int>()
        val supply = sortedMapOf<String, Int>()
        val demand = sortedMapOf<String, Int>()
        for (commodity in Commodity.entries) {
            val eq = equilibriumOf(region, commodity)
            priceIndex[commodity.name] = (market.priceIndex[commodity.name] ?: eq)
                .coerceIn(
                    AiTuning.PRICE_INDEX_MIN_PERMILLE,
                    AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
            supply[commodity.name] = (market.supply[commodity.name]
                ?: equilibriumSupply(eq)).coerceIn(0, 100)
            demand[commodity.name] = (market.demand[commodity.name]
                ?: equilibriumDemand(eq)).coerceIn(0, 100)
        }
        for ((key, value) in market.priceIndex) {
            if (key !in priceIndex) {
                priceIndex[key] = value.coerceIn(
                    AiTuning.PRICE_INDEX_MIN_PERMILLE,
                    AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
            }
        }
        // Phase 3: a seeded territory is the authority on who
        // holds the region (unclaimed territory = unclaimed
        // market); without one, Phase 2 derivation stands.
        val controller = territoryController(character, region.name)
            ?: market.controllingSectId.ifBlank {
                controllingSect(character, region.name, allSects)
            }
        return market.copy(
            priceIndex = priceIndex,
            supply = supply,
            demand = demand,
            routeSafety = market.routeSafety.coerceIn(0, 100),
            controllingSectId = controller,
            taxPercent = market.taxPercent.coerceIn(0, TAX_CAP_PERCENT),
            shockYearsLeft = market.shockYearsLeft.coerceAtLeast(0)
        )
    }

    /**
     * Territory controller for [regionName], or null when no
     * territory is seeded there (Phase 2 save / standalone market
     * use). Empty string is a real answer: unclaimed land.
     */
    private fun territoryController(
        character: Character,
        regionName: String
    ): String? = character.expansion.ai.territories
        .firstOrNull {
            AiSanitizer.canonicalRegionId(it.regionId) == regionName
        }
        ?.controllerSectId?.trim()

    /**
     * Highest-influence sect agent seated in [regionName] (catalog
     * region canonicalized: a MOUNTAINS sect controls the
     * NORTHERN_PLAINS market); ties by sect id; "" if none.
     */
    private fun controllingSect(
        character: Character,
        regionName: String,
        allSects: List<SectInfo>
    ): String {
        val influence = character.expansion.ai.sectAgents
            .associate { it.sectId to it.influence }
        return allSects
            .filter { AiSanitizer.canonicalRegionId(it.region) == regionName }
            .sortedWith(
                compareByDescending<SectInfo> { influence[it.id] ?: 50 }
                    .thenBy { it.id }
            )
            .firstOrNull()?.id ?: ""
    }

    // ------------------------------------------------------------ yearly tick

    /** Per-region adjustments from this year's sect moves / world. */
    private class RegionAdjustment {
        var pricePercent = 0
        var safetyDelta = 0
        var taxDelta = 0
        var demandDelta = 0
        var grainSupplyDelta = 0
        var herbSupplyDelta = 0
        var shockYears = 0
        var clearShock = false
    }

    /** One candidate player-visible beat; at most one surfaces. */
    private data class Beat(
        val regionId: String,
        val importance: Int,
        val negative: Boolean,
        val kind: String,
        val actorId: String,
        val textEn: String,
        val textAr: String,
        val textZh: String
    )

    /**
     * One year of prices/supply/safety folding in this year's sect
     * effects (moves + player-region price/safety deltas). At most
     * one salient chronicle/gossip beat, reason included. The tick
     * itself touches no player wealth (taxSilverCollected/wealthDelta
     * stay 0 — trade tax is collected in [buy]).
     */
    fun tickYear(
        character: Character,
        sectEffects: AiSectEffects,
        allSects: List<SectInfo>,
        rng: SeededRNG,
        worldAdjustments: AiWorldAdjustments = AiWorldAdjustments()
    ): Pair<Character, AiMarketEffects> {
        if (!character.isAlive) return character to AiMarketEffects()
        val seeded = ensureSeeded(character, allSects, rng)
        val age = seeded.currentAge
        val markets = seeded.expansion.ai.markets
        if (markets.isNotEmpty() && markets.all { it.lastTickAge == age }) {
            return seeded to AiMarketEffects()
        }
        val playerRegion = seeded.location.region.canonical().name
        val sectById = allSects.associateBy { it.id }
        val adjustments = sortedMapOf<String, RegionAdjustment>()
        fun adj(region: String) = adjustments.getOrPut(region) { RegionAdjustment() }
        val beats = mutableListOf<Beat>()

        for (move in sectEffects.moves.sortedWith(
            compareBy({ it.sectId }, { it.kind.name }, { it.targetId })
        )) {
            val actor = sectById[move.sectId] ?: continue
            val actorRegion = AiSanitizer.canonicalRegionId(actor.region) ?: continue
            val target = sectById[move.targetId]
            val targetRegion = target?.let { AiSanitizer.canonicalRegionId(it.region) }
            when (move.kind) {
                SectMoveKind.DECLARE_WAR, SectMoveKind.RAID_RIVAL -> {
                    val war = move.kind == SectMoveKind.DECLARE_WAR
                    for (region in listOfNotNull(actorRegion, targetRegion).distinct()) {
                        val a = adj(region)
                        a.safetyDelta -= WAR_SAFETY_CUT
                        a.pricePercent += WAR_PRICE_PERCENT
                        a.shockYears = maxOf(a.shockYears, WAR_SHOCK_YEARS)
                        a.demandDelta += 6
                        val label = regionLabel(region)
                        beats += Beat(
                            regionId = region,
                            importance = if (war) 3 else 2,
                            negative = true,
                            kind = if (war) "MARKET_WAR_SHOCK" else "MARKET_RAID_SHOCK",
                            actorId = actor.id,
                            textEn = "War chokes the roads of ${label.first}: " +
                                "caravans vanish and market prices climb.",
                            textAr = "الحرب تخنق طرق ${label.second}: " +
                                "تختفي القوافل وتصعد أسعار السوق.",
                            textZh = "战火封锁${label.third}商路：商队绝迹，市价攀升。"
                        )
                    }
                }
                SectMoveKind.RAISE_TAXES -> {
                    val a = adj(actorRegion)
                    a.taxDelta += TAX_MOVE_POINTS
                    a.pricePercent += TAX_PRICE_PERCENT
                    if (actorRegion == playerRegion) {
                        val label = regionLabel(actorRegion)
                        beats += Beat(
                            regionId = actorRegion, importance = 2, negative = true,
                            kind = "MARKET_TAX_RISE", actorId = actor.id,
                            textEn = "${actor.nameEn} raises market taxes in " +
                                "${label.first}; stall prices follow.",
                            textAr = "رفعت ${actor.nameAr} ضرائب السوق في " +
                                "${label.second} فتبعتها أسعار الأكشاك.",
                            textZh = "${actor.nameZh}提高${label.third}市税，摊价随之上涨。"
                        )
                    }
                }
                SectMoveKind.LOWER_TAXES -> {
                    val a = adj(actorRegion)
                    a.taxDelta -= TAX_MOVE_POINTS
                    a.pricePercent -= TAX_PRICE_PERCENT
                }
                SectMoveKind.HOST_TOURNAMENT -> {
                    adj(actorRegion).demandDelta += TOURNAMENT_DEMAND
                    if (actorRegion == playerRegion) {
                        val label = regionLabel(actorRegion)
                        beats += Beat(
                            regionId = actorRegion, importance = 1, negative = false,
                            kind = "MARKET_TOURNAMENT_DEMAND", actorId = actor.id,
                            textEn = "Tournament crowds flood ${label.first}; " +
                                "every stall sells out by noon.",
                            textAr = "جموع البطولة تغمر ${label.second}؛ " +
                                "تنفد بضائع الأكشاك قبل الظهر.",
                            textZh = "比武大会人潮涌入${label.third}，摊位午间便售罄。"
                        )
                    }
                }
                SectMoveKind.MAKE_PEACE -> {
                    for (region in listOfNotNull(actorRegion, targetRegion).distinct()) {
                        val a = adj(region)
                        a.safetyDelta += PEACE_SAFETY_GAIN
                        a.pricePercent += PEACE_PRICE_PERCENT
                        a.clearShock = true
                    }
                }
                else -> Unit // other moves arrive via the folded deltas
            }
        }

        // Phase 1's unapplied aggregate deltas fold into the player
        // region, clamped to their documented ranges.
        val playerAdj = adj(playerRegion)
        playerAdj.pricePercent += sectEffects.priceDeltaPercent.coerceIn(-10, 15)
        playerAdj.safetyDelta += sectEffects.regionSafetyDelta.coerceIn(-10, 10)

        // Phase 3 world adjustments (territory war / disaster /
        // migration / era, merged by AiCoreEngine) fold per region
        // on top of the sect-move adjustments, each clamped here and
        // again by the existing price-move / step / safety / tax /
        // supply clamps below, so no combination can break the
        // permille bounds. A hard world hit (price >= +20% or route
        // safety <= -20 in a region) also starts a 2-year market
        // shock there — that is what lets AiCoreEngine queue a
        // MARKET_SHOCK reckoning for a disaster, not only for wars.
        // lawStrictnessDelta is the law layer's, not the market's.
        fun canonicalized(map: Map<String, Int>): Map<String, Int> {
            val out = sortedMapOf<String, Int>()
            for ((key, value) in map.entries.sortedBy { it.key }) {
                val region = AiSanitizer.canonicalRegionId(key) ?: continue
                out[region] = (out[region] ?: 0) + value
            }
            return out
        }
        val worldPrice = canonicalized(worldAdjustments.priceDeltaPercent)
        val worldSafety = canonicalized(worldAdjustments.routeSafetyDelta)
        val worldTax = canonicalized(worldAdjustments.taxDelta)
        val worldGrain = canonicalized(worldAdjustments.grainSupplyDelta)
        val worldHerb = canonicalized(worldAdjustments.herbSupplyDelta)
        val worldRegions = (
            worldPrice.keys + worldSafety.keys + worldTax.keys +
                worldGrain.keys + worldHerb.keys
            ).toSortedSet()
        for (region in worldRegions) {
            val a = adj(region)
            val price = (worldPrice[region] ?: 0).coerceIn(-25, 35)
            val safety = (worldSafety[region] ?: 0).coerceIn(-30, 20)
            a.pricePercent += price
            a.safetyDelta += safety
            a.taxDelta += (worldTax[region] ?: 0).coerceIn(-5, 10)
            a.grainSupplyDelta += (worldGrain[region] ?: 0)
                .coerceIn(-40, 20)
            a.herbSupplyDelta += (worldHerb[region] ?: 0)
                .coerceIn(-40, 20)
            if (price >= 20 || safety <= -20) {
                a.shockYears = maxOf(a.shockYears, 2)
            }
        }

        val catalogIds = sectById.keys
        // Regions where the catalog actually seats a sect: only
        // there does a vanished holder prove a replacement exists.
        val catalogHomeRegions = allSects
            .mapNotNull { AiSanitizer.canonicalRegionId(it.region) }
            .toSet()
        val populationsByRegion = seeded.expansion.ai.populations
            .mapNotNull { population ->
                AiSanitizer.canonicalRegionId(population.regionId)
                    ?.let { it to population }
            }.toMap()
        val contestedRegions = seeded.expansion.ai.territories
            .filter { it.contestedBySectId.isNotBlank() }
            .mapNotNull { AiSanitizer.canonicalRegionId(it.regionId) }
            .toSet()
        val aggressionBySect = seeded.expansion.ai.sectAgents
            .associate { it.sectId to it.aggression }
        var playerSafetyBefore = 0
        var playerSafetyAfter = 0
        var playerShockActive = false
        var sharpestPlayerMove: Triple<Commodity, Int, Boolean>? = null

        val ticked = markets.sortedBy { it.regionId }.map { market ->
            val region = RegionId.valueOf(market.regionId)
            val a = adjustments[market.regionId] ?: RegionAdjustment()
            val fork = rng.fork("ai-market-${market.regionId}-$age")
            val shockActive = !a.clearShock &&
                (market.shockYearsLeft > 0 || a.shockYears > 0)
            if (market.regionId == playerRegion) {
                playerSafetyBefore = market.routeSafety
                playerShockActive = shockActive
            }

            // Population demand/supply equilibrium shifts (bounded).
            val population = populationsByRegion[market.regionId]
            val demandShift = if (population == null) {
                0
            } else {
                ((population.populationIndex.coerceIn(20, 200) - 100) / 8 +
                    (population.prosperity.coerceIn(0, 100) - 50) / 10)
                    .coerceIn(-10, 10)
            }
            val supplyShift = if (population == null) {
                0
            } else {
                ((population.populationIndex.coerceIn(20, 200) - 100) / 20 +
                    (population.prosperity.coerceIn(0, 100) - 50) / 25)
                    .coerceIn(-4, 4)
            }

            val priceIndex = sortedMapOf<String, Int>()
            val supply = sortedMapOf<String, Int>()
            val demand = sortedMapOf<String, Int>()
            for (commodity in Commodity.entries) {
                val eq = equilibriumOf(region, commodity)
                val oldIndex = (market.priceIndex[commodity.name]
                    ?: AiTuning.PRICE_INDEX_BASE_PERMILLE).coerceIn(
                    AiTuning.PRICE_INDEX_MIN_PERMILLE,
                    AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
                // Supply/demand revert halfway to their equilibrium
                // levels each year: deviations (and the depth a
                // trader burned) persist within the year but do not
                // accumulate into permanent scarcity/glut.
                var newSupply = (market.supply[commodity.name]
                    ?: equilibriumSupply(eq)) + fork.nextInt(-6..6)
                newSupply += revertStep(
                    equilibriumSupply(eq) + supplyShift - newSupply, 50
                )
                if (shockActive) newSupply -= 4
                // Phase 3: drought/famine empties grain stores,
                // plague/flood thins herbs (clamped 0..100 below;
                // the yearly revert above heals half of it next year).
                newSupply += when (commodity) {
                    Commodity.GRAIN -> a.grainSupplyDelta
                    Commodity.HERBS -> a.herbSupplyDelta
                    else -> 0
                }
                var newDemand = (market.demand[commodity.name]
                    ?: equilibriumDemand(eq)) + fork.nextInt(-6..6) + a.demandDelta
                newDemand += revertStep(
                    equilibriumDemand(eq) + demandShift - newDemand, 50
                )
                if (shockActive) newDemand += 3
                newSupply = newSupply.coerceIn(0, 100)
                newDemand = newDemand.coerceIn(0, 100)
                supply[commodity.name] = newSupply
                demand[commodity.name] = newDemand

                var index = oldIndex + revertStep(eq - oldIndex, MEAN_REVERSION_PERCENT)
                // Deviation from equilibrium levels, NOT raw
                // demand-supply: a balanced dear market (desert
                // grain: eqSupply 25, eqDemand 70) must sit still,
                // not gain (70-25)/4 = +11% every quiet year.
                val imbalancePercent = (
                    ((newDemand - equilibriumDemand(eq)) -
                        (newSupply - equilibriumSupply(eq))) / 4
                    ).coerceIn(
                    -MAX_PRICE_MOVE_PERCENT_PER_YEAR, MAX_PRICE_MOVE_PERCENT_PER_YEAR
                )
                val movePercent = (imbalancePercent + a.pricePercent).coerceIn(
                    -MAX_PRICE_MOVE_PERCENT_PER_YEAR, MAX_PRICE_MOVE_PERCENT_PER_YEAR
                )
                index += index * movePercent / 100
                index = oldIndex + (index - oldIndex).coerceIn(
                    -AiTuning.PRICE_INDEX_MAX_STEP_PER_YEAR,
                    AiTuning.PRICE_INDEX_MAX_STEP_PER_YEAR
                )
                index = index.coerceIn(
                    AiTuning.PRICE_INDEX_MIN_PERMILLE,
                    AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
                priceIndex[commodity.name] = index

                if (market.regionId == playerRegion) {
                    val pct = (index - oldIndex) * 100 / oldIndex
                    val current = sharpestPlayerMove
                    if (current == null || abs(pct) > abs(current.second)) {
                        sharpestPlayerMove =
                            Triple(commodity, pct, newDemand >= newSupply)
                    }
                }
            }
            for ((key, value) in market.priceIndex) {
                if (key !in priceIndex) priceIndex[key] = value
            }

            val safetyHome = if (shockActive) 45 else AiTuning.ROUTE_SAFETY_RESTING
            var safety = market.routeSafety +
                revertStep(safetyHome - market.routeSafety, 10) + a.safetyDelta
            safety = safety.coerceIn(0, 100)
            if (market.regionId == playerRegion) playerSafetyAfter = safety

            val controller = when {
                territoryController(seeded, market.regionId) != null ->
                    territoryController(seeded, market.regionId)!!
                market.controllingSectId.isBlank() ->
                    controllingSect(seeded, market.regionId, allSects)
                // Reassign a vanished holder ONLY when the catalog
                // seats a replacement in THIS region: a partial
                // catalog missing the holder but seating nobody
                // here proves nothing, and stealing the market on
                // that basis would churn control. (No sect homed
                // in all 8 regions is required — Phase 3 regions
                // take their authority from the territory layer
                // above, so a JADE claim chain never depends on a
                // JADE-homed sect existing.)
                market.controllingSectId !in catalogIds &&
                    market.regionId in catalogHomeRegions ->
                    controllingSect(seeded, market.regionId, allSects)
                else -> market.controllingSectId
            }

            // Peacetime tax decay toward the holder rate, after
            // this year's deltas: war levies unwind, no ratchet.
            val taxedPercent = (market.taxPercent + a.taxDelta)
                .coerceIn(0, TAX_CAP_PERCENT)
            val holderTaxRate = if (controller.isEmpty()) {
                DEFAULT_TAX_UNCLAIMED
            } else {
                (3 + (aggressionBySect[controller] ?: 50)
                    .coerceIn(0, 100) / 10)
                    .coerceIn(0, TAX_CAP_PERCENT)
            }
            val finalTaxPercent = if (
                market.regionId in contestedRegions ||
                taxedPercent <= holderTaxRate
            ) {
                taxedPercent
            } else {
                maxOf(
                    holderTaxRate,
                    taxedPercent - TAX_PEACE_DECAY_PER_YEAR
                )
            }

            market.copy(
                priceIndex = priceIndex,
                supply = supply,
                demand = demand,
                routeSafety = safety,
                controllingSectId = controller,
                taxPercent = finalTaxPercent,
                // Shock lasts WAR_SHOCK_YEARS years including this one.
                shockYearsLeft = when {
                    a.clearShock -> 0
                    a.shockYears > 0 ->
                        (maxOf(market.shockYearsLeft, a.shockYears) - 1)
                            .coerceAtLeast(0)
                    else -> (market.shockYearsLeft - 1).coerceAtLeast(0)
                },
                lastTickAge = age
            )
        }

        val sharpest = sharpestPlayerMove
        if (beats.isEmpty() && sharpest != null &&
            abs(sharpest.second) >= SALIENT_PRICE_MOVE_PERCENT
        ) {
            val (commodity, pct, demandLed) = sharpest
            val names = commodityNames(commodity)
            val label = regionLabel(playerRegion)
            val rising = pct > 0
            beats += Beat(
                regionId = playerRegion, importance = 2, negative = rising,
                kind = if (rising) "MARKET_PRICE_SURGE" else "MARKET_PRICE_SLUMP",
                actorId = "",
                textEn = if (rising) {
                    "${names.first} prices surge in ${label.first} as " +
                        (if (demandLed) "demand outruns supply." else "supply dries up.")
                } else {
                    "${names.first} prices slump in ${label.first} as " +
                        (if (demandLed) "buyers stay home." else "goods flood the stalls.")
                },
                textAr = if (rising) {
                    "أسعار ${names.second} تقفز في ${label.second} إذ " +
                        (if (demandLed) "يفوق الطلب العرض." else "يجفّ العرض.")
                } else {
                    "أسعار ${names.second} تهبط في ${label.second} إذ " +
                        (if (demandLed) "يبقى المشترون في بيوتهم." else "تغرق البضائع الأكشاك.")
                },
                textZh = if (rising) {
                    "${label.third}${names.third}价格飙升，" +
                        (if (demandLed) "需求超过供给。" else "供给枯竭。")
                } else {
                    "${label.third}${names.third}价格下跌，" +
                        (if (demandLed) "买家闭门不出。" else "货物涌满摊位。")
                }
            )
        }
        val beat = beats.sortedWith(
            compareByDescending<Beat> { it.importance }
                .thenByDescending { it.regionId == playerRegion }
                .thenBy { it.regionId }
                .thenBy { it.kind }
        ).firstOrNull()

        var result = seeded.copy(
            expansion = seeded.expansion.copy(
                ai = seeded.expansion.ai.copy(markets = ticked)
            )
        )
        var chronicle: List<ChronicleEntry> = emptyList()
        var gossip: List<GossipItem> = emptyList()
        if (beat != null) {
            val entry = ChronicleEntry(
                age = age, kind = beat.kind, actorId = beat.actorId,
                textEn = beat.textEn, textAr = beat.textAr, textZh = beat.textZh,
                importance = beat.importance
            )
            val before = result.expansion.ai.chronicle
            val appended = ChronicleEngine.appendEntry(before, entry)
            if (appended != before) {
                chronicle = listOf(entry)
                result = result.copy(
                    expansion = result.expansion.copy(
                        ai = result.expansion.ai.copy(chronicle = appended)
                    )
                )
            }
            gossip = listOf(
                GossipItem(
                    id = "gossip_market_${beat.regionId}_$age",
                    characterId = seeded.id,
                    contentEn = beat.textEn, contentAr = beat.textAr,
                    contentZh = beat.textZh,
                    type = GossipType.TRUE,
                    sentiment = if (beat.negative) {
                        GossipSentiment.NEGATIVE
                    } else {
                        GossipSentiment.POSITIVE
                    },
                    originCity = if (beat.regionId == playerRegion) {
                        seeded.location.cityEn
                    } else {
                        regionLabel(beat.regionId).first
                    },
                    spreadCount = 3,
                    createdAge = age
                )
            )
        }

        val safetyDelta = playerSafetyAfter - playerSafetyBefore
        return result to AiMarketEffects(
            chronicle = chronicle,
            salientBeats = if (age >= 6) chronicle else emptyList(),
            gossipSeeds = gossip,
            routeSafetyDelta = safetyDelta,
            taxSilverCollected = 0L,
            wealthDelta = 0L,
            dangerDelta = ((-safetyDelta) + if (playerShockActive) 2 else 0)
                .coerceIn(-5, 10)
        )
    }

    /** Percent of [gap] closed this year, at least 1 point if gap != 0. */
    private fun revertStep(gap: Int, percent: Int): Int {
        if (gap == 0) return 0
        val step = gap * percent / 100
        return if (step == 0) {
            if (gap > 0) 1 else -1
        } else {
            step
        }
    }

    // ------------------------------------------------------------ trade

    /** BLUE action points a trade of [qty] units costs (1 per 10). */
    fun tradeActionPointCost(qty: Int): Int =
        (qty.coerceAtLeast(0) + UNITS_PER_ACTION_POINT - 1) /
            UNITS_PER_ACTION_POINT

    /**
     * Buy [qty] units in the player's region at [buyPriceSilver]
     * per unit (tax included). Rejects (character unchanged, Arabic
     * message) on non-positive qty, qty beyond [MAX_TRADE_QTY],
     * unseeded market, qty beyond supply x2, holdings beyond
     * [MAX_HOLDINGS], insufficient wealth, or insufficient BLUE
     * action points ([tradeActionPointCost]). On success
     * wealth/inventory move, the controlling sect skims its tax
     * into its agent wealth, and price/depth impact lands via
     * [applyTradeShock].
     */
    fun buy(
        character: Character,
        commodity: Commodity,
        qty: Int
    ): Pair<Character, String> {
        val names = commodityNames(commodity)
        if (!character.isAlive) return character to "لا سوق لمن غادر الدنيا."
        if (qty <= 0) return character to "الكمية يجب أن تكون أكبر من صفر."
        if (qty > MAX_TRADE_QTY) {
            return character to
                "لا صفقة واحدة تتجاوز $MAX_TRADE_QTY وحدة؛ قسّمها على أيام."
        }
        val region = character.location.region.canonical().name
        val market = marketIn(character, region)
            ?: return character to "لا سوق منظمة هنا بعد."
        val supplyIndex = market.supply[commodity.name] ?: 0
        if (qty > supplyIndex * 2) {
            return character to "السوق لا يحمل هذا القدر من ${names.second} الآن."
        }
        if (holdings(character, commodity) + qty > MAX_HOLDINGS) {
            return character to "مخزنك لا يتسع لمزيد من ${names.second}."
        }
        val unit = buyPriceSilver(character, commodity, region)
        val total = unit * qty
        if (character.stats.wealth < total) {
            return character to
                "فضتك لا تكفي: تحتاج $total فضة لشراء $qty من ${names.second}."
        }
        val apCost = tradeActionPointCost(qty)
        val spent = actionPoints.spend(character, ActionPointType.BLUE, apCost)
            ?: return character to
                "تحتاج $apCost نقطة تفاعل زرقاء للمساومة في السوق."

        val taxSilver = qty.toLong() *
            priceSilver(character, commodity, region) *
            market.taxPercent.coerceIn(0, TAX_CAP_PERCENT) / 100L
        var result = spent.copy(
            stats = spent.stats.copy(wealth = spent.stats.wealth - total).clamped(),
            inventory = addToInventory(spent.inventory, commodity, qty)
        )
        if (taxSilver > 0 && market.controllingSectId.isNotBlank()) {
            val bump = (taxSilver / 100L + 1L).toInt().coerceIn(1, 3)
            val ai = result.expansion.ai
            result = result.copy(
                expansion = result.expansion.copy(
                    ai = ai.copy(
                        sectAgents = ai.sectAgents.map { agent ->
                            if (agent.sectId == market.controllingSectId) {
                                agent.copy(
                                    wealth = (agent.wealth + bump).coerceIn(0, 100)
                                )
                            } else {
                                agent
                            }
                        }
                    )
                )
            )
        }
        result = applyTradeShock(result, commodity, qty, buying = true)
        val taxNote = if (taxSilver > 0) " (منها $taxSilver فضة ضريبة)" else ""
        return result to "اشتريت $qty من ${names.second} مقابل $total فضة$taxNote."
    }

    /**
     * Sell [qty] units in the player's region at [sellPriceSilver]
     * per unit. Same rejection/message/AP contract as [buy], plus
     * the demand depth cap (qty <= demand x2: a market that does
     * not want the goods cannot absorb a warehouse); dumping beyond
     * [IMPACT_FREE_UNITS] sinks the index.
     */
    fun sell(
        character: Character,
        commodity: Commodity,
        qty: Int
    ): Pair<Character, String> {
        val names = commodityNames(commodity)
        if (!character.isAlive) return character to "لا سوق لمن غادر الدنيا."
        if (qty <= 0) return character to "الكمية يجب أن تكون أكبر من صفر."
        if (qty > MAX_TRADE_QTY) {
            return character to
                "لا صفقة واحدة تتجاوز $MAX_TRADE_QTY وحدة؛ قسّمها على أيام."
        }
        val region = character.location.region.canonical().name
        val market = marketIn(character, region)
            ?: return character to "لا سوق منظمة هنا بعد."
        if (holdings(character, commodity) < qty) {
            return character to "لا تملك $qty من ${names.second} لبيعها."
        }
        val demandIndex = market.demand[commodity.name] ?: 0
        if (qty > demandIndex * 2) {
            return character to
                "طلب السوق على ${names.second} لا يستوعب $qty وحدة الآن."
        }
        val unit = sellPriceSilver(character, commodity, region)
        val total = unit * qty
        val apCost = tradeActionPointCost(qty)
        val spent = actionPoints.spend(character, ActionPointType.BLUE, apCost)
            ?: return character to
                "تحتاج $apCost نقطة تفاعل زرقاء للمساومة في السوق."
        var result = spent.copy(
            stats = spent.stats.copy(wealth = spent.stats.wealth + total).clamped(),
            inventory = removeFromInventory(spent.inventory, commodity, qty)
        )
        result = applyTradeShock(result, commodity, qty, buying = false)
        return result to "بعت $qty من ${names.second} مقابل $total فضة."
    }

    /**
     * Price impact of a trade (or scripted shock) on the player's
     * region market: ±[IMPACT_POINTS_PER_UNIT] index points per unit
     * beyond [IMPACT_FREE_UNITS], capped at [MAX_TRADE_IMPACT_POINTS]
     * and the hard 400..2500 clamp. Depth burns against the trader
     * at qty/2 (buying drains supply, selling floods it and sates
     * demand), so repeated same-year trades run into the supply /
     * demand caps instead of printing at a fixed price; the yearly
     * tick reverts only half the burn. Integrator hook for
     * manipulation deeds (see class doc).
     */
    fun applyTradeShock(
        character: Character,
        commodity: Commodity,
        qty: Int,
        buying: Boolean
    ): Character {
        if (qty <= 0) return character
        val region = character.location.region.canonical().name
        val market = marketIn(character, region) ?: return character
        val impact = ((qty - IMPACT_FREE_UNITS).coerceAtLeast(0) *
            IMPACT_POINTS_PER_UNIT).coerceAtMost(MAX_TRADE_IMPACT_POINTS)
        val signed = if (buying) impact else -impact
        val oldIndex = market.priceIndex[commodity.name]
            ?: AiTuning.PRICE_INDEX_BASE_PERMILLE
        val newIndex = (oldIndex + signed).coerceIn(
            AiTuning.PRICE_INDEX_MIN_PERMILLE,
            AiTuning.PRICE_INDEX_MAX_PERMILLE
        )
        val supplyDelta = if (buying) -(qty / 2) else qty / 2
        val demandDelta = if (buying) qty / 4 else -(qty / 2)
        val updated = market.copy(
            priceIndex = market.priceIndex + (commodity.name to newIndex),
            supply = market.supply + (commodity.name to
                ((market.supply[commodity.name] ?: 50) + supplyDelta)
                    .coerceIn(0, 100)),
            demand = market.demand + (commodity.name to
                ((market.demand[commodity.name] ?: 50) + demandDelta)
                    .coerceIn(0, 100))
        )
        if (updated == market) return character
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    markets = ai.markets.map {
                        if (it.regionId == region) updated else it
                    }
                )
            )
        )
    }

    private fun addToInventory(
        inventory: List<InventoryItem>,
        commodity: Commodity,
        qty: Int
    ): List<InventoryItem> {
        val id = commodityItemId(commodity)
        val idx = inventory.indexOfFirst { it.id == id }
        if (idx < 0) return inventory + itemTemplate(commodity).copy(quantity = qty)
        val updated = inventory.toMutableList()
        updated[idx] = updated[idx].copy(quantity = updated[idx].quantity + qty)
        return updated
    }

    private fun removeFromInventory(
        inventory: List<InventoryItem>,
        commodity: Commodity,
        qty: Int
    ): List<InventoryItem> {
        val id = commodityItemId(commodity)
        var remaining = qty
        val out = mutableListOf<InventoryItem>()
        for (item in inventory) {
            if (item.id != id || remaining == 0) {
                out += item
            } else {
                val taken = minOf(item.quantity, remaining)
                remaining -= taken
                if (item.quantity > taken) {
                    out += item.copy(quantity = item.quantity - taken)
                }
            }
        }
        return out
    }

    // ------------------------------------------------------------ prices / reads

    /**
     * Silver price of one unit of [commodity] in [regionId]:
     * base price (AiTuning.BASE_PRICE_*_SILVER) x permille index / 1000,
     * floored at 1. Unknown region / unseeded market reads as base
     * price. Single source [buy]/[sell] charge from.
     */
    fun priceSilver(character: Character, commodity: Commodity, regionId: String): Long {
        val base = basePrice(commodity)
        return (base * pricePermille(character, regionId, commodity) / 1000L)
            .coerceAtLeast(1L)
    }

    /**
     * Exact per-unit price [buy] charges in [regionId]:
     * ceil(ceil(priceSilver x (100+tax)/100) x 106/100), always at
     * least one silver above [sellPriceSilver] (no money printer).
     */
    fun buyPriceSilver(
        character: Character,
        commodity: Commodity,
        regionId: String
    ): Long {
        val tax = marketIn(character, regionId)?.taxPercent
            ?.coerceIn(0, TAX_CAP_PERCENT) ?: 0
        val withTax = ceilDiv(
            priceSilver(character, commodity, regionId) * (100L + tax), 100L
        )
        val unit = ceilDiv(withTax * BUY_MARKUP_PERCENT, 100L)
        return unit.coerceAtLeast(sellPriceSilver(character, commodity, regionId) + 1L)
    }

    /** Exact per-unit price [sell] pays: floor(priceSilver x 88/100). */
    fun sellPriceSilver(
        character: Character,
        commodity: Commodity,
        regionId: String
    ): Long =
        (priceSilver(character, commodity, regionId) * SELL_FACTOR_PERCENT / 100L)
            .coerceAtLeast(1L)

    /**
     * Permille price index of [commodity] in [regionId] (1000 = base),
     * clamped 400..2500. Legacy region names canonicalize; a missing
     * market or commodity entry reads as the base index.
     */
    fun pricePermille(character: Character, regionId: String, commodity: Commodity): Int {
        val market = marketIn(character, regionId)
            ?: return AiTuning.PRICE_INDEX_BASE_PERMILLE
        return (market.priceIndex[commodity.name]
            ?: AiTuning.PRICE_INDEX_BASE_PERMILLE).coerceIn(
            AiTuning.PRICE_INDEX_MIN_PERMILLE,
            AiTuning.PRICE_INDEX_MAX_PERMILLE
        )
    }

    /** Market for [regionId] (legacy names canonicalized), if seeded. */
    fun marketIn(character: Character, regionId: String): MarketState? {
        val canonical = AiSanitizer.canonicalRegionId(regionId) ?: return null
        return character.expansion.ai.markets.firstOrNull { it.regionId == canonical }
    }

    /** Long-run equilibrium index for [regionId]/[commodity] (1000 if unknown). */
    fun equilibriumPermille(regionId: String, commodity: Commodity): Int {
        val canonical = AiSanitizer.canonicalRegionId(regionId)
            ?: return AiTuning.PRICE_INDEX_BASE_PERMILLE
        return equilibriumOf(RegionId.valueOf(canonical), commodity)
    }

    /**
     * Derivable price trend: +1 while the index sits materially
     * above equilibrium (dear, expected to cool), -1 materially
     * below (cheap, expected to firm), 0 near equilibrium.
     */
    fun trendDirection(character: Character, regionId: String, commodity: Commodity): Int {
        val gap = pricePermille(character, regionId, commodity) -
            equilibriumPermille(regionId, commodity)
        return when {
            gap > 30 -> 1
            gap < -30 -> -1
            else -> 0
        }
    }

    /** Inventory item id a commodity trades as (HERBS = existing herb). */
    fun commodityItemId(commodity: Commodity): String = when (commodity) {
        Commodity.GRAIN -> "commodity_grain"
        Commodity.HERBS -> "herb_spirit"
        Commodity.ORE -> "commodity_ore"
        Commodity.WEAPONS -> "commodity_weapons"
    }

    /** Units of [commodity] the player currently holds. */
    fun holdings(character: Character, commodity: Commodity): Int =
        character.inventory.filter { it.id == commodityItemId(commodity) }
            .sumOf { it.quantity }

    /**
     * Silk & herb trade activity (act_trade) payout for a positive
     * [baseWealthDelta]: scales with the current region's average
     * price index, capped at [TRADE_ACTIVITY_INDEX_CAP] permille so
     * a dear region cannot turn the activity into a money printer,
     * then market tax is subtracted, then unsafe roads
     * (routeSafety < 50 scales linearly) and an active market shock
     * (-25%) cut what actually arrives. An unseeded market reads
     * base index / no tax / safe roads, so old saves trade as
     * before. Non-positive deltas pass through untouched.
     */
    fun tradeActivityWealthDelta(
        character: Character,
        baseWealthDelta: Long
    ): Long {
        if (baseWealthDelta <= 0L) return baseWealthDelta
        val region = character.location.region.canonical().name
        val avgIndex = Commodity.entries.sumOf { commodity ->
            pricePermille(character, region, commodity)
        } / Commodity.entries.size
        val cappedIndex = avgIndex.coerceAtMost(TRADE_ACTIVITY_INDEX_CAP)
        var payout = baseWealthDelta * cappedIndex /
            AiTuning.PRICE_INDEX_BASE_PERMILLE
        val market = marketIn(character, region) ?: return payout
        val tax = market.taxPercent.coerceIn(0, TAX_CAP_PERCENT)
        payout = payout * (100L - tax) / 100L
        val safety = market.routeSafety.coerceIn(0, 100)
        if (safety < 50) payout = payout * (safety * 2L) / 100L
        if (market.shockYearsLeft > 0) payout = payout * 75L / 100L
        return payout
    }

    /** Avg-index cap for the trade activity payout, permille. */
    const val TRADE_ACTIVITY_INDEX_CAP = 1150

    // ------------------------------------------------------------ helpers

    private fun basePrice(commodity: Commodity): Long = when (commodity) {
        Commodity.GRAIN -> AiTuning.BASE_PRICE_GRAIN_SILVER
        Commodity.HERBS -> AiTuning.BASE_PRICE_HERBS_SILVER
        Commodity.ORE -> AiTuning.BASE_PRICE_ORE_SILVER
        Commodity.WEAPONS -> AiTuning.BASE_PRICE_WEAPONS_SILVER
    }

    private fun equilibriumOf(region: RegionId, commodity: Commodity): Int =
        EQUILIBRIUM[region.canonical()]?.get(commodity)
            ?: AiTuning.PRICE_INDEX_BASE_PERMILLE

    /** Supply level implied by an equilibrium (dear = scarce). */
    private fun equilibriumSupply(equilibrium: Int): Int =
        (50 - (equilibrium - 1000) / 20).coerceIn(5, 95)

    /** Demand level implied by an equilibrium (dear = hungry). */
    private fun equilibriumDemand(equilibrium: Int): Int =
        (50 + (equilibrium - 1000) / 25).coerceIn(5, 95)

    private fun ceilDiv(value: Long, divisor: Long): Long =
        (value + divisor - 1L) / divisor

    private fun regionLabel(regionId: String): Triple<String, String, String> {
        val region = runCatching { RegionId.valueOf(regionId) }.getOrNull()
            ?: return Triple(regionId, regionId, regionId)
        return Triple(region.labelEn, region.labelAr, region.labelZh)
    }

    /** (en, ar, zh) display names; HERBS matches the existing item. */
    private fun commodityNames(commodity: Commodity): Triple<String, String, String> =
        when (commodity) {
            Commodity.GRAIN -> Triple("Grain", "الحبوب", "谷物")
            Commodity.HERBS ->
                Triple("Crimson Spirit Herb", "عشبة الروح القرمزية", "朱灵草")
            Commodity.ORE -> Triple("Iron Ore", "خام الحديد", "铁矿石")
            Commodity.WEAPONS -> Triple("Forged Weapons", "الأسلحة المصنوعة", "锻造兵器")
        }

    private fun itemTemplate(commodity: Commodity): InventoryItem {
        val names = commodityNames(commodity)
        return InventoryItem(
            id = commodityItemId(commodity),
            nameEn = names.first, nameAr = names.second, nameZh = names.third,
            type = if (commodity == Commodity.HERBS) "herb" else "commodity",
            quantity = 1,
            // HERBS keeps the established item value; others ride base price.
            value = if (commodity == Commodity.HERBS) 90L else basePrice(commodity)
        )
    }
}
