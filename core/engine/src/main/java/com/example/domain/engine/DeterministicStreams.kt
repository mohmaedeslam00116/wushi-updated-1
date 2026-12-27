package com.example.domain.engine

/**
 * Deterministic per-action RNG streams.
 *
 * Audit finding: combat / escape / negotiation / crafting rolled with
 * `SeededRNG(System.nanoTime())`, so the same life seed could never replay
 * the same life. The fix is not a new PRNG (see the SplitMix64 note in
 * [SeededRNG]) but a stable stream address per action:
 *
 *     val rng = DeterministicStreams.forAction(
 *         seed = character.seed,
 *         age = character.currentAge,
 *         counter = character.expansion.actionCounter,
 *         stream = "combat"
 *     )
 *     // ... resolve the action with rng, then persist actionCounter + 1
 *     // in the same save as the action's outcome.
 *
 * The counter (persisted in expansionJson, additive with default 0) makes
 * two actions in the same year independent, while the stream name keeps
 * systems from reshuffling each other when a roll is added to one of them.
 * Replaying the same seed + same action sequence reproduces every roll.
 */
object DeterministicStreams {

    /**
     * Stream for one player action. [stream] names the system
     * ("combat", "escape", "negotiation", "crafting", ...); [counter] is
     * the character's persisted action counter at the moment of the action.
     */
    fun forAction(seed: Long, age: Int, counter: Long, stream: String): SeededRNG =
        SeededRNG(SeededRNG.getAgeSeed(seed, age)).fork("$stream#$counter")
}
