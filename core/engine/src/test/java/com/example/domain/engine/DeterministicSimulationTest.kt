package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.ActionPointType
import com.example.data.model.Gender
import com.example.data.model.Trait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicSimulationTest {

    @Test
    fun `seeded rng produces identical sequence for same seed`() {
        val rngA = SeededRNG(42L)
        val rngB = SeededRNG(42L)
        val seqA = (1..25).map { rngA.nextInt(0..999) }
        val seqB = (1..25).map { rngB.nextInt(0..999) }
        assertEquals(seqA, seqB)
    }

    @Test
    fun `seeded rng life and age seeds are deterministic`() {
        val seedA = SeededRNG.generateLifeSeed("Lin", Gender.MALE, 1024, listOf(Trait.BRAVE))
        val seedB = SeededRNG.generateLifeSeed("Lin", Gender.MALE, 1024, listOf(Trait.BRAVE))
        assertEquals(seedA, seedB)
        assertEquals(SeededRNG.getAgeSeed(seedA, 18), SeededRNG.getAgeSeed(seedB, 18))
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
