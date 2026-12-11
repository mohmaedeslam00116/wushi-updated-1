# Phase 1: Foundation (الأساس)
## WuxiaLife — Google AI Studio Prompts

**Duration:** 2 weeks
**Goal:** Project setup, data models, Room database, seeded RNG, basic UI

---

## Prompt 1.1: Project Setup

```
Create an Android app called "WuxiaLife" using Kotlin and Jetpack Compose.

Setup:
- Package: com.wuxialife
- Min SDK: 26, Target SDK: 35
- Material 3 with dark theme
- Color palette: dark red (#8B0000) primary, gold (#FFD700) accent, black (#0D0D0D) background, rice paper (#F5F5DC) text
- Font: Noto Serif SC for headers, Noto Sans SC for body
- Navigation: bottom nav with 4 tabs (Life, Activities, People, Profile)
- Room database for local storage
- Seeded RNG (kotlinx.random)

Create the project structure:
- data/model/ (Character, Stats, Cultivation, Event, Relationship, Trait, Location)
- data/db/ (Room entities and DAOs)
- domain/engine/ (GameEngine, EventEngine, CultivationEngine)
- ui/screens/ (LifeScreen, ActivitiesScreen, PeopleScreen, ProfileScreen)
- ui/theme/ (Color, Type, Shape)
- ui/components/ (reusable composables like StatBar, CharacterHeader, LifeFeedItem)

Start with empty screens and basic navigation between 4 tabs.
Use Compose with Material 3. Add dark theme.
```

**After build:** Test navigation between tabs. Verify dark theme applies.

---

## Prompt 1.2: Data Models

```
Create the core data models for WuxiaLife:

1. Character data class:
   - id: String, name: String, gender: Gender, birthYear: Int, currentAge: Int
   - stats: Stats (qi: Int, health: Int, smarts: Int, looks: Int, reputation: Int, karma: Int, wealth: Long, charisma: Int)
   - traits: List<Trait> (Brave, Cunning, Compassionate, Ambitious, Lazy, Genius, Beautiful, Ugly)
   - cultivation: Cultivation (dao: Dao, realm: Realm, stage: Stage, qiPool: Int, qiCurrent: Int, comprehension: Int, bodyPurity: Int, meridians: Int)
   - location: Location (region, city)
   - relationships: List<Relationship>
   - inventory: Inventory (items, weapons, armor)
   - achievements: List<Achievement>
   - flags: Set<String>

2. Event data class:
   - id: String, title: String, description: String, ageRange: IntRange
   - conditions: Conditions (stat checks, age, location, sect, flags)
   - choices: List<Choice>
   - followUp: String? (event id)

3. Choice data class:
   - text: String, requirements: Requirements
   - chance: Double
   - successConsequences: Consequences
   - failureConsequences: Consequences

4. Relationship data class:
   - npcId: String, type: RelationshipType, meter: Int (-100 to 100)
   - history: List<Interaction>, lastInteraction: Int, isAlive: Boolean

5. Cultivation data class:
   - dao: Dao (Martial, Origin, Spirit, Profound)
   - realm: Realm, stage: Stage (Early, Middle, Late, Peak)
   - rank: Int (1-9), progress: Int (0-100)

6. Enums: Gender, Trait, Dao, Realm, Stage, RelationshipType, Location, Region

Use kotlinx.serialization for JSON parsing. Add Room @Entity annotations where needed.
```

**After build:** Verify models compile. Check serialization works.

---

## Prompt 1.3: Room Database

```
Set up Room database for WuxiaLife:

Entities:
- CharacterEntity: all character fields (id, name, gender, birthYear, currentAge, stats as JSON, traits as JSON, cultivation as JSON, location as JSON, relationships as JSON, inventory as JSON, achievements as JSON, flags as JSON, seed: Long)
- EventEntity: id, title, description, ageRangeStart, ageRangeEnd, conditionsJson, choicesJson, followUp
- SaveMetadataEntity: slotId, characterId, saveDate, version

DAOs:
- CharacterDao: insert(CharacterEntity), update(CharacterEntity), getCharacter(id): Flow<CharacterEntity?>, delete(id)
- EventDao: getAll(): Flow<List<EventEntity>>, getByAge(age): List<EventEntity>, insertAll(events)
- SaveDao: createSlot(slotId, characterId), loadSlot(slotId): Flow<SaveMetadataEntity?>, deleteSlot(slotId), getAllSlots(): Flow<List<SaveMetadataEntity>>

Database:
- WuxiaDatabase with version 1
- Migration strategy (empty for v1, add later)
- Export schema = true

Use KSP for annotation processing. Add Flow-based queries for reactive UI updates.
Add a DatabaseModule for providing the database instance (singleton).
```

**After build:** Verify database compiles. Test basic CRUD operations.

---

## Prompt 1.4: Seeded RNG

```
Implement a SeededRNG class for WuxiaLife:

class SeededRNG(private val seed: Long) {
    private val random = Random(seed)
    
    fun nextInt(range: IntRange): Int
    fun nextDouble(): Double
    fun nextBoolean(probability: Double): Boolean
    fun <T> shuffle(list: List<T>): List<T>
    fun nextEvent(events: List<Event>, weights: List<Double>): Event?
    fun nextNormal(mean: Double, stdDev: Double): Double
}

Life seed generation:
fun generateLifeSeed(name: String, gender: Gender, birthYear: Int, traits: List<Trait>): Long {
    return (name.hashCode().toLong() * 31 + gender.ordinal * 1000 + birthYear * 100 + traits.hashCode()) 
}

Age-specific seed:
fun getAgeSeed(lifeSeed: Long, age: Int): Long = lifeSeed + age * 1000L

Usage:
- Life seed = generateLifeSeed(birth details)
- All RNG calls use age-specific seed
- Same seed = identical life (with same choices)
- Store seed in Character for replay

Add unit tests for reproducibility.
```

**After build:** Test RNG reproducibility. Verify same seed gives same results.

---

## Prompt 1.5: Basic UI

```
Create the basic UI for WuxiaLife:

1. Theme (ui/theme/):
   - Color.kt: dark red primary, gold accent, black background, rice paper text, health red, qi blue, smarts amber, looks purple
   - Type.kt: Noto Serif SC for display/headline, Noto Sans SC for body/label
   - Shape.kt: 4dp/8dp/16dp radius

2. Navigation (ui/navigation/):
   - NavGraph with 4 destinations: Life, Activities, People, Profile
   - BottomNavigationBar composable
   - NavHost with composable() for each screen

3. LifeScreen (ui/screens/):
   - CharacterHeader: name, age, location, cultivation level (text)
   - StatsPanel: 4 progress bars (Qi, Health, Smarts, Looks) with animated fill
   - LifeFeed: LazyColumn of life events (text items)
   - AgeUpButton: large button at bottom, "推进一年" text

4. Other screens: placeholder with "Coming soon" text

5. Components (ui/components/):
   - StatBar(label, value, color, maxValue): animated progress bar
   - CharacterHeader(character): displays character info
   - LifeFeedItem(event): single life event row

Use Compose with Material 3. Add dark theme by default. Add ripple feedback on buttons.
```

**After build:** Test all 4 tabs navigate. Verify dark theme. Test stat bar animation.

---

## Phase 1 Checklist

- [ ] Project created in Google AI Studio
- [ ] Dark theme applied
- [ ] 4-tab navigation works
- [ ] Data models compile
- [ ] Room database created
- [ ] SeededRNG implemented and tested
- [ ] Basic UI screens created
- [ ] No build errors

## Next Phase
Proceed to Phase 2 (Core Gameplay) after all Phase 1 items are checked.
