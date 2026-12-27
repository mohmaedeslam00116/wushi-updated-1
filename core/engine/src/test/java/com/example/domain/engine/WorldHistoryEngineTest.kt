package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.EraKind
import com.example.data.model.EraState
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.RegionId
import com.example.data.model.WorldHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP-C world history: append stamping / dedupe, importance-first
 * prune at the cap (importance 3 permanent, then 2, then 1 —
 * the AiSanitizer rule), chronicle seeding only when empty and
 * only importance 3, and the query helpers.
 */
class WorldHistoryEngineTest {

    private fun hero(ai: AiCoreState, age: Int = 30): Character {
        val base = Character(
            id = "history_hero", name = "مؤرخ العالم",
            gender = Gender.MALE, birthYear = 1000, currentAge = age,
            maxAge = 400, seed = 555L,
            location = Location(region = RegionId.JADE_ARCHIPELAGO),
            sectId = "sect_hero"
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun entry(
        age: Int,
        importance: Int = 1,
        kind: String = "NEWS",
        textEn: String = "entry-$age-$importance",
        eraKind: String = ""
    ): WorldHistoryEntry = WorldHistoryEntry(
        age = age,
        kind = kind,
        regionId = "COASTS",
        actorId = "sect_a",
        eraKind = eraKind,
        textEn = textEn,
        textAr = "خبر $age",
        textZh = "消息$age",
        importance = importance
    )

    private fun heroInEra(kind: EraKind): Character = hero(
        AiCoreState(
            era = EraState(
                kind = kind.name, startedAge = 0, endsAge = 50,
                nameSeed = 1
            )
        )
    )

    // ------------------------------------------------------------- append

    @Test
    fun appendStampsBlankEraKindFromCurrentEra() {
        val result = WorldHistoryEngine.append(
            heroInEra(EraKind.TURMOIL), entry(age = 30, importance = 2)
        )
        val stored = result.expansion.ai.worldHistory.single()
        assertEquals(EraKind.TURMOIL.name, stored.eraKind)
        assertEquals(2, stored.importance)
    }

    @Test
    fun appendKeepsExplicitEraKindAndClampsImportance() {
        val result = WorldHistoryEngine.append(
            heroInEra(EraKind.TURMOIL),
            entry(age = 30, importance = 9, eraKind = "PROSPERITY")
        )
        val stored = result.expansion.ai.worldHistory.single()
        assertEquals("PROSPERITY", stored.eraKind)
        assertEquals(3, stored.importance)
    }

    @Test
    fun appendDedupesIdenticalEntry() {
        var character = heroInEra(EraKind.PROSPERITY)
        character = WorldHistoryEngine.append(character, entry(age = 30))
        character = WorldHistoryEngine.append(character, entry(age = 30))
        assertEquals(1, character.expansion.ai.worldHistory.size)
        // Same moment but a different line is a different entry.
        character = WorldHistoryEngine.append(
            character, entry(age = 30, textEn = "another line")
        )
        assertEquals(2, character.expansion.ai.worldHistory.size)
    }

    @Test
    fun appendDropsTextlessEntry() {
        val blank = WorldHistoryEntry(
            age = 30, kind = "SILENT", importance = 3
        )
        val result = WorldHistoryEngine.append(
            heroInEra(EraKind.PROSPERITY), blank
        )
        assertTrue(result.expansion.ai.worldHistory.isEmpty())
    }

    @Test
    fun appendAllDedupesWithinBatchAndAgainstHistory() {
        var character = heroInEra(EraKind.RECOVERY)
        character = WorldHistoryEngine.append(character, entry(age = 10))
        character = WorldHistoryEngine.appendAll(
            character,
            listOf(
                entry(age = 10),
                entry(age = 11),
                entry(age = 11),
                entry(age = 12, importance = 3)
            )
        )
        val history = character.expansion.ai.worldHistory
        assertEquals(listOf(10, 11, 12), history.map { it.age })
        assertTrue(history.all { it.eraKind == "RECOVERY" })
    }

    // ------------------------------------------------------------- prune

    @Test
    fun pruneKeepsImportance3AtCap() {
        // 20 permanent old lines + 150 local lines over the cap:
        // every importance-3 line survives, newest talk fills rest.
        val permanent = (1..20).map { entry(age = it, importance = 3) }
        val talk = (21..170).map { entry(age = it, importance = 1) }
        val result = WorldHistoryEngine.appendAll(
            heroInEra(EraKind.PROSPERITY), permanent + talk
        )
        val history = result.expansion.ai.worldHistory
        assertEquals(AiTuning.MAX_WORLD_HISTORY, history.size)
        assertEquals(
            permanent.map { it.textEn }.toSet(),
            history.filter { it.importance == 3 }
                .map { it.textEn }.toSet()
        )
        // Oldest talk evicted first: ages 21..30 gone, 170 kept.
        val keptAges = history.map { it.age }.toSet()
        assertTrue((21..30).none { it in keptAges })
        assertTrue(170 in keptAges)
        // Chronological order out.
        assertEquals(history.map { it.age }.sorted(), history.map { it.age })
    }

    @Test
    fun pruneKeepsImportance2AheadOfImportance1() {
        val regional = (1..100).map { entry(age = it, importance = 2) }
        val talk = (101..200).map { entry(age = it, importance = 1) }
        val pruned = WorldHistoryEngine.prune(regional + talk)
        assertEquals(AiTuning.MAX_WORLD_HISTORY, pruned.size)
        assertEquals(100, pruned.count { it.importance == 2 })
        assertEquals(60, pruned.count { it.importance == 1 })
        // The surviving talk is the newest 60.
        assertEquals(
            (141..200).toSet(),
            pruned.filter { it.importance == 1 }.map { it.age }.toSet()
        )
    }

    @Test
    fun appendingTalkNeverEvictsPermanentHistory() {
        var character = heroInEra(EraKind.TURMOIL)
        character = WorldHistoryEngine.appendAll(
            character,
            (1..AiTuning.MAX_WORLD_HISTORY).map {
                entry(age = it, importance = 3)
            }
        )
        character = WorldHistoryEngine.append(
            character, entry(age = 999, importance = 1)
        )
        val history = character.expansion.ai.worldHistory
        assertEquals(AiTuning.MAX_WORLD_HISTORY, history.size)
        assertTrue(history.all { it.importance == 3 })
        assertTrue(history.none { it.age == 999 })
    }

    // ------------------------------------------------------------- seeding

    @Test
    fun seedFromChronicleImportsOnlyImportance3() {
        val ai = AiCoreState(
            era = EraState(
                kind = "STAGNATION", startedAge = 0, endsAge = 50
            ),
            chronicle = listOf(
                ChronicleEntry(
                    age = 20, kind = "SECT_WAR", actorId = "sect_a",
                    textEn = "War shook the coast.",
                    textAr = "هزّت الحرب الساحل.",
                    textZh = "战火震动海岸。", importance = 3
                ),
                ChronicleEntry(
                    age = 22, kind = "DEED", actorId = "player",
                    textEn = "A notable deed.",
                    textAr = "فعل بارز.", textZh = "壮举。",
                    importance = 2
                ),
                ChronicleEntry(
                    age = 25, kind = "REVENGE", actorId = "npc_1",
                    textEn = "Revenge taken.",
                    textAr = "تحقق الانتقام.", textZh = "复仇得逞。",
                    importance = 3
                ),
                ChronicleEntry(
                    age = 26, kind = "TALK", actorId = "",
                    textEn = "Tavern talk.",
                    textAr = "حديث حانة.", textZh = "酒馆闲话。",
                    importance = 1
                )
            )
        )
        val seeded = WorldHistoryEngine.seedFromChronicle(hero(ai))
        val history = seeded.expansion.ai.worldHistory
        assertEquals(listOf(20, 25), history.map { it.age })
        assertEquals(listOf("SECT_WAR", "REVENGE"), history.map { it.kind })
        assertTrue(history.all { it.importance == 3 })
        assertTrue(history.all { it.eraKind == "STAGNATION" })
        assertEquals("sect_a", history.first().actorId)
    }

    @Test
    fun seedFromChronicleOnlyWhenWorldHistoryEmpty() {
        val ai = AiCoreState(
            era = EraState(
                kind = "PROSPERITY", startedAge = 0, endsAge = 50
            ),
            chronicle = listOf(
                ChronicleEntry(
                    age = 20, kind = "SECT_WAR", actorId = "sect_a",
                    textEn = "War shook the coast.",
                    textAr = "هزّت الحرب الساحل.",
                    textZh = "战火震动海岸。", importance = 3
                )
            ),
            worldHistory = listOf(
                entry(age = 28, importance = 2, eraKind = "PROSPERITY")
            )
        )
        val result = WorldHistoryEngine.seedFromChronicle(hero(ai))
        assertEquals(1, result.expansion.ai.worldHistory.size)
        assertEquals(28, result.expansion.ai.worldHistory.single().age)
    }

    @Test
    fun seedFromChronicleWithNoMajorEntriesStaysEmpty() {
        val ai = AiCoreState(
            chronicle = listOf(
                ChronicleEntry(
                    age = 20, kind = "TALK",
                    textEn = "Tavern talk.",
                    textAr = "حديث حانة.", textZh = "酒馆闲话。",
                    importance = 1
                )
            )
        )
        val result = WorldHistoryEngine.seedFromChronicle(hero(ai))
        assertTrue(result.expansion.ai.worldHistory.isEmpty())
    }

    // ------------------------------------------------------------- queries

    @Test
    fun queriesByEraRecentAndMajor() {
        var character = heroInEra(EraKind.PROSPERITY)
        character = WorldHistoryEngine.appendAll(
            character,
            listOf(
                entry(age = 5, importance = 3, eraKind = "TURMOIL"),
                entry(age = 9, importance = 1, eraKind = "TURMOIL"),
                entry(age = 15, importance = 3, eraKind = "RECOVERY"),
                entry(age = 21, importance = 2, eraKind = "RECOVERY"),
                entry(age = 27, importance = 3, eraKind = "PROSPERITY")
            )
        )
        assertEquals(
            listOf(5, 9),
            WorldHistoryEngine.byEra(character, EraKind.TURMOIL)
                .map { it.age }
        )
        assertEquals(
            listOf(27, 21, 15),
            WorldHistoryEngine.recent(character, 3).map { it.age }
        )
        assertEquals(
            listOf(5, 15, 27),
            WorldHistoryEngine.majorEntries(character).map { it.age }
        )
        assertTrue(WorldHistoryEngine.recent(character, 0).isEmpty())
        assertEquals(
            5, WorldHistoryEngine.recent(character, 99).size
        )
    }
}
