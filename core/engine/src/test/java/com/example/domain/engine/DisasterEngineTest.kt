package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterState
import com.example.data.model.EraState
import com.example.data.model.FamilyAgentState
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.RegionId
import com.example.data.model.RegionPopulation
import com.example.data.model.SectAgentState
import com.example.data.model.Stats
import com.example.data.model.TerritoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP-B disaster engine: forewarning before impact, adjustment
 * directions, phase lifecycle + cooldown, the 3-disaster cap, era
 * weighting, relief, bounded player/family/sect strain, seeding,
 * and determinism.
 */
class DisasterEngineTest {

    private fun hero(
        ai: AiCoreState,
        age: Int = 30,
        region: RegionId = RegionId.CENTRAL_PLAINS,
        health: Int = 85
    ): Character {
        val base = Character(
            id = "disaster_hero", name = "بطل الكوارث", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 300, seed = 4242L,
            location = Location(region = region),
            stats = Stats(health = health)
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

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

    private fun disaster(
        id: String = "d1",
        kind: String = "FAMINE",
        regionId: String = "DESERTS",
        severity: Int = 60,
        phase: String = "WARNING",
        yearsLeft: Int = 1,
        startedAge: Int = 29
    ): DisasterState = DisasterState(
        id = id,
        kind = kind,
        regionId = regionId,
        severity = severity,
        phase = phase,
        startedAge = startedAge,
        yearsLeft = yearsLeft,
        forewarnedAge = startedAge
    )

    @Test
    fun ensureSeededSeedsEightRegionsIdempotentlyAndPreservesExisting() {
        val existing = RegionPopulation(
            regionId = "DESERTS", populationIndex = 77, prosperity = 41,
            lastMigrationAge = 12
        )
        val start = hero(AiCoreState(populations = listOf(existing)))
        val seeded = DisasterEngine.ensureSeeded(start, SeededRNG(7L))
        val pops = seeded.expansion.ai.populations
        assertEquals(8, pops.size)
        assertEquals(
            RegionId.activeRegions.map { it.name }.sorted(),
            pops.map { it.regionId }
        )
        assertTrue(pops.all { it.populationIndex in 20..200 })
        assertTrue(pops.all { it.prosperity in 0..100 })
        // Existing entry preserved exactly; seeding again is a no-op.
        assertEquals(existing, pops.first { it.regionId == "DESERTS" })
        val reseeded = DisasterEngine.ensureSeeded(seeded, SeededRNG(99L))
        assertEquals(seeded, reseeded)
    }

    @Test
    fun warningYearHasNoAdjustmentActiveYearDoes() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(disaster(yearsLeft = 2, severity = 60))
        )
        val (warned, warnEffects) = DisasterEngine.tickYear(
            hero(ai, age = 30), emptyList(), SeededRNG(1L)
        )
        // Still forewarning: no market adjustment, no damage yet.
        assertTrue(warnEffects.adjustments.priceDeltaPercent.isEmpty())
        assertTrue(warnEffects.adjustments.grainSupplyDelta.isEmpty())
        assertEquals(
            "WARNING",
            warned.expansion.ai.disasters.first().phase
        )
        assertEquals(50, warned.expansion.ai.populations
            .first { it.regionId == "DESERTS" }.prosperity)

        val (struck, strikeEffects) = DisasterEngine.tickYear(
            warned.copy(currentAge = 31), emptyList(), SeededRNG(1L)
        )
        assertEquals(
            "ACTIVE",
            struck.expansion.ai.disasters.first().phase
        )
        assertTrue(
            (strikeEffects.adjustments.grainSupplyDelta["DESERTS"] ?: 0) < 0
        )
        assertTrue(
            (strikeEffects.adjustments.priceDeltaPercent["DESERTS"] ?: 0) > 0
        )
        assertTrue(strikeEffects.historyEntries.any {
            it.kind == "DISASTER_STARTED" && it.importance == 2
        })
    }

    @Test
    fun famineCutsGrainAndLiftsPrices() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(severity = 70, phase = "ACTIVE", yearsLeft = 2)
            )
        )
        val (_, effects) = DisasterEngine.tickYear(
            hero(ai), emptyList(), SeededRNG(2L)
        )
        assertTrue((effects.adjustments.grainSupplyDelta["DESERTS"] ?: 0) < 0)
        assertTrue((effects.adjustments.priceDeltaPercent["DESERTS"] ?: 0) > 0)
    }

    @Test
    fun lifecycleEndsAndCooldownBlocksRespawn() {
        // Severity 30: 1 active year, 1 recovery year.
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(disaster(severity = 30, yearsLeft = 1))
        )
        val (struck, _) = DisasterEngine.tickYear(
            hero(ai, age = 30), emptyList(), SeededRNG(3L)
        )
        assertEquals(
            "RECOVERY",
            struck.expansion.ai.disasters.first { it.id == "d1" }.phase
        )
        val (ended, endEffects) = DisasterEngine.tickYear(
            struck.copy(currentAge = 31), emptyList(), SeededRNG(3L)
        )
        assertTrue(ended.expansion.ai.disasters.none { it.id == "d1" })
        assertTrue(endEffects.historyEntries.any {
            it.kind == "DISASTER_ENDED" && it.importance == 2
        })
        val history = ended.expansion.ai.worldHistory
        assertTrue(DisasterEngine.isOnCooldown(history, "DESERTS", 31))
        assertTrue(DisasterEngine.isOnCooldown(history, "DESERTS", 34))
        assertFalse(DisasterEngine.isOnCooldown(history, "DESERTS", 35))
        assertFalse(DisasterEngine.isOnCooldown(history, "COASTS", 31))
        // The cooldown is persisted on the population: pruning the
        // ended history line cannot lose it.
        val desertPop = ended.expansion.ai.populations
            .first { it.regionId == "DESERTS" }
        assertEquals(
            31 + DisasterEngine.COOLDOWN_YEARS,
            desertPop.disasterCooldownUntilAge
        )
        assertTrue(DisasterEngine.isOnCooldown(desertPop, 34))
        assertFalse(DisasterEngine.isOnCooldown(desertPop, 35))
        val pruned = ended.copy(
            expansion = ended.expansion.copy(
                ai = ended.expansion.ai.copy(worldHistory = emptyList())
            )
        )
        assertTrue(
            DisasterEngine.isOnCooldown(
                pruned.expansion.ai.populations
                    .first { it.regionId == "DESERTS" }, 34
            )
        )
    }

    @Test
    fun capOfThreeDisastersHolds() {
        val ai = AiCoreState(
            populations = populations(),
            era = EraState(
                kind = "TURMOIL", turmoilIndex = 100, prosperityIndex = 0
            ),
            disasters = listOf(
                disaster(id = "d1", regionId = "DESERTS"),
                disaster(id = "d2", kind = "FLOOD", regionId = "COASTS"),
                disaster(id = "d3", kind = "PLAGUE", regionId = "SOUTHERN_BORDER")
            )
        )
        val (result, _) = DisasterEngine.tickYear(
            hero(ai), emptyList(), SeededRNG(4L)
        )
        assertEquals(3, result.expansion.ai.disasters.size)
    }

    @Test
    fun turmoilSpawnsMoreThanProsperity() {
        val turmoil = EraState(
            kind = "TURMOIL", turmoilIndex = 50, prosperityIndex = 50
        )
        val prosperity = EraState(
            kind = "PROSPERITY", turmoilIndex = 50, prosperityIndex = 50
        )
        assertTrue(
            DisasterEngine.spawnWeightPermille(
                RegionId.DESERTS, DisasterKind.DROUGHT, turmoil
            ) > DisasterEngine.spawnWeightPermille(
                RegionId.DESERTS, DisasterKind.DROUGHT, prosperity
            )
        )
        for (region in RegionId.activeRegions) {
            assertTrue(
                DisasterEngine.totalSpawnWeightPermille(region, turmoil) >=
                    DisasterEngine.totalSpawnWeightPermille(region, prosperity)
            )
        }
        // Region profiles: ash wastes collapse mines, deserts dry,
        // the north freezes, the coasts flood.
        assertTrue(
            DisasterEngine.spawnWeightPermille(
                RegionId.ASHEN_WASTES, DisasterKind.MINE_COLLAPSE, turmoil
            ) > 0
        )
        assertEquals(
            0,
            DisasterEngine.spawnWeightPermille(
                RegionId.DESERTS, DisasterKind.FLOOD, turmoil
            )
        )
    }

    @Test
    fun spawnedDisasterIsForewarnedWithNoSameYearDamage() {
        var found = false
        for (seed in 1L..300L) {
            val ai = AiCoreState(
                era = EraState(
                    kind = "TURMOIL", turmoilIndex = 90, prosperityIndex = 10
                )
            )
            val (result, effects) = DisasterEngine.tickYear(
                hero(ai), emptyList(), SeededRNG(seed)
            )
            if (result.expansion.ai.disasters.isEmpty()) continue
            found = true
            assertTrue(
                result.expansion.ai.disasters.all { it.phase == "WARNING" }
            )
            assertTrue(effects.adjustments.priceDeltaPercent.isEmpty())
            assertTrue(effects.adjustments.grainSupplyDelta.isEmpty())
            assertTrue(effects.historyEntries.any {
                it.kind == "DISASTER_FOREWARNED" && it.importance == 2
            })
            assertTrue(effects.gossipSeeds.isNotEmpty())
            break
        }
        assertTrue("expected a spawn within 300 seeds", found)
    }

    @Test
    fun reliefSoftensSeverityAndLiftsProsperity() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(severity = 70, phase = "ACTIVE", yearsLeft = 3)
            )
        )
        val (result, effects) = DisasterEngine.applyRelief(
            hero(ai), "DESERTS", 40
        )
        val softened = result.expansion.ai.disasters.first()
        assertEquals(50, softened.severity)
        assertEquals(2, softened.yearsLeft)
        assertEquals(
            54,
            result.expansion.ai.populations
                .first { it.regionId == "DESERTS" }.prosperity
        )
        assertTrue(effects.historyEntries.any {
            it.kind == "DISASTER_RELIEF" && it.actorId == "player"
        })
        // No disaster there: unchanged.
        val (unchanged, empty) = DisasterEngine.applyRelief(
            hero(ai), "COASTS", 40
        )
        assertEquals(hero(ai), unchanged)
        assertTrue(empty.historyEntries.isEmpty())

        // Relief never RAISES severity below the floor.
        val mild = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(severity = 6, phase = "ACTIVE", yearsLeft = 2)
            )
        )
        val (relievedMild, _) = DisasterEngine.applyRelief(
            hero(mild), "DESERTS", 40
        )
        assertEquals(
            6, relievedMild.expansion.ai.disasters.first().severity
        )
    }

    @Test
    fun strainIsBoundedAndPlayerNeverKilledByDisaster() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(severity = 80, phase = "ACTIVE", yearsLeft = 2)
            ),
            families = listOf(
                FamilyAgentState(
                    familyId = "family:lin", surname = "Lin",
                    regionId = "DESERTS", resources = 50
                ),
                FamilyAgentState(
                    familyId = "family:poor", surname = "Poor",
                    regionId = "DESERTS", resources = 6
                )
            ),
            territories = listOf(
                TerritoryState(
                    regionId = "DESERTS", controllerSectId = "sect_a",
                    control = 60
                )
            ),
            sectAgents = listOf(
                SectAgentState(sectId = "sect_a", stability = 50)
            )
        )
        val (result, _) = DisasterEngine.tickYear(
            hero(ai, region = RegionId.DESERTS, health = 85),
            emptyList(),
            SeededRNG(5L)
        )
        assertTrue(result.isAlive)
        assertEquals(84, result.stats.health)
        val families = result.expansion.ai.families
            .associateBy { it.familyId }
        assertTrue(families.getValue("family:lin").resources in 5 until 50)
        assertEquals(5, families.getValue("family:poor").resources)
        val stability = result.expansion.ai.sectAgents.first().stability
        assertTrue(stability in 5 until 50)

        // Health floor: a frail player is pressured no further.
        val (frail, _) = DisasterEngine.tickYear(
            hero(ai, region = RegionId.DESERTS, health = 21),
            emptyList(),
            SeededRNG(5L)
        )
        assertEquals(20, frail.stats.health)
        assertTrue(frail.isAlive)
    }

    @Test
    fun longTurmoilSimRespectsCapAndBounds() {
        var current = hero(
            AiCoreState(
                era = EraState(
                    kind = "TURMOIL", turmoilIndex = 80, prosperityIndex = 20
                )
            ),
            age = 20
        )
        var forewarned = 0
        repeat(120) { year ->
            val (next, effects) = DisasterEngine.tickYear(
                current.copy(currentAge = 20 + year),
                emptyList(),
                SeededRNG(1234L)
            )
            current = next
            forewarned += effects.historyEntries
                .count { it.kind == "DISASTER_FOREWARNED" }
            assertTrue(current.expansion.ai.disasters.size <= 3)
            assertTrue(current.expansion.ai.populations.all {
                it.populationIndex in 20..200 && it.prosperity in 0..100
            })
            assertTrue(
                current.expansion.ai.worldHistory.size <=
                    AiTuning.MAX_WORLD_HISTORY
            )
        }
        assertTrue("turmoil century should forewarn disasters", forewarned > 0)
    }

    @Test
    fun unknownPhaseConvertsToFullWarningWithRecord() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(phase = "WEIRD", yearsLeft = 0, severity = 60)
            )
        )
        val (warned, effects) = DisasterEngine.tickYear(
            hero(ai, age = 30), emptyList(), SeededRNG(11L)
        )
        val converted = warned.expansion.ai.disasters
            .first { it.id == "d1" }
        assertEquals("WARNING", converted.phase)
        assertEquals(AiTuning.DISASTER_FOREWARN_YEARS, converted.yearsLeft)
        assertEquals(30, converted.forewarnedAge)
        assertTrue(effects.historyEntries.any {
            it.kind == "DISASTER_FOREWARNED" && it.regionId == "DESERTS"
        })
        // No damage in the warning year; it strikes next tick.
        assertTrue(effects.adjustments.priceDeltaPercent.isEmpty())
        val (struck, _) = DisasterEngine.tickYear(
            warned.copy(currentAge = 31), emptyList(), SeededRNG(11L)
        )
        assertEquals(
            "ACTIVE",
            struck.expansion.ai.disasters.first { it.id == "d1" }.phase
        )
    }

    @Test
    fun unknownKindRegionAndExcessDropWithEndedLines() {
        val ai = AiCoreState(
            populations = populations(),
            disasters = listOf(
                disaster(id = "bad_kind", kind = "METEOR"),
                disaster(id = "bad_region", regionId = "NOWHERE_LAND"),
                disaster(id = "d1", regionId = "DESERTS"),
                disaster(id = "d2", kind = "FLOOD", regionId = "COASTS"),
                disaster(
                    id = "d3", kind = "PLAGUE",
                    regionId = "SOUTHERN_BORDER"
                ),
                disaster(
                    id = "d4", kind = "DROUGHT",
                    regionId = "NORTHERN_PLAINS"
                )
            )
        )
        val (result, effects) = DisasterEngine.tickYear(
            hero(ai, age = 30), emptyList(), SeededRNG(12L)
        )
        assertTrue(result.expansion.ai.disasters.size <= 3)
        assertTrue(result.expansion.ai.disasters.none {
            it.id == "bad_kind" || it.id == "bad_region"
        })
        // Nothing vanished silently: ended lines for both unknown
        // entries and the over-cap excess.
        val ended = effects.historyEntries
            .filter { it.kind == "DISASTER_ENDED" }
        assertTrue("ended lines: $ended", ended.size >= 3)
        assertTrue(ended.any { it.regionId == "DESERTS" })
        assertTrue(ended.any { it.regionId == "" })
        // Dropped known-region disaster stamps the cooldown.
        assertEquals(
            30 + DisasterEngine.COOLDOWN_YEARS,
            result.expansion.ai.populations
                .first { it.regionId == "DESERTS" }
                .disasterCooldownUntilAge
        )
    }

    @Test
    fun tickIsDeterministic() {
        val ai = AiCoreState(
            era = EraState(
                kind = "TURMOIL", turmoilIndex = 70, prosperityIndex = 30
            )
        )
        val (first, firstEffects) = DisasterEngine.tickYear(
            hero(ai), emptyList(), SeededRNG(777L)
        )
        val (second, secondEffects) = DisasterEngine.tickYear(
            hero(ai), emptyList(), SeededRNG(777L)
        )
        assertEquals(first, second)
        assertEquals(firstEffects, secondEffects)
    }
}
