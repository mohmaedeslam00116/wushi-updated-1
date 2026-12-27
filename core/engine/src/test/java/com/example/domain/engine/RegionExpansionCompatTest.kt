package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.RegionId
import com.example.data.model.TerrainType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 3 (WP0) region expansion 5 -> 8: append-only enum contract
 * and pre-expansion save compatibility.
 *
 * The old-save fixture is a hand-written pre-expansion AiCoreState
 * JSON (the real Moshi serialization format used inside
 * expansionJson): five markets in the five old regions, a wanted
 * record in an old region, audience reputation, and a sect agent.
 * Loading + sanitizing must preserve all of it, and market seeding
 * must then reach all eight regions without touching the old five
 * markets' prices.
 */
class RegionExpansionCompatTest {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val aiAdapter = moshi.adapter(AiCoreState::class.java)

    // ------------------------------------------------------------ enum

    @Test
    fun enumExpansionIsAppendOnly() {
        // The twelve pre-expansion entries keep name AND ordinal:
        // old saves, seeded forks, and content packs name them.
        val preExpansion = listOf(
            "CENTRAL_PLAINS", "NORTHERN_PLAINS", "DESERTS",
            "SOUTHERN_BORDER", "COASTS", "MOUNTAINS", "FORESTS",
            "COLD_LANDS", "EASTERN_SPIRIT_CONTINENT",
            "HEAVENLY_SOUTH_EXPANSE", "ABYSSAL_DEMON_SEA",
            "IMMORTAL_SKY_DOMINION"
        )
        assertEquals(15, RegionId.entries.size)
        assertEquals(
            preExpansion,
            RegionId.entries.take(12).map { it.name }
        )
        preExpansion.forEachIndexed { ordinal, name ->
            assertEquals(ordinal, RegionId.valueOf(name).ordinal)
        }
        // New regions appended after every legacy entry.
        assertEquals(12, RegionId.VERDANT_BASIN.ordinal)
        assertEquals(13, RegionId.ASHEN_WASTES.ordinal)
        assertEquals(14, RegionId.JADE_ARCHIPELAGO.ordinal)
        // Canonical identity: they are real regions, not aliases.
        for (region in listOf(
            RegionId.VERDANT_BASIN,
            RegionId.ASHEN_WASTES,
            RegionId.JADE_ARCHIPELAGO
        )) {
            assertEquals(region, region.canonical())
            assertFalse(region.isLegacy)
            assertTrue(region.labelEn.isNotBlank())
            assertTrue(region.labelAr.isNotBlank())
            assertTrue(region.labelZh.isNotBlank())
        }
        // Legacy mappings are unchanged by the expansion.
        assertEquals(
            RegionId.NORTHERN_PLAINS, RegionId.MOUNTAINS.canonical()
        )
        assertEquals(
            RegionId.SOUTHERN_BORDER, RegionId.FORESTS.canonical()
        )
        assertEquals(RegionId.COASTS, RegionId.ABYSSAL_DEMON_SEA.canonical())
        assertEquals(
            RegionId.CENTRAL_PLAINS,
            RegionId.IMMORTAL_SKY_DOMINION.canonical()
        )
    }

    @Test
    fun activeRegionsKeepOriginalFiveFirstThenNewThree() {
        assertEquals(8, RegionId.activeRegions.size)
        assertEquals(
            listOf(
                RegionId.CENTRAL_PLAINS,
                RegionId.NORTHERN_PLAINS,
                RegionId.DESERTS,
                RegionId.SOUTHERN_BORDER,
                RegionId.COASTS,
                RegionId.VERDANT_BASIN,
                RegionId.ASHEN_WASTES,
                RegionId.JADE_ARCHIPELAGO
            ),
            RegionId.activeRegions
        )
        assertTrue(
            RegionId.activeRegions.all { !it.isLegacy && it == it.canonical() }
        )
    }

    @Test
    fun capsCoverEightRegions() {
        assertEquals(8, AiCoreState.MAX_MARKETS)
        assertEquals(RegionId.activeRegions.size, AiCoreState.MAX_MARKETS)
        // Wanted records are per region + authority: keep the old
        // 3-per-region headroom (15 for 5 regions -> 24 for 8).
        assertEquals(24, AiCoreState.MAX_WANTED_RECORDS)
        assertTrue(
            AiCoreState.MAX_WANTED_RECORDS >= 3 * RegionId.activeRegions.size
        )
    }

    @Test
    fun newRegionsHaveTerrainAndMarketIdentity() {
        val combat = CombatEngine()
        assertEquals(
            TerrainType.FOREST,
            combat.terrainForRegion(RegionId.VERDANT_BASIN)
        )
        assertEquals(
            TerrainType.DESERT,
            combat.terrainForRegion(RegionId.ASHEN_WASTES)
        )
        assertEquals(
            TerrainType.CITY,
            combat.terrainForRegion(RegionId.JADE_ARCHIPELAGO)
        )
        // Equilibria are real entries, not the flat-1000 fallback:
        // basin grain/herbs cheap, wastes ore/weapons cheap and
        // grain dear, archipelago herbs cheap.
        assertTrue(
            MarketEngine.equilibriumPermille("VERDANT_BASIN", Commodity.GRAIN) <
                MarketEngine.equilibriumPermille("CENTRAL_PLAINS", Commodity.GRAIN)
        )
        assertTrue(
            MarketEngine.equilibriumPermille("VERDANT_BASIN", Commodity.HERBS) < 1000
        )
        assertTrue(
            MarketEngine.equilibriumPermille("ASHEN_WASTES", Commodity.ORE) < 1000
        )
        assertTrue(
            MarketEngine.equilibriumPermille("ASHEN_WASTES", Commodity.WEAPONS) < 1000
        )
        assertTrue(
            MarketEngine.equilibriumPermille("ASHEN_WASTES", Commodity.GRAIN) > 1000
        )
        assertTrue(
            MarketEngine.equilibriumPermille("JADE_ARCHIPELAGO", Commodity.HERBS) < 1000
        )
    }

    // ------------------------------------------------------- old saves

    /**
     * Pre-expansion save: character living in SOUTHERN_BORDER, in a
     * sect, five markets with distinct in-clamp prices, wanted in
     * the home region (plus a legacy FORESTS record), reputation.
     */
    private fun preExpansionCharacter(): Character {
        val market = { region: String, grain: Int ->
            """
            {"regionId":"$region",
             "priceIndex":{"GRAIN":$grain,"HERBS":${grain + 10},
               "ORE":${grain + 20},"WEAPONS":${grain + 30}},
             "supply":{"GRAIN":50,"HERBS":50,"ORE":50,"WEAPONS":50},
             "demand":{"GRAIN":50,"HERBS":50,"ORE":50,"WEAPONS":50},
             "routeSafety":66,"controllingSectId":"sect_emerald_valley",
             "taxPercent":5,"shockYearsLeft":0,"lastTickAge":29}
            """.trimIndent()
        }
        val json = """
            {"aiVersion":1,"lastTickAge":29,
             "sectAgents":[{"sectId":"sect_emerald_valley",
               "influence":66,"power":55,"wealth":44}],
             "audienceReputation":{"RIGHTEOUS_SECTS":35,"MERCHANTS":-12},
             "markets":[
               ${market("CENTRAL_PLAINS", 901)},
               ${market("NORTHERN_PLAINS", 902)},
               ${market("DESERTS", 903)},
               ${market("SOUTHERN_BORDER", 904)},
               ${market("COASTS", 905)}
             ],
             "wanted":[
               {"regionId":"SOUTHERN_BORDER","authorityId":"CITY_GUARD",
                "heat":55,"bountySilver":300,"evidence":40,
                "lastCrimeAge":28,"statuteAge":40,"status":"WARM"},
               {"regionId":"FORESTS","authorityId":"SECT_LAW",
                "heat":30,"bountySilver":100,"evidence":20,
                "lastCrimeAge":27,"statuteAge":39,"status":"COLD"}
             ]}
        """.trimIndent()
        val ai = aiAdapter.fromJson(json)
        assertNotNull(ai)
        val base = Character(
            id = "pre_expansion_hero",
            name = "بطل ما قبل التوسع",
            gender = Gender.MALE,
            birthYear = 1000,
            currentAge = 30,
            maxAge = 200,
            seed = 4242L,
            location = Location(region = RegionId.SOUTHERN_BORDER),
            sectId = "sect_emerald_valley"
        )
        return base.copy(expansion = base.expansion.copy(ai = ai!!))
    }

    @Test
    fun preExpansionSaveSanitizesWithoutLoss() {
        val hero = preExpansionCharacter()
        val cleaned = AiSanitizer.sanitize(hero)

        // Home region and sect membership are untouched.
        assertEquals(RegionId.SOUTHERN_BORDER, cleaned.location.region)
        assertEquals("sect_emerald_valley", cleaned.sectId)

        val ai = cleaned.expansion.ai
        assertEquals(
            mapOf("RIGHTEOUS_SECTS" to 35, "MERCHANTS" to -12),
            ai.audienceReputation
        )
        assertEquals(1, ai.sectAgents.size)
        assertEquals("sect_emerald_valley", ai.sectAgents.single().sectId)
        assertEquals(66, ai.sectAgents.single().influence)

        // All five old markets survive with their exact prices.
        assertEquals(5, ai.markets.size)
        val byRegion = ai.markets.associateBy { it.regionId }
        assertEquals(
            setOf(
                "CENTRAL_PLAINS", "NORTHERN_PLAINS", "DESERTS",
                "SOUTHERN_BORDER", "COASTS"
            ),
            byRegion.keys
        )
        assertEquals(901, byRegion.getValue("CENTRAL_PLAINS").priceIndex["GRAIN"])
        assertEquals(904, byRegion.getValue("SOUTHERN_BORDER").priceIndex["GRAIN"])
        assertEquals(935, byRegion.getValue("COASTS").priceIndex["WEAPONS"])

        // Wanted: home record kept as-is; legacy FORESTS record
        // canonicalizes into SOUTHERN_BORDER instead of vanishing.
        assertEquals(2, ai.wanted.size)
        val guard = ai.wanted.single { it.authorityId == "CITY_GUARD" }
        assertEquals("SOUTHERN_BORDER", guard.regionId)
        assertEquals(55, guard.heat)
        assertEquals(300L, guard.bountySilver)
        val sectLaw = ai.wanted.single { it.authorityId == "SECT_LAW" }
        assertEquals("SOUTHERN_BORDER", sectLaw.regionId)
        assertEquals(30, sectLaw.heat)
    }

    @Test
    fun marketSeedingReachesEightWithoutResettingOldFive() {
        val hero = AiSanitizer.sanitize(preExpansionCharacter())
        val oldPrices = hero.expansion.ai.markets
            .associate { it.regionId to it.priceIndex }

        val seeded = MarketEngine.ensureSeeded(
            hero, emptyList(), SeededRNG(99L)
        )
        val markets = seeded.expansion.ai.markets
        assertEquals(8, markets.size)
        assertEquals(
            RegionId.activeRegions.map { it.name }.toSet(),
            markets.map { it.regionId }.toSet()
        )
        // Old five keep their exact pre-expansion prices.
        for ((region, prices) in oldPrices) {
            val market = markets.single { it.regionId == region }
            assertEquals(prices, market.priceIndex)
        }
        // The three new markets seed with all four commodities.
        for (region in listOf(
            "VERDANT_BASIN", "ASHEN_WASTES", "JADE_ARCHIPELAGO"
        )) {
            val market = markets.single { it.regionId == region }
            assertEquals(4, market.priceIndex.size)
            assertTrue(market.priceIndex.values.all { it in 400..2500 })
        }
        // Seeding again is a no-op (idempotent).
        val again = MarketEngine.ensureSeeded(
            seeded, emptyList(), SeededRNG(99L)
        )
        assertEquals(markets, again.expansion.ai.markets)
    }

    @Test
    fun unknownRegionInAiJsonIsDroppedNotCrashing() {
        // A save naming a region this build does not know (future
        // build, hand edit): sanitizer drops those records and keeps
        // the known ones; loading itself never crashes.
        val json = """
            {"aiVersion":1,"lastTickAge":29,
             "markets":[
               {"regionId":"NOWHERE_LAND",
                "priceIndex":{"GRAIN":900},"lastTickAge":29},
               {"regionId":"VERDANT_BASIN",
                "priceIndex":{"GRAIN":710},"lastTickAge":29}
             ],
             "wanted":[
               {"regionId":"NOWHERE_LAND","authorityId":"CITY_GUARD",
                "heat":80},
               {"regionId":"ASHEN_WASTES","authorityId":"IMPERIAL_WATCH",
                "heat":45}
             ]}
        """.trimIndent()
        val ai = aiAdapter.fromJson(json)
        assertNotNull(ai)
        val base = Character(
            id = "unknown_region_hero",
            name = "بطل",
            gender = Gender.FEMALE,
            birthYear = 1000,
            currentAge = 30,
            maxAge = 200,
            seed = 7L,
            location = Location(region = RegionId.JADE_ARCHIPELAGO)
        )
        val hero = base.copy(expansion = base.expansion.copy(ai = ai!!))
        val cleaned = AiSanitizer.sanitize(hero).expansion.ai
        assertEquals(
            listOf("VERDANT_BASIN"),
            cleaned.markets.map { it.regionId }
        )
        assertEquals(
            listOf("ASHEN_WASTES"),
            cleaned.wanted.map { it.regionId }
        )
        assertEquals(45, cleaned.wanted.single().heat)
    }
}
