package com.example.data.model

import com.squareup.moshi.JsonClass
@JsonClass(generateAdapter = true)
data class InteractionRecord(
    val age: Int,
    val summaryEn: String,
    val summaryAr: String,
    val summaryZh: String,
    val delta: Int
) {
    fun summary(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> summaryAr
        AppLanguage.ENGLISH -> summaryEn
        AppLanguage.CHINESE -> summaryZh
    }
}
@JsonClass(generateAdapter = true)
data class NpcRelationship(
    val npcId: String,
    val name: String,
    val gender: Gender,
    val age: Int,
    val type: RelationshipType,
    val meter: Int,
    val courtshipProgress: Int = 0,
    val isEngaged: Boolean = false,
    val isAlive: Boolean = true,
    val lastInteractionAge: Int = 0,
    val goal: String = "cultivation",
    val traits: List<Trait> = emptyList(),
    val cultivationRealm: Realm = Realm.QI_CONDENSATION,
    val sectId: String? = null,
    val neglectedYears: Int = 0,
    val history: List<InteractionRecord> = emptyList()
) {
    fun meterTier(lang: AppLanguage): String = when {
        meter <= -50 -> when (lang) {
            AppLanguage.ARABIC -> "عدائي"
            AppLanguage.ENGLISH -> "Hostile"
            AppLanguage.CHINESE -> "敌对"
        }
        meter <= -10 -> when (lang) {
            AppLanguage.ARABIC -> "بارد"
            AppLanguage.ENGLISH -> "Cold"
            AppLanguage.CHINESE -> "冷淡"
        }
        meter < 10 -> when (lang) {
            AppLanguage.ARABIC -> "محايد"
            AppLanguage.ENGLISH -> "Neutral"
            AppLanguage.CHINESE -> "中立"
        }
        meter < 50 -> when (lang) {
            AppLanguage.ARABIC -> "دافئ"
            AppLanguage.ENGLISH -> "Warm"
            AppLanguage.CHINESE -> "友好"
        }
        meter < 90 -> when (lang) {
            AppLanguage.ARABIC -> "مقرّب"
            AppLanguage.ENGLISH -> "Close"
            AppLanguage.CHINESE -> "亲密"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "مخلص"
            AppLanguage.ENGLISH -> "Devoted"
            AppLanguage.CHINESE -> "生死之交"
        }
    }
}

sealed class InteractionAction {
    data class SpendTime(val amount: Int = 10) : InteractionAction()
    data class Gift(val value: Long = 50L) : InteractionAction()
    data object Compliment : InteractionAction()
    data class Argue(val severity: Int = 2) : InteractionAction()
    data class Apologize(val wasWronged: Boolean = false) : InteractionAction()
    data object Betray : InteractionAction()
    data object Save : InteractionAction()
    data class Teach(val techniqueName: String) : InteractionAction()
    data class Learn(val techniqueName: String) : InteractionAction()
    data object Marry : InteractionAction()
    data object Divorce : InteractionAction()
    data object ExplainGossip : InteractionAction()
}
@JsonClass(generateAdapter = true)
data class LocationInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
@JsonClass(generateAdapter = true)
data class RegionInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val locations: List<LocationInfo>,
    val dangerLevel: Int,
    val travelCost: Long,
    val travelYears: Int,
    val specialty: String,
    val specialtyAr: String,
    val requiredRealmOrder: Int = 1,
    val isOuterContinent: Boolean = false,
    val specialResourcesHintEn: String = "",
    val specialResourcesHintAr: String = "",
    val localThreatEn: String = "",
    val localThreatAr: String = ""
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionZh
    }
}
@JsonClass(generateAdapter = true)
data class SectInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val type: String,
    val location: String,
    val region: String,
    val specialtyEn: String,
    val specialtyAr: String,
    val specialtyZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val minAge: Int,
    val minReputation: Int,
    val femaleOnly: Boolean,
    val stipend: Long,
    val reputationBonus: Int,
    val ranks: List<String>,
    val ranksAr: List<String>,
    val ranksZh: List<String>,
    val obligations: List<String>,
    val allies: List<String>,
    val enemies: List<String>
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionZh
    }

    fun rankLabel(index: Int, lang: AppLanguage): String {
        val list = when (lang) {
            AppLanguage.ARABIC -> ranksAr
            AppLanguage.ENGLISH -> ranks
            AppLanguage.CHINESE -> ranksZh
        }
        return list.getOrElse(index.coerceIn(0, (list.size - 1).coerceAtLeast(0))) { "" }
    }

    fun isRighteousSect(): Boolean =
        type.startsWith("orthodox", ignoreCase = true) || type.equals("RIGHTEOUS", ignoreCase = true)
}

enum class CombatStatusEffect(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val damagePerTurn: Int,
    val isControl: Boolean,
    val isShield: Boolean = false
) {
    BLEED("Bleed", "نزيف", "流血", 8, false),
    BURN("Burn", "حرق", "灼烧", 10, false),
    FREEZE("Freeze", "تجميد", "冰冻", 4, true),
    STUN("Stun", "صعق", "麻痹", 3, true),
    POISON("Poison", "سم", "中毒", 9, false),
    SHIELD("Spirit Shield", "درع روحي", "护体灵盾", 0, false, isShield = true);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.CHINESE -> labelZh
    }
}
@JsonClass(generateAdapter = true)
data class TechniqueInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val category: String,
    val style: String,
    val power: Int,
    val qiCost: Int,
    val minQi: Int,
    val minSmarts: Int,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val combos: List<String> = emptyList(),
    val buff: String? = null,
    val debuff: String? = null,
    val rarity: TalentRarity = TalentRarity.MORTAL,
    val isSecret: Boolean = false,
    val dodgeBonus: Double = 0.0,
    val statusEffect: CombatStatusEffect? = null,
    val statusChance: Double = 0.0,
    val statusDuration: Int = 2,
    val requiredWeaponType: String? = null
) {
    fun isSupportOrDefense(): Boolean = category == "MOVEMENT" || category == "DEFENSE"
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionZh
    }
}
@JsonClass(generateAdapter = true)
data class ActivityInfo(
    val id: String,
    val category: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val minAge: Int,
    val wealthCost: Long,
    val qiCost: Int,
    val yearsCost: Int,
    val cooldown: Int,
    val qiDelta: Int,
    val healthDelta: Int,
    val smartsDelta: Int,
    val looksDelta: Int,
    val reputationDelta: Int,
    val karmaDelta: Int,
    val wealthDelta: Long,
    val charismaDelta: Int,
    val comprehensionDelta: Int,
    val cultivationProgressDelta: Int,
    val rewardItem: String? = null,
    val triggersCombat: Boolean = false,
    val triggersTournament: Boolean = false,
    val propertyDelta: Long = 0L,
    val debtPayAmount: Long = 0L,
    val clearsDeviation: Boolean = false,
    val upgradeWeaponQuality: String? = null,
    val upgradeArmorQuality: String? = null
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionZh
    }
}
@JsonClass(generateAdapter = true)
data class CombatEncounterInfo(
    val id: String,
    val type: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val power: Int,
    val health: Int,
    val qi: Int,
    val bribeCost: Long,
    val rewardWealth: Long,
    val rewardReputation: Int
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }
}
@JsonClass(generateAdapter = true)
data class GossipItem(
    val id: String,
    val characterId: String,
    val contentEn: String,
    val contentAr: String,
    val contentZh: String,
    val type: GossipType,
    val sentiment: GossipSentiment,
    val originCity: String,
    val spreadCount: Int,
    val createdAge: Int
) {
    fun content(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> contentAr
        AppLanguage.ENGLISH -> contentEn
        AppLanguage.CHINESE -> contentZh
    }
}

sealed class CombatResult {
    data class Hit(val damage: Int, val isCritical: Boolean, val qiSpent: Int, val isCombo: Boolean) : CombatResult()
    data class Miss(val qiSpent: Int) : CombatResult()
    data class Failed(val reason: String) : CombatResult()
}
data class CombatSession(
    val enemyNameEn: String,
    val enemyNameAr: String,
    val enemyNameZh: String,
    val enemyMaxHealth: Int,
    val enemyHealth: Int,
    val enemyPower: Int,
    val enemyQi: Int,
    val bribeCost: Long,
    val rewardWealth: Long,
    val rewardReputation: Int,
    val isTournament: Boolean = false,
    val tournamentType: String? = null,
    val tournamentId: String? = null,
    val tournamentRivalIds: List<String> = emptyList(),
    val tournamentRound: Int = 1,
    val tournamentTotalRounds: Int = 1,
    val terrain: TerrainType = TerrainType.CITY,
    val enemyRealmOrder: Int = 1,
    val tournamentBracketNames: List<String> = emptyList(),
    val tournamentMatchesLog: List<String> = emptyList(),
    val activeModifiersSummary: String = "",
    val lastTechniqueId: String? = null,
    val logs: List<String> = emptyList(),
    val isFinished: Boolean = false,
    val playerWon: Boolean? = null,
    val enemyStatuses: Map<String, Int> = emptyMap(),
    val playerShieldTurns: Int = 0,
    val playerDodgeBonusTurns: Int = 0,
    val playerExtraDodge: Double = 0.0,
    val isLethal: Boolean = false,
    val playerInitiatedHostility: Boolean = false,
    val opponentSufferedPain: Boolean = false,
    val isFriendlyOrTournament: Boolean = false,
    val witnessesCount: Int = 0,
    val npcKillEvaluationReasonAr: String = "",
    val npcKillEvaluationReasonEn: String = "",
    val enemyNextSkillNameAr: String = "",
    val enemyNextSkillNameEn: String = "",
    val deliberateMistakesMade: Int = 0,
    val enemyId: String? = null
) {
    fun enemyName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> enemyNameAr
        AppLanguage.ENGLISH -> enemyNameEn
        AppLanguage.CHINESE -> enemyNameZh
    }
}
data class BreakthroughResult(
    val success: Boolean,
    val newCultivation: Cultivation,
    val deviation: QiDeviationSeverity,
    val healthDelta: Int,
    val summaryEn: String,
    val summaryAr: String,
    val summaryZh: String
)
data class InheritanceSummary(
    val grossWealth: Long,
    val wealthTax: Long,
    val netWealth: Long,
    val grossProperty: Long,
    val propertyTax: Long,
    val netProperty: Long,
    val inheritedReputation: Int,
    val inheritedTechniquesCount: Int
)
