package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val backgroundArcs5To8: List<StoryArcDefinition> by lazy {
    listOf(
        // 5A: MERCHANT_CARAVAN (14 nodes)
        buildArc(
            arcId = "MERCHANT_CARAVAN",
            backgroundId = "MERCHANT_FAMILY",
            titleAr = "القافلة والدفتر السري",
            titleEn = "Caravan & Secret Ledger",
            hintAr = "تساعد عائلتك التجارية في مراجعة دفاتر القافلة.",
            hintEn = "Assist your Merchant Family with incoming caravan ledgers.",
            specs = listOf(
                NodeSpec(1, "دفتر الحسابات", "The Ledger Discrepancy",
                    "أثناء مراجعة دفاتر المتجر العائلي، تلاحظ فرقاً غريباً في أوزان الشحنات الواردة من الميناء الغربي.",
                    "Auditing the family shop ledgers, you spot an unexplained weight discrepancy on western cargo.",
                    present = listOf("الأب التاجر"),
                    choices = listOf(
                        ch("mc1_a", "مقارنة السجلات القديمة بصمت", "Cross-check past ledgers quietly",
                            "تكتشف أن الفرق تكرر ثلاث مرات هذا الموسم.", "You notice the discrepancy repeated three times this season.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("MC_CHECKED_LEDGER"), personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("mc1_b", "سؤال والدك فوراً عن الفارق", "Ask your father immediately",
                            "يطلب منك مراقبة القافلة القادمة بعناية.", "He asks you to watch the next incoming caravan closely.",
                             fx = StoryEffects(charismaDelta = 2))
                    )
                ),
                NodeSpec(2, "القافلة القادمة", "The Arriving Caravan",
                    "تصل قافلة محملة بصناديق الحرير والأعشاب من مدينة بعيدة، ويبدو حراسها متوترين أكثر من المعتاد.",
                    "A distant caravan arrives with silk and herb crates, its escorts oddly tense.",
                    present = listOf("قائد القافلة", "التاجر الصامت"),
                    choices = listOf(
                        ch("mc2_a", "استقبالهم بترحيب تجاري مع مراقبة الصناديق", "Greet them warmly while inspecting crate seals",
                            "تعدّ الصناديق وتلحظ صندوقاً مختوماً مرتين.", "You spot one crate bearing a double wax seal.",
                            fx = StoryEffects(merchantRepDelta = 3, smartsDelta = 2)),
                        ch("mc2_b", "تقديم ضيافة إضافية للسائقين لكسب كلامهم", "Offer drivers tea to loosen their tongues",
                            "تسمع همسة عن توقف مفاجئ في الجبال.", "You hear whispers of an unscheduled mountain stop.",
                             fx = StoryEffects(silverDelta = -5, addFlags = listOf("MC_HEARD_STOP")))
                    )
                ),
                NodeSpec(3, "التاجر الصامت", "The Silent Merchant",
                    "تلاحظ أن أحد التجار المرافقين يرفض الحديث عن صندوق خشبي ثقيل ويمنع العمال من الاقتراب منه.",
                    "One accompanying merchant refuses all questions about a heavy wooden chest and keeps laborers away.",
                    present = listOf("التاجر الصامت"),
                    choices = listOf(
                        ch("mc3_a", "تدوين رقم الصندوق ومراقبة حراسه", "Log the chest mark and watch its guards",
                            "تضع علامة ذهنية دون إثارة ريبته.", "You take mental notes without alerting him.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("SUSPICIOUS" to 1))),
                        ch("mc3_b", "سؤاله بابتسامة مهنية عن رسوم التخزين", "Ask professionally about its storage fee",
                            "يدفع ضعف الرسم النقدي ليسكت عن التفتيش!", "He pays double the fee just to avoid inspection!",
                             fx = StoryEffects(silverDelta = 15, addFlags = listOf("MC_BRIBED_STORAGE")))
                    )
                ),
                NodeSpec(4, "البضاعة الناقصة", "Missing Cargo",
                    "في الصباح يظهر نقص في صناديق الشاي المجاور، ويُتَّهم عامل شاب فقير بالسرقة فوراً.",
                    "By morning tea crates come up short, and a poor young porter is immediately accused.",
                    present = listOf("العامل المتهم", "مشرف المخزن"),
                    choices = listOf(
                        ch("mc4_a", "طلب مهلة قصيرة للتحقق قبل طرد العامل", "Call a pause to verify before firing him",
                            "يتنفس العامل الصعداء وتفحص الأقفال.", "The porter breathes easier while you examine the locks.",
                             fx = StoryEffects(localRepDelta = 4, karmaDelta = 4, addAllyName = "عامل المخزن", personalityShift = mapOf("MERCIFUL" to 1))),
                        ch("mc4_b", "الموافقة على عقابه لتهدئة التاجر الضيف", "Side with swift punishment to appease the guest",
                            "ترضي التاجر لكن العمال ينفرون منك.", "The guest smiles while laborers grow resentful.",
                            fx = StoryEffects(merchantRepDelta = 2, localRepDelta = -5))
                    )
                ),
                NodeSpec(5, "أثر الختم", "Trace of an Unknown Seal",
                    "تعثر قرب الصندوق الثقيل على قطعة شمع مكسورة تحمل ختماً غير تجاري يخص جماعة مسلحة.",
                    "Near the heavy chest you find broken wax bearing a non-merchant seal of an armed faction.",
                    
                    choices = listOf(
                        ch("mc5_a", "الاحتفاظ بالختم الشمعي ومطابقته مع رموز جيانغهو", "Keep the wax fragment to identify the faction",
                            "تدرك أن الأمر يتجاوز التجارة العادية.", "You realize this goes beyond ordinary commerce.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("MC_FOUND_WAX"), addNoteAr = "ختم غير تجاري على شحنة القافلة.", addNoteEn = "Non-merchant seal found on caravan chest."))
                    )
                ),
                NodeSpec(6, "الشاهد المتردد", "The Hesitant Witness",
                    "يعترف لك عامل التوصيل همساً بأنه رأى شخصاً غريباً يستبدل الأوراق ليلاً، لكنه يخشى خسارة رزقه.",
                    "A delivery hand whispers he saw a stranger swapping manifests at night, fearing retaliation.",
                    present = listOf("الشاهد المتردد"),
                    choices = listOf(
                        ch("mc6_a", "ضمان حمايته وأمان عمله مقابل الشهادة", "Guarantee his job and safety for his testimony",
                            "يكشف لك اسم التاجر المتورط.", "He names the merchant behind the swap.",
                             fx = StoryEffects(silverDelta = -10, smartsDelta = 3, addFlags = listOf("MC_WITNESS_TESTIFIED")))
                    )
                ),
                NodeSpec(7, "عرض الشراء", "Highball Offer",
                    "يعرض تاجر منافس سراً شراء الصندوق الغامض بسعر مرتفع جداً من دون أسئلة.",
                    "A rival merchant secretly offers a steep price for the mysterious chest, no questions asked.",
                    present = listOf("التاجر المنافس"),
                    choices = listOf(
                        ch("mc7_a", "رفض العرض المشبوه والتعمق في سر الصندوق", "Refuse the shady offer to uncover what's inside",
                            "تصر على حماية سمعة عائلتك أولاً.", "You put family integrity first.",
                            fx = StoryEffects(merchantRepDelta = 4, personalityShift = mapOf("LOYAL" to 1))),
                        ch("mc7_b", "المماطلة في الجواب لرفع السعر ومعرفة دافعه", "Stall to probe why he wants it so badly",
                            "يفلت لسانه بذكر «مخطوط منسي».", "He slips and mentions a 'forgotten scroll.'",
                             fx = StoryEffects(smartsDelta = 4, addFlags = listOf("MC_KNOWS_SCROLL")))
                    )
                ),
                NodeSpec(8, "محتوى الصندوق", "Inside the Chest",
                    "عند فتح الصندوق بحضور والدك، تجدان بداخله مخطوطاً عتيقاً مختوماً وأحجاراً روحية خام بدل البضاعة.",
                    "Opening the chest with your father reveals a sealed antique manual and rough spirit stones instead of silk.",
                    choices = listOf(
                        ch("mc8_a", "تأمين المخطوط وتسجيل قيمته بهدوء", "Secure the sealed antique manual safely",
                            "تكتشف بوابة بين التجارة وعالم الزراعة.", "You uncover a bridge between trade and cultivation.",
                            fx = StoryEffects(spiritStonesDelta = 2, comprehensionDelta = 4, addNoteAr = "صندوق القافلة كان يخفي مخطوطاً قديماً وأحجاراً روحية.", addNoteEn = "Caravan chest held an antique scroll and spirit stones."))
                    )
                ),
                NodeSpec(9, "الخلاف التجاري", "Disputed Claim",
                    "يصل مبعوث مسلح يطالب بملكية الصندوق بحجة أن القافلة حملته خطأً.",
                    "Armed agents arrive demanding ownership of the chest, claiming a shipping mix-up.",
                    present = listOf("المبعوث المسلح"),
                    choices = listOf(
                        ch("mc9_a", "مطالبته بوثيقة رسمية وشهود من الميناء", "Demand official port deeds and seals",
                            "يتردد أمام صلابتك القانونية والتجارية.", "He falters before your calm legal footing.",
                             fx = StoryEffects(charismaDelta = 4, merchantRepDelta = 5, triggerCombatEncounterId = "enc_armed_claimant"))
                    )
                ),
                NodeSpec(10, "قرار البيع أو الحفظ", "Sell, Hide, or Return",
                    "الآن يجب الحسم: بيعه بعائد ضخم، أو إخفاؤه لدراسته، أو إعادته لأصحابه الحقيقيين مقابل حلف.",
                    "Decide now: sell high, hide it for study, or return it to its rightful clan for an alliance.",
                    choices = listOf(
                        ch("mc10_a", "البيع لتاجر موثوق وتكوين رأس مال كبير", "Sell cleanly for major trading capital",
                            "تمتلئ خزائنك بالفضة على حساب خسارة الأثر.", "Your coffers fill with silver while parting with the relic.",
                            fx = StoryEffects(silverDelta = 120, merchantRepDelta = 6, personalityShift = mapOf("OPPORTUNISTIC" to 1))),
                        ch("mc10_b", "الاحتفاظ به سراً لدراسة رموزه", "Keep it hidden to study its markings",
                            "تكسب استبصاراً ومورداً روحياً مع مخاطر الملاحقة.", "Gain insight and spirit stones alongside quiet peril.",
                            fx = StoryEffects(comprehensionDelta = 6, spiritStonesDelta = 3, hiddenRepDelta = 5, addEnemyName = "مطالبو الصندوق")),
                        ch("mc10_c", "إعادته لأصحابه الحقيقيين مقابل عهد حماية", "Return it to its true house for a protection pact",
                            "تكسب حليفاً قوياً في جيانغهو.", "You secure a strong Jianghu ally.",
                            fx = StoryEffects(jianghuRepDelta = 8, karmaDelta = 6, addAllyName = "بيت المخطوط العتيق"))
                    )
                ),
                NodeSpec(11, "رد التاجر", "Merchants' Verdict",
                    "تنتشر أصداء قرارك بين نقابات التجار وتغيّر معاملتهم لعائلتك.",
                    "Word of your handling ripples across merchant guilds, reshaping how traders deal with your family.",
                    choices = listOf(
                        ch("mc11_a", "تثبيت عقود جديدة في السوق", "Lock in new market contracts",
                            "تتعزز مكانة متجرك.", "Your shop's trade standing solidifies.",
                             fx = StoryEffects(merchantRepDelta = 5, silverDelta = 25))
                    )
                ),
                NodeSpec(12, "خسارة أو مكسب", "Balancing the Books",
                    "تظهر النتيجة المالية الفعلية في نهاية الموسم وترسخ سمعتك التجارية.",
                    "Season-end ledgers tally real profit and establish your commercial reputation.",
                    choices = listOf(
                        ch("mc12_a", "مكافأة العمال الصادقين وتجديد الدفتر", "Reward loyal hands and update the books",
                            "تنال لقباً تجارياً مرموقاً.", "You earn a respected merchant title.",
                            fx = StoryEffects(localRepDelta = 4, addTitleId = "title_ledger_eye", addTitleAr = "عين الدفاتر", addTitleEn = "Eye of the Ledger"))
                    )
                ),
                NodeSpec(13, "معرفة الطريق", "Knowing the Trade Roads",
                    "يفتح المسار لك اتصالاً دائماً بقافلة تسافر إلى جيانغهو ومناطق المزارعين.",
                    "The arc connects you to a long-haul caravan traveling deep into Jianghu and spirit valleys.",
                    choices = listOf(
                        ch("mc13_a", "الاستعداد للانضمام لرحلة القافلة القادمة", "Prepare to ride with the next outbound caravan",
                            "تجهز زادك وأدواتك للسفر.", "You ready gear and provisions for the road.",
                             fx = StoryEffects(silverDelta = 20, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 10))
                    )
                ),
                NodeSpec(14, "شريك أو خصم", "Partner or Rival",
                    "تنتهي القصة إما بشريك تجاري مخلص أو منافس متربص وسرٍ لا يزال مفتوحاً في جيانغهو.",
                    "The chapter closes with either a steadfast trade partner or watchful rival as Jianghu roads open.",
                    choices = listOf(
                        ch("mc14_a", "العبور مع القافلة إلى جيانغهو", "Ride out into Jianghu with the caravan",
                            "تُفتح لك مرحلة جيانغهو بموارد واتصالات قوية.", "Jianghu opens with capital and trade contacts.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, worldMemoryTag = "حل لغز القافلة والدفتر السري", addFlags = listOf("MERCHANT_CARAVAN_DONE")))
                    )
                )
            )
        ),

        // 5B: MERCHANT_DEBT (13 nodes)
        buildArc(
            arcId = "MERCHANT_DEBT",
            backgroundId = "MERCHANT_FAMILY",
            titleAr = "الديون وحرب السوق",
            titleEn = "Debts & Market War",
            hintAr = "يظهر دين قديم يهدد متجر العائلة التجارية.",
            hintEn = "An old hidden debt threatens your Merchant Family's shop.",
            specs = listOf(
                NodeSpec(1, "الدين القديم", "The Old Debt",
                    "تكتشف عائلتك صك دين أكبر بكثير مما ظننت، تراكمت فوائده منذ سنوات عجاف.",
                    "Your family uncovers an old bond far larger than expected, swollen by lean years' interest.",
                    present = listOf("الأب", "الدائن"),
                    choices = listOf(
                        ch("mdeb1_a", "فحص بنود الصك للبحث عن ثغرة", "Inspect the bond clauses for errors",
                            "تلاحظ بنداً غامضاً في تواريخ الفوائد.", "You spot questionable interest dates.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("MDEB_EXAMINED_BOND")))
                    )
                ),
                NodeSpec(2, "مهلة السداد", "The Deadline",
                    "يمنحكم الدائن مهلة قصيرة للسداد قبل مصادرة المخزن بأكمله.",
                    "The creditor grants a tight deadline before seizing the entire warehouse.",
                    choices = listOf(
                        ch("mdeb2_a", "ترتيب خطة سداد يومية صارمة", "Organize a strict repayment schedule",
                            "تستعد للسباق مع الزمن.", "You brace for a race against the clock.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(3, "عرض غير نزيه", "Predatory Offer",
                    "يعرض تاجر نافذ شراء المتجر بنصف قيمته «لإنقاذكم من الفضيحة».",
                    "An influential merchant offers to buy the shop at half value to 'spare your embarrassment.'",
                    present = listOf("التاجر المستغل"),
                    choices = listOf(
                        ch("mdeb3_a", "رفض البيع المذل والتمسك بالمتجر", "Refuse the predatory buyout",
                            "ترفع معنويات أهلك وتغضب التاجر.", "Family morale holds while the buyer frowns.",
                             fx = StoryEffects(charismaDelta = 3, merchantRepDelta = 3, addEnemyName = "التاجر المستغل")),
                        ch("mdeb3_b", "المناورة بطلب وقت للتفكير", "Stall him politely to buy time",
                            "تتفادى عداوته مؤقتاً.", "You delay his pressure temporarily.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(4, "منافس السوق", "Market Rival",
                    "تظهر عائلة تجارية شرسة تسعى لاحتكار تجارة الملح والأعشاب في الحي كله.",
                    "A ruthless trading house moves to corner salt and herb prices across the district.",
                    choices = listOf(
                        ch("mdeb4_a", "رصد خطوط توريدهم وأوقات شحنهم", "Map their supply lanes and shipping times",
                            "تبدأ بفهم لعبتهم في السوق.", "You begin decoding their market tactics.",
                             fx = StoryEffects(smartsDelta = 4))
                    )
                ),
                NodeSpec(5, "العمل الإضافي", "Extra Work",
                    "توزع وقتك بين المفاوضات والعمل الميداني لسد العجز المالي.",
                    "You split hours between ledger negotiations and field runs to close the deficit.",
                    choices = listOf(
                        ch("mdeb5_a", "إبرام صفقات سريعة بهامش ربح آمن", "Close quick low-margin supply runs",
                            "تجني فضة مستقرة تغطي جزءاً من الفوائد.", "Brings steady silver toward interest.",
                             fx = StoryEffects(silverDelta = 35, healthDelta = -3))
                    )
                ),
                NodeSpec(6, "المعلومة", "Price Manipulation",
                    "تكتشف أن العائلة المنافسة تخفي شحنات حقيقية لرفع سعر دواء شعبي مصطنعاً.",
                    "You uncover that the rival house is hoarding common medicine to spike prices artificially.",
                    
                    choices = listOf(
                        ch("mdeb6_a", "توثيق مواقع التخزين المخفية", "Document their hidden hoarding warehouse",
                            "دليل ثمين قد يقلب السوق عليهم.", "Valuable proof that could turn the market against them.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("MDEB_HOARD_PROOF"), addNoteAr = "دليل احتكار العائلة المنافسة للدواء.", addNoteEn = "Proof of rival medicine hoarding."))
                    )
                ),
                NodeSpec(7, "الحليف المحتمل", "Small Merchant Ally",
                    "يعرض تاجر صغير التحالف معكم لكسر الاحتكار مقابل حصة عادلة من الربح.",
                    "A small trader proposes pooling stock to break the monopoly in exchange for a fair profit share.",
                    present = listOf("التاجر الصغير يو"),
                    choices = listOf(
                        ch("mdeb7_a", "قبول التحالف بعقد واضح ومنصف", "Accept the alliance on fair written terms",
                            "تضاعف قدراتك وتكسب شريكاً صادقاً.", "Doubles your reach and gains a trustworthy partner.",
                             fx = StoryEffects(addAllyName = "التاجر يو", merchantRepDelta = 5, silverDelta = 20)),
                        ch("mdeb7_b", "التعاون في شحنة واحدة فقط لاختباره", "Cooperate on a single trial shipment first",
                            "تقلل المخاطرة وتتحقق من أمانته.", "Reduces risk while testing his reliability.",
                            fx = StoryEffects(silverDelta = 15, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(8, "قرار المخاطرة", "Calculated Gamble",
                    "تظهر شحنة أعشاب رخيصة عند الحدود: شراؤها يدر ربحاً كبيراً أو يستنزف احتياطك إن تأخرت.",
                    "A cheap border herb lot appears: buying it could save the shop or drain reserves if delayed.",
                    choices = listOf(
                        ch("mdeb8_a", "المخاطرة وشراء الشحنة بالكامل", "Take the risk and buy the border lot",
                            "تحتاج استثماراً الآن أملاً في عائد مضاعف.", "Invests silver now toward a larger return.",
                            fx = StoryEffects(silverDelta = -30, addFlags = listOf("MDEB_BOUGHT_LOT"), personalityShift = mapOf("AMBITIOUS" to 1))),
                        ch("mdeb8_b", "تجنب المخاطرة والالتزام بالتجارة الآمنة", "Skip the gamble and protect cash flow",
                            "تحفظ سيولتك دون قفزات.", "Preserves cash flow without leaps.",
                            fx = StoryEffects(silverDelta = 10, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(9, "نتيجة السوق", "Market Outcome",
                    "يرتفع الطلب فجأة؛ تظهر نتيجة قرارك المالي مباشرة في دفاتر العائلة.",
                    "Demand surges across the district; your earlier gamble or caution hits the books.",
                    choices = listOf(
                        ch("mdeb9_a", "تحصيل أرباح الشحنة النادرة", "Cash in on the border herb lot",
                            "تحصد ربحاً ممتازاً يسد نصف الدين!", "Reaps major profit clearing half the debt!",
                            reqFlag = "MDEB_BOUGHT_LOT", fx = StoryEffects(silverDelta = 95, merchantRepDelta = 5)),
                        ch("mdeb9_b", "جني أرباح متواضعة ومستقرة", "Collect modest, steady profits",
                            "تنجو من أي خسارة وتحافظ على استقرارك.", "Avoids loss and keeps steady footing.",
                            fx = StoryEffects(silverDelta = 30))
                    )
                ),
                NodeSpec(10, "تدخل العائلة المنافسة", "Rival Pressure",
                    "تستخدم العائلة المنافسة نفوذها لوقف عرباتكم عند بوابة السوق.",
                    "The rival house uses its influence to stall your carts at the market gate.",
                    choices = listOf(
                        ch("mdeb10_a", "دفع رسوم عبور إضافية أو تشتيت الشحنة", "Split carts and route through side gates",
                            "توصل البضاعة رغم المضايقات.", "Goods get through despite harassment.",
                             fx = StoryEffects(silverDelta = -10, smartsDelta = 3, triggerCombatEncounterId = "enc_guild_enforcer"))
                    )
                ),
                NodeSpec(11, "تسوية أو مواجهة", "Settlement or Exposure",
                    "أمام مجلس التجار: يمكنك فضح تلاعب المنافس، أو إبرام تسوية، أو تصفية المتجر بكرامة.",
                    "Before the guild hall: expose the rival's hoarding, strike a settlement, or relocate cleanly.",
                    choices = listOf(
                        ch("mdeb11_a", "فضح احتكار المنافس بالأدلة أمام المجلس", "Expose the rival's hoarding proof before the guild",
                            "يُغرَّم المنافس وتُرد كرامة عائلتك!", "Rival is fined and your house's honor is restored!",
                            reqFlag = "MDEB_HOARD_PROOF", 
                            fx = StoryEffects(merchantRepDelta = 12, localRepDelta = 8, silverDelta = 50, worldMemoryTag = "كسر احتكار السوق وحماية تجار الحي")),
                        ch("mdeb11_b", "توقيع تسوية متوازنة لسد بقية الدين", "Sign a balanced settlement to close remaining debt",
                            "تُغلق الأزمة بسلام وتعود التجارة للهدوء.", "Ends the dispute peacefully with shop intact.",
                            fx = StoryEffects(silverDelta = -20, merchantRepDelta = 4))
                    )
                ),
                NodeSpec(12, "حساب الخسائر", "Final Tally",
                    "تجلس مع عائلتك لحساب ما بقي من الفضة والاستقرار بعد انقشاع حرب السوق.",
                    "You sit with family to tally silver and stability after the market war clears.",
                    choices = listOf(
                        ch("mdeb12_a", "إقرار ميزانية جديدة وإهداء نفسك عدة سفر", "Approve the new ledger and fund your travel kit",
                            "تغدو مستعداً للانطلاق بظهر تجاري داعم.", "Ready to travel with steady merchant backing.",
                            fx = StoryEffects(silverDelta = 40, addTitleId = "title_market_tactician", addTitleAr = "داهية السوق", addTitleEn = "Market Tactician"))
                    )
                ),
                NodeSpec(13, "باب جيانغهو", "Gate to Jianghu",
                    "تستثمر خبرتك التجارية لتمويل طريق قتالي أو السفر مع قافلة كبرى نحو جيانغهو.",
                    "You leverage trade experience to fund martial training or travel with a major Jianghu convoy.",
                    choices = listOf(
                        ch("mdeb13_a", "الانطلاق إلى جيانغهو بتمويل تجاري", "Step into Jianghu backed by trade capital",
                            "تُفتح لك مرحلة جيانغهو وأسواقها.", "Jianghu opens with trade roads behind you.",
                            fx = StoryEffects(unlockJianghuTier = true, merchantRepDelta = 6, addFlags = listOf("MERCHANT_DEBT_DONE")))
                    )
                )
            )
        ),

        // 6A: FALLEN_RESTORE (16 nodes)
        buildArc(
            arcId = "FALLEN_RESTORE",
            backgroundId = "FALLEN_FAMILY",
            titleAr = "استعادة اسم العائلة",
            titleEn = "Restoring the Family Name",
            hintAr = "تبدأ في المقر العائلي المتداعي لابن العائلة الساقطة.",
            hintEn = "Begin inside the crumbling estate of a Fallen Noble Family.",
            specs = listOf(
                NodeSpec(1, "البيت المتداعي", "The Crumbling Estate",
                    "تعيش في قاعة عائلتك العريقة التي تآكلت جدرانها، ولا تزال لافتتها الخشبية تثير سخرية المارة.",
                    "You dwell in a once-proud estate whose weathered plaque draws both nostalgia and mockery.",
                    choices = listOf(
                        ch("fr1_a", "تنظيف القاعة والحفاظ على وقار الاسم", "Clean the ancestral hall with quiet dignity",
                            "يرى الجيران إصرارك رغم ضيق الحال.", "Neighbors see your quiet persistence.",
                             fx = StoryEffects(localRepDelta = 3, healthDelta = 2, personalityShift = mapOf("PATIENT" to 1))),
                        ch("fr1_b", "تفحص السجلات المبعثرة في المكتب", "Sort through scattered estate records",
                            "تعثر على دفتر أسماء قديم.", "You uncover an old roll of retainers.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "سجل الأسماء", "Registry of Old Names",
                    "تعثر على قائمة بأشخاص وعائلات كانوا تحت رعاية بيتكم قبل سقوطه وتفرقوا في البلدان.",
                    "You discover a registry of households once sheltered by your house before its fall.",
                    choices = listOf(
                        ch("fr2_a", "تحديد من لا يزال حياً وقريباً من الإقليم", "Mark those still living nearby",
                            "تضع خريطة لأملٍ واقعي في العون.", "You map realistic leads for support.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("FR_HAS_REGISTRY")))
                    )
                ),
                NodeSpec(3, "الدائن", "The Creditor's Envoy",
                    "يصل وكيل غليظ يطالب بسداد دين قديم متراكِم على الأرض أو تسليم بوابة القاعة.",
                    "A gruff agent demands payment on an ancient estate debt or forfeiture of the front courtyard.",
                    present = listOf("وكيل الديون"),
                    choices = listOf(
                        ch("fr3_a", "إبراز صك قديم يثبت جدولة الدين والتمسك بالمهلة", "Produce the old schedule and claim your grace period",
                            "توقف المصادرة الفورية بكفاءة.", "You halt immediate seizure cleanly.",
                             fx = StoryEffects(charismaDelta = 3, smartsDelta = 2)),
                        ch("fr3_b", "دفع عربون رمزي لإسكاته أشهراً", "Pay a small deposit to buy months of quiet",
                            "يغادر الوكيل متذمراً.", "The agent leaves grumbling.",
                            fx = StoryEffects(silverDelta = -15))
                    )
                ),
                NodeSpec(4, "القريب الرافض", "The Resigned Relative",
                    "يرفض عمك المسن أي محاولة لإحياء الاسم، ويفضل بيع ما بقي من البلاط للعيش بسلام.",
                    "An aging uncle rejects reviving the name, preferring to sell off the last tiles for quiet comfort.",
                    present = listOf("العم المسن"),
                    choices = listOf(
                        ch("fr4_a", "الاستماع لمخاوفه دون قسوة ووعده بالحذر", "Hear his fears gently and promise caution",
                            "يلين قلبه قليلاً ويذكرك ببعض الشهود.", "He softens and recalls old witnesses.",
                             fx = StoryEffects(karmaDelta = 3, addFlags = listOf("FR_UNCLE_TRUST"))),
                        ch("fr4_b", "التمسك بالمقر والرفض الحازم للبيع", "Firmly refuse selling the ancestral hall",
                            "يبقى السقف محفوظاً رغم برود القريب.", "The roof stays yours despite family tension.",
                            fx = StoryEffects(personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(5, "وثيقة ناقصة", "The Incomplete Document",
                    "في صندوق محروق الأطراف، تجد نصف وثيقة تشير إلى سبب سقوط العائلة دون أسماء الجناة كاملة.",
                    "Inside a scorched box lies half a document hinting at why the house fell, edges torn away.",
                    choices = listOf(
                        ch("fr5_a", "حفظ الوثيقة وقراءة أختامها المتبقية", "Preserve the document and read its surviving seals",
                            "تتعرف على تاريخ السقوط بدقة.", "You pinpoint the exact year of collapse.",
                            fx = StoryEffects(smartsDelta = 3, addNoteAr = "نصف وثيقة يشير إلى أسباب السقوط.", addNoteEn = "Half-document pointing to the fall."))
                    )
                ),
                NodeSpec(6, "البحث عن الشهود", "Seeking Old Witnesses",
                    "تقصد شخصين من الجيل السابق عاصرا مجد العائلة وسقوطها.",
                    "You visit two elders from the previous generation who witnessed both the glory and the ruin.",
                    
                    choices = listOf(
                        ch("fr6_a", "زيارة الحاجب المتقاعد والتاجر السابق", "Visit the retired steward and old merchant",
                            "تفتح باب الروايات المتقابلة.", "You open two contrasting accounts.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = 2))
                    )
                ),
                NodeSpec(7, "الرواية الأولى", "The First Account",
                    "يؤكد الشاهد الأول أن العائلة خُدعت في تحالف عسكري من حليف خان العهد.",
                    "The first witness insists your family was betrayed in a pact by an unfaithful ally.",
                    present = listOf("الحاجب المتقاعد"),
                    choices = listOf(
                        ch("fr7_a", "تسجيل اسم الحليف الخائن للتحقق لاحقاً", "Record the alleged traitor's name to verify",
                            "لا تقفز لاستنتاج متسرع بل توثق.", "You log the claim carefully without jumping to conclusions.",
                            fx = StoryEffects(smartsDelta = 2, addNoteAr = "رواية ١: خيانة حليف قديم.", addNoteEn = "Account 1: betrayal by an old ally."))
                    )
                ),
                NodeSpec(8, "الرواية الثانية", "The Second Account",
                    "يروي الشاهد الثاني جانباً مختلفاً: جدك ارتكب خطأً سياسياً بتحدي نقابة نافذة دون غطاء.",
                    "The second witness recounts another side: your grandfather made a grave political misstep against a powerful guild.",
                    present = listOf("التاجر السابق"),
                    choices = listOf(
                        ch("fr8_a", "تقبّل الحقيقة المرة وعدم تقديس الماضي الأعمى", "Accept the uncomfortable truth objectively",
                            "نضجك الفكري يرتفع بوضوح.", "Your judgment matures noticeably.",
                            fx = StoryEffects(smartsDelta = 4, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(9, "الحقيقة المركبة", "The Compound Truth",
                    "بجمع الصورتين يتضح أن السقوط لم يكن مؤامرة ساذجة بل تقاطع أخطاء داخلية وغدر خارجي.",
                    "Piecing both together, you see the fall stemmed from internal misjudgment meeting external opportunism.",
                    choices = listOf(
                        ch("fr9_a", "رسم مسار إصلاح يتفادى أخطاء الأجداد", "Chart a restoration path avoiding ancestral errors",
                            "تغدو قراراتك أكثر توازناً واتزاناً.", "Your strategy grows balanced and clear-eyed.",
                            fx = StoryEffects(comprehensionDelta = 4, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(10, "أول مورد", "The First Recovered Asset",
                    "تسنح فرصة لاستعادة متجر أعشاب قديم أو مخزن حبوب ما زال مرتبطاً بصك العائلة.",
                    "An opportunity arises to reclaim an old herb shop or grain storehouse tied to your deed.",
                    choices = listOf(
                        ch("fr10_a", "استعادة المخزن وإعادة تأجيره بانتظام", "Reclaim the storehouse and lease it cleanly",
                            "يبدأ دخل متواضع مستقر بالتدفق للعائلة.", "Modest steady income begins flowing again.",
                             fx = StoryEffects(silverDelta = 45, merchantRepDelta = 4))
                    )
                ),
                NodeSpec(11, "خصم قديم", "A Beneficiary of the Fall",
                    "يظهر ابن أحد المنتفعين من سقوط بيتكم، ويحاول تخويف المستأجرين الجدد.",
                    "The heir of a family that profited from your fall tries intimidating your new tenants.",
                    present = listOf("الخصم المستفيد"),
                    choices = listOf(
                        ch("fr11_a", "الوقوف أمامه بثبات ووثائق رسمية", "Stand before him with deeds and calm resolve",
                            "يتراجع أمام صرامتك أمام الشهود.", "He backs down under witness scrutiny.",
                             fx = StoryEffects(localRepDelta = 6, jianghuRepDelta = 3, addEnemyName = "المنتفع من السقوط", triggerCombatEncounterId = "enc_guild_enforcer"))
                    )
                ),
                NodeSpec(12, "تحالف محدود", "A Limited Alliance",
                    "تعرض عائلة صاعدة صغيرة التحالف معك بالزواج التجاري أو الحماية مقابل مشاركة الاسم العريق.",
                    "A modest rising house proposes a trade alliance in exchange for sharing your storied name's prestige.",
                    choices = listOf(
                        ch("fr12_a", "عقد اتفاق متكافئ يحفظ استقلالك", "Sign an equal partnership keeping your autonomy",
                            "تحصل على سند اجتماعي دون التنازل عن القاعة.", "Gain social backing without surrendering your hall.",
                             fx = StoryEffects(addAllyName = "عائلة لين الصاعدة", merchantRepDelta = 4, silverDelta = 30)),
                        ch("fr12_b", "الاعتذار اللبق وبناء القوة بيديك", "Decline politely and build solely by your own hand",
                            "تحفظ نقاء الاسم رغم بطء المسير.", "Keep the name unshared despite slower growth.",
                            fx = StoryEffects(hiddenRepDelta = 4, personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(13, "اختبار السمعة", "Test of an Ancient Promise",
                    "يأتي حفيد خادم قديم حاملاً دين شرف قطعه جدك قبل ثلاثين عاماً، ليختبر صدق عهد العائلة.",
                    "An old retainer's grandson arrives holding a thirty-year-old family promise, testing your word.",
                    choices = listOf(
                        ch("fr13_a", "الوفاء بالعهد القديم رغم ضيق ذات اليد", "Honor the ancestral promise despite tight funds",
                            "تنتشر حكاية وفائك ويستعيد الاسم هيبته!", "Tales of your fidelity restore real honor to the name!",
                            fx = StoryEffects(silverDelta = -20, localRepDelta = 10, jianghuRepDelta = 6, karmaDelta = 8, worldMemoryTag = "الوفاء بوعد عائلي قديم لاستعادة الشرف", personalityShift = mapOf("LOYAL" to 2)))
                    )
                ),
                NodeSpec(14, "استعادة الرمز", "Reclaiming the Crest",
                    "تستعيد لافتة العائلة الأصلية وشعارها المحفور من مزاد محلي أو عبر اتفاق هادئ.",
                    "You recover the house's original carved crest from a local auction or quiet settlement.",
                    choices = listOf(
                        ch("fr14_a", "تعليق الشعار على بوابة القاعة مجدداً", "Raise the ancestral crest above the gate once more",
                            "تكتمل الخطوة الرمزية الأولى للنهضة.", "Completes the symbolic rebirth of the hall.",
                             fx = StoryEffects(localRepDelta = 6, addTitleId = "title_house_restorer", addTitleAr = "معيد الاسم", addTitleEn = "Name Restorer"))
                    )
                ),
                NodeSpec(15, "رد فعل المنافسين", "Watchers Stir",
                    "تلتفت أعين البيوت الأخرى لعودة اسمكم، وتبدأ بتقدير خطواتك القادمة.",
                    "Neighboring houses take notice of your name returning and begin watching your next steps.",
                    choices = listOf(
                        ch("fr15_a", "الالتزام بالتواضع واليقظة أمام أعينهم", "Keep humble vigilance under their gaze",
                            "تتفادى استعداء الأقوياء مبكراً.", "Avoid provoking stronger houses too early.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(16, "الاسم عاد، والقوة لم تعد", "Name Restored, Strength Still Ahead",
                    "تنتهي بداية القصة باستعادة موطئ قدم كريم، مع بقاء مهمة استعادة القوة الحقيقية في جيانغهو وعالم المزارعين.",
                    "The arc closes with a dignified foothold restored—real strength still awaits in Jianghu and cultivation.",
                    choices = listOf(
                        ch("fr16_a", "الانطلاق إلى جيانغهو لرفع شأن البيت بقوة حقيقية", "Enter Jianghu to forge true strength for the house",
                            "تفتح مرحلة جيانغهو وأهداف النهضة الكبرى.", "Jianghu opens with your long restoration ahead.",
                            fx = StoryEffects(unlockJianghuTier = true, cultivationProgressDelta = 10, addFlags = listOf("FALLEN_RESTORE_DONE")))
                    )
                )
            )
        ),

        // 6B: FALLEN_ARCHIVE (14 nodes)
        buildArc(
            arcId = "FALLEN_ARCHIVE",
            backgroundId = "FALLEN_FAMILY",
            titleAr = "الأرشيف المختوم",
            titleEn = "The Sealed Archive",
            hintAr = "تفحص الأبواب القديمة داخل مقر العائلة الساقطة.",
            hintEn = "Investigate old locked doors inside your Fallen Family estate.",
            specs = listOf(
                NodeSpec(1, "الغرفة المغلقة", "The Sealed Door",
                    "خلف خزانة متهالكة في الطابق السفلي، تعثر على باب حجري ثقيل مختوم بالبرونز الصدئ.",
                    "Behind a rotted cabinet in the cellar you discover a heavy stone door sealed in tarnished bronze.",
                    
                    choices = listOf(
                        ch("fa1_a", "فحص النقوش المحيطة بالباب الصدئ", "Inspect the carvings around the bronze seal",
                            "تدرك أن الغرفة أُغلقت قبل السقوط بقليل.", "You deduce the room was sealed shortly before the fall.",
                             fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "مفتاح ناقص", "Missing Key",
                    "يحتاج القفل الثلاثي إلى مفتاح أو رمز مفقود لا يعرفه أي من أفراد العائلة الأحياء.",
                    "The triple lock requires a missing key or cipher unknown to surviving relatives.",
                    choices = listOf(
                        ch("fa2_a", "البحث عن آثار الرمز في متعلقات الجدة", "Search heirlooms for a matching symbol",
                            "تبدأ مطاردة أثر هادئة داخل القصر.", "You start a quiet trail within the estate.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(3, "الخادم القديم", "The Aged Servant",
                    "يتذكر خادم عجوز أن سيده كان يمنع الاقتراب من القبو حتى عن أبنائه ليلة الهجوم.",
                    "An aged servant recalls the late patriarch forbidding anyone near the cellar before the fall.",
                    present = listOf("الخادم المسن"),
                    choices = listOf(
                        ch("fa3_a", "الاستفسار بلطف عن آخر زائر للقبو", "Ask gently who last entered the cellar",
                            "يشير إلى قلادة كان يحملها الأرشيفي.", "He recalls a pendant carried by the old archivist.",
                             fx = StoryEffects(addAllyName = "الخادم المسن", smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "رسالة مشفرة", "Encoded Note",
                    "داخل تجويف شمعدان قديم تجد رسالة مشفرة تلمح إلى مخطوطة أو أثر أخفته العائلة خوفاً من الطمع.",
                    "Inside an old candlestick you find an encoded note hinting at an heirloom hidden from greedy eyes.",
                    choices = listOf(
                        ch("fa4_a", "فك رموز السطور الأولى بالصبر", "Decode the opening cipher patiently",
                            "تفهم طريقة تدوير الحجر الثالث في القفل.", "You deduce how the third lock ring turns.",
                             fx = StoryEffects(comprehensionDelta = 4, smartsDelta = 3, addFlags = listOf("FA_DECODED_NOTE")))
                    )
                ),
                NodeSpec(5, "أثر الختم", "Nature of the Seal",
                    "يتضح أن الختم مصمم لردع المتسللين لا لإخفاء ذهب عادي؛ فيه أثر روحاني خافت باقٍ.",
                    "The seal was crafted to deter intruders rather than lock away mere gold—bearing a faint spiritual trace.",
                    choices = listOf(
                        ch("fa5_a", "ملاحظة الأثر الروحي البسيط دون لمسه بعشوائية", "Observe the faint spiritual trace carefully",
                            "أول لمحة لك إلى وجود طاقة تتجاوز القتال العادي.", "Your first glimpse of energy beyond mortal steel.",
                            fx = StoryEffects(comprehensionDelta = 4, soulProgressDelta = 4))
                    )
                ),
                NodeSpec(6, "رأي القريب", "Relative's Objection",
                    "يحاول أحد الأقارب ثنيك عن فتح الغرفة خشية إيقاظ عداء قديم دُفن مع الأجداد.",
                    "A relative tries stopping you from opening the vault, fearing it will reawaken an old vendetta.",
                    present = listOf("القريب الحذر"),
                    choices = listOf(
                        ch("fa6_a", "إقناعه أن الجهل أخطر من المعرفة", "Convince him ignorance is more dangerous than truth",
                            "يتراجع على مضض ويلزم الصمت.", "He relents reluctantly and stays quiet.",
                             fx = StoryEffects(charismaDelta = 3)),
                        ch("fa6_b", "المتابعة ليلاً بمفردك لتفادي قلقه", "Continue at night alone to spare him worry",
                            "تحمل المسؤولية وحدك.", "You shoulder the risk alone.",
                            fx = StoryEffects(personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(7, "فتح الغرفة", "Opening the Vault",
                    "بتطبيق الرمز والمفتاح القديم ينفرج الباب الحجري بصوت ثقيل، كاشفاً هواءً بارداً ورفوفاً سليمة.",
                    "Applying the cipher and key, the stone door grinds open into cool air and intact shelves.",
                    
                    choices = listOf(
                        ch("fa7_a", "الدخول بحذر وإشعال مصباح الزيت", "Step inside carefully with an oil lamp",
                            "تفتح الأرشيف العائلي السري أخيراً.", "You finally unlock the sealed family archive.",
                             fx = StoryEffects(hiddenRepDelta = 4, smartsDelta = 3, addFlags = listOf("FA_OPENED_VAULT")))
                    )
                ),
                NodeSpec(8, "السجل الأول", "The Historical Chronicle",
                    "تعثر على سجل تاريخي يشرح جانباً خفياً من صعود العائلة وتحذيرها من طائفة ظلية.",
                    "You find a chronicle detailing your family's rise and warnings against a shadowy sect.",
                    choices = listOf(
                        ch("fa8_a", "قراءة السجل بتمهل وتسجيل الملاحظات", "Read the chronicle carefully and log notes",
                            "تزداد معرفتك بتاريخ الإقليم.", "Your lore and comprehension grow.",
                             fx = StoryEffects(comprehensionDelta = 5, smartsDelta = 3))
                    )
                ),
                NodeSpec(9, "الصفحة المحذوفة", "The Missing Page",
                    "في منتصف السجل تلاحظ صفحة نُزعت عمداً قبل إغلاق الغرفة، ما يترك سؤالاً معلقاً.",
                    "Midway through the book, a page was deliberately torn out before sealing—leaving a lingering question.",
                    choices = listOf(
                        ch("fa9_a", "حفظ الخيط للبحث عن الصفحة المفقودة لاحقاً", "Log the missing page as a long-term lead",
                            "تفهم أن القصة لم تنتهِ هنا.", "You realize the larger mystery continues outward.",
                            fx = StoryEffects(addNoteAr = "صفحة منزوعة من الأرشيف المختوم تحمل اسماً مخفياً.", addNoteEn = "Missing archive page holds a hidden name."))
                    )
                ),
                NodeSpec(10, "الأثر القديم", "The Incomplete Relic",
                    "في صندوق خشبي صغير تجد أداة طقسية أو جزء مخطوط ناقص يحتاج إلى أجزاء أخرى ليكتمل.",
                    "Inside a small casket lies a partial manual fragment requiring other pieces to be usable.",
                    choices = listOf(
                        ch("fa10_a", "أخذ الجزء الأول من مخطوطة الختم العائلي", "Claim Part 1/4 of the Ancestral Seal Script",
                            "سُجل الجزء 1/4 في سجل المخطوطات الناقصة دون تعلم التقنية بعد.", "Logged Part 1/4 in fragmented manuals—technique not yet learned.",
                            fx = StoryEffects(addFragmentManualId = "manual_ancestral_seal", addFragmentPart = 1, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(11, "حارس الأرشيف", "Echo of the Warden",
                    "ينبعث وعيٌ خفيف من ختم حجري قديم يختبر نقاء نيتك وحفظك للعهد قبل ترك الأثر.",
                    "A faint lingering echo in a guardian seal tests your intent before yielding full passage.",
                    choices = listOf(
                        ch("fa11_a", "الثبات أمام الضغط الروحي الأولي", "Hold steady against the faint spiritual pressure",
                            "تلمس أول إحساس حقيقي بالروح.", "You touch your first awareness of soul pressure.",
                            fx = StoryEffects(unlockSoulCultivation = true, soulProgressDelta = 10, comprehensionDelta = 4, addNoteAr = "أثر حارس الأرشيف: أول إدراك لزراعة الروح.", addNoteEn = "Archive Guardian: first spark of Soul awareness.", triggerCombatEncounterId = "enc_archive_warden_echo"))
                    )
                ),
                NodeSpec(12, "قرار الكشف", "Share or Conceal",
                    "الآن تقرر: مشاركة ما وجدته مع قريبك أو إخفاء الأرشيف عن الجميع حتى تشتد قوتك.",
                    "Decide whether to share your discovery with family or keep the archive secret until you grow stronger.",
                    choices = listOf(
                        ch("fa12_a", "إخفاء الأسرار عن الجميع حمايةً للعائلة", "Conceal the secrets to shield the family",
                            "تبقى المعرفة محصورة فيك بأمان.", "Knowledge stays safely locked within your hands.",
                            fx = StoryEffects(hiddenRepDelta = 5, personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("fa12_b", "مصارحة القريب بجزء آمن من السجل", "Share a safe portion with your uncle",
                            "تتحسن العلاقة العائلية دون كشف الختم.", "Warns and reassures your uncle safely.",
                             fx = StoryEffects(localRepDelta = 4, karmaDelta = 3))
                    )
                ),
                NodeSpec(13, "الثمن", "The Cost of Knowing",
                    "تدرك أن حمل هذا الأرشيف يعني أن عيوناً تبحث عن الصفحة المفقودة قد تتقاطع معك يوماً.",
                    "Carrying this archive means those hunting the torn page may one day cross your path.",
                    choices = listOf(
                        ch("fa13_a", "تقبل التبعات وتحصين ذهنك", "Accept the burden and steel your mind",
                            "تنال لقباً مرتبطاً بالأرشيف.", "You earn a title tied to the sealed vault.",
                            fx = StoryEffects(addTitleId = "title_archive_keeper", addTitleAr = "حافظ الأرشيف", addTitleEn = "Vault Keeper"))
                    )
                ),
                NodeSpec(14, "فتح الطريق", "Opening the Long Trail",
                    "يُفتح مسار موروث طويل يربط أرشيف البيت بجيانغهو وعالم المزارعين، دون منح محتويات القوة كلها دفعة واحدة.",
                    "A long legacy road opens linking the house archive to Jianghu and cultivation—earned piece by piece.",
                    choices = listOf(
                        ch("fa14_a", "العبور إلى جيانغهو بحثاً عن الصفحة والأجزاء", "Enter Jianghu in search of the missing page and parts",
                            "تبدأ رحلتك الكبرى نحو جيانغهو والمزارعين.", "Jianghu opens with your archive mysteries intact.",
                            fx = StoryEffects(unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 12, worldMemoryTag = "فتح الأرشيف المختوم للعائلة الساقطة", addFlags = listOf("FALLEN_ARCHIVE_DONE")))
                    )
                )
            )
        ),

        // 7A: SERVANT_HEIR (13 nodes)
        buildArc(
            arcId = "SERVANT_HEIR",
            backgroundId = "NOBLE_SERVANT",
            titleAr = "خادم الوريث الشاب",
            titleEn = "Servant to the Young Heir",
            hintAr = "تبدأ الخدمة داخل قصر عائلة كبيرة كخادم.",
            hintEn = "Begin service inside a Great House as a Noble Servant.",
            specs = listOf(
                NodeSpec(1, "العمل الجديد", "New Assignment",
                    "تُعيّن في خدمة الوريث الشاب «مو ينغ» داخل الجناح الشرقي للقصر الكبير.",
                    "You are assigned to serve the young heir Mu Ying inside the Great House's eastern wing.",
                    present = listOf("الوريث مو ينغ"),
                    choices = listOf(
                        ch("sh1_a", "إظهار الدقة واللباقة من اليوم الأول", "Show quiet precision from day one",
                            "يلاحظ مو ينغ هدوءك غير المتملق.", "Mu Ying notices your calm lack of flattery.",
                             fx = StoryEffects(smartsDelta = 2, localRepDelta = 2))
                    )
                ),
                NodeSpec(2, "مزاج الوريث", "Heir's Temperament",
                    "تكتشف أن الوريث متكبر ومتقلب المزاج أحياناً، لكنه حاد الذكاء ويقرأ دوافع من حوله.",
                    "The heir proves proud and moody, yet sharp enough to read everyone around him.",
                    present = listOf("الوريث مو ينغ"),
                    choices = listOf(
                        ch("sh2_a", "مراعاة صمته وتوقيت كلامك بدقة", "Read his moods and time your words",
                            "تتجنب غضبه وتفهم طباعه.", "You avoid his ire and grasp his character.",
                            fx = StoryEffects(charismaDelta = 3, smartsDelta = 2, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(3, "مهمة صغيرة", "A Small Errand",
                    "يكلفك مو ينغ بإيصال طرد مختوم إلى حانوت خارج السور دون علم مشرف الخدم.",
                    "Mu Ying orders you to deliver a sealed parcel outside the walls without telling the head steward.",
                    choices = listOf(
                        ch("sh3_a", "تنفيذ المهمة بأمانة وسرعة", "Deliver it discreetly and swiftly",
                            "تنجح في كسب تقديره الشخصي.", "You succeed and earn his personal nod.",
                             fx = StoryEffects(silverDelta = 15, addFlags = listOf("SH_DISCREET")))
                    )
                ),
                NodeSpec(4, "الخادم المنافس", "The Jealous Servant",
                    "يحاول خادم أقدم تحميلك خطأً في ترتيب أواني الضيوف لإبعادك عن الجناح.",
                    "A senior servant frames you for mishandling guestware to push you out of the wing.",
                    present = listOf("الخادم المنافس"),
                    choices = listOf(
                        ch("sh4_a", "إثبات نظافة سجلك بهدوء وبلا صراخ", "Prove your innocence calmly with tally marks",
                            "يرتد الاتهام على صاحبه وتثبت حضورك.", "The accusation backfires and cements your place.",
                             fx = StoryEffects(smartsDelta = 3, charismaDelta = 2))
                    )
                ),
                NodeSpec(5, "سر الوريث", "The Heir's Secret",
                    "تسمع الوريث ليلاً يقر بفشل خفي في تدريبه القتالي قد يحرمه من الوراثة لو عُرف.",
                    "At night you overhear the heir admitting a hidden training failure that could cost his succession.",
                    choices = listOf(
                        ch("sh5_a", "الانسحاب بصمت وكأنك لم تسمع شيئاً", "Slip away quietly pretending you heard nothing",
                            "تحفظ سراً ثقيلاً بين يديك.", "You carry a dangerous secret quietly.",
                            fx = StoryEffects(hiddenRepDelta = 3, addFlags = listOf("SH_KNOWS_SECRET")))
                    )
                ),
                NodeSpec(6, "الولاء أم المصلحة", "Loyalty or Leverage",
                    "يمكنك حماية سر الوريث بصدق أو استغلاله عبر الوشاية إلى أحد شيوخ القصر.",
                    "Choose whether to guard the heir's secret loyally or sell it to a rival elder.",
                    choices = listOf(
                        ch("sh6_a", "حماية السر ومساعدة الوريث على التغطية", "Protect the secret loyally",
                            "تضع بذرة ثقة عميقة مع الوريث.", "You plant a deep seed of trust with the heir.",
                             fx = StoryEffects(karmaDelta = 5, addFlags = listOf("SH_LOYAL_TO_HEIR"), addAllyName = "الوريث مو ينغ", personalityShift = mapOf("LOYAL" to 2))),
                        ch("sh6_b", "تسريب المعلومة لشيخ القصر مقابل ترقية", "Leak it to a senior elder for favor",
                            "تحصل على مكافأة عاجلة مع خطر عداء الوريث.", "Gain quick silver and rank at the cost of the heir's trust.",
                            fx = StoryEffects(silverDelta = 40, hiddenRepDelta = -4, addFlags = listOf("SH_SOLD_SECRET"), personalityShift = mapOf("OPPORTUNISTIC" to 2)))
                    )
                ),
                NodeSpec(7, "زيارة العائلة", "Clan Inspection",
                    "يحضر عم كبير نافذ لاختبار انضباط الوريث وطاعة الخدم أمامه.",
                    "A powerful grand-uncle arrives to test the heir's poise and the servants' discipline.",
                    present = listOf("العم الكبير", "الوريث مو ينغ"),
                    choices = listOf(
                        ch("sh7_a", "القيام بواجبك بدقة متناهية أمام الضيف", "Perform your duty flawlessly before the guest",
                            "يرتاح الجو وتمر الزيارة بسلام.", "The inspection passes smoothly.",
                             fx = StoryEffects(localRepDelta = 4, charismaDelta = 2))
                    )
                ),
                NodeSpec(8, "خطأ علني", "A Public Slip",
                    "يتعثر مو ينغ في إجابة بروتوكولية محرجة أمام الضيوف، وتُستدعى لتدارك الموقف أو السكوت.",
                    "Mu Ying makes an awkward protocol blunder before guests, and eyes flicker toward you.",
                    choices = listOf(
                        ch("sh8_a", "تصحيح الموقف بلباقة بتقديم الوثيقة الصحيحة", "Smoothly hand him the right scroll to save face",
                            "تنقذ ماء وجهه أمام الضيوف بذكاء.", "You deftly save his face in front of guests.",
                             fx = StoryEffects(charismaDelta = 4, smartsDelta = 2))
                    )
                ),
                NodeSpec(9, "الثقة", "Fruit of Your Choice",
                    "إن حفظت سره يفتح لك الوريث خزانة كتب متواضعة، وإن بعته تتأجج نظرات الانتقام.",
                    "If loyal, the heir grants access to modest books; if you leaked it, resentment simmers.",
                    choices = listOf(
                        ch("sh9_a", "قراءة كتيب آداب ومبادئ داخلية في وقت فراغك", "Read an inner martial primer granted by the heir",
                            "ترتفع معرفتك وثقة مو ينغ بك.", "Your comprehension rises alongside Mu Ying's trust.",
                            reqFlag = "SH_LOYAL_TO_HEIR", fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 8)),
                        ch("sh9_b", "الحذر من ردة فعل الجناح الشرقي", "Watch your back in the eastern wing",
                            "يبقى التوتر قائماً داخل القصر.", "Tension stays thick in the halls.",
                            fx = StoryEffects(smartsDelta = 2, addEnemyName = "الوريث مو ينغ"))
                    )
                ),
                NodeSpec(10, "المهمة الخارجية", "Escort Outside the Walls",
                    "تُرسل مع الوريث إلى السوق أو مدرسة قتالية لمتابعة صفقة أو تسجيل.",
                    "You accompany the heir to the market or a martial hall on house business.",
                    
                    choices = listOf(
                        ch("sh10_a", "مراقبة الطرق والوجوه المحيطة بالوريث", "Watch alleys and faces around the heir",
                            "تلتقط إشارة كمين محتمل في وقت مبكر.", "You spot signs of trouble early.",
                             fx = StoryEffects(smartsDelta = 4, jianghuRepDelta = 2))
                    )
                ),
                NodeSpec(11, "خطر على الوريث", "Danger in the Street",
                    "يحاول بلطجية مأجورون خطف حقيبة الوريث أو إهانته في زقاق مزدحم.",
                    "Hired thugs corner the heir in a crowded alley to rob or humiliate him.",
                    choices = listOf(
                        ch("sh11_a", "التصدي لهم لمنح الوريث فرصة للنجاة", "Block the thugs so the heir can get clear",
                            "تصاب بخدوش لكنك تنال مكافأة وولاءً راسخاً.", "You take bruises while winning enduring gratitude.",
                             fx = StoryEffects(healthDelta = -7, silverDelta = 45, jianghuRepDelta = 6, worldMemoryTag = "حماية وريث القصر الكبير من كمين", triggerCombatEncounterId = "enc_alley_thug")),
                        ch("sh11_b", "استدعاء الحراس بسرعة وتأمين الزقاق", "Summon the watch swiftly and seal the alley",
                            "تُحل الأزمة بأمان دون مخاطرة زائدة.", "Guards resolve the crisis cleanly.",
                            fx = StoryEffects(localRepDelta = 4, smartsDelta = 2))
                    )
                ),
                NodeSpec(12, "مصير الخدمة", "Fate of Service",
                    "بعد كل ما جرى: إما أن ترقى إلى مساعد موثوق، أو تُنقل لعمل إداري، أو تختار الاستقلال.",
                    "After the ordeal: become a trusted aide, transfer to an administrative post, or claim your freedom.",
                    choices = listOf(
                        ch("sh12_a", "قبول منحة استقلالك كمكافأة والانطلاق", "Accept a generous dismissal gift to seek Jianghu",
                            "تحصل على توصية ومال وتغادر برضا.", "You depart with a recommendation and silver.",
                            fx = StoryEffects(silverDelta = 60, addTitleId = "title_estate_aide", addTitleAr = "أمين القصر", addTitleEn = "Trusted Aide"))
                    )
                ),
                NodeSpec(13, "باب العائلة", "Doors into the Wider World",
                    "تخرج من القصر الكبير وأنت تحمل شبكة علاقات أسرية ومعلومات تفتح لك جيانغهو.",
                    "You step out of the Great House carrying noble contacts and awareness into Jianghu.",
                    choices = listOf(
                        ch("sh13_a", "الدخول إلى جيانغهو متسلحاً بعلاقات القصر", "Enter Jianghu armed with estate ties",
                            "تُفتح مرحلة جيانغهو وعالم الفصائل.", "Jianghu opens with Great House connections.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, addFlags = listOf("SERVANT_HEIR_DONE")))
                    )
                )
            )
        ),

        // 7B: SERVANT_SEAL (14 nodes)
        buildArc(
            arcId = "SERVANT_SEAL",
            backgroundId = "NOBLE_SERVANT",
            titleAr = "تهمة سرقة الختم",
            titleEn = "Accused of the Stolen Seal",
            hintAr = "يختفي ختم إداري من داخل القصر الكبير أثناء خدمتك.",
            hintEn = "An estate seal vanishes from a steward's office while you serve.",
            specs = listOf(
                NodeSpec(1, "الختم المفقود", "The Missing Seal",
                    "يُعلن في الصباح اختفاء الختم النحاسي الخاص بغرفة الحسابات وسط ذعر الخدم.",
                    "At dawn the bronze accounting seal goes missing, sending panic through the servants' quarters.",
                    choices = listOf(
                        ch("ss1_a", "مراقبة ردود أفعال المشرفين والخدم", "Observe reactions among stewards and staff",
                            "تلتقط ارتباكاً في طرف الممر.", "You catch a nervous glance down the hall.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "الاتهام", "Falsely Accused",
                    "تقع التهمة عليك مباشرة لمجرد وجودك قرب الغرفة أثناء تنظيف الممرات ليلاً.",
                    "Suspicion falls squarely on you because you swept near that corridor the night before.",
                    present = listOf("رئيس الحرس"),
                    choices = listOf(
                        ch("ss2_a", "التماسك والمطالبة بالتحقيق العادل", "Stay composed and request a proper inquiry",
                            "تمتنع عن التوتر وتثير احترام الحارس.", "Your calm steadiness gives the guard pause.",
                            fx = StoryEffects(charismaDelta = 2, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(3, "الاستجواب", "The Interrogation",
                    "يستجوبك مسؤول العائلة بدقة عن مواعيد حركتك وكل من رأيتهم ليلة أمس.",
                    "A senior house steward questions your movements minute by minute.",
                    present = listOf("مسؤول القصر"),
                    choices = listOf(
                        ch("ss3_a", "سرد تحركاتك بدقة متطابقة مع جدول المصابيح", "Recount your route timed to the lantern rounds",
                            "يدخل الشك لصالحك لبضع ساعات.", "Precision earns you brief breathing room.",
                             fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "الشاهد المتناقض", "Contradictory Witness",
                    "يشهد خادم آخر ضدك لكنه يذكر ساعة خاطئة تتعارض مع دقات الجرس الليلي.",
                    "Another servant testifies against you, yet names an hour that contradicts the watch bell.",
                    choices = listOf(
                        ch("ss4_a", "الإشارة بأدب إلى تناقض توقيت الجرس", "Politely point out the bell timing flaw",
                            "تُعلَّق العقوبة ويُمنح لك يوم واحد لإثبات البراءة.", "Punishment is stayed; you get one day to prove innocence.",
                            fx = StoryEffects(smartsDelta = 4, addFlags = listOf("SS_WON_ONE_DAY")))
                    )
                ),
                NodeSpec(5, "فرصة الدفاع", "Chance to Defend Yourself",
                    "لديك يوم محدود للبحث عن دليل حقيقي أو طلب مساعدة زميل يثق بك.",
                    "You have limited hours to gather real proof or recruit a trusted coworker's help.",
                    choices = listOf(
                        ch("ss5_a", "طلب مساعدة طباخ المطبخ الصامت في مراقبة الباب", "Ask the quiet kitchen cook to back your alibi",
                            "يشهد بأنك كنت قرب المطبخ في الساعة المذكورة.", "He confirms you were near the kitchen at that hour.",
                             fx = StoryEffects(addAllyName = "طباخ القصر", localRepDelta = 2))
                    )
                ),
                NodeSpec(6, "أثر الحبر", "Fresh Ink Trace",
                    "في سجل الإسطبلات تلاحظ ورقة موقعة بالختم نفسه في ساعة متأخرة بعد وقت «سرقته» المزعوم.",
                    "In the stable log you spot a receipt stamped with the seal hours after it supposedly vanished.",
                    
                    choices = listOf(
                        ch("ss6_a", "حفظ الورقة كدليل قاطع على استخدام الختم لاحقاً", "Secure the stamped slip as hard proof",
                            "دليل لا يُدحض على أن السارق داخل الإدارة.", "Undeniable proof the thief sits inside administration.",
                             fx = StoryEffects(smartsDelta = 4, addFlags = listOf("SS_INK_PROOF"), addNoteAr = "استُخدم الختم بعد وقت السرقة المزعوم.", addNoteEn = "Seal was stamped after the alleged theft."))
                    )
                ),
                NodeSpec(7, "باب جانبي", "The Side Door",
                    "تكتشف أن باباً خدمياً مخفياً بين غرفة السجلات وجناح أحد الأقارب يملك مفتاحه شخصان فقط.",
                    "You find a side passage connecting the archive to an inner wing—only two officers hold its key.",
                    choices = listOf(
                        ch("ss7_a", "مطابقة قائمة المفاتيح مع توقيت الورقة", "Match keyholders against the ink timestamp",
                            "يضيق الشك حول نائب المحاسب.", "Suspicion narrows onto the deputy steward.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("SS_SIDE_DOOR")))
                    )
                ),
                NodeSpec(8, "الخصم الحقيقي", "The True Culprit",
                    "يتضح أن سرقة الختم مرتبطة بتحويل أموال داخلية بين فرعين متنافسين من العائلة.",
                    "You realize the seal theft masks embezzlement between rival branches of the Great House.",
                    choices = listOf(
                        ch("ss8_a", "إدراك حجم الصراع فوق رأسك والتخطيط بحذر", "Recognize the high-level struggle and tread carefully",
                            "تفهم أن الاندفاع قد يحرقك.", "You recognize rushing blindly could crush you.",
                            fx = StoryEffects(comprehensionDelta = 3, personalityShift = mapOf("CAUTIOUS" to 2)))
                    )
                ),
                NodeSpec(9, "عرض الصمت", "Offer of Silence",
                    "يتسلل نائب المحاسب المتورط إليك سراً ويعرض إسقاط التهمة ومنحك فضة مقابل التزام الصمت.",
                    "The guilty deputy steward slips to you secretly, offering to drop charges plus silver for silence.",
                    present = listOf("نائب المحاسب"),
                    choices = listOf(
                        ch("ss9_a", "التظاهر بالتفكير لكسب وقت آمن", "Feign hesitation to stay safe until morning",
                            "تتجنب تصفية فورية ليلاً.", "You avoid sudden silence in the dark.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("SS_STALLED_DEPUTY")))
                    )
                ),
                NodeSpec(10, "قرار اللاعب", "The Verdict Moment",
                    "أمام رئيس العائلة ومسؤول القصر: هل تقبل صفقة الصمت، أم تكشف الأدلة كاملة؟",
                    "Before the family head and steward: accept the quiet buyout or lay all proof on the table?",
                    choices = listOf(
                        ch("ss10_a", "كشف ورقة الحبر والدليل بالكامل", "Reveal the ink-stamped slip and full proof",
                            "تُبرأ ساحتك علناً ويُعتقل المتورط، لكن جناحه يضمر لك العداء.", "You are publicly cleared and the culprit falls, though his faction resents you.",
                            reqFlag = "SS_INK_PROOF", 
                            fx = StoryEffects(localRepDelta = 10, karmaDelta = 6, addEnemyName = "فرع نائب المحاسب", worldMemoryTag = "كشف تهمة سرقة الختم داخل القصر", triggerCombatEncounterId = "enc_estate_guard_assassin")),
                        ch("ss10_b", "قبول تسوية الصمت وأخذ التعويض للرحيل", "Accept the silence settlement and leave with coin",
                            "تُغلق التهمة بصمت وتخرج بفضة وافرة.", "Charges vanish quietly and you depart wealthier.",
                            fx = StoryEffects(silverDelta = 75, hiddenRepDelta = 3, karmaDelta = -4, personalityShift = mapOf("OPPORTUNISTIC" to 1)))
                    )
                ),
                NodeSpec(11, "رد المسؤول", "Steward's Response",
                    "يتغير تعامل القصر معك بحسب اختيارك: إما ثقة متزايدة في نضجك أو معاملة باردة محسوبة.",
                    "Estate treatment shifts accordingly: rising trust in your sharp eye or cold formality.",
                    choices = listOf(
                        ch("ss11_a", "تثبيت وضعك وحفظ نسخة من براءتك", "Secure your cleared record",
                            "لا يبقى أي أثر قانوني يلاحقك.", "No stain remains on your name.",
                            fx = StoryEffects(localRepDelta = 3))
                    )
                ),
                NodeSpec(12, "كشف جزئي", "Unfinished Shadows",
                    "ينكشف نائب المحاسب لكن الخيوط الأعلى في القصر تظل مغلقة ومستترة.",
                    "Though one culprit is exposed, higher currents within the noble house remain veiled.",
                    choices = listOf(
                        ch("ss12_a", "عدم الخوض في ما يتجاوز طاقتك الآن", "Refrain from poking deeper than your rank allows",
                            "تحفظ حياتك لمرحلة أوسع.", "You preserve yourself for a larger stage.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(13, "الثمن الاجتماعي", "Social Standing",
                    "تستعيد سمعتك بين الخدم وتكسب لقباً أو تحفظ مالاً يعينك على السفر.",
                    "You reclaim dignity among staff, earning either an honest title or travel silver.",
                    choices = listOf(
                        ch("ss13_a", "حمل سمعتك النظيفة نحو المستقبل", "Carry your cleared name forward",
                            "تنال لقباً مرتبطاً بالصدق والبصيرة.", "Earn a title of clear insight.",
                            fx = StoryEffects(addTitleId = "title_clear_seal", addTitleAr = "بريء الختم", addTitleEn = "Cleared of the Seal"))
                    )
                ),
                NodeSpec(14, "الرحيل أو البقاء", "Stay or Depart",
                    "تنتهي القصة بمغادرتك القصر بإرادتك أو ترقيتك وبدء خطواتك نحو جيانغهو.",
                    "The arc closes as you step beyond the Great House walls toward Jianghu.",
                    choices = listOf(
                        ch("ss14_a", "العبور نحو جيانغهو بخبرة خبايا القصور", "Step into Jianghu knowing noble intrigue",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 4, silverDelta = 25, addFlags = listOf("SERVANT_SEAL_DONE")))
                    )
                )
            )
        ),

        // 8A: SMALL_SCHOOL_TOURNAMENT (15 nodes)
        buildArc(
            arcId = "SMALL_SCHOOL_TOURNAMENT",
            backgroundId = "SMALL_SCHOOL_STUDENT",
            titleAr = "المنافسة السنوية",
            titleEn = "Annual School Tournament",
            hintAr = "تعلن المدرسة القتالية الصغيرة عن اختبارها السنوي.",
            hintEn = "Your Small Martial School announces its annual evaluation.",
            specs = listOf(
                NodeSpec(1, "إعلان المنافسة", "Tournament Announced",
                    "يعلن المعلم تشو عن الاختبار السنوي للمدرسة الصغيرة لتحديد التلاميذ المميزين ومن سيمثلها.",
                    "Master Zhou announces the small school's annual trial to rank promising students.",
                    present = listOf("المعلم تشو"),
                    choices = listOf(
                        ch("sst1_a", "التسجيل بحماس والاستعداد للعمل", "Register earnestly and plan training",
                            "تضع هدفاً واضحاً أمامك.", "You set a concrete goal.",
                            fx = StoryEffects(localRepDelta = 2, personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "ترتيب التلاميذ", "Fellow Disciples",
                    "تراقب زميليك: «سو» الموهوب السريع و«باي» المجتهد الضعيف الذي لا يتغيب عن التمرين.",
                    "You observe your peers: gifted, brisk Su and tireless, underdog Bai.",
                    present = listOf("سو الموهوب", "باي المجتهد"),
                    choices = listOf(
                        ch("sst2_a", "تبادل التمارين المسائية مع باي", "Spar evening basics with Bai",
                            "يتحسن ثباتك وتكسب صديقاً مخلصاً.", "Steadies your basics and wins a loyal friend.",
                             fx = StoryEffects(addAllyName = "التلميذ باي", healthDelta = 3))
                    )
                ),
                NodeSpec(3, "التدريب", "Focused Preparation",
                    "تختار الآن مسار تحضيرك الأساسي قبل بدء الجولات.",
                    "Choose how to invest your preparation ahead of the opening rounds.",
                    choices = listOf(
                        ch("sst3_a", "تكثيف التدريب الجسدي في الساحة", "Drill physical conditioning in the yard",
                            "تشتد قوتك وقدرتك على التحمل.", "Stamina and physical guard rise.",
                             fx = StoryEffects(healthDelta = 6, cultivationProgressDelta = 8)),
                        ch("sst3_b", "صقل تقنيتك الأولى ومراجعة زواياها", "Refine your low-tier school form",
                            "ترتفع دقتك واستيعابك الحركي.", "Improves timing and comprehension.",
                             fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 6))
                    )
                ),
                NodeSpec(4, "التقنية الناقصة", "The Missing Form",
                    "تكتشف أثناء التمرين أن أسلوب المدرسة يحتوي حركة وصل ناقصة لا تُعطى للمبتدئين.",
                    "During drills you realize the school's form lacks a bridging step withheld from beginners.",
                    choices = listOf(
                        ch("sst4_a", "تحديد الفراغ الحركي بدقة", "Pinpoint the exact gap in the sequence",
                            "ملاحظة ذكية تمهد لسؤال المعلم.", "A keen observation ready for your master.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("SST_NOTED_GAP")))
                    )
                ),
                NodeSpec(5, "طلب المساعدة", "Seeking Guidance",
                    "يمكنك استشارة المعلم تشو بأدب أو مراقبة التلاميذ الكبار لتعويض الفجوة.",
                    "Ask Master Zhou politely or watch senior disciples to bridge the missing transition.",
                    choices = listOf(
                        ch("sst5_a", "سؤال المعلم تشو عن الانتقال بين الضربتين", "Ask Master Zhou about the bridging footwork",
                            "يسعد بانتباهك ويشرح المبدأ دون تحيز.", "Pleased by your focus, he clarifies the principle.",
                             fx = StoryEffects(comprehensionDelta = 5, addAllyName = "المعلم تشو"))
                    )
                ),
                NodeSpec(6, "استفزاز المنافس", "Rival's Taunt",
                    "يحاول «سو» استدراجك لعراك خارج الساحة لإجهادك قبل الاختبار.",
                    "Su tries baiting you into an unofficial scuffle before the trial.",
                    present = listOf("سو الموهوب"),
                    choices = listOf(
                        ch("sst6_a", "الاعتذار بابتسامة وحفظ قوتك للحلقة", "Decline calmly and save strength for the ring",
                            "تحبط محاولته وتبقى في كامل لياقتك.", "You foil his ploy and keep peak condition.",
                            fx = StoryEffects(personalityShift = mapOf("PATIENT" to 1))),
                        ch("sst6_b", "قبول تحدٍّ قصير لتقيس سرعته", "Trade three brief blows to gauge his speed",
                            "تتعب قليلاً لكنك تعرف إيقاعه.", "Slightly tired, yet you learn his rhythm.",
                             fx = StoryEffects(healthDelta = -4, smartsDelta = 3, addFlags = listOf("SST_GAUGED_SU")))
                    )
                ),
                NodeSpec(7, "الجولة الأولى", "First Round",
                    "تبدأ المنافسة الرسمية أمام التلاميذ وأهالي الحي؛ ينعكس إعدادك في أول نزال.",
                    "The official trial opens before peers and townsfolk; your prep decides the opener.",
                    choices = listOf(
                        ch("sst7_a", "تطبيق ما تدربت عليه بثبات وثقة", "Execute your drilled basics cleanly",
                            "تتجاوز الجولة الأولى بأداء مقنع.", "You clear Round 1 convincingly.",
                             fx = StoryEffects(jianghuRepDelta = 4, localRepDelta = 3))
                    )
                ),
                NodeSpec(8, "تعثر", "Mid-Tournament Stumble",
                    "في نزال لاحق ينكشف ضعف في دفاعك الأيسر أو يصيبك إجهاد واضح.",
                    "In a tougher match, fatigue sets in and exposes an opening on your left flank.",
                    choices = listOf(
                        ch("sst8_a", "تحمّل التعثر وتسجيل خطئك للتصحيح", "Endure the stumble and analyze the opening",
                            "تنهض بعزيمة أصلب وتفهم خطأك.", "You recover with clearer self-awareness.",
                            fx = StoryEffects(healthDelta = -5, smartsDelta = 3, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(9, "نصيحة المعلم", "Master's Tailored Advice",
                    "يقدّم لك المعلم تشو نصيحة دقيقة مبنية على تعثرك الفعلي لا كلاماً عاماً.",
                    "Master Zhou offers specific advice tailored directly to the opening shown in your last bout.",
                    present = listOf("المعلم تشو"),
                    choices = listOf(
                        ch("sst9_a", "تعديل وقفتك فوراً وفق توجيهه", "Adjust your guard immediately per his counsel",
                            "ينغلق الخلل وتستعيد توازنك.", "The flank tightens and your balance returns.",
                            fx = StoryEffects(comprehensionDelta = 4, cultivationProgressDelta = 7))
                    )
                ),
                NodeSpec(10, "الجولة الثانية", "Round Two",
                    "يغيّر خصمك تكتيكه مستهدفاً جانبك الأيسر ظناً منه أن الضعف ما زال قائماً.",
                    "Your next opponent targets your left flank, assuming the earlier opening remains.",
                    choices = listOf(
                        ch("sst10_a", "استغلال توقعه الخاطئ لرد ضربته", "Counter his expected strike with your new guard",
                            "تفاجئ الخصم وتحسم الجولة الثانية بنظافة.", "You surprise him and win Round 2 cleanly.",
                             fx = StoryEffects(jianghuRepDelta = 5, smartsDelta = 2, triggerCombatEncounterId = "enc_school_rival_su"))
                    )
                ),
                NodeSpec(11, "مؤامرة صغيرة", "Petty Tampering",
                    "تلاحظ أن أحد التلاميذ وضع مسحوقاً مهيّجاً في منشفة منافس آخر للتأثير على الترتيب.",
                    "You catch another student slipping irritating powder onto a rival's towel to rig rankings.",
                    choices = listOf(
                        ch("sst11_a", "التدخل وحفظ الدليل سراً لإخبار المعلم", "Stop it and save evidence for Master Zhou",
                            "تحفظ نزاهة المنافسة.", "You protect the trial's fairness.",
                            fx = StoryEffects(karmaDelta = 5, addFlags = listOf("SST_FOILED_CHEAT")))
                    )
                ),
                NodeSpec(12, "كشف الحقيقة", "Truth Revealed",
                    "يُعرض أمر العبث بالترتيب أو يُترك جانباً للتركيز على النهائي.",
                    "Choose whether to present the tampering proof before the finals or keep full focus on your bout.",
                    choices = listOf(
                        ch("sst12_a", "إبلاغ المعلم بالعدل قبل بدء النهائي", "Report the tampering fairly before finals",
                            "يُعاقب الغشاش وترتفع مكانتك الأخلاقية.", "The cheater is disqualified and your integrity shines.",
                            reqFlag = "SST_FOILED_CHEAT",  fx = StoryEffects(localRepDelta = 6, karmaDelta = 4)),
                        ch("sst12_b", "التركيز الكامل على النهائي القادم", "Stay focused strictly on your own final",
                            "تحتفظ بهدوئك الذهني قبل النزال الأخير.", "You keep mental calm for the final bout.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )
                ),
                NodeSpec(13, "النهائي", "The Final Bout",
                    "تواجه «سو» في النهائي أمام المدرسة بأكملها؛ لحظة حسم حقيقية.",
                    "You face gifted Su in the finals before the entire school.",
                    present = listOf("سو", "المعلم تشو", "باي"),
                    choices = listOf(
                        ch("sst13_a", "بذل كل مهارتك وتوازنك في نزال نظيف", "Give everything in a disciplined final clash",
                            "قتال متكافئ يترك أثراً في جميع الحاضرين.", "A fierce, clean clash impresses everyone watching.",
                             fx = StoryEffects(healthDelta = -6, jianghuRepDelta = 8, cultivationProgressDelta = 10, worldMemoryTag = "منافسة المدرسة القتالية الصغيرة", triggerCombatEncounterId = "enc_school_rival_su"))
                    )
                ),
                NodeSpec(14, "النتيجة", "Rankings & Honors",
                    "يعلن المعلم النتائج: تنال مكانة متقدمة وتوصية تدريب أو شرفاً بين التلاميذ.",
                    "Rankings are announced: you earn top standing, a modest prize, and lasting respect.",
                    choices = listOf(
                        ch("sst14_a", "استلام الجائزة المتواضعة والانحناء لزملائك", "Accept the humble prize and bow to your peers",
                            "تُضيف فضة ولقباً قتالياً أولياً.", "Gain silver and an early school honor.",
                            fx = StoryEffects(silverDelta = 40, addTitleId = "title_school_champion", addTitleAr = "نجم المدرسة", addTitleEn = "School Rising Star"))
                    )
                ),
                NodeSpec(15, "ما بعد المنافسة", "Beyond the Courtyard",
                    "تفتح النتيجة لك باب التوصية نحو مدرسة أكبر أو شوارع جيانغهو.",
                    "Your showing opens an introduction toward larger academies and wider Jianghu roads.",
                    choices = listOf(
                        ch("sst15_a", "الانطلاق نحو جيانغهو ممثلاً اسم مدرستك", "Step into Jianghu carrying your small school's spirit",
                            "تُفتح مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, addFlags = listOf("SMALL_SCHOOL_TOURNAMENT_DONE")))
                    )
                )
            )
        ),

        // 8B: SMALL_SCHOOL_CLOSURE (13 nodes)
        buildArc(
            arcId = "SMALL_SCHOOL_CLOSURE",
            backgroundId = "SMALL_SCHOOL_STUDENT",
            titleAr = "المدرسة مهددة بالإغلاق",
            titleEn = "School Threatened with Closure",
            hintAr = "تواجه المدرسة الصغيرة أزمة مالية وضغط استحواذ.",
            hintEn = "Your Small Martial School faces debt and a hostile takeover.",
            specs = listOf(
                NodeSpec(1, "خبر الإغلاق", "News of Closure",
                    "ينتشر الخبر بين التلاميذ: المدرسة مثقلة بدين إيجار وتتعرض لضغط من مدرسة أكبر.",
                    "Word spreads that unpaid rent and pressure from a larger hall threaten to shutter the school.",
                    present = listOf("المعلم تشو"),
                    choices = listOf(
                        ch("ssc1_a", "الالتزام بعدم ترك المدرسة في أزمتها", "Resolve not to abandon the school in crisis",
                            "يقف معك بعض التلاميذ المخلصين.", "Loyal peers rally beside you.",
                            fx = StoryEffects(localRepDelta = 3, personalityShift = mapOf("LOYAL" to 1)))
                    )
                ),
                NodeSpec(2, "اجتماع المعلمين", "Instructors Divided",
                    "يختلف المعلمان في الغرفة: أحدهما يريد البيع، والمعلم تشو يتمسك بالاستقلال.",
                    "The two instructors split: one favors selling out, while Master Zhou fights for independence.",
                    choices = listOf(
                        ch("ssc2_a", "عرض المساعدة في البحث عن حل عملي", "Volunteer to look for practical revenue or records",
                            "يمنحك تشو تفويضاً بالبحث.", "Zhou authorizes your efforts.",
                             fx = StoryEffects(addAllyName = "المعلم تشو", smartsDelta = 2))
                    )
                ),
                NodeSpec(3, "عرض الاستحواذ", "Takeover Offer",
                    "يصل مبعوث «قاعة الرعد» عارضاً ضم التلاميذ مقابل إغلاق اسم المدرسة للأبد.",
                    "An envoy from Thunder Hall offers to absorb students while erasing your school's name forever.",
                    present = listOf("مبعوث قاعة الرعد"),
                    choices = listOf(
                        ch("ssc3_a", "التمسك بهوية المدرسة بهدوء أمام المبعوث", "Stand quietly for your school's identity",
                            "يسجلك المبعوث كعقبة صغيرة.", "The envoy notes your stubbornness.",
                            fx = StoryEffects(jianghuRepDelta = 2, addEnemyName = "مبعوث قاعة الرعد"))
                    )
                ),
                NodeSpec(4, "التلاميذ", "Students Split",
                    "ينقسم التلاميذ بين الرحيل طلباً للأمان والبقاء للدفاع عن المكان.",
                    "Disciples divide between leaving for safer prospects and staying to defend the hall.",
                    choices = listOf(
                        ch("ssc4_a", "تهدئة المترددين بتنظيم حصص عمل مشتركة", "Organize shared chores to keep morale steady",
                            "يبقى عدد كافٍ لتشغيل الساحة.", "Enough students stay to keep the yard running.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = 4))
                    )
                ),
                NodeSpec(5, "مهمة التمويل", "Seeking Funding",
                    "يُطلب منك إقناع تاجر محلي برعاية المدرسة أو كسب فضة من حراسة مؤقتة.",
                    "You are tasked with winning a local sponsor or earning silver via short guard contracts.",
                    choices = listOf(
                        ch("ssc5_a", "تأمين عمل حراسة للمدرسة يدر دخلاً حلالاً", "Secure honest guard contracts for the school",
                            "يتدفق قليل من المال لسد الإيجار العاجل.", "Brings in silver to cover urgent rent.",
                             fx = StoryEffects(silverDelta = 35, merchantRepDelta = 3))
                    )
                ),
                NodeSpec(6, "سجل المدرسة", "Old School Charter",
                    "في خزانة مغبرة تعثر على ميثاق قديم للمدرسة يعطيها حق إعفاء ضريبي تاريخي إن أُثبت.",
                    "In a dusty chest you uncover an old charter granting historic tax relief if verified.",
                    
                    choices = listOf(
                        ch("ssc6_a", "تنظيف الميثاق وفحص أختامه", "Preserve the charter and examine its stamps",
                            "ورقة قانونية حقيقية قد تنقذ المدرسة.", "A real legal document that may save the school.",
                             fx = StoryEffects(smartsDelta = 4, addFlags = listOf("SSC_CHARTER")))
                    )
                ),
                NodeSpec(7, "خصم خارجي", "Intimidation at the Gate",
                    "يأتي أتباع قاعة الرعد لتخويف التلاميذ أمام البوابة وتشويه سمعة المدرسة.",
                    "Thunder Hall thugs loiter by the gate to intimidate younger disciples.",
                    present = listOf("بلطجية قاعة الرعد"),
                    choices = listOf(
                        ch("ssc7_a", "الوقوف بالبوابة ودعوة المارة للشهادة على سلميتكم", "Stand firm and draw neighborhood witnesses",
                            "ينسحب البلطجية حرجاً أمام الجيران.", "The bullies retreat under neighborhood scrutiny.",
                             fx = StoryEffects(localRepDelta = 5, jianghuRepDelta = 4, triggerCombatEncounterId = "enc_thunder_hall_thug"))
                    )
                ),
                NodeSpec(8, "قرار المعلم", "Master's Resolve",
                    "يتشجع المعلم تشو بما قدمته فيقرر مقاومة الإغلاق رسمياً.",
                    "Heartened by your efforts, Master Zhou resolves to fight the takeover formally.",
                    choices = listOf(
                        ch("ssc8_a", "تقديم الميثاق القديم للمعلم", "Present the old charter to Master Zhou",
                            "ترتفع آمال الجميع في البقاء.", "Hope rises across the courtyard.",
                            reqFlag = "SSC_CHARTER", fx = StoryEffects(comprehensionDelta = 3, localRepDelta = 4))
                    )
                ),
                NodeSpec(9, "فرصة الموروث", "A Hidden School Remnant",
                    "يشير السجل إلى لوح تدريبي قديم تحت عمود الساحة لم يُفتح منذ أربعين عاماً.",
                    "The charter hints at an old practice stele buried under the yard pillar forty years ago.",
                    choices = listOf(
                        ch("ssc9_a", "الحفر باحترام مع المعلم لاستخراج اللوح", "Uncover the stele respectfully with Master Zhou",
                            "تظهر نقوش أسلوب قديم متآكل.", "Weathered inscriptions of an older footwork method appear.",
                             fx = StoryEffects(comprehensionDelta = 4, addFlags = listOf("SSC_STELE")))
                    )
                ),
                NodeSpec(10, "اختبار الموروث", "Proving Its Worth",
                    "يجب إثبات أن الأسلوب القديم حقيقي ومفيد خلال استعراض محلي لإقناع الرعاة.",
                    "You must demonstrate the old stele's footwork publicly to convince local sponsors.",
                    choices = listOf(
                        ch("ssc10_a", "أداء الحركة الأساسية بثبات أمام الرعاة", "Perform the stele's footwork cleanly before sponsors",
                            "يُبهر التجار وتتعهد جمعية الحي بدعم المدرسة!", "Sponsors are impressed and pledge neighborhood support!",
                             fx = StoryEffects(merchantRepDelta = 6, localRepDelta = 6, silverDelta = 40))
                    )
                ),
                NodeSpec(11, "نتيجة الإنقاذ", "Fate of the School",
                    "تبقى المدرسة مستقلة بحل متواضع، أو تقبل شراكة تحفظ اسمها من المحو.",
                    "The school survives independently on modest means, preserving its name from erasure.",
                    choices = listOf(
                        ch("ssc11_a", "الاحتفال الهادئ ببقاء الساحة مفتوحة", "Celebrate quietly that the courtyard stays open",
                            "المدرسة باقية واسمك محفور فيها.", "The school survives with your name honored inside.",
                            fx = StoryEffects(worldMemoryTag = "إنقاذ المدرسة القتالية الصغيرة من الإغلاق", addTitleId = "title_hall_pillar", addTitleAr = "عماد المدرسة", addTitleEn = "Pillar of the Hall"))
                    )
                ),
                NodeSpec(12, "مصير التلاميذ", "Fate of the Peers",
                    "يستقر التلاميذ الباقون وتنتشر أخبار وفائك في أحياء البلدة.",
                    "Remaining disciples settle into drills while word of your loyalty spreads.",
                    choices = listOf(
                        ch("ssc12_a", "مشاركة نسخة من ملاحظات اللوح مع باي", "Share notes of the stele with fellow student Bai",
                            "تترسخ صداقتك معه.", "Cements your lifelong friendship with Bai.",
                            fx = StoryEffects(karmaDelta = 4, comprehensionDelta = 2))
                    )
                ),
                NodeSpec(13, "طريق اللاعب", "Your Path Forward",
                    "الآن وقد صمدت المدرسة، تقرر البقاء فترة أو حمل اسمها إلى جيانغهو الأوسع.",
                    "With the school secure, decide to carry its banner outward into wider Jianghu.",
                    choices = listOf(
                        ch("ssc13_a", "حمل اسم المدرسة الصغيرة إلى جيانغهو", "Carry the small school's banner into Jianghu",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 6, addFlags = listOf("SMALL_SCHOOL_CLOSURE_DONE")))
                    )
                )
            )
        )
    )
}
