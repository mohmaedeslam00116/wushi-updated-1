package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.TerritoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerritoryWarEngineTest {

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

    // Legacy homes on purpose: MOUNTAINS -> NORTHERN_PLAINS,
    // FORESTS -> SOUTHERN_BORDER. Nobody is homed in the Phase 3
    // regions, so they must seed unclaimed.
    private val catalog = listOf(
        sect("sect_shaolin", "Shaolin Temple", "MOUNTAINS"),
        sect("sect_beggar", "Beggar Sect", "CENTRAL_PLAINS"),
        sect("sect_azure_cloud", "Azure Cloud Sect", "CENTRAL_PLAINS"),
        sect("sect_crimson_lotus", "Crimson Lotus Sect", "DESERTS"),
        sect("sect_tang", "Tang Clan", "FORESTS"),
        sect("sect_sea", "Sea Sect", "COASTS")
    )

    private fun agent(
        sectId: String,
        power: Int = 50,
        influence: Int = 50,
        aggression: Int = 50
    ) = SectAgentState(
        sectId = sectId, power = power, influence = influence,
        aggression = aggression
    )

    private fun hero(
        age: Int = 30,
        agents: List<SectAgentState> = listOf(
            agent("sect_shaolin", power = 80, influence = 80),
            agent("sect_beggar", power = 40, influence = 40),
            agent("sect_azure_cloud", power = 90, influence = 90, aggression = 80),
            agent("sect_crimson_lotus", power = 30, influence = 30),
            agent("sect_tang", power = 45, influence = 45),
            agent("sect_sea", power = 50, influence = 50)
        ),
        diplomacy: Map<String, Int> = emptyMap(),
        markets: List<MarketState> = emptyList()
    ): Character {
        val base = Character(
            id = "test", name = "بطل الاختبار", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, seed = 42L,
            location = Location(region = RegionId.CENTRAL_PLAINS)
        )
        return base.copy(
            expansion = base.expansion.copy(
                ai = base.expansion.ai.copy(
                    sectAgents = agents,
                    diplomacy = diplomacy,
                    markets = markets
                )
            )
        )
    }

    private fun seeded(character: Character = hero()): Character =
        TerritoryWarEngine.ensureSeeded(character, catalog, SeededRNG(7L))

    private fun territory(character: Character, regionId: String): TerritoryState =
        character.expansion.ai.territories.first { it.regionId == regionId }

    private fun withTerritory(
        character: Character,
        regionId: String,
        transform: (TerritoryState) -> TerritoryState
    ): Character {
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    territories = ai.territories.map {
                        if (it.regionId == regionId) transform(it) else it
                    }
                )
            )
        )
    }

    private fun tick(
        character: Character,
        seed: Long = 99L
    ): Pair<Character, AiTerritoryEffects> =
        TerritoryWarEngine.tickYear(character, catalog, SeededRNG(seed))

    /** Advance one year at a time, as the integrator would. */
    private fun tickYears(character: Character, years: Int): Character {
        var current = character
        repeat(years) {
            current = tick(current.copy(currentAge = current.currentAge + 1)).first
        }
        return current
    }

    // ------------------------------------------------------------ seeding

    @Test
    fun ensureSeededCreatesEightTerritoriesNewRegionsUnclaimed() {
        val character = seeded()
        val territories = character.expansion.ai.territories
        assertEquals(8, territories.size)
        assertEquals(
            RegionId.activeRegions.map { it.name }.sorted(),
            territories.map { it.regionId }
        )
        // Strongest home sect (power + influence) holds each old region.
        assertEquals(
            "sect_azure_cloud",
            territory(character, "CENTRAL_PLAINS").controllerSectId
        )
        assertEquals(
            "sect_shaolin",
            territory(character, "NORTHERN_PLAINS").controllerSectId
        )
        assertEquals(
            "sect_crimson_lotus",
            territory(character, "DESERTS").controllerSectId
        )
        assertEquals(
            "sect_tang",
            territory(character, "SOUTHERN_BORDER").controllerSectId
        )
        assertEquals(
            "sect_sea", territory(character, "COASTS").controllerSectId
        )
        for (territory in territories) {
            if (territory.controllerSectId.isNotEmpty()) {
                assertTrue(territory.control in 55..75)
            }
        }
        // Phase 3 regions seed unclaimed so claiming is gameplay.
        for (region in listOf("VERDANT_BASIN", "ASHEN_WASTES", "JADE_ARCHIPELAGO")) {
            val territory = territory(character, region)
            assertEquals("", territory.controllerSectId)
            assertEquals(0, territory.control)
        }
        // Idempotent: a second seed changes nothing.
        assertEquals(character, seeded(character))
    }

    @Test
    fun ensureSeededWithoutAgentsFallsBackToCatalogOrder() {
        val character = seeded(hero(agents = emptyList()))
        // Both central sects read 50 + 50; catalog order wins.
        assertEquals(
            "sect_beggar",
            territory(character, "CENTRAL_PLAINS").controllerSectId
        )
        assertEquals(8, character.expansion.ai.territories.size)
    }

    // ------------------------------------------------------------ war / flip

    @Test
    fun strongAttackerFlipsControlAndSyncsMarket() {
        // Crimson (weak, home DESERTS) holds CENTRAL_PLAINS; Azure
        // (strong, home CENTRAL_PLAINS) is at war with it.
        val diplomacy = mapOf(
            SectAgentEngine().diplomacyKey(
                "sect_azure_cloud", "sect_crimson_lotus"
            ) to -80
        )
        var character = seeded(
            hero(
                diplomacy = diplomacy,
                markets = listOf(
                    MarketState(
                        regionId = "CENTRAL_PLAINS",
                        controllingSectId = "sect_crimson_lotus",
                        taxPercent = 12,
                        routeSafety = 80
                    )
                )
            )
        )
        character = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(controllerSectId = "sect_crimson_lotus", control = 60)
        }
        val safetyBefore = territory(character, "CENTRAL_PLAINS").safety

        val (afterOne, effects) = tick(character)
        val contested = territory(afterOne, "CENTRAL_PLAINS")
        assertEquals("sect_azure_cloud", contested.contestedBySectId)
        assertTrue(contested.control < 60)
        assertTrue(60 - contested.control <= AiTuning.WAR_CONTROL_SHIFT_MAX_PER_YEAR)
        assertEquals(AiTuning.WAR_EXHAUSTION_GAIN_PER_YEAR, contested.warExhaustion)
        // Contested pressure is reported for the next market/law tick.
        assertEquals(8, effects.adjustments.priceDeltaPercent["CENTRAL_PLAINS"])
        assertEquals(-4, effects.adjustments.routeSafetyDelta["CENTRAL_PLAINS"])
        assertEquals(2, effects.adjustments.taxDelta["CENTRAL_PLAINS"])
        assertEquals(5, effects.adjustments.lawStrictnessDelta["CENTRAL_PLAINS"])

        var current = afterOne
        var flippedAt = -1
        for (year in 1..8) {
            current = tick(
                current.copy(currentAge = current.currentAge + 1)
            ).first
            if (territory(current, "CENTRAL_PLAINS").controllerSectId ==
                "sect_azure_cloud"
            ) {
                flippedAt = year
                break
            }
        }
        assertTrue("control flips within bounded years", flippedAt in 1..8)
        val flipped = territory(current, "CENTRAL_PLAINS")
        assertEquals("", flipped.contestedBySectId)
        assertTrue(flipped.control in 35..50)
        assertEquals(current.currentAge, flipped.lastChangeAge)
        // A settled truce follows the flip (both directions: the
        // region cannot be contested back straight away).
        assertEquals(
            current.currentAge + AiTuning.WAR_TRUCE_YEARS,
            flipped.truceUntilAge
        )
        assertEquals(current.currentAge, flipped.truceSettledAge)
        val relapsed = current.copy(currentAge = current.currentAge + 1)
        val (duringTruce, _) = tick(relapsed)
        assertEquals(
            "", territory(duringTruce, "CENTRAL_PLAINS").contestedBySectId
        )
        assertEquals(
            "sect_azure_cloud",
            territory(duringTruce, "CENTRAL_PLAINS").controllerSectId
        )
        assertTrue(flipped.safety < safetyBefore)
        // Market follows the territory: holder, tax, route safety.
        val market = current.expansion.ai.markets
            .first { it.regionId == "CENTRAL_PLAINS" }
        assertEquals("sect_azure_cloud", market.controllingSectId)
        assertTrue(market.taxPercent != 12)
        assertTrue(market.routeSafety < 80)
        // Permanent history, trilingual.
        val entry = current.expansion.ai.worldHistory
            .first { it.kind == "TERRITORY_TAKEN" }
        assertEquals(3, entry.importance)
        assertTrue(entry.textEn.isNotBlank())
        assertTrue(entry.textAr.isNotBlank())
        assertTrue(entry.textZh.isNotBlank())
    }

    @Test
    fun exhaustionForcesTruceReboundsDiplomacyAndBlocksContest() {
        val key = SectAgentEngine().diplomacyKey(
            "sect_azure_cloud", "sect_crimson_lotus"
        )
        var character = seeded(hero(diplomacy = mapOf(key to -80)))
        // Deep control (no flip this year), exhaustion on the brink.
        character = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(
                controllerSectId = "sect_crimson_lotus",
                control = 95,
                warExhaustion = 96
            )
        }
        val (after, effects) = tick(character)
        val territory = territory(after, "CENTRAL_PLAINS")
        assertEquals("sect_crimson_lotus", territory.controllerSectId)
        assertEquals("", territory.contestedBySectId)
        assertEquals(
            after.currentAge + AiTuning.WAR_TRUCE_YEARS,
            territory.truceUntilAge
        )
        // Settlement stamps truceSettledAge, NOT lastChangeAge
        // (seeded -1: control never changed hands), and the
        // WORLD_TRUCE gate reads the settled stamp.
        assertEquals(after.currentAge, territory.truceSettledAge)
        assertEquals(-1, territory.lastChangeAge)
        assertTrue(AiPhase3Eligibility.truceRecentHere(after))
        assertEquals(
            TerritoryWarEngine.TRUCE_DIPLOMACY_REBOUND,
            after.expansion.ai.diplomacy[key]
        )
        assertTrue(
            effects.historyEntries.any {
                it.kind == "TERRITORY_TRUCE" && it.importance == 3
            }
        )

        // Even if diplomacy crashes back to war, the truce holds.
        val relapsed = after.copy(
            currentAge = after.currentAge + 1,
            expansion = after.expansion.copy(
                ai = after.expansion.ai.copy(diplomacy = mapOf(key to -90))
            )
        )
        val (duringTruce, _) = tick(relapsed)
        assertEquals(
            "", territory(duringTruce, "CENTRAL_PLAINS").contestedBySectId
        )
    }

    @Test
    fun simultaneousContestsCapAtThreeStrongestFirst() {
        // Azure is at war with every other holder: five claimed
        // regions could contest, only three may.
        val holders = listOf(
            "sect_shaolin", "sect_crimson_lotus", "sect_tang", "sect_sea"
        )
        val diplomacy = holders.associate {
            SectAgentEngine().diplomacyKey("sect_azure_cloud", it) to -85
        } + (SectAgentEngine().diplomacyKey(
            "sect_azure_cloud", "sect_beggar"
        ) to -85)
        var character = seeded(hero(diplomacy = diplomacy))
        character = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(controllerSectId = "sect_beggar", control = 70)
        }
        val (after, _) = tick(character)
        val contested = after.expansion.ai.territories
            .filter { it.contestedBySectId.isNotEmpty() }
        assertEquals(AiTuning.MAX_WARS_SIMULTANEOUS, contested.size)
        assertTrue(contested.all { it.contestedBySectId == "sect_azure_cloud" })
    }

    @Test
    fun peaceControlDecaysTowardCapFromAbove() {
        var character = seeded()
        character = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(control = 95)
        }
        val (after, _) = tick(character)
        assertEquals(93, territory(after, "CENTRAL_PLAINS").control)
        // And consolidates toward the cap from below.
        val weak = withTerritory(seeded(), "CENTRAL_PLAINS") {
            it.copy(control = 50)
        }
        val (consolidated, _) = tick(weak)
        assertEquals(52, territory(consolidated, "CENTRAL_PLAINS").control)
    }

    // ------------------------------------------------------------ claiming

    @Test
    fun unclaimedRegionIsClaimedByAdjacentStrongSect() {
        // Only Azure (home CENTRAL_PLAINS, adjacent to the basin)
        // clears the influence/power bar.
        var current = seeded()
        var claimedControl = -1
        for (year in 1..30) {
            current = tick(
                current.copy(currentAge = current.currentAge + 1)
            ).first
            val basin = territory(current, "VERDANT_BASIN")
            if (basin.controllerSectId.isNotEmpty()) {
                claimedControl = basin.control
                assertEquals("sect_azure_cloud", basin.controllerSectId)
                break
            }
        }
        assertEquals(TerritoryWarEngine.CLAIM_CONTROL, claimedControl)
        assertTrue(
            current.expansion.ai.worldHistory.any {
                it.kind == "TERRITORY_CLAIMED" &&
                    it.regionId == "VERDANT_BASIN" && it.importance == 2
            }
        )
    }

    // ------------------------------------------------------------ player aid

    @Test
    fun playerWarAidShiftsBoundedAndCanFlip() {
        val key = SectAgentEngine().diplomacyKey(
            "sect_azure_cloud", "sect_crimson_lotus"
        )
        var character = seeded(hero(diplomacy = mapOf(key to -80)))
        character = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(
                controllerSectId = "sect_crimson_lotus",
                control = 50,
                contestedBySectId = "sect_azure_cloud"
            )
        }
        // Magnitude beyond the cap still shifts only the cap.
        val aided = TerritoryWarEngine.applyPlayerWarAid(
            character, "CENTRAL_PLAINS", "sect_azure_cloud", 99
        )
        assertEquals(40, territory(aided, "CENTRAL_PLAINS").control)
        // Aiding the defender consolidates back.
        val defended = TerritoryWarEngine.applyPlayerWarAid(
            aided, "CENTRAL_PLAINS", "sect_crimson_lotus", 10
        )
        assertEquals(50, territory(defended, "CENTRAL_PLAINS").control)
        // A third party cannot reopen a settled region by aid alone.
        val settled = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(contestedBySectId = "")
        }
        assertEquals(
            settled,
            TerritoryWarEngine.applyPlayerWarAid(
                settled, "CENTRAL_PLAINS", "sect_azure_cloud", 10
            )
        )
        // Aid that erodes the last control flips the region.
        val brittle = withTerritory(character, "CENTRAL_PLAINS") {
            it.copy(control = 5)
        }
        val flipped = TerritoryWarEngine.applyPlayerWarAid(
            brittle, "CENTRAL_PLAINS", "sect_azure_cloud", 10
        )
        val flippedTerritory = territory(flipped, "CENTRAL_PLAINS")
        assertEquals("sect_azure_cloud", flippedTerritory.controllerSectId)
        assertEquals("", flippedTerritory.contestedBySectId)
        assertTrue(
            flipped.expansion.ai.worldHistory.any {
                it.kind == "TERRITORY_TAKEN" && it.actorId == "player"
            }
        )
    }

    // ------------------------------------------------------------ invariants

    @Test
    fun determinismSameSeedSameOutcome() {
        val key = SectAgentEngine().diplomacyKey(
            "sect_azure_cloud", "sect_crimson_lotus"
        )
        fun run(): Character {
            var character = seeded(hero(diplomacy = mapOf(key to -80)))
            character = withTerritory(character, "CENTRAL_PLAINS") {
                it.copy(controllerSectId = "sect_crimson_lotus", control = 60)
            }
            return tickYears(character, 6)
        }
        assertEquals(run(), run())
    }

    @Test
    fun deadCharacterUnchanged() {
        val dead = seeded().copy(isAlive = false)
        assertEquals(
            dead,
            TerritoryWarEngine.ensureSeeded(dead, catalog, SeededRNG(7L))
        )
        val (after, effects) = tick(dead)
        assertEquals(dead, after)
        assertEquals(AiTerritoryEffects(), effects)
        assertEquals(
            dead,
            TerritoryWarEngine.applyPlayerWarAid(
                dead, "CENTRAL_PLAINS", "sect_azure_cloud", 10
            )
        )
    }
}
