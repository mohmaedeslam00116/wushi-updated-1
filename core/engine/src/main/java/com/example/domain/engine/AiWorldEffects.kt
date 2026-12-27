package com.example.domain.engine

import com.example.data.model.AiWorldAdjustments
import com.example.data.model.GossipItem
import com.example.data.model.WorldHistoryEntry

/**
 * What one yearly Phase 3 world tick did (WP0 contracts). Mirrors
 * the Phase 2 effects shape ([AiFamilyEffects] / [AiMarketEffects]):
 * [gossipSeeds] are NOT stored on the character — the caller merges
 * them via [AiCoreEngine.mergeGossip] exactly once; [historyEntries]
 * are the [WorldHistoryEntry] lines the tick appended to
 * expansion.ai.worldHistory (already capped there, importance-aware);
 * [adjustments] are the per-region deltas the market / law layers
 * fold into their next tick; [salientCount] is how many of the
 * tick's beats surfaced to the player (the rest is history + gossip
 * only). State changes themselves are already applied to the
 * returned character — do NOT re-apply anything reported here.
 *
 * These types live in core:engine (not beside the persisted models)
 * because they carry gossip seeds across the engine boundary, the
 * same split Phase 2 used.
 */

/** Territory / war tick outcome (control shifts, truces, contests). */
data class AiTerritoryEffects(
    val gossipSeeds: List<GossipItem> = emptyList(),
    val historyEntries: List<WorldHistoryEntry> = emptyList(),
    val adjustments: AiWorldAdjustments = AiWorldAdjustments(),
    val salientCount: Int = 0
)

/** Disaster tick outcome (warnings, strikes, recoveries). */
data class AiDisasterEffects(
    val gossipSeeds: List<GossipItem> = emptyList(),
    val historyEntries: List<WorldHistoryEntry> = emptyList(),
    val adjustments: AiWorldAdjustments = AiWorldAdjustments(),
    val salientCount: Int = 0
)

/** Population / migration tick outcome (households on the move). */
data class AiMigrationEffects(
    val gossipSeeds: List<GossipItem> = emptyList(),
    val historyEntries: List<WorldHistoryEntry> = emptyList(),
    val adjustments: AiWorldAdjustments = AiWorldAdjustments(),
    val salientCount: Int = 0
)

/** Era tick outcome (index drift, era turns). */
data class AiEraEffects(
    val gossipSeeds: List<GossipItem> = emptyList(),
    val historyEntries: List<WorldHistoryEntry> = emptyList(),
    val adjustments: AiWorldAdjustments = AiWorldAdjustments(),
    val salientCount: Int = 0
)
