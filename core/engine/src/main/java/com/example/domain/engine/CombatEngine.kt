package com.example.domain.engine

import com.example.data.model.AppLanguage
import com.example.data.model.AutonomousRival
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatResult
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.CombatStatusEffect
import com.example.data.model.ElementMatrix
import com.example.data.model.ElementRelation
import com.example.data.model.InnateTalentId
import com.example.data.model.RegionId
import com.example.data.model.TechniqueInfo
import com.example.data.model.TerrainType
import com.example.data.model.TournamentType
import com.example.data.model.Trait


enum class CombatActionMode(val labelAr: String, val labelEn: String) {
    STRIKE("ضرب بمهارة", "Strike with Skill"),
    DEFEND_SKILL("دفاع ضد المهارات", "Defend Against Skill"),
    DELIBERATE_MISTAKE("خطأ متعمّد (نزال ودي)", "Deliberate Mistake")
}

class CombatEngine(
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    fun terrainForRegion(region: RegionId): TerrainType = when (region) {
        RegionId.MOUNTAINS, RegionId.IMMORTAL_SKY_DOMINION -> TerrainType.MOUNTAIN
        // Verdant Basin fights among groves, dikes, and tall grain.
        RegionId.FORESTS, RegionId.HEAVENLY_SOUTH_EXPANSE, RegionId.SOUTHERN_BORDER,
        RegionId.VERDANT_BASIN -> TerrainType.FOREST
        // Ashen Wastes: open ash flats, same exposure as the desert.
        RegionId.DESERTS, RegionId.ASHEN_WASTES -> TerrainType.DESERT
        // Jade Archipelago fights in its port towns and causeways.
        RegionId.CENTRAL_PLAINS, RegionId.NORTHERN_PLAINS, RegionId.COASTS, RegionId.COLD_LANDS,
        RegionId.EASTERN_SPIRIT_CONTINENT, RegionId.ABYSSAL_DEMON_SEA,
        RegionId.JADE_ARCHIPELAGO -> TerrainType.CITY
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
        val bracket = listOf(
            playerName,
            "Iron Fist Lu",
            "Jade Swallow Lin",
            "Crimson Blade Gao",
            "Shadow Step Xu",
            "Golden Spear Han",
            "Silent Monk Hui",
            "Desert Wolf Tu"
        )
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
            enemyNameEn = bracket[1],
            enemyNameAr = "القبضة الحديدية لو",
            enemyNameZh = "铁拳陆",
            enemyMaxHealth = (baseEncounter.health + 20).coerceAtLeast(80),
            enemyHealth = (baseEncounter.health + 20).coerceAtLeast(80),
            enemyPower = baseEncounter.power,
            enemyQi = baseEncounter.qi,
            bribeCost = 9999L,
            rewardWealth = 600L,
            rewardReputation = 18,
            isTournament = true,
            tournamentType = TournamentType.SECT_ASSEMBLY.name,
            tournamentRound = 1,
            tournamentTotalRounds = 3,
            terrain = terrain,
            enemyRealmOrder = 2,
            tournamentBracketNames = bracket,
            tournamentMatchesLog = sideMatches,
            logs = listOf(roundMsg)
        )
    }

    fun createTypedTournamentSession(
        playerName: String,
        tournamentType: TournamentType,
        tournamentId: String,
        rivals: List<AutonomousRival>,
        lang: AppLanguage = AppLanguage.ENGLISH
    ): CombatSession {
        val fallbackNames = when (tournamentType) {
            TournamentType.YOUTH_ARENA -> listOf("تشين لان", "وونغ تساي", "ليانغ فاي", "تساو يي", "باي لي")
            TournamentType.SECT_ASSEMBLY -> listOf("الشيخ شو", "سيدة اليشم تشاو", "راهب الجرس الذهبي", "نصل جبل تشينغ", "فان يو")
            TournamentType.BLOOD_ARENA -> listOf("ذئب الممر الأسود", "الظل القرمزي", "نصل الغدر هانغ", "العقرب يين", "كاسر العظام تو")
            TournamentType.IMMORTAL_DAO_PEAK -> listOf("سليل البرق جيانغ", "روح اللوتس شين", "سيد الفراغ لو", "نجم الشمال تشانغ", "حامل ختم الداو")
        }
        val contenderNames = (rivals.map { it.name } + fallbackNames).distinct().take(tournamentType.rounds + 2)
        val bracket = listOf(playerName) + contenderNames
        val firstEnemy = rivals.firstOrNull()
        val firstEnemyName = firstEnemy?.name ?: contenderNames.first()

        val baseHp = when (tournamentType) {
            TournamentType.YOUTH_ARENA -> 78
            TournamentType.SECT_ASSEMBLY -> 108
            TournamentType.BLOOD_ARENA -> 124
            TournamentType.IMMORTAL_DAO_PEAK -> 158
        }
        val basePower = when (tournamentType) {
            TournamentType.YOUTH_ARENA -> 24
            TournamentType.SECT_ASSEMBLY -> 36
            TournamentType.BLOOD_ARENA -> 44
            TournamentType.IMMORTAL_DAO_PEAK -> 56
        }
        val baseQi = when (tournamentType) {
            TournamentType.YOUTH_ARENA -> 30
            TournamentType.SECT_ASSEMBLY -> 48
            TournamentType.BLOOD_ARENA -> 54
            TournamentType.IMMORTAL_DAO_PEAK -> 76
        }

        val introMsg = when (lang) {
            AppLanguage.ARABIC -> "انطلقت «${tournamentType.titleAr}» (${tournamentType.rounds} جولات) في ساحة ${tournamentType.terrain.labelAr}!"
            AppLanguage.ENGLISH -> "${tournamentType.titleEn} begun (${tournamentType.rounds} rounds) at ${tournamentType.terrain.labelEn}!"
            AppLanguage.CHINESE -> "${tournamentType.titleZh}开幕（共 ${tournamentType.rounds} 轮）！"
        }
        val sideMatches = if (bracket.size >= 5) {
            listOf("${bracket[2]} vs ${bracket[3]}", "${bracket[4]} advances")
        } else emptyList()

        return CombatSession(
            enemyNameEn = firstEnemyName,
            enemyNameAr = firstEnemyName,
            enemyNameZh = firstEnemyName,
            enemyMaxHealth = baseHp,
            enemyHealth = baseHp,
            enemyPower = basePower,
            enemyQi = baseQi,
            bribeCost = 99999L,
            rewardWealth = tournamentType.rewardSilverBase,
            rewardReputation = tournamentType.rewardRepBase,
            isTournament = true,
            tournamentType = tournamentType.name,
            tournamentId = tournamentId,
            tournamentRivalIds = rivals.map { it.id },
            tournamentRound = 1,
            tournamentTotalRounds = tournamentType.rounds,
            terrain = tournamentType.terrain,
            enemyRealmOrder = tournamentType.minRealmOrder,
            tournamentBracketNames = bracket,
            tournamentMatchesLog = sideMatches,
            logs = listOf(introMsg)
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

        val talentMods = birthDestinyEngine.talentModifiers(character)
        val combatTalentMod = 1.0 + talentMods.combatPowerMod
        val isSwordTech = technique?.id?.contains("sword") == true || technique?.nameEn?.contains("Sword", ignoreCase = true) == true
        val swordHeartExtra = if (isSwordTech && InnateTalentId.SWORD_HEART in character.expansion.innateTalentIds) 1.04 else 1.0
        val physSpec = character.expansion.specialPhysique?.physiqueId?.let { BirthAndPhysiqueCatalog.physiquesById[it] }
        val physSwordMod = if (isSwordTech && (physSpec?.swordAffinityBonus ?: 0.0) > 0.0) 1.0 + physSpec!!.swordAffinityBonus else 1.0
        val realmDiffMod = (1.0 + (character.cultivation.realm.order - session.enemyRealmOrder) * 0.10)
            .coerceIn(0.65, 1.80)
        val weaponMod = character.equipment.effectiveWeaponModifier()
        val weaponEl = character.equipment.weaponElement
        val rootEls = character.expansion.rootProfile.elements
        val weaponResonanceMod = when {
            weaponEl == null || rootEls.isEmpty() -> 1.0
            weaponEl in rootEls -> 1.10
            rootEls.any { ElementMatrix.relationBetween(weaponEl, it) == ElementRelation.SYNERGY } -> 1.06
            else -> 1.0
        }
        val lowHealthMod = if (character.stats.health < 30) 0.70 else 1.0
        val terrainAtkMod = session.terrain.attackMod

        val rarityMult = technique?.rarity?.powerMultiplier ?: 1.0
        val rarityCombatScale = 1.0 + ((rarityMult - 1.0) * 0.25)
        val rawAttack = ((character.stats.qi * techPower / 100.0) +
            (character.stats.health / 8.0) +
            (learnedProf / 4.0)) *
            stance.attackMult *
            combatTalentMod *
            swordHeartExtra *
            physSwordMod *
            realmDiffMod *
            weaponMod *
            weaponResonanceMod *
            masteryMult *
            lowHealthMod *
            terrainAtkMod *
            rarityCombatScale
        val attackPower = if (isCombo) rawAttack * 1.25 else rawAttack

        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val hasArmorPierce = technique?.buff == "armor_pierce" || "tech_vajra_finger" in learnedIds || "tech_frost_moon_spear" in learnedIds
        val intimidationBonus = if (character.stats.reputation > 50) 0.08 else 0.0
        val baseEnemyDefense = (session.enemyQi / 2.2) + (session.enemyPower / 2.5)
        val enemyDefense = if (hasArmorPierce) baseEnemyDefense * 0.70 else baseEnemyDefense
        val hitChance = ((attackPower / (attackPower + enemyDefense)) * session.terrain.hitMod + intimidationBonus)
            .coerceIn(0.25, 0.96)
        val hit = rng.nextBoolean(hitChance)

        val modifiersSummary = buildString {
            append("${when (lang) {
                AppLanguage.ARABIC -> session.terrain.labelAr
                AppLanguage.ENGLISH -> session.terrain.labelEn
                AppLanguage.CHINESE -> session.terrain.labelZh
            }} (${session.terrain.attackMod}x)")
            if (weaponMod > 1.0) append(" · Gear ${String.format("%.2f", weaponMod)}x")
            if (weaponResonanceMod > 1.0 && weaponEl != null) {
                val elLabel = if (lang == AppLanguage.ARABIC) weaponEl.labelAr else weaponEl.labelEn
                append(" · $elLabel ${String.format("%.2f", weaponResonanceMod)}x")
            }
            if (technique != null && technique.dodgeBonus > 0.0) {
                append(" · Dodge +${(technique.dodgeBonus * 100).toInt()}%")
            }
            if (hasArmorPierce) append(" · Pierce")
            if (lowHealthMod < 1.0) append(" · Wounded 0.7x")
            if (intimidationBonus > 0.0) append(" · Rep +8% Hit")
        }

        // Apply active technique dodge buff even on miss
        val techDodgeBoost = technique?.dodgeBonus ?: 0.0
        val updatedDodgeSession = session.copy(
            playerExtraDodge = maxOf(if (session.playerDodgeBonusTurns > 0) session.playerExtraDodge else 0.0, techDodgeBoost),
            playerDodgeBonusTurns = if (techDodgeBoost > 0.0) 1 else (session.playerDodgeBonusTurns - 1).coerceAtLeast(0)
        )

        if (!hit) {
            val spent = (qiCost / 2).coerceAtLeast(0)
            val updatedChar = spendQiAndGainProf(character, spent, technique?.id, 2)
            val missMsg = when (lang) {
                AppLanguage.ARABIC -> "أخطأت ضربتك الخصم!"
                AppLanguage.ENGLISH -> "Your strike missed the mark!"
                AppLanguage.CHINESE -> "你的招式被对手闪开！"
            }
            val (afterMissChar, enemyLog, nextShieldTurns) = resolveEnemyCounter(updatedChar, updatedDodgeSession, stance, techDodgeBoost, lang, rng)
            val playerDefeated = afterMissChar.stats.health <= 0
            return Triple(
                afterMissChar,
                updatedDodgeSession.copy(
                    playerShieldTurns = nextShieldTurns,
                    isFinished = playerDefeated,
                    playerWon = if (playerDefeated) false else null,
                    activeModifiersSummary = modifiersSummary,
                    logs = (listOf(enemyLog, missMsg) + session.logs).take(20)
                ),
                CombatResult.Miss(spent)
            )
        }

        val passiveCritBonus = when {
            technique?.buff?.contains("crit") == true -> 0.14
            "tech_tang_hidden" in learnedIds || "tech_crimson_blood_sutra" in learnedIds || "tech_plum_blossom_saber" in learnedIds -> 0.07
            else -> 0.0
        }
        val critChance = (character.stats.qi / 200.0 + (if (isCombo) 0.15 else 0.05) + passiveCritBonus).coerceIn(0.05, 0.55)
        val isCrit = rng.nextBoolean(critChance)
        val damage = (attackPower * (if (isCrit) 1.5 else 1.0) * rng.nextDouble().coerceIn(0.85, 1.15))
            .toInt()
            .coerceAtLeast(6)

        // Apply status effect from technique
        val nextEnemyStatuses = updatedDodgeSession.enemyStatuses.toMutableMap()
        var nextShieldTurns = updatedDodgeSession.playerShieldTurns
        var statusAppliedMsg: String? = null
        val effect = technique?.statusEffect
        if (effect != null && rng.nextBoolean(technique.statusChance.coerceIn(0.05, 1.0))) {
            val dur = technique.statusDuration.coerceAtLeast(1)
            if (effect.isShield) {
                nextShieldTurns = maxOf(nextShieldTurns, dur)
                statusAppliedMsg = when (lang) {
                    AppLanguage.ARABIC -> "تفعّل ${effect.labelAr} ($dur جولات)!"
                    AppLanguage.ENGLISH -> "Activated ${effect.labelEn} ($dur turns)!"
                    AppLanguage.CHINESE -> "触发${effect.labelZh}（${dur}回合）！"
                }
            } else {
                nextEnemyStatuses[effect.name] = maxOf(nextEnemyStatuses[effect.name] ?: 0, dur)
                statusAppliedMsg = when (lang) {
                    AppLanguage.ARABIC -> "أُصيب الخصم بتأثير ${effect.labelAr} ($dur جولات)!"
                    AppLanguage.ENGLISH -> "Inflicted ${effect.labelEn} ($dur turns)!"
                    AppLanguage.CHINESE -> "敌方陷入${effect.labelZh}（${dur}回合）！"
                }
            }
        }

        // Tick enemy DoT statuses
        var dotDamage = 0
        val dotNamesAr = mutableListOf<String>()
        val decrementedStatuses = mutableMapOf<String, Int>()
        var enemyControlled = false
        for ((key, turns) in nextEnemyStatuses) {
            if (turns <= 0) continue
            val st = runCatching { CombatStatusEffect.valueOf(key) }.getOrNull() ?: continue
            if (st.damagePerTurn > 0) {
                dotDamage += st.damagePerTurn
                dotNamesAr.add(st.label(lang))
            }
            if (st.isControl) {
                enemyControlled = true
            }
            if (turns - 1 > 0) {
                decrementedStatuses[key] = turns - 1
            }
        }

        val totalDmg = damage + dotDamage
        val newEnemyHp = (session.enemyHealth - totalDmg).coerceAtLeast(0)
        var updatedChar = spendQiAndGainProf(character, qiCost, technique?.id, 5)
        val qiRegenGain = when {
            technique?.buff == "lifesteal_qi" || "tech_northern_darkness" in learnedIds -> 6
            "tech_wudang_internal" in learnedIds || "tech_drunken_beggar_qi" in learnedIds -> 4
            else -> 0
        }
        if (qiRegenGain > 0) {
            updatedChar = updatedChar.copy(
                cultivation = updatedChar.cultivation.copy(
                    qiCurrent = (updatedChar.cultivation.qiCurrent + qiRegenGain).coerceAtMost(updatedChar.cultivation.qiPool)
                )
            )
        }

        val dotSummary = if (dotDamage > 0) " [+${dotDamage} ${dotNamesAr.joinToString("/")}]" else ""
        val hitMsg = when (lang) {
            AppLanguage.ARABIC -> "ألحقت $damage ضرراً$dotSummary${if (isCrit) " (ضربة حرجة!)" else ""}${if (isCombo) " [تتابع!]" else ""}"
            AppLanguage.ENGLISH -> "Dealt $damage damage$dotSummary${if (isCrit) " (CRITICAL!)" else ""}${if (isCombo) " [COMBO!]" else ""}"
            AppLanguage.CHINESE -> "造成 $damage 点伤害$dotSummary${if (isCrit) "（暴击！）" else ""}${if (isCombo) "【连招！】" else ""}"
        }
        val extraLogs = listOfNotNull(statusAppliedMsg, hitMsg)

        if (newEnemyHp <= 0) {
            if (session.isTournament && session.tournamentRound < session.tournamentTotalRounds) {
                val nextRound = session.tournamentRound + 1
                val bracket = session.tournamentBracketNames
                val fallbackOpponent = when (nextRound) {
                    2 -> "Jade Swallow Lin"
                    3 -> "Crimson Blade Gao"
                    4 -> "Elder Shadow Xu"
                    else -> "Immortal Peak Arbiter"
                }
                val fallbackOpponentAr = when (nextRound) {
                    2 -> "السنونو اليشمي لين"
                    3 -> "النصل القرمزي غاو"
                    4 -> "الشيخ المتخفي شو"
                    else -> "حارس قمة الخالدين"
                }
                val nextFighter = bracket.getOrNull(nextRound) ?: fallbackOpponent
                val nextEn = nextFighter
                val nextAr = if (bracket.getOrNull(nextRound) != null) nextFighter else fallbackOpponentAr
                val nextZh = nextFighter
                val isFinalNext = nextRound >= session.tournamentTotalRounds
                val nextRoundLabel = when {
                    isFinalNext -> when (lang) {
                        AppLanguage.ARABIC -> "تأهلت إلى النهائي الكبير ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.ENGLISH -> "Victory! Advancing to Grand Finals ($nextRound/${session.tournamentTotalRounds})!"
                        AppLanguage.CHINESE -> "胜出！晋级总决赛（第 $nextRound/${session.tournamentTotalRounds} 轮）！"
                    }
                    else -> when (lang) {
                        AppLanguage.ARABIC -> "تأهلت إلى الجولة $nextRound من ${session.tournamentTotalRounds}!"
                        AppLanguage.ENGLISH -> "Victory! Advancing to Round $nextRound/${session.tournamentTotalRounds}!"
                        AppLanguage.CHINESE -> "胜出！晋级第 $nextRound/${session.tournamentTotalRounds} 轮！"
                    }
                }
                val extraLog = if (nextRound == 2 && bracket.size >= 5) {
                    listOf("${bracket.last()} def. ${bracket[2]}")
                } else emptyList()

                val nextHp = session.enemyMaxHealth + 24
                val nextSession = updatedDodgeSession.copy(
                    enemyNameEn = nextEn,
                    enemyNameAr = nextAr,
                    enemyNameZh = nextZh,
                    enemyMaxHealth = nextHp,
                    enemyHealth = nextHp,
                    enemyPower = session.enemyPower + 9,
                    enemyQi = session.enemyQi + 8,
                    enemyRealmOrder = session.enemyRealmOrder + if (nextRound % 2 == 0) 1 else 0,
                    tournamentRound = nextRound,
                    tournamentMatchesLog = session.tournamentMatchesLog + extraLog,
                    activeModifiersSummary = modifiersSummary,
                    lastTechniqueId = technique?.id,
                    enemyStatuses = emptyMap(),
                    playerShieldTurns = 0,
                    logs = (listOf(nextRoundLabel) + extraLogs + session.logs).take(20)
                )
                return Triple(updatedChar, nextSession, CombatResult.Hit(totalDmg, isCrit, qiCost, isCombo))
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
                updatedDodgeSession.copy(
                    enemyHealth = 0,
                    isFinished = true,
                    playerWon = true,
                    enemyStatuses = emptyMap(),
                    activeModifiersSummary = modifiersSummary,
                    lastTechniqueId = technique?.id,
                    logs = (listOf(winMsg) + extraLogs + session.logs).take(20)
                ),
                CombatResult.Hit(totalDmg, isCrit, qiCost, isCombo)
            )
        }

        val sessionBeforeEnemy = updatedDodgeSession.copy(
            enemyStatuses = decrementedStatuses,
            playerShieldTurns = nextShieldTurns
        )
        val (afterEnemyChar, enemyLog, finalShieldTurns) = if (enemyControlled) {
            val skipMsg = when (lang) {
                AppLanguage.ARABIC -> "الخصم مشلول أو متجمد وفقد دوره في الهجوم!"
                AppLanguage.ENGLISH -> "${session.enemyNameEn} is frozen/stunned and skips their counterattack!"
                AppLanguage.CHINESE -> "${session.enemyNameZh}处于冰冻或麻痹状态，无法反击！"
            }
            Triple(updatedChar, skipMsg, (nextShieldTurns - 1).coerceAtLeast(0))
        } else {
            resolveEnemyCounter(updatedChar, sessionBeforeEnemy, stance, techDodgeBoost, lang, rng)
        }
        val playerDefeated = afterEnemyChar.stats.health <= 0
        val finalSession = sessionBeforeEnemy.copy(
            enemyHealth = newEnemyHp,
            playerShieldTurns = finalShieldTurns,
            lastTechniqueId = technique?.id,
            activeModifiersSummary = modifiersSummary,
            isFinished = playerDefeated,
            playerWon = if (playerDefeated) false else null,
            logs = (listOf(enemyLog) + extraLogs + session.logs).take(20)
        )
        return Triple(afterEnemyChar, finalSession, CombatResult.Hit(totalDmg, isCrit, qiCost, isCombo))
    }

    private fun resolveEnemyCounter(
        character: Character,
        session: CombatSession,
        stance: CombatStance,
        activeTechDodgeBonus: Double,
        lang: AppLanguage,
        rng: SeededRNG
    ): Triple<Character, String, Int> {
        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val movementDodge = when {
            "tech_apex_spacetime_step" in learnedIds || "tech_void_dragon_step" in learnedIds -> 0.16
            "tech_lingbo_steps" in learnedIds || "tech_shadow_step_tang" in learnedIds || "tech_nine_ghost_void_steps" in learnedIds -> 0.12
            "tech_cloud_ladder" in learnedIds || "tech_hundred_changes" in learnedIds || "tech_emei_sword" in learnedIds || "tech_shadow_step" in learnedIds -> 0.07
            else -> 0.0
        }
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val techSessionDodge = maxOf(activeTechDodgeBonus, session.playerExtraDodge)
        val playerDodge = ((character.stats.qi / 260.0) + stance.dodgeBonus + talentMods.dodgeBonus + movementDodge + techSessionDodge).coerceIn(0.05, 0.80)
        val nextShieldTurns = (session.playerShieldTurns - 1).coerceAtLeast(0)
        if (rng.nextBoolean(playerDodge)) {
            val msg = when (lang) {
                AppLanguage.ARABIC -> "راوغت هجوم الخصم بخفة (${(playerDodge * 100).toInt()}% تفادي)!"
                AppLanguage.ENGLISH -> "You swiftly dodged the counterattack (${(playerDodge * 100).toInt()}% dodge)!"
                AppLanguage.CHINESE -> "你身法灵动，巧妙避开了反击！"
            }
            return Triple(character, msg, nextShieldTurns)
        }

        val armorMod = character.equipment.effectiveArmorModifier()
        val bodyTechDefMod = when {
            "tech_apex_undying_titan_body" in learnedIds || "tech_golden_glaze_arhat" in learnedIds -> 1.32
            "tech_obsidian_turtle_shell" in learnedIds || "tech_golden_bell_shield" in learnedIds -> 1.22
            "tech_iron_cloth_shirt" in learnedIds || "tech_arhat_fist" in learnedIds -> 1.12
            else -> 1.0
        }
        val physResMod = 1.0 + (character.expansion.specialPhysique?.physiqueId?.let { BirthAndPhysiqueCatalog.physiquesById[it]?.combatResilienceBonus } ?: 0.0)
        val shieldMitigation = if (session.playerShieldTurns > 0) 0.55 else 1.0
        val playerDef = (character.stats.qi / 3.0 + character.stats.health / 6.0) *
            stance.defenseMult *
            armorMod *
            bodyTechDefMod *
            physResMod *
            session.terrain.defenseMod
        val rawDmg = ((session.enemyPower * 0.65 - playerDef * 0.25) * shieldMitigation).toInt().coerceIn(3, 28)
        val newHp = (character.stats.health - rawDmg).coerceAtLeast(0)
        val updated = character.copy(
            stats = character.stats.copy(health = newHp).clamped(),
            isAlive = newHp > 0,
            causeOfDeath = if (newHp <= 0) "Defeated in martial combat against ${session.enemyNameEn}" else null
        )
        val shieldNote = if (session.playerShieldTurns > 0) " [درع -45%]" else ""
        val msg = when (lang) {
            AppLanguage.ARABIC -> "أصابك ${session.enemyNameAr} بـ $rawDmg ضرراً$shieldNote."
            AppLanguage.ENGLISH -> "${session.enemyNameEn} struck you for $rawDmg damage."
            AppLanguage.CHINESE -> "${session.enemyNameZh}击中你，造成 $rawDmg 点伤害。"
        }
        return Triple(updated, msg, nextShieldTurns)
    }

    fun attemptFlee(character: Character, session: CombatSession, rng: SeededRNG): Pair<Character, Boolean> {
        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val fleeTechBonus = when {
            "tech_hundred_changes" in learnedIds || "tech_beggar_wind_stride" in learnedIds -> 0.22
            "tech_shadow_step_tang" in learnedIds || "tech_lingbo_steps" in learnedIds -> 0.12
            else -> 0.0
        }
        val fleeChance = (0.45 + character.stats.qi / 200.0 + fleeTechBonus).coerceIn(0.35, 0.94)
        val fled = rng.nextBoolean(fleeChance)
        val updated = if (fled) {
            character.copy(stats = character.stats.copy(reputation = character.stats.reputation - 2).clamped())
        } else {
            character.copy(stats = character.stats.copy(health = character.stats.health - 12).clamped())
        }
        return updated to fled
    }

    fun attemptNegotiate(character: Character, rng: SeededRNG): Boolean {
        val cunningBonus = if (Trait.CUNNING in character.traits) 0.15 else 0.0
        val chance = (0.25 + character.stats.charisma / 160.0 + cunningBonus).coerceIn(0.20, 0.85)
        return rng.nextBoolean(chance)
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

    fun hasMatchingWeapon(character: Character, tech: TechniqueInfo): Boolean {
        val reqType = tech.requiredWeaponType
        if (tech.category != "WEAPON" || reqType.isNullOrBlank()) return true
        val req = reqType.uppercase()
        return character.inventory.any { item ->
            if (item.quantity <= 0) return@any false
            val text = (item.id + " " + item.nameEn + " " + item.nameAr + " " + item.type).lowercase()
            when (req) {
                "SWORD" -> "sword" in text || "سيف" in text
                "SABER" -> "saber" in text || "blade" in text || "نصل" in text || "ساطور" in text
                "SPEAR" -> "spear" in text || "lance" in text || "رمح" in text
                "STAFF" -> "staff" in text || "rod" in text || "عصا" in text
                "FAN" -> "fan" in text || "مروحة" in text
                "DAGGER" -> "dagger" in text || "خنجر" in text
                else -> "weapon" in text || item.type.equals("WEAPON", ignoreCase = true)
            }
        }
    }

    fun weaponTypeLabelAr(type: String?): String = when (type?.uppercase()) {
        "SWORD" -> "سيف"
        "SABER" -> "نصل / ساطور"
        "SPEAR" -> "رمح"
        "STAFF" -> "عصا"
        "FAN" -> "مروحة قتالية"
        "DAGGER" -> "خنجر"
        else -> "سلاح قتالي"
    }

    fun evaluateNpcKillDecision(character: Character, session: CombatSession): Pair<Boolean, String> {
        if (session.isFriendlyOrTournament || session.isTournament) {
            return false to "هذا نزال ودي أو بطولة رسمية؛ لا يُسمح بالقتل."
        }
        if (!session.playerInitiatedHostility || !session.opponentSufferedPain) {
            return false to "لم يبدأ اللاعب عداءً مُؤلِماً يدفع الخصم للمجازفة بالقتل."
        }
        var killScore = 40
        val closeAllies = character.relationships.count { it.isAlive && it.meter >= 60 }
        killScore -= closeAllies * 10
        if (character.expansion.background in listOf(
                CharacterBackground.MARTIAL_FAMILY,
                CharacterBackground.MERCHANT_FAMILY,
                CharacterBackground.NOBLE_SERVANT,
                CharacterBackground.SMALL_SCHOOL_STUDENT
            )
        ) {
            killScore -= 15
        }
        if (session.witnessesCount > 0) killScore -= session.witnessesCount * 12
        if (character.stats.reputation >= 50) killScore -= 15
        val heirPower = character.expansion.disciples.maxOfOrNull { (it.talent / 20).coerceAtLeast(1) } ?: 0
        if (heirPower >= session.enemyRealmOrder) killScore -= 18

        val shouldKill = killScore > 0
        val reason = if (shouldKill) {
            "قيّم الخصم الموقف: بدأتَ العداء وآلمتَه، والشهود قلائل وحلفاؤك غير كافين للانتقام، فقرر حسم القتال بالموت."
        } else {
            "تردّد الخصم في قتلك خشية انتقام المقربين منك، أو وجود شهود، أو ثقل سمعتك وخليفتك."
        }
        return shouldKill to reason
    }

    fun resolveCombatTurn(
        character: Character,
        session: CombatSession,
        mode: CombatActionMode,
        technique: TechniqueInfo?,
        lang: AppLanguage,
        rng: SeededRNG
    ): Triple<Character, CombatSession, CombatResult> {
        if (mode == CombatActionMode.DELIBERATE_MISTAKE) {
            if (!session.isFriendlyOrTournament && !session.isTournament) {
                val msg = "الأخطاء المتعمّدة متاحة فقط في البطولات والنزالات الودية."
                return Triple(
                    character,
                    session.copy(logs = session.logs + msg),
                    CombatResult.Failed(msg)
                )
            }
            val scenarioRoll = rng.nextInt(0..2)
            val scenarioText = when (scenarioRoll) {
                0 -> "تعمدتَ ترك ثغرة في وقفتك خلال النزال الودي ليحفظ الخصم ماء وجهه أمام الحضور؛ فكسبتَ احترامه وارتفعت سمعتك (+4 سمعة)."
                1 -> "أبطأتَ ضربتك في اللحظة الأخيرة وأظهرتَ تراجعاً تكتيكياً؛ فظن الخصم أنه تفوّق وكشف عن أسلوبه الحقيقي (+3 ذكاء)."
                else -> "تعثّرتَ عمداً في حركة جانبية لتهدئة التوتر وتحويل النزال إلى درس متبادل (+3 علاقات)."
            }
            val updatedStats = character.stats.copy(
                reputation = character.stats.reputation + if (scenarioRoll == 0) 4 else 1,
                smarts = character.stats.smarts + if (scenarioRoll == 1) 3 else 0
            ).clamped()
            val updatedSession = session.copy(
                isLethal = false,
                isFinished = true,
                playerWon = false,
                deliberateMistakesMade = session.deliberateMistakesMade + 1,
                logs = session.logs + scenarioText
            )
            return Triple(
                character.copy(stats = updatedStats),
                updatedSession,
                CombatResult.Miss(qiSpent = 0)
            )
        }

        if (technique != null && !hasMatchingWeapon(character, technique)) {
            val wName = weaponTypeLabelAr(technique.requiredWeaponType)
            val msg = "تقنية «${technique.nameAr}» تتطلب تجهيز/امتلاك سلاح ($wName) لتعمل!"
            return Triple(
                character,
                session.copy(logs = session.logs + msg),
                CombatResult.Failed(msg)
            )
        }

        val isSupportOrDefense = technique?.isSupportOrDefense() == true || mode == CombatActionMode.DEFEND_SKILL
        if (isSupportOrDefense) {
            val defenseBonus = (technique?.dodgeBonus ?: 0.15) + 0.25
            val mitigatedDamage = ((session.enemyPower * 0.25) * (1.0 - defenseBonus.coerceAtMost(0.75))).toInt().coerceAtLeast(1)
            val qiSpend = technique?.qiCost ?: 4
            val newHealth = (character.stats.health - mitigatedDamage).coerceAtLeast(1)
            val newCult = character.cultivation.copy(qiCurrent = (character.cultivation.qiCurrent - qiSpend).coerceAtLeast(0))
            val techLabel = technique?.nameAr ?: "وقفة دفاعية"
            val msg = "استخدمتَ «$techLabel» لصد مهارة الخصم دون نقاط قوة هجومية، فتقلّص الضرر إلى $mitigatedDamage فقط."
            return Triple(
                character.copy(
                    stats = character.stats.copy(health = newHealth).clamped(),
                    cultivation = newCult
                ),
                session.copy(logs = session.logs + msg),
                CombatResult.Miss(qiSpent = qiSpend)
            )
        }

        val updatedSession = session.copy(
            playerInitiatedHostility = session.playerInitiatedHostility || (!session.isTournament && !session.isFriendlyOrTournament),
            opponentSufferedPain = true
        )
        val (struckChar, nextSession, result) = resolvePlayerStrike(
            character = character,
            session = updatedSession,
            stance = CombatStance.BALANCED,
            technique = technique,
            lang = lang,
            rng = rng
        )
        val (shouldKill, reason) = evaluateNpcKillDecision(struckChar, nextSession)
        val finalSession = nextSession.copy(
            isLethal = shouldKill,
            npcKillEvaluationReasonAr = reason
        )
        if (finalSession.isFinished && finalSession.playerWon == false && !shouldKill && !struckChar.isAlive) {
            val sparedChar = struckChar.copy(
                isAlive = true,
                stats = struckChar.stats.copy(health = 10).clamped()
            )
            return Triple(
                sparedChar,
                finalSession.copy(logs = finalSession.logs + reason),
                result
            )
        }
        return Triple(struckChar, finalSession, result)
    }
}
