package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.EchoBranch
import com.example.data.model.EchoThread
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.model.LifeLogEntry
import com.example.data.model.LivingWorldState
import com.example.data.model.Obligation
import com.example.data.model.ObligationKind
import com.example.data.model.Rumor
import com.example.data.model.RumorTone
import com.example.data.model.SectStanding
import com.example.data.model.WorldNewsItem
import com.example.data.story.CausalChain
import com.example.data.story.ChainStage
import com.example.data.story.LivingWorldCatalog

/**
 * Living World engine: causal echoes, rumors, sect politics, obligations
 * and curated news. Pure functions over [Character] + seeded RNG streams, so
 * a life replays deterministically from its seed.
 *
 * Integration points (small touches in existing engines):
 *  - GameEngine.advanceYear calls [tickYear] once, then asks
 *    [nextDueEchoEvent] / [nextSecondaryForcedEvent] around the pending
 *    follow-up queue before rolling a random event ([nextForcedEvent]
 *    composes the two for callers that do not interleave anything).
 *  - EventEngine.resolveChoice calls [onEventResolved] after consequences.
 *
 * Identity rules (audit fix): a resolved living-world event is matched to
 * the exact thread / obligation / rumor that produced it — chain stages by
 * [com.example.data.story.ChainStage.eventId], obligations and rumors by
 * an identity suffix in the event id ("lw_obligation_due:<id>",
 * "lw_rumor_crisis:<id>"). Bare legacy ids from old saves fall back to the
 * first due entry. Nothing here guesses "the first due echo" for an event
 * whose identity is known, and an unmatched choice never coerces branch 0.
 */
class LivingWorldEngine {

    // ------------------------------------------------------------ yearly tick

    fun tickYear(character: Character, sectIds: List<String>, rng: SeededRNG): Character {
        // Sanitize first, even below the tick age gate: an unresolved echo
        // whose chain or stage no longer exists (content removed, corrupt
        // save) would otherwise wedge the forced-event queue forever. It
        // is resolved in place and persists with the next save.
        val sanitized = sanitize(character)
        if (!sanitized.isAlive || sanitized.currentAge < 6) return sanitized
        val lw = sanitized.expansion.livingWorld
        val age = sanitized.currentAge
        val rumorRng = rng.fork("living-rumors-$age")
        val newsRng = rng.fork("living-news-$age")

        // Rumors spread and distort; old ones fade unless fed by fame.
        val fame = sanitized.stats.reputation
        val rumors = pruneRumors(lw.rumors.mapNotNull { rumor ->
            val ageYears = age - rumor.bornAge
            val spreadGain = when {
                fame >= 60 -> rumorRng.nextInt(6..14)
                fame >= 30 -> rumorRng.nextInt(3..9)
                else -> rumorRng.nextInt(0..5)
            }
            val distortionGain = if (rumor.spread > 40) rumorRng.nextInt(2..8) else rumorRng.nextInt(0..4)
            val decay = if (ageYears > 6) 8 else 0
            val newSpread = (rumor.spread + spreadGain - decay).coerceIn(0, 100)
            if (newSpread <= 2 && ageYears > 3) null
            else rumor.copy(
                spread = newSpread,
                distortion = (rumor.distortion + distortionGain).coerceIn(0, 100),
                lastSpreadAge = if (spreadGain > 0) age else rumor.lastSpreadAge
            )
        })

        // Sect politics drift toward neutral; memory text stays.
        val standings = lw.sectStandings.map { s ->
            val drift = when {
                s.standing > 0 -> -1
                s.standing < 0 -> 1
                else -> 0
            }
            if (age - s.lastChangeAge >= 3) s.copy(standing = (s.standing + drift).coerceIn(-100, 100)) else s
        }

        // Curated news: at most one headline a year, importance-weighted.
        var newsArchive = lw.newsArchive
        var logs = sanitized.lifeLog
        if (age >= 10 && newsRng.nextBoolean(0.55)) {
            val template = newsRng.pickWeighted(
                LivingWorldCatalog.newsTemplates,
                LivingWorldCatalog.newsTemplates.map { it.importance * it.importance.toDouble() }
            )
            if (template != null && newsArchive.none { it.headlineAr == template.ar && age - it.age < 8 }) {
                val item = WorldNewsItem(
                    id = "news_${age}_${template.ar.hashCode()}",
                    age = age,
                    headlineEn = template.en, headlineAr = template.ar, headlineZh = template.zh,
                    importance = template.importance
                )
                newsArchive = (listOf(item) + newsArchive).take(LivingWorldState.MAX_NEWS)
                if (template.importance >= 2) {
                    logs = (listOf(
                        LifeLogEntry(
                            age = age,
                            textEn = "Jianghu news: ${template.en}",
                            textAr = "أخبار الجيانغهو: ${template.ar}",
                            textZh = "江湖消息：${template.zh}"
                        )
                    ) + logs).take(120)
                }
            }
        }

        // A rumor crossing into common knowledge is itself news to the player.
        val loudRumor = rumors.firstOrNull { it.spread >= 60 && age - it.bornAge in 1..2 }
        if (loudRumor != null) {
            val topic = LivingWorldCatalog.rumorTopics.firstOrNull { it.id == loudRumor.topicId }
            if (topic != null) {
                logs = (listOf(
                    LifeLogEntry(
                        age = age,
                        textEn = "Rumor spreads: ${topic.en.replace("{name}", sanitized.name)}",
                        textAr = "شائعة تنتشر: ${topic.ar.replace("{name}", sanitized.name)}",
                        textZh = "传言扩散：${topic.zh.replace("{name}", sanitized.name)}"
                    )
                ) + logs).take(120)
            }
        }

        return sanitized.copy(
            lifeLog = logs,
            expansion = sanitized.expansion.copy(
                livingWorld = lw.copy(
                    rumors = rumors,
                    sectStandings = standings,
                    newsArchive = newsArchive
                )
            )
        )
    }

    /**
     * Resolves echoes pointing at a missing chain/stage and prunes the
     * echo/obligation lists (resolved/settled first). Idempotent.
     */
    private fun sanitize(character: Character): Character {
        val lw = character.expansion.livingWorld
        val echoes = pruneEchoes(lw.echoes.map { thread ->
            if (thread.resolved) thread
            else {
                val chain = LivingWorldCatalog.chainsById[thread.chainId]
                if (chain == null || thread.stage !in chain.stages.indices) {
                    thread.copy(resolved = true)
                } else thread
            }
        })
        val obligations = pruneObligations(lw.obligations)
        if (echoes == lw.echoes && obligations == lw.obligations) return character
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(echoes = echoes, obligations = obligations)
            )
        )
    }

    // ------------------------------------------------------------- pruning
    // Resolved/settled/confronted entries are dropped first; an unresolved
    // entry is only dropped when no resolved ones remain to sacrifice.

    private fun pruneEchoes(echoes: List<EchoThread>): List<EchoThread> {
        if (echoes.size <= LivingWorldState.MAX_ECHOES) return echoes
        var result = echoes
        val resolvedOldest = echoes.filter { it.resolved }
            .sortedWith(compareBy({ it.originAge }, { it.dueAge }))
        for (drop in resolvedOldest) {
            if (result.size <= LivingWorldState.MAX_ECHOES) break
            result = result - drop
        }
        if (result.size > LivingWorldState.MAX_ECHOES) {
            // Last resort (all unresolved): keep the soonest-due threads.
            val farthestFirst = result.sortedWith(
                compareByDescending<EchoThread> { it.dueAge }.thenByDescending { it.originAge }
            )
            for (drop in farthestFirst) {
                if (result.size <= LivingWorldState.MAX_ECHOES) break
                result = result - drop
            }
        }
        return result
    }

    private fun pruneObligations(obligations: List<Obligation>): List<Obligation> {
        if (obligations.size <= LivingWorldState.MAX_OBLIGATIONS) return obligations
        var result = obligations
        val settledOldest = obligations.filter { it.settled }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }))
        for (drop in settledOldest) {
            if (result.size <= LivingWorldState.MAX_OBLIGATIONS) break
            result = result - drop
        }
        if (result.size > LivingWorldState.MAX_OBLIGATIONS) {
            val farthestFirst = result.sortedWith(
                compareByDescending<Obligation> { it.dueAge }.thenByDescending { it.createdAge }
            )
            for (drop in farthestFirst) {
                if (result.size <= LivingWorldState.MAX_OBLIGATIONS) break
                result = result - drop
            }
        }
        return result
    }

    private fun pruneRumors(rumors: List<Rumor>): List<Rumor> {
        if (rumors.size <= LivingWorldState.MAX_RUMORS) return rumors
        var result = rumors
        val confrontedOldest = rumors.filter { it.confronted }.sortedBy { it.bornAge }
        for (drop in confrontedOldest) {
            if (result.size <= LivingWorldState.MAX_RUMORS) break
            result = result - drop
        }
        if (result.size > LivingWorldState.MAX_RUMORS) {
            val quietestFirst = result.sortedWith(
                compareBy<Rumor> { it.spread }.thenBy { it.bornAge }
            )
            for (drop in quietestFirst) {
                if (result.size <= LivingWorldState.MAX_RUMORS) break
                result = result - drop
            }
        }
        return result
    }

    // ------------------------------------------------------- forced events

    /**
     * Returns a living-world event that must surface this year, or null to
     * let the normal random pool roll. Priority: due causal echo, due
     * obligation, rumor crisis, then (rarely) a brand-new chain opening.
     * Major forced events respect a minimum gap so they stay memorable.
     *
     * GameEngine interleaves the pending follow-up queue between the echo
     * and the rest, so it calls [nextDueEchoEvent] and
     * [nextSecondaryForcedEvent] directly; this composition keeps the
     * original single-call behavior for other callers.
     */
    fun nextForcedEvent(character: Character, rng: SeededRNG): Pair<Character, GameEvent?> {
        val (afterEcho, echoEvent) = nextDueEchoEvent(character)
        if (echoEvent != null) return afterEcho to echoEvent
        return nextSecondaryForcedEvent(afterEcho, rng)
    }

    /**
     * The past returns: the earliest due causal echo that still points at
     * a real chain stage. Due echoes are considered in (dueAge, originAge)
     * order and invalid ones are skipped, never wedging the queue behind
     * a single corrupt thread. Always allowed past the major-event gap:
     * it was earned years ago.
     */
    fun nextDueEchoEvent(character: Character): Pair<Character, GameEvent?> {
        val age = character.currentAge
        if (!character.isAlive || age < 10) return character to null
        val lw = character.expansion.livingWorld
        val dueEchoes = lw.echoes
            .filter { !it.resolved && age >= it.dueAge }
            .sortedWith(compareBy({ it.dueAge }, { it.originAge }))
        for (thread in dueEchoes) {
            val chain = LivingWorldCatalog.chainsById[thread.chainId] ?: continue
            val stage = chain.stages.getOrNull(thread.stage) ?: continue
            return markMajorEvent(character, age) to stage.build(thread.branch, thread.npcName)
        }
        return character to null
    }

    /**
     * Obligation, rumor crisis, then a brand-new chain opening — the
     * forced events that rank below a due echo and a due pending
     * follow-up. All respect the major-event gap.
     */
    fun nextSecondaryForcedEvent(character: Character, rng: SeededRNG): Pair<Character, GameEvent?> {
        val age = character.currentAge
        if (!character.isAlive || age < 10) return character to null
        val lw = character.expansion.livingWorld
        if (age - lw.lastMajorEventAge < LivingWorldState.MAJOR_EVENT_GAP_YEARS) {
            return character to null
        }

        // 1) Matured obligation demands settlement (earliest due first).
        val dueObligation = lw.obligations
            .filter { !it.settled && age >= it.dueAge }
            .sortedWith(compareBy({ it.dueAge }, { it.createdAge }))
            .firstOrNull()
        if (dueObligation != null) {
            return markMajorEvent(character, age) to obligationEvent(dueObligation)
        }

        // 2) Rumor crisis: wide spread + heavy distortion forces a reckoning.
        val crisis = lw.rumors
            .filter { !it.confronted && it.spread >= 70 && it.distortion >= 45 }
            .sortedWith(compareByDescending<Rumor> { it.spread }.thenBy { it.bornAge })
            .firstOrNull()
        if (crisis != null) {
            return markMajorEvent(character, age) to rumorCrisisEvent(character, crisis)
        }

        // 3) Open a new causal chain (rare, age-gated, cooldown per chain).
        // Opening rate is unchanged by catalog size: same roll, same caps.
        val chainRng = rng.fork("living-chain-$age")
        val activeChainIds = lw.echoes.filter { !it.resolved }.map { it.chainId }.toSet()
        val eligible = LivingWorldCatalog.chains.filter { chain ->
            age in chain.minAge..chain.maxAge &&
                chain.id !in activeChainIds &&
                chain.npcNames.isNotEmpty() &&
                age - (lw.chainCooldowns[chain.id] ?: -100) >= 15
        }
        if (eligible.isNotEmpty() && lw.echoes.count { !it.resolved } < 3 && chainRng.nextBoolean(0.30)) {
            val chain = chainRng.pickWeighted(eligible, eligible.map { it.weight }) ?: return character to null
            val npc = chain.npcNames[chainRng.nextInt(0 until chain.npcNames.size)]
            val thread = EchoThread(
                chainId = chain.id, stage = 0, dueAge = age, originAge = age, npcName = npc
            )
            val withThread = character.copy(
                expansion = character.expansion.copy(
                    livingWorld = lw.copy(
                        echoes = pruneEchoes(lw.echoes + thread),
                        chainCooldowns = lw.chainCooldowns + (chain.id to age)
                    )
                )
            )
            return markMajorEvent(withThread, age) to chain.stages[0].build(EchoBranch.NEUTRAL, npc)
        }

        return character to null
    }

    /** Stamps the major-event clock so forced events stay spaced out. */
    fun markMajorEvent(character: Character, age: Int): Character = character.copy(
        expansion = character.expansion.copy(
            livingWorld = character.expansion.livingWorld.copy(lastMajorEventAge = age)
        )
    )

    // ------------------------------------------------------- choice memory

    /**
     * Records what a resolved choice means for the living world: advances
     * causal chains, settles obligations, confronts rumors, and lets notable
     * ordinary events seed rumors / sect memory / obligations.
     */
    fun onEventResolved(
        character: Character,
        event: GameEvent,
        choice: EventChoice,
        success: Boolean,
        rng: SeededRNG
    ): Character {
        var result = character
        val age = character.currentAge

        when {
            event.id == RUMOR_CRISIS_ID || event.id.startsWith("$RUMOR_CRISIS_ID:") ->
                result = settleRumorCrisis(result, event, choice)
            event.id == OBLIGATION_ID || event.id.startsWith("$OBLIGATION_ID:") ->
                result = settleObligation(result, event, choice)
            event.id.startsWith("lw_") -> result = advanceChain(result, event, choice, rng)
        }

        // Notable deeds echo into the rumor mill and sect memory.
        val cons = if (success) choice.successConsequences else choice.failureConsequences
        val rumorRng = rng.fork("living-seed-rumor-$age-${event.id}")
        val notable = cons.reputation >= 3 || cons.karma <= -3 ||
            event.category in listOf("POLITICS", "COMBAT") && cons.reputation >= 2
        if (notable && age >= 12 && rumorRng.nextBoolean(0.45)) {
            result = seedRumor(result, cons.karma, rumorRng)
        }
        val playerSectId = character.sectId
        if (event.category == "POLITICS" && playerSectId != null && cons.reputation != 0) {
            result = shiftSectStanding(
                result, playerSectId, cons.reputation * 3,
                "Remembered for: ${event.titleEn}", "يُذكر بسبب: ${event.titleAr}", "因${event.titleZh}被记住"
            )
        }
        return result
    }

    private fun advanceChain(character: Character, event: GameEvent, choice: EventChoice, rng: SeededRNG): Character {
        val age = character.currentAge
        val lw = character.expansion.livingWorld

        // Match the exact thread that produced this event. A known stage
        // event id with no matching unresolved thread (already advanced,
        // double resolve) touches nothing instead of advancing some other
        // chain by mistake. Unknown legacy lw_ ids fall back to the
        // earliest due thread.
        val ref = LivingWorldCatalog.chainsByEventId[event.id]
        val matched: IndexedValue<EchoThread>
        val chain: CausalChain
        val stage: ChainStage
        if (ref != null) {
            matched = lw.echoes.withIndex()
                .filter { (_, t) ->
                    !t.resolved && t.chainId == ref.chain.id && t.stage == ref.stageIndex
                }
                .sortedWith(
                    compareBy(
                        { age < it.value.dueAge },
                        { it.value.dueAge },
                        { it.value.originAge }
                    )
                )
                .firstOrNull() ?: return character
            chain = ref.chain
            stage = ref.stage
        } else {
            matched = lw.echoes.withIndex()
                .filter { (_, t) -> !t.resolved && age >= t.dueAge }
                .sortedWith(compareBy({ it.value.dueAge }, { it.value.originAge }))
                .firstOrNull() ?: return character
            val legacyChain = LivingWorldCatalog.chainsById[matched.value.chainId]
            val legacyStage = legacyChain?.stages?.getOrNull(matched.value.stage)
            if (legacyChain == null || legacyStage == null) {
                // Corrupt thread: close it instead of wedging on it.
                return resolveThread(character, matched.index)
            }
            chain = legacyChain
            stage = legacyStage
        }
        val thread = matched.value

        // An unmatched choice (not in the event, or branches/choices out
        // of sync) takes the NEUTRAL branch; a stage with no neutral
        // branch closes the thread. Branch 0 is never coerced.
        val choiceIndex = event.choices.indexOf(choice)
        val branchInfo = stage.branches.getOrNull(choiceIndex)
            ?: stage.branches.firstOrNull { it.branch == EchoBranch.NEUTRAL }
            ?: return resolveThread(character, matched.index)

        val isLast = thread.stage >= chain.stages.lastIndex
        val delay = rng.fork("living-delay-${thread.chainId}-${thread.stage}")
            .nextInt(branchInfo.delayYears)
        val updatedThread = if (isLast) {
            thread.copy(branch = branchInfo.branch, resolved = true)
        } else {
            thread.copy(
                stage = thread.stage + 1,
                branch = branchInfo.branch,
                dueAge = age + delay
            )
        }

        var result = character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(
                    echoes = lw.echoes.mapIndexed { index, t ->
                        if (index == matched.index) updatedThread else t
                    },
                    totalEchoesResolved = lw.totalEchoesResolved + if (isLast) 1 else 0
                )
            )
        )

        // Kindness creates a favor owed to you; cruelty creates a grudge.
        result = when (branchInfo.branch) {
            EchoBranch.KIND -> addObligation(
                result, ObligationKind.FAVOR_OWED_TO_PLAYER, thread.npcName,
                amount = 0L, dueAge = age + delay + 2,
                noteEn = "A kindness remembered", noteAr = "معروف لا يُنسى", noteZh = "难忘的恩情"
            )
            EchoBranch.CRUEL -> addObligation(
                result, ObligationKind.GRUDGE_AGAINST_PLAYER, thread.npcName,
                amount = 0L, dueAge = age + delay + 1,
                noteEn = "A grudge nursed in silence", noteAr = "ضغينة تُربّى في صمت", noteZh = "暗中滋长的仇恨"
            )
            else -> result
        }
        return result
    }

    /**
     * Closes a thread without completing its story (corrupt reference or
     * unmatchable choice). Does not count toward totalEchoesResolved.
     */
    private fun resolveThread(character: Character, threadIndex: Int): Character {
        val lw = character.expansion.livingWorld
        if (threadIndex !in lw.echoes.indices) return character
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(
                    echoes = lw.echoes.mapIndexed { index, t ->
                        if (index == threadIndex) t.copy(resolved = true) else t
                    }
                )
            )
        )
    }

    private fun addObligation(
        character: Character, kind: ObligationKind, npcName: String,
        amount: Long, dueAge: Int, noteEn: String, noteAr: String, noteZh: String
    ): Character {
        val lw = character.expansion.livingWorld
        if (lw.obligations.count { !it.settled } >= LivingWorldState.MAX_OBLIGATIONS) return character
        // Unique id even when the same NPC/kind/age repeats: the due age
        // discriminates most repeats, and a counter suffix settles the
        // rest deterministically against the ids already in the save.
        val baseId = "obl_${character.currentAge}_${npcName.hashCode()}_${kind.name}_$dueAge"
        val existingIds = lw.obligations.map { it.id }.toSet()
        var id = baseId
        var discriminator = 2
        while (id in existingIds) {
            id = "${baseId}_$discriminator"
            discriminator++
        }
        val obligation = Obligation(
            id = id, kind = kind, npcName = npcName, amount = amount,
            createdAge = character.currentAge, dueAge = dueAge,
            noteEn = noteEn, noteAr = noteAr, noteZh = noteZh
        )
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(
                    obligations = pruneObligations(lw.obligations + obligation)
                )
            )
        )
    }

    private fun seedRumor(character: Character, karmaDelta: Int, rng: SeededRNG): Character {
        val lw = character.expansion.livingWorld
        if (lw.rumors.size >= LivingWorldState.MAX_RUMORS) return character
        val pool = LivingWorldCatalog.rumorTopics.filter { topic ->
            lw.rumors.none { it.topicId == topic.id } &&
                (karmaDelta > -3 || topic.tone != RumorTone.HEROIC)
        }
        if (pool.isEmpty()) return character
        val topic = pool[rng.nextInt(0 until pool.size)]
        val rumor = Rumor(
            id = "rumor_${character.currentAge}_${topic.id}",
            topicId = topic.id, tone = topic.tone,
            spread = rng.nextInt(8..20), distortion = rng.nextInt(0..15),
            bornAge = character.currentAge
        )
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(rumors = lw.rumors + rumor)
            )
        )
    }

    fun shiftSectStanding(
        character: Character, sectId: String, delta: Int,
        memoryEn: String, memoryAr: String, memoryZh: String
    ): Character {
        val lw = character.expansion.livingWorld
        val existing = lw.sectStandings.firstOrNull { it.sectId == sectId }
        val updated = SectStanding(
            sectId = sectId,
            standing = ((existing?.standing ?: 0) + delta).coerceIn(-100, 100),
            lastChangeAge = character.currentAge,
            memoryEn = memoryEn, memoryAr = memoryAr, memoryZh = memoryZh
        )
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(
                    sectStandings = lw.sectStandings.filterNot { it.sectId == sectId } + updated
                )
            )
        )
    }

    // ------------------------------------------------- generated reckonings

    private fun rumorCrisisEvent(character: Character, rumor: Rumor): GameEvent {
        val topic = LivingWorldCatalog.rumorTopics.firstOrNull { it.id == rumor.topicId }
        val toldAr = topic?.ar?.replace("{name}", character.name) ?: "شائعة عنك"
        val toldEn = topic?.en?.replace("{name}", character.name) ?: "A rumor about you"
        return GameEvent(
            // Identity suffix: settling must hit this exact rumor.
            id = "$RUMOR_CRISIS_ID:${rumor.id}", category = "POLITICS",
            titleEn = "The Rumor Comes Home", titleAr = "الشائعة تعود إلى صاحبها", titleZh = "传言找上门",
            descriptionEn = "Every teahouse repeats it now, twisted beyond recognition: \"$toldEn\". A crowd gathers, waiting for your answer.",
            descriptionAr = "كل مقهى يرددها الآن مشوّهة حتى لا تُعرف: «$toldAr». حشد يتجمع منتظرًا ردّك.",
            descriptionZh = "茶馆都在传，面目全非，人群等你回应。",
            minAge = 0, maxAge = 300,
            choices = listOf(
                EventChoice(
                    textEn = "Tell the plain truth, calmly", textAr = "قل الحقيقة ببساطة وهدوء", textZh = "平静说出真相",
                    chance = 0.75,
                    successConsequences = EventConsequences(reputation = 3, karma = 1, charisma = 1),
                    failureConsequences = EventConsequences(reputation = -2)
                ),
                EventChoice(
                    textEn = "Feed the legend; let it grow", textAr = "غذِّ الأسطورة ودعها تكبر", textZh = "助长传说",
                    chance = 0.65,
                    successConsequences = EventConsequences(reputation = 4, karma = -1),
                    failureConsequences = EventConsequences(reputation = -3, bountyDelta = 60)
                ),
                EventChoice(
                    textEn = "Laugh it off in public", textAr = "اضحك منها أمام الجميع", textZh = "当众一笑置之",
                    chance = 0.8,
                    successConsequences = EventConsequences(charisma = 2, reputation = 1),
                    failureConsequences = EventConsequences(reputation = -1)
                )
            )
        )
    }

    private fun settleRumorCrisis(character: Character, event: GameEvent, choice: EventChoice): Character {
        val lw = character.expansion.livingWorld
        // Exact identity when the event carries one; a bare legacy id
        // (old save, event already on screen) falls back to the first
        // crisis rumor. An identity that matches nothing settles nothing.
        val rumorId = event.id.substringAfter(':', missingDelimiterValue = "")
            .takeIf { it.isNotEmpty() }
        val crisis = if (rumorId != null) {
            lw.rumors.firstOrNull { it.id == rumorId && !it.confronted }
        } else {
            lw.rumors.firstOrNull { !it.confronted && it.spread >= 70 && it.distortion >= 45 }
        } ?: return character
        val fedLegend = choice.textEn.startsWith("Feed")
        val updated = crisis.copy(
            confronted = true,
            spread = if (fedLegend) (crisis.spread + 15).coerceAtMost(100) else (crisis.spread / 3),
            distortion = if (fedLegend) (crisis.distortion + 10).coerceAtMost(100) else (crisis.distortion / 2)
        )
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(rumors = lw.rumors.map { if (it.id == crisis.id) updated else it })
            )
        )
    }

    private fun obligationEvent(obligation: Obligation): GameEvent {
        val (titleAr, titleEn, descAr, descEn) = when (obligation.kind) {
            ObligationKind.FAVOR_OWED_TO_PLAYER -> listOf(
                "معروف يُردّ", "A Favor Returned",
                "عاد ${obligation.npcName} ليردّ معروفك القديم، حاملًا هدية وخبرًا مهمًا عن الطرق.",
                "${obligation.npcName} returned to repay your old kindness, bearing a gift and road news."
            )
            ObligationKind.GRUDGE_AGAINST_PLAYER -> listOf(
                "ضغينة تنضج", "A Grudge Ripens",
                "وقف ${obligation.npcName} في طريقك بعد سنوات من الصمت: «حان وقت الحساب.»",
                "${obligation.npcName} blocked your road after years of silence: \"Time to settle.\""
            )
            ObligationKind.DEBT_OWED_BY_PLAYER -> listOf(
                "دَين مستحق", "Debt Due",
                "جاء ${obligation.npcName} يطالب بدَينه القديم أمام الشهود.",
                "${obligation.npcName} came to claim an old debt before witnesses."
            )
            ObligationKind.OATH -> listOf(
                "قسم يُستدعى", "An Oath Called In",
                "ذكّرك ${obligation.npcName} بقسمك القديم: «الكلمة عند أهل الجيانغهو أثقل من السيف.»",
                "${obligation.npcName} reminded you of your old oath: \"A word outweighs a sword.\""
            )
        }
        return GameEvent(
            // Identity suffix: settling must hit this exact obligation.
            id = "$OBLIGATION_ID:${obligation.id}", category = "SOCIAL",
            titleEn = titleEn, titleAr = titleAr, titleZh = "旧账清算",
            descriptionEn = descEn, descriptionAr = descAr, descriptionZh = "多年旧事，今日清算。",
            minAge = 0, maxAge = 300,
            choices = listOf(
                EventChoice(
                    textEn = "Settle it honorably", textAr = "سوِّ الأمر بشرف", textZh = "体面了结",
                    successConsequences = EventConsequences(reputation = 2, karma = 2, wealth = -40)
                ),
                EventChoice(
                    textEn = "Face it with your sword", textAr = "واجه بسيفك", textZh = "以剑面对",
                    chance = 0.65,
                    successConsequences = EventConsequences(reputation = 2, qi = 1),
                    failureConsequences = EventConsequences(health = -8, reputation = -2)
                ),
                EventChoice(
                    textEn = "Evade and slip away", textAr = "تهرّب وانسحب", textZh = "回避溜走",
                    successConsequences = EventConsequences(reputation = -2, karma = -1)
                )
            )
        )
    }

    private fun settleObligation(character: Character, event: GameEvent, choice: EventChoice): Character {
        val lw = character.expansion.livingWorld
        // Exact identity when the event carries one; a bare legacy id
        // falls back to the earliest due obligation. An identity that
        // matches nothing settles nothing.
        val obligationId = event.id.substringAfter(':', missingDelimiterValue = "")
            .takeIf { it.isNotEmpty() }
        val due = if (obligationId != null) {
            lw.obligations.firstOrNull { it.id == obligationId && !it.settled }
        } else {
            lw.obligations
                .filter { !it.settled && character.currentAge >= it.dueAge }
                .sortedWith(compareBy({ it.dueAge }, { it.createdAge }))
                .firstOrNull()
        } ?: return character
        val evaded = choice.textEn.startsWith("Evade")
        val updated = due.copy(
            settled = !evaded,
            dueAge = if (evaded) character.currentAge + 3 else due.dueAge
        )
        return character.copy(
            expansion = character.expansion.copy(
                livingWorld = lw.copy(obligations = lw.obligations.map { if (it.id == due.id) updated else it })
            )
        )
    }

    companion object {
        /** Event id prefix; generated events append ":<rumorId>". */
        const val RUMOR_CRISIS_ID = "lw_rumor_crisis"
        /** Event id prefix; generated events append ":<obligationId>". */
        const val OBLIGATION_ID = "lw_obligation_due"
    }
}
