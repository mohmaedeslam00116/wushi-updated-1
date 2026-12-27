package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.DeedKind
import com.example.data.model.NpcActionKind
import com.example.data.model.PersonalityAxis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityScoringTest {

    private fun personality(vararg axes: Pair<PersonalityAxis, Int>): Map<String, Int> =
        PersonalityAxis.entries.associate { axis ->
            axis.name to (axes.firstOrNull { it.first == axis }?.second ?: 50)
        }

    private fun graveGrudge() = AgentMemory(
        deedId = "deed_1", kind = DeedKind.BETRAYAL,
        valence = -90, salience = 90, age = 18, subjectId = "player"
    )

    private fun warmMemory() = AgentMemory(
        deedId = "deed_2", kind = DeedKind.RESCUE,
        valence = 85, salience = 80, age = 18, subjectId = "player"
    )

    @Test
    fun `axis defaults to neutral and clamps`() {
        assertEquals(AiTuning.NEUTRAL_AXIS, UtilityScoring.axis(emptyMap(), PersonalityAxis.GREED))
        assertEquals(
            100,
            UtilityScoring.axis(mapOf("GREED" to 140), PersonalityAxis.GREED)
        )
        assertEquals(
            0,
            UtilityScoring.axis(mapOf("GREED" to -5), PersonalityAxis.GREED)
        )
    }

    @Test
    fun `cooldown vetoes an otherwise winning action`() {
        val ctx = UtilityContext(
            personality = personality(PersonalityAxis.CUNNING to 100),
            goals = listOf(AgentGoal(kind = AgentGoalKind.SEEK_REVENGE, targetId = "player")),
            memories = listOf(graveGrudge()),
            meter = -90,
            age = 20,
            actionCooldowns = mapOf(NpcActionKind.SCHEME.name to 22)
        )
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.SCHEME, ctx))
        assertEquals(
            Double.NEGATIVE_INFINITY,
            UtilityScoring.considerations(ctx).getValue(NpcActionKind.SCHEME),
            0.0
        )
        assertFalse(UtilityScoring.choose(ctx, SeededRNG(1L)) == NpcActionKind.SCHEME)
        // Cooldown expiring exactly this year frees the action.
        val freed = ctx.copy(
            actionCooldowns = mapOf(NpcActionKind.SCHEME.name to 20)
        )
        assertFalse(UtilityScoring.isVetoed(NpcActionKind.SCHEME, freed))
    }

    @Test
    fun `revenge needs a grave grudge or burning vengeance`() {
        val calm = UtilityContext(meter = -20, age = 20)
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.REVENGE, calm))

        val wronged = calm.copy(memories = listOf(graveGrudge()))
        assertFalse(UtilityScoring.isVetoed(NpcActionKind.REVENGE, wronged))

        val vengeful = UtilityContext(
            personality = personality(PersonalityAxis.VENGEANCE to 80),
            meter = -60, age = 20
        )
        assertFalse(UtilityScoring.isVetoed(NpcActionKind.REVENGE, vengeful))
    }

    @Test
    fun `out of character moves are vetoed`() {
        val devoted = UtilityContext(meter = 90, age = 20)
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.HARM_PLAYER, devoted))

        val hostile = UtilityContext(meter = -60, age = 20)
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.GIFT, hostile))
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.AID_PLAYER, hostile))
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.COURT_ALLY, hostile.copy(meter = -70)))

        val sectless = UtilityContext(age = 20)
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.RECRUIT, sectless))
        assertFalse(
            UtilityScoring.isVetoed(NpcActionKind.RECRUIT, sectless.copy(hasSect = true))
        )
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.TRAIN_DISCIPLE, sectless))
        assertFalse(
            UtilityScoring.isVetoed(
                NpcActionKind.TRAIN_DISCIPLE, sectless.copy(canTrainDisciple = true)
            )
        )
        // Repay needs a warm memory or a warm bond.
        assertTrue(UtilityScoring.isVetoed(NpcActionKind.REPAY_FAVOR, sectless))
        assertFalse(
            UtilityScoring.isVetoed(
                NpcActionKind.REPAY_FAVOR, sectless.copy(memories = listOf(warmMemory()))
            )
        )
    }

    @Test
    fun `vengeful wronged agent chooses a hostile action`() {
        val ctx = UtilityContext(
            personality = personality(
                PersonalityAxis.VENGEANCE to 95, PersonalityAxis.PRIDE to 85,
                PersonalityAxis.CUNNING to 80, PersonalityAxis.COMPASSION to 5
            ),
            goals = listOf(AgentGoal(kind = AgentGoalKind.SEEK_REVENGE, targetId = "player")),
            memories = listOf(graveGrudge()),
            meter = -85,
            powerGap = 20,
            age = 20
        )
        val scores = UtilityScoring.considerations(ctx)
        assertTrue(
            scores.getValue(NpcActionKind.REVENGE) >
                scores.getValue(NpcActionKind.CULTIVATE)
        )
        assertTrue(
            UtilityScoring.choose(ctx, SeededRNG(7L)) in UtilityScoring.HOSTILE_ACTIONS
        )
    }

    @Test
    fun `devoted grateful agent chooses a friendly action`() {
        val ctx = UtilityContext(
            personality = personality(
                PersonalityAxis.COMPASSION to 95, PersonalityAxis.LOYALTY to 95,
                PersonalityAxis.VENGEANCE to 5, PersonalityAxis.GREED to 10
            ),
            goals = listOf(AgentGoal(kind = AgentGoalKind.PROTECT_PLAYER, targetId = "player")),
            memories = listOf(warmMemory()),
            meter = 90,
            age = 20
        )
        val scores = UtilityScoring.considerations(ctx)
        assertTrue(
            scores.getValue(NpcActionKind.AID_PLAYER) >
                scores.getValue(NpcActionKind.CULTIVATE)
        )
        assertTrue(
            UtilityScoring.choose(ctx, SeededRNG(7L)) in UtilityScoring.FRIENDLY_ACTIONS
        )
    }

    @Test
    fun `goal affinity table drives matching actions`() {
        assertEquals(
            100,
            UtilityScoring.goalAffinity(AgentGoalKind.AMASS_WEALTH, NpcActionKind.SEEK_RESOURCE)
        )
        assertEquals(
            0,
            UtilityScoring.goalAffinity(AgentGoalKind.AMASS_WEALTH, NpcActionKind.REVENGE)
        )
        val ctx = UtilityContext(
            personality = personality(PersonalityAxis.GREED to 90),
            goals = listOf(AgentGoal(kind = AgentGoalKind.AMASS_WEALTH)),
            age = 20
        )
        val scores = UtilityScoring.considerations(ctx)
        assertTrue(
            scores.getValue(NpcActionKind.SEEK_RESOURCE) >
                scores.getValue(NpcActionKind.CULTIVATE)
        )
    }

    @Test
    fun `memory valence pushes only in its own direction`() {
        val base = UtilityContext(meter = 0, age = 20)
        val grudging = base.copy(memories = listOf(graveGrudge()))
        val grateful = base.copy(memories = listOf(warmMemory()))

        val baseScores = UtilityScoring.considerations(base)
        val grudgeScores = UtilityScoring.considerations(grudging)
        val warmScores = UtilityScoring.considerations(grateful)

        assertTrue(
            grudgeScores.getValue(NpcActionKind.HARM_PLAYER) >
                baseScores.getValue(NpcActionKind.HARM_PLAYER)
        )
        assertEquals(
            baseScores.getValue(NpcActionKind.AID_PLAYER),
            grudgeScores.getValue(NpcActionKind.AID_PLAYER),
            0.001
        )
        assertTrue(
            warmScores.getValue(NpcActionKind.AID_PLAYER) >
                baseScores.getValue(NpcActionKind.AID_PLAYER)
        )
        assertEquals(
            baseScores.getValue(NpcActionKind.HARM_PLAYER),
            warmScores.getValue(NpcActionKind.HARM_PLAYER),
            0.001
        )
        // Memories about someone else do not move player-directed actions.
        val aboutOther = base.copy(
            memories = listOf(graveGrudge().copy(subjectId = "npc_other"))
        )
        assertEquals(
            baseScores.getValue(NpcActionKind.HARM_PLAYER),
            UtilityScoring.considerations(aboutOther).getValue(NpcActionKind.HARM_PLAYER),
            0.001
        )
    }

    @Test
    fun `power gap emboldens the strong and pushes the weak to scheme`() {
        val weak = UtilityContext(meter = -50, powerGap = -60, age = 20)
        val strong = weak.copy(powerGap = 60)
        val weakScores = UtilityScoring.considerations(weak)
        val strongScores = UtilityScoring.considerations(strong)
        assertTrue(
            strongScores.getValue(NpcActionKind.HARM_PLAYER) >
                weakScores.getValue(NpcActionKind.HARM_PLAYER)
        )
        assertTrue(
            weakScores.getValue(NpcActionKind.SCHEME) >
                strongScores.getValue(NpcActionKind.SCHEME)
        )
    }

    @Test
    fun `opportunity and momentum feed their actions`() {
        val closed = UtilityContext(age = 20)
        val open = closed.copy(opportunity = 100)
        assertTrue(
            UtilityScoring.considerations(open).getValue(NpcActionKind.SEEK_RESOURCE) >
                UtilityScoring.considerations(closed).getValue(NpcActionKind.SEEK_RESOURCE)
        )
        val fading = UtilityContext(meter = -50, powerMomentum = -80, age = 20)
        val rising = fading.copy(powerMomentum = 80)
        assertTrue(
            UtilityScoring.considerations(rising).getValue(NpcActionKind.HARM_PLAYER) >
                UtilityScoring.considerations(fading).getValue(NpcActionKind.HARM_PLAYER)
        )
    }

    @Test
    fun `inertia rewards the telegraphed intent`() {
        val plain = UtilityContext(age = 20)
        val telegraphed = plain.copy(intent = NpcActionKind.CULTIVATE.name)
        val diff = UtilityScoring.considerations(telegraphed)
            .getValue(NpcActionKind.CULTIVATE) -
            UtilityScoring.considerations(plain).getValue(NpcActionKind.CULTIVATE)
        assertEquals(AiTuning.UTILITY_INERTIA_BONUS, diff, 0.001)
    }

    @Test
    fun `noise is bounded and vetoes survive it`() {
        val ctx = UtilityContext(
            meter = -60, age = 20,
            actionCooldowns = mapOf(NpcActionKind.SCHEME.name to 25)
        )
        val base = UtilityScoring.considerations(ctx)
        val noisy = UtilityScoring.scoreAll(ctx, SeededRNG(3L))
        for (action in NpcActionKind.entries) {
            if (base.getValue(action) == Double.NEGATIVE_INFINITY) {
                assertEquals(Double.NEGATIVE_INFINITY, noisy.getValue(action), 0.0)
            } else {
                val delta = noisy.getValue(action) - base.getValue(action)
                assertTrue(delta in -AiTuning.UTILITY_NOISE..AiTuning.UTILITY_NOISE)
            }
        }
    }

    @Test
    fun `below threshold the agent lies low`() {
        // Everything attractive is on cooldown; what remains scores under
        // the act threshold, so the agent waits instead of forcing a move.
        val cooldowns = NpcActionKind.entries
            .filter { it != NpcActionKind.LIE_LOW && it != NpcActionKind.MIGRATE }
            .associate { it.name to 25 }
        val ctx = UtilityContext(
            personality = PersonalityAxis.entries.associate { it.name to 100 },
            age = 20,
            actionCooldowns = cooldowns
        )
        // Find a seed where MIGRATE outscores LIE_LOW but stays under the
        // act threshold: the agent must still lie low.
        var verified = false
        for (seed in 0L..200L) {
            val noisy = UtilityScoring.scoreAll(ctx, SeededRNG(seed))
            val migrate = noisy.getValue(NpcActionKind.MIGRATE)
            val lieLow = noisy.getValue(NpcActionKind.LIE_LOW)
            if (migrate > lieLow && migrate < AiTuning.UTILITY_ACT_THRESHOLD) {
                assertEquals(
                    NpcActionKind.LIE_LOW,
                    UtilityScoring.choose(ctx, SeededRNG(seed))
                )
                verified = true
                break
            }
        }
        assertTrue("expected a seed exercising the threshold branch", verified)
    }

    @Test
    fun `scoring is deterministic and fork-only`() {
        val ctx = UtilityContext(meter = -40, memories = listOf(graveGrudge()), age = 20)
        assertEquals(
            UtilityScoring.choose(ctx, SeededRNG(11L).fork("ai-npc-x-20")),
            UtilityScoring.choose(ctx, SeededRNG(11L).fork("ai-npc-x-20"))
        )
        // Forking for scoring must not consume the parent stream.
        val parent = SeededRNG(11L)
        UtilityScoring.choose(ctx, parent.fork("ai-npc-x-20"))
        assertEquals(SeededRNG(11L).nextInt(0..1_000_000), parent.nextInt(0..1_000_000))
    }
}
