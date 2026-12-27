package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.FamilyAgentState
import com.example.data.model.FamilyMoveKind
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.KinLink
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import kotlin.math.abs

/**
 * What one yearly family tick did (Phase 2, WP0 contract). Mirrors
 * [AiNpcEffects]: [chronicle] entries are already appended to
 * expansion.ai.chronicle (capped) and [salientBeats] is the
 * player-visible subset (<= [AiTuning.SALIENT_FAMILY_MOVES_PER_YEAR]);
 * [gossipSeeds] are NOT stored on the character — the caller merges
 * them via [AiCoreEngine.mergeGossip] exactly once. [moves] is
 * familyId -> FamilyMoveKind.name for every move made (silent ones
 * included); [stanceDeltas] / [wealthDelta] are already applied, do
 * NOT re-apply; [dangerDelta] feeds the director only.
 */
data class AiFamilyEffects(
    val chronicle: List<ChronicleEntry> = emptyList(),
    val salientBeats: List<ChronicleEntry> = emptyList(),
    val gossipSeeds: List<GossipItem> = emptyList(),
    val moves: Map<String, String> = emptyMap(),
    val stanceDeltas: Map<String, Int> = emptyMap(),
    val wealthDelta: Long = 0L,
    val dangerDelta: Int = 0
)

/**
 * Family / clan brain (Phase 2): the household behind the named NPCs.
 *
 * Seeding is deterministic and idempotent: the player's own house is
 * always `family:player` (members are the living PARENT / SIBLING /
 * SPOUSE / CHILD relationships), and the most salient living ENEMY /
 * RIVAL / MASTER heads each get `family:<npcId>` until the roster
 * reaches [AiTuning.MAX_FAMILIES]. Doctrine is inherited from the head
 * NPC agent's personality when one exists, otherwise derived from the
 * head's relationship type plus jitter from the fork stream
 * `ai-family-seed-<familyId>` — the same house therefore seeds with
 * the same character whenever it first enters the simulation.
 *
 * Each year every non-dormant family makes one collective utility
 * move ([FamilyMoveKind]): doctrine axis + household need + stance /
 * memory pressure + inertia + noise from `ai-family-<familyId>-<age>`,
 * subject to cooldowns (hostile moves 3 years, others 2). Effects are
 * bounded: total wealth movement is clamped to ±150 silver a year,
 * member meter deltas to ±6 a person, family stat drift to
 * [AiTuning.FAMILY_STAT_DRIFT_PER_YEAR] points, and at most
 * [AiTuning.SALIENT_FAMILY_MOVES_PER_YEAR] beat surfaces (the rest is
 * chronicle + one gossip seed carrying the hinted intention). A feud
 * raid / avenging move at feud depth may queue a `FAMILY_FEUD`
 * scheduled consequence through
 * [ConsequenceLedgerEngine.admitScheduled], so the pending cap and
 * kind+actor merge rules are the ledger's, never bypassed.
 *
 * The player's own family never acts hostilely against the player,
 * however bad the stance gets; it aids, trades, raises heirs,
 * arranges marriages, reconciles internally, or lies low. A family
 * whose head was murdered or betrayed carries a diluted memory and a
 * virtual heir (heirName / heirBornAge, adult in 8–16 years): hostile
 * moves are gated until that heir comes of age, which is what makes
 * "the child grows up and collects" a promise instead of a dice roll.
 * Families with no living members, no feud, no grave memory and no
 * heir pending go dormant and retire after
 * [AiTuning.FAMILY_DORMANT_RETIRE_YEARS] dormant years.
 *
 * Pure Character -> Character; iteration sorted by familyId; the
 * caller's [SeededRNG] is only ever forked, never drawn from. This
 * engine writes expansion.ai.families / kinLinks / chronicle /
 * scheduled, plus the bounded wealth and member-meter effects it
 * reports. Kin inheritance lives in [MarriageAndHeirEngine].
 */
object FamilyAgentEngine {

    /** Yearly wealth taken across ALL families stays within this. */
    const val MAX_WEALTH_DELTA_PER_YEAR = 150L

    /** Yearly wealth GIVEN to the player across families caps lower:
     *  family aid/trade is a cushion, never an income engine. */
    const val MAX_POSITIVE_WEALTH_PER_YEAR = 75L

    /** Family chronicle lines appended per year (salient + grave). */
    const val MAX_CHRONICLE_PER_YEAR = 2

    /** Danger fed to the director stays within ±this. */
    const val MAX_DANGER_DELTA_PER_YEAR = 10

    /** Consequence template id queued by feud-depth hostile moves. */
    const val CONSEQUENCE_FAMILY_FEUD =
        ConsequenceLedgerEngine.CONSEQUENCE_FAMILY_FEUD

    private const val MIN_TICK_AGE = 6
    private const val HOSTILE_COOLDOWN_YEARS = 3
    private const val MOVE_COOLDOWN_YEARS = 2
    private const val MAX_MEMBER_METER_DELTA = 6

    private val HOSTILE_MOVES = setOf(
        FamilyMoveKind.AVENGE_KIN, FamilyMoveKind.FEUD_RAID
    )
    private val PLAYER_KIN_TYPES = setOf(
        RelationshipType.PARENT, RelationshipType.SIBLING,
        RelationshipType.SPOUSE, RelationshipType.CHILD
    )
    private val HEAD_TYPES = setOf(
        RelationshipType.ENEMY, RelationshipType.RIVAL,
        RelationshipType.MASTER
    )

    // ------------------------------------------------------------ seeding

    /**
     * Seeds missing families; idempotent and safe on old saves.
     * Existing families keep stance / memories / stats — only missing
     * doctrine axes, surname, seat and membership are filled in, so a
     * second call with the same character returns an equal character.
     */
    fun ensureSeeded(character: Character, rng: SeededRNG): Character {
        if (!character.isAlive) return character
        val age = character.currentAge
        val relById = character.relationships
            .filter { it.npcId.isNotBlank() }
            .sortedWith(
                compareByDescending<NpcRelationship> { it.isAlive }
                    .thenByDescending { abs(it.meter) }
                    .thenBy { it.npcId }
            )
            .distinctBy { it.npcId }
            .associateBy { it.npcId }
        val ai = character.expansion.ai
        val families = LinkedHashMap<String, FamilyAgentState>()
        for (family in ai.families
            .filter { it.familyId.isNotBlank() }
            .distinctBy { it.familyId }
            .sortedBy { it.familyId }
        ) {
            families[family.familyId] = family
        }
        // Over-cap corrupt state: the player's house and the most
        // consequential houses survive (mirrors the sanitizer ranking).
        // Evicted houses leave reciprocal links cleaned and a
        // tombstone, so seeding never resurrects them blank.
        val seedTombstones = mutableListOf<ChronicleEntry>()
        if (families.size > AiTuning.MAX_FAMILIES) {
            val ranked = families.values.sortedWith(
                compareByDescending<FamilyAgentState> {
                    it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
                }.thenByDescending { FamilyAiSupport.importance(it) }
                    .thenBy { it.familyId }
            ).take(AiTuning.MAX_FAMILIES)
            val keepIds = ranked.map { it.familyId }.toSet()
            val evicted = families.values.filter { it.familyId !in keepIds }
            families.keys.retainAll(keepIds)
            for (family in evicted) {
                seedTombstones += FamilyAiSupport.evictionTombstone(age, family)
            }
            val cleaned = FamilyAiSupport.cleanReciprocal(
                families.values.toList(),
                evicted.map { it.familyId }.toSet()
            )
            families.clear()
            for (family in cleaned) families[family.familyId] = family
        }

        // --- the player's own house, always present ---
        val kinRels = character.relationships
            .filter { it.isAlive && it.npcId.isNotBlank() && it.type in PLAYER_KIN_TYPES }
            .distinctBy { it.npcId }
        val kinIds = kinRels
            .sortedWith(
                compareByDescending<NpcRelationship> { kinWeight(it.type) + abs(it.meter) }
                    .thenBy { it.npcId }
            )
            .take(AiTuning.MAX_FAMILY_MEMBERS)
            .map { it.npcId }
            .sorted()
        val parentHead = kinRels
            .filter { it.type == RelationshipType.PARENT }
            .sortedWith(
                compareByDescending<NpcRelationship> { it.age }.thenBy { it.npcId }
            )
            .firstOrNull()
        val existingPlayer = families[FamilyAiSupport.PLAYER_FAMILY_ID]
        families[FamilyAiSupport.PLAYER_FAMILY_ID] = if (existingPlayer == null) {
            val stance = if (kinRels.isEmpty()) {
                50
            } else {
                (kinRels.sumOf { it.meter } / kinRels.size).coerceIn(0, 80)
            }
            FamilyAiSupport.newFamily(
                character = character,
                familyId = FamilyAiSupport.PLAYER_FAMILY_ID,
                headRel = parentHead,
                memberIds = kinIds,
                stance = stance,
                surname = FamilyAiSupport.surnameOf(character.name),
                rng = rng
            )
        } else {
            val headAlive = existingPlayer.headNpcId.isNotBlank() &&
                relById[existingPlayer.headNpcId]?.isAlive == true &&
                existingPlayer.headNpcId in kinIds
            existingPlayer.copy(
                headNpcId = if (headAlive) {
                    existingPlayer.headNpcId
                } else {
                    parentHead?.npcId ?: ""
                },
                surname = existingPlayer.surname.ifBlank {
                    FamilyAiSupport.surnameOf(character.name)
                },
                regionId = existingPlayer.regionId.ifBlank {
                    character.location.region.canonical().name
                },
                sectId = existingPlayer.sectId.ifBlank { character.sectId ?: "" },
                memberIds = kinIds,
                doctrine = FamilyAiSupport.fillDoctrine(
                    existingPlayer.doctrine, character, parentHead,
                    FamilyAiSupport.PLAYER_FAMILY_ID, rng
                ),
                dormantYears = 0
            )
        }

        // --- refresh existing NPC houses (membership / succession) ---
        for (familyId in families.keys.sorted()) {
            if (familyId == FamilyAiSupport.PLAYER_FAMILY_ID) continue
            val family = families.getValue(familyId)
            val headRel = relById[family.headNpcId]
            val kinMembers = ai.kinLinks
                .filter { it.familyId == familyId }
                .map { it.npcId }
                .filter { id ->
                    // Virtual heir joins memberIds only once it has
                    // succeeded as head; before that it is a promise,
                    // and adding it here would break seed idempotence.
                    relById[id]?.isAlive == true ||
                        id == family.headNpcId
                }
            var members = (family.memberIds + listOfNotNull(
                family.headNpcId.takeIf { it.isNotBlank() },
                family.heirNpcId.takeIf { it.isNotBlank() }
            ) + kinMembers).distinct()
            members = FamilyAiSupport.capMembers(
                members, listOf(family.headNpcId, family.heirNpcId)
            )
            val head = when {
                // Virtual heir already succeeded: the house is headed
                // by the grown heir (no relationship row); keep that
                // head instead of re-running succession every seed.
                family.headNpcId.startsWith("heir:") -> family.headNpcId
                headRel?.isAlive == true -> family.headNpcId
                family.heirNpcId.isNotBlank() &&
                    relById[family.heirNpcId]?.isAlive == true &&
                    (relById[family.heirNpcId]?.age ?: 0) >= AiTuning.HEIR_MATURE_AGE ->
                    family.heirNpcId
                headRel != null && !headRel.isAlive &&
                    FamilyAiSupport.heirPending(family, character) ->
                    // The murdered head stays on the tablet until the
                    // virtual heir comes of age and succeeds.
                    family.headNpcId
                else -> members
                    .mapNotNull { relById[it] }
                    .filter { it.isAlive }
                    .sortedWith(
                        compareByDescending<NpcRelationship> { it.age }
                            .thenBy { it.npcId }
                    )
                    .firstOrNull()?.npcId ?: family.headNpcId
            }
            families[familyId] = family.copy(
                headNpcId = head,
                surname = family.surname.ifBlank {
                    FamilyAiSupport.surnameOf(headRel?.name ?: "")
                },
                regionId = family.regionId.ifBlank {
                    character.location.region.canonical().name
                },
                sectId = family.sectId.ifBlank { headRel?.sectId ?: "" },
                memberIds = members,
                doctrine = FamilyAiSupport.fillDoctrine(
                    family.doctrine, character, relById[head], familyId, rng
                )
            )
        }

        // --- seed houses for the most salient enemy / rival / master heads ---
        val claimed = families.values
            .flatMap { it.memberIds + it.headNpcId + it.heirNpcId }
            .filter { it.isNotBlank() }
            .toSet()
        val agentById = ai.npcAgents.associateBy { it.npcId }
        val candidates = character.relationships
            .filter {
                it.isAlive && it.npcId.isNotBlank() && it.type in HEAD_TYPES &&
                    it.npcId !in claimed &&
                    FamilyAiSupport.familyIdFor(it.npcId) !in families
            }
            .distinctBy { it.npcId }
            .sortedWith(
                compareByDescending<NpcRelationship> { headSalience(it, age, agentById) }
                    .thenBy { it.npcId }
            )
        val tombstonedIds = ai.chronicle
            .filter { it.kind == FamilyAiSupport.EVICTION_TOMBSTONE_KIND }
            .map { it.actorId }
            .toSet()
        for (head in candidates) {
            if (families.size >= AiTuning.MAX_FAMILIES) break
            val familyId = FamilyAiSupport.familyIdFor(head.npcId)
            // An evicted/retired house is not reseeded blank with a
            // fresh stance; only a grave deed (onDeed) may raise it
            // again, carrying the grudge that justifies it.
            if (familyId in tombstonedIds) continue
            val kinMembers = ai.kinLinks
                .filter { it.familyId == familyId }
                .map { it.npcId }
                .filter { relById[it]?.isAlive == true }
            families[familyId] = FamilyAiSupport.newFamily(
                character = character,
                familyId = familyId,
                headRel = head,
                memberIds = FamilyAiSupport.capMembers(
                    (listOf(head.npcId) + kinMembers).distinct(),
                    listOf(head.npcId)
                ),
                stance = (head.meter * 3 / 4).coerceIn(
                    AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                ),
                surname = FamilyAiSupport.surnameOf(head.name),
                rng = rng
            )
        }

        val sorted = families.values.sortedBy { it.familyId }
        if (sorted == ai.families && seedTombstones.isEmpty()) return character
        var chronicle = ai.chronicle
        for (entry in seedTombstones) {
            chronicle = ChronicleEngine.appendEntry(chronicle, entry)
        }
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(families = sorted, chronicle = chronicle)
            )
        )
    }

    private fun kinWeight(type: RelationshipType): Int = when (type) {
        RelationshipType.SPOUSE, RelationshipType.CHILD,
        RelationshipType.PARENT -> 40
        RelationshipType.SIBLING -> 30
        else -> 0
    }

    private fun headSalience(
        rel: NpcRelationship,
        playerAge: Int,
        agentById: Map<String, com.example.data.model.NpcAgentState>
    ): Int {
        val typeWeight = when (rel.type) {
            RelationshipType.MASTER -> 38
            RelationshipType.ENEMY -> 35
            RelationshipType.RIVAL -> 30
            else -> 0
        }
        val recency = (20 - (playerAge - rel.lastInteractionAge)
            .coerceAtLeast(0) * 2).coerceAtLeast(0)
        val memory = agentById[rel.npcId]?.memories
            ?.maxOfOrNull { it.salience } ?: 0
        return abs(rel.meter) + typeWeight + recency + memory +
            rel.cultivationRealm.order * 3
    }

    // ------------------------------------------------------------ yearly tick

    private data class Candidate(val kind: FamilyMoveKind, val utility: Double)

    private data class MoveOutcome(
        val family: FamilyAgentState,
        val wealthProposed: Long = 0L,
        val memberMeterDelta: Int = 0,
        val dangerDelta: Int = 0,
        val chronicle: ChronicleEntry? = null,
        val utility: Double = 0.0,
        val feudWithPlayer: Boolean? = null,
        val scheduled: ScheduledConsequence? = null,
        /** Stance/resources that only land if silver actually moves
         *  (compensation): scaled by the paid fraction in tickYear. */
        val paymentStanceDelta: Int = 0,
        val paymentResourcesDelta: Int = 0,
        val paymentFeudClear: Boolean = false
    )

    /**
     * One year of family moves. Families tick in familyId order; the
     * returned effects are already applied (see [AiFamilyEffects]).
     */
    fun tickYear(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, AiFamilyEffects> {
        if (!character.isAlive || character.currentAge < MIN_TICK_AGE ||
            character.expansion.ai.families.isEmpty()
        ) {
            return character to AiFamilyEffects()
        }
        val age = character.currentAge
        val ai = character.expansion.ai
        val relById = character.relationships
            .filter { it.npcId.isNotBlank() }
            .distinctBy { it.npcId }
            .associateBy { it.npcId }
        val playerMarried = character.relationships.any {
            it.isAlive && it.type == RelationshipType.SPOUSE
        }

        val families = LinkedHashMap<String, FamilyAgentState>()
        for (family in ai.families
            .filter { it.familyId.isNotBlank() }
            .distinctBy { it.familyId }
            .sortedBy { it.familyId }
            .take(AiTuning.MAX_FAMILIES)
        ) {
            families[family.familyId] = family
        }

        val moves = LinkedHashMap<String, String>()
        val stanceDeltas = LinkedHashMap<String, Int>()
        val meterDeltas = LinkedHashMap<String, Int>()
        val chronicleCandidates = mutableListOf<Pair<ChronicleEntry, Double>>()
        val scheduledProposals = mutableListOf<ScheduledConsequence>()
        val feudChanges = mutableListOf<Pair<String, Boolean>>()
        val retired = mutableSetOf<String>()
        var wealthTotal = 0L
        var positiveWealthTotal = 0L
        var negativeWealthTotal = 0L
        var dangerTotal = 0

        for (familyId in families.keys.sorted()) {
            val original = families.getValue(familyId)
            val heirPendingBefore =
                FamilyAiSupport.heirPending(original, character)
            var family = original.copy(
                memories = FamilyAiSupport.decayMemories(original.memories)
                    .map { memory ->
                        // While the heir is still a child, the blood
                        // debt's salience floors: the house rehearses
                        // the story so it survives until adulthood.
                        if (heirPendingBefore && memory.valence <= -30 &&
                            (memory.kind == DeedKind.MURDER ||
                                memory.kind == DeedKind.BETRAYAL)
                        ) {
                            memory.copy(salience = maxOf(memory.salience, 35))
                        } else {
                            memory
                        }
                    },
                moveCooldowns = original.moveCooldowns
                    .filterValues { it > age }
                    .toSortedMap()
            )
            val isPlayerFamily = familyId == FamilyAiSupport.PLAYER_FAMILY_ID
            val aliveMembers = FamilyAiSupport.aliveMemberIds(family, relById)
            val graveNegative = family.memories.any {
                it.salience >= 40 && it.valence <= -30
            }
            val inFeud = family.feudFamilyIds.isNotEmpty() ||
                family.stanceToPlayer <= -60
            val heirPending = FamilyAiSupport.heirPending(family, character)
            val heirAdult = FamilyAiSupport.heirAdult(family, character)

            // Dormancy / retirement: no living members, no feud, no
            // grave memory, no heir promise — the house fades.
            if (!isPlayerFamily && aliveMembers.isEmpty() && !inFeud &&
                !graveNegative && !heirPending && !heirAdult
            ) {
                val dormant = family.dormantYears + 1
                if (dormant >= AiTuning.FAMILY_DORMANT_RETIRE_YEARS) {
                    retired += familyId
                } else {
                    families[familyId] = family.copy(dormantYears = dormant)
                }
                continue
            }
            family = family.copy(dormantYears = 0)

            // Slow stance drift toward neutral when nothing grave is
            // being carried and no feud / alliance pins the stance.
            val allied = FamilyAiSupport.PLAYER_FAMILY_ID in family.alliedFamilyIds
            if (!allied && !inFeud && abs(family.stanceToPlayer) > 10 &&
                family.memories.none { it.salience >= 40 && abs(it.valence) >= 30 }
            ) {
                family = family.copy(
                    stanceToPlayer = family.stanceToPlayer +
                        if (family.stanceToPlayer > 0) -1 else 1
                )
            }

            val moveRng = rng.fork("ai-family-$familyId-$age")
            val choice = chooseMove(
                character = character,
                family = family,
                aliveMembers = aliveMembers,
                heirPending = heirPending,
                heirAdult = heirAdult,
                playerMarried = playerMarried,
                rng = moveRng
            )
            val outcome = applyMove(
                character = character,
                family = family,
                kind = choice.kind,
                utility = choice.utility,
                aliveMembers = aliveMembers,
                heirPending = heirPending,
                heirAdult = heirAdult,
                relById = relById,
                rng = moveRng
            )
            // Wealth budget shared across families, in sorted order:
            // gains cap at +75/yr, losses at -150/yr, and a taking
            // never exceeds the silver actually on hand right now —
            // so the chronicle amount below is the amount that moved.
            val available = (character.stats.wealth + wealthTotal)
                .coerceAtLeast(0L)
            val allowedWealth = when {
                outcome.wealthProposed > 0 -> minOf(
                    outcome.wealthProposed,
                    MAX_POSITIVE_WEALTH_PER_YEAR - positiveWealthTotal
                ).coerceAtLeast(0L)
                outcome.wealthProposed < 0 -> maxOf(
                    outcome.wealthProposed,
                    -MAX_WEALTH_DELTA_PER_YEAR - negativeWealthTotal,
                    -available
                ).coerceAtMost(0L)
                else -> 0L
            }
            wealthTotal += allowedWealth
            if (allowedWealth > 0) positiveWealthTotal += allowedWealth
            if (allowedWealth < 0) negativeWealthTotal += allowedWealth

            var updated = outcome.family
            // Compensation stance/resources/feud-clear land only on
            // actual payment, scaled by the paid fraction: an unpaid
            // demand buys no goodwill.
            if (outcome.paymentStanceDelta != 0 ||
                outcome.paymentResourcesDelta != 0 ||
                outcome.paymentFeudClear
            ) {
                val proposed = -outcome.wealthProposed
                val paid = -allowedWealth
                if (proposed > 0 && paid > 0) {
                    val stanceGain = maxOf(
                        1,
                        (outcome.paymentStanceDelta * paid / proposed)
                            .toInt()
                    )
                    updated = updated.copy(
                        stanceToPlayer = updated.stanceToPlayer + stanceGain,
                        resources = updated.resources +
                            (outcome.paymentResourcesDelta * paid /
                                proposed).toInt()
                    )
                    if (outcome.paymentFeudClear &&
                        updated.stanceToPlayer >= -20
                    ) {
                        feudChanges += familyId to false
                    }
                }
            }

            // Bounded stat drift, whatever the move wanted.
            updated = updated.copy(
                honor = clampDrift(original.honor, updated.honor),
                resources = clampDrift(original.resources, updated.resources),
                cohesion = clampDrift(original.cohesion, updated.cohesion),
                reputation = clampDrift(original.reputation, updated.reputation),
                stanceToPlayer = updated.stanceToPlayer.coerceIn(
                    AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                ),
                memories = FamilyAiSupport.pruneMemories(updated.memories),
                goals = updated.goals.take(AiTuning.MAX_GOALS_PER_AGENT),
                lastMove = choice.kind.name,
                lastMoveAge = age,
                moveCooldowns = updatedCooldowns(
                    family.moveCooldowns, choice.kind, age
                )
            )
            families[familyId] = updated
            moves[familyId] = choice.kind.name
            val stanceDelta = updated.stanceToPlayer - original.stanceToPlayer
            if (stanceDelta != 0) stanceDeltas[familyId] = stanceDelta

            dangerTotal = (dangerTotal + outcome.dangerDelta).coerceIn(
                -MAX_DANGER_DELTA_PER_YEAR, MAX_DANGER_DELTA_PER_YEAR
            )
            if (outcome.memberMeterDelta != 0) {
                val perMember = outcome.memberMeterDelta
                    .coerceIn(-MAX_MEMBER_METER_DELTA, MAX_MEMBER_METER_DELTA)
                for (memberId in aliveMembers.sorted()) {
                    // Per-person cap across ALL families this year.
                    meterDeltas[memberId] =
                        ((meterDeltas[memberId] ?: 0) + perMember)
                            .coerceIn(
                                -MAX_MEMBER_METER_DELTA,
                                MAX_MEMBER_METER_DELTA
                            )
                }
            }
            outcome.chronicle?.let { rawEntry ->
                if (rawEntry.importance >= 2) {
                    // Chronicle states the silver that actually moved.
                    val entry = if (outcome.wealthProposed != 0L) {
                        val moved = kotlin.math.abs(allowedWealth)
                        rawEntry.copy(
                            textEn = rawEntry.textEn +
                                " ($moved silver actually changed hands.)",
                            textAr = rawEntry.textAr +
                                " (انتقل فعليًا $moved من الفضة.)",
                            textZh = rawEntry.textZh +
                                "（实际易手${moved}两银。）"
                        )
                    } else {
                        rawEntry
                    }
                    chronicleCandidates += entry to outcome.utility
                }
            }
            outcome.feudWithPlayer?.let { feudChanges += familyId to it }
            outcome.scheduled?.let { scheduledProposals += it }
        }

        // Retired houses leave every alliance / feud list (with a
        // tombstone candidate so they are not reseeded blank); feud
        // changes mirror onto the player's house.
        for (familyId in retired) {
            families.remove(familyId)?.let { gone ->
                chronicleCandidates +=
                    FamilyAiSupport.evictionTombstone(age, gone) to -1.0
            }
        }
        for ((familyId, feud) in feudChanges) {
            val family = families[familyId] ?: continue
            families[familyId] = if (feud) {
                family.copy(
                    feudFamilyIds = (family.feudFamilyIds +
                        FamilyAiSupport.PLAYER_FAMILY_ID)
                        .distinct().sorted(),
                    alliedFamilyIds = family.alliedFamilyIds -
                        FamilyAiSupport.PLAYER_FAMILY_ID
                )
            } else {
                family.copy(
                    feudFamilyIds = family.feudFamilyIds -
                        FamilyAiSupport.PLAYER_FAMILY_ID
                )
            }
            val playerFamily = families[FamilyAiSupport.PLAYER_FAMILY_ID]
            if (playerFamily != null && familyId != FamilyAiSupport.PLAYER_FAMILY_ID) {
                families[FamilyAiSupport.PLAYER_FAMILY_ID] = if (feud) {
                    playerFamily.copy(
                        feudFamilyIds = (playerFamily.feudFamilyIds + familyId)
                            .distinct().sorted(),
                        alliedFamilyIds = playerFamily.alliedFamilyIds - familyId
                    )
                } else {
                    playerFamily.copy(
                        feudFamilyIds = playerFamily.feudFamilyIds - familyId
                    )
                }
            }
        }
        if (retired.isNotEmpty()) {
            for (familyId in families.keys.sorted()) {
                val family = families.getValue(familyId)
                families[familyId] = family.copy(
                    alliedFamilyIds = family.alliedFamilyIds - retired,
                    feudFamilyIds = family.feudFamilyIds - retired
                )
            }
        }

        // Scheduled feud consequences go through the ledger's admission
        // rules; a refusal is reported, never silent.
        var scheduled = ai.scheduled
        var refusedEntry: ChronicleEntry? = null
        if (scheduledProposals.isNotEmpty()) {
            val (kept, _, refused) = ConsequenceLedgerEngine.admitScheduled(
                ai.scheduled, scheduledProposals
            )
            scheduled = kept
            if (refused.isNotEmpty()) {
                refusedEntry = ChronicleEntry(
                    age = age,
                    kind = "CONSEQUENCE_MERGED",
                    actorId = refused.first().actorId,
                    deedId = refused.first().deedId,
                    textEn = "Old obligations crowded out a new family reckoning; " +
                        "it folded into what was already owed.",
                    textAr = "ازدحمت الالتزامات القديمة فطُويت محاسبة عائلية جديدة " +
                        "فيما كان مستحقًا أصلًا.",
                    textZh = "旧债未清，新的家族清算并入了原有的账目。",
                    importance = 1
                )
            }
        }

        val rankedChronicle = chronicleCandidates.sortedWith(
            compareByDescending<Pair<ChronicleEntry, Double>> { it.first.importance }
                .thenByDescending { it.second }
                .thenBy { it.first.actorId }
        )
        val salient = rankedChronicle
            .take(AiTuning.SALIENT_FAMILY_MOVES_PER_YEAR)
            .map { it.first }
        // Chronicle budget: at most MAX_CHRONICLE_PER_YEAR lines —
        // the salient beat plus importance-3 lines (and the refused
        // -scheduling line only if a slot remains). The rest of the
        // year's moves still report through moves/gossip.
        val appended = (rankedChronicle
            .filter { (entry, _) ->
                entry in salient || entry.importance >= 3
            }
            .map { it.first } + listOfNotNull(refusedEntry))
            .distinct()
            .take(MAX_CHRONICLE_PER_YEAR)
        var chronicle = ai.chronicle
        for (entry in appended) {
            chronicle = ChronicleEngine.appendEntry(chronicle, entry)
        }

        // One gossip seed carrying the salient intention hint.
        val gossipSeeds = salient.map { entry ->
            val family = families[entry.actorId]
            val moveName = moves[entry.actorId] ?: ""
            val move = FamilyMoveKind.entries.firstOrNull { it.name == moveName }
                ?: FamilyMoveKind.LIE_LOW
            val (nameEn, nameAr, nameZh) = if (family != null) {
                FamilyAiSupport.displayName(family, character)
            } else {
                Triple(entry.actorId, entry.actorId, entry.actorId)
            }
            val (en, ar, zh) = intentionPhrase(move, nameEn, nameAr, nameZh)
            val positive = move in setOf(
                FamilyMoveKind.OFFER_AID, FamilyMoveKind.RECONCILE,
                FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE
            )
            GossipItem(
                id = "gossip_ai_${character.id}_family_" +
                    "${entry.actorId.replace(Regex("[^A-Za-z0-9_-]"), "_")}_$age",
                characterId = character.id,
                contentEn = en,
                contentAr = ar,
                contentZh = zh,
                type = GossipType.TRUE,
                sentiment = if (positive) {
                    GossipSentiment.POSITIVE
                } else {
                    GossipSentiment.NEGATIVE
                },
                originCity = character.location.cityEn,
                spreadCount = rng.fork("ai-family-gossip-${entry.actorId}-$age")
                    .nextInt(2..5),
                createdAge = age
            )
        }

        val actualWealth = if (wealthTotal < 0) {
            maxOf(wealthTotal, -character.stats.wealth)
        } else {
            wealthTotal
        }
        val relationships = character.relationships.map { rel ->
            val delta = meterDeltas[rel.npcId] ?: 0
            if (delta == 0 || !rel.isAlive) {
                rel
            } else {
                rel.copy(meter = (rel.meter + delta).coerceIn(-100, 100))
            }
        }
        val result = character.copy(
            stats = character.stats.copy(
                wealth = (character.stats.wealth + actualWealth).coerceAtLeast(0L)
            ),
            relationships = relationships,
            expansion = character.expansion.copy(
                ai = ai.copy(
                    families = families.values.sortedBy { it.familyId },
                    chronicle = chronicle,
                    scheduled = scheduled
                )
            )
        )
        return result to AiFamilyEffects(
            chronicle = appended,
            salientBeats = salient,
            gossipSeeds = gossipSeeds,
            moves = moves,
            stanceDeltas = stanceDeltas,
            wealthDelta = actualWealth,
            dangerDelta = dangerTotal
        )
    }

    private fun clampDrift(before: Int, after: Int): Int {
        val drift = AiTuning.FAMILY_STAT_DRIFT_PER_YEAR
        return after.coerceIn(before - drift, before + drift)
            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
    }

    private fun updatedCooldowns(
        current: Map<String, Int>,
        kind: FamilyMoveKind,
        age: Int
    ): Map<String, Int> {
        val next = current.filterValues { it > age }.toMutableMap()
        val years = when (kind) {
            in HOSTILE_MOVES -> HOSTILE_COOLDOWN_YEARS
            FamilyMoveKind.LIE_LOW -> 0
            else -> MOVE_COOLDOWN_YEARS
        }
        if (years > 0) next[kind.name] = age + years
        return next.toSortedMap()
    }

    private fun chooseMove(
        character: Character,
        family: FamilyAgentState,
        aliveMembers: List<String>,
        heirPending: Boolean,
        heirAdult: Boolean,
        playerMarried: Boolean,
        rng: SeededRNG
    ): Candidate {
        val age = character.currentAge
        val isPlayerFamily = family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
        val stance = family.stanceToPlayer
        val allied = FamilyAiSupport.PLAYER_FAMILY_ID in family.alliedFamilyIds
        val feud = FamilyAiSupport.PLAYER_FAMILY_ID in family.feudFamilyIds ||
            stance <= -60
        val negPressure = family.memories
            .filter { it.valence < 0 }
            .maxOfOrNull { abs(it.valence) * it.salience / 100 } ?: 0
        val posPressure = family.memories
            .filter { it.valence > 0 }
            .maxOfOrNull { it.valence * it.salience / 100 } ?: 0
        // At feud depth a thinned-but-carried blood debt still counts:
        // the heir may take 16 years to grow into it.
        val graveNegative = family.memories.any {
            it.valence <= -30 &&
                (it.salience >= 40 || (stance <= -60 && it.salience >= 25))
        }
        val gravePositive = family.memories.any {
            it.salience >= 40 && it.valence >= 30
        }
        // Someone must be able to act: a living member, or the heir
        // grown. A pending virtual heir gates hostile moves outright —
        // the house waits for its child.
        val canAct = aliveMembers.isNotEmpty() || heirAdult
        val hostileGated = !canAct || allied || isPlayerFamily ||
            (heirPending && graveNegative &&
                family.memories.any {
                    it.kind == DeedKind.MURDER || it.kind == DeedKind.BETRAYAL
                })

        fun axis(kind: PersonalityAxis): Int =
            FamilyAiSupport.axis(family.doctrine, kind)

        fun utility(
            kind: FamilyMoveKind,
            axisKind: PersonalityAxis,
            need: Int,
            bias: Double,
            situational: Double = 0.0
        ): Candidate {
            var score = axis(axisKind) * AiTuning.DOCTRINE_WEIGHT +
                need.coerceIn(0, 100) * AiTuning.SECT_NEED_WEIGHT +
                bias + situational
            if (family.lastMove == kind.name &&
                age - family.lastMoveAge in 0..3
            ) {
                score += AiTuning.UTILITY_INERTIA_BONUS
            }
            score += (rng.nextDouble() * 2.0 - 1.0) * AiTuning.UTILITY_NOISE
            return Candidate(kind, score)
        }

        val candidates = mutableListOf<Candidate>()
        fun add(candidate: Candidate?) {
            if (candidate == null) return
            val blockedUntil = family.moveCooldowns[candidate.kind.name]
                ?: Int.MIN_VALUE
            if (candidate.kind == FamilyMoveKind.LIE_LOW || age >= blockedUntil) {
                candidates += candidate
            }
        }

        // Fixed enum order: noise draws are deterministic per state.
        if (!allied && !playerMarried && age >= 18 && canAct &&
            (isPlayerFamily || stance >= 10)
        ) {
            add(utility(
                FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE, PersonalityAxis.LOYALTY,
                50 + stance / 2, -10.0, axis(PersonalityAxis.AMBITION) / 5.0
            ))
        }
        // A ghost house (no living actor, no grown heir) cannot
        // demand or reconcile: somebody must carry the words.
        if (!isPlayerFamily && !allied && (stance < 0 || graveNegative) &&
            canAct
        ) {
            add(utility(
                FamilyMoveKind.DEMAND_COMPENSATION, PersonalityAxis.PRIDE,
                negPressure, -5.0, if (stance < 0) -stance / 4.0 else 0.0
            ))
        }
        if (!hostileGated && graveNegative && stance <= -30) {
            // A house holding an AVENGE_KIN goal has rehearsed this
            // for years; the need does not thin with the memory.
            val goalPressure = if (family.goals.any {
                    it.kind == AgentGoalKind.AVENGE_KIN
                }
            ) {
                45
            } else {
                0
            }
            add(utility(
                FamilyMoveKind.AVENGE_KIN, PersonalityAxis.VENGEANCE,
                maxOf(negPressure, goalPressure), -15.0, -stance / 5.0
            ))
        }
        if (canAct && family.resources >= 25 &&
            (stance >= 25 || gravePositive ||
                (isPlayerFamily && aliveMembers.isNotEmpty()))
        ) {
            add(utility(
                FamilyMoveKind.OFFER_AID, PersonalityAxis.COMPASSION,
                maxOf(posPressure, stance), -8.0
            ))
        }
        if (canAct && family.resources < 90) {
            add(utility(
                FamilyMoveKind.EXPAND_TRADE, PersonalityAxis.GREED,
                100 - family.resources, -5.0
            ))
        }
        if (!hostileGated && (stance <= -40 || feud) && family.resources >= 25) {
            add(utility(
                FamilyMoveKind.FEUD_RAID, PersonalityAxis.VENGEANCE,
                negPressure / 2 + family.honor / 2, -18.0, -stance / 4.0
            ))
        }
        if (!allied && (stance < 0 || feud) && canAct) {
            add(utility(
                FamilyMoveKind.RECONCILE, PersonalityAxis.COMPASSION,
                100 - abs(stance), 0.0,
                if (family.cohesion < 40) 8.0 else 0.0
            ))
        }
        val headAge = character.relationships
            .firstOrNull { it.npcId == family.headNpcId }?.age ?: 0
        if (heirPending || (heirAdult && aliveMembers.isEmpty()) ||
            family.cohesion < 45 || headAge >= 60 ||
            (isPlayerFamily && family.cohesion < 60)
        ) {
            add(utility(
                FamilyMoveKind.RAISE_HEIR, PersonalityAxis.LOYALTY,
                when {
                    heirPending -> 80
                    heirAdult -> 60
                    else -> 100 - family.cohesion
                }, -5.0
            ))
        }

        val lieLow = Candidate(
            FamilyMoveKind.LIE_LOW,
            15.0 + (100 - family.cohesion) * 0.30 +
                (100 - family.resources) * 0.10 +
                // A grown heir with a blood debt due does not sit quiet.
                (if (graveNegative && heirAdult) -12.0 else 0.0) +
                (rng.nextDouble() * 2.0 - 1.0) * AiTuning.UTILITY_NOISE
        )
        val best = candidates.sortedWith(
            compareByDescending<Candidate> { it.utility }
                .thenBy { it.kind.name }
        ).firstOrNull()
        return if (best == null ||
            best.utility < AiTuning.UTILITY_ACT_THRESHOLD ||
            lieLow.utility > best.utility
        ) {
            lieLow
        } else {
            best
        }
    }

    private fun applyMove(
        character: Character,
        family: FamilyAgentState,
        kind: FamilyMoveKind,
        utility: Double,
        aliveMembers: List<String>,
        heirPending: Boolean,
        heirAdult: Boolean,
        relById: Map<String, NpcRelationship>,
        rng: SeededRNG
    ): MoveOutcome {
        val age = character.currentAge
        val (nameEn, nameAr, nameZh) =
            FamilyAiSupport.displayName(family, character)
        fun entry(
            entryKind: String,
            importance: Int,
            en: String,
            ar: String,
            zh: String,
            deedId: String = ""
        ): ChronicleEntry = ChronicleEntry(
            age = age,
            kind = entryKind,
            actorId = family.familyId,
            deedId = deedId,
            textEn = en,
            textAr = ar,
            textZh = zh,
            importance = importance
        )
        val drivingMemory = family.memories
            .filter { it.valence < 0 }
            .maxByOrNull { abs(it.valence) * it.salience }
        fun feudConsequence(): ScheduledConsequence? {
            if (family.stanceToPlayer > -60 &&
                FamilyAiSupport.PLAYER_FAMILY_ID !in family.feudFamilyIds
            ) {
                return null
            }
            // Due inside the ledger's FAMILY_FEUD band (2..8 years);
            // actor carries the "family:<familyId>" prefix the
            // composer resolves (our familyIds already start with
            // "family:", hence the doubled prefix on the wire).
            val due = age + rng.nextInt(2..5)
            return ScheduledConsequence(
                id = "cons_family_feud_" +
                    family.familyId.replace(Regex("[^A-Za-z0-9_-]"), "_") +
                    "_$age",
                deedId = drivingMemory?.deedId ?: "",
                kind = CONSEQUENCE_FAMILY_FEUD,
                actorId = "family:${family.familyId}",
                dueAge = due,
                createdAge = age
            )
        }

        return when (kind) {
            FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE -> MoveOutcome(
                family = family.copy(
                    stanceToPlayer = family.stanceToPlayer + 4,
                    honor = family.honor + 1,
                    reputation = family.reputation + 1,
                    goals = FamilyAiSupport.mergeGoals(
                        family.goals,
                        listOf(AgentGoal(
                            kind = AgentGoalKind.COURT_ALLY,
                            targetId = "player",
                            createdAge = age
                        ))
                    )
                ),
                memberMeterDelta = 2,
                chronicle = entry(
                    "FAMILY_MARRIAGE_OFFER", 2,
                    "The $nameEn sends matchmakers: a marriage alliance is on the table.",
                    "أرسلت $nameAr الخاطبات: تحالف بالزواج مطروح على الطاولة.",
                    "${nameZh}派来媒人，提出联姻结盟。"
                ),
                utility = utility
            )
            FamilyMoveKind.DEMAND_COMPENSATION -> {
                val payment = minOf(60, 20 + family.resources / 2).toLong()
                // Stance/resources/feud-clear are payment-gated in
                // tickYear: an empty purse buys no goodwill.
                MoveOutcome(
                    family = family.copy(
                        honor = family.honor + 2
                    ),
                    wealthProposed = -payment,
                    memberMeterDelta = 3,
                    chronicle = entry(
                        "FAMILY_COMPENSATION", 2,
                        "The $nameEn demands compensation for old wrongs.",
                        "طالبت $nameAr بتعويض عن مظالم قديمة.",
                        "${nameZh}索要旧怨赔偿。"
                    ),
                    utility = utility,
                    paymentStanceDelta = 8,
                    paymentResourcesDelta = 3,
                    paymentFeudClear = true
                )
            }
            FamilyMoveKind.AVENGE_KIN -> {
                val cooled = family.memories.map { memory ->
                    if (drivingMemory != null &&
                        memory.deedId == drivingMemory.deedId &&
                        memory.deedId.isNotBlank()
                    ) {
                        memory.copy(
                            valence = (memory.valence + 25).coerceAtMost(0),
                            salience = (memory.salience - 25)
                                .coerceAtLeast(AiTuning.MEMORY_FORGET_SALIENCE)
                        )
                    } else {
                        memory
                    }
                }
                MoveOutcome(
                    family = family.copy(
                        stanceToPlayer = family.stanceToPlayer + 8,
                        honor = family.honor + 3,
                        cohesion = family.cohesion + 2,
                        resources = family.resources - 3,
                        reputation = family.reputation - 2,
                        memories = cooled,
                        goals = family.goals.filterNot {
                            it.kind == AgentGoalKind.AVENGE_KIN
                        }
                    ),
                    wealthProposed = -rng.nextInt(30..80).toLong(),
                    memberMeterDelta = -6,
                    dangerDelta = 6,
                    chronicle = entry(
                        "FAMILY_AVENGE_KIN", 3,
                        "The $nameEn collects its blood debt at last; " +
                            "the heir's promise is kept.",
                        "اقتصّت $nameAr أخيرًا لدمها؛ وُفي بوعد الوارث.",
                        "${nameZh}终于讨回血债，继承人的誓言得偿。"
                    ),
                    utility = utility,
                    scheduled = feudConsequence()
                )
            }
            FamilyMoveKind.OFFER_AID -> MoveOutcome(
                // Aid is not free goodwill: it spends the house's
                // resources and stance, and leaves an obligation on
                // the books (REPAY_DEBT toward the player).
                family = family.copy(
                    stanceToPlayer = family.stanceToPlayer - 3,
                    cohesion = family.cohesion + 2,
                    resources = family.resources - 4,
                    honor = family.honor + 1,
                    goals = FamilyAiSupport.mergeGoals(
                        family.goals,
                        listOf(
                            AgentGoal(
                                kind = AgentGoalKind.PROTECT_PLAYER,
                                targetId = "player",
                                createdAge = age
                            ),
                            AgentGoal(
                                kind = AgentGoalKind.REPAY_DEBT,
                                targetId = "player",
                                createdAge = age
                            )
                        )
                    )
                ),
                wealthProposed = rng.nextInt(20..60).toLong(),
                memberMeterDelta = 5,
                dangerDelta = -2,
                chronicle = entry(
                    "FAMILY_OFFER_AID", 2,
                    "The $nameEn stands by you when it matters, at a cost to itself.",
                    "وقفت $nameAr إلى جانبك بالمال والرجال حين احتجتها.",
                    "${nameZh}在紧要关头出钱出力，站在你这一边。"
                ),
                utility = utility
            )
            FamilyMoveKind.EXPAND_TRADE -> MoveOutcome(
                family = family.copy(
                    resources = family.resources + 4,
                    cohesion = family.cohesion + 1,
                    reputation = family.reputation + 1
                ),
                wealthProposed = if (
                    family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID ||
                    FamilyAiSupport.PLAYER_FAMILY_ID in family.alliedFamilyIds ||
                    family.stanceToPlayer >= 30
                ) {
                    rng.nextInt(10..30).toLong()
                } else {
                    0L
                },
                memberMeterDelta = 1,
                utility = utility
            )
            FamilyMoveKind.FEUD_RAID -> MoveOutcome(
                family = family.copy(
                    stanceToPlayer = family.stanceToPlayer - 8,
                    honor = family.honor + 2,
                    // Raiding costs hands, horses, and stores.
                    resources = family.resources - 4,
                    cohesion = family.cohesion + 1,
                    reputation = family.reputation - 3,
                    goals = FamilyAiSupport.mergeGoals(
                        family.goals,
                        listOf(AgentGoal(
                            kind = AgentGoalKind.AVENGE_KIN,
                            targetId = "player",
                            createdAge = age
                        ))
                    )
                ),
                wealthProposed = -rng.nextInt(40..90).toLong(),
                memberMeterDelta = -6,
                dangerDelta = 5,
                chronicle = entry(
                    "FAMILY_FEUD_RAID", 3,
                    "Riders of the $nameEn raid your stores; the feud is open.",
                    "أغار فرسان $nameAr على مخازنك؛ العداوة صارت علنية.",
                    "${nameZh}的骑手突袭你的库房，世仇公开化。"
                ),
                utility = utility,
                feudWithPlayer = true,
                scheduled = feudConsequence()
            )
            FamilyMoveKind.RECONCILE -> {
                val newStance = family.stanceToPlayer + 10
                val cooled = family.memories.map { memory ->
                    if (memory.valence < 0) {
                        memory.copy(
                            salience = (memory.salience - 10)
                                .coerceAtLeast(AiTuning.MEMORY_FORGET_SALIENCE)
                        )
                    } else {
                        memory
                    }
                }
                MoveOutcome(
                    family = family.copy(
                        stanceToPlayer = newStance,
                        cohesion = family.cohesion + 2,
                        honor = family.honor + 1,
                        reputation = family.reputation + 2,
                        memories = cooled
                    ),
                    memberMeterDelta = 4,
                    dangerDelta = -2,
                    chronicle = entry(
                        "FAMILY_RECONCILE", 2,
                        "Elders of the $nameEn sue for peace and bury old scores.",
                        "سعى شيوخ $nameAr إلى الصلح ودفنوا الحسابات القديمة.",
                        "${nameZh}的长辈求和，埋葬旧账。"
                    ),
                    utility = utility,
                    feudWithPlayer = if (newStance >= -20) false else null
                )
            }
            FamilyMoveKind.RAISE_HEIR -> {
                val headAlive = relById[family.headNpcId]?.isAlive == true
                // Virtual heir already took the seat: succession is
                // done and must not chronicle again every cooldown.
                val virtualHeaded = family.headNpcId.startsWith("heir:")
                val dispute = heirAdult && !headAlive && !virtualHeaded &&
                    (family.cohesion < 45 ||
                        (family.resources >= 75 && aliveMembers.size >= 2))
                when {
                    dispute -> MoveOutcome(
                        family = family.copy(
                            stanceToPlayer = family.stanceToPlayer - 3,
                            cohesion = family.cohesion - 4,
                            resources = family.resources - 4,
                            honor = family.honor - 2
                        ),
                        memberMeterDelta = -3,
                        dangerDelta = 1,
                        chronicle = entry(
                            "FAMILY_INHERITANCE_DISPUTE", 2,
                            "The $nameEn tears at itself over the inheritance; " +
                                "the heir's claim is contested.",
                            "تنازعت $nameAr على الميراث؛ حق الوارث موضع خلاف.",
                            "${nameZh}为遗产内斗，继承人的名分受到挑战。"
                        ),
                        utility = utility
                    )
                    heirAdult && !headAlive && !virtualHeaded -> {
                        // Materialize the grown heir as head: a known
                        // heir by npcId, a virtual heir by its stable
                        // heir:<familyId> id (also a member now).
                        val newHead = family.heirNpcId.ifBlank {
                            FamilyAiSupport.virtualHeirId(family.familyId)
                        }
                        MoveOutcome(
                        family = family.copy(
                            headNpcId = newHead,
                            memberIds = FamilyAiSupport.capMembers(
                                (family.memberIds + newHead).distinct(),
                                listOf(newHead)
                            ),
                            stanceToPlayer = family.stanceToPlayer + 2,
                            cohesion = family.cohesion + 4,
                            honor = family.honor + 3
                        ),
                        memberMeterDelta = 3,
                        chronicle = entry(
                            "FAMILY_SUCCESSION", 2,
                            "The heir of the $nameEn takes the head's seat at last.",
                            "جلس وارث $nameAr أخيرًا على مقعد الرئيس.",
                            "${nameZh}的继承人终于坐上家主之位。"
                        ),
                        utility = utility
                        )
                    }
                    heirPending -> MoveOutcome(
                        family = family.copy(
                            cohesion = family.cohesion + 3,
                            honor = family.honor + 1,
                            resources = family.resources - 2
                        ),
                        memberMeterDelta = 2,
                        utility = utility
                    )
                    !headAlive || (relById[family.headNpcId]?.age ?: 0) >= 55 -> {
                        // Name a virtual heir so the house has a future.
                        val heirName = if (family.heirName.isNotBlank()) {
                            family.heirName
                        } else {
                            FamilyAiSupport.virtualHeirName(
                                family.surname, family.familyId
                            )
                        }
                        val bornAge = if (family.heirBornAge >= 0) {
                            family.heirBornAge
                        } else {
                            age
                        }
                        MoveOutcome(
                            family = family.copy(
                                heirName = heirName,
                                heirBornAge = bornAge,
                                cohesion = family.cohesion + 2,
                                honor = family.honor + 1
                            ),
                            memberMeterDelta = 2,
                            chronicle = entry(
                                "FAMILY_HEIR_NAMED", 2,
                                "The $nameEn names $heirName its heir.",
                                "سمّت $nameAr $heirName وارثًا لها.",
                                "${nameZh}立${heirName}为继承人。"
                            ),
                            utility = utility,
                            // A named heir over a grave grudge is a
                            // scheduled promise, due at adulthood.
                            scheduled = drivingMemory
                                ?.takeIf {
                                    it.salience >= 40 && it.valence <= -30
                                }
                                ?.let { grave ->
                                    FamilyAiSupport.heirGrudgeConsequence(
                                        familyId = family.familyId,
                                        deedId = grave.deedId,
                                        createdAge = age,
                                        dueAge = maxOf(
                                            age + 1,
                                            bornAge +
                                                AiTuning.HEIR_MATURE_AGE
                                        )
                                    )
                                }
                        )
                    }
                    else -> MoveOutcome(
                        // Protect the members: close ranks.
                        family = family.copy(
                            cohesion = family.cohesion + 4,
                            honor = family.honor + 1
                        ),
                        memberMeterDelta = 3,
                        utility = utility
                    )
                }
            }
            FamilyMoveKind.LIE_LOW -> MoveOutcome(
                family = family.copy(
                    cohesion = family.cohesion + 2,
                    resources = family.resources + 2,
                    reputation = when {
                        family.reputation > 0 -> family.reputation - 1
                        family.reputation < 0 -> family.reputation + 1
                        else -> 0
                    }
                ),
                utility = utility
            )
        }
    }

    /** Hinted-intention gossip text for the salient move, trilingual. */
    private fun intentionPhrase(
        move: FamilyMoveKind,
        nameEn: String,
        nameAr: String,
        nameZh: String
    ): Triple<String, String, String> = when (move) {
        FamilyMoveKind.AVENGE_KIN -> Triple(
            "Word is the $nameEn means to avenge its kin, whatever it costs.",
            "يُقال إن $nameAr تنوي الثأر لقريبها مهما كان الثمن.",
            "风闻${nameZh}不惜代价也要为亲人报仇。"
        )
        FamilyMoveKind.FEUD_RAID -> Triple(
            "Word is the $nameEn is sharpening blades for the feud.",
            "يُقال إن $nameAr تشحذ سيوفها للعداوة القادمة.",
            "风闻${nameZh}正在为世仇磨刀。"
        )
        FamilyMoveKind.DEMAND_COMPENSATION -> Triple(
            "Word is the $nameEn is tallying what it is owed.",
            "يُقال إن $nameAr تحسب ما لها من حقوق.",
            "风闻${nameZh}正在清算欠账。"
        )
        FamilyMoveKind.OFFER_AID -> Triple(
            "Word is the $nameEn speaks of you as one of its own.",
            "يُقال إن $nameAr تتحدث عنك كواحد من أهلها.",
            "风闻${nameZh}把你当作自家人。"
        )
        FamilyMoveKind.SEEK_MARRIAGE_ALLIANCE -> Triple(
            "Word is the $nameEn is looking for a marriage alliance.",
            "يُقال إن $nameAr تبحث عن تحالف بالزواج.",
            "风闻${nameZh}正在物色联姻。"
        )
        FamilyMoveKind.RECONCILE -> Triple(
            "Word is the $nameEn is tired of the old feud.",
            "يُقال إن $nameAr سئمت العداوة القديمة.",
            "风闻${nameZh}已厌倦旧仇。"
        )
        FamilyMoveKind.RAISE_HEIR -> Triple(
            "Word is the $nameEn is raising its heir in earnest.",
            "يُقال إن $nameAr تربّي وارثها بجدّية.",
            "风闻${nameZh}正在用心培养继承人。"
        )
        FamilyMoveKind.EXPAND_TRADE -> Triple(
            "Word is the $nameEn is buying up trade routes.",
            "يُقال إن $nameAr تشتري طرق التجارة.",
            "风闻${nameZh}正在收购商路。"
        )
        FamilyMoveKind.LIE_LOW -> Triple(
            "Word is the $nameEn has gone quiet behind its gates.",
            "يُقال إن $nameAr لزمت الصمت خلف أبوابها.",
            "风闻${nameZh}闭门不出，蛰伏无声。"
        )
    }

    // ------------------------------------------------------------ deeds

    /**
     * A recorded deed lands on every family it touches. The target's
     * family feels it at full perspective strength, witness families
     * softened, the actor's family as pride or shame. Replaying the
     * same deed is a no-op per family (memory dedupe by deedId), so
     * stance can never be double-applied — including when the
     * sanitizer's tombstone transfer already carried the grudge to a
     * kin agent: the family copy is the carrier, inheritance dedupes
     * by the same deedId.
     *
     * MURDER / BETRAYAL against a target creates or updates
     * `family:<target>` with a diluted memory, an AVENGE_KIN goal and
     * a virtual heir who comes of age in 8–16 years; hostile family
     * moves stay gated until then. A salient rescue / help likewise
     * gives the rescued person's house a (full-strength) memory, so
     * their child can inherit the favor. SECRET deeds move nothing
     * here, mirroring [AiCoreEngine.writeDeedMemories].
     */
    fun onDeed(character: Character, deed: DeedRecord): Character {
        if (!character.isAlive || deed.id.isBlank() ||
            deed.visibility == ConsequenceLedgerEngine.VISIBILITY_SECRET
        ) {
            return character
        }
        val age = character.currentAge
        // Seed first: a deed on an old save (or before the first AI
        // tick) must land on real houses, not an empty roster.
        val seeded = ensureSeeded(character, SeededRNG(character.seed))
        val ai = seeded.expansion.ai
        val relById = seeded.relationships
            .filter { it.npcId.isNotBlank() }
            .distinctBy { it.npcId }
            .associateBy { it.npcId }
        var families = ai.families
            .filter { it.familyId.isNotBlank() }
            .distinctBy { it.familyId }
            .sortedBy { it.familyId }
        var kinLinks = ai.kinLinks
        var scheduled = ai.scheduled
        val chronicleEntries = mutableListOf<ChronicleEntry>()

        fun familyOfNpc(npcId: String): FamilyAgentState? {
            if (npcId.isBlank() || npcId == "player") return null
            // A spouse belongs to two houses; the natal house is the
            // one that reacts to deeds against them.
            return families
                .sortedWith(
                    compareBy<FamilyAgentState> {
                        it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
                    }.thenBy { it.familyId }
                )
                .firstOrNull { family ->
                    npcId == family.headNpcId || npcId == family.heirNpcId ||
                        npcId in family.memberIds
                }
        }

        /**
         * A deed target/actor that IS a family (decoded from a
         * family: subject, or the familyId itself) touches that
         * house directly — never a fake NPC house for it. Law/market
         * prefixed ids are not people and touch no family.
         */
        fun familyDirect(id: String): FamilyAgentState? {
            if (id.isBlank() || id == "player") return null
            if (id.startsWith("law:") || id.startsWith("market:")) {
                return null
            }
            return families.firstOrNull { it.familyId == id }
                ?: families.firstOrNull {
                    it.familyId == id.removePrefix("family:")
                }
        }

        // Create the target's house when the deed demands a carrier.
        val targetId = deed.targetId
        val graveAgainstTarget = deed.kind == DeedKind.MURDER ||
            deed.kind == DeedKind.BETRAYAL
        val salientFavor = deed.kind in setOf(
            DeedKind.RESCUE, DeedKind.HELP, DeedKind.GENEROSITY,
            DeedKind.MERCY
        ) && deed.severity >= 40
        if (targetId.isNotBlank() && targetId != "player" &&
            familyDirect(targetId) == null &&
            !targetId.startsWith("law:") &&
            !targetId.startsWith("market:") &&
            familyOfNpc(targetId) == null &&
            (graveAgainstTarget || salientFavor)
        ) {
            val targetRel = relById[targetId]
            if (graveAgainstTarget || targetRel?.isAlive == true) {
                val familyId = FamilyAiSupport.familyIdFor(targetId)
                val created = FamilyAiSupport.newFamily(
                    character = character,
                    familyId = familyId,
                    headRel = targetRel,
                    memberIds = listOf(targetId),
                    stance = ((targetRel?.meter ?: 0) * 3 / 4).coerceIn(
                        AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                    ),
                    surname = FamilyAiSupport.surnameOf(
                        targetRel?.name ?: targetId
                    ),
                    // No rng in this signature: the character's own seed
                    // keeps the fork stream name (and doctrine) stable.
                    rng = SeededRNG(character.seed)
                ).copy(headNpcId = targetId)
                families = if (graveAgainstTarget) {
                    // A blood debt outranks a quiet house at the cap.
                    val beforeIds = families.map { it.familyId }.toSet()
                    val admitted = FamilyAiSupport.admitFamily(
                        families, created,
                        protectIds = setOf(FamilyAiSupport.PLAYER_FAMILY_ID)
                    )
                    val evictedIds = beforeIds -
                        admitted.map { it.familyId }.toSet()
                    for (evictedId in evictedIds.sorted()) {
                        families.firstOrNull { it.familyId == evictedId }
                            ?.let { gone ->
                                chronicleEntries +=
                                    FamilyAiSupport.evictionTombstone(
                                        age, gone
                                    )
                            }
                    }
                    FamilyAiSupport.cleanReciprocal(admitted, evictedIds)
                } else if (families.size < AiTuning.MAX_FAMILIES) {
                    (families + created).sortedBy { it.familyId }
                } else {
                    families
                }
                if (families.none { it.familyId == familyId }) {
                    // Every slot is protected: the grudge leaves a
                    // tombstone line instead of vanishing silently.
                    chronicleEntries += ChronicleEntry(
                        age = age,
                        kind = "FAMILY_GRUDGE_TOMBSTONE",
                        actorId = familyId,
                        deedId = deed.id,
                        textEn = "Kin of ${targetRel?.name ?: targetId} carry " +
                            "the grudge off-stage; no house remained to hold it.",
                        textAr = "يحمل أقارب ${targetRel?.name ?: targetId} " +
                            "الضغينة بعيدًا عن الأنظار؛ لم تبقَ عائلة تحملها.",
                        textZh = "${targetRel?.name ?: targetId}的亲人在暗处记着这笔仇，" +
                            "再无家族承继。",
                        importance = 2
                    )
                }
            }
        }

        // Which families the deed touches, strongest role wins.
        // role: 3 = target kin, 2 = actor kin, 1 = witness kin.
        val touched = LinkedHashMap<String, Int>()
        fun touch(family: FamilyAgentState?, role: Int) {
            if (family == null) return
            val prior = touched[family.familyId] ?: 0
            if (role > prior) touched[family.familyId] = role
        }
        touch(familyDirect(targetId) ?: familyOfNpc(targetId), 3)
        if (deed.actorId != "player") {
            touch(familyDirect(deed.actorId) ?: familyOfNpc(deed.actorId), 2)
        }
        for (witnessId in deed.witnessIds.sorted()) {
            touch(familyDirect(witnessId) ?: familyOfNpc(witnessId), 1)
        }
        // The player's own house hears deeds done to / by its kin even
        // when the kin member is the target above; familyOfNpc already
        // covers that through membership.

        val updatedById = families.associateBy { it.familyId }.toMutableMap()
        for ((familyId, role) in touched.entries.sortedBy { it.key }) {
            val family = updatedById[familyId] ?: continue
            if (family.memories.any { it.deedId == deed.id }) {
                continue // already carried: no double stance, no double heir
            }
            val isTargetFamily = role == 3
            val perspectiveValence = when (role) {
                3 -> targetPerspectiveValence(deed)
                2 -> deed.valence / 2
                else -> {
                    val witnessMeter = deed.witnessIds
                        .firstOrNull { witnessId ->
                            familyOfNpc(witnessId)?.familyId == familyId
                        }
                        ?.let { relById[it]?.meter } ?: 0
                    (deed.valence * 3 / 4 + witnessMeter / 4).coerceIn(
                        AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                    )
                }
            }
            val fullMemory = AgentMemory(
                deedId = deed.id,
                kind = deed.kind,
                valence = perspectiveValence,
                salience = when (role) {
                    3 -> deed.severity.coerceIn(10, 95)
                    2 -> (deed.severity * 3 / 5).coerceIn(10, 95)
                    else -> (deed.severity * 7 / 10).coerceIn(10, 95)
                },
                age = deed.age,
                subjectId = deed.actorId
            )
            // The victim's house carries the diluted copy: the heir
            // who will act on it was a child when it happened.
            val storedMemory = if (isTargetFamily && graveAgainstTarget) {
                FamilyAiSupport.diluted(fullMemory, alreadyDiluted = false)
            } else {
                fullMemory
            }
            val stanceFactor = when (role) {
                3 -> 0.35
                2 -> 0.10
                else -> 0.15
            }
            val stanceDelta = (perspectiveValence *
                deed.severity.coerceIn(0, 100) / 100.0 * stanceFactor)
                .toInt()
                .coerceIn(if (role == 3) -30 else -12, if (role == 3) 30 else 12)
            var updated = family.copy(
                stanceToPlayer = (family.stanceToPlayer + stanceDelta)
                    .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                memories = FamilyAiSupport.pruneMemories(
                    family.memories + storedMemory
                ),
                reputation = if (role == 2) {
                    (family.reputation + deed.valence / 10)
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
                } else {
                    family.reputation
                },
                dormantYears = 0
            )

            if (isTargetFamily && graveAgainstTarget &&
                targetId.isNotBlank() && targetId != "player"
            ) {
                updated = updated.copy(
                    goals = FamilyAiSupport.mergeGoals(
                        updated.goals,
                        listOf(AgentGoal(
                            kind = AgentGoalKind.AVENGE_KIN,
                            targetId = deed.actorId.ifBlank { "player" },
                            createdAge = age
                        ))
                    )
                )
                val heirKnownAlive = updated.heirNpcId.isNotBlank() &&
                    relById[updated.heirNpcId]?.isAlive == true
                val heirAlreadyPending =
                    FamilyAiSupport.heirPending(updated, character)
                if (!heirKnownAlive && !heirAlreadyPending &&
                    !FamilyAiSupport.heirAdult(updated, character)
                ) {
                    // Virtual heir: a child of the house, adult in
                    // 8–16 years (deterministic from the deed id).
                    val childAge = FamilyAiSupport.stableHash(
                        "${deed.id}|$targetId"
                    ) % 9
                    val heirName = FamilyAiSupport.virtualHeirName(
                        updated.surname.ifBlank {
                            FamilyAiSupport.surnameOf(
                                relById[targetId]?.name ?: targetId
                            )
                        },
                        targetId
                    )
                    updated = updated.copy(
                        heirName = heirName,
                        heirBornAge = age - childAge,
                        cohesion = (updated.cohesion + 2)
                            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                    )
                    // Stable virtual-heir id from the FAMILY id;
                    // reuse a legacy heir link for this house rather
                    // than stacking a second promise.
                    val existingHeirLink = kinLinks.firstOrNull {
                        it.familyId == familyId &&
                            it.npcId.startsWith("heir:") &&
                            it.maturedAge < 0
                    }
                    kinLinks = FamilyAiSupport.admitKinLink(
                        kinLinks,
                        KinLink(
                            npcId = existingHeirLink?.npcId
                                ?: FamilyAiSupport.virtualHeirId(familyId),
                            familyId = familyId,
                            parentNpcIds = listOf(targetId),
                            inheritedDeedIds = listOf(deed.id)
                        )
                    )
                    // The promise is scheduled now, due when the heir
                    // comes of age (ledger admission dedupes/merges).
                    val proposal = FamilyAiSupport.heirGrudgeConsequence(
                        familyId = familyId,
                        deedId = deed.id,
                        createdAge = age,
                        dueAge = maxOf(
                            age + 1,
                            updated.heirBornAge + AiTuning.HEIR_MATURE_AGE
                        )
                    )
                    val (keptScheduled, _, refusedScheduled) =
                        ConsequenceLedgerEngine.admitScheduled(
                            scheduled, listOf(proposal)
                        )
                    scheduled = keptScheduled
                    if (refusedScheduled.isNotEmpty() &&
                        scheduled.none {
                            !it.fired &&
                                it.kind ==
                                ConsequenceLedgerEngine
                                    .CONSEQUENCE_HEIR_GRUDGE &&
                                it.actorId == proposal.actorId
                        }
                    ) {
                        chronicleEntries += ChronicleEntry(
                            age = age,
                            kind = "CONSEQUENCE_MERGED",
                            actorId = proposal.actorId,
                            deedId = deed.id,
                            textEn = "Old obligations crowded out the " +
                                "heir's reckoning; it folded into what " +
                                "was already owed.",
                            textAr = "ازدحمت الالتزامات القديمة فطُويت " +
                                "محاسبة الوارث فيما كان مستحقًا أصلًا.",
                            textZh = "旧债未清，继承人的清算并入了原有的账目。",
                            importance = 1
                        )
                    }
                    val (nameEn, nameAr, nameZh) =
                        FamilyAiSupport.displayName(updated, character)
                    chronicleEntries += ChronicleEntry(
                        age = age,
                        kind = "FAMILY_HEIR_RAISED",
                        actorId = familyId,
                        deedId = deed.id,
                        textEn = "The $nameEn raises $heirName in the shadow " +
                            "of the deed; the house does not forget.",
                        textAr = "تربّي $nameAr $heirName في ظل ما حدث؛ " +
                            "العائلة لا تنسى.",
                        textZh = "${nameZh}在旧事的阴影下抚养${heirName}，家族不会忘记。",
                        importance = 2
                    )
                }
                if (updated.stanceToPlayer <= -40) {
                    updated = updated.copy(
                        feudFamilyIds = (updated.feudFamilyIds +
                            FamilyAiSupport.PLAYER_FAMILY_ID)
                            .distinct().sorted(),
                        alliedFamilyIds = updated.alliedFamilyIds -
                            FamilyAiSupport.PLAYER_FAMILY_ID
                    )
                }
            }
            updatedById[familyId] = updated
        }

        val sortedFamilies = updatedById.values.sortedBy { it.familyId }
        val sortedLinks = kinLinks.sortedBy { it.npcId }
        if (sortedFamilies == ai.families && sortedLinks == ai.kinLinks &&
            scheduled == ai.scheduled && chronicleEntries.isEmpty()
        ) {
            return seeded
        }
        var chronicle = ai.chronicle
        for (entry in chronicleEntries) {
            chronicle = ChronicleEngine.appendEntry(chronicle, entry)
        }
        return seeded.copy(
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    families = sortedFamilies,
                    kinLinks = sortedLinks,
                    chronicle = chronicle,
                    scheduled = scheduled
                )
            )
        )
    }

    /**
     * How the target's family judges the deed, signed from their side:
     * harm to kin is negative however the world applauds it (a duel
     * won against their son is still their son bleeding).
     */
    private fun targetPerspectiveValence(deed: DeedRecord): Int {
        val magnitude = maxOf(abs(deed.valence), deed.severity)
            .coerceIn(0, 100)
        return when (deed.kind) {
            DeedKind.RESCUE, DeedKind.MERCY, DeedKind.GENEROSITY,
            DeedKind.HELP, DeedKind.TEACHING, DeedKind.OATH_KEPT ->
                magnitude
            DeedKind.BETRAYAL, DeedKind.THEFT, DeedKind.MURDER,
            DeedKind.HUMILIATION, DeedKind.CRIME, DeedKind.HARM,
            DeedKind.OATH_BROKEN, DeedKind.DUEL_WIN ->
                -magnitude
            DeedKind.DUEL_LOSS -> magnitude / 2
            DeedKind.SECT_SERVICE, DeedKind.SECT_DEFIANCE,
            DeedKind.NEUTRAL -> deed.valence / 2
        }.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
    }

    /** The family claiming [npcId] as member, head, or heir, if any. */
    fun familyOf(character: Character, npcId: String): FamilyAgentState? {
        if (npcId.isBlank()) return null
        val families = character.expansion.ai.families.sortedBy { it.familyId }
        return families.firstOrNull { it.familyId == npcId }
            ?: families.firstOrNull { family ->
                npcId == family.headNpcId || npcId == family.heirNpcId ||
                    npcId in family.memberIds
            }
    }
}

/**
 * Shared family-AI helpers for [FamilyAgentEngine] and
 * [MarriageAndHeirEngine]: ids, doctrine seeding, memory pruning /
 * dilution, roster admission under the caps. Internal to core:engine;
 * persisted math is Int-only and every list comes out sorted.
 */
internal object FamilyAiSupport {

    const val PLAYER_FAMILY_ID = "family:player"

    /** Chronicle kind marking an evicted/retired house (anti-reseed). */
    const val EVICTION_TOMBSTONE_KIND = "FAMILY_EVICTED"

    fun familyIdFor(npcId: String): String = "family:$npcId"

    /** Stable virtual-heir id derived from the family id alone, so
     *  every path (deed, discovery, succession) names the same heir. */
    fun virtualHeirId(familyId: String): String = "heir:$familyId"

    /** Tombstone line for a house leaving the roster. */
    fun evictionTombstone(
        age: Int,
        family: FamilyAgentState
    ): ChronicleEntry = ChronicleEntry(
        age = age,
        kind = EVICTION_TOMBSTONE_KIND,
        actorId = family.familyId,
        textEn = "The ${family.surname.ifBlank { family.familyId }} " +
            "house fades from the stage; its name is kept on the tablet.",
        textAr = "توارى بيت ${family.surname.ifBlank { family.familyId }} " +
            "عن الأنظار؛ وبقي اسمه على اللوح.",
        textZh = "${family.surname.ifBlank { family.familyId }}家淡出舞台，名留牌位。",
        importance = 2
    )

    /** Removes [removedIds] from every alliance/feud list. */
    fun cleanReciprocal(
        families: List<FamilyAgentState>,
        removedIds: Set<String>
    ): List<FamilyAgentState> {
        if (removedIds.isEmpty()) return families.sortedBy { it.familyId }
        return families.map { family ->
            if (family.alliedFamilyIds.none { it in removedIds } &&
                family.feudFamilyIds.none { it in removedIds }
            ) {
                family
            } else {
                family.copy(
                    alliedFamilyIds = family.alliedFamilyIds - removedIds,
                    feudFamilyIds = family.feudFamilyIds - removedIds
                )
            }
        }.sortedBy { it.familyId }
    }

    /** HEIR_GRUDGE proposal due at the heir's adulthood. */
    fun heirGrudgeConsequence(
        familyId: String,
        deedId: String,
        createdAge: Int,
        dueAge: Int
    ): ScheduledConsequence = ScheduledConsequence(
        id = "cons_heir_grudge_" +
            familyId.replace(Regex("[^A-Za-z0-9_-]"), "_") +
            "_$createdAge",
        deedId = deedId,
        kind = ConsequenceLedgerEngine.CONSEQUENCE_HEIR_GRUDGE,
        actorId = "family:$familyId",
        dueAge = dueAge.coerceAtLeast(createdAge + 1),
        createdAge = createdAge
    )

    /** Surname: first name token; a CJK name's surname is one character. */
    fun surnameOf(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return ""
        val token = trimmed.split(Regex("\\s+")).first()
        val first = token.firstOrNull() ?: return ""
        return if (first in '一'..'鿿' && token.length > 1) {
            token.take(1)
        } else {
            token.take(80)
        }
    }

    /** Trilingual display name: "Lin family" / "عائلة Lin" / "Lin家". */
    fun displayName(
        family: FamilyAgentState,
        character: Character
    ): Triple<String, String, String> {
        val surname = family.surname.ifBlank {
            val headName = character.relationships
                .firstOrNull { it.npcId == family.headNpcId }?.name ?: ""
            surnameOf(headName).ifBlank {
                family.familyId.removePrefix("family:")
            }
        }
        return Triple("$surname family", "عائلة $surname", "${surname}家")
    }

    fun axis(doctrine: Map<String, Int>, axis: PersonalityAxis): Int =
        (doctrine[axis.name] ?: AiTuning.NEUTRAL_AXIS)
            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)

    /**
     * Household doctrine: the head agent's personality when it exists,
     * otherwise relationship-type base values plus ±8 jitter from the
     * `ai-family-seed-<familyId>` fork stream.
     */
    fun doctrineFor(
        character: Character,
        headRel: NpcRelationship?,
        familyId: String,
        rng: SeededRNG
    ): Map<String, Int> {
        val headAgent = headRel?.let { head ->
            character.expansion.ai.npcAgents
                .firstOrNull { it.npcId == head.npcId }
        }
        if (headAgent != null && headAgent.personality.isNotEmpty()) {
            return PersonalityAxis.entries.associate { axis ->
                axis.name to (headAgent.personality[axis.name]
                    ?: AiTuning.NEUTRAL_AXIS)
                    .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
            }.toSortedMap()
        }
        val axes = PersonalityAxis.entries
            .associateWith { AiTuning.NEUTRAL_AXIS }
            .toMutableMap()
        fun shift(axis: PersonalityAxis, delta: Int) {
            axes[axis] = (axes[axis] ?: AiTuning.NEUTRAL_AXIS) + delta
        }
        when (headRel?.type) {
            RelationshipType.ENEMY -> {
                shift(PersonalityAxis.VENGEANCE, 20)
                shift(PersonalityAxis.PRIDE, 10)
                shift(PersonalityAxis.COMPASSION, -10)
            }
            RelationshipType.RIVAL -> {
                shift(PersonalityAxis.PRIDE, 15)
                shift(PersonalityAxis.AMBITION, 12)
            }
            RelationshipType.MASTER -> {
                shift(PersonalityAxis.LOYALTY, 12)
                shift(PersonalityAxis.COMPASSION, 8)
                shift(PersonalityAxis.PRIDE, 6)
            }
            RelationshipType.SPOUSE -> {
                shift(PersonalityAxis.LOYALTY, 15)
                shift(PersonalityAxis.COMPASSION, 8)
            }
            RelationshipType.PARENT -> {
                shift(PersonalityAxis.COMPASSION, 12)
                shift(PersonalityAxis.LOYALTY, 12)
            }
            RelationshipType.CHILD, RelationshipType.SIBLING -> {
                shift(PersonalityAxis.LOYALTY, 10)
            }
            else -> Unit
        }
        if (headRel != null) {
            shift(PersonalityAxis.LOYALTY, headRel.meter / 5)
            shift(PersonalityAxis.VENGEANCE, -headRel.meter / 5)
        }
        val jitter = rng.fork("ai-family-seed-$familyId")
        return PersonalityAxis.entries.associate { axis ->
            axis.name to ((axes[axis] ?: AiTuning.NEUTRAL_AXIS) +
                jitter.nextInt(-8..8))
                .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
        }.toSortedMap()
    }

    /** Fills missing doctrine axes; stored values always win. */
    fun fillDoctrine(
        existing: Map<String, Int>,
        character: Character,
        headRel: NpcRelationship?,
        familyId: String,
        rng: SeededRNG
    ): Map<String, Int> {
        val complete = PersonalityAxis.entries.all { it.name in existing }
        if (complete) {
            return existing.entries
                .filter { (key, _) ->
                    PersonalityAxis.entries.any { it.name == key }
                }
                .associate { (key, value) ->
                    key to value.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                }
                .toSortedMap()
        }
        val seeded = doctrineFor(character, headRel, familyId, rng)
        return PersonalityAxis.entries.associate { axis ->
            axis.name to (existing[axis.name] ?: seeded.getValue(axis.name))
                .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
        }.toSortedMap()
    }

    /** A freshly seeded house with deterministic stats and goals. */
    fun newFamily(
        character: Character,
        familyId: String,
        headRel: NpcRelationship?,
        memberIds: List<String>,
        stance: Int,
        surname: String,
        rng: SeededRNG
    ): FamilyAgentState {
        val doctrine = doctrineFor(character, headRel, familyId, rng)
        val statsRng = rng.fork("ai-family-seed-$familyId-stats")
        val realmBonus = (headRel?.cultivationRealm?.order ?: 1) * 2
        val clampedStance = stance.coerceIn(
            AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
        )
        val goals = mutableListOf<AgentGoal>()
        when {
            clampedStance <= -40 -> goals += AgentGoal(
                kind = AgentGoalKind.AVENGE_KIN,
                targetId = "player",
                createdAge = character.currentAge
            )
            clampedStance >= 40 -> goals += AgentGoal(
                kind = AgentGoalKind.PROTECT_PLAYER,
                targetId = "player",
                createdAge = character.currentAge
            )
        }
        if (axis(doctrine, PersonalityAxis.GREED) >= 65) {
            goals += AgentGoal(
                kind = AgentGoalKind.AMASS_WEALTH,
                createdAge = character.currentAge
            )
        } else if (axis(doctrine, PersonalityAxis.AMBITION) >= 65) {
            goals += AgentGoal(
                kind = AgentGoalKind.COURT_ALLY,
                targetId = "player",
                createdAge = character.currentAge
            )
        }
        if (goals.isEmpty()) {
            goals += AgentGoal(
                kind = AgentGoalKind.CULTIVATE,
                createdAge = character.currentAge
            )
        }
        return FamilyAgentState(
            familyId = familyId,
            headNpcId = headRel?.npcId ?: "",
            surname = surname.take(80),
            regionId = character.location.region.canonical().name,
            sectId = headRel?.sectId ?: "",
            memberIds = capMembers(memberIds, listOf(headRel?.npcId ?: "")),
            doctrine = doctrine,
            stanceToPlayer = clampedStance,
            honor = (40 + statsRng.nextInt(0..30) + realmBonus)
                .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX),
            resources = (35 + statsRng.nextInt(0..35) + realmBonus)
                .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX),
            cohesion = (45 + statsRng.nextInt(0..30))
                .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX),
            reputation = clampedStance / 3,
            goals = goals.take(AiTuning.MAX_GOALS_PER_AGENT),
            foundedAge = character.currentAge
        )
    }

    /** Member list capped, priority ids (head / heir) always kept, sorted. */
    fun capMembers(ids: List<String>, priorityIds: List<String>): List<String> {
        val distinct = ids.filter { it.isNotBlank() }.distinct()
        if (distinct.size <= AiTuning.MAX_FAMILY_MEMBERS) return distinct.sorted()
        val priority = priorityIds.filter { it in distinct }
        val rest = (distinct - priority.toSet()).sorted()
        return (priority + rest.take(
            AiTuning.MAX_FAMILY_MEMBERS - priority.size
        )).sorted()
    }

    /** Roster importance for cap eviction: stance, memory, substance. */
    fun importance(family: FamilyAgentState): Int =
        abs(family.stanceToPlayer) +
            family.memories.sumOf { it.salience } / 2 +
            (family.resources + family.honor + family.cohesion) / 3 +
            if (family.feudFamilyIds.isNotEmpty()) 40 else 0 +
            if (family.alliedFamilyIds.isNotEmpty()) 30 else 0

    /**
     * Admits [family] under the family cap, evicting the least
     * important unprotected house when full. Returns the roster
     * sorted by familyId; the new house is absent only when every
     * slot is protected.
     */
    fun admitFamily(
        families: List<FamilyAgentState>,
        family: FamilyAgentState,
        protectIds: Set<String> = emptySet()
    ): List<FamilyAgentState> {
        val existing = families
            .filter { it.familyId.isNotBlank() }
            .distinctBy { it.familyId }
        if (existing.any { it.familyId == family.familyId }) {
            return existing.map {
                if (it.familyId == family.familyId) family else it
            }.sortedBy { it.familyId }
        }
        if (existing.size < AiTuning.MAX_FAMILIES) {
            return (existing + family).sortedBy { it.familyId }
        }
        val evictable = existing.filter {
            it.familyId != PLAYER_FAMILY_ID && it.familyId !in protectIds
        }
        if (evictable.isEmpty()) return existing.sortedBy { it.familyId }
        // Quiet houses go first; feud / alliance houses are sticky.
        val victim = evictable.sortedWith(
            compareBy<FamilyAgentState> {
                it.feudFamilyIds.isNotEmpty() ||
                    it.alliedFamilyIds.isNotEmpty() ||
                    it.memories.any { memory ->
                        memory.salience >= 40 && memory.valence <= -30
                    } ||
                    (it.heirName.isNotBlank() && it.heirBornAge >= 0)
            }.thenBy { importance(it) }
                .thenByDescending { it.familyId }
        ).first()
        return (existing - victim + family).sortedBy { it.familyId }
    }

    /**
     * Admits or merges a kin link under the cap. Merging unions
     * parents / inherited deeds and keeps the earliest maturation
     * stamp; a new link at the cap evicts the oldest matured link,
     * then a link carrying no inheritance.
     */
    fun admitKinLink(links: List<KinLink>, link: KinLink): List<KinLink> {
        if (link.npcId.isBlank()) return links.sortedBy { it.npcId }
        val existing = links
            .filter { it.npcId.isNotBlank() }
            .distinctBy { it.npcId }
        val prior = existing.firstOrNull { it.npcId == link.npcId }
        if (prior != null) {
            val merged = prior.copy(
                familyId = prior.familyId.ifBlank { link.familyId },
                parentNpcIds = (prior.parentNpcIds + link.parentNpcIds)
                    .filter { it.isNotBlank() && it != link.npcId }
                    .distinct().sorted().take(4),
                inheritedDeedIds = (prior.inheritedDeedIds +
                    link.inheritedDeedIds)
                    .filter { it.isNotBlank() }
                    .distinct().sorted().take(12),
                maturedAge = when {
                    prior.maturedAge >= 0 && link.maturedAge >= 0 ->
                        minOf(prior.maturedAge, link.maturedAge)
                    prior.maturedAge >= 0 -> prior.maturedAge
                    else -> link.maturedAge
                }
            )
            return existing.map {
                if (it.npcId == link.npcId) merged else it
            }.sortedBy { it.npcId }
        }
        if (existing.size < AiTuning.MAX_KIN_LINKS) {
            return (existing + link).sortedBy { it.npcId }
        }
        val victim = existing.sortedWith(
            compareByDescending<KinLink> { it.maturedAge >= 0 }
                .thenBy { if (it.maturedAge >= 0) it.maturedAge else Int.MAX_VALUE }
                .thenBy { it.inheritedDeedIds.size }
                .thenByDescending { it.npcId }
        ).first()
        return (existing - victim + link).sortedBy { it.npcId }
    }

    /**
     * Merges goals deduped by kind+target, capped. With
     * [protectAdditions] (inheritance delivery) the new goals are
     * seated first and the oldest unprotected goals yield — an
     * inherited AVENGE_KIN/REPAY_DEBT is never silently capped away.
     */
    fun mergeGoals(
        existing: List<AgentGoal>,
        additions: List<AgentGoal>,
        protectAdditions: Boolean = false
    ): List<AgentGoal> {
        val merged = existing.toMutableList()
        for (goal in additions) {
            if (merged.none { it.kind == goal.kind && it.targetId == goal.targetId }) {
                merged += goal
            }
        }
        if (merged.size <= AiTuning.MAX_GOALS_PER_AGENT) return merged
        if (!protectAdditions) {
            return merged.take(AiTuning.MAX_GOALS_PER_AGENT)
        }
        val protectedKeys = additions
            .map { it.kind to it.targetId }.toSet()
        val protectedGoals = merged.filter {
            (it.kind to it.targetId) in protectedKeys
        }
        val rest = merged.filterNot {
            (it.kind to it.targetId) in protectedKeys
        }.sortedWith(
            compareByDescending<AgentGoal> { it.createdAge }
                .thenBy { it.kind.name }.thenBy { it.targetId }
        )
        return (protectedGoals + rest)
            .take(AiTuning.MAX_GOALS_PER_AGENT)
    }

    /**
     * Memory list hygiene: dedupe by deedId keeping the strongest
     * copy (so a tombstone-transferred grudge and the family copy
     * never stack), prune to [cap] by salience, store chronological.
     */
    fun pruneMemories(
        memories: List<AgentMemory>,
        cap: Int = AiTuning.MAX_FAMILY_MEMORIES,
        protectDeedIds: Set<String> = emptySet()
    ): List<AgentMemory> {
        val byDeed = LinkedHashMap<String, AgentMemory>()
        val anonymous = mutableListOf<AgentMemory>()
        for (memory in memories) {
            val cleaned = memory.copy(
                valence = memory.valence.coerceIn(
                    AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                ),
                salience = memory.salience.coerceIn(
                    AiTuning.STAT_MIN, AiTuning.STAT_MAX
                )
            )
            if (cleaned.deedId.isBlank()) {
                anonymous += cleaned
            } else {
                val prior = byDeed[cleaned.deedId]
                if (prior == null ||
                    abs(cleaned.valence) * cleaned.salience >
                    abs(prior.valence) * prior.salience
                ) {
                    byDeed[cleaned.deedId] = cleaned
                }
            }
        }
        val all = byDeed.values + anonymous
        val kept = if (all.size <= cap) {
            all
        } else {
            // Protected (just-inherited) memories seat first; the
            // weakest unprotected memories yield.
            all.sortedWith(
                compareByDescending<AgentMemory> {
                    it.deedId.isNotBlank() && it.deedId in protectDeedIds
                }.thenByDescending { it.salience }
                    .thenByDescending { abs(it.valence) }
                    .thenByDescending { it.age }
                    .thenBy { it.deedId }
            ).take(cap)
        }
        return kept.sortedWith(compareBy({ it.age }, { it.deedId }))
    }

    /**
     * One year of family forgetting, grave memories slow (Phase 1
     * rates). A blood debt (MURDER / BETRAYAL) always decays at the
     * grave rate: the diluted carrier copy's valence is capped at 70,
     * so the valence-only grave test would let it fade before the
     * heir it was promised to comes of age.
     */
    fun decayMemories(memories: List<AgentMemory>): List<AgentMemory> {
        val decayed = memories.mapNotNull { memory ->
            val grave = abs(memory.valence) >= AiTuning.MEMORY_GRAVE_SEVERITY ||
                memory.kind == DeedKind.MURDER ||
                memory.kind == DeedKind.BETRAYAL
            val salience = memory.salience - if (grave) {
                AiTuning.MEMORY_GRAVE_DECAY_PER_YEAR
            } else {
                AiTuning.MEMORY_SALIENCE_DECAY_PER_YEAR
            }
            if (salience < AiTuning.MEMORY_FORGET_SALIENCE) {
                return@mapNotNull null
            }
            val cooling = if (grave) 1 else AiTuning.MEMORY_VALENCE_DECAY_PER_YEAR
            val valence = when {
                memory.valence > 0 -> (memory.valence - cooling).coerceAtLeast(0)
                memory.valence < 0 -> (memory.valence + cooling).coerceAtMost(0)
                else -> 0
            }
            memory.copy(valence = valence, salience = salience)
        }
        return pruneMemories(decayed)
    }

    /**
     * Inheritance dilution: valence x0.7 capped at ±70, salience
     * x0.55 (AiTuning permille, Int math). A memory the victim's
     * family already carries diluted ([alreadyDiluted]) is passed
     * through with only the cap applied — never diluted twice.
     */
    fun diluted(memory: AgentMemory, alreadyDiluted: Boolean): AgentMemory {
        val cap = AiTuning.INHERITANCE_VALENCE_CAP
        if (alreadyDiluted) {
            return memory.copy(
                valence = memory.valence.coerceIn(-cap, cap),
                salience = memory.salience.coerceIn(
                    AiTuning.STAT_MIN, AiTuning.STAT_MAX
                )
            )
        }
        val valence = (memory.valence *
            AiTuning.INHERITANCE_VALENCE_PERMILLE / 1000)
            .coerceIn(-cap, cap)
        val salience = (memory.salience *
            AiTuning.INHERITANCE_SALIENCE_PERMILLE / 1000)
            .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
        return memory.copy(valence = valence, salience = salience)
    }

    /** Living member ids (head / heir included even if unlisted). */
    fun aliveMemberIds(
        family: FamilyAgentState,
        relById: Map<String, NpcRelationship>
    ): List<String> =
        (family.memberIds + family.headNpcId + family.heirNpcId)
            .filter { it.isNotBlank() }
            .distinct()
            .filter { relById[it]?.isAlive == true }
            .sorted()

    /** Heir is grown: known heir aged 16+, or virtual heir's year came. */
    fun heirAdult(family: FamilyAgentState, character: Character): Boolean {
        val known = character.relationships
            .firstOrNull { it.npcId == family.heirNpcId && it.isAlive }
        if (known != null) return known.age >= AiTuning.HEIR_MATURE_AGE
        return family.heirBornAge >= 0 &&
            character.currentAge - family.heirBornAge >= AiTuning.HEIR_MATURE_AGE
    }

    /** Heir exists but is not yet grown (the promise is still pending). */
    fun heirPending(family: FamilyAgentState, character: Character): Boolean {
        if (heirAdult(family, character)) return false
        if (family.heirBornAge >= 0) return true
        if (family.heirName.isNotBlank()) return true
        val known = character.relationships
            .firstOrNull { it.npcId == family.heirNpcId }
        return known != null && known.isAlive &&
            known.age < AiTuning.HEIR_MATURE_AGE
    }

    /** Deterministic non-negative hash for names / child ages. */
    fun stableHash(text: String): Int {
        var hash = -3750763034362895579L
        for (ch in text) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L
        }
        return (hash and Int.MAX_VALUE.toLong()).toInt()
    }

    private val HEIR_GIVEN_NAMES = listOf(
        "Xuan", "Xue", "Feng", "Mei", "Hao", "Yao", "Yan", "Qing",
        "Ruo", "Jing", "An", "Lan"
    )

    /** Virtual heir name: house surname + deterministic given name. */
    fun virtualHeirName(surname: String, seedText: String): String {
        val given = HEIR_GIVEN_NAMES[
            stableHash(seedText) % HEIR_GIVEN_NAMES.size
        ]
        return if (surname.isBlank()) given else "$surname $given"
    }
}
