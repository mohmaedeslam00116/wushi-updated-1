package com.example.domain.engine

import com.example.data.model.Gender
import com.example.data.model.Trait
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

class SeededRNG(val seed: Long) {
    private val random = Random(seed)

    fun nextInt(range: IntRange): Int =
        if (range.first >= range.last) range.first else random.nextInt(range.first, range.last + 1)

    fun nextDouble(): Double = random.nextDouble()

    fun nextBoolean(probability: Double): Boolean =
        random.nextDouble() < probability.coerceIn(0.0, 1.0)

    fun <T> shuffle(list: List<T>): List<T> = list.shuffled(random)

    fun <T> pickWeighted(items: List<T>, weights: List<Double>): T? {
        if (items.isEmpty() || items.size != weights.size) return null
        val positiveWeights = weights.map { it.coerceAtLeast(0.0) }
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
