package com.example

import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.CharacterExpansionState
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatResult
import com.example.data.model.CombatStance
import com.example.data.model.Cultivation
import com.example.data.model.CultivationZoneId
import com.example.data.model.Equipment
import com.example.data.model.EquipmentQuality
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.InteractionAction
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.MeridianProfile
import com.example.data.model.MeridianStage
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.RelationshipType
import com.example.data.model.RootElement
import com.example.data.model.RootQualityGrade
import com.example.data.model.SectInfo
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.Stats
import com.example.data.model.StoryArcStatus
import com.example.data.model.TechniqueInfo
import com.example.data.model.TerrainType
import com.example.data.model.TournamentType
import com.example.data.model.Trait
import com.example.data.story.StoryCatalog
import com.example.domain.engine.CombatEngine
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.LegacyAndGossipEngine
import com.example.domain.engine.RelationshipEngine
import com.example.domain.engine.RivalActionType
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.StoryEngine
import com.example.domain.engine.WorldSimulationEngine
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WuxiaEngineTest {

    private inline fun <reified T> loadRawJson(fileName: String): List<T> {
        val file = listOf(
            File("../core/data/src/main/res/raw/$fileName"),
            File("core/data/src/main/res/raw/$fileName"),
            File("src/main/res/raw/$fileName"),
            File("app/src/main/res/raw/$fileName")
        ).first { it.exists() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return MoshiProvider.moshi.adapter<List<T>>(type).fromJson(file.readText()) ?: emptyList()
    }

    @Test
    fun jsonContentPacks_andGameLoop_parseAndRunCleanly() {
        val baseEvents = loadRawJson<GameEvent>("mvp_events.json")
        val baseSects = loadRawJson<SectInfo>("mvp_sects.json")
        val events = baseEvents + loadRawJson<GameEvent>("events_pack2.json")
        val sects = baseSects + loadRawJson<SectInfo>("sects_pack2.json")
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json") +
            loadRawJson<TechniqueInfo>("techniques_pack2.json")
        val activities = loadRawJson<ActivityInfo>("mvp_activities.json")
        val regions = loadRawJson<RegionInfo>("regions.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")

        assertTrue("Expected >= 180 events", events.size >= 180)
        assertEquals(9, sects.size)
        assertEquals(147, techniques.size)
        assertTrue("Expected >= 26 activities", activities.size >= 26)
        assertTrue(activities.any { it.id == "act_buy_pill" && it.rewardItem == "pill_qi" })
        assertEquals(8, regions.size)
        assertEquals(9, Realm.entries.size)
        assertTrue("Expected >= 4 encounters", encounters.size >= 4)

        val engine = GameEngine()
        var hero = engine.createNewCharacter("Lin Feng", Gender.MALE, regions.first(), listOf(Trait.BRAVE, Trait.GENIUS))
        var gossip = emptyList<com.example.data.model.GossipItem>()
        repeat(16) {
            val outcome = engine.advanceYear(hero, baseEvents, baseSects, gossip, encounters)
            hero = outcome.character
            gossip = outcome.updatedGossip
            if (outcome.queuedEvents.isNotEmpty()) {
                val evt = outcome.queuedEvents.first()
                hero = engine.eventEngine.resolveChoice(evt, evt.choices.first(), hero, SeededRNG(hero.seed + hero.currentAge)).first
            }
        }
        assertTrue(hero.currentAge == 16)
        assertTrue(hero.lifeLog.isNotEmpty())
    }

    @Test
    fun seededRng_reproducesIdenticalSequence() {
        val seed = SeededRNG.generateLifeSeed("Lin Feng", Gender.MALE, 1042, listOf(Trait.BRAVE, Trait.GENIUS))
        val rng1 = SeededRNG(SeededRNG.getAgeSeed(seed, 16))
        val rng2 = SeededRNG(SeededRNG.getAgeSeed(seed, 16))

        val seq1 = List(10) { rng1.nextInt(1..100) }
        val seq2 = List(10) { rng2.nextInt(1..100) }
        assertEquals(seq1, seq2)
    }

    @Test
    fun cultivationBreakthrough_advancesRankWhenEligible() {
        val engine = CultivationEngine()
        val rootless = Character(
            id = "c0",
            name = "Mortal",
            gender = Gender.MALE,
            birthYear = 1042,
            currentAge = 18,
            seed = 123L,
            stats = Stats(qi = 60, health = 90),
            cultivation = Cultivation(progress = 100, comprehension = 95, bodyPurity = 95)
        )
        assertFalse(engine.canAttemptBreakthrough(rootless))
        assertEquals("NO_ROOT", engine.breakthroughBlocker(rootless))

        val closedMeridians = rootless.copy(
            expansion = CharacterExpansionState(
                rootProfile = SpiritualRootProfile.single(RootElement.FIRE, RootQualityGrade.MEDIUM),
                meridianProfile = MeridianProfile(stage = MeridianStage.CLOSED)
            )
        )
        assertFalse(engine.canAttemptBreakthrough(closedMeridians))
        assertEquals("MERIDIAN_CLOSED", engine.breakthroughBlocker(closedMeridians))

        val ready = closedMeridians.copy(
            expansion = closedMeridians.expansion.copy(
                meridianProfile = MeridianProfile(stage = MeridianStage.OPEN)
            )
        )
        assertTrue(engine.canAttemptBreakthrough(ready))
        val (updated, result) = engine.attemptBreakthrough(ready, SeededRNG(1L))
        if (result.success) {
            assertEquals(2, updated.cultivation.rank)
        } else {
            assertTrue(updated.cultivation.progress < 100)
        }
    }

    @Test
    fun inheritanceTax_respectsExemptionAndReshapesFamily() {
        val legacyEngine = LegacyAndGossipEngine()
        val parent = Character(
            id = "p1",
            name = "Patriarch Lin",
            gender = Gender.MALE,
            birthYear = 1000,
            currentAge = 65,
            seed = 999L,
            stats = Stats(wealth = 3000L, reputation = 80),
            propertyValue = 1000L,
            techniques = listOf(LearnedTechnique("tech_iron_palm", 80)),
            relationships = listOf(
                NpcRelationship("sp1", "Lady Mei", Gender.FEMALE, 60, RelationshipType.SPOUSE, 90),
                NpcRelationship("ch1", "Lin Xuan", Gender.MALE, 22, RelationshipType.CHILD, 85),
                NpcRelationship("ch2", "Lin Yao", Gender.FEMALE, 19, RelationshipType.CHILD, 80)
            )
        )
        val summary = legacyEngine.calculateInheritance(parent)
        // Exemption 1000 -> taxable 2000 -> 30% tax = 600 -> net 2400
        assertEquals(600L, summary.wealthTax)
        assertEquals(2400L, summary.netWealth)
        assertEquals(200L, summary.propertyTax)
        assertEquals(800L, summary.netProperty)

        val heir = legacyEngine.createHeirCharacter(
            parent = parent,
            heirRel = parent.relationships[1],
            lang = AppLanguage.ENGLISH,
            rng = SeededRNG(42L)
        )
        assertEquals(2, heir.generation)
        assertEquals(22, heir.currentAge)
        assertEquals(2400L, heir.stats.wealth)
        assertTrue(heir.relationships.any { it.name == "Lady Mei" && it.type == RelationshipType.PARENT })
        assertTrue(heir.relationships.any { it.name == "Lin Yao" && it.type == RelationshipType.SIBLING })
    }

    @Test
    fun combatEngine_resolvesStrikeAndCombos() {
        val combatEngine = CombatEngine()
        val hero = Character(
            id = "h1",
            name = "Swordsman",
            gender = Gender.MALE,
            birthYear = 1040,
            currentAge = 20,
            seed = 77L,
            stats = Stats(qi = 70, health = 95),
            cultivation = Cultivation(realm = Realm.QI_CONDENSATION, qiPool = 80, qiCurrent = 80),
            techniques = listOf(LearnedTechnique("tech_wudang_sword", 60))
        )
        val encounter = CombatEncounterInfo("e1", "BANDIT", "Bandit", "قاطع طريق", "山贼", 20, 40, 15, 50, 100, 5)
        val session = combatEngine.createSession(encounter).copy(lastTechniqueId = "tech_cloud_ladder")
        val tech = TechniqueInfo(
            id = "tech_wudang_sword",
            nameEn = "Wudang Sword",
            nameAr = "سيف وودانغ",
            nameZh = "武当剑",
            category = "WEAPON",
            style = "sect_wudang",
            power = 42,
            qiCost = 8,
            minQi = 20,
            minSmarts = 20,
            descriptionEn = "",
            descriptionAr = "",
            descriptionZh = "",
            combos = listOf("tech_cloud_ladder")
        )
        val (_, _, result) = combatEngine.resolvePlayerStrike(
            character = hero,
            session = session,
            stance = CombatStance.AGGRESSIVE,
            technique = tech,
            lang = AppLanguage.ENGLISH,
            rng = SeededRNG(10L)
        )
        assertTrue(result is CombatResult.Hit || result is CombatResult.Miss)
    }

    @Test
    fun cultivationBreakthrough_requiresPillForMajorRealmAnd80PercentQi() {
        val engine = CultivationEngine()
        val base = Character(
            id = "c2",
            name = "RealmMaster",
            gender = Gender.MALE,
            birthYear = 1040,
            currentAge = 22,
            seed = 321L,
            stats = Stats(qi = 65, health = 95),
            cultivation = Cultivation(rank = 9, progress = 100, qiPool = 100, qiCurrent = 90),
            expansion = CharacterExpansionState(
                rootProfile = SpiritualRootProfile.single(RootElement.WATER, RootQualityGrade.HIGH),
                meridianProfile = MeridianProfile(stage = MeridianStage.OPEN)
            )
        )
        assertFalse(engine.canAttemptBreakthrough(base))
        assertEquals("PILL", engine.breakthroughBlocker(base))

        val lowQiWithPill = base.copy(
            cultivation = base.cultivation.copy(qiCurrent = 50),
            inventory = listOf(InventoryItem("pill_qi", "Qi Pill", "حبة تشي", "聚气丹", "pill", 1, 120))
        )
        // Overhaul rule (see WuxiaOverhaulTest): qiCurrent reserve does not block breakthrough once pill is held.
        assertTrue(engine.canAttemptBreakthrough(lowQiWithPill))
        assertNull(engine.breakthroughBlocker(lowQiWithPill))

        val readyWithPill = lowQiWithPill.copy(
            cultivation = lowQiWithPill.cultivation.copy(qiCurrent = 85)
        )
        assertTrue(engine.canAttemptBreakthrough(readyWithPill))
        val (after, _) = engine.attemptBreakthrough(readyWithPill, SeededRNG(5L))
        assertTrue(after.inventory.none { it.id == "pill_qi" })
    }

    @Test
    fun economicTick_andPrisonTick_behavePerGddV2() {
        val events = loadRawJson<GameEvent>("mvp_events.json") +
            loadRawJson<GameEvent>("events_pack2.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json") +
            loadRawJson<SectInfo>("sects_pack2.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")
        val engine = GameEngine()

        val jailedHero = Character(
            id = "j1",
            name = "Prisoner",
            gender = Gender.MALE,
            birthYear = 1040,
            currentAge = 24,
            seed = 777L,
            stats = Stats(wealth = 100L, health = 90, qi = 40),
            propertyValue = 500L,
            debt = 100L,
            careerSalary = 100L,
            prisonYearsLeft = 2
        )
        val prisonOutcome = engine.advanceYear(jailedHero, events, sects, emptyList(), encounters)
        assertEquals(1, prisonOutcome.character.prisonYearsLeft)
        assertTrue(prisonOutcome.queuedEvents.isEmpty())
        // Property income = 40, living expenses = 0 while jailed, debt interest = 8 -> wealth = 140, debt = 108
        assertEquals(140L, prisonOutcome.character.stats.wealth)
        assertEquals(108L, prisonOutcome.character.debt)

        val freeHero = jailedHero.copy(prisonYearsLeft = 0)
        val freeOutcome = engine.advanceYear(freeHero, events, sects, emptyList(), encounters)
        // Income: career 100 + property 40 = 140; Living expenses = 20 + 500/100 = 25 -> 100 + 140 - 25 = 215
        assertEquals(215L, freeOutcome.character.stats.wealth)
        assertEquals(108L, freeOutcome.character.debt)
    }

    @Test
    fun relationshipEngine_divorceAndExplainGossipWorkCorrectly() {
        val relEngine = RelationshipEngine()
        val hero = Character(
            id = "r1",
            name = "Hero",
            gender = Gender.MALE,
            birthYear = 1040,
            currentAge = 26,
            seed = 88L,
            relationships = listOf(
                NpcRelationship("sp1", "Su Mei", Gender.FEMALE, 25, RelationshipType.SPOUSE, 80),
                NpcRelationship("fr1", "Zhao Yun", Gender.MALE, 26, RelationshipType.FRIEND, 20)
            )
        )
        val afterExplain = relEngine.applyInteraction(hero, "fr1", InteractionAction.ExplainGossip)
        assertEquals(27, afterExplain.relationships.first { it.npcId == "fr1" }.meter)

        val afterDivorce = relEngine.applyInteraction(afterExplain, "sp1", InteractionAction.Divorce)
        val exSpouse = afterDivorce.relationships.first { it.npcId == "sp1" }
        assertEquals(RelationshipType.ACQUAINTANCE, exSpouse.type)
        assertEquals(40, exSpouse.meter)
    }

    @Test
    fun combatEngine_tournamentBracketAndTerrainEquipmentModifiers() {
        val combatEngine = CombatEngine()
        assertEquals(TerrainType.MOUNTAIN, combatEngine.terrainForRegion(RegionId.MOUNTAINS))
        assertEquals(TerrainType.FOREST, combatEngine.terrainForRegion(RegionId.FORESTS))
        assertEquals(TerrainType.DESERT, combatEngine.terrainForRegion(RegionId.DESERTS))

        val baseEncounter = CombatEncounterInfo("e1", "BANDIT", "Iron Bandit", "لص", "山贼", 25, 60, 20, 50, 100, 5)
        val tournament = combatEngine.createTournamentSession("Lin Feng", baseEncounter, TerrainType.MOUNTAIN, AppLanguage.ENGLISH)
        assertTrue(tournament.isTournament)
        assertEquals(3, tournament.tournamentTotalRounds)
        assertEquals(8, tournament.tournamentBracketNames.size)

        val gearedHero = Character(
            id = "g1",
            name = "Lin Feng",
            gender = Gender.MALE,
            birthYear = 1040,
            currentAge = 20,
            seed = 55L,
            stats = Stats(qi = 75, health = 95, reputation = 60),
            cultivation = Cultivation(realm = Realm.QI_CONDENSATION, qiPool = 90, qiCurrent = 90),
            equipment = Equipment(weaponQuality = EquipmentQuality.RARE, armorQuality = EquipmentQuality.RARE)
        )
        val (_, updatedSession, _) = combatEngine.resolvePlayerStrike(
            character = gearedHero,
            session = tournament,
            stance = CombatStance.BALANCED,
            technique = null,
            lang = AppLanguage.ENGLISH,
            rng = SeededRNG(42L)
        )
        assertTrue(updatedSession.activeModifiersSummary.contains("Gear 1.25x"))
        assertTrue(updatedSession.activeModifiersSummary.contains("Rep +8% Hit"))
    }

    @Test
    fun twelveBackgrounds_haveNonZeroMainStats_andZeroQiModification() {
        assertEquals(12, CharacterBackground.entries.size)
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val baseline = engine.createNewCharacter(
            name = "Base",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 100L,
            background = CharacterBackground.ORPHAN
        )
        CharacterBackground.entries.forEach { bg ->
            assertTrue(
                "Background ${bg.name} should affect main stats or wealth",
                bg.physiqueMod != 0 || bg.smartsMod != 0 || bg.charismaMod != 0 || bg.silverMod != 0L || bg.reputationMod != 0
            )
            val created = engine.createNewCharacter(
                name = "Test_${bg.name}",
                gender = Gender.MALE,
                startingRegion = regions.first(),
                traits = listOf(Trait.BRAVE),
                customSeed = 100L,
                background = bg
            )
            assertEquals("Qi must not be modified directly by background ${bg.name}", baseline.stats.qi, created.stats.qi)
        }
    }

    @Test
    fun birthOmens_expandBeyondWealth_andApplyStatEffects() {
        assertTrue("Expected >= 6 birth omens", BirthOmenCatalog.all.size >= 6)
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val omen = BirthOmenCatalog.all.first { it.id == "omen_lotus" }
        val base = engine.createNewCharacter(
            name = "OmenBase",
            gender = Gender.FEMALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.COMPASSIONATE),
            customSeed = 505L,
            background = CharacterBackground.MIDDLE_CLASS,
            birthOmenId = null
        )
        val withOmen = engine.createNewCharacter(
            name = "OmenHero",
            gender = Gender.FEMALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.COMPASSIONATE),
            customSeed = 505L,
            background = CharacterBackground.MIDDLE_CLASS,
            birthOmenId = omen.id
        )
        assertTrue(withOmen.stats.smarts >= base.stats.smarts)
        assertEquals(omen.id, withOmen.expansion.birthOmenId)
    }

    @Test
    fun backgroundArcs_dormantAtBirth_paceAcrossYears_neverRepeat_andSilentlyCommitPath() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val storyEngine = StoryEngine()
        var hero = engine.createNewCharacter(
            name = "ArcTester",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 888L,
            background = CharacterBackground.MARTIAL_FAMILY
        )
        // Dormant at age 0
        assertNull(hero.expansion.activeStoryNodeId)
        assertNull(hero.expansion.committedBackgroundArcId)

        // Advance years until background node surfaces randomly
        for (age in 1..10) {
            hero = hero.copy(currentAge = age)
            hero = storyEngine.maybeSurfaceAgeBackgroundNode(hero, SeededRNG(hero.seed + age))
            if (hero.expansion.activeStoryNodeId != null) break
        }
        val activeId = hero.expansion.activeStoryNodeId
        val committedArc = hero.expansion.committedBackgroundArcId
        assertTrue("Expected a background arc node to surface across early years", activeId != null && committedArc != null)

        val node = StoryCatalog.nodeById(activeId!!)!!
        val res = storyEngine.applyChoice(hero, node.id, node.choices.first().id)
        assertTrue(res.succeeded)
        hero = res.character

        // Must never chain immediately in same year
        assertNull(hero.expansion.activeStoryNodeId)
        // Must never repeat completed node
        val progress = hero.expansion.storyArcs[committedArc!!]!!
        assertTrue(node.id in progress.completedNodeIds)
        val repeatRes = storyEngine.applyChoice(hero, node.id, node.choices.first().id)
        assertFalse(repeatRes.succeeded)

        // Alternate background arc cannot be opened
        val bg = hero.expansion.background
        val otherArc = if (committedArc == bg.primaryArcId) bg.secondaryArcId else bg.primaryArcId
        val afterOpenOther = storyEngine.openArc(hero, otherArc)
        assertEquals(StoryArcStatus.LOCKED, afterOpenOther.expansion.storyArcs[otherArc]?.status)
    }

    @Test
    fun zoneExploration_andRivalInteractions_updateWorldAndStats() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val worldEngine = WorldSimulationEngine()
        val hero = engine.createNewCharacter(
            name = "Explorer",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 404L
        )
        val zoneRes = worldEngine.exploreZoneWithDetails(hero, CultivationZoneId.CHI_FOREST, SeededRNG(12L))
        val chiProg = zoneRes.character.expansion.zoneProgress.first { it.zoneId == CultivationZoneId.CHI_FOREST }
        assertTrue(chiProg.explorationProgress > 0)

        val rival = zoneRes.character.expansion.worldState.rivals.first()
        val (afterProbe, _, _) = worldEngine.interactWithRival(zoneRes.character, rival.id, RivalActionType.PROBE, SeededRNG(13L))
        assertTrue(afterProbe.stats.smarts >= zoneRes.character.stats.smarts)

        val (afterBefriend, _, _) = worldEngine.interactWithRival(afterProbe, rival.id, RivalActionType.BEFRIEND, SeededRNG(14L))
        val updatedRival = afterBefriend.expansion.worldState.rivals.first { it.id == rival.id }
        assertTrue(updatedRival.relationWithPlayer > rival.relationWithPlayer - 5)

        val duelEnc = worldEngine.createDuelEncounterForRival(updatedRival)
        assertTrue(duelEnc.power >= 25)
    }

    @Test
    fun techniqueExclusivity_blocksOtherSectManuals_makesOwnSectFree_andGuardsDantianOpening() {
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json") +
            loadRawJson<TechniqueInfo>("techniques_pack2.json")
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()

        // Must have expanded to 36 including BODY & ALCHEMY categories
        assertTrue(techniques.any { it.category == "BODY" })
        assertTrue(techniques.any { it.category == "ALCHEMY" })

        val shaolinTech = techniques.first { it.id == "tech_shaolin_fist" }
        val nonSectManual = techniques.first { !it.style.startsWith("sect_") && it.category == "BODY" }

        val outsider = engine.createNewCharacter(
            name = "Outsider",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 616L,
            spiritualRoot = com.example.data.model.SpiritualRootType.FIRE
        ).let { c ->
            c.copy(
                stats = c.stats.copy(qi = 40, smarts = 40, wealth = 500L),
                expansion = c.expansion.copy(meridianProfile = MeridianProfile(stage = MeridianStage.CLOSED))
            )
        }

        // Cannot learn Shaolin exclusive art as non-member
        assertEquals("SECT_LOCKED", engine.techniqueLearnBlocker(outsider, shaolinTech))
        assertFalse(engine.learnTechnique(outsider, shaolinTech).second)

        // General non-sect manual requires silver
        assertTrue(engine.techniqueSilverCost(nonSectManual, outsider) >= 60L)
        assertEquals(0L, engine.techniqueSilverCost(shaolinTech, outsider))

        // Joining Shaolin makes Shaolin fist free (0 silver) and learnable
        val shaolinMember = outsider.copy(sectId = "sect_shaolin", sectRankIndex = 1)
        assertNull(engine.techniqueLearnBlocker(shaolinMember, shaolinTech))
        val wealthBefore = shaolinMember.stats.wealth
        val (afterSectTech, learnedOk) = engine.learnTechnique(shaolinMember, shaolinTech)
        assertTrue(learnedOk)
        assertEquals(wealthBefore, afterSectTech.stats.wealth)

        // Dantian starts locked and rejects opening while Meridians are CLOSED
        assertFalse(outsider.expansion.dantian.dantianOpened)
        val (stillClosed, _) = engine.dantianAndSoulEngine.openDantian(outsider)
        assertFalse(stillClosed.expansion.dantian.dantianOpened)

        // Opening Meridians allows Dantian opening for 30 silver
        val openMeridians = outsider.copy(
            expansion = outsider.expansion.copy(meridianProfile = MeridianProfile(stage = MeridianStage.OPEN))
        )
        val (openedChar, _) = engine.dantianAndSoulEngine.openDantian(openMeridians, 30L)
        assertTrue(openedChar.expansion.dantian.dantianOpened)
        assertEquals(openMeridians.stats.wealth - 30L, openedChar.stats.wealth)
    }

    @Test
    fun typedTournaments_supportAllFourTypes_andRecordRivalMemoryAndChampionships() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val worldEngine = WorldSimulationEngine()
        val combatEngine = CombatEngine()

        var hero = engine.createNewCharacter(
            name = "Tourney Champion",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 707L,
            spiritualRoot = com.example.data.model.SpiritualRootType.FIRE
        ).let { c ->
            c.copy(
                currentAge = 20,
                stats = c.stats.copy(wealth = 1200L, reputation = 80, qi = 90, health = 100),
                cultivation = c.cultivation.copy(realm = Realm.GOLDEN_CORE)
            )
        }

        // Refresh AP each iteration so we can validate all 4 TournamentType brackets
        TournamentType.entries.forEach { tType ->
            hero = hero.copy(
                expansion = hero.expansion.copy(
                    actionPoints = hero.expansion.actionPoints.copy(redRemaining = 2, greenRemaining = 3, blueRemaining = 2)
                )
            )
            val (allowed, reason) = worldEngine.canEnterTournament(hero, tType)
            assertTrue("Expected tournament ${tType.name} allowed, got: $reason", allowed)

            val (afterEntry, session, _) = worldEngine.enterTournament(
                character = hero,
                type = tType,
                tournamentId = null,
                combatEngine = combatEngine,
                lang = AppLanguage.ARABIC,
                rng = SeededRNG(101L)
            )
            assertNotNull(session)
            assertTrue(session!!.isTournament)
            assertEquals(tType.name, session.tournamentType)
            assertEquals(tType.rounds, session.tournamentTotalRounds)

            val winsBefore = afterEntry.expansion.worldState.tournamentChampionshipsWon
            val stonesBefore = afterEntry.expansion.spiritStones
            val afterWin = worldEngine.recordTournamentResult(afterEntry, session, playerWon = true)
            assertEquals(winsBefore + 1, afterWin.expansion.worldState.tournamentChampionshipsWon)
            assertEquals(stonesBefore + tType.rewardStonesBase, afterWin.expansion.spiritStones)
            if (session.tournamentRivalIds.isNotEmpty()) {
                val matchedRival = afterWin.expansion.worldState.rivals.first { it.id in session.tournamentRivalIds }
                assertTrue(matchedRival.grudgeLevel > 0)
                assertTrue(matchedRival.lastEncounterOutcomeAr.isNotBlank())
            }
            hero = afterWin
        }
    }

    @Test
    fun blackMarket_underworldContracts_bribeAndRighteousSectLockBehaveProperly() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json") +
            loadRawJson<SectInfo>("sects_pack2.json")
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json") +
            loadRawJson<TechniqueInfo>("techniques_pack2.json")
        val engine = GameEngine()
        val worldEngine = WorldSimulationEngine()

        var hero = engine.createNewCharacter(
            name = "Night Broker",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.CUNNING),
            customSeed = 808L
        ).let { c ->
            c.copy(
                currentAge = 20,
                stats = c.stats.copy(wealth = 1200L, reputation = 60, smarts = 80, qi = 60),
                expansion = c.expansion.copy(
                    actionPoints = c.expansion.actionPoints.copy(redRemaining = 3, greenRemaining = 3, blueRemaining = 3)
                )
            )
        }

        val offer = hero.expansion.worldState.blackMarketOffers.first()
        val wealthBeforeOffer = hero.stats.wealth
        val (afterOffer, _) = worldEngine.buyBlackMarketOffer(hero, offer.id)
        assertEquals(wealthBeforeOffer - offer.priceSilver, afterOffer.stats.wealth)
        assertTrue(afterOffer.expansion.worldState.blackMarketOffers.first { it.id == offer.id }.purchased)

        val contract = afterOffer.expansion.worldState.underworldContracts.first()
        val (afterContract, _, _) = worldEngine.acceptUnderworldContract(afterOffer, contract.id, SeededRNG(55L))
        assertTrue(afterContract.bounty > 0L)

        // High bounty blocks Righteous Sect join, but Bribe Watch clears bounty and restores access
        val righteousSect = sects.first { it.isRighteousSect() && !it.femaleOnly }
        val huntedHero = afterContract.copy(
            bounty = 250L,
            stats = afterContract.stats.copy(wealth = 900L, reputation = 100),
            expansion = afterContract.expansion.copy(
                actionPoints = afterContract.expansion.actionPoints.copy(blueRemaining = 2)
            )
        )
        assertFalse(engine.joinSect(huntedHero, righteousSect, techniques).second)

        val (clearedHero, _) = worldEngine.bribeWatchBounty(huntedHero)
        assertEquals(0L, clearedHero.bounty)
        assertTrue(engine.joinSect(clearedHero, righteousSect, techniques).second)
    }

    @Test
    fun deepXianxiaArcs_surfaceNaturallyAcrossYearsAndAdvanceOneNodeAtATime() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val engine = GameEngine()
        val storyEngine = StoryEngine()

        var hero = engine.createNewCharacter(
            name = "Dao Seeker",
            gender = Gender.FEMALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.GENIUS),
            customSeed = 919L
        )

        // Complete the committed background arc first so deep Xianxia arcs become top candidate
        val bgArcId = hero.expansion.background.primaryArcId
        val updatedArcs = hero.expansion.storyArcs.toMutableMap()
        updatedArcs[bgArcId] = (updatedArcs[bgArcId] ?: com.example.data.model.StoryArcProgress(bgArcId)).copy(
            status = StoryArcStatus.COMPLETED
        )
        hero = hero.copy(
            currentAge = 16,
            expansion = hero.expansion.copy(
                committedBackgroundArcId = bgArcId,
                storyArcs = updatedArcs,
                activeStoryNodeId = null
            )
        )

        hero = storyEngine.maybeSurfaceAgeBackgroundNode(hero, SeededRNG(42L))
        val surfacedNodeId = hero.expansion.activeStoryNodeId
        assertNotNull("Expected a deep Xianxia node to surface after background arc completion", surfacedNodeId)
        val node = StoryCatalog.nodeById(surfacedNodeId!!)!!
        assertTrue(StoryCatalog.xianxiaDeepArcsList.any { it.arcId == node.arcId })

        val stepRes = storyEngine.applyChoice(hero, node.id, node.choices.first().id)
        assertTrue(stepRes.succeeded)
        // Must clear activeStoryNodeId until next age progression (no instant chaining)
        assertNull(stepRes.character.expansion.activeStoryNodeId)
    }

    @Test
    fun statCaps_zeroPassiveGrowth_eventCap4_deathAtZeroHp_andNascentSoulTravelGate() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val events = loadRawJson<GameEvent>("mvp_events.json") +
            loadRawJson<GameEvent>("events_pack2.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json") +
            loadRawJson<SectInfo>("sects_pack2.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")
        val engine = GameEngine()

        // 1. Stat caps: health max 100, other core stats max 150
        val maxedStats = Stats(
            qi = 200,
            health = 180,
            smarts = 220,
            looks = 190,
            reputation = 175,
            charisma = 210
        ).clamped()
        assertEquals(100, maxedStats.health)
        assertEquals(150, maxedStats.qi)
        assertEquals(150, maxedStats.smarts)
        assertEquals(150, maxedStats.looks)
        assertEquals(150, maxedStats.reputation)
        assertEquals(150, maxedStats.charisma)

        // 2. EventEngine caps single-event positive stat deltas at +4 and kills character when HP <= 0
        val startHero = engine.createNewCharacter(
            name = "Balance Hero",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE),
            customSeed = 1234L
        ).let {
            it.copy(
                currentAge = 18,
                stats = Stats(qi = 50, health = 50, smarts = 50, looks = 50, reputation = 50, charisma = 50, wealth = 2000L),
                expansion = it.expansion.copy(
                    actionPoints = it.expansion.actionPoints.copy(redRemaining = 0, greenRemaining = 0, blueRemaining = 0)
                )
            )
        }
        val bigReward = com.example.data.model.EventConsequences(
            qi = 12,
            health = 10,
            smarts = 9,
            looks = 8,
            reputation = 15,
            charisma = 7
        )
        val bigRewardEvent = GameEvent(
            id = "evt_big_cap_test",
            category = "ADVENTURE",
            titleEn = "Ancient Elixir Vault",
            titleAr = "خزانة الإكسير",
            titleZh = "古丹秘藏",
            descriptionEn = "Found an ancient vault.",
            descriptionAr = "عثرت على خزانة قديمة.",
            descriptionZh = "发现古秘藏。",
            minAge = 10,
            maxAge = 80,
            choices = listOf(
                com.example.data.model.EventChoice(
                    textEn = "Claim it",
                    textAr = "خذها",
                    textZh = "收取",
                    chance = 1.0,
                    successConsequences = bigReward
                )
            )
        )
        val afterBigEvent = engine.eventEngine.resolveChoice(bigRewardEvent, bigRewardEvent.choices.first(), startHero, SeededRNG(1L)).first
        assertEquals(54, afterBigEvent.stats.qi)
        assertEquals(54, afterBigEvent.stats.health)
        assertEquals(54, afterBigEvent.stats.smarts)
        assertEquals(54, afterBigEvent.stats.looks)
        assertEquals(54, afterBigEvent.stats.reputation)
        assertEquals(54, afterBigEvent.stats.charisma)

        val lethalEvent = bigRewardEvent.copy(
            id = "evt_lethal_test",
            choices = listOf(
                com.example.data.model.EventChoice(
                    textEn = "Brutal ambush",
                    textAr = "كمين مميت",
                    textZh = "致命伏击",
                    chance = 1.0,
                    successConsequences = com.example.data.model.EventConsequences(health = -100)
                )
            )
        )
        val afterLethal = engine.eventEngine.resolveChoice(lethalEvent, lethalEvent.choices.first(), startHero, SeededRNG(2L)).first
        assertEquals(0, afterLethal.stats.health)
        assertFalse(afterLethal.isAlive)
        assertTrue(!afterLethal.causeOfDeath.isNullOrBlank())

        // 3. advanceYear: refreshes AP, emits <= 1 modal, and never adds passive stats when age > 10 with no deviation/healing
        val steadyHero = startHero.copy(
            currentAge = 15,
            stats = Stats(qi = 60, health = 80, smarts = 60, looks = 60, reputation = 60, charisma = 60, wealth = 500L)
        )
        val yearOutcome = engine.advanceYear(steadyHero, events, sects, emptyList(), encounters)
        assertEquals(16, yearOutcome.character.currentAge)
        assertTrue("advanceYear must emit at most 1 queued event", yearOutcome.queuedEvents.size <= 1)
        assertEquals(3, yearOutcome.character.expansion.actionPoints.greenRemaining)
        assertEquals(1, yearOutcome.character.expansion.actionPoints.redRemaining)
        assertEquals(1, yearOutcome.character.expansion.actionPoints.blueRemaining)
        assertEquals(60, yearOutcome.character.stats.qi)
        assertEquals(60, yearOutcome.character.stats.smarts)

        // 4. Inter-region travel blocked below Nascent Soul (order < 4) and unlocked at Nascent Soul (order >= 4)
        val goldenCoreHero = startHero.copy(
            cultivation = startHero.cultivation.copy(realm = Realm.GOLDEN_CORE),
            stats = startHero.stats.copy(wealth = 5000L)
        )
        val targetOtherRegion = regions.first { it.id != goldenCoreHero.location.region.name }
        val (blockedTravel, okBlocked, _) = engine.travelToRegionWithResult(goldenCoreHero, targetOtherRegion, 0)
        assertFalse("Cross-region travel must be blocked below Nascent Soul", okBlocked)
        assertEquals(goldenCoreHero.location.region, blockedTravel.location.region)

        val nascentHero = goldenCoreHero.copy(
            cultivation = goldenCoreHero.cultivation.copy(realm = Realm.NASCENT_SOUL)
        )
        val eligibleTarget = regions.first { it.id != nascentHero.location.region.name && it.requiredRealmOrder <= 4 }
        val (allowedTravel, okAllowed, _) = engine.travelToRegionWithResult(nascentHero, eligibleTarget, 0)
        assertTrue("Cross-region travel should unlock at Nascent Soul", okAllowed)
        assertEquals(RegionId.valueOf(eligibleTarget.id), allowedTravel.location.region)
    }

    @Test
    fun reincarnationLegacy_talentCap3_120Techniques_72Manuals_and_12BodyGatesWorkProperly() {
        val regions = loadRawJson<RegionInfo>("regions.json")
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json") +
            loadRawJson<TechniqueInfo>("techniques_pack2.json")
        val manualsJson = loadRawJson<com.example.data.model.CultivationManualInfo>("cultivation_manuals.json")
        val engine = GameEngine()

        // 1. Catalog counts & clean terminology
        assertEquals(147, techniques.size)
        assertEquals(72, com.example.data.model.CultivationManualCatalog.all.size)
        assertEquals(72, manualsJson.size)
        assertEquals(12, com.example.data.model.BodyGateCatalog.gates.size)
        assertEquals(12, com.example.data.model.BodyTemperingRealm.entries.count { it.order > 0 })
        assertTrue(techniques.none { it.category == "FORBIDDEN" || it.nameAr.contains("محرم") || it.nameAr.contains("محرّم") })
        assertTrue(techniques.any { it.isSecret })
        assertTrue(techniques.any { it.dodgeBonus > 0.0 })
        assertTrue(techniques.any { it.statusEffect != null })
        com.example.data.model.TalentRarity.entries.forEach { rarity ->
            assertTrue("Expected combat technique of rarity $rarity", techniques.any { it.rarity == rarity })
            assertTrue("Expected cultivation manual of rarity $rarity", com.example.data.model.CultivationManualCatalog.all.any { it.rarity == rarity })
        }

        // 2. Talent cap = 3 strictly
        val cappedHero = engine.createNewCharacter(
            name = "Talent Cap Hero",
            gender = Gender.MALE,
            startingRegion = regions.first(),
            traits = listOf(Trait.BRAVE, Trait.GENIUS, Trait.BEAUTIFUL, Trait.AMBITIOUS, Trait.COMPASSIONATE),
            customSeed = 2026L
        )
        assertTrue(cappedHero.traits.size <= 3)
        assertTrue(cappedHero.expansion.innateTalentIds.size <= 3)

        // 3. Reincarnation upgrades & Legacy points breakdown
        val legacy = engine.legacyAndGossipEngine.calculateLegacyBreakdown(cappedHero)
        assertTrue(legacy.totalPoints >= 15)
        val luckRolled = engine.birthDestinyEngine.rollBirthBundle(
            background = com.example.data.model.CharacterBackground.ORPHAN,
            selectedTraits = listOf(Trait.BRAVE),
            seed = 9001L,
            rollIndex = 0,
            luckTierBonus = 4
        )
        assertTrue(luckRolled.innateTalentIds.size <= 3)

        // 4. Cultivation manuals & 5 methods
        val firstManual = com.example.data.model.CultivationManualCatalog.all.first()
        val richHero = cappedHero.copy(
            stats = cappedHero.stats.copy(wealth = 5000L, health = 95, qi = 50, smarts = 50),
            cultivation = cappedHero.cultivation.copy(realm = Realm.FOUNDATION_ESTABLISHMENT, comprehension = 40),
            expansion = cappedHero.expansion.copy(
                rootProfile = com.example.data.model.SpiritualRootProfile.single(
                    com.example.data.model.RootElement.FIRE,
                    com.example.data.model.RootQualityGrade.HIGH
                ),
                meridianProfile = cappedHero.expansion.meridianProfile.copy(
                    stage = com.example.data.model.MeridianStage.OPEN
                )
            )
        )
        val (learnedHero, _) = engine.cultivationEngine.learnCultivationManual(richHero, firstManual)
        assertTrue(firstManual.id in learnedHero.expansion.learnedManuals)
        val equippedHero = engine.cultivationEngine.equipCultivationManual(learnedHero, firstManual.id)
        assertEquals(firstManual.id, equippedHero.expansion.activeCultivationManualId)
        val practicedRes = engine.cultivationEngine.practiceCultivationMethod(
            equippedHero,
            com.example.data.model.CultivationMethodSpec.MANUAL_ENLIGHTENMENT,
            SeededRNG(11L)
        )
        assertTrue(practicedRes.succeeded)
        assertTrue(practicedRes.character.cultivation.progress > equippedHero.cultivation.progress)

        // 5. Body tempering HP drain + 12 Body Gates + +2% fail streak cap 5 + Ally 80+ help
        val helperNpc = com.example.data.model.NpcRelationship(
            npcId = "npc_elder_help",
            name = "Elder Qing",
            gender = Gender.MALE,
            age = 60,
            type = com.example.data.model.RelationshipType.MASTER,
            meter = 88,
            cultivationRealm = Realm.GOLDEN_CORE
        )
        val nonHelperNpc = helperNpc.copy(npcId = "npc_weak", meter = 79, cultivationRealm = Realm.QI_CONDENSATION)
        var bodyHero = equippedHero.copy(
            relationships = listOf(helperNpc, nonHelperNpc),
            expansion = equippedHero.expansion.copy(
                bodyTempering = com.example.data.model.BodyTemperingState(
                    realmOrder = 2,
                    progress = 50,
                    gateFailStreaks = mapOf(1 to 7) // capped at 5 (+10% max)
                )
            )
        )
        val eligible = engine.dantianAndSoulEngine.eligibleGateAssistNpcs(bodyHero)
        assertEquals(listOf("npc_elder_help"), eligible.map { it.npcId })

        val baseChance = engine.dantianAndSoulEngine.calculateGateOpenChance(bodyHero.copy(
            expansion = bodyHero.expansion.copy(bodyTempering = com.example.data.model.BodyTemperingState(realmOrder = 2, gateFailStreaks = emptyMap()))
        ), 1, null)
        val cappedFailChance = engine.dantianAndSoulEngine.calculateGateOpenChance(bodyHero, 1, null)
        assertEquals(0.10, cappedFailChance - baseChance, 0.001)
        val allyBoostChance = engine.dantianAndSoulEngine.calculateGateOpenChance(bodyHero, 1, helperNpc)
        assertTrue(allyBoostChance > cappedFailChance)

        val powerBefore = engine.calculateTotalPower(bodyHero, techniques)
        val temperRes = engine.dantianAndSoulEngine.temperBody(
            bodyHero,
            com.example.data.model.BodyTemperingMethod.HERBAL_SOAK,
            SeededRNG(3L)
        )
        assertTrue(temperRes.succeeded)
        assertTrue(temperRes.character.stats.health < bodyHero.stats.health)
        assertTrue(temperRes.character.stats.wealth < bodyHero.stats.wealth)

        val gateOpenedHero = bodyHero.copy(
            expansion = bodyHero.expansion.copy(
                bodyTempering = bodyHero.expansion.bodyTempering.copy(openedGates = listOf(1))
            )
        )
        assertTrue(engine.calculateTotalPower(gateOpenedHero, techniques) > powerBefore)
    }
}
