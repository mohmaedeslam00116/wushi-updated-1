# Phase 2: Core Gameplay (اللعب الأساسي)
## WuxiaLife — Google AI Studio Prompts

**Duration:** 3 weeks
**Goal:** Event system, cultivation, relationships, activities, combat
**Prerequisite:** Phase 1 complete

---

## Prompt 2.1: Event System

```
Implement the event system for WuxiaLife:

1. EventEngine (domain/engine/EventEngine.kt):
   - getEventsForAge(age: Int, character: Character): List<Event>
     * Load events from EventDao
     * Filter by age range
     * Filter by conditions (stat checks, location, sect, flags)
     * Calculate weight for each event
     * Select 1-3 events using seeded RNG
   - resolveChoice(event: Event, choice: Choice, character: Character): EventResult
     * Check requirements
     * Roll for success (chance)
     * Apply consequences (success or failure)
     * Set flags
     * Queue follow-up event
   - calculateWeight(event: Event, character: Character): Double

2. Event loading:
   - Load from JSON files in res/raw/events/
   - Parse with kotlinx.serialization
   - Store in Room via EventDao
   - Cache in memory for fast access

3. EventDialog (ui/components/EventDialog.kt):
   - Title (Chinese + Arabic)
   - Description with typewriter effect (character-by-character, 50ms delay)
   - Choice buttons (2-4) with:
     * Choice text
     * Requirements display (if any)
     * Success chance display
   - Skip animation button
   - Auto-advance option

4. Event resolution UI:
   - Show success/failure result
   - Display consequences (stat changes, items, flags)
   - Animate stat changes
   - Continue button

5. Event conditions checker:
   - Stat checks: "qi >= 80", "health < 30"
   - Age checks: "age in 16..30"
   - Location checks: "location == Wudang"
   - Sect checks: "sect == Shaolin"
   - Flag checks: "hasFlag('joined_sect')"

Start with 10 sample events covering: childhood, cultivation, social.
Store sample events in res/raw/events/mvp_events.json
```

**After build:** Test event display with typewriter. Test choice resolution. Verify conditions work.

---

## Prompt 2.2: Cultivation System

```
Implement the cultivation system for WuxiaLife:

1. CultivationEngine (domain/engine/CultivationEngine.kt):
   - progressCultivation(activity: CultivationActivity, master: Master?): CultivationProgress
     * Base progress by activity type
     * Master bonus, comprehension bonus, meridian bonus
   - attemptBreakthrough(current: Cultivation, resources: Resources, rng: SeededRNG): BreakthroughResult
     * Check requirements (progress >= 100, qi >= 80%, pills >= 1)
     * Calculate success chance (base 0.6 + comprehension + bodyPurity + master)
     * Roll for success/failure
     * On success: new realm, stat boost
     * On failure: qi deviation (minor/major/severe)
   - checkQiDeviation(character: Character): Boolean
     * Triggers: failed breakthrough, forbidden techniques, improper cultivation, emotional trauma, overtraining

2. Cultivation activities:
   - Meditate: +5 qi pool, +2 comprehension
   - Train martial arts: +3 technique skill, +1 comprehension
   - Read manuals: +4 comprehension
   - Seek master: +8 breakthrough chance
   - Pilgrimage: +6 spiritual stats
   - Dual cultivation: +10 qi (requires partner)

3. Qi deviation system:
   - Minor: health -10, cultivation progress -10
   - Major: health -25, stat reduction, cultivation setback
   - Severe: health -50, possible death, cultivation reset
   - Treatment: rest (1-3 years), medicine, master guidance

4. Breakthrough UI:
   - Cultivation progress bar (0-100%)
   - Breakthrough button (enabled when eligible)
   - Requirements display
   - Success/failure animation
   - Qi deviation warning dialog

5. Cultivation levels (Martial Dao only for MVP):
   - Blood Circulation: Refining Skin → Muscle → Sinew → Bone
   - Qi Accumulation: Unblocking Acupoints → Opening Meridians → Astral Manifestation
   - Inner Furnace: 5 levels (any order)
   - Anāsrava: impurity-free body

Add CultivationActivity enum and CultivationProgress data class.
```

**After build:** Test cultivation progress. Test breakthrough (success and failure). Test qi deviation.

---

## Prompt 2.3: Relationship System

```
Implement the relationship system for WuxiaLife:

1. RelationshipEngine (domain/engine/RelationshipEngine.kt):
   - applyInteraction(rel: Relationship, interaction: Interaction, character: Character): Relationship
     * Calculate delta based on interaction type
     * Update meter (-100 to 100)
     * Update relationship type based on new meter
     * Add to history
     * Update lastInteraction age
   - decayRelationship(rel: Relationship, currentAge: Int): Relationship
     * Decay rate by type (family slow, acquaintance fast)
     * Apply decay based on years since interaction
   - npcDecideAction(npc: NPC, world: WorldState): NPCAction
     * Goal-based: revenge, cultivation, wealth, romance, power
     * Relationship-based: confront enemies, help friends
     * Random weighted actions

2. Interaction types (sealed class):
   - SpendTime(amount, activity): +5 * (amount/10)
   - Gift(item, value): + (value/10).coerceAtMost(20)
   - Compliment(topic): +3
   - Argue(topic, severity): - (severity * 5)
   - Apologize(reason): +10 if wronged, +2 otherwise
   - Betray(action): -50
   - Save(context): +30
   - Teach(technique): +5
   - Learn(technique): +5
   - Marry(ceremony): +20

3. Relationship types:
   - Family, Master, Disciple, Friend, Rival, Enemy, Lover, Acquaintance

4. Relationship meter ranges:
   - Hostile: -100 to -50
   - Cold: -49 to -10
   - Neutral: -9 to 9
   - Warm: 10 to 49
   - Close: 50 to 89
   - Devoted: 90 to 100

5. PeopleScreen (ui/screens/PeopleScreen.kt):
   - Family section (horizontal scroll of NPC cards)
   - Master section (single card or empty)
   - Friends/Rivals/Enemies section (grouped)
   - Each NPC card: name, age, relationship meter (color-coded), relationship type icon
   - Tap NPC → bottom sheet with details and interactions

6. NPC detail bottom sheet:
   - Name, age, relationship type, meter
   - Interaction history (scrollable)
   - Interaction buttons (Spend Time, Gift, etc.)
   - Each button shows cost/benefit

7. NPC AI:
   - NPC has: goals, personality, memory
   - Memory: interactions, betrayals, favors, grudges
   - NPCs age with player
   - NPCs can die (age/health)
   - Grudges persist
```

**After build:** Test relationship interactions. Test decay over time. Test NPC detail bottom sheet.

---

## Prompt 2.4: Activities System

```
Implement the activities system for WuxiaLife:

1. Activity data class:
   - id: String, name: String, category: ActivityCategory
   - description: String, requirements: Requirements
   - costs: Costs (time: Int, wealth: Long, qi: Int)
   - benefits: Benefits (stats: Map<String, Int>, items: List<Item>, relationships: Map<String, Int>)
   - cooldown: Int (years before can repeat)

2. Activity categories (enum):
   - Cultivation, Social, Career, Crime, Health, Travel, Knowledge, Combat, Wealth, Spirituality

3. ActivitiesScreen (ui/screens/ActivitiesScreen.kt):
   - Grid of category cards (2 columns)
   - Tap category → expand to show sub-activities
   - Tap activity → detail panel (bottom sheet)
   - Detail panel: name, description, requirements, costs, benefits, cooldown
   - Execute button (disabled if requirements not met or on cooldown)

4. Activity execution:
   - Check requirements (stats, items, age, location)
   - Check cooldown
   - Apply costs (deduct wealth, qi, time)
   - Apply benefits (add stats, items, relationships)
   - Show result (snackbar or dialog)
   - Set cooldown

5. Sample activities (20):
   Cultivation:
   - Meditate: +5 qi pool, +2 comprehension. Cost: 1 year
   - Train Martial Arts: +3 technique skill. Cost: 1 year, +10 qi
   - Read Manual: +4 comprehension. Cost: 1 year
   - Seek Master: +8 breakthrough chance. Cost: 1 year, 100 wealth
   
   Social:
   - Spend Time (NPC): +5 relationship. Cost: 1 year
   - Make Friend: new relationship. Cost: 1 year
   - Romance: +relationship (romantic). Cost: 1 year, 50 wealth
   
   Crime:
   - Steal: +wealth (random), -karma. Risk: caught → prison
   - Extort: +wealth, -reputation. Risk: enemy
   
   Health:
   - Visit Doctor: +health, cure illness. Cost: 50 wealth
   - Rest: +health, +happiness. Cost: 1 year
   - Exercise: +health, +looks. Cost: 1 year
   
   Knowledge:
   - Read Book: +smarts. Cost: 1 year
   - Study Philosophy: +comprehension, +karma. Cost: 1 year
   
   Wealth:
   - Trade: +wealth (random). Cost: 1 year
   - Craft Item: +item. Cost: materials, 1 year

Store activities in res/raw/activities/mvp_activities.json
```

**After build:** Test activity execution. Test cooldowns. Test requirements checking.

---

## Prompt 2.5: Combat System

```
Implement the combat system for WuxiaLife:

1. CombatEngine (domain/engine/CombatEngine.kt):
   - resolveCombat(attacker, defender, technique, context, rng): CombatResult
     * Calculate attack power (qi * technique.power / 100 + health/10 + mastery bonus)
     * Calculate defense (qi/2 + health/5 + armor defense)
     * Calculate hit chance (attackPower / (attackPower + defense), clamped 0.1-0.95)
     * Roll for hit
     * On hit: calculate damage, check critical (qi/200 chance), apply qi cost
     * On miss: apply half qi cost
   - calculateModifiers(attacker, defender, technique, context): CombatModifiers
     * Weapon quality, technique mastery, terrain, health status, reputation, cultivation level difference

2. Stances (enum):
   - Aggressive: +20% attack, -20% defense
   - Defensive: +20% defense, -20% attack
   - Balanced: no modifier
   - Evasive: +15% dodge, -15% counter

3. CombatResult (sealed class):
   - Hit(damage, isCritical, qiSpent)
   - Miss(qiSpent)
   - Failed(reason)

4. Combat UI (ui/components/CombatDialog.kt):
   - Attacker/defender info (name, health bar, qi bar)
   - Stance selection (4 buttons)
   - Technique selection (list of available techniques)
   - Combat log (scrollable, shows each action)
   - Result screen (winner, damage dealt, consequences)

5. Self-defense encounters:
   - Types: Bandit, Sect enemy, Assassin, Beast
   - Trigger: random during travel, or reputation-based
   - Options: Fight, Flee (chance based on speed), Negotiate (chance based on charisma), Bribe (costs wealth)
   - On fight: use CombatEngine

6. Tournament system (basic):
   - Generate bracket (4-8 participants)
   - Run rounds (resolveCombat for each match)
   - Calculate rewards (prize money, reputation, title)
   - Player can enter or decline

Store combat encounters in res/raw/combat/encounters.json
```

**After build:** Test combat resolution. Test self-defense encounter. Test tournament bracket.

---

## Phase 2 Checklist

- [ ] Event system implemented and tested
- [ ] Cultivation system implemented and tested
- [ ] Relationship system implemented and tested
- [ ] Activities system implemented and tested
- [ ] Combat system implemented and tested
- [ ] All screens functional
- [ ] No build errors
- [ ] Sample data loaded (10 events, 5 sects, 20 techniques)

## Next Phase
Proceed to Phase 3 (Content & Polish) after all Phase 2 items are checked.
