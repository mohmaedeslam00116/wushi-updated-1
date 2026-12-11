package com.example.domain.engine

import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.Cultivation
import com.example.data.model.EquipmentQuality
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.LifeLogEntry
import com.example.data.model.Location
import com.example.data.model.NpcRelationship
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.Stats
import com.example.data.model.TechniqueInfo
import com.example.data.model.Trait

data class AdvanceYearOutcome(
    val character: Character,
    val queuedEvents: List<GameEvent>,
    val updatedGossip: List<GossipItem>,
    val spontaneousEncounter: CombatEncounterInfo? = null
)

data class ActivityOutcome(
    val character: Character,
    val messageEn: String,
    val messageAr: String,
    val messageZh: String,
    val triggersCombat: Boolean = false,
    val triggersTournament: Boolean = false,
    val generatedGossip: GossipItem? = null
)

class GameEngine(
    val eventEngine: EventEngine = EventEngine(),
    val cultivationEngine: CultivationEngine = CultivationEngine(),
    val relationshipEngine: RelationshipEngine = RelationshipEngine(),
    val combatEngine: CombatEngine = CombatEngine(),
    val legacyAndGossipEngine: LegacyAndGossipEngine = LegacyAndGossipEngine()
) {

    fun createNewCharacter(
        name: String,
        gender: Gender,
        startingRegion: RegionInfo,
        traits: List<Trait>,
        customSeed: Long? = null
    ): Character {
        val cleanName = name.trim().ifEmpty { "Lin Feng" }
        val birthYear = 1042
        val lifeSeed = customSeed ?: SeededRNG.generateLifeSeed(cleanName, gender, birthYear, traits)
        val rng = SeededRNG(lifeSeed)

        val city = startingRegion.locations.firstOrNull()
        val location = Location(
            region = runCatching { RegionId.valueOf(startingRegion.id) }.getOrDefault(RegionId.CENTRAL_PLAINS),
            cityId = city?.id ?: "luoyang",
            cityEn = city?.nameEn ?: "Luoyang",
            cityAr = city?.nameAr ?: "لويانغ",
            cityZh = city?.nameZh ?: "洛阳"
        )

        val qi = rng.nextInt(10..25)
        var smarts = rng.nextInt(35..75)
        var looks = rng.nextInt(35..75)
        val charisma = rng.nextInt(35..70)
        if (Trait.GENIUS in traits) smarts += 18
        if (Trait.BEAUTIFUL in traits) looks += 20
        if (Trait.UGLY in traits) looks -= 18

        val parents = WuxiaCharacterCatalog.createParentsForHero(cleanName, location.region, rng)

        val birthLog = LifeLogEntry(
            age = 0,
            textEn = "Born as $cleanName in ${location.cityEn} (${startingRegion.nameEn}).",
            textAr = "وُلدت باسم $cleanName في ${location.cityAr} (${startingRegion.nameAr}).",
            textZh = "生于${startingRegion.nameZh}${location.cityZh}，取名$cleanName。",
            isMilestone = true
        )

        val maxAge = rng.nextInt(74..94)

        return Character(
            id = "char_${System.currentTimeMillis()}_${rng.nextInt(100..999)}",
            name = cleanName,
            gender = gender,
            birthYear = birthYear,
            currentAge = 0,
            maxAge = maxAge,
            seed = lifeSeed,
            generation = 1,
            stats = Stats(
                qi = qi,
                health = rng.nextInt(78..95),
                smarts = smarts,
                looks = looks,
                reputation = 5,
                karma = 0,
                wealth = rng.nextInt(80..180).toLong(),
                charisma = charisma
            ).clamped(),
            traits = traits,
            cultivation = Cultivation(qiPool = 50, qiCurrent = 50),
            location = location,
            relationships = parents,
            techniques = listOf(LearnedTechnique("tech_iron_palm", 10)),
            lifeLog = listOf(birthLog)
        )
    }

    fun advanceYear(
        character: Character,
        allEvents: List<GameEvent>,
        allSects: List<SectInfo>,
        currentGossip: List<GossipItem>,
        allEncounters: List<CombatEncounterInfo>
    ): AdvanceYearOutcome {
        if (!character.isAlive) {
            return AdvanceYearOutcome(character, emptyList(), currentGossip)
        }

        // Phase 1: Pre-Age checks (age increment, prison countdown, flag expiry)
        val nextAge = character.currentAge + 1
        val ageRng = SeededRNG(SeededRNG.getAgeSeed(character.seed, nextAge))
        val wasImprisoned = character.prisonYearsLeft > 0
        val nextPrisonYears = (character.prisonYearsLeft - 1).coerceAtLeast(0)
        val activeConsequenceFlags = character.consequenceFlags.filter {
            it.expiresAt == null || nextAge <= it.expiresAt
        }
        val logs = mutableListOf<LifeLogEntry>()

        if (wasImprisoned) {
            if (nextPrisonYears == 0) {
                logs.add(
                    LifeLogEntry(
                        age = nextAge,
                        textEn = "Served your final prison sentence and walked free into the Jianghu.",
                        textAr = "أنهيت محكوميتك في السجن الإمبراطوري وعدت حراً إلى الجيانغهو.",
                        textZh = "刑满释放，重获自由再入江湖。",
                        isMilestone = true
                    )
                )
            } else {
                logs.add(
                    LifeLogEntry(
                        age = nextAge,
                        textEn = "Endured a harsh year in the Imperial Prison ($nextPrisonYears yr(s) left).",
                        textAr = "قضيت عاماً قاسياً في السجن الإمبراطوري (متبقي $nextPrisonYears سنة).",
                        textZh = "在天牢中苦熬一年（尚余 $nextPrisonYears 年刑期）。"
                    )
                )
            }
        }

        // Phase 2: Stat Drift (health, looks, qi, smarts, karma)
        val ageHealthDrift = when {
            nextAge >= 70 -> -4
            nextAge >= 55 -> -2
            nextAge <= 18 -> 1
            else -> 0
        }
        val purityBonus = (character.cultivation.bodyPurity / 25).coerceAtMost(3)
        val prisonHealthPenalty = if (wasImprisoned) -3 else 0
        val deviationDrain = when (character.cultivation.deviation) {
            QiDeviationSeverity.NONE -> 0
            QiDeviationSeverity.MINOR -> -3
            QiDeviationSeverity.MAJOR -> -6
            QiDeviationSeverity.SEVERE -> -12
        }
        val looksDrift = if (nextAge >= 50) -1 else 0
        val qiDrift = when {
            character.trainedThisYear -> 3
            nextAge >= 12 -> -2
            else -> 0
        }
        val smartsDrift = when {
            nextAge < 25 -> 1
            nextAge in 25..40 && character.studiedThisYear -> 1
            nextAge >= 65 -> -1
            else -> 0
        }
        val karmaDrift = when {
            character.stats.karma > 20 -> -1
            character.stats.karma < -20 -> 1
            else -> 0
        }

        // Phase 3: Economic Tick (stipends + career + property income - living expenses + debt interest)
        val sect = allSects.find { it.id == character.sectId }
        val stipend = if (wasImprisoned) 0L else (sect?.stipend ?: 0L)
        val careerIncome = if (wasImprisoned) 0L else character.careerSalary
        val propertyIncome = (character.propertyValue * 0.08).toLong()
        val livingExpenses = if (nextAge < 12 || wasImprisoned) 0L else (20L + character.propertyValue / 100L).coerceAtMost(60L)
        val debtInterest = (character.debt * 0.08).toLong()

        val rawWealth = character.stats.wealth + stipend + careerIncome + propertyIncome - livingExpenses
        val (newWealth, newDebt) = if (rawWealth < 0L) {
            0L to (character.debt + debtInterest + (-rawWealth))
        } else {
            rawWealth to (character.debt + debtInterest)
        }

        // Milestone logs
        if (nextAge == 6) {
            logs.add(LifeLogEntry(6, "Began childhood schooling and basic conditioning.", "بدأت التعليم الأساسي وتمارين الطفولة.", "六岁启蒙读书，初学强身。", true))
        } else if (nextAge == 13) {
            logs.add(LifeLogEntry(13, "Entered adolescence — the Jianghu awaits.", "بلغت سن المراهقة — عالم الجيانغهو ينتظرك.", "步入少年之龄，初涉江湖。", true))
        } else if (nextAge == 18) {
            logs.add(LifeLogEntry(18, "Came of age! Marriage, sects, and grand ambitions beckon.", "بلغت سن الرشد! الزواج والطوائف والطموحات الكبرى تفتح أبوابها.", "十八岁加冠及笄，天地任尔驰骋。", true))
        }

        val updatedCooldowns = character.activityCooldowns
            .mapValues { (_, v) -> (v - 1).coerceAtLeast(0) }
            .filterValues { it > 0 }

        var updatedChar = character.copy(
            currentAge = nextAge,
            stats = character.stats.copy(
                health = character.stats.health + ageHealthDrift + purityBonus + prisonHealthPenalty + deviationDrain,
                looks = character.stats.looks + looksDrift,
                qi = character.stats.qi + qiDrift,
                smarts = character.stats.smarts + smartsDrift,
                karma = character.stats.karma + karmaDrift,
                wealth = newWealth
            ).clamped(),
            debt = newDebt,
            prisonYearsLeft = nextPrisonYears,
            trainedThisYear = false,
            studiedThisYear = false,
            consequenceFlags = activeConsequenceFlags,
            activityCooldowns = updatedCooldowns,
            lifeLog = (logs + character.lifeLog).take(120)
        )

        // Phase 4: NPC Tick (aging, relationship decay, AI actions, childbirth)
        updatedChar = relationshipEngine.advanceYearForNpcs(updatedChar, ageRng)
        val hasSpouse = updatedChar.relationships.any { it.type == RelationshipType.SPOUSE && it.isAlive }
        if (!wasImprisoned && hasSpouse && nextAge in 20..42 && ageRng.nextBoolean(0.20) && updatedChar.relationships.count { it.type == RelationshipType.CHILD } < 4) {
            updatedChar = relationshipEngine.tryHaveChild(updatedChar, ageRng).first
        }

        // Phase 5: Cultivation Tick (Qi pool recovery, deviation treatment, spontaneous Qi deviation check)
        val treatLeft = (updatedChar.cultivation.treatmentYearsLeft - 1).coerceAtLeast(0)
        val treatedDeviation = if (treatLeft == 0) QiDeviationSeverity.NONE else updatedChar.cultivation.deviation
        val spontaneousDeviation = if (treatedDeviation == QiDeviationSeverity.NONE) {
            cultivationEngine.checkSpontaneousDeviation(updatedChar.copy(cultivation = updatedChar.cultivation.copy(deviation = QiDeviationSeverity.NONE)), ageRng)
        } else treatedDeviation
        val finalTreatYears = if (treatedDeviation == QiDeviationSeverity.NONE && spontaneousDeviation != QiDeviationSeverity.NONE) 1 else treatLeft

        if (treatedDeviation == QiDeviationSeverity.NONE && spontaneousDeviation != QiDeviationSeverity.NONE) {
            val devLog = LifeLogEntry(
                age = nextAge,
                textEn = "Over-accumulated Qi triggered a Minor Qi Deviation!",
                textAr = "أدى تراكم التشي المفرط إلى انحراف تشي طفيف!",
                textZh = "真气淤积失衡，引发了轻微走火入魔！"
            )
            updatedChar = updatedChar.copy(lifeLog = (listOf(devLog) + updatedChar.lifeLog).take(120))
        }

        updatedChar = updatedChar.copy(
            cultivation = updatedChar.cultivation.copy(
                qiCurrent = updatedChar.cultivation.qiPool,
                deviation = spontaneousDeviation,
                treatmentYearsLeft = finalTreatYears
            )
        )

        // Phase 6: Event Selection (1-3 events for age 12..30, skipped if still serving prison term)
        val events = if (wasImprisoned) {
            emptyList()
        } else {
            eventEngine.getEventsForAge(nextAge, updatedChar, allEvents, ageRng)
        }

        // Phase 7: Jianghu Tick (reputation drift, sect promotion, bounty hunter ambush)
        val repDrift = if (updatedChar.stats.reputation > 20) -1 else 0
        var newRankIndex = updatedChar.sectRankIndex
        val sectLogs = mutableListOf<LifeLogEntry>()
        if (!wasImprisoned && sect != null && newRankIndex < sect.ranks.lastIndex && nextAge % 4 == 0 && updatedChar.stats.reputation >= 15 * (newRankIndex + 1)) {
            newRankIndex++
            sectLogs.add(
                LifeLogEntry(
                    age = nextAge,
                    textEn = "Promoted in ${sect.nameEn} to ${sect.ranks[newRankIndex]}!",
                    textAr = "تمت ترقيتك في ${sect.nameAr} إلى رتبة ${sect.ranksAr[newRankIndex]}!",
                    textZh = "在${sect.nameZh}晋升为${sect.ranksZh[newRankIndex]}！",
                    isMilestone = true
                )
            )
        }
        updatedChar = updatedChar.copy(
            stats = updatedChar.stats.copy(reputation = updatedChar.stats.reputation + repDrift).clamped(),
            sectRankIndex = newRankIndex,
            lifeLog = (sectLogs + updatedChar.lifeLog).take(120)
        )

        // Phase 8: Death Check (health <= 0, longevity expiration, or prison execution)
        val longevityBonus = updatedChar.cultivation.realm.order * 5
        val effectiveMaxAge = updatedChar.maxAge + longevityBonus
        val diedOfOldAge = nextAge >= effectiveMaxAge && ageRng.nextBoolean(0.35 + (nextAge - effectiveMaxAge) * 0.15)
        val executedInPrison = wasImprisoned && updatedChar.bounty >= 800L && ageRng.nextBoolean(0.20)
        if (updatedChar.stats.health <= 0 || diedOfOldAge || executedInPrison) {
            val cause = when {
                executedInPrison -> "Executed by Imperial Decree for high Jianghu bounty"
                updatedChar.stats.health <= 0 -> "Succumbed to injuries and meridian exhaustion"
                else -> "Passed away peacefully at an advanced age"
            }
            val ribbons = legacyAndGossipEngine.calculateRibbons(updatedChar)
            updatedChar = legacyAndGossipEngine.evaluateAchievements(updatedChar).copy(
                isAlive = false,
                causeOfDeath = cause,
                ribbons = ribbons
            )
            return AdvanceYearOutcome(updatedChar, emptyList(), currentGossip)
        }

        // Phase 9: Post-Age (gossip propagation, achievements, bounty hunter or wild ambush)
        val propagatedGossip = legacyAndGossipEngine.propagateGossip(currentGossip, ageRng)
        updatedChar = legacyAndGossipEngine.evaluateAchievements(updatedChar)

        val ambush = when {
            wasImprisoned -> null
            events.isEmpty() && updatedChar.bounty >= 200L && nextAge >= 16 && ageRng.nextBoolean(0.30) && allEncounters.isNotEmpty() -> {
                allEncounters.find { it.type == "BOUNTY_HUNTER" } ?: allEncounters.last()
            }
            events.isEmpty() && nextAge >= 14 && ageRng.nextBoolean(0.18) && allEncounters.isNotEmpty() -> {
                allEncounters[ageRng.nextInt(0 until allEncounters.size)]
            }
            else -> null
        }

        return AdvanceYearOutcome(
            character = updatedChar,
            queuedEvents = events,
            updatedGossip = propagatedGossip,
            spontaneousEncounter = ambush
        )
    }

    fun executeActivity(
        character: Character,
        activity: ActivityInfo,
        rng: SeededRNG
    ): ActivityOutcome {
        if (character.prisonYearsLeft > 0) {
            return ActivityOutcome(character, "Cannot perform activities while imprisoned.", "لا يمكنك تنفيذ أنشطة أثناء السجن.", "身陷囹圄，无法自由行动。")
        }
        if (character.currentAge < activity.minAge) {
            return ActivityOutcome(character, "Too young for this activity.", "عمرك أقل من المطلوب لهذا النشاط.", "年龄未达此活动要求。")
        }
        val cd = character.activityCooldowns[activity.id] ?: 0
        if (cd > 0) {
            return ActivityOutcome(character, "On cooldown for $cd year(s).", "قيد التهدئة لمدة $cd سنة.", "冷却中，还需 $cd 年。")
        }
        if (character.stats.wealth < activity.wealthCost) {
            return ActivityOutcome(character, "Not enough silver.", "لا تملك فضة كافية.", "银两不足。")
        }
        if (character.cultivation.qiCurrent < activity.qiCost) {
            return ActivityOutcome(character, "Not enough Qi.", "طاقة التشي غير كافية.", "真气不足。")
        }
        if (activity.debtPayAmount > 0L) {
            if (character.debt <= 0L) {
                return ActivityOutcome(character, "You have no outstanding debt.", "لا توجد عليك أي ديون حالياً.", "当前并无债务。")
            }
            if (character.stats.wealth <= 0L) {
                return ActivityOutcome(character, "Not enough silver to repay debt.", "لا تملك فضة لسداد الدين.", "银两不足，无法还债。")
            }
        }

        val lazyMod = if (Trait.LAZY in character.traits && activity.category == "CULTIVATION") 0.7 else 1.0
        val ambitiousMod = if (Trait.AMBITIOUS in character.traits && activity.category == "CULTIVATION") 1.25 else 1.0
        val progGain = (activity.cultivationProgressDelta * lazyMod * ambitiousMod).toInt()

        val debtPaid = if (activity.debtPayAmount > 0L) {
            minOf(character.debt, character.stats.wealth, activity.debtPayAmount)
        } else 0L

        val newStats = character.stats.copy(
            qi = character.stats.qi + activity.qiDelta,
            health = character.stats.health + activity.healthDelta,
            smarts = character.stats.smarts + activity.smartsDelta,
            looks = character.stats.looks + activity.looksDelta,
            reputation = character.stats.reputation + activity.reputationDelta,
            karma = character.stats.karma + activity.karmaDelta,
            wealth = character.stats.wealth - activity.wealthCost - debtPaid + activity.wealthDelta,
            charisma = character.stats.charisma + activity.charismaDelta
        ).clamped()

        val newCult = character.cultivation.copy(
            qiCurrent = (character.cultivation.qiCurrent - activity.qiCost + activity.qiDelta.coerceAtLeast(0)).coerceIn(0, character.cultivation.qiPool),
            qiPool = character.cultivation.qiPool + (activity.qiDelta.coerceAtLeast(0) / 2),
            comprehension = (character.cultivation.comprehension + activity.comprehensionDelta).coerceIn(0, 100),
            progress = (character.cultivation.progress + progGain).coerceIn(0, 120),
            deviation = if (activity.clearsDeviation) QiDeviationSeverity.NONE else character.cultivation.deviation,
            treatmentYearsLeft = if (activity.clearsDeviation) 0 else character.cultivation.treatmentYearsLeft
        )

        val updatedInventory = character.inventory.toMutableList()
        activity.rewardItem?.takeIf { it.isNotBlank() }?.let { itemId ->
            val idx = updatedInventory.indexOfFirst { it.id == itemId }
            if (idx >= 0) {
                updatedInventory[idx] = updatedInventory[idx].copy(quantity = updatedInventory[idx].quantity + 1)
            } else {
                val template = when (itemId) {
                    "pill_qi" -> InventoryItem("pill_qi", "Qi Condensation Pill", "حبة تكثيف التشي", "聚气丹", "pill", 1, 120)
                    "herb_spirit" -> InventoryItem("herb_spirit", "Crimson Spirit Herb", "عشبة الروح القرمزية", "朱灵草", "herb", 1, 90)
                    "sword_iron" -> InventoryItem("sword_iron", "Cold Iron Jian", "سيف الحديد البارد", "寒铁剑", "weapon", 1, 180)
                    else -> InventoryItem(itemId, "Jianghu Relic", "أثر جيانغهو", "江湖信物", "relic", 1, 100)
                }
                updatedInventory.add(template)
            }
        }

        val updatedEquipment = character.equipment.let { eq ->
            val withWeapon = activity.upgradeWeaponQuality?.let { qName ->
                val quality = runCatching { EquipmentQuality.valueOf(qName) }.getOrDefault(EquipmentQuality.RARE)
                if (quality.ordinal > eq.weaponQuality.ordinal) {
                    eq.copy(
                        weaponNameEn = "Spirit-Forged Jian",
                        weaponNameAr = "سيف روحي نادر",
                        weaponNameZh = "灵品青霜剑",
                        weaponQuality = quality
                    )
                } else eq
            } ?: eq
            activity.upgradeArmorQuality?.let { qName ->
                val quality = runCatching { EquipmentQuality.valueOf(qName) }.getOrDefault(EquipmentQuality.RARE)
                if (quality.ordinal > withWeapon.armorQuality.ordinal) {
                    withWeapon.copy(
                        armorNameEn = "Cloud-Silk Armor",
                        armorNameAr = "درع حرير السحاب",
                        armorNameZh = "云丝软甲",
                        armorQuality = quality
                    )
                } else withWeapon
            } ?: withWeapon
        }

        val (careerTitles, salary) = when (activity.id) {
            "act_imperial_exam" -> Triple("Imperial Scholar", "عالم إمبراطوري", "朝廷进士") to maxOf(character.careerSalary, 140L)
            "act_escort_job" -> Triple("Caravan Escort", "حارس قوافل", "镖局镖师") to maxOf(character.careerSalary, 80L)
            else -> Triple(character.careerTitleEn, character.careerTitleAr, character.careerTitleZh) to character.careerSalary
        }

        val newCooldowns = if (activity.cooldown > 0) {
            character.activityCooldowns + (activity.id to activity.cooldown)
        } else character.activityCooldowns

        // Social friend / romance creation using designed original Wuxia characters
        val updatedRels = character.relationships.toMutableList()
        if (activity.id == "act_make_friend" || activity.id == "act_romance") {
            val type = if (activity.id == "act_romance") RelationshipType.LOVER else RelationshipType.FRIEND
            updatedRels.add(
                WuxiaCharacterCatalog.pickDesignedNpc(
                    type = type,
                    initialMeter = if (type == RelationshipType.LOVER) 45 else 35,
                    playerAge = character.currentAge,
                    existingRelationships = updatedRels,
                    rng = rng
                )
            )
        }

        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Performed ${activity.nameEn}.",
            textAr = "نفّذت نشاط: ${activity.nameAr}.",
            textZh = "进行了「${activity.nameZh}」。"
        )

        val updatedChar = legacyAndGossipEngine.evaluateAchievements(
            character.copy(
                stats = newStats,
                cultivation = newCult,
                inventory = updatedInventory,
                equipment = updatedEquipment,
                propertyValue = (character.propertyValue + activity.propertyDelta).coerceAtLeast(0L),
                debt = (character.debt - debtPaid).coerceAtLeast(0L),
                careerTitleEn = careerTitles.first,
                careerTitleAr = careerTitles.second,
                careerTitleZh = careerTitles.third,
                careerSalary = salary,
                trainedThisYear = character.trainedThisYear || activity.category == "CULTIVATION",
                studiedThisYear = character.studiedThisYear || activity.category == "KNOWLEDGE",
                relationships = updatedRels,
                activityCooldowns = newCooldowns,
                lifeLog = (listOf(log) + character.lifeLog).take(120)
            )
        )

        val gossip = if (activity.category in listOf("CRIME", "COMBAT", "SOCIAL") && rng.nextBoolean(0.45)) {
            legacyAndGossipEngine.generateGossipFromAction(
                character = updatedChar,
                summaryEn = activity.nameEn,
                summaryAr = activity.nameAr,
                summaryZh = activity.nameZh,
                isPositive = activity.karmaDelta >= 0 && activity.reputationDelta >= 0,
                rng = rng
            )
        } else null

        return ActivityOutcome(
            character = updatedChar,
            messageEn = "Completed ${activity.nameEn}!",
            messageAr = "تم إكمال ${activity.nameAr}!",
            messageZh = "完成「${activity.nameZh}」！",
            triggersCombat = activity.triggersCombat,
            triggersTournament = activity.triggersTournament,
            generatedGossip = gossip
        )
    }

    fun travelToRegion(
        character: Character,
        region: RegionInfo,
        cityIndex: Int = 0
    ): Pair<Character, Boolean> {
        if (character.prisonYearsLeft > 0) return character to false
        if (character.stats.wealth < region.travelCost) return character to false
        val city = region.locations.getOrElse(cityIndex) { region.locations.first() }
        val newLocation = Location(
            region = runCatching { RegionId.valueOf(region.id) }.getOrDefault(RegionId.CENTRAL_PLAINS),
            cityId = city.id,
            cityEn = city.nameEn,
            cityAr = city.nameAr,
            cityZh = city.nameZh
        )
        val log = LifeLogEntry(
            age = character.currentAge + region.travelYears,
            textEn = "Traveled to ${city.nameEn} in ${region.nameEn} (${region.travelYears} yrs).",
            textAr = "سافرت إلى ${city.nameAr} في ${region.nameAr} (${region.travelYears} سنوات).",
            textZh = "历时${region.travelYears}年抵达${region.nameZh}${city.nameZh}。",
            isMilestone = true
        )
        val updated = character.copy(
            currentAge = character.currentAge + region.travelYears,
            stats = character.stats.copy(wealth = character.stats.wealth - region.travelCost).clamped(),
            location = newLocation,
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        )
        return updated to true
    }

    fun joinSect(
        character: Character,
        sect: SectInfo,
        allTechniques: List<TechniqueInfo>
    ): Pair<Character, Boolean> {
        if (character.currentAge < sect.minAge || character.stats.reputation < sect.minReputation) {
            return character to false
        }
        if (sect.femaleOnly && character.gender != Gender.FEMALE) {
            return character to false
        }
        val starterTech = allTechniques.firstOrNull { it.style == sect.id }
        val newTechs = if (starterTech != null && character.techniques.none { it.techniqueId == starterTech.id }) {
            character.techniques + LearnedTechnique(starterTech.id, 15)
        } else character.techniques

        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Joined ${sect.nameEn} as ${sect.ranks.first()}.",
            textAr = "انضممت إلى ${sect.nameAr} برتبة ${sect.ranksAr.first()}.",
            textZh = "正式拜入${sect.nameZh}，成为${sect.ranksZh.first()}。",
            isMilestone = true
        )
        val updated = legacyAndGossipEngine.evaluateAchievements(
            character.copy(
                sectId = sect.id,
                sectRankIndex = 0,
                stats = character.stats.copy(reputation = character.stats.reputation + sect.reputationBonus).clamped(),
                techniques = newTechs,
                lifeLog = (listOf(log) + character.lifeLog).take(120)
            )
        )
        return updated to true
    }

    fun learnTechnique(character: Character, tech: TechniqueInfo): Pair<Character, Boolean> {
        if (character.techniques.any { it.techniqueId == tech.id }) return character to false
        if (character.stats.qi < tech.minQi || character.stats.smarts < tech.minSmarts) return character to false
        val cost = 100L
        if (character.stats.wealth < cost) return character to false
        val updated = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - cost).clamped(),
            techniques = character.techniques + LearnedTechnique(tech.id, 15)
        )
        return updated to true
    }
}
