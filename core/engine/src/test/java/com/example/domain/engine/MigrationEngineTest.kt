package com.example.domain.engine

import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.DisasterState
import com.example.data.model.FamilyAgentState
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionId
import com.example.data.model.RegionPopulation
import com.example.data.model.TerritoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * WP-B migration engine: famine/war regions lose people, safe
 * prosperous regions gain, flows are bounded and conserved, one
 * family relocates with its memories intact (never the player's),
 * records cap, a century stays bounded, and ticks are deterministic.
 */
class MigrationEngineTest {

    private fun hero(
        ai: AiCoreState,
        age: Int = 30,
        region: RegionId = RegionId.CENTRAL_PLAINS
    ): Character {
        val base = Character(
            id = "migration_hero", name = "بطل الهجرة", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 300, seed = 31337L,
            location = Location(region = region)
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    /** All 8 populations; overrides are regionId -> (index, prosperity). */
    private fun populations(
        overrides: Map<String, Pair<Int, Int>> = emptyMap()
    ): List<RegionPopulation> = RegionId.activeRegions
        .sortedBy { it.name }
        .map { region ->
            val (index, prosperity) = overrides[region.name] ?: (100 to 50)
            RegionPopulation(
                regionId = region.name,
                populationIndex = index,
                prosperity = prosperity
            )
        }

    private fun famineAi(): AiCoreState = AiCoreState(
        populations = populations(
            mapOf(
                "DESERTS" to (100 to 30),
                "VERDANT_BASIN" to (90 to 80)
            )
        ),
        disasters = listOf(
            DisasterState(
                id = "d1", kind = "FAMINE", regionId = "DESERTS",
                severity = 80, phase = "ACTIVE", startedAge = 29,
                yearsLeft = 2, forewarnedAge = 28
            )
        ),
        territories = listOf(
            TerritoryState(regionId = "VERDANT_BASIN", safety = 90)
        )
    )

    private fun indexOf(character: Character, regionId: String): Int =
        character.expansion.ai.populations
            .first { it.regionId == regionId }.populationIndex

    @Test
    fun famineRegionLosesPopulationSafeProsperousGains() {
        val (result, _) = MigrationEngine.tickYear(
            hero(famineAi()), SeededRNG(1L)
        )
        assertTrue(indexOf(result, "DESERTS") < 100)
        assertTrue(indexOf(result, "VERDANT_BASIN") > 90)
        assertTrue(result.expansion.ai.migrations.any {
            it.fromRegionId == "DESERTS" && it.reason == "DISASTER" &&
                it.households > 0
        })
        assertEquals(
            30,
            result.expansion.ai.populations
                .first { it.regionId == "DESERTS" }.lastMigrationAge
        )
        // Prosperity is DisasterEngine's alone: migration does not
        // drift it (DESERTS stays at its famine prosperity).
        assertEquals(
            30,
            result.expansion.ai.populations
                .first { it.regionId == "DESERTS" }.prosperity
        )
        // Records allocate across actual gainers and sum to the
        // recorded loss; total population is conserved exactly.
        val before = famineAi().populations.associate {
            it.regionId to it.populationIndex
        }
        val deltas = result.expansion.ai.populations.associate {
            it.regionId to
                (it.populationIndex - before.getValue(it.regionId))
        }
        assertEquals(0, deltas.values.sum())
        val gainers = deltas.filterValues { it > 0 }.keys
        val records = result.expansion.ai.migrations
            .filter { it.age == 30 && it.familyId.isEmpty() }
        assertTrue(records.isNotEmpty())
        assertTrue(records.all { it.toRegionId in gainers })
        val recordedLoss = deltas.values
            .filter { it <= -MigrationEngine.RECORD_MIN_POINTS }
            .sumOf { -it }
        assertEquals(
            recordedLoss * MigrationEngine.HOUSEHOLDS_PER_POINT,
            records.sumOf { it.households }
        )
    }

    @Test
    fun warRegionLosesPopulation() {
        val ai = AiCoreState(
            populations = populations(
                mapOf(
                    "DESERTS" to (100 to 40),
                    "VERDANT_BASIN" to (90 to 80)
                )
            ),
            territories = listOf(
                TerritoryState(
                    regionId = "DESERTS",
                    controllerSectId = "sect_a",
                    contestedBySectId = "sect_b",
                    safety = 40
                ),
                TerritoryState(regionId = "VERDANT_BASIN", safety = 90)
            )
        )
        val (result, _) = MigrationEngine.tickYear(hero(ai), SeededRNG(2L))
        assertTrue(indexOf(result, "DESERTS") < 100)
        assertTrue(indexOf(result, "VERDANT_BASIN") > 90)
        assertTrue(result.expansion.ai.migrations.any {
            it.fromRegionId == "DESERTS" && it.reason == "WAR"
        })
    }

    @Test
    fun pressureAndAttractionReadingsPointTheRightWay() {
        val ai = famineAi()
        val deserts = ai.populations.first { it.regionId == "DESERTS" }
        val verdant = ai.populations.first { it.regionId == "VERDANT_BASIN" }
        assertTrue(
            MigrationEngine.regionPressure(ai, deserts) >
                MigrationEngine.regionPressure(ai, verdant)
        )
        assertTrue(
            MigrationEngine.regionAttraction(ai, verdant) >
                MigrationEngine.regionAttraction(ai, deserts)
        )
    }

    @Test
    fun flowIsBoundedAndRecordsCap() {
        val oldRecords = (0 until AiTuning.MAX_MIGRATIONS).map { i ->
            MigrationRecord(
                age = i,
                fromRegionId = "COASTS",
                toRegionId = "CENTRAL_PLAINS",
                households = 8,
                reason = "PROSPERITY"
            )
        }
        val ai = famineAi().copy(migrations = oldRecords)
        val before = ai.populations.associate {
            it.regionId to it.populationIndex
        }
        val (result, _) = MigrationEngine.tickYear(hero(ai), SeededRNG(3L))
        for (population in result.expansion.ai.populations) {
            val delta = population.populationIndex -
                before.getValue(population.regionId)
            assertTrue(
                "delta $delta for ${population.regionId} exceeds cap",
                abs(delta) <= AiTuning.MIGRATION_FLOW_MAX_PER_YEAR
            )
        }
        assertTrue(
            result.expansion.ai.migrations.size <= AiTuning.MAX_MIGRATIONS
        )
        assertTrue(result.expansion.ai.migrations.any {
            it.age == 30 && it.fromRegionId == "DESERTS"
        })
    }

    private fun linFamily(): FamilyAgentState = FamilyAgentState(
        familyId = "family:lin",
        surname = "Lin",
        regionId = "DESERTS",
        memberIds = listOf("npc_a", "npc_b"),
        stanceToPlayer = -40,
        honor = 65,
        resources = 45,
        cohesion = 70,
        reputation = -10,
        memories = listOf(
            AgentMemory(
                deedId = "deed_1", kind = DeedKind.BETRAYAL,
                valence = -70, salience = 80, age = 20,
                subjectId = "player"
            )
        ),
        alliedFamilyIds = listOf("family:ally"),
        feudFamilyIds = listOf("family:other")
    )

    @Test
    fun familyRelocatesWithMemoriesIntactPlayerFamilyStays() {
        val playerFamily = FamilyAgentState(
            familyId = FamilyAiSupport.PLAYER_FAMILY_ID,
            surname = "Hero",
            regionId = "DESERTS",
            memberIds = listOf("npc_hero")
        )
        val ai = famineAi().copy(
            families = listOf(playerFamily, linFamily())
        )
        val (result, effects) = MigrationEngine.tickYear(
            hero(ai), SeededRNG(4L)
        )
        val families = result.expansion.ai.families
            .associateBy { it.familyId }
        val moved = families.getValue("family:lin")
        assertEquals("VERDANT_BASIN", moved.regionId)
        // Everything but the seat travels intact.
        assertEquals(linFamily().copy(regionId = "VERDANT_BASIN"), moved)
        assertEquals(
            "DESERTS",
            families.getValue(FamilyAiSupport.PLAYER_FAMILY_ID).regionId
        )
        assertTrue(result.expansion.ai.migrations.any {
            it.familyId == "family:lin" &&
                it.fromRegionId == "DESERTS" &&
                it.toRegionId == "VERDANT_BASIN" &&
                // One house = one household, not member count.
                it.households == 1
        })
        assertTrue(effects.historyEntries.any {
            it.kind == "FAMILY_MIGRATION" && it.importance == 2
        })
    }

    @Test
    fun playerFamilyAloneIsNeverForcedToMove() {
        val playerFamily = FamilyAgentState(
            familyId = FamilyAiSupport.PLAYER_FAMILY_ID,
            surname = "Hero",
            regionId = "DESERTS",
            memberIds = listOf("npc_hero")
        )
        val ai = famineAi().copy(families = listOf(playerFamily))
        val (result, _) = MigrationEngine.tickYear(hero(ai), SeededRNG(5L))
        assertEquals(
            "DESERTS",
            result.expansion.ai.families.first().regionId
        )
        assertTrue(result.expansion.ai.migrations.none {
            it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
        })
    }

    @Test
    fun hundredYearSimStaysBoundedAndConserved() {
        var current = DisasterEngine.ensureSeeded(
            hero(AiCoreState(), age = 20),
            SeededRNG(9L)
        )
        val initialTotal = current.expansion.ai.populations
            .sumOf { it.populationIndex }
        repeat(100) { year ->
            val (next, _) = MigrationEngine.tickYear(
                current.copy(currentAge = 20 + year),
                SeededRNG(9L)
            )
            current = next
            assertTrue(current.expansion.ai.populations.all {
                it.populationIndex in
                    AiTuning.POPULATION_INDEX_MIN..
                    AiTuning.POPULATION_INDEX_MAX
            })
            assertTrue(
                current.expansion.ai.migrations.size <=
                    AiTuning.MAX_MIGRATIONS
            )
        }
        val finalTotal = current.expansion.ai.populations
            .sumOf { it.populationIndex }
        // Conserved exactly, bound clamp included.
        assertEquals(
            "total drifted $initialTotal -> $finalTotal",
            initialTotal, finalTotal
        )
    }

    @Test
    fun boundPinnedLoserCreatesNoPopulationFromNothing() {
        // DESERTS pinned at the floor under famine: it cannot
        // send, so would-be gainers must be trimmed back instead
        // of receiving people from nowhere.
        val ai = AiCoreState(
            populations = populations(
                mapOf(
                    "DESERTS" to (20 to 0),
                    "VERDANT_BASIN" to (90 to 90)
                )
            ),
            disasters = listOf(
                DisasterState(
                    id = "d1", kind = "FAMINE", regionId = "DESERTS",
                    severity = 90, phase = "ACTIVE", startedAge = 29,
                    yearsLeft = 2, forewarnedAge = 28
                )
            ),
            territories = listOf(
                TerritoryState(regionId = "VERDANT_BASIN", safety = 95),
                TerritoryState(regionId = "DESERTS", safety = 10)
            )
        )
        val beforeTotal = ai.populations.sumOf { it.populationIndex }
        val (result, _) = MigrationEngine.tickYear(
            hero(ai), SeededRNG(21L)
        )
        assertEquals(
            beforeTotal,
            result.expansion.ai.populations.sumOf { it.populationIndex }
        )
        assertTrue(result.expansion.ai.populations.all {
            it.populationIndex in 20..200
        })
    }

    @Test
    fun smallDriftRecordsAndGossipsNothing() {
        // Near-uniform world: flows stay under the record threshold.
        val ai = AiCoreState(
            populations = populations(
                mapOf("VERDANT_BASIN" to (100 to 54))
            )
        )
        val (result, effects) = MigrationEngine.tickYear(
            hero(ai), SeededRNG(22L)
        )
        assertTrue(result.expansion.ai.migrations.isEmpty())
        assertTrue(effects.gossipSeeds.isEmpty())
    }

    @Test
    fun tickIsDeterministic() {
        val (first, firstEffects) = MigrationEngine.tickYear(
            hero(famineAi()), SeededRNG(6L)
        )
        val (second, secondEffects) = MigrationEngine.tickYear(
            hero(famineAi()), SeededRNG(6L)
        )
        assertEquals(first, second)
        assertEquals(firstEffects, secondEffects)
    }
}
