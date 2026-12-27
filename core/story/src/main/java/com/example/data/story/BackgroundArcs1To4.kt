package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val backgroundArcs1To4: List<StoryArcDefinition> by lazy {
    listOf(
        // 1A: ORPHAN_GANG (12 nodes)
        buildArc(
            arcId = "ORPHAN_GANG",
            backgroundId = "ORPHAN",
            titleAr = "صبي العصابة",
            titleEn = "Street Gang Boy",
            hintAr = "يبدأ عند نشأة اليتيم قرب سوق البلدة القديم.",
            hintEn = "Begins for an Orphan surviving near the old market.",
            specs = listOf(
                NodeSpec(
                    1, "ليلة بلا مأوى", "A Night Without Shelter",
                    "تبحث عن مكان تنام فيه، وتلاحظ مجموعة من الصبية تتقاسم الطعام قرب السوق القديم.",
                    "Searching for shelter, you spot street youths sharing food near the old market.",
                    present = listOf("رئيس الفتية تشانغ", "أحد صبية السوق"),
                    choices = listOf(
                        ch("og1_a", "الاقتراب بحذر وطلب قطعة خبز", "Approach cautiously and ask for food",
                            "ينظرون إليك بريبة لكنهم يختبرونك.", "They eye you warily but invite you closer.",
                            
                            fx = StoryEffects(healthDelta = 4, localRepDelta = 2, addFlags = listOf("OG_APPROACHED"), personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("og1_b", "البقاء في الظل ومراقبتهم", "Watch from the shadows",
                            "لاحظت أماكن اختبائهم دون أن تلفت الانتباه.", "You note their hideout quietly without drawing attention.",
                            fx = StoryEffects(smartsDelta = 2, addFlags = listOf("OG_OBSERVED"), personalityShift = mapOf("SUSPICIOUS" to 1)))
                    )
                ),
                NodeSpec(
                    2, "عرض المأوى", "Offer of Shelter",
                    "يعرض عليك «هان» مكاناً جافاً للنوم في المخزن المهجور مقابل أعمال بسيطة في السوق.",
                    "Han offers you a dry corner in the abandoned storehouse in exchange for errands.",
                    present = listOf("هان"),
                    choices = listOf(
                        ch("og2_a", "قبول العرض والالتزام بالعمل", "Accept the shelter and chores",
                            "تحصل على مأوى دافئ وتكسب ثقة أولية.", "You gain shelter and cautious trust.",
                            
                            fx = StoryEffects(healthDelta = 6, silverDelta = 8, addAllyName = "هان (فتى السوق)", addFlags = listOf("OG_ACCEPTED_SHELTER"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("og2_b", "رفض القيد والعمل مستقلاً قرب المخزن", "Refuse subordination and stay independent",
                            "تحافظ على حريتك لكنك تدفع ثمن البرد.", "You keep your freedom at the cost of a cold night.",
                            fx = StoryEffects(healthDelta = -3, smartsDelta = 2, addFlags = listOf("OG_INDEPENDENT"), personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(
                    3, "اختبار الثقة", "Test of Trust",
                    "يطلب قائد المجموعة «تشانغ» إيصال رسالة ملفوفة إلى تاجر في الطرف الشرقي دون فتحها.",
                    "Gang leader Zhang asks you to deliver a sealed note to an eastern merchant without reading it.",
                    present = listOf("القائد تشانغ"),
                    choices = listOf(
                        ch("og3_a", "إيصال الرسالة بأمانة دون فتحها", "Deliver it untouched",
                            "يثني تشانغ على انضباطك ويكلفك بمهام أفضل.", "Zhang notes your discipline and trusts you with more errands.",
                            
                            fx = StoryEffects(silverDelta = 12, localRepDelta = 2, addFlags = listOf("OG_TRUSTED_MESSENGER"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("og3_b", "فتح الختم سراً لقراءة المضمون", "Peek inside the letter secretly",
                            "تكتشف أن الرسالة تخص جباية إتاوة سرية.", "You learn the note details covert extortion.",
                             minSmarts = 25,
                            fx = StoryEffects(smartsDelta = 3, hiddenRepDelta = 2, addFlags = listOf("OG_READ_SECRET"), addNoteAr = "قرأت رسالة تشانغ عن الإتاوات.", addNoteEn = "Read Zhang's secret extortion note.", personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(
                    4, "بائع خائف", "The Frightened Vendor",
                    "ترى «ليو» أحد أفراد العصابة يضغط على بائع خضار ضعيف ليأخذ منه ماله. البائع ينظر حوله يائساً.",
                    "You see Liu from the gang intimidating a frail vendor for coin while the vendor looks around helplessly.",
                    present = listOf("ليو (عضو العصابة)", "البائع المسن شو"),
                    choices = listOf(
                        ch("og4_a", "التدخل ومطالبة ليو بالتوقف", "Step in and tell Liu to stop",
                            "يتذكّر البائع شو معروفك بامتنان، بينما يضمر لك ليو العداء.", "Vendor Shu remembers your kindness while Liu resents you.",
                            
                            fx = StoryEffects(localRepDelta = 5, karmaDelta = 6, addFlags = listOf("ORPHAN_HELPED_VENDOR"), addAllyName = "البائع شو", addEnemyName = "ليو", personalityShift = mapOf("MERCIFUL" to 2))),
                        ch("og4_b", "التحدث مع ليو على انفراد لتهدئته", "Speak privately with Liu to de-escalate",
                            "تراجع ليو على مضض وحذرك من التدخل ثانية.", "Liu backs off reluctantly and warns you not to meddle again.",
                            
                            fx = StoryEffects(charismaDelta = 2, addFlags = listOf("OG_SPOKE_PRIVATE"), personalityShift = mapOf("PATIENT" to 1))),
                        ch("og4_c", "الصمت والمغادرة بصمت", "Stay silent and walk away",
                            "تتجنب الصدام الآن لكن البائع يلاحظ تجاهلك.", "You avoid trouble now, though the vendor notices your silence.",
                            fx = StoryEffects(addFlags = listOf("ORPHAN_IGNORED_VENDOR"), personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(
                    5, "دين صغير", "A Hidden Debt",
                    "تكتشف أن الطعام والمأوى اللذين حصلت عليهما مسجلان كدين غير معلن يطالبك به محاسب العصابة.",
                    "You discover the gang's bookkeeper logged your food and shelter as an unannounced debt.",
                    present = listOf("محاسب العصابة"),
                    choices = listOf(
                        ch("og5_a", "العمل ساعات إضافية لسد الدين بالكامل", "Work extra shifts to pay off the debt",
                            "تسدد الدين وتكسب احتراماً عملياً.", "You clear the debt and earn practical respect.",
                            
                            fx = StoryEffects(healthDelta = -4, silverDelta = -10, jianghuRepDelta = 2, addFlags = listOf("OG_DEBT_PAID"), personalityShift = mapOf("PATIENT" to 1))),
                        ch("og5_b", "التفاوض على تقليل الدين بحكم خدماتك", "Negotiate the debt down using your past errands",
                            "تخفض الدين إلى النصف بالحجة والهدوء.", "You bargain the debt down by half.",
                            
                            fx = StoryEffects(charismaDelta = 3, silverDelta = -5, addFlags = listOf("OG_DEBT_NEGOTIATED"), personalityShift = mapOf("OPPORTUNISTIC" to 1))),
                        ch("og5_c", "رفض الاعتراف بالدين المخفي", "Refuse to recognize the hidden debt",
                            "يعتبرونك متمرداً وتتوتر علاقتك بالمحاسب.", "They label you defiant and tension rises.",
                            fx = StoryEffects(addDebtName = "دين عصابة السوق", addFlags = listOf("OG_DEBT_REFUSED"), personalityShift = mapOf("RECKLESS" to 1)))
                    )
                ),
                NodeSpec(
                    6, "المجموعة المنافسة", "The Rival Crew",
                    "تصل أخبار عن عصابة الرصيف التي تنوي انتزاع سوق الحبوب. يطلب تشانغ مراقبة اجتماعهم قرب النهر.",
                    "Word arrives that the Dock Crew plans to seize the grain stalls. Zhang orders you to scout their meeting.",
                    
                    present = listOf("القائد تشانغ", "كشافة عصابة الرصيف"),
                    choices = listOf(
                        ch("og6_a", "التسلل لمراقبة اجتماع عصابة الرصيف", "Scout the Dock Crew meeting",
                            "تكتشف موعد تحركهم ونقطة ضعفهم.", "You uncover their schedule and weak flank.",
                            
                            fx = StoryEffects(smartsDelta = 3, jianghuRepDelta = 3, addFlags = listOf("OG_SCOUTED_RIVAL"), addNoteAr = "عصابة الرصيف تخطط لهجوم ليلي.", addNoteEn = "Dock Crew plans a night move.")),
                        ch("og6_b", "الاعتذار عن المهمة والعمل في السوق", "Decline the mission and stay at the stalls",
                            "تتجنب الخطر لكن يفوتك خبر حاسم.", "You stay safe but miss crucial intel.",
                            fx = StoryEffects(silverDelta = 10, addFlags = listOf("OG_SKIPPED_SCOUT"), personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(
                    7, "الرسالة المفقودة", "The Missing Letter",
                    "تختفي رسالة كُلفت بحملها قبل الفجر. يجب أن تعرف هل سقطت منك أم سرقها خصم من الداخل.",
                    "A dispatch entrusted to you vanishes before dawn. You must determine if it was dropped or stolen from inside.",
                    present = listOf("هان", "ليو"),
                    choices = listOf(
                        ch("og7_a", "تفتيش مخزن البضائع للبحث عن أثر", "Search the storage alley for clues",
                            "تعثر على خيط من عباءة ليو قرب الصندوق!", "You find a thread from Liu's coat near the crate!",
                            
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("OG_FOUND_EVIDENCE"), addNoteAr = "دليل يدين ليو في سرقة الرسالة.", addNoteEn = "Evidence implicating Liu.")),
                        ch("og7_b", "استجواب الصبية بهدوء عبر هان", "Question the youths quietly with Han",
                            "تسمع شهادة تؤكد تحركاً مريباً ليلاً.", "You gather testimony of suspicious midnight movement.",
                            
                            fx = StoryEffects(charismaDelta = 2, addFlags = listOf("OG_FOUND_EVIDENCE"), personalityShift = mapOf("SUSPICIOUS" to 1)))
                    )
                ),
                NodeSpec(
                    8, "اختبار الولاء", "Loyalty Trial",
                    "يتهمك تشانغ علناً بإخفاء الحقيقة حول الرسالة المفقودة، وتحدّق بك أعين الجميع.",
                    "Zhang publicly accuses you of hiding the truth about the missing letter while everyone watches.",
                    present = listOf("القائد تشانغ", "أفراد العصابة"),
                    choices = listOf(
                        ch("og8_a", "تقديم الدليل الذي وجدته بصرامة", "Present your evidence firmly",
                            "يتراجع تشانغ عن اتهامك ويوجه الغضب إلى الجاني الحقيقي.", "Zhang clears your name and turns on the true culprit.",
                            reqFlag = "OG_FOUND_EVIDENCE",
                            fx = StoryEffects(jianghuRepDelta = 5, localRepDelta = 4, addFlags = listOf("OG_CLEARED_NAME"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("og8_b", "تحمّل خطأ صغير لتفادي الصدام", "Admit a minor lapse to calm the room",
                            "تتلقى توبيخاً لكنك تبقى داخل الدائرة.", "You take a reprimand yet remain inside the group.",
                            fx = StoryEffects(silverDelta = -10, addFlags = listOf("OG_TOOK_BLAME"), personalityShift = mapOf("PATIENT" to 1))),
                        ch("og8_c", "مغادرة المجموعة فوراً ورفض الإهانة", "Walk out immediately rather than endure insult",
                            "تترك العصابة خلفك وتنقطع حمايتها عنك.", "You leave the gang behind along with its protection.",
                            fx = StoryEffects(jianghuRepDelta = 3, addFlags = listOf("OG_LEFT_EARLY"), addEnemyName = "القائد تشانغ", personalityShift = mapOf("RECKLESS" to 1)))
                    )
                ),
                NodeSpec(
                    9, "الرجل الذي لا يرفع صوته", "The Man Who Never Raises His Voice",
                    "يلتقيك مبارز مسن في زاوية السوق. يلاحظ وقفتك المتزنة ويسألك بهدوء: لماذا تبقى مع العصابة؟",
                    "An elderly swordsman notices your stance in the market and quietly asks why you stay with a street gang.",
                    present = listOf("المبارز المسن تشين"),
                    choices = listOf(
                        ch("og9_a", "الصدق معه: أبحث عن سبيل لتجاوز ضعفي", "Answer honestly: I seek a way beyond weakness",
                            "يبتسم المبارز ويمنحك مبدأً بسيطاً في ضبط النفس.", "He nods and leaves you a grounding martial principle.",
                            
                            fx = StoryEffects(comprehensionDelta = 5, smartsDelta = 2, addAllyName = "المبارز تشين", addFlags = listOf("OG_MET_CHEN"), personalityShift = mapOf("PATIENT" to 1))),
                        ch("og9_b", "القول إن الشارع يعلم من لا يملك عائلة", "Say the streets teach those without a family",
                            "يحترم صراحتك ويشير إلى مدرسة قتالية في الشمال.", "He respects your candor and mentions a northern martial school.",
                            fx = StoryEffects(jianghuRepDelta = 3, addFlags = listOf("OG_MET_CHEN", "OG_SCHOOL_LEAD")))
                    )
                ),
                NodeSpec(
                    10, "انقسام العصابة", "The Gang Splits",
                    "ينقسم أفراد العصابة بين التحالف مع عصابة الرصيف أو مواجهتها قبل أن تبتلع السوق.",
                    "The gang splits into two camps: ally with the Dock Crew or confront them before losing the market.",
                    present = listOf("القائد تشانغ", "هان", "ليو"),
                    choices = listOf(
                        ch("og10_a", "دعم فصيل الاستقلال ومواجهة الرصيف", "Support resisting the Dock Crew",
                            "تقف مع تشانغ وهان وتستعد لليلة الحاسمة.", "You stand with Zhang and Han for the coming clash.",
                            
                            fx = StoryEffects(jianghuRepDelta = 4, addFlags = listOf("OG_SIDE_RESIST"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("og10_b", "تجنب النزاع وحماية البائعين المستقلين", "Stay neutral and warn vulnerable vendors",
                            "يفهم التجار أنك تضعهم فوق صراع العصابات.", "Local merchants note you shielded them from gang warfare.",
                            fx = StoryEffects(localRepDelta = 6, merchantRepDelta = 5, karmaDelta = 5, addFlags = listOf("OG_SIDE_NEUTRAL"), personalityShift = mapOf("MERCIFUL" to 1)))
                    )
                ),
                NodeSpec(
                    11, "الليلة الحاسمة", "The Decisive Night",
                    "ينفجر الصراع قرب مخازن الحبوب. يظهر الآن أثر ولائك السابق وسمعتك بين الباعة.",
                    "Conflict erupts near the granaries. Your earlier trust, grudges, and merchant ties now decide your role.",
                    present = listOf("القائد تشانغ", "البائع شو", "عصابة الرصيف"),
                    choices = listOf(
                        ch("og11_a", "حماية المخزن والبائع شو أثناء الاشتباك", "Guard the granary and Vendor Shu",
                            "تصيب ذراعك لكنك تنقذ البضائع وتثبت جدارتك.", "You take a bruise yet defend the stalls and prove your mettle.",
                            
                            fx = StoryEffects(healthDelta = -8, silverDelta = 30, localRepDelta = 8, jianghuRepDelta = 6, addInjuryId = "inj_arm_strain", addTitleId = "title_market_shield", addTitleAr = "درع السوق", addTitleEn = "Market Shield", worldMemoryTag = "حماية سوق البلدة من عصابة الرصيف", triggerCombatEncounterId = "enc_dock_bruiser")),
                        ch("og11_b", "نقل تحذير سريع للحرس وترك العصابة تتواجه", "Alert the patrol and let the gangs clash",
                            "تنتهي الفوضى بتدخل الحرس وتكسب مكانة لدى التجار.", "Watchmen break up the fight and merchants reward your tip.",
                            fx = StoryEffects(silverDelta = 25, merchantRepDelta = 6, jianghuRepDelta = 3, addFlags = listOf("OG_CALLED_GUARD")))
                    )
                ),
                NodeSpec(
                    12, "طريق الخروج", "Way Out of the Alleys",
                    "تنتهي مرحلة صراع الشوارع. عليك الآن اختيار خطوتك الأولى نحو جيانغهو الواسع.",
                    "The alley conflict ends. You must now choose how to step into the wider Jianghu.",
                    present = listOf("المبارز تشين", "هان"),
                    choices = listOf(
                        ch("og12_a", "قبول توصية المبارز تشين للتدرّب في جيانغهو", "Follow Swordsman Chen's recommendation into Jianghu",
                            "تنطلق نحو عالم المقاتلين بمكانة واضحة وأساس متين.", "You enter the Jianghu tier with clear direction and grit.",
                            fx = StoryEffects(cultivationProgressDelta = 15, jianghuRepDelta = 8, unlockJianghuTier = true, addFlags = listOf("ORPHAN_GANG_DONE"), personalityShift = mapOf("AMBITIOUS" to 1))),
                        ch("og12_b", "البقاء مراقباً مستقلاً بمساعدة شبكة التجار", "Stay independent backed by the merchant network",
                            "تغادر العصابات ومعك مال وعلاقات وتفتح باب جيانغهو.", "You depart alley gangs with coin, allies, and Jianghu access.",
                            fx = StoryEffects(silverDelta = 40, merchantRepDelta = 8, unlockJianghuTier = true, addFlags = listOf("ORPHAN_GANG_DONE")))
                    )
                )
            )
        ),

        // 1B: ORPHAN_SWORD (14 nodes)
        buildArc(
            arcId = "ORPHAN_SWORD",
            backgroundId = "ORPHAN",
            titleAr = "المزارع صاحب السيف الرمادي",
            titleEn = "The Gray-Sword Cultivator",
            hintAr = "احتم المطر قرب المباني المهجورة خارج السوق كيتيم.",
            hintEn = "Take shelter from cold rain near ruined buildings as an Orphan.",
            specs = listOf(
                NodeSpec(1, "المطر البارد", "Cold Rain",
                    "تحتمي قرب مبنى مهجور أثناء المطر، فتجد رجلاً يرتدي ثياباً رمادية عادية ويحمل سيفاً بلا زخارف.",
                    "Sheltering from cold rain in a ruin, you find a plain-clothed man in gray holding an unadorned sword.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os1_a", "الجلوس بهدوء في الزاوية المقابلة", "Sit quietly in the opposite corner",
                            "يلاحظ هدوءك دون أن ينطق بكلمة.", "He notices your composure without speaking.",
                            fx = StoryEffects(smartsDelta = 1, addFlags = listOf("OS_QUIET_START"), personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("os1_b", "التحديق في السيف لمعرفة إن كان من طائفة", "Study the sword for sect markings",
                            "ترى نصلاً رمادياً نظيفاً خالياً من أي شارة.", "The blade bears no crest or ornament at all.",
                            fx = StoryEffects(comprehensionDelta = 2, addFlags = listOf("OS_STUDIED_BLADE"), personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "الغريب المصاب", "The Weary Stranger",
                    "يبدو الرجل متعباً ومصاباً إصابة طفيفة، لكنه لا يطلب مساعدة من أحد.",
                    "The man seems weary and lightly wounded, yet asks for nothing.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os2_a", "تقديم قليل من الماء وخرقة نظيفة له", "Offer him water and a clean rag",
                            "يقبل الماء بإيماءة صامتة لا تُنسى.", "He accepts the water with a silent, measured nod.",
                            
                            fx = StoryEffects(karmaDelta = 5, hiddenRepDelta = 3, addFlags = listOf("OS_SHARED_WATER"), personalityShift = mapOf("MERCIFUL" to 1))),
                        ch("os2_b", "مراقبته من بعيد دون اقتراب", "Watch from a safe distance",
                            "تحفظ سلامتك وتلاحظ انتظام تنفسه الغريب.", "You stay cautious and notice his steady breathing.",
                            fx = StoryEffects(smartsDelta = 2, addFlags = listOf("OS_WATCHED_FAR"), personalityShift = mapOf("SUSPICIOUS" to 1)))
                    )
                ),
                NodeSpec(3, "السيف الصامت", "The Silent Sword",
                    "يضع الرجل السيف بجانبه. لا يحمل السيف أي نقش أو شارة طائفة، ومع ذلك يبرد الهواء قرب نصله.",
                    "He rests the sword beside him. Without crest or ornament, the air around its edge still feels crisp.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os3_a", "الاحتفاظ بمسافة محترمة وعدم سؤاله", "Keep respectful silence",
                            "تتعلم الصبر في حضور الغموض.", "You learn patience in the presence of mystery.",
                            fx = StoryEffects(comprehensionDelta = 2, personalityShift = mapOf("PATIENT" to 1))),
                        ch("os3_b", "الهمس بسؤال: هل هذا سيف حديد عادي؟", "Ask softly if it is an ordinary iron blade",
                            "يجيبك بنظرة فاحصة دون أن يكشف شيئاً.", "He answers with a quiet glance that reveals nothing.",
                            
                            fx = StoryEffects(charismaDelta = 2, hiddenRepDelta = 1))
                    )
                ),
                NodeSpec(4, "سؤال بسيط", "A Simple Question",
                    "يسألك الرجل بصوت هادئ: لماذا تعيش في الشوارع؟ لا يعرض عليك تلمذة ولا تقنية، بل يقيس نظرتك للحياة.",
                    "He asks calmly why you live in the streets—not offering mentorship, only weighing your mind.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os4_a", "أعيش لأقف على قدميّ دون أن أركع لأحد", "I survive so I never kneel to anyone",
                            "يومئ ببطء كأن الإجابة راقت له.", "He gives a slow nod as if the answer suited him.",
                            
                            fx = StoryEffects(smartsDelta = 2, hiddenRepDelta = 3, addFlags = listOf("OS_GOOD_IMPRESSION"), personalityShift = mapOf("AMBITIOUS" to 1))),
                        ch("os4_b", "لأنني لم أجد مكاناً أصدق من الطرقات بعد", "Because I have found no truer home than the road",
                            "يصمت طويلاً ثم يراقب المطر.", "He remains silent for a while, watching the rain.",
                            fx = StoryEffects(comprehensionDelta = 2, personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(5, "أثر السيف", "Trace of the Sword",
                    "تلاحظ في التراب خارج المأوى خطاً مستقيماً دقيقاً، كأن شيئاً حاداً شقّ الهواء دون أن يلمس الأرض فعلاً.",
                    "Outside the shelter you spot a razor-straight line in the dirt, as if something sharp cut the air above it.",
                     canBeMissed = true, expiresAfterDays = 2,
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os5_a", "تتبع الأثر وفحص زاوية القطع", "Trace the mark and examine its angle",
                            "تُسجل ملاحظة «أثر السيف» وتكتشف طريقة غير مألوفة لتدفق القوة.", "You log 'Sword Trace' and glimpse an unusual flow of force.",
                            
                            fx = StoryEffects(comprehensionDelta = 6, smartsDelta = 3, addFlags = listOf("OS_TRACED_SWORD"), addNoteAr = "أثر السيف: قطع الهواء دون لمس الأرض.", addNoteEn = "Sword Trace: severed air without touching earth.", personalityShift = mapOf("CURIOUS" to 2))),
                        ch("os5_b", "تجاهل الأثر لتوفير طاقتك", "Ignore the trace and conserve energy",
                            "تحتفظ بحذرك وتنصرف بصمت، لكن فرصتك في فهم الأثر تتضاءل.", "You depart cautiously without risk, though later insight grows harder.",
                            fx = StoryEffects(addFlags = listOf("OS_IGNORED_TRACE")))
                    )
                ),
                NodeSpec(6, "الاختبار غير المعلن", "The Unspoken Test",
                    "يطلب الرجل منك إعادة صرة نقود سقطت من مسافر عند البوابة أو اختيار الطريق الأقل ضرراً وسط الزحام.",
                    "He asks you to return a dropped traveler's pouch at the gate, testing how you judge trouble and fairness.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os6_a", "إعادة الصرة كاملة لصاحبها دون أخذ أجر", "Return the pouch intact without reward",
                            "يرى الرجل أنك لم تُغوَ بالمال الرخيص.", "The swordsman sees you are not swayed by petty coin.",
                            
                            fx = StoryEffects(karmaDelta = 8, localRepDelta = 4, hiddenRepDelta = 4, addFlags = listOf("OS_PASSED_TEST"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("os6_b", "إعادتها مع طلب مكافأة صغيرة لجهدك", "Return it while negotiating a small finder's fee",
                            "يرى فيك واقعية حذرة وإن لم تكن مثالية.", "He sees pragmatic shrewdness rather than idealism.",
                            fx = StoryEffects(silverDelta = 15, karmaDelta = 2, addFlags = listOf("OS_PRAGMATIC_TEST"), personalityShift = mapOf("OPPORTUNISTIC" to 1)))
                    )
                ),
                NodeSpec(7, "حارس السوق", "The Market Guard",
                    "يعترض حارس محلي متغطرس طريق الرجل الرمادي ويسخر من ثيابه البسيطة.",
                    "An arrogant local guard blocks the gray-clad man and mocks his plain clothes.",
                    present = listOf("صاحب السيف الرمادي", "حارس السوق"),
                    choices = listOf(
                        ch("os7_a", "الوقوف بجانبه وتحذير الحارس من التمادي", "Stand beside him and warn the guard",
                            "تُظهر شجاعة نادرة، ويقدّر الغريب موقفك.", "You show rare courage and the stranger remembers it.",
                            
                            fx = StoryEffects(jianghuRepDelta = 3, hiddenRepDelta = 4, addFlags = listOf("OS_STOOD_WITH_GRAY"), personalityShift = mapOf("LOYAL" to 1), triggerCombatEncounterId = "enc_corrupt_town_guard")),
                        ch("os7_b", "المراقبة بصمت لرؤية تصرف الغريب", "Watch quietly to see how he handles it",
                            "تراقب حركته الدقيقة قبل أن يتحرك الحارس.", "You observe his subtle poise before the guard moves.",
                            fx = StoryEffects(smartsDelta = 2, comprehensionDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(8, "ضربة واحدة", "One Strike",
                    "في لمح البصر، يختل توازن الحارس ويسقط سلاحه أرضاً دون قطرة دم. يقف الشهود مذهولين لا يفهمون ما حدث.",
                    "In a blink, the guard loses his balance and drops his halberd without a drop of blood. Bystanders stare in disbelief.",
                    present = listOf("صاحب السيف الرمادي", "حارس السوق", "الشهود"),
                    choices = listOf(
                        ch("os8_a", "التركيز على موضع قدمه لحظة الحركة", "Focus on his footwork during that instant",
                            "تدرك أن القوة بدأت من الثبات لا من الذراع.", "You realize the strike came from stillness, not brute arm force.",
                            fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 8, addNoteAr = "ضربة بلا دم تعتمد على التوقيت والتوازن.", addNoteEn = "Bloodless strike driven by timing and balance.")),
                        ch("os8_b", "استغلال الذهول لمساعدة الرجل على المغادرة", "Use the stunned silence to slip away with him",
                            "تبتعدان عن الأنظار نحو طرف البلدة الهادئ.", "You both slip away toward the quiet edge of town.",
                            fx = StoryEffects(hiddenRepDelta = 3, smartsDelta = 2))
                    )
                ),
                NodeSpec(9, "رفض التفسير", "Refusal to Explain",
                    "تسأله: من أنت ومن أي طائفة؟ يكتفي بالرد: «الاسم لا يقطع الحديد، والانتماء لا يصنع التوازن».",
                    "You ask who he is and which sect he serves. He replies only: 'A name cuts no iron, and a banner grants no balance.'",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os9_a", "السكوت وتقبّل إجابته دون إلحاح", "Accept his answer without pressing further",
                            "يحترم ضبط نفسك ويستعد لترك كلمة أخيرة.", "He respects your restraint and prepares a brief lesson.",
                            fx = StoryEffects(comprehensionDelta = 3, personalityShift = mapOf("PATIENT" to 1))),
                        ch("os9_b", "تذكيره بأثر السيف في التراب", "Mention the sword mark you examined earlier",
                            "تضيق عيناه لحظة ثم يعترف بحدة ملاحظتك.", "His eyes narrow briefly before acknowledging your keen sight.",
                            reqFlag = "OS_TRACED_SWORD",
                            fx = StoryEffects(comprehensionDelta = 5, hiddenRepDelta = 4, addFlags = listOf("OS_IMPRESSED_GRAY")))
                    )
                ),
                NodeSpec(10, "درس قصير", "A Brief Lesson",
                    "يشرح لك مبدأً واحداً عن «توازن النفس قبل تحريك النصل» من دون تعليم تقنية كاملة.",
                    "He explains a single principle—'poise of breath before motion of steel'—without imparting a full technique.",
                    present = listOf("صاحب السيف الرمادي"),
                    choices = listOf(
                        ch("os10_a", "حفظ المبدأ في سجل المعرفة والتدرب عليه", "Commit the principle to your knowledge journal",
                            "تضيف مبدأ التوازن الرمادي وتتحسن كفاءة الدانتيان مستقبلاً.", "You gain the Gray Poise principle for future training.",
                            
                            fx = StoryEffects(comprehensionDelta = 6, smartsDelta = 3, dantianPurityDelta = 4, addFlags = listOf("OS_LEARNED_PRINCIPLE"), addNoteAr = "مبدأ السيف الرمادي: توازن النفس قبل النصل.", addNoteEn = "Gray Sword Principle: poise before blade.")),
                        ch("os10_b", "مراجعة وضعك الجسدي في ضوء نصيحته", "Apply his advice to steady your breathing",
                            "تشعر بانفراج في صدرك وتحسّن في صحتك.", "Your breathing deepens and your body steadies.",
                            fx = StoryEffects(healthDelta = 8, qiDelta = 4, addFlags = listOf("OS_LEARNED_PRINCIPLE")))
                    )
                ),
                NodeSpec(11, "اختفاء", "Vanished Before Dawn",
                    "تستيقظ قبل الفجر فلا تجد الرجل الرمادي ولا سيفه؛ لم يترك وراءه كنزاً مجانياً ولا رسالة وداع.",
                    "You wake before dawn to find the gray-clad man gone—no gifted sword, no easy treasure, no farewell.",
                    choices = listOf(
                        ch("os11_a", "جمع أغراضك وحفظ المكان في ذاكرتك", "Gather your things and remember this ruin",
                            "تتعلم الاعتماد على نفسك لا على معجزات الغرباء.", "You learn to rely on yourself rather than waiting for saviors.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("PATIENT" to 1))),
                        ch("os11_b", "فحص الأرض مجدداً بحثاً عن أثر رحيله", "Inspect the ground for the direction he took",
                            "تجد أثر خطاه يتجه نحو الجبال الشرقية.", "His faint footprints lead toward the eastern peaks.",
                            
                            fx = StoryEffects(addFlags = listOf("OS_EAST_CLUE"), addNoteAr = "اتجه صاحب السيف الرمادي شرقاً نحو غابة التشي.", addNoteEn = "The Gray Swordsman headed east toward Chi Forest."))
                    )
                ),
                NodeSpec(12, "إشاعة متناقضة", "Contradictory Rumors",
                    "تسمع روايات متضاربة في النُزل: من يقول إن مبارزاً رمادياً هزم شيخاً فاسداً، ومن يدعي أنه شبح.",
                    "In the inns you hear conflicting tales: some claim a gray swordsman bested a corrupt elder, others say he is a phantom.",
                    choices = listOf(
                        ch("os12_a", "الإنصات للتفاصيل الحقيقية بين الإشاعات", "Sift truth from exaggeration",
                            "تربط الأخبار بسلاسل الجبال القريبة.", "You connect the sightings to nearby cultivation foothills.",
                            
                            fx = StoryEffects(smartsDelta = 3, jianghuRepDelta = 2, addFlags = listOf("OS_TRACKED_RUMOR"))),
                        ch("os12_b", "عدم نشر أي كلمة عما رأيته", "Keep what you saw to yourself",
                            "تحمي سرك من أعين المتطفلين.", "You protect your secret from prying ears.",
                            fx = StoryEffects(hiddenRepDelta = 3, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(13, "لقاء ثانٍ محتمل", "A Possible Second Meeting",
                    "في سوق حدودي، تلمح ظلاً رمادياً عند جسر الحجر. تذكرك للمبدأ وأثر السيف يحدد إن كنت ستدركه.",
                    "At a border crossing, you glimpse a gray sleeve by the stone bridge. Remembering his principle shapes this moment.",
                    present = listOf("صاحب السيف الرمادي؟"),
                    choices = listOf(
                        ch("os13_a", "إظهار وقفة التوازن التي تعلمتها عند مروره", "Show the balanced stance you practiced as he passes",
                            "يلتفت للحظة ويعترف بك بصمت، مانحاً إياك لقباً ومؤشراً لجيانغهو.", "He glances back, recognizing your stance, and acknowledges you silently.",
                            reqFlag = "OS_LEARNED_PRINCIPLE",
                            fx = StoryEffects(hiddenRepDelta = 6, jianghuRepDelta = 6, addAllyName = "صاحب السيف الرمادي", addTitleId = "title_gray_sword_echo", addTitleAr = "صاحب السيف الرمادي", addTitleEn = "Bearer of the Gray Sword", addFlags = listOf("OS_SECOND_ENCOUNTER"))),
                        ch("os13_b", "الانحناء باحترام وتركه يعبر بسلام", "Bow respectfully and let him pass",
                            "تترك انطباعاً ناضجاً دون تطفل.", "You leave a mature impression without intruding.",
                            fx = StoryEffects(comprehensionDelta = 4, charismaDelta = 2))
                    )
                ),
                NodeSpec(14, "أثر لا إجابة", "A Trace, Not an Answer",
                    "ينتهي مسار البداية من دون كشف كامل لهوية الرجل، لكنك الآن تحمل مبدأً وخيطاً مفتوحاً إلى جيانغهو وعالم المزارعين.",
                    "The arc closes without fully unmasking the stranger, leaving you with a principle and an open thread into Jianghu and cultivation.",
                    choices = listOf(
                        ch("os14_a", "التوجه إلى جيانغهو لصقل مبدأ السيف", "Enter Jianghu to temper the sword principle",
                            "تنتقل إلى جيانغهو وتبدأ رحلتك المستقلة.", "You step into Jianghu to forge your own path.",
                            fx = StoryEffects(cultivationProgressDelta = 15, unlockJianghuTier = true, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 15, worldMemoryTag = "لقاء صاحب السيف الرمادي في ليالي اليتم"))
                    )
                )
            )
        ),

        // 2A: PEASANT_DEMON (12 nodes)
        buildArc(
            arcId = "PEASANT_DEMON",
            backgroundId = "PEASANT",
            titleAr = "بيع اللاعب إلى طائفة شيطانية",
            titleEn = "Sold to a Demonic Sect",
            hintAr = "تبدأ أزمة الجفاف والديون لابن العائلة الفلاحية الفقيرة.",
            hintEn = "Starts during a harvest failure for a Poor Peasant.",
            specs = listOf(
                NodeSpec(1, "محصول فاشل", "Failed Harvest",
                    "يضرب الصقيع حقول القرية فتخسر عائلتك معظم المحصول وتستحق ديون البذور فوراً.",
                    "Frost ruins the fields, leaving your peasant family unable to pay seed debts.",
                    present = listOf("الأب", "الأم"),
                    choices = listOf(
                        ch("pd1_a", "العمل ليلاً ونهاراً لإنقاذ ما تبقى من الحقل", "Work tirelessly to salvage the remaining crop",
                            "تُنهك جسدك لكنك تخفف وطأة الجوع أياماً.", "You exhaust yourself but delay starvation briefly.",
                            
                            fx = StoryEffects(healthDelta = -4, smartsDelta = 2, localRepDelta = 3, personalityShift = mapOf("PATIENT" to 1))),
                        ch("pd1_b", "مواجهة جابي القرية لطلب مهلة", "Confront the village collector for an extension",
                            "يرفض الجابي بسخرية لكنه يشير إلى وسيط عابر.", "The collector mocks your plea and mentions a traveling broker.",
                            
                            fx = StoryEffects(charismaDelta = 2, addFlags = listOf("PD_MET_COLLECTOR")))
                    )
                ),
                NodeSpec(2, "الزائر الغريب", "The Strange Broker",
                    "يصل وسيط أنيق الثياب يعرض تسوية ديون العائلة كلها مقابل إرسالك للعمل في «جبل هادئ» بعيد.",
                    "A well-dressed broker offers to clear the family debt if you work at a distant mountain estate.",
                    present = listOf("الوسيط الغريب", "الأب"),
                    choices = listOf(
                        ch("pd2_a", "القبول لحماية العائلة من التشرد", "Accept the offer to save your family",
                            "تحصل عائلتك على الفضة وتغادر مع الوسيط فجراً.", "Your family receives silver and you depart at dawn.",
                            fx = StoryEffects(karmaDelta = 5, addFlags = listOf("PD_SACRIFICED_SELF"), personalityShift = mapOf("LOYAL" to 2))),
                        ch("pd2_b", "اشتراط أخذ مال إضافي قبل المغادرة", "Demand extra silver upfront for your parents",
                            "يوافق الوسيط ببرود ويزداد حذرك منه.", "He pays coldly, sharpening your suspicion.",
                            
                            fx = StoryEffects(silverDelta = 20, addFlags = listOf("PD_BARGAINED"), personalityShift = mapOf("OPPORTUNISTIC" to 1)))
                    )
                ),
                NodeSpec(3, "الرحيل", "The Truth on the Road",
                    "بعد أيام من السفر عبر ممرات مظلمة، تكتشف أن الجهة طائفة شيطانية وأن العودة مستحيلة الآن.",
                    "After days through shadowed passes, you realize your destination is a Demonic Sect with no easy return.",
                    present = listOf("الوسيط الغريب", "حراس الطائفة"),
                    choices = listOf(
                        ch("pd3_a", "كتم الصدمة ومراقبة مخارج الوادي", "Hide your shock and memorize the valley exits",
                            "تحتفظ بهدوئك وتبدأ جمع الخيوط بصمت.", "You keep calm and quietly study the terrain.",
                            fx = StoryEffects(smartsDelta = 4, addFlags = listOf("PD_MAPPED_VALLEY"), personalityShift = mapOf("CAUTIOUS" to 2))),
                        ch("pd3_b", "محاولة الفرار قبل الوصول للبوابة", "Attempt to flee before reaching the gate",
                            "يُمسك بك الحراس وتُعاقب بضربة تحذيرية.", "Guards catch you and deliver a harsh warning blow.",
                            fx = StoryEffects(healthDelta = -10, addInjuryId = "inj_rib_bruise", personalityShift = mapOf("RECKLESS" to 1), triggerCombatEncounterId = "enc_demonic_enforcer"))
                    )
                ),
                NodeSpec(
                    4, "ساحة التلاميذ", "Courtyard of Initiates",
                    "تصل إلى ساحة التلاميذ الجدد، فتتعرف إلى تلميذ قاسٍ يدعى «غو» وآخر صامت يدعى «مينغ» يحاول النجاة.",
                    "In the outer courtyard you meet a ruthless initiate named Gu and a quiet survivor named Ming.",
                    present = listOf("غو القاسي", "مينغ الصامت"),
                    choices = listOf(
                        ch("pd4_a", "مشاركة مينغ حصة الطعام وبناء تحالف حذر", "Share rations with Ming for cautious solidarity",
                            "يصبح مينغ عينك داخل الساحة.", "Ming becomes a quiet ally inside the courtyard.",
                            
                            fx = StoryEffects(addAllyName = "مينغ (تلميذ منبوذ)", demonicRepDelta = 1, addFlags = listOf("PD_ALLY_MING"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("pd4_b", "التنافس أمام المشرفين لتفادي سخرية غو", "Show ruthlessness during drills to deter Gu",
                            "يتجنبك غو لكن المشرفين يسجلون طموحك.", "Gu backs off and overseers mark your ambition.",
                            fx = StoryEffects(demonicRepDelta = 4, karmaDelta = -3, personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(5, "المهمة الأولى", "The First Task",
                    "تُكلف بنقل جرار أعشاب سامة. تدرك أن الطائفة لا تكترث بالضعفاء إلا بقدر نفعهم.",
                    "Assigned to haul toxic herb jars, you see the sect values weaklings strictly by utility.",
                    choices = listOf(
                        ch("pd5_a", "تنفيذ المهمة بدقة لتجنب الأذى", "Complete the task meticulously",
                            "تكسب نقطة قبول وتتعرف على الأعشاب القاسية.", "You earn tolerance and basic herb familiarity.",
                            
                            fx = StoryEffects(smartsDelta = 3, demonicRepDelta = 3)),
                        ch("pd5_b", "استغلال النقل لفحص أختام المخزن", "Inspect the storehouse seals while hauling",
                            "تتعلم شيئاً عن أساليب الروح والتلوث.", "You glimpse notes about contamination and seals.",
                            
                            fx = StoryEffects(comprehensionDelta = 4, dantianImpuritiesDelta = 4, addFlags = listOf("PD_SAW_SEALS")))
                    )
                ),
                NodeSpec(6, "ملف الطائفة الصالحة", "Dossier on the Righteous Sect",
                    "تسمع عن نزاع قديم مع طائفة صالحة مجاورة، ويبدأ المسؤولون بتقييم صلاحيتك كرسول أو متسلل.",
                    "You learn of an old feud with a nearby Righteous Sect as overseers weigh using you as a messenger or infiltrator.",
                    choices = listOf(
                        ch("pd6_a", "إظهار الطاعة السطحية لكسب وقت إضافي", "Display surface obedience to buy time",
                            "يرتفع اطمئنان المشرف نحوك.", "Your overseer lowers his guard slightly.",
                            fx = StoryEffects(demonicRepDelta = 3, smartsDelta = 2)),
                        ch("pd6_b", "استشارة مينغ سراً حول خرائط الحدود", "Consult Ming secretly about border routes",
                            "يخبرك مينغ عن ممر مهجور نحو الشمال.", "Ming reveals a forgotten northern trail.",
                             reqFlag = "PD_ALLY_MING",
                            fx = StoryEffects(addFlags = listOf("PD_ESCAPE_ROUTE"), addNoteAr = "طريق هروب عبر الممر الشمالي.", addNoteEn = "Escape route via northern pass."))
                    )
                ),
                NodeSpec(7, "العرض", "The Infiltration Offer",
                    "يعرض عليك المشرف التسلل إلى الطائفة الصالحة بصفة خادم عادي مقابل رفع مرتبتك ومنحك أساساً في التشي.",
                    "An elder offers to send you into the Righteous Sect disguised as a servant in exchange for advancement.",
                    present = listOf("مشرف الطائفة الشيطانية"),
                    choices = listOf(
                        ch("pd7_a", "قبول مهمة التسلل كفرصة للخروج", "Accept the infiltration to escape the valley",
                            "تنطلق نحو أراضي الطائفة الصالحة بهوية مزدوجة.", "You travel to the Righteous Sect with a double identity.",
                            fx = StoryEffects(silverDelta = 25, demonicRepDelta = 5, addFlags = listOf("PD_ACCEPTED_SPY"))),
                        ch("pd7_b", "تقبّلها مع نية سرية لإفشال الخطة لاحقاً", "Accept outwardly while planning to sabotage it",
                            "تخفي نيتك وتحتفظ ببوصلة أخلاقك.", "You conceal your true intent carefully.",
                            fx = StoryEffects(smartsDelta = 3, hiddenRepDelta = 4, addFlags = listOf("PD_DOUBLE_AGENT"), personalityShift = mapOf("SUSPICIOUS" to 1)))
                    )
                ),
                NodeSpec(8, "الوجه الآخر", "The Other Face",
                    "عند وصولك إلى الطائفة الصالحة تلاحظ أن أفرادها ليسوا مثاليين: بعضهم متعصب متكبر وبعضهم يطبق العدالة بصدق.",
                    "Inside the Righteous Sect, you see mixed faces: some proud zealots, others genuinely devoted to justice.",
                    present = listOf("شيخ البوابة الصالح"),
                    choices = listOf(
                        ch("pd8_a", "مراقبة التناقض وبناء ثقة التلاميذ البسطاء", "Befriend humble outer disciples",
                            "تربح قبولاً لدى البسطاء في الطائفة الصالحة.", "You gain genuine goodwill among ordinary disciples.",
                            
                            fx = StoryEffects(righteousRepDelta = 5, charismaDelta = 3, addFlags = listOf("PD_LIKED_BY_RIGHTEOUS"))),
                        ch("pd8_b", "التركيز على حفظ مواضع الحراسة والجدول", "Focus strictly on patrol timings",
                            "تجمع تفاصيل عملية دون الارتباط بأحد.", "You gather cold logistics without attachment.",
                            fx = StoryEffects(smartsDelta = 3, demonicRepDelta = 2, personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(9, "بوابة الثقة", "Gate of Trust",
                    "تتطور المهمة: يُطلب منك فتح بوابة الطائفة الصالحة ليلاً لمجموعة شيطانية. هذا قرار سياسي يغيّر ولاء الأطراف بالكامل.",
                    "Your handlers order you to unbar the Righteous Sect's side gate at night—a narrative turning point that shifts loyalties.",
                    present = listOf("مبعوث شيطاني", "شيخ البوابة الصالح"),
                    choices = listOf(
                        ch("pd9_a", "تنفيذ المهمة وفتح البوابة للمجموعة", "Carry out the order and open the gate",
                            "تنكسر حماية الطائفة الصالحة وتثبت ولاءك للشيطانية.", "The sect's outer defense fails and the Demonic Sect rewards you.",
                            
                            fx = StoryEffects(demonicRepDelta = 15, righteousRepDelta = -20, karmaDelta = -18, silverDelta = 80, addFlags = listOf("PD_BETRAYED_GATE"), worldMemoryTag = "خيانة بوابة الطائفة الصالحة ليلاً", personalityShift = mapOf("OPPORTUNISTIC" to 2))),
                        ch("pd9_b", "تحذير الطائفة الصالحة وإفشال الخطة", "Warn the Righteous Sect and foil the plot",
                            "تُسقط الكمين وتكسب امتنان الصالحين، لكن الطائفة الشيطانية تطاردك.", "You thwart the ambush, earning Righteous gratitude and Demonic wrath.",
                            
                            fx = StoryEffects(righteousRepDelta = 16, demonicRepDelta = -20, karmaDelta = 15, addEnemyName = "مبعوث الطائفة الشيطانية", addTitleId = "title_gate_guardian", addTitleAr = "حافظ البوابة", addTitleEn = "Gate Guardian", addFlags = listOf("PD_SAVED_GATE"), worldMemoryTag = "إنقاذ بوابة الطائفة الصالحة من كمين ليلي", personalityShift = mapOf("LOYAL" to 2), triggerCombatEncounterId = "enc_demonic_envoy")),
                        ch("pd9_c", "إفساد الإشارة سراً دون إعلان هويتك لأي طرف", "Sabotage the signal quietly without exposing yourself",
                            "تفشل العملية دون أن يثبت عليك أي طرف خيانة صريحة.", "The raid stalls while neither side has proof against you.",
                             minSmarts = 35,
                            fx = StoryEffects(hiddenRepDelta = 8, smartsDelta = 4, addFlags = listOf("PD_SABOTAGED_QUIETLY")))
                    )
                ),
                NodeSpec(10, "كشف الأثر", "Uncovered Trail",
                    "يلاحظ أحد التلاميذ تناقضاً في أوراق دخولك للخدمة، والشكوك تدور حولك قبل الفجر.",
                    "A disciple spots an inconsistency in your entry papers, and suspicion closes in before dawn.",
                    choices = listOf(
                        ch("pd10_a", "التغطية على التناقض بحجة فقر القرية وغياب السجلات", "Cover it up with a story of lost village records",
                            "تشتري لنفسك يوماً إضافياً بفضل هدوئك.", "You buy time with a steady excuse.",
                            
                            fx = StoryEffects(charismaDelta = 3)),
                        ch("pd10_b", "جمع حاجاتك والاستعداد للرحيل السريع", "Pack quickly and prepare to flee",
                            "تتجنب الحبس لكنك تترك وراءك كل غطاء.", "You avoid capture while abandoning your cover.",
                            fx = StoryEffects(addFlags = listOf("PD_PREPARED_FLIGHT"), personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(11, "انكشاف النية", "Intent Revealed",
                    "تنكشف خيوط ما حدث عند البوابة: إما أن تُكافأ في الظل، أو تلاحقك مطاردة قاسية، أو تقطع صلتك بهم تماماً.",
                    "Consequences of the gate decision arrive: shadowy promotion, ruthless pursuit, or clean severance.",
                    choices = listOf(
                        ch("pd11_a", "مواجهة الموقف وتحمّل عواقب قرارك بشجاعة", "Face the fallout head-on",
                            "تخرج مصاباً أو مرفوع الرأس بدرس لا يُنسى.", "You emerge scarred or honored with a lasting lesson.",
                            fx = StoryEffects(healthDelta = -6, cultivationProgressDelta = 12, comprehensionDelta = 4)),
                        ch("pd11_b", "الانسحاب عبر الممر الجبلي قبل إغلاق الطرق", "Slip through the mountain pass before roads lock",
                            "تنجو بحياتك وتتجه نحو جيانغهو.", "You escape safely toward Jianghu.",
                            
                            fx = StoryEffects(smartsDelta = 2, jianghuRepDelta = 4))
                    )
                ),
                NodeSpec(12, "طريق الانفصال", "Path of Parting",
                    "ينتهي مسار الطائفة. لا توجد نهاية مثالية بلا ثمن: تبقى في الظلال أو تهرب إلى جيانغهو أو تعمل وسيط معلومات.",
                    "The sect chapter concludes—no painless perfection: remain in the shadows, flee to Jianghu, or trade secrets.",
                    choices = listOf(
                        ch("pd12_a", "الهرب إلى جيانغهو وبدء طريق مقاتل حر", "Flee into Jianghu as a free martial wanderer",
                            "تفتح مرحلة جيانغهو حاملاً تجربة قاسية ومناعة ضد الخداع.", "You enter Jianghu hardened against manipulation.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 6, smartsDelta = 3, addFlags = listOf("PEASANT_DEMON_DONE"))),
                        ch("pd12_b", "الاحتفاظ باتصال حذر مع الطائفة في الظل", "Keep covert ties while roaming Jianghu",
                            "تدخل جيانغهو بموارد إضافية وسمعة مريبة.", "You enter Jianghu with extra coin and dark ties.",
                            fx = StoryEffects(unlockJianghuTier = true, silverDelta = 50, demonicRepDelta = 6, addFlags = listOf("PEASANT_DEMON_DONE")))
                    )
                )
            )
        ),

        // 2B: PEASANT_FALSE_MASTER (12 nodes)
        buildArc(
            arcId = "PEASANT_FALSE_MASTER",
            backgroundId = "PEASANT",
            titleAr = "الشيخ المزيف",
            titleEn = "The False Elder",
            hintAr = "تلتقي شيخاً رحالة قرب حقول القرية كابن عائلة فلاحية.",
            hintEn = "Meet a boastful wandering elder near the fields as a Poor Peasant.",
            specs = listOf(
                NodeSpec(1, "الرجل العجوز", "The Old Wanderer",
                    "تلتقي رجلاً مسناً أشعث اللحية يدعي أنه معلم عظيم هجر الطوائف الكبرى ويبحث عن تلميذ نادر.",
                    "You meet a scruffy old man claiming to be a fallen grandmaster seeking one worthy disciple.",
                    present = listOf("الشيخ هو المزيف"),
                    choices = listOf(
                        ch("pfm1_a", "الاستماع إليه بأدب مع شيء من الشك", "Listen politely while staying skeptical",
                            "تترك الباب موارباً وتراقب كلماته.", "You keep the door open while watching his claims.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("SUSPICIOUS" to 1))),
                        ch("pfm1_b", "إطعامه قليلاً من الطعام المتواضع", "Offer him a small portion of simple food",
                            "يمتن الرجل ويبدأ بسرد قصص مبالغ فيها.", "He thanks you warmly and launches into grand tales.",
                            
                            fx = StoryEffects(karmaDelta = 3, addAllyName = "الشيخ هو"))
                    )
                ),
                NodeSpec(2, "الوعد الكبير", "The Grand Promise",
                    "يصف الرجل تقنيات سماوية وكنوزاً قديمة مدفونة، لكنه يطلب طعاماً وبعض الفضة «لاختبار إخلاص التلميذ».",
                    "He boasts of heavenly manuals and ancient vaults, yet asks for food and silver to 'test sincerity.'",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm2_a", "دفع مبلغ رمزي صغير لاختبار نواياه", "Pay a tiny sum to see what he delivers",
                            "يأخذ الفضة بلهفة مريبة ويعدك بالبدء غداً.", "He pockets the coin eagerly and promises lessons tomorrow.",
                            fx = StoryEffects(silverDelta = -8, smartsDelta = 1, addFlags = listOf("PFM_PAID_ONCE"))),
                        ch("pfm2_b", "رفض الدفع وطلب رؤية برهان عملي أولاً", "Refuse payment until seeing real skill",
                            "يتلعثم قليلاً ثم يغير الموضوع إلى «التواضع».", "He stammers and changes the topic to 'humility.'",
                            
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("PFM_DOUBTED_EARLY"), personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(3, "التلميذ الجديد", "The New Disciple",
                    "تساير الرجل لمعرفة حقيقته وتنضم إليه في الفجر. تنشأ علاقة أولية غير موثوقة.",
                    "You play along at dawn to uncover what he truly knows, forming a tenuous bond.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm3_a", "مراقبة حركاته اليومية بدقة", "Observe his daily habits closely",
                            "تكتشف أن وقفته الصباحية فيها أثر تدريب حقيقي قديم رغم كذبه.", "Despite his lies, his morning stance shows real old martial discipline.",
                            fx = StoryEffects(smartsDelta = 3, comprehensionDelta = 2)),
                        ch("pfm3_b", "تقليد وقفته بصمت دون جدال", "Imitate his posture silently",
                            "يقوى جسدك قليلاً رغم بساطة التمرين.", "Your body warms up slightly despite the plain drill.",
                            
                            fx = StoryEffects(healthDelta = 4))
                    )
                ),
                NodeSpec(4, "تدريب غريب", "Strange Conditioning",
                    "يعطيك تمارين غريبة لحمل الماء وتوازن الساق. بعضها مفيد للجسد، لكنها لا تنتمي لتقنية سماوية كما يزعم.",
                    "He assigns odd water-carrying and stance drills—good for conditioning, far from heavenly arts.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm4_a", "تنفيذ التمارين للاستفادة الجسدية الفعلية", "Do the drills for genuine physical benefit",
                            "تتحسن لياقتك وصحتك ببطء.", "Your stamina and physique improve steadily.",
                            
                            fx = StoryEffects(healthDelta = 6, cultivationProgressDelta = 6)),
                        ch("pfm4_b", "تدوين التناقض بين كلامه وفعله", "Note the mismatch between his boasts and drills",
                            "يتأكد لديك أنه يخفي خلفيته الحقيقية.", "You confirm he is hiding his actual past.",
                            fx = StoryEffects(smartsDelta = 3, addFlags = listOf("PFM_NOTED_FRAUD")))
                    )
                ),
                NodeSpec(5, "طلب جديد", "Another Request",
                    "يطلب الرجل مالاً آخر بحجة شراء أعشاب نادرة لصنع «إكسير فتح المسارات». مؤشر الاحتيال واضح الآن.",
                    "He asks for more coin to buy rare herbs for a 'meridian elixir.' The scam warning is unmistakable.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm5_a", "رفض الدفع ومطالبته بحقيقة الدواء", "Refuse and question the elixir",
                            "يتحول أسلوبه إلى استجداء واضح.", "His grand tone crumbles into pleading.",
                            fx = StoryEffects(smartsDelta = 2, addFlags = listOf("PFM_REFUSED_SCAM"))),
                        ch("pfm5_b", "شراء العشبة الرخيصة بنفسك لمراقبة رده", "Buy a cheap herb yourself to test his reaction",
                            "يكشف جهله بتركيب الحبوب المتقدمة.", "His reaction proves he knows nothing of real alchemy.",
                            
                            fx = StoryEffects(silverDelta = -5, smartsDelta = 4, addFlags = listOf("PFM_TESTED_HERB")))
                    )
                ),
                NodeSpec(6, "الشاهد", "The Witness",
                    "يلتقيك مسافر من بلدة مجاورة ويؤكد أن هذا العجوز احتال على حداد قبل أشهر.",
                    "A traveler from the next town claims the old man swindled a blacksmith months ago.",
                    present = listOf("المسافر الشاهد"),
                    choices = listOf(
                        ch("pfm6_a", "طلب تفاصيل الحادثة والأسلوب الذي اتبعه", "Ask for exact details of the past scam",
                            "تجمع شهادة متكاملة قبل المواجهة.", "You collect solid testimony before confronting him.",
                            
                            fx = StoryEffects(smartsDelta = 3, localRepDelta = 2, addFlags = listOf("PFM_HAS_WITNESS"))),
                        ch("pfm6_b", "ترك المسافر وتدبير مواجهة مباشرة", "Thank the traveler and head back to confront him",
                            "تعود مسرعاً نحو النُزل.", "You hurry back toward the inn.",
                            fx = StoryEffects(personalityShift = mapOf("RECKLESS" to 1)))
                    )
                ),
                NodeSpec(7, "المواجهة", "The Confrontation",
                    "تواجه الشيخ هو بالتناقضات والشهادة. يتهرب في البداية ثم تنهار حيله تحت نظراتك.",
                    "You confront Elder Hu with the inconsistencies and testimony. He dodges at first, then falters.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm7_a", "إجباره على الاعتراف دون صراخ", "Press him calmly until he confesses",
                            "يتنهد طويلاً ويقر بجزء من الحقيقة.", "He sighs deeply and confesses part of the truth.",
                            
                            fx = StoryEffects(charismaDelta = 3, smartsDelta = 2, addFlags = listOf("PFM_CONFESSED"))),
                        ch("pfm7_b", "تهديده بإبلاغ الحرس إن لم يعد المال", "Threaten to call the watch unless he pays back",
                            "يرتجف ويعيد لك بعض الفضة المخفية.", "He trembles and hands back some hidden silver.",
                            fx = StoryEffects(silverDelta = 18, addFlags = listOf("PFM_THREATENED")))
                    )
                ),
                NodeSpec(8, "الحقيقة الناقصة", "Half the Truth",
                    "يتضح أنه محتال فعلاً، لكنه كان في شبابه مقاتلاً عادياً في إحدى الحاميات ويعرف مبدأً عملياً واحداً في الدفاع.",
                    "Though a fraud, he truly served as a garrison footman in his youth and knows one practical defensive principle.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm8_a", "سؤاله عن ذلك المبدأ الدفاعي الحقيقي", "Ask about that real garrison defense principle",
                            "يرى اهتمامك الصادق فيتغير صوته إلى الجدية.", "Seeing genuine interest, his tone turns earnest.",
                            fx = StoryEffects(comprehensionDelta = 4, smartsDelta = 2)),
                        ch("pfm8_b", "الاكتفاء بتسجيل الحقيقة وحفظ المسافة", "Record the truth and keep your distance",
                            "تحفظ كرامتك وتقرر عدم الانخداع مستقبلاً.", "You preserve your dignity and resolve never to be fooled.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(9, "القرار", "The Choice",
                    "أمامك الآن خيار واضح تجاه هذا المحتال البائس: فضحه أمام البلدة، أو أخذ ما تعلمته، أو مساعدته في مأزق قديم مقابل الصدق.",
                    "You must decide what to do with him: expose him, take what you learned and leave, or settle his old trouble for the full lesson.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm9_a", "فضحه أمام أهل البلدة لحماية الآخرين", "Expose him publicly to protect others",
                            "تعلو سمعتك المحلية لكنه يصبح خصماً حاقداً.", "Local citizens praise you while Hu turns bitter.",
                            
                            fx = StoryEffects(localRepDelta = 8, karmaDelta = 4, addEnemyName = "الشيخ هو المحتال", addFlags = listOf("PFM_EXPOSED"), triggerCombatEncounterId = "enc_debt_thug")),
                        ch("pfm9_b", "أخذ ما تعلمته ومسامحته مقابل مبدأ الحامية", "Spare him in exchange for teaching his real garrison drill",
                            "يستجيب لك ويعلمك بصدق لأول مرة.", "Relieved, he teaches you honestly for the first time.",
                            fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 8, addFlags = listOf("PFM_DEAL_STRUCK"), personalityShift = mapOf("MERCIFUL" to 1)))
                    )
                ),
                NodeSpec(10, "الدائنون", "The Creditors Arrive",
                    "يصل دائنون غاضبون يبحثون عن الرجل بسبب ديون قمار قديمة. تتغير النتيجة بحسب موقفك السابق.",
                    "Angry creditors arrive hunting him over old gambling debts. Your prior stance shapes what follows.",
                    present = listOf("الشيخ هو", "الدائنون"),
                    choices = listOf(
                        ch("pfm10_a", "التوسط لتهدئة الدائنين دون قتال", "Mediate between him and the creditors",
                            "يغادر الدائنون بوعد سداد متدرج.", "The creditors accept a staggered repayment promise.",
                            
                            fx = StoryEffects(charismaDelta = 4, jianghuRepDelta = 3, addFlags = listOf("PFM_MEDIATED"))),
                        ch("pfm10_b", "تركه يواجه ديونه بنفسه والابتعاد", "Step back and let him face his debts alone",
                            "يُجبر على العمل الشاق لسدادهم وتبتعد عن المشكلة.", "He is hauled away to work off debts while you stay clear.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(11, "آخر درس", "The Last Lesson",
                    "قبل الفراق، إن بقيت بجانبه يمنحك المبدأ الوحيد الحقيقي الذي يعرفه، وإن فضحته تنال مكافأة من الحداد السابق.",
                    "Before parting, loyalty yields his one authentic defensive principle, whereas exposing him brings the blacksmith's reward.",
                    present = listOf("الشيخ هو"),
                    choices = listOf(
                        ch("pfm11_a", "حفظ «مبدأ ثبات الحامية» في سجل المعرفة", "Record the 'Garrison Stability' principle",
                            "تُضيف مبدأ دفاعياً عملياً دون تقنيات مجانية مبالغ فيها.", "You gain a grounded defense principle without unearned miracles.",
                            
                            fx = StoryEffects(comprehensionDelta = 5, healthDelta = 4, addNoteAr = "مبدأ ثبات الحامية: امتصاص الدفعة بالكتف والقدم الخلفية.", addNoteEn = "Garrison Stability: absorb force through grounded stance.")),
                        ch("pfm11_b", "استلام شكر الحداد وتعويضك البسيط", "Collect the blacksmith's gratitude and coin",
                            "تسترد كرامتك مع مبلغ يفيدك في السفر.", "You recover silver useful for traveling.",
                            reqFlag = "PFM_EXPOSED",
                            fx = StoryEffects(silverDelta = 30, localRepDelta = 4))
                    )
                ),
                NodeSpec(12, "نهاية المعلم الكاذب", "End of the False Master",
                    "يفترق طريقكما نهائياً. لم تحصل على تقنية سماوية مجانية، بل على درس واقعي ومبدأ صلب وباب نحو جيانغهو.",
                    "Your paths part for good. No free heavenly art—only hard-earned discernment, one real principle, and the road to Jianghu.",
                    choices = listOf(
                        ch("pfm12_a", "الرحيل نحو مدارس جيانغهو بحذر ونضج", "Depart for Jianghu's martial schools with sharper judgment",
                            "تدخل مرحلة جيانغهو وقد أدركت ثمن التدريب الحقيقي.", "You step into Jianghu knowing the real price of mastery.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, smartsDelta = 3, addFlags = listOf("PEASANT_FALSE_MASTER_DONE")))
                    )
                )
            )
        ),

        // 3A: MIDDLE_REVENGE (17 nodes)
        buildArc(
            arcId = "MIDDLE_REVENGE",
            backgroundId = "MIDDLE_CLASS",
            titleAr = "مذبحة العائلة والانتقام من الطائفة الصالحة",
            titleEn = "Family Massacre & Revenge",
            hintAr = "تبدأ الحياة العائلية المستقرة لابن العائلة المتوسطة.",
            hintEn = "Begins during stable family life for a Middle-Class Family child.",
            specs = listOf(
                NodeSpec(1, "حياة مستقرة", "A Peaceful Home",
                    "تعيش في بيت عائلة «شو» مع والدك التاجر المحترم وأختك الصغرى التي تحفظ دفاتر العائلة.",
                    "You live peacefully in the Xu home with your respected father and younger sister who keeps family ledgers.",
                    present = listOf("الأب شو", "الأخت الصغرى لي"),
                    choices = listOf(
                        ch("mr1_a", "مساعدة والدك في ترتيب أوراق البيت", "Help your father organize household affairs",
                            "يتحدث معك عن علاقات المنطقة وثقة الجيران.", "He shares insight on local ties and neighbors.",
                            
                            fx = StoryEffects(smartsDelta = 2, localRepDelta = 3, addAllyName = "الأخت لي")),
                        ch("mr1_b", "التدرب في الفناء مع مرافقة حارس العائلة", "Train in the courtyard with the household guard",
                            "تتحسن لياقتك الأساسية.", "Your basic conditioning improves.",
                            
                            fx = StoryEffects(healthDelta = 4, cultivationProgressDelta = 4))
                    )
                ),
                NodeSpec(2, "ضيف الطائفة", "Sect Visitors",
                    "تصل مجموعة أنيقة من مبعوثي «طائفة النهر الصافي» الصالحة، وتطلب تبرعاً إلزامياً أو التنازل عن عقد أرض جبلية.",
                    "Envoys of the Clear River Righteous Sect arrive, demanding an 'obligatory donation' and a mountain deed.",
                    present = listOf("مبعوث طائفة النهر الصافي", "الأب شو"),
                    choices = listOf(
                        ch("mr2_a", "مراقبة تعابير المبعوث بصمت", "Watch the envoy's demeanor quietly",
                            "تلاحظ تكبّراً خفياً تحت شعارات الفضيلة.", "You notice cold arrogance beneath righteous slogans.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("SUSPICIOUS" to 1))),
                        ch("mr2_b", "السؤال بأدب عن سبب حاجة الطائفة للعقد", "Ask politely why the sect needs the deed",
                            "يرد المبعوث بضيق غير مخفي.", "The envoy bristles at being questioned.",
                            
                            fx = StoryEffects(charismaDelta = 2, righteousRepDelta = -2))
                    )
                ),
                NodeSpec(3, "الرفض", "The Refusal",
                    "يرفض والدك الطلب غير العادل متمسكاً بحق العائلة، دون أن يدرك مدى قسوة الفرع المحلي لتلك الطائفة.",
                    "Your father refuses the unfair demand, unaware of how ruthless that sect's local branch truly is.",
                    present = listOf("الأب شو", "مبعوث الطائفة"),
                    choices = listOf(
                        ch("mr3_a", "دعم قرار والدك ومساعدته في حفظ الوثائق", "Support your father and help lock away the deeds",
                            "تخفي نسخة من العقد في مخبأ تحت البلاط.", "You hide a copy of the deed under a floor tile.",
                            fx = StoryEffects(addFlags = listOf("MR_HID_DEED"), personalityShift = mapOf("LOYAL" to 1))),
                        ch("mr3_b", "التحذير من رد فعل الطائفة واقتراح الحذر", "Warn of retaliation and urge caution",
                            "يزيد والدك الحراسة حول البوابة.", "Your father posts extra watch at the gate.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(4, "التهديد المستتر", "Veiled Threat",
                    "تصل رسالة باردة تصف الرفض بأنه «استخفاف بسلامة الإقليم»، وتنقطع تجارة العائلة فجأة.",
                    "A cold notice labels the refusal 'disrespect toward regional order,' and family trade suddenly stalls.",
                    present = listOf("الأب شو", "الأخت لي"),
                    choices = listOf(
                        ch("mr4_a", "إرسال الأخت لي إلى قريب بعيد مؤقتاً", "Urge Sister Li to visit a distant relative",
                            "تغادر أختك قبل ساعات من الخطر وقد تنجو.", "Your sister departs hours before danger, possibly surviving.",
                            
                            fx = StoryEffects(addFlags = listOf("MR_SENT_SISTER"), personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("mr4_b", "البقاء في الدار لتأمين الأموال والحرس", "Stay together to guard the estate and ledgers",
                            "تبقى العائلة مجتمعة في مواجهة العاصفة.", "The family stays together bracing for trouble.",
                            fx = StoryEffects(silverDelta = 15, addFlags = listOf("MR_STAYED_TOGETHER")))
                    )
                ),
                NodeSpec(5, "ليلة الانهيار", "Night of Collapse",
                    "يتعرض المنزل لهجوم صامت ومنظم في جوف الليل؛ ينهار كل شيء في دقائق وتُدفع إلى ممر خلفي أثناء الدخان.",
                    "A coordinated midnight raid strikes the house. In minutes everything collapses as you are shoved into a rear alley.",
                    choices = listOf(
                        ch("mr5_a", "التشبث بآخر ذكرى لوالدك والفرار عبر السور", "Cling to your father's final signal and escape over the wall",
                            "تنجو بجروح بالغة وصدمة لا تنمحي.", "You survive battered and scarred with grief.",
                            fx = StoryEffects(healthDelta = -18, silverDelta = -20, righteousRepDelta = -10, addInjuryId = "inj_exhaustion", worldMemoryTag = "كارثة عائلة شو على يد فرع طائفة صالحة"))
                    )
                ),
                NodeSpec(6, "الناجي", "The Survivor",
                    "تستيقظ في كوخ حطّاب بعيد وقد فقدت منزلك. الصدمة ثقيلة لكن أنفاسك لا تزال باقية.",
                    "You wake in a woodcutter's hut far from home—house lost, breath still intact.",
                    choices = listOf(
                        ch("mr6_a", "جمع شتات نفسك وتضميد جراحك بصمت", "Gather yourself and tend your wounds quietly",
                            "تختار البقاء حياً لتعرف من أمر بالهجوم.", "You choose survival to learn who gave the order.",
                            
                            fx = StoryEffects(healthDelta = 8, smartsDelta = 2, personalityShift = mapOf("PATIENT" to 2))),
                        ch("mr6_b", "القسم على عدم نسيان تلك الليلة", "Swear silently never to forget that night",
                            "يشتعل طموح قاسٍ في داخلك.", "A cold resolve hardens inside you.",
                            fx = StoryEffects(comprehensionDelta = 3, personalityShift = mapOf("AMBITIOUS" to 2)))
                    )
                ),
                NodeSpec(7, "الدليل الأول", "The First Clue",
                    "عند التسلل ليلاً إلى أنقاض المنزل، تعثر على قطعة قماش وختم حبري عليه شارة فرع طائفي.",
                    "Slipping back to the ruins by night, you recover a charred sleeve strip and an ink seal of a sect branch.",
                    
                    choices = listOf(
                        ch("mr7_a", "حفظ الختم والبحث تحت البلاط عن العقد المخفي", "Secure the seal and check beneath the floor tile",
                            "تستعيد العلامة ومعها دليل ملكية الأرض.", "You recover the branch seal and land deed proof.",
                            
                            fx = StoryEffects(addFlags = listOf("MR_HAS_SEAL"), addNoteAr = "ختم الفرع المهاجم في حوزتك.", addNoteEn = "Assailant branch seal secured."))
                    )
                ),
                NodeSpec(8, "الناصح", "The Adviser",
                    "يقابلك طبيب متجول رأى هروبك، ويحذرك بحزم: لا تواجه الطائفة الآن، فأنت نملة أمام جبل.",
                    "A traveling physician warns you sternly: do not charge the sect now—you are an ant facing a mountain.",
                    present = listOf("الطبيب المتجول"),
                    choices = listOf(
                        ch("mr8_a", "الاستماع لنصيحته وتلقي العلاج الأولي", "Heed his warning and accept basic treatment",
                            "يخفف جراحك ويرشدك إلى جمع الأدلة بهدوء.", "He eases your wounds and urges patience.",
                            
                            fx = StoryEffects(healthDelta = 10, addAllyName = "الطبيب الجوال", personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("mr8_b", "الاستفسار فقط عن فروع الطائفة في الإقليم", "Ask strictly about the sect's regional branches",
                            "يرسم لك حدود نفوذهم دون تشجيع التهور.", "He sketches their territory while warning against haste.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(9, "الاسم", "The Name",
                    "بعد تقصٍّ حذر، يتأكد اسم الفرع المسؤول: «الجناح الجنوبي لنهر الصفا» بأمر نائب الجناح غاو، دون معرفة مقره الخفي كله.",
                    "Careful inquiry confirms the culprit: the Southern Pavilion of Clear River under Vice-Master Gao—though his inner stronghold stays hidden.",
                    choices = listOf(
                        ch("mr9_a", "تثبيت الاسم في سجل التحقيق وعدم التسرع", "Log the name carefully without rushing",
                            "يصبح لعدائك هدف واضح ومحدود.", "Your vendetta gains a concrete, verifiable target.",
                            fx = StoryEffects(addEnemyName = "نائب الجناح غاو", addNoteAr = "المسؤول: الجناح الجنوبي - نائب الجناح غاو.", addNoteEn = "Culprit: Southern Pavilion - Vice-Master Gao.", addFlags = listOf("MR_KNOWS_GAO")))
                    )
                ),
                NodeSpec(10, "طريق القوة", "The Path to Strength",
                    "تدرك أن الغضب بلا قدرة انتحار. تختار الآن كيف ستبني قوتك في جيانغهو.",
                    "Anger without strength is suicide. Choose how to build your capability in Jianghu.",
                    choices = listOf(
                        ch("mr10_a", "الالتحاق بمدرسة قتالية صارمة", "Join a strict martial academy",
                            "تركز على الانضباط والقتال المباشر.", "You focus on discipline and martial combat.",
                            
                            fx = StoryEffects(cultivationProgressDelta = 15, jianghuRepDelta = 5, addFlags = listOf("MR_PATH_MARTIAL"))),
                        ch("mr10_b", "العمل م مرافقاً لقوافل الحراسة لجمع الخبرة والمال", "Work as a caravan escort for grit and silver",
                            "تجمع المال ومعرفة الطرق والشخصيات.", "You gather silver, road lore, and contacts.",
                            
                            fx = StoryEffects(silverDelta = 45, jianghuRepDelta = 4, addFlags = listOf("MR_PATH_ESCORT")))
                    )
                ),
                NodeSpec(11, "أول خصم", "The First Subordinate",
                    "في بلدة مجاورة، تصادف وسيطاً صغيراً تعاون مع المهاجمين ليلة الكارثة. ليس هو الآمر لكنه يعرف طرف الخيط.",
                    "In a nearby town you spot a minor fixer who guided the raiders—not the mastermind, yet linked to them.",
                    present = listOf("الوسيط المتعاون"),
                    choices = listOf(
                        ch("mr11_a", "استدراجه منفرداً لانتزاع معلومة دون جلجلة", "Corner him quietly to extract information",
                            "يعترف بسبب الهجوم دون كشف نفسك للطائفة.", "He confesses the motive without alerting the sect.",
                            
                            fx = StoryEffects(smartsDelta = 4, hiddenRepDelta = 3, addFlags = listOf("MR_INTERROGATED_FIXER"))),
                        ch("mr11_b", "مواجهته علناً في الحانة وإجباره على الفرار", "Confront him openly and drive him out",
                            "تفرغ غضبك لكن خبر عودتك قد يصل للجناح.", "You vent your anger, risking word reaching the pavilion.",
                            fx = StoryEffects(jianghuRepDelta = 4, addFlags = listOf("MR_ALERTED_BRANCH"), personalityShift = mapOf("RECKLESS" to 1), triggerCombatEncounterId = "enc_sect_traitor_guard"))
                    )
                ),
                NodeSpec(12, "حقيقة ثانية", "A Second Truth",
                    "تكتشف أن سبب الهجوم لم يكن العناد وحده: كانت الطائفة تبحث عن وثيقة منجم روحي قديم مرّت عبر عائلتك قبل جيلين.",
                    "You learn the raid was not mere pride: the sect hunted a deed to an ancient spirit-vein passed down two generations ago.",
                    choices = listOf(
                        ch("mr12_a", "ربط الحقيقة بالعقد الذي أنقذته أو بسجلات جدك", "Connect this truth to your grandfather's records",
                            "يتسع فهمك للصراع من ثأر بسيط إلى مؤامرة موارد.", "The feud widens from personal spite to a resource conspiracy.",
                            fx = StoryEffects(smartsDelta = 4, comprehensionDelta = 4, addNoteAr = "سبب الكارثة الحقيقي: عقد عرق روحي قديم.", addNoteEn = "True cause: an ancient spirit-vein deed."))
                    )
                ),
                NodeSpec(13, "فرصة التحالف", "An Uncertain Ally",
                    "يتواصل معك تاجر سلاح يعادي فرع نهر الصفا. يعرض دعماً مالياً ومعلومات، لكن ولاءه لنفسه فقط.",
                    "An arms dealer feuding with Clear River offers silver and intel—an ally of convenience, not trust.",
                    present = listOf("تاجر السلاح تشاو"),
                    choices = listOf(
                        ch("mr13_a", "قبول تحالف مصالح محدود بحدود واضحة", "Accept a strictly limited alliance of interest",
                            "تحصل على معلومات ومال مع إبقاء حذرك.", "You gain funds and intel while staying guarded.",
                            
                            fx = StoryEffects(silverDelta = 40, merchantRepDelta = 4, addAllyName = "التاجر تشاو (حليف مصلحة)", personalityShift = mapOf("OPPORTUNISTIC" to 1))),
                        ch("mr13_b", "رفض الاعتماد عليه والعمل وحدك", "Refuse entanglement and rely on yourself",
                            "تتجنب الديون الخفية وتصمد باستقلالك.", "You avoid hidden obligations and keep your independence.",
                            fx = StoryEffects(hiddenRepDelta = 4, personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(14, "اختبار الصبر", "Test of Patience",
                    "تسنح فرصة لضرب كاتب حسابات ضعيف في الفرع. قتله لن يضعف القادة، بل سيفسد خطتك.",
                    "A chance opens to strike a weak clerk tied to the branch. Harming him achieves little and risks exposing your trail.",
                    choices = listOf(
                        ch("mr14_a", "كبح الغضب وتركه لاستغلاله كمصدر أخبار", "Hold back and watch his contacts instead",
                            "يزداد صبرك وتراقب مراسلاته.", "Your restraint deepens and you track his dispatches.",
                            fx = StoryEffects(smartsDelta = 4, comprehensionDelta = 3, personalityShift = mapOf("PATIENT" to 2))),
                        ch("mr14_b", "الانتقام السريع وتوجيه ضربة موجعة للكاتب", "Strike the clerk immediately",
                            "تنال شفاءً عابراً لغضبك لكنك تشدد الحراسة.", "You release anger briefly while tightening their guard.",
                            fx = StoryEffects(karmaDelta = -6, righteousRepDelta = -4, addFlags = listOf("MR_ALERTED_BRANCH"), personalityShift = mapOf("RECKLESS" to 2)))
                    )
                ),
                NodeSpec(15, "رد الفعل", "Sect Reaction",
                    "يلاحظ مراقبو الجناح الجنوبي تحركاتك في الإقليم، فيرسلون كشافاً لمحاولة إغلاق الأدلة أو استدراجك.",
                    "Southern Pavilion watchers notice probes around their name and dispatch a tracker to bury clues or lure you out.",
                    present = listOf("مراقب الجناح"),
                    choices = listOf(
                        ch("mr15_a", "التضليل وتغيير مسكنك وهويتك", "Lay false trails and shift lodgings",
                            "تفلت من مراقبتهم بمهارة.", "You slip their net cleanly.",
                            
                            fx = StoryEffects(smartsDelta = 4, hiddenRepDelta = 5)),
                        ch("mr15_b", "مواجهة الكشاف وطرده برسالة تحدٍ", "Confront the tracker and send a warning back",
                            "يصبح عدوك عالماً بعودتك.", "Your foe now knows you survived and returned.",
                            
                            fx = StoryEffects(jianghuRepDelta = 6, triggerCombatEncounterId = "enc_bandit_ambush"))
                    )
                ),
                NodeSpec(16, "طريق المواجهة", "Choosing the Strategy",
                    "ترسم استراتيجيتك الواقعية للمرحلة القادمة: فضح الفرع، بناء قوة زراعية، أو التحالف ضدهم.",
                    "You define your realistic long-term plan: expose the branch, cultivate superior power, or build an opposing coalition.",
                    choices = listOf(
                        ch("mr16_a", "الجمع بين القوة السرية وفضح الأدلة أمام الطائفة الأم", "Build secret strength and gather proof for higher elders",
                            "خطة طويلة النفس تجمع العقل والقوة.", "A measured strategy pairing strength with proof.",
                            fx = StoryEffects(comprehensionDelta = 5, hiddenRepDelta = 4, addTitleId = "title_vengeful_survivor", addTitleAr = "الناجي العنيد", addTitleEn = "Steadfast Survivor")),
                        ch("mr16_b", "التفوق الزراعي الخالص لكسرهم لاحقاً", "Seek cultivation supremacy to crush them later",
                            "تركز على دخول عالم المزارعين بأسرع ما يمكن.", "You aim toward the Cultivator World with single-minded grit.",
                            fx = StoryEffects(cultivationProgressDelta = 15, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 20))
                    )
                ),
                NodeSpec(17, "بداية الانتقام", "Dawn of a Long Reckoning",
                    "ينتهي مسار الخلفية دون تصفية المسؤول النهائي بعد؛ فقد تحولت المأساة إلى صراع ممتد عبر جيانغهو وعالم المزارعين.",
                    "The opening arc closes not with an instant kill, but the start of a long reckoning across Jianghu and the Cultivator World.",
                    choices = listOf(
                        ch("mr17_a", "دخول جيانغهو وخريطة الثأر مفتوحة أمامك", "Step into Jianghu with the long reckoning begun",
                            "تُفتح لك مرحلة جيانغهو وحساب طويل مع الجناح الجنوبي.", "Jianghu opens before you with the long feud underway.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 6, addFlags = listOf("MIDDLE_REVENGE_DONE")))
                    )
                )
            )
        ),

        // 3B: MIDDLE_BLOOD_CAVE (15 nodes)
        buildArc(
            arcId = "MIDDLE_BLOOD_CAVE",
            backgroundId = "MIDDLE_CLASS",
            titleAr = "السقوط في الهاوية والموروث الأسود",
            titleEn = "Abyss Fall & Black Legacy",
            hintAr = "انفصل عن قافلة العائلة في رحلة جبلية كابن عائلة متوسطة.",
            hintEn = "Separate during a mountain trip as a Middle-Class Family child.",
            specs = listOf(
                NodeSpec(1, "رحلة عائلية", "Family Mountain Trip",
                    "تخرج في رحلة عائلية قرب شعاب ضبابية لتوصيل بضاعة خفيفة وزيارة ضريح الأجداد.",
                    "You join a family journey along misty ridges to deliver light goods and visit an ancestral shrine.",
                    present = listOf("قافلة العائلة"),
                    choices = listOf(
                        ch("mbc1_a", "تأمل المنحدرات الجبلية الموحشة", "Observe the jagged mountain ridges",
                            "تلاحظ صدوعاً عميقة مخفية تحت الضباب.", "You spot deep fissures veiled beneath mountain mist.",
                            fx = StoryEffects(smartsDelta = 2)),
                        ch("mbc1_b", "مساعدة المرافقين في حمل الأمتعة", "Help the retainers carry packs",
                            "تكتسب ثناء المرافقين وتقوي بدنك.", "Retainers praise you while your footing strengthens.",
                            
                            fx = StoryEffects(healthDelta = 3, localRepDelta = 2))
                    )
                ),
                NodeSpec(2, "الانفصال", "Separated in the Fog",
                    "تهب عاصفة مفاجئة وتنهار صخور صغيرة في الممر، فتفصل بينك وبين بقية المجموعة.",
                    "A sudden squall loosens scree along the pass, separating you from the group.",
                    choices = listOf(
                        ch("mbc2_a", "البحث عن ملجأ صخري قريب من الحافة", "Seek shelter near the cliff edge",
                            "تتحرك وسط رؤية منعدمة فوق أرض زلقة.", "You step blind across slick moss.",
                            fx = StoryEffects(healthDelta = -2)),
                        ch("mbc2_b", "المناداة ومحاولة العودة للمسار", "Call out and try retracing the trail",
                            "يبتلع الضباب صوتك وتنزلق القدم.", "Mist swallows your voice as the earth gives way.",
                            fx = StoryEffects(healthDelta = -3))
                    )
                ),
                NodeSpec(3, "السقوط", "Fall into the Hollow",
                    "تنهار الحافة وتهوي بين أغصان متشابكة إلى كهف مخفي عميق في الجبل نفسه، دون انتقال لعالم آخر.",
                    "The ledge crumbles and tangled roots break your fall into a hidden cavern inside the very same mountain.",
                    choices = listOf(
                        ch("mbc3_a", "التقاط أنفاسك وتفحص أضلاعك بعد السقوط", "Catch your breath and check for fractures",
                            "أصبت بكدمات واضحة لكنك حي وقادر على المشي.", "Bruised yet alive, you manage to stand.",
                            fx = StoryEffects(healthDelta = -10, addInjuryId = "inj_rib_bruise"))
                    )
                ),
                NodeSpec(4, "الكهف الصامت", "The Silent Cavern",
                    "تشعل مشعلاً صغيراً فترى مدخلاً حجرياً قديماً وعظاماً بشرية مبعثرة قرب الجدار.",
                    "Lighting a small tinder, you see an ancient stone archway and weathered bones beside the wall.",
                    
                    choices = listOf(
                        ch("mbc4_a", "فحص المدخل الحجري بحذر", "Inspect the stone archway carefully",
                            "لا توجد أفخاخ نشطة؛ يبدو أن الزمان أنهكها.", "The old mechanisms have rusted silent over centuries.",
                            
                            fx = StoryEffects(smartsDelta = 3, hiddenRepDelta = 2, personalityShift = mapOf("CURIOUS" to 1))),
                        ch("mbc4_b", "البحث أولاً عن مجرى هواء يدل على مخرج", "Look for an air draft toward an exit first",
                            "تحفظ سلامتك قبل التعمق.", "You check safety before exploring deeper.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(5, "الهيكل العظمي", "The Forgotten Cultivator",
                    "يتضح أن الهيكل يعود لمزارع مات هنا منذ أزمان بعيدة؛ ثيابه بالية ولا يُعرف اسمه أو مرتبته الكاملة.",
                    "The skeleton belongs to an ancient cultivator who perished here long ago—clothes rotted, name and full rank lost.",
                    choices = listOf(
                        ch("mbc5_a", "الانحناء باحترام وتفحص ما تبقى قربه", "Bow respectfully and inspect the remains",
                            "تلاحظ قارورة سوداء ونقشاً حجرياً خلفه.", "You spot a black vial and carved stone behind the bones.",
                            fx = StoryEffects(karmaDelta = 2, comprehensionDelta = 3)),
                        ch("mbc5_b", "التركيز مباشرة على متعلقاته المحفوظة", "Examine his preserved belongings right away",
                            "تجذبك قارورة سوداء باردة الملمس.", "A cold black vial catches your eye immediately.",
                            fx = StoryEffects(smartsDelta = 2, personalityShift = mapOf("OPPORTUNISTIC" to 1)))
                    )
                ),
                NodeSpec(6, "القارورة السوداء", "The Black Vial",
                    "تعثر على قارورة تحتوي سائلاً أسود ساكناً لا يتجمد. شربه أو امتصاصه قد يغير شيئاً خفياً في دمك.",
                    "You find a vial holding motionless black liquid. Drinking or absorbing it may awaken something hidden in your blood.",
                    choices = listOf(
                        ch("mbc6_a", "شرب السائل الأسود وتحمّل ارتجافه البارد", "Drink the black liquid and endure its chill",
                            "يرتفع مؤشر سلالة الدم الغامضة (+1) مع وخز بارد غامض في عروقك.", "Mystery Bloodline Index rises (+1), leaving a cold, ominous mark in your veins.",
                            
                            fx = StoryEffects(bloodlineIndexDelta = 1, healthDelta = -6, qiDelta = 8, dantianImpuritiesDelta = 6, addFlags = listOf("MBC_DRANK_VIAL", "HIDDEN_BLOOD_MARK"), addNoteAr = "قارورة الكهف: +1 مؤشر سلالة الدم الغامضة (أثر خفي).", addNoteEn = "Cave Vial: +1 Mystery Bloodline Index (hidden trace).", personalityShift = mapOf("RECKLESS" to 1))),
                        ch("mbc6_b", "الاحتفاظ بالقارورة مغلقة في جيبك دون شربها", "Pocket the sealed vial without drinking it",
                            "تتجنب الخطر الآن وتحتفظ بها لوقت الفهم.", "You avoid the risk for now and keep it sealed.",
                            fx = StoryEffects(addFlags = listOf("MBC_KEPT_VIAL"), personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(7, "الجدار المنقوش", "The Inscribed Wall",
                    "تجد على الجدار اثني عشر رمزاً لسلالات دم غامضة. لا تحصل على أي سلالة كاملة الآن، بل مجرد إدراك أولي.",
                    "Twelve emblems of mysterious bloodlines are etched into the rock—no bloodline awakens yet, only a faint clue.",
                    choices = listOf(
                        ch("mbc7_a", "نسخ الرموز الاثني عشر بدقة في ذاكرتك", "Memorize the twelve bloodline emblems",
                            "تدرك أن السلالة تتطلب شروطاً متعددة لتنكشف.", "You understand multiple conditions are needed to unlock any bloodline.",
                            fx = StoryEffects(comprehensionDelta = 5, smartsDelta = 3, addNoteAr = "12 رمزاً لسلالات غامضة على جدار الكهف.", addNoteEn = "12 cryptic bloodline emblems recorded."))
                    )
                ),
                NodeSpec(8, "المخطوطة الناقصة", "The Fragmented Manual",
                    "في تجويف الجدار، تعثر على الجزء الأول من «دليل السماء البيضاء والعظام السوداء». الدليل من الدرجة السماوية لكنه ناقص ولا تتعلم التقنية بعد.",
                    "In a wall niche you find Part 1 of the Heaven-tier 'White Heaven & Black Bones Manual.' It is incomplete—no technique is learned yet.",
                    choices = listOf(
                        ch("mbc8_a", "أخذ الصفحة الأولى بعناية وحفظها", "Take and preserve Part 1/4 carefully",
                            "حصلت على الجزء الأول (1/4) من دليل السماء البيضاء والعظام السوداء. المخطوطة ناقصة!", "Obtained Part 1/4 of White Heaven & Black Bones Manual. Incomplete—cannot be learned yet!",
                            fx = StoryEffects(addFragmentManualId = "manual_white_heaven_black_bone", addFragmentPart = 1, comprehensionDelta = 4, addNoteAr = "حصلت على الجزء 1/4 من دليل السماء البيضاء والعظام السوداء (ناقص).", addNoteEn = "Obtained Part 1/4 of White Heaven & Black Bones Manual (incomplete)."))
                    )
                ),
                NodeSpec(9, "عدد الأجزاء", "Four Scattered Parts",
                    "بفحص الحاشية الباهتة يتضح وجود أربع علامات تقسيم؛ لا يضاف الدليل إلى تقنياتك المتعلمة قبل جمع الأجزاء الأربعة كلها.",
                    "Faint margin seals reveal the manual has four parts total. Until all 4 parts are gathered, the technique stays unlearned.",
                    choices = listOf(
                        ch("mbc9_a", "تسجيل مهمة البحث عن الأجزاء الثلاثة المتبقية", "Log the quest for the remaining three parts",
                            "سُجل في سجل القصص ضرورة جمع الأجزاء 2 و3 و4.", "Logged the long-term search for Parts 2, 3, and 4.",
                            fx = StoryEffects(smartsDelta = 2, addFlags = listOf("MBC_KNOWS_4_PARTS")))
                    )
                ),
                NodeSpec(10, "أثر السلالة", "Bloodline Whisper",
                    "تلاحظ دفئاً وبرودة متعاكسين في أطرافك. لا تعلن اللعبة اسم أي سلالة قبل استيفاء الشروط لاحقاً.",
                    "A subtle heat-and-chill ripple passes through your limbs—no bloodline name is revealed yet.",
                    choices = listOf(
                        ch("mbc10_a", "تهدئة تنفسك ومراقبة الجسد", "Steady your breathing and monitor your body",
                            "تضبط إيقاعك وتتفادى اضطراب الدانتيان.", "You calm your pulse and limit early instability.",
                            
                            fx = StoryEffects(dantianStabilityDelta = 3, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(11, "الخروج من الكهف", "Way Out of the Cavern",
                    "تجد نفقاً صاعداً تغطيه جذور يابسة، ويحتاج فتحه لجهد بدني أو أداة حجرية من داخل الكهف.",
                    "You discover an upward tunnel choked by dry roots, needing effort or a stone wedge to clear.",
                    choices = listOf(
                        ch("mbc11_a", "استخدام لوح حجري لرفع الصخرة والخروج", "Use a flat stone lever to clear the exit",
                            "تتنفس هواء الجبل النقي مجدداً.", "You break free back into crisp mountain air.",
                            
                            fx = StoryEffects(healthDelta = -3, smartsDelta = 2))
                    )
                ),
                NodeSpec(12, "شخص يبحث عن الكهف", "Someone Seeking the Cave",
                    "عند المخرج تلمح متعقباً غريباً يفحص آثار الانهيار؛ يبدو أن الكهف لم يكن مجهولاً للجميع.",
                    "Near the exit you spot a stranger studying the rockslide—someone else knew of this cavern.",
                    present = listOf("المتعقب المجهول"),
                    choices = listOf(
                        ch("mbc12_a", "الانسحاب بصمت قبل أن يراك", "Slip away quietly before he spots you",
                            "تحمي سرك دون لفت انتباه الخصوم.", "You guard your secret from unwanted eyes.",
                            fx = StoryEffects(hiddenRepDelta = 4, personalityShift = mapOf("CAUTIOUS" to 1))),
                        ch("mbc12_b", "سؤاله عن طريقه للتمويه على خروجك", "Ask for directions to mask your true path",
                            "يريبك سؤاله البارد فتسجل ملامحه.", "His cold gaze warns you; you memorize his face.",
                            
                            fx = StoryEffects(addEnemyName = "المتعقب المجهول", smartsDelta = 2, triggerCombatEncounterId = "enc_cave_tracker"))
                    )
                ),
                NodeSpec(13, "اختبار الجسد", "Body & Dantian Reaction",
                    "تظهر آثار ما مررت به على جسدك والدانتيان: ثقل مؤقت يختبر صفاء طاقتك وقدرتك على الصقل.",
                    "Your body and Dantian feel the cave's lingering weight, testing your purity and stability.",
                    choices = listOf(
                        ch("mbc13_a", "الراحة وتنقية التنفس في مأوى آمن", "Rest and purify your breathing in safety",
                            "يستقر الدانتيان بعض الشيء وتتحسن صحتك.", "Your Dantian steadies slightly and health recovers.",
                            
                            fx = StoryEffects(healthDelta = 8, dantianPurityDelta = 4, dantianStabilityDelta = 5)),
                        ch("mbc13_b", "مواصلة السير رغم الثقل للعودة سريعاً", "Push onward quickly despite the strain",
                            "تصل أسرع مع بقاء بعض الشوائب.", "You reach shelter faster though impurities linger.",
                            fx = StoryEffects(dantianImpuritiesDelta = 4, zoneProgressId = "GHOST_VALLEY", zoneProgressDelta = 10))
                    )
                ),
                NodeSpec(14, "اختيار الطريق", "Choosing What to Reveal",
                    "تصل أخيراً إلى طرف البلدة وعليك قرار حفظ الدليل سراً، أو البحث عن الأجزاء الأخرى، أو استشارة معلم ثقة.",
                    "Back near town, decide whether to conceal the partial manual, hunt the remaining parts, or consult a trusted master.",
                    choices = listOf(
                        ch("mbc14_a", "إخفاء الدليل الناقص ومواصلة البحث بهدوء", "Keep the partial manual hidden and search quietly",
                            "تحفظ الموروث بعيداً عن طمع الطوائف.", "You shield the fragmented legacy from greedy sects.",
                            fx = StoryEffects(hiddenRepDelta = 5, addFlags = listOf("MBC_KEPT_SECRET"), personalityShift = mapOf("SUSPICIOUS" to 1))),
                        ch("mbc14_b", "سؤال حكيم مسن عن أختام المخطوطات القديمة", "Ask a trusted scholar about ancient manual seals",
                            "يشير إلى جبال اللهب ووادي الأشباح كمواقع محتملة.", "He hints at Ghost Valley and Flame Mountains.",
                            
                            fx = StoryEffects(comprehensionDelta = 4, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 15))
                    )
                ),
                NodeSpec(15, "الموروث المفتوح", "An Open Legacy Trail",
                    "تنتهي قصة البداية بفتح مسار جمع بقية الأجزاء والسلالة دون منح التقنية أو السلالة كاملة الآن.",
                    "The background path ends with the long hunt for the remaining manual parts and bloodline unlocked—nothing handed out early.",
                    choices = listOf(
                        ch("mbc15_a", "الدخول إلى جيانغهو ومواصلة البحث عن الأجزاء الثلاثة", "Enter Jianghu to seek the remaining three parts",
                            "تنفتح أمامك مرحلة جيانغهو ومسار الدليل المفقود.", "Jianghu opens with the fragmented legacy trail active.",
                            fx = StoryEffects(unlockJianghuTier = true, jianghuRepDelta = 5, worldMemoryTag = "اكتشاف الجزء 1/4 من دليل السماء البيضاء والعظام السوداء", addFlags = listOf("MIDDLE_BLOOD_CAVE_DONE")))
                    )
                )
            )
        ),

        // 4A: MARTIAL_HEIR (14 nodes)
        buildArc(
            arcId = "MARTIAL_HEIR",
            backgroundId = "MARTIAL_FAMILY",
            titleAr = "صراع الوريث",
            titleEn = "Heir's Rivalry",
            hintAr = "تبدأ تدريبات الفجر داخل عائلة قتالية مرموقة.",
            hintEn = "Begins during dawn drills in a Martial Family.",
            specs = listOf(
                NodeSpec(1, "تدريب الفجر", "Dawn Drills",
                    "تبدأ يومك في ساحة الرماح والسيوف العائلية، ويظهر التفوق الخفي لقريبك المنافس «ليان» أمام الشيوخ.",
                    "You begin dawn drills in the family courtyard as your cousin Lian tries to outshine you before the elders.",
                    present = listOf("ليان المنافس", "مدرب الساحة"),
                    choices = listOf(
                        ch("mh1_a", "الالتزام بثبات الأساس دون استعراض", "Focus on grounded form rather than flash",
                            "يرى المدرب جديتك رغم سرعة ليان.", "The instructor notes your steadiness despite Lian's flash.",
                             fx = StoryEffects(healthDelta = 4, cultivationProgressDelta = 5, personalityShift = mapOf("PATIENT" to 1))),
                        ch("mh1_b", "مضاعفة السرعة لمجاراة ليان", "Match Lian's pace head-on",
                            "تُظهر روحاً تنافسية عالية مع إجهاد طفيف.", "You display fierce drive at minor fatigue.",
                             fx = StoryEffects(jianghuRepDelta = 3, healthDelta = -2, personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(2, "اختبار الأب", "The Patriarch's Test",
                    "يعلن كبير العائلة اختباراً تمهيدياً لتحديد من يمثل البيت في لقاء العشائر القادم.",
                    "The family head announces a trial to decide who will represent the house at the upcoming clan gathering.",
                    present = listOf("كبير العائلة"),
                    choices = listOf(
                        ch("mh2_a", "طلب السماح بالتحضير والمشاركة", "Request formal entry into the trial",
                            "يُسجل اسمك تحت أنظار الأقارب.", "Your name is entered under watchful eyes.",
                            fx = StoryEffects(localRepDelta = 3, addFlags = listOf("MH_ENTERED_TRIAL"))),
                        ch("mh2_b", "الاستفسار عن معايير الاختبار بدقة", "Ask carefully about the trial's rules",
                            "تفهم أن الثبات لا الفوز السريع هو المعيار.", "You learn composure matters as much as victory.",
                             fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(3, "تقنية الأسرة", "Family Principle",
                    "يمنحك كبير العائلة مبدأً أساسياً من أسلوب «نَفَس الحديد»، لا تقنية كاملة عالية المستوى.",
                    "You are taught a foundational principle of the family's Iron Breath—not a complete high-tier technique.",
                    choices = listOf(
                        ch("mh3_a", "تدوين المبدأ والتدرب على أساسه", "Record and drill the foundational principle",
                            "تُحفظ القاعدة في سجل المعرفة وتزيد استقرارك.", "The principle enters your knowledge log and steadies your stance.",
                             fx = StoryEffects(comprehensionDelta = 5, cultivationProgressDelta = 8, addNoteAr = "مبدأ الأسرة القتالية: ثبات الكتف قبل الاندفاع.", addNoteEn = "Martial Family Principle: anchor shoulder before thrust."))
                    )
                ),
                NodeSpec(4, "منافس قريب", "Cousin's Provocation",
                    "يستفزك ليان أمام الخدم ويشكك في أحقيتك بتمثيل العائلة.",
                    "Lian mocks you before retainers, questioning your right to represent the house.",
                    present = listOf("ليان"),
                    choices = listOf(
                        ch("mh4_a", "تجاهل الاستفزاز ببرود وترك الساحة تحكم", "Ignore the taunt and let the trial judge",
                            "تفقد ليان ذريعته وتكسب وقاراً.", "Lian loses his provocation while you gain poise.",
                            fx = StoryEffects(charismaDelta = 3, personalityShift = mapOf("PATIENT" to 1))),
                        ch("mh4_b", "رد التحدي بموعد مبارزة التدريب", "Accept a wooden-blade duel on the spot",
                            "تشتد الخصومة بينكما علناً.", "Your rivalry sharpens openly.",
                            fx = StoryEffects(jianghuRepDelta = 3, addEnemyName = "ليان المنافس", personalityShift = mapOf("RECKLESS" to 1)))
                    )
                ),
                NodeSpec(5, "سر التدريب", "Secret Coaching",
                    "تكتشف مصادفةً أن ليان يتلقى توجيهاً إضافياً سراً من أحد الشيوخ المنحازين.",
                    "You discover Lian receives secret late-night coaching from a biased elder.",
                    
                    choices = listOf(
                        ch("mh5_a", "مراقبة التوجيه لمعرفة أسلوب الخصم لا لفضحه", "Observe quietly to study his openings",
                            "تحفظ نقطة ضعف في اندفاع ليان.", "You spot a flaw in Lian's lunge.",
                             fx = StoryEffects(smartsDelta = 4, addFlags = listOf("MH_SPOTTED_FLAW"))),
                        ch("mh5_b", "الانسحاب وتكثيف تدريبك الذاتي", "Withdraw and double down on your own drills",
                            "تحافظ على تركيزك دون الانشغال بالسياسة.", "You stay focused on self-improvement.",
                            fx = StoryEffects(cultivationProgressDelta = 6))
                    )
                ),
                NodeSpec(6, "عرض التحالف", "Faction Proposal",
                    "يعرض عليك قريب آخر دعمه في مجلس العائلة مقابل الوقوف معه ضد الشيخ المنحاز.",
                    "Another cousin offers backing in the family council if you side with him against the biased elder.",
                    present = listOf("القريب فانغ"),
                    choices = listOf(
                        ch("mh6_a", "قبول التحالف بحذر", "Accept a cautious alliance",
                            "تكسب دعماً مؤقتاً مع التزام مستقبلي.", "You gain backing with future expectations.",
                             fx = StoryEffects(addAllyName = "القريب فانغ", localRepDelta = 3, addFlags = listOf("MH_ALLIED_FANG"))),
                        ch("mh6_b", "رفض التكتلات العائلية والاعتماد على أدائك", "Refuse family factions and rely on performance",
                            "تبقى حراً من الحسابات الضيقة.", "You remain free of clan politics.",
                            fx = StoryEffects(hiddenRepDelta = 3, personalityShift = mapOf("RECLUSE" to 1)))
                    )
                ),
                NodeSpec(7, "اختبار علني", "Public Evaluation",
                    "تبدأ الجولة العلنية بحضور الشيوخ والضيوف. يتأثر أداؤك بما جمعته من تدريب وملاحظة.",
                    "The public trial begins before elders and guests; your earlier preparation shapes the outcome.",
                    choices = listOf(
                        ch("mh7_a", "استغلال الثغرة التي كشفتها في حركة ليان", "Exploit the footwork flaw you spotted",
                            "تحسم النزال النظيف وتحصد إعجاب الحضور.", "You win cleanly and impress the hall.",
                            reqFlag = "MH_SPOTTED_FLAW", fx = StoryEffects(jianghuRepDelta = 6, localRepDelta = 5, addFlags = listOf("MH_WON_TRIAL"))),
                        ch("mh7_b", "القتال بتوازن صلب حتى استنفاد ليان", "Fight with steady defense to outlast him",
                            "مبارزة متقاربة ترفع احترام الشيوخ لثباتك.", "A close bout earns respect for your poise.",
                             fx = StoryEffects(jianghuRepDelta = 4, healthDelta = -4, triggerCombatEncounterId = "enc_clan_rival_lian"))
                    )
                ),
                NodeSpec(8, "خطأ في الأسلوب", "Flaw in the Style",
                    "أثناء التحليل بعد الجولة، تلاحظ ثغرة قديمة في تقنية العائلة تنهك الكتف الأيمن في المعارك الطويلة.",
                    "Reviewing the bout, you detect an old flaw in the family style that strains the shoulder in long fights.",
                    choices = listOf(
                        ch("mh8_a", "تدوين الخلل للبحث عن حل عملي", "Note the flaw for careful adjustment",
                            "تزداد بصيرتك الفنية ولا تصاب بإجهاد مزمن.", "Your martial insight grows and avoids strain.",
                            fx = StoryEffects(comprehensionDelta = 4, smartsDelta = 3, addFlags = listOf("MH_NOTED_STYLE_FLAW")))
                    )
                ),
                NodeSpec(9, "نصيحة المعلم", "Elder's Counsel",
                    "يقر شيخ محايد بملاحظتك الدقيقة، لكنه يطلب إثبات جديتك في مهمة حماية قافلة صغيرة قبل تصحيح أسلوبك.",
                    "A neutral elder confirms your insight yet asks you to prove your discipline on a minor escort before deeper instruction.",
                    present = listOf("الشيخ المحايد"),
                    choices = listOf(
                        ch("mh9_a", "قبول الاختبار وإثبات الجدية", "Accept the escort proof",
                            "يبني ثقة حقيقية مع الشيخ.", "Builds real trust with the neutral elder.",
                             fx = StoryEffects(silverDelta = 25, addAllyName = "الشيخ المحايد", comprehensionDelta = 3))
                    )
                ),
                NodeSpec(10, "قرار الوراثة", "Succession Decision",
                    "يمنحك كبير العائلة مسؤولية محدودة على البوابة الشرقية أو يؤجل التعيين حتى رحلتك.",
                    "The patriarch grants limited command of the eastern gate or defers title pending wider service.",
                    choices = listOf(
                        ch("mh10_a", "تولّي المسؤولية المحدودة بإخلاص", "Take the limited post diligently",
                            "تحصل على راتب ومكانة بين الحرس.", "You gain modest stipend and guard respect.",
                            fx = StoryEffects(silverDelta = 35, localRepDelta = 5)),
                        ch("mh10_b", "طلب السماح بالخروج للتدرّب قبل المناصب", "Ask to travel first before taking office",
                            "يُقدّر طموحك الأوسع.", "He respects your broader ambition.",
                            fx = StoryEffects(jianghuRepDelta = 4, personalityShift = mapOf("AMBITIOUS" to 1)))
                    )
                ),
                NodeSpec(11, "خطر خارجي", "Outside Threat",
                    "تستغل عائلة منافسة الخلاف الداخلي فتستفز قوافل عائلتك عند الجسر.",
                    "A rival martial house exploits the internal rift and harasses your family's bridge convoy.",
                    choices = listOf(
                        ch("mh11_a", "التدخل لحماية القافلة وصد المهاجمين", "Intervene to protect the convoy",
                            "تصد المعتدين وتكسب ثناءً عاماً.", "You drive off the harassers and earn respect.",
                             fx = StoryEffects(healthDelta = -6, jianghuRepDelta = 6, localRepDelta = 4, triggerCombatEncounterId = "enc_bridge_raider"))
                    )
                ),
                NodeSpec(12, "التعاون أو العناد", "Cooperation or Spite",
                    "يحاصر الخصوم موقع ليان عند الجسر؛ يمكنك إنقاذه وتوحيد الصف، أو استغلال ورطته لإحراجه.",
                    "Rivals corner Lian at the bridge. Rescue him to unite the house, or let him struggle to humiliate him.",
                    present = listOf("ليان"),
                    choices = listOf(
                        ch("mh12_a", "مد اليد لليان وإنقاذه معاً", "Aid Lian and break the encirclement together",
                            "يتحول المنافس السابق إلى احترام حذر.", "Rivalry softens into cautious mutual respect.",
                             fx = StoryEffects(karmaDelta = 6, localRepDelta = 6, addFlags = listOf("MH_SAVED_LIAN"), personalityShift = mapOf("MERCIFUL" to 1))),
                        ch("mh12_b", "التدخل متأخراً لحصد الفضل وحدك", "Arrive late to claim credit alone",
                            "تعلو سمعتك الفردية لكن ليان يغدو عدواً لدوداً.", "Your solo fame rises while Lian turns bitter.",
                            fx = StoryEffects(jianghuRepDelta = 5, addEnemyName = "ليان", personalityShift = mapOf("OPPORTUNISTIC" to 1)))
                    )
                ),
                NodeSpec(13, "نتيجة الصراع", "Outcome Within the House",
                    "تستقر مكانة العائلة بعد الأزمة؛ أصبحت معروفاً في البلدة إما بالانضباط أو بالدهاء.",
                    "House standing settles after the clash, marking your reputation with either discipline or calculation.",
                    choices = listOf(
                        ch("mh13_a", "تثبيت موقعك وحمل اسم العائلة بفخر", "Anchor your standing and carry the house crest",
                            "تنال لقباً عائلياً وموارد سفر.", "You gain a family title and travel funds.",
                            fx = StoryEffects(silverDelta = 40, addTitleId = "title_iron_heir", addTitleAr = "نصل العائلة", addTitleEn = "Blade of the House"))
                    )
                ),
                NodeSpec(14, "الخروج إلى جيانغهو", "Stepping Into Jianghu",
                    "تغادر في مهمة أو برغبتك، ويصبح اسم عائلتك القتالية عاملاً حاضراً في تعاملات جيانغهو.",
                    "You depart on mission or by choice; your martial family's name now precedes you across Jianghu.",
                    choices = listOf(
                        ch("mh14_a", "الانطلاق نحو جيانغهو باسم العائلة", "Enter Jianghu bearing your house's name",
                            "تُفتح لك مرحلة جيانغهو وعالم المقاتلين.", "Jianghu opens before you with clan ties intact.",
                            fx = StoryEffects(unlockJianghuTier = true, cultivationProgressDelta = 12, worldMemoryTag = "خروج وريث العائلة القتالية إلى جيانغهو", addFlags = listOf("MARTIAL_HEIR_DONE")))
                    )
                )
            )
        ),

        // 4B: MARTIAL_DEPARTURE (13 nodes)
        buildArc(
            arcId = "MARTIAL_DEPARTURE",
            backgroundId = "MARTIAL_FAMILY",
            titleAr = "رفض الطريق العائلي",
            titleEn = "Rejecting the Family Style",
            hintAr = "تختلف ميولك عن الأسلوب القتالي المفروض في العائلة القتالية.",
            hintEn = "Your instincts clash with your Martial Family's forced style.",
            specs = listOf(
                NodeSpec(1, "التقنية المفروضة", "The Imposed Technique",
                    "تفرض العائلة عليك أسلوب الفأس الثقيل الذي لا يناسب خفة حركتك ولا ذائقتك القتالية.",
                    "Your family insists you drill their heavy axe forms despite your nimble build and inclinations.",
                    present = listOf("شيخ التدريب"),
                    choices = listOf(
                        ch("md1_a", "التجربة بجدية قبل الحكم عليه", "Test the heavy form earnestly before judging",
                            "تتعب ذراعاك وتتأكد أنه يعيق سرعتك.", "Your arms ache and confirm it stifles your agility.",
                             fx = StoryEffects(healthDelta = -2, smartsDelta = 2)),
                        ch("md1_b", "مناقشة الشيخ حول اختلاف بنيتك", "Discuss your build mismatch with the elder",
                            "يرفض الشيخ التعديل بحجة تقاليد الأجداد.", "He rejects deviation, citing ancestral pride.",
                             fx = StoryEffects(charismaDelta = 2))
                    )
                ),
                NodeSpec(2, "الاختلاف", "Divergent Path",
                    "تكتشف أن استيعابك ينفتح عند الحركة السريعة والدفاع المرن لا الضربات الغليظة.",
                    "You find your comprehension sparks during agile footwork rather than brute swings.",
                    choices = listOf(
                        ch("md2_a", "تدوين ملاحظاتك حول الأسلوب الأنسب لك", "Journal notes on agile movement",
                            "ترتفع بصيرتك ويتشكل توجهك الخاص.", "Your comprehension rises as your own path clarifies.",
                            fx = StoryEffects(comprehensionDelta = 4, smartsDelta = 2, personalityShift = mapOf("CURIOUS" to 1)))
                    )
                ),
                NodeSpec(3, "المواجهة", "The Clash with Elders",
                    "ينشب خلاف واضح مع شيوخ البيت حول مستقبلك ورفضك متابعة كتاب العائلة.",
                    "A sharp disagreement breaks out with the elders over your refusal to follow the clan manual.",
                    present = listOf("شيوخ العائلة"),
                    choices = listOf(
                        ch("md3_a", "التعبير بهدوء عن رغبتك في طريق يناسبك", "State calmly that you seek a fitting path",
                            "يحترم بعضهم صدقك بينما يغضب المتشددون.", "Some respect your honesty while hardliners fume.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = -2)),
                        ch("md3_b", "الإصرار الجريء على حقك في الاختيار", "Insist boldly on choosing your own art",
                            "تتوتر العلاقة ويلوّحون بالحرمان من الدعم.", "Tensions flare and they threaten cutting support.",
                            fx = StoryEffects(personalityShift = mapOf("RECKLESS" to 1), localRepDelta = -4))
                    )
                ),
                NodeSpec(4, "فرصة خارجية", "An Outside Opportunity",
                    "يصل خبر عن مدرسة سيف ورماح سريعة في مدينة مجاورة تستقبل متقدمين مستقلين.",
                    "Word reaches you of an agile sword school in a neighboring town welcoming independent applicants.",
                    choices = listOf(
                        ch("md4_a", "جمع معلومات عن المدرسة ومسارها", "Gather details about the outside school",
                            "تتأكد من جدية المدرسة وتضع خطة للانتقال.", "You verify the school's merit and plan ahead.",
                             fx = StoryEffects(smartsDelta = 3, addFlags = listOf("MD_SCHOOL_INFO")))
                    )
                ),
                NodeSpec(5, "شرط الرحيل", "Condition of Departure",
                    "تضع العائلة شرطاً قبل السماح برحيلك: إعادة كتيّب العائلة أو إتمام حراسة حدودية أخيرة.",
                    "The family sets a condition before letting you leave: return the clan primer or complete one final border guard shift.",
                    choices = listOf(
                        ch("md5_a", "إعادة الكتيّب وإتمام آخر واجب بشرف", "Return the primer and complete one last duty honorably",
                            "تفي بواجبك وتخرج برأس مرفوع.", "You fulfill your duty and depart with honor.",
                             fx = StoryEffects(localRepDelta = 5, karmaDelta = 4, addFlags = listOf("MD_HONORABLE_EXIT"))),
                        ch("md5_b", "إعادة الكتيّب والرحيل فوراً دون مهام", "Return the primer and depart immediately",
                            "توفر الوقت على حساب برود العائلة.", "Saves time while leaving family ties chilly.",
                            fx = StoryEffects(localRepDelta = -3))
                    )
                ),
                NodeSpec(6, "صديق قديم", "An Old Friend's Warning",
                    "يحذرك صديق طفولة من أن الرحيل سيجعلك وحيداً بلا ظهر عشائري في جيانغهو.",
                    "A childhood friend warns that leaving strips you of clan backing in the harsh Jianghu.",
                    present = listOf("الصديق وين"),
                    choices = listOf(
                        ch("md6_a", "شكره والوعد بالبقاء على تواصل", "Thank him and promise to keep in touch",
                            "تحافظ على صديق صادق داخل البيت.", "You preserve one loyal friend inside the house.",
                             fx = StoryEffects(addAllyName = "الصديق وين", personalityShift = mapOf("LOYAL" to 1)))
                    )
                ),
                NodeSpec(7, "اختيار السلاح", "Choosing Your Weapon",
                    "تختار سلاحك الخاص—سيفاً خفيفاً أو رمحاً رشيقاً—بعيداً عن الفأس العائلي.",
                    "You choose your own weapon—a light blade or swift spear—breaking from the family axe.",
                    choices = listOf(
                        ch("md7_a", "اختيار سيف خفيف سريع النصل", "Choose a light, swift sword",
                            "تشعر بتناغم فوري مع سرعتك الفطرية.", "Feels instantly natural to your agility.",
                             fx = StoryEffects(comprehensionDelta = 4, cultivationProgressDelta = 6, addNoteAr = "سلاحك المختار: السيف الخفيف.", addNoteEn = "Chosen path: Light Sword."))
                    )
                ),
                NodeSpec(8, "اعتراض المنافس", "Rival's Challenge",
                    "يعترض قريبك طريقك عند البوابة ويطلب مبارزة وداع رمزية لإثبات جدارتك بالرحيل.",
                    "A cousin blocks the gate requesting a symbolic farewell duel to test your resolve.",
                    present = listOf("القريب المنافس"),
                    choices = listOf(
                        ch("md8_a", "قبول المبارزة الرمزية بضبط نفس", "Accept the farewell duel cleanly",
                            "تستخدم رشاقتك لتحقق تعادلاً مشرفاً.", "Your agility secures an honorable draw.",
                             fx = StoryEffects(jianghuRepDelta = 5, healthDelta = -4, triggerCombatEncounterId = "enc_clan_rival_lian")),
                        ch("md8_b", "رفض النزال وتفادي جراح بلا معنى", "Decline the duel and walk past calmly",
                            "تتجنب الجروح وسط همسات السخرية.", "You avoid injury amid whispered taunts.",
                            fx = StoryEffects(localRepDelta = -2, personalityShift = mapOf("CAUTIOUS" to 1)))
                    )
                ),
                NodeSpec(9, "النتيجة", "Family Reaction",
                    "تستقر نظرة العائلة نحوك بين احترام استقلالك أو فتور واضح لعام كامل.",
                    "The family's stance settles between grudging respect for your independence and lingering frost.",
                    choices = listOf(
                        ch("md9_a", "تقبّل ثمن اختيارك والمضي قدماً", "Accept the consequence and march onward",
                            "ترسخ فيك صفة الاستقلالية.", "Independence takes root within you.",
                            fx = StoryEffects(smartsDelta = 3, personalityShift = mapOf("PATIENT" to 1)))
                    )
                ),
                NodeSpec(10, "أول يوم مستقل", "First Independent Day",
                    "في البلدة الجديدة، تواجه لأول مرة حقيقة كلفة النُزل والطعام ومعدات التدريب دون مال العائلة.",
                    "In a strange town, you face the real cost of lodging, meals, and training without clan silver.",
                    choices = listOf(
                        ch("md10_a", "العمل يوماً في مهام الحراسة لتغطية النفقات", "Take a day's guard work to pay lodging",
                            "تكسب فضة بعرقك وتدرك قيمة الموارد.", "You earn silver honestly and respect its weight.",
                             fx = StoryEffects(silverDelta = 22, healthDelta = -2))
                    )
                ),
                NodeSpec(11, "فرصة جيانغهو", "Jianghu Door Opens",
                    "تفتح المدرسة الجديدة أبوابها أو تعرض جماعة متجولة ضمك بفضل رشاقتك الواضحة.",
                    "The swift-blade school opens trials, and a wandering troupe also notices your agility.",
                    choices = listOf(
                        ch("md11_a", "التقدم لاختبار المدرسة الجديدة", "Apply to the swift-blade school",
                            "تجد بيئة تلائم أسلوبك الفردي.", "You find a circle suited to your natural agility.",
                             fx = StoryEffects(jianghuRepDelta = 5, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(12, "ثمن الاستقلال", "Price of Independence",
                    "تدرك أن الحرية تعني حمل مسؤولية أخطائك ومواردك بالكامل، دون واسطة أو اسم يحميك.",
                    "Freedom means bearing every mistake and expense yourself, with no clan shield to catch you.",
                    choices = listOf(
                        ch("md12_a", "تعزيز خطتك الشخصية وتثبيت نفسك", "Solidify your self-reliant routine",
                            "تتحسن كفاءتك في تدبير يومك.", "Your self-reliance sharpens visibly.",
                            fx = StoryEffects(smartsDelta = 4, addTitleId = "title_unbound_blade", addTitleAr = "النصل الحر", addTitleEn = "Unbound Blade"))
                    )
                ),
                NodeSpec(13, "هوية جديدة", "A New Identity",
                    "تبدأ طريقك خارج العائلة في جيانغهو، مع بقاء باب المصالحة أو العداء مفتوحاً في المستقبل.",
                    "Your independent path begins in Jianghu, leaving room for future reconciliation or rivalry with your house.",
                    choices = listOf(
                        ch("md13_a", "دخول جيانغهو بهويتك الخاصة", "Enter Jianghu under your own name",
                            "تُفتح لك مرحلة جيانغهو مستقلاً.", "Jianghu opens before your independent path.",
                            fx = StoryEffects(unlockJianghuTier = true, cultivationProgressDelta = 12, worldMemoryTag = "رفض أسلوب العائلة وبناء هوية قتالية مستقلة", addFlags = listOf("MARTIAL_DEPARTURE_DONE")))
                    )
                )
            )
        )
    )
}
