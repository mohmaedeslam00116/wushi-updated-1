package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.AgentGoalKind
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.DirectorState
import com.example.data.model.GameEvent
import com.example.data.model.NpcActionKind
import com.example.data.story.AiBeatTone
import com.example.data.story.AiEventTemplates

/**
 * Pacing director for emergent AI beats (Phase 1, WP-D).
 *
 * The director owns three decisions and nothing else — it never mutates a
 * Character, never rolls dice, and every decision carries human-readable
 * [reasons] so a balance pass (or a debug screen) can see *why* a beat was
 * allowed, blocked, or weighted the way it was:
 *
 *  1. [updateTension] — once per year, fold world pressure (sect war,
 *     bounty, hostile agents, due consequences) into DirectorState.tension;
 *     quiet years decay toward AiTuning.TENSION_RESTING, a crisis opens a
 *     relief window, and long calm builds escalation pressure instead of
 *     staying flat forever.
 *  2. [weightFor] / [explainWeight] — a 0.25..4.0 multiplier EventEngine
 *     (or the composer) can apply on top of its own calculateWeight:
 *     category novelty, tension-band fit, deed-ledger relevance, and sect
 *     context. It is a multiplier, not a replacement weight, so existing
 *     event balance is bent, never replaced.
 *  3. [emergentGate] — whether an emergent beat may surface at all this
 *     year: emergent cooldown, major-event gap, quiet-year/tension rules,
 *     relief window after a crisis, forced escalation after long calm.
 *
 * Caller contract: call [updateTension] once per year tick, then
 * [emergentGate]; when a beat actually surfaces call [recordEmergent] with
 * the same age so cooldowns/category gaps/quietYears stay truthful.
 * All thresholds come from [AiTuning]; this file holds no magic numbers
 * beyond the factor table documented per function.
 */
object AiDirector {

    /** Tension band derived from AiTuning thresholds. */
    enum class Band { QUIET, RISING, HIGH, CRISIS }

    /** Result of [updateTension]: the new state plus why tension moved. */
    data class TensionUpdate(
        val state: DirectorState,
        val delta: Int,
        val reasons: List<String>
    )

    /** Explainable weight: the clamped multiplier and every factor in it. */
    data class WeightDecision(val weight: Double, val reasons: List<String>)

    /**
     * Result of [emergentGate]. [forced] = long-calm escalation overrode
     * the tension band; [reliefWindow] = inside the post-crisis window
     * where a RELIEF beat is preferred; [escalation] mirrors [forced] for
     * callers that only care about the flavour.
     */
    data class EmergentGate(
        val allowed: Boolean,
        val reasons: List<String>,
        val forced: Boolean = false,
        val reliefWindow: Boolean = false,
        val escalation: Boolean = false
    )

    const val WEIGHT_MIN = 0.25
    const val WEIGHT_MAX = 4.0

    fun band(tension: Int): Band = when {
        tension >= AiTuning.TENSION_CRISIS_MIN -> Band.CRISIS
        tension >= AiTuning.TENSION_HIGH_MIN -> Band.HIGH
        tension >= AiTuning.TENSION_RISING_MIN -> Band.RISING
        else -> Band.QUIET
    }

    // ------------------------------------------------------------ tension

    /**
     * Fold one year of world pressure into tension. Pressure sources, each
     * capped so one source cannot pin tension at 100 alone:
     *  - sect war: +8 per diplomacy pair at/below the war threshold (cap +16)
     *  - bounty on the player: +4 / +8 / +12 by size (1 / 300 / 1000)
     *  - hostile agents: +3 each (cap +12) — a salient negative memory, a
     *    revenge goal aimed at the player, or a telegraphed hostile intent
     *  - due scheduled consequences: +4 each (cap +12)
     *  - a sect agent fixated on the player (attention at/above the act
     *    threshold): +4
     *  - Phase 2: current-region heat band +2/+4/+7/+10 (25/40/70/90),
     *    active family feud +3 each (cap +9), local price shock +5 with
     *    +3 for an extreme index (cap +8)
     * With no pressure at all the year is quiet: tension decays toward
     * TENSION_RESTING by TENSION_QUIET_DECAY_PER_YEAR and quietYears grows.
     * Two shaping rules sit on top:
     *  - crisis -> relief window: in the 2..4 years after a crisis beat,
     *    tension sheds an extra 6/year so relief can land (gate agrees).
     *  - calm -> escalation: once quietYears reaches DIRECTOR_MAX_QUIET_YEARS
     *    in a quiet/rising band, +8/year of built-up pressure so the story
     *    cannot flatline; the gate forces a beat at the same threshold.
     * [crisisFired]/[reliefFired] report a beat that surfaced *this* year
     * outside [recordEmergent] (e.g. a living-world crisis); if the caller
     * uses recordEmergent for the beat, leave them false to avoid counting
     * the swing twice.
     */
    fun updateTension(
        character: Character,
        ai: AiCoreState = character.expansion.ai,
        age: Int = character.currentAge,
        crisisFired: Boolean = false,
        reliefFired: Boolean = false,
        worldPressure: Int = 0
    ): TensionUpdate {
        val state = ai.director
        val reasons = mutableListOf<String>()
        var pressure = 0

        val wars = ai.diplomacy.values.count { it <= AiTuning.DIPLOMACY_WAR_THRESHOLD }
        if (wars > 0) {
            val add = (wars * 8).coerceAtMost(16)
            pressure += add
            reasons += "sect war x$wars +$add"
        }
        val bountyAdd = when {
            character.bounty >= 1000L -> 12
            character.bounty >= 300L -> 8
            character.bounty > 0L -> 4
            else -> 0
        }
        if (bountyAdd > 0) {
            pressure += bountyAdd
            reasons += "bounty ${character.bounty} +$bountyAdd"
        }
        val hostile = ai.npcAgents.count { agent ->
            agent.memories.any {
                it.valence <= -40 && it.salience >= AiTuning.MEMORY_SALIENT_SALIENCE - 20
            } || agent.goals.any {
                (it.kind == AgentGoalKind.SEEK_REVENGE || it.kind == AgentGoalKind.AVENGE_KIN) &&
                    (it.targetId == "player" || it.targetId.isEmpty())
            } || agent.intent == NpcActionKind.HARM_PLAYER.name ||
                agent.intent == NpcActionKind.REVENGE.name
        }
        if (hostile > 0) {
            val add = (hostile * 3).coerceAtMost(12)
            pressure += add
            reasons += "hostile agents x$hostile +$add"
        }
        val due = ai.scheduled.count { !it.fired && it.dueAge <= age }
        if (due > 0) {
            val add = (due * 4).coerceAtMost(12)
            pressure += add
            reasons += "due consequences x$due +$add"
        }
        if (ai.sectAgents.any { it.playerAttention >= AiTuning.PLAYER_ATTENTION_ACT_THRESHOLD }) {
            pressure += 4
            reasons += "sect attention on player +4"
        }
        // Phase 2 pressure, capped like every source above so no single
        // system pins tension alone:
        //  - current-region heat band: +2 / +4 / +7 / +10 at 25/40/70/90
        //  - active family feud: +3 per feuding family (cap +9)
        //  - local price shock: +5 while a shock runs, +3 more when a
        //    local index is extreme (>= 1600 or <= 600 permille), cap +8
        val currentRegion = character.location.region.canonical().name
        // Read from the ai parameter (like every source above), not the
        // character, so a caller-supplied state is honoured whole.
        val heatHere = ai.wanted
            .filter { it.regionId == currentRegion }
            .maxOfOrNull { it.heat.coerceIn(0, AiTuning.STAT_MAX) } ?: 0
        val heatAdd = when {
            heatHere >= AiTuning.HEAT_HUNTED_MIN -> 10
            heatHere >= AiTuning.HEAT_HOT_MIN -> 7
            heatHere >= AiTuning.HEAT_WARM_MIN -> 4
            heatHere >= 25 -> 2
            else -> 0
        }
        if (heatAdd > 0) {
            pressure += heatAdd
            reasons += "local heat $heatHere +$heatAdd"
        }
        val feudingFamilies = ai.families.count { it.feudFamilyIds.isNotEmpty() }
        if (feudingFamilies > 0) {
            val add = (feudingFamilies * 3).coerceAtMost(9)
            pressure += add
            reasons += "family feud x$feudingFamilies +$add"
        }
        val localMarket = ai.markets.firstOrNull { it.regionId == currentRegion }
        if (localMarket != null) {
            var shockAdd = 0
            if (localMarket.shockYearsLeft > 0) shockAdd += 5
            if (localMarket.priceIndex.values.any { it >= 1600 || it <= 600 }) {
                shockAdd += 3
            }
            shockAdd = shockAdd.coerceAtMost(8)
            if (shockAdd > 0) {
                pressure += shockAdd
                reasons += "price shock +$shockAdd"
            }
        }
        // Phase 3 world pressure, computed and capped by
        // AiCoreEngine (era temper + contested regions + active
        // disasters; negative in a calm prosperous age). Default 0
        // keeps every pre-Phase-3 caller/test on the old math; the
        // clamp here is a second guard so no caller can pin or
        // crater tension with this source alone.
        val worldAdd = worldPressure.coerceIn(-12, 20)
        if (worldAdd != 0) {
            pressure += worldAdd
            reasons += "world pressure $worldAdd"
        }

        var tension = state.tension
        var quietYears = state.quietYears
        if (pressure == 0 && !crisisFired && !reliefFired) {
            val drift = (AiTuning.TENSION_RESTING - tension)
                .coerceIn(-AiTuning.TENSION_QUIET_DECAY_PER_YEAR, AiTuning.TENSION_QUIET_DECAY_PER_YEAR)
            tension += drift
            if (drift != 0) reasons += "quiet year decay $drift toward resting ${AiTuning.TENSION_RESTING}"
        } else {
            tension += pressure
        }
        // quietYears counts years with no emergent beat, pressure or not;
        // recordEmergent resets it when a beat actually surfaces.
        if (age > state.lastEmergentAge && !crisisFired && !reliefFired) quietYears += 1

        // Crisis -> relief window: shed tension faster for a few years.
        val sinceCrisis = age - state.lastCrisisAge
        if (sinceCrisis in 2..4 && !crisisFired) {
            tension -= 6
            reasons += "post-crisis relief window -6"
        }
        // Calm -> escalation: long quiet in a low band builds pressure.
        if (quietYears >= AiTuning.DIRECTOR_MAX_QUIET_YEARS &&
            band(tension) != Band.CRISIS && band(tension) != Band.HIGH
        ) {
            tension += 8
            reasons += "long calm escalation (quietYears=$quietYears) +8"
        }
        if (crisisFired) {
            tension += AiTuning.TENSION_CRISIS_GAIN
            reasons += "crisis beat +${AiTuning.TENSION_CRISIS_GAIN}"
        }
        if (reliefFired) {
            tension -= AiTuning.TENSION_RELIEF_DROP
            reasons += "relief beat -${AiTuning.TENSION_RELIEF_DROP}"
        }

        val clamped = tension.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
        if (reasons.isEmpty()) reasons += "no pressure; tension holds"
        return TensionUpdate(
            state = state.copy(
                tension = clamped,
                quietYears = quietYears,
                lastCrisisAge = if (crisisFired) age else state.lastCrisisAge,
                lastReliefAge = if (reliefFired) age else state.lastReliefAge
            ),
            delta = clamped - state.tension,
            reasons = reasons
        )
    }

    // ------------------------------------------------------------- weight

    /**
     * Multiplier for [event] in the director's current mood, clamped to
     * [WEIGHT_MIN]..[WEIGHT_MAX]. [tone] defaults to the template tone for
     * ai_* events and to a category guess otherwise. See [explainWeight]
     * for the factor table; this is the Double-only convenience the event
     * engine multiplies into calculateWeight.
     */
    fun weightFor(
        event: GameEvent,
        character: Character,
        ai: AiCoreState = character.expansion.ai,
        tone: AiBeatTone? = null
    ): Double = explainWeight(event, character, ai, tone).weight

    /**
     * Factor table (multiplicative, then clamped 0.25..4.0):
     *  - category novelty: never fired x1.4, gap >= 6y x1.3, >= 3y x1.1,
     *    2y x0.7, <= 1y x0.4 (variety without a hard ban)
     *  - tension fit: CRISIS tone peaks in the crisis band (x1.6) and is
     *    damped when quiet (x0.35); RELIEF peaks quiet / in the relief
     *    window (x1.6 / x1.8); CONFLICT peaks high (x1.4); OPPORTUNITY
     *    peaks rising (x1.3)
     *  - ledger relevance: an unsettled deed whose kind the template (or
     *    category) answers, scaled by severity/spread, up to x1.8; a due
     *    scheduled consequence of a matching kind x1.5; a required flag
     *    the character actually carries x1.5
     *  - sect context: requiredSect matching the player's sect x1.6,
     *    mismatching x0.3; a sect template for a sect member x1.25, for a
     *    sectless player x0.35; war involving the player's sect lifts
     *    POLITICS/COMBAT x1.3
     */
    fun explainWeight(
        event: GameEvent,
        character: Character,
        ai: AiCoreState = character.expansion.ai,
        tone: AiBeatTone? = null
    ): WeightDecision {
        val state = ai.director
        val age = character.currentAge
        val template = templateOf(event)
        val effectiveTone = tone ?: template?.tone ?: toneForCategory(event.category)
        val reasons = mutableListOf<String>()
        var weight = 1.0

        // Category novelty.
        val lastCategory = state.categoryLastFiredAge[event.category]
        val novelty = when {
            lastCategory == null -> 1.4
            age - lastCategory >= 6 -> 1.3
            age - lastCategory >= AiTuning.CATEGORY_COOLDOWN_YEARS -> 1.1
            age - lastCategory == 2 -> 0.7
            else -> 0.4
        }
        weight *= novelty
        reasons += "category ${event.category} novelty x$novelty" +
            (lastCategory?.let { " (last fired age $it)" } ?: " (never fired)")

        // Tension fit.
        val reliefWindow = isReliefWindow(state, age)
        val fit = tensionFit(effectiveTone, band(state.tension), reliefWindow)
        weight *= fit
        reasons += "tension ${state.tension} (${band(state.tension)}) fit for $effectiveTone x$fit" +
            if (reliefWindow) " (relief window)" else ""

        // Ledger relevance.
        val kinds = template?.deedKinds ?: deedKindsForCategory(event.category)
        // SECRET deeds are invisible to the director until they leak.
        val deed = ai.deeds
            .filter {
                !it.settled && it.kind in kinds &&
                    it.visibility != ConsequenceLedgerEngine.VISIBILITY_SECRET
            }
            .maxByOrNull { it.severity + it.spread / 2 }
        if (deed != null) {
            val relevance = 1.0 + (deed.severity.coerceIn(0, 100) / 100.0) * 0.6 +
                (deed.spread.coerceIn(0, 100) / 100.0) * 0.2
            weight *= relevance
            reasons += "ledger deed ${deed.kind} severity ${deed.severity} spread ${deed.spread} x${round2(relevance)}"
        }
        val secretDeedIds = ai.deeds
            .filter { it.visibility == ConsequenceLedgerEngine.VISIBILITY_SECRET }
            .map { it.id }.toSet()
        val dueMatch = ai.scheduled.any {
            !it.fired && it.dueAge <= age && it.deedId !in secretDeedIds &&
                (it.kind.equals(template?.id, ignoreCase = true) ||
                    kinds.any { kind -> it.kind.contains(kind.name, ignoreCase = true) })
        }
        if (dueMatch) {
            weight *= 1.5
            reasons += "due scheduled consequence matches x1.5"
        }
        val requiredFlag = event.conditions.requiredFlag
        if (requiredFlag != null && requiredFlag in character.flags) {
            weight *= 1.5
            reasons += "required flag $requiredFlag carried x1.5"
        }

        // Sect context.
        val requiredSect = event.conditions.requiredSect
        when {
            requiredSect != null && requiredSect == character.sectId -> {
                weight *= 1.6; reasons += "required sect matches player's x1.6"
            }
            requiredSect != null -> {
                weight *= 0.3; reasons += "required sect $requiredSect is not player's x0.3"
            }
            template?.requiresSect == true && character.sectId != null -> {
                weight *= 1.25; reasons += "sect template for sect member x1.25"
            }
            template?.requiresSect == true -> {
                weight *= 0.35; reasons += "sect template but player has no sect x0.35"
            }
        }
        val playerSect = character.sectId
        if (playerSect != null && event.category in setOf("POLITICS", "COMBAT") &&
            ai.diplomacy.any { (key, value) ->
                value <= AiTuning.DIPLOMACY_WAR_THRESHOLD && key.split("|").contains(playerSect)
            }
        ) {
            weight *= 1.3
            reasons += "player's sect at war x1.3"
        }

        val clamped = weight.coerceIn(WEIGHT_MIN, WEIGHT_MAX)
        if (clamped != weight) reasons += "clamped ${round2(weight)} -> $clamped"
        return WeightDecision(clamped, reasons)
    }

    // --------------------------------------------------------------- gate

    /**
     * Whether an emergent beat may surface at [age]. Hard blocks, in order:
     * childhood (age < 12), emergent cooldown ([AiTuning.EMERGENT_COOLDOWN_YEARS]
     * since the last emergent beat), and the major-event gap ([majorGapYears]
     * since [lastMajorEventAge], defaulting to the living-world stamp).
     * Then tone cooldowns (crisis/relief) when [tone] is given, then the
     * mood rules: a relief window (2..4 years after a crisis, relief
     * cooldown met) always allows; [AiTuning.DIRECTOR_MAX_QUIET_YEARS] quiet
     * years force an escalation beat regardless of band; a quiet band with
     * fewer than 2 quiet years blocks so pressure can build; anything
     * rising or hotter allows.
     */
    fun emergentGate(
        character: Character,
        ai: AiCoreState = character.expansion.ai,
        age: Int = character.currentAge,
        tone: AiBeatTone? = null,
        majorGapYears: Int = 2,
        lastMajorEventAge: Int = character.expansion.livingWorld.lastMajorEventAge
    ): EmergentGate {
        val state = ai.director
        val reasons = mutableListOf<String>()
        if (age < 12) {
            return EmergentGate(false, listOf("age $age: emergent beats start at 12"))
        }
        val sinceEmergent = age - state.lastEmergentAge
        if (sinceEmergent < AiTuning.EMERGENT_COOLDOWN_YEARS) {
            return EmergentGate(
                false,
                listOf("emergent cooldown: last beat age ${state.lastEmergentAge}, need ${AiTuning.EMERGENT_COOLDOWN_YEARS}y gap")
            )
        }
        reasons += "emergent cooldown met (${sinceEmergent}y)"
        if (age - lastMajorEventAge < majorGapYears) {
            return EmergentGate(
                false,
                reasons + "major-event gap: last major age $lastMajorEventAge, need ${majorGapYears}y gap"
            )
        }
        reasons += "major-event gap met"
        if (tone == AiBeatTone.CRISIS && age - state.lastCrisisAge < AiTuning.CRISIS_COOLDOWN_YEARS) {
            return EmergentGate(
                false,
                reasons + "crisis cooldown: last crisis age ${state.lastCrisisAge}, need ${AiTuning.CRISIS_COOLDOWN_YEARS}y gap"
            )
        }
        if (tone == AiBeatTone.RELIEF && age - state.lastReliefAge < AiTuning.RELIEF_COOLDOWN_YEARS) {
            return EmergentGate(
                false,
                reasons + "relief cooldown: last relief age ${state.lastReliefAge}, need ${AiTuning.RELIEF_COOLDOWN_YEARS}y gap"
            )
        }

        val reliefWindow = isReliefWindow(state, age)
        if (reliefWindow && tone != AiBeatTone.CRISIS) {
            return EmergentGate(
                true,
                reasons + "relief window after crisis age ${state.lastCrisisAge}: relief preferred",
                reliefWindow = true
            )
        }
        if (state.quietYears >= AiTuning.DIRECTOR_MAX_QUIET_YEARS) {
            return EmergentGate(
                true,
                reasons + "calm escalation: ${state.quietYears} quiet years force a beat",
                forced = true, escalation = true, reliefWindow = reliefWindow
            )
        }
        val band = band(state.tension)
        if (band == Band.QUIET && state.quietYears < 2) {
            return EmergentGate(
                false,
                reasons + "quiet band (tension ${state.tension}) with only ${state.quietYears} quiet years: let pressure build"
            )
        }
        return EmergentGate(
            true,
            reasons + "tension ${state.tension} ($band), quietYears ${state.quietYears}: beat allowed",
            reliefWindow = reliefWindow
        )
    }

    // ------------------------------------------------------------- record

    /**
     * Stamp a surfaced emergent beat: lastEmergentAge, the category's
     * last-fired age (novelty/cooldown source), quietYears reset, crisis /
     * relief stamps, and the tension swing (crisis +, relief -). Pure:
     * returns the new [DirectorState] for the caller to persist.
     */
    fun recordEmergent(
        state: DirectorState,
        category: String,
        age: Int,
        tone: AiBeatTone? = null
    ): DirectorState {
        val tension = when (tone) {
            AiBeatTone.CRISIS -> state.tension + AiTuning.TENSION_CRISIS_GAIN
            AiBeatTone.RELIEF -> state.tension - AiTuning.TENSION_RELIEF_DROP
            else -> state.tension
        }.coerceIn(AiTuning.STAT_MIN, AiTuning.STAT_MAX)
        return state.copy(
            tension = tension,
            lastEmergentAge = age,
            categoryLastFiredAge = state.categoryLastFiredAge + (category to age),
            quietYears = 0,
            lastCrisisAge = if (tone == AiBeatTone.CRISIS) age else state.lastCrisisAge,
            lastReliefAge = if (tone == AiBeatTone.RELIEF) age else state.lastReliefAge
        )
    }

    /**
     * [recordEmergent] for a composed ai_* event: also stamps
     * templateLastFiredAge so the composer's 6-year template cooldown and
     * the director stay in one persisted [AiCoreState].
     */
    fun recordEmergent(
        ai: AiCoreState,
        event: GameEvent,
        age: Int,
        tone: AiBeatTone? = templateOf(event)?.tone
    ): AiCoreState {
        val templateId = templateIdOf(event)
        return ai.copy(
            director = recordEmergent(ai.director, event.category, age, tone),
            templateLastFiredAge = if (templateId != null) {
                ai.templateLastFiredAge + (templateId to age)
            } else {
                ai.templateLastFiredAge
            }
        )
    }

    /** True when [templateId] is past its 6-year refire cooldown at [age]. */
    fun templateReady(ai: AiCoreState, templateId: String, age: Int): Boolean {
        val last = ai.templateLastFiredAge[templateId] ?: return true
        return age - last >= AiTuning.TEMPLATE_COOLDOWN_YEARS
    }

    /** True when [category] is past its category gap at [age]. */
    fun categoryReady(state: DirectorState, category: String, age: Int): Boolean {
        val last = state.categoryLastFiredAge[category] ?: return true
        return age - last >= AiTuning.CATEGORY_COOLDOWN_YEARS
    }

    /** Post-crisis relief window: 2..4 years after a crisis, relief due. */
    fun isReliefWindow(state: DirectorState, age: Int): Boolean =
        age - state.lastCrisisAge in 2..4 &&
            age - state.lastReliefAge >= AiTuning.RELIEF_COOLDOWN_YEARS

    /** Template id parsed from an ai_<template>:<subject>:<age> event id. */
    fun templateIdOf(event: GameEvent): String? {
        if (!event.id.startsWith("ai_")) return null
        return event.id.removePrefix("ai_").substringBefore(":")
            .takeIf { it.isNotBlank() }
    }

    // ------------------------------------------------------------ helpers

    private fun templateOf(event: GameEvent) =
        templateIdOf(event)?.let { AiEventTemplates.byId[it] }

    private fun tensionFit(tone: AiBeatTone, band: Band, reliefWindow: Boolean): Double =
        when (tone) {
            AiBeatTone.CRISIS -> when (band) {
                Band.CRISIS -> 1.6; Band.HIGH -> 1.2; Band.RISING -> 0.7; Band.QUIET -> 0.35
            }
            AiBeatTone.CONFLICT -> when (band) {
                Band.HIGH -> 1.4; Band.CRISIS -> 1.1; Band.RISING -> 1.2; Band.QUIET -> 0.6
            }
            AiBeatTone.RELIEF -> when {
                reliefWindow -> 1.8
                band == Band.QUIET -> 1.6
                band == Band.RISING -> 1.2
                band == Band.HIGH -> 0.8
                else -> 0.5
            }
            AiBeatTone.OPPORTUNITY -> when (band) {
                Band.RISING -> 1.3; Band.QUIET -> 1.1; Band.HIGH -> 0.9; Band.CRISIS -> 0.6
            }
        }

    private fun toneForCategory(category: String): AiBeatTone = when (category) {
        "COMBAT", "CRIME", "POLITICS" -> AiBeatTone.CONFLICT
        "HEALTH", "SOCIAL" -> AiBeatTone.RELIEF
        else -> AiBeatTone.OPPORTUNITY
    }

    private fun deedKindsForCategory(category: String): Set<DeedKind> = when (category) {
        "COMBAT" -> setOf(DeedKind.DUEL_WIN, DeedKind.DUEL_LOSS, DeedKind.MURDER, DeedKind.HARM)
        "CRIME" -> setOf(DeedKind.THEFT, DeedKind.CRIME, DeedKind.BETRAYAL)
        "POLITICS" -> setOf(DeedKind.SECT_SERVICE, DeedKind.SECT_DEFIANCE, DeedKind.OATH_BROKEN)
        "WEALTH" -> setOf(DeedKind.GENEROSITY, DeedKind.THEFT, DeedKind.HELP)
        "SOCIAL" -> setOf(DeedKind.RESCUE, DeedKind.MERCY, DeedKind.HUMILIATION, DeedKind.OATH_KEPT)
        "CULTIVATION" -> setOf(DeedKind.TEACHING, DeedKind.SECT_SERVICE)
        else -> emptySet()
    }

    private fun round2(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0
}
