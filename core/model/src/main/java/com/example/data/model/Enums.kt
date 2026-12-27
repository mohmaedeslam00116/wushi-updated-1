package com.example.data.model

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false),
    CHINESE("zh", "简体中文", false)
}

enum class Gender(val labelEn: String, val labelAr: String, val labelZh: String) {
    MALE("Male", "ذكر", "男"),
    FEMALE("Female", "أنثى", "女")
}

enum class Trait(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val descriptionEn: String,
    val descriptionAr: String
) {
    BRAVE("Undaunted (Brave)", "قلب لا يهاب (شجاع)", "勇猛", "Steadies strike posture in duels and opens direct rescue/challenge choices (no immunity to traps or poison).", "يثبت وقفتك في المبارزات ويفتح خيارات المواجهة الجريئة (لا يحمي من السموم أو الفخاخ)."),
    CUNNING("Fox's Ledger (Cunning)", "دهاء المتمرس (محتال)", "狡黠", "Sharpens negotiation and merchant haggling edge; ineffective against rigid elders.", "يعزز التفاوض والمساومة ويفتح طرق الالتفاف، لكنه يفشل أمام الشيوخ الصارمين."),
    COMPASSIONATE("Warm Hearth (Compassionate)", "القلب الرحيم (رحيم)", "仁慈", "Deepens trustworthy ally bonds and righteous Karma; never softens hardened foes.", "يعزز ثقة الحلفاء والكارما الصالحة دون أن يردع الأعداء القساة تلقائياً."),
    AMBITIOUS("Unquenched Resolve (Ambitious)", "همة لا تفتر (طموح)", "雄心", "Boosts disciplined training pace when rooted; grants zero Qi cultivation without a Root.", "يرفع وتيرة التدريب المنضبط عند وجود جذر، ولا يمنح الزراعة بدونه."),
    LAZY("Unbothered Ease (Unbound)", "سكون متمهل (كسول)", "懒散", "Lowers daily fatigue and steadies passive recovery at the cost of slower rote drills.", "يخفف الإرهاق ويحسّن التعافي الهادئ مقابل وتيرة أبطأ في التدريب الروتيني."),
    GENIUS("Penetrating Insight (Prodigy)", "بصيرة ثاقبة (عبقري)", "天才", "Aids analytical riddles and manual decoding; cannot supply missing resources or Body checks.", "يعين على فك الرموز والمخطوطات؛ لا يعوّض نقص الموارد أو متطلبات الجسد."),
    BEAUTIFUL("Graceful Bearing", "حضور آسر (وسيم)", "俊美", "Smooths formal court introductions and attracts attention—including envy or scrutiny.", "يسهّل الانطباع الأول في المجالس الرسمية وقد يجلب الحسد؛ لا يضمن محبة الجميع."),
    UGLY("Scarred Visage", "ملامح قاسية (ندوب)", "粗犷", "Adds deterrent leverage against bullies in rough border encounters; hinders court etiquette.", "يمنح رهبة رادعة في لقاءات الحدود والقطاعين ويصعّب الانطباع الأول في القصور.")
}

enum class Dao(val labelEn: String, val labelAr: String, val labelZh: String) {
    MARTIAL("Martial Dao", "طريق القتال", "武道"),
    ORIGIN("Origin Dao", "طريق الأصل", "元道"),
    SPIRIT("Spirit Dao", "طريق الروح", "灵道"),
    PROFOUND("Profound Dao", "الطريق العميق", "玄道")
}

enum class Realm(
    val dao: Dao,
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val stageNamesEn: List<String>,
    val stageNamesAr: List<String>,
    val baseMaxAge: Int = 80
) {
    QI_CONDENSATION(
        Dao.MARTIAL, 1, "Qi Condensation", "تكثيف التشي", "炼气期",
        listOf("Qi Sensing", "Meridian Gathering", "Dantian Condensation", "Qi Peak"),
        listOf("تحسس التشي", "جمع المسارات", "تكثيف الدانتيان", "ذروة التشي"),
        80
    ),
    FOUNDATION_ESTABLISHMENT(
        Dao.MARTIAL, 2, "Foundation Establishment", "تأسيس الأساس", "筑基期",
        listOf("Dao Pillar", "Jade Foundation", "Solid Vessel", "Foundation Apex"),
        listOf("ركيزة الداو", "أساس اليشم", "تثبيت الوعاء", "ذروة التأسيس"),
        120
    ),
    GOLDEN_CORE(
        Dao.ORIGIN, 3, "Golden Core", "النواة الذهبية", "金丹期",
        listOf("Core Embryo", "Nine-Turn Rotation", "Golden Radiance", "Core Perfection"),
        listOf("بذرة النواة", "دوران التسع تحولات", "الإشراق الذهبي", "كمال النواة"),
        200
    ),
    NASCENT_SOUL(
        Dao.ORIGIN, 4, "Nascent Soul", "الروح الوليدة", "元婴期",
        listOf("Shattered Core", "Infant Spirit", "Out-of-Body Astral", "Nascent Zenith"),
        listOf("تشقق النواة", "ولادة الروح", "خروج الطيف النجمي", "ذروة الوليدة"),
        350
    ),
    SPIRIT_SEVERING(
        Dao.SPIRIT, 5, "Spirit Severing", "تقطيع الروح", "化神期",
        listOf("Spirit Transformation", "Severing Obstacles", "Domain Resonance", "Spirit Sovereign"),
        listOf("تحول الروح", "قطع العوائق", "رنين المجال", "سيادة الروح"),
        500
    ),
    VOID_REFINEMENT(
        Dao.SPIRIT, 6, "Void Refinement", "صقل الفراغ", "炼虚期",
        listOf("Spatial Fold", "Void Tempering", "Law Weaving", "Void Harmony"),
        listOf("طي الفراغ", "صقل الخلاء", "نسج القوانين", "تناغم الفراغ"),
        700
    ),
    BODY_INTEGRATION(
        Dao.SPIRIT, 7, "Body Integration", "اندماج الجسد", "合体期",
        listOf("Flesh & Spirit Merge", "True Essence", "Great Vessel", "Integration Peak"),
        listOf("توحيد الجسد والروح", "الجوهر الحق", "الوعاء الأعظم", "ذروة الاندماج"),
        900
    ),
    TRIBULATION_IMMORTAL(
        Dao.PROFOUND, 8, "Tribulation Crossing", "عبور المحنة", "渡劫期",
        listOf("Lightning Baptism", "Tribulation Temper", "Dao Resonance", "Tribulation Peak"),
        listOf("تعميد الصواعق", "صقل المحنة", "رنين الداو", "ذروة العبور"),
        1200
    ),
    MAHAYANA(
        Dao.PROFOUND, 9, "Mahayana", "الماهايانا", "大乘期",
        listOf("Great Vehicle", "Dao Law Mirror", "Quasi-Immortal", "Mahayana Apex"),
        listOf("المركبة العظمى", "مرآة قوانين الداو", "شبه الخلود", "قمة الماهايانا"),
        1800
    );

    val allowsInterRegionTravel: Boolean get() = order >= 4
}

enum class Stage(val labelEn: String, val labelAr: String, val labelZh: String) {
    EARLY("Early", "مبكر", "初期"),
    MIDDLE("Middle", "متوسط", "中期"),
    LATE("Late", "متأخر", "后期"),
    PEAK("Peak", "ذروة", "巅峰")
}

enum class RegionId(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val isOuterContinent: Boolean = false,
    val isLegacy: Boolean = false
) {
    CENTRAL_PLAINS("Central Continent", "القارة الوسطى", "中州", false, false),
    NORTHERN_PLAINS("Northern Plains", "السهول الشمالية", "北原", false, false),
    DESERTS("Western Desert", "الصحراء الغربية", "西漠", false, false),
    SOUTHERN_BORDER("Southern Border", "الحدود الجنوبية", "南疆", false, false),
    COASTS("Eastern Sea", "البحر الشرقي", "东海", false, false),
    @Deprecated("Legacy region mapped to NORTHERN_PLAINS")
    MOUNTAINS("Northern Plains", "السهول الشمالية", "北原", false, true),
    @Deprecated("Legacy region mapped to SOUTHERN_BORDER")
    FORESTS("Southern Border", "الحدود الجنوبية", "南疆", false, true),
    @Deprecated("Legacy region mapped to NORTHERN_PLAINS")
    COLD_LANDS("Northern Plains", "السهول الشمالية", "北原", false, true),
    @Deprecated("Legacy region mapped to COASTS")
    EASTERN_SPIRIT_CONTINENT("Eastern Sea", "البحر الشرقي", "东海", false, true),
    @Deprecated("Legacy region mapped to SOUTHERN_BORDER")
    HEAVENLY_SOUTH_EXPANSE("Southern Border", "الحدود الجنوبية", "南疆", false, true),
    @Deprecated("Legacy region mapped to COASTS")
    ABYSSAL_DEMON_SEA("Eastern Sea", "البحر الشرقي", "东海", false, true),
    @Deprecated("Legacy region mapped to CENTRAL_PLAINS")
    IMMORTAL_SKY_DOMINION("Central Continent", "القارة الوسطى", "中州", false, true),
    // Phase 3 expansion: appended AFTER every legacy entry so the
    // first twelve names/ordinals (and every old save naming them)
    // keep their exact meaning. Never insert above this line.
    VERDANT_BASIN("Verdant Basin", "الحوض الأخضر", "翠盆", false, false),
    ASHEN_WASTES("Ashen Wastes", "القفار الرمادية", "灰原", false, false),
    JADE_ARCHIPELAGO("Jade Archipelago", "أرخبيل اليشم", "玉群岛", false, false);

    fun canonical(): RegionId = when (this) {
        CENTRAL_PLAINS, IMMORTAL_SKY_DOMINION -> CENTRAL_PLAINS
        NORTHERN_PLAINS, MOUNTAINS, COLD_LANDS -> NORTHERN_PLAINS
        DESERTS -> DESERTS
        SOUTHERN_BORDER, FORESTS, HEAVENLY_SOUTH_EXPANSE -> SOUTHERN_BORDER
        COASTS, EASTERN_SPIRIT_CONTINENT, ABYSSAL_DEMON_SEA -> COASTS
        VERDANT_BASIN -> VERDANT_BASIN
        ASHEN_WASTES -> ASHEN_WASTES
        JADE_ARCHIPELAGO -> JADE_ARCHIPELAGO
    }

    companion object {
        // The original five keep their order; Phase 3 regions follow.
        val activeRegions: List<RegionId> = listOf(
            CENTRAL_PLAINS,
            NORTHERN_PLAINS,
            DESERTS,
            SOUTHERN_BORDER,
            COASTS,
            VERDANT_BASIN,
            ASHEN_WASTES,
            JADE_ARCHIPELAGO
        )
    }
}

enum class RelationshipType(val labelEn: String, val labelAr: String, val labelZh: String) {
    PARENT("Parent", "والد", "父母"),
    SIBLING("Sibling", "شقيق", "兄弟姐妹"),
    FAMILY("Family", "قريب", "家人"),
    FRIEND("Friend", "صديق", "挚友"),
    LOVER("Lover", "حبيب", "恋人"),
    SPOUSE("Spouse", "شريك حياة", "道侣"),
    CHILD("Child", "ابن", "子女"),
    MASTER("Master", "معلم", "师父"),
    DISCIPLE("Disciple", "تلميذ", "弟子"),
    RIVAL("Rival", "منافس", "劲敌"),
    ENEMY("Enemy", "عدو", "仇敌"),
    ACQUAINTANCE("Acquaintance", "معرفة", "故交")
}

enum class ActivityCategory(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val isRemoved: Boolean = false
) {
    CULTIVATION("Cultivation", "الزراعة", "修炼", false),
    SOCIAL("Social", "الاجتماعي", "社交", false),
    CAREER("Career", "المهنة", "事业", true),
    CRIME("Crime", "الجريمة", "犯罪", false),
    HEALTH("Health", "الصحة", "健康", false),
    TRAVEL("Travel", "السفر", "旅行", false),
    KNOWLEDGE("Knowledge", "المعرفة", "知识", false),
    COMBAT("Combat", "القتال", "战斗", false),
    WEALTH("Wealth", "الثروة", "财富", false),
    SPIRITUALITY("Spirituality", "الروحانية", "灵性", true);

    companion object {
        val visibleDailyCategories: List<ActivityCategory> = listOf(
            SOCIAL, KNOWLEDGE, COMBAT, WEALTH, HEALTH
        )
    }
}

enum class TechniqueCategory(val labelEn: String, val labelAr: String, val labelZh: String) {
    EXTERNAL("External", "خارجي", "外功"),
    INTERNAL("Internal", "داخلي", "内功"),
    MOVEMENT("Movement", "حركة وخفة", "轻功"),
    DEFENSE("Defense", "دفاع", "防御"),
    WEAPON("Weapon", "أسلحة", "兵器"),
    BODY("Body Tempering", "صقل الجسد", "炼体"),
    ALCHEMY("Spirit Alchemy", "كيمياء روحية", "丹道"),
    SECRET_ART("Secret Arts", "فنون خفية", "秘术")
}

enum class CombatStance(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val attackMult: Double,
    val defenseMult: Double,
    val dodgeBonus: Double
) {
    AGGRESSIVE("Aggressive", "هجومي", "猛攻", 1.20, 0.80, 0.0),
    DEFENSIVE("Defensive", "دفاعي", "守势", 0.80, 1.20, 0.05),
    BALANCED("Balanced", "متوازن", "平衡", 1.0, 1.0, 0.05),
    EVASIVE("Evasive", "مراوغ", "灵动", 0.90, 0.95, 0.15)
}

enum class GossipType(val labelEn: String, val labelAr: String, val labelZh: String) {
    TRUE("Verified", "حقيقة", "实情"),
    FALSE("Fabricated", "شائعة كاذبة", "谣言"),
    EXAGGERATED("Exaggerated", "مبالغ فيها", "夸大"),
    MIXED("Half-Truth", "نصف حقيقة", "半真半假")
}

enum class GossipSentiment { POSITIVE, NEGATIVE }

enum class QiDeviationSeverity(val labelEn: String, val labelAr: String, val labelZh: String) {
    NONE("Clear", "سليم", "正常"),
    MINOR("Minor Qi Deviation", "انحراف تشي طفيف", "轻微走火"),
    MAJOR("Major Qi Deviation", "انحراف تشي خطير", "严重走火"),
    SEVERE("Severe Meridian Collapse", "انهيار مسارات حاد", "走火入魔")
}

enum class LifeStage(val labelEn: String, val labelAr: String, val labelZh: String) {
    INFANT("Infant", "رضيع", "婴儿"),
    CHILD("Child", "طفل", "儿童"),
    TEEN("Teen", "مراهق", "少年"),
    YOUNG_ADULT("Young Adult", "شاب", "青年"),
    ADULT("Adult", "ناضج", "壮年"),
    SENIOR("Senior", "كهل", "老年"),
    ELDER("Elder", "شيخ", "老者");

    companion object {
        fun fromAge(age: Int): LifeStage = when {
            age <= 3 -> INFANT
            age <= 12 -> CHILD
            age <= 17 -> TEEN
            age <= 30 -> YOUNG_ADULT
            age <= 50 -> ADULT
            age <= 70 -> SENIOR
            else -> ELDER
        }
    }
}

enum class ReputationTier(val labelEn: String, val labelAr: String, val labelZh: String) {
    UNKNOWN("Unknown", "مجهول", "籍籍无名"),
    NOTORIOUS("Notorious", "سيئ السمعة", "恶名昭彰"),
    FEARED("Feared", "مخوف", "令人畏惧"),
    RESPECTED("Respected", "محترم", "受人敬重"),
    LEGENDARY("Legendary", "أسطوري", "威震江湖"),
    MYTHICAL("Mythical", "خرافي", "一代神话");

    companion object {
        fun fromStats(reputation: Int, karma: Int): ReputationTier = when {
            reputation >= 85 -> MYTHICAL
            reputation >= 60 -> LEGENDARY
            reputation >= 35 && karma >= 0 -> RESPECTED
            reputation >= 35 && karma < 0 -> FEARED
            karma <= -30 -> NOTORIOUS
            reputation >= 15 -> RESPECTED
            else -> UNKNOWN
        }
    }
}

enum class NpcGoal(val labelEn: String, val labelAr: String, val labelZh: String) {
    REVENGE("Seeking Revenge", "يسعى للانتقام", "图谋复仇"),
    CULTIVATION("Pursuing Dao", "ينشد الزراعة الروحية", "潜心问道"),
    WEALTH("Amassing Fortune", "يجمع الثروة", "积聚财富"),
    ROMANCE("Seeking Romance", "يبحث عن الود", "寻觅良缘"),
    POWER("Chasing Influence", "يطمح للنفوذ", "追逐权势")
}

enum class TerrainType(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val attackMod: Double,
    val defenseMod: Double,
    val hitMod: Double
) {
    MOUNTAIN("Mountain Peaks", "قمم الجبال", "高山险峰", 1.10, 0.90, 1.0),
    FOREST("Misty Forest", "الغابة الضبابية", "幽深密林", 1.0, 1.10, 0.90),
    CITY("Imperial Courtyard", "ساحة المدينة", "城镇擂台", 1.0, 1.0, 1.05),
    DESERT("Desert Dunes", "كثبان الصحراء", "大漠黄沙", 1.05, 0.95, 0.95)
}

enum class EquipmentQuality(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val modifier: Double
) {
    COMMON("Common", "عادي", "凡品", 1.0),
    UNCOMMON("Refined", "مصقول", "良品", 1.12),
    RARE("Spirit-Forged", "روحي نادر", "灵品", 1.25),
    LEGENDARY("Mythic Treasure", "كنز أسطوري", "神品", 1.42),
    HEAVEN("Heaven-Grade", "رتبة السماء", "天品", 1.60),
    IMMORTAL("Immortal Relic", "أثر خالد", "仙品", 1.85)
}



enum class AscensionStatType {
    INTELLIGENCE,
    STRENGTH,
    CHARISMA,
    LUCK
}
