package com.example.data.story

import com.example.data.model.DeedKind
import com.example.data.model.EventConsequences

/**
 * Phase 2 market beats (content only; integrator concats
 * [AiMarketEventTemplates.templates] into AiEventTemplates.all).
 * Gate PRICE_SHOCK = the player's region market is in shock / a local
 * price is far from base; "" = ungated (caravan opportunity).
 * Each template: 4 actors x 4 motives x 6 shared places x 4
 * complications = 384 slot combinations. Wealth swings are larger
 * than Phase 1 social beats but still bounded (-300..350); no items
 * are granted — silver and standing are the payoff.
 */

private fun t(ar: String, en: String, zh: String) = AiTriText(ar, en, zh)

private fun slot(id: String, ar: String, en: String, zh: String) =
    AiSlotOption(id, AiTriText(ar, en, zh))

private fun choice(
    text: AiTriText,
    chance: Double = 1.0,
    success: EventConsequences = EventConsequences(),
    failure: EventConsequences = EventConsequences(),
    minWealth: Long? = null
) = AiChoiceTemplate(text, chance, success, failure, minWealth)

/** Consequences with a trilingual outcome line; Phase 2 adds bounty/prison/flags. */
private fun cons(
    outcome: AiTriText,
    qi: Int = 0, health: Int = 0, smarts: Int = 0, reputation: Int = 0,
    karma: Int = 0, wealth: Long = 0L, charisma: Int = 0,
    cultivationProgress: Int = 0, relationshipDelta: Int = 0,
    bountyDelta: Long = 0L, prisonYears: Int = 0,
    addFlags: List<String> = emptyList()
) = EventConsequences(
    qi = qi, health = health, smarts = smarts, reputation = reputation,
    karma = karma, wealth = wealth, charisma = charisma,
    cultivationProgress = cultivationProgress,
    relationshipDelta = relationshipDelta, bountyDelta = bountyDelta,
    prisonYears = prisonYears, addFlags = addFlags,
    outcomeEn = outcome.en, outcomeAr = outcome.ar, outcomeZh = outcome.zh
)

object AiMarketEventTemplates {

    /** Shared place pool for this family of beats (6 places). */
    private val places: List<AiSlotOption> = listOf(
        slot("grain_row", "في صفّ تجار الحبوب بسوق {city}", "in the grain merchants' row of {city} market", "在{city}市集的粮行"),
        slot("warehouse_door", "أمام باب المخزن الكبير", "before the great warehouse door", "在大仓门前"),
        slot("caravan_yard", "في ساحة القوافل عند الفجر", "in the caravan yard at dawn", "在清晨的驼队场"),
        slot("price_board", "أمام لوح الأسعار المزدحم", "before the crowded price board", "在拥挤的价牌前"),
        slot("river_dock", "على رصيف النهر حيث تُفرغ السفن", "on the river dock where boats unload", "在卸货的河埠"),
        slot("guild_hall", "في قاعة نقابة التجار", "in the merchants' guild hall", "在商会会馆里")
    )

    val templates: List<AiEventTemplate> = listOf(
        shortage(),
        caravanOpportunity(),
        cornerAttempt()
    )

    private fun shortage() = AiEventTemplate(
        id = "mkt_shortage", category = "MARKET", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "PRICE_SHOCK",
        deedKinds = setOf(DeedKind.GENEROSITY, DeedKind.HELP, DeedKind.THEFT, DeedKind.CRIME),
        title = t("ندرة في السوق", "Shortage in the Market", "市集短缺"),
        body = t("ارتفعت الأسعار في {city} حتى صار الخبز حديث الناس، ووقف {actor} {place}. {motive} {complication}", "Prices in {city} rose until bread was all anyone discussed, and {actor} stood {place}. {motive} {complication}", "{city}物价飞涨，面包成了人人谈论的话题，{actor}{place}。{motive}{complication}"),
        actors = listOf(
            slot("grain_elder", "شيخ تجار الحبوب", "The elder of the grain merchants", "粮商行首"),
            slot("hungry_mother", "أمٌّ تحمل كيسًا فارغًا", "A mother carrying an empty sack", "提着空袋的母亲"),
            slot("guild_clerk", "كاتب النقابة بسجل الأسعار", "The guild clerk with the price register", "捧着价册的商会书吏"),
            slot("hoarder", "المحتكر الذي يعرفه الجميع ولا يسمّيه أحد", "The hoarder everyone knows and no one names", "人人皆知却无人点名的囤积者")
        ),
        motives = listOf(
            slot("empty_shelves", "المخازن فارغة والطوابير تطول كل صباح.", "Storehouses are empty and queues lengthen each morning.", "仓库空空，队伍每天清晨更长。"),
            slot("road_cut", "انقطع طريق القوافل فجفّت السوق دفعة واحدة.", "The caravan road was cut and the market dried up at once.", "商路中断，市集一下子枯竭。"),
            slot("sect_buying", "{sect} تشتري بكميات كبيرة فتختفي البضاعة.", "{sect} is buying in bulk and goods vanish.", "{sect}大批收购，货物消失。"),
            slot("bad_harvest", "المحصول خاب، والندرة حقيقية لا لعبة تجار.", "The harvest failed; the scarcity is real, not merchants' play.", "收成歉薄，短缺是真的，不是商人把戏。")
        ),
        places = places,
        complications = listOf(
            slot("crowd_angry", "والحشد غاضب ويبحث عن مذنب.", "The crowd is angry and looking for someone to blame.", "人群愤怒，寻找替罪之人。"),
            slot("your_stock", "ومخزونك الخاص صار فجأة كنزًا يراه الجميع.", "Your own stock has suddenly become a treasure everyone sees.", "你自己的存货忽然成了人人眼中的宝藏。"),
            slot("officials_watch", "وموظفو المدينة يراقبون من يربح من الجوع.", "City officials watch who profits from hunger.", "官府盯着谁在发饥荒财。"),
            slot("price_doubling", "والسعر يتضاعف بين الصباح والمساء.", "The price doubles between morning and evening.", "价格从清晨到傍晚翻了一倍。")
        ),
        choices = listOf(
            choice(
                t("بع مخزونك بسعر عادل واكسر الندرة", "Sell your stock at a fair price and break the shortage", "以公道价出售存货，打破短缺"),
                chance = 0.7,
                success = cons(t("امتلأت الأكياس وهدأ السوق، وذُكر اسمك بالخير.", "Sacks filled, the market calmed, and your name was spoken kindly.", "粮袋装满，市集平静，你的名字被称道。"), wealth = 140, reputation = 4, karma = 3),
                failure = cons(t("نفد مخزونك في ساعة وبقي الغضب كما هو.", "Your stock ran out in an hour and the anger stayed.", "存货一小时售罄，怒气依旧。"), wealth = 60, reputation = -1)
            ),
            choice(
                t("اشترِ الآن قبل أن يرتفع السعر أكثر", "Buy now before prices climb further", "趁涨价前买入"),
                minWealth = 150L,
                success = cons(t("اشتريت في الوقت المناسب؛ مخزنك ممتلئ والسوق جائع.", "You bought in time; your storehouse is full while the market hungers.", "买得及时，你的仓库满了，市集却在挨饿。"), wealth = -150, smarts = 2, addFlags = listOf("AI_MKT_BOUGHT_SHORTAGE"))
            ),
            choice(
                t("وزّع ما عندك مجانًا على الأشد حاجة", "Give what you have free to those most in need", "把存货免费分给最需要的人"),
                success = cons(t("أكل الجائعون باسمك، وبقيت جيوبك خفيفة وقلبك ممتلئًا.", "The hungry ate in your name; your pockets stayed light, your heart full.", "饥者因你得食，你囊中虽空，心中却满。"), wealth = -60, karma = 5, reputation = 3)
            )
        )
    )

    private fun caravanOpportunity() = AiEventTemplate(
        id = "mkt_caravan_opportunity", category = "MARKET", tone = AiBeatTone.OPPORTUNITY,
        minAge = 16, maxAge = 300, gate = "",
        deedKinds = setOf(DeedKind.HELP, DeedKind.GENEROSITY, DeedKind.OATH_KEPT, DeedKind.SECT_SERVICE),
        title = t("فرصة قافلة", "A Caravan Opportunity", "商队良机"),
        body = t("عرض عليك {actor} {place} مكانًا في رحلة تجارية لا تتكرر. {motive} {complication}", "{actor} offered you {place} a place on a trading run that will not come twice. {motive} {complication}", "{actor}{place}邀你加入一趟难得的商行。{motive}{complication}"),
        actors = listOf(
            slot("caravan_master", "قائد القافلة المخضرم", "The veteran caravan master", "经验老到的商队领队"),
            slot("silk_merchant", "تاجرة الحرير المسافرة", "The travelling silk merchant", "行商的丝绸女商人"),
            slot("escort_captain", "قائد حراس الطريق", "The road-escort captain", "镖队首领"),
            slot("young_trader", "التاجر الشاب الطموح", "The ambitious young trader", "雄心勃勃的年轻商人")
        ),
        motives = listOf(
            slot("price_gap", "سعر البضاعة هناك ضعف سعرها هنا، والطريق مفتوح الآن فقط.", "Goods there fetch double the price here, and the road is open only now.", "那边的价钱是这里的两倍，道路只在此时通畅。"),
            slot("need_capital", "ينقصهم رأس مال صغير ليكملوا الحمولة.", "They lack a little capital to complete the load.", "他们缺一小笔本钱凑满货物。"),
            slot("need_guard", "يريدون سيفًا موثوقًا يحرس القافلة.", "They want a trusted sword to guard the caravan.", "想要一把可信的剑护送商队。"),
            slot("new_route", "اكتشفوا طريقًا مختصرًا لم يعرفه التجار بعد.", "They found a shortcut other merchants do not know yet.", "发现了一条其他商人尚不知道的近路。")
        ),
        places = places,
        complications = listOf(
            slot("depart_dawn", "والقافلة ترحل مع فجر الغد، لا تأجيل.", "The caravan leaves at tomorrow's dawn; no delay.", "商队明日清晨出发，不容拖延。"),
            slot("bandit_rumour", "وإشاعة قطاع الطرق تسبقهم على الطريق.", "Rumours of bandits run ahead of them on the road.", "路上已有劫匪的传闻。"),
            slot("weather_turning", "والطقس يتقلب، والموسم قصير.", "The weather is turning and the season is short.", "天气转坏，季节短暂。"),
            slot("sect_toll", "و{sect} تفرض رسم مرور على الطريق الجديد.", "{sect} levies a toll on the new road.", "{sect}在新路上征收过路费。")
        ),
        choices = listOf(
            choice(
                t("استثمر فضتك في الحمولة", "Invest your silver in the cargo", "把银子投入货物"),
                minWealth = 200L,
                chance = 0.70,
                success = cons(t("عادت القافلة محمّلة، وعاد استثمارك مضاعفًا تقريبًا.", "The caravan returned laden, and your investment nearly doubled.", "商队满载而归，你的投资近乎翻倍。"), wealth = 320, smarts = 2, addFlags = listOf("AI_MKT_CARAVAN_PROFIT")),
                failure = cons(t("أفسد المطر والقطاع جزءًا من الحمولة؛ خسرت بعض مالك.", "Rain and bandits spoiled part of the load; you lost some silver.", "雨水和劫匪损毁了部分货物，你亏了些银子。"), wealth = -120)
            ),
            choice(
                t("رافقهم حارسًا مقابل أجر وحصة", "Ride as escort for pay and a share", "随队护镖，拿工钱与分成"),
                chance = 0.65,
                success = cons(t("وصلت القافلة سالمة، وقُبض أجرك وحصتك.", "The caravan arrived safe; you took your pay and share.", "商队平安抵达，你拿到工钱与分成。"), wealth = 180, qi = 2, reputation = 2),
                failure = cons(t("هاجمكم قطاع الطرق؛ نجوتَ بخسارة وجرح.", "Bandits struck; you survived with a loss and a wound.", "劫匪来袭，你带伤脱身，还赔了钱。"), wealth = -60, health = -7)
            ),
            choice(
                t("ارفض؛ الطريق أخطر مما يبدو", "Decline; the road is more dangerous than it looks", "婉拒，这条路比看起来危险"),
                success = cons(t("رحلوا دونك، وبقيت فضتك في مكانها الآمن.", "They left without you, and your silver stayed safe.", "他们没有你也出发了，你的银子安然无恙。"), smarts = 1, karma = 1)
            )
        )
    )

    private fun cornerAttempt() = AiEventTemplate(
        id = "mkt_corner_attempt", category = "MARKET", tone = AiBeatTone.CONFLICT,
        minAge = 18, maxAge = 300, gate = "PRICE_SHOCK",
        deedKinds = setOf(DeedKind.THEFT, DeedKind.CRIME, DeedKind.BETRAYAL, DeedKind.GENEROSITY),
        title = t("محاولة احتكار", "The Cornering Attempt", "囤积垄断之谋"),
        body = t("همس لك {actor} {place} بخطة لاحتكار سلعة قبل أن ينتبه السوق. {motive} {complication}", "{actor} whispered {place} a plan to corner a commodity before the market notices. {motive} {complication}", "{actor}{place}低声告诉你一个趁市集未察觉囤积某货的计划。{motive}{complication}"),
        actors = listOf(
            slot("shadow_broker", "السمسار الذي لا مكتب له", "The broker with no office", "没有店铺的掮客"),
            slot("guild_insider", "رجل من داخل النقابة", "A man from inside the guild", "商会内部的人"),
            slot("rich_cousin", "قريبك الغني الطموح", "Your rich, ambitious cousin", "你富裕而有野心的表亲"),
            slot("sect_quartermaster", "مسؤول تموين {sect}", "The quartermaster of {sect}", "{sect}的粮草官")
        ),
        motives = listOf(
            slot("buy_all", "يشترون كل المعروض اليوم ويبيعون غدًا بثلاثة أضعاف.", "They buy everything offered today and sell tomorrow at triple.", "今日买下全部货物，明日三倍出售。"),
            slot("your_name", "يحتاجون اسمك النظيف واجهةً للعملية.", "They need your clean name as the face of the scheme.", "需要你干净的名声做门面。"),
            slot("your_warehouse", "مخزنك في المكان المثالي لإخفاء البضاعة.", "Your warehouse sits in the perfect place to hide goods.", "你的仓库位置最适合藏货。"),
            slot("rival_ruin", "الهدف الحقيقي إفلاس تاجر منافس بعينه.", "The real goal is ruining one particular rival merchant.", "真正的目的是搞垮某个竞争对手。")
        ),
        places = places,
        complications = listOf(
            slot("guild_suspicious", "والنقابة بدأت تشك وتسأل.", "The guild has begun to suspect and ask questions.", "商会已起疑并开始盘问。"),
            slot("poor_pay", "والفقراء هم من سيدفع الثمن في النهاية.", "The poor are who will pay the price in the end.", "最终买单的是穷人。"),
            slot("window_closing", "ونافذة الفرصة تُغلق مع نهاية الأسبوع.", "The window of opportunity closes at week's end.", "机会窗口在本周末关闭。"),
            slot("official_bribe", "وموظف صغير قبض فضته وصمت.", "A minor official took his silver and kept quiet.", "一个小吏收了银子，保持沉默。")
        ),
        choices = listOf(
            choice(
                t("شارك في الاحتكار واقبض حصتك", "Join the corner and take your share", "参与囤积，拿你那份"),
                chance = 0.6,
                minWealth = 250L,
                success = cons(t("نجحت الخطة وامتلأت جيوبك، وثقل ضميرك.", "The scheme worked and your pockets filled; your conscience grew heavy.", "计划成功，你囊中充盈，良心却沉重。"), wealth = 350, karma = -5, reputation = -2, addFlags = listOf("AI_MKT_CORNERED")),
                failure = cons(t("انكشفت الخطة، ودفعت غرامة واسمك تلوّث.", "The scheme was exposed; you paid a fine and your name was stained.", "计划败露，你交了罚款，名声受损。"), wealth = -200, reputation = -4, bountyDelta = 80)
            ),
            choice(
                t("ارفض وبلّغ النقابة سرًا", "Refuse, and quietly inform the guild", "拒绝，并悄悄通知商会"),
                success = cons(t("أوقفت النقابة الاحتكار، وبقي اسمك نظيفًا.", "The guild stopped the corner, and your name stayed clean.", "商会制止了囤积，你的名声保持清白。"), karma = 4, reputation = 3, relationshipDelta = -5)
            ),
            choice(
                t("اشترِ البضاعة بنفسك وبعها بسعر عادل", "Buy the goods yourself and sell at a fair price", "自己买下货物，以公道价出售"),
                minWealth = 250L,
                success = cons(t("سبقتهم إلى السوق فماتت خطتهم، وربحت باعتدال.", "You beat them to the market; their plan died and you profited modestly.", "你抢先入市，他们的计划落空，你也小有盈利。"), wealth = 120, reputation = 3, karma = 2)
            )
        )
    )

}
