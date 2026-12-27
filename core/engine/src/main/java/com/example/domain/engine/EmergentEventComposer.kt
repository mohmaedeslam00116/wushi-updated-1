package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.EventChoice
import com.example.data.model.EventConditions
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.story.AiBeatTone
import com.example.data.story.AiEventTemplate
import com.example.data.story.AiEventTemplates
import com.example.data.story.AiSlotOption
import com.example.data.story.AiTriText

/**
 * Turns an [AiEventTemplate] into a concrete [GameEvent] (Phase 1, WP-D).
 *
 * Slot rolling is fork-only RNG: the caller's [SeededRNG] is never
 * consumed, only forked with a stream named after template + subject +
 * age, so adding/removing a composer roll cannot reshuffle events,
 * combat, or any other system, and the same seed + subject + age always
 * composes the same beat. A different subject (or seed, or age) forks a
 * different stream, which is what makes beats distinct across actors.
 *
 * Combination math, honestly (full note in AiEventTemplates): each of the
 * 14 templates renders 4 actors x 4 motives x 6 shared places x
 * 4 complications = 384 slot combinations, 5,376 across the catalog.
 * That is surface variety over 14 fixed body frames/choice sets, not
 * 5,376 authored stories; a subject's real name is prepended to the
 * rolled actor epithet ("Lin Qingfeng (The scarred swordsman)") instead
 * of replacing it, so naming an NPC does not collapse the actor slot.
 * [ComposedEmergent.combinationCount] reports the per-template number.
 *
 * Event ids are ai_<template>:<subject>:<age> so the director, ledger,
 * and chronicle can always trace a surfaced beat back to its template
 * and subject without a side table.
 */
object EmergentEventComposer {

    /**
     * Who the beat is about: an npcId, sectId, or "world". [displayName]
     * is shown verbatim in all three languages (existing living-world
     * style for NPC names); blank shows the rolled epithet alone.
     * [sectId] feeds the {sect} placeholder when the template names a
     * sect other than the player's own.
     */
    data class AiSubject(
        val id: String,
        val displayName: String = "",
        val sectId: String = "",
        /**
         * Subject kind vocabulary: "NPC" / "SECT" / "FAMILY" / "LAW" /
         * "MARKET" / "WORLD" / "COURT". Blank infers from the id
         * prefix (family:/law:/market:/world/imperial_court), else
         * NPC. Template pools filter on this so a family subject
         * never headlines a law or market beat (and vice versa).
         */
        val kind: String = ""
    ) {
        /** Effective kind: explicit [kind] wins, else inferred. */
        val subjectKind: String
            get() = kind.trim().uppercase().ifBlank {
                when {
                    id.startsWith("family:") || id.startsWith("family_") ->
                        "FAMILY"
                    id.startsWith("law:") || id.startsWith("law_") -> "LAW"
                    id.startsWith("market:") || id.startsWith("market_") ->
                        "MARKET"
                    id == "world" || id == "JIANGHU" -> "WORLD"
                    id == "imperial_court" || id == "IMPERIAL_COURT" ->
                        "COURT"
                    else -> "NPC"
                }
            }
    }

    /**
     * Whether [template] may headline for [subject]: Phase 2
     * categories (FAMILY / LAW / MARKET) belong to their own subject
     * kind (plus the adjacent Phase 1 social/politics/wealth beats
     * that read naturally for that actor); Phase 1 categories belong
     * to NPC / sect / world subjects. Template id prefixes
     * (fam_/law_/mkt_) pin the kind even if a future template is
     * miscategorized.
     */
    fun templateMatchesSubject(
        template: AiEventTemplate,
        subject: AiSubject
    ): Boolean {
        val kind = subject.subjectKind
        val pinned = when {
            template.id.startsWith("fam_") -> "FAMILY"
            template.id.startsWith("law_") -> "LAW"
            template.id.startsWith("mkt_") -> "MARKET"
            else -> null
        }
        if (pinned != null && kind != pinned) return false
        // Phase 3 world beats headline for the world itself (or an
        // NPC / sect caught in it), never for a family / law / market
        // / court subject; their categories (CRIME smuggling,
        // CULTIVATION era dawn) would otherwise bar them from the
        // WORLD pool entirely and leave them unreachable.
        if (template.id.startsWith("world_")) {
            return kind == "WORLD" || kind == "SECT" ||
                kind !in setOf("FAMILY", "LAW", "MARKET", "COURT")
        }
        val category = template.category.trim().uppercase()
        return when (kind) {
            "FAMILY" -> category in setOf("FAMILY", "SOCIAL")
            "LAW" -> category in setOf("LAW", "POLITICS")
            "MARKET" -> category in setOf("MARKET", "WEALTH")
            "SECT" -> category in
                setOf("POLITICS", "CULTIVATION", "SOCIAL", "COMBAT")
            "WORLD" -> category in setOf("SOCIAL", "POLITICS", "WEALTH")
            "COURT" -> category in setOf("POLITICS", "LAW")
            else -> category !in setOf("FAMILY", "LAW", "MARKET")
        }
    }

    /** A composed beat plus the trace of how it was rolled. */
    data class ComposedEmergent(
        val event: GameEvent,
        val templateId: String,
        val category: String,
        val tone: AiBeatTone,
        val subjectId: String,
        /** Rolled slot ids in actor, motive, place, complication order. */
        val slotIds: List<String>,
        /** Slot combinations this template can render (see file doc). */
        val combinationCount: Long,
        val reasons: List<String>
    )

    /**
     * Templates that may surface for [character] at [age]: age range,
     * sect requirement, and the 6-year template cooldown
     * ([AiTuning.TEMPLATE_COOLDOWN_YEARS], via AiCoreState.templateLastFiredAge).
     * Category variety is *not* a hard filter here — the director's
     * novelty weight bends the pick instead, so a thin pool still fills.
     */
    fun eligibleTemplates(
        character: Character,
        ai: AiCoreState = character.expansion.ai,
        age: Int = character.currentAge,
        subject: AiSubject? = null
    ): List<AiEventTemplate> = AiEventTemplates.all.filter { template ->
        age in template.minAge..template.maxAge &&
            (!template.requiresSect || character.sectId != null) &&
            AiPhase2Eligibility.eligible(template, character) &&
            AiPhase3Eligibility.eligible(template, character) &&
            AiDirector.templateReady(ai, template.id, age) &&
            (subject == null || templateMatchesSubject(template, subject))
    }

    /**
     * Compose one specific [template] for [subject]. Does not check the
     * director gate or cooldowns — use [composeNext] for the paced path,
     * this for scheduled consequences that must fire a named template.
     */
    fun compose(
        template: AiEventTemplate,
        subject: AiSubject,
        character: Character,
        rng: SeededRNG,
        age: Int = character.currentAge
    ): ComposedEmergent {
        val subjectId = sanitize(subject.id).ifBlank { "world" }
        val stream = rng.fork("ai-composer:${template.id}:$subjectId:$age")
        val actor = pick(template.actors, stream)
        val motive = pick(template.motives, stream)
        val place = pick(template.places, stream)
        val complication = pick(template.complications, stream)

        fun fill(text: AiTriText): AiTriText = AiTriText(
            ar = fillOne(text.ar, actor.text.ar, motive.text.ar, place.text.ar,
                complication.text.ar, character.location.cityAr,
                sectName(subject, character, "طائفتك"), subject),
            en = fillOne(text.en, actor.text.en, motive.text.en, place.text.en,
                complication.text.en, character.location.cityEn,
                sectName(subject, character, "your sect"), subject),
            zh = fillOne(text.zh, actor.text.zh, motive.text.zh, place.text.zh,
                complication.text.zh, character.location.cityZh,
                sectName(subject, character, "你的门派"), subject)
        )

        val title = fill(template.title)
        val body = fill(template.body)
        val choices = template.choices.map { choice ->
            val text = fill(choice.text)
            EventChoice(
                textEn = text.en, textAr = text.ar, textZh = text.zh,
                minWealth = choice.minWealth,
                chance = choice.chance,
                successConsequences = fillConsequences(choice.success) { fill(it) },
                failureConsequences = fillConsequences(choice.failure) { fill(it) }
            )
        }
        val event = GameEvent(
            id = "ai_${template.id}:$subjectId:$age",
            category = template.category,
            titleEn = title.en, titleAr = title.ar, titleZh = title.zh,
            descriptionEn = body.en, descriptionAr = body.ar, descriptionZh = body.zh,
            minAge = template.minAge, maxAge = template.maxAge,
            conditions = EventConditions(
                requiredSect = if (template.requiresSect) character.sectId else null
            ),
            choices = choices
        )
        return ComposedEmergent(
            event = event,
            templateId = template.id,
            category = template.category,
            tone = template.tone,
            subjectId = subjectId,
            slotIds = listOf(actor.id, motive.id, place.id, complication.id),
            combinationCount = template.combinationCount,
            reasons = listOf(
                "template ${template.id} (${template.tone})",
                "slots actor=${actor.id} motive=${motive.id} place=${place.id} complication=${complication.id}",
                "${template.combinationCount} slot combinations for this template"
            )
        )
    }

    /** [compose] by template id; null when the id is unknown. */
    fun composeById(
        templateId: String,
        subject: AiSubject,
        character: Character,
        rng: SeededRNG,
        age: Int = character.currentAge
    ): ComposedEmergent? =
        AiEventTemplates.byId[templateId]?.let { compose(it, subject, character, rng, age) }

    /**
     * Paced path: ask the director gate, then weighted-pick among
     * [eligibleTemplates] using [AiDirector.weightFor] (novelty, tension
     * fit, ledger relevance, sect context) and compose the winner.
     * Returns null when the gate blocks or no template is eligible —
     * the caller simply has a quiet year. In a relief window RELIEF
     * templates are preferred when any are eligible. The pick rolls on
     * its own forked stream, separate from the slot stream, so changing
     * the eligible pool does not reshuffle a given template's slots.
     * Persist the result with AiDirector.recordEmergent(ai, event, age).
     */
    fun composeNext(
        character: Character,
        subject: AiSubject,
        rng: SeededRNG,
        ai: AiCoreState = character.expansion.ai,
        age: Int = character.currentAge,
        majorGapYears: Int = 2,
        lastMajorEventAge: Int = character.expansion.livingWorld.lastMajorEventAge
    ): ComposedEmergent? {
        val gate = AiDirector.emergentGate(
            character, ai, age,
            majorGapYears = majorGapYears, lastMajorEventAge = lastMajorEventAge
        )
        if (!gate.allowed) return null
        // Subject-kind filter: a mismatched pool is a quiet year,
        // never a family headlining an arrest warrant.
        var pool = eligibleTemplates(character, ai, age, subject)
        if (pool.isEmpty()) return null
        if (gate.reliefWindow) {
            val relief = pool.filter { it.tone == AiBeatTone.RELIEF }
            if (relief.isNotEmpty()) pool = relief
        }
        val subjectId = sanitize(subject.id).ifBlank { "world" }
        val weights = pool.map { template ->
            AiDirector.weightFor(probeEvent(template, subjectId, age), character, ai, template.tone)
        }
        val pickStream = rng.fork("ai-composer-pick:$subjectId:$age")
        val chosen = pickStream.pickWeighted(pool, weights) ?: return null
        val composed = compose(chosen, subject, character, rng, age)
        return composed.copy(
            reasons = gate.reasons + composed.reasons +
                "director weight ${AiDirector.weightFor(composed.event, character, ai, chosen.tone)}"
        )
    }

    // ------------------------------------------------------------ helpers

    /** Minimal event so the director can weight a template before composing. */
    private fun probeEvent(template: AiEventTemplate, subjectId: String, age: Int) = GameEvent(
        id = "ai_${template.id}:$subjectId:$age",
        category = template.category,
        titleEn = "", titleAr = "", titleZh = "",
        descriptionEn = "", descriptionAr = "", descriptionZh = "",
        minAge = template.minAge, maxAge = template.maxAge
    )

    private fun pick(options: List<AiSlotOption>, stream: SeededRNG): AiSlotOption =
        options[stream.nextInt(0 until options.size)]

    private fun sectName(subject: AiSubject, character: Character, fallback: String): String =
        subject.sectId.ifBlank { character.sectId ?: fallback }

    private fun fillOne(
        text: String,
        actor: String, motive: String, place: String, complication: String,
        city: String, sect: String, subject: AiSubject
    ): String {
        val actorText = when {
            subject.displayName.isBlank() -> actor
            subject.displayName.startsWith("the kin of ") -> subject.displayName
            else -> "${subject.displayName} ($actor)"
        }
        return text
            .replace("{actor}", actorText)
            .replace("{motive}", motive)
            .replace("{place}", place)
            .replace("{complication}", complication)
            .replace("{city}", city)
            .replace("{sect}", sect)
    }

    private fun fillConsequences(
        cons: EventConsequences,
        fill: (AiTriText) -> AiTriText
    ): EventConsequences {
        if (cons.outcomeEn == null && cons.outcomeAr == null && cons.outcomeZh == null) return cons
        val filled = fill(AiTriText(cons.outcomeAr ?: "", cons.outcomeEn ?: "", cons.outcomeZh ?: ""))
        return cons.copy(
            outcomeAr = filled.ar.ifBlank { null },
            outcomeEn = filled.en.ifBlank { null },
            outcomeZh = filled.zh.ifBlank { null }
        )
    }

    /** Subject ids ride inside event ids; keep them parseable. */
    private fun sanitize(id: String): String =
        id.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
}
