package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * AI core contracts (Phase 2, WP0): law, heat, and wanted records.
 *
 * Crime stops being a single global bounty number: each region /
 * authority pair keeps a [WantedRecord] (how hot the player is there,
 * what evidence exists, what the bounty is, whether the region shelters
 * them), and each notable criminal deed opens a [CrimeCase] that can be
 * investigated, go cold, or pass its statute age. The legacy
 * Character.bounty field stays as the player-visible summary, synced
 * from these records by LawAndWantedEngine.syncLegacyBounty.
 *
 * Contracts only, no behavior (LawAndWantedEngine in core:engine owns
 * that). Everything except the identity fields has a safe default so
 * old saves load unchanged; state rides inside AiCoreState in
 * expansionJson — no Room migration. Persisted math is Int-only except
 * [WantedRecord.bountySilver] (Long, like every silver amount).
 * Scales: heat / evidence / investigation / severity 0..100.
 * [WantedRecord.authorityId] is an [AuthorityKind.name] or a sectId for
 * sect law; [WantedRecord.status] is a string vocabulary ("COLD",
 * "WARM", "HOT", "HUNTED", "CLEARED") so future statuses never break an
 * old save. regionId is a canonical [RegionId.name].
 */

/** Who enforces the law in a region. Stored as [AuthorityKind.name]. */
enum class AuthorityKind { IMPERIAL_WATCH, SECT_LAW, CITY_GUARD }

@JsonClass(generateAdapter = true)
data class WantedRecord(
    /** Canonical [RegionId.name] this record applies in. */
    val regionId: String,
    /** [AuthorityKind.name], or a sectId when sect law holds the warrant. */
    val authorityId: String,
    /** 0..100 — how actively this authority hunts the player here. */
    val heat: Int = 0,
    /** Silver on the player's head with this authority. */
    val bountySilver: Long = 0L,
    /** 0..100 — proof tying the player to crimes here. */
    val evidence: Int = 0,
    /** 0..100 — investigation progress; at 100 the case breaks open. */
    val investigation: Int = 0,
    /** Player age of the last crime feeding this record; -1 = none. */
    val lastCrimeAge: Int = -1,
    /** Player age after which this record lapses; -1 = no statute. */
    val statuteAge: Int = -1,
    /** "COLD" / "WARM" / "HOT" / "HUNTED" / "CLEARED" (string vocab). */
    val status: String = "COLD",
    /** True when this region shelters the player from this authority. */
    val safeHaven: Boolean = false
)

/**
 * One open (or resolved) case, keyed by the [DeedRecord.id] that opened
 * it. Cases are the evidence trail behind a [WantedRecord]: witnesses
 * and severity decide how fast investigation climbs and when the statute
 * runs out.
 */
@JsonClass(generateAdapter = true)
data class CrimeCase(
    /** DeedRecord.id that opened this case. */
    val deedId: String,
    /** Canonical [RegionId.name]; empty = place unknown / unrecorded. */
    val regionId: String,
    /** [AuthorityKind.name] or sectId pursuing the case; empty = none yet. */
    val authorityId: String,
    /** 0..100 — gravity of the crime (mirrors the deed's severity). */
    val severity: Int = 0,
    /** 0..100 — proof gathered so far. */
    val evidence: Int = 0,
    val witnessCount: Int = 0,
    /** Player age the case was opened. */
    val openedAge: Int = 0,
    /** Player age after which the case lapses; -1 = no statute. */
    val statuteAge: Int = -1,
    /** True once settled (paid, served, cleared, or statute-expired). */
    val resolved: Boolean = false
)
