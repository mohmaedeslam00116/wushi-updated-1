package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.WuxiaDatabase
import com.example.data.model.ActionPointType
import com.example.data.model.AppLanguage
import com.example.data.model.CharacterBackground
import com.example.data.model.CultivationZoneId
import com.example.data.model.Gender
import com.example.data.model.LocationInfo
import com.example.data.model.ProgressionTier
import com.example.data.model.Realm
import com.example.data.model.RegionInfo
import com.example.data.model.SpiritualRootType
import com.example.data.model.Trait
import com.example.data.repository.GameRepository
import com.example.data.story.StoryCatalog
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WuxiaExpansionTest {

    private fun testRegion() = RegionInfo(
        id = "CENTRAL_PLAINS",
        nameEn = "Central Plains",
        nameAr = "السهول الوسطى",
        nameZh = "中原",
        descriptionEn = "Heartland",
        descriptionAr = "قلب الأراضي",
        descriptionZh = "中原腹地",
        locations = listOf(LocationInfo("luoyang", "Luoyang", "لويانغ", "洛阳")),
        dangerLevel = 1,
        travelCost = 0L,
        travelYears = 0,
        specialty = "Sects & Commerce",
        specialtyAr = "الطوائف والتجارة"
    )

    @Test
    fun storyCatalog_matchesExactCountsFor12Backgrounds_24Arcs_334Nodes_And8SystemArcs() {
        assertEquals(12, CharacterBackground.entries.size)
        assertEquals(24, StoryCatalog.backgroundArcs.size)

        val expectedCounts = mapOf(
            "ORPHAN_GANG" to 12,
            "ORPHAN_SWORD" to 14,
            "PEASANT_DEMON" to 12,
            "PEASANT_FALSE_MASTER" to 12,
            "MIDDLE_REVENGE" to 17,
            "MIDDLE_BLOOD_CAVE" to 15,
            "MARTIAL_HEIR" to 14,
            "MARTIAL_DEPARTURE" to 13,
            "MERCHANT_CARAVAN" to 14,
            "MERCHANT_DEBT" to 13,
            "FALLEN_RESTORE" to 16,
            "FALLEN_ARCHIVE" to 14,
            "SERVANT_HEIR" to 13,
            "SERVANT_SEAL" to 14,
            "SMALL_SCHOOL_TOURNAMENT" to 15,
            "SMALL_SCHOOL_CLOSURE" to 13,
            "HERBAL_MOUNTAIN" to 14,
            "HERBAL_ACCUSATION" to 13,
            "BORDER_BEASTS" to 14,
            "BORDER_TOWER" to 13,
            "WANDERING_SWORD" to 14,
            "WANDERING_SWORD_SECT" to 16,
            "ALCHEMY_WORKSHOP" to 14,
            "ALCHEMY_RIVAL" to 15
        )
        assertEquals(24, expectedCounts.size)
        expectedCounts.forEach { (arcId, count) ->
            val arc = StoryCatalog.arcsById[arcId]
            assertNotNull("Missing arc $arcId", arc)
            assertEquals("Node count mismatch for $arcId", count, arc!!.nodes.size)
        }
        assertEquals(334, StoryCatalog.backgroundArcs.sumOf { it.nodes.size })

        val expectedSystemArcs = setOf(
            "WORLD_OPPORTUNITY",
            "DANTIAN",
            "SOUL_REALM",
            "SOUL_SPLIT",
            "SECRET_REALM",
            "INJURY_SYSTEM",
            "REPUTATION",
            "WORLD_MEMORY"
        )
        assertEquals(8, StoryCatalog.systemArcs.size)
        assertEquals(expectedSystemArcs, StoryCatalog.systemArcs.map { it.arcId }.toSet())
    }

    @Test
    fun dailyActionPoints_strictTyping_neverSpentOnFailure_andRefreshedOnEndDay() {
        val engine = GameEngine()
        var hero = engine.createNewCharacter(
            name = "Lin Feng",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.BRAVE),
            customSeed = 42L,
            background = CharacterBackground.MIDDLE_CLASS,
            spiritualRoot = SpiritualRootType.NONE
        )

        val ap0 = hero.expansion.actionPoints
        assertEquals(3, ap0.greenRemaining)
        assertEquals(1, ap0.redRemaining)
        assertEquals(1, ap0.blueRemaining)

        // Spend 1 Red
        val afterRed = engine.actionPointEngine.spend(hero, ActionPointType.RED, 1)
        assertNotNull(afterRed)
        assertEquals(0, afterRed!!.expansion.actionPoints.redRemaining)
        assertEquals(3, afterRed.expansion.actionPoints.greenRemaining)

        // Cannot spend another Red using Green by default
        assertNull(engine.actionPointEngine.spend(afterRed, ActionPointType.RED, 1))

        // Unmet story requirement (missing prerequisite flag) does NOT spend any AP
        val beforeFail = hero
        val failRes = engine.storyEngine.applyChoice(beforeFail, "ORPHAN_SWORD_13", "os13_a")
        assertFalse(failRes.succeeded)
        assertEquals(beforeFail.expansion.actionPoints, failRes.character.expansion.actionPoints)

        // Advance day refreshes AP
        val (nextDayHero, summary) = engine.worldSimulationEngine.tickDay(afterRed, SeededRNG(99L))
        assertEquals(2, nextDayHero.expansion.actionPoints.currentDay)
        assertEquals(3, nextDayHero.expansion.actionPoints.greenRemaining)
        assertEquals(1, nextDayHero.expansion.actionPoints.redRemaining)
        assertEquals(1, nextDayHero.expansion.actionPoints.blueRemaining)
        assertTrue(summary.isNotEmpty())
    }

    @Test
    fun zonesAndQiCondensation_voidSeaLockedUntilFirstThreeZonesAndDantianReady() {
        val engine = GameEngine()
        var hero = engine.createNewCharacter(
            name = "Wu Qing",
            gender = Gender.FEMALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.GENIUS),
            customSeed = 77L,
            background = CharacterBackground.ORPHAN,
            spiritualRoot = SpiritualRootType.WATER
        )

        // Initially only Chi Forest is unlocked, Void Sea is locked
        val zones0 = hero.expansion.zoneProgress.associateBy { it.zoneId }
        assertTrue(zones0[CultivationZoneId.CHI_FOREST]!!.unlocked)
        assertFalse(zones0[CultivationZoneId.VOID_SEA]!!.unlocked)
        assertEquals(ProgressionTier.FANI, hero.expansion.progressionTier)

        // Attempting Void Sea early returns error & stays locked
        val (stillLocked, msg) = engine.worldSimulationEngine.exploreZone(hero, CultivationZoneId.VOID_SEA, SeededRNG(1L))
        assertFalse(stillLocked.expansion.zoneProgress.first { it.zoneId == CultivationZoneId.VOID_SEA }.unlocked)
        assertTrue(msg.contains("مغلقة"))

        // Mark first 3 zones completed + Dantian growth >= 60 & stability >= 45
        val completedZones = hero.expansion.zoneProgress.map { zp ->
            when (zp.zoneId) {
                CultivationZoneId.CHI_FOREST,
                CultivationZoneId.GHOST_VALLEY,
                CultivationZoneId.FLAME_MOUNTAINS -> zp.copy(unlocked = true, completed = true, explorationProgress = 100)
                CultivationZoneId.VOID_SEA -> zp
            }
        }
        hero = hero.copy(
            expansion = hero.expansion.copy(
                zoneProgress = completedZones,
                dantian = hero.expansion.dantian.copy(rootGrowthProgress = 70, stability = 80)
            )
        )
        val unlockedHero = engine.dantianAndSoulEngine.checkQiCondensationUnlock(hero)
        assertTrue(unlockedHero.expansion.dantian.qiCondensationUnlocked)
        assertTrue(unlockedHero.expansion.zoneProgress.first { it.zoneId == CultivationZoneId.VOID_SEA }.unlocked)
        assertEquals(ProgressionTier.CULTIVATOR, unlockedHero.expansion.progressionTier)
        assertEquals(Realm.FOUNDATION_ESTABLISHMENT, unlockedHero.cultivation.realm)
    }

    @Test
    fun middleBloodCave_bloodlineVialAndFragmentedManual_doNotAutoGrantTechnique() {
        val engine = GameEngine()
        var hero = engine.createNewCharacter(
            name = "Shen Yu",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.AMBITIOUS),
            customSeed = 123L,
            background = CharacterBackground.MIDDLE_CLASS,
            spiritualRoot = SpiritualRootType.PURE_HEAVENLY
        )
        val initialTechCount = hero.techniques.size

        // Node 6: drink black vial -> +1 mysteryBloodlineIndex
        val step6 = engine.storyEngine.applyChoice(hero, "MIDDLE_BLOOD_CAVE_06", "mbc6_a")
        assertTrue(step6.succeeded)
        hero = step6.character
        assertEquals(1, hero.expansion.mysteryBloodlineIndex)

        // Node 8: collect Part 1/4 of manual_white_heaven_black_bone without auto-learning full technique
        val step8 = engine.storyEngine.applyChoice(hero, "MIDDLE_BLOOD_CAVE_08", "mbc8_a")
        assertTrue(step8.succeeded)
        hero = step8.character
        val manual = hero.expansion.manualFragments.find { it.manualId == "manual_white_heaven_black_bone" }
        assertNotNull(manual)
        assertEquals(setOf(1), manual!!.collectedParts)
        assertEquals(4, manual.totalParts)
        assertFalse(manual.isCompleted)
        assertEquals(initialTechCount, hero.techniques.size)
    }

    @Test
    fun soulReincarnation_enforcesRanks1To4Block_5To7OddsBelow100_AndRank12EntryPowerCheck() {
        val engine = GameEngine()
        val base = engine.createNewCharacter(
            name = "Han Li",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.CUNNING),
            customSeed = 321L,
            background = CharacterBackground.PEASANT,
            spiritualRoot = SpiritualRootType.WOOD
        )

        // Ranks 1..4 cannot attempt reincarnation
        val rank4 = base.copy(
            isAlive = false,
            expansion = base.expansion.copy(soul = base.expansion.soul.copy(discovered = true, rank = 4))
        )
        assertFalse(engine.dantianAndSoulEngine.canAttemptReincarnation(rank4))
        assertEquals(0.0, engine.dantianAndSoulEngine.calculateReincarnationChance(rank4), 0.0001)
        assertFalse(engine.dantianAndSoulEngine.attemptReincarnationRebirth(rank4, SeededRNG(1L)).succeeded)

        // Ranks 5..7 unlock chance < 100%
        val rank6 = base.copy(
            isAlive = false,
            expansion = base.expansion.copy(soul = base.expansion.soul.copy(discovered = true, rank = 6))
        )
        assertTrue(engine.dantianAndSoulEngine.canAttemptReincarnation(rank6))
        val chance6 = engine.dantianAndSoulEngine.calculateReincarnationChance(rank6)
        assertTrue("Rank 6 odds must be in (0, 1)", chance6 > 0.0 && chance6 < 1.0)

        // Rank 12 builds living + deceased vessels and rejects hosts stronger than entry power
        val rank12 = engine.dantianAndSoulEngine.enterReincarnationCycle(
            base.copy(
                isAlive = false,
                expansion = base.expansion.copy(
                    soul = base.expansion.soul.copy(discovered = true, rank = 12, soulDefense = 180)
                )
            )
        )
        val vessels = engine.dantianAndSoulEngine.buildVesselCandidates(rank12)
        val strongerHost = vessels.first { it.id == "living_golden_core_elder" }
        val rejectedRes = engine.dantianAndSoulEngine.attemptVesselReincarnation(rank12, strongerHost, SeededRNG(5L))
        assertFalse(rejectedRes.succeeded)

        val weakerHost = vessels.first { it.id == "living_weak_initiate" }
        assertTrue(weakerHost.hostPowerBeforeCycle <= rank12.expansion.soul.playerPowerAtReincarnationEntry!!)
    }

    @Test
    fun roomAndRepository_persistsAndRestoresExpansionState() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao())
            val engine = GameEngine()
            var hero = engine.createNewCharacter(
                name = "Persisted Hero",
                gender = Gender.FEMALE,
                startingRegion = testRegion(),
                traits = listOf(Trait.GENIUS),
                customSeed = 888L,
                background = CharacterBackground.MERCHANT_FAMILY,
                spiritualRoot = SpiritualRootType.DUAL_FIRE_WATER
            )
            // Dantian starts locked; cultivating before opening leaves progress unchanged
            val lockedTrain = engine.dantianAndSoulEngine.cultivateDantian(hero)
            assertFalse(lockedTrain.first.expansion.dantian.dantianOpened)
            assertEquals(0, lockedTrain.first.expansion.dantian.rootGrowthProgress)

            hero = hero.copy(
                stats = hero.stats.copy(wealth = 500L),
                expansion = hero.expansion.copy(
                    meridianProfile = com.example.data.model.MeridianProfile(stage = com.example.data.model.MeridianStage.OPEN)
                )
            )
            hero = engine.dantianAndSoulEngine.openDantian(hero).first
            assertTrue(hero.expansion.dantian.dantianOpened)
            hero = engine.dantianAndSoulEngine.cultivateDantian(hero).first
            assertTrue(hero.expansion.dantian.rootGrowthProgress > 0)
            hero = engine.storyEngine.applyChoice(hero, "MIDDLE_BLOOD_CAVE_08", "mbc8_a").character

            repo.saveCharacter(hero, AppLanguage.ARABIC)
            val loaded = repo.getCharacterOnce(hero.id)
            assertNotNull(loaded)
            assertEquals(CharacterBackground.MERCHANT_FAMILY, loaded!!.expansion.background)
            assertEquals(SpiritualRootType.DUAL_FIRE_WATER, loaded.expansion.dantian.rootType)
            assertEquals(hero.expansion.dantian.rootGrowthProgress, loaded.expansion.dantian.rootGrowthProgress)
            assertEquals(hero.expansion.manualFragments.size, loaded.expansion.manualFragments.size)
            assertEquals(hero.expansion.actionPoints, loaded.expansion.actionPoints)
        } finally {
            db.close()
        }
    }
}
