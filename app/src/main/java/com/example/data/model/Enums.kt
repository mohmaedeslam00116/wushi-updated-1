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
    BRAVE("Brave", "شجاع", "勇猛", "+Combat power", "+قوة قتالية"),
    CUNNING("Cunning", "محتال", "狡黠", "+Crime & negotiation", "+نجاح الجريمة والتفاوض"),
    COMPASSIONATE("Compassionate", "رحيم", "仁慈", "+Karma gain", "+زيادة الكارما"),
    AMBITIOUS("Ambitious", "طموح", "雄心", "+Cultivation speed", "+سرعة الزراعة الروحية"),
    LAZY("Lazy", "كسول", "懒散", "+Health recovery, -Training", "+تعافٍ أسرع، -تدريب"),
    GENIUS("Genius", "عبقري", "天才", "+Comprehension & Smarts", "+فهم وذكاء أعلى"),
    BEAUTIFUL("Beautiful", "وسيم", "俊美", "+Looks & Romance", "+جاذبية وعلاقات"),
    UGLY("Scarred", "قبيح", "粗犷", "+Intimidation, -Looks", "+رهبة أعلى، -مظهر")
}

enum class Dao(val labelEn: String, val labelAr: String, val labelZh: String) {
    MARTIAL("Martial Dao", "طريق القتال (Martial)", "武道"),
    ORIGIN("Origin Dao", "طريق الأصل (Origin)", "元道"),
    SPIRIT("Spirit Dao", "طريق الروح (Spirit)", "灵道"),
    PROFOUND("Profound Dao", "الطريق العميق (Profound)", "玄道")
}

enum class Realm(
    val dao: Dao,
    val order: Int,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val stageNamesEn: List<String>,
    val stageNamesAr: List<String>
) {
    BLOOD_CIRCULATION(
        Dao.MARTIAL, 1, "Blood Circulation", "دوران الدم", "搬血",
        listOf("Refining Skin", "Refining Muscle", "Refining Sinew", "Refining Bone"),
        listOf("صقل الجلد", "صقل العضلات", "صقل الأوتار", "صقل العظام")
    ),
    QI_ACCUMULATION(
        Dao.MARTIAL, 2, "Qi Accumulation", "تجميع التشي", "聚气",
        listOf("Unblocking Acupoints", "Opening Meridians", "Astral Manifestation", "Meridian Apex"),
        listOf("فتح النقاط", "فتح المسارات", "تجلي النجم", "ذروة المسارات")
    ),
    INNER_FURNACE(
        Dao.MARTIAL, 3, "Inner Furnace", "الفرن الداخلي", "内炉",
        listOf("Heart Fire", "Lung Metal", "Liver Wood", "Kidney Water"),
        listOf("نار القلب", "معدن الرئة", "خشب الكبد", "ماء الكلية")
    ),
    ANASRAVA(
        Dao.MARTIAL, 4, "Anāsrava", "الجسد النقي (Anāsrava)", "无漏",
        listOf("Impurity Purge", "Golden Marrow", "Jade Vessel", "Mortal Zenith"),
        listOf("تطهير الشوائب", "النخاع الذهبي", "وعاء اليشم", "قمة الفانين")
    ),
    GRAIN_AVOIDANCE(
        Dao.ORIGIN, 5, "Grain Avoidance", "تجاوز الحبوب", "辟谷",
        listOf("Early Breath", "Pure Dew", "Starlight Diet", "Origin Gate"),
        listOf("النفس الأول", "الندى النقي", "غذاء النجوم", "بوابة الأصل")
    ),
    ORIGIN_PALACE(
        Dao.ORIGIN, 6, "Origin Palace", "قصر الأصل", "元府",
        listOf("Dantian Foundation", "Palace Walls", "Core Pillars", "Palace Peak"),
        listOf("أساس الدانتيان", "جدران القصر", "أعمدة النواة", "ذروة القصر")
    ),
    GATHERING_STARS(
        Dao.ORIGIN, 7, "Gathering Stars", "حشد النجوم", "聚星",
        listOf("First Star", "Three Stars", "Seven Dipper", "Star Crown"),
        listOf("النجم الأول", "النجوم الثلاثة", "بنات نعش", "تاج النجوم")
    ),
    SPIRITUAL_MANIFESTATION(
        Dao.SPIRIT, 8, "Spiritual Manifestation", "التجلي الروحي", "化灵",
        listOf("Spirit Spark", "Soul Mist", "Astral Echo", "Spirit Form"),
        listOf("شرارة الروح", "ضباب الروح", "صدى النجم", "هيئة الروح")
    ),
    PROFOUND_UNITY(
        Dao.PROFOUND, 9, "Profound Unity", "الوحدة العميقة", "玄合",
        listOf("Profound Illumination", "Profound Serenity", "Heavenly Harmony", "Imperial Apex"),
        listOf("الإشراق العميق", "السكينة العميقة", "انسجام السماء", "القمة الإمبراطورية")
    )
}

enum class Stage(val labelEn: String, val labelAr: String, val labelZh: String) {
    EARLY("Early", "مبكر", "初期"),
    MIDDLE("Middle", "متوسط", "中期"),
    LATE("Late", "متأخر", "后期"),
    PEAK("Peak", "ذروة", "巅峰")
}

enum class RegionId(val labelEn: String, val labelAr: String, val labelZh: String) {
    CENTRAL_PLAINS("Central Plains", "السهول المركزية", "中原"),
    MOUNTAINS("Sacred Mountains", "الجبال المقدسة", "山岳"),
    DESERTS("Western Deserts", "الصحاري الغربية", "大漠"),
    FORESTS("Misty Forests", "الأحراش الضبابية", "密林"),
    COASTS("Eastern Coasts", "السواحل الشرقية", "东海"),
    COLD_LANDS("Frozen North", "الأراضي المتجمدة", "极北寒地")
}

enum class RelationshipType(val labelEn: String, val labelAr: String, val labelZh: String) {
    FAMILY("Family", "عائلة", "家人"),
    PARENT("Parent", "والد/ة", "父母"),
    SIBLING("Sibling", "شقيق/ة", "手足"),
    SPOUSE("Spouse", "زوج/ة", "配偶"),
    CHILD("Child", "ابن/ابنة", "子女"),
    MASTER("Master", "معلم", "师父"),
    DISCIPLE("Disciple", "تلميذ", "徒弟"),
    FRIEND("Friend", "صديق", "朋友"),
    RIVAL("Rival", "منافس", "对手"),
    ENEMY("Enemy", "عدو", "敌人"),
    LOVER("Lover", "حبيب", "爱人"),
    ACQUAINTANCE("Acquaintance", "معرفة", "相识")
}

enum class ActivityCategory(val labelEn: String, val labelAr: String, val labelZh: String) {
    CULTIVATION("Cultivation", "الزراعة", "修炼"),
    SOCIAL("Social", "الاجتماعي", "社交"),
    CAREER("Career", "المهنة", "事业"),
    CRIME("Crime", "الجريمة", "犯罪"),
    HEALTH("Health", "الصحة", "健康"),
    TRAVEL("Travel", "السفر", "旅行"),
    KNOWLEDGE("Knowledge", "المعرفة", "知识"),
    COMBAT("Combat", "القتال", "战斗"),
    WEALTH("Wealth", "الثروة", "财富"),
    SPIRITUALITY("Spirituality", "الروحانية", "灵性")
}

enum class TechniqueCategory(val labelEn: String, val labelAr: String, val labelZh: String) {
    EXTERNAL("External", "خارجي", "外功"),
    INTERNAL("Internal", "داخلي", "内功"),
    MOVEMENT("Movement", "خفة", "轻功"),
    WEAPON("Weapon", "أسلحة", "兵器"),
    FORBIDDEN("Forbidden", "محرّم", "禁术")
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
    LEGENDARY("Heavenly Relic", "أثري سماوي", "神品", 1.45)
}

