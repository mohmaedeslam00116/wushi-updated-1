package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.AutonomousRival
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.Gender
import com.example.data.model.NpcActionKind
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.example.data.model.WorldSimulationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcAgentEngineTest {

    private val engine = NpcAgentEngine()

    private fun rel(
        id: String,
        meter: Int = 0,
        type: RelationshipType = RelationshipType.FRIEND,
        alive: Boolean = true,
        goal: String = "cultivation",
        traits: List<Trait> = emptyList(),
        lastInteractionAge: Int = 20,
        age: Int = 30
    ) = NpcRelationship(
        npcId = id, name = "NPC $id", gender = Gender.MALE, age = age,
        type = type, meter = meter, isAlive = alive,
        lastInteractionAge = lastInteractionAge, goal = goal, traits = traits
    )

    private fun rival(id: String = "r1", powerScore: Int = 40, grudge: Int = 0) =
        AutonomousRival(
            id = id, name = "Rival $id", age = 22,
            backgroundLabelAr = "خلفية", backgroundLabelEn = "Background",
            archetype = "TALENTED_RASH",
            goalAr = "هدف", goalEn = "Goal",
            weaknessAr = "ضعف", weaknessEn = "Weakness",
            powerScore = powerScore, grudgeLevel = grudge
        )

    private fun hero(
        age: Int = 20,
        relationships: List<NpcRelationship> = emptyList(),
        rivals: List<AutonomousRival> = emptyList(),
        ai: AiCoreState = AiCoreState(),
        wealth: Long = 500L
    ): Character {
        val base = Character(
            id = "test", name = "بطل الاختبار", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, seed = 42L,
            stats = Stats(reputation = 40, wealth = wealth),
            relationships = relationships
        )
        return base.copy(
            expansion = base.expansion.copy(
                worldState = WorldSimulationState(rivals = rivals),
                ai = ai
            )
        )
    }

    private fun graveGrudge() = AgentMemory(
        deedId = "deed_1", kind = DeedKind.BETRAYAL,
        valence = -90, salience = 90, age = 18, subjectId = "player"
    )

    @Test
    fun `materialize caps roster at forty by salience`() {
        val rels = (1..60).map { i ->
            rel("npc_$i", meter = if (i <= 5) 95 else 0, type = RelationshipType.ACQUAINTANCE,
                lastInteractionAge = 0)
        } + rel("spouse", meter = 100, type = RelationshipType.SPOUSE)
        val character = engine.materialize(hero(relationships = rels), SeededRNG(1L))
        val agents = character.expansion.ai.npcAgents
        assertEquals(AiTuning.MAX_NPC_AGENTS, agents.size)
        assertTrue(agents.any { it.npcId == "spouse" })
        assertTrue(agents.any { it.npcId == "npc_1" })
        // Roster is stored sorted by id for deterministic iteration.
        assertEquals(agents.map { it.npcId }.sorted(), agents.map { it.npcId })
    }

    @Test
    fun `dead npcs never materialize and their agents retire`() {
        val dead = rel("dead_one", meter = 90, alive = false)
        val alive = rel("alive_one", meter = 10)
        val staleAgent = NpcAgentState(npcId = "dead_one")
        val character = hero(
            relationships = listOf(dead, alive),
            ai = AiCoreState(npcAgents = listOf(staleAgent))
        )
        val after = engine.materialize(character, SeededRNG(1L))
        assertEquals(listOf("alive_one"), after.expansion.ai.npcAgents.map { it.npcId })
    }

    @Test
    fun `rivals materialize under rival prefixed ids with full personality`() {
        val character = engine.materialize(
            hero(rivals = listOf(rival("r9"))), SeededRNG(1L)
        )
        val agent = character.expansion.ai.npcAgents.single()
        assertEquals("rival:r9", agent.npcId)
        assertEquals(
            PersonalityAxis.entries.map { it.name }.toSet(),
            agent.personality.keys
        )
        assertTrue(agent.personality.values.all { it in 0..100 })
        assertTrue(agent.goals.isNotEmpty())
    }

    @Test
    fun `personality derivation is deterministic and trait driven`() {
        val kind = rel("kind", meter = 20, traits = listOf(Trait.COMPASSIONATE))
        val sly = rel("sly", meter = 20, traits = listOf(Trait.CUNNING))
        val kindAxes = engine.personalityFor(kind, SeededRNG(9L))
        assertEquals(kindAxes, engine.personalityFor(kind, SeededRNG(9L)))
        val slyAxes = engine.personalityFor(sly, SeededRNG(9L))
        assertTrue(
            kindAxes.getValue(PersonalityAxis.COMPASSION.name) >
                slyAxes.getValue(PersonalityAxis.COMPASSION.name)
        )
        assertTrue(
            slyAxes.getValue(PersonalityAxis.CUNNING.name) >
                kindAxes.getValue(PersonalityAxis.CUNNING.name)
        )
        // A hostile enemy reads more vengeful than a devoted spouse.
        val enemy = rel("foe", meter = -90, type = RelationshipType.ENEMY, goal = "REVENGE")
        val spouse = rel("wife", meter = 95, type = RelationshipType.SPOUSE)
        assertTrue(
            engine.personalityFor(enemy, SeededRNG(9L))
                .getValue(PersonalityAxis.VENGEANCE.name) >
                engine.personalityFor(spouse, SeededRNG(9L))
                    .getValue(PersonalityAxis.VENGEANCE.name)
        )
    }

    @Test
    fun `existing agent personality and memories survive rematerialize`() {
        val stored = NpcAgentState(
            npcId = "friend",
            personality = mapOf(PersonalityAxis.GREED.name to 99),
            memories = listOf(graveGrudge())
        )
        val character = hero(
            relationships = listOf(rel("friend", meter = 30)),
            ai = AiCoreState(npcAgents = listOf(stored))
        )
        val after = engine.materialize(character, SeededRNG(2L))
        val agent = after.expansion.ai.npcAgents.single()
        assertEquals(99, agent.personality.getValue(PersonalityAxis.GREED.name))
        assertEquals(listOf(graveGrudge()), agent.memories)
    }

    @Test
    fun `memory decay is grave aware and forgets the faint`() {
        val ordinary = AgentMemory(
            deedId = "a", kind = DeedKind.HELP, valence = 50, salience = 50, age = 18
        )
        val grave = graveGrudge().copy(salience = 50)
        val faint = AgentMemory(
            deedId = "b", kind = DeedKind.NEUTRAL, valence = 5, salience = 8, age = 18
        )
        val decayed = engine.decayMemories(listOf(ordinary, grave, faint))
        val byId = decayed.associateBy { it.deedId }
        assertEquals(
            50 - AiTuning.MEMORY_SALIENCE_DECAY_PER_YEAR,
            byId.getValue("a").salience
        )
        assertEquals(
            50 - AiTuning.MEMORY_VALENCE_DECAY_PER_YEAR,
            byId.getValue("a").valence
        )
        // Grave memories fade and cool more slowly.
        assertEquals(
            50 - AiTuning.MEMORY_GRAVE_DECAY_PER_YEAR,
            byId.getValue("deed_1").salience
        )
        assertTrue(byId.getValue("deed_1").valence > -90)
        assertTrue(byId.getValue("deed_1").valence < -85)
        // Faint memory drops under the forget threshold.
        assertFalse(byId.containsKey("b"))

        val many = (1..20).map { i ->
            AgentMemory(deedId = "m$i", valence = 10, salience = 50 + i, age = 18)
        }
        assertEquals(
            AiTuning.MAX_MEMORIES_PER_AGENT,
            engine.decayMemories(many).size
        )
    }

    @Test
    fun `tick is deterministic and fork only`() {
        val character = hero(
            relationships = listOf(
                rel("a", meter = -70, type = RelationshipType.ENEMY, goal = "REVENGE"),
                rel("b", meter = 80, type = RelationshipType.FRIEND),
                rel("c", meter = 10, goal = "WEALTH", traits = listOf(Trait.CUNNING))
            ),
            rivals = listOf(rival())
        )
        val parent = SeededRNG(123L)
        val (afterA, effectsA) = engine.tickYear(character, parent)
        val (afterB, effectsB) = engine.tickYear(character, SeededRNG(123L))
        assertEquals(afterA, afterB)
        assertEquals(effectsA, effectsB)
        // The parent stream was only forked, never consumed.
        assertEquals(
            SeededRNG(123L).nextInt(0..1_000_000),
            parent.nextInt(0..1_000_000)
        )
        assertEquals(4, effectsA.actions.size)
    }

    @Test
    fun `salient beats gossip and deltas stay within yearly bounds`() {
        val enemies = (1..10).map { i ->
            rel("foe_$i", meter = -90, type = RelationshipType.ENEMY, goal = "REVENGE")
        }
        val agents = enemies.map { enemy ->
            NpcAgentState(
                npcId = enemy.npcId,
                personality = PersonalityAxis.entries.associate { axis ->
                    axis.name to when (axis) {
                        PersonalityAxis.VENGEANCE -> 95
                        PersonalityAxis.CUNNING -> 85
                        PersonalityAxis.PRIDE -> 80
                        else -> 40
                    }
                },
                goals = listOf(
                    AgentGoal(kind = AgentGoalKind.SEEK_REVENGE, targetId = "player")
                ),
                memories = listOf(graveGrudge())
            )
        }
        val character = hero(
            relationships = enemies,
            ai = AiCoreState(npcAgents = agents)
        )
        val (after, effects) = engine.tickYear(character, SeededRNG(4L))
        assertTrue(effects.salientBeats.size <= AiTuning.SALIENT_NPC_BEATS_PER_YEAR)
        assertTrue(effects.chronicle.size <= AiTuning.SALIENT_NPC_BEATS_PER_YEAR)
        assertTrue(effects.gossipSeeds.size <= NpcAgentEngine.MAX_GOSSIP_SEEDS_PER_YEAR)
        assertTrue(
            effects.wealthDelta in
                -NpcAgentEngine.MAX_WEALTH_DELTA_PER_YEAR..NpcAgentEngine.MAX_WEALTH_DELTA_PER_YEAR
        )
        assertTrue(
            effects.dangerDelta in
                -NpcAgentEngine.MAX_DANGER_DELTA_PER_YEAR..NpcAgentEngine.MAX_DANGER_DELTA_PER_YEAR
        )
        // Meter deltas were applied directly to the returned character.
        for ((npcId, delta) in effects.meterDeltas) {
            val before = enemies.first { it.npcId == npcId }.meter
            val now = after.relationships.first { it.npcId == npcId }.meter
            assertEquals((before + delta).coerceIn(-100, 100), now)
        }
        // Chronicle beats are stored, trilingual, and free of banned terms.
        assertEquals(effects.chronicle, after.expansion.ai.chronicle)
        for (beat in effects.chronicle) {
            assertTrue(beat.textEn.isNotBlank())
            assertTrue(beat.textAr.isNotBlank())
            assertTrue(beat.textZh.isNotBlank())
            assertFalse(beat.textEn.lowercase().contains("god"))
            assertFalse(beat.textZh.contains("神"))
        }
    }

    @Test
    fun `ai tick does not grow rival powerScore, world sim owns it`() {
        val character = hero(rivals = listOf(rival(powerScore = 40)))
        val (after, effects) = engine.tickYear(character, SeededRNG(6L))
        val grown = after.expansion.worldState.rivals.single()
        // Single owner: WorldSimulationEngine grows powerScore; the AI
        // tick only moves momentum/relation/grudge/silver.
        assertEquals(40, grown.powerScore)
        assertTrue(effects.actions.containsKey("rival:r1"))
        val agent = after.expansion.ai.npcAgents.single()
        assertTrue(agent.powerMomentum in -100..100)
        assertTrue(agent.lastAction.isNotEmpty())
    }

    @Test
    fun `preparing agent telegraphs revenge intent while it cools down`() {
        val schemer = rel("schemer", meter = -85, type = RelationshipType.ENEMY, goal = "REVENGE")
        val agent = NpcAgentState(
            npcId = "schemer",
            personality = PersonalityAxis.entries.associate { axis ->
                axis.name to when (axis) {
                    PersonalityAxis.VENGEANCE -> 95
                    PersonalityAxis.CUNNING -> 85
                    PersonalityAxis.PRIDE -> 80
                    PersonalityAxis.COMPASSION -> 5
                    else -> 50
                }
            },
            goals = listOf(
                AgentGoal(
                    kind = AgentGoalKind.SEEK_REVENGE, targetId = "player", progress = 50
                )
            ),
            memories = listOf(graveGrudge()),
            actionCooldowns = mapOf(
                NpcActionKind.REVENGE.name to 23,
                NpcActionKind.HARM_PLAYER.name to 23
            )
        )
        val character = hero(
            relationships = listOf(schemer),
            ai = AiCoreState(npcAgents = listOf(agent))
        )
        val (after, effects) = engine.tickYear(character, SeededRNG(8L))
        assertEquals(NpcActionKind.SCHEME, effects.actions["schemer"])
        val updated = after.expansion.ai.npcAgents.single()
        assertEquals(NpcActionKind.REVENGE.name, updated.intent)
        assertEquals(20, updated.intentSinceAge)
    }

    @Test
    fun `completed and lapsed goals are replaced`() {
        val benefactor = rel("benefactor", meter = 85)
        val warm = AgentMemory(
            deedId = "deed_2", kind = DeedKind.RESCUE,
            valence = 85, salience = 80, age = 18, subjectId = "player"
        )
        val agent = NpcAgentState(
            npcId = "benefactor",
            personality = PersonalityAxis.entries.associate { axis ->
                axis.name to when (axis) {
                    PersonalityAxis.LOYALTY -> 95
                    PersonalityAxis.COMPASSION -> 95
                    PersonalityAxis.GREED -> 5
                    PersonalityAxis.VENGEANCE -> 5
                    else -> 50
                }
            },
            goals = listOf(
                AgentGoal(kind = AgentGoalKind.REPAY_DEBT, targetId = "player", progress = 90),
                AgentGoal(kind = AgentGoalKind.JOIN_SECT, createdAge = 10, deadlineAge = 20)
            ),
            memories = listOf(warm)
        )
        val character = hero(
            relationships = listOf(benefactor),
            ai = AiCoreState(npcAgents = listOf(agent))
        )
        val (after, _) = engine.tickYear(character, SeededRNG(3L))
        val goals = after.expansion.ai.npcAgents.single().goals
        assertTrue(goals.isNotEmpty())
        assertTrue(goals.size <= AiTuning.MAX_GOALS_PER_AGENT)
        assertFalse(goals.any { it.kind == AgentGoalKind.REPAY_DEBT })
        assertFalse(goals.any { it.kind == AgentGoalKind.JOIN_SECT })
    }

    @Test
    fun `dormant agent skips the year while memories decay`() {
        val agent = NpcAgentState(
            npcId = "away",
            memories = listOf(graveGrudge()),
            dormantYears = 2
        )
        val character = hero(
            relationships = listOf(rel("away", meter = 20)),
            ai = AiCoreState(npcAgents = listOf(agent))
        )
        val (after, effects) = engine.tickYear(character, SeededRNG(5L))
        assertFalse(effects.actions.containsKey("away"))
        val updated = after.expansion.ai.npcAgents.single()
        assertEquals(1, updated.dormantYears)
        assertEquals(
            90 - AiTuning.MEMORY_GRAVE_DECAY_PER_YEAR,
            updated.memories.single().salience
        )
    }

    @Test
    fun `childhood materializes but does not tick and dead player is untouched`() {
        val child = hero(age = 4, relationships = listOf(rel("mother", meter = 90,
            type = RelationshipType.PARENT, lastInteractionAge = 4)))
        val (afterChild, childEffects) = engine.tickYear(child, SeededRNG(1L))
        assertEquals(1, afterChild.expansion.ai.npcAgents.size)
        assertTrue(childEffects.actions.isEmpty())

        val dead = hero(relationships = listOf(rel("a"))).copy(isAlive = false)
        val (afterDead, deadEffects) = engine.tickYear(dead, SeededRNG(1L))
        assertEquals(dead, afterDead)
        assertTrue(deadEffects.actions.isEmpty())
        assertTrue(deadEffects.chronicle.isEmpty())
    }

    @Test
    fun `wealth gifts are bounded and applied exactly once`() {
        val friends = (1..12).map { i -> rel("pal_$i", meter = 90) }
        val agents = friends.map { friend ->
            NpcAgentState(
                npcId = friend.npcId,
                personality = PersonalityAxis.entries.associate { axis ->
                    axis.name to when (axis) {
                        PersonalityAxis.COMPASSION -> 95
                        PersonalityAxis.LOYALTY -> 95
                        PersonalityAxis.GREED -> 0
                        else -> 40
                    }
                },
                goals = listOf(
                    AgentGoal(kind = AgentGoalKind.PROTECT_PLAYER, targetId = "player")
                ),
                memories = listOf(
                    AgentMemory(
                        deedId = "deed_${friend.npcId}", kind = DeedKind.RESCUE,
                        valence = 80, salience = 80, age = 18, subjectId = "player"
                    )
                )
            )
        }
        val character = hero(
            relationships = friends,
            ai = AiCoreState(npcAgents = agents),
            wealth = 1000L
        )
        val (after, effects) = engine.tickYear(character, SeededRNG(12L))
        assertTrue(effects.wealthDelta <= NpcAgentEngine.MAX_WEALTH_DELTA_PER_YEAR)
        assertEquals(1000L + effects.wealthDelta, after.stats.wealth)
        assertTrue(effects.salientBeats.size <= AiTuning.SALIENT_NPC_BEATS_PER_YEAR)
    }
}
