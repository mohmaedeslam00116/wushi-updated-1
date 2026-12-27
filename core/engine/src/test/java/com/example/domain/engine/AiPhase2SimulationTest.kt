package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.FamilyAgentState
import com.example.data.model.Gender
import com.example.data.model.MarketState
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import com.example.data.model.WantedRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2 integration soak: a century of AiCoreEngine ticks with the
 * family / market / law layers live. Caps hold every year, prices stay
 * inside the permille clamp, heat/tension stay on scale, agents stay
 * bounded, and replaying the same seed reproduces the same century
 * exactly. An old save (empty Phase 2 state, legacy bounty only) seeds
 * markets and wanted records on its first tick.
 */
class AiPhase2SimulationTest {

    private fun sect(id: String, region: String) = SectInfo(
        id = id, nameEn = id, nameAr = "طائفة $id", nameZh = "${id}派",
        type = "orthodox_sword", location = "HQ", region = region,
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = 50L, reputationBonus = 10,
        ranks = listOf("Disciple", "Elder"), ranksAr = listOf("تلميذ", "شيخ"),
        ranksZh = listOf("弟子", "长老"),
        obligations = emptyList(), allies = emptyList(), enemies = emptyList()
    )

    private val catalog = listOf(
        sect("sect_shaolin", "CENTRAL_PLAINS"),
        sect("sect_wudang", "CENTRAL_PLAINS"),
        sect("sect_tang", "SOUTHERN_BORDER"),
        sect("sect_beggar", "COASTS")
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
            id = "phase2_sim", name = "بطل المحاكاة", gender = Gender.MALE,
            birthYear = 1042, currentAge = 20, maxAge = 300, seed = 987654L,
            stats = Stats(health = 100, wealth = 20000L, reputation = 40),
            sectId = "sect_shaolin",
            bounty = 600L,
            relationships = listOf(
                rel("spouse_1", RelationshipType.SPOUSE, 80, 22),
                rel("child_1", RelationshipType.CHILD, 85, 4),
                rel("child_2", RelationshipType.CHILD, 70, 14),
                rel("master_1", RelationshipType.MASTER, 60, 55, "sect_shaolin"),
                rel("enemy_1", RelationshipType.ENEMY, -80, 35),
                rel("rival_1", RelationshipType.RIVAL, -50, 26),
                rel("friend_1", RelationshipType.FRIEND, 55, 24),
                rel("friend_2", RelationshipType.FRIEND, 30, 31, "sect_wudang")
            )
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    /** Phase 2 state already live: feud, shocked market, hot hunt. */
    private fun livePhase2Ai() = AiCoreState(
        families = listOf(
            FamilyAgentState(
                familyId = "fam_lin", headNpcId = "enemy_1", surname = "Lin",
                regionId = "CENTRAL_PLAINS", memberIds = listOf("enemy_1"),
                stanceToPlayer = -75, feudFamilyIds = listOf("fam_zhao"),
                foundedAge = 18
            ),
            FamilyAgentState(
                familyId = "fam_zhao", surname = "Zhao",
                regionId = "CENTRAL_PLAINS", stanceToPlayer = 45,
                alliedFamilyIds = listOf("fam_lin"), foundedAge = 18
            )
        ),
        markets = listOf(
            MarketState(
                regionId = "CENTRAL_PLAINS",
                priceIndex = mapOf(
                    "GRAIN" to 2100, "HERBS" to 500,
                    "ORE" to 1000, "WEAPONS" to 1600
                ),
                supply = mapOf("GRAIN" to 10, "HERBS" to 80),
                demand = mapOf("GRAIN" to 90, "HERBS" to 20),
                shockYearsLeft = 3
            )
        ),
        wanted = listOf(
            WantedRecord(
                regionId = "CENTRAL_PLAINS", authorityId = "IMPERIAL_WATCH",
                heat = 85, bountySilver = 600L, evidence = 60,
                investigation = 40, lastCrimeAge = 19, statuteAge = 44,
                status = "HOT"
            ),
            WantedRecord(
                regionId = "DESERTS", authorityId = "CITY_GUARD",
                heat = 30, bountySilver = 150L, evidence = 20,
                lastCrimeAge = 18, statuteAge = 30, status = "COLD",
                safeHaven = true
            )
        )
    )

    private fun assertCapsAndBounds(character: Character, age: Int) {
        val ai = character.expansion.ai
        val where = "age $age"
        assertTrue(where, ai.npcAgents.size <= AiTuning.MAX_NPC_AGENTS)
        assertTrue(where, ai.sectAgents.size <= AiTuning.MAX_SECT_AGENTS)
        assertTrue(where, ai.families.size <= AiTuning.MAX_FAMILIES)
        assertTrue(
            where,
            ai.families.all {
                it.memberIds.size <= AiTuning.MAX_FAMILY_MEMBERS &&
                    it.memories.size <= AiTuning.MAX_FAMILY_MEMORIES &&
                    it.stanceToPlayer in -100..100
            }
        )
        assertTrue(where, ai.kinLinks.size <= AiTuning.MAX_KIN_LINKS)
        assertTrue(where, ai.markets.size <= AiTuning.MAX_MARKETS)
        assertTrue(where, ai.wanted.size <= AiTuning.MAX_WANTED_RECORDS)
        assertTrue(where, ai.crimeCases.size <= AiTuning.MAX_CRIME_CASES)
        assertTrue(where, ai.deeds.size <= AiTuning.MAX_DEEDS)
        assertTrue(where, ai.scheduled.size <= AiTuning.MAX_SCHEDULED)
        assertTrue(where, ai.chronicle.size <= AiTuning.MAX_CHRONICLE)
        assertTrue(where, ai.director.tension in 0..100)
        assertTrue(where, character.stats.wealth >= 0L)
        assertTrue(where, character.bounty >= 0L)
        for (market in ai.markets) {
            for ((commodity, index) in market.priceIndex) {
                assertTrue(
                    "$where ${market.regionId}/$commodity index $index",
                    index in AiTuning.PRICE_INDEX_MIN_PERMILLE..
                        AiTuning.PRICE_INDEX_MAX_PERMILLE
                )
            }
            assertTrue(where, market.routeSafety in 0..100)
            assertTrue(where, market.taxPercent in 0..AiTuning.MARKET_TAX_MAX_PERCENT)
            assertTrue(where, market.shockYearsLeft >= 0)
        }
        for (record in ai.wanted) {
            assertTrue(where, record.heat in 0..100)
            assertTrue(where, record.evidence in 0..100)
            assertTrue(where, record.investigation in 0..100)
            assertTrue(where, record.bountySilver >= 0L)
        }
        for (agent in ai.npcAgents) {
            assertTrue(where, agent.memories.size <= AiTuning.MAX_MEMORIES_PER_AGENT)
            assertTrue(where, agent.goals.size <= AiTuning.MAX_GOALS_PER_AGENT)
        }
    }

    private fun runCentury(start: Character): Character {
        var character = start
        for (age in 20..119) {
            character = character.copy(currentAge = age)
            val outcome = AiCoreEngine.tickYear(
                character, catalog,
                SeededRNG(SeededRNG.getAgeSeed(character.seed, age))
            )
            character = outcome.character
            assertTrue(
                "family chronicle budget age $age",
                outcome.familyEffects.chronicle.size <= 2
            )
            assertTrue(
                "sect chronicle budget age $age",
                outcome.sectEffects.chronicle.size <= 2
            )
            assertEquals(age, character.expansion.ai.lastTickAge)
            assertCapsAndBounds(character, age)
        }
        return character
    }

    @Test
    fun `hundred year tick keeps caps prices and agents bounded`() {
        val end = runCentury(hero(livePhase2Ai()))
        assertEquals(119, end.currentAge)
        // The layers stayed live for the century, not seeded-then-wiped.
        assertTrue(end.expansion.ai.markets.isNotEmpty())
        assertTrue(end.expansion.ai.npcAgents.isNotEmpty())
    }

    @Test
    fun `hundred year tick replays deterministically`() {
        val first = runCentury(hero(livePhase2Ai()))
        val second = runCentury(hero(livePhase2Ai()))
        assertEquals(first, second)
    }

    @Test
    fun `old save tick seeds phase2 markets and wanted`() {
        // Phase 1 save shape: no families/markets/wanted, legacy bounty.
        val oldSave = hero(AiCoreState())
        assertTrue(oldSave.expansion.ai.markets.isEmpty())
        assertTrue(oldSave.expansion.ai.wanted.isEmpty())

        val outcome = AiCoreEngine.tickYear(oldSave, catalog, SeededRNG(123L))
        val ai = outcome.character.expansion.ai
        assertTrue("markets seeded", ai.markets.isNotEmpty())
        assertTrue(
            "current region market seeded",
            ai.markets.any { it.regionId == "CENTRAL_PLAINS" }
        )
        assertTrue("wanted seeded from legacy bounty", ai.wanted.isNotEmpty())
        assertCapsAndBounds(outcome.character, oldSave.currentAge)

        // Seeding is idempotent within the same age: a second tick is a
        // no-op apart from sanitizing.
        val again = AiCoreEngine.tickYear(outcome.character, catalog, SeededRNG(123L))
        assertTrue(again.alreadyTicked)
        assertEquals(ai.markets.size, again.character.expansion.ai.markets.size)
        assertEquals(ai.wanted.size, again.character.expansion.ai.wanted.size)
    }
}
