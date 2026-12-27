package com.example.domain.engine

import com.example.data.model.Achievement
import com.example.data.model.AppLanguage
import com.example.data.model.BloodlineRecord
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.InheritanceSummary
import com.example.data.model.InnateTalentId
import com.example.data.model.LegacyPointsBreakdown
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.RootCategory
import com.example.data.model.Stage
import com.example.data.model.Stats
import com.example.data.model.Trait

class LegacyAndGossipEngine {

    fun evaluateAchievements(character: Character): Character {
        val unlocked = character.achievements.toMutableList()
        fun unlock(id: String, en: String, ar: String, zh: String) {
            if (unlocked.none { it.id == id }) {
                unlocked.add(Achievement(id, en, ar, zh, character.currentAge))
            }
        }

        if ("first_qi_felt" in character.flags || character.stats.qi >= 20) {
            unlock("ach_first_breath", "First Breath", "النفس الأول", "初感气机")
        }
        if (character.cultivation.realm.order >= 2) {
            unlock("ach_breakthrough", "Mortal Breakthrough", "الاختراق الأول", "破境入气")
        }
        if (character.cultivation.realm.order >= 5) {
            unlock("ach_origin", "Origin Cultivator", "زارع الأصل", "踏入元道")
        }
        if (character.sectId != null) {
            unlock("ach_sect", "Sect Initiate", "منتسب لطائفة", "拜入宗门")
        }
        if (character.sectRankIndex >= 4) {
            unlock("ach_sect_master", "Sect Leader", "زعيم الطائفة", "一派掌门")
        }
        if (character.stats.reputation >= 60) {
            unlock("ach_legendary", "Jianghu Legend", "أسطورة الجيانغهو", "威震江湖")
        }
        if (character.generation >= 2) {
            unlock("ach_bloodline", "Unbroken Bloodline", "سلالة متصلة", "血脉相承")
        }
        if (character.stats.wealth >= 2000L) {
            unlock("ach_tycoon", "Jade Merchant", "تاجر اليشم الثري", "富甲一方")
        }
        return character.copy(achievements = unlocked)
    }

    fun calculateRibbons(character: Character): List<String> {
        val ribbons = mutableListOf<String>()
        if (character.cultivation.realm.order >= 3 || character.stats.qi >= 70) ribbons.add("Martial Master")
        if (character.stats.smarts >= 75) ribbons.add("Grand Scholar")
        if (character.stats.wealth >= 2000L) ribbons.add("Wealthy Magnate")
        if (character.stats.karma >= 40 && character.stats.reputation >= 40) ribbons.add("Righteous Xia")
        if (character.stats.karma <= -35) ribbons.add("Shadow Villain")
        if (character.relationships.count { it.meter >= 50 } >= 3) ribbons.add("Beloved")
        if (character.currentAge >= 80) ribbons.add("Long-Lived")
        if (character.currentAge < 25) ribbons.add("Tragic Youth")
        if (ribbons.isEmpty()) ribbons.add("Wanderer")
        return ribbons
    }

    fun calculateLegacyBreakdown(character: Character): LegacyPointsBreakdown {
        val realmPoints = character.cultivation.realm.order * 35 + character.cultivation.rank * 3
        val bodyPoints = character.expansion.bodyTempering.realmOrder * 18
        val gatesPoints = character.expansion.bodyTempering.openedGates.size * 22
        val soulPoints = character.expansion.soul.rank * 16
        val techniquesAndManualsPoints = (character.techniques.size * 4) + (character.expansion.learnedManuals.size * 6)
        val ageAndLifePoints = (character.currentAge / 2) + (character.stats.reputation.coerceAtLeast(0) / 4)
        val achievementPoints = (character.achievements.size * 15) + (character.sectRankIndex * 10)
        val destinyBonusPoints =
            (if (character.expansion.specialPhysique != null) 25 else 0) +
                (if (character.expansion.rootProfile.category == RootCategory.SPECIAL_CRAFTED) 35 else 0)
        val total = maxOf(
            15,
            realmPoints + bodyPoints + gatesPoints + soulPoints +
                techniquesAndManualsPoints + ageAndLifePoints + achievementPoints + destinyBonusPoints
        )
        return LegacyPointsBreakdown(
            realmPoints = realmPoints,
            bodyPoints = bodyPoints,
            gatesPoints = gatesPoints,
            soulPoints = soulPoints,
            techniquesAndManualsPoints = techniquesAndManualsPoints,
            ageAndLifePoints = ageAndLifePoints,
            achievementPoints = achievementPoints,
            destinyBonusPoints = destinyBonusPoints,
            totalPoints = total
        )
    }

    fun calculateInheritance(character: Character): InheritanceSummary {
        val exemption = 1000L
        val taxableWealth = (character.stats.wealth - exemption).coerceAtLeast(0L)
        val wealthTax = (taxableWealth * 0.30).toLong()
        val netWealth = (character.stats.wealth - wealthTax).coerceAtLeast(0L)

        val propertyTax = (character.propertyValue * 0.20).toLong()
        val netProperty = (character.propertyValue - propertyTax).coerceAtLeast(0L)

        return InheritanceSummary(
            grossWealth = character.stats.wealth,
            wealthTax = wealthTax,
            netWealth = netWealth,
            grossProperty = character.propertyValue,
            propertyTax = propertyTax,
            netProperty = netProperty,
            inheritedReputation = (character.stats.reputation * 0.5).toInt(),
            inheritedTechniquesCount = character.techniques.size
        )
    }

    fun createHeirCharacter(
        parent: Character,
        heirRel: NpcRelationship,
        lang: AppLanguage,
        rng: SeededRNG
    ): Character {
        val summary = calculateInheritance(parent)
        val newGen = parent.generation + 1
        val heirSeed = SeededRNG.generateLifeSeed(heirRel.name, heirRel.gender, parent.birthYear + parent.currentAge - heirRel.age, heirRel.traits) + newGen

        val inheritedTraits = parent.traits.take(1)
        val randomTrait = Trait.entries[rng.nextInt(0 until Trait.entries.size)]
        val heirTraits = (inheritedTraits + heirRel.traits + randomTrait).distinct().take(3)

        val realms = Realm.entries
        val parentRealmIdx = realms.indexOf(parent.cultivation.realm)
        val heirRealm = realms[(parentRealmIdx - 1).coerceAtLeast(0)]

        val reshapedRels = mutableListOf<NpcRelationship>()
        parent.relationships.forEach { rel ->
            when {
                rel.npcId == heirRel.npcId -> Unit
                rel.type == RelationshipType.SPOUSE -> {
                    reshapedRels.add(rel.copy(type = RelationshipType.PARENT, meter = 75))
                }
                rel.type == RelationshipType.CHILD -> {
                    reshapedRels.add(rel.copy(type = RelationshipType.SIBLING, meter = 50))
                }
            }
        }

        val inheritedTechs = parent.techniques.map {
            it.copy(proficiency = (it.proficiency / 2).coerceAtLeast(5))
        }

        val bloodlineEntry = BloodlineRecord(
            generation = parent.generation,
            name = parent.name,
            birthYear = parent.birthYear,
            deathYear = parent.birthYear + parent.currentAge,
            realmLabel = parent.cultivation.displayName(lang),
            ribbon = calculateRibbons(parent).firstOrNull() ?: "Wanderer"
        )

        val startAge = heirRel.age.coerceAtLeast(12)
        val log = LifeLogEntry(
            age = startAge,
            textEn = "Inherited the bloodline from ${parent.name} (Generation $newGen).",
            textAr = "ورثت السلالة عن ${parent.name} (الجيل $newGen).",
            textZh = "承继${parent.name}之血脉（第${newGen}代）。",
            isMilestone = true
        )

        return Character(
            id = "char_${System.currentTimeMillis()}_${rng.nextInt(100..999)}",
            name = heirRel.name,
            gender = heirRel.gender,
            birthYear = parent.birthYear + parent.currentAge - startAge,
            currentAge = startAge,
            maxAge = rng.nextInt(76..96),
            seed = heirSeed,
            generation = newGen,
            heirOf = parent.id,
            stats = Stats(
                qi = (parent.stats.qi / 2).coerceIn(15, 60),
                health = 88,
                smarts = rng.nextInt(45..75),
                looks = rng.nextInt(40..75),
                reputation = summary.inheritedReputation,
                karma = 0,
                wealth = summary.netWealth,
                charisma = rng.nextInt(40..70)
            ),
            traits = heirTraits,
            cultivation = Cultivation(
                dao = heirRealm.dao,
                realm = heirRealm,
                stage = Stage.EARLY,
                rank = 1,
                progress = 10,
                qiPool = 55,
                qiCurrent = 55
            ),
            location = parent.location,
            sectId = heirRel.sectId,
            relationships = reshapedRels,
            techniques = inheritedTechs,
            inventory = parent.inventory,
            equipment = parent.equipment,
            debt = (parent.debt * 0.5).toLong(),
            propertyValue = summary.netProperty,
            achievements = parent.achievements,
            bloodlineHistory = parent.bloodlineHistory + bloodlineEntry,
            lifeLog = listOf(log),
            expansion = parent.expansion.copy(
                innateTalentIds = heirTraits.map { InnateTalentId.fromTrait(it) }.distinct().take(3),
                legacyClaimed = false,
                // Per-life AI reset: agents/consequences/director start
                // fresh, sects + diplomacy + grave deeds + recent
                // chronicle carry over, audience reputation halves.
                // The parent's pending queue does not follow the heir.
                pendingEvents = emptyList(),
                ai = AiCoreEngine.heirAi(parent.expansion.ai, startAge)
            )
        )
    }

    fun generateGossipFromAction(
        character: Character,
        summaryEn: String,
        summaryAr: String,
        summaryZh: String,
        isPositive: Boolean,
        rng: SeededRNG
    ): GossipItem {
        val typeRoll = rng.nextDouble()
        val type = when {
            typeRoll < 0.45 -> GossipType.TRUE
            typeRoll < 0.70 -> GossipType.EXAGGERATED
            typeRoll < 0.88 -> GossipType.MIXED
            else -> GossipType.FALSE
        }
        val spread = rng.nextInt(1..4) * (if (rng.nextBoolean(0.6)) 2 else 1)
        val distortedEn = when (type) {
            GossipType.EXAGGERATED -> "Rumors say ${character.name} shook the province: $summaryEn"
            GossipType.FALSE -> "Taverns whisper wild tales about ${character.name} in ${character.location.cityEn}."
            GossipType.MIXED -> "Half-truths circulate in ${character.location.cityEn}: $summaryEn"
            GossipType.TRUE -> "${character.name} in ${character.location.cityEn}: $summaryEn"
        }
        val distortedAr = when (type) {
            GossipType.EXAGGERATED -> "تقول الإشاعات إن ${character.name} هزّ المقاطعة: $summaryAr"
            GossipType.FALSE -> "تهامس المرتادون بقصة ملفقة عن ${character.name} في ${character.location.cityAr}."
            GossipType.MIXED -> "أنصاف حقائق تنتشر في ${character.location.cityAr}: $summaryAr"
            GossipType.TRUE -> "${character.name} في ${character.location.cityAr}: $summaryAr"
        }
        val distortedZh = when (type) {
            GossipType.EXAGGERATED -> "江湖盛传${character.name}惊动四方：$summaryZh"
            GossipType.FALSE -> "${character.location.cityZh}酒肆流传着关于${character.name}的捕风捉影。"
            GossipType.MIXED -> "${character.location.cityZh}风闻真假掺半：$summaryZh"
            GossipType.TRUE -> "${character.name}于${character.location.cityZh}：$summaryZh"
        }

        return GossipItem(
            id = "gossip_${character.id}_${character.currentAge}_${rng.nextInt(1000..99999)}",
            characterId = character.id,
            contentEn = distortedEn,
            contentAr = distortedAr,
            contentZh = distortedZh,
            type = type,
            sentiment = if (isPositive) GossipSentiment.POSITIVE else GossipSentiment.NEGATIVE,
            originCity = character.location.cityEn,
            spreadCount = spread,
            createdAge = character.currentAge
        )
    }

    fun propagateGossip(list: List<GossipItem>, rng: SeededRNG): List<GossipItem> =
        list.map { item ->
            if (rng.nextBoolean(0.60)) {
                val nextType = if (rng.nextBoolean(0.20) && item.type == GossipType.TRUE) GossipType.EXAGGERATED else item.type
                item.copy(spreadCount = (item.spreadCount + rng.nextInt(1..3)).coerceAtMost(99), type = nextType)
            } else item
        }
}
