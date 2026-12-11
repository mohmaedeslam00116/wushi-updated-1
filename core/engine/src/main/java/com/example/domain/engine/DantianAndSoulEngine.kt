package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.AppLanguage
import com.example.data.model.BodyGateCatalog
import com.example.data.model.BodyTemperingMethod
import com.example.data.model.BodyTemperingRealm
import com.example.data.model.BodyTemperingState
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.Cultivation
import com.example.data.model.CultivationZoneId
import com.example.data.model.DantianState
import com.example.data.model.ElementMatrix
import com.example.data.model.ElementRelation
import com.example.data.model.LifeLogEntry
import com.example.data.model.MeridianProfile
import com.example.data.model.MeridianStage
import com.example.data.model.NpcRelationship
import com.example.data.model.ProgressionTier
import com.example.data.model.Realm
import com.example.data.model.RootElement
import com.example.data.model.SoulFragment
import com.example.data.model.SoulRealm
import com.example.data.model.SoulState
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.SpiritualRootType
import com.example.data.model.Stage
import com.example.data.model.Trait
import kotlin.math.min

enum class RootCompatibilityLevel(
    val efficiencyMultiplier: Double,
    val labelAr: String,
    val labelEn: String
) {
    HIGH(1.25, "توافق ممتاز", "High Compatibility"),
    MEDIUM(0.95, "توافق متوسط", "Moderate Compatibility"),
    POOR(0.55, "تعارض واضح (يسبب اضطراباً)", "Poor Compatibility (Causes Instability)")
}
data class VesselCandidate(
    val id: String,
    val name: String,
    val isLiving: Boolean,
    val hostPowerBeforeCycle: Int,
    val realmLabelAr: String,
    val realmLabelEn: String,
    val rootType: SpiritualRootType,
    val age: Int,
    val conditionAr: String,
    val conditionEn: String,
    val spiritualResistance: Int = 25,
    val hasProtectiveSeal: Boolean = false
)
data class ReincarnationResult(
    val succeeded: Boolean,
    val character: Character,
    val messageAr: String,
    val messageEn: String
)
data class BodyTemperResult(
    val succeeded: Boolean,
    val character: Character,
    val reachedNewRealm: Boolean = false,
    val messageAr: String,
    val messageEn: String
)
data class BodyGateResult(
    val succeeded: Boolean,
    val character: Character,
    val openedGateIndex: Int,
    val newFailStreak: Int,
    val currentChance: Double,
    val messageAr: String,
    val messageEn: String
)

class DantianAndSoulEngine(
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    fun calculatePowerScore(character: Character): Int {
        val c = character.cultivation
        val realmWeight = c.realm.order * 100
        val stageWeight = when (c.stage) {
            Stage.EARLY -> 10
            Stage.MIDDLE -> 30
            Stage.LATE -> 55
            Stage.PEAK -> 80
        }
        val statWeight = (character.stats.qi + character.stats.health + character.stats.smarts) / 2
        val soulWeight = character.expansion.soul.rank * 25
        val bt = character.expansion.bodyTempering
        val bodyRealmWeight = BodyTemperingRealm.fromOrder(bt.realmOrder).powerPerRealm
        val gatesWeight = bt.openedGates.sumOf { idx ->
            BodyGateCatalog.gates.find { it.index == idx }?.powerBonus ?: 0
        }
        return realmWeight + stageWeight + statWeight + soulWeight + bodyRealmWeight + gatesWeight
    }

    fun bodyTemperSilverCost(character: Character, method: BodyTemperingMethod): Long {
        val realmOrder = character.expansion.bodyTempering.realmOrder.coerceIn(0, 11)
        return method.baseSilverCost + (realmOrder * 35L)
    }

    fun bodyTemperHealthCost(character: Character, method: BodyTemperingMethod): Int {
        val nextRealm = BodyTemperingRealm.fromOrder((character.expansion.bodyTempering.realmOrder + 1).coerceAtMost(12))
        return (method.baseHealthCost * nextRealm.healthCostMult).toInt().coerceAtLeast(8)
    }

    fun temperBody(
        character: Character,
        method: BodyTemperingMethod,
        rng: SeededRNG
    ): BodyTemperResult {
        val bt = character.expansion.bodyTempering
        if (bt.realmOrder >= 12) {
            return BodyTemperResult(
                succeeded = false,
                character = character,
                messageAr = "بلغت ذروة عوالم صقل الجسد الاثني عشر (جسد الداو الخالد)!",
                messageEn = "You have already reached the 12th Body Tempering Pinnacle (Undying Dao Vessel)!"
            )
        }
        val silverCost = bodyTemperSilverCost(character, method)
        if (character.stats.wealth < silverCost) {
            return BodyTemperResult(
                succeeded = false,
                character = character,
                messageAr = "تحتاج $silverCost فضة لتجهيز مواد «${method.labelAr}».",
                messageEn = "Requires $silverCost silver for ${method.labelEn}."
            )
        }
        val healthCost = bodyTemperHealthCost(character, method)
        val rawHealthAfter = (character.stats.health - healthCost).coerceAtLeast(0)
        val bonusStep = if (rng.nextBoolean(0.25)) 6 else 0
        val newProgressRaw = bt.progress + method.progressGain + bonusStep
        val leveledUp = newProgressRaw >= 100
        val newRealmOrder = if (leveledUp) (bt.realmOrder + 1).coerceAtMost(12) else bt.realmOrder
        val newProgress = if (leveledUp) {
            if (newRealmOrder >= 12) 100 else (newProgressRaw - 100).coerceIn(0, 99)
        } else {
            newProgressRaw.coerceIn(0, 99)
        }
        val nextBt = bt.copy(
            realmOrder = newRealmOrder,
            progress = newProgress,
            totalTemperSessions = bt.totalTemperSessions + 1
        )
        val newStats = character.stats.copy(
            wealth = character.stats.wealth - silverCost,
            health = rawHealthAfter
        ).clamped()
        val died = newStats.health <= 0
        val realmObj = BodyTemperingRealm.fromOrder(newRealmOrder)
        val logs = if (leveledUp) {
            val entry = LifeLogEntry(
                age = character.currentAge,
                textEn = "Body Tempering advanced to Realm $newRealmOrder/12: ${realmObj.labelEn}!",
                textAr = "ارتقى صقل الجسد إلى العالم $newRealmOrder/12: «${realmObj.labelAr}»!",
                textZh = "炼体突破至第${newRealmOrder}重：${realmObj.labelZh}！",
                isMilestone = true
            )
            (listOf(entry) + character.lifeLog).take(120)
        } else {
            character.lifeLog
        }
        val updated = character.copy(
            stats = newStats,
            isAlive = !died,
            causeOfDeath = if (died) "Exhausted physical vitality during ${method.labelEn} body tempering" else character.causeOfDeath,
            expansion = character.expansion.copy(bodyTempering = nextBt),
            lifeLog = logs
        )
        val msgAr = when {
            died -> "استنزف «${method.labelAr}» آخر نقطة صحة لديك وانتهت هذه الحياة!"
            leveledUp -> "نجح صقل الجسد (-$healthCost صحة) وارتقيت للعالم $newRealmOrder/12: «${realmObj.labelAr}»!"
            else -> "تم صقل الجسد (-$healthCost صحة، تقدم $newProgress% نحو العالم ${newRealmOrder + 1})."
        }
        val msgEn = when {
            died -> "${method.labelEn} drained your final health and ended this life!"
            leveledUp -> "Body Tempering (-$healthCost HP) reached Realm $newRealmOrder/12: ${realmObj.labelEn}!"
            else -> "Body tempered (-$healthCost HP, $newProgress% toward Realm ${newRealmOrder + 1})."
        }
        return BodyTemperResult(
            succeeded = !died,
            character = updated,
            reachedNewRealm = leveledUp && !died,
            messageAr = msgAr,
            messageEn = msgEn
        )
    }

    fun eligibleGateAssistNpcs(character: Character): List<NpcRelationship> =
        character.relationships.filter { npc ->
            npc.isAlive &&
                npc.meter >= 80 &&
                npc.cultivationRealm.order > character.cultivation.realm.order
        }

    fun calculateGateOpenChance(
        character: Character,
        gateIndex: Int,
        assistNpc: NpcRelationship? = null
    ): Double {
        val gate = BodyGateCatalog.gates.find { it.index == gateIndex } ?: return 0.0
        val bt = character.expansion.bodyTempering
        val failStreak = (bt.gateFailStreaks[gateIndex] ?: 0).coerceIn(0, 5)
        // +2% per failed attempt, capped at 5 attempts (+10% max)
        val failBonus = failStreak * 0.02
        val validAssist = assistNpc?.takeIf {
            it.isAlive && it.meter >= 80 && it.cultivationRealm.order > character.cultivation.realm.order
        }
        val assistBonus = if (validAssist != null) {
            val gap = (validAssist.cultivationRealm.order - character.cultivation.realm.order).coerceAtLeast(1)
            (0.08 + gap * 0.03).coerceAtMost(0.18)
        } else 0.0
        val realmScale = (bt.realmOrder - gate.minBodyRealm).coerceAtLeast(0) * 0.008
        return (gate.baseSuccessChance + failBonus + assistBonus + realmScale).coerceIn(0.06, 0.78)
    }

    fun openBodyGate(
        character: Character,
        gateIndex: Int,
        assistNpc: NpcRelationship?,
        rng: SeededRNG
    ): BodyGateResult {
        val gate = BodyGateCatalog.gates.find { it.index == gateIndex }
            ?: return BodyGateResult(false, character, gateIndex, 0, 0.0, "بوابة جسد غير معروفة.", "Unknown body gate.")
        val bt = character.expansion.bodyTempering
        if (gateIndex in bt.openedGates) {
            return BodyGateResult(false, character, gateIndex, 0, 1.0, "هذه البوابة مفتوحة بالفعل.", "Gate already opened.")
        }
        if (bt.realmOrder < gate.minBodyRealm) {
            return BodyGateResult(
                false, character, gateIndex, bt.gateFailStreaks[gateIndex] ?: 0,
                calculateGateOpenChance(character, gateIndex, assistNpc),
                "فتح «${gate.nameAr}» يتطلب بلوغ عالم صقل الجسد ${gate.minBodyRealm} أولاً.",
                "Opening ${gate.nameEn} requires Body Tempering Realm ${gate.minBodyRealm}."
            )
        }
        val validAssist = assistNpc?.takeIf {
            it.isAlive && it.meter >= 80 && it.cultivationRealm.order > character.cultivation.realm.order
        }
        if (assistNpc != null && validAssist == null) {
            return BodyGateResult(
                false, character, gateIndex, bt.gateFailStreaks[gateIndex] ?: 0,
                calculateGateOpenChance(character, gateIndex, null),
                "المساعدة تتطلب معرفة حيّة بعلاقة ٨٠+ وعالم زراعة أقوى منك.",
                "Assistance requires a living ally with relation 80+ and a higher cultivation realm."
            )
        }
        if (character.stats.wealth < gate.silverCost) {
            return BodyGateResult(
                false, character, gateIndex, bt.gateFailStreaks[gateIndex] ?: 0,
                calculateGateOpenChance(character, gateIndex, validAssist),
                "تحتاج ${gate.silverCost} فضة لطقس فتح «${gate.nameAr}».",
                "Requires ${gate.silverCost} silver to attempt ${gate.nameEn}."
            )
        }

        val chanceBefore = calculateGateOpenChance(character, gateIndex, validAssist)
        val hpReduction = if (validAssist != null) (gate.healthCost * 0.25).toInt() else 0
        val hpCost = (gate.healthCost - hpReduction).coerceAtLeast(8)
        val newHealth = (character.stats.health - hpCost).coerceAtLeast(0)
        val died = newHealth <= 0
        val opened = rng.nextBoolean(chanceBefore)

        val updatedStreaks = bt.gateFailStreaks.toMutableMap()
        val updatedOpened = bt.openedGates.toMutableList()
        val nextStreak: Int
        if (opened) {
            updatedOpened.add(gateIndex)
            updatedStreaks.remove(gateIndex)
            nextStreak = 0
        } else {
            nextStreak = ((updatedStreaks[gateIndex] ?: 0) + 1).coerceAtMost(5)
            updatedStreaks[gateIndex] = nextStreak
        }
        val nextBt = bt.copy(
            openedGates = updatedOpened.distinct().sorted(),
            gateFailStreaks = updatedStreaks
        )
        val newStats = character.stats.copy(
            wealth = character.stats.wealth - gate.silverCost,
            health = newHealth
        ).clamped()
        val assistNoteAr = validAssist?.let { " بدفع طاقة من ${it.name}" } ?: ""
        val logEntry = if (opened && !died) {
            LifeLogEntry(
                age = character.currentAge,
                textEn = "Opened Body Gate #$gateIndex (${gate.nameEn}) (+${gate.powerBonus} Power)!",
                textAr = "فُتحت بوابة الجسد #$gateIndex: «${gate.nameAr}»$assistNoteAr (+${gate.powerBonus} قوة)!",
                textZh = "成功开启第${gateIndex}道肉身之门「${gate.nameZh}」！",
                isMilestone = true
            )
        } else null
        val logs = if (logEntry != null) (listOf(logEntry) + character.lifeLog).take(120) else character.lifeLog
        val updatedChar = character.copy(
            stats = newStats,
            isAlive = !died,
            causeOfDeath = if (died) "Body shattered attempting to force ${gate.nameEn}" else character.causeOfDeath,
            expansion = character.expansion.copy(bodyTempering = nextBt),
            lifeLog = logs
        )
        val chanceAfter = calculateGateOpenChance(updatedChar, gateIndex, validAssist)
        val msgAr = when {
            died -> "انهار جسدك أثناء محاولة فتح «${gate.nameAr}» (-$hpCost صحة) وانتهت هذه الحياة!"
            opened -> "انفتحت «${gate.nameAr}» بنجاح$assistNoteAr (-$hpCost صحة)! +${gate.powerBonus} قوة إجمالية!"
            else -> "فشل فتح «${gate.nameAr}» (-$hpCost صحة). ارتفعت نسبة النجاح المتراكمة إلى ${(chanceAfter * 100).toInt()}% ($nextStreak/5 محاولات، +${nextStreak * 2}%)."
        }
        val msgEn = when {
            died -> "Overexerted forcing ${gate.nameEn} (-$hpCost HP) and fell!"
            opened -> "Opened ${gate.nameEn} (-$hpCost HP)! +${gate.powerBonus} Total Power!"
            else -> "Failed to open ${gate.nameEn} (-$hpCost HP). Bonus streak now $nextStreak/5 (+${nextStreak * 2}%)."
        }
        return BodyGateResult(
            succeeded = opened && !died,
            character = updatedChar,
            openedGateIndex = gateIndex,
            newFailStreak = nextStreak,
            currentChance = chanceAfter,
            messageAr = msgAr,
            messageEn = msgEn
        )
    }

    fun evaluateTechniqueCompatibility(
        rootType: SpiritualRootType,
        compatibleRoots: List<SpiritualRootType>
    ): RootCompatibilityLevel {
        if (compatibleRoots.isEmpty()) return RootCompatibilityLevel.MEDIUM
        if (rootType == SpiritualRootType.PURE_HEAVENLY) return RootCompatibilityLevel.HIGH
        if (rootType == SpiritualRootType.NONE) return RootCompatibilityLevel.POOR
        if (rootType in compatibleRoots) return RootCompatibilityLevel.HIGH
        if (rootType == SpiritualRootType.DUAL_FIRE_WATER &&
            (SpiritualRootType.FIRE in compatibleRoots || SpiritualRootType.WATER in compatibleRoots)
        ) {
            return RootCompatibilityLevel.MEDIUM
        }
        return RootCompatibilityLevel.POOR
    }

    fun applyCompatibilityPenaltyIfNeeded(
        character: Character,
        compatibility: RootCompatibilityLevel,
        reasonAr: String
    ): Character {
        if (compatibility != RootCompatibilityLevel.POOR) return character
        val d = character.expansion.dantian
        val updatedReasons = (d.instabilityReasons + reasonAr).distinct().takeLast(5)
        return character.copy(
            expansion = character.expansion.copy(
                dantian = d.copy(
                    stability = (d.stability - 8).coerceAtLeast(10),
                    impurities = (d.impurities + 5).coerceAtMost(100),
                    instabilityReasons = updatedReasons
                )
            )
        )
    }

    fun evaluateElementMatrixCompatibility(
        character: Character,
        techElements: List<RootElement>,
        hasBalanceArt: Boolean = false
    ): ElementRelation {
        val profile = birthDestinyEngine.effectiveRootProfile(character)
        val hasHarmonious = character.expansion.meridianProfile.stage.order >= MeridianStage.HARMONIOUS.order
        return ElementMatrix.evaluateTechniqueCompatibility(profile, techElements, hasHarmonious, hasBalanceArt)
    }

    fun openDantian(character: Character, spendSilver: Long = 30L): Pair<Character, String> {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return character to "فتح بحر الدانتيان يتطلب وجود جذر روحي أولاً."
        }
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) {
            return character to "خطوط طولك مغلقة (المرحلة ١)؛ افتح مساراتك أولاً لتمرير التشي إلى الدانتيان."
        }
        val d = character.expansion.dantian
        if (d.dantianOpened) {
            return character to "بحر الدانتيان مفتوح لديك بالفعل."
        }
        if (character.stats.wealth < spendSilver) {
            return character to "تحتاج $spendSilver فضة لطقس فتح الدانتيان."
        }
        val updatedDantian = d.copy(
            dantianOpened = true,
            rootGrowthProgress = maxOf(d.rootGrowthProgress, 10),
            capacity = maxOf(d.capacity, 75),
            stability = maxOf(d.stability, 65)
        )
        val openLog = LifeLogEntry(
            age = character.currentAge,
            textEn = "Successfully opened your Dantian spirit sea!",
            textAr = "نجحت في فتح بحر الدانتيان الروحي وبداية تغذية جذرك!",
            textZh = "成功开辟丹田气海，正式踏入气海修行！",
            isMilestone = true
        )
        val updated = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - spendSilver).clamped(),
            expansion = character.expansion.copy(dantian = updatedDantian),
            lifeLog = (listOf(openLog) + character.lifeLog).take(120)
        )
        return updated to "تم فتح بحر الدانتيان بنجاح! يمكنك الآن الزراعة والتنقية بداخله."
    }

    fun cultivateDantian(character: Character): Pair<Character, String> {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return character to "لا يمكنك زراعة الدانتيان أو تدوير التشي دون جذر روحي؛ تبقى مسارات الجيانغهو وصقل الجسد مفتوحة."
        }
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) {
            return character to "خطوط طولك مغلقة (المرحلة ١)؛ افتح مساراتك أولاً لتمرير التشي بانتظام."
        }
        val d = character.expansion.dantian
        if (!d.dantianOpened) {
            return character to "بحر الدانتيان ما زال مغلقاً؛ افتح الدانتيان أولاً قبل الشروع في تنميته."
        }
        val root = birthDestinyEngine.effectiveRootProfile(character)
        val growthGain = (12 * root.quality.captureRateMod).toInt().coerceIn(7, 22)
        val purityGain = (4 * root.quality.controlMod).toInt().coerceIn(2, 8)
        val newGrowth = (d.rootGrowthProgress + growthGain).coerceAtMost(100)
        val newPurity = (d.purity + purityGain).coerceAtMost(100)
        val newImpurities = (d.impurities - 3).coerceAtLeast(0)
        val newStability = (d.stability + 4).coerceAtMost(100)
        val updatedDantian = d.copy(
            dantianOpened = true,
            rootGrowthProgress = newGrowth,
            purity = newPurity,
            impurities = newImpurities,
            stability = newStability,
            capacity = (d.capacity + 5).coerceAtMost(200)
        )
        var updated = character.copy(
            cultivation = character.cultivation.copy(
                progress = (character.cultivation.progress + 10).coerceAtMost(120),
                bodyPurity = ((character.cultivation.bodyPurity + 2).coerceAtMost(100))
            ),
            expansion = character.expansion.copy(dantian = updatedDantian)
        )
        updated = checkQiCondensationUnlock(updated)
        val msg = "نمو الألياف الجذرية: ${updated.expansion.dantian.rootGrowthProgress}% • النقاء ${updated.expansion.dantian.purity}%"
        return updated to msg
    }

    fun purifyDantian(character: Character, spendSilver: Long = 25L): Pair<Character, String> {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return character to "تطهير الدانتيان الروحي يتطلب وجود جذر روحي."
        }
        val d = character.expansion.dantian
        if (!d.dantianOpened) {
            return character to "بحر الدانتيان ما زال مغلقاً؛ افتح الدانتيان أولاً قبل تنقيته."
        }
        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val effectiveCost = when {
            "tech_emei_golden_needle_art" in learnedIds -> (spendSilver * 0.65).toLong().coerceAtLeast(10L)
            "tech_jade_cauldron_alchemy" in learnedIds -> (spendSilver * 0.70).toLong().coerceAtLeast(10L)
            else -> spendSilver
        }
        if (character.stats.wealth < effectiveCost) {
            return character to "تحتاج $effectiveCost فضة لمستلزمات تنقية الدانتيان."
        }
        val extraPurity = if ("tech_spirit_dew_refining" in learnedIds || "tech_tang_toxin_alchemy" in learnedIds) 4 else 0
        val updatedDantian = d.copy(
            purity = (d.purity + 10 + extraPurity).coerceAtMost(100),
            impurities = (d.impurities - 12 - extraPurity).coerceAtLeast(0),
            contamination = (d.contamination - 8).coerceAtLeast(0),
            stability = (d.stability + 12).coerceAtMost(100),
            instabilityReasons = if (d.stability + 12 >= 80) emptyList() else d.instabilityReasons
        )
        var updated = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - effectiveCost),
            expansion = character.expansion.copy(dantian = updatedDantian)
        )
        updated = checkQiCondensationUnlock(updated)
        return updated to "تمت تنقية الدانتيان: النقاء ${updatedDantian.purity}%، الاستقرار ${updatedDantian.stability}%."
    }

    fun checkQiCondensationUnlock(character: Character): Character {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) return character
        if (character.expansion.meridianProfile.stage == MeridianStage.CLOSED) return character
        val zones = character.expansion.zoneProgress
        val earlyZonesDone = listOf(
            CultivationZoneId.CHI_FOREST,
            CultivationZoneId.GHOST_VALLEY,
            CultivationZoneId.FLAME_MOUNTAINS
        ).all { id -> zones.find { it.zoneId == id }?.completed == true }

        val d = character.expansion.dantian
        if (!earlyZonesDone || d.qiCondensationUnlocked || d.rootGrowthProgress < 60 || d.stability < 45) {
            return character
        }
        val unlockedZones = zones.map { zp ->
            if (zp.zoneId == CultivationZoneId.VOID_SEA) zp.copy(unlocked = true) else zp
        }
        val updatedDantian = d.copy(qiCondensationUnlocked = true)
        val nextCultivation = if (character.cultivation.realm == Realm.QI_CONDENSATION) {
            character.cultivation.copy(
                realm = Realm.FOUNDATION_ESTABLISHMENT,
                stage = Stage.EARLY,
                rank = 1,
                qiPool = character.cultivation.qiPool + 40,
                qiCurrent = character.cultivation.qiPool + 40
            )
        } else character.cultivation

        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Qi Condensation unlocked after completing the three early zones! Cultivator World & Void Sea path opened.",
            textAr = "انفتح تكثيف التشي بعد إتمام متطلبات المناطق الثلاث الأولى! دخلت عالم المزارعين وفُتح بحر الفراغ.",
            textZh = "完成前三重秘境要求，开启炼气期并迈入修仙界（解锁虚空海）。",
            isMilestone = true
        )
        return character.copy(
            cultivation = nextCultivation,
            expansion = character.expansion.copy(
                progressionTier = ProgressionTier.CULTIVATOR,
                dantian = updatedDantian,
                zoneProgress = unlockedZones
            ),
            lifeLog = character.lifeLog + log
        )
    }

    // --- Soul Cultivation (Ranks 1-12) ---

    fun discoverSoulCultivation(character: Character): Character {
        val soul = character.expansion.soul
        if (soul.discovered && soul.rank >= 1) return character
        val updatedSoul = soul.copy(
            discovered = true,
            rank = 1,
            soulEnergy = 30,
            maxSoulEnergy = 30,
            soulDefense = 15,
            unlockedArts = soul.unlockedArts + "SOUL_SENSE"
        )
        return character.copy(
            expansion = character.expansion.copy(soul = updatedSoul)
        )
    }

    fun trainSoul(character: Character): Pair<Character, String> {
        val soul = if (!character.expansion.soul.discovered) {
            discoverSoulCultivation(character).expansion.soul
        } else character.expansion.soul

        if (soul.rank >= 12) {
            val topped = soul.copy(soulEnergy = soul.maxSoulEnergy)
            return character.copy(expansion = character.expansion.copy(soul = topped)) to
                "بلغت أعلى مرتبة للروح: سيادة الروح (12) واستعدت الطاقة الروحية."
        }

        val gain = 28 + (character.cultivation.comprehension / 4)
        var newProgress = soul.progress + gain
        var newRank = soul.rank.coerceAtLeast(1)
        var newMaxEnergy = soul.maxSoulEnergy
        var newDefense = soul.soulDefense
        var unlockedMessage = ""

        while (newProgress >= 100 && newRank < 12) {
            newProgress -= 100
            newRank += 1
            newMaxEnergy += 18
            newDefense += 14
            val realm = SoulRealm.fromRank(newRank)
            unlockedMessage = "ارتقت روحك إلى المرتبة $newRank: ${realm.labelAr}!"
        }

        val newArts = soul.unlockedArts.toMutableSet()
        if (newRank >= 1) newArts.add("SOUL_SENSE")
        if (newRank >= 4) newArts.add("SOUL_SHARD")
        if (newRank >= 6) newArts.add("MEMORY_ARCHIVE")
        if (newRank >= 7) newArts.add("SOUL_SPLIT")
        if (newRank >= 9) newArts.add("SOUL_SEAL")
        if (newRank >= 10) newArts.add("SOUL_DOMAIN")

        val updatedSoul = soul.copy(
            discovered = true,
            rank = newRank,
            progress = newProgress,
            maxSoulEnergy = newMaxEnergy,
            soulEnergy = newMaxEnergy,
            soulDefense = newDefense,
            unlockedArts = newArts
        )
        val updatedChar = character.copy(
            expansion = character.expansion.copy(soul = updatedSoul)
        )
        return updatedChar to (unlockedMessage.ifEmpty {
            "تقدمت زراعة الروح (${updatedSoul.progress}/100 نحو المرتبة التالية)."
        })
    }

    fun splitSoulFragment(character: Character, purposeAr: String, purposeEn: String): Pair<Character, String> {
        val soul = character.expansion.soul
        if (soul.rank < 4) {
            return character to "تقسيم الروح يتطلب المرتبة 4 على الأقل (شظية الوعي)."
        }
        val maxAllowedFragments = when {
            soul.rank >= 10 -> 3
            soul.rank >= 7 -> 2
            else -> 1
        }
        if (soul.activeFragments.size >= maxAllowedFragments) {
            return character to "بلغت الحد الأقصى للشظايا المسموحة ($maxAllowedFragments)؛ لا يمكن خلق نسخ لا نهائية."
        }
        val tier = when {
            soul.rank >= 10 -> "DISTRIBUTED"
            soul.rank >= 7 -> "SPLIT"
            else -> "SHARD"
        }
        val cost = if (tier == "SHARD") 10 else 20
        if (soul.soulEnergy < cost) {
            return character to "طاقة الروح غير كافية (المطلوب $cost)."
        }
        val fragment = SoulFragment(
            id = "frag_${System.currentTimeMillis()}",
            tier = tier,
            purposeEn = purposeEn,
            purposeAr = purposeAr,
            createdDay = character.expansion.actionPoints.currentDay,
            distanceLimit = soul.rank * 2,
            energyDrainPerDay = if (tier == "SHARD") 2 else 5
        )
        val updatedSoul = soul.copy(
            soulEnergy = soul.soulEnergy - cost,
            activeFragments = soul.activeFragments + fragment
        )
        return character.copy(expansion = character.expansion.copy(soul = updatedSoul)) to
            "فُصلت شظية روحية بنجاح (${updatedSoul.activeFragments.size}/$maxAllowedFragments)."
    }

    fun destroyOrRecallFragment(character: Character, fragmentId: String, damaged: Boolean): Character {
        val soul = character.expansion.soul
        val remaining = soul.activeFragments.filterNot { it.id == fragmentId }
        val integrityPenalty = if (damaged) 12 else 0
        val updatedSoul = soul.copy(
            activeFragments = remaining,
            integrity = (soul.integrity - integrityPenalty).coerceAtLeast(15)
        )
        return character.copy(expansion = character.expansion.copy(soul = updatedSoul))
    }

    fun setSoulDomain(character: Character, specialty: String): Pair<Character, String> {
        val soul = character.expansion.soul
        if (soul.rank < 8) {
            return character to "المجال الروحي يتطلب مرتبة روح مرتفعة (المرتبة 8+)."
        }
        val updatedSoul = soul.copy(domainSpecialty = specialty)
        return character.copy(expansion = character.expansion.copy(soul = updatedSoul)) to
            "تم تثبيت تخصص المجال الروحي: $specialty."
    }

    fun archiveMemory(character: Character, memoryText: String): Pair<Character, String> {
        val soul = character.expansion.soul
        if (soul.rank < 5) {
            return character to "أرشيف الذاكرة يتطلب المرتبة 5 على الأقل."
        }
        val cost = 12
        if (soul.soulEnergy < cost) {
            return character to "تحتاج $cost طاقة روحية لحفظ الذكرى."
        }
        val updated = soul.copy(
            soulEnergy = soul.soulEnergy - cost,
            memoryArchive = (soul.memoryArchive + memoryText).takeLast(16)
        )
        return character.copy(expansion = character.expansion.copy(soul = updated)) to
            "تم حفظ الذكرى في أرشيف الروح."
    }

    // --- Reincarnation Mechanics (Rules 16.1 - 16.6) ---

    fun canAttemptReincarnation(character: Character): Boolean =
        character.expansion.soul.rank >= 5

    fun calculateReincarnationChance(character: Character): Double {
        val soul = character.expansion.soul
        if (soul.rank < 5) return 0.0
        val base = soul.soulRealm.baseReincarnationChance
        val integrityMod = ((soul.integrity - 60) / 500.0).coerceIn(-0.08, 0.08)
        val techMod = if (soul.reincarnationTechniqueLearned) 0.12 else 0.0
        val stoneMod = if (character.expansion.spiritStones >= 3) 0.05 else 0.0
        return (base + integrityMod + techMod + stoneMod).coerceIn(0.02, 0.88)
    }

    fun enterReincarnationCycle(character: Character): Character {
        val entryPower = calculatePowerScore(character)
        return character.copy(
            expansion = character.expansion.copy(
                soul = character.expansion.soul.copy(
                    playerPowerAtReincarnationEntry = entryPower
                )
            )
        )
    }

    fun buildVesselCandidates(character: Character): List<VesselCandidate> {
        val entryPower = character.expansion.soul.playerPowerAtReincarnationEntry
            ?: calculatePowerScore(character)
        val deadVessels = listOf(
            VesselCandidate(
                id = "dead_young_scholar",
                name = "شو هان (طالب شاب متوفى)",
                isLiving = false,
                hostPowerBeforeCycle = 120,
                realmLabelAr = "فاني نقي",
                realmLabelEn = "Clean Mortal",
                rootType = SpiritualRootType.WATER,
                age = 17,
                conditionAr = "جسد ميت حديثاً سليم الأعضاء مع جذر ماء واضح.",
                conditionEn = "Recently deceased intact youth with clean Water Root.",
                spiritualResistance = 0
            ),
            VesselCandidate(
                id = "dead_wandering_disciple",
                name = "لينغ تشاو (تلميذ جيانغهو متوفى)",
                isLiving = false,
                hostPowerBeforeCycle = 210,
                realmLabelAr = "ممارس مبتدئ",
                realmLabelEn = "Early Initiate",
                rootType = SpiritualRootType.FIRE,
                age = 22,
                conditionAr = "جسد ميت مصاب إصابة سطحية لكنه يحتفظ بجذر نار قوي.",
                conditionEn = "Deceased outer disciple with minor wounds and Fire Root.",
                spiritualResistance = 0
            )
        )
        val livingVessels = listOf(
            VesselCandidate(
                id = "living_weak_initiate",
                name = "فينغ يو (ممارس مصاب حي)",
                isLiving = true,
                hostPowerBeforeCycle = (entryPower * 0.72).toInt().coerceAtLeast(80),
                realmLabelAr = "أضعف من قوتك عند الدخول",
                realmLabelEn = "Weaker than your entry power",
                rootType = SpiritualRootType.DUAL_FIRE_WATER,
                age = 19,
                conditionAr = "جسد حي أضعف من قوتك وقت دخول الدورة؛ يقاوم بوعيه الأصلي.",
                conditionEn = "Living host weaker than your entry power; resists with native will.",
                spiritualResistance = 30
            ),
            VesselCandidate(
                id = "living_equal_rogue",
                name = "باي مو (مبارز حي متكافئ)",
                isLiving = true,
                hostPowerBeforeCycle = entryPower,
                realmLabelAr = "مساوٍ لقوتك عند الدخول",
                realmLabelEn = "Equal to your entry power",
                rootType = SpiritualRootType.METAL,
                age = 24,
                conditionAr = "جسد حي مساوٍ لقوتك وقت دخول الدورة؛ مواجهة روحية صعبة.",
                conditionEn = "Living host equal to your entry power; fierce Soul Clash.",
                spiritualResistance = 55
            ),
            VesselCandidate(
                id = "living_golden_core_elder",
                name = "الشيخ تشي (سيد نواة ذهبية حي)",
                isLiving = true,
                hostPowerBeforeCycle = entryPower + 450,
                realmLabelAr = "أقوى منك — مرفوض قانونياً",
                realmLabelEn = "Stronger than entry power — Blocked",
                rootType = SpiritualRootType.PURE_HEAVENLY,
                age = 55,
                conditionAr = "كان أقوى منك وقت دخول دورة التناسخ؛ لا يمكن التلبّس به.",
                conditionEn = "Stronger than your entry power; possession strictly blocked.",
                spiritualResistance = 95,
                hasProtectiveSeal = true
            )
        )
        val soulRank = character.expansion.soul.rank
        return when {
            soulRank >= 12 -> deadVessels + livingVessels
            soulRank >= 8 -> deadVessels
            else -> emptyList()
        }
    }

    fun attemptReincarnationRebirth(
        character: Character,
        rng: SeededRNG
    ): ReincarnationResult {
        val prepped = enterReincarnationCycle(character)
        val soul = prepped.expansion.soul
        if (soul.rank < 5) {
            return ReincarnationResult(
                succeeded = false,
                character = prepped,
                messageAr = "فشل التناسخ: المراتب 1–4 تحمي الروح فقط ولا تفتح التناسخ بعد الموت.",
                messageEn = "Reincarnation blocked: Soul Ranks 1-4 protect against soul attacks only and unlock no rebirth."
            )
        }
        val chance = calculateReincarnationChance(prepped)
        if (!rng.nextBoolean(chance)) {
            val degraded = prepped.copy(
                expansion = prepped.expansion.copy(
                    soul = soul.copy(
                        rank = (soul.rank - 1).coerceAtLeast(1),
                        integrity = (soul.integrity - 20).coerceAtLeast(10),
                        memoryArchive = soul.memoryArchive.drop(1)
                    )
                )
            )
            return ReincarnationResult(
                succeeded = false,
                character = degraded,
                messageAr = "فشلت محاولة التناسخ رغم الفرصة (${(chance * 100).toInt()}%)، وفقدت الروح جزءاً من استقرارها وذكرياتها.",
                messageEn = "Reincarnation failed (${(chance * 100).toInt()}% odds). Soul integrity and memories suffered."
            )
        }
        val reborn = transferSoulToNewBody(
            oldChar = prepped,
            newName = "${prepped.name} (II)",
            newAge = 6,
            newRoot = SpiritualRootType.NONE,
            newRealm = Realm.QI_CONDENSATION,
            vesselOriginInfo = null
        )
        return ReincarnationResult(
            succeeded = true,
            character = reborn,
            messageAr = "نجح التناسخ عبر صدى الروح! تبدأ حياة جديدة مع بقاء ذكريات أرشيفك وتاريخ العالم.",
            messageEn = "Reincarnation succeeded! A new life begins carrying your Soul Archive and World Memory."
        )
    }

    fun attemptVesselReincarnation(
        character: Character,
        vessel: VesselCandidate,
        rng: SeededRNG
    ): ReincarnationResult {
        val prepped = enterReincarnationCycle(character)
        val soul = prepped.expansion.soul
        val entryPower = soul.playerPowerAtReincarnationEntry ?: calculatePowerScore(prepped)

        if (vessel.isLiving) {
            if (soul.rank < 12) {
                return ReincarnationResult(
                    succeeded = false,
                    character = prepped,
                    messageAr = "التلبّس بجسد حي يتطلب المرتبة 12 (سيادة الروح).",
                    messageEn = "Living vessel possession requires Soul Rank 12 (Soul Sovereignty)."
                )
            }
            // Strict Rule 16.3 comparison against recorded entry power
            if (vessel.hostPowerBeforeCycle > entryPower) {
                return ReincarnationResult(
                    succeeded = false,
                    character = prepped,
                    messageAr = "رُفض الجسد: كان صاحبه (${vessel.hostPowerBeforeCycle}) أقوى من قوتك المسجلة وقت دخول دورة التناسخ ($entryPower).",
                    messageEn = "Vessel rejected: host power (${vessel.hostPowerBeforeCycle}) exceeded your entry power ($entryPower)."
                )
            }
            if (vessel.hasProtectiveSeal) {
                return ReincarnationResult(
                    succeeded = false,
                    character = prepped,
                    messageAr = "رُفض الجسد بسبب وجود ختم حماية روحي قوي.",
                    messageEn = "Vessel rejected due to a strong spiritual protection seal."
                )
            }
            // Soul Clash odds for equal/weaker living host
            val clashScore = soul.soulDefense + (entryPower - vessel.hostPowerBeforeCycle) / 5
            val odds = ((clashScore - vessel.spiritualResistance + 55) / 100.0).coerceIn(0.25, 0.85)
            if (!rng.nextBoolean(odds)) {
                val damaged = prepped.copy(
                    expansion = prepped.expansion.copy(
                        soul = soul.copy(integrity = (soul.integrity - 25).coerceAtLeast(10))
                    )
                )
                return ReincarnationResult(
                    succeeded = false,
                    character = damaged,
                    messageAr = "انتهت المواجهة الروحية داخل الجسد الحي بالفشل، وتضرر استقرار روحك.",
                    messageEn = "The internal Soul Clash against the living host failed, shaking your soul integrity."
                )
            }
        } else {
            if (soul.rank < 8) {
                return ReincarnationResult(
                    succeeded = false,
                    character = prepped,
                    messageAr = "دخول جسد ميت صالح يتطلب المرتبة 8 على الأقل.",
                    messageEn = "Dead vessel reincarnation requires at least Soul Rank 8."
                )
            }
        }

        val vesselInfoAr = "${vessel.name} (${if (vessel.isLiving) "جسد حي متلبَّس" else "جسد ميت مُعاد إحياؤه"})"
        val reborn = transferSoulToNewBody(
            oldChar = prepped,
            newName = vessel.name.substringBefore(" ("),
            newAge = vessel.age,
            newRoot = vessel.rootType,
            newRealm = Realm.QI_CONDENSATION,
            vesselOriginInfo = vesselInfoAr
        )
        return ReincarnationResult(
            succeeded = true,
            character = reborn,
            messageAr = "تم التناسخ داخل الوعاء: $vesselInfoAr. تبقى قوة الجسد الجديد ضمن حدوده الأصلية!",
            messageEn = "Reincarnated into vessel: ${vessel.name}. Body stats follow the vessel's limits."
        )
    }

    private fun transferSoulToNewBody(
        oldChar: Character,
        newName: String,
        newAge: Int,
        newRoot: SpiritualRootType,
        newRealm: Realm,
        vesselOriginInfo: String?
    ): Character {
        val oldSoul = oldChar.expansion.soul
        val retainedNotes = (oldSoul.memoryArchive + oldChar.expansion.knowledgePrinciples).distinct().takeLast(10)
        val preservedSoul = oldSoul.copy(
            soulEnergy = oldSoul.maxSoulEnergy,
            activeFragments = emptyList(),
            reincarnationCount = oldSoul.reincarnationCount + 1,
            activeVesselOriginInfo = vesselOriginInfo,
            memoryArchive = retainedNotes
        )
        // Rule 16.5: Soul + World Memory + Insights persist; body strength, old Dantian, silver, and physical items do NOT carry over automatically
        val freshDantian = DantianState(
            dantianOpened = false,
            rootType = newRoot,
            rootGrowthProgress = 0,
            purity = 55,
            impurities = 30,
            stability = 80
        )
        val preservedWorld = oldChar.expansion.worldState
        val rebirthLog = LifeLogEntry(
            age = newAge,
            textEn = "Reincarnation Cycle #${preservedSoul.reincarnationCount}: Awoke as $newName with retained soul memories.",
            textAr = "دورة التناسخ #${preservedSoul.reincarnationCount}: استيقظت باسم $newName مع بقاء ذكريات الروح وذاكرة العالم.",
            textZh = "转生轮回第${preservedSoul.reincarnationCount}世：以${newName}之身苏醒，保留神魂记忆与世界史录。",
            isMilestone = true
        )
        val newRootProfile = SpiritualRootProfile.fromLegacy(newRoot)
        val newMeridianProfile = MeridianProfile(
            stage = if (newRoot == SpiritualRootType.NONE) MeridianStage.CLOSED else MeridianStage.OPEN,
            controlStability = if (newRoot == SpiritualRootType.NONE) 40 else 58,
            celestialRollExecuted = false,
            celestialRollLogAr = null,
            celestialRollLogEn = null
        )
        val rebornTraits = oldChar.traits.filter { it in listOf(Trait.GENIUS, Trait.COMPASSIONATE, Trait.AMBITIOUS, Trait.CUNNING, Trait.BRAVE) }
        return oldChar.copy(
            id = "char_reinc_${System.currentTimeMillis()}",
            name = newName,
            currentAge = newAge,
            maxAge = 84 + (preservedSoul.rank * 4),
            generation = oldChar.generation + 1,
            isAlive = true,
            causeOfDeath = null,
            stats = oldChar.stats.copy(
                qi = 15,
                health = 82,
                reputation = 5,
                wealth = 40L
            ).clamped(),
            cultivation = Cultivation(
                realm = newRealm,
                stage = Stage.EARLY,
                rank = 1,
                progress = 0,
                qiPool = 50,
                qiCurrent = 50,
                comprehension = (oldChar.cultivation.comprehension * 0.65).toInt().coerceAtLeast(15)
            ),
            traits = rebornTraits,
            sectId = null,
            sectRankIndex = 0,
            relationships = emptyList(),
            inventory = emptyList(),
            lifeLog = listOf(rebirthLog),
            expansion = oldChar.expansion.copy(
                progressionTier = ProgressionTier.FANI,
                spiritStones = 0L,
                fatigue = 0,
                poisonLevel = 0,
                actionPoints = ActionPointState(),
                dantian = freshDantian,
                soul = preservedSoul,
                injuries = emptyList(),
                knowledgePrinciples = retainedNotes,
                worldState = preservedWorld,
                rootProfile = newRootProfile,
                meridianProfile = newMeridianProfile,
                specialPhysique = null,
                innateTalentIds = oldChar.expansion.innateTalentIds.distinct().take(3),
                learnedManuals = emptyList(),
                activeCultivationManualId = null,
                bodyTempering = BodyTemperingState(),
                legacyClaimed = false
            )
        )
    }
}
