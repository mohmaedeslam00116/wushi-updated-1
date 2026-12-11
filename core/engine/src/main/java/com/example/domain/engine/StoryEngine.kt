package com.example.domain.engine

import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.ConsequenceFlag
import com.example.data.model.CultivationZoneId
import com.example.data.model.FateStarId
import com.example.data.model.InnateTalentId
import com.example.data.model.LearnedTechnique
import com.example.data.model.LifeLogEntry
import com.example.data.model.LongTermInjury
import com.example.data.model.MeridianStage
import com.example.data.model.ProgressionTier
import com.example.data.model.RootCategory
import com.example.data.model.RootElement
import com.example.data.model.RootQualityGrade
import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryArcProgress
import com.example.data.model.StoryArcStatus
import com.example.data.model.StoryChoice
import com.example.data.model.StoryNode
import com.example.data.story.StoryCatalog
data class StoryStepResult(
    val succeeded: Boolean,
    val character: Character,
    val nextNode: StoryNode?,
    val messageAr: String,
    val messageEn: String,
    val triggerCombatEncounterId: String? = null
)

class StoryEngine(
    private val actionPointEngine: ActionPointEngine = ActionPointEngine(),
    private val worldSimulationEngine: WorldSimulationEngine = WorldSimulationEngine(),
    private val dantianAndSoulEngine: DantianAndSoulEngine = DantianAndSoulEngine(),
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    fun initializeBackgroundArcs(character: Character): Character {
        val arcMap = mutableMapOf<String, StoryArcProgress>()
        for (arc in StoryCatalog.allArcs) {
            arcMap[arc.arcId] = StoryArcProgress(
                arcId = arc.arcId,
                status = StoryArcStatus.LOCKED
            )
        }
        return character.copy(
            expansion = character.expansion.copy(
                storyArcs = arcMap,
                activeStoryNodeId = null,
                committedBackgroundArcId = null
            )
        )
    }

    /**
     * Randomly surfaces ONE background or deep Xianxia story node across advancing years (never at age 0,
     * never chaining in the same year, never repeating completed nodes, and silently committing
     * to whichever background path begins so the alternate path stays hidden without spoilers).
     */
    fun maybeSurfaceAgeBackgroundNode(character: Character, rng: SeededRNG): Character {
        if (!character.isAlive || character.prisonYearsLeft > 0) return character
        if (character.currentAge < 4) return character
        if (character.expansion.activeStoryNodeId != null) return character

        val arcMap = character.expansion.storyArcs.toMutableMap()
        val bg = character.expansion.background
        val committed = character.expansion.committedBackgroundArcId

        // Chance to surface an active or new deep Xianxia arc once age >= 12
        val activeDeepArc = StoryCatalog.xianxiaDeepArcsList.firstOrNull { def ->
            arcMap[def.arcId]?.status == StoryArcStatus.ACTIVE
        }
        val bgProg = committed?.let { arcMap[it] }
        val bgCompleted = bgProg?.status == StoryArcStatus.COMPLETED

        val shouldTryDeepXianxia = character.currentAge >= 12 && (
            bgCompleted ||
                (activeDeepArc != null && rng.nextBoolean(0.45)) ||
                (character.currentAge >= 15 && rng.nextBoolean(0.28))
            )

        if (shouldTryDeepXianxia) {
            val chosenDeep = activeDeepArc ?: StoryCatalog.xianxiaDeepArcsList.filter { def ->
                val st = arcMap[def.arcId]?.status ?: StoryArcStatus.LOCKED
                st != StoryArcStatus.COMPLETED
            }.let { pool ->
                if (pool.isNotEmpty()) pool[rng.nextInt(0 until pool.size)] else null
            }
            if (chosenDeep != null) {
                val deepProg = arcMap[chosenDeep.arcId] ?: StoryArcProgress(arcId = chosenDeep.arcId)
                val completedSet = deepProg.completedNodeIds.toSet()
                val nextDeepNode = deepProg.currentNodeId
                    ?.takeIf { it !in completedSet }
                    ?.let { StoryCatalog.nodeById(it) }
                    ?: chosenDeep.nodes.firstOrNull { it.id !in completedSet }
                if (nextDeepNode != null) {
                    arcMap[chosenDeep.arcId] = deepProg.copy(
                        status = StoryArcStatus.ACTIVE,
                        currentNodeId = nextDeepNode.id,
                        currentNodeNumber = nextDeepNode.nodeNumber,
                        openedDay = character.expansion.actionPoints.currentDay
                    )
                    return character.copy(
                        expansion = character.expansion.copy(
                            storyArcs = arcMap,
                            activeStoryNodeId = nextDeepNode.id
                        )
                    )
                }
            }
        }

        val targetArcId = if (committed != null) {
            committed
        } else {
            val triggerFirst = rng.nextBoolean(0.32)
            if (!triggerFirst) return character
            if (rng.nextBoolean(0.5)) bg.primaryArcId else bg.secondaryArcId
        }

        val arcDef = StoryCatalog.arcsById[targetArcId] ?: return character
        val prevProg = arcMap[targetArcId] ?: StoryArcProgress(arcId = targetArcId)
        if (prevProg.status == StoryArcStatus.COMPLETED) return character

        // Pace subsequent chapters organically across unpredictable future years
        if (committed != null && !rng.nextBoolean(0.48)) return character

        val completedSet = prevProg.completedNodeIds.toSet()
        val nextNode = prevProg.currentNodeId
            ?.takeIf { it !in completedSet }
            ?.let { StoryCatalog.nodeById(it) }
            ?: arcDef.nodes.firstOrNull { it.id !in completedSet }

        if (nextNode == null) {
            arcMap[targetArcId] = prevProg.copy(status = StoryArcStatus.COMPLETED, currentNodeId = null)
            return character.copy(
                expansion = character.expansion.copy(
                    storyArcs = arcMap,
                    committedBackgroundArcId = targetArcId
                )
            )
        }

        val otherBgArcId = if (targetArcId == bg.primaryArcId) bg.secondaryArcId else bg.primaryArcId
        if (otherBgArcId == bg.primaryArcId || otherBgArcId == bg.secondaryArcId) {
            arcMap[otherBgArcId] = StoryArcProgress(arcId = otherBgArcId, status = StoryArcStatus.LOCKED)
        }

        arcMap[targetArcId] = prevProg.copy(
            status = StoryArcStatus.ACTIVE,
            currentNodeId = nextNode.id,
            currentNodeNumber = nextNode.nodeNumber,
            openedDay = character.expansion.actionPoints.currentDay
        )

        return character.copy(
            expansion = character.expansion.copy(
                storyArcs = arcMap,
                activeStoryNodeId = nextNode.id,
                committedBackgroundArcId = targetArcId
            )
        )
    }

    fun openArc(character: Character, arcId: String): Character {
        val def = StoryCatalog.arcsById[arcId] ?: return character
        val bg = character.expansion.background
        val committed = character.expansion.committedBackgroundArcId
        val otherBgArc = when (committed) {
            bg.primaryArcId -> bg.secondaryArcId
            bg.secondaryArcId -> bg.primaryArcId
            else -> null
        }
        if (otherBgArc != null && arcId == otherBgArc) {
            return character
        }
        val currentMap = character.expansion.storyArcs.toMutableMap()
        val existing = currentMap[arcId]
        val completedSet = existing?.completedNodeIds?.toSet().orEmpty()
        val targetNodeId = when {
            existing != null && existing.status == StoryArcStatus.COMPLETED -> return character
            existing != null && existing.status == StoryArcStatus.ACTIVE &&
                existing.currentNodeId != null && existing.currentNodeId !in completedSet -> existing.currentNodeId
            else -> def.nodes.firstOrNull { it.id !in completedSet }?.id
        } ?: return character

        if (existing == null || existing.status == StoryArcStatus.LOCKED) {
            currentMap[arcId] = StoryArcProgress(
                arcId = arcId,
                status = StoryArcStatus.ACTIVE,
                currentNodeId = targetNodeId,
                currentNodeNumber = StoryCatalog.nodeById(targetNodeId)?.nodeNumber ?: 1,
                lastEventSummaryAr = "بدأت خيوط فصل «${def.titleAr}» بالانكشاف.",
                lastEventSummaryEn = "Chapter '${def.titleEn}' began unfolding."
            )
        }
        return character.copy(
            expansion = character.expansion.copy(
                storyArcs = currentMap,
                activeStoryNodeId = targetNodeId
            )
        )
    }

    fun getCurrentNode(character: Character): StoryNode? {
        val nodeId = character.expansion.activeStoryNodeId ?: return null
        return StoryCatalog.nodeById(nodeId)
    }

    fun getArcProgress(character: Character, arcId: String): StoryArcProgress? =
        character.expansion.storyArcs[arcId]

    fun getCompletedArcs(character: Character): List<Pair<StoryArcDefinition, StoryArcProgress>> =
        StoryCatalog.allArcs.mapNotNull { def ->
            val prog = character.expansion.storyArcs[def.arcId]
            if (prog?.status == StoryArcStatus.COMPLETED) def to prog else null
        }

    fun getActiveArcs(character: Character): List<Pair<StoryArcDefinition, StoryArcProgress>> =
        StoryCatalog.allArcs.mapNotNull { def ->
            val prog = character.expansion.storyArcs[def.arcId]
            if (prog?.status == StoryArcStatus.ACTIVE) def to prog else null
        }

    fun getLockedArcs(character: Character): List<StoryArcDefinition> =
        StoryCatalog.allArcs.filter { def ->
            val prog = character.expansion.storyArcs[def.arcId]
            prog == null || prog.status == StoryArcStatus.LOCKED
        }

    fun applyChoice(
        character: Character,
        nodeId: String,
        choiceId: String
    ): StoryStepResult {
        val node = StoryCatalog.nodeById(nodeId) ?: return StoryStepResult(
            succeeded = false, character = character, nextNode = null,
            messageAr = "العقدة القصصية غير موجودة.", messageEn = "Story node not found."
        )
        val existingArcProg = character.expansion.storyArcs[node.arcId]
        if (existingArcProg != null && node.id in existingArcProg.completedNodeIds) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = null,
                messageAr = "لقد خضت هذا الحدث بالفعل في هذه الحياة.",
                messageEn = "This event has already been resolved in this life."
            )
        }
        val choice = node.choices.find { it.id == choiceId } ?: return StoryStepResult(
            succeeded = false, character = character, nextNode = node,
            messageAr = "الخيار غير موجود.", messageEn = "Choice not found."
        )

        // Check conditions before deducting AP (never deduct if refused/failed)
        if (choice.minSmarts != null && character.stats.smarts < choice.minSmarts) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب هذا الخيار ذكاءً/فطنة لا تقل عن ${choice.minSmarts} (الحالي ${character.stats.smarts}).",
                messageEn = "Requires at least ${choice.minSmarts} Smarts (current ${character.stats.smarts})."
            )
        }
        if (choice.minHealth != null && character.stats.health < choice.minHealth) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب هذا الخيار جسداً/تحملاً لا يقل عن ${choice.minHealth} (الحالي ${character.stats.health}).",
                messageEn = "Requires Body >= ${choice.minHealth} (current ${character.stats.health})."
            )
        }
        if (choice.minComprehension != null && character.cultivation.comprehension < choice.minComprehension) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب هذا الخيار فهماً واستيعاباً لا يقل عن ${choice.minComprehension} (الحالي ${character.cultivation.comprehension}).",
                messageEn = "Requires Comprehension >= ${choice.minComprehension} (current ${character.cultivation.comprehension})."
            )
        }
        if (choice.minQi != null && character.stats.qi < choice.minQi) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب هذا الخيار تشي لا يقل عن ${choice.minQi} (الحالي ${character.stats.qi}).",
                messageEn = "Requires at least ${choice.minQi} Qi."
            )
        }
        if (choice.minSilver != null && character.stats.wealth < choice.minSilver) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "تحتاج ${choice.minSilver} فضة لتنفيذ هذا القرار (تملك ${character.stats.wealth}).",
                messageEn = "Requires ${choice.minSilver} silver."
            )
        }
        if (choice.minReputation != null && character.stats.reputation < choice.minReputation) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب هذا المسار سمعة لا تقل عن ${choice.minReputation} (الحالية ${character.stats.reputation}).",
                messageEn = "Requires Reputation >= ${choice.minReputation}."
            )
        }
        if (choice.minRelationMeter != null && character.relationships.none { it.isAlive && it.meter >= choice.minRelationMeter }) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب علاقة متينة مع حليف أو قريب بمودة لا تقل عن ${choice.minRelationMeter}.",
                messageEn = "Requires an alive relationship with meter >= ${choice.minRelationMeter}."
            )
        }
        if (choice.requiredTalentId != null) {
            val reqTalent = runCatching { InnateTalentId.valueOf(choice.requiredTalentId) }.getOrNull()
            val hasTalent = reqTalent != null && (
                reqTalent in character.expansion.innateTalentIds ||
                    character.traits.any { it.name == reqTalent.name }
                )
            if (!hasTalent) {
                val talentName = reqTalent?.let { BirthAndPhysiqueCatalog.specFor(it).nameAr } ?: choice.requiredTalentId
                return StoryStepResult(
                    succeeded = false, character = character, nextNode = node,
                    messageAr = "يتطلب هذا الخيار موهبة «$talentName» — جرّب المسار البديل المتاح.",
                    messageEn = "Requires innate talent '$talentName'."
                )
            }
        }
        if (choice.requiredMeridianStage != null) {
            val reqStage = runCatching { MeridianStage.valueOf(choice.requiredMeridianStage) }.getOrNull()
            if (reqStage != null && character.expansion.meridianProfile.stage.order < reqStage.order) {
                return StoryStepResult(
                    succeeded = false, character = character, nextNode = node,
                    messageAr = "يتطلب هذا الخيار بلوغ «${reqStage.labelAr}» (المرحلة ${reqStage.order}) — مساراتك الحالية «${character.expansion.meridianProfile.stage.labelAr}».",
                    messageEn = "Requires ${reqStage.labelEn} (Stage ${reqStage.order})."
                )
            }
        }
        if (choice.requiredRootElements.isNotEmpty()) {
            val root = birthDestinyEngine.effectiveRootProfile(character)
            val matches = root.hasRoot() && choice.requiredRootElements.any { elName ->
                runCatching { RootElement.valueOf(elName) }.getOrNull() in root.elements
            }
            if (!matches) {
                return StoryStepResult(
                    succeeded = false, character = character, nextNode = node,
                    messageAr = "يتطلب جذراً روحياً متوافقاً مع أحد العناصر: ${choice.requiredRootElements.joinToString("، ")}.",
                    messageEn = "Requires a Spiritual Root containing: ${choice.requiredRootElements.joinToString(", ")}."
                )
            }
        }
        if (choice.requiredPhysiqueId != null && character.expansion.specialPhysique?.physiqueId != choice.requiredPhysiqueId) {
            val physName = BirthAndPhysiqueCatalog.physiquesById[choice.requiredPhysiqueId]?.nameAr ?: choice.requiredPhysiqueId
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب امتلاك «$physName».",
                messageEn = "Requires Special Physique '$physName'."
            )
        }
        if (choice.requiredFateStar != null && character.expansion.fateStar?.name != choice.requiredFateStar) {
            val starName = runCatching { FateStarId.valueOf(choice.requiredFateStar).nameAr }.getOrDefault(choice.requiredFateStar)
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "يتطلب نجم المصير «$starName».",
                messageEn = "Requires Fate Star '$starName'."
            )
        }
        if (choice.requiredResourceId != null && (character.expansion.specialResources[choice.requiredResourceId] ?: 0) <= 0) {
            val resName = BirthAndPhysiqueCatalog.resourcesById[choice.requiredResourceId]?.nameAr ?: choice.requiredResourceId
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "تحتاج إلى المورد النادر «$resName» أولاً.",
                messageEn = "Requires rare resource '$resName'."
            )
        }
        if (choice.requiredFlag != null && character.consequenceFlags.none { it.id == choice.requiredFlag }) {
            return StoryStepResult(
                succeeded = false, character = character, nextNode = node,
                messageAr = "لم يتحقق الشرط المسبق لهذا الخيار بعد.",
                messageEn = "Prerequisite story flag has not been unlocked yet."
            )
        }

        var nextChar = applyStoryEffects(character, node, choice)

        // Update story arc progression
        val arcDef = StoryCatalog.arcsById[node.arcId]
        val arcMap = nextChar.expansion.storyArcs.toMutableMap()
        val prevProg = arcMap[node.arcId] ?: StoryArcProgress(arcId = node.arcId, status = StoryArcStatus.ACTIVE)

        val updatedCompletedIds = (prevProg.completedNodeIds + node.id).distinct()
        val rawNextNodeObj = if (!node.isFinalNode) StoryCatalog.nodeById(choice.nextNodeId) else null
        val nextNodeObj = if (rawNextNodeObj != null && rawNextNodeObj.id !in updatedCompletedIds) {
            rawNextNodeObj
        } else {
            arcDef?.nodes?.firstOrNull { it.nodeNumber > node.nodeNumber && it.id !in updatedCompletedIds }
        }
        val isNowCompleted = node.isFinalNode || nextNodeObj == null

        val fx = choice.effects
        val updatedProg = prevProg.copy(
            status = if (isNowCompleted) StoryArcStatus.COMPLETED else StoryArcStatus.ACTIVE,
            currentNodeId = nextNodeObj?.id,
            currentNodeNumber = nextNodeObj?.nodeNumber ?: node.totalNodes,
            lastEventSummaryAr = choice.outcomeSummaryAr,
            lastEventSummaryEn = choice.outcomeSummaryEn,
            completedNodeIds = updatedCompletedIds,
            decisionsMade = (prevProg.decisionsMade + "${node.titleAr}: ${choice.textAr}").takeLast(20),
            alliesGained = if (fx.addAllyName != null) (prevProg.alliesGained + fx.addAllyName).distinct() else prevProg.alliesGained,
            enemiesGained = if (fx.addEnemyName != null) (prevProg.enemiesGained + fx.addEnemyName).distinct() else prevProg.enemiesGained,
            debtsOwed = if (fx.addDebtName != null) (prevProg.debtsOwed + fx.addDebtName).distinct() else prevProg.debtsOwed,
            outcomes = (prevProg.outcomes + choice.outcomeSummaryAr).takeLast(12),
            endingSummaryAr = if (isNowCompleted) choice.outcomeSummaryAr else prevProg.endingSummaryAr,
            endingSummaryEn = if (isNowCompleted) choice.outcomeSummaryEn else prevProg.endingSummaryEn
        )
        arcMap[node.arcId] = updatedProg

        val bg = nextChar.expansion.background
        val isBgArc = node.arcId == bg.primaryArcId || node.arcId == bg.secondaryArcId
        val nextCommittedBgArcId = if (isBgArc) node.arcId else nextChar.expansion.committedBackgroundArcId
        if (isBgArc) {
            // Silently seal the alternate background arc with zero spoilers/notifications
            val otherBgArcId = if (node.arcId == bg.primaryArcId) bg.secondaryArcId else bg.primaryArcId
            arcMap[otherBgArcId] = StoryArcProgress(arcId = otherBgArcId, status = StoryArcStatus.LOCKED)
        }

        // If arc unlocked Jianghu, ensure WORLD_OPPORTUNITY / DANTIAN can appear
        if (fx.unlockJianghuTier && arcMap["WORLD_OPPORTUNITY"]?.status == StoryArcStatus.LOCKED) {
            arcMap["WORLD_OPPORTUNITY"] = StoryArcProgress(
                arcId = "WORLD_OPPORTUNITY",
                status = StoryArcStatus.ACTIVE,
                currentNodeId = "WORLD_OPPORTUNITY_01",
                currentNodeNumber = 1,
                lastEventSummaryAr = "بدأت أصداء الفرص الزمنية في جيانغهو.",
                lastEventSummaryEn = "Timed opportunities began circulating in Jianghu."
            )
        }
        if (fx.unlockSoulCultivation && arcMap["SOUL_REALM"]?.status == StoryArcStatus.LOCKED) {
            arcMap["SOUL_REALM"] = StoryArcProgress(
                arcId = "SOUL_REALM",
                status = StoryArcStatus.ACTIVE,
                currentNodeId = "SOUL_REALM_01",
                currentNodeNumber = 1,
                lastEventSummaryAr = "انفتح إدراك الروح الأولي.",
                lastEventSummaryEn = "Initial soul awareness opened."
            )
        }

        val logEntry = LifeLogEntry(
            age = nextChar.currentAge,
            textEn = "[${node.titleEn}] ${choice.outcomeSummaryEn}",
            textAr = "[${node.titleAr}] ${choice.outcomeSummaryAr}",
            textZh = choice.outcomeSummaryEn,
            isMilestone = node.isFinalNode || fx.unlockJianghuTier || fx.unlockCultivatorTier || fx.addTitleId != null
        )

        val isDeepXianxiaArc = StoryCatalog.xianxiaDeepArcsList.any { it.arcId == node.arcId }
        // Background & deep Xianxia arcs surface one node per future year (never chained immediately in the same year)
        val nextActiveStoryNodeId = if (isBgArc || isDeepXianxiaArc) null else nextNodeObj?.id

        nextChar = nextChar.copy(
            lifeLog = listOf(logEntry) + nextChar.lifeLog,
            expansion = nextChar.expansion.copy(
                storyArcs = arcMap,
                activeStoryNodeId = nextActiveStoryNodeId,
                committedBackgroundArcId = nextCommittedBgArcId
            )
        )

        return StoryStepResult(
            succeeded = true,
            character = nextChar,
            nextNode = nextNodeObj,
            messageAr = choice.outcomeSummaryAr,
            messageEn = choice.outcomeSummaryEn,
            triggerCombatEncounterId = fx.triggerCombatEncounterId
        )
    }

    private fun applyStoryEffects(
        character: Character,
        node: StoryNode,
        choice: StoryChoice
    ): Character {
        val fx = choice.effects
        var next = character

        val healthDelta = fx.healthDelta.coerceAtMost(4)
        val qiDelta = fx.qiDelta.coerceAtMost(4)
        val smartsDelta = fx.smartsDelta.coerceAtMost(4)
        val charismaDelta = fx.charismaDelta.coerceAtMost(4)
        val repDelta = ((fx.localRepDelta + fx.jianghuRepDelta) / 2).coerceAtMost(4)

        val newStats = next.stats.copy(
            health = next.stats.health + healthDelta,
            qi = next.stats.qi + qiDelta,
            smarts = next.stats.smarts + smartsDelta,
            charisma = next.stats.charisma + charismaDelta,
            wealth = (next.stats.wealth + fx.silverDelta).coerceAtLeast(0L),
            karma = next.stats.karma + fx.karmaDelta,
            reputation = next.stats.reputation + repDelta
        ).clamped()

        val diedFromStory = newStats.health <= 0
        val newCult = next.cultivation.copy(
            comprehension = (next.cultivation.comprehension + fx.comprehensionDelta).coerceIn(0, 100),
            progress = (next.cultivation.progress + fx.cultivationProgressDelta).coerceIn(0, 120)
        )

        // Flags
        val updatedFlags = next.consequenceFlags
            .filterNot { it.id in fx.removeFlags }
            .toMutableList()
        for (f in fx.addFlags) {
            if (updatedFlags.none { it.id == f }) {
                updatedFlags.add(ConsequenceFlag(id = f, setAtAge = next.currentAge))
            }
        }

        // Expansion updates
        var exp = next.expansion
        val rep = exp.factionReputation
        val updatedRep = rep.copy(
            local = rep.local + fx.localRepDelta,
            jianghu = rep.jianghu + fx.jianghuRepDelta,
            righteousSects = rep.righteousSects + fx.righteousRepDelta,
            demonicSects = rep.demonicSects + fx.demonicRepDelta,
            merchantsFamilies = rep.merchantsFamilies + fx.merchantRepDelta,
            hiddenSecret = rep.hiddenSecret + fx.hiddenRepDelta
        )

        val d = exp.dantian
        val updatedDantian = d.copy(
            purity = (d.purity + fx.dantianPurityDelta).coerceIn(0, 100),
            impurities = (d.impurities + fx.dantianImpuritiesDelta).coerceIn(0, 100),
            stability = (d.stability + fx.dantianStabilityDelta).coerceIn(0, 100)
        )

        var updatedSoul = exp.soul.copy(
            progress = (exp.soul.progress + fx.soulProgressDelta).coerceAtLeast(0),
            soulEnergy = (exp.soul.soulEnergy + fx.soulEnergyDelta).coerceIn(0, exp.soul.maxSoulEnergy)
        )
        if (fx.unlockSoulCultivation && !updatedSoul.discovered) {
            updatedSoul = updatedSoul.copy(discovered = true, rank = 1, soulDefense = 15)
        }

        // Fragmented manual additions (Rule 7.1: NEVER learn full technique until all 4 parts collected!)
        val updatedManuals = exp.manualFragments.toMutableList()
        if (fx.addFragmentManualId != null && fx.addFragmentPart != null) {
            val idx = updatedManuals.indexOfFirst { it.manualId == fx.addFragmentManualId }
            if (idx >= 0) {
                val m = updatedManuals[idx]
                val parts = m.collectedParts + fx.addFragmentPart
                updatedManuals[idx] = m.copy(
                    collectedParts = parts,
                    isCompleted = parts.size >= m.totalParts
                )
            } else {
                val tmpl = StoryCatalog.initialFragmentedManualTemplates[fx.addFragmentManualId]
                if (tmpl != null) {
                    val parts = setOf(fx.addFragmentPart)
                    updatedManuals.add(tmpl.copy(collectedParts = parts, isCompleted = parts.size >= tmpl.totalParts))
                }
            }
        }

        // Notes / Principles
        val notes = exp.knowledgePrinciples.toMutableList()
        fx.addNoteAr?.let { if (it !in notes) notes.add(it) }

        // Personality trait shifts
        val pScores = exp.personalityScores.toMutableMap()
        for ((k, v) in fx.personalityShift) {
            pScores[k] = (pScores[k] ?: 0) + v
        }

        // Progression tiers
        var nextTier = exp.progressionTier
        if (fx.unlockJianghuTier && nextTier == ProgressionTier.FANI) {
            nextTier = ProgressionTier.JIANGHU
        }
        if (fx.unlockCultivatorTier) {
            nextTier = ProgressionTier.CULTIVATOR
        }

        // Zone progress
        val zones = exp.zoneProgress.toMutableList()
        if (fx.zoneProgressId != null && fx.zoneProgressDelta != 0) {
            val zId = runCatching { CultivationZoneId.valueOf(fx.zoneProgressId) }.getOrNull()
            if (zId != null) {
                val zIdx = zones.indexOfFirst { it.zoneId == zId }
                if (zIdx >= 0 && zones[zIdx].unlocked) {
                    val cur = zones[zIdx]
                    val np = (cur.explorationProgress + fx.zoneProgressDelta).coerceIn(0, 100)
                    zones[zIdx] = cur.copy(explorationProgress = np, completed = cur.completed || np >= 100)
                }
            }
        }

        // Long-term injury
        val injuries = exp.injuries.toMutableList()
        if (fx.addInjuryId != null && injuries.none { it.id == fx.addInjuryId }) {
            injuries.add(buildInjuryById(fx.addInjuryId))
        }

        // Special resources & secret marks
        val updatedResources = exp.specialResources.toMutableMap()
        fx.grantResourceId?.let { rId ->
            updatedResources[rId] = (updatedResources[rId] ?: 0) + 1
        }
        fx.grantResourceId2?.let { rId ->
            updatedResources[rId] = (updatedResources[rId] ?: 0) + 1
        }
        fx.consumeResourceId?.let { rId ->
            val rem = (updatedResources[rId] ?: 0) - 1
            if (rem <= 0) updatedResources.remove(rId) else updatedResources[rId] = rem
        }
        val updatedMarks = if (fx.addSecretMark != null && fx.addSecretMark !in exp.secretMarks) {
            exp.secretMarks + fx.addSecretMark
        } else exp.secretMarks

        val updatedTechniques = if (fx.unlockTechniqueId != null && next.techniques.none { it.techniqueId == fx.unlockTechniqueId }) {
            next.techniques + LearnedTechnique(fx.unlockTechniqueId, 15)
        } else next.techniques

        exp = exp.copy(
            progressionTier = nextTier,
            spiritStones = (exp.spiritStones + fx.spiritStonesDelta).coerceAtLeast(0L),
            dantian = updatedDantian,
            soul = updatedSoul,
            zoneProgress = zones,
            manualFragments = updatedManuals,
            mysteryBloodlineIndex = exp.mysteryBloodlineIndex + fx.bloodlineIndexDelta,
            injuries = injuries,
            factionReputation = updatedRep,
            personalityScores = pScores,
            knowledgePrinciples = notes,
            specialResources = updatedResources,
            secretMarks = updatedMarks
        )

        next = next.copy(
            isAlive = !diedFromStory,
            causeOfDeath = if (diedFromStory) "Perished during story trial (${node.titleEn})" else next.causeOfDeath,
            stats = newStats,
            cultivation = newCult,
            techniques = updatedTechniques,
            consequenceFlags = updatedFlags,
            expansion = exp
        )

        // Post-birth Root Awakening (source-logged)
        if (fx.awakenRootCategory != null && fx.awakenRootElement != null) {
            val cat = runCatching { RootCategory.valueOf(fx.awakenRootCategory) }.getOrDefault(RootCategory.SINGLE)
            val el = runCatching { RootElement.valueOf(fx.awakenRootElement) }.getOrDefault(RootElement.WOOD)
            next = birthDestinyEngine.awakenRootFromStory(
                character = next,
                category = cat,
                element = el,
                quality = RootQualityGrade.MEDIUM,
                sourceAr = node.titleAr,
                sourceEn = node.titleEn,
                eventId = node.id
            )
        }

        // Special Crafted Root via story ritual (only consumes available recipe resources)
        if (fx.grantSpecialRootId != null) {
            val recipe = BirthAndPhysiqueCatalog.specialRootsById[fx.grantSpecialRootId]
            if (recipe != null) {
                val profile = com.example.data.model.SpiritualRootProfile(
                    category = recipe.category,
                    elements = recipe.elements,
                    quality = recipe.quality,
                    purity = 78 + recipe.quality.order * 2,
                    specialRootId = recipe.id,
                    nameEn = recipe.nameEn,
                    nameAr = recipe.nameAr,
                    nameZh = recipe.nameZh,
                    descEn = recipe.descEn,
                    descAr = recipe.descAr,
                    effectsSummaryEn = recipe.effectsEn,
                    effectsSummaryAr = recipe.effectsAr,
                    weaknessesEn = recipe.weaknessEn,
                    weaknessesAr = recipe.weaknessAr,
                    acquiredSourceEn = "Special Root Arc (${node.titleEn})",
                    acquiredSourceAr = "مسار الجذر المميز (${node.titleAr})",
                    acquiredEventId = node.id,
                    isMutated = recipe.category == RootCategory.MUTATED || recipe.category == RootCategory.ABERRANT
                )
                val consumed = next.expansion.specialResources.toMutableMap()
                (listOf(recipe.primaryResourceId) + recipe.supportingResourceIds).forEach { rId ->
                    val left = (consumed[rId] ?: 0) - 1
                    if (left <= 0) consumed.remove(rId) else consumed[rId] = left
                }
                next = next.copy(
                    expansion = next.expansion.copy(
                        rootProfile = profile,
                        specialResources = consumed,
                        dantian = next.expansion.dantian.copy(
                            rootType = profile.toLegacyRootType(),
                            rootGrowthProgress = maxOf(next.expansion.dantian.rootGrowthProgress, 45),
                            purity = maxOf(next.expansion.dantian.purity, profile.purity)
                        )
                    )
                )
            }
        }

        // Meridian Stage advancement via story
        if (fx.advanceMeridianTo != null) {
            val targetStage = runCatching { MeridianStage.valueOf(fx.advanceMeridianTo) }.getOrNull()
            if (targetStage != null && targetStage.order > next.expansion.meridianProfile.stage.order) {
                next = next.copy(
                    cultivation = next.cultivation.copy(
                        meridians = maxOf(next.cultivation.meridians, targetStage.order * 25)
                    ),
                    expansion = next.expansion.copy(
                        meridianProfile = next.expansion.meridianProfile.copy(
                            stage = targetStage,
                            controlStability = 40 + targetStage.order * 14
                        )
                    )
                )
                if (targetStage == MeridianStage.CELESTIAL) {
                    next = birthDestinyEngine.triggerCelestialPhysiqueRoll(
                        next,
                        SeededRNG(next.seed + next.currentAge + node.nodeNumber)
                    ).first
                }
            }
        }

        // Secret Physique acquisition or evolution (max 1 active physique)
        val hasChainFlag = fx.markSubmissionChain ||
            next.consequenceFlags.any { it.id == "HD_TOOK_CHAIN" }
        if (fx.grantPhysiqueId != null) {
            next = birthDestinyEngine.grantOrReplacePhysique(
                character = next,
                physiqueId = fx.grantPhysiqueId,
                sourceAr = node.titleAr,
                sourceEn = node.titleEn,
                hasSubmissionChain = hasChainFlag
            )
        } else if (fx.markSubmissionChain && next.expansion.specialPhysique != null) {
            next = next.copy(
                expansion = next.expansion.copy(
                    specialPhysique = next.expansion.specialPhysique!!.copy(hasSubmissionChain = true)
                )
            )
        }

        if (fx.addTitleId != null && fx.addTitleAr != null && fx.addTitleEn != null) {
            next = worldSimulationEngine.awardTitle(
                next, fx.addTitleId, fx.addTitleAr, fx.addTitleEn,
                reasonAr = node.titleAr, reasonEn = node.titleEn
            )
        }
        if (fx.worldMemoryTag != null) {
            next = worldSimulationEngine.addWorldMemory(
                next, summaryAr = fx.worldMemoryTag, summaryEn = choice.outcomeSummaryEn, category = "SAVED_PERSON"
            )
        }
        return dantianAndSoulEngine.checkQiCondensationUnlock(next)
    }

    private fun buildInjuryById(id: String): LongTermInjury = when (id) {
        "inj_arm_strain" -> LongTermInjury(
            id = "inj_arm_strain",
            nameEn = "Arm Strain",
            nameAr = "إجهاد الذراع",
            nameZh = "手臂劳损",
            severity = 1,
            remainingDays = 4,
            accuracyPenalty = 12,
            trainingEfficiencyPenalty = 8,
            treatmentCost = 35L
        )
        "inj_rib_bruise" -> LongTermInjury(
            id = "inj_rib_bruise",
            nameEn = "Bruised Ribs",
            nameAr = "رضوض الأضلاع",
            nameZh = "肋骨挫伤",
            severity = 1,
            remainingDays = 5,
            trainingEfficiencyPenalty = 12,
            qiFlowPenalty = 10,
            treatmentCost = 45L
        )
        else -> LongTermInjury(
            id = id,
            nameEn = "Lingering Exhaustion",
            nameAr = "إرهاق جسدي ممتد",
            nameZh = "持久疲惫",
            severity = 2,
            remainingDays = 6,
            trainingEfficiencyPenalty = 15,
            treatmentCost = 50L
        )
    }
}
