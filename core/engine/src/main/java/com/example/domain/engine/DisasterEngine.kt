package com.example.domain.engine

import com.example.data.model.AiWorldAdjustments
import com.example.data.model.Character
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.DisasterState
import com.example.data.model.EraKind
import com.example.data.model.EraState
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.RegionId
import com.example.data.model.RegionPopulation
import com.example.data.model.SectInfo
import com.example.data.model.WorldHistoryEntry

/**
 * Shared Phase 3 world-history / gossip plumbing for the disaster
 * and migration engines: importance-aware capped append (mirrors
 * AiSanitizer.sanitizeWorldHistory so a tick never writes a list the
 * sanitizer would immediately reshape), trilingual region labels,
 * and deterministic gossip seeds. Gossip seeds are NOT stored here —
 * the caller merges them via AiCoreEngine.mergeGossip exactly once.
 */
internal object WorldHistorySupport {

    /** Trilingual (En, Ar, Zh) label for a canonical region id. */
    fun regionLabel(regionId: String): Triple<String, String, String> {
        val region = RegionId.activeRegions.firstOrNull { it.name == regionId }
        return if (region == null) {
            Triple(regionId, regionId, regionId)
        } else {
            Triple(region.labelEn, region.labelAr, region.labelZh)
        }
    }

    /**
     * Append [entry] to a world-history list: exact duplicates
     * (age/kind/region/actor/textEn, the sanitizer's identity) are
     * ignored, importance clamps 1..3, and over
     * [AiTuning.MAX_WORLD_HISTORY] the prune keeps importance 3,
     * then 2, then 1, newest first inside each band. Survivors are
     * chronological. Returns the input list unchanged on a duplicate
     * so callers can tell whether the entry actually landed.
     */
    fun append(
        entries: List<WorldHistoryEntry>,
        entry: WorldHistoryEntry
    ): List<WorldHistoryEntry> {
        val normalized = entry.copy(importance = entry.importance.coerceIn(1, 3))
        val duplicate = entries.any {
            it.age == normalized.age && it.kind == normalized.kind &&
                it.regionId == normalized.regionId &&
                it.actorId == normalized.actorId &&
                it.textEn == normalized.textEn
        }
        if (duplicate) return entries
        val combined = entries + normalized
        val capped = if (combined.size <= AiTuning.MAX_WORLD_HISTORY) {
            combined
        } else {
            combined.sortedWith(
                compareByDescending<WorldHistoryEntry> { it.importance }
                    .thenByDescending { it.age }
                    .thenBy { it.kind }
                    .thenBy { it.regionId }
                    .thenBy { it.actorId }
                    .thenBy { it.textEn }
            ).take(AiTuning.MAX_WORLD_HISTORY)
        }
        return capped.sortedWith(
            compareBy(
                { it.age }, { it.kind }, { it.regionId },
                { it.actorId }, { it.textEn }
            )
        )
    }

    /** One deterministic gossip seed for a world beat. */
    fun gossip(
        id: String,
        character: Character,
        regionId: String,
        texts: Triple<String, String, String>,
        negative: Boolean,
        age: Int
    ): GossipItem {
        val playerRegion = character.location.region.canonical().name
        return GossipItem(
            id = id,
            characterId = character.id,
            contentEn = texts.first,
            contentAr = texts.second,
            contentZh = texts.third,
            type = GossipType.TRUE,
            sentiment = if (negative) {
                GossipSentiment.NEGATIVE
            } else {
                GossipSentiment.POSITIVE
            },
            originCity = if (regionId == playerRegion) {
                character.location.cityEn
            } else {
                regionLabel(regionId).first
            },
            spreadCount = 3,
            createdAge = age
        )
    }
}

/**
 * Disasters and regional population (Phase 3, WP-B): the land itself
 * can turn against the people on it, but never without warning and
 * never as an instant, unfair death.
 *
 * Lifecycle, one [tickYear] per year (the integrator calls it once
 * per age, like the other yearly engines; there is no per-disaster
 * last-tick stamp to guard a double call):
 * WARNING ([AiTuning.DISASTER_FOREWARN_YEARS] year, forewarned in
 * gossip + world history importance 2, NO damage and NO market
 * adjustment yet — the player and the families get a year to
 * prepare, move, or stockpile) -> ACTIVE (1..3 years by severity,
 * full effects) -> RECOVERY (1..2 years, adjustments faded to a
 * third, prosperity regrows) -> removed (world history importance
 * 2), after which the region is on spawn cooldown for
 * [COOLDOWN_YEARS] years, persisted on
 * RegionPopulation.disasterCooldownUntilAge (the DISASTER_ENDED
 * history line is only a legacy fallback for saves that ended a
 * disaster before the field existed — pruning history can no
 * longer lose the cooldown).
 *
 * Corrupt/foreign disaster state never vanishes silently: an
 * unknown phase converts to WARNING with a full forewarning year
 * still to run and a DISASTER_FOREWARNED record; an unknown kind,
 * unknown region, or over-cap excess disaster is dropped with a
 * DISASTER_ENDED history line (and the region cooldown, when the
 * region is known). AiSanitizer applies the same conversion/drop
 * rules on the save path.
 *
 * Spawning: at most [AiTuning.MAX_ACTIVE_DISASTERS] disasters exist
 * at once (warning + active + recovery), at most one per region.
 * Each eligible region rolls once a year against its profile weight
 * (permille per year, see [SPAWN_PROFILES]: ash wastes collapse
 * mines, the verdant basin floods and dries, the archipelago takes
 * flood and trade-borne plague, the north freezes, the desert
 * dries, the south sickens, the coasts flood, the central plains
 * rarely famine), scaled by the era ([eraFactorPermille]: TURMOIL
 * roughly x1.6, PROSPERITY roughly x0.6, with a small bounded push
 * from the era indices). Severity seeds 30..90.
 *
 * ACTIVE effects, severity s, all bounded and documented here (the
 * single source for the numbers; RECOVERY applies a third of the
 * adjustments and +2 prosperity / +1 population-index regrowth):
 * - DROUGHT: grain -(6+s/6), price +(4+s/8)%, prosperity
 *   -(1+s/30), population -(s/45).
 * - FAMINE: grain -(10+s/5), price +(8+s/6)%, prosperity
 *   -(2+s/25), population -(1+s/35).
 * - FLOOD: route safety -(6+s/6), grain -(5+s/8), herbs
 *   -(3+s/12), price +(3+s/10)%, prosperity -(1+s/30).
 * - PLAGUE: herbs -(8+s/6) (demand drains the herb supply, so herb
 *   prices climb), price +(5+s/8)%, prosperity -(2+s/30),
 *   population -(2+s/25).
 * - MINE_COLLAPSE: price +(6+s/7)% (ore scarcity), route safety
 *   -(2+s/20), prosperity -(2+s/30), population -(s/60).
 * - HARSH_WINTER: grain -(7+s/7), route safety -(7+s/7), price
 *   +(5+s/9)%, prosperity -(1+s/30), population -(s/50).
 * Adjustments are returned in [AiDisasterEffects.adjustments] for
 * the market / law layers to fold in; summed per region and clamped
 * (price -30..40, grain/herb/route -40..20). Direct state, applied
 * to the returned character: population prosperity / index drift
 * (clamped 0..100 / 20..200); families seated in the region lose
 * 1+s/40 resources (1..3) but never below [FAMILY_RESOURCES_FLOOR]
 * — strain, not ruin; the territory controller's sect agent loses
 * 1+s/45 stability (1..3), never below [SECT_STABILITY_FLOOR]
 * (skipped when no territory names a controller, or when a
 * non-empty [allSects] catalog does not know the controller). The
 * player in an ACTIVE region with severity >=
 * [PLAYER_HEALTH_SEVERITY_MIN] loses at most 1 health a year and
 * never below [PLAYER_HEALTH_FLOOR] from this engine: no instant
 * death, no wealth seizure — the forewarning year is the defense.
 * Regions with no disaster at all drift prosperity 1 point a year
 * back toward their profile level.
 *
 * [ensureSeeded] seeds one [RegionPopulation] per active region
 * (profile index ~100 varied by region, prosperity by profile,
 * small seeded jitter), canonicalizes / dedupes / clamps existing
 * entries, and is idempotent and old-save safe.
 *
 * Relief is the event templates' job to offer; [applyRelief] is the
 * integration hook they call when the player (or a sect) actually
 * helps.
 *
 * Determinism: pure Character -> Character; sorted iteration by
 * regionId / disaster id everywhere; [SeededRNG] fork-only
 * (`ai-population-seed-<region>`, `ai-disaster-spawn-<region>-<age>`,
 * `ai-disaster-severity-<region>-<age>`); dead character unchanged.
 */
object DisasterEngine {

    /** Years a region cannot spawn again after a disaster ends. */
    const val COOLDOWN_YEARS = 4

    /** Spawned severity range (inclusive). */
    const val SEVERITY_MIN = 30
    const val SEVERITY_MAX = 90

    /** Family resources never drop below this from disaster strain. */
    const val FAMILY_RESOURCES_FLOOR = 5

    /** Controller stability never drops below this from strain. */
    const val SECT_STABILITY_FLOOR = 5

    /** Player health never drops below this from disaster pressure. */
    const val PLAYER_HEALTH_FLOOR = 20

    /** Severity at/above which the player feels 1 health pressure. */
    const val PLAYER_HEALTH_SEVERITY_MIN = 60

    /** Severity a relief effort can never push a disaster below. */
    private const val RELIEF_SEVERITY_FLOOR = 10

    /**
     * Spawn profile per region: kind -> base weight in permille per
     * region-year before the era factor. Totals sit near 46..58, so
     * a given region is forewarned roughly once a decade-plus and
     * the world rarely presses against the 3-disaster cap outside a
     * turmoil era.
     */
    private val SPAWN_PROFILES: Map<RegionId, List<Pair<DisasterKind, Int>>> =
        mapOf(
            RegionId.CENTRAL_PLAINS to listOf(
                DisasterKind.FAMINE to 10,
                DisasterKind.DROUGHT to 12,
                DisasterKind.PLAGUE to 12,
                DisasterKind.FLOOD to 10,
                DisasterKind.HARSH_WINTER to 6
            ),
            RegionId.NORTHERN_PLAINS to listOf(
                DisasterKind.HARSH_WINTER to 30,
                DisasterKind.DROUGHT to 10,
                DisasterKind.FAMINE to 10,
                DisasterKind.PLAGUE to 6
            ),
            RegionId.DESERTS to listOf(
                DisasterKind.DROUGHT to 34,
                DisasterKind.FAMINE to 12,
                DisasterKind.PLAGUE to 5
            ),
            RegionId.SOUTHERN_BORDER to listOf(
                DisasterKind.PLAGUE to 26,
                DisasterKind.FLOOD to 14,
                DisasterKind.DROUGHT to 8
            ),
            RegionId.COASTS to listOf(
                DisasterKind.FLOOD to 30,
                DisasterKind.PLAGUE to 10,
                DisasterKind.DROUGHT to 6
            ),
            RegionId.VERDANT_BASIN to listOf(
                DisasterKind.FLOOD to 24,
                DisasterKind.DROUGHT to 18,
                DisasterKind.PLAGUE to 8,
                DisasterKind.FAMINE to 8
            ),
            RegionId.ASHEN_WASTES to listOf(
                DisasterKind.MINE_COLLAPSE to 34,
                DisasterKind.DROUGHT to 10,
                DisasterKind.HARSH_WINTER to 8
            ),
            RegionId.JADE_ARCHIPELAGO to listOf(
                DisasterKind.FLOOD to 22,
                DisasterKind.PLAGUE to 20,
                DisasterKind.DROUGHT to 5
            )
        )

    /** Seed (populationIndex, prosperity) per region, before jitter. */
    private val POPULATION_PROFILES: Map<RegionId, Pair<Int, Int>> = mapOf(
        RegionId.CENTRAL_PLAINS to (115 to 62),
        RegionId.NORTHERN_PLAINS to (92 to 48),
        RegionId.DESERTS to (70 to 38),
        RegionId.SOUTHERN_BORDER to (95 to 50),
        RegionId.COASTS to (108 to 58),
        RegionId.VERDANT_BASIN to (112 to 66),
        RegionId.ASHEN_WASTES to (62 to 34),
        RegionId.JADE_ARCHIPELAGO to (88 to 55)
    )

    // ------------------------------------------------------------ seeding

    /**
     * Seeds missing regional populations and canonicalizes / clamps
     * existing ones without resetting them; idempotent, old-save
     * safe, dead character unchanged. Output is sorted by regionId
     * and capped at [AiTuning.MAX_POPULATIONS].
     */
    fun ensureSeeded(character: Character, rng: SeededRNG): Character {
        if (!character.isAlive) return character
        val existing = LinkedHashMap<String, RegionPopulation>()
        for (population in character.expansion.ai.populations) {
            val region = AiSanitizer.canonicalRegionId(population.regionId)
                ?: continue
            // First wins, matching the sanitizer's dedupe rule.
            if (region !in existing) {
                existing[region] = population.copy(
                    regionId = region,
                    populationIndex = population.populationIndex.coerceIn(
                        AiTuning.POPULATION_INDEX_MIN,
                        AiTuning.POPULATION_INDEX_MAX
                    ),
                    prosperity = population.prosperity.coerceIn(0, 100),
                    lastMigrationAge = population.lastMigrationAge
                        .coerceIn(-100, Int.MAX_VALUE),
                    disasterCooldownUntilAge = population
                        .disasterCooldownUntilAge.coerceAtLeast(-1)
                )
            }
        }
        val populations = RegionId.activeRegions
            .sortedBy { it.name }
            .map { region ->
                existing[region.name] ?: seedPopulation(region, rng)
            }
            .take(AiTuning.MAX_POPULATIONS)
        if (populations == character.expansion.ai.populations) return character
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(populations = populations)
            )
        )
    }

    private fun seedPopulation(
        region: RegionId,
        rng: SeededRNG
    ): RegionPopulation {
        val profile = POPULATION_PROFILES.getValue(region)
        val fork = rng.fork("ai-population-seed-${region.name}")
        return RegionPopulation(
            regionId = region.name,
            populationIndex = (profile.first + fork.nextInt(-6..6)).coerceIn(
                AiTuning.POPULATION_INDEX_MIN,
                AiTuning.POPULATION_INDEX_MAX
            ),
            prosperity = (profile.second + fork.nextInt(-4..4))
                .coerceIn(0, 100),
            lastMigrationAge = -100
        )
    }

    /** Profile prosperity a calm region drifts back toward. */
    internal fun profileProsperity(regionId: String): Int =
        RegionId.activeRegions.firstOrNull { it.name == regionId }
            ?.let { POPULATION_PROFILES.getValue(it).second } ?: 50

    // ------------------------------------------------------------ weights

    /**
     * Era spawn factor in permille (1000 = x1.0) — the ONE source
     * for era disaster frequency (EraEngine carries no duplicate):
     * TURMOIL x1.6, STAGNATION x1.0, RECOVERY x0.8, PROSPERITY
     * x0.6, plus a small bounded push from the era indices (+4 per
     * turmoil point above 50, -2 per prosperity point above 50),
     * clamped 300..2000. An unknown era kind reads as neutral x1.0.
     */
    internal fun eraFactorPermille(era: EraState): Int {
        val base = when (era.kind.trim().uppercase()) {
            EraKind.TURMOIL.name -> 1600
            EraKind.STAGNATION.name -> 1000
            EraKind.RECOVERY.name -> 800
            EraKind.PROSPERITY.name -> 600
            else -> 1000
        }
        val indexPush = (era.turmoilIndex.coerceIn(0, 100) - 50) * 4 -
            (era.prosperityIndex.coerceIn(0, 100) - 50) * 2
        return (base + indexPush).coerceIn(300, 2000)
    }

    /**
     * Effective spawn weight (permille per region-year) of one
     * [kind] in one [region] under [era]; 0 when the region's
     * profile never produces that kind.
     */
    internal fun spawnWeightPermille(
        region: RegionId,
        kind: DisasterKind,
        era: EraState
    ): Int {
        val base = SPAWN_PROFILES[region]
            ?.firstOrNull { it.first == kind }?.second ?: 0
        return base * eraFactorPermille(era) / 1000
    }

    /** Total effective spawn weight (permille) for one region-year. */
    internal fun totalSpawnWeightPermille(
        region: RegionId,
        era: EraState
    ): Int = DisasterKind.entries.sumOf { kind ->
        spawnWeightPermille(region, kind, era)
    }

    /**
     * True while [regionId] is inside its post-disaster cooldown,
     * read from history: the newest DISASTER_ENDED line for the
     * region is less than [COOLDOWN_YEARS] before [age]. Legacy
     * fallback only — the persisted population stamp below is the
     * authority (history prunes; the stamp does not).
     */
    internal fun isOnCooldown(
        history: List<WorldHistoryEntry>,
        regionId: String,
        age: Int
    ): Boolean {
        val lastEnded = history
            .filter { it.kind == "DISASTER_ENDED" && it.regionId == regionId }
            .maxOfOrNull { it.age } ?: return false
        return age - lastEnded < COOLDOWN_YEARS
    }

    /** Persisted-stamp cooldown: spawning resumes at the stamp. */
    internal fun isOnCooldown(
        population: RegionPopulation?,
        age: Int
    ): Boolean =
        population != null &&
            population.disasterCooldownUntilAge > age

    /** ACTIVE years for a severity: 1 (below 35), 2 (35..69), 3 (70+). */
    internal fun activeYearsFor(severity: Int): Int =
        (1 + severity.coerceIn(0, 100) / 35).coerceIn(1, 3)

    /** RECOVERY years for a severity: 1, or 2 at severity >= 60. */
    internal fun recoveryYearsFor(severity: Int): Int =
        (1 + severity.coerceIn(0, 100) / 60).coerceIn(1, 2)

    // ------------------------------------------------------------ tick

    /** Per-region adjustment accumulator for one tick. */
    private class AdjustmentAcc {
        var price: Int = 0
        var grain: Int = 0
        var herb: Int = 0
        var route: Int = 0
    }

    /**
     * One year of disasters: advance every existing disaster one
     * phase-step (applying ACTIVE / faded RECOVERY effects), drift
     * calm regions' prosperity home, then roll spawns for eligible
     * regions under the cap. State changes are already applied to
     * the returned character; [AiDisasterEffects] only reports.
     */
    fun tickYear(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Pair<Character, AiDisasterEffects> {
        if (!character.isAlive) return character to AiDisasterEffects()
        val seeded = ensureSeeded(character, rng)
        val age = seeded.currentAge
        val ai = seeded.expansion.ai
        val era = ai.era
        val playerRegion = seeded.location.region.canonical().name
        val knownSectIds = allSects.map { it.id }.toSet()

        val populations = sortedMapOf<String, RegionPopulation>()
        for (population in ai.populations) {
            populations[population.regionId] = population
        }
        var families = ai.families
        var sectAgents = ai.sectAgents
        var history = ai.worldHistory
        val newEntries = mutableListOf<WorldHistoryEntry>()
        val gossip = mutableListOf<GossipItem>()
        var salient = 0
        var playerHealthDelta = 0
        val adjustments = sortedMapOf<String, AdjustmentAcc>()
        fun acc(regionId: String): AdjustmentAcc =
            adjustments.getOrPut(regionId) { AdjustmentAcc() }

        fun record(
            kind: String,
            regionId: String,
            actorId: String,
            texts: Triple<String, String, String>,
            importance: Int,
            negative: Boolean,
            gossipId: String,
            salientBeat: Boolean
        ) {
            val entry = WorldHistoryEntry(
                age = age,
                kind = kind,
                regionId = regionId,
                actorId = actorId,
                eraKind = era.kind.trim().uppercase()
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
            gossip += WorldHistorySupport.gossip(
                id = gossipId,
                character = seeded,
                regionId = regionId,
                texts = texts,
                negative = negative,
                age = age
            )
            if (salientBeat) salient++
        }

        fun driftPopulation(
            regionId: String,
            prosperityDelta: Int,
            populationDelta: Int
        ) {
            val current = populations[regionId] ?: return
            populations[regionId] = current.copy(
                prosperity = (current.prosperity + prosperityDelta)
                    .coerceIn(0, 100),
                populationIndex = (current.populationIndex + populationDelta)
                    .coerceIn(
                        AiTuning.POPULATION_INDEX_MIN,
                        AiTuning.POPULATION_INDEX_MAX
                    )
            )
        }

        /** Full ACTIVE-year effects for one disaster (see class doc). */
        fun applyActiveEffects(disaster: DisasterState, kind: DisasterKind) {
            val s = disaster.severity.coerceIn(0, 100)
            val a = acc(disaster.regionId)
            var prosperityDelta = 0
            var populationDelta = 0
            when (kind) {
                DisasterKind.DROUGHT -> {
                    a.grain -= 6 + s / 6
                    a.price += 4 + s / 8
                    prosperityDelta = -(1 + s / 30)
                    populationDelta = -(s / 45)
                }
                DisasterKind.FAMINE -> {
                    a.grain -= 10 + s / 5
                    a.price += 8 + s / 6
                    prosperityDelta = -(2 + s / 25)
                    populationDelta = -(1 + s / 35)
                }
                DisasterKind.FLOOD -> {
                    a.route -= 6 + s / 6
                    a.grain -= 5 + s / 8
                    a.herb -= 3 + s / 12
                    a.price += 3 + s / 10
                    prosperityDelta = -(1 + s / 30)
                }
                DisasterKind.PLAGUE -> {
                    a.herb -= 8 + s / 6
                    a.price += 5 + s / 8
                    prosperityDelta = -(2 + s / 30)
                    populationDelta = -(2 + s / 25)
                }
                DisasterKind.MINE_COLLAPSE -> {
                    a.price += 6 + s / 7
                    a.route -= 2 + s / 20
                    prosperityDelta = -(2 + s / 30)
                    populationDelta = -(s / 60)
                }
                DisasterKind.HARSH_WINTER -> {
                    a.grain -= 7 + s / 7
                    a.route -= 7 + s / 7
                    a.price += 5 + s / 9
                    prosperityDelta = -(1 + s / 30)
                    populationDelta = -(s / 50)
                }
            }
            driftPopulation(disaster.regionId, prosperityDelta, populationDelta)

            // Family strain: bounded, floored, never ruinous.
            val familyStrain = 1 + s / 40
            families = families.map { family ->
                val familyRegion = AiSanitizer.canonicalRegionId(family.regionId)
                if (familyRegion != disaster.regionId ||
                    family.resources <= FAMILY_RESOURCES_FLOOR
                ) {
                    family
                } else {
                    family.copy(
                        resources = maxOf(
                            FAMILY_RESOURCES_FLOOR,
                            family.resources - familyStrain
                        )
                    )
                }
            }

            // Controller strain via the territory layer, when seeded.
            val controllerId = ai.territories
                .firstOrNull { territory ->
                    AiSanitizer.canonicalRegionId(territory.regionId) ==
                        disaster.regionId
                }?.controllerSectId?.trim().orEmpty()
            if (controllerId.isNotEmpty() &&
                (knownSectIds.isEmpty() || controllerId in knownSectIds)
            ) {
                val sectStrain = 1 + s / 45
                sectAgents = sectAgents.map { agent ->
                    if (agent.sectId != controllerId ||
                        agent.stability <= SECT_STABILITY_FLOOR
                    ) {
                        agent
                    } else {
                        agent.copy(
                            stability = maxOf(
                                SECT_STABILITY_FLOOR,
                                agent.stability - sectStrain
                            )
                        )
                    }
                }
            }

            // Player pressure: at most 1 health, floored, never lethal.
            if (disaster.regionId == playerRegion &&
                s >= PLAYER_HEALTH_SEVERITY_MIN
            ) {
                playerHealthDelta -= 1
            }
        }

        /** Faded RECOVERY-year effects: a third of the adjustments. */
        fun applyRecoveryEffects(disaster: DisasterState, kind: DisasterKind) {
            val s = disaster.severity.coerceIn(0, 100)
            val a = acc(disaster.regionId)
            when (kind) {
                DisasterKind.DROUGHT -> {
                    a.grain -= (6 + s / 6) / 3
                    a.price += (4 + s / 8) / 3
                }
                DisasterKind.FAMINE -> {
                    a.grain -= (10 + s / 5) / 3
                    a.price += (8 + s / 6) / 3
                }
                DisasterKind.FLOOD -> {
                    a.route -= (6 + s / 6) / 3
                    a.grain -= (5 + s / 8) / 3
                    a.herb -= (3 + s / 12) / 3
                    a.price += (3 + s / 10) / 3
                }
                DisasterKind.PLAGUE -> {
                    a.herb -= (8 + s / 6) / 3
                    a.price += (5 + s / 8) / 3
                }
                DisasterKind.MINE_COLLAPSE -> {
                    a.price += (6 + s / 7) / 3
                    a.route -= (2 + s / 20) / 3
                }
                DisasterKind.HARSH_WINTER -> {
                    a.grain -= (7 + s / 7) / 3
                    a.route -= (7 + s / 7) / 3
                    a.price += (5 + s / 9) / 3
                }
            }
            val current = populations[disaster.regionId]
            val populationDelta =
                if (current != null &&
                    current.populationIndex < AiTuning.POPULATION_INDEX_BASE
                ) {
                    1
                } else {
                    0
                }
            driftPopulation(disaster.regionId, 2, populationDelta)
        }

        // ---- advance existing disasters, sorted for determinism.
        // Unknown kind/region and over-cap excess drop with an
        // ended history line (+ cooldown), never silently; an
        // unknown phase converts to a full WARNING year below.
        val survivors = mutableListOf<DisasterState>()
        fun dropWithEndedLine(disaster: DisasterState) {
            val region = AiSanitizer.canonicalRegionId(disaster.regionId)
            val texts = droppedTexts(disaster)
            record(
                kind = "DISASTER_ENDED",
                regionId = region ?: "",
                actorId = "",
                texts = texts,
                importance = 2,
                negative = false,
                gossipId = "gossip_disaster_${disaster.id}_dropped_$age",
                salientBeat = region == playerRegion
            )
            if (region != null) {
                val current = populations[region]
                if (current != null) {
                    populations[region] = current.copy(
                        disasterCooldownUntilAge = maxOf(
                            current.disasterCooldownUntilAge,
                            age + COOLDOWN_YEARS
                        )
                    )
                }
            }
        }
        val validExisting = mutableListOf<Triple<DisasterState, DisasterKind, DisasterPhase>>()
        for (disaster in ai.disasters.sortedWith(
            compareBy({ it.regionId }, { it.id })
        )) {
            val region = AiSanitizer.canonicalRegionId(disaster.regionId)
            val kind = DisasterKind.entries.firstOrNull {
                it.name == disaster.kind.trim().uppercase()
            }
            if (region == null || kind == null) {
                dropWithEndedLine(disaster)
                continue
            }
            val knownPhase = DisasterPhase.entries.firstOrNull {
                it.name == disaster.phase.trim().uppercase()
            }
            val phase = knownPhase ?: DisasterPhase.WARNING
            validExisting += Triple(
                disaster.copy(
                    regionId = region,
                    kind = kind.name,
                    phase = phase.name,
                    severity = disaster.severity.coerceIn(0, 100),
                    // Unknown phase: a full forewarning year still
                    // to run. The tick's WARNING branch decrements
                    // yearsLeft above FOREWARN, so FOREWARN+1 here
                    // survives this tick as warning and strikes
                    // next tick — exactly the spawned lifecycle.
                    yearsLeft = if (knownPhase == null) {
                        AiTuning.DISASTER_FOREWARN_YEARS + 1
                    } else {
                        disaster.yearsLeft
                    },
                    forewarnedAge = if (knownPhase == null) {
                        age
                    } else {
                        disaster.forewarnedAge
                    }
                ),
                kind,
                phase
            )
        }
        val existing = validExisting
            .sortedWith(compareBy({ it.first.regionId }, { it.first.id }))
        for (excess in existing.drop(AiTuning.MAX_ACTIVE_DISASTERS)) {
            dropWithEndedLine(excess.first)
        }
        val advancing = existing.take(AiTuning.MAX_ACTIVE_DISASTERS)

        for ((disaster, kind, phase) in advancing) {
            val salientBeat = disaster.regionId == playerRegion ||
                disaster.severity >= 75
            when (phase) {
                DisasterPhase.WARNING -> {
                    if (disaster.yearsLeft > AiTuning.DISASTER_FOREWARN_YEARS) {
                        // Still forewarning: no damage, no adjustment.
                        // A disaster forewarned THIS age (unknown-phase
                        // conversion, here or in the sanitizer) gets
                        // its forewarned record now; spawned warnings
                        // were recorded at spawn, last tick.
                        if (disaster.forewarnedAge == age) {
                            record(
                                kind = "DISASTER_FOREWARNED",
                                regionId = disaster.regionId,
                                actorId = "",
                                texts = warningTexts(kind, disaster.regionId),
                                importance = 2,
                                negative = true,
                                gossipId = "gossip_disaster_" +
                                    "${disaster.id}_forewarned_$age",
                                salientBeat = salientBeat
                            )
                        }
                        survivors += disaster.copy(
                            yearsLeft = disaster.yearsLeft - 1
                        )
                    } else {
                        // The warned year has passed; it strikes now and
                        // this tick counts as the first ACTIVE year.
                        applyActiveEffects(disaster, kind)
                        record(
                            kind = "DISASTER_STARTED",
                            regionId = disaster.regionId,
                            actorId = "",
                            texts = startedTexts(kind, disaster.regionId),
                            importance = if (disaster.severity >= 80) 3 else 2,
                            negative = true,
                            gossipId = "gossip_disaster_${disaster.id}_started_$age",
                            salientBeat = salientBeat
                        )
                        val remaining = activeYearsFor(disaster.severity) - 1
                        survivors += if (remaining > 0) {
                            disaster.copy(
                                phase = DisasterPhase.ACTIVE.name,
                                yearsLeft = remaining
                            )
                        } else {
                            disaster.copy(
                                phase = DisasterPhase.RECOVERY.name,
                                yearsLeft = recoveryYearsFor(disaster.severity)
                            )
                        }
                    }
                }
                DisasterPhase.ACTIVE -> {
                    applyActiveEffects(disaster, kind)
                    val remaining = disaster.yearsLeft - 1
                    if (remaining > 0) {
                        survivors += disaster.copy(yearsLeft = remaining)
                    } else {
                        record(
                            kind = "DISASTER_EASING",
                            regionId = disaster.regionId,
                            actorId = "",
                            texts = easingTexts(kind, disaster.regionId),
                            importance = 1,
                            negative = false,
                            gossipId = "gossip_disaster_${disaster.id}_easing_$age",
                            salientBeat = disaster.regionId == playerRegion
                        )
                        survivors += disaster.copy(
                            phase = DisasterPhase.RECOVERY.name,
                            yearsLeft = recoveryYearsFor(disaster.severity)
                        )
                    }
                }
                DisasterPhase.RECOVERY -> {
                    applyRecoveryEffects(disaster, kind)
                    val remaining = disaster.yearsLeft - 1
                    if (remaining > 0) {
                        survivors += disaster.copy(yearsLeft = remaining)
                    } else {
                        record(
                            kind = "DISASTER_ENDED",
                            regionId = disaster.regionId,
                            actorId = "",
                            texts = endedTexts(kind, disaster.regionId),
                            importance = 2,
                            negative = false,
                            gossipId = "gossip_disaster_${disaster.id}_ended_$age",
                            salientBeat = salientBeat
                        )
                        // Removed: the persisted stamp starts the
                        // cooldown (history is only a fallback).
                        val current = populations[disaster.regionId]
                        if (current != null) {
                            populations[disaster.regionId] =
                                current.copy(
                                    disasterCooldownUntilAge = maxOf(
                                        current.disasterCooldownUntilAge,
                                        age + COOLDOWN_YEARS
                                    )
                                )
                        }
                    }
                }
            }
        }

        // ---- calm regions drift prosperity home, 1 point a year
        val disasterRegions = survivors.map { it.regionId }.toSet()
        for (regionId in populations.keys.sorted()) {
            if (regionId in disasterRegions) continue
            val current = populations.getValue(regionId)
            val target = profileProsperity(regionId)
            val step = when {
                current.prosperity < target -> 1
                current.prosperity > target -> -1
                else -> 0
            }
            if (step != 0) driftPopulation(regionId, step, 0)
        }

        // ---- spawn rolls, sorted by region name, under the cap
        for (region in RegionId.activeRegions.sortedBy { it.name }) {
            if (survivors.size >= AiTuning.MAX_ACTIVE_DISASTERS) break
            if (region.name in disasterRegions) continue
            if (isOnCooldown(populations[region.name], age)) continue
            if (isOnCooldown(history, region.name, age)) continue
            val totalWeight = totalSpawnWeightPermille(region, era)
            if (totalWeight <= 0) continue
            val fork = rng.fork("ai-disaster-spawn-${region.name}-$age")
            if (fork.nextInt(0..999) >= totalWeight) continue
            // Weighted kind pick from the same fork, profile order.
            var roll = fork.nextInt(0 until totalWeight)
            var picked: DisasterKind? = null
            for (kind in DisasterKind.entries) {
                val weight = spawnWeightPermille(region, kind, era)
                if (weight <= 0) continue
                if (roll < weight) {
                    picked = kind
                    break
                }
                roll -= weight
            }
            val kind = picked ?: continue
            val severity = rng.fork("ai-disaster-severity-${region.name}-$age")
                .nextInt(SEVERITY_MIN..SEVERITY_MAX)
            var id = "disaster_${region.name.lowercase()}_${age}_" +
                kind.name.lowercase()
            var suffix = 2
            while (survivors.any { it.id == id }) {
                id = "disaster_${region.name.lowercase()}_${age}_" +
                    "${kind.name.lowercase()}_$suffix"
                suffix++
            }
            survivors += DisasterState(
                id = id,
                kind = kind.name,
                regionId = region.name,
                severity = severity,
                phase = DisasterPhase.WARNING.name,
                startedAge = age,
                yearsLeft = AiTuning.DISASTER_FOREWARN_YEARS,
                forewarnedAge = age
            )
            record(
                kind = "DISASTER_FOREWARNED",
                regionId = region.name,
                actorId = "",
                texts = warningTexts(kind, region.name),
                importance = 2,
                negative = true,
                gossipId = "gossip_disaster_${id}_forewarned_$age",
                salientBeat = region.name == playerRegion || severity >= 75
            )
        }

        val sortedSurvivors = survivors.sortedWith(
            compareBy({ it.regionId }, { it.id })
        )
        var result = seeded.copy(
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    disasters = sortedSurvivors,
                    populations = populations.values.sortedBy { it.regionId },
                    families = families,
                    sectAgents = sectAgents,
                    worldHistory = history
                )
            )
        )
        if (playerHealthDelta < 0 &&
            result.stats.health > PLAYER_HEALTH_FLOOR
        ) {
            result = result.copy(
                stats = result.stats.copy(
                    health = maxOf(
                        PLAYER_HEALTH_FLOOR,
                        result.stats.health + playerHealthDelta
                    )
                )
            )
        }

        fun deltaMap(selector: (AdjustmentAcc) -> Int, range: IntRange) =
            adjustments.entries
                .map { it.key to selector(it.value).coerceIn(range) }
                .filter { it.second != 0 }
                .toMap(sortedMapOf())

        return result to AiDisasterEffects(
            gossipSeeds = gossip,
            historyEntries = newEntries,
            adjustments = AiWorldAdjustments(
                priceDeltaPercent = deltaMap({ it.price }, -30..40),
                grainSupplyDelta = deltaMap({ it.grain }, -40..20),
                herbSupplyDelta = deltaMap({ it.herb }, -40..20),
                routeSafetyDelta = deltaMap({ it.route }, -40..20)
            ),
            salientCount = salient
        )
    }

    // ------------------------------------------------------------ relief

    /**
     * Integration hook for relief events: help arriving in
     * [regionId] softens its disaster. [magnitude] clamps 1..50;
     * severity falls by magnitude/2 (floor min(severity,
     * [RELIEF_SEVERITY_FLOOR]) — relief blunts, it does not erase,
     * and never RAISES a disaster already below the floor),
     * an ACTIVE disaster may lose a year (magnitude >= 25, never
     * below 1 year left), and regional prosperity rises by
     * magnitude/10 (1..5, clamped 0..100). Works in WARNING too
     * (preparation). No disaster in the region, an unknown region,
     * or a dead character returns the character unchanged with
     * empty effects. History DISASTER_RELIEF importance 2, actor
     * "player", plus a positive gossip seed; salient 1.
     */
    fun applyRelief(
        character: Character,
        regionId: String,
        magnitude: Int
    ): Pair<Character, AiDisasterEffects> {
        if (!character.isAlive) return character to AiDisasterEffects()
        val region = AiSanitizer.canonicalRegionId(regionId)
            ?: return character to AiDisasterEffects()
        val ai = character.expansion.ai
        val target = ai.disasters
            .filter {
                AiSanitizer.canonicalRegionId(it.regionId) == region &&
                    it.phase.trim().uppercase() != DisasterPhase.RECOVERY.name
            }
            .sortedBy { it.id }
            .firstOrNull()
            ?: return character to AiDisasterEffects()
        val kind = DisasterKind.entries.firstOrNull {
            it.name == target.kind.trim().uppercase()
        } ?: return character to AiDisasterEffects()

        val mag = magnitude.coerceIn(1, 50)
        val softened = target.copy(
            regionId = region,
            kind = kind.name,
            severity = maxOf(
                minOf(
                    target.severity.coerceIn(0, 100),
                    RELIEF_SEVERITY_FLOOR
                ),
                target.severity.coerceIn(0, 100) - mag / 2
            ),
            yearsLeft = if (
                target.phase.trim().uppercase() == DisasterPhase.ACTIVE.name
            ) {
                maxOf(1, target.yearsLeft - mag / 25)
            } else {
                target.yearsLeft
            }
        )
        val disasters = ai.disasters.map {
            if (it.id == target.id) softened else it
        }
        val prosperityGain = (mag / 10).coerceIn(1, 5)
        val populations = ai.populations.map { population ->
            if (AiSanitizer.canonicalRegionId(population.regionId) == region) {
                population.copy(
                    prosperity = (population.prosperity + prosperityGain)
                        .coerceIn(0, 100)
                )
            } else {
                population
            }
        }
        val age = character.currentAge
        val texts = reliefTexts(kind, region)
        val entry = WorldHistoryEntry(
            age = age,
            kind = "DISASTER_RELIEF",
            regionId = region,
            actorId = "player",
            eraKind = ai.era.kind.trim().uppercase()
                .takeIf { name -> EraKind.entries.any { it.name == name } }
                ?: "",
            textEn = texts.first,
            textAr = texts.second,
            textZh = texts.third,
            importance = 2
        )
        val history = WorldHistorySupport.append(ai.worldHistory, entry)
        val result = character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    disasters = disasters,
                    populations = populations,
                    worldHistory = history
                )
            )
        )
        return result to AiDisasterEffects(
            gossipSeeds = listOf(
                WorldHistorySupport.gossip(
                    id = "gossip_disaster_${target.id}_relief_$age",
                    character = character,
                    regionId = region,
                    texts = texts,
                    negative = false,
                    age = age
                )
            ),
            historyEntries = if (history != ai.worldHistory) {
                listOf(entry)
            } else {
                emptyList()
            },
            salientCount = 1
        )
    }

    // ------------------------------------------------------------ texts

    /**
     * Ended line for a disaster dropped as unknown kind/region or
     * over-cap excess: the calamity is recorded as over, with the
     * raw vocabulary named (trimmed), instead of vanishing.
     */
    internal fun droppedTexts(
        disaster: DisasterState
    ): Triple<String, String, String> {
        val kind = disaster.kind.trim().take(40).ifBlank { "unknown" }
        val region = AiSanitizer.canonicalRegionId(disaster.regionId)
        val label = region?.let { WorldHistorySupport.regionLabel(it) }
        val whereEn = label?.first ?: "unrecorded lands"
        val whereAr = label?.second ?: "أراضٍ غير مسجلة"
        val whereZh = label?.third ?: "无名之地"
        val tag = disaster.id.trim().take(24)
        val suffix = if (tag.isNotBlank()) " [$tag]" else ""
        return Triple(
            "The $kind over $whereEn is over; the reports end " +
                "there, and people count what remains.$suffix",
            "انتهى $kind فوق $whereAr؛ توقفت الأخبار هناك، وأحصى " +
                "الناس ما بقي.$suffix",
            "${whereZh}的${kind}已经结束，消息止于此，人们清点余存。$suffix"
        )
    }

    /**
     * The DISASTER_ENDED entry for a dropped disaster, for
     * AiSanitizer's save path (same line the tick would write).
     */
    internal fun droppedEndedEntry(
        disaster: DisasterState,
        age: Int,
        eraKind: String
    ): WorldHistoryEntry {
        val texts = droppedTexts(disaster)
        return WorldHistoryEntry(
            age = age,
            kind = "DISASTER_ENDED",
            regionId = AiSanitizer.canonicalRegionId(disaster.regionId)
                ?: "",
            actorId = "",
            eraKind = eraKind.trim().uppercase()
                .takeIf { name ->
                    EraKind.entries.any { it.name == name }
                } ?: "",
            textEn = texts.first,
            textAr = texts.second,
            textZh = texts.third,
            importance = 2
        )
    }

    private fun kindLabel(kind: DisasterKind): Triple<String, String, String> =
        when (kind) {
            DisasterKind.DROUGHT -> Triple("drought", "الجفاف", "旱灾")
            DisasterKind.FLOOD -> Triple("flood", "الفيضان", "洪水")
            DisasterKind.PLAGUE -> Triple("plague", "الوباء", "瘟疫")
            DisasterKind.MINE_COLLAPSE ->
                Triple("mine collapse", "انهيار المنجم", "矿难")
            DisasterKind.FAMINE -> Triple("famine", "المجاعة", "饥荒")
            DisasterKind.HARSH_WINTER ->
                Triple("harsh winter", "الشتاء القاسي", "严冬")
        }

    private fun warningTexts(
        kind: DisasterKind,
        regionId: String
    ): Triple<String, String, String> {
        val k = kindLabel(kind)
        val r = WorldHistorySupport.regionLabel(regionId)
        return Triple(
            "Signs of ${k.first} gather over ${r.first}; households " +
                "store grain and watch the roads.",
            "تتجمع علامات ${k.second} فوق ${r.second}؛ تخزن البيوت " +
                "الحبوب وتراقب الطرق.",
            "${r.third}一带${k.third}征兆渐起，家家户户储粮观望。"
        )
    }

    private fun startedTexts(
        kind: DisasterKind,
        regionId: String
    ): Triple<String, String, String> {
        val k = kindLabel(kind)
        val r = WorldHistorySupport.regionLabel(regionId)
        return Triple(
            "The ${k.first} strikes ${r.first} in earnest; markets " +
                "tighten and the roads grow hard.",
            "ضرب ${k.second} ${r.second} بكل قوته؛ ضاقت الأسواق " +
                "وصعبت الطرق.",
            "${k.third}真正袭击${r.third}，市面紧缩，道路艰难。"
        )
    }

    private fun easingTexts(
        kind: DisasterKind,
        regionId: String
    ): Triple<String, String, String> {
        val k = kindLabel(kind)
        val r = WorldHistorySupport.regionLabel(regionId)
        return Triple(
            "The worst of the ${k.first} passes over ${r.first}; " +
                "the land begins to mend.",
            "مرت ذروة ${k.second} عن ${r.second}؛ وبدأت الأرض تتعافى.",
            "${r.third}${k.third}最盛之势已过，土地开始复苏。"
        )
    }

    private fun endedTexts(
        kind: DisasterKind,
        regionId: String
    ): Triple<String, String, String> {
        val k = kindLabel(kind)
        val r = WorldHistorySupport.regionLabel(regionId)
        return Triple(
            "The ${k.first} over ${r.first} is over; fields and " +
                "markets reopen, and people count what remains.",
            "انتهى ${k.second} عن ${r.second}؛ عادت الحقول والأسواق، " +
                "وأحصى الناس ما بقي.",
            "${r.third}${k.third}已经结束，田野与市集重开，人们清点余存。"
        )
    }

    private fun reliefTexts(
        kind: DisasterKind,
        regionId: String
    ): Triple<String, String, String> {
        val k = kindLabel(kind)
        val r = WorldHistorySupport.regionLabel(regionId)
        return Triple(
            "Relief reaches ${r.first} against the ${k.first}; " +
                "grain carts roll and spirits lift.",
            "وصلت الإغاثة إلى ${r.second} في وجه ${k.second}؛ " +
                "تحركت عربات الحبوب وارتفعت المعنويات.",
            "赈济抵达${r.third}以抗${k.third}，粮车滚动，人心稍安。"
        )
    }
}
