package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryChoice
import com.example.data.model.StoryEffects
import com.example.data.model.StoryNode

internal data class NodeSpec(
    val num: Int,
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val textEn: String,
    val expiresAfterDays: Int? = null,
    val canBeMissed: Boolean = false,
    val present: List<String> = emptyList(),
    val choices: List<StoryChoice>
)

internal fun buildArc(
    arcId: String,
    backgroundId: String?,
    titleAr: String,
    titleEn: String,
    hintAr: String,
    hintEn: String,
    specs: List<NodeSpec>
): StoryArcDefinition {
    val total = specs.size
    val nodes = specs.mapIndexed { idx, s ->
        val numStr = s.num.toString().padStart(2, '0')
        val id = "${arcId}_$numStr"
        val defaultNext = if (idx < total - 1) "${arcId}_${(specs[idx + 1].num).toString().padStart(2, '0')}" else null
        StoryNode(
            id = id,
            arcId = arcId,
            nodeNumber = s.num,
            totalNodes = total,
            titleEn = s.titleEn,
            titleAr = s.titleAr,
            textEn = s.textEn,
            textAr = s.textAr,
            requiredAp = null,
            expiresAfterDays = s.expiresAfterDays,
            presentCharacters = s.present,
            recordInStoryLog = true,
            canBeMissed = s.canBeMissed,
            isFinalNode = idx == total - 1,
            choices = s.choices.map { c ->
                val withNext = if (c.nextNodeId == null && defaultNext != null) c.copy(nextNodeId = defaultNext) else c
                withNext.copy(requiredAp = null)
            }
        )
    }
    return StoryArcDefinition(
        arcId = arcId,
        backgroundId = backgroundId,
        titleEn = titleEn,
        titleAr = titleAr,
        totalNodes = total,
        unlockHintEn = hintEn,
        unlockHintAr = hintAr,
        nodes = nodes
    )
}

internal fun ch(
    id: String,
    textAr: String,
    textEn: String,
    outAr: String,
    outEn: String,
    minSmarts: Int? = null,
    minQi: Int? = null,
    minSilver: Long? = null,
    reqFlag: String? = null,
    minHealth: Int? = null,
    minComprehension: Int? = null,
    reqTalentId: String? = null,
    reqRootEls: List<String> = emptyList(),
    reqMeridianStage: String? = null,
    reqPhysiqueId: String? = null,
    reqFateStar: String? = null,
    reqResourceId: String? = null,
    minRelationMeter: Int? = null,
    minReputation: Int? = null,
    nextId: String? = null,
    fx: StoryEffects = StoryEffects()
) = StoryChoice(
    id = id,
    textEn = textEn,
    textAr = textAr,
    requiredAp = null,
    apCost = 0,
    minSmarts = minSmarts,
    minQi = minQi,
    minSilver = minSilver,
    requiredFlag = reqFlag,
    minHealth = minHealth,
    minComprehension = minComprehension,
    requiredTalentId = reqTalentId,
    requiredRootElements = reqRootEls,
    requiredMeridianStage = reqMeridianStage,
    requiredPhysiqueId = reqPhysiqueId,
    requiredFateStar = reqFateStar,
    requiredResourceId = reqResourceId,
    minRelationMeter = minRelationMeter,
    minReputation = minReputation,
    nextNodeId = nextId,
    outcomeSummaryEn = outEn,
    outcomeSummaryAr = outAr,
    effects = fx
)
