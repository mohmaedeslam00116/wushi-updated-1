package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.CombatSession
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.LongTermInjury
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.Trait
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueInfo
import com.example.domain.engine.CombatActionMode
import com.example.domain.engine.CombatEngine
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.WorldSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WuxiaOverhaulTest {

    private val gameEngine = GameEngine()
    private val cultivationEngine = CultivationEngine()
    private val combatEngine = CombatEngine()
    private val worldEngine = WorldSimulationEngine()

    private val defaultRegion = RegionInfo(
        id = "CENTRAL_PLAINS",
        nameEn = "Central Plains",
        nameAr = "القارة الوسطى",
        nameZh = "中州",
        descriptionEn = "",
        descriptionAr = "",
        descriptionZh = "",
        locations = emptyList(),
        dangerLevel = 1,
        travelCost = 0L,
        travelYears = 0,
        specialty = "",
        specialtyAr = ""
    )

    // Phase 3 (WP0): regions expanded 5 -> 8. The original five keep
    // their exact order at the head of activeRegions (old saves and
    // seeded content assume it); the three new regions follow.
    @Test
    fun activeRegionsAreExactlyEightWithOriginalFiveFirst() {
        assertEquals(8, RegionId.activeRegions.size)
        assertEquals(
            listOf(
                RegionId.CENTRAL_PLAINS,
                RegionId.NORTHERN_PLAINS,
                RegionId.DESERTS,
                RegionId.SOUTHERN_BORDER,
                RegionId.COASTS
            ),
            RegionId.activeRegions.take(5)
        )
        assertEquals(
            listOf(
                RegionId.VERDANT_BASIN,
                RegionId.ASHEN_WASTES,
                RegionId.JADE_ARCHIPELAGO
            ),
            RegionId.activeRegions.drop(5)
        )
    }

    @Test
    fun differentSeedsProduceDiverseRivalsAndNoChildhoodStealing() {
        val w1 = worldEngine.createInitialWorldState(seed = 108420L)
        val w2 = worldEngine.createInitialWorldState(seed = 773915L)
        assertFalse(w1.rivals.map { it.name } == w2.rivals.map { it.name })

        val child = gameEngine.createNewCharacter(
            name = "تست",
            gender = com.example.data.model.Gender.MALE,
            startingRegion = defaultRegion,
            traits = listOf(Trait.BRAVE),
            customSeed = 108420L
        ).copy(currentAge = 4)
        val (nextChild, _) = worldEngine.tickDay(child, SeededRNG(108420L))
        assertTrue(nextChild.expansion.missedOpportunitiesLog.isEmpty())
    }

    @Test
    fun cultivationRequiresNoQiReserveAndEnforcesInjuryRestMessage() {
        val base = gameEngine.createNewCharacter(
            name = "مقاتل",
            gender = com.example.data.model.Gender.MALE,
            startingRegion = defaultRegion,
            traits = listOf(Trait.BRAVE),
            customSeed = 12345L
        ).copy(
            currentAge = 16,
            cultivation = com.example.data.model.Cultivation(
                realm = Realm.QI_CONDENSATION,
                progress = 100,
                qiPool = 100,
                qiCurrent = 0 // 0% qi reserve should NOT block breakthrough
            )
        )
        val withRoot = base.copy(
            stats = base.stats.copy(qi = 40),
            expansion = base.expansion.copy(
                rootProfile = com.example.data.model.SpiritualRootProfile.fromLegacy(com.example.data.model.SpiritualRootType.FIRE),
                meridianProfile = com.example.data.model.MeridianProfile(stage = com.example.data.model.MeridianStage.OPEN)
            )
        )
        assertTrue(cultivationEngine.canAttemptBreakthrough(withRoot))

        val injured = withRoot.copy(
            expansion = withRoot.expansion.copy(
                injuries = listOf(LongTermInjury("inj_1", "Broken Arm", "كسر في الذراع", nameZh = "断臂", severity = 2, remainingDays = 5))
            )
        )
        assertEquals("INJURED", cultivationEngine.breakthroughBlocker(injured))
    }

    @Test
    fun customTechniqueRequiresRealm4MaxPlus2And50YearCooldown() {
        val lowRealm = gameEngine.createNewCharacter(name = "تلميذ", gender = com.example.data.model.Gender.MALE, startingRegion = defaultRegion, traits = listOf(Trait.BRAVE), customSeed = 555L)
            .copy(currentAge = 20)
        val (_, lowMsg) = cultivationEngine.createCustomTechnique(lowRealm, "ضربة", "Strike", "EXTERNAL", 4, TalentRarity.RARE, SeededRNG(1L))
        assertTrue(lowMsg.contains("الرابع"))

        val realm4 = lowRealm.copy(
            currentAge = 40,
            cultivation = lowRealm.cultivation.copy(realm = Realm.NASCENT_SOUL) // order 4
        )
        val (forged, _) = cultivationEngine.createCustomTechnique(realm4, "سيف السماء", "Sky Sword", "EXTERNAL", 9, TalentRarity.PROFOUND, SeededRNG(2L))
        assertEquals(1, forged.expansion.customTechniques.size)
        assertTrue(forged.expansion.customTechniques.first().realmOrder <= 6) // max +2 realms
        assertEquals(90, forged.expansion.customTechniqueCooldownUntilAge)
    }

    @Test
    fun combatWeaponRequirementAndDeliberateMistakeWork() {
        val fighter = gameEngine.createNewCharacter(name = "سياف", gender = com.example.data.model.Gender.MALE, startingRegion = defaultRegion, traits = listOf(Trait.BRAVE), customSeed = 999L)
        val swordTech = TechniqueInfo(
            id = "tech_sword_test",
            nameEn = "Test Sword",
            nameAr = "ضربة السيف",
            nameZh = "剑",
            category = "WEAPON",
            style = "universal",
            power = 40,
            qiCost = 5,
            minQi = 0,
            minSmarts = 0,
            descriptionEn = "",
            descriptionAr = "",
            descriptionZh = "",
            requiredWeaponType = "SWORD"
        )
        val session = CombatSession(
            enemyNameEn = "Spar",
            enemyNameAr = "مبارز",
            enemyNameZh = "对手",
            enemyMaxHealth = 100,
            enemyHealth = 100,
            enemyPower = 20,
            enemyQi = 50,
            bribeCost = 100,
            rewardWealth = 50,
            rewardReputation = 5,
            isTournament = true,
            isFriendlyOrTournament = true
        )
        val (_, _, weaponRes) = combatEngine.resolveCombatTurn(fighter, session, CombatActionMode.STRIKE, swordTech, AppLanguage.ARABIC, SeededRNG(1L))
        assertTrue((weaponRes as? com.example.data.model.CombatResult.Failed)?.reason?.contains("سيف") == true)

        val (afterMistake, endedSession, _) = combatEngine.resolveCombatTurn(fighter, session, CombatActionMode.DELIBERATE_MISTAKE, null, AppLanguage.ARABIC, SeededRNG(1L))
        assertTrue(endedSession.isFinished)
        assertEquals(1, endedSession.deliberateMistakesMade)
        assertTrue(afterMistake.stats.reputation >= fighter.stats.reputation)
    }
}
