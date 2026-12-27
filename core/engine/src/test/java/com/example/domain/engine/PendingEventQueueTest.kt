package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.EventChoice
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.Stats
import com.example.data.model.StoryArcProgress
import com.example.data.model.StoryArcStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Engine-level contract for the persisted pending follow-up queue
 * (GameEngine.enqueuePendingFollowUp / consumePendingEvent /
 * onEventQueueResolved + advanceYear surfacing). The ViewModel mirrors
 * this queue into the display queue; removal happens on resolve, never
 * on display, and future-dated follow-ups wait for their minAge.
 */
class PendingEventQueueTest {

    private val engine = GameEngine()

    private fun event(id: String, minAge: Int = 0, maxAge: Int = 300) = GameEvent(
        id = id, category = "TEST",
        titleEn = id, titleAr = id, titleZh = id,
        descriptionEn = "Pending queue test event.",
        descriptionAr = "حدث اختبار للطابور.",
        descriptionZh = "队列测试事件。",
        minAge = minAge, maxAge = maxAge,
        choices = listOf(
            EventChoice(textEn = "Go", textAr = "اذهب", textZh = "去")
        )
    )

    private fun hero(
        age: Int = 20,
        pending: List<GameEvent> = emptyList(),
        prisonYearsLeft: Int = 0
    ): Character {
        val base = Character(
            id = "queue_hero", name = "بطل الطابور", gender = Gender.MALE,
            birthYear = 1042, currentAge = age, seed = 99L,
            stats = Stats(health = 90, wealth = 500L, reputation = 10),
            prisonYearsLeft = prisonYearsLeft
        )
        // A completed committed arc keeps the story gate closed so
        // advanceYear surfacing is decided by the queue alone.
        return base.copy(
            expansion = base.expansion.copy(
                pendingEvents = pending,
                committedBackgroundArcId = "arc_done",
                storyArcs = mapOf(
                    "arc_done" to StoryArcProgress(
                        arcId = "arc_done", status = StoryArcStatus.COMPLETED
                    )
                )
            )
        )
    }

    private fun pendingIds(character: Character): List<String> =
        character.expansion.pendingEvents.map { it.id }

    @Test
    fun `enqueue dedupes by id and caps at MAX_PENDING_EVENTS oldest first`() {
        var character = hero()
        repeat(GameEngine.MAX_PENDING_EVENTS + 2) { i ->
            character = engine.enqueuePendingFollowUp(character, event("evt_$i"))
        }
        assertEquals(GameEngine.MAX_PENDING_EVENTS, character.expansion.pendingEvents.size)
        assertEquals("evt_2", character.expansion.pendingEvents.first().id)
        assertEquals(
            "evt_${GameEngine.MAX_PENDING_EVENTS + 1}",
            character.expansion.pendingEvents.last().id
        )
        val deduped = engine.enqueuePendingFollowUp(character, event("evt_2"))
        assertEquals(pendingIds(character), pendingIds(deduped))
    }

    @Test
    fun `consume removes the exact entry and ignores unknown ids`() {
        val character = hero(pending = listOf(event("a"), event("b"), event("c")))
        assertEquals(listOf("a", "c"), pendingIds(engine.consumePendingEvent(character, "b")))
        assertEquals(listOf("a", "b", "c"), pendingIds(engine.consumePendingEvent(character, "missing")))
    }

    @Test
    fun `onEventQueueResolved consumes resolved and enqueues follow-up`() {
        val character = hero(pending = listOf(event("a"), event("deferred", minAge = 40)))
        val after = engine.onEventQueueResolved(character, "a", event("follow_up", minAge = 25))
        // The deferred entry survives; the follow-up queues behind it.
        assertEquals(listOf("deferred", "follow_up"), pendingIds(after))
        val cleared = engine.onEventQueueResolved(after, "deferred", null)
        assertEquals(listOf("follow_up"), pendingIds(cleared))
    }

    @Test
    fun `advanceYear surfaces a due pending follow-up and keeps it queued until resolve`() {
        val due = event("due_follow_up", minAge = 11, maxAge = 60)
        val future = event("future_follow_up", minAge = 30, maxAge = 60)
        val outcome = engine.advanceYear(
            character = hero(age = 10, pending = listOf(due, future)),
            allEvents = emptyList(),
            allSects = emptyList(),
            currentGossip = emptyList(),
            allEncounters = emptyList()
        )
        assertEquals(listOf("due_follow_up"), outcome.queuedEvents.map { it.id })
        // Display does not consume: both entries remain persisted, so an
        // app kill with the event on screen re-surfaces it next year.
        assertEquals(listOf("due_follow_up", "future_follow_up"), pendingIds(outcome.character))
    }

    @Test
    fun `advanceYear defers a future-dated follow-up until minAge`() {
        val future = event("future_follow_up", minAge = 30, maxAge = 60)
        val outcome = engine.advanceYear(
            character = hero(age = 10, pending = listOf(future)),
            allEvents = emptyList(),
            allSects = emptyList(),
            currentGossip = emptyList(),
            allEncounters = emptyList()
        )
        assertTrue(outcome.queuedEvents.none { it.id == "future_follow_up" })
        assertEquals(listOf("future_follow_up"), pendingIds(outcome.character))
    }

    @Test
    fun `prison defers the whole queue without dropping pending follow-ups`() {
        val due = event("due_follow_up", minAge = 15, maxAge = 60)
        val outcome = engine.advanceYear(
            character = hero(age = 20, pending = listOf(due), prisonYearsLeft = 2),
            allEvents = emptyList(),
            allSects = emptyList(),
            currentGossip = emptyList(),
            allEncounters = emptyList()
        )
        assertTrue(outcome.queuedEvents.isEmpty())
        assertEquals(listOf("due_follow_up"), pendingIds(outcome.character))
    }
}
