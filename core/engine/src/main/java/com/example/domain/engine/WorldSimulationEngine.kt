package com.example.domain.engine

import com.example.data.model.ActionPointType
import com.example.data.model.ActiveTournament
import com.example.data.model.AppLanguage
import com.example.data.model.AuctionCategory
import com.example.data.model.AuctionLot
import com.example.data.model.AutonomousRival
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BlackMarketOffer
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatSession
import com.example.data.model.CultivationZoneId
import com.example.data.model.CultivationZoneProgress
import com.example.data.model.DiscipleInfo
import com.example.data.model.DynamicSectState
import com.example.data.model.EarnedTitle
import com.example.data.model.EquipmentCatalog
import com.example.data.model.EquipmentQuality
import com.example.data.model.EquipmentSlot
import com.example.data.model.InventoryItem
import com.example.data.model.LifeLogEntry
import com.example.data.model.LongTermInjury
import com.example.data.model.RootElement
import com.example.data.model.SecretRealmState
import com.example.data.model.TimedOpportunity
import com.example.data.model.TournamentType
import com.example.data.model.UnderworldContract
import com.example.data.model.WorldMemoryRecord
import com.example.data.model.WorldSimulationState

enum class RivalActionType {
    PROBE,
    BEFRIEND,
    SABOTAGE
}

data class ZoneExploreResult(
    val character: Character,
    val messageAr: String,
    val messageEn: String,
    val droppedResourceId: String? = null,
    val encounterId: String? = null
)

class WorldSimulationEngine(
    private val actionPointEngine: ActionPointEngine = ActionPointEngine(),
    private val dantianAndSoulEngine: DantianAndSoulEngine = DantianAndSoulEngine(),
    private val birthDestinyEngine: BirthDestinyEngine = BirthDestinyEngine()
) {

    fun createInitialWorldState(seed: Long = 1042L): WorldSimulationState {
        val rng = SeededRNG(seed xor 0x5A17C0DEL)
        val rivalNamesPool = listOf(
            "سو يان", "لين شياو", "هان مو", "تشاو يو", "باي تشي",
            "فانغ لي", "شين ووجي", "يي تشينغ", "مو يانغ", "شو فينغ",
            "تشين بو", "وانغ لين", "تانغ سان", "شياو يان", "لونغ هاو",
            "تشو فان", "لي تشينغشان", "ناروكو باي", "غو تشانغ", "يانغ كاي",
            "لويانغ تشين", "تشي يوان", "هوا ووجوي", "مينغ يي"
        )
        val backgrounds = listOf(
            "موهوب متسرع من سهول الشمال" to "Talented & Rash Northern Youth",
            "انتهازي صبور من قافلة الصحراء" to "Patient Desert Caravan Opportunist",
            "تلميذ منضبط من طائفة صالحة" to "Disciplined Righteous Disciple",
            "ناسك صامت من البحر الشرقي" to "Silent Eastern Sea Hermit",
            "وريث عشيرة ساقطة في القارة الوسطى" to "Fallen Central Clan Heir",
            "صياد وحوش من الحدود الجنوبية" to "Southern Border Beast Hunter"
        )
        val archetypes = listOf("TALENTED_RASH", "PATIENT_OPPORTUNIST", "RIGHTEOUS_DISCIPLINED")
        val pickedNames = rivalNamesPool.shuffled(java.util.Random(seed)).take(3)
        val generatedRivals = pickedNames.mapIndexed { idx, rName ->
            val bg = backgrounds[rng.nextInt(0 until backgrounds.size)]
            val arch = archetypes[idx % archetypes.size]
            AutonomousRival(
                id = "rival_${seed}_${idx}",
                name = rName,
                age = rng.nextInt(15..22),
                backgroundLabelAr = bg.first,
                backgroundLabelEn = bg.second,
                archetype = arch,
                realmOrder = if (idx == 2) 2 else 1,
                talent = rng.nextInt(55..88),
                silver = rng.nextInt(120..260).toLong(),
                goalAr = "السعي وراء المخطوطات والاختراق قبل أقرانه",
                goalEn = "Pursue manuals and breakthroughs ahead of peers",
                weaknessAr = if (arch == "TALENTED_RASH") "ينفد صبره في النزالات الطويلة" else "يتجنب المواجهات غير المضمونة",
                weaknessEn = if (arch == "TALENTED_RASH") "Loses patience in long fights" else "Avoids uncalculated duels",
                powerScore = rng.nextInt(32..55),
                recentActions = listOf("يتدرّب بصمت في أطراف الإقليم.")
            )
        }
        return WorldSimulationState(
            rivals = generatedRivals,
            opportunities = listOf(
                TimedOpportunity(
                    id = "opp_landslide_cave",
                    titleEn = "Landslide-Exposed Cavern",
                    titleAr = "كهف الانهيار الصخري",
                    descriptionEn = "Travelers report a stone opening revealed by a mountain slide. Closes or gets looted in 3 days.",
                    descriptionAr = "انهيار صخري كشف فتحة كهف قديم في أطراف غابة التشي؛ ستضيع خلال 3 أيام.",
                    zoneId = CultivationZoneId.CHI_FOREST,
                    remainingDays = 3,
                    requiredAp = ActionPointType.RED,
                    rewardSummaryAr = "+1 حجر روحي، +15% تقدم غابة التشي، واستبصار مبكر.",
                    rewardSummaryEn = "+1 Spirit Stone, +15% Chi Forest progress, early insight."
                ),
                TimedOpportunity(
                    id = "opp_traveling_alchemist",
                    titleEn = "Passing Pill Merchant",
                    titleAr = "التاجر العابر للأعشاب النقية",
                    descriptionEn = "A passing alchemist leaves town in 2 days and exchanges clarity herbs for social goodwill.",
                    descriptionAr = "كيميائي عابر يغادر البلدة خلال يومين ويمنح نصائح تنقية لمن يحاوره.",
                    zoneId = CultivationZoneId.CHI_FOREST,
                    remainingDays = 2,
                    requiredAp = ActionPointType.BLUE,
                    rewardSummaryAr = "+6% نقاء الدانتيان و-5 شوائب.",
                    rewardSummaryEn = "+6% Dantian purity & -5 impurities."
                )
            ),
            secretRealms = listOf(
                SecretRealmState(
                    id = "realm_mist_pavilion",
                    nameEn = "Sunken Mist Pavilion",
                    nameAr = "جناح الضباب الغارق",
                    descriptionEn = "An ancient pocket ruin opening for 4 days near Ghost Valley.",
                    descriptionAr = "أطلال قديمة تظهر لـ 4 أيام فقط قرب وادي الأشباح قبل انغلاقها لسنوات.",
                    isOpen = true,
                    openDaysRemaining = 4,
                    dangerLevel = 2,
                    maxParticipants = 5,
                    legacyHintAr = "يحتوي بقايا تقنيات قديمة وأحجاراً روحية محدودة.",
                    legacyHintEn = "Holds remnants of ancient scripts and limited spirit stones.",
                    rivalContenders = listOf("سو يان", "لين شياو")
                )
            ),
            dynamicSects = listOf(
                DynamicSectState("sect_azure_cloud", 140, 620, 75, 72),
                DynamicSectState("sect_iron_fist", 110, 480, 58, 68),
                DynamicSectState("sect_emerald_valley", 95, 560, 64, 70),
                DynamicSectState(
                    "sect_crimson_lotus", 130, 510, 66, 55,
                    activeCrisisAr = "خلاف خفي بين شيخين على قيادة الجناح الداخلي.",
                    activeCrisisEn = "Secret leadership clash between two inner elders.",
                    crisisDaysLeft = 4
                ),
                DynamicSectState("sect_thousand_bamboo", 80, 440, 52, 78)
            ),
            activeTournaments = listOf(
                ActiveTournament(
                    id = "tourn_youth_initial",
                    type = TournamentType.YOUTH_ARENA,
                    regionNameAr = "الساحة المركزية",
                    regionNameEn = "Central Plaza",
                    remainingDays = 5,
                    minRealmOrder = 1,
                    rivalContenderIds = listOf("rival_lin_xiao", "rival_su_yan")
                ),
                ActiveTournament(
                    id = "tourn_sect_initial",
                    type = TournamentType.SECT_ASSEMBLY,
                    regionNameAr = "قمة الطوائف",
                    regionNameEn = "Sect Summit",
                    remainingDays = 6,
                    minRealmOrder = 2,
                    rivalContenderIds = listOf("rival_han_mo", "rival_lin_xiao")
                )
            ),
            blackMarketOffers = generateRotatingBlackMarket(seedDay = 1),
            underworldContracts = generateRotatingContracts(seedDay = 1),
            auctionLots = generateRotatingAuctionLots(seedDay = 1),
            lastAuctionRefreshDay = 1
        )
    }

    private fun generateRotatingAuctionLots(seedDay: Int): List<AuctionLot> {
        val weaponPool = listOf(
            Triple("Ember-Forged Saber", "سيف الجمر المصقول", RootElement.FIRE),
            Triple("Cold-Spring Spirit Blade", "نصل النبع البارد", RootElement.WATER),
            Triple("Azure-Timber Jian", "سيف الأخشاب الزمردية", RootElement.WOOD),
            Triple("Thunder-Vein Spear", "رمح عروق الرعد", RootElement.LIGHTNING)
        )
        val herbPool = listOf(
            Triple("res_twilight_flower", "Twilight Bloom Petals", "زهرة الشفقين النادرة"),
            Triple("res_sunken_moon_drop", "Sunken Moon Lake Essence", "قطرة بحيرة القمر الغارق"),
            Triple("res_first_furnace_ember", "First Furnace Spirit Ember", "جمرة الفرن الأول الروحية"),
            Triple("res_violet_cloud_core", "Violet Cloud Storm Core", "قلب السحابة البنفسجية")
        )
        val wPick = weaponPool[(seedDay.coerceAtLeast(1) - 1) % weaponPool.size]
        val hPick = herbPool[(seedDay.coerceAtLeast(1) - 1) % herbPool.size]
        return listOf(
            AuctionLot(
                id = "auc_frag_$seedDay",
                category = AuctionCategory.MANUAL_FRAGMENT,
                titleEn = "Sealed Fragment: White Heaven & Black Bone",
                titleAr = "شظية مخطوطة السماء البيضاء والعظم الأسود",
                descEn = "Authentic jade-slip shard recovered from an ancient sect vault.",
                descAr = "شظية أصلية من لوح اليشم المفقود تكمل بحث المخطوطة الغامضة.",
                startingBidSilver = 90L,
                currentBidSilver = 90L,
                buyoutSilver = 220L,
                rewardFragmentManualId = "manual_white_heaven_black_bone",
                remainingDays = 3
            ),
            AuctionLot(
                id = "auc_herb_$seedDay",
                category = AuctionCategory.RARE_HERB,
                titleEn = hPick.second,
                titleAr = hPick.third,
                descEn = "Preserved in a jade box for high-grade alchemy or special root rituals.",
                descAr = "مورد روحي محفوظ في علبة يشم، يدخل في تقطير الحبوب الرفيعة وطقوس الجذور.",
                startingBidSilver = 75L,
                currentBidSilver = 75L,
                buyoutSilver = 185L,
                rewardResourceId = hPick.first,
                remainingDays = 3
            ),
            AuctionLot(
                id = "auc_weapon_$seedDay",
                category = AuctionCategory.ARTIFACT,
                titleEn = "${wPick.first} (Spirit-Forged)",
                titleAr = "${wPick.second} (روحي نادر)",
                descEn = "Element-attuned blade (${wPick.third.labelEn}) tempered by pavilion smiths.",
                descAr = "سلاح مصقول بطاقة (${wPick.third.labelAr}) يمنح تفوقاً قتالياً عند التناغم مع جذرك.",
                startingBidSilver = 120L,
                currentBidSilver = 120L,
                buyoutSilver = 300L,
                rewardWeaponNameEn = wPick.first,
                rewardWeaponNameAr = wPick.second,
                rewardWeaponQuality = EquipmentQuality.RARE,
                rewardWeaponElement = wPick.third,
                remainingDays = 4
            ),
            AuctionLot(
                id = "auc_elixir_$seedDay",
                category = AuctionCategory.ELIXIR,
                titleEn = "Pure Nine-Turn Breakthrough Pill",
                titleAr = "حبة الاختراق التساعية (نقية)",
                descEn = "Sealed porcelain vial holding a pure breakthrough elixir (+20% breakthrough odds).",
                descAr = "قارورة مختومة تحوي حبة نقية ترفع فرصة الاختراق الروحي القادم.",
                startingBidSilver = 100L,
                currentBidSilver = 100L,
                buyoutSilver = 240L,
                rewardPillId = "pill_breakthrough_elixir__pure",
                remainingDays = 3
            )
        )
    }

    private fun generateRotatingBlackMarket(seedDay: Int): List<BlackMarketOffer> = listOf(
        BlackMarketOffer(
            id = "bm_lily_$seedDay",
            titleEn = "Midnight Lily & Cold Dew Pack",
            titleAr = "حزمة زنبق منتصف الليل والندى البارد",
            descEn = "Rare nocturnal herb reagent + light Dantian purification (+4% purity).",
            descAr = "مورد عشبي ليلي نادر يدخل في طقوس الجذور + تنقية طفيفة للدانتيان (+٤٪ نقاء).",
            priceSilver = 140L,
            rewardResourceId = "res_midnight_lily_petal",
            purityDelta = 4,
            remainingDays = 4
        ),
        BlackMarketOffer(
            id = "bm_stone_$seedDay",
            titleEn = "Unmarked Spirit Stone Pouch",
            titleAr = "كيس أحجار روحية غير مختوم",
            descEn = "Smuggled cultivator spirit stones (+2 Spirit Stones, +4 Qi).",
            descAr = "أحجار روحية مهرّبة من قافلة مزارعين (+٢ حجر روحي، +٤ تشي).",
            priceSilver = 165L,
            rewardSpiritStones = 2L,
            qiDelta = 4,
            remainingDays = 3
        ),
        BlackMarketOffer(
            id = "bm_ember_$seedDay",
            titleEn = "Smuggled Furnace Ember & Parchment",
            titleAr = "جمر الفرن المهرّب وشظية مخطوطة",
            descEn = "Rare Fire-root catalyst + missing fragment from the White Heaven Manual.",
            descAr = "محفز نادر للجذور النارية + شظية مفقودة من مخطوطة السماء البيضاء.",
            priceSilver = 230L,
            rewardResourceId = "res_first_furnace_ember",
            rewardFragmentManualId = "manual_white_heaven_black_bone",
            remainingDays = 4
        )
    )

    private fun generateRotatingContracts(seedDay: Int): List<UnderworldContract> = listOf(
        UnderworldContract(
            id = "uw_smuggle_$seedDay",
            titleEn = "Ghost Alley Relic Escort",
            titleAr = "تهريب صندوق آثار عبر زقاق الأشباح",
            targetDescEn = "Deliver sealed contraband past city watch.",
            targetDescAr = "توصيل شحنة مختومة بعيداً عن أعين الحرس الإمبراطوري.",
            riskLevel = 2,
            rewardSilver = 175L,
            rewardStones = 1L,
            bountyAdded = 90L,
            karmaPenalty = 10,
            remainingDays = 4
        ),
        UnderworldContract(
            id = "uw_silence_$seedDay",
            titleEn = "Shadow Ledger Elimination",
            titleAr = "صفقة إخفاء سجل المطاردة",
            targetDescEn = "Intercept a corrupt magistrate's courier in the night mist.",
            targetDescAr = "اعتراض ساعي القاضي واسترداد السجل الأسود ليلاً.",
            riskLevel = 3,
            rewardSilver = 280L,
            rewardStones = 2L,
            bountyAdded = 140L,
            karmaPenalty = 16,
            remainingDays = 4
        )
    )

    fun exploreZone(
        character: Character,
        zoneId: CultivationZoneId,
        rng: SeededRNG
    ): Pair<Character, String> {
        val res = exploreZoneWithDetails(character, zoneId, rng)
        return res.character to res.messageAr
    }

    fun exploreZoneWithDetails(
        character: Character,
        zoneId: CultivationZoneId,
        rng: SeededRNG
    ): ZoneExploreResult {
        val zones = character.expansion.zoneProgress.toMutableList()
        val idx = zones.indexOfFirst { it.zoneId == zoneId }
        if (idx < 0) return ZoneExploreResult(character, "منطقة غير صالحة.", "Invalid zone.")
        val current = zones[idx]
        if (!current.unlocked) {
            return if (zoneId == CultivationZoneId.VOID_SEA) {
                ZoneExploreResult(
                    character,
                    "بحر الفراغ منطقة متقدمة مغلقة: يجب إتمام المناطق الثلاث الأولى وفتح تكثيف التشي أولاً.",
                    "Void Sea is locked: complete the first three zones and unlock Qi Condensation first."
                )
            } else {
                ZoneExploreResult(
                    character,
                    "هذه المنطقة مغلقة بعد؛ أتمّ متطلبات المنطقة السابقة أولاً.",
                    "This zone is locked; finish the previous zone first."
                )
            }
        }

        val gain = if (zoneId.isAdvanced) 14 + rng.nextInt(4..10) else 25 + rng.nextInt(5..12)
        val newProg = (current.explorationProgress + gain).coerceAtMost(100)
        val completedNow = newProg >= 100
        val updatedZone = current.copy(
            explorationProgress = newProg,
            energyGathered = current.energyGathered + (if (zoneId.isAdvanced) 20 else 12),
            trialsCompleted = current.trialsCompleted + 1,
            completed = current.completed || completedNow
        )
        zones[idx] = updatedZone

        // Sequential unlocking of first 3 zones only; Void Sea requires Qi Condensation unlock!
        if (completedNow) {
            if (zoneId == CultivationZoneId.CHI_FOREST) {
                unlockZoneInList(zones, CultivationZoneId.GHOST_VALLEY)
            } else if (zoneId == CultivationZoneId.GHOST_VALLEY) {
                unlockZoneInList(zones, CultivationZoneId.FLAME_MOUNTAINS)
            }
        }

        val dantian = character.expansion.dantian
        val updatedDantian = dantian.copy(
            dantianOpened = true,
            rootGrowthProgress = (dantian.rootGrowthProgress + 10).coerceAtMost(100),
            purity = (dantian.purity + 2).coerceAtMost(100)
        )

        val zoneResources = when (zoneId) {
            CultivationZoneId.CHI_FOREST -> listOf("res_stone_sprout_seed", "res_submountain_spring_drop", "res_earth_heart_grain", "res_last_leaf_dew")
            CultivationZoneId.GHOST_VALLEY -> listOf("res_midnight_lily_petal", "res_sunken_moon_drop", "res_twin_tomb_seed", "res_closed_door_dust")
            CultivationZoneId.FLAME_MOUNTAINS -> listOf("res_first_furnace_ember", "res_unrisen_sun_ash", "res_dark_heart_flame", "res_violet_cloud_core")
            CultivationZoneId.VOID_SEA -> listOf("res_placeless_pebble", "res_folded_distance_thread", "res_pre_element_shard", "res_unformed_sea_drop")
        }
        val droppedResourceId = if (rng.nextBoolean(if (zoneId.isAdvanced) 0.55 else 0.42)) {
            zoneResources[rng.nextInt(0 until zoneResources.size)]
        } else null
        val updatedResources = character.expansion.specialResources.toMutableMap()
        if (droppedResourceId != null) {
            updatedResources[droppedResourceId] = (updatedResources[droppedResourceId] ?: 0) + 1
        }

        val zoneEnemies = when (zoneId) {
            CultivationZoneId.CHI_FOREST -> listOf("enc_ravine_boar", "bandit_scout", "enc_bandit")
            CultivationZoneId.GHOST_VALLEY -> listOf("enc_ghost_wraith", "enc_beast", "enc_cave_tracker")
            CultivationZoneId.FLAME_MOUNTAINS -> listOf("enc_flame_guardian", "enc_sect_rival")
            CultivationZoneId.VOID_SEA -> listOf("enc_void_leviathan", "enc_assassin")
        }
        val encounterId = if (rng.nextBoolean(if (zoneId.isAdvanced) 0.45 else 0.34)) {
            zoneEnemies[rng.nextInt(0 until zoneEnemies.size)]
        } else null

        val stoneDrop = if (zoneId.isAdvanced || rng.nextBoolean(0.40)) 1L else 0L
        var updatedChar = character.copy(
            stats = character.stats.copy(
                wealth = character.stats.wealth + if (zoneId.isAdvanced) 35 else 15
            ).clamped(),
            cultivation = character.cultivation.copy(
                progress = (character.cultivation.progress + 12).coerceAtMost(120),
                comprehension = character.cultivation.comprehension + 2
            ),
            expansion = character.expansion.copy(
                spiritStones = character.expansion.spiritStones + stoneDrop,
                dantian = updatedDantian,
                zoneProgress = zones,
                specialResources = updatedResources
            )
        )

        // Chance to uncover missing fragments of White Heaven & Black Bones Manual in Ghost Valley / Flame Mountains / Void Sea
        if ((zoneId == CultivationZoneId.GHOST_VALLEY || zoneId == CultivationZoneId.FLAME_MOUNTAINS || zoneId == CultivationZoneId.VOID_SEA) &&
            rng.nextBoolean(0.45)
        ) {
            updatedChar = grantNextMissingFragment(updatedChar, "manual_white_heaven_black_bone")
        }

        updatedChar = dantianAndSoulEngine.checkQiCondensationUnlock(updatedChar)
        val resSpec = droppedResourceId?.let { BirthAndPhysiqueCatalog.resourcesById[it] }
        val msgAr = buildString {
            append("${zoneId.labelAr}: التقدم $newProg%")
            if (stoneDrop > 0) append(" (+1 حجر روحي)")
            if (resSpec != null) append(" · مورد: ${resSpec.nameAr}")
            if (encounterId != null) append(" · ظهر خطر في المنطقة!")
        }
        val msgEn = buildString {
            append("${zoneId.labelEn}: $newProg% explored")
            if (stoneDrop > 0) append(" (+1 Spirit Stone)")
            if (resSpec != null) append(" · Loot: ${resSpec.nameEn}")
            if (encounterId != null) append(" · Hostile encounter spotted!")
        }
        return ZoneExploreResult(
            character = updatedChar,
            messageAr = msgAr,
            messageEn = msgEn,
            droppedResourceId = droppedResourceId,
            encounterId = encounterId
        )
    }

    private fun unlockZoneInList(list: MutableList<CultivationZoneProgress>, target: CultivationZoneId) {
        val i = list.indexOfFirst { it.zoneId == target }
        if (i >= 0 && !list[i].unlocked) {
            list[i] = list[i].copy(unlocked = true)
        }
    }

    fun grantNextMissingFragment(character: Character, manualId: String): Character {
        val manuals = character.expansion.manualFragments.toMutableList()
        val idx = manuals.indexOfFirst { it.manualId == manualId }
        if (idx < 0) return character
        val m = manuals[idx]
        if (m.isCompleted) return character
        val nextPart = (1..m.totalParts).firstOrNull { it !in m.collectedParts } ?: return character
        val updatedParts = m.collectedParts + nextPart
        val nowComplete = updatedParts.size >= m.totalParts
        manuals[idx] = m.copy(collectedParts = updatedParts, isCompleted = nowComplete)
        return character.copy(
            expansion = character.expansion.copy(manualFragments = manuals)
        )
    }

    fun claimOpportunity(character: Character, oppId: String): Pair<Character, String> {
        val world = character.expansion.worldState
        val idx = world.opportunities.indexOfFirst { it.id == oppId }
        if (idx < 0) return character to "الفرصة غير موجودة."
        val opp = world.opportunities[idx]
        if (opp.isClaimed || opp.isMissed) return character to "انتهت هذه الفرصة بالفعل."

        val spentChar = actionPointEngine.spend(character, opp.requiredAp, 1)
            ?: return character to "تحتاج إلى ${opp.requiredAp.labelAr} لاغتنام هذه الفرصة."

        val updatedOpps = world.opportunities.toMutableList()
        updatedOpps[idx] = opp.copy(isClaimed = true)

        var nextChar = spentChar.copy(
            expansion = spentChar.expansion.copy(
                spiritStones = spentChar.expansion.spiritStones + 1L,
                dantian = spentChar.expansion.dantian.copy(
                    purity = (spentChar.expansion.dantian.purity + 5).coerceAtMost(100),
                    impurities = (spentChar.expansion.dantian.impurities - 5).coerceAtLeast(0)
                ),
                worldState = world.copy(opportunities = updatedOpps)
            )
        )
        nextChar = addWorldMemory(
            nextChar,
            summaryAr = "اغتنمت فرصة «${opp.titleAr}» قبل وصول المنافسين.",
            summaryEn = "Claimed timed opportunity '${opp.titleEn}' ahead of rivals.",
            category = "MONUMENT"
        )
        return nextChar to "نجحت في اغتنام «${opp.titleAr}»!"
    }

    fun enterSecretRealm(character: Character, realmId: String): Pair<Character, String> {
        val world = character.expansion.worldState
        val idx = world.secretRealms.indexOfFirst { it.id == realmId }
        if (idx < 0) return character to "العالم السري غير موجود."
        val realm = world.secretRealms[idx]
        if (!realm.isOpen || realm.openDaysRemaining <= 0) {
            return character to "أُغلق هذا العالم السري؛ قد لا يظهر إلا بعد سنوات."
        }
        val spentChar = actionPointEngine.spend(character, ActionPointType.RED, 1)
            ?: return character to "دخول العالم السري يتطلب نقطة استكشاف حمراء."

        val updatedRealms = world.secretRealms.toMutableList()
        updatedRealms[idx] = realm.copy(enteredByPlayer = true)
        var nextChar = spentChar.copy(
            cultivation = spentChar.cultivation.copy(
                comprehension = spentChar.cultivation.comprehension + 4,
                progress = (spentChar.cultivation.progress + 14).coerceAtMost(120)
            ),
            expansion = spentChar.expansion.copy(
                spiritStones = spentChar.expansion.spiritStones + 2L,
                worldState = world.copy(secretRealms = updatedRealms)
            )
        )
        nextChar = grantNextMissingFragment(nextChar, "manual_white_heaven_black_bone")
        return nextChar to "دخلت «${realm.nameAr}» واستكشفت موروثاً مخفياً (+2 حجر روحي)."
    }

    fun treatInjury(character: Character, injuryId: String): Pair<Character, String> {
        val injuries = character.expansion.injuries
        val idx = injuries.indexOfFirst { it.id == injuryId }
        if (idx < 0) return character to "الإصابة غير موجودة."
        val inj = injuries[idx]
        if (character.stats.wealth < inj.treatmentCost) {
            return character to "تحتاج ${inj.treatmentCost} فضة لعلاج «${inj.nameAr}»."
        }
        val remaining = injuries.toMutableList()
        if (inj.remainingDays <= 2) {
            remaining.removeAt(idx)
        } else {
            remaining[idx] = inj.copy(
                remainingDays = inj.remainingDays - 2,
                ignoredDays = 0,
                severity = (inj.severity - 1).coerceAtLeast(1)
            )
        }
        val updatedChar = character.copy(
            stats = character.stats.copy(
                wealth = character.stats.wealth - inj.treatmentCost,
                health = character.stats.health + 8
            ).clamped(),
            expansion = character.expansion.copy(injuries = remaining)
        )
        return updatedChar to "تم علاج «${inj.nameAr}» وتحسنت حالتك."
    }

    fun addWorldMemory(
        character: Character,
        summaryAr: String,
        summaryEn: String,
        category: String
    ): Character {
        val world = character.expansion.worldState
        if (world.worldMemories.any { it.summaryAr == summaryAr }) return character
        val rec = WorldMemoryRecord(
            id = "wm_${System.currentTimeMillis()}_${world.worldMemories.size}",
            heroName = character.name,
            generation = character.generation,
            summaryAr = summaryAr,
            summaryEn = summaryEn,
            category = category,
            ageRecorded = character.currentAge
        )
        return character.copy(
            expansion = character.expansion.copy(
                worldState = world.copy(
                    worldMemories = (world.worldMemories + rec).takeLast(30)
                )
            )
        )
    }

    fun tickDay(character: Character, rng: SeededRNG): Pair<Character, List<String>> {
        var next = actionPointEngine.resetForNewDay(character)
        val summaryAr = mutableListOf<String>()
        val summaryEn = mutableListOf<String>()
        val world = next.expansion.worldState

        // 1. Advance Autonomous Rivals logically
        val updatedRivals = world.rivals.map { rival ->
            val gain = when (rival.archetype) {
                "TALENTED_RASH" -> if (rng.nextBoolean(0.65)) 3 else 1
                "PATIENT_OPPORTUNIST" -> 2
                else -> 2
            }
            val newPower = rival.powerScore + gain
            val silverDelta = if (rng.nextBoolean(0.4)) 12L else 0L
            rival.copy(
                powerScore = newPower,
                silver = rival.silver + silverDelta
            )
        }

        // 2. Tick Timed Opportunities (disabled during childhood < 12 so rivals don't target a child)
        val missedLog = next.expansion.missedOpportunitiesLog.toMutableList()
        val updatedOpps = if (next.currentAge < 12) {
            world.opportunities
        } else {
            world.opportunities.map { opp ->
                if (opp.isClaimed || opp.isMissed) opp
                else if (opp.remainingDays <= 1) {
                val thief = updatedRivals.firstOrNull { it.archetype == "PATIENT_OPPORTUNIST" }
                    ?: updatedRivals.firstOrNull()
                val msgAr = "فاتتك فرصة «${opp.titleAr}» واستولى عليها المنافس ${thief?.name ?: "مجهول"}."
                val msgEn = "Missed '${opp.titleEn}'; rival ${thief?.name ?: "unknown"} claimed it."
                summaryAr.add(msgAr)
                summaryEn.add(msgEn)
                missedLog.add(msgAr)
                opp.copy(remainingDays = 0, isMissed = true, claimedByRivalName = thief?.name)
            } else {
                opp.copy(remainingDays = opp.remainingDays - 1)
            }
        }
        }.toMutableList()

        // Spawn a fresh periodic opportunity every 4 days
        val newDay = next.expansion.actionPoints.currentDay
        if (newDay % 4 == 0 && updatedOpps.count { !it.isClaimed && !it.isMissed } < 2) {
            updatedOpps.add(
                TimedOpportunity(
                    id = "opp_day_$newDay",
                    titleEn = "Wandering Legacy Rumor (Day $newDay)",
                    titleAr = "أثر موروث عابر (اليوم $newDay)",
                    descriptionEn = "Scouts spotted faint spirit glow in the nearest mountain trail.",
                    descriptionAr = "رصد المسافرون بريقاً روحياً خافتاً في ممر جبلي قريب قبل اختفائه.",
                    zoneId = CultivationZoneId.CHI_FOREST,
                    remainingDays = 3,
                    requiredAp = ActionPointType.RED,
                    rewardSummaryAr = "+1 حجر روحي ورفع نقاء الدانتيان.",
                    rewardSummaryEn = "+1 Spirit Stone and Dantian clarity."
                )
            )
            summaryAr.add("ظهرت إشاعة جديدة في السوق عن أثر موروث عابر لمدة 3 أيام.")
            summaryEn.add("A new 3-day rumor surfaced about a fleeting mountain legacy.")
        }

        // 3. Tick Secret Realms
        val updatedRealms = world.secretRealms.map { sr ->
            if (!sr.isOpen) sr
            else if (sr.openDaysRemaining <= 1) {
                val msgAr = if (sr.enteredByPlayer) {
                    "أُغلق «${sr.nameAr}» بهدوء بعد مغادرتك."
                } else {
                    "أُغلق «${sr.nameAr}» قبل دخولك واستولى المنافسون على جزء من آثاره."
                }
                summaryAr.add(msgAr)
                summaryEn.add("Secret Realm '${sr.nameEn}' closed.")
                sr.copy(isOpen = false, openDaysRemaining = 0, closedOutcomeAr = msgAr)
            } else {
                sr.copy(openDaysRemaining = sr.openDaysRemaining - 1)
            }
        }

        // 4. Tick Dynamic Sect crises
        val updatedSects = world.dynamicSects.map { sect ->
            if (sect.activeCrisisAr != null && sect.crisisDaysLeft > 0) {
                val left = sect.crisisDaysLeft - 1
                if (left == 0) {
                    summaryAr.add("حُسم خلاف قيادي داخل إحدى الطوائف دون تدخلك.")
                    summaryEn.add("An internal sect leadership dispute settled without your intervention.")
                    sect.copy(
                        crisisDaysLeft = 0,
                        activeCrisisAr = null,
                        activeCrisisEn = null,
                        influence = (sect.influence - 4).coerceAtLeast(20),
                        isSplit = rng.nextBoolean(0.35)
                    )
                } else sect.copy(crisisDaysLeft = left)
            } else sect
        }

        // 5. Tick Long-Term Injuries
        val updatedInjuries = mutableListOf<LongTermInjury>()
        for (inj in next.expansion.injuries) {
            if (inj.isPermanent) {
                updatedInjuries.add(inj)
            } else if (inj.remainingDays <= 1) {
                summaryAr.add("التأمت إصابة «${inj.nameAr}» بمرور الأيام.")
                summaryEn.add("Injury '${inj.nameEn}' has healed.")
            } else {
                updatedInjuries.add(inj.copy(remainingDays = inj.remainingDays - 1))
            }
        }

        // 6. Soul fragment energy drain check
        val soul = next.expansion.soul
        val totalDrain = soul.activeFragments.sumOf { it.energyDrainPerDay }
        val updatedSoul = if (totalDrain > 0) {
            val leftEnergy = soul.soulEnergy - totalDrain
            if (leftEnergy < 0 && soul.activeFragments.isNotEmpty()) {
                summaryAr.add("تلاشت إحدى شظايا روحك لنفاد الطاقة، ما سبب إرهاقاً روحياً!")
                summaryEn.add("A soul fragment collapsed from energy depletion, causing spiritual fatigue!")
                soul.copy(
                    soulEnergy = 0,
                    activeFragments = soul.activeFragments.dropLast(1),
                    integrity = (soul.integrity - 8).coerceAtLeast(15)
                )
            } else {
                soul.copy(soulEnergy = leftEnergy)
            }
        } else soul

        // 7. Tick Active Tournaments, Black Market Offers, Underworld Contracts
        val updatedTournaments = world.activeTournaments.mapNotNull { t ->
            if (t.remainingDays <= 1) null else t.copy(remainingDays = t.remainingDays - 1)
        }.toMutableList()
        if (updatedTournaments.isEmpty() && next.currentAge >= 12) {
            val cycleType = when (newDay % 4) {
                0 -> TournamentType.YOUTH_ARENA
                1 -> TournamentType.SECT_ASSEMBLY
                2 -> TournamentType.BLOOD_ARENA
                else -> TournamentType.IMMORTAL_DAO_PEAK
            }
            updatedTournaments.add(
                ActiveTournament(
                    id = "tourn_day_${newDay}_${cycleType.name}",
                    type = cycleType,
                    regionNameAr = next.location.cityAr,
                    regionNameEn = next.location.cityEn,
                    remainingDays = 5,
                    minRealmOrder = cycleType.minRealmOrder,
                    rivalContenderIds = updatedRivals.take(2).map { it.id }
                )
            )
            summaryAr.add("أُعلن عن إقامة «${cycleType.titleAr}» لمدة ٥ أيام!")
            summaryEn.add("${cycleType.titleEn} announced for 5 days!")
        }

        val updatedBm = world.blackMarketOffers.mapNotNull { o ->
            if (o.purchased || o.remainingDays <= 1) null else o.copy(remainingDays = o.remainingDays - 1)
        }.ifEmpty { generateRotatingBlackMarket(newDay) }

        val updatedContracts = world.underworldContracts.mapNotNull { c ->
            if (c.completed || c.remainingDays <= 1) null else c.copy(remainingDays = c.remainingDays - 1)
        }.ifEmpty { generateRotatingContracts(newDay) }

        // 8. Tick & Settle Grand Auction Lots
        val settledWonLots = mutableListOf<AuctionLot>()
        val survivingAuctions = world.auctionLots.mapNotNull { lot ->
            if (lot.settled) null
            else if (lot.remainingDays <= 1) {
                if (lot.isPlayerWinning) {
                    settledWonLots.add(lot)
                } else {
                    val winnerName = lot.highestBidderName ?: updatedRivals.firstOrNull()?.name ?: "تاجر غامض"
                    summaryAr.add("أُغلق مزاد «${lot.titleAr}» لصالح $winnerName.")
                    summaryEn.add("Auction '${lot.titleEn}' closed to $winnerName.")
                }
                null
            } else {
                lot.copy(remainingDays = lot.remainingDays - 1)
            }
        }
        val refreshedAuctions = if (survivingAuctions.isEmpty()) {
            summaryAr.add("افتتحت دار المزادات الكبرى دفعة معروضات نادرة جديدة.")
            summaryEn.add("Grand Auction House listed fresh seasonal lots.")
            generateRotatingAuctionLots(newDay)
        } else {
            survivingAuctions
        }

        if (summaryAr.isEmpty()) {
            summaryAr.add("مرّ اليوم $newDay بهدوء؛ واصل المنافسون والطوائف تحركاتهم في الخلفية.")
            summaryEn.add("Day $newDay dawned; autonomous rivals and sects continued moving in the background.")
        }

        val updatedWorld = world.copy(
            rivals = updatedRivals,
            opportunities = updatedOpps,
            secretRealms = updatedRealms,
            dynamicSects = updatedSects,
            activeTournaments = updatedTournaments,
            blackMarketOffers = updatedBm,
            underworldContracts = updatedContracts,
            auctionLots = refreshedAuctions,
            lastAuctionRefreshDay = if (survivingAuctions.isEmpty()) newDay else world.lastAuctionRefreshDay,
            lastDaySummaryAr = summaryAr,
            lastDaySummaryEn = summaryEn
        )

        next = next.copy(
            expansion = next.expansion.copy(
                injuries = updatedInjuries,
                soul = updatedSoul,
                missedOpportunitiesLog = missedLog.takeLast(20),
                worldState = updatedWorld
            )
        )
        for (wonLot in settledWonLots) {
            next = grantAuctionLotReward(next, wonLot, wonLot.currentBidSilver)
            summaryAr.add("رسا مزاد «${wonLot.titleAr}» عليك مقابل ${wonLot.currentBidSilver} فضة!")
            summaryEn.add("Won auction lot '${wonLot.titleEn}' for ${wonLot.currentBidSilver} silver!")
        }
        if (settledWonLots.isNotEmpty()) {
            next = next.copy(
                expansion = next.expansion.copy(
                    worldState = next.expansion.worldState.copy(
                        lastDaySummaryAr = summaryAr,
                        lastDaySummaryEn = summaryEn
                    )
                )
            )
        }
        return next to summaryAr
    }

    /**
     * Triggered naturally during +1 Age so seasonal multi-type Grand Tournaments surface over the player's life.
     */
    fun refreshSeasonalWorldEventsForAge(character: Character, rng: SeededRNG): Pair<Character, ActiveTournament?> {
        val age = character.currentAge
        if (age < 12) return character to null
        val world = character.expansion.worldState
        if (world.lastTournamentAge == age) return character to null

        val shouldSpawn = world.activeTournaments.isEmpty() || (age % 3 == 0 && rng.nextBoolean(0.65))
        if (!shouldSpawn) return character to null

        val eligibleTypes = buildList {
            add(TournamentType.YOUTH_ARENA)
            if (age >= 16) add(TournamentType.SECT_ASSEMBLY)
            if (age >= 16) add(TournamentType.BLOOD_ARENA)
            if (character.cultivation.realm.order >= 3 || age >= 22) add(TournamentType.IMMORTAL_DAO_PEAK)
        }
        val chosen = eligibleTypes[rng.nextInt(0 until eligibleTypes.size)]
        val rivalPool = rng.shuffle(world.rivals).take(2).map { it.id }
        val newTourn = ActiveTournament(
            id = "tourn_age_${age}_${chosen.name}",
            type = chosen,
            regionNameAr = character.location.cityAr,
            regionNameEn = character.location.cityEn,
            remainingDays = 5,
            minRealmOrder = chosen.minRealmOrder,
            rivalContenderIds = rivalPool
        )
        val filtered = (world.activeTournaments.filterNot { it.type == chosen } + newTourn).takeLast(3)
        val announcementLog = LifeLogEntry(
            age = age,
            textEn = "Grand Tournament proclaimed: ${chosen.titleEn} in ${character.location.cityEn}!",
            textAr = "أُعلن عن «${chosen.titleAr}» في ${character.location.cityAr} — يمكنك دخولها من الأنشطة!",
            textZh = "${character.location.cityZh}举行「${chosen.titleZh}」！",
            isMilestone = true
        )
        val updated = character.copy(
            expansion = character.expansion.copy(
                worldState = world.copy(
                    activeTournaments = filtered,
                    lastTournamentAge = age
                )
            ),
            lifeLog = (listOf(announcementLog) + character.lifeLog).take(120)
        )
        return updated to newTourn
    }

    fun canEnterTournament(character: Character, type: TournamentType): Pair<Boolean, String> {
        if (character.prisonYearsLeft > 0) {
            return false to "لا يمكنك دخول البطولات أثناء السجن."
        }
        if (character.currentAge < type.minAge) {
            return false to "يتطلب بلوغ سن ${type.minAge} على الأقل لدخول ${type.titleAr}."
        }
        if (character.cultivation.realm.order < type.minRealmOrder) {
            return false to "تتطلب هذه البطولة رتبة زراعة ${type.minRealmOrder}+."
        }
        if (character.stats.reputation < type.minRep) {
            return false to "تتطلب سمعة ${type.minRep}+ للمشاركة في ${type.titleAr}."
        }
        if (type == TournamentType.SECT_ASSEMBLY && character.bounty >= 200L) {
            return false to "مطلوب للعدالة (${character.bounty} فضة): الطوائف تمنعك من تجمعها حتى تُسوّي المطاردة."
        }
        if (character.stats.wealth < type.entryCostSilver) {
            return false to "رسوم الدخول ${type.entryCostSilver} فضة غير متوفرة."
        }
        return true to ""
    }

    fun enterTournament(
        character: Character,
        type: TournamentType,
        tournamentId: String?,
        combatEngine: CombatEngine,
        lang: AppLanguage,
        rng: SeededRNG
    ): Triple<Character, CombatSession?, String> {
        val (ok, reason) = canEnterTournament(character, type)
        if (!ok) return Triple(character, null, reason)

        val afterAp = actionPointEngine.spend(character, ActionPointType.RED, 1)
            ?: return Triple(character, null, "تحتاج نقطة استكشاف حمراء للمنافسة في البطولة.")

        val world = afterAp.expansion.worldState
        val resolvedId = tournamentId ?: "tourn_${type.name}_${afterAp.currentAge}"
        val matchedTourn = world.activeTournaments.find { it.id == resolvedId || it.type == type }
        val contenderRivals = if (matchedTourn != null && matchedTourn.rivalContenderIds.isNotEmpty()) {
            world.rivals.filter { it.id in matchedTourn.rivalContenderIds }
        } else {
            rng.shuffle(world.rivals).take(2)
        }

        val session = combatEngine.createTypedTournamentSession(
            playerName = afterAp.name,
            tournamentType = type,
            tournamentId = resolvedId,
            rivals = contenderRivals,
            lang = lang
        )

        val updatedTournaments = world.activeTournaments.map { t ->
            if (t.id == resolvedId || (matchedTourn != null && t.id == matchedTourn.id)) {
                t.copy(enteredByPlayer = true)
            } else t
        }
        val entryLog = LifeLogEntry(
            age = afterAp.currentAge,
            textEn = "Entered ${type.titleEn} (-${type.entryCostSilver} silver).",
            textAr = "دخلت منافسات «${type.titleAr}» (-${type.entryCostSilver} فضة).",
            textZh = "报名参加「${type.titleZh}」。",
            isMilestone = true
        )
        val nextChar = afterAp.copy(
            stats = afterAp.stats.copy(wealth = afterAp.stats.wealth - type.entryCostSilver).clamped(),
            expansion = afterAp.expansion.copy(
                worldState = world.copy(
                    activeTournaments = updatedTournaments,
                    lastTournamentAge = afterAp.currentAge
                )
            ),
            lifeLog = (listOf(entryLog) + afterAp.lifeLog).take(120)
        )
        return Triple(nextChar, session, "انطلقت جولات «${type.titleAr}»!")
    }

    fun recordTournamentResult(
        character: Character,
        session: CombatSession,
        playerWon: Boolean
    ): Character {
        if (!session.isTournament) return character
        val tType = session.tournamentType?.let { runCatching { TournamentType.valueOf(it) }.getOrNull() }
            ?: TournamentType.SECT_ASSEMBLY
        val world = character.expansion.worldState
        val updatedRivals = world.rivals.map { rival ->
            if (rival.id !in session.tournamentRivalIds) rival
            else if (playerWon) {
                val gainAlliance = if (rival.archetype == "RIGHTEOUS_DISCIPLINED") 1 else 0
                val grudge = if (rival.archetype != "RIGHTEOUS_DISCIPLINED") 16 else 6
                rival.copy(
                    grudgeLevel = (rival.grudgeLevel + grudge).coerceAtMost(100),
                    allianceTier = (rival.allianceTier + gainAlliance).coerceAtMost(5),
                    relationWithPlayer = (rival.relationWithPlayer - if (gainAlliance > 0) -6 else 10).coerceIn(-100, 100),
                    lastEncounterOutcomeAr = "تغلبتَ عليه في ${tType.titleAr} (عمر ${character.currentAge}).",
                    lastEncounterOutcomeEn = "Defeated in ${tType.titleEn} (age ${character.currentAge}).",
                    recentActions = (rival.recentActions + "واجهك في ${tType.titleAr} وخسر الجولة.").takeLast(4)
                )
            } else {
                rival.copy(
                    powerScore = rival.powerScore + 4,
                    lastEncounterOutcomeAr = "انتصر عليك في ${tType.titleAr} (عمر ${character.currentAge}).",
                    lastEncounterOutcomeEn = "Besting you in ${tType.titleEn} (age ${character.currentAge}).",
                    recentActions = (rival.recentActions + "تفوق عليك في ${tType.titleAr}.").takeLast(4)
                )
            }
        }

        val updatedTournaments = world.activeTournaments.map { t ->
            if (t.id == session.tournamentId || t.type == tType) {
                t.copy(
                    enteredByPlayer = true,
                    championName = if (playerWon) character.name else (updatedRivals.firstOrNull()?.name ?: t.championName)
                )
            } else t
        }

        if (!playerWon) {
            return character.copy(
                expansion = character.expansion.copy(
                    worldState = world.copy(
                        rivals = updatedRivals,
                        activeTournaments = updatedTournaments
                    )
                )
            )
        }

        val inv = character.inventory.toMutableList()
        val pillIdx = inv.indexOfFirst { it.id == "pill_qi" }
        if (pillIdx >= 0) inv[pillIdx] = inv[pillIdx].copy(quantity = inv[pillIdx].quantity + 1)
        else inv.add(InventoryItem("pill_qi", "Qi Condensation Pill", "حبة تكثيف التشي", "聚气丹", "pill", 1, 120))

        val (titleId, titleAr, titleEn) = when (tType) {
            TournamentType.YOUTH_ARENA -> Triple("title_youth_champ", "بطل حلبة الشباب", "Youth Gathering Champion")
            TournamentType.SECT_ASSEMBLY -> Triple("title_sect_champ", "سيد تجمع الطوائف", "Sect Assembly Champion")
            TournamentType.BLOOD_ARENA -> Triple("title_blood_champ", "شبح حلبة الدم", "Shadow Blood Sovereign")
            TournamentType.IMMORTAL_DAO_PEAK -> Triple("title_immortal_peak", "متوّج قمة الداو الخالد", "Immortal Peak Laureate")
        }

        var nextChar = character.copy(
            inventory = inv,
            expansion = character.expansion.copy(
                spiritStones = character.expansion.spiritStones + tType.rewardStonesBase,
                factionReputation = character.expansion.factionReputation.copy(
                    jianghu = character.expansion.factionReputation.jianghu + tType.rewardRepBase / 2,
                    righteousSects = character.expansion.factionReputation.righteousSects +
                        if (tType == TournamentType.SECT_ASSEMBLY || tType == TournamentType.IMMORTAL_DAO_PEAK) 10 else 0
                ),
                worldState = world.copy(
                    rivals = updatedRivals,
                    activeTournaments = updatedTournaments,
                    tournamentChampionshipsWon = world.tournamentChampionshipsWon + 1
                )
            )
        )
        nextChar = awardTitle(
            nextChar,
            titleId = titleId,
            titleAr = titleAr,
            titleEn = titleEn,
            reasonAr = "فزت ببطولة ${tType.titleAr}",
            reasonEn = "Won ${tType.titleEn}"
        )
        nextChar = addWorldMemory(
            nextChar,
            summaryAr = "تُوّج بطلاً في «${tType.titleAr}» أمام منافسي الجيانغهو.",
            summaryEn = "Crowned champion of ${tType.titleEn}.",
            category = "RIVAL_DEFEATED"
        )
        return nextChar
    }

    fun buyBlackMarketOffer(character: Character, offerId: String): Pair<Character, String> {
        val world = character.expansion.worldState
        val idx = world.blackMarketOffers.indexOfFirst { it.id == offerId }
        if (idx < 0) return character to "العرض غير موجود في السوق السوداء."
        val offer = world.blackMarketOffers[idx]
        if (offer.purchased) return character to "تم شراء هذا العرض بالفعل."
        if (character.stats.wealth < offer.priceSilver || character.expansion.spiritStones < offer.priceStones) {
            return character to "الموارد غير كافية لشراء «${offer.titleAr}»."
        }
        val spentAp = actionPointEngine.spend(character, ActionPointType.BLUE, 1)
            ?: return character to "تحتاج نقطة تفاعل زرقاء للتفاوض في السوق السوداء."

        val updatedOffers = world.blackMarketOffers.toMutableList()
        updatedOffers[idx] = offer.copy(purchased = true)
        val resources = spentAp.expansion.specialResources.toMutableMap()
        offer.rewardResourceId?.let { resId ->
            resources[resId] = (resources[resId] ?: 0) + 1
        }
        var nextChar = spentAp.copy(
            stats = spentAp.stats.copy(
                wealth = spentAp.stats.wealth - offer.priceSilver,
                qi = spentAp.stats.qi + offer.qiDelta
            ).clamped(),
            expansion = spentAp.expansion.copy(
                spiritStones = (spentAp.expansion.spiritStones - offer.priceStones + offer.rewardSpiritStones).coerceAtLeast(0L),
                specialResources = resources,
                dantian = spentAp.expansion.dantian.copy(
                    purity = (spentAp.expansion.dantian.purity + offer.purityDelta).coerceAtMost(100)
                ),
                worldState = world.copy(blackMarketOffers = updatedOffers)
            )
        )
        offer.rewardFragmentManualId?.let { mId ->
            nextChar = grantNextMissingFragment(nextChar, mId)
        }
        val log = LifeLogEntry(
            age = nextChar.currentAge,
            textEn = "Purchased '${offer.titleEn}' in the Black Market (-${offer.priceSilver} silver).",
            textAr = "اشتريت «${offer.titleAr}» من السوق السوداء (-${offer.priceSilver} فضة).",
            textZh = "在黑市购得「${offer.titleEn}」。"
        )
        return nextChar.copy(lifeLog = (listOf(log) + nextChar.lifeLog).take(120)) to
            "تم شراء «${offer.titleAr}» بنجاح!"
    }

    fun acceptUnderworldContract(
        character: Character,
        contractId: String,
        rng: SeededRNG
    ): Triple<Character, Boolean, String> {
        val world = character.expansion.worldState
        val idx = world.underworldContracts.indexOfFirst { it.id == contractId }
        if (idx < 0) return Triple(character, false, "العقد السفلي غير موجود.")
        val contract = world.underworldContracts[idx]
        if (contract.completed) return Triple(character, false, "تم إنجاز هذا العقد بالفعل.")
        val spentAp = actionPointEngine.spend(character, ActionPointType.RED, 1)
            ?: return Triple(character, false, "تحتاج نقطة استكشاف حمراء لتنفيذ عقد السوق السوداء.")

        val successOdds = (0.58 + (spentAp.stats.smarts + spentAp.stats.qi) / 300.0 - contract.riskLevel * 0.06)
            .coerceIn(0.35, 0.90)
        val success = rng.nextBoolean(successOdds)
        val updatedContracts = world.underworldContracts.toMutableList()
        updatedContracts[idx] = contract.copy(completed = true)

        return if (success) {
            val nextChar = spentAp.copy(
                stats = spentAp.stats.copy(
                    wealth = spentAp.stats.wealth + contract.rewardSilver,
                    karma = spentAp.stats.karma - contract.karmaPenalty
                ).clamped(),
                expansion = spentAp.expansion.copy(
                    spiritStones = spentAp.expansion.spiritStones + contract.rewardStones,
                    factionReputation = spentAp.expansion.factionReputation.copy(
                        demonicSects = spentAp.expansion.factionReputation.demonicSects + 8,
                        righteousSects = (spentAp.expansion.factionReputation.righteousSects - 6).coerceAtLeast(-100)
                    ),
                    worldState = world.copy(underworldContracts = updatedContracts)
                )
            )
            Triple(
                // Phase 2: onContractCrime is the SOLE writer of the
                // contract's bounty (exactly +bountyAdded, heat +10).
                // Pre-adding to the field here double-counted it
                // (90 field + 120 law silver = +210).
                LawAndWantedEngine.onContractCrime(
                    nextChar, bountySilver = contract.bountyAdded
                ),
                true,
                "نجحت عملية «${contract.titleAr}»: +${contract.rewardSilver} فضة، +${contract.rewardStones} حجر روحي، وارتفعت المطاردة بمقدار ${contract.bountyAdded}!"
            )
        } else {
            val newHp = (spentAp.stats.health - 12).coerceAtLeast(0)
            val failedChar = spentAp.copy(
                stats = spentAp.stats.copy(
                    health = newHp,
                    karma = spentAp.stats.karma - (contract.karmaPenalty / 2)
                ).clamped(),
                isAlive = newHp > 0,
                causeOfDeath = if (newHp <= 0) "Killed during a failed underworld contract" else spentAp.causeOfDeath,
                expansion = spentAp.expansion.copy(
                    worldState = world.copy(underworldContracts = updatedContracts)
                )
            )
            Triple(
                // Phase 2: exposed contract still heats the region;
                // sole-writer bounty, +40 exposure surcharge included.
                LawAndWantedEngine.onContractCrime(
                    failedChar, bountySilver = contract.bountyAdded + 40L
                ),
                false,
                "انكشفت خلال «${contract.titleAr}»! أصبت بجروح (-١٢ صحة) وتضاعفت المطاردة عليك."
            )
        }
    }

    /**
     * Bribe the imperial watch in the current region (1 BLUE AP).
     * The law layer decides and charges; this wrapper branches on
     * its result code. NOT_WANTED (no imperial heat here — the hunt
     * is elsewhere or another authority's) and INSUFFICIENT charge
     * NOTHING: no silver, no action point, character unchanged.
     * On a landed bribe the reported bounty is the post-bribe
     * records maximum (the law result's mirrored field), "cleared"
     * is claimed only when every record is actually zero, and a
     * partial landing (investigation too close) says so.
     */
    fun bribeWatchBounty(character: Character): Pair<Character, String> {
        val (lawBribed, code) = LawAndWantedEngine.bribe(character)
        when {
            code == "BRIBE_NOT_WANTED" -> return character to
                "لا مطاردة إمبراطورية عليك في هذه المنطقة؛ الرشوة هنا لا تشتري شيئاً."
            code.startsWith("BRIBE_INSUFFICIENT") -> {
                val cost = code.substringAfter(":", "")
                return character to
                    "تحتاج $cost فضة لرشوة دورية الإمبراطورية ومسح المطاردة."
            }
        }
        // The bribe landed in the law layer (silver already
        // deducted there, exactly once). Spend the AP on that
        // result; without it, discard the whole thing uncharged.
        val spentAp = actionPointEngine.spend(lawBribed, ActionPointType.BLUE, 1)
            ?: return character to "تحتاج نقطة تفاعل زرقاء لتمرير الرشوة سراً."
        val bribeCost = character.stats.wealth - lawBribed.stats.wealth
        val nextBounty = lawBribed.bounty
        val allClear = spentAp.expansion.ai.wanted.all {
            it.heat == 0 && it.bountySilver == 0L
        }
        val log = LifeLogEntry(
            age = spentAp.currentAge,
            textEn = "Paid $bribeCost silver to cool the wanted records.",
            textAr = "دفعت $bribeCost فضة لوسيط الدورية لتبريد ملف المطاردة.",
            textZh = "打点银两 $bribeCost，冷却通缉文书。"
        )
        val updated = spentAp.copy(
            lifeLog = (listOf(log) + spentAp.lifeLog).take(120)
        )
        return updated to when {
            code == "BRIBE_PARTIAL" ->
                "التحقيق أقرب من أن يُشترى كاملاً: خفّت المطاردة جزئياً إلى $nextBounty فضة (-$bribeCost فضة)."
            code == "BRIBE_CLEARED" && allClear && nextBounty == 0L ->
                "تم شطب مذكرة المطاردة بالكامل (-$bribeCost فضة)!"
            else ->
                "تم تخفيض المطاردة إلى $nextBounty فضة (-$bribeCost فضة)."
        }
    }

    fun recruitDisciple(character: Character, rng: SeededRNG): Pair<Character, String> {
        if (character.expansion.progressionTier == com.example.data.model.ProgressionTier.FANI) {
            return character to "قبول التلاميذ يُفتح بعد دخول مرحلة جيانغهو أو المزارعين."
        }
        if (character.expansion.disciples.size >= 4) {
            return character to "لديك أربعة تلاميذ بالفعل؛ ركّز على رعايتهم."
        }
        val names = listOf("تشيان بو", "ياو لين", "شين فنغ", "هو تشاو")
        val name = names.firstOrNull { cand ->
            character.expansion.disciples.none { it.name == cand }
        } ?: "تلميذ جديد ${character.expansion.disciples.size + 1}"

        val disciple = DiscipleInfo(
            id = "disc_${System.currentTimeMillis()}",
            name = name,
            talent = rng.nextInt(45..82),
            temperamentAr = "مجتهد لكنه يخفي طموحاً خاصاً",
            temperamentEn = "Diligent yet privately ambitious",
            goalAr = "إثبات نفسه وتجاوز ظروف عائلته السابقة",
            goalEn = "Prove himself and outgrow his family's shadow",
            loyalty = 55,
            masteryProgress = 10,
            preferredCategory = if (rng.nextBoolean(0.5)) "SWORD" else "INTERNAL",
            secretNoteAr = "يراقب مدى التزامك بوعودك معه."
        )
        val updated = character.copy(
            expansion = character.expansion.copy(
                disciples = character.expansion.disciples + disciple
            )
        )
        return updated to "قبلت التلميذ «${disciple.name}»؛ تذكّر أن له هدفاً وشخصية مستقلة."
    }

    fun trainDisciple(character: Character, discipleId: String): Pair<Character, String> {
        val list = character.expansion.disciples.toMutableList()
        val idx = list.indexOfFirst { it.id == discipleId }
        if (idx < 0) return character to "التلميذ غير موجود."
        val spent = actionPointEngine.spend(character, ActionPointType.GREEN, 1)
            ?: return character to "تحتاج نقطة عمل خضراء لتوجيه التلميذ."
        val d = list[idx]
        list[idx] = d.copy(
            loyalty = (d.loyalty + 6).coerceAtMost(100),
            masteryProgress = (d.masteryProgress + 15).coerceAtMost(100)
        )
        return spent.copy(expansion = spent.expansion.copy(disciples = list)) to
            "درّبت «${d.name}» (الولاء ${list[idx].loyalty}%، التقدم ${list[idx].masteryProgress}%)."
    }

    fun awardTitle(
        character: Character,
        titleId: String,
        titleAr: String,
        titleEn: String,
        reasonAr: String = "نيل الشرف من أفعالك",
        reasonEn: String = "Earned through your deeds"
    ): Character {
        if (character.expansion.earnedTitles.any { it.id == titleId }) return character
        val newTitle = EarnedTitle(
            id = titleId,
            titleEn = titleEn,
            titleAr = titleAr,
            titleZh = titleEn,
            reasonEn = reasonEn,
            reasonAr = reasonAr,
            earnedAge = character.currentAge
        )
        return character.copy(
            expansion = character.expansion.copy(
                earnedTitles = character.expansion.earnedTitles + newTitle
            )
        )
    }

    fun interactWithRival(
        character: Character,
        rivalId: String,
        action: RivalActionType,
        rng: SeededRNG
    ): Triple<Character, String, String> {
        val world = character.expansion.worldState
        val idx = world.rivals.indexOfFirst { it.id == rivalId }
        if (idx < 0) return Triple(character, "المنافس غير موجود.", "Rival not found.")
        val rival = world.rivals[idx]
        val reqAp = when (action) {
            RivalActionType.PROBE, RivalActionType.BEFRIEND -> ActionPointType.BLUE
            RivalActionType.SABOTAGE -> ActionPointType.RED
        }
        val spent = actionPointEngine.spend(character, reqAp, 1)
            ?: return Triple(
                character,
                "تحتاج إلى ${reqAp.labelAr} للتفاعل مع ${rival.name}.",
                "Requires ${reqAp.labelEn} to interact with ${rival.name}."
            )

        val updatedRivals = world.rivals.toMutableList()
        var nextChar = spent
        val msgAr: String
        val msgEn: String

        when (action) {
            RivalActionType.PROBE -> {
                val relGain = if (rng.nextBoolean(0.6)) 3 else -2
                updatedRivals[idx] = rival.copy(
                    relationWithPlayer = (rival.relationWithPlayer + relGain).coerceIn(-100, 100),
                    recentActions = (rival.recentActions + "تبادلتما جسّ النبض: كشفت نقطة ضعفه (${rival.weaknessAr}).").takeLast(4)
                )
                nextChar = nextChar.copy(
                    stats = nextChar.stats.copy(smarts = nextChar.stats.smarts + 2).clamped(),
                    cultivation = nextChar.cultivation.copy(comprehension = nextChar.cultivation.comprehension + 2)
                )
                msgAr = "راقبت أسلوب ${rival.name} وتأكدت من ضعفه: ${rival.weaknessAr} (+٢ ذكاء، +٢ استيعاب)."
                msgEn = "Studied ${rival.name}'s rhythm and confirmed weakness: ${rival.weaknessEn} (+2 Smarts, +2 Comprehension)."
            }
            RivalActionType.BEFRIEND -> {
                val relGain = 16 + rng.nextInt(0..10)
                val newRel = (rival.relationWithPlayer + relGain).coerceIn(-100, 100)
                val nowAlly = rival.isAllyNow || newRel >= 35
                updatedRivals[idx] = rival.copy(
                    relationWithPlayer = newRel,
                    isAllyNow = nowAlly,
                    recentActions = (rival.recentActions + "تقاربتما في مجلس شاي وتبادلتما أخبار الجيانغهو.").takeLast(4)
                )
                nextChar = nextChar.copy(
                    stats = nextChar.stats.copy(
                        charisma = nextChar.stats.charisma + 2,
                        reputation = nextChar.stats.reputation + 2
                    ).clamped()
                )
                msgAr = if (nowAlly && !rival.isAllyNow) {
                    "تحوّل ${rival.name} من منافس إلى حليف موثوق في جيانغهو! (المودة $newRel)"
                } else {
                    "تحسنت علاقتك مع ${rival.name} (+${relGain} مودة، الإجمالي $newRel)."
                }
                msgEn = if (nowAlly && !rival.isAllyNow) {
                    "${rival.name} became an active Jianghu ally! (Relation $newRel)"
                } else {
                    "Improved relations with ${rival.name} (+$relGain relation, total $newRel)."
                }
            }
            RivalActionType.SABOTAGE -> {
                val relDrop = 22 + rng.nextInt(0..10)
                val newRel = (rival.relationWithPlayer - relDrop).coerceIn(-100, 100)
                val powerLoss = rng.nextInt(4..8)
                updatedRivals[idx] = rival.copy(
                    relationWithPlayer = newRel,
                    isAllyNow = false,
                    injuredDays = rival.injuredDays + 3,
                    powerScore = (rival.powerScore - powerLoss).coerceAtLeast(15),
                    recentActions = (rival.recentActions + "تعرّض لتشويش متعمّد أخّر تقدمه وأضعفه مؤقتاً.").takeLast(4)
                )
                nextChar = nextChar.copy(
                    stats = nextChar.stats.copy(
                        karma = nextChar.stats.karma - 4,
                        wealth = nextChar.stats.wealth + 30L
                    ).clamped()
                )
                msgAr = "عرقلت تحركات ${rival.name} بنجاح (-$powerLoss قوة للمنافس، +٣٠ فضة، عداوة واضحة)."
                msgEn = "Disrupted ${rival.name}'s plans (-$powerLoss rival power, +30 silver)."
            }
        }

        val finalChar = nextChar.copy(
            expansion = nextChar.expansion.copy(
                worldState = world.copy(rivals = updatedRivals)
            )
        )
        return Triple(finalChar, msgAr, msgEn)
    }

    fun createDuelEncounterForRival(rival: AutonomousRival): CombatEncounterInfo {
        return CombatEncounterInfo(
            id = "duel_${rival.id}",
            type = "SECT_ENEMY",
            nameEn = rival.name,
            nameAr = rival.name,
            nameZh = rival.name,
            power = rival.powerScore.coerceAtLeast(25),
            health = (65 + rival.realmOrder * 20).coerceAtLeast(75),
            qi = (30 + rival.realmOrder * 15).coerceAtLeast(35),
            bribeCost = 9999L,
            rewardWealth = (rival.silver / 3L).coerceIn(40L, 250L),
            rewardReputation = 10 + rival.realmOrder * 3
        )
    }

    // =========================================================================
    // GRAND AUCTION HOUSE & ROOT-BOUND ARTIFACT FORGING
    // =========================================================================

    fun ensureAuctionLotsPopulated(character: Character): Character {
        val world = character.expansion.worldState
        if (world.auctionLots.isNotEmpty()) return character
        val day = character.expansion.actionPoints.currentDay.coerceAtLeast(1)
        return character.copy(
            expansion = character.expansion.copy(
                worldState = world.copy(
                    auctionLots = generateRotatingAuctionLots(day),
                    lastAuctionRefreshDay = day
                )
            )
        )
    }

    fun placeAuctionBid(
        character: Character,
        lotId: String,
        bidSilver: Long,
        rng: SeededRNG
    ): Triple<Character, Boolean, String> {
        val world = character.expansion.worldState
        val idx = world.auctionLots.indexOfFirst { it.id == lotId }
        if (idx < 0) return Triple(character, false, "المعروض غير موجود في المزاد.")
        val lot = world.auctionLots[idx]
        if (lot.settled) return Triple(character, false, "تم حسم هذا المزاد بالفعل.")

        val minRequired = if (lot.isPlayerWinning || lot.highestBidderName != null) {
            lot.currentBidSilver + 15L
        } else {
            lot.startingBidSilver
        }
        val effectiveBid = bidSilver.coerceAtLeast(minRequired)
        val escrowRefund = if (lot.isPlayerWinning) lot.currentBidSilver else 0L
        val netAdditionalCost = effectiveBid - escrowRefund
        if (character.stats.wealth < netAdditionalCost) {
            return Triple(character, false, "تحتاج $netAdditionalCost فضة إضافية للمزايدة على «${lot.titleAr}».")
        }

        val lots = world.auctionLots.toMutableList()
        // Instant Buyout if >= buyoutSilver
        if (effectiveBid >= lot.buyoutSilver) {
            val paidCost = lot.buyoutSilver - escrowRefund
            if (character.stats.wealth < paidCost) {
                return Triple(character, false, "تحتاج $paidCost فضة إضافية للشراء الفوري.")
            }
            lots[idx] = lot.copy(
                currentBidSilver = lot.buyoutSilver,
                highestBidderName = character.name,
                isPlayerWinning = true,
                settled = true
            )
            var nextChar = character.copy(
                stats = character.stats.copy(wealth = character.stats.wealth - paidCost).clamped(),
                expansion = character.expansion.copy(
                    worldState = world.copy(auctionLots = lots)
                )
            )
            nextChar = grantAuctionLotReward(nextChar, lot, lot.buyoutSilver)
            return Triple(nextChar, true, "اشتريت «${lot.titleAr}» فورياً مقابل ${lot.buyoutSilver} فضة!")
        }

        // Autonomous rival counter-bid check
        val competingRival = world.rivals.firstOrNull {
            it.silver >= effectiveBid + 20L && effectiveBid + 20L < lot.buyoutSilver
        }
        val rivalWillContest = competingRival != null && rng.nextBoolean(
            when (competingRival.archetype) {
                "PATIENT_OPPORTUNIST" -> 0.50
                "NOBLE_RESOURCEFUL" -> 0.55
                else -> 0.32
            }
        )

        if (rivalWillContest && competingRival != null) {
            val counterBid = (effectiveBid + rng.nextInt(15..30)).coerceAtMost(lot.buyoutSilver - 10L)
            lots[idx] = lot.copy(
                currentBidSilver = counterBid,
                highestBidderName = competingRival.name,
                isPlayerWinning = false
            )
            // Refund any prior player escrow since rival took the lead
            val refundedChar = character.copy(
                stats = character.stats.copy(wealth = character.stats.wealth + escrowRefund).clamped(),
                expansion = character.expansion.copy(
                    worldState = world.copy(auctionLots = lots)
                )
            )
            return Triple(
                refundedChar,
                false,
                "نافسك «${competingRival.name}» ورفع المزايدة على «${lot.titleAr}» إلى $counterBid فضة!"
            )
        }

        // Player holds the leading bid (escrowed)
        lots[idx] = lot.copy(
            currentBidSilver = effectiveBid,
            highestBidderName = character.name,
            isPlayerWinning = true
        )
        val nextChar = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - netAdditionalCost).clamped(),
            expansion = character.expansion.copy(
                worldState = world.copy(auctionLots = lots)
            )
        )
        return Triple(
            nextChar,
            true,
            "تصدّرت المزايدة على «${lot.titleAr}» بمبلغ $effectiveBid فضة (تُحسم عند إغلاق المزاد)."
        )
    }

    private fun grantAuctionLotReward(character: Character, lot: AuctionLot, paidSilver: Long): Character {
        var updated = character
        lot.rewardFragmentManualId?.let { mId ->
            updated = grantNextMissingFragment(updated, mId)
        }
        lot.rewardResourceId?.let { resId ->
            val res = updated.expansion.specialResources.toMutableMap()
            res[resId] = (res[resId] ?: 0) + 1
            updated = updated.copy(expansion = updated.expansion.copy(specialResources = res))
        }
        val wNameEn = lot.rewardWeaponNameEn
        val wNameAr = lot.rewardWeaponNameAr
        val wQual = lot.rewardWeaponQuality
        if (wNameEn != null && wNameAr != null && wQual != null) {
            val keepTemper = updated.equipment.weaponTemperLevel
            updated = updated.copy(
                equipment = updated.equipment.copy(
                    weaponNameEn = wNameEn,
                    weaponNameAr = wNameAr,
                    weaponNameZh = wNameEn,
                    weaponQuality = wQual,
                    weaponElement = lot.rewardWeaponElement ?: updated.equipment.weaponElement,
                    weaponTemperLevel = keepTemper
                )
            )
        }
        lot.rewardPillId?.let { pillId ->
            val inv = updated.inventory.toMutableList()
            val idx = inv.indexOfFirst { it.id == pillId }
            if (idx >= 0) inv[idx] = inv[idx].copy(quantity = inv[idx].quantity + 1)
            else inv.add(
                InventoryItem(
                    id = pillId,
                    nameEn = lot.titleEn,
                    nameAr = lot.titleAr,
                    nameZh = lot.titleEn,
                    type = "pill",
                    quantity = 1,
                    value = paidSilver
                )
            )
            updated = updated.copy(inventory = inv)
        }
        val log = LifeLogEntry(
            age = updated.currentAge,
            textEn = "Won Grand Auction lot '${lot.titleEn}' for $paidSilver silver.",
            textAr = "فزت في دار المزادات بـ «${lot.titleAr}» مقابل $paidSilver فضة.",
            textZh = "在拍卖行拍得「${lot.titleEn}」。",
            isMilestone = true
        )
        return updated.copy(lifeLog = (listOf(log) + updated.lifeLog).take(120))
    }

    fun temperEquipment(
        character: Character,
        isArmor: Boolean,
        useSpiritStone: Boolean = false
    ): Triple<Character, Boolean, String> {
        val currentLevel = if (isArmor) character.equipment.armorTemperLevel else character.equipment.weaponTemperLevel
        if (currentLevel >= 10) {
            return Triple(
                character,
                false,
                if (isArmor) "وصل الرداء إلى أقصى درجة صقل (+١٠)." else "وصل السلاح إلى أقصى درجة صقل (+١٠)."
            )
        }
        val silverCost = 35L + currentLevel * 20L
        if (character.stats.wealth < silverCost) {
            return Triple(character, false, "تحتاج $silverCost فضة لصقل العتاد في الكور.")
        }
        if (useSpiritStone && character.expansion.spiritStones < 1L) {
            return Triple(character, false, "تحتاج حجراً روحياً واحداً للصقل المضاعف.")
        }
        val gain = if (useSpiritStone) 2 else 1
        val newLevel = (currentLevel + gain).coerceAtMost(10)
        val nextEq = if (isArmor) {
            val nextQual = if (newLevel >= 5 && character.equipment.armorQuality == EquipmentQuality.COMMON) {
                EquipmentQuality.UNCOMMON
            } else character.equipment.armorQuality
            character.equipment.copy(armorTemperLevel = newLevel, armorQuality = nextQual)
        } else {
            val nextQual = if (newLevel >= 5 && character.equipment.weaponQuality == EquipmentQuality.COMMON) {
                EquipmentQuality.UNCOMMON
            } else character.equipment.weaponQuality
            character.equipment.copy(weaponTemperLevel = newLevel, weaponQuality = nextQual)
        }
        val nextChar = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - silverCost).clamped(),
            equipment = nextEq,
            expansion = character.expansion.copy(
                spiritStones = character.expansion.spiritStones - if (useSpiritStone) 1L else 0L
            )
        )
        val targetLabel = if (isArmor) "الدرع" else "السلاح"
        return Triple(
            nextChar,
            true,
            "تم صقل $targetLabel إلى +$newLevel (-$silverCost فضة${if (useSpiritStone) "، -١ حجر روحي" else ""})!"
        )
    }

    fun bindWeaponToRoot(character: Character): Triple<Character, Boolean, String> {
        if (!birthDestinyEngine.hasSpiritualRoot(character)) {
            return Triple(character, false, "ربط السلاح بالعنصر يتطلب امتلاك جذر روحي مفتوح أولاً.")
        }
        val root = birthDestinyEngine.effectiveRootProfile(character)
        val targetElement = root.elements.firstOrNull()
            ?: return Triple(character, false, "جذرك لا يملك عنصراً روحياً واضحاً للربط.")
        if (character.equipment.weaponElement == targetElement) {
            return Triple(character, false, "سلاحك متناغم بالفعل مع عنصر ${targetElement.labelAr}.")
        }
        val silverCost = 60L
        if (character.stats.wealth < silverCost || character.expansion.spiritStones < 1L) {
            return Triple(character, false, "يتطلب ربط السلاح بالجذر ٦٠ فضة وحجراً روحياً واحداً.")
        }
        val upgradedQuality = if (character.equipment.weaponQuality == EquipmentQuality.COMMON) {
            EquipmentQuality.UNCOMMON
        } else character.equipment.weaponQuality

        val nextChar = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - silverCost).clamped(),
            equipment = character.equipment.copy(
                weaponElement = targetElement,
                weaponQuality = upgradedQuality
            ),
            expansion = character.expansion.copy(
                spiritStones = character.expansion.spiritStones - 1L
            )
        )
        return Triple(
            nextChar,
            true,
            "اندمجت شرارة ${targetElement.labelAr} في سلاحك! (+١٠٪ تناغم قتالي مع جذرك)"
        )
    }

    fun buyAndEquipEquipment(character: Character, specId: String): Triple<Character, Boolean, String> {
        val spec = EquipmentCatalog.byId(specId)
            ?: return Triple(character, false, "العتاد المطلوب غير متوفر.")
        if (character.cultivation.realm.order < spec.minRealmOrder) {
            return Triple(
                character,
                false,
                "تجهيز «${spec.nameAr}» يتطلب بلوغ رتبة الزراعة ${spec.minRealmOrder}+ على الأقل."
            )
        }
        if (character.stats.wealth < spec.silverCost || character.expansion.spiritStones < spec.spiritStoneCost) {
            return Triple(
                character,
                false,
                "التكلفة المطلوبة: ${spec.silverCost} فضة${if (spec.spiritStoneCost > 0) " و${spec.spiritStoneCost} حجر روحي" else ""}."
            )
        }
        val nextEq = when (spec.slot) {
            EquipmentSlot.WEAPON -> character.equipment.copy(
                weaponNameEn = spec.nameEn,
                weaponNameAr = spec.nameAr,
                weaponNameZh = spec.nameZh,
                weaponQuality = spec.quality,
                weaponElement = spec.element ?: character.equipment.weaponElement
            )
            EquipmentSlot.ARMOR -> character.equipment.copy(
                armorNameEn = spec.nameEn,
                armorNameAr = spec.nameAr,
                armorNameZh = spec.nameZh,
                armorQuality = spec.quality
            )
        }
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Equipped ${spec.nameEn} (${spec.quality.labelEn}).",
            textAr = "اقتنيت وجهّزت «${spec.nameAr}» (${spec.quality.labelAr}).",
            textZh = "装备了「${spec.nameZh}」。",
            isMilestone = spec.quality.ordinal >= EquipmentQuality.LEGENDARY.ordinal
        )
        val nextChar = character.copy(
            stats = character.stats.copy(wealth = character.stats.wealth - spec.silverCost).clamped(),
            equipment = nextEq,
            expansion = character.expansion.copy(
                spiritStones = (character.expansion.spiritStones - spec.spiritStoneCost).coerceAtLeast(0L)
            ),
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        )
        return Triple(nextChar, true, "تم اقتناء وتجهيز «${spec.nameAr}» بنجاح!")
    }
}
