package com.example.data.story

import com.example.data.model.DeedKind
import com.example.data.model.EventConsequences

/**
 * Emergent-event templates for the AI core (Phase 1, WP-D).
 *
 * Each template is a slot machine over four authored slot pools —
 * actor (epithet) x motive x place x complication — wrapped in a
 * trilingual body with {actor} / {motive} / {place} / {complication} /
 * {city} / {sect} placeholders, plus 2-3 choices whose consequences are
 * deliberately bounded (stat gains <= 4, health loss >= -10, wealth within
 * -250..300, bounty <= 150, no prison, no items/techniques): the payoff is
 * that the world remembered, not stat inflation. This file is content
 * only; EmergentEventComposer (core:engine) rolls the slots and builds the
 * GameEvent, AiDirector paces when one may surface.
 *
 * Combination math, honestly: every template authors 4 actors x 4 motives
 * x 4 complications of its own and shares one pool of 6 places, so one
 * template renders 4 x 4 x 6 x 4 = 384 distinct slot combinations and the
 * 14 templates render 5,376 in total (see [AiEventTemplates.totalCombinations]).
 * That is surface variety, not 5,376 stories: the body frame and choices
 * are fixed per template, the place pool is shared, and a real subject's
 * name is prepended to the rolled actor epithet rather than replacing it,
 * so the count holds per subject instead of collapsing when an NPC is
 * named. Template cooldown (6 years) and the director's emergent cooldown
 * mean a single life sees a small, spaced subset of these.
 */

/** Pacing flavour the director matches against its tension band. */
enum class AiBeatTone { CRISIS, CONFLICT, RELIEF, OPPORTUNITY }

/** One trilingual string, Arabic-first like the rest of core:story. */
data class AiTriText(val ar: String, val en: String, val zh: String)

/** One authored slot option; [id] is stable for tests and debugging. */
data class AiSlotOption(val id: String, val text: AiTriText)

/** One choice of a template; consequences are pre-bounded (see file doc). */
data class AiChoiceTemplate(
    val text: AiTriText,
    val chance: Double = 1.0,
    val success: EventConsequences = EventConsequences(),
    val failure: EventConsequences = EventConsequences(),
    val minWealth: Long? = null
)

/**
 * One emergent beat. [deedKinds] links the template to the deed ledger:
 * an unsettled deed of a matching kind raises its director weight, so a
 * betrayal makes blackmail/sanction beats likelier than a rescue does.
 * [requiresSect] templates only enter the pool for a sect member.
 */
data class AiEventTemplate(
    val id: String,
    val category: String,
    val tone: AiBeatTone,
    val minAge: Int,
    val maxAge: Int,
    val requiresSect: Boolean = false,
    val deedKinds: Set<DeedKind> = emptySet(),
    val title: AiTriText,
    val body: AiTriText,
    val actors: List<AiSlotOption>,
    val motives: List<AiSlotOption>,
    val places: List<AiSlotOption>,
    val complications: List<AiSlotOption>,
    val choices: List<AiChoiceTemplate>,
    /**
     * Phase 2 eligibility gate (string vocabulary, "" = ungated).
     * EmergentEventComposer filters through AiPhase2Eligibility;
     * additive with a default so Phase 1 templates are unchanged.
     */
    val gate: String = ""
) {
    /** Distinct slot combinations this template can render. */
    val combinationCount: Long
        get() = actors.size.toLong() * motives.size * places.size * complications.size
}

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

/** Consequences with a trilingual outcome line attached to the success side. */
private fun cons(
    outcome: AiTriText,
    qi: Int = 0, health: Int = 0, smarts: Int = 0, reputation: Int = 0,
    karma: Int = 0, wealth: Long = 0L, charisma: Int = 0,
    cultivationProgress: Int = 0, relationshipDelta: Int = 0,
    bountyDelta: Long = 0L
) = EventConsequences(
    qi = qi, health = health, smarts = smarts, reputation = reputation,
    karma = karma, wealth = wealth, charisma = charisma,
    cultivationProgress = cultivationProgress,
    relationshipDelta = relationshipDelta, bountyDelta = bountyDelta,
    outcomeEn = outcome.en, outcomeAr = outcome.ar, outcomeZh = outcome.zh
)

object AiEventTemplates {

    /** Shared place pool (prepositional phrases, fit every body frame). */
    val places: List<AiSlotOption> = listOf(
        slot("ferry", "عند رصيف العبّارة القديم", "at the old ferry landing", "在旧渡口"),
        slot("teahouse", "في مقهى السوق المزدحم", "in the crowded market teahouse", "在喧闹的市集茶馆"),
        slot("gate", "أمام بوابة المدينة عند الغروب", "before the city gate at dusk", "在黄昏的城门前"),
        slot("bamboo", "في بستان الخيزران خارج الأسوار", "in the bamboo grove outside the walls", "在城外竹林"),
        slot("bridge", "على الجسر الحجري فوق النهر", "on the stone bridge over the river", "在河上的石桥"),
        slot("inn_yard", "في فناء النزل الخلفي", "in the inn's back yard", "在客栈后院")
    )

    // Phase 2: family / market / law template lists concat here —
    // byId / totalCombinations derive from `all`, so this is the only
    // wiring point. Their gates are enforced by AiPhase2Eligibility.
    val all: List<AiEventTemplate> = listOf(
        vengeanceReturn(), debtRepaid(), witnessBlackmail(), sectSanction(),
        sectCourtship(), rivalChallenge(), masterTest(), familyPressure(),
        merchantBoycott(), courtInquiry(), legendSpreads(), allianceWedding(),
        warLevy(), oldOath()
    ) + AiFamilyEventTemplates.templates +
        AiMarketEventTemplates.templates +
        AiLawEventTemplates.templates +
        AiWorldEventTemplates.templates

    val byId: Map<String, AiEventTemplate> by lazy { all.associateBy { it.id } }

    /** Sum of every template's slot combinations (see file doc for caveats). */
    val totalCombinations: Long get() = all.sumOf { it.combinationCount }

    // ------------------------------------------------------------ templates

    private fun vengeanceReturn() = AiEventTemplate(
        id = "vengeance_return", category = "COMBAT", tone = AiBeatTone.CRISIS,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.MURDER, DeedKind.BETRAYAL, DeedKind.HUMILIATION, DeedKind.HARM),
        title = t("عودة طالب الثأر", "The Avenger Returns", "复仇者归来"),
        body = t(
            "ظهر {actor} {place}، ولم يكن وحده في ذاكرته. {motive} {complication}",
            "{actor} appeared {place}, and old memory stood beside them. {motive} {complication}",
            "{actor}{place}现身，旧事未了。{motive}{complication}"
        ),
        actors = listOf(
            slot("scarred", "السياف ذو الندبة", "The scarred swordsman", "带疤的剑客"),
            slot("widow", "الأرملة بثوب الحداد", "The widow in mourning dress", "披麻的寡妇"),
            slot("grown_orphan", "اليتيم الذي كبر", "The orphan, now grown", "长大的孤儿"),
            slot("old_servant", "الخادم العجوز الوفي", "The loyal old servant", "忠心的老仆")
        ),
        motives = listOf(
            slot("blood_price", "يطالب بثمن الدم الذي لم يُدفع يومها.", "They demand the blood price left unpaid that day.", "索要当年未付的血债。"),
            slot("name_cleared", "يريد أن يسمع اسم قريبه يُبرَّأ أمام الناس.", "They want a kinsman's name cleared before witnesses.", "要当众为亲人洗清名声。"),
            slot("sword_back", "جاء يسترد سيف العائلة الذي أُخذ منه.", "They came to reclaim the family sword that was taken.", "来讨回被夺走的家传之剑。"),
            slot("oath_to_dead", "أقسم عند قبرٍ أن لا يعود إلا بحقّه.", "They swore at a grave not to return without their due.", "曾在坟前发誓，不讨回公道不归。")
        ),
        places = places,
        complications = listOf(
            slot("crowd", "والحشد يتجمّع، فلا مجال للانسحاب بهدوء.", "A crowd is gathering; slipping away quietly is no longer possible.", "人群围拢，悄悄退走已不可能。"),
            slot("witnesses", "ومعه شهود يحملون روايتهم الخاصة لما حدث.", "Witnesses stand with them, carrying their own version of events.", "身旁站着证人，各有说法。"),
            slot("rain", "والمطر يبدأ، والأرض تحت أقدامكما زلقة.", "Rain begins to fall and the ground underfoot turns slick.", "雨落下来，脚下湿滑。"),
            slot("second_blade", "ولاحظتَ نصلًا ثانيًا ينتظر في الظل.", "You notice a second blade waiting in the shadow.", "你注意到阴影里还有第二把刀。")
        ),
        choices = listOf(
            choice(
                t("واجهه في مبارزة علنية", "Face them in an open duel", "当众与之决斗"),
                chance = 0.65,
                success = cons(t("انتهت المبارزة وبقي اسمك واقفًا.", "The duel ended with your name still standing.", "决斗结束，你的名声仍在。"),
                    reputation = 3, qi = 2, health = -4),
                failure = cons(t("خرجتَ جريحًا والرواية ليست في صالحك.", "You left wounded, and the story is not yours.", "你负伤而退，传言对你不利。"),
                    health = -9, reputation = -3)
            ),
            choice(
                t("ادفع تعويضًا واعترف بالخطأ", "Pay compensation and admit the wrong", "赔偿并认错"),
                success = cons(t("قُبل التعويض، وثقلٌ قديم خفّ عن كتفيك.", "The payment was accepted; an old weight lifted.", "赔偿被接受，旧负减轻。"),
                    wealth = -180, karma = 3, reputation = -1, relationshipDelta = 6)
            ),
            choice(
                t("أنكر كل شيء وارحل", "Deny everything and walk away", "否认一切，转身离去"),
                success = cons(t("رحلتَ، لكن الحكاية ستلحق بك.", "You walked away, but the tale will follow.", "你走了，但故事会追上来。"),
                    reputation = -3, karma = -2, charisma = -1)
            )
        )
    )

    private fun debtRepaid() = AiEventTemplate(
        id = "debt_repaid", category = "WEALTH", tone = AiBeatTone.RELIEF,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.RESCUE, DeedKind.MERCY, DeedKind.GENEROSITY, DeedKind.HELP),
        title = t("دينٌ يُردّ", "A Debt Repaid", "恩债得偿"),
        body = t(
            "وجدك {actor} {place} بعد سنوات من الغياب. {motive} {complication}",
            "{actor} found you {place} after years away. {motive} {complication}",
            "{actor}多年后{place}找到你。{motive}{complication}"
        ),
        actors = listOf(
            slot("merchant_son", "ابن التاجر الذي أنقذتَه", "The merchant's son you once saved", "你曾救过的商人之子"),
            slot("healer", "المعالجة التي داويتَ جرحها", "The healer whose wound you dressed", "你曾为之裹伤的医者"),
            slot("ferryman", "صاحب العبّارة العجوز", "The old ferryman", "老船夫"),
            slot("escort", "حارس القافلة السابق", "The former caravan guard", "昔日的镖师")
        ),
        motives = listOf(
            slot("life_debt", "يقول إن حياته ما زالت مدينة لك منذ ذلك اليوم.", "They say their life has owed you since that day.", "说自那日起便欠你一条命。"),
            slot("prospered", "ازدهرت تجارته ولم ينسَ من وقف معه في الضيق.", "Their trade prospered, and they never forgot who stood by them.", "生意兴旺，未忘患难之交。"),
            slot("letter", "يحمل رسالة شكر كتبها أبوه قبل موته.", "They carry a letter of thanks their father wrote before dying.", "带来亡父生前写的谢信。"),
            slot("promise", "وعد نفسه أن يردّ الجميل قبل أن يشيخ.", "They promised themselves to repay the kindness before growing old.", "曾立誓要在老去前报恩。")
        ),
        places = places,
        complications = listOf(
            slot("public", "والناس حولكما يسمعون، فالرفض سيبدو جفاءً.", "People nearby are listening; refusing would look cold.", "旁人听着，拒绝显得无情。"),
            slot("modest", "وما يحمله متواضع، لكنه كل ما يملك تقريبًا.", "What they carry is modest, yet nearly all they own.", "所携之物微薄，却几乎是全部家当。"),
            slot("urgent", "وعليه أن يرحل قبل غروب الشمس مع قافلته.", "They must leave before sunset with their caravan.", "须在日落前随商队离开。"),
            slot("family_watch", "وعائلته تراقب من بعيد بفخر.", "Their family watches proudly from a distance.", "家人远远望着，满是自豪。")
        ),
        choices = listOf(
            choice(
                t("اقبل الهدية واشكره علنًا", "Accept the gift and thank them publicly", "收下馈赠，当众致谢"),
                success = cons(t("صار معروفك القديم حكاية تُروى بالخير.", "Your old kindness became a tale told warmly.", "旧日善举成了佳话。"),
                    wealth = 160, reputation = 2, relationshipDelta = 5, karma = -1)
            ),
            choice(
                t("ارفض المال واطلب صداقة دائمة", "Refuse the silver, ask for lasting friendship", "拒银两，求长久之谊"),
                success = cons(t("خرجتَ بلا فضة، وبصديق لا يُشترى.", "You left without silver, and with a friend silver cannot buy.", "未得银两，却得挚友。"),
                    karma = 3, charisma = 2, relationshipDelta = 8, reputation = -1)
            ),
            choice(
                t("حوّل الهدية إلى وليمة للحيّ", "Turn the gift into a feast for the neighbourhood", "将馈赠化作街坊宴席"),
                success = cons(t("أكل الحيّ كله باسمك وباسمه.", "The whole street ate in both your names.", "整条街以你二人之名开宴。"),
                    wealth = -40, reputation = 3, charisma = 2, karma = 2)
            )
        )
    )

    private fun witnessBlackmail() = AiEventTemplate(
        id = "witness_blackmail", category = "CRIME", tone = AiBeatTone.CONFLICT,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.THEFT, DeedKind.CRIME, DeedKind.MURDER, DeedKind.BETRAYAL),
        title = t("شاهد يعرف أكثر مما يجب", "A Witness Who Knows Too Much", "知情的目击者"),
        body = t(
            "اقترب {actor} {place} وهمس باسمٍ لا يعرفه إلا من كان هناك. {motive} {complication}",
            "{actor} drew close {place} and whispered a name only someone present could know. {motive} {complication}",
            "{actor}{place}靠近，低声说出只有在场者才知道的名字。{motive}{complication}"
        ),
        actors = listOf(
            slot("inn_servant", "خادم النزل الصامت", "The silent inn servant", "沉默的客栈伙计"),
            slot("beggar", "المتسول الذي يرى كل شيء", "The beggar who sees everything", "眼观一切的乞丐"),
            slot("night_watch", "حارس الليل السابق", "The former night watchman", "昔日的更夫"),
            slot("scribe", "الكاتب الذي دوّن المحضر", "The scribe who wrote the record", "记录案卷的书吏")
        ),
        motives = listOf(
            slot("silver", "يريد فضة مقابل صمتٍ يدوم سنة.", "They want silver for a year of silence.", "要银两换一年的沉默。"),
            slot("protection", "يطلب حمايتك من رجال يطاردونه.", "They ask your protection from men hunting them.", "求你庇护，躲避追杀之人。"),
            slot("revenge_on_you", "يستمتع بأن يراك تتعرّق أخيرًا.", "They relish finally watching you sweat.", "乐于看你终于冒汗。"),
            slot("debt_to_other", "مدين لشخصٍ ثالث وعدَه بحكاية تليق به.", "They owe a third party a story worth telling.", "欠第三人一个值得讲的故事。")
        ),
        places = places,
        complications = listOf(
            slot("copy", "ويقول إن نسخة من الحكاية عند صديق له.", "A copy of the tale, they say, sits with a friend.", "据说故事的副本在朋友手里。"),
            slot("patrol", "ودورية المدينة تمرّ على بعد خطوات.", "A city patrol passes a few steps away.", "巡逻队就在几步外。"),
            slot("drunk", "ورائحة الخمر تفوح منه، فصمته غير مضمون.", "Wine hangs on their breath; their silence is not guaranteed.", "满身酒气，沉默难以保证。"),
            slot("token", "ويُريك شيئًا صغيرًا تركته خلفك يومها.", "They show you a small thing you left behind that day.", "亮出你那日遗落的小物件。")
        ),
        choices = listOf(
            choice(
                t("ادفع واشترِ صمته", "Pay and buy their silence", "付钱买沉默"),
                minWealth = 150,
                success = cons(t("اختفى الشاهد، وبقي السؤال: إلى متى؟", "The witness vanished; the question remains: for how long?", "目击者消失，问题是能沉默多久。"),
                    wealth = -150, karma = -1)
            ),
            choice(
                t("خوّفه حتى ينسى ما رأى", "Frighten them into forgetting", "吓得他忘掉所见"),
                chance = 0.6,
                success = cons(t("هرب الشاهد ولم يعد يذكر اسمك.", "The witness fled and no longer speaks your name.", "目击者逃走，不再提你的名字。"),
                    reputation = -2, karma = -3),
                failure = cons(t("صرخ الشاهد فاجتمع الناس وسمعوا كل شيء.", "The witness screamed; the crowd heard everything.", "目击者大喊，众人听了个遍。"),
                    reputation = -4, bountyDelta = 120)
            ),
            choice(
                t("اعترف علنًا واقطع الطريق على الابتزاز", "Confess openly and cut the blackmail short", "当众坦白，断绝勒索"),
                success = cons(t("دفعتَ ثمن الحقيقة مرة واحدة، لا كل سنة.", "You paid for the truth once, not every year.", "为真相付一次代价，而非年年付。"),
                    reputation = -3, karma = 3, bountyDelta = 60)
            )
        )
    )

    private fun sectSanction() = AiEventTemplate(
        id = "sect_sanction", category = "POLITICS", tone = AiBeatTone.CONFLICT,
        minAge = 14, maxAge = 300, requiresSect = true,
        deedKinds = setOf(DeedKind.SECT_DEFIANCE, DeedKind.OATH_BROKEN, DeedKind.CRIME, DeedKind.HUMILIATION),
        title = t("عقوبة من الطائفة", "Sanction from the Sect", "门派责罚"),
        body = t(
            "وصل {actor} {place} يحمل ختم {sect} وقرارًا مكتوبًا. {motive} {complication}",
            "{actor} arrived {place} carrying the seal of {sect} and a written verdict. {motive} {complication}",
            "{actor}携{sect}之印与判书{place}而至。{motive}{complication}"
        ),
        actors = listOf(
            slot("discipline_elder", "شيخ الانضباط الصارم", "The stern discipline elder", "严厉的执法长老"),
            slot("envoy", "مبعوث الطائفة الرسمي", "The sect's formal envoy", "门派正式使者"),
            slot("senior_brother", "الأخ الأكبر الذي درّبك", "The senior brother who trained you", "曾教你功夫的大师兄"),
            slot("record_keeper", "حارس سجلّات الطائفة", "The keeper of the sect records", "门派典籍执事")
        ),
        motives = listOf(
            slot("broken_rule", "يقول إنك كسرت قاعدة لا تُكسر مرتين.", "You broke a rule, they say, that is not broken twice.", "说你触犯了不可再犯的门规。"),
            slot("complaint", "وصلت شكاوى باسمك إلى مجلس الشيوخ.", "Complaints bearing your name reached the elders' council.", "关于你的投诉已达长老会。"),
            slot("example", "يريد المجلس أن يجعل منك عبرة للتلاميذ.", "The council means to make an example of you for the disciples.", "长老会要拿你儆戒弟子。"),
            slot("rival_report", "خصم داخل الطائفة رفع تقريرًا مفصّلًا عنك.", "A rival inside the sect filed a detailed report on you.", "派内对手递上了关于你的详细报告。")
        ),
        places = places,
        complications = listOf(
            slot("disciples_watch", "وتلاميذ صغار يراقبون كيف ستردّ.", "Young disciples watch how you will answer.", "年轻弟子看着你如何应对。"),
            slot("deadline", "والقرار يمهلك ثلاثة أيام فقط للردّ.", "The verdict gives you only three days to answer.", "判书只给三日答复。"),
            slot("sealed_letter", "ومع القرار رسالة مختومة لا تُفتح إلا أمام المجلس.", "With the verdict comes a sealed letter, to open only before the council.", "判书附密封信，只能当长老会面拆开。"),
            slot("old_friend", "وصوت المبعوث يلين حين يذكر اسمك القديم.", "The envoy's voice softens at your old name.", "使者提及你的旧名时语气放软。")
        ),
        choices = listOf(
            choice(
                t("اقبل العقوبة بصمت وكرامة", "Accept the sanction with quiet dignity", "平静有尊严地接受责罚"),
                success = cons(t("احترمك حتى من عاقبوك.", "Even those who punished you came to respect you.", "连责罚你的人也心生敬意。"),
                    reputation = 2, cultivationProgress = 3, wealth = -60, karma = 1)
            ),
            choice(
                t("دافع عن نفسك أمام المجلس", "Defend yourself before the council", "在长老会前自辩"),
                chance = 0.55,
                success = cons(t("سقطت التهمة وبقيت مكانتك.", "The charge fell and your standing held.", "指控撤销，地位保全。"),
                    reputation = 3, smarts = 2),
                failure = cons(t("ازدادت العقوبة لأنك جادلت.", "The sanction grew because you argued.", "因争辩，责罚加重。"),
                    reputation = -3, wealth = -120)
            ),
            choice(
                t("اترك الطائفة قبل أن تطردك", "Leave the sect before it expels you", "在被逐出前离开门派"),
                success = cons(t("خرجتَ حرًّا، وبلا بيتٍ يأويك.", "You left free, and without a home to shelter you.", "你自由了，也无家可归。"),
                    reputation = -2, charisma = 1, karma = -1)
            )
        )
    )

    private fun sectCourtship() = AiEventTemplate(
        id = "sect_courtship", category = "POLITICS", tone = AiBeatTone.OPPORTUNITY,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.DUEL_WIN, DeedKind.SECT_SERVICE, DeedKind.RESCUE, DeedKind.TEACHING),
        title = t("طائفة تخطب ودّك", "A Sect Courts You", "门派招揽"),
        body = t(
            "جاء {actor} {place} بهدية وخطابٍ مختوم بالشمع. {motive} {complication}",
            "{actor} came {place} with a gift and a wax-sealed letter. {motive} {complication}",
            "{actor}携礼物与火漆信{place}而来。{motive}{complication}"
        ),
        actors = listOf(
            slot("recruiter", "مجنّد الطائفة اللبق", "The sect's smooth-tongued recruiter", "能言善道的招揽使"),
            slot("young_heir", "وريث الطائفة الشاب", "The sect's young heir", "门派的年轻继承人"),
            slot("retired_elder", "الشيخ المتقاعد الوقور", "The dignified retired elder", "德高望重的退隐长老"),
            slot("swordswoman", "السيافة المشهورة منهم", "Their famed swordswoman", "他们闻名的女剑客")
        ),
        motives = listOf(
            slot("talent", "سمعوا بموهبتك ويريدونها داخل أسوارهم.", "Word of your talent reached them; they want it inside their walls.", "听闻你的天赋，想收入门墙。"),
            slot("war_coming", "حرب قادمة، ويجمعون كل سيف يستطيعون.", "War is coming, and they gather every sword they can.", "大战将至，他们广聚剑客。"),
            slot("empty_seat", "مقعد شاغر في مجلسهم يناسب اسمك.", "An empty seat on their council fits your name.", "长老会有一空席，正合你的名声。"),
            slot("rival_denied", "يريدونك عندهم حتى لا تذهب إلى خصومهم.", "They want you with them so rivals cannot have you.", "招你入门，以免落入对手之手。")
        ),
        places = places,
        complications = listOf(
            slot("gift_heavy", "والهدية أثقل مما يليق بمجرد تعارف.", "The gift is heavier than a mere introduction warrants.", "礼物之重，远超初识之礼。"),
            slot("spies", "وعيون من طائفة أخرى تراقب اللقاء.", "Eyes from another sect watch the meeting.", "另一派的眼线盯着这次会面。"),
            slot("terms", "والشروط مكتوبة بخطٍّ صغير في آخر الخطاب.", "The terms are written small at the letter's end.", "条件写在信末小字里。"),
            slot("deadline", "والعرض ينتهي مع اكتمال القمر.", "The offer expires with the full moon.", "邀约至月圆为止。")
        ),
        choices = listOf(
            choice(
                t("اقبل العرض وادخل بابهم", "Accept the offer and enter their gate", "接受邀约，入门"),
                success = cons(t("صار لك بيتٌ جديد وديون ولاء جديدة.", "You gained a new home, and new debts of loyalty.", "有了新家，也有了新的忠诚之债。"),
                    reputation = 3, wealth = 120, karma = -1)
            ),
            choice(
                t("تفاوض على شروط أفضل", "Negotiate better terms", "谈判更好的条件"),
                chance = 0.6,
                success = cons(t("رفعوا العرض واحترموا جرأتك.", "They raised the offer and respected your nerve.", "他们提高条件，也敬你的胆识。"),
                    wealth = 220, charisma = 2, reputation = 1),
                failure = cons(t("انسحبوا بأدبٍ بارد، وأُغلق الباب.", "They withdrew with cold courtesy; the door closed.", "他们冷淡告退，门已关上。"),
                    reputation = -1, charisma = -1)
            ),
            choice(
                t("ارفض بأدب وابقَ حرًّا", "Decline politely and stay free", "婉拒，保持自由"),
                success = cons(t("احترموا رفضك، وبقي اسمك مستقلًّا.", "They respected the refusal; your name stayed your own.", "他们尊重你的拒绝，你仍是自由身。"),
                    reputation = 2, karma = 1)
            )
        )
    )

    private fun rivalChallenge() = AiEventTemplate(
        id = "rival_challenge", category = "COMBAT", tone = AiBeatTone.CONFLICT,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.DUEL_WIN, DeedKind.HUMILIATION, DeedKind.DUEL_LOSS),
        title = t("تحدٍّ من منافس", "A Rival's Challenge", "对手挑战"),
        body = t(
            "وقف {actor} {place} وألقى قفاز التحدي عند قدميك. {motive} {complication}",
            "{actor} stood {place} and threw a challenge glove at your feet. {motive} {complication}",
            "{actor}{place}站定，将挑战手套掷于你脚前。{motive}{complication}"
        ),
        actors = listOf(
            slot("proud_youth", "الشاب المغرور بسيفه", "The youth proud of his sword", "自负的少年剑客"),
            slot("old_rival", "منافسك القديم من أيام التدريب", "Your old rival from training days", "昔日同修的对手"),
            slot("wandering_blade", "السياف الجوّال الباحث عن اسم", "The wandering blade hunting a name", "闯荡江湖求名的剑客"),
            slot("sect_champion", "بطل الطائفة المجاورة", "The neighbouring sect's champion", "邻派的首席弟子")
        ),
        motives = listOf(
            slot("ranking", "يريد مقعدك في قائمة أسماء المدينة.", "They want your place in the city's roll of names.", "要夺你在城中名册上的位置。"),
            slot("old_loss", "لم ينسَ خسارته أمامك قبل سنوات.", "They never forgot losing to you years ago.", "未忘多年前败于你手。"),
            slot("master_order", "أستاذه أمره أن يختبرك بنفسه.", "Their master ordered them to test you personally.", "师父命他亲自试你。"),
            slot("crowd_name", "سمع اسمك في كل مقهى وضاق به.", "Your name in every teahouse has begun to grate.", "茶馆里处处是你的名字，令他不快。")
        ),
        places = places,
        complications = listOf(
            slot("betting", "والمراهنات بدأت قبل أن تجيب.", "Betting has already begun before you answer.", "你未答应，赌局已开。"),
            slot("students", "وتلاميذ من الطرفين ينتظرون الدرس.", "Disciples from both sides await the lesson.", "双方弟子等着看这一课。"),
            slot("injury", "وذراعك ما زالت تؤلمك من تدريب الأمس.", "Your arm still aches from yesterday's training.", "你的手臂还因昨日练功酸痛。"),
            slot("terms", "وشروطه: بلا دم، لكن الخاسر يعتذر علنًا.", "Their terms: no blood, but the loser apologises in public.", "条件：不见血，败者当众道歉。")
        ),
        choices = listOf(
            choice(
                t("اقبل التحدي الآن", "Accept the challenge now", "立刻应战"),
                chance = 0.6,
                success = cons(t("سقط قفازه وبقي اسمك أعلى.", "Their glove fell; your name rose.", "他的手套落地，你的名声更高。"),
                    reputation = 4, qi = 2, health = -3),
                failure = cons(t("اعتذرتَ أمام الحشد كما اشترط.", "You apologised before the crowd, as agreed.", "你按约当众道歉。"),
                    reputation = -3, health = -5)
            ),
            choice(
                t("أجّل الموعد وادرس أسلوبه", "Postpone and study their style", "延期并研究其招式"),
                success = cons(t("كسبتَ وقتًا، وخسرتَ شيئًا من الهيبة.", "You gained time and lost a little aura.", "赢得时间，稍损威望。"),
                    smarts = 2, reputation = -1, cultivationProgress = 2)
            ),
            choice(
                t("حوّلها إلى تدريب مشترك", "Turn it into shared training", "化作共同切磋练习"),
                chance = 0.7,
                success = cons(t("خرجتما باحترام متبادل وتقنية جديدة.", "You both left with respect and a new insight.", "双方互敬而退，各有领悟。"),
                    charisma = 2, cultivationProgress = 3, relationshipDelta = 6),
                failure = cons(t("سخر منك ووصفك بالجبن أمام الناس.", "They mocked you as a coward before everyone.", "他当众讥你怯懦。"),
                    reputation = -3)
            )
        )
    )

    private fun masterTest() = AiEventTemplate(
        id = "master_test", category = "CULTIVATION", tone = AiBeatTone.OPPORTUNITY,
        minAge = 12, maxAge = 300,
        deedKinds = setOf(DeedKind.TEACHING, DeedKind.SECT_SERVICE, DeedKind.OATH_KEPT),
        title = t("اختبار الأستاذ", "The Master's Test", "师父的考验"),
        body = t(
            "استدعاك {actor} {place} في ساعة لا يزور فيها أحد. {motive} {complication}",
            "{actor} summoned you {place} at an hour when nobody visits. {motive} {complication}",
            "{actor}在无人来访的时辰召你{place}。{motive}{complication}"
        ),
        actors = listOf(
            slot("your_master", "أستاذك الذي علّمك أول ضربة", "The master who taught your first strike", "教你第一招的师父"),
            slot("wandering_elder", "الشيخ الجوّال الغامض", "The mysterious wandering elder", "隐秘的云游长老"),
            slot("retired_sword", "السياف المتقاعد الصامت", "The silent retired swordsman", "沉默的退隐剑客"),
            slot("herb_sage", "حكيم الأعشاب العجوز", "The old herb sage", "年迈的药草智者")
        ),
        motives = listOf(
            slot("readiness", "يريد أن يرى إن كنت جاهزًا لما هو أعمق.", "They want to see if you are ready for something deeper.", "要看你是否准备好更深的修行。"),
            slot("last_lesson", "يقول إن هذا آخر درس يستطيع أن يعطيه.", "This, they say, is the last lesson they can give.", "说这是他能教的最后一课。"),
            slot("doubt", "سمع عن اختياراتك الأخيرة ويريد الحقيقة منك.", "Word of your recent choices reached them; they want your truth.", "听闻你近来的抉择，要听你亲口说。"),
            slot("successor", "يبحث عمّن يحمل أسلوبه بعد رحيله.", "They seek someone to carry their style after them.", "在寻能承其衣钵之人。")
        ),
        places = places,
        complications = listOf(
            slot("no_weapon", "وطلب أن تترك سيفك عند الباب.", "You were asked to leave your sword at the door.", "要你把剑留在门外。"),
            slot("tea_cold", "وكوب الشاي أمامك يبرد ببطء.", "The tea before you is slowly going cold.", "面前的茶慢慢凉了。"),
            slot("question", "وسؤاله الأول ليس عن القوة، بل عن الخوف.", "Their first question is not about strength, but fear.", "第一问不问力量，只问恐惧。"),
            slot("witness_disciple", "وتلميذ صغير يختبئ ليسمع الدرس.", "A small disciple hides nearby to hear the lesson.", "小弟子躲着偷听。")
        ),
        choices = listOf(
            choice(
                t("أجب بصدق كامل مهما كلّف", "Answer with complete honesty, whatever it costs", "全然坦诚作答，不计代价"),
                success = cons(t("ابتسم الأستاذ: الصدق أول التقنيات.", "The master smiled: honesty is the first technique.", "师父微笑：诚实是第一招。"),
                    cultivationProgress = 4, karma = 2, reputation = -1)
            ),
            choice(
                t("اعرض مهارتك بأقصى قوة", "Display your skill at full strength", "全力展示功夫"),
                chance = 0.55,
                success = cons(t("أومأ ببطء: القوة موجودة، والقلب يقترب.", "A slow nod: the strength is there; the heart is catching up.", "缓缓点头：力量已至，心性渐近。"),
                    qi = 3, reputation = 2, health = -2),
                failure = cons(t("أوقفك بإصبعين: ما زلت تستعرض.", "Two fingers stopped you: you still perform.", "两指止住你：你仍在炫技。"),
                    health = -4, reputation = -2)
            ),
            choice(
                t("اطلب مهلة لتفكّر", "Ask for time to reflect", "请求时间思考"),
                success = cons(t("أعطاك المهلة، وسؤالًا يرافقك في النوم.", "Time was granted, and a question that follows you into sleep.", "给了你时间，也留下一个入梦的问题。"),
                    smarts = 3, cultivationProgress = 1)
            )
        )
    )

    private fun familyPressure() = AiEventTemplate(
        id = "family_pressure", category = "SOCIAL", tone = AiBeatTone.CONFLICT,
        minAge = 16, maxAge = 300,
        deedKinds = setOf(DeedKind.OATH_BROKEN, DeedKind.GENEROSITY, DeedKind.NEUTRAL),
        title = t("ضغط العائلة", "Family Pressure", "家族压力"),
        body = t(
            "جاء {actor} {place} يحمل أخبار البيت وطلبًا لا يُرفض بسهولة. {motive} {complication}",
            "{actor} came {place} carrying news from home and a request hard to refuse. {motive} {complication}",
            "{actor}带着家书与难以拒绝的请求{place}而来。{motive}{complication}"
        ),
        actors = listOf(
            slot("elder_brother", "أخوك الأكبر المتعب", "Your weary elder brother", "疲惫的兄长"),
            slot("aunt", "عمتك التي لا تُردّ كلمتها", "Your aunt, whose word is never refused", "说话无人敢驳的姑母"),
            slot("cousin", "ابن عمك المديون دائمًا", "Your ever-indebted cousin", "总欠债的堂兄"),
            slot("mother_messenger", "رسول والدتك الأمين", "Your mother's trusted messenger", "母亲信赖的信使")
        ),
        motives = listOf(
            slot("house_debt", "بيت العائلة مثقل بدين يقترب موعده.", "The family house is weighed down by a debt coming due.", "家中债务将至。"),
            slot("marriage_plan", "العائلة رتّبت زواجًا يربطها بحليف قوي.", "The family arranged a marriage to bind a strong ally.", "家族安排了联姻以结强援。"),
            slot("return_home", "يريدونك أن تعود وتتولى شؤون البيت.", "They want you home to run the household.", "要你回家主持家事。"),
            slot("sibling_trouble", "أخوك الصغير ورّط نفسه مع رجال خطرين.", "Your younger sibling tangled with dangerous men.", "弟弟惹上了危险人物。")
        ),
        places = places,
        complications = listOf(
            slot("tears", "وعيناه تدمعان قبل أن يكمل كلامه.", "Their eyes fill before the words are done.", "话未说完，眼已湿润。"),
            slot("neighbours", "والجيران يعرفون بالأمر قبل وصوله إليك.", "The neighbours knew before the news reached you.", "邻里比你先知道。"),
            slot("deadline", "والمهلة تنتهي مع نهاية الشهر.", "The deadline ends with the month.", "期限到月底。"),
            slot("old_promise", "ويذكّرك بوعد قطعته وأنت صغير.", "They remind you of a promise made when you were small.", "提醒你幼时许下的承诺。")
        ),
        choices = listOf(
            choice(
                t("ساعد بمالك ووقتك", "Help with your silver and your time", "以银两与时间相助"),
                success = cons(t("تنفّس البيت من جديد، وخفت محفظتك.", "The house breathed again; your purse grew lighter.", "家中松了口气，你的钱袋轻了。"),
                    wealth = -200, karma = 3, relationshipDelta = 8)
            ),
            choice(
                t("ساعد بنفوذك لا بمالك", "Help with influence, not silver", "以人脉而非银两相助"),
                chance = 0.6,
                success = cons(t("كلمة منك فتحت بابًا كان مغلقًا.", "A word from you opened a closed door.", "你一句话打开了紧闭的门。"),
                    reputation = 2, charisma = 2, relationshipDelta = 5),
                failure = cons(t("وعدتَ بما لا تملك، وازداد الأمر سوءًا.", "You promised what you do not hold; matters worsened.", "你许了力所不及之事，局面更糟。"),
                    reputation = -3, relationshipDelta = -5)
            ),
            choice(
                t("ارفض واختر طريقك", "Refuse and choose your own road", "拒绝，走自己的路"),
                success = cons(t("بقيتَ حرًّا، وبردت مائدة العائلة.", "You stayed free, and the family table grew cold.", "你保持自由，家宴却冷了。"),
                    karma = -2, relationshipDelta = -8, cultivationProgress = 2)
            )
        )
    )

    private fun merchantBoycott() = AiEventTemplate(
        id = "merchant_boycott", category = "WEALTH", tone = AiBeatTone.CONFLICT,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.THEFT, DeedKind.HUMILIATION, DeedKind.CRIME, DeedKind.BETRAYAL),
        title = t("مقاطعة التجار", "The Merchants' Boycott", "商人抵制"),
        body = t(
            "أغلق {actor} بابه في وجهك {place}، وتبعه السوق كله. {motive} {complication}",
            "{actor} shut their door in your face {place}, and the whole market followed. {motive} {complication}",
            "{actor}{place}对你关门，整个市集随之。{motive}{complication}"
        ),
        actors = listOf(
            slot("guild_master", "شيخ نقابة التجار", "The merchants' guild master", "商会会长"),
            slot("silk_seller", "بائع الحرير الأشهر", "The most famous silk seller", "最有名的丝绸商"),
            slot("innkeeper", "صاحب أكبر نزل في المدينة", "The keeper of the city's largest inn", "城中最大客栈的掌柜"),
            slot("money_changer", "الصرّاف الذي يمسك ديون الجميع", "The money-changer who holds everyone's debts", "握着众人债务的钱庄掌柜")
        ),
        motives = listOf(
            slot("unpaid", "يقولون إن حسابك القديم لم يُغلق أبدًا.", "Your old account, they say, was never settled.", "说你的旧账从未结清。"),
            slot("insult", "إهانة قديمة في السوق لم تُنسَ.", "An old insult in the market was never forgotten.", "市集中的旧辱未被遗忘。"),
            slot("rival_paid", "تاجر منافس دفع لهم ليضيّقوا عليك.", "A rival merchant paid them to squeeze you.", "对手商人付钱让他们为难你。"),
            slot("broken_goods", "بضاعة تالفة وصلتهم واتهموك بها.", "Spoiled goods reached them, and they blame you.", "货物损坏，他们怪罪于你。")
        ),
        places = places,
        complications = listOf(
            slot("prices", "والأسعار لمن يبيعك تضاعفت ثلاث مرات.", "Prices for anyone selling to you have tripled.", "卖给你的人价格翻了三倍。"),
            slot("sign", "ولافتة صغيرة على الباب تحمل اسمك.", "A small sign on the door bears your name.", "门上小牌写着你的名字。"),
            slot("sympathiser", "وتاجر صغير يهمس أنه مستعد للبيع سرًّا.", "A small trader whispers he will sell in secret.", "小商人低声说愿秘密卖货。"),
            slot("guild_meeting", "ومجلس النقابة يجتمع الليلة لقرار نهائي.", "The guild council meets tonight for a final decision.", "商会今晚开会定夺。")
        ),
        choices = listOf(
            choice(
                t("سوِّ الحساب واعتذر علنًا", "Settle the account and apologise in public", "结清账目，当众道歉"),
                minWealth = 180,
                success = cons(t("فُتحت الأبواب، وبقي الدرس.", "Doors reopened; the lesson remained.", "门重新打开，教训留下。"),
                    wealth = -180, reputation = 1, karma = 1)
            ),
            choice(
                t("ابحث عن سوق آخر خارج المدينة", "Find another market outside the city", "去城外另寻市场"),
                success = cons(t("طريق أطول، وأسعار أرحم.", "A longer road, and kinder prices.", "路更远，价更公道。"),
                    wealth = -40, smarts = 2, health = -2)
            ),
            choice(
                t("هدّد النقابة باسمك وسيفك", "Threaten the guild with your name and sword", "以名声与剑威胁商会"),
                chance = 0.5,
                success = cons(t("فتحوا الأبواب خوفًا لا احترامًا.", "Doors opened from fear, not respect.", "门因恐惧而开，非因敬意。"),
                    reputation = -3, karma = -3, wealth = 60),
                failure = cons(t("استدعوا الحرس وصار اسمك في المحاضر.", "They called the guards; your name entered the records.", "他们叫来守卫，你的名字进了案卷。"),
                    reputation = -4, bountyDelta = 100)
            )
        )
    )

    private fun courtInquiry() = AiEventTemplate(
        id = "court_inquiry", category = "POLITICS", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300,
        deedKinds = setOf(DeedKind.MURDER, DeedKind.CRIME, DeedKind.THEFT, DeedKind.BETRAYAL),
        title = t("استدعاء للتحقيق", "Summoned for Inquiry", "传唤问询"),
        body = t(
            "سلّمك {actor} استدعاءً مختومًا {place}. {motive} {complication}",
            "{actor} handed you a sealed summons {place}. {motive} {complication}",
            "{actor}{place}递上密封传票。{motive}{complication}"
        ),
        actors = listOf(
            slot("magistrate_clerk", "كاتب القاضي الدقيق", "The magistrate's meticulous clerk", "县令的细致书吏"),
            slot("constable", "رئيس الحرس الصارم", "The stern head constable", "严厉的捕头"),
            slot("inspector", "المفتش القادم من العاصمة", "The inspector from the capital", "来自京城的巡查使"),
            slot("court_messenger", "رسول المحكمة الرسمي", "The court's formal messenger", "衙门的正式信使")
        ),
        motives = listOf(
            slot("name_in_case", "اسمك ورد في قضية لم تُغلق بعد.", "Your name appears in a case not yet closed.", "你的名字出现在一桩未结案件中。"),
            slot("witness_named", "شاهد ذكرك بالاسم أمام القاضي.", "A witness named you before the magistrate.", "证人在县令面前提到了你。"),
            slot("tax_record", "سجلّات الضرائب لا تطابق حكايتك.", "Tax records do not match your story.", "税务记录与你的说法不符。"),
            slot("missing_goods", "بضاعة مفقودة آخر من لمسها أنت.", "Missing goods were last touched by you.", "失踪货物最后经你之手。")
        ),
        places = places,
        complications = listOf(
            slot("tomorrow", "والجلسة غدًا عند الفجر.", "The hearing is tomorrow at dawn.", "审问在明日黎明。"),
            slot("bail", "ويمكنك دفع كفالة حتى تنتهي القضية.", "Bail may be posted until the case ends.", "可交保释金直至结案。"),
            slot("friendly_clerk", "والكاتب يهمس أن القاضي عادل لكنه صارم.", "The clerk whispers the magistrate is fair but strict.", "书吏低声说县令公正而严厉。"),
            slot("crowd_known", "والخبر وصل السوق قبلك.", "The news reached the market before you did.", "消息比你先到市集。")
        ),
        choices = listOf(
            choice(
                t("احضر وقل الحقيقة كاملة", "Attend and tell the whole truth", "到场并全盘坦白"),
                chance = 0.65,
                success = cons(t("أُغلق الملف وبقي اسمك نظيفًا.", "The file closed and your name stayed clean.", "案卷关闭，名声清白。"),
                    reputation = 3, karma = 2),
                failure = cons(t("غرامة ثقيلة وتحذير أخير.", "A heavy fine and a final warning.", "重罚与最后警告。"),
                    wealth = -220, reputation = -2)
            ),
            choice(
                t("ادفع الكفالة ووكّل من يدافع", "Post bail and hire a defender", "交保释金并请人辩护"),
                minWealth = 200,
                success = cons(t("خرجتَ، وبقيت القضية معلّقة فوق رأسك.", "You walked free, the case still hanging overhead.", "你自由了，案件仍悬在头顶。"),
                    wealth = -200, smarts = 1)
            ),
            choice(
                t("غادر المدينة قبل الفجر", "Leave the city before dawn", "黎明前离开城市"),
                success = cons(t("نجوتَ الليلة، وصار اسمك مطلوبًا.", "You escaped the night; your name is now wanted.", "你逃过今夜，名字上了通缉。"),
                    bountyDelta = 150, reputation = -3, health = -2)
            )
        )
    )

    private fun legendSpreads() = AiEventTemplate(
        id = "legend_spreads", category = "SOCIAL", tone = AiBeatTone.OPPORTUNITY,
        minAge = 16, maxAge = 300,
        deedKinds = setOf(DeedKind.RESCUE, DeedKind.DUEL_WIN, DeedKind.GENEROSITY, DeedKind.MERCY),
        title = t("حكايتك تنتشر", "Your Legend Spreads", "你的传说流传"),
        body = t(
            "سمعتَ {actor} يروي حكايتك {place}، أكبر مما حدث فعلًا. {motive} {complication}",
            "You heard {actor} telling your tale {place}, larger than it ever was. {motive} {complication}",
            "你听见{actor}{place}讲述你的故事，比真实更夸张。{motive}{complication}"
        ),
        actors = listOf(
            slot("storyteller", "الحكواتي المشهور", "The famous storyteller", "有名的说书人"),
            slot("singer", "المغنية الجوّالة", "The wandering singer", "云游的歌女"),
            slot("children", "أطفال الحيّ يقلّدون ضربتك", "Neighbourhood children mimicking your strike", "模仿你招式的街坊孩童"),
            slot("old_soldier", "الجندي العجوز الذي رآك يومها", "The old soldier who saw you that day", "那日见过你的老兵")
        ),
        motives = listOf(
            slot("hero_needed", "الناس يحتاجون بطلًا هذا الموسم.", "People need a hero this season.", "这个季节人们需要英雄。"),
            slot("song_sells", "الأغنية عنك تبيع أكثر من غيرها.", "The song about you outsells the rest.", "关于你的歌最畅销。"),
            slot("deed_grew", "فعلك القديم كبر في كل رواية.", "Your old deed grew with every telling.", "你的旧事在讲述中越来越大。"),
            slot("rival_envy", "خصومك يضيفون للرواية ما يحرجك.", "Rivals add details meant to embarrass you.", "对手添油加醋让你难堪。")
        ),
        places = places,
        complications = listOf(
            slot("recognised", "وأحدهم تعرّف عليك فصمت المكان.", "Someone recognised you and the room went quiet.", "有人认出你，满座寂静。"),
            slot("exaggerated", "وفي الرواية هزمتَ عشرة بسيف واحد.", "In the tale you defeated ten with one sword.", "故事里你一剑败十人。"),
            slot("children_ask", "والأطفال يطلبون أن تعلّمهم الضربة.", "The children beg you to teach the strike.", "孩童求你教那一招。"),
            slot("challenger_listens", "ومتحدٍّ جديد يستمع ويبتسم في الخلف.", "A new challenger listens and smiles at the back.", "新的挑战者在后面微笑聆听。")
        ),
        choices = listOf(
            choice(
                t("صحّح الحكاية بتواضع", "Correct the tale with humility", "谦逊地纠正故事"),
                success = cons(t("صغرت الحكاية وكبر احترام الناس.", "The tale shrank; respect grew.", "故事变小，敬意变大。"),
                    reputation = 3, karma = 2, charisma = 1)
            ),
            choice(
                t("دع الأسطورة تكبر واستفد منها", "Let the legend grow and use it", "任传说生长并加以利用"),
                success = cons(t("فتحت الأسطورة أبوابًا لم يفتحها سيفك.", "The legend opened doors your sword never did.", "传说打开了剑打不开的门。"),
                    reputation = 4, wealth = 80, karma = -2)
            ),
            choice(
                t("علّم الأطفال الضربة الحقيقية", "Teach the children the real strike", "教孩童真正的招式"),
                success = cons(t("صار للحكاية تلاميذ، ولك بيت في الحيّ.", "The tale gained students, and you a home in the street.", "故事有了学生，你在街坊有了家。"),
                    karma = 3, charisma = 2, health = -1)
            )
        )
    )

    private fun allianceWedding() = AiEventTemplate(
        id = "alliance_wedding", category = "SOCIAL", tone = AiBeatTone.RELIEF,
        minAge = 18, maxAge = 300,
        deedKinds = setOf(DeedKind.SECT_SERVICE, DeedKind.OATH_KEPT, DeedKind.RESCUE),
        title = t("زواج تحالف", "An Alliance Wedding", "联姻之议"),
        body = t(
            "جاء {actor} {place} بعرض زواج يربط عائلتين أو طائفتين. {motive} {complication}",
            "{actor} came {place} with a marriage proposal binding two houses. {motive} {complication}",
            "{actor}携联姻之议{place}而来。{motive}{complication}"
        ),
        actors = listOf(
            slot("matchmaker", "الخاطبة الأشهر في المدينة", "The city's most famous matchmaker", "城中最有名的媒人"),
            slot("clan_elder", "شيخ العشيرة الوقور", "The dignified clan elder", "德高望重的族长"),
            slot("sect_envoy", "مبعوث الطائفة الحليفة", "The allied sect's envoy", "盟派使者"),
            slot("merchant_house", "ربّ بيت التجارة الكبير", "The head of the great merchant house", "大商号的家主")
        ),
        motives = listOf(
            slot("peace", "الزواج ينهي خصومة قديمة بين الطرفين.", "The marriage ends an old feud between the sides.", "联姻可终结双方旧怨。"),
            slot("trade", "طريق تجارة جديد يفتح بهذا الرباط.", "A new trade road opens through this bond.", "此姻可开新商路。"),
            slot("heir", "بيتهم يحتاج وريثًا باسمٍ محترم.", "Their house needs an heir with a respected name.", "他们家需要名声好的继承人。"),
            slot("war_shield", "التحالف يحمي الطرفين من حرب قادمة.", "The alliance shields both sides from coming war.", "联盟可护双方免于战祸。")
        ),
        places = places,
        complications = listOf(
            slot("dowry", "والمهر المعروض أكبر من المعتاد.", "The dowry offered is larger than custom.", "聘礼厚于常例。"),
            slot("met_once", "وقابلتَ الطرف الآخر مرة واحدة من قبل.", "You have met the other party once before.", "你与对方曾见过一面。"),
            slot("family_waits", "وعائلتك تنتظر جوابك قبل العيد.", "Your family awaits your answer before the festival.", "家人等你在节前答复。"),
            slot("rival_suitor", "وخاطب آخر منافس ينتظر رفضك.", "A rival suitor waits for your refusal.", "另一位求亲者等着你拒绝。")
        ),
        choices = listOf(
            choice(
                t("اقبل العرض وبارك التحالف", "Accept and bless the alliance", "接受并祝福联盟"),
                success = cons(t("صار لك بيتان، ومسؤوليتان.", "You gained two homes, and two responsibilities.", "有了两个家，也有了两份责任。"),
                    reputation = 3, wealth = 200, relationshipDelta = 8, karma = 1, charisma = -1)
            ),
            choice(
                t("اطلب لقاءً قبل القرار", "Ask to meet before deciding", "请求先见面再决定"),
                success = cons(t("اللقاء الأول قال أكثر من الخطابات.", "The first meeting said more than letters.", "初次见面胜过书信。"),
                    charisma = 3, smarts = 1, relationshipDelta = 4, wealth = -30)
            ),
            choice(
                t("ارفض بأدب واهدِ هدية", "Decline politely with a gift", "婉拒并赠礼"),
                success = cons(t("بقي الباب مواربًا رغم الرفض.", "The door stayed ajar despite the refusal.", "虽拒绝，门仍留一线。"),
                    wealth = -80, reputation = 1, karma = 1)
            )
        )
    )

    private fun warLevy() = AiEventTemplate(
        id = "war_levy", category = "POLITICS", tone = AiBeatTone.CRISIS,
        minAge = 16, maxAge = 300, requiresSect = true,
        deedKinds = setOf(DeedKind.SECT_SERVICE, DeedKind.DUEL_WIN, DeedKind.SECT_DEFIANCE),
        title = t("ضريبة الحرب", "The War Levy", "战争征派"),
        body = t(
            "أعلن {actor} {place} أن {sect} تستدعي أبناءها ومالها للحرب. {motive} {complication}",
            "{actor} announced {place} that {sect} calls its people and silver to war. {motive} {complication}",
            "{actor}{place}宣布{sect}征召弟子与银两备战。{motive}{complication}"
        ),
        actors = listOf(
            slot("war_elder", "شيخ الحرب في الطائفة", "The sect's war elder", "门派的战事长老"),
            slot("banner_bearer", "حامل راية الطائفة", "The sect's banner bearer", "门派的掌旗人"),
            slot("quartermaster", "مسؤول الإمداد المتعب", "The weary quartermaster", "疲惫的后勤执事"),
            slot("sect_leader_envoy", "مبعوث زعيم الطائفة", "The sect leader's envoy", "掌门使者")
        ),
        motives = listOf(
            slot("border_raid", "غارة على الحدود أشعلت الفتيل.", "A border raid lit the fuse.", "边境袭击点燃了导火索。"),
            slot("mine_dispute", "نزاع على منجم أحجار روحية انفجر.", "A dispute over a spirit-stone mine exploded.", "灵石矿之争爆发。"),
            slot("ally_call", "حليف قديم طلب النجدة بموجب عهد.", "An old ally called for aid under oath.", "旧盟友依约求援。"),
            slot("revenge_campaign", "حملة ثأر تُجهَّز منذ سنوات.", "A revenge campaign years in the making is ready.", "筹备多年的复仇之战已就绪。")
        ),
        places = places,
        complications = listOf(
            slot("list_names", "واسمك في أول قائمة المستدعَين.", "Your name stands first on the levy list.", "你的名字在征召名单之首。"),
            slot("silver_or_sword", "ويمكنك أن تدفع مالًا بدل أن تحمل سيفًا.", "Silver may be paid instead of carrying a sword.", "可以出银代替持剑。"),
            slot("young_disciples", "وتلاميذ صغار سيذهبون إن لم تذهب أنت.", "Young disciples will go if you do not.", "你不去，年幼弟子便要去。"),
            slot("short_war", "ويُقال إن الحرب قصيرة، ولا أحد يصدّق.", "The war is said to be short; nobody believes it.", "据说战争短暂，无人相信。")
        ),
        choices = listOf(
            choice(
                t("احمل سيفك واذهب معهم", "Carry your sword and go with them", "持剑同行"),
                chance = 0.6,
                success = cons(t("عدتَ باسمٍ أثقل وندبة جديدة.", "You returned with a heavier name and a new scar.", "你带着更重的名声与新疤归来。"),
                    reputation = 4, qi = 2, health = -5),
                failure = cons(t("عدتَ محمولًا، والحرب لم تنتهِ.", "You were carried back, and the war is not over.", "你被抬回，战争未了。"),
                    health = -10, reputation = 1)
            ),
            choice(
                t("ادفع ضريبة الحرب مالًا", "Pay the war levy in silver", "以银两缴纳征派"),
                minWealth = 250,
                success = cons(t("بقيتَ، وذهب مالك إلى الجبهة.", "You stayed; your silver went to the front.", "你留下，银两去了前线。"),
                    wealth = -250, reputation = -1)
            ),
            choice(
                t("تولَّ تدريب الصغار بدل الذهاب", "Train the young instead of going", "留下训练年幼弟子"),
                success = cons(t("صار الصغار جاهزين، وبقي ضميرك مستيقظًا.", "The young grew ready; your conscience stayed awake.", "弟子渐成，你的良心未眠。"),
                    karma = 2, charisma = 2, reputation = -1, cultivationProgress = 2)
            )
        )
    )

    private fun oldOath() = AiEventTemplate(
        id = "old_oath", category = "SOCIAL", tone = AiBeatTone.RELIEF,
        minAge = 14, maxAge = 300,
        deedKinds = setOf(DeedKind.OATH_KEPT, DeedKind.OATH_BROKEN, DeedKind.MERCY),
        title = t("عهد قديم يعود", "An Old Oath Returns", "旧誓重现"),
        body = t(
            "ذكّرك {actor} {place} بعهدٍ قطعتماه في زمن آخر. {motive} {complication}",
            "{actor} reminded you {place} of an oath sworn in another time. {motive} {complication}",
            "{actor}{place}提醒你昔日之誓。{motive}{complication}"
        ),
        actors = listOf(
            slot("sworn_brother", "أخوك بالعهد القديم", "Your sworn brother of old", "昔日的结义兄弟"),
            slot("childhood_friend", "صديق الطفولة الذي ابتعد", "The childhood friend who drifted away", "疏远的童年好友"),
            slot("old_companion", "رفيق السفر الأول", "Your first travelling companion", "最初的旅伴"),
            slot("oath_witness", "الشاهد الوحيد على العهد", "The oath's only witness", "誓言的唯一见证人")
        ),
        motives = listOf(
            slot("time_came", "يقول إن وقت الوفاء قد جاء أخيرًا.", "The time to honour it, they say, has finally come.", "说践誓之时终于到了。"),
            slot("dying_wish", "أمنية أخيرة لشخصٍ يرحل قريبًا.", "It is the last wish of someone departing soon.", "是将去之人的最后心愿。"),
            slot("children", "يريد أن يرث الأبناء ما وعد به الآباء.", "They want the children to inherit what was promised.", "要让子辈承继父辈之诺。"),
            slot("release", "جاء ليحرّرك من العهد، أو ليجدّده.", "They came to release you from the oath, or renew it.", "来解除或重订誓言。")
        ),
        places = places,
        complications = listOf(
            slot("token_half", "ويحمل نصف العلامة التي اقتسمتماها.", "They carry half of the token you once split.", "带着当年分开的信物一半。"),
            slot("changed", "وكلاكما تغيّر أكثر مما توقّع.", "Both of you have changed more than expected.", "两人都比预想中改变更多。"),
            slot("others_wait", "وآخرون ينتظرون ما ستقرّره.", "Others wait on what you decide.", "还有人在等你的决定。"),
            slot("wine", "وزجاجة خمر قديمة على الطاولة بينكما.", "A bottle of old wine sits on the table between you.", "桌上放着一瓶陈酒。")
        ),
        choices = listOf(
            choice(
                t("فِ بالعهد كما وعدت", "Honour the oath as promised", "如约践誓"),
                success = cons(t("كلمة قديمة بقيت حيّة لأنك حملتها.", "An old word stayed alive because you carried it.", "旧诺因你而存。"),
                    karma = 4, reputation = 2, wealth = -60, relationshipDelta = 8)
            ),
            choice(
                t("جدّد العهد بشروط تناسب اليوم", "Renew the oath on terms fit for today", "以合乎今日的条件重订誓言"),
                success = cons(t("عهد جديد بقلبٍ قديم.", "A new oath with an old heart.", "新誓，旧心。"),
                    charisma = 3, smarts = 1, relationshipDelta = 6)
            ),
            choice(
                t("اعتذر واطلب التحرّر منه", "Apologise and ask to be released", "道歉并请求解除"),
                chance = 0.65,
                success = cons(t("حرّرك بابتسامة حزينة.", "They released you with a sad smile.", "他带着苦笑放你自由。"),
                    karma = -1, relationshipDelta = -3),
                failure = cons(t("انكسر شيء لا يُصلَح بينكما.", "Something between you broke beyond repair.", "你们之间有什么碎了，再难修复。"),
                    reputation = -3, relationshipDelta = -8, karma = -2)
            )
        )
    )
}
