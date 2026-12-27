package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.LifeLogEntry
import com.example.data.model.PersonalityAxis
import com.example.data.model.RegionId
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.SectMoveKind
import kotlin.math.abs

/**
 * Sect brain (AI Phase 1, WP-B): every catalog sect is a persistent agent
 * with a doctrine, slow institutional stats, a diplomacy matrix, and one
 * utility-scored strategic move per year.
 *
 * Contracts: [SectAgentState] / [SectMoveKind] (AiAgentModels),
 * [AiCoreState.diplomacy] + [AiCoreState.chronicle] (AiLedgerModels),
 * weights/caps in [AiTuning]. This engine only writes
 * `character.expansion.ai.sectAgents`, `.diplomacy`, `.chronicle`,
 * `.lastTickAge`, plus player sect standing through
 * [LivingWorldEngine.shiftSectStanding] and at most one life-log line.
 * It never touches NPC agents, deeds, director, or scheduled consequences.
 *
 * Determinism: pure Character -> Character. All iteration is sorted by
 * sect id / pair key, and the caller's [SeededRNG] is only ever forked
 * (never drawn from directly), so adding a roll here cannot reshuffle
 * other systems and the same seed + catalog replays the same politics.
 *
 * Diplomacy is symmetric by construction: one entry per unordered pair,
 * key "sectA|sectB" with ids sorted, value -100..100. Baselines come from
 * the catalog: declared allies +40, declared enemies -50 (enemy wins a
 * contradiction), everyone else 0. Each year every pair drifts
 * [AiTuning.DIPLOMACY_DRIFT_PER_YEAR] points back toward its baseline
 * before moves are chosen, so wars and alliances must be fed to last.
 *
 * Player effects are bounded: standing moves at most ±[MAX_STANDING_DELTA]
 * per sect per year (already applied via LivingWorldEngine — the deltas
 * in [AiSectEffects] are for reporting/UI, do NOT re-apply them), region
 * safety / prices are returned as clamped deltas for the caller to apply
 * to its own systems, and at most [AiTuning.SALIENT_SECT_MOVES_PER_YEAR]
 * chronicle entry surfaces (life log + [AiSectEffects.surfaced]) per year.
 */

/** One sect move actually made this year (all moves, not only surfaced). */
data class SectMoveRecord(
    val sectId: String,
    val kind: SectMoveKind,
    /** Target sectId, "player", or "" for inward moves. */
    val targetId: String = "",
    /** Winning utility score before the move was applied. */
    val utility: Double = 0.0,
    /** 0 = routine, 3 = shakes the Jianghu (war). */
    val importance: Int = 0
)

/**
 * Bounded side effects of one sect tick, for the caller/UI.
 * [standingDeltas] are ALREADY applied to the returned character through
 * [LivingWorldEngine.shiftSectStanding]; [regionSafetyDelta] and
 * [priceDeltaPercent] are NOT applied anywhere yet — the caller folds
 * them into region/market systems. [recruitmentOpen] lists sects openly
 * recruiting (or courting the player) this year, sorted.
 */
data class AiSectEffects(
    /** New chronicle entries this year (importance >= 2 only), in order. */
    val chronicle: List<ChronicleEntry> = emptyList(),
    /** The single entry surfaced to the player, if any (<= 1/year). */
    val surfaced: ChronicleEntry? = null,
    /** sectId -> standing delta already applied, each within ±10. */
    val standingDeltas: Map<String, Int> = emptyMap(),
    /** -10..10; negative = roads/markets near the player grow dangerous. */
    val regionSafetyDelta: Int = 0,
    /** -10..15; positive = prices rise (war, taxes, tournament crowds). */
    val priceDeltaPercent: Int = 0,
    /** Sect ids openly recruiting this year, sorted, unique. */
    val recruitmentOpen: List<String> = emptyList(),
    /** Every move made this year, in sorted sect order. */
    val moves: List<SectMoveRecord> = emptyList()
)

/** Result of one yearly sect tick: the new character plus its effects. */
data class SectTickResult(
    val character: Character,
    val effects: AiSectEffects = AiSectEffects()
)

class SectAgentEngine(
    private val livingWorld: LivingWorldEngine = LivingWorldEngine()
) {

    // ------------------------------------------------------------ public API

    /**
     * Seeds any missing sect agents + diplomacy pairs from [allSects]
     * (sorted, de-duplicated, capped at [AiTuning.MAX_SECT_AGENTS]) and
     * sanitizes existing ones. Existing agents keep their stats/doctrine;
     * only missing axes/pairs are filled, so this is idempotent and safe
     * to call every year (old saves seed on first tick). Empty catalog or
     * a dead character returns the input unchanged.
     */
    fun ensureSeeded(character: Character, allSects: List<SectInfo>, rng: SeededRNG): Character {
        val catalog = catalogOf(allSects)
        if (catalog.isEmpty() || !character.isAlive) return character
        val ai = character.expansion.ai
        val seededAgents = seedAgents(character, catalog, ai.sectAgents, rng)
        val seededDiplomacy = seedDiplomacy(catalog, ai.diplomacy)
        // A partial catalog (< MAX_SECT_AGENTS, e.g. a content pack that
        // failed to load fully) must not delete the other sects'
        // agents/diplomacy; only a verified-complete catalog prunes.
        val completeCatalog = catalog.size >= AiTuning.MAX_SECT_AGENTS
        val agents = if (completeCatalog) {
            seededAgents
        } else {
            val catalogIds = catalog.map { it.id }.toSet()
            (seededAgents + ai.sectAgents.filter {
                it.sectId.isNotBlank() && it.sectId !in catalogIds
            }.distinctBy { it.sectId })
                .take(AiTuning.MAX_SECT_AGENTS)
                .sortedBy { it.sectId }
        }
        val diplomacy = if (completeCatalog) {
            seededDiplomacy
        } else {
            val catalogIds = catalog.map { it.id }.toSet()
            val preserved = ai.diplomacy.filterKeys { key ->
                val parts = key.split("|")
                parts.size == 2 && parts.any { it !in catalogIds }
            }
            (preserved + seededDiplomacy).toSortedMap()
        }
        if (agents == ai.sectAgents && diplomacy == ai.diplomacy) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(sectAgents = agents, diplomacy = diplomacy)
            )
        )
    }

    /**
     * One year of sect politics: seed if needed, drift diplomacy toward
     * baselines, resolve ongoing wars, then each sect (sorted by id)
     * makes one utility-scored move subject to cooldowns. Pure: the
     * input character is never mutated.
     */
    fun tickYear(character: Character, allSects: List<SectInfo>, rng: SeededRNG): SectTickResult {
        val catalog = catalogOf(allSects)
        if (catalog.isEmpty() || !character.isAlive) return SectTickResult(character)
        val age = character.currentAge
        val yearRng = rng.fork("sect-agents-$age")
        val seeded = ensureSeeded(character, catalog, rng.fork("sect-seed"))
        val byId = catalog.associateBy { it.id }

        val agents = seeded.expansion.ai.sectAgents.associateBy { it.sectId }.toMutableMap()
        val diplomacy = seeded.expansion.ai.diplomacy.toMutableMap()
        val fx = EffectsBuilder(character)

        driftDiplomacy(catalog, diplomacy)
        updatePlayerAttention(character, agents)
        resolveOngoingWars(catalog, agents, diplomacy, yearRng, age, fx)

        for (sect in catalog) {
            val agent = agents.getValue(sect.id)
            val moveRng = yearRng.fork("sect-$age-${sect.id}")
            val choice = chooseMove(character, sect, agent, catalog, agents, diplomacy, moveRng)
            applyMove(character, sect, choice, byId, agents, diplomacy, moveRng, age, fx)
        }

        val effects = fx.build()
        val ai = seeded.expansion.ai
        var result = seeded.copy(
            expansion = seeded.expansion.copy(
                ai = ai.copy(
                    sectAgents = agents.values.sortedBy { it.sectId },
                    diplomacy = diplomacy.toSortedMap(),
                    // Importance-first via the chronicle engine.
                    chronicle = effects.chronicle.fold(ai.chronicle) { acc, entry ->
                        ChronicleEngine.appendEntry(acc, entry)
                    },
                    lastTickAge = age
                )
            )
        )
        // Standing deltas go through the living-world layer so its
        // memory text / clamping / drift rules stay the single source.
        for ((sectId, delta, memory) in fx.standingApplications) {
            result = livingWorld.shiftSectStanding(
                result, sectId, delta, memory.first, memory.second, memory.third
            )
        }
        val surfaced = effects.surfaced
        if (surfaced != null && age >= 6) {
            result = result.copy(
                lifeLog = (listOf(
                    LifeLogEntry(
                        age = age,
                        textEn = "Jianghu news: ${surfaced.textEn}",
                        textAr = "أخبار الجيانغهو: ${surfaced.textAr}",
                        textZh = "江湖消息：${surfaced.textZh}"
                    )
                ) + result.lifeLog).take(MAX_LIFE_LOG)
            )
        }
        return SectTickResult(result, effects)
    }

    // ------------------------------------------------------------- diplomacy

    /** Canonical diplomacy key: ids sorted, joined with "|". */
    fun diplomacyKey(a: String, b: String): String =
        if (a <= b) "$a|$b" else "$b|$a"

    /** Catalog baseline: allies +40, enemies -50 (enemy wins), else 0. */
    fun baselineDiplomacy(a: SectInfo, b: SectInfo): Int = when {
        a.id == b.id -> 0
        b.id in a.enemies || a.id in b.enemies -> BASELINE_ENEMY
        b.id in a.allies || a.id in b.allies -> BASELINE_ALLY
        else -> 0
    }

    /** Symmetric read: argument order never matters; missing pair = 0. */
    fun diplomacyBetween(diplomacy: Map<String, Int>, a: String, b: String): Int =
        if (a == b) 0 else diplomacy[diplomacyKey(a, b)] ?: 0

    private fun seedDiplomacy(
        catalog: List<SectInfo>,
        existing: Map<String, Int>
    ): Map<String, Int> {
        val valid = catalog.map { it.id }.toSet()
        val out = sortedMapOf<String, Int>()
        // Keep existing values (canonicalizing unsorted keys; a canonical
        // key already present wins over a reversed duplicate).
        for ((key, value) in existing.entries.sortedBy { it.key }) {
            val parts = key.split("|")
            if (parts.size != 2) continue
            val (a, b) = parts
            if (a == b || a !in valid || b !in valid) continue
            val canonical = diplomacyKey(a, b)
            if (canonical !in out || key == canonical) {
                out[canonical] = value.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
            }
        }
        for (i in catalog.indices) {
            for (j in i + 1 until catalog.size) {
                val key = diplomacyKey(catalog[i].id, catalog[j].id)
                if (key !in out) out[key] = baselineDiplomacy(catalog[i], catalog[j])
            }
        }
        return out
    }

    private fun driftDiplomacy(catalog: List<SectInfo>, diplomacy: MutableMap<String, Int>) {
        for (i in catalog.indices) {
            for (j in i + 1 until catalog.size) {
                val key = diplomacyKey(catalog[i].id, catalog[j].id)
                val baseline = baselineDiplomacy(catalog[i], catalog[j])
                val current = diplomacy[key] ?: baseline
                val drift = AiTuning.DIPLOMACY_DRIFT_PER_YEAR
                diplomacy[key] = when {
                    current > baseline -> maxOf(baseline, current - drift)
                    current < baseline -> minOf(baseline, current + drift)
                    else -> current
                }.coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
            }
        }
    }

    private fun shiftDiplomacy(
        diplomacy: MutableMap<String, Int>, a: String, b: String, delta: Int
    ) {
        if (a == b) return
        val key = diplomacyKey(a, b)
        diplomacy[key] = ((diplomacy[key] ?: 0) + delta)
            .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
    }

    // ---------------------------------------------------------------- seeding

    private fun catalogOf(allSects: List<SectInfo>): List<SectInfo> =
        allSects.filter { it.id.isNotBlank() }
            .distinctBy { it.id }
            .sortedBy { it.id }
            .take(AiTuning.MAX_SECT_AGENTS)

    private fun seedAgents(
        character: Character,
        catalog: List<SectInfo>,
        existing: List<SectAgentState>,
        rng: SeededRNG
    ): List<SectAgentState> {
        val byId = existing.filter { it.sectId.isNotBlank() }
            .distinctBy { it.sectId }.associateBy { it.sectId }
        return catalog.map { sect ->
            val seeded = seedAgent(character, sect, rng.fork("sect-seed-${sect.id}"))
            val old = byId[sect.id] ?: return@map seeded
            // Preserve the living agent; fill only what an old save lacks.
            old.copy(
                doctrine = PersonalityAxis.entries.associate { axis ->
                    axis.name to (old.doctrine[axis.name] ?: seeded.doctrine.getValue(axis.name))
                        .coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
                }.toSortedMap(),
                ambitionTargetId = old.ambitionTargetId
                    .takeIf {
                        it != sect.id &&
                            (catalog.size < AiTuning.MAX_SECT_AGENTS ||
                                it in catalog.map { s -> s.id })
                    } ?: "",
                lastMove = old.lastMove
                    .takeIf { name -> SectMoveKind.entries.any { it.name == name } } ?: "",
                moveCooldowns = old.moveCooldowns
                    .filterKeys { name -> SectMoveKind.entries.any { it.name == name } }
                    .toSortedMap(),
                playerAttention = old.playerAttention.coerceIn(0, 100),
                power = old.power.coerceIn(0, 100),
                wealth = old.wealth.coerceIn(0, 100),
                aggression = old.aggression.coerceIn(0, 100),
                stability = old.stability.coerceIn(0, 100),
                influence = old.influence.coerceIn(0, 100)
            )
        }
    }

    private fun seedAgent(character: Character, sect: SectInfo, rng: SeededRNG): SectAgentState {
        val doctrine = doctrineFor(sect).mapValues { (_, v) ->
            (v + rng.nextInt(-6..6)).coerceIn(5, 95)
        }.toSortedMap()
        val allies = sect.allies.size
        val enemies = sect.enemies.size
        val orthodox = isOrthodox(sect)
        fun stat(base: Int) = (base + rng.nextInt(-5..5)).coerceIn(5, 95)
        val standing = character.expansion.livingWorld.sectStandings
            .firstOrNull { it.sectId == sect.id }?.standing ?: 0
        return SectAgentState(
            sectId = sect.id,
            doctrine = doctrine,
            ambitionTargetId = sect.enemies.sorted().firstOrNull() ?: "",
            playerAttention = when {
                character.sectId == sect.id -> 35
                else -> abs(standing) / 2
            }.coerceIn(0, 100),
            power = stat(42 + sect.reputationBonus + allies * 2),
            wealth = stat(30 + (sect.stipend / 2).toInt().coerceIn(0, 45)),
            aggression = stat((if (orthodox) 38 else 62) + enemies * 4 - allies * 2),
            stability = stat((if (orthodox) 68 else 52) + allies * 2 - enemies * 3),
            influence = stat(40 + sect.reputationBonus * 2 + allies * 3 - enemies)
        )
    }

    /** Institutional doctrine from the catalog `type` string. */
    private fun doctrineFor(sect: SectInfo): Map<String, Int> {
        val type = sect.type.lowercase()
        val orthodox = isOrthodox(sect)
        val axes = if (orthodox) {
            mutableMapOf(
                PersonalityAxis.AMBITION to 50, PersonalityAxis.COMPASSION to 70,
                PersonalityAxis.CUNNING to 45, PersonalityAxis.PRIDE to 55,
                PersonalityAxis.LOYALTY to 65, PersonalityAxis.VENGEANCE to 35,
                PersonalityAxis.GREED to 35
            )
        } else {
            mutableMapOf(
                PersonalityAxis.AMBITION to 70, PersonalityAxis.COMPASSION to 30,
                PersonalityAxis.CUNNING to 70, PersonalityAxis.PRIDE to 60,
                PersonalityAxis.LOYALTY to 45, PersonalityAxis.VENGEANCE to 60,
                PersonalityAxis.GREED to 60
            )
        }
        fun bump(axis: PersonalityAxis, delta: Int) {
            axes[axis] = ((axes[axis] ?: AiTuning.NEUTRAL_AXIS) + delta).coerceIn(5, 95)
        }
        when {
            "buddhist" in type -> { bump(PersonalityAxis.COMPASSION, 15); bump(PersonalityAxis.GREED, -15); bump(PersonalityAxis.VENGEANCE, -15) }
            "daoist" in type -> { bump(PersonalityAxis.AMBITION, -10); bump(PersonalityAxis.CUNNING, 10); bump(PersonalityAxis.PRIDE, -5) }
            "sword" in type -> { bump(PersonalityAxis.PRIDE, 15); bump(PersonalityAxis.AMBITION, 10) }
            "fist" in type -> { bump(PersonalityAxis.PRIDE, 10); bump(PersonalityAxis.LOYALTY, 5); bump(PersonalityAxis.CUNNING, -10) }
            "medicine" in type -> { bump(PersonalityAxis.COMPASSION, 15); bump(PersonalityAxis.GREED, -5); bump(PersonalityAxis.AMBITION, -5) }
            "lotus" in type -> { bump(PersonalityAxis.CUNNING, 10); bump(PersonalityAxis.VENGEANCE, 10) }
        }
        if ("female" in type) { bump(PersonalityAxis.LOYALTY, 10); bump(PersonalityAxis.PRIDE, 5) }
        return axes.mapKeys { it.key.name }
    }

    private fun isOrthodox(sect: SectInfo): Boolean =
        sect.isRighteousSect() || sect.type.startsWith("orthodox", ignoreCase = true)

    private fun axis(agent: SectAgentState, axis: PersonalityAxis): Int =
        (agent.doctrine[axis.name] ?: AiTuning.NEUTRAL_AXIS).coerceIn(0, 100)

    // ------------------------------------------------------------- yearly core

    private fun updatePlayerAttention(
        character: Character,
        agents: MutableMap<String, SectAgentState>
    ) {
        val fameGain = when {
            character.stats.reputation >= 80 -> 4
            character.stats.reputation >= 50 -> 2
            else -> 0
        }
        for ((id, agent) in agents.entries.sortedBy { it.key }) {
            val standing = character.expansion.livingWorld.sectStandings
                .firstOrNull { it.sectId == id }?.standing ?: 0
            var attention = agent.playerAttention -
                AiTuning.PLAYER_ATTENTION_DECAY_PER_YEAR + fameGain
            if (character.sectId == id) attention += 3
            if (abs(standing) >= 50) attention += 3
            // Aggression slowly follows doctrine (ambition + vengeance).
            val doctrineTarget =
                (axis(agent, PersonalityAxis.AMBITION) + axis(agent, PersonalityAxis.VENGEANCE)) / 2
            val aggression = agent.aggression + (doctrineTarget - agent.aggression)
                .coerceIn(-2, 2)
            agents[id] = agent.copy(
                playerAttention = attention.coerceIn(0, 100),
                aggression = aggression.coerceIn(0, 100)
            )
        }
    }

    private data class Candidate(
        val kind: SectMoveKind,
        val targetId: String,
        val utility: Double
    )

    private fun chooseMove(
        character: Character,
        sect: SectInfo,
        agent: SectAgentState,
        catalog: List<SectInfo>,
        agents: Map<String, SectAgentState>,
        diplomacy: Map<String, Int>,
        rng: SeededRNG
    ): Candidate {
        val age = character.currentAge
        val others = catalog.filter { it.id != sect.id }
        fun dip(otherId: String) = diplomacyBetween(diplomacy, sect.id, otherId)
        fun otherAgent(otherId: String) = agents.getValue(otherId)
        val standing = character.expansion.livingWorld.sectStandings
            .firstOrNull { it.sectId == sect.id }?.standing ?: 0
        val isMember = character.sectId == sect.id
        val playerSectDip = character.sectId
            ?.takeIf { it != sect.id }?.let { dip(it) } ?: 0
        val attentive = agent.playerAttention >= AiTuning.PLAYER_ATTENTION_ACT_THRESHOLD &&
            age >= MIN_PLAYER_MOVE_AGE

        // Best deterministic target per targeted move (sorted tie-breaks).
        val forgeTarget = others.filter { dip(it.id) in -10 until AiTuning.DIPLOMACY_ALLY_THRESHOLD }
            .sortedWith(compareByDescending<SectInfo> { dip(it.id) }.thenBy { it.id })
            .firstOrNull()
        val breakTarget = others.filter { dip(it.id) >= AiTuning.DIPLOMACY_FRIENDLY_THRESHOLD }
            .sortedWith(
                compareByDescending<SectInfo> { dip(it.id) + (agent.power - otherAgent(it.id).power) }
                    .thenBy { it.id }
            ).firstOrNull()
        fun hostileTarget(maxDip: Int, minPowerDiff: Int): SectInfo? =
            others.filter {
                dip(it.id) <= maxDip && agent.power - otherAgent(it.id).power >= minPowerDiff
            }.sortedWith(
                compareByDescending<SectInfo> {
                    -dip(it.id) + (agent.power - otherAgent(it.id).power) / 2
                }.thenBy { it.id }
            ).firstOrNull()
        val raidTarget = if (agent.aggression >= AiTuning.SECT_AGGRESSION_WAR_MIN)
            hostileTarget(AiTuning.DIPLOMACY_HOSTILE_THRESHOLD / 2, -20) else null
        val warTarget = if (agent.aggression >= AiTuning.SECT_AGGRESSION_WAR_MIN)
            hostileTarget(AiTuning.DIPLOMACY_HOSTILE_THRESHOLD, -15)
                ?.takeIf { dip(it.id) > AiTuning.DIPLOMACY_WAR_THRESHOLD } else null
        val peaceTarget = others.filter { dip(it.id) <= PEACE_DIPLOMACY_MAX }
            .sortedWith(compareBy<SectInfo> { dip(it.id) }.thenBy { it.id })
            .firstOrNull()

        fun utility(
            kind: SectMoveKind,
            axisKind: PersonalityAxis,
            need: Int,
            bias: Double,
            situational: Double = 0.0,
            targetId: String = ""
        ): Candidate {
            var score = axis(agent, axisKind) * AiTuning.DOCTRINE_WEIGHT +
                need.coerceIn(0, 100) * AiTuning.SECT_NEED_WEIGHT + bias + situational
            if (targetId.isNotEmpty() && targetId == agent.ambitionTargetId) {
                score += AiTuning.SECT_INERTIA_BONUS
            }
            score += (rng.nextDouble() * 2.0 - 1.0) * AiTuning.UTILITY_NOISE
            return Candidate(kind, targetId, score)
        }

        val candidates = mutableListOf<Candidate>()
        fun add(candidate: Candidate?) {
            if (candidate == null) return
            val blockedUntil = agent.moveCooldowns[candidate.kind.name] ?: Int.MIN_VALUE
            if (candidate.kind == SectMoveKind.LIE_LOW || age >= blockedUntil) {
                candidates += candidate
            }
        }

        if (agent.power < 92) add(utility(
            SectMoveKind.RECRUIT, PersonalityAxis.LOYALTY, 100 - agent.power, 0.0,
            if (agent.power < 40) 10.0 else 0.0
        ))
        if (agent.wealth >= 35 && agent.stability >= 35) add(utility(
            SectMoveKind.EXPAND_TERRITORY, PersonalityAxis.AMBITION, 100 - agent.influence, 0.0,
            if (agent.wealth > 60) 5.0 else 0.0
        ))
        if (forgeTarget != null) add(utility(
            SectMoveKind.FORGE_ALLIANCE, PersonalityAxis.LOYALTY,
            50 - dip(forgeTarget.id) / 2, -12.0, dip(forgeTarget.id) / 5.0, forgeTarget.id
        ))
        if (breakTarget != null) add(utility(
            SectMoveKind.BREAK_ALLIANCE, PersonalityAxis.AMBITION, agent.aggression, -30.0,
            (agent.power - otherAgent(breakTarget.id).power) / 3.0, breakTarget.id
        ))
        if (raidTarget != null) add(utility(
            SectMoveKind.RAID_RIVAL, PersonalityAxis.VENGEANCE, agent.aggression, -10.0,
            -dip(raidTarget.id) / 5.0, raidTarget.id
        ))
        if (agent.stability <= 75) add(utility(
            SectMoveKind.PURGE_CORRUPTION, PersonalityAxis.LOYALTY, 100 - agent.stability, 0.0,
            if (agent.stability < AiTuning.SECT_STABILITY_CRISIS) 15.0 else 0.0
        ))
        if (agent.wealth >= 40 && agent.stability >= 40) add(utility(
            SectMoveKind.HOST_TOURNAMENT, PersonalityAxis.PRIDE, 100 - agent.influence, 3.0,
            if (agent.stability > 60) 5.0 else 0.0
        ))
        if (attentive && !isMember && standing > -30) add(utility(
            SectMoveKind.COURT_PLAYER, PersonalityAxis.COMPASSION, agent.playerAttention, 0.0,
            character.stats.reputation / 4.0, "player"
        ))
        if (attentive && (standing <= -20 || character.stats.karma <= -30 ||
                playerSectDip <= AiTuning.DIPLOMACY_HOSTILE_THRESHOLD)
        ) add(utility(
            SectMoveKind.SANCTION_PLAYER, PersonalityAxis.VENGEANCE, agent.playerAttention,
            -10.0, -standing / 4.0, "player"
        ))
        if (agent.wealth >= 30) add(utility(
            SectMoveKind.SEEK_RELIC, PersonalityAxis.GREED, 100 - agent.power, 0.0
        ))
        if (warTarget != null) add(utility(
            SectMoveKind.DECLARE_WAR, PersonalityAxis.VENGEANCE, agent.aggression, -15.0,
            -dip(warTarget.id) / 5.0, warTarget.id
        ))
        if (peaceTarget != null) add(utility(
            SectMoveKind.MAKE_PEACE, PersonalityAxis.COMPASSION,
            (100 - agent.stability + 100 - agent.wealth) / 2, 5.0,
            if (dip(peaceTarget.id) <= AiTuning.DIPLOMACY_WAR_THRESHOLD) 15.0 else 0.0,
            peaceTarget.id
        ))
        if (agent.wealth <= 60) add(utility(
            SectMoveKind.RAISE_TAXES, PersonalityAxis.GREED, 100 - agent.wealth, 0.0,
            if (agent.wealth < 30) 10.0 else 0.0
        ))
        if (agent.wealth >= 55 && agent.stability < 65) add(utility(
            SectMoveKind.LOWER_TAXES, PersonalityAxis.COMPASSION, 100 - agent.stability, 0.0
        ))
        // Lying low is always available and wins in a crisis or when every
        // real move scores under the act threshold.
        val lieLow = Candidate(
            SectMoveKind.LIE_LOW, "",
            15.0 + (100 - agent.stability) * 0.35 + (100 - agent.wealth) * 0.10 +
                (rng.nextDouble() * 2.0 - 1.0) * AiTuning.UTILITY_NOISE
        )
        val best = candidates.sortedWith(
            compareByDescending<Candidate> { it.utility }
                .thenBy { it.kind.name }.thenBy { it.targetId }
        ).firstOrNull()
        return if (best == null || best.utility < AiTuning.UTILITY_ACT_THRESHOLD ||
            lieLow.utility > best.utility
        ) lieLow else best
    }

    // ------------------------------------------------------------ move effects

    private fun applyMove(
        character: Character,
        sect: SectInfo,
        choice: Candidate,
        byId: Map<String, SectInfo>,
        agents: MutableMap<String, SectAgentState>,
        diplomacy: MutableMap<String, Int>,
        rng: SeededRNG,
        age: Int,
        fx: EffectsBuilder
    ) {
        val target = byId[choice.targetId]
        var importance = 0
        var chronicle: ChronicleEntry? = null
        fun entry(kind: String, imp: Int, en: String, ar: String, zh: String): ChronicleEntry {
            importance = imp
            return ChronicleEntry(
                age = age, kind = kind, actorId = sect.id,
                textEn = en, textAr = ar, textZh = zh, importance = imp
            )
        }
        // Canonical on both sides: legacy sect regions (MOUNTAINS,
        // FORESTS, COLD_LANDS...) are the same place as their canonical
        // region, so a sect seated there still moves prices/safety
        // around a player standing in NORTHERN_PLAINS etc. An unknown
        // region name is never near the player.
        val nearPlayer = runCatching {
            RegionId.valueOf(sect.region.trim().uppercase())
        }.getOrNull()?.canonical() == character.location.region.canonical()

        when (choice.kind) {
            SectMoveKind.RECRUIT -> {
                bump(agents, sect.id, power = 3, wealth = -2, influence = 1)
                fx.recruitmentOpen += sect.id
            }
            SectMoveKind.EXPAND_TERRITORY -> {
                bump(agents, sect.id, influence = 4, wealth = -3, power = 1, stability = -1)
                if (nearPlayer) { fx.regionSafetyDelta -= 2; fx.priceDeltaPercent += 2 }
            }
            SectMoveKind.FORGE_ALLIANCE -> if (target != null) {
                shiftDiplomacy(diplomacy, sect.id, target.id, 18)
                bump(agents, sect.id, influence = 2)
                bump(agents, target.id, stability = 1)
                chronicle = entry(
                    "SECT_ALLIANCE", 2,
                    "${sect.nameEn} and ${target.nameEn} swear a formal alliance.",
                    "أقسمت ${sect.nameAr} و${target.nameAr} على تحالف رسمي.",
                    "${sect.nameZh}与${target.nameZh}正式结盟。"
                )
            }
            SectMoveKind.BREAK_ALLIANCE -> if (target != null) {
                shiftDiplomacy(diplomacy, sect.id, target.id, -25)
                bump(agents, sect.id, influence = -1, aggression = 2)
                if (nearPlayer) fx.regionSafetyDelta -= 1
                chronicle = entry(
                    "SECT_ALLIANCE_BROKEN", 2,
                    "${sect.nameEn} publicly breaks its alliance with ${target.nameEn}.",
                    "قطعت ${sect.nameAr} علنًا تحالفها مع ${target.nameAr}.",
                    "${sect.nameZh}公开与${target.nameZh}断绝盟约。"
                )
            }
            SectMoveKind.RAID_RIVAL -> if (target != null) {
                val attacker = agents.getValue(sect.id)
                val defender = agents.getValue(target.id)
                val success = attacker.power + rng.nextInt(0..30) >=
                    defender.power + rng.nextInt(0..30)
                shiftDiplomacy(diplomacy, sect.id, target.id, if (success) -12 else -8)
                if (success) {
                    bump(agents, sect.id, wealth = 4, influence = 2)
                    bump(agents, target.id, wealth = -4, power = -3, influence = -2)
                } else {
                    bump(agents, sect.id, power = -3, stability = -2)
                    bump(agents, target.id, influence = 1)
                }
                if (nearPlayer) { fx.regionSafetyDelta -= 3; fx.priceDeltaPercent += 3 }
                chronicle = entry(
                    "SECT_RAID", 2,
                    if (success) "${sect.nameEn} raids ${target.nameEn} and carries off its stores."
                    else "${sect.nameEn} raids ${target.nameEn} and is driven back bloodied.",
                    if (success) "أغارت ${sect.nameAr} على ${target.nameAr} ونهبت مخازنها."
                    else "أغارت ${sect.nameAr} على ${target.nameAr} فرُدّت خائبة دامية.",
                    if (success) "${sect.nameZh}突袭${target.nameZh}，劫走其库藏。"
                    else "${sect.nameZh}突袭${target.nameZh}，被击退而回。"
                )
            }
            SectMoveKind.PURGE_CORRUPTION -> {
                bump(agents, sect.id, stability = 4, wealth = -2, power = -1, influence = 1)
                if (character.sectId == sect.id) {
                    val delta = if (character.stats.karma >= 0) 1 else -3
                    fx.standing(sect, delta,
                        "Survived the purge of ${sect.nameEn}",
                        "نجا من تطهير ${sect.nameAr}", "在${sect.nameZh}的整肃中无恙")
                }
            }
            SectMoveKind.HOST_TOURNAMENT -> {
                bump(agents, sect.id, wealth = -3, influence = 3, stability = 1)
                fx.recruitmentOpen += sect.id
                if (nearPlayer) { fx.regionSafetyDelta += 1; fx.priceDeltaPercent += 1 }
                if (character.sectId == sect.id) {
                    fx.standing(sect, 2,
                        "Honored at the ${sect.nameEn} tournament",
                        "كُرّم في بطولة ${sect.nameAr}", "在${sect.nameZh}比武大会上受礼遇")
                }
                chronicle = entry(
                    "SECT_TOURNAMENT", 2,
                    "${sect.nameEn} hosts a grand tournament; talent scouts watch every bout.",
                    "أقامت ${sect.nameAr} بطولة كبرى، وعيون كشّافي المواهب على كل نزال.",
                    "${sect.nameZh}举办盛大比武大会，各方都在物色人才。"
                )
            }
            SectMoveKind.COURT_PLAYER -> {
                bump(agents, sect.id, playerAttention = -10)
                fx.recruitmentOpen += sect.id
                fx.standing(sect, 6,
                    "Courted by ${sect.nameEn}", "تودّدت إليه ${sect.nameAr}",
                    "受${sect.nameZh}招揽")
                chronicle = entry(
                    "SECT_COURT_PLAYER", 2,
                    "${sect.nameEn} sends envoys to court you with gifts and promises.",
                    "أرسلت ${sect.nameAr} مبعوثين يتودّدون إليك بالهدايا والوعود.",
                    "${sect.nameZh}派使者携礼前来招揽你。"
                )
            }
            SectMoveKind.SANCTION_PLAYER -> {
                bump(agents, sect.id, playerAttention = -10, stability = 1)
                if (nearPlayer) fx.regionSafetyDelta -= 1
                fx.standing(sect, -8,
                    "Sanctioned by ${sect.nameEn}", "عاقبته ${sect.nameAr}",
                    "受${sect.nameZh}惩戒")
                chronicle = entry(
                    "SECT_SANCTION_PLAYER", 2,
                    "${sect.nameEn} issues a formal sanction against you; its gates close to your name.",
                    "أصدرت ${sect.nameAr} عقوبة رسمية ضدك، وأُغلقت أبوابها في وجه اسمك.",
                    "${sect.nameZh}正式惩戒于你，山门不再为你而开。"
                )
            }
            SectMoveKind.SEEK_RELIC -> {
                val found = rng.nextBoolean(0.45 + agents.getValue(sect.id).wealth / 500.0)
                if (found) {
                    bump(agents, sect.id, power = 4, influence = 2, wealth = -3)
                    chronicle = entry(
                        "SECT_RELIC", 2,
                        "${sect.nameEn} recovers a lost relic and its halls ring with pride.",
                        "استعادت ${sect.nameAr} أثرًا مفقودًا وامتلأت قاعاتها فخرًا.",
                        "${sect.nameZh}寻回一件失落的宝物，门中士气大振。"
                    )
                } else {
                    bump(agents, sect.id, wealth = -3, stability = -1)
                }
            }
            SectMoveKind.DECLARE_WAR -> if (target != null) {
                val key = diplomacyKey(sect.id, target.id)
                diplomacy[key] = minOf((diplomacy[key] ?: 0) - 25, WAR_DECLARATION_DIPLOMACY)
                    .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX)
                bump(agents, sect.id, aggression = 2, stability = -2)
                // Declaration enters the chronicle before its first campaign.
                fx.chronicle += entry(
                    "SECT_WAR_DECLARED", 3,
                    "${sect.nameEn} declares open war on ${target.nameEn}.",
                    "أعلنت ${sect.nameAr} الحرب المفتوحة على ${target.nameAr}.",
                    "${sect.nameZh}向${target.nameZh}宣战。"
                )
                resolveWarPair(sect, target, agents, diplomacy, rng.fork("war-$age-${sect.id}"), age, fx)
            }
            SectMoveKind.MAKE_PEACE -> if (target != null) {
                shiftDiplomacy(diplomacy, sect.id, target.id, 30)
                bump(agents, sect.id, stability = 2, aggression = -2)
                bump(agents, target.id, stability = 1)
                if (nearPlayer) { fx.regionSafetyDelta += 2; fx.priceDeltaPercent -= 2 }
                chronicle = entry(
                    "SECT_PEACE", 2,
                    "${sect.nameEn} and ${target.nameEn} lay down their feud, for now.",
                    "وضعت ${sect.nameAr} و${target.nameAr} خصومتهما جانبًا، حتى الآن.",
                    "${sect.nameZh}与${target.nameZh}暂时放下仇怨。"
                )
            }
            SectMoveKind.RAISE_TAXES -> {
                bump(agents, sect.id, wealth = 4, stability = -2)
                if (nearPlayer) fx.priceDeltaPercent += 3
                if (character.sectId == sect.id) {
                    fx.standing(sect, -2,
                        "Taxed harder by ${sect.nameEn}",
                        "أثقلت ${sect.nameAr} عليه الضرائب", "受${sect.nameZh}加重课税")
                }
            }
            SectMoveKind.LOWER_TAXES -> {
                bump(agents, sect.id, wealth = -3, stability = 3, influence = 1)
                if (nearPlayer) fx.priceDeltaPercent -= 2
                if (character.sectId == sect.id) {
                    fx.standing(sect, 2,
                        "Taxes eased by ${sect.nameEn}",
                        "خفّفت ${sect.nameAr} عنه الضرائب", "受${sect.nameZh}减轻课税")
                }
            }
            SectMoveKind.LIE_LOW -> {
                bump(agents, sect.id, stability = 2, aggression = -2)
            }
        }

        // Bookkeeping: last move, cooldown, ambition target.
        val agent = agents.getValue(sect.id)
        val cooldownYears = when (choice.kind) {
            SectMoveKind.DECLARE_WAR, SectMoveKind.MAKE_PEACE ->
                AiTuning.SECT_WAR_COOLDOWN_YEARS
            SectMoveKind.LIE_LOW -> 0
            else -> AiTuning.SECT_MOVE_COOLDOWN_YEARS
        }
        val cooldowns = agent.moveCooldowns
            .filterValues { it > age }
            .toMutableMap()
        if (cooldownYears > 0) cooldowns[choice.kind.name] = age + cooldownYears
        agents[sect.id] = agent.copy(
            lastMove = choice.kind.name,
            lastMoveAge = age,
            moveCooldowns = cooldowns.toSortedMap(),
            ambitionTargetId = when {
                target != null && choice.kind != SectMoveKind.MAKE_PEACE -> target.id
                choice.kind == SectMoveKind.MAKE_PEACE -> ""
                else -> agent.ambitionTargetId
            }
        )
        fx.moves += SectMoveRecord(sect.id, choice.kind, choice.targetId, choice.utility, importance)
        if (chronicle != null && importance >= AiTuning.SALIENT_CHRONICLE_IMPORTANCE) {
            fx.chronicle += chronicle
        }
    }

    // --------------------------------------------------------------------- war

    private fun resolveOngoingWars(
        catalog: List<SectInfo>,
        agents: MutableMap<String, SectAgentState>,
        diplomacy: MutableMap<String, Int>,
        rng: SeededRNG,
        age: Int,
        fx: EffectsBuilder
    ) {
        for (i in catalog.indices) {
            for (j in i + 1 until catalog.size) {
                val a = catalog[i]
                val b = catalog[j]
                if (diplomacyBetween(diplomacy, a.id, b.id) <= AiTuning.DIPLOMACY_WAR_THRESHOLD) {
                    resolveWarPair(a, b, agents, diplomacy, rng.fork("war-$age-${a.id}-${b.id}"), age, fx)
                }
            }
        }
    }

    /**
     * One campaign between warring sects: strength = power + influence/4
     * + sworn-ally support + seeded roll. Winner gains influence/wealth,
     * loser bleeds both plus stability/power; both pay in stability.
     * A loser near collapse sues for peace (diplomacy rebounds), otherwise
     * the feud deepens. All shifts stay within the yearly drift cap.
     */
    private fun resolveWarPair(
        a: SectInfo,
        b: SectInfo,
        agents: MutableMap<String, SectAgentState>,
        diplomacy: MutableMap<String, Int>,
        rng: SeededRNG,
        age: Int,
        fx: EffectsBuilder
    ) {
        fun strength(sect: SectInfo): Int {
            val agent = agents.getValue(sect.id)
            val allySupport = agents.values
                .filter {
                    it.sectId != sect.id && it.sectId != a.id && it.sectId != b.id &&
                        diplomacyBetween(diplomacy, sect.id, it.sectId) >=
                        AiTuning.DIPLOMACY_ALLY_THRESHOLD
                }
                .sortedBy { it.sectId }
                .sumOf { it.power / 10 }
            return agent.power + agent.influence / 4 + allySupport + rng.nextInt(0..30)
        }
        val aStrength = strength(a)
        val bStrength = strength(b)
        val (winner, loser) = if (aStrength >= bStrength) a to b else b to a
        bump(agents, winner.id, influence = 4, wealth = 3, stability = -2, power = -2)
        bump(agents, loser.id, influence = -4, wealth = -4, stability = -4, power = -3)
        val loserBroken = agents.getValue(loser.id).stability < AiTuning.SECT_STABILITY_CRISIS
        shiftDiplomacy(diplomacy, a.id, b.id, if (loserBroken) 15 else -5)
        fx.regionSafetyDelta -= 4
        fx.priceDeltaPercent += 4
        fx.chronicle += ChronicleEntry(
            age = age, kind = "SECT_WAR", actorId = winner.id,
            textEn = "War between ${a.nameEn} and ${b.nameEn}: ${winner.nameEn} prevails this year, and ${loser.nameEn} reels.",
            textAr = "حرب بين ${a.nameAr} و${b.nameAr}: غلبت ${winner.nameAr} هذا العام وترنّحت ${loser.nameAr}.",
            textZh = "${a.nameZh}与${b.nameZh}交战：今年${winner.nameZh}占上风，${loser.nameZh}元气大伤。",
            importance = 3
        )
    }

    // ------------------------------------------------------------------ helpers

    private fun bump(
        agents: MutableMap<String, SectAgentState>,
        sectId: String,
        power: Int = 0,
        wealth: Int = 0,
        aggression: Int = 0,
        stability: Int = 0,
        influence: Int = 0,
        playerAttention: Int = 0
    ) {
        val agent = agents[sectId] ?: return
        // No single move/campaign shifts a stat past the yearly drift cap.
        fun c(value: Int, delta: Int) =
            (value + delta.coerceIn(
                -AiTuning.SECT_STAT_DRIFT_PER_YEAR, AiTuning.SECT_STAT_DRIFT_PER_YEAR
            )).coerceIn(0, 100)
        agents[sectId] = agent.copy(
            power = c(agent.power, power),
            wealth = c(agent.wealth, wealth),
            aggression = c(agent.aggression, aggression),
            stability = c(agent.stability, stability),
            influence = c(agent.influence, influence),
            playerAttention = (agent.playerAttention + playerAttention).coerceIn(0, 100)
        )
    }

    private class EffectsBuilder(private val character: Character) {
        val chronicle = mutableListOf<ChronicleEntry>()
        val moves = mutableListOf<SectMoveRecord>()
        val recruitmentOpen = sortedSetOf<String>()
        var regionSafetyDelta = 0
        var priceDeltaPercent = 0
        private val standingTotals = sortedMapOf<String, Int>()
        val standingApplications =
            mutableListOf<Triple<String, Int, Triple<String, String, String>>>()

        /** Records a standing delta, capped at ±[MAX_STANDING_DELTA]/sect/year. */
        fun standing(sect: SectInfo, delta: Int, en: String, ar: String, zh: String) {
            val already = standingTotals[sect.id] ?: 0
            val applied = (already + delta)
                .coerceIn(-MAX_STANDING_DELTA, MAX_STANDING_DELTA) - already
            if (applied == 0) return
            standingTotals[sect.id] = already + applied
            standingApplications += Triple(sect.id, applied, Triple(en, ar, zh))
        }

        fun build(): AiSectEffects {
            // At most one salient surface per year: highest importance,
            // earliest in sorted processing order on ties.
            val surfacedCandidate = chronicle
                .filter { it.importance >= AiTuning.SALIENT_CHRONICLE_IMPORTANCE }
                .maxByOrNull { it.importance }
                ?.takeIf { character.currentAge >= 6 }
            // Cap sect chronicle entries per year to the salient/war
            // lines (importance >= salient threshold; war is 3), at
            // most MAX_CHRONICLE_PER_YEAR, war first, order preserved.
            val cappedChronicle = chronicle
                .withIndex()
                .filter {
                    it.value.importance >= AiTuning.SALIENT_CHRONICLE_IMPORTANCE
                }
                .sortedWith(
                    compareByDescending<IndexedValue<ChronicleEntry>> {
                        it.value.importance
                    }.thenBy { it.index }
                )
                .take(SectAgentEngine.MAX_CHRONICLE_PER_YEAR)
                .sortedBy { it.index }
                .map { it.value }
            return AiSectEffects(
                chronicle = cappedChronicle,
                surfaced = surfacedCandidate?.takeIf { it in cappedChronicle },
                standingDeltas = standingTotals.toSortedMap(),
                regionSafetyDelta = regionSafetyDelta.coerceIn(-10, 10),
                priceDeltaPercent = priceDeltaPercent.coerceIn(-10, 15),
                recruitmentOpen = recruitmentOpen.toList(),
                moves = moves.toList()
            )
        }
    }

    companion object {
        const val BASELINE_ALLY = 40
        const val BASELINE_ENEMY = -50
        /** Diplomacy at/below which MAKE_PEACE enters the pool. */
        const val PEACE_DIPLOMACY_MAX = -55
        /** Declaring war drops diplomacy to at most this (war threshold -70). */
        const val WAR_DECLARATION_DIPLOMACY = -75
        /** Max |standing delta| one sect may apply to the player per year. */
        const val MAX_STANDING_DELTA = 10
        /** Court/sanction moves only target a player at least this old. */
        const val MIN_PLAYER_MOVE_AGE = 14
        private const val MAX_LIFE_LOG = 120
        /** Sect chronicle lines kept per year (salient + war only). */
        const val MAX_CHRONICLE_PER_YEAR = 2
    }
}
