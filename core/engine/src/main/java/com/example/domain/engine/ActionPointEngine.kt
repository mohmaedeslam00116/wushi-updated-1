package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.ActionPointType
import com.example.data.model.Character

class ActionPointEngine {

    fun canSpend(state: ActionPointState, type: ActionPointType, cost: Int = 1): Boolean {
        if (cost <= 0) return true
        return when (type) {
            ActionPointType.GREEN -> state.greenRemaining >= cost
            ActionPointType.RED -> {
                if (state.redRemaining >= cost) true
                else state.canSubstituteRedWithGreen && state.greenRemaining >= cost
            }
            ActionPointType.BLUE -> state.blueRemaining >= cost
        }
    }

    fun spend(character: Character, type: ActionPointType, cost: Int = 1): Character? {
        val ap = character.expansion.actionPoints
        if (!canSpend(ap, type, cost)) return null
        val updatedAp = when (type) {
            ActionPointType.GREEN -> ap.copy(greenRemaining = ap.greenRemaining - cost)
            ActionPointType.RED -> {
                if (ap.redRemaining >= cost) {
                    ap.copy(redRemaining = ap.redRemaining - cost)
                } else {
                    ap.copy(greenRemaining = ap.greenRemaining - cost)
                }
            }
            ActionPointType.BLUE -> ap.copy(blueRemaining = ap.blueRemaining - cost)
        }
        return character.copy(
            expansion = character.expansion.copy(actionPoints = updatedAp)
        )
    }

    fun resetForNewDay(character: Character): Character {
        val ap = character.expansion.actionPoints
        val refreshed = ap.copy(
            currentDay = ap.currentDay + 1,
            greenRemaining = ap.maxGreen,
            redRemaining = ap.maxRed,
            blueRemaining = ap.maxBlue
        )
        val reducedFatigue = (character.expansion.fatigue - 25).coerceAtLeast(0)
        return character.copy(
            expansion = character.expansion.copy(
                actionPoints = refreshed,
                fatigue = reducedFatigue
            )
        )
    }
}
