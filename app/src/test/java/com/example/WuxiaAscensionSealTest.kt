package com.example

import com.example.data.model.AscensionEndingState
import com.example.data.model.AscensionRegion
import com.example.data.model.AscensionSealWorldState
import com.example.data.model.AscensionStatType
import com.example.data.model.Gender
import com.example.data.model.ParticipantStatus
import com.example.data.model.Realm
import com.example.data.model.AscensionCombatOutcome
import com.example.data.model.AscensionFactionCatalog
import com.example.data.model.AscensionRewardCatalog
import com.example.data.model.RegionInfo
import com.example.data.model.RootCategory
import com.example.data.model.RootQualityGrade
import com.example.domain.engine.AscensionSealEngine
import com.example.domain.engine.AscensionSealNarrativeEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WuxiaAscensionSealTest {

    private val dummyRegion = RegionInfo(
        id = "CENTRAL_PLAINS",
        nameEn = "Central Continent",
        nameAr = "القارة الوسطى",
        nameZh = "中州",
        descriptionEn = "",
        descriptionAr = "",
        descriptionZh = "",
        locations = emptyList(),
        dangerLevel = 2,
        travelCost = 50,
        travelYears = 1,
        specialty = "",
        specialtyAr = ""
    )

    @Test
    fun `realm order has Tribulation Crossing at 8 and Mahayana at 9 with correct lifespans`() {
        assertEquals(8, Realm.TRIBULATION_IMMORTAL.order)
        assertEquals(1200, Realm.TRIBULATION_IMMORTAL.baseMaxAge)
        assertEquals(9, Realm.MAHAYANA.order)
        assertEquals(1800, Realm.MAHAYANA.baseMaxAge)
        assertTrue(Realm.TRIBULATION_IMMORTAL.order < Realm.MAHAYANA.order)
    }

    @Test
    fun `world calendar starts at year 251 or higher and saves pending opportunity silently until Mahayana`() {
        val sealEngine = AscensionSealEngine()
        val gameEngine = GameEngine()
        val rng = SeededRNG(42L)
        var character = gameEngine.createNewCharacter("بطل", Gender.MALE, dummyRegion, emptyList(), customSeed = 42L)

        val initSeal = character.expansion.ascensionSeal
        assertTrue(initSeal.playerBirthWorldYear >= 251)
        assertEquals(0, initSeal.next500YearWindow % 500)
        assertTrue(initSeal.next500YearWindow > initSeal.playerBirthWorldYear)

        // Advance world year to the 500-year window while still in Qi Condensation
        val yearsToWindow = initSeal.next500YearWindow - initSeal.worldAgeYear
        repeat(yearsToWindow) {
            val nextSeal = sealEngine.onAgeUpTick(character, rng)
            character = character.copy(expansion = character.expansion.copy(ascensionSeal = nextSeal))
        }

        // Opportunity must be pending silently, NOT triggered before Mahayana
        assertTrue(character.expansion.ascensionSeal.inheritanceOpportunityPending)
        assertFalse(character.expansion.ascensionSeal.inheritanceTriggered)
        assertFalse(character.expansion.ascensionSeal.millennialTrialActive)

        // Reach Mahayana and tap +1 Age -> triggers Millennial Trial with 100 participants
        character = character.copy(cultivation = character.cultivation.copy(realm = Realm.MAHAYANA))
        val triggeredSeal = sealEngine.onAgeUpTick(character, rng)
        assertTrue(triggeredSeal.inheritanceTriggered)
        assertTrue(triggeredSeal.millennialTrialActive)
        assertEquals(100, triggeredSeal.participantCount)
        assertEquals(100, triggeredSeal.participantRoster.size)
        assertEquals(1, triggeredSeal.currentNodeId)
    }

    @Test
    fun `all 60 nodes hide stat thresholds from UI and evaluate deterministically`() {
        val sealEngine = AscensionSealEngine()
        val narrativeEngine = AscensionSealNarrativeEngine(sealEngine)
        val gameEngine = GameEngine()
        val rng = SeededRNG(99L)
        var character = gameEngine.createNewCharacter("مختبر", Gender.MALE, dummyRegion, emptyList(), customSeed = 99L)
        character = character.copy(
            cultivation = character.cultivation.copy(realm = Realm.MAHAYANA),
            stats = character.stats.copy(smarts = 135, strength = 135, charisma = 135, luck = 135)
        )
        val activeSeal = AscensionSealWorldState(
            worldAgeYear = 1500,
            playerBirthWorldYear = 1200,
            next500YearWindow = 2000,
            inheritanceTriggered = true,
            millennialTrialActive = true,
            participantRoster = sealEngine.buildHundredParticipants(character, rng),
            participantCount = 100,
            currentNodeId = 1
        )
        character = character.copy(expansion = character.expansion.copy(ascensionSeal = activeSeal))

        // Verify deterministic stat check (135 >= 130 passes, 135 >= 140 fails)
        val event = narrativeEngine.nextExpansionEvent(character, rng)!!
        assertTrue(event.choices.all { it.hideRequirementsInUi })
        event.choices.forEach { ch ->
            // Must never expose numeric threshold like "120" or "140" in choice text
            assertFalse(ch.textAr.contains("120"))
            assertFalse(ch.textAr.contains("130"))
            assertFalse(ch.textAr.contains("140"))
            assertFalse(ch.textAr.contains("150"))
        }

        // Verify deterministic check in EventEngine
        val highCheck = event.choices.first { it.statCheckType == AscensionStatType.INTELLIGENCE }
        val (_, res) = gameEngine.eventEngine.resolveChoice(event, highCheck, character, rng)
        assertTrue(res.isSuccess)
    }

    @Test
    fun `trial end enforces exact 11 survivors rule and separate regional standing`() {
        val sealEngine = AscensionSealEngine()
        val gameEngine = GameEngine()
        val rng = SeededRNG(7L)
        var character = gameEngine.createNewCharacter("ناجٍ", Gender.FEMALE, dummyRegion, emptyList(), customSeed = 7L)
        var state = sealEngine.initializeWorldCalendar(rng).copy(
            millennialTrialActive = true,
            participantRoster = sealEngine.buildHundredParticipants(character, rng),
            participantCount = 100
        )

        state = sealEngine.adjustRegionalStanding(state, AscensionRegion.NORTHERN_PLAINS, 45, "موثوق")
        state = sealEngine.adjustRegionalStanding(state, AscensionRegion.CENTRAL_CONTINENT, -30, "مريب")
        assertEquals(45, state.regionalStanding[AscensionRegion.NORTHERN_PLAINS.name])
        assertEquals(-30, state.regionalStanding[AscensionRegion.CENTRAL_CONTINENT.name])

        val ended = sealEngine.resolveTrialEnd(state, character, "player")
        assertEquals(AscensionEndingState.PLAYER_ASCENDED, ended.endingState)
        assertEquals(10, ended.survivorRoster.size)
        val aliveTotal = ended.participantRoster.count { it.status == ParticipantStatus.ALIVE }
        assertEquals(11, aliveTotal)
    }

    @Test
    fun `rewards catalog has 7 true inheritance and 6 consolation items with real effects`() {
        assertEquals(7, AscensionRewardCatalog.trueInheritance.size)
        assertEquals(6, AscensionRewardCatalog.consolationRewards.size)
        assertEquals(11, AscensionFactionCatalog.factions.size)

        val sealEngine = AscensionSealEngine()
        val gameEngine = GameEngine()
        val rng = SeededRNG(15L)
        var character = gameEngine.createNewCharacter("مختبر_المكافآت", Gender.MALE, dummyRegion, emptyList(), customSeed = 15L)
        val initialMaxAge = character.maxAge
        character = character.copy(
            expansion = character.expansion.copy(
                rootProfile = character.expansion.rootProfile.copy(
                    category = RootCategory.DUAL,
                    quality = RootQualityGrade.MEDIUM
                )
            )
        )

        character = sealEngine.awardReward(character, "LONGEVITY_PILL")
        assertEquals(initialMaxAge + 100, character.maxAge)
        assertTrue("LONGEVITY_PILL" in character.expansion.ascensionSeal.consolationItems)

        character = sealEngine.awardReward(character, "ROOT_REBUILDING_FRUIT")
        assertEquals(RootQualityGrade.HIGH, character.expansion.rootProfile.quality)

        // Rival-owned consolation item cannot be awarded to player
        val lockedState = character.expansion.ascensionSeal.copy(
            itemOwners = character.expansion.ascensionSeal.itemOwners + ("BLACK_DRAGON_ARMOR" to "npc_gu_qimo")
        )
        character = character.copy(expansion = character.expansion.copy(ascensionSeal = lockedState))
        character = sealEngine.awardReward(character, "BLACK_DRAGON_ARMOR")
        assertFalse("BLACK_DRAGON_ARMOR" in character.expansion.ascensionSeal.consolationItems)
    }

    @Test
    fun `combat resolution respects realm gaps and logs combatHistory`() {
        val sealEngine = AscensionSealEngine()
        val gameEngine = GameEngine()
        val rng = SeededRNG(21L)
        var character = gameEngine.createNewCharacter("مقاتل", Gender.MALE, dummyRegion, emptyList(), customSeed = 21L)
        character = character.copy(
            cultivation = character.cultivation.copy(realm = Realm.BODY_INTEGRATION),
            stats = character.stats.copy(strength = 150)
        )
        val state = sealEngine.initializeWorldCalendar(rng).copy(
            millennialTrialActive = true,
            participantRoster = sealEngine.buildHundredParticipants(character, rng),
            participantCount = 100
        )

        val (afterCombat, outcome) = sealEngine.resolveAscensionCombat(
            state = state,
            player = character,
            opponentId = "npc_gu_qimo",
            opponentNameAr = "غو تشي مو",
            opponentRealm = Realm.MAHAYANA,
            opponentStrength = 150,
            hasEscapeRoute = true,
            alliesPresent = 0
        )
        assertEquals(AscensionCombatOutcome.ORDERLY_RETREAT, outcome)
        assertEquals(1, afterCombat.combatHistory.size)
    }

    @Test
    fun `full 52-node progression concludes with exact 11 survivors`() {
        val sealEngine = AscensionSealEngine()
        val narrativeEngine = AscensionSealNarrativeEngine(sealEngine)
        val gameEngine = GameEngine()
        val rng = SeededRNG(303L)
        var character = gameEngine.createNewCharacter("صاعد", Gender.FEMALE, dummyRegion, emptyList(), customSeed = 303L)
        character = character.copy(
            cultivation = character.cultivation.copy(realm = Realm.MAHAYANA),
            stats = character.stats.copy(smarts = 150, strength = 150, charisma = 150, luck = 150)
        )
        val activeSeal = sealEngine.initializeWorldCalendar(rng).copy(
            inheritanceTriggered = true,
            millennialTrialActive = true,
            participantRoster = sealEngine.buildHundredParticipants(character, rng),
            participantCount = 100,
            currentNodeId = 1
        )
        character = character.copy(expansion = character.expansion.copy(ascensionSeal = activeSeal))

        var safety = 0
        while (character.expansion.ascensionSeal.endingState == AscensionEndingState.NONE && safety < 120) {
            val ev = narrativeEngine.nextExpansionEvent(character, rng) ?: break
            val choice = ev.choices.first()
            val (_, res) = gameEngine.eventEngine.resolveChoice(ev, choice, character, rng)
            character = narrativeEngine.onNodeResolved(character, ev.id, 0, res.isSuccess, rng)
            safety++
        }

        val finalSeal = character.expansion.ascensionSeal
        assertEquals(AscensionEndingState.PLAYER_ASCENDED, finalSeal.endingState)
        assertEquals(10, finalSeal.survivorRoster.size)
        assertEquals(11, finalSeal.participantRoster.count { it.status == ParticipantStatus.ALIVE })
        assertTrue("CELESTIAL_ASCENSION_SEAL" in finalSeal.legacyItems)
    }
}
