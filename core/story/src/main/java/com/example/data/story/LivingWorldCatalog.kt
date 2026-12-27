package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.model.RumorTone

/**
 * Living World content catalog (story overhaul 2026-12-26).
 *
 * Causal chains: a choice at stage 0 is remembered (branch + NPC name) and
 * stage 1/2 return years later shaped by that branch. Content is original,
 * Arabic-first with English/Chinese mirrors, and deliberately modest in
 * rewards — the payoff is narrative, not stat inflation.
 *
 * Choice order in every stage is fixed: [kind, cruel/cunning, neutral] and
 * [ChainStage.branches] maps choice index -> remembered branch + delay.
 */

data class ChainChoiceBranch(
    val branch: EchoBranch,
    val delayYears: IntRange
)

data class ChainStage(
    /**
     * Id of the [GameEvent] [build] produces. This is the identity the
     * engine uses to match a resolved event back to its exact chain +
     * stage thread, instead of guessing "the first due echo".
     */
    val eventId: String,
    val branches: List<ChainChoiceBranch>,
    val build: (branch: EchoBranch, npcName: String) -> GameEvent
)

/** A chain stage addressed by its event id (see [LivingWorldCatalog.chainsByEventId]). */
data class ChainStageRef(
    val chain: CausalChain,
    val stageIndex: Int,
    val stage: ChainStage
)

data class CausalChain(
    val id: String,
    val minAge: Int,
    val maxAge: Int,
    val weight: Double,
    val npcNames: List<String>,
    val stages: List<ChainStage>
)

internal fun lwChoice(
    ar: String, en: String, zh: String,
    success: EventConsequences,
    chance: Double = 1.0,
    failure: EventConsequences = EventConsequences()
) = EventChoice(
    textEn = en, textAr = ar, textZh = zh,
    chance = chance,
    successConsequences = success,
    failureConsequences = failure
)

internal fun lwEvent(
    id: String, category: String,
    titleAr: String, titleEn: String, titleZh: String,
    descAr: String, descEn: String, descZh: String,
    choices: List<EventChoice>
) = GameEvent(
    id = id, category = category,
    titleEn = titleEn, titleAr = titleAr, titleZh = titleZh,
    descriptionEn = descEn, descriptionAr = descAr, descriptionZh = descZh,
    minAge = 0, maxAge = 300, choices = choices
)

object LivingWorldCatalog {

    val chains: List<CausalChain> = listOf(
        orphanSwordChain(),
        poisonedWellChain(),
        stolenManualChain(),
        beggarElderChain(),
        rivalDiscipleChain(),
        floodedVillageChain(),
        // One file per chain under core/story (Chain*.kt).
        saltCaravanChain(),
        expelledDiscipleChain(),
        ferryTollChain(),
        forgedLetterChain(),
        fallenStandardChain(),
        apothecaryApprenticeChain()
    )

    val chainsById: Map<String, CausalChain> by lazy { chains.associateBy { it.id } }

    /** Stage event id -> the exact chain + stage that produced it. */
    val chainsByEventId: Map<String, ChainStageRef> by lazy {
        chains.flatMap { chain ->
            chain.stages.mapIndexed { index, stage ->
                stage.eventId to ChainStageRef(chain, index, stage)
            }
        }.toMap()
    }

    /** Rumor topics: id -> (tone, ar, en, zh) templates with {name} placeholder. */
    data class RumorTopic(val id: String, val tone: RumorTone, val ar: String, val en: String, val zh: String)

    val rumorTopics: List<RumorTopic> = listOf(
        RumorTopic("rumor_sword_god", RumorTone.HEROIC,
            "يُقال إن {name} أوقف سيفًا بيديه العاريتين في السوق",
            "They say {name} stopped a sword bare-handed in the market",
            "据说{name}在市集徒手接剑"),
        RumorTopic("rumor_secret_heir", RumorTone.SCANDALOUS,
            "تهمس الحانات أن {name} وريث سرّي لعشيرة منفية",
            "Taverns whisper {name} is the secret heir of an exiled clan",
            "酒馆传言{name}是流放世家的秘密继承人"),
        RumorTopic("rumor_demon_heart", RumorTone.TERRIFYING,
            "يُحذَّر الأطفال من {name} صاحب القلب الشيطاني",
            "Children are warned about {name}, the demon-hearted one",
            "孩童被警告远离魔心{name}"),
        RumorTopic("rumor_fell_in_latrine", RumorTone.RIDICULOUS,
            "يضحك الرواة أن {name} سقط في حفرة أثناء مطاردة لص",
            "Storytellers laugh that {name} fell into a pit chasing a thief",
            "说书人笑谈{name}追贼跌入坑中"),
        RumorTopic("rumor_immortal_pill", RumorTone.HEROIC,
            "يُقال إن {name} يحمل حبة خلود في كُمّه",
            "They say {name} carries an immortality pill in a sleeve",
            "据说{name}袖中藏有长生丹"),
        RumorTopic("rumor_betrayed_master", RumorTone.SCANDALOUS,
            "يُروى أن {name} خان أستاذه من أجل تقنية محرّمة",
            "It is told {name} betrayed a master for a forbidden technique",
            "传言{name}为禁术背叛师门")
    )

    /** Curated world headlines: (importance, ar, en, zh). One surfaces per year at most. */
    data class NewsTemplate(val importance: Int, val ar: String, val en: String, val zh: String)

    val newsTemplates: List<NewsTemplate> = listOf(
        NewsTemplate(3, "اشتعلت حرب صامتة بين طائفتين على منجم أحجار روحية",
            "A silent war ignited between two sects over a spirit-stone mine", "两派为灵石矿暗战"),
        NewsTemplate(3, "مات شيخ الجيانغهو الأكبر، وبدأ صراع الخلافة",
            "The Jianghu's eldest elder died; the succession struggle began", "江湖大长老逝世，继承之争开始"),
        NewsTemplate(2, "أُعلنت بطولة السيف الذهبي، والجوائز أثقل من العام الماضي",
            "The Golden Sword Tournament was announced with heavier prizes", "金剑大会宣布，奖赏更重"),
        NewsTemplate(2, "جفاف ضرب السهول، وأسعار الحبوب تضاعفت في المدن",
            "Drought struck the plains; grain prices doubled in the cities", "平原大旱，粮价翻倍"),
        NewsTemplate(2, "ظهرت أطلال مقبرة قديمة، والطوائف ترسل كشّافيها",
            "Ancient tomb ruins surfaced; sects send their scouts", "古墓遗迹现世，各派派探子"),
        NewsTemplate(1, "حكواتي مشهور وصل المدينة، والمقاهي ممتلئة كل ليلة",
            "A famous storyteller reached the city; teahouses fill nightly", "著名说书人进城，茶馆夜夜满座"),
        NewsTemplate(1, "قافلة حرير نجت من قطاع طرق بفضل حارس مجهول",
            "A silk caravan survived bandits thanks to an unknown guard", "丝绸商队得无名护卫相救"),
        NewsTemplate(2, "نهر فاض على قرى الجنوب، والجسور أُغلقت مؤقتًا",
            "A river flooded southern villages; bridges closed for now", "南方河水泛滥，桥梁暂闭")
    )

    // ---------------------------------------------------------------- chains

    private fun orphanSwordChain() = CausalChain(
        id = "chain_orphan_sword", minAge = 12, maxAge = 40, weight = 1.0,
        npcNames = listOf("شياو يو", "آه تشينغ", "لو مينغ"),
        stages = listOf(
            ChainStage(
                eventId = "lw_orphan_sword_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 4..7),
                    ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 5..8)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_orphan_sword_0", "SOCIAL",
                    "يتيم والسيف المكسور", "The Orphan and the Broken Sword", "孤儿与断剑",
                    "طفل يتيم اسمه $npc يحمل سيفًا مكسورًا ويتوسل أن تعلّمه ضربة واحدة لينتقم لأبيه. عيناه لا تعرفان الاستسلام.",
                    "An orphan named $npc carries a broken sword and begs you to teach one strike to avenge his father. His eyes do not know surrender.",
                    "孤儿${npc}抱着断剑，求你教他一招为父报仇。",
                    listOf(
                        lwChoice("علّمه بصدق واشترِ له طعامًا", "Teach him honestly and buy him food", "认真教他并买食物",
                            EventConsequences(karma = 3, wealth = -20, reputation = 1)),
                        lwChoice("خذ السيف المكسور، لا قيمة لضعيف", "Take the broken sword; the weak have no worth", "夺走断剑",
                            EventConsequences(karma = -3, wealth = 30)),
                        lwChoice("أعطه عملة وامضِ في طريقك", "Give him a coin and walk on", "给一枚铜钱离去",
                            EventConsequences(wealth = -5))
                    )
                )
            },
            ChainStage(
                eventId = "lw_orphan_sword_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 5..8),
                    ChainChoiceBranch(EchoBranch.CRUEL, 4..7),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 5..8)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "عاد $npc شابًا يحمل سيفًا جديدًا. «الضربة التي علّمتني إياها أنقذت حياتي مرتين. جئت أردّ الدين.»" to
                        "$npc returned a young man with a new sword. \"The strike you taught me saved my life twice. I came to repay the debt.\""
                    EchoBranch.CRUEL -> "ظهر $npc في الزقاق، أطول وأقسى. «ما زلت أحمل ندبة اليوم الذي أخذتَ فيه سيف أبي.» يده على مقبض سيفه." to
                        "$npc appeared in the alley, taller and harder. \"I still carry the scar of the day you took my father's sword.\" His hand rests on his hilt."
                    else -> "قابلك $npc في السوق، بائع أسلحة الآن. تذكّرك فورًا: «أنت صاحب العملة. لم أنسَ.»" to
                        "$npc met you in the market, a weapons seller now. He remembered you at once: \"You are the one with the coin. I never forgot.\""
                }
                lwEvent(
                    "lw_orphan_sword_1", "SOCIAL",
                    "عودة اليتيم", "The Orphan Returns", "孤儿归来",
                    descAr, descEn, "${npc}归来了。",
                    listOf(
                        lwChoice("استقبله كأخ وشاركه الطعام", "Welcome him as a brother and share a meal", "如兄弟般款待",
                            EventConsequences(karma = 2, reputation = 2, wealth = -15)),
                        lwChoice("اختبر سيفه في مبارزة ودّية", "Test his sword in a friendly duel", "友好切磋",
                            EventConsequences(qi = 2, reputation = 1), chance = 0.7,
                            failure = EventConsequences(health = -4)),
                        lwChoice("اعتذر عن الماضي مهما كان", "Apologize for the past, whatever it was", "为过去道歉",
                            EventConsequences(karma = 2, charisma = 1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_orphan_sword_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "صار $npc حارسًا لقافلتك وسمعتك. حين هاجمك قطاع طرق في الليل، كان أول سيف يُسلّ إلى جانبك." to
                        "$npc became a guardian of your caravan and name. When bandits struck at night, his was the first sword drawn beside you."
                    EchoBranch.CRUEL -> "تحدّاك $npc أمام الجميع لاسترداد شرف أبيه. الحشد ينتظر، والهروب سيُروى لسنوات." to
                        "$npc challenged you before everyone to reclaim his father's honor. The crowd waits; fleeing will be told for years."
                    else -> "أهداك $npc أفضل قطعة في متجره: «عملة واحدة في زمن الجوع تساوي متجرًا كاملًا اليوم.»" to
                        "$npc gifted you his shop's finest piece: \"One coin in hungry times equals a whole shop today.\""
                }
                lwEvent(
                    "lw_orphan_sword_2", "SOCIAL",
                    "حصاد ما زرعت", "Harvest of What You Sowed", "种瓜得瓜",
                    descAr, descEn, "收获之时。",
                    listOf(
                        lwChoice("اقبل بصدر رحب واشكره علنًا", "Accept warmly and thank him publicly", "欣然接受并公开致谢",
                            EventConsequences(reputation = 3, karma = 2)),
                        lwChoice("واجه الموقف بسيفك وكرامتك", "Face it with your sword and dignity", "以剑与尊严面对",
                            EventConsequences(reputation = 3, qi = 2), chance = 0.65,
                            failure = EventConsequences(health = -8, reputation = -2)),
                        lwChoice("حوّل اللقاء إلى وليمة للجميع", "Turn the meeting into a feast for all", "化作宴席",
                            EventConsequences(wealth = -40, reputation = 2, charisma = 2))
                    )
                )
            }
        )
    )

    private fun poisonedWellChain() = CausalChain(
        id = "chain_poisoned_well", minAge = 14, maxAge = 60, weight = 0.9,
        npcNames = listOf("الطبيبة سو", "المعالج لين", "العجوز تانغ"),
        stages = listOf(
            ChainStage(
                eventId = "lw_poisoned_well_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 3..6),
                    ChainChoiceBranch(EchoBranch.CUNNING, 3..5),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_poisoned_well_0", "HEALTH",
                    "بئر القرية المسمومة", "The Village's Poisoned Well", "村中毒井",
                    "قرية كاملة تمرض من بئرها، و$npc تطلب مساعدتك في جلب أعشاب من الجبل قبل أن يموت الأطفال.",
                    "A whole village sickens from its well, and $npc asks your help fetching mountain herbs before the children die.",
                    "全村因井水生病，${npc}求你上山采药。",
                    listOf(
                        lwChoice("اصعد الجبل بنفسك الآن", "Climb the mountain yourself now", "亲自上山",
                            EventConsequences(karma = 3, reputation = 2, health = -3), chance = 0.8,
                            failure = EventConsequences(health = -8, karma = 1)),
                        lwChoice("ساعد مقابل مخزون القرية من الفضة", "Help in exchange for the village silver", "以银两为条件帮忙",
                            EventConsequences(wealth = 120, karma = -2, reputation = -1)),
                        lwChoice("دلّهم على الطريق وارحل", "Show them the path and leave", "指路后离开",
                            EventConsequences(smarts = 1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_poisoned_well_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 4..7),
                    ChainChoiceBranch(EchoBranch.CUNNING, 4..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "القرية سمّت بئرها باسمك. و$npc أرسلت لك صندوق أدوية نادرة مع رسالة: «من ينقذ الماء ينقذ الجميع.»" to
                        "The village named its well after you. $npc sent rare medicines: \"Who saves the water saves everyone.\""
                    EchoBranch.CUNNING -> "أهل القرية يذكرون فضتك أكثر مما يذكرون مساعدتك. $npc تنظر إليك ببرود: «الدواء الذي بثمنٍ يترك طعمًا مرًّا.»" to
                        "Villagers remember your price more than your help. $npc looks coldly: \"Medicine with a price leaves a bitter taste.\""
                    else -> "نجت القرية بنفسها، لكنها فقدت كثيرين. $npc تقول: «الطريق الذي دللتنا عليه كان صحيحًا... ومتأخرًا.»" to
                        "The village survived alone but lost many. $npc says: \"Your path was right... and late.\""
                }
                lwEvent(
                    "lw_poisoned_well_1", "HEALTH",
                    "اسم على البئر", "A Name on the Well", "井上之名",
                    descAr, descEn, "井边的回声。",
                    listOf(
                        lwChoice("اشرب من البئر معهم واحتفل", "Drink from the well with them and celebrate", "与村民共饮庆祝",
                            EventConsequences(reputation = 2, karma = 2, health = 2)),
                        lwChoice("علّمهم تنقية الماء دائمًا", "Teach them lasting water purification", "教他们净水之法",
                            EventConsequences(smarts = 2, reputation = 2, karma = 2)),
                        lwChoice("خذ ما يُعرض عليك وامضِ", "Take what is offered and go", "接受馈赠离去",
                            EventConsequences(wealth = 60))
                    )
                )
            },
            ChainStage(
                eventId = "lw_poisoned_well_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "في عام الوباء، فتحت القرية أبوابها لك وحدك. $npc عالجت جراحك بلا مقابل وهي تقول: «الدين القديم لا يُنسى.»" to
                        "In the plague year, the village opened its gates to you alone. $npc treated your wounds freely: \"Old debts are not forgotten.\""
                    EchoBranch.CUNNING -> "في عام الوباء أُغلقت الأبواب في وجهك. صوت من خلف السور: «الدواء بثمنٍ يا صديقي... أتذكر؟»" to
                        "In the plague year, gates closed in your face. A voice behind the wall: \"Medicine has a price, friend... remember?\""
                    else -> "مررت بالقرية فوجدت بئرًا جديدة ونصبًا صغيرًا للذين ماتوا. وقفت طويلًا دون أن يعرفك أحد." to
                        "You passed the village and found a new well and a small memorial. You stood long, unrecognized."
                }
                lwEvent(
                    "lw_poisoned_well_2", "HEALTH",
                    "عام الوباء", "The Plague Year", "瘟疫之年",
                    descAr, descEn, "瘟疫之年。",
                    listOf(
                        lwChoice("ساعد القرية من جديد بلا شروط", "Help the village again, unconditionally", "无条件再助村庄",
                            EventConsequences(karma = 3, reputation = 2, health = -2)),
                        lwChoice("ادفع ثمن المأوى والدواء", "Pay for shelter and medicine", "付钱买庇护与药",
                            EventConsequences(wealth = -80, health = 3)),
                        lwChoice("تابع طريقك بصمت", "Continue your road in silence", "默默赶路",
                            EventConsequences(smarts = 1, karma = -1))
                    )
                )
            }
        )
    )

    private fun stolenManualChain() = CausalChain(
        id = "chain_stolen_manual", minAge = 13, maxAge = 50, weight = 0.85,
        npcNames = listOf("هوي يان", "تشاو ليو", "فنغ تشي"),
        stages = listOf(
            ChainStage(
                eventId = "lw_stolen_manual_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 3..6),
                    ChainChoiceBranch(EchoBranch.CUNNING, 2..5),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_stolen_manual_0", "CULTIVATION",
                    "الدليل المسروق", "The Stolen Manual", "被盗的秘籍",
                    "وجدتَ دليل تقنية نادرًا سقط من حقيبة $npc الهارب من مطارديه. لا أحد رآك تلتقطه.",
                    "You found a rare technique manual dropped by $npc fleeing pursuers. No one saw you pick it up.",
                    "你捡到${npc}逃亡时掉落的秘籍，无人看见。",
                    listOf(
                        lwChoice("أعده إلى صاحبه سرًّا", "Return it to its owner in secret", "暗中归还",
                            EventConsequences(karma = 3, reputation = 1)),
                        lwChoice("انسخه ليلًا ثم أخفِ الأصل", "Copy it by night and hide the original", "夜里抄录并藏起原卷",
                            EventConsequences(smarts = 2, karma = -2), chance = 0.75,
                            failure = EventConsequences(reputation = -2, health = -4)),
                        lwChoice("بعه في السوق السوداء", "Sell it on the black market", "卖到黑市",
                            EventConsequences(wealth = 200, karma = -3))
                    )
                )
            },
            ChainStage(
                eventId = "lw_stolen_manual_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 4..7),
                    ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "عاد $npc ليعلّمك فصلًا من الدليل بنفسه: «الأمانة عندك أثقل من الذهب، فخذ ما لا يُشترى.»" to
                        "$npc returned to teach you a chapter personally: \"Your honesty outweighs gold; take what cannot be bought.\""
                    EchoBranch.CUNNING -> "بدأت تقنيتك تظهر في قتالك، وبدأت الأسئلة: من أين لك حركة $npc السرية؟ عيون تراقبك الآن." to
                        "Your technique shows in fights, and questions begin: where did you learn $npc's secret move? Eyes watch you now."
                    else -> "اشترى الدليلَ تاجرٌ ثم باعه لطائفة معادية، وصارت التقنية تُستخدم ضد أبرياء. اسمك لا يظهر... بعد." to
                        "A merchant bought the manual and sold it to a hostile sect; the technique now harms innocents. Your name is absent... for now."
                }
                lwEvent(
                    "lw_stolen_manual_1", "CULTIVATION",
                    "ثمن الأمانة", "The Price of Honesty", "诚信之价",
                    descAr, descEn, "秘籍的回声。",
                    listOf(
                        lwChoice("تدرّب بجد على ما تعلمته", "Train hard on what you learned", "刻苦修炼",
                            EventConsequences(qi = 3, smarts = 1)),
                        lwChoice("اعترف واطلب الصفح", "Confess and ask forgiveness", "坦白求恕",
                            EventConsequences(karma = 2, reputation = -1)),
                        lwChoice("أنكر كل شيء وغيّر مدينتك", "Deny everything and change cities", "否认一切换城",
                            EventConsequences(wealth = -30, reputation = -1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_stolen_manual_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "ورثتَ مكتبة $npc الصغيرة بعد وفاته، ووصيته: «لمن أعاد الدليل حين كان يستطيع سرقته.»" to
                        "You inherited $npc's small library; his will read: \"To the one who returned the manual when he could have stolen it.\""
                    EchoBranch.CUNNING -> "واجهك ورثة $npc بدليل النسخ: خطّ يدك على الهوامش. يطالبون بتعويض أو مبارزة." to
                        "$npc's heirs confronted you with proof: your handwriting in the margins. They demand compensation or a duel."
                    else -> "سمعت أن التقنية المسروقة قتلت صاحبها الجديد في مبارزة. أغلقتَ أذنيك، لكن النوم صار أثقل." to
                        "You heard the stolen technique killed its new owner in a duel. You shut your ears, but sleep grew heavier."
                }
                lwEvent(
                    "lw_stolen_manual_2", "CULTIVATION",
                    "الوصية", "The Will", "遗嘱",
                    descAr, descEn, "遗嘱。",
                    listOf(
                        lwChoice("اقبل الإرث وادرسه بتواضع", "Accept the inheritance and study humbly", "接受遗产谦逊研习",
                            EventConsequences(smarts = 3, qi = 2)),
                        lwChoice("ادفع التعويض كاملًا", "Pay full compensation", "全额赔偿",
                            EventConsequences(wealth = -250, karma = 1)),
                        lwChoice("تبرّع بكل شيء للفقراء", "Give everything to the poor", "全部捐给穷人",
                            EventConsequences(karma = 3, reputation = 2))
                    )
                )
            }
        )
    )

    private fun beggarElderChain() = CausalChain(
        id = "chain_beggar_elder", minAge = 10, maxAge = 70, weight = 0.8,
        npcNames = listOf("العجوز بلا اسم", "المتسول الأعمى", "جدّ الجسر"),
        stages = listOf(
            ChainStage(
                eventId = "lw_beggar_elder_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 2..5),
                    ChainChoiceBranch(EchoBranch.CRUEL, 2..5),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 3..6)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_beggar_elder_0", "SOCIAL",
                    "متسول على الجسر", "Beggar on the Bridge", "桥上乞丐",
                    "$npc يسدّ الجسر الضيق ويمدّ يده. المارة يضحكون. في عينيه شيء لا يشبه المتسولين.",
                    "$npc blocks the narrow bridge, hand out. Passersby laugh. Something in his eyes is unlike beggars.",
                    "${npc}挡住窄桥伸手，路人发笑。",
                    listOf(
                        lwChoice("شاركه طعامك واجلس معه", "Share your food and sit with him", "分食并坐下",
                            EventConsequences(karma = 2, wealth = -10, smarts = 1)),
                        lwChoice("ادفعه عن الطريق بازدراء", "Shove him aside with contempt", "轻蔑推开",
                            EventConsequences(karma = -3, reputation = -1)),
                        lwChoice("أعطه عملة دون أن تنظر", "Give a coin without looking", "不看地给钱",
                            EventConsequences(wealth = -5))
                    )
                )
            },
            ChainStage(
                eventId = "lw_beggar_elder_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 3..6),
                    ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 3..6)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "في ليلة مطر، طرق $npc بابك: «من يجلس مع متسول يستحق أن يسمع سرّ الجسر.» علّمك خطوة مشي لا تُسمَع." to
                        "On a rainy night $npc knocked: \"Who sits with a beggar deserves the bridge's secret.\" He taught you a silent step."
                    EchoBranch.CRUEL -> "سقطتَ عن الجسر نفسه في ليلة مظلمة، وسمعت ضحكة مألوفة من الظل: «الطريق ضيق على المتكبرين.»" to
                        "You fell from that same bridge on a dark night and heard a familiar laugh: \"The road is narrow for the proud.\""
                    else -> "رأيت $npc يطعم قطط الزقاق بعملات المارة. نظر إليك وابتسم كأنه يعرفك منذ زمن." to
                        "You saw $npc feeding alley cats with passersby coins. He smiled as if he had known you long."
                }
                lwEvent(
                    "lw_beggar_elder_1", "SOCIAL",
                    "سرّ الجسر", "The Bridge's Secret", "桥的秘密",
                    descAr, descEn, "桥的秘密。",
                    listOf(
                        lwChoice("تدرّب على الخطوة الصامتة", "Train the silent step", "修炼无声步",
                            EventConsequences(qi = 2, smarts = 2)),
                        lwChoice("اعتذر واعرض عليه مأوى", "Apologize and offer shelter", "道歉并提供住所",
                            EventConsequences(karma = 2, wealth = -30)),
                        lwChoice("اسأله عن حقيقته", "Ask who he really is", "问他真实身份",
                            EventConsequences(smarts = 2))
                    )
                )
            },
            ChainStage(
                eventId = "lw_beggar_elder_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "مات $npc وترك لك عصاه. داخلها خريطة كنز صغير ورسالة: «الكرم استثمار لا يخسر.»" to
                        "$npc died leaving his staff; inside, a small treasure map: \"Kindness is an investment that never loses.\""
                    EchoBranch.CRUEL -> "صارت قصتك نكتة الحكواتيين: «الذي دفع المتسول فسقط هو.» ضحكٌ يتبعك من مدينة لأخرى." to
                        "Your story became storytellers' joke: \"He who shoved the beggar fell himself.\" Laughter follows you city to city."
                    else -> "اختفى $npc من الجسر ذات صباح. بقي مكانه فارغًا، وبقيت العملة التي لم تنظر إليها في ذاكرتك." to
                        "$npc vanished from the bridge one morning. His spot stayed empty; the coin you never looked at stayed in memory."
                }
                lwEvent(
                    "lw_beggar_elder_2", "SOCIAL",
                    "عصا المتسول", "The Beggar's Staff", "乞丐的杖",
                    descAr, descEn, "乞丐的杖。",
                    listOf(
                        lwChoice("اتبع الخريطة بهدوء", "Follow the map quietly", "悄悄寻图",
                            EventConsequences(wealth = 180, smarts = 1), chance = 0.8,
                            failure = EventConsequences(health = -5)),
                        lwChoice("اضحك مع الناس واعترف", "Laugh with people and own it", "与人同笑承认",
                            EventConsequences(charisma = 2, reputation = 1)),
                        lwChoice("ضع طعامًا في مكانه كل عام", "Leave food at his spot every year", "每年在他位置放食物",
                            EventConsequences(karma = 2, wealth = -10))
                    )
                )
            }
        )
    )

    private fun rivalDiscipleChain() = CausalChain(
        id = "chain_rival_disciple", minAge = 13, maxAge = 45, weight = 0.9,
        npcNames = listOf("قو تشن", "يانغ فاي", "دو هان"),
        stages = listOf(
            ChainStage(
                eventId = "lw_rival_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 3..6),
                    ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_rival_0", "COMBAT",
                    "المنافس الجريح", "The Wounded Rival", "受伤的对手",
                    "وجدتَ منافسك $npc جريحًا بعد مبارزة، وحده في الغابة. غيابه عن بطولة الغد يعني فوزك المؤكد.",
                    "You found your rival $npc wounded after a duel, alone in the forest. His absence tomorrow means your certain win.",
                    "你在林中发现受伤的对手${npc}。",
                    listOf(
                        lwChoice("عالجه ووصّله إلى بيته", "Treat him and take him home", "疗伤送回家",
                            EventConsequences(karma = 3, reputation = 1, health = -2)),
                        lwChoice("اتركه، البطولة أهم", "Leave him; the tournament matters more", "留下他，比赛更重要",
                            EventConsequences(reputation = 2, karma = -2)),
                        lwChoice("أخبر أهله بمكانه وارحل", "Tell his family where he is and leave", "告知家人后离开",
                            EventConsequences(karma = 1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_rival_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 4..7),
                    ChainChoiceBranch(EchoBranch.CUNNING, 4..7),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "في البطولة التالية، انسحب $npc من مواجهتك احترامًا: «لا أرفع سيفًا على من حملني جريحًا.» صفق الحشد لكما." to
                        "At the next tournament $npc withdrew from facing you: \"I do not raise a sword against who carried me wounded.\" The crowd applauded both."
                    EchoBranch.CUNNING -> "عاد $npc أقوى وأبرد. في نهائي البطولة همس: «الغابة تتذكر، وأنا أتذكر أكثر.»" to
                        "$npc returned stronger and colder. In the final he whispered: \"The forest remembers, and I remember more.\""
                    else -> "صار $npc مدربًا للصغار. حين رآك قال: «أهلي وصلوا في الوقت المناسب. شكرًا... على الرسالة على الأقل.»" to
                        "$npc became a youth coach. Seeing you: \"My family arrived in time. Thanks... for the message at least.\""
                }
                lwEvent(
                    "lw_rival_1", "COMBAT",
                    "ذاكرة الغابة", "The Forest Remembers", "森林记得",
                    descAr, descEn, "森林记得。",
                    listOf(
                        lwChoice("صافحه أمام الجميع", "Shake his hand before everyone", "当众握手",
                            EventConsequences(reputation = 2, charisma = 1)),
                        lwChoice("قاتل بكل قوتك دون رحمة", "Fight with full force, no mercy", "全力一战",
                            EventConsequences(reputation = 3, qi = 2), chance = 0.6,
                            failure = EventConsequences(health = -10, reputation = -2)),
                        lwChoice("اعرض تدريبًا مشتركًا", "Propose training together", "提议共同训练",
                            EventConsequences(qi = 2, smarts = 1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_rival_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "حين حاصرك أعداؤك في ممر جبلي، ظهر $npc وتلاميذه: «الدَّين يُردّ في الشدائد.»" to
                        "When enemies cornered you in a mountain pass, $npc and his students appeared: \"Debts are repaid in hardship.\""
                    EchoBranch.CUNNING -> "نشر $npc قصة الغابة في كل بطولة. صار لقبك عند الناس: «بطل الغياب»." to
                        "$npc told the forest story at every tournament. People nicknamed you \"Champion of Absence.\""
                    else -> "أرسل $npc ابنه ليتعلم عندك: «أثق بمن لم يتركني أموت، ولو لم يحملني.»" to
                        "$npc sent his son to learn from you: \"I trust who did not leave me to die, even if he did not carry me.\""
                }
                lwEvent(
                    "lw_rival_2", "COMBAT",
                    "ردّ الدَّين", "Debt Repaid", "还债",
                    descAr, descEn, "还债之时。",
                    listOf(
                        lwChoice("قاتل كتفًا لكتف معه", "Fight shoulder to shoulder with him", "并肩作战",
                            EventConsequences(reputation = 3, qi = 2, health = -3)),
                        lwChoice("اعترف علنًا واطوِ الصفحة", "Confess publicly and turn the page", "公开承认翻篇",
                            EventConsequences(karma = 2, reputation = -1, charisma = 2)),
                        lwChoice("اقبل التلميذ وعلّمه بصدق", "Accept the student and teach honestly", "收徒认真教",
                            EventConsequences(reputation = 2, smarts = 1))
                    )
                )
            }
        )
    )

    private fun floodedVillageChain() = CausalChain(
        id = "chain_flooded_village", minAge = 15, maxAge = 65, weight = 0.75,
        npcNames = listOf("المختار تشين", "الأرملة باي", "النجار وو"),
        stages = listOf(
            ChainStage(
                eventId = "lw_flood_0",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 3..6),
                    ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
                )
            ) { _, npc ->
                lwEvent(
                    "lw_flood_0", "POLITICS",
                    "السدّ المتصدع", "The Cracked Dam", "开裂的大坝",
                    "سدّ القرية يتصدع والماء يرتفع. $npc يتوسل: «أيدي الشباب كلها هربت، نحتاج قوتك الليلة.»",
                    "The village dam cracks and water rises. $npc pleads: \"All young hands fled; we need your strength tonight.\"",
                    "村坝开裂水位上涨，${npc}恳求帮忙。",
                    listOf(
                        lwChoice("اعمل معهم طوال الليل", "Work with them all night", "整夜帮忙",
                            EventConsequences(karma = 3, reputation = 2, health = -5)),
                        lwChoice("اشترِ أراضيهم الرخيصة قبل الغرق", "Buy their cheap land before the flood", "洪水前低价买地",
                            EventConsequences(wealth = -150, karma = -3), chance = 0.7,
                            failure = EventConsequences(wealth = -150, karma = -2)),
                        lwChoice("حذّر القرى المجاورة وارحل", "Warn neighboring villages and leave", "警告邻村后离开",
                            EventConsequences(karma = 1, reputation = 1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_flood_1",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 4..8),
                    ChainChoiceBranch(EchoBranch.CUNNING, 4..7),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 4..8)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "صمد السدّ، ونقش أهل القرية اسمك على حجره الأول. $npc صار يرسل لك محصول كل عام." to
                        "The dam held; villagers carved your name on its first stone. $npc sends you harvest every year."
                    EchoBranch.CUNNING -> "نجت الأراضي وارتفع ثمنها عشرة أضعاف، لكن أهلها الأصليين يعملون عندك الآن بأجور زهيدة ووجوه صامتة." to
                        "The land survived and rose tenfold, but its original people now work for you cheaply, faces silent."
                    else -> "غرقت القرية جزئيًا ونجت المجاورة بتحذيرك. $npc فقد بيته لكنه قال: «لولاك لمات الجميع.»" to
                        "The village partly flooded; neighbors survived by your warning. $npc lost his home: \"Without you all would have died.\""
                }
                lwEvent(
                    "lw_flood_1", "POLITICS",
                    "اسم على الحجر", "Name on the Stone", "石上之名",
                    descAr, descEn, "石上之名。",
                    listOf(
                        lwChoice("استثمر في سدّ أقوى للقرية", "Invest in a stronger dam for the village", "投资更坚固的坝",
                            EventConsequences(wealth = -120, reputation = 3, karma = 2)),
                        lwChoice("ارفع الأجور وردّ بعض الأرض", "Raise wages and return some land", "涨工资还部分土地",
                            EventConsequences(wealth = -80, karma = 3, reputation = 2)),
                        lwChoice("اجمع المحصول ووسّع تجارتك", "Collect harvest and expand trade", "收成扩大贸易",
                            EventConsequences(wealth = 150, karma = -1))
                    )
                )
            },
            ChainStage(
                eventId = "lw_flood_2",
                branches = listOf(
                    ChainChoiceBranch(EchoBranch.KIND, 1..1),
                    ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                    ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
                )
            ) { branch, npc ->
                val (descAr, descEn) = when (branch) {
                    EchoBranch.KIND -> "في شيخوختك، صارت القرية ملاذك: بيت دافئ وطعام وأطفال يسمعون قصة ليلة السدّ." to
                        "In your old age the village became your refuge: warm house, food, children hearing the dam-night story."
                    EchoBranch.CUNNING -> "ثار العمال وطالبوا بأرضهم. $npc يقف أمامك: «اشتريتَ خوفنا، لا أرضنا.»" to
                        "Workers rose demanding their land. $npc stands before you: \"You bought our fear, not our land.\""
                    else -> "بنى الناجون قرية جديدة وسمّوا شارعها الرئيسي باسمك، رغم أنك لم تبقَ." to
                        "Survivors built a new village and named its main street after you, though you never stayed."
                }
                lwEvent(
                    "lw_flood_2", "POLITICS",
                    "ملاذ الشيخوخة", "Refuge of Old Age", "晚年庇护所",
                    descAr, descEn, "晚年庇护。",
                    listOf(
                        lwChoice("اقبل الملاذ بامتنان", "Accept the refuge gratefully", "感恩接受庇护",
                            EventConsequences(health = 3, karma = 2)),
                        lwChoice("ردّ الأرض كلها واعتذر", "Return all land and apologize", "归还全部土地道歉",
                            EventConsequences(wealth = -200, karma = 3, reputation = 2)),
                        lwChoice("موّل مدرسة القرية الجديدة", "Fund the new village school", "资助新村学校",
                            EventConsequences(wealth = -100, reputation = 3, karma = 2))
                    )
                )
            }
        )
    )
}
