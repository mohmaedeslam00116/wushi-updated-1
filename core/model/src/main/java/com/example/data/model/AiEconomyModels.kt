package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 2, WP0): regional markets.
 *
 * One [MarketState] per canonical region ([RegionId.activeRegions], so
 * at most [AiCoreState.MAX_MARKETS]). Prices are permille indices
 * (1000 = base price, clamped 400..2500 by AiTuning) keyed by
 * [Commodity.name] strings so a future commodity never breaks an old
 * save; supply / demand are 0..100 indices on the same keys. This is
 * where sect moves finally land: AiSectEffects.priceDeltaPercent and
 * regionSafetyDelta (computed but unapplied in Phase 1) feed the market
 * tick, and [controllingSectId] / [taxPercent] say who skims the trade.
 *
 * Contracts only, no behavior (MarketEngine in core:engine owns that).
 * Everything except the identity field has a safe default so old saves
 * load unchanged; state rides inside AiCoreState in expansionJson — no
 * Room migration. Persisted math is Int-only (silver amounts are Long
 * at the engine boundary, never stored here).
 */

/** Trade goods with a regional price. Map keys are [Commodity.name]. */
enum class Commodity { GRAIN, HERBS, ORE, WEAPONS }

@JsonClass(generateAdapter = true)
data class MarketState(
    /** Canonical [RegionId.name]; one market per active region. */
    val regionId: String,
    /** [Commodity.name] -> permille price index, 1000 = base, 400..2500. */
    val priceIndex: Map<String, Int> = emptyMap(),
    /** [Commodity.name] -> 0..100 supply index (high = glutted). */
    val supply: Map<String, Int> = emptyMap(),
    /** [Commodity.name] -> 0..100 demand index (high = hungry market). */
    val demand: Map<String, Int> = emptyMap(),
    /** 0..100 — how safe caravans / shoppers are on this region's roads. */
    val routeSafety: Int = 70,
    /** Sect that controls (and taxes) this market; empty = unclaimed. */
    val controllingSectId: String = "",
    /** Percent skimmed by the controlling sect / authorities, 0..50. */
    val taxPercent: Int = 5,
    /** Years left of an active shock (war, famine, blockade); 0 = calm. */
    val shockYearsLeft: Int = 0,
    /** Player age this market last ticked; -1 = never. */
    val lastTickAge: Int = -1
)
