package com.example.domain.engine

import com.example.data.model.AgentMemory
import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.CrimeCase
import com.example.data.model.DeedKind
import com.example.data.model.FamilyAgentState
import com.example.data.model.Gender
import com.example.data.model.KinLink
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.MarketState
import com.example.data.model.WantedRecord
import com.example.data.story.AiBeatTone
import com.example.data.story.AiEventTemplate
import com.example.data.story.AiTriText
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2 WP0 contract: additive save fields (old JSON loads), the
 * sanitizer and heirAi preserve Phase 2 state instead of wiping it,
 * caps hold, and the stub engines answer their read-only queries.
 * Engine behavior itself is covered by the Phase 2 worker tests.
 */
class AiPhase2ContractsTest {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val aiAdapter = moshi.adapter(AiCoreState::class.java)

    private fun hero(ai: AiCoreState, age: Int = 30): Character {
        val base = Character(
            id = "phase2_hero", name = "بطل المرحلة", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 200, seed = 777L
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun phase2Ai(): AiCoreState = AiCoreState(
        lastTickAge = 60,
        families = listOf(
            FamilyAgentState(
                familyId = "fam_lin", headNpcId = "npc_head", surname = "Lin",
                regionId = "MOUNTAINS", sectId = "sect_shaolin",
                memberIds = listOf("npc_head", "npc_heir"),
                heirNpcId = "npc_heir", heirName = "Lin Heir", heirBornAge = 44,
                stanceToPlayer = -61, honor = 140, resources = 55,
                alliedFamilyIds = listOf("fam_ally", "fam_feud"),
                feudFamilyIds = listOf("fam_feud"),
                lastMove = "feud_raid", lastMoveAge = 58,
                moveCooldowns = mapOf("FEUD_RAID" to 63),
                foundedAge = 20
            )
        ),
        kinLinks = listOf(
            KinLink(
                npcId = "npc_heir", familyId = "fam_lin",
                parentNpcIds = listOf("npc_head"),
                inheritedDeedIds = listOf("deed_1")
            )
        ),
        markets = listOf(
            MarketState(
                regionId = "COLD_LANDS",
                priceIndex = mapOf("GRAIN" to 9999, "HERBS" to 100),
                supply = mapOf("GRAIN" to 140),
                routeSafety = 130, controllingSectId = "sect_shaolin",
                taxPercent = 90, shockYearsLeft = 2, lastTickAge = 60
            )
        ),
        wanted = listOf(
            WantedRecord(
                regionId = "FORESTS", authorityId = "CITY_GUARD",
                heat = 90, bountySilver = 500L, evidence = 40,
                lastCrimeAge = 59, statuteAge = 71,
                status = "hot", safeHaven = true
            ),
            WantedRecord(regionId = "NOWHERE_LAND", authorityId = "CITY_GUARD", heat = 50)
        ),
        crimeCases = listOf(
            CrimeCase(
                deedId = "deed_1", regionId = "MOUNTAINS",
                authorityId = "IMPERIAL_WATCH", severity = 80,
                evidence = 30, witnessCount = 3, openedAge = 59,
                statuteAge = 84
            )
        )
    )

    @Test
    fun oldJsonWithoutPhase2FieldsLoads() {
        // A Phase 1 save: no families/kinLinks/markets/wanted/crimeCases.
        val json = """
            {"aiVersion":1,"npcAgents":[],"sectAgents":[],"diplomacy":{},
             "deeds":[],"audienceReputation":{},"scheduled":[],
             "director":{"tension":30},"chronicle":[],"lastTickAge":41,
             "templateLastFiredAge":{}}
        """.trimIndent()
        val loaded = aiAdapter.fromJson(json)
        assertNotNull(loaded)
        assertEquals(41, loaded!!.lastTickAge)
        assertTrue(loaded.families.isEmpty())
        assertTrue(loaded.kinLinks.isEmpty())
        assertTrue(loaded.markets.isEmpty())
        assertTrue(loaded.wanted.isEmpty())
        assertTrue(loaded.crimeCases.isEmpty())
    }

    @Test
    fun phase2StateRoundTripsThroughMoshi() {
        val ai = AiSanitizer.sanitize(phase2Ai(), hero(phase2Ai()))
        val restored = aiAdapter.fromJson(aiAdapter.toJson(ai))
        assertEquals(ai, restored)
    }

    @Test
    fun sanitizerPreservesCanonicalizesAndIsIdempotent() {
        val character = hero(phase2Ai())
        val cleaned = AiSanitizer.sanitize(character).expansion.ai

        val family = cleaned.families.single()
        assertEquals("NORTHERN_PLAINS", family.regionId)
        assertEquals(100, family.honor)
        assertEquals("FEUD_RAID", family.lastMove)
        // Feud wins over alliance.
        assertEquals(listOf("fam_ally"), family.alliedFamilyIds)
        assertEquals(listOf("fam_feud"), family.feudFamilyIds)
        assertEquals(1, cleaned.kinLinks.size)

        val market = cleaned.markets.single()
        assertEquals("NORTHERN_PLAINS", market.regionId)
        assertEquals(AiTuning.PRICE_INDEX_MAX_PERMILLE, market.priceIndex["GRAIN"])
        assertEquals(AiTuning.PRICE_INDEX_MIN_PERMILLE, market.priceIndex["HERBS"])
        assertEquals(100, market.supply["GRAIN"])
        assertEquals(100, market.routeSafety)
        assertEquals(AiTuning.MARKET_TAX_MAX_PERCENT, market.taxPercent)

        // Unknown-region wanted record is dropped; legacy region canonicalizes.
        val wanted = cleaned.wanted.single()
        assertEquals("SOUTHERN_BORDER", wanted.regionId)
        assertEquals("HOT", wanted.status)
        assertTrue(wanted.safeHaven)

        assertEquals("NORTHERN_PLAINS", cleaned.crimeCases.single().regionId)

        val again = AiSanitizer.sanitize(hero(cleaned)).expansion.ai
        assertEquals(cleaned, again)
    }

    @Test
    fun capsAreEnforced() {
        val bloated = AiCoreState(
            families = (1..12).map { i ->
                FamilyAgentState(
                    familyId = "fam_%02d".format(i),
                    memberIds = (1..20).map { "npc_$it" },
                    memories = (1..12).map { m ->
                        AgentMemory(
                            deedId = "deed_$m", kind = DeedKind.HARM,
                            valence = -50, salience = 50, age = m
                        )
                    }
                )
            },
            kinLinks = (1..30).map { KinLink(npcId = "kin_%02d".format(it)) },
            markets = listOf(
                "CENTRAL_PLAINS", "NORTHERN_PLAINS", "DESERTS",
                "SOUTHERN_BORDER", "COASTS", "VERDANT_BASIN",
                "ASHEN_WASTES", "JADE_ARCHIPELAGO", "MOUNTAINS", "FORESTS"
            ).map { MarketState(regionId = it) },
            wanted = (1..30).map { i ->
                WantedRecord(
                    regionId = "CENTRAL_PLAINS", authorityId = "auth_$i",
                    heat = i
                )
            },
            crimeCases = (1..20).map { i ->
                CrimeCase(
                    deedId = "deed_%02d".format(i),
                    regionId = "CENTRAL_PLAINS", authorityId = "CITY_GUARD",
                    severity = i
                )
            }
        )
        val cleaned = AiSanitizer.sanitize(hero(bloated)).expansion.ai
        assertEquals(AiCoreState.MAX_FAMILIES, cleaned.families.size)
        assertTrue(
            cleaned.families.all {
                it.memberIds.size <= AiCoreState.MAX_FAMILY_MEMBERS &&
                    it.memories.size <= AiCoreState.MAX_FAMILY_MEMORIES
            }
        )
        assertEquals(AiCoreState.MAX_KIN_LINKS, cleaned.kinLinks.size)
        assertEquals(AiCoreState.MAX_MARKETS, cleaned.markets.size)
        assertEquals(AiCoreState.MAX_WANTED_RECORDS, cleaned.wanted.size)
        assertEquals(AiCoreState.MAX_CRIME_CASES, cleaned.crimeCases.size)
        // Sorted output, and a second pass changes nothing.
        assertEquals(cleaned.families.map { it.familyId }.sorted(),
            cleaned.families.map { it.familyId })
        assertEquals(cleaned, AiSanitizer.sanitize(hero(cleaned)).expansion.ai)
    }

    @Test
    fun heirAiPreservesPhase2WithCooling() {
        val parent = AiSanitizer.sanitize(phase2Ai(), hero(phase2Ai()))
        val heir = AiCoreEngine.heirAi(parent, heirStartAge = 12)

        val family = heir.families.single()
        assertEquals(-30, family.stanceToPlayer) // -61 halved
        assertEquals(listOf("fam_feud"), family.feudFamilyIds)
        assertEquals(listOf("fam_ally"), family.alliedFamilyIds)
        // Unmatured kin promise survives into the heir's life.
        assertEquals(1, heir.kinLinks.size)
        assertEquals(-1, heir.kinLinks.single().maturedAge)
        assertEquals(parent.markets, heir.markets) // markets carry whole
        assertEquals(30, heir.wanted.single().heat) // 90 / 3
        assertTrue(heir.crimeCases.isEmpty())
    }

    @Test
    fun stubReadQueriesAnswer() {
        val character = AiSanitizer.sanitize(hero(phase2Ai()))
        assertEquals("fam_lin", FamilyAgentEngine.familyOf(character, "npc_heir")?.familyId)
        assertNull(FamilyAgentEngine.familyOf(character, "npc_stranger"))
        // Legacy region name resolves to the canonical market.
        assertEquals(
            AiTuning.PRICE_INDEX_MAX_PERMILLE,
            MarketEngine.pricePermille(character, "MOUNTAINS", Commodity.GRAIN)
        )
        assertEquals(
            AiTuning.PRICE_INDEX_BASE_PERMILLE,
            MarketEngine.pricePermille(character, "DESERTS", Commodity.GRAIN)
        )
        assertTrue(MarketEngine.priceSilver(character, Commodity.GRAIN, "MOUNTAINS") > 0L)
        assertEquals(90, LawAndWantedEngine.heatIn(character, "FORESTS"))
        assertEquals(0, LawAndWantedEngine.heatIn(character, "DESERTS"))
        assertTrue(LawAndWantedEngine.isSafeHaven(character, "SOUTHERN_BORDER"))
        assertFalse(LawAndWantedEngine.isSafeHaven(character, "DESERTS"))
    }

    @Test
    fun tickYearWiresPhase2AndStaysIdempotentPerAge() {
        val character = hero(phase2Ai().copy(lastTickAge = 29), age = 30)
        val first = AiCoreEngine.tickYear(character, emptyList(), SeededRNG(42L))
        assertFalse(first.alreadyTicked)
        assertEquals(30, first.character.expansion.ai.lastTickAge)
        // Seeding fills the world out: the pre-existing family plus
        // one seeded rival household, and a market in every active
        // region (the save only carried one of each).
        assertEquals(2, first.character.expansion.ai.families.size)
        assertTrue(
            first.character.expansion.ai.families
                .any { it.familyId == "fam_lin" }
        )
        assertEquals(8, first.character.expansion.ai.markets.size) // Phase 3: 8 regions
        assertEquals(
            com.example.data.model.RegionId.activeRegions
                .map { it.name }.toSet(),
            first.character.expansion.ai.markets.map { it.regionId }.toSet()
        )
        assertEquals(1, first.character.expansion.ai.wanted.size)
        val second = AiCoreEngine.tickYear(first.character, emptyList(), SeededRNG(42L))
        assertTrue(second.alreadyTicked)
    }

    @Test
    fun templateGateDefaultsUngatedAndEligibilityStubPasses() {
        val template = AiEventTemplate(
            id = "phase2_probe", category = "TEST", tone = AiBeatTone.CONFLICT,
            minAge = 12, maxAge = 99,
            title = AiTriText("عنوان", "Title", "标题"),
            body = AiTriText("نص", "Body", "正文"),
            actors = emptyList(), motives = emptyList(),
            places = emptyList(), complications = emptyList(),
            choices = emptyList()
        )
        assertEquals("", template.gate)
        assertTrue(AiPhase2Eligibility.eligible(template, hero(AiCoreState())))
        assertTrue(AiPhase2Eligibility.eligible(
            template.copy(gate = "WANTED_HOT"), hero(AiCoreState())
        ))
    }

    @Test
    fun tuningConstantsMatchContract() {
        assertEquals(400, AiTuning.PRICE_INDEX_MIN_PERMILLE)
        assertEquals(2500, AiTuning.PRICE_INDEX_MAX_PERMILLE)
        assertEquals(700, AiTuning.INHERITANCE_VALENCE_PERMILLE)
        assertEquals(70, AiTuning.INHERITANCE_VALENCE_CAP)
        assertEquals(550, AiTuning.INHERITANCE_SALIENCE_PERMILLE)
        assertEquals(1, AiTuning.SALIENT_FAMILY_MOVES_PER_YEAR)
        assertEquals(1, AiTuning.SALIENT_LAW_BEATS_PER_YEAR)
        assertEquals(AiCoreState.MAX_FAMILIES, AiTuning.MAX_FAMILIES)
        assertEquals(AiCoreState.MAX_MARKETS, AiTuning.MAX_MARKETS)
        // Tuning mirrors the engines that own the behavior: family
        // cooldowns (FamilyAgentEngine 2y / hostile 3y), the single
        // tax cap, and location-based heat decay.
        assertEquals(2, AiTuning.FAMILY_MOVE_COOLDOWN_YEARS)
        assertEquals(3, AiTuning.FAMILY_HOSTILE_COOLDOWN_YEARS)
        assertEquals(30, AiTuning.MARKET_TAX_MAX_PERCENT)
        assertEquals(MarketEngine.TAX_CAP_PERCENT, AiTuning.MARKET_TAX_MAX_PERCENT)
        assertEquals(2, AiTuning.HEAT_DECAY_IN_REGION_PER_YEAR)
        assertEquals(6, AiTuning.HEAT_DECAY_ABSENT_PER_YEAR)
        assertEquals(10, AiTuning.HEAT_DECAY_SAFE_HAVEN_PER_YEAR)
    }

    @Test
    fun sanitizerProtectsKeyFamiliesMembersKinAndOpenCases() {
        val filler = (1..8).map { i ->
            FamilyAgentState(
                familyId = "fam_filler$i", resources = 100,
                honor = 100, cohesion = 100, stanceToPlayer = 90
            )
        }
        val protectedFamilies = listOf(
            FamilyAgentState(familyId = "family:player"),
            FamilyAgentState(
                familyId = "family:spouse1", headNpcId = "spouse1",
                memberIds = listOf("spouse1")
            ),
            FamilyAgentState(
                familyId = "family:feud", stanceToPlayer = -80,
                feudFamilyIds = listOf("family:player")
            ),
            FamilyAgentState(
                familyId = "family:grave", stanceToPlayer = -50,
                headNpcId = "zz_head", heirNpcId = "zz_heir",
                memberIds = (1..20).map { "member_%02d".format(it) } +
                    listOf("zz_head", "zz_heir"),
                memories = listOf(
                    AgentMemory(
                        deedId = "deed_grave", kind = DeedKind.MURDER,
                        valence = -80, salience = 80, age = 20,
                        subjectId = "player"
                    )
                )
            )
        )
        val bloated = AiCoreState(
            families = filler + protectedFamilies,
            kinLinks = (1..30).map { i ->
                KinLink(npcId = "kin_%02d".format(i), maturedAge = i)
            } + KinLink(
                npcId = "heir:family:grave", familyId = "family:grave",
                inheritedDeedIds = listOf("deed_grave")
            ),
            crimeCases = (1..20).map { i ->
                CrimeCase(
                    deedId = "deed_resolved_$i",
                    regionId = "CENTRAL_PLAINS",
                    authorityId = "CITY_GUARD", severity = 90,
                    resolved = true
                )
            } + CrimeCase(
                deedId = "deed_open", regionId = "CENTRAL_PLAINS",
                authorityId = "CITY_GUARD", severity = 10,
                resolved = false
            )
        )
        val character = hero(bloated).copy(
            relationships = listOf(
                NpcRelationship(
                    npcId = "spouse1", name = "Spouse",
                    gender = Gender.FEMALE, age = 28,
                    type = RelationshipType.SPOUSE, meter = 80
                )
            )
        )
        val cleaned = AiSanitizer.sanitize(character).expansion.ai
        val familyIds = cleaned.families.map { it.familyId }.toSet()
        assertTrue("family:player" in familyIds)
        assertTrue("family:spouse1" in familyIds)
        assertTrue("family:feud" in familyIds)
        assertTrue("family:grave" in familyIds)
        val grave = cleaned.families.first {
            it.familyId == "family:grave"
        }
        assertTrue("zz_head" in grave.memberIds)
        assertTrue("zz_heir" in grave.memberIds)
        assertTrue(
            cleaned.kinLinks.any { it.npcId == "heir:family:grave" }
        )
        assertTrue(cleaned.crimeCases.any { it.deedId == "deed_open" })
        // Evicted filler houses left tombstones, reciprocal-clean.
        assertTrue(
            cleaned.chronicle.any { it.kind == "FAMILY_EVICTED" }
        )
        assertTrue(
            cleaned.families.none { family ->
                family.alliedFamilyIds.any { it !in familyIds } ||
                    family.feudFamilyIds.any {
                        it !in familyIds && it != "family:player"
                    }
            }
        )
        // Idempotent even with tombstones.
        val again = AiSanitizer.sanitize(
            hero(cleaned).copy(relationships = character.relationships)
        ).expansion.ai
        assertEquals(cleaned, again)
    }

    @Test
    fun sanitizerMergesDuplicatesBeforeCaps() {
        val ai = AiCoreState(
            families = listOf(
                FamilyAgentState(
                    familyId = " family:lin ", memberIds = listOf("a")
                ),
                FamilyAgentState(
                    familyId = "family:lin", memberIds = listOf("b"),
                    feudFamilyIds = listOf("family:player")
                )
            ),
            kinLinks = listOf(
                KinLink(
                    npcId = "heir:head1", familyId = "family:lin",
                    inheritedDeedIds = listOf("deed_1")
                ),
                KinLink(
                    npcId = "heir:family:lin", familyId = "family:lin",
                    inheritedDeedIds = listOf("deed_2")
                )
            ),
            wanted = listOf(
                WantedRecord(
                    regionId = "MOUNTAINS", authorityId = "CITY_GUARD",
                    heat = 10, bountySilver = 100L
                ),
                WantedRecord(
                    regionId = "NORTHERN_PLAINS",
                    authorityId = "CITY_GUARD",
                    heat = 50, bountySilver = 50L, evidence = 70
                )
            )
        )
        val cleaned = AiSanitizer.sanitize(hero(ai)).expansion.ai
        assertEquals(1, cleaned.families.size)
        assertEquals(
            listOf("a", "b"), cleaned.families.single().memberIds
        )
        assertEquals(1, cleaned.kinLinks.size)
        assertEquals("heir:family:lin", cleaned.kinLinks.single().npcId)
        assertEquals(
            listOf("deed_1", "deed_2"),
            cleaned.kinLinks.single().inheritedDeedIds
        )
        assertEquals(1, cleaned.wanted.size)
        assertEquals(50, cleaned.wanted.single().heat)
        assertEquals(100L, cleaned.wanted.single().bountySilver)
        assertEquals(70, cleaned.wanted.single().evidence)
    }
}
