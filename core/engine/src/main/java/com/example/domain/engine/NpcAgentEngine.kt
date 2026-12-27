package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.AutonomousRival
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.NpcActionKind
import com.example.data.model.NpcAgentState
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import com.example.data.model.Trait

/**
 * What one yearly NPC-agent tick did to the world (AI Phase 1, WP-A).
 *
 * Already applied to the returned Character: [meterDeltas] (relationship
 * meters / rival relation), [wealthDelta] (stats.wealth, floored at 0),
 * and [chronicle] (appended to expansion.ai.chronicle, capped). The
 * integrator must NOT re-apply those; it surfaces [salientBeats] to the
 * player (news / life log), persists [gossipSeeds] through the gossip
 * repository (gossip rows do not live on Character), and may feed
 * [dangerDelta] into the director. [actions] is the full per-agent
 * decision map for debugging and UI hints; silent actions are in there
 * too even though they produced no beat.
 */
data class AiNpcEffects(
    /** Salient chronicle entries produced this year (<= 2), already stored. */
    val chronicle: List<ChronicleEntry> = emptyList(),
    /** Same entries as [chronicle]: the player-visible beats of the year. */
    val salientBeats: List<ChronicleEntry> = emptyList(),
    /** Rumors to persist via the gossip layer (<= 2 per year). */
    val gossipSeeds: List<GossipItem> = emptyList(),
    /** npcId (or "rival:<id>") -> meter delta already applied. */
    val meterDeltas: Map<String, Int> = emptyMap(),
    /** Bounded total wealth change already applied to stats.wealth. */
    val wealthDelta: Long = 0L,
    /** Bounded danger change for the director; not applied here. */
    val dangerDelta: Int = 0,
    /** npcId (or "rival:<id>") -> action chosen this year. */
    val actions: Map<String, NpcActionKind> = emptyMap()
)

/**
 * NPC brain (AI Phase 1, WP-A): persistent agents over the named
 * relationships and autonomous rivals, ticking once per year.
 *
 * Materialization keeps at most [AiTuning.MAX_NPC_AGENTS] agents: alive
 * relationships ranked by salience (bond strength, kinship weight,
 * recency, realm) merged with rivals (agent id "rival:<rivalId>").
 * Personality is derived deterministically from traits, goal, meter and
 * relationship type (or rival archetype/grudge) plus jitter from a fork
 * stream named after the agent, so the same person materializes with the
 * same character whenever they first enter the roster. Existing agents
 * keep their stored personality, goals and memories; agents whose NPC
 * died (or whose rival vanished), or who fall below the salience cut
 * under cap pressure, are retired. An agent who migrates goes dormant
 * off-stage for a few years (memories still decay, no actions).
 *
 * The yearly tick decays memories (grave ones slowly), advances goal
 * lifecycles, scores every action with [UtilityScoring], applies bounded
 * effects, telegraphs an intent for the UI, and surfaces at most
 * [AiTuning.SALIENT_NPC_BEATS_PER_YEAR] player-visible beats — the rest
 * of the world moves silently. Iteration is sorted by agent id and all
 * randomness comes from per-agent fork streams; the parent RNG passed in
 * is only ever forked, never consumed.
 *
 * Pure Character -> Character style, like LivingWorldEngine. This engine
 * does not create memories (the deed ledger feeds those), does not age
 * NPCs or rivals (RelationshipEngine / WorldSimulationEngine own that),
 * and does not stamp AiCoreState.lastTickAge (the integrator owns the
 * shared AI tick marker).
 */
class NpcAgentEngine {

    // ------------------------------------------------------------ yearly tick

    fun tickYear(character: Character, rng: SeededRNG): Pair<Character, AiNpcEffects> {
        if (!character.isAlive) return character to AiNpcEffects()
        val (materialized, activeIds) = materializeInternal(character, rng)
        // Childhood: roster exists (parents matter) but nobody schemes yet,
        // mirroring LivingWorldEngine's age gate.
        if (materialized.currentAge < MIN_TICK_AGE) return materialized to AiNpcEffects()

        val age = materialized.currentAge
        val relById = materialized.relationships.associateBy { it.npcId }
        val rivalByAgentId = materialized.expansion.worldState.rivals
            .associateBy { rivalAgentId(it.id) }

        val meterDeltas = LinkedHashMap<String, Int>()
        val actions = LinkedHashMap<String, NpcActionKind>()
        val beatCandidates = mutableListOf<BeatCandidate>()
        val gossipCandidates = mutableListOf<GossipCandidate>()
        var wealthDeltaTotal = 0L
        var dangerDeltaTotal = 0

        val updatedAgents = materialized.expansion.ai.npcAgents
            .sortedBy { it.npcId }
            .map { agent ->
                val decayed = agent.copy(memories = decayMemories(agent.memories))
                if (agent.npcId !in activeIds || agent.dormantYears > 0) {
                    // Off-stage this year (migrated away): memories fade,
                    // dormancy counts down, no action is taken.
                    return@map decayed.copy(
                        dormantYears = (agent.dormantYears - 1).coerceAtLeast(0)
                    )
                }
                val rel = relById[agent.npcId]
                val rival = rivalByAgentId[agent.npcId]
                // Phase 2 minor kin: a spouse/child under 12 is on the
                // roster (memories decay, kinship is remembered) but takes
                // no yearly action and telegraphs no intent.
                if (rel != null && rel.type in KIN_TYPES && rel.age < MINOR_KIN_NO_ACTION_AGE) {
                    // Decay only; a stale telegraphed intent is dropped.
                    return@map decayed.copy(intent = "", intentSinceAge = 0)
                }
                val name = rel?.name ?: rival?.name ?: agent.npcId
                val meter = rel?.meter ?: rival?.relationWithPlayer ?: 0
                val agentRng = rng.fork("ai-npc-${agent.npcId}-$age")
                // Phase 2 minor kin 12..17: REVENGE / HARM_PLAYER are
                // hard-vetoed. UtilityScoring's veto reads cooldowns, so
                // a one-year block on exactly those two actions is the
                // minimal equivalent of a context flag (no scoring-file
                // change); the intent pass below keeps only this veto.
                val minorHostileVeto: Map<String, Int> =
                    if (rel != null && rel.type in KIN_TYPES &&
                        rel.age in MINOR_KIN_NO_ACTION_AGE..MINOR_KIN_HOSTILE_VETO_MAX_AGE
                    ) {
                        mapOf(
                            NpcActionKind.REVENGE.name to age + 1,
                            NpcActionKind.HARM_PLAYER.name to age + 1
                        )
                    } else {
                        emptyMap()
                    }
                val ctxCooldowns = if (minorHostileVeto.isEmpty()) {
                    decayed.actionCooldowns
                } else {
                    decayed.actionCooldowns + minorHostileVeto.mapValues { (kind, until) ->
                        maxOf(until, decayed.actionCooldowns[kind] ?: until)
                    }
                }

                val ctx = UtilityContext(
                    personality = decayed.personality,
                    goals = decayed.goals,
                    memories = decayed.memories,
                    meter = meter,
                    powerGap = npcPower(rel, rival) - playerPower(materialized),
                    opportunity = opportunity(materialized),
                    powerMomentum = decayed.powerMomentum,
                    lastAction = decayed.lastAction,
                    intent = decayed.intent,
                    actionCooldowns = ctxCooldowns,
                    age = age,
                    isRival = rival != null,
                    hasSect = rel?.sectId != null,
                    canTrainDisciple = (rel?.cultivationRealm?.order ?: 0) >= 2 ||
                        rel?.type == RelationshipType.MASTER ||
                        (rival?.realmOrder ?: 0) >= 2
                )
                val scores = UtilityScoring.considerations(ctx)
                val action = UtilityScoring.choose(ctx, agentRng)
                actions[agent.npcId] = action

                val outcome = applyAction(action, ctx, agentRng)
                if (outcome.meterDelta != 0) {
                    meterDeltas[agent.npcId] =
                        (meterDeltas[agent.npcId] ?: 0) + outcome.meterDelta
                }
                wealthDeltaTotal += outcome.wealthDelta
                dangerDeltaTotal += outcome.dangerDelta

                outcome.beat?.let { beat ->
                    beatCandidates += BeatCandidate(
                        entry = chronicleEntry(age, agent.npcId, action, name, beat.importance),
                        utility = scores[action] ?: 0.0
                    )
                }
                if (action == NpcActionKind.SPREAD_WORD) {
                    gossipCandidates += GossipCandidate(
                        item = gossipSeed(materialized, agent, name, meter, agentRng),
                        priority = 2,
                        utility = scores[action] ?: 0.0
                    )
                }

                val goalsAfter = advanceGoals(
                    agent = decayed, action = action, rel = rel, rival = rival,
                    meter = meter + outcome.meterDelta, age = age
                ) { completed ->
                    if (completed.kind in PLAYER_FACING_GOALS) {
                        beatCandidates += BeatCandidate(
                            entry = goalChronicleEntry(age, agent.npcId, completed.kind, name),
                            utility = scores[action] ?: 0.0
                        )
                    }
                }

                val memoriesAfter = if (action == NpcActionKind.REVENGE) {
                    coolDrivingMemory(decayed.memories)
                } else {
                    decayed.memories
                }

                // Intent scoring ignores cooldowns: a revenge blocked only
                // by its cooldown is exactly what should be telegraphed.
                // Hard vetoes (no grudge, close bond) still apply — and so
                // does the Phase 2 minor-kin hostile veto, which must not
                // be telegraphed either.
                val intentScores = UtilityScoring.considerations(
                    ctx.copy(actionCooldowns = minorHostileVeto)
                )
                val rawIntentAfter = nextIntent(decayed, action, intentScores, age)
                // A hostile intent telegraphed before the veto applied
                // (or carried in a save) must not linger on a minor.
                val intentAfter = if (
                    minorHostileVeto.isNotEmpty() &&
                    rawIntentAfter.first in minorHostileVeto
                ) {
                    "" to 0
                } else {
                    rawIntentAfter
                }
                decayed.copy(
                    goals = goalsAfter,
                    memories = memoriesAfter,
                    lastAction = action.name,
                    lastActionAge = age,
                    actionCooldowns = updatedCooldowns(decayed.actionCooldowns, action, age),
                    powerMomentum = updatedMomentum(decayed.powerMomentum, outcome.momentumDelta),
                    dormantYears = if (action == NpcActionKind.MIGRATE) {
                        decayed.dormantYears + MIGRATE_DORMANT_YEARS
                    } else {
                        0
                    },
                    intent = intentAfter.first,
                    intentSinceAge = intentAfter.second
                )
            }

        // Salient budget: strongest beats surface, at most one per agent,
        // everything else stays silent (its meter/wealth effects still landed).
        val salient = beatCandidates
            .sortedWith(
                compareByDescending<BeatCandidate> { it.entry.importance }
                    .thenByDescending { it.utility }
                    .thenBy { it.entry.actorId }
            )
            .distinctBy { it.entry.actorId }
            .take(AiTuning.SALIENT_NPC_BEATS_PER_YEAR)
            .map { it.entry }

        // Salient public acts also seed tavern talk, under the same cap.
        for (beat in salient) {
            if (beat.kind in GOSSIP_BEAT_KINDS) {
                val agent = updatedAgents.firstOrNull { it.npcId == beat.actorId }
                val rel = relById[beat.actorId]
                val rival = rivalByAgentId[beat.actorId]
                if (agent != null) {
                    gossipCandidates += GossipCandidate(
                        item = gossipSeed(
                            materialized, agent, rel?.name ?: rival?.name ?: beat.actorId,
                            rel?.meter ?: rival?.relationWithPlayer ?: 0,
                            rng.fork("ai-npc-gossip-${beat.actorId}-$age")
                        ),
                        priority = 1,
                        utility = beat.importance.toDouble()
                    )
                }
            }
        }
        val gossipSeeds = gossipCandidates
            .sortedWith(
                compareByDescending<GossipCandidate> { it.priority }
                    .thenByDescending { it.utility }
                    .thenBy { it.item.id }
            )
            .distinctBy { it.item.id }
            .take(MAX_GOSSIP_SEEDS_PER_YEAR)
            .map { it.item }

        val boundedWealth = wealthDeltaTotal.coerceIn(
            -MAX_WEALTH_DELTA_PER_YEAR, MAX_WEALTH_DELTA_PER_YEAR
        )
        val boundedDanger = dangerDeltaTotal.coerceIn(
            -MAX_DANGER_DELTA_PER_YEAR, MAX_DANGER_DELTA_PER_YEAR
        )

        val salientActorIds = salient.map { it.actorId }.toSet()
        val updatedRelationships = materialized.relationships.map { rel ->
            val delta = meterDeltas[rel.npcId] ?: 0
            if (delta == 0 && rel.npcId !in salientActorIds) {
                rel
            } else {
                rel.copy(
                    meter = (rel.meter + delta).coerceIn(-100, 100),
                    lastInteractionAge = if (rel.npcId in salientActorIds) {
                        age
                    } else {
                        rel.lastInteractionAge
                    }
                )
            }
        }
        val agentById = updatedAgents.associateBy { it.npcId }
        val updatedRivals = materialized.expansion.worldState.rivals.map { rival ->
            val agentId = rivalAgentId(rival.id)
            if (agentId !in agentById) return@map rival
            val action = actions[agentId]
            val delta = meterDeltas[agentId] ?: 0
            // powerScore growth is owned solely by WorldSimulationEngine;
            // the AI tick only moves momentum (on the agent), silver,
            // relation, and grudge, so rivals never grow twice a year.
            rival.copy(
                silver = (rival.silver + rivalSilverDelta(action, rng, agentId, age))
                    .coerceAtLeast(0L),
                relationWithPlayer = (rival.relationWithPlayer + delta).coerceIn(-100, 100),
                grudgeLevel = (rival.grudgeLevel + when (action) {
                    NpcActionKind.REVENGE, NpcActionKind.HARM_PLAYER -> 6
                    NpcActionKind.SCHEME -> 3
                    NpcActionKind.AID_PLAYER, NpcActionKind.GIFT,
                    NpcActionKind.REPAY_FAVOR -> -5
                    else -> 0
                }).coerceIn(0, 100)
            )
        }

        val ai = materialized.expansion.ai
        // Importance-first retention via the chronicle engine, never a
        // plain takeLast that could evict a grave deed for trivia.
        val chronicle = salient.fold(ai.chronicle) { acc, entry ->
            ChronicleEngine.appendEntry(acc, entry)
        }
        val result = materialized.copy(
            stats = materialized.stats.copy(
                wealth = (materialized.stats.wealth + boundedWealth).coerceAtLeast(0L)
            ),
            relationships = updatedRelationships,
            expansion = materialized.expansion.copy(
                worldState = materialized.expansion.worldState.copy(rivals = updatedRivals),
                ai = ai.copy(npcAgents = updatedAgents, chronicle = chronicle)
            )
        )
        return result to AiNpcEffects(
            chronicle = salient,
            salientBeats = salient,
            gossipSeeds = gossipSeeds,
            meterDeltas = meterDeltas,
            wealthDelta = boundedWealth,
            dangerDelta = boundedDanger,
            actions = actions
        )
    }

    // ------------------------------------------------------------ materialize

    /**
     * Rebuilds the agent roster from alive relationships + rivals without
     * ticking anyone. Idempotent for a fixed character and seed: existing
     * agents keep personality/goals/memories, new ones derive theirs.
     */
    fun materialize(
        character: Character,
        rng: SeededRNG,
        forceIncludeIds: Set<String> = emptySet()
    ): Character = materializeInternal(character, rng, forceIncludeIds).first

    private fun materializeInternal(
        character: Character,
        rng: SeededRNG,
        forceIncludeIds: Set<String> = emptySet()
    ): Pair<Character, Set<String>> {
        val ai = character.expansion.ai
        val existing = sanitizeAgents(ai.npcAgents).associateBy { it.npcId }

        val candidates = mutableListOf<Candidate>()
        for (rel in character.relationships) {
            if (!rel.isAlive || rel.npcId.isBlank()) continue
            candidates += Candidate(
                agentId = rel.npcId,
                salience = salienceOf(rel, character.currentAge),
                rel = rel, rival = null
            )
        }
        for (rival in character.expansion.worldState.rivals) {
            if (rival.id.isBlank()) continue
            candidates += Candidate(
                agentId = rivalAgentId(rival.id),
                salience = RIVAL_BASE_SALIENCE + rival.grudgeLevel / 2 +
                    kotlin.math.abs(rival.relationWithPlayer) / 2,
                rel = null, rival = rival
            )
        }
        // Dedupe defensively (duplicate npcIds in a corrupt save), then
        // rank. Existing agents carrying a salient memory are protected
        // from cap eviction (a grave grudge must not be forgotten just
        // because forty louder strangers appeared), and force-included
        // ids (deed witnesses/target about to receive a memory) always
        // make the roster when they are alive candidates.
        fun memorySalience(agentId: String): Int =
            existing[agentId]?.memories?.maxOfOrNull { it.salience } ?: 0
        val deduped = candidates
            .groupBy { it.agentId }
            .values.map { group -> group.maxByOrNull { it.salience }!! }
        // Phase 2 kin reservation: up to MAX_RESERVED_KIN spouse/child
        // agents hold roster slots ahead of the salience cut, so a spouse
        // or child is never evicted by forty louder strangers (force-
        // included deed witnesses still rank first). Kin beyond the
        // reservation compete on salience like everyone else.
        val reservedKinIds = deduped
            .filter { candidate ->
                candidate.rel?.type?.let { it in KIN_TYPES } == true
            }
            .sortedWith(
                compareByDescending<Candidate> { it.salience }
                    .thenBy { it.agentId }
            )
            .take(MAX_RESERVED_KIN)
            .map { it.agentId }
            .toSet()
        val ranked = deduped
            .sortedWith(
                compareByDescending<Candidate> { it.agentId in forceIncludeIds }
                    .thenByDescending { it.agentId in reservedKinIds }
                    .thenByDescending {
                        memorySalience(it.agentId) >= AiTuning.MEMORY_SALIENT_SALIENCE
                    }
                    .thenByDescending { it.salience + memorySalience(it.agentId) }
                    .thenBy { it.agentId }
            )

        val active = ranked.take(AiTuning.MAX_NPC_AGENTS)
        val activeIds = active.map { it.agentId }.toSet()

        val roster = mutableListOf<NpcAgentState>()
        for (candidate in active) {
            val prior = existing[candidate.agentId]
            roster += when {
                // Long-dormant agents (corrupt/legacy saves) start over
                // as a fresh person rather than resuming a stale brain.
                prior == null || prior.dormantYears >= AiTuning.DORMANT_RETIRE_YEARS ->
                    newAgent(candidate, character.currentAge, rng)
                else -> prior
            }
        }
        // Existing agents outside the active set are retired: their NPC
        // died, their rival vanished, or cap pressure pushed them below
        // the salience cut. They re-materialize fresh if they return.

        val sortedRoster = roster.sortedBy { it.npcId }
        if (sortedRoster == ai.npcAgents) return character to activeIds
        val updated = character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(npcAgents = sortedRoster)
            )
        )
        return updated to activeIds
    }

    private fun newAgent(candidate: Candidate, age: Int, rng: SeededRNG): NpcAgentState {
        val rel = candidate.rel
        val rival = candidate.rival
        val personality = when {
            rel != null -> personalityFor(rel, rng)
            rival != null -> personalityForRival(rival, rng)
            else -> emptyMap()
        }
        return NpcAgentState(
            npcId = candidate.agentId,
            personality = personality,
            goals = deriveGoals(rel, rival, personality, age, exclude = emptySet()),
            powerMomentum = if (rival != null) {
                (rival.talent - 60).coerceIn(-30, 40)
            } else {
                0
            }
        )
    }

    /** Clamps stored agent fields; drops blank/duplicate ids (first wins). */
    private fun sanitizeAgents(agents: List<NpcAgentState>): List<NpcAgentState> {
        val seen = HashSet<String>()
        return agents.mapNotNull { agent ->
            if (agent.npcId.isBlank() || !seen.add(agent.npcId)) return@mapNotNull null
            agent.copy(
                personality = agent.personality.mapValues { (_, value) ->
                    value.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                },
                goals = agent.goals.take(AiTuning.MAX_GOALS_PER_AGENT).map { goal ->
                    goal.copy(progress = goal.progress.coerceIn(0, AiTuning.GOAL_COMPLETE_PROGRESS))
                },
                memories = pruneMemories(agent.memories.map { memory ->
                    memory.copy(
                        valence = memory.valence.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                        salience = memory.salience.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                    )
                }),
                powerMomentum = agent.powerMomentum
                    .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                dormantYears = agent.dormantYears.coerceAtLeast(0)
            )
        }
    }

    // ------------------------------------------------------------ personality

    /**
     * Deterministic personality for a relationship NPC: neutral base,
     * shifted by traits, stated goal, meter and relationship type, plus
     * ±8 jitter from a fork named after the NPC (stable whenever the
     * agent first materializes, independent of roster order).
     */
    fun personalityFor(rel: NpcRelationship, rng: SeededRNG): Map<String, Int> {
        val axes = neutralAxes()
        for (trait in rel.traits) {
            when (trait) {
                Trait.BRAVE -> shift(axes, PRIDE to 15, AMBITION to 8, VENGEANCE to 5, COMPASSION to -5)
                Trait.CUNNING -> shift(axes, CUNNING to 20, GREED to 8, LOYALTY to -8)
                Trait.COMPASSIONATE -> shift(axes, COMPASSION to 20, VENGEANCE to -15, GREED to -8)
                Trait.AMBITIOUS -> shift(axes, AMBITION to 20, PRIDE to 8)
                Trait.LAZY -> shift(axes, AMBITION to -18, GREED to -5, COMPASSION to 5)
                Trait.GENIUS -> shift(axes, CUNNING to 10, AMBITION to 8, PRIDE to 8)
                Trait.BEAUTIFUL -> shift(axes, PRIDE to 10, CUNNING to 5)
                Trait.UGLY -> shift(axes, PRIDE to -5, VENGEANCE to 8, COMPASSION to -5)
            }
        }
        when (rel.goal.uppercase()) {
            "REVENGE" -> shift(axes, VENGEANCE to 18, CUNNING to 5)
            "CULTIVATION" -> shift(axes, AMBITION to 12)
            "WEALTH" -> shift(axes, GREED to 18)
            "ROMANCE" -> shift(axes, LOYALTY to 10, COMPASSION to 8)
            "POWER" -> shift(axes, AMBITION to 15, CUNNING to 10, PRIDE to 8)
        }
        shift(
            axes,
            LOYALTY to rel.meter / 4,
            COMPASSION to rel.meter / 8,
            VENGEANCE to -rel.meter / 5
        )
        when (rel.type) {
            RelationshipType.SPOUSE -> shift(axes, LOYALTY to 15)
            RelationshipType.PARENT -> shift(axes, COMPASSION to 12, LOYALTY to 10)
            RelationshipType.CHILD -> shift(axes, LOYALTY to 8)
            RelationshipType.MASTER -> shift(axes, PRIDE to 10, LOYALTY to 5)
            RelationshipType.DISCIPLE -> shift(axes, LOYALTY to 12)
            RelationshipType.ENEMY -> shift(axes, VENGEANCE to 15)
            RelationshipType.RIVAL -> shift(axes, PRIDE to 12, AMBITION to 10)
            RelationshipType.LOVER -> shift(axes, LOYALTY to 12, COMPASSION to 8)
            RelationshipType.FRIEND -> shift(axes, LOYALTY to 8)
            else -> Unit
        }
        return jittered(axes, rng.fork("ai-npc-personality-${rel.npcId}"))
    }

    /** Deterministic personality for an autonomous rival, from archetype. */
    fun personalityForRival(rival: AutonomousRival, rng: SeededRNG): Map<String, Int> {
        val axes = neutralAxes()
        when (rival.archetype) {
            "TALENTED_RASH" -> shift(axes, PRIDE to 18, AMBITION to 15, CUNNING to -8)
            "PATIENT_OPPORTUNIST" -> shift(axes, CUNNING to 18, GREED to 10, PRIDE to -5)
            "NOBLE_RESOURCEFUL" -> shift(axes, GREED to 8, PRIDE to 10, LOYALTY to 8, COMPASSION to 5)
            "DEMONIC_RISKY" -> shift(axes, VENGEANCE to 12, CUNNING to 10, COMPASSION to -15, AMBITION to 10)
            "RIGHTEOUS_DISCIPLINED" -> shift(axes, LOYALTY to 15, COMPASSION to 10, AMBITION to 8, VENGEANCE to -5)
            else -> shift(axes, AMBITION to 8, PRIDE to 5)
        }
        shift(
            axes,
            VENGEANCE to rival.grudgeLevel / 4,
            LOYALTY to rival.relationWithPlayer / 4,
            AMBITION to (rival.talent - 60) / 3
        )
        return jittered(axes, rng.fork("ai-npc-personality-${rivalAgentId(rival.id)}"))
    }

    private fun neutralAxes(): MutableMap<PersonalityAxis, Int> =
        PersonalityAxis.entries.associateWith { AiTuning.NEUTRAL_AXIS }.toMutableMap()

    private fun shift(axes: MutableMap<PersonalityAxis, Int>, vararg deltas: Pair<PersonalityAxis, Int>) {
        for ((axis, delta) in deltas) axes[axis] = (axes[axis] ?: AiTuning.NEUTRAL_AXIS) + delta
    }

    private fun jittered(
        axes: Map<PersonalityAxis, Int>,
        rng: SeededRNG
    ): Map<String, Int> = PersonalityAxis.entries.associate { axis ->
        axis.name to ((axes[axis] ?: AiTuning.NEUTRAL_AXIS) + rng.nextInt(-8..8))
            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
    }

    // ------------------------------------------------------------ salience

    /**
     * Roster-ranking salience of a relationship: bond magnitude, kinship
     * weight, recency of contact, and cultivation realm. Higher keeps an
     * agent materialized when the roster is full.
     */
    fun salienceOf(rel: NpcRelationship, playerAge: Int): Int {
        val typeWeight = when (rel.type) {
            RelationshipType.SPOUSE, RelationshipType.PARENT, RelationshipType.CHILD -> 40
            RelationshipType.MASTER -> 38
            RelationshipType.LOVER, RelationshipType.DISCIPLE, RelationshipType.SIBLING -> 30
            RelationshipType.ENEMY, RelationshipType.RIVAL -> 25
            RelationshipType.FRIEND, RelationshipType.FAMILY -> 20
            RelationshipType.ACQUAINTANCE -> 5
        }
        val yearsSinceContact = (playerAge - rel.lastInteractionAge).coerceAtLeast(0)
        val recency = (20 - yearsSinceContact * 2).coerceAtLeast(0)
        return kotlin.math.abs(rel.meter) + typeWeight + recency +
            rel.cultivationRealm.order * 3
    }

    // ------------------------------------------------------------ memories

    /**
     * One (or [years]) year of forgetting. Grave memories — |valence| at
     * or above [AiTuning.MEMORY_GRAVE_SEVERITY], the memory-side proxy for
     * deed severity — lose salience slowly and cool slowly; ordinary ones
     * fade at the standard rate. Memories under the forget threshold are
     * dropped and the list is pruned to the per-agent cap.
     */
    fun decayMemories(memories: List<AgentMemory>, years: Int = 1): List<AgentMemory> {
        if (years <= 0) return pruneMemories(memories)
        val decayed = memories.mapNotNull { memory ->
            val grave = kotlin.math.abs(memory.valence) >= AiTuning.MEMORY_GRAVE_SEVERITY
            val salience = memory.salience - years * if (grave) {
                AiTuning.MEMORY_GRAVE_DECAY_PER_YEAR
            } else {
                AiTuning.MEMORY_SALIENCE_DECAY_PER_YEAR
            }
            if (salience < AiTuning.MEMORY_FORGET_SALIENCE) return@mapNotNull null
            val cooling = years * if (grave) {
                GRAVE_VALENCE_DECAY_PER_YEAR
            } else {
                AiTuning.MEMORY_VALENCE_DECAY_PER_YEAR
            }
            val valence = when {
                memory.valence > 0 -> (memory.valence - cooling).coerceAtLeast(0)
                memory.valence < 0 -> (memory.valence + cooling).coerceAtMost(0)
                else -> 0
            }
            memory.copy(valence = valence, salience = salience)
        }
        return pruneMemories(decayed)
    }

    /** Keeps the most salient memories (ties: newest, then deed id). */
    private fun pruneMemories(memories: List<AgentMemory>): List<AgentMemory> =
        if (memories.size <= AiTuning.MAX_MEMORIES_PER_AGENT) {
            memories
        } else {
            memories.sortedWith(
                compareByDescending<AgentMemory> { it.salience }
                    .thenByDescending { it.age }
                    .thenBy { it.deedId }
            ).take(AiTuning.MAX_MEMORIES_PER_AGENT)
        }

    /** After revenge lands, the driving grudge loses its edge. */
    private fun coolDrivingMemory(memories: List<AgentMemory>): List<AgentMemory> {
        val target = memories
            .filter { it.valence < 0 && (it.subjectId.isEmpty() || it.subjectId == "player") }
            .maxByOrNull { -it.valence * it.salience } ?: return memories
        return memories.map { memory ->
            if (memory === target) {
                memory.copy(
                    salience = (memory.salience - REVENGE_MEMORY_COOLING)
                        .coerceAtLeast(AiTuning.MEMORY_FORGET_SALIENCE),
                    valence = (memory.valence + REVENGE_MEMORY_COOLING).coerceAtMost(0)
                )
            } else {
                memory
            }
        }
    }

    // ------------------------------------------------------------ goals

    /**
     * Goal lifecycle for one year: progress from the chosen action's
     * affinity, completion at [AiTuning.GOAL_COMPLETE_PROGRESS] (reported
     * via [onCompleted], then replaced), deadline lapse, and a guaranteed
     * non-empty goal list capped at [AiTuning.MAX_GOALS_PER_AGENT].
     */
    private fun advanceGoals(
        agent: NpcAgentState,
        action: NpcActionKind,
        rel: NpcRelationship?,
        rival: AutonomousRival?,
        meter: Int,
        age: Int,
        onCompleted: (AgentGoal) -> Unit
    ): List<AgentGoal> {
        val kept = mutableListOf<AgentGoal>()
        val completedKinds = mutableSetOf<AgentGoalKind>()
        for (goal in agent.goals) {
            if (goal.deadlineAge in 0..age) continue // lapsed
            val affinity = UtilityScoring.goalAffinity(goal.kind, action)
            val gain = when {
                affinity >= 80 -> 18
                affinity >= 50 -> 10
                affinity >= 30 -> 5
                goal.kind == AgentGoalKind.RETIRE -> 4
                else -> 0
            }
            val progressed = goal.copy(
                progress = (goal.progress + gain).coerceAtMost(AiTuning.GOAL_COMPLETE_PROGRESS)
            )
            if (progressed.progress >= AiTuning.GOAL_COMPLETE_PROGRESS) {
                completedKinds += goal.kind
                onCompleted(progressed)
            } else {
                kept += progressed
            }
        }
        if (kept.size < AiTuning.MAX_GOALS_PER_AGENT) {
            val existingKinds = kept.map { it.kind }.toSet()
            for (fresh in deriveGoals(rel, rival, agent.personality, age, completedKinds)) {
                if (kept.size >= AiTuning.MAX_GOALS_PER_AGENT) break
                if (fresh.kind !in existingKinds) kept += fresh
            }
        }
        if (kept.isEmpty()) {
            kept += AgentGoal(kind = AgentGoalKind.CULTIVATE, createdAge = age)
        }
        return kept.take(AiTuning.MAX_GOALS_PER_AGENT)
    }

    /**
     * Fresh goals from the live record: stated goal first, then bond /
     * personality driven ones. [exclude] avoids instantly re-adopting a
     * goal that just completed.
     */
    private fun deriveGoals(
        rel: NpcRelationship?,
        rival: AutonomousRival?,
        personality: Map<String, Int>,
        age: Int,
        exclude: Set<AgentGoalKind>
    ): List<AgentGoal> {
        val goals = mutableListOf<AgentGoal>()
        fun add(kind: AgentGoalKind, targetId: String = "") {
            if (kind in exclude) return
            if (goals.any { it.kind == kind && it.targetId == targetId }) return
            if (goals.size >= AiTuning.MAX_GOALS_PER_AGENT) return
            goals += AgentGoal(kind = kind, targetId = targetId, createdAge = age)
        }
        val vengeance = UtilityScoring.axis(personality, PersonalityAxis.VENGEANCE)
        val greed = UtilityScoring.axis(personality, PersonalityAxis.GREED)
        val ambition = UtilityScoring.axis(personality, PersonalityAxis.AMBITION)

        if (rival != null) {
            if (rival.grudgeLevel >= 60) add(AgentGoalKind.SEEK_REVENGE, "player")
            if (rival.relationWithPlayer < 40) {
                add(AgentGoalKind.SUPPLANT_RIVAL, "player")
            } else {
                add(AgentGoalKind.CULTIVATE)
            }
            if (greed >= 65) add(AgentGoalKind.AMASS_WEALTH)
            if (goals.isEmpty()) add(AgentGoalKind.CULTIVATE)
            return goals
        }
        if (rel == null) {
            add(AgentGoalKind.CULTIVATE)
            return goals
        }
        when (rel.goal.uppercase()) {
            "REVENGE" -> add(AgentGoalKind.SEEK_REVENGE, "player")
            "WEALTH" -> add(AgentGoalKind.AMASS_WEALTH)
            "ROMANCE" -> add(AgentGoalKind.COURT_ALLY, "player")
            "POWER" -> if (rel.sectId == null) {
                add(AgentGoalKind.JOIN_SECT)
            } else {
                add(AgentGoalKind.SUPPLANT_RIVAL, "player")
            }
            else -> add(AgentGoalKind.CULTIVATE)
        }
        if (rel.meter <= -60 && vengeance >= 60) add(AgentGoalKind.SEEK_REVENGE, "player")
        if (rel.meter >= 70) add(AgentGoalKind.PROTECT_PLAYER, "player")
        if (greed >= 70) add(AgentGoalKind.AMASS_WEALTH)
        if (rel.age >= 70 && ambition < 40) add(AgentGoalKind.RETIRE)
        if (goals.isEmpty()) add(AgentGoalKind.CULTIVATE)
        return goals
    }

    // ------------------------------------------------------------ action effects

    private data class ActionOutcome(
        val meterDelta: Int = 0,
        val wealthDelta: Long = 0L,
        val dangerDelta: Int = 0,
        val momentumDelta: Int = 0,
        /** Non-null when the action may surface as a beat (importance >= 2). */
        val beat: BeatSpec? = null
    )

    private data class BeatSpec(val importance: Int)

    private data class BeatCandidate(val entry: ChronicleEntry, val utility: Double)

    private data class GossipCandidate(
        val item: GossipItem,
        val priority: Int,
        val utility: Double
    )

    private data class Candidate(
        val agentId: String,
        val salience: Int,
        val rel: NpcRelationship?,
        val rival: AutonomousRival?
    )

    /**
     * Bounded per-action consequences. Wealth moves are small and the
     * yearly total is clamped again in [tickYear]; no action here can
     * wound or kill the player — harm lands as lost silver and danger.
     */
    private fun applyAction(
        action: NpcActionKind,
        ctx: UtilityContext,
        rng: SeededRNG
    ): ActionOutcome = when (action) {
        NpcActionKind.CULTIVATE -> ActionOutcome(momentumDelta = rng.nextInt(4..8))
        NpcActionKind.TRAIN_DISCIPLE -> ActionOutcome(meterDelta = 2, momentumDelta = 2)
        NpcActionKind.SCHEME -> ActionOutcome(
            meterDelta = -3, dangerDelta = 2, momentumDelta = 1, beat = BeatSpec(2)
        )
        NpcActionKind.AID_PLAYER -> ActionOutcome(
            meterDelta = 6, wealthDelta = rng.nextInt(10..40).toLong(),
            dangerDelta = -1, beat = BeatSpec(2)
        )
        NpcActionKind.HARM_PLAYER -> ActionOutcome(
            meterDelta = -8, wealthDelta = -rng.nextInt(15..60).toLong(),
            dangerDelta = 4, momentumDelta = 2, beat = BeatSpec(if (ctx.powerGap > 30) 3 else 2)
        )
        NpcActionKind.SPREAD_WORD -> ActionOutcome(
            meterDelta = if (ctx.meter >= 0) 1 else -2,
            dangerDelta = if (ctx.meter >= 0) 0 else 1
        )
        NpcActionKind.SEEK_RESOURCE -> ActionOutcome(momentumDelta = 3)
        NpcActionKind.CHALLENGE_RIVAL -> {
            val winChance = (0.5 + ctx.powerGap / 120.0).coerceIn(0.15, 0.85)
            val won = rng.nextBoolean(winChance)
            ActionOutcome(
                meterDelta = if (ctx.isRival) -2 else 0,
                momentumDelta = if (won) 8 else -6,
                dangerDelta = 1,
                beat = BeatSpec(2)
            )
        }
        NpcActionKind.LIE_LOW -> ActionOutcome(momentumDelta = -2)
        NpcActionKind.COURT_ALLY -> ActionOutcome(meterDelta = 4)
        NpcActionKind.GIFT -> ActionOutcome(
            meterDelta = 5, wealthDelta = rng.nextInt(15..50).toLong(), beat = BeatSpec(2)
        )
        NpcActionKind.REVENGE -> ActionOutcome(
            meterDelta = -12, wealthDelta = -rng.nextInt(30..90).toLong(),
            dangerDelta = 6, momentumDelta = 4, beat = BeatSpec(3)
        )
        NpcActionKind.RECRUIT -> ActionOutcome(momentumDelta = 2)
        NpcActionKind.MIGRATE -> ActionOutcome(meterDelta = -2, momentumDelta = -1)
        NpcActionKind.REPAY_FAVOR -> ActionOutcome(
            meterDelta = 8, wealthDelta = rng.nextInt(20..60).toLong(),
            dangerDelta = -1, beat = BeatSpec(2)
        )
    }

    private fun updatedCooldowns(
        current: Map<String, Int>,
        action: NpcActionKind,
        age: Int
    ): Map<String, Int> {
        val next = current.filterValues { it > age }.toMutableMap()
        val years = when (action) {
            in UtilityScoring.HOSTILE_ACTIONS -> AiTuning.HOSTILE_COOLDOWN_YEARS
            NpcActionKind.CULTIVATE, NpcActionKind.LIE_LOW -> 0
            else -> AiTuning.ACTION_COOLDOWN_YEARS
        }
        if (years > 0) next[action.name] = age + years
        return next
    }

    private fun updatedMomentum(current: Int, delta: Int): Int {
        val decayed = when {
            current > 0 -> (current - MOMENTUM_DECAY_PER_YEAR).coerceAtLeast(0)
            current < 0 -> (current + MOMENTUM_DECAY_PER_YEAR).coerceAtMost(0)
            else -> 0
        }
        return (decayed + delta).coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
    }

    /**
     * Telegraphs the next big move for the UI: when this year was spent
     * preparing (cultivating, scheming, gathering) and a strike/help
     * action already scores high, that action becomes the intent. A fired
     * or stale intent (older than [AiTuning.INTENT_MAX_YEARS]) clears.
     */
    private fun nextIntent(
        agent: NpcAgentState,
        action: NpcActionKind,
        scores: Map<NpcActionKind, Double>,
        age: Int
    ): Pair<String, Int> {
        if (agent.intent.isNotEmpty() && agent.intent == action.name) return "" to 0
        val preparatory = action in PREPARATORY_ACTIONS
        if (preparatory) {
            val telegraphed = TELEGRAPHED_ACTIONS
                .filter { (scores[it] ?: Double.NEGATIVE_INFINITY) >= INTENT_SCORE_FLOOR }
                .maxByOrNull { scores[it] ?: Double.NEGATIVE_INFINITY }
            if (telegraphed != null) {
                return if (agent.intent == telegraphed.name) {
                    agent.intent to agent.intentSinceAge
                } else {
                    telegraphed.name to age
                }
            }
        }
        if (agent.intent.isNotEmpty() &&
            age - agent.intentSinceAge < AiTuning.INTENT_MAX_YEARS &&
            !preparatory
        ) {
            return agent.intent to agent.intentSinceAge
        }
        return "" to 0
    }

    // ------------------------------------------------------------ rival silver

    private fun rivalSilverDelta(
        action: NpcActionKind?,
        rng: SeededRNG,
        agentId: String,
        age: Int
    ): Long = when (action) {
        NpcActionKind.SEEK_RESOURCE ->
            rng.fork("ai-npc-silver-$agentId-$age").nextInt(30..80).toLong()
        NpcActionKind.GIFT, NpcActionKind.AID_PLAYER, NpcActionKind.REPAY_FAVOR -> -20L
        else -> 0L
    }

    // ------------------------------------------------------------ estimates

    private fun playerPower(character: Character): Int =
        character.cultivation.realm.order * 20 + character.stats.strength / 4

    private fun npcPower(rel: NpcRelationship?, rival: AutonomousRival?): Int = when {
        rival != null -> rival.powerScore
        rel != null -> rel.cultivationRealm.order * 20 + (rel.age / 10).coerceAtMost(10)
        else -> 20
    }

    /** How tempting the player looks as a target/patron this year, 0..100. */
    private fun opportunity(character: Character): Int {
        val wealthTier = when {
            character.stats.wealth >= 1000L -> 40
            character.stats.wealth >= 400L -> 25
            character.stats.wealth >= 150L -> 12
            else -> (character.stats.wealth / 25L).toInt()
        }
        return (character.stats.reputation.coerceIn(0, 100) / 2 + wealthTier)
            .coerceIn(0, 100)
    }

    // ------------------------------------------------------------ text

    private fun chronicleEntry(
        age: Int,
        actorId: String,
        action: NpcActionKind,
        name: String,
        importance: Int
    ): ChronicleEntry {
        val (en, ar, zh) = when (action) {
            NpcActionKind.SCHEME -> Triple(
                "$name has been quietly moving pieces against you.",
                "$name يحرّك الخيوط ضدك في الخفاء.",
                "${name}暗中布局，处处针对你。"
            )
            NpcActionKind.AID_PLAYER -> Triple(
                "$name stood by you when it mattered.",
                "$name وقف إلى جانبك حين احتجته.",
                "${name}在紧要关头站在你这一边。"
            )
            NpcActionKind.HARM_PLAYER -> Triple(
                "$name struck at your interests and left you poorer.",
                "$name ضرب مصالحك وتركك أفقر مما كنت.",
                "${name}对你的产业下手，让你损失不小。"
            )
            NpcActionKind.CHALLENGE_RIVAL -> Triple(
                "$name issued a public challenge and made the Jianghu take notice.",
                "$name أطلق تحدّيًا علنيًا ولفت أنظار الجيانغهو.",
                "${name}公开下战书，江湖为之侧目。"
            )
            NpcActionKind.GIFT -> Triple(
                "$name sent you a gift, no strings attached.",
                "$name أرسل إليك هدية دون مقابل.",
                "${name}送来一份礼物，不求回报。"
            )
            NpcActionKind.REVENGE -> Triple(
                "$name finally collected an old grudge, in full.",
                "$name اقتصّ أخيرًا لضغينة قديمة، بالكامل.",
                "${name}终于把一笔旧账，连本带利讨了回来。"
            )
            NpcActionKind.REPAY_FAVOR -> Triple(
                "$name repaid an old favor with interest.",
                "$name ردّ معروفًا قديمًا وزاد عليه.",
                "${name}报答了当年的恩情，还添了几分。"
            )
            else -> Triple(
                "$name made a move the Jianghu noticed.",
                "$name قام بخطوة لاحظها الجيانغهو.",
                "${name}的举动引起了江湖的注意。"
            )
        }
        return ChronicleEntry(
            age = age,
            kind = "NPC_${action.name}",
            actorId = actorId,
            textEn = en, textAr = ar, textZh = zh,
            importance = importance
        )
    }

    private fun goalChronicleEntry(
        age: Int,
        actorId: String,
        goal: AgentGoalKind,
        name: String
    ): ChronicleEntry {
        val (en, ar, zh) = when (goal) {
            AgentGoalKind.SEEK_REVENGE, AgentGoalKind.AVENGE_KIN -> Triple(
                "$name considers the old grudge settled at last.",
                "$name يعتبر الضغينة القديمة منتهية أخيرًا.",
                "${name}认为那笔旧账终于结清了。"
            )
            AgentGoalKind.REPAY_DEBT -> Triple(
                "$name considers the debt to you fully repaid.",
                "$name يعتبر دينه لك قد سُدّد بالكامل.",
                "${name}认为欠你的情分已经还清。"
            )
            AgentGoalKind.PROTECT_PLAYER -> Triple(
                "$name has watched over you for years and can finally rest.",
                "$name سهر على حمايتك سنوات ويمكنه أخيرًا أن يرتاح.",
                "${name}多年暗中护你，如今终于可以安心。"
            )
            else -> Triple(
                "$name reached a long-held goal.",
                "$name بلغ هدفًا طال سعيه إليه.",
                "${name}达成了多年夙愿。"
            )
        }
        return ChronicleEntry(
            age = age,
            kind = "NPC_GOAL_${goal.name}",
            actorId = actorId,
            textEn = en, textAr = ar, textZh = zh,
            importance = 2
        )
    }

    private fun gossipSeed(
        character: Character,
        agent: NpcAgentState,
        name: String,
        meter: Int,
        rng: SeededRNG
    ): GossipItem {
        val positive = meter >= 0
        val cunning = UtilityScoring.axis(agent.personality, PersonalityAxis.CUNNING)
        val (en, ar, zh) = if (positive) {
            Triple(
                "$name speaks well of ${character.name} in the teahouses of ${character.location.cityEn}.",
                "$name يذكر ${character.name} بخير في مقاهي ${character.location.cityAr}.",
                "${name}在${character.location.cityZh}的茶馆里为${character.name}说好话。"
            )
        } else {
            Triple(
                "$name has been poisoning ${character.name}'s name in ${character.location.cityEn}.",
                "$name يشوّه سمعة ${character.name} في ${character.location.cityAr}.",
                "${name}在${character.location.cityZh}四处败坏${character.name}的名声。"
            )
        }
        return GossipItem(
            id = "gossip_ai_${character.id}_${agent.npcId}_${character.currentAge}",
            characterId = character.id,
            contentEn = en, contentAr = ar, contentZh = zh,
            type = if (cunning >= 65) GossipType.EXAGGERATED else GossipType.TRUE,
            sentiment = if (positive) GossipSentiment.POSITIVE else GossipSentiment.NEGATIVE,
            originCity = character.location.cityEn,
            spreadCount = rng.nextInt(2..5),
            createdAge = character.currentAge
        )
    }

    companion object {
        const val RIVAL_ID_PREFIX = "rival:"
        const val MIN_TICK_AGE = 6
        const val MAX_WEALTH_DELTA_PER_YEAR = 300L
        const val MAX_DANGER_DELTA_PER_YEAR = 10
        const val MAX_GOSSIP_SEEDS_PER_YEAR = 2

        // Phase 2 kin rules: spouse/child roster reservation and the
        // minor-kin action gates in tickYear.
        const val MAX_RESERVED_KIN = 6
        const val MINOR_KIN_NO_ACTION_AGE = 12
        const val MINOR_KIN_HOSTILE_VETO_MAX_AGE = 17
        private val KIN_TYPES = setOf(
            RelationshipType.SPOUSE, RelationshipType.CHILD
        )

        private const val RIVAL_BASE_SALIENCE = 60
        private const val MIGRATE_DORMANT_YEARS = 3
        private const val MOMENTUM_DECAY_PER_YEAR = 3
        private const val GRAVE_VALENCE_DECAY_PER_YEAR = 1
        private const val REVENGE_MEMORY_COOLING = 25
        private const val INTENT_SCORE_FLOOR = 45.0

        private val AMBITION = PersonalityAxis.AMBITION
        private val COMPASSION = PersonalityAxis.COMPASSION
        private val CUNNING = PersonalityAxis.CUNNING
        private val PRIDE = PersonalityAxis.PRIDE
        private val LOYALTY = PersonalityAxis.LOYALTY
        private val VENGEANCE = PersonalityAxis.VENGEANCE
        private val GREED = PersonalityAxis.GREED

        private val PREPARATORY_ACTIONS = setOf(
            NpcActionKind.CULTIVATE, NpcActionKind.SCHEME, NpcActionKind.SEEK_RESOURCE
        )
        private val TELEGRAPHED_ACTIONS = listOf(
            NpcActionKind.REVENGE, NpcActionKind.HARM_PLAYER,
            NpcActionKind.CHALLENGE_RIVAL, NpcActionKind.AID_PLAYER,
            NpcActionKind.GIFT, NpcActionKind.REPAY_FAVOR
        )
        private val PLAYER_FACING_GOALS = setOf(
            AgentGoalKind.SEEK_REVENGE, AgentGoalKind.AVENGE_KIN,
            AgentGoalKind.REPAY_DEBT, AgentGoalKind.PROTECT_PLAYER
        )
        private val GOSSIP_BEAT_KINDS = setOf(
            "NPC_SCHEME", "NPC_REVENGE", "NPC_AID_PLAYER", "NPC_GIFT"
        )

        fun rivalAgentId(rivalId: String): String = RIVAL_ID_PREFIX + rivalId
    }
}
