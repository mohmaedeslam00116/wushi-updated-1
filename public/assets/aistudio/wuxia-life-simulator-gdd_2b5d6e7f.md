# 📜 خطة تطوير لعبة "وشيا: محاكي الحياة"
## Wuxia Life Simulator — Game Design Document (GDD)

**المنصة:** Android (Google AI Studio Build Mode)
**المحرك/الإطار:** Kotlin + Jetpack Compose (Material 3)
**النوع:** محاكي حياة نصي (Text-Based Life Simulator) في عالم ووشيا
**الإصدار:** 0.1 (مسودة تخطيط)
**التاريخ:** 26 نوفمبر 2026

---

## 1. نظرة عامة (Overview)

### 1.1 الفكرة (Elevator Pitch)

"وشيا: محاكي الحياة" هي لعبة محاكاة حياة نصية (Text-Based Life Simulator) على Android، تضع اللاعب في عالم ووشيا (Wuxia) — عالم فنون القتال الصينية، وال cultivation (الزراعة/التدريب)، والjianghu (الأنهار والبحيرات). اللاعب يبدأ life كطفل في عالم ووشيا، ويعيش حياة كاملة من الطفولة إلى الشيخوخة، متخذًا decisions that shape their cultivation, reputation, relationships, and destiny. كل حياة فريدة بفضل نظام seeded RNG، وكل choice has lasting consequences.

### 1.2 التفاصيل الأساسية

| العنصر | التفاصيل |
|--------|----------|
| **العنوان (العمل)** | وشيا: محاكي الحياة (Wuxia: Life Simulator) |
| **المنصة** | Android ( phones & tablets) |
| **المحرك** | Kotlin + Jetpack Compose (Material 3) |
| **النوع** | Text-Based Life Simulator / RPG |
| **التصنيف العمري** | 13+ (عنف فنون قتال، themes of revenge) |
| **اللغة** | العربية (مع دعم للإنجليزية لاحقًا) |
| **النمط** | Single-player، Offline-first |
| **الإلهام** | BitLife + Wuxia novels (Jin Yong, Gu Long) |
| **التطوير** | Google AI Studio Build Mode |
| **البيانات** | Firebase (Firestore + Auth + AI Logic) |

### 1.3 Fantasy (الأساس)

اللاعب يلعب دور شخص في عالم ووشيا — من "طفل عادي" إلى "أسطورة jianghu". Fantasy central: **"أنت تكتب قصتك الخاصة في عالم فنون القتال"**. اللاعب يقرر: هل يصبح بطلاً (xia)؟ شريرًا؟ متشردًا؟ إمبراطورًا؟ كل life path valid.

### 1.4 الميزات الأساسية (Core Pillars)

1. **النص كميكانيك (Text as Mechanic)** — كل شيء بالكلمات. الوصف، الاختيارات، النتائج. Imagination is the design feature.
2. **الاختيارات لها consequences (Consequences)** — decisions at 15 affect life at 45.
3. **الزراعة (Cultivation)** — نظام progression deeply tied to Wuxia lore.
4. **الـ Jianghu (العالم)** — world that reacts to player reputation.
5. **السرد (Narrative)** — emergent stories from system interactions.
6. **الإعادة (Replayability)** — seeded RNG, every life unique.

---

## 2. بناء العالم (World Building)

### 2.1 الجغرافيا (Geography)

**اسم العالم:** "Middle Kingdom" (الإمبراطورية الوسطى) — inspired by historical China but fictionalized.

**المناطق (Regions):**

| المنطقة | الوصف | التأثير |
|---------|-------|---------|
| **السهول المركزية (Central Plains)** | قلب الإمبراطورية، مدن، زراعة | Start region، متوسطة الخطر |
| **الجبال (Mountains)** | Wudang، Shaolin، Emei، Kunlun | Sects، cultivation resources، high danger |
| **الصحاري (Deserts)** | Northwest، قبائل بدوية | Trade routes، bandits، unique martial arts |
| **الأحراش (Forests)** | Hai-nin Forest، كائنات شيطانية | High danger، rare herbs، hidden masters |
| **السواحل (Coasts)** | Puertos، تجارة بحرية | Merchants، foreign goods، pirates |
| **الأراضي المجمدة (Cold Lands)** | North، tribes | Survival، unique martial arts |
| **الأنهار والبحيرات (Jianghu)** | "الأنهار والبحيرات" — the martial world itself | The stage for all martial drama |

**المدن الرئيسية:**
- **Imperial City (العاصمة)** — center of power، politics، exams
- **Luoyang** — martial hub، sects
- **Chengdu** — commerce، merchants
- **Yangzhou** — pleasure، culture، romance
- **Dunhuang** — frontier، trade routes

### 2.2 التاريخ (History)

**Timeline:**
- **Age of Chaos (عصر الفوضى)** — before the Empire، warlords، jianghu anarchic
- **Founding of the Empire (تأسيس الإمبراطورية)** — unification، civil service exams
- **Golden Age (العصر الذهبي)** — cultivation flourished، sects established
- **Decline (الانحدار)** — corruption، sects turning evil، demonic cults rising
- **Present Day (الحاضر)** — player's era، tension between Empire and Jianghu

**Key Historical Events:**
- The First Martial Tournament (البطولة الأولى)
- The Schism of the Nine Sects (انشقاق التسعة)
- The Demonic Cult Uprising (ثورة kulт)
- The Emperor's Decree (مرسوم الإمبراطور) — regulating martial arts

### 2.3 الفصائل (Factions)

**1. الإمبراطورية (The Empire)**
- Government، civil service، military
- Values: order، hierarchy، law
- Martial arts: military styles، imperial guards

**2. الطوائف الأرثوذكسية (Orthodox Sects)**
- Shaolin (شاؤولين) — Buddhist، discipline
- Wudang (وودانغ) — Daoist، internal arts
- Emei (إيميه) — female-dominated، compassion
- Kunlun (كونلون) — remote، mysterious
- Hua Shan (هواشان) — swordsmanship
- Dian Cang (ديانكانغ) — medicine + martial
- Kong Tong (كونغتونغ) — hidden، powerful
- Qing Cheng (تشينغتشنغ) — Daoist، nature

**3. الطوائف غير الأرثوذكسية (Unorthodox)**
- Beggar Sect (تسول) — information network
- Tang Clan (تـانغ) — poison، hidden weapons
- Five Poison Sect (السموم الخمسة) — toxins
- Iron Palm Sect (الكفة الحديدية) — brute force

**4. kulт الشيطاني (Demonic Cult)**
- Evil martial arts، qi deviation
- Values: power above all
- Antagonists usually

**5. الأسر (Clans)**
- Family-based martial lineages
- Hereditary techniques
- Bloodline pride

**6. المستقلون (Independents)**
- Wandering heroes (xia)
- Mercenaries
- Bandits

### 2.4 الهيكل الاجتماعي (Social Structure)

**الطبقات:**
1. **الإمبراطور وأسرته (Imperial Family)**
2. **النبلاء (Nobles)** — aristocrats
3. **العلماء (Scholars)** — civil service exam passers
4. **التجار (Merchants)** — wealthy but low status
5. **الحرفيون (Artisans)** — skilled workers
6. **الفلاحون (Peasants)** — majority
7. **الطبقة السفلى (Underclass)** — beggars، outcasts
8. **الjianghu (العالم القتالي)** — parallel society

**الـ Jianghu (الأنهار والبحيرات):**
- Parallel society of martial artists
- Own codes of honor (xia code)
- Own hierarchy (prestige، not rank)
- Own justice system (revenge، duels)
- Relationship with official government: tense but cooperative

### 2.5 الاقتصاد (Economy)

**العملات:**
- **Tong Bi (銅幣)** — copper، everyday
- **Yin Bi (銀幣)** — silver، 10 copper
- **Jin Bi (金幣)** — gold، 100 silver
- **Ling Shi (靈石)** — spirit stones، cultivation currency

**المصادر:**
- Zemeldar ( farming)
- Trade (caravans، ports)
- Martial arts (bounties، teaching، bodyguard)
- Cultivation (selling pills، artifacts)
- Crime (theft، extortion)

**التجارة:**
- Caravans between cities
- Black market (poison، forbidden manuals)
- Auctions (rare items)

### 2.6 الدين والفلسفة (Religion & Philosophy)

**الثلاثة طرق:**
1. **Daoism (ال道)** — naturalness، qi flow، wuwei
2. **Buddhism (ال佛)** — compassion، detachment، karmic retribution
3. **Confucianism (ال儒)** — hierarchy، duty، self-cultivation

**التأثير على martial arts:**
- Daoist styles: flowing، internal، natural
- Buddhist styles: defensive، compassionate، enduring
- Confucian styles: disciplined، hierarchical، ritualistic

### 2.7 نظام الزراعة (Cultivation System)

**الـ Daos (ال道):**

| Dao | الوصف | المستويات |
|-----|-------|-----------|
| **Martial Dao (武道)** | فنون قتال، mortal ceiling | 4 realms × stages |
| **Origin Dao (元道)** | cultivator true | 3 realms |
| **Spirit Dao (灵道)** | advanced، soul persists | 3 realms |
| **Profound Dao (玄道)** | emperor level | 3 realms |

**الـ Realms (المستويات) — Martial Dao:**

1. **Blood Circulation (搬血)** — body tempering
   - Refining Skin (炼皮)
   - Refining Muscle (炼肉)
   - Refining Sinew (炼筋)
   - Refining Bone (炼骨)

2. **Qi Accumulation (聚气)** — qi gathering
   - Unblocking Acupoints (通窍)
   - Opening Meridians (开脉)
   - Astral Manifestation (化罡)

3. **Inner Furnace (内炉)** — refining innards، Grandmaster
   - 5 levels (any order)

4. **Anāsrava (无漏)** — impurity-free body

**الـ Realms — Origin Dao:**
1. Grain Avoidance (辟谷) — no food needed
2. Origin Palace (元府) — dantian palace
3. Gathering Stars (聚星) — condense stars

**الـ Realms — Spirit Dao:**
1. Spiritual Manifestation (化灵)
2. Spiritual Incarnation (灵相)
3. Spiritual Revolution (灵轮)

**الـ Realms — Profound Dao:**
1. Profound Illumination (玄照)
2. Profound Serenity (玄幽)
3. Profound Unity (玄合)
   - Imperial Apex (皇极) — peak

**الـ 9 Ranks/Layers ( ranks within each realm):**
- Early-stage (初期)
- Middle-stage (中期)
- Late-stage (后期)
- Peak (巅峰)
- Half-step (半步) — between realms

**Qi Deviation (走火入魔):**
- Risk of improper cultivation
- Mental/physical collapse
- Moral corruption
- Obsession

### 2.8 الأماكن الرئيسية (Key Locations)

| المكان | الوصف | الأهمية |
|--------|-------|---------|
| **Shaolin Temple** | Buddhist martial arts، discipline | Training، quests |
| **Wudang Mountain** | Daoist internal arts | Cultivation resources |
| **Emei Mountain** | Female sect، compassion | Unique quests |
| **Kunlun Mountains** | Remote، mysterious | Hidden masters |
| **Imperial Palace** | Government center | Politics، exams |
| **Jianghu (rivers & lakes)** | The martial world | Encounters، duels |
| **Hidden valleys** | Secret training grounds | Rare discoveries |

### 2.9 الـ NPCs (Non-Player Characters)

**Archetypes:**
- **The Master (师父)** — mentor، lineage
- **The Rival (对手)** — competition
- **The Lover (爱人)** — romance
- **The Enemy (敌人)** — vendetta
- **The Friend (朋友)** — ally
- **The Beggar (乞丐)** — information network
- **The Merchant (商人)** — trade
- **The Official (官员)** — politics
- **The Hermit (隐士)** — hidden master
- **The Demon (恶魔)** — antagonist

---

## 3. حلقة اللعب (Core Game Loop)

### 3.1 الـ Loop (The Loop)

```
┌─────────────────────────────────────────────────┐
│                 AGE UP (Age Up)                 │
│                                                 │
│  1. Stats drift (age-based)                     │
│  2. Salary paid (if employed)                    │
│  3. Education milestones                        │
│  4. NPCs age (and may die)                      │
│  5. Death check                                 │
│  6. 1-3 seeded life events fire                 │
│  7. Cultivation progress (if training)          │
│  8. Jianghu events (reputation-based)           │
│                                                 │
│  Between years:                                 │
│  - Activities (training, social, crime, etc.)   │
│  - People (relationships)                       │
│  - Profile (stats, achievements)                │
└─────────────────────────────────────────────────┘
```

### 3.2 مراحل الحياة (Life Stages)

| المرحلة | العمر | الميزات |
|---------|-------|---------|
| **Infant (婴儿)** | 0-3 | No agency، family only |
| **Child (儿童)** | 4-12 | School begins، basic activities |
| **Teen (少年)** | 13-17 | Martial training begins، first jianghu encounters |
| **Young Adult (青年)** | 18-30 | Career، marriage، cultivation breakthroughs |
| **Adult (壮年)** | 31-50 | Mastery، leadership، legacy |
| **Senior (老年)** | 51-70 | Wisdom، teaching، retirement |
| **Elder (老者)** | 71+ | Death approaches، final legacy |

### 3.3 Age Up Mechanic

- **Button:** "Age Up" (推进一年)
- **Cost:** Free (but consumes a year)
- **Effects:** advances all systems by 1 year
- **Events:** 1-3 seeded events fire
- **Choice:** Player can do activities BEFORE aging

### 3.4 Activities (الأنشطة)

**Categories:**

| الفئة | الأنشطة |
|-------|---------|
| **Cultivation (修炼)** | Meditate، train martial arts، read manuals، breakthrough |
| **Social (社交)** | Spend time with NPCs، romance، make friends |
| **Career (事业)** | Work، study for exams، join sect |
| **Crime (犯罪)** | Steal، extort، assassinate |
| **Health (健康)** | Visit doctor، take medicine، rest |
| **Travel (旅行)** | Explore regions، find masters، quests |
| **Knowledge (知识)** | Read books، study philosophy، learn languages |
| **Combat (战斗)** | Practice duels، tournaments، self-defense |
| **Wealth (财富)** | Trade، invest، craft items |
| **Spirituality (灵性)** | Pray، pilgrimage، meditate in temples |

### 3.5 Events System (نظام الأحداث)

**Event Types:**

| النوع | الوصف | المثال |
|-------|-------|--------|
| **Flavor (تلوين)** | Simply happens، no choice | "You see a beautiful sunset" |
| **Decision (قرار)** | Player chooses | "A beggar asks for food. Give/Ignore/Rob" |
| **Skill Check (فحص مهارة)** | RNG based on stats | "Attempt to steal. Success/Fail" |
| **Long-term (طويل الأمد)** | Consequences later | "You insulted a sect leader. They remember." |
| **Random Encounter (لقاء عشوائي)** | Unexpected | "A mysterious stranger offers a manual" |
| **Milestone (معلم)** | Life milestone | "You turned 18. Time to choose a path." |

**Event Frequency:**
- 1-3 events per year (seeded)
- More during key life stages
- Fewer during routine periods

**Event Structure:**
```
Event {
  id: string
  title: string
  description: string
  ageRange: [min, max]
  conditions: { stats, reputation, location, ... }
  choices: [
    { text, consequences: { stats, reputation, items, ... } }
  ]
  followUp: Event? (chained events)
}
```

### 3.6 The Jianghu (العالم القتالي)

**Reputation System (السمعة):**

| السمعة | الوصف | التأثير |
|--------|-------|---------|
| **Unknown (مجهول)** | No one knows you | Default |
| **Notorious (سيئ السمعة)** | Known for evil | Hunted by heroes |
| **Feared (مخوف)** | Known for power | Avoided |
| **Respected (محترم)** | Known for honor | Allies approach |
| **Legendary (أسطوري)** | Famous hero/villain | Special encounters |
| **Mythical (خرافي)** | Beyond mortal | Rare، late game |

**Jianghu Events:**
- Sect invitations
- Duel challenges
- Bounty hunters
- Rumors & gossip
- Tournament invitations
- Master seeking disciples

---

## 4. نظام الشخصية (Character System)

### 4.1 Stats (الإحصائيات)

**Core Stats (0-100):**

| الإحصائية | الوصف | التأثير |
|-----------|-------|---------|
| **Qi (气)** | Internal energy | Cultivation power، technique strength |
| **Health (健康)** | Physical condition | Longevity، survival |
| **Smarts (智慧)** | Intelligence | Learning speed، strategy |
| **Looks (外貌)** | Appearance | Romance، social interactions |
| **Reputation (声望)** | Jianghu standing | Encounters، alliances |
| **Karma (业)** | Moral alignment | Event outcomes، afterlife |
| **Wealth (财富)** | Money | Resources، options |
| **Charisma (魅力)** | Social appeal | Leadership، romance |

### 4.2 Traits (السمات)

**Rolled at birth:**
- **Brave (شجاع)** — +combat، -caution
- **Cunning (محتال)** — +crime، -honor
- **Compassionate (رحيم)** — +karma، -ruthlessness
- **Ambitious (طموح)** — +cultivation speed، -contentment
- **Lazy (كسول)** — -training، +relaxation
- **Genius (عبقري)** — +learning، -social
- **Beautiful (جميل)** — +romance، -rivalry
- **Ugly (قبيح)** — -romance، +intimidation

### 4.3 Cultivation (الزراعة)

**Cultivation Level (مستوى الزراعة):**
- Dao → Realm → Stage → Rank
- Example: "Martial Dao → Qi Accumulation → Opening Meridians → Late-stage"

**Cultivation Stats:**
- **Qi Pool (气池)** — max qi capacity
- **Qi Regen (气恢复)** — qi recovery rate
- **Meridian Openness (经脉)** — cultivation efficiency
- **Body Purity (身体纯净)** — resistance to qi deviation
- **Comprehension (领悟)** — insight into techniques

**Breakthrough (突破):**
- Requires: sufficient qi + comprehension + resources
- Risk: qi deviation (failure)
- Success: new realm + stat boost
- Failure: injury، setback، possible death

**Cultivation Activities:**
- Meditate (冥想) — +qi pool
- Train martial arts (练武) — +technique skill
- Read manuals (读秘籍) — +comprehension
- Seek master (寻师) — breakthrough guidance
- Pilgrimage (朝圣) — +spiritual stats
- Dual cultivation (双修) — +qi with partner

### 4.4 Martial Arts (فنون القتال)

**Categories:**
1. **External (外功)** — physical، strength-based
2. **Internal (内功)** — qi-based، energy
3. **Movement (轻功)** — speed، agility
4. **Weapon (兵器)** — sword، spear، fist
5. **Forbidden (禁术)** — powerful but corrupting

**Techniques (招式):**
- Each technique has: name، description، power، qi cost، requirements
- Learning: from master، manual، or observation
- Mastery: practice → proficiency → mastery → perfection
- Combination: chain techniques for combos

**Styles (风格):**
- Shaolin Long Fist (少林长拳)
- Wudang Sword (武当剑法)
- Emei Palm (峨眉掌法)
- Tang Clan Hidden Weapons (唐门暗器)
- Beggar Sect Dog-Beating Staff (丐帮打狗棒)

### 4.5 Equipment (المعدات)

**Weapons:**
- Sword (剑) — balanced
- Saber (刀) — heavy، powerful
- Spear (枪) — reach
- Fist (拳) — unarmed
- Hidden weapons (暗器) — surprise

**Armor:**
- Robes (长袍) — light، flexible
- Armor (铠甲) — heavy، protective
- Treasures (法宝) — magical

**Items:**
- Pills (丹药) — cultivation boost
- Herbs (草药) — healing
- Manuals (秘籍) — technique learning
- Artifacts (神器) — powerful items

**Quality Tiers:**
- Common (普通) → Uncommon (优秀) → Rare (稀有) → Epic (史诗) → Legendary (传说) → Mythical (神话)

### 4.6 Body & Health (الجسم والصحة)

**Health System:**
- Health stat (0-100)
- Injuries (wounds، bruises، internal damage)
- Illnesses (acute، chronic)
- Aging effects (health declines after 50)
- Treatment (doctor، medicine، qi healing)

**Conditions:**
- Acute (急性) — clears on its own
- Chronic (慢性) — drains health over time
- Cured by treatment
- Worse with age

---

## 5. أنظمة Social (Social Systems)

### 5.1 Relationships (العلاقات)

**Relationship Types:**

| النوع | الوصف | Interactions |
|-------|-------|-------------|
| **Family (家人)** | Parents، siblings، spouse، children | Spend time، gift، argue، care |
| **Master (师父)** | Shifu، teacher | Learn، serve، respect |
| **Disciple (徒弟)** | Student | Teach، guide، discipline |
| **Friend (朋友)** | Close ally | Hang out، help، trust |
| **Rival (对手)** | Competitor | Compete، challenge، respect |
| **Enemy (敌人)** | Vendetta | Avoid، confront، kill |
| **Lover (爱人)** | Romantic partner | Date، marry، betray |
| **Acquaintance (相识)** | Casual | Greet، trade info |

**Relationship Meter (0-100):**
- Hostile (敌对): -100 to -50
- Cold (冷淡): -49 to -10
- Neutral (中立): -9 to 9
- Warm (友好): 10 to 49
- Close (亲密): 50 to 89
- Devoted (忠诚): 90 to 100

**Interactions:**
- Spend Time (花时间) — +relationship
- Gift (送礼) — +relationship، costs wealth
- Compliment (赞美) — +small
- Argue (争论) — -relationship
- Apologize (道歉) — +if wronged
- Betray (背叛) — -massive، may become enemy
- Save (拯救) — +massive
- Kill (击杀) — ends relationship، creates vendetta

### 5.2 Sect System (نظام الطوائف)

**Joining a Sect:**
- Age requirement (usually 12+)
- Reputation requirement
- Sect invitation OR application
- Initiation ceremony

**Sect Ranks:**
1. Outer Disciple (外门弟子)
2. Inner Disciple (内门弟子)
3. Core Disciple (核心弟子)
4. Elder (长老)
5. Sect Master (掌门)

**Sect Benefits:**
- Training grounds
- Manuals (techniques)
- Monthly stipend
- Protection (sect backs you)
- Reputation boost

**Sect Obligations:**
- Missions (sect tasks)
- Contributions (resources)
- Loyalty (can't betray)
- Rivalry (sect enemies)

**Sect Politics:**
- Internal factions
- Succession struggles
- Alliance/war with other sects

### 5.3 Marriage & Family (الزواج والأسرة)

**Marriage:**
- Courtship (追求) — spend time، gift
- Proposal (求婚) — requires high relationship
- Wedding (婚礼) — costs wealth، boosts reputation
- Spouse (配偶) — new relationship type

**Children:**
- Birth (出生) — after marriage
- Traits inherited (partially)
- Cultivation potential (inherited)
- Raising (抚养) — spend time، teach

**Family Dynamics:**
- Children grow up
- Can join sects
- Can inherit property
- Can continue bloodline (legacy)

**Generations (الأجيال):**
- On death، can continue as heir
- Heir inherits taxed wealth
- Family tree reshapes
- Generation counter

### 5.4 Gossip & Rumors (الشائعات)

**Gossip Network:**
- NPCs talk about player
- Reputation spreads
- Distortion over distance
- Player can counter (public appearances)

**Rumor Types:**
- True (true events)
- False (lies)
- Exaggerated (inflated)
- Mixed (partial truth)

---

## 6. الاقتصاد (Economy)

### 6.1 Currency (العملة)

- **Tong Bi (铜币)** — copper، everyday
- **Yin Bi (银币)** — silver، 10 copper
- **Jin Bi (金币)** — gold، 100 silver
- **Ling Shi (灵石)** — spirit stones، cultivation currency

### 6.2 Income Sources (مصادر الدخل)

| المصدر | الوصف | الدخل |
|--------|-------|-------|
| **Salary (工资)** | Job income | Monthly |
| **Bounties (赏金)** | Kill/capture targets | Per job |
| **Teaching (教学)** | Teach disciples | Per student |
| **Trade (贸易)** | Buy/sell goods | Per transaction |
| **Crafting (制造)** | Make items | Per item |
| **Loot (战利品)** | From combat | Per victory |
| **Gifts (礼物)** | From grateful NPCs | Occasional |

### 6.3 Expenses (المصروفات)

- Food (食物)
- Lodging (住宿)
- Training (训练) — equipment، pills
- Medical (医疗)
- Taxes (税)
- Sect dues (宗门费)

### 6.4 Assets (الأصول)

**Property (财产):**
- House (房屋) — living
- Shop (店铺) — income
- Land (土地) — farming
- Sect (宗门) — if sect master

**Items (物品):**
- Weapons (武器)
- Armor (防具)
- Pills (丹药)
- Manuals (秘籍)
- Treasures (法宝)

**Net Worth (净资产):**
- Sum of all assets
- Affects reputation
- Inherited (taxed) on death

### 6.5 Trading (التجارة)

**Markets:**
- Open market (公开市场) — standard
- Black market (黑市) — forbidden items
- Auction (拍卖) — rare items
- Sect exchange (宗门交易) — sect-only

**Trade Goods:**
- Herbs (草药)
- Minerals (矿石)
- Weapons (武器)
- Pills (丹药)
- Manuals (秘籍)
- Information (情报)

---

## 7. نظام Combat (Combat System)

### 7.1 Duel Mechanics (مبارزة)

**Combat Flow:**
1. Initiation (initiate or challenged)
2. Stance selection (stance)
3. Technique selection (technique)
4. Qi expenditure (qi cost)
5. Resolution (RNG + stats)
6. Outcome (win/lose/draw)

**Combat Stats:**
- Attack (攻击) — damage dealt
- Defense (防御) — damage reduced
- Speed (速度) — initiative
- Qi Power (气力) — technique power
- Stamina (耐力) — endurance

**Combat Modifiers:**
- Weapon quality
- Technique mastery
- Terrain
- Health status
- Reputation (intimidation)

### 7.2 Combat Outcomes (النتائج)

| النتيجة | التأثير |
|---------|---------|
| **Victory (胜利)** | +reputation، +loot، +experience |
| **Defeat (失败)** | -reputation، -health، possible death |
| **Draw (平局)** | No change، mutual respect |
| **Flee (逃跑)** | -reputation، survive |
| **Kill (击杀)** | +infamy، +loot، creates vendetta |

### 7.3 Tournament System (البطولات)

**Tournament Types:**
- Sect tournament (宗门比武)
- Jianghu tournament (江湖比武)
- Imperial tournament (皇家比武)
- Underground (地下比武)

**Rewards:**
- Title (称号)
- Prize money
- Reputation boost
- Rare items
- Sect recognition

### 7.4 Self-Defense (الدفاع عن النفس)

**Encounter Types:**
- Bandit (土匪) — random
- Sect enemy (宗门敌人) — reputation-based
- Assassin (刺客) — bounty-based
- Beast (妖兽) — location-based

**Options:**
- Fight (战斗)
- Flee (逃跑)
- Negotiate (谈判)
- Bribe (贿赂)

---

## 8. Events System (نظام الأحداث) — تفصيل

### 8.1 Event Categories (الفئات)

| الفئة | الوصف | التكرار |
|-------|-------|---------|
| **Life (生活)** | Daily life events | High |
| **Cultivation (修炼)** | Training breakthroughs | Medium |
| **Social (社交)** | Relationships، encounters | High |
| **Combat (战斗)** | Duels، battles | Medium |
| **Crime (犯罪)** | Illegal activities | Low-Medium |
| **Politics (政治)** | Sect/government | Low |
| **Random (随机)** | Unexpected | Low |
| **Milestone (里程碑)** | Life events | Once |

### 8.2 Event Count (عدد الأحداث)

**Target: 300+ events for MVP**

| الفئة | العدد المستهدف |
|-------|----------------|
| Life | 80 |
| Cultivation | 40 |
| Social | 60 |
| Combat | 30 |
| Crime | 25 |
| Politics | 20 |
| Random | 25 |
| Milestone | 20 |
| **Total** | **300** |

### 8.3 Event Authoring (تأليف الأحداث)

**Event Template:**
```json
{
  "id": "evt_cultivation_breakthrough_001",
  "title": "突破瓶颈",
  "description": "你在修炼时感到体内真气涌动...",
  "ageRange": [16, 60],
  "conditions": {
    "cultivationLevel": ">= Qi Accumulation",
    "qi": ">= 80"
  },
  "choices": [
    {
      "text": "全力突破",
      "consequences": {
        "qi": -30,
        "health": -10,
        "cultivationLevel": "+1",
        "chance": 0.6
      }
    },
    {
      "text": "稳扎稳打",
      "consequences": {
        "qi": -10,
        "cultivationLevel": "+0.5",
        "chance": 0.9
      }
    },
    {
      "text": "放弃",
      "consequences": {
        "qi": 0,
        "cultivationLevel": 0
      }
    }
  ],
  "followUp": "evt_cultivation_breakthrough_success"
}
```

### 8.4 Long-term Consequences (العواقب طويلة الأمد)

**Example:**
- Age 15: Insult a sect leader → sect remembers
- Age 25: Sect leader's disciple challenges you → harder fight
- Age 35: Sect leader dies → grudge transferred to successor
- Age 45: Final confrontation → reputation-based outcome

**Tracking:**
- Event flags (flags set by events)
- Relationship meters
- Reputation scores
- Item possession
- Location history

---

## 9. Progression & Legacy (التقدم والإرث)

### 9.1 Cultivation Progression (تقدم الزراعة)

**Progression Path:**
```
Child → Teen (first cultivation) → 
Young Adult (first breakthrough) → 
Adult (sect leadership) → 
Senior (mastery) → 
Elder (legacy)
```

**Milestones:**
- First qi sensation (14-16)
- First breakthrough (18-22)
- Sect membership (16-20)
- Master status (30-40)
- Grandmaster (50-60)
- Legendary (70+)

### 9.2 Achievements (الإنجازات)

**Categories:**
- Cultivation (cultivation milestones)
- Combat (victories، tournaments)
- Social (relationships، marriage)
- Wealth (net worth milestones)
- Crime (criminal acts)
- Exploration (locations discovered)
- Legacy (generations continued)

**Examples:**
- "First Breath" — first qi sensation
- "Breakthrough" — first realm breakthrough
- "Sect Master" — become sect leader
- "Legendary" — reach legendary reputation
- "Bloodline" — continue as heir
- "Immortal" — reach Profound Dao

### 9.3 Death & Legacy (الموت والإرث)

**Death Causes:**
- Old age (natural)
- Health depletion (illness/injury)
- Combat (killed)
- Execution (crime)
- Suicide (extreme despair)

**Legacy Screen:**
- Years lived
- Final stats
- Wealth
- Notable moments
- Achievements unlocked
- Ribbons earned

**Ribbons (الشرائط):**
- "Academic" — high smarts
- "Martial" — high cultivation
- "Social" — many relationships
- "Wealthy" — high net worth
- "Criminal" — crime-focused
- "Heroic" — high karma + reputation
- "Villainous" — low karma + feared
- "Long-lived" — 80+ years
- "Tragic" — died young

### 9.4 Heir System (نظام الوريث)

**On Death:**
1. Legacy screen
2. Option: Start new life OR Continue bloodline
3. If children exist: choose heir
4. Heir inherits:
   - Taxed wealth (above exemption)
   - Family reputation (partial)
   - Property (taxed)
   - Techniques (learned)
5. Family reshapes:
   - Spouse becomes parent
   - Other children become siblings
   - Generation counter +1

**Inheritance Tax:**
- Wealth above exemption taxed
- Property taxed
- Prevents dynasty money-printer

---

## 10. Architecture التقنية (Technical Architecture)

### 10.1 Google AI Studio Constraints (القيود)

**Limitations (from Google AI Studio docs):**
- ✅ Client-side only (no server runtime)
- ✅ Single-activity architecture
- ✅ Jetpack Compose only (Kotlin)
- ✅ No NDK/native code
- ✅ No Wear OS/Android TV
- ❌ No multiplayer (server-side)
- ❌ No secrets management (server-side)
- ❌ No Google Workspace APIs

**Implications:**
- All game logic runs on-device
- Data stored locally (Room) + Firebase cloud sync
- No real-time multiplayer
- AI features via Firebase AI Logic (client-side calls)

### 10.2 Tech Stack (المكدس التقني)

| Layer | Technology |
|-------|-----------|
| **UI** | Jetpack Compose + Material 3 |
| **Language** | Kotlin |
| **Architecture** | MVVM (ViewModel + StateFlow) |
| **Database** | Room (SQLite) + KSP |
| **Cloud Sync** | Firebase Firestore |
| **Auth** | Firebase Authentication (Google Sign-In) |
| **AI** | Firebase AI Logic (Gemini) |
| **DI** | Hilt (optional) |
| **Navigation** | Compose Navigation |
| **State** | StateFlow + Compose State |
| **RNG** | Seeded (kotlinx.random) |
| **Serialization** | kotlinx.serialization |

### 10.3 Project Structure (هيكل المشروع)

```
app/
├── src/main/
│   ├── java/com/wuxialife/
│   │   ├── data/
│   │   │   ├── model/          # Data classes
│   │   │   ├── db/             # Room entities & DAOs
│   │   │   ├── repository/     # Data repositories
│   │   │   └── firebase/       # Firebase integration
│   │   ├── domain/
│   │   │   ├── engine/         # Game engine (simulation)
│   │   │   ├── events/         # Event system
│   │   │   ├── cultivation/    # Cultivation logic
│   │   │   └── combat/         # Combat resolution
│   │   ├── ui/
│   │   │   ├── screens/        # Compose screens
│   │   │   ├── components/     # Reusable components
│   │   │   ├── theme/          # Material 3 theme
│   │   │   └── navigation/     # Nav graph
│   │   └── util/               # Utilities
│   ├── res/
│   │   ├── values/             # Strings, colors, dims
│   │   ├── drawable/           # Icons, images
│   │   └── raw/                # JSON content (events, etc.)
│   └── AndroidManifest.xml
├── build.gradle.kts
└── ...
```

### 10.4 Data Model (نموذج البيانات)

**Core Entities:**

```kotlin
// Character
data class Character(
    val id: String,
    val name: String,
    val gender: Gender,
    val birthYear: Int,
    val currentAge: Int,
    val stats: Stats,
    val traits: List<Trait>,
    val cultivation: Cultivation,
    val reputation: Reputation,
    val wealth: Wealth,
    val location: Location,
    val relationships: List<Relationship>,
    val inventory: Inventory,
    val achievements: List<Achievement>,
    val flags: Set<String>  // event flags
)

// Stats
data class Stats(
    val qi: Int,           // 0-100
    val health: Int,       // 0-100
    val smarts: Int,       // 0-100
    val looks: Int,        // 0-100
    val reputation: Int,   // 0-100
    val karma: Int,        // -100 to 100
    val wealth: Long,      // money
    val charisma: Int      // 0-100
)

// Cultivation
data class Cultivation(
    val dao: Dao,          // Martial, Origin, Spirit, Profound
    val realm: Realm,      // current realm
    val stage: Stage,      // Early, Middle, Late, Peak
    val qiPool: Int,       // max qi
    val qiCurrent: Int,    // current qi
    val meridians: Int,    // openness 0-100
    val bodyPurity: Int,   // 0-100
    val comprehension: Int // 0-100
)

// Event
data class Event(
    val id: String,
    val title: String,
    val description: String,
    val ageRange: IntRange,
    val conditions: Conditions,
    val choices: List<Choice>,
    val followUp: String?  // event id
)

// Relationship
data class Relationship(
    val npcId: String,
    val type: RelationshipType,
    val meter: Int,        // -100 to 100
    val history: List<Interaction>
)
```

### 10.5 Seeded RNG (العشوائية المحددة)

**Purpose:** Reproducible lives (replay identical life)

**Implementation:**
```kotlin
class SeededRNG(seed: Long) {
    private val random = Random(seed)
    
    fun nextInt(range: IntRange): Int = random.nextInt(range.first, range.last + 1)
    fun nextDouble(): Double = random.nextDouble()
    fun nextBoolean(probability: Double): Boolean = random.nextDouble() < probability
    fun shuffle(list: List<T>): List<T> = list.shuffled(random)
}
```

**Usage:**
- Life seed = hash(character birth details)
- All RNG calls use this seed
- Same seed = same life (with same choices)

### 10.6 Firebase Integration (تكامل Firebase)

**Enabled Services:**
- **Firestore** — cloud save sync
- **Authentication** — Google Sign-In
- **AI Logic** — Gemini for dynamic content (optional)

**Firestore Structure:**
```
users/{userId}/
  ├── saves/{saveId}/
  │   ├── character (doc)
  │   ├── events (collection)
  │   ├── relationships (collection)
  │   └── metadata (doc)
  └── settings (doc)
```

**Security Rules:**
- Users can only read/write their own data
- No cross-user access

### 10.7 Content Delivery (تسليم المحتوى)

**Local Content:**
- Events: JSON files in `res/raw/`
- Locations: JSON
- Sects: JSON
- Martial arts: JSON
- NPCs: JSON templates

**Dynamic Content (optional):**
- Gemini generates event descriptions
- Gemini generates NPC dialogue
- Gemini generates quest descriptions

**Content Loading:**
- Load all JSON at startup
- Cache in memory
- Update via app update (new content)

---

## 11. خطة المحتوى (Content Plan)

### 11.1 MVP (Minimum Viable Product)

**Scope:**
- 1 region (Central Plains)
- 3 sects (Shaolin، Wudang، Beggar)
- 50 events
- 20 martial arts techniques
- 10 NPCs (archetypes)
- Basic cultivation (Martial Dao only)
- Basic relationships
- Basic combat
- Death & legacy (no heir system)

**Timeline: 4-6 weeks**

### 11.2 v1.0 (Full Release)

**Scope:**
- All regions (6)
- All sects (8+)
- 300+ events
- 100+ techniques
- 50+ NPCs
- Full cultivation (all Daos)
- Full relationships (marriage، children)
- Full combat (tournaments)
- Death & legacy + heir system
- Gossip network
- Economy (full)

**Timeline: 3-4 months**

### 11.3 v1.1+ (Post-Launch)

- More events (500+)
- More regions
- More sects
- Dynamic content (Gemini)
- Achievements expansion
- New game modes
- Cloud sync improvements

### 11.4 Content Counts (أعداد المحتوى)

| المحتوى | MVP | v1.0 | v1.1+ |
|---------|-----|------|-------|
| Regions | 1 | 6 | 8 |
| Sects | 3 | 8 | 12 |
| Events | 50 | 300 | 500 |
| Techniques | 20 | 100 | 200 |
| NPCs (templates) | 10 | 50 | 100 |
| Items | 30 | 150 | 300 |
| Locations | 10 | 50 | 100 |
| Martial Arts Styles | 3 | 10 | 20 |

---

## 12. خارطة الطريق (Development Roadmap)

### 12.1 Phase 1: Foundation (الأساس) — 2 weeks

- [ ] Set up Google AI Studio project
- [ ] Configure Firebase (Auth + Firestore)
- [ ] Create project structure (Kotlin + Compose)
- [ ] Implement data models (Character، Stats، etc.)
- [ ] Implement Room database
- [ ] Implement seeded RNG
- [ ] Create basic UI (theme، navigation)
- [ ] Implement Age Up mechanic
- [ ] Implement basic stats display

### 12.2 Phase 2: Core Gameplay (اللعب الأساسي) — 3 weeks

- [ ] Implement event system
- [ ] Author 50 MVP events
- [ ] Implement choice resolution
- [ ] Implement cultivation system (Martial Dao)
- [ ] Implement breakthrough mechanic
- [ ] Implement basic relationships
- [ ] Implement activities (training، social)
- [ ] Implement death & legacy (basic)

### 12.3 Phase 3: Content & Polish (المحتوى والصقل) — 3 weeks

- [ ] Add more events (to 100)
- [ ] Add more sects (to 5)
- [ ] Add more techniques (to 40)
- [ ] Implement combat system
- [ ] Implement economy (basic)
- [ ] Implement gossip network
- [ ] Polish UI/UX
- [ ] Bug fixing

### 12.4 Phase 4: Full Release (الإصدار الكامل) — 4 weeks

- [ ] Add all regions
- [ ] Add all sects
- [ ] Author 300+ events
- [ ] Implement heir system
- [ ] Implement full cultivation (all Daos)
- [ ] Implement marriage & children
- [ ] Implement tournaments
- [ ] Cloud sync
- [ ] Testing & QA

### 12.5 Phase 5: Launch (الإطلاق) — 1 week

- [ ] Final testing
- [ ] Play Store submission (internal testing)
- [ ] Marketing materials
- [ ] Launch

**Total: ~13 weeks (3 months)**

---

## 13. المخاطر والقيود (Risks & Limitations)

### 13.1 Google AI Studio Limitations

| القيود | التأثير | التخفيف |
|--------|---------|---------|
| Client-side only | No multiplayer | Design around single-player |
| Single-activity | Complex navigation | Use Compose Navigation |
| No NDK | No native performance | Kotlin is fast enough |
| No server runtime | No secrets | Use Firebase AI Logic |
| Daily limits | Development speed | Plan ahead، batch work |

### 13.2 Technical Risks

| المخاطرة | التخفيف |
|----------|---------|
| Performance (large event DB) | Lazy loading، pagination |
| Save corruption | Atomic writes، backups |
| Content quality (AI-generated) | Human review، editing |
| Balance (RNG) | Extensive playtesting |
| Localization (Arabic) | RTL support، testing |

### 13.3 Content Risks

| المخاطرة | التخفيف |
|----------|---------|
| Event quality inconsistent | Style guide، review process |
| Cultural sensitivity | Research، consultant review |
| Repetition (events) | Large event pool، variety |
| Pacing (too slow/fast) | Playtesting، tuning |

---

## 14. Google AI Studio — Prompt Strategy

### 14.1 Initial Prompt (الطلب الأولي)

```
Build a text-based life simulator Android app set in a Wuxia (Chinese martial arts) world. 

Core features:
- Character creation (name, gender, traits)
- Age Up mechanic (advance one year)
- 4 core stats: Qi, Health, Smarts, Looks
- Cultivation system (Martial Dao with realms: Blood Circulation, Qi Accumulation, Inner Furnace, Anāsrava)
- Event system (seeded, 1-3 events per year)
- Relationships (family, master, friend, rival, enemy)
- Activities (cultivation training, social, crime, health)
- Death & legacy screen
- Seeded RNG for reproducible lives
- Room database for local saves
- Jetpack Compose + Material 3 UI
- Dark theme with martial arts aesthetic

Start with MVP: 1 region, 3 sects, 50 events, basic cultivation.
```

### 14.2 Iteration Prompts (التحسينات)

**After MVP:**
```
Add more events (to 100). Add sect system with 5 sects. Add combat system with duels. Add economy with currency and trading. Add gossip network.
```

**For content:**
```
Generate 50 more Wuxia life events covering: childhood, cultivation breakthroughs, romance, sect politics, crime, tournaments. Each event should have 2-4 choices with consequences.
```

**For polish:**
```
Improve the UI with better typography, animations for stat changes, and a martial arts themed color palette (dark red, gold, black).
```

### 14.3 Firebase Setup Prompt

```
Enable Firebase integration: Firestore for cloud saves, Authentication for Google Sign-In, and AI Logic for dynamic event generation. Configure security rules so users can only access their own data.
```

---

## 15. مراجع (References)

### 15.1 بحث (Research Sources)

1. Google AI Studio Android Docs — https://aistudio.google.com/docs/aistudio-android
2. Google AI Studio Build Mode — https://ai.google.dev/gemini-api/docs/aistudio-build-mode
3. The Verge — "I can't believe how fast Google vibe coded my first Android app" (2026)
4. WuxiaSociety — "Martial arts in wuxia: techniques, cultivation, and philosophy"
5. Wuxiaworld — General Glossary of Terms (Wuxia/Xianxia)
6. Game Design Skills — "Text-Based Game Design"
7. BitLife Wiki — Activities, Stats, Life Stages
8. Level Winner — BitLife Guide
9. iWrity — "How to Write Wuxia Fiction"
10. Empire of the Jade Fist — Wuxia RPG setting
11. GDTLancer — Game Design Document (simulation architecture)
12. AI RPG Engine — DESIGN.md (modular engine architecture)
13. Autonomous World — NPC simulation concepts

### 15.2 إلهام (Inspiration)

- **BitLife** — life simulator mechanics
- **Fallen London** — text-based RPG depth
- **80 Days** — narrative travel
- **Sunless Sea** — emergent narrative
- **Jin Yong novels** — Wuxia world-building
- **Gu Long novels** — Wuxia mystery
- **Xianxia novels** — cultivation systems

---

## 16. الخلاصة (Summary)

"وشيا: محاكي الحياة" هي لعبة محاكاة حياة نصية (Text-Based Life Simulator) على Android، تضع اللاعب في عالم ووشيا (Wuxia). اللاعب يعيش life كاملة من الطفولة إلى الشيخوخة، متخذًا decisions that shape their cultivation, reputation, relationships, and destiny. كل حياة فريدة بفضل seeded RNG.

**الميزات الأساسية:**
- نظام زراعة (cultivation) deeply tied to Wuxia lore
- نظام أحداث (300+ events) with long-term consequences
- نظام علاقات (relationships) with marriage، children، legacy
- نظام jianghu (reputation) that reacts to player actions
- نظام combat (duels، tournaments)
- نظام economy (currency، trading، assets)
- نظام legacy (death، heir، generations)

**التطوير:**
- Google AI Studio Build Mode
- Kotlin + Jetpack Compose
- Firebase (Firestore + Auth + AI Logic)
- Room database for local saves
- Seeded RNG for reproducible lives

**الجدول:**
- MVP: 4-6 weeks
- v1.0: 3-4 months
- v1.1+: post-launch

**الملف (File):** `wuxia-life-simulator-gdd.md`

---

*تم إعداد هذا المستند بواسطة وكيل البحث (Deep Research Agent) في 26 نوفمبر 2026.*
*المصادر: Google AI Studio Docs، WuxiaSociety، Wuxiaworld، BitLife Wiki، Game Design Skills، و 15+ مصدر آخر.*
