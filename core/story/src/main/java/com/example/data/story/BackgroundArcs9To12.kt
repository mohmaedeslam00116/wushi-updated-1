package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val backgroundArcs9To12: List<StoryArcDefinition> by lazy {
    listOf(
        // 9A: HERBAL_MOUNTAIN (14 nodes)
        buildArc(
            arcId = "HERBAL_MOUNTAIN",
            backgroundId = "HERBAL_FAMILY",
            titleAr = "جبل الأعشاب والموروث",
            titleEn = "Herb Mountain & Relic Garden",
            hintAr = "تخرج لجمع الأعشاب الجبلية لعائلتك العشابية.",
            hintEn = "Venture up the slopes to gather seasonal herbs for your Herbal Family.",
            specs = listOf(
                NodeSpec(1, "طلب العائلة", "Family Herb Errand",
                    "تطلب منك والدتك جمع عشبة الندى الشائعة من السفح القريب قبل نفاد مخزون الدكان.",
                    "Your mother sends you up the lower ridge to gather dew-leaf herbs before shop stocks run dry.",
                    present = listOf("الأم العشابة"),
                    choices = listOf(
                        ch("hm1_a", "أخذ السلة والسكين الخشبي والانطلاق فجراً", "Pack the herb basket and bamboo knife at dawn",
                            "تنطلق مستعداً ومنتظماً في الجمع.", "You set out prepared with proper tools.",
                             fx = StoryEffects(smartsDelta = 2, healthDelta = 2))
                    )
                ),
                NodeSpec(2, "اختلاف الموسم", "Shifted Season",
                    "عند وصولك، تكتشف أن الأعشاب المعتادة لم تنبت في موعدها وأن التربة أكثر جفافاً من العام الماضي.",
                    "Arriving at the ridge, you find the usual herbs did not sprout on schedule this season.",
                    choices = listOf(
                        ch("hm2_a", "تتبع الرطوبة نحو الظلال الأعلى", "Follow moisture patterns up toward shadier cliffs",
                            "تقرأ علامات النبات وتتحرك بأمان.", "You read soil moisture cues accurately.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(3, "أثر غريب", "Unusual Growth",
                    "على حافة صخرية تلاحظ نباتات خضراء نضرة تنمو وحدها حول صخرة عليها نقش باهت.",
                    "Along a rocky shelf, unusually lush herbs cluster around a faintly carved boulder.",
                    
                    choices = listOf(
                        ch("hm3_a", "تفحص التربة حول الصخرة المنقوشة", "Inspect soil and moss around the carved stone",
                            "تحمل التربة دفئاً طفيفاً غير طبيعي.", "The soil radiates a subtle lingering warmth.",
                             fx = StoryEffects(comprehensionDelta = 3, dantianPurityDelta = 2))
                    )
                ),
                NodeSpec(4, "دليل جامع سابق", "Previous Gatherer's Log",
                    "تحت جذور شجرة جافة تعثر على دفتر جلدي متآكل لجامع أعشاب زار هذه المنطقة قبل سنوات.",
                    "Under dry roots you recover a weathered leather journal from a gatherer years ago.",
                    choices = listOf(
                        ch("hm4_a", "قراءة صفحات الدفتر وحفظ مساراته", "Read the old gatherer's notes and trails",
                            "تشير الملاحظات إلى حديقة قديمة مخفية خلف الشق الصخري.", "Notes point to an old terrace garden beyond the cleft.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("HM_HAS_JOURNAL")))
                    )
                ),
                NodeSpec(5, "التحذير", "Gatherer's Warning",
                    "يصادفك جامع أعشاب مسن عند الشق الصخري ويحذرك من دخول المنحدر الأعمق لانتشار الضباب والأفاعي.",
                    "An elderly herb-picker warns you not to enter the deeper hollow due to mist and vipers.",
                    present = listOf("جامع الأعشاب المسن"),
                    choices = listOf(
                        ch("hm5_a", "الاستفسار منه عن النباتات النادرة وشكر نصيحته", "Thank him and ask gently about rare herbs inside",
                            "تتعلم منه أسلوب طرد الأفاعي بدخان الأرز.", "He shares a cedar-smoke trick to keep vipers back.",
                             fx = StoryEffects(addAllyName = "الجامع المسن", smartsDelta = 2))
                    )
                ),
                NodeSpec(6, "الاختيار", "Turn Back or Press Deeper",
                    "معك ما يكفي دكان العائلة الآن، ويمكنك العودة آمناً أو استكشاف الحديقة المخفية.",
                    "Your basket holds enough for the shop—return safely or follow the hidden terrace clue?",
                    choices = listOf(
                        ch("hm6_a", "المجازفة المحسوبة بدخول الشق الصخري", "Make a careful foray through the cleft",
                            "تتقدم بهدوء متسلحاً بدخان الأرز.", "You slip forward carefully using cedar smoke.",
                             fx = StoryEffects(healthDelta = -3, personalityShift = mapOf("CURIOUS" to 1))),
                        ch("hm6_b", "العودة بما جمعته وتأمين الدكان أولاً ثم التسلل", "Deliver current herbs home before returning lightly",
                            "تؤمن عائلتك أولاً بمسؤولية.", "You secure family stock first responsibly.",
                             fx = StoryEffects(silverDelta = 15, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(7, "الحديقة المهجورة", "The Abandoned Garden",
                    "تعثر على مدرّجات قديمة متضررة تنمو فيها بقايا أعشاب نقية الروح بين الأعشاب البرية.",
                    "You uncover weathered stone terraces where faint spirit-touched herbs survive amid wild weeds.",
                    choices = listOf(
                        ch("hm7_a", "تفريق الأعشاب الضارة برفق حول النبتة السليمة", "Clear choking weeds gently without damaging roots",
                            "تدرك قيمة العناية لا القطف الجائر.", "You learn patient cultivation rather than stripping roots.",
                             fx = StoryEffects(comprehensionDelta = 4, karmaDelta = 3))
                    )
                ),
                NodeSpec(8, "النقش", "The Alchemist's Stone",
                    "تقرأ على حجر الحديقة آثار اسم كيميائي ومزارع قديم زرعها قبل رحيله.",
                    "On the terrace marker you read an old alchemist-cultivator's inscription explaining his beds.",
                    choices = listOf(
                        ch("hm8_a", "تدوين مبادئ التربة والندى من النقش", "Copy the soil and dew principles from the stone",
                            "تزداد معرفتك بالأعشاب الروحية.", "Your herbal alchemy sense deepens.",
                            fx = StoryEffects(comprehensionDelta = 4, smartsDelta = 3, addNoteAr = "مبادئ تربية الأعشاب الروحية من نقش الحديقة.", addNoteEn = "Terrace stone principles for nurturing spirit herbs."))
                    )
                ),
                NodeSpec(9, "بذرة محفوظة", "Preserved Seed & Partial Formula",
                    "داخل جرة فخارية سليمة تعثر على بذرة نادرة وجزء من وصفة كيميائية، لا حبة جاهزة مجانية.",
                    "Inside an intact clay jar you find a rare dormant seed and a partial formula—no free miracle pill.",
                    choices = listOf(
                        ch("hm9_a", "حفظ البذرة والوصفة الناقصة (1/4) بعناية", "Store the dormant seed and formula fragment (1/4)",
                            "تُسجل وصفة عشبية ناقصة وتحتاج لمواد وإكمال لاحق.", "Logged a partial herbal formula needing ingredients and further parts.",
                            fx = StoryEffects(addFragmentManualId = "manual_spirit_dew_pill", addFragmentPart = 1, smartsDelta = 2))
                    )
                ),
                NodeSpec(10, "مورد ناقص", "Missing Reagent",
                    "تحتاج البذرة والوصفة إلى تربة رماد دافئ أو مياه ينبوع نقية يجب جمعها أو شراؤها.",
                    "Reviving the seed or formula requires warm ash loam and spring water you must gather or buy.",
                    choices = listOf(
                        ch("hm10_a", "جمع مياه الينبوع وشراء الرماد الدافئ", "Gather spring water and buy warm ash",
                            "تستوفي الشرط العملي خطوة بخطوة.", "You meet the practical reagent requirement step by step.",
                             fx = StoryEffects(silverDelta = -12, smartsDelta = 2))
                    )
                ),
                NodeSpec(11, "منافس الجمع", "Rival Picker Arrives",
                    "يصل جامع أعشاب طموح من بلدة أخرى بعد أن لاحظ خطاك ويطالب بنصف الحديقة.",
                    "An ambitious herb-hunter from another town tracks your trail and demands half the terrace.",
                    present = listOf("منافس الأعشاب"),
                    choices = listOf(
                        ch("hm11_a", "الوقوف بثبات وإثبات أنك من نظّف المدرّج", "Stand firm and protect the terrace you restored",
                            "تُظهر صلابة رغم أنه ليس قتالاً دامياً.", "You hold your ground firmly without reckless bloodshed.",
                            fx = StoryEffects(jianghuRepDelta = 3, addEnemyName = "منافس الأعشاب", triggerCombatEncounterId = "enc_herb_poacher"))
                    )
                ),
                NodeSpec(12, "قرار المشاركة", "Share or Guard",
                    "يمكنك اقتسام الأعشاب العادية معه مع إبقاء البذرة النادرة سراً، أو رفض المشاركة تماماً.",
                    "Share common herbs while keeping the seed secret, negotiate a trade, or refuse outright.",
                    choices = listOf(
                        ch("hm12_a", "التفاوض على تقاسم الأعشاب الشائعة مقابل صمته", "Offer common herbs in exchange for keeping the site secret",
                            "يغادر راضياً دون أن يعرف بأمر البذرة!", "He leaves satisfied without ever learning about the seed!",
                             fx = StoryEffects(charismaDelta = 4, silverDelta = 15, hiddenRepDelta = 3)),
                        ch("hm12_b", "رفض المساومة وحمل ما جمعته بسرعة", "Refuse sharing and secure your finds immediately",
                            "تحتفظ بكل شيء مع استمرار التنافس.", "Keep all finds while rivalry sharpens.",
                            fx = StoryEffects(silverDelta = 25, personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(13, "أول نتيجة", "First Cultivation of Herbs",
                    "تزرع البذرة في أصيص خاص خلف الدار أو تبيع الأعشاب النقية بربح ممتاز.",
                    "You sprout the seed in a guarded family planter or sell purified herbs for solid silver.",
                    choices = listOf(
                        ch("hm13_a", "إنبات العشبة تدريجياً وتحسين نقاء الجسد", "Nurture the sprout to gently aid body purity",
                            "ينقي الدانتيان بقدر طفيف حقيقي.", "Modestly raises Dantian purity and vitality.",
                             fx = StoryEffects(dantianPurityDelta = 6, healthDelta = 6, addTitleId = "title_herb_warden", addTitleAr = "راعي الجبل", addTitleEn = "Terrace Warden"))
                    )
                ),
                NodeSpec(14, "طريق الكيمياء", "Road to Alchemy & Jianghu",
                    "تفتح أمامك روابط مع الصيادلة ومرتادي الجبال في جيانغهو وعوالم المزارعين.",
                    "This opens lasting ties to alchemists, mountain gatherers, and Jianghu cultivation trails.",
                    choices = listOf(
                        ch("hm14_a", "الدخول إلى جيانغهو باحثاً عن الأعشاب والوصفات", "Enter Jianghu seeking rare herbs and formulas",
                            "تُفتح مرحلة جيانغهو وغابة التشي.", "Jianghu and Chi Forest trails open before you.",
                            fx = StoryEffects(unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 15, worldMemoryTag = "إحياء حديقة الأعشاب الجبلية", addFlags = listOf("HERBAL_MOUNTAIN_DONE")))
                    )
                )
            )
        ),

        // 9B: HERBAL_ACCUSATION (13 nodes)
        buildArc(
            arcId = "HERBAL_ACCUSATION",
            backgroundId = "HERBAL_FAMILY",
            titleAr = "اتهام العائلة بالتسميم",
            titleEn = "Accused of Poisoning",
            hintAr = "يتوعك مريض ثري بعد شراء أعشاب من دكان عائلتك.",
            hintEn = "A wealthy client falls ill after buying herbs from your Herbal Family.",
            specs = listOf(
                NodeSpec(1, "المريض الثري", "The Wealthy Patient",
                    "تبيع عائلتك دفعة أعشاب مهدئة إلى قصر ثري في السوق، ثم يصاب رب البيت بوعكة حادة.",
                    "Your family sells calming herbs to a wealthy household, whose head promptly falls violently ill.",
                    choices = listOf(
                        ch("ha1_a", "الاحتفاظ بهدوئك ومراجعة سجل الشحنة فوراً", "Stay calm and check the batch ledger at once",
                            "تبدأ التحقق قبل انتشار الذعر.", "You verify records before panic spreads.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "الاتهام", "The Accusation",
                    "يصل وكيل القصر غاضباً ويتهم عائلتك علناً ببيع أعشاب فاسدة أو ملوثة بالسم.",
                    "The household steward storms in, publicly accusing your family of selling tainted or poisoned herbs.",
                    present = listOf("وكيل القصر الثري"),
                    choices = listOf(
                        ch("ha2_a", "مطالبته بعينة من الدفعة المستخدمة للفحص", "Request a sample of the brewed batch for inspection",
                            "تُظهر ثقة البريء أمام الحاضرين.", "Displays calm innocence before onlookers.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = 2))
                    )
                ),
                NodeSpec(3, "وقف التجارة", "Trade Suspended",
                    "يعلق مفتش السوق رخصة دكانكم مؤقتاً إلى حين اتضاح السبب، ما يضغط على دخل العائلة.",
                    "The market warden suspends your stall license pending inquiry, squeezing family income.",
                    choices = listOf(
                        ch("ha3_a", "قبول التوقف المؤقت لإثبات حسن النية", "Comply calmly with the suspension to show good faith",
                            "يكسبكم صبراً واحتراماً لدى المفتش.", "Earns patient goodwill from the warden.",
                            fx = StoryEffects(localRepDelta = 3, silverDelta = -10))
                    )
                ),
                NodeSpec(4, "فحص البضاعة", "Inspecting Stock",
                    "تفحص جرار الأعشاب المتبقية في مخزن العائلة واحدة تلو الأخرى.",
                    "You examine every remaining herb jar in your family's storehouse one by one.",
                    choices = listOf(
                        ch("ha4_a", "تذوق ولمس الجذور بحثاً عن أي تلوث", "Test stems and roots carefully for contamination",
                            "تثبت أن مخزون العائلة نظيف تماماً!", "Proves your storehouse stock is completely clean!",
                             fx = StoryEffects(smartsDelta = 4, addFlags = listOf("HA_STOCK_CLEAN")))
                    )
                ),
                NodeSpec(5, "مورد مستبدل", "Swapped Parcel",
                    "عند مقارنة غلاف العينة المرجعة بأختامكم، تلاحظ أن إحدى العبوات استُبدلت بعد خروجها من المتجر.",
                    "Comparing the returned wrapper to your seals reveals a parcel was swapped after leaving your shop.",
                    
                    choices = listOf(
                        ch("ha5_a", "حفظ الغلاف المختلف ومقارنة عقده الخيطية", "Preserve the mismatched wrapper and knot pattern",
                            "دليل مادي على تلاعب طرف ثالث!", "Physical proof of third-party tampering!",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("HA_SWAPPED_WRAPPER")))
                    )
                ),
                NodeSpec(6, "الشاهد", "The Delivery Hand",
                    "تعلم أن صبي التوصيل توقف في زقاق، لكنه يخشى التحدث لأن بلطجياً يهدده.",
                    "A delivery boy knows who approached his cart in the alley, yet fears losing his livelihood.",
                    present = listOf("صبي التوصيل"),
                    choices = listOf(
                        ch("ha6_a", "طمأنته ودفع أجر حماية بسيط لأسرته", "Reassure him and offer modest protection pay",
                            "يخبرك عن رجل دفع له مقابل ترك السلة لحظة.", "He admits a man paid him to step away briefly.",
                             fx = StoryEffects(silverDelta = -10, addFlags = listOf("HA_WITNESS")))
                    )
                ),
                NodeSpec(7, "طلب المساعدة", "Seeking Neutral Expertise",
                    "يمكنك الاستعانة بشيخ عشابين محايد أو مسؤول السوق لفحص الفارق بين العشبتين.",
                    "Ask a respected neutral herbalist or market officer to certify the botanical mismatch.",
                    choices = listOf(
                        ch("ha7_a", "دعوة كبير الصيادلة المحايد لمعاينة العينة", "Invite the neutral guild apothecary to verify",
                            "يشهد بأن العينة الملوثة ليست من صنف عائلتك!", "He certifies the tainted batch came from another region!",
                             fx = StoryEffects(merchantRepDelta = 6, localRepDelta = 5))
                    )
                ),
                NodeSpec(8, "الدليل", "Follow the Profit",
                    "بربط الشهادة والأختام يظهر اسم دكان منافس استفاد فوراً من إغلاق متجركم.",
                    "Cross-checking testimony reveals a rival herb shop that immediately seized your clients.",
                    choices = listOf(
                        ch("ha8_a", "جمع عقود التوريد الجديدة لإثبات الدافع", "Gather proof of the rival's sudden client grab",
                            "تكتمل الصورة أمامك بوضوح.", "The motive and culprit become unmistakable.",
                            fx = StoryEffects(smartsDelta = 3, addEnemyName = "ورشة المنافس الغاش"))
                    )
                ),
                NodeSpec(9, "الضغط", "Backroom Pressure",
                    "يرسل المنافس وسيطاً يعرض إعادة الرخصة ودفع تعويض سري إذا أقفلت التحقيق.",
                    "The rival sends an intermediary offering to drop the dispute quietly if you stop investigating.",
                    present = listOf("وسيط المنافس"),
                    choices = listOf(
                        ch("ha9_a", "رفض الصفقة المشبوهة والتمسك ببراءة الاسم", "Refuse the hush deal and defend family honor",
                            "تختار الطريق الصعب النظيف.", "You choose the harder, clean path.",
                            fx = StoryEffects(karmaDelta = 5, personalityShift = mapOf("LOYAL" to 1), triggerCombatEncounterId = "enc_guild_enforcer")),
                        ch("ha9_b", "المطالبة باعتراف وتراجع علني دون فضيحة كبرى", "Demand a public retraction and fair restitution",
                            "تضغط عليه بدهاء تجاري.", "You press him with sharp commercial leverage.",
                             fx = StoryEffects(charismaDelta = 3, silverDelta = 25))
                    )
                ),
                NodeSpec(10, "المواجهة الاجتماعية", "Public Hearing",
                    "في مجلس السوق أمام القاضي التجاري ووكيل القصر، تعرض شهادة الصيدلي المحايد وغلاف العبوة.",
                    "At the market hearing before the warden and steward, you present the apothecary's ruling and wrapper.",
                    choices = listOf(
                        ch("ha10_a", "تقديم الأدلة بهدوء وإثبات براءة العائلة", "Present all proof calmly and clear your family",
                            "تُرفع التهمة وتعود رخصة الدكان وسط تصفيق التجار!", "Charges are dismissed and your stall reopens to applause!",
                             fx = StoryEffects(localRepDelta = 10, merchantRepDelta = 10, worldMemoryTag = "تبرئة عائلة الأعشاب في مجلس السوق"))
                    )
                ),
                NodeSpec(11, "النتيجة", "Verdict & Recovery",
                    "يعود المرض الثري للشفاء بعشبة عائلتك الصحيحة ويقدّم اعتذاراً رسمياً.",
                    "The wealthy client recovers with your genuine herbs and offers formal restitution.",
                    choices = listOf(
                        ch("ha11_a", "قبول الاعتذار والتعويض المالي بكرامة", "Accept formal restitution graciously",
                            "تعوّض خسائرك وتكسب زبوناً نافذاً.", "Covers losses and wins an influential patron.",
                            fx = StoryEffects(silverDelta = 65, addAllyName = "القصر الثري"))
                    )
                ),
                NodeSpec(12, "أثر السمعة", "Reputation Shift",
                    "تنخفض أسعار الموردين لك وتطلب عدة متاجر شهادة جودتك.",
                    "Suppliers offer fairer rates and fellow shops trust your quality seal.",
                    choices = listOf(
                        ch("ha12_a", "توسيع شبكة التجارة المحلية", "Expand your trusted herb supply network",
                            "تحصل على لقب يليق بنزاهتك.", "Earn a title honoring integrity.",
                            fx = StoryEffects(addTitleId = "title_pure_herbalist", addTitleAr = "نقي الأعشاب", addTitleEn = "Pure Herbalist"))
                    )
                ),
                NodeSpec(13, "طريق جديد", "Alchemists' Horizon",
                    "تفتح البراءة علاقة مباشرة مع دائرة كيميائيين في جيانغهو، مع بقاء عداوة الورشة المنافسة.",
                    "Clearing your name opens doors to Jianghu alchemists while the rival shop nurses a grudge.",
                    choices = listOf(
                        ch("ha13_a", "العبور إلى جيانغهو بسمعة تجارية نظيفة", "Enter Jianghu with a trusted herbalist name",
                            "تُفتح مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, merchantRepDelta = 6, addFlags = listOf("HERBAL_ACCUSATION_DONE")))
                    )
                )
            )
        ),

        // 10A: BORDER_BEASTS (14 nodes)
        buildArc(
            arcId = "BORDER_BEASTS",
            backgroundId = "BORDER_VILLAGE",
            titleAr = "هجرة الوحوش والحامية",
            titleEn = "Beast Migration & The Garrison",
            hintAr = "تظهر آثار مخلوقات غير معتادة قرب القرية الحدودية.",
            hintEn = "Unusual beast tracks appear near your Border Village.",
            specs = listOf(
                NodeSpec(1, "علامات على الطريق", "Tracks on the Trail",
                    "عند حافة الغابة الشمالية تلاحظ آثار مخالب عميقة وأغصاناً مكسورة تقترب من سور القرية.",
                    "Along the northern tree line you spot deep claw tracks and snapped brush nearing village fences.",
                    choices = listOf(
                        ch("bb1_a", "قياس الأثر وتقدير اتجاه الحركة", "Study the tracks and estimate their direction",
                            "تلاحظ أنها قطعان هاربة وليست صياداً واحداً.", "They look like fleeing packs, not a lone predator.",
                             fx = StoryEffects(smartsDelta = 3, localRepDelta = 2))
                    )
                ),
                NodeSpec(2, "تحذير الحارس", "Border Guard's Warning",
                    "يؤكد حارس الحدود «ليانغ» أن حركة الوحوش مضطربة غير طبيعية هذا الشهر.",
                    "Border guard Liang confirms beast movement across the frontier is unusually agitated.",
                    present = listOf("الحارس ليانغ"),
                    choices = listOf(
                        ch("bb2_a", "نقل خبر الأثر للحارس وتنسيق المراقبة", "Share your track findings and coordinate watch",
                            "يثق بك الحارس فوراً.", "Liang trusts your frontier instincts.",
                             fx = StoryEffects(addAllyName = "الحارس ليانغ", localRepDelta = 3))
                    )
                ),
                NodeSpec(3, "اجتماع القرية", "Village Council",
                    "ينقسم أهل القرية بين التمسك بالبيوت والمحاصيل أو تجهيز عربات الرحيل.",
                    "Villagers argue in the square between staying by their homes and preparing wagons to evacuate.",
                    choices = listOf(
                        ch("bb3_a", "اقتراح خطة طوارئ وسطية دون إثارة الذعر", "Propose calm evacuation prep without panic",
                            "يبدأ العقلاء بحزم الضروريات بهدوء.", "Cooler heads begin packing essentials quietly.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = 4))
                    )
                ),
                NodeSpec(4, "طلب الإمداد", "Garrison Supply Request",
                    "تطلب الحامية الحدودية طعاماً وأعشاب جروح وأدلاء يعرفون الشعاب المحيطة.",
                    "The small frontier garrison requests rations, wound herbs, and scouts who know the ridges.",
                    choices = listOf(
                        ch("bb4_a", "التطوع بنقل المؤونة إلى برج الحامية", "Volunteer to carry supplies to the garrison",
                            "تحصل على شكر الحامية ومكافأة متواضعة.", "Earn garrison thanks and modest coin.",
                             fx = StoryEffects(silverDelta = 20, localRepDelta = 4, healthDelta = -2))
                    )
                ),
                NodeSpec(5, "الطريق القديم", "The Old Smuggler Trail",
                    "تعرف ممراً جانبياً محجوباً بالصخور لا تسلكه القوافل وقد ينفع في الإخلاء أو الالتفاف.",
                    "You know an overgrown side trail behind boulders unseen from the main road—ideal for escape or flanking.",
                    choices = listOf(
                        ch("bb5_a", "تفقد الممر وتحديد علامات أمانه", "Check the hidden trail and mark safe turns",
                            "تُعدّ طريق نجاة موثوقاً لأهل القرية.", "Secures a reliable escape route for villagers.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("BB_SAFE_TRAIL")))
                    )
                ),
                NodeSpec(6, "غياب الحارس", "Missing Scout",
                    "يخرج الحارس ليانغ لفحص الوادي الشرقي ولا يعود قبل حلول الغسق.",
                    "Guard Liang heads out to check the eastern ravine and fails to return by dusk.",
                    choices = listOf(
                        ch("bb6_a", "تنظيم الاستعداد للخروج بحثاً عنه أو تأمين البوابة", "Ready lanterns and assess the situation",
                            "الوقت يضيق والقرار صعب.", "Time narrows and the choice grows urgent.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(7, "البحث", "Search or Defend",
                    "يمكنك الخروج عبر الطريق القديم للبحث عن ليانغ، أو البقاء لتنظيم دفاع القرية.",
                    "Head out on the side trail to find Liang, or stay to brace the village barricades?",
                    choices = listOf(
                        ch("bb7_a", "البحث عن الحارس ليانغ عبر الممر الخفي", "Search for Liang along the hidden trail",
                            "تجده مصاب الساق وتعيده قبل أن تطبق الظلمة!", "You find him injured and bring him back before dark!",
                             fx = StoryEffects(healthDelta = -4, karmaDelta = 6, localRepDelta = 6, addFlags = listOf("BB_RESCUED_LIANG"))),
                        ch("bb7_b", "البقاء وتقوية أسوار الخشب لأهل القرية", "Stay and reinforce the village palisade",
                            "تتأمن البيوت بينما يعود ليانغ متأخراً مجهداً.", "Homes are braced while Liang staggers back exhausted.",
                             fx = StoryEffects(localRepDelta = 4, healthDelta = -2))
                    )
                ),
                NodeSpec(8, "الحقيقة", "Why Beasts Flee",
                    "يتضح من جراح المخلوقات الفارة أنها تفر من اضطراب طاقة أو معركة وحوش أعمق في الجبال.",
                    "Examining fleeing beasts reveals they are running from an energy disturbance deeper in the wilds.",
                    choices = listOf(
                        ch("bb8_a", "استنتاج أن الخطر مؤقت ما دام الدافع بعيداً", "Deduce the stampede will pass if deflected cleanly",
                            "تتحسن قراءتك لطبيعة المناطق الخطرة.", "Improves your frontier judgment.",
                            fx = StoryEffects(comprehensionDelta = 4, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 10))
                    )
                ),
                NodeSpec(9, "قرار الإخلاء", "Evacuation Choice",
                    "تختار الآن بين قيادة الضعفاء نحو الممر الآمن أو مساعدة الحامية في صد الطليعة.",
                    "Choose whether to guide elders along the safe trail or stand beside the garrison at the gate.",
                    choices = listOf(
                        ch("bb9_a", "قيادة كبار السن والأطفال عبر الممر الخفي", "Lead elders and children safely along the hidden trail",
                            "تنجو الأرواح دون فوضى.", "Lives are saved without panic.",
                             fx = StoryEffects(karmaDelta = 8, localRepDelta = 8, personalityShift = mapOf("MERCIFUL" to 2))),
                        ch("bb9_b", "دعم الحامية على المتراس الأمامي", "Stand with the garrison on the forward barricade",
                            "تحفظ القرية بقوة الذراع وتكسب تقدير الجنود.", "Hold the line and earn soldiers' respect.",
                             fx = StoryEffects(healthDelta = -6, jianghuRepDelta = 6))
                    )
                ),
                NodeSpec(10, "صراع المصالح", "Stubborn Homes",
                    "يرفض بعض المزارعين ترك مواشيهم، بينما يصر الحراس على الإخلاء السريع.",
                    "Several farmers refuse to abandon livestock while guards demand swift withdrawal.",
                    choices = listOf(
                        ch("bb10_a", "إيجاد حل وسط لحشد المواشي في حظيرة السور", "Compromise by herding livestock into the inner wall pen",
                            "تهدئ الخلاف وتكسب تعاون الجميع.", "Defuses the standoff and unites everyone.",
                             fx = StoryEffects(charismaDelta = 4, localRepDelta = 4))
                    )
                ),
                NodeSpec(11, "الموجة الأولى", "The First Wave",
                    "تصل موجة ذئاب برية وغزلان مذعورة إلى أطراف القرية؛ يظهر هنا أثر استعدادكم السابق.",
                    "A rushing wave of wild beasts hits the outer fences; your preparation decides the cost.",
                    choices = listOf(
                        ch("bb11_a", "إشعال المشاعل وإصدار الضجيج لتوجيه القطيع بعيداً", "Raise fire-brands and noise to steer the pack clear",
                            "ينحرف معظم القطيع عن البيوت بسلام!", "Most of the pack veers past the homes safely!",
                             fx = StoryEffects(healthDelta = -4, localRepDelta = 6, worldMemoryTag = "حماية القرية الحدودية أثناء هجرة الوحوش", triggerCombatEncounterId = "enc_frontier_wolf_alpha"))
                    )
                ),
                NodeSpec(12, "الوصول إلى الحامية", "Garrison Gratitude",
                    "يمر الخطر؛ يثني قائد الحامية على يقظتك ويمنحك وثيقة مرور حرة وفضة.",
                    "Danger passes; the garrison captain commends your grit with silver and a frontier pass.",
                    choices = listOf(
                        ch("bb12_a", "استلام وثيقة المرور وتحية القائد", "Accept the frontier pass and salute",
                            "تكسب تقديراً رسمياً في الحدود.", "Earn formal frontier recognition.",
                            fx = StoryEffects(silverDelta = 40, jianghuRepDelta = 5, addTitleId = "title_border_watcher", addTitleAr = "حارس الحدود", addTitleEn = "Border Watcher"))
                    )
                ),
                NodeSpec(13, "مكافأة أو خسارة", "Village Recovery",
                    "تتفقد الأضرار الطفيفة وتودّع أهل القرية الذين يرونك الآن سندهم الأول.",
                    "You inspect minor repairs and bid villagers farewell as their trusted protector.",
                    choices = listOf(
                        ch("bb13_a", "تقديم جزء من الزاد لأكثر الأسر تضرراً", "Share provisions with the hardest-hit households",
                            "تترك محبة خالصة في قلوب أهل القرية.", "Leaves genuine warmth among the villagers.",
                            fx = StoryEffects(karmaDelta = 5, localRepDelta = 5))
                    )
                ),
                NodeSpec(14, "طريق الحدود", "Road Beyond the Frontier",
                    "تفتح لك القرية ووثيقة الحامية طريق مستكشف أو مقاتل في جيانغهو ومناطق التشي المبكرة.",
                    "With the frontier pass, roads into Jianghu and Chi Forest open cleanly before you.",
                    choices = listOf(
                        ch("bb14_a", "السير عبر البوابة الشمالية نحو جيانغهو", "Ride beyond the frontier gate into Jianghu",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 15, addFlags = listOf("BORDER_BEASTS_DONE")))
                    )
                )
            )
        ),

        // 10B: BORDER_TOWER (13 nodes)
        buildArc(
            arcId = "BORDER_TOWER",
            backgroundId = "BORDER_VILLAGE",
            titleAr = "برج المراقبة المهجور",
            titleEn = "The Abandoned Watchtower",
            hintAr = "تلاحظ ضوءاً ليلياً أعلى البرج المهجور قرب القرية الحدودية.",
            hintEn = "Spot a midnight light atop the ruined watchtower from your Border Village.",
            specs = listOf(
                NodeSpec(1, "الضوء الليلي", "Light in the Ruin",
                    "في ليلة صافية ترى وميض نار خافتاً أعلى برج مراقبة حجري مهجور منذ عشرين عاماً.",
                    "On a clear night you spot a faint lantern glow atop a watchtower abandoned twenty years ago.",
                    choices = listOf(
                        ch("bt1_a", "تثبيت الموقع في ذهنك لمتابعته نهاراً", "Mark the tower angle to scout in daylight",
                            "تتهيأ لاستكشاف آمن.", "You prepare for a careful daylight check.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "قصة البرج", "Conflicting Tales",
                    "عند سؤال الشيوخ تسمع روايتين: أحدهم يقول أُغلق بسبب وباء قديم، وآخر يهمس بوجود إشارات لصوص.",
                    "Elders give conflicting tales: one blames an old plague, another whispers of smugglers' beacons.",
                    choices = listOf(
                        ch("bt2_a", "مقارنة الروايات مع عجوز الحامية", "Cross-check tales with the retired garrison clerk",
                            "يروي أن الحراس تركوه على عجل دون نهبه.", "He says watchmen left in haste without clearing records.",
                             fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(3, "المفتاح", "The Rusty Key",
                    "تعثر في صندوق قديم لدى عائلتك أو لدى الكاتب المتقاعد على مفتاح حديدي يحمل رقم البرج.",
                    "From the clerk's scrap box you obtain a heavy iron key stamped with the tower's mark.",
                    choices = listOf(
                        ch("bt3_a", "تنظيف المفتاح والاستعداد للصعود", "Clean the iron key and ready your climb",
                            "أصبحت تملك وسيلة دخول رسمية.", "You hold proper access to the stone door.",
                             fx = StoryEffects(addFlags = listOf("BT_HAS_KEY")))
                    )
                ),
                NodeSpec(4, "دخول البرج", "Entering the Tower",
                    "تفتح الباب الحديدي وتدخل الدور الأرضي فترى آثار أحذية حديثة ورماد نار لم يبرد تماماً.",
                    "Unlocking the iron door reveals fresh bootprints and hearth ashes barely cold.",
                    
                    choices = listOf(
                        ch("bt4_a", "التحرك ببطء وصمت نحو الدرج الحلزوني", "Move silently toward the spiral stairs",
                            "تتفادى إحداث ضوضاء وتتفحص الجدران.", "Avoids noise while scanning the stonework.",
                             fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(5, "السجل العسكري", "Garrison Watch Log",
                    "على رف مائل تعثر على سجل الحامية الأخير يشير إلى مراقبة «عبور غير مرخص» عبر الوادي.",
                    "On a tilted shelf lies the old watch log tracking 'unmarked crossings' through the northern ravine.",
                    choices = listOf(
                        ch("bt5_a", "أخذ الصفحات السليمة لفهم مهمة البرج", "Salvage the intact pages to learn the tower's purpose",
                            "تدرك أهمية موقع البرج الاستراتيجية.", "You understand the tower's forgotten strategic role.",
                            fx = StoryEffects(smartsDelta = 3, addNoteAr = "سجل البرج: مراقبة معبر جبلي مخفي.", addNoteEn = "Tower log: watched a hidden mountain crossing."))
                    )
                ),
                NodeSpec(6, "الإشارة", "Beacon Code",
                    "أعلى السطح تكتشف مرآة نحاسية وفانوساً ثلاثي الألوان يرسل إشارة إلى قمة أبعد.",
                    "At the roof you find a brass mirror and three-color lantern built to signal a far ridge.",
                    choices = listOf(
                        ch("bt6_a", "دراسة اتجاه المرآة بدقة", "Read the mirror's alignment carefully",
                            "تحدد القمة المقابلة التي تتلقى الإشارة.", "Pinpoints the distant ridge receiving the signal.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("BT_DECODED_SIGNAL")))
                    )
                ),
                NodeSpec(7, "الزائر", "Another Visitor",
                    "تسمع خطوات تصعد السلم؛ يدخل رجل ملثم يبحث على عجل تحت الألواح الخشبية.",
                    "Footsteps climb the stairs; a cloaked traveler rushes in searching beneath floorboards.",
                    present = listOf("الزائر الملثم"),
                    choices = listOf(
                        ch("bt7_a", "مراقبته أولاً من الظل قبل الكشف عن نفسك", "Observe him from cover before showing yourself",
                            "تتأكد أنه أعزل أو مسلح وتفهم غرضه.", "Checks his intent before committing.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(8, "الاتفاق أو الخصومة", "Cooperate or Hide Intel",
                    "تلتقي نظراتكما؛ يدعي أنه يبحث عن تذكار أخيه المفقود. هل تتعاون أم تخفي ما وجدته؟",
                    "Eyes meet; he claims to seek a missing brother's keepsake. Cooperate or guard your findings?",
                    present = listOf("الزائر الملثم"),
                    choices = listOf(
                        ch("bt8_a", "تبادل معلومات محدودة بحذر", "Trade carefully limited information",
                            "يريك خريطة أولية لوادي الأشباح مقابل كتم أمره.", "He shares a rough map mark for Ghost Valley.",
                             fx = StoryEffects(zoneProgressId = "GHOST_VALLEY", zoneProgressDelta = 10, addAllyName = "الزائر الملثم")),
                        ch("bt8_b", "إخفاء السجل والتمسك بالبرج وحدك", "Conceal the log and stand your ground",
                            "ينسحب الزائر بحذر وتحتفظ بكل الأسرار.", "He withdraws warily, leaving secrets solely yours.",
                            fx = StoryEffects(hiddenRepDelta = 4, addEnemyName = "الزائر الملثم", triggerCombatEncounterId = "enc_tower_intruder"))
                    )
                ),
                NodeSpec(9, "الطابق المغلق", "The Sealed Chamber",
                    "تجد باباً داخلياً منخفضاً في السرداب لم يُفتح بعد ويحتاج مفتاح البرج مع إشارة الحامية.",
                    "Beneath the stairs lies a low inner hatch requiring both the tower key and latch puzzle.",
                    choices = listOf(
                        ch("bt9_a", "فتح الطابق الداخلي باستخدام المفتاح والرمز", "Unlock the lower chamber with key and latch",
                            "ينفتح سرداب بارد ساكن.", "A cold, undisturbed chamber opens.",
                             fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(10, "الختم", "Cultivator's Seal",
                    "على صندوق حجري تجد بقايا ختم روحي باهت تركه مزارع راقب الحدود قبل عقود.",
                    "On a stone coffer rests a faded spiritual seal left by a wandering cultivator decades past.",
                    choices = listOf(
                        ch("bt10_a", "لمس الختم بحذر واستشعار أثره الروحي", "Touch the faded seal carefully to sense its nature",
                            "يترك أثراً أولياً على وعيك الروحي.", "Leaves a faint imprint awakening soul awareness.",
                            fx = StoryEffects(soulProgressDelta = 8, unlockSoulCultivation = true, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(11, "رسالة الحارس", "Final Watch Message",
                    "بجانب الختم رسالة تحذر من تحركات في الجبال الشمالية وتأمر بإبلاغ القوة الموثوقة.",
                    "Beside the seal lies a warning note about northern ridge movement urging notice to trusted defenders.",
                    choices = listOf(
                        ch("bt11_a", "حفظ الرسالة التحذيرية وأخذ الحجر الروحي التالف", "Take the warning letter and chipped spirit stone",
                            "تغنم حجراً روحياً واحداً وبصيرة واضحة.", "Gain 1 spirit stone and clear warning.",
                            fx = StoryEffects(spiritStonesDelta = 1, addNoteAr = "رسالة تحذير من خطر لم ينتهِ في الشمال.", addNoteEn = "Watchman's warning of unfinished northern peril."))
                    )
                ),
                NodeSpec(12, "نقل المعلومة", "Report or Keep Secret",
                    "عند نزولك، تقرر إبلاغ قائد الحامية والقرية بالخطر أم حفظ السر لنفسك.",
                    "Descending, decide whether to alert the garrison captain and village or guard the secret yourself.",
                    choices = listOf(
                        ch("bt12_a", "إبلاغ الحامية والقرية بشرف", "Alert the garrison and village elders",
                            "تعزز دفاعات الحدود وتنال لقباً مرموقاً.", "Strengthens frontier watch and earns a title.",
                             fx = StoryEffects(localRepDelta = 8, jianghuRepDelta = 4, addTitleId = "title_tower_scout", addTitleAr = "عين البرج", addTitleEn = "Eye of the Watchtower")),
                        ch("bt12_b", "الاحتفاظ بالسر لمتابعة مساره في جيانغهو", "Keep the secret to pursue its trail in Jianghu",
                            "تزيد سمعتك المخفية.", "Raises your hidden reputation.",
                            fx = StoryEffects(hiddenRepDelta = 6))
                    )
                ),
                NodeSpec(13, "أثر البرج", "Beyond the Watchtower",
                    "يفتح البرج مسار استكشاف حدودي طويل ويربطك بجيانغهو والمناطق الغامضة.",
                    "The watchtower's secrets open new frontier leads into Jianghu and spirit lands.",
                    choices = listOf(
                        ch("bt13_a", "الرحيل نحو جيانغهو على أثر البرج", "Head into Jianghu following the tower's trail",
                            "تُفتح مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 12, worldMemoryTag = "كشف لغز برج المراقبة المهجور", addFlags = listOf("BORDER_TOWER_DONE")))
                    )
                )
            )
        ),

        // 11A: WANDERING_SWORD (14 nodes)
        buildArc(
            arcId = "WANDERING_SWORD",
            backgroundId = "WANDERING_SWORDSMAN",
            titleAr = "دروس المبارز المتجول",
            titleEn = "Lessons of the Wandering Blade",
            hintAr = "تلتقي مبارزاً متجولاً بلا انتماء كـ«تلميذ المبارز المتجول».",
            hintEn = "Meet an unaffiliated swordsman as a Wandering Blade Apprentice.",
            specs = listOf(
                NodeSpec(1, "اللقاء الأول", "First Meeting",
                    "على حافة طريق ترابي تلتقي مبارزاً صامتاً يحمل سيفاً مغطى بالكتان دون شعار مدرسة.",
                    "On a dusty crossroad you meet a quiet swordsman carrying a linen-wrapped blade with no school crest.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws1_a", "إلقاء التحية بأدب وعرض مشاركة الظل", "Greet him politely and offer shared shade",
                            "يرد التحية بإيماءة مقتضبة.", "He returns a curt, observant nod.",
                             fx = StoryEffects(charismaDelta = 2))
                    )
                ),
                NodeSpec(2, "العمل مقابل الصحبة", "Work for Company",
                    "يسمح لك بمرافقته مقابل إشعال النار وإعداد الزاد والعناية بالبغلة، لا مقابل تعليم فوري.",
                    "He lets you travel along in return for tending fire, rations, and chores—no free sword lessons.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws2_a", "القيام بالخدمة بصمت دون إلحاح على التدريب", "Do the chores quietly without begging for moves",
                            "يعجبه صبرك وعدم تذمرك.", "He appreciates your patience and lack of whining.",
                             fx = StoryEffects(healthDelta = 3, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(3, "أول مبدأ", "First Principle: Distance",
                    "بعد أيام، يلتقط غصناً ويشرح مبدأً واحداً عن «المسافة والتوقيت» لا تقنية كاملة.",
                    "Days later he picks up a twig to show one principle of distance and timing—never a complete style.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws3_a", "حفظ خطوة المسافة والتدرب عليها لساعات", "Drill the spacing step earnestly",
                            "تلتقط بذرة الإحساس بالمسافة.", "You grasp a genuine seed of sword spacing.",
                             fx = StoryEffects(comprehensionDelta = 4, cultivationProgressDelta = 6))
                    )
                ),
                NodeSpec(4, "خطأ اللاعب", "Stumble & Correction",
                    "عند تجربتك تندفع بجسدك قبل قدمك فتفقد توازنك؛ يشرح السبب في جملتين حاسمتين.",
                    "When trying it, you lunge with your torso before your heel settles; he pinpoints the error in two crisp lines.",
                    choices = listOf(
                        ch("ws4_a", "إعادة التمرين ببطء لتصحيح مركز الثقل", "Repeat slowly to fix your center of gravity",
                            "تتعلم من الخطأ أسرع من ألف مديح.", "You grow faster from correction than praise.",
                            fx = StoryEffects(smartsDelta = 3, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(5, "خصم على الطريق", "An Old Acquaintance on the Road",
                    "في معبر نهري يعترض مقاتلٌ محلي عابس يعرف شين من نزاع قديم.",
                    "At a river ford a scowling local fighter blocks the path, recognizing Shen from years back.",
                    present = listOf("المبارز شين", "المقاتل الغاضب"),
                    choices = listOf(
                        ch("ws5_a", "التنحي جانباً والبقاء يقظاً لخطوات شين", "Step back cleanly while watching Shen's poise",
                            "تحفظ سلامتك وتتعلم من هدوئه.", "Stay safe while observing his calm.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(6, "رفض القتال", "Refusing the Duel",
                    "يرفض شين القتال ويضع سيفه خلف ظهره لأسباب يرفض كشفها رغم الإهانة.",
                    "Shen refuses to draw and turns away despite taunts, keeping his reasons locked inside.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws6_a", "الثقة بحكمته واللحاق به بصمت", "Trust his restraint and follow quietly",
                            "يدرك شين أنك لا تقدّس العنف الأعمى.", "Shen sees you do not confuse bravado with strength.",
                            fx = StoryEffects(karmaDelta = 3, addFlags = listOf("WS_TRUSTED_SHEN"), personalityShift = mapOf("PATIENT" to 1))),
                        ch("ws6_b", "التساؤل في نفسك إن كان يخفي عجزاً", "Wonder silently if he is hiding an old injury",
                            "تزداد يقظتك النقدية.", "Your critical caution deepens.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("SUSPICIOUS" to 1)))
                    )
                ),
                NodeSpec(7, "سجل قديم", "Echo of a Fallen Sword Hall",
                    "عند خرائب معبد قديم تعثر على لوح حجري يشير إلى مدرسة سيف اندثرت منذ جيلين.",
                    "At a mossy shrine you spot a cracked stone plaque naming a sword hall vanished two generations ago.",
                    choices = listOf(
                        ch("ws7_a", "نسخ اسم المدرسة المندثرة في دفترك", "Note the vanished sword school's name",
                            "خيط تاريخي قد يفسر أسلوب شين.", "A historical thread tied to Shen's past.",
                             fx = StoryEffects(smartsDelta = 3, addNoteAr = "مدرسة سيف مندثر: نصل الغيم الهادئ.", addNoteEn = "Vanished Sword Hall: Quiet Cloud Blade."))
                    )
                ),
                NodeSpec(8, "تدريب منفرد", "Solo Practice",
                    "يتركك شين يوماً كاملاً أمام شلال صغير لتثبت لنفسك قبل أن تثبت له فهمك للتوقيت.",
                    "Shen leaves you alone by a stream for a full day to prove your grasp of timing.",
                    choices = listOf(
                        ch("ws8_a", "التركيز على توقيت سقوط قطرات الماء وضربة السيف الخشبي", "Time your wooden blade swings to falling water",
                            "ترتفع دقتك واستقرارك الذهني.", "Sharpens precision and mental steadiness.",
                             fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 8))
                    )
                ),
                NodeSpec(9, "اختبار الطريق", "Road Ambush Test",
                    "يحاول لصوص طريق نهب البغلة؛ يجب أن تحمي نفسك باستخدام المبدأ وحده دون مساعدة شين.",
                    "Footpads try looting your pack mule; defend yourself using the spacing principle alone.",
                    choices = listOf(
                        ch("ws9_a", "تطبيق قاعدة المسافة لإرباك المهاجم ودفعه عنك", "Use distance control to off-balance and repel them",
                            "تنجو بمهارة وتصمد بجرح طفيف.", "You fend them off cleanly with minor scrapes.",
                             fx = StoryEffects(healthDelta = -4, jianghuRepDelta = 5, smartsDelta = 2, triggerCombatEncounterId = "enc_road_footpad"))
                    )
                ),
                NodeSpec(10, "ماضي المبارز", "Whispers of Shen's Past",
                    "يهمس صاحب نُزل مسن بأن شين رفض قتل وريث بريء في ثأر مدرسة فهجر عالم السيوف.",
                    "An old innkeeper whispers that Shen once refused an order to slay an innocent heir and walked away from his hall.",
                    present = listOf("صاحب النُزل"),
                    choices = listOf(
                        ch("ws10_a", "حفظ القصة بقلب متفهم دون مواجهته بها", "Hold the story quietly with quiet respect",
                            "تفهم الآن سبب رفضه للقتال التافه.", "Now his refusal of petty duels makes full sense.",
                             fx = StoryEffects(karmaDelta = 4, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(11, "الخلاف", "Disagreement on Principle",
                    "عند رؤية ظالم يبتز قروياً، يختلف رأيك عن حذر شين في كيفية التدخل.",
                    "Seeing a bully extort a villager, you and Shen disagree on when a swordsman should draw.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws11_a", "تقديم مبرراتك باحترام وإن تمسكت بحماية الضعيف", "State your view respectfully while standing for the weak",
                            "يحترم شين استقلالك الأخلاقي.", "Shen respects your independent moral spine.",
                             fx = StoryEffects(charismaDelta = 3, karmaDelta = 4, personalityShift = mapOf("LOYAL" to 1)))
                    )
                ),
                NodeSpec(12, "الافتراق", "Parting Ways",
                    "عند مفترق الشمال يعطيك شين غمداً خشبياً بسيطاً ويرسلك في طريقك المستقل.",
                    "At the northern fork, Shen hands you a plain wooden scabbard and sends you on your own road.",
                    present = listOf("المبارز شين"),
                    choices = listOf(
                        ch("ws12_a", "شكره على المبادئ الصادقة وحفظ الوداع", "Thank him for true principles and part honorably",
                            "تغادر بغير تقنية مسروقة وبعقل متزن.", "You depart with honest principles and clear resolve.",
                            fx = StoryEffects(addAllyName = "المبارز المتجول شين", addTitleId = "title_blade_pupil", addTitleAr = "تلميذ المبدأ", addTitleEn = "Pupil of the Blade"))
                    )
                ),
                NodeSpec(13, "أثر التعلم", "Applying the Principle",
                    "في مواجهة عابرة لاحقاً تطبق مبدأ التوقيت بنجاح، مدركاً أن أمامك عمراً كاملاً لبناء أسلوبك.",
                    "Later on the road you apply the timing rule cleanly, knowing an entire style takes years to forge.",
                    choices = listOf(
                        ch("ws13_a", "الالتزام ببناء أسلوبك الخاص خطوة بخطوة", "Commit to forging your own blade path step by step",
                            "تزداد كفاءتك الفعلية.", "Your real combat readiness improves.",
                             fx = StoryEffects(cultivationProgressDelta = 10, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(14, "الوعد غير المكتمل", "An Unfinished Promise",
                    "ينتهي المسار بوعد لقاء محتمل في جيانغهو واحترام متبادل لم يكتمل بعد.",
                    "The arc closes with an unspoken promise of meeting again deeper inside Jianghu.",
                    choices = listOf(
                        ch("ws14_a", "عبور التلال نحو جيانغهو", "Cross the hills into Jianghu",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, worldMemoryTag = "مرافقة المبارز المتجول وتعلم مبدأ التوقيت", addFlags = listOf("WANDERING_SWORD_DONE")))
                    )
                )
            )
        ),

        // 11B: WANDERING_SWORD_SECT (16 nodes)
        buildArc(
            arcId = "WANDERING_SWORD_SECT",
            backgroundId = "WANDERING_SWORDSMAN",
            titleAr = "اختبار الانضمام إلى جناح سيف",
            titleEn = "Sword Pavilion Trial",
            hintAr = "تصل دعوة اختبار محدود إلى جناح سيف لتلميذ المبارز المتجول.",
            hintEn = "A limited trial opens at a Sword Pavilion for a Wandering Blade Apprentice.",
            specs = listOf(
                NodeSpec(1, "الدعوة", "The Trial Notice",
                    "تقرأ إعلاناً على لوحة البلدة: «جناح سيف الصباح» يقبل دفعة محدودة لاختبار التلاميذ الجدد.",
                    "A notice board proclaims that Morning Sword Pavilion opens a limited entrance trial.",
                    choices = listOf(
                        ch("wss1_a", "أخذ بطاقة التقدم والاستعداد للرحلة", "Take an entry tally and prepare to travel",
                            "تخطط لدخول منظومة منظمة.", "You aim toward formal martial instruction.",
                            fx = StoryEffects(personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "الطريق إلى المقر", "Road to the Pavilion",
                    "تسافر ثلاثة أيام عبر طرق مطيرة، وتشارك الزاد أو تحفظ طاقتك للوصول سالماً.",
                    "You travel three days along rain-slick paths toward the stone steps of the pavilion.",
                    choices = listOf(
                        ch("wss2_a", "المشي المنتظم وتفادي استنزاف الساقين", "Pace your march cleanly to stay fresh",
                            "تصل في حالة بدنية جيدة.", "You arrive in sound condition.",
                             fx = StoryEffects(healthDelta = 3, smartsDelta = 2))
                    )
                ),
                NodeSpec(3, "بوابة الاختبار", "Gate Registration",
                    "يفحص الكاتب خلفيتك المتواضعة ويسجلك دون تحيز مطلق؛ فالمهارة في الساحة هي الحكم.",
                    "The gate clerk logs your modest background fairly—performance in the yard decides entry.",
                    present = listOf("كاتب البوابة"),
                    choices = listOf(
                        ch("wss3_a", "تسجيل اسمك وأداتك بأدب", "Register your name and wooden blade politely",
                            "تحصل على رقم اختبارك.", "You receive your trial token.",
                             fx = StoryEffects(jianghuRepDelta = 2))
                    )
                ),
                NodeSpec(4, "التلاميذ الآخرون", "Fellow Applicants",
                    "تلتقي متقدمين شتى: ابن تاجر يبحث عن مكانة، وقروية صلبة الإرادة تسعى لحماية أهلها.",
                    "Among applicants you meet a merchant's son chasing prestige and a resolute farm girl seeking strength.",
                    present = listOf("المتقدمة لان"),
                    choices = listOf(
                        ch("wss4_a", "تبادل نصائح الطرق مع المتقدمة لان", "Exchange road tips with fellow applicant Lan",
                            "تكسب صداقة صادقة وسط المنافسة.", "Win an honest comrade amid competition.",
                             fx = StoryEffects(addAllyName = "المتقدمة لان", charismaDelta = 2))
                    )
                ),
                NodeSpec(5, "الاختبار الأول", "First Trial: Discipline",
                    "الاختبار الأول: الوقوف ساعة كاملة بسيف خشبي ممدود دون اهتزاز لقياس الصبر والانضباط.",
                    "Trial One: hold a wooden sword extended steadily for an hour to test poise and discipline.",
                    choices = listOf(
                        ch("wss5_a", "ضبط التنفس والاعتماد على توازن الكتف", "Steady breathing and lock posture calmly",
                            "تتجاوز الاختبار بثبات لافت.", "You pass with notable steadiness.",
                             fx = StoryEffects(healthDelta = -2, comprehensionDelta = 4, cultivationProgressDelta = 6))
                    )
                ),
                NodeSpec(6, "الاختبار الثاني", "Second Trial: Precision",
                    "الاختبار الثاني: ضرب ثلاثة أهداف خشبية متحركة بضربات نظيفة في زمن قصير.",
                    "Trial Two: strike three swinging wooden targets cleanly within seconds.",
                    choices = listOf(
                        ch("wss6_a", "تطبيق التوقيت الدقيق الذي تعلمته", "Apply strict timing to hit all three cleanly",
                            "تصيب الأهداف بدقة تثير همسات الإعجاب.", "Clean strikes draw appreciative murmurs.",
                             fx = StoryEffects(jianghuRepDelta = 4, smartsDelta = 2))
                    )
                ),
                NodeSpec(7, "منافس متكبر", "Arrogant Rival",
                    "يقلل متقدم من عائلة ثرية من شأنك بسبب ثيابك، زاعماً أن السيف لأبناء البيوت.",
                    "A silk-robed applicant sneers at your plain clothes, claiming swordplay belongs to noble houses.",
                    present = listOf("المتقدم المتكبر"),
                    choices = listOf(
                        ch("wss7_a", "الرد الهادئ: النصل لا يسأل عن ثمن الثوب", "Reply calmly: steel asks nothing of silk",
                            "تصون وقارك دون شجار طفولي.", "Preserves dignity without petty brawling.",
                            fx = StoryEffects(charismaDelta = 3, addEnemyName = "المتقدم المتكبر"))
                    )
                ),
                NodeSpec(8, "مبدأ المدرسة", "Pavilion Principle",
                    "يشرح المشرف بوضوح قانون الجناح ومبدأ «النصل الصافي» لجميع المتقدمين دون إخفاء الأسس.",
                    "The overseer openly explains the Pavilion's rules and 'Clear Edge' foundation to all applicants equally.",
                    present = listOf("مشرف الجناح"),
                    choices = listOf(
                        ch("wss8_a", "حفظ القواعد والمبدأ الأساسي بإنصات", "Commit the Pavilion rules and principle to heart",
                            "تفهم أن التدرج في الجناح يقوم على الاستحقاق.", "You see advancement inside follows clear merit.",
                            fx = StoryEffects(comprehensionDelta = 4, righteousRepDelta = 3))
                    )
                ),
                NodeSpec(9, "الاختبار الجماعي", "Group Field Trial",
                    "تُقسّمون إلى فرق صغيرة لاستعادة أعلام خشبية من الغابة الخلفية خلال نصف نهار.",
                    "Small teams enter the back woods to retrieve wooden flags before dusk.",
                    
                    choices = listOf(
                        ch("wss9_a", "التنسيق مع لان لتقاسم الحراسة وتفادي الكمائن", "Coordinate with Lan to guard flanks and retrieve flags",
                            "تحصدان رايتين بعمل جماعي متقن.", "Teamwork nets two flags cleanly.",
                             fx = StoryEffects(jianghuRepDelta = 5, karmaDelta = 3, triggerCombatEncounterId = "enc_pavilion_challenger"))
                    )
                ),
                NodeSpec(10, "نتيجة الاختبار", "Trial Results",
                    "يجمع المشرفون الدرجات من الصبر والدقة والعمل الجماعي.",
                    "Instructors tally scores across discipline, precision, and teamwork.",
                    choices = listOf(
                        ch("wss10_a", "انتظار الترتيب المعلن برباطة جأش", "Await the tally calmly",
                            "تضع قدماً ثابتة بين المقبولين الأوائل.", "You place solidly among top candidates.",
                            fx = StoryEffects(jianghuRepDelta = 4))
                    )
                ),
                NodeSpec(11, "قبول مشروط", "Outer Disciple Acceptance",
                    "تُقبل بمرتبة تلميذ خارجي تحت المراقبة لثلاثة أشهر، أو يُطلب تحسين أساسك الجسدي.",
                    "You are accepted as an outer disciple on probation, with clear expectations ahead.",
                    choices = listOf(
                        ch("wss11_a", "قبول مرتبة التلميذ الخارجي بتواضع وعزم", "Accept outer discipleship humbly and diligently",
                            "تدخل بوابة المدرسة بصفة رسمية.", "You enter the Pavilion officially.",
                            fx = StoryEffects(righteousRepDelta = 4, addTitleId = "title_outer_sword", addTitleAr = "تلميذ السيف الخارجي", addTitleEn = "Outer Sword Disciple"))
                    )
                ),
                NodeSpec(12, "رفض له أثر", "Resilience Against Setback",
                    "تشاهد غيرك يُرفض مع منحه فرصة العودة العام القادم؛ فتدرك أن الفشل في عالم المقاتلين ليس نهاية الطريق.",
                    "Seeing rejected peers advised to return next year reminds you setbacks in Jianghu are not dead ends.",
                    choices = listOf(
                        ch("wss12_a", "مواساة زميل لم يُقبل وتشجيعه", "Encourage a rejected peer to keep training",
                            "تصنع مودة وصداً طيباً خارج السور.", "Builds goodwill that endures outside the walls.",
                             fx = StoryEffects(karmaDelta = 4, charismaDelta = 2))
                    )
                ),
                NodeSpec(13, "مهمة التلميذ الجديد", "First Sect Errand",
                    "تُكلف بحراسة بوابة الكتب السفلية أو ترتيب سيوف التدريب مع بقية الجدد.",
                    "As a new disciple, you guard the lower library steps and maintain practice swords.",
                    choices = listOf(
                        ch("wss13_a", "إتمام الواجب وتصفح مبادئ السيف المسموحة", "Complete duty and study permitted basic primers",
                            "تحصل على استيعاب حقيقي لأول خطوة.", "Earn steady foundational comprehension.",
                             fx = StoryEffects(comprehensionDelta = 4, cultivationProgressDelta = 8))
                    )
                ),
                NodeSpec(14, "خلاف داخلي", "Pavilion Dispute",
                    "يظهر خلاف صامت بين تلاميذ داخليين حول أحقية استخدام ساحة الضباب.",
                    "A quiet rift surfaces between senior cliques over training privileges at Mist Terrace.",
                    choices = listOf(
                        ch("wss14_a", "رصد الأطراف بهدوء دون تسرع في الانحياز", "Observe the factions calmly before taking sides",
                            "تفهم خريطة النفوذ داخل الجناح.", "You read the pavilion's internal map.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(15, "موقف اللاعب", "Taking Your Stand",
                    "تختار إما التدخل لحل نزاع عادل مع لان أو الابتعاد للتركيز على تدريباتك.",
                    "Choose to back fairness alongside Lan or stay neutral and focus on training.",
                    choices = listOf(
                        ch("wss15_a", "الوساطة الهادئة بين الطرفين باللوائح", "Mediate calmly citing Pavilion rules",
                            "ينال اتزانك احترام المشرفين.", "Your poise earns instructor approval.",
                             fx = StoryEffects(righteousRepDelta = 5, charismaDelta = 3)),
                        ch("wss15_b", "الابتعاد والتفرغ لرفع مستواك أولاً", "Stay clear and focus strictly on training",
                            "تتقدم بهدوء بعيداً عن المشاكل.", "Advance quietly clear of drama.",
                            fx = StoryEffects(cultivationProgressDelta = 8))
                    )
                ),
                NodeSpec(16, "بداية الطريق", "Life Inside the Sword World",
                    "تُسجل نتيجتك وعلاقاتك ويبدأ طريقك الأوسع داخل جيانغهو وجناح السيف.",
                    "Your entry and ties are logged; your wider life in Jianghu and the Sword Pavilion begins.",
                    choices = listOf(
                        ch("wss16_a", "ترسيخ قدمك داخل الجناح وعبور جيانغهو", "Anchor your place in the Pavilion and enter Jianghu",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 6, worldMemoryTag = "النجاح في اختبار جناح سيف الصباح", addFlags = listOf("WANDERING_SWORD_SECT_DONE")))
                    )
                )
            )
        ),

        // 12A: ALCHEMY_WORKSHOP (14 nodes)
        buildArc(
            arcId = "ALCHEMY_WORKSHOP",
            backgroundId = "FAILED_ALCHEMY_HEIR",
            titleAr = "إعادة تشغيل الفرن القديم",
            titleEn = "Restarting the Old Cauldron",
            hintAr = "تعود إلى ورشة الكيمياء المهجورة كوارث ورشة كيمياء فاشلة.",
            hintEn = "Enter the shuttered family workshop as a Failed Alchemy Heir.",
            specs = listOf(
                NodeSpec(1, "الورشة المغلقة", "The Shuttered Workshop",
                    "تفتح باب ورشة عائلتك المهجورة فتشم رائحة رماد قديم وترى أواني فخار مكسورة وموازين صدئة.",
                    "Opening the boarded workshop, you smell cold ash amid cracked crocks and rusted scales.",
                    choices = listOf(
                        ch("aw1_a", "تنظيف الطاولة وفرز الأدوات السليمة", "Clear the bench and sort intact tools",
                            "تجمع عدة أساس صالحة للبداية.", "Salvages basic usable equipment.",
                             fx = StoryEffects(smartsDelta = 2, healthDelta = 2))
                    )
                ),
                NodeSpec(2, "دفتر الصانع", "The Crafter's Notebook",
                    "في درج جانبي تعثر على دفتر والدك يشرح تحضير مساحيق الجروح، لكن الصفحات الوسطى ناقصة.",
                    "In a side drawer lies your father's notebook on basic salves, though key pages are missing.",
                    choices = listOf(
                        ch("aw2_a", "فحص الملاحظات وحفظ قواعد الحرارة", "Read surviving notes on heat control",
                            "تستوعب أساسيات التبخير والتنقية.", "Grasps fundamentals of simmering and purification.",
                            fx = StoryEffects(comprehensionDelta = 3, smartsDelta = 2))
                    )
                ),
                NodeSpec(3, "الفرن المتشقق", "The Cracked Cauldron",
                    "تفحص الفرن النحاسي القديم فتجد شرخاً على جانبه الأيمن يمنعه من حبس الحرارة.",
                    "Examining the bronze cauldron reveals a hairline crack bleeding heat along its right wall.",
                    choices = listOf(
                        ch("aw3_a", "تقدير حجم التلف ومواد اللحام اللازمة", "Assess the crack and needed sealing clay",
                            "تعرف أنه قابل للإصلاح وليس تالفاً كلياً.", "Realizes it can be mended rather than scrapped.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "طلب المواد", "Gathering Repair Materials",
                    "تحتاج إلى طين حراري ومسحوق حديد لإصلاح الفرن؛ يمكنك شراؤها أو جمعها من مجرى النهر.",
                    "You need fire-clay and iron filings to seal the cauldron—buy them or gather by the riverbank.",
                    choices = listOf(
                        ch("aw4_a", "شراء الطين الحراري الجيد من الحداد", "Buy reliable fire-clay from the smith",
                            "إصلاح مضمون بتكلفة بسيطة.", "Reliable materials for modest coin.",
                             fx = StoryEffects(silverDelta = -12, smartsDelta = 2)),
                        ch("aw4_b", "جمع الطين الأحمر من ضفة الوادي", "Dig red fire-clay along the ravine bank",
                            "توفر مالك بجهد جسدي.", "Saves silver at physical effort.",
                             fx = StoryEffects(healthDelta = -3, smartsDelta = 2, triggerCombatEncounterId = "enc_ravine_boar"))
                    )
                ),
                NodeSpec(5, "الخبير المتقاعد", "Retired Alchemist",
                    "تعلم أن صانع حبوب متقاعداً يدعى «السيد غو» يعيش قرب الجسر ويعرف أفران الماضي.",
                    "You learn a retired pill-maker, Master Gu, lives by the bridge and knows old cauldron craft.",
                    present = listOf("السيد غو"),
                    choices = listOf(
                        ch("aw5_a", "زيارته بأدب وطلب المعاينة", "Visit him respectfully to request an inspection",
                            "يستمع إليك بوقار مشوب بالحذر.", "He listens with guarded dignity.",
                             fx = StoryEffects(charismaDelta = 2))
                    )
                ),
                NodeSpec(6, "ثمن المساعدة", "Price of Expertise",
                    "يطلب السيد غو إما مبلغاً متواضعاً أو خدمة نقل جرار الفحم الثقيلة لبيته.",
                    "Master Gu asks either modest silver or hauling heavy charcoal sacks to his courtyard.",
                    present = listOf("السيد غو"),
                    choices = listOf(
                        ch("aw6_a", "حمل الفحم وتنظيف فناء الخبير", "Haul charcoal and tidy his yard",
                            "يحترم تواضعك وجهدك ويوافق.", "Respects your humility and agrees to help.",
                             fx = StoryEffects(healthDelta = -4, addAllyName = "الخبير غو")),
                        ch("aw6_b", "دفع الأجر النقدي لتوفير وقتك", "Pay his modest fee cleanly",
                            "يوافق ويزور الورشة فوراً.", "He accepts and visits immediately.",
                            fx = StoryEffects(silverDelta = -20, addAllyName = "الخبير غو"))
                    )
                ),
                NodeSpec(7, "أول إصلاح", "First Cauldron Patch",
                    "تُصلح الجدار المتصدع بمساعدة الخبير؛ يعمل الفرن الآن على نار هادئة دون تحمل حرارة عالية.",
                    "With Gu's guidance you patch the crack; the cauldron now holds low heat safely, though not high fire.",
                    choices = listOf(
                        ch("aw7_a", "تجفيف الطين ببطء لتثبيت اللحام", "Cure the clay patch slowly on low embers",
                            "إصلاح سليم يتيح أولى التجارب.", "Sound patch ready for introductory batches.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("AW_REPAIRED_CAULDRON")))
                    )
                ),
                NodeSpec(8, "الوصفة الناقصة", "Incomplete Formula",
                    "تجد داخل جدار الفرن المرمم صفيحة نحاسية عليها الجزء الأول من «وصفة صفاء الجسد»؛ الوصفة من 4 أجزاء.",
                    "Behind a loose hearth brick you spot Part 1/4 of a 'Body Clarity Formula'—four parts needed in total.",
                    choices = listOf(
                        ch("aw8_a", "تسجيل الجزء 1/4 في سجل المخطوطات والوصفات", "Log Part 1/4 in fragmented manuals",
                            "المعرفة ناقصة؛ لا تُضاف الوصفة كاملة بعد.", "Incomplete knowledge—cannot craft the full pill yet.",
                            fx = StoryEffects(addFragmentManualId = "manual_body_clarity_pill", addFragmentPart = 1, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(9, "فشل التجربة", "First Failed Batch",
                    "تحاول تحضير مسحوق تنقية بسيط فتفشل الدفعة الأولى ويسود الدخان بسبب زيادة الحرارة.",
                    "Your first trial batch scorches into black smoke due to uneven bellows heat.",
                    choices = listOf(
                        ch("aw9_a", "تفحص الرماد لتحديد لحظة الاحتراق", "Analyze the scorched residue to find the fault",
                            "تفهم سبب الفشل بدقة ولا تكرره.", "You diagnose the heat spike accurately.",
                            fx = StoryEffects(smartsDelta = 4, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(10, "تعديل الطريقة", "Adjusting Method",
                    "تعدل تهوية الفحم وتضيف عشبة ملطفة بعد استشارة السيد غو.",
                    "You adjust charcoal airflow and add a soothing herb on Master Gu's tip.",
                    choices = listOf(
                        ch("aw10_a", "إعادة التجربة بنار مضبوطة وتركيز هادئ", "Retry with steady embers and calm focus",
                            "تتوازن حرارة الفرن تماماً.", "Cauldron temperature stabilizes smoothly.",
                             fx = StoryEffects(comprehensionDelta = 4))
                    )
                ),
                NodeSpec(11, "أول إنتاج ناجح", "First Successful Batch",
                    "تنجح أخيراً في إنتاج قوارير «مرهم الصفاء الخفيف» البسيطة الصالحة للبيع والتجريب.",
                    "You finally produce clean vials of simple 'Light Clarity Salve'—real, modest, and marketable.",
                    choices = listOf(
                        ch("aw11_a", "تعبئة القوارير وتجربة أثرها الخفيف", "Bottle the salves and test a drop",
                            "تحصل على تحسن فعلي ومصدر رزق.", "Provides modest purity relief and trade stock.",
                            fx = StoryEffects(dantianPurityDelta = 4, silverDelta = 30, addFlags = listOf("AW_FIRST_SUCCESS")))
                    )
                ),
                NodeSpec(12, "طلب السوق", "Market Order",
                    "يعرف تاجر أعشاب في السوق بعودة الورشة ويطلب دفعة أولية من المرهم البسيط.",
                    "A local merchant hears the workshop smoke rises again and orders an initial batch.",
                    present = listOf("تاجر السوق"),
                    choices = listOf(
                        ch("aw12_a", "الالتزام بجودة متقنة وتوريد الطلب", "Deliver an honest, high-quality batch",
                            "تربح فضة وسمعة تجارية ممتازة.", "Earns silver and solid merchant goodwill.",
                             fx = StoryEffects(silverDelta = 45, merchantRepDelta = 6))
                    )
                ),
                NodeSpec(13, "قرار الإنتاج", "Workshop Direction",
                    "تختار استثمار الأرباح في تقوية أدوات الورشة والاحتفاظ بعينات لدراستك الخاصة.",
                    "Reinvest profits into sturdy tools and retain samples for your own cultivation purity.",
                    choices = listOf(
                        ch("aw13_a", "تطوير الأدوات وحفظ حصتك من الدواء", "Upgrade tools and reserve personal doses",
                            "تتنقى شوائبك قليلاً وتنال لقباً مهنياً.", "Reduces impurities slightly and earns an alchemist title.",
                            fx = StoryEffects(dantianImpuritiesDelta = -4, addTitleId = "title_hearth_mender", addTitleAr = "مصلح الفرن", addTitleEn = "Hearth Mender"))
                    )
                ),
                NodeSpec(14, "الورشة عادت", "The Hearth Burns Again",
                    "تُفتح منظومة الكيمياء التدريجية بأدوات صالحة وسجل وصفات ناقصة تنتظر الأجزاء والرحلة إلى جيانغهو.",
                    "The workshop lives again with working gear and partial recipes waiting for Jianghu reagents.",
                    choices = listOf(
                        ch("aw14_a", "الانطلاق نحو جيانغهو طلباً للأعشاب النادرة", "Venture into Jianghu for rarer reagents and pages",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 12, worldMemoryTag = "إعادة تشغيل ورشة الكيمياء المهجورة", addFlags = listOf("ALCHEMY_WORKSHOP_DONE")))
                    )
                )
            )
        ),

        // 12B: ALCHEMY_RIVAL (15 nodes)
        buildArc(
            arcId = "ALCHEMY_RIVAL",
            backgroundId = "FAILED_ALCHEMY_HEIR",
            titleAr = "سرقة الوصفة والمنافس الكيميائي",
            titleEn = "Stolen Formula & Alchemy Rival",
            hintAr = "تكتشف اختفاء وصفة عائلية مهمة في ورشة الكيمياء الفاشلة.",
            hintEn = "Discover a missing family formula while sorting the Failed Alchemy Workshop.",
            specs = listOf(
                NodeSpec(1, "وصفة مفقودة", "The Vanished Formula",
                    "عند مراجعة أرشيف الورشة الفاشلة، تجد غلافاً فارغاً لوصفة «حبوب الثبات» الخاصة بعائلتك.",
                    "Checking the workshop archive, you find an empty cover where your family's 'Steadying Pill' recipe belonged.",
                    choices = listOf(
                        ch("ar1_a", "توثيق رقم الوصفة وتاريخ فقدانها التقريبي", "Log the missing recipe title and date",
                            "تضع يدك على بداية الخيط.", "You establish your first investigative lead.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "أثر البيع", "Trail of a Sale",
                    "تخبرك خالتك العجوز أن أحد الأقارب باع نسخة ورقية قبل سنوات عند تراكم الديون.",
                    "An elderly aunt admits a cousin once sold off copies when creditors pounded the door.",
                    present = listOf("الخالة المسنة"),
                    choices = listOf(
                        ch("ar2_a", "معرفة اسم الوسيط الذي تم البيع من خلاله", "Ask who brokered the sale",
                            "تحصل على اسم دلال في الحي الشرقي.", "Learn the name of an eastern-ward broker.",
                             fx = StoryEffects(smartsDelta = 2, addFlags = listOf("AR_KNOWS_BROKER")))
                    )
                ),
                NodeSpec(3, "اسم المنافس", "The Rival Workshop",
                    "يظهر اسم المستفيد فوراً: «ورشة اللوتس النحاسي» التي ازدهرت فجأة بعد إغلاق ورشتكم.",
                    "The beneficiary becomes clear: Bronze Lotus Workshop, which boomed right after your family closed.",
                    choices = listOf(
                        ch("ar3_a", "المرور أمام واجهة ورشة اللوتس للمراقبة", "Walk past Bronze Lotus to observe quietly",
                            "ترى زحام الزبائن وأختامهم الجديدة.", "You see brisk trade and their fresh seals.",
                            fx = StoryEffects(smartsDelta = 2, addEnemyName = "ورشة اللوتس النحاسي"))
                    )
                ),
                NodeSpec(4, "المنتج المتشابه", "Suspiciously Familiar Product",
                    "تشتري قارورة من دوائهم الرائج وتتفحص رائحته ولونه.",
                    "You buy a vial of their bestselling salve to inspect its scent and color.",
                    choices = listOf(
                        ch("ar4_a", "شراء قارورة وفحص تركيبتها الأولية", "Buy a vial and compare its aroma and grain",
                            "الأساس مطابق لتركيبة عائلتك بنسبة واضحة!", "The base matches your family formula unmistakably!",
                             fx = StoryEffects(silverDelta = -10, smartsDelta = 3, addFlags = listOf("AR_TESTED_VIAL")))
                    )
                ),
                NodeSpec(5, "فحص الجودة", "Flawed Imitation",
                    "بفحص أدق تكتشف أن نسختهم خشنة الملمس وتترك رواسب لأنهم سرقوا النسب دون فهم خطوة التبريد.",
                    "Closer testing reveals coarse sediment—they copied proportions without knowing the cooling step.",
                    choices = listOf(
                        ch("ar5_a", "تسجيل ثغرة التصنيع في نسختهم المقلدة", "Note the cooling defect in their imitation",
                            "تلك هي ميزة النسخة الأصلية لعائلتك.", "That gap is your family's authentic edge.",
                            fx = StoryEffects(comprehensionDelta = 4, addFlags = listOf("AR_FOUND_DEFECT")))
                    )
                ),
                NodeSpec(6, "وسيط السوق", "The Market Broker",
                    "يعرض الوسيط الذي أتم الصفقة القديمة إطلاعك على سجلات البيع مقابل مبلغ أو خدمة.",
                    "The old broker offers a peek at archival sale records for silver or a favor.",
                    present = listOf("وسيط السوق"),
                    choices = listOf(
                        ch("ar6_a", "شراء نسخة من السجل بهدوء", "Buy a copy of the sale ledger quietly",
                            "ترى توقيع القريب وشروط البيع الغامضة.", "You see your cousin's signature and murky sale terms.",
                             fx = StoryEffects(silverDelta = -15, smartsDelta = 3, addFlags = listOf("AR_BOUGHT_LEDGER")))
                    )
                ),
                NodeSpec(7, "دخول المزاد", "Old Estate Auction",
                    "في مزاد أوراق قديمة تظهر حزمة وثائق لورشتكم قد تحوي النسخة الأصلية المختومة.",
                    "At an estate paper auction, a bundle of old workshop deeds goes on the block.",
                    choices = listOf(
                        ch("ar7_a", "المزايدة الهادئة للفوز بالوثيقة", "Bid carefully to secure the deed bundle",
                            "تفوز بالورقة المختومة قبل أن ينتبه المنافس.", "You win the stamped paper before the rival notices.",
                             fx = StoryEffects(silverDelta = -20, addFlags = listOf("AR_WON_DEED")))
                    )
                ),
                NodeSpec(8, "المنافس الشاب", "The Rival Heir",
                    "يلتقيك وريث ورشة اللوتس «تشينغ» عند المخرج؛ شاب عملي بارد الأعصاب لا يستهين بك.",
                    "Bronze Lotus's young heir, Qing, meets you outside—pragmatic and poised rather than cartoonish.",
                    present = listOf("الوريث تشينغ"),
                    choices = listOf(
                        ch("ar8_a", "الحديث معه بهدوء ومقارعة الحجة بالحجة", "Speak calmly and match poise with poise",
                            "يرى فيك خصماً جاداً لا مجرد مفلس غاضب.", "He sees a serious peer rather than a bitter pauper.",
                             fx = StoryEffects(charismaDelta = 3, smartsDelta = 2))
                    )
                ),
                NodeSpec(9, "تحدي الجودة", "Quality Challenge",
                    "يقترح تشينغ مقارنة علنية لمنتجيكما أمام جمعية التجار بدل عراك الشوارع.",
                    "Qing proposes a public quality comparison before the merchant guild rather than street brawls.",
                    present = listOf("الوريث تشينغ"),
                    choices = listOf(
                        ch("ar9_a", "قبول تحدي الجودة بثقة تامة", "Accept the public quality challenge",
                            "تضع خبرتك في الميزان أمام السوق.", "You stake your craft before the whole market.",
                            fx = StoryEffects(merchantRepDelta = 4, addFlags = listOf("AR_ACCEPTED_CHALLENGE"), triggerCombatEncounterId = "enc_guild_enforcer"))
                    )
                ),
                NodeSpec(10, "نقص الأدلة", "Missing Archive Link",
                    "تكتشف قبل المقارنة فجوة في سجلات النقل تمنع إثبات السرقة قانونياً فوراً.",
                    "Before the hearing, a gap in shipping logs stalls an immediate legal theft claim.",
                    choices = listOf(
                        ch("ar10_a", "الاعتماد على تفوق التصنيع بجانب الوثائق الجزئية", "Rely on superior craft alongside partial proof",
                            "تركز على ما تملكه بيدك لا على الوهم.", "Focuses on actionable truth over wishful thinking.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(11, "المساعدة المشروطة", "Independent Appraiser",
                    "يعرض خبير كيمياء مستقل فحص التركيبتين أمام الجمعية مقابل أجر أو عينة.",
                    "An independent alchemy appraiser offers to judge both batches fairly for a modest fee.",
                    present = listOf("الخبير المستقل"),
                    choices = listOf(
                        ch("ar11_a", "دفع الأجر والاستعانة بتقييمه المحايد", "Pay the appraiser for an impartial test",
                            "يضمن حياد النتيجة أمام الجميع.", "Guarantees an impartial verdict before the guild.",
                             fx = StoryEffects(silverDelta = -15, merchantRepDelta = 4))
                    )
                ),
                NodeSpec(12, "الحقيقة", "Sale or Theft?",
                    "تكشف الأوراق والحقائق أن القريب باع الوصفة فعلاً، لكن الورشة المنافسة تجاوزت شروط الاستعمال الحصري.",
                    "Records prove your cousin sold a copy willingly, yet Bronze Lotus breached the usage boundary.",
                    choices = listOf(
                        ch("ar12_a", "قبول الحقيقة المركبة والمطالبة بحقك الواقعي", "Accept the nuanced truth and press your rightful claim",
                            "لا تتصرف باندفاع أعمى بل بدقة قانونية.", "Acts with legal precision rather than blind rage.",
                            fx = StoryEffects(smartsDelta = 4))
                    )
                ),
                NodeSpec(13, "المواجهة", "Public Craft Comparison",
                    "أمام الجمعية تُبرز ثغرة التبريد في دوائهم وتُثبت صفاء نسختك الأصلية.",
                    "Before the guild you expose the cooling flaw in their batch and present your pure original.",
                    choices = listOf(
                        ch("ar13_a", "تفوق نسختك أمام الخبير المحايد", "Outperform their batch before the appraiser",
                            "يفوز منتجك بإجماع الحضور!", "Your salve wins clear consensus!",
                             fx = StoryEffects(merchantRepDelta = 10, localRepDelta = 6, comprehensionDelta = 4, worldMemoryTag = "انتصار ورشة الكيمياء في مقارنة الجودة"))
                    )
                ),
                NodeSpec(14, "التسوية", "Settlement or Rivalry",
                    "يعرض تشينغ إما تعويضاً واتفاق توريد مشترك أو بقاء التنافس الحر في السوق.",
                    "Qing offers either restitution plus a joint supply pact or clean commercial rivalry ahead.",
                    present = listOf("الوريث تشينغ"),
                    choices = listOf(
                        ch("ar14_a", "قبول التعويض واستعادة حق الاسم العائلي", "Accept restitution and reclaim family formula rights",
                            "تسترد كرامة الورشة ومعها فضة مجزية.", "Restores workshop honor alongside solid silver.",
                            fx = StoryEffects(silverDelta = 70, merchantRepDelta = 5, addTitleId = "title_true_alchemist", addTitleAr = "وريث الوصفة", addTitleEn = "True Formula Heir")),
                        ch("ar14_b", "رفض الشراكة وإعلان منافسة شريفة طويلة", "Decline partnership and declare clean long-term rivalry",
                            "تحتفظ باستقلال تام وتستعد لتفوق أكبر.", "Keeps full independence for greater mastery.",
                            fx = StoryEffects(jianghuRepDelta = 4, silverDelta = 30))
                    )
                ),
                NodeSpec(15, "مستقبل الورشة", "A Future in Alchemy",
                    "تُسجل النتيجة في سوق الكيمياء وتنطلق نحو جيانغهو وعالم المزارعين بحثاً عن وصفات أعمق.",
                    "Your name stands firm in the market as you step into Jianghu seeking higher alchemy.",
                    choices = listOf(
                        ch("ar15_a", "الانطلاق إلى جيانغهو حاملاً اسم ورشتك المتجددة", "Enter Jianghu bearing your workshop's restored name",
                            "تُفتح لك مرحلة جيانغهو.", "Jianghu opens before you.",
                            fx = StoryEffects(unlockJianghuTier = true, merchantRepDelta = 6, addFlags = listOf("ALCHEMY_RIVAL_DONE")))
                    )
                )
            )
        )
    )
}
