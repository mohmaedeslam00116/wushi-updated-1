package com.example.domain.engine

import com.example.data.model.ActionPointType
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BirthDestinyBundle
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.BodyGateCatalog
import com.example.data.model.BodyTemperingRealm
import com.example.data.model.BodyTemperingState
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.CharacterExpansionState
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.Cultivation
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.DantianState
import com.example.data.model.ElementRelation
import com.example.data.model.EquipmentQuality
import com.example.data.model.GameEvent
import com.example.data.model.EventChoice
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.InnateTalentId
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.LifeLogEntry
import com.example.data.model.Location
import com.example.data.model.MeridianProfile
import com.example.data.model.MeridianStage
import com.example.data.model.NpcRelationship
import com.example.data.model.ProgressionTier
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.SpiritualRootType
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
    val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine(),
    val eventEngine: EventEngine = EventEngine(birthDestinyEngine),
    val cultivationEngine: CultivationEngine = CultivationEngine(birthDestinyEngine),
    val relationshipEngine: RelationshipEngine = RelationshipEngine(),
    val combatEngine: CombatEngine = CombatEngine(birthDestinyEngine),
    val legacyAndGossipEngine: LegacyAndGossipEngine = LegacyAndGossipEngine(),
    val actionPointEngine: ActionPointEngine = ActionPointEngine(),
    val dantianAndSoulEngine: DantianAndSoulEngine = DantianAndSoulEngine(birthDestinyEngine),
    val worldSimulationEngine: WorldSimulationEngine = WorldSimulationEngine(actionPointEngine, dantianAndSoulEngine, birthDestinyEngine),
    val alchemyEngine: AlchemyEngine = AlchemyEngine(birthDestinyEngine),
    val storyEngine: StoryEngine = StoryEngine(actionPointEngine, worldSimulationEngine, dantianAndSoulEngine, birthDestinyEngine),
    val ascensionSealEngine: AscensionSealEngine = AscensionSealEngine(),
    val ascensionNarrativeEngine: AscensionSealNarrativeEngine = AscensionSealNarrativeEngine(ascensionSealEngine),
    val livingWorldEngine: LivingWorldEngine = LivingWorldEngine()
) {

    fun createNewCharacter(
        name: String,
        gender: Gender,
        startingRegion: RegionInfo,
        traits: List<Trait>,
        customSeed: Long? = null,
        background: CharacterBackground = CharacterBackground.ORPHAN,
        spiritualRoot: SpiritualRootType = SpiritualRootType.NONE,
        birthBundle: BirthDestinyBundle? = null,
        rerollsUsed: Int = 0,
        rerollsRemaining: Int = 3,
        birthOmenId: String? = null,
        reincarnationUpgrades: Map<String, Int> = emptyMap()
    ): Character {
        val defaultNames = listOf(
            "لين فنغ", "تشين يان", "شياو تشن", "هان لي", "يي فان",
            "مو تشينغ", "شو شوان", "لونغ تيان", "باي يي", "فانغ يوان"
        )
        val cleanName = name.trim().ifEmpty { defaultNames[(customSeed ?: 0L).let { kotlin.math.abs(it % defaultNames.size).toInt() }] }
        val birthYear = 1042
        val lifeSeed = customSeed ?: SeededRNG.generateLifeSeed(cleanName, gender, birthYear, traits)
        val rng = SeededRNG(lifeSeed)

        val city = startingRegion.locations.firstOrNull()
        val location = Location(
            region = runCatching { RegionId.valueOf(startingRegion.id) }
                .getOrDefault(RegionId.CENTRAL_PLAINS).canonical(),
            cityId = city?.id ?: "luoyang",
            cityEn = city?.nameEn ?: "Luoyang",
            cityAr = city?.nameAr ?: "لويانغ",
            cityZh = city?.nameZh ?: "洛阳"
        )

        val luckLvl = reincarnationUpgrades["DESTINY_LUCK"] ?: 0
        val resolvedBundle = (birthBundle ?: run {
            val generated = birthDestinyEngine.rollBirthBundle(background, traits, lifeSeed, 0, luckLvl)
            if (spiritualRoot != SpiritualRootType.NONE) {
                generated.copy(
                    rootProfile = SpiritualRootProfile.fromLegacy(spiritualRoot),
                    meridianProfile = MeridianProfile(stage = MeridianStage.OPEN, controlStability = 62)
                )
            } else {
                generated.copy(
                    rootProfile = SpiritualRootProfile(),
                    meridianProfile = MeridianProfile(stage = MeridianStage.CLOSED, controlStability = 40)
                )
            }
        }).let { b ->
            b.copy(innateTalentIds = b.innateTalentIds.distinct().take(3))
        }
        val effectiveOmenId = birthOmenId ?: resolvedBundle.birthOmenId
        val omen = BirthOmenCatalog.byId[effectiveOmenId]

        val statUpLvl = reincarnationUpgrades["STARTING_STATS"] ?: 0
        val silverUpLvl = reincarnationUpgrades["STARTING_SILVER"] ?: 0
        val qiPoolUpLvl = reincarnationUpgrades["STARTING_QI_POOL"] ?: 0
        val soulUpLvl = reincarnationUpgrades["SOUL_FOUNDATION"] ?: 0
        val techInsightLvl = reincarnationUpgrades["TECHNIQUE_INSIGHT"] ?: 0

        val qi = rng.nextInt(10..25) + (statUpLvl * 8)
        var smarts = rng.nextInt(35..75) + (statUpLvl * 8)
        var looks = rng.nextInt(35..75) + (omen?.looksMod ?: 0) + (statUpLvl * 8)
        val charisma = (rng.nextInt(35..70) + background.charismaMod + (omen?.charismaMod ?: 0) + (statUpLvl * 8)).coerceIn(10, 150)
        if (Trait.GENIUS in traits) smarts += 18
        if (Trait.BEAUTIFUL in traits) looks += 20
        if (Trait.UGLY in traits) looks -= 18

        val father = NpcRelationship(
            npcId = "npc_father_${rng.nextInt(100..999)}",
            name = "${cleanName.substringBefore(" ")} تشي",
            gender = Gender.MALE,
            age = rng.nextInt(25..36),
            type = RelationshipType.PARENT,
            meter = rng.nextInt(60..90),
            lastInteractionAge = 0
        )
        val mother = NpcRelationship(
            npcId = "npc_mother_${rng.nextInt(100..999)}",
            name = listOf("السيدة شين", "السيدة ليان", "السيدة باي", "السيدة تشينغ", "السيدة مو", "السيدة يو")[rng.nextInt(0..5)],
            gender = Gender.FEMALE,
            age = rng.nextInt(22..32),
            type = RelationshipType.PARENT,
            meter = rng.nextInt(65..95),
            lastInteractionAge = 0
        )

        val birthLog = LifeLogEntry(
            age = 0,
            textEn = "Born as $cleanName in ${location.cityEn} (${startingRegion.nameEn})." +
                (omen?.let { " Omen: ${it.nameEn} (${it.effectEn})." } ?: ""),
            textAr = "وُلدت باسم $cleanName في ${location.cityAr} (${startingRegion.nameAr})." +
                (omen?.let { " طابع الميلاد: ${it.nameAr} (${it.effectAr})." } ?: ""),
            textZh = "生于${startingRegion.nameZh}${location.cityZh}，取名$cleanName。",
            isMilestone = true
        )

        val maxAge = rng.nextInt(74..94)

        val baseHealth = (rng.nextInt(78..95) + background.physiqueMod + (omen?.healthMod ?: 0)).coerceIn(50, 100)
        val baseSmarts = (smarts + background.smartsMod + (omen?.smartsMod ?: 0)).coerceIn(15, 150)
        val baseWealth = (rng.nextInt(80..180).toLong() + background.silverMod + (omen?.silverMod ?: 0L) + (silverUpLvl * 120L)).coerceAtLeast(10L)
        val baseRep = (5 + background.reputationMod + (omen?.reputationMod ?: 0)).coerceIn(0, 150)
        val baseKarma = (omen?.karmaMod ?: 0).coerceIn(-100, 100)

        val effectiveMeridianProfile = resolvedBundle.meridianProfile.copy(
            controlStability = (resolvedBundle.meridianProfile.controlStability + (omen?.meridianStabilityMod ?: 0)).coerceIn(0, 100)
        )
        val effectiveRootProfile = resolvedBundle.rootProfile
        val legacyRoot = effectiveRootProfile.toLegacyRootType()
        val cappedInnateIds = resolvedBundle.innateTalentIds.distinct().take(3)
        val combinedTraits = (traits + cappedInnateIds.mapNotNull { it.toLegacyTraitOrNull() }).distinct().take(3)
        val (storyAr, storyEn) = birthDestinyEngine.buildBirthNarratives(
            name = cleanName,
            background = background,
            root = effectiveRootProfile,
            meridian = effectiveMeridianProfile,
            talentIds = resolvedBundle.innateTalentIds,
            fateStar = resolvedBundle.fateStar,
            baseHealth = baseHealth,
            baseSmarts = baseSmarts
        )

        val dantianState = DantianState(
            dantianOpened = false,
            rootType = legacyRoot,
            rootGrowthProgress = 0,
            purity = (effectiveRootProfile.purity + (omen?.dantianPurityMod ?: 0)).coerceIn(20, 100),
            impurities = (34 + (omen?.dantianImpuritiesMod ?: 0)).coerceIn(0, 100),
            stability = (85 + (omen?.dantianStabilityMod ?: 0)).coerceIn(10, 100)
        )
        val seededWorld = worldSimulationEngine.createInitialWorldState(lifeSeed)
        val initialMarks = listOfNotNull(omen?.secretMark)
        val initialExpansion = CharacterExpansionState(
            background = background,
            progressionTier = ProgressionTier.FANI,
            spiritStones = omen?.spiritStonesMod ?: 0L,
            dantian = dantianState,
            worldState = seededWorld,
            rootProfile = effectiveRootProfile,
            meridianProfile = effectiveMeridianProfile,
            specialPhysique = null,
            fateStar = resolvedBundle.fateStar,
            innateTalentIds = cappedInnateIds,
            talentLevels = cappedInnateIds.associate { it.name to 1 },
            birthBackstoryAr = storyAr,
            birthBackstoryEn = storyEn,
            creationRerollsUsed = rerollsUsed,
            creationRerollsRemaining = rerollsRemaining,
            secretMarks = initialMarks,
            birthOmenId = omen?.id,
            bodyTempering = BodyTemperingState(realmOrder = techInsightLvl.coerceIn(0, 12)),
            ascensionSeal = ascensionSealEngine.initializeWorldCalendar(rng)
        ).let { exp ->
            if (soulUpLvl > 0) exp.copy(soul = exp.soul.copy(rank = (exp.soul.rank + soulUpLvl).coerceAtMost(14)))
            else exp
        }

        val bgLog = LifeLogEntry(
            age = 0,
            textEn = "Background: ${background.labelEn} · Root: ${effectiveRootProfile.nameEn} · Meridians: ${effectiveMeridianProfile.stage.labelEn} · Fate Star: ${resolvedBundle.fateStar.nameEn}.",
            textAr = "الخلفية: ${background.labelAr} · الجذر: ${effectiveRootProfile.nameAr} · المسارات: ${effectiveMeridianProfile.stage.labelAr} · النجم: ${resolvedBundle.fateStar.nameAr}.",
            textZh = "出身：${background.labelZh}（${effectiveRootProfile.nameZh}）。",
            isMilestone = true
        )

        val startQiPool = 50 + (qiPoolUpLvl * 10)
        val rawCharacter = Character(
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
                health = baseHealth,
                smarts = baseSmarts,
                looks = looks,
                reputation = baseRep,
                karma = baseKarma,
                wealth = baseWealth,
                charisma = charisma,
                strength = (qi + 35).coerceIn(10, 150),
                luck = (50 + luckLvl * 8).coerceIn(10, 150)
            ).clamped(),
            traits = combinedTraits,
            cultivation = Cultivation(
                qiPool = startQiPool,
                qiCurrent = startQiPool,
                progress = (qiPoolUpLvl * 12).coerceAtMost(95),
                comprehension = 10 + (omen?.comprehensionMod ?: 0) + (soulUpLvl * 6),
                meridians = if (effectiveMeridianProfile.stage == MeridianStage.OPEN) 45 else 20
            ),
            location = location,
            relationships = if (background == CharacterBackground.ORPHAN) emptyList() else listOf(father, mother),
            techniques = listOf(LearnedTechnique("tech_iron_palm", 10)),
            lifeLog = listOf(bgLog, birthLog),
            expansion = initialExpansion
        )
        return storyEngine.initializeBackgroundArcs(rawCharacter)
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
            val exp = it.expiresAt; exp == null || nextAge <= exp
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

        // Phase 2: Aging & Penalty Drift ONLY (stats never rise passively without cultivation, elixirs, or encounters)
        val ageHealthDrift = when {
            nextAge >= 70 -> -4
            nextAge >= 55 -> -2
            else -> 0
        }
        val learnedIds = character.techniques.map { it.techniqueId }.toSet()
        val hasPurityTech = "tech_nine_yang" in learnedIds || "tech_spirit_dew_refining" in learnedIds || "tech_tang_toxin_alchemy" in learnedIds
        val prisonHealthPenalty = if (wasImprisoned) -3 else 0
        val deviationDrain = when (character.cultivation.deviation) {
            QiDeviationSeverity.NONE -> 0
            QiDeviationSeverity.MINOR -> -3
            QiDeviationSeverity.MAJOR -> -6
            QiDeviationSeverity.SEVERE -> -12
        }
        val looksDrift = if (nextAge >= 50) -1 else 0
        val smartsDrift = if (nextAge >= 65) -1 else 0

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
                health = character.stats.health + ageHealthDrift + prisonHealthPenalty + deviationDrain,
                looks = character.stats.looks + looksDrift,
                smarts = character.stats.smarts + smartsDrift,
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

        // Phase 2 prison release: no extra hook here by design — the
        // law tick (Phase 5d via AiCoreEngine) detects the SERVING
        // record whose sentence ran out and clears the sentencing
        // region itself. Mutating wanted state at this point would
        // erase that SERVING marker before the law tick reads it.
        // Prison execution (Phase 8) stays on global bounty.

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
                bodyPurity = (updatedChar.cultivation.bodyPurity + if (hasPurityTech) 1 else 0).coerceAtMost(100),
                deviation = spontaneousDeviation,
                treatmentYearsLeft = finalTreatYears
            )
        )

        // Phase 5b: Merged World & Action Point Annual Refresh
        val (afterWorldTick, worldSummariesAr) = worldSimulationEngine.tickDay(updatedChar, ageRng)
        updatedChar = afterWorldTick
        val worldHeadlines = worldSummariesAr.filterNot { it.startsWith("مرّ اليوم") }.take(1)
        if (worldHeadlines.isNotEmpty()) {
            val headlineLog = LifeLogEntry(
                age = nextAge,
                textEn = afterWorldTick.expansion.worldState.lastDaySummaryEn.firstOrNull() ?: worldHeadlines.first(),
                textAr = worldHeadlines.first(),
                textZh = worldHeadlines.first()
            )
            updatedChar = updatedChar.copy(lifeLog = (listOf(headlineLog) + updatedChar.lifeLog).take(120))
        }

        // Phase 5c: Living World tick (rumors spread/distort, sect politics
        // drift, one curated headline at most).
        updatedChar = livingWorldEngine.tickYear(updatedChar, allSects.map { it.id }, ageRng)

        // Phase 5d: AI core tick (NPC agents -> sect agents -> deed
        // ledger propagation -> director tension). Runs after NPC aging
        // (Phase 4), the world tick (5b, rivals), and the living-world
        // tick (5c) so agents react to this year's aged relationships,
        // rival growth, rumors, and sect standings; runs before the
        // story gate (Phase 6) so a story node surfacing this year can
        // still defer a due AI consequence. Agents tick even in prison
        // or during a story arc — only the AI modal beat defers.
        // Gossip seeds are merged into the outcome gossip in Phase 9.
        val aiTick = AiCoreEngine.tickYear(updatedChar, allSects, ageRng)
        updatedChar = aiTick.character

        // Phase 6: Single Annual Choice Gate (never open both a Story node and EventDialog simultaneously)
        if (!wasImprisoned) {
            updatedChar = storyEngine.maybeSurfaceAgeBackgroundNode(updatedChar, ageRng)
            val (afterTourn, _) = worldSimulationEngine.refreshSeasonalWorldEventsForAge(updatedChar, ageRng)
            updatedChar = afterTourn
            // Phase 2: patrol pressure is regional — the wanted log (and
            // the Phase 9 ambush) gate on heat HERE, so fleeing to a
            // cold region works. Pre-seed saves with no wanted records
            // yet keep the legacy global-bounty gate until the law tick
            // seeds records from it.
            if (nextAge >= 16 && huntedHere(updatedChar)) {
                val watchLog = LifeLogEntry(
                    age = nextAge,
                    textEn = "City patrols posted your wanted bounty (${updatedChar.bounty} silver).",
                    textAr = "نشرت الدوريات الإمبراطورية منشور مطاردتك بمكافأة ${updatedChar.bounty} فضة!",
                    textZh = "官府悬赏 ${updatedChar.bounty} 银两追捕你的行踪。"
                )
                updatedChar = updatedChar.copy(lifeLog = (listOf(watchLog) + updatedChar.lifeLog).take(120))
            }
        }
        // Pending follow-ups more than the grace window past their age
        // window are stale and dropped — but never while prison/story
        // is deferring the queue: deferred entries get their window
        // extended instead (see pruneStalePendingEvents), so a long
        // sentence or story arc cannot starve an earned follow-up.
        // Runs after story surfacing so this year's deferral counts.
        updatedChar = pruneStalePendingEvents(
            updatedChar,
            deferring = wasImprisoned || updatedChar.expansion.activeStoryNodeId != null
        )

        // Silent world-calendar & Ascension Seal tick (never shows pending hint before Mahayana)
        val updatedSealState = ascensionSealEngine.onAgeUpTick(updatedChar, ageRng)
        updatedChar = updatedChar.copy(expansion = updatedChar.expansion.copy(ascensionSeal = updatedSealState))

        // Annual event priority, highest first:
        //   story node (defers everything; handled by the gate below)
        //   > ascension seal > due causal echo > due pending follow-up
        //   > due AI consequence
        //   > obligation / rumor crisis / new chain opening
        //   > director emergent beat
        //   > random pool (director-weighted).
        // Prison likewise defers the whole queue; a due AI consequence
        // is explicitly deferred (dueAge pushed, deferral counted) when
        // prison/story blocks the modal, while agents still ticked in
        // Phase 5d. A pending
        // follow-up is NOT removed here on display — only on resolve
        // (see onEventQueueResolved), so killing the app with the event
        // on screen re-surfaces it next year instead of losing the
        // chain. The same holds for a surfaced AI event: the ViewModel
        // persists it into pendingEvents on display and it is consumed
        // on resolve, where EventEngine feeds the outcome back into
        // agent memory and the deed ledger.
        // Snapshot AI gate stamps: if this year ends in death, the
        // surfaced event is discarded unseen and its fired/director
        // stamps roll back (see the death branch below).
        val aiBeforeGate = updatedChar.expansion.ai
        val modalBlocked = wasImprisoned || updatedChar.expansion.activeStoryNodeId != null
        if (modalBlocked) {
            updatedChar = AiCoreEngine.deferDueConsequences(updatedChar)
        }
        // Under the AI modal age a due consequence simply waits (no
        // deferral burned): surfaceDueConsequence returns null and it
        // fires in the first year the player is old enough.
        val events = if (modalBlocked) {
            emptyList()
        } else {
            val sealEvent = ascensionNarrativeEngine.nextExpansionEvent(updatedChar, ageRng)
            if (sealEvent != null) {
                // Gate starvation counts as a deferral: a due AI
                // consequence queued behind seal/echo/pending beats
                // still ages toward its must-fire cap instead of
                // waiting forever behind higher-priority slots.
                updatedChar = AiCoreEngine.deferDueConsequences(updatedChar)
                listOf(sealEvent)
            } else {
                val (afterEcho, echoEvent) = livingWorldEngine.nextDueEchoEvent(updatedChar)
                updatedChar = afterEcho
                if (echoEvent != null) {
                    updatedChar =
                        AiCoreEngine.deferDueConsequences(updatedChar)
                    listOf(echoEvent)
                }
                else {
                    // Due = its age window has opened. Conditions do not
                    // re-gate a follow-up: it was earned by the choice
                    // that queued it. Expiry first: among due entries
                    // the one whose window closes soonest (smallest
                    // maxAge) surfaces first, so a short-window
                    // follow-up is not starved by a long-window one
                    // queued ahead of it.
                    val pendingEvent = updatedChar.expansion.pendingEvents
                        .filter { nextAge >= it.minAge }
                        .minByOrNull { it.maxAge }
                    if (pendingEvent != null) {
                        updatedChar =
                            AiCoreEngine.deferDueConsequences(updatedChar)
                        updatedChar = livingWorldEngine.markMajorEvent(updatedChar, nextAge)
                        listOf(pendingEvent)
                    } else {
                        val (afterAiDue, aiDueEvent) = AiCoreEngine.surfaceDueConsequence(
                            updatedChar, aiTick.dueConsequences, allSects, ageRng
                        )
                        updatedChar = afterAiDue
                        if (aiDueEvent != null) {
                            updatedChar = livingWorldEngine.markMajorEvent(updatedChar, nextAge)
                            listOf(aiDueEvent)
                        } else {
                            val (afterLiving, livingEvent) =
                                livingWorldEngine.nextSecondaryForcedEvent(updatedChar, ageRng)
                            updatedChar = afterLiving
                            if (livingEvent != null) listOf(livingEvent)
                            else {
                                val (afterEmergent, emergentEvent) =
                                    AiCoreEngine.surfaceEmergent(updatedChar, allSects, ageRng)
                                updatedChar = afterEmergent
                                if (emergentEvent != null) {
                                    updatedChar = livingWorldEngine.markMajorEvent(updatedChar, nextAge)
                                    listOf(emergentEvent)
                                } else {
                                    eventEngine.getEventsForAge(
                                        nextAge, updatedChar, allEvents, ageRng,
                                        weightModifier = AiCoreEngine.weightModifier(updatedChar)
                                    ).take(1)
                                }
                            }
                        }
                    }
                }
            }
        }
        // Director category novelty reflects whatever actually
        // surfaced, whichever gate slot produced it (ai_* events
        // already recorded theirs in AiCoreEngine; this is idempotent).
        if (events.isNotEmpty()) {
            updatedChar = AiCoreEngine.recordCategoryFired(updatedChar, events.first())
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
            // Death discards the queued event unseen: un-fire any AI
            // consequence and un-record the director beat it stamped.
            updatedChar = AiCoreEngine.rollbackGateStamps(aiBeforeGate, updatedChar)
            updatedChar = legacyAndGossipEngine.evaluateAchievements(updatedChar).copy(
                isAlive = false,
                causeOfDeath = cause,
                ribbons = ribbons
            )
            return AdvanceYearOutcome(
                updatedChar, emptyList(),
                AiCoreEngine.mergeGossip(currentGossip, aiTick.gossipSeeds)
            )
        }

        // Phase 9: Post-Age (gossip propagation, achievements, bounty hunter or wild ambush)
        // AI gossip seeds merge newest-first, deduped by id, cap 150.
        val propagatedGossip = AiCoreEngine.mergeGossip(
            legacyAndGossipEngine.propagateGossip(currentGossip, ageRng),
            aiTick.gossipSeeds
        )
        updatedChar = legacyAndGossipEngine.evaluateAchievements(updatedChar)

        val noActiveModalChoice = updatedChar.expansion.activeStoryNodeId == null && events.isEmpty()
        val ambush = when {
            wasImprisoned || !noActiveModalChoice -> null
            // Bounty-hunter pressure scales with local heat: barely
            // posted (heat 13) is a ~20% year, a hunted name
            // (heat 100) is better than even odds.
            huntedHere(updatedChar) && nextAge >= 16 &&
                ageRng.nextBoolean(bountyAmbushChance(updatedChar)) &&
                allEncounters.isNotEmpty() -> {
                allEncounters.find { it.type == "BOUNTY_HUNTER" } ?: allEncounters.last()
            }
            nextAge >= 14 && ageRng.nextBoolean(0.18) && allEncounters.isNotEmpty() -> {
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

    // ------------------------------------------------ pending follow-up queue
    //
    // Contract for the ViewModel (queue consumption lives there):
    //  - In resolveEventChoice, after EventEngine.resolveChoice returns,
    //    call onEventQueueResolved(resolvedChar, event.id,
    //    result.followUpEventId?.let { contentRepo.getEventById(it) })
    //    and persist the returned character in the same save. That both
    //    removes the resolved event from the persisted queue (removal on
    //    resolve, never on display) and enqueues its follow-up.
    //  - advanceYear surfaces a due queued event in queuedEvents; the
    //    ViewModel displays it like any other annual event and must not
    //    drop it from expansion.pendingEvents when displaying.
    //  - enqueuePendingFollowUp / consumePendingEvent are the two halves,
    //    exposed for callers that resolve outside the annual queue.

    /** Queues [event] as a pending follow-up; duplicate ids are ignored. */
    fun enqueuePendingFollowUp(character: Character, event: GameEvent): Character {
        val pending = character.expansion.pendingEvents
        if (pending.any { it.id == event.id }) return character
        val merged = pending + event
        if (merged.size <= MAX_PENDING_EVENTS) {
            return character.copy(
                expansion = character.expansion.copy(pendingEvents = merged)
            )
        }
        // Cap eviction drops the oldest non-consequence follow-up and
        // logs it; a must-fired AI consequence (":cons_" id) is never
        // evicted — if the queue is all consequences it exceeds the cap.
        val evictable = merged.firstOrNull { ":cons_" !in it.id }
        if (evictable == null) {
            logger.warning(
                "Pending queue over cap with must-fired consequences; " +
                    "keeping all " + merged.size + " entries"
            )
            return character.copy(
                expansion = character.expansion.copy(pendingEvents = merged)
            )
        }
        logger.warning(
            "Pending follow-up queue full; dropping oldest " +
                evictable.id + " to queue " + event.id
        )
        return character.copy(
            expansion = character.expansion.copy(
                pendingEvents = merged.filterNot { it.id == evictable.id }
            )
        )
    }

    /** Removes the first queued event with [eventId], if present. */
    fun consumePendingEvent(character: Character, eventId: String): Character {
        val pending = character.expansion.pendingEvents
        val index = pending.indexOfFirst { it.id == eventId }
        if (index < 0) return character
        return character.copy(
            expansion = character.expansion.copy(
                pendingEvents = pending.filterIndexed { i, _ -> i != index }
            )
        )
    }

    /**
     * One-call resolve bookkeeping: consume [resolvedEventId] from the
     * queue and enqueue [followUpEvent] (null when the resolved choice
     * queued no follow-up, or its id is unknown to the content packs).
     */
    fun onEventQueueResolved(
        character: Character,
        resolvedEventId: String,
        followUpEvent: GameEvent?
    ): Character {
        val consumed = consumePendingEvent(character, resolvedEventId)
        return if (followUpEvent != null) {
            enqueuePendingFollowUp(consumed, followUpEvent)
        } else consumed
    }

    /**
     * Drops queued follow-ups more than [PENDING_STALE_GRACE_YEARS] years
     * past their age window. Called by advanceYear; also safe on load.
     *
     * While [deferring] (prison or an active story node is holding the
     * whole queue back) nothing is dropped: an entry that would go
     * stale has its window extended to the current age instead, so it
     * still gets its grace years once the deferral ends.
     */
    fun pruneStalePendingEvents(
        character: Character,
        deferring: Boolean =
            character.prisonYearsLeft > 0 || character.expansion.activeStoryNodeId != null
    ): Character {
        val pending = character.expansion.pendingEvents
        if (deferring) {
            val extended = pending.map { event ->
                if (character.currentAge > event.maxAge + PENDING_STALE_GRACE_YEARS) {
                    event.copy(maxAge = maxOf(character.currentAge, event.minAge))
                } else {
                    event
                }
            }
            if (extended == pending) return character
            return character.copy(
                expansion = character.expansion.copy(pendingEvents = extended)
            )
        }
        val kept = pending.filter {
            character.currentAge <= it.maxAge + PENDING_STALE_GRACE_YEARS
        }
        if (kept.size == pending.size) return character
        pending.filterNot { it in kept }.forEach { dropped ->
            logger.warning(
                "Dropping stale pending follow-up " + dropped.id +
                    " at age " + character.currentAge +
                    " (window " + dropped.minAge + ".." + dropped.maxAge + ")"
            )
        }
        return character.copy(
            expansion = character.expansion.copy(pendingEvents = kept)
        )
    }

    fun requiredApForActivity(activity: ActivityInfo): ActionPointType = when (activity.category.uppercase()) {
        "COMBAT", "ADVENTURE", "CRIME" -> ActionPointType.RED
        "SOCIAL" -> ActionPointType.BLUE
        else -> ActionPointType.GREEN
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
        val isPureQiActivity = activity.id in listOf("act_meditate", "act_dual_cultivation")
        val hasRoot = birthDestinyEngine.hasSpiritualRoot(character)
        if (isPureQiActivity && !hasRoot) {
            return ActivityOutcome(
                character,
                "Cannot circulate spiritual Qi without a Spiritual Root; Jianghu martial & physical training remains open.",
                "لا يمكن ممارسة تأمل التشي أو الزراعة المزدوجة دون جذر روحي؛ تبقى التدريبات الجسدية وفنون الجيانغهو متاحة.",
                "无灵根无法感应并修炼灵气，请专修外功武道。"
            )
        }
        if (isPureQiActivity && character.expansion.meridianProfile.stage == MeridianStage.CLOSED) {
            return ActivityOutcome(
                character,
                "Meridians are Closed (Stage 1); open your meridians before cultivating Qi.",
                "خطوط طولك ما زالت مغلقة (المرحلة ١)؛ افتح مساراتك أولاً لتدوير التشي.",
                "经脉闭塞，请先打通经脉再行打坐引气。"
            )
        }
        val apType = requiredApForActivity(activity)
        val afterApSpend = actionPointEngine.spend(character, apType, 1)
            ?: return ActivityOutcome(
                character,
                "No ${apType.labelEn} remaining. Advance a year to refresh Action Points.",
                "لا توجد ${apType.labelAr} متبقية حالياً. تقدّم سنة في العمر لتجديد النقاط.",
                "当前${apType.labelZh}已耗尽，请推进一年以刷新行动点。"
            )
        val cd = afterApSpend.activityCooldowns[activity.id] ?: 0
        if (cd > 0) {
            return ActivityOutcome(character, "On cooldown for $cd year(s).", "قيد التهدئة لمدة $cd سنة.", "冷却中，还需 $cd 年。")
        }
        if (afterApSpend.stats.wealth < activity.wealthCost) {
            return ActivityOutcome(character, "Not enough silver.", "لا تملك فضة كافية.", "银两不足。")
        }
        if (afterApSpend.cultivation.qiCurrent < activity.qiCost) {
            return ActivityOutcome(character, "Not enough Qi.", "طاقة التشي غير كافية.", "真气不足。")
        }
        if (activity.debtPayAmount > 0L) {
            if (afterApSpend.debt <= 0L) {
                return ActivityOutcome(character, "You have no outstanding debt.", "لا توجد عليك أي ديون حالياً.", "当前并无债务。")
            }
            if (afterApSpend.stats.wealth <= 0L) {
                return ActivityOutcome(character, "Not enough silver to repay debt.", "لا تملك فضة لسداد الدين.", "银两不足，无法还债。")
            }
        }

        val talentMods = birthDestinyEngine.talentModifiers(afterApSpend)
        val lazyMod = if (Trait.LAZY in afterApSpend.traits && activity.category == "CULTIVATION") 0.7 else 1.0
        val ambitiousMod = if (Trait.AMBITIOUS in afterApSpend.traits && activity.category == "CULTIVATION") 1.25 else 1.0
        val injuryPenalty = afterApSpend.expansion.injuries.sumOf { it.trainingEfficiencyPenalty }.coerceAtMost(45)
        val injuryMod = (100 - injuryPenalty) / 100.0
        val rootQualityMod = if (hasRoot) birthDestinyEngine.effectiveRootProfile(afterApSpend).quality.captureRateMod else 0.0
        val progGain = if (hasRoot) {
            ((activity.cultivationProgressDelta * lazyMod * ambitiousMod * injuryMod * rootQualityMod.coerceAtLeast(0.70)) * (1.0 + talentMods.cultivationSpeedMod)).toInt()
        } else {
            0
        }
        val extraCompFromTalent = if (InnateTalentId.FAST_COMPREHENSION in afterApSpend.expansion.innateTalentIds && activity.comprehensionDelta > 0) 2 else 0
        val extraHerbHealth = if (activity.healthDelta > 0) talentMods.healthTrainingBonus else 0
        val extraSmartsTalent = if (activity.smartsDelta > 0) talentMods.smartsTrainingBonus else 0
        val extraRootlessBody = if (!hasRoot && activity.category == "CULTIVATION") 2 else 0
        @Suppress("NAME_SHADOWING")
        val character = afterApSpend

        val debtPaid = if (activity.debtPayAmount > 0L) {
            minOf(character.debt, character.stats.wealth, activity.debtPayAmount)
        } else 0L

        // Phase 2: silk & herb trade pays by the local market —
        // average price index capped at 1150 permille, market tax
        // subtracted, unsafe roads / market shock scale it down
        // (MarketEngine.tradeActivityWealthDelta; unseeded market
        // reads base, so old saves trade exactly as before).
        val scaledWealthDelta = if (activity.id == "act_trade") {
            MarketEngine.tradeActivityWealthDelta(
                character, activity.wealthDelta
            )
        } else {
            activity.wealthDelta
        }

        val newStats = character.stats.copy(
            qi = character.stats.qi + if (hasRoot) activity.qiDelta else (activity.qiDelta / 2),
            health = character.stats.health + activity.healthDelta + extraHerbHealth + extraRootlessBody,
            smarts = character.stats.smarts + activity.smartsDelta + extraSmartsTalent,
            looks = character.stats.looks + activity.looksDelta,
            reputation = character.stats.reputation + activity.reputationDelta,
            karma = character.stats.karma + activity.karmaDelta,
            wealth = character.stats.wealth - activity.wealthCost - debtPaid + scaledWealthDelta,
            charisma = character.stats.charisma + activity.charismaDelta
        ).clamped()

        val newCult = character.cultivation.copy(
            qiCurrent = (character.cultivation.qiCurrent - activity.qiCost + if (hasRoot) activity.qiDelta.coerceAtLeast(0) else 0).coerceIn(0, character.cultivation.qiPool),
            qiPool = character.cultivation.qiPool + (if (hasRoot) activity.qiDelta.coerceAtLeast(0) / 2 else 0),
            comprehension = (character.cultivation.comprehension + activity.comprehensionDelta + extraCompFromTalent).coerceIn(0, 100),
            progress = (character.cultivation.progress + progGain).coerceIn(0, 120),
            deviation = if (activity.clearsDeviation) QiDeviationSeverity.NONE else character.cultivation.deviation,
            treatmentYearsLeft = if (activity.clearsDeviation) 0 else character.cultivation.treatmentYearsLeft
        )

        val updatedInventory = character.inventory.toMutableList()
        if (activity.rewardItem == "pill_qi") {
            val idx = updatedInventory.indexOfFirst { it.id == "pill_qi" }
            if (idx >= 0) updatedInventory[idx] = updatedInventory[idx].copy(quantity = updatedInventory[idx].quantity + 1)
            else updatedInventory.add(InventoryItem("pill_qi", "Qi Condensation Pill", "حبة تكثيف التشي", "聚气丹", "pill", 1, 120))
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

        // Social friend / romance creation if applicable
        val updatedRels = character.relationships.toMutableList()
        if (activity.id == "act_make_friend" || activity.id == "act_romance") {
            val type = if (activity.id == "act_romance") RelationshipType.LOVER else RelationshipType.FRIEND
            val names = listOf("Qiao Feng", "Huang Rong", "Linghu Chong", "Ren Yingying", "Zhang Wuji", "Zhao Min")
            updatedRels.add(
                NpcRelationship(
                    npcId = "npc_${rng.nextInt(1000..999999)}",
                    name = names[rng.nextInt(0 until names.size)],
                    gender = if (rng.nextBoolean(0.5)) Gender.FEMALE else Gender.MALE,
                    age = (character.currentAge + rng.nextInt(-3..4)).coerceAtLeast(12),
                    type = type,
                    meter = if (type == RelationshipType.LOVER) 45 else 35,
                    courtshipProgress = if (type == RelationshipType.LOVER) 40 else 0,
                    lastInteractionAge = character.currentAge
                )
            )
        }

        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Performed ${activity.nameEn}.",
            textAr = "نفّذت نشاط: ${activity.nameAr}.",
            textZh = "进行了「${activity.nameZh}」。"
        )

        val diedInActivity = newStats.health <= 0
        val updatedChar = legacyAndGossipEngine.evaluateAchievements(
            character.copy(
                isAlive = !diedInActivity,
                causeOfDeath = if (diedInActivity) "Perished from extreme strain during ${activity.nameEn}" else character.causeOfDeath,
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

        // Notable activities also enter the AI deed ledger beside the
        // gossip roll, so witnesses remember them (severity-capped in
        // AiCoreEngine so repeatable activities cannot queue delayed
        // consequences). A fatal activity records nothing.
        val finalChar = if (diedInActivity) {
            updatedChar
        } else {
            AiCoreEngine.recordActivityDeed(updatedChar, activity, rng)
        }

        return ActivityOutcome(
            character = finalChar,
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
        val (updated, ok, _) = travelToRegionWithResult(character, region, cityIndex)
        return updated to ok
    }

    fun travelToRegionWithResult(
        character: Character,
        region: RegionInfo,
        cityIndex: Int = 0
    ): Triple<Character, Boolean, String> {
        if (character.prisonYearsLeft > 0) {
            return Triple(character, false, "لا يمكنك السفر أثناء السجن.")
        }
        // Canonical on both sides: a legacy region id (MOUNTAINS etc.)
        // is the same place as its canonical region, not a cross-region
        // trip, and the stored location always carries the canonical id.
        val targetRegionId = runCatching { RegionId.valueOf(region.id) }
            .getOrDefault(RegionId.CENTRAL_PLAINS).canonical()
        val isCrossRegion = targetRegionId != character.location.region.canonical()
        if (isCrossRegion && !character.cultivation.realm.allowsInterRegionTravel) {
            return Triple(
                character,
                false,
                "السفر بين الأقاليم والقارات يُفتح بعد بلوغ مرتبة الروح الوليدة (الرتبة ٤)!"
            )
        }
        if (isCrossRegion && character.cultivation.realm.order < region.requiredRealmOrder) {
            return Triple(
                character,
                false,
                "دخول «${region.nameAr}» يتطلب بلوغ رتبة الزراعة ${region.requiredRealmOrder}+."
            )
        }
        if (character.stats.wealth < region.travelCost) {
            return Triple(
                character,
                false,
                "تحتاج ${region.travelCost} فضة لتكاليف السفر."
            )
        }
        val city = region.locations.getOrElse(cityIndex) { region.locations.first() }
        val newLocation = Location(
            region = targetRegionId,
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
        // Phase 2: riding into a region where the hunt is hot (>= 80)
        // warns the player and stirs the investigation there — arrival
        // is noticed. Cross-region only, so local moves cannot farm it.
        val targetHeat = if (isCrossRegion) {
            LawAndWantedEngine.heatIn(character, targetRegionId.name)
        } else {
            0
        }
        val hotArrival = targetHeat >= HEAT_HOT_ARRIVAL_MIN
        val warningLog = if (hotArrival) {
            LifeLogEntry(
                age = character.currentAge + region.travelYears,
                textEn = "Wanted posters with your face line the gates of ${region.nameEn} — the hunt here is hot (heat $targetHeat).",
                textAr = "ملصقات مطاردة تحمل وجهك تملأ بوابات ${region.nameAr} — المطاردة هنا مشتعلة (حرارة $targetHeat).",
                textZh = "${region.nameZh}城门贴满你的通缉画像——此地追捕正紧（热度 $targetHeat）。",
                isMilestone = true
            )
        } else {
            null
        }
        val aiAfterArrival = if (hotArrival) {
            character.expansion.ai.copy(
                wanted = character.expansion.ai.wanted.map { record ->
                    if (record.regionId == targetRegionId.name) {
                        record.copy(
                            investigation = (record.investigation + HEAT_ARRIVAL_INVESTIGATION_BUMP)
                                .coerceAtMost(AiTuning.STAT_MAX)
                        )
                    } else {
                        record
                    }
                }
            )
        } else {
            character.expansion.ai
        }
        val updated = character.copy(
            currentAge = character.currentAge + region.travelYears,
            stats = character.stats.copy(wealth = character.stats.wealth - region.travelCost).clamped(),
            location = newLocation,
            expansion = character.expansion.copy(ai = aiAfterArrival),
            lifeLog = (listOfNotNull(warningLog, log) + character.lifeLog).take(120)
        )
        return Triple(updated, true, "وصلت إلى ${city.nameAr} في ${region.nameAr}.")
    }

    fun joinSect(
        character: Character,
        sect: SectInfo,
        allTechniques: List<TechniqueInfo>
    ): Pair<Character, Boolean> {
        if (character.currentAge < sect.minAge || character.stats.reputation < sect.minReputation) {
            return character to false
        }
        if (character.bounty >= 200L && sect.isRighteousSect()) {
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

    fun techniqueSilverCost(tech: TechniqueInfo, character: Character? = null): Long {
        if (tech.style.startsWith("sect_")) return 0L
        val base = (80L + tech.minQi * 4L).coerceIn(80L, 260L)
        val discount = if (character != null && character.expansion.factionReputation.merchantsFamilies >= 20) 20L else 0L
        return (base - discount).coerceAtLeast(60L)
    }

    fun techniqueLearnBlocker(character: Character, tech: TechniqueInfo): String? {
        if (character.techniques.any { it.techniqueId == tech.id }) return "ALREADY_LEARNED"
        if (tech.style.startsWith("sect_")) {
            if (character.sectId != tech.style) return "SECT_LOCKED"
            if (tech.minQi >= 35 && character.sectRankIndex < 1) return "SECT_RANK_LOCKED"
        }
        if (character.stats.qi < tech.minQi || character.stats.smarts < tech.minSmarts) return "STATS"

        val isRootGatedCategory = tech.category in listOf("INTERNAL", "SECRET_ART", "ALCHEMY")
        val hasRoot = birthDestinyEngine.hasSpiritualRoot(character)
        val meridianStage = character.expansion.meridianProfile.stage
        if (isRootGatedCategory) {
            if (!hasRoot) return "NO_ROOT"
            if (meridianStage == MeridianStage.CLOSED) return "MERIDIAN_CLOSED"
            if (tech.minQi >= 35 && meridianStage.order < MeridianStage.HARMONIOUS.order) {
                return "MERIDIAN_HARMONIOUS"
            }
        }
        val cost = techniqueSilverCost(tech, character)
        if (character.stats.wealth < cost) return "SILVER"
        return null
    }

    fun learnTechnique(character: Character, tech: TechniqueInfo): Pair<Character, Boolean> {
        if (techniqueLearnBlocker(character, tech) != null) return character to false
        val hasRoot = birthDestinyEngine.hasSpiritualRoot(character)
        val cost = techniqueSilverCost(tech, character)

        val techElements = birthDestinyEngine.elementsForTechnique(tech)
        val hasBalanceArt = character.techniques.any { it.techniqueId.contains("tai_chi") || it.techniqueId.contains("wudang_internal") }
        val matrixCompat = if (techElements.isNotEmpty() && hasRoot) {
            dantianAndSoulEngine.evaluateElementMatrixCompatibility(character, techElements, hasBalanceArt)
        } else ElementRelation.NEUTRAL

        val compatLabelAr = matrixCompat.labelAr
        val compatLabelEn = matrixCompat.labelEn
        val isDemonic = tech.category == "SECRET_ART" ||
            tech.style == "sect_crimson_lotus" ||
            tech.id.contains("shadow") ||
            tech.id.contains("blood") ||
            tech.id.contains("demon")

        val bodyHealthGain = when {
            tech.id == "tech_yijin_jing" || tech.id == "tech_bone_forging_sutra" -> 6
            tech.category == "BODY" -> 3
            else -> 0
        }
        val purityGain = if (tech.id == "tech_nine_yang" || tech.id == "tech_tang_toxin_alchemy") 5 else if (tech.category == "ALCHEMY") 2 else 0
        val qiPoolGain = if (tech.category == "INTERNAL") 6 else 0
        val compGain = if (tech.category == "ALCHEMY") 3 else 0

        var updated = character.copy(
            stats = character.stats.copy(
                wealth = character.stats.wealth - cost,
                health = character.stats.health + bodyHealthGain
            ).clamped(),
            cultivation = character.cultivation.copy(
                qiPool = character.cultivation.qiPool + qiPoolGain,
                qiCurrent = (character.cultivation.qiCurrent + qiPoolGain).coerceAtMost(character.cultivation.qiPool + qiPoolGain),
                bodyPurity = (character.cultivation.bodyPurity + purityGain).coerceAtMost(100),
                comprehension = (character.cultivation.comprehension + compGain).coerceAtMost(100)
            ),
            techniques = character.techniques + LearnedTechnique(tech.id, 15)
        )
        if (matrixCompat == ElementRelation.CONFLICT_MODERATE || matrixCompat == ElementRelation.CONFLICT_SEVERE) {
            val d = updated.expansion.dantian
            val penaltyReason = "تعارض عنصري مع تقنية ${tech.nameAr} (${matrixCompat.labelAr})"
            updated = updated.copy(
                expansion = updated.expansion.copy(
                    dantian = d.copy(
                        stability = (d.stability - matrixCompat.instabilityRisk).coerceAtLeast(10),
                        impurities = (d.impurities + (matrixCompat.instabilityRisk / 2)).coerceAtMost(100),
                        instabilityReasons = (d.instabilityReasons + penaltyReason).distinct().takeLast(5)
                    )
                )
            )
        }
        val logTextAr = buildString {
            append("لقد تعلمت تقنية: ${tech.nameAr} ($compatLabelAr).")
            if (isDemonic) {
                append(" شعرت بأن شيئًا ما يتغير في أعماق قلبك، لكنك لا تعرف ما هو.")
            }
        }
        val logTextEn = buildString {
            append("You learned technique: ${tech.nameEn} ($compatLabelEn).")
            if (isDemonic) {
                append(" You felt something subtle shift deep within your heart, though you cannot name what it is.")
            }
        }
        val log = LifeLogEntry(
            age = updated.currentAge,
            textEn = logTextEn,
            textAr = logTextAr,
            textZh = "习得功法：${tech.nameZh}。",
            isMilestone = true
        )
        if (isDemonic) {
            updated = updated.copy(
                expansion = updated.expansion.copy(
                    dantian = updated.expansion.dantian.copy(
                        contamination = (updated.expansion.dantian.contamination + 5).coerceAtMost(100)
                    )
                )
            )
        }
        return updated.copy(lifeLog = (listOf(log) + updated.lifeLog).take(120)) to true
    }

    fun calculateTotalPower(
        character: Character,
        allTechniques: List<TechniqueInfo> = emptyList(),
        allManuals: List<CultivationManualInfo> = CultivationManualCatalog.all
    ): Int {
        val c = character.cultivation
        val stageScore = when (c.stage) {
            com.example.data.model.Stage.EARLY -> 15
            com.example.data.model.Stage.MIDDLE -> 40
            com.example.data.model.Stage.LATE -> 70
            com.example.data.model.Stage.PEAK -> 105
        }
        val realmScore = c.realm.order * 140 + stageScore + (c.rank * 12)
        val statsScore = (character.stats.qi * 2) + character.stats.health + (character.stats.smarts / 2)

        val bt = character.expansion.bodyTempering
        val bodyScore = BodyTemperingRealm.fromOrder(bt.realmOrder).powerPerRealm
        val gatesScore = bt.openedGates.sumOf { idx ->
            BodyGateCatalog.gates.find { it.index == idx }?.powerBonus ?: 0
        }

        val techMap = allTechniques.associateBy { it.id }
        val techniquesScore = character.techniques.sumOf { lt ->
            val info = techMap[lt.techniqueId]
            val basePwr = info?.power ?: 24
            val mult = info?.rarity?.powerMultiplier ?: 1.0
            val profScale = 0.65 + (lt.proficiency / 140.0)
            (basePwr * mult * profScale).toInt()
        }

        val manualMap = allManuals.associateBy { it.id }
        val manualsScore = character.expansion.learnedManuals.sumOf { id ->
            val base = manualMap[id]?.powerContribution ?: CultivationManualCatalog.byId(id)?.powerContribution ?: 15
            if (id == character.expansion.activeCultivationManualId) (base * 1.5).toInt() else base
        }

        val soulScore = character.expansion.soul.rank * 28
        val equipScore = ((character.equipment.effectiveWeaponModifier() - 1.0) * 180).toInt() +
            ((character.equipment.effectiveArmorModifier() - 1.0) * 160).toInt() +
            (if (character.equipment.weaponElement != null) 35 else 0)
        val physSpec = character.expansion.specialPhysique?.physiqueId?.let { BirthAndPhysiqueCatalog.physiquesById[it] }
        val physiqueScore = physSpec?.let {
            ((it.combatResilienceBonus + it.swordAffinityBonus) * 220).toInt() + 40
        } ?: 0
        val talentMods = birthDestinyEngine.talentModifiers(character)
        val talentMult = (1.0 + talentMods.combatPowerMod).coerceIn(0.85, 1.85)

        return ((realmScore + statsScore + bodyScore + gatesScore + techniquesScore + manualsScore + soulScore + equipScore + physiqueScore) * talentMult).toInt()
    }

    fun resolveAscensionEventIfApplicable(
        event: GameEvent,
        choice: EventChoice,
        character: Character,
        isSuccess: Boolean,
        rng: SeededRNG
    ): Character {
        val choiceIndex = event.choices.indexOf(choice).coerceAtLeast(0)
        return ascensionNarrativeEngine.onNodeResolved(character, event.id, choiceIndex, isSuccess, rng)
    }

    /**
     * Phase 2 regional hunt gate for the wanted log + bounty ambush:
     * heat in the CURRENT region at/above [HEAT_HUNT_MIN] (fleeing to a
     * cold region works). When no wanted records exist yet (pre-seed
     * save), falls back to the legacy global bounty >= 150 so patrols
     * do not vanish before the law tick seeds records. Prison
     * execution deliberately does NOT use this — it stays global.
     */
    /**
     * Yearly bounty-hunter ambush chance from local heat:
     * 0.15 + heat x 0.004, clamped 0.15..0.55. Pre-seed saves read
     * heat off the legacy bounty (silver / 12).
     */
    private fun bountyAmbushChance(character: Character): Double {
        val heat = if (character.expansion.ai.wanted.isEmpty()) {
            (character.bounty / LawAndWantedEngine.BOUNTY_PER_HEAT)
                .toInt().coerceIn(0, AiTuning.STAT_MAX)
        } else {
            LawAndWantedEngine.heatIn(
                character, character.location.region.canonical().name
            )
        }
        return (0.15 + heat * 0.004).coerceIn(0.15, 0.55)
    }

    private fun huntedHere(character: Character): Boolean {
        if (character.expansion.ai.wanted.isEmpty()) {
            return character.bounty >= 150L
        }
        return LawAndWantedEngine.heatIn(
            character, character.location.region.canonical().name
        ) >= HEAT_HUNT_MIN
    }

    companion object {
        /** Phase 2: local heat at/above which patrols post + ambush. */
        const val HEAT_HUNT_MIN = 13
        /** Phase 2: arrival heat at/above which travel warns + stirs. */
        const val HEAT_HOT_ARRIVAL_MIN = 80
        /** Phase 2: investigation gained by a hot-region arrival. */
        const val HEAT_ARRIVAL_INVESTIGATION_BUMP = 10

        // Engine is pure JVM (no android.util.Log); JUL works on both.
        private val logger: java.util.logging.Logger =
            java.util.logging.Logger.getLogger(GameEngine::class.java.name)

        /** Cap on persisted pending follow-ups; oldest drop first. */
        const val MAX_PENDING_EVENTS = 8
        /** Years past its age window a queued follow-up may still fire. */
        const val PENDING_STALE_GRACE_YEARS = 3
    }
}
