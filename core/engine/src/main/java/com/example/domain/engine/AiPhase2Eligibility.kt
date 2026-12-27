package com.example.domain.engine

import com.example.data.model.AgentGoalKind
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.Commodity
import com.example.data.model.FamilyAgentState
import com.example.data.model.RelationshipType
import com.example.data.story.AiEventTemplate

/**
 * Phase 2 template gates. [AiEventTemplate.gate] is a string
 * vocabulary; "" (every Phase 1 template) means ungated and always
 * reads eligible. The Phase 2 content gates:
 *
 *  - "FAMILY_FEUD": a NON-player family is in open feud with the
 *    player's house, or holds stance <= -30 backed by a grave memory
 *    or an AVENGE_KIN goal. The player's own house and a merely
 *    positive/negative stance never open a feud beat.
 *  - "MARRIED": a living spouse exists.
 *  - "UNMARRIED": no living spouse exists.
 *  - "MARRIAGE_OFFER": UNMARRIED plus an eligible non-player family
 *    (stance >= 10, neither allied nor feuding with the player's
 *    house, with a living actor who could send matchmakers).
 *  - "PRICE_SHOCK": a commodity price index in the CURRENT region is
 *    extreme (>= 1600 or <= 600 permille; unseeded market reads base
 *    1000, so old saves stay calm).
 *  - "WANTED": heat in the current region >= 25; arrest templates
 *    (id contains "arrest") need >= 40.
 *  - "SAFE_HAVEN": heat is on the player somewhere else, NO heat in
 *    the current region, and the haven conditions hold here —
 *    computed from audience/market/sect state, so a region shelters
 *    the player even when no wanted record was ever seeded for it
 *    (the stored safeHaven flag only exists on seeded records).
 *
 * Unknown gate names read ELIGIBLE: content authored against a newer
 * gate vocabulary degrades to an ungated beat instead of vanishing
 * (the director's cooldowns still pace it). Wired into
 * EmergentEventComposer.eligibleTemplates; consequence templates
 * composed by id bypass eligibility, as in Phase 1.
 */
object AiPhase2Eligibility {

    /** Stance at/below which a backed grudge may surface as a feud. */
    const val FAMILY_FEUD_STANCE_MAX = -30
    /** Stance at/above which a family may offer a marriage alliance. */
    const val MARRIAGE_OFFER_STANCE_MIN = 10
    /** Current-region heat at/above which WANTED beats may surface. */
    const val WANTED_HEAT_GATE_MIN = 25
    /** Current-region heat arrest templates additionally require. */
    const val ARREST_HEAT_GATE_MIN = 40
    /** Price index (permille) at/above which PRICE_SHOCK may surface. */
    const val PRICE_SHOCK_HIGH_PERMILLE = 1600
    /** Price index (permille) at/below which PRICE_SHOCK may surface. */
    const val PRICE_SHOCK_LOW_PERMILLE = 600

    private const val PLAYER_FAMILY_ID = "family:player"

    fun eligible(template: AiEventTemplate, character: Character): Boolean {
        val gate = template.gate.trim().uppercase()
        if (gate.isEmpty()) return true
        val ai = character.expansion.ai
        val currentRegion = character.location.region.canonical().name
        return when (gate) {
            "FAMILY_FEUD" -> ai.families.any { family ->
                familyFeudEligible(family)
            }
            "MARRIED" -> hasLivingSpouse(character)
            "UNMARRIED" -> !hasLivingSpouse(character)
            "MARRIAGE_OFFER" -> !hasLivingSpouse(character) &&
                ai.families.any { family ->
                    marriageOfferEligible(family, character)
                }
            "PRICE_SHOCK" -> Commodity.entries.any { commodity ->
                val index = MarketEngine.pricePermille(
                    character, currentRegion, commodity
                )
                index >= PRICE_SHOCK_HIGH_PERMILLE ||
                    index <= PRICE_SHOCK_LOW_PERMILLE
            }
            "WANTED" -> {
                val heatHere = LawAndWantedEngine.heatIn(character, currentRegion)
                val required = if ("arrest" in template.id.lowercase()) {
                    ARREST_HEAT_GATE_MIN
                } else {
                    WANTED_HEAT_GATE_MIN
                }
                heatHere >= required
            }
            "SAFE_HAVEN" -> safeHavenEligible(character, currentRegion)
            else -> true
        }
    }

    private fun hasLivingSpouse(character: Character): Boolean =
        character.relationships.any {
            it.type == RelationshipType.SPOUSE && it.isAlive
        }

    /**
     * A feud beat needs a real opposing house: open feud against the
     * player's house, or a cold stance with a grave memory / avenge
     * goal behind it. Shared with AiCoreEngine's stale-consequence
     * recheck so surfacing and eligibility read the same rule.
     */
    internal fun familyFeudEligible(family: FamilyAgentState): Boolean {
        if (family.familyId == PLAYER_FAMILY_ID) return false
        if (PLAYER_FAMILY_ID in family.feudFamilyIds) return true
        if (family.stanceToPlayer > FAMILY_FEUD_STANCE_MAX) return false
        val graveMemory = family.memories.any {
            it.salience >= 40 && it.valence <= -30
        }
        val avengeGoal = family.goals.any {
            it.kind == AgentGoalKind.AVENGE_KIN &&
                (it.targetId == "player" || it.targetId.isBlank())
        }
        return graveMemory || avengeGoal
    }

    /** A house that could plausibly send matchmakers this year. */
    internal fun marriageOfferEligible(
        family: FamilyAgentState,
        character: Character
    ): Boolean {
        if (family.familyId == PLAYER_FAMILY_ID) return false
        if (family.stanceToPlayer < MARRIAGE_OFFER_STANCE_MIN) return false
        if (PLAYER_FAMILY_ID in family.alliedFamilyIds) return false
        if (PLAYER_FAMILY_ID in family.feudFamilyIds) return false
        val livingActor = (family.memberIds + family.headNpcId +
            family.heirNpcId)
            .filter { it.isNotBlank() }
            .distinct()
            .any { npcId ->
                character.relationships.any {
                    it.npcId == npcId && it.isAlive
                }
            }
        val virtualHeirAdult = family.heirBornAge >= 0 &&
            character.currentAge - family.heirBornAge >=
            AiTuning.HEIR_MATURE_AGE
        return livingActor || virtualHeirAdult
    }

    /**
     * Haven = hunted elsewhere, cold here, and this region shelters
     * the player. Conditions mirror LawAndWantedEngine's haven rule
     * (UNDERWORLD reputation, unclaimed market, unorthodox holder)
     * but are computed directly: requiring a pre-existing wanted
     * record with safeHaven=true made the gate unreachable in any
     * region the player had never been hunted in — exactly the
     * regions that shelter.
     */
    private fun safeHavenEligible(
        character: Character,
        currentRegion: String
    ): Boolean {
        if (character.prisonYearsLeft > 0) return false
        val ai = character.expansion.ai
        val heatHere = LawAndWantedEngine.heatIn(character, currentRegion)
        if (heatHere > 0) return false
        val heatElsewhere = ai.wanted.any { record ->
            AiSanitizer.canonicalRegionId(record.regionId) !=
                currentRegion && record.heat > 0
        }
        if (!heatElsewhere) return false
        return havenConditions(character, currentRegion)
    }

    /** Same shelter rule the law engine stamps onto wanted records. */
    private fun havenConditions(
        character: Character,
        region: String
    ): Boolean {
        val ai = character.expansion.ai
        val underworld = ai.audienceReputation[Audience.UNDERWORLD.name] ?: 0
        if (underworld >= 30) return true
        val market = ai.markets.firstOrNull {
            AiSanitizer.canonicalRegionId(it.regionId) == region
        } ?: return true
        val controlling = market.controllingSectId.trim()
        if (controlling.isEmpty()) return true
        val id = controlling.lowercase()
        if (listOf(
                "lotus", "demon", "crimson", "blood", "poison", "tang",
                "beggar"
            ).any { it in id }
        ) return true
        val agent = ai.sectAgents.firstOrNull { it.sectId == controlling }
            ?: return false
        val compassion = agent.doctrine["COMPASSION"] ?: AiTuning.NEUTRAL_AXIS
        val cunning = agent.doctrine["CUNNING"] ?: AiTuning.NEUTRAL_AXIS
        val greed = agent.doctrine["GREED"] ?: AiTuning.NEUTRAL_AXIS
        return compassion <= 35 && (cunning >= 60 || greed >= 60)
    }
}
