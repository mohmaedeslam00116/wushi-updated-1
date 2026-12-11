package com.example

import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatStance
import com.example.data.model.Cultivation
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.Realm
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.Stage
import com.example.data.model.Stats
import com.example.data.model.TechniqueInfo
import com.example.data.model.Trait
import com.example.domain.engine.CombatEngine
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.WuxiaCharacterCatalog
import com.example.data.model.RelationshipType
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentIntegrityTest {

    private inline fun <reified T> loadRawJson(fileName: String): List<T> {
        val file = listOf(
            File("src/main/res/raw/$fileName"),
            File("app/src/main/res/raw/$fileName")
        ).first { it.exists() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return MoshiProvider.moshi.adapter<List<T>>(type).fromJson(file.readText()) ?: emptyList()
    }

    @Test
    fun allJsonContentPacks_haveValidIdsLocalizationAndReferences() {
        val events = loadRawJson<GameEvent>("mvp_events.json")
        val activities = loadRawJson<ActivityInfo>("mvp_activities.json")
        val techniques = loadRawJson<TechniqueInfo>("mvp_techniques.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json")
        val regions = loadRawJson<RegionInfo>("regions.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")

        val eventIds = events.map { it.id }.toSet()
        val techIds = techniques.map { it.id }.toSet()
        val sectIds = sects.map { it.id }.toSet()
        val regionIds = regions.map { it.id }.toSet()
        val encIds = encounters.map { it.id }.toSet()

        assertEquals("Duplicate event IDs found", events.size, eventIds.size)
        assertEquals("Duplicate technique IDs found", techniques.size, techIds.size)

        events.forEach { e ->
            assertTrue("minAge <= maxAge for ${e.id}", e.minAge <= e.maxAge)
            assertTrue("titleEn non-blank for ${e.id}", e.titleEn.isNotBlank())
            assertTrue("titleAr non-blank for ${e.id}", e.titleAr.isNotBlank())
            assertTrue("titleZh non-blank for ${e.id}", e.titleZh.isNotBlank())
            e.followUp?.let { assertTrue("Valid followUp $it in ${e.id}", it in eventIds) }
            e.conditions.requiredSect?.let { assertTrue("Valid requiredSect $it in ${e.id}", it in sectIds) }
            e.conditions.requiredRegion?.let { assertTrue("Valid requiredRegion $it in ${e.id}", it in regionIds) }
            e.choices.forEach { ch ->
                assertTrue("Choice chance in [0,1] for ${e.id}", ch.chance in 0.0..1.0)
                listOf(ch.successConsequences, ch.failureConsequences).forEach { c ->
                    c.learnTechniqueId?.let { tid -> assertTrue("Valid tech $tid in ${e.id}", tid in techIds) }
                    c.triggerCombatEncounterId?.let { eid -> assertTrue("Valid encounter $eid in ${e.id}", eid in encIds) }
                }
            }
        }

        techniques.forEach { t ->
            t.combos.forEach { cid -> assertTrue("Valid combo $cid in ${t.id}", cid in techIds) }
        }
    }

    @Test
    fun cultivationBlocker_andGuard_matchCanAttemptBreakthrough() {
        val engine = CultivationEngine()
        val lowStatQi = Character(
            id = "b1",
            name = "Novice",
            gender = Gender.MALE,
            birthYear = 1042,
            currentAge = 16,
            seed = 10L,
            stats = Stats(qi = 15, health = 90),
            cultivation = Cultivation(progress = 100, qiPool = 50, qiCurrent = 50)
        )
        assertFalse(engine.canAttemptBreakthrough(lowStatQi))
        assertEquals("STAT_QI", engine.breakthroughBlocker(lowStatQi))
        val (unchanged, blockedRes) = engine.attemptBreakthrough(lowStatQi, SeededRNG(1L))
        assertFalse(blockedRes.success)
        assertEquals(lowStatQi.cultivation.rank, unchanged.cultivation.rank)

        val maxed = lowStatQi.copy(
            stats = Stats(qi = 99, health = 99),
            cultivation = Cultivation(realm = Realm.PROFOUND_UNITY, stage = Stage.PEAK, rank = 9, progress = 100, qiPool = 200, qiCurrent = 200)
        )
        assertFalse(engine.canAttemptBreakthrough(maxed))
        assertEquals("MAX", engine.breakthroughBlocker(maxed))
    }

    @Test
    fun combatFleeAndNegotiate_handleDeathAndLocalization() {
        val combatEngine = CombatEngine()
        val encounter = CombatEncounterInfo("e1", "BANDIT", "Bandit", "قاطع طريق", "山贼", 20, 40, 15, 50, 100, 5)
        val session = combatEngine.createSession(encounter)
        val fragileHero = Character(
            id = "f1",
            name = "Fragile",
            gender = Gender.FEMALE,
            birthYear = 1042,
            currentAge = 18,
            seed = 5L,
            stats = Stats(qi = 5, health = 10)
        )
        val (afterNeg, negSession, msg) = combatEngine.resolveFailedNegotiation(
            fragileHero, session, AppLanguage.ARABIC, SeededRNG(9L)
        )
        assertTrue(msg.contains("فشل التفاوض"))
        assertTrue(negSession.logs.isNotEmpty())
        assertTrue(afterNeg.stats.health <= 10)
    }

    @Test
    fun cohortSimulation_200Lives_runsWithoutCrashOrOverflow() {
        val events = loadRawJson<GameEvent>("mvp_events.json")
        val sects = loadRawJson<SectInfo>("mvp_sects.json")
        val regions = loadRawJson<RegionInfo>("regions.json")
        val encounters = loadRawJson<CombatEncounterInfo>("combat_encounters.json")
        val engine = GameEngine()

        var totalYears = 0
        var deaths = 0
        for (i in 1..200) {
            val traits = listOf(Trait.entries[i % Trait.entries.size])
            var hero = engine.createNewCharacter("Hero$i", if (i % 2 == 0) Gender.MALE else Gender.FEMALE, regions[i % regions.size], traits, customSeed = i * 97L)
            var gossip = emptyList<com.example.data.model.GossipItem>()
            var guard = 0
            while (hero.isAlive && guard < 120) {
                val out = engine.advanceYear(hero, events, sects, gossip, encounters)
                hero = out.character
                gossip = out.updatedGossip
                out.queuedEvents.firstOrNull()?.let { evt ->
                    val choice = evt.choices.firstOrNull { engine.eventEngine.isChoiceAvailable(it, hero) } ?: evt.choices.first()
                    hero = engine.eventEngine.resolveChoice(evt, choice, hero, SeededRNG(hero.seed + hero.currentAge)).first
                }
                guard++
                totalYears++
            }
            if (!hero.isAlive) deaths++
            assertTrue(hero.stats.wealth >= 0L)
            assertTrue(hero.debt >= 0L)
        }
        assertTrue(totalYears > 2000)
        assertTrue(deaths > 0)
    }

    @Test
    fun characterCatalog_hasRichLocalizedDesignsAndNoCopyrightedNames() {
        val forbidden = setOf("Qiao Feng", "Huang Rong", "Linghu Chong", "Ren Yingying", "Zhang Wuji", "Zhao Min")
        assertTrue(WuxiaCharacterCatalog.heroPresets.size >= 6)
        assertTrue(WuxiaCharacterCatalog.designedNpcs.size >= 12)
        assertEquals(7, WuxiaCharacterCatalog.tournamentChampions.size)

        WuxiaCharacterCatalog.heroPresets.forEach { p ->
            assertTrue(p.nameEn.isNotBlank() && p.nameAr.isNotBlank() && p.nameZh.isNotBlank())
            assertTrue(p.titleEn.isNotBlank() && p.titleAr.isNotBlank() && p.titleZh.isNotBlank())
            assertTrue(p.backstoryEn.isNotBlank() && p.backstoryAr.isNotBlank() && p.backstoryZh.isNotBlank())
        }
        WuxiaCharacterCatalog.designedNpcs.forEach { n ->
            assertFalse("Forbidden name ${n.name}", n.name in forbidden)
            assertTrue(n.titleEn.isNotBlank() && n.titleAr.isNotBlank() && n.titleZh.isNotBlank())
            assertTrue(n.bioEn.isNotBlank() && n.bioAr.isNotBlank() && n.bioZh.isNotBlank())
        }

        val picked1 = WuxiaCharacterCatalog.pickDesignedNpc(RelationshipType.FRIEND, 40, 20, emptyList(), SeededRNG(1L))
        val picked2 = WuxiaCharacterCatalog.pickDesignedNpc(RelationshipType.FRIEND, 40, 20, listOf(picked1), SeededRNG(1L))
        assertTrue(picked1.name != picked2.name)
    }
}
