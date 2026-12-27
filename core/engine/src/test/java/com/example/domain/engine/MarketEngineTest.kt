package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.Gender
import com.example.data.model.InventoryItem
import com.example.data.model.Location
import com.example.data.model.AiWorldAdjustments
import com.example.data.model.MarketState
import com.example.data.model.RegionPopulation
import com.example.data.model.TerritoryState
import com.example.data.model.RegionId
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.SectMoveKind
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketEngineTest {

    private fun sect(id: String, nameEn: String, region: String) = SectInfo(
        id = id, nameEn = nameEn, nameAr = "طائفة $nameEn", nameZh = "${nameEn}派",
        type = "orthodox", location = "HQ", region = region,
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = 50, reputationBonus = 5,
        ranks = listOf("Disciple"), ranksAr = listOf("تلميذ"), ranksZh = listOf("弟子"),
        obligations = emptyList(), allies = emptyList(), enemies = emptyList()
    )

    // Legacy regions on purpose: MOUNTAINS -> NORTHERN_PLAINS,
    // FORESTS -> SOUTHERN_BORDER.
    private val catalog = listOf(
        sect("sect_shaolin", "Shaolin Temple", "MOUNTAINS"),
        sect("sect_iron_fist", "Iron Fist Sect", "NORTHERN_PLAINS"),
        sect("sect_beggar", "Beggar Sect", "CENTRAL_PLAINS"),
        sect("sect_azure_cloud", "Azure Cloud Sect", "CENTRAL_PLAINS"),
        sect("sect_crimson_lotus", "Crimson Lotus Sect", "DESERTS"),
        sect("sect_tang", "Tang Clan", "FORESTS"),
        sect("sect_emerald_valley", "Emerald Valley Sect", "SOUTHERN_BORDER"),
        sect("sect_sea", "Sea Sect", "COASTS")
    )

    private fun hero(
        age: Int = 20,
        wealth: Long = 100_000L,
        region: RegionId = RegionId.CENTRAL_PLAINS,
        inventory: List<InventoryItem> = emptyList()
    ): Character {
        val base = Character(
            id = "test", name = "بطل الاختبار", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, seed = 42L,
            stats = Stats(wealth = wealth),
            location = Location(region = region),
            inventory = inventory
        )
        val agents = listOf(
            SectAgentState(sectId = "sect_shaolin", influence = 80, wealth = 50),
            SectAgentState(sectId = "sect_iron_fist", influence = 40, wealth = 50),
            SectAgentState(sectId = "sect_beggar", influence = 30, wealth = 50),
            SectAgentState(sectId = "sect_azure_cloud", influence = 70, wealth = 50),
            SectAgentState(sectId = "sect_crimson_lotus", influence = 60, wealth = 50),
            SectAgentState(sectId = "sect_tang", influence = 55, wealth = 50),
            SectAgentState(sectId = "sect_emerald_valley", influence = 45, wealth = 50),
            SectAgentState(sectId = "sect_sea", influence = 50, wealth = 50)
        )
        return base.copy(
            expansion = base.expansion.copy(
                actionPoints = ActionPointState(
                    greenRemaining = 99, maxGreen = 99,
                    redRemaining = 99, maxRed = 99,
                    blueRemaining = 99, maxBlue = 99
                ),
                ai = base.expansion.ai.copy(sectAgents = agents)
            )
        )
    }

    private fun seeded(character: Character = hero()): Character =
        MarketEngine.ensureSeeded(character, catalog, SeededRNG(7L))

    private fun withMarket(
        character: Character,
        regionId: String,
        transform: (MarketState) -> MarketState
    ): Character {
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    markets = ai.markets.map {
                        if (it.regionId == regionId) transform(it) else it
                    }
                )
            )
        )
    }

    private fun setIndex(
        character: Character,
        regionId: String,
        commodity: Commodity,
        index: Int,
        supply: Int = 50,
        demand: Int = 50
    ): Character = withMarket(character, regionId) { market ->
        market.copy(
            priceIndex = market.priceIndex + (commodity.name to index),
            supply = market.supply + (commodity.name to supply),
            demand = market.demand + (commodity.name to demand)
        )
    }

    private fun tick(
        character: Character,
        effects: AiSectEffects = AiSectEffects(),
        seed: Long = 99L
    ): Pair<Character, AiMarketEffects> =
        MarketEngine.tickYear(character, effects, catalog, SeededRNG(seed))

    private fun move(sectId: String, kind: SectMoveKind, targetId: String = "") =
        SectMoveRecord(sectId = sectId, kind = kind, targetId = targetId)

    // ------------------------------------------------------------ seeding

    @Test
    fun ensureSeededCreatesEightRegionsFourCommoditiesWithEquilibria() {
        val character = seeded()
        val markets = character.expansion.ai.markets
        assertEquals(8, markets.size) // Phase 3: 8 active regions
        assertEquals(
            RegionId.activeRegions.map { it.name }.sorted(),
            markets.map { it.regionId }
        )
        for (market in markets) {
            assertEquals(4, market.priceIndex.size)
            assertEquals(4, market.supply.size)
            assertEquals(4, market.demand.size)
            for (index in market.priceIndex.values) {
                assertTrue(index in 400..2500)
            }
        }
        // Scarcity/abundance: desert grain dear, southern herbs cheap.
        assertTrue(
            MarketEngine.pricePermille(character, "DESERTS", Commodity.GRAIN) >
                MarketEngine.pricePermille(character, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        assertTrue(
            MarketEngine.pricePermille(character, "SOUTHERN_BORDER", Commodity.HERBS) <
                MarketEngine.pricePermille(character, "CENTRAL_PLAINS", Commodity.HERBS)
        )
        assertEquals(1500, MarketEngine.equilibriumPermille("DESERTS", Commodity.GRAIN))
        assertEquals(650, MarketEngine.equilibriumPermille("FORESTS", Commodity.HERBS))
    }

    @Test
    fun ensureSeededPicksHighestInfluenceControllerCanonically() {
        val character = seeded()
        // Azure (70) beats Beggar (30) in the center; Shaolin's legacy
        // MOUNTAINS seat controls NORTHERN_PLAINS over Iron Fist (40);
        // Tang's FORESTS seat controls SOUTHERN_BORDER (55 > 45).
        assertEquals(
            "sect_azure_cloud",
            MarketEngine.marketIn(character, "CENTRAL_PLAINS")!!.controllingSectId
        )
        assertEquals(
            "sect_shaolin",
            MarketEngine.marketIn(character, "MOUNTAINS")!!.controllingSectId
        )
        assertEquals(
            "sect_tang",
            MarketEngine.marketIn(character, "SOUTHERN_BORDER")!!.controllingSectId
        )
        assertTrue(
            MarketEngine.marketIn(character, "CENTRAL_PLAINS")!!.taxPercent > 0
        )
    }

    @Test
    fun ensureSeededIsIdempotentAndDeterministic() {
        val first = seeded()
        val second = MarketEngine.ensureSeeded(first, catalog, SeededRNG(123L))
        assertEquals(first, second)
        assertEquals(seeded(), seeded())
    }

    // ------------------------------------------------------------ tick: shocks

    @Test
    fun warRaisesPricesCutsSafetyAndShocksBothRegions() {
        val before = seeded()
        val centralBefore =
            MarketEngine.pricePermille(before, "CENTRAL_PLAINS", Commodity.GRAIN)
        val desertBefore =
            MarketEngine.pricePermille(before, "DESERTS", Commodity.GRAIN)
        val safetyBefore =
            MarketEngine.marketIn(before, "CENTRAL_PLAINS")!!.routeSafety

        val (after, effects) = tick(
            before,
            AiSectEffects(
                moves = listOf(
                    move("sect_azure_cloud", SectMoveKind.DECLARE_WAR, "sect_crimson_lotus")
                )
            )
        )
        assertTrue(
            MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.GRAIN) >
                centralBefore
        )
        assertTrue(
            MarketEngine.pricePermille(after, "DESERTS", Commodity.GRAIN) > desertBefore
        )
        val central = MarketEngine.marketIn(after, "CENTRAL_PLAINS")!!
        assertTrue(central.routeSafety < safetyBefore)
        assertTrue(central.shockYearsLeft > 0)
        assertTrue(
            MarketEngine.marketIn(after, "DESERTS")!!.shockYearsLeft > 0
        )
        // At most one salient beat, with a trilingual reason.
        assertTrue(effects.chronicle.size <= 1)
        assertEquals(1, effects.salientBeats.size)
        assertEquals("MARKET_WAR_SHOCK", effects.salientBeats[0].kind)
        assertTrue(effects.salientBeats[0].textAr.isNotBlank())
        assertTrue(effects.salientBeats[0].textZh.isNotBlank())
        assertEquals(1, effects.gossipSeeds.size)
        assertTrue(effects.routeSafetyDelta < 0)
        assertTrue(effects.dangerDelta > 0)
    }

    @Test
    fun foldedSectDeltasMovePlayerRegionPricesAndSafety() {
        val before = seeded()
        val (calm, _) = tick(before)
        val (cut, _) = tick(
            before,
            AiSectEffects(regionSafetyDelta = -10, priceDeltaPercent = 15)
        )
        assertTrue(
            MarketEngine.pricePermille(cut, "CENTRAL_PLAINS", Commodity.GRAIN) >
                MarketEngine.pricePermille(calm, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        assertTrue(
            MarketEngine.marketIn(cut, "CENTRAL_PLAINS")!!.routeSafety <
                MarketEngine.marketIn(calm, "CENTRAL_PLAINS")!!.routeSafety
        )
        // Other regions are untouched by the player-region fold.
        assertEquals(
            MarketEngine.pricePermille(calm, "COASTS", Commodity.GRAIN),
            MarketEngine.pricePermille(cut, "COASTS", Commodity.GRAIN)
        )
    }

    @Test
    fun raiseTaxesRaisesTaxAndPricesLowerTaxesInverse() {
        val before = withMarket(seeded(), "CENTRAL_PLAINS") {
            it.copy(taxPercent = 29)
        }
        val (raised, _) = tick(
            before,
            AiSectEffects(
                moves = listOf(move("sect_azure_cloud", SectMoveKind.RAISE_TAXES))
            )
        )
        // +3 capped at 30, then peacetime decay unwinds 2 toward
        // the holder rate — the levy cannot pin at the cap.
        assertEquals(
            MarketEngine.TAX_CAP_PERCENT -
                MarketEngine.TAX_PEACE_DECAY_PER_YEAR,
            MarketEngine.marketIn(raised, "CENTRAL_PLAINS")!!.taxPercent
        )
        val (calm, _) = tick(before)
        assertTrue(
            MarketEngine.pricePermille(raised, "CENTRAL_PLAINS", Commodity.GRAIN) >
                MarketEngine.pricePermille(calm, "CENTRAL_PLAINS", Commodity.GRAIN)
        )

        val taxed = withMarket(seeded(), "CENTRAL_PLAINS") { it.copy(taxPercent = 10) }
        val (lowered, _) = tick(
            taxed,
            AiSectEffects(
                moves = listOf(move("sect_azure_cloud", SectMoveKind.LOWER_TAXES))
            )
        )
        assertEquals(
            7, MarketEngine.marketIn(lowered, "CENTRAL_PLAINS")!!.taxPercent
        )
    }

    @Test
    fun tournamentRaisesDemandInActorRegion() {
        val before = seeded()
        val (calm, _) = tick(before)
        val (festive, _) = tick(
            before,
            AiSectEffects(
                moves = listOf(move("sect_azure_cloud", SectMoveKind.HOST_TOURNAMENT))
            )
        )
        val calmDemand =
            MarketEngine.marketIn(calm, "CENTRAL_PLAINS")!!.demand["GRAIN"]!!
        val festiveDemand =
            MarketEngine.marketIn(festive, "CENTRAL_PLAINS")!!.demand["GRAIN"]!!
        assertTrue(festiveDemand > calmDemand)
    }

    // ------------------------------------------------------------ tick: formation

    @Test
    fun floodedMarketPricesFall() {
        val before = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 100, demand = 0
        )
        val (after, _) = tick(before)
        assertTrue(
            MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.GRAIN) < 1000
        )
    }

    @Test
    fun meanReversionPullsTowardEquilibriumBothWays() {
        val eq = MarketEngine.equilibriumPermille("CENTRAL_PLAINS", Commodity.GRAIN)
        val dear = setIndex(seeded(), "CENTRAL_PLAINS", Commodity.GRAIN, index = 2000)
        val (cooled, _) = tick(dear)
        val cooledIndex =
            MarketEngine.pricePermille(cooled, "CENTRAL_PLAINS", Commodity.GRAIN)
        assertTrue(cooledIndex < 2000)
        assertTrue(cooledIndex > eq)

        val cheap = setIndex(seeded(), "CENTRAL_PLAINS", Commodity.GRAIN, index = 450)
        val (firmed, _) = tick(cheap)
        val firmedIndex =
            MarketEngine.pricePermille(firmed, "CENTRAL_PLAINS", Commodity.GRAIN)
        assertTrue(firmedIndex > 450)
        assertTrue(firmedIndex < eq)
    }

    @Test
    fun indicesStayWithinHardBoundsUnderExtremes() {
        var character = seeded()
        for (region in RegionId.activeRegions) {
            for (commodity in Commodity.entries) {
                character = setIndex(
                    character, region.name, commodity,
                    index = 2500, supply = 0, demand = 100
                )
            }
        }
        val (hot, _) = tick(
            character,
            AiSectEffects(
                regionSafetyDelta = -10, priceDeltaPercent = 15,
                moves = listOf(
                    move("sect_azure_cloud", SectMoveKind.DECLARE_WAR, "sect_crimson_lotus")
                )
            )
        )
        for (market in hot.expansion.ai.markets) {
            for (index in market.priceIndex.values) {
                assertTrue(index in 400..2500)
            }
        }

        var cold = seeded()
        for (region in RegionId.activeRegions) {
            for (commodity in Commodity.entries) {
                cold = setIndex(
                    cold, region.name, commodity,
                    index = 400, supply = 100, demand = 0
                )
            }
        }
        val (frozen, _) = tick(cold)
        for (market in frozen.expansion.ai.markets) {
            for (index in market.priceIndex.values) {
                assertTrue(index in 400..2500)
            }
        }
    }

    @Test
    fun hundredYearSimDoesNotExplodeAndIsDeterministic() {
        fun run(): Character {
            var character = seeded()
            for (age in 20..119) {
                character = character.copy(currentAge = age)
                val effects = if (age % 10 == 0) {
                    AiSectEffects(
                        regionSafetyDelta = -4, priceDeltaPercent = 4,
                        moves = listOf(
                            move(
                                "sect_azure_cloud", SectMoveKind.DECLARE_WAR,
                                "sect_crimson_lotus"
                            )
                        )
                    )
                } else if (age % 10 == 5) {
                    AiSectEffects(
                        moves = listOf(
                            move("sect_azure_cloud", SectMoveKind.RAISE_TAXES),
                            move("sect_tang", SectMoveKind.HOST_TOURNAMENT)
                        )
                    )
                } else {
                    AiSectEffects()
                }
                character = tick(character, effects, seed = 1000L + age).first
                assertEquals(8, character.expansion.ai.markets.size)
                for (market in character.expansion.ai.markets) {
                    for (index in market.priceIndex.values) {
                        assertTrue("index $index at age $age", index in 400..2500)
                    }
                    assertTrue(market.routeSafety in 0..100)
                    assertTrue(market.taxPercent in 0..MarketEngine.TAX_CAP_PERCENT)
                }
                assertTrue(
                    character.expansion.ai.chronicle.size <= AiTuning.MAX_CHRONICLE
                )
            }
            return character
        }
        val first = run()
        val second = run()
        assertEquals(
            first.expansion.ai.markets, second.expansion.ai.markets
        )
    }

    @Test
    fun tickTwiceSameAgeIsNoOp() {
        val (once, _) = tick(seeded())
        val (twice, effects) = tick(
            once,
            AiSectEffects(
                moves = listOf(
                    move("sect_azure_cloud", SectMoveKind.DECLARE_WAR, "sect_crimson_lotus")
                )
            )
        )
        assertEquals(once, twice)
        assertTrue(effects.chronicle.isEmpty())
    }

    @Test
    fun trendDirectionReadsIndexVersusEquilibrium() {
        val dear = setIndex(seeded(), "CENTRAL_PLAINS", Commodity.GRAIN, index = 1400)
        assertEquals(
            1, MarketEngine.trendDirection(dear, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        val cheap = setIndex(seeded(), "CENTRAL_PLAINS", Commodity.GRAIN, index = 500)
        assertEquals(
            -1, MarketEngine.trendDirection(cheap, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        val eq = MarketEngine.equilibriumPermille("CENTRAL_PLAINS", Commodity.GRAIN)
        val fair = setIndex(seeded(), "CENTRAL_PLAINS", Commodity.GRAIN, index = eq)
        assertEquals(
            0, MarketEngine.trendDirection(fair, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
    }

    // ------------------------------------------------------------ trade

    @Test
    fun buyMovesWealthInventoryImpactAndActionPoint() {
        val before = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 80, demand = 50
        )
        val unit = MarketEngine.buyPriceSilver(before, Commodity.GRAIN, "CENTRAL_PLAINS")
        // Charged price is derived from priceSilver alone:
        // ceil(ceil(10 x 105/100) x 106/100) = ceil(11 x 1.06) = 12.
        assertEquals(10L, MarketEngine.priceSilver(before, Commodity.GRAIN, "CENTRAL_PLAINS"))
        assertEquals(12L, unit)

        val (after, message) = MarketEngine.buy(before, Commodity.GRAIN, 20)
        assertTrue(message.isNotBlank())
        assertEquals(before.stats.wealth - unit * 20, after.stats.wealth)
        assertEquals(20, MarketEngine.holdings(after, Commodity.GRAIN))
        assertEquals(
            "commodity_grain",
            after.inventory.single { it.quantity == 20 }.id
        )
        // Hoarding impact: (20 - 10) x 2 = +20 index points, and
        // depth burns: supply 80 - 20/2 = 70.
        assertEquals(
            1020,
            MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        assertEquals(
            70, MarketEngine.marketIn(after, "CENTRAL_PLAINS")!!.supply["GRAIN"]
        )
        // AP scales: 20 units = 2 BLUE.
        assertEquals(
            before.expansion.actionPoints.blueRemaining - 2,
            after.expansion.actionPoints.blueRemaining
        )
    }

    @Test
    fun buyHerbsUsesExistingHerbItem() {
        val before = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.HERBS,
            index = 1000, supply = 80, demand = 50
        )
        val (after, _) = MarketEngine.buy(before, Commodity.HERBS, 5)
        assertEquals(5, MarketEngine.holdings(after, Commodity.HERBS))
        assertEquals("herb_spirit", after.inventory.single().id)
        // Within the free units: no price impact.
        assertEquals(
            1000, MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.HERBS)
        )
    }

    @Test
    fun sellMovesWealthInventoryAndSinksIndexWhenDumped() {
        val stock = InventoryItem(
            id = "commodity_grain", nameEn = "Grain", nameAr = "الحبوب",
            nameZh = "谷物", type = "commodity", quantity = 40, value = 10
        )
        val before = setIndex(
            seeded(hero(inventory = listOf(stock))),
            "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 50, demand = 50
        )
        val unit = MarketEngine.sellPriceSilver(before, Commodity.GRAIN, "CENTRAL_PLAINS")
        assertEquals(8L, unit) // floor(10 x 88/100)

        val (after, message) = MarketEngine.sell(before, Commodity.GRAIN, 20)
        assertTrue(message.isNotBlank())
        assertEquals(before.stats.wealth + unit * 20, after.stats.wealth)
        assertEquals(20, MarketEngine.holdings(after, Commodity.GRAIN))
        // Dumping impact: -(20 - 10) x 2 = -20 index points; depth
        // burns the other way: demand 50 - 20/2 = 40, supply 50 + 10.
        assertEquals(
            980, MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.GRAIN)
        )
        val market = MarketEngine.marketIn(after, "CENTRAL_PLAINS")!!
        assertEquals(40, market.demand["GRAIN"])
        assertEquals(60, market.supply["GRAIN"])
    }

    @Test
    fun buyThenSellLosesMoneyNoPrinter() {
        val before = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 100, demand = 50
        )
        val (bought, _) = MarketEngine.buy(before, Commodity.GRAIN, 20)
        val (sold, _) = MarketEngine.sell(bought, Commodity.GRAIN, 20)
        assertTrue(sold.stats.wealth < before.stats.wealth)
        assertEquals(0, MarketEngine.holdings(sold, Commodity.GRAIN))
    }

    @Test
    fun insufficientWealthSupplyAndStockAreRejectedUnchanged() {
        val poor = setIndex(
            seeded(hero(wealth = 10L)), "CENTRAL_PLAINS", Commodity.WEAPONS,
            index = 1000, supply = 80, demand = 50
        )
        val (poorAfter, poorMessage) = MarketEngine.buy(poor, Commodity.WEAPONS, 1)
        assertEquals(poor, poorAfter)
        assertTrue(poorMessage.isNotBlank())

        val thin = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 5, demand = 50
        )
        // Supply cap is supply x2 = 10 (below the per-trade cap).
        val (thinAfter, thinMessage) = MarketEngine.buy(thin, Commodity.GRAIN, 11)
        assertEquals(thin, thinAfter)
        assertTrue(thinMessage.isNotBlank())

        val (sellAfter, sellMessage) = MarketEngine.sell(thin, Commodity.GRAIN, 1)
        assertEquals(thin, sellAfter)
        assertTrue(sellMessage.isNotBlank())

        val (zeroAfter, _) = MarketEngine.buy(thin, Commodity.GRAIN, 0)
        assertEquals(thin, zeroAfter)

        // No BLUE action point: rejected unchanged.
        val tired = thin.copy(
            expansion = thin.expansion.copy(
                actionPoints = thin.expansion.actionPoints.copy(blueRemaining = 0)
            )
        )
        val (tiredAfter, tiredMessage) = MarketEngine.buy(tired, Commodity.GRAIN, 1)
        assertEquals(tired, tiredAfter)
        assertTrue(tiredMessage.isNotBlank())
    }

    @Test
    fun controllingSectReceivesBuyTax() {
        val before = setIndex(
            seeded(), "CENTRAL_PLAINS", Commodity.WEAPONS,
            index = 1000, supply = 80, demand = 50
        )
        val controllerBefore = before.expansion.ai.sectAgents
            .single { it.sectId == "sect_azure_cloud" }.wealth
        val (after, _) = MarketEngine.buy(before, Commodity.WEAPONS, 10)
        val controllerAfter = after.expansion.ai.sectAgents
            .single { it.sectId == "sect_azure_cloud" }.wealth
        assertTrue(controllerAfter > controllerBefore)
    }

    @Test
    fun tradeImpactClampsAtIndexBounds() {
        val stock = InventoryItem(
            id = "commodity_ore", nameEn = "Iron Ore", nameAr = "خام الحديد",
            nameZh = "铁矿石", type = "commodity", quantity = 200, value = 45
        )
        val before = setIndex(
            seeded(hero(inventory = listOf(stock))),
            "CENTRAL_PLAINS", Commodity.ORE,
            index = 415, supply = 50, demand = 50
        )
        // Max-size dump: -(20 - 10) x 2 = -20 points, clamped at 400.
        val (after, _) = MarketEngine.sell(before, Commodity.ORE, 20)
        assertEquals(
            400, MarketEngine.pricePermille(after, "CENTRAL_PLAINS", Commodity.ORE)
        )
    }

    @Test
    fun hundredQuietYearsStayNearEquilibrium() {
        // No sect moves, no folded deltas: deviation-based imbalance
        // must not diverge. Every index, every year, within +-15%
        // of its regional equilibrium.
        var character = seeded()
        for (age in 20..119) {
            character = tick(character.copy(currentAge = age), seed = 1000L + age).first
            for (market in character.expansion.ai.markets) {
                for (commodity in Commodity.entries) {
                    val eq = MarketEngine.equilibriumPermille(
                        market.regionId, commodity
                    )
                    val index = market.priceIndex[commodity.name]!!
                    assertTrue(
                        "${market.regionId}/$commodity index $index vs eq $eq at age $age",
                        index * 100 in eq * 85..eq * 115
                    )
                }
            }
        }
    }

    @Test
    fun tradeDepthCapsAndActionPointScaling() {
        val stock = InventoryItem(
            id = "commodity_grain", nameEn = "Grain", nameAr = "الحبوب",
            nameZh = "谷物", type = "commodity", quantity = 100, value = 10
        )
        val before = setIndex(
            seeded(hero(inventory = listOf(stock))),
            "CENTRAL_PLAINS", Commodity.GRAIN,
            index = 1000, supply = 100, demand = 5
        )
        // Per-trade qty cap is engine-side, however deep the market.
        val (buyCapped, _) = MarketEngine.buy(before, Commodity.GRAIN, 21)
        assertEquals(before, buyCapped)
        val (sellCapped, _) = MarketEngine.sell(before, Commodity.GRAIN, 21)
        assertEquals(before, sellCapped)
        // Sell depth: qty <= demand x2 = 10.
        val (sellThin, sellThinMessage) =
            MarketEngine.sell(before, Commodity.GRAIN, 11)
        assertEquals(before, sellThin)
        assertTrue(sellThinMessage.isNotBlank())
        val (sold, _) = MarketEngine.sell(before, Commodity.GRAIN, 10)
        assertEquals(90, MarketEngine.holdings(sold, Commodity.GRAIN))
        // AP: 1 per 10 units or part thereof.
        assertEquals(1, MarketEngine.tradeActionPointCost(1))
        assertEquals(1, MarketEngine.tradeActionPointCost(10))
        assertEquals(2, MarketEngine.tradeActionPointCost(11))
        assertEquals(2, MarketEngine.tradeActionPointCost(20))
        // 11 units with only 1 BLUE left: rejected unchanged.
        val tired = before.copy(
            expansion = before.expansion.copy(
                actionPoints = before.expansion.actionPoints
                    .copy(blueRemaining = 1)
            )
        )
        val (tiredAfter, _) = MarketEngine.buy(tired, Commodity.GRAIN, 11)
        assertEquals(tired, tiredAfter)
    }

    @Test
    fun taxClampsAtChargeAndRead() {
        // A save carrying 90% tax: fill clamps to the 30 cap and the
        // charged price never sees more than 30.
        val before = withMarket(seeded(), "CENTRAL_PLAINS") {
            it.copy(taxPercent = 90)
        }
        val filled = MarketEngine.ensureSeeded(before, catalog, SeededRNG(7L))
        assertEquals(
            MarketEngine.TAX_CAP_PERCENT,
            MarketEngine.marketIn(filled, "CENTRAL_PLAINS")!!.taxPercent
        )
        val atCap = withMarket(seeded(), "CENTRAL_PLAINS") {
            it.copy(taxPercent = MarketEngine.TAX_CAP_PERCENT)
        }
        assertEquals(
            MarketEngine.buyPriceSilver(atCap, Commodity.GRAIN, "CENTRAL_PLAINS"),
            MarketEngine.buyPriceSilver(before, Commodity.GRAIN, "CENTRAL_PLAINS")
        )
    }

    @Test
    fun controllerReassignsOnlyWhereCatalogSeatsReplacement() {
        val before = seeded()
        assertEquals(
            "sect_azure_cloud",
            MarketEngine.marketIn(before, "CENTRAL_PLAINS")!!.controllingSectId
        )
        // Partial catalog (one region only) missing the holder:
        // proves nothing, control does not churn.
        val partial = catalog.filter { it.region == "COASTS" }
        val (kept, _) = MarketEngine.tickYear(
            before, AiSectEffects(), partial, SeededRNG(99L)
        )
        assertEquals(
            "sect_azure_cloud",
            MarketEngine.marketIn(kept, "CENTRAL_PLAINS")!!.controllingSectId
        )
        // Catalog seating a replacement in THIS region (no sect
        // homed in all 8 regions required) without the holder:
        // the market is reassigned to the seated sect.
        val replacement = listOf(
            sect("sect_new_central", "New Central", "CENTRAL_PLAINS"),
            sect("sect_new_north", "New North", "NORTHERN_PLAINS"),
            sect("sect_new_desert", "New Desert", "DESERTS"),
            sect("sect_new_south", "New South", "SOUTHERN_BORDER"),
            sect("sect_new_coast", "New Coast", "COASTS")
        )
        val (reassigned, _) = MarketEngine.tickYear(
            before, AiSectEffects(), replacement, SeededRNG(99L)
        )
        assertEquals(
            "sect_new_central",
            MarketEngine.marketIn(reassigned, "CENTRAL_PLAINS")!!.controllingSectId
        )
    }

    @Test
    fun populationFoldsIntoDemandAndPriceDirection() {
        fun withPopulation(index: Int, prosperity: Int): Character {
            val base = seeded()
            val ai = base.expansion.ai
            return base.copy(
                expansion = base.expansion.copy(
                    ai = ai.copy(
                        populations = listOf(
                            RegionPopulation(
                                regionId = "CENTRAL_PLAINS",
                                populationIndex = index,
                                prosperity = prosperity
                            )
                        )
                    )
                )
            )
        }
        val (crowded, _) = tick(withPopulation(160, 80))
        val (sparse, _) = tick(withPopulation(40, 20))
        val crowdedMarket =
            MarketEngine.marketIn(crowded, "CENTRAL_PLAINS")!!
        val sparseMarket =
            MarketEngine.marketIn(sparse, "CENTRAL_PLAINS")!!
        assertTrue(
            crowdedMarket.demand.getValue("GRAIN") >
                sparseMarket.demand.getValue("GRAIN")
        )
        assertTrue(
            MarketEngine.pricePermille(
                crowded, "CENTRAL_PLAINS", Commodity.GRAIN
            ) > MarketEngine.pricePermille(
                sparse, "CENTRAL_PLAINS", Commodity.GRAIN
            )
        )
    }

    @Test
    fun jadeClaimChainReadsTerritoryAuthority() {
        // No sect is homed in JADE_ARCHIPELAGO in this catalog; a
        // claim by the coast sect stands via the territory layer.
        fun withJade(controller: String): Character {
            var base = seeded()
            base = withMarket(base, "JADE_ARCHIPELAGO") {
                it.copy(controllingSectId = "sect_vanished", taxPercent = 12)
            }
            val ai = base.expansion.ai
            return base.copy(
                expansion = base.expansion.copy(
                    ai = ai.copy(
                        territories = listOf(
                            TerritoryState(
                                regionId = "JADE_ARCHIPELAGO",
                                controllerSectId = controller,
                                control = if (controller.isEmpty()) 0 else 35
                            )
                        )
                    )
                )
            )
        }
        val (claimed, _) = tick(withJade("sect_sea"))
        assertEquals(
            "sect_sea",
            MarketEngine.marketIn(claimed, "JADE_ARCHIPELAGO")!!
                .controllingSectId
        )
        val (unclaimed, _) = tick(withJade(""))
        assertEquals(
            "",
            MarketEngine.marketIn(unclaimed, "JADE_ARCHIPELAGO")!!
                .controllingSectId
        )
    }

    @Test
    fun warLevyTaxDecaysInPeaceButNotWhileContested() {
        fun withTaxAndTerritory(contested: Boolean): Character {
            var base = seeded()
            base = withMarket(base, "CENTRAL_PLAINS") {
                it.copy(taxPercent = 30)
            }
            val ai = base.expansion.ai
            return base.copy(
                expansion = base.expansion.copy(
                    ai = ai.copy(
                        territories = listOf(
                            TerritoryState(
                                regionId = "CENTRAL_PLAINS",
                                controllerSectId = "sect_azure_cloud",
                                control = 60,
                                contestedBySectId = if (contested) {
                                    "sect_beggar"
                                } else {
                                    ""
                                }
                            )
                        )
                    )
                )
            )
        }
        val levy = AiWorldAdjustments(
            taxDelta = mapOf("CENTRAL_PLAINS" to 2)
        )
        val (war, _) = MarketEngine.tickYear(
            withTaxAndTerritory(contested = true),
            AiSectEffects(), catalog, SeededRNG(99L),
            worldAdjustments = levy
        )
        assertEquals(
            30,
            MarketEngine.marketIn(war, "CENTRAL_PLAINS")!!.taxPercent
        )
        val (peace, _) = MarketEngine.tickYear(
            withTaxAndTerritory(contested = false),
            AiSectEffects(), catalog, SeededRNG(99L),
            worldAdjustments = AiWorldAdjustments()
        )
        assertEquals(
            30 - MarketEngine.TAX_PEACE_DECAY_PER_YEAR,
            MarketEngine.marketIn(peace, "CENTRAL_PLAINS")!!.taxPercent
        )
    }

    @Test
    fun tradeActivityPayoutCapsTaxesAndScalesWithSafety() {
        // All indices at the 2500 clamp: avg capped at 1150, tax
        // (seeded controlled market, 5%) subtracted.
        var dear = seeded()
        for (commodity in Commodity.entries) {
            dear = setIndex(dear, "CENTRAL_PLAINS", commodity, index = 2500)
        }
        val tax = MarketEngine.marketIn(dear, "CENTRAL_PLAINS")!!.taxPercent
        val expected = 220L * 1150L / 1000L * (100L - tax) / 100L
        assertEquals(
            expected, MarketEngine.tradeActivityWealthDelta(dear, 220L)
        )
        // Unsafe roads (25) halve it; an active shock cuts a further
        // quarter.
        val unsafe = withMarket(dear, "CENTRAL_PLAINS") {
            it.copy(routeSafety = 25, shockYearsLeft = 2)
        }
        assertEquals(
            expected * 50L / 100L * 75L / 100L,
            MarketEngine.tradeActivityWealthDelta(unsafe, 220L)
        )
        // Unseeded market: base payout, old-save behavior.
        assertEquals(220L, MarketEngine.tradeActivityWealthDelta(hero(), 220L))
        // Non-positive deltas pass through.
        assertEquals(-50L, MarketEngine.tradeActivityWealthDelta(dear, -50L))
    }
}
