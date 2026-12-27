package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DatabaseModule
import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CultivationManualInfo
import com.example.data.model.GameEvent
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.example.data.repository.ContentRepository
import com.squareup.moshi.Types
import com.wuxialife.wushi.core.data.R as DataR
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Static content contract for every bundled pack (base + pack2), parsed
 * through the same Moshi adapters the game uses. A pack that fails to
 * parse, a dangling reference, or a duplicate id must fail here instead
 * of silently degrading at runtime (ContentRepository keeps running
 * with the surviving packs and only records contentError).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentPackValidationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private inline fun <reified T> parseRaw(resId: Int): List<T> {
        val json = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return MoshiProvider.moshi.adapter<List<T>>(type).fromJson(json) ?: emptyList()
    }

    private val baseEvents: List<GameEvent> by lazy { parseRaw(DataR.raw.mvp_events) }
    private val pack2Events: List<GameEvent> by lazy { parseRaw(DataR.raw.events_pack2) }
    private val baseSects: List<SectInfo> by lazy { parseRaw(DataR.raw.mvp_sects) }
    private val pack2Sects: List<SectInfo> by lazy { parseRaw(DataR.raw.sects_pack2) }
    private val baseTechniques: List<TechniqueInfo> by lazy { parseRaw(DataR.raw.mvp_techniques) }
    private val pack2Techniques: List<TechniqueInfo> by lazy { parseRaw(DataR.raw.techniques_pack2) }
    private val regions: List<RegionInfo> by lazy { parseRaw(DataR.raw.regions) }
    private val encounters: List<CombatEncounterInfo> by lazy { parseRaw(DataR.raw.combat_encounters) }

    private val events: List<GameEvent> get() = baseEvents + pack2Events
    private val sects: List<SectInfo> get() = baseSects + pack2Sects
    private val techniques: List<TechniqueInfo> get() = baseTechniques + pack2Techniques

    @Test
    fun allPacksParse_withExpectedCountsAndUniqueIds() {
        // Every bundled pack parses, including the ones without a count
        // contract below.
        assertTrue(parseRaw<ActivityInfo>(DataR.raw.mvp_activities).isNotEmpty())
        assertTrue(parseRaw<CultivationManualInfo>(DataR.raw.cultivation_manuals).isNotEmpty())

        assertEquals(112, pack2Events.size)
        assertEquals(4, pack2Sects.size)
        assertEquals(24, pack2Techniques.size)

        assertTrue("Expected >= 180 events, was ${events.size}", events.size >= 180)
        assertEquals(9, sects.size)
        assertEquals(8, regions.size)
        assertEquals(147, techniques.size)

        assertUniqueIds("events", events.map { it.id })
        assertUniqueIds("sects", sects.map { it.id })
        assertUniqueIds("techniques", techniques.map { it.id })
        assertUniqueIds("regions", regions.map { it.id })
        assertUniqueIds("encounters", encounters.map { it.id })
    }

    private fun assertUniqueIds(label: String, ids: List<String>) {
        val duplicates = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("$label has duplicate ids: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun contentRepositoryMergesPacksWithoutError() = runBlocking {
        val db = DatabaseModule.provideDatabase(context)
        val repo = ContentRepository(context, db.eventDao())
        repo.ensureLoaded()
        // Non-fatal pack failures surface here instead of passing silently.
        assertNull(repo.contentError)
        assertEquals(185, repo.getEvents().size)
        assertEquals(9, repo.getSects().size)
        assertEquals(8, repo.getRegions().size)
        assertEquals(147, repo.getTechniques().size)
    }

    @Test
    fun crossReferencesResolve() {
        val eventIds = events.map { it.id }.toSet()
        val sectIds = sects.map { it.id }.toSet()
        val techniqueIds = techniques.map { it.id }.toSet()
        val encounterIds = encounters.map { it.id }.toSet()

        // Pre-existing dead reference in the base pack (not owned by this
        // change): evt_consequence_master_legacy teaches a technique id
        // that exists in no pack. Allowlisted so new dangling references
        // still fail; remove the entry when the base pack is fixed.
        val knownDeadLearnRefs = mapOf(
            "evt_consequence_master_legacy" to "tech_taiji_sword"
        )

        for (event in events) {
            event.followUp?.let {
                assertTrue("${event.id} followUp -> $it", it in eventIds)
            }
            event.followUpOnFailure?.let {
                assertTrue("${event.id} followUpOnFailure -> $it", it in eventIds)
            }
            event.conditions.requiredSect?.let {
                assertTrue("${event.id} requiredSect -> $it", it in sectIds)
            }
            for (choice in event.choices) {
                for (cons in listOf(choice.successConsequences, choice.failureConsequences)) {
                    cons.learnTechniqueId?.let { techniqueId ->
                        assertTrue(
                            "${event.id} learnTechniqueId -> $techniqueId",
                            techniqueId in techniqueIds ||
                                knownDeadLearnRefs[event.id] == techniqueId
                        )
                    }
                    cons.triggerCombatEncounterId?.let {
                        assertTrue("${event.id} triggerCombatEncounterId -> $it", it in encounterIds)
                    }
                }
            }
        }
        for (technique in techniques) {
            for (combo in technique.combos) {
                assertTrue("${technique.id} combo -> $combo", combo in techniqueIds)
            }
        }
        for (sect in sects) {
            for (ally in sect.allies) {
                assertTrue("${sect.id} ally -> $ally", ally in sectIds)
            }
            for (enemy in sect.enemies) {
                assertTrue("${sect.id} enemy -> $enemy", enemy in sectIds)
            }
        }
    }

    @Test
    fun eventShapeIsValid() {
        val canonicalRegionIds = regions.map { it.id }.toSet()
        // Legacy region names in the base pack; EventEngine canonicalizes
        // them (MOUNTAINS/COLD_LANDS -> NORTHERN_PLAINS, FORESTS ->
        // SOUTHERN_BORDER). New content must use canonical ids only,
        // which is asserted for pack2 below.
        val legacyRegionIds = setOf("MOUNTAINS", "FORESTS", "COLD_LANDS")

        for (event in events) {
            assertTrue(
                "${event.id} minAge ${event.minAge} > maxAge ${event.maxAge}",
                event.minAge <= event.maxAge
            )
            assertTrue(
                "${event.id} has ${event.choices.size} choices",
                event.choices.size in 1..3
            )
            for (choice in event.choices) {
                assertTrue(
                    "${event.id} chance ${choice.chance} outside [0,1]",
                    choice.chance in 0.0..1.0
                )
            }
            event.conditions.requiredRegion?.let { region ->
                assertTrue(
                    "${event.id} requiredRegion -> $region",
                    region in canonicalRegionIds || region in legacyRegionIds
                )
                assertTrue(
                    "${event.id} requiredRegion $region has no canonical region",
                    RegionId.valueOf(region).canonical().name in canonicalRegionIds
                )
            }
        }
        for (event in pack2Events) {
            assertTrue(
                "pack2 ${event.id} has ${event.choices.size} choices",
                event.choices.size in 2..3
            )
            event.conditions.requiredRegion?.let { region ->
                assertTrue(
                    "pack2 ${event.id} requiredRegion $region is not canonical",
                    region in canonicalRegionIds
                )
            }
        }
        for (sect in pack2Sects) {
            assertTrue(
                "pack2 ${sect.id} region ${sect.region} is not canonical",
                sect.region in canonicalRegionIds
            )
        }
    }

    @Test
    fun sectRanksAreCompleteAndNewSectsHaveStarterTechniques() {
        for (sect in sects) {
            assertEquals("${sect.id} ranks", 5, sect.ranks.size)
            assertEquals("${sect.id} ranksAr", 5, sect.ranksAr.size)
            assertEquals("${sect.id} ranksZh", 5, sect.ranksZh.size)
        }
        for (sect in pack2Sects) {
            val starters = techniques.filter { it.style == sect.id && it.minQi <= 15 }
            assertTrue(
                "${sect.id} has no starter technique (style == sect id, low minQi)",
                starters.isNotEmpty()
            )
        }
    }

    @Test
    fun requiredFlagsHaveProducers() {
        val produced = events.flatMap { event ->
            event.choices.flatMap { choice ->
                choice.successConsequences.addFlags + choice.failureConsequences.addFlags
            }
        }.toSet()
        // Pre-existing dead gates in the base pack: no choice in any pack
        // produces these flags, so their events can never fire from
        // content alone. Allowlisted with this comment so new dead gates
        // still fail; remove entries when producers are added.
        val knownDeadFlags = setOf("insulted_sect_leader", "saved_master")

        for (event in events) {
            event.conditions.requiredFlag?.let { flag ->
                assertTrue(
                    "${event.id} requiredFlag $flag has no producer",
                    flag in produced || flag in knownDeadFlags
                )
            }
        }
    }

    @Test
    fun pack2TextIsTrilingualAndFreeOfBannedGodTerms() {
        for (event in pack2Events) {
            assertTrilingual(event.id, event.titleEn, event.titleAr, event.titleZh)
            assertTrilingual(event.id, event.descriptionEn, event.descriptionAr, event.descriptionZh)
        }
        for (sect in pack2Sects) {
            assertTrilingual(sect.id, sect.nameEn, sect.nameAr, sect.nameZh)
            assertTrilingual(sect.id, sect.descriptionEn, sect.descriptionAr, sect.descriptionZh)
            assertTrilingual(sect.id, sect.specialtyEn, sect.specialtyAr, sect.specialtyZh)
        }
        for (technique in pack2Techniques) {
            assertTrilingual(technique.id, technique.nameEn, technique.nameAr, technique.nameZh)
            assertTrilingual(
                technique.id,
                technique.descriptionEn, technique.descriptionAr, technique.descriptionZh
            )
        }

        // Explicit banned-term lists per language. English uses word
        // boundaries; Arabic/Chinese use full terms only, never blind
        // substrings (e.g. a bare Chinese character or Arabic root would
        // false-positive on ordinary words).
        val englishText = pack2EnglishText()
        val bannedEnglish = Regex("""\b(god|gods|deity|deities|divine|allah)\b""", RegexOption.IGNORE_CASE)
        assertTrue(
            "pack2 English text contains a banned god term: ${bannedEnglish.find(englishText)?.value}",
            !bannedEnglish.containsMatchIn(englishText)
        )
        val arabicText = pack2ArabicText()
        for (term in listOf("إله", "آلهة", "الله", "الربّ")) {
            assertTrue("pack2 Arabic text contains banned term: $term", term !in arabicText)
        }
        val chineseText = pack2ChineseText()
        for (term in listOf("神明", "天神", "上帝", "仙神", "菩萨", "佛祖")) {
            assertTrue("pack2 Chinese text contains banned term: $term", term !in chineseText)
        }
    }

    private fun assertTrilingual(id: String, en: String, ar: String, zh: String) {
        assertTrue("$id English text is blank", en.isNotBlank())
        assertTrue("$id Arabic text is blank", ar.isNotBlank())
        assertTrue("$id Chinese text is blank", zh.isNotBlank())
    }

    private fun pack2EnglishText(): String = buildString {
        pack2Events.forEach { event ->
            append(event.titleEn).append(' ').append(event.descriptionEn).append(' ')
            event.choices.forEach { choice ->
                append(choice.textEn).append(' ')
                append(choice.successConsequences.outcomeEn ?: "").append(' ')
                append(choice.failureConsequences.outcomeEn ?: "").append(' ')
            }
        }
        pack2Sects.forEach { append(it.nameEn).append(' ').append(it.descriptionEn).append(' ') }
        pack2Techniques.forEach { append(it.nameEn).append(' ').append(it.descriptionEn).append(' ') }
    }

    private fun pack2ArabicText(): String = buildString {
        pack2Events.forEach { event ->
            append(event.titleAr).append(' ').append(event.descriptionAr).append(' ')
            event.choices.forEach { choice ->
                append(choice.textAr).append(' ')
                append(choice.successConsequences.outcomeAr ?: "").append(' ')
                append(choice.failureConsequences.outcomeAr ?: "").append(' ')
            }
        }
        pack2Sects.forEach { append(it.nameAr).append(' ').append(it.descriptionAr).append(' ') }
        pack2Techniques.forEach { append(it.nameAr).append(' ').append(it.descriptionAr).append(' ') }
    }

    private fun pack2ChineseText(): String = buildString {
        pack2Events.forEach { event ->
            append(event.titleZh).append(' ').append(event.descriptionZh).append(' ')
            event.choices.forEach { choice ->
                append(choice.textZh).append(' ')
                append(choice.successConsequences.outcomeZh ?: "").append(' ')
                append(choice.failureConsequences.outcomeZh ?: "").append(' ')
            }
        }
        pack2Sects.forEach { append(it.nameZh).append(' ').append(it.descriptionZh).append(' ') }
        pack2Techniques.forEach { append(it.nameZh).append(' ').append(it.descriptionZh).append(' ') }
    }
}
