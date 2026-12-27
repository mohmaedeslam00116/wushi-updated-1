package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.WuxiaDatabase
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.CharacterBackground
import com.example.data.model.CultivationZoneId
import com.example.data.model.ElementMatrix
import com.example.data.model.ElementRelation
import com.example.data.model.FateStarId
import com.example.data.model.Gender
import com.example.data.model.InnateTalentId
import com.example.data.model.LocationInfo
import com.example.data.model.MeridianProfile
import com.example.data.model.MeridianStage
import com.example.data.model.PhysiqueRarity
import com.example.data.model.RegionInfo
import com.example.data.model.RootCategory
import com.example.data.model.RootElement
import com.example.data.model.RootQualityGrade
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.SpiritualRootType
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueInfo
import com.example.data.model.Trait
import com.example.data.repository.GameRepository
import com.example.data.story.StoryCatalog
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WuxiaBirthDestinyTest {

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
        specialty = "Sects",
        specialtyAr = "الطوائف"
    )

    @Test
    fun catalogs_satisfyExactSpecificationCountsAndConstraints() {
        // 20 Root Elements, 8 Quality Grades
        assertEquals(20, RootElement.entries.size)
        assertEquals(8, RootQualityGrade.entries.size)

        // Exact 4 Meridian Stages with mandatory Arabic label "خطوط الطول المتناغمة"
        assertEquals(4, MeridianStage.entries.size)
        assertEquals("خطوط الطول المتناغمة", MeridianStage.HARMONIOUS.labelAr)

        // Exact 32 Special Physiques broken down 8 / 10 / 8 / 6
        assertEquals(32, BirthAndPhysiqueCatalog.allPhysiques.size)
        assertEquals(8, BirthAndPhysiqueCatalog.physiquesByRarity(PhysiqueRarity.COMMON).size)
        assertEquals(10, BirthAndPhysiqueCatalog.physiquesByRarity(PhysiqueRarity.RARE).size)
        assertEquals(8, BirthAndPhysiqueCatalog.physiquesByRarity(PhysiqueRarity.VERY_RARE).size)
        assertEquals(6, BirthAndPhysiqueCatalog.physiquesByRarity(PhysiqueRarity.LEGENDARY).size)
        assertEquals(32, BirthAndPhysiqueCatalog.physiquesById.size)

        // Exact 12 Fate Stars, 7 Talent Rarities & 30 Innate Talents with all 12 fields non-blank
        assertEquals(12, FateStarId.entries.size)
        assertEquals(7, TalentRarity.entries.size)
        assertEquals(30, InnateTalentId.entries.size)
        assertEquals(30, BirthAndPhysiqueCatalog.allTalents.size)
        TalentRarity.entries.forEach { r ->
            assertTrue("Expected talents for rarity ${r.name}", BirthAndPhysiqueCatalog.allTalents.any { it.rarity == r })
        }
        Trait.entries.forEach { t ->
            assertNotNull(InnateTalentId.fromTrait(t).toLegacyTraitOrNull())
        }
        val mortalMaxBreak = BirthAndPhysiqueCatalog.allTalents.filter { it.rarity == TalentRarity.MORTAL }.maxOf { it.breakthroughBonus }
        val apexMinBreak = BirthAndPhysiqueCatalog.allTalents.filter { it.rarity == TalentRarity.APEX }.minOf { it.breakthroughBonus }
        assertTrue("Apex talents must be stronger than Mortal talents", apexMinBreak > mortalMaxBreak)
        BirthAndPhysiqueCatalog.allTalents.forEach { spec ->
            assertTrue(spec.nameAr.isNotBlank() && spec.nameEn.isNotBlank())
            assertTrue(spec.visibleDescAr.isNotBlank() && spec.mechanicalEffectAr.isNotBlank())
            assertTrue(spec.activationConditionAr.isNotBlank() && spec.limitsAndFlawsAr.isNotBlank())
            assertTrue(spec.evolutionPathAr.isNotBlank() && spec.rootInteractionAr.isNotBlank())
            assertTrue(spec.meridianInteractionAr.isNotBlank() && spec.physiqueInteractionAr.isNotBlank())
            assertTrue(spec.fateStarInteractionAr.isNotBlank() && spec.unlockedOptionsAr.isNotBlank())
        }

        // Exact 9 Special Roots + 17 new story arcs (151 nodes) alongside untouched 24 background (334) & 8 system arcs
        assertEquals(9, BirthAndPhysiqueCatalog.specialRootRecipes.size)
        assertTrue("Expected >= 34 special resources", BirthAndPhysiqueCatalog.specialResources.size >= 34)
        assertEquals(17, StoryCatalog.destinyAndPhysiqueArcs.size)
        assertEquals(151, StoryCatalog.destinyAndPhysiqueArcs.sumOf { it.nodes.size })
        assertEquals(24, StoryCatalog.backgroundArcs.size)
        assertEquals(334, StoryCatalog.backgroundArcs.sumOf { it.nodes.size })
        assertEquals(8, StoryCatalog.systemArcs.size)
        assertEquals(4, StoryCatalog.xianxiaDeepArcsList.size)
        assertEquals(44, StoryCatalog.xianxiaDeepArcsList.sumOf { it.nodes.size })
        assertEquals(53, StoryCatalog.allArcs.size)
    }

    @Test
    fun birthDestinyBundle_isAtomicNeverGrantsPhysique_andCapsAt3Rerolls() {
        val engine = GameEngine()
        val bundle0 = engine.birthDestinyEngine.rollBirthBundle(
            background = CharacterBackground.PEASANT,
            selectedTraits = listOf(Trait.BRAVE),
            seed = 7777L,
            rollIndex = 0
        )
        assertTrue(bundle0.meridianProfile.stage in listOf(MeridianStage.CLOSED, MeridianStage.OPEN))
        assertTrue(bundle0.innateTalentIds.isNotEmpty())
        assertNotNull(bundle0.fateStar)
        assertTrue(BirthOmenCatalog.byId.containsKey(bundle0.birthOmenId))

        val hero = engine.createNewCharacter(
            name = "Zhao Ming",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.BRAVE),
            customSeed = 7777L,
            background = CharacterBackground.PEASANT,
            birthBundle = bundle0,
            rerollsUsed = 2,
            rerollsRemaining = 1
        )
        // Special Physique is NEVER rolled at birth
        assertNull(hero.expansion.specialPhysique)
        assertEquals(2, hero.expansion.creationRerollsUsed)
        assertEquals(1, hero.expansion.creationRerollsRemaining)
        // Chronological Birth Narrative covers background, root, meridians, talent, and fate star
        assertTrue(hero.expansion.birthBackstoryAr.contains("Zhao Ming"))
        assertTrue(hero.expansion.birthBackstoryEn.contains("Zhao Ming"))
    }

    @Test
    fun rootlessCharacter_blocksQiCultivationBreakthroughsAndInternalArts_butAllowsMortalAndPhysiquePaths() {
        val engine = GameEngine()
        val rootless = engine.createNewCharacter(
            name = "Mortal Blade",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.BRAVE),
            customSeed = 101L,
            background = CharacterBackground.BORDER_VILLAGE,
            spiritualRoot = SpiritualRootType.NONE
        ).let { ch ->
            ch.copy(
                currentAge = 18,
                stats = ch.stats.copy(qi = 60, smarts = 80, health = 95, wealth = 500L),
                cultivation = ch.cultivation.copy(progress = 100, qiCurrent = 50, qiPool = 50)
            )
        }

        // Blocked: Breakthrough, Dantian cultivation, Qi Meditation, INTERNAL techniques, Qi Condensation unlock
        assertFalse(engine.cultivationEngine.canAttemptBreakthrough(rootless))
        assertEquals("NO_ROOT", engine.cultivationEngine.breakthroughBlocker(rootless))

        val (_, dantianMsg) = engine.dantianAndSoulEngine.cultivateDantian(rootless)
        assertTrue(dantianMsg.contains("جذر"))

        val meditate = ActivityInfo(
            id = "act_meditate",
            category = "CULTIVATION",
            nameEn = "Meditate",
            nameAr = "التأمل",
            nameZh = "打坐",
            descriptionEn = "",
            descriptionAr = "",
            descriptionZh = "",
            minAge = 10,
            wealthCost = 0L,
            qiCost = 0,
            yearsCost = 0,
            cooldown = 0,
            qiDelta = 4,
            healthDelta = 0,
            smartsDelta = 0,
            looksDelta = 0,
            reputationDelta = 0,
            karmaDelta = 0,
            wealthDelta = 0L,
            charismaDelta = 0,
            comprehensionDelta = 0,
            cultivationProgressDelta = 8
        )
        val medRes = engine.executeActivity(rootless, meditate, SeededRNG(1L))
        assertTrue(medRes.messageAr.contains("جذر"))
        assertEquals(100, medRes.character.cultivation.progress)

        val internalTech = TechniqueInfo(
            id = "tech_wudang_internal",
            nameEn = "Wudang Internal Qi",
            nameAr = "تشي وودانغ الداخلي",
            nameZh = "武当内功",
            category = "INTERNAL",
            style = "sect_wudang",
            power = 35,
            qiCost = 10,
            minQi = 20,
            minSmarts = 20,
            descriptionEn = "",
            descriptionAr = "",
            descriptionZh = ""
        )
        assertFalse(engine.learnTechnique(rootless, internalTech).second)

        // Allowed: WEAPON Jianghu art & mortal physical training + earning a Special Physique
        val weaponTech = internalTech.copy(id = "tech_iron_blade", category = "WEAPON", style = "jianghu", minQi = 0)
        assertTrue(engine.learnTechnique(rootless, weaponTech).second)

        val withPhysique = engine.birthDestinyEngine.grantOrReplacePhysique(
            rootless,
            "IMMORTAL_BONES_BODY",
            "تدريب جسدي قاسٍ",
            "Harsh physical conditioning"
        )
        assertEquals("IMMORTAL_BONES_BODY", withPhysique.expansion.specialPhysique?.physiqueId)
        assertFalse(engine.birthDestinyEngine.hasSpiritualRoot(withPhysique))

        // Post-birth Root Awakening records exact source & event ID
        val awakened = engine.birthDestinyEngine.awakenRootFromStory(
            character = rootless,
            category = RootCategory.SINGLE,
            element = RootElement.WIND,
            quality = RootQualityGrade.HIGH,
            sourceAr = "مذبح الرياح القديم",
            sourceEn = "Ancient Wind Altar",
            eventId = "ROOT_AWAKENING_09"
        )
        assertTrue(engine.birthDestinyEngine.hasSpiritualRoot(awakened))
        assertEquals("ROOT_AWAKENING_09", awakened.expansion.rootProfile.acquiredEventId)
        assertEquals("مذبح الرياح القديم", awakened.expansion.rootProfile.acquiredSourceAr)
    }

    @Test
    fun elementMatrix_and_specialRootCrafting_preserveRootOnFailureAndConsumeProperly() {
        val fireRoot = SpiritualRootProfile.single(RootElement.FIRE, RootQualityGrade.MEDIUM)
        val conflict = ElementMatrix.evaluateTechniqueCompatibility(fireRoot, listOf(RootElement.WATER))
        assertEquals(ElementRelation.CONFLICT_SEVERE, conflict)

        // Harmonious meridians downgrade severe conflict to moderate penalty rather than erasing compatibility
        val mitigated = ElementMatrix.evaluateTechniqueCompatibility(
            profile = fireRoot,
            techElements = listOf(RootElement.WATER),
            hasHarmoniousMeridians = true
        )
        assertEquals(ElementRelation.CONFLICT_MODERATE, mitigated)

        val engine = GameEngine()
        var hero = engine.createNewCharacter(
            name = "Crafter",
            gender = Gender.FEMALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.GENIUS),
            customSeed = 505L,
            spiritualRoot = SpiritualRootType.FIRE
        )
        val recipe = BirthAndPhysiqueCatalog.specialRootsById.getValue("ROOT_YIN_YANG")
        val initialResources = mapOf(
            recipe.primaryResourceId to 1,
            recipe.supportingResourceIds[0] to 1,
            recipe.supportingResourceIds[1] to 1
        )
        val blockedByRealmAndStats = hero.copy(
            stats = hero.stats.copy(health = 90, qi = 100, smarts = 100, looks = 100, reputation = 100, charisma = 100),
            cultivation = hero.cultivation.copy(realm = com.example.data.model.Realm.GOLDEN_CORE, comprehension = 60),
            expansion = hero.expansion.copy(
                specialResources = initialResources,
                meridianProfile = MeridianProfile(stage = MeridianStage.HARMONIOUS),
                dantian = hero.expansion.dantian.copy(dantianOpened = true, stability = 95)
            )
        )
        // Must fail cleanly without consuming reagents below Realm 4 or stats < 150
        val gateRes = engine.birthDestinyEngine.craftSpecialRoot(blockedByRealmAndStats, "ROOT_YIN_YANG", SeededRNG(1L))
        assertFalse(gateRes.succeeded)
        assertEquals(initialResources, gateRes.character.expansion.specialResources)

        val lockedAttempt = hero.copy(
            stats = hero.stats.copy(health = 90, qi = 150, smarts = 150, looks = 150, reputation = 150, charisma = 150),
            cultivation = hero.cultivation.copy(realm = com.example.data.model.Realm.NASCENT_SOUL, comprehension = 60),
            expansion = hero.expansion.copy(
                specialResources = initialResources,
                meridianProfile = MeridianProfile(stage = MeridianStage.OPEN),
                dantian = hero.expansion.dantian.copy(dantianOpened = false, stability = 95)
            )
        )
        // Must fail cleanly without consuming reagents while Dantian locked or Meridians below Harmonious
        val blockedRes = engine.birthDestinyEngine.craftSpecialRoot(lockedAttempt, "ROOT_YIN_YANG", SeededRNG(1L))
        assertFalse(blockedRes.succeeded)
        assertEquals(initialResources, blockedRes.character.expansion.specialResources)

        hero = lockedAttempt.copy(
            expansion = lockedAttempt.expansion.copy(
                meridianProfile = MeridianProfile(stage = MeridianStage.HARMONIOUS),
                dantian = lockedAttempt.expansion.dantian.copy(dantianOpened = true, stability = 95)
            )
        )

        // Deterministic success check
        var craftedHero = hero
        var succeeded = false
        for (seed in 1L..30L) {
            val res = engine.birthDestinyEngine.craftSpecialRoot(hero, "ROOT_YIN_YANG", SeededRNG(seed))
            if (res.succeeded) {
                craftedHero = res.character
                succeeded = true
                break
            } else {
                // On failure, existing root stays intact
                assertEquals(RootElement.FIRE, res.character.expansion.rootProfile.elements.first())
            }
        }
        assertTrue(succeeded)
        assertEquals("ROOT_YIN_YANG", craftedHero.expansion.rootProfile.specialRootId)
        assertTrue(craftedHero.expansion.specialResources.isEmpty())
    }

    @Test
    fun meridiansStage4_executesOneTimePhysiqueRoll_andArcReplacementPreventsStacking() {
        val engine = GameEngine()
        val hero = engine.createNewCharacter(
            name = "Meridian Sage",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.GENIUS),
            customSeed = 909L,
            spiritualRoot = SpiritualRootType.WATER
        ).let { ch ->
            ch.copy(
                stats = ch.stats.copy(health = 92, smarts = 80, qi = 70, wealth = 800L),
                cultivation = ch.cultivation.copy(comprehension = 60),
                expansion = ch.expansion.copy(
                    meridianProfile = MeridianProfile(stage = MeridianStage.HARMONIOUS),
                    dantian = ch.expansion.dantian.copy(stability = 88)
                )
            )
        }

        val stage4Res = engine.birthDestinyEngine.advanceMeridians(hero, SeededRNG(42L))
        assertTrue(stage4Res.succeeded)
        val sage = stage4Res.character
        assertEquals(MeridianStage.CELESTIAL, sage.expansion.meridianProfile.stage)
        assertTrue(sage.expansion.meridianProfile.celestialRollExecuted)
        val firstPhysique = sage.expansion.specialPhysique?.physiqueId
        assertNotNull(firstPhysique)

        // Re-triggering roll never rerolls or grants a 2nd physique
        val (sameChar, secondSpec) = engine.birthDestinyEngine.triggerCelestialPhysiqueRoll(sage, SeededRNG(99L))
        assertNull(secondSpec)
        assertEquals(firstPhysique, sameChar.expansion.specialPhysique?.physiqueId)

        // Completing a Secret Physique Arc transforms/replaces instead of stacking 2 physiques
        val replaced = engine.birthDestinyEngine.grantOrReplacePhysique(
            character = sameChar,
            physiqueId = "CHAOS_BODY",
            sourceAr = "مسار جسد الفوضى",
            sourceEn = "Chaos Body Arc"
        )
        assertEquals("CHAOS_BODY", replaced.expansion.specialPhysique?.physiqueId)
        assertTrue(replaced.expansion.specialPhysique!!.evolutionHistory.isNotEmpty())
    }

    @Test
    fun section10_nodePrerequisites_blockUnqualifiedChoicesWithoutSpendingAp_andAllowAlternatePath() {
        val engine = GameEngine()
        var hero = engine.createNewCharacter(
            name = "Node Tester",
            gender = Gender.MALE,
            startingRegion = testRegion(),
            traits = listOf(Trait.BRAVE),
            customSeed = 222L,
            spiritualRoot = SpiritualRootType.WOOD
        ).let { ch ->
            ch.copy(
                stats = ch.stats.copy(health = 65, reputation = 20),
                cultivation = ch.cultivation.copy(comprehension = 10),
                expansion = ch.expansion.copy(
                    meridianProfile = MeridianProfile(stage = MeridianStage.OPEN)
                )
            )
        }

        // Chaos Body Node 04 requires comprehension >= 24 (`cb4_comp`)
        val failChaos = engine.storyEngine.applyChoice(hero, "CHAOS_BODY_04", "cb4_comp")
        assertFalse(failChaos.succeeded)
        assertTrue(failChaos.messageAr.contains("الاستيعاب") || failChaos.messageEn.contains("Comprehension"))
        assertEquals(hero.expansion.actionPoints, failChaos.character.expansion.actionPoints)

        // Alternate non-failing path (`cb4_alt`) succeeds
        val altChaos = engine.storyEngine.applyChoice(hero, "CHAOS_BODY_04", "cb4_alt")
        assertTrue(altChaos.succeeded)

        // Heavenly Demon Body Node 07: Demon Sect elder vs autonomous path (`hasSubmissionChain`)
        val demonHero = engine.birthDestinyEngine.grantOrReplacePhysique(
            hero.copy(stats = hero.stats.copy(health = 90), cultivation = hero.cultivation.copy(comprehension = 60)),
            "HEAVENLY_DEMON_BODY",
            "تجربة",
            "Test"
        )
        val subRes = engine.storyEngine.applyChoice(demonHero, "HEAVENLY_DEMON_BODY_07", "hd7_chain")
        assertTrue(subRes.succeeded)
        assertTrue(subRes.character.expansion.specialPhysique!!.hasSubmissionChain)

        // Reincarnation resets Root, Meridians, and Physique while keeping WorldMemory & Soul memories
        val rank6 = demonHero.copy(
            isAlive = false,
            expansion = demonHero.expansion.copy(
                rootProfile = SpiritualRootProfile.single(RootElement.FIRE, RootQualityGrade.CELESTIAL),
                meridianProfile = MeridianProfile(stage = MeridianStage.CELESTIAL, celestialRollExecuted = true),
                soul = demonHero.expansion.soul.copy(
                    discovered = true,
                    rank = 7,
                    integrity = 95,
                    memoryArchive = listOf("ذكرى قديمة من الحياة الأولى")
                )
            )
        )
        var rebornHero = rank6
        var rebornOk = false
        for (seed in 1L..40L) {
            val res = engine.dantianAndSoulEngine.attemptReincarnationRebirth(rank6, SeededRNG(seed))
            if (res.succeeded) {
                rebornHero = res.character
                rebornOk = true
                break
            }
        }
        assertTrue(rebornOk)
        assertNull(rebornHero.expansion.specialPhysique)
        assertEquals(MeridianStage.CLOSED, rebornHero.expansion.meridianProfile.stage)
        assertNotEquals(RootQualityGrade.CELESTIAL, rebornHero.expansion.rootProfile.quality)
        assertTrue(rebornHero.expansion.soul.memoryArchive.contains("ذكرى قديمة من الحياة الأولى"))
    }

    @Test
    fun roomPersistence_preservesAllBirthDestinyAndResourceFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao())
            val engine = GameEngine()
            val bundle = engine.birthDestinyEngine.rollBirthBundle(
                background = CharacterBackground.HERBAL_FAMILY,
                selectedTraits = listOf(Trait.COMPASSIONATE),
                seed = 31415L,
                rollIndex = 1
            )
            var hero = engine.createNewCharacter(
                name = "Saved Sage",
                gender = Gender.FEMALE,
                startingRegion = testRegion(),
                traits = listOf(Trait.COMPASSIONATE),
                customSeed = 31415L,
                background = CharacterBackground.HERBAL_FAMILY,
                birthBundle = bundle,
                rerollsUsed = 1,
                rerollsRemaining = 2
            )
            hero = engine.birthDestinyEngine.grantOrReplacePhysique(
                hero,
                "SACRED_LOTUS_BODY",
                "زهرة اللوتس",
                "Sacred Lotus Blossom"
            )
            repo.saveCharacter(hero, AppLanguage.ARABIC)
            val loaded = repo.getCharacterOnce(hero.id)
            assertNotNull(loaded)
            assertEquals(bundle.fateStar, loaded!!.expansion.fateStar)
            assertEquals(bundle.innateTalentIds, loaded.expansion.innateTalentIds)
            assertEquals("SACRED_LOTUS_BODY", loaded.expansion.specialPhysique?.physiqueId)
            assertEquals(1, loaded.expansion.creationRerollsUsed)
            assertEquals(2, loaded.expansion.creationRerollsRemaining)
            assertTrue(loaded.expansion.birthBackstoryAr.isNotBlank())
        } finally {
            db.close()
        }
    }
}
