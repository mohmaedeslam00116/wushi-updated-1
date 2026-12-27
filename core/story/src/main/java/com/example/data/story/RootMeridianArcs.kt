package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val rootAndMeridianArcs: List<StoryArcDefinition> by lazy {
    listOf(
        // 1. ROOT_AWAKENING (10 nodes) - Rare post-birth awakening with logged source
        buildArc(
            arcId = "ROOT_AWAKENING",
            backgroundId = null,
            titleAr = "نداء الجذر الغافي",
            titleEn = "Awakening of the Dormant Root",
            hintAr = "يُفتح لمن وُلد بلا جذر روحي عند تتبّع أثر روحي أو حجر فحص نادر.",
            hintEn = "Available to rootless characters seeking a rare spirit-jade awakening.",
            specs = listOf(
                NodeSpec(
                    1, "همس حجر الفحص البارد", "Whispers of a Cold Test Stone",
                    "عشت سنواتك الأولى بلا استجابة للتشي، لكن عجوزاً يبيع الخزف يلاحظ دفئاً خافتاً في يدك عند لمس شظية يشم قديمة.",
                    "Living rootless never stopped your Jianghu training, yet an old porcelain peddler notices a faint hum when your palm grazes a cracked spirit jade.",
                    present = listOf("العجوز يانغ"),
                    choices = listOf(
                        ch("ra1_a", "اسأل العجوز عن مصدر الشظية", "Ask the peddler about the shard's origin",
                            "كشف لك عن مذبح مهجور في تلال الصمت حيث فُقدت أحجار الفحص القديمة.",
                            "He points you toward a forgotten altar in the Silent Hills.",
                            fx = StoryEffects(addFlags = listOf("RA_CLUE_HILLS"), addNoteAr = "دليل: مذبح تلال الصمت")),
                        ch("ra1_b", "تفحّص الشظية بهدوء ودون كشف اسمك", "Inspect the shard quietly without giving your name",
                            "لاحظت رمز خشب متآكل على ظهر الحجر ودفعت فضة قليلة لشرائه.",
                            "You spot a weathered Wood sigil on the stone and purchase it quietly.",
                            fx = StoryEffects(silverDelta = -10L, addFlags = listOf("RA_SHARD_BOUGHT")))
                    )
                ),
                NodeSpec(
                    2, "بوابة التلال المهجورة", "Gate of the Silent Hills",
                    "عند سفح التلال يقف حارس مسنّ من أتباع معبد مهجور يراقب كل عابر نحو النبع القديم.",
                    "At the hillside shrine, an aging caretaker watches travelers approaching the moss-covered spring.",
                    
                    present = listOf("الحارس شين"),
                    choices = listOf(
                        ch("ra2_a", "أصلح السياج المنهار مقابل السماح بالعبور", "Help repair the broken fence for passage",
                            "قدّر الحارس جهدك الجسدي وسمح لك بالجلوس قرب الحوض الهادئ.",
                            "Appreciating your hard work, the caretaker lets you approach the spring.",
                             fx = StoryEffects(healthDelta = 1, localRepDelta = 3)),
                        ch("ra2_b", "اعتمد على سرعة بديهتك لقراءة نقوش السور", "Decipher the outer wall inscriptions",
                            "فككت تحذير الغمر المبكر وعرفت متى يخفت تيار الهواء البارد.",
                            "You decode the early-immersion warning carved along the outer wall.",
                            minSmarts = 40, fx = StoryEffects(comprehensionDelta = 3))
                    )
                ),
                NodeSpec(
                    3, "النبع الراكد والبلورة", "The Still Spring & Crystal",
                    "تحت جذور شجرة جافة تستقر بلورة مغطاة بالطحلب؛ يبدو أن أحداً حاول إغلاق مجرى الطاقة المحيط بها منذ عقود.",
                    "Beneath dry roots rests a moss-clad crystal sealed off decades ago to hide its gentle pulse.",
                    choices = listOf(
                        ch("ra3_a", "نظف الطحالب ببطء دون خدش البلورة", "Clean the moss gently without scratching the crystal",
                            "انكشفت ثلاث قنوات دقيقة متصلة بجذر الأرض.",
                            "Three delicate channels linked to the earth-vein emerge unscathed.",
                            fx = StoryEffects(dantianStabilityDelta = 3)),
                        ch("ra3_b", "استخدم فطنتك لتتبع تسرب الرطوبة", "Trace the moisture pattern first",
                            "عزلت الرواسب الفاسدة قبل لمس النواة.",
                            "You clear stagnant silt before touching the crystal core.",
                            fx = StoryEffects(comprehensionDelta = 2, spiritStonesDelta = 1))
                    )
                ),
                NodeSpec(
                    4, "اختبار الجسد والاحتمال", "Trial of Endurance",
                    "انطلاق الصدى من البلورة يفرض ضغطاً بارداً على عظامك ومفاصلك؛ التحمل وحده يمنع الانهيار.",
                    "A chilling resonance radiates from the crystal into your marrow; physical composure keeps you upright.",
                    choices = listOf(
                        ch("ra4_a", "تماسك بجسدك المصقول في فنون الجيانغهو", "Hold steady using Jianghu body conditioning",
                            "امتص جسدك المدرب الموجة الأولى دون تمزق.",
                            "Your tempered mortal body absorbs the pulse cleanly.",
                            minHealth = 60, fx = StoryEffects(healthDelta = 2, addFlags = listOf("RA_STEADIED"))),
                        ch("ra4_b", "تنفس ببطء واستخدم عشبة مهدئة بدلاً من المكابرة", "Use slow breath and calming herbs instead of brute force",
                            "خففت الضغط الجسدي بعناية وحفظت توازنك دون إصابة.",
                            "You soften the pressure with steady breathing and calming herbs.",
                            fx = StoryEffects(silverDelta = -20L, dantianStabilityDelta = 4))
                    )
                ),
                NodeSpec(
                    5, "ذاكرة المعلّم الغائب", "Memory of the Absent Master",
                    "يظهر لوح منقوش يشرح أن الإيقاظ لا يصنع معجزة؛ بل قد يكشف بذرة روحية متواضعة كانت مدفونة أو محجوبة فقط.",
                    "A carved stele explains that awakening creates no instant prodigy—it only uncovers a buried spiritual seed, if one slumbers.",
                    choices = listOf(
                        ch("ra5_a", "اقرأ الشرح الكامل واحترم القيود", "Read the full warning and respect its limits",
                            "فهمت أن الإيقاظ بداية طريق طويل، لا اختصاراً للزراعة.",
                            "You accept that awakening is only a beginning, never a shortcut.",
                            fx = StoryEffects(comprehensionDelta = 4, dantianPurityDelta = 3)),
                        ch("ra5_b", "سجّل الملاحظة في أرشيفك واستعد", "Record the warning in your principles",
                            "ثبّتّ قاعدة عدم التسرع في تنقية الطاقة.",
                            "You note the principle of patient energy guidance.",
                            fx = StoryEffects(addNoteAr = "لا إيقاظ بلا سبب ومصدر واضح."))
                    )
                ),
                NodeSpec(
                    6, "منافس المعبد المنهار", "Rival at the Shrine",
                    "قاطع طريق من ذوي الجذور الرديئة يحاول انتزاع البلورة ظناً منه أنها سترفع درجته إلى السماوي فوراً.",
                    "A desperate rogue tries to seize the crystal, convinced it will instantly upgrade his root grade.",
                    
                    present = listOf("المتطفل هوو"),
                    choices = listOf(
                        ch("ra6_a", "واجهه بفنون القتال الجسدي الخالصة", "Confront him with pure Jianghu martial skill",
                            "أثبتّ أن القتال البشري المنضبط يهزم الطمع الأعمى.",
                            "Disciplined martial form defeats blind greed.",
                             fx = StoryEffects(jianghuRepDelta = 6, triggerCombatEncounterId = "enc_bandit")),
                        ch("ra6_b", "اكشف له خدعة النقش الناقص ليغادر مقتنعاً", "Reveal the missing seal clause so he leaves convinced",
                            "انسحب خائباً دون إراقة دم بعد رؤية الخطوط المكسورة.",
                            "Seeing the broken seal clause, he departs empty-handed.",
                            minSmarts = 45, fx = StoryEffects(karmaDelta = 3, localRepDelta = 4))
                    )
                ),
                NodeSpec(
                    7, "انتظار ليلة الندى", "Waiting for the Dew Night",
                    "يوصي الحارس شين بانتظار الرطوبة المتوازنة قبل محاولة الاستيقاظ الحقيقية.",
                    "Caretaker Shen advises waiting for balanced night dew before touching the inner basin.",
                    
                    choices = listOf(
                        ch("ra7_a", "صِفِ الحوض من الشوائب حتى الفجر", "Clear the basin until dawn",
                            "أصبح تدفق الين والماء حول النبع صافياً.",
                            "The flow surrounding the spring turns calm and transparent.",
                             fx = StoryEffects(dantianPurityDelta = 5)),
                        ch("ra7_b", "اجمع أوراق السرخس المضيء لتحسين الوسط", "Gather luminous fern leaves to steady the air",
                            "أضافت الأعشاب ثباتاً لطفاً للطقس.",
                            "Wild herbs soften the cold draft around the stone.",
                            fx = StoryEffects(healthDelta = 2, dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(
                    8, "الشق بين الدانتيان والجذر", "The Seam of Awakening",
                    "حين يلامس الماء المصفى راحتيك، تشعر إما بخيط من الخشب، أو شرارة نار، أو موج ماء ساكن ينتظر انفتاحاً صادقاً.",
                    "As purified water meets your palms, you sense a faint strand—Wood, Water, or dormant Fire—awaiting steady focus.",
                    choices = listOf(
                        ch("ra8_a", "اتجه لاستيقاظ جذر الخشب الهادئ", "Attune toward the quiet Wood strand",
                            "استجابت طاقتك لخيط الخشب الحي.",
                            "Your dormant affinity responds to living Wood.",
                            fx = StoryEffects(addFlags = listOf("RA_PREFER_WOOD"), comprehensionDelta = 2)),
                        ch("ra8_b", "اتجه لاستيقاظ جذر الماء الصافي", "Attune toward the clear Water strand",
                            "استجابت طاقتك لصفاء الماء.",
                            "Your dormant affinity responds to tranquil Water.",
                            fx = StoryEffects(addFlags = listOf("RA_PREFER_WATER"), dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(
                    9, "الامتحان الأخير للثبات", "Final Test of Steadiness",
                    "تحاول الشظية العودة للسكون إن اضطرب تنفسك؛ هذه اللحظة تقرر إن كان الإيقاظ حقيقياً.",
                    "The crystal threatens to sink back into silence if your breath falters.",
                    choices = listOf(
                        ch("ra9_a", "ثبّت التركيز عبر الاستيعاب الهادئ", "Anchor focus through calm comprehension",
                            "استقرت النواة في عمق دانتيانك.",
                            "The core settles cleanly inside your spirit.",
                            minComprehension = 18, fx = StoryEffects(dantianStabilityDelta = 5)),
                        ch("ra9_b", "ادفع بصلابة إرادتك لتجاوز الارتجاف", "Push past the tremor with steady grit",
                            "تحملت الارتجاف حتى هدأت الدائرة.",
                            "You endure the tremor until the circuit calms.",
                            fx = StoryEffects(healthDelta = -4, dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(
                    10, "ظهور الجذر من مصدره", "Root Awakened From Its True Source",
                    "تومض الشظية للمرة الأخيرة وتنطفئ؛ لم تعد بلا جذر، وسُجّل سبب إيقاظك في سجل حياتك ليبقى مرتبطاً بهذه الرحلة لا بالوهم.",
                    "The shard flashes once and goes dark. You are no longer rootless—and the exact source of your awakening is permanently recorded.",
                    choices = listOf(
                        ch("ra10_wood", "ثبّت إيقاظ جذر الخشب المتوازن", "Seal the Wood Spiritual Root awakening",
                            "استيقظ فيك جذر الخشب بدرجة متوسطة من بلورة النبع المهجور!",
                            "A Medium Wood Spiritual Root awakens from the Silent Hills spring!",
                            fx = StoryEffects(awakenRootCategory = "SINGLE", awakenRootElement = "WOOD", jianghuRepDelta = 4)),
                        ch("ra10_water", "ثبّت إيقاظ جذر الماء الصافي", "Seal the Water Spiritual Root awakening",
                            "استيقظ فيك جذر الماء بدرجة متوسطة من بلورة النبع المهجور!",
                            "A Medium Water Spiritual Root awakens from the Silent Hills spring!",
                            fx = StoryEffects(awakenRootCategory = "SINGLE", awakenRootElement = "WATER", jianghuRepDelta = 4))
                    )
                )
            )
        ),

        // 2. MERIDIAN_OPENING (8 nodes) - Stage 1 CLOSED -> Stage 2 OPEN
        buildArc(
            arcId = "MERIDIAN_OPENING",
            backgroundId = null,
            titleAr = "فك انسداد خطوط الطول",
            titleEn = "Opening the Sealed Meridians",
            hintAr = "يُفتح لمن كانت خطوط طوله مغلقة لفتح المرحلة الثانية: خطوط الطول المفتوحة.",
            hintEn = "Available while Meridians are Closed to unlock Stage 2: Open Meridians.",
            specs = listOf(
                NodeSpec(
                    1, "تشخيص الطبيب العجوز", "Diagnosis of the Old Physician",
                    "تشعر بضيق في التنفس العميق كلما دفعت جسدك؛ يشير طبيب السوق إلى أن مساراتك في مرحلة «خطوط الطول المغلقة».",
                    "Deep exertion stalls at your chest; a market physician diagnoses Stage 1: Closed Meridians.",
                    present = listOf("الطبيب تشين"),
                    choices = listOf(
                        ch("mo1_a", "اطلب خطة علاج عشبية وتمارين إطالة", "Ask for an herbal & breath regimen",
                            "كتب لك وصفة تنشيط تدريجية.",
                            "He prescribes gradual meridian-warming herbs and breath stretches.",
                            fx = StoryEffects(silverDelta = -20L, healthDelta = 3, addNoteAr = "العجلة في فتح الخطوط تمزقها.")),
                        ch("mo1_b", "ابدأ بتمرينات الكف والمشي الجبلي وحدك", "Begin mountain endurance walks on your own",
                            "بدأت حرارة خفيفة تسري في أطرافك.",
                            "Warmth stirs through your limbs after long mountain marches.",
                             fx = StoryEffects(healthDelta = 4))
                    )
                ),
                NodeSpec(
                    2, "نقطة العقدة الأولى", "The First Constricted Node",
                    "تتركز السدة الرئيسية عند مفصل الكتف الأيمن؛ تحتاج إما إلى علاج بالإبر أو جهد جسدي منتظم.",
                    "The chief blockage sits near your right shoulder gate, yielding either to needles or steady conditioning.",
                    choices = listOf(
                        ch("mo2_a", "استخدم موهبة يد الأعشاب أو علاج الطبيب", "Apply herbal compress therapy",
                            "لانت العقدة دون ألم حاد.",
                            "The knotted channel softens cleanly.",
                            fx = StoryEffects(silverDelta = -25L, dantianStabilityDelta = 4)),
                        ch("mo2_b", "اضرب كيس الرمل الدافئ بمثابرة", "Condition with heated sand strikes",
                            "تحسنت الدورة الدموية حول الكتف.",
                            "Circulation improves steadily around the shoulder gate.",
                            minHealth = 58, fx = StoryEffects(healthDelta = 2, qiDelta = 3))
                    )
                ),
                NodeSpec(
                    3, "حمام البخار المعدني", "Mineral Steam Bath",
                    "يوصي الطبيب بحمام بخار يحتوي على أملاح جبلية لفتح المسام وتخفيف مقاومة القنوات الضيقة.",
                    "Mineral steam baths ease tissue resistance along narrow pathways.",
                    
                    choices = listOf(
                        ch("mo3_a", "التزم بالتوقيت الدقيق للبخار", "Follow the exact steam timing",
                            "خرجت خفيف الحركة وبلا دوار.",
                            "You step out light-limbed and steady.",
                             fx = StoryEffects(healthDelta = 3, dantianPurityDelta = 3)),
                        ch("mo3_b", "تحمل حرارة إضافية لتسريع الليونة", "Endure extra heat to loosen channels faster",
                            "تحملت التعب ولان النبض كثيراً.",
                            "Exhausting, yet your pulse steadies noticeably.",
                            fx = StoryEffects(healthDelta = -2, qiDelta = 4))
                    )
                ),
                NodeSpec(
                    4, "تحذير القفز فوق المراحل", "Warning Against Skipping Stages",
                    "تاجر أدوية يبيعك «حبوب تفتيح قسرية» تدّعي القفز إلى الخطوط السماوية فوراً.",
                    "A street peddler offers 'instant Celestial Meridian pills' promising to skip every stage.",
                    choices = listOf(
                        ch("mo4_a", "ارفض الحبوب المشبوهة واحمِ مساراتك", "Reject the fake shortcut and protect your channels",
                            "نجوت من تسمم وشيك وحافظت على سلامة القنوات.",
                            "You avoid toxin damage and keep channels clean.",
                            fx = StoryEffects(dantianStabilityDelta = 5, karmaDelta = 2)),
                        ch("mo4_b", "افحص المكونات لكشف الغش للعامة", "Inspect the formula to expose the scam",
                            "كشفتَ احتواءها على فلفل مهيّج يمزق القنوات.",
                            "You expose irritant powders hidden in the counterfeit pills.",
                            minSmarts = 45, fx = StoryEffects(localRepDelta = 5, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(
                    5, "تنفس الجيانغهو الموحد", "Unified Martial Breath",
                    "أثناء التدريب تتعلم وصل شهيق الساعد بنبض الساق، لتسري الحركة والطاقة في خط واحد.",
                    "Through disciplined forms you synchronize limb extension with steady internal breath.",
                    choices = listOf(
                        ch("mo5_a", "تدرب على الوصل البطيء", "Practice slow synchronized breath",
                            "ارتفع إحساسك بتدفق المسار.",
                            "Your awareness of pathway flow sharpens.",
                            fx = StoryEffects(comprehensionDelta = 3, qiDelta = 3)),
                        ch("mo5_b", "كرّر التمرين في ساحة المدرسة", "Repeat the drill in the courtyard",
                            "تصلّبت وقفتك وتحسن نبضك.",
                            "Your stance steadies and pulse widens.",
                             fx = StoryEffects(healthDelta = 3, jianghuRepDelta = 2))
                    )
                ),
                NodeSpec(
                    6, "أزمة الضغط العكسي", "Backflow Crisis",
                    "قبل الانفتاح مباشرة يرتد النبض نحو القلب؛ هذا هو الاختبار الحقيقي بين الانفتاح الآمن أو التشنج.",
                    "Right before opening, pressure rebounds inward; calm control determines whether the gate holds.",
                    choices = listOf(
                        ch("mo6_a", "ثبّت الجسد ووجّه الحرارة نحو الأطراف", "Steady your frame and guide warmth outward",
                            "عبر الضغط العكسي إلى الكفين بسلام.",
                            "The rebound drains harmlessly through your palms.",
                            minHealth = 60, fx = StoryEffects(healthDelta = 2, dantianStabilityDelta = 4)),
                        ch("mo6_b", "اطلب إشراف الطبيب تشين أثناء الجلسة", "Have Physician Chen guide the pulse with needles",
                            "وجّهت الإبرُ المسار بأمان تام.",
                            "Careful acupuncture guides the pulse safely past the knot.",
                            minSilver = 30L, fx = StoryEffects(silverDelta = -30L, dantianStabilityDelta = 6))
                    )
                ),
                NodeSpec(
                    7, "سماع النبض الواضح", "Hearing the Clear Pulse",
                    "لأول مرة تشعر أن مجرى يديك وساقيك يتصل بدورة خفيفة منتظمة، رغم بقاء بعض الهدر الطبيعي للمبتدئ.",
                    "For the first time, limb channels connect into a light circuit—narrow, yet clearly open.",
                    choices = listOf(
                        ch("mo7_a", "دوّن إحساسك لتجنب إجهاد المسار", "Document the flow limits",
                            "عرفت مقدار الهدر وحدود طاقتك الجديدة.",
                            "You understand your early flow limits clearly.",
                            fx = StoryEffects(comprehensionDelta = 3)),
                        ch("mo7_b", "اختبر حركة سيف أو قبضة خفيفة", "Test a light fist or sword arc",
                            "زاد انسياب ضرباتك بنسبة ملموسة.",
                            "Your strikes transition smoothly.",
                            fx = StoryEffects(qiDelta = 3, healthDelta = 2))
                    )
                ),
                NodeSpec(
                    8, "خطوط الطول المفتوحة", "Stage 2: Open Meridians",
                    "انكسرت السدّة الأولى! انتقلت مساراتك إلى المرحلة الثانية «خطوط الطول المفتوحة» — إن كنت تملك جذراً روحياً تستطيع الآن بدء تدوير التشي، وإن كنت بلا جذر فسيخدمك هذا الانفتاح في القتال الجسدي.",
                    "The seal parts cleanly! You attain Stage 2: Open Meridians—enabling steady Qi flow if you hold a Spiritual Root, or sharper martial stamina otherwise.",
                    choices = listOf(
                        ch("mo8_a", "أتمم فتح خطوط الطول (المرحلة ٢)", "Complete opening to Stage 2: Open Meridians",
                            "تحولت خطوط طولك رسمياً إلى «خطوط الطول المفتوحة»!",
                            "Your meridians officially advance to Stage 2: Open Meridians!",
                            fx = StoryEffects(advanceMeridianTo = "OPEN", qiDelta = 5, jianghuRepDelta = 4))
                    )
                )
            )
        ),

        // 3. MERIDIAN_ART (9 nodes) - Enforces HARMONIOUS ("خطوط الطول المتناغمة") at Node 04 per Section 10.4
        buildArc(
            arcId = "MERIDIAN_ART",
            backgroundId = null,
            titleAr = "تناغم القنوات السبع",
            titleEn = "Art of Harmonized Meridians",
            hintAr = "مسار ترقية خطوط الطول نحو «خطوط الطول المتناغمة» واختبار التقنية المتوازنة.",
            hintEn = "Train meridian synchronization toward Harmonious Meridians and balanced circulation.",
            specs = listOf(
                NodeSpec(
                    1, "مخطوطة المسارات المنسية", "Scroll of Forgotten Veins",
                    "تقع عينك في مكتبة نائية على مخطوطة تفرق بوضوح بين مجرد «انفتاح المسارات» وبين «خطوط الطول المتناغمة».",
                    "In a quiet archive you uncover a treatise distinguishing mere Open Meridians from Stage 3 Harmonious flow.",
                    choices = listOf(
                        ch("ma1_a", "انسخ مخطط القنوات السبع بدقة", "Copy the seven-vein diagram carefully",
                            "فهمت أين تتبدد الطاقة في القنوات المفتوحة الضيقة.",
                            "You pinpoint where narrow open channels leak Qi.",
                            fx = StoryEffects(comprehensionDelta = 4)),
                        ch("ma1_b", "اعرض المخطوطة على ناسك المعبد للمقارنة", "Compare notes with the hermit elder",
                            "شرح لك علامة الاستقرار قبل دخول التناغم.",
                            "He explains the stability signs required before harmony.",
                            minSilver = 20L, fx = StoryEffects(silverDelta = -20L, dantianStabilityDelta = 4))
                    )
                ),
                NodeSpec(
                    2, "ضبط النبض المتقاطع", "Cross-Channel Calibration",
                    "بين اليدين والدانتيان يظهر تأخير طفيف يجعل التقنيات المزدوجة ترتجف.",
                    "A slight lag between palms and core makes complex techniques tremble.",
                    choices = listOf(
                        ch("ma2_a", "مرّر التنفس ببطء عبر ثلاث دورات", "Run three slow calibration cycles",
                            "انخفض الهدر واستقر النبض.",
                            "Energy waste drops as your pulse evens out.",
                             fx = StoryEffects(dantianStabilityDelta = 5, qiDelta = 4)),
                        ch("ma2_b", "عزز ثباتك الجسدي في الوقفة الثابتة", "Anchor stability with deep iron-stance training",
                            "أصبحت الأكتاف والمرفقان أشد اتساقاً.",
                            "Shoulders and wrists align cleanly.",
                            fx = StoryEffects(healthDelta = 4))
                    )
                ),
                NodeSpec(
                    3, "تدريب الجسر المائي", "Water-Bridge Exercise",
                    "تمشي على ألواح رفيعة فوق ماء بارد حاملاً قدحاً مملوءاً حتى حافته دون سكب قطرة واحدة.",
                    "Walk thin planks over cold water carrying a brimful cup without spilling a drop.",
                    
                    choices = listOf(
                        ch("ma3_a", "أتمم العبور بالتركيز الكامل", "Complete the crossing in unbroken stillness",
                            "لم تسقط قطرة واحدة من القدح.",
                            "Not a single drop spills along the plank.",
                             fx = StoryEffects(comprehensionDelta = 4, dantianPurityDelta = 4)),
                        ch("ma3_b", "أبطئ الخطى وأعد المحاولة حين تهتز اليد", "Reset patiently whenever your hand trembles",
                            "استغرق الأمر وقتاً أطول لكنه رسّخ الصبر.",
                            "Slower, yet it deepens calm consistency.",
                            fx = StoryEffects(dantianStabilityDelta = 5))
                    )
                ),
                NodeSpec(
                    4, "اختبار النقش المتوازن (شرط خطوط الطول المتناغمة)", "Balanced Rune Trial (Harmonious Check)",
                    "تصل إلى بوابة التجربة الرابعة حيث تتطلب التقنية المزدوجة عبور تيارين متعاكسين معاً دون احتكاك؛ وهذا اختبار حقيقي لمرحلة «خطوط الطول المتناغمة».",
                    "At the fourth hall, a dual-current technique demands two opposing flows cross without friction—a direct test of Stage 3 Harmonious Meridians.",
                    choices = listOf(
                        ch("ma4_harm", "أطلق الدورتين معاً عبر «خطوط الطول المتناغمة»", "Channel both currents through Harmonious Meridians",
                            "اندمج التياران بانسياب تام وأتقنت المبدأ المتوازن!",
                            "Both currents weave smoothly into balanced harmony!",
                            reqMeridianStage = "HARMONIOUS",
                            fx = StoryEffects(comprehensionDelta = 6, jianghuRepDelta = 5, addFlags = listOf("MA_MASTERED_DUAL"))),
                        ch("ma4_alt", "وجّه تياراً واحداً بالتناوب لتفادي الاحتكاك (مسار الخطوط المفتوحة)", "Alternate single currents safely (Open Meridian workaround)",
                            "فهمت سبب تعثّر التزامن في المرحلة الثانية وعملت على تقليل الهدر تدريجياً.",
                            "You feel where Stage 2 narrows and work patiently to synchronize both channels.",
                            fx = StoryEffects(dantianStabilityDelta = 3, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(
                    5, "تنقية الترسّبات الدقيقة", "Clearing Subtle Sediment",
                    "تنكشف بقع ضيقة في المسارات الجانبية تبطئ الاستجابة السريعة.",
                    "Small pockets of stagnation slow your lateral channel reflexes.",
                    choices = listOf(
                        ch("ma5_a", "نظّفها بالصقل الهادئ", "Cleanse them via steady circulation",
                            "زالت العقد الجانبية وارتفع الصفاء.",
                            "Side knots clear and purity climbs.",
                            fx = StoryEffects(dantianPurityDelta = 5, dantianImpuritiesDelta = -4)),
                        ch("ma5_b", "عزّز التدفق بعشبة دافئة", "Support circulation with warm herbal tea",
                            "ذابت الرواسب دون إرهاق.",
                            "Sediment dissolves without straining your chest.",
                            minSilver = 35L, fx = StoryEffects(silverDelta = -35L, healthDelta = 3))
                    )
                ),
                NodeSpec(
                    6, "مناظرة القاعات الثلاث", "Debate of the Three Halls",
                    "يتجادل تلاميذ القاعة حول ما إذا كان التناغم يُقاس بسرعة الضخ أم بانعدام الفاقد.",
                    "Disciples argue whether meridian harmony means forceful pressure or minimal waste.",
                    choices = listOf(
                        ch("ma6_a", "أثبت عملياً أن تقليل الهدر يضاعف المدى", "Demonstrate how minimal waste extends endurance",
                            "أذهلت الحضور بدقة التحكم دون هدر.",
                            "Your steady low-waste display silences louder boasts.",
                            minComprehension = 24, fx = StoryEffects(jianghuRepDelta = 6, comprehensionDelta = 3)),
                        ch("ma6_b", "استمع لخبرات الشيوخ بهدوء", "Listen quietly to the elders' exchange",
                            "سجّلت ثلاث ملاحظات نافعة حول مسارات الساعد.",
                            "You record three practical notes on wrist circulation.",
                            fx = StoryEffects(comprehensionDelta = 4))
                    )
                ),
                NodeSpec(
                    7, "اتحاد الجذر والدانتيان والأطراف", "Union of Root, Dantian & Limbs",
                    "تشعر أن النبض لم يعد يتوقف عند المفاصل؛ صار الدوران متصلاً في دائرة ناعمة.",
                    "Energy no longer stalls at joints; your circulation links from core to fingertips in one cadence.",
                    choices = listOf(
                        ch("ma7_a", "ثبّت التزامن في وضع الجلوس", "Lock the rhythm in quiet meditation",
                            "اكتمل اتزان المسارات.",
                            "Meridian rhythm locks steadily in place.",
                            fx = StoryEffects(dantianStabilityDelta = 6, qiDelta = 5)),
                        ch("ma7_b", "اختبر التزامن في حركة سريعة", "Verify synchronization through swift movement",
                            "بقي الدوران متزناً حتى أثناء الحركة.",
                            "Circulation stays unbroken even at speed.",
                             fx = StoryEffects(healthDelta = 4, jianghuRepDelta = 3))
                    )
                ),
                NodeSpec(
                    8, "ترقية إلى خطوط الطول المتناغمة", "Attaining Harmonious Meridians",
                    "تحققت شروط الانسياب المتوازن: باتت مساراتك جاهزة لتجاوز مرحلة التفتح البدائي.",
                    "Balanced alignment is complete: your network is ready to step into Stage 3 Harmonious Meridians.",
                    choices = listOf(
                        ch("ma8_a", "ادخل مرحلة «خطوط الطول المتناغمة»", "Ascend to Stage 3: Harmonious Meridians",
                            "انتظمت قنواتك رسمياً في «خطوط الطول المتناغمة»!",
                            "Your network officially ascends to Stage 3: Harmonious Meridians!",
                            minHealth = 68,
                            fx = StoryEffects(advanceMeridianTo = "HARMONIOUS", comprehensionDelta = 5, dantianStabilityDelta = 8)),
                        ch("ma8_b", "أجّل الدفع وأكمل الصقل الجسدي أولاً", "Delay the final push until your body is firmer",
                            "اكتسبت خبرة قيّمة وحفظت استقرار مساراتك.",
                            "You preserve full stability while banking your insight.",
                            fx = StoryEffects(healthDelta = 5, dantianStabilityDelta = 5))
                    )
                ),
                NodeSpec(
                    9, "ظل الخطوط السماوية البعيد", "Distant Horizon of Celestial Meridians",
                    "عند النظر نحو المستقبل تدرك أن بلوغ المرحلة الرابعة (الخطوط السماوية) سيوقظ في الجسد بنية جسدية مميزة لمرة واحدة.",
                    "Looking ahead, you realize Stage 4 (Celestial Meridians) will awaken a rare Special Physique once—without ever handing out free power beforehand.",
                    choices = listOf(
                        ch("ma9_a", "ثبّت عهد الاستعداد للمرحلة الرابعة", "Commit to steady preparation for Stage 4",
                            "أغلق المسار بوعي كامل بخطواتك القادمة.",
                            "You close this chapter grounded and prepared for the long road ahead.",
                            fx = StoryEffects(jianghuRepDelta = 5, addNoteAr = "اكتمال مسار خطوط الطول المتناغمة."))
                    )
                )
            )
        ),

        // 4. SOCIAL_LEGACY (8 nodes) - Per Section 10.4 Example و (relationships/reputation, NO fake جاذبية stat)
        buildArc(
            arcId = "SOCIAL_LEGACY",
            backgroundId = null,
            titleAr = "شرف السجلات والعهود",
            titleEn = "Honor of Ledgers & Vows",
            hintAr = "مسار اجتماعي يختبر السمعة والعلاقات الصادقة في جيانغهو دون مقاييس مصطنعة.",
            hintEn = "A social trial testing genuine reputation, alliances, and integrity.",
            specs = listOf(
                NodeSpec(
                    1, "دعوة مجلس التجار والحكماء", "Invitation to the Elder Council",
                    "تصل دعوة مختومة لحضور اجتماع فض النزاع حول إمدادات الميناء بين عائلتين عريقتين.",
                    "A sealed summons asks you to witness a supply dispute between two old houses.",
                    choices = listOf(
                        ch("sl1_a", "احضر كمراقب محايد", "Attend as a neutral witness",
                            "دخلت القاعة باحترام الطرفين.",
                            "Both houses acknowledge your impartial presence.",
                             fx = StoryEffects(localRepDelta = 4)),
                        ch("sl1_b", "تحرَّ عن سجلات القافلة قبل الاجتماع", "Verify caravan ledgers beforehand",
                            "كشفتَ ثغرة حسابية صغيرة في الفواتير.",
                            "You uncover a small discrepancy hidden in the invoices.",
                            minSmarts = 42, fx = StoryEffects(comprehensionDelta = 3, addFlags = listOf("SL_LEDGER_CHECKED")))
                    )
                ),
                NodeSpec(
                    2, "شهادة العجوز تشاو", "Testimony of Elder Zhao",
                    "يزعم وكيل قاسٍ أن العمال لم يسلّموا الحبوب في موعدها، بينما العمال يحلفون أن الأختام زُوّرت.",
                    "A harsh steward blames the porters for late grain, while the laborers swear the seals were altered.",
                    present = listOf("العم تشاو"),
                    choices = listOf(
                        ch("sl2_a", "استمع للعمال على انفراد", "Listen to the porters privately",
                            "حصلت على أسماء شهود حقيقية.",
                            "You gather truthful witness accounts.",
                            fx = StoryEffects(karmaDelta = 3, localRepDelta = 3)),
                        ch("sl2_b", "اطلب مقارنة أختام الشمع الأصلية", "Compare original wax seals",
                            "ظهر فرق واضح في نقشة الشمع.",
                            "A clear mismatch appears in the wax seal stamps.",
                            fx = StoryEffects(merchantRepDelta = 4))
                    )
                ),
                NodeSpec(
                    3, "حكم الثقة (اختبار السمعة والعلاقة)", "Judgment of Trust (Reputation & Bond Check)",
                    "لتصديق رواية الإنقاذ أمام المجلس، تحتاج إما سمعة ثابتة أو شهادة حليف مقرّب يثق بك؛ وإلا فبوسعك تقديم دليل مادي مكتوب.",
                    "To sway the council, you need steady Reputation, a trusted ally's word, or hard written proof.",
                    choices = listOf(
                        ch("sl3_rep", "استند إلى سمعتك المعروفة في المقاطعة", "Stand on your proven Reputation",
                            "أنصت الشيوخ لكلمتك لثبات سيرتك.",
                            "The elders respect your proven standing across the region.",
                            minReputation = 20, fx = StoryEffects(jianghuRepDelta = 5, localRepDelta = 5)),
                        ch("sl3_bond", "استشهد بشهادة قريب أو صديق مقرّب", "Bring a trusted friend or family witness",
                            "عزّز الحضور الموثوق صدق موقفك أمام الجميع.",
                            "A devoted companion's testimony reinforces your claim.",
                            minRelationMeter = 40, fx = StoryEffects(localRepDelta = 5, merchantRepDelta = 4)),
                        ch("sl3_proof", "اعرض الحسابات والختم المكسور كبرهان مادي", "Present ledger proof and the broken seal directly",
                            "حسمت الأدلة المادية الموقف دون حاجة لمحاباة.",
                            "Concrete ledger evidence settles the claim fairly.",
                            fx = StoryEffects(silverDelta = -15L, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(
                    4, "رد فعل الوكيل الفاسد", "Backlash of the Corrupt Steward",
                    "يحاول الوكيل رشوتك سرّاً أو تهديد سمعتك في المقاهي لإغلاق الملف.",
                    "The steward offers hush silver—or threatens tavern rumors to tarnish your name.",
                    choices = listOf(
                        ch("sl4_a", "ارفض الرشوة علناً", "Reject the bribe publicly",
                            "ارتفعت مكانتك بين التجار الشرفاء.",
                            "Honest merchants praise your integrity.",
                            fx = StoryEffects(karmaDelta = 5, righteousRepDelta = 5)),
                        ch("sl4_b", "اضبط هدوءك وسجّل محاولته", "Stay calm and document his bribery attempt",
                            "صار لديك حجة إضافية تمنع تشويهك.",
                            "Written witness notes shield your name from gossip.",
                            minSmarts = 45, fx = StoryEffects(hiddenRepDelta = 4, jianghuRepDelta = 3))
                    )
                ),
                NodeSpec(
                    5, "تعويض المتضررين", "Restoring the Workers",
                    "المجلس مستعد لصرف الأجور المحتجزة، ويسألك عن آلية التوزيع العادلة.",
                    "The council agrees to release withheld wages and asks how to distribute them fairly.",
                    choices = listOf(
                        ch("sl5_a", "وزّعها مباشرة على العائلات أمام الشهود", "Distribute wages directly before witnesses",
                            "عاد الأمل للبيوت البسيطة.",
                            "Working households receive every coin owed.",
                            fx = StoryEffects(localRepDelta = 6, karmaDelta = 4)),
                        ch("sl5_b", "خصص جزءاً لصندوق طوارئ القافلة", "Reserve a share for caravan emergency relief",
                            "ضمنتَ استمرار العمل للشتاء القادم.",
                            "You safeguard work stability for the coming winter.",
                            fx = StoryEffects(merchantRepDelta = 5))
                    )
                ),
                NodeSpec(
                    6, "الوليمة الهادئة", "Quiet Banquet of Gratitude",
                    "تدعوك الأسرتان لعشاء شكر متواضع قد يفتح أبواب توصية لاحقة.",
                    "Both houses invite you to a modest dinner offering future letters of introduction.",
                    
                    choices = listOf(
                        ch("sl6_a", "لبِّ الدعوة وتعرف على الشيوخ", "Attend and build honest ties",
                            "كسبتَ احتراماً حقيقياً لا يقوم على المجاملة الزائفة.",
                            "You gain genuine respect built on fairness.",
                             fx = StoryEffects(charismaDelta = 3, localRepDelta = 4)),
                        ch("sl6_b", "اعتذر بلطف واطلب مساعدة عائلات القرية بدلاً عنك", "Politely decline and redirect aid to needy families",
                            "ترك تواضعك أثراً عميقاً في الذاكرة.",
                            "Your humility leaves a lasting impression.",
                            fx = StoryEffects(karmaDelta = 5, righteousRepDelta = 4))
                    )
                ),
                NodeSpec(
                    7, "إرث الكلمة الصادقة", "Legacy of an Honest Word",
                    "يتناقل رواة الساحة كيف أن الإنصاف والبرهان يغلبان الصخب، وأن السمعة تُبنى بالأفعال.",
                    "Storytellers recount how fairness and proof outlast loud boasts.",
                    choices = listOf(
                        ch("sl7_a", "احفظ هذا المبدأ في سجل حياتك", "Preserve this principle in your chronicle",
                            "ازداد وزن اسمك في الإقليم.",
                            "Your name carries steady credibility.",
                            fx = StoryEffects(jianghuRepDelta = 5, worldMemoryTag = "حكم بالعدل في نزاع حبوب الميناء"))
                    )
                ),
                NodeSpec(
                    8, "ختام العهد الاجتماعي", "Seal of Civic Honor",
                    "تستلم شهادة تقدير مختومة من مجلس التجار والحكماء تفتح لك مسامع محترمة مستقبلاً.",
                    "You receive a stamped commendation from the Elder Council.",
                    choices = listOf(
                        ch("sl8_a", "اقبل وسام الثقة بشرف", "Accept the civic seal with honor",
                            "نلتَ لقباً موثوقاً يعكس مواقفك الحقيقية.",
                            "You earn a civic honor reflecting real deeds.",
                            fx = StoryEffects(
                                addTitleId = "title_honest_arbiter",
                                addTitleAr = "حكَم السجلات النزيه",
                                addTitleEn = "Honest Arbiter",
                                silverDelta = 60L,
                                jianghuRepDelta = 6
                            ))
                    )
                )
            )
        )
    )
}
