package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.NpcActionKind
import com.example.data.model.PersonalityAxis

/**
 * Utility scoring for NPC agents (AI Phase 1, WP-A).
 *
 * One yearly decision per agent is scored as a sum of considerations, in
 * the spirit of utility-AI (Dave Mark): every [NpcActionKind] gets a
 * roughly 0..100 score from personality fit, goal progress, the strongest
 * relevant memory, the relationship meter, the power gap to the player,
 * situational opportunity, power momentum, and inertia toward the course
 * already telegraphed. Hard vetoes (cooldowns, impossible or out-of-
 * character moves) remove an action from the pool entirely instead of
 * merely discounting it, so a devoted spouse never "rolls" revenge and a
 * stranger with no grudge never does either.
 *
 * All weights come from [AiTuning]; this file only wires them to actions.
 * Scoring is pure: [considerations] is the noiseless score table, and
 * [scoreAll] adds symmetric noise drawn from a caller-supplied fork RNG
 * (never the parent stream), so a life replays deterministically.
 */

/**
 * Everything one scoring pass needs to know about an agent and its world.
 * Built by NpcAgentEngine from the agent state plus the live relationship
 * / rival record; kept as a plain value so scoring can be unit-tested
 * without a whole Character.
 */
data class UtilityContext(
    /** [PersonalityAxis.name] -> 0..100; missing axes read as neutral. */
    val personality: Map<String, Int> = emptyMap(),
    /** Active goals, most important first (max AiTuning.MAX_GOALS_PER_AGENT). */
    val goals: List<AgentGoal> = emptyList(),
    val memories: List<AgentMemory> = emptyList(),
    /** Relationship meter toward the player, -100..100. */
    val meter: Int = 0,
    /** Agent power minus player power (same rough scale); >0 = agent stronger. */
    val powerGap: Int = 0,
    /** Situational opening 0..100 (rich/famous player, weak rival, sect door open...). */
    val opportunity: Int = 0,
    /** Recent power trend -100..100 (NpcAgentState.powerMomentum). */
    val powerMomentum: Int = 0,
    /** [NpcActionKind.name] of the last action taken; empty = never acted. */
    val lastAction: String = "",
    /** [NpcActionKind.name] telegraphed to the player; empty = none. */
    val intent: String = "",
    /** [NpcActionKind.name] -> player age until which the action is blocked. */
    val actionCooldowns: Map<String, Int> = emptyMap(),
    /** Current player age; cooldowns are compared against it. */
    val age: Int = 0,
    /** True for AutonomousRival-backed agents (id "rival:<id>"). */
    val isRival: Boolean = false,
    /** True when the agent belongs to a sect (enables RECRUIT). */
    val hasSect: Boolean = false,
    /** True when the agent is strong/senior enough to train a disciple. */
    val canTrainDisciple: Boolean = false
)

object UtilityScoring {

    /** Actions that directly hurt the player; longer cooldown, power-gated. */
    val HOSTILE_ACTIONS: Set<NpcActionKind> = setOf(
        NpcActionKind.HARM_PLAYER, NpcActionKind.REVENGE, NpcActionKind.SCHEME
    )

    /** Actions that directly help the player. */
    val FRIENDLY_ACTIONS: Set<NpcActionKind> = setOf(
        NpcActionKind.AID_PLAYER, NpcActionKind.GIFT, NpcActionKind.REPAY_FAVOR,
        NpcActionKind.COURT_ALLY
    )

    /** Bold actions that momentum and a favourable power gap embolden. */
    private val BOLD_ACTIONS: Set<NpcActionKind> = setOf(
        NpcActionKind.HARM_PLAYER, NpcActionKind.REVENGE, NpcActionKind.CHALLENGE_RIVAL
    )

    /** Actions that exploit a situational opening. */
    private val OPPORTUNISTIC_ACTIONS: Set<NpcActionKind> = setOf(
        NpcActionKind.SEEK_RESOURCE, NpcActionKind.SCHEME,
        NpcActionKind.COURT_ALLY, NpcActionKind.RECRUIT
    )

    fun axis(personality: Map<String, Int>, axis: PersonalityAxis): Int =
        (personality[axis.name] ?: AiTuning.NEUTRAL_AXIS)
            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)

    /**
     * Hard vetoes. A vetoed action is not scored at all: cooldowns still
     * running, revenge without a grave memory or a burning grudge, harm
     * against a close bond, gifts to a hated player, recruiting without a
     * sect, and so on.
     */
    fun isVetoed(action: NpcActionKind, ctx: UtilityContext): Boolean {
        val blockedUntil = ctx.actionCooldowns[action.name]
        if (blockedUntil != null && ctx.age < blockedUntil) return true

        val graveGrudge = strongestMemory(ctx, hostile = true)
        val warmMemory = strongestMemory(ctx, hostile = false)
        return when (action) {
            NpcActionKind.REVENGE ->
                !(graveGrudge >= GRAVE_MEMORY_DRIVE ||
                    (axis(ctx.personality, PersonalityAxis.VENGEANCE) >= 70 && ctx.meter <= -50))
            NpcActionKind.HARM_PLAYER ->
                ctx.meter >= 50 && graveGrudge < GRAVE_MEMORY_DRIVE
            NpcActionKind.AID_PLAYER, NpcActionKind.GIFT -> ctx.meter < -30
            NpcActionKind.REPAY_FAVOR -> warmMemory < 20.0 && ctx.meter < 40
            NpcActionKind.COURT_ALLY -> ctx.meter <= -60
            NpcActionKind.RECRUIT -> !ctx.hasSect
            NpcActionKind.TRAIN_DISCIPLE -> !ctx.canTrainDisciple
            NpcActionKind.CHALLENGE_RIVAL ->
                !ctx.isRival && axis(ctx.personality, PersonalityAxis.AMBITION) < 55
            else -> false
        }
    }

    /**
     * Noiseless utility per action. Vetoed actions are present with
     * [Double.NEGATIVE_INFINITY] so callers can inspect the whole table.
     * Iteration order is enum order; ties in [choose] break the same way.
     */
    fun considerations(ctx: UtilityContext): Map<NpcActionKind, Double> {
        val result = LinkedHashMap<NpcActionKind, Double>(NpcActionKind.entries.size)
        for (action in NpcActionKind.entries) {
            result[action] = if (isVetoed(action, ctx)) {
                Double.NEGATIVE_INFINITY
            } else {
                score(action, ctx)
            }
        }
        return result
    }

    /**
     * [considerations] plus symmetric noise in
     * ±[AiTuning.UTILITY_NOISE], drawn from [rng] in enum order. Pass a
     * fork (e.g. rng.fork("ai-npc-<id>-<age>")); the parent stream is
     * never consumed by scoring. Vetoed actions stay vetoed.
     */
    fun scoreAll(ctx: UtilityContext, rng: SeededRNG): Map<NpcActionKind, Double> {
        val base = considerations(ctx)
        val result = LinkedHashMap<NpcActionKind, Double>(base.size)
        for ((action, value) in base) {
            result[action] = if (value == Double.NEGATIVE_INFINITY) {
                value
            } else {
                value + (rng.nextDouble() * 2.0 - 1.0) * AiTuning.UTILITY_NOISE
            }
        }
        return result
    }

    /**
     * Argmax over [scoreAll]. Below [AiTuning.UTILITY_ACT_THRESHOLD] the
     * agent lies low instead of forcing a move (unless LIE_LOW itself is
     * somehow vetoed, in which case the best available action stands).
     */
    fun choose(ctx: UtilityContext, rng: SeededRNG): NpcActionKind {
        val scores = scoreAll(ctx, rng)
        var best = NpcActionKind.LIE_LOW
        var bestScore = Double.NEGATIVE_INFINITY
        for (action in NpcActionKind.entries) {
            val value = scores.getValue(action)
            if (value > bestScore) {
                bestScore = value
                best = action
            }
        }
        if (bestScore < AiTuning.UTILITY_ACT_THRESHOLD &&
            scores.getValue(NpcActionKind.LIE_LOW) != Double.NEGATIVE_INFINITY
        ) {
            return NpcActionKind.LIE_LOW
        }
        return best
    }

    /**
     * How strongly one action serves one goal, 0..100. Shared with
     * NpcAgentEngine so goal progress accrues on the same actions the
     * scorer prefers.
     */
    fun goalAffinity(goal: AgentGoalKind, action: NpcActionKind): Int =
        GOAL_AFFINITY[goal]?.get(action) ?: 0

    /**
     * Strongest memory drive in one direction, 0..100: |valence| scaled
     * by salience, player-subject memories only (an empty subjectId is
     * treated as about the player, matching older deed records).
     */
    fun strongestMemory(ctx: UtilityContext, hostile: Boolean): Double {
        var best = 0.0
        for (memory in ctx.memories) {
            if (memory.subjectId.isNotEmpty() && memory.subjectId != "player") continue
            val directed = if (hostile) -memory.valence else memory.valence
            if (directed <= 0) continue
            val drive = directed.coerceAtMost(100) *
                memory.salience.coerceIn(0, 100) / 100.0
            if (drive > best) best = drive
        }
        return best
    }

    // ------------------------------------------------------------ scoring

    private fun score(action: NpcActionKind, ctx: UtilityContext): Double {
        var total = BASE_SCORE[action] ?: 0.0

        // Personality fit: weighted axis blend, 0..100.
        total += AiTuning.PERSONALITY_WEIGHT * personalityFit(action, ctx)

        // Goal progress: top goal counts full, later goals fade.
        total += AiTuning.GOAL_WEIGHT * goalFit(action, ctx)

        // Memory valence: grudges feed hostile moves, gratitude feeds kind ones.
        total += AiTuning.MEMORY_WEIGHT * memoryFit(action, ctx)

        // Relationship meter: warm bonds pull toward help, cold ones toward harm.
        total += when (action) {
            in FRIENDLY_ACTIONS -> ctx.meter.coerceAtLeast(0) * METER_WEIGHT
            in HOSTILE_ACTIONS -> (-ctx.meter).coerceAtLeast(0) * METER_WEIGHT
            NpcActionKind.SPREAD_WORD -> kotlin.math.abs(ctx.meter) * METER_WEIGHT * 0.5
            NpcActionKind.MIGRATE -> (-ctx.meter).coerceAtLeast(0) * METER_WEIGHT * 0.5
            else -> 0.0
        }

        // Power gap: the strong press, the weak scheme instead of striking.
        val gap = ctx.powerGap.coerceIn(-60, 60)
        total += when (action) {
            in BOLD_ACTIONS -> gap * POWER_GAP_WEIGHT
            NpcActionKind.SCHEME -> -gap * POWER_GAP_WEIGHT * 0.4
            NpcActionKind.LIE_LOW -> -gap * POWER_GAP_WEIGHT * 0.3
            else -> 0.0
        }

        // Opportunity: openings reward resource hunts, schemes, courtship.
        if (action in OPPORTUNISTIC_ACTIONS) {
            total += ctx.opportunity.coerceIn(0, 100) * OPPORTUNITY_WEIGHT
        }

        // Momentum: a rising agent dares more; a fading one holds back.
        if (action in BOLD_ACTIONS) {
            total += ctx.powerMomentum.coerceIn(-100, 100) * AiTuning.MOMENTUM_WEIGHT
        }

        // Inertia: finish what was telegraphed; half-weight for repeating
        // last year's course (cooldowns usually veto exact repeats anyway).
        if (ctx.intent.isNotEmpty() && action.name == ctx.intent) {
            total += AiTuning.UTILITY_INERTIA_BONUS
        } else if (ctx.lastAction.isNotEmpty() && action.name == ctx.lastAction) {
            total += AiTuning.UTILITY_INERTIA_BONUS / 2.0
        }

        return total
    }

    private fun personalityFit(action: NpcActionKind, ctx: UtilityContext): Double {
        val weights = PERSONALITY_FIT[action] ?: return AiTuning.NEUTRAL_AXIS.toDouble()
        var weighted = 0.0
        var totalWeight = 0.0
        for ((axisName, weight) in weights) {
            // Inverse axes are stored as "!" + name (e.g. MIGRATE wants low LOYALTY).
            val inverse = axisName.startsWith("!")
            val axis = PersonalityAxis.valueOf(axisName.removePrefix("!"))
            val value = axis(ctx.personality, axis)
            weighted += (if (inverse) 100 - value else value) * weight
            totalWeight += weight
        }
        return if (totalWeight <= 0.0) AiTuning.NEUTRAL_AXIS.toDouble()
        else weighted / totalWeight
    }

    private fun goalFit(action: NpcActionKind, ctx: UtilityContext): Double {
        var best = 0.0
        ctx.goals.take(AiTuning.MAX_GOALS_PER_AGENT).forEachIndexed { index, goal ->
            val priority = when (index) {
                0 -> 1.0
                1 -> 0.7
                else -> 0.45
            }
            // A nearly-complete goal pulls harder than a fresh one.
            val urgency = 0.75 + goal.progress.coerceIn(0, 100) / 400.0
            val fit = goalAffinity(goal.kind, action) * priority * urgency
            if (fit > best) best = fit
        }
        return best.coerceAtMost(100.0)
    }

    private fun memoryFit(action: NpcActionKind, ctx: UtilityContext): Double =
        when (action) {
            in HOSTILE_ACTIONS, NpcActionKind.CHALLENGE_RIVAL ->
                strongestMemory(ctx, hostile = true)
            in FRIENDLY_ACTIONS -> strongestMemory(ctx, hostile = false)
            NpcActionKind.SPREAD_WORD -> maxOf(
                strongestMemory(ctx, hostile = true),
                strongestMemory(ctx, hostile = false)
            ) * 0.6
            else -> 0.0
        }

    // ------------------------------------------------------------ tables

    /** Memory drive at/above which a grudge alone justifies REVENGE. */
    private const val GRAVE_MEMORY_DRIVE = 35.0
    private const val METER_WEIGHT = 0.15
    private const val POWER_GAP_WEIGHT = 0.25
    private const val OPPORTUNITY_WEIGHT = 0.20

    /** Small resting pull so quiet years default to cultivation, not drama. */
    private val BASE_SCORE: Map<NpcActionKind, Double> = mapOf(
        NpcActionKind.CULTIVATE to 12.0,
        NpcActionKind.LIE_LOW to 8.0,
        NpcActionKind.SEEK_RESOURCE to 4.0,
        NpcActionKind.TRAIN_DISCIPLE to 2.0,
        NpcActionKind.COURT_ALLY to 2.0,
        NpcActionKind.SPREAD_WORD to 2.0,
        NpcActionKind.MIGRATE to 0.0
    )

    /** Action -> (axis name or "!AXIS" for inverse) -> weight. */
    private val PERSONALITY_FIT: Map<NpcActionKind, Map<String, Double>> = mapOf(
        NpcActionKind.CULTIVATE to mapOf("AMBITION" to 2.0, "PRIDE" to 1.0),
        NpcActionKind.TRAIN_DISCIPLE to mapOf("LOYALTY" to 2.0, "COMPASSION" to 1.0, "PRIDE" to 1.0),
        NpcActionKind.SCHEME to mapOf("CUNNING" to 3.0, "VENGEANCE" to 1.0, "GREED" to 1.0),
        NpcActionKind.AID_PLAYER to mapOf("COMPASSION" to 2.0, "LOYALTY" to 2.0),
        NpcActionKind.HARM_PLAYER to mapOf("VENGEANCE" to 2.0, "CUNNING" to 1.0, "PRIDE" to 1.0),
        NpcActionKind.SPREAD_WORD to mapOf("CUNNING" to 2.0, "PRIDE" to 1.0),
        NpcActionKind.SEEK_RESOURCE to mapOf("GREED" to 2.0, "AMBITION" to 1.0),
        NpcActionKind.CHALLENGE_RIVAL to mapOf("PRIDE" to 2.0, "AMBITION" to 2.0),
        NpcActionKind.LIE_LOW to mapOf("!AMBITION" to 1.0, "!PRIDE" to 1.0),
        NpcActionKind.COURT_ALLY to mapOf("CUNNING" to 1.0, "LOYALTY" to 1.0, "AMBITION" to 1.0),
        NpcActionKind.GIFT to mapOf("COMPASSION" to 2.0, "LOYALTY" to 1.0, "!GREED" to 1.0),
        NpcActionKind.REVENGE to mapOf("VENGEANCE" to 3.0, "PRIDE" to 1.0),
        NpcActionKind.RECRUIT to mapOf("AMBITION" to 2.0, "LOYALTY" to 1.0),
        NpcActionKind.MIGRATE to mapOf("!LOYALTY" to 2.0, "AMBITION" to 1.0),
        NpcActionKind.REPAY_FAVOR to mapOf("LOYALTY" to 2.0, "COMPASSION" to 1.0, "PRIDE" to 1.0)
    )

    /** Goal -> action -> affinity 0..100. */
    private val GOAL_AFFINITY: Map<AgentGoalKind, Map<NpcActionKind, Int>> = mapOf(
        AgentGoalKind.CULTIVATE to mapOf(
            NpcActionKind.CULTIVATE to 100, NpcActionKind.SEEK_RESOURCE to 45,
            NpcActionKind.LIE_LOW to 25
        ),
        AgentGoalKind.SEEK_REVENGE to mapOf(
            NpcActionKind.REVENGE to 100, NpcActionKind.SCHEME to 70,
            NpcActionKind.HARM_PLAYER to 65, NpcActionKind.SPREAD_WORD to 40,
            NpcActionKind.CULTIVATE to 35
        ),
        AgentGoalKind.AVENGE_KIN to mapOf(
            NpcActionKind.REVENGE to 100, NpcActionKind.HARM_PLAYER to 70,
            NpcActionKind.SCHEME to 60, NpcActionKind.SPREAD_WORD to 45,
            NpcActionKind.CULTIVATE to 30
        ),
        AgentGoalKind.REPAY_DEBT to mapOf(
            NpcActionKind.REPAY_FAVOR to 100, NpcActionKind.GIFT to 70,
            NpcActionKind.AID_PLAYER to 65
        ),
        AgentGoalKind.PROTECT_PLAYER to mapOf(
            NpcActionKind.AID_PLAYER to 100, NpcActionKind.COURT_ALLY to 45,
            NpcActionKind.GIFT to 40, NpcActionKind.SPREAD_WORD to 35
        ),
        AgentGoalKind.SUPPLANT_RIVAL to mapOf(
            NpcActionKind.CHALLENGE_RIVAL to 100, NpcActionKind.CULTIVATE to 60,
            NpcActionKind.SCHEME to 55, NpcActionKind.SEEK_RESOURCE to 50,
            NpcActionKind.HARM_PLAYER to 45
        ),
        AgentGoalKind.JOIN_SECT to mapOf(
            NpcActionKind.COURT_ALLY to 80, NpcActionKind.CULTIVATE to 55,
            NpcActionKind.MIGRATE to 45, NpcActionKind.SEEK_RESOURCE to 35
        ),
        AgentGoalKind.AMASS_WEALTH to mapOf(
            NpcActionKind.SEEK_RESOURCE to 100, NpcActionKind.SCHEME to 45,
            NpcActionKind.COURT_ALLY to 40, NpcActionKind.RECRUIT to 35
        ),
        AgentGoalKind.FIND_MASTER to mapOf(
            NpcActionKind.COURT_ALLY to 85, NpcActionKind.CULTIVATE to 60,
            NpcActionKind.MIGRATE to 50
        ),
        AgentGoalKind.RETIRE to mapOf(
            NpcActionKind.LIE_LOW to 100, NpcActionKind.MIGRATE to 55,
            NpcActionKind.TRAIN_DISCIPLE to 45
        ),
        AgentGoalKind.COURT_ALLY to mapOf(
            NpcActionKind.COURT_ALLY to 100, NpcActionKind.GIFT to 60,
            NpcActionKind.AID_PLAYER to 50
        )
    )
}
