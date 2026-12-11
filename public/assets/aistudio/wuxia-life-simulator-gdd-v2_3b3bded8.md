# 📜 خطة تطوير لعبة "وشيا: محاكي الحياة" — الإصدار 2.0 (توسعة)
## Wuxia Life Simulator — Extended Game Design Document

**المنصة:** Android (Google AI Studio Build Mode)
**المحرك/الإطار:** Kotlin + Jetpack Compose (Material 3)
**النوع:** محاكي حياة نصي (Text-Based Life Simulator) في عالم ووشيا
**الإصدار:** 2.0 (توسعة)
**التاريخ:** 26 نوفمبر 2026
**مكمل لـ:** `wuxia-life-simulator-gdd.md` (v1.0)

---

# PART 1: MECHANICS (مكانيزمات اللعب)

## 1. نظام Age Up (الـ Tick System)

### 1.1 Age Up Flow (التدفق)

```
┌──────────────────────────────────────────────────────────────┐
│                    AGE UP (推进一年)                          │
│                                                              │
│  Phase 1: Pre-Age (ال preparation)                          │
│  ├── Save current state snapshot                            │
│  ├── Check for pending events (deferred)                    │
│  └── Validate player can age (not dead, not in prison)       │
│                                                              │
│  Phase 2: Stat Drift (انحراف الإحصائيات)                    │
│  ├── Health drift (age-based: +5 child, -1 senior)           │
│  ├── Qi drift (cultivation: +qi if training)                 │
│  ├── Looks drift (peaks at 25, declines after 40)            │
│  ├── Smarts drift (peaks at 30, stable after)                │
│  └── Karma drift (toward neutral over time)                  │
│                                                              │
│  Phase 3: Economic Tick (ال tick الاقتصادي)                 │
│  ├── Salary paid (if employed)                               │
│  ├── Sect stipend (if sect member)                          │
│  ├── Property income (shops, land)                           │
│  ├── Expenses deducted (food, lodging, taxes)                │
│  └── Debt interest (if in debt)                             │
│                                                              │
│  Phase 4: NPC Tick (ال tick للـ NPCs)                        │
│  ├── All NPCs age +1                                        │
│  ├── NPC death check (age/health)                            │
│  ├── NPC relationship decay (distance-based)                │
│  ├── NPC cultivation progress (for sect members)             │
│  └── NPC gossip propagation                                  │
│                                                              │
│  Phase 5: Cultivation Tick (ال tick للزراعة)                 │
│  ├── Qi pool regeneration                                   │
│  ├── Breakthrough progress (if training)                     │
│  ├── Qi deviation check (if unstable)                        │
│  └── Body purity changes                                    │
│                                                              │
│  Phase 6: Event Selection (اختيار الأحداث)                   │
│  ├── Filter events by age range                             │
│  ├── Filter by conditions (stats, reputation, location)     │
│  ├── Weight by probability                                  │
│  ├── Select 1-3 events (seeded RNG)                         │
│  └── Queue events for display                               │
│                                                              │
│  Phase 7: Jianghu Tick (ال tick للjianghu)                  │
│  ├── Reputation decay (toward neutral)                       │
│  ├── Sect politics (internal events)                         │
│  ├── Bounty updates                                         │
│  └── Tournament invitations (if eligible)                   │
│                                                              │
│  Phase 8: Death Check (فحص الموت)                          │
│  ├── Health <= 0 → death                                    │
│  ├── Age >= max (70-90 based on cultivation) → death         │
│  ├── Combat death (if in duel)                              │
│  └── Execution (if criminal + caught)                       │
│                                                              │
│  Phase 9: Post-Age (ما بعد Age)                             │
│  ├── Display events (one by one)                            │
│  ├── Update UI state                                        │
│  ├── Save state (atomic)                                    │
│  └── Check for game over                                    │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

### 1.2 Stat Drift Formulas (صيغ انحراف الإحصائيات)

```kotlin
// Health drift
fun healthDrift(age: Int, cultivation: Cultivation): Int {
    return when {
        age < 12 -> +2  // growing
        age in 12..30 -> 0  // stable
        age in 31..50 -> -1  // slight decline
        age in 51..70 -> -2  // decline
        age > 70 -> -3  // rapid decline
    } + cultivation.bodyPurity / 20  // cultivation slows decline
}

// Looks drift
fun looksDrift(age: Int): Int {
    return when {
        age < 18 -> +1  // growing
        age in 18..25 -> +0.5  // peak
        age in 26..35 -> 0  // stable
        age in 36..50 -> -1  // decline
        age > 50 -> -2  // rapid decline
    }
}

// Qi drift (if not training)
fun qiDrift(cultivation: Cultivation, isTraining: Boolean): Int {
    if (isTraining) return +5  // training
    return -2  // decay if not training
}

// Smarts drift
fun smartsDrift(age: Int, isStudying: Boolean): Int {
    val base = when {
        age < 25 -> if (isStudying) +2 else +1
        age in 25..40 -> if (isStudying) +1 else 0
        age > 40 -> 0  // stable
    }
    return base
}
```

### 1.3 Event Selection Algorithm (خوارزمية اختيار الأحداث)

```kotlin
fun selectEvents(
    age: Int,
    character: Character,
    seed: Long
): List<Event> {
    val rng = SeededRNG(seed + age)  // age-specific seed
    
    // 1. Filter by age range
    val ageFiltered = allEvents.filter { 
        age in it.ageRange 
    }
    
    // 2. Filter by conditions
    val conditionFiltered = ageFiltered.filter { 
        checkConditions(it.conditions, character) 
    }
    
    // 3. Weight by probability
    val weighted = conditionFiltered.map { event ->
        val weight = calculateWeight(event, character)
        WeightedEvent(event, weight)
    }
    
    // 4. Select 1-3 events (seeded)
    val count = rng.nextInt(1..3)
    val selected = weighted
        .shuffled(rng)
        .sortedByDescending { it.weight }
        .take(count)
    
    return selected.map { it.event }
}

fun calculateWeight(event: Event, character: Character): Double {
    var weight = 1.0
    
    // Reputation-based
    if (event.tags.contains("jianghu")) {
        weight *= (character.reputation / 50.0).coerceIn(0.5, 2.0)
    }
    
    // Location-based
    if (event.location == character.location) {
        weight *= 2.0
    }
    
    // Sect-based
    if (event.sectRequired != null && 
        character.sect == event.sectRequired) {
        weight *= 3.0
    }
    
    // Flag-based (long-term consequences)
    if (event.requiredFlags.any { it in character.flags }) {
        weight *= 5.0  // high priority for consequence events
    }
    
    return weight
}
```

---

## 2. نظام Cultivation (الزراعة) — تفصيل

### 2.1 Cultivation Progress (تقدم الزراعة)

```kotlin
data class CultivationProgress(
    val dao: Dao,
    val realm: Realm,
    val stage: Stage,      // Early/Middle/Late/Peak
    val rank: Int,         // 1-9 within stage
    val progress: Int,     // 0-100 progress to next rank
    val qiPool: Int,       // max qi capacity
    val qiCurrent: Int,    // current qi
    val comprehension: Int, // insight
    val bodyPurity: Int,   // resistance to deviation
    val meridians: Int     // openness 0-100
)

// Progress per year of training
fun cultivationProgress(
    current: CultivationProgress,
    activity: CultivationActivity,
    master: Master? = null
): CultivationProgress {
    val baseProgress = when (activity) {
        Meditate -> 5
        TrainMartial -> 3
        ReadManual -> 4
        SeekMaster -> 8
        Pilgrimage -> 6
        DualCultivation -> 10
    }
    
    val masterBonus = master?.teachingLevel ?: 0
    val comprehensionBonus = current.comprehension / 20
    val meridianBonus = current.meridians / 10
    
    val totalProgress = baseProgress + masterBonus + comprehensionBonus + meridianBonus
    
    return current.copy(
        progress = (current.progress + totalProgress).coerceAtMost(100),
        qiPool = current.qiPool + (totalProgress / 5),
        comprehension = (current.comprehension + 1).coerceAtMost(100)
    )
}
```

### 2.2 Breakthrough (الاختراق)

```kotlin
fun attemptBreakthrough(
    current: CultivationProgress,
    resources: Resources,
    rng: SeededRNG
): BreakthroughResult {
    // Requirements check
    if (current.progress < 100) {
        return BreakthroughResult.Failure("Insufficient progress")
    }
    if (current.qiCurrent < current.qiPool * 0.8) {
        return BreakthroughResult.Failure("Insufficient qi")
    }
    if (resources.pills < 1) {
        return BreakthroughResult.Failure("No breakthrough pill")
    }
    
    // Success chance
    val baseChance = 0.6
    val comprehensionBonus = current.comprehension / 200.0  // 0-0.5
    val bodyPurityBonus = current.bodyPurity / 200.0  // 0-0.5
    val masterBonus = if (hasMaster) 0.2 else 0.0
    
    val successChance = (baseChance + comprehensionBonus + 
                        bodyPurityBonus + masterBonus).coerceAtMost(0.95)
    
    // Roll
    val roll = rng.nextDouble()
    
    return if (roll < successChance) {
        // Success
        BreakthroughResult.Success(
            newRealm = current.realm.next(),
            newStage = Stage.Early,
            statBoost = calculateStatBoost(current.realm)
        )
    } else {
        // Failure - qi deviation
        val severity = rng.nextDouble()
        when {
            severity < 0.7 -> BreakthroughResult.Failure("Minor setback")
            severity < 0.9 -> BreakthroughResult.Failure("Qi deviation", injury = true)
            else -> BreakthroughResult.Failure("Severe deviation", injury = true, healthLoss = 30)
        }
    }
}
```

### 2.3 Qi Deviation (走火入魔)

**Triggers:**
- Failed breakthrough
- Using forbidden techniques
- Improper cultivation (wrong method for body type)
- Emotional trauma (karma too low)
- Overtraining (too much progress without rest)

**Effects:**
- Health loss (10-50)
- Stat reduction (temporary or permanent)
- Cultivation setback (lose progress)
- Mental effects (paranoia، hallucinations)
- In extreme cases: death

**Treatment:**
- Rest (1-3 years)
- Medicine (pills، herbs)
- Master's guidance
- Meditation in sacred place
- Dual cultivation (partner helps)

### 2.4 Martial Arts System (فنون القتال)

**Technique Structure:**
```kotlin
data class Technique(
    val id: String,
    val name: String,
    val category: TechniqueCategory,  // External/Internal/Movement/Weapon/Forbidden
    val style: MartialStyle,           // Shaolin/Wudang/etc
    val power: Int,                    // base damage
    val qiCost: Int,                   // qi per use
    val requirements: Requirements,     // cultivation level، stats
    val mastery: MasteryLevel,         // Novice/Proficient/Master/Perfected
    val combos: List<String>,          // combo technique ids
    val description: String
)

enum class MasteryLevel {
    NOVICE,       // 0-25% proficiency
    PROFICIENT,   // 26-50%
    MASTER,       // 51-75%
    PERFECTED     // 76-100%
}

// Proficiency gain
fun gainProficiency(technique: Technique, practiceType: PracticeType): Int {
    val base = when (practiceType) {
        DAILY_PRACTICE -> 1
        INTENSIVE_TRAINING -> 3
        COMBAT_USE -> 2
        MASTER_GUIDANCE -> 5
    }
    val comprehensionBonus = character.comprehension / 20
    return base + comprehensionBonus
}
```

**Combat Resolution:**
```kotlin
fun resolveCombat(
    attacker: Character,
    defender: Character,
    technique: Technique,
    rng: SeededRNG
): CombatResult {
    // Attack power
    val attackPower = attacker.stats.qi * technique.power / 100 +
                     attacker.stats.health / 10 +
                     technique.mastery.bonus
    
    // Defense
    val defense = defender.stats.qi / 2 + 
                  defender.stats.health / 5 +
                  defender.equipment.armor.defense
    
    // Qi cost
    if (attacker.cultivation.qiCurrent < technique.qiCost) {
        return CombatResult.Failed("Insufficient qi")
    }
    
    // Hit chance
    val hitChance = (attackPower.toDouble() / (attackPower + defense))
        .coerceIn(0.1, 0.95)
    
    val hit = rng.nextDouble() < hitChance
    
    return if (hit) {
        val damage = (attackPower - defense).coerceAtLeast(1)
        val critChance = attacker.stats.qi / 200.0
        val isCrit = rng.nextDouble() < critChance
        
        CombatResult.Hit(
            damage = if (isCrit) damage * 2 else damage,
            isCritical = isCrit,
            qiSpent = technique.qiCost
        )
    } else {
        CombatResult.Miss(qiSpent = technique.qiCost / 2)
    }
}
```

---

## 3. نظام Relationships (العلاقات) — تفصيل

### 3.1 Relationship Meter (مقياس العلاقة)

```kotlin
data class Relationship(
    val npcId: String,
    val type: RelationshipType,
    var meter: Int,           // -100 to 100
    val history: MutableList<Interaction>,
    var lastInteraction: Int,  // age of last interaction
    var isAlive: Boolean
)

// Relationship decay (per year)
fun decayRelationship(rel: Relationship, currentAge: Int): Relationship {
    val yearsSinceInteraction = currentAge - rel.lastInteraction
    
    // Decay rate based on relationship type
    val decayRate = when (rel.type) {
        FAMILY -> 0.5  // slow decay
        MASTER -> 0.3  // very slow
        FRIEND -> 1.0  // normal
        RIVAL -> 0.2   // rivals remember
        ENEMY -> 0.1   // enemies never forget
        LOVER -> 0.8   // normal
        ACQUAINTANCE -> 2.0  // fast decay
    }
    
    val decay = (yearsSinceInteraction * decayRate).toInt()
    val newMeter = (rel.meter - decay).coerceIn(-100, 100)
    
    return rel.copy(meter = newMeter)
}
```

### 3.2 Interaction System (نظام التفاعل)

```kotlin
sealed class Interaction {
    data class SpendTime(val amount: Int, val activity: String) : Interaction()
    data class Gift(val item: Item, val value: Int) : Interaction()
    data class Compliment(val topic: String) : Interaction()
    data class Argue(val topic: String, val severity: Int) : Interaction()
    data class Apologize(val reason: String) : Interaction()
    data class Betray(val action: String) : Interaction()
    data class Save(val context: String) : Interaction()
    data class Kill(val reason: String) : Interaction()
    data class Teach(val technique: Technique) : Interaction()
    data class Learn(val technique: Technique) : Interaction()
    data class Marry(val ceremony: CeremonyType) : Interaction()
    data class Divorce(val reason: String) : Interaction()
}

fun applyInteraction(rel: Relationship, interaction: Interaction): Relationship {
    val delta = when (interaction) {
        is SpendTime -> +5 * (interaction.amount / 10)
        is Gift -> + (interaction.value / 10).coerceAtMost(20)
        is Compliment -> +3
        is Argue -> - (interaction.severity * 5)
        is Apologize -> +10 (if wronged) else +2
        is Betray -> -50
        is Save -> +30
        is Kill -> -100  // becomes enemy
        is Teach -> +5
        is Learn -> +5
        is Marry -> +20
        is Divorce -> -40
    }
    
    val newMeter = (rel.meter + delta).coerceIn(-100, 100)
    val newType = updateRelationshipType(rel.type, newMeter, interaction)
    
    return rel.copy(
        meter = newMeter,
        type = newType,
        history = (rel.history + interaction).toMutableList(),
        lastInteraction = currentAge
    )
}
```

### 3.3 NPC AI (ذكاء NPCs)

**NPC Decision Making:**
```kotlin
fun npcDecideAction(npc: NPC, world: WorldState): NPCAction {
    // 1. Check immediate needs
    if (npc.health < 20) return SeekMedical
    
    // 2. Check goals
    val goal = npc.currentGoal
    when (goal) {
        REVENGE -> if (targetAlive) SeekTarget else FindNewGoal
        CULTIVATION -> if (canBreakthrough) AttemptBreakthrough else Train
        WEALTH -> if (opportunity) SeizeOpportunity else Work
        ROMANCE -> if (targetInterested) Pursue else FindPartner
        POWER -> if (sectAvailable) JoinSect else BuildReputation
    }
    
    // 3. Check relationships
    val relationships = npc.relationships
    val enemies = relationships.filter { it.type == ENEMY }
    if (enemies.isNotEmpty() && rng.nextDouble() < 0.3) {
        return ConfrontEnemy(enemies.random())
    }
    
    // 4. Random action (weighted)
    return weightedRandomAction(npc, world)
}
```

**NPC Memory:**
- Remembers interactions with player
- Remembers betrayals
- Remembers favors
- Grudges persist across generations
- Reputation affects NPC behavior

---

## 4. نظام Events (الأحداث) — تفصيل

### 4.1 Event Engine (محرك الأحداث)

```kotlin
class EventEngine(
    private val eventRepository: EventRepository,
    private val rng: SeededRNG,
    private val conditionChecker: ConditionChecker
) {
    
    fun getEventsForAge(age: Int, character: Character): List<Event> {
        // 1. Get all events for this age range
        val ageEvents = eventRepository.getEventsByAge(age)
        
        // 2. Filter by conditions
        val eligible = ageEvents.filter { event ->
            conditionChecker.check(event.conditions, character)
        }
        
        // 3. Calculate weights
        val weighted = eligible.map { event ->
            WeightedEvent(event, calculateWeight(event, character))
        }
        
        // 4. Select 1-3 events
        val count = rng.nextInt(1, 4)  // 1 to 3
        val selected = weighted
            .shuffled(rng)
            .sortedByDescending { it.weight }
            .take(count)
            .map { it.event }
        
        return selected
    }
    
    fun resolveChoice(
        event: Event,
        choice: Choice,
        character: Character
    ): EventResult {
        // 1. Check requirements
        if (!checkRequirements(choice.requirements, character)) {
            return EventResult.Failed("Requirements not met")
        }
        
        // 2. Roll for chance
        val success = rng.nextDouble() < choice.chance
        
        // 3. Apply consequences
        val consequences = if (success) {
            choice.successConsequences
        } else {
            choice.failureConsequences
        }
        
        // 4. Apply to character
        val updatedCharacter = applyConsequences(character, consequences)
        
        // 5. Set flags
        consequences.flags.forEach { flag ->
            updatedCharacter.flags.add(flag)
        }
        
        // 6. Queue follow-up event
        event.followUp?.let { followUpId ->
            eventQueue.add(followUpId)
        }
        
        return EventResult.Success(
            character = updatedCharacter,
            narrative = generateNarrative(event, choice, success),
            consequences = consequences
        )
    }
}
```

### 4.2 Event Categories (الفئات) — تفصيل

| الفئة | الفئات الفرعية | التكرار | Priorities |
|-------|----------------|---------|------------|
| **Life (生活)** | Childhood، Education، Health، Aging | High | 1-3 |
| **Cultivation (修炼)** | Training، Breakthrough، Deviation، Mastery | Medium | 2-4 |
| **Social (社交)** | Meeting، Romance، Friendship، Rivalry | High | 1-3 |
| **Combat (战斗)** | Duel، Tournament، Self-defense، War | Medium | 2-4 |
| **Crime (犯罪)** | Theft، Extortion، Assassination، Prison | Low-Medium | 3-5 |
| **Politics (政治)** | Sect، Imperial، Alliance | Low | 4-5 |
| **Random (随机)** | Encounter، Discovery، Fortune | Low | 5 |
| **Milestone (里程碑)** | Birthday، Breakthrough، Marriage، Death | Once | 1 |

### 4.3 Event Templates (قوالب الأحداث)

**Template 1: Cultivation Breakthrough**
```json
{
  "id": "evt_cult_breakthrough_001",
  "category": "cultivation",
  "title": "突破瓶颈",
  "description": "你在修炼时感到体内真气涌动，似乎到了突破的边缘。周围灵气聚集，经脉震颤。这是千载难逢的机会，但风险也极大。",
  "ageRange": [16, 60],
  "conditions": {
    "cultivationLevel": ">= Qi Accumulation",
    "qi": ">= 80",
    "comprehension": ">= 50"
  },
  "choices": [
    {
      "text": "全力突破",
      "requirements": {"pills": ">= 1"},
      "chance": 0.6,
      "successConsequences": {
        "cultivationLevel": "+1 realm",
        "qi": -30,
        "health": -10,
        "reputation": "+5",
        "flags": ["breakthrough_success"]
      },
      "failureConsequences": {
        "qi": -50,
        "health": -30,
        "cultivationProgress": "-20",
        "flags": ["qi_deviation_minor"]
      }
    },
    {
      "text": "稳扎稳打",
      "chance": 0.9,
      "successConsequences": {
        "cultivationLevel": "+0.5 realm",
        "qi": -10,
        "comprehension": "+5"
      },
      "failureConsequences": {
        "qi": -20,
        "cultivationProgress": "-10"
      }
    },
    {
      "text": "放弃",
      "consequences": {
        "qi": 0,
        "cultivationProgress": 0,
        "flags": ["breakthrough_abandoned"]
      }
    }
  ],
  "followUp": "evt_cult_breakthrough_result"
}
```

**Template 2: Sect Invitation**
```json
{
  "id": "evt_sect_invitation_001",
  "category": "social",
  "title": "宗门邀请",
  "description": "一位来自{sectName}的长老注意到你的天赋，邀请你加入宗门。",
  "ageRange": [12, 20],
  "conditions": {
    "reputation": ">= 20",
    "sect": "none",
    "cultivationLevel": ">= Blood Circulation"
  },
  "choices": [
    {
      "text": "接受邀请",
      "consequences": {
        "sect": "{sectName}",
        "sectRank": "Outer Disciple",
        "reputation": "+10",
        "wealth": "+50 (stipend)",
        "flags": ["joined_sect_{sectName}"]
      }
    },
    {
      "text": "婉拒",
      "consequences": {
        "reputation": "-5",
        "flags": ["declined_sect_{sectName}"]
      }
    },
    {
      "text": "要求考验",
      "chance": 0.7,
      "successConsequences": {
        "sect": "{sectName}",
        "sectRank": "Inner Disciple",
        "reputation": "+20"
      },
      "failureConsequences": {
        "reputation": "-10",
        "flags": ["failed_sect_test"]
      }
    }
  ]
}
```

### 4.4 Long-term Consequence System (نظام العواقب طويلة الأمد)

```kotlin
data class ConsequenceFlag(
    val id: String,
    val setAtAge: Int,
    val description: String,
    val expiresAt: Int? = null,  // null = permanent
    val severity: Int  // 1-5
)

// Examples of consequence chains
val consequenceChains = mapOf(
    "insulted_sect_leader" to listOf(
        ConsequenceEvent(
            triggerAge = 25,
            event = "sect_leader_disciple_challenge",
            description = "宗门掌门的弟子前来挑战你"
        ),
        ConsequenceEvent(
            triggerAge = 35,
            event = "sect_leader_death_grudge",
            description = "宗门掌门去世，怨恨传给继承人"
        ),
        ConsequenceEvent(
            triggerAge = 45,
            event = "final_confrontation",
            description = "最终对决"
        )
    ),
    
    "saved_master" to listOf(
        ConsequenceEvent(
            triggerAge = 30,
            event = "master_returns_favor",
            description = "师父归来报恩"
        ),
        ConsequenceEvent(
            triggerAge = 50,
            event = "master_legacy",
            description = "继承师父的衣钵"
        )
    )
)
```

---

## 5. نظام Combat (القتال) — تفصيل

### 5.1 Combat Flow (تدفق القتال)

```kotlin
sealed class CombatState {
    data class Initiation(
        val attacker: Character,
        val defender: Character,
        val context: CombatContext  // duel, tournament, self-defense
    ) : CombatState()
    
    data class StanceSelection(
        val attackerStance: Stance?,
        val defenderStance: Stance?
    ) : CombatState()
    
    data class TechniqueSelection(
        val availableTechniques: List<Technique>,
        val selectedTechnique: Technique?
    ) : CombatState()
    
    data class Resolution(
        val attackPower: Int,
        val defense: Int,
        val hitChance: Double,
        val result: CombatResult
    ) : CombatState()
    
    data class Outcome(
        val winner: Character?,
        val loser: Character?,
        val isDraw: Boolean,
        val consequences: CombatConsequences
    ) : CombatState()
}

enum class Stance {
    AGGRESSIVE,   // +attack, -defense
    DEFENSIVE,    // +defense, -attack
    BALANCED,     // neutral
    EVASIVE       // +dodge, -counter
}

data class CombatConsequences(
    val healthLoss: Map<String, Int>,  // characterId -> damage
    val qiSpent: Map<String, Int>,
    val reputationChange: Map<String, Int>,
    val itemsGained: List<Item>,
    val itemsLost: List<Item>,
    val flags: Set<String>,
    val death: Boolean
)
```

### 5.2 Combat Modifiers (المعدلات)

```kotlin
fun calculateCombatModifiers(
    attacker: Character,
    defender: Character,
    technique: Technique,
    context: CombatContext
): CombatModifiers {
    var attackMod = 1.0
    var defenseMod = 1.0
    var hitMod = 1.0
    
    // Weapon quality
    attackMod *= attacker.equipment.weapon.quality.modifier
    
    // Technique mastery
    attackMod *= technique.mastery.modifier
    
    // Terrain
    when (context.terrain) {
        MOUNTAIN -> { attackMod *= 1.1; defenseMod *= 0.9 }
        FOREST -> { defenseMod *= 1.1; hitMod *= 0.9 }
        CITY -> { hitMod *= 1.05 }
        DESERT -> { staminaDrain *= 1.2 }
    }
    
    // Health status
    if (attacker.stats.health < 30) attackMod *= 0.7
    if (defender.stats.health < 30) defenseMod *= 0.7
    
    // Reputation (intimidation)
    if (attacker.reputation > defender.reputation + 30) {
        hitMod *= 1.1  // intimidation
    }
    
    // Cultivation level difference
    val levelDiff = attacker.cultivation.level - defender.cultivation.level
    attackMod *= (1.0 + levelDiff * 0.1).coerceIn(0.5, 2.0)
    
    return CombatModifiers(attackMod, defenseMod, hitMod)
}
```

### 5.3 Tournament System (نظام البطولات)

```kotlin
data class Tournament(
    val id: String,
    val name: String,
    val type: TournamentType,  // Sect, Jianghu, Imperial, Underground
    val location: Location,
    val minCultivation: CultivationLevel,
    val maxParticipants: Int,
    val rounds: Int,
    val prize: Prize,
    val entryFee: Long
)

data class TournamentBracket(
    val tournament: Tournament,
    val participants: List<Character>,
    val rounds: List<Round>,
    val currentRound: Int
)

data class Round(
    val roundNumber: Int,
    val matches: List<Match>,
    val winners: List<Character>
)

data class Match(
    val fighter1: Character,
    val fighter2: Character,
    val winner: Character?,
    val combatLog: List<CombatAction>
)

// Tournament progression
fun runTournament(tournament: Tournament, player: Character): TournamentResult {
    val bracket = generateBracket(tournament, player)
    
    var currentRound = 0
    while (currentRound < tournament.rounds) {
        val round = bracket.rounds[currentRound]
        round.matches.forEach { match ->
            val result = resolveCombat(match.fighter1, match.fighter2, 
                                     match.fighter1.selectedTechnique, rng)
            match.winner = if (result is CombatResult.Hit && result.damage > 0) 
                match.fighter1 else match.fighter2
        }
        currentRound++
    }
    
    val champion = bracket.rounds.last().winners.first()
    return TournamentResult(
        champion = champion,
        playerRank = calculatePlayerRank(player, bracket),
        rewards = calculateRewards(player, bracket)
    )
}
```

---

# PART 2: UI/UX (الواجهة وتجربة المستخدم)

## 6. Design System (نظام التصميم)

### 6.1 Color Palette (لوحة الألوان)

**Theme: "Martial Arts Dark" (فنون قتال — dark)**

```kotlin
// Primary colors
val MartialRed = Color(0xFF8B0000)      // 暗红 (dark red) — primary
val MartialGold = Color(0xFFFFD700)     // 金 (gold) — accent
val MartialBlack = Color(0xFF0D0D0D)    // 墨 (ink black) — background
val MartialJade = Color(0xFF00A86B)     // 翡翠 (jade) — success
val MartialPaper = Color(0xFFF5F5DC)    // 宣纸 (rice paper) — text on dark

// Semantic colors
val HealthColor = Color(0xFFE53935)     // red — health
val QiColor = Color(0xFF1E88E5)         // blue — qi
val SmartsColor = Color(0xFFFFA726)     // amber — smarts
val LooksColor = Color(0xFFAB47BC)      // purple — looks
val ReputationColor = Color(0xFFFFD700) // gold — reputation
val KarmaGood = Color(0xFF66BB6A)       // green — good karma
val KarmaBad = Color(0xFFEF5350)        // red — bad karma
val WealthColor = Color(0xFFFFCA28)     // gold — wealth

// Surface colors
val SurfaceDark = Color(0xFF1A1A1A)
val SurfaceMedium = Color(0xFF2D2D2D)
val SurfaceLight = Color(0xFF3D3D3D)
val BorderColor = Color(0xFF4A4A4A)
```

### 6.2 Typography (الطباعة)

```kotlin
// Font families
val MartialFont = FontFamily(
    Font(R.font.noto_serif_sc_regular, FontWeight.Normal),
    Font(R.font.noto_serif_sc_bold, FontWeight.Bold)
)

val BodyFont = FontFamily(
    Font(R.font.noto_sans_sc_regular, FontWeight.Normal)
)

// Text styles
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = MartialFont,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = MartialGold
    ),
    headlineMedium = TextStyle(
        fontFamily = MartialFont,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = MartialPaper
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFont,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = MartialPaper
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFont,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = MartialPaper.copy(alpha = 0.8f)
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFont,
        fontSize = 12.sp,
        color = MartialPaper.copy(alpha = 0.6f)
    )
)
```

### 6.3 Spacing & Layout (التباعد والتخطيط)

```kotlin
// Spacing scale (8dp base)
val Spacing = object {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

// Touch targets (minimum 48dp)
val MinTouchTarget = 48.dp

// Card elevation
val CardElevation = 4.dp
val DialogElevation = 8.dp

// Border radius
val RadiusSmall = 4.dp
val RadiusMedium = 8.dp
val RadiusLarge = 16.dp
```

### 6.4 Animation Tokens (رموز التحريك)

```kotlin
// Duration
val AnimDurationFast = 150
val AnimDurationNormal = 300
val AnimDurationSlow = 500

// Easing
val EasingStandard = FastOutSlowInEasing
val EasingDecelerate = LinearOutSlowInEasing
val EasingAccelerate = FastOutLinearInEasing

// Spring
val SpringBouncy = spring(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow
)

val SpringStiff = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessHigh
)
```

---

## 7. Screen Designs (تصاميم الشاشات)

### 7.1 Life Screen (الشاشة الرئيسية — Life)

```
┌─────────────────────────────────────────────┐
│  ┌─────────────────────────────────────┐   │
│  │  Character Header                    │   │
│  │  Name: 张无忌  Age: 25  Location: 武当山 │   │
│  │  Cultivation: 武道·聚气·开脉·中期       │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Stats Panel (4 bars)               │   │
│  │  气 [████████░░] 80/100             │   │
│  │  健 [██████████] 95/100             │   │
│  │  智 [██████░░░░] 60/100             │   │
│  │  颜 [████████░░] 75/100             │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Life Feed (scrollable)             │   │
│  │  [Age 24] You trained in Wudang...  │   │
│  │  [Age 24] Met a mysterious stranger │   │
│  │  [Age 25] Broke through to...       │   │
│  │  ...                                │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Age Up Button (large, centered)    │   │
│  │  [推进一年 →]                        │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  Bottom Nav: [Life] [Activities] [People] [Profile] │
└─────────────────────────────────────────────┘
```

**Components:**
- `CharacterHeader` — name, age, location, cultivation level
- `StatsPanel` — 4 progress bars with animated fill
- `LifeFeed` — scrollable list of life events (RecyclerView/LazyColumn)
- `AgeUpButton` — large button with haptic feedback
- `BottomNavBar` — 4 tabs

**Animations:**
- Stats bars animate on change (smooth fill)
- New life feed entry slides in from bottom
- Age Up button pulses on tap
- Cultivation level text glows on breakthrough

### 7.2 Activities Screen (الأنشطة)

```
┌─────────────────────────────────────────────┐
│  Activities                                 │
│                                             │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│  │ 修炼     │ │ 社交     │ │ 事业     │   │
│  │ Cultiv.  │ │ Social   │ │ Career   │   │
│  └──────────┘ └──────────┘ └──────────┘   │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│  │ 犯罪     │ │ 健康     │ │ 旅行     │   │
│  │ Crime    │ │ Health   │ │ Travel   │   │
│  └──────────┘ └──────────┘ └──────────┘   │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│  │ 知识     │ │ 战斗     │ │ 财富     │   │
│  │ Knowledge│ │ Combat   │ │ Wealth   │   │
│  └──────────┘ └──────────┘ └──────────┘   │
│  ┌──────────┐ ┌──────────┐               │
│  │ 灵性     │ │ ...      │               │
│  │ Spirit   │ │          │               │
│  └──────────┘ └──────────┘               │
│                                             │
│  [Selected Activity Detail Panel]           │
│  ┌─────────────────────────────────────┐   │
│  │  Meditate                            │   │
│  │  +5 Qi Pool, +2 Comprehension       │   │
│  │  Cost: 1 year of time               │   │
│  │  [Execute]                          │   │
│  └─────────────────────────────────────┘   │
└─────────────────────────────────────────────┘
```

**Interaction:**
- Tap category → expand sub-activities
- Tap activity → show detail panel
- Tap Execute → perform activity, show result
- Activities have cooldowns (can't do same twice in one year)

### 7.3 People Screen (الناس)

```
┌─────────────────────────────────────────────┐
│  People                                     │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Family                             │   │
│  │  ┌──────┐ ┌──────┐ ┌──────┐       │   │
│  │  │ Father│ │ Mother│ │ Sister│       │   │
│  │  │ 65    │ │ 62    │ │ 20    │       │   │
│  │  │ ❤️80  │ │ ❤️85  │ │ ❤️70  │       │   │
│  │  └──────┘ └──────┘ └──────┘       │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Master                             │   │
│  │  ┌──────┐                          │   │
│  │  │ Shifu │                          │   │
│  │  │ 70    │                          │   │
│  │  │ ❤️90  │                          │   │
│  │  └──────┘                          │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Friends / Rivals / Enemies         │   │
│  │  ┌──────┐ ┌──────┐ ┌──────┐       │   │
│  │  │ Wang  │ │ Li   │ │ Zhao │       │   │
│  │  │ 25    │ │ 28   │ │ 30   │       │   │
│  │  │ ❤️60  │ │ ⚔️40 │ │ 💀-80 │       │   │
│  │  └──────┘ └──────┘ └──────┘       │   │
│  └─────────────────────────────────────┘   │
└─────────────────────────────────────────────┘
```

**Interaction:**
- Tap NPC → open detail card
- Detail card shows: name, age, relationship, history, interactions
- Interactions: Spend Time، Gift، Compliment، Argue، etc.
- Each interaction shows cost/benefit

### 7.4 Profile Screen (الملف الشخصي)

```
┌─────────────────────────────────────────────┐
│  Profile                                    │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Character Details                   │   │
│  │  Name: 张无忌                        │   │
│  │  Gender: Male                        │   │
│  │  Birth Year: 1400                     │   │
│  │  Age: 25                             │   │
│  │  Location: 武当山                     │   │
│  │  Cultivation: 武道·聚气·开脉·中期      │   │
│  │  Sect: 武当派 (Inner Disciple)        │   │
│  │  Reputation: Respected (65)          │   │
│  │  Karma: Good (+40)                   │   │
│  │  Wealth: 1,250 Yin Bi                │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Traits                             │   │
│  │  🧠 Genius  💪 Brave  ❤️ Compassionate │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Achievements (5/50)                │   │
│  │  🏆 First Breath                    │   │
│  │  🏆 Breakthrough                    │   │
│  │  🏆 Sect Member                     │   │
│  │  🏆 First Duel (Won)                │   │
│  │  🏆 Married                         │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Inventory                          │   │
│  │  ⚔️ Iron Sword (Common)             │   │
│  │  📜 Wudang Manual (Rare)            │   │
│  │  💊 Qi Pill x3 (Uncommon)           │   │
│  │  💰 1,250 Yin Bi                    │   │
│  └─────────────────────────────────────┘   │
└─────────────────────────────────────────────┘
```

### 7.5 Event Dialog (حوار الحدث)

```
┌─────────────────────────────────────────────┐
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Event Title                        │   │
│  │  突破瓶颈                            │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Description (typewriter effect)    │   │
│  │  你在修炼时感到体内真气涌动，        │   │
│  │  似乎到了突破的边缘。周围灵气聚集，   │   │
│  │  经脉震颤。这是千载难逢的机会，      │   │
│  │  但风险也极大。                      │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Choice 1                           │   │
│  │  [全力突破]                          │   │
│  │  Requires: 突破丹 x1                 │   │
│  │  Success: 60%                       │   │
│  └─────────────────────────────────────┘   │
│  ┌─────────────────────────────────────┐   │
│  │  Choice 2                           │   │
│  │  [稳扎稳打]                          │   │
│  │  Success: 90%                       │   │
│  └─────────────────────────────────────┘   │
│  ┌─────────────────────────────────────┐   │
│  │  Choice 3                           │   │
│  │  [放弃]                             │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  [Skip Animation] [Auto-Advance]            │
└─────────────────────────────────────────────┘
```

**Animations:**
- Description types out character-by-character (typewriter)
- Choices slide in from bottom (staggered)
- Selected choice highlights with gold border
- Success/failure shows particle effect
- Screen shakes on critical failure

### 7.6 Death & Legacy Screen (الموت والإرث)

```
┌─────────────────────────────────────────────┐
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  ☠️  Rest in Peace  ☠️              │   │
│  │  张无忌 (25-95)                     │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Life Summary                        │   │
│  │  Years Lived: 70                     │   │
│  │  Final Stats:                        │   │
│  │    Qi: 95  Health: 10  Smarts: 80    │   │
│  │    Looks: 30  Reputation: 95        │   │
│  │    Karma: +80  Wealth: 50,000       │   │
│  │  Cultivation: 玄道·玄合·巅峰          │   │
│  │  Sect: 武当派 (掌门)                 │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Notable Moments                     │   │
│  │  • Age 18: First breakthrough       │   │
│  │  • Age 25: Married 小昭             │   │
│  │  • Age 30: Became sect master       │   │
│  │  • Age 45: Defeated 殷素素          │   │
│  │  • Age 60: Reached Profound Dao     │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌─────────────────────────────────────┐   │
│  │  Achievements: 12/50                 │   │
│  │  Ribbon: 🏆 Legendary Hero          │   │
│  └─────────────────────────────────────┘   │
│                                             │
│  ┌──────────────┐  ┌──────────────┐       │
│  │ New Life     │  │ Continue     │       │
│  │ (New Life)   │  │ Bloodline    │       │
│  └──────────────┘  └──────────────┘       │
└─────────────────────────────────────────────┘
```

---

## 8. UX Patterns (أنماط UX)

### 8.1 Interaction Patterns (أنماط التفاعل)

| النمط | الوصف | الاستخدام |
|-------|-------|-----------|
| **Tap to select** | Tap choice → highlight → confirm | Event choices |
| **Swipe to dismiss** | Swipe card left/right → dismiss | Notifications, minor events |
| **Long press** | Long press → context menu | NPC interactions |
| **Pull to refresh** | Pull down → refresh data | Life feed |
| **Bottom sheet** | Slide up from bottom | Activity details، NPC cards |
| **Snackbar** | Temporary message at bottom | Success/failure feedback |
| **Dialog** | Modal overlay | Confirmations، important choices |
| **Toast** | Brief message | Minor feedback |

### 8.2 Feedback Patterns (أنماط التغذية الراجعة)

| الإجراء | التغذية الراجعة |
|---------|-----------------|
| Tap button | Ripple + haptic |
| Stat change | Bar animates + color flash |
| Level up | Glow + particle burst + sound |
| Death | Screen fades to black + text appears |
| Success | Green flash + checkmark |
| Failure | Red flash + shake |
| New event | Card slides in + notification sound |

### 8.3 Accessibility (إمكانية الوصول)

- **Touch targets:** Minimum 48dp
- **Contrast:** WCAG AA (4.5:1)
- **Font scaling:** Support up to 200%
- **Screen readers:** Content descriptions on all interactive elements
- **Reduced motion:** Option to disable animations
- **Color blind:** Don't rely solely on color (use icons + text)
- **RTL:** Full Arabic RTL support

### 8.4 Performance (الأداء)

- **LazyColumn** for long lists (life feed)
- **remember** for expensive computations
- **derivedStateOf** for derived values
- **LaunchedEffect** for side effects
- **snapshotFlow** for reactive state
- **Canvas** for custom drawing (not Compose for complex graphics)
- **Avoid recomposition** — use `Modifier.graphicsLayer` for animations
- **Pagination** for large datasets (events, NPCs)

---

# PART 3: LIBRARIES & TECH (المكتبات والتقنية)

## 9. Libraries for Google AI Studio (المكتبات لـ Google AI Studio)

### 9.1 Core Libraries (المكتبات الأساسية)

| المكتبة | الإصدار | الاستخدام | ملاحظات |
|---------|---------|-----------|---------|
| `androidx.compose:compose-bom` | 2024.x | Compose BOM | Use latest stable |
| `androidx.compose.material3:material3` | 1.3.x | Material 3 | Dark theme |
| `androidx.navigation:navigation-compose` | 2.8.x | Navigation | Single-activity |
| `androidx.room:room-runtime` | 2.6.x | Local DB | + KSP |
| `androidx.room:room-ktx` | 2.6.x | Room coroutines | Flow support |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.8.x | ViewModel | Compose integration |
| `androidx.datastore:datastore-preferences` | 1.1.x | Preferences | Settings |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.7.x | JSON | Content parsing |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.8.x | Coroutines | Async |
| `com.google.firebase:firebase-firestore-ktx` | 25.x | Cloud sync | Optional |
| `com.google.firebase:firebase-auth-ktx` | 23.x | Auth | Google Sign-In |
| `com.google.firebase:firebase-ai` | 16.x | AI Logic | Gemini calls |

### 9.2 Animation Libraries (مكتبات التحريك)

| المكتبة | الاستخدام |
|---------|-----------|
| `androidx.compose.animation:animation` | Core animation APIs |
| `androidx.compose.animation:animation-graphics` | Animated vector drawables |
| `com.airbnb.android:lottie-compose` | Lottie animations (optional) |

### 9.3 Utility Libraries (مكتبات الأدوات)

| المكتبة | الاستخدام |
|---------|-----------|
| `androidx.core:core-ktx` | Kotlin extensions |
| `androidx.activity:activity-compose` | Activity integration |
| `androidx.compose.material:material-icons-extended` | Icons |
| `io.coil-kt:coil-compose` | Image loading (for portraits) |

### 9.4 Testing Libraries (مكتبات الاختبار)

| المكتبة | الاستخدام |
|---------|-----------|
| `junit:junit` | Unit tests |
| `androidx.test.ext:junit` | Android tests |
| `androidx.compose.ui:ui-test-junit4` | Compose tests |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | Coroutine tests |
| `app.cash.turbine:turbine` | Flow testing |

### 9.5 Google AI Studio Specific (خاص بـ Google AI Studio)

**Important notes for AI Studio:**
- Use **standard Gradle dependencies** (AI Studio manages them)
- Use **Kotlin DSL** (`build.gradle.kts`)
- Use **Material 3** (not Material 2)
- Use **state-based TextField** (Compose 1.13+)
- Use **Room with KSP** (not KAPT)
- Use **Hilt** for DI (optional but recommended)
- **No NDK** — pure Kotlin
- **No external native libraries**

**build.gradle.kts (app level):**
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.wuxialife"
    compileSdk = 35
    
    defaultConfig {
        applicationId = "com.wuxialife"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    
    buildFeatures {
        compose = true
    }
    
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    
    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    
    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    
    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    
    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    
    // Firebase (optional)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-ai")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
```

---

# PART 4: PHASE PROMPTS (الـ Prompts للـ Google AI Studio)

## Phase 1: Foundation (الأساس)

### Prompt 1.1: Project Setup
```
Create an Android app called "WuxiaLife" using Kotlin and Jetpack Compose.

Setup:
- Package: com.wuxialife
- Min SDK: 26, Target SDK: 35
- Material 3 with dark theme
- Color palette: dark red (#8B0000) primary, gold (#FFD700) accent, black (#0D0D0D) background
- Font: Noto Serif SC for headers, Noto Sans SC for body
- Navigation: bottom nav with 4 tabs (Life, Activities, People, Profile)
- Room database for local storage
- Seeded RNG (kotlinx.random)

Create the project structure with:
- data/model/ (Character, Stats, Cultivation, Event, Relationship)
- data/db/ (Room entities and DAOs)
- domain/engine/ (GameEngine, EventEngine, CultivationEngine)
- ui/screens/ (LifeScreen, ActivitiesScreen, PeopleScreen, ProfileScreen)
- ui/theme/ (Color, Type, Shape)
- ui/components/ (reusable composables)

Start with empty screens and basic navigation.
```

### Prompt 1.2: Data Models
```
Create the core data models for WuxiaLife:

1. Character data class:
   - id, name, gender, birthYear, currentAge
   - stats: Stats (qi, health, smarts, looks, reputation, karma, wealth, charisma)
   - traits: List<Trait>
   - cultivation: Cultivation (dao, realm, stage, qiPool, qiCurrent, comprehension, bodyPurity, meridians)
   - location: Location
   - relationships: List<Relationship>
   - inventory: Inventory
   - achievements: List<Achievement>
   - flags: Set<String>

2. Event data class:
   - id, title, description, ageRange, conditions, choices, followUp

3. Choice data class:
   - text, requirements, chance, successConsequences, failureConsequences

4. Relationship data class:
   - npcId, type, meter, history, lastInteraction, isAlive

5. Cultivation data class:
   - dao (Martial/Origin/Spirit/Profound), realm, stage, rank, progress

Use kotlinx.serialization for JSON parsing. Add Room entities with @Entity annotations.
```

### Prompt 1.3: Room Database
```
Set up Room database for WuxiaLife:

Entities:
- CharacterEntity (all character fields)
- EventEntity (event data)
- RelationshipEntity (relationship data)
- SaveMetadataEntity (save slot info)

DAOs:
- CharacterDao (insert, update, get, delete)
- EventDao (getByAge, getByConditions)
- RelationshipDao (getByCharacter, insert, update)
- SaveDao (createSlot, loadSlot, deleteSlot)

Database:
- WuxiaDatabase with version 1
- Migration strategy (for future updates)

Use KSP for annotation processing. Add Flow-based queries for reactive UI.
```

### Prompt 1.4: Seeded RNG
```
Implement a SeededRNG class for WuxiaLife:

class SeededRNG(seed: Long) {
    private val random = Random(seed)
    
    fun nextInt(range: IntRange): Int
    fun nextDouble(): Double
    fun nextBoolean(probability: Double): Boolean
    fun shuffle(list: List<T>): List<T>
    fun nextEvent(events: List<Event>, weights: List<Double>): Event
}

Usage:
- Life seed = hash of birth details (name + gender + birthYear + traits)
- Age-specific seed = lifeSeed + age
- All game randomness uses this RNG
- Same seed = identical life (with same choices)
```

### Prompt 1.5: Basic UI
```
Create the basic UI for WuxiaLife:

1. Theme:
   - Dark theme with martial arts aesthetic
   - Colors: dark red primary, gold accent, black background
   - Typography: Noto Serif SC for headers

2. Navigation:
   - Bottom nav bar with 4 tabs: Life, Activities, People, Profile
   - Each tab shows a different screen

3. LifeScreen:
   - Character header (name, age, location, cultivation)
   - Stats panel (4 progress bars: Qi, Health, Smarts, Looks)
   - Life feed (scrollable list of events)
   - Age Up button (large, centered)

4. Empty states for other screens (Activities, People, Profile)

Use Compose with Material 3. Add animations for stat changes.
```

---

## Phase 2: Core Gameplay

### Prompt 2.1: Event System
```
Implement the event system for WuxiaLife:

1. EventEngine class:
   - getEventsForAge(age, character): List<Event>
   - resolveChoice(event, choice, character): EventResult
   - calculateWeight(event, character): Double

2. Event loading:
   - Load events from JSON files in res/raw/
   - Cache in memory
   - Filter by age range and conditions

3. Event display:
   - EventDialog composable with typewriter effect
   - Choice buttons with requirements display
   - Success/failure animation
   - Consequence display

4. Event conditions:
   - Stat checks (qi >= 80)
   - Age checks
   - Location checks
   - Sect checks
   - Flag checks

Start with 10 sample events covering: childhood, cultivation, social.
```

### Prompt 2.2: Cultivation System
```
Implement the cultivation system for WuxiaLife:

1. CultivationEngine:
   - progressCultivation(activity, master): CultivationProgress
   - attemptBreakthrough(current, resources, rng): BreakthroughResult
   - checkQiDeviation(character): Boolean

2. Cultivation activities:
   - Meditate: +qi pool, +comprehension
   - Train martial arts: +technique skill
   - Read manuals: +comprehension
   - Seek master: +breakthrough chance
   - Pilgrimage: +spiritual stats

3. Breakthrough mechanic:
   - Requirements: progress >= 100, qi >= 80%, pills >= 1
   - Success chance based on comprehension, body purity, master
   - Failure: qi deviation (minor/major/severe)

4. Qi deviation effects:
   - Health loss, stat reduction, cultivation setback
   - Treatment: rest, medicine, master guidance

5. UI:
   - Cultivation progress bar
   - Breakthrough button (when eligible)
   - Qi deviation warning
```

### Prompt 2.3: Relationship System
```
Implement the relationship system for WuxiaLife:

1. RelationshipEngine:
   - applyInteraction(rel, interaction): Relationship
   - decayRelationship(rel, currentAge): Relationship
   - npcDecideAction(npc, world): NPCAction

2. Relationship types:
   - Family, Master, Disciple, Friend, Rival, Enemy, Lover, Acquaintance

3. Interactions:
   - Spend Time, Gift, Compliment, Argue, Apologize, Betray, Save, Teach, Learn, Marry

4. Relationship meter (-100 to 100):
   - Hostile, Cold, Neutral, Warm, Close, Devoted

5. PeopleScreen:
   - Family section, Master section, Friends/Rivals/Enemies section
   - NPC cards with name, age, relationship meter
   - Tap → detail card with interactions

6. NPC AI:
   - Goal-based decision making
   - Memory (interactions, betrayals, favors)
   - Reputation-based behavior
```

### Prompt 2.4: Activities System
```
Implement the activities system for WuxiaLife:

1. Activity categories (10):
   - Cultivation, Social, Career, Crime, Health, Travel, Knowledge, Combat, Wealth, Spirituality

2. Activity structure:
   - id, name, category, description, requirements, costs, benefits, cooldown

3. ActivitiesScreen:
   - Grid of category cards
   - Tap category → expand sub-activities
   - Tap activity → detail panel with execute button
   - Cooldown display

4. Activity execution:
   - Check requirements
   - Apply costs (time, wealth, qi)
   - Apply benefits (stats, items, relationships)
   - Show result

5. Sample activities (20):
   - Cultivation: Meditate, Train, Read Manual, Seek Master
   - Social: Spend Time, Make Friend, Romance, Marry
   - Crime: Steal, Extort, Assassinate
   - Health: Visit Doctor, Rest, Exercise
   - etc.
```

### Prompt 2.5: Combat System
```
Implement the combat system for WuxiaLife:

1. CombatEngine:
   - resolveCombat(attacker, defender, technique, rng): CombatResult
   - calculateModifiers(attacker, defender, technique, context): CombatModifiers

2. Combat flow:
   - Initiation → Stance selection → Technique selection → Resolution → Outcome

3. Stances: Aggressive, Defensive, Balanced, Evasive

4. Combat result: Hit (damage, crit), Miss, Failed

5. Tournament system:
   - Generate bracket
   - Run rounds
   - Calculate rewards

6. Self-defense encounters:
   - Bandit, Sect enemy, Assassin, Beast
   - Options: Fight, Flee, Negotiate, Bribe

7. UI:
   - Combat dialog with stance/technique selection
   - Combat log (scrollable)
   - Health bars
   - Result screen
```

---

## Phase 3: Content & Polish

### Prompt 3.1: Event Content (50 MVP events)
```
Generate 50 Wuxia life events for WuxiaLife, covering:

1. Childhood (10 events):
   - First qi sensation
   - Meeting a master
   - School bully
   - Family conflict
   - Discovery of talent

2. Cultivation (10 events):
   - Training breakthrough
   - Qi deviation
   - Finding a manual
   - Master's test
   - Sect invitation

3. Social (10 events):
   - Making a friend
   - First romance
   - Rival challenge
   - Betrayal
   - Rescue

4. Combat (5 events):
   - Bandit encounter
   - Duel challenge
   - Tournament
   - Self-defense
   - War participation

5. Crime (5 events):
   - Theft attempt
   - Extortion
   - Prison
   - Escape
   - Redemption

6. Politics (5 events):
   - Sect politics
   - Imperial exam
   - Alliance
   - Betrayal
   - Leadership

7. Random (5 events):
   - Mysterious stranger
   - Hidden treasure
   - Natural disaster
   - Fortune teller
   - Animal encounter

Each event should have:
- Title (Chinese + Arabic)
- Description (2-3 sentences)
- Age range
- Conditions
- 2-4 choices
- Consequences (stats, reputation, items, flags)
- Follow-up event (optional)

Format as JSON array.
```

### Prompt 3.2: Sect Content
```
Create sect data for WuxiaLife (5 sects for MVP):

1. Shaolin (少林派):
   - Type: Buddhist, orthodox
   - Location: Songshan Mountain
   - Specialty: Fist techniques, discipline
   - Ranks: Outer, Inner, Core, Elder, Abbot
   - Benefits: Training grounds, healing, reputation
   - Obligations: Missions, discipline, no killing

2. Wudang (武当派):
   - Type: Daoist, orthodox
   - Location: Wudang Mountain
   - Specialty: Sword, internal arts, tai chi
   - Benefits: Internal cultivation, longevity
   - Obligations: Meditation, balance

3. Beggar Sect (丐帮):
   - Type: Unorthodox
   - Location: Everywhere
   - Specialty: Information, staff techniques
   - Benefits: Info network, freedom
   - Obligations: Begging, missions

4. Tang Clan (唐门):
   - Type: Unorthodox
   - Location: Sichuan
   - Specialty: Poison, hidden weapons
   - Benefits: Unique techniques, wealth
   - Obligations: Secrecy, loyalty

5. Emei (峨眉派):
   - Type: Buddhist, female-dominated
   - Location: Emei Mountain
   - Specialty: Sword, compassion
   - Benefits: Healing, female-only training
   - Obligations: Compassion, no cruelty

Each sect should have:
- Description
- Joining requirements
- Rank progression
- Benefits per rank
- Obligations
- Enemies (other sects)
- Allies
```

### Prompt 3.3: Martial Arts Content
```
Create martial arts data for WuxiaLife (20 techniques for MVP):

Categories:
1. External (外功) — 5 techniques
2. Internal (内功) — 5 techniques
3. Movement (轻功) — 3 techniques
4. Weapon (兵器) — 5 techniques
5. Forbidden (禁术) — 2 techniques

Each technique should have:
- Name (Chinese + Arabic)
- Category
- Style (which sect)
- Power (1-100)
- Qi cost (0-50)
- Requirements (cultivation level, stats)
- Description
- Mastery levels (Novice/Proficient/Master/Perfected)
- Combo potential (which techniques chain)

Styles:
- Shaolin Long Fist (少林长拳)
- Wudang Sword (武当剑法)
- Emei Palm (峨眉掌法)
- Tang Hidden Weapons (唐门暗器)
- Beggar Dog-Beating Staff (打狗棒法)
```

### Prompt 3.4: UI Polish
```
Polish the UI for WuxiaLife:

1. Animations:
   - Stat bars animate on change (smooth fill, 300ms)
   - New life feed entries slide in from bottom
   - Age Up button pulses on tap
   - Event choices slide in staggered
   - Success/failure particle effects
   - Cultivation level text glows on breakthrough
   - Death screen fades in

2. Typography:
   - Headers: Noto Serif SC, bold, gold color
   - Body: Noto Sans SC, regular, rice paper color
   - Stats: monospace, colored by stat type

3. Spacing:
   - 8dp base grid
   - Cards: 16dp padding, 8dp radius
   - Touch targets: min 48dp

4. Dark theme:
   - Background: #0D0D0D
   - Surface: #1A1A1A, #2D2D2D
   - Text: #F5F5DC (rice paper)
   - Accent: #FFD700 (gold)
   - Primary: #8B0000 (dark red)

5. Accessibility:
   - Content descriptions on all interactive elements
   - Min 4.5:1 contrast ratio
   - Font scaling support (up to 200%)
   - Reduced motion option
```

---

## Phase 4: Full Release

### Prompt 4.1: All Regions
```
Add all 6 regions to WuxiaLife:

1. Central Plains (中原) — start region
2. Mountains (山岳) — sects, cultivation
3. Deserts (沙漠) — trade, bandits
4. Forests (森林) — danger, herbs
5. Coasts (海岸) — trade, pirates
6. Cold Lands (寒地) — survival, unique arts

Each region should have:
- Description
- Locations (3-5 per region)
- Danger level (1-5)
- Available activities
- Special encounters
- Travel cost (time + wealth)
```

### Prompt 4.2: Heir System
```
Implement the heir system for WuxiaLife:

1. On death:
   - Show legacy screen
   - Option: New Life OR Continue Bloodline
   - If children exist: show heir selection

2. Heir selection:
   - List of children with traits, cultivation, age
   - Player chooses heir

3. Inheritance:
   - Wealth: taxed (above exemption)
   - Property: taxed
   - Techniques: inherited (learned)
   - Reputation: partial transfer
   - Items: inherited

4. Family reshape:
   - Spouse becomes parent
   - Other children become siblings
   - Generation counter +1
   - Heir's birth year = death year

5. New life as heir:
   - Start at heir's current age
   - Inherited traits + new random traits
   - Inherited cultivation (reduced)
   - Family relationships reshaped

6. Tax system:
   - Wealth exemption: 1000 Yin Bi
   - Tax rate: 30% above exemption
   - Property tax: 20%
```

### Prompt 4.3: Marriage & Children
```
Implement marriage and children for WuxiaLife:

1. Courtship:
   - Spend time with NPC
   - Gift giving
   - Relationship meter must be >= 70

2. Proposal:
   - Requires: relationship >= 70, wealth >= 500, age >= 18
   - Success chance based on relationship, wealth, looks
   - Failure: embarrassment, relationship -10

3. Wedding:
   - Cost: 500-2000 wealth (based on scale)
   - Guests: sect members, friends
   - Reputation boost: +10 to +30
   - Spouse becomes "married" relationship type

4. Children:
   - Birth: 1 year after marriage (random chance)
   - Traits: inherited from both parents (50/50)
   - Cultivation potential: inherited (reduced)
   - Naming: player chooses or random

5. Raising children:
   - Spend time → +relationship, +child stats
   - Teach techniques → child learns
   - Send to sect → child joins sect
   - Neglect → child leaves, relationship drops

6. Children grow:
   - Age up with player
   - Can have their own relationships
   - Can become independent (age 18)
   - Can inherit on player's death
```

### Prompt 4.4: Gossip Network
```
Implement the gossip network for WuxiaLife:

1. Gossip propagation:
   - When an event happens, NPCs in same location learn it
   - 60% chance per adjacent NPC to receive gossip
   - 20% distortion per hop
   - Gossip spreads over time (1-3 years)

2. Gossip types:
   - True (accurate)
   - False (lies)
   - Exaggerated (inflated)
   - Mixed (partial truth)

3. Gossip effects:
   - Reputation changes (based on gossip type)
   - NPC behavior changes
   - Sect reactions
   - Imperial reactions (if serious)

4. Player counter:
   - Public appearances (counter gossip)
   - Explanations (to specific NPCs)
   - Bribes (to silence gossip)

5. UI:
   - Gossip log (in Profile screen)
   - Rumor alerts (notifications)
   - Reputation impact display
```

---

## Phase 5: Launch

### Prompt 5.1: Final Polish
```
Final polish for WuxiaLife:

1. Performance:
   - Optimize event loading (lazy, paginated)
   - Optimize Room queries (indexes, pagination)
   - Reduce recomposition (remember, derivedStateOf)
   - Profile with Android Studio profiler

2. Testing:
   - Unit tests for game engine
   - Integration tests for Room
   - UI tests for critical flows
   - Manual testing checklist

3. Localization:
   - Arabic (RTL) support
   - Chinese (Simplified) support
   - English support

4. Play Store:
   - App icon (martial arts theme)
   - Screenshots (5-8)
   - Description (Arabic + English)
   - Privacy policy
   - Content rating (13+)

5. Firebase:
   - Firestore security rules
   - Authentication flow
   - Cloud sync testing
   - AI Logic (optional dynamic content)
```

---

# PART 5: PHASE SUMMARY (ملخص المراحل)

## Phase Overview (نظرة عامة على المراحل)

| المرحلة | المدة | المخرجات | الـ Prompts |
|---------|-------|----------|------------|
| **Phase 1: Foundation** | 2 weeks | Project setup، data models، Room، RNG، basic UI | 1.1-1.5 |
| **Phase 2: Core Gameplay** | 3 weeks | Event system، cultivation، relationships، activities، combat | 2.1-2.5 |
| **Phase 3: Content & Polish** | 3 weeks | 50 events، 5 sects، 20 techniques، UI polish | 3.1-3.4 |
| **Phase 4: Full Release** | 4 weeks | All regions، heir system، marriage، gossip | 4.1-4.4 |
| **Phase 5: Launch** | 1 week | Testing، localization، Play Store | 5.1 |

**Total: ~13 weeks (3 months)**

## Phase Execution Order (ترتيب التنفيذ)

```
Phase 1 (Foundation)
    ↓
Phase 2 (Core Gameplay)
    ↓
Phase 3 (Content & Polish)
    ↓
Phase 4 (Full Release)
    ↓
Phase 5 (Launch)
```

## How to Use with Google AI Studio (كيفية الاستخدام مع Google AI Studio)

### Step 1: Start with Phase 1
1. Open Google AI Studio → Build mode
2. Click "Build an Android app"
3. Paste Prompt 1.1 (Project Setup)
4. Wait for build (~5 min)
5. Test in emulator
6. Iterate if needed

### Step 2: Continue with Phase 2
1. In same chat, paste Prompt 2.1 (Event System)
2. Wait for build
3. Test
4. Continue with 2.2, 2.3, 2.4, 2.5

### Step 3: Add Content (Phase 3)
1. Paste Prompt 3.1 (Events)
2. Paste Prompt 3.2 (Sects)
3. Paste Prompt 3.3 (Martial Arts)
4. Paste Prompt 3.4 (UI Polish)

### Step 4: Full Release (Phase 4)
1. Paste Prompt 4.1 (Regions)
2. Paste Prompt 4.2 (Heir System)
3. Paste Prompt 4.3 (Marriage)
4. Paste Prompt 4.4 (Gossip)

### Step 5: Launch (Phase 5)
1. Paste Prompt 5.1 (Final Polish)
2. Test thoroughly
3. Submit to Play Store

### Tips for Google AI Studio:
- **One prompt at a time** — don't combine multiple prompts
- **Test after each prompt** — verify before proceeding
- **Use "Fix errors" button** — if build fails
- **Screenshot feedback** — use camera button to show issues
- **Save checkpoints** — before major changes
- **Iterate** — ask for changes if result isn't right

---

*تم إعداد هذا المستند (v2.0) بواسطة وكيل البحث (Deep Research Agent) في 26 نوفمبر 2026.*
*مكمل لـ `wuxia-life-simulator-gdd.md` (v1.0).*
*المصادر: Google AI Studio Docs، Android Developers، Jetpack Compose Animation، Game Design Skills، BitLife Wiki، WuxiaSociety، Static (text RPG)، Narratix، Cubbles (Compose game feel)، و 20+ مصدر آخر.*
