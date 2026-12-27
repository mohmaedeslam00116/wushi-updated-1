package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 1, WP0): persistent agents for NPCs and sects.
 *
 * An [NpcAgentState] gives a named NPC a stable personality, a short list
 * of long-term goals, and a capped memory of deeds it witnessed or suffered,
 * so the same person can pursue the player (or avoid them) across decades
 * instead of being re-rolled every year. A [SectAgentState] does the same
 * for a sect: doctrine, slow-moving institutional stats, and one strategic
 * move at a time.
 *
 * Everything has safe defaults so old saves load unchanged (Moshi fills
 * missing fields from defaults). Caps live on [AiCoreState]; tuning weights
 * live in the engine layer (AiTuning), never here — this file is contracts
 * only, no behavior.
 *
 * Map keys are enum names ([PersonalityAxis.name] for personality/doctrine,
 * [NpcActionKind.name] / [SectMoveKind.name] for cooldowns) so adding a new
 * axis or action later never breaks an old save.
 */

/** Stable character axes, each scored 0..100 in [NpcAgentState.personality]. */
enum class PersonalityAxis { AMBITION, COMPASSION, CUNNING, PRIDE, LOYALTY, VENGEANCE, GREED }

/** Long-term pursuits an NPC agent can hold (max [AiCoreState.MAX_GOALS_PER_AGENT]). */
enum class AgentGoalKind {
    CULTIVATE, SEEK_REVENGE, REPAY_DEBT, PROTECT_PLAYER, SUPPLANT_RIVAL,
    JOIN_SECT, AMASS_WEALTH, FIND_MASTER, AVENGE_KIN, RETIRE, COURT_ALLY
}

/** One yearly action an NPC agent can take; also the vocabulary of [NpcAgentState.intent]. */
enum class NpcActionKind {
    CULTIVATE, TRAIN_DISCIPLE, SCHEME, AID_PLAYER, HARM_PLAYER, SPREAD_WORD,
    SEEK_RESOURCE, CHALLENGE_RIVAL, LIE_LOW, COURT_ALLY, GIFT, REVENGE,
    RECRUIT, MIGRATE, REPAY_FAVOR
}

/**
 * One remembered deed (see [DeedRecord] in the ledger). [valence] is
 * -100 (unforgivable) .. +100 (life-debt gratitude) from this NPC's point of
 * view; [salience] is 0..100 and decays with age until the memory is dropped.
 */
@JsonClass(generateAdapter = true)
data class AgentMemory(
    val deedId: String = "",
    val kind: DeedKind = DeedKind.NEUTRAL,
    val valence: Int = 0,
    val salience: Int = 0,
    /** Player age when the deed happened / was learned of. */
    val age: Int = 0,
    /** Who the memory is about (npcId, sectId, or "player"). */
    val subjectId: String = ""
)

@JsonClass(generateAdapter = true)
data class AgentGoal(
    val kind: AgentGoalKind = AgentGoalKind.CULTIVATE,
    /** npcId / sectId the goal points at; empty for self-directed goals. */
    val targetId: String = "",
    /** 0..100; at 100 the goal completes and is replaced. */
    val progress: Int = 0,
    val createdAge: Int = 0,
    /** Player age by which the goal lapses; -1 = no deadline. */
    val deadlineAge: Int = -1
)

@JsonClass(generateAdapter = true)
data class NpcAgentState(
    val npcId: String = "",
    /** [PersonalityAxis.name] -> 0..100. Missing axes read as neutral (50). */
    val personality: Map<String, Int> = emptyMap(),
    val goals: List<AgentGoal> = emptyList(),
    val memories: List<AgentMemory> = emptyList(),
    /** [NpcActionKind.name] of the last action taken; empty = never acted. */
    val lastAction: String = "",
    /** Player age of [lastAction]; -1 = never acted. */
    val lastActionAge: Int = -1,
    /** [NpcActionKind.name] -> player age until which the action is blocked. */
    val actionCooldowns: Map<String, Int> = emptyMap(),
    /** Recent cultivation/power trend, -100..100; feeds utility scoring. */
    val powerMomentum: Int = 0,
    /** Consecutive years spent off-stage; dormant agents tick cheaply. */
    val dormantYears: Int = 0,
    /**
     * Hinted intention shown in UI: an [NpcActionKind.name] the agent is
     * visibly preparing, or empty when nothing is telegraphed.
     */
    val intent: String = "",
    /** Player age when [intent] was set; 0 = no intent. */
    val intentSinceAge: Int = 0
)

/** One yearly strategic move a sect agent can make. */
enum class SectMoveKind {
    RECRUIT, EXPAND_TERRITORY, FORGE_ALLIANCE, BREAK_ALLIANCE, RAID_RIVAL,
    PURGE_CORRUPTION, HOST_TOURNAMENT, COURT_PLAYER, SANCTION_PLAYER,
    SEEK_RELIC, LIE_LOW, DECLARE_WAR, MAKE_PEACE, RAISE_TAXES, LOWER_TAXES
}

@JsonClass(generateAdapter = true)
data class SectAgentState(
    val sectId: String = "",
    /** [PersonalityAxis.name] -> 0..100 institutional doctrine. Missing = 50. */
    val doctrine: Map<String, Int> = emptyMap(),
    /** sectId this sect is currently scheming against / courting; empty = none. */
    val ambitionTargetId: String = "",
    /** [SectMoveKind.name] of the last move made; empty = never moved. */
    val lastMove: String = "",
    /** Player age of [lastMove]; -1 = never moved. */
    val lastMoveAge: Int = -1,
    /** [SectMoveKind.name] -> player age until which the move is blocked. */
    val moveCooldowns: Map<String, Int> = emptyMap(),
    /** 0..100 — how much of the sect's attention is fixed on the player. */
    val playerAttention: Int = 0,
    /** Institutional stats, each 0..100, drifting slowly year to year. */
    val power: Int = 50,
    val wealth: Int = 50,
    val aggression: Int = 50,
    val stability: Int = 50,
    val influence: Int = 50
)
