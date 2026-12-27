package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val secretPhysiqueArcs: List<StoryArcDefinition> by lazy {
    listOf(
        // 1. CHAOS_BODY (12 nodes) - «ما قبل الاسم الأول» (Section 7.1 + Section 10.4 Example أ)
        buildArc(
            arcId = "CHAOS_BODY",
            backgroundId = null,
            titleAr = "ما قبل الاسم الأول (بنية الفوضى البدائية)",
            titleEn = "Before the First Name (Primordial Chaos Body)",
            hintAr = "مسار سري نادر يتتبع حفرة غير مصنفة عنصرياً ومواد ما قبل العناصر؛ يكشف بنية الفوضى البدائية.",
            hintEn = "Rare 12-node secret arc uncovering pre-elemental relics to awaken Primordial Chaos Body.",
            specs = listOf(
                NodeSpec(1, "الأثر المجهول", "The Unclassified Crater",
                    "على أطراف برية نائية تتوقف طيور السماء وطبقات الضباب حول حفرة حجرية صامتة؛ لا يشعر فيها أصحاب الجذور بأي عنصر معروف.",
                    "At the wild frontier, mist stalls around a quiet stone crater where no conventional element resonates.",
                    choices = listOf(
                        ch("cb1_a", "ادخل الحافة بحذر ولاحظ سلوك الهواء", "Approach the rim slowly and watch the air",
                            "اكتشفت أن الغبار لا ينجذب لنار ولا لماء بل يدور على نفسه.",
                            "Dust spirals quietly inward without favoring fire or water.",
                            fx = StoryEffects(comprehensionDelta = 3, hiddenRepDelta = 2)),
                        ch("cb1_b", "اسأل راعي الحافة تشو عن تاريخ الحفرة", "Question border herdsman Chu about the crater",
                            "أخبرك أن المدارس الخمس تجاهلت المكان لعجزها عن تصنيفه.",
                            "He notes the five orthodox schools left it untouched because none could classify it.",
                            fx = StoryEffects(localRepDelta = 2))
                    )),
                NodeSpec(2, "الحجر الصامت أمام أحجار الفحص", "The Stone Silent to Test Jades",
                    "قرّبتَ قطعة يشم فحص من الصخر الرمادي فلم تضئ بأي لون؛ الصمت هنا أقدم من تقسيم العناصر.",
                    "Test jade stays utterly dark against the gray monolith—this stillness predates elemental names.",
                    choices = listOf(
                        ch("cb2_a", "أرحل عن التخمين واحفظ سكون الملاحظة", "Refrain from forcing a label and observe calmly",
                            "لاحظت خيوطاً رمادية تنسحب تحت السطح.",
                            "Fine gray threads stir quietly beneath the rock.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(3, "شظية ما قبل العناصر", "Pre-Elemental Shard",
                    "بين جذور الصخر تنكشف «شظية ما قبل العناصر» — لا تسخن مع النار ولا تبرد مع الجليد.",
                    "Between slate crevices gleams a Pre-Elemental Shard—indifferent to both heat and frost.",
                    choices = listOf(
                        ch("cb3_a", "استخرج «شظية ما قبل العناصر» بلفافة حرير", "Extract the Pre-Elemental Shard in neutral silk",
                            "نلتَ «شظية ما قبل العناصر»!",
                            "Obtained the Pre-Elemental Shard!",
                            fx = StoryEffects(grantResourceId = "res_pre_element_shard"))
                    )),
                NodeSpec(4, "تأمل عدم التصنيف (اختبار الفهم والموهبة)", "Meditation Before Naming (Comprehension Check)",
                    "لتفهم لماذا لا يتجاوب هذا المورد مع العناصر المعتادة، تحتاج استيعاباً واعياً أو موهبة سرعة الفهم؛ وإن قصّر الفهم الآن يمكنك الثبات بالصبر الجسدي الطويل.",
                    "Understanding why this relic ignores elemental labels takes sharp Comprehension or Fast Comprehension—or patient physical stillness.",
                    choices = listOf(
                        ch("cb4_comp", "حلّل سكون الشظية قبل التسمية (استيعاب 24+)", "Analyze pre-split stillness (Comprehension >= 24)",
                            "انفتح باب إدراك عميق: طاقة ما قبل الانقسام لا ترفض الجذور، لكنها لا تشترطها لبناء البنية!",
                            "You realize primordial frame adaptation neither grants nor requires a Root!",
                            minComprehension = 24, fx = StoryEffects(comprehensionDelta = 5, addFlags = listOf("CB_UNDERSTOOD"))),
                        ch("cb4_tal", "أدرك التناغم بالبديهة السريعة (موهبة سرعة الفهم)", "Grasp the stillness via Fast Comprehension",
                            "فهمت علاقة المورد بمسارات الجسد من المرة الأولى!",
                            "Your Fast Comprehension catches the link immediately!",
                            reqTalentId = "FAST_COMPREHENSION", fx = StoryEffects(comprehensionDelta = 5, addFlags = listOf("CB_UNDERSTOOD"))),
                        ch("cb4_alt", "ثبّت تنفسك الجسدي ساعات طويلة حتى يزول التشوش (مسار الصبر)", "Hold quiet posture for hours until confusion settles",
                            "لم تقرأ كل الدلالات بسرعة، لكنك ثبتّ مسار الجسد بصبر.",
                            "Patient posture anchors your body even without instant insight.",
                            fx = StoryEffects(dantianStabilityDelta = 4, healthDelta = 2))
                    )),
                NodeSpec(5, "رماد الشمس التي لم تشرق", "Ash of the Unrisen Sun",
                    "تحت الحفرة ينكشف فرن قديم مطمور يحوي «رماد الشمس التي لم تشرق»؛ دفء صامت بلا لهب.",
                    "Below the rim lies a buried kiln filled with warm flame-less Ash of the Unrisen Sun.",
                    choices = listOf(
                        ch("cb5_a", "اجمع «رماد الشمس التي لم تشرق» دون تهور", "Collect Ash of the Unrisen Sun carefully",
                            "نلتَ «رماد الشمس التي لم تشرق»!",
                            "Obtained Ash of the Unrisen Sun!",
                            fx = StoryEffects(grantResourceId = "res_unrisen_sun_ash"))
                    )),
                NodeSpec(6, "تدخل طائفة الصقل العنصري", "Meddling of the Elemental Purity Sect",
                    "يوصل خبر الحفرة إلى رسل طائفة متعصبة تدّعي أن كل طاقة خارج العناصر الخمسة رجس ويجب إغلاقها.",
                    "Messengers of an orthodox purity faction arrive claiming uncategorized relics must be sealed.",
                    present = listOf("مبعوث الطائفة لين"),
                    choices = listOf(
                        ch("cb6_a", "حاور المبعوث بالبرهان أن الجسد لا يناقض السماء", "Debate that primordial frame precedes division",
                            "تراجع المبعوث محتاراً أمام حجتك الهادئة.",
                            "Your calm logic leaves the envoy undecided and retreating.",
                            minSmarts = 50, fx = StoryEffects(jianghuRepDelta = 6, hiddenRepDelta = 3)),
                        ch("cb6_b", "صدّ طليعة الطائفة ومنعهم من تدمير الفرن", "Repel their vanguard from shattering the buried kiln",
                            "حميت الحفرة والموارد البدائية!",
                            "You protect the buried kiln and primordial relics!",
                            fx = StoryEffects(jianghuRepDelta = 7, triggerCombatEncounterId = "bandit_scout"))
                    )),
                NodeSpec(7, "تعارض الطاقة في الجسد", "Resonance Clash in the Frame",
                    "إذا كنت تملك جذراً روحياً حالياً يبدأ الجذر بمقاومة الشظية البدائية، وإلا يضغط الجسد المادي لتوسيع أليافه.",
                    "If you hold a Spiritual Root it briefly pushes back; if rootless, your mortal frame strains to adapt.",
                    choices = listOf(
                        ch("cb7_a", "اجعل خطوط الطول جسراً لا حاجزاً", "Let meridians act as a quiet bridge",
                            "هدأت المقاومة دون أن يتضرر جذرك ولا مسارك.",
                            "Friction ebbs smoothly without harming Root or Meridians.",
                            fx = StoryEffects(dantianStabilityDelta = 5, healthDelta = 2))
                    )),
                NodeSpec(8, "قطرة البحر الذي لم يتكوّن", "Drop of the Unformed Sea",
                    "في قلب الحفرة يطفو وعاء بلوري يحوي «قطرة البحر الذي لم يتكوّن» — تتبدد فوراً إن كُسر الوعاء بالقوة.",
                    "At the crater heart floats the Unformed Sea Drop—shattering its vessel destroys the drop.",
                    choices = listOf(
                        ch("cb8_a", "افتح الختم الصوتي برفق لاستلام القطرة", "Unlatch the seal gently without brute force",
                            "نلتَ «قطرة البحر الذي لم يتكوّن» سليمة!",
                            "Obtained the Drop of the Unformed Sea intact!",
                            minComprehension = 24, fx = StoryEffects(grantResourceId = "res_unformed_sea_drop")),
                        ch("cb8_b", "اعتمد على شظية ما قبل العناصر لفتح القفل ببطء", "Use Pre-Elemental Shard to ease the latch open",
                            "انفتح القفل بصمت واستلمت القطرة.",
                            "The quiet latch parts and yields the drop.",
                            reqResourceId = "res_pre_element_shard", fx = StoryEffects(grantResourceId = "res_unformed_sea_drop"))
                    )),
                NodeSpec(9, "السقوط في منطقة الفوضى الصامتة", "Into the Quiet Chaos Hollow",
                    "تشرب القطرة مع الرماد المصفى فتسقط في وعي هادئ تتفكك فيه التصنيفات الصلبة أمام الجسد.",
                    "Swallowing the clear emulsion sinks your senses into quiet pre-form stillness.",
                    choices = listOf(
                        ch("cb9_a", "حافظ على هويتك ولا تغرق في التشتت", "Hold your center and refuse mental drift",
                            "نجحت في تثبيت الروح والوعي.",
                            "Mind and Spirit hold steady inside the void.",
                            fx = StoryEffects(soulProgressDelta = 15, dantianPurityDelta = 4))
                    )),
                NodeSpec(10, "إعادة ترتيب التوازن من الداخل", "Reordering Balance Within",
                    "تعرف الآن: هذه البنية لا تمنحك جذراً روحياً ولا إتقاناً مجانياً للعناصر، بل قابلية نادرة للتكيف.",
                    "You grasp the truth: Primordial Chaos Body grants neither a free Root nor instant elements—only rare adaptability.",
                    choices = listOf(
                        ch("cb10_a", "ثبّت التوازن الجسدي والروحي", "Anchor inner equilibrium",
                            "ارتفعت مقاومة جسدك لتحولات الطاقة.",
                            "Physical adaptation deepens smoothly.",
                            minHealth = 60, fx = StoryEffects(healthDelta = 4, dantianStabilityDelta = 5)),
                        ch("cb10_b", "اكمل التثبيت عبر خطة المسارات الهادئة", "Steady equilibrium via slow meridian breathing",
                            "ثبّتّ التحول بلا إجهاد حاد.",
                            "Equilibrium holds cleanly.",
                            fx = StoryEffects(dantianStabilityDelta = 4))
                    )),
                NodeSpec(11, "الختم قبل النهوض", "Seal Before Awakening",
                    "تومض الموارد البدائية للمرة الأخيرة معلنةً أن الجسد مستعد للاستيقاظ — أو للتحول إن كنت تحمل بنية سابقة.",
                    "Primordial reagents shimmer one last time: your frame is ready to awaken—or transform any prior physique.",
                    choices = listOf(
                        ch("cb11_a", "ثبّت لحظة الولادة الجسدية", "Commit to the awakening threshold",
                            "استعدت كل الأنسجة للقفزة الأخيرة.",
                            "Every vessel and muscle aligns.",
                            fx = StoryEffects(qiDelta = 5, dantianPurityDelta = 4))
                    )),
                NodeSpec(12, "استيقاظ بنية جسد الفوضى البدائية", "Awakening: Primordial Chaos Body",
                    "في صمتٍ مطبق، تتشكل فيك «بنية جسد الفوضى البدائية»! إن كنت بلا جذر فسيظل التشي مغلقاً حتى تجد جذراً، لكن جسدك الآن يحمل أندر القابليات البدائية.",
                    "In crystal silence, Primordial Chaos Body awakens! (Rootless players keep Qi sealed until awakening a Root, while wielding Chaos physical adaptability.)",
                    choices = listOf(
                        ch("cb12_awake", "ثبّت «بنية جسد الفوضى البدائية»", "Awaken Primordial Chaos Body",
                            "استيقظت «بنية جسد الفوضى البدائية» الأسطورية في جسدك!",
                            "Legendary Primordial Chaos Body awakened!",
                            fx = StoryEffects(
                                grantPhysiqueId = "CHAOS_BODY",
                                consumeResourceId = "res_pre_element_shard",
                                jianghuRepDelta = 10,
                                addTitleId = "title_chaos_vessel",
                                addTitleAr = "وعاء الفوضى البدائية",
                                addTitleEn = "Primordial Chaos Bearer"
                            ))
                    ))
            )
        ),

        // 2. HEAVENLY_DEMON_BODY (12 nodes) - «وريث العرش الذي لم يجلس عليه أحد» (Section 7.2)
        buildArc(
            arcId = "HEAVENLY_DEMON_BODY",
            backgroundId = null,
            titleAr = "وريث العرش الذي لم يجلس عليه أحد (جسد الشيطان السماوي)",
            titleEn = "Heir of the Empty Throne (Heavenly Demon Body)",
            hintAr = "مسار سري نادر يواجه إرثاً شيطانياً قديماً ويضع أمامك خيار الاستقلال أم سلسلة التبعية.",
            hintEn = "Rare 12-node arc confronting an ancient Demon Shrine—choose sovereignty or submission.",
            specs = listOf(
                NodeSpec(1, "خريطة بلا اسم طائفة", "Map Without a Sect Seal",
                    "تعثر على خريطة قديمة خالية من أي شعار لطائفة؛ تقود نحو مزار شيطاني منسي في جوف وادٍ ظليل.",
                    "An unsealed antique map points toward a forgotten Demon Shrine inside a shadowed gorge.",
                    choices = listOf(
                        ch("hd1_a", "اتبع إحداثيات الوادي بحذر", "Follow the gorge bearings cautiously",
                            "اكتشفت بوابة سوداء لم يمسسها اللصوص.",
                            "You discover a black slate archway untouched by looters.",
                            fx = StoryEffects(hiddenRepDelta = 3, comprehensionDelta = 2))
                    )),
                NodeSpec(2, "عتبة البوابة السوداء", "Threshold of the Black Gate",
                    "المكان هادئ، لا جماجم ولا مذابح؛ فقط نقوش تتحدث عن وريث اختار ألا يجلس على عرش التدمير.",
                    "Surprisingly, there are no altars of cruelty—only carvings about an heir who refused an empty throne.",
                    choices = listOf(
                        ch("hd2_a", "اقرأ النقوش دون تحيّز", "Read the carvings without prejudice",
                            "فهمت أن القوة المعتمة اختبار إرادة قبل أن تكون غضباً.",
                            "You learn dark discipline tests self-command, not mindless malice.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(3, "الظل الفاحص", "The Examining Shadow",
                    "حارس مسنّ من بقايا الفرع القديم يقف عند العتبة ويختبر ثبات نيتك قبل الدخول.",
                    "An aged caretaker of the old branch tests your composure at the inner gate.",
                    present = listOf("الحارس شوان"),
                    choices = listOf(
                        ch("hd3_a", "اقف ثابتاً وردّ بحزم غير متكبر", "Stand firm and answer without arrogance",
                            "رضي عن هدوئك وأذن لك بالعبور.",
                            "Respecting your poise, he opens the corridor.",
                            minHealth = 60, fx = StoryEffects(dantianStabilityDelta = 3)),
                        ch("hd3_b", "اجب بعقلانية عن معنى السيادة على النفس", "Speak calmly on mastering oneself first",
                            "أومأ برأسه وفتح الباب الحجري.",
                            "He nods quietly and unbars the stone door.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(4, "قاعة العروش الفارغة", "Hall of Empty Thrones",
                    "تسعة كراسٍ حجرية حول موقد منطفئ؛ تروي الألواح أن كل من خضع لشروط الشيوخ صار أداة لا وريثاً.",
                    "Nine stone seats ring an unlit brazier; tablets warn that those who bowed to elder chains became puppets.",
                    choices = listOf(
                        ch("hd4_a", "احفظ تحذير الألواح عن شروط الخضوع", "Remember the warning against hidden binding chains",
                            "تنبهت مبكراً لمكيدة الطاعة العمياء.",
                            "You stay alert against subtle oaths of submission.",
                            fx = StoryEffects(addNoteAr = "وريث الشيطان السماوي يحكم نفسه لا يُقاد بسلاسل الشيوخ."))
                    )),
                NodeSpec(5, "امتحان الضغط المعتم", "Trial of Dark Pressure",
                    "يهبط ضغط بارد داخل الممر يحاول إثارة خوفك أو غضبك معاً.",
                    "A heavy dark pressure settles inside the hall, testing fear and anger alike.",
                    choices = listOf(
                        ch("hd5_a", "تجاوز الضغط بثبات الإرادة", "Walk straight through with Iron Will",
                            "عبرتَ دون أن ينحني كتفك.",
                            "You pass unbroken.",
                            fx = StoryEffects(qiDelta = 4, dantianStabilityDelta = 4))
                    )),
                NodeSpec(6, "لهب القلب المعتم", "Dark Heart Flame",
                    "وسط الموقد يشتعل «لهب القلب المعتم» — لا يقبل من يحاول إطفاءه بالقوة ولا من يحاول ابتلاعه بجشع.",
                    "Inside the brazier flickers the Dark Heart Flame—rejecting both brute force and greedy swallowing.",
                    choices = listOf(
                        ch("hd6_a", "صِغ عهد ضبط متزن واستلم «لهب القلب المعتم»", "Approach in balanced restraint to gather Dark Heart Flame",
                            "حصلت على «لهب القلب المعتم» دون احتراق أو تلوث!",
                            "Obtained Dark Heart Flame cleanly!",
                            minComprehension = 24, fx = StoryEffects(grantResourceId = "res_dark_heart_flame")),
                        ch("hd6_b", "اقترب بتدرج مع تهدئة النفس بالأنفاس العميقة", "Temper breath first and cradle a controlled spark",
                            "حصلت على «لهب القلب المعتم» بأمان.",
                            "You collect Dark Heart Flame safely.",
                            fx = StoryEffects(grantResourceId = "res_dark_heart_flame", healthDelta = -3))
                    )),
                NodeSpec(7, "شروط الشيوخ الكبار (استقلال أم تبعية؟)", "The Elders' Bargain (Autonomy vs. Chains)",
                    "يظهر مجلس من شيوخ بقايا الطائفة ويعرض تسليمك القوة المسرّعة فوراً مقابل «ختم طاعة أبدي»؛ أو يمكنك رفض الختم والاعتماد على جهدك وحدك.",
                    "Surviving elders offer rapid assistance in exchange for a binding loyalty seal—or you may refuse their chains outright.",
                    present = listOf("الشيخ مو", "الشيخ تشانغ"),
                    choices = listOf(
                        ch("hd7_free", "ارفض ختم التبعية: أكون وريث نفسي لا أداة لأحد!", "Refuse the chain: take the hard autonomous path!",
                            "تقبّل شوان قرارك الحر وحذرك أن القادم سيكون أصعب، لكنه شريف وبلا سادة.",
                            "You reject every chain—choosing the harder yet sovereign path.",
                            fx = StoryEffects(addFlags = listOf("HD_REFUSED_CHAINS"), karmaDelta = 4, jianghuRepDelta = 5)),
                        ch("hd7_chain", "اقبل دعمهم المشروط بختم الطاعة (تحمل سلسلة التبعية)", "Accept elder backing with a Submission Chain",
                            "سرّع الشيوخ تدفقك لكن سلسلة تبعية خفية ارتبطت بنقشك؛ وقد تطالبك لاحقاً.",
                            "You accept their fast backing, bearing a hidden Submission Chain mark.",
                            fx = StoryEffects(addFlags = listOf("HD_TOOK_CHAIN"), markSubmissionChain = true, qiDelta = 8))
                    )),
                NodeSpec(8, "تحدي وريث الفرع المنافس", "Challenge of the Rival Heir",
                    "شاب متبجح من فصيل الشيخ مو يريد اختبار أحقيتك أمام الأعمدة التسعة.",
                    "A proud disciple of Elder Mo tests your right before the nine pillars.",
                    choices = listOf(
                        ch("hd8_a", "بارزه بانضباط قتالي دون قتله", "Best him cleanly without cruelty",
                            "سقط سلاحه واعترف بهيبتك.",
                            "Disarmed cleanly, he yields with grudging respect.",
                            fx = StoryEffects(jianghuRepDelta = 6, triggerCombatEncounterId = "bandit_scout"))
                    )),
                NodeSpec(9, "قلب العهد المكسور", "Heart of the Broken Oath",
                    "في المحراب الداخلي يستقر «قلب العهد المكسور» — الأثر الذي تركه وريث قديم حين رفض استعباد الطائفة.",
                    "Inside the inner sanctum rests the Heart of the Broken Oath left by an ancient independent heir.",
                    choices = listOf(
                        ch("hd9_a", "استلم «قلب العهد المكسور»", "Claim the Heart of the Broken Oath",
                            "نلتَ «قلب العهد المكسور»!",
                            "Obtained Heart of the Broken Oath!",
                            fx = StoryEffects(grantResourceId = "res_broken_oath_heart"))
                    )),
                NodeSpec(10, "تهيئة الجسد لاستقبال النار المعتمة", "Conditioning the Frame",
                    "تدرك أن تقنيات النور أو اليانغ الصرف ستُربك هذه البنية لاحقاً ما لم تنضبط المسارات.",
                    "You learn light/solar conflicts will jar Dantian stability unless tightly disciplined.",
                    choices = listOf(
                        ch("hd10_a", "ثبّت المسارات حول اللهب المعتم", "Steady your frame around Dark Heart Flame",
                            "أصبحت القنوات قادرة على تحمل الطاقة المعتمة دون فقدان العقل.",
                            "Your channels hold dark currents calmly.",
                            fx = StoryEffects(dantianStabilityDelta = 5))
                    )),
                NodeSpec(11, "موقف المبادئ الأخلاقية", "Moral Bearing",
                    "تثبت أن البنية الشيطانية السماوية لا تجبر حاملها على الشر، بل تمنحك اختيارك الكامل في الجيانغهو.",
                    "You affirm that a Heavenly Demon Body shapes energy, never your moral compass.",
                    choices = listOf(
                        ch("hd11_a", "اختر السيادة المسؤولة", "Affirm sovereign self-restraint",
                            "صفت نيتك من الشوائب الخفية.",
                            "Your heart holds clean resolve.",
                            fx = StoryEffects(karmaDelta = 3, hiddenRepDelta = 4))
                    )),
                NodeSpec(12, "استيقاظ بنية جسد الشيطان السماوي", "Awakening: Heavenly Demon Body",
                    "يندمج لهب القلب المعتم وقلب العهد المكسور في جسدك لتستيقظ «بنية جسد الشيطان السماوي» الأسطورية!",
                    "Dark Heart Flame and Broken Oath Heart fuse—awakening the Legendary Heavenly Demon Body!",
                    choices = listOf(
                        ch("hd12_awake", "أيقظ «بنية جسد الشيطان السماوي»", "Awaken Heavenly Demon Body",
                            "استيقظت «بنية جسد الشيطان السماوي» في جسدك!",
                            "Legendary Heavenly Demon Body awakened!",
                            reqResourceId = "res_dark_heart_flame",
                            fx = StoryEffects(
                                grantPhysiqueId = "HEAVENLY_DEMON_BODY",
                                consumeResourceId = "res_broken_oath_heart",
                                jianghuRepDelta = 8,
                                addTitleId = "title_heavenly_demon_heir",
                                addTitleAr = "وريث العرش الفارغ",
                                addTitleEn = "Heir of the Empty Throne"
                            ))
                    ))
            )
        ),

        // 3. TEN_THOUSAND_SWORDS_BODY (12 nodes) - «قبر السيوف التي لم تنحنِ» (Section 7.3 + Example ج)
        buildArc(
            arcId = "TEN_THOUSAND_SWORDS_BODY",
            backgroundId = null,
            titleAr = "قبر السيوف التي لم تنحنِ (بنية العشرة آلاف سيف)",
            titleEn = "Tomb of Unbowed Swords (Ten Thousand Swords Body)",
            hintAr = "مسار سري نادر يجمع نية عشر قاعات سيفية ويستيقظ بنية العشرة آلاف سيف (لا يمنح نصراً مجانياً).",
            hintEn = "12-node secret arc across ten sword-intent halls to awaken Ten Thousand Swords Body.",
            specs = listOf(
                NodeSpec(1, "خريطة ساحة التدريب المنسية", "Map of the Forgotten Sword Yard",
                    "بائع خردة يعرض عليك لوحاً معدنياً مغطى بصدأ السنين يحمل إحداثيات ساحة سيوف مهجورة بين الجبال.",
                    "A scrap peddler hands over a rusted iron plate pointing to an abandoned sword tomb.",
                    choices = listOf(
                        ch("ts1_a", "اتبع النقش نحو الساحة المهجورة", "Follow the plate to the ruined sword yard",
                            "وصلت إلى ساحة حجرية تغرس فيها مئات السيوف الصدئة.",
                            "You reach a stone yard bristling with weathered blades.",
                            fx = StoryEffects(jianghuRepDelta = 2))
                    )),
                NodeSpec(2, "ترتيب المبارزات القديمة", "Reconstructing Old Duels",
                    "من خلال آثار الثلم على الأعمدة يمكنك قراءة حركات المبارزات القديمة خطوة بخطوة.",
                    "Notches on the stone pillars preserve the exact sequence of ancient duels.",
                    choices = listOf(
                        ch("ts2_a", "تتبع آثار النصال بعناية", "Trace the blade scars patiently",
                            "انكشف موضع المحور المخفي تحت الساحة.",
                            "You uncover the hidden latch beneath the yard.",
                            minSmarts = 42, fx = StoryEffects(comprehensionDelta = 4)),
                        ch("ts2_b", "أمسك عصا خشبية وأعد تمثيل الوقفات", "Trace the stances step by step with a wooden stick",
                            "شعرت بإيقاع المبارزات وانفتح الدرج الصخري.",
                            "Reenacting the stances clicks the stone stair open.",
                            fx = StoryEffects(healthDelta = 2, comprehensionDelta = 2))
                    )),
                NodeSpec(3, "العمود الصامت", "The Silent Pillar",
                    "بوابة القبر لا تتطلب إسالة دم؛ بل فهماً هادئاً بأن السيف أداة انضباط لا استعراض.",
                    "The tomb door asks for neither blood nor pride—only quiet blade discipline.",
                    choices = listOf(
                        ch("ts3_a", "قف بخشوع أمام النصال القديمة", "Bow calmly before the unbowed blades",
                            "انزاح الباب الحجري بصفير هواء خفيف.",
                            "Stone doors glide open on calm wind.",
                            fx = StoryEffects(karmaDelta = 2))
                    )),
                NodeSpec(4, "غبار النصل الأول", "Dust of the First Blade",
                    "فوق المذبح الأول يستقر «غبار النصل الأول» — تذكار أقدم أستاذ بنى هذه الساحة.",
                    "On the outer plinth rests Dust of the First Blade.",
                    choices = listOf(
                        ch("ts4_a", "اجمع «غبار النصل الأول»", "Gather Dust of the First Blade",
                            "حصلت على «غبار النصل الأول»!",
                            "Obtained Dust of the First Blade!",
                            fx = StoryEffects(grantResourceId = "res_first_blade_dust"))
                    )),
                NodeSpec(5, "القاعات الخمس الأولى", "First Five Intent Chambers",
                    "لكل قاعة مبدأ سيف مختلف: الاستقامة، السرعة، التوقيت، الصد، والانسياب.",
                    "Five halls teach distinct principles: straightness, speed, timing, parry, and flow.",
                    choices = listOf(
                        ch("ts5_a", "تأمل في المبادئ الخمسة بانتظام", "Study all five sword principles calmly",
                            "زادت دقة معرفتك بأصول القتال بالسيف.",
                            "Your foundational blade comprehension deepens.",
                            fx = StoryEffects(comprehensionDelta = 4))
                    )),
                NodeSpec(6, "الممرّ السادس: اختبار الصمود وقلب السيف (Section 10.4 Example ج)", "Hall Six: Stance & Sword-Heart Test",
                    "تهبّ رياح نصلية باردة عبر الممر السادس؛ تحتاج جسداً ثابتاً (68+) أو موهبة «قلب السيف» للتقدم مباشرة، أو يمكنك الاحتماء بدروع الأعمدة الساقطة والتدرج.",
                    "Sharp blade-winds sweep Hall Six; endure with Body >= 68 or Sword Heart talent, or pace carefully behind fallen pillars.",
                    choices = listOf(
                        ch("ts6_body", "اثبت وسط رياح النصل بصلابة الجسد (جسد 68+)", "Endure the blade wind with sturdy Body >= 68",
                            "ثبتّ قدميك وعبرتَ الممر السادس مرفوع الرأس!",
                            "Your conditioned body endures the cutting draft cleanly!",
                            minHealth = 68, fx = StoryEffects(healthDelta = 2, comprehensionDelta = 4)),
                        ch("ts6_tal", "ساير تيار النصل بموهبة «قلب السيف»", "Flow with the blade draft via Sword Heart",
                            "قرأ قلب السيف اتجاه الريح قبل وصولها!",
                            "Sword Heart reads every razor gust beforehand!",
                            reqTalentId = "SWORD_HEART", fx = StoryEffects(comprehensionDelta = 5, dantianStabilityDelta = 3)),
                        ch("ts6_alt", "تدرّج من عمود إلى عمود مع قراءة الإيقاع", "Step pillar by pillar timing every pause",
                            "نجحت في العبور بسلام بعد جهد طويل وتعلّم صبور.",
                            "Careful shelter-stepping gets you through safely.",
                            fx = StoryEffects(healthDelta = -4, comprehensionDelta = 3))
                    )),
                NodeSpec(7, "منافس القبر الشاب", "The Young Tomb Challenger",
                    "مبارز متعجل يسعى لأخذ النصال المعروضة لبيعها في السوق.",
                    "A brash wanderer seeks to strip blades from the shrine for silver.",
                    choices = listOf(
                        ch("ts7_a", "اكبح اندفاعه بنزول سلمي سريع", "Check him cleanly with swift footwork",
                            "غادر الساحة دون المساس بسيف واحد.",
                            "He withdraws empty-handed.",
                            fx = StoryEffects(jianghuRepDelta = 5, triggerCombatEncounterId = "bandit_scout"))
                    )),
                NodeSpec(8, "شظايا نية السيوف العشرة", "Ten Sword-Intent Shards",
                    "عند القاعة العاشرة تتجمع «شظايا نية السيوف العشرة» — ليست سيوفاً حقيقية بل خلاصة عشرة مبادئ.",
                    "At the tenth hall rest the Ten Sword-Intent Shards—distilled principles, never free weapons.",
                    choices = listOf(
                        ch("ts8_a", "اجمع «شظايا نية السيوف العشرة»", "Gather the Ten Sword-Intent Shards",
                            "حصلت على «شظايا نية السيوف العشرة»!",
                            "Obtained Ten Sword-Intent Shards!",
                            fx = StoryEffects(grantResourceId = "res_ten_sword_intent_shards", unlockTechniqueId = "tech_damo_sword"))
                    )),
                NodeSpec(9, "رفض السيف المزيّف", "Rejecting False Mastery",
                    "لوح الختام يذكّرك: البنية تفتح استيعاب السيوف، لكنها لا تعطي انتصاراً مجانياً ولا عشرين ألف سيف سحري.",
                    "The final plaque reminds you: physique aids blade learning—never granting free wins or instant mastery.",
                    choices = listOf(
                        ch("ts9_a", "احترم ثمن التدريب الطويل", "Honor the discipline of real training",
                            "ازداد ثبات روحك القتالية.",
                            "Your martial resolve deepens.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(10, "محاذاة الساعد والكتف", "Wrist & Shoulder Alignment",
                    "ترتب المسارات بين الأصابع والكتفين لاستقبال دقة السلاح.",
                    "Align channels down your forearm for clean weapon control.",
                    choices = listOf(
                        ch("ts10_a", "أكمل تمرين الثبات مع غبار النصل الأول", "Complete wrist alignment with First Blade Dust",
                            "زادت دقة قبضتك على أي سلاح.",
                            "Weapon handling sharpens distinctly.",
                            fx = StoryEffects(dantianStabilityDelta = 4, qiDelta = 4))
                    )),
                NodeSpec(11, "هدوء السيف المغمود", "Stillness of the Sheathed Blade",
                    "تستعد الأنسجة لتشرب نية القاعات العشرة دفعة واحدة.",
                    "Your posture holds quiet readiness before final awakening.",
                    choices = listOf(
                        ch("ts11_a", "أمسك غبار النصل وشظايا النية معاً", "Hold Dust and Intent Shards in serene poise",
                            "سرت برودة معدنية صافية في عظام اليدين.",
                            "Clean metallic clarity courses down your arms.",
                            fx = StoryEffects(healthDelta = 2, qiDelta = 4))
                    )),
                NodeSpec(12, "استيقاظ بنية جسد العشرة آلاف سيف", "Awakening: Ten Thousand Swords Body",
                    "تستيقظ في جسدك «بنية جسد العشرة آلاف سيف» الأسطورية! يصير تعلم تقنيات السيف أيسر، مع بقاء الحاجة لإتقان كل تقنية بجهدك.",
                    "Legendary Ten Thousand Swords Body awakens! Blade techniques learn faster, while real practice remains your own.",
                    choices = listOf(
                        ch("ts12_awake", "أيقظ «بنية جسد العشرة آلاف سيف»", "Awaken Ten Thousand Swords Body",
                            "استيقظت «بنية جسد العشرة آلاف سيف» في جسدك!",
                            "Legendary Ten Thousand Swords Body awakened!",
                            reqResourceId = "res_ten_sword_intent_shards",
                            fx = StoryEffects(
                                grantPhysiqueId = "TEN_THOUSAND_SWORDS_BODY",
                                consumeResourceId = "res_ten_sword_intent_shards",
                                jianghuRepDelta = 10,
                                addTitleId = "title_unbowed_sword",
                                addTitleAr = "سليل السيوف التي لم تنحنِ",
                                addTitleEn = "Unbowed Blade Heir"
                            ))
                    ))
            )
        ),

        // 4. HEAVENLY_MASSACRE_DEMON_BODY (12 nodes) - «ساحة الأسماء التي لم تُمحَ» (Section 7.4: non-murderous!)
        buildArc(
            arcId = "HEAVENLY_MASSACRE_DEMON_BODY",
            backgroundId = null,
            titleAr = "ساحة الأسماء التي لم تُمحَ (شيطان المذبحة السماوي)",
            titleEn = "Field of Un-erased Names (Heavenly Massacre Demon Body)",
            hintAr = "مسار سري نادر يركز على تاريخ ساحة معركة قديمة وحفظ أسماء المدنيين الضحايا؛ لا يشجع القتل العشوائي.",
            hintEn = "12-node secret arc honoring forgotten battlefield history—never rewarding senseless murder.",
            specs = listOf(
                NodeSpec(1, "برج المراقبة المهجور", "The Abandoned Watchtower",
                    "على أطراف سهل قديم تجد برج مراقبة حجري حُكّت منه أسماء فرقة كاملة وأهل قرية مجاورة منذ عقود.",
                    "On a quiet plain stands an old watchtower whose stone roster had village names chiseled off decades ago.",
                    choices = listOf(
                        ch("hm1_a", "توقف واقرأ الآثار الباقية على الحجر", "Trace the faint chisel marks on the stone",
                            "عزمتَ على معرفة الحقيقة التاريخية للمكان.",
                            "You resolve to uncover what was erased here.",
                            fx = StoryEffects(karmaDelta = 2, hiddenRepDelta = 3))
                    )),
                NodeSpec(2, "ندبة الأرض الصامتة", "Scar of the Silent Plain",
                    "المكان يحمل ثقلاً ذهنياً يختبر أعصاب الزائرين؛ الكثيرون يفرّون قبل بلوغ العمق.",
                    "A heavy martial pressure settles across the plain, shaking unsteady visitors.",
                    choices = listOf(
                        ch("hm2_a", "ثبّت أنفاسك وامشِ في السهل بهدوء", "Steady your breath and walk the field calmly",
                            "تحملت الثقل دون ذعر أو تهور.",
                            "You endure the heavy air with clear poise.",
                            minHealth = 58, fx = StoryEffects(dantianStabilityDelta = 3)),
                        ch("hm2_b", "اجلس قليلاً لتتعود الحواس على السكون", "Rest at the rim until your senses adjust",
                            "تكيّفت حواسك مع ضغط الساحة القديم.",
                            "Your nerves adjust patiently to the weight.",
                            fx = StoryEffects(healthDelta = 2))
                    )),
                NodeSpec(3, "سجل القرية الممزق", "Torn Village Ledger",
                    "في دار عجوز قريبة من السهل تجد بقايا سجل يحتوي أسماء مزارعين وفلاحين أنقذوا الجرحى يوم المعركة ثم مُحيت أسماؤهم.",
                    "An elder nearby keeps a torn ledger naming villagers who rescued the wounded before their names were erased.",
                    present = listOf("العجوز باي"),
                    choices = listOf(
                        ch("hm3_a", "انسخ أسماء الضحايا والشجعان بأمانة", "Copy the villagers' erased names faithfully",
                            "جمعت خمسة أسماء منسية لحفظ حقهم.",
                            "You record five forgotten civilian names.",
                            fx = StoryEffects(addFlags = listOf("HM_NAMES_COPIED"), karmaDelta = 4))
                    )),
                NodeSpec(4, "تحذير من أسطورة الدم المزيفة", "Refuting the Bloody Myth",
                    "يعترضك محتال يدّعي أن القوة هنا تأتي من القتل الأعمى، لكن النقش يثبت أن المقصود هو الصمود تحت ضغط المعركة دون انهيار.",
                    "A charlatan claims the tomb rewards blind slaughter—yet the stele clarifies it rewards steadfast endurance.",
                    choices = listOf(
                        ch("hm4_a", "واجه كذبه بالنص التاريخي الحقيقي", "Refute him using the genuine stele record",
                            "أدركت أن هذه البنية لا تكافئ القتل العشوائي إطلاقاً.",
                            "You expose the lie: senseless killing never advances this path.",
                            fx = StoryEffects(comprehensionDelta = 4, karmaDelta = 3))
                    )),
                NodeSpec(5, "راية الصمت القرمزية", "Banner of Crimson Silence",
                    "تحت سقف البرج تنكشف «راية الصمت القرمزية»؛ لم تسلّم إلا بعد قراءة الأسماء المخفية باحترام.",
                    "Beneath the watchtower eaves rests the Banner of Crimson Silence, yielding only after honoring the hidden roster.",
                    choices = listOf(
                        ch("hm5_a", "أنزل «راية الصمت القرمزية» بعد تلاوة الأسماء", "Lower the Banner of Crimson Silence respectfully",
                            "حصلت على «راية الصمت القرمزية»!",
                            "Obtained Banner of Crimson Silence!",
                            reqFlag = "HM_NAMES_COPIED", fx = StoryEffects(grantResourceId = "res_crimson_silence_banner")),
                        ch("hm5_b", "اسأل العجوز باي عن الاسم المفقود أولاً ثم عد", "Confirm the missing family name with Elder Bai and return",
                            "استلمت «راية الصمت القرمزية» بكرامة!",
                            "You earn the Banner of Crimson Silence cleanly!",
                            fx = StoryEffects(grantResourceId = "res_crimson_silence_banner", karmaDelta = 2))
                    )),
                NodeSpec(6, "ضغط الألف سلاح", "Pressure of a Thousand Blades",
                    "عند وسط السهل يرتفع ضغط قتالي حاد يختبر قدرة الجسد على مواصلة التوازن في المعارك الطويلة.",
                    "At the plain's center, battle-intent pressure tests prolonged endurance.",
                    choices = listOf(
                        ch("hm6_a", "أدِّ وقفة قتالية ثابتة حتى يهدأ الهواء", "Hold a disciplined martial stance until the gale ebbs",
                            "تصمد عظامك وأعصابك تحت الضغط القاسي.",
                            "Bones and focus hold firm beneath crushing weight.",
                            fx = StoryEffects(healthDelta = 4, jianghuRepDelta = 4))
                    )),
                NodeSpec(7, "إعادة نقش الأسماء في نصب القرية", "Carving the Names Back",
                    "قبل المضي قدماً، تعيد نقش الأسماء المنسية على نصب القرية بالحبر والحجر أمام أهلها.",
                    "Before stepping further, carve the forgotten names onto the village monument before its elders.",
                    choices = listOf(
                        ch("hm7_a", "انقش الأسماء كاملة وأقم تذكار الوفاء", "Restore the erased names onto the village monument",
                            "استعاد أهل القرية ذكرى أحبائهم بدموع الامتنان.",
                            "Villagers watch with quiet gratitude as every name returns to stone.",
                            fx = StoryEffects(
                                addFlags = listOf("HM_NAMES_RESTORED"),
                                karmaDelta = 6,
                                localRepDelta = 8,
                                worldMemoryTag = "أعاد نقش أسماء المدنيين المنسية على نصب السهل"
                            ))
                    )),
                NodeSpec(8, "اختبار نية المعركة المنضبطة", "Trial of Disciplined Battle Intent",
                    "شبح ذكرى قديمة في الساحة يختبر هل تقاتل لتحمي وتثبت أم لتفقد صوابك.",
                    "An echo of the ancient garrison tests whether battle pressure turns you reckless or composed.",
                    choices = listOf(
                        ch("hm8_a", "ثبّت نية القتال تحت العقل والاتزان", "Keep battle intent subordinate to reason",
                            "استجاب السهل لهيبتك الهادئة لا لغضب أعمى.",
                            "The field yields to calm resolve, not fury.",
                            fx = StoryEffects(dantianStabilityDelta = 5, soulProgressDelta = 15))
                    )),
                NodeSpec(9, "قائد اللصوص المتربص", "The Looting Marauder",
                    "قطاع طرق يحاولون نهب الآثار الحجرية بعد انكشاف مدخل السهل.",
                    "Marauders attempt to plunder the freshly uncovered memorial stones.",
                    choices = listOf(
                        ch("hm9_a", "اطرد اللصوص وحافظ على قدسية النصب", "Drive off the looters and protect the monument",
                            "انتصرت بوضوح وحفظت الساحة من النهب.",
                            "You drive them out and keep the shrine intact.",
                            fx = StoryEffects(jianghuRepDelta = 7, triggerCombatEncounterId = "bandit_scout"))
                    )),
                NodeSpec(10, "قلب الراية التي لم تسقط", "Heart of the Unfallen Banner",
                    "لأنك أعدت الأسماء المنقوشة وصددت النهب، ينفتح تجويف النصب مانحاً «قلب الراية التي لم تسقط».",
                    "Because you restored erased names cleanly, the inner stone yields the Heart of the Unfallen Banner.",
                    choices = listOf(
                        ch("hm10_a", "تسلّم «قلب الراية التي لم تسقط»", "Receive the Heart of the Unfallen Banner",
                            "حصلت على «قلب الراية التي لم تسقط»!",
                            "Obtained Heart of the Unfallen Banner!",
                            reqFlag = "HM_NAMES_RESTORED", fx = StoryEffects(grantResourceId = "res_unfallen_banner_heart"))
                    )),
                NodeSpec(11, "ضبط الحدود بين الشراسة والفوضى", "Line Between Resolve and Chaos",
                    "تدرك أن بنية شيطان المذبحة السماوي لا تمنح جذر دم تلقائياً، وأن الإفراط العنيف يربك الروح والدانتيان.",
                    "You understand this physique grants no free Blood Root, and unrestrained rage disturbs Soul & Dantian.",
                    choices = listOf(
                        ch("hm11_a", "ثبّت الضابط القتالي النقي", "Seal pure martial restraint",
                            "تمهدت المسارات والروح للتحول الأخير.",
                            "Body and Soul steady for final awakening.",
                            fx = StoryEffects(dantianPurityDelta = 4, dantianStabilityDelta = 5))
                    )),
                NodeSpec(12, "استيقاظ بنية شيطان المذبحة السماوي", "Awakening: Heavenly Massacre Demon Body",
                    "تلتف راية الصمت حول قلب الراية غير الساقطة فتستيقظ «بنية شيطان المذبحة السماوي» — صمود لا ينكسر تحت ضغط المعارك الطويلة!",
                    "Banner and Unfallen Heart align—awakening the Legendary Heavenly Massacre Demon Body of unyielding battle composure!",
                    choices = listOf(
                        ch("hm12_awake", "أيقظ «بنية شيطان المذبحة السماوي»", "Awaken Heavenly Massacre Demon Body",
                            "استيقظت «بنية شيطان المذبحة السماوي» الأسطورية في جسدك!",
                            "Legendary Heavenly Massacre Demon Body awakened!",
                            reqResourceId = "res_unfallen_banner_heart",
                            fx = StoryEffects(
                                grantPhysiqueId = "HEAVENLY_MASSACRE_DEMON_BODY",
                                consumeResourceId = "res_unfallen_banner_heart",
                                jianghuRepDelta = 10,
                                addTitleId = "title_unfallen_banner",
                                addTitleAr = "حافظ الأسماء التي لم تُمحَ",
                                addTitleEn = "Keeper of Un-erased Names"
                            ))
                    ))
            )
        )
    )
}
