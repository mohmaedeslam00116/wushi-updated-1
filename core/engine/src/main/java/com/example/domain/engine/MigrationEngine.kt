package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.EraKind
import com.example.data.model.GossipItem
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionPopulation
import com.example.data.model.WorldHistoryEntry

/**
 * Population flow and household migration (Phase 3, WP-B): people
 * leave land that is burning, starving, or fought over, and settle
 * where life is safer and richer — slowly, boundedly, and without
 * anyone vanishing from the world.
 *
 * Each year every region gets a pressure and an attraction reading
 * (Int math, see [regionPressure] / [regionAttraction]):
 * pressure = active-disaster severity/2 (+15 more for famine,
 * warning severity/8 for the forewarned who leave early) + 25 for
 * an open territory contest (war) + (50-prosperity)/2 when poor +
 * (60-safety)/2 when unsafe + (populationIndex-120)/4 when
 * overcrowded; attraction = prosperity/2 + safety/3 +
 * (100-populationIndex)/4 when there is room - 10 contested -
 * active severity/4. Safety reads the territory layer when seeded,
 * else the resting [AiTuning.ROUTE_SAFETY_RESTING].
 *
 * Flow: a region's raw delta is its net (attraction - pressure)
 * relative to the world mean, /10, plus mean reversion toward the
 * ordinary index 100 ((100-index)/20, clamped +-3), all clamped to
 * +-[AiTuning.MIGRATION_FLOW_MAX_PER_YEAR] (6) index points a year.
 * Deltas are conservation-adjusted to sum to exactly zero —
 * people who leave somewhere arrive somewhere — and the hard
 * 20..200 index clamp cannot leak either: after clamping, any
 * residual is trimmed back off the gaining side (when a loser
 * pinned at the floor could not send) or the losing side (when a
 * gainer pinned at the ceiling could not receive), preserving
 * each region's direction. Total population is conserved exactly
 * every year; no population from nothing, none vanishing.
 * Prosperity is NOT touched here: DisasterEngine is its single
 * owner (calm drift, disaster damage, recovery, relief).
 *
 * Observable: populations move, [MigrationRecord]s are appended
 * for losing regions with |delta| >= [RECORD_MIN_POINTS] (small
 * drift is not news), each loser's points allocated across the
 * gaining regions in proportion to their actual gains (largest-
 * remainder, deterministic), households = allocated points x
 * [HOUSEHOLDS_PER_POINT], reason DISASTER / WAR / PROSPERITY,
 * capped at [AiTuning.MAX_MIGRATIONS] newest-kept. Large flows
 * (|delta| >= [LARGE_FLOW_POINTS]) write world history
 * importance 2, and the year's largest flow seeds gossip only at
 * |delta| >= [RECORD_MIN_POINTS]. A relocated family records
 * households = 1 (one house is one household; its member count
 * is people, not households). [RegionPopulation.lastMigrationAge]
 * stamps regions that actually moved.
 *
 * Families: at most one house relocates a year — the first
 * (familyId-sorted) non-player family seated in the highest-
 * pressure region at/above [RELOCATE_PRESSURE_MIN] moves to the
 * most attractive region that is not contested and has no severe
 * active disaster. Only its regionId changes: stance, memories,
 * goals, alliances, and feuds travel intact. The player's house
 * ([FamilyAiSupport.PLAYER_FAMILY_ID]) is never moved by this
 * engine, however bad the land gets — leaving is the player's
 * choice. NPC agents carry no region field (NpcAgentState has
 * none), so the roster is not moved; their memories already travel
 * with them.
 *
 * Adjustments: none — migration moves people, and MarketEngine
 * folds the resulting populationIndex/prosperity into demand and
 * supply on its own tick, so [AiMigrationEffects.adjustments]
 * stays empty rather than double-counting.
 *
 * Determinism: pure Character -> Character; sorted iteration by
 * regionId / familyId everywhere; no RNG rolls of its own (the
 * [SeededRNG] is only passed through to population seeding forks),
 * so identical state always flows identically. One call per year,
 * like the other yearly engines; dead character unchanged;
 * old-save safe via [DisasterEngine.ensureSeeded].
 */
object MigrationEngine {

    /** Households one population-index point of flow represents. */
    const val HOUSEHOLDS_PER_POINT = 8

    /** |delta| at/above which a flow writes importance-2 history. */
    const val LARGE_FLOW_POINTS = 4

    /** |delta| at/above which a flow records / gossips at all. */
    const val RECORD_MIN_POINTS = 2

    /** Pressure at/above which a seated family may relocate. */
    const val RELOCATE_PRESSURE_MIN = 30

    /** Active severity at/above which a region is no refuge. */
    private const val REFUGE_SEVERITY_MAX = 50

    // ------------------------------------------------------------ readings

    private fun safetyOf(ai: AiCoreState, regionId: String): Int =
        ai.territories
            .firstOrNull { territory ->
                AiSanitizer.canonicalRegionId(territory.regionId) == regionId
            }?.safety?.coerceIn(0, 100)
            ?: AiTuning.ROUTE_SAFETY_RESTING

    private fun isContested(ai: AiCoreState, regionId: String): Boolean =
        ai.territories.any { territory ->
            AiSanitizer.canonicalRegionId(territory.regionId) == regionId &&
                territory.contestedBySectId.isNotBlank()
        }

    /** Strongest ACTIVE disaster severity in a region; 0 = none. */
    private fun activeSeverity(ai: AiCoreState, regionId: String): Int =
        ai.disasters
            .filter { disaster ->
                AiSanitizer.canonicalRegionId(disaster.regionId) == regionId &&
                    disaster.phase.trim().uppercase() ==
                    DisasterPhase.ACTIVE.name
            }
            .maxOfOrNull { it.severity.coerceIn(0, 100) } ?: 0

    /** Strongest WARNING disaster severity in a region; 0 = none. */
    private fun warningSeverity(ai: AiCoreState, regionId: String): Int =
        ai.disasters
            .filter { disaster ->
                AiSanitizer.canonicalRegionId(disaster.regionId) == regionId &&
                    disaster.phase.trim().uppercase() ==
                    DisasterPhase.WARNING.name
            }
            .maxOfOrNull { it.severity.coerceIn(0, 100) } ?: 0

    private fun hasActiveFamine(ai: AiCoreState, regionId: String): Boolean =
        ai.disasters.any { disaster ->
            AiSanitizer.canonicalRegionId(disaster.regionId) == regionId &&
                disaster.phase.trim().uppercase() ==
                DisasterPhase.ACTIVE.name &&
                disaster.kind.trim().uppercase() == DisasterKind.FAMINE.name
        }

    /**
     * How hard a region pushes its people out (roughly 0..110):
     * active disaster, famine on top, early leavers under a warning,
     * open war, poverty, unsafe roads, overcrowding.
     */
    internal fun regionPressure(
        ai: AiCoreState,
        population: RegionPopulation
    ): Int {
        val regionId = population.regionId
        var pressure = activeSeverity(ai, regionId) / 2
        if (hasActiveFamine(ai, regionId)) pressure += 15
        pressure += warningSeverity(ai, regionId) / 8
        if (isContested(ai, regionId)) pressure += 25
        pressure += maxOf(0, 50 - population.prosperity) / 2
        pressure += maxOf(0, 60 - safetyOf(ai, regionId)) / 2
        pressure += maxOf(
            0,
            population.populationIndex - 120
        ) / 4
        return pressure
    }

    /**
     * How strongly a region draws settlers (roughly -30..85):
     * prosperity, safe roads, room to grow, minus war and calamity.
     */
    internal fun regionAttraction(
        ai: AiCoreState,
        population: RegionPopulation
    ): Int {
        val regionId = population.regionId
        var attraction = population.prosperity / 2 +
            safetyOf(ai, regionId) / 3 +
            maxOf(0, AiTuning.POPULATION_INDEX_BASE -
                population.populationIndex) / 4
        if (isContested(ai, regionId)) attraction -= 10
        attraction -= activeSeverity(ai, regionId) / 4
        return attraction
    }

    // ------------------------------------------------------------ tick

    /**
     * One year of population flow plus at most one family
     * relocation. State changes are already applied to the returned
     * character; [AiMigrationEffects] only reports.
     */
    fun tickYear(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, AiMigrationEffects> {
        if (!character.isAlive) return character to AiMigrationEffects()
        val seeded = DisasterEngine.ensureSeeded(character, rng)
        val age = seeded.currentAge
        val ai = seeded.expansion.ai
        val playerRegion = seeded.location.region.canonical().name

        val populations = ai.populations.sortedBy { it.regionId }
        val pressure = sortedMapOf<String, Int>()
        val attraction = sortedMapOf<String, Int>()
        val net = sortedMapOf<String, Int>()
        for (population in populations) {
            val p = regionPressure(ai, population)
            val a = regionAttraction(ai, population)
            pressure[population.regionId] = p
            attraction[population.regionId] = a
            net[population.regionId] = a - p
        }

        // Raw deltas: net relative to the world mean, plus mean
        // reversion toward the ordinary index, clamped to the cap.
        val count = populations.size.coerceAtLeast(1)
        val netSum = net.values.sum()
        val deltas = sortedMapOf<String, Int>()
        for (population in populations) {
            val relative = (net.getValue(population.regionId) * count -
                netSum) / (count * 10)
            val reversion = ((AiTuning.POPULATION_INDEX_BASE -
                population.populationIndex) / 20).coerceIn(-3, 3)
            deltas[population.regionId] = (relative + reversion).coerceIn(
                -AiTuning.MIGRATION_FLOW_MAX_PER_YEAR,
                AiTuning.MIGRATION_FLOW_MAX_PER_YEAR
            )
        }

        // Conservation: adjust to an exact zero sum before bounds.
        // Trim the largest gain first when the world would grow,
        // lift the largest loss first when it would shrink; ties
        // break by regionId so the adjustment is deterministic.
        var residual = deltas.values.sum()
        var guard = 0
        while (residual != 0 && guard < 64) {
            guard++
            if (residual > 0) {
                val target = deltas.entries
                    .filter { it.value > -AiTuning.MIGRATION_FLOW_MAX_PER_YEAR }
                    .sortedWith(
                        compareByDescending<Map.Entry<String, Int>> { it.value }
                            .thenBy { it.key }
                    ).firstOrNull() ?: break
                deltas[target.key] = target.value - 1
                residual--
            } else {
                val target = deltas.entries
                    .filter { it.value < AiTuning.MIGRATION_FLOW_MAX_PER_YEAR }
                    .sortedWith(
                        compareBy<Map.Entry<String, Int>> { it.value }
                            .thenBy { it.key }
                    ).firstOrNull() ?: break
                deltas[target.key] = target.value + 1
                residual++
            }
        }

        // Apply with the hard index bounds, then trim any bound
        // leak back to an exact zero sum: a residual gain (losers
        // pinned at the floor) comes off the largest gains, a
        // residual loss (gainers pinned at the ceiling) off the
        // largest losses — direction preserved, nobody invented.
        // Prosperity is untouched (DisasterEngine owns it).
        val actualDeltas = sortedMapOf<String, Int>()
        for (population in populations) {
            val delta = deltas[population.regionId] ?: 0
            val newIndex = (population.populationIndex + delta).coerceIn(
                AiTuning.POPULATION_INDEX_MIN,
                AiTuning.POPULATION_INDEX_MAX
            )
            actualDeltas[population.regionId] =
                newIndex - population.populationIndex
        }
        var leak = actualDeltas.values.sum()
        var leakGuard = 0
        while (leak != 0 && leakGuard < 128) {
            leakGuard++
            if (leak > 0) {
                val target = actualDeltas.entries
                    .filter { it.value > 0 }
                    .sortedWith(
                        compareByDescending<Map.Entry<String, Int>> {
                            it.value
                        }.thenBy { it.key }
                    ).firstOrNull() ?: break
                actualDeltas[target.key] = target.value - 1
                leak--
            } else {
                val target = actualDeltas.entries
                    .filter { it.value < 0 }
                    .sortedWith(
                        compareBy<Map.Entry<String, Int>> { it.value }
                            .thenBy { it.key }
                    ).firstOrNull() ?: break
                actualDeltas[target.key] = target.value + 1
                leak++
            }
        }
        val movedPopulations = populations.map { population ->
            val actual = actualDeltas[population.regionId] ?: 0
            population.copy(
                populationIndex = population.populationIndex + actual,
                lastMigrationAge = if (actual != 0) {
                    age
                } else {
                    population.lastMigrationAge
                }
            )
        }

        var history = ai.worldHistory
        val newEntries = mutableListOf<WorldHistoryEntry>()
        val gossip = mutableListOf<GossipItem>()
        var salient = 0

        fun recordHistory(
            kind: String,
            regionId: String,
            actorId: String,
            texts: Triple<String, String, String>,
            importance: Int
        ) {
            val entry = WorldHistoryEntry(
                age = age,
                kind = kind,
                regionId = regionId,
                actorId = actorId,
                eraKind = ai.era.kind.trim().uppercase()
                    .takeIf { name ->
                        EraKind.entries.any { it.name == name }
                    } ?: "",
                textEn = texts.first,
                textAr = texts.second,
                textZh = texts.third,
                importance = importance
            )
            val updated = WorldHistorySupport.append(history, entry)
            if (updated != history) {
                history = updated
                newEntries += entry
            }
        }

        // ---- household records: each recorded losing region
        // (|delta| >= RECORD_MIN_POINTS) allocates its points
        // across the gaining regions in proportion to their
        // actual gains (largest-remainder, regionId tie-break),
        // so records sum to the recorded loss and no destination
        // is credited with people it never received.
        val gainers = actualDeltas.entries
            .filter { it.value > 0 }
            .sortedBy { it.key }
        val totalGain = gainers.sumOf { it.value }
        val destination = gainers
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key }
            ).firstOrNull()?.key
        val newRecords = mutableListOf<MigrationRecord>()
        if (destination != null && totalGain > 0) {
            for ((regionId, delta) in actualDeltas.entries
                .filter { it.value <= -RECORD_MIN_POINTS }
                .sortedBy { it.key }
            ) {
                val reason = when {
                    activeSeverity(ai, regionId) > 0 -> "DISASTER"
                    isContested(ai, regionId) -> "WAR"
                    else -> "PROSPERITY"
                }
                val points = -delta
                // Floor shares, then hand the remainder to the
                // largest fractional parts (deterministic).
                val shares = gainers.map { gainer ->
                    val numerator = points * gainer.value
                    Triple(
                        gainer.key,
                        numerator / totalGain,
                        numerator % totalGain
                    )
                }.toMutableList()
                var remainder = points - shares.sumOf { it.second }
                val remainderOrder = shares.indices.sortedWith(
                    compareByDescending<Int> { shares[it].third }
                        .thenBy { shares[it].first }
                )
                var cursor = 0
                while (remainder > 0 && remainderOrder.isNotEmpty()) {
                    val index = remainderOrder[cursor % remainderOrder.size]
                    val share = shares[index]
                    shares[index] = share.copy(second = share.second + 1)
                    remainder--
                    cursor++
                }
                for ((toRegionId, allocated, _) in shares) {
                    if (allocated <= 0) continue
                    newRecords += MigrationRecord(
                        age = age,
                        fromRegionId = regionId,
                        toRegionId = toRegionId,
                        familyId = "",
                        households = allocated * HOUSEHOLDS_PER_POINT,
                        reason = reason
                    )
                }
            }
        }

        // ---- largest flow: history when large, gossip when at
        // least RECORD_MIN_POINTS (small drift is not news)
        val largestFlow = actualDeltas.entries
            .filter { kotlin.math.abs(it.value) >= RECORD_MIN_POINTS }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> {
                    kotlin.math.abs(it.value)
                }.thenBy { it.key }
            ).firstOrNull()
        if (largestFlow != null && destination != null) {
            val losing = actualDeltas.entries
                .filter { it.value <= -RECORD_MIN_POINTS }
                .sortedWith(
                    compareBy<Map.Entry<String, Int>> { it.value }
                        .thenBy { it.key }
                ).firstOrNull()?.key
            if (losing != null) {
                val texts = flowTexts(losing, destination)
                if (kotlin.math.abs(largestFlow.value) >= LARGE_FLOW_POINTS) {
                    recordHistory(
                        kind = "MIGRATION_FLOW",
                        regionId = losing,
                        actorId = "",
                        texts = texts,
                        importance = 2
                    )
                    if (losing == playerRegion ||
                        destination == playerRegion
                    ) {
                        salient++
                    }
                }
                gossip += WorldHistorySupport.gossip(
                    id = "gossip_migration_${losing}_$age",
                    character = seeded,
                    regionId = losing,
                    texts = texts,
                    negative = true,
                    age = age
                )
            }
        }

        // ---- at most one family relocation a year
        var families = ai.families
        val origins = pressure.entries
            .filter { it.value >= RELOCATE_PRESSURE_MIN }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key }
            )
        var relocated = false
        for ((originId, originPressure) in origins) {
            if (relocated) break
            val family = families
                .filter { candidate ->
                    candidate.familyId != FamilyAiSupport.PLAYER_FAMILY_ID &&
                        AiSanitizer.canonicalRegionId(candidate.regionId) ==
                        originId
                }
                .sortedBy { it.familyId }
                .firstOrNull() ?: continue
            val refuge = attraction.entries
                .filter { (regionId, _) ->
                    regionId != originId &&
                        !isContested(ai, regionId) &&
                        activeSeverity(ai, regionId) < REFUGE_SEVERITY_MAX &&
                        (pressure[regionId] ?: Int.MAX_VALUE) < originPressure
                }
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { it.key }
                ).firstOrNull()?.key ?: continue

            // Only the seat changes; everything the house remembers
            // and owes travels with it.
            families = families.map { candidate ->
                if (candidate.familyId == family.familyId) {
                    candidate.copy(regionId = refuge)
                } else {
                    candidate
                }
            }
            val reason = when {
                activeSeverity(ai, originId) > 0 -> "DISASTER"
                isContested(ai, originId) -> "WAR"
                else -> "PROSPERITY"
            }
            newRecords += MigrationRecord(
                age = age,
                fromRegionId = originId,
                toRegionId = refuge,
                familyId = family.familyId,
                // One house = one household (memberIds are people).
                households = 1,
                reason = reason
            )
            val surname = family.surname.ifBlank { family.familyId }
            val texts = familyTexts(surname, originId, refuge)
            recordHistory(
                kind = "FAMILY_MIGRATION",
                regionId = originId,
                actorId = family.familyId,
                texts = texts,
                importance = 2
            )
            gossip += WorldHistorySupport.gossip(
                id = "gossip_family_migration_${family.familyId}_$age",
                character = seeded,
                regionId = originId,
                texts = texts,
                negative = false,
                age = age
            )
            if (originId == playerRegion || refuge == playerRegion) {
                salient++
            }
            relocated = true
        }

        val migrations = (ai.migrations + newRecords)
            .sortedWith(
                compareBy(
                    { it.age }, { it.fromRegionId },
                    { it.toRegionId }, { it.familyId }
                )
            )
            .takeLast(AiTuning.MAX_MIGRATIONS)

        val result = seeded.copy(
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    populations = movedPopulations.sortedBy { it.regionId },
                    families = families,
                    migrations = migrations,
                    worldHistory = history
                )
            )
        )
        return result to AiMigrationEffects(
            gossipSeeds = gossip,
            historyEntries = newEntries,
            salientCount = salient
        )
    }

    // ------------------------------------------------------------ texts

    private fun flowTexts(
        fromRegionId: String,
        toRegionId: String
    ): Triple<String, String, String> {
        val from = WorldHistorySupport.regionLabel(fromRegionId)
        val to = WorldHistorySupport.regionLabel(toRegionId)
        return Triple(
            "Households leave ${from.first} for ${to.first}, " +
                "carrying what they can on carts and backs.",
            "تركت بيوت ${from.second} إلى ${to.second}، تحمل ما " +
                "تستطيع على العربات والظهور.",
            "许多人家离开${from.third}前往${to.third}，车载肩挑，带走能带的一切。"
        )
    }

    private fun familyTexts(
        surname: String,
        fromRegionId: String,
        toRegionId: String
    ): Triple<String, String, String> {
        val from = WorldHistorySupport.regionLabel(fromRegionId)
        val to = WorldHistorySupport.regionLabel(toRegionId)
        return Triple(
            "The $surname house leaves ${from.first} and reseats " +
                "itself in ${to.first}, debts, grudges, and all.",
            "غادر بيت $surname ${from.second} واستقر في " +
                "${to.second}، بديونه وأحقاده وكل ما يحمل.",
            "${surname}家离开${from.third}，迁居${to.third}，债务与恩怨一并带走。"
        )
    }
}
