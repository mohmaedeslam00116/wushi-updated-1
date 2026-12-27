package com.example.data.model

import com.squareup.moshi.JsonClass
@JsonClass(generateAdapter = true)
data class Stats(
    val qi: Int = 15,
    val health: Int = 85,
    val smarts: Int = 50,
    val looks: Int = 50,
    val reputation: Int = 5,
    val karma: Int = 0,
    val wealth: Long = 100L,
    val charisma: Int = 45,
    val strength: Int = 50,
    val luck: Int = 50
) {
    fun clamped(): Stats = copy(
        qi = qi.coerceIn(0, 150),
        health = health.coerceIn(0, 100),
        smarts = smarts.coerceIn(0, 150),
        looks = looks.coerceIn(0, 150),
        reputation = reputation.coerceIn(0, 150),
        karma = karma.coerceIn(-100, 100),
        wealth = wealth.coerceAtLeast(0L),
        charisma = charisma.coerceIn(0, 150),
        strength = strength.coerceIn(0, 150),
        luck = luck.coerceIn(0, 150)
    )
}
@JsonClass(generateAdapter = true)
data class Cultivation(
    val dao: Dao = Dao.MARTIAL,
    val realm: Realm = Realm.QI_CONDENSATION,
    val stage: Stage = Stage.EARLY,
    val rank: Int = 1,
    val progress: Int = 0,
    val qiPool: Int = 50,
    val qiCurrent: Int = 50,
    val comprehension: Int = 20,
    val bodyPurity: Int = 50,
    val meridians: Int = 25,
    val deviation: QiDeviationSeverity = QiDeviationSeverity.NONE,
    val treatmentYearsLeft: Int = 0
) {
    fun displayName(lang: AppLanguage): String {
        val realmName = when (lang) {
            AppLanguage.ARABIC -> realm.labelAr
            AppLanguage.ENGLISH -> realm.labelEn
            AppLanguage.CHINESE -> realm.labelZh
        }
        val stageName = when (lang) {
            AppLanguage.ARABIC -> stage.labelAr
            AppLanguage.ENGLISH -> stage.labelEn
            AppLanguage.CHINESE -> stage.labelZh
        }
        return "$realmName · $stageName ($rank)"
    }
}
@JsonClass(generateAdapter = true)
data class Location(
    val region: RegionId = RegionId.CENTRAL_PLAINS,
    val cityId: String = "luoyang",
    val cityEn: String = "Luoyang",
    val cityAr: String = "لويانغ",
    val cityZh: String = "洛阳"
) {
    fun displayName(lang: AppLanguage): String {
        val rName = when (lang) {
            AppLanguage.ARABIC -> region.labelAr
            AppLanguage.ENGLISH -> region.labelEn
            AppLanguage.CHINESE -> region.labelZh
        }
        val cName = when (lang) {
            AppLanguage.ARABIC -> cityAr
            AppLanguage.ENGLISH -> cityEn
            AppLanguage.CHINESE -> cityZh
        }
        return "$cName — $rName"
    }
}
@JsonClass(generateAdapter = true)
data class InventoryItem(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val type: String,
    val quantity: Int = 1,
    val value: Long = 50L
) {
    fun displayName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
@JsonClass(generateAdapter = true)
data class LearnedTechnique(
    val techniqueId: String,
    val proficiency: Int = 10
) {
    fun masteryTier(lang: AppLanguage): String = when {
        proficiency >= 90 -> when (lang) {
            AppLanguage.ARABIC -> "متقن تماماً"
            AppLanguage.ENGLISH -> "Perfected"
            AppLanguage.CHINESE -> "登峰造极"
        }
        proficiency >= 60 -> when (lang) {
            AppLanguage.ARABIC -> "أستاذ"
            AppLanguage.ENGLISH -> "Master"
            AppLanguage.CHINESE -> "炉火纯青"
        }
        proficiency >= 30 -> when (lang) {
            AppLanguage.ARABIC -> "بارع"
            AppLanguage.ENGLISH -> "Proficient"
            AppLanguage.CHINESE -> "融会贯通"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "مبتدئ"
            AppLanguage.ENGLISH -> "Novice"
            AppLanguage.CHINESE -> "初窥门径"
        }
    }
}
@JsonClass(generateAdapter = true)
data class Achievement(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val unlockedAge: Int
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh
    }
}
@JsonClass(generateAdapter = true)
data class LifeLogEntry(
    val age: Int,
    val textEn: String,
    val textAr: String,
    val textZh: String,
    val isMilestone: Boolean = false
) {
    fun text(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> textAr
        AppLanguage.ENGLISH -> textEn
        AppLanguage.CHINESE -> textZh
    }
}
@JsonClass(generateAdapter = true)
data class BloodlineRecord(
    val generation: Int,
    val name: String,
    val birthYear: Int,
    val deathYear: Int,
    val realmLabel: String,
    val ribbon: String
)
@JsonClass(generateAdapter = true)
data class ConsequenceFlag(
    val id: String,
    val setAtAge: Int,
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val descriptionZh: String = "",
    val expiresAt: Int? = null,
    val severity: Int = 1
)
@JsonClass(generateAdapter = true)
data class Equipment(
    val weaponNameEn: String = "Wooden Practice Sword",
    val weaponNameAr: String = "سيف تدريب خشبي",
    val weaponNameZh: String = "木制练习剑",
    val weaponQuality: EquipmentQuality = EquipmentQuality.COMMON,
    val armorNameEn: String = "Cotton Robe",
    val armorNameAr: String = "رداء قطني",
    val armorNameZh: String = "粗布武袍",
    val armorQuality: EquipmentQuality = EquipmentQuality.COMMON,
    val weaponElement: RootElement? = null,
    val weaponTemperLevel: Int = 0,
    val armorTemperLevel: Int = 0
) {
    fun weaponName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> weaponNameAr
        AppLanguage.ENGLISH -> weaponNameEn
        AppLanguage.CHINESE -> weaponNameZh
    }

    fun armorName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> armorNameAr
        AppLanguage.ENGLISH -> armorNameEn
        AppLanguage.CHINESE -> armorNameZh
    }

    fun effectiveWeaponModifier(): Double =
        weaponQuality.modifier + (weaponTemperLevel.coerceIn(0, 10) * 0.04)

    fun effectiveArmorModifier(): Double =
        armorQuality.modifier + (armorTemperLevel.coerceIn(0, 10) * 0.04)
}

enum class EquipmentSlot { WEAPON, ARMOR }
data class EquipmentSpec(
    val id: String,
    val slot: EquipmentSlot,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val quality: EquipmentQuality,
    val element: RootElement? = null,
    val preferredRegion: RegionId? = null,
    val minRealmOrder: Int = 1,
    val silverCost: Long = 0L,
    val spiritStoneCost: Int = 0
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionEn
    }
}

object EquipmentCatalog {
    val allEquipment: List<EquipmentSpec> = listOf(
        // Weapons
        EquipmentSpec(
            id = "wpn_iron_jian",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Tempered Iron Jian",
            nameAr = "سيف جيان حديدي مصقول",
            nameZh = "百炼铁剑",
            descriptionEn = "Balanced double-edged sword favored by Central Plains disciples.",
            descriptionAr = "سيف متوازن ذو حدين يفضله مريدو السهول المركزية.",
            quality = EquipmentQuality.UNCOMMON,
            preferredRegion = RegionId.CENTRAL_PLAINS,
            minRealmOrder = 1,
            silverCost = 140L
        ),
        EquipmentSpec(
            id = "wpn_wudang_cloud",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Cloud-Crest Spirit Blade",
            nameAr = "نصل قمة السحاب الروحي",
            nameZh = "云巅灵剑",
            descriptionEn = "Channeled on sacred peaks to guide Wood & Wind Qi through smooth arcs.",
            descriptionAr = "نصل مصقول في القمم المقدسة لتوجيه طاقة الخشب والتشي بسلاسة.",
            quality = EquipmentQuality.RARE,
            element = RootElement.WOOD,
            preferredRegion = RegionId.MOUNTAINS,
            minRealmOrder = 2,
            silverCost = 420L,
            spiritStoneCost = 6
        ),
        EquipmentSpec(
            id = "wpn_solar_scimitar",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Blazing Dune Sabre",
            nameAr = "حسام الكثبان المشتعل",
            nameZh = "烈漠赤刀",
            descriptionEn = "Forged in desert lava vents; ignites heavy sweeping strikes.",
            descriptionAr = "مطروق في صدوع الحمم الصحراوية؛ يشعل الضربات الكاسحة بالنار.",
            quality = EquipmentQuality.RARE,
            element = RootElement.FIRE,
            preferredRegion = RegionId.DESERTS,
            minRealmOrder = 2,
            silverCost = 460L,
            spiritStoneCost = 8
        ),
        EquipmentSpec(
            id = "wpn_frost_halberd",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Glacial Sovereign Spear",
            nameAr = "رمح الصقيع الشمالي",
            nameZh = "玄冰寒枪",
            descriptionEn = "Condensed from thousand-year northern permafrost.",
            descriptionAr = "رمح متكثف من جليد الشمال الأبدي يبطئ هجمات الخصوم.",
            quality = EquipmentQuality.RARE,
            element = RootElement.ICE,
            preferredRegion = RegionId.COLD_LANDS,
            minRealmOrder = 2,
            silverCost = 480L,
            spiritStoneCost = 8
        ),
        EquipmentSpec(
            id = "wpn_tidal_trident",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Abyssal Tide Fan",
            nameAr = "مروحة المد العميق",
            nameZh = "沧澜灵扇",
            descriptionEn = "Woven from sea-serpent ribs; redirects incoming force with Water Qi.",
            descriptionAr = "منسوجة من أضلاع تنين البحر؛ تعكس القوة بطاقة الماء.",
            quality = EquipmentQuality.LEGENDARY,
            element = RootElement.WATER,
            preferredRegion = RegionId.COASTS,
            minRealmOrder = 3,
            silverCost = 900L,
            spiritStoneCost = 18
        ),
        EquipmentSpec(
            id = "wpn_verdant_bow",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Misty Serpent Fang Dagger",
            nameAr = "خنجر ناب الضباب السام",
            nameZh = "幽瘴毒刃",
            descriptionEn = "Silent woodland spirit weapon drenched in dense Forest Qi.",
            descriptionAr = "سلاح خفي من الأحراش الضبابية مشبع بتشي الغابات العميقة.",
            quality = EquipmentQuality.LEGENDARY,
            element = RootElement.WOOD,
            preferredRegion = RegionId.FORESTS,
            minRealmOrder = 3,
            silverCost = 950L,
            spiritStoneCost = 20
        ),
        EquipmentSpec(
            id = "wpn_azure_dragon_sword",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Eastern Azure Dragon Sword",
            nameAr = "سيف التنين اللازوردي الشرقي",
            nameZh = "东灵青龙剑",
            descriptionEn = "Flying spirit sword refined in the Eastern Spirit Continent.",
            descriptionAr = "سيف طائر روحي صُقل في أوردة التنين بقارة الروح الشرقية.",
            quality = EquipmentQuality.HEAVEN,
            element = RootElement.LIGHTNING,
            preferredRegion = RegionId.EASTERN_SPIRIT_CONTINENT,
            minRealmOrder = 4,
            silverCost = 2200L,
            spiritStoneCost = 45
        ),
        EquipmentSpec(
            id = "wpn_demon_sea_halberd",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Star-Splitting Demon Halberd",
            nameAr = "مطرد النجوم الشيطاني",
            nameZh = "裂星魔戟",
            descriptionEn = "Drank abyssal vortexes in the Abyssal Demon Sea to shatter护-shields.",
            descriptionAr = "تشرّب دوامات بحر الشياطين السحيق لتحطيم الدفاعات الروحية.",
            quality = EquipmentQuality.HEAVEN,
            element = RootElement.DARK,
            preferredRegion = RegionId.ABYSSAL_DEMON_SEA,
            minRealmOrder = 5,
            silverCost = 3400L,
            spiritStoneCost = 70
        ),
        EquipmentSpec(
            id = "wpn_immortal_star_sword",
            slot = EquipmentSlot.WEAPON,
            nameEn = "Nine-Heavens Starlight Blade",
            nameAr = "سيف ضوء النجوم التسعة",
            nameZh = "九天星河剑",
            descriptionEn = "Immortal relic resonating with celestial laws of the Immortal Sky Dominion.",
            descriptionAr = "أثر خالد يتناغم مع قوانين السماوات التسع في قبة السماء الخالدة.",
            quality = EquipmentQuality.IMMORTAL,
            element = RootElement.METAL,
            preferredRegion = RegionId.IMMORTAL_SKY_DOMINION,
            minRealmOrder = 7,
            silverCost = 6500L,
            spiritStoneCost = 140
        ),
        // Armor
        EquipmentSpec(
            id = "arm_leather_guard",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Reinforced Guard Brigandine",
            nameAr = "درع حرس القوافل المبطن",
            nameZh = "护镖皮甲",
            descriptionEn = "Reliable leather and bronze plate worn by escort masters.",
            descriptionAr = "درع جلدي مدعم بالبرونز يرتديه حراس القوافل.",
            quality = EquipmentQuality.UNCOMMON,
            preferredRegion = RegionId.CENTRAL_PLAINS,
            minRealmOrder = 1,
            silverCost = 130L
        ),
        EquipmentSpec(
            id = "arm_cloud_silk_robe",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Wudang Cloud-Silk Vestment",
            nameAr = "رداء حرير الغيوم الروحي",
            nameZh = "流云灵袍",
            descriptionEn = "Woven from spirit silkworm threads that soften impact.",
            descriptionAr = "منسوج من خيوط دود القز الروحي لامتصاص الضربات.",
            quality = EquipmentQuality.RARE,
            element = RootElement.WOOD,
            preferredRegion = RegionId.MOUNTAINS,
            minRealmOrder = 2,
            silverCost = 400L,
            spiritStoneCost = 6
        ),
        EquipmentSpec(
            id = "arm_ice_lotus_mantle",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Glacial Jade Scale Armor",
            nameAr = "درع قشور اليشم الجليدي",
            nameZh = "寒玉鳞甲",
            descriptionEn = "Reflects heat and sharp Qi strikes across frozen wastes.",
            descriptionAr = "يعكس الحرارة وضربات التشي الحادة في السهوب المتجمدة.",
            quality = EquipmentQuality.RARE,
            element = RootElement.ICE,
            preferredRegion = RegionId.COLD_LANDS,
            minRealmOrder = 2,
            silverCost = 460L,
            spiritStoneCost = 8
        ),
        EquipmentSpec(
            id = "arm_sand_gold_mail",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Sunfire Silk Coat",
            nameAr = "معطف شمس الصحراء الذهبي",
            nameZh = "炽金沙衣",
            descriptionEn = "Light desert scale-mail resisting fire and poison.",
            descriptionAr = "دروع خفيفة من الصحراء الغربية تقاوم النار والسموم.",
            quality = EquipmentQuality.LEGENDARY,
            element = RootElement.EARTH,
            preferredRegion = RegionId.DESERTS,
            minRealmOrder = 3,
            silverCost = 880L,
            spiritStoneCost = 18
        ),
        EquipmentSpec(
            id = "arm_south_phoenix_robe",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Vermilion Sanctuary Mantle",
            nameAr = "عباءة العنقاء السماوية",
            nameZh = "天南朱雀氅",
            descriptionEn = "Heaven-grade sacred vestment from Heavenly South Expanse.",
            descriptionAr = "رداء سماوي نادر من أراضي الجنوب السماوي يجدد الهالة الواقية.",
            quality = EquipmentQuality.HEAVEN,
            element = RootElement.FIRE,
            preferredRegion = RegionId.HEAVENLY_SOUTH_EXPANSE,
            minRealmOrder = 4,
            silverCost = 2300L,
            spiritStoneCost = 45
        ),
        EquipmentSpec(
            id = "arm_immortal_dao_vestment",
            slot = EquipmentSlot.ARMOR,
            nameEn = "Dao-Law Astral Robe",
            nameAr = "رداء قوانين الداو الخالد",
            nameZh = "九霄道纹仙衣",
            descriptionEn = "Immortal garment engraved with spatial formation runes.",
            descriptionAr = "رداء خالد منقوش برموز الفضاء السماوي لصد المحن الكبرى.",
            quality = EquipmentQuality.IMMORTAL,
            element = RootElement.VOID,
            preferredRegion = RegionId.IMMORTAL_SKY_DOMINION,
            minRealmOrder = 7,
            silverCost = 6200L,
            spiritStoneCost = 135
        )
    )

    fun byId(id: String): EquipmentSpec? = allEquipment.find { it.id == id }

    fun availableForRegionAndRealm(region: RegionId, realmOrder: Int): List<EquipmentSpec> =
        allEquipment.filter { spec ->
            (spec.preferredRegion == null || spec.preferredRegion == region || realmOrder >= spec.minRealmOrder)
        }.sortedWith(compareByDescending<EquipmentSpec> { it.preferredRegion == region }.thenBy { it.minRealmOrder })
}
@JsonClass(generateAdapter = true)
data class Character(
    val id: String,
    val name: String,
    val gender: Gender,
    val birthYear: Int,
    val currentAge: Int,
    val maxAge: Int = 85,
    val seed: Long,
    val generation: Int = 1,
    val heirOf: String? = null,
    val stats: Stats = Stats(),
    val traits: List<Trait> = emptyList(),
    val cultivation: Cultivation = Cultivation(),
    val location: Location = Location(),
    val sectId: String? = null,
    val sectRankIndex: Int = 0,
    val relationships: List<NpcRelationship> = emptyList(),
    val techniques: List<LearnedTechnique> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val propertyValue: Long = 0L,
    val debt: Long = 0L,
    val careerTitleEn: String? = null,
    val careerTitleAr: String? = null,
    val careerTitleZh: String? = null,
    val careerSalary: Long = 0L,
    val bounty: Long = 0L,
    val prisonYearsLeft: Int = 0,
    val trainedThisYear: Boolean = false,
    val studiedThisYear: Boolean = false,
    val equipment: Equipment = Equipment(),
    val consequenceFlags: List<ConsequenceFlag> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val ribbons: List<String> = emptyList(),
    val flags: Set<String> = emptySet(),
    val activityCooldowns: Map<String, Int> = emptyMap(),
    val lifeLog: List<LifeLogEntry> = emptyList(),
    val bloodlineHistory: List<BloodlineRecord> = emptyList(),
    val isAlive: Boolean = true,
    val causeOfDeath: String? = null,
    val mourningYearsLeft: Int = 0,
    val expansion: CharacterExpansionState = CharacterExpansionState()
)
