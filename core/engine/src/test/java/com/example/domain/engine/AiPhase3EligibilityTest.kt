package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Character
import com.example.data.model.DisasterState
import com.example.data.model.EraState
import com.example.data.model.Gender
import com.example.data.model.MigrationRecord
import com.example.data.model.TerritoryState
import com.example.data.story.AiEventTemplate
import com.example.data.story.AiEventTemplates
import com.example.data.story.AiWorldEventTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 3 world templates + gates. Calm fixture = default
 * [AiCoreState] (unseeded world, era started at age 0) at age 30 in
 * CENTRAL_PLAINS: every world template must read ineligible there,
 * and each must open only under its own live-state fixture.
 */
class AiPhase3EligibilityTest {

    private fun hero(
        age: Int = 30,
        ai: AiCoreState = AiCoreState()
    ): Character = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L
    ).let { it.copy(expansion = it.expansion.copy(ai = ai)) }

    private fun template(id: String): AiEventTemplate =
        AiWorldEventTemplates.templates.first { it.id == id }

    private fun eligible(id: String, character: Character): Boolean =
        AiPhase3Eligibility.eligible(template(id), character)

    private fun contestedHere(exhaustion: Int = 40) = AiCoreState(
        territories = listOf(
            TerritoryState(
                regionId = "CENTRAL_PLAINS",
                controllerSectId = "sect_a", control = 55,
                contestedBySectId = "sect_b",
                warExhaustion = exhaustion, lastChangeAge = 28
            )
        )
    )

    private fun disaster(
        kind: String, phase: String, severity: Int = 60,
        region: String = "CENTRAL_PLAINS"
    ) = AiCoreState(
        disasters = listOf(
            DisasterState(
                id = "d1", kind = kind, regionId = region,
                severity = severity, phase = phase, startedAge = 29,
                yearsLeft = 2
            )
        )
    )

    // ---------------------------------------------------------- catalog

    @Test
    fun `ten world templates with unique ids in the catalog`() {
        val ids = AiWorldEventTemplates.templates.map { it.id }
        assertEquals(10, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.startsWith("world_") })
        // World templates concat into AiEventTemplates.all, so every
        // world id must resolve there and no catalog id may collide
        // (byId would silently drop a duplicate).
        val catalogIds = AiEventTemplates.all.map { it.id }.toSet()
        assertTrue(ids.all { it in catalogIds })
        assertEquals(
            AiEventTemplates.all.size,
            AiEventTemplates.byId.size
        )
    }

    @Test
    fun `templates are trilingual slotted with bounded choices`() {
        for (template in AiWorldEventTemplates.templates) {
            assertTrue(template.id, template.gate.isNotBlank())
            assertTrue(template.id, template.actors.size >= 4)
            assertTrue(template.id, template.motives.size >= 4)
            assertTrue(template.id, template.places.size >= 4)
            assertTrue(template.id, template.complications.size >= 4)
            assertTrue(template.id, template.choices.size in 2..3)
            assertEquals(template.id, 384L, template.combinationCount)
            for (text in listOf(template.title, template.body)) {
                assertTrue(template.id, text.ar.isNotBlank())
                assertTrue(template.id, text.en.isNotBlank())
                assertTrue(template.id, text.zh.isNotBlank())
            }
            for (placeholder in listOf(
                "{actor}", "{motive}", "{place}", "{complication}"
            )) {
                assertTrue(
                    "${template.id} body missing $placeholder",
                    template.body.ar.contains(placeholder) &&
                        template.body.en.contains(placeholder) &&
                        template.body.zh.contains(placeholder)
                )
            }
            for (choice in template.choices) {
                assertTrue(template.id, choice.text.ar.isNotBlank())
                assertTrue(template.id, choice.text.en.isNotBlank())
                assertTrue(template.id, choice.text.zh.isNotBlank())
                for (cons in listOf(choice.success, choice.failure)) {
                    assertTrue(template.id, cons.wealth in -300L..350L)
                    assertTrue(template.id, cons.health >= -10)
                    assertTrue(template.id, cons.bountyDelta <= 120L)
                }
                // Success always narrates trilingually; a guaranteed
                // choice (chance 1.0) has no failure branch to narrate.
                assertTrue(template.id, !choice.success.outcomeAr.isNullOrBlank())
                assertTrue(template.id, !choice.success.outcomeEn.isNullOrBlank())
                assertTrue(template.id, !choice.success.outcomeZh.isNullOrBlank())
                if (choice.chance < 1.0) {
                    assertTrue(template.id, !choice.failure.outcomeAr.isNullOrBlank())
                    assertTrue(template.id, !choice.failure.outcomeEn.isNullOrBlank())
                    assertTrue(template.id, !choice.failure.outcomeZh.isNullOrBlank())
                }
            }
        }
    }

    // ------------------------------------------------------ calm fixture

    @Test
    fun `no world template surfaces in a calm unseeded world`() {
        val calm = hero()
        for (template in AiWorldEventTemplates.templates) {
            assertFalse(
                template.id,
                AiPhase3Eligibility.eligible(template, calm)
            )
        }
    }

    // --------------------------------------------------------- each gate

    @Test
    fun `siege and smuggling need the player's region contested`() {
        val war = hero(ai = contestedHere())
        assertTrue(eligible("world_siege_levy", war))
        assertTrue(eligible("world_contested_smuggling", war))
        // War elsewhere does not open the local beats.
        val distant = hero(
            ai = AiCoreState(
                territories = listOf(
                    TerritoryState(
                        regionId = "ASHEN_WASTES",
                        controllerSectId = "sect_a",
                        contestedBySectId = "sect_b"
                    )
                )
            )
        )
        assertFalse(eligible("world_siege_levy", distant))
        assertFalse(eligible("world_contested_smuggling", distant))
        // ...but it does send refugees.
        assertTrue(eligible("world_war_refugees", distant))
    }

    @Test
    fun `refugees also arrive after a recent migration here`() {
        val arrived = hero(
            ai = AiCoreState(
                migrations = listOf(
                    MigrationRecord(
                        age = 28, fromRegionId = "ASHEN_WASTES",
                        toRegionId = "CENTRAL_PLAINS", households = 40,
                        reason = "WAR"
                    )
                )
            )
        )
        assertTrue(eligible("world_war_refugees", arrived))
        assertTrue(eligible("world_migration_caravan", arrived))
        // An old migration opens neither.
        val old = hero(
            ai = AiCoreState(
                migrations = listOf(
                    MigrationRecord(
                        age = 20, fromRegionId = "ASHEN_WASTES",
                        toRegionId = "CENTRAL_PLAINS", households = 40,
                        reason = "WAR"
                    )
                )
            )
        )
        assertFalse(eligible("world_war_refugees", old))
        assertFalse(eligible("world_migration_caravan", old))
    }

    @Test
    fun `famine relief needs a real local famine`() {
        assertTrue(
            eligible(
                "world_famine_relief",
                hero(ai = disaster("FAMINE", "ACTIVE", severity = 60))
            )
        )
        assertTrue(
            eligible(
                "world_famine_relief",
                hero(ai = disaster("FAMINE", "RECOVERY", severity = 30))
            )
        )
        // Too mild, merely forewarned, or elsewhere: closed.
        assertFalse(
            eligible(
                "world_famine_relief",
                hero(ai = disaster("FAMINE", "ACTIVE", severity = 10))
            )
        )
        assertFalse(
            eligible(
                "world_famine_relief",
                hero(ai = disaster("FAMINE", "WARNING", severity = 80))
            )
        )
        assertFalse(
            eligible(
                "world_famine_relief",
                hero(
                    ai = disaster(
                        "FAMINE", "ACTIVE", severity = 80,
                        region = "VERDANT_BASIN"
                    )
                )
            )
        )
    }

    @Test
    fun `warning preparation needs a local warning phase`() {
        assertTrue(
            eligible(
                "world_disaster_warning",
                hero(ai = disaster("FLOOD", "WARNING", severity = 50))
            )
        )
        assertFalse(
            eligible(
                "world_disaster_warning",
                hero(ai = disaster("FLOOD", "ACTIVE", severity = 50))
            )
        )
        assertFalse(
            eligible(
                "world_disaster_warning",
                hero(
                    ai = disaster(
                        "FLOOD", "WARNING", severity = 50,
                        region = "JADE_ARCHIPELAGO"
                    )
                )
            )
        )
    }

    @Test
    fun `mine rescue needs an active local collapse`() {
        assertTrue(
            eligible(
                "world_mine_collapse",
                hero(ai = disaster("MINE_COLLAPSE", "ACTIVE"))
            )
        )
        assertFalse(
            eligible(
                "world_mine_collapse",
                hero(ai = disaster("MINE_COLLAPSE", "RECOVERY"))
            )
        )
        assertFalse(
            eligible(
                "world_mine_collapse",
                hero(ai = disaster("FLOOD", "ACTIVE"))
            )
        )
    }

    @Test
    fun `plague gates locally or when severe anywhere`() {
        assertTrue(
            eligible(
                "world_plague_quarantine",
                hero(ai = disaster("PLAGUE", "ACTIVE", severity = 20))
            )
        )
        assertTrue(
            eligible(
                "world_plague_quarantine",
                hero(
                    ai = disaster(
                        "PLAGUE", "ACTIVE", severity = 70,
                        region = "COASTS"
                    )
                )
            )
        )
        assertFalse(
            eligible(
                "world_plague_quarantine",
                hero(
                    ai = disaster(
                        "PLAGUE", "ACTIVE", severity = 30,
                        region = "COASTS"
                    )
                )
            )
        )
    }

    @Test
    fun `era dawn only in the era's first years`() {
        val dawn = hero(
            ai = AiCoreState(
                era = EraState(kind = "TURMOIL", startedAge = 29)
            )
        )
        assertTrue(eligible("world_era_dawn", dawn))
        val settled = hero(
            ai = AiCoreState(
                era = EraState(kind = "TURMOIL", startedAge = 20)
            )
        )
        assertFalse(eligible("world_era_dawn", settled))
    }

    @Test
    fun `peace envoy needs a fresh truce or exhausted war`() {
        val truce = hero(
            ai = AiCoreState(
                territories = listOf(
                    TerritoryState(
                        regionId = "CENTRAL_PLAINS",
                        controllerSectId = "sect_a", control = 70,
                        warExhaustion = 80, truceUntilAge = 40,
                        lastChangeAge = 29, truceSettledAge = 29
                    )
                )
            )
        )
        assertTrue(eligible("world_peace_envoy", truce))
        // Exhausted open war also opens it.
        assertTrue(
            eligible(
                "world_peace_envoy",
                hero(ai = contestedHere(exhaustion = 85))
            )
        )
        // A fresh-ish war with low exhaustion does not.
        assertFalse(
            eligible(
                "world_peace_envoy",
                hero(ai = contestedHere(exhaustion = 40))
            )
        )
        // An ancient truce does not.
        val ancient = hero(
            ai = AiCoreState(
                territories = listOf(
                    TerritoryState(
                        regionId = "CENTRAL_PLAINS",
                        controllerSectId = "sect_a", control = 70,
                        truceUntilAge = 40, lastChangeAge = 10
                    )
                )
            )
        )
        assertFalse(eligible("world_peace_envoy", ancient))
    }

    // ------------------------------------------------------ conventions

    @Test
    fun `unknown and empty gates read eligible like phase 2`() {
        val calm = hero()
        val unknown = template("world_siege_levy")
            .copy(gate = "WORLD_FUTURE_GATE")
        assertTrue(AiPhase3Eligibility.eligible(unknown, calm))
        val ungated = template("world_siege_levy").copy(gate = "")
        assertTrue(AiPhase3Eligibility.eligible(ungated, calm))
        // A Phase 2 gate is unknown here and must not be blocked.
        val phase2 = template("world_siege_levy").copy(gate = "WANTED")
        assertTrue(AiPhase3Eligibility.eligible(phase2, calm))
    }

    @Test
    fun `age floor applies even when the gate is open`() {
        val child = hero(age = 12, ai = contestedHere())
        assertFalse(eligible("world_siege_levy", child))
        assertFalse(eligible("world_contested_smuggling", child))
        val teen = hero(age = 17, ai = contestedHere())
        assertTrue(eligible("world_siege_levy", teen))
        assertFalse(eligible("world_contested_smuggling", teen))
    }

    @Test
    fun `legacy region names canonicalize to the player's region`() {
        // MOUNTAINS is the legacy alias of NORTHERN_PLAINS; a disaster
        // stamped with it must not match CENTRAL_PLAINS, while a
        // legacy CENTRAL alias must.
        val legacyHere = hero(
            ai = disaster(
                "FAMINE", "ACTIVE", severity = 60,
                region = "IMMORTAL_SKY_DOMINION"
            )
        )
        assertTrue(eligible("world_famine_relief", legacyHere))
    }
}
