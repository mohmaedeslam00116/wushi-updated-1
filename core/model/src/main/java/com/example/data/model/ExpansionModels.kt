package com.example.data.model

import com.squareup.moshi.JsonClass

enum class ProgressionTier(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    FANI("Mortal (Fani)", "فاني (إنسان عادي)", "凡人"),
    JIANGHU("Jianghu Warrior", "جيانغهو (عالم المقاتلين)", "江湖"),
    CULTIVATOR("Cultivator World", "عالم المزارعين", "修仙界")
}

enum class CultivationZoneId(
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descEn: String,
    val descAr: String,
    val isAdvanced: Boolean = false
) {
    CHI_FOREST(
        1,
        "Chi Forest",
        "غابة التشي",
        "灵气林",
        "Early spiritual woodland for sensing ambient Qi and purifying the mortal body.",
        "غابة مبكرة لجمع الطاقة الحيوية وتنقية الجسد والتأقلم مع التشي."
    ),
    GHOST_VALLEY(
        2,
        "Ghost Valley",
        "وادي الأشباح",
        "幽冥谷",
        "Misty ravine testing spirit focus, herbs, and hidden remnants.",
        "وادٍ ضبابي يختبر ثبات الروح ويوفر أعشاباً وآثاراً مبكرة."
    ),
    FLAME_MOUNTAINS(
        3,
        "Flame Mountains",
        "جبال اللهب",
        "烈焰山",
        "Scorching volcanic ridges tempering meridians before Qi Condensation.",
        "سلاسل جبلية متوهجة لصقل المسارات قبل فتح تكثيف التشي."
    ),
    VOID_SEA(
        4,
        "Void Sea",
        "بحر الفراغ",
        "虚空海",
        "Advanced cultivator expanse filled with ancient legacies, abyssal perils, and high-tier foes.",
        "منطقة متقدمة في عالم المزارعين مليئة بالموروثات والأخطار والموارد النادرة.",
        isAdvanced = true
    )
}
@JsonClass(generateAdapter = true)
data class CultivationZoneProgress(
    val zoneId: CultivationZoneId,
    val explorationProgress: Int = 0,
    val energyGathered: Int = 0,
    val trialsCompleted: Int = 0,
    val unlocked: Boolean = false,
    val completed: Boolean = false
)

enum class ActionPointType(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    GREEN("Daily Action", "نقطة عمل", "日常点"),
    RED("Exploration", "نقطة استكشاف", "探索点"),
    BLUE("Social", "نقطة تفاعل", "社交点")
}
@JsonClass(generateAdapter = true)
data class ActionPointState(
    val currentDay: Int = 1,
    val greenRemaining: Int = 3,
    val redRemaining: Int = 1,
    val blueRemaining: Int = 1,
    val maxGreen: Int = 3,
    val maxRed: Int = 1,
    val maxBlue: Int = 1,
    val canSubstituteRedWithGreen: Boolean = false
)

enum class CharacterBackground(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val summaryEn: String,
    val summaryAr: String,
    val physiqueMod: Int,
    val smartsMod: Int,
    val charismaMod: Int,
    val silverMod: Long,
    val reputationMod: Int = 0,
    val primaryArcId: String,
    val secondaryArcId: String
) {
    ORPHAN(
        "Orphan", "اليتيم", "孤儿",
        "Street-hardened upbringing: low nutrition (-15 Health, -12 Smarts, -40 Silver), yet sharp social grit (+3 Charisma).",
        "نشأ بلا عائلة في الأزقة: تغذية ضعيفة (-١٥ صحة، -١٢ ذكاء، -٤٠ فضة) مع دهاء شارع (+٣ جاذبية).",
        physiqueMod = -15, smartsMod = -12, charismaMod = 3, silverMod = -40L, reputationMod = 0,
        primaryArcId = "ORPHAN_GANG", secondaryArcId = "ORPHAN_SWORD"
    ),
    PEASANT(
        "Poor Peasant", "ابن عائلة فلاحية فقيرة", "贫农之子",
        "Hardened by farm labor (+6 Health, +3 Smarts, +2 Charisma) with sparse silver (-35 Silver).",
        "حياة عمل شاق في الحقول (+٦ صحة، +٣ ذكاء، +٢ جاذبية) مع شحّ الفضة (-٣٥ فضة).",
        physiqueMod = 6, smartsMod = 3, charismaMod = 2, silverMod = -35L, reputationMod = 0,
        primaryArcId = "PEASANT_DEMON", secondaryArcId = "PEASANT_FALSE_MASTER"
    ),
    MIDDLE_CLASS(
        "Middle-Class Family", "ابن عائلة متوسطة", "小康之家",
        "Balanced upbringing (+10 Health, +8 Smarts, +4 Charisma, +20 Silver, +3 Rep) with steady schooling.",
        "تعليم وحياة مستقرة (+١٠ صحة، +٨ ذكاء، +٤ جاذبية، +٢٠ فضة، +٣ سمعة).",
        physiqueMod = 10, smartsMod = 8, charismaMod = 4, silverMod = 20L, reputationMod = 3,
        primaryArcId = "MIDDLE_REVENGE", secondaryArcId = "MIDDLE_BLOOD_CAVE"
    ),
    MARTIAL_FAMILY(
        "Martial Family", "ابن عائلة قتالية", "武道世家",
        "Early martial conditioning (+12 Health, +4 Smarts, +3 Charisma, +40 Silver, +6 Rep) under family expectations.",
        "أساس قتالي أولي (+١٢ صحة، +٤ ذكاء، +٣ جاذبية، +٤٠ فضة، +٦ سمعة) تحت ضغط اسم العائلة.",
        physiqueMod = 12, smartsMod = 4, charismaMod = 3, silverMod = 40L, reputationMod = 6,
        primaryArcId = "MARTIAL_HEIR", secondaryArcId = "MARTIAL_DEPARTURE"
    ),
    MERCHANT_FAMILY(
        "Merchant Family", "ابن عائلة تجارية", "商贾世家",
        "Skilled in ledgers and silver (-2 Health, +10 Smarts, +8 Charisma, +120 Silver, +4 Rep).",
        "خبرة بالتجارة والمساومة (-٢ صحة، +١٠ ذكاء، +٨ جاذبية، +١٢٠ فضة، +٤ سمعة).",
        physiqueMod = -2, smartsMod = 10, charismaMod = 8, silverMod = 120L, reputationMod = 4,
        primaryArcId = "MERCHANT_CARAVAN", secondaryArcId = "MERCHANT_DEBT"
    ),
    FALLEN_FAMILY(
        "Fallen Noble Family", "ابن عائلة ساقطة", "没落世家",
        "Carries an ancient name (+4 Health, +12 Smarts, +6 Charisma, +15 Silver, +5 Rep) and old pride.",
        "اسم عريق فقد نفوذه (+٤ صحة، +١٢ ذكاء، +٦ جاذبية، +١٥ فضة، +٥ سمعة) وإرث متصدع.",
        physiqueMod = 4, smartsMod = 12, charismaMod = 6, silverMod = 15L, reputationMod = 5,
        primaryArcId = "FALLEN_RESTORE", secondaryArcId = "FALLEN_ARCHIVE"
    ),
    NOBLE_SERVANT(
        "Great House Servant", "خادم في عائلة كبيرة", "大族家仆",
        "Sharp eye inside a grand estate (+5 Health, +7 Smarts, +4 Charisma, -10 Silver, -2 Rep).",
        "معرفة بخفايا القصر (+٥ صحة، +٧ ذكاء، +٤ جاذبية، -١٠ فضة، -٢ سمعة).",
        physiqueMod = 5, smartsMod = 7, charismaMod = 4, silverMod = -10L, reputationMod = -2,
        primaryArcId = "SERVANT_HEIR", secondaryArcId = "SERVANT_SEAL"
    ),
    SMALL_SCHOOL_STUDENT(
        "Small Martial School", "طالب في مدرسة قتالية صغيرة", "小武馆弟子",
        "Humble martial yard drills (+8 Health, +5 Smarts, +3 Charisma, +10 Silver, +4 Rep).",
        "تلميذ مدرسة قتالية صغيرة (+٨ صحة، +٥ ذكاء، +٣ جاذبية، +١٠ فضة، +٤ سمعة).",
        physiqueMod = 8, smartsMod = 5, charismaMod = 3, silverMod = 10L, reputationMod = 4,
        primaryArcId = "SMALL_SCHOOL_TOURNAMENT", secondaryArcId = "SMALL_SCHOOL_CLOSURE"
    ),
    HERBAL_FAMILY(
        "Herbal & Alchemy Family", "ابن عائلة أعشاب وكيمياء", "药草世家",
        "Knows mountain flora and preparation (+3 Health, +10 Smarts, +4 Charisma, +35 Silver, +3 Rep).",
        "معرفة أولية بالأعشاب والتجارة (+٣ صحة، +١٠ ذكاء، +٤ جاذبية، +٣٥ فضة، +٣ سمعة).",
        physiqueMod = 3, smartsMod = 10, charismaMod = 4, silverMod = 35L, reputationMod = 3,
        primaryArcId = "HERBAL_MOUNTAIN", secondaryArcId = "HERBAL_ACCUSATION"
    ),
    BORDER_VILLAGE(
        "Border Village", "ابن قرية حدودية", "边陲村落",
        "Hardened near wild frontiers (+11 Health, +5 Smarts, -1 Charisma, -20 Silver, +2 Rep).",
        "تحمل قسوة الحدود (+١١ صحة، +٥ ذكاء، -١ جاذبية، -٢٠ فضة، +٢ سمعة).",
        physiqueMod = 11, smartsMod = 5, charismaMod = -1, silverMod = -20L, reputationMod = 2,
        primaryArcId = "BORDER_BEASTS", secondaryArcId = "BORDER_TOWER"
    ),
    WANDERING_SWORDSMAN(
        "Wandering Blade Apprentice", "تلميذ المبارز المتجول", "游侠门徒",
        "Traveled roads learning blade spacing (+8 Health, +6 Smarts, +4 Charisma, +5 Silver, +3 Rep).",
        "رافق مبارزاً جوالاً وتعلم الأساس (+٨ صحة، +٦ ذكاء، +٤ جاذبية، +٥ فضة، +٣ سمعة).",
        physiqueMod = 8, smartsMod = 6, charismaMod = 4, silverMod = 5L, reputationMod = 3,
        primaryArcId = "WANDERING_SWORD", secondaryArcId = "WANDERING_SWORD_SECT"
    ),
    FAILED_ALCHEMY_HEIR(
        "Failed Alchemy Workshop", "وارث ورشة كيمياء فاشلة", "破落丹坊传人",
        "Inherited a cracked cauldron and debts (+2 Health, +10 Smarts, +3 Charisma, -15 Silver, +1 Rep).",
        "يرث ورشة مهجورة ووصفة ناقصة (+٢ صحة، +١٠ ذكاء، +٣ جاذبية، -١٥ فضة، +١ سمعة).",
        physiqueMod = 2, smartsMod = 10, charismaMod = 3, silverMod = -15L, reputationMod = 1,
        primaryArcId = "ALCHEMY_WORKSHOP", secondaryArcId = "ALCHEMY_RIVAL"
    )
}
data class BirthOmenSpec(
    val id: String,
    val emoji: String = "",
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val loreEn: String,
    val loreAr: String,
    val effectEn: String,
    val effectAr: String,
    val healthMod: Int = 0,
    val smartsMod: Int = 0,
    val charismaMod: Int = 0,
    val looksMod: Int = 0,
    val reputationMod: Int = 0,
    val karmaMod: Int = 0,
    val silverMod: Long = 0L,
    val comprehensionMod: Int = 0,
    val dantianPurityMod: Int = 0,
    val dantianImpuritiesMod: Int = 0,
    val dantianStabilityMod: Int = 0,
    val meridianStabilityMod: Int = 0,
    val spiritStonesMod: Long = 0L,
    val secretMark: String? = null
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun effectSummary(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> effectAr
        AppLanguage.ENGLISH, AppLanguage.CHINESE -> effectEn
    }

    fun lore(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> loreAr
        AppLanguage.ENGLISH, AppLanguage.CHINESE -> loreEn
    }
}

object BirthOmenCatalog {
    val all: List<BirthOmenSpec> = listOf(
        BirthOmenSpec(
            id = "omen_crane",
            emoji = "",
            nameEn = "White Crane",
            nameAr = "طائر الكركي الأبيض",
            nameZh = "白鹤临世",
            loreEn = "A snow-white crane circled the roof at dawn, signaling grace, clarity, and gentle vitality.",
            loreAr = "حلق كركي أبيض فوق السقف عند الفجر، بشارة وقار وصفاء وعمر طويل.",
            effectEn = "+5 Health, +6 Charisma, +6 Looks, +4 Comprehension, +4% Dantian Purity",
            effectAr = "+٥ صحة، +٦ جاذبية، +٦ مظهر، +٤ استيعاب، +٤٪ نقاء الدانتيان",
            healthMod = 5, charismaMod = 6, looksMod = 6, comprehensionMod = 4, dantianPurityMod = 4
        ),
        BirthOmenSpec(
            id = "omen_comet",
            emoji = "",
            nameEn = "Crimson Comet",
            nameAr = "المذنب القرمزي",
            nameZh = "赤星降世",
            loreEn = "A blazing streak split the night sky, forging fierce resilience and an early spirit spark.",
            loreAr = "شق مذنب متقد السماء ليلة ميلادك، مانحاً صلابة قتالية وشرارة روحية نادرة.",
            effectEn = "+8 Health, +4 Smarts, +6 Reputation, +1 Spirit Stone, +5% Meridian Control",
            effectAr = "+٨ صحة، +٤ ذكاء، +٦ سمعة، +١ حجر روحي، +٥٪ ثبات المسارات",
            healthMod = 8, smartsMod = 4, reputationMod = 6, spiritStonesMod = 1L, meridianStabilityMod = 5,
            secretMark = "OMEN_COMET_FIRE"
        ),
        BirthOmenSpec(
            id = "omen_lotus",
            emoji = "",
            nameEn = "Golden Lotus",
            nameAr = "اللوتس الذهبي",
            nameZh = "金莲呈祥",
            loreEn = "Winter frost melted around your cradle while faint fragrance purified your early channels.",
            loreAr = "ذاب الصقيع حول مهدك وفاح عطر نقي خفّف الشوائب ووسّع البصيرة.",
            effectEn = "+6 Smarts, +4 Charisma, +6 Comprehension, +8% Dantian Purity, -6% Impurities",
            effectAr = "+٦ ذكاء، +٤ جاذبية، +٦ استيعاب، +٨٪ نقاء الدانتيان، -٦٪ شوائب",
            smartsMod = 6, charismaMod = 4, comprehensionMod = 6, dantianPurityMod = 8, dantianImpuritiesMod = -6
        ),
        BirthOmenSpec(
            id = "omen_thunder",
            emoji = "",
            nameEn = "Purple Thunder",
            nameAr = "الرعد البنفسجي",
            nameZh = "紫雷惊天",
            loreEn = "Dry violet lightning cracked overhead, tempering meridian stability and razor focus.",
            loreAr = "ومض برق بنفسجي صامت وقت الولادة، فشدّ أعصابك ورفع ثبات المسارات.",
            effectEn = "+6 Health, +5 Smarts, +4 Reputation, +5 Comprehension, +8% Meridian Control",
            effectAr = "+٦ صحة، +٥ ذكاء، +٤ سمعة، +٥ استيعاب، +٨٪ ثبات المسارات",
            healthMod = 6, smartsMod = 5, reputationMod = 4, comprehensionMod = 5, meridianStabilityMod = 8,
            secretMark = "OMEN_THUNDER_PULSE"
        ),
        BirthOmenSpec(
            id = "omen_jade_mist",
            emoji = "",
            nameEn = "Azure Jade Mist",
            nameAr = "ضباب اليشم الأزرق",
            nameZh = "青岚玉雾",
            loreEn = "Jade mist drifted across the courtyard, bringing quiet wealth, sharp intellect, and calm spirit.",
            loreAr = "انساب ضباب يشمي في الفناء، فوهبك فطنة متوقدة وهدوء نفس وحسن طالع مالي.",
            effectEn = "+8 Smarts, +5 Charisma, +4 Looks, +60 Silver, +6% Dantian Stability",
            effectAr = "+٨ ذكاء، +٥ جاذبية، +٤ مظهر، +٦٠ فضة، +٦٪ ثبات الدانتيان",
            smartsMod = 8, charismaMod = 5, looksMod = 4, silverMod = 60L, dantianStabilityMod = 6
        ),
        BirthOmenSpec(
            id = "omen_phoenix_ash",
            emoji = "",
            nameEn = "Ember Phoenix",
            nameAr = "رماد العنقاء المتقد",
            nameZh = "涅槃余烬",
            loreEn = "Cold hearth embers flared golden at your first cry, imbuing deep recovery and karmic grace.",
            loreAr = "توهج جمر الموقد الخافت بلون ذهبي عند صرختك الأولى، علامة تجدد وحيوية فائقة.",
            effectEn = "+10 Health, +5 Comprehension, +5 Karma, +1 Spirit Stone, +6% Meridian Control",
            effectAr = "+١٠ صحة، +٥ استيعاب، +٥ كارما، +١ حجر روحي، +٦٪ ثبات المسارات",
            healthMod = 10, comprehensionMod = 5, karmaMod = 5, spiritStonesMod = 1L, meridianStabilityMod = 6,
            secretMark = "OMEN_PHOENIX_SPARK"
        )
    )

    val byId: Map<String, BirthOmenSpec> = all.associateBy { it.id }

    fun findOrDefault(id: String?): BirthOmenSpec = id?.let { byId[it] } ?: all.first()
}

enum class SpiritualRootType(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    NONE("No Spiritual Root", "بلا جذر روحي", "无灵根"),
    FIRE("Fire Root", "جذر النار", "火灵根"),
    WATER("Water Root", "جذر الماء", "水灵根"),
    WOOD("Wood Root", "جذر الخشب", "木灵根"),
    METAL("Metal Root", "جذر المعدن", "金灵根"),
    EARTH("Earth Root", "جذر الأرض", "土灵根"),
    DUAL_FIRE_WATER("Dual Fire-Water Root", "جذر مزدوج (نار/ماء)", "水火双灵根"),
    PURE_HEAVENLY("Pure Heavenly Root", "جذر نقي متناغم", "天灵根")
}
@JsonClass(generateAdapter = true)
data class DantianState(
    val rootType: SpiritualRootType = SpiritualRootType.NONE,
    val rootGrowthProgress: Int = 0, // 0..100 fibers reaching center
    val purity: Int = 50,
    val impurities: Int = 35,
    val stability: Int = 85,
    val capacity: Int = 60,
    val contamination: Int = 0,
    val qiCondensationUnlocked: Boolean = false,
    val dantianOpened: Boolean = false,
    val instabilityReasons: List<String> = emptyList()
)

enum class ManualRarity(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val powerMultiplier: Double
) {
    COMMON("Common", "عادي", "凡品", 1.0),
    GOOD("Good", "جيد", "良品", 1.12),
    RARE("Rare", "نادر", "稀世", 1.25),
    PROFOUND("Profound", "عميق", "玄阶", 1.40),
    EARTH("Earth", "أرضي", "地阶", 1.60),
    HEAVEN("Heaven", "سماوي", "天阶", 1.85),
    IMMORTAL("Immortal", "خالد", "仙阶", 2.15)
}

enum class ManualSubTier(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    LOW("Low", "منخفض", "下品"),
    MID("Mid", "متوسط", "中品"),
    HIGH("High", "مرتفع", "上品"),
    PEAK("Peak", "قمة", "极品")
}
@JsonClass(generateAdapter = true)
data class ManualFragmentProgress(
    val manualId: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val rarity: ManualRarity = ManualRarity.COMMON,
    val subTier: ManualSubTier = ManualSubTier.LOW,
    val collectedParts: Set<Int> = emptySet(),
    val totalParts: Int = 4,
    val compatibleRoots: List<SpiritualRootType> = emptyList(),
    val isDemonic: Boolean = false,
    val linkedTechniqueId: String? = null,
    val isCompleted: Boolean = false
)

enum class SoulRealm(
    val rank: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descAr: String,
    val descEn: String,
    val baseReincarnationChance: Double
) {
    UNDISCOVERED(0, "Dormant Soul", "غير مكتشفة", "未醒魂", "لم يكتشف اللاعب زراعة الروح بعد.", "Soul cultivation not yet discovered.", 0.0),
    SOUL_AWAKENING(1, "Soul Awakening", "إيقاظ الروح", "醒魂境", "بداية إدراك الروح ومقاومة بسيطة للهجمات الروحية الضعيفة.", "First awareness of the soul and minor resistance to weak soul attacks.", 0.0),
    SOUL_TEMPERING(2, "Soul Tempering", "صقل الروح", "炼魂境", "تماسك الروح وارتفاع مقاومة التشويش والأوهام البسيطة.", "Soul cohesion improves resistance to illusions and confusion.", 0.0),
    SOUL_STABILIZATION(3, "Soul Stabilization", "تثبيت الروح", "固魂境", "تثبيت الوعي تحت الضغط الروحي ومقاومة إرباك الإدراك.", "Stabilizes consciousness against mental pressure.", 0.0),
    SOUL_BASTION(4, "Soul Bastion", "حصن الروح", "魂堡境", "اكتمال الدفاع الروحي الأولي ضد الهجمات المباشرة على الروح.", "Completes foundational spiritual defense against direct soul strikes.", 0.0),
    REINCARNATION_ECHO(5, "Reincarnation Echo", "صدى التناسخ", "轮回初响", "يفتح أول احتمال للتناسخ بعد الموت (فرصة أساسية 5%).", "Unlocks initial chance of reincarnation after death (5% base).", 0.05),
    THREAD_OF_RETURN(6, "Thread of Return", "خيط العودة", "归魂一线", "يحسّن فرصة التناسخ (10%) ويحفظ قدراً أكبر من الذكريات.", "Improves reincarnation odds (10%) and retains stronger impressions.", 0.10),
    REINCARNATION_SEED(7, "Reincarnation Seed", "بذرة التناسخ", "转生魂种", "يكتمل مسار التناسخ العام (18% أساسية) مع حفظ ذكريات أوسع.", "Completes general reincarnation path (18% base) with broader memories.", 0.18),
    BODY_DEPARTURE(8, "Body Departure", "مغادرة الجسد", "离躯境", "يسمح للروح بدخول جسد ميت صالح بدل البدء من الصفر.", "Allows entering a suitable deceased vessel instead of starting from infancy.", 0.28),
    VESSEL_BINDING(9, "Vessel Binding", "ربط الروح بالوعاء", "缚器合魂", "يحسن اندماج الروح بالجسد الميت ويقلل التنافر.", "Improves soul-vessel integration and reduces rejection.", 0.36),
    VESSEL_REVIVAL(10, "Vessel Revival", "إحياء الوعاء", "枯木逢春", "يعيد تشغيل وظائف الجسد الميت تدريجياً ضمن حدوده الأصلية.", "Gradually restarts a dead vessel's functions within original limits.", 0.45),
    SECOND_BIRTH(11, "Second Rebirth", "الولادة الثانية", "二度新生", "ثبات عالٍ للاندماج مع جسد ميت واحتفاظ كبير بالذكريات.", "High vessel stability with broad memory retention.", 0.55),
    SOUL_SOVEREIGNTY(12, "Soul Sovereignty", "سيادة الروح", "魂尊主宰", "يسمح بمحاولة التلبّس بجسد حي أضعف أو مساوٍ لقوتك وقت دخول الدورة.", "Unlocks attempting possession of a living host weaker/equal to your entry power.", 0.65);

    companion object {
        fun fromRank(rank: Int): SoulRealm = entries.find { it.rank == rank } ?: UNDISCOVERED
    }
}
@JsonClass(generateAdapter = true)
data class SoulFragment(
    val id: String,
    val tier: String, // SHARD, SPLIT, DISTRIBUTED
    val purposeEn: String,
    val purposeAr: String,
    val createdDay: Int,
    val distanceLimit: Int,
    val energyDrainPerDay: Int
)
@JsonClass(generateAdapter = true)
data class SoulState(
    val discovered: Boolean = false,
    val rank: Int = 0, // 0..12
    val progress: Int = 0,
    val soulEnergy: Int = 0,
    val maxSoulEnergy: Int = 30,
    val integrity: Int = 100,
    val soulDefense: Int = 0,
    val unlockedArts: Set<String> = emptySet(),
    val activeFragments: List<SoulFragment> = emptyList(),
    val memoryArchive: List<String> = emptyList(),
    val domainSpecialty: String? = null, // SWORD, ILLUSION, SUPPRESSION, MEMORY
    val sealedTargets: List<String> = emptyList(),
    val reincarnationCount: Int = 0,
    val playerPowerAtReincarnationEntry: Int? = null,
    val reincarnationTechniqueLearned: Boolean = false,
    val activeVesselOriginInfo: String? = null
) {
    val soulRealm: SoulRealm get() = SoulRealm.fromRank(rank)
}
@JsonClass(generateAdapter = true)
data class FactionReputation(
    val local: Int = 0,
    val jianghu: Int = 0,
    val righteousSects: Int = 0,
    val demonicSects: Int = 0,
    val merchantsFamilies: Int = 0,
    val hiddenSecret: Int = 0
)
@JsonClass(generateAdapter = true)
data class EarnedTitle(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val reasonEn: String,
    val reasonAr: String,
    val earnedAge: Int
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh
    }
}
@JsonClass(generateAdapter = true)
data class LongTermInjury(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val severity: Int = 1, // 1..3
    val remainingDays: Int = 5,
    val accuracyPenalty: Int = 0,
    val trainingEfficiencyPenalty: Int = 0,
    val qiFlowPenalty: Int = 0,
    val soulResistancePenalty: Int = 0,
    val treatmentCost: Long = 60L,
    val isPermanent: Boolean = false,
    val canWorsen: Boolean = true,
    val ignoredDays: Int = 0
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}

enum class DynamicPersonalityTrait(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    CAUTIOUS("Cautious", "حذر", "谨慎"),
    RECKLESS("Reckless", "متهور", "鲁莽"),
    PATIENT("Patient", "صبور", "沉稳"),
    AMBITIOUS("Ambitious", "طموح", "进取"),
    SUSPICIOUS("Suspicious", "شكاك", "多疑"),
    MERCIFUL("Merciful", "رحيم", "仁慈"),
    OPPORTUNISTIC("Opportunistic", "انتهازي", "投机"),
    LOYAL("Loyal", "وفيّ", "忠义"),
    RECLUSE("Recluse", "منعزل", "孤僻"),
    CURIOUS("Curious", "فضولي", "好奇")
}
@JsonClass(generateAdapter = true)
data class DiscipleInfo(
    val id: String,
    val name: String,
    val talent: Int,
    val temperamentAr: String,
    val temperamentEn: String,
    val goalAr: String,
    val goalEn: String,
    val loyalty: Int = 55,
    val masteryProgress: Int = 10,
    val preferredCategory: String = "EXTERNAL",
    val secretNoteAr: String = ""
)

enum class StoryArcStatus {
    LOCKED,
    ACTIVE,
    COMPLETED
}
@JsonClass(generateAdapter = true)
data class StoryEffects(
    val healthDelta: Int = 0,
    val qiDelta: Int = 0,
    val smartsDelta: Int = 0,
    val charismaDelta: Int = 0,
    val silverDelta: Long = 0L,
    val spiritStonesDelta: Long = 0L,
    val comprehensionDelta: Int = 0,
    val cultivationProgressDelta: Int = 0,
    val dantianPurityDelta: Int = 0,
    val dantianImpuritiesDelta: Int = 0,
    val dantianStabilityDelta: Int = 0,
    val soulProgressDelta: Int = 0,
    val soulEnergyDelta: Int = 0,
    val localRepDelta: Int = 0,
    val jianghuRepDelta: Int = 0,
    val righteousRepDelta: Int = 0,
    val demonicRepDelta: Int = 0,
    val merchantRepDelta: Int = 0,
    val hiddenRepDelta: Int = 0,
    val karmaDelta: Int = 0,
    val bloodlineIndexDelta: Int = 0,
    val addFlags: List<String> = emptyList(),
    val removeFlags: List<String> = emptyList(),
    val addFragmentManualId: String? = null,
    val addFragmentPart: Int? = null,
    val addNoteAr: String? = null,
    val addNoteEn: String? = null,
    val addTitleId: String? = null,
    val addTitleAr: String? = null,
    val addTitleEn: String? = null,
    val addInjuryId: String? = null,
    val addAllyName: String? = null,
    val addEnemyName: String? = null,
    val addDebtName: String? = null,
    val personalityShift: Map<String, Int> = emptyMap(),
    val worldMemoryTag: String? = null,
    val unlockSoulCultivation: Boolean = false,
    val unlockJianghuTier: Boolean = false,
    val unlockCultivatorTier: Boolean = false,
    val zoneProgressId: String? = null,
    val zoneProgressDelta: Int = 0,
    val triggerCombatEncounterId: String? = null,
    // New 5-system additive story effects (default-safe for existing arcs)
    val awakenRootCategory: String? = null,
    val awakenRootElement: String? = null,
    val grantSpecialRootId: String? = null,
    val advanceMeridianTo: String? = null,
    val grantPhysiqueId: String? = null,
    val markSubmissionChain: Boolean = false,
    val grantResourceId: String? = null,
    val grantResourceId2: String? = null,
    val consumeResourceId: String? = null,
    val unlockTechniqueId: String? = null,
    val addSecretMark: String? = null
)
@JsonClass(generateAdapter = true)
data class StoryChoice(
    val id: String,
    val textEn: String,
    val textAr: String,
    val textZh: String = "",
    val requiredAp: ActionPointType? = null,
    val apCost: Int = 1,
    val minSmarts: Int? = null,
    val minQi: Int? = null,
    val minSilver: Long? = null,
    val requiredFlag: String? = null,
    val minHealth: Int? = null,
    val minComprehension: Int? = null,
    val requiredTalentId: String? = null,
    val requiredRootElements: List<String> = emptyList(),
    val requiredMeridianStage: String? = null,
    val requiredPhysiqueId: String? = null,
    val requiredFateStar: String? = null,
    val requiredResourceId: String? = null,
    val minRelationMeter: Int? = null,
    val minReputation: Int? = null,
    val nextNodeId: String? = null,
    val outcomeSummaryEn: String = "",
    val outcomeSummaryAr: String = "",
    val effects: StoryEffects = StoryEffects()
) {
    fun text(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> textAr
        AppLanguage.ENGLISH -> textEn
        AppLanguage.CHINESE -> textZh.ifBlank { textEn }
    }

    fun outcomeSummary(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> outcomeSummaryAr
        AppLanguage.ENGLISH -> outcomeSummaryEn
        AppLanguage.CHINESE -> outcomeSummaryEn
    }
}
@JsonClass(generateAdapter = true)
data class StoryNode(
    val id: String,
    val arcId: String,
    val nodeNumber: Int,
    val totalNodes: Int,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String = "",
    val textEn: String,
    val textAr: String,
    val textZh: String = "",
    val requiredFlag: String? = null,
    val forbiddenFlag: String? = null,
    val requiredAp: ActionPointType? = null,
    val expiresAfterDays: Int? = null,
    val presentCharacters: List<String> = emptyList(),
    val recordInStoryLog: Boolean = true,
    val canBeMissed: Boolean = false,
    val isFinalNode: Boolean = false,
    val choices: List<StoryChoice> = emptyList()
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh.ifBlank { titleEn }
    }

    fun text(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> textAr
        AppLanguage.ENGLISH -> textEn
        AppLanguage.CHINESE -> textZh.ifBlank { textEn }
    }
}
@JsonClass(generateAdapter = true)
data class StoryArcDefinition(
    val arcId: String,
    val backgroundId: String? = null,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String = "",
    val totalNodes: Int,
    val unlockHintEn: String,
    val unlockHintAr: String,
    val nodes: List<StoryNode>
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh.ifBlank { titleEn }
    }

    fun unlockHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> unlockHintAr
        AppLanguage.ENGLISH -> unlockHintEn
        AppLanguage.CHINESE -> unlockHintEn
    }
}
@JsonClass(generateAdapter = true)
data class StoryArcProgress(
    val arcId: String,
    val status: StoryArcStatus = StoryArcStatus.LOCKED,
    val currentNodeId: String? = null,
    val currentNodeNumber: Int = 0,
    val lastEventSummaryAr: String = "",
    val lastEventSummaryEn: String = "",
    val completedNodeIds: List<String> = emptyList(),
    val missedNodeIds: List<String> = emptyList(),
    val decisionsMade: List<String> = emptyList(),
    val alliesGained: List<String> = emptyList(),
    val enemiesGained: List<String> = emptyList(),
    val debtsOwed: List<String> = emptyList(),
    val outcomes: List<String> = emptyList(),
    val endingSummaryAr: String = "",
    val endingSummaryEn: String = "",
    val openedDay: Int = 1
)
@JsonClass(generateAdapter = true)
data class AutonomousRival(
    val id: String,
    val name: String,
    val age: Int,
    val backgroundLabelAr: String,
    val backgroundLabelEn: String,
    val archetype: String, // TALENTED_RASH, PATIENT_OPPORTUNIST, NOBLE_RESOURCEFUL, DEMONIC_RISKY, RIGHTEOUS_DISCIPLINED
    val realmOrder: Int = 1,
    val talent: Int = 65,
    val silver: Long = 150L,
    val goalAr: String,
    val goalEn: String,
    val weaknessAr: String,
    val weaknessEn: String,
    val powerScore: Int = 35,
    val injuredDays: Int = 0,
    val techniquesCount: Int = 1,
    val relationWithPlayer: Int = 0,
    val isAllyNow: Boolean = false,
    val recentActions: List<String> = emptyList(),
    val grudgeLevel: Int = 0,
    val allianceTier: Int = 0,
    val lastEncounterOutcomeAr: String = "",
    val lastEncounterOutcomeEn: String = ""
)

enum class TournamentType(
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descEn: String,
    val descAr: String,
    val rounds: Int,
    val entryCostSilver: Long,
    val minAge: Int,
    val minRep: Int,
    val minRealmOrder: Int,
    val terrain: TerrainType,
    val rewardSilverBase: Long,
    val rewardStonesBase: Long,
    val rewardRepBase: Int
) {
    YOUTH_ARENA(
        titleEn = "Young Heroes Gathering",
        titleAr = "مبارزة الشباب الصاعدين",
        titleZh = "少年英杰擂",
        descEn = "Regional youth sparring brackets testing agility, discipline, and early martial fame.",
        descAr = "تصفيات شباب الجيانغهو لاختبار الخفة والأساس القتالي وبناء السمعة الأولى.",
        rounds = 3,
        entryCostSilver = 35L,
        minAge = 12,
        minRep = 0,
        minRealmOrder = 1,
        terrain = TerrainType.CITY,
        rewardSilverBase = 140L,
        rewardStonesBase = 1L,
        rewardRepBase = 18
    ),
    SECT_ASSEMBLY(
        titleEn = "Nine Sects Grand Assembly",
        titleAr = "تجمع الطوائف الكبرى",
        titleZh = "九宗会武",
        descEn = "Formal martial summit between major sects featuring seasoned prodigies and strict honor.",
        descAr = "ملتقى قتالي رفيع بين الطوائف أمام الشيوخ، يجمع الموهوبين والسمعة الصاعدة.",
        rounds = 4,
        entryCostSilver = 90L,
        minAge = 16,
        minRep = 20,
        minRealmOrder = 2,
        terrain = TerrainType.MOUNTAIN,
        rewardSilverBase = 320L,
        rewardStonesBase = 4L,
        rewardRepBase = 38
    ),
    BLOOD_ARENA(
        titleEn = "Shadow Blood Arena",
        titleAr = "حلبة الدم السرية",
        titleZh = "暗渊血斗场",
        descEn = "No-holds-barred underground gauntlet for outlaws and desperate blades—brutal wounds, rich spoils.",
        descAr = "حلبة سفلية لا تعرف الرحمة للخارجين عن القانون؛ مخاطر عالية وغنائم وموارد سوداء دسمة.",
        rounds = 4,
        entryCostSilver = 120L,
        minAge = 16,
        minRep = -999,
        minRealmOrder = 2,
        terrain = TerrainType.DESERT,
        rewardSilverBase = 480L,
        rewardStonesBase = 5L,
        rewardRepBase = 25
    ),
    IMMORTAL_DAO_PEAK(
        titleEn = "Immortal Dao Peak Duel",
        titleAr = "مؤتمر قمة الداو الخالد",
        titleZh = "仙道问鼎台",
        descEn = "High-realm spiritual summit above the clouds where spirit roots, arrays, and sword intent clash.",
        descAr = "قمة الخالدين فوق السحاب؛ تتصادم فيها الجذور الروحية والهالة وتُمنح أحجار روحية نادرة.",
        rounds = 5,
        entryCostSilver = 200L,
        minAge = 18,
        minRep = 45,
        minRealmOrder = 3,
        terrain = TerrainType.MOUNTAIN,
        rewardSilverBase = 700L,
        rewardStonesBase = 10L,
        rewardRepBase = 65
    );

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descAr
        AppLanguage.ENGLISH, AppLanguage.CHINESE -> descEn
    }
}
@JsonClass(generateAdapter = true)
data class ActiveTournament(
    val id: String,
    val type: TournamentType,
    val regionNameAr: String,
    val regionNameEn: String,
    val remainingDays: Int = 4,
    val minRealmOrder: Int = 1,
    val rivalContenderIds: List<String> = emptyList(),
    val championName: String? = null,
    val enteredByPlayer: Boolean = false
)
@JsonClass(generateAdapter = true)
data class BlackMarketOffer(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String,
    val priceSilver: Long,
    val priceStones: Long = 0L,
    val rewardResourceId: String? = null,
    val rewardFragmentManualId: String? = null,
    val rewardFragmentPart: Int? = null,
    val rewardPillNameEn: String? = null,
    val rewardPillNameAr: String? = null,
    val rewardSpiritStones: Long = 0L,
    val purityDelta: Int = 0,
    val qiDelta: Int = 0,
    val remainingDays: Int = 4,
    val purchased: Boolean = false
)
@JsonClass(generateAdapter = true)
data class UnderworldContract(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val targetDescEn: String,
    val targetDescAr: String,
    val riskLevel: Int = 2,
    val rewardSilver: Long = 180L,
    val rewardStones: Long = 1L,
    val bountyAdded: Long = 90L,
    val karmaPenalty: Int = 12,
    val remainingDays: Int = 4,
    val completed: Boolean = false
)
@JsonClass(generateAdapter = true)
data class TimedOpportunity(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val zoneId: CultivationZoneId = CultivationZoneId.CHI_FOREST,
    val remainingDays: Int = 3,
    val requiredAp: ActionPointType = ActionPointType.RED,
    val rewardSummaryAr: String,
    val rewardSummaryEn: String,
    val isClaimed: Boolean = false,
    val isMissed: Boolean = false,
    val claimedByRivalName: String? = null
)
@JsonClass(generateAdapter = true)
data class SecretRealmState(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val isOpen: Boolean = false,
    val openDaysRemaining: Int = 0,
    val dangerLevel: Int = 3,
    val maxParticipants: Int = 6,
    val legacyHintAr: String,
    val legacyHintEn: String,
    val rivalContenders: List<String> = emptyList(),
    val enteredByPlayer: Boolean = false,
    val closedOutcomeAr: String? = null
)
@JsonClass(generateAdapter = true)
data class DynamicSectState(
    val sectId: String,
    val memberCount: Int = 120,
    val resources: Int = 500,
    val influence: Int = 60,
    val security: Int = 70,
    val activeCrisisAr: String? = null,
    val activeCrisisEn: String? = null,
    val crisisDaysLeft: Int = 0,
    val isSplit: Boolean = false,
    val hasFallen: Boolean = false
)
@JsonClass(generateAdapter = true)
data class WorldMemoryRecord(
    val id: String,
    val heroName: String,
    val generation: Int,
    val summaryAr: String,
    val summaryEn: String,
    val category: String, // SAVED_PERSON, RIVAL_DEFEATED, SECT_AIDED, BROKEN_PROMISE, MONUMENT
    val ageRecorded: Int
)

enum class PillQuality(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val potencyMult: Double
) {
    IMPURE("Impure", "مشوب", "废丹", 0.70),
    NORMAL("Standard", "عادي", "凡品", 1.0),
    PURE("Pure", "نقي", "上品", 1.30),
    PERFECT("Cloud-Veined", "مثالي", "丹纹绝品", 1.65)
}

enum class AuctionCategory(
    val labelEn: String,
    val labelAr: String
) {
    MANUAL_FRAGMENT("Manual Fragment", "شظية مخطوطة"),
    RARE_HERB("Rare Reagent", "مورد نادر"),
    ARTIFACT("Tempered Artifact", "سلاح مصقول"),
    ELIXIR("Spirit Elixir", "إكسير روحي")
}
@JsonClass(generateAdapter = true)
data class AuctionLot(
    val id: String,
    val category: AuctionCategory,
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String,
    val startingBidSilver: Long,
    val currentBidSilver: Long,
    val highestBidderName: String? = null,
    val isPlayerWinning: Boolean = false,
    val buyoutSilver: Long,
    val rewardResourceId: String? = null,
    val rewardFragmentManualId: String? = null,
    val rewardPillId: String? = null,
    val rewardWeaponNameEn: String? = null,
    val rewardWeaponNameAr: String? = null,
    val rewardWeaponQuality: EquipmentQuality? = null,
    val rewardWeaponElement: RootElement? = null,
    val remainingDays: Int = 3,
    val settled: Boolean = false
)
@JsonClass(generateAdapter = true)
data class WorldSimulationState(
    val rivals: List<AutonomousRival> = emptyList(),
    val opportunities: List<TimedOpportunity> = emptyList(),
    val secretRealms: List<SecretRealmState> = emptyList(),
    val dynamicSects: List<DynamicSectState> = emptyList(),
    val worldMemories: List<WorldMemoryRecord> = emptyList(),
    val lastDaySummaryAr: List<String> = emptyList(),
    val lastDaySummaryEn: List<String> = emptyList(),
    val activeTournaments: List<ActiveTournament> = emptyList(),
    val blackMarketOffers: List<BlackMarketOffer> = emptyList(),
    val underworldContracts: List<UnderworldContract> = emptyList(),
    val tournamentChampionshipsWon: Int = 0,
    val lastTournamentAge: Int = -1,
    val auctionLots: List<AuctionLot> = emptyList(),
    val lastAuctionRefreshDay: Int = 0
)

enum class BodyTemperingRealm(
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val powerPerRealm: Int,
    val healthCostMult: Double,
    val silverCostBase: Long
) {
    UNTEMPERED(0, "Mortal Frame", "جسد غير مصقول", "凡胎未炼", 0, 1.0, 20L),
    IRON_SKIN(1, "Iron Skin", "جلد الحديد", "铁皮境", 18, 1.0, 40L),
    COPPER_MUSCLE(2, "Copper Tendon", "أوتار النحاس", "铜筋境", 38, 1.05, 65L),
    SILVER_BONE(3, "Silver Bone", "عظم الفضة", "银骨境", 62, 1.10, 95L),
    JADE_MARROW(4, "Jade Marrow", "نخاع اليشم", "玉髓境", 92, 1.15, 135L),
    CRIMSON_BLOOD(5, "Crimson Blood", "دم قرمزي طاهر", "换血境", 128, 1.20, 190L),
    STONE_VISCERA(6, "Diamond Viscera", "أحشاء الماس", "金脏境", 170, 1.25, 260L),
    THUNDER_VEIN(7, "Thunder Meridian", "عروق الرعد", "雷脉境", 220, 1.30, 350L),
    GOLDEN_BODY(8, "Golden Arhat Body", "جسد الأرهات الذهبي", "金身境", 280, 1.38, 460L),
    GLAZED_VESSEL(9, "Glazed Spirit Vessel", "الوعاء البلوري", "琉璃宝体", 355, 1.45, 600L),
    TITAN_BONE(10, "Ancient Titan Frame", "هيكل العملاق القديم", "神象镇狱体", 445, 1.52, 780L),
    NIRVANA_FLESH(11, "Nirvana Rebirth Flesh", "لحم النيرفانا المتجدد", "涅槃重塑体", 550, 1.60, 1000L),
    IMMORTAL_DAO_BODY(12, "Undying Dao Vessel", "جسد الداو الخالد", "不朽道躯", 680, 1.70, 1300L);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }

    companion object {
        fun fromOrder(order: Int): BodyTemperingRealm =
            entries.firstOrNull { it.order == order.coerceIn(0, 12) } ?: UNTEMPERED
    }
}
data class BodyGateSpec(
    val index: Int,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val baseSuccessChance: Double,
    val healthCost: Int,
    val silverCost: Long,
    val powerBonus: Int,
    val minBodyRealm: Int,
    val descEn: String,
    val descAr: String
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}

object BodyGateCatalog {
    val gates: List<BodyGateSpec> = listOf(
        BodyGateSpec(1, "Gate of Breath", "بوابة النَّفَس الأولى", "生息门", 0.24, 14, 60L, 45, 1, "Unlocks diaphragmatic qi pressure.", "تفتح ضغط التشي في الحجاب الحاجز وتثبت القاعدة البدنية."),
        BodyGateSpec(2, "Gate of Sinew", "بوابة الأوتار", "筋骨门", 0.22, 16, 90L, 55, 2, "Tightens tendon snap like drawn bowstrings.", "تشد الأوتار كالأوتار المشدودة وتزيد انفجار الضربة."),
        BodyGateSpec(3, "Gate of Marrow", "بوابة النخاع", "洗髓门", 0.20, 18, 130L, 70, 3, "Purges impurities from bone marrow.", "تطهر النخاع العظمي من الشوائب وتضاعف التحمل."),
        BodyGateSpec(4, "Gate of Iron Palm", "بوابة الكف الصلب", "铁掌门", 0.18, 20, 180L, 85, 4, "Hardens limb meridians under impact.", "تقسّي مسارات الأطراف أمام الصدمات المباشرة."),
        BodyGateSpec(5, "Gate of Crimson Heart", "بوابة القلب القرمزي", "赤心门", 0.16, 22, 240L, 105, 5, "Pumps heated blood essence rapidly.", "تضخ جوهر الدم المتقد بسرعة عبر الجسد."),
        BodyGateSpec(6, "Gate of Earth Anchor", "بوابة مرساة الأرض", "镇岳门", 0.15, 24, 320L, 125, 6, "Roots stance like a sacred peak.", "تثبت الوقفة كالجبل الراسخ ضد العواصف."),
        BodyGateSpec(7, "Gate of Thunder Spine", "بوابة العمود الرعدي", "雷脊门", 0.14, 26, 420L, 150, 7, "Conducts shockwaves along the vertebrae.", "تنقل الصدمات الصاعقة عبر الفقرات للاندفاع."),
        BodyGateSpec(8, "Gate of Golden Cauldron", "بوابة المرجل الذهبي", "金鼎门", 0.13, 28, 540L, 180, 8, "Condenses physical vitality inside the core.", "تكثف الحيوية البدنية كمرجل مصهور لا ينضب."),
        BodyGateSpec(9, "Gate of Hundred Vessels", "بوابة المئة وعاء", "百脉门", 0.12, 30, 680L, 215, 9, "Harmonizes capillary qi channels.", "تفتح القنوات الدقيقة لتدفق التشي الجسدي الكامل."),
        BodyGateSpec(10, "Gate of Dragon Scales", "بوابة حراشف التنين", "龙鳞门", 0.11, 32, 850L, 255, 10, "Coats skin resilience against blades.", "تمنح البشرة صلابة تحاكي حراشف التنين."),
        BodyGateSpec(11, "Gate of Nirvana Core", "بوابة جوهر النيرفانا", "涅槃门", 0.10, 35, 1050L, 300, 11, "Ignites cellular rebirth after fierce strain.", "تشعل تجدد الخلايا بعد أقسى أنواع الإجهاد."),
        BodyGateSpec(12, "Gate of Heaven Shackle", "بوابة قيد السماء الثانية عشرة", "破天门", 0.09, 38, 1350L, 360, 12, "Shatters the final mortal shackle of the flesh.", "تحطم القيد الفاني الأخير عن الجسد البشري.")
    )
}

enum class BodyTemperingMethod(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descEn: String,
    val descAr: String,
    val baseSilverCost: Long,
    val baseHealthCost: Int,
    val progressGain: Int
) {
    HERBAL_SOAK(
        "herbal_soak",
        "Medicinal Cauldron Soak",
        "غمر المرجل العشبي",
        "药浴锻体",
        "Balanced tempering in boiling spirit herbs; moderate strain and steady progress.",
        "صقل متوازن في مرجل أعشاب مغلية؛ يستهلك صحة معتدلة ويمنح تقدماً مستقراً.",
        45L, 12, 34
    ),
    IRON_BEATING(
        "iron_beating",
        "Heavy Iron Tempering",
        "تطريق الحديد الثقيل",
        "玄铁锤炼",
        "Endure rhythmic strikes with black iron mallets; harsh on health, strong progress.",
        "تحمل ضربات المطارق الحديدية السوداء؛ استهلاك صحة أعلى مقابل تقدم قوي.",
        75L, 18, 48
    ),
    MARROW_FIRE(
        "marrow_fire",
        "Earth-Fire Marrow Quench",
        "شيّ النخاع بنار الأرض",
        "地火淬髓",
        "Channel subterranean flame through bone marrow; painful drain with intense forging.",
        "تمرير نار الأعماق عبر النخاع العظمي؛ يستهلك قدراً كبيراً من الصحة لنتائج مضاعفة.",
        130L, 25, 68
    ),
    HEAVENLY_LIGHTNING_BATH(
        "lightning_bath",
        "Thunder Tribulation Tempering",
        "صقل صاعقة المحنة",
        "天雷锻骨",
        "Draw storm arcs across all meridians; extreme health cost for peak physical evolution.",
        "استدعاء شرارات الصواعق عبر الجسد؛ أقصى استهلاك للصحة مقابل قفزة صقل كبرى.",
        210L, 32, 95
    );

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}
@JsonClass(generateAdapter = true)
data class BodyTemperingState(
    val realmOrder: Int = 0,
    val progress: Int = 0,
    val openedGates: List<Int> = emptyList(),
    val gateFailStreaks: Map<Int, Int> = emptyMap(),
    val totalTemperSessions: Int = 0
)
@JsonClass(generateAdapter = true)
data class CultivationManualInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val rarity: TalentRarity = TalentRarity.MORTAL,
    val isSecret: Boolean = false,
    val primaryElement: String = "UNIVERSAL",
    val minRealmOrder: Int = 1,
    val minComprehension: Int = 10,
    val breakthroughBonus: Double = 0.04,
    val qiSpeedBonus: Double = 0.10,
    val purityBonus: Int = 1,
    val powerContribution: Int = 15,
    val silverCost: Long = 60L,
    val descEn: String = "",
    val descAr: String = "",
    val descZh: String = ""
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun desc(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descAr
        AppLanguage.ENGLISH -> descEn
        AppLanguage.CHINESE -> descZh
    }
}

enum class CultivationMethodSpec(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descEn: String,
    val descAr: String,
    val qiGainBase: Int,
    val progressGainBase: Int,
    val purityGain: Int,
    val comprehensionGain: Int,
    val fatigueGain: Int,
    val silverCost: Long,
    val requiresManual: Boolean = false
) {
    QUIET_BREATHING(
        "quiet_breathing",
        "Quiet Breath Circulation",
        "التأمل وتدوير التنفس الهادئ",
        "吐纳养气",
        "Stabilizes breathing and absorbs ambient essence safely with minimal fatigue.",
        "يضبط التنفس ويمتص جوهر السماء بهدوء وأمان دون إرهاق كبير.",
        6, 12, 1, 1, 8, 0L, false
    ),
    ROOT_RESONANCE(
        "root_resonance",
        "Root Elemental Resonance",
        "رنين الجذر العنصري",
        "灵根引气",
        "Harmonizes intake strictly with your Spiritual Root affinity for higher Qi & purity.",
        "يوائم تدفق الطاقة مع عنصر جذرك الروحي لرفع التشي ونقاء الدانتيان.",
        9, 16, 2, 1, 12, 15L, false
    ),
    DANTIAN_VORTEX(
        "dantian_vortex",
        "Dantian Vortex Compression",
        "ضغط دوامة الدانتيان",
        "丹田凝漩",
        "Compresses gaseous Qi into denser currents inside the Dantian core.",
        "يضغط التشي الغازي في مركز الدانتيان لتسريع التقدم إلى المرحلة التالية.",
        11, 22, 2, 2, 16, 35L, false
    ),
    MANUAL_ENLIGHTENMENT(
        "manual_enlightenment",
        "Cultivation Manual Comprehension",
        "التدرب وفق دليل الزراعة المجهّز",
        "功法参悟",
        "Executes the active Cultivation Manual's breathing routes for multiplied realm progress.",
        "يطبق مسارات دليل الزراعة المفعّل لمضاعفة سرعة الزراعة والفهم والاختراق.",
        14, 28, 3, 3, 18, 45L, true
    ),
    ASTRAL_MEDITATION(
        "astral_meditation",
        "Starlight Spirit Condensing",
        "تأمل ضوء النجوم وتكثيف الروح",
        "星辰凝神",
        "Draws cold celestial essence under midnight sky to refine soul clarity and Qi cap.",
        "يستقطب طاقة النجوم لصقل الروح وتصفية الشوائب ورفع الحد الأقصى للتشي.",
        12, 24, 4, 4, 15, 70L, false
    );

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

enum class ReincarnationUpgradeId(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descEn: String,
    val descAr: String,
    val maxLevel: Int,
    val baseCost: Int,
    val stepCost: Int
) {
    STARTING_SILVER(
        "Ancestral Treasury",
        "خزينة الأسلاف (فضة البداية)",
        "祖传灵银",
        "+120 starting silver per level across every new incarnation.",
        "+120 فضة بداية لكل مستوى عند بدء أي حياة جديدة.",
        5, 25, 20
    ),
    STARTING_STATS(
        "Marrow Foundation",
        "أساس الفطرة (إحصائيات البداية)",
        "先天根基",
        "+8 starting Qi, Smarts, Looks, and Charisma per level.",
        "+8 نقاط بداية للتشي والذكاء والمظهر والكاريزما لكل مستوى.",
        5, 30, 25
    ),
    DESTINY_LUCK(
        "Heavenly Destiny Wheel",
        "عجلة القدر السماوية (ندرة المواهب والجذور)",
        "天命气运",
        "Raises roll odds toward higher Talent Rarity tiers and purer Spiritual Roots.",
        "يرفع احتمالية ظهور المواهب من الندرات العليا والجذور الأنقى عند التناسخ.",
        4, 45, 35
    ),
    STARTING_QI_POOL(
        "Past-Life Dantian Echo",
        "صدى الدانتيان السابق (تشي وتقدم)",
        "前世丹源",
        "+12 initial Cultivation Progress & +10% breakthrough familiarity per level.",
        "+12% تقدم زراعة ابتدائي و+10 تشي إضافي مع كل حياة جديدة.",
        5, 35, 30
    ),
    SOUL_FOUNDATION(
        "Immortal Soul Lantern",
        "فانوس الروح الخالد (ثبات الروح)",
        "不灭魂灯",
        "+1 Soul Rank foundation & +6 Comprehension on birth per level.",
        "+1 رتبة روح إضافية و+6 فهم عميق منذ الولادة لكل مستوى.",
        4, 40, 35
    ),
    TECHNIQUE_INSIGHT(
        "Martial Memory Imprint",
        "بصمة الذاكرة القتالية (قوة وصقل)",
        "武道印记",
        "+1 Body Tempering progress tier & +5% Base Power resonance per level.",
        "يمنح دفعة صقل جسد ابتدائية وبصمة قتالية ترفع القوة من البداية.",
        4, 40, 30
    );

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }

    fun costForNextLevel(currentLevel: Int): Int = baseCost + (currentLevel * stepCost)
}
data class LegacyPointsBreakdown(
    val realmPoints: Int,
    val bodyPoints: Int,
    val gatesPoints: Int,
    val soulPoints: Int,
    val techniquesAndManualsPoints: Int,
    val ageAndLifePoints: Int,
    val achievementPoints: Int,
    val destinyBonusPoints: Int,
    val totalPoints: Int
)
@JsonClass(generateAdapter = true)
data class ManualProgressState(
    val manualId: String,
    val comprehension: Int = 0,
    val upgradeLevel: Int = 0,
    val complementaryVolumesFound: Int = 0,
    val lastFailedAge: Int? = null,
    val cooldownUntilAge: Int = 0
)

@JsonClass(generateAdapter = true)
data class CustomTechniqueDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val category: String,
    val power: Int,
    val qiCost: Int,
    val realmOrder: Int,
    val rarity: TalentRarity = TalentRarity.RARE,
    val specialEffectAr: String = "",
    val specialEffectEn: String = "",
    val statusEffect: CombatStatusEffect? = null,
    val statusChance: Double = 0.25,
    val dodgeBonus: Double = 0.0,
    val requiredWeaponType: String? = null,
    val createdAtAge: Int = 0
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}

@JsonClass(generateAdapter = true)
data class CharacterExpansionState(
    val background: CharacterBackground = CharacterBackground.ORPHAN,
    val progressionTier: ProgressionTier = ProgressionTier.FANI,
    val spiritStones: Long = 0L,
    val fatigue: Int = 0,
    val poisonLevel: Int = 0,
    val actionPoints: ActionPointState = ActionPointState(),
    val dantian: DantianState = DantianState(),
    val soul: SoulState = SoulState(),
    val zoneProgress: List<CultivationZoneProgress> = listOf(
        CultivationZoneProgress(CultivationZoneId.CHI_FOREST, unlocked = true),
        CultivationZoneProgress(CultivationZoneId.GHOST_VALLEY, unlocked = false),
        CultivationZoneProgress(CultivationZoneId.FLAME_MOUNTAINS, unlocked = false),
        CultivationZoneProgress(CultivationZoneId.VOID_SEA, unlocked = false)
    ),
    val manualFragments: List<ManualFragmentProgress> = emptyList(),
    val mysteryBloodlineIndex: Int = 0,
    val injuries: List<LongTermInjury> = emptyList(),
    val factionReputation: FactionReputation = FactionReputation(),
    val earnedTitles: List<EarnedTitle> = emptyList(),
    val personalityScores: Map<String, Int> = emptyMap(),
    val disciples: List<DiscipleInfo> = emptyList(),
    val knowledgePrinciples: List<String> = emptyList(),
    val storyArcs: Map<String, StoryArcProgress> = emptyMap(),
    val activeStoryNodeId: String? = null,
    val missedOpportunitiesLog: List<String> = emptyList(),
    val worldState: WorldSimulationState = WorldSimulationState(),
    val ascensionSeal: AscensionSealWorldState = AscensionSealWorldState(),
    // 5 strictly independent Birth, Root, Meridian, Physique, Talent & Fate Star fields
    val rootProfile: SpiritualRootProfile = SpiritualRootProfile(),
    val meridianProfile: MeridianProfile = MeridianProfile(),
    val specialPhysique: ActivePhysiqueState? = null,
    val fateStar: FateStarId? = null,
    val innateTalentIds: List<InnateTalentId> = emptyList(),
    val talentLevels: Map<String, Int> = emptyMap(),
    val birthBackstoryAr: String = "",
    val birthBackstoryEn: String = "",
    val creationRerollsUsed: Int = 0,
    val creationRerollsRemaining: Int = 3,
    val specialResources: Map<String, Int> = emptyMap(),
    val secretMarks: List<String> = emptyList(),
    val birthOmenId: String? = null,
    val committedBackgroundArcId: String? = null,
    val pendingBreakthroughPillBonus: Int = 0,
    val alchemyMasteryXp: Int = 0,
    val learnedManuals: List<String> = emptyList(),
    val activeCultivationManualId: String? = null,
    val bodyTempering: BodyTemperingState = BodyTemperingState(),
    val manualProgress: Map<String, ManualProgressState> = emptyMap(),
    val customTechniques: List<CustomTechniqueDef> = emptyList(),
    val customTechniqueCooldownUntilAge: Int = 0,
    val legacyClaimed: Boolean = false,
    // Living World layer: causal echoes, rumors, sect politics, obligations.
    // Default keeps pre-overhaul saves loading unchanged.
    val livingWorld: LivingWorldState = LivingWorldState(),
    val ai: AiCoreState = AiCoreState(),
    // Follow-up events queued by resolved choices, persisted inside
    // expansionJson (additive, no Room migration) so killing the app while
    // an event is on screen no longer loses the chain. Full snapshots, not
    // ids, so a content-pack change cannot orphan a queued follow-up.
    // Removed on resolve, never on display (see GameEngine queue contract).
    val pendingEvents: List<GameEvent> = emptyList(),
    // Monotonic per-character action counter feeding DeterministicStreams
    // .forAction(seed, age, counter, stream): same-age actions get distinct
    // reproducible RNG streams instead of nanoTime seeds. The ViewModel
    // increments and persists it with each deterministic action.
    val actionCounter: Long = 0L
)

