package com.example.domain.engine

import com.example.data.model.Audience
import com.example.data.model.AuthorityKind
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.CrimeCase
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.WantedRecord

/**
 * What one yearly law tick did (Phase 2, WP0 contract). Mirrors
 * [AiNpcEffects]: [chronicle] already appended (capped),
 * [salientBeats] the player-visible subset
 * (<= [AiTuning.SALIENT_LAW_BEATS_PER_YEAR]), [gossipSeeds] merged by
 * the caller via [AiCoreEngine.mergeGossip] exactly once.
 * [heatDelta] / [bountyDelta] / [prisonYearsImposed] are already
 * applied to the returned character, do NOT re-apply; [dangerDelta]
 * feeds the director only.
 */
data class AiLawEffects(
    val chronicle: List<ChronicleEntry> = emptyList(),
    val salientBeats: List<ChronicleEntry> = emptyList(),
    val gossipSeeds: List<GossipItem> = emptyList(),
    val heatDelta: Int = 0,
    val bountyDelta: Long = 0L,
    val prisonYearsImposed: Int = 0,
    val dangerDelta: Int = 0
)

/**
 * Law, heat, and wanted records (Phase 2).
 *
 * Crime is regional: each (region, authority) pair keeps a
 * [WantedRecord]; each notable criminal deed opens one [CrimeCase]
 * (deduplicated by deedId). The imperial watch always pursues; a deed
 * with a sect context also opens a sect-law record keyed by that
 * sectId. The legacy [Character.bounty] is only a mirror:
 * `bounty = max(bountySilver)` over records, with heat 13 ~= 150
 * silver and heat 67 ~= 800 silver at [BOUNTY_PER_HEAT] silver/heat,
 * so the legacy patrol (150) and prison-execution (800) thresholds
 * keep their meaning.
 *
 * [syncLegacyBounty] is the one place the mirror is reconciled, and
 * every law writer ([onDeed], [onContractCrime], [bribe], [tickYear],
 * [applyBountyDelta]) returns with `bounty == max(bountySilver)`.
 * That invariant is what makes a mismatched field unambiguous at
 * sync entry: it can only be an EXTERNAL write (EventEngine applying
 * a bountyDelta directly to the field), never a stale law write.
 * Field HIGHER than every record: the excess is absorbed into the
 * current region's imperial record (heat rises by excess/12) so the
 * delta is not erased by the mirror write. Field LOWER than the
 * highest record: an external reduction (a negative bountyDelta —
 * bribed clerk, torn warrant, time served) is applied to the
 * records: every record above the field is cut down to it, with
 * heat / evidence / investigation scaled proportionally, and cases
 * whose record clears are resolved. Either way a second sync is a
 * no-op.
 *
 * No double counting: a deed's bountyDelta (already in the field
 * when [onDeed] runs) and the law heat for that same deed are two
 * measures of one crime, so the total is their MAX, not their sum —
 * [onDeed] sets bountySilver = max(existing, newHeat x 12) and the
 * following sync absorbs only field excess beyond that. A contract
 * is the mirror image: [onContractCrime] is the sole writer of its
 * silver (the activity layer must not pre-add to the field), so a
 * +90 contract raises the bounty by exactly 90.
 *
 * Heat decay per year is LOCATION-based (AiTuning HEAT_DECAY_*):
 * -2 while the player is in the record's region, -6 while absent,
 * -10 while absent in a safe haven (heat 0 there and no controlling
 * sect, an unorthodox controlling sect, or UNDERWORLD reputation
 * >= 30); prison doubles decay and pauses investigation, and
 * release clears the sentencing region's imperial record. Statute
 * lengths come from AiTuning's bands (minor <40 severity: 5y, major
 * 40..69: 12y, grave >=70: 25y). A known grave case floors heat at
 * most [GRAVE_HEAT_FLOOR] (12, below the patrol threshold), decaying
 * toward 0 as its statute runs out, so flight always cools the hunt
 * eventually. A SECRET deed opens a case with evidence 0 and heat
 * 0; when the ledger leaks it (visibility no longer SECRET, or
 * spread >= 50) the next tick activates evidence and heat.
 * Investigation grows only while the player is IN the record's
 * region (evidence and watch strength — market routeSafety, or the
 * pursuing sect agent's power — minus smarts); absent, it decays,
 * so fleeing genuinely breaks the trail. At investigation >= 70
 * with heat >= 40 a LAW_ARREST consequence is scheduled through
 * [ConsequenceLedgerEngine.admitScheduled], at most once per
 * [ARREST_COOLDOWN_YEARS] years. At most one salient chronicle /
 * gossip beat surfaces per year (arrest > leak > release >
 * investigation-closing hint > statute expiry); the hint is the
 * telegraphed intention of the watch.
 *
 * [bribe] keeps the legacy bribeWatchBounty economics (cost =
 * bounty/2 clamped 60..450; clears when bounty <= 500, otherwise
 * bountySilver -450) but acts only on the current region's imperial
 * record: heat -40 (or cleared), evidence -25, investigation halved.
 * At investigation >= 80 the watch is too close to buy fully and the
 * bribe only partially lands (heat -15, evidence -10, investigation
 * -10, bountySilver -150, never clears). It returns a short message
 * code for the UI layer to localize: "BRIBE_CLEARED",
 * "BRIBE_REDUCED", "BRIBE_PARTIAL", "BRIBE_NOT_WANTED", or
 * "BRIBE_INSUFFICIENT:<costSilver>" (character unchanged).
 *
 * Pure Character -> Character throughout; sorted iteration by
 * (regionId, authorityId); [SeededRNG] fork-only.
 */
object LawAndWantedEngine {

    /** Silver of bounty per point of heat (13 heat ~= 150, 67 ~= 800). */
    const val BOUNTY_PER_HEAT = 12L

    /** Consequence kind scheduled when an investigation closes in. */
    const val CONSEQUENCE_LAW_ARREST = "LAW_ARREST"

    /** Minimum severity for a deed to open a crime case. */
    const val MIN_CASE_SEVERITY = 25

    /** Years between two LAW_ARREST schedulings. */
    const val ARREST_COOLDOWN_YEARS = 3

    /**
     * Max heat floor while a known grave (severity >= 70) case is
     * open; the actual floor decays with the case's remaining
     * statute (see tickYear), so it never pins the hunt forever.
     */
    const val GRAVE_HEAT_FLOOR = 12

    private const val HINT_STAMP = "LAW_HINT"
    private const val HINT_COOLDOWN_YEARS = 3
    private const val STATUS_SERVING = "SERVING"

    private val CRIMINAL_KINDS = setOf(
        DeedKind.CRIME, DeedKind.THEFT, DeedKind.MURDER,
        DeedKind.BETRAYAL, DeedKind.HARM
    )

    private val IMPERIAL = AuthorityKind.IMPERIAL_WATCH.name

    // ------------------------------------------------------------ seeding

    /**
     * Seeds wanted records from legacy state; idempotent. A legacy
     * bounty with no records becomes one imperial record in the
     * player's region (heat = bounty/12 rounded, clamped 1..100,
     * bountySilver kept exact so the mirror does not move). Once any
     * record exists this never seeds again; later bounty-field
     * increases are absorbed by [syncLegacyBounty] instead.
     */
    fun ensureSeeded(character: Character): Character {
        val ai = character.expansion.ai
        if (ai.wanted.isNotEmpty() || character.bounty <= 0L) {
            return withLaw(character, ai.wanted, ai.crimeCases)
        }
        val heat = ((character.bounty + BOUNTY_PER_HEAT / 2) / BOUNTY_PER_HEAT)
            .toInt().coerceIn(1, AiTuning.STAT_MAX)
        val record = WantedRecord(
            regionId = currentRegion(character),
            authorityId = IMPERIAL,
            heat = heat,
            bountySilver = character.bounty,
            evidence = minOf(80, 25 + heat / 2),
            investigation = heat / 3,
            lastCrimeAge = -1,
            statuteAge = -1,
            status = statusForHeat(heat)
        )
        return withLaw(character, listOf(record), ai.crimeCases)
    }

    // ------------------------------------------------------------ deeds

    /**
     * A recorded deed opens / feeds a crime case and wanted record
     * when it is criminal (CRIME/THEFT/MURDER/BETRAYAL/HARM at
     * severity >= [MIN_CASE_SEVERITY], by the player). Witnessed (or
     * otherwise public) deeds set case evidence 30 + 10 per witness
     * and raise heat by severity/2 in the deed's region; SECRET deeds
     * open the case cold (evidence 0, heat 0) until the ledger leaks
     * them and [tickYear] activates the case. Deduplicated by deedId.
     *
     * Bounty: bountySilver becomes max(existing, newHeat x 12), never
     * existing + heatAdd x 12, and the returned field is
     * max(field, maxSilver) — so a bountyDelta EventEngine already
     * added to the field for this same deed is not counted twice
     * (total = max(delta-inclusive field, law silver)); the caller's
     * [syncLegacyBounty] then absorbs only any field excess beyond
     * the law silver. A field LOWER than the records is an external
     * reduction and is settled first (see [syncLegacyBounty]).
     */
    fun onDeed(character: Character, deed: DeedRecord): Character {
        if (!character.isAlive) return character
        if (deed.kind !in CRIMINAL_KINDS) return character
        if (deed.severity < MIN_CASE_SEVERITY) return character
        if (deed.actorId.isNotBlank() && deed.actorId != "player") return character
        // External reduction pending in the field: settle it before
        // this deed raises heat again. A higher field is NOT absorbed
        // here — it is this deed's own bountyDelta (see doc).
        val maxSilver = character.expansion.ai.wanted
            .maxOfOrNull { it.bountySilver } ?: 0L
        @Suppress("NAME_SHADOWING")
        val character = if (character.bounty < maxSilver) {
            syncLegacyBounty(ensureSeeded(character))
        } else {
            character
        }
        val ai = character.expansion.ai
        val deedId = deed.id.ifBlank {
            "deed_${character.currentAge}_${deed.kind.name.lowercase()}_${deed.severity}"
        }
        if (ai.crimeCases.any { it.deedId == deedId }) return character

        val region = AiSanitizer.canonicalRegionId(deed.regionId)
            ?: currentRegion(character)
        val secret = deed.visibility.trim().uppercase() ==
            ConsequenceLedgerEngine.VISIBILITY_SECRET && deed.spread < 50
        val witnesses = deed.witnessIds.filter { it.isNotBlank() }.distinct().size
        val evidence = when {
            secret -> 0
            witnesses > 0 -> minOf(100, 30 + 10 * witnesses)
            else -> 20
        }
        val heatAdd = if (secret) 0 else deed.severity / 2
        val statuteAge = character.currentAge + statuteYears(deed.severity)
        val case = CrimeCase(
            deedId = deedId,
            regionId = region,
            authorityId = IMPERIAL,
            severity = deed.severity.coerceIn(0, 100),
            evidence = evidence,
            witnessCount = witnesses,
            openedAge = character.currentAge,
            statuteAge = statuteAge,
            resolved = false
        )

        var wanted = ai.wanted
        val authorities = listOf(IMPERIAL) +
            listOfNotNull(
                deed.sectId.trim().ifBlank { null },
                controllerAuthority(character, region)
            )
        for (authority in authorities.distinct()) {
            wanted = upsertRecord(wanted, region, authority) { existing ->
                val base = existing ?: WantedRecord(region, authority)
                val newHeat = (base.heat + heatAdd)
                    .coerceIn(0, AiTuning.STAT_MAX)
                base.copy(
                    heat = newHeat,
                    // Max, not += : the field may already carry this
                    // deed's bountyDelta (see the onDeed doc).
                    bountySilver = if (heatAdd > 0) {
                        maxOf(base.bountySilver, newHeat * BOUNTY_PER_HEAT)
                    } else {
                        base.bountySilver
                    },
                    evidence = maxOf(base.evidence, evidence),
                    lastCrimeAge = character.currentAge,
                    statuteAge = when {
                        base.statuteAge == -1 && base.lastCrimeAge >= 0 -> -1
                        else -> maxOf(base.statuteAge, statuteAge)
                    }
                )
            }
        }
        val result = withLaw(
            character, wanted, ai.crimeCases + case,
            protectCaseId = deedId,
            protectRecordKey = region to IMPERIAL
        )
        // Field keeps whichever measure of this crime is larger;
        // syncLegacyBounty absorbs any remaining field excess.
        return result.copy(
            bounty = maxOf(
                character.bounty.coerceAtLeast(0L),
                result.expansion.ai.wanted.maxOfOrNull { it.bountySilver }
                    ?: 0L
            )
        )
    }

    /**
     * The player took / completed a criminal contract (activity-layer
     * hook): opens a case in the current region with evidence 20 and
     * raises imperial heat by 10, without a ledger deed.
     *
     * SOLE WRITER of the contract's bounty: [bountySilver] is added
     * to the record exactly once here, so the caller must NOT also
     * add it to Character.bounty first (that double-counted: a +90
     * contract landed as 90 + 10 heat x 12 = +210). Any prior
     * external field delta is settled by the sync up front, then the
     * returned field mirrors the records.
     */
    fun onContractCrime(
        character: Character,
        bountySilver: Long = 10 * BOUNTY_PER_HEAT
    ): Character {
        if (!character.isAlive) return character
        val seeded = syncLegacyBounty(ensureSeeded(character))
        val ai = seeded.expansion.ai
        val region = currentRegion(seeded)
        val prefix = "contract_${seeded.currentAge}_"
        var n = ai.crimeCases.count { it.deedId.startsWith(prefix) } + 1
        while (ai.crimeCases.any { it.deedId == "$prefix$n" }) n++
        val deedId = "$prefix$n"
        val statuteAge = seeded.currentAge + statuteYears(CONTRACT_SEVERITY)
        val case = CrimeCase(
            deedId = deedId,
            regionId = region,
            authorityId = IMPERIAL,
            severity = CONTRACT_SEVERITY,
            evidence = 20,
            witnessCount = 0,
            openedAge = seeded.currentAge,
            statuteAge = statuteAge,
            resolved = false
        )
        val wanted = upsertRecord(ai.wanted, region, IMPERIAL) { existing ->
            val base = existing ?: WantedRecord(region, IMPERIAL)
            base.copy(
                heat = (base.heat + 10).coerceIn(0, AiTuning.STAT_MAX),
                bountySilver = base.bountySilver +
                    bountySilver.coerceAtLeast(0L),
                evidence = (base.evidence + 20).coerceIn(0, 100),
                lastCrimeAge = seeded.currentAge,
                statuteAge = when {
                    base.statuteAge == -1 && base.lastCrimeAge >= 0 -> -1
                    else -> maxOf(base.statuteAge, statuteAge)
                }
            )
        }
        return mirrorBounty(
            withLaw(
                seeded, wanted, ai.crimeCases + case,
                protectCaseId = deedId, protectRecordKey = region to IMPERIAL
            )
        )
    }

    private const val CONTRACT_SEVERITY = 45

    // ------------------------------------------------------------ yearly tick

    /**
     * One year of leak activation, statute, decay, and investigation.
     * [lawStrictnessDelta] (Phase 3, merged world adjustments by
     * region) bends the year: a crackdown (+delta) cools heat slower
     * and investigates faster, a collapse (-delta) the reverse.
     * The territory layer's ABSOLUTE lawStrictness bends it too:
     * lawPressure = (lawStrictness - 50) / 10 (-5..+5) subtracts
     * from heat decay and adds to investigation gain, so a strict
     * or contested region (strictness drifting high) genuinely
     * presses harder than an unclaimed one (strictness ~20,
     * pressure -3: heat cools faster, investigation crawls) even
     * in a year with no delta. No territory seeded = pressure 0,
     * Phase 2 math exact.
     */
    fun tickYear(
        character: Character,
        rng: SeededRNG,
        lawStrictnessDelta: Map<String, Int> = emptyMap()
    ): Pair<Character, AiLawEffects> {
        if (!character.isAlive) return character to AiLawEffects()
        val age = character.currentAge
        val inPrison = character.prisonYearsLeft > 0
        val homeRegion = currentRegion(character)

        // Release: a record marked SERVING while the sentence has run
        // out clears the sentencing region (detected on the raw state,
        // before normalization rewrites the status).
        val servingKeys = character.expansion.ai.wanted
            .filter { it.status == STATUS_SERVING }
            .map { it.regionId to it.authorityId }.toSet()

        // Settle any external field delta (absorb a raise, apply a
        // reduction) before decay, so neither is erased by the
        // mirror write at the end of the tick. servingKeys above was
        // captured on the raw state, before normalization rewrites it.
        val seeded = syncLegacyBounty(ensureSeeded(character))
        val ai = seeded.expansion.ai
        val deedsById = ai.deeds.associateBy { it.id }
        // Territory controllers are warrant authorities in the
        // regions they hold (Phase 3); empty on unseeded saves.
        val controllers = ai.territories.mapNotNull { territory ->
            val region = AiSanitizer.canonicalRegionId(territory.regionId)
                ?: return@mapNotNull null
            val controller = territory.controllerSectId.trim()
            if (controller.isEmpty()) null else region to controller
        }.toMap()
        val strictness = lawStrictnessDelta.entries
            .mapNotNull { (key, value) ->
                AiSanitizer.canonicalRegionId(key)?.let { it to value }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, values) -> values.sum().coerceIn(-30, 30) }
        // Absolute territory strictness -> law pressure -5..+5.
        val lawPressure = ai.territories.mapNotNull { territory ->
            AiSanitizer.canonicalRegionId(territory.regionId)?.let {
                it to (territory.lawStrictness.coerceIn(0, 100) - 50) / 10
            }
        }.toMap()
        var cases = normalizeCases(ai.crimeCases)
        var wanted = normalizeWanted(seeded, ai.wanted)
        val heatBefore = wanted.sumOf { it.heat }
        val bountyBefore = seeded.bounty

        var dangerDelta = 0
        var candidate: ChronicleEntry? = null
        var candidatePriority = -1
        fun offer(entry: ChronicleEntry, priority: Int) {
            if (priority > candidatePriority) {
                candidate = entry
                candidatePriority = priority
            }
        }

        // --- release clears the sentencing region's imperial record
        if (!inPrison && servingKeys.isNotEmpty()) {
            val clearedRegions = mutableSetOf<String>()
            wanted = wanted.map { record ->
                if ((record.regionId to record.authorityId) in servingKeys &&
                    record.authorityId == IMPERIAL
                ) {
                    clearedRegions += record.regionId
                    record.copy(
                        heat = 0, bountySilver = 0L, evidence = 0,
                        investigation = 0, lastCrimeAge = -1, statuteAge = -1,
                        status = "CLEARED"
                    )
                } else record
            }
            if (clearedRegions.isNotEmpty()) {
                cases = cases.map { case ->
                    if (!case.resolved && case.regionId in clearedRegions &&
                        case.authorityId == IMPERIAL
                    ) case.copy(resolved = true) else case
                }
                dangerDelta -= 8
                offer(
                    chronicle(
                        age, "LAW_RELEASE", "",
                        "The sentence was served; the watch struck the name from its board.",
                        "قُضيت المحكومية؛ فشطبت الدورية الاسم من لوحة المطاردة.",
                        "刑期已满，官府将名字从通缉榜上除去。",
                        importance = 2
                    ), priority = 60
                )
            }
        }

        // --- leaked secret deeds activate their cold cases
        val leakedCases = mutableListOf<CrimeCase>()
        cases = cases.map { case ->
            if (case.resolved || case.evidence > 0) return@map case
            val deed = deedsById[case.deedId] ?: return@map case
            val leaked = deed.visibility.trim().uppercase() !=
                ConsequenceLedgerEngine.VISIBILITY_SECRET || deed.spread >= 50
            if (!leaked) return@map case
            val activated = case.copy(
                evidence = minOf(
                    100,
                    20 + deed.spread / 4 + case.witnessCount * 5
                )
            )
            leakedCases += activated
            activated
        }
        for (case in leakedCases.sortedBy { it.deedId }) {
            val deed = deedsById[case.deedId]
            val heatAdd = case.severity / 2
            val authorities = listOf(IMPERIAL) + listOfNotNull(
                deed?.sectId?.trim()?.ifBlank { null },
                controllerAuthority(seeded, case.regionId)
            )
            for (authority in authorities.distinct()) {
                wanted = upsertRecord(wanted, case.regionId, authority) { existing ->
                    val base = existing ?: WantedRecord(case.regionId, authority)
                    val newHeat = (base.heat + heatAdd)
                        .coerceIn(0, AiTuning.STAT_MAX)
                    base.copy(
                        heat = newHeat,
                        bountySilver = maxOf(
                            base.bountySilver, newHeat * BOUNTY_PER_HEAT
                        ),
                        evidence = maxOf(base.evidence, case.evidence)
                    )
                }
            }
            dangerDelta += 8
            offer(
                chronicle(
                    age, "LAW_LEAK", case.deedId,
                    "Word of an old crime reached the watch; a cold case warmed again.",
                    "وصل خبر جريمة قديمة إلى الدورية؛ فعادت قضية باردة إلى الحياة.",
                    "旧案风声传到官府，冷案重新升温。",
                    importance = 2
                ), priority = 70
            )
        }

        // --- statute expiry resolves cases; heat recomputes from what remains
        val expired = cases.filter {
            !it.resolved && it.statuteAge in 1..age
        }
        val expiredKeys = mutableSetOf<Pair<String, String>>()
        if (expired.isNotEmpty()) {
            val expiredIds = expired.map { it.deedId }.toSet()
            cases = cases.map {
                if (it.deedId in expiredIds) it.copy(resolved = true) else it
            }
            for (case in expired) {
                expiredKeys += case.regionId to case.authorityId
                val deed = deedsById[case.deedId]
                deed?.sectId?.trim()?.ifBlank { null }?.let { sectId ->
                    expiredKeys += case.regionId to sectId
                }
                controllers[case.regionId]?.let { controller ->
                    expiredKeys += case.regionId to controller
                }
            }
            dangerDelta -= 6
            offer(
                chronicle(
                    age, "LAW_STATUTE", expired.first().deedId,
                    "An old case passed its statute age and the file was closed.",
                    "تجاوزت قضية قديمة مدة التقادم فأُغلق ملفها.",
                    "一桩旧案过了追诉期，案卷就此封存。",
                    importance = 1
                ), priority = 20
            )
        }

        val havenHere = heatIn(seeded.copy(
            expansion = seeded.expansion.copy(ai = ai.copy(wanted = wanted))
        ), homeRegion) == 0 && havenConditions(seeded, homeRegion)

        // --- per-record decay + investigation (sorted, deterministic)
        val updated = mutableListOf<WantedRecord>()
        for (record in wanted.sortedWith(
            compareBy({ it.regionId }, { it.authorityId })
        )) {
            val matched = matchedCases(record, cases, deedsById, controllers)
            val known = matched.filter { it.evidence > 0 }
            val graveCases = known.filter {
                it.severity >= AiTuning.STATUTE_GRAVE_MIN_SEVERITY
            }
            val graveOpen = graveCases.isNotEmpty()
            // Floor <= GRAVE_HEAT_FLOOR, decaying to 0 as the grave
            // case's statute runs out: they remember, but flight and
            // time still cool the hunt below the patrol threshold.
            val graveFloor = graveCases.maxOfOrNull { case ->
                val total = case.statuteAge - case.openedAge
                val remaining = case.statuteAge - age
                when {
                    case.statuteAge <= 0 || total <= 0 -> GRAVE_HEAT_FLOOR
                    remaining <= 0 -> 0
                    else -> (GRAVE_HEAT_FLOOR * remaining + total - 1) / total
                }
            } ?: 0
            var heat = record.heat
            var bountySilver = record.bountySilver

            if ((record.regionId to record.authorityId) in expiredKeys) {
                val remaining = known.sumOf { it.severity / 2 }
                if (remaining < heat) {
                    bountySilver = scaleBounty(bountySilver, heat, remaining)
                    heat = remaining
                }
                if (known.isEmpty() && matched.isEmpty()) {
                    // Nothing open backs this record any more.
                    heat = 0
                    bountySilver = 0L
                }
            }

            val baseDecay = when {
                record.regionId == homeRegion ->
                    AiTuning.HEAT_DECAY_IN_REGION_PER_YEAR
                havenHere -> AiTuning.HEAT_DECAY_SAFE_HAVEN_PER_YEAR
                else -> AiTuning.HEAT_DECAY_ABSENT_PER_YEAR
            }
            // Phase 3 strictness: +10 delta = heat cools 1/yr
            // slower, and absolute law pressure subtracts directly
            // (floor 1, never frozen); lax/unclaimed cools faster.
            val strictDelta = strictness[record.regionId] ?: 0
            val pressure = lawPressure[record.regionId] ?: 0
            val strictDecay = (baseDecay - strictDelta / 10 - pressure)
                .coerceAtLeast(1)
            val decay = if (inPrison) strictDecay * 2 else strictDecay
            val decayedHeat = maxOf(0, heat - decay)
            bountySilver = scaleBounty(bountySilver, heat, decayedHeat)
            heat = decayedHeat
            if (heat < graveFloor) {
                // They do not forget a grave crime while its case
                // lives — but the floor itself decays (see above),
                // and a full-price bribe resolves the case, so the
                // floor cannot resurrect a cleared record.
                bountySilver = maxOf(
                    bountySilver,
                    minOf(record.bountySilver, graveFloor * BOUNTY_PER_HEAT)
                )
                heat = graveFloor
            }

            // Evidence drifts toward the strongest open case (a bribe's
            // quiet slowly fills back in), or decays with no case.
            val strongest = known.maxOfOrNull { it.evidence } ?: 0
            var evidence = if (matched.isEmpty()) {
                maxOf(0, record.evidence - 3)
            } else {
                moveToward(record.evidence, strongest, 3)
            }
            if (graveOpen) evidence = maxOf(evidence, 30)
            evidence = evidence.coerceIn(0, 100)

            var investigation = record.investigation
            investigation = when {
                inPrison -> maxOf(0, investigation - 3)
                // Absent from the record's region the trail cools:
                // the watch cannot close in on someone who is not
                // there (faster in a safe haven).
                record.regionId != homeRegion ->
                    maxOf(0, investigation - if (havenHere) 8 else 5)
                evidence >= 20 || strongest > 0 -> {
                    val watch = watchStrength(seeded, record)
                    val jitter = rng.fork(
                        "ai-law-$age-${record.regionId}-${record.authorityId}"
                    ).nextInt(0..2)
                    val gain = 4 + evidence / 12 + watch / 25 -
                        seeded.stats.smarts.coerceIn(0, 150) / 30 + jitter +
                        (strictness[record.regionId] ?: 0) / 8 +
                        (lawPressure[record.regionId] ?: 0)
                    (investigation + gain.coerceAtLeast(1)).coerceIn(0, 100)
                }
                else -> maxOf(0, investigation - 5)
            }
            if (heat == 0 && known.isEmpty()) {
                investigation = maxOf(0, investigation - 10)
                if (matched.isEmpty()) evidence = maxOf(0, evidence - 7)
            }

            val openStatutes = matched.map { it.statuteAge }.filter { it > 0 }
            updated += record.copy(
                heat = heat,
                bountySilver = bountySilver,
                evidence = evidence,
                investigation = investigation,
                statuteAge = when {
                    openStatutes.isNotEmpty() -> openStatutes.max()
                    matched.isNotEmpty() -> -1
                    else -> record.statuteAge
                }
            )
        }
        wanted = updated

        // --- case evidence evolves (known cases only; floor keeps a
        // decayed-to-zero case from looking secret-origin again)
        cases = cases.map { case ->
            if (case.resolved || case.evidence <= 0) return@map case
            val absentPenalty = if (case.regionId == homeRegion) 0 else 2
            val floor = if (case.severity >= AiTuning.STATUTE_GRAVE_MIN_SEVERITY) 30 else 10
            case.copy(
                evidence = (case.evidence + case.witnessCount +
                    case.severity / 25 - absentPenalty)
                    .coerceIn(floor, 100)
            )
        }

        // --- investigation closing in: schedule LAW_ARREST (once/cooldown)
        var scheduled = ai.scheduled
        var stamps = ai.templateLastFiredAge
        val arrestCandidate = if (inPrison) null else wanted
            .filter {
                it.investigation >= AiTuning.INVESTIGATION_ARREST_MIN &&
                    it.heat >= AiTuning.HEAT_ARREST_MIN
            }
            .sortedWith(
                compareByDescending<WantedRecord> { it.investigation }
                    .thenByDescending { it.heat }
                    .thenBy { it.regionId }.thenBy { it.authorityId }
            ).firstOrNull()
        var arrestScheduled = false
        if (arrestCandidate != null) {
            val lastArrest = stamps[CONSEQUENCE_LAW_ARREST]
            val coolingDown = lastArrest != null &&
                age - lastArrest < ARREST_COOLDOWN_YEARS
            val alreadyPending = scheduled.any {
                !it.fired && it.kind == CONSEQUENCE_LAW_ARREST
            }
            if (!coolingDown && !alreadyPending) {
                val strongestCase = matchedCases(
                    arrestCandidate, cases, deedsById, controllers
                )
                    .filter { it.evidence > 0 }
                    .sortedWith(
                        compareByDescending<CrimeCase> { it.severity }
                            .thenBy { it.deedId }
                    ).firstOrNull()
                val proposal = ScheduledConsequence(
                    id = "law_arrest_${age}_${arrestCandidate.regionId}_" +
                        arrestCandidate.authorityId.lowercase()
                            .replace(Regex("[^a-z0-9_]"), "_"),
                    deedId = strongestCase?.deedId ?: "",
                    kind = CONSEQUENCE_LAW_ARREST,
                    actorId = if (arrestCandidate.authorityId == IMPERIAL) {
                        Audience.IMPERIAL_COURT.name
                    } else {
                        arrestCandidate.authorityId
                    },
                    dueAge = age + 1,
                    createdAge = age,
                    deferrals = 0,
                    fired = false
                )
                val (kept, accepted, _) =
                    ConsequenceLedgerEngine.admitScheduled(scheduled, listOf(proposal))
                scheduled = kept
                if (accepted.isNotEmpty()) {
                    arrestScheduled = true
                    stamps = stamps + (CONSEQUENCE_LAW_ARREST to age)
                    dangerDelta += 12
                    offer(
                        chronicle(
                            age, "LAW_ARREST", proposal.deedId,
                            "The investigation closed in; the watch intends to move within the year.",
                            "اقترب التحقيق من نهايته؛ وتنوي الدورية التحرك خلال العام.",
                            "调查已逼近尾声，官府打算年内动手。",
                            importance = 3
                        ), priority = 100
                    )
                }
            }
        }
        if (!arrestScheduled && !inPrison) {
            val hint = wanted
                .filter {
                    it.investigation >= AiTuning.INVESTIGATION_HINT_MIN &&
                        it.heat >= AiTuning.HEAT_ARREST_MIN
                }
                .sortedWith(
                    compareByDescending<WantedRecord> { it.investigation }
                        .thenBy { it.regionId }.thenBy { it.authorityId }
                ).firstOrNull()
            val lastHint = stamps[HINT_STAMP]
            if (hint != null &&
                (lastHint == null || age - lastHint >= HINT_COOLDOWN_YEARS)
            ) {
                stamps = stamps + (HINT_STAMP to age)
                dangerDelta += 6
                offer(
                    chronicle(
                        age, "LAW_HINT", "",
                        "Patrols asked after the name in ${hint.regionId}; the watch is closing in.",
                        "سألت الدوريات عن الاسم في المنطقة؛ فالمطاردة تقترب.",
                        "巡逻队在当地打听这个名字，追捕正在逼近。",
                        importance = 2
                    ), priority = 50
                )
            } else if (wanted.any {
                    it.investigation >= AiTuning.INVESTIGATION_ARREST_MIN &&
                        it.heat >= AiTuning.HEAT_ARREST_MIN
                }) {
                dangerDelta += 4
            }
        }

        // --- assemble: caps, flags, mirror, chronicle (<= 1 salient)
        val finalWanted = pruneWanted(normalizeWanted(seeded, wanted))
        val finalCases = pruneCases(normalizeCases(cases))
        val newBounty = finalWanted.maxOfOrNull { it.bountySilver } ?: 0L

        var result = seeded.copy(
            bounty = newBounty,
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    wanted = finalWanted,
                    crimeCases = finalCases,
                    scheduled = scheduled,
                    templateLastFiredAge = stamps
                )
            )
        )
        val entry = candidate
        val gossip = mutableListOf<GossipItem>()
        if (entry != null) {
            val before = result.expansion.ai.chronicle
            val after = ChronicleEngine.appendEntry(before, entry)
            result = result.copy(
                expansion = result.expansion.copy(
                    ai = result.expansion.ai.copy(chronicle = after)
                )
            )
            if (entry.kind == "LAW_ARREST" || entry.kind == "LAW_HINT" ||
                entry.kind == "LAW_LEAK"
            ) {
                gossip += GossipItem(
                    id = "ai_law_gossip_${seeded.id}_${age}_${entry.kind.lowercase()}",
                    characterId = seeded.id,
                    contentEn = entry.textEn,
                    contentAr = entry.textAr,
                    contentZh = entry.textZh,
                    type = GossipType.TRUE,
                    sentiment = GossipSentiment.NEGATIVE,
                    originCity = seeded.location.cityEn,
                    spreadCount = 20,
                    createdAge = age
                )
            }
        }

        return result to AiLawEffects(
            chronicle = listOfNotNull(entry),
            salientBeats = listOfNotNull(entry)
                .take(AiTuning.SALIENT_LAW_BEATS_PER_YEAR),
            gossipSeeds = gossip.take(1),
            heatDelta = finalWanted.sumOf { it.heat } - heatBefore,
            bountyDelta = newBounty - bountyBefore,
            prisonYearsImposed = 0,
            dangerDelta = dangerDelta
        )
    }

    // ------------------------------------------------------------ bribe

    /**
     * Bribe the imperial watch in the current region. Legacy
     * economics, regional effect; see the object doc for the message
     * codes. Insufficient wealth and not-wanted-here are no-ops that
     * return the input character unchanged.
     */
    fun bribe(character: Character): Pair<Character, String> {
        val synced = syncLegacyBounty(ensureSeeded(character))
        val region = currentRegion(synced)
        val ai = synced.expansion.ai
        val record = ai.wanted.firstOrNull {
            it.regionId == region && it.authorityId == IMPERIAL &&
                (it.heat > 0 || it.bountySilver > 0L)
        } ?: return character to "BRIBE_NOT_WANTED"

        val cost = (synced.bounty / 2L).coerceIn(60L, 450L)
        if (synced.stats.wealth < cost) {
            return character to "BRIBE_INSUFFICIENT:$cost"
        }

        val partial = record.investigation >=
            AiTuning.BRIBE_PARTIAL_INVESTIGATION_MIN
        val clears = !partial && synced.bounty <= 500L
        val updatedRecord = when {
            partial -> record.copy(
                heat = maxOf(0, record.heat - 15),
                bountySilver = maxOf(0L, record.bountySilver - 150L),
                evidence = maxOf(0, record.evidence - 10),
                investigation = maxOf(0, record.investigation - 10)
            )
            clears -> record.copy(
                heat = 0,
                bountySilver = 0L,
                evidence = maxOf(0, record.evidence - 25),
                investigation = record.investigation / 2,
                lastCrimeAge = -1,
                statuteAge = -1,
                status = "CLEARED"
            )
            else -> record.copy(
                heat = maxOf(0, record.heat - 40),
                bountySilver = maxOf(0L, record.bountySilver - 450L),
                evidence = maxOf(0, record.evidence - 25),
                investigation = record.investigation / 2
            )
        }
        var cases = ai.crimeCases
        if (clears) {
            cases = cases.map { case ->
                if (!case.resolved && case.regionId == region &&
                    case.authorityId == IMPERIAL
                ) case.copy(resolved = true) else case
            }
        }
        val wanted = ai.wanted.map {
            if (it.regionId == region && it.authorityId == IMPERIAL) {
                updatedRecord
            } else it
        }
        val paid = synced.copy(
            stats = synced.stats.copy(
                wealth = synced.stats.wealth - cost
            ).clamped()
        )
        val mirrored = mirrorBounty(withLaw(paid, wanted, cases))
        return mirrored to when {
            partial -> "BRIBE_PARTIAL"
            clears -> "BRIBE_CLEARED"
            else -> "BRIBE_REDUCED"
        }
    }

    /**
     * Silver [bribe] would charge right now, or null when there is
     * no imperial heat in the current region to bribe away (the UI
     * shows the button only then). Computed on the synced state, so
     * it matches the charge exactly, pending external delta included.
     */
    fun bribeCostSilver(character: Character): Long? {
        val synced = syncLegacyBounty(ensureSeeded(character))
        val region = currentRegion(synced)
        val record = synced.expansion.ai.wanted.firstOrNull {
            it.regionId == region && it.authorityId == IMPERIAL && it.heat > 0
        } ?: return null
        return (synced.bounty / 2L).coerceIn(60L, 450L)
    }

    // ------------------------------------------------------------ queries / mirror

    /** Highest heat on the player in [regionId]; 0 when clean/unknown. */
    fun heatIn(character: Character, regionId: String): Int {
        val canonical = AiSanitizer.canonicalRegionId(regionId) ?: return 0
        return character.expansion.ai.wanted
            .filter { it.regionId == canonical }
            .maxOfOrNull { it.heat.coerceIn(0, AiTuning.STAT_MAX) } ?: 0
    }

    /** True when [regionId] shelters the player from an authority. */
    fun isSafeHaven(character: Character, regionId: String): Boolean {
        val canonical = AiSanitizer.canonicalRegionId(regionId) ?: return false
        return character.expansion.ai.wanted.any {
            it.regionId == canonical && it.safeHaven
        }
    }

    /**
     * Syncs legacy Character.bounty with the wanted records,
     * reconciling an external field write instead of erasing it
     * (see the object doc for the invariant that makes the field's
     * direction unambiguous):
     * - field above every record: absorb the excess into the current
     *   region's imperial record (heat += excess/12 rounded).
     * - field below the highest record: an external reduction —
     *   every record above the field is cut down to it with heat /
     *   evidence / investigation scaled proportionally, and cases
     *   whose record clears to zero are resolved.
     * Idempotent either way: afterwards bounty == max(bountySilver).
     */
    fun syncLegacyBounty(character: Character): Character {
        val ai = character.expansion.ai
        val wanted = normalizeWanted(character, ai.wanted)
        val fieldBounty = character.bounty.coerceAtLeast(0L)
        val maxSilver = wanted.maxOfOrNull { it.bountySilver } ?: 0L
        return when {
            fieldBounty > maxSilver -> {
                val excess = fieldBounty - maxSilver
                val region = currentRegion(character)
                val heatAdd = ((excess + BOUNTY_PER_HEAT / 2) / BOUNTY_PER_HEAT)
                    .toInt()
                val absorbed = upsertRecord(wanted, region, IMPERIAL) { existing ->
                    val base = existing ?: WantedRecord(region, IMPERIAL)
                    val heat = (base.heat + heatAdd)
                        .coerceIn(0, AiTuning.STAT_MAX)
                    base.copy(
                        heat = heat,
                        // Raise this record to carry the full field
                        // amount: the mirror is a max, so anything
                        // less would let another region's record
                        // swallow the delta.
                        bountySilver = maxOf(
                            base.bountySilver + excess, fieldBounty
                        ),
                        evidence = maxOf(
                            base.evidence, minOf(80, 20 + heat / 2)
                        ),
                        lastCrimeAge = character.currentAge
                    )
                }
                mirrorBounty(withLaw(character, absorbed, ai.crimeCases))
            }
            fieldBounty < maxSilver -> reduceRecordsTo(
                character, wanted, ai.crimeCases, targetMaxSilver = fieldBounty
            )
            else -> mirrorBounty(withLaw(character, wanted, ai.crimeCases))
        }
    }

    /**
     * Apply a bounty change that has NOT been written to the field
     * yet (the API for integrators who can route EventEngine's
     * bountyDelta here instead of the field; [syncLegacyBounty]
     * covers the field-write path with the same semantics).
     * Positive: the current region's imperial record gains the
     * silver and excess/12 heat. Negative: records are reduced so
     * the highest silver drops by |delta| (heat / evidence /
     * investigation scaled, cleared records' cases resolved).
     * Any prior pending field delta is settled first.
     */
    fun applyBountyDelta(character: Character, delta: Long): Character {
        val settled = syncLegacyBounty(ensureSeeded(character))
        if (delta == 0L) return settled
        val ai = settled.expansion.ai
        return if (delta > 0L) {
            val region = currentRegion(settled)
            val heatAdd = ((delta + BOUNTY_PER_HEAT / 2) / BOUNTY_PER_HEAT)
                .toInt()
            val wanted = upsertRecord(ai.wanted, region, IMPERIAL) { existing ->
                val base = existing ?: WantedRecord(region, IMPERIAL)
                val heat = (base.heat + heatAdd).coerceIn(0, AiTuning.STAT_MAX)
                base.copy(
                    heat = heat,
                    bountySilver = base.bountySilver + delta,
                    evidence = maxOf(base.evidence, minOf(80, 20 + heat / 2)),
                    lastCrimeAge = settled.currentAge
                )
            }
            mirrorBounty(withLaw(settled, wanted, ai.crimeCases))
        } else {
            val maxSilver = ai.wanted.maxOfOrNull { it.bountySilver } ?: 0L
            reduceRecordsTo(
                settled, ai.wanted, ai.crimeCases,
                targetMaxSilver = (maxSilver + delta).coerceAtLeast(0L)
            )
        }
    }

    /**
     * Cut every record's silver down to at most [targetMaxSilver],
     * scaling heat / evidence / investigation proportionally (the
     * file cools as the price on the head falls). A record cut to
     * zero clears fully and its open cases resolve. The returned
     * field mirrors the new maximum.
     */
    private fun reduceRecordsTo(
        character: Character,
        wanted: List<WantedRecord>,
        cases: List<CrimeCase>,
        targetMaxSilver: Long
    ): Character {
        val clearedKeys = mutableSetOf<Pair<String, String>>()
        val reduced = wanted.map { record ->
            if (record.bountySilver <= targetMaxSilver) {
                record
            } else if (targetMaxSilver <= 0L) {
                clearedKeys += record.regionId to record.authorityId
                record.copy(
                    heat = 0, bountySilver = 0L, evidence = 0,
                    investigation = 0, lastCrimeAge = -1, statuteAge = -1,
                    status = "CLEARED"
                )
            } else {
                fun scaled(value: Int): Int =
                    (value.toLong() * targetMaxSilver / record.bountySilver)
                        .toInt()
                record.copy(
                    heat = scaled(record.heat),
                    bountySilver = targetMaxSilver,
                    evidence = scaled(record.evidence),
                    investigation = scaled(record.investigation)
                )
            }
        }
        val resolvedCases = if (clearedKeys.isEmpty()) {
            cases
        } else {
            cases.map { case ->
                if (!case.resolved &&
                    (case.regionId to case.authorityId) in clearedKeys
                ) {
                    case.copy(resolved = true)
                } else {
                    case
                }
            }
        }
        return mirrorBounty(withLaw(character, reduced, resolvedCases))
    }

    /** bounty := max(bountySilver) — the mirror every law writer keeps. */
    private fun mirrorBounty(character: Character): Character =
        character.copy(
            bounty = character.expansion.ai.wanted
                .maxOfOrNull { it.bountySilver } ?: 0L
        )

    // ------------------------------------------------------------ helpers

    private fun currentRegion(character: Character): String =
        character.location.region.canonical().name

    /**
     * Phase 3: the sect holding [regionId]'s territory is a warrant
     * authority there alongside the imperial watch (and the deed's
     * own sect, when different). Empty when unclaimed / unseeded —
     * old saves keep the Phase 2 authorities exactly.
     */
    private fun controllerAuthority(
        character: Character,
        regionId: String
    ): String? = character.expansion.ai.territories
        .firstOrNull {
            AiSanitizer.canonicalRegionId(it.regionId) == regionId
        }
        ?.controllerSectId?.trim()?.ifBlank { null }

    private fun statuteYears(severity: Int): Int = when {
        severity >= AiTuning.STATUTE_GRAVE_MIN_SEVERITY ->
            AiTuning.STATUTE_YEARS_GRAVE
        severity > AiTuning.STATUTE_MINOR_MAX_SEVERITY ->
            AiTuning.STATUTE_YEARS_MAJOR
        else -> AiTuning.STATUTE_YEARS_MINOR
    }

    private fun statusForHeat(heat: Int): String = when {
        heat >= AiTuning.HEAT_HUNTED_MIN -> "HUNTED"
        heat >= AiTuning.HEAT_HOT_MIN -> "HOT"
        heat >= AiTuning.HEAT_WARM_MIN -> "WARM"
        heat > 0 -> "COLD"
        else -> "CLEARED"
    }

    /**
     * Safe-haven conditions for a region (before the heat-0 check):
     * UNDERWORLD reputation >= 30 shelters anywhere; otherwise the
     * region's market must be unclaimed or held by an unorthodox
     * sect. The sect catalog is not in this engine's signatures, so
     * unorthodoxy is read from the controlling sect agent's doctrine
     * (low compassion with high cunning/greed) or a telling sect id.
     */
    private fun havenConditions(character: Character, region: String): Boolean {
        val ai = character.expansion.ai
        val underworld = ai.audienceReputation[Audience.UNDERWORLD.name] ?: 0
        if (underworld >= 30) return true
        val market = ai.markets.firstOrNull { it.regionId == region }
            ?: return true
        val controlling = market.controllingSectId.trim()
        if (controlling.isEmpty()) return true
        val id = controlling.lowercase()
        if (listOf("lotus", "demon", "crimson", "blood", "poison", "tang", "beggar")
                .any { it in id }
        ) return true
        val agent = ai.sectAgents.firstOrNull { it.sectId == controlling }
            ?: return false
        val compassion = agent.doctrine["COMPASSION"] ?: AiTuning.NEUTRAL_AXIS
        val cunning = agent.doctrine["CUNNING"] ?: AiTuning.NEUTRAL_AXIS
        val greed = agent.doctrine["GREED"] ?: AiTuning.NEUTRAL_AXIS
        return compassion <= 35 && (cunning >= 60 || greed >= 60)
    }

    /** Watch strength 0..100: road safety for the watch, sect power for sect law. */
    private fun watchStrength(character: Character, record: WantedRecord): Int {
        val ai = character.expansion.ai
        return if (record.authorityId == IMPERIAL ||
            record.authorityId == AuthorityKind.CITY_GUARD.name
        ) {
            ai.markets.firstOrNull { it.regionId == record.regionId }
                ?.routeSafety?.coerceIn(0, 100) ?: 50
        } else {
            ai.sectAgents.firstOrNull { it.sectId == record.authorityId }
                ?.power?.coerceIn(0, 100) ?: 50
        }
    }

    /**
     * Open cases feeding [record] (sect records match via the deed's
     * sect; a territory controller's record matches every open case
     * in the region it holds — Phase 3 controller-as-authority).
     */
    private fun matchedCases(
        record: WantedRecord,
        cases: List<CrimeCase>,
        deedsById: Map<String, DeedRecord>,
        controllers: Map<String, String> = emptyMap()
    ): List<CrimeCase> = cases.filter { case ->
        !case.resolved && case.regionId == record.regionId && (
            case.authorityId == record.authorityId ||
                deedsById[case.deedId]?.sectId?.trim() ==
                record.authorityId ||
                controllers[record.regionId] == record.authorityId
            )
    }

    private fun upsertRecord(
        wanted: List<WantedRecord>,
        region: String,
        authority: String,
        update: (WantedRecord?) -> WantedRecord
    ): List<WantedRecord> {
        val existing = wanted.firstOrNull {
            it.regionId == region && it.authorityId == authority
        }
        val updated = update(existing)
        return if (existing == null) wanted + updated
        else wanted.map {
            if (it.regionId == region && it.authorityId == authority) updated else it
        }
    }

    /** Bounty silver scales with heat so offsets never inflate or vanish. */
    private fun scaleBounty(silver: Long, fromHeat: Int, toHeat: Int): Long =
        if (fromHeat <= 0 || toHeat >= fromHeat) silver
        else silver * toHeat / fromHeat

    private fun moveToward(value: Int, target: Int, step: Int): Int = when {
        value < target -> minOf(target, value + step)
        value > target -> maxOf(target, value - step)
        else -> value
    }

    private fun chronicle(
        age: Int,
        kind: String,
        deedId: String,
        en: String,
        ar: String,
        zh: String,
        importance: Int
    ): ChronicleEntry = ChronicleEntry(
        age = age, kind = kind, actorId = IMPERIAL, deedId = deedId,
        textEn = en, textAr = ar, textZh = zh, importance = importance
    )

    /**
     * Canonicalizes, clamps, dedupes, and re-derives status/safeHaven
     * for every record. SERVING is (re)marked only while imprisoned
     * in the record's region; the tick detects release on raw state.
     */
    private fun normalizeWanted(
        character: Character,
        wanted: List<WantedRecord>
    ): List<WantedRecord> {
        val home = currentRegion(character)
        val cleaned = wanted.mapNotNull { record ->
            val region = AiSanitizer.canonicalRegionId(record.regionId)
                ?: return@mapNotNull null
            val authority = record.authorityId.trim()
            if (authority.isEmpty()) return@mapNotNull null
            record.copy(regionId = region, authorityId = authority)
        }.groupBy { it.regionId to it.authorityId }.values.map { group ->
            group.maxWithOrNull(
                compareBy<WantedRecord> { it.heat }
                    .thenBy { it.bountySilver }.thenBy { it.evidence }
            )!!
        }.map { record ->
            val heat = record.heat.coerceIn(0, AiTuning.STAT_MAX)
            val serving = character.prisonYearsLeft > 0 &&
                record.regionId == home && record.authorityId == IMPERIAL &&
                heat > 0
            record.copy(
                heat = heat,
                bountySilver = record.bountySilver.coerceAtLeast(0L),
                evidence = record.evidence.coerceIn(0, 100),
                investigation = record.investigation.coerceIn(0, 100),
                status = when {
                    serving -> STATUS_SERVING
                    heat == 0 && record.bountySilver <= 0L &&
                        record.evidence <= 0 -> "CLEARED"
                    else -> statusForHeat(heat).let {
                        if (it == "CLEARED") "COLD" else it
                    }
                },
                safeHaven = heat == 0 && havenConditions(character, record.regionId)
            )
        }
        return cleaned.sortedWith(compareBy({ it.regionId }, { it.authorityId }))
    }

    private fun normalizeCases(cases: List<CrimeCase>): List<CrimeCase> {
        val cleaned = cases.filter { it.deedId.isNotBlank() }
            .groupBy { it.deedId.trim() }.values.map { group ->
                group.maxWithOrNull(
                    compareBy<CrimeCase> { it.severity }
                        .thenBy { it.evidence }.thenBy { it.witnessCount }
                )!!
            }.map { case ->
                case.copy(
                    deedId = case.deedId.trim(),
                    regionId = AiSanitizer.canonicalRegionId(case.regionId) ?: "",
                    authorityId = case.authorityId.trim(),
                    severity = case.severity.coerceIn(0, 100),
                    evidence = case.evidence.coerceIn(0, 100),
                    witnessCount = case.witnessCount.coerceAtLeast(0)
                )
            }
        return cleaned.sortedWith(compareBy({ it.openedAge }, { it.deedId }))
    }

    private fun pruneWanted(
        wanted: List<WantedRecord>,
        protectKey: Pair<String, String>? = null
    ): List<WantedRecord> {
        if (wanted.size <= AiTuning.MAX_WANTED_RECORDS) return wanted
        val ranked = wanted.sortedWith(
            compareByDescending<WantedRecord> {
                (it.regionId to it.authorityId) == protectKey
            }.thenByDescending { it.heat }
                .thenByDescending { it.bountySilver }
                .thenBy { it.regionId }.thenBy { it.authorityId }
        ).take(AiTuning.MAX_WANTED_RECORDS)
        return ranked.sortedWith(compareBy({ it.regionId }, { it.authorityId }))
    }

    private fun pruneCases(
        cases: List<CrimeCase>,
        protectId: String? = null
    ): List<CrimeCase> {
        if (cases.size <= AiTuning.MAX_CRIME_CASES) return cases
        val ranked = cases.sortedWith(
            compareByDescending<CrimeCase> { it.deedId == protectId }
                .thenBy { it.resolved }
                .thenByDescending { it.severity }
                .thenBy { it.deedId }
        ).take(AiTuning.MAX_CRIME_CASES)
        return ranked.sortedWith(compareBy({ it.openedAge }, { it.deedId }))
    }

    /** Writes normalized, capped law state back onto the character. */
    private fun withLaw(
        character: Character,
        wanted: List<WantedRecord>,
        cases: List<CrimeCase>,
        protectCaseId: String? = null,
        protectRecordKey: Pair<String, String>? = null
    ): Character {
        val ai = character.expansion.ai
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    wanted = pruneWanted(
                        normalizeWanted(character, wanted), protectRecordKey
                    ),
                    crimeCases = pruneCases(normalizeCases(cases), protectCaseId)
                )
            )
        )
    }
}
