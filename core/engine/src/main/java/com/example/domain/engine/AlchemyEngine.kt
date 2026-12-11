package com.example.domain.engine

import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.InnateTalentId
import com.example.data.model.InventoryItem
import com.example.data.model.LifeLogEntry
import com.example.data.model.PillQuality
import com.example.data.model.RootElement
data class PillRecipe(
    val id: String,
    val basePillId: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descEn: String,
    val descAr: String,
    val effectEn: String,
    val effectAr: String,
    val primaryResourceId: String,
    val altResourceId: String,
    val fallbackHerbCount: Int = 1,
    val silverCost: Long,
    val minComprehension: Int,
    val baseDifficulty: Double,
    val affinityElements: List<RootElement>,
    val sellValueSilver: Long
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun desc(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descAr
        AppLanguage.ENGLISH, AppLanguage.CHINESE -> descEn
    }

    fun effect(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> effectAr
        AppLanguage.ENGLISH, AppLanguage.CHINESE -> effectEn
    }
}
data class AlchemyForecast(
    val successChance: Double,
    val highGradeChance: Double,
    val burnRisk: Double,
    val matchingReagentLabelAr: String?,
    val matchingReagentLabelEn: String?,
    val hasReagent: Boolean,
    val hasSilver: Boolean,
    val meetsComprehension: Boolean
) {
    val canBrew: Boolean get() = hasReagent && hasSilver && meetsComprehension
}
data class BrewOutcome(
    val character: Character,
    val succeeded: Boolean,
    val quality: PillQuality?,
    val itemId: String?,
    val messageAr: String,
    val messageEn: String
)
data class PillConsumeOutcome(
    val character: Character,
    val succeeded: Boolean,
    val messageAr: String,
    val messageEn: String
)

class AlchemyEngine(
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    companion object {
        private val ALCHEMY_TECH_IDS = setOf(
            "tech_jade_cauldron_alchemy",
            "tech_spirit_dew_refining",
            "tech_tang_toxin_alchemy",
            "tech_nine_turn_elixir_art",
            "tech_emei_golden_needle_art"
        )

        val recipes: List<PillRecipe> = listOf(
            PillRecipe(
                id = "recipe_healing_balm",
                basePillId = "pill_healing_balm",
                nameEn = "Jade Marrow Healing Balm",
                nameAr = "بلسم اليشم الشافي",
                nameZh = "玉髓疗伤膏",
                descEn = "Concentrated herbal salve distilled to knit wounds and mend chronic injuries.",
                descAr = "مرهم عشبي مقطر يرمم الجروح ويعالج الإصابات المزمنة بسرعة.",
                effectEn = "+14..28 Health & heals active injury",
                effectAr = "+١٤ إلى ٢٨ صحة ويعالج إصابة نشطة",
                primaryResourceId = "res_last_leaf_dew",
                altResourceId = "res_stone_sprout_seed",
                fallbackHerbCount = 1,
                silverCost = 20L,
                minComprehension = 5,
                baseDifficulty = 0.08,
                affinityElements = listOf(RootElement.LIFE, RootElement.WOOD),
                sellValueSilver = 65L
            ),
            PillRecipe(
                id = "recipe_qi_pill",
                basePillId = "pill_qi",
                nameEn = "Qi Condensation Pill",
                nameAr = "حبة تكثيف التشي",
                nameZh = "聚气丹",
                descEn = "Classic cultivator elixir compressing ambient Qi for cultivation & rank 9 breakthroughs.",
                descAr = "حبة تقليدية تكثف التشي وتفتح الطريق لاختراق المرتبة التاسعة.",
                effectEn = "+16..30 Qi, +10% breakthrough progress & +8..15% pill bonus",
                effectAr = "+١٦ إلى ٣٠ تشي، +١٠٪ تقدم، و+٨ إلى ١٥٪ لفرصة الاختراق",
                primaryResourceId = "res_submountain_spring_drop",
                altResourceId = "res_earth_heart_grain",
                fallbackHerbCount = 1,
                silverCost = 25L,
                minComprehension = 8,
                baseDifficulty = 0.14,
                affinityElements = listOf(RootElement.WOOD, RootElement.WATER),
                sellValueSilver = 120L
            ),
            PillRecipe(
                id = "recipe_dantian_clarity",
                basePillId = "pill_dantian_clarity",
                nameEn = "Dantian Clarity Elixir",
                nameAr = "إكسير صفاء الدانتيان",
                nameZh = "澄海清心丹",
                descEn = "Cool moonlit essence that dissolves impurities and steadies an agitated Dantian sea.",
                descAr = "خلاصة قمرية باردة تذيب الشوائب والتلوث وتعيد ثبات بحر الدانتيان.",
                effectEn = "+8..15% Purity, -10..18 Impurities, +8 Stability",
                effectAr = "+٨ إلى ١٥٪ نقاء الدانتيان، -١٠ إلى ١٨ شوائب، +٨ ثبات",
                primaryResourceId = "res_midnight_lily_petal",
                altResourceId = "res_twilight_flower",
                fallbackHerbCount = 1,
                silverCost = 45L,
                minComprehension = 12,
                baseDifficulty = 0.22,
                affinityElements = listOf(RootElement.WATER, RootElement.ICE, RootElement.LIGHT),
                sellValueSilver = 155L
            ),
            PillRecipe(
                id = "recipe_meridian_marrow",
                basePillId = "pill_meridian_marrow",
                nameEn = "Meridian Cleansing Pill",
                nameAr = "حبة تطهير المسارات",
                nameZh = "洗髓通脉丹",
                descEn = "Refines marrow channels and widens meridian flow for smoother Qi circulation.",
                descAr = "تنقي مجاري النخاع وتوسع خطوط الطول لتمرير طاقة أكثر سلاسة.",
                effectEn = "+6..12 Meridians, +8..15 Meridian Stability, +4 Body Purity",
                effectAr = "+٦ إلى ١٢ خطوط الطول، +٨ إلى ١٥ ثبات المسارات، +٤ نقاء جسدي",
                primaryResourceId = "res_sunken_moon_drop",
                altResourceId = "res_crimson_oath_flower",
                fallbackHerbCount = 2,
                silverCost = 60L,
                minComprehension = 15,
                baseDifficulty = 0.28,
                affinityElements = listOf(RootElement.WOOD, RootElement.WATER, RootElement.LIGHTNING),
                sellValueSilver = 195L
            ),
            PillRecipe(
                id = "recipe_breakthrough_elixir",
                basePillId = "pill_breakthrough_elixir",
                nameEn = "Nine-Turn Breakthrough Pill",
                nameAr = "حبة الاختراق التساعية",
                nameZh = "九转破境丹",
                descEn = "High-heat cauldron treasure condensed through nine turns to surge past realm bottlenecks.",
                descAr = "كنز فرن عالي الحرارة يُصهر بتسع دورات لاجتياز عوائق الاختراق الروحي.",
                effectEn = "+15..26% Next Breakthrough Bonus, +16 Qi & +12 Progress",
                effectAr = "+١٥ إلى ٢٦٪ نجاح الاختراق القادم، +١٦ تشي و+١٢ تقدم",
                primaryResourceId = "res_first_furnace_ember",
                altResourceId = "res_earth_heart_grain",
                fallbackHerbCount = 2,
                silverCost = 75L,
                minComprehension = 18,
                baseDifficulty = 0.34,
                affinityElements = listOf(RootElement.FIRE, RootElement.EARTH),
                sellValueSilver = 260L
            ),
            PillRecipe(
                id = "recipe_longevity_crane",
                basePillId = "pill_longevity_crane",
                nameEn = "White Crane Longevity Pill",
                nameAr = "حبة الكركي لإطالة العمر",
                nameZh = "白鹤延寿丹",
                descEn = "Precious crane-crest elixir extending natural lifespan while nourishing peak vitality.",
                descAr = "حبة نادرة تغذي أصل الحياة وتمنح سنوات إضافية في رحلة الخلود.",
                effectEn = "+2..5 Max Lifespan, +12 Health & +6 Qi Pool",
                effectAr = "+٢ إلى ٥ سنوات للعمر الأقصى، +١٢ صحة و+٦ مخزون التشي",
                primaryResourceId = "res_violet_cloud_core",
                altResourceId = "res_twilight_flower",
                fallbackHerbCount = 3,
                silverCost = 110L,
                minComprehension = 22,
                baseDifficulty = 0.40,
                affinityElements = listOf(RootElement.LIFE, RootElement.STARS, RootElement.FIRE),
                sellValueSilver = 360L
            ),
            PillRecipe(
                id = "recipe_spirit_surge",
                basePillId = "pill_spirit_surge",
                nameEn = "Spirit Surge Elixir",
                nameAr = "حبة فيض التشي الروحي",
                nameZh = "聚灵暴元丹",
                descEn = "Concentrated spiritual dew that surges pure Qi directly into the Dantian sea.",
                descAr = "ندى روحي مركز يضخ موجة تشي نقية ترفع الطاقة الكلية وسعة التشي.",
                effectEn = "+4..7 Qi Stat, +22..36 Qi & +8 Qi Pool",
                effectAr = "+٤ إلى ٧ إحصائية التشي، +٢٢ إلى ٣٦ تشي و+٨ سعة التشي",
                primaryResourceId = "res_submountain_spring_drop",
                altResourceId = "res_last_leaf_dew",
                fallbackHerbCount = 2,
                silverCost = 55L,
                minComprehension = 12,
                baseDifficulty = 0.20,
                affinityElements = listOf(RootElement.WATER, RootElement.WOOD, RootElement.LIGHTNING),
                sellValueSilver = 210L
            ),
            PillRecipe(
                id = "recipe_marrow_intellect",
                basePillId = "pill_marrow_intellect",
                nameEn = "Astral Insight Pill",
                nameAr = "حبة استنارة الذهن النجمية",
                nameZh = "星悟开智丹",
                descEn = "Clear starlight-infused pill sharpening memory, mind, and Dao comprehension.",
                descAr = "حبة مشبعة بنور النجوم تصفي الذهن وتسرّع فهم المخطوطات والداو.",
                effectEn = "+3..6 Smarts, +4..8 Comprehension & +6% Progress",
                effectAr = "+٣ إلى ٦ ذكاء، +٤ إلى ٨ استيعاب و+٦٪ تقدم",
                primaryResourceId = "res_sunken_moon_drop",
                altResourceId = "res_twilight_flower",
                fallbackHerbCount = 2,
                silverCost = 65L,
                minComprehension = 14,
                baseDifficulty = 0.24,
                affinityElements = listOf(RootElement.STARS, RootElement.WATER, RootElement.VOID),
                sellValueSilver = 230L
            ),
            PillRecipe(
                id = "recipe_jade_visage",
                basePillId = "pill_jade_visage",
                nameEn = "Jade Blossom Presence Pill",
                nameAr = "حبة زهرة اليشم للهيبة والجمال",
                nameZh = "驻颜玉露丹",
                descEn = "Fragrant petal essence refining skin radiance and natural noble presence.",
                descAr = "خلاصة بتلات نادرة تمنح إشراقاً جسدياً وجاذبيةً تأسر المجالس.",
                effectEn = "+3..5 Looks & +3..6 Charisma",
                effectAr = "+٣ إلى ٥ مظهر و+٣ إلى ٦ جاذبية",
                primaryResourceId = "res_midnight_lily_petal",
                altResourceId = "res_last_leaf_dew",
                fallbackHerbCount = 2,
                silverCost = 50L,
                minComprehension = 10,
                baseDifficulty = 0.18,
                affinityElements = listOf(RootElement.WOOD, RootElement.LIFE, RootElement.LIGHT),
                sellValueSilver = 185L
            ),
            PillRecipe(
                id = "recipe_dragon_valor",
                basePillId = "pill_dragon_valor",
                nameEn = "Azure Dragon Blood Pill",
                nameAr = "حبة دم التنين الأخضر",
                nameZh = "青龙血气丹",
                descEn = "Potent beast-blood tonic fortifying flesh vitality and commanding martial presence.",
                descAr = "مقوٍ قرمزي يشد الأوتار ويملأ الجسد بالعافية والهيبة القتالية.",
                effectEn = "+16..30 Health, +3..5 Reputation & +10 Body Purity",
                effectAr = "+١٦ إلى ٣٠ صحة، +٣ إلى ٥ سمعة و+١٠ نقاء جسدي",
                primaryResourceId = "res_crimson_oath_flower",
                altResourceId = "res_earth_heart_grain",
                fallbackHerbCount = 2,
                silverCost = 80L,
                minComprehension = 16,
                baseDifficulty = 0.30,
                affinityElements = listOf(RootElement.BLOOD, RootElement.FIRE, RootElement.EARTH),
                sellValueSilver = 270L
            ),
            PillRecipe(
                id = "recipe_foundation_seal",
                basePillId = "pill_foundation_seal",
                nameEn = "Foundation Consolidation Pill",
                nameAr = "حبة ترسيخ الأساس المتين",
                nameZh = "筑基固元丹",
                descEn = "Stabilizes the Dantian core prior to Foundation Establishment & Golden Core leaps.",
                descAr = "تثبّت بحر الدانتيان قبل قفزات تأسيس الأساس والنواة الذهبية وتقلل الشوائب.",
                effectEn = "+12..20 Dantian Stability, -10..16 Impurities & +14% Progress",
                effectAr = "+١٢ إلى ٢٠ ثبات الدانتيان، -١٠ إلى ١٦ شوائب و+١٤٪ تقدم",
                primaryResourceId = "res_earth_heart_grain",
                altResourceId = "res_stone_sprout_seed",
                fallbackHerbCount = 2,
                silverCost = 90L,
                minComprehension = 20,
                baseDifficulty = 0.32,
                affinityElements = listOf(RootElement.EARTH, RootElement.METAL, RootElement.WOOD),
                sellValueSilver = 290L
            ),
            PillRecipe(
                id = "recipe_nascent_soul_dew",
                basePillId = "pill_nascent_soul_dew",
                nameEn = "Nascent Soul Spirit Dew",
                nameAr = "ندى تغذية الروح الوليدة",
                nameZh = "养魂凝婴露",
                descEn = "Ethereal spiritual dew nourishing the Sea of Consciousness and Soul Ranks.",
                descAr = "قطرة أثيرية نادرة تغذي بحر الوعي وترفع طاقة وتقدم الروح.",
                effectEn = "+20..35 Soul Energy, +12..22 Soul Progress & +5 Comprehension",
                effectAr = "+٢٠ إلى ٣٥ طاقة روحية، +١٢ إلى ٢٢ تقدم الروح و+٥ استيعاب",
                primaryResourceId = "res_folded_distance_thread",
                altResourceId = "res_sunken_moon_drop",
                fallbackHerbCount = 3,
                silverCost = 140L,
                minComprehension = 26,
                baseDifficulty = 0.42,
                affinityElements = listOf(RootElement.VOID, RootElement.STARS, RootElement.YIN),
                sellValueSilver = 420L
            ),
            PillRecipe(
                id = "recipe_sky_tribulation_ward",
                basePillId = "pill_sky_tribulation_ward",
                nameEn = "Tribulation Ward Supreme Pill",
                nameAr = "حبة درع المحنة السماوية",
                nameZh = "护劫九霄丹",
                descEn = "High-realm cauldron treasure fortifying meridians against lightning tribulation recoil.",
                descAr = "كنز سماوي يحصن المسارات ويرفع نسبة نجاح الاختراقات الكبرى بقوة.",
                effectEn = "+22..35% Next Breakthrough Bonus, +18 Health & +12 Stability",
                effectAr = "+٢٢ إلى ٣٥٪ للاختراق القادم، +١٨ صحة و+١٢ ثبات الدانتيان",
                primaryResourceId = "res_violet_cloud_core",
                altResourceId = "res_first_furnace_ember",
                fallbackHerbCount = 3,
                silverCost = 180L,
                minComprehension = 30,
                baseDifficulty = 0.46,
                affinityElements = listOf(RootElement.LIGHTNING, RootElement.FIRE, RootElement.STARS),
                sellValueSilver = 520L
            ),
            PillRecipe(
                id = "recipe_heavenly_detox",
                basePillId = "pill_heavenly_detox",
                nameEn = "Nine-Lotus Cleansing Elixir",
                nameAr = "إكسير اللوتس التساعية المطهر",
                nameZh = "九莲净煞丹",
                descEn = "Purges Qi Deviation storms, deep toxins, and stubborn meridian impurities in one dose.",
                descAr = "يمسح انحراف التشي والسموم العميقة والشوائب المستعصية في جرعة واحدة.",
                effectEn = "Clears Qi Deviation, cures injury, -16 Impurities & +10 Health",
                effectAr = "يزيل انحراف التشي تماماً، يعالج إصابة، -١٦ شوائب و+١٠ صحة",
                primaryResourceId = "res_unrisen_sun_ash",
                altResourceId = "res_midnight_lily_petal",
                fallbackHerbCount = 2,
                silverCost = 120L,
                minComprehension = 24,
                baseDifficulty = 0.36,
                affinityElements = listOf(RootElement.LIFE, RootElement.LIGHT, RootElement.WATER),
                sellValueSilver = 380L
            )
        )

        val recipesById: Map<String, PillRecipe> = recipes.associateBy { it.id }

        fun parsePillIdAndQuality(itemId: String): Pair<String, PillQuality> {
            val parts = itemId.split("__")
            if (parts.size == 2) {
                val q = PillQuality.entries.firstOrNull { it.name.equals(parts[1], ignoreCase = true) }
                    ?: PillQuality.NORMAL
                return parts[0] to q
            }
            return itemId to PillQuality.NORMAL
        }
    }

    fun calculateBrewForecast(character: Character, recipe: PillRecipe): AlchemyForecast {
        val learnedAlchemy = character.techniques.filter { it.techniqueId in ALCHEMY_TECH_IDS }
        val techCountBonus = (learnedAlchemy.size * 0.07).coerceAtMost(0.24)
        val profBonus = if (learnedAlchemy.isNotEmpty()) {
            (learnedAlchemy.maxOf { it.proficiency } / 500.0).coerceAtMost(0.18)
        } else 0.0

        val physSpec = character.expansion.specialPhysique?.physiqueId?.let { BirthAndPhysiqueCatalog.physiquesById[it] }
        val physAlchemyBonus = physSpec?.alchemyBonus ?: 0.0
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val talentAlchemyBonus = talentMods.alchemyBonus

        val root = birthDestinyEngine.effectiveRootProfile(character)
        val rootAffinityBonus = if (root.elements.any { it in recipe.affinityElements }) 0.08 else 0.0
        val purityMod = ((character.expansion.dantian.purity - 45) / 400.0).coerceIn(-0.08, 0.12)
        val masteryBonus = (character.expansion.alchemyMasteryXp / 200.0).coerceAtMost(0.12)

        val successChance = (
            0.52 +
                (character.cultivation.comprehension / 240.0) +
                (character.stats.smarts / 320.0) +
                techCountBonus +
                profBonus +
                physAlchemyBonus +
                talentAlchemyBonus +
                rootAffinityBonus +
                purityMod +
                masteryBonus -
                recipe.baseDifficulty
            ).coerceIn(0.20, 0.98)

        val highGradeChance = (
            0.12 +
                techCountBonus * 0.7 +
                profBonus * 0.8 +
                physAlchemyBonus * 0.9 +
                (talentAlchemyBonus * 0.75) +
                (rootAffinityBonus * 0.75) +
                (masteryBonus * 0.8)
            ).coerceIn(0.08, 0.82)

        val burnRisk = ((1.0 - successChance) * 0.65).coerceIn(0.02, 0.55)

        val primaryQty = character.expansion.specialResources[recipe.primaryResourceId] ?: 0
        val altQty = character.expansion.specialResources[recipe.altResourceId] ?: 0
        val herbQty = character.inventory.filter { it.id == "herb_spirit" }.sumOf { it.quantity }

        val (hasReagent, labelAr, labelEn) = when {
            primaryQty > 0 -> {
                val spec = BirthAndPhysiqueCatalog.resourcesById[recipe.primaryResourceId]
                Triple(true, spec?.nameAr ?: recipe.primaryResourceId, spec?.nameEn ?: recipe.primaryResourceId)
            }
            altQty > 0 -> {
                val spec = BirthAndPhysiqueCatalog.resourcesById[recipe.altResourceId]
                Triple(true, spec?.nameAr ?: recipe.altResourceId, spec?.nameEn ?: recipe.altResourceId)
            }
            herbQty >= recipe.fallbackHerbCount -> {
                Triple(
                    true,
                    "عشبة روحية ×${recipe.fallbackHerbCount}",
                    "Spirit Herb x${recipe.fallbackHerbCount}"
                )
            }
            else -> {
                val spec = BirthAndPhysiqueCatalog.resourcesById[recipe.primaryResourceId]
                Triple(
                    false,
                    "${spec?.nameAr ?: recipe.primaryResourceId} أو عشبة روحية ×${recipe.fallbackHerbCount}",
                    "${spec?.nameEn ?: recipe.primaryResourceId} or Spirit Herb x${recipe.fallbackHerbCount}"
                )
            }
        }

        return AlchemyForecast(
            successChance = successChance,
            highGradeChance = highGradeChance,
            burnRisk = burnRisk,
            matchingReagentLabelAr = labelAr,
            matchingReagentLabelEn = labelEn,
            hasReagent = hasReagent,
            hasSilver = character.stats.wealth >= recipe.silverCost,
            meetsComprehension = character.cultivation.comprehension >= recipe.minComprehension
        )
    }

    fun brewPill(character: Character, recipeId: String, rng: SeededRNG): BrewOutcome {
        val recipe = recipesById[recipeId] ?: return BrewOutcome(
            character = character,
            succeeded = false,
            quality = null,
            itemId = null,
            messageAr = "وصفة الخيمياء غير موجودة.",
            messageEn = "Alchemy recipe not found."
        )
        val forecast = calculateBrewForecast(character, recipe)
        if (!forecast.meetsComprehension) {
            return BrewOutcome(
                character, false, null, null,
                "تتطلب هذه الوصفة استيعاباً ${recipe.minComprehension}+ لفهم تفاعل الحرارة.",
                "Requires Comprehension ${recipe.minComprehension}+ to control this brew."
            )
        }
        if (!forecast.hasReagent) {
            return BrewOutcome(
                character, false, null, null,
                "ينقصك المورد المطلوب: ${forecast.matchingReagentLabelAr}.",
                "Missing reagent: ${forecast.matchingReagentLabelEn}."
            )
        }
        if (!forecast.hasSilver) {
            return BrewOutcome(
                character, false, null, null,
                "تحتاج ${recipe.silverCost} فضة لفحم الفرن وتثبيت الحرارة.",
                "Needs ${recipe.silverCost} Silver for cauldron fuel."
            )
        }

        // Deduct reagent & silver
        val updatedResources = character.expansion.specialResources.toMutableMap()
        val updatedInventory = character.inventory.toMutableList()
        val primaryQty = updatedResources[recipe.primaryResourceId] ?: 0
        val altQty = updatedResources[recipe.altResourceId] ?: 0
        when {
            primaryQty > 0 -> {
                if (primaryQty <= 1) updatedResources.remove(recipe.primaryResourceId)
                else updatedResources[recipe.primaryResourceId] = primaryQty - 1
            }
            altQty > 0 -> {
                if (altQty <= 1) updatedResources.remove(recipe.altResourceId)
                else updatedResources[recipe.altResourceId] = altQty - 1
            }
            else -> {
                deductInventoryItem(updatedInventory, "herb_spirit", recipe.fallbackHerbCount)
            }
        }

        val succeeded = rng.nextBoolean(forecast.successChance)
        if (!succeeded) {
            val burned = rng.nextBoolean(forecast.burnRisk + 0.25)
            val hpLoss = if (burned) 8 else 3
            val impurityGain = if (burned) 4 else 2
            val newStats = character.stats.copy(
                wealth = character.stats.wealth - recipe.silverCost,
                health = (character.stats.health - hpLoss).coerceAtLeast(0)
            ).clamped()
            val newChar = character.copy(
                stats = newStats,
                isAlive = newStats.health > 0,
                causeOfDeath = if (newStats.health <= 0) "Cauldron backlash during alchemy refinement" else character.causeOfDeath,
                inventory = updatedInventory,
                cultivation = character.cultivation.copy(
                    comprehension = character.cultivation.comprehension + 1
                ),
                expansion = character.expansion.copy(
                    specialResources = updatedResources,
                    alchemyMasteryXp = character.expansion.alchemyMasteryXp + 4,
                    dantian = character.expansion.dantian.copy(
                        impurities = (character.expansion.dantian.impurities + impurityGain).coerceAtMost(100),
                        contamination = (character.expansion.dantian.contamination + if (burned) 2 else 0).coerceAtMost(100)
                    )
                )
            )
            val msgAr = if (burned) {
                "انفجرت حرارة الفرن أثناء صهر «${recipe.nameAr}»! (-$hpLoss صحة، +$impurityGain شوائب، +٤ خبرة خيمياء)"
            } else {
                "تبدد بخار «${recipe.nameAr}» قبل التبلور (+٤ خبرة خيمياء)."
            }
            val msgEn = if (burned) {
                "Cauldron backlashed while refining ${recipe.nameEn}! (-$hpLoss HP, +$impurityGain impurities, +4 Mastery XP)"
            } else {
                "${recipe.nameEn} vaporized before condensing (+4 Alchemy Mastery XP)."
            }
            return BrewOutcome(newChar, false, null, null, msgAr, msgEn)
        }

        val roll = rng.nextDouble()
        val quality = when {
            roll < forecast.highGradeChance * 0.30 -> PillQuality.PERFECT
            roll < forecast.highGradeChance -> PillQuality.PURE
            rng.nextBoolean(0.14) -> PillQuality.IMPURE
            else -> PillQuality.NORMAL
        }
        val itemId = if (quality == PillQuality.NORMAL && recipe.basePillId == "pill_qi") {
            "pill_qi"
        } else {
            "${recipe.basePillId}__${quality.name.lowercase()}"
        }

        val fullNameEn = "${recipe.nameEn} (${quality.labelEn})"
        val fullNameAr = "${recipe.nameAr} (${quality.labelAr})"
        val fullNameZh = "${recipe.nameZh}（${quality.labelZh}）"
        val value = (recipe.sellValueSilver * quality.potencyMult).toLong().coerceAtLeast(25L)

        val existingIdx = updatedInventory.indexOfFirst { it.id == itemId }
        if (existingIdx >= 0) {
            val prev = updatedInventory[existingIdx]
            updatedInventory[existingIdx] = prev.copy(quantity = prev.quantity + 1)
        } else {
            updatedInventory.add(
                InventoryItem(
                    id = itemId,
                    nameEn = fullNameEn,
                    nameAr = fullNameAr,
                    nameZh = fullNameZh,
                    type = "pill",
                    quantity = 1,
                    value = value
                )
            )
        }

        val xpGain = when (quality) {
            PillQuality.PERFECT -> 16
            PillQuality.PURE -> 12
            PillQuality.NORMAL -> 8
            PillQuality.IMPURE -> 5
        }
        val logEntry = LifeLogEntry(
            age = character.currentAge,
            textEn = "Refined $fullNameEn inside the Alchemy Cauldron.",
            textAr = "صقلت «$fullNameAr» بنجاح في فرن الخيمياء.",
            textZh = "炼制出「$fullNameZh」。",
            isMilestone = quality == PillQuality.PERFECT
        )
        val updatedChar = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - recipe.silverCost).clamped(),
            inventory = updatedInventory,
            cultivation = character.cultivation.copy(
                comprehension = character.cultivation.comprehension + if (quality == PillQuality.PERFECT) 2 else 1
            ),
            lifeLog = (listOf(logEntry) + character.lifeLog).take(120),
            expansion = character.expansion.copy(
                specialResources = updatedResources,
                alchemyMasteryXp = character.expansion.alchemyMasteryXp + xpGain
            )
        )
        return BrewOutcome(
            character = updatedChar,
            succeeded = true,
            quality = quality,
            itemId = itemId,
            messageAr = "نجحت في تقطير «$fullNameAr» (+$xpGain خبرة خيمياء)!",
            messageEn = "Successfully brewed $fullNameEn (+$xpGain Alchemy XP)!"
        )
    }

    fun consumePill(character: Character, itemId: String): PillConsumeOutcome {
        val inv = character.inventory.toMutableList()
        val idx = inv.indexOfFirst { it.id == itemId && it.quantity > 0 }
        if (idx < 0) {
            return PillConsumeOutcome(character, false, "الحبة غير متوفرة في حقيبتك.", "Pill not found in inventory.")
        }
        val item = inv[idx]
        if (item.quantity <= 1) inv.removeAt(idx) else inv[idx] = item.copy(quantity = item.quantity - 1)

        val (baseId, quality) = parsePillIdAndQuality(itemId)
        val mult = quality.potencyMult
        val impureResidue = if (quality == PillQuality.IMPURE) 4 else 0

        var stats = character.stats
        var cult = character.cultivation
        var dantian = character.expansion.dantian
        var meridian = character.expansion.meridianProfile
        var soul = character.expansion.soul
        var injuries = character.expansion.injuries
        var pendingBonus = character.expansion.pendingBreakthroughPillBonus
        var maxAge = character.maxAge
        val msgAr: String
        val msgEn: String

        when (baseId) {
            "pill_healing_balm" -> {
                val hpGain = (18 * mult).toInt().coerceAtLeast(10)
                stats = stats.copy(health = stats.health + hpGain).clamped()
                if (injuries.isNotEmpty()) {
                    val first = injuries.first()
                    injuries = if (first.remainingDays <= 2 || quality == PillQuality.PURE || quality == PillQuality.PERFECT) {
                        injuries.drop(1)
                    } else {
                        listOf(first.copy(remainingDays = first.remainingDays - 2, severity = (first.severity - 1).coerceAtLeast(1))) + injuries.drop(1)
                    }
                }
                msgAr = "تناولت «${item.nameAr}»: +$hpGain صحة وعولجت آثار الإصابات."
                msgEn = "Used ${item.nameEn}: +$hpGain HP and mended active injuries."
            }

            "pill_dantian_clarity" -> {
                val purityGain = (10 * mult).toInt().coerceAtLeast(5)
                val impDrop = (12 * mult).toInt().coerceAtLeast(6)
                val contDrop = (7 * mult).toInt().coerceAtLeast(3)
                dantian = dantian.copy(
                    purity = (dantian.purity + purityGain).coerceAtMost(100),
                    impurities = (dantian.impurities - impDrop + impureResidue).coerceIn(0, 100),
                    contamination = (dantian.contamination - contDrop).coerceAtLeast(0),
                    stability = (dantian.stability + 8).coerceAtMost(100)
                )
                msgAr = "تناولت «${item.nameAr}»: +$purityGain% نقاء الدانتيان، -$impDrop شوائب، +٨ ثبات."
                msgEn = "Consumed ${item.nameEn}: +$purityGain% Dantian purity, -$impDrop impurities, +8 stability."
            }

            "pill_meridian_marrow" -> {
                val merGain = (8 * mult).toInt().coerceAtLeast(4)
                val stabGain = (10 * mult).toInt().coerceAtLeast(5)
                cult = cult.copy(
                    meridians = (cult.meridians + merGain).coerceAtMost(100),
                    bodyPurity = (cult.bodyPurity + (4 * mult).toInt()).coerceAtMost(100)
                )
                meridian = meridian.copy(
                    controlStability = (meridian.controlStability + stabGain).coerceAtMost(100)
                )
                msgAr = "تناولت «${item.nameAr}»: +$merGain خطوط الطول و+$stabGain ثبات مسارات."
                msgEn = "Consumed ${item.nameEn}: +$merGain Meridians & +$stabGain Meridian stability."
            }

            "pill_breakthrough_elixir" -> {
                val bonusAdd = (16 * mult).toInt().coerceIn(10, 28)
                val qiGain = (16 * mult).toInt()
                pendingBonus = (pendingBonus + bonusAdd).coerceAtMost(40)
                cult = cult.copy(
                    qiCurrent = (cult.qiCurrent + qiGain).coerceAtMost(cult.qiPool),
                    progress = (cult.progress + 12).coerceAtMost(120)
                )
                msgAr = "تناولت «${item.nameAr}»: +$bonusAdd% لفرصة الاختراق القادم، +$qiGain تشي و+١٢ تقدم."
                msgEn = "Consumed ${item.nameEn}: +$bonusAdd% next breakthrough bonus, +$qiGain Qi, +12 progress."
            }

            "pill_longevity_crane" -> {
                val ageGain = when (quality) {
                    PillQuality.PERFECT -> 5
                    PillQuality.PURE -> 4
                    PillQuality.NORMAL -> 3
                    PillQuality.IMPURE -> 2
                }
                maxAge += ageGain
                stats = stats.copy(health = stats.health + 12).clamped()
                cult = cult.copy(
                    qiPool = cult.qiPool + 6,
                    qiCurrent = (cult.qiCurrent + 10).coerceAtMost(cult.qiPool + 6)
                )
                msgAr = "تناولت «${item.nameAr}»: ارتفع العمر الأقصى بمقدار $ageGain سنوات (+١٢ صحة، +٦ مخزون تشي)."
                msgEn = "Consumed ${item.nameEn}: Max lifespan extended by $ageGain years (+12 HP, +6 Qi Pool)."
            }

            "pill_spirit_surge" -> {
                val statGain = (5 * mult).toInt().coerceIn(3, 8)
                val qiGain = (26 * mult).toInt().coerceAtLeast(16)
                val poolGain = (8 * mult).toInt().coerceAtLeast(4)
                stats = stats.copy(qi = stats.qi + statGain).clamped()
                cult = cult.copy(
                    qiPool = cult.qiPool + poolGain,
                    qiCurrent = (cult.qiCurrent + qiGain).coerceAtMost(cult.qiPool + poolGain)
                )
                msgAr = "تناولت «${item.nameAr}»: +$statGain قوة تشي، +$qiGain تشي حالي، و+$poolGain سعة المخزون."
                msgEn = "Consumed ${item.nameEn}: +$statGain Qi stat, +$qiGain Qi & +$poolGain Qi Pool."
            }

            "pill_marrow_intellect" -> {
                val smartsGain = (4 * mult).toInt().coerceIn(2, 7)
                val compGain = (6 * mult).toInt().coerceIn(3, 10)
                stats = stats.copy(smarts = stats.smarts + smartsGain).clamped()
                cult = cult.copy(
                    comprehension = (cult.comprehension + compGain).coerceIn(0, 100),
                    progress = (cult.progress + 6).coerceAtMost(120)
                )
                msgAr = "تناولت «${item.nameAr}»: +$smartsGain ذكاء، +$compGain استيعاب، +٦٪ تقدم."
                msgEn = "Consumed ${item.nameEn}: +$smartsGain Smarts, +$compGain Comprehension & +6% progress."
            }

            "pill_jade_visage" -> {
                val looksGain = (4 * mult).toInt().coerceIn(2, 6)
                val charismaGain = (4 * mult).toInt().coerceIn(2, 7)
                stats = stats.copy(
                    looks = stats.looks + looksGain,
                    charisma = stats.charisma + charismaGain
                ).clamped()
                msgAr = "تناولت «${item.nameAr}»: +$looksGain مظهر، +$charismaGain جاذبية."
                msgEn = "Consumed ${item.nameEn}: +$looksGain Looks & +$charismaGain Charisma."
            }

            "pill_dragon_valor" -> {
                val hpGain = (20 * mult).toInt().coerceAtLeast(12)
                val repGain = (4 * mult).toInt().coerceIn(2, 6)
                stats = stats.copy(
                    health = stats.health + hpGain,
                    reputation = stats.reputation + repGain
                ).clamped()
                cult = cult.copy(bodyPurity = (cult.bodyPurity + 10).coerceAtMost(100))
                msgAr = "تناولت «${item.nameAr}»: +$hpGain صحة، +$repGain سمعة، +١٠ نقاء جسدي."
                msgEn = "Consumed ${item.nameEn}: +$hpGain Health, +$repGain Reputation & +10 Body Purity."
            }

            "pill_foundation_seal" -> {
                val stabGain = (14 * mult).toInt().coerceAtLeast(8)
                val impDrop = (12 * mult).toInt().coerceAtLeast(6)
                dantian = dantian.copy(
                    stability = (dantian.stability + stabGain).coerceAtMost(100),
                    impurities = (dantian.impurities - impDrop + impureResidue).coerceIn(0, 100)
                )
                cult = cult.copy(progress = (cult.progress + 14).coerceAtMost(120))
                msgAr = "تناولت «${item.nameAr}»: +$stabGain ثبات الدانتيان، -$impDrop شوائب و+١٤٪ تقدم."
                msgEn = "Consumed ${item.nameEn}: +$stabGain Dantian stability, -$impDrop impurities & +14% progress."
            }

            "pill_nascent_soul_dew" -> {
                val energyGain = (24 * mult).toInt().coerceAtLeast(15)
                val progGain = (16 * mult).toInt().coerceAtLeast(10)
                soul = soul.copy(
                    discovered = true,
                    rank = soul.rank.coerceAtLeast(1),
                    soulEnergy = (soul.soulEnergy + energyGain).coerceAtMost(soul.maxSoulEnergy.coerceAtLeast(30)),
                    progress = soul.progress + progGain
                )
                cult = cult.copy(comprehension = (cult.comprehension + 5).coerceIn(0, 100))
                msgAr = "تناولت «${item.nameAr}»: +$energyGain طاقة روح، +$progGain تقدم روحي، +٥ استيعاب."
                msgEn = "Consumed ${item.nameEn}: +$energyGain Soul Energy, +$progGain Soul Progress & +5 Comprehension."
            }

            "pill_sky_tribulation_ward" -> {
                val bonusAdd = (26 * mult).toInt().coerceIn(16, 40)
                pendingBonus = (pendingBonus + bonusAdd).coerceAtMost(45)
                stats = stats.copy(health = stats.health + 18).clamped()
                dantian = dantian.copy(stability = (dantian.stability + 12).coerceAtMost(100))
                msgAr = "تناولت «${item.nameAr}»: +$bonusAdd% للاختراق القادم، +١٨ صحة، +١٢ ثبات الدانتيان."
                msgEn = "Consumed ${item.nameEn}: +$bonusAdd% breakthrough bonus, +18 HP & +12 Dantian stability."
            }

            "pill_heavenly_detox" -> {
                val impDrop = (16 * mult).toInt().coerceAtLeast(10)
                stats = stats.copy(health = stats.health + 10).clamped()
                cult = cult.copy(
                    deviation = com.example.data.model.QiDeviationSeverity.NONE,
                    treatmentYearsLeft = 0
                )
                dantian = dantian.copy(
                    impurities = (dantian.impurities - impDrop).coerceAtLeast(0),
                    contamination = (dantian.contamination - 12).coerceAtLeast(0)
                )
                if (injuries.isNotEmpty()) injuries = injuries.drop(1)
                msgAr = "تناولت «${item.nameAr}»: طهّرت انحراف التشي وعالجت إصابة (-$impDrop شوائب، +١٠ صحة)."
                msgEn = "Consumed ${item.nameEn}: Cleared Qi Deviation, healed injury (-$impDrop impurities, +10 HP)."
            }

            else -> { // pill_qi & generic pills
                val qiGain = (18 * mult).toInt().coerceAtLeast(10)
                val progGain = (10 * mult).toInt().coerceAtLeast(5)
                val bonusAdd = (10 * mult).toInt().coerceIn(6, 18)
                pendingBonus = (pendingBonus + bonusAdd).coerceAtMost(35)
                cult = cult.copy(
                    qiCurrent = (cult.qiCurrent + qiGain).coerceAtMost(cult.qiPool),
                    progress = (cult.progress + progGain).coerceAtMost(120)
                )
                msgAr = "تناولت «${item.nameAr}»: +$qiGain تشي، +$progGain تقدم، و+$bonusAdd% للاختراق القادم."
                msgEn = "Consumed ${item.nameEn}: +$qiGain Qi, +$progGain progress, +$bonusAdd% breakthrough bonus."
            }
        }

        if (impureResidue > 0 && baseId !in listOf("pill_dantian_clarity", "pill_foundation_seal", "pill_heavenly_detox")) {
            dantian = dantian.copy(impurities = (dantian.impurities + impureResidue).coerceAtMost(100))
        }

        val updatedChar = character.copy(
            maxAge = maxAge,
            stats = stats,
            isAlive = stats.health > 0,
            cultivation = cult,
            inventory = inv,
            expansion = character.expansion.copy(
                dantian = dantian,
                meridianProfile = meridian,
                soul = soul,
                injuries = injuries,
                pendingBreakthroughPillBonus = pendingBonus
            )
        )
        return PillConsumeOutcome(updatedChar, true, msgAr, msgEn)
    }

    private fun deductInventoryItem(inv: MutableList<InventoryItem>, itemId: String, amount: Int) {
        var remaining = amount
        val it = inv.listIterator()
        while (it.hasNext() && remaining > 0) {
            val item = it.next()
            if (item.id == itemId) {
                if (item.quantity <= remaining) {
                    remaining -= item.quantity
                    it.remove()
                } else {
                    it.set(item.copy(quantity = item.quantity - remaining))
                    remaining = 0
                }
            }
        }
    }
}
