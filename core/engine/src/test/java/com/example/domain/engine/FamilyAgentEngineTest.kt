package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.FamilyAgentState
import com.example.data.model.FamilyMoveKind
import com.example.data.model.Gender
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyAgentEngineTest {

    private fun rel(
        id: String,
        meter: Int = 0,
        type: RelationshipType = RelationshipType.FRIEND,
        alive: Boolean = true,
        age: Int = 35,
        lastInteractionAge: Int = 29,
        name: String = "Lin $id"
    ) = NpcRelationship(
        npcId = id, name = name, gender = Gender.MALE, age = age,
        type = type, meter = meter, isAlive = alive,
        lastInteractionAge = lastInteractionAge
    )

    private fun hero(
        age: Int = 30,
        relationships: List<NpcRelationship> = emptyList(),
        ai: AiCoreState = AiCoreState(),
        wealth: Long = 1000L
    ): Character {
        val base = Character(
            id = "family_hero", name = "Chen Wei", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 200, seed = 4242L,
            stats = Stats(reputation = 40, wealth = wealth),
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
        cohesion: Int = 90,
        resources: Int = 90,
        honor: Int = 80,
        heirNpcId: String = "",
        heirName: String = "",
        heirBornAge: Int = -1,
        allied: List<String> = emptyList(),
        feud: List<String> = emptyList(),
        dormantYears: Int = 0,
        goals: List<AgentGoal> = emptyList()
    ) = FamilyAgentState(
        familyId = id,
        headNpcId = head,
        surname = "Lin",
        memberIds = members.sorted(),
        heirNpcId = heirNpcId,
        heirName = heirName,
        heirBornAge = heirBornAge,
        doctrine = doctrine(90),
        stanceToPlayer = stance,
        honor = honor,
        resources = resources,
        cohesion = cohesion,
        memories = memories,
        goals = goals,
        alliedFamilyIds = allied,
        feudFamilyIds = feud,
        foundedAge = 10,
        dormantYears = dormantYears
    )

    /** Blocks every move except [allowed] (LIE_LOW always available). */
    private fun freeze(
        character: Character,
        allowed: Set<FamilyMoveKind>
    ): Character {
        val ai = character.expansion.ai
        val families = ai.families.map { stored ->
            val cooldowns = stored.moveCooldowns.toMutableMap()
            FamilyMoveKind.entries
                .filter { it != FamilyMoveKind.LIE_LOW && it !in allowed }
                .forEach { cooldowns[it.name] = character.currentAge + 5 }
            stored.copy(moveCooldowns = cooldowns)
        }
        return character.copy(
            expansion = character.expansion.copy(ai = ai.copy(families = families))
        )
    }

    private fun familyOf(character: Character, familyId: String): FamilyAgentState =
        character.expansion.ai.families.first { it.familyId == familyId }

    private fun graveMemory(
        deedId: String = "deed_grudge",
        kind: DeedKind = DeedKind.BETRAYAL,
        valence: Int = -90,
        salience: Int = 90
    ) = AgentMemory(
        deedId = deedId, kind = kind, valence = valence,
        salience = salience, age = 20, subjectId = "player"
    )

    // ------------------------------------------------------------ seeding

    @Test
    fun `ensureSeeded creates player house and salient heads idempotently`() {
        val character = hero(
            relationships = listOf(
                rel("father", meter = 70, type = RelationshipType.PARENT, age = 60),
                rel("sister", meter = 60, type = RelationshipType.SIBLING),
                rel("wife", meter = 90, type = RelationshipType.SPOUSE),
                rel("son", meter = 85, type = RelationshipType.CHILD, age = 5),
                rel("enemy1", meter = -85, type = RelationshipType.ENEMY),
                rel("rival1", meter = -40, type = RelationshipType.RIVAL),
                rel("master1", meter = 80, type = RelationshipType.MASTER, age = 70),
                rel("friend1", meter = 50, type = RelationshipType.FRIEND)
            ),
            ai = AiCoreState(
                npcAgents = listOf(
                    NpcAgentState(
                        npcId = "enemy1",
                        personality = doctrine(50) +
                            (PersonalityAxis.VENGEANCE.name to 77)
                    )
                )
            )
        )
        val seeded = FamilyAgentEngine.ensureSeeded(character, SeededRNG(7L))
        val families = seeded.expansion.ai.families
        assertEquals(
            listOf(
                "family:enemy1", "family:master1", "family:player",
                "family:rival1"
            ),
            families.map { it.familyId }
        )
        val player = familyOf(seeded, "family:player")
        assertEquals(
            listOf("father", "sister", "son", "wife"), player.memberIds
        )
        assertEquals("father", player.headNpcId)
        assertEquals("Chen", player.surname)
        // Doctrine comes from the head agent's personality.
        assertEquals(
            77,
            familyOf(seeded, "family:enemy1")
                .doctrine[PersonalityAxis.VENGEANCE.name]
        )
        assertTrue(familyOf(seeded, "family:enemy1").stanceToPlayer < 0)
        assertTrue(familyOf(seeded, "family:master1").stanceToPlayer > 0)
        // Idempotent: a second seed changes nothing.
        assertEquals(
            seeded,
            FamilyAgentEngine.ensureSeeded(seeded, SeededRNG(7L))
        )
        // Deterministic from scratch with the same seed.
        assertEquals(
            seeded,
            FamilyAgentEngine.ensureSeeded(character, SeededRNG(7L))
        )
    }

    @Test
    fun `ensureSeeded caps families at eight keeping the player house`() {
        val enemies = (1..20).map { i ->
            rel("enemy$i", meter = -50 - i, type = RelationshipType.ENEMY)
        }
        val seeded = FamilyAgentEngine.ensureSeeded(
            hero(relationships = enemies), SeededRNG(3L)
        )
        val families = seeded.expansion.ai.families
        assertEquals(AiTuning.MAX_FAMILIES, families.size)
        assertTrue(families.any { it.familyId == "family:player" })
        assertEquals(
            families.map { it.familyId }.sorted(),
            families.map { it.familyId }
        )
        assertTrue(
            families.all { it.memberIds.size <= AiTuning.MAX_FAMILY_MEMBERS }
        )
    }

    // ------------------------------------------------------------ deeds / heir gate

    @Test
    fun `murder creates victim family with diluted memory and virtual heir`() {
        val character = hero(
            relationships = listOf(
                rel("victim", meter = -60, type = RelationshipType.ENEMY,
                    alive = false, name = "Zhao Victim")
            )
        )
        val deed = DeedRecord(
            id = "deed_murder", kind = DeedKind.MURDER, age = 30,
            severity = 90, valence = -95, targetId = "victim",
            actorId = "player"
        )
        val after = FamilyAgentEngine.onDeed(character, deed)
        val victimFamily = familyOf(after, "family:victim")
        val memory = victimFamily.memories.single()
        // Diluted: valence -95 x0.7 = -66, salience 90 x0.55 = 49.
        assertEquals(-66, memory.valence)
        assertEquals(49, memory.salience)
        assertTrue(victimFamily.heirName.startsWith("Zhao "))
        val yearsToAdult = AiTuning.HEIR_MATURE_AGE -
            (30 - victimFamily.heirBornAge)
        assertTrue(yearsToAdult in 8..16)
        assertTrue(
            victimFamily.goals.any { it.kind == AgentGoalKind.AVENGE_KIN }
        )
        assertTrue("family:player" in victimFamily.feudFamilyIds)
        assertTrue(
            after.expansion.ai.kinLinks.any {
                it.npcId == "heir:family:victim" &&
                    it.parentNpcIds == listOf("victim") &&
                    it.inheritedDeedIds == listOf("deed_murder")
            }
        )
        // Replaying the deed never double-applies stance or memory.
        val replayed = FamilyAgentEngine.onDeed(after, deed)
        assertEquals(after, replayed)
    }

    @Test
    fun `victim family acts only after the heir is adult`() {
        val character = hero(
            relationships = listOf(
                rel("victim", meter = -60, type = RelationshipType.ENEMY,
                    alive = false, name = "Zhao Victim")
            )
        )
        val deed = DeedRecord(
            id = "deed_murder", kind = DeedKind.MURDER, age = 30,
            severity = 90, valence = -95, targetId = "victim",
            actorId = "player"
        )
        val afterDeed = FamilyAgentEngine.onDeed(character, deed)
        val heirBornAge = familyOf(afterDeed, "family:victim").heirBornAge

        // While the heir is a child, hostile moves are gated — every
        // year until adulthood, and the carried memory survives.
        var youngAfter = afterDeed
        val adultAge = heirBornAge + AiTuning.HEIR_MATURE_AGE
        for (yearAge in 30 until adultAge) {
            val young = freeze(
                youngAfter.copy(currentAge = yearAge),
                setOf(FamilyMoveKind.AVENGE_KIN, FamilyMoveKind.FEUD_RAID)
            )
            val (next, youngEffects) =
                FamilyAgentEngine.tickYear(young, SeededRNG(11L))
            assertEquals(
                FamilyMoveKind.LIE_LOW.name,
                youngEffects.moves["family:victim"]
            )
            assertEquals(0L, youngEffects.wealthDelta)
            youngAfter = next
        }
        assertTrue(
            familyOf(youngAfter, "family:victim").memories
                .any { it.deedId == "deed_murder" && it.salience >= 35 }
        )

        // Once grown, the heir collects — and queues the feud.
        val adult = freeze(
            youngAfter.copy(currentAge = adultAge),
            setOf(FamilyMoveKind.AVENGE_KIN)
        )
        val (adultAfter, adultEffects) =
            FamilyAgentEngine.tickYear(adult, SeededRNG(11L))
        assertEquals(
            FamilyMoveKind.AVENGE_KIN.name,
            adultEffects.moves["family:victim"]
        )
        assertTrue(adultEffects.wealthDelta < 0)
        assertTrue(
            adultAfter.expansion.ai.scheduled.any {
                it.kind == FamilyAgentEngine.CONSEQUENCE_FAMILY_FEUD &&
                    it.actorId == "family:family:victim" && !it.fired &&
                    it.dueAge in adultAge + 2..adultAge + 5
            }
        )
        assertEquals(1, adultEffects.salientBeats.size)
        assertEquals(1, adultEffects.gossipSeeds.size)
        // Hostile cooldown is three years.
        assertEquals(
            adultAge + 3,
            familyOf(adultAfter, "family:victim")
                .moveCooldowns[FamilyMoveKind.AVENGE_KIN.name]
        )
    }

    @Test
    fun `rescue gives the rescued house a full memory and stance`() {
        val character = hero(
            relationships = listOf(rel("saved", meter = 20, name = "Su Saved"))
        )
        val deed = DeedRecord(
            id = "deed_rescue", kind = DeedKind.RESCUE, age = 30,
            severity = 80, valence = 85, targetId = "saved",
            actorId = "player"
        )
        val after = FamilyAgentEngine.onDeed(character, deed)
        val savedFamily = familyOf(after, "family:saved")
        assertEquals(85, savedFamily.memories.single().valence)
        assertEquals(80, savedFamily.memories.single().salience)
        assertTrue(savedFamily.stanceToPlayer > 15)
    }

    @Test
    fun `witness family learns softened and secret deeds move nothing`() {
        val seeded = FamilyAgentEngine.ensureSeeded(
            hero(
                relationships = listOf(
                    rel("master1", meter = 80, type = RelationshipType.MASTER),
                    rel("stranger", meter = 0)
                )
            ),
            SeededRNG(5L)
        )
        val deed = DeedRecord(
            id = "deed_help", kind = DeedKind.HELP, age = 30,
            severity = 30, valence = 60, targetId = "stranger",
            witnessIds = listOf("master1"), actorId = "player"
        )
        val after = FamilyAgentEngine.onDeed(seeded, deed)
        val masterFamily = familyOf(after, "family:master1")
        // Witness valence: 60 x3/4 + meter 80/4 = 65.
        assertEquals(65, masterFamily.memories.single().valence)
        assertTrue(
            masterFamily.stanceToPlayer >
                familyOf(seeded, "family:master1").stanceToPlayer
        )

        val secret = deed.copy(
            id = "deed_secret", kind = DeedKind.MURDER,
            visibility = ConsequenceLedgerEngine.VISIBILITY_SECRET
        )
        assertEquals(seeded, FamilyAgentEngine.onDeed(seeded, secret))
    }

    // ------------------------------------------------------------ yearly moves

    @Test
    fun `player family never acts hostile`() {
        val character = hero(
            relationships = listOf(
                rel("father", meter = -90, type = RelationshipType.PARENT)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:player", head = "father",
                        members = listOf("father"), stance = -90,
                        memories = listOf(graveMemory())
                    )
                )
            )
        )
        val frozen = freeze(
            character,
            setOf(
                FamilyMoveKind.AVENGE_KIN, FamilyMoveKind.FEUD_RAID,
                FamilyMoveKind.OFFER_AID
            )
        )
        val (_, effects) = FamilyAgentEngine.tickYear(frozen, SeededRNG(9L))
        val move = effects.moves["family:player"]
        assertTrue(
            move == FamilyMoveKind.OFFER_AID.name ||
                move == FamilyMoveKind.LIE_LOW.name
        )
        assertTrue(effects.wealthDelta >= 0)
    }

    @Test
    fun `feud raid escalates and reconcile de-escalates`() {
        val base = hero(
            relationships = listOf(rel("enemy1", meter = -70,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family("family:player", stance = 50),
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -50,
                        memories = listOf(graveMemory())
                    )
                )
            )
        )
        val (raided, raidEffects) = FamilyAgentEngine.tickYear(
            freeze(base, setOf(FamilyMoveKind.FEUD_RAID)), SeededRNG(13L)
        )
        assertEquals(
            FamilyMoveKind.FEUD_RAID.name, raidEffects.moves["family:enemy1"]
        )
        assertEquals(-58, familyOf(raided, "family:enemy1").stanceToPlayer)
        assertTrue(
            "family:player" in familyOf(raided, "family:enemy1").feudFamilyIds
        )
        assertTrue(
            "family:enemy1" in familyOf(raided, "family:player").feudFamilyIds
        )
        assertTrue(raidEffects.dangerDelta > 0)

        val feudBase = hero(
            relationships = listOf(rel("enemy1", meter = -30,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:player", stance = 50,
                        feud = listOf("family:enemy1")
                    ),
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -25,
                        feud = listOf("family:player")
                    )
                )
            )
        )
        val (reconciled, reconcileEffects) = FamilyAgentEngine.tickYear(
            freeze(feudBase, setOf(FamilyMoveKind.RECONCILE)), SeededRNG(13L)
        )
        assertEquals(
            FamilyMoveKind.RECONCILE.name,
            reconcileEffects.moves["family:enemy1"]
        )
        assertEquals(
            -15, familyOf(reconciled, "family:enemy1").stanceToPlayer
        )
        assertTrue(familyOf(reconciled, "family:enemy1").feudFamilyIds.isEmpty())
        assertTrue(familyOf(reconciled, "family:player").feudFamilyIds.isEmpty())
    }

    @Test
    fun `demand compensation, marriage offer and trade are bounded`() {
        val demandBase = hero(
            relationships = listOf(rel("enemy1", meter = -50,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -50,
                        resources = 60, memories = listOf(graveMemory())
                    )
                )
            )
        )
        val (demanded, demandEffects) = FamilyAgentEngine.tickYear(
            freeze(demandBase, setOf(FamilyMoveKind.DEMAND_COMPENSATION)),
            SeededRNG(17L)
        )
        assertEquals(-50L, demandEffects.wealthDelta)
        assertEquals(-42, familyOf(demanded, "family:enemy1").stanceToPlayer)
        // Non-hostile cooldown is two years.
        assertEquals(
            32,
            familyOf(demanded, "family:enemy1")
                .moveCooldowns[FamilyMoveKind.DEMAND_COMPENSATION.name]
        )

        val offerBase = hero(
            relationships = listOf(rel("ally1", meter = 50)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:ally1", head = "ally1",
                        members = listOf("ally1"), stance = 40
                    )
                )
            )
        )
        val (offered, offerEffects) = FamilyAgentEngine.tickYear(
            freeze(offerBase, setOf(FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE)),
            SeededRNG(17L)
        )
        assertEquals(
            FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE.name,
            offerEffects.moves["family:ally1"]
        )
        assertEquals(44, familyOf(offered, "family:ally1").stanceToPlayer)
        assertTrue(
            offerEffects.chronicle.any { it.kind == "FAMILY_MARRIAGE_OFFER" }
        )
        // An offer is not a marriage: no spouse materializes.
        assertTrue(
            offered.relationships.none { it.type == RelationshipType.SPOUSE }
        )

        val tradeBase = hero(
            relationships = listOf(rel("ally1", meter = 50)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:ally1", head = "ally1",
                        members = listOf("ally1"), stance = 40,
                        resources = 20
                    )
                )
            )
        )
        val (traded, tradeEffects) = FamilyAgentEngine.tickYear(
            freeze(tradeBase, setOf(FamilyMoveKind.EXPAND_TRADE)),
            SeededRNG(17L)
        )
        assertEquals(24, familyOf(traded, "family:ally1").resources)
        assertTrue(tradeEffects.wealthDelta in 10L..30L)
    }

    @Test
    fun `raise heir protects members, disputes and succeeds`() {
        // Protect: low cohesion, living head, no heir.
        val protectBase = hero(
            relationships = listOf(rel("head1", meter = 20, age = 40)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:head1", head = "head1",
                        members = listOf("head1"), stance = 10,
                        cohesion = 30
                    )
                )
            )
        )
        val (protected, _) = FamilyAgentEngine.tickYear(
            freeze(protectBase, setOf(FamilyMoveKind.RAISE_HEIR)),
            SeededRNG(19L)
        )
        assertEquals(34, familyOf(protected, "family:head1").cohesion)
        assertEquals(
            23, protected.relationships.first { it.npcId == "head1" }.meter
        )

        // Dispute: adult heir, dead head, fractured house.
        val disputeBase = hero(
            relationships = listOf(
                rel("head1", alive = false, age = 70),
                rel("heir1", age = 20),
                rel("uncle1", age = 45)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:head1", head = "head1",
                        members = listOf("head1", "heir1", "uncle1"),
                        stance = 0, cohesion = 30, resources = 80,
                        heirNpcId = "heir1"
                    )
                )
            )
        )
        val (disputed, disputeEffects) = FamilyAgentEngine.tickYear(
            freeze(disputeBase, setOf(FamilyMoveKind.RAISE_HEIR)),
            SeededRNG(19L)
        )
        assertEquals(26, familyOf(disputed, "family:head1").cohesion)
        assertTrue(
            disputeEffects.chronicle.any {
                it.kind == "FAMILY_INHERITANCE_DISPUTE"
            }
        )

        // Smooth succession: united house, adult heir takes the seat.
        val successionBase = hero(
            relationships = listOf(
                rel("head1", alive = false, age = 70),
                rel("heir1", age = 20)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:head1", head = "head1",
                        members = listOf("head1", "heir1"),
                        stance = 0, cohesion = 80, resources = 50,
                        heirNpcId = "heir1"
                    )
                )
            )
        )
        val (succeeded, _) = FamilyAgentEngine.tickYear(
            freeze(successionBase, setOf(FamilyMoveKind.RAISE_HEIR)),
            SeededRNG(19L)
        )
        assertEquals("heir1", familyOf(succeeded, "family:head1").headNpcId)
        assertEquals(84, familyOf(succeeded, "family:head1").cohesion)
    }

    @Test
    fun `wealth movement across families is capped at 150 a year`() {
        val heads = (1..4).map { rel("ally$it", meter = 80) }
        val families = (1..4).map { i ->
            family(
                "family:ally$i", head = "ally$i",
                members = listOf("ally$i"), stance = 80,
                memories = listOf(
                    graveMemory(
                        deedId = "deed_favor$i", kind = DeedKind.RESCUE,
                        valence = 90, salience = 90
                    )
                )
            )
        }
        val character = hero(
            relationships = heads,
            ai = AiCoreState(families = families)
        )
        val (after, effects) = FamilyAgentEngine.tickYear(
            freeze(character, setOf(FamilyMoveKind.OFFER_AID)),
            SeededRNG(23L)
        )
        assertTrue(effects.wealthDelta in 0L..150L)
        assertEquals(1000L + effects.wealthDelta, after.stats.wealth)
        assertEquals(1, effects.salientBeats.size)
        assertEquals(1, effects.gossipSeeds.size)
        assertTrue(effects.chronicle.size >= 1)
    }

    @Test
    fun `cooldown blocks a move until it expires`() {
        val base = hero(
            relationships = listOf(rel("enemy1", meter = -80,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -80,
                        memories = listOf(graveMemory())
                    ).copy(
                        moveCooldowns = mapOf(
                            FamilyMoveKind.AVENGE_KIN.name to 35
                        )
                    )
                )
            )
        )
        val (_, blockedEffects) = FamilyAgentEngine.tickYear(
            freeze(base, setOf(FamilyMoveKind.AVENGE_KIN)), SeededRNG(29L)
        )
        assertEquals(
            FamilyMoveKind.LIE_LOW.name, blockedEffects.moves["family:enemy1"]
        )
        val later = base.copy(currentAge = 35)
        val (_, laterEffects) = FamilyAgentEngine.tickYear(
            freeze(later, setOf(FamilyMoveKind.AVENGE_KIN)), SeededRNG(29L)
        )
        assertEquals(
            FamilyMoveKind.AVENGE_KIN.name, laterEffects.moves["family:enemy1"]
        )
    }

    @Test
    fun `scheduled feud respects the ledger pending cap`() {
        val pending = (1..AiTuning.MAX_SCHEDULED).map { i ->
            ScheduledConsequence(
                id = "cons_$i", kind = "REVENGE_VISIT",
                actorId = "npc_$i", dueAge = 40, createdAge = 30
            )
        }
        val character = hero(
            relationships = listOf(rel("enemy1", meter = -80,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -80,
                        memories = listOf(graveMemory()),
                        feud = listOf("family:player")
                    )
                ),
                scheduled = pending
            )
        )
        val (after, effects) = FamilyAgentEngine.tickYear(
            freeze(character, setOf(FamilyMoveKind.AVENGE_KIN)),
            SeededRNG(31L)
        )
        assertEquals(AiTuning.MAX_SCHEDULED, after.expansion.ai.scheduled.size)
        assertTrue(
            after.expansion.ai.scheduled.none {
                it.kind == FamilyAgentEngine.CONSEQUENCE_FAMILY_FEUD
            }
        )
        assertTrue(
            effects.chronicle.any { it.kind == "CONSEQUENCE_MERGED" }
        )
    }

    // ------------------------------------------------------------ dormancy / determinism

    @Test
    fun `dormant families retire but feud and heir promise survive`() {
        val character = hero(
            relationships = listOf(
                rel("dead1", alive = false),
                rel("dead2", alive = false),
                rel("dead3", alive = false)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:dead1", head = "dead1",
                        members = listOf("dead1"), stance = 0,
                        dormantYears = AiTuning.FAMILY_DORMANT_RETIRE_YEARS - 1
                    ),
                    family(
                        "family:dead2", head = "dead2",
                        members = listOf("dead2"), stance = -70,
                        feud = listOf("family:player"),
                        dormantYears = AiTuning.FAMILY_DORMANT_RETIRE_YEARS - 1
                    ),
                    family(
                        "family:dead3", head = "dead3",
                        members = listOf("dead3"), stance = -70,
                        memories = listOf(
                            graveMemory(
                                kind = DeedKind.MURDER, valence = -66,
                                salience = 49
                            )
                        ),
                        heirName = "Lin Heir", heirBornAge = 28,
                        dormantYears = AiTuning.FAMILY_DORMANT_RETIRE_YEARS - 1
                    )
                )
            )
        )
        val (after, _) = FamilyAgentEngine.tickYear(
            freeze(character, emptySet()), SeededRNG(37L)
        )
        val ids = after.expansion.ai.families.map { it.familyId }
        assertFalse("family:dead1" in ids)
        assertTrue("family:dead2" in ids)
        assertTrue("family:dead3" in ids)
    }

    @Test
    fun `tick is deterministic for the same seed`() {
        val character = FamilyAgentEngine.ensureSeeded(
            hero(
                relationships = listOf(
                    rel("father", meter = 70, type = RelationshipType.PARENT),
                    rel("enemy1", meter = -85, type = RelationshipType.ENEMY),
                    rel("master1", meter = 80, type = RelationshipType.MASTER)
                )
            ),
            SeededRNG(41L)
        )
        val first = FamilyAgentEngine.tickYear(character, SeededRNG(41L))
        val second = FamilyAgentEngine.tickYear(character, SeededRNG(41L))
        assertEquals(first, second)
        assertTrue(first.second.moves.isNotEmpty())
        assertTrue(first.second.salientBeats.size <= 1)
    }

    @Test
    fun `unpaid compensation buys no stance and chronicle states zero`() {
        val base = hero(
            wealth = 0L,
            relationships = listOf(rel("enemy1", meter = -50,
                type = RelationshipType.ENEMY)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:enemy1", head = "enemy1",
                        members = listOf("enemy1"), stance = -50,
                        resources = 60, memories = listOf(graveMemory())
                    )
                )
            )
        )
        val (after, effects) = FamilyAgentEngine.tickYear(
            freeze(base, setOf(FamilyMoveKind.DEMAND_COMPENSATION)),
            SeededRNG(17L)
        )
        assertEquals(0L, effects.wealthDelta)
        assertEquals(-50, familyOf(after, "family:enemy1").stanceToPlayer)
        assertTrue(
            effects.chronicle.any {
                it.kind == "FAMILY_COMPENSATION" &&
                    it.textEn.contains("0 silver actually")
            }
        )
    }

    @Test
    fun `aid needs resources and yearly gains meter chronicle are capped`() {
        val poor = hero(
            relationships = listOf(rel("ally1", meter = 50)),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:ally1", head = "ally1",
                        members = listOf("ally1"), stance = 60,
                        resources = 10
                    )
                )
            )
        )
        val (_, poorEffects) = FamilyAgentEngine.tickYear(
            freeze(poor, setOf(FamilyMoveKind.OFFER_AID)), SeededRNG(19L)
        )
        assertTrue(
            poorEffects.moves["family:ally1"] !=
                FamilyMoveKind.OFFER_AID.name
        )

        // Four aiding houses sharing one member: positive wealth
        // caps at 75, that member's meter at +6, chronicle at 2.
        val families = (1..4).map { i ->
            family(
                "family:ally$i", head = "shared",
                members = listOf("shared"), stance = 80, resources = 90
            )
        }
        val rich = hero(
            relationships = listOf(rel("shared", meter = 0)),
            ai = AiCoreState(families = families)
        )
        val (after, effects) = FamilyAgentEngine.tickYear(
            freeze(rich, setOf(FamilyMoveKind.OFFER_AID)), SeededRNG(19L)
        )
        assertTrue(effects.wealthDelta in 1..75L)
        assertTrue(effects.chronicle.size <= 2)
        val sharedMeter = after.relationships
            .first { it.npcId == "shared" }.meter
        assertTrue(sharedMeter in 1..6)
    }

    @Test
    fun `ghost family cannot demand or reconcile`() {
        val base = hero(
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:ghost", stance = -80,
                        memories = listOf(graveMemory()),
                        feud = listOf("family:player")
                    )
                )
            )
        )
        val (_, effects) = FamilyAgentEngine.tickYear(
            freeze(
                base,
                setOf(
                    FamilyMoveKind.DEMAND_COMPENSATION,
                    FamilyMoveKind.RECONCILE
                )
            ),
            SeededRNG(23L)
        )
        val move = effects.moves["family:ghost"]
        assertTrue(
            move != FamilyMoveKind.DEMAND_COMPENSATION.name &&
                move != FamilyMoveKind.RECONCILE.name
        )
    }

    @Test
    fun `virtual heir succession materializes once`() {
        val base = hero(
            relationships = listOf(
                rel("deadhead", alive = false, type = RelationshipType.ENEMY)
            ),
            ai = AiCoreState(
                families = listOf(
                    family(
                        "family:lin", head = "deadhead",
                        members = listOf("deadhead"), stance = 0,
                        heirName = "Lin Xuan", heirBornAge = 10
                    )
                )
            )
        )
        val (after, effects) = FamilyAgentEngine.tickYear(
            freeze(base, setOf(FamilyMoveKind.RAISE_HEIR)), SeededRNG(29L)
        )
        assertEquals(
            "heir:family:lin", familyOf(after, "family:lin").headNpcId
        )
        assertEquals(
            1, effects.chronicle.count { it.kind == "FAMILY_SUCCESSION" }
        )
        val nextYear = after.copy(currentAge = 31)
        val (_, secondEffects) = FamilyAgentEngine.tickYear(
            freeze(nextYear, setOf(FamilyMoveKind.RAISE_HEIR)),
            SeededRNG(29L)
        )
        assertEquals(
            0,
            secondEffects.chronicle.count {
                it.kind == "FAMILY_SUCCESSION"
            }
        )
    }

    @Test
    fun `evicted house tombstones and is not reseeded blank`() {
        val others = (1..7).map { i ->
            family(
                "family:strong$i", stance = -90, resources = 95,
                cohesion = 95, honor = 95,
                feud = listOf("family:enemy1")
            )
        }
        val weak = family(
            "family:enemy1", head = "enemy1",
            members = listOf("enemy1"), stance = 0,
            resources = 5, cohesion = 5, honor = 5,
            allied = listOf("family:strong1")
        )
        val character = hero(
            relationships = listOf(
                rel("enemy1", meter = -50, type = RelationshipType.ENEMY)
            ),
            ai = AiCoreState(
                families = listOf(family("family:player", stance = 50)) +
                    others + weak
            )
        )
        val seeded = FamilyAgentEngine.ensureSeeded(
            character, SeededRNG(31L)
        )
        val ids = seeded.expansion.ai.families.map { it.familyId }
        assertEquals(AiTuning.MAX_FAMILIES, ids.size)
        assertFalse("family:enemy1" in ids)
        assertTrue(
            seeded.expansion.ai.chronicle.any {
                it.kind == "FAMILY_EVICTED" &&
                    it.actorId == "family:enemy1"
            }
        )
        // Reciprocal links cleaned.
        assertTrue(
            seeded.expansion.ai.families.none {
                "family:enemy1" in it.alliedFamilyIds ||
                    "family:enemy1" in it.feudFamilyIds
            }
        )
        // Next seed does not resurrect it blank.
        val reseeded = FamilyAgentEngine.ensureSeeded(
            seeded, SeededRNG(31L)
        )
        assertFalse(
            "family:enemy1" in
                reseeded.expansion.ai.families.map { it.familyId }
        )
    }
}
