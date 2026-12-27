package com.example.domain.engine

import com.example.data.model.AscensionCombatOutcome
import com.example.data.model.AscensionEndingState
import com.example.data.model.AscensionRegion
import com.example.data.model.AscensionRewardCatalog
import com.example.data.model.AscensionSealWorldState
import com.example.data.model.Character
import com.example.data.model.CharacterMindState
import com.example.data.model.ParticipantStatus
import com.example.data.model.Realm
import com.example.data.model.RootCategory
import com.example.data.model.RootQualityGrade
import com.example.data.model.TrialParticipant

/**
 * Core simulation engine for the Celestial Ascension Seal (ختم الصعود السماوي) expansion:
 * - Independent 500-year world calendar (player birth year >= 251)
 * - Silent pending inheritance opportunity until player reaches Mahayana and taps +1 Age
 * - Exact 100-participant Mahayana roster (Player + 99 NPCs, locked)
 * - Internal NPC Mind (character_mind) & off-screen NPC progression
 * - Separate 5-region standing (-100..+100) + qualitative tags
 * - Exact 11-survivor end-of-trial resolution (1 Ascender + 10 Survivors)
 */
class AscensionSealEngine {

    fun initializeWorldCalendar(rng: SeededRNG): AscensionSealWorldState {
        val birthYear = rng.nextInt(251..2400)
        val nextWindow = ((birthYear / 500) + 1) * 500
        return AscensionSealWorldState(
            worldAgeYear = birthYear,
            playerBirthWorldYear = birthYear,
            next500YearWindow = nextWindow,
            inheritanceCycleYear = 0,
            inheritanceOpportunityPending = false,
            pendingOpportunityYear = null,
            inheritanceTriggered = false,
            millennialTrialActive = false,
            factionsRelation = defaultFactionRelations()
        )
    }

    /**
     * Called on every +1 Age tick.
     * - Advances worldAgeYear by 1.
     * - If worldAgeYear reaches next500YearWindow, silently marks inheritanceOpportunityPending = true
     *   (keeping the oldest pendingOpportunityYear if already pending, with NO player-facing hint).
     * - If pending && player is in Realm.MAHAYANA && !inheritanceTriggered, activates the Millennial Trial
     *   and locks the 100-participant roster.
     * - If trial is active, advances off-screen NPC actions and re-evaluates NPC minds.
     */
    fun onAgeUpTick(character: Character, rng: SeededRNG): AscensionSealWorldState {
        var state = character.expansion.ascensionSeal
        if (state.worldAgeYear < 251) {
            state = initializeWorldCalendar(rng)
        }

        val newWorldYear = state.worldAgeYear + 1
        var nextWindow = state.next500YearWindow
        var pending = state.inheritanceOpportunityPending
        var pendingYear = state.pendingOpportunityYear

        if (newWorldYear >= nextWindow) {
            if (!pending) {
                pending = true
                pendingYear = nextWindow
            }
            nextWindow += 500
        }

        state = state.copy(
            worldAgeYear = newWorldYear,
            next500YearWindow = nextWindow,
            inheritanceOpportunityPending = pending,
            pendingOpportunityYear = pendingYear
        )

        if (state.inheritanceOpportunityPending &&
            !state.inheritanceTriggered &&
            character.cultivation.realm == Realm.MAHAYANA
        ) {
            val cycleYear = state.pendingOpportunityYear ?: newWorldYear
            val roster = buildHundredParticipants(character, rng)
            val minds = buildInitialNpcMinds(roster, rng)
            state = state.copy(
                inheritanceCycleYear = cycleYear,
                inheritanceOpportunityPending = false,
                pendingOpportunityYear = null,
                inheritanceTriggered = true,
                millennialTrialActive = true,
                participantRoster = roster,
                participantCount = roster.size,
                characterMinds = minds,
                currentNodeId = 1,
                announcementShown = false
            )
        } else if (state.millennialTrialActive) {
            state = advanceOffscreenNpcs(state, character, rng)
            state = reevaluateNpcMinds(state, "AGE_TICK", rng)
        }

        return state
    }

    fun buildHundredParticipants(player: Character, rng: SeededRNG): List<TrialParticipant> {
        val list = mutableListOf<TrialParticipant>()
        list.add(
            TrialParticipant(
                id = "player",
                nameAr = player.name,
                nameEn = player.name,
                titleAr = "مشارك المحنة",
                titleEn = "Trial Participant",
                isPlayer = true,
                age = player.currentAge,
                realm = Realm.MAHAYANA,
                originRegion = mapToAscensionRegion(player.location.region.name),
                factionId = player.sectId,
                strength = player.stats.strength,
                smarts = player.stats.smarts,
                charisma = player.stats.charisma,
                luck = player.stats.luck,
                status = ParticipantStatus.ALIVE,
                isCoreFigure = true,
                knownToPlayer = true
            )
        )

        // Core Mahayana participants from the blueprint
        val coreMahayana = listOf(
            TrialParticipant("npc_gu_qimo", "غو تشي مو", "Gu Qimo", "شيطان السيف", "Sword Demon", false, 1540, Realm.MAHAYANA, AscensionRegion.NORTHERN_PLAINS, "FREE_CULTIVATORS", 150, 138, 85, 118, ParticipantStatus.ALIVE, 18, 12, true, true),
            TrialParticipant("npc_du_wangzhen", "دو وانغ تشن", "Du Wangzhen", "سيد العشرة آلاف سم", "Lord of Ten Thousand Poisons", false, 1680, Realm.MAHAYANA, AscensionRegion.CENTRAL_CONTINENT, "TEN_THOUSAND_POISONS", 136, 146, 110, 112, ParticipantStatus.ALIVE, 15, 7, true, true),
            TrialParticipant("npc_bai_changxin", "باي تشانغ شين", "Bai Changxin", "سلف عشيرة باي", "Ancestor of Bai Clan", false, 1760, Realm.MAHAYANA, AscensionRegion.CENTRAL_CONTINENT, "BAI_CLAN", 142, 140, 122, 108, ParticipantStatus.ALIVE, 14, 6, true, true),
            TrialParticipant("npc_chen_moyuan", "تشين مو يوان", "Chen Moyuan", "سيد عشيرة تشين", "Patriarch of Chen Clan", false, 930, Realm.MAHAYANA, AscensionRegion.CENTRAL_CONTINENT, "CHEN_CLAN", 132, 148, 140, 115, ParticipantStatus.ALIVE, 16, 5, true, true),
            TrialParticipant("npc_mo_tianlan", "مو تيان لان", "Mo Tianlan", "ملك قصر تنين البحر", "Sea Dragon Palace King", false, 1490, Realm.MAHAYANA, AscensionRegion.EASTERN_SEA, "SEA_DRAGON_PALACE", 145, 136, 128, 110, ParticipantStatus.ALIVE, 15, 9, true, true),
            TrialParticipant("npc_luo_jingan", "لوه جينغ آن", "Luo Jing'an", "العائد الذي لا يتبعه ظلّه", "The Shadowless Returnee", false, 1420, Realm.MAHAYANA, AscensionRegion.SOUTHERN_BORDER, null, 134, 132, 104, 96, ParticipantStatus.ALIVE, 10, 4, true, false),
            TrialParticipant("npc_yang_jiuzhen", "يانغ جيو تشن", "Yang Jiuzhen", "صاحب الرعدة الثامنة", "Eight-Tremor Survivor", false, 1080, Realm.MAHAYANA, AscensionRegion.NORTHERN_PLAINS, "NORTHERN_TRIBES", 144, 126, 102, 114, ParticipantStatus.ALIVE, 13, 8, true, true)
        )
        list.addAll(coreMahayana)

        val regions = AscensionRegion.entries
        val factions = listOf(
            "HEAVENLY_SWORD_SECT", "CHEN_CLAN", "TEN_THOUSAND_POISONS", "BLOOD_DEMON_PALACE",
            "NORTHERN_TRIBES", "DESERT_MERCHANTS", "SEA_DRAGON_PALACE", "BLUE_SCALE_KINGDOM",
            "SOUTHERN_CLANS", "FREE_CULTIVATORS"
        )
        val surnamesAr = listOf("لين", "تشاو", "سون", "وانغ", "لي", "تشو", "شو", "هان", "فنغ", "وي", "يان", "شين", "قو", "يي")
        val givenAr = listOf("تيان", "يو", "مينغ", "شن", "جيه", "تشنغ", "لان", "هاو", "يوان", "شوان", "تشين", "كاي")

        var idx = 1
        while (list.size < 100) {
            val reg = regions[rng.nextInt(0 until regions.size)]
            val fac = if (rng.nextInt(0..100) < 72) factions[rng.nextInt(0 until factions.size)] else null
            val age = rng.nextInt(520..1790)
            val sName = surnamesAr[rng.nextInt(0 until surnamesAr.size)]
            val gName = givenAr[rng.nextInt(0 until givenAr.size)]
            list.add(
                TrialParticipant(
                    id = "npc_trial_$idx",
                    nameAr = "$sName $gName",
                    nameEn = "Mahayana Cultivator #$idx",
                    age = age,
                    realm = Realm.MAHAYANA,
                    originRegion = reg,
                    factionId = fac,
                    strength = rng.nextInt(100..146),
                    smarts = rng.nextInt(100..146),
                    charisma = rng.nextInt(90..140),
                    luck = rng.nextInt(85..140),
                    status = ParticipantStatus.ALIVE,
                    decisionScore = rng.nextInt(0..10),
                    combatWins = rng.nextInt(0..4),
                    isCoreFigure = false,
                    knownToPlayer = false
                )
            )
            idx++
        }
        return list.take(100)
    }

    fun buildInitialNpcMinds(roster: List<TrialParticipant>, rng: SeededRNG): List<CharacterMindState> {
        return roster.filter { !it.isPlayer }.map { npc ->
            val motive = when (npc.id) {
                "npc_gu_qimo" -> "NO_COMPROMISE_ASCENSION"
                "npc_du_wangzhen" -> "LEVERAGE_AND_MONOPOLY"
                "npc_bai_changxin" -> "LINEAGE_SURVIVAL_FIRST"
                "npc_chen_moyuan" -> "DEBT_CONTROL_OVER_ASCENDER"
                "npc_mo_tianlan" -> "SEA_CLAN_EQUAL_RIGHT"
                "npc_luo_jingan" -> "UNCOVER_RETURN_PRICE"
                else -> if (rng.nextBoolean(0.5)) "SEEK_SEAL" else "SURVIVE_AND_SECURE_FACTION"
            }
            CharacterMindState(
                npcId = npc.id,
                currentGoal = "LOCATE_FIRST_ANCESTOR_CLUE",
                mediumGoal = "SECURE_ALLIANCE_OR_MAP",
                longGoal = "CLAIM_SEAL_OR_SURVIVE",
                personalMotive = motive,
                currentPlan = if (npc.originRegion == AscensionRegion.WESTERN_DESERT) "SCOUT_AND_BUY_MAPS" else "CONSOLIDATE_POSITION",
                fallbackPlan = "WITHDRAW_TO_SURVIVE",
                riskLimit = rng.nextInt(30..85)
            )
        }
    }

    fun reevaluateNpcMinds(
        state: AscensionSealWorldState,
        triggerReason: String,
        rng: SeededRNG
    ): AscensionSealWorldState {
        val updatedMinds = state.characterMinds.map { mind ->
            val participant = state.participantRoster.firstOrNull { it.id == mind.npcId }
            if (participant == null || participant.status == ParticipantStatus.DEAD) {
                mind
            } else if (triggerReason == "SEAL_REVEALED" || rng.nextInt(0..100) < 25) {
                val newGoal = when {
                    participant.strength + participant.smarts < 225 -> "SURVIVE_AMONG_TEN"
                    state.sealKnown -> "SEIZE_SEAL_AT_FINAL_HALL"
                    else -> "INTERCEPT_RIVAL_MAPS"
                }
                mind.copy(currentGoal = newGoal)
            } else {
                mind
            }
        }
        return state.copy(characterMinds = updatedMinds)
    }

    fun advanceOffscreenNpcs(
        state: AscensionSealWorldState,
        player: Character,
        rng: SeededRNG
    ): AscensionSealWorldState {
        val alive = state.participantRoster.filter { !it.isPlayer && it.status == ParticipantStatus.ALIVE }
        if (alive.size <= 15) return state

        val updatedRoster = state.participantRoster.toMutableList()
        val actions = state.npcWorldActions.toMutableList()
        val sampleCount = rng.nextInt(1..3).coerceAtMost(alive.size)
        repeat(sampleCount) {
            val pick = alive[rng.nextInt(0 until alive.size)]
            val idx = updatedRoster.indexOfFirst { it.id == pick.id }
            if (idx >= 0) {
                val roll = rng.nextInt(0..100)
                when {
                    roll < 20 && !pick.isCoreFigure -> {
                        updatedRoster[idx] = pick.copy(status = ParticipantStatus.DEAD)
                        actions.add("Y${state.worldAgeYear}: ${pick.nameAr} سقط في صراع على أحد الممرات.")
                    }
                    roll < 55 -> {
                        updatedRoster[idx] = pick.copy(decisionScore = pick.decisionScore + 2)
                        actions.add("Y${state.worldAgeYear}: تحركت ${pick.originRegion.labelAr} لتأمين خريطة وممر.")
                    }
                    else -> {
                        updatedRoster[idx] = pick.copy(combatWins = pick.combatWins + 1)
                        val unclaimedConsolation = AscensionRewardCatalog.consolationRewards
                            .map { it.id }
                            .filter { it !in state.itemOwners }
                        if (unclaimedConsolation.isNotEmpty() && rng.nextInt(0..100) < 12) {
                            val claimed = unclaimedConsolation[rng.nextInt(0 until unclaimedConsolation.size)]
                            val owners = state.itemOwners.toMutableMap()
                            owners[claimed] = pick.id
                            val def = AscensionRewardCatalog.byId(claimed)
                            actions.add("Y${state.worldAgeYear}: بلغت أنباء عن استحواذ أحد المشاركين على ${def?.nameAr ?: claimed}.")
                            return state.copy(
                                participantRoster = updatedRoster,
                                npcWorldActions = actions.takeLast(40),
                                itemOwners = owners
                            )
                        }
                    }
                }
            }
        }
        return state.copy(
            participantRoster = updatedRoster,
            npcWorldActions = actions.takeLast(40)
        )
    }

    fun adjustRegionalStanding(
        state: AscensionSealWorldState,
        region: AscensionRegion,
        delta: Int,
        tag: String? = null
    ): AscensionSealWorldState {
        val current = state.regionalStanding[region.name] ?: 0
        val updatedMap = state.regionalStanding.toMutableMap()
        updatedMap[region.name] = (current + delta).coerceIn(-100, 100)

        val updatedTags = state.regionalTags.toMutableMap()
        if (!tag.isNullOrBlank()) {
            val existing = (updatedTags[region.name] ?: emptyList()).toMutableList()
            if (tag !in existing) existing.add(tag)
            updatedTags[region.name] = existing
        }
        return state.copy(regionalStanding = updatedMap, regionalTags = updatedTags)
    }

    /**
     * Enforces the fixed end-of-trial law:
     * Out of 100 participants, EXACTLY 11 remain alive: 1 Ascender + 10 Survivors.
     * Survivors are ranked primarily by Strength + Smarts + decisionScore + combatWins (no fixed name list).
     */
    fun resolveTrialEnd(
        state: AscensionSealWorldState,
        player: Character,
        ascenderId: String,
        playerLostSealAtGate: Boolean = false
    ): AscensionSealWorldState {
        val syncedRoster = state.participantRoster.map { p ->
            if (p.isPlayer) {
                p.copy(
                    strength = player.stats.strength,
                    smarts = player.stats.smarts,
                    charisma = player.stats.charisma,
                    luck = player.stats.luck
                )
            } else p
        }

        val eligibleSurvivors = syncedRoster
            .filter { it.id != ascenderId && it.status != ParticipantStatus.DEAD }
            .sortedByDescending { p ->
                (p.strength * 2) + (p.smarts * 2) + (p.decisionScore * 3) + (p.combatWins * 4)
            }

        val tenSurvivors = eligibleSurvivors.take(10).map { it.id }
        val finalRoster = syncedRoster.map { p ->
            when {
                p.id == ascenderId -> p.copy(status = ParticipantStatus.ALIVE)
                p.id in tenSurvivors -> p.copy(status = ParticipantStatus.ALIVE)
                else -> p.copy(status = ParticipantStatus.DEAD)
            }
        }

        val ending = when {
            ascenderId == "player" -> AscensionEndingState.PLAYER_ASCENDED
            playerLostSealAtGate && "player" in tenSurvivors -> AscensionEndingState.PLAYER_LOST_SEAL_AT_GATE
            "player" in tenSurvivors -> AscensionEndingState.RIVAL_ASCENDED_PLAYER_SURVIVED
            else -> AscensionEndingState.RIVAL_ASCENDED_PLAYER_PERISHED
        }

        return state.copy(
            millennialTrialActive = false,
            participantRoster = finalRoster,
            ascenderId = ascenderId,
            survivorRoster = tenSurvivors,
            sealOwner = ascenderId,
            endingState = ending
        )
    }

    fun adjustFactionRelation(
        state: AscensionSealWorldState,
        factionId: String,
        delta: Int
    ): AscensionSealWorldState {
        val updated = state.factionsRelation.toMutableMap()
        val cur = updated[factionId] ?: 0
        updated[factionId] = (cur + delta).coerceIn(-100, 100)
        return state.copy(factionsRelation = updated)
    }

    fun revealParticipants(
        state: AscensionSealWorldState,
        count: Int,
        rumorOnly: Boolean,
        rng: SeededRNG
    ): AscensionSealWorldState {
        val hidden = state.participantRoster.filter { !it.isPlayer && !it.knownToPlayer }
        if (hidden.isEmpty()) return state
        val pool = hidden.toMutableList()
        val picks = mutableSetOf<String>()
        repeat(count.coerceAtMost(pool.size)) {
            val pickIdx = rng.nextInt(0 until pool.size)
            picks.add(pool.removeAt(pickIdx).id)
        }
        val updated = state.participantRoster.map { p ->
            if (p.id in picks) p.copy(knownToPlayer = true, rumorOnly = rumorOnly) else p
        }
        return state.copy(participantRoster = updated)
    }

    /**
     * Resolves an expansion combat encounter using realm gap, stats, legacy/consolation gear,
     * active allies, and escape availability. A Strength check never overrides a huge realm gap alone.
     */
    fun resolveAscensionCombat(
        state: AscensionSealWorldState,
        player: Character,
        opponentId: String?,
        opponentNameAr: String,
        opponentRealm: Realm,
        opponentStrength: Int,
        hasEscapeRoute: Boolean,
        alliesPresent: Int,
        isHighRiskNoExit: Boolean = false
    ): Pair<AscensionSealWorldState, AscensionCombatOutcome> {
        val realmGap = player.cultivation.realm.order - opponentRealm.order
        val gearBonus = (if ("FIRST_ANCESTOR_SWORD" in state.legacyItems) 14 else 0) +
            (if ("TIAN_SHU_HEAVENLY_SWORD" in state.consolationItems) 10 else 0) +
            (if ("BLACK_DRAGON_ARMOR" in state.consolationItems) 10 else 0) +
            (if ("HEAVEN_CROSSING_TECHNIQUE" in state.legacyItems) 8 else 0)
        val allyBonus = alliesPresent * 10
        val playerScore = (realmGap * 35) + player.stats.strength + (player.stats.smarts / 3) + gearBonus + allyBonus
        val oppScore = opponentStrength + (opponentRealm.order * 4)

        val outcome = when {
            realmGap <= -2 && !hasEscapeRoute && isHighRiskNoExit -> AscensionCombatOutcome.PERISHED
            realmGap <= -2 -> AscensionCombatOutcome.ORDERLY_RETREAT
            playerScore >= oppScore + 20 -> AscensionCombatOutcome.VICTORY
            playerScore >= oppScore -> AscensionCombatOutcome.COSTLY_VICTORY
            playerScore >= oppScore - 15 -> AscensionCombatOutcome.DRAW_INTERRUPTED
            hasEscapeRoute -> AscensionCombatOutcome.ORDERLY_RETREAT
            isHighRiskNoExit && playerScore < oppScore - 35 -> AscensionCombatOutcome.CAPTURED
            else -> AscensionCombatOutcome.DEFEAT
        }

        val entry = "Y${state.worldAgeYear}: مواجهة مع $opponentNameAr — ${outcome.labelAr}"
        val updatedRoster = state.participantRoster.map { p ->
            when {
                p.isPlayer && outcome == AscensionCombatOutcome.VICTORY -> p.copy(combatWins = p.combatWins + 1)
                p.isPlayer && outcome == AscensionCombatOutcome.COSTLY_VICTORY -> p.copy(combatWins = p.combatWins + 1)
                opponentId != null && p.id == opponentId && outcome == AscensionCombatOutcome.DEFEAT -> p.copy(combatWins = p.combatWins + 1)
                opponentId != null && p.id == opponentId && outcome == AscensionCombatOutcome.VICTORY -> p.copy(status = ParticipantStatus.WITHDRAWN)
                else -> p
            }
        }
        val nextState = state.copy(
            participantRoster = updatedRoster,
            combatHistory = (state.combatHistory + entry).takeLast(30)
        )
        return nextState to outcome
    }

    /**
     * Awards a True Inheritance item or a Consolation Reward with real character effects
     * and single-owner tracking (rivals can claim unclaimed consolation items off-screen).
     */
    fun awardReward(
        character: Character,
        itemId: String
    ): Character {
        var state = character.expansion.ascensionSeal
        val def = AscensionRewardCatalog.byId(itemId) ?: return character
        val existingOwner = state.itemOwners[itemId]
        if (existingOwner != null && existingOwner != "player") {
            return character
        }
        if (itemId in state.legacyItems || itemId in state.consolationItems) {
            return character
        }

        val owners = state.itemOwners.toMutableMap()
        owners[itemId] = "player"

        var updatedChar = character
        if (def.isTrueInheritance) {
            state = state.copy(legacyItems = state.legacyItems + itemId, itemOwners = owners)
        } else {
            state = state.copy(consolationItems = state.consolationItems + itemId, itemOwners = owners)
        }

        updatedChar = when (itemId) {
            "LONGEVITY_PILL" -> updatedChar.copy(maxAge = updatedChar.maxAge + 100)
            "ROOT_REBUILDING_FRUIT" -> {
                val root = updatedChar.expansion.rootProfile
                if (root.category != RootCategory.NONE) {
                    val grades = RootQualityGrade.entries
                    val curIdx = grades.indexOf(root.quality)
                    if (curIdx in 0 until grades.lastIndex) {
                        val nextGrade = grades[curIdx + 1]
                        updatedChar.copy(
                            expansion = updatedChar.expansion.copy(
                                rootProfile = root.copy(quality = nextGrade)
                            )
                        )
                    } else updatedChar
                } else updatedChar
            }
            "FIRST_ANCESTOR_SWORD" -> updatedChar.copy(
                stats = updatedChar.stats.copy(strength = (updatedChar.stats.strength + 5).coerceAtMost(150))
            )
            "TIAN_SHU_HEAVENLY_SWORD" -> updatedChar.copy(
                stats = updatedChar.stats.copy(strength = (updatedChar.stats.strength + 3).coerceAtMost(150))
            )
            "ANCESTOR_DAO_BOOK" -> updatedChar.copy(
                stats = updatedChar.stats.copy(smarts = (updatedChar.stats.smarts + 4).coerceAtMost(150))
            )
            "SPIRIT_ORIGIN_MIRROR" -> updatedChar.copy(
                stats = updatedChar.stats.copy(
                    smarts = (updatedChar.stats.smarts + 2).coerceAtMost(150),
                    luck = (updatedChar.stats.luck + 2).coerceAtMost(150)
                )
            )
            else -> updatedChar
        }

        return updatedChar.copy(
            expansion = updatedChar.expansion.copy(ascensionSeal = state)
        )
    }

    private fun mapToAscensionRegion(regionName: String): AscensionRegion = when {
        regionName.contains("NORTH", true) -> AscensionRegion.NORTHERN_PLAINS
        regionName.contains("DESERT", true) || regionName.contains("WEST", true) -> AscensionRegion.WESTERN_DESERT
        regionName.contains("SEA", true) || regionName.contains("EAST", true) -> AscensionRegion.EASTERN_SEA
        regionName.contains("SOUTH", true) -> AscensionRegion.SOUTHERN_BORDER
        else -> AscensionRegion.CENTRAL_CONTINENT
    }

    private fun defaultFactionRelations(): Map<String, Int> = mapOf(
        "HEAVENLY_SWORD_SECT" to 0,
        "CHEN_CLAN" to 0,
        "TEN_THOUSAND_POISONS" to 0,
        "BLOOD_DEMON_PALACE" to 0,
        "NORTHERN_TRIBES" to 0,
        "DESERT_MERCHANTS" to 0,
        "SEA_DRAGON_PALACE" to 0,
        "BLUE_SCALE_KINGDOM" to 0,
        "SOUTHERN_CLANS" to 0,
        "FREE_CULTIVATORS" to 0,
        "BROKEN_SWORD_SECT" to 0
    )
}
