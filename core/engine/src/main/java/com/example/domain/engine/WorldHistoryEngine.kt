package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.EraKind
import com.example.data.model.WorldHistoryEntry

/**
 * World history (AI Phase 3, WP-C): the land's permanent ledger.
 *
 * This is deliberately SEPARATE from the personal chronicle
 * ([ChronicleEngine] / `ai.chronicle`): the chronicle is what
 * happened to / around the player, world history
 * (`ai.worldHistory`) is what happened to the world — territory
 * taken, disasters, era turns — whether the player was there or
 * not. Entries are trilingual and importance-scored
 * (1 = local talk, 2 = regional news, 3 = permanent history).
 *
 * Prune rule (shared with, and identical to, AiSanitizer's
 * sanitizeWorldHistory so a save round-trip never reshuffles what
 * the engine kept): over [AiTuning.MAX_WORLD_HISTORY], keep
 * importance 3 first, then 2, then 1, newest first inside each
 * band (ties broken by kind / regionId / actorId / textEn so the
 * result is fully deterministic); survivors are returned in
 * chronological order (age, then the same tie-break keys). A flood
 * of local talk can therefore never evict permanent history.
 *
 * Appending is idempotent: an entry identical on
 * (age, kind, regionId, actorId, textEn) — the sanitizer's dedupe
 * key — is ignored, so re-running a tick never duplicates history.
 * An entry with no text in any language is dropped (chronicle /
 * sanitizer rule). A blank [WorldHistoryEntry.eraKind] is stamped
 * from the character's current era at append time; an explicit
 * eraKind is kept as given.
 */
object WorldHistoryEngine {

    // ------------------------------------------------------------- append

    /**
     * Append [entry] to a history list: normalize importance to
     * 1..3, stamp a blank eraKind from [currentEraKind] (when it is
     * a known [EraKind] name), ignore exact duplicates and
     * text-less entries, prune to [cap] importance-first.
     */
    fun appendEntry(
        entries: List<WorldHistoryEntry>,
        entry: WorldHistoryEntry,
        currentEraKind: String = "",
        cap: Int = AiTuning.MAX_WORLD_HISTORY
    ): List<WorldHistoryEntry> {
        val normalized = normalize(entry, currentEraKind)
            ?: return prune(entries, cap)
        if (entries.any { sameEntry(it, normalized) }) {
            return prune(entries, cap)
        }
        return prune(entries + normalized, cap)
    }

    /** Append [entry] to the character's persisted world history. */
    fun append(character: Character, entry: WorldHistoryEntry): Character {
        val ai = character.expansion.ai
        val updated = appendEntry(ai.worldHistory, entry, ai.era.kind)
        if (updated == ai.worldHistory) return character
        return character.withWorldHistory(updated)
    }

    /**
     * Append a batch in one pass: duplicates against the existing
     * history and within the batch itself collapse, then a single
     * importance-first prune bounds the result.
     */
    fun appendAll(
        character: Character,
        entries: List<WorldHistoryEntry>
    ): Character {
        if (entries.isEmpty()) return character
        val ai = character.expansion.ai
        val seen = ai.worldHistory
            .mapTo(mutableSetOf()) { dedupeKey(it) }
        val fresh = entries.mapNotNull { normalize(it, ai.era.kind) }
            .filter { seen.add(dedupeKey(it)) }
        if (fresh.isEmpty()) return character
        val updated = prune(ai.worldHistory + fresh)
        if (updated == ai.worldHistory) return character
        return character.withWorldHistory(updated)
    }

    // ------------------------------------------------------------- seeding

    /**
     * Old-save migration: when world history is still empty, import
     * the personal chronicle's importance-3 lines (the ones that
     * shook the Jianghu are world history too) as world entries —
     * kind and actor preserved, region unrecorded (chronicle lines
     * carry none), eraKind stamped from the current era. Bounded
     * by the same prune. A non-empty world history is never
     * touched, so calling this every tick is safe and idempotent.
     */
    fun seedFromChronicle(character: Character): Character {
        val ai = character.expansion.ai
        if (ai.worldHistory.isNotEmpty()) return character
        val imported = ai.chronicle
            .filter { it.importance >= 3 }
            .map { entry ->
                WorldHistoryEntry(
                    age = entry.age,
                    kind = entry.kind,
                    regionId = "",
                    actorId = entry.actorId,
                    eraKind = validEraKind(ai.era.kind),
                    textEn = entry.textEn,
                    textAr = entry.textAr,
                    textZh = entry.textZh,
                    importance = 3
                )
            }
            .filter { it.hasText() }
            .distinctBy { dedupeKey(it) }
        if (imported.isEmpty()) return character
        return character.withWorldHistory(prune(imported))
    }

    // ------------------------------------------------------------- prune

    /**
     * Importance-first prune, identical ranking to AiSanitizer:
     * keep importance 3, then 2, then 1, newest first inside each
     * band; survivors chronological. Under the cap the list is
     * only put in chronological order.
     */
    fun prune(
        entries: List<WorldHistoryEntry>,
        cap: Int = AiTuning.MAX_WORLD_HISTORY
    ): List<WorldHistoryEntry> {
        val limit = cap.coerceAtLeast(0)
        if (limit == 0) return emptyList()
        val kept = if (entries.size <= limit) {
            entries
        } else {
            entries.sortedWith(
                compareByDescending<WorldHistoryEntry> {
                    it.importance.coerceIn(1, 3)
                }
                    .thenByDescending { it.age }
                    .thenBy { it.kind }
                    .thenBy { it.regionId }
                    .thenBy { it.actorId }
                    .thenBy { it.textEn }
            ).take(limit)
        }
        return kept.sortedWith(CHRONOLOGICAL)
    }

    // ------------------------------------------------------------- queries

    /** Entries recorded under [kind], chronological. */
    fun byEra(
        character: Character,
        kind: EraKind
    ): List<WorldHistoryEntry> =
        byEra(character.expansion.ai.worldHistory, kind)

    /** Entries recorded under [kind], chronological. */
    fun byEra(
        entries: List<WorldHistoryEntry>,
        kind: EraKind
    ): List<WorldHistoryEntry> =
        entries.filter { it.eraKind == kind.name }
            .sortedWith(CHRONOLOGICAL)

    /** The [limit] newest entries, newest first. */
    fun recent(
        character: Character,
        limit: Int
    ): List<WorldHistoryEntry> =
        recent(character.expansion.ai.worldHistory, limit)

    /** The [limit] newest entries, newest first. */
    fun recent(
        entries: List<WorldHistoryEntry>,
        limit: Int
    ): List<WorldHistoryEntry> =
        entries.sortedWith(CHRONOLOGICAL)
            .takeLast(limit.coerceAtLeast(0))
            .reversed()

    /** Permanent (importance 3) entries, chronological. */
    fun majorEntries(character: Character): List<WorldHistoryEntry> =
        majorEntries(character.expansion.ai.worldHistory)

    /** Permanent (importance 3) entries, chronological. */
    fun majorEntries(
        entries: List<WorldHistoryEntry>
    ): List<WorldHistoryEntry> =
        entries.filter { it.importance >= 3 }.sortedWith(CHRONOLOGICAL)

    // ------------------------------------------------------------- helpers

    /** Chronological order with deterministic tie-breaks (sanitizer). */
    private val CHRONOLOGICAL: Comparator<WorldHistoryEntry> =
        compareBy(
            { it.age }, { it.kind }, { it.regionId },
            { it.actorId }, { it.textEn }
        )

    /** Sanitizer dedupe key: same moment, kind, place, actor, line. */
    private fun dedupeKey(entry: WorldHistoryEntry): List<Any> =
        listOf(
            entry.age, entry.kind, entry.regionId,
            entry.actorId, entry.textEn
        )

    private fun sameEntry(
        a: WorldHistoryEntry,
        b: WorldHistoryEntry
    ): Boolean = dedupeKey(a) == dedupeKey(b)

    private fun WorldHistoryEntry.hasText(): Boolean =
        textEn.isNotBlank() || textAr.isNotBlank() || textZh.isNotBlank()

    /** Known [EraKind] name or "" (sanitizer whitelist rule). */
    private fun validEraKind(kind: String): String =
        kind.trim().uppercase()
            .takeIf { name -> EraKind.entries.any { it.name == name } }
            ?: ""

    /**
     * Normalize for append, or null when the entry must drop
     * (no text in any language). Importance clamps to 1..3; a
     * blank eraKind stamps from [currentEraKind]; an explicit but
     * unknown eraKind reads as unrecorded ("") rather than
     * falsifying the record.
     */
    private fun normalize(
        entry: WorldHistoryEntry,
        currentEraKind: String
    ): WorldHistoryEntry? {
        if (!entry.hasText()) return null
        return entry.copy(
            kind = entry.kind.trim(),
            eraKind = if (entry.eraKind.isBlank()) {
                validEraKind(currentEraKind)
            } else {
                validEraKind(entry.eraKind)
            },
            importance = entry.importance.coerceIn(1, 3)
        )
    }

    private fun Character.withWorldHistory(
        history: List<WorldHistoryEntry>
    ): Character = copy(
        expansion = expansion.copy(
            ai = expansion.ai.copy(worldHistory = history)
        )
    )
}
