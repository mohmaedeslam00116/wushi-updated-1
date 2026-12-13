package com.example.domain.engine

import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.CombatStatusEffect
import com.example.data.model.CultivationMethodSpec
import com.example.data.model.CustomTechniqueDef
import com.example.data.model.ManualProgressState
import com.example.data.model.TalentRarity
import com.example.data.model.ElementRelation
import com.example.data.model.InnateTalentId
import com.example.data.model.LifeLogEntry
import com.example.data.model.MeridianStage
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.Stage
import com.example.data.model.Trait

data class CultivationPracticeResult(
    val succeeded: Boolean,
    val character: Character,
    val messageAr: String,
    val messageEn: String
)

class CultivationEngine(
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    fun requiresPillForNextBreakthrough(character: Character): Boolean =
        character.cultivation.rank >= 9

    fun hasBreakthroughPill(character: Character): Boolean =
        character.inventory.any {
            (it.id == "pill_qi" || it.id.startsWith("pill_qi__")) && it.quantity > 0
        }

    fun canAttemptBreakthrough(character: Character): Boolean {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return false
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) return false
        val c = character.cultivation
        val atMax = c.realm == Realm.MAHAYANA && c.stage == Stage.PEAK && c.rank >= 9
        val isInjured = character.expansion.injuries.isNotEmpty()
        val pillReady = !requiresPillForNextBreakthrough(character) || hasBreakthroughPill(character)
        return !atMax &&
            !isInjured &&
            c.deviation == QiDeviationSeverity.NONE &&
            c.progress >= 100 &&
            character.stats.qi >= 25 &&
            character.currentAge >= 12 &&
            pillReady
    }

    fun breakthroughBlocker(character: Character): String? {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return "NO_ROOT"
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) return "MERIDIAN_CLOSED"
        val c = character.cultivation
        if (c.progress < 100 || character.currentAge < 12) return null
        if (character.expansion.injuries.isNotEmpty()) return "INJURED"
        if (c.deviation != QiDeviationSeverity.NONE) return "DEV"
        if (requiresPillForNextBreakthrough(character) && !hasBreakthroughPill(character)) return "PILL"
        return null
    }

    fun checkSpontaneousDeviation(character: Character, rng: SeededRNG): QiDeviationSeverity {
        if (character.cultivation.deviation != QiDeviationSeverity.NONE) return character.cultivation.deviation
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return QiDeviationSeverity.NONE
        val root = birthDestinyEngine.effectiveRootProfile(character)
        val physCompat = birthDestinyEngine.evaluatePhysiqueRootCompatibility(character)
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val hasDaoHeart = character.expansion.specialPhysique?.physiqueId == "DAO_HEART_BODY"
        var instability = when {
            character.cultivation.progress > 110 -> 0.12
            character.stats.karma <= -65 -> 0.08
            else -> 0.0
        }
        if (instability > 0.0) {
            instability += (root.quality.lossPenalty - 0.10).coerceAtLeast(0.0) * 0.35
            if (physCompat == ElementRelation.CONFLICT_SEVERE) instability += 0.04
            instability -= talentMods.deviationReduction
            if (hasDaoHeart) instability -= 0.04
        }
        return if (instability > 0.0 && rng.nextBoolean(instability.coerceIn(0.01, 0.35))) {
            QiDeviationSeverity.MINOR
        } else QiDeviationSeverity.NONE
    }

    fun calculateBreakthroughChance(character: Character): Double {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return 0.0
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) return 0.0
        val c = character.cultivation
        val hasMaster = character.relationships.any { it.type == RelationshipType.MASTER && it.isAlive }
        val hasPill = hasBreakthroughPill(character)
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val masterBonus = if (hasMaster) 0.10 else 0.0
        val pillBonus = if (hasPill) 0.14 else 0.0
        val consumedElixirBonus = (character.expansion.pendingBreakthroughPillBonus / 100.0).coerceIn(0.0, 0.35)
        val root = birthDestinyEngine.effectiveRootProfile(character)
        val rootMod = (root.quality.captureRateMod - 1.0) * 0.12
        val meridianMod = (character.expansion.meridianProfile.stage.qiPassEfficiency - 1.0) * 0.08
        val physSpec = character.expansion.specialPhysique?.physiqueId?.let { BirthAndPhysiqueCatalog.physiquesById[it] }
        val physMod = if (physSpec?.id == "DAO_HEART_BODY") 0.05 else 0.0
        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val techBonus = (if ("tech_nine_turn_elixir_art" in learnedIds) 0.08 else 0.0) +
            (if ("tech_emei_lunar_breath" in learnedIds) 0.06 else 0.0) +
            (if ("tech_spirit_dew_refining" in learnedIds) 0.05 else 0.0) +
            (if ("tech_damo_sword" in learnedIds || "tech_jade_cauldron_alchemy" in learnedIds) 0.03 else 0.0)
        val activeManual = character.expansion.activeCultivationManualId?.let { CultivationManualCatalog.byId(it) }
        val activeManualBonus = activeManual?.breakthroughBonus ?: 0.0
        val passiveManualBonus = (character.expansion.learnedManuals.size * 0.004).coerceAtMost(0.06)
        val base = 0.56 + (c.comprehension / 360.0) + (c.bodyPurity / 450.0)
        return (base + talentMods.breakthroughBonus + masterBonus + pillBonus + consumedElixirBonus + rootMod + meridianMod + physMod + techBonus + activeManualBonus + passiveManualBonus)
            .coerceIn(0.25, 0.98)
    }

    fun manualLearnBlocker(character: Character, manual: CultivationManualInfo): String? {
        if (manual.id in character.expansion.learnedManuals) return "ALREADY_LEARNED"
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return "NO_ROOT"
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) return "MERIDIAN_CLOSED"
        if (character.cultivation.realm.order < manual.minRealmOrder) return "REALM_LOW"
        if (character.cultivation.comprehension < manual.minComprehension) return "COMPREHENSION_LOW"
        if (character.stats.wealth < manual.silverCost) return "SILVER"
        return null
    }

    fun learnCultivationManual(character: Character, manual: CultivationManualInfo): Pair<Character, String> {
        if (manual.id in character.expansion.learnedManuals) {
            return character to "أنت تتقن دليل «${manual.nameAr}» بالفعل."
        }
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return character to "دراسة دلائل الزراعة تتطلب امتلاك جذر روحي."
        }
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) {
            return character to "افتح خطوط طولك أولاً لتطبيق مسارات دليل الزراعة."
        }
        if (character.cultivation.realm.order < manual.minRealmOrder) {
            return character to "يتطلب هذا الدليل بلوغ عالم ${manual.minRealmOrder}+."
        }
        if (character.cultivation.comprehension < manual.minComprehension) {
            return character to "يتطلب هذا الدليل استيعاباً لا يقل عن ${manual.minComprehension}."
        }
        if (character.stats.wealth < manual.silverCost) {
            return character to "لا تملك ${manual.silverCost} فضة لاقتناء هذا الدليل."
        }
        val updatedManuals = (character.expansion.learnedManuals + manual.id).distinct()
        val equippedId = character.expansion.activeCultivationManualId ?: manual.id
        val newStats = character.stats.copy(wealth = character.stats.wealth - manual.silverCost).clamped()
        val newCult = character.cultivation.copy(
            bodyPurity = (character.cultivation.bodyPurity + manual.purityBonus).coerceAtMost(100),
            comprehension = (character.cultivation.comprehension + 2).coerceAtMost(100)
        )
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Studied Cultivation Manual: ${manual.nameEn} (${manual.rarity.labelEn}).",
            textAr = "درست دليل الزراعة: «${manual.nameAr}» (${manual.rarity.labelAr}).",
            textZh = "研习修炼功法：《${manual.nameZh}》。",
            isMilestone = true
        )
        val updated = character.copy(
            stats = newStats,
            cultivation = newCult,
            expansion = character.expansion.copy(
                learnedManuals = updatedManuals,
                activeCultivationManualId = equippedId
            ),
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        )
        return updated to "تم استيعاب دليل الزراعة «${manual.nameAr}» بنجاح!"
    }

    fun equipCultivationManual(character: Character, manualId: String?): Character {
        if (manualId != null && manualId !in character.expansion.learnedManuals) return character
        return character.copy(expansion = character.expansion.copy(activeCultivationManualId = manualId))
    }

    fun practiceCultivationMethod(
        character: Character,
        method: CultivationMethodSpec,
        rng: SeededRNG
    ): CultivationPracticeResult {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return CultivationPracticeResult(
                false, character,
                "تتطلب طرق الزراعة وجود جذر روحي؛ يمكنك صقل جسدك من تبويب صقل الجسد.",
                "Cultivation methods require a Spiritual Root; Body Tempering remains available."
            )
        }
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) {
            return CultivationPracticeResult(
                false, character,
                "خطوط طولك مغلقة؛ افتحها أولاً قبل ممارسة طرق الزراعة.",
                "Your Meridians are closed; open them first to channel Qi."
            )
        }
        val activeManual = character.expansion.activeCultivationManualId?.let { CultivationManualCatalog.byId(it) }
        if (method.requiresManual && activeManual == null) {
            return CultivationPracticeResult(
                false, character,
                "يرجى دراسة وتفعيل أحد دلائل الزراعة أولاً لاستخدام هذا الأسلوب.",
                "Please learn and equip a Cultivation Manual first to practice this method."
            )
        }
        if (character.stats.wealth < method.silverCost) {
            return CultivationPracticeResult(
                false, character,
                "تحتاج ${method.silverCost} فضة لتجهيز موارد هذه الطريقة.",
                "Requires ${method.silverCost} silver to perform ${method.labelEn}."
            )
        }
        val root = birthDestinyEngine.effectiveRootProfile(character)
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val manualMult = 1.0 + (activeManual?.qiSpeedBonus ?: 0.0)
        val elementMatch = activeManual != null && (
            activeManual.primaryElement == "UNIVERSAL" ||
                root.elements.any { it.name.equals(activeManual.primaryElement, ignoreCase = true) }
            )
        val resonanceMult = if (elementMatch) 1.20 else 1.0
        val speedMult = (root.quality.captureRateMod * (1.0 + talentMods.cultivationSpeedMod) * manualMult * resonanceMult)
            .coerceIn(0.65, 3.2)

        val qiGain = (method.qiGainBase * speedMult).toInt().coerceAtLeast(3)
        val progressGain = (method.progressGainBase * speedMult).toInt().coerceAtLeast(6)
        val purityGain = method.purityGain + (activeManual?.purityBonus ?: 0)
        val compGain = method.comprehensionGain + if (rng.nextBoolean(0.35)) 1 else 0

        val statQiGain = if (progressGain >= 20) 2 else 1
        val newStats = character.stats.copy(
            wealth = character.stats.wealth - method.silverCost,
            qi = character.stats.qi + statQiGain
        ).clamped()
        val c = character.cultivation
        val newCult = c.copy(
            progress = (c.progress + progressGain).coerceAtMost(120),
            qiCurrent = (c.qiCurrent + qiGain).coerceAtMost(c.qiPool),
            bodyPurity = (c.bodyPurity + purityGain).coerceAtMost(100),
            comprehension = (c.comprehension + compGain).coerceAtMost(100)
        )
        val updated = character.copy(
            stats = newStats,
            cultivation = newCult,
            expansion = character.expansion.copy(
                fatigue = (character.expansion.fatigue + method.fatigueGain).coerceAtMost(100)
            )
        )
        val manualNoteAr = activeManual?.let { " بدليل «${it.nameAr}»" } ?: ""
        return CultivationPracticeResult(
            succeeded = true,
            character = updated,
            messageAr = "أتممت ${method.labelAr}$manualNoteAr: +$progressGain% تقدم، +$qiGain تشي، +$purityGain نقاء.",
            messageEn = "Completed ${method.labelEn}: +$progressGain% progress, +$qiGain Qi, +$purityGain purity."
        )
    }

    fun attemptBreakthrough(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, BreakthroughResult> {
        val chance = calculateBreakthroughChance(character)
        val success = rng.nextBoolean(chance)

        val updatedInventory = character.inventory.toMutableList()
        val pillIdx = updatedInventory.indexOfFirst {
            (it.id == "pill_qi" || it.id.startsWith("pill_qi__")) && it.quantity > 0
        }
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
                inventory = updatedInventory,
                expansion = character.expansion.copy(pendingBreakthroughPillBonus = 0)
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
                causeOfDeath = if (newStats.health <= 0) "Severe Qi Deviation during breakthrough" else null,
                expansion = character.expansion.copy(pendingBreakthroughPillBonus = 0)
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

    fun recordManualUsageComprehension(character: Character, gain: Int = 4): Character {
        val activeId = character.expansion.activeCultivationManualId ?: return character
        val currentMap = character.expansion.manualProgress.toMutableMap()
        val prev = currentMap[activeId] ?: ManualProgressState(manualId = activeId)
        currentMap[activeId] = prev.copy(comprehension = (prev.comprehension + gain).coerceAtMost(100))
        return character.copy(expansion = character.expansion.copy(manualProgress = currentMap))
    }

    fun attemptManualUpgrade(
        character: Character,
        manual: CultivationManualInfo,
        useComplementaryVolume: Boolean,
        rng: SeededRNG
    ): Pair<Character, String> {
        if (manual.id !in character.expansion.learnedManuals) {
            return character to "يجب أن تقتني دليل «${manual.nameAr}» أولاً."
        }
        val currentMap = character.expansion.manualProgress.toMutableMap()
        val state = currentMap[manual.id] ?: ManualProgressState(manualId = manual.id)
        if (character.currentAge < state.cooldownUntilAge) {
            val left = state.cooldownUntilAge - character.currentAge
            return character to "تحتاج إلى الانتظار $left سنوات قبل إعادة محاولة تطوير «${manual.nameAr}»."
        }
        if (state.upgradeLevel >= 5) {
            return character to "وصل دليل «${manual.nameAr}» إلى أقصى مستوى إتقان."
        }
        val baseChance = 0.35 + (state.comprehension / 200.0) + (if (useComplementaryVolume) 0.30 else 0.0)
        val success = rng.nextBoolean(baseChance.coerceIn(0.20, 0.95))
        return if (success) {
            val updatedState = state.copy(
                upgradeLevel = state.upgradeLevel + 1,
                complementaryVolumesFound = state.complementaryVolumesFound + (if (useComplementaryVolume) 1 else 0),
                comprehension = (state.comprehension + 8).coerceAtMost(100)
            )
            currentMap[manual.id] = updatedState
            val log = LifeLogEntry(
                age = character.currentAge,
                textEn = "Refined cultivation manual ${manual.nameEn} to Lv.${updatedState.upgradeLevel}.",
                textAr = "طوّرت دليل الزراعة «${manual.nameAr}» إلى المستوى ${updatedState.upgradeLevel}.",
                textZh = "推演功法《${manual.nameZh}》至第${updatedState.upgradeLevel}重。",
                isMilestone = true
            )
            character.copy(
                expansion = character.expansion.copy(manualProgress = currentMap),
                lifeLog = (listOf(log) + character.lifeLog).take(120)
            ) to "نجح تطوير دليل «${manual.nameAr}» إلى المستوى ${updatedState.upgradeLevel}!"
        } else {
            currentMap[manual.id] = state.copy(
                lastFailedAge = character.currentAge,
                cooldownUntilAge = character.currentAge + 5
            )
            character.copy(
                expansion = character.expansion.copy(manualProgress = currentMap)
            ) to "فشل تطوير الدليل؛ عليك الانتظار 5 سنوات قبل إعادة المحاولة."
        }
    }

    fun customTechniqueBlocker(character: Character): String? {
        if (character.cultivation.realm.order < 4) return "REALM_TOO_LOW"
        if (character.expansion.customTechniques.isNotEmpty()) return "MUST_FORGET_EXISTING"
        if (character.currentAge < character.expansion.customTechniqueCooldownUntilAge) return "COOLDOWN"
        return null
    }

    fun forgetCustomTechnique(character: Character, techniqueId: String): Pair<Character, String> {
        val remaining = character.expansion.customTechniques.filterNot { it.id == techniqueId }
        if (remaining.size == character.expansion.customTechniques.size) {
            return character to "التقنية غير موجودة."
        }
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Forgot custom technique to clear the Dao mind.",
            textAr = "نسيت تقنيتك الخاصة لتفريغ ذهنك لصناعة تقنية جديدة.",
            textZh = "散去自创武学，重归本心。"
        )
        return character.copy(
            expansion = character.expansion.copy(customTechniques = remaining),
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        ) to "تم نسيان التقنية الخاصة."
    }

    fun createCustomTechnique(
        character: Character,
        nameAr: String,
        nameEn: String,
        category: String,
        targetRealmOrder: Int,
        rarity: TalentRarity,
        rng: SeededRNG
    ): Pair<Character, String> {
        val blocker = customTechniqueBlocker(character)
        when (blocker) {
            "REALM_TOO_LOW" -> return character to "صناعة التقنيات الخاصة تتطلب الوصول إلى العالم الرابع على الأقل."
            "MUST_FORGET_EXISTING" -> return character to "يجب نسيان تقنيتك الخاصة الحالية قبل صناعة تقنية جديدة."
            "COOLDOWN" -> {
                val left = character.expansion.customTechniqueCooldownUntilAge - character.currentAge
                return character to "يجب الانتظار $left سنة (50 سنة بين المحاولات) قبل صناعة تقنية جديدة."
            }
        }
        val maxAllowedRealm = (character.cultivation.realm.order + 2).coerceAtMost(9)
        val clampedRealm = targetRealmOrder.coerceIn(character.cultivation.realm.order, maxAllowedRealm)
        val isSupport = category == "MOVEMENT" || category == "DEFENSE"
        val rarityMult = when (rarity) {
            TalentRarity.MORTAL -> 1.0
            TalentRarity.RARE -> 1.25
            TalentRarity.EPIC -> 1.50
            TalentRarity.LEGENDARY -> 1.85
            TalentRarity.MYTHIC -> 2.25
        }
        val power = if (isSupport) 0 else ((35 + clampedRealm * 18) * rarityMult).toInt()
        val qiCost = (8 + clampedRealm * 3).coerceAtMost(45)
        val statusEffect = if (isSupport) null else listOf(
            CombatStatusEffect.BLEED,
            CombatStatusEffect.STUN,
            CombatStatusEffect.QI_BURN,
            CombatStatusEffect.ARMOR_BREAK
        )[rng.nextInt(0..3)]
        val dodge = if (isSupport) (0.14 + clampedRealm * 0.02).coerceAtMost(0.35) else 0.04
        val effectAr = when {
            category == "MOVEMENT" -> "يزيد المراوغة بنسبة ${(dodge * 100).toInt()}% دون نقاط قوة هجومية"
            category == "DEFENSE" -> "يمتص الضرر ويرفع الصد بنسبة ${(dodge * 100).toInt()}% دون نقاط قوة هجومية"
            else -> "تأثير خاص: ${statusEffect?.labelAr ?: "اختراق الدرع"}"
        }
        val effectEn = when {
            category == "MOVEMENT" -> "Boosts dodge by ${(dodge * 100).toInt()}% with 0 attack power"
            category == "DEFENSE" -> "Mitigates incoming skills by ${(dodge * 100).toInt()}% with 0 attack power"
            else -> "Special effect: ${statusEffect?.labelEn ?: "Armor Break"}"
        }
        val custom = CustomTechniqueDef(
            id = "custom_tech_${character.currentAge}_${rng.nextInt(0..9999)}",
            nameEn = nameEn.ifBlank { "Custom ${category.lowercase()} Art" },
            nameAr = nameAr.ifBlank { "تقنية مبتكرة" },
            nameZh = "自创武学",
            category = category,
            power = power,
            qiCost = qiCost,
            realmOrder = clampedRealm,
            rarity = rarity,
            specialEffectAr = effectAr,
            specialEffectEn = effectEn,
            statusEffect = statusEffect,
            statusChance = if (isSupport) 0.0 else 0.30,
            dodgeBonus = dodge,
            createdAtAge = character.currentAge
        )
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Created custom technique: ${custom.nameEn} (${rarity.labelEn}).",
            textAr = "ابتكرت تقنيتك الخاصة: «${custom.nameAr}» (${rarity.labelAr}) بمستوى عالم $clampedRealm.",
            textZh = "自创武学《${custom.nameZh}》。",
            isMilestone = true
        )
        return character.copy(
            expansion = character.expansion.copy(
                customTechniques = listOf(custom),
                customTechniqueCooldownUntilAge = character.currentAge + 50
            ),
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        ) to "تم ابتكار التقنية الخاصة «${custom.nameAr}» بنجاح!"
    }

}
