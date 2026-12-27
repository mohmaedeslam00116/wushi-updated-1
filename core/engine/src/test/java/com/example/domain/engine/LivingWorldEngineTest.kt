package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.EventChoice
import com.example.data.model.EchoBranch
import com.example.data.model.EchoThread
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.LivingWorldState
import com.example.data.model.Obligation
import com.example.data.model.ObligationKind
import com.example.data.model.Rumor
import com.example.data.model.RumorTone
import com.example.data.model.Stats
import com.example.data.story.LivingWorldCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingWorldEngineTest {

    private val engine = LivingWorldEngine()

    private fun hero(age: Int = 20, livingWorld: LivingWorldState = LivingWorldState()) = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L,
        stats = Stats(reputation = 40)
    ).let { it.copy(expansion = it.expansion.copy(livingWorld = livingWorld)) }

    @Test
    fun `catalog chains are well formed`() {
        assertEquals(12, LivingWorldCatalog.chains.size)
        for (chain in LivingWorldCatalog.chains) {
            assertEquals(3, chain.stages.size)
            for (stage in chain.stages) {
                val event = stage.build(EchoBranch.KIND, "س")
                assertEquals(event.choices.size, stage.branches.size)
                assertTrue(event.titleAr.isNotBlank() && event.descriptionAr.isNotBlank())
            }
        }
    }

    @Test
    fun `due echo returns the remembered branch years later`() {
        val thread = EchoThread(
            chainId = "chain_orphan_sword", stage = 1, branch = EchoBranch.CRUEL,
            dueAge = 24, originAge = 17, npcName = "شياو يو"
        )
        val character = hero(age = 24, livingWorld = LivingWorldState(echoes = listOf(thread)))
        val (_, event) = engine.nextForcedEvent(character, SeededRNG(1L))
        assertNotNull(event)
        assertEquals("lw_orphan_sword_1", event!!.id)
        assertTrue(event.descriptionAr.contains("سيف أبي"))
    }

    @Test
    fun `kind choice schedules next stage and creates a favor`() {
        val chain = LivingWorldCatalog.chainsById.getValue("chain_orphan_sword")
        val thread = EchoThread(chain.id, stage = 0, dueAge = 20, originAge = 20, npcName = "شياو يو")
        val character = hero(age = 20, livingWorld = LivingWorldState(echoes = listOf(thread)))
        val event = chain.stages[0].build(EchoBranch.NEUTRAL, "شياو يو")
        val after = engine.onEventResolved(character, event, event.choices[0], true, SeededRNG(5L))
        val lw = after.expansion.livingWorld
        val updated = lw.echoes.single()
        assertEquals(1, updated.stage)
        assertEquals(EchoBranch.KIND, updated.branch)
        assertTrue(updated.dueAge in 24..27)
        assertTrue(lw.obligations.any { it.kind == ObligationKind.FAVOR_OWED_TO_PLAYER })
    }

    @Test
    fun `cruel choice creates a grudge obligation`() {
        val chain = LivingWorldCatalog.chainsById.getValue("chain_beggar_elder")
        val thread = EchoThread(chain.id, stage = 0, dueAge = 20, originAge = 20, npcName = "العجوز")
        val character = hero(age = 20, livingWorld = LivingWorldState(echoes = listOf(thread)))
        val event = chain.stages[0].build(EchoBranch.NEUTRAL, "العجوز")
        val after = engine.onEventResolved(character, event, event.choices[1], true, SeededRNG(5L))
        assertTrue(
            after.expansion.livingWorld.obligations.any { it.kind == ObligationKind.GRUDGE_AGAINST_PLAYER }
        )
    }

    @Test
    fun `rumor spreads and distorts deterministically`() {
        val rumor = Rumor(
            id = "r1", topicId = "rumor_sword_god", tone = RumorTone.HEROIC,
            spread = 50, distortion = 20, bornAge = 18
        )
        val character = hero(age = 20, livingWorld = LivingWorldState(rumors = listOf(rumor)))
        val a = engine.tickYear(character, emptyList(), SeededRNG(9L))
        val b = engine.tickYear(character, emptyList(), SeededRNG(9L))
        assertEquals(a.expansion.livingWorld.rumors, b.expansion.livingWorld.rumors)
        val after = a.expansion.livingWorld.rumors.single()
        assertTrue(after.spread > 50)
        assertTrue(after.distortion >= 20)
    }

    @Test
    fun `rumor crisis forces a reckoning event`() {
        val rumor = Rumor(
            id = "r1", topicId = "rumor_demon_heart", tone = RumorTone.TERRIFYING,
            spread = 85, distortion = 70, bornAge = 15
        )
        val character = hero(age = 20, livingWorld = LivingWorldState(rumors = listOf(rumor)))
        val (_, event) = engine.nextForcedEvent(character, SeededRNG(2L))
        assertEquals("${LivingWorldEngine.RUMOR_CRISIS_ID}:r1", event?.id)
    }

    @Test
    fun `due obligation surfaces and settles`() {
        val obligation = Obligation(
            id = "o1", kind = ObligationKind.GRUDGE_AGAINST_PLAYER, npcName = "خصم",
            createdAge = 14, dueAge = 20
        )
        val character = hero(age = 20, livingWorld = LivingWorldState(obligations = listOf(obligation)))
        val (_, event) = engine.nextForcedEvent(character, SeededRNG(3L))
        assertEquals("${LivingWorldEngine.OBLIGATION_ID}:o1", event?.id)
        val after = engine.onEventResolved(character, event!!, event.choices[0], true, SeededRNG(3L))
        assertTrue(after.expansion.livingWorld.obligations.single().settled)
    }

    @Test
    fun `major event gap prevents forced-event spam`() {
        val rumor = Rumor(
            id = "r1", topicId = "rumor_demon_heart", tone = RumorTone.TERRIFYING,
            spread = 85, distortion = 70, bornAge = 15
        )
        val character = hero(
            age = 20,
            livingWorld = LivingWorldState(rumors = listOf(rumor), lastMajorEventAge = 20)
        )
        val (_, event) = engine.nextForcedEvent(character, SeededRNG(2L))
        assertNull(event)
    }

    @Test
    fun `old save defaults are empty and safe`() {
        val state = LivingWorldState()
        assertTrue(state.echoes.isEmpty() && state.rumors.isEmpty() && state.obligations.isEmpty())
        val character = hero()
        val ticked = engine.tickYear(character, listOf("sect_a"), SeededRNG(4L))
        assertTrue(ticked.expansion.livingWorld.newsArchive.size <= 1)
    }

    @Test
    fun `broken first echo does not wedge a valid second due echo`() {
        val broken = EchoThread(
            chainId = "chain_removed_content", stage = 0, branch = EchoBranch.KIND,
            dueAge = 18, originAge = 15, npcName = "شبح"
        )
        val valid = EchoThread(
            chainId = "chain_orphan_sword", stage = 1, branch = EchoBranch.CRUEL,
            dueAge = 24, originAge = 17, npcName = "شياو يو"
        )
        val character = hero(
            age = 24,
            livingWorld = LivingWorldState(echoes = listOf(broken, valid))
        )
        // The broken thread is skipped, never wedging the queue.
        val (_, event) = engine.nextDueEchoEvent(character)
        assertEquals("lw_orphan_sword_1", event?.id)
        // The yearly tick resolves the broken thread in place.
        val ticked = engine.tickYear(character, emptyList(), SeededRNG(6L))
        val echoes = ticked.expansion.livingWorld.echoes
        assertTrue(echoes.first { it.chainId == "chain_removed_content" }.resolved)
        assertFalse(echoes.first { it.chainId == "chain_orphan_sword" }.resolved)
        val (_, afterTickEvent) = engine.nextDueEchoEvent(ticked)
        assertEquals("lw_orphan_sword_1", afterTickEvent?.id)
    }

    @Test
    fun `settling an obligation hits the exact identity when two are due`() {
        val first = Obligation(
            id = "o1", kind = ObligationKind.GRUDGE_AGAINST_PLAYER, npcName = "الأول",
            createdAge = 12, dueAge = 18
        )
        val second = Obligation(
            id = "o2", kind = ObligationKind.DEBT_OWED_BY_PLAYER, npcName = "الثاني",
            createdAge = 14, dueAge = 20
        )
        val character = hero(
            age = 20,
            livingWorld = LivingWorldState(obligations = listOf(first, second))
        )
        // Event for the second obligation, while the first is also due:
        // identity suffix must settle o2 only, not the earliest due.
        val settleChoice = EventChoice(
            textEn = "Settle it honorably", textAr = "سوِّ الأمر بشرف", textZh = "体面了结"
        )
        val event = GameEvent(
            id = "${LivingWorldEngine.OBLIGATION_ID}:o2", category = "SOCIAL",
            titleEn = "Debt Due", titleAr = "دَين مستحق", titleZh = "旧账清算",
            descriptionEn = "A debt is called in.", descriptionAr = "حان وقت سداد الدين.",
            descriptionZh = "多年旧事，今日清算。",
            minAge = 0, maxAge = 300, choices = listOf(settleChoice)
        )
        val after = engine.onEventResolved(character, event, settleChoice, true, SeededRNG(3L))
        val obligations = after.expansion.livingWorld.obligations
        assertFalse(obligations.first { it.id == "o1" }.settled)
        assertTrue(obligations.first { it.id == "o2" }.settled)
    }

    @Test
    fun `unmatched choice takes the neutral branch, never branch zero`() {
        val chain = LivingWorldCatalog.chainsById.getValue("chain_orphan_sword")
        val thread = EchoThread(chain.id, stage = 0, dueAge = 20, originAge = 20, npcName = "شياو يو")
        val character = hero(age = 20, livingWorld = LivingWorldState(echoes = listOf(thread)))
        val event = chain.stages[0].build(EchoBranch.NEUTRAL, "شياو يو")
        // Branch 0 of this stage is KIND (creates a favor); a choice that
        // is not part of the event must not coerce to it.
        val foreignChoice = EventChoice(
            textEn = "A choice from another event", textAr = "خيار من حدث آخر", textZh = "别处的选择"
        )
        val after = engine.onEventResolved(character, event, foreignChoice, true, SeededRNG(5L))
        val lw = after.expansion.livingWorld
        val updated = lw.echoes.single()
        assertEquals(1, updated.stage)
        assertEquals(EchoBranch.NEUTRAL, updated.branch)
        assertTrue(updated.dueAge in 25..28)
        assertTrue(lw.obligations.isEmpty())
    }
}
