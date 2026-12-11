package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.ActionPointType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicSimulationTest {

    @Test
    fun `seeded rng produces identical sequence for same seed`() {
        val rngA = SeededRNG(42L)
        val rngB = SeededRNG(42L)
        val seqA = (1..25).map { rngA.nextInt(1000) }
        val seqB = (1..25).map { rngB.nextInt(1000) }
        assertEquals(seqA, seqB)
    }

    @Test
    fun `seeded rng fork is deterministic`() {
        val parentA = SeededRNG(999L)
        val parentB = SeededRNG(999L)
        val childA = parentA.fork("combat_turn_1")
        val childB = parentB.fork("combat_turn_1")
        assertEquals(childA.nextDouble(), childB.nextDouble(), 0.0)
        assertEquals(childA.nextInt(500), childB.nextInt(500))
    }

    @Test
    fun `action point engine respects green and red point budgets`() {
        val apEngine = ActionPointEngine()
        val state = ActionPointState(
            greenRemaining = 2,
            redRemaining = 1,
            blueRemaining = 1,
            canSubstituteRedWithGreen = false
        )
        assertTrue(apEngine.canSpend(state, ActionPointType.GREEN, 2))
        assertFalse(apEngine.canSpend(state, ActionPointType.GREEN, 3))
        assertTrue(apEngine.canSpend(state, ActionPointType.RED, 1))
        assertFalse(apEngine.canSpend(state, ActionPointType.RED, 2))
    }
}
