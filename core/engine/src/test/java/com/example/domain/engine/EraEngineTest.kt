package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DisasterState
import com.example.data.model.EraKind
import com.example.data.model.EraState
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.RegionId
import com.example.data.model.RegionPopulation
import com.example.data.model.SectAgentState
import com.example.data.model.TerritoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP-C eras: old-save seeding from world state, scheduled and
 * forced turns with EraRecord + importance-3 history, transition
 * weight direction, read-only era weights, deterministic
 * trilingual naming, and bounded 300-year simulations (calm and
 * at war) with caps and length bands holding.
 */
class EraEngineTest {

    private fun hero(ai: AiCoreState, age: Int = 30): Character {
        val base = Character(
            id = "era_hero", name = "بطل العصور", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 400, seed = 777L,
            location = Location(region = RegionId.JADE_ARCHIPELAGO),
            sectId = "sect_hero"
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun warAi(era: EraState): AiCoreState = AiCoreState(
        era = era,
        diplomacy = mapOf(
            "sect_a|sect_b" to -90,
            "sect_a|sect_c" to -85,
            "sect_b|sect_c" to -80
        ),
        territories = listOf(
            TerritoryState(
                regionId = "MOUNTAINS", controllerSectId = "sect_a",
                control = 40, contestedBySectId = "sect_b"
            ),
            TerritoryState(
                regionId = "DESERTS", controllerSectId = "sect_b",
                control = 35, contestedBySectId = "sect_c"
            )
        ),
        disasters = listOf(
            DisasterState(
                id = "d1", kind = "DROUGHT", regionId = "DESERTS",
                severity = 70, phase = "ACTIVE", startedAge = 38,
                yearsLeft = 2
            )
        ),
        populations = listOf(
            RegionPopulation(
                regionId = "DESERTS", populationIndex = 70,
                prosperity = 25
            )
        ),
        sectAgents = listOf(
            SectAgentState(sectId = "sect_a", aggression = 90),
            SectAgentState(sectId = "sect_b", aggression = 85)
        )
    )

    // ------------------------------------------------------------- seeding

    @Test
    fun oldSaveSeedsProsperityEraInCalmWorld() {
        val seeded = EraEngine.ensureSeeded(
            hero(AiCoreState(), age = 30), SeededRNG(42L)
        )
        val era = seeded.expansion.ai.era
        assertEquals(EraKind.PROSPERITY.name, era.kind)
        // Backdated: the seeded era was already underway, so the
        // dawn gate (2y window) stays shut.
        assertEquals(30 - EraEngine.SEEDED_ERA_BACKDATE_YEARS, era.startedAge)
        assertFalse(AiPhase3Eligibility.eraJustBegan(seeded))
        assertTrue(
            era.endsAge - era.startedAge in
                AiTuning.ERA_MIN_YEARS..AiTuning.ERA_MAX_YEARS
        )
        assertTrue(era.turmoilIndex in 0..100)
        assertTrue(era.prosperityIndex in 0..100)
    }

    @Test
    fun oldSaveSeedsTurmoilEraWhenWorldAtWar() {
        val seeded = EraEngine.ensureSeeded(
            hero(warAi(EraState()), age = 40), SeededRNG(42L)
        )
        val era = seeded.expansion.ai.era
        assertEquals(EraKind.TURMOIL.name, era.kind)
        assertEquals(40 - EraEngine.SEEDED_ERA_BACKDATE_YEARS, era.startedAge)
        assertTrue(
            era.endsAge - era.startedAge in
                AiTuning.ERA_MIN_YEARS..AiTuning.ERA_MAX_YEARS
        )
        assertTrue(era.turmoilIndex >= 85)
    }

    @Test
    fun oldSaveSeedsTurmoilEraOnActiveDisasterAlone() {
        val ai = AiCoreState(
            disasters = listOf(
                DisasterState(
                    id = "d1", kind = "FLOOD", regionId = "COASTS",
                    severity = 60, phase = "ACTIVE", startedAge = 29,
                    yearsLeft = 1
                )
            )
        )
        val seeded = EraEngine.ensureSeeded(hero(ai), SeededRNG(7L))
        assertEquals(
            EraKind.TURMOIL.name, seeded.expansion.ai.era.kind
        )
    }

    @Test
    fun ensureSeededLeavesScheduledEraUntouched() {
        val era = EraState(
            kind = "RECOVERY", startedAge = 10, endsAge = 55,
            nameSeed = 123, turmoilIndex = 20, prosperityIndex = 60
        )
        val character = hero(AiCoreState(era = era))
        val seeded = EraEngine.ensureSeeded(character, SeededRNG(1L))
        assertEquals(era, seeded.expansion.ai.era)
    }

    @Test
    fun seedFromChronicleRunsEvenWhenEraAlreadyScheduled() {
        // A save whose era is already scheduled (endsAge set) must
        // still import its importance-3 chronicle into world
        // history — scheduling is not a reason to skip the import.
        val ai = AiCoreState(
            era = EraState(
                kind = "PROSPERITY", nameSeed = 3,
                startedAge = 10, endsAge = 55,
                prosperityIndex = 60, turmoilIndex = 40
            ),
            chronicle = listOf(
                ChronicleEntry(
                    age = 18, kind = "SECT_WAR", actorId = "sect_a",
                    textEn = "A great war.", textAr = "حرب كبرى.",
                    textZh = "一场大战。", importance = 3
                )
            )
        )
        val seeded = EraEngine.ensureSeeded(hero(ai), SeededRNG(5L))
        assertTrue(seeded.expansion.ai.worldHistory.any {
            it.kind == "SECT_WAR" && it.age == 18
        })
        // The scheduled era itself is untouched.
        assertEquals(55, seeded.expansion.ai.era.endsAge)
        assertEquals("PROSPERITY", seeded.expansion.ai.era.kind)
    }

    @Test
    fun seedingTickDoesNotAlsoTurnTheNewEra() {
        val (result, effects) = EraEngine.tickYear(
            hero(warAi(EraState()), age = 40), SeededRNG(42L)
        )
        assertEquals(EraKind.TURMOIL.name, result.expansion.ai.era.kind)
        assertTrue(result.expansion.ai.eraHistory.isEmpty())
        assertTrue(effects.historyEntries.isEmpty())
        assertTrue(effects.gossipSeeds.isEmpty())
    }

    // ------------------------------------------------------------- turns

    @Test
    fun transitionAtEndsAgeRecordsEraAndPermanentHistory() {
        val era = EraState(
            kind = "PROSPERITY", startedAge = 0, endsAge = 40,
            nameSeed = 99, turmoilIndex = 10, prosperityIndex = 70
        )
        val (result, effects) = EraEngine.tickYear(
            hero(AiCoreState(era = era), age = 40), SeededRNG(5L)
        )
        val ai = result.expansion.ai
        assertEquals(1, ai.eraHistory.size)
        val record = ai.eraHistory.single()
        assertEquals("PROSPERITY", record.kind)
        assertEquals(0, record.startedAge)
        assertEquals(40, record.endedAge)
        assertEquals(99, record.nameSeed)
        assertNotEquals("PROSPERITY", ai.era.kind)
        assertEquals(40, ai.era.startedAge)
        assertTrue(
            ai.era.endsAge - ai.era.startedAge in
                AiTuning.ERA_MIN_YEARS..AiTuning.ERA_MAX_YEARS
        )
        val entry = effects.historyEntries.single()
        assertEquals("ERA_TURNED", entry.kind)
        assertEquals(3, entry.importance)
        assertEquals(ai.era.kind, entry.eraKind)
        assertTrue(entry.textEn.isNotBlank())
        assertTrue(entry.textAr.isNotBlank())
        assertTrue(entry.textZh.isNotBlank())
        assertEquals(listOf(entry), ai.worldHistory)
        assertEquals(1, effects.gossipSeeds.size)
        assertEquals(1, effects.salientCount)
    }

    @Test
    fun extremeTurmoilForcesEarlyTurmoilTurn() {
        val era = EraState(
            kind = "PROSPERITY", startedAge = 20, endsAge = 80,
            nameSeed = 3, turmoilIndex = 90, prosperityIndex = 30
        )
        val (result, effects) = EraEngine.tickYear(
            hero(warAi(era), age = 40), SeededRNG(5L)
        )
        val ai = result.expansion.ai
        assertEquals(EraKind.TURMOIL.name, ai.era.kind)
        assertEquals(40, ai.era.startedAge)
        // Turned 40 years before its scheduled end.
        assertEquals(40, ai.eraHistory.single().endedAge)
        assertEquals(3, effects.historyEntries.single().importance)
    }

    @Test
    fun youngEraCannotBeForcedToTurn() {
        val era = EraState(
            kind = "PROSPERITY", startedAge = 38, endsAge = 80,
            nameSeed = 3, turmoilIndex = 95, prosperityIndex = 30
        )
        val (result, _) = EraEngine.tickYear(
            hero(warAi(era), age = 40), SeededRNG(5L)
        )
        assertEquals(
            EraKind.PROSPERITY.name, result.expansion.ai.era.kind
        )
        assertTrue(result.expansion.ai.eraHistory.isEmpty())
    }

    @Test
    fun calmRecoveryTurnsEarlyToProsperity() {
        val era = EraState(
            kind = "RECOVERY", startedAge = 10, endsAge = 70,
            nameSeed = 8, turmoilIndex = 5, prosperityIndex = 90
        )
        val ai = AiCoreState(
            era = era,
            populations = listOf(
                RegionPopulation(
                    regionId = "COASTS", populationIndex = 130,
                    prosperity = 95
                )
            )
        )
        val (result, _) = EraEngine.tickYear(hero(ai, age = 40), SeededRNG(5L))
        assertEquals(
            EraKind.PROSPERITY.name, result.expansion.ai.era.kind
        )
        assertEquals(40, result.expansion.ai.eraHistory.single().endedAge)
    }

    @Test
    fun indicesDriftBoundedTowardWorldReading() {
        val era = EraState(
            kind = "PROSPERITY", startedAge = 20, endsAge = 80,
            nameSeed = 3, turmoilIndex = 0, prosperityIndex = 100
        )
        val (result, effects) = EraEngine.tickYear(
            hero(warAi(era), age = 40), SeededRNG(5L)
        )
        val drifted = result.expansion.ai.era
        assertEquals(
            EraEngine.INDEX_MAX_DRIFT_PER_YEAR, drifted.turmoilIndex
        )
        assertEquals(
            100 - EraEngine.INDEX_MAX_DRIFT_PER_YEAR,
            drifted.prosperityIndex
        )
        assertTrue(effects.historyEntries.isEmpty())
    }

    // ------------------------------------------------------------- weights

    @Test
    fun transitionWeightsFollowDocumentedDirection() {
        val turmoil = EraEngine.transitionWeights(
            EraState(kind = "TURMOIL", startedAge = 0, endsAge = 40),
            age = 40, avgSectAggression = 50, warPairs = 0
        )
        assertEquals(0, turmoil[EraKind.TURMOIL])
        assertTrue(
            turmoil.getValue(EraKind.RECOVERY) >
                turmoil.getValue(EraKind.STAGNATION)
        )
        assertTrue(
            turmoil.getValue(EraKind.STAGNATION) >
                turmoil.getValue(EraKind.PROSPERITY)
        )

        val recovery = EraEngine.transitionWeights(
            EraState(
                kind = "RECOVERY", startedAge = 0, endsAge = 40,
                prosperityIndex = 60
            ),
            age = 40, avgSectAggression = 50, warPairs = 0
        )
        assertEquals(
            EraKind.PROSPERITY,
            recovery.maxByOrNull { it.value }?.key
        )

        // Long peace + aggressive sects: turmoil likelier than in
        // a short, calm prosperity.
        val longHot = EraEngine.transitionWeights(
            EraState(
                kind = "PROSPERITY", startedAge = 0, endsAge = 55,
                turmoilIndex = 30, prosperityIndex = 70
            ),
            age = 55, avgSectAggression = 90, warPairs = 0
        )
        val shortCalm = EraEngine.transitionWeights(
            EraState(
                kind = "PROSPERITY", startedAge = 20, endsAge = 50,
                turmoilIndex = 5, prosperityIndex = 70
            ),
            age = 50, avgSectAggression = 40, warPairs = 0
        )
        assertTrue(
            longHot.getValue(EraKind.TURMOIL) >
                shortCalm.getValue(EraKind.TURMOIL)
        )
        assertEquals(0, longHot[EraKind.RECOVERY])

        // Low prosperity + low turmoil: stagnation boosted.
        val thinning = EraEngine.transitionWeights(
            EraState(
                kind = "PROSPERITY", startedAge = 0, endsAge = 40,
                turmoilIndex = 10, prosperityIndex = 30
            ),
            age = 40, avgSectAggression = 40, warPairs = 0
        )
        val rich = EraEngine.transitionWeights(
            EraState(
                kind = "PROSPERITY", startedAge = 0, endsAge = 40,
                turmoilIndex = 10, prosperityIndex = 80
            ),
            age = 40, avgSectAggression = 40, warPairs = 0
        )
        assertTrue(
            thinning.getValue(EraKind.STAGNATION) >
                rich.getValue(EraKind.STAGNATION)
        )
    }

    @Test
    fun readOnlyWeightsPointTheDocumentedWay() {
        fun era(kind: EraKind) = EraState(
            kind = kind.name, startedAge = 0, endsAge = 40,
            turmoilIndex = 50, prosperityIndex = 50
        )
        val turmoil = era(EraKind.TURMOIL)
        val prosperity = era(EraKind.PROSPERITY)
        val stagnation = era(EraKind.STAGNATION)
        val recovery = era(EraKind.RECOVERY)

        assertTrue(
            EraEngine.directorTensionDelta(turmoil) >
                EraEngine.directorTensionDelta(stagnation)
        )
        assertTrue(
            EraEngine.directorTensionDelta(stagnation) >
                EraEngine.directorTensionDelta(recovery)
        )
        assertTrue(
            EraEngine.directorTensionDelta(recovery) >
                EraEngine.directorTensionDelta(prosperity)
        )
        assertTrue(EraEngine.directorTensionDelta(turmoil) > 0)
        assertTrue(EraEngine.directorTensionDelta(prosperity) < 0)

        // Disaster frequency has one source: DisasterEngine.
        assertTrue(DisasterEngine.eraFactorPermille(turmoil) > 1000)
        assertTrue(DisasterEngine.eraFactorPermille(prosperity) < 1000)
        assertTrue(
            DisasterEngine.eraFactorPermille(turmoil) >
                DisasterEngine.eraFactorPermille(stagnation)
        )

        assertEquals(
            EraKind.TURMOIL,
            EraKind.entries.maxByOrNull {
                EraEngine.sectAggressionTargetShift(era(it))
            }
        )
        assertEquals(
            EraKind.RECOVERY,
            EraKind.entries.minByOrNull {
                EraEngine.sectAggressionTargetShift(era(it))
            }
        )

        assertEquals(
            EraKind.TURMOIL,
            EraKind.entries.maxByOrNull {
                EraEngine.marketVolatilityPermille(era(it))
            }
        )
        assertEquals(
            EraKind.STAGNATION,
            EraKind.entries.minByOrNull {
                EraEngine.marketVolatilityPermille(era(it))
            }
        )
    }

    // ------------------------------------------------------------- naming

    @Test
    fun eraNamesAreDeterministicTrilingualAndVaried() {
        val era = EraState(
            kind = "TURMOIL", startedAge = 0, endsAge = 40,
            nameSeed = 4242
        )
        val first = EraEngine.eraName(era)
        assertEquals(first, EraEngine.eraName(era))
        assertTrue(first.first.isNotBlank())
        assertTrue(first.second.isNotBlank())
        assertTrue(first.third.isNotBlank())
        // Different kinds name differently at the same seed.
        val names = EraKind.entries
            .map { EraEngine.eraName(it, 4242).first }
        assertEquals(names.size, names.distinct().size)
        // Seeds vary the name within a kind.
        val varied = (0..40)
            .map { EraEngine.eraName(EraKind.PROSPERITY, it).first }
            .distinct()
        assertTrue(varied.size > 5)
        // No forbidden vocabulary in any generated name.
        val forbidden = listOf(
            "god", "divine", "heaven", "deity", "إله", "الله", "神"
        )
        for (kind in EraKind.entries) {
            for (seed in 0..60) {
                val (en, ar, zh) = EraEngine.eraName(kind, seed)
                val all = "$en $ar $zh".lowercase()
                for (word in forbidden) {
                    assertTrue(
                        "$kind/$seed contains $word: $all",
                        word !in all
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------- sims

    @Test
    fun calmThreeHundredYearSimTurnsErasWithinBands() {
        var character = hero(AiCoreState(), age = 0)
        val rng = SeededRNG(2026L)
        for (age in 0..300) {
            character = EraEngine.tickYear(
                character.copy(currentAge = age),
                rng.fork("era-$age")
            ).first
            val ai = character.expansion.ai
            assertTrue(ai.eraHistory.size <= AiTuning.MAX_ERA_HISTORY)
            assertTrue(
                ai.worldHistory.size <= AiTuning.MAX_WORLD_HISTORY
            )
            assertTrue(ai.era.turmoilIndex in 0..100)
            assertTrue(ai.era.prosperityIndex in 0..100)
        }
        val ai = character.expansion.ai
        assertTrue(
            "expected >=2 finished eras, got ${ai.eraHistory.size}",
            ai.eraHistory.size >= 2
        )
        // Calm world: no forced turns, every finished era ran its
        // full seeded length inside the band.
        for (record in ai.eraHistory) {
            assertTrue(
                "era length ${record.endedAge - record.startedAge}",
                record.endedAge - record.startedAge in
                    AiTuning.ERA_MIN_YEARS..AiTuning.ERA_MAX_YEARS
            )
        }
        val turns = ai.worldHistory.count { it.kind == "ERA_TURNED" }
        assertEquals(ai.eraHistory.size, turns)
        assertTrue(ai.worldHistory.all { it.importance == 3 })
    }

    @Test
    fun warThreeHundredYearSimStaysBounded() {
        val era = EraState(
            kind = "PROSPERITY", startedAge = 0, endsAge = 50,
            nameSeed = 1, turmoilIndex = 0, prosperityIndex = 60
        )
        var character = hero(warAi(era), age = 0)
        val rng = SeededRNG(99L)
        for (age in 0..300) {
            character = EraEngine.tickYear(
                character.copy(currentAge = age),
                rng.fork("era-war-$age")
            ).first
            val ai = character.expansion.ai
            assertTrue(ai.eraHistory.size <= AiTuning.MAX_ERA_HISTORY)
            assertTrue(
                ai.worldHistory.size <= AiTuning.MAX_WORLD_HISTORY
            )
            assertTrue(ai.era.turmoilIndex in 0..100)
            assertTrue(ai.era.prosperityIndex in 0..100)
        }
        val ai = character.expansion.ai
        assertTrue(ai.eraHistory.size >= 2)
        for (record in ai.eraHistory) {
            val length = record.endedAge - record.startedAge
            // Scheduled lengths sit in the band; the first era is
            // forced into TURMOIL early (documented exception),
            // but never before the forced minimum age.
            assertTrue(
                "era length $length",
                length in EraEngine.FORCED_MIN_ERA_YEARS..
                    AiTuning.ERA_MAX_YEARS
            )
        }
        // The opening prosperity was forced out early by turmoil
        // pressure, well before its scheduled 50-year end.
        val first = ai.eraHistory.first()
        assertEquals("PROSPERITY", first.kind)
        assertTrue(
            first.endedAge - first.startedAge < AiTuning.ERA_MIN_YEARS
        )
    }
}
