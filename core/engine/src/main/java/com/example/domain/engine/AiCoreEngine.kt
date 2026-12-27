package com.example.domain.engine

import com.example.data.model.ActivityInfo
import com.example.data.model.Audience
import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.AiWorldAdjustments
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.DeedRecord
import com.example.data.model.DirectorState
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.model.GossipItem
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcActionKind
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectInfo
import com.example.data.model.WantedRecord
import com.example.data.model.WorldHistoryEntry
import com.example.data.story.AiBeatTone
import com.example.data.story.AiEventTemplates

/**
 * What one yearly AI tick produced (Phase 1, WP-G). [character] already
 * carries every applied effect: NPC meter/wealth moves, sect standing
 * moves, ledger propagation, director tension, and the lastTickAge
 * stamp. [gossipSeeds] are NOT stored on the character (gossip rows live
 * in the gossip store) — the caller merges them into the outcome gossip
 * exactly once via [AiCoreEngine.mergeGossip]. [dueConsequences] are the
 * consequences the annual event gate may surface this year (unfired and
 * due, plus any the ledger force-fired at the deferral cap — those are
 * already enqueued as pending-event snapshots so they cannot be lost).
 */
data class AiTickOutcome(
    val character: Character,
    val gossipSeeds: List<GossipItem> = emptyList(),
    val dueConsequences: List<ScheduledConsequence> = emptyList(),
    val npcEffects: AiNpcEffects = AiNpcEffects(),
    val sectEffects: AiSectEffects = AiSectEffects(),
    val ledgerEffects: AiLedgerEffects? = null,
    val familyEffects: AiFamilyEffects = AiFamilyEffects(),
    val marketEffects: AiMarketEffects = AiMarketEffects(),
    val lawEffects: AiLawEffects = AiLawEffects(),
    val territoryEffects: AiTerritoryEffects = AiTerritoryEffects(),
    val disasterEffects: AiDisasterEffects = AiDisasterEffects(),
    val migrationEffects: AiMigrationEffects = AiMigrationEffects(),
    val eraEffects: AiEraEffects = AiEraEffects(),
    /** True when this age had already ticked; nothing was re-applied. */
    val alreadyTicked: Boolean = false
)

/**
 * AI core orchestrator (Phase 1, WP-G): the single wiring point between
 * the subsystem engines (NPC agents, sect agents, consequence ledger,
 * director, emergent composer) and the game loop. GameEngine calls
 * [tickYear] once per year after NPC aging and the living-world tick,
 * then asks [surfaceDueConsequence] / [surfaceEmergent] at their slots
 * in the annual event-gate priority. EventEngine calls
 * [recordEventOutcome] after the living-world resolve hook;
 * GameEngine.executeActivity calls [recordActivityDeed] beside gossip
 * generation; LegacyAndGossipEngine calls [heirAi] for a new generation.
 *
 * Invariants held here:
 *  - Tick order is NPC agents -> sect agents -> ledger -> director.
 *    SectAgentEngine stamps lastTickAge itself; NPC and ledger do not,
 *    so the sequence runs all three before this object stamps the age
 *    once at the end (covering the empty-sect-catalog path where the
 *    sect tick is a no-op). A second tick at the same age is a no-op
 *    apart from sanitizing and reporting what is due.
 *  - The ledger tick fires nothing on its own (maxDueToFire = 0,
 *    deferOverflow = false): due consequences wait for the event gate
 *    instead of burning deferrals behind higher-priority events. The
 *    one exception is the ledger's must-fire rule at the deferral cap;
 *    those are composed and enqueued as pending snapshots immediately
 *    so a prison sentence or story arc cannot swallow them.
 *  - All randomness is fork-only: the caller's stream is never drawn
 *    from, every subsystem forks its own named stream, and iteration
 *    is sorted wherever order could leak into state.
 *  - Deeds write memories: every recorded deed lands as an
 *    [AgentMemory] on its witnesses and target (materializing the
 *    roster first), which is what lets NPC agents react to the player
 *    years later. Resolving a composed ai_* event additionally feeds
 *    the subject agent a branch-valenced memory (kind / cruel /
 *    cunning) and records the deed through the same ledger path.
 */
object AiCoreEngine {

    private val npcEngine = NpcAgentEngine()
    private val sectEngine = SectAgentEngine()

    /** AI modal beats (due consequence / emergent) start at this age. */
    const val MIN_MODAL_AGE = 12

    /** Witnesses recorded per deed, chosen deterministically. */
    const val MAX_WITNESSES = 6

    /** Gossip store cap shared with the ViewModel/repository. */
    const val MAX_GOSSIP = 150

    // ------------------------------------------------------------ yearly tick

    /**
     * One year of AI: sanitize, Phase 3 seeding + era, family
     * seeding + heir maturation, NPC agents, sect agents, disaster,
     * territory, migration, markets (sect + world effects folded
     * in), the deed ledger (propagation only), leaked-secret
     * memories, law, family moves, then fold world pressure into
     * director tension and stamp lastTickAge. Safe on old saves
     * (empty AI state
     * materializes), safe to call twice at the same age (second call
     * only sanitizes and reports due consequences).
     */
    fun tickYear(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): AiTickOutcome {
        val sanitized = AiSanitizer.sanitize(character, allSects)
        if (!sanitized.isAlive) return AiTickOutcome(sanitized)
        val age = sanitized.currentAge
        if (sanitized.expansion.ai.lastTickAge == age) {
            // Already ticked this age: no subsystem re-runs (no
            // double tick effects), but an old save that reached
            // this age before Phase 2/3 existed still seeds its
            // families / markets / wanted records and its era /
            // territories / populations now — seeding is idempotent
            // and applies no yearly movement.
            // Territories/populations seed BEFORE the era, so a
            // seeded era reads the real land (prosperity, holds).
            val activeRegionCount = RegionId.activeRegions.size
            var seededOnly = if (sanitized.expansion.ai.territories.size < activeRegionCount) {
                TerritoryWarEngine.ensureSeeded(sanitized, allSects, rng)
            } else {
                sanitized
            }
            if (seededOnly.expansion.ai.populations.size < activeRegionCount) {
                seededOnly = DisasterEngine.ensureSeeded(seededOnly, rng)
            }
            if (seededOnly.expansion.ai.era.endsAge < 0) {
                seededOnly = EraEngine.ensureSeeded(seededOnly, rng)
            }
            if (seededOnly.expansion.ai.families.isEmpty()) {
                seededOnly = FamilyAgentEngine.ensureSeeded(seededOnly, rng)
            }
            if (seededOnly.expansion.ai.markets.size < activeRegionCount) {
                seededOnly = MarketEngine.ensureSeeded(seededOnly, allSects, rng)
            }
            if (seededOnly.expansion.ai.wanted.isEmpty() && seededOnly.bounty > 0L) {
                seededOnly = LawAndWantedEngine.syncLegacyBounty(
                    LawAndWantedEngine.ensureSeeded(seededOnly)
                )
            }
            seededOnly = AiSanitizer.sanitize(seededOnly, allSects)
            return AiTickOutcome(
                character = seededOnly,
                dueConsequences =
                    ConsequenceLedgerEngine.dueConsequences(seededOnly),
                alreadyTicked = true
            )
        }

        // Phase 3 order (planner): seed territories / populations
        // BEFORE the era (a seeded era reads the real land), era
        // tick (its weights bend disaster frequency — read inside
        // DisasterEngine — market volatility, and director
        // pressure), family seeding + heir maturation, NPC, sect,
        // era aggression drift (after the sect tick, whose doctrine
        // pull would otherwise erase it the same year), disaster,
        // territory (on fresh diplomacy), migration, market (sect
        // + merged world adjustments folded in), ledger, leaked
        // memories, law (territory controller as authority,
        // strictness folded), family moves, shock reckonings,
        // director, stamp.
        // Every Phase 3 engine appends its own world-history lines
        // to the returned character (verified per engine), so
        // effects.historyEntries is report-only here — appending it
        // again via WorldHistoryEngine.appendAll would double-write
        // (its dedupe would mostly hide that, at the cost of
        // resurrecting pruned lines).
        var worldSeeded = TerritoryWarEngine.ensureSeeded(
            sanitized, allSects, rng
        )
        worldSeeded = DisasterEngine.ensureSeeded(worldSeeded, rng)
        worldSeeded = EraEngine.ensureSeeded(worldSeeded, rng)
        val (afterEra, eraEffects) = EraEngine.tickYear(worldSeeded, rng)
        val seeded = MarriageAndHeirEngine.tickHeirMaturation(
            FamilyAgentEngine.ensureSeeded(afterEra, rng), rng
        )
        val (afterNpc, npcEffects) = npcEngine.tickYear(seeded, rng)
        val sectResult = sectEngine.tickYear(afterNpc, allSects, rng)
        val eraBent = applyEraAggressionDrift(sectResult.character)
        val (afterDisaster, disasterEffects) = DisasterEngine.tickYear(
            eraBent, allSects, rng
        )
        val (afterTerritory, territoryEffects) =
            TerritoryWarEngine.tickYear(afterDisaster, allSects, rng)
        val (afterMigration, migrationEffects) =
            MigrationEngine.tickYear(afterTerritory, rng)
        val worldAdjustments = mergeWorldAdjustments(
            afterMigration,
            listOf(
                territoryEffects.adjustments,
                disasterEffects.adjustments,
                migrationEffects.adjustments,
                eraEffects.adjustments
            )
        )
        val (afterMarket, marketEffects) = MarketEngine.tickYear(
            MarketEngine.ensureSeeded(afterMigration, allSects, rng),
            sectResult.effects, allSects, rng,
            worldAdjustments = worldAdjustments
        )
        val ledgerEffects = ConsequenceLedgerEngine.tickYear(
            character = afterMarket,
            rng = rng,
            deadActorIds = deadActorIds(afterMarket),
            maxDueToFire = 0,
            deferOverflow = false
        )
        var result = ledgerEffects.character

        // A leaked secret deed only now writes witness/target
        // memories AND lands on families; while SECRET it moved
        // neither (FamilyAgentEngine.onDeed dedupes by deedId, so
        // the replay can never double-apply stance or heirs).
        for (deedId in ledgerEffects.leakedDeedIds.sorted()) {
            val deed = result.expansion.ai.deeds.firstOrNull { it.id == deedId }
            if (deed != null) {
                result = writeDeedMemories(result, deed, rng)
                result = FamilyAgentEngine.onDeed(result, deed)
            }
        }

        val (afterLaw, lawEffects) = LawAndWantedEngine.tickYear(
            LawAndWantedEngine.ensureSeeded(result), rng,
            lawStrictnessDelta = worldAdjustments.lawStrictnessDelta
        )
        result = LawAndWantedEngine.syncLegacyBounty(afterLaw)
        val (afterFamily, familyEffects) = FamilyAgentEngine.tickYear(result, rng)
        result = afterFamily

        // War/market shock hook: a market under an active shock
        // queues one MARKET_SHOCK reckoning (ledger admission
        // dedupes kind+actor; a 3-year cooldown per region stops a
        // long shock re-queueing every year after it fires).
        result = scheduleMarketShocks(result, disasterEffects)

        // Director tension folds in the post-tick world (wars, hostile
        // agents, due consequences still waiting for the gate) plus
        // capped Phase 3 pressure (era temper, contested land,
        // active disasters).
        val tension = AiDirector.updateTension(
            result, worldPressure = worldPressure(result)
        )
        val ai = result.expansion.ai
        result = result.copy(
            expansion = result.expansion.copy(
                ai = ai.copy(director = tension.state, lastTickAge = age)
            )
        )

        // Must-fired consequences (deferral cap reached inside the
        // ledger) are already marked fired; compose + enqueue them as
        // pending snapshots now so no modal block can lose them. The
        // pending queue surfaces them at its own priority slot.
        for (cons in ledgerEffects.dueConsequences) {
            val composed = composeConsequence(result, cons, allSects, rng)
            if (composed != null) {
                // Pending snapshots surface by age window, so keep the
                // AI modal age floor even when force-fired early.
                // enqueuePending never silently evicts: it keeps the
                // must-fired event (evicting/logging a lesser pending
                // entry, or exceeding the cap) so a fired consequence
                // is never discarded unseen.
                result = enqueuePending(
                    result,
                    composed.copy(minAge = maxOf(composed.minAge, MIN_MODAL_AGE))
                )
            } else {
                // Unknown kind or dead actor with no kin/successor:
                // settle explicitly with a chronicle line instead of
                // vanishing after being marked fired.
                result = settleConsequence(result, cons)
            }
        }

        val due = (ledgerEffects.dueConsequences +
            ConsequenceLedgerEngine.dueConsequences(result))
            .distinctBy { it.id }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }, { it.id }))

        val gossipSeeds = (npcEffects.gossipSeeds + ledgerEffects.gossipSeeds +
            familyEffects.gossipSeeds + marketEffects.gossipSeeds +
            lawEffects.gossipSeeds + territoryEffects.gossipSeeds +
            disasterEffects.gossipSeeds + migrationEffects.gossipSeeds +
            eraEffects.gossipSeeds)
            .distinctBy { it.id }
            .sortedBy { it.id }

        return AiTickOutcome(
            character = AiSanitizer.sanitize(result, allSects),
            gossipSeeds = gossipSeeds,
            dueConsequences = due,
            npcEffects = npcEffects,
            sectEffects = sectResult.effects,
            ledgerEffects = ledgerEffects,
            familyEffects = familyEffects,
            marketEffects = marketEffects,
            lawEffects = lawEffects,
            territoryEffects = territoryEffects,
            disasterEffects = disasterEffects,
            migrationEffects = migrationEffects,
            eraEffects = eraEffects
        )
    }

    /**
     * Era sect-aggression drift, applied AFTER the sect tick (its
     * doctrine pull of +-2/yr would erase a pre-tick drift the same
     * year): each agent drifts toward its doctrine target
     * (ambition+vengeance)/2 shifted by the era
     * (EraEngine.sectAggressionTargetShift: TURMOIL +20 ..
     * RECOVERY -16), by at most
     * [EraEngine.AGGRESSION_DRIFT_MAX_PER_YEAR] points a year. A
     * target, not an accumulating delta — a decades-long turmoil
     * era holds sects near doctrine+20 instead of saturating
     * every sect at 100. Territory tax/law and next year's sect
     * choices feel the bent value.
     */
    private fun applyEraAggressionDrift(character: Character): Character {
        val ai = character.expansion.ai
        if (ai.sectAgents.isEmpty()) return character
        val shift = EraEngine.sectAggressionTargetShift(ai.era)
        val agents = ai.sectAgents.map { agent ->
            val doctrineTarget = (
                (agent.doctrine["AMBITION"] ?: 50).coerceIn(0, 100) +
                    (agent.doctrine["VENGEANCE"] ?: 50).coerceIn(0, 100)
                ) / 2
            val target = (doctrineTarget + shift).coerceIn(0, 100)
            val step = (target - agent.aggression.coerceIn(0, 100))
                .coerceIn(
                    -EraEngine.AGGRESSION_DRIFT_MAX_PER_YEAR,
                    EraEngine.AGGRESSION_DRIFT_MAX_PER_YEAR
                )
            agent.copy(
                aggression = (agent.aggression + step).coerceIn(0, 100)
            )
        }
        if (agents == ai.sectAgents) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(sectAgents = agents)
            )
        )
    }

    /**
     * Merges the Phase 3 engines' per-region adjustments into one
     * [AiWorldAdjustments] for the market / law folds: values sum
     * per canonical region, then each map clamps to the fold range
     * (price -30..45, grain/herb -45..25, route safety -40..25,
     * tax -6..12, law strictness -30..30) so stacked war + disaster
     * + migration cannot exceed what the receiving clamps were
     * tuned for. Era volatility scales the merged price delta
     * (EraEngine.marketVolatilityPermille / 1000, integer math) —
     * the era's own adjustments map is empty by design, its weight
     * arrives through this scale and the director pressure.
     */
    private fun mergeWorldAdjustments(
        character: Character,
        sources: List<AiWorldAdjustments>
    ): AiWorldAdjustments {
        fun merge(
            pick: (AiWorldAdjustments) -> Map<String, Int>,
            range: IntRange
        ): Map<String, Int> {
            val out = sortedMapOf<String, Int>()
            for (source in sources) {
                for ((key, value) in pick(source).entries
                    .sortedBy { it.key }) {
                    val region = AiSanitizer.canonicalRegionId(key)
                        ?: continue
                    out[region] = (out[region] ?: 0) + value
                }
            }
            return out.entries
                .map { it.key to it.value.coerceIn(range) }
                .filter { it.second != 0 }
                .toMap(sortedMapOf())
        }
        val volatility = EraEngine.marketVolatilityPermille(
            character.expansion.ai.era
        )
        val price = merge({ it.priceDeltaPercent }, -30..45)
            .mapValues { (_, value) ->
                (value * volatility / 1000).coerceIn(-30, 45)
            }
            .filterValues { it != 0 }
            .toMap(sortedMapOf())
        return AiWorldAdjustments(
            priceDeltaPercent = price,
            grainSupplyDelta = merge({ it.grainSupplyDelta }, -45..25),
            herbSupplyDelta = merge({ it.herbSupplyDelta }, -45..25),
            routeSafetyDelta = merge({ it.routeSafetyDelta }, -40..25),
            taxDelta = merge({ it.taxDelta }, -6..12),
            lawStrictnessDelta = merge({ it.lawStrictnessDelta }, -30..30)
        )
    }

    /**
     * Capped Phase 3 director pressure: era temper halved
     * (EraEngine.directorTensionDelta -13..+17 -> -6..+8, so a
     * prosperous age calms without cratering tension), contested
     * land +6 here / +2 elsewhere (cap +8), active disasters
     * severity/10 here (cap +8) / +2 elsewhere (cap +4). Total
     * clamped -6..+20; AiDirector clamps again.
     */
    private fun worldPressure(character: Character): Int {
        val ai = character.expansion.ai
        val here = character.location.region.canonical().name
        var pressure = (EraEngine.directorTensionDelta(ai.era) / 2)
            .coerceIn(-6, 8)
        var warAdd = 0
        for (territory in ai.territories.sortedBy { it.regionId }) {
            if (territory.contestedBySectId.isBlank()) continue
            warAdd += if (
                AiSanitizer.canonicalRegionId(territory.regionId) == here
            ) {
                6
            } else {
                2
            }
        }
        pressure += warAdd.coerceAtMost(8)
        var disasterAdd = 0
        for (disaster in ai.disasters.sortedBy { it.id }) {
            if (disaster.phase.trim().uppercase() != "ACTIVE") continue
            disasterAdd += if (
                AiSanitizer.canonicalRegionId(disaster.regionId) == here
            ) {
                (disaster.severity.coerceIn(0, 100) / 10).coerceAtMost(8)
            } else {
                2
            }
        }
        pressure += disasterAdd.coerceAtMost(12)
        return pressure.coerceIn(-6, 20)
    }

    /**
     * Queues MARKET_SHOCK for shocked markets (see tickYear). Phase
     * 3: a disaster whose adjustments hit a region hard (price
     * >= +20% or route safety <= -20) queues the same reckoning
     * even when the market shock itself has already burned down —
     * same actor id, same 3-year cooldown, so war + disaster in one
     * region still queue at most one.
     */
    private fun scheduleMarketShocks(
        character: Character,
        disasterEffects: AiDisasterEffects = AiDisasterEffects()
    ): Character {
        val ai = character.expansion.ai
        val age = character.currentAge
        var scheduled = ai.scheduled
        val disasterShockRegions = (
            disasterEffects.adjustments.priceDeltaPercent
                .filterValues { it >= 20 }.keys +
                disasterEffects.adjustments.routeSafetyDelta
                    .filterValues { it <= -20 }.keys
            ).mapNotNull { AiSanitizer.canonicalRegionId(it) }.toSortedSet()
        val shockRegions = (
            ai.markets.filter { it.shockYearsLeft > 0 }
                .map { it.regionId } + disasterShockRegions
            ).toSortedSet()
        for (regionId in shockRegions) {
            val actorId = "market:$regionId"
            val recent = scheduled.any {
                it.kind ==
                    ConsequenceLedgerEngine.CONSEQUENCE_MARKET_SHOCK &&
                    it.actorId == actorId &&
                    age - it.createdAge < 3
            }
            if (recent) continue
            val proposal = ScheduledConsequence(
                id = "cons_market_shock_" +
                    regionId.replace(Regex("[^A-Za-z0-9_-]"), "_") +
                    "_$age",
                deedId = "",
                kind = ConsequenceLedgerEngine.CONSEQUENCE_MARKET_SHOCK,
                actorId = actorId,
                dueAge = age + 1,
                createdAge = age
            )
            scheduled = ConsequenceLedgerEngine.admitScheduled(
                scheduled, listOf(proposal)
            ).first
        }
        if (scheduled == ai.scheduled) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(scheduled = scheduled)
            )
        )
    }

    /** Consequence actors known dead, for kin/successor template mutation. */
    private fun deadActorIds(character: Character): Set<String> =
        character.relationships
            .filter { !it.isAlive && it.npcId.isNotBlank() }
            .map { it.npcId }
            .toSortedSet()

    // --------------------------------------------------------- event gate

    /**
     * Surfaces the first due consequence as a composed ai_* event, or
     * null when none is due / the player is too young / it is already
     * queued as a pending snapshot. Marks the consequence fired (once),
     * records the category + template with the director, and appends a
     * chronicle line. The caller marks the major-event stamp.
     */
    fun surfaceDueConsequence(
        character: Character,
        due: List<ScheduledConsequence>,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Pair<Character, GameEvent?> {
        if (!character.isAlive || character.currentAge < MIN_MODAL_AGE) {
            return character to null
        }
        var result = character
        val pendingIds = character.expansion.pendingEvents.map { it.id }.toSet()
        val ordered = due.sortedWith(
            compareBy({ it.dueAge }, { it.createdAge }, { it.id })
        )
        var chosen: Pair<ScheduledConsequence, GameEvent>? = null
        for (cons in ordered) {
            // Re-read the stored consequence: a settled/fired entry in a
            // stale due list must not fire again.
            val stored = result.expansion.ai.scheduled
                .firstOrNull { it.id == cons.id }
            if (stored != null && stored.fired) continue
            val event = composeConsequence(result, cons, allSects, rng)
            if (event == null) {
                // Unknown kind, or a dead actor with no kin/successor
                // left to carry it out: settle explicitly (chronicle
                // line + fired stamp) so it cannot wedge behind or
                // beside another due entry.
                result = settleConsequence(result, cons)
                continue
            }
            if (event.id in pendingIds) continue
            if (chosen == null) {
                chosen = cons to event
            }
        }
        if (chosen != null) {
            val (cons, event) = chosen
            result = markConsequenceFired(result, cons.id)
            result = recordSurfaced(result, event)
            return result to event
        }
        return result to null
    }

    /**
     * Explicitly settles a consequence that cannot surface (unknown
     * kind, dead actor with no kin/successor): marks it fired once and
     * writes a chronicle line, so it neither wedges nor vanishes.
     */
    fun settleConsequence(
        character: Character,
        cons: ScheduledConsequence
    ): Character {
        val marked = markConsequenceFired(character, cons.id)
        val age = character.currentAge
        return ChronicleEngine.append(
            marked,
            ChronicleEntry(
                age = age,
                kind = "CONSEQUENCE_SETTLED",
                actorId = cons.actorId,
                deedId = cons.deedId,
                textEn = "At $age, an old reckoning (${cons.kind}) settled quietly; no one remained to carry it out.",
                textAr = "في سن $age، سُوّيت محاسبة قديمة (${cons.kind}) بهدوء؛ لم يبقَ من يحملها.",
                textZh = "${age}岁时，一桩旧账（${cons.kind}）悄然了结，再无人来讨。",
                importance = 2
            )
        )
    }

    /**
     * Rolls back gate stamps (fired consequences, director/template/
     * category records, gate chronicle lines) to [beforeGate] when the
     * year ends in death and the surfaced event is discarded unseen.
     * Other AI tick effects (agents, deeds, audiences) are kept.
     */
    fun rollbackGateStamps(beforeGate: AiCoreState, character: Character): Character {
        val ai = character.expansion.ai
        val rolled = ai.copy(
            scheduled = beforeGate.scheduled,
            director = beforeGate.director,
            templateLastFiredAge = beforeGate.templateLastFiredAge,
            chronicle = beforeGate.chronicle
        )
        if (rolled == ai) return character
        return character.copy(expansion = character.expansion.copy(ai = rolled))
    }

    /**
     * Pushes every unfired due consequence back a year (prison / story
     * modal block). The ledger's
     * deferral cap still applies: a consequence at the cap stays due
     * and force-fires on a later tick, where [tickYear] enqueues it.
     */
    fun deferDueConsequences(character: Character): Character {
        // Under the modal age a due consequence simply waits; no
        // deferral is burned for a gate it cannot enter yet.
        if (character.currentAge < MIN_MODAL_AGE) return character
        var result = character
        for (cons in ConsequenceLedgerEngine.dueConsequences(character)) {
            result = ConsequenceLedgerEngine
                .deferConsequence(result, cons.id, years = 1)
                .character
        }
        return result
    }

    /**
     * Director-paced emergent beat: picks a subject (telegraphed NPC,
     * grudge holder, fixated sect, or the world at large), asks the
     * composer (which checks the director gate), and records the
     * surfacing. Null when the gate blocks — the caller falls through
     * to the random pool.
     */
    fun surfaceEmergent(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): Pair<Character, GameEvent?> {
        if (!character.isAlive || character.currentAge < MIN_MODAL_AGE) {
            return character to null
        }
        val subject = pickSubject(character, allSects, rng)
        val composed = EmergentEventComposer.composeNext(character, subject, rng)
            ?: return character to null
        return recordSurfaced(character, composed.event) to composed.event
    }

    /** Director weight multiplier for the random event pool. */
    fun weightModifier(character: Character): (GameEvent) -> Double =
        { event -> AiDirector.weightFor(event, character) }

    /**
     * Records that an event of this category surfaced this year, so
     * director novelty weights stay truthful for every gate slot (seal,
     * echo, pending, living-world, AI, random). Idempotent per age;
     * ai_* events already record this via [recordSurfaced].
     */
    fun recordCategoryFired(character: Character, event: GameEvent): Character {
        val ai = character.expansion.ai
        val age = character.currentAge
        if (ai.director.categoryLastFiredAge[event.category] == age) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    director = ai.director.copy(
                        categoryLastFiredAge =
                            ai.director.categoryLastFiredAge + (event.category to age)
                    )
                )
            )
        )
    }

    /** Director + chronicle bookkeeping for a surfaced ai_* event. */
    private fun recordSurfaced(character: Character, event: GameEvent): Character {
        val age = character.currentAge
        val ai = AiDirector.recordEmergent(character.expansion.ai, event, age)
        var result = character.copy(
            expansion = character.expansion.copy(ai = ai)
        )
        val tone = AiDirector.templateIdOf(event)
            ?.let { AiEventTemplates.byId[it]?.tone }
        result = ChronicleEngine.append(
            result,
            ChronicleEntry(
                age = age,
                kind = if (event.id.startsWith("ai_")) "AI_BEAT" else "EVENT",
                actorId = subjectIdOf(event) ?: "",
                deedId = "",
                textEn = "At $age, ${event.titleEn}.",
                textAr = "في سن $age، ${event.titleAr}.",
                textZh = "${age}岁时，${event.titleZh}。",
                importance = when (tone) {
                    AiBeatTone.CRISIS -> 3
                    AiBeatTone.CONFLICT -> 2
                    else -> 1
                }
            )
        )
        return result
    }

    // --------------------------------------------------- consequence compose

    /** Ledger consequence kind -> composer template id. */
    private fun templateIdFor(cons: ScheduledConsequence): String? {
        val kind = cons.kind.uppercase()
        return when {
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_REVENGE) ->
                "vengeance_return"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_COURT) ->
                "court_inquiry"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_REPAID) ->
                "debt_repaid"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_SANCTION) ->
                "sect_sanction"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_LEGEND) ->
                "legend_spreads"
            // Phase 2 kinds -> Phase 2 template ids (verified against
            // AiFamily/AiLaw/AiMarketEventTemplates).
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_FAMILY_FEUD) ->
                "fam_feud_demand"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_HEIR_GRUDGE) ->
                "fam_heir_grudge_return"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_LAW_ARREST) ->
                "law_arrest_warrant"
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_MARKET_SHOCK) ->
                "mkt_shortage"
            // Unknown/foreign kind: no template. The caller settles it
            // explicitly with a chronicle line (settleConsequence).
            else -> null
        }
    }

    /**
     * Stale-reckoning recheck before surfacing: a LAW_ARREST whose
     * heat is gone (cooled, cleared, fled, or already serving) and
     * a FAMILY_FEUD / HEIR_GRUDGE whose house no longer feuds (or
     * no longer exists) settle with a chronicle line via the caller
     * instead of firing a beat the world has moved past.
     */
    private fun consequenceStillValid(
        character: Character,
        cons: ScheduledConsequence
    ): Boolean {
        val kind = cons.kind.uppercase()
        val actor = cons.actorId.trim()
        return when {
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_LAW_ARREST) -> {
                if (character.prisonYearsLeft > 0) {
                    false
                } else {
                    val authority = when {
                        actor.startsWith("law:") ->
                            actor.removePrefix("law:")
                        actor == "IMPERIAL_COURT" -> "IMPERIAL_WATCH"
                        else -> actor
                    }
                    val region = character.location.region
                        .canonical().name
                    character.expansion.ai.wanted.any { record ->
                        AiSanitizer.canonicalRegionId(record.regionId) ==
                            region &&
                            (authority.isBlank() ||
                                record.authorityId == authority) &&
                            record.heat >=
                            AiPhase2Eligibility.WANTED_HEAT_GATE_MIN &&
                            record.status.uppercase() !in
                            setOf("CLEARED", "SERVING")
                    }
                }
            }
            kind.startsWith(ConsequenceLedgerEngine.CONSEQUENCE_FAMILY_FEUD) ||
                kind.startsWith(
                    ConsequenceLedgerEngine.CONSEQUENCE_HEIR_GRUDGE
                ) -> {
                val familyId = actor.removePrefix("family:")
                val family = character.expansion.ai.families
                    .firstOrNull {
                        it.familyId == familyId || it.familyId == actor
                    }
                family != null &&
                    AiPhase2Eligibility.familyFeudEligible(family)
            }
            else -> true
        }
    }

    private fun composeConsequence(
        character: Character,
        cons: ScheduledConsequence,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): GameEvent? {
        if (!consequenceStillValid(character, cons)) return null
        val templateId = templateIdFor(cons) ?: return null
        val subject = subjectForActor(character, cons, allSects) ?: return null
        val composed = EmergentEventComposer.composeById(
            templateId, subject, character, rng
        ) ?: return null
        // A due consequence must be displayable now even if the
        // template's authored age window opens later (deed done young,
        // consequence due before the template's minAge).
        // Consequence id suffix: two consequences of the same template,
        // subject, and age must not collide in the pending queue or
        // dedupe each other away.
        val event = composed.event.copy(
            id = composed.event.id + ":" + sanitizeSubject(cons.id)
        )
        return if (event.minAge > character.currentAge) {
            event.copy(minAge = character.currentAge)
        } else {
            event
        }
    }

    /**
     * Who carries a consequence out, as a composer subject, or null
     * when nobody living can (dead actor with no kin/successor, or an
     * actor id that no longer exists) — the caller settles explicitly.
     * A dead person's name is never presented as the acting subject:
     * kin carry it under their own name, or as "the kin of <name>".
     */
    private fun subjectForActor(
        character: Character,
        cons: ScheduledConsequence,
        allSects: List<SectInfo>
    ): EmergentEventComposer.AiSubject? {
        val actor = cons.actorId.trim()
        val sectById = allSects.associateBy { it.id }
        fun sectNameOf(sectId: String?): String =
            sectId?.let { sectById[it]?.nameEn } ?: ""
        fun kinSubject(deadName: String, sectId: String?): EmergentEventComposer.AiSubject {
            val kin = character.relationships
                .filter {
                    it.isAlive && it.npcId.isNotBlank() && it.type in CLOSE_TYPES
                }
                .sortedBy { it.npcId }
                .firstOrNull()
            return if (kin != null) {
                EmergentEventComposer.AiSubject(
                    id = kin.npcId,
                    displayName = "${kin.name} (kin of $deadName)",
                    sectId = sectNameOf(kin.sectId)
                )
            } else {
                EmergentEventComposer.AiSubject(
                    id = "kin_of_" + sanitizeSubject(deadName),
                    displayName = "the kin of $deadName",
                    sectId = sectNameOf(sectId)
                )
            }
        }
        return when {
            actor.isBlank() || actor == "JIANGHU" ->
                EmergentEventComposer.AiSubject(id = "world")
            actor == "IMPERIAL_COURT" ->
                EmergentEventComposer.AiSubject(id = "imperial_court")
            actor == "PLAYER_SECT" -> {
                val sectId = character.sectId ?: "world"
                EmergentEventComposer.AiSubject(
                    id = sectId,
                    displayName = sectById[sectId]?.nameEn ?: "",
                    sectId = sectById[sectId]?.nameEn ?: "",
                    kind = if (sectId == "world") "WORLD" else "SECT"
                )
            }
            actor in sectById -> EmergentEventComposer.AiSubject(
                id = actor,
                displayName = sectById.getValue(actor).nameEn,
                sectId = sectById.getValue(actor).nameEn,
                kind = "SECT"
            )
            character.expansion.ai.sectAgents.any { it.sectId == actor } ->
                EmergentEventComposer.AiSubject(
                    id = actor, sectId = actor, kind = "SECT"
                )
            // Raw authority actors (law engine schedules IMPERIAL_COURT
            // or the authority id itself, not always law:<id>).
            actor.uppercase() in setOf(
                "IMPERIAL_WATCH", "CITY_GUARD", "SECT_LAW"
            ) -> EmergentEventComposer.AiSubject(
                id = "law:${actor.uppercase()}",
                displayName = when (actor.uppercase()) {
                    "IMPERIAL_WATCH" -> "the Imperial Watch"
                    "CITY_GUARD" -> "the city guard"
                    else -> "the sect law hall"
                },
                kind = "LAW"
            )
            // Phase 2 prefixed actors: family:<familyId> carries a feud /
            // heir grudge, law:<authorityId> an arrest, market:<regionId>
            // a price shock. A retired family / unknown authority still
            // fires under a generic name rather than settling unseen.
            actor.startsWith("family:") -> {
                val familyId = actor.removePrefix("family:")
                val family = character.expansion.ai.families
                    .firstOrNull {
                        it.familyId == familyId || it.familyId == actor
                    }
                val headName = family?.headNpcId?.let { headId ->
                    character.relationships
                        .firstOrNull { it.npcId == headId && it.isAlive }?.name
                }
                EmergentEventComposer.AiSubject(
                    id = actor,
                    displayName = when {
                        headName != null && family != null &&
                            family.surname.isNotBlank() ->
                            "$headName of the ${family.surname} family"
                        family != null && family.surname.isNotBlank() ->
                            "the ${family.surname} family"
                        headName != null -> headName
                        else -> "the aggrieved family"
                    },
                    sectId = family?.sectId?.let { sectNameOf(it) } ?: ""
                )
            }
            actor.startsWith("law:") -> {
                val authorityId = actor.removePrefix("law:")
                EmergentEventComposer.AiSubject(
                    id = actor,
                    displayName = when (authorityId.uppercase()) {
                        "IMPERIAL_WATCH" -> "the Imperial Watch"
                        "CITY_GUARD" -> "the city guard"
                        "SECT_LAW" -> "the sect law hall"
                        else -> sectById[authorityId]?.nameEn
                            ?: "the pursuing authority"
                    },
                    sectId = sectNameOf(authorityId)
                )
            }
            actor.startsWith("market:") -> {
                val regionId = actor.removePrefix("market:")
                val regionLabel = runCatching {
                    RegionId.valueOf(regionId.trim().uppercase()).canonical().labelEn
                }.getOrNull()
                EmergentEventComposer.AiSubject(
                    id = actor,
                    displayName = if (regionLabel != null) {
                        "the $regionLabel market"
                    } else {
                        "the regional market"
                    }
                )
            }
            actor.startsWith("kin_of_") -> {
                val kinOf = actor.removePrefix("kin_of_")
                val rel = character.relationships.firstOrNull { it.npcId == kinOf }
                if (rel != null) {
                    // The named person is the wronged/dead party, never
                    // the actor: kin carry the reckoning.
                    kinSubject(rel.name, rel.sectId)
                } else {
                    EmergentEventComposer.AiSubject(
                        id = actor,
                        displayName = "the kin of the wronged"
                    )
                }
            }
            else -> {
                val rel = character.relationships.firstOrNull { it.npcId == actor }
                val rival = character.expansion.worldState.rivals
                    .firstOrNull { it.id == actor }
                when {
                    rel != null && rel.isAlive ->
                        EmergentEventComposer.AiSubject(
                            id = actor,
                            displayName = rel.name,
                            sectId = sectNameOf(rel.sectId)
                        )
                    rel != null -> {
                        // Dead actor: kin/successor if one lives, else
                        // settle — never the dead name as actor. A
                        // same-sect successor counts when no kin lives.
                        val kin = character.relationships.any {
                            it.isAlive && it.type in CLOSE_TYPES &&
                                it.npcId.isNotBlank()
                        }
                        val successor = if (!kin && rel.sectId != null) {
                            character.relationships
                                .filter {
                                    it.isAlive && it.sectId == rel.sectId &&
                                        it.npcId != actor
                                }
                                .sortedBy { it.npcId }
                                .firstOrNull()
                        } else {
                            null
                        }
                        when {
                            kin -> kinSubject(rel.name, rel.sectId)
                            successor != null ->
                                EmergentEventComposer.AiSubject(
                                    id = successor.npcId,
                                    displayName =
                                        "${successor.name} (successor of ${rel.name})",
                                    sectId = sectNameOf(successor.sectId)
                                )
                            else -> null
                        }
                    }
                    rival != null -> EmergentEventComposer.AiSubject(
                        id = actor,
                        displayName = rival.name
                    )
                    // Actor no longer exists in the world: settle.
                    else -> null
                }
            }
        }
    }

    private fun markConsequenceFired(character: Character, consequenceId: String): Character {
        val ai = character.expansion.ai
        if (ai.scheduled.none { it.id == consequenceId && !it.fired }) return character
        return character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    scheduled = ai.scheduled.map { cons ->
                        if (cons.id == consequenceId) cons.copy(fired = true) else cons
                    }
                )
            )
        )
    }

    /**
     * Enqueues a must-fired consequence snapshot. Never silently
     * evicts: at the cap it evicts the oldest non-consequence pending
     * entry and logs the loss (life log + chronicle); if every pending
     * entry is itself a must-fired consequence, the queue exceeds the
     * cap instead of discarding one, and that is logged too.
     */
    private fun enqueuePending(character: Character, event: GameEvent): Character {
        val pending = character.expansion.pendingEvents
        if (pending.any { it.id == event.id }) return character
        if (pending.size < GameEngine.MAX_PENDING_EVENTS) {
            return character.copy(
                expansion = character.expansion.copy(
                    pendingEvents = pending + event
                )
            )
        }
        val evictable = pending.firstOrNull { ":cons_" !in it.id }
        val age = character.currentAge
        return if (evictable != null) {
            val kept = pending.filterNot { it.id == evictable.id } + event
            val logged = character.copy(
                expansion = character.expansion.copy(pendingEvents = kept),
                lifeLog = (listOf(
                    LifeLogEntry(
                        age = age,
                        textEn = "An old matter (${evictable.id}) was crowded out by a reckoning that could not wait.",
                        textAr = "زاحمت محاسبة لا تحتمل الانتظار أمرًا قديمًا (${evictable.id}) فأُزيح.",
                        textZh = "一桩不能再等的清算挤掉了旧事（${evictable.id}）。"
                    )
                ) + character.lifeLog).take(120)
            )
            ChronicleEngine.append(
                logged,
                ChronicleEntry(
                    age = age,
                    kind = "PENDING_CROWDED_OUT",
                    actorId = "player",
                    textEn = "At $age, a pending matter (${evictable.id}) was crowded out by a must-fired reckoning.",
                    textAr = "في سن $age، أُزيح أمر معلّق (${evictable.id}) أمام محاسبة لا تحتمل التأجيل.",
                    textZh = "${age}岁时，一件待办之事（${evictable.id}）被迫为清算让路。",
                    importance = 1
                )
            )
        } else {
            val logged = character.copy(
                expansion = character.expansion.copy(
                    pendingEvents = pending + event
                ),
                lifeLog = (listOf(
                    LifeLogEntry(
                        age = age,
                        textEn = "Too many reckonings came due at once; none was turned away.",
                        textAr = "استحقت محاسبات كثيرة دفعة واحدة؛ ولم تُردّ أيٌّ منها.",
                        textZh = "多桩清算同时到期，无一被拒之门外。"
                    )
                ) + character.lifeLog).take(120)
            )
            ChronicleEngine.append(
                logged,
                ChronicleEntry(
                    age = age,
                    kind = "PENDING_OVER_CAP",
                    actorId = "player",
                    textEn = "At $age, reckonings queued beyond the usual limit rather than be discarded.",
                    textAr = "في سن $age، اصطفّت المحاسبات فوق الحد المعتاد بدل أن تُهمل.",
                    textZh = "${age}岁时，清算排队超限，也不愿被丢弃。",
                    importance = 1
                )
            )
        }
    }

    // ------------------------------------------------------ subject picking

    /**
     * Emergent subject candidates, most salient first: NPC agents with
     * a telegraphed intent or a strong memory of the player, sect
     * agents fixated on the player or at war, then the world. The pick
     * rolls on a forked stream among the top few so the same grudge
     * holder does not headline every beat.
     */
    private fun pickSubject(
        character: Character,
        allSects: List<SectInfo>,
        rng: SeededRNG
    ): EmergentEventComposer.AiSubject {
        val ai = character.expansion.ai
        val sectById = allSects.associateBy { it.id }
        val relById = character.relationships.associateBy { it.npcId }
        val rivalByAgentId = character.expansion.worldState.rivals
            .associateBy { NpcAgentEngine.rivalAgentId(it.id) }

        data class Candidate(
            val subject: EmergentEventComposer.AiSubject,
            val salience: Int
        )

        val candidates = mutableListOf<Candidate>()
        for (agent in ai.npcAgents.sortedBy { it.npcId }) {
            val rel = relById[agent.npcId]
            val rival = rivalByAgentId[agent.npcId]
            if (rel == null && rival == null) continue
            if (rel != null && !rel.isAlive) continue
            val strongest = agent.memories.maxOfOrNull { it.salience } ?: 0
            val intentBonus = when (agent.intent) {
                NpcActionKind.REVENGE.name, NpcActionKind.HARM_PLAYER.name -> 60
                NpcActionKind.AID_PLAYER.name, NpcActionKind.GIFT.name,
                NpcActionKind.REPAY_FAVOR.name -> 45
                "" -> 0
                else -> 20
            }
            val salience = strongest + intentBonus
            if (salience < 40) continue
            candidates += Candidate(
                subject = EmergentEventComposer.AiSubject(
                    id = agent.npcId,
                    displayName = rel?.name ?: rival?.name ?: "",
                    sectId = rel?.sectId?.let { sectById[it]?.nameEn } ?: ""
                ),
                salience = salience
            )
        }
        val warSectIds = ai.diplomacy.entries
            .filter { it.value <= AiTuning.DIPLOMACY_WAR_THRESHOLD }
            .flatMap { it.key.split("|") }
            .toSet()
        for (agent in ai.sectAgents.sortedBy { it.sectId }) {
            val salience = agent.playerAttention +
                if (agent.sectId in warSectIds) 40 else 0
            if (salience < 55) continue
            candidates += Candidate(
                subject = EmergentEventComposer.AiSubject(
                    id = agent.sectId,
                    displayName = sectById[agent.sectId]?.nameEn ?: "",
                    sectId = sectById[agent.sectId]?.nameEn ?: "",
                    kind = "SECT"
                ),
                salience = salience
            )
        }
        // Phase 2 subjects compete on the same salience scale: a family
        // at stance extreme or in open feud, a hot local hunt, and an
        // extreme local price index. Prefixed ids match subjectForActor.
        for (family in ai.families.sortedBy { it.familyId }) {
            if (family.familyId == FamilyAiSupport.PLAYER_FAMILY_ID) {
                continue
            }
            val stanceMagnitude = kotlin.math.abs(family.stanceToPlayer)
            val inFeud = AiPhase2Eligibility.familyFeudEligible(family)
            if (!inFeud && family.stanceToPlayer < 50) continue
            val headName = character.relationships
                .firstOrNull { it.npcId == family.headNpcId && it.isAlive }?.name
            candidates += Candidate(
                subject = EmergentEventComposer.AiSubject(
                    id = "family:${family.familyId}",
                    displayName = when {
                        headName != null && family.surname.isNotBlank() ->
                            "$headName of the ${family.surname} family"
                        family.surname.isNotBlank() ->
                            "the ${family.surname} family"
                        else -> headName ?: "the aggrieved family"
                    },
                    sectId = family.sectId.let { sectById[it]?.nameEn } ?: ""
                ),
                salience = stanceMagnitude + if (inFeud) 30 else 0
            )
        }
        val currentRegion = character.location.region.canonical().name
        val hottestHere = ai.wanted
            .filter { it.regionId == currentRegion }
            .sortedWith(
                compareByDescending<WantedRecord> { it.heat }
                    .thenBy { it.authorityId }
            )
            .firstOrNull()
        if (hottestHere != null && hottestHere.heat >= 40) {
            candidates += Candidate(
                subject = EmergentEventComposer.AiSubject(
                    id = "law:${hottestHere.authorityId}",
                    displayName = when (hottestHere.authorityId.uppercase()) {
                        "IMPERIAL_WATCH" -> "the Imperial Watch"
                        "CITY_GUARD" -> "the city guard"
                        "SECT_LAW" -> "the sect law hall"
                        else -> sectById[hottestHere.authorityId]?.nameEn
                            ?: "the pursuing authority"
                    },
                    sectId = sectById[hottestHere.authorityId]?.nameEn ?: ""
                ),
                salience = hottestHere.heat + 40
            )
        }
        val localMarket = MarketEngine.marketIn(character, currentRegion)
        if (localMarket != null) {
            val extremeDeviation = localMarket.priceIndex.values
                .filter { it >= 1600 || it <= 600 }
                .maxOfOrNull { kotlin.math.abs(it - AiTuning.PRICE_INDEX_BASE_PERMILLE) }
            if (extremeDeviation != null) {
                candidates += Candidate(
                    subject = EmergentEventComposer.AiSubject(
                        id = "market:$currentRegion",
                        displayName = "the " +
                            character.location.region.canonical().labelEn +
                            " market"
                    ),
                    salience = (60 + (extremeDeviation - 600) / 25)
                        .coerceAtMost(110)
                )
            }
        }
        // Phase 3: the world itself competes when a world gate is
        // open here (contested region, local disaster, fresh era,
        // recent migration) so world_* beats can headline instead
        // of only surfacing when nobody else is salient. Salience
        // 70..110 on the same scale as law/market candidates.
        val worldSalience = when {
            AiPhase3Eligibility.contestedHere(character) ->
                90 + AiPhase3Eligibility.warExhaustionHere(character) / 5
            ai.disasters.any {
                AiSanitizer.canonicalRegionId(it.regionId) ==
                    currentRegion &&
                    it.phase.trim().uppercase() == "ACTIVE"
            } -> 95
            ai.disasters.any {
                AiSanitizer.canonicalRegionId(it.regionId) ==
                    currentRegion &&
                    it.phase.trim().uppercase() == "WARNING"
            } -> 80
            AiPhase3Eligibility.eraJustBegan(character) -> 70
            AiPhase3Eligibility.recentMigrationTouchingHere(
                character, AiPhase3Eligibility.MIGRATION_RECENT_YEARS
            ) -> 75
            else -> 0
        }
        if (worldSalience > 0) {
            candidates += Candidate(
                subject = EmergentEventComposer.AiSubject(
                    id = "world",
                    displayName = "the " +
                        character.location.region.canonical().labelEn +
                        " roads",
                    kind = "WORLD"
                ),
                salience = worldSalience.coerceAtMost(110)
            )
        }
        if (candidates.isEmpty()) {
            return EmergentEventComposer.AiSubject(id = "world")
        }
        val ranked = candidates.sortedWith(
            compareByDescending<Candidate> { it.salience }
                .thenBy { it.subject.id }
        )
        val pool = ranked.take(3)
        val pick = rng.fork("ai-emergent-subject-${character.currentAge}")
            .nextInt(0 until pool.size)
        return pool[pick].subject
    }

    // --------------------------------------------------------- deed recording

    /**
     * Post-resolve AI bookkeeping for one event choice. Notable
     * outcomes enter the deed ledger (witnesses chosen from same-sect
     * and close relationships) and write memories onto witness/target
     * agents. A composed ai_* event additionally feeds its subject
     * agent a memory valenced by the branch taken — kind, cruel, or
     * cunning — and records a deed even when the raw deltas were too
     * small to classify, because the world staged that beat on
     * purpose. Foreign or malformed ai_ ids degrade to the plain
     * classified-deed path; nothing here throws on unknown ids.
     */
    fun recordEventOutcome(
        character: Character,
        event: GameEvent,
        choice: EventChoice,
        success: Boolean,
        cons: EventConsequences,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive) return character
        val templateId = AiDirector.templateIdOf(event)
        val template = templateId?.let { AiEventTemplates.byId[it] }
        val subjectId = if (template != null) subjectIdOf(event) else null
        // Decode prefixed subjects (composer sanitizes ':' to '_'
        // in event ids): family:<familyId> resolves to that house
        // as the deed target, so FamilyAgentEngine.onDeed touches
        // the family itself; law:/market: subjects are authorities
        // /places, not people — no fake NPC target or agent memory.
        val decodedFamilyId = subjectId?.let { segment ->
            if (!segment.startsWith("family_")) {
                null
            } else {
                character.expansion.ai.families.firstOrNull { family ->
                    sanitizeSubject("family:${family.familyId}") ==
                        segment ||
                        sanitizeSubject(family.familyId) == segment
                }?.familyId
            }
        }
        val isPrefixedNonPerson = subjectId != null &&
            (subjectId.startsWith("family_") ||
                subjectId.startsWith("law_") ||
                subjectId.startsWith("market_") ||
                subjectId == "world" || subjectId == "imperial_court")
        val subjectAgentId = if (isPrefixedNonPerson) {
            null
        } else {
            subjectId?.let { resolveAgentId(character, it) }
        }
        val targetId = when {
            decodedFamilyId != null -> decodedFamilyId
            isPrefixedNonPerson -> ""
            subjectAgentId != null -> subjectAgentId
            subjectId != null && subjectId.startsWith("kin_of_") ->
                subjectId.removePrefix("kin_of_").takeIf { kinId ->
                    character.relationships.any { it.npcId == kinId }
                } ?: ""
            else -> subjectId ?: ""
        }
        val witnesses = witnessesFor(character, excludeId = targetId)

        val classified = ConsequenceLedgerEngine.recordClassified(
            character = character,
            cons = cons,
            category = event.category,
            targetId = targetId,
            witnessIds = witnesses,
            rng = rng
        )
        var result: Character
        var deed: DeedRecord?
        if (classified != null) {
            result = classified.character
            deed = classified.deed
        } else if (template != null) {
            val branch = branchOf(choice, success, cons)
            val kind = when (branch) {
                Branch.KIND -> DeedKind.HELP
                Branch.CRUEL -> DeedKind.HARM
                Branch.CUNNING -> DeedKind.NEUTRAL
            }
            val recorded = ConsequenceLedgerEngine.recordDeed(
                character = character,
                kind = kind,
                severity = AI_BEAT_DEED_SEVERITY,
                valence = branch.valence,
                targetId = targetId,
                witnessIds = witnesses,
                rng = rng
            )
            result = recorded.character
            deed = recorded.deed
        } else if (cons.addFlags.any { it.startsWith("AI_WORLD_") }) {
            // A world beat whose template is unknown to this build
            // still lands its flag effect; no deed is invented.
            result = character
            deed = null
        } else {
            return character
        }

        if (deed != null) {
            result = writeDeedMemories(result, deed, rng)
            if (template != null && subjectAgentId != null &&
                deed.visibility != ConsequenceLedgerEngine.VISIBILITY_SECRET
            ) {
                // Force-include the subject so its memory always lands.
                result = npcEngine.materialize(
                    result, rng, forceIncludeIds = setOf(subjectAgentId)
                )
                val branch = branchOf(choice, success, cons)
                result = writeMemory(
                    character = result,
                    agentId = subjectAgentId,
                    memory = AgentMemory(
                        deedId = deed.id,
                        kind = deed.kind,
                        valence = branch.valence,
                        salience = maxOf(deed.severity, AI_BEAT_MEMORY_SALIENCE),
                        age = character.currentAge,
                        subjectId = "player"
                    )
                )
            }
        }
        if (deed != null) {
            // Phase 2: families and the law react to the same deed,
            // then the legacy bounty summary is re-synced.
            result = FamilyAgentEngine.onDeed(result, deed)
            if ("AI_WORLD_REFUGEE_TURNED_AWAY" !in cons.addFlags) {
                result = LawAndWantedEngine.onDeed(result, deed)
                result = LawAndWantedEngine.syncLegacyBounty(result)
            }
        }
        // Phase 3: world-template flags tip the war / disaster /
        // ledger for real, then are consumed so a stale flag cannot
        // re-tip a later war.
        result = applyWorldFlags(result, cons, success, deed, rng)
        return AiSanitizer.sanitize(result)
    }

    /**
     * Maps AI_WORLD_* choice flags (AiWorldEventTemplates) onto real
     * effects. The flag carries no region/sect, so the target
     * derives deterministically from the state that GATED the
     * template (AiPhase3Eligibility), not blindly from where the
     * player stands: relief targets the matching disaster's region
     * (famine for RELIEF_*, warning for PREPARED, mine collapse for
     * RESCUE_MINE, plague for QUARANTINE — the plague gate fires
     * for a severe plague ANYWHERE), refugee shelter targets a
     * contested region (its gate is any-contested), peace/secrets
     * target the contested or settled-truce region. The player's
     * region wins ties; otherwise strongest severity / exhaustion,
     * then regionId. War aid keeps the player's region (its siege
     * gate is player-region). Every flag lands somewhere:
     *
     *  - AID_DEFENDER / AID_ATTACKER (success 8, failure 3) and
     *    AID_SUPPLY (4) -> TerritoryWarEngine.applyPlayerWarAid to
     *    the controller / contestant (player's sect plants its
     *    banner on unclaimed land; no side = deed + consequences
     *    only, documented no-op). This return path has no gossip
     *    channel, so relief and war aid surface as world-history
     *    lines (DISASTER_RELIEF / TERRITORY_AID / flip / claim)
     *    instead of dropped gossip seeds.
     *  - RELIEF_GRAIN 40 / RELIEF_REBUILD 30 / PREPARED 35 /
     *    RESCUE_MINE 40 / QUARANTINE 35 / REFUGEE_SHELTER 25 ->
     *    DisasterEngine.applyRelief in the gating region; when no
     *    disaster is there to soften (war refugees), that region's
     *    prosperity +2 instead, so the silver still lands.
     *  - EXPLOIT_* / TRADE_THROUGH_PLAGUE / ROB_MIGRANTS /
     *    SELL_SECRETS, and SMUGGLING when it is the war-cargo
     *    choice (success with negative karma, or caught) -> the
     *    deed already recorded above is the ledger path; when that
     *    deed was not criminal a supplementary CRIME deed
     *    (severity 45, valence -60, region + controller as sect)
     *    opens the law case, so exploitation risks heat. Two
     *    choices mint NO crime deed and no law heat, matching
     *    their text: medicine smuggling that succeeds with clean
     *    hands (success, positive karma — "profited with clean
     *    hands") and REFUGEE_TURNED_AWAY (a cold conscience, not
     *    a crime; its HARM deed sits below the law-case severity).
     *  - PEACE_ENVOY / SELL_SECRETS -> contested warExhaustion
     *    +15/+5 (envoy success/failure) or -10 (secrets); in a
     *    SETTLED truce (no contest, truce still holding) they
     *    instead extend / shorten truceUntilAge by 2 years
     *    (extend capped at age+15, shorten floored at the current
     *    age so the truce expires now), with a history line —
     *    never a silent no-op against a cleared contest.
     *    ESCORT/HIRE_MIGRANTS -> regional prosperity +2; ERA_* ->
     *    deed + consequences only (template doc: standing
     *    flavour, no engine call).
     *
     * Consumed flags are removed from character.flags (EventEngine
     * added them via addFlags before this call).
     */
    private fun applyWorldFlags(
        character: Character,
        cons: EventConsequences,
        success: Boolean,
        deed: DeedRecord?,
        rng: SeededRNG
    ): Character {
        val flags = cons.addFlags
            .filter { it.startsWith("AI_WORLD_") }
            .distinct().sorted()
        if (flags.isEmpty()) return character
        var result = character
        val region = result.location.region.canonical().name
        val age = result.currentAge
        fun territoryIn(regionId: String) =
            result.expansion.ai.territories.firstOrNull {
                AiSanitizer.canonicalRegionId(it.regionId) == regionId
            }
        fun territory() = territoryIn(region)

        /** Region of the strongest matching disaster, player first. */
        fun disasterRegion(
            kind: DisasterKind?,
            phases: Set<DisasterPhase>
        ): String? = result.expansion.ai.disasters
            .filter { disaster ->
                (kind == null ||
                    disaster.kind.trim().uppercase() == kind.name) &&
                    phases.any {
                        it.name == disaster.phase.trim().uppercase()
                    } &&
                    AiSanitizer.canonicalRegionId(disaster.regionId) != null
            }
            .sortedWith(
                compareByDescending<com.example.data.model.DisasterState> {
                    AiSanitizer.canonicalRegionId(it.regionId) == region
                }.thenByDescending { it.severity }
                    .thenBy {
                        AiSanitizer.canonicalRegionId(it.regionId)
                    }.thenBy { it.id }
            ).firstOrNull()
            ?.let { AiSanitizer.canonicalRegionId(it.regionId) }

        /** Contested region, player's first, then most exhausted. */
        fun contestedRegion(): String? =
            result.expansion.ai.territories
                .filter { it.contestedBySectId.isNotBlank() }
                .mapNotNull { territory ->
                    AiSanitizer.canonicalRegionId(territory.regionId)
                        ?.let { it to territory }
                }
                .sortedWith(
                    compareByDescending<Pair<String, com.example.data.model.TerritoryState>> {
                        it.first == region
                    }.thenByDescending { it.second.warExhaustion }
                        .thenBy { it.first }
                ).firstOrNull()?.first

        /** Settled-truce region (holding, uncontested), player first. */
        fun settledTruceRegion(): String? =
            result.expansion.ai.territories
                .filter {
                    it.contestedBySectId.isBlank() &&
                        it.truceUntilAge > age
                }
                .mapNotNull { territory ->
                    AiSanitizer.canonicalRegionId(territory.regionId)
                        ?.let { it to territory }
                }
                .sortedWith(
                    compareByDescending<Pair<String, com.example.data.model.TerritoryState>> {
                        it.first == region
                    }.thenByDescending { it.second.truceSettledAge }
                        .thenBy { it.first }
                ).firstOrNull()?.first

        fun bumpProsperity(points: Int, regionId: String = region) {
            val ai = result.expansion.ai
            val populations = ai.populations.map { population ->
                if (AiSanitizer.canonicalRegionId(population.regionId) ==
                    regionId
                ) {
                    population.copy(
                        prosperity = (population.prosperity + points)
                            .coerceIn(0, 100)
                    )
                } else {
                    population
                }
            }
            if (populations != ai.populations) {
                result = result.copy(
                    expansion = result.expansion.copy(
                        ai = ai.copy(populations = populations)
                    )
                )
            }
        }
        fun relief(magnitude: Int, targetRegion: String?) {
            val target = targetRegion ?: region
            val (relieved, effects) = DisasterEngine.applyRelief(
                result, target, magnitude
            )
            if (effects.historyEntries.isEmpty() &&
                relieved == result
            ) {
                bumpProsperity(2, target)
            } else {
                result = relieved
            }
        }
        /**
         * Envoy/secrets pressure: exhaustion while contested,
         * truce length while settled (see doc). [exhaustionPoints]
         * and [truceYears] carry opposite signs by design.
         */
        fun peacePressure(exhaustionPoints: Int, truceYears: Int) {
            val contested = contestedRegion()
            if (contested != null) {
                val ai = result.expansion.ai
                val territories = ai.territories.map { territory ->
                    if (AiSanitizer.canonicalRegionId(
                            territory.regionId
                        ) == contested &&
                        territory.contestedBySectId.isNotBlank()
                    ) {
                        territory.copy(
                            warExhaustion = (
                                territory.warExhaustion +
                                    exhaustionPoints
                                ).coerceIn(0, 100)
                        )
                    } else {
                        territory
                    }
                }
                if (territories != ai.territories) {
                    result = result.copy(
                        expansion = result.expansion.copy(
                            ai = ai.copy(territories = territories)
                        )
                    )
                }
                return
            }
            val settled = settledTruceRegion() ?: return
            val ai = result.expansion.ai
            var changed = false
            val territories = ai.territories.map { territory ->
                if (AiSanitizer.canonicalRegionId(territory.regionId) ==
                    settled
                ) {
                    val until = (territory.truceUntilAge + truceYears)
                        .coerceIn(age, age + 15)
                    if (until != territory.truceUntilAge) {
                        changed = true
                    }
                    territory.copy(truceUntilAge = until)
                } else {
                    territory
                }
            }
            if (!changed) return
            result = result.copy(
                expansion = result.expansion.copy(
                    ai = ai.copy(territories = territories)
                )
            )
            val label = RegionId.activeRegions
                .firstOrNull { it.name == settled }
            val extended = truceYears > 0
            result = WorldHistoryEngine.append(
                result,
                WorldHistoryEntry(
                    age = age,
                    kind = if (extended) {
                        "TERRITORY_TRUCE_EXTENDED"
                    } else {
                        "TERRITORY_TRUCE_SHORTENED"
                    },
                    regionId = settled,
                    actorId = "player",
                    eraKind = result.expansion.ai.era.kind,
                    textEn = if (extended) {
                        "Your envoy work stretches the truce over " +
                            "${label?.labelEn ?: settled}; banners " +
                            "stay lowered a while longer."
                    } else {
                        "Secrets you sold shorten the truce over " +
                            "${label?.labelEn ?: settled}; banners " +
                            "may rise sooner than promised."
                    },
                    textAr = if (extended) {
                        "مدّ عملك كرسول الهدنة فوق " +
                            "${label?.labelAr ?: settled}؛ تبقى " +
                            "الرايات منخفضة مدة أطول."
                    } else {
                        "قصّرت الأسرار التي بعتها الهدنة فوق " +
                            "${label?.labelAr ?: settled}؛ قد " +
                            "ترتفع الرايات قبل الموعد."
                    },
                    textZh = if (extended) {
                        "你的斡旋延长了${label?.labelZh ?: settled}的停火，旗帜再低垂些时日。"
                    } else {
                        "你卖出的秘密缩短了${label?.labelZh ?: settled}的停火，旗帜或将提前升起。"
                    },
                    importance = 2
                )
            )
        }
        fun exploitDeedIfNeeded(requireCrimeKind: Boolean = false) {
            val criminal = deed != null && (
                if (requireCrimeKind) {
                    deed.kind == DeedKind.CRIME
                } else {
                    deed.kind in setOf(
                        DeedKind.CRIME, DeedKind.THEFT, DeedKind.MURDER,
                        DeedKind.BETRAYAL
                    )
                }
            ) && deed.severity >= LawAndWantedEngine.MIN_CASE_SEVERITY
            if (criminal) return
            val recorded = ConsequenceLedgerEngine.recordDeed(
                character = result,
                kind = DeedKind.CRIME,
                severity = 45,
                valence = -60,
                witnessIds = witnessesFor(result),
                sectId = territory()?.controllerSectId ?: "",
                regionId = region,
                rng = rng
            )
            result = recorded.character
            val crimeDeed = recorded.deed ?: return
            result = writeDeedMemories(result, crimeDeed, rng)
            result = FamilyAgentEngine.onDeed(result, crimeDeed)
            result = LawAndWantedEngine.onDeed(result, crimeDeed)
            result = LawAndWantedEngine.syncLegacyBounty(result)
        }
        val activeOrWarning = setOf(
            DisasterPhase.ACTIVE, DisasterPhase.WARNING
        )
        for (flag in flags) {
            when (flag) {
                "AI_WORLD_AID_DEFENDER" -> {
                    val side = territory()?.controllerSectId
                        ?.ifBlank { null } ?: result.sectId ?: ""
                    result = TerritoryWarEngine.applyPlayerWarAid(
                        result, region, side, if (success) 8 else 3
                    )
                }
                "AI_WORLD_AID_ATTACKER" -> {
                    val side = territory()?.contestedBySectId
                        ?.ifBlank { null }
                        ?: result.sectId?.takeIf {
                            it != territory()?.controllerSectId
                        } ?: ""
                    result = TerritoryWarEngine.applyPlayerWarAid(
                        result, region, side, if (success) 8 else 3
                    )
                }
                "AI_WORLD_AID_SUPPLY" -> {
                    val side = territory()?.controllerSectId
                        ?.ifBlank { null } ?: result.sectId ?: ""
                    result = TerritoryWarEngine.applyPlayerWarAid(
                        result, region, side, 4
                    )
                }
                "AI_WORLD_RELIEF_GRAIN" -> relief(
                    40,
                    disasterRegion(DisasterKind.FAMINE, activeOrWarning)
                )
                "AI_WORLD_RELIEF_REBUILD" -> relief(
                    30,
                    disasterRegion(DisasterKind.FAMINE, activeOrWarning)
                )
                "AI_WORLD_PREPARED" -> relief(
                    35,
                    disasterRegion(null, setOf(DisasterPhase.WARNING))
                )
                "AI_WORLD_RESCUE_MINE" -> relief(
                    40,
                    disasterRegion(
                        DisasterKind.MINE_COLLAPSE, activeOrWarning
                    )
                )
                "AI_WORLD_QUARANTINE" -> relief(
                    35,
                    disasterRegion(DisasterKind.PLAGUE, activeOrWarning)
                )
                "AI_WORLD_REFUGEE_SHELTER" -> relief(
                    25, contestedRegion()
                )
                "AI_WORLD_EXPLOIT_FAMINE", "AI_WORLD_EXPLOIT_DISASTER",
                "AI_WORLD_TRADE_THROUGH_PLAGUE",
                "AI_WORLD_ROB_MIGRANTS" -> exploitDeedIfNeeded()
                "AI_WORLD_SMUGGLING" -> {
                    // Medicine run that lands clean (success,
                    // positive karma) mints no crime; war cargo
                    // and getting caught still do.
                    if (!(success && cons.karma > 0)) {
                        exploitDeedIfNeeded()
                    }
                }
                // Turning refugees away: conscience, not crime.
                "AI_WORLD_REFUGEE_TURNED_AWAY" -> Unit
                "AI_WORLD_SELL_SECRETS" -> {
                    exploitDeedIfNeeded(requireCrimeKind = true)
                    peacePressure(
                        exhaustionPoints = -10, truceYears = -2
                    )
                }
                "AI_WORLD_PEACE_ENVOY" -> peacePressure(
                    exhaustionPoints = if (success) 15 else 5,
                    truceYears = 2
                )
                "AI_WORLD_ESCORT_MIGRANTS",
                "AI_WORLD_HIRE_MIGRANTS" -> bumpProsperity(2)
                else -> Unit // ERA_* and future flags: deed + cons only
            }
        }
        // Consume: a stale AI_WORLD_* flag must never re-tip later.
        val remaining = result.flags - flags.toSet()
        if (remaining != result.flags) {
            result = result.copy(flags = remaining)
        }
        return result
    }

    /**
     * Notable activity deeds, recorded beside gossip generation.
     * Severity is capped below the ledger's consequence thresholds:
     * repeatable activities move reputation and memories, but delayed
     * consequences stay the province of event deeds, so grinding one
     * crime activity cannot queue a stack of court summons.
     */
    fun recordActivityDeed(
        character: Character,
        activity: ActivityInfo,
        rng: SeededRNG
    ): Character {
        if (!character.isAlive) return character
        val category = activity.category.uppercase()
        val classification: Triple<DeedKind, Int, Int>? = when {
            activity.karmaDelta <= -3 -> Triple(
                if (category == "CRIME") DeedKind.CRIME else DeedKind.HARM,
                (30 + -activity.karmaDelta * 4).coerceAtMost(ACTIVITY_DEED_SEVERITY_CAP),
                -55
            )
            category == "COMBAT" && activity.reputationDelta >= 3 -> Triple(
                DeedKind.DUEL_WIN,
                (34 + activity.reputationDelta * 3).coerceAtMost(ACTIVITY_DEED_SEVERITY_CAP),
                45
            )
            activity.karmaDelta >= 3 -> Triple(
                if (activity.wealthDelta < 0 || activity.wealthCost > 0) {
                    DeedKind.GENEROSITY
                } else {
                    DeedKind.HELP
                },
                (28 + activity.karmaDelta * 4).coerceAtMost(ACTIVITY_DEED_SEVERITY_CAP),
                50
            )
            activity.id.contains("sect", ignoreCase = true) &&
                activity.reputationDelta >= 3 -> Triple(
                DeedKind.SECT_SERVICE,
                (30 + activity.reputationDelta * 3).coerceAtMost(ACTIVITY_DEED_SEVERITY_CAP),
                45
            )
            category == "SOCIAL" && activity.reputationDelta >= 3 -> Triple(
                DeedKind.HELP,
                (26 + activity.reputationDelta * 3).coerceAtMost(ACTIVITY_DEED_SEVERITY_CAP),
                40
            )
            else -> null
        }
        val (kind, severity, valence) = classification ?: return character
        // One activity deed per age + kind: repeating the same activity
        // in a year cannot grind audience reputation or memories.
        val alreadyRecorded = character.expansion.ai.deeds.any {
            it.age == character.currentAge && it.kind == kind
        }
        if (alreadyRecorded) return character
        val recorded = ConsequenceLedgerEngine.recordDeed(
            character = character,
            kind = kind,
            severity = severity,
            valence = valence,
            witnessIds = witnessesFor(character),
            rng = rng
        )
        val deed = recorded.deed ?: return recorded.character
        var result = writeDeedMemories(recorded.character, deed, rng)
        result = FamilyAgentEngine.onDeed(result, deed)
        result = LawAndWantedEngine.onDeed(result, deed)
        result = LawAndWantedEngine.syncLegacyBounty(result)
        return AiSanitizer.sanitize(result)
    }

    /**
     * Deterministic witness pick: alive relationships ranked by shared
     * sect, close kinship/master bond, bond strength, and recency;
     * ties break by npcId. At most [MAX_WITNESSES], and only people
     * with some real connection score above zero.
     */
    fun witnessesFor(character: Character, excludeId: String = ""): List<String> {
        val playerSect = character.sectId
        return character.relationships
            .filter { it.isAlive && it.npcId.isNotBlank() && it.npcId != excludeId }
            .map { rel ->
                var score = kotlin.math.abs(rel.meter) +
                    rel.lastInteractionAge.coerceAtLeast(0)
                if (playerSect != null && rel.sectId == playerSect) score += 100
                if (rel.type in CLOSE_TYPES) score += 50
                rel.npcId to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(MAX_WITNESSES)
            .map { it.first }
            .sorted()
    }

    /**
     * Writes [deed] as a memory onto every witness and target agent,
     * materializing the roster first so a witness who was off-roster
     * still carries the memory. Witness valence is the deed's public
     * valence softened/hardened by their bond with the player; the
     * target feels it at full strength.
     */
    fun writeDeedMemories(character: Character, deed: DeedRecord, rng: SeededRNG): Character {
        // SECRET deeds write no witness/target memories until they leak
        // (tickYear replays this on the leak year).
        if (deed.visibility == ConsequenceLedgerEngine.VISIBILITY_SECRET) {
            return character
        }
        if (deed.witnessIds.isEmpty() && deed.targetId.isBlank()) return character
        // Force-include witnesses/target in the roster so the memory
        // write cannot be evicted by cap pressure.
        val forceIds = (deed.witnessIds + deed.targetId)
            .filter {
                it.isNotBlank() && it != "player" &&
                    !it.startsWith("family:") &&
                    !it.startsWith("law:") &&
                    !it.startsWith("market:")
            }
            .flatMap { listOf(it, NpcAgentEngine.rivalAgentId(it)) }
            .toSet()
        var result = npcEngine.materialize(character, rng, forceIncludeIds = forceIds)
        val relById = result.relationships.associateBy { it.npcId }
        val salience = deed.severity.coerceIn(10, 95)
        for (witnessId in deed.witnessIds.sorted()) {
            val agentId = resolveAgentId(result, witnessId) ?: continue
            val meter = relById[witnessId]?.meter ?: 0
            result = writeMemory(
                result, agentId,
                AgentMemory(
                    deedId = deed.id,
                    kind = deed.kind,
                    valence = (deed.valence + meter / 4)
                        .coerceIn(AiTuning.SIGNED_MIN, AiTuning.SIGNED_MAX),
                    salience = salience,
                    age = deed.age,
                    subjectId = deed.actorId
                )
            )
        }
        if (deed.targetId.isNotBlank() && deed.targetId != "player") {
            val agentId = resolveAgentId(result, deed.targetId)
            if (agentId != null) {
                result = writeMemory(
                    result, agentId,
                    AgentMemory(
                        deedId = deed.id,
                        kind = deed.kind,
                        valence = deed.valence,
                        salience = salience,
                        age = deed.age,
                        subjectId = deed.actorId
                    )
                )
            }
        }
        return result
    }

    /** Upserts one memory on one agent (same deedId replaces), capped. */
    private fun writeMemory(
        character: Character,
        agentId: String,
        memory: AgentMemory
    ): Character {
        val ai = character.expansion.ai
        if (ai.npcAgents.none { it.npcId == agentId }) return character
        val agents = ai.npcAgents.map { agent ->
            if (agent.npcId != agentId) {
                agent
            } else {
                val merged = (agent.memories.filter { it.deedId != memory.deedId } + memory)
                    .sortedWith(
                        compareByDescending<AgentMemory> { it.salience }
                            .thenByDescending { it.age }
                            .thenBy { it.deedId }
                    )
                    .take(AiTuning.MAX_MEMORIES_PER_AGENT)
                    .sortedWith(compareBy({ it.age }, { it.deedId }))
                agent.copy(memories = merged)
            }
        }
        return character.copy(
            expansion = character.expansion.copy(ai = ai.copy(npcAgents = agents))
        )
    }

    // ------------------------------------------------------------ branch read

    private enum class Branch(val valence: Int) {
        KIND(60), CRUEL(-70), CUNNING(-35)
    }

    /**
     * Which way the player took an ai_* beat, read from the applied
     * consequences (the branch that actually landed, success or
     * failure): generous/merciful deltas read kind, harmful deltas
     * cruel, and profit-without-virtue cunning. A failed kind attempt
     * still reads kind to the subject who saw the intent.
     */
    private fun branchOf(
        choice: EventChoice,
        success: Boolean,
        cons: EventConsequences
    ): Branch {
        val intended = if (success) cons else choice.successConsequences
        val score = intended.karma * 10 + intended.relationshipDelta * 3 +
            intended.reputation * 2
        return when {
            score >= 15 -> Branch.KIND
            intended.karma <= -2 || score <= -25 -> Branch.CRUEL
            intended.wealth > 0 && intended.karma <= 0 -> Branch.CUNNING
            score < 0 -> Branch.CUNNING
            else -> Branch.KIND
        }
    }

    /** Subject segment of an ai_<template>:<subject>:<age> event id. */
    private fun subjectIdOf(event: GameEvent): String? {
        if (!event.id.startsWith("ai_")) return null
        val parts = event.id.split(":")
        return parts.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    /**
     * Maps an event-subject id back to a roster agent id. Composer
     * sanitizes subject ids into the event id (rival:<id> becomes
     * rival_<id>), so matching runs through the same sanitization.
     */
    private fun resolveAgentId(character: Character, subjectId: String): String? {
        val agents = character.expansion.ai.npcAgents
        agents.firstOrNull { it.npcId == subjectId }?.let { return it.npcId }
        val sanitized = sanitizeSubject(subjectId)
        return agents.firstOrNull { sanitizeSubject(it.npcId) == sanitized }?.npcId
    }

    private fun sanitizeSubject(id: String): String =
        id.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")

    // ------------------------------------------------------------------ heir

    /**
     * Per-life AI reset for an heir starting at [heirStartAge]: NPC
     * agents, scheduled consequences, director pacing, and template
     * cooldowns start fresh; sect agents and diplomacy (institutions
     * outlive people) carry over with move cooldowns/last-move ages
     * rebased onto the heir's age scale; only grave deeds
     * (severity >= 50) remain, settled with full audiences as family
     * history — they never spread, leak, or judge the heir again;
     * audience reputation halves — the Jianghu remembers the name, not
     * the person. Pending events are cleared by the heir creator.
     */
    fun heirAi(parent: AiCoreState, heirStartAge: Int = 12): AiCoreState {
        val parentAge = parent.lastTickAge
        val sectAgents = parent.sectAgents.map { agent ->
            if (parentAge < 0) {
                // Unknown parent age scale: clear age stamps rather than
                // blocking sect moves for decades of the heir's life.
                agent.copy(lastMoveAge = -1, moveCooldowns = emptyMap())
            } else {
                agent.copy(
                    lastMoveAge = if (agent.lastMoveAge < 0) {
                        -1
                    } else {
                        (heirStartAge - (parentAge - agent.lastMoveAge)
                            .coerceAtLeast(0)).coerceAtLeast(-1)
                    },
                    moveCooldowns = agent.moveCooldowns
                        .mapValues { (_, until) ->
                            heirStartAge + (until - parentAge)
                                .coerceIn(0, AiTuning.SECT_WAR_COOLDOWN_YEARS)
                        }
                        .filterValues { it > heirStartAge }
                        .toSortedMap()
                )
            }
        }
        return AiCoreState(
            aiVersion = parent.aiVersion.coerceAtLeast(1),
            npcAgents = emptyList(),
            sectAgents = sectAgents,
            diplomacy = parent.diplomacy,
            deeds = parent.deeds
                .filter { it.severity >= HEIR_DEED_MIN_SEVERITY }
                .sortedWith(compareBy({ it.age }, { it.id }))
                .takeLast(AiTuning.MAX_DEEDS)
                .map { deed ->
                    deed.copy(
                        settled = true,
                        audiences = Audience.entries.map { it.name },
                        spread = 100
                    )
                },
            audienceReputation = parent.audienceReputation
                .mapValues { (_, value) -> value / 2 }
                .filterValues { it != 0 }
                .toSortedMap(),
            scheduled = emptyList(),
            director = DirectorState(tension = parent.director.tension / 2),
            chronicle = parent.chronicle.takeLast(HEIR_CHRONICLE_KEPT),
            lastTickAge = -1,
            templateLastFiredAge = emptyMap(),
            // Phase 2: families carry over (institutions outlive
            // people) with stance halved — the heir is not the parent —
            // while feuds and alliances persist; move age stamps are
            // rebased onto the heir's age scale like sect agents.
            // Markets carry whole. Wanted cools as a whole record:
            // heat, bounty, evidence and investigation all scale to
            // a third and status re-derives from the cooled heat —
            // the heir never inherits a SERVING sentence. Open crime
            // cases clear; kin links that still promise inheritance
            // (unmatured, or matured history preventing re-delivery)
            // carry over rebased instead of vanishing.
            families = parent.families.map { family ->
                family.copy(
                    stanceToPlayer = family.stanceToPlayer / 2,
                    lastMoveAge = rebasePastAge(
                        family.lastMoveAge, parentAge, heirStartAge
                    ),
                    moveCooldowns = rebaseCooldowns(
                        family.moveCooldowns, parentAge, heirStartAge
                    ),
                    heirBornAge = rebaseHeirBornAge(
                        family, parentAge, heirStartAge
                    ),
                    foundedAge = rebasePastAge(
                        family.foundedAge, parentAge, heirStartAge
                    ).coerceAtLeast(0)
                )
            },
            kinLinks = parent.kinLinks
                .filter { it.npcId.isNotBlank() }
                .distinctBy { it.npcId }
                .sortedWith(
                    compareBy<com.example.data.model.KinLink> {
                        it.maturedAge >= 0
                    }.thenByDescending { it.inheritedDeedIds.size }
                        .thenBy { it.npcId }
                )
                .take(AiTuning.MAX_KIN_LINKS)
                .map { link ->
                    link.copy(
                        maturedAge = if (link.maturedAge < 0) {
                            -1
                        } else {
                            // Matured stays matured on the new scale.
                            rebasePastAge(
                                link.maturedAge, parentAge, heirStartAge
                            ).coerceAtLeast(0)
                        }
                    )
                }
                .sortedBy { it.npcId },
            markets = parent.markets,
            wanted = parent.wanted.map { record ->
                val heat = (record.heat.coerceIn(0, 100)) / 3
                record.copy(
                    heat = heat,
                    bountySilver = if (record.heat > 0) {
                        record.bountySilver.coerceAtLeast(0L) * heat /
                            record.heat.coerceIn(1, 100)
                    } else {
                        0L
                    },
                    evidence = record.evidence.coerceIn(0, 100) / 3,
                    investigation =
                        record.investigation.coerceIn(0, 100) / 3,
                    lastCrimeAge = rebasePastAge(
                        record.lastCrimeAge, parentAge, heirStartAge
                    ),
                    statuteAge = rebaseFutureAge(
                        record.statuteAge, parentAge, heirStartAge
                    ),
                    status = when {
                        heat >= AiTuning.HEAT_HUNTED_MIN -> "HUNTED"
                        heat >= AiTuning.HEAT_HOT_MIN -> "HOT"
                        heat >= AiTuning.HEAT_WARM_MIN -> "WARM"
                        heat > 0 -> "COLD"
                        else -> "CLEARED"
                    },
                    safeHaven = heat == 0 && record.safeHaven
                )
            },
            crimeCases = emptyList(),
            // Phase 3: the land outlives the person. Territories,
            // populations, the era, and both world ledgers carry
            // over whole; disasters keep phase + yearsLeft intact
            // (a drought does not pause for a succession). Age
            // rebase rule, same distances-from-now logic as the
            // sect/family stamps above: functional past stamps
            // (lastChangeAge, truceSettledAge, forewarnedAge,
            // lastMigrationAge) go through rebasePastAge,
            // functional future stamps (truceUntilAge,
            // disasterCooldownUntilAge, era endsAge) keep their
            // remaining years (capped at the tuning maximum so a
            // corrupt stamp cannot block the heir's whole life),
            // and
            // started/history ages shift by the generation delta
            // (heirStartAge - parentAge) so order and elapsed time
            // survive — an event from before the heir's birth reads
            // as a negative age. Chronicle entries above keep their
            // parent-scale ages verbatim; world history cannot,
            // because the heir's own entries must sort after it.
            // Unknown parent scale (lastTickAge < 0): history ages
            // stay verbatim (chronicle precedent), functional
            // stamps clear, the era restarts its clock at 0 with
            // no scheduled end, and a disaster reads as just begun.
            territories = parent.territories.map { territory ->
                territory.copy(
                    truceUntilAge = rebaseCappedFutureAge(
                        territory.truceUntilAge, parentAge, heirStartAge,
                        AiTuning.WAR_TRUCE_YEARS
                    ),
                    truceSettledAge = rebasePastAge(
                        territory.truceSettledAge, parentAge,
                        heirStartAge
                    ),
                    lastChangeAge = rebasePastAge(
                        territory.lastChangeAge, parentAge, heirStartAge
                    )
                )
            },
            disasters = parent.disasters.map { disaster ->
                disaster.copy(
                    startedAge = if (parentAge < 0) {
                        heirStartAge
                    } else {
                        rebaseElapsedAge(
                            disaster.startedAge, parentAge, heirStartAge
                        )
                    },
                    forewarnedAge = rebasePastAge(
                        disaster.forewarnedAge, parentAge, heirStartAge
                    )
                )
            },
            populations = parent.populations.map { population ->
                population.copy(
                    lastMigrationAge = if (population.lastMigrationAge < 0) {
                        -100
                    } else {
                        rebasePastAge(
                            population.lastMigrationAge,
                            parentAge, heirStartAge
                        )
                    },
                    disasterCooldownUntilAge = rebaseCappedFutureAge(
                        population.disasterCooldownUntilAge, parentAge,
                        heirStartAge, DisasterEngine.COOLDOWN_YEARS
                    )
                )
            },
            era = parent.era.copy(
                startedAge = if (parentAge < 0) {
                    0
                } else {
                    rebaseElapsedAge(
                        parent.era.startedAge, parentAge, heirStartAge
                    )
                },
                endsAge = rebaseCappedFutureAge(
                    parent.era.endsAge, parentAge, heirStartAge,
                    AiTuning.ERA_MAX_YEARS
                )
            ),
            eraHistory = parent.eraHistory.map { record ->
                record.copy(
                    startedAge = rebaseElapsedAge(
                        record.startedAge, parentAge, heirStartAge
                    ),
                    endedAge = rebaseElapsedAge(
                        record.endedAge, parentAge, heirStartAge
                    )
                )
            },
            worldHistory = parent.worldHistory.map { entry ->
                entry.copy(
                    age = rebaseElapsedAge(
                        entry.age, parentAge, heirStartAge
                    )
                )
            },
            migrations = parent.migrations.map { migration ->
                migration.copy(
                    age = rebaseElapsedAge(
                        migration.age, parentAge, heirStartAge
                    )
                )
            }
        )
    }

    /** Past age stamp rebased to the heir's scale; -1/unknown stays -1. */
    private fun rebasePastAge(age: Int, parentAge: Int, heirStartAge: Int): Int =
        if (age < 0 || parentAge < 0) {
            -1
        } else {
            (heirStartAge - (parentAge - age).coerceAtLeast(0)).coerceAtLeast(-1)
        }

    /**
     * Heir birth stamp rebased: an already-adult heir stays adult
     * (born heirStartAge-16 at the earliest), and a named virtual
     * heir with no birth stamp gets a deterministic bounded one
     * (0..8 years old at heir start) instead of a promise that can
     * never mature. Known heirs (heirNpcId) read age from their
     * relationship, so their -1 stays -1.
     */
    private fun rebaseHeirBornAge(
        family: com.example.data.model.FamilyAgentState,
        parentAge: Int,
        heirStartAge: Int
    ): Int {
        if (family.heirBornAge < 0) {
            return if (family.heirName.isNotBlank() &&
                family.heirNpcId.isBlank()
            ) {
                heirStartAge - FamilyAiSupport.stableHash(
                    "${family.familyId}|${family.heirName}"
                ) % 9
            } else {
                -1
            }
        }
        if (parentAge < 0) {
            // Unknown parent scale: keep the heir a child promise
            // bounded inside the heir's own timeline.
            return heirStartAge - FamilyAiSupport.stableHash(
                "${family.familyId}|${family.heirName}"
            ) % 9
        }
        val heirAgeAtParent = (parentAge - family.heirBornAge)
            .coerceAtLeast(0)
        return if (heirAgeAtParent >= AiTuning.HEIR_MATURE_AGE) {
            heirStartAge - AiTuning.HEIR_MATURE_AGE
        } else {
            heirStartAge - heirAgeAtParent
        }
    }

    /** Future age stamp (statute) rebased; -1/unknown stays -1. */
    private fun rebaseFutureAge(age: Int, parentAge: Int, heirStartAge: Int): Int =
        if (age < 0 || parentAge < 0) {
            -1
        } else {
            heirStartAge + (age - parentAge).coerceAtLeast(0)
        }

    /**
     * Future age stamp rebased with remaining years capped at
     * [maxRemainingYears] (truce / era end); -1/unknown stays -1.
     */
    private fun rebaseCappedFutureAge(
        age: Int,
        parentAge: Int,
        heirStartAge: Int,
        maxRemainingYears: Int
    ): Int =
        if (age < 0 || parentAge < 0) {
            -1
        } else {
            heirStartAge + (age - parentAge)
                .coerceIn(0, maxRemainingYears)
        }

    /**
     * History / started age shifted by the generation delta so
     * order and elapsed time survive the succession; may go
     * negative (before the heir's birth). Unknown parent scale
     * keeps the stamp verbatim, like chronicle ages.
     */
    private fun rebaseElapsedAge(age: Int, parentAge: Int, heirStartAge: Int): Int =
        if (parentAge < 0) age else age + heirStartAge - parentAge

    /** Cooldown-until stamps rebased, expired ones dropped. */
    private fun rebaseCooldowns(
        cooldowns: Map<String, Int>,
        parentAge: Int,
        heirStartAge: Int
    ): Map<String, Int> =
        if (parentAge < 0) {
            emptyMap()
        } else {
            cooldowns
                .mapValues { (_, until) ->
                    heirStartAge + (until - parentAge)
                        .coerceIn(0, AiTuning.FAMILY_HOSTILE_COOLDOWN_YEARS)
                }
                .filterValues { it > heirStartAge }
                .toSortedMap()
        }

    // ---------------------------------------------------------------- gossip

    /**
     * Merges AI gossip seeds into the outcome gossip: seeds first
     * (newest), duplicates by id dropped (existing row wins), capped
     * at [MAX_GOSSIP]. Returns the existing list untouched when there
     * is nothing new, preserving instance identity for the
     * repository's unchanged-gossip skip.
     */
    fun mergeGossip(
        existing: List<GossipItem>,
        seeds: List<GossipItem>
    ): List<GossipItem> {
        if (seeds.isEmpty()) return existing
        val existingIds = existing.map { it.id }.toSet()
        val fresh = seeds
            .filter { it.id.isNotBlank() && it.id !in existingIds }
            .distinctBy { it.id }
        if (fresh.isEmpty()) return existing
        return (fresh + existing).take(MAX_GOSSIP)
    }

    private val CLOSE_TYPES = setOf(
        RelationshipType.FAMILY, RelationshipType.PARENT,
        RelationshipType.SPOUSE, RelationshipType.SIBLING,
        RelationshipType.CHILD, RelationshipType.MASTER
    )

    private const val AI_BEAT_DEED_SEVERITY = 35
    private const val AI_BEAT_MEMORY_SALIENCE = 55
    private const val ACTIVITY_DEED_SEVERITY_CAP = 45
    private const val HEIR_DEED_MIN_SEVERITY = 50
    private const val HEIR_CHRONICLE_KEPT = 12
}
