package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.InteractionAction
import com.example.data.model.InteractionRecord
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcGoal
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.Trait

class RelationshipEngine {

    fun applyInteraction(
        character: Character,
        npcId: String,
        action: InteractionAction
    ): Character {
        val rels = character.relationships.toMutableList()
        val idx = rels.indexOfFirst { it.npcId == npcId }
        if (idx < 0) return character
        val rel = rels[idx]

        var wealthDelta = 0L
        var qiDelta = 0
        var karmaDelta = 0
        var charismaDelta = 0

        val (delta, sumEn, sumAr, sumZh) = when (action) {
            is InteractionAction.SpendTime -> {
                val d = 5 * (action.amount / 10).coerceAtLeast(1)
                Triple(d, "Spent quality time together", "قضيتما وقتاً طيباً معاً").let {
                    Quad(d, it.second, it.third, "共度了一段惬意时光")
                }
            }
            is InteractionAction.Gift -> {
                if (character.stats.wealth < action.value) return character
                wealthDelta = -action.value
                val d = (action.value / 10).toInt().coerceIn(5, 20)
                Quad(d, "Gave a thoughtful gift", "قدمت هدية قيّمة", "赠送了心意厚礼")
            }
            is InteractionAction.Compliment -> {
                charismaDelta = 1
                Quad(4, "Exchanged warm compliments", "تبادلتما كلمات المديح", "言辞称赞拉近关系")
            }
            is InteractionAction.Argue -> {
                val d = -(action.severity * 5)
                Quad(d, "Had a heated argument", "وقع جدال حاد بينكما", "发生了激烈争执")
            }
            is InteractionAction.Apologize -> {
                val d = if (action.wasWronged || rel.meter < 0) 10 else 3
                karmaDelta = 1
                Quad(d, "Offered a sincere apology", "قدمت اعتذاراً صادقاً", "诚恳赔礼致歉")
            }
            is InteractionAction.Betray -> {
                karmaDelta = -20
                Quad(-50, "Betrayed their trust", "خنت ثقتهم بالكامل", "背信弃义反目成仇")
            }
            is InteractionAction.Save -> {
                karmaDelta = 12
                Quad(30, "Saved them from peril", "أنقذتهم من خطر محدق", "救命之恩铭记于心")
            }
            is InteractionAction.Teach -> {
                qiDelta = -2
                Quad(8, "Taught ${action.techniqueName}", "علّمته ${action.techniqueName}", "传授了${action.techniqueName}")
            }
            is InteractionAction.Learn -> {
                Quad(6, "Learned ${action.techniqueName}", "تعلّمت منه ${action.techniqueName}", "请教学习了${action.techniqueName}")
            }
            is InteractionAction.Marry -> {
                Quad(20, "Exchanged wedding vows", "عقدتما قرانكما في حفل بهيج", "喜结连理共度余生")
            }
            is InteractionAction.Divorce -> {
                karmaDelta = -4
                Quad(-40, "Ended the marriage", "تم الانفصال وإنهاء الزواج", "劳燕分飞解除婚约")
            }
            is InteractionAction.ExplainGossip -> {
                charismaDelta = 1
                Quad(7, "Clarified rumors directly", "وضّحت حقيقة الشائعات مباشرة", "当面澄清谣言消除误会")
            }
        }

        val newMeter = (rel.meter + delta).coerceIn(-100, 100)
        val newType = when {
            action is InteractionAction.Divorce -> RelationshipType.ACQUAINTANCE
            rel.type in listOf(RelationshipType.PARENT, RelationshipType.SIBLING, RelationshipType.CHILD, RelationshipType.SPOUSE, RelationshipType.FAMILY) -> rel.type
            action is InteractionAction.Marry -> RelationshipType.SPOUSE
            newMeter <= -50 -> RelationshipType.ENEMY
            newMeter <= -15 && rel.type == RelationshipType.FRIEND -> RelationshipType.RIVAL
            else -> rel.type
        }
        val newCourtship = if (rel.type == RelationshipType.LOVER && delta > 0) {
            (rel.courtshipProgress + delta).coerceIn(0, 100)
        } else rel.courtshipProgress

        val record = InteractionRecord(character.currentAge, sumEn, sumAr, sumZh, delta)
        rels[idx] = rel.copy(
            meter = newMeter,
            type = newType,
            courtshipProgress = newCourtship,
            lastInteractionAge = character.currentAge,
            neglectedYears = 0,
            history = (listOf(record) + rel.history).take(20)
        )

        val newStats = character.stats.copy(
            wealth = character.stats.wealth + wealthDelta,
            qi = character.stats.qi + qiDelta,
            karma = character.stats.karma + karmaDelta,
            charisma = character.stats.charisma + charismaDelta
        ).clamped()

        val updated = character.copy(stats = newStats, relationships = rels)
        // Phase 2 AI hooks: a marriage formed / ended through the plain
        // interaction path must reach the family layer exactly like the
        // proposal path below. No caller RNG here, so derive a
        // deterministic stream from the life seed + age + action counter
        // (same addressing as DeterministicStreams users elsewhere).
        return when {
            action is InteractionAction.Marry &&
                rel.type != RelationshipType.SPOUSE &&
                newType == RelationshipType.SPOUSE ->
                MarriageAndHeirEngine.onMarriage(
                    updated, npcId,
                    DeterministicStreams.forAction(
                        seed = character.seed,
                        age = character.currentAge,
                        counter = character.expansion.actionCounter,
                        stream = "ai-marriage-$npcId"
                    )
                )
            action is InteractionAction.Divorce &&
                rel.type == RelationshipType.SPOUSE ->
                MarriageAndHeirEngine.onDivorce(updated, npcId)
            else -> updated
        }
    }

    fun proposeMarriage(character: Character, npcId: String, rng: SeededRNG): Pair<Character, Boolean> {
        val rels = character.relationships.toMutableList()
        val idx = rels.indexOfFirst { it.npcId == npcId }
        if (idx < 0 || character.currentAge < 18 || character.stats.wealth < 500) {
            return character to false
        }
        val rel = rels[idx]
        if (rel.meter < 50 || rel.courtshipProgress < 60) return character to false

        val chance = ((rel.meter / 100.0) * 0.45 +
            (character.stats.wealth.coerceAtMost(2000L) / 2000.0) * 0.25 +
            (character.stats.looks / 100.0) * 0.30).coerceIn(0.25, 0.96)

        val accepted = rng.nextBoolean(chance)
        return if (accepted) {
            val weddingCost = 500L
            rels[idx] = rel.copy(
                type = RelationshipType.SPOUSE,
                meter = (rel.meter + 20).coerceIn(-100, 100),
                isEngaged = true,
                lastInteractionAge = character.currentAge
            )
            val newStats = character.stats.copy(
                wealth = character.stats.wealth - weddingCost,
                reputation = character.stats.reputation + 10
            ).clamped()
            val log = LifeLogEntry(
                age = character.currentAge,
                textEn = "Married ${rel.name} in a joyful crimson ceremony.",
                textAr = "تزوجت من ${rel.name} في حفل زفاف قرمزي بهيج.",
                textZh = "与${rel.name}喜结连理，大宴宾客。",
                isMilestone = true
            )
            // Phase 2: family alliance hook. Fork only — the caller's
            // stream (already drawn for the acceptance roll) is not
            // advanced further, so existing lives replay identically.
            MarriageAndHeirEngine.onMarriage(
                character.copy(
                    stats = newStats,
                    relationships = rels,
                    lifeLog = (listOf(log) + character.lifeLog).take(120)
                ),
                npcId,
                rng.fork("ai-marriage-$npcId-${character.currentAge}")
            ) to true
        } else {
            rels[idx] = rel.copy(meter = (rel.meter - 10).coerceIn(-100, 100))
            character.copy(relationships = rels) to false
        }
    }

    fun tryHaveChild(character: Character, rng: SeededRNG): Pair<Character, NpcRelationship?> {
        val spouse = character.relationships.firstOrNull { it.type == RelationshipType.SPOUSE && it.isAlive }
            ?: return character to null
        if (character.currentAge < 18 || character.currentAge > 55) return character to null
        // Phase 2 cap: at most six living children (kin slots in the NPC
        // roster are reserved for SPOUSE/CHILD up to the same bound).
        if (character.relationships.count {
                it.type == RelationshipType.CHILD && it.isAlive
            } >= MAX_CHILDREN
        ) return character to null

        val gender = if (rng.nextBoolean(0.5)) Gender.MALE else Gender.FEMALE
        val childNames = if (gender == Gender.MALE) {
            listOf("Lin Xuan", "Chen Hao", "Zhao Feng", "Yang Ming", "Gu Yan")
        } else {
            listOf("Lin Xue", "Su Yao", "Shen Qing", "Bai Mei", "Ye Rou")
        }
        val childName = childNames[rng.nextInt(0 until childNames.size)]

        val parentTraits = character.traits
        val inheritedTraits = if (parentTraits.isNotEmpty()) {
            listOf(parentTraits[rng.nextInt(0 until parentTraits.size)])
        } else emptyList()
        val extraTrait = Trait.entries[rng.nextInt(0 until Trait.entries.size)]
        val childTraits = (inheritedTraits + extraTrait).distinct()

        val realms = Realm.entries
        val pIdx = realms.indexOf(character.cultivation.realm)
        val childPotential = realms[(pIdx - 1).coerceAtLeast(0)]

        val child = NpcRelationship(
            npcId = "child_${rng.nextInt(10000..999999)}",
            name = childName,
            gender = gender,
            age = 0,
            type = RelationshipType.CHILD,
            meter = 85,
            isAlive = true,
            lastInteractionAge = character.currentAge,
            traits = childTraits,
            cultivationRealm = childPotential
        )
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Welcomed your child $childName into the world!",
            textAr = "رُزقت بمولودك $childName إلى هذا العالم!",
            textZh = "喜得子嗣$childName！",
            isMilestone = true
        )
        // Phase 2: KinLink / heir hook (fork only, see proposeMarriage).
        return MarriageAndHeirEngine.onChildBorn(
            character.copy(
                relationships = character.relationships + child,
                lifeLog = (listOf(log) + character.lifeLog).take(120)
            ),
            child.npcId,
            spouse.npcId,
            rng.fork("ai-child-${child.npcId}-${character.currentAge}")
        ) to child
    }

    fun sendChildToSect(character: Character, childId: String, sectId: String): Character {
        val rels = character.relationships.toMutableList()
        val idx = rels.indexOfFirst { it.npcId == childId && it.type == RelationshipType.CHILD && it.age >= 12 }
        if (idx < 0) return character
        val child = rels[idx]
        rels[idx] = child.copy(
            sectId = sectId,
            meter = (child.meter + 10).coerceAtMost(100),
            lastInteractionAge = character.currentAge
        )
        val log = LifeLogEntry(
            age = character.currentAge,
            textEn = "Sent ${child.name} to cultivate in a martial sect.",
            textAr = "أرسلت ${child.name} للتدرب والزراعة في طائفة قتالية.",
            textZh = "将${child.name}送入名门正派习武修行。",
            isMilestone = true
        )
        return character.copy(
            relationships = rels,
            lifeLog = (listOf(log) + character.lifeLog).take(120)
        )
    }

    fun advanceYearForNpcs(character: Character, rng: SeededRNG): Character {
        val newAge = character.currentAge + 1
        val logs = mutableListOf<LifeLogEntry>()
        var bonusWealth = 0L
        var bonusComprehension = 0
        var bonusHealth = 0

        val updatedRels = character.relationships.map { rel ->
            if (!rel.isAlive) return@map rel
            val aged = rel.age + 1
            val yearsSince = newAge - rel.lastInteractionAge
            // GDD v2.0 decay rates per relationship type
            val decayRate = when (rel.type) {
                RelationshipType.FAMILY, RelationshipType.PARENT, RelationshipType.CHILD, RelationshipType.SIBLING -> 0.5
                RelationshipType.MASTER -> 0.3
                RelationshipType.FRIEND -> 1.0
                RelationshipType.LOVER, RelationshipType.SPOUSE -> 0.8
                RelationshipType.RIVAL -> 0.2
                RelationshipType.ENEMY -> 0.1
                RelationshipType.ACQUAINTANCE, RelationshipType.DISCIPLE -> 2.0
            }
            val decayAmount = if (yearsSince >= 2) {
                val base = decayRate.toInt()
                val fractional = decayRate - base
                base + if (fractional > 0.0 && rng.nextBoolean(fractional)) 1 else 0
            } else 0
            val decayedMeter = (rel.meter - decayAmount).coerceIn(-100, 100)

            val neglected = if (rel.type == RelationshipType.CHILD && yearsSince >= 3) rel.neglectedYears + 1 else 0
            val deathChance = when {
                aged >= 85 -> 0.40
                aged >= 72 -> 0.15
                aged >= 55 -> 0.03
                else -> 0.005
            }
            val died = rng.nextBoolean(deathChance)
            if (died) {
                logs.add(
                    LifeLogEntry(
                        age = newAge,
                        textEn = "${rel.name} (${rel.type.labelEn}) passed away at age $aged.",
                        textAr = "توفي ${rel.name} (${rel.type.labelAr}) عن عمر $aged عاماً.",
                        textZh = "${rel.name}（${rel.type.labelZh}）于${aged}岁仙逝。",
                        isMilestone = true
                    )
                )
            }

            // NPC Cultivation progression (sect members or cultivation goal)
            val realms = Realm.entries
            val curRealmIdx = realms.indexOf(rel.cultivationRealm)
            val nextRealm = if (!died && (rel.sectId != null || rel.goal == NpcGoal.CULTIVATION.name) && curRealmIdx < realms.lastIndex && rng.nextBoolean(0.08)) {
                realms[curRealmIdx + 1]
            } else rel.cultivationRealm

            // Goal-based NPC AI autonomous actions
            val updatedGoal = when {
                rel.type == RelationshipType.ENEMY -> NpcGoal.REVENGE.name
                rel.type == RelationshipType.MASTER -> NpcGoal.CULTIVATION.name
                rel.goal.isBlank() -> NpcGoal.entries[rng.nextInt(0 until NpcGoal.entries.size)].name
                else -> rel.goal
            }
            val nextHistory = rel.history.toMutableList()
            if (!died && aged >= 14) {
                when {
                    rel.type == RelationshipType.ENEMY && rng.nextBoolean(0.22) -> {
                        bonusHealth -= 4
                        val rec = InteractionRecord(newAge, "Enemy plotted harassment against you", "دبّر عدوك مكيدة ضدك", "宿敌暗中滋事寻衅", -5)
                        nextHistory.add(0, rec)
                        logs.add(
                            LifeLogEntry(
                                age = newAge,
                                textEn = "Your enemy ${rel.name} spread hostility in the Jianghu (-4 Health).",
                                textAr = "ألحق بك عدوك ${rel.name} أذىً ومضايقة في الجيانغهو (-٤ صحة).",
                                textZh = "宿敌${rel.name}暗施冷箭，致你气血微损。"
                            )
                        )
                    }
                    rel.type == RelationshipType.MASTER && rng.nextBoolean(0.24) -> {
                        bonusComprehension += 2
                        val rec = InteractionRecord(newAge, "Master shared Dao insights", "شاركك المعلم حكمة روحية", "师父指点修行玄机", 3)
                        nextHistory.add(0, rec)
                        logs.add(
                            LifeLogEntry(
                                age = newAge,
                                textEn = "Shifu ${rel.name} guided your breathing (+2 Comprehension).",
                                textAr = "أرشدك معلمك ${rel.name} في مسارات الطاقة (+٢ فهم).",
                                textZh = "师父${rel.name}点拨吐纳要诀（悟性 +2）。"
                            )
                        )
                    }
                    rel.type in listOf(RelationshipType.FRIEND, RelationshipType.SPOUSE) && rel.meter >= 65 && rng.nextBoolean(0.16) -> {
                        bonusWealth += 25L
                        val rec = InteractionRecord(newAge, "Shared silver and warm regards", "أهداك فضة ودعماً أخوياً", "赠予盘缠并致问候", 2)
                        nextHistory.add(0, rec)
                    }
                }
            }

            rel.copy(
                age = aged,
                meter = if (neglected >= 3) (decayedMeter - 20).coerceAtLeast(-100) else decayedMeter,
                isAlive = !died,
                neglectedYears = neglected,
                cultivationRealm = nextRealm,
                goal = updatedGoal,
                history = nextHistory.take(20)
            )
        }
        val mourning = if (logs.any { it.textEn.contains("Spouse") }) 1 else (character.mourningYearsLeft - 1).coerceAtLeast(0)
        return character.copy(
            stats = character.stats.copy(
                wealth = character.stats.wealth + bonusWealth,
                health = character.stats.health + bonusHealth
            ).clamped(),
            cultivation = character.cultivation.copy(
                comprehension = (character.cultivation.comprehension + bonusComprehension).coerceIn(0, 100)
            ),
            relationships = updatedRels,
            mourningYearsLeft = mourning,
            lifeLog = (logs + character.lifeLog).take(120)
        )
    }

    private data class Quad(val delta: Int, val en: String, val ar: String, val zh: String)

    companion object {
        /** Phase 2: living-children cap enforced by [tryHaveChild]. */
        const val MAX_CHILDREN = 6
    }
}
