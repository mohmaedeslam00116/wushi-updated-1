package com.example.domain.engine

import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.EventConsequences
import com.example.data.model.FactionReputation
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.LivingWorldState
import com.example.data.model.Rumor
import com.example.data.model.RumorTone
import com.example.data.model.ScheduledConsequence
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Result of one ledger operation. [character] is the updated character to
 * persist; everything else is what the caller may surface or hand to other
 * layers (gossip seeds live outside Character, in the gossip store, so
 * they are returned here for the caller to append — exactly once, the
 * deed's gossipId is stamped when a seed is emitted).
 *
 * [audienceDeltas] is the per-audience reputation delta applied by this
 * operation (including yearly decay on a tick), keyed by [Audience.name]
 * in sorted order. [dueConsequences] fired this operation and are already
 * marked fired in the persisted state, so they can never fire twice.
 */
data class AiLedgerEffects(
    val character: Character,
    /** The deed recorded by this operation, if any. */
    val deed: DeedRecord? = null,
    /** Deeds whose spread / audiences / visibility / settled flag changed. */
    val changedDeeds: List<DeedRecord> = emptyList(),
    val gossipSeeds: List<GossipItem> = emptyList(),
    val rumorSeeds: List<Rumor> = emptyList(),
    val newlyReachedAudiences: List<Audience> = emptyList(),
    val audienceDeltas: Map<String, Int> = emptyMap(),
    val newlyScheduled: List<ScheduledConsequence> = emptyList(),
    /**
     * Proposed consequences refused/merged at the pending cap instead of
     * evicting an older pending entry (see pruneScheduled). Reported here
     * and as a chronicle line, never dropped silently.
     */
    val refusedScheduled: List<ScheduledConsequence> = emptyList(),
    val dueConsequences: List<ScheduledConsequence> = emptyList(),
    val leakedDeedIds: List<String> = emptyList(),
    val chronicleEntries: List<ChronicleEntry> = emptyList()
) {
    val gossipSeed: GossipItem? get() = gossipSeeds.firstOrNull()
    val rumorSeed: Rumor? get() = rumorSeeds.firstOrNull()
}

/** Deed inferred from an [EventConsequences] delta bundle; see classify. */
data class DeedClassification(
    val kind: DeedKind,
    val severity: Int,
    val valence: Int
)

/**
 * Consequence ledger (AI Phase 1, WP-C): the single writer of deed
 * records and everything derived from them — per-audience reputation,
 * word-of-mouth propagation, gossip/rumor seeds, delayed consequences,
 * and the projection onto the legacy [FactionReputation] fields.
 *
 * Rules of the house:
 *  - One deed, one [DeedRecord]. Audiences judge it exactly once, when
 *    word first reaches them, through the [sensitivity] matrix.
 *  - SECRET deeds move nothing public (no audiences, no reputation, no
 *    gossip) until a yearly leak roll turns them RUMORED; public
 *    consequences (court, legend) are only scheduled from that moment.
 *    Private consequences (revenge, repaid kindness, sect sanction)
 *    are scheduled at once — the people involved already know.
 *  - Spread grows yearly and audiences are reached in a fixed order.
 *    Crossing [AiTuning.DEED_RUMOR_SPREAD] seeds one gossip item
 *    (deterministic id `ai_gossip_<characterId>_<deedId>`, character-scoped
 *    because gossip rows share one global primary key across save slots) and, if the living-world
 *    rumor cap allows, one [Rumor] whose initial spread/distortion stay
 *    below the living-world crisis thresholds (spread >= 70 and
 *    distortion >= 45), so a seed alone never forces a crisis.
 *  - Delayed consequences land 1..20 years out, in per-template bands.
 *    Firing is capped per year ([AiTuning.SALIENT_CONSEQUENCES_PER_YEAR]
 *    by default); the overflow is deferred, but after
 *    [AiTuning.CONSEQUENCE_MAX_DEFERRALS] deferrals a consequence must
 *    fire even past the cap. If its actor has died, the template kind
 *    gains a suffix (`_BY_KIN` / `_BY_SUCCESSOR` / `_POSTHUMOUS`) so the
 *    resolving layer knows a relative or successor carries it out.
 *  - All randomness goes through [SeededRNG.fork] sub-streams named by
 *    deed/consequence id; the caller's stream is never advanced, and all
 *    iteration is over sorted or fixed-order collections.
 */
object ConsequenceLedgerEngine {

    const val VISIBILITY_WITNESSED = "WITNESSED"
    const val VISIBILITY_RUMORED = "RUMORED"
    const val VISIBILITY_SECRET = "SECRET"

    /** Illicit kinds that are SECRET when nobody witnessed them. */
    val SECRET_WHEN_UNWITNESSED: Set<DeedKind> = setOf(
        DeedKind.CRIME, DeedKind.THEFT, DeedKind.MURDER
    )

    const val CONSEQUENCE_REVENGE = "REVENGE_VISIT"
    const val CONSEQUENCE_COURT = "COURT_SUMMONS"
    const val CONSEQUENCE_REPAID = "REPAID_KINDNESS"
    const val CONSEQUENCE_SANCTION = "SECT_SANCTION"
    const val CONSEQUENCE_LEGEND = "LEGEND_ECHO"

    // Phase 2 kinds. Actor ids carry a prefix the composer resolves:
    // "family:<familyId>", "law:<authorityId>", "market:<regionId>"
    // (see AiCoreEngine.subjectForActor). Bands below exist so any
    // scheduler using these kinds never hits a missing-band crash.
    const val CONSEQUENCE_FAMILY_FEUD = "FAMILY_FEUD"
    const val CONSEQUENCE_HEIR_GRUDGE = "HEIR_GRUDGE"
    const val CONSEQUENCE_LAW_ARREST = "LAW_ARREST"
    const val CONSEQUENCE_MARKET_SHOCK = "MARKET_SHOCK"

    /** Delay bands in years, per consequence template. All within 1..20. */
    val CONSEQUENCE_BANDS: Map<String, IntRange> = mapOf(
        CONSEQUENCE_REVENGE to 2..10,
        CONSEQUENCE_COURT to 1..5,
        CONSEQUENCE_REPAID to 10..20,
        CONSEQUENCE_SANCTION to 1..3,
        CONSEQUENCE_LEGEND to 5..15,
        CONSEQUENCE_FAMILY_FEUD to 2..8,
        CONSEQUENCE_HEIR_GRUDGE to 5..15,
        CONSEQUENCE_LAW_ARREST to 1..4,
        CONSEQUENCE_MARKET_SHOCK to 1..6
    )

    /**
     * Fixed propagation order with the spread (0..100) at which word
     * reaches each audience. PLAYER_SECT is only reached when the deed
     * has a sect context.
     */
    val AUDIENCE_ORDER: List<Pair<Audience, Int>> = listOf(
        Audience.LOCAL_CITY to 10,
        Audience.PLAYER_SECT to 25,
        Audience.FAMILY to 30,
        Audience.MERCHANTS to 40,
        Audience.JIANGHU to 50,
        Audience.RIGHTEOUS_SECTS to 60,
        Audience.UNORTHODOX_SECTS to 65,
        Audience.UNDERWORLD to 75,
        Audience.IMPERIAL_COURT to 85
    )

    // ------------------------------------------------------------ matrix

    /**
     * How strongly [audience] judges [kind], as a multiplier on the
     * deed's signed magnitude. Negative values mean the audience approves
     * of what the world at large condemns (the underworld applauds a
     * theft) or scorns what it praises (mercy read as weakness).
     */
    fun sensitivity(kind: DeedKind, audience: Audience): Double {
        // Columns: LOCAL_CITY, PLAYER_SECT, RIGHTEOUS_SECTS,
        // UNORTHODOX_SECTS, MERCHANTS, JIANGHU, IMPERIAL_COURT,
        // UNDERWORLD, FAMILY (Audience enum order).
        val row = when (kind) {
            DeedKind.RESCUE -> doubleArrayOf(1.0, 0.7, 1.0, 0.2, 0.6, 0.9, 0.5, 0.0, 0.8)
            DeedKind.MERCY -> doubleArrayOf(0.8, 0.7, 1.0, -0.2, 0.4, 0.8, 0.3, -0.3, 0.6)
            DeedKind.BETRAYAL -> doubleArrayOf(0.9, 1.2, 1.1, -0.4, 0.7, 1.1, 0.6, -0.2, 0.9)
            DeedKind.THEFT -> doubleArrayOf(0.9, 0.8, 0.9, -0.5, 1.2, 0.7, 1.0, -0.8, 0.7)
            DeedKind.MURDER -> doubleArrayOf(1.0, 0.9, 1.2, -0.6, 0.7, 1.0, 1.2, -0.5, 0.9)
            DeedKind.DUEL_WIN -> doubleArrayOf(0.7, 0.8, 0.6, 0.6, 0.3, 1.3, 0.2, 0.5, 0.7)
            DeedKind.DUEL_LOSS -> doubleArrayOf(0.6, 0.7, 0.4, 0.4, 0.2, 1.2, 0.1, 0.4, 0.8)
            DeedKind.GENEROSITY -> doubleArrayOf(0.9, 0.6, 0.8, 0.1, 1.0, 0.7, 0.4, 0.0, 0.9)
            DeedKind.OATH_KEPT -> doubleArrayOf(0.7, 1.0, 1.1, 0.3, 0.8, 1.2, 0.6, 0.2, 0.8)
            DeedKind.OATH_BROKEN -> doubleArrayOf(0.8, 1.2, 1.2, -0.3, 0.9, 1.2, 0.7, -0.2, 0.9)
            DeedKind.SECT_SERVICE -> doubleArrayOf(0.5, 1.4, 0.7, 0.2, 0.4, 0.7, 0.3, 0.0, 0.5)
            DeedKind.SECT_DEFIANCE -> doubleArrayOf(0.5, 1.4, 0.8, -0.7, 0.3, 0.9, 0.5, -0.4, 0.6)
            DeedKind.TEACHING -> doubleArrayOf(0.7, 0.9, 0.8, 0.3, 0.4, 0.8, 0.3, 0.1, 0.7)
            DeedKind.HUMILIATION -> doubleArrayOf(0.8, 0.8, 0.6, 0.5, 0.4, 1.1, 0.2, 0.5, 1.0)
            DeedKind.CRIME -> doubleArrayOf(1.0, 0.8, 1.0, -0.6, 1.0, 0.8, 1.3, -0.9, 0.8)
            DeedKind.HELP -> doubleArrayOf(0.9, 0.6, 0.8, 0.2, 0.7, 0.7, 0.4, 0.1, 0.8)
            DeedKind.HARM -> doubleArrayOf(0.9, 0.8, 1.0, -0.4, 0.6, 0.9, 0.8, -0.3, 0.8)
            DeedKind.NEUTRAL -> doubleArrayOf(0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2)
        }
        return row[audience.ordinal]
    }

    /** Reputation delta one audience applies when word of a deed reaches it. */
    fun audienceDelta(kind: DeedKind, severity: Int, valence: Int, audience: Audience): Int {
        val factor = sensitivity(kind, audience)
        if (factor == 0.0 || valence == 0 || severity <= 0) return 0
        val magnitude = valence.coerceIn(-100, 100) * severity.coerceIn(0, 100) / 100.0
        val delta = (magnitude * factor * 0.30).roundToInt()
        if (delta != 0) return delta.coerceIn(-30, 30)
        // A grave deed always moves a sensitive audience at least a point.
        return if (severity >= 20 && abs(magnitude) >= 10.0) {
            if (magnitude * factor > 0) 1 else -1
        } else 0
    }

    /**
     * Project audience-reputation deltas onto the legacy
     * [FactionReputation] fields, incrementally, so standing earned
     * through other systems is preserved rather than overwritten:
     * LOCAL_CITY (+ half IMPERIAL_COURT) -> local, JIANGHU (+ half
     * PLAYER_SECT) -> jianghu, RIGHTEOUS_SECTS -> righteousSects,
     * UNORTHODOX_SECTS -> demonicSects, MERCHANTS (+ half FAMILY) ->
     * merchantsFamilies, UNDERWORLD -> hiddenSecret. Fields clamp to
     * -100..100.
     */
    fun projectAudienceDeltas(
        current: FactionReputation,
        deltas: Map<String, Int>
    ): FactionReputation {
        fun d(audience: Audience) = deltas[audience.name] ?: 0
        fun half(value: Int) = (value * 0.5).roundToInt()
        fun clamp(value: Int) = value.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
        return current.copy(
            local = clamp(current.local + d(Audience.LOCAL_CITY) + half(d(Audience.IMPERIAL_COURT))),
            jianghu = clamp(current.jianghu + d(Audience.JIANGHU) + half(d(Audience.PLAYER_SECT))),
            righteousSects = clamp(current.righteousSects + d(Audience.RIGHTEOUS_SECTS)),
            demonicSects = clamp(current.demonicSects + d(Audience.UNORTHODOX_SECTS)),
            merchantsFamilies = clamp(
                current.merchantsFamilies + d(Audience.MERCHANTS) + half(d(Audience.FAMILY))
            ),
            hiddenSecret = clamp(current.hiddenSecret + d(Audience.UNDERWORLD))
        )
    }

    // ---------------------------------------------------------- classify

    /**
     * Infer a deed from an event outcome's deltas, or null when the
     * outcome is not notable enough to enter the ledger. Notability
     * mirrors the living-world rumor threshold (reputation >= 3 or
     * karma <= -3) and extends it symmetrically: |karma| >= 3,
     * |reputation| >= 3, any bounty/prison, or |relationship| >= 8.
     * Flags and the event category refine the kind when present.
     */
    fun classify(cons: EventConsequences, category: String = ""): DeedClassification? {
        val notable = abs(cons.karma) >= 3 || abs(cons.reputation) >= 3 ||
            cons.bountyDelta > 0 || cons.prisonYears > 0 ||
            abs(cons.relationshipDelta) >= 8
        if (!notable) return null

        val flags = cons.addFlags.map { it.lowercase() }
        fun flagHas(vararg needles: String) = flags.any { flag -> needles.any { it in flag } }
        val cat = category.uppercase()

        val kind = when {
            flagHas("murder", "kill") -> DeedKind.MURDER
            flagHas("betray") -> DeedKind.BETRAYAL
            flagHas("oath") && cons.karma < 0 -> DeedKind.OATH_BROKEN
            flagHas("oath") -> DeedKind.OATH_KEPT
            flagHas("steal", "theft", "rob") -> DeedKind.THEFT
            flagHas("rescue", "saved") -> DeedKind.RESCUE
            flagHas("teach", "disciple") -> DeedKind.TEACHING
            flagHas("sect") && cons.karma < 0 -> DeedKind.SECT_DEFIANCE
            flagHas("sect") -> DeedKind.SECT_SERVICE
            cons.bountyDelta > 0 || cons.prisonYears > 0 -> DeedKind.CRIME
            cat.contains("COMBAT") && cons.reputation > 0 -> DeedKind.DUEL_WIN
            cat.contains("COMBAT") && cons.reputation < 0 -> DeedKind.DUEL_LOSS
            cons.karma <= -10 && cons.relationshipDelta <= -10 -> DeedKind.BETRAYAL
            cons.karma >= 8 && cons.relationshipDelta >= 8 -> DeedKind.RESCUE
            cons.karma >= 5 && cons.wealth < 0 -> DeedKind.GENEROSITY
            cons.karma >= 6 && cons.relationshipDelta > 0 -> DeedKind.MERCY
            cons.karma <= -5 && cons.wealth > 0 -> DeedKind.THEFT
            cons.karma <= -5 && cons.relationshipDelta <= -8 -> DeedKind.HARM
            cons.relationshipDelta >= 10 -> DeedKind.HELP
            cons.relationshipDelta <= -10 && cons.reputation <= -5 -> DeedKind.HUMILIATION
            cons.relationshipDelta <= -10 -> DeedKind.HARM
            cons.karma > 0 -> DeedKind.HELP
            cons.karma < 0 -> DeedKind.HARM
            else -> DeedKind.NEUTRAL
        }

        var severity = abs(cons.karma) * 4 + abs(cons.reputation) * 3 +
            abs(cons.relationshipDelta) * 2 +
            (cons.bountyDelta / 100).toInt().coerceIn(0, 30) +
            cons.prisonYears * 8 +
            cons.consequenceSeverity.coerceIn(0, 5) * 6
        if (cons.bountyDelta >= 1000) severity = maxOf(severity, 60)
        if (kind == DeedKind.MURDER) severity = maxOf(severity, 70)
        severity = severity.coerceIn(5, 95)

        // Reputation gained alongside bad karma is notoriety, not praise.
        var valence = cons.karma * 7 +
            (if (cons.karma >= 0) cons.reputation * 2 else -abs(cons.reputation)) +
            cons.relationshipDelta
        valence = when (kind) {
            DeedKind.MURDER, DeedKind.CRIME, DeedKind.THEFT, DeedKind.BETRAYAL,
            DeedKind.OATH_BROKEN, DeedKind.SECT_DEFIANCE, DeedKind.HARM,
            DeedKind.HUMILIATION, DeedKind.DUEL_LOSS -> minOf(valence, -20)
            DeedKind.RESCUE, DeedKind.MERCY, DeedKind.GENEROSITY, DeedKind.HELP,
            DeedKind.OATH_KEPT, DeedKind.SECT_SERVICE, DeedKind.TEACHING,
            DeedKind.DUEL_WIN -> maxOf(valence, 20)
            DeedKind.NEUTRAL -> valence
        }.coerceIn(-100, 100)

        return DeedClassification(kind, severity, valence)
    }

    // ------------------------------------------------------------ record

    /**
     * Record one deed by the player and apply everything that follows
     * from it immediately: initial audiences judge it (unless SECRET),
     * private delayed consequences are scheduled, and a grave deed
     * (severity >= 50) enters the chronicle. Gossip/rumor seeds come
     * later, from [tickYear] propagation. A dead character records
     * nothing.
     */
    fun recordDeed(
        character: Character,
        kind: DeedKind,
        severity: Int,
        valence: Int,
        targetId: String = "",
        witnessIds: List<String> = emptyList(),
        visibility: String = VISIBILITY_WITNESSED,
        sectId: String = "",
        regionId: String = "",
        rng: SeededRNG
    ): AiLedgerEffects {
        if (!character.isAlive) return AiLedgerEffects(character)
        val ai = character.expansion.ai
        val age = character.currentAge
        val witnesses = witnessIds.map { it.trim() }
            .filter { it.isNotEmpty() && it != "player" }
            .distinct().sorted()
        // Real SECRET path: an illicit deed nobody witnessed is secret
        // until it leaks, whatever visibility the caller assumed. It
        // moves no audiences, enters no chronicle, and writes no witness
        // memories (AiCoreEngine) until the leak roll turns it RUMORED.
        val vis = if (witnesses.isEmpty() && kind in SECRET_WHEN_UNWITNESSED) {
            VISIBILITY_SECRET
        } else {
            normalizeVisibility(visibility)
        }
        val deedSectId = sectId.ifBlank { character.sectId ?: "" }
        val deed = DeedRecord(
            id = nextDeedId(ai.deeds, age, kind),
            kind = kind,
            age = age,
            severity = severity.coerceIn(0, 100),
            valence = valence.coerceIn(-100, 100),
            witnessIds = witnesses,
            audiences = emptyList(),
            sectId = deedSectId,
            regionId = regionId.ifBlank { character.location.region.name },
            spread = initialSpread(vis, severity.coerceIn(0, 100), witnesses.size),
            gossipId = "",
            settled = false,
            actorId = "player",
            targetId = targetId.trim(),
            visibility = vis
        )

        val state = LedgerState(character)
        val applied = if (vis == VISIBILITY_SECRET) {
            AudienceApplication(deed, emptyList(), emptyMap())
        } else {
            state.applyAudiences(deed)
        }
        val recorded = applied.deed

        val proposed = scheduleFor(
            character = character,
            deed = recorded,
            includePublic = vis != VISIBILITY_SECRET,
            existing = ai.scheduled,
            rng = rng
        )
        val (keptScheduled, newlyScheduled, refusedScheduled) =
            admitScheduled(ai.scheduled, proposed)
        state.scheduled = keptScheduled

        val chronicleAdded = mutableListOf<ChronicleEntry>()
        if (recorded.severity >= 50 && vis != VISIBILITY_SECRET) {
            val entry = ChronicleEngine.deedEntry(character.name, recorded)
            val before = state.chronicle
            state.chronicle = ChronicleEngine.appendEntry(before, entry)
            if (state.chronicle != before) chronicleAdded += entry
        }
        if (refusedScheduled.isNotEmpty()) {
            val entry = refusedEntry(age, recorded.id, refusedScheduled)
            val before = state.chronicle
            state.chronicle = ChronicleEngine.appendEntry(before, entry)
            if (state.chronicle != before) chronicleAdded += entry
        }

        val pendingDeedIds = state.scheduled.filter { !it.fired }.map { it.deedId }.toSet()
        state.deeds = pruneDeeds(
            ai.deeds + recorded, age,
            pendingDeedIds = pendingDeedIds,
            protectedIds = setOf(recorded.id)
        )

        return AiLedgerEffects(
            character = state.build(character),
            deed = recorded,
            changedDeeds = listOf(recorded),
            newlyReachedAudiences = applied.newlyReached,
            audienceDeltas = applied.deltas.toSortedMap(),
            newlyScheduled = newlyScheduled,
            refusedScheduled = refusedScheduled,
            chronicleEntries = chronicleAdded
        )
    }

    /**
     * Classify an event outcome and record it if notable; null when the
     * outcome does not belong in the ledger (see [classify]).
     */
    fun recordClassified(
        character: Character,
        cons: EventConsequences,
        category: String = "",
        targetId: String = "",
        witnessIds: List<String> = emptyList(),
        visibility: String = VISIBILITY_WITNESSED,
        sectId: String = "",
        regionId: String = "",
        rng: SeededRNG
    ): AiLedgerEffects? {
        val classification = classify(cons, category) ?: return null
        return recordDeed(
            character, classification.kind, classification.severity,
            classification.valence, targetId, witnessIds, visibility,
            sectId, regionId, rng
        )
    }

    // -------------------------------------------------------------- tick

    /**
     * One year of propagation and consequence firing (call once per
     * year; lastTickAge bookkeeping stays with the caller):
     * audience reputation decays toward neutral, secret deeds roll to
     * leak, public deeds spread and reach new audiences in order,
     * gossip/rumor seeds are emitted at the rumor threshold, and due
     * consequences fire (capped, deferral-limited, fired-once).
     * [deadActorIds] names consequence actors known dead, so their
     * templates mutate to a kin/successor variant instead of vanishing.
     * With [deferOverflow] = false, due consequences past the firing
     * budget are left completely untouched (not fired, not deferred):
     * the integrator (AiCoreEngine) surfaces them through the annual
     * event gate instead, so a due consequence waits for a free modal
     * slot rather than burning a deferral every year it is queued
     * behind a higher-priority event. The must-fire rule at the
     * deferral cap still applies either way.
     */
    fun tickYear(
        character: Character,
        rng: SeededRNG,
        deadActorIds: Set<String> = emptySet(),
        maxDueToFire: Int = AiTuning.SALIENT_CONSEQUENCES_PER_YEAR,
        deferOverflow: Boolean = true
    ): AiLedgerEffects {
        if (!character.isAlive) return AiLedgerEffects(character)
        val age = character.currentAge
        val state = LedgerState(character)
        val totalDeltas = mutableMapOf<String, Int>()
        val newlyReachedAll = mutableListOf<Audience>()
        val gossipSeeds = mutableListOf<GossipItem>()
        val rumorSeeds = mutableListOf<Rumor>()
        val leakedIds = mutableListOf<String>()
        val chronicleAdded = mutableListOf<ChronicleEntry>()
        val newlyScheduled = mutableListOf<ScheduledConsequence>()
        val refusedScheduled = mutableListOf<ScheduledConsequence>()
        val changed = mutableListOf<DeedRecord>()

        // Audiences slowly forget.
        val decayDeltas = mutableMapOf<String, Int>()
        val audienceBeforeDecay = state.audienceReputation.toMap()
        for (key in state.audienceReputation.keys.sorted()) {
            val value = state.audienceReputation.getValue(key)
            val decayed = when {
                value > 0 -> maxOf(0, value - AiTuning.AUDIENCE_REPUTATION_DECAY_PER_YEAR)
                value < 0 -> minOf(0, value + AiTuning.AUDIENCE_REPUTATION_DECAY_PER_YEAR)
                else -> 0
            }
            if (decayed != value) decayDeltas[key] = decayed - value
            if (decayed == 0) state.audienceReputation.remove(key)
            else state.audienceReputation[key] = decayed
        }
        if (decayDeltas.isNotEmpty()) {
            state.factionReputation = projectDecayDeltas(
                state.factionReputation, decayDeltas,
                audienceBeforeDecay
            )
            mergeDeltas(totalDeltas, decayDeltas)
        }

        val updatedDeeds = mutableListOf<DeedRecord>()
        val sortedDeeds = character.expansion.ai.deeds
            .sortedWith(compareBy({ it.age }, { it.id }))
        for (original in sortedDeeds) {
            var deed = original
            if (!deed.settled) {
                if (deed.visibility == VISIBILITY_SECRET) {
                    val leakRng = rng.fork("ai-ledger-leak-${deed.id}-$age")
                    if (leakRng.nextBoolean(leakProbability(deed))) {
                        deed = deed.copy(
                            visibility = VISIBILITY_RUMORED,
                            spread = maxOf(deed.spread, 15 + deed.severity / 4)
                        )
                        leakedIds += deed.id
                        val applied = state.applyAudiences(deed)
                        deed = applied.deed
                        newlyReachedAll += applied.newlyReached
                        mergeDeltas(totalDeltas, applied.deltas)
                        // Public consequences only exist once word is out.
                        val proposed = scheduleFor(
                            character, deed, includePublic = true,
                            existing = state.scheduled + newlyScheduled, rng = rng
                        )
                        val (_, accepted, refused) = admitScheduled(
                            state.scheduled + newlyScheduled, proposed
                        )
                        newlyScheduled += accepted
                        refusedScheduled += refused
                        if (deed.severity >= 40) {
                            val entry = ChronicleEngine.deedEntry(
                                character.name, deed.copy(age = age), leaked = true
                            )
                            val before = state.chronicle
                            state.chronicle = ChronicleEngine.appendEntry(before, entry)
                            if (state.chronicle != before) chronicleAdded += entry
                        }
                    }
                } else {
                    val gain = maxOf(
                        2,
                        AiTuning.DEED_SPREAD_PER_YEAR +
                            (when {
                                deed.severity >= 70 -> 6
                                deed.severity < 25 -> -6
                                else -> 0
                            }) +
                            (if (deed.witnessIds.size >= 3) 3 else 0)
                    )
                    deed = deed.copy(spread = minOf(100, deed.spread + gain))
                    val applied = state.applyAudiences(deed)
                    deed = applied.deed
                    newlyReachedAll += applied.newlyReached
                    mergeDeltas(totalDeltas, applied.deltas)
                }

                // Gossip + rumor seed, once, at the rumor threshold.
                if (deed.visibility != VISIBILITY_SECRET &&
                    deed.gossipId.isBlank() &&
                    deed.spread >= AiTuning.DEED_RUMOR_SPREAD &&
                    deed.severity >= 30 && age >= 12
                ) {
                    val gossip = gossipSeed(character, deed, age)
                    gossipSeeds += gossip
                    deed = deed.copy(gossipId = gossip.id)
                    val rumorId = "ai_rumor_${deed.id}"
                    if (state.rumors.size < LivingWorldState.MAX_RUMORS &&
                        state.rumors.none { it.id == rumorId }
                    ) {
                        val rumor = rumorSeed(deed, age)
                        state.rumors = state.rumors + rumor
                        rumorSeeds += rumor
                    }
                }
            }
            if (deed != original) changed += deed
            updatedDeeds += deed
        }

        // Due consequences: fire up to the yearly cap; overflow defers,
        // but a consequence at the deferral cap must fire regardless.
        val allScheduled = (state.scheduled + newlyScheduled)
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id }))
        val due = allScheduled.filter { !it.fired && it.dueAge <= age }
        val fired = mutableListOf<ScheduledConsequence>()
        val replacements = mutableMapOf<String, ScheduledConsequence>()
        var budget = maxDueToFire.coerceAtLeast(0)
        for (cons in due) {
            val mustFire = cons.deferrals >= AiTuning.CONSEQUENCE_MAX_DEFERRALS
            if (budget > 0 || mustFire) {
                if (budget > 0) budget--
                val firedCons = cons.copy(
                    kind = mutatedKind(cons, deadActorIds),
                    fired = true
                )
                replacements[cons.id] = firedCons
                fired += firedCons
            } else if (deferOverflow) {
                replacements[cons.id] = cons.copy(
                    dueAge = age + 1,
                    deferrals = cons.deferrals + 1
                )
            }
            // deferOverflow = false: leave the due consequence exactly
            // as stored; the caller's event gate owns surfacing it.
        }
        state.scheduled = pruneScheduled(
            allScheduled.map { replacements[it.id] ?: it }
        )

        // A deed settles once word has fully travelled and nothing it
        // scheduled is still pending. An unleaked secret never settles:
        // it can still leak decades later.
        val pendingDeedIds = state.scheduled.filter { !it.fired }.map { it.deedId }.toSet()
        state.deeds = pruneDeeds(
            updatedDeeds.map { deed ->
                if (!deed.settled && deed.spread >= 85 && deed.id !in pendingDeedIds) {
                    deed.copy(settled = true)
                } else deed
            },
            age,
            pendingDeedIds = pendingDeedIds
        )
        val finalById = state.deeds.associateBy { it.id }
        val finalChanged = changed.mapNotNull { finalById[it.id] }
            .distinctBy { it.id }
            .sortedWith(compareBy({ it.age }, { it.id }))

        if (refusedScheduled.isNotEmpty()) {
            val entry = refusedEntry(
                age, refusedScheduled.first().deedId, refusedScheduled
            )
            val before = state.chronicle
            state.chronicle = ChronicleEngine.appendEntry(before, entry)
            if (state.chronicle != before) chronicleAdded += entry
        }
        return AiLedgerEffects(
            character = state.build(character),
            changedDeeds = finalChanged,
            gossipSeeds = gossipSeeds,
            rumorSeeds = rumorSeeds,
            newlyReachedAudiences = newlyReachedAll.distinct(),
            audienceDeltas = totalDeltas.toSortedMap(),
            newlyScheduled = newlyScheduled,
            refusedScheduled = refusedScheduled,
            dueConsequences = fired,
            leakedDeedIds = leakedIds,
            chronicleEntries = chronicleAdded
        )
    }

    // ------------------------------------------------------- consequences

    /** Unfired consequences due at or before [age], in firing order. */
    fun dueConsequences(
        character: Character,
        age: Int = character.currentAge
    ): List<ScheduledConsequence> =
        character.expansion.ai.scheduled
            .filter { !it.fired && it.dueAge <= age }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id }))

    /**
     * Push one pending consequence back by [years] (1..3). Fired
     * consequences and ones already at the deferral cap are returned
     * unchanged — the cap is a promise that nothing waits forever.
     */
    fun deferConsequence(
        character: Character,
        consequenceId: String,
        years: Int = 1
    ): AiLedgerEffects {
        val ai = character.expansion.ai
        val target = ai.scheduled.firstOrNull { it.id == consequenceId }
        if (target == null || target.fired ||
            target.deferrals >= AiTuning.CONSEQUENCE_MAX_DEFERRALS
        ) {
            return AiLedgerEffects(character)
        }
        val deferred = target.copy(
            dueAge = maxOf(target.dueAge, character.currentAge) + years.coerceIn(1, 3),
            deferrals = target.deferrals + 1
        )
        val updated = character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    scheduled = ai.scheduled.map { if (it.id == consequenceId) deferred else it }
                )
            )
        )
        return AiLedgerEffects(updated)
    }

    // ------------------------------------------------------------ prune

    /**
     * Bounded, importance-weighted ledger prune. Settled deeds older
     * than [AiTuning.DEED_PRUNE_AFTER_YEARS] are forgotten even under
     * the cap (the chronicle keeps their line); over the cap, the
     * lowest-importance deeds go first. Deeds with pending consequences
     * and [protectedIds] are never dropped.
     */
    fun pruneDeeds(
        deeds: List<DeedRecord>,
        currentAge: Int,
        pendingDeedIds: Set<String> = emptySet(),
        protectedIds: Set<String> = emptySet(),
        cap: Int = AiTuning.MAX_DEEDS
    ): List<DeedRecord> {
        val kept = deeds.filterNot { deed ->
            deed.settled &&
                currentAge - deed.age > AiTuning.DEED_PRUNE_AFTER_YEARS &&
                deed.id !in pendingDeedIds && deed.id !in protectedIds
        }
        val limit = cap.coerceAtLeast(0)
        if (kept.size <= limit) {
            return kept.sortedWith(compareBy({ it.age }, { it.id }))
        }
        // Single pass: rank droppable deeds once, drop the excess.
        val dropIds = kept
            .filter { it.id !in pendingDeedIds && it.id !in protectedIds }
            .sortedWith(
                compareBy<DeedRecord>(
                    { importance(it, currentAge) }, { it.age }, { it.id }
                )
            )
            .take(kept.size - limit)
            .map { it.id }
            .toSet()
        return kept.filterNot { it.id in dropIds }
            .sortedWith(compareBy({ it.age }, { it.id }))
    }

    /**
     * Bounded scheduled-consequence prune: fired entries go first
     * (oldest due first). Pending entries are never dropped; new
     * scheduling is refused/merged instead (see [admitScheduled]).
     */
    fun pruneScheduled(
        scheduled: List<ScheduledConsequence>,
        cap: Int = AiTuning.MAX_SCHEDULED
    ): List<ScheduledConsequence> {
        val limit = cap.coerceAtLeast(0)
        if (scheduled.size <= limit) {
            return scheduled.sortedWith(
                compareBy({ it.dueAge }, { it.createdAge }, { it.id })
            )
        }
        // Single pass, fired entries first. Pending entries are never
        // dropped here: if pending alone exceeds the cap (corrupt or
        // imported save) the list stays over cap until they fire, and
        // admitScheduled refuses new scheduling meanwhile. Silently
        // evicting a pending consequence would lose an earned beat.
        val excess = scheduled.size - limit
        val dropIds = scheduled.filter { it.fired }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id }))
            .take(excess)
            .map { it.id }
            .toSet()
        return scheduled.filterNot { it.id in dropIds }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id }))
    }

    /**
     * Admits [proposed] consequences against the pending cap without
     * evicting anything already pending. A proposal that duplicates a
     * pending kind+actor merges into it; one that would exceed
     * [AiTuning.MAX_SCHEDULED] pending is refused. Returns
     * (kept, accepted, refused); callers report [refused] and only ever
     * surface [accepted] as newly scheduled.
     */
    fun admitScheduled(
        existing: List<ScheduledConsequence>,
        proposed: List<ScheduledConsequence>,
        cap: Int = AiTuning.MAX_SCHEDULED
    ): Triple<List<ScheduledConsequence>, List<ScheduledConsequence>, List<ScheduledConsequence>> {
        val kept = pruneScheduled(existing, cap).toMutableList()
        val accepted = mutableListOf<ScheduledConsequence>()
        val refused = mutableListOf<ScheduledConsequence>()
        for (cons in proposed.sortedWith(compareBy({ it.kind }, { it.id }))) {
            val duplicate = kept.any {
                !it.fired && it.kind == cons.kind && it.actorId == cons.actorId
            }
            val pendingCount = kept.count { !it.fired }
            if (duplicate || pendingCount >= cap.coerceAtLeast(0)) {
                refused += cons
            } else {
                kept += cons
                accepted += cons
            }
        }
        return Triple(
            kept.sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id })),
            accepted,
            refused
        )
    }

    /** Chronicle line reporting refused/merged scheduling (never silent). */
    private fun refusedEntry(
        age: Int,
        deedId: String,
        refused: List<ScheduledConsequence>
    ): ChronicleEntry {
        val kinds = refused.map { it.kind }.distinct().sorted().joinToString(", ")
        return ChronicleEntry(
            age = age,
            kind = "CONSEQUENCE_MERGED",
            actorId = "player",
            deedId = deedId,
            textEn = "Old obligations crowded out a new reckoning ($kinds); it folded into what was already owed.",
            textAr = "ازدحمت الالتزامات القديمة فطُويت محاسبة جديدة ($kinds) فيما كان مستحقًا أصلًا.",
            textZh = "旧债未清，新的清算（$kinds）并入了原有的账目。",
            importance = 1
        )
    }

    /**
     * Decay projection clamped to the AI-attributable share: the legacy
     * faction fields also move through other systems (and clamp at
     * +-100, and halve differently for an heir), so yearly audience
     * decay may only move a field by at most the share the audience
     * reputation itself accounts for, in the decay direction.
     */
    private fun projectDecayDeltas(
        current: FactionReputation,
        decayDeltas: Map<String, Int>,
        audienceBeforeDecay: Map<String, Int>
    ): FactionReputation {
        val full = projectAudienceDeltas(current, decayDeltas)
        val aiShare = projectAudienceDeltas(FactionReputation(), audienceBeforeDecay)
        fun clampField(currentValue: Int, fullValue: Int, share: Int): Int {
            val move = fullValue - currentValue
            if (move == 0 || share == 0) return currentValue
            // Decay shrinks the AI share toward zero; never move a field
            // away from zero or by more than that share.
            val allowed = if (share > 0) {
                move.coerceIn(-share, 0)
            } else {
                move.coerceIn(0, -share)
            }
            return (currentValue + allowed)
                .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
        }
        return current.copy(
            local = clampField(current.local, full.local, aiShare.local),
            jianghu = clampField(current.jianghu, full.jianghu, aiShare.jianghu),
            righteousSects = clampField(
                current.righteousSects, full.righteousSects, aiShare.righteousSects
            ),
            demonicSects = clampField(
                current.demonicSects, full.demonicSects, aiShare.demonicSects
            ),
            merchantsFamilies = clampField(
                current.merchantsFamilies, full.merchantsFamilies,
                aiShare.merchantsFamilies
            ),
            hiddenSecret = clampField(
                current.hiddenSecret, full.hiddenSecret, aiShare.hiddenSecret
            )
        )
    }

    // ---------------------------------------------------------- internal

    private data class AudienceApplication(
        val deed: DeedRecord,
        val newlyReached: List<Audience>,
        val deltas: Map<String, Int>
    )

    /** Mutable working copy of the ledger slices of a character. */
    private class LedgerState(character: Character) {
        var deeds: List<DeedRecord> = character.expansion.ai.deeds
        var scheduled: List<ScheduledConsequence> = character.expansion.ai.scheduled
        val audienceReputation: MutableMap<String, Int> =
            character.expansion.ai.audienceReputation.toMutableMap()
        var factionReputation: FactionReputation = character.expansion.factionReputation
        var rumors: List<Rumor> = character.expansion.livingWorld.rumors
        var chronicle: List<ChronicleEntry> = character.expansion.ai.chronicle

        /**
         * Reach every audience whose spread threshold the deed now meets
         * (in fixed order, PLAYER_SECT only with a sect context) and
         * apply each new audience's judgment exactly once.
         */
        fun applyAudiences(deed: DeedRecord): AudienceApplication {
            val already = deed.audiences.toSet()
            val newly = ConsequenceLedgerEngine.AUDIENCE_ORDER
                .filter { (audience, threshold) ->
                    deed.spread >= threshold &&
                        audience.name !in already &&
                        (audience != Audience.PLAYER_SECT || deed.sectId.isNotBlank())
                }
                .map { it.first }
            if (newly.isEmpty()) return AudienceApplication(deed, emptyList(), emptyMap())
            val deltas = mutableMapOf<String, Int>()
            for (audience in newly) {
                val delta = ConsequenceLedgerEngine.audienceDelta(
                    deed.kind, deed.severity, deed.valence, audience
                )
                if (delta != 0) {
                    deltas[audience.name] = delta
                    val updated = ((audienceReputation[audience.name] ?: 0) + delta)
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
                    if (updated == 0) audienceReputation.remove(audience.name)
                    else audienceReputation[audience.name] = updated
                }
            }
            if (deltas.isNotEmpty()) {
                factionReputation =
                    ConsequenceLedgerEngine.projectAudienceDeltas(factionReputation, deltas)
            }
            val reachedNames = ConsequenceLedgerEngine.AUDIENCE_ORDER.map { it.first.name }
                .filter { it in already || newly.any { a -> a.name == it } }
            return AudienceApplication(
                deed.copy(audiences = reachedNames),
                newly,
                deltas
            )
        }

        fun build(character: Character): Character {
            val ai = character.expansion.ai.copy(
                deeds = deeds,
                scheduled = scheduled,
                audienceReputation = audienceReputation.toSortedMap(),
                chronicle = chronicle
            )
            return character.copy(
                expansion = character.expansion.copy(
                    ai = ai,
                    factionReputation = factionReputation,
                    livingWorld = character.expansion.livingWorld.copy(rumors = rumors)
                )
            )
        }
    }

    private fun mergeDeltas(into: MutableMap<String, Int>, from: Map<String, Int>) {
        for ((key, value) in from) {
            val merged = (into[key] ?: 0) + value
            if (merged == 0) into.remove(key) else into[key] = merged
        }
    }

    private fun normalizeVisibility(visibility: String): String =
        when (visibility.trim().uppercase()) {
            VISIBILITY_SECRET -> VISIBILITY_SECRET
            VISIBILITY_RUMORED -> VISIBILITY_RUMORED
            else -> VISIBILITY_WITNESSED
        }

    private fun initialSpread(visibility: String, severity: Int, witnessCount: Int): Int =
        when (visibility) {
            VISIBILITY_SECRET -> 0
            VISIBILITY_RUMORED -> minOf(30, 8 + severity / 5 + witnessCount)
            else -> minOf(40, 12 + severity / 4 + witnessCount * 2)
        }

    private fun leakProbability(deed: DeedRecord): Double {
        var p = 0.02 + deed.severity / 100.0 * 0.10 + deed.witnessIds.size * 0.02
        if (deed.targetId.isNotBlank()) p += 0.03
        return p.coerceIn(0.0, 0.30)
    }

    private fun nextDeedId(deeds: List<DeedRecord>, age: Int, kind: DeedKind): String {
        val prefix = "deed_${age}_${kind.name.lowercase()}_"
        val existing = deeds.map { it.id }.toSet()
        var n = deeds.count { it.id.startsWith(prefix) } + 1
        while ("$prefix$n" in existing) n++
        return "$prefix$n"
    }

    private fun importance(deed: DeedRecord, currentAge: Int): Int {
        var score = deed.severity + abs(deed.valence) / 2 + deed.spread / 4 +
            deed.witnessIds.size * 3
        if (!deed.settled) score += 40
        if (deed.visibility == VISIBILITY_SECRET) score += 25
        score -= maxOf(0, currentAge - deed.age) / 2
        return score
    }

    private data class Template(val kind: String, val actorId: String)

    /**
     * Templates a deed earns. Private templates (revenge, repaid
     * kindness, sect sanction) schedule even for SECRET deeds; public
     * ones (court, legend) only when [includePublic]. Already-scheduled
     * templates for the deed are never duplicated.
     */
    private fun scheduleFor(
        character: Character,
        deed: DeedRecord,
        includePublic: Boolean,
        existing: List<ScheduledConsequence>,
        rng: SeededRNG
    ): List<ScheduledConsequence> {
        val templates = mutableListOf<Template>()
        val sev = deed.severity

        val revengeWorthy = when (deed.kind) {
            DeedKind.MURDER, DeedKind.BETRAYAL -> sev >= 40
            DeedKind.HUMILIATION -> sev >= 50
            DeedKind.HARM -> sev >= 60
            DeedKind.THEFT -> sev >= 70
            else -> false
        }
        if (revengeWorthy) {
            val actor = when {
                deed.kind == DeedKind.MURDER && deed.targetId.isNotBlank() ->
                    "kin_of_${deed.targetId}"
                deed.targetId.isNotBlank() -> deed.targetId
                deed.witnessIds.isNotEmpty() -> deed.witnessIds.first()
                else -> "kin_of_${deed.id}"
            }
            templates += Template(CONSEQUENCE_REVENGE, actor)
        }

        val repayWorthy = deed.kind in setOf(
            DeedKind.RESCUE, DeedKind.MERCY, DeedKind.GENEROSITY,
            DeedKind.HELP, DeedKind.TEACHING
        ) && sev >= 50 && deed.valence > 0
        if (repayWorthy) {
            val actor = deed.targetId.ifBlank { deed.witnessIds.firstOrNull() ?: "" }
            if (actor.isNotBlank()) templates += Template(CONSEQUENCE_REPAID, actor)
        }

        val sanctionWorthy = when (deed.kind) {
            DeedKind.SECT_DEFIANCE -> sev >= 40
            DeedKind.OATH_BROKEN -> sev >= 50 && deed.sectId.isNotBlank()
            DeedKind.BETRAYAL -> sev >= 60 && deed.sectId.isNotBlank()
            else -> false
        }
        if (sanctionWorthy) {
            templates += Template(
                CONSEQUENCE_SANCTION,
                deed.sectId.ifBlank { character.sectId ?: "PLAYER_SECT" }
            )
        }

        if (includePublic) {
            val courtWorthy = deed.kind in setOf(
                DeedKind.CRIME, DeedKind.THEFT, DeedKind.MURDER
            ) && sev >= 50
            if (courtWorthy) templates += Template(CONSEQUENCE_COURT, "IMPERIAL_COURT")

            if (sev >= 80 && abs(deed.valence) >= 60) {
                templates += Template(CONSEQUENCE_LEGEND, "JIANGHU")
            }
        }

        val age = character.currentAge
        return templates
            .filter { template ->
                existing.none {
                    it.deedId == deed.id &&
                        (it.kind == template.kind || it.kind.startsWith(template.kind + "_"))
                }
            }
            .sortedBy { it.kind }
            .map { template ->
                val band = CONSEQUENCE_BANDS.getValue(template.kind)
                val delay = rng.fork("ai-ledger-schedule-${deed.id}-${template.kind}")
                    .nextInt(band)
                ScheduledConsequence(
                    id = "cons_${deed.id}_${template.kind.lowercase()}",
                    deedId = deed.id,
                    kind = template.kind,
                    actorId = template.actorId,
                    dueAge = age + delay,
                    createdAge = age,
                    deferrals = 0,
                    fired = false
                )
            }
    }

    /** Dead actors hand their consequence to kin or a successor. */
    private fun mutatedKind(cons: ScheduledConsequence, deadActorIds: Set<String>): String {
        if (cons.actorId !in deadActorIds) return cons.kind
        if ("_BY_" in cons.kind || cons.kind.endsWith("_POSTHUMOUS")) return cons.kind
        val suffix = when {
            cons.kind.startsWith(CONSEQUENCE_SANCTION) ||
                cons.kind.startsWith(CONSEQUENCE_COURT) -> "_BY_SUCCESSOR"
            cons.kind.startsWith(CONSEQUENCE_LEGEND) -> "_POSTHUMOUS"
            else -> "_BY_KIN"
        }
        return cons.kind + suffix
    }

    private fun gossipSeed(character: Character, deed: DeedRecord, age: Int): GossipItem {
        val (en, ar, zh) = ChronicleEngine.kindPhrase(deed.kind)
        val name = character.name
        val cityEn = character.location.cityEn
        val cityAr = character.location.cityAr
        val cityZh = character.location.cityZh
        return GossipItem(
            id = "ai_gossip_${character.id}_${deed.id}",
            characterId = character.id,
            contentEn = "Word spreads from $cityEn: $name $en.",
            contentAr = "تنتشر الأخبار من $cityAr: $name $ar.",
            contentZh = "消息自${cityZh}传开：$name$zh。",
            type = when {
                deed.visibility == VISIBILITY_WITNESSED -> GossipType.TRUE
                deed.severity >= 70 -> GossipType.EXAGGERATED
                else -> GossipType.MIXED
            },
            sentiment = if (deed.valence >= 0) {
                GossipSentiment.POSITIVE
            } else {
                GossipSentiment.NEGATIVE
            },
            originCity = cityEn,
            spreadCount = (deed.spread / 10).coerceIn(1, 99),
            createdAge = age
        )
    }

    private fun rumorSeed(deed: DeedRecord, age: Int): Rumor {
        val tone = when {
            deed.kind == DeedKind.MURDER || deed.kind == DeedKind.CRIME ->
                RumorTone.TERRIFYING
            deed.kind == DeedKind.DUEL_LOSS || deed.kind == DeedKind.HUMILIATION ->
                RumorTone.RIDICULOUS
            deed.valence > 0 -> RumorTone.HEROIC
            else -> RumorTone.SCANDALOUS
        }
        return Rumor(
            id = "ai_rumor_${deed.id}",
            // Unknown to the curated catalog on purpose: the living-world
            // layer falls back to generic text instead of a wrong topic.
            topicId = "ai_deed_${deed.kind.name.lowercase()}",
            tone = tone,
            // Below the living-world crisis thresholds (70 / 45): the
            // seed alone must never force a crisis.
            spread = deed.spread.coerceIn(0, 69),
            distortion = when (deed.visibility) {
                VISIBILITY_WITNESSED -> 10 + deed.severity / 10
                else -> 25 + deed.severity / 10
            }.coerceIn(0, 44),
            bornAge = age,
            lastSpreadAge = age,
            confronted = false
        )
    }
}
