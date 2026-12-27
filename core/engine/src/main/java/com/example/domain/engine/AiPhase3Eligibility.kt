package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.DisasterState
import com.example.data.model.TerritoryState
import com.example.data.story.AiEventTemplate

/**
 * Phase 3 template gates, mirroring [AiPhase2Eligibility]: the gate
 * is a string vocabulary on [AiEventTemplate.gate], "" reads
 * eligible, and UNKNOWN gate names read ELIGIBLE (content authored
 * against a newer vocabulary degrades to an ungated beat instead of
 * vanishing; the director's cooldowns still pace it). Integration
 * wires this beside AiPhase2Eligibility in
 * EmergentEventComposer.eligibleTemplates — a template must pass
 * both, and since each object treats the other's gates as unknown
 * (= eligible), neither blocks the other's content.
 *
 * One deliberate difference from Phase 2: an age floor. A template
 * whose [AiEventTemplate.minAge] the character has not reached (or
 * whose maxAge is passed) reads ineligible here even when its gate
 * is open/unknown — world beats like smuggling (18+) must never
 * surface for a child just because the region is contested. The
 * composer already age-filters, so this only hardens direct calls.
 *
 * Gates (all read live state; unseeded/old saves have empty lists
 * and a default era, so every gate stays closed — calm by default):
 *
 *  - "WORLD_SIEGE" / "WORLD_CONTESTED": the player's region has a
 *    non-blank contestedBySectId (open war for the region).
 *  - "WORLD_REFUGEES": any region is contested, or a migration
 *    arrived in the player's region within [REFUGEE_MIGRATION_YEARS].
 *  - "WORLD_FAMINE": FAMINE ACTIVE/RECOVERY in the player's region
 *    at severity >= [FAMINE_SEVERITY_MIN].
 *  - "WORLD_WARNING": any disaster in WARNING phase in the
 *    player's region.
 *  - "WORLD_MINE_COLLAPSE": MINE_COLLAPSE ACTIVE in the player's
 *    region.
 *  - "WORLD_PLAGUE": PLAGUE ACTIVE in the player's region, or
 *    ACTIVE anywhere at severity >= [PLAGUE_ANYWHERE_SEVERITY_MIN].
 *  - "WORLD_MIGRATION": a migration from/to the player's region
 *    within [MIGRATION_RECENT_YEARS].
 *  - "WORLD_ERA_DAWN": the current era began within
 *    [ERA_DAWN_YEARS] years (0 <= age - era.startedAge <= window).
 *  - "WORLD_TRUCE": the player's region settled a truce within
 *    [TRUCE_RECENT_YEARS] (truceSettledAge recent and
 *    truceUntilAge still in the future — NOT lastChangeAge, which
 *    an exhaustion settlement never stamps), or it is contested
 *    with warExhaustion >= [PEACE_EXHAUSTION_MIN].
 *
 * Region ids in state are canonicalized through
 * [AiSanitizer.canonicalRegionId] before comparison, matching
 * AiPhase2Eligibility, so legacy region names in old saves still
 * match the player's canonical region.
 */
object AiPhase3Eligibility {

    /** Famine severity (0..100) at/above which relief beats surface. */
    const val FAMINE_SEVERITY_MIN = 25
    /** Plague severity at/above which a distant plague still gates. */
    const val PLAGUE_ANYWHERE_SEVERITY_MIN = 50
    /** Years a migration into the player's region feeds refugee beats. */
    const val REFUGEE_MIGRATION_YEARS = 3
    /** Years a migration touching the player's region stays "recent". */
    const val MIGRATION_RECENT_YEARS = 2
    /** Years after an era begins that its dawn beat may surface. */
    const val ERA_DAWN_YEARS = 2
    /** Years after a truce settles that its celebration may surface. */
    const val TRUCE_RECENT_YEARS = 3
    /** War exhaustion (0..100) at/above which an envoy beat surfaces. */
    const val PEACE_EXHAUSTION_MIN = 70

    fun eligible(template: AiEventTemplate, character: Character): Boolean {
        if (character.currentAge < template.minAge) return false
        if (character.currentAge > template.maxAge) return false
        return when (template.gate.trim().uppercase()) {
            "" -> true
            "WORLD_SIEGE", "WORLD_CONTESTED" -> contestedHere(character)
            "WORLD_REFUGEES" -> anyContested(character) ||
                recentMigrationToHere(character, REFUGEE_MIGRATION_YEARS)
            "WORLD_FAMINE" -> disasterHere(
                character, DisasterKind.FAMINE,
                setOf(DisasterPhase.ACTIVE, DisasterPhase.RECOVERY),
                FAMINE_SEVERITY_MIN
            )
            "WORLD_WARNING" -> warningHere(character)
            "WORLD_MINE_COLLAPSE" -> disasterHere(
                character, DisasterKind.MINE_COLLAPSE,
                setOf(DisasterPhase.ACTIVE)
            )
            "WORLD_PLAGUE" -> disasterHere(
                character, DisasterKind.PLAGUE,
                setOf(DisasterPhase.ACTIVE)
            ) || disasterAnywhere(
                character, DisasterKind.PLAGUE,
                setOf(DisasterPhase.ACTIVE),
                PLAGUE_ANYWHERE_SEVERITY_MIN
            )
            "WORLD_MIGRATION" ->
                recentMigrationTouchingHere(character, MIGRATION_RECENT_YEARS)
            "WORLD_ERA_DAWN" -> eraJustBegan(character)
            "WORLD_TRUCE" -> truceRecentHere(character) ||
                (contestedHere(character) &&
                    warExhaustionHere(character) >= PEACE_EXHAUSTION_MIN)
            else -> true
        }
    }

    // ------------------------------------------------- reusable predicates

    /** Canonical id of the region the player currently stands in. */
    fun currentRegionId(character: Character): String =
        character.location.region.canonical().name

    /** Territory record for the player's region, if seeded. */
    fun territoryHere(character: Character): TerritoryState? {
        val here = currentRegionId(character)
        return character.expansion.ai.territories.firstOrNull {
            AiSanitizer.canonicalRegionId(it.regionId) == here
        }
    }

    /** Open war for the player's region. */
    fun contestedHere(character: Character): Boolean =
        territoryHere(character)?.contestedBySectId?.isNotBlank() == true

    /** Open war for any region. */
    fun anyContested(character: Character): Boolean =
        character.expansion.ai.territories.any {
            it.contestedBySectId.isNotBlank()
        }

    /** War exhaustion of the player's region (0 when unseeded). */
    fun warExhaustionHere(character: Character): Int =
        territoryHere(character)?.warExhaustion ?: 0

    /**
     * A truce settled in the player's region within
     * [TRUCE_RECENT_YEARS] and still holding (truceUntilAge in the
     * future), read from truceSettledAge — the stamp both
     * settlement paths write. A long-expired or ancient truce
     * does not gate; an old save with truceSettledAge -1 (settled
     * before the field existed) stays closed rather than guessing
     * from lastChangeAge.
     */
    fun truceRecentHere(character: Character): Boolean {
        val territory = territoryHere(character) ?: return false
        if (territory.truceUntilAge < character.currentAge) return false
        if (territory.truceSettledAge < 0) return false
        val settledAgo = character.currentAge - territory.truceSettledAge
        return settledAgo in 0..TRUCE_RECENT_YEARS
    }

    /** A disaster of [kind] in one of [phases] in the player's region. */
    fun disasterHere(
        character: Character,
        kind: DisasterKind,
        phases: Set<DisasterPhase>,
        severityMin: Int = 0
    ): Boolean {
        val here = currentRegionId(character)
        return character.expansion.ai.disasters.any { disaster ->
            AiSanitizer.canonicalRegionId(disaster.regionId) == here &&
                disaster.matches(kind, phases, severityMin)
        }
    }

    /** A disaster of [kind] in one of [phases] in any region. */
    fun disasterAnywhere(
        character: Character,
        kind: DisasterKind,
        phases: Set<DisasterPhase>,
        severityMin: Int = 0
    ): Boolean = character.expansion.ai.disasters.any {
        it.matches(kind, phases, severityMin)
    }

    /** Any forewarned (WARNING) disaster in the player's region. */
    fun warningHere(character: Character): Boolean {
        val here = currentRegionId(character)
        return character.expansion.ai.disasters.any { disaster ->
            AiSanitizer.canonicalRegionId(disaster.regionId) == here &&
                disaster.phase.trim().uppercase() ==
                DisasterPhase.WARNING.name
        }
    }

    /** A migration arrived in the player's region within [years]. */
    fun recentMigrationToHere(character: Character, years: Int): Boolean {
        val here = currentRegionId(character)
        return character.expansion.ai.migrations.any { migration ->
            AiSanitizer.canonicalRegionId(migration.toRegionId) == here &&
                character.currentAge - migration.age in 0..years
        }
    }

    /** A migration from or to the player's region within [years]. */
    fun recentMigrationTouchingHere(
        character: Character,
        years: Int
    ): Boolean {
        val here = currentRegionId(character)
        return character.expansion.ai.migrations.any { migration ->
            (AiSanitizer.canonicalRegionId(migration.toRegionId) == here ||
                AiSanitizer.canonicalRegionId(migration.fromRegionId) ==
                here) &&
                character.currentAge - migration.age in 0..years
        }
    }

    /** The current era began within [ERA_DAWN_YEARS] years. */
    fun eraJustBegan(character: Character): Boolean =
        character.currentAge - character.expansion.ai.era.startedAge in
            0..ERA_DAWN_YEARS

    private fun DisasterState.matches(
        kind: DisasterKind,
        phases: Set<DisasterPhase>,
        severityMin: Int
    ): Boolean =
        this.kind.trim().uppercase() == kind.name &&
            phases.any { it.name == phase.trim().uppercase() } &&
            severity >= severityMin
}
