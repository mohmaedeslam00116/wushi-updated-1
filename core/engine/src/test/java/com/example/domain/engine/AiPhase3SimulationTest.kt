package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.NpcRelationship
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 3 integration soak: 300 yearly AiCoreEngine ticks with
 * territory war, disasters, migration, eras, and world history live
 * on top of the Phase 1/2 layers. Caps hold every year (territories
 * / populations / markets <= 8, disasters <= 3, history <= 160, era
 * history <= 12), populations and prices stay in bounds, no war pair
 * stays contested for more than 60 consecutive years, at least two
 * eras turn over the three centuries, mean sect aggression stays
 * below saturation (< 90) after 300 years, peacetime tax never
 * pins at the cap (< 30), at least one territory actually flips
 * (TERRITORY_TAKEN), and replaying the same seed reproduces the
 * same key state exactly. An old save (empty Phase 3 state) seeds
 * 8 markets + 8 territories on its first tick without losing
 * reputation or region.
 */
class AiPhase3SimulationTest {

    private fun sect(
        id: String,
        region: String,
        type: String = "orthodox_sword",
        reputationBonus: Int = 10,
        enemies: List<String> = emptyList()
    ) = SectInfo(
        id = id, nameEn = id, nameAr = "طائفة $id", nameZh = "${id}派",
        type = type, location = "HQ", region = region,
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = 50L, reputationBonus = reputationBonus,
        ranks = listOf("Disciple", "Elder"), ranksAr = listOf("تلميذ", "شيخ"),
        ranksZh = listOf("弟子", "长老"),
        obligations = emptyList(), allies = emptyList(), enemies = enemies
    )

    /**
     * One sect homed in every active region, plus a central rival.
     * Mixed doctrines and real enmities with a strength spread —
     * an all-orthodox, all-equal catalog never declares war once
     * era aggression stops saturating, so it cannot exercise
     * contests/flips at all. The strong unorthodox ashen sect
     * feuding with the weak unorthodox north is the flip engine:
     * effective-strength diff ~75 erodes control ~9/yr against
     * the home bonus, inside the exhaustion budget.
     */
    private val catalog = listOf(
        sect("sect_shaolin", "CENTRAL_PLAINS"),
        sect(
            "sect_wudang", "CENTRAL_PLAINS", type = "unorthodox",
            reputationBonus = 20, enemies = listOf("sect_shaolin")
        ),
        sect(
            "sect_north", "NORTHERN_PLAINS", type = "unorthodox",
            reputationBonus = 0, enemies = listOf("sect_ashen")
        ),
        sect(
            "sect_desert", "DESERTS", type = "unorthodox_lotus",
            reputationBonus = 15, enemies = listOf("sect_tang")
        ),
        sect(
            "sect_tang", "SOUTHERN_BORDER", type = "unorthodox",
            reputationBonus = 5, enemies = listOf("sect_desert")
        ),
        sect(
            "sect_beggar", "COASTS", type = "unorthodox",
            reputationBonus = 10
        ),
        sect("sect_verdant", "VERDANT_BASIN"),
        sect(
            "sect_ashen", "ASHEN_WASTES", type = "unorthodox",
            reputationBonus = 25, enemies = listOf("sect_north")
        ),
        sect("sect_jade", "JADE_ARCHIPELAGO")
    )

    private fun rel(
        id: String,
        type: RelationshipType,
        meter: Int,
        age: Int,
        sectId: String? = null
    ) = NpcRelationship(
        npcId = id, name = "NPC $id", gender = Gender.FEMALE, age = age,
        type = type, meter = meter, sectId = sectId, lastInteractionAge = 20
    )

    private fun hero(ai: AiCoreState = AiCoreState()): Character {
        val base = Character(
            id = "phase3_sim", name = "بطل العالم", gender = Gender.MALE,
            birthYear = 1042, currentAge = 20, maxAge = 400, seed = 1357911L,
            stats = Stats(health = 100, wealth = 20000L, reputation = 40),
            location = Location(region = RegionId.CENTRAL_PLAINS),
            sectId = "sect_shaolin",
            relationships = listOf(
                rel("spouse_1", RelationshipType.SPOUSE, 80, 22),
                rel("master_1", RelationshipType.MASTER, 60, 55, "sect_shaolin"),
                rel("enemy_1", RelationshipType.ENEMY, -80, 35),
                rel("friend_1", RelationshipType.FRIEND, 55, 24, "sect_wudang")
            )
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun assertCapsAndBounds(character: Character, age: Int) {
        val ai = character.expansion.ai
        val where = "age $age"
        assertTrue(where, ai.territories.size <= AiTuning.MAX_TERRITORIES)
        assertTrue(where, ai.populations.size <= AiTuning.MAX_POPULATIONS)
        assertTrue(
            where, ai.disasters.size <= AiTuning.MAX_ACTIVE_DISASTERS
        )
        assertEquals(where, 8, ai.markets.size)
        assertTrue(where, ai.worldHistory.size <= AiTuning.MAX_WORLD_HISTORY)
        assertTrue(where, ai.eraHistory.size <= AiTuning.MAX_ERA_HISTORY)
        assertTrue(where, ai.migrations.size <= AiTuning.MAX_MIGRATIONS)
        assertTrue(where, ai.director.tension in 0..100)
        for (territory in ai.territories) {
            assertTrue(where, territory.control in 0..100)
            assertTrue(where, territory.warExhaustion in 0..100)
            assertTrue(where, territory.safety in 0..100)
            assertTrue(where, territory.lawStrictness in 0..100)
        }
        var populationTotal = 0
        for (population in ai.populations) {
            assertTrue(
                "$where ${population.regionId} index " +
                    population.populationIndex,
                population.populationIndex in
                    AiTuning.POPULATION_INDEX_MIN..
                    AiTuning.POPULATION_INDEX_MAX
            )
            assertTrue(where, population.prosperity in 0..100)
            populationTotal += population.populationIndex
        }
        // Eight regions around the 100 base: the total can drift
        // with disaster/war but never run away.
        assertTrue(
            "$where population total $populationTotal",
            populationTotal in 8 * AiTuning.POPULATION_INDEX_MIN..
                8 * AiTuning.POPULATION_INDEX_MAX
        )
        for (market in ai.markets) {
            for ((commodity, index) in market.priceIndex) {
                assertTrue(
                    "$where ${market.regionId}/$commodity index $index",
                    index in AiTuning.PRICE_INDEX_MIN_PERMILLE..
                        AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
            }
            assertTrue(where, market.routeSafety in 0..100)
            assertTrue(
                where, market.taxPercent in 0..AiTuning.MARKET_TAX_MAX_PERCENT
            )
        }
        for (disaster in ai.disasters) {
            assertTrue(where, disaster.severity in 0..100)
        }
        // History ages never go backwards within the kept ledger
        // (prune keeps a chronological suffix).
        val ages = ai.worldHistory.map { it.age }
        assertEquals(where, ages.sorted(), ages)
    }

    /** Longest consecutive contested run per (region, pair). */
    private class WarTracker {
        private val current = mutableMapOf<String, Int>()
        var longest = 0
            private set
        var warYears = 0
            private set
        var flips = 0
        var peacetimeMaxTax = 0
            private set

        fun observe(character: Character) {
            val contestedNow = character.expansion.ai.territories
                .filter { it.contestedBySectId.isNotBlank() }
                .map {
                    "${it.regionId}|${it.controllerSectId}|" +
                        it.contestedBySectId
                }
                .toSet()
            if (contestedNow.isNotEmpty()) warYears++
            for (key in current.keys.toList()) {
                if (key !in contestedNow) current.remove(key)
            }
            for (key in contestedNow) {
                val run = (current[key] ?: 0) + 1
                current[key] = run
                if (run > longest) longest = run
            }
            if (contestedNow.isEmpty()) {
                val maxTax = character.expansion.ai.markets
                    .maxOfOrNull { it.taxPercent } ?: 0
                if (maxTax > peacetimeMaxTax) peacetimeMaxTax = maxTax
            }
        }
    }

    private fun runThreeCenturies(start: Character): Pair<Character, WarTracker> {
        var character = start
        val wars = WarTracker()
        for (age in 20..319) {
            character = character.copy(currentAge = age)
            val outcome = AiCoreEngine.tickYear(
                character, catalog,
                SeededRNG(SeededRNG.getAgeSeed(character.seed, age))
            )
            character = outcome.character
            assertEquals(age, character.expansion.ai.lastTickAge)
            assertCapsAndBounds(character, age)
            wars.observe(character)
            wars.flips += outcome.territoryEffects.historyEntries
                .count { it.kind == "TERRITORY_TAKEN" }
            // Gossip seeds are distinct and sorted every year.
            val seedIds = outcome.gossipSeeds.map { it.id }
            assertEquals(seedIds.distinct().sorted(), seedIds)
        }
        return character to wars
    }

    @Test
    fun `three hundred year tick keeps world caps and turns eras`() {
        val (end, wars) = runThreeCenturies(hero())
        val ai = end.expansion.ai
        assertEquals(319, end.currentAge)
        assertEquals(8, ai.territories.size)
        assertEquals(8, ai.populations.size)
        assertTrue("world history written", ai.worldHistory.isNotEmpty())
        // Era length is 25..60 years, so 300 years turns several
        // eras; at minimum the current era is not the first.
        assertTrue(
            "at least two eras over 300y (history=${ai.eraHistory.size})",
            ai.eraHistory.size + 1 >= 2
        )
        // Wars happen but none is permanent: exhaustion forces a
        // settlement long before 60 consecutive contested years.
        assertTrue(
            "longest war run ${wars.longest} (warYears=${wars.warYears})",
            wars.longest <= 60
        )
        // Era aggression is a bounded target drift, not an
        // accumulating delta: no saturation after 300 years.
        val meanAggression = ai.sectAgents
            .sumOf { it.aggression } / ai.sectAgents.size.coerceAtLeast(1)
        assertTrue(
            "mean sect aggression $meanAggression after 300y",
            meanAggression < 90
        )
        // War levies unwind in peace: peacetime tax never pins
        // at the 30 cap.
        assertTrue(
            "peacetime max tax ${wars.peacetimeMaxTax}",
            wars.peacetimeMaxTax < 30
        )
        // Territory actually changes hands over three centuries.
        assertTrue(
            "territory flips ${wars.flips} in 300y " +
                "(warYears=${wars.warYears})",
            wars.flips >= 1
        )
    }

    @Test
    fun `three hundred year tick replays deterministically`() {
        val first = runThreeCenturies(hero()).first
        val second = runThreeCenturies(hero()).first
        // Key world state identical on replay (full-character
        // equality is asserted by the Phase 2 soak; here the Phase 3
        // ledgers are the point).
        assertEquals(
            first.expansion.ai.territories,
            second.expansion.ai.territories
        )
        assertEquals(
            first.expansion.ai.populations,
            second.expansion.ai.populations
        )
        assertEquals(
            first.expansion.ai.disasters,
            second.expansion.ai.disasters
        )
        assertEquals(first.expansion.ai.era, second.expansion.ai.era)
        assertEquals(
            first.expansion.ai.eraHistory,
            second.expansion.ai.eraHistory
        )
        assertEquals(
            first.expansion.ai.worldHistory,
            second.expansion.ai.worldHistory
        )
        assertEquals(
            first.expansion.ai.markets,
            second.expansion.ai.markets
        )
        assertEquals(first, second)
    }

    @Test
    fun `old save tick seeds eight markets and territories preserving reputation`() {
        // Pre-Phase-3 save shape: audience reputation only, no
        // territories / populations / markets / era schedule.
        val oldSave = hero(
            AiCoreState(
                audienceReputation = mapOf(
                    "RIGHTEOUS_SECTS" to 35, "MERCHANTS" to -12
                )
            )
        ).copy(
            currentAge = 30,
            location = Location(region = RegionId.SOUTHERN_BORDER)
        )
        assertTrue(oldSave.expansion.ai.territories.isEmpty())
        assertTrue(oldSave.expansion.ai.markets.isEmpty())

        val outcome = AiCoreEngine.tickYear(oldSave, catalog, SeededRNG(123L))
        val ai = outcome.character.expansion.ai
        assertEquals(8, ai.markets.size)
        assertEquals(8, ai.territories.size)
        assertEquals(8, ai.populations.size)
        assertEquals(
            RegionId.activeRegions.map { it.name }.toSet(),
            ai.territories.map { it.regionId }.toSet()
        )
        assertTrue("era scheduled", ai.era.endsAge >= 0)
        assertEquals(
            mapOf("RIGHTEOUS_SECTS" to 33, "MERCHANTS" to -10),
            ai.audienceReputation
        )
        assertEquals(
            RegionId.SOUTHERN_BORDER, outcome.character.location.region
        )
        assertCapsAndBounds(outcome.character, 30)

        // Same-age re-tick is idempotent: alreadyTicked, no yearly
        // movement, seeded counts unchanged.
        val again = AiCoreEngine.tickYear(
            outcome.character, catalog, SeededRNG(123L)
        )
        assertTrue(again.alreadyTicked)
        assertEquals(8, again.character.expansion.ai.markets.size)
        assertEquals(8, again.character.expansion.ai.territories.size)
        assertEquals(
            ai.territories, again.character.expansion.ai.territories
        )
        assertEquals(
            ai.populations, again.character.expansion.ai.populations
        )
        assertEquals(ai.era, again.character.expansion.ai.era)
    }
}
