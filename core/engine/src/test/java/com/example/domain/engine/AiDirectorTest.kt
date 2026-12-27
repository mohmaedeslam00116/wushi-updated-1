package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.DirectorState
import com.example.data.model.EventConditions
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.NpcAgentState
import com.example.data.model.ScheduledConsequence
import com.example.data.story.AiBeatTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDirectorTest {

    private fun hero(
        age: Int = 30,
        ai: AiCoreState = AiCoreState(),
        sectId: String? = null,
        bounty: Long = 0L,
        flags: Set<String> = emptySet()
    ): Character = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L,
        sectId = sectId, bounty = bounty, flags = flags
    ).let { it.copy(expansion = it.expansion.copy(ai = ai)) }

    private fun event(
        id: String = "ai_vengeance_return:npc_1:30",
        category: String = "COMBAT",
        conditions: EventConditions = EventConditions()
    ) = GameEvent(
        id = id, category = category,
        titleEn = "T", titleAr = "ت", titleZh = "题",
        descriptionEn = "D", descriptionAr = "د", descriptionZh = "述",
        minAge = 0, maxAge = 300, conditions = conditions
    )

    private fun aiWith(director: DirectorState) = AiCoreState(director = director)

    // ------------------------------------------------------------ tension

    @Test
    fun `war bounty hostile agents and due consequences raise tension`() {
        val ai = AiCoreState(
            director = DirectorState(tension = 30),
            diplomacy = mapOf("sect_a|sect_b" to -80, "sect_a|sect_c" to -90),
            npcAgents = listOf(
                NpcAgentState(
                    npcId = "npc_1",
                    memories = listOf(
                        AgentMemory(kind = DeedKind.MURDER, valence = -80, salience = 80, age = 25, subjectId = "player")
                    )
                ),
                NpcAgentState(
                    npcId = "npc_2",
                    goals = listOf(AgentGoal(kind = AgentGoalKind.SEEK_REVENGE, targetId = "player", createdAge = 28))
                )
            ),
            scheduled = listOf(
                ScheduledConsequence(id = "s1", kind = "vengeance_return", actorId = "npc_1", dueAge = 30, createdAge = 27)
            )
        )
        val update = AiDirector.updateTension(hero(ai = ai, bounty = 500L))
        // war 2x8=16 (capped), bounty 500 -> 8, hostile 2x3=6, due 1x4=4
        assertEquals(30 + 16 + 8 + 6 + 4, update.state.tension)
        assertEquals(34, update.delta)
        assertTrue(update.reasons.any { it.contains("sect war") })
        assertTrue(update.reasons.any { it.contains("bounty") })
        assertTrue(update.reasons.any { it.contains("hostile agents") })
        assertTrue(update.reasons.any { it.contains("due consequences") })
    }

    @Test
    fun `quiet year decays tension toward resting and counts quiet years`() {
        val ai = aiWith(DirectorState(tension = 80, quietYears = 1, lastEmergentAge = 25))
        val update = AiDirector.updateTension(hero(ai = ai))
        assertEquals(80 - AiTuning.TENSION_QUIET_DECAY_PER_YEAR, update.state.tension)
        assertEquals(2, update.state.quietYears)
        assertTrue(update.reasons.any { it.contains("quiet year decay") })
    }

    @Test
    fun `crisis raises and relief drops tension`() {
        val base = aiWith(DirectorState(tension = 50))
        val crisis = AiDirector.updateTension(hero(ai = base), crisisFired = true)
        assertEquals(50 + AiTuning.TENSION_CRISIS_GAIN, crisis.state.tension)
        assertEquals(30, crisis.state.lastCrisisAge)
        val relief = AiDirector.updateTension(hero(ai = base), reliefFired = true)
        assertEquals(50 - AiTuning.TENSION_RELIEF_DROP, relief.state.tension)
        assertEquals(30, relief.state.lastReliefAge)
    }

    @Test
    fun `post crisis years shed tension and open the relief window`() {
        val ai = aiWith(
            DirectorState(tension = 70, lastEmergentAge = 28, lastCrisisAge = 28, lastReliefAge = -100)
        )
        val update = AiDirector.updateTension(hero(age = 30, ai = ai))
        assertTrue(update.reasons.any { it.contains("relief window") })
        assertTrue(update.state.tension < 70)
        assertTrue(AiDirector.isReliefWindow(ai.director, 30))
        assertFalse(AiDirector.isReliefWindow(ai.director, 29))
        val gate = AiDirector.emergentGate(hero(age = 30, ai = ai), tone = AiBeatTone.RELIEF)
        assertTrue(gate.allowed)
        assertTrue(gate.reliefWindow)
    }

    @Test
    fun `long calm escalates tension and forces the gate`() {
        val ai = aiWith(DirectorState(tension = 10, quietYears = 3, lastEmergentAge = 25))
        val update = AiDirector.updateTension(hero(ai = ai))
        assertEquals(4, update.state.quietYears)
        assertTrue(update.reasons.any { it.contains("calm escalation") })
        assertTrue(update.state.tension > 10)

        val calm = aiWith(DirectorState(tension = 10, quietYears = 4, lastEmergentAge = 25))
        val gate = AiDirector.emergentGate(hero(ai = calm))
        assertTrue(gate.allowed)
        assertTrue(gate.forced)
        assertTrue(gate.escalation)
    }

    // --------------------------------------------------------------- gate

    @Test
    fun `emergent cooldown blocks for two years`() {
        val ai = aiWith(DirectorState(tension = 60, lastEmergentAge = 29))
        assertFalse(AiDirector.emergentGate(hero(age = 30, ai = ai)).allowed)
        assertTrue(AiDirector.emergentGate(hero(age = 31, ai = ai)).allowed)
    }

    @Test
    fun `major gap parameter blocks and releases`() {
        val ai = aiWith(DirectorState(tension = 60, lastEmergentAge = 20))
        val blocked = AiDirector.emergentGate(
            hero(age = 30, ai = ai), majorGapYears = 3, lastMajorEventAge = 28
        )
        assertFalse(blocked.allowed)
        assertTrue(blocked.reasons.any { it.contains("major-event gap") })
        val allowed = AiDirector.emergentGate(
            hero(age = 30, ai = ai), majorGapYears = 2, lastMajorEventAge = 28
        )
        assertTrue(allowed.allowed)
    }

    @Test
    fun `quiet band blocks until quiet years build`() {
        val fresh = aiWith(DirectorState(tension = 10, quietYears = 0, lastEmergentAge = 20))
        assertFalse(AiDirector.emergentGate(hero(ai = fresh)).allowed)
        val built = aiWith(DirectorState(tension = 10, quietYears = 2, lastEmergentAge = 20))
        assertTrue(AiDirector.emergentGate(hero(ai = built)).allowed)
        val rising = aiWith(DirectorState(tension = 40, quietYears = 0, lastEmergentAge = 20))
        assertTrue(AiDirector.emergentGate(hero(ai = rising)).allowed)
    }

    @Test
    fun `crisis tone respects its own cooldown`() {
        val ai = aiWith(DirectorState(tension = 90, lastEmergentAge = 20, lastCrisisAge = 28))
        assertFalse(
            AiDirector.emergentGate(hero(age = 30, ai = ai), tone = AiBeatTone.CRISIS).allowed
        )
        assertTrue(
            AiDirector.emergentGate(hero(age = 33, ai = ai), tone = AiBeatTone.CRISIS).allowed
        )
    }

    // ------------------------------------------------------------- weight

    @Test
    fun `weight is clamped at both ends with reasons`() {
        val hot = AiCoreState(
            director = DirectorState(tension = 90),
            diplomacy = mapOf("sect_a|sect_b" to -90),
            deeds = listOf(
                DeedRecord(id = "d1", kind = DeedKind.MURDER, age = 28, severity = 100, valence = -90, spread = 100)
            ),
            scheduled = listOf(
                ScheduledConsequence(id = "s1", kind = "vengeance_return", actorId = "npc_1", dueAge = 30, createdAge = 27)
            )
        )
        val maxed = AiDirector.explainWeight(
            event(conditions = EventConditions(requiredSect = "sect_a", requiredFlag = "blood_debt")),
            hero(ai = hot, sectId = "sect_a", flags = setOf("blood_debt"))
        )
        assertEquals(AiDirector.WEIGHT_MAX, maxed.weight, 0.0)
        assertTrue(maxed.reasons.any { it.contains("clamped") })
        assertTrue(maxed.reasons.any { it.contains("ledger deed") })

        val cold = aiWith(
            DirectorState(tension = 5, categoryLastFiredAge = mapOf("COMBAT" to 30))
        )
        val floored = AiDirector.explainWeight(
            event(conditions = EventConditions(requiredSect = "sect_other")),
            hero(ai = cold, sectId = "sect_a")
        )
        assertEquals(AiDirector.WEIGHT_MIN, floored.weight, 0.0)
        assertTrue(floored.reasons.isNotEmpty())
    }

    @Test
    fun `category novelty ledger relevance and sect context move the weight`() {
        val plain = hero(ai = aiWith(DirectorState(tension = 60)))
        val novel = AiDirector.weightFor(event(), plain)
        val recent = hero(
            ai = aiWith(DirectorState(tension = 60, categoryLastFiredAge = mapOf("COMBAT" to 29)))
        )
        assertTrue(novel > AiDirector.weightFor(event(), recent))

        val withDeed = hero(
            ai = AiCoreState(
                director = DirectorState(tension = 60),
                deeds = listOf(
                    DeedRecord(id = "d1", kind = DeedKind.BETRAYAL, age = 27, severity = 80, valence = -70, spread = 60)
                )
            )
        )
        assertTrue(AiDirector.weightFor(event(), withDeed) > novel)

        val sectEvent = event(
            id = "ai_sect_sanction:sect_a:30", category = "POLITICS",
            conditions = EventConditions(requiredSect = "sect_a")
        )
        val member = hero(ai = aiWith(DirectorState(tension = 60)), sectId = "sect_a")
        val outsider = hero(ai = aiWith(DirectorState(tension = 60)), sectId = "sect_b")
        assertTrue(
            AiDirector.weightFor(sectEvent, member) > AiDirector.weightFor(sectEvent, outsider)
        )
    }

    @Test
    fun `tension fit prefers relief when quiet and crisis when hot`() {
        val relief = event(id = "ai_debt_repaid:npc_1:30", category = "WEALTH")
        val crisis = event()
        val quiet = hero(ai = aiWith(DirectorState(tension = 10)))
        val hot = hero(ai = aiWith(DirectorState(tension = 90)))
        assertTrue(AiDirector.weightFor(relief, quiet) > AiDirector.weightFor(relief, hot))
        assertTrue(AiDirector.weightFor(crisis, hot) > AiDirector.weightFor(crisis, quiet))
    }

    @Test
    fun `weightFor matches explainWeight and stays in bounds`() {
        for (tension in listOf(0, 24, 25, 50, 75, 100)) {
            val character = hero(ai = aiWith(DirectorState(tension = tension)))
            val decision = AiDirector.explainWeight(event(), character)
            assertEquals(decision.weight, AiDirector.weightFor(event(), character), 0.0)
            assertTrue(decision.weight in AiDirector.WEIGHT_MIN..AiDirector.WEIGHT_MAX)
            assertTrue(decision.reasons.size >= 2)
        }
    }

    // ------------------------------------------------------------- record

    @Test
    fun `recordEmergent stamps category quiet years and crisis`() {
        val before = DirectorState(
            tension = 60, quietYears = 3,
            categoryLastFiredAge = mapOf("SOCIAL" to 20)
        )
        val after = AiDirector.recordEmergent(before, "COMBAT", 30, AiBeatTone.CRISIS)
        assertEquals(30, after.lastEmergentAge)
        assertEquals(30, after.categoryLastFiredAge["COMBAT"])
        assertEquals(20, after.categoryLastFiredAge["SOCIAL"])
        assertEquals(0, after.quietYears)
        assertEquals(30, after.lastCrisisAge)
        assertEquals(60 + AiTuning.TENSION_CRISIS_GAIN, after.tension)
        assertFalse(AiDirector.categoryReady(after, "COMBAT", 32))
        assertTrue(AiDirector.categoryReady(after, "COMBAT", 33))
    }

    @Test
    fun `recordEmergent on ai state stamps template cooldown of six years`() {
        val after = AiDirector.recordEmergent(AiCoreState(), event(), 30)
        assertEquals(30, after.templateLastFiredAge["vengeance_return"])
        assertEquals(30, after.director.categoryLastFiredAge["COMBAT"])
        assertFalse(AiDirector.templateReady(after, "vengeance_return", 35))
        assertTrue(AiDirector.templateReady(after, "vengeance_return", 36))
        assertTrue(AiDirector.templateReady(after, "debt_repaid", 30))
    }
}
