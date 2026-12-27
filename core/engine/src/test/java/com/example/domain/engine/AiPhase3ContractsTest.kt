package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.AiWorldAdjustments
import com.example.data.model.Character
import com.example.data.model.DisasterState
import com.example.data.model.EraRecord
import com.example.data.model.EraState
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.MarketState
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionId
import com.example.data.model.RegionPopulation
import com.example.data.model.TerritoryState
import com.example.data.model.WantedRecord
import com.example.data.model.WorldHistoryEntry
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 3 WP0 contract: additive save fields (a pre-expansion /
 * Phase 2 save loads and sanitizes with region, sect, reputation,
 * markets, and wanted untouched and the world fields defaulted),
 * the sanitizer clamps / dedupes / drops unknown regions and kinds,
 * history prune is importance-aware, caps hold, and heirAi carries
 * the world across a generation with rebased ages. Engine behavior
 * itself is covered by the Phase 3 worker tests.
 */
class AiPhase3ContractsTest {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val aiAdapter = moshi.adapter(AiCoreState::class.java)

    private fun hero(ai: AiCoreState, age: Int = 30): Character {
        val base = Character(
            id = "phase3_hero", name = "بطل العالم", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 200, seed = 888L,
            location = Location(region = RegionId.JADE_ARCHIPELAGO),
            sectId = "sect_hero"
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    /** Deliberately dirty Phase 3 state for the sanitizer. */
    private fun phase3Ai(): AiCoreState = AiCoreState(
        lastTickAge = 60,
        territories = listOf(
            TerritoryState(
                regionId = "MOUNTAINS", controllerSectId = "sect_a",
                control = 140, contestedBySectId = "sect_a",
                warExhaustion = -5, truceUntilAge = 70,
                lastChangeAge = 58, safety = 130, lawStrictness = -10
            ),
            // Canonical duplicate of the first entry: first wins.
            TerritoryState(
                regionId = "NORTHERN_PLAINS", controllerSectId = "sect_b",
                control = 55
            ),
            TerritoryState(regionId = "NOWHERE_LAND", control = 55),
            TerritoryState(
                regionId = "VERDANT_BASIN", controllerSectId = "sect_c",
                control = 55, contestedBySectId = "sect_d",
                warExhaustion = 30
            )
        ),
        disasters = listOf(
            DisasterState(
                id = "d1", kind = "DROUGHT", regionId = "FORESTS",
                severity = 140, phase = "active", startedAge = 58,
                yearsLeft = 99, forewarnedAge = 57
            ),
            // Duplicate id: first wins.
            DisasterState(
                id = "d1", kind = "FAMINE", regionId = "DESERTS",
                severity = 10
            ),
            DisasterState(id = "d2", kind = "METEOR", regionId = "DESERTS"),
            DisasterState(id = "d3", kind = "FLOOD", regionId = "NOWHERE_LAND"),
            DisasterState(
                id = "d4", kind = "PLAGUE", regionId = "COASTS",
                severity = 40, phase = "WEIRD", startedAge = 59
            )
        ),
        populations = listOf(
            RegionPopulation(
                regionId = "DESERTS", populationIndex = 500,
                prosperity = 140, lastMigrationAge = 59
            ),
            RegionPopulation(regionId = "DESERTS", populationIndex = 90),
            RegionPopulation(
                regionId = "COASTS", populationIndex = 5, prosperity = -1
            ),
            RegionPopulation(regionId = "NOWHERE_LAND")
        ),
        era = EraState(
            kind = "CHAOS", startedAge = 40, endsAge = 30, nameSeed = 7,
            turmoilIndex = 140, prosperityIndex = -5
        ),
        eraHistory = listOf(
            EraRecord(
                kind = "TURMOIL", startedAge = 10, endedAge = 35,
                nameSeed = 3
            ),
            EraRecord(kind = "BOGUS", startedAge = 0, endedAge = 10),
            EraRecord(
                kind = "TURMOIL", startedAge = 10, endedAge = 35,
                nameSeed = 3
            )
        ),
        worldHistory = listOf(
            WorldHistoryEntry(
                age = 55, kind = "territory_taken",
                regionId = "MOUNTAINS", actorId = "sect_a",
                eraKind = "TURMOIL", textEn = "The north changed hands.",
                importance = 9
            ),
            WorldHistoryEntry(
                age = 56, kind = "OMENS", regionId = "NOWHERE_LAND",
                eraKind = "CHAOS", textAr = "ظهرت علامات غريبة.",
                importance = 0
            ),
            WorldHistoryEntry(age = 57, kind = "SILENT", importance = 3)
        ),
        migrations = listOf(
            MigrationRecord(
                age = 59, fromRegionId = "MOUNTAINS",
                toRegionId = "COASTS", familyId = "fam_lin",
                households = 99_999, reason = "disaster"
            ),
            MigrationRecord(
                age = 59, fromRegionId = "COASTS", toRegionId = "COASTS",
                households = 5, reason = "WAR"
            ),
            MigrationRecord(
                age = 59, fromRegionId = "NOWHERE_LAND",
                toRegionId = "COASTS", households = 5, reason = "WAR"
            )
        )
    )

    @Test
    fun oldJsonWithoutPhase3FieldsLoadsAndSanitizesUntouched() {
        // A Phase 2 save: no territories/disasters/populations/era/
        // eraHistory/worldHistory/migrations keys at all.
        val json = """
            {"aiVersion":1,"npcAgents":[],"sectAgents":[],"diplomacy":{},
             "deeds":[],"audienceReputation":{"LOCAL_CITY":25},
             "scheduled":[],"director":{"tension":30},"chronicle":[],
             "lastTickAge":41,"templateLastFiredAge":{},
             "families":[],"kinLinks":[],
             "markets":[{"regionId":"VERDANT_BASIN","taxPercent":7}],
             "wanted":[{"regionId":"JADE_ARCHIPELAGO",
                        "authorityId":"CITY_GUARD","heat":40}],
             "crimeCases":[]}
        """.trimIndent()
        val loaded = aiAdapter.fromJson(json)
        assertNotNull(loaded)
        assertTrue(loaded!!.territories.isEmpty())
        assertTrue(loaded.disasters.isEmpty())
        assertTrue(loaded.populations.isEmpty())
        assertEquals(EraState(), loaded.era)
        assertTrue(loaded.eraHistory.isEmpty())
        assertTrue(loaded.worldHistory.isEmpty())
        assertTrue(loaded.migrations.isEmpty())

        val cleaned = AiSanitizer.sanitize(hero(loaded))
        // Region / sect / reputation / markets / wanted preserved.
        assertEquals(RegionId.JADE_ARCHIPELAGO, cleaned.location.region)
        assertEquals("sect_hero", cleaned.sectId)
        assertEquals(25, cleaned.expansion.ai.audienceReputation["LOCAL_CITY"])
        assertEquals(
            listOf("VERDANT_BASIN"),
            cleaned.expansion.ai.markets.map { it.regionId }
        )
        assertEquals(7, cleaned.expansion.ai.markets.single().taxPercent)
        assertEquals(
            listOf("JADE_ARCHIPELAGO"),
            cleaned.expansion.ai.wanted.map { it.regionId }
        )
        assertEquals(40, cleaned.expansion.ai.wanted.single().heat)
        // World fields still default empty after sanitize.
        assertTrue(cleaned.expansion.ai.territories.isEmpty())
        assertTrue(cleaned.expansion.ai.disasters.isEmpty())
        assertTrue(cleaned.expansion.ai.populations.isEmpty())
        assertEquals(EraState(), cleaned.expansion.ai.era)
        assertTrue(cleaned.expansion.ai.eraHistory.isEmpty())
        assertTrue(cleaned.expansion.ai.worldHistory.isEmpty())
        assertTrue(cleaned.expansion.ai.migrations.isEmpty())
    }

    @Test
    fun phase3StateRoundTripsThroughMoshi() {
        val ai = AiSanitizer.sanitize(phase3Ai(), hero(phase3Ai()))
        val restored = aiAdapter.fromJson(aiAdapter.toJson(ai))
        assertEquals(ai, restored)
    }

    @Test
    fun sanitizerClampsDedupesDropsUnknownAndIsIdempotent() {
        val cleaned = AiSanitizer.sanitize(hero(phase3Ai())).expansion.ai

        // Legacy region canonicalizes, first duplicate wins, unknown
        // region drops, scales clamp, self-contest clears.
        assertEquals(
            listOf("NORTHERN_PLAINS", "VERDANT_BASIN"),
            cleaned.territories.map { it.regionId }
        )
        val north = cleaned.territories.first()
        assertEquals("sect_a", north.controllerSectId)
        assertEquals(100, north.control)
        assertEquals("", north.contestedBySectId)
        assertEquals(0, north.warExhaustion)
        assertEquals(100, north.safety)
        assertEquals(0, north.lawStrictness)
        assertEquals("sect_d", cleaned.territories.last().contestedBySectId)

        // Unknown kind / region drop WITH ended lines (below),
        // duplicate id first-wins, unknown phase converts to
        // WARNING with a full forewarning year still to run.
        assertEquals(listOf("d1", "d4"), cleaned.disasters.map { it.id })
        val drought = cleaned.disasters.first()
        assertEquals("SOUTHERN_BORDER", drought.regionId)
        assertEquals(100, drought.severity)
        assertEquals("ACTIVE", drought.phase)
        assertEquals(20, drought.yearsLeft)
        assertEquals("WARNING", cleaned.disasters.last().phase)
        assertEquals(
            AiTuning.DISASTER_FOREWARN_YEARS + 1,
            cleaned.disasters.last().yearsLeft
        )
        assertEquals(30, cleaned.disasters.last().forewarnedAge)

        assertEquals(
            listOf("COASTS", "DESERTS"),
            cleaned.populations.map { it.regionId }
        )
        val desert = cleaned.populations.last()
        assertEquals(AiTuning.POPULATION_INDEX_MAX, desert.populationIndex)
        assertEquals(100, desert.prosperity)
        // The dropped METEOR disaster stamps DESERTS cooldown.
        assertEquals(
            30 + DisasterEngine.COOLDOWN_YEARS,
            desert.disasterCooldownUntilAge
        )
        assertEquals(
            AiTuning.POPULATION_INDEX_MIN,
            cleaned.populations.first().populationIndex
        )
        assertEquals(0, cleaned.populations.first().prosperity)

        // Unknown era kind reads as PROSPERITY; end before start
        // reschedules preserving identity (nameSeed kept), so
        // EraEngine never reseeds over it; indices clamp.
        assertEquals("PROSPERITY", cleaned.era.kind)
        assertEquals(40, cleaned.era.startedAge)
        assertEquals(40 + AiTuning.ERA_MIN_YEARS, cleaned.era.endsAge)
        assertEquals(7, cleaned.era.nameSeed)
        assertEquals(100, cleaned.era.turmoilIndex)
        assertEquals(0, cleaned.era.prosperityIndex)

        // Unknown era record drops; exact duplicate collapses.
        assertEquals(1, cleaned.eraHistory.size)
        assertEquals("TURMOIL", cleaned.eraHistory.single().kind)

        // Textless history drops; unknown region/eraKind read "";
        // importance clamps to 1..3. The two dropped disasters
        // left DISASTER_ENDED lines instead of vanishing.
        assertEquals(4, cleaned.worldHistory.size)
        assertEquals(
            2,
            cleaned.worldHistory.count { it.kind == "DISASTER_ENDED" }
        )
        val taken = cleaned.worldHistory
            .first { it.kind == "TERRITORY_TAKEN" }
        assertEquals("TERRITORY_TAKEN", taken.kind)
        assertEquals("NORTHERN_PLAINS", taken.regionId)
        assertEquals("TURMOIL", taken.eraKind)
        assertEquals(3, taken.importance)
        val omens = cleaned.worldHistory.last()
        assertEquals("", omens.regionId)
        assertEquals("", omens.eraKind)
        assertEquals(1, omens.importance)

        // Same-region and unknown-region migrations drop.
        val migration = cleaned.migrations.single()
        assertEquals("NORTHERN_PLAINS", migration.fromRegionId)
        assertEquals("COASTS", migration.toRegionId)
        assertEquals(10_000, migration.households)
        assertEquals("DISASTER", migration.reason)

        val again = AiSanitizer.sanitize(hero(cleaned)).expansion.ai
        assertEquals(cleaned, again)
    }

    @Test
    fun historyPruneKeepsImportanceThreeThenNewest() {
        val talk = (0..189).map { age ->
            WorldHistoryEntry(
                age = age, kind = "TALK", textEn = "talk $age",
                importance = 1
            )
        }
        val permanent = (0..9).map { age ->
            WorldHistoryEntry(
                age = age, kind = "PERMANENT", textEn = "perm $age",
                importance = 3
            )
        }
        val cleaned = AiSanitizer.sanitize(
            hero(AiCoreState(worldHistory = talk + permanent))
        ).expansion.ai
        assertEquals(AiCoreState.MAX_WORLD_HISTORY, cleaned.worldHistory.size)
        // Every permanent entry survives the flood of talk.
        assertEquals(
            10, cleaned.worldHistory.count { it.importance == 3 }
        )
        // The talk that survives is the newest 150 (ages 40..189).
        val talkAges = cleaned.worldHistory
            .filter { it.importance == 1 }.map { it.age }
        assertEquals(150, talkAges.size)
        assertEquals(40, talkAges.min())
        assertEquals(189, talkAges.max())
    }

    @Test
    fun capsAreEnforced() {
        val regions = RegionId.activeRegions.map { it.name }
        val bloated = AiCoreState(
            territories = regions.map { TerritoryState(regionId = it) } +
                TerritoryState(regionId = "MOUNTAINS", control = 99),
            disasters = (1..6).map { i ->
                DisasterState(
                    id = "d$i", kind = "DROUGHT", regionId = "DESERTS",
                    severity = i * 10, phase = "ACTIVE", startedAge = i
                )
            },
            populations = regions.map { RegionPopulation(regionId = it) } +
                RegionPopulation(regionId = "FORESTS"),
            eraHistory = (0..19).map { i ->
                EraRecord(
                    kind = "PROSPERITY", startedAge = i * 10,
                    endedAge = i * 10 + 5, nameSeed = i
                )
            },
            migrations = (0..49).map { age ->
                MigrationRecord(
                    age = age, fromRegionId = "DESERTS",
                    toRegionId = "COASTS", households = 1,
                    reason = "WAR"
                )
            }
        )
        val cleaned = AiSanitizer.sanitize(hero(bloated)).expansion.ai
        assertEquals(AiCoreState.MAX_TERRITORIES, cleaned.territories.size)
        assertEquals(regions.sorted(), cleaned.territories.map { it.regionId })
        assertEquals(
            AiCoreState.MAX_ACTIVE_DISASTERS, cleaned.disasters.size
        )
        // The gravest disasters survive the cap.
        assertEquals(
            listOf(40, 50, 60),
            cleaned.disasters.map { it.severity }.sorted()
        )
        assertEquals(AiCoreState.MAX_POPULATIONS, cleaned.populations.size)
        assertEquals(AiCoreState.MAX_ERA_HISTORY, cleaned.eraHistory.size)
        // The most recently ended eras survive.
        assertEquals(85, cleaned.eraHistory.minOf { it.endedAge })
        assertEquals(195, cleaned.eraHistory.maxOf { it.endedAge })
        assertEquals(AiCoreState.MAX_MIGRATIONS, cleaned.migrations.size)
        assertEquals(10, cleaned.migrations.minOf { it.age })
        assertEquals(49, cleaned.migrations.maxOf { it.age })
        // Over-cap excess disasters left ended lines + cooldown.
        assertEquals(
            3,
            cleaned.worldHistory.count { it.kind == "DISASTER_ENDED" }
        )
        assertEquals(
            30 + DisasterEngine.COOLDOWN_YEARS,
            cleaned.populations.first { it.regionId == "DESERTS" }
                .disasterCooldownUntilAge
        )
        assertEquals(cleaned, AiSanitizer.sanitize(hero(cleaned)).expansion.ai)
    }

    @Test
    fun heirAiCarriesWorldWithRebasedAges() {
        val parent = AiCoreState(
            lastTickAge = 60,
            markets = listOf(MarketState(regionId = "DESERTS")),
            wanted = listOf(
                WantedRecord(
                    regionId = "DESERTS", authorityId = "CITY_GUARD",
                    heat = 30
                )
            ),
            territories = listOf(
                TerritoryState(
                    regionId = "CENTRAL_PLAINS",
                    controllerSectId = "sect_a", control = 70,
                    contestedBySectId = "sect_b", warExhaustion = 40,
                    truceUntilAge = 66, truceSettledAge = 58,
                    lastChangeAge = 55,
                    safety = 60, lawStrictness = 55
                )
            ),
            disasters = listOf(
                DisasterState(
                    id = "d1", kind = "DROUGHT", regionId = "DESERTS",
                    severity = 70, phase = "ACTIVE", startedAge = 58,
                    yearsLeft = 2, forewarnedAge = 57
                )
            ),
            populations = listOf(
                RegionPopulation(
                    regionId = "DESERTS", populationIndex = 80,
                    prosperity = 40, lastMigrationAge = 59,
                    disasterCooldownUntilAge = 63
                ),
                RegionPopulation(regionId = "COASTS")
            ),
            era = EraState(
                kind = "TURMOIL", startedAge = 40, endsAge = 85,
                nameSeed = 9, turmoilIndex = 70, prosperityIndex = 30
            ),
            eraHistory = listOf(
                EraRecord(
                    kind = "PROSPERITY", startedAge = 0, endedAge = 40,
                    nameSeed = 1
                )
            ),
            worldHistory = listOf(
                WorldHistoryEntry(
                    age = 20, kind = "OLD", textEn = "Long ago.",
                    importance = 3
                ),
                WorldHistoryEntry(
                    age = 50, kind = "RECENT", textEn = "Not long ago.",
                    importance = 3
                )
            ),
            migrations = listOf(
                MigrationRecord(
                    age = 59, fromRegionId = "DESERTS",
                    toRegionId = "COASTS", households = 12,
                    reason = "DISASTER"
                )
            )
        )
        // Heir starts at 12, parent last ticked at 60: delta -48.
        val heir = AiCoreEngine.heirAi(parent, heirStartAge = 12)

        val territory = heir.territories.single()
        assertEquals("sect_a", territory.controllerSectId)
        assertEquals(70, territory.control)
        assertEquals("sect_b", territory.contestedBySectId)
        assertEquals(40, territory.warExhaustion)
        assertEquals(18, territory.truceUntilAge) // 6 years remain
        assertEquals(10, territory.truceSettledAge) // settled 2y ago
        assertEquals(7, territory.lastChangeAge)
        assertEquals(60, territory.safety)
        assertEquals(55, territory.lawStrictness)

        // Phase and yearsLeft carry intact; ages rebase.
        val disaster = heir.disasters.single()
        assertEquals("ACTIVE", disaster.phase)
        assertEquals(2, disaster.yearsLeft)
        assertEquals(70, disaster.severity)
        assertEquals(10, disaster.startedAge)
        assertEquals(9, disaster.forewarnedAge)

        val desert = heir.populations.first { it.regionId == "DESERTS" }
        assertEquals(80, desert.populationIndex)
        assertEquals(11, desert.lastMigrationAge)
        assertEquals(15, desert.disasterCooldownUntilAge) // 3 remain
        val coast = heir.populations.first { it.regionId == "COASTS" }
        assertEquals(-100, coast.lastMigrationAge)

        assertEquals("TURMOIL", heir.era.kind)
        assertEquals(-8, heir.era.startedAge) // began before the heir
        assertEquals(37, heir.era.endsAge) // 25 years remain
        assertEquals(9, heir.era.nameSeed)
        assertEquals(70, heir.era.turmoilIndex)

        val record = heir.eraHistory.single()
        assertEquals(-48, record.startedAge)
        assertEquals(-8, record.endedAge)

        // History order and spacing survive; pre-birth reads negative.
        assertEquals(listOf(-28, 2), heir.worldHistory.map { it.age })
        assertEquals(11, heir.migrations.single().age)
        assertEquals(12, heir.migrations.single().households)

        // Sanitizing the heir's world changes nothing.
        val resanitized = AiSanitizer.sanitize(hero(heir, age = 12)).expansion.ai
        assertEquals(heir.territories, resanitized.territories)
        assertEquals(heir.disasters, resanitized.disasters)
        assertEquals(
            heir.populations.sortedBy { it.regionId },
            resanitized.populations
        )
        assertEquals(heir.era, resanitized.era)
        assertEquals(heir.eraHistory, resanitized.eraHistory)
        assertEquals(heir.worldHistory, resanitized.worldHistory)
        assertEquals(heir.migrations, resanitized.migrations)
    }

    @Test
    fun heirAiUnknownParentScaleClearsFunctionalStamps() {
        val parent = AiCoreState(
            lastTickAge = -1,
            territories = listOf(
                TerritoryState(
                    regionId = "DESERTS", truceUntilAge = 66,
                    truceSettledAge = 58, lastChangeAge = 55
                )
            ),
            disasters = listOf(
                DisasterState(
                    id = "d1", kind = "FLOOD", regionId = "COASTS",
                    phase = "ACTIVE", startedAge = 58, yearsLeft = 1,
                    forewarnedAge = 57
                )
            ),
            era = EraState(kind = "TURMOIL", startedAge = 40, endsAge = 85),
            worldHistory = listOf(
                WorldHistoryEntry(
                    age = 50, kind = "RECENT", textEn = "Kept verbatim.",
                    importance = 3
                )
            )
        )
        val heir = AiCoreEngine.heirAi(parent, heirStartAge = 12)
        assertEquals(-1, heir.territories.single().truceUntilAge)
        assertEquals(-1, heir.territories.single().truceSettledAge)
        assertEquals(-1, heir.territories.single().lastChangeAge)
        assertEquals(12, heir.disasters.single().startedAge)
        assertEquals(-1, heir.disasters.single().forewarnedAge)
        assertEquals(1, heir.disasters.single().yearsLeft)
        assertEquals(0, heir.era.startedAge)
        assertEquals(-1, heir.era.endsAge)
        assertEquals(50, heir.worldHistory.single().age)
    }

    @Test
    fun sanitizerClearsUnclaimedHoldAndCapsHistoryText() {
        val longText = "x".repeat(500)
        val ai = AiCoreState(
            territories = listOf(
                TerritoryState(
                    regionId = "JADE_ARCHIPELAGO",
                    controllerSectId = "", control = 80,
                    contestedBySectId = "sect_a",
                    truceSettledAge = 9999
                )
            ),
            populations = listOf(
                RegionPopulation(
                    regionId = "JADE_ARCHIPELAGO",
                    disasterCooldownUntilAge = 9999
                )
            ),
            chronicle = listOf(
                com.example.data.model.ChronicleEntry(
                    age = 20, kind = "LONG", textEn = longText,
                    textAr = longText, textZh = longText, importance = 2
                )
            ),
            worldHistory = listOf(
                WorldHistoryEntry(
                    age = 20, kind = "LONG", textEn = longText,
                    textAr = longText, textZh = longText, importance = 2
                )
            )
        )
        val cleaned = AiSanitizer.sanitize(hero(ai)).expansion.ai
        val territory = cleaned.territories.single()
        assertEquals(0, territory.control)
        assertEquals("", territory.contestedBySectId)
        assertEquals(1000, territory.truceSettledAge)
        assertEquals(
            1000,
            cleaned.populations.single().disasterCooldownUntilAge
        )
        assertEquals(300, cleaned.chronicle.single().textEn.length)
        assertEquals(300, cleaned.chronicle.single().textAr.length)
        assertEquals(300, cleaned.worldHistory.single().textZh.length)
        assertEquals(
            cleaned, AiSanitizer.sanitize(hero(cleaned)).expansion.ai
        )
    }

    @Test
    fun adjustmentsAndEffectsDefaultEmpty() {
        val adjustments = AiWorldAdjustments()
        assertTrue(adjustments.priceDeltaPercent.isEmpty())
        assertTrue(adjustments.grainSupplyDelta.isEmpty())
        assertTrue(adjustments.herbSupplyDelta.isEmpty())
        assertTrue(adjustments.routeSafetyDelta.isEmpty())
        assertTrue(adjustments.taxDelta.isEmpty())
        assertTrue(adjustments.lawStrictnessDelta.isEmpty())

        val territory = AiTerritoryEffects()
        assertTrue(territory.gossipSeeds.isEmpty())
        assertTrue(territory.historyEntries.isEmpty())
        assertEquals(AiWorldAdjustments(), territory.adjustments)
        assertEquals(0, territory.salientCount)

        val disaster = AiDisasterEffects()
        assertTrue(disaster.gossipSeeds.isEmpty())
        assertTrue(disaster.historyEntries.isEmpty())
        assertEquals(AiWorldAdjustments(), disaster.adjustments)
        assertEquals(0, disaster.salientCount)

        val migration = AiMigrationEffects()
        assertTrue(migration.gossipSeeds.isEmpty())
        assertTrue(migration.historyEntries.isEmpty())
        assertEquals(AiWorldAdjustments(), migration.adjustments)
        assertEquals(0, migration.salientCount)

        val era = AiEraEffects()
        assertTrue(era.gossipSeeds.isEmpty())
        assertTrue(era.historyEntries.isEmpty())
        assertEquals(AiWorldAdjustments(), era.adjustments)
        assertEquals(0, era.salientCount)
    }

    @Test
    fun tuningConstantsMatchContract() {
        assertEquals(8, AiCoreState.MAX_TERRITORIES)
        assertEquals(3, AiCoreState.MAX_ACTIVE_DISASTERS)
        assertEquals(8, AiCoreState.MAX_POPULATIONS)
        assertEquals(12, AiCoreState.MAX_ERA_HISTORY)
        assertEquals(160, AiCoreState.MAX_WORLD_HISTORY)
        assertEquals(40, AiCoreState.MAX_MIGRATIONS)
        assertEquals(3, AiCoreState.MAX_WARS_SIMULTANEOUS)
        assertEquals(AiCoreState.MAX_TERRITORIES, AiTuning.MAX_TERRITORIES)
        assertEquals(
            AiCoreState.MAX_ACTIVE_DISASTERS, AiTuning.MAX_ACTIVE_DISASTERS
        )
        assertEquals(AiCoreState.MAX_POPULATIONS, AiTuning.MAX_POPULATIONS)
        assertEquals(AiCoreState.MAX_ERA_HISTORY, AiTuning.MAX_ERA_HISTORY)
        assertEquals(
            AiCoreState.MAX_WORLD_HISTORY, AiTuning.MAX_WORLD_HISTORY
        )
        assertEquals(AiCoreState.MAX_MIGRATIONS, AiTuning.MAX_MIGRATIONS)
        assertEquals(
            AiCoreState.MAX_WARS_SIMULTANEOUS, AiTuning.MAX_WARS_SIMULTANEOUS
        )
        assertEquals(15, AiTuning.WAR_CONTROL_SHIFT_MAX_PER_YEAR)
        assertEquals(8, AiTuning.WAR_EXHAUSTION_GAIN_PER_YEAR)
        assertEquals(10, AiTuning.WAR_TRUCE_YEARS)
        assertEquals(1, AiTuning.DISASTER_FOREWARN_YEARS)
        assertEquals(6, AiTuning.MIGRATION_FLOW_MAX_PER_YEAR)
        assertEquals(25, AiTuning.ERA_MIN_YEARS)
        assertEquals(60, AiTuning.ERA_MAX_YEARS)
        assertEquals(20, AiTuning.POPULATION_INDEX_MIN)
        assertEquals(200, AiTuning.POPULATION_INDEX_MAX)
        assertEquals(100, AiTuning.POPULATION_INDEX_BASE)
    }
}
