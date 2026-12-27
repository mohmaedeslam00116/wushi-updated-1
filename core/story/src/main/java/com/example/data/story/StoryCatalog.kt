package com.example.data.story

import com.example.data.model.CharacterBackground
import com.example.data.model.ManualFragmentProgress
import com.example.data.model.ManualRarity
import com.example.data.model.ManualSubTier
import com.example.data.model.SpiritualRootType
import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryNode

object StoryCatalog {

    val backgroundArcs: List<StoryArcDefinition> by lazy {
        backgroundArcs1To4 + backgroundArcs5To8 + backgroundArcs9To12
    }

    val systemArcs: List<StoryArcDefinition> by lazy {
        systemAndWorldArcs
    }

    val destinyAndPhysiqueArcs: List<StoryArcDefinition> by lazy {
        rootAndMeridianArcs + specialRootArcs + secretPhysiqueArcs
    }

    val xianxiaDeepArcsList: List<StoryArcDefinition> by lazy {
        xianxiaDeepArcs
    }

    val allArcs: List<StoryArcDefinition> by lazy {
        backgroundArcs + systemArcs + destinyAndPhysiqueArcs + xianxiaDeepArcsList
    }

    val arcsById: Map<String, StoryArcDefinition> by lazy {
        allArcs.associateBy { it.arcId }
    }

    val nodesById: Map<String, StoryNode> by lazy {
        allArcs.flatMap { it.nodes }.associateBy { it.id }
    }

    fun arcsForBackground(background: CharacterBackground): List<StoryArcDefinition> =
        backgroundArcs.filter { it.backgroundId == background.name }

    fun nodeById(nodeId: String?): StoryNode? = nodeId?.let { nodesById[it] }

    val initialFragmentedManualTemplates: Map<String, ManualFragmentProgress> by lazy {
        mapOf(
            "manual_white_heaven_black_bone" to ManualFragmentProgress(
                manualId = "manual_white_heaven_black_bone",
                nameEn = "White Heaven & Black Bones Manual",
                nameAr = "دليل السماء البيضاء والعظام السوداء",
                nameZh = "白天黑骨经",
                rarity = ManualRarity.HEAVEN,
                subTier = ManualSubTier.LOW,
                totalParts = 4,
                compatibleRoots = listOf(SpiritualRootType.PURE_HEAVENLY, SpiritualRootType.WATER),
                isDemonic = true,
                linkedTechniqueId = "tech_shadow_step"
            ),
            "manual_ancestral_seal" to ManualFragmentProgress(
                manualId = "manual_ancestral_seal",
                nameEn = "Ancestral Soul Seal Script",
                nameAr = "مخطوطة الختم العائلي الروحية",
                nameZh = "祖传魂印诀",
                rarity = ManualRarity.PROFOUND,
                subTier = ManualSubTier.MID,
                totalParts = 4,
                compatibleRoots = listOf(SpiritualRootType.METAL, SpiritualRootType.PURE_HEAVENLY),
                isDemonic = false,
                linkedTechniqueId = "tech_cloud_dispersing_palm"
            ),
            "manual_spirit_dew_pill" to ManualFragmentProgress(
                manualId = "manual_spirit_dew_pill",
                nameEn = "Spirit Dew Refinement Formula",
                nameAr = "وصفة تقطير الندى الروحي",
                nameZh = "灵露炼丹方",
                rarity = ManualRarity.RARE,
                subTier = ManualSubTier.HIGH,
                totalParts = 4,
                compatibleRoots = listOf(SpiritualRootType.WOOD, SpiritualRootType.WATER),
                isDemonic = false,
                linkedTechniqueId = "tech_jade_lotus_breathing"
            ),
            "manual_body_clarity_pill" to ManualFragmentProgress(
                manualId = "manual_body_clarity_pill",
                nameEn = "Body Clarity Formula",
                nameAr = "وصفة صفاء الجسد",
                nameZh = "净身丹方",
                rarity = ManualRarity.GOOD,
                subTier = ManualSubTier.MID,
                totalParts = 4,
                compatibleRoots = listOf(SpiritualRootType.WOOD, SpiritualRootType.FIRE),
                isDemonic = false,
                linkedTechniqueId = "tech_iron_palm"
            )
        )
    }
}
