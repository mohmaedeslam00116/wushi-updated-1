package com.example.domain.engine

import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatResult
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.RegionId
import com.example.data.model.TechniqueInfo
import com.example.data.model.TerrainType
import com.example.data.model.Trait

class CombatEngine {

    fun terrainForRegion(region: RegionId): TerrainType = when (region) {
        RegionId.MOUNTAINS -> TerrainType.MOUNTAIN
        RegionId.FORESTS -> TerrainType.FOREST
        RegionId.DESERTS -> TerrainType.DESERT
        RegionId.CENTRAL_PLAINS, RegionId.COASTS, RegionId.COLD_LANDS -> TerrainType.CITY
    }

    fun createSession(
        encounter: CombatEncounterInfo,
        isTournament: Boolean = false,
        terrain: TerrainType = TerrainType.CITY,
        enemyRealmOrder: Int = 1
    ): CombatSession =
        CombatSession(
            enemyNameEn = encounter.nameEn,
            enemyNameAr = encounter.nameAr,
            enemyNameZh = encounter.nameZh,
            enemyMaxHealth = encounter.health,
            enemyHealth = encounter.health,
            enemyPower = encounter.power,
            enemyQi = encounter.qi,
            bribeCost = encounter.bribeCost,
            rewardWealth = encounter.rewardWealth,
            rewardReputation = encounter.rewardReputation,
            isTournament = isTournament,
            tournamentRound = 1,
            tournamentTotalRounds = if (isTournament) 3 else 1,
            terrain = terrain,
            enemyRealmOrder = enemyRealmOrder
        )

    fun createTournamentSession(
        playerName: String,
        baseEncounter: CombatEncounterInfo,
        terrain: TerrainType = TerrainType.CITY,
        lang: AppLanguage = AppLanguage.ENGLISH
    ): CombatSession {
        val champions = WuxiaCharacterCatalog.tournamentChampions
        val bracket = listOf(playerName) + champions.map { f ->
            when (lang) {
                AppLanguage.ARABIC -> f.nameAr
                AppLanguage.ENGLISH -> f.nameEn
                AppLanguage.CHINESE -> f.nameZh
            }
        }
        val firstOpponent = champions.first()
        val roundMsg = when (lang) {
            AppLanguage.ARABIC -> "انطلقت ربع نهائي بطولة الجيانغهو (٨ مقاتلين)!"
            AppLanguage.ENGLISH -> "Jianghu Grand Tournament Quarterfinals begun (8-fighter bracket)!"
            AppLanguage.CHINESE -> "武林大会八强淘汰赛正式开锣！"
        }
        val sideMatches = listOf(
            "${bracket[2]} def. ${bracket[3]}",
            "${bracket[4]} def. ${bracket[5]}",
            "${bracket[6]} def. ${bracket[7]}"
        )
        return CombatSession(
            enemyNameEn = firstOpponent.nameEn,
            enemyNameAr = firstOpponent.nameAr,
            enemyNameZh = firstOpponent.nameZh,
            enemyMaxHealth = (baseEncounter.health + 20).coerceAtLeast(80),
            enemyHealth = (baseEncounter.health + 20).coerceAtLeast(80),
            enemyPower = baseEncounter.power,
            enemyQi = baseEncounter.qi,
            bribeCost = 9999L,
            rewardWealth = 600L,
            rewardReputation = 18,
            isTournament = true,
            tournamentRound = 1,
            tournamentTotalRounds = 3,
            terrain = terrain,
            enemyRealmOrder = 2,
            tournamentBracketNames = bracket,
            tournamentMatchesLog = sideMatches,
            logs = listOf(roundMsg)
        )
    }

    fun resolvePlayerStrike(
        character: Character,
        session: CombatSession,
        stance: CombatStance,
        technique: TechniqueInfo?,
        lang: AppLanguage,
        rng: SeededRNG
    ): Triple<Character, CombatSession, CombatResult> {
        val techPower = technique?.power ?: 22
        val qiCost = technique?.qiCost ?: 0
        if (character.cultivation.qiCurrent < qiCost && qiCost > 0) {
            return Triple(character, session, CombatResult.Failed("Not enough Qi"))
        }

        val learnedProf = technique?.let { t ->
            character.techniques.find { it.techniqueId == t.id }?.proficiency ?: 10
        } ?: 15

        val masteryMult = when {
            learnedProf >= 90 -> 1.40
            learnedProf >= 60 -> 1.25
            learnedProf >= 30 -> 1.12
            else -> 1.0
        }
        val isCombo = technique != null &&
            session.lastTechniqueId != null &&
            technique.combos.contains(session.lastTechniqueId)

        val braveBonus = if (Trait.BRAVE in character.traits) 1.1 else 1.0
        val realmDiffMod = (1.0 + (character.cultivation.realm.order - session.enemyRealmOrder) * 0.10)
            .coerceIn(0.65, 1.80)
        val weaponMod = character.equipment.weaponQuality.modifier
        val lowHealthMod = if (character.stats.health < 30) 0.70 else 1.0
        val terrainAtkMod = session.terrain.attackMod

        val rawAttack = ((character.stats.qi * techPower / 100.0) +
            (character.stats.health / 8.0) +
            (learnedProf / 4.0)) *
            stance.attackMult *
            braveBonus *
            realmDiffMod *
            weaponMod *
            masteryMult *
            lowHealthMod *
            terrainAtkMod
        val attackPower = if (isCombo) rawAttack * 1.25 else rawAttack

        val intimidationBonus = if (character.stats.reputation > 50) 0.08 else 0.0
        val enemyDefense = (session.enemyQi / 2.2) + (session.enemyPower / 2.5)
        val hitChance = ((attackPower / (attackPower + enemyDefense)) * session.terrain.hitMod + intimidationBonus)
            .coerceIn(0.25, 0.96)
        val hit = rng.nextBoolean(hitChance)

        val modifiersSummary = buildString {
            append("${when (lang) {
                AppLanguage.ARABIC -> session.terrain.labelAr
                AppLanguage.ENGLISH -> session.terrain.labelEn
                AppLanguage.CHINESE -> session.terrain.labelZh
            }} (${session.terrain.attackMod}x)")
            if (weaponMod > 1.0) append(" · Gear ${weaponMod}x")
            if (lowHealthMod < 1.0) append(" · Wounded 0.7x")
            if (intimidationBonus > 0.0) append(" · Rep +8% Hit")
        }

        if (!hit) {
            val spent = (qiCost / 2).coerceAtLeast(0)
            val updatedChar = spendQiAndGainProf(character, spent, technique?.id, 2)
            val missMsg = when (lang) {
                AppLanguage.ARABIC -> "أخطأت ضربتك الخصم!"
                AppLanguage.ENGLISH -> "Your strike missed the mark!"
                AppLanguage.CHINESE -> "你的招式被对手闪开！"
            }
            return Triple(
                updatedChar,
                session.copy(
                    activeModifiersSummary = modifiersSummary,
                    logs = (listOf(missMsg) + session.logs).take(20)
                ),
                CombatResult.Miss(spent)
            )
        }

        val critChance = (character.stats.qi / 200.0 + if (isCombo) 0.15 else 0.05).coerceIn(0.05, 0.45)
        val isCrit = rng.nextBoolean(critChance)
        val damage = (attackPower * (if (isCrit) 1.5 else 1.0) * rng.nextDouble().coerceIn(0.85, 1.15))
            .toInt()
            .coerceAtLeast(6)

        val newEnemyHp = (session.enemyHealth - damage).coerceAtLeast(0)
        var updatedChar = spendQiAndGainProf(character, qiCost, technique?.id, 5)

        val hitMsg = when (lang) {
            AppLanguage.ARABIC -> "ألحقت $damage ضرراً${if (isCrit) " (ضربة حرجة!)" else ""}${if (isCombo) " [تتابع!]" else ""}"
            AppLanguage.ENGLISH -> "Dealt $damage damage${if (isCrit) " (CRITICAL!)" else ""}${if (isCombo) " [COMBO!]" else ""}"
            AppLanguage.CHINESE -> "造成 $damage 点伤害${if (isCrit) "（暴击！）" else ""}${if (isCombo) "【连招！】" else ""}"
        }

        if (newEnemyHp <= 0) {
            if (session.isTournament && session.tournamentRound < session.tournamentTotalRounds) {
                val nextRound = session.tournamentRound + 1
                val bracket = session.tournamentBracketNames
                val champions = WuxiaCharacterCatalog.tournamentChampions
                val fighter = when (nextRound) {
                    2 -> champions.getOrElse(1) { champions.first() }
                    else -> champions.getOrElse(5) { champions.last() }
                }
                val (nextEn, nextAr, nextZh) = Triple(fighter.nameEn, fighter.nameAr, fighter.nameZh)
                val nextRoundLabel = when (nextRound) {
                    2 -> when (lang) {
                        AppLanguage.ARABIC -> "تأهلت إلى نصف النهائي ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.ENGLISH -> "Victory! Advancing to Semifinals ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.CHINESE -> "胜出！晋级半决赛（第 $nextRound/${session.tournamentTotalRounds} 轮）！"
                    }
                    else -> when (lang) {
                        AppLanguage.ARABIC -> "تأهلت إلى النهائي الكبير ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.ENGLISH -> "Victory! Advancing to Grand Finals ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.CHINESE -> "胜出！晋级总决赛（第 $nextRound/${session.tournamentTotalRounds} 轮）！"
                    }
                }
                val extraLog = if (nextRound == 2 && bracket.size >= 7) {
                    listOf("${bracket[6]} def. ${bracket[4]}")
                } else emptyList()

                val nextHp = session.enemyMaxHealth + 25
                val nextSession = session.copy(
                    enemyNameEn = nextEn,
                    enemyNameAr = nextAr,
                    enemyNameZh = nextZh,
                    enemyMaxHealth = nextHp,
                    enemyHealth = nextHp,
                    enemyPower = session.enemyPower + 10,
                    enemyRealmOrder = session.enemyRealmOrder + 1,
                    tournamentRound = nextRound,
                    tournamentMatchesLog = session.tournamentMatchesLog + extraLog,
                    activeModifiersSummary = modifiersSummary,
                    lastTechniqueId = technique?.id,
                    logs = (listOf(nextRoundLabel, hitMsg) + session.logs).take(20)
                )
                return Triple(updatedChar, nextSession, CombatResult.Hit(damage, isCrit, qiCost, isCombo))
            }

            updatedChar = updatedChar.copy(
                stats = updatedChar.stats.copy(
                    wealth = updatedChar.stats.wealth + session.rewardWealth,
                    reputation = updatedChar.stats.reputation + session.rewardReputation
                ).clamped()
            )
            val winMsg = when (lang) {
                AppLanguage.ARABIC -> "انتصرت في القتال! (+${session.rewardWealth} فضة، +${session.rewardReputation} سمعة)"
                AppLanguage.ENGLISH -> "Victory achieved! (+${session.rewardWealth} wealth, +${session.rewardReputation} rep)"
                AppLanguage.CHINESE -> "大获全胜！（银两 +${session.rewardWealth}，声望 +${session.rewardReputation}）"
            }
            return Triple(
                updatedChar,
                session.copy(
                    enemyHealth = 0,
                    isFinished = true,
                    playerWon = true,
                    activeModifiersSummary = modifiersSummary,
                    lastTechniqueId = technique?.id,
                    logs = (listOf(winMsg, hitMsg) + session.logs).take(20)
                ),
                CombatResult.Hit(damage, isCrit, qiCost, isCombo)
            )
        }

        val (afterEnemyChar, enemyLog) = resolveEnemyCounter(updatedChar, session, stance, lang, rng)
        val playerDefeated = afterEnemyChar.stats.health <= 0
        val finalSession = session.copy(
            enemyHealth = newEnemyHp,
            lastTechniqueId = technique?.id,
            activeModifiersSummary = modifiersSummary,
            isFinished = playerDefeated,
            playerWon = if (playerDefeated) false else null,
            logs = (listOf(enemyLog, hitMsg) + session.logs).take(20)
        )
        return Triple(afterEnemyChar, finalSession, CombatResult.Hit(damage, isCrit, qiCost, isCombo))
    }

    private fun resolveEnemyCounter(
        character: Character,
        session: CombatSession,
        stance: CombatStance,
        lang: AppLanguage,
        rng: SeededRNG
    ): Pair<Character, String> {
        val playerDodge = ((character.stats.qi / 250.0) + stance.dodgeBonus).coerceIn(0.05, 0.55)
        if (rng.nextBoolean(playerDodge)) {
            val msg = when (lang) {
                AppLanguage.ARABIC -> "راوغت هجوم الخصم بخفة!"
                AppLanguage.ENGLISH -> "You swiftly dodged the counterattack!"
                AppLanguage.CHINESE -> "你身法灵动，巧妙避开了反击！"
            }
            return character to msg
        }

        val armorMod = character.equipment.armorQuality.modifier
        val playerDef = (character.stats.qi / 3.0 + character.stats.health / 6.0) *
            stance.defenseMult *
            armorMod *
            session.terrain.defenseMod
        val rawDmg = (session.enemyPower * 0.65 - playerDef * 0.25).toInt().coerceIn(5, 28)
        val newHp = (character.stats.health - rawDmg).coerceAtLeast(0)
        val updated = character.copy(
            stats = character.stats.copy(health = newHp).clamped(),
            isAlive = newHp > 0,
            causeOfDeath = if (newHp <= 0) "Defeated in martial combat against ${session.enemyNameEn}" else null
        )
        val msg = when (lang) {
            AppLanguage.ARABIC -> "أصابك ${session.enemyNameAr} بـ $rawDmg ضرراً."
            AppLanguage.ENGLISH -> "${session.enemyNameEn} struck you for $rawDmg damage."
            AppLanguage.CHINESE -> "${session.enemyNameZh}击中你，造成 $rawDmg 点伤害。"
        }
        return updated to msg
    }

    fun attemptFlee(character: Character, session: CombatSession, rng: SeededRNG): Pair<Character, Boolean> {
        val fleeChance = (0.45 + character.stats.qi / 200.0).coerceIn(0.35, 0.90)
        val fled = rng.nextBoolean(fleeChance)
        val updated = if (fled) {
            character.copy(stats = character.stats.copy(reputation = character.stats.reputation - 2).clamped())
        } else {
            val newHp = (character.stats.health - 12).coerceAtLeast(0)
            character.copy(
                stats = character.stats.copy(health = newHp).clamped(),
                isAlive = newHp > 0,
                causeOfDeath = if (newHp <= 0) "Slain while attempting to flee from ${session.enemyNameEn}" else null
            )
        }
        return updated to fled
    }

    fun attemptNegotiate(character: Character, rng: SeededRNG): Boolean {
        val cunningBonus = if (Trait.CUNNING in character.traits) 0.15 else 0.0
        val chance = (0.25 + character.stats.charisma / 160.0 + cunningBonus).coerceIn(0.20, 0.85)
        return rng.nextBoolean(chance)
    }

    fun resolveFailedNegotiation(
        character: Character,
        session: CombatSession,
        lang: AppLanguage,
        rng: SeededRNG
    ): Triple<Character, CombatSession, String> {
        val (afterCounter, counterLog) = resolveEnemyCounter(character, session, CombatStance.BALANCED, lang, rng)
        val failMsg = when (lang) {
            AppLanguage.ARABIC -> "فشل التفاوض وهاجمك الخصم!"
            AppLanguage.ENGLISH -> "Negotiation failed — the enemy pressed the attack!"
            AppLanguage.CHINESE -> "交涉破裂，对手趁势出手！"
        }
        val defeated = afterCounter.stats.health <= 0
        val updatedSession = session.copy(
            isFinished = defeated,
            playerWon = if (defeated) false else null,
            logs = (listOf(counterLog, failMsg) + session.logs).take(20)
        )
        return Triple(afterCounter, updatedSession, failMsg)
    }

    private fun spendQiAndGainProf(
        character: Character,
        qiSpent: Int,
        techId: String?,
        profGain: Int
    ): Character {
        val newQiCurrent = (character.cultivation.qiCurrent - qiSpent).coerceAtLeast(0)
        val updatedTechs = if (techId != null) {
            character.techniques.map { t ->
                if (t.techniqueId == techId) t.copy(proficiency = (t.proficiency + profGain).coerceAtMost(100))
                else t
            }
        } else character.techniques
        return character.copy(
            cultivation = character.cultivation.copy(qiCurrent = newQiCurrent),
            techniques = updatedTechs
        )
    }
}
