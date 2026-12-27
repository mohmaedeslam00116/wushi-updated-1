package com.example.domain.engine

import com.example.data.model.ActivityInfo
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.EventChoice
import com.example.data.model.FactionReputation
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Review-fix round (AI Phase 1): gossip id scoping, must-fired
 * consequences, heir history, dead actors, SECRET deeds, and the
 * high-severity scheduling/roster/sanitizer fixes.
 */
class AiReviewFixTest {

    private fun sect(id: String) = SectInfo(
        id = id, nameEn = id, nameAr = "طائفة $id", nameZh = "${id}派",
        type = "orthodox_sword", location = "HQ", region = "CENTRAL_PLAINS",
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = 50L, reputationBonus = 10,
        ranks = listOf("Disciple", "Elder"), ranksAr = listOf("تلميذ", "شيخ"),
        ranksZh = listOf("弟子", "长老"),
        obligations = emptyList(), allies = emptyList(), enemies = emptyList()
    )

    private val catalog = listOf(sect("sect_a"), sect("sect_b"))

    private fun rel(
        id: String,
        name: String = "NPC $id",
        meter: Int = 30,
        type: RelationshipType = RelationshipType.FRIEND,
        alive: Boolean = true,
        sectId: String? = null,
        lastInteractionAge: Int = 20
    ) = NpcRelationship(
        npcId = id, name = name, gender = Gender.MALE, age = 30,
        type = type, meter = meter, isAlive = alive, sectId = sectId,
        lastInteractionAge = lastInteractionAge
    )

    private fun hero(
        id: String = "char_a",
        age: Int = 20,
        ai: AiCoreState = AiCoreState(),
        relationships: List<NpcRelationship> = listOf(rel("npc_1")),
        pending: List<GameEvent> = emptyList()
    ): Character {
        val base = Character(
            id = id, name = "Hero $id", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, maxAge = 200, seed = 99L,
            stats = Stats(health = 100, wealth = 5000L, reputation = 40),
            relationships = relationships
        )
        return base.copy(
            expansion = base.expansion.copy(ai = ai, pendingEvents = pending)
        )
    }

    private fun pendingEvent(id: String) = GameEvent(
        id = id, category = "SOCIAL",
        titleEn = id, titleAr = id, titleZh = id,
        descriptionEn = "d", descriptionAr = "d", descriptionZh = "d",
        minAge = 0, maxAge = 300,
        choices = listOf(EventChoice(textEn = "Go", textAr = "اذهب", textZh = "去"))
    )

    private fun cons(
        id: String,
        kind: String = ConsequenceLedgerEngine.CONSEQUENCE_REVENGE,
        actorId: String = "npc_1",
        dueAge: Int = 20,
        deferrals: Int = 0
    ) = ScheduledConsequence(
        id = id, deedId = "deed_x", kind = kind, actorId = actorId,
        dueAge = dueAge, createdAge = 18, deferrals = deferrals
    )

    // ------------------------------------------------------------ B1 gossip

    @Test
    fun `ledger gossip ids are character scoped`() {
        fun gossipIdFor(charId: String): String {
            val deed = DeedRecord(
                id = "deed_18_duel_win_1", kind = DeedKind.DUEL_WIN, age = 18,
                severity = 80, valence = 70, spread = 60,
                witnessIds = listOf("npc_1")
            )
            val tick = ConsequenceLedgerEngine.tickYear(
                hero(id = charId, ai = AiCoreState(deeds = listOf(deed))),
                SeededRNG(3L)
            )
            return tick.gossipSeeds.single().id
        }
        val a = gossipIdFor("char_a")
        val b = gossipIdFor("char_b")
        assertEquals("ai_gossip_char_a_deed_18_duel_win_1", a)
        assertEquals("ai_gossip_char_b_deed_18_duel_win_1", b)
        assertTrue(a != b)
    }

    // ------------------------------------------------------- B2 must-fired

    @Test
    fun `must fired consequence evicts lesser pending with a log, never silently`() {
        val pending = (1..GameEngine.MAX_PENDING_EVENTS).map {
            pendingEvent("evt_pending_$it")
        }
        val ai = AiCoreState(
            scheduled = listOf(
                cons(
                    "cons_must", dueAge = 20,
                    deferrals = AiTuning.CONSEQUENCE_MAX_DEFERRALS
                )
            )
        )
        val outcome = AiCoreEngine.tickYear(
            hero(ai = ai, pending = pending), catalog, SeededRNG(5L)
        )
        val after = outcome.character
        val queued = after.expansion.pendingEvents
        assertEquals(GameEngine.MAX_PENDING_EVENTS, queued.size)
        assertTrue(queued.any { it.id.endsWith(":cons_must") })
        assertFalse(queued.any { it.id == "evt_pending_1" })
        assertTrue(after.expansion.ai.scheduled.single().fired)
        // The eviction is logged, not silent.
        assertTrue(after.lifeLog.any { "evt_pending_1" in it.textEn })
        assertTrue(
            after.expansion.ai.chronicle.any { it.kind == "PENDING_CROWDED_OUT" }
        )
    }

    @Test
    fun `must fired queue exceeds cap rather than discarding a consequence`() {
        val pending = (1..GameEngine.MAX_PENDING_EVENTS).map {
            pendingEvent("ai_vengeance_return:npc_1:20:cons_old_$it")
        }
        val ai = AiCoreState(
            scheduled = listOf(
                cons(
                    "cons_must", dueAge = 20,
                    deferrals = AiTuning.CONSEQUENCE_MAX_DEFERRALS
                )
            )
        )
        val outcome = AiCoreEngine.tickYear(
            hero(ai = ai, pending = pending), catalog, SeededRNG(5L)
        )
        val queued = outcome.character.expansion.pendingEvents
        assertEquals(GameEngine.MAX_PENDING_EVENTS + 1, queued.size)
        assertTrue(queued.any { it.id.endsWith(":cons_must") })
        assertTrue(
            outcome.character.expansion.ai.chronicle
                .any { it.kind == "PENDING_OVER_CAP" }
        )
    }

    @Test
    fun `consequence event ids carry the consequence id and do not collide`() {
        val ai = AiCoreState(
            scheduled = listOf(cons("cons_one"), cons("cons_two"))
        )
        val character = hero(ai = ai)
        val (afterFirst, first) = AiCoreEngine.surfaceDueConsequence(
            character, ai.scheduled, catalog, SeededRNG(5L)
        )
        assertNotNull(first)
        assertTrue(first!!.id.endsWith(":cons_one"))
        val (afterSecond, second) = AiCoreEngine.surfaceDueConsequence(
            afterFirst,
            afterFirst.expansion.ai.scheduled.filter { !it.fired },
            catalog, SeededRNG(5L)
        )
        assertNotNull(second)
        assertTrue(second!!.id.endsWith(":cons_two"))
        assertTrue(first.id != second.id)
        assertTrue(afterSecond.expansion.ai.scheduled.all { it.fired })
    }

    // ------------------------------------------------------------ B4 dead

    @Test
    fun `dead actor consequence is carried by kin, not the dead name`() {
        val relationships = listOf(
            rel("npc_dead", name = "DeadName", alive = false),
            rel("npc_kin", name = "KinName", type = RelationshipType.SPOUSE)
        )
        val ai = AiCoreState(scheduled = listOf(cons("cons_d", actorId = "npc_dead")))
        val (_, event) = AiCoreEngine.surfaceDueConsequence(
            hero(ai = ai, relationships = relationships),
            ai.scheduled, catalog, SeededRNG(5L)
        )
        assertNotNull(event)
        val text = event!!.titleEn + event.descriptionEn
        assertTrue(text.contains("KinName"))
        assertTrue(text.contains("kin of DeadName"))
        assertFalse(text.contains("DeadName ("))
    }

    @Test
    fun `kin of display names the kin, not the wronged dead`() {
        val relationships = listOf(
            rel("npc_dead", name = "DeadName", alive = false),
            rel("npc_friend", name = "FriendName")
        )
        val ai = AiCoreState(
            scheduled = listOf(cons("cons_k", actorId = "kin_of_npc_dead"))
        )
        val (_, event) = AiCoreEngine.surfaceDueConsequence(
            hero(ai = ai, relationships = relationships),
            ai.scheduled, catalog, SeededRNG(5L)
        )
        assertNotNull(event)
        val text = event!!.titleEn + event.descriptionEn
        assertTrue(text.contains("the kin of DeadName"))
        assertFalse(text.contains("DeadName ("))
    }

    @Test
    fun `dead actor with no kin or successor settles with chronicle`() {
        val relationships = listOf(
            rel("npc_dead", name = "DeadName", alive = false),
            rel("npc_friend", name = "FriendName")
        )
        val ai = AiCoreState(scheduled = listOf(cons("cons_d", actorId = "npc_dead")))
        val (after, event) = AiCoreEngine.surfaceDueConsequence(
            hero(ai = ai, relationships = relationships),
            ai.scheduled, catalog, SeededRNG(5L)
        )
        assertNull(event)
        assertTrue(after.expansion.ai.scheduled.single().fired)
        assertTrue(
            after.expansion.ai.chronicle.any { it.kind == "CONSEQUENCE_SETTLED" }
        )
    }

    @Test
    fun `unknown consequence kind settles explicitly and does not wedge`() {
        val ai = AiCoreState(
            scheduled = listOf(
                cons("cons_unknown", kind = "SOMETHING_FOREIGN"),
                cons("cons_known")
            )
        )
        val (after, event) = AiCoreEngine.surfaceDueConsequence(
            hero(ai = ai), ai.scheduled, catalog, SeededRNG(5L)
        )
        // The unknown kind settles; the known one still surfaces.
        assertNotNull(event)
        assertTrue(event!!.id.endsWith(":cons_known"))
        assertTrue(after.expansion.ai.scheduled.all { it.fired })
        assertTrue(
            after.expansion.ai.chronicle.any { it.kind == "CONSEQUENCE_SETTLED" }
        )
    }

    // ----------------------------------------------------------- B5 secret

    @Test
    fun `unwitnessed crime activity is secret and moves nothing public`() {
        val activity = ActivityInfo(
            id = "act_steal", category = "CRIME",
            nameEn = "Steal", nameAr = "سرقة", nameZh = "偷窃",
            descriptionEn = "d", descriptionAr = "d", descriptionZh = "d",
            minAge = 0, wealthCost = 0L, qiCost = 0, yearsCost = 0,
            cooldown = 0, qiDelta = 0, healthDelta = 0, smartsDelta = 0,
            looksDelta = 0, reputationDelta = 0, karmaDelta = -6,
            wealthDelta = 0L, charismaDelta = 0, comprehensionDelta = 0,
            cultivationProgressDelta = 0
        )
        val after = AiCoreEngine.recordActivityDeed(
            hero(relationships = emptyList()), activity, SeededRNG(4L)
        )
        val deed = after.expansion.ai.deeds.single()
        assertEquals(DeedKind.CRIME, deed.kind)
        assertEquals(
            ConsequenceLedgerEngine.VISIBILITY_SECRET, deed.visibility
        )
        assertTrue(after.expansion.ai.audienceReputation.isEmpty())
        assertTrue(after.expansion.ai.chronicle.isEmpty())
        assertTrue(
            after.expansion.ai.npcAgents.all { agent ->
                agent.memories.none { it.deedId == deed.id }
            }
        )
    }

    @Test
    fun `secret deed writes no memories or director relevance until leaked`() {
        val relationships = listOf(rel("npc_victim", name = "Victim"))
        val recorded = ConsequenceLedgerEngine.recordDeed(
            hero(relationships = relationships), DeedKind.MURDER,
            severity = 90, valence = -90, targetId = "npc_victim",
            witnessIds = emptyList(), rng = SeededRNG(11L)
        )
        val deed = recorded.deed!!
        assertEquals(
            ConsequenceLedgerEngine.VISIBILITY_SECRET, deed.visibility
        )
        assertTrue(recorded.chronicleEntries.isEmpty())
        var character = AiCoreEngine.writeDeedMemories(
            recorded.character, deed, SeededRNG(11L)
        )
        assertTrue(
            character.expansion.ai.npcAgents.all { agent ->
                agent.memories.none { it.deedId == deed.id }
            }
        )
        // Director relevance ignores the secret deed.
        val probe = pendingEvent("ai_vengeance_return:npc_victim:20")
            .copy(category = "COMBAT")
        val secretWeight = AiDirector.explainWeight(probe, character)
        assertFalse(secretWeight.reasons.any { it.startsWith("ledger deed") })

        // Tick until it leaks; then chronicle, audiences, and the
        // target memory all land.
        var leaked = false
        for (year in 1..300) {
            character = character.copy(currentAge = character.currentAge + 1)
            character = AiCoreEngine.tickYear(
                character, catalog, SeededRNG(11L)
            ).character
            val current = character.expansion.ai.deeds
                .firstOrNull { it.id == deed.id }
            if (current != null &&
                current.visibility != ConsequenceLedgerEngine.VISIBILITY_SECRET
            ) {
                leaked = true
                break
            }
        }
        assertTrue("secret deed should leak within 300 years", leaked)
        assertTrue(
            character.expansion.ai.chronicle.any { it.kind == "DEED_LEAKED" }
        )
        assertTrue(character.expansion.ai.audienceReputation.isNotEmpty())
        assertTrue(
            character.expansion.ai.npcAgents.any { agent ->
                agent.npcId == "npc_victim" &&
                    agent.memories.any { it.deedId == deed.id }
            }
        )
    }

    // ------------------------------------------------------------- highs

    @Test
    fun `prune scheduled never drops pending and new scheduling is refused`() {
        val pending = (1..AiTuning.MAX_SCHEDULED).map {
            cons("cons_pending_$it", actorId = "npc_$it", dueAge = 30 + it)
        }
        val fired = cons("cons_fired", dueAge = 10).copy(fired = true)
        val pruned = ConsequenceLedgerEngine.pruneScheduled(pending + fired)
        assertEquals(AiTuning.MAX_SCHEDULED, pruned.size)
        assertTrue(pruned.none { it.fired })
        assertEquals(
            pending.map { it.id }.toSet(), pruned.map { it.id }.toSet()
        )
        // Pending alone over the cap stays; nothing is evicted.
        val overCap = ConsequenceLedgerEngine.pruneScheduled(
            pending + cons("cons_extra", actorId = "npc_extra", dueAge = 99)
        )
        assertEquals(AiTuning.MAX_SCHEDULED + 1, overCap.size)

        // A new deed at the cap: proposed consequence refused + reported.
        val recorded = ConsequenceLedgerEngine.recordDeed(
            hero(ai = AiCoreState(scheduled = pending)),
            DeedKind.RESCUE, severity = 80, valence = 80,
            targetId = "npc_saved", witnessIds = listOf("npc_1"),
            rng = SeededRNG(7L)
        )
        assertTrue(recorded.newlyScheduled.isEmpty())
        assertEquals(1, recorded.refusedScheduled.size)
        assertEquals(
            pending.map { it.id }.toSet(),
            recorded.character.expansion.ai.scheduled.map { it.id }.toSet()
        )
        assertTrue(
            recorded.chronicleEntries.any { it.kind == "CONSEQUENCE_MERGED" }
        )
    }

    @Test
    fun `roster protects salient memory agents and force includes witnesses`() {
        val loud = (1..50).map {
            rel(
                "npc_loud_$it", meter = 90,
                type = RelationshipType.ACQUAINTANCE
            )
        }
        val quiet = rel(
            "npc_quiet", meter = 0, type = RelationshipType.ACQUAINTANCE,
            lastInteractionAge = 0
        )
        val grave = AgentMemory(
            deedId = "deed_grave", kind = DeedKind.BETRAYAL,
            valence = -90, salience = 90, age = 18, subjectId = "player"
        )
        val engine = NpcAgentEngine()
        val protected = engine.materialize(
            hero(
                relationships = loud + quiet,
                ai = AiCoreState(
                    npcAgents = listOf(
                        NpcAgentState(npcId = "npc_quiet", memories = listOf(grave))
                    )
                )
            ),
            SeededRNG(1L)
        )
        assertEquals(
            AiTuning.MAX_NPC_AGENTS, protected.expansion.ai.npcAgents.size
        )
        assertTrue(
            protected.expansion.ai.npcAgents.any { it.npcId == "npc_quiet" }
        )

        val forced = engine.materialize(
            hero(relationships = loud + quiet), SeededRNG(1L),
            forceIncludeIds = setOf("npc_quiet")
        )
        assertTrue(
            forced.expansion.ai.npcAgents.any { it.npcId == "npc_quiet" }
        )
    }

    @Test
    fun `sanitizer preserves sect state on partial catalog`() {
        val ai = AiCoreState(
            sectAgents = listOf(SectAgentState(sectId = "sect_unseen")),
            diplomacy = mapOf("sect_a|sect_unseen" to -40)
        )
        val after = AiSanitizer.sanitize(hero(ai = ai), catalog)
        assertEquals(
            listOf("sect_unseen"),
            after.expansion.ai.sectAgents.map { it.sectId }
        )
        assertEquals(
            mapOf("sect_a|sect_unseen" to -40), after.expansion.ai.diplomacy
        )
    }

    @Test
    fun `dead npc grave grudge transfers to kin agent or leaves tombstone`() {
        val grave = AgentMemory(
            deedId = "deed_grave", kind = DeedKind.MURDER,
            valence = -90, salience = 90, age = 18, subjectId = "player"
        )
        val deadAgent = NpcAgentState(
            npcId = "npc_dead", memories = listOf(grave)
        )
        // With a living kin agent: the grudge transfers.
        val withKin = hero(
            relationships = listOf(
                rel("npc_dead", alive = false),
                rel("npc_kin", type = RelationshipType.SPOUSE)
            ),
            ai = AiCoreState(
                npcAgents = listOf(deadAgent, NpcAgentState(npcId = "npc_kin"))
            )
        )
        val transferred = AiSanitizer.sanitize(withKin, catalog)
        assertEquals(
            listOf("npc_kin"),
            transferred.expansion.ai.npcAgents.map { it.npcId }
        )
        assertTrue(
            transferred.expansion.ai.npcAgents.single().memories
                .any { it.deedId == "deed_grave" }
        )
        // Without kin: a chronicle tombstone, idempotent.
        val noKin = hero(
            relationships = listOf(
                rel("npc_dead", name = "DeadName", alive = false),
                rel("npc_friend")
            ),
            ai = AiCoreState(npcAgents = listOf(deadAgent))
        )
        val once = AiSanitizer.sanitize(noKin, catalog)
        val twice = AiSanitizer.sanitize(once, catalog)
        assertTrue(once.expansion.ai.npcAgents.isEmpty())
        assertEquals(
            1,
            once.expansion.ai.chronicle
                .count { it.kind == "NPC_GRUDGE_TOMBSTONE" }
        )
        assertEquals(once.expansion.ai, twice.expansion.ai)
    }

    @Test
    fun `death rollback un-fires consequence and un-records director beat`() {
        val ai = AiCoreState(scheduled = listOf(cons("cons_one")))
        val character = hero(ai = ai)
        val (after, event) = AiCoreEngine.surfaceDueConsequence(
            character, ai.scheduled, catalog, SeededRNG(5L)
        )
        assertNotNull(event)
        assertTrue(after.expansion.ai.scheduled.single().fired)
        val rolled = AiCoreEngine.rollbackGateStamps(
            character.expansion.ai, after
        )
        assertFalse(rolled.expansion.ai.scheduled.single().fired)
        assertEquals(
            character.expansion.ai.director, rolled.expansion.ai.director
        )
        assertEquals(
            character.expansion.ai.templateLastFiredAge,
            rolled.expansion.ai.templateLastFiredAge
        )
        assertEquals(
            character.expansion.ai.chronicle, rolled.expansion.ai.chronicle
        )
    }

    @Test
    fun `sect chronicle appends importance first and caps per year`() {
        val graveChronicle = (1..AiTuning.MAX_CHRONICLE).map { i ->
            ChronicleEntry(
                age = i, kind = "DEED", deedId = "deed_$i",
                textEn = "grave $i", textAr = "خطير $i", textZh = "重$i",
                importance = 3
            )
        }
        val ai = AiCoreState(
            diplomacy = mapOf("sect_a|sect_b" to -80),
            chronicle = graveChronicle
        )
        val result = SectAgentEngine().tickYear(
            hero(ai = ai), catalog, SeededRNG(5L)
        )
        assertTrue(
            result.effects.chronicle.size <=
                SectAgentEngine.MAX_CHRONICLE_PER_YEAR
        )
        assertTrue(
            result.effects.chronicle.all {
                it.importance >= AiTuning.SALIENT_CHRONICLE_IMPORTANCE
            }
        )
        val chronicle = result.character.expansion.ai.chronicle
        assertTrue(chronicle.size <= AiTuning.MAX_CHRONICLE)
        // Grave lines are not evicted by sect trivia.
        assertTrue(chronicle.count { it.importance == 3 } >= 79)
    }

    @Test
    fun `audience decay projection moves only the ai share`() {
        val ai = AiCoreState(
            audienceReputation = mapOf(Audience.LOCAL_CITY.name to 2)
        )
        val base = hero(ai = ai)
        val character = base.copy(
            expansion = base.expansion.copy(
                factionReputation = FactionReputation(local = 2)
            )
        )
        val tick = ConsequenceLedgerEngine.tickYear(character, SeededRNG(3L))
        assertTrue(tick.character.expansion.ai.audienceReputation.isEmpty())
        assertEquals(0, tick.character.expansion.factionReputation.local)
    }

    @Test
    fun `heir grave secret deed is settled history only`() {
        val parent = AiCoreState(
            deeds = listOf(
                DeedRecord(
                    id = "deed_secret_grave", kind = DeedKind.MURDER,
                    age = 40, severity = 90, valence = -90,
                    visibility = ConsequenceLedgerEngine.VISIBILITY_SECRET
                ),
                DeedRecord(
                    id = "deed_minor", kind = DeedKind.HELP,
                    age = 41, severity = 49, valence = 50
                )
            ),
            audienceReputation = mapOf(Audience.JIANGHU.name to 41),
            lastTickAge = 60
        )
        val heir = AiCoreEngine.heirAi(parent, heirStartAge = 14)
        assertEquals(listOf("deed_secret_grave"), heir.deeds.map { it.id })
        val deed = heir.deeds.single()
        assertTrue(deed.settled)
        assertEquals(Audience.entries.map { it.name }, deed.audiences)
        assertEquals(20, heir.audienceReputation[Audience.JIANGHU.name])
        assertTrue(heir.scheduled.isEmpty())
    }
}
