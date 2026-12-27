package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * 20 Spiritual Root elements (5 traditional + 15 spiritual/aberrant elements).
 * Note: Elements are types, NOT tiers; power depends on quality, purity, harmony, and training.
 */
enum class RootElement(
    val isTraditional: Boolean,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    WOOD(true, "Wood", "الخشب", "木"),
    FIRE(true, "Fire", "النار", "火"),
    EARTH(true, "Earth", "الأرض", "土"),
    METAL(true, "Metal", "المعدن", "金"),
    WATER(true, "Water", "الماء", "水"),
    LIGHTNING(false, "Lightning", "البرق", "雷"),
    ICE(false, "Ice", "الجليد", "冰"),
    WIND(false, "Wind", "الرياح", "风"),
    LIGHT(false, "Light", "الضوء", "光"),
    DARK(false, "Darkness", "الظلام", "暗"),
    YIN(false, "Yin", "الين", "阴"),
    YANG(false, "Yang", "اليانغ", "阳"),
    POISON(false, "Poison", "السم", "毒"),
    BLOOD(false, "Blood", "الدم", "血"),
    LIFE(false, "Life", "الحياة", "生"),
    DEATH(false, "Death", "الموت", "死"),
    SOUND(false, "Sound", "الصوت", "音"),
    STARS(false, "Stars", "النجوم", "星"),
    VOID(false, "Void", "الفراغ", "虚空"),
    TIME(false, "Time", "الزمن", "时间");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

enum class RootCategory(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    NONE("No Spiritual Root", "بلا جذر روحي", "无灵根"),
    SINGLE("Single Root", "جذر مفرد", "单灵根"),
    DUAL("Dual Root", "جذر مزدوج", "双灵根"),
    MULTI("Multi Root", "جذر متعدد", "多灵根"),
    MUTATED("Mutated Root", "جذر متحوّر", "变异灵根"),
    ABERRANT("Aberrant Root", "جذر شاذ", "异种灵根"),
    SPECIAL_CRAFTED("Special Crafted Root", "جذر مميز مُشكَّل", "奇物塑成灵根");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

/**
 * Fixed 8 quality grades (distinct from cultivation realm).
 */
enum class RootQualityGrade(
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val captureRateMod: Double,
    val lossPenalty: Double,
    val controlMod: Double
) {
    POOR(1, "Poor", "رديء", "劣等", 0.70, 0.25, 0.75),
    LOW(2, "Low", "منخفض", "下品", 0.85, 0.18, 0.85),
    MEDIUM(3, "Medium", "متوسط", "中品", 1.00, 0.12, 1.00),
    HIGH(4, "High", "مرتفع", "上品", 1.18, 0.08, 1.12),
    PURE(5, "Pure", "نقي", "纯品", 1.35, 0.05, 1.24),
    SUPREME_PURE(6, "Supreme Pure", "فائق النقاء", "极纯", 1.50, 0.03, 1.35),
    CELESTIAL(7, "Celestial", "سماوي", "天品", 1.65, 0.02, 1.45),
    IMMORTAL(8, "Immortal", "خالد / أسطوري", "仙品", 1.80, 0.01, 1.55);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

enum class ElementRelation(
    val efficiencyMultiplier: Double,
    val instabilityRisk: Int,
    val labelEn: String,
    val labelAr: String
) {
    SYNERGY(1.22, 0, "Elemental Synergy", "تآزر عنصري"),
    BALANCED(1.10, 0, "Balanced Harmony", "توازن متناغم"),
    NEUTRAL(0.95, 2, "Neutral Compatibility", "توافق محايد"),
    CONFLICT_MODERATE(0.75, 8, "Moderate Conflict (Stability Penalty)", "تعارض متوسط (يتطلب توازناً)"),
    CONFLICT_SEVERE(0.55, 16, "Severe Conflict (Unstable Refinement)", "تعارض حاد (صقل غير مستقر)")
}

object ElementMatrix {
    private val synergyPairs = setOf(
        RootElement.WATER to RootElement.ICE,
        RootElement.WATER to RootElement.WOOD,
        RootElement.WOOD to RootElement.FIRE,
        RootElement.WOOD to RootElement.LIFE,
        RootElement.FIRE to RootElement.LIGHTNING,
        RootElement.FIRE to RootElement.EARTH,
        RootElement.EARTH to RootElement.METAL,
        RootElement.METAL to RootElement.WATER,
        RootElement.METAL to RootElement.LIGHTNING,
        RootElement.WIND to RootElement.SOUND,
        RootElement.WIND to RootElement.LIGHTNING,
        RootElement.LIGHT to RootElement.YANG,
        RootElement.DARK to RootElement.YIN,
        RootElement.DARK to RootElement.POISON,
        RootElement.DARK to RootElement.DEATH,
        RootElement.YIN to RootElement.ICE,
        RootElement.YANG to RootElement.FIRE,
        RootElement.STARS to RootElement.VOID,
        RootElement.STARS to RootElement.LIGHT,
        RootElement.VOID to RootElement.TIME,
        RootElement.BLOOD to RootElement.LIFE
    )

    private val balancedPairs = setOf(
        RootElement.YIN to RootElement.YANG,
        RootElement.LIFE to RootElement.DEATH,
        RootElement.LIGHT to RootElement.DARK
    )

    private val severeConflicts = setOf(
        RootElement.FIRE to RootElement.WATER,
        RootElement.FIRE to RootElement.ICE,
        RootElement.LIFE to RootElement.DEATH,
        RootElement.LIGHT to RootElement.DARK,
        RootElement.YIN to RootElement.YANG,
        RootElement.WOOD to RootElement.METAL
    )

    private val moderateConflicts = setOf(
        RootElement.EARTH to RootElement.WIND,
        RootElement.WATER to RootElement.EARTH,
        RootElement.LIGHTNING to RootElement.EARTH,
        RootElement.POISON to RootElement.LIGHT,
        RootElement.BLOOD to RootElement.LIGHT
    )

    private fun containsPair(set: Set<Pair<RootElement, RootElement>>, a: RootElement, b: RootElement): Boolean =
        (a to b) in set || (b to a) in set

    fun relationBetween(a: RootElement, b: RootElement): ElementRelation {
        if (a == b) return ElementRelation.SYNERGY
        return when {
            containsPair(synergyPairs, a, b) -> ElementRelation.SYNERGY
            containsPair(moderateConflicts, a, b) -> ElementRelation.CONFLICT_MODERATE
            containsPair(severeConflicts, a, b) -> ElementRelation.CONFLICT_SEVERE
            else -> ElementRelation.NEUTRAL
        }
    }

    fun evaluateTechniqueCompatibility(
        profile: SpiritualRootProfile,
        techElements: List<RootElement>,
        hasHarmoniousMeridians: Boolean = false,
        hasBalanceArt: Boolean = false
    ): ElementRelation {
        if (profile.category == RootCategory.NONE || profile.elements.isEmpty()) {
            return ElementRelation.CONFLICT_SEVERE
        }
        if (techElements.isEmpty()) return ElementRelation.NEUTRAL

        var best = ElementRelation.CONFLICT_SEVERE
        for (techEl in techElements) {
            for (rootEl in profile.elements) {
                val rel = when {
                    rootEl == techEl -> ElementRelation.SYNERGY
                    containsPair(balancedPairs, rootEl, techEl) &&
                        (techEl in profile.elements || profile.specialRootId in listOf("ROOT_YIN_YANG", "ROOT_TAI_CHI", "ROOT_LIFE_DEATH") || hasBalanceArt) ->
                        ElementRelation.BALANCED
                    else -> relationBetween(rootEl, techEl)
                }
                if (rel.efficiencyMultiplier > best.efficiencyMultiplier) {
                    best = rel
                }
            }
        }
        if (best == ElementRelation.CONFLICT_SEVERE && (hasHarmoniousMeridians || hasBalanceArt)) {
            return ElementRelation.CONFLICT_MODERATE
        }
        return best
    }
}
@JsonClass(generateAdapter = true)
data class SpiritualRootProfile(
    val category: RootCategory = RootCategory.NONE,
    val elements: List<RootElement> = emptyList(),
    val quality: RootQualityGrade = RootQualityGrade.MEDIUM,
    val purity: Int = 50,
    val specialRootId: String? = null,
    val nameEn: String = "No Spiritual Root",
    val nameAr: String = "بلا جذر روحي",
    val nameZh: String = "无灵根",
    val descEn: String = "Cannot capture ambient Qi or enter true Qi cultivation; mortal paths, body refinement, Jianghu arts, physques, talents, and fate stars remain open.",
    val descAr: String = "لا يستطيع التقاط التشي أو دخول زراعة التشي الحقيقية؛ تبقى حياة الفاني ومسارات الجيانغهو وصقل الجسد والبنيات والمواهب متاحة.",
    val effectsSummaryEn: String = "Qi cultivation blocked until a rare event or special ritual awakens a Spiritual Root.",
    val effectsSummaryAr: String = "زراعة التشي مغلقة حتى يُوقظ جذر عبر حدث نادر أو طقس خاص.",
    val weaknessesEn: String = "No ambient Qi sensing or Qi breakthroughs.",
    val weaknessesAr: String = "لا يلتقط التشي ولا يخترق مراتب الزراعة.",
    val acquiredSourceEn: String? = null,
    val acquiredSourceAr: String? = null,
    val acquiredEventId: String? = null,
    val isMutated: Boolean = false
) {
    fun hasRoot(): Boolean = category != RootCategory.NONE && elements.isNotEmpty()

    fun displayName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun toLegacyRootType(): SpiritualRootType = when {
        !hasRoot() -> SpiritualRootType.NONE
        specialRootId != null || quality.order >= 6 -> SpiritualRootType.PURE_HEAVENLY
        elements.size >= 2 && RootElement.FIRE in elements && RootElement.WATER in elements -> SpiritualRootType.DUAL_FIRE_WATER
        RootElement.FIRE in elements -> SpiritualRootType.FIRE
        RootElement.WATER in elements -> SpiritualRootType.WATER
        RootElement.WOOD in elements -> SpiritualRootType.WOOD
        RootElement.METAL in elements -> SpiritualRootType.METAL
        RootElement.EARTH in elements -> SpiritualRootType.EARTH
        else -> SpiritualRootType.PURE_HEAVENLY
    }

    companion object {
        fun fromLegacy(legacy: SpiritualRootType): SpiritualRootProfile = when (legacy) {
            SpiritualRootType.NONE -> SpiritualRootProfile()
            SpiritualRootType.FIRE -> single(RootElement.FIRE, RootQualityGrade.MEDIUM)
            SpiritualRootType.WATER -> single(RootElement.WATER, RootQualityGrade.MEDIUM)
            SpiritualRootType.WOOD -> single(RootElement.WOOD, RootQualityGrade.MEDIUM)
            SpiritualRootType.METAL -> single(RootElement.METAL, RootQualityGrade.MEDIUM)
            SpiritualRootType.EARTH -> single(RootElement.EARTH, RootQualityGrade.MEDIUM)
            SpiritualRootType.DUAL_FIRE_WATER -> dual(RootElement.FIRE, RootElement.WATER, RootQualityGrade.MEDIUM)
            SpiritualRootType.PURE_HEAVENLY -> single(RootElement.YANG, RootQualityGrade.PURE)
        }

        fun single(element: RootElement, quality: RootQualityGrade): SpiritualRootProfile = SpiritualRootProfile(
            category = RootCategory.SINGLE,
            elements = listOf(element),
            quality = quality,
            purity = 45 + quality.order * 6,
            nameEn = "${element.labelEn} Spiritual Root",
            nameAr = "جذر ${element.labelAr}",
            nameZh = "${element.labelZh}灵根",
            descEn = "A single-element root attuned to ${element.labelEn}, enabling focused refinement and clean technique resonance.",
            descAr = "جذر مفرد يتجاوب مع عنصر ${element.labelAr}، يمنح تركيزاً عالياً وسهولة في الصقل المتوافق.",
            effectsSummaryEn = "High affinity with ${element.labelEn} arts (${quality.labelEn}); capture rate ${(quality.captureRateMod * 100).toInt()}%.",
            effectsSummaryAr = "توافق مرتفع مع تقنيات ${element.labelAr} (${quality.labelAr})؛ كفاءة الالتقاط ${(quality.captureRateMod * 100).toInt()}٪.",
            weaknessesEn = "Reduced flexibility with opposing elements.",
            weaknessesAr = "أقل مرونة مع تقنيات العناصر المتعارضة."
        )

        fun dual(a: RootElement, b: RootElement, quality: RootQualityGrade): SpiritualRootProfile = SpiritualRootProfile(
            category = RootCategory.DUAL,
            elements = listOf(a, b),
            quality = quality,
            purity = 42 + quality.order * 5,
            nameEn = "Dual ${a.labelEn}-${b.labelEn} Root",
            nameAr = "جذر مزدوج (${a.labelAr} / ${b.labelAr})",
            nameZh = "${a.labelZh}${b.labelZh}双灵根",
            descEn = "Resonates with both ${a.labelEn} and ${b.labelEn}, offering tactical versatility when harmonized.",
            descAr = "يتجاوب مع عنصري ${a.labelAr} و${b.labelAr}، مما يمنح مرونة جيدة عند توازنهما.",
            effectsSummaryEn = "Supports ${a.labelEn} & ${b.labelEn} techniques (${quality.labelEn}).",
            effectsSummaryAr = "يدعم تقنيات ${a.labelAr} و${b.labelAr} (${quality.labelAr}).",
            weaknessesEn = if (ElementMatrix.relationBetween(a, b).instabilityRisk > 0) "Elements resist each other; needs Harmonious Meridians or a balance art." else "Slightly slower specialization than a Pure single root.",
            weaknessesAr = if (ElementMatrix.relationBetween(a, b).instabilityRisk > 0) "العنصران متوتران؛ يحتاجان خطوط طول متناغمة أو تقنية توازن." else "تخصص أبطأ قليلاً من الجذر المفرد النقي."
        )
    }
}

/**
 * Exact 4 Meridian Stages (Section 5).
 * Stage 3 Arabic name MUST be "خطوط الطول المتناغمة".
 */
enum class MeridianStage(
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descEn: String,
    val descAr: String,
    val allowedEn: String,
    val allowedAr: String,
    val lockedEn: String,
    val lockedAr: String,
    val nextReqEn: String,
    val nextReqAr: String,
    val qiPassEfficiency: Double,
    val energyWasteRate: Double
) {
    CLOSED(
        order = 1,
        labelEn = "Closed Meridians",
        labelAr = "خطوط الطول المغلقة",
        labelZh = "经脉闭塞",
        descEn = "Internal energy pathways remain blocked and cannot circulate spiritual Qi smoothly.",
        descAr = "المسارات الداخلية مغلقة أو عاجزة عن تمرير الطاقة الروحية بصورة منتظمة.",
        allowedEn = "Physical training, weapon forms, Jianghu martial combat, herbs, and mortal life.",
        allowedAr = "التدريب الجسدي، الفنون القتالية البشرية، الأسلحة، والأحداث اليومية.",
        lockedEn = "Regular Qi circulation, internal Qi arts, and spiritual breakthroughs remain locked.",
        lockedAr = "تدوير التشي المنتظم والتقنيات الداخلية واختراقات الزراعة ما زالت مغلقة.",
        nextReqEn = "Requires Body >= 60, Smarts >= 45, 80 Silver (or MERIDIAN_OPENING arc).",
        nextReqAr = "يتطلب جسد 60+، فهم/ذكاء 45+، و80 فضة (أو إتمام مسار فتح الخطوط).",
        qiPassEfficiency = 0.0,
        energyWasteRate = 0.50
    ),
    OPEN(
        order = 2,
        labelEn = "Open Meridians",
        labelAr = "خطوط الطول المفتوحة",
        labelZh = "经脉初通",
        descEn = "Channels now carry energy, though narrow walls still waste some Qi during refinement.",
        descAr = "أصبحت المسارات قادرة على تمرير الطاقة، لكنها ما زالت ضيقة وتهدر جزءاً من التشي عند الصقل.",
        allowedEn = "Start Qi circulation (if Root exists), basic Root-matched arts, and early cultivation breakthroughs.",
        allowedAr = "بدء تدوير التشي (لمن يملك جذراً)، التقنيات الأساسية، واختراقات الزراعة المبكرة.",
        lockedEn = "Complex balanced arts, dual-element weaving, and Celestial Physique awakening.",
        lockedAr = "التقنيات المتوسطة/المتقدمة التي تشترط تدفقاً متوازناً، وموروثات التناغم الدقيق.",
        nextReqEn = "Requires Body >= 72, Comprehension >= 28, Qi >= 35, 160 Silver (or MERIDIAN_ART arc).",
        nextReqAr = "يتطلب جسد 72+، استيعاب 28+، تشي 35+، و160 فضة (أو تدريب مسار الخطوط).",
        qiPassEfficiency = 0.85,
        energyWasteRate = 0.18
    ),
    HARMONIOUS(
        order = 3,
        labelEn = "Harmonious Meridians",
        labelAr = "خطوط الطول المتناغمة",
        labelZh = "经脉调和",
        descEn = "The entire meridian network flows in a synchronized circuit between Root, Dantian, and limbs.",
        descAr = "تنتظم شبكة خطوط الطول وتتصل في دورة متناغمة بين الجذر والدانتيان والأطراف.",
        allowedEn = "High Qi control, low waste, dual/multi-element stability, balanced & advanced techniques.",
        allowedAr = "تحكم عالٍ بالتشي، هدر منخفض، استقرار تقنيات العناصر المزدوجة، وفتح الفنون المتوازنة.",
        lockedEn = "The one-time Celestial Physique awakening awaits Stage 4.",
        lockedAr = "ما زالت الخطوط السماوية وإيقاظ البنية الجسدية المميزة بانتظار المرحلة الرابعة.",
        nextReqEn = "Requires Body >= 84, Comprehension >= 45, Qi >= 55, Rank >= 4 or Peak Dantian, 300 Silver.",
        nextReqAr = "يتطلب جسد 84+، استيعاب 45+، تشي 55+، دانتيان مستقر 75+، و300 فضة.",
        qiPassEfficiency = 1.12,
        energyWasteRate = 0.06
    ),
    CELESTIAL(
        order = 4,
        labelEn = "Celestial Meridians",
        labelAr = "الخطوط السماوية",
        labelZh = "天脉通玄",
        descEn = "Meridians mirror the energy veins of heaven and earth, triggering a rare physical awakening.",
        descAr = "تصل شبكة خطوط الطول إلى حالة استثنائية تشبه مرآة مصغرة لمسارات الطاقة في العالم.",
        allowedEn = "Peak Qi precision, master meridian arts, and one-time Special Physique awakening/evolution.",
        allowedAr = "دقة قصوى في التشي، فنون الخطوط العليا، وسحب/تطور بنية جسدية مميزة واحدة.",
        lockedEn = "All meridian stages complete.",
        lockedAr = "اكتملت جميع مراحل خطوط الطول.",
        nextReqEn = "Maximum Meridian Stage reached.",
        nextReqAr = "بلغت أعلى مرحلة في خطوط الطول.",
        qiPassEfficiency = 1.30,
        energyWasteRate = 0.02
    );

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}
@JsonClass(generateAdapter = true)
data class MeridianProfile(
    val stage: MeridianStage = MeridianStage.CLOSED,
    val controlStability: Int = 40,
    val celestialRollExecuted: Boolean = false,
    val celestialRollLogAr: String? = null,
    val celestialRollLogEn: String? = null
)

/**
 * Exact 4 Physique Rarity Tiers with exact weights (35% / 30% / 22% / 13%).
 */
enum class PhysiqueRarity(
    val probabilityWeight: Double,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    COMMON(0.35, "Common", "شائعة", "凡阶体质"),
    RARE(0.30, "Rare", "نادرة", "灵阶体质"),
    VERY_RARE(0.22, "Very Rare", "نادرة جدًا", "玄阶体质"),
    LEGENDARY(0.13, "Legendary", "أسطورية", "仙阶圣体");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}
data class SpecialPhysiqueSpec(
    val id: String,
    val number: Int,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val rarity: PhysiqueRarity,
    val descEn: String,
    val descAr: String,
    val effectsEn: String,
    val effectsAr: String,
    val limitsEn: String,
    val limitsAr: String,
    val compatibleElements: List<RootElement> = emptyList(),
    val conflictElements: List<RootElement> = emptyList(),
    val secretArcId: String? = null,
    val healthTrainingBonus: Int = 0,
    val combatResilienceBonus: Double = 0.0,
    val swordAffinityBonus: Double = 0.0,
    val alchemyBonus: Double = 0.0,
    val soulStabilityBonus: Int = 0
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
@JsonClass(generateAdapter = true)
data class ActivePhysiqueState(
    val physiqueId: String,
    val evolvedStage: Int = 1,
    val hasSubmissionChain: Boolean = false,
    val acquiredAge: Int = 0,
    val acquiredStageLabel: String = "",
    val sourceAr: String = "",
    val sourceEn: String = "",
    val evolutionHistory: List<String> = emptyList()
)

/**
 * Exact 12 Fate Stars (Section 8.3).
 */
enum class FateStarId(
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descEn: String,
    val descAr: String,
    val omenHintEn: String,
    val omenHintAr: String,
    val favoredEventCategories: List<String>
) {
    RISING_SWORD(
        "Rising Sword Star", "نجم السيف الصاعد", "破军剑星",
        "Attracts swordsmen, blade schools, and martial challenges—yet grants no free sword mastery.",
        "يميل إلى فتح أحداث تتعلق بالمبارزين والمدارس السيفية والاختبارات القتالية، لكنه لا يمنح مهارة السيف تلقائياً.",
        "Blades resonate around your path, bringing rivals and mentors alike.",
        "السيوف تستجيب لخطاك؛ قد تصادف متحدين أو معلمي نصل.",
        listOf("COMBAT", "CAREER")
    ),
    LONE_TRAVELER(
        "Lone Traveler Star", "نجم المسافر المنفرد", "孤星远游",
        "Opens hidden roads and solitary mentors far from home, though local ties require extra effort.",
        "يزيد احتمال ظهور فرص خارج موطنك ومقابلة معلمين أثناء السفر، وقد يجعل العلاقات المحلية أقل تكراراً.",
        "Roads beyond your birthplace call more loudly than village hearths.",
        "الطرق البعيدة عن موطنك تناديك أكثر من الروابط المحلية.",
        listOf("ADVENTURE", "CULTIVATION")
    ),
    HIDDEN_HEIR(
        "Hidden Heir Star", "نجم الوريث المخفي", "隐脉遗孤",
        "Surface hints point to tangled family seals and forgotten heirs—not guaranteed grandeur.",
        "يفتح إشارات متفرقة عن نسب أو إرث أو سر عائلي؛ وقد تكون الحقيقة أعقد مما يبدو.",
        "Old ledgers and sealed tokens surface near your name.",
        "تظهر إشارات إلى أختام قديمة أو حقيقة نسب منسية.",
        listOf("POLITICS", "SOCIAL")
    ),
    CALAMITY(
        "Calamity Star", "نجم الكارثة", "灾劫煞星",
        "Draws turbulent world shifts and perilous crises that hold rare growth at real risk.",
        "ترتبط به أحداث اضطراب وكوارث وتحولات في العالم؛ تمنح فرص نمو نادرة مع مخاطر حقيقية.",
        "Storm clouds gather where your footsteps settle.",
        "غيوم الاضطراب تقترب من طريقك حاملة تحديات ومخاطر حقيقية.",
        listOf("COMBAT", "ADVENTURE", "CRIME")
    ),
    ALCHEMIST(
        "Alchemist Star", "نجم الكيميائي", "丹道星",
        "Heightens encounters with ancient cauldrons, herbs, and rare minerals; study still required.",
        "يزيد ظهور أحداث الأعشاب والأفران والوصفات والمواد النادرة، دون أن يمنح معرفة الكيمياء بلا دراسة.",
        "Fragrant herbs and cracked furnaces cross your travels.",
        "الأعشاب النادرة والأفران المهجورة تتقاطع مع رحلتك.",
        listOf("HEALTH", "KNOWLEDGE", "CULTIVATION")
    ),
    MASTER_DISCIPLE(
        "Master & Disciple Star", "نجم المعلم والتابع", "师徒星",
        "Creates recurring crossings with teachers and students where reputation carries sharp weight.",
        "يفتح فرصاً متكررة للقاء معلمين أو تلاميذ، ويجعل سمعتك مؤثرة في قبول الآخرين بك.",
        "Lineage bonds and oaths of instruction shape your turning points.",
        "الروابط التعليمية بين المعلم والتلميذ تتكرر في منعطفات حياتك.",
        listOf("SOCIAL", "CULTIVATION")
    ),
    ANCIENT_BLOOD(
        "Ancient Blood Star", "نجم الدم القديم", "太古血星",
        "Connects to lineage chronicles and hereditary relics, without granting bloodlines for free.",
        "يرتبط بقصص السلالات والموروثات الوراثية والأسرار العائلية، ولا يمنح سلالة أو جذر دم تلقائياً.",
        "Faded crests and echoes of ancestral vows stir in old ruins.",
        "أختام السلالات القديمة وذكريات الأجداد تظهر في طريقك.",
        listOf("ADVENTURE", "CULTIVATION")
    ),
    DISTANT_VOID(
        "Distant Void Star", "نجم الفراغ البعيد", "遥空星",
        "Uncovers hidden passages, folded seals, and spatial mysteries (requires arts to traverse).",
        "يفتح إشارات إلى طرق مختفية وممرات وموروثات مكانية، ولا يسمح بالانتقال المكاني بلا تقنية مناسبة.",
        "Maps seem slightly bent near ruins you examine.",
        "تلاحظ ممرات صامتة وأختاماً مكانية في الأطلال البعيدة.",
        listOf("ADVENTURE", "KNOWLEDGE")
    ),
    SILENT_MOON(
        "Silent Moon Star", "نجم القمر الصامت", "寂月星",
        "Draws nocturnal encounters, lunar herbs, hidden informants, and quiet intrigue.",
        "يرتبط بالأحداث الليلية والأسرار والموارد القمرية والشخصيات التي لا تظهر نهاراً.",
        "Lanternless alleys and midnight lakes reveal what daylight hides.",
        "أسرار الليل والموارد القمرية تنكشف لك في السكون.",
        listOf("CRIME", "SOCIAL", "ADVENTURE")
    ),
    BURNING_SUN(
        "Burning Sun Star", "نجم الشمس المحترقة", "炽阳星",
        "Binds your path to solar relics, furnace trials, and endurance tests under harsh heat.",
        "يرتبط بالموارد الشمسية وتقنيات اليانغ والنار والاختبارات التي تتطلب ثباتاً.",
        "Noon light and ancient kilns test your resolve.",
        "حرارة الظهيرة والأفران الشمسية تختبر ثباتك.",
        listOf("COMBAT", "CULTIVATION")
    ),
    REINCARNATION_STAR(
        "Reincarnation Star", "نجم التناسخ", "轮回星",
        "Surfaces echoes of past cycles and familiar strangers, yet rebirth still obeys the 12 Soul Realms.",
        "يفتح إشارات مبكرة إلى ذكريات قديمة أو شخصيات مرتبطة بدورات سابقة، ولا يفتح التناسخ قبل شروط الروح.",
        "Déjà vu lingers around old names and crumbling temples.",
        "أصداء مألوفة من ذكريات قديمة تعترض خطواتك أحياناً.",
        listOf("CULTIVATION", "KNOWLEDGE")
    ),
    BROKEN_LUCK(
        "Broken Luck Star", "نجم الحظ المنكسر", "破运星",
        "Weaves rare windfalls with unexpected complications—balanced twists, never random punishment.",
        "يجمع بين فرص نادرة وعواقب غير متوقعة بتوازن قصصي، لا كعقاب عشوائي.",
        "Every fortunate turn carries a small hidden knot to untangle.",
        "الفرص النادرة تأتيك غالباً مع عقدة غير متوقعة تحتاج تدبيراً.",
        listOf("ADVENTURE", "WEALTH", "CRIME")
    );

    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}

/**
 * Unified Innate Talent IDs across 7 Rarity Tiers: preserves all 8 existing Trait enums + 6 core + 16 expanded Xianxia talents.
 */
enum class InnateTalentId {
    // Legacy 8 (mapped 1:1 from Trait)
    BRAVE,
    CUNNING,
    COMPASSIONATE,
    AMBITIOUS,
    LAZY,
    GENIUS,
    BEAUTIFUL,
    UGLY,
    // Core specialized 6
    STEADFAST_MEMORY,
    FAST_COMPREHENSION,
    SWORD_HEART,
    DANGER_SENSE,
    HERB_HAND,
    IRON_WILL,
    // Expanded Rare / Profound / Earth / Heaven / Apex (16)
    SPIRIT_MERCHANT,
    MEDITATION_ANCHOR,
    CAULDRON_SENSE,
    DRAGON_SINEW,
    SHADOW_FOOTWORK,
    FORMATIONS_EYE,
    ASTRAL_QI_VORTEX,
    JADE_BONE_MARROW,
    PILL_EMPEROR_HAND,
    SOUL_BEACON,
    HEAVENLY_SWORD_SOUL,
    DAO_RESONANCE,
    ETERNAL_LONGEVITY,
    PRIMORDIAL_DAO_HEART,
    APEX_HEAVEN_CHOSEN,
    IMMORTAL_CAULDRON_CROWN;

    fun toLegacyTraitOrNull(): Trait? = when (this) {
        BRAVE -> Trait.BRAVE
        CUNNING -> Trait.CUNNING
        COMPASSIONATE -> Trait.COMPASSIONATE
        AMBITIOUS -> Trait.AMBITIOUS
        LAZY -> Trait.LAZY
        GENIUS -> Trait.GENIUS
        BEAUTIFUL -> Trait.BEAUTIFUL
        UGLY -> Trait.UGLY
        else -> null
    }

    companion object {
        fun fromTrait(trait: Trait): InnateTalentId = valueOf(trait.name)
    }
}

enum class TalentRarity(
    val tierOrder: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val powerMultiplier: Double,
    val rollWeight: Double
) {
    MORTAL(1, "Mortal", "فاني (عادي)", "凡品", 1.00, 0.30),
    UNCOMMON(2, "Uncommon", "غير مألوف", "良品", 1.20, 0.24),
    RARE(3, "Rare", "نادر", "灵品", 1.45, 0.18),
    PROFOUND(4, "Profound", "عميق", "玄品", 1.75, 0.12),
    EARTH(5, "Earth-Grade", "أرضي", "地品", 2.10, 0.08),
    HEAVEN(6, "Heaven-Grade", "سماوي", "天品", 2.55, 0.05),
    APEX(7, "Apex", "الذروة", "绝巅", 3.10, 0.03);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

/**
 * Mandatory 12-field Innate Talent Card specification (Section 9.1) + scaled mechanical modifiers.
 */
data class InnateTalentSpec(
    val id: InnateTalentId,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val rarity: TalentRarity,
    val visibleDescEn: String,
    val visibleDescAr: String,
    val mechanicalEffectEn: String,
    val mechanicalEffectAr: String,
    val activationConditionEn: String,
    val activationConditionAr: String,
    val limitsAndFlawsEn: String,
    val limitsAndFlawsAr: String,
    val evolutionPathEn: String,
    val evolutionPathAr: String,
    val rootInteractionEn: String,
    val rootInteractionAr: String,
    val meridianInteractionEn: String,
    val meridianInteractionAr: String,
    val physiqueInteractionEn: String,
    val physiqueInteractionAr: String,
    val fateStarInteractionEn: String,
    val fateStarInteractionAr: String,
    val unlockedOptionsEn: String,
    val unlockedOptionsAr: String,
    val cultivationSpeedMod: Double = 0.0,
    val combatPowerMod: Double = 0.0,
    val breakthroughBonus: Double = 0.0,
    val alchemyBonus: Double = 0.0,
    val dodgeBonus: Double = 0.0,
    val eventSuccessBonus: Double = 0.0,
    val smartsTrainingBonus: Int = 0,
    val healthTrainingBonus: Int = 0,
    val deviationReduction: Double = 0.0
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
data class SpecialResourceSpec(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descEn: String,
    val descAr: String,
    val associatedTargetId: String,
    val sourceHintAr: String,
    val sourceHintEn: String
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
data class SpecialRootRecipe(
    val id: String,
    val arcId: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val category: RootCategory,
    val elements: List<RootElement>,
    val quality: RootQualityGrade,
    val primaryResourceId: String,
    val supportingResourceIds: List<String>,
    val minBodyHealth: Int,
    val minComprehension: Int,
    val descEn: String,
    val descAr: String,
    val effectsEn: String,
    val effectsAr: String,
    val weaknessEn: String,
    val weaknessAr: String
)

/**
 * Birth Destiny bundle rolled atomically during Character Creation (3 total rerolls allowed).
 * Never contains Special Physique (which is awakened only via Celestial Meridians or Secret Arcs).
 */
@JsonClass(generateAdapter = true)
data class BirthDestinyBundle(
    val rootProfile: SpiritualRootProfile,
    val meridianProfile: MeridianProfile,
    val innateTalentIds: List<InnateTalentId>,
    val fateStar: FateStarId,
    val birthOmenId: String = "omen_crane",
    val rollIndex: Int = 0
)
