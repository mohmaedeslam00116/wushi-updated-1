package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
enum class ParticipantStatus {
    ALIVE,
    DEAD,
    ABSENT,
    ALLY,
    ENEMY,
    CAPTURED,
    WITHDRAWN
}

@JsonClass(generateAdapter = true)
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
