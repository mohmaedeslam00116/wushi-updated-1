package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val xianxiaDeepArcs: List<StoryArcDefinition> by lazy {
    listOf(
        // 1. Nine-Heavens Tribulation Spire (11 nodes)
        buildArc(
            arcId = "XIANXIA_TRIBULATION_SPIRE",
            backgroundId = null,
            titleAr = "برج المحن السماوية التسع",
            titleEn = "Nine-Heavens Tribulation Spire",
            hintAr = "تظهر نُذُره تلقائياً مع التقدّم في العمر حين تتجمع غيوم الرعد فوق القمم النائية.",
            hintEn = "Surfaces naturally across the years when violet tribulation clouds gather above distant peaks.",
            specs = listOf(
                NodeSpec(1, "نداء الرعد البنفسجي", "Call of Violet Thunder",
                    "عند تخوم السماء البعيدة يتشقق الغيم بوهج بنفسجي صامت، لا يشبه عواصف الفصول المعتادة. يهمس شيوخ القوافل أن برج المحن السماوية ينكشف لمرة واحدة كل جيل لمن تجرؤ قدماه على صعود الدرج المكسور.",
                    "At the distant horizon, storm clouds crack with silent violet arcs unlike any seasonal gale. Caravan elders whisper that the Tribulation Spire emerges once a generation for wanderers daring enough to climb its shattered stairs.",
                    choices = listOf(
                        ch("xt1_a", "التقدم نحو سفح الجبل لقراءة نقوش السحاب", "Approach the mountain base to read the storm-carved glyphs",
                            "تلتقط إيقاع النبض السماوي المبكر.", "You attune to the Spire's early thunder cadence.",
                            fx = StoryEffects(comprehensionDelta = 3, smartsDelta = 2, addFlags = listOf("XT_ENTERED"))),
                        ch("xt1_b", "فحص بقايا المسافرين عند البوابة الحجرية", "Inspect relics left by earlier climbers at the stone arch",
                            "تعثر على حجر روحي باهت بين الرماد.", "You recover a weathered spirit stone from the ash.",
                            fx = StoryEffects(spiritStonesDelta = 1, silverDelta = 25))
                    )
                ),
                NodeSpec(2, "الدرجة الأولى: وزن العظام", "First Terrace: Weight of Bone",
                    "ما إن تلامس قدمك البلاطة الأولى حتى يتضاعف ثقل الهواء كأن الجبل كله يضغط على كتفيك. تبدأ النقوش الذهبية تحت نعليك بالتوهج لاختبار متانة الجسد لا تفاخر اللسان.",
                    "The moment your boot touches the first slab, gravity thickens as if the entire ridge presses down on your spine. Golden runes beneath your heels flare, measuring bone density rather than boasts.",
                    choices = listOf(
                        ch("xt2_a", "الارتكاز على التنفس العميق وصقل الجسد", "Anchor your breath and endure the bone pressure",
                            "تقوى ألياف جسدك رغم الإجهاد.", "Your frame toughens beneath the pressure.",
                            minHealth = 55, fx = StoryEffects(healthDelta = 4, dantianStabilityDelta = 4)),
                        ch("xt2_b", "تمرير مسار الجذر لتخفيف الثقل الروحي", "Channel Root resonance to disperse the gravity array",
                            "يتجاوب الرعد الساكن مع خطوط طولك.", "The array ripples cleanly past your channels.",
                            reqRootEls = listOf("LIGHTNING", "METAL", "WIND", "EARTH"), fx = StoryEffects(cultivationProgressDelta = 8, dantianPurityDelta = 3))
                    )
                ),
                NodeSpec(3, "صوت النصل المدفون", "Hum of the Buried Blade",
                    "في البهو الثالث تجد نصلاً مكسوراً مغروساً في مذبح رخامي قديم. كل ضربة برق بعيدة تجعله يئنّ بنغمة سيف صافية تشبه صدى معلّمٍ مات قبل ألف عام وهو يكبح محنته.",
                    "In the third hall stands a snapped bronze blade driven into cracked marble. Each distant thunderclap draws a clear sword-cry from it, like the echo of a forgotten master confronting his tribulation a millennium ago.",
                    choices = listOf(
                        ch("xt3_a", "الإنصات لنية السيف داخل الصمت", "Listen deeply to the sword's lingering intent",
                            "ترتفع بصيرتك القتالية وتتعزز نيتك.", "Your blade comprehension sharpens.",
                            reqTalentId = "SWORD_HEART", fx = StoryEffects(comprehensionDelta = 6, qiDelta = 4, addFlags = listOf("XT_SWORD_ECHO"))),
                        ch("xt3_b", "مسح الغبار عن قاعدة المذبح وحفظ التعويذة", "Brush the dust aside and memorize the altar's inscription",
                            "تدوّن مبدأً نادراً عن اتزان الروح عند الخطر.", "You record an ancient axiom on poise under lightning.",
                            fx = StoryEffects(comprehensionDelta = 4, addNoteAr = "مبدأ البرج: السكون في عين الصاعقة يقي المسارات التمزق."))
                    )
                ),
                NodeSpec(4, "حاجز الضباب الكهربائي", "Veil of Static Mist",
                    "يرتفع الطابق الخامس فوق بحر من الضباب المشحون بشرارات زرقاء تلسع الجسد كلما تردد المتسلق. هناك قنديلان حجريان عند الجسر: أحدهما ينبض بعنف والآخر يخفت بنعومة.",
                    "The fifth terrace rises into blue static mist that stings any hesitant climber. Twin stone lanterns guard the narrow span—one crackling fiercely, the other breathing with a low steady hum.",
                    choices = listOf(
                        ch("xt4_a", "السير بانتظام عبر خطوط طول متناغمة", "Cross using balanced circulation through Harmonious Meridians",
                            "يمر الشرر حولك دون أن يخدش دانتيانك.", "Static arcs part harmlessly around your stride.",
                            reqMeridianStage = "HARMONIOUS", fx = StoryEffects(cultivationProgressDelta = 10, spiritStonesDelta = 1)),
                        ch("xt4_b", "دفع التشي وكبح الألم لقطع الجسر سريعاً", "Drive Qi outward and sprint across the bridge",
                            "تنجح في العبور مقابل خدوش سطحية.", "You clear the span with minor scorch marks.",
                            fx = StoryEffects(healthDelta = -6, jianghuRepDelta = 5, smartsDelta = 3))
                    )
                ),
                NodeSpec(5, "مختبر المصفوفة المشروخة", "Hall of Cracked Arrays",
                    "غرفة مستديرة مليئة بأحجار مصفوفات قديمة بعضها ما زال ينبض بفضلات تشي سماوي. في الزاوية تلمح هيكل مزارعٍ قديم احتضن حقيبة جلدية قبل أن تنهار تشكيلته.",
                    "A circular chamber holds fractured formation stones still humming with celestial residue. In the corner, the skeleton of a long-dead cultivator clutches a sealed satchel beside a collapsed array.",
                    choices = listOf(
                        ch("xt5_a", "تفكيك العقدة الأساسية في المصفوفة بهدوء", "Disarm the formation's anchor glyph patiently",
                            "تنتزع جوهرة نادرة دون تفعيل الفخ!", "You extract a rare catalyst without triggering the trap!",
                            minSmarts = 58, fx = StoryEffects(grantResourceId = "res_violet_cloud_core", comprehensionDelta = 4)),
                        ch("xt5_b", "انتزاع الحقيبة بحذر والانسحاب من الوهج", "Pull the satchel free and step clear of the glow",
                            "تكسب أحجاراً روحية وشظية مخطوطة قديمة.", "Gains spirit stones and a lost manual scrap.",
                            fx = StoryEffects(spiritStonesDelta = 2, addFragmentManualId = "manual_white_heaven_black_bone", addFragmentPart = 2))
                    )
                ),
                NodeSpec(6, "المعترض على الدرج السابع", "Challenger on the Seventh Stair",
                    "على البسطة الضيقة يعترضك راهب طائفي شارد العينين يريد احتكار الطاقة المتسربة من القمة. نبرة صوته المتوترة تكشف أنه دفع خطوط طوله فوق طاقتها في الطابق الأسفل.",
                    "On the seventh landing, a wild-eyed sect wanderer bars the steps, determined to claim the spire's summit qi alone. His ragged breathing betrays meridians pushed past their limit below.",
                    choices = listOf(
                        ch("xt6_a", "مواجهته وكسر حصاره في نزال سريع", "Break his blockade in a sharp duel",
                            "تُخلي الطريق وتنتزع غنيمة قتالية!", "You clear the stair and claim his spoils!",
                            fx = StoryEffects(jianghuRepDelta = 7, silverDelta = 65, triggerCombatEncounterId = "enc_flame_guardian")),
                        ch("xt6_b", "مخاطبته بحكمة عن خطر التشويش الروحي في البرج", "Warn him calmly of meridian backlash in the Spire",
                            "يتراجع مذهولاً ويترك لك خريطة الطابق الثامن.", "He steps aside shaken and leaves a sketch of the upper stairs.",
                            minComprehension = 24, fx = StoryEffects(karmaDelta = 5, smartsDelta = 4, dantianStabilityDelta = 4))
                    )
                ),
                NodeSpec(7, "غرفة المرايا العاصفة", "Chamber of Storm Mirrors",
                    "تحيط بك سبع ألواح من اليشم الأسود تعكس ليس وجهك فحسب، بل كل انحراف أو خوف خفي في دانتيانك. الرعد خارج الجدران يهدأ لحظة قبل أن يدقّ في الأعصاب مثل ناقوس معبد.",
                    "Seven monoliths of black jade mirror not your face, but every tremor and impurity hidden inside your Dantian. Thunder outside falls quiet before tolling through your nerves like a bronze temple bell.",
                    choices = listOf(
                        ch("xt7_a", "تثبيت القلب وتنقية الشوائب أمام المرآة", "Anchor your Dao heart and purge Dantian impurities",
                            "تنخفض الشوائب ويصفو بحر الطاقة.", "Impurities dissolve beneath calm scrutiny.",
                            fx = StoryEffects(dantianPurityDelta = 8, dantianImpuritiesDelta = -8, soulProgressDelta = 4)),
                        ch("xt7_b", "الاعتماد على الإرادة الفولاذية لاختراق الوهم", "Shatter the mirror illusion with Iron Will",
                            "تنهار الألواح وتفتح الممر العلوي بروح صافية.", "The illusion cracks, clearing the upper stair.",
                            reqTalentId = "IRON_WILL", fx = StoryEffects(soulProgressDelta = 8, comprehensionDelta = 5))
                    )
                ),
                NodeSpec(8, "نبع البرق المتجمد", "Pool of Congealed Lightning",
                    "في قلب الطابق الثامن تتجمع قطرات مطر بنفسجية داخل جرن حجري لا يتبخر أبداً. استنشاق بخاره يجعل العظام ترتجف بين التطهير السماوي والاحتراق الداخلي.",
                    "At the eighth terrace rests a basin of violet liquid lightning that never evaporates. Its vapor sets bone and channel humming on the razor edge between purification and internal scorch.",
                    choices = listOf(
                        ch("xt8_a", "غمس راحة اليد بجرعة محسوبة لصقل المسارات", "Dip a measured palm to temper your meridians",
                            "تشتد خطوط طولك وتزداد كفاءة الصقل.", "Your meridians temper cleanly.",
                            minHealth = 68, fx = StoryEffects(healthDelta = 5, dantianStabilityDelta = 6, qiDelta = 4)),
                        ch("xt8_b", "تعبئة قارورة صغيرة للطقوس المستقبلية", "Seal a small phial for future root rituals",
                            "تحتفظ بمورد روحي نفيس في جعبتك.", "You preserve a potent catalyst.",
                            fx = StoryEffects(spiritStonesDelta = 2, grantResourceId = "res_submountain_spring_drop"))
                    )
                ),
                NodeSpec(9, "عتبة الطابق التاسع", "Threshold of the Ninth Heaven",
                    "لم يبقَ سوى بابٍ واحد نقش عليه: «السماء لا تمنح الخلود؛ هي فقط تختبر ما إذا كان قلبك يستحق السير نحوه». من خلف المصراع تتدفق طاقة قديمة تحرّك الغبار على أكمامك.",
                    "Only one bronze door remains, engraved: 'Heaven grants no immortality; it merely tests whether your heart dares walk toward it.' Beyond the threshold pours ancient spirit pressure lifting dust from your sleeves.",
                    choices = listOf(
                        ch("xt9_a", "قراءة بصمات المحنة السابقة وتدوين إيقاعها", "Trace the old tribulation scars and record the rhythm",
                            "يزداد استيعابك وتتجهز للذروة.", "Comprehension deepens ahead of the summit.",
                            fx = StoryEffects(comprehensionDelta = 6, smartsDelta = 4, cultivationProgressDelta = 8)),
                        ch("xt9_b", "استحضار كامل زخمك القتالي ودفع الباب", "Gather full martial resolve and push open the bronze gate",
                            "تنفتح القمة على سماء صافية ومطر ذهبي.", "The summit opens onto clear sky and golden mist.",
                            fx = StoryEffects(jianghuRepDelta = 6, qiDelta = 4))
                    )
                ),
                NodeSpec(10, "محنة السماء الصغرى", "The Minor Sky Tribulation",
                    "على السطح المكشوف تتجمع ثلاث صواعق مصغرة في قبة السماء وكأن بقايا مصفوفة البرج ما زالت تفرغ غضبها الأخير. كل من شهد القمة يقول إن النجاة من هذه اللحظة تغيّر نظرة المرء إلى الزراعة إلى الأبد.",
                    "Upon the open roof, three miniature lightning arcs gather overhead as the Spire's surviving array vents its final trial. All chronicles agree: enduring this sky-strike reshapes a cultivator's grasp of Qi forever.",
                    choices = listOf(
                        ch("xt10_a", "تلقّي الصاعقة وتوجيهها عبر الدانتيان المفتوح", "Receive the arc and circulate it through your Dantian",
                            "صقل سماوي نادر يضاعف نقاءك واستيعابك!", "Celestial tempering elevates purity and comprehension!",
                            minComprehension = 30, fx = StoryEffects(dantianPurityDelta = 10, cultivationProgressDelta = 16, soulProgressDelta = 6, spiritStonesDelta = 3)),
                        ch("xt10_b", "تفادي قلب العاصفة والارتكاز على السلاح", "Ground the lightning edge along your weapon",
                            "تنجو ببراعة مع كسب هيبة عالية بين المزارعين.", "You ground the strike cleanly, earning deep renown.",
                            fx = StoryEffects(qiDelta = 6, hiddenRepDelta = 10, spiritStonesDelta = 2))
                    )
                ),
                NodeSpec(11, "نقش السحاب الأخير", "Seal of the Ascending Cloud",
                    "ينقشع السحاب البنفسجي عن فجر هادئ، ويبدأ برج المحن بالذوبان في الأفق كما ظهر أول مرة. تبقى في راحة يدك لويحة يشم مشحونة بالصاعقة وذكرى لن تتكرر في هذه الحياة.",
                    "Violet clouds part into a silver dawn, and the Tribulation Spire dissolves back into mist just as it appeared. Left in your palm sits a lightning-charged jade tally and an ascent few mortals ever witness.",
                    choices = listOf(
                        ch("xt11_a", "ختم رحلة البرج وحفظ إرثه في الذاكرة", "Claim the Spire's legacy and descend the peak",
                            "تُخلَّد رحلتك بلقب «شاهد الرعد السماوي» ومكافآت نادرة!", "Your ascent earns 'Thunder Spire Witness' and rare spoils!",
                            fx = StoryEffects(spiritStonesDelta = 4, comprehensionDelta = 6, hiddenRepDelta = 12, addTitleId = "title_spire_witness", addTitleAr = "شاهد الرعد السماوي", addTitleEn = "Thunder Spire Witness", worldMemoryTag = "صعود برج المحن السماوية التسع والنجاة من صاعقته"))
                    )
                )
            )
        ),

        // 2. Sunken Immortal Grotto (11 nodes)
        buildArc(
            arcId = "XIANXIA_IMMORTAL_GROTTO",
            backgroundId = null,
            titleAr = "كهف الخالد الغارق",
            titleEn = "Sunken Immortal Grotto-Heaven",
            hintAr = "ممر مطويّ تحت ضباب البحيرات الساكنة ينفتح صدفةً مع مرور السنين.",
            hintEn = "A folded grotto beneath misty lakes that surfaces unexpectedly across advancing years.",
            specs = listOf(
                NodeSpec(1, "دوامة اليشم في البحيرة", "Jade Whirlpool in the Mist",
                    "عند حافة بحيرة لا تصلها مراكب الصيد ينحسر الماء فجأة عن سلم حجري مرصوف بالمرجان البارد، وتتصاعد من أسفله رائحة لوتس لم ينبت في عالم الفانين منذ عصور.",
                    "At the edge of a mist-bound lake untouched by fishermen, water suddenly parts around coral-inlaid steps. Rising from below drifts the scent of pale lotus unseen in the mortal realm for ages.",
                    choices = listOf(
                        ch("xg1_a", "النزول إلى السلم قبل انغلاق المدّ", "Descend the jade stairs before the tide closes",
                            "تدخل الممر المطوي بسلام.", "You slip cleanly inside the folded passage.",
                            fx = StoryEffects(spiritStonesDelta = 1, smartsDelta = 2)),
                        ch("xg1_b", "فحص الأعشاب الطافية على الحافة أولاً", "Harvest luminous herbs clinging to the water edge first",
                            "تجمع بتلات نادرة تزيد مناعتك الروحية.", "You gather luminous petals along the threshold.",
                            fx = StoryEffects(grantResourceId = "res_sunken_moon_drop", healthDelta = 3))
                    )
                ),
                NodeSpec(2, "حديقة الزجاج المائي", "Garden of Crystal Reeds",
                    "تفتح البوابة على قاعة هائلة ذات سماء زرقاء مصطنعة تتدلى منها فوانيس لؤلؤية، وبين برك الماء الصافي تنمو أعشاب نادرة تتمايل دون ريح.",
                    "The gate opens into an expansive cavern beneath a luminous sky-dome hung with pearl lanterns. Beside mirror-still pools sway spirit herbs rippling in a windless air.",
                    choices = listOf(
                        ch("xg2_a", "جني الأعشاب بيد خبيرة دون إتلاف الجذور", "Harvest the spirit herbs carefully by the root",
                            "تجمع مورداً عشبياً خالصاً وترتفع نقاوتك.", "You gather intact spirit flora and purify your Qi.",
                            reqTalentId = "HERB_HAND", fx = StoryEffects(grantResourceId = "res_midnight_lily_petal", dantianPurityDelta = 6)),
                        ch("xg2_b", "التأمل قرب البركة لاقتباس نقائها", "Meditate beside the cold lotus pool",
                            "يهدأ الدانتيان وتتحسن دقة التشي.", "Your Dantian settles and Qi control improves.",
                            fx = StoryEffects(dantianPurityDelta = 5, dantianStabilityDelta = 5))
                    )
                ),
                NodeSpec(3, "العمود الحجري للأختام", "Stele of Nine Seals",
                    "وسط الساحة ينتصب نصب يشم محفور بخطوط تشي متقاطعة تمثل دورة الأنهار والينابيع في كهف الخالد. من يفك شيفرته يدرك كيف صمد هذا المكان ألف عام تحت الماء.",
                    "In the courtyard rises a tall jade stele etched with interlocking water-and-moon circuits explaining how this grotto resisted crushing depths for a thousand years.",
                    choices = listOf(
                        ch("xg3_a", "تتبع الخريطة الفلكية بنظرة فطنة", "Decode the formation's star-water geometry",
                            "تكشف مسار الخزان السري وتنمو بصيرتك.", "You uncover the hidden treasury path.",
                            minSmarts = 55, fx = StoryEffects(comprehensionDelta = 5, addFlags = listOf("XG_DECODED_STELE"))),
                        ch("xg3_b", "موازنة التنفس مع دوائر النصب", "Match your breathing cadence to the stele's pulse",
                            "يرتفع تقدم الزراعة وتصفو النفس.", "Cultivation progress advances calmly.",
                            fx = StoryEffects(cultivationProgressDelta = 8, qiDelta = 3))
                    )
                ),
                NodeSpec(4, "ممر الأصداء الصامتة", "Corridor of Silent Echoes",
                    "خلف القاعة يمتد ممر رخامي حُفرت في جدرانه ظلال مزارعين قدماء ماتوا أثناء بحثهم عن حبة الخلود. تلاحظ وميض فخّ صوتي يشتعل عند كل خطوة سريعة.",
                    "Beyond the hall stretches a marble corridor engraved with silhouettes of old seekers who fell chasing longevity pills. Acoustic trip-sigils shimmer along the floor tiles whenever footsteps hurry.",
                    choices = listOf(
                        ch("xg4_a", "الاعتماد على حاسة الخطر لتفادي البلاطات الملغومة", "Weave past acoustic traps using Danger Sense",
                            "تعبر الممر دون صوت وتجد مخبأً جانبياً!", "You cross silently and spot a hidden alcove!",
                            reqTalentId = "DANGER_SENSE", fx = StoryEffects(silverDelta = 75, spiritStonesDelta = 2)),
                        ch("xg4_b", "السير ببطء وحذر متعمد مع إطفاء مصباحك", "Advance slowly in darkness keeping steps measured",
                            "تعبر بسلام مع كسب انضباط وحذر.", "You pass safely through deliberate patience.",
                            fx = StoryEffects(smartsDelta = 3, dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(5, "مختبر الكيميائي المغمور", "Submerged Alchemist Workshop",
                    "تصل إلى غرفة نحاسية ذات فرن يطفو فوق بركة زئبق ساخن لا يزال يشتعل بلهب أزرق باهت. بجانب الفرن قارورتان: واحدة فضية وأخرى بختم عظمي أسود.",
                    "You enter a bronze alchemy chamber where an eight-legged cauldron floats above warm mercury still burning with pale blue fire. Two vials rest beside it—one silver, one bound in dark bone.",
                    choices = listOf(
                        ch("xg5_a", "فحص القارورة الفضية وتقطير خلاصتها", "Inspect and refine the silver elixir vial",
                            "تصفو مساراتك ويزداد نقاء الدانتيان!", "Your meridians clarify and Dantian purity rises!",
                            minComprehension = 22, fx = StoryEffects(dantianPurityDelta = 7, dantianImpuritiesDelta = -5, healthDelta = 5)),
                        ch("xg5_b", "أخذ اللفيفة المربوطة بجانب الفرن الأسود", "Retrieve the dark scroll tucked beside the cauldron",
                            "تضيف جزءاً مفقوداً لمخطوطاتك.", "Adds a rare missing manual fragment.",
                            fx = StoryEffects(addFragmentManualId = "manual_spirit_dew_pill", addFragmentPart = 3, hiddenRepDelta = 6))
                    )
                ),
                NodeSpec(6, "حارس الأرشيف المائي", "Warden of the Sunken Archive",
                    "عند باب المكتبة الحجرية يتجسد حارس وهمي من ضباب كثيف وبقايا نية سلفٍ قديم لم يغادر موقعه منذ قرون، ويرفع رمحاً متبلوراً لاختبار جدارة الداخلين.",
                    "At the stone archive door, condensed mist and lingering ancestral will coalesce into a crystalline warden raising an ancient halberd to test intruders.",
                    choices = listOf(
                        ch("xg6_a", "مبارزة الحارس وإثبات جدارتك بالسلاح", "Duel the archive warden to earn passage",
                            "يهتز الضباب وينفتح باب المخطوطات بعد النزال!", "The mist parts after combat, opening the vault!",
                            fx = StoryEffects(jianghuRepDelta = 8, spiritStonesDelta = 2, triggerCombatEncounterId = "enc_archive_warden_echo")),
                        ch("xg6_b", "توجيه تحية المريد وإظهار الجذر الروحي", "Offer an elder sect salute and resonate your Root",
                            "يتراجع الحارس احتراماً للانضباط القديم.", "The warden lowers its weapon before your resonance.",
                            reqRootEls = listOf("WATER", "ICE", "WOOD", "LIFE"), fx = StoryEffects(comprehensionDelta = 6, spiritStonesDelta = 2))
                    )
                ),
                NodeSpec(7, "مكتبة الألواح اليشمية", "Vault of Jade Slips",
                    "داخل الخزانة مئات الألواح المنهارة، لكن ثلاثاً منها ما زالت تحتفظ ببريقها الأزرق الصافي. تروي كيف فشل سيد الكهف نفسه في اختراق مرتبته الأخيرة بسبب التعجل.",
                    "Inside the archive lie hundreds of crumbled jade slips, yet three still glow clear azure. They confess how even the grotto's immortal master stumbled at his final breakthrough through haste.",
                    choices = listOf(
                        ch("xg7_a", "نسخ شروحات تنقية الروح والدانتيان", "Study the master's notes on Dantian & Soul poise",
                            "تزداد معرفتك ويستقر تطورك!", "Deepens both comprehension and soul awareness!",
                            fx = StoryEffects(comprehensionDelta = 7, soulProgressDelta = 6, unlockSoulCultivation = true)),
                        ch("xg7_b", "البحث عن وصفة حبة نقاء الجسد", "Retrieve the preserved clarity pill script",
                            "تجني شظايا وفضة من الخزانة.", "Recovers manual pieces and old jade coins.",
                            fx = StoryEffects(silverDelta = 95, addFragmentManualId = "manual_body_clarity_pill", addFragmentPart = 2))
                    )
                ),
                NodeSpec(8, "غرفة النجم المنعكس", "Mirror-Well of Sunken Stars",
                    "بئر مائي عميق يعكس سماءً ليلية لا علاقة لها بالساعة الحقيقية في الخارج. تشير النجوم المنعكسة نحو موضع نجم مصيرك كأنها تعيد وزن اختيارات حياتك.",
                    "A deep well mirrors a midnight sky wholly different from the daylight above. Reflected constellations shift around your Fate Star as if re-weighing every decision of your life.",
                    choices = listOf(
                        ch("xg8_a", "تأمل انعكاس نجم المصير بصمت تام", "Contemplate your Fate Star in stillness",
                            "يرتفع صفاء الروح وتُحل عقدة داخلية.", "Soul integrity steadies and insight rises.",
                            fx = StoryEffects(soulEnergyDelta = 8, soulProgressDelta = 6, karmaDelta = 6)),
                        ch("xg8_b", "جمع قطرة من ماء البئر الفضائي", "Draw a drop of star-lit spring water",
                            "تربح مورداً كونياً نادراً.", "Gains a rare celestial water catalyst.",
                            fx = StoryEffects(grantResourceId = "res_unformed_sea_drop"))
                    )
                ),
                NodeSpec(9, "انهيار السقف البلوري", "Fracture of the Crystal Vault",
                    "بعد قرون من السبات تبدأ المصفوفة الداعمة للكهف بالتصدع، وتتساقط قطع البلور إلى البحيرة السفلية بينما ينادي بريق خافت من التمثال الأوسط.",
                    "Stirred after centuries of slumber, the grotto's supporting arrays begin fracturing. Shards of blue crystal plunge into the dark pool as a faint beam calls from the central statue.",
                    choices = listOf(
                        ch("xg9_a", "الاندفاع لاستخلاص قلب الجدار المضيء قبل الانغلاق", "Dash to pull the luminous core before collapse",
                            "تحوز كنزاً روحياً ثميناً بسرعة خاطر.", "You seize a rich spiritual haul before the fall.",
                            minHealth = 60, fx = StoryEffects(spiritStonesDelta = 3, silverDelta = 80)),
                        ch("xg9_b", "مساعدة رفيق تائه علِق قرب المخرج", "Guide a trapped explorer safely toward the stairs",
                            "تُخلّد شهامتك وتنال حليفاً ممتناً.", "You save a fellow wanderer and gain enduring goodwill.",
                            fx = StoryEffects(karmaDelta = 10, jianghuRepDelta = 8, addAllyName = "سليل الممر الغارق"))
                    )
                ),
                NodeSpec(10, "إرث الخالد الصامت", "Testament of the Quiet Immortal",
                    "عند المذبح الأخير تنفتح يد التمثال الحجري لتسلمك خاتماً يشمياً محفوراً بشعار غيمة غارقة. في تلك اللحظة تدرك أن الكهف لم يكن فخاً بل رسالة إلى جيل لم يفقد صبره.",
                    "At the final altar, the statue's stone palm opens to yield a jade ring etched with a sinking cloud. You realize the grotto was never a tomb-trap, but a letter left for one who kept patience.",
                    choices = listOf(
                        ch("xg10_a", "قبول الخاتم واحترام وصية الخالد", "Accept the ring and honor the quiet testament",
                            "ترتقي زراعتك وتُفتح أبواب الوعي العميق.", "Cultivation surges and deeper perception blooms.",
                            fx = StoryEffects(cultivationProgressDelta = 15, comprehensionDelta = 5, righteousRepDelta = 8))
                    )
                ),
                NodeSpec(11, "الصعود مع غروب البحيرة", "Surfacing at Lake Dusk",
                    "تخرج إلى ضفاف البحيرة بينما تغوص الدوامة ببطء خلفك حتى تغدو صفحة الماء مرآة لا يقطعها أثر. تبقى في صدرك هالة باردة صافية تذكرك بأن في هذا العالم أسراراً أعمق من طموح الطوائف.",
                    "You step back onto the shore as the jade whirlpool sinks silently until the lake becomes a seamless mirror once more. Inside your chest lingers a calm cool clarity reminding you how much deeper this world runs than sect rivalries.",
                    choices = listOf(
                        ch("xg11_a", "مواصلة السير بلقب «مستكشف الكهف الخالد»", "Carry the grotto legacy onward",
                            "تنال لقباً مهيباً وأحجاراً روحية وسمعة خفية!", "Earns 'Grotto Sovereign' title, Spirit Stones, and hidden fame!",
                            fx = StoryEffects(spiritStonesDelta = 4, hiddenRepDelta = 12, addTitleId = "title_grotto_finder", addTitleAr = "مستكشف الكهف الخالد", addTitleEn = "Immortal Grotto Seeker", worldMemoryTag = "ارتياد كهف الخالد الغارق والعودة بإرثه الصافي"))
                    )
                )
            )
        ),

        // 3. Nine-Fold Dao Heart Mirror (11 nodes)
        buildArc(
            arcId = "XIANXIA_DAO_HEART_MIRROR",
            backgroundId = null,
            titleAr = "مرآة قلب الداو ذات التسع طيات",
            titleEn = "Nine-Fold Dao Heart Mirror",
            hintAr = "اختبار باطني صامت يطرق حياة المزارع عندما تتراكم قراراته في مفترق العمر.",
            hintEn = "A silent inner crucible that crosses the cultivator's path as choices accumulate across the years.",
            specs = listOf(
                NodeSpec(1, "الدير المهجور في غابة الخيزران", "Abandoned Abbey in Bamboo Mist",
                    "في مساءٍ لا يسمع فيه صياح طائر تعثر على فناء خيزران صامت يتوسطه حوض ماءٍ لا يعكس السماء، بل يعكس وجوهاً من سنواتك الماضية لم تعد تذكر ملامحها بدقة.",
                    "On an unnaturally hushed evening you stumble into a bamboo abbey where a stone basin reflects not the sky, but half-forgotten faces from your earlier years.",
                    choices = listOf(
                        ch("xd1_a", "الجلوس على الدكة الخشبية ومواجهة الانعكاس", "Sit calmly and gaze into the basin",
                            "تستقر أنفاسك ويبدأ امتحان قلب الداو.", "Your breath steadies as the inner crucible opens.",
                            fx = StoryEffects(soulProgressDelta = 4, comprehensionDelta = 3)),
                        ch("xd1_b", "تحصين محيط الفناء والتأكد من خلوه من العدو", "Sweep the bamboo perimeter before sitting",
                            "يكشف تفحصك نقشاً تحذيرياً عند البوابة.", "Inspection uncovers a subtle warning seal at the gate.",
                            fx = StoryEffects(smartsDelta = 4))
                    )
                ),
                NodeSpec(2, "الطية الأولى: الندم الصامت", "First Fold: Silent Regret",
                    "يتحول سطح الماء إلى ضباب رمادي يعيد أمام عينيك قراراتٍ مضت وفرصاً ضاعت في السنوات السالفة، ويسألك صدى داخلي: لو تكرر اليوم، هل كنتَ ستبيع مبادئك لأجل التقدّم السريع؟",
                    "The water turns silver-gray, replaying old crossroads and missed seasons while an inward whisper asks whether you would trade principle for faster cultivation.",
                    choices = listOf(
                        ch("xd2_a", "الاعتراف بالأخطاء دون جلد الذات", "Acknowledge past faults without losing resolve",
                            "تتعافى طاقة الدانتيان من التوتر الخفي.", "Hidden tension clears from your Dantian.",
                            fx = StoryEffects(dantianStabilityDelta = 6, karmaDelta = 5)),
                        ch("xd2_b", "التشبث بطموحك مهما كان الثمن", "Stand firm by ambition without apology",
                            "تشتد الحدة القتالية لكن تزداد الشوائب قليلاً.", "Fierce resolve sharpens, though slight agitation lingers.",
                            fx = StoryEffects(qiDelta = 4, dantianStabilityDelta = -2, demonicRepDelta = 4))
                    )
                ),
                NodeSpec(3, "الطية الثانية: همس الطرق المختصرة", "Second Fold: Whisper of Shortcuts",
                    "يظهر أمامك تمثال مظلم يمد كفّه بكتيب أحمر ملوث بتشي دخيل يعدك برفعة فورية إذا سمحت بمرور التلوث إلى قلب الدانتيان.",
                    "A shadowed figure extends a crimson manual radiating tainted Qi, promising rapid leaps in realm if you welcome contamination into your core.",
                    choices = listOf(
                        ch("xd3_a", "رفض الكتاب الملوث وتطهير النية", "Reject the tainted shortcut and steady your core",
                            "يرتفع نقاء الدانتيان وتتراجع الشوائب.", "Purity rises and impurities shrink.",
                            fx = StoryEffects(dantianPurityDelta = 8, dantianImpuritiesDelta = -6, righteousRepDelta = 6)),
                        ch("xd3_b", "دراسة هوامشه فقط لكشف حيل المدارس المظلمة", "Study its margins clinically without absorbing it",
                            "تكسب فهماً عن أساليب الخصوم المظلمة.", "Gains cold insight into dark secret methods.",
                            minSmarts = 60, fx = StoryEffects(comprehensionDelta = 5, smartsDelta = 3))
                    )
                ),
                NodeSpec(4, "الطية الثالثة: شبح المسارات المسدودة", "Third Fold: Wraith of Blocked Channels",
                    "فجأة ينبثق طيف رمادي بارد من البئر ليختبر صلابة روحك وعقلك، محاولاً إرباك خطواتك وسحب طاقتك الحيوية في ظلام الخيزران.",
                    "A pale gray wraith rises from the basin to test your spiritual anchor, twisting shadows across the bamboo stalks to rattle your concentration.",
                    choices = listOf(
                        ch("xd4_a", "مقاتلة الطيف وجهاً لوجه لطرد الوهم", "Strike the wraith down to break the illusion",
                            "تثبت قلبك وتطرد الطيف في معركة حاسمة!", "You banish the wraith in a crisp spiritual clash!",
                            fx = StoryEffects(soulProgressDelta = 7, jianghuRepDelta = 6, triggerCombatEncounterId = "enc_ghost_wraith")),
                        ch("xd4_b", "الارتكاز على الذاكرة الراسخة وحفظ التوازن", "Anchor mind with Steadfast Memory until mist fades",
                            "يتبدد الطيف أمام صفاء وعيك.", "The wraith dissolves before unbroken focus.",
                            reqTalentId = "STEADFAST_MEMORY", fx = StoryEffects(soulProgressDelta = 8, comprehensionDelta = 5))
                    )
                ),
                NodeSpec(5, "الطية الرابعة: ميزان الكارما", "Fourth Fold: Scales of Karma",
                    "تهبط بين أوراق الخيزران ورقتان نحاسيتان: إحداهما تثقلها الديون والخصومات، والأخرى تلمع بالوعود الموفاة. كل اختيار سابق في حياتك يبدو الآن مثل نقش على ميزان السماء.",
                    "Two bronze plates hover above the basin—one weighed by grudges and unpaid debts, the other bright with kept oaths. Every past choice now reads like weights upon Heaven's scale.",
                    choices = listOf(
                        ch("xd5_a", "تعهد بموازنة أفعالك القادمة ومساعدة الضعفاء", "Vow measured justice in coming seasons",
                            "ترتفع الكارما ويصفو إيقاع القلب.", "Karma rises and inner rhythm calms.",
                            fx = StoryEffects(karmaDelta = 10, localRepDelta = 6)),
                        ch("xd5_b", "التركيز على إكمال نقصك الشخصي أولاً", "Commit first to sharpening your own strength",
                            "تكسب عزماً عملياً وثباتاً في الجسد.", "Sharpens practical focus and stamina.",
                            fx = StoryEffects(healthDelta = 4, smartsDelta = 3))
                    )
                ),
                NodeSpec(6, "الطية الخامسة: بستان الصمت", "Fifth Fold: Grove of Still Breath",
                    "يتحول الفناء إلى سكون تام حيث يسقط الندى على حجر بارد بنغمة منتظمة تشفي الجروح الخفية وتخفف ضغط التشي المتراكم.",
                    "The courtyard widens into a crystal silence where morning dew drops in steady intervals, soothing old meridian strain and loosening stagnant Qi.",
                    choices = listOf(
                        ch("xd6_a", "التنفس مع إيقاع الندى لتصفية خطوط الطول", "Synchronize breath with falling dew",
                            "انتعاش كامل في الصحة وصفاء الدانتيان.", "Health and Dantian clarity restore cleanly.",
                            fx = StoryEffects(healthDelta = 8, dantianPurityDelta = 6, dantianImpuritiesDelta = -5)),
                        ch("xd6_b", "تقطير ندى الجذر النقي في قارورة", "Gather the pure dew into a sealed flask",
                            "تحوز مورداً نادراً من ندى الورقة الأخيرة.", "Collects a rare Last Leaf Dew reagent.",
                            fx = StoryEffects(grantResourceId = "res_last_leaf_dew"))
                    )
                ),
                NodeSpec(7, "الطية السادسة: مرآة القمر الهادئ", "Sixth Fold: Mirror of Silent Moon",
                    "يسقط ضوء قمر أبيض عبر سقف الدير المكسور مباشرة على لوح حجر صقيل، فيظهر فيه انعكاس روحك بحجم نواة مشعة تنتظر أن تُغذى بالفهم لا بالغضب.",
                    "Silver moonlight pierces the broken eaves onto polished stone, revealing your soul-core as a luminous seed strengthened by comprehension rather than wrath.",
                    choices = listOf(
                        ch("xd7_a", "تغذية نواة الروح بالتأمل العميق", "Nourish the soul seed through quiet meditation",
                            "تتقدم مرتبة الروح وتتوسع طاقتها!", "Soul progress and energy surge!",
                            fx = StoryEffects(soulProgressDelta = 10, soulEnergyDelta = 8, unlockSoulCultivation = true)),
                        ch("xd7_b", "حفظ سرعة البديهة لاستيعاب الفنون", "Channel the stillness into technique mastery",
                            "ارتفاع ملموس في الفهم والذكاء.", "Boosts comprehension and intellect.",
                            fx = StoryEffects(comprehensionDelta = 6, smartsDelta = 4))
                    )
                ),
                NodeSpec(8, "الطية السابعة: لقاء العارف العجوز", "Seventh Fold: The Blind Sweeper",
                    "تلتقي عند الرواق برجل مسن يكنس أوراق الخيزران بمكنسة مهترئة. لا يسألك عن طائفتك ولا رتبتك، بل عن آخر مرة توقفت فيها عن الركض لتسمع صوت قلبك.",
                    "Under the eaves an old sweeper clears bamboo leaves with a worn broom. He asks neither your sect nor your realm—only when you last stopped running long enough to hear your own heart.",
                    choices = listOf(
                        ch("xd8_a", "الجلوس ومجالسته بشاي مرّ والإنصات", "Share bitter tea and listen patiently",
                            "يترك لك نصيحة ذهبية تفتح آفاق الاستيعاب.", "He imparts rare wisdom that expands your insight.",
                            fx = StoryEffects(comprehensionDelta = 7, karmaDelta = 6, addNoteAr = "حكمة الدير: السكون قبل الصاعقة نصف الانتصار.")),
                        ch("xd8_b", "إهداؤه قطعة فضة مقابل مخطوطة الترتيب", "Gift silver coins for his worn notebook",
                            "تحصل على جزء قديم من مخطوطة الختم.", "Gains a piece of the Ancestral Soul Seal script.",
                            minSilver = 40, fx = StoryEffects(silverDelta = -40, addFragmentManualId = "manual_ancestral_seal", addFragmentPart = 2))
                    )
                ),
                NodeSpec(9, "الطية الثامنة: صدع الدانتيان", "Eighth Fold: Crucible of Purity",
                    "قبل نهاية الاختبار ترتجف الطاقة داخل الدانتيان بقوة لتفرز ما تبقى من شوائب الأحقاد والخوف. هذه هي اللحظة التي يسقط فيها الضعفاء في انحراف التشي.",
                    "Near the trial's end, internal energy swells inside your Dantian, forcing lingering impurities and doubts to the surface—the precise moment where impatient disciples fall into Qi Deviation.",
                    choices = listOf(
                        ch("xd9_a", "تثبيت القلب وكبح الفيضان بالهدوء", "Hold steady and drain impurities cleanly",
                            "ينجو الدانتيان أنقى وأصلب من ذي قبل!", "Dantian emerges purer and far steadier!",
                            minComprehension = 25, fx = StoryEffects(dantianStabilityDelta = 10, dantianPurityDelta = 8, dantianImpuritiesDelta = -10)),
                        ch("xd9_b", "تحويل الفائض نحو الجسد لاختبار التحمل", "Redirect excess pressure through physical frame",
                            "تنجو بألم طفيف لكن يشتد عودك.", "You endure minor soreness for tempered stamina.",
                            fx = StoryEffects(healthDelta = 4, dantianStabilityDelta = 4, spiritStonesDelta = 1))
                    )
                ),
                NodeSpec(10, "الطية التاسعة: المرآة الصافية", "Ninth Fold: The Unclouded Glass",
                    "عند النظر في الحوض للمرة الأخيرة لا ترى أطيافاً ولا تهديداً، بل صفحة ماء صافية تعكس السماء كلها كما هي. تنحني أوراق الخيزران في هدوء عجيب.",
                    "Gazing into the basin a final time reveals neither phantoms nor regrets—only clear water mirroring the entire sky without distortion.",
                    choices = listOf(
                        ch("xd10_a", "إتمام طيّات قلب الداو التسع بثبات", "Complete the Nine-Fold Dao Heart Crucible",
                            "تتضاعف قدرتك على مقاومة الانحراف والاختراقات القادمة!", "Deep resilience against deviation and sharper insight!",
                            fx = StoryEffects(cultivationProgressDelta = 16, soulProgressDelta = 8, comprehensionDelta = 6))
                    )
                ),
                NodeSpec(11, "الفجر خارج الخيزران", "Dawn Beyond the Bamboo",
                    "تخطو خارج البوابة الخشبية لتجد القمر قد غاب والفجر قد أضاء دروب الجبل من جديد. لا يظهر الدير خلفك عند الالتفات، لكن قلب الداو في صدرك بات مثل مرآة لا تصدأ.",
                    "Stepping past the wooden gate, you find moonlight replaced by clean mountain dawn. Turning back, no abbey stands behind you—yet the Dao Heart inside your chest remains unclouded glass.",
                    choices = listOf(
                        ch("xd11_a", "حفظ العهد والعودة إلى طريقك بلقب خالد", "Return to the realm with an unclouded heart",
                            "تنال لقب «صافي قلب الداو» وأحجاراً روحية وسمعة خالدة!", "Earns 'Unclouded Dao Heart', Spirit Stones, and renown!",
                            fx = StoryEffects(spiritStonesDelta = 4, karmaDelta = 8, addTitleId = "title_dao_heart", addTitleAr = "صافي قلب الداو", addTitleEn = "Unclouded Dao Heart", worldMemoryTag = "اجتياز مرآة قلب الداو ذات التسع طيات بنقاء كامل"))
                    )
                )
            )
        ),

        // 4. Fallen Sovereign's Remnant Sword (11 nodes)
        buildArc(
            arcId = "XIANXIA_SOVEREIGN_REMNANT",
            backgroundId = null,
            titleAr = "صدى نصل السيادة القديم",
            titleEn = "Fallen Sovereign's Remnant Sword",
            hintAr = "نداء أثرٍ قتالي قديم يتردد عبر السنين في ساحات المعارك المنسية.",
            hintEn = "An ancient sword-legacy echoing across forgotten battlefields as years unfold.",
            specs = listOf(
                NodeSpec(1, "وادي السيوف الصدئة", "Valley of Rusted Blades",
                    "على حافة سهل قاحل تغرز آلاف السيوف المكسورة في الأرض الرمادية نحو قلب وادٍ واحد كأنها تنحني أمام مقاتل وحيد صمد منذ آلاف السنين.",
                    "Along a wind-scoured plain, thousands of snapped iron blades lean silently toward one gray canyon as though bowing to a solitary swordsman who fell millennia ago.",
                    choices = listOf(
                        ch("xs1_a", "الهبوط نحو قلب الوادي لقراءة اتجاه النصال", "Descend into the canyon following the leaning blades",
                            "تلتقط إيقاعاً قتالياً مهيباً في الهواء.", "You sense a sovereign sword resonance humming ahead.",
                            fx = StoryEffects(qiDelta = 3, smartsDelta = 2)),
                        ch("xs1_b", "تفقد النقوش عند بوابة الوادي الصخرية", "Examine weathered inscriptions at the canyon mouth",
                            "تتعرف على تاريخ سلالة السيف المنسي.", "Uncovers chronicles of the lost sword dynasty.",
                            fx = StoryEffects(comprehensionDelta = 4, silverDelta = 30))
                    )
                ),
                NodeSpec(2, "تحدي النية السيفية", "Pressure of Sovereign Intent",
                    "كل عشر خطوات في الوادي تزداد نية السيف حدة حتى تشعر بأن نسيم الريح يجرح الوجنتين. لا يدخل هذا المكان إلا من يثبت أمام رهبة النصل.",
                    "Every ten paces down the canyon, residual sword intent sharpens until the breeze itself stings like drawn steel. None pass unless their stance holds firm beneath sovereign pressure.",
                    choices = listOf(
                        ch("xs2_a", "الصمود بوقفة ثابتة وعدم التراجع", "Hold stance firmly against the sword pressure",
                            "تشتد قوتك القتالية وتتفتح نيتك.", "Combat poise and Qi sharpen decisively.",
                            minHealth = 58, fx = StoryEffects(healthDelta = 4, qiDelta = 4)),
                        ch("xs2_b", "مجاراة حدة النصل بموهبة قلب السيف", "Harmonize with the blade intent via Sword Heart",
                            "تنساب النية حولك كأنها تحية حليف!", "The ancient intent parts around you like an ally's salute!",
                            reqTalentId = "SWORD_HEART", fx = StoryEffects(comprehensionDelta = 6, cultivationProgressDelta = 8))
                    )
                ),
                NodeSpec(3, "سندان السماء المكسور", "Shattered Sky Anvil",
                    "في منتصف الوادي يبرز حجر بركاني أسود انشطر نصفين بضربة سيف واحدة. ما زالت الحواف اللامعة تحتوي شظايا معدن سماوي نادر لم يذبه الزمن.",
                    "Halfway through the gorge stands a black volcanic boulder cleaved cleanly in two by a single ancient stroke. Tiny flecks of pre-element star metal still gleam along its glassy cut.",
                    choices = listOf(
                        ch("xs3_a", "استخراج شظية معدن سماوي قبل انهيار الحافة", "Extract a glowing star-metal shard from the cut",
                            "تحوز مورداً نادراً من عصر ما قبل العناصر!", "Acquires a rare Pre-Element Shard!",
                            fx = StoryEffects(grantResourceId = "res_pre_element_shard", smartsDelta = 3)),
                        ch("xs3_b", "تتبع زاوية الضربة السيفية لفهم تقنية السلف", "Trace the cleave angle to grasp the master's technique",
                            "قفزة نوعية في استيعاب السيف!", "Sharp leap in martial comprehension!",
                            fx = StoryEffects(comprehensionDelta = 6, dantianStabilityDelta = 3))
                    )
                ),
                NodeSpec(4, "معسكر المنافسين الطامعين", "Camp of Greedy Contenders",
                    "قرب المنعطف تجد فرقة من المقاتلين الغرباء نصبوا خيامهم محاولين سحب سيفٍ عالق بشباك الحديد. ما إن يلمحوا ظلك حتى تمتد أيديهم نحو المقابض.",
                    "Around a bend, an ambush band of rogue bladesmen has staked iron chains around a lingering spirit hilt. The instant your shadow falls across the rocks, their hands fly to steel.",
                    choices = listOf(
                        ch("xs4_a", "اقتحامهم وتشتيتهم في قتال حاسم", "Charge and scatter the scavengers in battle",
                            "تسترد الأمان في الوادي مع غنيمة قتالية!", "Clears the canyon and claims their silver!",
                            fx = StoryEffects(jianghuRepDelta = 8, silverDelta = 90, triggerCombatEncounterId = "enc_sect_rival")),
                        ch("xs4_b", "خداعهم بإيقاظ صدى الوادي ليفروا ذعراً", "Strike a resonating rock to unleash a false sovereign cry",
                            "يفرون أمام الصدى وتنتزع ما تركوه وراءهم!", "They flee in panic, leaving behind spirit stones!",
                            minSmarts = 58, fx = StoryEffects(spiritStonesDelta = 2, smartsDelta = 4))
                    )
                ),
                NodeSpec(5, "لوح الحركات الثلاث", "Tablet of the Three Strokes",
                    "على جرف مسطح نُحتت ثلاث ضربات سيف متتالية: الأولى لقطع التردد، والثانية لفصل العنصر، والثالثة لضبط الروح في ذروة الصدام.",
                    "Upon a sheer cliff face are carved three sequential sword strokes: the first to sever hesitation, the second to split opposing elements, and the third to lock the spirit in peak clash.",
                    choices = listOf(
                        ch("xs5_a", "محاكاة الضربات الثلاث حتى يتعرق الجسد", "Practice the three forms until sweat cools",
                            "ترتفع مهارات السلاح وتتحسن مرونة الجسد.", "Sharpens weapon cadence and body conditioning.",
                            fx = StoryEffects(qiDelta = 5, cultivationProgressDelta = 10)),
                        ch("xs5_b", "ربط الضربة الثانية بجذرك العنصري", "Bind the second stroke to your Spiritual Root",
                            "توافق روحي يفتح طاقة متجددة.", "Elemental alignment unlocks smooth power.",
                            reqRootEls = listOf("METAL", "FIRE", "LIGHTNING", "WIND", "STARS"), fx = StoryEffects(dantianPurityDelta = 6, comprehensionDelta = 5))
                    )
                ),
                NodeSpec(6, "المستطلع الجريح من طائفة السيف", "Wounded Scout of the Azure Blade",
                    "تجد مبارزاً شاباً مصاباً بجراح نازفة بعد اشتباكه مع وحش الهاوية عند المدخل السفلي؛ لا يزال يقبض على مفتاح يشم منقوش عليه نجمة صغيرة.",
                    "You find a wounded young swordsman bleeding near the lower steps after clashing with a canyon beast; he still clutches a tiny star-carved jade key.",
                    choices = listOf(
                        ch("xs6_a", "تضميد جراحه ومرافقته لنقطة الأمان", "Bind his wounds and escort him clear",
                            "يكافئك بمفتاح اليشم وشرف بين الطوائف الصالحة!", "He gifts the jade key and speaks well of you to righteous sects!",
                            fx = StoryEffects(karmaDelta = 8, righteousRepDelta = 10, addAllyName = "المبارز لين غو", addFlags = listOf("XS_JADE_KEY"))),
                        ch("xs6_b", "تقديم دواء سريع مقابل معلومات عن وحش الهاوية", "Trade bandages for intelligence on the abyss guardian",
                            "تستعد للخطر القادم بفطنة عالية.", "Prepares tactically for the guardian ahead.",
                            fx = StoryEffects(smartsDelta = 4, comprehensionDelta = 3))
                    )
                ),
                NodeSpec(7, "توحيد السيف والخطوط", "Harmonizing Blade and Meridian",
                    "أمام النصب الأخير تتطلب بوابة السيادة تمرير طاقة متصلة من الدانتيان إلى راحة اليد بلا انقطاع حتى يتعرّف الختم على نبض مقاتل حقيقي.",
                    "Before the final sanctuary gate, the Sovereign's seal demands continuous energy flowing smoothly from Dantian to palm so the gate recognizes a true martial vessel.",
                    choices = listOf(
                        ch("xs7_a", "دفع الطاقة عبر خطوط الطول المتناغمة", "Flow energy seamlessly via Harmonious Meridians",
                            "تنفتح البوابة بسلاسة مع مكافأة روحية!", "The gate opens cleanly with surging clarity!",
                            reqMeridianStage = "HARMONIOUS", fx = StoryEffects(cultivationProgressDelta = 12, spiritStonesDelta = 2)),
                        ch("xs7_b", "استعمال المفتاح اليشمي لفتح القفل الجانبي", "Unlock the side mechanism with the star-jade key",
                            "تتجاوز العائق وتدخل الصالة بهدوء.", "You slip cleanly through the side vault.",
                            reqFlag = "XS_JADE_KEY", fx = StoryEffects(spiritStonesDelta = 2, smartsDelta = 4))
                    )
                ),
                NodeSpec(8, "ظل وحش الفراغ الحارس", "Guardian from the Sword Rift",
                    "من شقٍ مظلم خلف السندان ينهض وحش تشي عميق متغذٍّ على بقايا نصل السيادة عبر القرون، ويحاول سحق كل من يقترب من العرش الحجري.",
                    "From a dark rift beside the throne rises a void-fed beast forged by centuries of lingering sword qi, lunging at anyone nearing the sovereign stone.",
                    choices = listOf(
                        ch("xs8_a", "تحدي حارس الشق وكسر حصاره بالقوة", "Confront the rift guardian in mortal combat",
                            "انتصار مدوٍ يثبت جدارتك أمام العرش القديم!", "A thunderous triumph proves your worth!",
                            fx = StoryEffects(jianghuRepDelta = 10, spiritStonesDelta = 3, triggerCombatEncounterId = "enc_void_leviathan")),
                        ch("xs8_b", "قراءة ثغرة التموضع واستنزافه بالذكاء", "Outmaneuver its blind lunge along the broken slabs",
                            "تُنهك الوحش وتنجو بأقل جهد.", "Exhausts the beast tactically with minor strain.",
                            minSmarts = 62, fx = StoryEffects(smartsDelta = 5, hiddenRepDelta = 6))
                    )
                ),
                NodeSpec(9, "النصل المتبقي على العرش", "The Remnant Blade on the Dais",
                    "عند أعلى المنصة يرتفع سيف رمادي ناصع لا يلمع بالذهب، بل بسكينة كاملة. تدرك عند لمس مقبضه أن قوته ليست في الفتك وحده بل في صدق من يحمله.",
                    "Atop the dais stands a plain gray blade radiating neither gold nor bloodlust—only absolute poise. Touching its hilt reveals its edge answers sincerity over arrogance.",
                    choices = listOf(
                        ch("xs9_a", "استيعاب روح التقنية السيفية لا أخذ المعدن", "Absorb the remnant sword-intent rather than forcing the hilt",
                            "تحصل على دفعة قوية في الفهم والزراعة!", "Comprehension and cultivation soar cleanly!",
                            fx = StoryEffects(comprehensionDelta = 8, cultivationProgressDelta = 14, qiDelta = 6)),
                        ch("xs9_b", "انتزاع حجر السيادة المغروس في المقبض", "Draw the sovereign spirit gem set inside the pommel",
                            "تحوز كمية وفيرة من الأحجار الروحية.", "Gains rich spirit stones for long-term growth.",
                            fx = StoryEffects(spiritStonesDelta = 5, silverDelta = 100))
                    )
                ),
                NodeSpec(10, "تحية العشرة آلاف سيف", "Salute of Ten Thousand Blades",
                    "ما إن تحسم قرارك على المنصة حتى تهتز كل السيوف الصدئة في الوادي بصوت واحد يشبه رنين الأجراس، وكأن حقبة قديمة تسلّم الراية لمن استحقها.",
                    "Once your choice settles atop the dais, every rusted blade across the gorge rings together like temple bronze, as if a forgotten era has passed its banner to worthy hands.",
                    choices = listOf(
                        ch("xs10_a", "الانحناء احتراماً لأسلاف الطريق القتالي", "Bow deeply in salute to the fallen sovereigns",
                            "يرسخ عهد السيادة في روحك وتعلو هيبتك.", "Your spirit steadies and stature echoes far.",
                            fx = StoryEffects(soulProgressDelta = 8, jianghuRepDelta = 10, karmaDelta = 6))
                    )
                ),
                NodeSpec(11, "خروج وريث الصدى", "Return of the Sword Echo Heir",
                    "تغادر وادي السيوف الصدئة نحو الأفق الواسع؛ وبات اسمك يُذكر بين المدارس القتالية كمن سمع نداء النصل القديم ولم تنكسر ركبتاه أمامه.",
                    "Walking out of the Valley of Rusted Blades under open sky, your name carries weight among martial halls as one who answered an immortal sword echo without bending.",
                    choices = listOf(
                        ch("xs11_a", "تخليد الرحلة بلقب «وريث صدى السيادة»", "Seal the journey with 'Sovereign Echo Heir'",
                            "تنال لقباً نادراً وأحجاراً روحية وذكرى خالدة في العالم!", "Earns 'Sovereign Echo Heir' title, Spirit Stones, and World Memory!",
                            fx = StoryEffects(spiritStonesDelta = 5, hiddenRepDelta = 12, addTitleId = "title_sovereign_echo", addTitleAr = "وريث صدى السيادة", addTitleEn = "Sovereign Echo Heir", worldMemoryTag = "انتزاع صدى نصل السيادة القديم من وادي السيوف"))
                    )
                )
            )
        )
    )
}
