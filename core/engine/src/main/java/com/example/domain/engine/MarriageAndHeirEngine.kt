package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentGoalKind
import com.example.data.model.AgentMemory
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.FamilyAgentState
import com.example.data.model.KinLink
import com.example.data.model.NpcAgentState
import com.example.data.model.PersonalityAxis
import com.example.data.model.RelationshipType
import kotlin.math.abs

/**
 * Marriage, children, and heir maturation (Phase 2).
 *
 * Ids are relationship npcIds (String), matching RelationshipEngine:
 * its tryHaveChild returns Pair<Character, NpcRelationship?> and the
 * child is identified by NpcRelationship.npcId ("child_<n>"); a spouse
 * is the SPOUSE relationship's npcId. Callers pass those ids here after
 * RelationshipEngine has applied the marriage / birth itself — this
 * engine only maintains the AI layer (family alliance stance, KinLink
 * creation, inherited memories at maturation).
 *
 * Marriage into a house creates (or finds) the spouse's natal family,
 * raises its stance by +35 with a floor of 0 when it was negative —
 * marrying into a feud family reconciles the feud — links the
 * alliance both ways, cools the house's negative memories, drops its
 * AVENGE_KIN goal against the player, and lets the spouse inherit the
 * natal house's salient memories diluted. Divorce reverses the
 * alliance: stance -30, alliance removed both ways, spouse leaves the
 * player's house roster.
 *
 * Inheritance is the generational memory channel. A KinLink matures
 * once: the player's child at 12 (the age a child of the house starts
 * hearing the family stories in earnest, and the heir start age),
 * NPC kin and virtual heirs at [AiTuning.HEIR_MATURE_AGE]. At
 * maturation the child inherits up to [MAX_INHERITED_MEMORIES]
 * memories from both parents' agents and families — source salience
 * >= 40 and |valence| >= 30, valence x0.7 capped at ±70, salience
 * x0.55 (AiTuning permille, Int math), deduped by deedId so a memory
 * the sanitizer's tombstone transfer already handed over is never
 * stacked or diluted twice. A grave negative inheritance becomes an
 * AVENGE_KIN goal, a grave positive one REPAY_DEBT: the rescued
 * person's child grows up owing, the victim's child grows up
 * collecting. A virtual heir's adulthood activates the victim
 * family's revenge eligibility (see [FamilyAgentEngine]).
 *
 * Pure Character -> Character; sorted iteration; [SeededRNG] fork-only
 * (`ai-heir-<npcId>-<age>` for a freshly materialized heir agent,
 * family seeding forks inside [FamilyAgentEngine.ensureSeeded]).
 * [tickHeirMaturation] runs inside AiCoreEngine.tickYear right after
 * FamilyAgentEngine.ensureSeeded, before NPC agents tick.
 */
object MarriageAndHeirEngine {

    /** Player's child inherits at this age; NPC kin at HEIR_MATURE_AGE. */
    const val PLAYER_CHILD_MATURE_AGE = 12

    /** Most memories one maturation may hand over. */
    const val MAX_INHERITED_MEMORIES = 4

    /** Source memory must be at least this salient to be inherited. */
    const val INHERIT_MIN_SALIENCE = 40

    /** Source memory valence magnitude must reach this to be inherited. */
    const val INHERIT_MIN_VALENCE = 30

    private const val MARRIAGE_STANCE_GAIN = 35
    private const val DIVORCE_STANCE_LOSS = 30

    // ------------------------------------------------------------ marriage

    /**
     * Player married [spouseId]: natal family alliance, stance +35
     * (floor 0 from negative), feud cleared, spouse inherits diluted
     * natal memories, chronicle line. Replaying while already allied
     * does not stack the stance gain.
     */
    fun onMarriage(
        character: Character,
        spouseId: String,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive || spouseId.isBlank() || spouseId == "player") {
            return character
        }
        // Guards, before any seeding/log/hook side effect: the spouse
        // must be a living SPOUSE relationship (kin types — parent,
        // sibling, child, family — can never marry in), and a living
        // spouse already on the books rejects a second marriage.
        val spouseCheck = character.relationships
            .firstOrNull { it.npcId == spouseId }
        if (spouseCheck == null || !spouseCheck.isAlive ||
            spouseCheck.type != RelationshipType.SPOUSE
        ) {
            return character
        }
        val otherSpouse = character.relationships.any {
            it.npcId != spouseId && it.isAlive &&
                it.type == RelationshipType.SPOUSE
        }
        if (otherSpouse) return character
        // Replay of an already-allied marriage: no second wedding
        // log, no stacked stance, no re-inheritance.
        val alreadyAlliedHouse = character.expansion.ai.families.any {
            family ->
            family.familyId != FamilyAiSupport.PLAYER_FAMILY_ID &&
                FamilyAiSupport.PLAYER_FAMILY_ID in family.alliedFamilyIds &&
                (spouseId == family.headNpcId ||
                    spouseId == family.heirNpcId ||
                    spouseId in family.memberIds)
        }
        if (alreadyAlliedHouse) return character
        val age = character.currentAge
        var result = FamilyAgentEngine.ensureSeeded(character, rng)
        val spouseRel = result.relationships
            .firstOrNull { it.npcId == spouseId }
        var families = result.expansion.ai.families
            .sortedBy { it.familyId }
            .toMutableList()

        // The natal house: any non-player family claiming the spouse,
        // else a fresh family:<spouseId> (evicting the quietest house
        // at the cap — a marriage alliance outranks a dormant clan).
        var natal = families.firstOrNull { family ->
            family.familyId != FamilyAiSupport.PLAYER_FAMILY_ID &&
                (spouseId == family.headNpcId ||
                    spouseId == family.heirNpcId ||
                    spouseId in family.memberIds)
        }
        if (natal == null) {
            val created = FamilyAiSupport.newFamily(
                character = result,
                familyId = FamilyAiSupport.familyIdFor(spouseId),
                headRel = spouseRel,
                memberIds = listOf(spouseId),
                stance = ((spouseRel?.meter ?: 0) * 3 / 4).coerceIn(
                    AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX
                ),
                surname = FamilyAiSupport.surnameOf(
                    spouseRel?.name ?: spouseId
                ),
                rng = rng
            ).copy(headNpcId = spouseId)
            val beforeIds = families.map { it.familyId }.toSet()
            val admitted = FamilyAiSupport.admitFamily(
                families, created,
                protectIds = setOf(FamilyAiSupport.PLAYER_FAMILY_ID)
            )
            val evictedIds = beforeIds -
                admitted.map { it.familyId }.toSet()
            if (evictedIds.isNotEmpty()) {
                val aiBefore = result.expansion.ai
                var chronicle = aiBefore.chronicle
                for (evictedId in evictedIds.sorted()) {
                    families.firstOrNull { it.familyId == evictedId }
                        ?.let { gone ->
                            chronicle = ChronicleEngine.appendEntry(
                                chronicle,
                                FamilyAiSupport.evictionTombstone(age, gone)
                            )
                        }
                }
                result = result.copy(
                    expansion = result.expansion.copy(
                        ai = aiBefore.copy(chronicle = chronicle)
                    )
                )
            }
            families = FamilyAiSupport.cleanReciprocal(
                admitted, evictedIds
            ).toMutableList()
            natal = families.firstOrNull {
                it.familyId == FamilyAiSupport.familyIdFor(spouseId)
            }
        }
        val natalFamily = natal ?: return result
        val alreadyAllied =
            FamilyAiSupport.PLAYER_FAMILY_ID in natalFamily.alliedFamilyIds

        val updatedNatal = if (alreadyAllied) {
            natalFamily.copy(
                feudFamilyIds = natalFamily.feudFamilyIds -
                    FamilyAiSupport.PLAYER_FAMILY_ID
            )
        } else {
            val wasNegative = natalFamily.stanceToPlayer < 0
            val newStance = (natalFamily.stanceToPlayer + MARRIAGE_STANCE_GAIN)
                .let { if (wasNegative) maxOf(it, 0) else it }
                .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
            natalFamily.copy(
                stanceToPlayer = newStance,
                alliedFamilyIds = (natalFamily.alliedFamilyIds +
                    FamilyAiSupport.PLAYER_FAMILY_ID).distinct().sorted(),
                feudFamilyIds = natalFamily.feudFamilyIds -
                    FamilyAiSupport.PLAYER_FAMILY_ID,
                // The wedding cools the house's grievances; the
                // memories remain, the blood-debt goal does not.
                memories = natalFamily.memories.map { memory ->
                    if (memory.valence < 0) {
                        memory.copy(
                            valence = (memory.valence + 15).coerceAtMost(0),
                            salience = (memory.salience * 3 / 5)
                                .coerceAtLeast(AiTuning.MEMORY_FORGET_SALIENCE)
                        )
                    } else {
                        memory
                    }
                },
                goals = FamilyAiSupport.mergeGoals(
                    natalFamily.goals.filterNot {
                        it.kind == AgentGoalKind.AVENGE_KIN &&
                            (it.targetId == "player" || it.targetId.isBlank())
                    },
                    listOf(AgentGoal(
                        kind = AgentGoalKind.COURT_ALLY,
                        targetId = "player",
                        createdAge = age
                    ))
                ),
                dormantYears = 0
            )
        }
        families = families.map { family ->
            when (family.familyId) {
                updatedNatal.familyId -> updatedNatal
                FamilyAiSupport.PLAYER_FAMILY_ID -> family.copy(
                    alliedFamilyIds = (family.alliedFamilyIds +
                        updatedNatal.familyId).distinct().sorted(),
                    feudFamilyIds = family.feudFamilyIds - updatedNatal.familyId,
                    memberIds = FamilyAiSupport.capMembers(
                        (family.memberIds + spouseId).distinct(),
                        listOf(spouseId)
                    )
                )
                else -> family
            }
        }.toMutableList()

        result = result.copy(
            expansion = result.expansion.copy(
                ai = result.expansion.ai.copy(
                    families = families.sortedBy { it.familyId }
                )
            )
        )

        // The spouse carries the natal house's stories into the
        // marriage — sourced from the pre-wedding memories, before
        // the alliance cooling thins them below inheritance salience.
        result = inheritIntoAgent(
            character = result,
            npcId = spouseId,
            sources = natalFamily.memories.map { memory ->
                InheritanceSource(memory, fromFamily = true)
            },
            personalityFallback = updatedNatal.doctrine,
            rng = rng,
            skipAvengeAgainstPlayer = true
        ).character

        if (!alreadyAllied) {
            val spouseName = spouseRel?.name ?: spouseId
            val (nameEn, nameAr, nameZh) =
                FamilyAiSupport.displayName(updatedNatal, result)
            val entry = ChronicleEntry(
                age = age,
                kind = "FAMILY_MARRIAGE_ALLIANCE",
                actorId = updatedNatal.familyId,
                textEn = "Marriage to $spouseName binds the $nameEn to your " +
                    "house; old scores are set aside.",
                textAr = "ربط الزواج من $spouseName $nameAr بعائلتك؛ " +
                    "طُويت الحسابات القديمة.",
                textZh = "与${spouseName}的婚事将${nameZh}与你家结盟，旧账暂且搁置。",
                importance = 2
            )
            val ai = result.expansion.ai
            result = result.copy(
                expansion = result.expansion.copy(
                    ai = ai.copy(
                        chronicle = ChronicleEngine.appendEntry(
                            ai.chronicle, entry
                        )
                    )
                )
            )
        }
        return result
    }

    /**
     * Marriage to [spouseId] ended: stance -30 on the natal house,
     * alliance removed both ways, spouse leaves the player's roster.
     * No rng in this signature, so nothing is seeded here — a divorce
     * with no recorded alliance still records the fallout once.
     */
    fun onDivorce(character: Character, spouseId: String): Character {
        if (!character.isAlive || spouseId.isBlank() || spouseId == "player") {
            return character
        }
        val age = character.currentAge
        val ai = character.expansion.ai
        val natal = ai.families
            .filter { it.familyId != FamilyAiSupport.PLAYER_FAMILY_ID }
            .sortedBy { it.familyId }
            .firstOrNull { family ->
                spouseId == family.headNpcId ||
                    spouseId == family.heirNpcId ||
                    spouseId in family.memberIds
            }
        val playerFamily = ai.families
            .firstOrNull { it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID }
        val allied = natal != null &&
            FamilyAiSupport.PLAYER_FAMILY_ID in natal.alliedFamilyIds
        val spouseInPlayerHouse = playerFamily != null &&
            spouseId in playerFamily.memberIds
        val alreadyRecorded = ai.chronicle.any { entry ->
            entry.kind == "FAMILY_DIVORCE" && entry.age == age &&
                entry.actorId == (natal?.familyId
                    ?: FamilyAiSupport.PLAYER_FAMILY_ID)
        }
        if (!allied && !spouseInPlayerHouse && alreadyRecorded) {
            return character
        }
        if (natal == null && playerFamily == null) return character

        val families = ai.families.map { family ->
            when {
                natal != null && family.familyId == natal.familyId ->
                    family.copy(
                        stanceToPlayer = (family.stanceToPlayer -
                            DIVORCE_STANCE_LOSS)
                            .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                        alliedFamilyIds = family.alliedFamilyIds -
                            FamilyAiSupport.PLAYER_FAMILY_ID,
                        goals = family.goals.filterNot {
                            it.kind == AgentGoalKind.COURT_ALLY &&
                                it.targetId == "player"
                        }
                    )
                family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID ->
                    family.copy(
                        alliedFamilyIds = if (natal != null) {
                            family.alliedFamilyIds - natal.familyId
                        } else {
                            family.alliedFamilyIds
                        },
                        memberIds = family.memberIds - spouseId
                    )
                else -> family
            }
        }.sortedBy { it.familyId }

        val spouseName = character.relationships
            .firstOrNull { it.npcId == spouseId }?.name ?: spouseId
        val entry = ChronicleEntry(
            age = age,
            kind = "FAMILY_DIVORCE",
            actorId = natal?.familyId ?: FamilyAiSupport.PLAYER_FAMILY_ID,
            textEn = "The marriage to $spouseName ends; the alliance " +
                "between the houses is dissolved.",
            textAr = "انتهى الزواج من $spouseName؛ وحُلّ التحالف بين العائلتين.",
            textZh = "与${spouseName}的婚姻结束，两家盟约解除。",
            importance = 2
        )
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    families = families,
                    chronicle = ChronicleEngine.appendEntry(ai.chronicle, entry)
                )
            )
        )
    }

    // ------------------------------------------------------------ children

    /**
     * Child [childNpcId] born to the player and [spouseId] (empty
     * spouseId = other parent unknown / unrecorded): create the
     * KinLink under `family:player` with both parents recorded
     * ("player" is the sentinel parent id, as in deed subject ids),
     * and add the child to the player's house roster.
     */
    fun onChildBorn(
        character: Character,
        childNpcId: String,
        spouseId: String,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive || childNpcId.isBlank()) return character
        var result = FamilyAgentEngine.ensureSeeded(character, rng)
        val parents = (listOf("player") +
            listOfNotNull(spouseId.takeIf { it.isNotBlank() }))
            .distinct().sorted()
        val ai = result.expansion.ai
        val kinLinks = FamilyAiSupport.admitKinLink(
            ai.kinLinks,
            KinLink(
                npcId = childNpcId,
                familyId = FamilyAiSupport.PLAYER_FAMILY_ID,
                parentNpcIds = parents
            )
        )
        val families = ai.families.map { family ->
            if (family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID) {
                family.copy(
                    memberIds = FamilyAiSupport.capMembers(
                        (family.memberIds + childNpcId).distinct(),
                        listOf(childNpcId)
                    )
                )
            } else {
                family
            }
        }.sortedBy { it.familyId }
        result = result.copy(
            expansion = result.expansion.copy(
                ai = ai.copy(families = families, kinLinks = kinLinks)
            )
        )
        return result
    }

    // ------------------------------------------------------------ maturation

    private data class InheritanceSource(
        val memory: AgentMemory,
        val fromFamily: Boolean
    )

    /**
     * Matures KinLinks whose NPC came of age this year, discovers
     * links for known heirs / player children that predate the kin
     * system (old saves), and activates virtual heirs. Each link
     * matures exactly once ([KinLink.maturedAge] is the stamp).
     */
    fun tickHeirMaturation(character: Character, rng: SeededRNG): Character {
        if (!character.isAlive) return character
        val age = character.currentAge
        var result = discoverKinLinks(character)
        val links = result.expansion.ai.kinLinks
            .filter { it.maturedAge < 0 }
            .sortedBy { it.npcId }
        for (link in links) {
            // Re-read: earlier maturations may have merged this link.
            val current = result.expansion.ai.kinLinks
                .firstOrNull { it.npcId == link.npcId } ?: continue
            if (current.maturedAge >= 0) continue
            result = matureLink(result, current, rng)
        }
        return result
    }

    /**
     * Links for kin the world already knows: player children (old
     * saves), known family heirs, and virtual heirs named by a house
     * but not yet linked. Bounded by the kin-link cap.
     */
    private fun discoverKinLinks(character: Character): Character {
        val ai = character.expansion.ai
        var kinLinks = ai.kinLinks
        val linkedIds = kinLinks.map { it.npcId }.toSet()
        val spouseId = character.relationships
            .filter { it.type == RelationshipType.SPOUSE }
            .sortedBy { it.npcId }
            .firstOrNull()?.npcId

        for (child in character.relationships
            .filter {
                it.isAlive && it.type == RelationshipType.CHILD &&
                    it.npcId.isNotBlank() && it.npcId !in linkedIds
            }
            .sortedBy { it.npcId }
        ) {
            kinLinks = FamilyAiSupport.admitKinLink(
                kinLinks,
                KinLink(
                    npcId = child.npcId,
                    familyId = FamilyAiSupport.PLAYER_FAMILY_ID,
                    parentNpcIds = (listOf("player") +
                        listOfNotNull(spouseId)).distinct().sorted()
                )
            )
        }
        for (family in ai.families.sortedBy { it.familyId }) {
            if (family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID) continue
            val heirId = family.heirNpcId
            if (heirId.isNotBlank() && heirId !in linkedIds &&
                character.relationships.any { it.npcId == heirId }
            ) {
                kinLinks = FamilyAiSupport.admitKinLink(
                    kinLinks,
                    KinLink(
                        npcId = heirId,
                        familyId = family.familyId,
                        parentNpcIds = listOfNotNull(
                            family.headNpcId.takeIf {
                                it.isNotBlank() && it != heirId
                            }
                        )
                    )
                )
            }
            if (family.heirName.isNotBlank() &&
                family.heirNpcId.isBlank()
            ) {
                // Stable id from the family id; a legacy heir link
                // for this house (heir:<head>) already is the promise
                // — never stack a second one.
                val virtualId = FamilyAiSupport.virtualHeirId(family.familyId)
                val alreadyLinked = kinLinks.any {
                    it.familyId == family.familyId &&
                        it.npcId.startsWith("heir:")
                }
                if (!alreadyLinked && virtualId !in linkedIds) {
                    kinLinks = FamilyAiSupport.admitKinLink(
                        kinLinks,
                        KinLink(
                            npcId = virtualId,
                            familyId = family.familyId,
                            parentNpcIds = listOfNotNull(
                                family.headNpcId.takeIf { it.isNotBlank() }
                            ),
                            inheritedDeedIds = family.memories
                                .filter {
                                    it.salience >= INHERIT_MIN_SALIENCE &&
                                        it.valence <= -INHERIT_MIN_VALENCE
                                }
                                .map { it.deedId }
                                .filter { it.isNotBlank() }
                                .distinct().sorted().take(12)
                        )
                    )
                }
            }
        }
        val sorted = kinLinks.sortedBy { it.npcId }
        var result = if (sorted == ai.kinLinks) {
            character
        } else {
            character.copy(
                expansion = character.expansion.copy(
                    ai = ai.copy(kinLinks = sorted)
                )
            )
        }
        // Heir creation (discovered promise) schedules the grudge
        // reckoning for adulthood when the house carries a grave
        // negative memory and none is on the books yet.
        for (family in result.expansion.ai.families.sortedBy { it.familyId }) {
            if (family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID) continue
            if (family.heirName.isBlank() || family.heirBornAge < 0) continue
            val grave = family.memories
                .filter { it.salience >= 40 && it.valence <= -30 }
                .sortedWith(
                    compareByDescending<AgentMemory> { it.salience }
                        .thenBy { it.deedId }
                )
                .firstOrNull() ?: continue
            result = scheduleHeirGrudge(
                result, family, grave.deedId,
                dueAge = maxOf(
                    character.currentAge + 1,
                    family.heirBornAge + AiTuning.HEIR_MATURE_AGE
                )
            )
        }
        return result
    }

    /**
     * Admits one HEIR_GRUDGE for [family] unless any (pending or
     * fired) already exists for that actor — the promise fires once.
     */
    private fun scheduleHeirGrudge(
        character: Character,
        family: FamilyAgentState,
        deedId: String,
        dueAge: Int
    ): Character {
        val ai = character.expansion.ai
        val actorId = "family:${family.familyId}"
        if (ai.scheduled.any {
                it.kind ==
                    ConsequenceLedgerEngine.CONSEQUENCE_HEIR_GRUDGE &&
                    it.actorId == actorId
            }
        ) {
            return character
        }
        val proposal = FamilyAiSupport.heirGrudgeConsequence(
            familyId = family.familyId,
            deedId = deedId,
            createdAge = character.currentAge,
            dueAge = dueAge
        )
        val (kept, _, _) = ConsequenceLedgerEngine.admitScheduled(
            ai.scheduled, listOf(proposal)
        )
        if (kept == ai.scheduled) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(scheduled = kept)
            )
        )
    }

    private fun matureLink(
        character: Character,
        link: KinLink,
        rng: SeededRNG
    ): Character {
        val age = character.currentAge
        val ai = character.expansion.ai
        val rel = character.relationships
            .firstOrNull { it.npcId == link.npcId }
        val family = ai.families.firstOrNull { it.familyId == link.familyId }
            ?: FamilyAgentEngine.familyOf(character, link.npcId)
        val isVirtualHeir = rel == null && link.npcId.startsWith("heir:")
        val isPlayerChild = "player" in link.parentNpcIds ||
            rel?.type == RelationshipType.CHILD

        // Dead kin never mature; stamp the link so it stops pending.
        if (rel != null && !rel.isAlive) {
            return stampLink(character, link, age, link.inheritedDeedIds)
        }
        if (isVirtualHeir && family != null &&
            family.heirBornAge < 0 && family.heirName.isNotBlank()
        ) {
            // Named heir with no birth stamp (old/corrupt save):
            // assign a deterministic bounded birth age (heir is
            // 0..8 now) instead of a promise that can never mature.
            val bornAge = age - FamilyAiSupport.stableHash(
                "${family.familyId}|${family.heirName}"
            ) % 9
            val updatedFamily = family.copy(heirBornAge = bornAge)
            return character.copy(
                expansion = character.expansion.copy(
                    ai = ai.copy(
                        families = ai.families.map { stored ->
                            if (stored.familyId == family.familyId) {
                                updatedFamily
                            } else {
                                stored
                            }
                        }.sortedBy { it.familyId }
                    )
                )
            )
        }
        val npcAge: Int = when {
            rel != null -> rel.age
            isVirtualHeir && family != null && family.heirBornAge >= 0 ->
                age - family.heirBornAge
            else -> return character // age unknowable; leave pending
        }
        val threshold = if (isPlayerChild) {
            PLAYER_CHILD_MATURE_AGE
        } else {
            AiTuning.HEIR_MATURE_AGE
        }
        if (npcAge < threshold) return character

        // Sources: both parents' agents and families, plus the
        // child's own house. The player parent speaks through
        // family:player (the player has no NPC agent).
        val sources = mutableListOf<InheritanceSource>()
        val agentById = ai.npcAgents.associateBy { it.npcId }
        for (parentId in link.parentNpcIds.sorted()) {
            if (parentId == "player") {
                ai.families
                    .firstOrNull {
                        it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
                    }
                    ?.memories
                    ?.forEach { sources += InheritanceSource(it, true) }
            } else {
                agentById[parentId]?.memories?.forEach {
                    sources += InheritanceSource(it, false)
                }
                // A spouse parent belongs to two houses; their natal
                // house carries the stories the child inherits.
                ai.families
                    .sortedWith(
                        compareBy<FamilyAgentState> {
                            it.familyId == FamilyAiSupport.PLAYER_FAMILY_ID
                        }.thenBy { it.familyId }
                    )
                    .firstOrNull { family ->
                        parentId == family.headNpcId ||
                            parentId == family.heirNpcId ||
                            parentId in family.memberIds
                    }
                    ?.memories
                    ?.forEach { sources += InheritanceSource(it, true) }
            }
        }
        family?.memories?.forEach { sources += InheritanceSource(it, true) }

        var result = character
        val inheritedDeedIds: List<String>
        if (rel != null) {
            val personalityFallback = family?.doctrine
                ?: link.parentNpcIds
                    .mapNotNull { agentById[it]?.personality }
                    .firstOrNull { it.isNotEmpty() }
                ?: emptyMap()
            val delivery = inheritIntoAgent(
                character = result,
                npcId = link.npcId,
                sources = sources,
                personalityFallback = personalityFallback,
                rng = rng,
                promisedDeedIds = link.inheritedDeedIds.toSet()
            )
            result = delivery.character
            inheritedDeedIds = delivery.inheritedDeedIds
            if (delivery.blocked) {
                // Roster full / goal cap: inheritance was NOT
                // delivered, so the link stays unmatured and retries
                // next year instead of stamping a lost promise.
                return result
            }
        } else {
            // Virtual heir: the family itself is the carrier. Its
            // diluted memories stay; the goal activates now that the
            // heir is grown and hostile moves ungate. No carrier
            // house (evicted) with something to inherit = blocked,
            // retry next year; genuinely empty stamps below.
            val selected = selectInheritance(
                sources, link.inheritedDeedIds.toSet()
            )
            if (family == null && selected.isNotEmpty()) {
                return result
            }
            inheritedDeedIds = selected.map { it.memory.deedId }
        }

        // Activate the house: succession, goal, dormancy reset.
        if (family != null) {
            val currentAi = result.expansion.ai
            val currentFamily = currentAi.families
                .firstOrNull { it.familyId == family.familyId }
            if (currentFamily != null) {
                val inheritedMemories = selectInheritance(
                    sources, link.inheritedDeedIds.toSet()
                ).map { source ->
                    FamilyAiSupport.diluted(
                        source.memory,
                        alreadyDiluted = source.fromFamily &&
                            source.memory.kind in setOf(
                                DeedKind.MURDER, DeedKind.BETRAYAL
                            )
                    )
                }
                val goals = inheritanceGoals(inheritedMemories, age)
                val headAlive = result.relationships.any {
                    it.npcId == currentFamily.headNpcId && it.isAlive
                } || currentFamily.headNpcId.startsWith("heir:")
                val isHeirOfHouse = link.npcId == currentFamily.heirNpcId ||
                    isVirtualHeir
                val mergedGoals = if (isHeirOfHouse) {
                    FamilyAiSupport.mergeGoals(
                        currentFamily.goals, goals,
                        protectAdditions = true
                    )
                } else {
                    currentFamily.goals
                }
                if (isHeirOfHouse && goals.any { goal ->
                        mergedGoals.none {
                            it.kind == goal.kind &&
                                it.targetId == goal.targetId
                        }
                    }
                ) {
                    // Goal cap blocked family delivery: retry next
                    // year, link unstamped.
                    return result
                }
                val succeeds = isHeirOfHouse && !headAlive
                val updatedFamily = currentFamily.copy(
                    // Known or virtual heir materializes as head.
                    headNpcId = if (succeeds) {
                        link.npcId
                    } else {
                        currentFamily.headNpcId
                    },
                    memberIds = if (succeeds) {
                        FamilyAiSupport.capMembers(
                            (currentFamily.memberIds + link.npcId)
                                .distinct(),
                            listOf(link.npcId)
                        )
                    } else {
                        currentFamily.memberIds
                    },
                    goals = mergedGoals,
                    dormantYears = 0
                )
                result = result.copy(
                    expansion = result.expansion.copy(
                        ai = currentAi.copy(
                            families = currentAi.families.map { stored ->
                                if (stored.familyId == updatedFamily.familyId) {
                                    updatedFamily
                                } else {
                                    stored
                                }
                            }.sortedBy { it.familyId }
                        )
                    )
                )
            }
        }

        val allInherited = (link.inheritedDeedIds + inheritedDeedIds)
            .filter { it.isNotBlank() }
            .distinct().sorted().take(12)
        result = stampLink(result, link, age, allInherited)

        // Maturation over a grave negative inheritance schedules the
        // heir's reckoning (once; creation may already have).
        if (family != null && inheritedDeedIds.isNotEmpty()) {
            val graveDeed = selectInheritance(
                sources, link.inheritedDeedIds.toSet()
            ).firstOrNull {
                it.memory.valence <= -INHERIT_MIN_VALENCE
            }?.memory?.deedId
            if (graveDeed != null) {
                val currentFamily = result.expansion.ai.families
                    .firstOrNull { it.familyId == family.familyId }
                    ?: family
                result = scheduleHeirGrudge(
                    result, currentFamily, graveDeed, dueAge = age + 1
                )
            }
        }

        if (inheritedDeedIds.isNotEmpty() || isVirtualHeir) {
            val heirName = rel?.name ?: family?.heirName?.ifBlank { null }
                ?: link.npcId
            val entry = ChronicleEntry(
                age = age,
                kind = "FAMILY_HEIR_MATURED",
                actorId = family?.familyId ?: link.npcId,
                deedId = inheritedDeedIds.firstOrNull() ?: "",
                textEn = "$heirName comes of age carrying the house's " +
                    "old debts and grudges.",
                textAr = "بلغ $heirName سن الرشد حاملًا ديون العائلة " +
                    "وضغائنها القديمة.",
                textZh = "${heirName}成年，承继家族旧债与旧怨。",
                importance = 2
            )
            val currentAi = result.expansion.ai
            result = result.copy(
                expansion = result.expansion.copy(
                    ai = currentAi.copy(
                        chronicle = ChronicleEngine.appendEntry(
                            currentAi.chronicle, entry
                        )
                    )
                )
            )
        }
        return result
    }

    private fun stampLink(
        character: Character,
        link: KinLink,
        age: Int,
        inheritedDeedIds: List<String>
    ): Character {
        val ai = character.expansion.ai
        val links = ai.kinLinks.map { stored ->
            if (stored.npcId == link.npcId) {
                stored.copy(
                    maturedAge = age,
                    inheritedDeedIds = inheritedDeedIds
                )
            } else {
                stored
            }
        }.sortedBy { it.npcId }
        return character.copy(
            expansion = character.expansion.copy(ai = ai.copy(kinLinks = links))
        )
    }

    /**
     * Qualifying inheritance sources: salience / valence thresholds,
     * deduped by deedId keeping the strongest copy (an agent's
     * full-strength memory beats the family's diluted carrier copy),
     * strongest first, capped. Deeds promised on the link (a virtual
     * heir's blood debt) qualify even if decay thinned them.
     */
    private fun selectInheritance(
        sources: List<InheritanceSource>,
        promisedDeedIds: Set<String> = emptySet()
    ): List<InheritanceSource> {
        val qualifying = sources.filter { source ->
            val memory = source.memory
            memory.deedId.isNotBlank() && (
                (memory.salience >= INHERIT_MIN_SALIENCE &&
                    abs(memory.valence) >= INHERIT_MIN_VALENCE) ||
                    // A blood debt the house carried for years may
                    // have thinned below 40 salience; it still passes.
                    (source.fromFamily && memory.salience >= 25 &&
                        memory.valence <= -INHERIT_MIN_VALENCE &&
                        (memory.kind == DeedKind.MURDER ||
                            memory.kind == DeedKind.BETRAYAL)) ||
                    (memory.deedId in promisedDeedIds &&
                        abs(memory.valence) >= 20)
                )
        }
        val bestByDeed = LinkedHashMap<String, InheritanceSource>()
        for (source in qualifying.sortedWith(
            compareBy<InheritanceSource> { it.fromFamily }
                .thenByDescending {
                    abs(it.memory.valence) * it.memory.salience
                }
                .thenBy { it.memory.deedId }
        )) {
            if (source.memory.deedId !in bestByDeed) {
                bestByDeed[source.memory.deedId] = source
            }
        }
        return bestByDeed.values.sortedWith(
            compareByDescending<InheritanceSource> { it.memory.salience }
                .thenByDescending { abs(it.memory.valence) }
                .thenBy { it.memory.deedId }
        ).take(MAX_INHERITED_MEMORIES)
    }

    /** AVENGE_KIN for grave negative, REPAY_DEBT for grave positive. */
    private fun inheritanceGoals(
        inherited: List<AgentMemory>,
        age: Int
    ): List<AgentGoal> {
        val goals = mutableListOf<AgentGoal>()
        for (memory in inherited) {
            val target = memory.subjectId.ifBlank { "player" }
            val kind = when {
                memory.valence <= -INHERIT_MIN_VALENCE ->
                    AgentGoalKind.AVENGE_KIN
                memory.valence >= INHERIT_MIN_VALENCE ->
                    AgentGoalKind.REPAY_DEBT
                else -> null
            } ?: continue
            if (goals.none { it.kind == kind && it.targetId == target }) {
                goals += AgentGoal(
                    kind = kind,
                    targetId = target,
                    createdAge = age
                )
            }
        }
        return goals
    }

    /**
     * Hands diluted source memories to [npcId]'s agent, creating the
     * agent when the roster has room. A deed the agent already
     * carries (e.g. via the sanitizer's tombstone transfer) is kept
     * as-is — never stacked, never diluted a second time — but still
     * counts as inherited for goals and the link stamp. Returns the
     * updated character and the inherited deed ids.
     */
    private data class InheritanceDelivery(
        val character: Character,
        val inheritedDeedIds: List<String>,
        /** True when delivery could not land (roster/goal cap):
         *  caller must not stamp the link; retry next year. */
        val blocked: Boolean = false
    )

    private fun inheritIntoAgent(
        character: Character,
        npcId: String,
        sources: List<InheritanceSource>,
        personalityFallback: Map<String, Int>,
        rng: SeededRNG,
        promisedDeedIds: Set<String> = emptySet(),
        skipAvengeAgainstPlayer: Boolean = false
    ): InheritanceDelivery {
        val age = character.currentAge
        val selected = selectInheritance(sources, promisedDeedIds)
        if (selected.isEmpty()) {
            return InheritanceDelivery(character, emptyList())
        }
        val ai = character.expansion.ai
        val existingAgent = ai.npcAgents.firstOrNull { it.npcId == npcId }
        if (existingAgent == null &&
            ai.npcAgents.size >= AiTuning.MAX_NPC_AGENTS
        ) {
            // Roster full: inheritance waits (blocked, retry next
            // year) rather than evicting a stranger's brain here or
            // stamping a promise that never landed.
            return InheritanceDelivery(
                character, emptyList(), blocked = true
            )
        }
        val inheritedMemories = selected.map { source ->
            FamilyAiSupport.diluted(
                source.memory,
                alreadyDiluted = source.fromFamily &&
                    source.memory.kind in setOf(
                        DeedKind.MURDER, DeedKind.BETRAYAL
                    )
            )
        }
        val goals = inheritanceGoals(inheritedMemories, age)
            .filterNot { goal ->
                skipAvengeAgainstPlayer &&
                    goal.kind == AgentGoalKind.AVENGE_KIN &&
                    goal.targetId == "player"
            }
        val agent = if (existingAgent != null) {
            val carriedDeedIds = existingAgent.memories
                .map { it.deedId }
                .filter { it.isNotBlank() }
                .toSet()
            val fresh = inheritedMemories.filter {
                it.deedId !in carriedDeedIds
            }
            existingAgent.copy(
                // Inherited memories/goals seat first in prune/merge.
                memories = FamilyAiSupport.pruneMemories(
                    existingAgent.memories + fresh,
                    cap = AiTuning.MAX_MEMORIES_PER_AGENT,
                    protectDeedIds = inheritedMemories
                        .map { it.deedId }.toSet()
                ),
                goals = FamilyAiSupport.mergeGoals(
                    existingAgent.goals, goals, protectAdditions = true
                )
            )
        } else {
            val personality = if (personalityFallback.isNotEmpty()) {
                PersonalityAxis.entries.associate { axis ->
                    axis.name to (personalityFallback[axis.name]
                        ?: AiTuning.NEUTRAL_AXIS)
                        .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                }.toSortedMap()
            } else {
                val jitter = rng.fork("ai-heir-$npcId-$age")
                PersonalityAxis.entries.associate { axis ->
                    axis.name to (AiTuning.NEUTRAL_AXIS +
                        jitter.nextInt(-8..8))
                        .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                }.toSortedMap()
            }
            NpcAgentState(
                npcId = npcId,
                personality = personality,
                goals = goals.take(AiTuning.MAX_GOALS_PER_AGENT),
                memories = FamilyAiSupport.pruneMemories(
                    inheritedMemories,
                    cap = AiTuning.MAX_MEMORIES_PER_AGENT,
                    protectDeedIds = inheritedMemories
                        .map { it.deedId }.toSet()
                )
            )
        }
        val agents = (ai.npcAgents.filter { it.npcId != npcId } + agent)
            .sortedBy { it.npcId }
        val result = character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(npcAgents = agents)
            )
        )
        // Verify delivery actually landed: every selected memory
        // present, every inherited goal seated. Anything capped
        // away is blocked (retry), never stamped as delivered.
        val deliveredMemories = agent.memories.map { it.deedId }.toSet()
        val memoriesLanded = selected.all {
            it.memory.deedId in deliveredMemories
        }
        val goalsLanded = goals.all { goal ->
            agent.goals.any {
                it.kind == goal.kind && it.targetId == goal.targetId
            }
        }
        return InheritanceDelivery(
            character = result,
            inheritedDeedIds = selected.map { it.memory.deedId },
            blocked = !memoriesLanded || !goalsLanded
        )
    }
}
