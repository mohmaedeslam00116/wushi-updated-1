package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeededRNGTest {

    @Test
    fun `fork streams are deterministic and independent of parent rolls`() {
        val a = SeededRNG(7L)
        repeat(50) { a.nextInt(0..1000) } // parent rolls must not move the fork
        val forkA = a.fork("events")
        val eventsA = (1..10).map { forkA.nextInt(0..999) }
        val forkB = SeededRNG(7L).fork("events")
        val eventsB = (1..10).map { forkB.nextInt(0..999) }
        val forkC = SeededRNG(7L).fork("combat")
        val combat = (1..10).map { forkC.nextInt(0..999) }
        assertEquals(eventsA, eventsB)
        assertNotEquals(eventsA, combat)
    }

    @Test
    fun `pickWeighted ignores NaN and infinite weights`() {
        val rng = SeededRNG(1L)
        repeat(20) {
            val picked = rng.pickWeighted(listOf("a", "b", "c"), listOf(Double.NaN, 1.0, Double.POSITIVE_INFINITY))
            assertEquals("b", picked)
        }
        assertNull(rng.pickWeighted(emptyList<String>(), emptyList()))
    }

    @Test
    fun `nextInt survives the full Int range and degenerate ranges`() {
        val rng = SeededRNG(3L)
        repeat(100) { rng.nextInt(Int.MIN_VALUE..Int.MAX_VALUE) } // must not overflow/crash
        assertEquals(5, rng.nextInt(5..5))
        assertEquals(9, rng.nextInt(9..2))
        repeat(100) { assertTrue(rng.nextInt(2..4) in 2..4) }
    }

    @Test
    fun `nextBoolean treats NaN as never`() {
        val rng = SeededRNG(11L)
        repeat(50) { assertEquals(false, rng.nextBoolean(Double.NaN)) }
        repeat(50) { assertEquals(true, rng.nextBoolean(1.0)) }
    }

    @Test
    fun `forAction streams are reproducible per seed age counter and stream`() {
        fun sequence(seed: Long, age: Int, counter: Long, stream: String): List<Int> {
            val rng = DeterministicStreams.forAction(seed, age, counter, stream)
            return (1..25).map { rng.nextInt(0..999_999) }
        }
        val base = sequence(seed = 4242L, age = 20, counter = 7L, stream = "combat")
        // Same address -> identical sequence (replay / reload safety).
        assertEquals(base, sequence(seed = 4242L, age = 20, counter = 7L, stream = "combat"))
        // Next action in the same year -> new roll, never a repeat.
        assertNotEquals(base, sequence(seed = 4242L, age = 20, counter = 8L, stream = "combat"))
        // Different system stream -> independent sequence.
        assertNotEquals(base, sequence(seed = 4242L, age = 20, counter = 7L, stream = "escape"))
        // Different age or life seed -> independent sequence.
        assertNotEquals(base, sequence(seed = 4242L, age = 21, counter = 7L, stream = "combat"))
        assertNotEquals(base, sequence(seed = 4243L, age = 20, counter = 7L, stream = "combat"))
    }
}
