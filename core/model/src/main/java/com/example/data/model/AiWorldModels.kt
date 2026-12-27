package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 3, WP0): territory, disasters, population,
 * eras, and the permanent world history they leave behind.
 *
 * Phase 1/2 made people, sects, families, markets, and law remember;
 * Phase 3 gives the land itself a state. One [TerritoryState] and one
 * [RegionPopulation] per canonical region ([RegionId.activeRegions],
 * so at most [AiCoreState.MAX_TERRITORIES] /
 * [AiCoreState.MAX_POPULATIONS]), a handful of concurrent
 * [DisasterState]s, one current [EraState] over a capped
 * [EraRecord] history, and two append-only ledgers —
 * [WorldHistoryEntry] (what happened to the world) and
 * [MigrationRecord] (who moved because of it).
 *
 * Contracts only, no behavior (the Phase 3 engines in core:engine own
 * that; their effect types live in AiWorldEffects.kt there because
 * they carry gossip seeds). Kinds/phases are stored as String
 * vocabulary ([DisasterKind.name], [DisasterPhase.name],
 * [EraKind.name]) so a future value never breaks an old save — the
 * sanitizer whitelists them. Every field has a safe default so old
 * saves load unchanged (Moshi fills missing fields from defaults);
 * state rides inside AiCoreState in expansionJson — no Room
 * migration. Persisted math is Int-only.
 *
 * Age stamps are player-age based. Across a generation AiCoreEngine
 * rebases them onto the heir's scale (see heirAi): functional
 * past/future stamps keep their distance from "now", and history /
 * era / disaster start ages shift by the same delta, so an event
 * from before the heir's birth reads as a negative age instead of
 * colliding with the heir's own years. Scales: control / exhaustion
 * / safety / law / severity / prosperity / era indices 0..100;
 * populationIndex 20..200 (100 = the region's ordinary headcount).
 */

/** What kind of calamity a [DisasterState] is. Stored as [name]. */
enum class DisasterKind {
    DROUGHT, FLOOD, PLAGUE, MINE_COLLAPSE, FAMINE, HARSH_WINTER
}

/** Where a [DisasterState] is in its life. Stored as [name]. */
enum class DisasterPhase { WARNING, ACTIVE, RECOVERY }

/** The temper of the age. Stored on [EraState] as [name]. */
enum class EraKind { PROSPERITY, TURMOIL, STAGNATION, RECOVERY }

/**
 * Who holds one canonical region and how tightly. [controllerSectId]
 * empty = no sect holds it (local powers / nobody); [control] is how
 * complete that hold is. A non-blank [contestedBySectId] means an
 * open contest for the region (war), wearing both sides down via
 * [warExhaustion]; [truceUntilAge] is the player age until which a
 * settled contest may not reopen (-1 = no truce), and
 * [truceSettledAge] is when that truce was settled (-1 = none;
 * distinct from [lastChangeAge], which only stamps control
 * changing hands). [safety] and
 * [lawStrictness] are the region-level readings the market / law
 * layers consume (route safety, how hard the watch presses).
 */
@JsonClass(generateAdapter = true)
data class TerritoryState(
    /** Canonical [RegionId.name]; one territory per active region. */
    val regionId: String = "",
    /** Sect holding the region; empty = unclaimed. */
    val controllerSectId: String = "",
    /** 0..100 — completeness of the controller's hold. */
    val control: Int = 0,
    /** Sect contesting the region; empty = no open contest. */
    val contestedBySectId: String = "",
    /** 0..100 — war weariness; high values force settlement. */
    val warExhaustion: Int = 0,
    /** Player age a truce runs until; -1 = no truce. */
    val truceUntilAge: Int = -1,
    /** Player age the current truce was settled; -1 = none. */
    val truceSettledAge: Int = -1,
    /** Player age control last changed hands; -1 = never / unknown. */
    val lastChangeAge: Int = -1,
    /** 0..100 — how safe roads and towns are in this region. */
    val safety: Int = 70,
    /** 0..100 — how strictly law is enforced in this region. */
    val lawStrictness: Int = 50
)

/**
 * One unfolding calamity in one region. It is forewarned first
 * ([DisasterPhase.WARNING], stamped [forewarnedAge]), then
 * [DisasterPhase.ACTIVE] for [yearsLeft] more years, then
 * [DisasterPhase.RECOVERY] while the region heals. [severity] scales
 * every effect the disaster engine derives from it.
 */
@JsonClass(generateAdapter = true)
data class DisasterState(
    /** Stable id, unique among active disasters. */
    val id: String = "",
    /** [DisasterKind.name]. */
    val kind: String = "",
    /** Canonical [RegionId.name] the disaster strikes. */
    val regionId: String = "",
    /** 0..100 — how hard it hits. */
    val severity: Int = 0,
    /** [DisasterPhase.name]. */
    val phase: String = "WARNING",
    /** Player age it began (may be negative after an heir rebase). */
    val startedAge: Int = 0,
    /** Years left in the current phase; 0 = phase ends this tick. */
    val yearsLeft: Int = 0,
    /** Player age the warning signs were read; -1 = unforewarned. */
    val forewarnedAge: Int = -1
)

/**
 * How many people a region holds and how well they live.
 * [populationIndex] is relative (100 = ordinary headcount for that
 * region), so migration, disaster, and war move the index instead of
 * tracking absolute souls. [lastMigrationAge] paces migration flows
 * (-100 = never / long ago). [disasterCooldownUntilAge] is the
 * persisted post-disaster spawn cooldown (-1 = none), so pruning
 * the DISASTER_ENDED history line cannot resurrect spawning.
 */
@JsonClass(generateAdapter = true)
data class RegionPopulation(
    /** Canonical [RegionId.name]; one entry per active region. */
    val regionId: String = "",
    /** 20..200 — headcount index, 100 = ordinary. */
    val populationIndex: Int = 100,
    /** 0..100 — how well the region's people live. */
    val prosperity: Int = 50,
    /** Player age households last moved in/out; -100 = never. */
    val lastMigrationAge: Int = -100,
    /** Player age disaster spawning may resume; -1 = no cooldown. */
    val disasterCooldownUntilAge: Int = -1
)

/**
 * The current era: a decades-long temper over the whole world.
 * [startedAge] / [endsAge] bound it on the player-age scale
 * ([endsAge] -1 = not yet scheduled to end); [nameSeed] lets the
 * presentation layer name the era deterministically without storing
 * prose here. [turmoilIndex] / [prosperityIndex] are the readings
 * the era engine moves and other engines consume.
 */
@JsonClass(generateAdapter = true)
data class EraState(
    /** [EraKind.name]. */
    val kind: String = "PROSPERITY",
    /** Player age the era began (may be negative after heir rebase). */
    val startedAge: Int = 0,
    /** Player age the era is due to end; -1 = open-ended. */
    val endsAge: Int = -1,
    /** Deterministic seed for the era's displayed name. */
    val nameSeed: Int = 0,
    /** 0..100 — unrest across the world. */
    val turmoilIndex: Int = 0,
    /** 0..100 — abundance across the world. */
    val prosperityIndex: Int = 50
)

/** A finished era, kept so the world's past ages stay readable. */
@JsonClass(generateAdapter = true)
data class EraRecord(
    /** [EraKind.name]. */
    val kind: String = "",
    /** Player age it began (may be negative after heir rebase). */
    val startedAge: Int = 0,
    /** Player age it ended (may be negative after heir rebase). */
    val endedAge: Int = 0,
    /** Seed its displayed name was derived from. */
    val nameSeed: Int = 0
)

/**
 * One permanent, trilingual line of world history — the land's
 * counterpart to [ChronicleEntry]. [kind] is free String vocabulary
 * (e.g. "TERRITORY_TAKEN", "DISASTER_STARTED", "ERA_TURNED") so new
 * event kinds never break old saves; [eraKind] records the temper of
 * the age it happened in ([EraKind.name], empty = unrecorded).
 * [importance] 3 entries are permanent: the sanitizer's prune keeps
 * them ahead of everything else.
 */
@JsonClass(generateAdapter = true)
data class WorldHistoryEntry(
    /** Player age it happened (may be negative after heir rebase). */
    val age: Int = 0,
    /** Event kind vocabulary, e.g. "TERRITORY_TAKEN". */
    val kind: String = "",
    /** Canonical [RegionId.name]; empty = world-wide / unrecorded. */
    val regionId: String = "",
    /** Who caused it: a sectId / familyId / "player"; empty = none. */
    val actorId: String = "",
    /** [EraKind.name] at the time; empty = unrecorded. */
    val eraKind: String = "",
    val textEn: String = "",
    val textAr: String = "",
    val textZh: String = "",
    /** 1 = local talk, 2 = regional news, 3 = permanent history. */
    val importance: Int = 1
)

/**
 * One movement of households between regions. [familyId] names the
 * house that moved when a known family is the mover; empty =
 * anonymous households. [reason] is String vocabulary (e.g.
 * "DISASTER", "WAR", "PROSPERITY") so new causes never break saves.
 */
@JsonClass(generateAdapter = true)
data class MigrationRecord(
    /** Player age it happened (may be negative after heir rebase). */
    val age: Int = 0,
    /** Canonical [RegionId.name] households left. */
    val fromRegionId: String = "",
    /** Canonical [RegionId.name] households settled in. */
    val toRegionId: String = "",
    /** Moving house, when known; empty = anonymous households. */
    val familyId: String = "",
    /** Households that moved. */
    val households: Int = 0,
    /** Cause vocabulary, e.g. "DISASTER" / "WAR" / "PROSPERITY". */
    val reason: String = ""
)

/**
 * Per-region deltas a Phase 3 engine asks the market / law layers to
 * fold into their next tick. NOT persisted — an engine-boundary type
 * only, so it carries no Moshi adapter. Keys are canonical
 * [RegionId.name] strings; a missing region means no adjustment.
 * All maps default empty: no news is no change.
 */
data class AiWorldAdjustments(
    /** Region -> price delta in percent (war / disaster scarcity). */
    val priceDeltaPercent: Map<String, Int> = emptyMap(),
    /** Region -> grain supply index delta (drought / famine). */
    val grainSupplyDelta: Map<String, Int> = emptyMap(),
    /** Region -> herb supply index delta (plague demand, floods). */
    val herbSupplyDelta: Map<String, Int> = emptyMap(),
    /** Region -> route-safety delta (war, banditry, recovery). */
    val routeSafetyDelta: Map<String, Int> = emptyMap(),
    /** Region -> tax percent delta (new controller, war levy). */
    val taxDelta: Map<String, Int> = emptyMap(),
    /** Region -> law-strictness delta (crackdown / collapse). */
    val lawStrictnessDelta: Map<String, Int> = emptyMap()
)
