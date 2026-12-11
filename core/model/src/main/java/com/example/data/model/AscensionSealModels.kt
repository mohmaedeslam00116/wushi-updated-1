package com.example.data.model

import com.squareup.moshi.JsonClass

enum class AscensionRegion(
    val labelAr: String,
    val labelEn: String,
    val labelZh: String
) {
    CENTRAL_CONTINENT("القارة الوسطى", "Central Continent", "中州"),
    NORTHERN_PLAINS("السهول الشمالية", "Northern Plains", "北原"),
    WESTERN_DESERT("الصحراء الغربية", "Western Desert", "西漠"),
    EASTERN_SEA("البحر الشرقي", "Eastern Sea", "东海"),
    SOUTHERN_BORDER("الحدود الجنوبية", "Southern Border", "南疆");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}

enum class ParticipantStatus {
    ALIVE,
    DEAD,
    ABSENT,
    ALLY,
    ENEMY,
    CAPTURED,
    WITHDRAWN
}

enum class AscensionEndingState {
    NONE,
    PLAYER_ASCENDED,
    RIVAL_ASCENDED_PLAYER_SURVIVED,
    RIVAL_ASCENDED_PLAYER_PERISHED,
    PLAYER_LOST_SEAL_AT_GATE
}

@JsonClass(generateAdapter = true)
data class TrialParticipant(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val titleAr: String = "",
    val titleEn: String = "",
    val isPlayer: Boolean = false,
    val age: Int = 900,
    val realm: Realm = Realm.MAHAYANA,
    val originRegion: AscensionRegion = AscensionRegion.CENTRAL_CONTINENT,
    val factionId: String? = null,
    val strength: Int = 105,
    val smarts: Int = 105,
    val charisma: Int = 100,
    val luck: Int = 100,
    val status: ParticipantStatus = ParticipantStatus.ALIVE,
    val decisionScore: Int = 0,
    val combatWins: Int = 0,
    val isCoreFigure: Boolean = false,
    val knownToPlayer: Boolean = false,
    val rumorOnly: Boolean = false
)

/**
 * Internal NPC mind state — NEVER exposed directly in UI or character cards.
 */
@JsonClass(generateAdapter = true)
data class CharacterMindState(
    val npcId: String,
    val currentGoal: String,
    val mediumGoal: String,
    val longGoal: String,
    val personalMotive: String,
    val currentPlan: String,
    val fallbackPlan: String,
    val hiddenSecrets: List<String> = emptyList(),
    val riskLimit: Int = 50,
    val trustTowardPlayer: Int = 0,
    val fearTowardPlayer: Int = 0,
    val npcTrustMap: Map<String, Int> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class AscensionSealWorldState(
    val worldAgeYear: Int = 251,
    val playerBirthWorldYear: Int = 251,
    val next500YearWindow: Int = 500,
    val inheritanceCycleYear: Int = 0,
    val inheritanceOpportunityPending: Boolean = false,
    val pendingOpportunityYear: Int? = null,
    val inheritanceTriggered: Boolean = false,
    val millennialTrialActive: Boolean = false,
    val participantRoster: List<TrialParticipant> = emptyList(),
    val participantCount: Int = 0,
    val survivorRoster: List<String> = emptyList(),
    val ascenderId: String? = null,
    val sealOwner: String = "INHERITANCE",
    val sealKnown: Boolean = false,
    val factionsRelation: Map<String, Int> = emptyMap(),
    val characterMinds: List<CharacterMindState> = emptyList(),
    val npcWorldActions: List<String> = emptyList(),
    val oathsKept: List<String> = emptyList(),
    val oathsBroken: List<String> = emptyList(),
    val evidenceFlags: Set<String> = emptySet(),
    val routeFlags: Set<String> = emptySet(),
    val regionalStanding: Map<String, Int> = AscensionRegion.entries.associate { it.name to 0 },
    val regionalTags: Map<String, List<String>> = emptyMap(),
    val randomEventHistory: Map<String, Int> = emptyMap(),
    val combatHistory: List<String> = emptyList(),
    val legacyItems: Set<String> = emptySet(),
    val consolationItems: Set<String> = emptySet(),
    val itemOwners: Map<String, String> = emptyMap(),
    val finalAllies: List<String> = emptyList(),
    val endingState: AscensionEndingState = AscensionEndingState.NONE,
    val currentNodeId: Int? = null,
    val completedNodes: Set<Int> = emptySet(),
    val triggeredOptionalNodes: Set<Int> = emptySet(),
    val announcementShown: Boolean = false
)


enum class AscensionCombatOutcome(
    val labelAr: String,
    val labelEn: String
) {
    VICTORY("انتصار", "Victory"),
    COSTLY_VICTORY("انتصار بثمن", "Costly Victory"),
    DRAW_INTERRUPTED("تعادل وانقطاع المواجهة", "Draw / Interrupted"),
    ORDERLY_RETREAT("انسحاب منظم", "Orderly Retreat"),
    DEFEAT("هزيمة", "Defeat"),
    CAPTURED("أسر", "Captured"),
    PERISHED("سقوط في المواجهة", "Perished")
}

data class AscensionRewardDef(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val descEn: String,
    val isTrueInheritance: Boolean
)

data class AscensionFactionDef(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val region: AscensionRegion
)

object AscensionFactionCatalog {
    val factions: List<AscensionFactionDef> = listOf(
        AscensionFactionDef("HEAVENLY_SWORD_SECT", "طائفة السيف السماوي", "Heavenly Sword Sect", AscensionRegion.CENTRAL_CONTINENT),
        AscensionFactionDef("CHEN_CLAN", "عشيرة تشين", "Chen Clan", AscensionRegion.CENTRAL_CONTINENT),
        AscensionFactionDef("TEN_THOUSAND_POISONS", "وادي العشرة آلاف سم", "Ten Thousand Poisons Valley", AscensionRegion.CENTRAL_CONTINENT),
        AscensionFactionDef("BLOOD_DEMON_PALACE", "قصر الشيطان الدموي", "Blood Demon Palace", AscensionRegion.SOUTHERN_BORDER),
        AscensionFactionDef("NORTHERN_TRIBES", "قبائل السهول الشمالية", "Northern Plains Tribes", AscensionRegion.NORTHERN_PLAINS),
        AscensionFactionDef("DESERT_MERCHANTS", "اتحاد تجار الصحراء", "Desert Merchants Guild", AscensionRegion.WESTERN_DESERT),
        AscensionFactionDef("SEA_DRAGON_PALACE", "قصر تنين البحر", "Sea Dragon Palace", AscensionRegion.EASTERN_SEA),
        AscensionFactionDef("BLUE_SCALE_KINGDOM", "مملكة الحراشف الزرقاء", "Blue Scale Kingdom", AscensionRegion.EASTERN_SEA),
        AscensionFactionDef("SOUTHERN_CLANS", "تحالف عشائر الجنوب", "Southern Clans Alliance", AscensionRegion.SOUTHERN_BORDER),
        AscensionFactionDef("FREE_CULTIVATORS", "تحالف المزارعين الأحرار", "Free Cultivators Alliance", AscensionRegion.NORTHERN_PLAINS),
        AscensionFactionDef("BROKEN_SWORD_SECT", "طائفة السيف المكسور", "Broken Sword Sect", AscensionRegion.CENTRAL_CONTINENT)
    )

    fun byId(id: String): AscensionFactionDef? = factions.firstOrNull { it.id == id }
}

object AscensionRewardCatalog {
    val trueInheritance: List<AscensionRewardDef> = listOf(
        AscensionRewardDef(
            "CELESTIAL_ASCENSION_SEAL",
            "ختم الصعود السماوي",
            "Celestial Ascension Seal",
            "الأثر الوحيد القادر على فتح الحاجز بين العالم الأدنى وقبة السماء الخالدة.",
            "The sole relic capable of opening the barrier to the Immortal Sky Dome.",
            true
        ),
        AscensionRewardDef(
            "PRIMORDIAL_ANCESTOR_RECORD",
            "سجل السلف البدائي",
            "Primordial Ancestor's Record",
            "سجل أصلي يشرح إغلاق طريق الصعود وما جرى في كارثة الألف عام السابقة.",
            "Original record explaining why ascension closed and what happened in the prior calamity.",
            true
        ),
        AscensionRewardDef(
            "HEAVEN_CROSSING_TECHNIQUE",
            "تقنية عبور السماء",
            "Heaven-Crossing Technique",
            "تقنية حركة وفهم مكاني للتعامل مع المسافات والحواجز بين العوالم.",
            "Spatial movement technique designed for crossing inter-world barriers.",
            true
        ),
        AscensionRewardDef(
            "ANCESTOR_CAULDRON",
            "مرجل السلف",
            "Ancestor's Cauldron",
            "مرجل خيمياء قديم يرفع جودة التكرير أعلى من المرجل البنفسجي.",
            "Ancient alchemy cauldron surpassing the Violet Flame Cauldron.",
            true
        ),
        AscensionRewardDef(
            "FIRST_ANCESTOR_SWORD",
            "سيف السلف الأول",
            "First Ancestor's Sword",
            "سلاح قديم يحمل أثراً من قانون السلف الأول.",
            "Ancient blade carrying an imprint of the First Ancestor's law.",
            true
        ),
        AscensionRewardDef(
            "SPIRIT_ORIGIN_MIRROR",
            "مرآة أصل الروح",
            "Spirit Origin Mirror",
            "كنز يكشف العيوب العميقة في الروح والوعي ويتيح إصلاحها.",
            "Relic that reveals and mends deep flaws in spirit and consciousness.",
            true
        ),
        AscensionRewardDef(
            "ANCESTOR_DAO_BOOK",
            "كتاب السلف في تأسيس الطريق",
            "Ancestor's Book on Foundation of the Dao",
            "مبادئ وتقنيات لبناء أساس زراعة متكامل عبر مسارات الجسد والروح والسيف والخيمياء.",
            "Principles for building a complete cultivation foundation.",
            true
        )
    )

    val consolationRewards: List<AscensionRewardDef> = listOf(
        AscensionRewardDef(
            "LONGEVITY_PILL",
            "حبة إطالة العمر",
            "Longevity Pill",
            "ترفع الحد الأقصى لعمر الشخصية بمقدار +100 سنة لهذه الحياة، ولا تفتح الصعود.",
            "Increases max lifespan by +100 years for this life; does not open ascension.",
            false
        ),
        AscensionRewardDef(
            "TIAN_SHU_HEAVENLY_SWORD",
            "سيف تيان شو السماوي",
            "Tian Shu Heavenly Sword",
            "من أقوى أسلحة العالم الأدنى، لكنه لا يفتح الحاجز.",
            "One of the strongest weapons in the lower world, though it cannot open the barrier.",
            false
        ),
        AscensionRewardDef(
            "HEAVEN_CLEAVING_SWORD_TECH",
            "تقنية سيف شق السماء",
            "Heaven-Cleaving Sword Technique",
            "تقنية سيف قديمة خلفها مؤسس عائلة لي قبل اختفائه.",
            "Ancient sword technique left behind by the vanished Patriarch of the Li family.",
            false
        ),
        AscensionRewardDef(
            "ROOT_REBUILDING_FRUIT",
            "فاكهة إعادة بناء الجذور",
            "Root-Rebuilding Fruit",
            "تعيد بناء الجذر الروحي وتحسن جودته درجة واحدة لمن يملك مساراً مناسباً.",
            "Rebuilds and upgrades spiritual root quality by one tier if eligible.",
            false
        ),
        AscensionRewardDef(
            "VIOLET_FLAME_CAULDRON",
            "مرجل الخيمياء ذي اللهب البنفسجي",
            "Violet Flame Alchemy Cauldron",
            "يحسن جودة الحبوب ويقلل فشل التكرير، لكنه أدنى من مرجل السلف.",
            "Improves pill quality and reduces refinement failure, inferior to Ancestor's Cauldron.",
            false
        ),
        AscensionRewardDef(
            "BLACK_DRAGON_ARMOR",
            "درع التنين الأسود",
            "Black Dragon Armor",
            "درع من حراشف تنين أسود قديم بدفاع مرتفع في العالم الأدنى.",
            "Armor forged from ancient black dragon scales offering high lower-world defense.",
            false
        )
    )

    val all: List<AscensionRewardDef> = trueInheritance + consolationRewards

    fun byId(id: String): AscensionRewardDef? = all.firstOrNull { it.id == id }
}
