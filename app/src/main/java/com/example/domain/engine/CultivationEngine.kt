package com.example.domain.engine

import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.Stage
import com.example.data.model.Trait

class CultivationEngine {

    fun requiresPillForNextBreakthrough(character: Character): Boolean =
        character.cultivation.rank >= 9

    fun hasBreakthroughPill(character: Character): Boolean =
        character.inventory.any { it.id == "pill_qi" && it.quantity > 0 }

    fun canAttemptBreakthrough(character: Character): Boolean {
        val c = character.cultivation
        val atMax = c.realm == Realm.PROFOUND_UNITY && c.stage == Stage.PEAK && c.rank >= 9
        val qiReady = c.qiCurrent >= (c.qiPool * 0.80).toInt()
        val pillReady = !requiresPillForNextBreakthrough(character) || hasBreakthroughPill(character)
        return !atMax &&
            c.deviation == QiDeviationSeverity.NONE &&
            c.progress >= 100 &&
            character.stats.qi >= 25 &&
            character.currentAge >= 12 &&
            qiReady &&
            pillReady
    }

    fun breakthroughBlocker(character: Character): String? {
        val c = character.cultivation
        val atMax = c.realm == Realm.PROFOUND_UNITY && c.stage == Stage.PEAK && c.rank >= 9
        if (atMax) return "MAX"
        if (c.progress < 100 || character.currentAge < 12) return null
        if (c.deviation != QiDeviationSeverity.NONE) return "DEV"
        if (character.stats.qi < 25) return "STAT_QI"
        if (c.qiCurrent < (c.qiPool * 0.80).toInt()) return "QI"
        if (requiresPillForNextBreakthrough(character) && !hasBreakthroughPill(character)) return "PILL"
        return null
    }

    fun checkSpontaneousDeviation(character: Character, rng: SeededRNG): QiDeviationSeverity {
        if (character.cultivation.deviation != QiDeviationSeverity.NONE) return character.cultivation.deviation
        val instability = when {
            character.cultivation.progress > 110 -> 0.12
            character.stats.karma <= -65 -> 0.08
            else -> 0.0
        }
        return if (instability > 0.0 && rng.nextBoolean(instability)) {
            QiDeviationSeverity.MINOR
        } else QiDeviationSeverity.NONE
    }

    fun calculateBreakthroughChance(character: Character): Double {
        val c = character.cultivation
        val hasMaster = character.relationships.any { it.type == RelationshipType.MASTER && it.isAlive }
        val hasPill = hasBreakthroughPill(character)
        val ambitiousBonus = if (Trait.AMBITIOUS in character.traits) 0.05 else 0.0
        val geniusBonus = if (Trait.GENIUS in character.traits) 0.07 else 0.0
        val masterBonus = if (hasMaster) 0.10 else 0.0
        val pillBonus = if (hasPill) 0.14 else 0.0
        val base = 0.56 + (c.comprehension / 360.0) + (c.bodyPurity / 450.0)
        return (base + ambitiousBonus + geniusBonus + masterBonus + pillBonus).coerceIn(0.25, 0.95)
    }

    fun attemptBreakthrough(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, BreakthroughResult> {
        if (!canAttemptBreakthrough(character)) {
            return character to BreakthroughResult(
                success = false,
                newCultivation = character.cultivation,
                deviation = character.cultivation.deviation,
                healthDelta = 0,
                summaryEn = "Breakthrough requirements are not yet met.",
                summaryAr = "لم تستوفِ شروط الاختراق الروحي بعد.",
                summaryZh = "尚未满足突破条件。"
            )
        }
        val chance = calculateBreakthroughChance(character)
        val success = rng.nextBoolean(chance)

        val updatedInventory = character.inventory.toMutableList()
        val pillIdx = updatedInventory.indexOfFirst { it.id == "pill_qi" && it.quantity > 0 }
        if (pillIdx >= 0) {
            val pill = updatedInventory[pillIdx]
            if (pill.quantity <= 1) updatedInventory.removeAt(pillIdx)
            else updatedInventory[pillIdx] = pill.copy(quantity = pill.quantity - 1)
        }

        if (success) {
            val nextCult = advanceCultivationTier(character.cultivation)
            val newStats = character.stats.copy(
                qi = character.stats.qi + 10,
                health = character.stats.health + 5,
                reputation = character.stats.reputation + 6
            ).clamped()
            val updatedChar = character.copy(
                stats = newStats,
                cultivation = nextCult,
                inventory = updatedInventory
            )
            return updatedChar to BreakthroughResult(
                success = true,
                newCultivation = nextCult,
                deviation = QiDeviationSeverity.NONE,
                healthDelta = 5,
                summaryEn = "Breakthrough succeeded! Reached ${nextCult.realm.labelEn} (${nextCult.stage.labelEn}).",
                summaryAr = "نجح الاختراق الروحي! ارتقيت إلى ${nextCult.realm.labelAr} (${nextCult.stage.labelAr}).",
                summaryZh = "突破成功！境界晋升至${nextCult.realm.labelZh}·${nextCult.stage.labelZh}。"
            )
        } else {
            val roll = rng.nextDouble()
            val severity = when {
                roll < 0.65 -> QiDeviationSeverity.MINOR
                roll < 0.92 -> QiDeviationSeverity.MAJOR
                else -> QiDeviationSeverity.SEVERE
            }
            val (healthPenalty, progressSetback, treatYears) = when (severity) {
                QiDeviationSeverity.MINOR -> Triple(-10, -25, 1)
                QiDeviationSeverity.MAJOR -> Triple(-22, -45, 2)
                QiDeviationSeverity.SEVERE -> Triple(-38, -75, 3)
                QiDeviationSeverity.NONE -> Triple(0, 0, 0)
            }
            val failedCult = character.cultivation.copy(
                progress = (character.cultivation.progress + progressSetback).coerceAtLeast(0),
                deviation = severity,
                treatmentYearsLeft = treatYears
            )
            val newStats = character.stats.copy(
                health = character.stats.health + healthPenalty
            ).clamped()
            val updatedChar = character.copy(
                stats = newStats,
                cultivation = failedCult,
                inventory = updatedInventory,
                isAlive = newStats.health > 0,
                causeOfDeath = if (newStats.health <= 0) "Severe Qi Deviation during breakthrough" else null
            )
            return updatedChar to BreakthroughResult(
                success = false,
                newCultivation = failedCult,
                deviation = severity,
                healthDelta = healthPenalty,
                summaryEn = "Breakthrough failed! Suffered ${severity.labelEn}.",
                summaryAr = "فشل الاختراق الروحي! أصبت بـ ${severity.labelAr}.",
                summaryZh = "突破失败！遭遇${severity.labelZh}。"
            )
        }
    }

    fun treatQiDeviation(character: Character): Character {
        if (character.cultivation.deviation == QiDeviationSeverity.NONE) return character
        val cost = 100L
        if (character.stats.wealth < cost) return character
        val newStats = character.stats.copy(
            wealth = character.stats.wealth - cost,
            health = character.stats.health + 15
        ).clamped()
        val clearedCult = character.cultivation.copy(
            deviation = QiDeviationSeverity.NONE,
            treatmentYearsLeft = 0
        )
        return character.copy(stats = newStats, cultivation = clearedCult)
    }

    fun advanceCultivationTier(current: Cultivation): Cultivation {
        val nextRank = current.rank + 1
        return if (nextRank <= 9) {
            val newStage = when {
                nextRank <= 2 -> Stage.EARLY
                nextRank <= 5 -> Stage.MIDDLE
                nextRank <= 8 -> Stage.LATE
                else -> Stage.PEAK
            }
            current.copy(
                rank = nextRank,
                stage = newStage,
                progress = 0,
                qiPool = current.qiPool + 12,
                qiCurrent = current.qiPool + 12,
                meridians = (current.meridians + 3).coerceAtMost(100),
                bodyPurity = (current.bodyPurity + 2).coerceAtMost(100)
            )
        } else {
            val realms = Realm.entries
            val nextIdx = (realms.indexOf(current.realm) + 1).coerceAtMost(realms.lastIndex)
            val nextRealm = realms[nextIdx]
            current.copy(
                dao = nextRealm.dao,
                realm = nextRealm,
                stage = Stage.EARLY,
                rank = 1,
                progress = 0,
                qiPool = current.qiPool + 35,
                qiCurrent = current.qiPool + 35,
                meridians = (current.meridians + 8).coerceAtMost(100),
                bodyPurity = (current.bodyPurity + 6).coerceAtMost(100)
            )
        }
    }
}
