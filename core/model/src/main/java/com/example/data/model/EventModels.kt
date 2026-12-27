package com.example.data.model

import com.squareup.moshi.JsonClass
@JsonClass(generateAdapter = true)
data class EventConditions(
    val minQi: Int? = null,
    val maxQi: Int? = null,
    val minHealth: Int? = null,
    val maxHealth: Int? = null,
    val minSmarts: Int? = null,
    val minReputation: Int? = null,
    val minKarma: Int? = null,
    val maxKarma: Int? = null,
    val requiredRegion: String? = null,
    val requiredSect: String? = null,
    val requiredFlag: String? = null,
    val forbiddenFlag: String? = null
)
@JsonClass(generateAdapter = true)
data class EventConsequences(
    val qi: Int = 0,
    val health: Int = 0,
    val smarts: Int = 0,
    val looks: Int = 0,
    val reputation: Int = 0,
    val karma: Int = 0,
    val wealth: Long = 0L,
    val charisma: Int = 0,
    val comprehension: Int = 0,
    val cultivationProgress: Int = 0,
    val addFlags: List<String> = emptyList(),
    val addItems: List<String> = emptyList(),
    val relationshipDelta: Int = 0,
    val relationshipType: String? = null,
    val learnTechniqueId: String? = null,
    val triggerCombatEncounterId: String? = null,
    val bountyDelta: Long = 0L,
    val prisonYears: Int = 0,
    val consequenceSeverity: Int = 1,
    val expiresInYears: Int? = null,
    val outcomeEn: String? = null,
    val outcomeAr: String? = null,
    // Additive with default: old JSON packs and old pending-event snapshots
    // in saves (which lack this field) still parse via Moshi defaults.
    val outcomeZh: String? = null
) {
    fun outcome(lang: AppLanguage): String? = when (lang) {
        AppLanguage.ARABIC -> outcomeAr
        AppLanguage.ENGLISH -> outcomeEn
        AppLanguage.CHINESE -> outcomeZh
    }?.takeIf { it.isNotBlank() }
}
@JsonClass(generateAdapter = true)
data class EventChoice(
    val textEn: String,
    val textAr: String,
    val textZh: String,
    val minQi: Int? = null,
    val minSmarts: Int? = null,
    val minHealth: Int? = null,
    val minWealth: Long? = null,
    val chance: Double = 1.0,
    val successConsequences: EventConsequences = EventConsequences(),
    val failureConsequences: EventConsequences = EventConsequences(),
    val statCheckType: AscensionStatType? = null,
    val statCheckThreshold: Int? = null,
    val hideRequirementsInUi: Boolean = false
) {
    fun text(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> textAr
        AppLanguage.ENGLISH -> textEn
        AppLanguage.CHINESE -> textZh
    }
}
@JsonClass(generateAdapter = true)
data class GameEvent(
    val id: String,
    val category: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val minAge: Int,
    val maxAge: Int,
    val conditions: EventConditions = EventConditions(),
    val choices: List<EventChoice> = emptyList(),
    /** Event id queued when a choice succeeds. */
    val followUp: String? = null,
    /** Event id queued when a choice fails. Additive; old JSON defaults null. */
    val followUpOnFailure: String? = null
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.ENGLISH -> descriptionEn
        AppLanguage.CHINESE -> descriptionZh
    }
}
data class EventResult(
    val event: GameEvent,
    val choice: EventChoice,
    val isSuccess: Boolean,
    val applied: EventConsequences,
    val followUpEventId: String? = null,
    val triggeredCombatId: String? = null
)
