package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.FamilyAgentState
import com.example.data.model.Gender
import com.example.data.model.KinLink
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarriageAndHeirEngineTest {

    private fun rel(
        id: String,
        meter: Int = 0,
        type: RelationshipType = RelationshipType.FRIEND,
        alive: Boolean = true,
        age: Int = 35,
        name: String = "Lin $id"
    ) = NpcRelationship(
        npcId = id, name = name, gender = Gender.FEMALE, age = age,
        type = type, meter = meter, isAlive = alive,
        lastInteractionAge = 29
    )

    private fun hero(
        age: Int = 30,
        relationships: List<NpcRelationship> = emptyList(),
        ai: AiCoreState = AiCoreState()
    ): Character {
        val base = Character(
            id = "heir_hero", name = "Chen Wei", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 200, seed = 777L,
            stats = Stats(reputation = 40, wealth = 1000L),
            relationships = relationships
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun doctrine(value: Int): Map<String, Int> =
        PersonalityAxis.entries.associate { it.name to value }

    private fun family(
        id: String,
        head: String = "",
        members: List<String> = emptyList(),
        stance: Int = 0,
        memories: List<AgentMemory> = emptyList(),
        heirNpcId: String = "",
        heirName: String = "",
        heirBornAge: Int = -1,
        allied: List<String> = emptyList(),
        feud: List<String> = emptyList(),
        goals: List<AgentGoal> = emptyList()
    ) = FamilyAgentState(
        familyId = id,
        headNpcId = head,
        surname = "Lin",
        memberIds = members.sorted(),
        heirNpcId = heirNpcId,
        heirName = heirName,
        heirBornAge = heirBornAge,
        doctrine = doctrine(60),
        stanceToPlayer = stance,
        honor = 60,
        resources = 60,
        cohesion = 60,
        memories = memories,
        goals = goals,
        alliedFamilyIds = allied,
        feudFamilyIds = feud,
        foundedAge = 10
    )

    private fun memory(
        deedId: String,
        kind: DeedKind,
        valence: Int,
        salience: Int
    ) = AgentMemory(
        deedId = deedId, kind = kind, valence = valence,
        salience = salience, age = 20, subjectId = "player"
    )

    private fun familyOf(character: Character, familyId: String): FamilyAgentState =
        character.expansion.ai.families.first { it.familyId == familyId }

    private fun agentOf(character: Character, npcId: String): NpcAgentState =
        character.expansion.ai.npcAgents.first { it.npcId == npcId }

    // ------------------------------------------------------------ marriage

    @Test
    fun `marriage into a feud family reconciles it`() {
        val character = hero(
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE,
                    name = "Lin Mei")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:spouse1", head = "spouse1",
                        members = listOf("spouse1"), stance = -70,
                        memories = listOf(
                            memory("deed_murder", DeedKind.MURDER, -60, 60),
                            memory("deed_favor", DeedKind.RESCUE, 80, 80)
                        ),
                        feud = listOf("family:player"),
                        goals = listOf(
                            AgentGoal(
                                kind = AgentGoalKind.AVENGE_KIN,
                                targetId = "player", createdAge = 20
                            )
                        )
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.onMarriage(
            character, "spouse1", SeededRNG(7L)
        )
        val natal = familyOf(after, "family:spouse1")
        // -70 + 35 floored at 0: the feud is reconciled, not halved.
        assertEquals(0, natal.stanceToPlayer)
        assertTrue("family:player" in natal.alliedFamilyIds)
        assertTrue(natal.feudFamilyIds.isEmpty())
        assertFalse(
            natal.goals.any { it.kind == AgentGoalKind.AVENGE_KIN }
        )
        val player = familyOf(after, "family:player")
        assertTrue("family:spouse1" in player.alliedFamilyIds)
        assertTrue("spouse1" in player.memberIds)
        assertTrue(
            after.expansion.ai.chronicle.any {
                it.kind == "FAMILY_MARRIAGE_ALLIANCE"
            }
        )
        // Spouse inherits diluted natal memories: the murder copy was
        // already diluted in the house (kept -60/60), the favor
        // dilutes 80 -> 56 valence, 80 -> 44 salience.
        val spouseAgent = agentOf(after, "spouse1")
        val byDeed = spouseAgent.memories.associateBy { it.deedId }
        assertEquals(-60, byDeed.getValue("deed_murder").valence)
        assertEquals(60, byDeed.getValue("deed_murder").salience)
        assertEquals(56, byDeed.getValue("deed_favor").valence)
        assertEquals(44, byDeed.getValue("deed_favor").salience)
        assertTrue(
            spouseAgent.goals.any { it.kind == AgentGoalKind.REPAY_DEBT }
        )
        // No avenge-the-husband goal from the wedding inheritance.
        assertFalse(
            spouseAgent.goals.any { it.kind == AgentGoalKind.AVENGE_KIN }
        )
        // Replaying the marriage does not stack the stance gain.
        val replayed = MarriageAndHeirEngine.onMarriage(
            after, "spouse1", SeededRNG(7L)
        )
        assertEquals(0, familyOf(replayed, "family:spouse1").stanceToPlayer)
        assertEquals(after, replayed)
    }

    @Test
    fun `marriage raises a friendly house by 35 and divorce breaks it`() {
        val character = hero(
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:spouse1", head = "spouse1",
                        members = listOf("spouse1"), stance = 20
                    )
                )
            )
        )
        val married = MarriageAndHeirEngine.onMarriage(
            character, "spouse1", SeededRNG(11L)
        )
        assertEquals(55, familyOf(married, "family:spouse1").stanceToPlayer)

        val divorced = MarriageAndHeirEngine.onDivorce(married, "spouse1")
        val natal = familyOf(divorced, "family:spouse1")
        assertEquals(25, natal.stanceToPlayer)
        assertTrue(natal.alliedFamilyIds.isEmpty())
        val player = familyOf(divorced, "family:player")
        assertTrue(player.alliedFamilyIds.isEmpty())
        assertFalse("spouse1" in player.memberIds)
        assertTrue(
            divorced.expansion.ai.chronicle.any {
                it.kind == "FAMILY_DIVORCE"
            }
        )
        // Replaying the divorce in the same year does not re-apply.
        assertEquals(
            divorced,
            MarriageAndHeirEngine.onDivorce(divorced, "spouse1")
        )
    }

    @Test
    fun `marriage creates the natal family when none exists`() {
        val character = hero(
            relationships = listOf(
                rel("spouse1", meter = 80, type = RelationshipType.SPOUSE,
                    name = "Su Yao")
            )
        )
        val after = MarriageAndHeirEngine.onMarriage(
            character, "spouse1", SeededRNG(13L)
        )
        val natal = familyOf(after, "family:spouse1")
        assertEquals("spouse1", natal.headNpcId)
        assertEquals("Su", natal.surname)
        // Seeded stance 80 x3/4 = 60, plus marriage +35, clamped 95.
        assertEquals(95, natal.stanceToPlayer)
        assertTrue("family:player" in natal.alliedFamilyIds)
    }

    // ------------------------------------------------------------ child born

    @Test
    fun `child born creates kin link with both parents`() {
        val character = hero(
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 0)
            )
        )
        val after = MarriageAndHeirEngine.onChildBorn(
            character, "child1", "spouse1", SeededRNG(17L)
        )
        val link = after.expansion.ai.kinLinks.single()
        assertEquals("child1", link.npcId)
        assertEquals("family:player", link.familyId)
        assertEquals(listOf("player", "spouse1"), link.parentNpcIds)
        assertEquals(-1, link.maturedAge)
        assertTrue(
            "child1" in familyOf(after, "family:player").memberIds
        )
    }

    @Test
    fun `kin link cap evicts the oldest matured link`() {
        val links = (1..AiTuning.MAX_KIN_LINKS).map { i ->
            KinLink(npcId = "kin_%02d".format(i), maturedAge = i)
        }
        val character = hero(
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 0)
            ),
            ai = AiCoreState(kinLinks = links)
        )
        val after = MarriageAndHeirEngine.onChildBorn(
            character, "child1", "spouse1", SeededRNG(19L)
        )
        val afterLinks = after.expansion.ai.kinLinks
        assertEquals(AiTuning.MAX_KIN_LINKS, afterLinks.size)
        assertTrue(afterLinks.any { it.npcId == "child1" })
        assertFalse(afterLinks.any { it.npcId == "kin_01" })
    }

    // ------------------------------------------------------------ inheritance

    @Test
    fun `player child at twelve inherits diluted from both parents`() {
        val character = hero(
            age = 40,
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 12, name = "Chen An")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:player", members = listOf("spouse1", "child1"),
                        stance = 60,
                        memories = listOf(
                            memory("deed_grudge", DeedKind.HARM, -80, 70),
                            // Weaker duplicate of the spouse's favor:
                            // the agent copy must win the dedupe.
                            memory("deed_favor", DeedKind.RESCUE, 50, 50),
                            // Below the valence threshold: not inherited.
                            memory("deed_trivia", DeedKind.HELP, 20, 90)
                        )
                    )
                ),
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "spouse1",
                        personality = doctrine(55),
                        memories = listOf(
                            memory("deed_favor", DeedKind.RESCUE, 90, 80)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child1",
                        familyId = "family:player",
                        parentNpcIds = listOf("player", "spouse1")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(23L)
        )
        val childAgent = agentOf(after, "child1")
        val byDeed = childAgent.memories.associateBy { it.deedId }
        assertEquals(setOf("deed_favor", "deed_grudge"), byDeed.keys)
        // Favor: 90 x0.7 = 63, salience 80 x0.55 = 44.
        assertEquals(63, byDeed.getValue("deed_favor").valence)
        assertEquals(44, byDeed.getValue("deed_favor").salience)
        // Grudge: -80 x0.7 = -56, salience 70 x0.55 = 38.
        assertEquals(-56, byDeed.getValue("deed_grudge").valence)
        assertEquals(38, byDeed.getValue("deed_grudge").salience)
        assertTrue(
            childAgent.goals.any { it.kind == AgentGoalKind.REPAY_DEBT }
        )
        assertTrue(
            childAgent.goals.any { it.kind == AgentGoalKind.AVENGE_KIN }
        )
        val link = after.expansion.ai.kinLinks.single()
        assertEquals(40, link.maturedAge)
        assertEquals(
            listOf("deed_favor", "deed_grudge"), link.inheritedDeedIds
        )
        // Maturation stamps once: a second tick changes nothing.
        assertEquals(
            after,
            MarriageAndHeirEngine.tickHeirMaturation(after, SeededRNG(23L))
        )
    }

    @Test
    fun `player child does not inherit before twelve`() {
        val character = hero(
            age = 40,
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 11)
            ),
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "spouse1",
                        memories = listOf(
                            memory("deed_favor", DeedKind.RESCUE, 90, 80)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child1",
                        familyId = "family:player",
                        parentNpcIds = listOf("player", "spouse1")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(29L)
        )
        assertEquals(-1, after.expansion.ai.kinLinks.single().maturedAge)
        assertTrue(after.expansion.ai.npcAgents.none { it.npcId == "child1" })
    }

    @Test
    fun `rescued persons child inherits the favor as repay debt`() {
        val character = hero(
            age = 50,
            relationships = listOf(
                rel("rescued1", meter = 80, age = 55, name = "Su Rescued"),
                rel("rescued_child", meter = 30,
                    type = RelationshipType.FAMILY, age = 16,
                    name = "Su Child")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:rescued1", head = "rescued1",
                        members = listOf("rescued1", "rescued_child"),
                        stance = 40
                    )
                ),
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "rescued1",
                        memories = listOf(
                            memory("deed_rescue", DeedKind.RESCUE, 90, 80)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "rescued_child",
                        familyId = "family:rescued1",
                        parentNpcIds = listOf("rescued1")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(31L)
        )
        val childAgent = agentOf(after, "rescued_child")
        val inherited = childAgent.memories.single()
        assertEquals(63, inherited.valence)
        assertEquals(44, inherited.salience)
        assertTrue(
            childAgent.goals.any {
                it.kind == AgentGoalKind.REPAY_DEBT &&
                    it.targetId == "player"
            }
        )
        assertEquals(
            50, after.expansion.ai.kinLinks.single().maturedAge
        )
    }

    @Test
    fun `victim child inherits the grudge without double dilution`() {
        val character = hero(
            age = 46,
            relationships = listOf(
                rel("victim", alive = false, age = 40, name = "Zhao Victim"),
                rel("victim_child", meter = -20,
                    type = RelationshipType.FAMILY, age = 16,
                    name = "Zhao Child")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:victim", head = "victim",
                        members = listOf("victim", "victim_child"),
                        stance = -74,
                        // Already the diluted carrier copy.
                        memories = listOf(
                            memory("deed_murder", DeedKind.MURDER, -66, 49)
                        ),
                        feud = listOf("family:player")
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "victim_child",
                        familyId = "family:victim",
                        parentNpcIds = listOf("victim"),
                        inheritedDeedIds = listOf("deed_murder")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(37L)
        )
        val childAgent = agentOf(after, "victim_child")
        val inherited = childAgent.memories.single()
        // Not diluted again: still -66 / 49, not -46 / 26.
        assertEquals(-66, inherited.valence)
        assertEquals(49, inherited.salience)
        assertTrue(
            childAgent.goals.any {
                it.kind == AgentGoalKind.AVENGE_KIN &&
                    it.targetId == "player"
            }
        )
    }

    @Test
    fun `virtual heir adulthood activates the family revenge`() {
        fun scenario(age: Int): Character = hero(
            age = age,
            relationships = listOf(
                rel("victim", alive = false, age = 40, name = "Zhao Victim")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:victim", head = "victim",
                        members = listOf("victim"), stance = -74,
                        memories = listOf(
                            memory("deed_murder", DeedKind.MURDER, -66, 49)
                        ),
                        heirName = "Zhao Xuan", heirBornAge = 24,
                        feud = listOf("family:player")
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "heir:victim",
                        familyId = "family:victim",
                        parentNpcIds = listOf("victim"),
                        inheritedDeedIds = listOf("deed_murder")
                    )
                )
            )
        )
        // Heir is 15: still a promise, nothing stamps.
        val young = MarriageAndHeirEngine.tickHeirMaturation(
            scenario(39), SeededRNG(41L)
        )
        assertEquals(-1, young.expansion.ai.kinLinks.single().maturedAge)

        // Heir is 16: link matures, house goal activates, chronicle.
        val adult = MarriageAndHeirEngine.tickHeirMaturation(
            scenario(40), SeededRNG(41L)
        )
        assertEquals(40, adult.expansion.ai.kinLinks.single().maturedAge)
        assertTrue(
            familyOf(adult, "family:victim").goals.any {
                it.kind == AgentGoalKind.AVENGE_KIN
            }
        )
        assertTrue(
            adult.expansion.ai.chronicle.any {
                it.kind == "FAMILY_HEIR_MATURED"
            }
        )
        // No phantom agent for a virtual heir.
        assertTrue(
            adult.expansion.ai.npcAgents.none { it.npcId == "heir:victim" }
        )
    }

    @Test
    fun `known npc heir is discovered linked and inherits`() {
        val character = hero(
            age = 50,
            relationships = listOf(
                rel("head1", alive = false, age = 70),
                rel("heir1", age = 17, name = "Lin Heir")
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:head1", head = "head1",
                        members = listOf("head1", "heir1"), stance = 30,
                        memories = listOf(
                            memory("deed_help", DeedKind.HELP, 80, 80)
                        ),
                        heirNpcId = "heir1"
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(43L)
        )
        val link = after.expansion.ai.kinLinks.single()
        assertEquals("heir1", link.npcId)
        assertEquals(listOf("head1"), link.parentNpcIds)
        assertEquals(50, link.maturedAge)
        val heirAgent = agentOf(after, "heir1")
        assertEquals(56, heirAgent.memories.single().valence)
        assertTrue(
            heirAgent.goals.any { it.kind == AgentGoalKind.REPAY_DEBT }
        )
        // Succession: the grown heir takes the dead head's seat.
        assertEquals("heir1", familyOf(after, "family:head1").headNpcId)
    }

    @Test
    fun `inheritance caps at four memories and valence seventy`() {
        val parentMemories = (1..6).map { i ->
            memory("deed_$i", DeedKind.RESCUE, 100, 90 - i)
        } + memory("deed_weak", DeedKind.HELP, 90, 30)
        val character = hero(
            age = 50,
            relationships = listOf(
                rel("parent1", age = 55),
                rel("child_npc", type = RelationshipType.FAMILY, age = 16)
            ),
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(npcId = "parent1", memories = parentMemories)
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child_npc",
                        parentNpcIds = listOf("parent1")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(47L)
        )
        val childAgent = agentOf(after, "child_npc")
        assertEquals(
            MarriageAndHeirEngine.MAX_INHERITED_MEMORIES,
            childAgent.memories.size
        )
        assertTrue(childAgent.memories.all { it.valence == 70 })
        assertFalse(childAgent.memories.any { it.deedId == "deed_weak" })
    }

    @Test
    fun `tombstone carried memory is not stacked or rediluted`() {
        val character = hero(
            age = 50,
            relationships = listOf(
                rel("parent1", alive = false, age = 60),
                rel("child_npc", type = RelationshipType.FAMILY, age = 16)
            ),
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "parent1",
                        memories = listOf(
                            memory("deed_1", DeedKind.BETRAYAL, -90, 90)
                        )
                    ),
                    // The sanitizer already transferred the grudge here.
                    NpcAgentState(
                        npcId = "child_npc",
                        memories = listOf(
                            memory("deed_1", DeedKind.BETRAYAL, -80, 64)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child_npc",
                        parentNpcIds = listOf("parent1")
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(53L)
        )
        val childAgent = agentOf(after, "child_npc")
        val carried = childAgent.memories.filter { it.deedId == "deed_1" }
        assertEquals(1, carried.size)
        assertEquals(-80, carried.single().valence)
        assertEquals(64, carried.single().salience)
        assertTrue(
            childAgent.goals.any { it.kind == AgentGoalKind.AVENGE_KIN }
        )
    }

    @Test
    fun `old save player child without link matures and inherits`() {
        val character = hero(
            age = 40,
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 13)
            ),
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "spouse1",
                        memories = listOf(
                            memory("deed_favor", DeedKind.RESCUE, 90, 80)
                        )
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(59L)
        )
        val link = after.expansion.ai.kinLinks.single()
        assertEquals("child1", link.npcId)
        assertEquals(40, link.maturedAge)
        assertEquals(63, agentOf(after, "child1").memories.single().valence)
    }

    @Test
    fun `marriage and maturation are deterministic for the same seed`() {
        val character = hero(
            age = 40,
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 12)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:spouse1", head = "spouse1",
                        members = listOf("spouse1"), stance = -20,
                        memories = listOf(
                            memory("deed_favor", DeedKind.RESCUE, 80, 80)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child1",
                        familyId = "family:player",
                        parentNpcIds = listOf("player", "spouse1")
                    )
                )
            )
        )
        fun run(): Character {
            val married = MarriageAndHeirEngine.onMarriage(
                character, "spouse1", SeededRNG(61L)
            )
            return MarriageAndHeirEngine.tickHeirMaturation(
                married, SeededRNG(61L)
            )
        }
        assertEquals(run(), run())
    }

    @Test
    fun `marriage guards reject kin and second spouse without side effects`() {
        val kin = hero(
            relationships = listOf(
                rel("sister1", meter = 90, type = RelationshipType.SIBLING)
            )
        )
        assertEquals(
            kin,
            MarriageAndHeirEngine.onMarriage(kin, "sister1", SeededRNG(3L))
        )
        val married = hero(
            relationships = listOf(
                rel("spouse1", meter = 90, type = RelationshipType.SPOUSE),
                rel("spouse2", meter = 90, type = RelationshipType.SPOUSE)
            )
        )
        assertEquals(
            married,
            MarriageAndHeirEngine.onMarriage(
                married, "spouse2", SeededRNG(3L)
            )
        )
        assertTrue(married.expansion.ai.chronicle.isEmpty())
    }

    @Test
    fun `roster full inheritance retries instead of stamping`() {
        val fullAgents = (1..AiTuning.MAX_NPC_AGENTS).map { i ->
            NpcAgentState(npcId = "agent_%02d".format(i))
        }
        val character = hero(
            relationships = listOf(
                rel("child1", meter = 85, type = RelationshipType.CHILD,
                    age = 12)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:player", stance = 50,
                        memories = listOf(
                            memory("deed_favor", DeedKind.RESCUE, 80, 80)
                        )
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "child1", familyId = "family:player",
                        parentNpcIds = listOf("player")
                    )
                ),
                npcAgents = fullAgents
            )
        )
        val blocked = MarriageAndHeirEngine.tickHeirMaturation(
            character, SeededRNG(5L)
        )
        assertEquals(
            -1, blocked.expansion.ai.kinLinks.single().maturedAge
        )
        assertTrue(
            blocked.expansion.ai.npcAgents.none { it.npcId == "child1" }
        )
        // A roster slot frees: next year delivery lands and stamps.
        val freed = blocked.copy(
            expansion = blocked.expansion.copy(
                ai = blocked.expansion.ai.copy(
                    npcAgents = blocked.expansion.ai.npcAgents.drop(1)
                )
            )
        )
        val delivered = MarriageAndHeirEngine.tickHeirMaturation(
            freed, SeededRNG(5L)
        )
        assertEquals(
            30, delivered.expansion.ai.kinLinks.single().maturedAge
        )
        assertTrue(
            agentOf(delivered, "child1").memories
                .any { it.deedId == "deed_favor" }
        )
    }

    @Test
    fun `virtual heir link is stable and deduped against legacy`() {
        val base = hero(
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:lin", head = "deadhead", stance = -60,
                        heirName = "Lin Xuan", heirBornAge = 25,
                        memories = listOf(
                            memory("deed_murder", DeedKind.MURDER, -60, 60)
                        )
                    )
                )
            )
        )
        val discovered = MarriageAndHeirEngine.tickHeirMaturation(
            base, SeededRNG(7L)
        )
        val heirLinks = discovered.expansion.ai.kinLinks
            .filter { it.npcId.startsWith("heir:") }
        assertEquals(1, heirLinks.size)
        assertEquals("heir:family:lin", heirLinks.single().npcId)
        // HEIR_GRUDGE scheduled at creation for adulthood (25+16).
        assertTrue(
            discovered.expansion.ai.scheduled.any {
                it.kind == "HEIR_GRUDGE" &&
                    it.actorId == "family:family:lin" && it.dueAge == 41
            }
        )
        // Legacy heir:<head> link is the same promise, not a second.
        val legacy = base.copy(
            expansion = base.expansion.copy(
                ai = base.expansion.ai.copy(
                    kinLinks = listOf(
                        KinLink(
                            npcId = "heir:deadhead",
                            familyId = "family:lin",
                            parentNpcIds = listOf("deadhead"),
                            inheritedDeedIds = listOf("deed_murder")
                        )
                    )
                )
            )
        )
        val legacyAfter = MarriageAndHeirEngine.tickHeirMaturation(
            legacy, SeededRNG(7L)
        )
        assertEquals(
            1,
            legacyAfter.expansion.ai.kinLinks
                .count { it.npcId.startsWith("heir:") }
        )
    }

    @Test
    fun `named heir without birth stamp gets bounded birth age`() {
        val base = hero(
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:lin", stance = -60,
                        heirName = "Lin Xuan", heirBornAge = -1
                    )
                ),
                kinLinks = listOf(
                    KinLink(
                        npcId = "heir:family:lin", familyId = "family:lin"
                    )
                )
            )
        )
        val after = MarriageAndHeirEngine.tickHeirMaturation(
            base, SeededRNG(9L)
        )
        val bornAge = familyOf(after, "family:lin").heirBornAge
        assertTrue(bornAge in 22..30)
        assertEquals(
            -1, after.expansion.ai.kinLinks.single().maturedAge
        )
    }
}
