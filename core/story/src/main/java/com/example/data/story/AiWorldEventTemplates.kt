package com.example.data.story

import com.example.data.model.DeedKind
import com.example.data.model.EventConsequences

/**
 * Phase 3 world beats (content only; integrator concats
 * [AiWorldEventTemplates.templates] into AiEventTemplates.all and
 * wires AiPhase3Eligibility beside AiPhase2Eligibility in
 * EmergentEventComposer). Every template is live-state gated — the
 * gate vocabulary below is enforced by AiPhase3Eligibility against
 * ai.territories / ai.disasters / ai.migrations / ai.era:
 *
 *  - "WORLD_SIEGE": the player's region is contested (open war).
 *  - "WORLD_REFUGEES": any region is contested, or a migration
 *    arrived in the player's region within the last 3 years.
 *  - "WORLD_FAMINE": a FAMINE disaster is ACTIVE/RECOVERY in the
 *    player's region at severity >= 25.
 *  - "WORLD_WARNING": a disaster is in WARNING phase in the
 *    player's region (forewarned, not yet struck).
 *  - "WORLD_MINE_COLLAPSE": a MINE_COLLAPSE is ACTIVE in the
 *    player's region.
 *  - "WORLD_PLAGUE": a PLAGUE is ACTIVE in the player's region, or
 *    ACTIVE anywhere at severity >= 50 (trade routes carry it).
 *  - "WORLD_MIGRATION": a migration touched the player's region
 *    within the last 2 years.
 *  - "WORLD_ERA_DAWN": the current era began within the last
 *    2 years (any kind — the omen reads the turning itself).
 *  - "WORLD_CONTESTED": the player's region is contested.
 *  - "WORLD_TRUCE": a truce was settled in the player's region
 *    within the last 3 years and still holds, or the contested
 *    region's warExhaustion >= 70 (both sides ripe for an envoy).
 *
 * Templates are data: they never call the player-tipping engines.
 * Choices carry AI_WORLD_* flags (sticky in character.flags via
 * EventConsequences.addFlags) for integration to map onto
 * TerritoryWarEngine.applyPlayerWarAid / DisasterEngine.applyRelief
 * and then CONSUME (clear) so a stale flag cannot re-tip a later
 * war. Suggested mapping (magnitude is integration's tuning):
 *
 *  - AI_WORLD_AID_DEFENDER -> war aid to the region's controller
 *  - AI_WORLD_AID_ATTACKER -> war aid to the contesting sect
 *  - AI_WORLD_AID_SUPPLY   -> small war aid to the controller
 *  - AI_WORLD_RELIEF_GRAIN / AI_WORLD_RELIEF_REBUILD /
 *    AI_WORLD_PREPARED / AI_WORLD_RESCUE_MINE /
 *    AI_WORLD_QUARANTINE / AI_WORLD_REFUGEE_SHELTER
 *                          -> disaster relief in the player's region
 *  - AI_WORLD_EXPLOIT_FAMINE / AI_WORLD_TRADE_THROUGH_PLAGUE /
 *    AI_WORLD_ROB_MIGRANTS / AI_WORLD_SMUGGLING /
 *    AI_WORLD_EXPLOIT_DISASTER / AI_WORLD_SELL_SECRETS /
 *    AI_WORLD_REFUGEE_TURNED_AWAY
 *                          -> negative relief / heat, integration's call
 *  - AI_WORLD_ESCORT_MIGRANTS / AI_WORLD_HIRE_MIGRANTS /
 *    AI_WORLD_PEACE_ENVOY / AI_WORLD_ERA_INVEST /
 *    AI_WORLD_ERA_TRAIN / AI_WORLD_ERA_PATRON
 *                          -> standing/history flavour, no engine call
 *
 * Each template: 4 actors x 4 motives x 6 shared places x 4
 * complications = 384 slot combinations; 10 templates = 3,840.
 * Honestly that is surface variety, not 3,840 stories: the body
 * frame and choices are fixed per template and the place pool is
 * shared (same caveat as AiEventTemplates). Bounds follow the
 * market beats: wealth -300..350, health >= -10, stat gains <= 4,
 * bounty <= 120, no prison, no items granted.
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

/** Consequences with a trilingual outcome line; flags carry the tipping intent. */
private fun cons(
    outcome: AiTriText,
    qi: Int = 0, health: Int = 0, smarts: Int = 0, reputation: Int = 0,
    karma: Int = 0, wealth: Long = 0L, charisma: Int = 0,
    cultivationProgress: Int = 0, relationshipDelta: Int = 0,
    bountyDelta: Long = 0L,
    addFlags: List<String> = emptyList()
) = EventConsequences(
    qi = qi, health = health, smarts = smarts, reputation = reputation,
    karma = karma, wealth = wealth, charisma = charisma,
    cultivationProgress = cultivationProgress,
    relationshipDelta = relationshipDelta, bountyDelta = bountyDelta,
    addFlags = addFlags,
    outcomeEn = outcome.en, outcomeAr = outcome.ar, outcomeZh = outcome.zh
)

object AiWorldEventTemplates {

    /** Shared place pool for this family of beats (6 places). */
    private val places: List<AiSlotOption> = listOf(
        slot("city_gate", "أمام بوابة {city} المزدحمة", "before the crowded gate of {city}", "在{city}拥挤的城门前"),
        slot("relief_yard", "في ساحة الإغاثة قرب المخازن", "in the relief yard by the storehouses", "在仓库旁的赈济场"),
        slot("road_camp", "في مخيم على جانب الطريق خارج الأسوار", "in a roadside camp outside the walls", "在城外路边的营地里"),
        slot("watch_tower", "تحت برج المراقبة على السور", "beneath the watchtower on the wall", "在城墙望楼之下"),
        slot("river_ford", "عند مخاضة النهر حيث تعبر القوافل", "at the river ford where caravans cross", "在商队渡河的浅滩"),
        slot("notice_wall", "أمام جدار الإعلانات في {city}", "before the notice wall in {city}", "在{city}的告示墙前")
    )

    val templates: List<AiEventTemplate> = listOf(
        siegeLevy(),
        warRefugees(),
        famineRelief(),
        disasterWarning(),
        mineCollapse(),
        plagueQuarantine(),
        migrationCaravan(),
        eraDawn(),
        contestedSmuggling(),
        peaceEnvoy()
    )

    private fun siegeLevy() = AiEventTemplate(
        id = "world_siege_levy", category = "POLITICS", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "WORLD_SIEGE",
        deedKinds = setOf(DeedKind.SECT_SERVICE, DeedKind.HELP, DeedKind.HARM, DeedKind.CRIME),
        title = t("حصارٌ وجباية حرب", "The Siege Levy", "围城征召"),
        body = t("الحرب على أبواب {city}، ووقف {actor} {place} يطلب موقفك. {motive} {complication}", "War is at the gates of {city}, and {actor} stood {place} demanding where you stand. {motive} {complication}", "战火逼近{city}城门，{actor}{place}，要你表明立场。{motive}{complication}"),
        actors = listOf(
            slot("defender_captain", "قائد حامية المدينة", "The captain of the city garrison", "守城将领"),
            slot("attacker_envoy", "رسول الجيش المحاصِر", "The besieging army's envoy", "围城军的使者"),
            slot("levy_clerk", "كاتب الجباية بسجل الأسماء", "The levy clerk with his register of names", "捧着名册的征兵书吏"),
            slot("sect_quartermaster", "مسؤول تموين {sect}", "The quartermaster of {sect}", "{sect}的粮草官")
        ),
        motives = listOf(
            slot("walls_thin", "الأسوار رقيقة والمدافعون أقل من أن يكفوا.", "The walls are thin and the defenders too few.", "城墙单薄，守军不足。"),
            slot("attacker_pays", "المحاصِرون يدفعون فضة لمن يفتح لهم بابًا.", "The besiegers pay silver to whoever opens them a gate.", "围城者愿出银子买人开门。"),
            slot("grain_runs_out", "حبوب المدينة تكفي أسابيع، لا شهورًا.", "The city's grain lasts weeks, not months.", "城中存粮只够数周，不够数月。"),
            slot("both_weak", "الطرفان منهكان، ومن يتدخل الآن يرجّح الكفة.", "Both sides are worn down; whoever moves now tips the scale.", "双方俱疲，此时出手者可定胜负。")
        ),
        places = places,
        complications = listOf(
            slot("name_called", "واسمك مكتوب في السجل أمام الجميع.", "Your name is written in the register before everyone.", "你的名字当众写在名册上。"),
            slot("family_inside", "وعائلتك داخل الأسوار تنتظر قرارك.", "Your family waits inside the walls for your decision.", "你的家人正在城内等你的决定。"),
            slot("spies_watch", "وعيون الطرفين تراقب من يختار أي جانب.", "Eyes from both sides watch who chooses which side.", "双方的眼线都在盯着谁站哪边。"),
            slot("drums", "وطبول الحرب تُسمع من بعيد كل ليلة.", "War drums are heard in the distance every night.", "每夜远处都传来战鼓声。")
        ),
        choices = listOf(
            choice(
                t("قف مع المدافعين على السور", "Stand with the defenders on the wall", "与守军同站城墙"),
                chance = 0.65,
                success = cons(t("صمد السور، وذُكر اسمك بين من حموا المدينة.", "The wall held, and your name was counted among the city's shield.", "城墙守住了，你的名字列入护城者之中。"), reputation = 4, karma = 3, qi = 2, health = -4, addFlags = listOf("AI_WORLD_AID_DEFENDER")),
                failure = cons(t("تراجع المدافعون، وخرجتَ جريحًا من السور.", "The defenders fell back and you left the wall wounded.", "守军退却，你负伤离开城墙。"), health = -9, reputation = 1, karma = 2, addFlags = listOf("AI_WORLD_AID_DEFENDER"))
            ),
            choice(
                t("موّل الإمداد وفاوض على هدنة للمدنيين", "Fund the supply line and negotiate a truce for civilians", "资助补给线，并为平民谈判停火"),
                minWealth = 180L,
                success = cons(t("وصلت المؤن، وخرج المدنيون بأمان، وربحتَ من الطرفين احترامًا.", "Supplies arrived, civilians got out safely, and both sides owed you respect.", "补给抵达，平民安全撤出，双方都欠你一份敬意。"), wealth = -120, reputation = 3, karma = 2, smarts = 2, addFlags = listOf("AI_WORLD_AID_SUPPLY"))
            ),
            choice(
                t("انضم للمحاصِرين مقابل حصة من الغنيمة", "Join the besiegers for a share of the spoils", "加入围城者，分一份战利品"),
                chance = 0.6,
                success = cons(t("سقطت المدينة وامتلأت جيوبك، وبقيت نظرات أهلها تلاحقك.", "The city fell and your pockets filled; its people's looks follow you still.", "城池陷落，你囊中充盈，城中人的目光却一直跟着你。"), wealth = 300, karma = -5, reputation = -3, addFlags = listOf("AI_WORLD_AID_ATTACKER")),
                failure = cons(t("صدّ المدافعون الهجوم، وخسرتَ فضتك واسمك معًا.", "The defenders repelled the assault; you lost your silver and your name together.", "守军击退进攻，你银子与名声一并失去。"), wealth = -100, health = -7, reputation = -4, karma = -3, addFlags = listOf("AI_WORLD_AID_ATTACKER"))
            )
        )
    )

    private fun warRefugees() = AiEventTemplate(
        id = "world_war_refugees", category = "SOCIAL", tone = AiBeatTone.CRISIS,
        minAge = 14, maxAge = 300, gate = "WORLD_REFUGEES",
        deedKinds = setOf(DeedKind.MERCY, DeedKind.GENEROSITY, DeedKind.HELP, DeedKind.HARM),
        title = t("لاجئو الحرب", "Refugees of the War", "战乱流民"),
        body = t("وصلت إلى {city} قافلة نازحين يقودها {actor} {place}. {motive} {complication}", "A column of the displaced reached {city}, led by {actor} {place}. {motive} {complication}", "一队流民抵达{city}，由{actor}带领，{place}。{motive}{complication}"),
        actors = listOf(
            slot("village_elder", "شيخ القرية المحترقة", "The elder of the burned village", "被焚村庄的长老"),
            slot("widow_mother", "أمٌّ تحمل طفلين وحقيبة واحدة", "A mother carrying two children and one bag", "抱着两个孩子、提着一个包袱的母亲"),
            slot("deserter", "جندي هارب لا يخلع درعه", "A deserter who will not take off his armour", "不肯卸甲的逃兵"),
            slot("healer_refugee", "معالجة تحمل صندوق أدويتها", "A healer carrying her medicine chest", "背着药箱的医者")
        ),
        motives = listOf(
            slot("village_burned", "احترقت قريتهم بين جيشين ولم يبقَ ما يعودون إليه.", "Their village burned between two armies; nothing remains to return to.", "他们的村庄在两军之间焚毁，无家可归。"),
            slot("seek_shelter", "يبحثون عن سقف وماء قبل أن يأتي الليل.", "They seek a roof and water before night falls.", "他们想在夜幕前找到屋顶和水。"),
            slot("skills_offered", "فيهم حرفيون يعرضون عملهم مقابل الطعام.", "Among them are craftsmen offering work for food.", "其中有工匠，愿以劳作换食物。"),
            slot("fear_followed", "يخشون أن تلحق بهم الحرب إلى هنا أيضًا.", "They fear the war will follow them here too.", "他们怕战火追到这里。")
        ),
        places = places,
        complications = listOf(
            slot("city_fearful", "وأهل المدينة يخشون أن تجلب القافلة الجوع معها.", "The townsfolk fear the column brings hunger with it.", "镇民怕这队人带来饥荒。"),
            slot("officials_slow", "والموظفون يماطلون في فتح المخازن.", "Officials stall over opening the storehouses.", "官吏拖延不开仓。"),
            slot("rain_coming", "والمطر قادم والمخيم بلا خيام كافية.", "Rain is coming and the camp lacks tents.", "雨将至，营地帐篷不足。"),
            slot("rumour_spies", "وإشاعة تقول إن بينهم عيونًا للعدو.", "A rumour says enemy eyes hide among them.", "有传言说其中藏有敌方眼线。")
        ),
        choices = listOf(
            choice(
                t("افتح لهم مأوى وشاركهم طعامك", "Open shelter for them and share your food", "为他们开辟栖身处，分享食物"),
                success = cons(t("نام الأطفال تحت سقف، وحفظ النازحون اسمك.", "Children slept under a roof, and the displaced remembered your name.", "孩子们睡在屋檐下，流民记住了你的名字。"), wealth = -80, karma = 5, reputation = 3, addFlags = listOf("AI_WORLD_REFUGEE_SHELTER"))
            ),
            choice(
                t("وظّف حرفييهم بأجر عادل", "Hire their craftsmen at a fair wage", "以公道工钱雇佣他们的工匠"),
                minWealth = 120L,
                success = cons(t("عمل الحرفيون وكسبتَ أنت أيضًا؛ صفقة أنقذت الطرفين.", "The craftsmen worked and you profited too; a bargain that saved both sides.", "工匠有了活计，你也有所获，一笔救了双方的交易。"), wealth = 140, reputation = 2, karma = 1, addFlags = listOf("AI_WORLD_HIRE_MIGRANTS"))
            ),
            choice(
                t("اطردهم قبل أن يجلبوا الحرب والجوع", "Drive them off before they bring war and hunger", "在他们带来战火与饥荒前赶走他们"),
                success = cons(t("رحلوا في الليل، وبقيت المدينة هادئة وضميرك لا.", "They left in the night; the city stayed quiet, your conscience did not.", "他们连夜离去，城里安静了，你的良心没有。"), karma = -4, reputation = -2, addFlags = listOf("AI_WORLD_REFUGEE_TURNED_AWAY"))
            )
        )
    )

    private fun famineRelief() = AiEventTemplate(
        id = "world_famine_relief", category = "SOCIAL", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "WORLD_FAMINE",
        deedKinds = setOf(DeedKind.GENEROSITY, DeedKind.MERCY, DeedKind.HELP, DeedKind.THEFT),
        title = t("مجاعة في المنطقة", "Famine in the Region", "一地饥荒"),
        body = t("المجاعة تضرب أطراف {city}، ووقف {actor} {place} ينتظر قرارك. {motive} {complication}", "Famine grips the outskirts of {city}, and {actor} waited {place} for your decision. {motive} {complication}", "饥荒笼罩{city}周边，{actor}{place}等你的决定。{motive}{complication}"),
        actors = listOf(
            slot("relief_official", "موظف الإغاثة المنهك", "The exhausted relief official", "疲惫的赈济官吏"),
            slot("grain_merchant", "تاجر حبوب يخفي مخزونه", "A grain merchant hiding his stock", "藏匿存粮的粮商"),
            slot("hungry_elder", "شيخ قرية جائعة", "The elder of a starving village", "饥饿村庄的长老"),
            slot("sect_almoner", "مسؤول صدقات {sect}", "The almoner of {sect}", "{sect}的施粥管事")
        ),
        motives = listOf(
            slot("granaries_empty", "المخازن العامة فارغة والطوابير لا تنتهي.", "Public granaries are empty and the queues never end.", "官仓已空，队伍望不到头。"),
            slot("seed_eaten", "أكل الناس بذور الموسم القادم من شدة الجوع.", "People ate next season's seed grain from hunger.", "人们饿得吃掉了来年的种子。"),
            slot("prices_soar", "سعر الحبوب صار أضعافًا، والفقير لا يشتري.", "Grain prices multiplied; the poor cannot buy.", "粮价翻了数倍，穷人买不起。"),
            slot("villages_emptying", "القرى تفرغ، وأهلها يمشون نحو المدينة.", "Villages empty as their people walk toward the city.", "村庄空了，人们走向城市。")
        ),
        places = places,
        complications = listOf(
            slot("your_granary", "ومخزنك الخاص ممتلئ بما يكفي لإطعام حيّ كامل.", "Your own storehouse holds enough to feed a whole quarter.", "你自己的仓库足够喂饱一整个街区。"),
            slot("officials_watch", "والموظفون يراقبون من يربح من الجوع.", "Officials watch who profits from hunger.", "官府盯着谁在发饥荒财。"),
            slot("crowd_angry", "والحشد غاضب وقد ينقلب على المخازن.", "The crowd is angry and may turn on the storehouses.", "人群愤怒，可能冲击仓库。"),
            slot("rain_late", "والمطر تأخر، ولا أمل قريب في محصول.", "The rains are late; no harvest is near.", "雨水迟迟不来，丰收无望。")
        ),
        choices = listOf(
            choice(
                t("تبرّع بحبوبك وافتح مطبخ إغاثة", "Donate your grain and open a relief kitchen", "捐出粮食，开设粥棚"),
                minWealth = 150L,
                success = cons(t("أكل الجائعون باسمك، وخفت حدة المجاعة في الحي.", "The hungry ate in your name, and the famine eased in the quarter.", "饥者因你得食，街区的饥荒缓解了。"), wealth = -180, karma = 5, reputation = 4, addFlags = listOf("AI_WORLD_RELIEF_GRAIN"))
            ),
            choice(
                t("ساعد في إعادة بناء القرى والمخازن", "Help rebuild the villages and storehouses", "帮助重建村庄与仓库"),
                chance = 0.7,
                success = cons(t("عادت قرى إلى الحياة، وبقي عملك شاهدًا بعد المجاعة.", "Villages came back to life, and your work outlasted the famine.", "村庄重获生机，你的功绩在饥荒之后仍在。"), wealth = -100, karma = 4, reputation = 3, smarts = 1, addFlags = listOf("AI_WORLD_RELIEF_REBUILD")),
                failure = cons(t("تعثر البناء، لكن الناس رأوا أنك حاولت.", "The rebuilding faltered, but people saw that you tried.", "重建受挫，但人们看见你努力过。"), wealth = -80, karma = 2, reputation = 1, addFlags = listOf("AI_WORLD_RELIEF_REBUILD"))
            ),
            choice(
                t("بع حبوبك بأعلى سعر؛ السوق سوق", "Sell your grain at the highest price; a market is a market", "以最高价出售粮食，市场就是市场"),
                success = cons(t("امتلأت جيوبك من جوع الناس، ولم ينسَ أحد ذلك.", "Your pockets filled from people's hunger, and no one forgot it.", "你靠人们的饥饿充盈了腰包，无人忘记。"), wealth = 320, karma = -6, reputation = -4, addFlags = listOf("AI_WORLD_EXPLOIT_FAMINE"))
            )
        )
    )

    private fun disasterWarning() = AiEventTemplate(
        id = "world_disaster_warning", category = "SOCIAL", tone = AiBeatTone.CONFLICT,
        minAge = 14, maxAge = 300, gate = "WORLD_WARNING",
        deedKinds = setOf(DeedKind.HELP, DeedKind.GENEROSITY, DeedKind.OATH_KEPT),
        title = t("نذير كارثة", "Omen of Disaster", "灾祸预警"),
        body = t("جاء {actor} {place} بتحذير لا يحتمل التأجيل عن {city}. {motive} {complication}", "{actor} came {place} with a warning about {city} that cannot wait. {motive} {complication}", "{actor}{place}带来关于{city}的紧急警告。{motive}{complication}"),
        actors = listOf(
            slot("river_watcher", "مراقب النهر العجوز", "The old river watcher", "年老的水文观察者"),
            slot("mountain_hunter", "صياد الجبل الذي يقرأ الطقس", "The mountain hunter who reads weather", "会看天气的山中猎人"),
            slot("sect_scout", "كشاف {sect} العائد من الحدود", "The scout of {sect} back from the border", "从边境归来的{sect}斥候"),
            slot("temple_keeper", "حارس المعبد الصغير", "The keeper of the small shrine", "小祠堂的守祠人")
        ),
        motives = listOf(
            slot("river_rising", "النهر يرتفع كل ليلة، والسدود تتشقق.", "The river rises nightly and the dikes are cracking.", "河水每夜上涨，堤坝开裂。"),
            slot("earth_tremors", "الأرض تهتز خفيفًا، والطيور هجرت الوادي.", "The earth trembles faintly and birds left the valley.", "大地轻微震动，鸟群离开了山谷。"),
            slot("sky_signs", "علامات السماء تقول إن الموسم سيكون قاسيًا.", "Sky signs say the season will be harsh.", "天象显示这一季将很严酷。"),
            slot("sickness_near", "مرض غريب ظهر في قرية مجاورة وينتشر.", "A strange sickness appeared in a nearby village and spreads.", "邻村出现怪病，正在蔓延。")
        ),
        places = places,
        complications = listOf(
            slot("few_believe", "وقليلون يصدقون التحذير حتى يقع البلاء.", "Few believe a warning until the blow falls.", "灾难落下前，很少有人相信警告。"),
            slot("prep_costs", "والاستعداد يكلّف فضة قد تذهب هباءً.", "Preparation costs silver that may be wasted.", "防备要花银子，可能白花。"),
            slot("time_short", "والوقت قصير؛ أيام لا أسابيع.", "Time is short: days, not weeks.", "时间紧迫，只有几天，不是几周。"),
            slot("officials_doubt", "والموظفون يشككون ويخشون الذعر أكثر من الكارثة.", "Officials doubt, fearing panic more than disaster.", "官吏怀疑，怕恐慌甚于怕灾难。")
        ),
        choices = listOf(
            choice(
                t("موّل الاستعداد وحذّر الأحياء", "Fund preparations and warn the quarters", "资助防备，警告各街区"),
                minWealth = 120L,
                success = cons(t("حين جاء البلاء، كان الحي مستعدًا، وذُكر تحذيرك.", "When the blow came, the quarter was ready, and your warning was remembered.", "灾难来临时街区已有准备，你的警告被铭记。"), wealth = -130, karma = 4, reputation = 3, addFlags = listOf("AI_WORLD_PREPARED"))
            ),
            choice(
                t("خزّن مؤنك الخاصة واحمِ أهلك أولًا", "Stock your own supplies and protect your household first", "囤积自家物资，先护家人"),
                minWealth = 100L,
                success = cons(t("نجا أهلك بمخزونك، وبقيت فضتك محفوظة في صورة طعام.", "Your household weathered it on your stores; your silver sat safe as food.", "家人靠存粮熬过难关，你的银子化作食物安然无恙。"), wealth = -60, smarts = 2, karma = -1, addFlags = listOf("AI_WORLD_PREPARED"))
            ),
            choice(
                t("تجاهل النذير؛ التحذيرات كثيرة والبلاء نادر", "Ignore the omen; warnings are many, disasters rare", "无视预警，警告常有，灾难罕见"),
                chance = 0.5,
                success = cons(t("مرّ الموسم بسلام، وبدا حذرك الموفَّر حكمة.", "The season passed quietly, and your saved caution looked like wisdom.", "这一季平安过去，你省下的谨慎显得明智。"), smarts = 1, karma = -1),
                failure = cons(t("وقع البلاء على غير استعداد، ودفعتَ الثمن مضاعفًا.", "The blow fell unprepared-for, and you paid double.", "灾难在毫无防备时落下，你付出了双倍代价。"), wealth = -200, health = -6, reputation = -2)
            )
        )
    )

    private fun mineCollapse() = AiEventTemplate(
        id = "world_mine_collapse", category = "SOCIAL", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "WORLD_MINE_COLLAPSE",
        deedKinds = setOf(DeedKind.RESCUE, DeedKind.HELP, DeedKind.MERCY, DeedKind.THEFT),
        title = t("انهيار المنجم", "The Mine Collapse", "矿洞坍塌"),
        body = t("انهار منجم قرب {city}، وركض {actor} {place} يطلب النجدة. {motive} {complication}", "A mine collapsed near {city}, and {actor} ran {place} begging for help. {motive} {complication}", "{city}附近矿洞坍塌，{actor}奔至{place}求救。{motive}{complication}"),
        actors = listOf(
            slot("mine_foreman", "مشرف المنجم المغطى بالغبار", "The dust-covered mine foreman", "满身灰尘的矿头"),
            slot("miner_wife", "زوجة عامل محاصَر تحت الأنقاض", "The wife of a miner trapped below", "被困矿工的妻子"),
            slot("young_miner", "عامل شاب نجا بأعجوبة", "A young miner who barely escaped", "侥幸逃出的年轻矿工"),
            slot("mine_owner", "صاحب المنجم الخائف على سمعته", "The mine owner fearing for his name", "担心名声的矿主")
        ),
        motives = listOf(
            slot("voices_below", "أصوات المحاصَرين تُسمع من تحت الصخور.", "Voices of the trapped can be heard under the rock.", "岩石下能听见被困者的声音。"),
            slot("air_running", "الهواء في النفق ينفد مع كل ساعة.", "Air in the tunnel runs out with every hour.", "巷道里的空气每小时都在减少。"),
            slot("second_collapse", "انهيار ثانٍ يهدد من يحاول الحفر.", "A second collapse threatens anyone who digs.", "二次坍塌威胁着挖掘者。"),
            slot("owner_stalls", "صاحب المنجم يماطل خوفًا من كلفة الإنقاذ.", "The owner stalls, fearing the cost of rescue.", "矿主拖延，怕救援的费用。")
        ),
        places = places,
        complications = listOf(
            slot("night_falls", "والليل يقترب والبرد يشتد على الأنقاض.", "Night approaches and cold deepens over the rubble.", "夜幕临近，废墟上寒意渐深。"),
            slot("families_wait", "وعائلات المحاصَرين تنتظر عند المدخل.", "Families of the trapped wait at the entrance.", "被困者的家人在洞口等待。"),
            slot("tools_scarce", "والأدوات قليلة والأيدي أقل.", "Tools are few and hands fewer.", "工具少，人手更少。"),
            slot("rich_vein", "وفي المنجم عرق خام غني قد يضيع إن أُغلق.", "A rich ore vein in the mine may be lost if it is sealed.", "矿中有富矿脉，封矿便会失去。")
        ),
        choices = listOf(
            choice(
                t("انزل بنفسك وقُد الإنقاذ", "Go down yourself and lead the rescue", "亲自下井，带领救援"),
                chance = 0.65,
                success = cons(t("خرج المحاصَرون أحياء، وحملوك على الأكتاف.", "The trapped came out alive, and they carried you on their shoulders.", "被困者活着出来，把你抬在肩上。"), reputation = 4, karma = 5, health = -5, qi = 2, addFlags = listOf("AI_WORLD_RESCUE_MINE")),
                failure = cons(t("انهار جزء آخر؛ نجوتَ جريحًا وبقي بعضهم تحت.", "Another section fell; you escaped wounded and some remained below.", "又一处坍塌，你负伤逃出，有些人留在下面。"), health = -10, karma = 3, reputation = 1, addFlags = listOf("AI_WORLD_RESCUE_MINE"))
            ),
            choice(
                t("موّل فرق حفر محترفة", "Fund professional digging crews", "资助专业的挖掘队"),
                minWealth = 150L,
                success = cons(t("عملت الفرق ليلًا ونهارًا، وخرج أغلب المحاصَرين.", "Crews worked night and day, and most of the trapped came out.", "挖掘队昼夜不停，大多数被困者获救。"), wealth = -160, karma = 4, reputation = 3, addFlags = listOf("AI_WORLD_RESCUE_MINE"))
            ),
            choice(
                t("اشترِ المنجم بثمن بخس وهو منهار", "Buy the collapsed mine for a pittance", "以低价买下坍塌的矿"),
                minWealth = 200L,
                success = cons(t("صار المنجم لك بثمن التراب، وبقيت الأصوات تحت الصخور في ذاكرتك.", "The mine became yours for dirt price; the voices under the rock stayed in your memory.", "矿以土价归你，岩石下的声音留在你记忆里。"), wealth = 260, karma = -5, reputation = -3, addFlags = listOf("AI_WORLD_EXPLOIT_DISASTER"))
            )
        )
    )

    private fun plagueQuarantine() = AiEventTemplate(
        id = "world_plague_quarantine", category = "POLITICS", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "WORLD_PLAGUE",
        deedKinds = setOf(DeedKind.HELP, DeedKind.MERCY, DeedKind.CRIME, DeedKind.GENEROSITY),
        title = t("وباء وحجر", "Plague and Quarantine", "瘟疫与封锁"),
        body = t("الوباء يقترب من {city}، وجاء {actor} {place} يطلب موقفك من الحجر. {motive} {complication}", "Plague nears {city}, and {actor} came {place} asking your stance on quarantine. {motive} {complication}", "瘟疫逼近{city}，{actor}{place}询问你对封锁的立场。{motive}{complication}"),
        actors = listOf(
            slot("city_physician", "طبيب المدينة الأول", "The city's chief physician", "城中首席医师"),
            slot("merchant_elder", "شيخ التجار الخائف على السوق", "The merchant elder fearing for the market", "担心市集的商会长老"),
            slot("gate_guard", "حارس البوابة الذي رأى القوافل المريضة", "The gate guard who saw the sick caravans", "见过染病商队的守门人"),
            slot("herb_seller", "بائع أعشاب يرفع أسعاره", "An herb seller raising his prices", "抬高价格的药草商")
        ),
        motives = listOf(
            slot("caravans_carry", "القوافل تحمل المرض مع البضاعة من منطقة موبوءة.", "Caravans carry the sickness with goods from a stricken region.", "商队从疫区带来货物，也带来疫病。"),
            slot("herbs_scarce", "الأعشاب العلاجية تنفد وأسعارها تطير.", "Medicinal herbs run out and their prices soar.", "药草告罄，价格飞涨。"),
            slot("quarantine_starves", "الحجر الكامل يجوّع المدينة قبل أن يحميها.", "Full quarantine starves the city before it saves it.", "全面封锁会先饿死城市，再谈保护。"),
            slot("rumours_panic", "الإشاعات تسبق المرض وتثير الذعر.", "Rumours outrun the sickness and stir panic.", "谣言跑在疫病前面，引发恐慌。")
        ),
        places = places,
        complications = listOf(
            slot("your_caravan", "وقافلتك الخاصة على الطريق تحمل بضاعة ثمينة.", "Your own caravan is on the road with valuable goods.", "你自己的商队正在路上，载着贵重货物。"),
            slot("poor_quarter", "والحي الفقير أول من سيموت إن دخل المرض.", "The poor quarter dies first if sickness enters.", "疫病入城，贫民区先遭殃。"),
            slot("officials_split", "والموظفون منقسمون بين الحجر والتجارة.", "Officials are split between quarantine and trade.", "官吏在封锁与贸易之间分裂。"),
            slot("herb_stock", "ومخزونك من الأعشاب صار فجأة ثروة.", "Your herb stock has suddenly become a fortune.", "你的药草存货忽然成了财富。")
        ),
        choices = listOf(
            choice(
                t("ادعم الحجر وموّل المعالجين", "Back the quarantine and fund the healers", "支持封锁，资助医者"),
                minWealth = 140L,
                success = cons(t("أُغلقت البوابات في الوقت المناسب، ومرّ الوباء خفيفًا.", "Gates closed in time, and the plague passed lightly.", "城门及时关闭，瘟疫轻微而过。"), wealth = -150, karma = 4, reputation = 3, addFlags = listOf("AI_WORLD_QUARANTINE"))
            ),
            choice(
                t("وزّع أعشابك بسعر عادل وعلّم الوقاية", "Distribute your herbs fairly and teach prevention", "公道分发药草，传授防疫"),
                success = cons(t("هدأ الذعر، وبقي اسمك مرتبطًا بالشفاء لا بالربح.", "Panic calmed, and your name stayed tied to healing, not profit.", "恐慌平息，你的名字与疗愈相连，而非牟利。"), wealth = 60, karma = 4, reputation = 3, smarts = 1, addFlags = listOf("AI_WORLD_QUARANTINE"))
            ),
            choice(
                t("هرّب بضاعتك عبر الحجر وبعها غالية", "Smuggle your goods through quarantine and sell dear", "走私货物穿过封锁，高价出售"),
                chance = 0.6,
                success = cons(t("مرت البضاعة وامتلأت جيوبك، ومرّ المرض معها ربما.", "The goods got through and your pockets filled; the sickness perhaps with them.", "货物通过了，你腰包满了，疫病也许也随之通过。"), wealth = 300, karma = -5, reputation = -2, addFlags = listOf("AI_WORLD_TRADE_THROUGH_PLAGUE")),
                failure = cons(t("ضُبطت القافلة، وصودرت البضاعة واسمك تلوّث.", "The caravan was caught; goods seized, your name stained.", "商队被查获，货物没收，名声受损。"), wealth = -180, reputation = -4, bountyDelta = 90, karma = -3, addFlags = listOf("AI_WORLD_TRADE_THROUGH_PLAGUE"))
            )
        )
    )

    private fun migrationCaravan() = AiEventTemplate(
        id = "world_migration_caravan", category = "SOCIAL", tone = AiBeatTone.OPPORTUNITY,
        minAge = 16, maxAge = 300, gate = "WORLD_MIGRATION",
        deedKinds = setOf(DeedKind.HELP, DeedKind.GENEROSITY, DeedKind.THEFT, DeedKind.CRIME),
        title = t("قافلة المهاجرين", "The Migrants' Caravan", "迁徙者的商队"),
        body = t("مرّت بأطراف {city} قافلة أسر مهاجرة يقودها {actor} {place}. {motive} {complication}", "A caravan of migrating families passed the edge of {city}, led by {actor} {place}. {motive} {complication}", "一队迁徙家庭经过{city}边缘，由{actor}带领，{place}。{motive}{complication}"),
        actors = listOf(
            slot("caravan_elder", "شيخ القافلة الحكيم", "The caravan's wise elder", "商队睿智的长老"),
            slot("young_father", "أب شاب يحمل أدوات حرفته", "A young father carrying his trade tools", "背着行当工具的年轻父亲"),
            slot("widow_trader", "أرملة تتاجر بما تبقى لها", "A widow trading with what remains to her", "靠剩余家当做买卖的寡妇"),
            slot("former_soldier", "جندي سابق يحرس القافلة", "A former soldier guarding the caravan", "护送商队的前士兵")
        ),
        motives = listOf(
            slot("seek_land", "يبحثون عن أرض آمنة يبدأون فيها من جديد.", "They seek safe land to begin again.", "他们寻找安全的土地重新开始。"),
            slot("need_escort", "الطريق أمامهم خطير ويحتاجون مرافقة مسلحة.", "The road ahead is dangerous; they need an armed escort.", "前路危险，他们需要武装护送。"),
            slot("carry_wealth", "يحملون ما تبقى من ثروتهم معهم على العربات.", "They carry what remains of their wealth on the wagons.", "他们把剩余的家当装在车上。"),
            slot("skills_many", "فيهم بنّاؤون وحدادون ومعلمون.", "Among them are builders, smiths, and teachers.", "其中有建筑工、铁匠和教师。")
        ),
        places = places,
        complications = listOf(
            slot("bandits_near", "وقطاع الطرق يراقبون القافلة من التلال.", "Bandits watch the caravan from the hills.", "劫匪在山丘上盯着商队。"),
            slot("weather_turning", "والطقس يتقلب والموسم قصير للسفر.", "Weather turns and the travelling season is short.", "天气转坏，出行季节短暂。"),
            slot("city_wary", "وأهل المدينة متوجسون من الغرباء.", "Townsfolk are wary of strangers.", "镇民对陌生人戒备。"),
            slot("children_tired", "والأطفال منهكون من طول الطريق.", "The children are worn out by the long road.", "孩子们被长路累坏了。")
        ),
        choices = listOf(
            choice(
                t("رافقهم حارسًا حتى الأرض الآمنة", "Escort them as guard to safe land", "护送他们到安全之地"),
                chance = 0.7,
                success = cons(t("وصلت القافلة سالمة، ودعوا لك في كل بيت جديد.", "The caravan arrived safe, and every new home spoke your name kindly.", "商队平安抵达，每个新家都念你的好。"), wealth = 120, karma = 4, reputation = 3, qi = 1, addFlags = listOf("AI_WORLD_ESCORT_MIGRANTS")),
                failure = cons(t("هاجمكم قطاع الطرق؛ نجت القافلة وخرجتَ جريحًا.", "Bandits struck; the caravan survived and you came out wounded.", "劫匪来袭，商队幸存，你负伤而出。"), health = -8, karma = 3, reputation = 2, addFlags = listOf("AI_WORLD_ESCORT_MIGRANTS"))
            ),
            choice(
                t("اعرض عليهم الاستقرار والعمل عندك", "Offer them settlement and work with you", "邀请他们定居并为你工作"),
                minWealth = 120L,
                success = cons(t("استقرت أسر وكسبتَ حرفيين أوفياء وازدهر حيّك.", "Families settled, you gained loyal craftsmen, and your quarter prospered.", "家庭定居下来，你得了忠诚的工匠，街区也兴旺起来。"), wealth = 160, reputation = 3, karma = 2, addFlags = listOf("AI_WORLD_HIRE_MIGRANTS"))
            ),
            choice(
                t("اسلب عرباتهم في الطريق الخالي", "Rob their wagons on the empty road", "在空无一人的路上劫掠他们的车队"),
                chance = 0.6,
                success = cons(t("أخذتَ ما تبقى لهم، وبقيت وجوه الأطفال في منامك.", "You took what remained to them; the children's faces stayed in your dreams.", "你夺走了他们仅剩的一切，孩子们的脸留在你梦里。"), wealth = 280, karma = -6, reputation = -3, addFlags = listOf("AI_WORLD_ROB_MIGRANTS")),
                failure = cons(t("قاومك الحارس السابق، وفررتَ جريحًا واسمك مكشوف.", "Their former-soldier guard fought you off; you fled wounded and named.", "他们的前士兵护卫击退了你，你负伤逃走，名字也暴露了。"), health = -7, bountyDelta = 100, reputation = -4, karma = -4, addFlags = listOf("AI_WORLD_ROB_MIGRANTS"))
            )
        )
    )

    private fun eraDawn() = AiEventTemplate(
        id = "world_era_dawn", category = "CULTIVATION", tone = AiBeatTone.OPPORTUNITY,
        minAge = 14, maxAge = 300, gate = "WORLD_ERA_DAWN",
        deedKinds = setOf(DeedKind.TEACHING, DeedKind.OATH_KEPT, DeedKind.SECT_SERVICE),
        title = t("فجر عصر جديد", "Dawn of a New Era", "新时代的黎明"),
        body = t("الناس في {city} يتحدثون عن عصر يتبدل، وجلس {actor} {place} يقرأ العلامات. {motive} {complication}", "People in {city} speak of an age turning, and {actor} sat {place} reading the signs. {motive} {complication}", "{city}的人们谈论时代更替，{actor}{place}解读征兆。{motive}{complication}"),
        actors = listOf(
            slot("old_astronomer", "الفلكي العجوز بسجلاته", "The old astronomer with his records", "带着记录的老天文家"),
            slot("wandering_sage", "الحكيم الجوال الذي لا يستقر", "The wandering sage who never settles", "居无定所的游方智者"),
            slot("sect_elder", "شيخ {sect} المتأمل", "The contemplative elder of {sect}", "{sect}沉思的长老"),
            slot("young_prodigy", "النابغة الشاب الذي يسبق عمره", "The young prodigy ahead of his years", "超越年龄的年轻天才")
        ),
        motives = listOf(
            slot("qi_shifting", "طاقة السماء والأرض تتبدل، ومن يستعد يسبق.", "The qi of heaven and earth is shifting; the prepared move first.", "天地灵气正在变化，有准备者先行。"),
            slot("old_order_fading", "النظام القديم يذبل، ومقاعد النفوذ تفرغ.", "The old order withers and seats of influence empty.", "旧秩序凋零，权势之位空出。"),
            slot("talents_rising", "مواهب شابة تظهر في كل منطقة فجأة.", "Young talents appear suddenly in every region.", "年轻天才在各地突然涌现。"),
            slot("prices_moving", "الأسعار والأراضي تتحرك قبل أن يفهم السوق.", "Prices and land move before the market understands.", "价格与土地在市场理解之前先动了。")
        ),
        places = places,
        complications = listOf(
            slot("window_brief", "ونافذة الفرصة قصيرة؛ من يتردد يفوته الفجر.", "The window is brief; whoever hesitates misses the dawn.", "机会窗口短暂，犹豫者错过黎明。"),
            slot("rivals_moving", "ومنافسوك بدأوا يتحركون بالفعل.", "Your rivals have already begun to move.", "你的对手已经开始行动。"),
            slot("uncertain_signs", "والعلامات متناقضة، لا يقين عند أحد.", "The signs contradict; no one holds certainty.", "征兆相互矛盾，无人有把握。"),
            slot("cost_of_entry", "وثمن الدخول المبكر مرتفع ومخاطره حقيقية.", "Early entry costs much and its risks are real.", "早入场的代价高，风险真实。")
        ),
        choices = listOf(
            choice(
                t("استثمر مبكرًا في أرض وبضاعة العصر الجديد", "Invest early in the new era's land and goods", "及早投资新时代的土地与货物"),
                chance = 0.6,
                minWealth = 200L,
                success = cons(t("قرأتَ الفجر صح، وتضاعف استثمارك مع العصر.", "You read the dawn right, and your investment grew with the era.", "你读对了黎明，投资随时代增长。"), wealth = 340, smarts = 2, addFlags = listOf("AI_WORLD_ERA_INVEST")),
                failure = cons(t("خدعتك العلامات، وخسرتَ فضة الدرس.", "The signs deceived you; you paid silver for the lesson.", "征兆骗了你，你用银子买了教训。"), wealth = -180, smarts = 2, addFlags = listOf("AI_WORLD_ERA_INVEST"))
            ),
            choice(
                t("اعتكف للتدريب؛ العصر الجديد يكافئ الأقوياء", "Withdraw to train; the new era rewards the strong", "闭关修炼，新时代奖赏强者"),
                success = cons(t("خرجتَ من اعتكافك أصفى ذهنًا وأقوى عزيمة.", "You left seclusion clearer of mind and stronger of resolve.", "你出关时心境更清，意志更坚。"), cultivationProgress = 4, qi = 3, smarts = 1, karma = 1, addFlags = listOf("AI_WORLD_ERA_TRAIN"))
            ),
            choice(
                t("ابحث عن راعٍ صاعد واربط مصيرك به", "Seek a rising patron and tie your fate to theirs", "寻找上升的靠山，与之绑定命运"),
                chance = 0.65,
                success = cons(t("وجدتَ راعيًا يصعد، وصعد اسمك معه.", "You found a patron on the rise, and your name rose with them.", "你找到上升中的靠山，名声随之上升。"), reputation = 4, charisma = 2, relationshipDelta = 6, addFlags = listOf("AI_WORLD_ERA_PATRON")),
                failure = cons(t("سقط راعيك سريعًا، ولحقك غبار سقوطه.", "Your patron fell quickly, and the dust of the fall reached you.", "你的靠山迅速倒下，尘埃也落到你身上。"), reputation = -3, relationshipDelta = -4, addFlags = listOf("AI_WORLD_ERA_PATRON"))
            )
        )
    )

    private fun contestedSmuggling() = AiEventTemplate(
        id = "world_contested_smuggling", category = "CRIME", tone = AiBeatTone.CONFLICT,
        minAge = 18, maxAge = 300, gate = "WORLD_CONTESTED",
        deedKinds = setOf(DeedKind.CRIME, DeedKind.THEFT, DeedKind.HELP, DeedKind.BETRAYAL),
        title = t("تهريب عبر خط الحرب", "Smuggling Across the War Line", "穿越战线的走私"),
        body = t("المنطقة متنازع عليها، وهمس {actor} {place} بعرض تهريب عبر خطوط الحرب قرب {city}. {motive} {complication}", "The region is contested, and {actor} whispered {place} a smuggling offer across the war lines near {city}. {motive} {complication}", "该地正被争夺，{actor}{place}低声提出穿越{city}附近战线的走私交易。{motive}{complication}"),
        actors = listOf(
            slot("shadow_broker", "السمسار الذي لا مكتب له", "The broker with no office", "没有店铺的掮客"),
            slot("deserter_guide", "هارب يعرف الممرات السرية", "A deserter who knows the secret passes", "知道秘密通道的逃兵"),
            slot("merchant_widow", "أرملة تاجر تملك العربات", "A merchant's widow who owns the wagons", "拥有车队的商人遗孀"),
            slot("sect_agent", "عميل {sect} المتخفي", "A disguised agent of {sect}", "{sect}伪装的探子")
        ),
        motives = listOf(
            slot("price_gap_war", "سعر البضاعة خلف الخط ثلاثة أضعاف سعرها هنا.", "Goods behind the line fetch triple their price here.", "战线那边的价钱是这里的三倍。"),
            slot("medicine_needed", "الدواء مطلوب في المدينة المحاصرة بأي ثمن.", "Medicine is wanted in the besieged city at any price.", "被围城市不惜代价需要药品。"),
            slot("patrols_thin", "الدوريات رقيقة هذا الأسبوع بسبب القتال.", "Patrols are thin this week because of the fighting.", "本周因战斗巡逻稀疏。"),
            slot("both_sides_buy", "الطرفان يشتريان ولا يسألان عن المصدر.", "Both sides buy and ask no questions about the source.", "双方都买，不问来源。")
        ),
        places = places,
        complications = listOf(
            slot("patrol_schedule", "وموعد تبديل الدوريات تغيّر فجأة.", "The patrol change schedule suddenly shifted.", "巡逻换班时间突然变了。"),
            slot("informer", "وهناك مخبر يبيع أسماء المهربين.", "An informer sells smugglers' names.", "有个线人在出售走私者的名字。"),
            slot("moonless", "والليلة بلا قمر، فرصة لا تتكرر.", "Tonight is moonless; a chance that will not repeat.", "今夜无月，机会难再。"),
            slot("cargo_heavy", "والحمولة ثقيلة والطريق وعر.", "The cargo is heavy and the road rough.", "货物沉重，道路崎岖。")
        ),
        choices = listOf(
            choice(
                t("هرّب الدواء فقط؛ ربح وإنقاذ معًا", "Smuggle only medicine; profit and rescue together", "只走私药品，获利与救人兼得"),
                chance = 0.65,
                success = cons(t("وصل الدواء إلى المحاصَرين، وربحتَ دون أن تتلوث يداك.", "Medicine reached the besieged, and you profited with clean hands.", "药品抵达被围者，你获利且双手干净。"), wealth = 180, karma = 3, reputation = 2, addFlags = listOf("AI_WORLD_SMUGGLING")),
                failure = cons(t("أمسكت بك دورية، وصودر الدواء ونجوتَ بالكاد.", "A patrol caught you; the medicine was seized and you barely escaped.", "巡逻队抓住了你，药品被没收，你勉强逃脱。"), wealth = -80, health = -5, bountyDelta = 60, addFlags = listOf("AI_WORLD_SMUGGLING"))
            ),
            choice(
                t("هرّب كل شيء؛ الحرب تصنع الثروات", "Smuggle everything; war makes fortunes", "什么都走私，战争造就财富"),
                chance = 0.55,
                minWealth = 150L,
                success = cons(t("عبرت الحمولة كلها، وامتلأت جيوبك من الحرب.", "The whole cargo crossed, and your pockets filled from the war.", "整批货物通过，你靠战争充盈了腰包。"), wealth = 340, karma = -4, reputation = -2, addFlags = listOf("AI_WORLD_SMUGGLING")),
                failure = cons(t("كمين عند الممر؛ خسرتَ الحمولة واسمك صار مطلوبًا.", "An ambush at the pass; you lost the cargo and your name is wanted.", "隘口有埋伏，你失去货物，名字上了通缉。"), wealth = -200, health = -7, bountyDelta = 120, karma = -3, addFlags = listOf("AI_WORLD_SMUGGLING"))
            ),
            choice(
                t("ارفض وبلّغ عن الممر السري", "Refuse, and report the secret pass", "拒绝，并举报秘密通道"),
                success = cons(t("أُغلق الممر، وبقي اسمك نظيفًا عند الحامية.", "The pass was sealed, and your name stayed clean with the garrison.", "通道被封，你在守军那里名声清白。"), karma = 3, reputation = 3, relationshipDelta = -5)
            )
        )
    )

    private fun peaceEnvoy() = AiEventTemplate(
        id = "world_peace_envoy", category = "POLITICS", tone = AiBeatTone.RELIEF,
        minAge = 18, maxAge = 300, gate = "WORLD_TRUCE",
        deedKinds = setOf(DeedKind.OATH_KEPT, DeedKind.HELP, DeedKind.SECT_SERVICE, DeedKind.BETRAYAL),
        title = t("رسول السلام", "The Peace Envoy", "和平使者"),
        body = t("الحرب أنهكت الجميع حول {city}، وجاء {actor} {place} يعرض عليك دور رسول السلام. {motive} {complication}", "War has exhausted everyone around {city}, and {actor} came {place} offering you the envoy's role. {motive} {complication}", "战争使{city}周边所有人疲惫不堪，{actor}{place}邀你担任和平使者。{motive}{complication}"),
        actors = listOf(
            slot("old_diplomat", "الدبلوماسي العجوز الذي يعرف الطرفين", "The old diplomat who knows both sides", "熟悉双方的老外交官"),
            slot("widow_of_general", "أرملة قائد سقط في الحرب", "The widow of a general fallen in the war", "阵亡将领的遗孀"),
            slot("sect_mediator", "وسيط {sect} المحايد", "The neutral mediator of {sect}", "{sect}中立的调解人"),
            slot("merchant_council", "مجلس التجار المتضرر من الحرب", "The merchant council hurt by the war", "受战争损害的商会")
        ),
        motives = listOf(
            slot("both_exhausted", "الطرفان منهكان ويبحثان عن مخرج يحفظ الوجه.", "Both sides are exhausted and seek a face-saving exit.", "双方俱疲，寻找体面的出路。"),
            slot("truce_fragile", "الهدنة القائمة هشة وقد تنهار بأي شرارة.", "The standing truce is fragile and any spark may break it.", "现有停火脆弱，任何火星都可能打破它。"),
            slot("harvest_near", "المحصول قريب، ولا أحد يريد حرق الحقول.", "Harvest nears, and no one wants the fields burned.", "收获临近，无人想烧毁田地。"),
            slot("people_demand", "الناس يطالبون بالسلام بصوت عالٍ أخيرًا.", "People finally demand peace out loud.", "人们终于大声要求和平。")
        ),
        places = places,
        complications = listOf(
            slot("hardliners", "والمتشددون في الطرفين يرفضون أي تنازل.", "Hardliners on both sides reject any concession.", "双方的强硬派拒绝任何让步。"),
            slot("envoy_danger", "ورسول السلام هدف سهل لمن يريد إفساد الهدنة.", "A peace envoy is an easy target for truce-breakers.", "和平使者是破坏停火者的容易目标。"),
            slot("terms_secret", "وشروط الطرفين سرية ومتناقضة.", "Both sides' terms are secret and contradictory.", "双方条件保密且相互矛盾。"),
            slot("celebration_planned", "والمدينة تجهز احتفالًا بالهدنة قبل توقيعها.", "The city prepares a truce celebration before it is signed.", "城市在停火签署前就准备庆祝。")
        ),
        choices = listOf(
            choice(
                t("احمل رسالة السلام بين المعسكرين", "Carry the peace message between the camps", "在两营之间传递和平讯息"),
                chance = 0.65,
                success = cons(t("وُقّعت الهدنة، وذُكر اسمك في كل مجلس.", "The truce was signed, and your name was spoken in every hall.", "停火签署，你的名字在每个厅堂被提及。"), reputation = 5, karma = 4, charisma = 2, addFlags = listOf("AI_WORLD_PEACE_ENVOY")),
                failure = cons(t("انهارت المفاوضات، ولحقك لوم الطرفين.", "Talks collapsed, and blame from both sides reached you.", "谈判破裂，双方的指责都落到你身上。"), reputation = -3, karma = 2, addFlags = listOf("AI_WORLD_PEACE_ENVOY"))
            ),
            choice(
                t("موّل احتفال الهدنة ووحّد السوقين", "Fund the truce celebration and reunite the markets", "资助停火庆典， 重聚两地市场"),
                minWealth = 150L,
                success = cons(t("احتفال واحد جمع الخصوم، وعادت التجارة أسرع من الجيوش.", "One celebration gathered the rivals, and trade returned faster than armies.", "一场庆典聚拢了对手，贸易比军队更快回归。"), wealth = -100, reputation = 4, karma = 3, charisma = 1, addFlags = listOf("AI_WORLD_PEACE_ENVOY"))
            ),
            choice(
                t("بع معلومات المفاوضات لمن يدفع أكثر", "Sell the negotiation details to the highest bidder", "把谈判细节卖给出价最高者"),
                chance = 0.6,
                success = cons(t("قبضتَ فضة الأسرار، وبقيت الهدنة أضعف مما تبدو.", "You took silver for secrets, and the truce stayed weaker than it looks.", "你拿了秘密的银子，停火比表面更脆弱。"), wealth = 260, karma = -5, reputation = -2, smarts = 1, addFlags = listOf("AI_WORLD_SELL_SECRETS")),
                failure = cons(t("انكشف البيع، وطُردتَ من مجالس الطرفين.", "The sale was exposed, and both sides barred you from their halls.", "交易败露，双方都将你拒之门外。"), reputation = -5, karma = -3, bountyDelta = 70)
            )
        )
    )
}
