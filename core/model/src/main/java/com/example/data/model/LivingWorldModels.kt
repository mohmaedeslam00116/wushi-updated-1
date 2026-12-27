package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * Living World layer (story overhaul 2026-12-26).
 *
 * The old event system rolled a fresh random event every year with no memory:
 * a choice made at 16 never came back at 30. This state gives the world a
 * memory that survives in the save:
 *
 *  - [EchoThread]: a causal chain. Resolving stage N schedules stage N+1 a
 *    few years later, carrying the branch the player picked.
 *  - [Rumor]: a story about the player that spreads city to city and
 *    distorts as it travels; high spread + distortion can force a crisis.
 *  - [SectStanding]: slow politics. Every sect remembers how the player
 *    treated it; standing drifts toward neutral unless fed by actions.
 *  - [Obligation]: long-term debts, favors and grudges that mature and
 *    demand settlement years later.
 *  - [WorldNewsItem]: curated headlines (max one surfaced per year) instead
 *    of a random flood.
 *
 * Everything has safe defaults so old saves load unchanged (Moshi fills
 * missing fields from defaults). Caps are enforced by the engine so a
 * 200-year life cannot bloat the save.
 */

enum class EchoBranch { KIND, CRUEL, CUNNING, NEUTRAL }

@JsonClass(generateAdapter = true)
data class EchoThread(
    val chainId: String,
    val stage: Int = 0,
    val branch: EchoBranch = EchoBranch.NEUTRAL,
    val dueAge: Int,
    val originAge: Int,
    val npcName: String = "",
    val resolved: Boolean = false
)

enum class RumorTone { HEROIC, SCANDALOUS, TERRIFYING, RIDICULOUS }

@JsonClass(generateAdapter = true)
data class Rumor(
    val id: String,
    val topicId: String,
    val tone: RumorTone = RumorTone.HEROIC,
    /** 0..100 — how many cities repeat it. */
    val spread: Int = 10,
    /** 0..100 — how far the told version is from the truth. */
    val distortion: Int = 0,
    val bornAge: Int,
    val lastSpreadAge: Int = bornAge,
    val confronted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SectStanding(
    val sectId: String,
    /** -100 (blood feud) .. +100 (sworn ally). */
    val standing: Int = 0,
    val lastChangeAge: Int = 0,
    val memoryEn: String = "",
    val memoryAr: String = "",
    val memoryZh: String = ""
)

enum class ObligationKind { DEBT_OWED_BY_PLAYER, FAVOR_OWED_TO_PLAYER, GRUDGE_AGAINST_PLAYER, OATH }

@JsonClass(generateAdapter = true)
data class Obligation(
    val id: String,
    val kind: ObligationKind,
    val npcName: String,
    val amount: Long = 0L,
    val createdAge: Int,
    val dueAge: Int,
    val settled: Boolean = false,
    val noteEn: String = "",
    val noteAr: String = "",
    val noteZh: String = ""
)

@JsonClass(generateAdapter = true)
data class WorldNewsItem(
    val id: String,
    val age: Int,
    val headlineEn: String,
    val headlineAr: String,
    val headlineZh: String,
    /** 1 = tavern talk, 3 = shakes the Jianghu. Only the top item surfaces. */
    val importance: Int = 1
) {
    fun headline(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> headlineAr
        AppLanguage.ENGLISH -> headlineEn
        AppLanguage.CHINESE -> headlineZh
    }
}

@JsonClass(generateAdapter = true)
data class LivingWorldState(
    val echoes: List<EchoThread> = emptyList(),
    val rumors: List<Rumor> = emptyList(),
    val sectStandings: List<SectStanding> = emptyList(),
    val obligations: List<Obligation> = emptyList(),
    val newsArchive: List<WorldNewsItem> = emptyList(),
    /** chainId -> age it last fired, for near-repeat prevention. */
    val chainCooldowns: Map<String, Int> = emptyMap(),
    val lastMajorEventAge: Int = -100,
    val totalEchoesResolved: Int = 0
) {
    companion object {
        const val MAX_ECHOES = 12
        const val MAX_RUMORS = 6
        const val MAX_OBLIGATIONS = 10
        const val MAX_NEWS = 24
        /** Minimum years between two forced major living-world events. */
        const val MAJOR_EVENT_GAP_YEARS = 2
    }
}
