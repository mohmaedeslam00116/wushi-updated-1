package com.example.domain.engine

import com.example.data.model.AgentGoal
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.CrimeCase
import com.example.data.model.DeedRecord
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.DisasterState
import com.example.data.model.EraKind
import com.example.data.model.EraRecord
import com.example.data.model.EraState
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionPopulation
import com.example.data.model.TerritoryState
import com.example.data.model.WorldHistoryEntry
import com.example.data.model.FamilyAgentState
import com.example.data.model.KinLink
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.WantedRecord
import com.example.data.model.DirectorState
import com.example.data.model.NpcActionKind
import com.example.data.model.NpcAgentState
import com.example.data.model.PersonalityAxis
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectAgentState
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.SectMoveKind

/**
 * Save hygiene for the AI core (Phase 1, WP-G): clamp every scale, enforce
 * every cap, drop orphans and duplicates, canonicalize map keys — without
 * inventing state. Old saves (default empty [AiCoreState]) pass through
 * unchanged; corrupt or hand-edited saves are repaired in place instead of
 * wedging a tick. Sanitizing is idempotent and deterministic: all
 * iteration is sorted, and a second pass over sanitized state returns an
 * equal state (and the same Character instance when nothing changed).
 *
 * Orphan rules: an NPC agent whose relationship died/vanished (or whose
 * rival left the world) is dropped — the roster re-materializes fresh if
 * the person returns. A sect agent outside the supplied catalog is
 * dropped only when a catalog is supplied. Deeds and scheduled
 * consequences are history, so a missing target/witness/deed never drops
 * them; only blank ids/kinds do.
 */
object AiSanitizer {

    private val axisNames = PersonalityAxis.entries.map { it.name }.toSet()
    private val npcActionNames = NpcActionKind.entries.map { it.name }.toSet()
    private val sectMoveNames = SectMoveKind.entries.map { it.name }.toSet()
    private val audienceNames = Audience.entries.map { it.name }.toSet()
    private val disasterKindNames = DisasterKind.entries.map { it.name }.toSet()
    private val disasterPhaseNames = DisasterPhase.entries.map { it.name }.toSet()
    private val eraKindNames = EraKind.entries.map { it.name }.toSet()

    /** Sanitizes [character]'s AI state; returns the input when already clean. */
    fun sanitize(character: Character, allSects: List<SectInfo> = emptyList()): Character {
        val ai = character.expansion.ai
        val cleaned = sanitize(ai, character, allSects)
        if (cleaned == ai) return character
        return character.copy(expansion = character.expansion.copy(ai = cleaned))
    }

    fun sanitize(
        ai: AiCoreState,
        character: Character,
        allSects: List<SectInfo> = emptyList()
    ): AiCoreState {
        val catalogIds = allSects.map { it.id }.filter { it.isNotBlank() }.toSet()
        // Only a verified-complete catalog (>= MAX_SECT_AGENTS sects)
        // may prune sect agents/diplomacy; a partial catalog (content
        // pack not fully loaded) preserves what it cannot see.
        val completeCatalog = catalogIds.size >= AiTuning.MAX_SECT_AGENTS
        val scheduled = sanitizeScheduled(ai.scheduled)
        val pendingDeedIds = scheduled.filter { !it.fired }.map { it.deedId }.toSet()
        // Families first: their head/heir/spouse ids protect NPC
        // agents and kin links at their caps below.
        val (families, familyTombstones) = sanitizeFamilies(
            ai.families, character
        )
        val kinLinks = sanitizeKinLinks(ai.kinLinks, families)
        val protectedAgentIds = families
            .flatMap { listOf(it.headNpcId, it.heirNpcId) }
            .filter { it.isNotBlank() }
            .toSet() + character.relationships
            .filter {
                it.isAlive && it.type == RelationshipType.SPOUSE &&
                    it.npcId.isNotBlank()
            }
            .map { it.npcId }
        val (npcAgents, tombstones) = sanitizeNpcAgentsWithTombstones(
            ai.npcAgents, character, protectedAgentIds
        )
        val protectedDeedIds = pendingDeedIds +
            kinLinks.flatMap { it.inheritedDeedIds }
        // Disasters first: dropped unknown/excess disasters leave
        // DISASTER_ENDED history lines and region cooldown stamps
        // instead of vanishing (DisasterEngine's tick rules).
        val (disasters, droppedDisasters) = sanitizeDisasters(
            ai.disasters, character.currentAge
        )
        val droppedEntries = droppedDisasters.map { disaster ->
            DisasterEngine.droppedEndedEntry(
                disaster, character.currentAge, ai.era.kind
            )
        }
        val droppedCooldownRegions = droppedDisasters
            .mapNotNull { canonicalRegionId(it.regionId) }.toSet()
        return AiCoreState(
            aiVersion = ai.aiVersion.coerceAtLeast(1),
            npcAgents = npcAgents,
            sectAgents = sanitizeSectAgents(
                ai.sectAgents, character.sectId,
                if (completeCatalog) catalogIds else emptySet()
            ),
            diplomacy = sanitizeDiplomacy(
                ai.diplomacy,
                if (completeCatalog) catalogIds else emptySet()
            ),
            deeds = sanitizeDeeds(
                ai.deeds, character.currentAge, protectedDeedIds
            ),
            audienceReputation = sanitizeAudience(ai.audienceReputation),
            scheduled = scheduled,
            director = sanitizeDirector(ai.director),
            chronicle = (tombstones + familyTombstones)
                .fold(sanitizeChronicle(ai.chronicle)) { acc, entry ->
                    ChronicleEngine.appendEntry(acc, entry)
                },
            lastTickAge = ai.lastTickAge.coerceIn(-1, MAX_AGE_STAMP),
            templateLastFiredAge = sanitizeAgeMap(ai.templateLastFiredAge, MAX_TEMPLATE_STAMPS),
            families = families,
            kinLinks = kinLinks,
            markets = sanitizeMarkets(ai.markets),
            wanted = sanitizeWanted(ai.wanted),
            crimeCases = sanitizeCrimeCases(ai.crimeCases, pendingDeedIds),
            territories = sanitizeTerritories(ai.territories),
            disasters = disasters,
            populations = sanitizePopulations(
                ai.populations, droppedCooldownRegions,
                character.currentAge
            ),
            era = sanitizeEra(ai.era),
            eraHistory = sanitizeEraHistory(ai.eraHistory),
            worldHistory = sanitizeWorldHistory(
                ai.worldHistory + droppedEntries
            ),
            migrations = sanitizeMigrations(ai.migrations)
        )
    }

    // ------------------------------------------------------------ NPC agents

    /**
     * Sanitizes NPC agents, but a dead/vanished NPC's grave grudge is
     * not silently forgotten: it transfers to a living kin agent when
     * one exists, otherwise it leaves a chronicle tombstone line.
     * Returns (agents, tombstone entries to append).
     */
    private fun sanitizeNpcAgentsWithTombstones(
        agents: List<NpcAgentState>,
        character: Character,
        protectedIds: Set<String> = emptySet()
    ): Pair<List<NpcAgentState>, List<ChronicleEntry>> {
        val kept = sanitizeNpcAgents(agents, character, protectedIds)
        val keptIds = kept.map { it.npcId }.toSet()
        val aliveRelIds = character.relationships
            .filter { it.isAlive && it.npcId.isNotBlank() }
            .map { it.npcId }.toSet()
        val rivalIds = character.expansion.worldState.rivals
            .filter { it.id.isNotBlank() }
            .map { NpcAgentEngine.rivalAgentId(it.id) }.toSet()
        val dropped = agents
            .filter { it.npcId.isNotBlank() && it.npcId !in keptIds }
            .filter { it.npcId !in aliveRelIds && it.npcId !in rivalIds }
            .distinctBy { it.npcId }
            .sortedBy { it.npcId }
        if (dropped.isEmpty()) return kept to emptyList()

        val kinTypes = setOf(
            RelationshipType.FAMILY, RelationshipType.PARENT,
            RelationshipType.SPOUSE, RelationshipType.SIBLING,
            RelationshipType.CHILD
        )
        val kinAgentId = character.relationships
            .filter { it.isAlive && it.type in kinTypes && it.npcId in keptIds }
            .sortedBy { it.npcId }
            .firstOrNull()?.npcId

        var result = kept
        val tombstones = mutableListOf<ChronicleEntry>()
        for (agent in dropped) {
            val grave = agent.memories
                .filter {
                    it.salience >= AiTuning.MEMORY_SALIENT_SALIENCE &&
                        it.valence <= -40
                }
                .sortedWith(
                    compareByDescending<AgentMemory> { it.salience }
                        .thenBy { it.deedId }
                )
            if (grave.isEmpty()) continue
            if (kinAgentId != null) {
                result = result.map { kin ->
                    if (kin.npcId != kinAgentId) {
                        kin
                    } else {
                        val inherited = grave.map { memory ->
                            memory.copy(
                                salience = (memory.salience * 4 / 5)
                                    .coerceAtLeast(AiTuning.MEMORY_SALIENT_SALIENCE)
                            )
                        }
                        kin.copy(
                            memories = sanitizeMemories(kin.memories + inherited)
                        )
                    }
                }
            } else {
                val name = character.relationships
                    .firstOrNull { it.npcId == agent.npcId }?.name
                    ?: agent.npcId.removePrefix(NpcAgentEngine.RIVAL_ID_PREFIX)
                tombstones += ChronicleEntry(
                    age = character.currentAge,
                    kind = "NPC_GRUDGE_TOMBSTONE",
                    actorId = agent.npcId,
                    deedId = grave.first().deedId,
                    textEn = "$name died still holding a grave grudge; no kin remained to carry it.",
                    textAr = "مات $name وهو يحمل ضغينة ثقيلة؛ ولم يبقَ قريب يحملها عنه.",
                    textZh = "${name}含恨而终，再无亲人承继这份旧怨。",
                    importance = 2
                )
            }
        }
        return result.sortedBy { it.npcId } to tombstones
    }

    private fun sanitizeNpcAgents(
        agents: List<NpcAgentState>,
        character: Character,
        protectedIds: Set<String> = emptySet()
    ): List<NpcAgentState> {
        val aliveRelIds = character.relationships
            .filter { it.isAlive && it.npcId.isNotBlank() }
            .map { it.npcId }
            .toSet()
        val rivalIds = character.expansion.worldState.rivals
            .filter { it.id.isNotBlank() }
            .map { NpcAgentEngine.rivalAgentId(it.id) }
            .toSet()
        val cleaned = agents
            .filter { it.npcId.isNotBlank() }
            .filter { it.npcId in aliveRelIds || it.npcId in rivalIds }
            .groupBy { it.npcId }
            .values
            .map { group ->
                // Duplicate ids in a corrupt save: keep the richest brain.
                group.maxWithOrNull(
                    compareBy<NpcAgentState> { it.memories.size }
                        .thenBy { it.goals.size }
                        .thenBy { it.lastActionAge }
                )!!
            }
            .map { agent ->
                val intent = agent.intent.takeIf { it in npcActionNames } ?: ""
                agent.copy(
                    personality = sanitizeAxes(agent.personality),
                    goals = sanitizeGoals(agent.goals),
                    memories = sanitizeMemories(agent.memories),
                    lastAction = agent.lastAction.takeIf { it in npcActionNames } ?: "",
                    lastActionAge = agent.lastActionAge.coerceIn(-1, MAX_AGE_STAMP),
                    actionCooldowns = sanitizeCooldowns(agent.actionCooldowns, npcActionNames),
                    powerMomentum = agent.powerMomentum
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    dormantYears = agent.dormantYears.coerceIn(0, MAX_DORMANT_YEARS),
                    intent = intent,
                    intentSinceAge = if (intent.isBlank()) {
                        0
                    } else {
                        agent.intentSinceAge.coerceIn(0, MAX_AGE_STAMP)
                    }
                )
            }
        val capped = if (cleaned.size <= AiTuning.MAX_NPC_AGENTS) {
            cleaned
        } else {
            cleaned.sortedWith(
                // Head/heir/spouse brains survive cap pressure first.
                compareByDescending<NpcAgentState> {
                    it.npcId in protectedIds
                }.thenByDescending { agent ->
                    agent.memories.sumOf { it.salience } + agent.goals.size * 10
                }.thenBy { it.npcId }
            ).take(AiTuning.MAX_NPC_AGENTS)
        }
        return capped.sortedBy { it.npcId }
    }

    private fun sanitizeGoals(goals: List<AgentGoal>): List<AgentGoal> =
        goals.map { goal ->
            goal.copy(
                targetId = goal.targetId.trim(),
                progress = goal.progress.coerceIn(0, AiTuning.GOAL_COMPLETE_PROGRESS),
                createdAge = goal.createdAge.coerceIn(0, MAX_AGE_STAMP),
                deadlineAge = if (goal.deadlineAge < 0) {
                    -1
                } else {
                    goal.deadlineAge.coerceIn(0, MAX_AGE_STAMP)
                }
            )
        }.distinctBy { it.kind to it.targetId }
            .sortedWith(
                compareByDescending<AgentGoal> {
                    it.kind.name == "AVENGE_KIN" ||
                        it.kind.name == "REPAY_DEBT"
                }.thenBy { it.kind.name }
                    .thenBy { it.targetId }.thenBy { it.createdAge }
            )
            .take(AiTuning.MAX_GOALS_PER_AGENT)
            .sortedWith(
                compareBy({ it.kind.name }, { it.targetId }, { it.createdAge })
            )

    private fun sanitizeMemories(
        memories: List<AgentMemory>,
        cap: Int = AiTuning.MAX_MEMORIES_PER_AGENT
    ): List<AgentMemory> =
        memories
            .map { memory ->
                memory.copy(
                    deedId = memory.deedId.trim(),
                    valence = memory.valence
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    salience = memory.salience
                        .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX),
                    age = memory.age.coerceIn(0, MAX_AGE_STAMP),
                    subjectId = memory.subjectId.trim()
                )
            }
            .filter { it.salience > 0 }
            .groupBy { it.deedId }
            .values
            .map { group ->
                // One memory per deed; blank deedIds collapse to the
                // strongest one instead of stacking anonymous grudges.
                group.maxWithOrNull(
                    compareBy<AgentMemory> { it.salience }
                        .thenBy { kotlin.math.abs(it.valence) }
                        .thenBy { it.age }
                )!!
            }
            .sortedWith(
                compareByDescending<AgentMemory> { it.salience }
                    .thenByDescending { it.age }
                    .thenBy { it.deedId }
            )
            .take(cap)
            .sortedWith(compareBy({ it.age }, { it.deedId }))

    // ----------------------------------------------------------- sect agents

    private fun sanitizeSectAgents(
        agents: List<SectAgentState>,
        playerSectId: String?,
        catalogIds: Set<String>
    ): List<SectAgentState> {
        val cleaned = agents
            .filter { it.sectId.isNotBlank() }
            .filter { catalogIds.isEmpty() || it.sectId in catalogIds }
            .groupBy { it.sectId }
            .values
            .map { group -> group.maxByOrNull { it.playerAttention + it.influence }!! }
            .map { agent ->
                agent.copy(
                    doctrine = sanitizeAxes(agent.doctrine),
                    ambitionTargetId = agent.ambitionTargetId.trim()
                        .takeIf { it != agent.sectId } ?: "",
                    lastMove = agent.lastMove.takeIf { it in sectMoveNames } ?: "",
                    lastMoveAge = agent.lastMoveAge.coerceIn(-1, MAX_AGE_STAMP),
                    moveCooldowns = sanitizeCooldowns(agent.moveCooldowns, sectMoveNames),
                    playerAttention = clampStat(agent.playerAttention),
                    power = clampStat(agent.power),
                    wealth = clampStat(agent.wealth),
                    aggression = clampStat(agent.aggression),
                    stability = clampStat(agent.stability),
                    influence = clampStat(agent.influence)
                )
            }
        val capped = if (cleaned.size <= AiTuning.MAX_SECT_AGENTS) {
            cleaned
        } else {
            // The player's own sect is never evicted by cap pressure.
            cleaned.sortedWith(
                compareByDescending<SectAgentState> { it.sectId == playerSectId }
                    .thenBy { it.sectId }
            ).take(AiTuning.MAX_SECT_AGENTS)
        }
        return capped.sortedBy { it.sectId }
    }

    private fun sanitizeDiplomacy(
        diplomacy: Map<String, Int>,
        catalogIds: Set<String>
    ): Map<String, Int> {
        val out = sortedMapOf<String, Int>()
        for ((key, value) in diplomacy.entries.sortedBy { it.key }) {
            val parts = key.split("|").map { it.trim() }
            if (parts.size != 2) continue
            val (a, b) = parts
            if (a.isBlank() || b.isBlank() || a == b) continue
            if (catalogIds.isNotEmpty() && (a !in catalogIds || b !in catalogIds)) continue
            val canonical = if (a <= b) "$a|$b" else "$b|$a"
            // A canonical key already present wins over a reversed duplicate.
            if (canonical !in out || key == canonical) {
                out[canonical] = value.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
            }
        }
        if (out.size <= MAX_DIPLOMACY_PAIRS) return out
        return out.entries.take(MAX_DIPLOMACY_PAIRS)
            .associate { it.key to it.value }
            .toSortedMap()
    }

    // ---------------------------------------------------------------- ledger

    private fun sanitizeDeeds(
        deeds: List<DeedRecord>,
        currentAge: Int,
        pendingDeedIds: Set<String>
    ): List<DeedRecord> {
        val cleaned = deeds
            .filter { it.id.isNotBlank() }
            .groupBy { it.id }
            .values
            .map { group -> group.maxByOrNull { it.severity + it.spread }!! }
            .map { deed ->
                deed.copy(
                    age = deed.age.coerceIn(0, MAX_AGE_STAMP),
                    severity = clampStat(deed.severity),
                    valence = deed.valence
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    witnessIds = deed.witnessIds
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && it != "player" }
                        .distinct().sorted()
                        .take(MAX_WITNESSES_PER_DEED),
                    audiences = deed.audiences
                        .filter { it in audienceNames }
                        .distinct().sorted(),
                    sectId = deed.sectId.trim(),
                    regionId = deed.regionId.trim(),
                    spread = clampStat(deed.spread),
                    gossipId = deed.gossipId.trim(),
                    actorId = deed.actorId.trim().ifBlank { "player" },
                    targetId = deed.targetId.trim(),
                    visibility = when (deed.visibility.trim().uppercase()) {
                        ConsequenceLedgerEngine.VISIBILITY_SECRET ->
                            ConsequenceLedgerEngine.VISIBILITY_SECRET
                        ConsequenceLedgerEngine.VISIBILITY_RUMORED ->
                            ConsequenceLedgerEngine.VISIBILITY_RUMORED
                        else -> ConsequenceLedgerEngine.VISIBILITY_WITNESSED
                    }
                )
            }
        return ConsequenceLedgerEngine.pruneDeeds(
            cleaned, currentAge, pendingDeedIds = pendingDeedIds
        )
    }

    private fun sanitizeScheduled(
        scheduled: List<ScheduledConsequence>
    ): List<ScheduledConsequence> {
        val cleaned = scheduled
            .filter { it.id.isNotBlank() && it.kind.isNotBlank() }
            .groupBy { it.id }
            .values
            .map { group -> group.minByOrNull { it.dueAge }!! }
            .map { cons ->
                cons.copy(
                    deedId = cons.deedId.trim(),
                    kind = cons.kind.trim(),
                    actorId = cons.actorId.trim(),
                    dueAge = cons.dueAge.coerceIn(0, MAX_AGE_STAMP),
                    createdAge = cons.createdAge.coerceIn(0, MAX_AGE_STAMP),
                    deferrals = cons.deferrals.coerceIn(0, MAX_DEFERRALS_STORED)
                )
            }
        return ConsequenceLedgerEngine.pruneScheduled(cleaned)
    }

    private fun sanitizeAudience(reputation: Map<String, Int>): Map<String, Int> =
        reputation.entries
            .filter { it.key in audienceNames }
            .map { it.key to it.value.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX) }
            .filter { it.second != 0 }
            .sortedBy { it.first }
            .toMap()

    // -------------------------------------------------------------- director

    private fun sanitizeDirector(director: DirectorState): DirectorState =
        director.copy(
            tension = clampStat(director.tension),
            lastEmergentAge = director.lastEmergentAge.coerceIn(-100, MAX_AGE_STAMP),
            categoryLastFiredAge = sanitizeAgeMap(
                director.categoryLastFiredAge, MAX_CATEGORY_STAMPS
            ),
            quietYears = director.quietYears.coerceIn(0, MAX_QUIET_YEARS),
            lastCrisisAge = director.lastCrisisAge.coerceIn(-100, MAX_AGE_STAMP),
            lastReliefAge = director.lastReliefAge.coerceIn(-100, MAX_AGE_STAMP)
        )

    private fun sanitizeChronicle(entries: List<ChronicleEntry>): List<ChronicleEntry> {
        val cleaned = entries
            .filter {
                it.textEn.isNotBlank() || it.textAr.isNotBlank() || it.textZh.isNotBlank()
            }
            .map { entry ->
                entry.copy(
                    age = entry.age.coerceIn(0, MAX_AGE_STAMP),
                    kind = entry.kind.trim(),
                    actorId = entry.actorId.trim(),
                    deedId = entry.deedId.trim(),
                    textEn = entry.textEn.take(MAX_TEXT_CHARS),
                    textAr = entry.textAr.take(MAX_TEXT_CHARS),
                    textZh = entry.textZh.take(MAX_TEXT_CHARS),
                    importance = entry.importance.coerceIn(1, 3)
                )
            }
            .distinctBy { listOf(it.age, it.kind, it.actorId, it.deedId, it.textEn) }
        return ChronicleEngine.prune(cleaned)
    }

    // ------------------------------------------------- Phase 2: families

    /**
     * Canonical [RegionId.name] for a stored / legacy region string
     * (MOUNTAINS -> NORTHERN_PLAINS etc.), or null when the name is
     * blank or unknown. Shared with the Phase 2 engines so every
     * region comparison canonicalizes both sides the same way.
     */
    internal fun canonicalRegionId(raw: String): String? =
        runCatching { RegionId.valueOf(raw.trim().uppercase()) }
            .getOrNull()?.canonical()?.name

    /**
     * Canonicalize + merge duplicate houses BEFORE the cap, protect
     * the player's house / spouse's house / feud and grave houses at
     * the cap, keep head+heir in the member list, clean reciprocal
     * links to evicted houses, and tombstone evictions so seeding
     * never resurrects an evicted house blank.
     */
    private fun sanitizeFamilies(
        families: List<FamilyAgentState>,
        character: Character
    ): Pair<List<FamilyAgentState>, List<ChronicleEntry>> {
        val spouseIds = character.relationships
            .filter {
                it.isAlive && it.type == RelationshipType.SPOUSE &&
                    it.npcId.isNotBlank()
            }
            .map { it.npcId }.toSet()
        val cleaned = families
            .filter { it.familyId.isNotBlank() }
            .groupBy { it.familyId.trim().take(MAX_ID_CHARS) }
            .values
            .map { group ->
                // Duplicate ids: richest house is the base, unions
                // of members/memories/goals/links survive the merge.
                val base = group.maxWithOrNull(
                    compareBy<FamilyAgentState> { it.memberIds.size }
                        .thenBy { it.memories.size }
                        .thenBy { it.resources }
                )!!
                base.copy(
                    memberIds = group.flatMap { it.memberIds }.distinct(),
                    memories = group.flatMap { it.memories },
                    goals = group.flatMap { it.goals },
                    alliedFamilyIds =
                        group.flatMap { it.alliedFamilyIds }.distinct(),
                    feudFamilyIds =
                        group.flatMap { it.feudFamilyIds }.distinct(),
                    headNpcId = base.headNpcId.ifBlank {
                        group.firstOrNull { it.headNpcId.isNotBlank() }
                            ?.headNpcId ?: ""
                    },
                    heirNpcId = base.heirNpcId.ifBlank {
                        group.firstOrNull { it.heirNpcId.isNotBlank() }
                            ?.heirNpcId ?: ""
                    },
                    heirName = base.heirName.ifBlank {
                        group.firstOrNull { it.heirName.isNotBlank() }
                            ?.heirName ?: ""
                    },
                    heirBornAge = if (base.heirBornAge >= 0) {
                        base.heirBornAge
                    } else {
                        group.firstOrNull { it.heirBornAge >= 0 }
                            ?.heirBornAge ?: -1
                    }
                )
            }
            .map { family ->
                val familyId = family.familyId.trim().take(MAX_ID_CHARS)
                val feud = sanitizeIdList(family.feudFamilyIds, AiTuning.MAX_FAMILIES)
                    .filter { it != familyId }
                val headId = family.headNpcId.trim().take(MAX_ID_CHARS)
                val heirId = family.heirNpcId.trim().take(MAX_ID_CHARS)
                family.copy(
                    familyId = familyId,
                    headNpcId = headId,
                    surname = family.surname.trim().take(MAX_NAME_CHARS),
                    regionId = canonicalRegionId(family.regionId) ?: "",
                    sectId = family.sectId.trim().take(MAX_ID_CHARS),
                    // Head/heir members are never capped away.
                    memberIds = sanitizeMemberIds(
                        family.memberIds, listOf(headId, heirId)
                    ),
                    heirNpcId = heirId,
                    heirName = family.heirName.trim().take(MAX_NAME_CHARS),
                    heirBornAge = family.heirBornAge.coerceIn(-1, MAX_AGE_STAMP),
                    doctrine = sanitizeAxes(family.doctrine),
                    stanceToPlayer = family.stanceToPlayer
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    honor = clampStat(family.honor),
                    resources = clampStat(family.resources),
                    cohesion = clampStat(family.cohesion),
                    reputation = family.reputation
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    memories = sanitizeMemories(
                        family.memories, AiTuning.MAX_FAMILY_MEMORIES
                    ),
                    goals = sanitizeGoals(family.goals),
                    // Feud wins over alliance: a house cannot be both.
                    alliedFamilyIds = sanitizeIdList(
                        family.alliedFamilyIds, AiTuning.MAX_FAMILIES
                    ).filter { it != familyId && it !in feud },
                    feudFamilyIds = feud,
                    lastMove = sanitizeVocab(family.lastMove),
                    lastMoveAge = family.lastMoveAge.coerceIn(-1, MAX_AGE_STAMP),
                    moveCooldowns = sanitizeVocabCooldowns(family.moveCooldowns),
                    foundedAge = family.foundedAge.coerceIn(0, MAX_AGE_STAMP),
                    dormantYears = family.dormantYears.coerceIn(0, MAX_DORMANT_YEARS)
                )
            }
        fun protectionRank(family: FamilyAgentState): Int = when {
            family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID -> 5
            family.headNpcId in spouseIds ||
                family.heirNpcId in spouseIds ||
                family.memberIds.any { it in spouseIds } -> 4
            FamilyAiSupport.PLAYER_FAMILY_ID in family.feudFamilyIds -> 3
            family.memories.any {
                it.salience >= 40 && it.valence <= -30
            } -> 2
            FamilyAiSupport.PLAYER_FAMILY_ID in family.alliedFamilyIds ||
                (family.heirName.isNotBlank() &&
                    family.heirBornAge >= 0) -> 1
            else -> 0
        }
        val capped = if (cleaned.size <= AiTuning.MAX_FAMILIES) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<FamilyAgentState> { protectionRank(it) }
                    .thenByDescending {
                        it.resources + it.honor + it.cohesion +
                            kotlin.math.abs(it.stanceToPlayer) +
                            it.memories.sumOf { memory -> memory.salience } / 2
                    }.thenBy { it.familyId }
            ).take(AiTuning.MAX_FAMILIES)
        }
        val keptIds = capped.map { it.familyId }.toSet()
        val evicted = cleaned.filter { it.familyId !in keptIds }
        val reciprocalCleaned = FamilyAiSupport.cleanReciprocal(
            capped, evicted.map { it.familyId }.toSet()
        )
        val tombstones = evicted.sortedBy { it.familyId }.map { family ->
            FamilyAiSupport.evictionTombstone(
                character.currentAge, family
            )
        }
        return reciprocalCleaned.sortedBy { it.familyId } to tombstones
    }

    /** Member ids capped with priority ids (head/heir) always kept. */
    private fun sanitizeMemberIds(
        ids: List<String>,
        priorityIds: List<String>
    ): List<String> {
        val distinct = ids.map { it.trim().take(MAX_ID_CHARS) }
            .filter { it.isNotEmpty() }
            .distinct()
        if (distinct.size <= AiTuning.MAX_FAMILY_MEMBERS) {
            return distinct.sorted()
        }
        val priority = priorityIds.filter { it in distinct }
        val rest = (distinct - priority.toSet()).sorted()
        return (priority + rest.take(
            AiTuning.MAX_FAMILY_MEMBERS - priority.size
        )).sorted()
    }

    /**
     * Kin links: canonicalize + merge duplicates (including legacy
     * virtual-heir ids for the same house) before the cap; unmatured
     * promises, head/heir links and player children survive first.
     */
    private fun sanitizeKinLinks(
        links: List<KinLink>,
        families: List<FamilyAgentState> = emptyList()
    ): List<KinLink> {
        val headHeirIds = families
            .flatMap { listOf(it.headNpcId, it.heirNpcId) }
            .filter { it.isNotBlank() }.toSet()
        val mergedById = links
            .filter { it.npcId.isNotBlank() }
            .groupBy { it.npcId.trim().take(MAX_ID_CHARS) }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<KinLink> { it.inheritedDeedIds.size }
                        .thenBy { it.parentNpcIds.size }
                )!!
                base.copy(
                    parentNpcIds = group.flatMap { it.parentNpcIds }
                        .distinct(),
                    inheritedDeedIds =
                        group.flatMap { it.inheritedDeedIds }.distinct(),
                    familyId = base.familyId.ifBlank {
                        group.firstOrNull { it.familyId.isNotBlank() }
                            ?.familyId ?: ""
                    },
                    maturedAge = group.map { it.maturedAge }
                        .filter { it >= 0 }.minOrNull() ?: -1
                )
            }
        // One virtual-heir promise per house: legacy heir:<head> and
        // stable heir:<familyId> merge into the stable id.
        val virtualByFamily = mergedById
            .filter { it.npcId.startsWith("heir:") && it.familyId.isNotBlank() }
            .groupBy { it.familyId }
        val mergedVirtualIds = mutableSetOf<String>()
        val merged = mergedById.mapNotNull { link ->
            val group = virtualByFamily[link.familyId]
            if (!link.npcId.startsWith("heir:") || group == null ||
                group.size <= 1
            ) {
                link
            } else if (!mergedVirtualIds.add(link.familyId)) {
                null
            } else {
                link.copy(
                    npcId = FamilyAiSupport.virtualHeirId(link.familyId),
                    parentNpcIds = group.flatMap { it.parentNpcIds }
                        .distinct(),
                    inheritedDeedIds =
                        group.flatMap { it.inheritedDeedIds }.distinct(),
                    maturedAge = group.map { it.maturedAge }
                        .filter { it >= 0 }.minOrNull() ?: -1
                )
            }
        }
        val cleaned = merged.map { link ->
            link.copy(
                npcId = link.npcId.trim().take(MAX_ID_CHARS),
                familyId = link.familyId.trim().take(MAX_ID_CHARS),
                parentNpcIds = sanitizeIdList(link.parentNpcIds, MAX_PARENTS)
                    .filter { it != link.npcId.trim().take(MAX_ID_CHARS) },
                inheritedDeedIds = sanitizeIdList(
                    link.inheritedDeedIds, MAX_INHERITED_DEEDS
                ),
                maturedAge = link.maturedAge.coerceIn(-1, MAX_AGE_STAMP)
            )
        }
        val capped = if (cleaned.size <= AiTuning.MAX_KIN_LINKS) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareBy<KinLink> { it.maturedAge >= 0 }
                    .thenByDescending {
                        it.npcId in headHeirIds ||
                            "player" in it.parentNpcIds ||
                            it.npcId.startsWith("heir:")
                    }
                    .thenByDescending { it.inheritedDeedIds.size }
                    .thenBy { it.npcId }
            ).take(AiTuning.MAX_KIN_LINKS)
        }
        return capped.sortedBy { it.npcId }
    }

    // -------------------------------------------------- Phase 2: markets

    private fun sanitizeMarkets(markets: List<MarketState>): List<MarketState> {
        val cleaned = markets
            .mapNotNull { market ->
                // A market in an unknown region has no canonical home.
                val region = canonicalRegionId(market.regionId) ?: return@mapNotNull null
                market.copy(regionId = region)
            }
            .groupBy { it.regionId }
            .values
            .map { group ->
                group.maxWithOrNull(
                    compareBy<MarketState> { it.lastTickAge }
                        .thenBy { it.priceIndex.size }
                )!!
            }
            .map { market ->
                market.copy(
                    priceIndex = sanitizeCommodityMap(market.priceIndex) { value ->
                        value.coerceIn(
                            AiTuning.PRICE_INDEX_MIN_PERMILLE,
                            AiTuning.PRICE_INDEX_MAX_PERMILLE
                        )
                    },
                    supply = sanitizeCommodityMap(market.supply) { clampStat(it) },
                    demand = sanitizeCommodityMap(market.demand) { clampStat(it) },
                    routeSafety = clampStat(market.routeSafety),
                    controllingSectId = market.controllingSectId.trim()
                        .take(MAX_ID_CHARS),
                    taxPercent = market.taxPercent
                        .coerceIn(0, AiTuning.MARKET_TAX_MAX_PERCENT),
                    shockYearsLeft = market.shockYearsLeft.coerceIn(0, MAX_SHOCK_YEARS),
                    lastTickAge = market.lastTickAge.coerceIn(-1, MAX_AGE_STAMP)
                )
            }
        return cleaned.sortedBy { it.regionId }.take(AiTuning.MAX_MARKETS)
    }

    /**
     * Commodity-keyed maps: known and future commodity names alike are
     * kept (string vocabulary), normalized to uppercase, values clamped
     * by [clamp], at most [MAX_COMMODITY_KEYS] entries, keys sorted.
     */
    private fun sanitizeCommodityMap(
        map: Map<String, Int>,
        clamp: (Int) -> Int
    ): Map<String, Int> =
        map.entries
            .map { sanitizeVocab(it.key) to clamp(it.value) }
            .filter { it.first.isNotEmpty() }
            .groupBy { it.first }
            .map { (key, values) -> key to values.maxOf { it.second } }
            .sortedBy { it.first }
            .take(MAX_COMMODITY_KEYS)
            .toMap()

    // ------------------------------------------------------ Phase 2: law

    private fun sanitizeWanted(wanted: List<WantedRecord>): List<WantedRecord> {
        val cleaned = wanted
            .mapNotNull { record ->
                val region = canonicalRegionId(record.regionId)
                    ?: return@mapNotNull null
                if (record.authorityId.isBlank()) return@mapNotNull null
                record.copy(regionId = region)
            }
            .groupBy { it.regionId to it.authorityId.trim().take(MAX_ID_CHARS) }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<WantedRecord> { it.heat }
                        .thenBy { it.bountySilver }
                        .thenBy { it.evidence }
                )!!
                base.copy(
                    heat = group.maxOf { it.heat },
                    bountySilver = group.maxOf { it.bountySilver },
                    evidence = group.maxOf { it.evidence },
                    investigation = group.maxOf { it.investigation },
                    safeHaven = group.any { it.safeHaven }
                )
            }
            .map { record ->
                record.copy(
                    authorityId = record.authorityId.trim().take(MAX_ID_CHARS),
                    heat = clampStat(record.heat),
                    bountySilver = record.bountySilver
                        .coerceIn(0L, MAX_BOUNTY_SILVER),
                    evidence = clampStat(record.evidence),
                    investigation = clampStat(record.investigation),
                    lastCrimeAge = record.lastCrimeAge.coerceIn(-1, MAX_AGE_STAMP),
                    statuteAge = record.statuteAge.coerceIn(-1, MAX_AGE_STAMP),
                    status = sanitizeVocab(record.status).ifBlank { "COLD" }
                )
            }
        val capped = if (cleaned.size <= AiTuning.MAX_WANTED_RECORDS) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<WantedRecord> { it.heat }
                    .thenByDescending { it.bountySilver }
                    .thenBy { it.regionId }
                    .thenBy { it.authorityId }
            ).take(AiTuning.MAX_WANTED_RECORDS)
        }
        return capped.sortedWith(compareBy({ it.regionId }, { it.authorityId }))
    }

    private fun sanitizeCrimeCases(
        cases: List<CrimeCase>,
        pendingDeedIds: Set<String> = emptySet()
    ): List<CrimeCase> {
        val cleaned = cases
            .filter { it.deedId.isNotBlank() }
            .groupBy { it.deedId.trim().take(MAX_ID_CHARS) }
            .values
            .map { group ->
                // An open duplicate wins over a resolved one.
                val base = group.maxWithOrNull(
                    compareBy<CrimeCase> { !it.resolved }
                        .thenBy { it.severity }
                        .thenBy { it.evidence }
                        .thenBy { it.witnessCount }
                )!!
                base.copy(
                    severity = group.maxOf { it.severity },
                    evidence = group.maxOf { it.evidence },
                    witnessCount = group.maxOf { it.witnessCount },
                    resolved = group.all { it.resolved }
                )
            }
            .map { case ->
                case.copy(
                    deedId = case.deedId.trim().take(MAX_ID_CHARS),
                    // History is kept even when the place is unrecorded.
                    regionId = canonicalRegionId(case.regionId) ?: "",
                    authorityId = case.authorityId.trim().take(MAX_ID_CHARS),
                    severity = clampStat(case.severity),
                    evidence = clampStat(case.evidence),
                    witnessCount = case.witnessCount.coerceIn(0, MAX_WITNESSES_PER_DEED),
                    openedAge = case.openedAge.coerceIn(0, MAX_AGE_STAMP),
                    statuteAge = case.statuteAge.coerceIn(-1, MAX_AGE_STAMP)
                )
            }
        val capped = if (cleaned.size <= AiTuning.MAX_CRIME_CASES) {
            cleaned
        } else {
            // Open cases (pending-consequence and grave first)
            // survive before resolved history.
            cleaned.sortedWith(
                compareBy<CrimeCase> { it.resolved }
                    .thenByDescending { it.deedId in pendingDeedIds }
                    .thenByDescending { it.severity }
                    .thenBy { it.deedId }
            ).take(AiTuning.MAX_CRIME_CASES)
        }
        return capped.sortedWith(compareBy({ it.openedAge }, { it.deedId }))
    }

    // ------------------------------------------- Phase 3: world state
    //
    // Same rules as Phase 2: canonical region or the entry has no
    // home (history entries are the exception — kept with regionId
    // "" like crime cases), String-vocabulary kinds whitelisted,
    // every scale clamped, duplicates resolved deterministically,
    // caps enforced, output sorted. An old save (no Phase 3 fields)
    // sanitizes to empty lists + the default era untouched.
    // History / era / disaster start ages may be negative (heir
    // rebase: before the heir's birth), so they clamp to
    // -MAX_AGE_STAMP..MAX_AGE_STAMP instead of 0..MAX_AGE_STAMP.

    /**
     * One territory per canonical region; an unknown region drops,
     * a legacy name canonicalizes, and on a canonical duplicate the
     * first entry in the stored list wins.
     */
    private fun sanitizeTerritories(
        territories: List<TerritoryState>
    ): List<TerritoryState> {
        val seen = mutableSetOf<String>()
        val cleaned = territories.mapNotNull { territory ->
            val region = canonicalRegionId(territory.regionId)
                ?: return@mapNotNull null
            if (!seen.add(region)) return@mapNotNull null
            val controller = territory.controllerSectId.trim()
                .take(MAX_ID_CHARS)
            territory.copy(
                regionId = region,
                controllerSectId = controller,
                // Unclaimed land: no hold, nothing to contest.
                control = if (controller.isEmpty()) {
                    0
                } else {
                    clampStat(territory.control)
                },
                // A sect cannot contest its own hold.
                contestedBySectId = if (controller.isEmpty()) {
                    ""
                } else {
                    territory.contestedBySectId.trim()
                        .take(MAX_ID_CHARS)
                        .takeIf { it != controller } ?: ""
                },
                warExhaustion = clampStat(territory.warExhaustion),
                truceUntilAge = territory.truceUntilAge
                    .coerceIn(-1, MAX_AGE_STAMP),
                truceSettledAge = territory.truceSettledAge
                    .coerceIn(-1, MAX_AGE_STAMP),
                lastChangeAge = territory.lastChangeAge
                    .coerceIn(-1, MAX_AGE_STAMP),
                safety = clampStat(territory.safety),
                lawStrictness = clampStat(territory.lawStrictness)
            )
        }
        return cleaned.sortedBy { it.regionId }
            .take(AiTuning.MAX_TERRITORIES)
    }

    /**
     * Active disasters: blank id drops (no identity to record);
     * unknown region or unknown kind drops WITH a DISASTER_ENDED
     * line (returned second, for the caller to append); an unknown
     * phase converts to WARNING with a full forewarning year still
     * to run (yearsLeft FOREWARN+1, forewarnedAge = current age —
     * DisasterEngine records the forewarning on its tick).
     * Duplicate ids keep the first entry (same disaster, documented
     * dedupe). Over the cap, the gravest disasters survive and the
     * excess drops with ended lines like the rest.
     */
    private fun sanitizeDisasters(
        disasters: List<DisasterState>,
        currentAge: Int
    ): Pair<List<DisasterState>, List<DisasterState>> {
        val seen = mutableSetOf<String>()
        val dropped = mutableListOf<DisasterState>()
        val cleaned = disasters.mapNotNull { disaster ->
            val id = disaster.id.trim().take(MAX_ID_CHARS)
            if (id.isEmpty() || !seen.add(id)) return@mapNotNull null
            val region = canonicalRegionId(disaster.regionId)
            val kind = sanitizeVocab(disaster.kind)
            if (region == null || kind !in disasterKindNames) {
                dropped += disaster.copy(id = id)
                return@mapNotNull null
            }
            val phase = sanitizeVocab(disaster.phase)
                .takeIf { it in disasterPhaseNames }
            disaster.copy(
                id = id,
                kind = kind,
                regionId = region,
                severity = clampStat(disaster.severity),
                phase = phase ?: "WARNING",
                startedAge = disaster.startedAge
                    .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP),
                yearsLeft = if (phase == null) {
                    AiTuning.DISASTER_FOREWARN_YEARS + 1
                } else {
                    disaster.yearsLeft
                        .coerceIn(0, MAX_DISASTER_YEARS_LEFT)
                },
                forewarnedAge = if (phase == null) {
                    currentAge.coerceIn(0, MAX_AGE_STAMP)
                } else {
                    disaster.forewarnedAge
                        .coerceIn(-1, MAX_AGE_STAMP)
                }
            )
        }
        val capped = if (cleaned.size <= AiTuning.MAX_ACTIVE_DISASTERS) {
            cleaned
        } else {
            val ranked = cleaned.sortedWith(
                compareByDescending<DisasterState> { it.severity }
                    .thenBy { it.startedAge }
                    .thenBy { it.id }
            )
            dropped += ranked.drop(AiTuning.MAX_ACTIVE_DISASTERS)
            ranked.take(AiTuning.MAX_ACTIVE_DISASTERS)
        }
        return capped.sortedWith(
            compareBy({ it.startedAge }, { it.id })
        ) to dropped.sortedWith(compareBy({ it.regionId }, { it.id }))
    }

    /**
     * One population entry per canonical region, first wins.
     * Regions whose disaster was dropped this pass take the
     * post-disaster cooldown stamp, matching the ended line.
     */
    private fun sanitizePopulations(
        populations: List<RegionPopulation>,
        droppedCooldownRegions: Set<String> = emptySet(),
        currentAge: Int = 0
    ): List<RegionPopulation> {
        val seen = mutableSetOf<String>()
        val cleaned = populations.mapNotNull { population ->
            val region = canonicalRegionId(population.regionId)
                ?: return@mapNotNull null
            if (!seen.add(region)) return@mapNotNull null
            population.copy(
                regionId = region,
                populationIndex = population.populationIndex.coerceIn(
                    AiTuning.POPULATION_INDEX_MIN,
                    AiTuning.POPULATION_INDEX_MAX
                ),
                prosperity = clampStat(population.prosperity),
                lastMigrationAge = population.lastMigrationAge
                    .coerceIn(-100, MAX_AGE_STAMP),
                disasterCooldownUntilAge = maxOf(
                    population.disasterCooldownUntilAge
                        .coerceIn(-1, MAX_AGE_STAMP),
                    if (region in droppedCooldownRegions) {
                        (currentAge + DisasterEngine.COOLDOWN_YEARS)
                            .coerceAtMost(MAX_AGE_STAMP)
                    } else {
                        -1
                    }
                )
            )
        }
        return cleaned.sortedBy { it.regionId }
            .take(AiTuning.MAX_POPULATIONS)
    }

    /**
     * The current era: an unknown kind reads as PROSPERITY (the
     * default temper) rather than dropping the era outright. An
     * end scheduled before the start RESCHEDULES to
     * startedAge + ERA_MIN_YEARS, preserving the era's identity
     * (kind, nameSeed, indices) — unscheduling to -1 would make
     * EraEngine reseed a different era over the recorded one.
     */
    private fun sanitizeEra(era: EraState): EraState {
        val startedAge = era.startedAge
            .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP)
        val endsAge = era.endsAge.coerceIn(-1, MAX_AGE_STAMP)
        return era.copy(
            kind = sanitizeVocab(era.kind)
                .takeIf { it in eraKindNames } ?: "PROSPERITY",
            startedAge = startedAge,
            endsAge = if (endsAge >= 0 && endsAge < startedAge) {
                (startedAge + AiTuning.ERA_MIN_YEARS)
                    .coerceAtMost(MAX_AGE_STAMP)
            } else {
                endsAge
            },
            turmoilIndex = clampStat(era.turmoilIndex),
            prosperityIndex = clampStat(era.prosperityIndex)
        )
    }

    /**
     * Finished eras: unknown kind drops the record (rewriting it as
     * PROSPERITY would falsify history), exact duplicates collapse,
     * and over the cap the most recently ended eras survive.
     */
    private fun sanitizeEraHistory(
        history: List<EraRecord>
    ): List<EraRecord> {
        val cleaned = history.mapNotNull { record ->
            val kind = sanitizeVocab(record.kind)
            if (kind !in eraKindNames) return@mapNotNull null
            record.copy(
                kind = kind,
                startedAge = record.startedAge
                    .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP),
                endedAge = record.endedAge
                    .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP)
            )
        }.distinctBy {
            listOf(it.kind, it.startedAge, it.endedAge, it.nameSeed)
        }
        val capped = if (cleaned.size <= AiTuning.MAX_ERA_HISTORY) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<EraRecord> { it.endedAge }
                    .thenByDescending { it.startedAge }
                    .thenBy { it.kind }
                    .thenBy { it.nameSeed }
            ).take(AiTuning.MAX_ERA_HISTORY)
        }
        return capped.sortedWith(
            compareBy(
                { it.startedAge }, { it.endedAge },
                { it.kind }, { it.nameSeed }
            )
        )
    }

    /**
     * World history: an entry with no text in any language drops
     * (chronicle rule); region canonicalizes or reads "" (history
     * is kept even when the place is unrecorded); kind is free
     * vocabulary, eraKind whitelisted or "". Prune is
     * importance-aware: importance 3 (permanent) first, then 2,
     * then 1, newest first inside each band, so a flood of tavern
     * talk can never evict the entries that must survive.
     */
    private fun sanitizeWorldHistory(
        entries: List<WorldHistoryEntry>
    ): List<WorldHistoryEntry> {
        val cleaned = entries
            .filter {
                it.textEn.isNotBlank() || it.textAr.isNotBlank() ||
                    it.textZh.isNotBlank()
            }
            .map { entry ->
                entry.copy(
                    age = entry.age
                        .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP),
                    kind = sanitizeVocab(entry.kind),
                    regionId = canonicalRegionId(entry.regionId) ?: "",
                    actorId = entry.actorId.trim().take(MAX_ID_CHARS),
                    eraKind = sanitizeVocab(entry.eraKind)
                        .takeIf { it in eraKindNames } ?: "",
                    textEn = entry.textEn.take(MAX_TEXT_CHARS),
                    textAr = entry.textAr.take(MAX_TEXT_CHARS),
                    textZh = entry.textZh.take(MAX_TEXT_CHARS),
                    importance = entry.importance.coerceIn(1, 3)
                )
            }
            .distinctBy {
                listOf(
                    it.age, it.kind, it.regionId, it.actorId, it.textEn
                )
            }
        val capped = if (cleaned.size <= AiTuning.MAX_WORLD_HISTORY) {
            cleaned
        } else {
            cleaned.sortedWith(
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

    /**
     * Migrations: both ends must canonicalize to different regions
     * (a move within one region is not a migration); exact
     * duplicates collapse; over the cap the newest survive.
     */
    private fun sanitizeMigrations(
        migrations: List<MigrationRecord>
    ): List<MigrationRecord> {
        val cleaned = migrations.mapNotNull { migration ->
            val from = canonicalRegionId(migration.fromRegionId)
                ?: return@mapNotNull null
            val to = canonicalRegionId(migration.toRegionId)
                ?: return@mapNotNull null
            if (from == to) return@mapNotNull null
            migration.copy(
                age = migration.age
                    .coerceIn(-MAX_AGE_STAMP, MAX_AGE_STAMP),
                fromRegionId = from,
                toRegionId = to,
                familyId = migration.familyId.trim().take(MAX_ID_CHARS),
                households = migration.households
                    .coerceIn(0, MAX_MIGRATION_HOUSEHOLDS),
                reason = sanitizeVocab(migration.reason)
            )
        }.distinctBy {
            listOf(
                it.age, it.fromRegionId, it.toRegionId,
                it.familyId, it.households, it.reason
            )
        }
        val capped = if (cleaned.size <= AiTuning.MAX_MIGRATIONS) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<MigrationRecord> { it.age }
                    .thenBy { it.fromRegionId }
                    .thenBy { it.toRegionId }
                    .thenBy { it.familyId }
                    .thenByDescending { it.households }
                    .thenBy { it.reason }
            ).take(AiTuning.MAX_MIGRATIONS)
        }
        return capped.sortedWith(
            compareBy(
                { it.age }, { it.fromRegionId }, { it.toRegionId },
                { it.familyId }, { it.households }, { it.reason }
            )
        )
    }

    /** Trimmed, de-duplicated, sorted id list, capped at [cap]. */
    private fun sanitizeIdList(ids: List<String>, cap: Int): List<String> =
        ids.map { it.trim().take(MAX_ID_CHARS) }
            .filter { it.isNotEmpty() }
            .distinct().sorted()
            .take(cap)

    /**
     * String-vocabulary value (move kind / status / commodity name):
     * uppercased, restricted to [A-Z0-9_], length-capped. Unknown
     * future values survive; junk collapses to empty.
     */
    private fun sanitizeVocab(raw: String): String =
        raw.trim().uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' || it == '_' }
            .take(MAX_VOCAB_CHARS)

    /** Cooldown map over a string vocabulary (future moves survive). */
    private fun sanitizeVocabCooldowns(
        cooldowns: Map<String, Int>
    ): Map<String, Int> =
        cooldowns.entries
            .map { sanitizeVocab(it.key) to it.value.coerceIn(0, MAX_AGE_STAMP) }
            .filter { it.first.isNotEmpty() }
            .groupBy { it.first }
            .map { (key, values) -> key to values.maxOf { it.second } }
            .sortedBy { it.first }
            .take(MAX_COOLDOWN_KEYS)
            .toMap()

    // --------------------------------------------------------------- helpers

    private fun sanitizeAxes(axes: Map<String, Int>): Map<String, Int> =
        axes.entries
            .filter { it.key in axisNames }
            .sortedBy { it.key }
            .associate { it.key to clampStat(it.value) }

    private fun sanitizeCooldowns(
        cooldowns: Map<String, Int>,
        knownNames: Set<String>
    ): Map<String, Int> =
        cooldowns.entries
            .filter { it.key in knownNames }
            .sortedBy { it.key }
            .associate { it.key to it.value.coerceIn(0, MAX_AGE_STAMP) }

    /** Age-stamp maps: keep the most recent [cap] entries, keys sorted. */
    private fun sanitizeAgeMap(stamps: Map<String, Int>, cap: Int): Map<String, Int> {
        val cleaned = stamps.entries
            .filter { it.key.isNotBlank() }
            .map { it.key.trim() to it.value.coerceIn(-100, MAX_AGE_STAMP) }
        val kept = if (cleaned.size <= cap) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }
            ).take(cap)
        }
        return kept.sortedBy { it.first }.toMap()
    }

    private fun clampStat(value: Int): Int =
        value.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)

    private const val MAX_AGE_STAMP = 1000
    private const val MAX_DORMANT_YEARS = 30
    private const val MAX_WITNESSES_PER_DEED = 12
    private const val MAX_DEFERRALS_STORED = 10
    private const val MAX_DIPLOMACY_PAIRS = 45
    private const val MAX_CATEGORY_STAMPS = 24
    private const val MAX_TEMPLATE_STAMPS = 32
    private const val MAX_QUIET_YEARS = 50
    private const val MAX_ID_CHARS = 80
    private const val MAX_NAME_CHARS = 80
    private const val MAX_VOCAB_CHARS = 64
    private const val MAX_PARENTS = 4
    private const val MAX_INHERITED_DEEDS = 12
    private const val MAX_COMMODITY_KEYS = 8
    private const val MAX_COOLDOWN_KEYS = 32
    private const val MAX_SHOCK_YEARS = 10
    private const val MAX_BOUNTY_SILVER = 10_000_000L
    private const val MAX_DISASTER_YEARS_LEFT = 20
    private const val MAX_MIGRATION_HOUSEHOLDS = 10_000
    private const val MAX_TEXT_CHARS = 300
}
