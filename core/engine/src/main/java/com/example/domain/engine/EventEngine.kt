package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.ConsequenceFlag
import com.example.data.model.EventChoice
import com.example.data.model.EventConditions
import com.example.data.model.EventConsequences
import com.example.data.model.EventResult
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcRelationship
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.Trait
import com.example.data.model.InnateTalentId

class EventEngine(
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine(),
    private val livingWorldEngine: LivingWorldEngine = LivingWorldEngine()
) {

    fun getEventsForAge(
        age: Int,
        character: Character,
        allEvents: List<GameEvent>,
        rng: SeededRNG,
        weightModifier: (GameEvent) -> Double = { 1.0 }
    ): List<GameEvent> {
        // Follow-up targets are earned by resolving their source event,
        // never rolled randomly: pre-firing one (16 of 23 pack targets
        // have no flag gate) would spoil/double-fire the chain. The
        // caller passes the full loaded pack, so the target set is
        // computed from it here, including failure follow-ups.
        val followUpTargetIds = allEvents.flatMapTo(mutableSetOf()) { evt ->
            listOfNotNull(evt.followUp, evt.followUpOnFailure)
        }
        val eligible = allEvents.filter { evt ->
            evt.id !in followUpTargetIds &&
                age in evt.minAge..evt.maxAge && matchesConditions(evt.conditions, character)
        }
        if (eligible.isEmpty()) return emptyList()

        val count = when {
            age <= 3 -> 0
            age in 12..30 -> rng.nextInt(1..3)
            else -> rng.nextInt(1..2)
        }
        if (count == 0) return emptyList()

        // Seen-text decay: an event whose title already appears in the recent
        // life log is far less likely to repeat back-to-back. It is damped,
        // not banned, so a thin eligible pool can still fill the year.
        val recentLog = character.lifeLog.takeLast(40).joinToString("\n") { it.textEn }
        val remaining = eligible.toMutableList()
        val chosen = mutableListOf<GameEvent>()
        repeat(count.coerceAtMost(remaining.size)) {
            val weights = remaining.map { evt ->
                var w = calculateWeight(evt, character)
                // Director pacing multiplier (AiDirector.weightFor via
                // AiCoreEngine): bends the pool toward category novelty,
                // tension fit, and ledger relevance without replacing
                // calculateWeight. Guarded so a bad modifier can never
                // zero out or NaN the whole pool.
                val modifier = weightModifier(evt)
                if (modifier.isFinite() && modifier > 0.0) {
                    w *= modifier.coerceIn(0.05, 10.0)
                }
                if (evt.titleEn.isNotBlank() && recentLog.contains(evt.titleEn)) w *= 0.2
                // Category diversity within one year: avoid three combat beats in a row.
                if (chosen.any { it.category == evt.category }) w *= 0.5
                w
            }
            val picked = rng.pickWeighted(remaining, weights)
            if (picked != null) {
                chosen.add(picked)
                remaining.remove(picked)
            }
        }
        return chosen
    }

    fun matchesConditions(cond: EventConditions, c: Character): Boolean {
        val activeFlagIds = c.flags + c.consequenceFlags.filter { flag -> val exp = flag.expiresAt; exp == null || c.currentAge <= exp }.map { it.id }
        cond.minQi?.let { if (c.stats.qi < it) return false }
        cond.maxQi?.let { if (c.stats.qi > it) return false }
        cond.minHealth?.let { if (c.stats.health < it) return false }
        cond.maxHealth?.let { if (c.stats.health > it) return false }
        cond.minSmarts?.let { if (c.stats.smarts < it) return false }
        cond.minReputation?.let { if (c.stats.reputation < it) return false }
        cond.minKarma?.let { if (c.stats.karma < it) return false }
        cond.maxKarma?.let { if (c.stats.karma > it) return false }
        // Canonical on both sides: legacy content naming MOUNTAINS /
        // FORESTS / COLD_LANDS must still fire for a character standing in
        // the canonical NORTHERN_PLAINS / SOUTHERN_BORDER. New content
        // should use canonical ids only. An unknown region name can never
        // match, so the event simply never becomes eligible.
        val requiredRegion = cond.requiredRegion
        if (requiredRegion != null &&
            canonicalRegion(requiredRegion) != c.location.region.canonical()
        ) return false
        if (cond.requiredSect != null && c.sectId != cond.requiredSect) return false
        if (cond.requiredFlag != null && cond.requiredFlag !in activeFlagIds) return false
        if (cond.forbiddenFlag != null && cond.forbiddenFlag in activeFlagIds) return false
        return true
    }

    /** Legacy region names collapse to their canonical region; unknown -> null. */
    private fun canonicalRegion(name: String): RegionId? =
        runCatching { RegionId.valueOf(name) }.getOrNull()?.canonical()

    fun calculateWeight(event: GameEvent, character: Character): Double {
        var weight = 1.0
        if (event.category in listOf("COMBAT", "POLITICS", "CULTIVATION")) {
            weight *= (character.stats.reputation / 50.0).coerceIn(0.6, 2.0)
        }
        val requiredRegion = event.conditions.requiredRegion
        if (requiredRegion != null &&
            canonicalRegion(requiredRegion) == character.location.region.canonical()
        ) {
            weight *= 2.0
        }
        if (event.conditions.requiredSect != null && character.sectId == event.conditions.requiredSect) {
            weight *= 3.0
        }
        if (event.conditions.requiredFlag != null && event.conditions.requiredFlag in character.flags) {
            weight *= 5.0
        }
        if (event.category == "CULTIVATION" && Trait.AMBITIOUS in character.traits) {
            weight += 0.5
        }
        if (event.category == "CRIME" && Trait.CUNNING in character.traits) {
            weight += 0.5
        }
        if (event.category == "COMBAT" && Trait.BRAVE in character.traits) {
            weight += 0.4
        }
        val fateStar = character.expansion.fateStar
        if (fateStar != null && event.category in fateStar.favoredEventCategories) {
            weight *= 1.35
        }
        return weight
    }

    fun isChoiceAvailable(choice: EventChoice, character: Character): Boolean {
        choice.minQi?.let { if (character.stats.qi < it) return false }
        choice.minSmarts?.let { if (character.stats.smarts < it) return false }
        choice.minHealth?.let { if (character.stats.health < it) return false }
        choice.minWealth?.let { if (character.stats.wealth < it) return false }
        return true
    }

    fun resolveChoice(
        event: GameEvent,
        choice: EventChoice,
        character: Character,
        rng: SeededRNG
    ): Pair<Character, EventResult> {
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val smartsBonus = if (Trait.GENIUS in character.traits) 0.05 else 0.0
        val dangerBonus = if (InnateTalentId.DANGER_SENSE in character.expansion.innateTalentIds && event.category in listOf("COMBAT", "ADVENTURE", "CRIME")) 0.05 else 0.0
        val herbBonus = if (InnateTalentId.HERB_HAND in character.expansion.innateTalentIds && event.category == "HEALTH") 0.07 else 0.0
        val checkType = choice.statCheckType
        val checkThreshold = choice.statCheckThreshold
        val success = if (checkType != null && checkThreshold != null) {
            val threshold = checkThreshold.coerceIn(100, 150)
            val statVal = when (checkType) {
                com.example.data.model.AscensionStatType.INTELLIGENCE -> character.stats.smarts
                com.example.data.model.AscensionStatType.STRENGTH -> character.stats.strength
                com.example.data.model.AscensionStatType.CHARISMA -> character.stats.charisma
                com.example.data.model.AscensionStatType.LUCK -> character.stats.luck
            }
            statVal >= threshold
        } else {
            val effectiveChance = (choice.chance + smartsBonus + dangerBonus + herbBonus + talentMods.eventSuccessBonus).coerceIn(0.05, 1.0)
            rng.nextBoolean(effectiveChance)
        }
        val rawCons = if (success) choice.successConsequences else choice.failureConsequences
        val cons = capStatGains(rawCons)
        val updated = applyConsequences(character, cons, event, success, rng)
        val result = EventResult(
            event = event,
            choice = choice,
            isSuccess = success,
            applied = cons,
            followUpEventId = if (success) event.followUp else event.followUpOnFailure,
            triggeredCombatId = cons.triggerCombatEncounterId
        )
        // Living World memory: chains advance, rumors seed, sects remember.
        val remembered = livingWorldEngine.onEventResolved(updated, event, choice, success, rng)
        // AI core memory: notable outcomes enter the deed ledger with
        // witnesses, witness/target agents remember them, and a
        // composed ai_* beat feeds its subject a branch-valenced
        // memory. Foreign event ids degrade to the plain deed path.
        val aiRecorded = AiCoreEngine.recordEventOutcome(
            remembered, event, choice, success, cons, rng
        )
        return aiRecorded to result
    }

    private fun capStatGains(cons: EventConsequences): EventConsequences = cons.copy(
        qi = cons.qi.coerceAtMost(4),
        health = cons.health.coerceAtMost(4),
        smarts = cons.smarts.coerceAtMost(4),
        looks = cons.looks.coerceAtMost(4),
        reputation = cons.reputation.coerceAtMost(4),
        charisma = cons.charisma.coerceAtMost(4)
    )

    fun applyConsequences(
        character: Character,
        cons: EventConsequences,
        event: GameEvent,
        success: Boolean,
        rng: SeededRNG
    ): Character {
        val capped = capStatGains(cons)
        val newStats = character.stats.copy(
            qi = character.stats.qi + capped.qi,
            health = character.stats.health + capped.health,
            smarts = character.stats.smarts + capped.smarts,
            looks = character.stats.looks + capped.looks,
            reputation = character.stats.reputation + capped.reputation,
            karma = character.stats.karma + capped.karma,
            wealth = character.stats.wealth + capped.wealth,
            charisma = character.stats.charisma + capped.charisma
        ).clamped()

        val newCultivation = character.cultivation.copy(
            comprehension = (character.cultivation.comprehension + capped.comprehension).coerceIn(0, 100),
            progress = (character.cultivation.progress + capped.cultivationProgress).coerceIn(0, 120),
            qiPool = (character.cultivation.qiPool + (capped.qi.coerceAtLeast(0) / 2)).coerceAtLeast(10),
            qiCurrent = (character.cultivation.qiCurrent + capped.qi).coerceIn(0, character.cultivation.qiPool + 20)
        )

        val updatedInventory = character.inventory.toMutableList()
        cons.addItems.forEach { itemId ->
            val existingIdx = updatedInventory.indexOfFirst { it.id == itemId }
            if (existingIdx >= 0) {
                val cur = updatedInventory[existingIdx]
                updatedInventory[existingIdx] = cur.copy(quantity = cur.quantity + 1)
            } else {
                updatedInventory.add(createItemTemplate(itemId))
            }
        }

        val updatedTechniques = character.techniques.toMutableList()
        cons.learnTechniqueId?.let { techId ->
            if (updatedTechniques.none { it.techniqueId == techId }) {
                updatedTechniques.add(LearnedTechnique(techId, proficiency = 15))
            }
        }

        val updatedRelationships = character.relationships.toMutableList()
        val relTypeName = cons.relationshipType
        if (relTypeName != null && cons.relationshipDelta != 0) {
            val relType = runCatching { RelationshipType.valueOf(relTypeName) }
                .getOrDefault(RelationshipType.ACQUAINTANCE)
            val existingIdx = updatedRelationships.indexOfFirst { it.type == relType && it.isAlive }
            if (existingIdx >= 0) {
                val rel = updatedRelationships[existingIdx]
                updatedRelationships[existingIdx] = rel.copy(
                    meter = (rel.meter + cons.relationshipDelta).coerceIn(-100, 100),
                    lastInteractionAge = character.currentAge
                )
            } else {
                updatedRelationships.add(
                    generateNpcForRelation(relType, cons.relationshipDelta, character.currentAge, rng)
                )
            }
        }

        val badgeEn = if (success) event.titleEn else "${event.titleEn} (Setback)"
        val badgeAr = if (success) event.titleAr else "${event.titleAr} (إخفاق)"
        val badgeZh = if (success) event.titleZh else "${event.titleZh}（受挫）"

        val newLog = (listOf(
            LifeLogEntry(
                age = character.currentAge,
                textEn = "$badgeEn — ${event.descriptionEn}",
                textAr = "$badgeAr — ${event.descriptionAr}",
                textZh = "$badgeZh — ${event.descriptionZh}",
                isMilestone = event.category == "CULTIVATION" || event.category == "POLITICS"
            )
        ) + character.lifeLog).take(120)

        val newConsequenceFlags = character.consequenceFlags.toMutableList()
        cons.addFlags.forEach { flagId ->
            if (newConsequenceFlags.none { it.id == flagId }) {
                newConsequenceFlags.add(
                    ConsequenceFlag(
                        id = flagId,
                        setAtAge = character.currentAge,
                        descriptionEn = event.titleEn,
                        descriptionAr = event.titleAr,
                        descriptionZh = event.titleZh,
                        expiresAt = cons.expiresInYears?.let { character.currentAge + it },
                        severity = cons.consequenceSeverity
                    )
                )
            }
        }

        val diedInEvent = newStats.health <= 0
        return character.copy(
            stats = newStats,
            cultivation = newCultivation,
            inventory = updatedInventory,
            techniques = updatedTechniques,
            relationships = updatedRelationships,
            bounty = (character.bounty + cons.bountyDelta).coerceAtLeast(0L),
            prisonYearsLeft = (character.prisonYearsLeft + cons.prisonYears).coerceAtLeast(0),
            consequenceFlags = newConsequenceFlags,
            flags = character.flags + cons.addFlags,
            lifeLog = newLog,
            isAlive = !diedInEvent,
            causeOfDeath = if (diedInEvent) "Perished from fatal event injuries (${event.titleEn})" else character.causeOfDeath
        )
    }

    private fun createItemTemplate(id: String): InventoryItem = when (id) {
        "pill_qi" -> InventoryItem("pill_qi", "Qi Condensation Pill", "حبة تكثيف التشي", "聚气丹", "pill", 1, 120)
        "herb_spirit" -> InventoryItem("herb_spirit", "Crimson Spirit Herb", "عشبة الروح القرمزية", "朱灵草", "herb", 1, 90)
        "sword_iron" -> InventoryItem("sword_iron", "Cold Iron Jian", "سيف الحديد البارد", "寒铁剑", "weapon", 1, 180)
        else -> InventoryItem(id, "Jianghu Relic", "أثر جيانغهو", "江湖信物", "relic", 1, 100)
    }

    private fun generateNpcForRelation(
        type: RelationshipType,
        initialDelta: Int,
        playerAge: Int,
        rng: SeededRNG
    ): NpcRelationship {
        val names = listOf("Lin Qingfeng", "Su Wan'er", "Shen Wuji", "Bai Yutang", "Ye Lingxi", "Zhao Yun", "Mu Lian")
        val npcName = names[rng.nextInt(0 until names.size)]
        val npcGender = if (rng.nextBoolean(0.5)) Gender.FEMALE else Gender.MALE
        val npcAge = when (type) {
            RelationshipType.MASTER -> (playerAge + rng.nextInt(18..35)).coerceAtLeast(35)
            else -> (playerAge + rng.nextInt(-3..5)).coerceAtLeast(8)
        }
        return NpcRelationship(
            npcId = "npc_${rng.nextInt(1000..99999)}",
            name = npcName,
            gender = npcGender,
            age = npcAge,
            type = type,
            meter = initialDelta.coerceIn(-100, 100),
            lastInteractionAge = playerAge
        )
    }
}
