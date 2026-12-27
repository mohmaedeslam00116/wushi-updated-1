package com.example.data.story

import com.example.data.model.DeedKind
import com.example.data.model.EventConsequences

/**
 * Phase 2 family/clan beats (content only; integrator concats
 * [AiFamilyEventTemplates.templates] into AiEventTemplates.all).
 * Gates: FAMILY_FEUD = a non-player house feuds with the player,
 * MARRIED = player is married into a house, MARRIAGE_OFFER =
 * unmarried player plus an eligible non-player house (the offer
 * never surfaces for a married player or with no house to send it).
 * Each template: 4 actors x 4 motives x 6 shared places x 4
 * complications = 384 slot combinations. Placeholders are only the
 * composer's existing set ({actor}/{motive}/{place}/{complication}/
 * {city}/{sect}). Consequences stay bounded like Phase 1, plus
 * relationship/flag marks the family engine can read later.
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

object AiFamilyEventTemplates {

    /** Shared place pool for this family of beats (6 places). */
    private val places: List<AiSlotOption> = listOf(
        slot("ancestral_hall", "في قاعة الأسلاف حيث تُعلَّق الألواح", "in the ancestral hall where the tablets hang", "在悬挂牌位的祠堂里"),
        slot("family_gate", "أمام بوابة دار العائلة", "before the family estate gate", "在家族宅院门前"),
        slot("wedding_lane", "في زقاق الأفراح المزيّن بالفوانيس الحمراء", "in the wedding lane hung with red lanterns", "在挂满红灯笼的喜巷"),
        slot("graveyard_path", "على درب مقبرة العائلة", "on the path to the family graveyard", "在通往家族墓地的路上"),
        slot("banquet_room", "في قاعة الولائم بعد انصراف الضيوف", "in the banquet room after the guests left", "在宾客散去后的宴厅"),
        slot("county_road", "على طريق المقاطعة خارج {city}", "on the county road outside {city}", "在{city}外的县道上")
    )

    val templates: List<AiEventTemplate> = listOf(
        feudDemand(),
        heirGrudgeReturn(),
        marriageAllianceOffer(),
        familyAid()
    )

    private fun feudDemand() = AiEventTemplate(
        id = "fam_feud_demand", category = "FAMILY", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, gate = "FAMILY_FEUD",
        deedKinds = setOf(DeedKind.MURDER, DeedKind.HARM, DeedKind.HUMILIATION, DeedKind.BETRAYAL),
        title = t("مطلب الثأر العائلي", "The Family's Feud Demand", "家族的血仇索求"),
        body = t("وصل {actor} {place} يحمل لوحًا مكتوبًا بمطالب العائلة. {motive} {complication}", "{actor} arrived {place} carrying a tablet of the family's demands. {motive} {complication}", "{actor}{place}，带来写满家族索求的木牌。{motive}{complication}"),
        actors = listOf(
            slot("elder", "كبير العائلة بشعره الأبيض", "The white-haired family elder", "白发苍苍的族老"),
            slot("widow_head", "ربة الدار التي تدير الحسابات", "The matriarch who keeps the accounts", "掌管账目的主母"),
            slot("envoy", "رسول العائلة بحزام الحداد", "The family envoy in a mourning sash", "系着孝带的家族使者"),
            slot("second_son", "الابن الثاني الذي لا ينسى", "The second son who never forgets", "从不忘仇的次子")
        ),
        motives = listOf(
            slot("blood_debt", "يطالب بتعويضٍ عن دمٍ سُفك ولم يُسوَّ بعد.", "They demand compensation for blood shed and never settled.", "索要未曾了结的血债赔偿。"),
            slot("land_taken", "يقول إن أرض العائلة أُخذت باسمك ويجب أن تعود.", "They say family land was taken in your name and must return.", "称家族田地因你被夺，必须归还。"),
            slot("name_shamed", "يريد اعتذارًا علنيًا يمحو ما لحق باسم العائلة.", "They want a public apology to wash the family name.", "要当众道歉，洗清家族名声。"),
            slot("heir_hurt", "ابنهم وريث الدار جُرح في حادثٍ يربطونه بك.", "Their heir was hurt in an incident they tie to you.", "其继承人在与你有关的事件中受伤。")
        ),
        places = places,
        complications = listOf(
            slot("tablet_witnesses", "والألواح التذكارية شاهدة، فالكذب هنا أثقل.", "The memorial tablets witness it; lying here weighs more.", "牌位在上，在此撒谎代价更重。"),
            slot("deadline", "ومهلة الرد تنتهي مع اكتمال القمر.", "The deadline to answer ends with the full moon.", "答复期限到月圆之夜为止。"),
            slot("sect_watching", "وعيون {sect} تراقب كيف ستنتهي الخصومة.", "Eyes from {sect} watch how the feud will end.", "{sect}正注视这场恩怨如何收场。"),
            slot("young_hotheads", "وشباب العائلة خلفه أيديهم على مقابض السيوف.", "The family's young hotheads stand behind, hands on sword hilts.", "身后家族子弟手按剑柄。")
        ),
        choices = listOf(
            choice(
                t("ادفع التعويض كاملًا وأغلق الملف", "Pay the compensation in full and close the matter", "全额赔偿，了结此事"),
                minWealth = 200L,
                success = cons(t("قُبضت الفضة وخُتم اللوح؛ الخصومة نامت أخيرًا.", "The silver was taken and the tablet sealed; the feud finally slept.", "银两收下，木牌封存，恩怨终于平息。"), wealth = -200, karma = 2, relationshipDelta = 8, addFlags = listOf("AI_FAM_FEUD_SETTLED"))
            ),
            choice(
                t("تفاوض على نصف المطلب وقسمٍ علني", "Negotiate half the demand and a public oath", "谈判减半赔偿并当众立誓"),
                chance = 0.6,
                success = cons(t("رضي الكبير بنصفٍ وقسم؛ بقي باب الصلح مواربًا.", "The elder accepted half and an oath; the door to peace stayed ajar.", "族老接受半数与誓言，和解之门留了一线。"), wealth = -100, charisma = 2, relationshipDelta = 5),
                failure = cons(t("رُفض عرضك كإهانة ثانية، وازدادت النار.", "Your offer was refused as a second insult, and the fire grew.", "你的提议被视为第二次羞辱，怒火更盛。"), reputation = -3, relationshipDelta = -8)
            ),
            choice(
                t("ارفض وذكّرهم بما فعلوه هم أولًا", "Refuse, and remind them what they did first", "拒绝，并提醒他们先做了什么"),
                success = cons(t("سكت الرسول؛ الحقيقة القديمة لم تكن في صالحهم.", "The envoy fell silent; the old truth was not on their side.", "使者沉默了，旧事并不站在他们那边。"), reputation = 2, relationshipDelta = -6, addFlags = listOf("AI_FAM_FEUD_DEFIED"))
            )
        )
    )

    private fun heirGrudgeReturn() = AiEventTemplate(
        id = "fam_heir_grudge_return", category = "FAMILY", tone = AiBeatTone.CONFLICT,
        minAge = 20, maxAge = 300, gate = "FAMILY_FEUD",
        deedKinds = setOf(DeedKind.MURDER, DeedKind.HARM, DeedKind.HUMILIATION, DeedKind.BETRAYAL, DeedKind.DUEL_WIN),
        title = t("عودة وريث الضغينة", "The Heir of the Grudge Returns", "怀恨的继承人归来"),
        body = t("كبر الطفل الذي تركته خلفك، وجاءك {actor} {place}. {motive} {complication}", "The child you left behind has grown; {actor} came to you {place}. {motive} {complication}", "你当年留下的孩子已经长大，{actor}{place}找上门来。{motive}{complication}"),
        actors = listOf(
            slot("grown_heir", "وريث العائلة وقد بلغ رشده", "The family heir, now come of age", "已成年的家族继承人"),
            slot("daughter", "ابنة الدار بسيف أبيها", "The daughter of the house with her father's sword", "佩着父亲之剑的家中女儿"),
            slot("adopted", "الابن المتبنّى الذي ورث الحكاية", "The adopted son who inherited the story", "继承了这段往事的养子"),
            slot("young_head", "رئيس العائلة الشاب الجديد", "The family's new young head", "家族新任的年轻家主")
        ),
        motives = listOf(
            slot("inherited_memory", "حمل ذاكرة أهله كما يحمل اسمه، وجاء يسأل عن الحقيقة.", "They carry their kin's memory like their name, and came asking for the truth.", "如背负姓氏般背负家人的记忆，来问真相。"),
            slot("prove_worth", "يريد أن يثبت للعائلة أنه أهلٌ لقيادتها بمواجهتك.", "They want to prove to the family they can lead it, by facing you.", "想通过面对你，向家族证明自己能当家。"),
            slot("settle_before_wedding", "لا يريد أن يتزوج وخصومة قديمة معلّقة فوق رأسه.", "They will not marry with an old feud hanging over their head.", "不愿带着未了的恩怨成婚。"),
            slot("revenge_or_release", "جاء يقرر: ثأرٌ أو تحريرٌ من حكاية لم يخترها.", "They came to decide: revenge, or release from a story they never chose.", "来做决定：复仇，还是从未选择的往事中解脱。")
        ),
        places = places,
        complications = listOf(
            slot("looks_like_parent", "ووجهه يشبه وجه من رحل حتى آلمك النظر.", "Their face resembles the one who is gone, enough to hurt.", "面容酷似逝者，看得人心痛。"),
            slot("family_behind", "والعائلة كلها تنتظر ما سيعود به إليهم.", "The whole family waits for what they will bring back.", "全家都在等他带回什么结果。"),
            slot("old_letter", "وفي يده رسالة قديمة لم تُفتح قط.", "In their hand is an old letter never opened.", "手中握着一封从未拆开的旧信。"),
            slot("city_talking", "وأهل {city} يتناقلون خبر عودته منذ الصباح.", "All {city} has traded news of their return since morning.", "{city}从清晨起便在传他归来的消息。")
        ),
        choices = listOf(
            choice(
                t("احكِ الحقيقة كاملة كما حدثت", "Tell the whole truth as it happened", "如实讲述全部真相"),
                chance = 0.65,
                success = cons(t("سمع حتى النهاية، ثم أغمض سيفه ببطء.", "They listened to the end, then slowly sheathed their sword.", "听完之后，缓缓收剑入鞘。"), karma = 3, relationshipDelta = 10, addFlags = listOf("AI_FAM_HEIR_RECONCILED")),
                failure = cons(t("لم يصدق حرفًا؛ الحكاية التي تربّى عليها أقوى.", "They believed not a word; the story they were raised on is stronger.", "一字不信，从小听大的说法更牢固。"), reputation = -2, relationshipDelta = -8)
            ),
            choice(
                t("اقبل مبارزته وانهِ الخصومة بالسيف", "Accept their duel and end the feud by the sword", "接受决斗，以剑了结恩怨"),
                chance = 0.6,
                success = cons(t("نزعتَ سلاحه ولم تجرحه؛ احترمك رغمًا عنه.", "You disarmed them without wounding; respect came despite them.", "你夺其兵刃而不伤人，他不得不敬。"), reputation = 3, qi = 2, health = -3, relationshipDelta = 4),
                failure = cons(t("جرحك الوريث الشاب ورفع رأسه أمام عائلته.", "The young heir wounded you and raised their head before the family.", "年轻继承人伤了你，在家人面前扬眉。"), health = -8, reputation = -3, relationshipDelta = -6)
            ),
            choice(
                t("اعرض عليه مكانًا في دارك بدل الثأر", "Offer them a place in your household instead of revenge", "邀他入你门下，代替复仇"),
                minWealth = 100L,
                success = cons(t("تردد طويلًا، ثم جلس إلى مائدتك.", "They hesitated long, then sat at your table.", "犹豫良久，终究坐到了你的席上。"), wealth = -100, charisma = 3, relationshipDelta = 8)
            )
        )
    )

    private fun marriageAllianceOffer() = AiEventTemplate(
        id = "fam_marriage_alliance_offer", category = "FAMILY", tone = AiBeatTone.OPPORTUNITY,
        minAge = 18, maxAge = 300, gate = "MARRIAGE_OFFER",
        deedKinds = setOf(DeedKind.RESCUE, DeedKind.GENEROSITY, DeedKind.OATH_KEPT, DeedKind.HELP),
        title = t("عرض تحالف بالمصاهرة", "A Marriage Alliance Offered", "联姻之议"),
        body = t("أرسلت عائلة محترمة {actor} {place} بعرضٍ لا يُقال بصوتٍ عالٍ. {motive} {complication}", "A respected family sent {actor} {place} with an offer not spoken aloud. {motive} {complication}", "一户体面人家派{actor}{place}，带来不便明言的提议。{motive}{complication}"),
        actors = listOf(
            slot("matchmaker", "الخاطبة الشهيرة في {city}", "The famed matchmaker of {city}", "{city}有名的媒婆"),
            slot("family_aunt", "عمّة العائلة الحكيمة", "The family's wise aunt", "家中明理的姑母"),
            slot("elder_brother", "الأخ الأكبر للعروس المحتملة", "The elder brother of the prospective bride", "准新娘的长兄"),
            slot("steward", "وكيل الدار بسجل الأنساب", "The household steward with the genealogy register", "捧着族谱的管家")
        ),
        motives = listOf(
            slot("join_houses", "يريدون وصل الدارين بزواجٍ يربط الاسمين.", "They wish to join the two houses with a marriage binding both names.", "愿以婚姻连接两家，绑定两姓。"),
            slot("secure_trade", "المصاهرة عندهم عقد تجارةٍ وحمايةٍ في آن.", "For them marriage is a trade pact and a shield at once.", "在他们看来，联姻既是商约也是护盾。"),
            slot("end_old_tension", "زواجٌ واحد قد يدفن توترًا عمره جيل.", "One wedding could bury a tension a generation old.", "一场婚事可埋葬一代人的紧张。"),
            slot("heir_needed", "دارهم بلا وريثٍ ذكر، واسمك يصلح أن يحملها.", "Their house has no male heir, and your name could carry it.", "其家无男嗣，你的名字足以承继。")
        ),
        places = places,
        complications = listOf(
            slot("dowry_rich", "والمهر المعروض سخيٌّ حتى أثار همس السوق.", "The dowry offered is generous enough to stir market whispers.", "嫁妆丰厚，引得市集窃窃私语。"),
            slot("sect_opinion", "و{sect} سترى في التحالف وزنًا لا يُستهان به.", "{sect} will read real weight into the alliance.", "{sect}会看重这桩联盟。"),
            slot("bride_willing", "وقيل إن الفتاة نفسها لا تعارض.", "It is said the young woman herself does not object.", "听说姑娘本人并不反对。"),
            slot("rival_family", "وعائلة منافسة تراقب وتتمنى فشل العرض.", "A rival family watches, hoping the offer fails.", "对手家族在旁窥视，盼此议告吹。")
        ),
        choices = listOf(
            choice(
                t("اقبل التحالف وحدّد يوم العرس", "Accept the alliance and set the wedding day", "接受联姻，定下婚期"),
                success = cons(t("عُلّقت الفوانيس الحمراء؛ صارت لك عائلة ثانية.", "Red lanterns were hung; you gained a second family.", "红灯笼挂起，你多了一户家人。"), wealth = -120, reputation = 3, charisma = 2, relationshipDelta = 10, addFlags = listOf("AI_FAM_ALLIANCE_ACCEPTED"))
            ),
            choice(
                t("اطلب مهلة سنة لتعرف الدار عن قرب", "Ask a year's grace to know the house closely", "请求一年之期，先了解这户人家"),
                success = cons(t("قُبلت المهلة باحترام؛ الباب بقي مفتوحًا.", "The grace was granted with respect; the door stayed open.", "对方体面地应允，门仍敞开。"), smarts = 2, relationshipDelta = 4)
            ),
            choice(
                t("ارفض بلطف واهدِهم هدية تليق", "Decline gently, with a fitting gift", "婉拒，并送上得体的礼物"),
                minWealth = 80L,
                success = cons(t("رُفض العرض وبقي الودّ؛ نادرٌ أن يحدث الاثنان.", "The offer was refused and goodwill kept; rarely do both happen.", "提议被拒而情谊保留，实属难得。"), wealth = -80, karma = 2, relationshipDelta = 2)
            )
        )
    )

    private fun familyAid() = AiEventTemplate(
        id = "fam_family_aid", category = "FAMILY", tone = AiBeatTone.RELIEF,
        minAge = 18, maxAge = 300, gate = "MARRIED",
        deedKinds = setOf(DeedKind.HELP, DeedKind.GENEROSITY, DeedKind.OATH_KEPT, DeedKind.RESCUE),
        title = t("عون الأصهار", "Aid From the In-Laws", "姻亲相助"),
        body = t("حين ضاقت بك الأيام ظهر {actor} {place} دون أن تطلب. {motive} {complication}", "When days turned hard, {actor} appeared {place} unasked. {motive} {complication}", "日子艰难时，{actor}未待开口便{place}出现。{motive}{complication}"),
        actors = listOf(
            slot("father_in_law", "حماك بشعره الأشيب وخطاه الثابتة", "Your grey-haired father-in-law, steady of step", "步履沉稳的岳父"),
            slot("brother_in_law", "أخو زوجتك بقافلة صغيرة", "Your brother-in-law with a small caravan", "带着小商队的内兄"),
            slot("mother_in_law", "حماتك بسلة أدوية وأعشاب", "Your mother-in-law with a basket of medicines and herbs", "提着药草篮子的岳母"),
            slot("family_steward", "وكيل دار الأصهار بمفاتيح المخزن", "The in-laws' steward with the storehouse keys", "拿着库房钥匙的姻亲管家")
        ),
        motives = listOf(
            slot("kin_duty", "يقول إن الدم بالمصاهرة دمٌ لا يُترك في الضيق.", "They say kin by marriage is kin, not left in hardship.", "说姻亲也是亲，不能见难不帮。"),
            slot("repay_kindness", "يردّ معروفًا قديمًا فعلتَه بدارهم.", "They repay an old kindness you did their house.", "来报你昔日对他家的恩情。"),
            slot("protect_name", "سقوطك يمسّ اسمهم، ولن يسمحوا به.", "Your fall would touch their name, and they will not allow it.", "你若倒下会连累他家名声，他们不容。"),
            slot("quiet_love", "لا يشرح كثيرًا؛ العائلة عندهم فعلٌ لا خطبة.", "They explain little; family, to them, is action, not speeches.", "不多解释，在他们看来家人是行动而非言辞。")
        ),
        places = places,
        complications = listOf(
            slot("no_strings", "ولا شرط واحدًا مكتوبًا أو منطوقًا.", "Not one condition, written or spoken.", "没有任何条件，无论明说暗藏。"),
            slot("neighbours_see", "والجيران يرون أن لك ظهرًا يسندك.", "The neighbours see you have a back that supports you.", "邻里都看见你有人撑腰。"),
            slot("modest_but_real", "والعون متواضع لكنه حقيقي ويصل في وقته.", "The aid is modest but real, and arrives in time.", "援助微薄却真实，且来得及时。"),
            slot("debt_of_heart", "وسيبقى في قلبك دينٌ لا يُقاس بالفضة.", "A debt will stay in your heart that silver cannot measure.", "心中会留下一笔银两难量的债。")
        ),
        choices = listOf(
            choice(
                t("اقبل العون واشكرهم أمام الناس", "Accept the aid and thank them before everyone", "接受援助，当众致谢"),
                success = cons(t("قامت دارك من جديد، وعرف الحيّ من سندك.", "Your household stood again, and the street knew who held you up.", "家业重新站起，街坊都知道谁扶了你。"), wealth = 180, health = 4, reputation = -2, relationshipDelta = 8)
            ),
            choice(
                t("اقبل نصف العون وردّ الباقي كرامةً", "Accept half, return the rest with dignity", "接受一半，其余体面退回"),
                success = cons(t("ابتسم حماك؛ الكرامة عندهم لغة مفهومة.", "Your father-in-law smiled; dignity is a language they understand.", "岳父笑了，体面是他们懂的语言。"), wealth = 90, qi = -2, reputation = 2, relationshipDelta = 6)
            ),
            choice(
                t("ارفض واطلب دعاءهم فقط", "Refuse, and ask only for their good wishes", "婉拒，只求他们的祝福"),
                success = cons(t("رحلوا متأثرين؛ بابهم سيبقى مفتوحًا لك دائمًا.", "They left moved; their door will always stay open to you.", "他们感动而去，家门永远为你敞开。"), karma = 3, charisma = 2, relationshipDelta = 5)
            )
        )
    )

}
