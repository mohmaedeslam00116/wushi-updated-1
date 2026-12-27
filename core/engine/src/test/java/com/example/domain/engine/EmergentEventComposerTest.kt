package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DirectorState
import com.example.data.model.FamilyAgentState
import com.example.data.model.MarketState
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.WantedRecord
import com.example.data.model.EventConsequences
import com.example.data.model.Gender
import com.example.data.story.AiBeatTone
import com.example.data.story.AiEventTemplates
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergentEventComposerTest {

    private fun hero(
        age: Int = 30,
        ai: AiCoreState = AiCoreState(director = DirectorState(tension = 60, lastEmergentAge = 20)),
        sectId: String? = "sect_a"
    ): Character = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L, sectId = sectId
    ).let { it.copy(expansion = it.expansion.copy(ai = ai)) }

    private val subject = EmergentEventComposer.AiSubject("npc_1", "لين تشينغ")

    // ------------------------------------------------------------- catalog

    @Test
    fun `catalog has the fourteen required templates`() {
        val required = setOf(
            "vengeance_return", "debt_repaid", "witness_blackmail", "sect_sanction",
            "sect_courtship", "rival_challenge", "master_test", "family_pressure",
            "merchant_boycott", "court_inquiry", "legend_spreads", "alliance_wedding",
            "war_levy", "old_oath"
        )
        // Phase 2 family / market / law templates concat into the catalog.
        val phase2 = setOf(
            "fam_feud_demand", "fam_heir_grudge_return",
            "fam_marriage_alliance_offer", "fam_family_aid",
            "mkt_shortage", "mkt_caravan_opportunity", "mkt_corner_attempt",
            "law_investigation", "law_arrest_warrant", "law_safe_haven_shelter"
        )
        // Phase 3 world templates concat into the catalog too.
        val phase3 = setOf(
            "world_siege_levy", "world_war_refugees", "world_famine_relief",
            "world_disaster_warning", "world_mine_collapse",
            "world_plague_quarantine", "world_migration_caravan",
            "world_era_dawn", "world_contested_smuggling", "world_peace_envoy"
        )
        assertTrue(AiEventTemplates.all.size >= 12)
        assertEquals(
            required + phase2 + phase3,
            AiEventTemplates.all.map { it.id }.toSet()
        )
        assertEquals(AiEventTemplates.all.size, AiEventTemplates.byId.size)
    }

    @Test
    fun `every template is trilingual slotted and honestly counted`() {
        for (template in AiEventTemplates.all) {
            assertTrue(template.id, template.actors.size >= 4)
            assertTrue(template.id, template.motives.size >= 4)
            assertTrue(template.id, template.places.size >= 4)
            assertTrue(template.id, template.complications.size >= 4)
            assertTrue(template.id, template.choices.size in 2..3)
            for (text in listOf(template.title, template.body)) {
                assertTrue(template.id, text.ar.isNotBlank())
                assertTrue(template.id, text.en.isNotBlank())
                assertTrue(template.id, text.zh.isNotBlank())
            }
            for (placeholder in listOf("{actor}", "{motive}", "{place}", "{complication}")) {
                assertTrue(
                    "${template.id} body missing $placeholder",
                    template.body.ar.contains(placeholder) &&
                        template.body.en.contains(placeholder) &&
                        template.body.zh.contains(placeholder)
                )
            }
            val expected = template.actors.size.toLong() * template.motives.size *
                template.places.size * template.complications.size
            assertEquals(template.id, expected, template.combinationCount)
        }
        // Every template (Phase 1 + Phase 2 + Phase 3) renders
        // 4 actors x 4 motives x 6 shared places x 4 complications.
        assertEquals(
            AiEventTemplates.all.size * 384L,
            AiEventTemplates.totalCombinations
        )
    }

    @Test
    fun `choices are genuine tradeoffs with bounded consequences`() {
        // Phase 2 templates author wider but still bounded swings
        // (market wealth -300..350; law may clear bounty / impose up
        // to 2 prison years). Phase 3 world templates share those
        // widened bounds (authored wealth -200..340, bounty 60..120,
        // relationship -5..6, no prison) except karma/reputation,
        // authored exactly -6..5 / -5..5. Phase 1 bounds stay
        // exactly as authored.
        fun bounded(
            cons: EventConsequences,
            where: String,
            widened: Boolean,
            world: Boolean
        ) {
            assertTrue(where, cons.qi in -4..4)
            assertTrue(where, cons.health in -10..4)
            assertTrue(where, cons.smarts in -4..4)
            assertTrue(where, cons.looks in -4..4)
            assertTrue(
                where,
                cons.reputation in if (world) -5..5 else -4..4
            )
            assertTrue(where, cons.charisma in -4..4)
            assertTrue(
                where,
                cons.karma in when {
                    world -> -6..5
                    widened -> -5..5
                    else -> -4..4
                }
            )
            assertTrue(
                where,
                cons.wealth in if (widened) -300L..350L else -250L..300L
            )
            assertTrue(
                where,
                cons.bountyDelta in if (widened) -300L..150L else 0L..150L
            )
            assertTrue(where, cons.prisonYears in if (widened) 0..2 else 0..0)
            assertTrue(
                where,
                cons.relationshipDelta in if (widened) -8..10 else -8..8
            )
            assertTrue(where, cons.cultivationProgress in 0..4)
            assertTrue(where, cons.addItems.isEmpty())
            assertNull(where, cons.learnTechniqueId)
            assertNull(where, cons.triggerCombatEncounterId)
        }
        fun hasCost(cons: EventConsequences): Boolean =
            cons.qi < 0 || cons.health < 0 || cons.smarts < 0 || cons.reputation < 0 ||
                cons.karma < 0 || cons.wealth < 0 || cons.charisma < 0 ||
                cons.relationshipDelta < 0 || cons.bountyDelta > 0

        for (template in AiEventTemplates.all) {
            var costly = 0
            val world = template.id.startsWith("world_")
            val widened = world ||
                template.id.startsWith("fam_") ||
                template.id.startsWith("mkt_") ||
                template.id.startsWith("law_")
            for (choice in template.choices) {
                assertTrue(template.id, choice.text.ar.isNotBlank())
                assertTrue(template.id, choice.text.en.isNotBlank())
                assertTrue(template.id, choice.text.zh.isNotBlank())
                assertTrue(template.id, choice.chance in 0.4..1.0)
                bounded(choice.success, "${template.id} success", widened, world)
                bounded(choice.failure, "${template.id} failure", widened, world)
                assertTrue(
                    "${template.id} outcome trilingual",
                    !choice.success.outcomeAr.isNullOrBlank() &&
                        !choice.success.outcomeEn.isNullOrBlank() &&
                        !choice.success.outcomeZh.isNullOrBlank()
                )
                if (hasCost(choice.success) || choice.chance < 1.0) costly++
            }
            assertTrue("${template.id} needs at least two costly/risky choices", costly >= 2)
        }
    }

    // ------------------------------------------------------------- compose

    @Test
    fun `compose builds a resolved trilingual event with the ai id scheme`() {
        val template = AiEventTemplates.byId.getValue("sect_sanction")
        val composed = EmergentEventComposer.compose(template, subject, hero(), SeededRNG(7L))
        assertEquals("ai_sect_sanction:npc_1:30", composed.event.id)
        assertEquals("sect_sanction", composed.templateId)
        assertEquals(4, composed.slotIds.size)
        assertEquals(384L, composed.combinationCount)
        val allText = listOf(
            composed.event.titleAr, composed.event.titleEn, composed.event.titleZh,
            composed.event.descriptionAr, composed.event.descriptionEn, composed.event.descriptionZh
        ) + composed.event.choices.flatMap { listOf(it.textAr, it.textEn, it.textZh) }
        for (text in allText) {
            assertTrue(text, text.isNotBlank())
            assertFalse("unresolved placeholder in: $text", text.contains("{"))
        }
        assertTrue(composed.event.descriptionAr.contains("لين تشينغ"))
        assertTrue(composed.event.descriptionEn.contains("sect_a"))
        assertEquals("sect_a", composed.event.conditions.requiredSect)
        assertTrue(composed.reasons.isNotEmpty())
    }

    @Test
    fun `same seed composes the same beat and the parent rng is untouched`() {
        val template = AiEventTemplates.byId.getValue("vengeance_return")
        val rng = SeededRNG(99L)
        val first = EmergentEventComposer.compose(template, subject, hero(), rng)
        val second = EmergentEventComposer.compose(template, subject, hero(), SeededRNG(99L))
        assertEquals(first.event, second.event)
        assertEquals(first.slotIds, second.slotIds)
        // Fork-only: composing consumed nothing from the caller's stream.
        assertEquals(SeededRNG(99L).nextInt(0..1_000_000), rng.nextInt(0..1_000_000))
    }

    @Test
    fun `beats are distinct across seeds and across actors`() {
        val template = AiEventTemplates.byId.getValue("vengeance_return")
        val descriptions = (0L until 64L).map { seed ->
            EmergentEventComposer.compose(template, subject, hero(), SeededRNG(seed))
                .event.descriptionEn
        }.toSet()
        assertTrue("only ${descriptions.size} distinct beats in 64 seeds", descriptions.size >= 40)

        val byActor = listOf("npc_1", "npc_2", "npc_3", "npc_4").map { id ->
            EmergentEventComposer.compose(
                template,
                EmergentEventComposer.AiSubject(id, "Name $id"),
                hero(), SeededRNG(5L)
            ).event.descriptionEn
        }.toSet()
        assertEquals(4, byActor.size)
    }

    @Test
    fun `subject id is sanitized into the event id`() {
        val composed = EmergentEventComposer.composeById(
            "old_oath",
            EmergentEventComposer.AiSubject("npc:weird id", "رفيق"),
            hero(), SeededRNG(1L)
        )
        assertNotNull(composed)
        assertEquals("ai_old_oath:npc_weird_id:30", composed!!.event.id)
        assertNull(EmergentEventComposer.composeById("nope", subject, hero(), SeededRNG(1L)))
    }

    // ---------------------------------------------------------- eligibility

    @Test
    fun `template cooldown sect requirement and age filter the pool`() {
        val cooled = AiCoreState(
            director = DirectorState(tension = 60, lastEmergentAge = 20),
            templateLastFiredAge = mapOf("vengeance_return" to 25)
        )
        val at30 = EmergentEventComposer.eligibleTemplates(hero(age = 30, ai = cooled))
        assertFalse(at30.any { it.id == "vengeance_return" })
        val at31 = EmergentEventComposer.eligibleTemplates(hero(age = 31, ai = cooled))
        assertTrue(at31.any { it.id == "vengeance_return" })

        val sectless = EmergentEventComposer.eligibleTemplates(hero(sectId = null))
        assertFalse(sectless.any { it.requiresSect })
        assertTrue(sectless.any { it.id == "sect_courtship" })

        val young = EmergentEventComposer.eligibleTemplates(hero(age = 16))
        assertFalse(young.any { it.id == "alliance_wedding" })
        assertTrue(young.any { it.id == "master_test" })
    }

    @Test
    fun `composeNext respects the gate and prefers relief in the relief window`() {
        val blocked = hero(
            ai = AiCoreState(director = DirectorState(tension = 60, lastEmergentAge = 29))
        )
        assertNull(EmergentEventComposer.composeNext(blocked, subject, SeededRNG(3L)))

        val allowed = EmergentEventComposer.composeNext(hero(), subject, SeededRNG(3L))
        assertNotNull(allowed)
        assertTrue(allowed!!.event.id.startsWith("ai_"))
        assertTrue(allowed.reasons.any { it.contains("director weight") })

        val reliefAi = AiCoreState(
            director = DirectorState(
                tension = 70, lastEmergentAge = 28, lastCrisisAge = 28, lastReliefAge = -100
            )
        )
        val relief = EmergentEventComposer.composeNext(
            hero(age = 30, ai = reliefAi), subject, SeededRNG(3L)
        )
        assertNotNull(relief)
        assertEquals(AiBeatTone.RELIEF, relief!!.tone)
    }

    // -------------------------------------------------------- content rules

    @Test
    fun `no forbidden terms in composed text or in the WP-D sources`() {
        // Built by concatenation/escapes so this scan list itself stays clean.
        val forbidden = listOf(
            "g" + "od", "g" + "oddess", "de" + "ity", "div" + "ine",
            "hea" + "ven", "celes" + "tial",
            "إل" + "ه", "آل" + "هة", "ال" + "له",
            "\u795e", "\u4ed9"
        )
        fun assertClean(where: String, text: String) {
            val lower = text.lowercase()
            for (term in forbidden) {
                assertFalse("$where contains forbidden term", lower.contains(term.lowercase()))
            }
        }
        for (template in AiEventTemplates.all) {
            val event = EmergentEventComposer.compose(template, subject, hero(), SeededRNG(11L)).event
            val texts = listOf(
                event.titleAr, event.titleEn, event.titleZh,
                event.descriptionAr, event.descriptionEn, event.descriptionZh
            ) + event.choices.flatMap { choice ->
                listOf(
                    choice.textAr, choice.textEn, choice.textZh,
                    choice.successConsequences.outcomeAr ?: "",
                    choice.successConsequences.outcomeEn ?: "",
                    choice.successConsequences.outcomeZh ?: "",
                    choice.failureConsequences.outcomeAr ?: "",
                    choice.failureConsequences.outcomeEn ?: "",
                    choice.failureConsequences.outcomeZh ?: ""
                )
            }
            texts.forEach { assertClean(template.id, it) }
        }
        val sources = listOf(
            listOf(
                "src/main/java/com/example/domain/engine/AiDirector.kt",
                "core/engine/src/main/java/com/example/domain/engine/AiDirector.kt"
            ),
            listOf(
                "src/main/java/com/example/domain/engine/EmergentEventComposer.kt",
                "core/engine/src/main/java/com/example/domain/engine/EmergentEventComposer.kt"
            ),
            listOf(
                "../story/src/main/java/com/example/data/story/AiEventTemplates.kt",
                "core/story/src/main/java/com/example/data/story/AiEventTemplates.kt"
            )
        )
        for (candidates in sources) {
            val file = candidates.map { File(it) }.firstOrNull { it.isFile }
            assertNotNull("source not found: $candidates", file)
            assertClean(file!!.path, file.readText())
        }
    }

    // ------------------------------------------------- phase 2 gates

    @Test
    fun `phase2 gates filter eligible templates`() {
        val gatedIds = setOf(
            "fam_feud_demand", "fam_family_aid", "mkt_shortage",
            "law_investigation", "law_arrest_warrant",
            "law_safe_haven_shelter", "fam_marriage_alliance_offer"
        )
        // Calm, unmarried, unseeded: every gated template is filtered
        // out (marriage offer needs an eligible house too); ungated
        // Phase 1 templates remain.
        val calmIds = EmergentEventComposer.eligibleTemplates(hero())
            .map { it.id }.toSet()
        assertTrue(calmIds.intersect(gatedIds).isEmpty())
        assertTrue("vengeance_return" in calmIds)

        // Feuding (vs player) family + spouse + extreme local price
        // + hot local hunt: feud/married/price/wanted gates open.
        // Marriage offer stays shut (already married) and safe haven
        // stays shut (heat HERE is the opposite of shelter).
        val hotAi = AiCoreState(
            director = DirectorState(tension = 60, lastEmergentAge = 20),
            families = listOf(
                FamilyAgentState(
                    familyId = "fam_lin", surname = "Lin",
                    stanceToPlayer = -80,
                    feudFamilyIds = listOf("family:player")
                )
            ),
            markets = listOf(
                MarketState(
                    regionId = "CENTRAL_PLAINS",
                    priceIndex = mapOf("GRAIN" to 2000)
                )
            ),
            wanted = listOf(
                WantedRecord(
                    regionId = "CENTRAL_PLAINS",
                    authorityId = "IMPERIAL_WATCH",
                    heat = 50, bountySilver = 500L, safeHaven = true
                ),
                WantedRecord(
                    regionId = "DESERTS", authorityId = "CITY_GUARD",
                    heat = 30, bountySilver = 150L
                )
            )
        )
        val hot = hero(ai = hotAi).copy(
            relationships = listOf(
                NpcRelationship(
                    npcId = "spouse_1", name = "Spouse", gender = Gender.FEMALE,
                    age = 28, type = RelationshipType.SPOUSE, meter = 80
                )
            )
        )
        val hotIds = EmergentEventComposer.eligibleTemplates(hot)
            .map { it.id }.toSet()
        assertTrue(
            setOf(
                "fam_feud_demand", "fam_family_aid", "mkt_shortage",
                "law_investigation", "law_arrest_warrant"
            ).all { it in hotIds }
        )
        assertFalse("fam_marriage_alliance_offer" in hotIds)
        assertFalse("law_safe_haven_shelter" in hotIds)

        // Safe haven without any pre-existing local record: heat
        // elsewhere, no heat here, shelter conditions hold.
        val havenAi = hotAi.copy(
            wanted = listOf(
                WantedRecord(
                    regionId = "DESERTS", authorityId = "CITY_GUARD",
                    heat = 30, bountySilver = 150L
                )
            )
        )
        assertTrue(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue("law_safe_haven_shelter"),
                hero(ai = havenAi)
            )
        )
        // The player's own house never opens a feud beat, and a
        // merely cold stance without grave backing does not either.
        val ownHouseAi = AiCoreState(
            families = listOf(
                FamilyAgentState(
                    familyId = "family:player", stanceToPlayer = -90,
                    feudFamilyIds = listOf("fam_lin")
                ),
                FamilyAgentState(
                    familyId = "fam_cold", stanceToPlayer = -80
                )
            )
        )
        assertFalse(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue("fam_feud_demand"),
                hero(ai = ownHouseAi)
            )
        )
        // Marriage offer: unmarried + eligible non-player house.
        val offerAi = AiCoreState(
            families = listOf(
                FamilyAgentState(
                    familyId = "family:ally", headNpcId = "ally_1",
                    memberIds = listOf("ally_1"), stanceToPlayer = 40
                )
            )
        )
        val offerHero = hero(ai = offerAi).copy(
            relationships = listOf(
                NpcRelationship(
                    npcId = "ally_1", name = "Ally", gender = Gender.FEMALE,
                    age = 26, type = RelationshipType.FRIEND, meter = 60
                )
            )
        )
        assertTrue(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue(
                    "fam_marriage_alliance_offer"
                ),
                offerHero
            )
        )

        // Arrest templates need heat >= 40; plain WANTED opens at 25.
        val warmAi = hotAi.copy(
            wanted = listOf(
                WantedRecord(
                    regionId = "CENTRAL_PLAINS",
                    authorityId = "IMPERIAL_WATCH",
                    heat = 30, bountySilver = 300L
                )
            )
        )
        val warm = hero(ai = warmAi)
        assertTrue(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue("law_investigation"), warm
            )
        )
        assertFalse(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue("law_arrest_warrant"), warm
            )
        )
        // Unknown gates degrade to eligible, never vanish.
        assertTrue(
            AiPhase2Eligibility.eligible(
                AiEventTemplates.byId.getValue("vengeance_return")
                    .copy(gate = "SOME_FUTURE_GATE"),
                hero()
            )
        )
    }

    @Test
    fun `subject kind filters template pool`() {
        val familySubject = EmergentEventComposer.AiSubject(
            id = "family:family:lin", displayName = "the Lin family"
        )
        val familyPool = EmergentEventComposer.eligibleTemplates(
            hero(), subject = familySubject
        )
        assertTrue(familyPool.none {
            it.id.startsWith("law_") || it.id.startsWith("mkt_")
        })
        assertTrue(familyPool.all {
            it.category in setOf("FAMILY", "SOCIAL")
        })
        val lawSubject = EmergentEventComposer.AiSubject(
            id = "law:IMPERIAL_WATCH", displayName = "the Imperial Watch"
        )
        val lawPool = EmergentEventComposer.eligibleTemplates(
            hero(), subject = lawSubject
        )
        assertTrue(lawPool.none {
            it.id.startsWith("fam_") || it.id.startsWith("mkt_")
        })
        val npcPool = EmergentEventComposer.eligibleTemplates(
            hero(), subject = subject
        )
        assertTrue(npcPool.none {
            it.category in setOf("FAMILY", "LAW", "MARKET")
        })
    }

}
