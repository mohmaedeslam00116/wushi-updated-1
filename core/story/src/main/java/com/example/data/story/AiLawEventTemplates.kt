package com.example.data.story

import com.example.data.model.DeedKind
import com.example.data.model.EventConsequences

/**
 * Phase 2 law/wanted beats (content only; integrator concats
 * [AiLawEventTemplates.templates] into AiEventTemplates.all).
 * Gates: WANTED = heat/bounty stands against the player somewhere,
 * SAFE_HAVEN = the current region shelters the player. This is the
 * one Phase 2 family allowed to touch bountyDelta / prisonYears —
 * serving time is a real choice here, bribery is gated by minWealth
 * so it can never be picked empty-pocketed. Each template: 4 actors
 * x 4 motives x 6 shared places x 4 complications = 384 combos.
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

object AiLawEventTemplates {

    /** Shared place pool for this family of beats (6 places). */
    private val places: List<AiSlotOption> = listOf(
        slot("yamen_gate", "أمام بوابة دار القضاء في {city}", "before the yamen gate in {city}", "在{city}衙门前"),
        slot("notice_board", "أمام لوح الإعلانات حيث تُعلَّق الأوامر", "before the notice board where warrants are posted", "在张贴通缉令的告示牌前"),
        slot("checkpoint", "عند نقطة تفتيش الطريق", "at the road checkpoint", "在道路关卡"),
        slot("prison_wall", "بجوار سور السجن القديم", "beside the old prison wall", "在旧监狱墙边"),
        slot("night_street", "في شارعٍ خالٍ بعد حظر التجول", "in an empty street after curfew", "在宵禁后空无一人的街上"),
        slot("sect_gate", "عند بوابة {sect} حيث يقف الحراس", "at the gate of {sect} where guards stand", "在{sect}守卫站立的山门前")
    )

    val templates: List<AiEventTemplate> = listOf(
        investigation(),
        arrestWarrant(),
        safeHavenShelter()
    )

    private fun investigation() = AiEventTemplate(
        id = "law_investigation", category = "LAW", tone = AiBeatTone.CONFLICT,
        minAge = 16, maxAge = 300, gate = "WANTED",
        deedKinds = setOf(DeedKind.CRIME, DeedKind.THEFT, DeedKind.MURDER, DeedKind.BETRAYAL),
        title = t("تحقيق يقترب", "The Investigation Closes In", "调查逼近"),
        body = t("بدأت الأسئلة تدور حولك في {city}، وجاءك {actor} {place}. {motive} {complication}", "Questions have begun circling you in {city}, and {actor} came to you {place}. {motive} {complication}", "{city}开始有人打听你，{actor}{place}找上门。{motive}{complication}"),
        actors = listOf(
            slot("constable", "الشرطي الذي لا يبتسم", "The constable who never smiles", "从不微笑的捕快"),
            slot("sect_investigator", "محقق {sect} الصبور", "The patient investigator of {sect}", "{sect}耐心的调查者"),
            slot("clerk", "كاتب المحضر بدفتره السميك", "The case clerk with his thick register", "捧着厚案卷的书吏"),
            slot("informant", "المخبر الذي يعرف أكثر مما يقول", "The informant who knows more than he says", "知道得比说得多的线人")
        ),
        motives = listOf(
            slot("witness_talked", "شاهد تكلّم أخيرًا، واسمك ظهر في أقواله.", "A witness finally talked, and your name surfaced.", "有证人终于开口，你的名字出现了。"),
            slot("evidence_found", "وُجد دليل مادي يربطك بالمكان والزمان.", "Physical evidence ties you to the place and time.", "有物证把你与时间地点联系起来。"),
            slot("pattern", "جرائم متشابهة رسمت نمطًا يشير إليك.", "Similar crimes formed a pattern pointing at you.", "相似案件形成了指向你的规律。"),
            slot("rival_tip", "منافس لك أرسل بلاغًا مجهولًا مفصّلًا.", "A rival sent a detailed anonymous report.", "对手送来一份详尽的匿名举报。")
        ),
        places = places,
        complications = listOf(
            slot("file_thickening", "وملف القضية يسمك كل أسبوع.", "The case file thickens every week.", "案卷每周都在变厚。"),
            slot("friends_questioned", "وأصدقاؤك يُستدعون للأسئلة واحدًا تلو الآخر.", "Your friends are being called in for questions, one by one.", "你的朋友一个个被叫去问话。"),
            slot("statute_near", "ومدة التقادم قريبة إن صمدت قليلًا.", "The statute limit is near, if you can hold out a little.", "只要再撑一阵，追诉时效就快到了。"),
            slot("watchers", "وعيون تراقب دارك منذ أيام.", "Eyes have watched your house for days.", "有人盯着你的住所好几天了。")
        ),
        choices = listOf(
            choice(
                t("تعاون وقدّم روايتك بهدوء", "Cooperate and give your account calmly", "配合调查，平静陈述"),
                chance = 0.55,
                success = cons(t("خفّت الشبهات وتراجع التحقيق خطوة.", "Suspicion eased and the investigation stepped back.", "嫌疑减轻，调查退了一步。"), bountyDelta = -80, reputation = 1, smarts = 2),
                failure = cons(t("كل كلمة قلتها صارت سطرًا في الملف.", "Every word you said became a line in the file.", "你说的每句话都成了案卷里的一行。"), bountyDelta = 60, reputation = -2)
            ),
            choice(
                t("ادفع لمن يمحو اسمك من المحضر", "Pay to have your name erased from the record", "花钱抹去案卷中的名字"),
                minWealth = 250L,
                success = cons(t("اختفى السطر الذي يحمل اسمك، وبقيت الأسئلة بلا صاحب.", "The line bearing your name vanished; the questions lost their owner.", "写着你名字的那行消失了，疑问没了主人。"), wealth = -250, karma = -3, bountyDelta = -120, addFlags = listOf("AI_LAW_BRIBED_CLERK"))
            ),
            choice(
                t("غادر المدينة حتى يبرد الملف", "Leave the city until the file goes cold", "离开城市，等案卷冷却"),
                success = cons(t("رحلت خفيفًا؛ التحقيق بلا هدف يبرد مع الوقت.", "You left light; an investigation without a target cools with time.", "你轻装离开，没有目标的调查会随时间冷却。"), wealth = -40, bountyDelta = -40, reputation = -1)
            )
        )
    )

    private fun arrestWarrant() = AiEventTemplate(
        id = "law_arrest_warrant", category = "LAW", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "WANTED",
        deedKinds = setOf(DeedKind.CRIME, DeedKind.MURDER, DeedKind.THEFT, DeedKind.HARM),
        title = t("أمر القبض", "The Arrest Warrant", "逮捕令"),
        body = t("عُلّق أمر القبض باسمك في {city}، وجاء {actor} {place} لتنفيذه. {motive} {complication}", "A warrant with your name was posted in {city}, and {actor} came {place} to serve it. {motive} {complication}", "{city}张贴了写着你名字的通缉令，{actor}{place}来执行。{motive}{complication}"),
        actors = listOf(
            slot("head_constable", "رئيس الشرطة بفرقته", "The head constable with his squad", "带着队伍的捕头"),
            slot("sect_enforcer", "منفّذ أحكام {sect}", "The enforcer of {sect}", "{sect}的执法者"),
            slot("city_guard_captain", "قائد حرس المدينة", "The captain of the city guard", "城防队长"),
            slot("imperial_agent", "مبعوث الرقابة الإمبراطورية", "The imperial inspector's agent", "监察使的属下")
        ),
        motives = listOf(
            slot("evidence_complete", "اكتملت الأدلة ولم يعد التأجيل ممكنًا.", "The evidence is complete; delay is no longer possible.", "证据齐全，再拖不得。"),
            slot("public_pressure", "ضغط الناس أجبر السلطات على التحرك.", "Public pressure forced the authorities to move.", "民意压力迫使官府行动。"),
            slot("bounty_claimed", "صياد جوائز دلّهم على مكانك طمعًا في المكافأة.", "A bounty hunter pointed them to you for the reward.", "赏金猎人为赏金指了你的位置。"),
            slot("sect_demand", "{sect} طالبت بتسليمك لحفظ ماء وجهها.", "{sect} demanded your surrender to save its face.", "{sect}为保颜面要求交出你。")
        ),
        places = places,
        complications = listOf(
            slot("crowd_watching", "والحشد يشاهد، فالهرب سيكون حكاية المدينة.", "A crowd watches; fleeing would become the city's story.", "人群围观，逃跑会成为全城谈资。"),
            slot("exits_covered", "وكل مخارج الشارع مغطاة برجالهم.", "Every exit from the street is covered by their men.", "街道每个出口都有他们的人。"),
            slot("rain_night", "والمطر والليل قد يخفيان أثرك إن ركضت.", "Rain and night might hide your trail if you run.", "若你奔逃，雨夜或能掩盖踪迹。"),
            slot("family_nearby", "وأهلك قريبون، ولا تريد أن يروا الاعتقال.", "Your family is near, and you do not want them to see an arrest.", "家人就在附近，你不想让他们目睹被捕。")
        ),
        choices = listOf(
            choice(
                t("ادفع رشوة كبيرة واختفِ من الملف", "Pay a heavy bribe and vanish from the file", "重金行贿，从案卷中消失"),
                minWealth = 300L,
                success = cons(t("قُبضت الفضة ومُزّق الأمر؛ اسمك لم يكن هنا قط.", "The silver was taken and the warrant torn; your name was never here.", "银子收下，令状撕毁，你的名字从未出现。"), wealth = -300, karma = -4, bountyDelta = -250, addFlags = listOf("AI_LAW_WARRANT_BRIBED"))
            ),
            choice(
                t("اهرب الآن فوق الأسطح", "Flee now, over the rooftops", "立刻翻屋顶逃走"),
                chance = 0.55,
                success = cons(t("اختفيت في المطر، لكن المكافأة على رأسك كبرت.", "You vanished into the rain, but the price on your head grew.", "你消失在雨中，头上的赏金却涨了。"), health = -4, bountyDelta = 150, reputation = -2, addFlags = listOf("AI_LAW_FLED_WARRANT")),
                failure = cons(t("أُمسكت عند آخر سطح، وأُضيفت المقاومة إلى ملفك.", "You were caught at the last roof, and resistance joined your file.", "你在最后一片屋顶被擒，拒捕也记入案卷。"), health = -8, bountyDelta = 100, prisonYears = 1)
            ),
            choice(
                t("سلّم نفسك واقضِ العقوبة", "Surrender and serve the sentence", "自首服刑"),
                success = cons(t("دخلت السجن برأس مرفوع، وخرج الملف من حياتك.", "You entered prison head high, and the file left your life.", "你昂首入狱，案卷从此离开你的生活。"), prisonYears = 2, bountyDelta = -300, karma = 2, reputation = -2, addFlags = listOf("AI_LAW_SERVED_TIME"))
            )
        )
    )

    private fun safeHavenShelter() = AiEventTemplate(
        id = "law_safe_haven_shelter", category = "LAW", tone = AiBeatTone.RELIEF,
        minAge = 16, maxAge = 300, gate = "SAFE_HAVEN",
        deedKinds = setOf(DeedKind.HELP, DeedKind.RESCUE, DeedKind.OATH_KEPT, DeedKind.MERCY),
        title = t("ملاذ آمن", "The Safe Haven", "避风港"),
        body = t("في هذه المنطقة لا تصل يد المطاردين إليك، واستقبلك {actor} {place}. {motive} {complication}", "In this region the hunters' hand cannot reach you, and {actor} received you {place}. {motive} {complication}", "在这片地界，追捕者的手伸不到你，{actor}{place}接待了你。{motive}{complication}"),
        actors = listOf(
            slot("haven_elder", "شيخ البلدة الذي لا يسلّم ضيفه", "The town elder who never surrenders a guest", "从不交出客人的镇老"),
            slot("innkeeper", "صاحب النزل الذي لا يسأل عن الأسماء", "The innkeeper who never asks names", "从不问姓名的客栈老板"),
            slot("sect_protector", "حامي {sect} في المنطقة", "The protector of {sect} in this region", "{sect}在此地的庇护者"),
            slot("old_friend", "صديق قديم صار ذا نفوذ هنا", "An old friend who now holds influence here", "如今在此地有影响力的旧友")
        ),
        motives = listOf(
            slot("guest_law", "قانون الضيافة هنا أقدم من أي أمر قبض.", "The guest-law here is older than any warrant.", "此地的待客之规比任何通缉令都古老。"),
            slot("debt_owed", "يدينون لك بمعروف لا يُنسى.", "They owe you a kindness that is not forgotten.", "他们欠你一份难忘的恩情。"),
            slot("authority_weak", "سلطة المطاردين هنا اسم بلا يد.", "The hunters' authority here is a name without a hand.", "追捕者的权威在此只是有名无实。"),
            slot("sympathy", "الناس هنا يرون في قضيتك ظلمًا لا جريمة.", "People here see injustice in your case, not crime.", "这里的人认为你的案子是不公，而非罪行。")
        ),
        places = places,
        complications = listOf(
            slot("watchers_at_border", "والمطاردون ينتظرون عند حدود المنطقة.", "The hunters wait at the region's border.", "追捕者在地界边缘等候。"),
            slot("shelter_not_forever", "والمأوى ليس أبديًا؛ الصبر له حدود.", "Shelter is not forever; patience has limits.", "庇护并非永远，耐心有限。"),
            slot("help_expected", "ومن يُحمى هنا يُتوقع منه أن يردّ الجميل عملًا.", "Whoever is sheltered here is expected to repay in deeds.", "受庇护者须以行动回报。"),
            slot("news_travels", "وخبر وجودك قد يسافر أسرع منك.", "News of your presence may travel faster than you.", "你在此的消息可能传得比你还快。")
        ),
        choices = listOf(
            choice(
                t("ابقَ واخدم البلدة حتى يبرد ملفك", "Stay and serve the town until your file cools", "留下为镇子做事，等案卷冷却"),
                success = cons(t("صرت من أهل المكان، وبردت المطاردة مع الفصول.", "You became one of the town, and the hunt cooled with the seasons.", "你成了镇上的人，追捕随季节冷却。"), karma = 3, reputation = 2, bountyDelta = -60, relationshipDelta = 6)
            ),
            choice(
                t("ادفع مقابل الحماية بكرامة", "Pay for the protection with dignity", "体面地为庇护付费"),
                minWealth = 120L,
                success = cons(t("قُبلت فضتك كهدية ضيف لا كثمن خوف.", "Your silver was accepted as a guest's gift, not a price of fear.", "你的银子被当作客人的礼物收下，而非恐惧的代价。"), wealth = -120, relationshipDelta = 5, bountyDelta = -40)
            ),
            choice(
                t("اشكرهم وارحل قبل أن تجلب الخطر إليهم", "Thank them and leave before you bring danger to them", "致谢后离开，免得给他们带来危险"),
                success = cons(t("رحلت في الليل؛ حمايتهم لك بقيت دينًا في عنقك.", "You left at night; their protection stayed a debt on your neck.", "你夜里离开，他们的庇护成了你欠下的债。"), karma = 4, charisma = 2, health = -2)
            )
        )
    )

}
