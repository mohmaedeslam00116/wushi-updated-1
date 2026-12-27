package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.WuxiaDatabase
import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.AppLanguage
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.DirectorState
import com.example.data.model.NpcAgentState
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectAgentState
import com.example.data.model.ConsequenceFlag
import com.example.data.model.Equipment
import com.example.data.model.EquipmentQuality
import com.example.data.model.EventChoice
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.repository.GameRepository
import com.example.data.repository.SaveDataException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WuxiaSaveRoundTripTest {

    @Test
    fun saveLoad_roundTripsPreviouslyDroppedFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao(), db)
            val hero = Character(
                id = "round_trip_hero",
                name = "Round Trip",
                gender = Gender.FEMALE,
                birthYear = 1000,
                currentAge = 30,
                seed = 4242L,
                debt = 777L,
                careerTitleEn = "Sect Auditor",
                careerTitleAr = "مدقق الطائفة",
                careerTitleZh = "宗门审计",
                careerSalary = 55L,
                bounty = 900L,
                prisonYearsLeft = 3,
                trainedThisYear = true,
                studiedThisYear = true,
                equipment = Equipment(
                    weaponNameEn = "Frost Brand",
                    weaponQuality = EquipmentQuality.RARE,
                    weaponTemperLevel = 4,
                    armorTemperLevel = 2
                ),
                consequenceFlags = listOf(
                    ConsequenceFlag(
                        id = "spared_rival",
                        setAtAge = 21,
                        descriptionEn = "Spared a rival",
                        expiresAt = 40,
                        severity = 2
                    )
                )
            )

            repo.saveCharacter(hero, AppLanguage.ARABIC)
            val loaded = repo.getCharacterOnce(hero.id)

            assertNotNull(loaded)
            assertEquals(777L, loaded!!.debt)
            assertEquals("Sect Auditor", loaded.careerTitleEn)
            assertEquals("مدقق الطائفة", loaded.careerTitleAr)
            assertEquals("宗门审计", loaded.careerTitleZh)
            assertEquals(55L, loaded.careerSalary)
            assertEquals(900L, loaded.bounty)
            assertEquals(3, loaded.prisonYearsLeft)
            assertEquals(true, loaded.trainedThisYear)
            assertEquals(true, loaded.studiedThisYear)
            assertEquals("Frost Brand", loaded.equipment.weaponNameEn)
            assertEquals(EquipmentQuality.RARE, loaded.equipment.weaponQuality)
            assertEquals(4, loaded.equipment.weaponTemperLevel)
            assertEquals(2, loaded.equipment.armorTemperLevel)
            assertEquals(1, loaded.consequenceFlags.size)
            assertEquals("spared_rival", loaded.consequenceFlags.first().id)
            assertEquals(40, loaded.consequenceFlags.first().expiresAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun corruptSaveJson_throwsInsteadOfSilentlyEmptying() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao(), db)
            val hero = Character(
                id = "corrupt_hero",
                name = "Corrupt",
                gender = Gender.MALE,
                birthYear = 1000,
                currentAge = 20,
                seed = 7L
            )
            repo.saveCharacter(hero, AppLanguage.ENGLISH)
            val entity = db.characterDao().getCharacterOnce(hero.id)!!
            db.characterDao().insert(entity.copy(relationshipsJson = "{not-json"))

            try {
                repo.getCharacterOnce(hero.id)
                fail("Corrupt save JSON must throw SaveDataException, not load as empty state")
            } catch (expected: SaveDataException) {
                assertEquals("relationshipsJson", expected.field)
            }
            // The raw stored row is untouched by the failed load.
            assertEquals("{not-json", db.characterDao().getCharacterOnce(hero.id)!!.relationshipsJson)
        } finally {
            db.close()
        }
    }

    @Test
    fun saveLoad_roundTripsPendingEventsAndActionCounter() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao(), db)
            val pending = GameEvent(
                id = "evt_pending_follow_up", category = "SOCIAL",
                titleEn = "A Debt Remembered", titleAr = "دَين لا يُنسى", titleZh = "旧账难忘",
                descriptionEn = "The follow-up survived the save.",
                descriptionAr = "نجا الحدث التابع من الحفظ.",
                descriptionZh = "后续事件在存档中保留。",
                minAge = 34, maxAge = 60,
                choices = listOf(
                    EventChoice(textEn = "Settle", textAr = "سوِّ الأمر", textZh = "了结")
                ),
                followUp = "evt_after_pending"
            )
            val hero = Character(
                id = "pending_hero",
                name = "Pending",
                gender = Gender.MALE,
                birthYear = 1000,
                currentAge = 30,
                seed = 31337L
            ).let { base ->
                base.copy(
                    expansion = base.expansion.copy(
                        pendingEvents = listOf(pending),
                        actionCounter = 41L
                    )
                )
            }

            repo.saveCharacter(hero, AppLanguage.ENGLISH)
            val loaded = repo.getCharacterOnce(hero.id)

            assertNotNull(loaded)
            assertEquals(41L, loaded!!.expansion.actionCounter)
            assertEquals(1, loaded.expansion.pendingEvents.size)
            val loadedPending = loaded.expansion.pendingEvents.single()
            assertEquals("evt_pending_follow_up", loadedPending.id)
            assertEquals(34, loadedPending.minAge)
            assertEquals("evt_after_pending", loadedPending.followUp)
            assertEquals("Settle", loadedPending.choices.single().textEn)
        } finally {
            db.close()
        }
    }

    @Test
    fun oldExpansionJsonWithoutNewFields_loadsDefaults() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao(), db)
            val hero = Character(
                id = "legacy_hero",
                name = "Legacy",
                gender = Gender.FEMALE,
                birthYear = 1000,
                currentAge = 25,
                seed = 7L
            )
            repo.saveCharacter(hero, AppLanguage.ENGLISH)
            // Pre-pending-queue save: expansionJson has no pendingEvents /
            // actionCounter keys at all. Additive Moshi defaults must fill
            // them instead of failing the load.
            val entity = db.characterDao().getCharacterOnce(hero.id)!!
            db.characterDao().insert(entity.copy(expansionJson = "{\"spiritStones\":5}"))

            val loaded = repo.getCharacterOnce(hero.id)

            assertNotNull(loaded)
            assertEquals(5L, loaded!!.expansion.spiritStones)
            assertEquals(0L, loaded.expansion.actionCounter)
            assertTrue(loaded.expansion.pendingEvents.isEmpty())
            // Pre-AI-core save: expansionJson has no ai key at all, so
            // the additive Moshi default must supply an empty core.
            assertEquals(AiCoreState(), loaded.expansion.ai)
        } finally {
            db.close()
        }
    }

    @Test
    fun saveLoad_roundTripsAiCoreState() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WuxiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(context, db.characterDao(), db.saveDao(), db.gossipDao(), db)
            val ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "npc_1",
                        personality = mapOf("VENGEANCE" to 88, "PRIDE" to 70),
                        goals = listOf(
                            AgentGoal(
                                kind = AgentGoalKind.SEEK_REVENGE,
                                targetId = "player", progress = 40,
                                createdAge = 25, deadlineAge = 45
                            )
                        ),
                        memories = listOf(
                            AgentMemory(
                                deedId = "deed_24_murder_1",
                                kind = DeedKind.MURDER,
                                valence = -90, salience = 85,
                                age = 24, subjectId = "player"
                            )
                        ),
                        lastAction = "SCHEME", lastActionAge = 29,
                        actionCooldowns = mapOf("REVENGE" to 33),
                        powerMomentum = 12,
                        intent = "REVENGE", intentSinceAge = 29
                    )
                ),
                sectAgents = listOf(
                    SectAgentState(
                        sectId = "sect_shaolin",
                        doctrine = mapOf("LOYALTY" to 80),
                        ambitionTargetId = "sect_tang",
                        lastMove = "DECLARE_WAR", lastMoveAge = 28,
                        playerAttention = 65,
                        power = 72, wealth = 40, aggression = 81,
                        stability = 35, influence = 66
                    )
                ),
                diplomacy = mapOf("sect_shaolin|sect_tang" to -85),
                deeds = listOf(
                    DeedRecord(
                        id = "deed_24_murder_1", kind = DeedKind.MURDER,
                        age = 24, severity = 85, valence = -85,
                        witnessIds = listOf("npc_1"),
                        audiences = listOf(Audience.LOCAL_CITY.name),
                        sectId = "sect_shaolin", regionId = "CENTRAL_PLAINS",
                        spread = 60, gossipId = "ai_gossip_deed_24_murder_1",
                        targetId = "npc_2", visibility = "WITNESSED"
                    )
                ),
                audienceReputation = mapOf(
                    Audience.RIGHTEOUS_SECTS.name to -40,
                    Audience.UNDERWORLD.name to 25
                ),
                scheduled = listOf(
                    ScheduledConsequence(
                        id = "cons_deed_24_murder_1_revenge_visit",
                        deedId = "deed_24_murder_1",
                        kind = "REVENGE_VISIT", actorId = "npc_1",
                        dueAge = 34, createdAge = 24, deferrals = 1
                    )
                ),
                director = DirectorState(
                    tension = 67, lastEmergentAge = 29,
                    categoryLastFiredAge = mapOf("COMBAT" to 29),
                    quietYears = 0, lastCrisisAge = 29
                ),
                chronicle = listOf(
                    ChronicleEntry(
                        age = 24, kind = "DEED", actorId = "player",
                        deedId = "deed_24_murder_1",
                        textEn = "At 24, Ai Hero took a life.",
                        textAr = "في سن 24، أزهق البطل روحًا.",
                        textZh = "24岁时，夺走了一条性命。",
                        importance = 3
                    )
                ),
                lastTickAge = 30,
                templateLastFiredAge = mapOf("vengeance_return" to 29)
            )
            val hero = Character(
                id = "ai_hero",
                name = "Ai Hero",
                gender = Gender.MALE,
                birthYear = 1000,
                currentAge = 30,
                seed = 777L
            ).let { base ->
                base.copy(expansion = base.expansion.copy(ai = ai))
            }

            repo.saveCharacter(hero, AppLanguage.ENGLISH)
            val loaded = repo.getCharacterOnce(hero.id)

            assertNotNull(loaded)
            assertEquals(ai, loaded!!.expansion.ai)
        } finally {
            db.close()
        }
    }
}
