package com.example.domain.engine

import com.example.data.model.ActivityInfo
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.AppLanguage
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.TerritoryState
import com.example.data.model.RegionPopulation
import com.example.data.model.DisasterState
import com.example.data.model.DeedRecord
import com.example.data.model.DirectorState
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.FamilyAgentState
import com.example.data.model.KinLink
import com.example.data.model.WantedRecord
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.story.StoryCatalog
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import com.example.data.model.StoryArcProgress
import com.example.data.model.StoryArcStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP-G integration contract: AiCoreEngine orchestration wired into
 * GameEngine.advanceYear / executeActivity, EventEngine.resolveChoice,
 * and heir creation. Subsystem behavior itself is covered by the
 * per-engine tests; this file pins the wiring: tick order and guard,
 * gate priority, prison/story deferral, gossip merge, deed memories,
 * heir reset, sanitizer idempotence, determinism, and bounded soak.
 */
class AiCoreEngineTest {

    private val game = GameEngine()

    // ------------------------------------------------------------ fixtures

    private fun sect(
        id: String,
        allies: List<String> = emptyList(),
        enemies: List<String> = emptyList()
    ) = SectInfo(
        id = id, nameEn = id, nameAr = "طائفة $id", nameZh = "${id}派",
        type = "orthodox_sword", location = "HQ", region = "CENTRAL_PLAINS",
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = 50L, reputationBonus = 10,
        ranks = listOf("Disciple", "Elder"), ranksAr = listOf("تلميذ", "شيخ"),
        ranksZh = listOf("弟子", "长老"),
        obligations = emptyList(), allies = allies, enemies = enemies
    )

    private val catalog = listOf(
        sect("sect_shaolin", allies = listOf("sect_wudang"), enemies = listOf("sect_tang")),
        sect("sect_wudang", allies = listOf("sect_shaolin")),
        sect("sect_tang", enemies = listOf("sect_shaolin")),
        sect("sect_beggar")
    )

    private fun rel(
        id: String,
        meter: Int = 30,
        type: RelationshipType = RelationshipType.FRIEND,
        sectId: String? = null,
        age: Int = 30,
        lastInteractionAge: Int = 20
    ) = NpcRelationship(
        npcId = id, name = "NPC $id", gender = Gender.MALE, age = age,
        type = type, meter = meter, sectId = sectId,
        lastInteractionAge = lastInteractionAge
    )

    private fun hero(
        age: Int = 20,
        ai: AiCoreState = AiCoreState(),
        relationships: List<NpcRelationship> = listOf(
            rel("npc_1", meter = 60, type = RelationshipType.MASTER, sectId = "sect_shaolin"),
            rel("npc_2", meter = -40, type = RelationshipType.RIVAL),
            rel("npc_3", meter = 45, type = RelationshipType.SPOUSE, age = 24),
            rel("npc_4", meter = 20, sectId = "sect_shaolin")
        ),
        prisonYearsLeft: Int = 0,
        pending: List<GameEvent> = emptyList(),
        activeStoryNodeId: String? = null
    ): Character {
        val base = Character(
            id = "ai_hero", name = "بطل الذكاء", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, maxAge = 200, seed = 424242L,
            stats = Stats(health = 100, wealth = 5000L, reputation = 40),
            sectId = "sect_shaolin",
            relationships = relationships,
            prisonYearsLeft = prisonYearsLeft
        )
        // Completed committed arc: the story gate stays closed unless a
        // test explicitly opens a story node.
        return base.copy(
            expansion = base.expansion.copy(
                ai = ai,
                pendingEvents = pending,
                activeStoryNodeId = activeStoryNodeId,
                committedBackgroundArcId = "arc_done",
                storyArcs = buildMap {
                    put(
                        "arc_done",
                        StoryArcProgress(
                            arcId = "arc_done", status = StoryArcStatus.COMPLETED
                        )
                    )
                    for (def in StoryCatalog.xianxiaDeepArcsList) {
                        put(
                            def.arcId,
                            StoryArcProgress(
                                arcId = def.arcId, status = StoryArcStatus.COMPLETED
                            )
                        )
                    }
                }
            )
        )
    }

    private fun randomEvent(id: String, category: String = "SOCIAL") = GameEvent(
        id = id, category = category,
        titleEn = id, titleAr = id, titleZh = id,
        descriptionEn = "Random pool event.", descriptionAr = "حدث.",
        descriptionZh = "事件。",
        minAge = 0, maxAge = 300,
        choices = listOf(EventChoice(textEn = "Go", textAr = "اذهب", textZh = "去"))
    )

    private fun revengeDue(dueAge: Int) = AiCoreState(
        deeds = listOf(
            DeedRecord(
                id = "deed_18_murder_1", kind = DeedKind.MURDER, age = 18,
                severity = 85, valence = -85, witnessIds = listOf("npc_1"),
                sectId = "sect_shaolin", spread = 60, targetId = "npc_2"
            )
        ),
        scheduled = listOf(
            ScheduledConsequence(
                id = "cons_deed_18_murder_1_revenge_visit",
                deedId = "deed_18_murder_1",
                kind = ConsequenceLedgerEngine.CONSEQUENCE_REVENGE,
                actorId = "npc_1", dueAge = dueAge, createdAge = 18
            )
        )
    )

    private fun advance(character: Character, events: List<GameEvent> = emptyList()) =
        game.advanceYear(
            character = character,
            allEvents = events,
            allSects = catalog,
            currentGossip = emptyList(),
            allEncounters = emptyList()
        )

    // ------------------------------------------------------- old-save / tick

    @Test
    fun `old save default ai materializes on first tick`() {
        val outcome = AiCoreEngine.tickYear(hero(), catalog, SeededRNG(1L))
        val ai = outcome.character.expansion.ai
        assertFalse(outcome.alreadyTicked)
        assertEquals(20, ai.lastTickAge)
        assertEquals(
            setOf("npc_1", "npc_2", "npc_3", "npc_4"),
            ai.npcAgents.map { it.npcId }.toSet()
        )
        assertEquals(catalog.size, ai.sectAgents.size)
        assertEquals(6, ai.diplomacy.size)
        assertTrue(ai.deeds.isEmpty())
        // Personality materialized for every agent.
        assertTrue(ai.npcAgents.all { it.personality.isNotEmpty() })
    }

    @Test
    fun `second tick same age is a no-op`() {
        val first = AiCoreEngine.tickYear(hero(), catalog, SeededRNG(1L))
        val second = AiCoreEngine.tickYear(first.character, catalog, SeededRNG(2L))
        assertTrue(second.alreadyTicked)
        assertTrue(second.gossipSeeds.isEmpty())
        assertEquals(
            first.character.expansion.ai,
            second.character.expansion.ai
        )
    }

    @Test
    fun `advanceYear ticks ai and merges gossip seeds`() {
        val outcome = advance(hero(ai = revengeDue(dueAge = 40)))
        assertEquals(21, outcome.character.expansion.ai.lastTickAge)
        assertTrue(outcome.character.expansion.ai.npcAgents.isNotEmpty())
        assertTrue(outcome.updatedGossip.size <= AiCoreEngine.MAX_GOSSIP)
        assertEquals(
            outcome.updatedGossip.map { it.id }.distinct().size,
            outcome.updatedGossip.size
        )
    }

    // ---------------------------------------------------------- gate priority

    @Test
    fun `due ai consequence beats living and random pool and marks major`() {
        val outcome = advance(
            hero(ai = revengeDue(dueAge = 21)),
            events = listOf(randomEvent("evt_random_social"))
        )
        assertEquals(1, outcome.queuedEvents.size)
        assertTrue(
            outcome.queuedEvents.first().id.startsWith("ai_vengeance_return:npc_1:21")
        )
        val ai = outcome.character.expansion.ai
        assertTrue(ai.scheduled.single().fired)
        assertEquals(21, outcome.character.expansion.livingWorld.lastMajorEventAge)
        assertEquals(21, ai.director.categoryLastFiredAge["COMBAT"])
        assertEquals(21, ai.templateLastFiredAge["vengeance_return"])
    }

    @Test
    fun `pending follow-up beats due ai consequence without deferring it`() {
        val pending = randomEvent("evt_pending").copy(minAge = 11, maxAge = 60)
        val outcome = advance(
            hero(ai = revengeDue(dueAge = 21), pending = listOf(pending)),
            events = listOf(randomEvent("evt_random_social"))
        )
        assertEquals(listOf("evt_pending"), outcome.queuedEvents.map { it.id })
        val cons = outcome.character.expansion.ai.scheduled.single()
        assertFalse(cons.fired)
        assertEquals(22, cons.dueAge)
        assertEquals(1, cons.deferrals)
    }

    @Test
    fun `prison defers due consequence while agents still tick`() {
        var character = hero(ai = revengeDue(dueAge = 21), prisonYearsLeft = 2)

        var outcome = advance(character)
        assertTrue(outcome.queuedEvents.isEmpty())
        var cons = outcome.character.expansion.ai.scheduled.single()
        assertEquals(22, cons.dueAge)
        assertEquals(1, cons.deferrals)
        assertFalse(cons.fired)
        // Agents ticked behind bars: roster + sects seeded, age stamped.
        assertEquals(21, outcome.character.expansion.ai.lastTickAge)
        assertTrue(outcome.character.expansion.ai.npcAgents.isNotEmpty())
        assertEquals(catalog.size, outcome.character.expansion.ai.sectAgents.size)

        outcome = advance(outcome.character)
        assertTrue(outcome.queuedEvents.isEmpty())
        cons = outcome.character.expansion.ai.scheduled.single()
        assertEquals(23, cons.dueAge)
        assertEquals(2, cons.deferrals)

        // Free at 23: the deferred consequence finally surfaces.
        outcome = advance(outcome.character)
        assertEquals(1, outcome.queuedEvents.size)
        assertTrue(outcome.queuedEvents.first().id.startsWith("ai_vengeance_return:"))
        assertTrue(outcome.character.expansion.ai.scheduled.single().fired)
    }

    @Test
    fun `story node defers due consequence`() {
        val outcome = advance(
            hero(ai = revengeDue(dueAge = 21), activeStoryNodeId = "node_open")
        )
        assertTrue(outcome.queuedEvents.isEmpty())
        val cons = outcome.character.expansion.ai.scheduled.single()
        assertEquals(22, cons.dueAge)
        assertEquals(1, cons.deferrals)
        assertEquals(21, outcome.character.expansion.ai.lastTickAge)
    }

    @Test
    fun `emergent beat surfaces through director gate and records`() {
        val grudge = AgentMemory(
            deedId = "deed_old", kind = DeedKind.BETRAYAL,
            valence = -90, salience = 90, age = 25, subjectId = "player"
        )
        val character = hero(
            age = 30,
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(npcId = "npc_2", memories = listOf(grudge))
                ),
                director = DirectorState(tension = 40, quietYears = 10)
            )
        )
        val (after, event) = AiCoreEngine.surfaceEmergent(character, catalog, SeededRNG(5L))
        assertNotNull(event)
        assertTrue(event!!.id.startsWith("ai_"))
        assertEquals(30, after.expansion.ai.director.lastEmergentAge)
        assertEquals(0, after.expansion.ai.director.quietYears)
        val templateId = AiDirector.templateIdOf(event)
        assertNotNull(templateId)
        assertEquals(30, after.expansion.ai.templateLastFiredAge[templateId!!])
    }

    // ------------------------------------------------------------ deed memory

    @Test
    fun `resolveChoice records deed and witness memories`() {
        val character = AiCoreEngine.tickYear(hero(), catalog, SeededRNG(1L)).character
        val event = randomEvent("evt_betrayal", category = "SOCIAL")
        val choice = EventChoice(
            textEn = "Betray", textAr = "اخن", textZh = "背叛",
            chance = 1.0,
            successConsequences = EventConsequences(
                karma = -10, reputation = -5, relationshipDelta = -12
            )
        )
        val (after, result) = game.eventEngine.resolveChoice(
            event, choice, character, SeededRNG(3L)
        )
        assertTrue(result.isSuccess)
        val ai = after.expansion.ai
        assertEquals(1, ai.deeds.size)
        val deed = ai.deeds.single()
        assertTrue(deed.witnessIds.isNotEmpty())
        assertTrue(deed.witnessIds.size <= AiCoreEngine.MAX_WITNESSES)
        // Every witness agent carries a memory of the deed.
        for (witnessId in deed.witnessIds) {
            val agent = ai.npcAgents.firstOrNull { it.npcId == witnessId }
            assertNotNull("witness $witnessId has no agent", agent)
            assertTrue(agent!!.memories.any { it.deedId == deed.id })
        }
    }

    @Test
    fun `ai event branch feeds subject memory kind and cruel`() {
        val base = AiCoreEngine.tickYear(hero(), catalog, SeededRNG(1L)).character
        val composed = EmergentEventComposer.composeById(
            "vengeance_return",
            EmergentEventComposer.AiSubject(id = "npc_1", displayName = "NPC npc_1"),
            base, SeededRNG(9L)
        )!!
        val event = composed.event
        assertEquals(3, event.choices.size)

        // Choice 2: pay compensation and admit the wrong (kind).
        val (afterKind, _) = game.eventEngine.resolveChoice(
            event, event.choices[1], base, SeededRNG(3L)
        )
        val kindMemory = afterKind.expansion.ai.npcAgents
            .first { it.npcId == "npc_1" }.memories
            .maxByOrNull { it.salience }
        assertNotNull(kindMemory)
        assertEquals(60, kindMemory!!.valence)
        assertTrue(afterKind.expansion.ai.deeds.isNotEmpty())

        // Choice 3: deny everything and walk away (cruel).
        val (afterCruel, _) = game.eventEngine.resolveChoice(
            event, event.choices[2], base, SeededRNG(3L)
        )
        val cruelMemory = afterCruel.expansion.ai.npcAgents
            .first { it.npcId == "npc_1" }.memories
            .maxByOrNull { it.salience }
        assertNotNull(cruelMemory)
        assertEquals(-70, cruelMemory!!.valence)
    }

    @Test
    fun `foreign ai id degrades gracefully`() {
        val character = hero()
        val foreign = randomEvent("ai_no_such_template:npc_1:20")
        val choice = EventChoice(
            textEn = "Go", textAr = "اذهب", textZh = "去", chance = 1.0,
            successConsequences = EventConsequences(karma = 1)
        )
        val (after, _) = game.eventEngine.resolveChoice(
            foreign, choice, character, SeededRNG(3L)
        )
        // Not notable + unknown template: no deed, no crash.
        assertTrue(after.expansion.ai.deeds.isEmpty())
    }

    private fun worldOutcome(
        character: Character,
        cons: EventConsequences,
        success: Boolean = true
    ): Character = AiCoreEngine.recordEventOutcome(
        character = character,
        event = randomEvent("world_flag_test"),
        choice = EventChoice(
            textEn = "Go", textAr = "اذهب", textZh = "去",
            successConsequences = cons,
            failureConsequences = cons
        ),
        success = success,
        cons = cons,
        rng = SeededRNG(31L)
    )

    @Test
    fun `relief targets the gating disaster region not the player region`() {
        // Severe plague in SOUTHERN_BORDER gates QUARANTINE while
        // the player stands in CENTRAL_PLAINS.
        val ai = AiCoreState(
            disasters = listOf(
                DisasterState(
                    id = "plague_south", kind = "PLAGUE",
                    regionId = "SOUTHERN_BORDER", severity = 80,
                    phase = "ACTIVE", startedAge = 19, yearsLeft = 2,
                    forewarnedAge = 18
                )
            ),
            populations = listOf(
                RegionPopulation(
                    regionId = "CENTRAL_PLAINS", prosperity = 50
                ),
                RegionPopulation(
                    regionId = "SOUTHERN_BORDER", prosperity = 50
                )
            )
        )
        val result = worldOutcome(
            hero(ai = ai),
            EventConsequences(
                karma = 4, reputation = 3, wealth = -150,
                addFlags = listOf("AI_WORLD_QUARANTINE")
            )
        )
        assertEquals(
            80 - 35 / 2,
            result.expansion.ai.disasters.single().severity
        )
        assertTrue(result.expansion.ai.worldHistory.any {
            it.kind == "DISASTER_RELIEF" &&
                it.regionId == "SOUTHERN_BORDER"
        })
        assertEquals(
            50,
            result.expansion.ai.populations
                .first { it.regionId == "CENTRAL_PLAINS" }.prosperity
        )
    }

    @Test
    fun `peace envoy and sell secrets move a settled truce`() {
        fun settledAi() = AiCoreState(
            territories = listOf(
                TerritoryState(
                    regionId = "CENTRAL_PLAINS",
                    controllerSectId = "sect_shaolin", control = 60,
                    truceUntilAge = 26, truceSettledAge = 19,
                    lastChangeAge = -1
                )
            )
        )
        val extended = worldOutcome(
            hero(ai = settledAi()),
            EventConsequences(
                karma = 4, reputation = 5,
                addFlags = listOf("AI_WORLD_PEACE_ENVOY")
            )
        )
        assertEquals(
            28,
            extended.expansion.ai.territories.single().truceUntilAge
        )
        assertTrue(extended.expansion.ai.worldHistory.any {
            it.kind == "TERRITORY_TRUCE_EXTENDED"
        })

        val shortened = worldOutcome(
            hero(ai = settledAi()),
            EventConsequences(
                karma = -5, reputation = -2, wealth = 260,
                addFlags = listOf("AI_WORLD_SELL_SECRETS")
            )
        )
        assertEquals(
            24,
            shortened.expansion.ai.territories.single().truceUntilAge
        )
        assertTrue(shortened.expansion.ai.worldHistory.any {
            it.kind == "TERRITORY_TRUCE_SHORTENED"
        })
        // Selling secrets is still exploitation: crime + heat.
        assertTrue(shortened.expansion.ai.deeds.any {
            it.kind == DeedKind.CRIME
        })
        assertTrue(shortened.expansion.ai.wanted.any { it.heat > 0 })
    }

    @Test
    fun `medicine success and turned away refugees mint no crime`() {
        val medicine = worldOutcome(
            hero(),
            EventConsequences(
                karma = 3, reputation = 2, wealth = 180,
                addFlags = listOf("AI_WORLD_SMUGGLING")
            )
        )
        assertTrue(medicine.expansion.ai.deeds.none {
            it.kind == DeedKind.CRIME
        })
        assertTrue(medicine.expansion.ai.wanted.none { it.heat > 0 })
        assertTrue(medicine.expansion.ai.crimeCases.isEmpty())

        val turnedAway = worldOutcome(
            hero(),
            EventConsequences(
                karma = -4, reputation = -2,
                addFlags = listOf("AI_WORLD_REFUGEE_TURNED_AWAY")
            )
        )
        assertTrue(turnedAway.expansion.ai.deeds.none {
            it.kind == DeedKind.CRIME
        })
        assertTrue(turnedAway.expansion.ai.wanted.none { it.heat > 0 })
        assertTrue(turnedAway.expansion.ai.crimeCases.isEmpty())

        // War-cargo smuggling (negative karma) still mints crime.
        val cargo = worldOutcome(
            hero(),
            EventConsequences(
                karma = -4, reputation = -2, wealth = 340,
                addFlags = listOf("AI_WORLD_SMUGGLING")
            )
        )
        assertTrue(cargo.expansion.ai.deeds.any {
            it.kind == DeedKind.CRIME
        })
        assertTrue(cargo.expansion.ai.wanted.any { it.heat > 0 })
    }

    @Test
    fun `notable activity records capped deed, quiet activity does not`() {
        val character = AiCoreEngine.tickYear(hero(), catalog, SeededRNG(1L)).character
        fun activity(id: String, category: String, karma: Int, reputation: Int) =
            ActivityInfo(
                id = id, category = category,
                nameEn = id, nameAr = id, nameZh = id,
                descriptionEn = "d", descriptionAr = "d", descriptionZh = "d",
                minAge = 0, wealthCost = 0L, qiCost = 0, yearsCost = 0,
                cooldown = 0, qiDelta = 0, healthDelta = 0, smartsDelta = 0,
                looksDelta = 0, reputationDelta = reputation, karmaDelta = karma,
                wealthDelta = 0L, charismaDelta = 0, comprehensionDelta = 0,
                cultivationProgressDelta = 0
            )
        val afterCrime = AiCoreEngine.recordActivityDeed(
            character, activity("act_steal", "CRIME", karma = -5, reputation = 0),
            SeededRNG(4L)
        )
        val deed = afterCrime.expansion.ai.deeds.single()
        assertEquals(DeedKind.CRIME, deed.kind)
        assertTrue(deed.severity <= 45)
        assertTrue(afterCrime.expansion.ai.scheduled.isEmpty())
        assertTrue(
            afterCrime.expansion.ai.npcAgents.any { agent ->
                agent.memories.any { it.deedId == deed.id }
            }
        )
        // Same age + kind again: deduped, no reputation grinding.
        val afterRepeat = AiCoreEngine.recordActivityDeed(
            afterCrime, activity("act_steal_2", "CRIME", karma = -5, reputation = 0),
            SeededRNG(4L)
        )
        assertEquals(1, afterRepeat.expansion.ai.deeds.size)
        assertEquals(
            afterCrime.expansion.ai.audienceReputation,
            afterRepeat.expansion.ai.audienceReputation
        )

        val afterQuiet = AiCoreEngine.recordActivityDeed(
            character, activity("act_meditate", "CULTIVATION", karma = 0, reputation = 0),
            SeededRNG(4L)
        )
        assertTrue(afterQuiet.expansion.ai.deeds.isEmpty())
    }

    @Test
    fun `witness pick is deterministic capped and sect-first`() {
        val many = (1..12).map { i ->
            rel(
                "npc_$i", meter = i * 5,
                sectId = if (i <= 3) "sect_shaolin" else null
            )
        }
        val character = hero(relationships = many)
        val first = AiCoreEngine.witnessesFor(character)
        val second = AiCoreEngine.witnessesFor(character)
        assertEquals(first, second)
        assertEquals(AiCoreEngine.MAX_WITNESSES, first.size)
        assertTrue(first.containsAll(listOf("npc_1", "npc_2", "npc_3")))
    }

    // ------------------------------------------------------------- audiences

    @Test
    fun `audiences diverge on the same deed`() {
        var character = hero()
        val recorded = ConsequenceLedgerEngine.recordDeed(
            character = character,
            kind = DeedKind.THEFT, severity = 80, valence = -80,
            witnessIds = listOf("npc_1"), rng = SeededRNG(6L)
        )
        character = recorded.character
        // Let word travel until every audience has judged the theft.
        repeat(6) {
            character = character.copy(currentAge = character.currentAge + 1)
            character = AiCoreEngine.tickYear(character, catalog, SeededRNG(6L)).character
        }
        val rep = character.expansion.ai.audienceReputation
        val merchants = rep[Audience.MERCHANTS.name] ?: 0
        val righteous = rep[Audience.RIGHTEOUS_SECTS.name] ?: 0
        val underworld = rep[Audience.UNDERWORLD.name] ?: 0
        assertTrue("merchants condemn theft: $merchants", merchants < 0)
        assertTrue("righteous condemn theft: $righteous", righteous < 0)
        assertTrue("underworld applauds theft: $underworld", underworld > 0)
        assertTrue(underworld - merchants >= 15)
    }

    // ------------------------------------------------------------------ heir

    @Test
    fun `heir reset keeps institutions and grave history only`() {
        val chronicle = (1..15).map { i ->
            ChronicleEntry(
                age = i, kind = "DEED", actorId = "player",
                textEn = "entry $i", textAr = "قيد $i", textZh = "条目 $i",
                importance = 2
            )
        }
        val parentAi = AiCoreState(
            npcAgents = listOf(NpcAgentState(npcId = "npc_1")),
            sectAgents = listOf(
                SectAgentState(
                    sectId = "sect_shaolin", power = 70,
                    lastMove = "RECRUIT", lastMoveAge = 53,
                    moveCooldowns = mapOf("RECRUIT" to 58)
                )
            ),
            diplomacy = mapOf("sect_shaolin|sect_tang" to -80),
            deeds = listOf(
                DeedRecord(id = "deed_trivial", severity = 3, age = 30),
                DeedRecord(id = "deed_edge", severity = 4, age = 31),
                DeedRecord(id = "deed_grave", severity = 90, age = 32)
            ),
            audienceReputation = mapOf(
                Audience.JIANGHU.name to 50,
                Audience.UNDERWORLD.name to -31,
                Audience.MERCHANTS.name to 1
            ),
            scheduled = listOf(
                ScheduledConsequence(
                    id = "cons_x", deedId = "deed_grave",
                    kind = "REVENGE_VISIT", actorId = "npc_1", dueAge = 60
                )
            ),
            director = DirectorState(tension = 80, quietYears = 3),
            chronicle = chronicle,
            lastTickAge = 55,
            templateLastFiredAge = mapOf("vengeance_return" to 50)
        )
        val parent = hero(
            age = 55, ai = parentAi,
            pending = listOf(randomEvent("evt_parent_pending"))
        )
        val heirRel = rel(
            "heir_1", meter = 80, type = RelationshipType.CHILD, age = 14
        )
        val heir = game.legacyAndGossipEngine.createHeirCharacter(
            parent, heirRel, AppLanguage.ENGLISH, SeededRNG(11L)
        )
        val ai = heir.expansion.ai
        assertTrue(ai.npcAgents.isEmpty())
        assertTrue(ai.scheduled.isEmpty())
        // Sect agent carries over, age stamps rebased to heir start 14:
        // last move 2 years before the parent's last tick -> age 12,
        // cooldown 3 years remaining -> until heir age 17.
        val sectAgent = ai.sectAgents.single()
        assertEquals(70, sectAgent.power)
        assertEquals(12, sectAgent.lastMoveAge)
        assertEquals(mapOf("RECRUIT" to 17), sectAgent.moveCooldowns)
        assertTrue(heir.expansion.pendingEvents.isEmpty())
        assertEquals(parentAi.diplomacy, ai.diplomacy)
        // Only grave deeds (severity >= 50) carry, settled with full
        // audiences as history that never judges the heir again.
        assertEquals(listOf("deed_grave"), ai.deeds.map { it.id })
        assertTrue(ai.deeds.single().settled)
        assertEquals(
            Audience.entries.map { it.name },
            ai.deeds.single().audiences
        )
        assertEquals(25, ai.audienceReputation[Audience.JIANGHU.name])
        assertEquals(-15, ai.audienceReputation[Audience.UNDERWORLD.name])
        assertNull(ai.audienceReputation[Audience.MERCHANTS.name])
        assertEquals(12, ai.chronicle.size)
        assertEquals("entry 15", ai.chronicle.last().textEn)
        assertEquals(40, ai.director.tension)
        assertEquals(-1, ai.lastTickAge)
        assertTrue(ai.templateLastFiredAge.isEmpty())
    }

    // -------------------------------------------------------------- sanitizer

    @Test
    fun `sanitizer clamps caps drops orphans and is idempotent`() {
        val corrupt = AiCoreState(
            aiVersion = 0,
            npcAgents = listOf(
                NpcAgentState(
                    npcId = "npc_1",
                    personality = mapOf("AMBITION" to 500, "NOPE" to 10),
                    memories = (1..20).map { i ->
                        AgentMemory(
                            deedId = "deed_$i", valence = 999,
                            salience = 50 + i, age = 20
                        )
                    },
                    intent = "NOT_AN_ACTION", intentSinceAge = 19,
                    powerMomentum = 999, dormantYears = 99
                ),
                NpcAgentState(npcId = "npc_1"),
                NpcAgentState(npcId = "ghost_npc"),
                NpcAgentState(npcId = "")
            ),
            sectAgents = listOf(
                SectAgentState(sectId = "sect_shaolin", power = 500),
                SectAgentState(sectId = "sect_unknown", power = 50)
            ),
            diplomacy = mapOf(
                "sect_tang|sect_shaolin" to -500,
                "sect_shaolin|sect_unknown" to 10,
                "broken" to 5
            ),
            deeds = listOf(
                DeedRecord(id = "deed_a", severity = 500, valence = -999, spread = 500),
                DeedRecord(id = "deed_a", severity = 10),
                DeedRecord(id = "")
            ),
            audienceReputation = mapOf(
                Audience.JIANGHU.name to 500, "NOPE" to 10, Audience.FAMILY.name to 0
            ),
            scheduled = listOf(
                ScheduledConsequence(id = "cons_a", kind = "REVENGE_VISIT", dueAge = 30),
                ScheduledConsequence(id = "cons_a", kind = "REVENGE_VISIT", dueAge = 31),
                ScheduledConsequence(id = "", kind = "REVENGE_VISIT"),
                ScheduledConsequence(id = "cons_blank", kind = "")
            ),
            director = DirectorState(tension = 500, quietYears = 999),
            chronicle = (1..100).map { i ->
                ChronicleEntry(
                    age = i, kind = "DEED", textEn = "e$i",
                    textAr = "e$i", textZh = "e$i", importance = 9
                )
            },
            lastTickAge = 99999
        )
        val character = hero(ai = corrupt)
        // Only a verified-complete catalog (>= 9 sects) may prune sect
        // agents/diplomacy; a partial one preserves them.
        val completeCatalog = catalog + (5..9).map { sect("sect_extra_$it") }
        val once = AiSanitizer.sanitize(character, completeCatalog)
        val twice = AiSanitizer.sanitize(once, completeCatalog)
        assertEquals(once.expansion.ai, twice.expansion.ai)

        val ai = once.expansion.ai
        assertEquals(1, ai.aiVersion)
        assertEquals(listOf("npc_1"), ai.npcAgents.map { it.npcId })
        val agent = ai.npcAgents.single()
        assertEquals(100, agent.personality["AMBITION"])
        assertNull(agent.personality["NOPE"])
        assertEquals(AiTuning.MAX_MEMORIES_PER_AGENT, agent.memories.size)
        assertTrue(agent.memories.all { it.valence in -100..100 })
        assertEquals("", agent.intent)
        assertEquals(0, agent.intentSinceAge)
        assertEquals(100, agent.powerMomentum)
        assertEquals(listOf("sect_shaolin"), ai.sectAgents.map { it.sectId })
        assertEquals(100, ai.sectAgents.single().power)
        assertEquals(mapOf("sect_shaolin|sect_tang" to -100), ai.diplomacy)
        assertEquals(1, ai.deeds.size)
        assertEquals(100, ai.deeds.single().severity)
        assertEquals(mapOf(Audience.JIANGHU.name to 100), ai.audienceReputation)
        assertEquals(listOf("cons_a"), ai.scheduled.map { it.id })
        assertEquals(100, ai.director.tension)
        assertTrue(ai.chronicle.size <= AiTuning.MAX_CHRONICLE)
        assertTrue(ai.chronicle.all { it.importance in 1..3 })
        assertTrue(ai.lastTickAge <= 1000)
    }

    @Test
    fun `gossip merge dedupes caps and preserves identity when empty`() {
        fun gossip(id: String) = GossipItem(
            id = id, characterId = "ai_hero",
            contentEn = id, contentAr = id, contentZh = id,
            type = GossipType.TRUE, sentiment = GossipSentiment.POSITIVE,
            originCity = "Luoyang", spreadCount = 1, createdAge = 20
        )
        val existing = (1..149).map { gossip("g_$it") }
        assertTrue(AiCoreEngine.mergeGossip(existing, emptyList()) === existing)
        val merged = AiCoreEngine.mergeGossip(
            existing, listOf(gossip("g_new"), gossip("g_1"), gossip("g_new"))
        )
        assertEquals(AiCoreEngine.MAX_GOSSIP, merged.size)
        assertEquals("g_new", merged.first().id)
        assertEquals(merged.map { it.id }.distinct().size, merged.size)
    }

    @Test
    fun `weight modifier guard keeps pool alive`() {
        val character = hero(age = 25)
        val events = listOf(randomEvent("evt_a"), randomEvent("evt_b", "COMBAT"))
        val picked = game.eventEngine.getEventsForAge(
            25, character, events, SeededRNG(2L),
            weightModifier = { Double.NaN }
        )
        assertTrue(picked.isNotEmpty())
        val weighted = game.eventEngine.getEventsForAge(
            25, character, events, SeededRNG(2L),
            weightModifier = AiCoreEngine.weightModifier(character)
        )
        assertTrue(weighted.isNotEmpty())
    }

    // ------------------------------------------------- determinism and soak

    @Test
    fun `sixty year replay is deterministic in ai state`() {
        fun run(): Pair<AiCoreState, List<String>> {
            var character = hero(ai = revengeDue(dueAge = 25))
            val queuedIds = mutableListOf<String>()
            var gossip: List<GossipItem> = emptyList()
            val pool = listOf(
                randomEvent("evt_social_a"),
                randomEvent("evt_combat_a", "COMBAT"),
                randomEvent("evt_politics_a", "POLITICS"),
                randomEvent("evt_wealth_a", "WEALTH")
            )
            repeat(60) {
                // Keep the fixture alive for the full replay: health
                // drift + resolved-beat wounds are not what is pinned.
                character = character.copy(
                    stats = character.stats.copy(health = 100)
                )
                val outcome = game.advanceYear(
                    character = character,
                    allEvents = pool,
                    allSects = catalog,
                    currentGossip = gossip,
                    allEncounters = emptyList()
                )
                character = outcome.character
                gossip = outcome.updatedGossip
                queuedIds += outcome.queuedEvents.map { it.id }
                // Resolve queued events with the first choice, like a
                // player would, so deed/memory feedback is exercised.
                for (event in outcome.queuedEvents) {
                    val choice = event.choices.firstOrNull() ?: continue
                    character = game.eventEngine.resolveChoice(
                        event, choice, character,
                        SeededRNG(SeededRNG.getAgeSeed(character.seed, character.currentAge))
                            .fork("test-resolve-${event.id}")
                    ).first
                    character = game.onEventQueueResolved(character, event.id, null)
                }
            }
            assertTrue(character.isAlive)
            assertEquals(80, character.currentAge)
            return character.expansion.ai to queuedIds
        }
        val (aiA, queuedA) = run()
        val (aiB, queuedB) = run()
        assertEquals(queuedA, queuedB)
        assertEquals(aiA, aiB)
        assertEquals(80, aiA.lastTickAge)
    }

    @Test
    fun `three hundred year soak stays bounded`() {
        var character = hero(age = 20)
        var gossip: List<GossipItem> = emptyList()
        val kinds = listOf(
            DeedKind.THEFT, DeedKind.RESCUE, DeedKind.BETRAYAL,
            DeedKind.GENEROSITY, DeedKind.MURDER, DeedKind.MERCY
        )
        for (year in 1..300) {
            character = character.copy(currentAge = 20 + year)
            if (year % 3 == 0) {
                val kind = kinds[(year / 3) % kinds.size]
                val recorded = ConsequenceLedgerEngine.recordDeed(
                    character = character,
                    kind = kind, severity = 80,
                    valence = if (kind in listOf(DeedKind.RESCUE, DeedKind.GENEROSITY, DeedKind.MERCY)) 80 else -80,
                    targetId = "npc_2",
                    witnessIds = listOf("npc_1", "npc_4"),
                    rng = SeededRNG(7L)
                )
                character = AiCoreEngine.writeDeedMemories(
                    recorded.character, recorded.deed!!, SeededRNG(7L)
                )
            }
            val outcome = AiCoreEngine.tickYear(character, catalog, SeededRNG(7L))
            character = outcome.character
            gossip = AiCoreEngine.mergeGossip(gossip, outcome.gossipSeeds)
            // Surface or defer due consequences alternately, like the
            // gate would across free and blocked years.
            character = if (year % 2 == 0) {
                AiCoreEngine.surfaceDueConsequence(
                    character, outcome.dueConsequences, catalog, SeededRNG(7L)
                ).first
            } else {
                AiCoreEngine.deferDueConsequences(character)
            }
            if (year % 50 == 0) assertBounded(character, gossip)
        }
        assertBounded(character, gossip)
        assertEquals(320, character.expansion.ai.lastTickAge)
    }

    private fun assertBounded(character: Character, gossip: List<GossipItem>) {
        val ai = character.expansion.ai
        assertTrue(ai.npcAgents.size <= AiTuning.MAX_NPC_AGENTS)
        assertTrue(ai.sectAgents.size <= AiTuning.MAX_SECT_AGENTS)
        assertTrue(ai.deeds.size <= AiTuning.MAX_DEEDS)
        assertTrue(ai.scheduled.size <= AiTuning.MAX_SCHEDULED)
        assertTrue(ai.chronicle.size <= AiTuning.MAX_CHRONICLE)
        assertTrue(ai.diplomacy.size <= 36)
        assertTrue(ai.audienceReputation.size <= Audience.entries.size)
        assertTrue(ai.director.tension in 0..100)
        assertTrue(gossip.size <= AiCoreEngine.MAX_GOSSIP)
        for (agent in ai.npcAgents) {
            assertTrue(agent.memories.size <= AiTuning.MAX_MEMORIES_PER_AGENT)
            assertTrue(agent.goals.size <= AiTuning.MAX_GOALS_PER_AGENT)
            assertTrue(agent.personality.values.all { it in 0..100 })
            assertTrue(agent.memories.all { it.valence in -100..100 && it.salience in 0..100 })
        }
        for (agent in ai.sectAgents) {
            assertTrue(agent.power in 0..100 && agent.wealth in 0..100)
            assertTrue(agent.aggression in 0..100 && agent.stability in 0..100)
            assertTrue(agent.influence in 0..100 && agent.playerAttention in 0..100)
        }
        assertTrue(ai.diplomacy.values.all { it in -100..100 })
        assertTrue(ai.audienceReputation.values.all { it in -100..100 })
        assertTrue(ai.deeds.all { it.severity in 0..100 && it.spread in 0..100 })
    }

    @Test
    fun `phase2 consequence kinds surface their templates`() {
        // Kind -> (actorId, expected template id, sanitized subject).
        val cases = listOf(
            Triple(
                ConsequenceLedgerEngine.CONSEQUENCE_FAMILY_FEUD,
                "family:fam_lin", "fam_feud_demand"
            ),
            Triple(
                ConsequenceLedgerEngine.CONSEQUENCE_HEIR_GRUDGE,
                "family:fam_lin", "fam_heir_grudge_return"
            ),
            Triple(
                ConsequenceLedgerEngine.CONSEQUENCE_LAW_ARREST,
                "law:IMPERIAL_WATCH", "law_arrest_warrant"
            ),
            Triple(
                ConsequenceLedgerEngine.CONSEQUENCE_MARKET_SHOCK,
                "market:CENTRAL_PLAINS", "mkt_shortage"
            )
        )
        for ((kind, actorId, templateId) in cases) {
            val cons = ScheduledConsequence(
                id = "cons_phase2_${kind.lowercase()}",
                deedId = "deed_phase2", kind = kind, actorId = actorId,
                dueAge = 20, createdAge = 19
            )
            // Valid backing state: feud house + hot local hunt, so
            // the stale-reckoning recheck lets each beat surface.
            val character = hero(
                age = 30,
                ai = AiCoreState(
                    scheduled = listOf(cons),
                    families = listOf(
                        FamilyAgentState(
                            familyId = "fam_lin", surname = "Lin",
                            stanceToPlayer = -80,
                            feudFamilyIds = listOf("family:player")
                        )
                    ),
                    wanted = listOf(
                        WantedRecord(
                            regionId = "CENTRAL_PLAINS",
                            authorityId = "IMPERIAL_WATCH",
                            heat = 60, bountySilver = 600L,
                            status = "WARM"
                        )
                    )
                )
            )
            val (after, event) = AiCoreEngine.surfaceDueConsequence(
                character, listOf(cons), catalog, SeededRNG(99L)
            )
            assertNotNull("$kind should surface, not settle", event)
            assertTrue(
                "$kind event id ${event!!.id}",
                event.id.startsWith("ai_$templateId:")
            )
            // Prefixed actor survives as the sanitized subject segment.
            assertTrue(
                "$kind subject in ${event.id}",
                event.id.contains(actorId.replace(':', '_'))
            )
            assertTrue(
                "$kind marked fired",
                after.expansion.ai.scheduled.single().fired
            )
        }
    }

    @Test
    fun `stale arrest and feud consequences settle instead of firing`() {
        val arrest = ScheduledConsequence(
            id = "cons_stale_arrest", deedId = "deed_x",
            kind = ConsequenceLedgerEngine.CONSEQUENCE_LAW_ARREST,
            actorId = "law:IMPERIAL_WATCH", dueAge = 20, createdAge = 19
        )
        val feud = ScheduledConsequence(
            id = "cons_stale_feud", deedId = "deed_y",
            kind = ConsequenceLedgerEngine.CONSEQUENCE_FAMILY_FEUD,
            actorId = "family:fam_calm", dueAge = 20, createdAge = 19
        )
        val character = hero(
            age = 30,
            ai = AiCoreState(
                scheduled = listOf(arrest, feud),
                families = listOf(
                    FamilyAgentState(
                        familyId = "fam_calm", stanceToPlayer = 10
                    )
                )
            )
        )
        val (after, event) = AiCoreEngine.surfaceDueConsequence(
            character, listOf(arrest, feud), catalog, SeededRNG(3L)
        )
        assertNull(event)
        assertTrue(after.expansion.ai.scheduled.all { it.fired })
        assertEquals(
            2,
            after.expansion.ai.chronicle.count {
                it.kind == "CONSEQUENCE_SETTLED"
            }
        )
    }

    @Test
    fun `already ticked old save still seeds phase2 layers`() {
        val character = hero(
            age = 30,
            ai = AiCoreState(lastTickAge = 30)
        ).copy(bounty = 240L)
        val outcome = AiCoreEngine.tickYear(
            character, catalog, SeededRNG(5L)
        )
        assertTrue(outcome.alreadyTicked)
        val ai = outcome.character.expansion.ai
        assertEquals(30, ai.lastTickAge)
        assertTrue(ai.families.isNotEmpty())
        assertTrue(ai.markets.isNotEmpty())
        assertTrue(ai.wanted.isNotEmpty())
    }

    @Test
    fun `family subject outcome targets the family not a fake npc`() {
        val family = FamilyAgentState(
            familyId = "family:enemy1", headNpcId = "npc_2",
            surname = "Lin", memberIds = listOf("npc_2"),
            stanceToPlayer = -80,
            feudFamilyIds = listOf("family:player")
        )
        val character = hero(
            age = 30,
            ai = AiCoreState(families = listOf(family))
        )
        val composed = EmergentEventComposer.composeById(
            "fam_feud_demand",
            EmergentEventComposer.AiSubject(
                id = "family:family:enemy1",
                displayName = "the Lin family"
            ),
            character, SeededRNG(7L)
        )!!
        val choice = composed.event.choices.first()
        val after = AiCoreEngine.recordEventOutcome(
            character, composed.event, choice, success = true,
            cons = EventConsequences(karma = -5, reputation = -4),
            rng = SeededRNG(7L)
        )
        val deed = after.expansion.ai.deeds.last()
        assertEquals("family:enemy1", deed.targetId)
        assertTrue(
            after.expansion.ai.families
                .first { it.familyId == "family:enemy1" }
                .memories.any { it.deedId == deed.id }
        )
        assertTrue(
            after.expansion.ai.npcAgents.none {
                it.npcId.startsWith("family")
            }
        )
    }

    @Test
    fun `heirAi scales wanted whole and retains kin promise`() {
        val parent = AiCoreState(
            lastTickAge = 60,
            families = listOf(
                FamilyAgentState(
                    familyId = "family:lin", surname = "Lin",
                    heirName = "Lin Xuan", heirBornAge = -1,
                    stanceToPlayer = -40
                )
            ),
            kinLinks = listOf(
                KinLink(
                    npcId = "heir:family:lin", familyId = "family:lin",
                    inheritedDeedIds = listOf("deed_1")
                )
            ),
            wanted = listOf(
                WantedRecord(
                    regionId = "CENTRAL_PLAINS",
                    authorityId = "IMPERIAL_WATCH",
                    heat = 90, bountySilver = 900L, evidence = 60,
                    investigation = 60, status = "SERVING",
                    safeHaven = true
                )
            )
        )
        val heir = AiCoreEngine.heirAi(parent, heirStartAge = 12)
        val record = heir.wanted.single()
        assertEquals(30, record.heat)
        assertEquals(300L, record.bountySilver)
        assertEquals(20, record.evidence)
        assertEquals(20, record.investigation)
        assertEquals("COLD", record.status)
        assertFalse(record.safeHaven)
        assertEquals(1, heir.kinLinks.size)
        val bornAge = heir.families.single().heirBornAge
        assertTrue(bornAge in 4..12)
    }

    @Test
    fun `leaked secret deed replays onto the victim family`() {
        var character = hero(
            age = 30,
            relationships = listOf(
                rel("victim", meter = -60, type = RelationshipType.ENEMY)
                    .copy(isAlive = false)
            )
        )
        val recorded = ConsequenceLedgerEngine.recordDeed(
            character = character,
            kind = DeedKind.MURDER, severity = 100, valence = -100,
            targetId = "victim", witnessIds = emptyList(),
            rng = SeededRNG(11L)
        )
        character = recorded.character
        val deed = recorded.deed!!
        assertEquals(
            ConsequenceLedgerEngine.VISIBILITY_SECRET, deed.visibility
        )
        // While secret, the family layer has heard nothing.
        assertTrue(
            character.expansion.ai.families.none { family ->
                family.memories.any { it.deedId == deed.id }
            }
        )
        var leaked = false
        for (age in 31..110) {
            val outcome = AiCoreEngine.tickYear(
                character.copy(currentAge = age), catalog, SeededRNG(11L)
            )
            character = outcome.character
            if (character.expansion.ai.families.any { family ->
                    family.memories.any { it.deedId == deed.id }
                }
            ) {
                leaked = true
                break
            }
        }
        assertTrue("secret deed eventually leaks to family", leaked)
    }
}
