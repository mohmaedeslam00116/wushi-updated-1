package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 2, WP0): family / clan agents and kin links.
 *
 * A [FamilyAgentState] is the household behind one or more named NPCs:
 * it outlives its head, holds a stance toward the player, remembers
 * deeds done to its kin ([AgentMemory], same type NPC agents use), and
 * makes one strategic move a year. [KinLink] ties a (possibly young)
 * NPC to the family and parents they inherit memories and grudges from,
 * so a child can come of age already owing — or being owed — something.
 *
 * Contracts only, no behavior (FamilyAgentEngine / MarriageAndHeirEngine
 * in core:engine own that). Everything except the identity field has a
 * safe default so old saves load unchanged (Moshi fills missing fields
 * from defaults) and this state rides inside AiCoreState in
 * expansionJson — no Room migration. Persisted math is Int-only.
 * Scales: stance / reputation -100..100; honor / resources / cohesion
 * 0..100; doctrine values 0..100 keyed by [PersonalityAxis.name].
 * [FamilyAgentState.lastMove] is a [FamilyMoveKind.name] string (not the
 * enum) so a future move kind never breaks an old save; regionId is a
 * canonical [RegionId.name] (legacy names are canonicalized on sanitize,
 * unknown regions read as "").
 */

/** One yearly strategic move a family agent can make. */
enum class FamilyMoveKind {
    SEEK_MARRIAGE_ALLIANCE, DEMAND_COMPENSATION, AVENGE_KIN, OFFER_AID,
    EXPAND_TRADE, FEUD_RAID, RECONCILE, RAISE_HEIR, LIE_LOW
}

@JsonClass(generateAdapter = true)
data class FamilyAgentState(
    val familyId: String,
    /** npcId of the current head; empty = headless / not yet materialized. */
    val headNpcId: String = "",
    val surname: String = "",
    /** Canonical [RegionId.name]; empty = no fixed seat. */
    val regionId: String = "",
    /** Sect the family is attached to; empty = unaffiliated. */
    val sectId: String = "",
    /** npcIds, capped at [AiCoreState.MAX_FAMILY_MEMBERS], sorted. */
    val memberIds: List<String> = emptyList(),
    val heirNpcId: String = "",
    val heirName: String = "",
    /** Player age when the heir was born; -1 = no heir / unknown. */
    val heirBornAge: Int = -1,
    /** [PersonalityAxis.name] -> 0..100 household doctrine. Missing = 50. */
    val doctrine: Map<String, Int> = emptyMap(),
    /** -100 (blood feud) .. +100 (sworn kin by marriage) toward the player. */
    val stanceToPlayer: Int = 0,
    /** 0..100 — face / standing the family will spend to defend. */
    val honor: Int = 50,
    /** 0..100 — silver, land, and hands the family can mobilize. */
    val resources: Int = 50,
    /** 0..100 — how united the household is behind its head. */
    val cohesion: Int = 50,
    /** -100..100 public reputation, independent of stance to the player. */
    val reputation: Int = 0,
    /** Capped at [AiCoreState.MAX_FAMILY_MEMORIES]. */
    val memories: List<AgentMemory> = emptyList(),
    /** Capped at [AiCoreState.MAX_GOALS_PER_AGENT], like NPC agents. */
    val goals: List<AgentGoal> = emptyList(),
    /** familyIds allied by marriage / oath, sorted. */
    val alliedFamilyIds: List<String> = emptyList(),
    /** familyIds under open feud, sorted. Feud wins over alliance. */
    val feudFamilyIds: List<String> = emptyList(),
    /** [FamilyMoveKind.name] of the last move; empty = never moved. */
    val lastMove: String = "",
    /** Player age of [lastMove]; -1 = never moved. */
    val lastMoveAge: Int = -1,
    /** [FamilyMoveKind.name] -> player age until which the move is blocked. */
    val moveCooldowns: Map<String, Int> = emptyMap(),
    /** Player age the family entered the simulation. */
    val foundedAge: Int = 0,
    /** Consecutive years off-stage; dormant families tick cheaply. */
    val dormantYears: Int = 0
)

/**
 * How one NPC descends into the simulation's memory: which family claims
 * them, who their parents are, and which deed ids they inherit (valence
 * and salience are scaled at inheritance time, see AiTuning). A link
 * matures when the NPC comes of age ([maturedAge] stamped); until then
 * it is a promise the world keeps, not an agent.
 */
@JsonClass(generateAdapter = true)
data class KinLink(
    val npcId: String,
    /** Owning [FamilyAgentState.familyId]; empty = unclaimed kin. */
    val familyId: String = "",
    /** Parent npcIds (0..2 normally, capped on sanitize), sorted. */
    val parentNpcIds: List<String> = emptyList(),
    /** Deed ids whose memories this NPC inherits, sorted. */
    val inheritedDeedIds: List<String> = emptyList(),
    /** Player age the link matured (heir came of age); -1 = not yet. */
    val maturedAge: Int = -1
)
