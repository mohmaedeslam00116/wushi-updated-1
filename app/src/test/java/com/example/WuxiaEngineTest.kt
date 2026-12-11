package com.example

import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatResult
import com.example.data.model.CombatStance
import com.example.data.model.Cultivation
import com.example.data.model.Equipment
import com.example.data.model.EquipmentQuality
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.InteractionAction
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import com.example.data.model.TechniqueInfo
import com.example.data.model.TerrainType
import com.example.data.model.Trait
import com.example.domain.engine.CombatEngine
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.LegacyAndGossipEngine
import com.example.domain.engine.RelationshipEngine
import com.example.domain.engine.SeededRNG
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WuxiaEngineTest {

    private inline fun <reified T> loadRawJson(fileName: String): List<T> {
        val file = listOf(
            File("src/main/res/raw/$fileName"),
            File("app/src/main/res/raw/$fileName")
        ).first { it.exists() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return MoshiProvider.moshi.adapter<List<T>>(type).fromJson(file.readText()) ?: emptyList()
    }

    @Test
    fun jsonContentPacks_andGameLoop_parseAndRunCleanly() {
        val events = loadRawJson<GameEvent>("mvp_events.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json")
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json")
        val activities = loadRawJson<ActivityInfo>("mvp_activities.json")
        val regions = loadRawJson<RegionInfo>("regions.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")

        assertTrue("Expected >= 60 events", events.size >= 60)
        assertEquals(5, sects.size)
        assertTrue("Expected >= 20 techniques", techniques.size >= 20)
        assertTrue("Expected >= 26 activities", activities.size >= 26)
        assertTrue(activities.any { it.id == "act_buy_pill" && it.rewardItem == "pill_qi" })
        assertEquals(6, regions.size)
        assertEquals(4, encounters.size)

        val engine = GameEngine()
        var hero = engine.createNewCharacter("Lin Feng", Gender.MALE, regions.first(), listOf(Trait.BRAVE, Trait.GENIUS))
        var gossip = emptyList<com.example.data.model.GossipItem>()
        repeat(16) {
            val outcome = engine.advanceYear(hero, events, sects, gossip, encounters)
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
        val ready = Character(
            id = "c1",
            name = "Hero",
            gender = Gender.MALE,
            birthYear = 1042,
            currentAge = 18,
            seed = 123L,
            stats = Stats(qi = 60, health = 90),
            cultivation = Cultivation(progress = 100, comprehension = 95, bodyPurity = 95)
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
            cultivation = Cultivation(realm = Realm.QI_ACCUMULATION, qiPool = 80, qiCurrent = 80),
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
            cultivation = Cultivation(rank = 9, progress = 100, qiPool = 100, qiCurrent = 90)
        )
        assertFalse(engine.canAttemptBreakthrough(base))
        assertEquals("PILL", engine.breakthroughBlocker(base))

        val lowQiWithPill = base.copy(
            cultivation = base.cultivation.copy(qiCurrent = 50),
            inventory = listOf(InventoryItem("pill_qi", "Qi Pill", "حبة تشي", "聚气丹", "pill", 1, 120))
        )
        assertFalse(engine.canAttemptBreakthrough(lowQiWithPill))
        assertEquals("QI", engine.breakthroughBlocker(lowQiWithPill))

        val readyWithPill = lowQiWithPill.copy(
            cultivation = lowQiWithPill.cultivation.copy(qiCurrent = 85)
        )
        assertTrue(engine.canAttemptBreakthrough(readyWithPill))
        val (after, _) = engine.attemptBreakthrough(readyWithPill, SeededRNG(5L))
        assertTrue(after.inventory.none { it.id == "pill_qi" })
    }

    @Test
    fun economicTick_andPrisonTick_behavePerGddV2() {
        val events = loadRawJson<GameEvent>("mvp_events.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json")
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
            cultivation = Cultivation(realm = Realm.QI_ACCUMULATION, qiPool = 90, qiCurrent = 90),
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
}
