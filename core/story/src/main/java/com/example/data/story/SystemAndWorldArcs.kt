package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val systemAndWorldArcs: List<StoryArcDefinition> by lazy {
    listOf(
        // WORLD_OPPORTUNITY (8 nodes)
        buildArc(
            arcId = "WORLD_OPPORTUNITY",
            backgroundId = null,
            titleAr = "الفرص التي تتقدم مع الزمن",
            titleEn = "Timed World Opportunities",
            hintAr = "تُفتح في مرحلة جيانغهو عند ظهور إشاعة كهف أو قافلة محدودة الوقت.",
            hintEn = "Unlocks in Jianghu when time-limited rumors or cave openings appear.",
            specs = listOf(
                NodeSpec(1, "صدى الإشاعة", "First Rumor",
                    "تتناقل النُزل أخبار انهيار صخري كشف فتحة قديمة في سفوح غابة التشي.",
                    "Inns buzz with talk of a landslide exposing an old cleft near Chi Forest.",
                    choices = listOf(
                        ch("wo1_a", "الاستماع لتفاصيل الموقع بهدوء", "Listen closely for location details",
                            "تحفظ اتجاه الانهيار الصخري.", "You note the cleft's direction.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(2, "تحرك المنافسين", "Rivals Stir",
                    "تلاحظ أن عدة مقاتلين جهزوا خيولهم مبكراً؛ العالم لا ينتظر ترددك.",
                    "Several rivals are already saddling up—the world will not wait for hesitation.",
                    choices = listOf(
                        ch("wo2_a", "تقييم جاهزيتك قبل الانطلاق", "Assess your readiness and gear",
                            "ترتب أولويات اليوم القادم.", "Sets priorities for tomorrow.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(3, "مدخل الكهف المؤقت", "The Three-Day Cavern",
                    "تصل أخبار مدخل الكهف المحدود بثلاثة أيام؛ المنافسون في الطريق بالفعل.",
                    "The newly exposed cave entrance will stay accessible for only three days as rivals close in.",
                    canBeMissed = true, expiresAfterDays = 3,
                    choices = listOf(
                        ch("wo3_a", "استكشاف الكهف فوراً ومواجهة المتربصين", "Explore the cave immediately and confront trespassers",
                            "تدخل قبل المنافسين وتحصل على موروث مبكر!", "You beat rivals inside and claim an early relic!",
                            fx = StoryEffects(spiritStonesDelta = 2, comprehensionDelta = 5, zoneProgressId = "CHI_FOREST", zoneProgressDelta = 15, triggerCombatEncounterId = "enc_cave_tracker")),
                        ch("wo3_b", "شراء معلومات من المسافرين مقابل الفضة", "Buy scout intel from travelers with silver",
                            "تكسب خريطة دقيقة مع نقص الفضة.", "Gains accurate trail info for coin.",
                            minSilver = 15, fx = StoryEffects(silverDelta = -15, smartsDelta = 4)),
                        ch("wo3_c", "تجاهل الأمر وحفظ يومك", "Ignore the rumor for now",
                            "تسجل لاحقاً كفرصة فائتة إذا سبقك خصم.", "May pass to rivals if unclaimed.",
                            fx = StoryEffects(addFlags = listOf("WO_SKIPPED_CAVE")))
                    )
                ),
                NodeSpec(4, "الشيخ المصاب", "Wounded Wandering Elder",
                    "تلمح شيخاً مصاباً يستريح قرب جدول ماء بينما يتعقبه خصوم يبعدون يومين.",
                    "A wounded wandering elder rests by a creek with pursuers two days behind.",
                    canBeMissed = true, expiresAfterDays = 2,
                    choices = listOf(
                        ch("wo4_a", "مساعدة الشيخ بعلاج سريع وحذر", "Tend the elder cautiously",
                            "يترك لك ملاحظة عن الجزء المفقود من مخطوط قديم.", "He rewards you with a clue on a fragmented manual.",
                            fx = StoryEffects(karmaDelta = 6, comprehensionDelta = 4, addAllyName = "الشيخ العابر"))
                    )
                ),
                NodeSpec(5, "التاجر المغادر", "Departing Rare Trader",
                    "تاجر أعشاب من جبال اللهب يبيع بضاعته قبل المغادرة عند الغسق.",
                    "A traveler from Flame Mountains sells rare purity herbs before departing at dusk.",
                    canBeMissed = true, expiresAfterDays = 1,
                    choices = listOf(
                        ch("wo5_a", "شراء عشبة تنقية لرفع صفاء الدانتيان", "Buy a cleansing herb to purify Dantian",
                            "تنخفض شوائبك بقدر واضح.", "Reduces Dantian impurities visibly.",
                            minSilver = 35, fx = StoryEffects(silverDelta = -35, dantianPurityDelta = 6, dantianImpuritiesDelta = -6))
                    )
                ),
                NodeSpec(6, "صدى الفرص الفائتة", "Echo of Missed Chances",
                    "تصل أخبار عمّا استولى عليه المنافسون من الفرص التي لم يدركها اللاعب.",
                    "Word circulates of treasures and leads claimed by autonomous rivals while you were elsewhere.",
                    choices = listOf(
                        ch("wo6_a", "مراقبة صعود المنافسين وتعديل خطتك", "Track rival gains and adapt your plan",
                            "تتعلم من حركة العالم دون يأس.", "You adapt to a living world without giving up.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(7, "تأثير السوق", "Shifting Market Rumors",
                    "الفرص السابقة تغيّر أسعار السوق وولاء الحراس في المنطقة.",
                    "Recent rival clashes shift regional prices and watch attitudes.",
                    choices = listOf(
                        ch("wo7_a", "الاستفادة من تغير الأسعار في الصفقات", "Leverage shifting trade demand",
                            "تجني ربحاً من يقظتك.", "Turns market shifts to modest gain.",
                            fx = StoryEffects(silverDelta = 30, merchantRepDelta = 3))
                    )
                ),
                NodeSpec(8, "نهاية الموجة الأولى", "First Cycle Complete",
                    "تستقر موجة الفرص الحالية وتبدأ موجات جديدة من العالم الحي تلقائياً.",
                    "This opportunity cycle settles as the living world continues generating fresh currents.",
                    choices = listOf(
                        ch("wo8_a", "متابعة مسيرتك في جيانغهو وعالم المزارعين", "Press onward in Jianghu and beyond",
                            "تبقى متأهباً للفرص القادمة.", "Stay sharp for future world opportunities.",
                            fx = StoryEffects(jianghuRepDelta = 4, worldMemoryTag = "مواكبة الفرص الزمنية في جيانغهو"))
                    )
                )
            )
        ),

        // DANTIAN (8 nodes)
        buildArc(
            arcId = "DANTIAN",
            backgroundId = null,
            titleAr = "يقظة الدانتيان وتوازنه",
            titleEn = "Dantian Awakening & Balance",
            hintAr = "يُفتح عند بدء استشعار الطاقة الروحية في غابة التشي.",
            hintEn = "Unlocks when sensing spiritual energy in Chi Forest.",
            specs = listOf(
                NodeSpec(1, "أول خيط للطاقة", "First Thread of Qi",
                    "أثناء التأمل في هواء غابة التشي النقي، تشعر بخيوط طاقة دقيقة تتجه من الأطراف نحو أسفل البطن.",
                    "Meditating in Chi Forest, you sense fine energy threads drifting from limbs toward your lower belly.",
                    choices = listOf(
                        ch("dt1_a", "مراقبة الخيوط دون إجبارها", "Guide the threads gently without forcing them",
                            "يبدأ الدانتيان بالانفتاح التدريجي.", "Your Dantian begins opening gradually.",
                            fx = StoryEffects(dantianPurityDelta = 4, cultivationProgressDelta = 8))
                    )
                ),
                NodeSpec(2, "ظهور الجذر", "Root Fibers Emerge",
                    "داخل الدانتيان تظهر ألياف تشبه الجذور الملتوية تمتد من الحواف نحو المركز.",
                    "Within your Dantian, root-like fibers weave inward from the perimeter toward the core.",
                    choices = listOf(
                        ch("dt2_a", "تغذية الجذور بتنفس هادئ ومنتظم", "Nourish the root fibers with steady breath",
                            "يتقدم نمو الألياف في تمثيل الدانتيان.", "Root growth advances clearly in your Dantian.",
                            fx = StoryEffects(dantianStabilityDelta = 4, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(3, "كشف الشوائب", "Recognizing Impurities",
                    "تدرك أن طعام البشر وإجهاد المعارك تركا شوائب ثقيلة تعكر تدفق التشي.",
                    "You perceive mortal impurities clouding Qi channels around your nascent core.",
                    choices = listOf(
                        ch("dt3_a", "طرد الشوائب بتمارين تنفس وتنقية", "Purge impurities with slow cleansing drills",
                            "يرتفع النقاء وتنخفض الشوائب.", "Purity rises while impurities recede.",
                            fx = StoryEffects(dantianPurityDelta = 6, dantianImpuritiesDelta = -8))
                    )
                ),
                NodeSpec(4, "خطوط متعارضة", "Disharmony Warning",
                    "عند اختبار تمرين متعارض مع جذرك، تظهر خيوط داكنة في طرف الدانتيان ويهتز استقراره.",
                    "Testing an incompatible form draws dark jagged threads along your Dantian's rim, shaking stability.",
                    choices = listOf(
                        ch("dt4_a", "إيقاف التدريب الخاطئ وتنقية الدانتيان فوراً", "Halt the conflicting form and purify immediately",
                            "تمنع تفاقم الشرخ وتحفظ استقرارك.", "Stops cracks from worsening and restores stability.",
                            fx = StoryEffects(dantianStabilityDelta = 8, smartsDelta = 3)),
                        ch("dt4_b", "مواصلة الضغط رغم الخطر لكسب تقدم سريع", "Push through despite instability for raw speed",
                            "يرتفع التقدم مع ألم وتذبذب في الدانتيان.", "Progress rises alongside painful instability.",
                            fx = StoryEffects(cultivationProgressDelta = 10, dantianStabilityDelta = -10, healthDelta = -5))
                    )
                ),
                NodeSpec(5, "نار وماء وتوازن", "Elemental Resonance",
                    "تفهم أن لكل جذر طبيعته: من التوهج الناري إلى تيارات الماء والازدواج الحساس.",
                    "You grasp elemental temperament: fierce fire currents, flowing water spirals, or delicate dual balance.",
                    choices = listOf(
                        ch("dt5_a", "تكييف التدريب ليناسب طبيعة جذرك", "Align drills with your true root temperament",
                            "تزداد كفاءة الصقل مستقبلاً.", "Improves future cultivation harmony.",
                            fx = StoryEffects(comprehensionDelta = 5, dantianPurityDelta = 4))
                    )
                ),
                NodeSpec(6, "اختبار السعة", "Expanding Capacity",
                    "توسع سعة الدانتيان عبر خطوات وادي الأشباح وجبال اللهب دون استعجال الاختراق.",
                    "You temper capacity calmly across Ghost Valley and Flame Mountains without rushing breakthroughs.",
                    choices = listOf(
                        ch("dt6_a", "ضغط التشي ببطء لتوسيع السعة", "Compress Qi patiently to widen capacity",
                            "يتضاعف ثبات الوعاء الداخلي.", "Inner vessel steadies solidly.",
                            fx = StoryEffects(qiDelta = 6, dantianStabilityDelta = 5))
                    )
                ),
                NodeSpec(7, "تصفية التلوث", "Cleansing Shadow Traces",
                    "إذا لامست تقنية شيطانية أو قارورة غامضة، تحتاج لتنقية متأنية لكي لا يتآكل المركز.",
                    "If dark traces touched your core, steady cleansing keeps contamination from corroding your foundation.",
                    choices = listOf(
                        ch("dt7_a", "تنقية البقع الداكنة قبل مرحلة تكثيف التشي", "Clear dark blemishes before Qi Condensation",
                            "يرتفع النقاء بدرجة ملحوظة.", "Purity climbs markedly ahead of breakthrough.",
                            fx = StoryEffects(dantianPurityDelta = 8, dantianImpuritiesDelta = -8))
                    )
                ),
                NodeSpec(8, "عتبة تكثيف التشي", "Threshold of Qi Condensation",
                    "تكتمل الجذور نحو المركز وتستوفي المناطق الثلاث الأولى؛ أصبح جسدك مؤهلاً لدخول عالم المزارعين.",
                    "Root fibers meet the center as the first three zones clear—you stand ready for Qi Condensation and the Cultivator World.",
                    choices = listOf(
                        ch("dt8_a", "تهيئة الدانتيان لفتح تكثيف التشي", "Ready the Dantian for Qi Condensation",
                            "تكتسب استقراراً يؤهلك لعالم المزارعين.", "Steadies you for entering the Cultivator World.",
                            fx = StoryEffects(comprehensionDelta = 5, dantianStabilityDelta = 5, worldMemoryTag = "تنقية الدانتيان واكتمال نمو الجذر نحو المركز"))
                    )
                )
            )
        ),

        // SOUL_REALM (6 nodes)
        buildArc(
            arcId = "SOUL_REALM",
            backgroundId = null,
            titleAr = "طريق زراعة الروح",
            titleEn = "Path of Soul Cultivation",
            hintAr = "تُفتح بعد اكتشاف الروح لأول مرة في أحداث الروح أو الأختام.",
            hintEn = "Unlocks upon first discovering Soul Cultivation through seals or relics.",
            specs = listOf(
                NodeSpec(1, "شعور يتجاوز الجسد", "Awareness Beyond Flesh",
                    "لأول مرة تشعر أن وعيك ليس سجين الجسد وحده، بل طاقة صافية قابلة للتقوية والحماية.",
                    "For the first time you sense consciousness is not mere flesh, but a subtle soul that can be tempered.",
                    choices = listOf(
                        ch("sr1_a", "تثبيت الملاحظة الأولى بهدوء", "Anchor this first soul awareness calmly",
                            "تُفتح شاشة زراعة الروح ومرتبة «إيقاظ الروح».", "Unlocks Soul Cultivation at Rank 1: Soul Awakening.",
                            fx = StoryEffects(unlockSoulCultivation = true, soulProgressDelta = 20, soulEnergyDelta = 10))
                    )
                ),
                NodeSpec(2, "اختبار الوهم", "Illusion Pressure",
                    "يواجهك ضغط خفيف في وادٍ ضبابي يربك الحواس العادية، وتختبر به تماسك روحك.",
                    "Misty spiritual pressure tries blurring your senses in a ravine, testing soul cohesion.",
                    choices = listOf(
                        ch("sr2_a", "التركيز على مركز الوعي وكسر الوهم", "Center your consciousness and pierce the mist",
                            "تتعلم تمييز الخوف العادي عن الضغط الروحي.", "Learns to tell ordinary fear from soul pressure.",
                            fx = StoryEffects(soulProgressDelta = 25, soulEnergyDelta = 8))
                    )
                ),
                NodeSpec(3, "هجوم العقل", "Mental Disruption",
                    "يستخدم خصم رنين جرس روحي لإرباك الخصوم؛ تثبت وعيك رغم الدوار.",
                    "A foe rings a spirit bell to rattle minds; you brace your consciousness against vertigo.",
                    choices = listOf(
                        ch("sr3_a", "تحمّل الصدمة وحماية وعيك", "Endure the resonance and guard your focus",
                            "تقترب من «تثبيت الروح».", "Advances toward Soul Stabilization.",
                            fx = StoryEffects(soulProgressDelta = 25, healthDelta = -3))
                    )
                ),
                NodeSpec(4, "حصن الروح", "Soul Bastion (No Reincarnation Yet)",
                    "تشعر أن روحك أصبحت ثابتة أمام الضغط الضعيف، فتبلغ مرتبة «حصن الروح» الرابعة. تذكر: التناسخ لا يُفتح قبل المرتبة الخامسة!",
                    "Your soul stabilizes against weak soul attacks as you train toward Rank 4: Soul Bastion. Note: Reincarnation unlocks only from Rank 5 onward!",
                    choices = listOf(
                        ch("sr4_a", "إتمام تحصين الدفاع الروحي الأولي", "Complete foundational Soul Bastion defense",
                            "ترتفع مقاومة الهجمات الروحية دون فتح التناسخ بعد.", "Raises soul attack defense; reincarnation stays locked until Rank 5.",
                            fx = StoryEffects(soulProgressDelta = 35, comprehensionDelta = 4))
                    )
                ),
                NodeSpec(5, "صدى التناسخ", "Echo of Reincarnation",
                    "عند بلوغ المرتبة الخامسة فما فوق، تدرك أن الروح المتماسكة قد تحتفظ باحتمال عودة بعد الموت، وإن لم يكن مضموناً.",
                    "Approaching Rank 5+, you realize a cohesive soul gains a real—yet unguaranteed—chance of rebirth.",
                    choices = listOf(
                        ch("sr5_a", "تدوين شروط التناسخ وحدوده الصارمة", "Record the strict odds and limits of reincarnation",
                            "تستوعب الفرق بين البقاء الدفاعي وطريق العودة.", "Grasps the divide between defense and true rebirth.",
                            fx = StoryEffects(soulProgressDelta = 35, smartsDelta = 3))
                    )
                ),
                NodeSpec(6, "المقارنة والسيادة", "Dead Vessels & Sovereign Check",
                    "تصل أصداء مراتب الروح العليا: الأجساد الميتة في المراتب 8–11، ومحك التلبّس في المرتبة 12 وفق قوة دخول الدورة.",
                    "You study the upper soul mysteries: deceased vessels (Ranks 8-11) and Rank 12 possession constrained by entry power.",
                    choices = listOf(
                        ch("sr6_a", "حفظ قانون سيادة الروح في أرشيفك", "Archive the law of Soul Sovereignty",
                            "تكتمل خريطة مراتب الروح الاثنتي عشرة.", "Completes your theoretical map of all 12 Soul Ranks.",
                            fx = StoryEffects(comprehensionDelta = 6, worldMemoryTag = "إدراك مراتب الروح الاثنتي عشرة وقواعد التناسخ"))
                    )
                )
            )
        ),

        // SOUL_SPLIT (8 nodes)
        buildArc(
            arcId = "SOUL_SPLIT",
            backgroundId = null,
            titleAr = "فنون تقسيم الروح وتجسيدها",
            titleEn = "Soul Splitting & Manifestation",
            hintAr = "تُفتح بعد وصول زراعة الروح للمرتبة الرابعة وتعلّم تقنية روحية.",
            hintEn = "Unlocks at Soul Rank 4+ with an appropriate soul technique.",
            specs = listOf(
                NodeSpec(1, "أول شظية وعي", "First Shard of Awareness",
                    "بصعوبة وتركيز، تفصل شظية وعي محدودة للغاية؛ لا تقاتل ولا تفتح الأبواب، بل تستطلع فقط.",
                    "With tight focus you split a minor Awareness Shard—unable to fight or lift objects, meant strictly to sense.",
                    choices = listOf(
                        ch("sp1_a", "إرسال الشظية إلى الغرفة المجاورة للفحص", "Send an Awareness Shard to scout the next room",
                            "ترى عدد الأشخاص دون تعريض نفسك.", "Spots occupants safely without physical risk.",
                            fx = StoryEffects(soulEnergyDelta = -4, smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "ثمن التدمير", "Cost of a Lost Shard",
                    "يمسح ختم حارس شظية ضعيفة فتستشعر وخزة إرهاق حادة في رأسك: الفقد ليس مجانياً.",
                    "A ward snuffs a weak shard, sending a sharp headache through your skull—loss carries real cost.",
                    choices = listOf(
                        ch("sp2_a", "الراحة لاستعادة توازن الروح", "Rest to steady your shaken soul integrity",
                            "تدرك خطورة إهمال الشظايا.", "Learns never to scatter shards carelessly.",
                            fx = StoryEffects(healthDelta = -2, soulEnergyDelta = 5))
                    )
                ),
                NodeSpec(3, "حد الشظايا", "Strict Fragment Cap",
                    "تحذرك المخطوطة: تقسيم الروح مقيد بحد أقصى صارم، ولا يسمح بنسخ لا نهائية ولا قوى مساوية للأصل.",
                    "The scripture warns: splits face a strict hard cap—never infinite clones or equal-strength bodies.",
                    choices = listOf(
                        ch("sp3_a", "الالتزام الصارم بحد الشظايا الآمن", "Respect the strict fragment cap",
                            "تحمي سلامتك الروحية من التمزق.", "Protects your core soul from shattering.",
                            fx = StoryEffects(comprehensionDelta = 4))
                    )
                ),
                NodeSpec(4, "ظل الروح", "Soul Shadow Projection",
                    "تُظهر ظلاً روحياً للحظات عابرة لإرسال إشارة أو استشعار ختم، عاجزاً عن لمس الحديد.",
                    "You project a brief Soul Shadow to signal across a ravine—intangible and fleeting.",
                    choices = listOf(
                        ch("sp4_a", "تجريب ظل الروح لفترة وجيزة", "Practice a brief Soul Shadow projection",
                            "تنال إتقاناً أولياً للتجسيد.", "Earns early mastery over fleeting projection.",
                            fx = StoryEffects(soulProgressDelta = 25, soulEnergyDelta = -5))
                    )
                ),
                NodeSpec(5, "الحس الروحي", "Widening Soul Sense",
                    "يتسع حسك الروحي لالتقاط الضغوط والآثار الخفية، مع بقاء المزارعين الأقوى قادرين على حجبه.",
                    "Your Soul Sense widens to read subtle presences, though stronger cultivators can veil themselves.",
                    choices = listOf(
                        ch("sp5_a", "مسح الوادي بحثاً عن بقايا أختام", "Scan the valley for concealed seal traces",
                            "ترصد أثراً لم يكن مرئياً بالعين.", "Detects a trace invisible to mortal sight.",
                            fx = StoryEffects(smartsDelta = 4, zoneProgressId = "GHOST_VALLEY", zoneProgressDelta = 10))
                    )
                ),
                NodeSpec(6, "ختم التتبع", "Soul Tracking Seal",
                    "تتعلم وضع علامة روحية خفيفة على أثر أو موروث للتعقب، لا للسيطرة المطلقة على الأشخاص.",
                    "You place a faint Soul Seal on an artifact for tracking—not mind control—knowing masters can dispel it.",
                    choices = listOf(
                        ch("sp6_a", "وسم صندوق قديم بعلامة تعقب", "Mark an old relic chest for tracking",
                            "تتعلم تطبيق ختم التتبع بأمان.", "Learns safe tracking-seal discipline.",
                            fx = StoryEffects(soulProgressDelta = 25))
                    )
                ),
                NodeSpec(7, "المجال الروحي", "Specializing Soul Domain",
                    "عند الارتقاء العالي، تختار طابع مجالك الروحي: السيف، الوهم، القمع، أو الذاكرة.",
                    "At higher Soul Ranks you shape a Domain specialty: Sword, Illusion, Suppression, or Memory.",
                    choices = listOf(
                        ch("sp7_a", "صقل بذرة المجال الروحي على استنزاف طاقة واعٍ", "Practice anchoring a brief Domain outline",
                            "ترتفع طاقتك الروحية وفهمك للمجال.", "Expands soul discipline and Domain readiness.",
                            fx = StoryEffects(comprehensionDelta = 5, soulProgressDelta = 30))
                    )
                ),
                NodeSpec(8, "أرشيف الذاكرة", "Memory Archive Preservation",
                    "تختار ذكريات محددة لحفظها في أرشيف روحي بتكلفة حقيقية لتبقى سنداً إذا احتجت للتناسخ.",
                    "You selectively engrave vital memories into a Soul Archive at real energy cost to survive future rebirth.",
                    choices = listOf(
                        ch("sp8_a", "تثبيت ذكرى جوهرية في أرشيف الروح", "Engrave a key memory in the Soul Archive",
                            "تُحفظ بصمة إضافية تتجاوز الجسد.", "Preserves an enduring imprint beyond flesh.",
                            fx = StoryEffects(soulEnergyDelta = -6, worldMemoryTag = "تثبيت أرشيف الذاكرة الروحي"))
                    )
                )
            )
        ),

        // SECRET_REALM (6 nodes)
        buildArc(
            arcId = "SECRET_REALM",
            backgroundId = null,
            titleAr = "العوالم السرية محدودة الظهور",
            titleEn = "Timed Secret Realms",
            hintAr = "تُفتح عند رصد بوابة عالم سري محدودة المدة.",
            hintEn = "Unlocks when a limited-time Secret Realm gate opens.",
            specs = listOf(
                NodeSpec(1, "تصدع الضباب", "Mist Rift Opens",
                    "ينشق ضباب الوادي لتظهر بوابة عالم سري قديم ستبقى مفتوحة خمسة أيام فقط.",
                    "Valley mist parts before an ancient Secret Realm gate set to seal shut in five days.",
                    choices = listOf(
                        ch("sr_a1", "رصد عدد المتنافسين حول البوابة", "Count rival contenders near the gate",
                            "ترى محدودية المقاعد وشدة الخطر.", "Notes strict entry limits and high peril.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(2, "بوابة الأيام الخمسة", "The Five-Day Gate",
                    "أمامك قرار حاسم: العبور الفوري نحو المجهول، أو التريث للاستعداد والمخاطرة بانغلاق البوابة.",
                    "Step through immediately or delay and risk a rival claiming the core relic before closure.",
                    canBeMissed = true, expiresAfterDays = 5,
                    choices = listOf(
                        ch("sr_a2", "دخول البوابة السرية قبل انغلاقها", "Enter the Secret Realm before it seals",
                            "تبدأ رحلة مستقلة داخل الأطلال القديمة.", "You begin exploring the pocket ruins.",
                            fx = StoryEffects(jianghuRepDelta = 5, zoneProgressId = "GHOST_VALLEY", zoneProgressDelta = 15))
                    )
                ),
                NodeSpec(3, "صراع الأطلال", "Rival Encounter Inside",
                    "داخل الممرات الصخرية تصادف منافساً يريد انتزاع أثر قديم من المنصة الحجرية.",
                    "Inside the stone halls a rival moves to snatch an ancient relic from the plinth.",
                    choices = listOf(
                        ch("sr_a3", "منازلة المنافس على الأثر النادر", "Contest the relic in combat",
                            "تنال حصتك وتثبت جدارتك بعد الاشتباك.", "Secures your share after a sharp clash.",
                            fx = StoryEffects(healthDelta = -6, spiritStonesDelta = 2, comprehensionDelta = 4, triggerCombatEncounterId = "enc_sect_rival"))
                    )
                ),
                NodeSpec(4, "موروث محفوظ", "Hidden Chamber Relic",
                    "تعثر على جزء مخطوط نادر لم يمسّه أحد وسط الأتربة.",
                    "Beneath dust in a side vault you uncover an untouched manual fragment.",
                    choices = listOf(
                        ch("sr_a4", "حفظ الصفحة بعناية قبل اهتزاز البوابة", "Secure the page as the realm trembles",
                            "تضيف جزءاً جديداً لمجموعتك.", "Adds a rare fragment to your collection.",
                            fx = StoryEffects(spiritStonesDelta = 2, comprehensionDelta = 5))
                    )
                ),
                NodeSpec(5, "انهيار البوابة", "Closing Gate",
                    "تهتز جدران العالم السري معلنة قرب الإغلاق لسنوات قادمة.",
                    "The Secret Realm walls shudder as the portal prepares to close for years.",
                    choices = listOf(
                        ch("sr_a5", "الخروج في اللحظة المناسبة قبل الانغلاق", "Exit cleanly before the gate collapses",
                            "تعود سالماً بغنائمك.", "You escape intact with your gains.",
                            fx = StoryEffects(jianghuRepDelta = 4))
                    )
                ),
                NodeSpec(6, "صدى الإغلاق", "After the Gate Seals",
                    "تنغلق البوابة ويحفظ العالم آثار من دخل ومن تخلّف وما تبقى لدورة مقبلة.",
                    "The gate seals shut as the world records who claimed its legacy and who missed out.",
                    choices = listOf(
                        ch("sr_a6_a", "توثيق موقع العالم السري للمستقبل", "Log the Secret Realm site for future cycles",
                            "يبقى السجل محفوظاً لسنوات قادمة.", "Remains logged across years.",
                            fx = StoryEffects(worldMemoryTag = "استكشاف عالم سري محدود الوقت"))
                    )
                )
            )
        ),

        // INJURY_SYSTEM (6 nodes)
        buildArc(
            arcId = "INJURY_SYSTEM",
            backgroundId = null,
            titleAr = "الإصابات والتعافي طويل الأمد",
            titleEn = "Long-Term Injuries & Recovery",
            hintAr = "تظهر عند التعرض لإصابة طويلة الأمد تحتاج راحة أو علاجاً.",
            hintEn = "Unlocks upon suffering a lingering injury that needs treatment.",
            specs = listOf(
                NodeSpec(1, "إجهاد الذراع", "Arm Strain",
                    "بعد مواجهة خصم قوي، تشعر بخدر حاد يقلل دقة استخدام السلاح عدة أيام.",
                    "After clashing with a stronger foe, sharp numbness in your arm cuts weapon accuracy.",
                    choices = listOf(
                        ch("in1_a", "الاعتراف بالإصابة وطلب الراحة أو التداوي", "Acknowledge the strain and prioritize recovery",
                            "تتفادى تفاقم الإصابة إلى عاهة.", "Prevents the strain from worsening permanently.",
                            fx = StoryEffects(healthDelta = 4))
                    )
                ),
                NodeSpec(2, "ثمن العلاج", "Price of Healing",
                    "يزيد إهمال الجرح مدته وكلفة علاجه؛ الطبيب يطلب فضة مناسبة أو أعشاباً.",
                    "Ignoring wounds worsens severity; physicians require fair coin or medicinal herbs.",
                    choices = listOf(
                        ch("in2_a", "دفع تكلفة العلاج المناسبة بانتظام", "Pay for proper treatment rather than ignoring pain",
                            "تتعافى تدريجياً دون مضاعفات.", "Recovers cleanly without complications.",
                            minSilver = 20, fx = StoryEffects(silverDelta = -20, healthDelta = 10))
                    )
                ),
                NodeSpec(3, "اضطراب التشي", "Qi Channel Disruption",
                    "التدرب العنيف مع جرح يرفع خطر اضطراب التدفق وضعف كفاءة التمرين.",
                    "Forcing heavy cultivation while injured disrupts Qi flow and lowers efficiency.",
                    choices = listOf(
                        ch("in3_a", "تبديل الجدول إلى القراءة والراحة الهادئة", "Switch to study and quiet recovery",
                            "يرفع الاستيعاب بينما يتعافى الجسد.", "Builds comprehension while the body heals.",
                            fx = StoryEffects(comprehensionDelta = 3, dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(4, "الجرح الروحي", "Spiritual Scar",
                    "الأذى الذي يمس الروح أبطأ شفاءً ويتطلب هدوءاً وموارد روحية نادرة.",
                    "Wounds touching the soul mend more slowly and demand stillness or spiritual remedies.",
                    choices = listOf(
                        ch("in4_a", "تهدئة الوعي والابتعاد عن الضغوط", "Still your consciousness away from danger",
                            "يتماسك الدفاع الروحي مجدداً.", "Soul defense stabilizes anew.",
                            fx = StoryEffects(soulEnergyDelta = 6))
                    )
                ),
                NodeSpec(5, "البدائل أثناء النقاهة", "Alternatives While Healing",
                    "لا تشل الإصابة اللعبة: يمكنك التفاوض الاجتماعي ودراسة المخطوطات وإدارة شؤونك.",
                    "Injuries never halt play entirely—focus on social ties, diplomacy, or reading texts while healing.",
                    choices = listOf(
                        ch("in5_a", "استثمار اليوم في التفاعل الاجتماعي وجمع الأخبار", "Invest recovery days in social ties and intel",
                            "تحول فترة النقاهة إلى مكسب معرفي.", "Turns recovery time into social and intel gains.",
                            fx = StoryEffects(charismaDelta = 3, smartsDelta = 3))
                    )
                ),
                NodeSpec(6, "شفاء ودرس", "Healed & Wiser",
                    "ينقشع أثر الإصابة بعد الالتزام بالعلاج، وتخرج بوعي أعمق بحدود الجسد.",
                    "Following proper care, the injury clears, leaving sharper awareness of bodily limits.",
                    choices = listOf(
                        ch("in6_a", "العودة للتدريب بتدرج سليم", "Return to training with balanced pacing",
                            "تحسن صحتك وثباتك.", "Restores full health and steadiness.",
                            fx = StoryEffects(healthDelta = 8, dantianStabilityDelta = 4))
                    )
                )
            )
        ),

        // REPUTATION (7 nodes)
        buildArc(
            arcId = "REPUTATION",
            backgroundId = null,
            titleAr = "السمعة المنفصلة والإشاعات",
            titleEn = "Split Reputation & Rumors",
            hintAr = "تُفتح عند أول تفاعل مع إشاعات الفصائل المختلفة.",
            hintEn = "Unlocks upon encountering conflicting faction rumors.",
            specs = listOf(
                NodeSpec(1, "أعين متعددة", "Many Eyes, Many Views",
                    "تلاحظ أن ما يمدحك عليه التجار قد يثير ريبة طائفة شيطانية أو سخرية مقاتل مغرور.",
                    "What earns praise from merchants can draw suspicion from demonic elders or proud duelists.",
                    choices = listOf(
                        ch("rep1_a", "مراقبة سمعتك المنفصلة لكل فصيل", "Track your standing separately across factions",
                            "تفهم اختلاف المعايير في كل وسط.", "Grasps how each faction judges differently.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(2, "بطل بالخطأ", "Misattributed Deed",
                    "ينقذ مقاتل تاجراً قرب البوابة أو تنقذه أنت فيظن الشهود أنه أحد الحراس، فتُخطئ الإشاعة في الاسم.",
                    "You help rescue a merchant from bandits, yet witnesses credit a local guard in the rumor.",
                    choices = listOf(
                        ch("rep2_a", "تجاهل اللقب الآن والتركيز على معرفة التاجر للحقيقة", "Ignore public praise while the merchant knows truth",
                            "لا تنال اللقب فوراً، لكنك تكسب حليفاً يعرف الحقيقة!", "No instant title, yet you earn an ally who knows truth!",
                            fx = StoryEffects(merchantRepDelta = 6, addAllyName = "التاجر العارف للحقيقة"))
                    )
                ),
                NodeSpec(3, "إشاعة كاذبة", "False Rumor Spreads",
                    "تنتشر في الحانات قصة مبالغ فيها تنسب لك شراسة غير حقيقية أو ضعفاً مصطنعاً.",
                    "Taverns repeat an exaggerated rumor painting you either harsher or weaker than reality.",
                    choices = listOf(
                        ch("rep3_a", "استغلال الإشاعة لصرف أعين الخصوم", "Use the rumor's fog to mask your real strength",
                            "يتصرف خصومك على معلومات ناقصة!", "Rivals act on flawed assumptions!",
                            fx = StoryEffects(hiddenRepDelta = 5, smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "ثمن اللقب", "Weight of an Earned Title",
                    "اللقب الذي تكسبه من أفعالك يفتح حوارات وتغييرات في الأسعار وردود فعل الناس.",
                    "Titles earned by real deeds reshape greetings, merchant prices, and rival reactions.",
                    choices = listOf(
                        ch("rep4_a", "مراجعة ألقابك وأثرها في الحوارات", "Carry your titles wisely in dealings",
                            "ترتفع هيبتك في التعاملات.", "Carries clear weight in town.",
                            fx = StoryEffects(charismaDelta = 3))
                    )
                ),
                NodeSpec(5, "السمعة المخفية", "Hidden Reputation",
                    "تبدأ بمتابعة السمعة الخفية التي لا يعرفها عامة الناس بل دوائر الظل والحكماء.",
                    "You notice a hidden reputation known only to underground circles and watchful masters.",
                    choices = listOf(
                        ch("rep5_a", "الحفاظ على تحفظك في العمليات الحساسة", "Keep discretion in sensitive errands",
                            "ترتفع موثوقيتك في الأسرار.", "Builds quiet reliability in hidden circles.",
                            fx = StoryEffects(hiddenRepDelta = 4))
                    )
                ),
                NodeSpec(6, "تضارب الولاءات", "Conflicting Factions",
                    "ترتفع سمعتك عند جهة فتغضب جهة أخرى؛ لا يمكنك إرضاء الطوائف المتصارعة معاً للأبد.",
                    "Rising with one faction ruffles its rival; you cannot please warring sects forever.",
                    choices = listOf(
                        ch("rep6_a", "حسم أولوياتك بين الفصائل بوعي", "Decide your faction priorities consciously",
                            "تنضج قراراتك السياسية في جيانغهو.", "Clarifies your political stance in Jianghu.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(7, "اسم محفور", "A Name Remembered",
                    "تترسخ سمعتك المركبة في ذاكرة الإقليم والجيانغهو.",
                    "Your multi-layered reputation settles firmly into regional memory.",
                    choices = listOf(
                        ch("rep7_a", "تثبيت سيرتك بالأفعال لا بالدعاية", "Anchor your reputation in deeds over boasts",
                            "تُحفظ بصمتك بصدق.", "Establishes an authentic name.",
                            fx = StoryEffects(jianghuRepDelta = 5, worldMemoryTag = "ترسيخ السمعة المنفصلة والألقاب"))
                    )
                )
            )
        ),

        // WORLD_MEMORY (10 nodes)
        buildArc(
            arcId = "WORLD_MEMORY",
            backgroundId = null,
            titleAr = "العالم الذي يتذكر اللاعب",
            titleEn = "The World That Remembers",
            hintAr = "تُفتح بعد تسجيل أفعال كبرى في ذاكرة العالم أو بعد حدوث تناسخ.",
            hintEn = "Unlocks after major deeds enter World Memory or following reincarnation.",
            specs = listOf(
                NodeSpec(1, "أثر السنوات", "Years Pass",
                    "تمر السنوات ويتغير من أنقذتهم ومن عاديتهم في الإقليم وفق اختياراتك.",
                    "Years roll onward; those you aided or opposed rise, fall, or harden across the realm.",
                    choices = listOf(
                        ch("wm1_a", "تأمل كيف تغيرت المدينة خلال الأعوام", "Observe how townsfolk evolved over the years",
                            "ترى حيوية العالم المستقلة.", "You witness the world's continuity.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(2, "من أنقذته بالأمس", "One You Saved",
                    "شاب ساعدته في الماضي ارتقى إلى مسؤول حراسة أو شيخ فرع ويذكرك بامتنان.",
                    "Someone you saved years ago has risen to captain or branch elder and still recalls your deed.",
                    choices = listOf(
                        ch("wm2_a", "تجديد العهد معه بهدوء", "Renew acquaintance calmly",
                            "تحصل على تسهيل ومودة قديمة.", "Gains quiet support and old gratitude.",
                            fx = StoryEffects(localRepDelta = 5, silverDelta = 25))
                    )
                ),
                NodeSpec(3, "عودة المهزوم", "A Defeated Rival Returns",
                    "منافس هزمته سابقاً تعلّم من خسارته وعاد أصلب وأكثر حذراً.",
                    "A rival you bested years ago learned from defeat and returns sharper and wary.",
                    choices = listOf(
                        ch("wm3_a", "الاستعداد للقاء ناضج لا يكرر استهانة الماضي", "Prepare seriously without underestimating him",
                            "تتجنب غرور الانتصارات القديمة.", "Avoids overconfidence from old wins.",
                            fx = StoryEffects(smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "الطائفة المتغيرة", "A Sect Transformed",
                    "طائفة ساعدتها أو أضعفتها سابقاً انعكس أثر فعلك على أمنها ومواردها اليوم.",
                    "A sect you aided or weakened bears the lasting marks of your choice in its treasury and halls.",
                    choices = listOf(
                        ch("wm4_a", "تقييم وضع الطائفة الحالي", "Assess the sect's current strength",
                            "ترى عواقب تاريخك.", "Sees historical consequences firsthand.",
                            fx = StoryEffects(jianghuRepDelta = 3))
                    )
                ),
                NodeSpec(5, "الوعد المعلق", "Unkept Promise",
                    "يذكرك شاهد قديم بوعد لم تنجزه أو دين لم يُرد؛ الثقة لا تُنسى بمرور السنين.",
                    "An old witness recalls an unfulfilled vow or unpaid favor; trust never fades silently.",
                    choices = listOf(
                        ch("wm5_a", "الإيفاء بما تيسر لإصلاح الأثر", "Make amends where still possible",
                            "تسترد جزءاً من الثقة القديمة.", "Recovers a measure of lost trust.",
                            fx = StoryEffects(karmaDelta = 4))
                    )
                ),
                NodeSpec(6, "الموروث الذي ذهب", "A Relic Claimed Elsewhere",
                    "تسمع أن موروثاً تركته قد صار ملكاً لفصيل آخر ارتفع نفوذه بسببه.",
                    "You learn a relic you passed up now empowers a rival faction.",
                    choices = listOf(
                        ch("wm6_a", "تقبّل واقع العالم المتنافس", "Accept the living world's reality",
                            "يشتد عزمك على المبادرة.", "Sharpens your resolve to seize future leads.",
                            fx = StoryEffects(smartsDelta = 2))
                    )
                ),
                NodeSpec(7, "تمثال أو سجل قديم", "Monument of a Past Life",
                    "تزور مدينة ساعدتها سابقاً (أو في حياة ماضية): لا يعرف السكان وجهك الحالي، لكنهم يروون حكاية الاسم القديم أمام نصب حجري.",
                    "Visiting a town aided long ago (or in a past life), townsfolk fail to recognize your new face yet honor the old name on a stele.",
                    choices = listOf(
                        ch("wm7_a", "الوقوف بصمت أمام السجل وتذكر المسير", "Stand quietly before the stele remembering the road",
                            "تدرك أن العالم استمر من دونك، وأن أثرك باقٍ.", "You feel the world rolled onward while your deeds endured.",
                            fx = StoryEffects(comprehensionDelta = 6, soulProgressDelta = 15))
                    )
                ),
                NodeSpec(8, "نظرة عارف بالروح", "Soul Recognition",
                    "شيخ نادر يلمح تشابهاً روحياً أو أثر ختم قديم فيك؛ لا يعرف الجميع حقيقتك لكن الذاكرة الروحية تهمس.",
                    "A rare elder senses a faint soul echo or old seal mark—most see a stranger, yet deep awareness stirs.",
                    choices = listOf(
                        ch("wm8_a", "الحفاظ على الغموض والرد بتواضع", "Maintain discretion and answer humbly",
                            "تتفادى كشف سرك للعموم.", "Protects your secret from public rumors.",
                            fx = StoryEffects(hiddenRepDelta = 5))
                    )
                ),
                NodeSpec(9, "آثار العائلة", "Echoes Among Descendants",
                    "تلمح أحفاد شخصيات الخلفية الأولى وقد تغيرت أحوالهم عبر الجيل.",
                    "You glimpse descendants of your earliest associates thriving or struggling decades on.",
                    choices = listOf(
                        ch("wm9_a", "ترك مساعدة خفية أو ملاحظة صامتة", "Leave quiet aid or observe silently",
                            "تحس بدورة الأجيال.", "Feels the turning wheel of generations.",
                            fx = StoryEffects(karmaDelta = 5))
                    )
                ),
                NodeSpec(10, "استمرار التاريخ", "History Moves On",
                    "تغدو أفعالك جزءاً من نسيج العالم الحي الذي ينتقل من جيل إلى جيل ومن حياة إلى أخرى.",
                    "Your choices weave permanently into the living world's memory across decades and lifetimes.",
                    choices = listOf(
                        ch("wm10_a", "مواصلة كتابة فصلك الجديد", "Keep writing your new chapter",
                            "يزداد عمق قصتك في العالم.", "Deepens your standing in living history.",
                            fx = StoryEffects(comprehensionDelta = 5, worldMemoryTag = "شهادة استمرار ذاكرة العالم"))
                    )
                )
            )
        )
    )
}
