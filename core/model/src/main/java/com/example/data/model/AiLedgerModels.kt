package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 1, WP0): the deed ledger and the root AI state.
 *
 * Every notable act — by the player or by an agent — is written once as a
 * [DeedRecord]. NPC memories ([AgentMemory]), audience reputation, gossip
 * spread, and scheduled consequences all derive from that single record, so
 * the world reacts to what actually happened instead of to re-rolled dice.
 * [DirectorState] paces how often emergent beats may surface, and
 * [ChronicleEntry] is the permanent, player-readable history of it all.
 *
 * Everything has safe defaults so old saves load unchanged (Moshi fills
 * missing fields from defaults). [AiCoreState] rides inside
 * CharacterExpansionState, so no Room migration is needed. This file is
 * contracts only; behavior and tuning live in the engine layer.
 */

/** What kind of act a [DeedRecord] / [AgentMemory] describes. */
enum class DeedKind {
    RESCUE, MERCY, BETRAYAL, THEFT, MURDER, DUEL_WIN, DUEL_LOSS, GENEROSITY,
    OATH_KEPT, OATH_BROKEN, SECT_SERVICE, SECT_DEFIANCE, TEACHING,
    HUMILIATION, CRIME, HELP, HARM, NEUTRAL
}

/**
 * Who hears about a deed and judges it. Stored on [DeedRecord] as
 * [Audience.name] strings and keyed the same way in
 * [AiCoreState.audienceReputation], so new audiences never break old saves.
 */
enum class Audience {
    LOCAL_CITY, PLAYER_SECT, RIGHTEOUS_SECTS, UNORTHODOX_SECTS, MERCHANTS,
    JIANGHU, IMPERIAL_COURT, UNDERWORLD, FAMILY
}

@JsonClass(generateAdapter = true)
data class DeedRecord(
    val id: String = "",
    val kind: DeedKind = DeedKind.NEUTRAL,
    /** Player age when the deed happened. */
    val age: Int = 0,
    /** 0..100 — how grave / glorious the act was, regardless of sign. */
    val severity: Int = 0,
    /** -100 (vile) .. +100 (saintly) as the world at large judges it. */
    val valence: Int = 0,
    /** npcIds who saw it happen and may carry an [AgentMemory] of it. */
    val witnessIds: List<String> = emptyList(),
    /** [Audience.name] values that have heard of it. */
    val audiences: List<String> = emptyList(),
    val sectId: String = "",
    val regionId: String = "",
    /** 0..100 — how far word of it has travelled. */
    val spread: Int = 0,
    /** Linked rumor id in the living-world layer; empty = no rumor yet. */
    val gossipId: String = "",
    /** True once its consequences have fully played out. */
    val settled: Boolean = false,
    /** Who did it: "player", an npcId, or a sectId. */
    val actorId: String = "player",
    /** Who it was done to: "player", an npcId, or a sectId; empty = nobody. */
    val targetId: String = "",
    /** "WITNESSED", "RUMORED", or "SECRET" — how knowable the deed is. */
    val visibility: String = "WITNESSED"
)

/**
 * A consequence queued to land in a future year (revenge visit, debt
 * collection, sect sanction...). [kind] is a template id resolved by the
 * engine; deferrals let the director push it back instead of dropping it.
 */
@JsonClass(generateAdapter = true)
data class ScheduledConsequence(
    val id: String = "",
    val deedId: String = "",
    /** Consequence template id, e.g. "REVENGE_VISIT". */
    val kind: String = "",
    /** Who will carry it out: "player", an npcId, or a sectId. */
    val actorId: String = "",
    /** Player age at which it comes due. */
    val dueAge: Int = 0,
    val createdAge: Int = 0,
    /** How many times the director has pushed [dueAge] back. */
    val deferrals: Int = 0,
    val fired: Boolean = false
)

/**
 * Pacing state for emergent beats: [tension] (0..100) rises with conflict
 * and falls in quiet years, and the director only surfaces a beat when the
 * band, cooldowns, and category gaps all allow it.
 */
@JsonClass(generateAdapter = true)
data class DirectorState(
    val tension: Int = 0,
    /** Player age an emergent beat last surfaced; -100 = never. */
    val lastEmergentAge: Int = -100,
    /** Beat category -> player age it last fired, for variety gaps. */
    val categoryLastFiredAge: Map<String, Int> = emptyMap(),
    /** Consecutive years with no emergent beat. */
    val quietYears: Int = 0,
    /** Player age of the last crisis beat; -100 = never. */
    val lastCrisisAge: Int = -100,
    /** Player age of the last relief beat; -100 = never. */
    val lastReliefAge: Int = -100
)

/** One permanent, trilingual line in the life chronicle. */
@JsonClass(generateAdapter = true)
data class ChronicleEntry(
    val age: Int = 0,
    /** Entry category, e.g. "DEED", "SECT_WAR", "REVENGE". */
    val kind: String = "",
    val actorId: String = "",
    val deedId: String = "",
    val textEn: String = "",
    val textAr: String = "",
    val textZh: String = "",
    /** 1 = tavern talk, 3 = shakes the Jianghu. */
    val importance: Int = 1
)

/**
 * Root of the AI core, persisted inside CharacterExpansionState.
 * [diplomacy] keys are "sectA|sectB" (ids sorted) with values -100..100.
 * [audienceReputation] keys are [Audience.name] with values -100..100.
 * All lists are capped (see companion) so a 200-year life cannot bloat
 * the save; the engine enforces the caps, this file only declares them.
 */
@JsonClass(generateAdapter = true)
data class AiCoreState(
    val aiVersion: Int = 1,
    val npcAgents: List<NpcAgentState> = emptyList(),
    val sectAgents: List<SectAgentState> = emptyList(),
    val diplomacy: Map<String, Int> = emptyMap(),
    val deeds: List<DeedRecord> = emptyList(),
    val audienceReputation: Map<String, Int> = emptyMap(),
    val scheduled: List<ScheduledConsequence> = emptyList(),
    val director: DirectorState = DirectorState(),
    val chronicle: List<ChronicleEntry> = emptyList(),
    /** Player age the AI core last ticked; -1 = never (fresh / old save). */
    val lastTickAge: Int = -1,
    /** Consequence/beat template id -> player age it last fired. */
    val templateLastFiredAge: Map<String, Int> = emptyMap(),
    // ---- Phase 2 (WP0): families, markets, law. Additive + defaulted,
    // so a Phase 1 save loads with these empty and seeds on first tick.
    val families: List<FamilyAgentState> = emptyList(),
    val kinLinks: List<KinLink> = emptyList(),
    val markets: List<MarketState> = emptyList(),
    val wanted: List<WantedRecord> = emptyList(),
    val crimeCases: List<CrimeCase> = emptyList(),
    // ---- Phase 3 (WP0): territory, disasters, population, eras,
    // world history. Additive + defaulted, so a Phase 2 save loads
    // with these empty/default and seeds on first tick.
    val territories: List<TerritoryState> = emptyList(),
    val disasters: List<DisasterState> = emptyList(),
    val populations: List<RegionPopulation> = emptyList(),
    val era: EraState = EraState(),
    val eraHistory: List<EraRecord> = emptyList(),
    val worldHistory: List<WorldHistoryEntry> = emptyList(),
    val migrations: List<MigrationRecord> = emptyList()
) {
    companion object {
        const val MAX_NPC_AGENTS = 40
        const val MAX_SECT_AGENTS = 9
        const val MAX_DEEDS = 40
        const val MAX_SCHEDULED = 24
        const val MAX_CHRONICLE = 80
        const val MAX_MEMORIES_PER_AGENT = 12
        const val MAX_GOALS_PER_AGENT = 3
        const val MAX_FAMILIES = 8
        const val MAX_FAMILY_MEMBERS = 12
        const val MAX_FAMILY_MEMORIES = 8
        const val MAX_KIN_LINKS = 24
        // Phase 3: one market per active region (5 -> 8 regions).
        const val MAX_MARKETS = 8
        // Wanted records are keyed per region + authority, so the cap
        // scales with the region count: 15 for 5 regions (3 each)
        // becomes 24 for 8 regions, keeping the same headroom.
        const val MAX_WANTED_RECORDS = 24
        const val MAX_CRIME_CASES = 12
        // ---- Phase 3 caps: one territory / population entry per
        // active region (8); the rest bound concurrent calamity,
        // remembered eras, and the append-only world ledgers.
        const val MAX_TERRITORIES = 8
        const val MAX_ACTIVE_DISASTERS = 3
        const val MAX_POPULATIONS = 8
        const val MAX_ERA_HISTORY = 12
        const val MAX_WORLD_HISTORY = 160
        const val MAX_MIGRATIONS = 40
        /** Regions under open contest at once, world-wide. */
        const val MAX_WARS_SIMULTANEOUS = 3
    }
}
