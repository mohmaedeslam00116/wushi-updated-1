package com.example.data.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

@Immutable
@JsonClass(generateAdapter = true)
data class Stats(
    val qi: Int = 15,
    val health: Int = 85,
    val smarts: Int = 50,
    val looks: Int = 50,
    val reputation: Int = 5,
    val karma: Int = 0,
    val wealth: Long = 100L,
    val charisma: Int = 45
) {
    fun clamped(): Stats = copy(
        qi = qi.coerceIn(0, 100),
        health = health.coerceIn(0, 100),
        smarts = smarts.coerceIn(0, 100),
        looks = looks.coerceIn(0, 100),
        reputation = reputation.coerceIn(0, 100),
        karma = karma.coerceIn(-100, 100),
        wealth = wealth.coerceAtLeast(0L),
        charisma = charisma.coerceIn(0, 100)
    )
}

@Immutable
@JsonClass(generateAdapter = true)
data class Cultivation(
    val dao: Dao = Dao.MARTIAL,
    val realm: Realm = Realm.BLOOD_CIRCULATION,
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

@Immutable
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

@Immutable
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

@Immutable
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

@Immutable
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

@Immutable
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

@Immutable
@JsonClass(generateAdapter = true)
data class BloodlineRecord(
    val generation: Int,
    val name: String,
    val birthYear: Int,
    val deathYear: Int,
    val realmLabel: String,
    val ribbon: String
)

@Immutable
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

@Immutable
@JsonClass(generateAdapter = true)
data class Equipment(
    val weaponNameEn: String = "Wooden Practice Sword",
    val weaponNameAr: String = "سيف تدريب خشبي",
    val weaponNameZh: String = "木制练习剑",
    val weaponQuality: EquipmentQuality = EquipmentQuality.COMMON,
    val armorNameEn: String = "Cotton Robe",
    val armorNameAr: String = "رداء قطني",
    val armorNameZh: String = "粗布武袍",
    val armorQuality: EquipmentQuality = EquipmentQuality.COMMON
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
}

@Immutable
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
    val mourningYearsLeft: Int = 0
)
