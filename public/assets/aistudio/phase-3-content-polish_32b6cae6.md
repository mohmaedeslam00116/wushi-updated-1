# Phase 3: Content & Polish (المحتوى والصقل)
## WuxiaLife — Google AI Studio Prompts

**Duration:** 3 weeks
**Goal:** 50+ events, 5 sects, 20 techniques, UI polish
**Prerequisite:** Phase 2 complete

---

## Prompt 3.1: Event Content (50 MVP Events)

```
Generate 50 Wuxia life events for WuxiaLife in JSON format. Cover these categories:

1. Childhood (10 events, ages 4-17):
   - First qi sensation (age 14-16): "你在修炼时感到体内有气流涌动..."
   - Meeting a master (age 12-18): "一位老者在路边观察你..."
   - School bully (age 8-14): "学校里有个同学总是欺负你..."
   - Family conflict (age 10-16): "父母因你的未来争吵..."
   - Discovery of talent (age 12-17): "你发现自己在某方面有天赋..."
   - First fight (age 10-16): "你和另一个孩子打了一架..."
   - Sibling rivalry (age 8-16): "你和兄弟姐妹竞争..."
   - Village festival (age 6-16): "村里举办节日..."
   - Strange dream (age 10-16): "你做了一个奇怪的梦..."
   - Lost in forest (age 8-14): "你在森林里迷路了..."

2. Cultivation (10 events, ages 14-60):
   - Training breakthrough (age 16-40): "修炼时感到瓶颈松动..."
   - Qi deviation (age 16-50): "修炼出错，真气暴走..."
   - Finding a manual (age 16-40): "在旧书店发现秘籍..."
   - Master's test (age 16-30): "师父给你一个考验..."
   - Sect invitation (age 12-25): "宗门长老注意到你..."
   - Forbidden technique (age 20-40): "发现禁忌武功..."
   - Meditation insight (age 18-50): "冥想中有所领悟..."
   - Body tempering (age 14-30): "苦练外功..."
   - Dual cultivation (age 18-40): "遇到可以双修的伴侣..."
   - Cultivation plateau (age 25-50): "修炼停滞不前..."

3. Social (10 events, ages 12-60):
   - Making a friend (age 12-30): "在旅途中遇到同路人..."
   - First romance (age 16-30): "遇到让你心动的人..."
   - Rival challenge (age 16-40): "有人向你发出挑战..."
   - Betrayal (age 18-50): "信任的人背叛了你..."
   - Rescue (age 16-50): "你救了一个人..."
   - Marriage proposal (age 18-40): "有人向你求婚..."
   - Friendship conflict (age 16-50): "和朋友产生矛盾..."
   - Mentor's death (age 20-60): "师父去世..."
   - Reunion (age 25-60): "多年未见的朋友..."
   - Gossip (age 16-60): "关于你的谣言传播..."

4. Combat (5 events, ages 14-60):
   - Bandit encounter (age 14-60): "遇到山贼..."
   - Duel challenge (age 16-50): "有人挑战你比武..."
   - Tournament (age 16-40): "江湖比武大会..."
   - Self-defense (age 14-60): "被迫自卫..."
   - War participation (age 18-40): "被征召参加战争..."

5. Crime (5 events, ages 12-60):
   - Theft attempt (age 12-40): "偷窃机会..."
   - Extortion (age 16-50): "勒索 richer..."
   - Assassination (age 18-50): "接受暗杀任务..."
   - Prison (age 16-60): "被投入监狱..."
   - Redemption (age 20-60): "赎罪机会..."

6. Politics (5 events, ages 18-60):
   - Sect politics (age 18-50): "宗门内部斗争..."
   - Imperial exam (age 18-30): "参加科举..."
   - Alliance (age 20-50): "宗门联盟..."
   - Betrayal (age 20-60): "被盟友背叛..."
   - Leadership (age 30-60): "成为领袖..."

7. Random (5 events, ages 0-70):
   - Mysterious stranger (age 10-60): "遇到神秘人..."
   - Hidden treasure (age 12-50): "发现隐藏宝藏..."
   - Natural disaster (age 0-70): "自然灾害..."
   - Fortune teller (age 10-60): "算命先生..."
   - Animal encounter (age 8-60): "遇到神奇动物..."

Each event JSON should have:
- id, title (Chinese), titleAr (Arabic), description (Chinese), descriptionAr (Arabic)
- ageRange: [min, max]
- conditions: { stats, location, sect, flags, age }
- choices: array of { text, textAr, requirements, chance, successConsequences, failureConsequences }
- followUp: string or null

Consequences format:
{ "qi": -30, "health": -10, "reputation": 5, "wealth": 100, "items": ["pill_qi"], "flags": ["breakthrough_success"], "relationships": {"npc_001": 10} }

Store in res/raw/events/mvp_events.json
```

**After build:** Verify all 50 events load. Test event selection by age. Test conditions filtering.

---

## Prompt 3.2: Sect Content

```
Create sect data for WuxiaLife (5 sects for MVP) in JSON format:

1. Shaolin (少林派):
   - id: "sect_shaolin"
   - name: "少林派", nameAr: "شاؤولين"
   - type: "orthodox_buddhist"
   - location: "Songshan Mountain"
   - specialty: "Fist techniques, discipline, healing"
   - description: "Ancient Buddhist martial arts sect known for discipline and compassion"
   - joiningRequirements: { age: 12, reputation: 10, cultivation: "Blood Circulation" }
   - ranks: ["Outer Disciple", "Inner Disciple", "Core Disciple", "Elder", "Abbot"]
   - benefits: { training: true, healing: true, reputation: 10, stipend: 50 }
   - obligations: ["missions", "discipline", "no_killing", "meditation"]
   - enemies: ["sect_demonic"]
   - allies: ["sect_wudang", "sect_emei"]

2. Wudang (武当派):
   - id: "sect_wudang"
   - type: "orthodox_daoist"
   - specialty: "Sword, internal arts, tai chi, longevity"
   - benefits: { internal_cultivation: true, longevity: true, reputation: 10, stipend: 50 }
   - obligations: ["meditation", "balance", "no_extremes"]

3. Beggar Sect (丐帮):
   - id: "sect_beggar"
   - type: "unorthodox"
   - specialty: "Information network, staff techniques, freedom"
   - benefits: { info_network: true, freedom: true, reputation: 5, stipend: 30 }
   - obligations: ["begging", "missions", "info_gathering"]

4. Tang Clan (唐门):
   - id: "sect_tang"
   - type: "unorthodox"
   - specialty: "Poison, hidden weapons, wealth"
   - benefits: { unique_techniques: true, wealth: true, reputation: 5, stipend: 80 }
   - obligations: ["secrecy", "loyalty", "no_betrayal"]

5. Emei (峨眉派):
   - id: "sect_emei"
   - type: "orthodox_buddhist_female"
   - specialty: "Sword, compassion, healing"
   - benefits: { healing: true, female_training: true, reputation: 10, stipend: 50 }
   - obligations: ["compassion", "no_cruelty", "female_only"]

Store in res/raw/sects/mvp_sects.json

Also implement:
- Sect joining flow (application → initiation → rank progression)
- Sect benefits application (monthly stipend, training grounds)
- Sect obligations (missions, contributions)
- Sect politics (alliances, wars)
```

**After build:** Test sect joining. Test benefits application. Test rank progression.

---

## Prompt 3.3: Martial Arts Content

```
Create martial arts data for WuxiaLife (20 techniques for MVP) in JSON format:

Categories and counts:
1. External (外功) — 5 techniques
2. Internal (内功) — 5 techniques
3. Movement (轻功) — 3 techniques
4. Weapon (兵器) — 5 techniques
5. Forbidden (禁术) — 2 techniques

Each technique should have:
- id, name (Chinese), nameAr (Arabic)
- category: "external"/"internal"/"movement"/"weapon"/"forbidden"
- style: sect id or "general"
- power: Int (1-100)
- qiCost: Int (0-50)
- requirements: { cultivationLevel: string, stats: { qi: Int, smarts: Int } }
- description: String (Chinese), descriptionAr: String (Arabic)
- masteryLevels: ["Novice", "Proficient", "Master", "Perfected"]
- combos: List<String> (technique ids that chain)
- effects: { damage: Int, buff: String?, debuff: String? }

Sample techniques:

External:
1. "少林长拳" (Shaolin Long Fist) — power 30, qiCost 5, style shaolin
2. "铁砂掌" (Iron Sand Palm) — power 40, qiCost 8, style general
3. "罗汉拳" (Arhat Fist) — power 35, qiCost 6, style shaolin
4. "虎鹤双形" (Tiger Crane Form) — power 45, qiCost 10, style general
5. "大力金刚指" (Vajra Finger) — power 50, qiCost 12, style shaolin

Internal:
6. "武当内功" (Wudang Internal) — power 20, qiCost 0, style wudang, buff: "qi_regen +20%"
7. "九阳神功" (Nine Yang Divine) — power 25, qiCost 0, style general, buff: "body_purity +10"
8. "易筋经" (Muscle Change Classic) — power 15, qiCost 0, style shaolin, buff: "health +10"
9. "乾坤大挪移" (Heavenly Shift) — power 30, qiCost 15, style general, effect: "redirect_attack"
10. "北冥神功" (Northern Darkness) — power 20, qiCost 0, style general, effect: "absorb_qi"

Movement:
11. "凌波微步" (Lingbo Steps) — power 0, qiCost 5, style general, buff: "dodge +30%"
12. "梯云纵" (Cloud Ladder) — power 0, qiCost 8, style wudang, buff: "jump +50%"
13. "神行百变" (Hundred Changes) — power 0, qiCost 10, style general, buff: "stealth +40%"

Weapon:
14. "武当剑法" (Wudang Sword) — power 40, qiCost 8, style wudang
15. "达摩剑" (Damo Sword) — power 45, qiCost 10, style shaolin
16. "唐门暗器" (Tang Hidden Weapons) — power 35, qiCost 6, style tang
17. "打狗棒法" (Dog-Beating Staff) — power 40, qiCost 8, style beggar
18. "峨眉剑法" (Emei Sword) — power 42, qiCost 9, style emei

Forbidden:
19. "吸星大法" (Star Absorption) — power 60, qiCost 20, style general, debuff: "qi_deviation_risk +50%"
20. "化功大法" (Dissolving Power) — power 55, qiCost 15, style general, debuff: "karma -10"

Store in res/raw/martial_arts/mvp_techniques.json

Also implement:
- Technique learning (from master, manual, or observation)
- Proficiency tracking (0-100%)
- Mastery levels (Novice/Proficient/Master/Perfected)
- Combo system (chain techniques for bonus damage)
```

**After build:** Test technique learning. Test proficiency gain. Test combo system.

---

## Prompt 3.4: UI Polish

```
Polish the UI for WuxiaLife:

1. Animations (ui/animation/):
   - StatBar: animate fill with tween(300ms, FastOutSlowInEasing)
   - LifeFeedItem: slide in from bottom with fade (200ms)
   - AgeUpButton: scale pulse on tap (150ms, spring)
   - EventDialog: choices slide in staggered (100ms delay each)
   - CultivationLevel: glow effect on breakthrough (infiniteRepeatable)
   - DeathScreen: fade to black (500ms) then text appears

2. Typography:
   - Display: Noto Serif SC, 32sp, bold, gold
   - Headline: Noto Serif SC, 24sp, bold, rice paper
   - Body: Noto Sans SC, 16sp, regular, rice paper 80%
   - Label: Noto Sans SC, 12sp, regular, rice paper 60%

3. Spacing and layout:
   - Base grid: 8dp
   - Card padding: 16dp
   - Card radius: 8dp
   - Touch target min: 48dp
   - Section spacing: 24dp
   - Screen padding: 16dp

4. Dark theme refinements:
   - Background: #0D0D0D
   - Surface: #1A1A1A
   - Surface variant: #2D2D2D
   - Border: #4A4A4A
   - Text primary: #F5F5DC
   - Text secondary: #F5F5DC (80%)
   - Text tertiary: #F5F5DC (60%)

5. Accessibility:
   - Content descriptions on all interactive elements
   - Min 4.5:1 contrast ratio
   - Font scaling support (up to 200%)
   - Reduced motion option (disable animations, keep fades)
   - RTL support for Arabic

6. Haptic feedback:
   - Button tap: light haptic
   - Stat change: medium haptic
   - Breakthrough: heavy haptic
   - Death: long haptic

7. Sound (optional):
   - Button tap: subtle click
   - Stat increase: positive chime
   - Stat decrease: negative tone
   - Breakthrough: dramatic sound
   - Death: somber tone
```

**After build:** Test all animations. Test dark theme. Test accessibility (font scaling, reduced motion).

---

## Phase 3 Checklist

- [ ] 50 events loaded and tested
- [ ] 5 sects implemented with joining flow
- [ ] 20 techniques with learning and proficiency
- [ ] UI polish applied (animations, typography, spacing)
- [ ] Accessibility tested
- [ ] Haptic feedback working
- [ ] No build errors
- [ ] Performance acceptable (no jank)

## Next Phase
Proceed to Phase 4 (Full Release) after all Phase 3 items are checked.
