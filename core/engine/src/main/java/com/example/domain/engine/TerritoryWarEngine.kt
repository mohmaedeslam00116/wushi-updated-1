package com.example.domain.engine

import com.example.data.model.AiWorldAdjustments
import com.example.data.model.Character
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.TerritoryState
import com.example.data.model.WorldHistoryEntry

/**
 * Territory / war brain (Phase 3, WP-A): who holds each of the 8
 * canonical regions ([RegionId.activeRegions], cap
 * [AiTuning.MAX_TERRITORIES]) and what open war does to that hold.
 *
 * Ownership split: war truth is diplomacy alone —
 * `diplomacy["a|b"] <= AiTuning.DIPLOMACY_WAR_THRESHOLD` means war.
 * [SectAgentEngine] owns sect stat damage and diplomacy drift; this
 * engine owns ONLY control / contestedBy / warExhaustion / truce /
 * safety / lawStrictness, with exactly one diplomacy write: the
 * exhaustion-forced truce rebound to [TRUCE_DIPLOMACY_REBOUND].
 * Territory is authoritative over the market layer's
 * controllingSectId / taxPercent: whenever the returned character's
 * market disagrees with its territory, the market is synced here
 * (tax reset to the new holder's aggression-based rate, route
 * safety cut on a flip/claim). Integration should therefore run
 * this tick after [MarketEngine.ensureSeeded]; a market seeded
 * later still reads the territory controller on the next tick.
 *
 * Seeding ([ensureSeeded], idempotent, old-save safe): one
 * territory per active region, sorted by regionId. The controller
 * is the strongest sect (agent power + influence, missing agent =
 * 50 + 50) whose catalog home canonicalizes to the region; ties
 * break by catalog order, so a save with no sect agents still seeds
 * deterministically. Seeded control is 55..75 from fork
 * `ai-territory-seed-<region>`. The three Phase 3 regions
 * (VERDANT_BASIN / ASHEN_WASTES / JADE_ARCHIPELAGO) always seed
 * UNCLAIMED (controller "", control 0) even if a catalog sect is
 * homed there, so claiming them is visible gameplay; any other
 * region with no home sect also seeds unclaimed. Safety /
 * lawStrictness seed from the region profile below (unclaimed law
 * seeds at half profile: nobody enforces it).
 *
 * Yearly tick ([tickYear]; call once per year — [TerritoryState]
 * carries no lastTickAge, so the caller owns pacing):
 * - Contests: a claimed region whose controller is at war
 *   (diplomacy) with another known sect (catalog ∪ sect agents) is
 *   contested by the strongest such enemy (effective strength =
 *   power + influence + 6 per ally at diplomacy >=
 *   [AiTuning.DIPLOMACY_ALLY_THRESHOLD], ally bonus capped +18).
 *   At most [AiTuning.MAX_WARS_SIMULTANEOUS] regions are contested
 *   at once, strongest attacker first; the rest read as peace this
 *   year. No contest opens while `age < truceUntilAge`.
 * - Control shift: `diff = effAttacker - effDefender`;
 *   `shift = diff / 5` (divisor halved from 10 in the Phase 3
 *   balance pass — at /10 a stronger attacker almost never eroded
 *   control before exhaustion settled the war, so flips were
 *   effectively unreachable; the defender home bonus stays -6),
 *   defender home bonus -6 when the defender's home is the
 *   region, attacker home bonus +4 when the attacker's home is,
 *   plus the player tip below; the total is bounded to
 *   ±[AiTuning.WAR_CONTROL_SHIFT_MAX_PER_YEAR]. Positive shift
 *   erodes control; negative shift consolidates it (cap 100).
 *   Peaceful claimed regions consolidate +2/yr toward 80, and
 *   control above 80 decays -2/yr toward 80 (no permanent
 *   95-control fortress once the war that built it ends).
 * - Player tip (passive): if the player's sect is the attacker or
 *   defender and the player's power score
 *   (`realm.order * 12 + strength / 5`) reaches 60, shift moves
 *   toward the player's side by `min(5, (score - 60) / 15 + 1)`.
 *   Active tipping is [applyPlayerWarAid] (templates, WP-D).
 * - Flip: control <= 0 hands the region to the attacker at control
 *   35 + min(15, overshoot), contested cleared, exhaustion halved,
 *   safety -15, lastChangeAge stamped, market controller / tax /
 *   route safety synced, importance-3 history + gossip. A settled
 *   truce follows the flip (truceUntilAge = age +
 *   [AiTuning.WAR_TRUCE_YEARS], truceSettledAge stamped): the
 *   region-level truce binds whichever side now holds it, so the
 *   loser cannot flip it straight back next year.
 * - Exhaustion: +[AiTuning.WAR_EXHAUSTION_GAIN_PER_YEAR]/yr while
 *   contested, -6/yr in peace. At 100 (and no flip that year) the
 *   war settles: diplomacy rebounds to [TRUCE_DIPLOMACY_REBOUND]
 *   (only ever raised to it, never lowered), truceUntilAge =
 *   age + [AiTuning.WAR_TRUCE_YEARS] with truceSettledAge stamped
 *   (lastChangeAge is NOT stamped — control did not change),
 *   contested cleared, exhaustion drops to 40, importance-3
 *   history + gossip.
 * - Claiming the unclaimed: a sect homed in / adjacent to the
 *   region, or controlling an adjacent territory (see
 *   [adjacentRegions]), with agent influence >= 65 and power >= 55
 *   may mount an expedition when no truce covers the region. The
 *   strongest candidate rolls fork
 *   `ai-territory-claim-<region>-<age>`: chance percent =
 *   `15 + (influence - 65) + (power - 55) / 2`, capped 60. A claim
 *   lands at control [CLAIM_CONTROL], safety -5, market synced,
 *   importance-2 history + gossip. At most one claim per year
 *   world-wide, so expansion reads as events, not a land rush.
 * - Safety / law drift: safety moves at most 4/yr toward the
 *   region profile adjusted by the holder (aggression >= 70: -15,
 *   <= 35: +8; unclaimed: -10; contested: a further -20).
 *   LawStrictness moves at most 3/yr toward profile +
 *   `(aggression - 50) / 3` for a holder, 20 unclaimed, +10 while
 *   contested.
 * - Adjustments ([AiTerritoryEffects.adjustments]) are advisory
 *   pressure for the NEXT market / law tick and must not be
 *   re-applied on top of the market sync already folded into the
 *   returned character: contested regions report price +8%,
 *   routeSafety -4 (halved from -8: at -8/yr against the market's
 *   10% safety reversion, contested roads pinned at 0), tax +2
 *   (war levy — MarketEngine decays tax back toward the holder
 *   rate in peace, so the levy cannot ratchet to the cap
 *   forever), lawStrictness +5;
 *   flip/claim regions price +5%; unclaimed regions routeSafety
 *   -3 and lawStrictness -3; peaceful claimed regions report only
 *   a small lawStrictness drift toward target.
 * - Salient budget: at most [MAX_SALIENT_HISTORY_PER_YEAR]
 *   importance-2 history entries per year (contest starts, claims;
 *   region order wins). Flips and truces are importance 3 and
 *   exempt, bounded instead by the simultaneous-war cap. One
 *   gossip seed rides each appended entry. World history appends
 *   importance-aware under [AiTuning.MAX_WORLD_HISTORY], mirroring
 *   the sanitizer's prune.
 *
 * Pure Character -> Character; iteration sorted everywhere; the
 * caller's [SeededRNG] is only ever forked, never drawn from;
 * persisted math is Int-only; dead character unchanged.
 */
object TerritoryWarEngine {

    /** Control a fresh claim (expedition or player-aided) starts at. */
    const val CLAIM_CONTROL = 35

    /** Base control a war flip starts at, plus bounded overshoot. */
    const val FLIP_CONTROL_BASE = 35

    /** Max control points [applyPlayerWarAid] may shift at once. */
    const val PLAYER_AID_MAX_SHIFT = 10

    /** Diplomacy a forced truce rebounds to (out of war, still cold). */
    const val TRUCE_DIPLOMACY_REBOUND = -30

    /** Importance-2 history entries appended per year at most. */
    const val MAX_SALIENT_HISTORY_PER_YEAR = 2

    /** Exhaustion shed per peaceful year. */
    const val EXHAUSTION_PEACE_DECAY = 6

    /** Exhaustion a forced truce leaves behind (then it decays). */
    const val EXHAUSTION_AFTER_TRUCE = 40

    /** Expeditions that may claim a region per year, world-wide. */
    const val MAX_CLAIMS_PER_YEAR = 1

    private const val SEED_CONTROL_MIN = 55
    private const val SEED_CONTROL_SPAN = 20 // seeded 55..75
    private const val ALLY_BONUS_EACH = 6
    private const val ALLY_BONUS_CAP = 18
    private const val DEFENDER_HOME_BONUS = 6
    private const val ATTACKER_HOME_BONUS = 4
    private const val PEACE_CONSOLIDATION_PER_YEAR = 2
    private const val PEACE_CONTROL_CAP = 80
    private const val FLIP_SAFETY_DROP = 15
    private const val CLAIM_SAFETY_DROP = 5
    private const val MARKET_ROUTE_SAFETY_DROP = 10
    private const val SAFETY_DRIFT_MAX_PER_YEAR = 4
    private const val LAW_DRIFT_MAX_PER_YEAR = 3
    private const val CLAIM_MIN_INFLUENCE = 65
    private const val CLAIM_MIN_POWER = 55
    private const val CLAIM_CHANCE_CAP = 60
    private const val PLAYER_TIP_MIN_SCORE = 60
    private const val PLAYER_TIP_MAX = 5
    private const val TAX_UNCLAIMED = 2
    private const val DEFAULT_AGENT_STAT = 50

    /** Phase 3 regions: always seed unclaimed (visible claiming). */
    private val NEW_REGIONS = setOf(
        RegionId.VERDANT_BASIN, RegionId.ASHEN_WASTES,
        RegionId.JADE_ARCHIPELAGO
    )

    /**
     * Region profile: (safety, lawStrictness) gravity. Safety
     * mirrors MarketEngine's route-safety seeds; law follows how
     * organized the region's towns are (central court roads strict,
     * ash roads barely watched).
     */
    private val PROFILE: Map<RegionId, Pair<Int, Int>> = mapOf(
        RegionId.CENTRAL_PLAINS to (80 to 65),
        RegionId.NORTHERN_PLAINS to (70 to 55),
        RegionId.DESERTS to (55 to 35),
        RegionId.SOUTHERN_BORDER to (60 to 45),
        RegionId.COASTS to (75 to 60),
        RegionId.VERDANT_BASIN to (78 to 50),
        RegionId.ASHEN_WASTES to (45 to 25),
        RegionId.JADE_ARCHIPELAGO to (68 to 45)
    )

    /**
     * Symmetric region adjacency for expeditions: the basin opens
     * off the central / southern / coast roads, the wastes beyond
     * the northern plains and desert, the archipelago off the coast.
     */
    private val ADJACENCY: Map<RegionId, List<RegionId>> = mapOf(
        RegionId.CENTRAL_PLAINS to listOf(
            RegionId.NORTHERN_PLAINS, RegionId.DESERTS,
            RegionId.SOUTHERN_BORDER, RegionId.COASTS,
            RegionId.VERDANT_BASIN
        ),
        RegionId.NORTHERN_PLAINS to listOf(
            RegionId.CENTRAL_PLAINS, RegionId.DESERTS,
            RegionId.ASHEN_WASTES
        ),
        RegionId.DESERTS to listOf(
            RegionId.CENTRAL_PLAINS, RegionId.NORTHERN_PLAINS,
            RegionId.ASHEN_WASTES
        ),
        RegionId.SOUTHERN_BORDER to listOf(
            RegionId.CENTRAL_PLAINS, RegionId.VERDANT_BASIN
        ),
        RegionId.COASTS to listOf(
            RegionId.CENTRAL_PLAINS, RegionId.VERDANT_BASIN,
            RegionId.JADE_ARCHIPELAGO
        ),
        RegionId.VERDANT_BASIN to listOf(
            RegionId.CENTRAL_PLAINS, RegionId.SOUTHERN_BORDER,
            RegionId.COASTS
        ),
        RegionId.ASHEN_WASTES to listOf(
            RegionId.NORTHERN_PLAINS, RegionId.DESERTS
        ),
        RegionId.JADE_ARCHIPELAGO to listOf(RegionId.COASTS)
    )

    /** Canonical names of regions adjacent to [regionId], sorted. */
    fun adjacentRegions(regionId: String): List<String> {
        val canonical = AiSanitizer.canonicalRegionId(regionId)
            ?: return emptyList()
        val region = RegionId.valueOf(canonical)
        return (ADJACENCY[region] ?: emptyList()).map { it.name }.sorted()
    }

    // ------------------------------------------------------------ seeding

    /**
     * Seeds missing territories and clamps existing ones without
     * resetting them; idempotent, old-save safe, dead character
     * unchanged. Existing entries canonicalize (legacy region names
     * fold onto their canonical region, first entry wins a
     * duplicate — the sanitizer's rule). Markets already present
     * are synced to the territory controller (see class doc).
     */
    fun ensureSeeded(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive) return character
        val existing = character.expansion.ai.territories
            .mapNotNull { territory ->
                val region = AiSanitizer.canonicalRegionId(territory.regionId)
                    ?: return@mapNotNull null
                territory.copy(regionId = region)
            }
            .distinctBy { it.regionId }
            .associateBy { it.regionId }

        val territories = RegionId.activeRegions
            .sortedBy { it.name }
            .map { region ->
                val current = existing[region.name]
                if (current == null) {
                    seedTerritory(character, region, allSects, rng)
                } else {
                    clampTerritory(current)
                }
            }
            .take(AiTuning.MAX_TERRITORIES)

        val ai = character.expansion.ai
        val markets = syncMarkets(character, territories, emptySet())
        if (territories == ai.territories && markets == ai.markets) {
            return character
        }
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(territories = territories, markets = markets)
            )
        )
    }

    private fun seedTerritory(
        character: Character,
        region: RegionId,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): TerritoryState {
        val (profileSafety, profileLaw) = PROFILE[region] ?: (70 to 50)
        val controller = if (region in NEW_REGIONS) {
            ""
        } else {
            strongestHomeSect(character, region.name, allSects)
        }
        if (controller.isEmpty()) {
            return TerritoryState(
                regionId = region.name,
                controllerSectId = "",
                control = 0,
                safety = profileSafety,
                lawStrictness = profileLaw / 2
            )
        }
        val fork = rng.fork("ai-territory-seed-${region.name}")
        return TerritoryState(
            regionId = region.name,
            controllerSectId = controller,
            control = SEED_CONTROL_MIN +
                fork.nextInt(0..SEED_CONTROL_SPAN),
            safety = profileSafety,
            lawStrictness = profileLaw
        )
    }

    /** Clamp an existing territory; never resets its state. */
    private fun clampTerritory(territory: TerritoryState): TerritoryState {
        val controller = territory.controllerSectId.trim()
        return territory.copy(
            controllerSectId = controller,
            control = if (controller.isEmpty()) {
                0
            } else {
                territory.control.coerceIn(0, 100)
            },
            // Unclaimed land has no hold to contest.
            contestedBySectId = if (controller.isEmpty()) {
                ""
            } else {
                territory.contestedBySectId.trim()
                    .takeIf { it != controller } ?: ""
            },
            warExhaustion = territory.warExhaustion.coerceIn(0, 100),
            truceUntilAge = territory.truceUntilAge.coerceAtLeast(-1),
            truceSettledAge = territory.truceSettledAge
                .coerceAtLeast(-1),
            lastChangeAge = territory.lastChangeAge.coerceAtLeast(-1),
            safety = territory.safety.coerceIn(0, 100),
            lawStrictness = territory.lawStrictness.coerceIn(0, 100)
        )
    }

    /**
     * Strongest sect (power + influence) homed in [regionName];
     * ties by catalog order (the no-agents fallback); "" if none.
     */
    private fun strongestHomeSect(
        character: Character,
        regionName: String,
        allSects: List<SectInfo>
    ): String {
        val agents = agentsById(character)
        return allSects.withIndex()
            .filter {
                AiSanitizer.canonicalRegionId(it.value.region) == regionName
            }
            .sortedWith(
                compareByDescending<IndexedValue<SectInfo>> {
                    strength(agents[it.value.id])
                }.thenBy { it.index }
            )
            .firstOrNull()?.value?.id ?: ""
    }

    // ------------------------------------------------------------ yearly tick

    /** One candidate history line plus its gossip sentiment. */
    private data class Beat(
        val entry: WorldHistoryEntry,
        val sentiment: GossipSentiment
    )

    /**
     * One year of contests, flips, truces, claims, and drift (see
     * class doc for the full mechanics). State changes are already
     * applied to the returned character; [AiTerritoryEffects]
     * reports what happened and the advisory adjustments.
     */
    fun tickYear(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Pair<Character, AiTerritoryEffects> {
        if (!character.isAlive) return character to AiTerritoryEffects()
        val seeded = ensureSeeded(character, allSects, rng)
        val age = seeded.currentAge
        val ai = seeded.expansion.ai
        val sectById = allSects.associateBy { it.id }
        val agents = agentsById(seeded)
        val knownSectIds = (sectById.keys + agents.keys).sorted()
        val diplomacy = ai.diplomacy.toSortedMap()
        val territories = ai.territories.sortedBy { it.regionId }

        fun effectiveStrength(sectId: String): Int {
            val allies = knownSectIds.count { other ->
                other != sectId && SectAgentEngine().diplomacyBetween(
                    diplomacy, sectId, other
                ) >= AiTuning.DIPLOMACY_ALLY_THRESHOLD
            }
            return strength(agents[sectId]) +
                minOf(ALLY_BONUS_CAP, allies * ALLY_BONUS_EACH)
        }

        fun homeRegion(sectId: String): String? =
            sectById[sectId]?.let { AiSanitizer.canonicalRegionId(it.region) }

        // Contest selection: strongest attacker first, war cap.
        val contestByRegion = territories
            .filter {
                it.controllerSectId.isNotEmpty() &&
                    age >= it.truceUntilAge
            }
            .mapNotNull { territory ->
                val attacker = knownSectIds
                    .filter { other ->
                        other != territory.controllerSectId &&
                            SectAgentEngine().diplomacyBetween(
                                diplomacy, territory.controllerSectId, other
                            ) <= AiTuning.DIPLOMACY_WAR_THRESHOLD
                    }
                    .sortedWith(
                        compareByDescending<String> { effectiveStrength(it) }
                            .thenBy { it }
                    )
                    .firstOrNull() ?: return@mapNotNull null
                territory.regionId to attacker
            }
            .sortedWith(
                compareByDescending<Pair<String, String>> {
                    effectiveStrength(it.second)
                }.thenBy { it.first }
            )
            .take(AiTuning.MAX_WARS_SIMULTANEOUS)
            .toMap()

        val beats = mutableListOf<Beat>()
        val flipOrClaimRegions = mutableSetOf<String>()
        val priceDelta = sortedMapOf<String, Int>()
        val routeSafetyDelta = sortedMapOf<String, Int>()
        val taxDelta = sortedMapOf<String, Int>()
        val lawDelta = sortedMapOf<String, Int>()
        var claimsThisYear = 0

        val updated = territories.map { territory ->
            val region = RegionId.valueOf(territory.regionId)
            val (profileSafety, profileLaw) = PROFILE[region] ?: (70 to 50)
            var current = territory
            val attacker = contestByRegion[territory.regionId]

            when {
                attacker != null -> {
                    val defender = territory.controllerSectId
                    if (territory.contestedBySectId != attacker) {
                        beats += contestBeat(
                            seeded, age, region, defender, attacker, sectById
                        )
                    }
                    val exhaustion = (territory.warExhaustion +
                        AiTuning.WAR_EXHAUSTION_GAIN_PER_YEAR)
                        .coerceIn(0, 100)
                    var shift = (effectiveStrength(attacker) -
                        effectiveStrength(defender)) / 5
                    if (homeRegion(defender) == territory.regionId) {
                        shift -= DEFENDER_HOME_BONUS
                    }
                    if (homeRegion(attacker) == territory.regionId) {
                        shift += ATTACKER_HOME_BONUS
                    }
                    shift += playerTip(seeded, attacker, defender)
                    shift = shift.coerceIn(
                        -AiTuning.WAR_CONTROL_SHIFT_MAX_PER_YEAR,
                        AiTuning.WAR_CONTROL_SHIFT_MAX_PER_YEAR
                    )
                    val control = territory.control - shift
                    current = when {
                        control <= 0 -> {
                            flipOrClaimRegions += territory.regionId
                            beats += flipBeat(
                                seeded, age, region, defender, attacker,
                                sectById
                            )
                            territory.copy(
                                controllerSectId = attacker,
                                control = FLIP_CONTROL_BASE +
                                    minOf(15, -control),
                                contestedBySectId = "",
                                warExhaustion = exhaustion / 2,
                                truceUntilAge = age +
                                    AiTuning.WAR_TRUCE_YEARS,
                                truceSettledAge = age,
                                lastChangeAge = age,
                                safety = (territory.safety -
                                    FLIP_SAFETY_DROP).coerceIn(0, 100)
                            )
                        }
                        exhaustion >= 100 -> {
                            val key = SectAgentEngine().diplomacyKey(
                                defender, attacker
                            )
                            val standing = diplomacy[key] ?: 0
                            if (standing < TRUCE_DIPLOMACY_REBOUND) {
                                diplomacy[key] = TRUCE_DIPLOMACY_REBOUND
                            }
                            beats += truceBeat(
                                seeded, age, region, defender, attacker,
                                sectById
                            )
                            territory.copy(
                                control = control.coerceIn(0, 100),
                                contestedBySectId = "",
                                warExhaustion = EXHAUSTION_AFTER_TRUCE,
                                truceUntilAge = age +
                                    AiTuning.WAR_TRUCE_YEARS,
                                truceSettledAge = age
                            )
                        }
                        else -> territory.copy(
                            control = control.coerceIn(0, 100),
                            contestedBySectId = attacker,
                            warExhaustion = exhaustion
                        )
                    }
                }
                territory.controllerSectId.isEmpty() -> {
                    current = territory.copy(
                        contestedBySectId = "",
                        warExhaustion = (territory.warExhaustion -
                            EXHAUSTION_PEACE_DECAY).coerceAtLeast(0)
                    )
                    if (claimsThisYear < MAX_CLAIMS_PER_YEAR &&
                        age >= territory.truceUntilAge
                    ) {
                        val claimant = claimCandidate(
                            territory, territories, allSects, agents,
                            ::effectiveStrength
                        )
                        if (claimant != null) {
                            val agent = agents[claimant]
                            val chance = (15 +
                                ((agent?.influence ?: DEFAULT_AGENT_STAT) -
                                    CLAIM_MIN_INFLUENCE) +
                                ((agent?.power ?: DEFAULT_AGENT_STAT) -
                                    CLAIM_MIN_POWER) / 2)
                                .coerceIn(0, CLAIM_CHANCE_CAP)
                            val roll = rng.fork(
                                "ai-territory-claim-${territory.regionId}-$age"
                            ).nextInt(0..99)
                            if (roll < chance) {
                                claimsThisYear++
                                flipOrClaimRegions += territory.regionId
                                beats += claimBeat(
                                    seeded, age, region, claimant, sectById
                                )
                                current = current.copy(
                                    controllerSectId = claimant,
                                    control = CLAIM_CONTROL,
                                    lastChangeAge = age,
                                    safety = (current.safety -
                                        CLAIM_SAFETY_DROP).coerceIn(0, 100)
                                )
                            }
                        }
                    }
                }
                else -> {
                    // Peace (incl. war beyond the simultaneous cap and
                    // truces): weariness fades, the hold consolidates.
                    current = territory.copy(
                        contestedBySectId = "",
                        warExhaustion = (territory.warExhaustion -
                            EXHAUSTION_PEACE_DECAY).coerceAtLeast(0),
                        // Consolidate toward the peace cap from
                        // below, decay toward it from above.
                        control = when {
                            territory.control < PEACE_CONTROL_CAP ->
                                minOf(
                                    PEACE_CONTROL_CAP,
                                    territory.control +
                                        PEACE_CONSOLIDATION_PER_YEAR
                                )
                            territory.control > PEACE_CONTROL_CAP ->
                                maxOf(
                                    PEACE_CONTROL_CAP,
                                    territory.control -
                                        PEACE_CONSOLIDATION_PER_YEAR
                                )
                            else -> territory.control
                        }
                    )
                }
            }

            // Safety / law drift toward the holder's profile.
            val contested = current.contestedBySectId.isNotEmpty()
            val holderAgent = agents[current.controllerSectId]
            val aggression = holderAgent?.aggression ?: DEFAULT_AGENT_STAT
            val safetyTarget = (profileSafety + when {
                current.controllerSectId.isEmpty() -> -10
                aggression >= 70 -> -15
                aggression <= 35 -> 8
                else -> 0
            } - if (contested) 20 else 0).coerceIn(0, 100)
            val lawTarget = (when {
                current.controllerSectId.isEmpty() -> 20
                else -> profileLaw + (aggression - 50) / 3
            } + if (contested) 10 else 0).coerceIn(0, 100)
            current = current.copy(
                safety = driftToward(
                    current.safety, safetyTarget, SAFETY_DRIFT_MAX_PER_YEAR
                ),
                lawStrictness = driftToward(
                    current.lawStrictness, lawTarget, LAW_DRIFT_MAX_PER_YEAR
                )
            )

            // Advisory adjustments for the next market / law tick.
            when {
                contested -> {
                    priceDelta[territory.regionId] = 8
                    routeSafetyDelta[territory.regionId] = -4
                    taxDelta[territory.regionId] = 2
                    lawDelta[territory.regionId] = 5
                }
                territory.regionId in flipOrClaimRegions ->
                    priceDelta[territory.regionId] = 5
                current.controllerSectId.isEmpty() -> {
                    routeSafetyDelta[territory.regionId] = -3
                    lawDelta[territory.regionId] = -3
                }
                else -> {
                    val drift = ((lawTarget - current.lawStrictness) / 5)
                        .coerceIn(-5, 5)
                    if (drift != 0) lawDelta[territory.regionId] = drift
                }
            }
            current
        }

        // Salient budget: importance 3 exempt, importance 2 capped.
        var salientBudget = MAX_SALIENT_HISTORY_PER_YEAR
        val appended = beats.filter { beat ->
            when {
                beat.entry.importance >= 3 -> true
                salientBudget > 0 -> {
                    salientBudget--
                    true
                }
                else -> false
            }
        }
        val historyEntries = appended.map { it.entry }
        val gossip = appended.map { beat ->
            val entry = beat.entry
            GossipItem(
                id = "gossip_territory_${entry.regionId}_$age" +
                    "_${entry.kind.lowercase()}",
                characterId = seeded.id,
                contentEn = entry.textEn,
                contentAr = entry.textAr,
                contentZh = entry.textZh,
                type = GossipType.TRUE,
                sentiment = beat.sentiment,
                originCity = if (entry.regionId ==
                    seeded.location.region.canonical().name
                ) {
                    seeded.location.cityEn
                } else {
                    regionLabel(entry.regionId).first
                },
                spreadCount = if (entry.importance >= 3) 4 else 3,
                createdAge = age
            )
        }

        val markets = syncMarkets(seeded, updated, flipOrClaimRegions)
        val result = seeded.copy(
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    territories = updated,
                    diplomacy = diplomacy,
                    markets = markets,
                    worldHistory = appendHistory(ai.worldHistory, historyEntries)
                )
            )
        )
        return result to AiTerritoryEffects(
            gossipSeeds = gossip,
            historyEntries = historyEntries,
            adjustments = AiWorldAdjustments(
                priceDeltaPercent = priceDelta,
                routeSafetyDelta = routeSafetyDelta,
                taxDelta = taxDelta,
                lawStrictnessDelta = lawDelta
            ),
            salientCount = historyEntries.count { it.importance >= 2 }
        )
    }

    /**
     * Active player tipping (WP-D templates / integration): aid
     * [aidSideSectId] in [regionId] by [magnitude], shifting control
     * at most ±[PLAYER_AID_MAX_SHIFT] (magnitude coerces to
     * 0..[PLAYER_AID_MAX_SHIFT]; the side decides direction).
     * Aiding the controller consolidates (cap 100); aiding the
     * contestant erodes control and flips the region if it reaches
     * 0 (same flip settlement as a war tick, including the settled
     * truce, importance-3 history with actor "player"). This
     * return path carries no gossip channel, so EVERY applied aid
     * surfaces as a world-history line instead (flip/claim as
     * above; a plain control shift as importance-1
     * TERRITORY_AID) — aid is never invisible. Aiding a sect in
     * an UNCLAIMED region
     * plants its banner at control 20 + magnitude (importance-2
     * history). Aiding a third party in a claimed, uncontested
     * region is a no-op: aid alone does not reopen a settled war.
     * Unknown region / unseeded territory / dead character return
     * the character unchanged; call [ensureSeeded] first.
     */
    fun applyPlayerWarAid(
        character: Character,
        regionId: String,
        aidSideSectId: String,
        magnitude: Int
    ): Character {
        if (!character.isAlive) return character
        val canonical = AiSanitizer.canonicalRegionId(regionId)
            ?: return character
        val side = aidSideSectId.trim()
        val shift = magnitude.coerceIn(0, PLAYER_AID_MAX_SHIFT)
        if (side.isEmpty() || shift == 0) return character
        val ai = character.expansion.ai
        val territory = ai.territories.firstOrNull { it.regionId == canonical }
            ?: return character
        val age = character.currentAge
        val region = RegionId.valueOf(canonical)

        var beat: Beat? = null
        val updated = when {
            territory.controllerSectId.isEmpty() -> {
                beat = claimBeat(
                    character, age, region, side, emptyMap(), actorId = "player"
                )
                territory.copy(
                    controllerSectId = side,
                    control = 20 + shift,
                    lastChangeAge = age,
                    safety = (territory.safety - CLAIM_SAFETY_DROP)
                        .coerceIn(0, 100)
                )
            }
            side == territory.controllerSectId -> {
                beat = aidBeat(character, age, region, side)
                territory.copy(
                    control = (territory.control + shift).coerceIn(0, 100)
                )
            }
            side == territory.contestedBySectId -> {
                val control = territory.control - shift
                if (control > 0) {
                    beat = aidBeat(character, age, region, side)
                    territory.copy(control = control)
                } else {
                    beat = flipBeat(
                        character, age, region, territory.controllerSectId,
                        side, emptyMap(), actorId = "player"
                    )
                    territory.copy(
                        controllerSectId = side,
                        control = FLIP_CONTROL_BASE + minOf(15, -control),
                        contestedBySectId = "",
                        warExhaustion = territory.warExhaustion / 2,
                        truceUntilAge = age + AiTuning.WAR_TRUCE_YEARS,
                        truceSettledAge = age,
                        lastChangeAge = age,
                        safety = (territory.safety - FLIP_SAFETY_DROP)
                            .coerceIn(0, 100)
                    )
                }
            }
            else -> return character
        }
        if (updated == territory) return character

        val territories = ai.territories.map {
            if (it.regionId == canonical) updated else it
        }
        val flippedOrClaimed = updated.controllerSectId !=
            territory.controllerSectId
        val markets = syncMarkets(
            character, territories,
            if (flippedOrClaimed) setOf(canonical) else emptySet()
        )
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    territories = territories,
                    markets = markets,
                    worldHistory = appendHistory(
                        ai.worldHistory, listOfNotNull(beat?.entry)
                    )
                )
            )
        )
    }

    // ------------------------------------------------------------ helpers

    private fun agentsById(character: Character): Map<String, SectAgentState> =
        character.expansion.ai.sectAgents.associateBy { it.sectId }

    /** Raw sect strength: agent power + influence (missing = 50 + 50). */
    private fun strength(agent: SectAgentState?): Int =
        (agent?.power ?: DEFAULT_AGENT_STAT) +
            (agent?.influence ?: DEFAULT_AGENT_STAT)

    /**
     * Passive player tip toward the player's sect (see class doc):
     * positive helps the attacker, negative the defender, 0 when the
     * player belongs to neither side or is not yet a power.
     */
    private fun playerTip(
        character: Character,
        attacker: String,
        defender: String
    ): Int {
        val playerSect = character.sectId ?: return 0
        if (playerSect != attacker && playerSect != defender) return 0
        val score = character.cultivation.realm.order * 12 +
            character.stats.strength / 5
        if (score < PLAYER_TIP_MIN_SCORE) return 0
        val tip = minOf(
            PLAYER_TIP_MAX, (score - PLAYER_TIP_MIN_SCORE) / 15 + 1
        )
        return if (playerSect == attacker) tip else -tip
    }

    /**
     * Strongest expedition candidate for an unclaimed region: homed
     * in / adjacent to it, or controlling an adjacent territory,
     * with the influence / power to hold new land. Null = nobody
     * reaches (the region stays unclaimed this year).
     */
    private fun claimCandidate(
        territory: TerritoryState,
        territories: List<TerritoryState>,
        allSects: List<SectInfo>,
        agents: Map<String, SectAgentState>,
        effectiveStrength: (String) -> Int
    ): String? {
        val adjacent = adjacentRegions(territory.regionId).toSet()
        val adjacentControllers = territories
            .filter { it.regionId in adjacent }
            .map { it.controllerSectId }
            .filter { it.isNotEmpty() }
            .toSet()
        return allSects
            .filter { sect ->
                val home = AiSanitizer.canonicalRegionId(sect.region)
                val reaches = home != null &&
                    (home == territory.regionId || home in adjacent) ||
                    sect.id in adjacentControllers
                val agent = agents[sect.id]
                reaches && agent != null &&
                    agent.influence >= CLAIM_MIN_INFLUENCE &&
                    agent.power >= CLAIM_MIN_POWER
            }
            .sortedWith(
                compareByDescending<SectInfo> { effectiveStrength(it.id) }
                    .thenBy { it.id }
            )
            .firstOrNull()?.id
    }

    /** Tax percent a holder skims: 3 + aggression / 10 (3..13). */
    private fun taxFor(character: Character, sectId: String): Int {
        if (sectId.isEmpty()) return TAX_UNCLAIMED
        val aggression = agentsById(character)[sectId]?.aggression
            ?: DEFAULT_AGENT_STAT
        return (3 + aggression / 10)
            .coerceIn(0, AiTuning.MARKET_TAX_MAX_PERCENT)
    }

    /**
     * Fold territory control into the market layer: a market whose
     * holder disagrees with its territory takes the territory
     * holder and that holder's tax rate; flip/claim regions also
     * lose route safety. Markets without a territory (none, once
     * seeded) pass through untouched.
     */
    private fun syncMarkets(
        character: Character,
        territories: List<TerritoryState>,
        flipOrClaimRegions: Set<String>
    ): List<MarketState> {
        val byRegion = territories.associateBy { it.regionId }
        return character.expansion.ai.markets.map { market ->
            val territory = byRegion[market.regionId] ?: return@map market
            var synced = market
            if (synced.controllingSectId != territory.controllerSectId) {
                synced = synced.copy(
                    controllingSectId = territory.controllerSectId,
                    taxPercent = taxFor(character, territory.controllerSectId)
                )
            }
            if (market.regionId in flipOrClaimRegions) {
                synced = synced.copy(
                    routeSafety = (synced.routeSafety -
                        MARKET_ROUTE_SAFETY_DROP).coerceIn(0, 100)
                )
            }
            synced
        }
    }

    /** Move [value] toward [target] by at most [maxStep] (at least 1). */
    private fun driftToward(value: Int, target: Int, maxStep: Int): Int {
        val gap = target - value
        if (gap == 0) return value
        val step = gap.coerceIn(-maxStep, maxStep)
        return (value + step).coerceIn(0, 100)
    }

    /**
     * Append world-history lines importance-aware under the cap,
     * mirroring the sanitizer's prune (importance 3 survives first,
     * then newest), result chronological.
     */
    private fun appendHistory(
        existing: List<WorldHistoryEntry>,
        entries: List<WorldHistoryEntry>
    ): List<WorldHistoryEntry> {
        if (entries.isEmpty()) return existing
        val combined = (existing + entries).distinctBy {
            listOf(it.age, it.kind, it.regionId, it.actorId, it.textEn)
        }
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

    private fun regionLabel(regionId: String): Triple<String, String, String> {
        val region = runCatching { RegionId.valueOf(regionId) }.getOrNull()
            ?: return Triple(regionId, regionId, regionId)
        return Triple(region.labelEn, region.labelAr, region.labelZh)
    }

    private fun sectNames(
        sectId: String,
        sectById: Map<String, SectInfo>
    ): Triple<String, String, String> {
        val sect = sectById[sectId]
            ?: return Triple(sectId, sectId, sectId)
        return Triple(sect.nameEn, sect.nameAr, sect.nameZh)
    }

    private fun historyEntry(
        character: Character,
        age: Int,
        kind: String,
        region: RegionId,
        actorId: String,
        importance: Int,
        textEn: String,
        textAr: String,
        textZh: String
    ): WorldHistoryEntry = WorldHistoryEntry(
        age = age,
        kind = kind,
        regionId = region.name,
        actorId = actorId,
        eraKind = character.expansion.ai.era.kind,
        textEn = textEn,
        textAr = textAr,
        textZh = textZh,
        importance = importance
    )

    private fun contestBeat(
        character: Character,
        age: Int,
        region: RegionId,
        defender: String,
        attacker: String,
        sectById: Map<String, SectInfo>
    ): Beat {
        val label = regionLabel(region.name)
        val atk = sectNames(attacker, sectById)
        val def = sectNames(defender, sectById)
        return Beat(
            historyEntry(
                character, age, "TERRITORY_CONTESTED", region, attacker, 2,
                textEn = "War reaches ${label.first}: ${atk.first} " +
                    "contests ${def.first}'s hold on the region.",
                textAr = "الحرب تبلغ ${label.second}: تنازع ${atk.second} " +
                    "${def.second} على حكم المنطقة.",
                textZh = "战火蔓延至${label.third}：${atk.third}争夺" +
                    "${def.third}对该地的掌控。"
            ),
            GossipSentiment.NEGATIVE
        )
    }

    private fun flipBeat(
        character: Character,
        age: Int,
        region: RegionId,
        defender: String,
        attacker: String,
        sectById: Map<String, SectInfo>,
        actorId: String = attacker
    ): Beat {
        val label = regionLabel(region.name)
        val atk = sectNames(attacker, sectById)
        val def = sectNames(defender, sectById)
        return Beat(
            historyEntry(
                character, age, "TERRITORY_TAKEN", region, actorId, 3,
                textEn = "${atk.first} takes ${label.first} from " +
                    "${def.first} after a grinding war; the roads " +
                    "change masters.",
                textAr = "انتزعت ${atk.second} ${label.second} من " +
                    "${def.second} بعد حرب منهكة؛ تغيّر سادة الطرق.",
                textZh = "${atk.third}经苦战自${def.third}手中夺取" +
                    "${label.third}，商路易主。"
            ),
            GossipSentiment.NEGATIVE
        )
    }

    private fun truceBeat(
        character: Character,
        age: Int,
        region: RegionId,
        defender: String,
        attacker: String,
        sectById: Map<String, SectInfo>
    ): Beat {
        val label = regionLabel(region.name)
        val atk = sectNames(attacker, sectById)
        val def = sectNames(defender, sectById)
        return Beat(
            historyEntry(
                character, age, "TERRITORY_TRUCE", region, defender, 3,
                textEn = "Exhausted, ${def.first} and ${atk.first} " +
                    "settle their war over ${label.first}; banners " +
                    "lower for ten years.",
                textAr = "منهكتين، سوّت ${def.second} و${atk.second} " +
                    "حربهما على ${label.second}؛ تنخفض الرايات عشر سنوات.",
                textZh = "${def.third}与${atk.third}力竭言和，停" +
                    "${label.third}之战，偃旗十年。"
            ),
            GossipSentiment.POSITIVE
        )
    }

    /** Plain control-shift aid: importance-1 history surface. */
    private fun aidBeat(
        character: Character,
        age: Int,
        region: RegionId,
        sideSectId: String
    ): Beat {
        val label = regionLabel(region.name)
        return Beat(
            historyEntry(
                character, age, "TERRITORY_AID", region, "player", 1,
                textEn = "Your aid stiffens $sideSectId's war effort " +
                    "in ${label.first}; the lines shift a little.",
                textAr = "عززت مساعدتك مجهود $sideSectId الحربي في " +
                    "${label.second}؛ تحركت الخطوط قليلًا.",
                textZh = "你的援助提振了${sideSectId}在${label.third}的战事，战线微微移动。"
            ),
            GossipSentiment.POSITIVE
        )
    }

    private fun claimBeat(
        character: Character,
        age: Int,
        region: RegionId,
        claimant: String,
        sectById: Map<String, SectInfo>,
        actorId: String = claimant
    ): Beat {
        val label = regionLabel(region.name)
        val sect = sectNames(claimant, sectById)
        return Beat(
            historyEntry(
                character, age, "TERRITORY_CLAIMED", region, actorId, 2,
                textEn = "${sect.first} banners rise over unclaimed " +
                    "${label.first}; its patrols claim the roads.",
                textAr = "ارتفعت رايات ${sect.second} فوق " +
                    "${label.second} التي لم يحكمها أحد؛ دورياتها " +
                    "تطالب بالطرق.",
                textZh = "${sect.third}旗帜升起于无主的${label.third}，" +
                    "巡逻队接管商路。"
            ),
            GossipSentiment.POSITIVE
        )
    }
}
