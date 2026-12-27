# Phase 4: Full Release (الإصدار الكامل)
## WuxiaLife — Google AI Studio Prompts

**Duration:** 4 weeks
**Goal:** All regions, heir system, marriage, children, gossip network
**Prerequisite:** Phase 3 complete

---

## Prompt 4.1: All Regions

```
Add all 6 regions to WuxiaLife:

1. Central Plains (中原):
   - Description: "Heart of the Empire, cities, farmland, the center of power"
   - Locations: Imperial City, Luoyang, Kaifeng, Anyang, Zhengzhou
   - Danger level: 2/5
   - Special: Imperial exams, sects, commerce
   - Travel cost: 50 wealth, 1 year

2. Mountains (山岳):
   - Description: "Wudang, Shaolin, Emei, Kunlun — sects and cultivation"
   - Locations: Wudang Mountain, Shaolin Temple, Emei Mountain, Kunlun Peak, Hua Shan
   - Danger level: 3/5
   - Special: Cultivation resources, hidden masters, sects
   - Travel cost: 100 wealth, 2 years

3. Deserts (沙漠):
   - Description: "Northwest, nomadic tribes, trade routes, bandits"
   - Locations: Dunhuang, Turpan, Kashgar, Hami
   - Danger level: 4/5
   - Special: Trade caravans, unique martial arts, sandstorms
   - Travel cost: 150 wealth, 3 years

4. Forests (森林):
   - Description: "Hai-nin Forest, demonic creatures, rare herbs"
   - Locations: Dark Forest, Misty Woods, Ancient Grove, Spirit Valley
   - Danger level: 5/5
   - Special: Rare herbs, hidden treasures, demonic beasts
   - Travel cost: 200 wealth, 3 years

5. Coasts (海岸):
   - Description: "Ports, merchants, pirates, foreign goods"
   - Locations: Guangzhou, Quanzhou, Ningbo, Yangzhou
   - Danger level: 3/5
   - Special: Trade, foreign martial arts, pirates
   - Travel cost: 100 wealth, 2 years

6. Cold Lands (寒地):
   - Description: "North, frozen wastes, nomadic tribes, survival"
   - Locations: Cold Frontier, Ice Valley, Tundra, Northern Pass
   - Danger level: 4/5
   - Special: Survival challenges, unique martial arts, extreme cold
   - Travel cost: 200 wealth, 4 years

Each region should have:
- Description (Chinese + Arabic)
- Locations list (3-5)
- Danger level (1-5)
- Available activities (subset of 10 categories)
- Special encounters (region-specific events)
- Travel cost (wealth + time)
- Region-specific events (5 per region)

Implement:
- Travel system (choose destination, pay cost, arrive)
- Region-specific event filtering
- Location-based encounters
- Travel time (age advances during travel)

Store region data in res/raw/regions/regions.json
Store location data in res/raw/locations/locations.json
```

**After build:** Test travel between regions. Test region-specific events. Test travel cost.

---

## Prompt 4.2: Heir System

```
Implement the heir system for WuxiaLife:

1. Death flow:
   - Health <= 0 or age >= max → death
   - Show DeathScreen with:
     * Name, age range (birth-death)
     * Final stats (all 8)
     * Cultivation level
     * Sect
     * Wealth
     * Notable moments (list of 5-10 key events)
     * Achievements unlocked (this life)
     * Ribbon earned
   - Options: "New Life" or "Continue Bloodline" (if children exist)

2. Heir selection (if children exist):
   - Show list of children
   - Each child: name, age, traits, cultivation, relationship
   - Player selects heir
   - If no children: only "New Life" option

3. Inheritance calculation:
   - Wealth: taxed (exemption: 1000 Yin Bi, rate: 30% above exemption)
   - Property: taxed (rate: 20%)
   - Techniques: inherited (learned, proficiency reduced by 50%)
   - Reputation: partial transfer (50% of parent's reputation)
   - Items: inherited (all)
   - Karma: not inherited (fresh start)

4. Family reshape:
   - Spouse becomes parent (relationship type changes to "parent")
   - Other children become siblings
   - Heir's birth year = parent's death year
   - Generation counter +1
   - Heir starts at their current age (not 0)

5. New life as heir:
   - Character created from heir data
   - Inherited traits (50%) + new random traits (50%)
   - Inherited cultivation (reduced: realm -1, stage reset to Early)
   - Family relationships reshaped
   - New life seed = hash(heir data + generation)
   - Continue from heir's age (not from birth)

6. Tax system:
   - Wealth exemption: 1000 Yin Bi
   - Tax rate above exemption: 30%
   - Property tax: 20%
   - If wealth < exemption: no tax
   - Show inheritance summary (before/after tax)

7. Legacy tracking:
   - Track all generations (family tree)
   - Show generation counter on Profile
   - Show bloodline history
   - Track inherited items (heirlooms)

Store heir data in CharacterEntity (heirOf: String?, generation: Int)
```

**After build:** Test death flow. Test heir selection. Test inheritance calculation. Test family reshape.

---

## Prompt 4.3: Marriage & Children

```
Implement marriage and children for WuxiaLife:

1. Courtship system:
   - Requires: relationship >= 50, age >= 16
   - Actions: Spend Time (+5 relationship), Gift (+up to 20), Compliment (+3)
   - Courtship progress tracked (0-100)
   - When progress >= 80: "Ready to propose"

2. Proposal:
   - Requires: courtship progress >= 80, wealth >= 500, age >= 18
   - Success chance: (relationship/100 * 0.4) + (wealth/2000 * 0.3) + (looks/100 * 0.3)
   - On success: relationship becomes "engaged", wedding planned
   - On failure: relationship -10, embarrassment flag

3. Wedding:
   - Cost: 500 (simple) to 2000 (grand) wealth
   - Scale affects reputation boost (+10 to +30)
   - Guests: sect members, friends, family
   - Spouse relationship type changes to "married"
   - Wedding event (special event)

4. Children:
   - Birth: 1 year after marriage (random chance, 30% per year)
   - Child traits: 50% from mother, 50% from father (random selection)
   - Child cultivation potential: inherited (parent's level -1 realm)
   - Child name: player chooses or random from name pool
   - Child gender: random (50/50)

5. Raising children:
   - Spend time: +5 relationship, +1 child stat (random)
   - Teach technique: child learns technique (proficiency 0)
   - Send to sect: child joins sect (age 12+)
   - Neglect (no interaction for 3+ years): child leaves, relationship -20

6. Children growth:
   - Children age with player
   - At age 6: school begins
   - At age 12: can join sect, start cultivation
   - At age 16: can marry, work
   - At age 18: independent (leaves home, own life)

7. Family dynamics:
   - Spouse can die (age/health)
   - Remarriage possible after spouse death (1 year mourning)
   - Multiple children possible
   - Children can have their own relationships
   - Family conflicts possible (events)

8. UI:
   - PeopleScreen: Family section shows spouse + children
   - Child detail card: name, age, traits, cultivation, relationship
   - "Have child" action (if married, no cooldown)
   - "Teach" action (if child age >= 12)
   - "Send to sect" action (if child age >= 12)

Store marriage/children data in RelationshipEntity and CharacterEntity.
```

**After build:** Test courtship. Test proposal (success/failure). Test wedding. Test child birth. Test raising children.

---

## Prompt 4.4: Gossip Network

```
Implement the gossip network for WuxiaLife:

1. Gossip system:
   - When a significant event happens to player, NPCs in same location learn it
   - Gossip spreads to adjacent NPCs (60% chance per hop)
   - Each hop: 20% distortion (truth changes)
   - Gossip takes 1-3 years to spread fully
   - Player can counter gossip (public appearance, explanation)

2. Gossip types:
   - True: accurate account of event
   - False: completely made up
   - Exaggerated: inflated version
   - Mixed: partial truth

3. Gossip generation:
   - Triggered by: significant events (combat, crime, romance, breakthrough)
   - Content: event summary + player name + location
   - Sentiment: positive (heroic) or negative (villainous) based on karma

4. Gossip effects:
   - Reputation change (based on gossip type and sentiment)
   - NPC behavior change (avoid, approach, challenge)
   - Sect reactions (if sect-related)
   - Imperial reactions (if serious crime)

5. Gossip tracking:
   - GossipLog data class: { id, content, type, sentiment, origin, spreadCount, createdAt }
   - Store in Room (GossipEntity)
   - Show in Profile screen (gossip log)

6. Player counter-actions:
   - Public appearance: counter negative gossip (+reputation, costs time)
   - Explanation: to specific NPCs (+relationship, -gossip spread)
   - Bribe: silence gossip source (-wealth, -gossip)

7. UI:
   - ProfileScreen: Gossip section (scrollable list)
   - Each gossip: content, type (icon), sentiment (color), spread count
   - Notification when new gossip about player
   - Reputation impact display

8. Gossip propagation algorithm:
   fun propagateGossip(gossip: Gossip, world: WorldState): WorldState {
     val sameLocation = world.npcs.filter { it.location == gossip.origin }
     sameLocation.forEach { npc ->
       if (rng.nextDouble() < 0.6) {
         npc.memory.add(gossip.distort())
       }
     }
     // Spread to adjacent locations over time
     // ...
   }
```

**After build:** Test gossip generation. Test propagation. Test counter-actions. Test reputation impact.

---

## Phase 4 Checklist

- [ ] All 6 regions implemented with locations
- [ ] Travel system working
- [ ] Region-specific events working
- [ ] Heir system implemented and tested
- [ ] Inheritance calculation correct
- [ ] Family reshape working
- [ ] Marriage system implemented
- [ ] Children birth and growth working
- [ ] Gossip network implemented
- [ ] Gossip propagation working
- [ ] No build errors
- [ ] Performance acceptable

## Next Phase
Proceed to Phase 5 (Launch) after all Phase 4 items are checked.
