package com.example.domain.engine

import com.example.data.model.Gender
import com.example.data.model.Trait
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Seeded RNG over kotlin.random.Random.
 *
 * Future decision (deliberately NOT done in this delivery): replacing the
 * internals with an owned SplitMix64 would make sequences stable across
 * Kotlin versions/platforms forever, but it would also reshuffle every
 * existing life seed's outcomes. That is a save-compatibility decision for
 * the owner, to be taken once, with pinned-output tests — not a drive-by
 * refactor. Until then, per-action determinism comes from
 * [DeterministicStreams.forAction] addressing, not from the core sequence.
 */
class SeededRNG(val seed: Long) {
    private val random = Random(seed)

    fun nextInt(range: IntRange): Int {
        if (range.first >= range.last) return range.first
        // Long math: range.last + 1 overflows when last == Int.MAX_VALUE.
        val span = range.last.toLong() - range.first.toLong() + 1L
        return (range.first.toLong() + (random.nextDouble() * span).toLong()
            .coerceAtMost(span - 1L)).toInt()
    }

    /**
     * Independent sub-stream for one purpose (events, combat, world...).
     * Adding a roll to one system must not reshuffle every other system,
     * which is what a single shared stream does. The stream name is hashed
     * with FNV-1a (owned here, stable across Kotlin versions/platforms).
     */
    fun fork(stream: String): SeededRNG {
        var hash = -3750763034362895579L // FNV-1a 64 offset basis
        for (ch in stream) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L // FNV prime
        }
        return SeededRNG(seed xor hash)
    }

    fun nextDouble(): Double = random.nextDouble()

    fun nextBoolean(probability: Double): Boolean =
        random.nextDouble() < (if (probability.isFinite()) probability else 0.0).coerceIn(0.0, 1.0)

    fun <T> shuffle(list: List<T>): List<T> = list.shuffled(random)

    fun <T> pickWeighted(items: List<T>, weights: List<Double>): T? {
        if (items.isEmpty() || items.size != weights.size) return null
        val positiveWeights = weights.map { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 }
        val total = positiveWeights.sum()
        if (total <= 0.0) return items[random.nextInt(items.size)]
        var roll = random.nextDouble() * total
        for (i in items.indices) {
            roll -= positiveWeights[i]
            if (roll <= 0.0) return items[i]
        }
        return items.last()
    }

    fun nextNormal(mean: Double, stdDev: Double): Double {
        val u1 = random.nextDouble().coerceAtLeast(1e-9)
        val u2 = random.nextDouble()
        val z0 = sqrt(-2.0 * ln(u1)) * cos(2.0 * Math.PI * u2)
        return mean + z0 * stdDev
    }

    companion object {
        fun generateLifeSeed(
            name: String,
            gender: Gender,
            birthYear: Int,
            traits: List<Trait>
        ): Long {
            val traitHash = traits.sortedBy { it.ordinal }.fold(17L) { acc, t -> acc * 31L + t.ordinal }
            return name.hashCode().toLong() * 31L +
                gender.ordinal * 1000L +
                birthYear * 100L +
                traitHash
        }

        fun getAgeSeed(lifeSeed: Long, age: Int): Long = lifeSeed + age * 1000L
    }
}
