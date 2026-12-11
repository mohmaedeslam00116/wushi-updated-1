package com.example.data.story

import com.example.data.model.StoryArcDefinition
import com.example.data.model.StoryEffects

internal val specialRootArcs: List<StoryArcDefinition> by lazy {
    listOf(
        // 1. ROOT_YIN_YANG (8 nodes) - «حين يلتقي القطبان»
        buildArc(
            arcId = "ROOT_YIN_YANG",
            backgroundId = null,
            titleAr = "حين يلتقي القطبان (جذر جذب الين واليانغ)",
            titleEn = "When Two Poles Meet (Yin-Yang Attraction)",
            hintAr = "قصة تشكيل جذر جذب الين واليانغ عبر موارد الفجر والشفق وبحيرة القمر.",
            hintEn = "Forge the Yin-Yang Attraction Root via twilight, moon-lake, and ash relics.",
            specs = listOf(
                NodeSpec(1, "خلاف المعبدين", "Quarrel of the Two Shrines",
                    "تشهد عند سفح الجبل نزاعاً بين حارسي معبدين صغيرين: أحدهما يقدّس برد الليل والآخر يمجّد وهج الظهيرة، وكل منهما يخفي أثره.",
                    "At the mountain pass two shrine keepers bicker—one guarding midnight frost, the other solar flame.",
                    present = listOf("حارس الغسق", "حارس الفجر"),
                    choices = listOf(
                        ch("yy1_a", "استمع للطرفين واقترح جدول مراقبة مشترك", "Listen to both and propose a shared twilight watch",
                            "كشفتَ لهم أن اللحظة الفاصلة بين الضوء والظل تحمل توازناً لا يطغى فيه طرف.",
                            "You point out the brief equilibrium shared between dusk and dawn.",
                            fx = StoryEffects(localRepDelta = 4, comprehensionDelta = 2)),
                        ch("yy1_b", "تفحص النقش المكسور بين المعبدين بصمت", "Examine the cracked boundary stele silently",
                            "وجدت خريطة تذكر زهرة تفتح في لحظة الشفقين فقط.",
                            "You spot an inscription naming a bloom that opens only at twilight.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(2, "وادي زهرة الشفقين", "Valley of the Twilight Bloom",
                    "في الفجر البارد ينبثق برعم زهرة الشفقين بين ظل الوادي وأول شعاع للشمس.",
                    "At dawn's razor edge, the Twilight Bloom opens between valley shadow and sunlight.",
                    present = listOf("العجوز سونغ"),
                    choices = listOf(
                        ch("yy2_a", "اقطفها لحظة توازن الضوء والظل بدقة", "Harvest gently during exact twilight balance",
                            "حصلت على «زهرة الشفقين» سليمة التوازن.",
                            "You obtain the balanced Twilight Bloom intact.",
                            fx = StoryEffects(grantResourceId = "res_twilight_flower")),
                        ch("yy2_b", "اعتمد على يد الأعشاب لعزل رحيقها دون ذبول", "Preserve the bloom's dual sap cleanly",
                            "جمعتَ زهرة الشفقين محتفظة بكامل قطبيتها.",
                            "The Twilight Bloom keeps both poles intact inside its petals.",
                            fx = StoryEffects(grantResourceId = "res_twilight_flower", comprehensionDelta = 2))
                    )),
                NodeSpec(3, "بحيرة القمر الغارق", "Sunken Moon Lake",
                    "الملاح لو يحذرك أن البحيرة لا تعكس النور نهاراً، ولا تمنح قطرتها إلا عند انتصاف الليل.",
                    "Ferryman Lu warns that Sunken Moon Lake grants its pure drop only at midnight.",
                    present = listOf("الملاح لو"),
                    choices = listOf(
                        ch("yy3_a", "أبحر ليلاً واملأ القارورة في لحظة السكون", "Row out at midnight and draw one still drop",
                            "نلتَ «قطرة بحيرة القمر الغارق».",
                            "You gather the Sunken Moon Lake Drop.",
                            fx = StoryEffects(grantResourceId = "res_sunken_moon_drop", dantianPurityDelta = 3)),
                        ch("yy3_b", "ساعد الملاح لو في إصلاح مجدافه قبل الإبحار", "Repair Ferryman Lu's oar before rowing",
                            "أرشدك الملاح إلى البقعة الصافية فأخذت القطرة بأمان.",
                            "Lu guides you straight to the clear reflection drop.",
                            fx = StoryEffects(grantResourceId = "res_sunken_moon_drop", localRepDelta = 3))
                    )),
                NodeSpec(4, "البائع الذي لا يعرف قيمة الرماد", "The Unaware Ash Peddler",
                    "في سوق بلدة بعيدة يعرض تاجر بسيط علبة رماد داكن ظنها بقايا بخور قديم، رغم نبض اليانغ الدافئ داخلها.",
                    "In a distant market, a merchant offers dark embers mistaking ancient solar ash for common incense.",
                    present = listOf("تاجر السوق"),
                    choices = listOf(
                        ch("yy4_a", "ادفع سعراً عادلاً واشترِ العلبة بشرف", "Pay a fair price and buy the ash honestly",
                            "نلتَ «رماد شمس مطفأة» ورضي التاجر.",
                            "You obtain Extinguished Sun Ash cleanly.",
                            minSilver = 35L, fx = StoryEffects(silverDelta = -35L, grantResourceId = "res_extinguished_sun_ash", karmaDelta = 2)),
                        ch("yy4_b", "فاوض التاجر مقابل مساعدته في كتابة عقوده", "Trade ledger help for the ash box",
                            "سلّمك التاجر الرماد امتناناً.",
                            "Grateful for your sharp accounting, he parts with the Extinguished Sun Ash.",
                            minSmarts = 42, fx = StoryEffects(grantResourceId = "res_extinguished_sun_ash", merchantRepDelta = 3))
                    )),
                NodeSpec(5, "اختبار التنافر المزدوج", "Trial of Dual Friction",
                    "وضع الموارد الثلاثة معاً يثير تنافراً حاداً بين البرودة المائية ورماد الشمس، ويوشك الوعاء على التشقق.",
                    "Placed beside one another, frost water and solar ash hiss violently inside the bowl.",
                    choices = listOf(
                        ch("yy5_a", "استخدم خطوط الطول أو تدرج التبريد والتدفئة لفصلها", "Separate currents using gradual breath guidance",
                            "خف التوتر إلى دورة متبادلة هادئة.",
                            "Tension yields to a slow alternating cadence.",
                            minComprehension = 24, fx = StoryEffects(dantianStabilityDelta = 5)),
                        ch("yy5_b", "لف الوعاء بالزهرة المزدوجة لامتصاص الفائض", "Buffer the bowl with the Twilight Bloom's petals",
                            "توازنت الحرارة والبرودة مؤقتاً.",
                            "Twilight petals cushion both opposing currents.",
                            reqResourceId = "res_twilight_flower", fx = StoryEffects(dantianStabilityDelta = 3, healthDelta = -2))
                    )),
                NodeSpec(6, "خيار الحفظ أم المخاطرة", "Preservation or Risk",
                    "تظهر فرقة مغامرين تطمع في الوعاء المضيء قرب الفجر.",
                    "A band of treasure seekers spots the glowing bowl near dawn.",
                    choices = listOf(
                        ch("yy6_a", "دافع عن المذبح وثبّت دائرة التناوب", "Stand guard and defend the ritual circle",
                            "حافظت على المكونات دون كسر أي قارورة.",
                            "You keep all three reagents intact.",
                            fx = StoryEffects(jianghuRepDelta = 5, triggerCombatEncounterId = "enc_herb_poacher")),
                        ch("yy6_b", "انسحب بالموارد إلى كهف هادئ مع الملاح لو", "Slip away to a quiet riverbank with Ferryman Lu",
                            "تفاديت القتال لكنك أخّرت التحضير قليلاً.",
                            "You evade confrontation and relocate safely.",
                            fx = StoryEffects(localRepDelta = 2, dantianStabilityDelta = 3))
                    )),
                NodeSpec(7, "موازنة التنفس قبل الصهر", "Balancing Breath Before Fusion",
                    "قبل اللحظة الحاسمة عليك اختيار مبدأ الجذب المتبادل بدلاً من فرض سيطرة قطب واحد على الآخر.",
                    "Before fusion, vow to alternate Yin and Yang rather than forcing one pole to swallow the other.",
                    choices = listOf(
                        ch("yy7_a", "أطلق دورة التبادل الهادئة", "Engage the mutual attraction rhythm",
                            "تحضّرت القنوات لاستقبال الجذر المزدوج النادر.",
                            "Your channels align for the Yin-Yang Attraction Root.",
                            minHealth = 55, fx = StoryEffects(dantianPurityDelta = 4, dantianStabilityDelta = 4))
                    )),
                NodeSpec(8, "تشكّل جذر جذب الين واليانغ", "Forging the Yin-Yang Attraction Root",
                    "تندمج زهرة الشفقين وقطرة القمر ورماد الشمس في دورة واحدة تلتقط الين واليانغ بالتناوب!",
                    "Twilight Bloom, Moon Drop, and Sun Ash weave into a balanced alternating root!",
                    choices = listOf(
                        ch("yy8_forge", "أتمم تشكيل جذر جذب الين واليانغ", "Forge the Yin-Yang Attraction Root",
                            "تشكّل «جذر جذب الين واليانغ» بدرجة سماوية في دانتيانك!",
                            "The Celestial Yin-Yang Attraction Root takes shape!",
                            reqResourceId = "res_twilight_flower",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_YIN_YANG", jianghuRepDelta = 8)),
                        ch("yy8_keep", "احفظ الموارد لوقت آخر", "Preserve reagents for later refinement",
                            "أبقيت الموارد محفوظة دون تعديل جذرك الحالي.",
                            "Reagents remain intact for future crafting.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    ))
            )
        ),

        // 2. ROOT_TAI_CHI (8 nodes) - «الدائرة الناقصة»
        buildArc(
            arcId = "ROOT_TAI_CHI",
            backgroundId = null,
            titleAr = "الدائرة الناقصة (جذر التاي تشي)",
            titleEn = "The Incomplete Circle (Tai Chi Root)",
            hintAr = "رحلة بناء جذر التاي تشي عبر المرصد المهجور وحرير الفجر والليل وغبار محور العالم.",
            hintEn = "Forge the Tai Chi Root through the ruined observatory, dual silk, and axis dust.",
            specs = listOf(
                NodeSpec(1, "خريطة الدائرة المشطورة", "Map of the Halved Circle",
                    "في سوق المخطوطات العتيقة تجد خريطة تحوي دائرة ناعمة ينقصها قوس واحد قرب مرصد حجري مهجور.",
                    "An antique scroll shows a flowing circle missing one crescent near an abandoned observatory.",
                    choices = listOf(
                        ch("tc1_a", "اشترِ الخريطة وتتبع اتجاه المرصد", "Buy the map and trace the observatory",
                            "حددتَ موقع التل المهجور.",
                            "You locate the forgotten hilltop ridge.",
                            fx = StoryEffects(silverDelta = -15L, comprehensionDelta = 2)),
                        ch("tc1_b", "انسخ الهندسة الدائرية بذاكرتك", "Memorize the curved diagram",
                            "تعمق فهمك لعلاقة الحركة بالسكون.",
                            "You grasp how stillness turns into motion.",
                            minSmarts = 40, fx = StoryEffects(comprehensionDelta = 4))
                    )),
                NodeSpec(2, "سؤال الناسك الأعمى", "Question of the Blind Hermit",
                    "عند بوابة المرصد يسألك الناسك: هل السكون عكس الحركة أم أصلها؟",
                    "At the gate a blind hermit asks: is stillness the enemy of motion, or its pivot?",
                    present = listOf("الناسك تشو"),
                    choices = listOf(
                        ch("tc2_a", "أجب: السكون والحركة يتناوبان كالنَفَس الواحد", "Answer: stillness and motion turn into one another",
                            "ابتسم وفتح لك باب الحديقة الحجرية.",
                            "Smiling, he unlatches the stone garden.",
                            fx = StoryEffects(comprehensionDelta = 4, localRepDelta = 3)),
                        ch("tc2_b", "أظهر ذلك بحركة كف بطيئة متصلة", "Demonstrate with an unbroken circular palm",
                            "راقب النسيم من حولك وسمح لك بالعبور.",
                            "Feeling the smooth draft, he invites you inside.",
                            fx = StoryEffects(qiDelta = 3, dantianStabilityDelta = 3))
                    )),
                NodeSpec(3, "المرصد المهجور", "The Ruined Observatory",
                    "في وسط الساحة يستقر «حجر الدائرة التي لا تكتمل» محاطاً برمل ناعم يعكس دورات الرياح.",
                    "At the courtyard center lies the Incomplete Circle Stone ringed by wind-swept sand.",
                    choices = listOf(
                        ch("tc3_a", "ارفع الحجر دون تحطيم الحواف الدائرية", "Lift the stone without chipping its smooth arc",
                            "حصلت على «حجر الدائرة التي لا تكتمل».",
                            "You claim the Incomplete Circle Stone.",
                            fx = StoryEffects(grantResourceId = "res_incomplete_circle_stone"))
                    )),
                NodeSpec(4, "النساجة سونغ وحرير الفجر والليل", "Weaver Song & Dual Silk",
                    "في قرية الحرير تصنع النساجة سونغ خيطاً عند الشروق وآخر عند منتصف الليل؛ لا يثبتان إلا بالتناوب.",
                    "Old Weaver Song spins one thread at dawn and its pair at midnight.",
                    present = listOf("النساجة سونغ"),
                    choices = listOf(
                        ch("tc4_a", "اسهر مع النول حتى منتصف الليل لتسلمها الخيطين", "Watch the loom from dawn through midnight",
                            "نلتَ «خيطين من حرير الفجر والليل».",
                            "You receive the Dawn & Night Silk Threads.",
                            fx = StoryEffects(grantResourceId = "res_dawn_night_silk")),
                        ch("tc4_b", "ادفع أجر الصباغة واحمِ المخزن من اللصوص", "Pay the dye fee and guard the workshop",
                            "شكرتك وأعطتك بكرة الحرير الكاملة.",
                            "Grateful for your guard duty, she hands over the threads.",
                            minSilver = 30L, fx = StoryEffects(silverDelta = -30L, grantResourceId = "res_dawn_night_silk"))
                    )),
                NodeSpec(5, "اختبار إعادة توجيه الدفع", "Trial of Redirection",
                    "تلميذ متعجرف من عائلة محلية يتحداك أن تصمد أمام ضربته دون أن ترد بالاندفاع الغليظ.",
                    "An arrogant disciple challenges you to withstand his strike without brutal counter-force.",
                    choices = listOf(
                        ch("tc5_a", "امتص الضربة بدوران هادئ وحوّل مساره", "Deflect the blow with a soft turning arc",
                            "انزلق الخصم خارج توازنه دون جرح بليغ.",
                            "His momentum carries him cleanly past your shoulder.",
                            minComprehension = 24, fx = StoryEffects(jianghuRepDelta = 6, comprehensionDelta = 4, triggerCombatEncounterId = "enc_clan_rival_lian")),
                        ch("tc5_b", "واجهه بحذر وخذ الملاحظة القتالية", "Hold a patient guard and absorb the shock",
                            "خسرت بعض الأنفاس لكنك فهمت نقطة التحول.",
                            "Bruised slightly, you still grasp the turning pivot.",
                            fx = StoryEffects(healthDelta = -4, comprehensionDelta = 3))
                    )),
                NodeSpec(6, "حجرة العجلة الحجرية", "Chamber of the Stone Axis",
                    "تحت المرصد تدور عجلة حجرية بطيئة دورةً كل قرن؛ ينتظر طلاب القرية تساقط غبار محورها.",
                    "Beneath the observatory turns a great stone wheel shedding fine axis dust.",
                    choices = listOf(
                        ch("tc6_a", "انتظر لحظة السكون بين دورانين لتجميع الغبار", "Catch the dust at the exact pause between turns",
                            "امتلأت الورقة المطوية بغبار أبيض ناعم.",
                            "Clean dust gathers onto your folded silk.",
                            fx = StoryEffects(dantianStabilityDelta = 4))
                    )),
                NodeSpec(7, "غبار محور العالم", "World Axis Dust",
                    "بين يديك الآن موارد الدائرة الناقصة الثلاثة؛ يكفي أن تنسج الخيطين حول الحجر ليهدأ دوران الدانتيان.",
                    "With stone, silk, and World Axis Dust ready, weave the opposing threads around the incomplete arc.",
                    choices = listOf(
                        ch("tc7_a", "اجمع «غبار محور العالم» وأعدَّ الدائرة", "Collect World Axis Dust and prepare the circle",
                            "أصبحت كل لوازم جذر التاي تشي جاهزة.",
                            "All Tai Chi reagents are ready.",
                            fx = StoryEffects(grantResourceId = "res_world_axis_dust", dantianPurityDelta = 4))
                    )),
                NodeSpec(8, "تشكّل جذر التاي تشي", "Forging the Tai Chi Root",
                    "عند التقاء الغبار بالحجر والحرير، تنغلق الدائرة بلا حافة قاسية؛ تدوير الطاقة يصير مستمراً ومتزناً.",
                    "Dust seals the crescent with silk—forming the seamless cycle of the Tai Chi Root!",
                    choices = listOf(
                        ch("tc8_forge", "أتمم تشكيل جذر التاي تشي", "Forge the Tai Chi Root",
                            "تشكّل «جذر التاي تشي» بدرجة سماوية!",
                            "Forged the Celestial Tai Chi Root!",
                            reqResourceId = "res_incomplete_circle_stone",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_TAI_CHI", comprehensionDelta = 6, jianghuRepDelta = 8)),
                        ch("tc8_hold", "احتفظ بالحجر للتأمل فقط", "Keep the stone for calm meditation",
                            "تركت الحجر في جعبتك.",
                            "You preserve the stone untouched.",
                            fx = StoryEffects(dantianStabilityDelta = 3))
                    ))
            )
        ),

        // 3. ROOT_FIVE_ELEMENTS (7 nodes) - «الدورة التي انقطعت»
        buildArc(
            arcId = "ROOT_FIVE_ELEMENTS",
            backgroundId = null,
            titleAr = "الدورة التي انقطعت (عودة العناصر الخمسة)",
            titleEn = "The Severed Cycle (Five Elements Return)",
            hintAr = "مصالحة خمس مدارس منقسمة وجمع موارد الخشب والنار والماء والأرض والمعدن.",
            hintEn = "Reconcile five divided lineages to recover the five elemental treasures.",
            specs = listOf(
                NodeSpec(1, "خمس سلالات متفرقة", "Five Scattered Lineages",
                    "كانت خمس أسر حرفية تصون توازن الوادي معاً قبل أن تفترق لخلاف قديم؛ كل أسرة تحتفظ بتذكار عنصري.",
                    "Five artisan families once tended the valley's balance together before an old feud split their relics.",
                    choices = listOf(
                        ch("fe1_a", "زر كبير نحّاتي الخشب أولاً", "Visit the Wood Carver elder first",
                            "وافق على سماعك إن جمعت شمل البقية.",
                            "He agrees to cooperate if the five lineages meet.",
                            fx = StoryEffects(localRepDelta = 3)),
                        ch("fe1_b", "ابدأ بفحص القناة المائية المسدودة", "Inspect the blocked aqueduct first",
                            "وجدت أين توقف الخشب عن إحياء النار والنبع.",
                            "You trace where the elemental flow first broke.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(2, "عهد الحداد وأمين الماء", "Pact of Smith & Water Keeper",
                    "يرفض حداد النار إقراض جمرته إلا إذا اعتذر أمين الماء عن تبريد فرنه قبل سنوات.",
                    "The Fire Smith refuses to share his ember until the Water Keeper resolves their ancient slight.",
                    present = listOf("الحداد شين", "أمين الماء باي"),
                    choices = listOf(
                        ch("fe2_a", "أصلح القناة بحيث يتسق التبريد دون إطفاء الفرن", "Rebuild the channel so water cools the rim without dousing the kiln",
                            "تصالحا وأثبتّ عملياً أن الماء والخشب والنار تتكامل بالوساطة.",
                            "Both elders nod as water feeds wood without drowning fire.",
                            minComprehension = 20, fx = StoryEffects(karmaDelta = 4, localRepDelta = 5)),
                        ch("fe2_b", "موّل شراء فحم جاف وحجارة عازلة", "Sponsor dry coal and insulating bricks",
                            "هدأ الخلاف بمبادرتك العملية.",
                            "Practical effort mends their cold dispute.",
                            minSilver = 40L, fx = StoryEffects(silverDelta = -40L, merchantRepDelta = 4))
                    )),
                NodeSpec(3, "ثقة البناء الأرضي والصائغ المعدني", "Trust of Earth Mason & Metal Forger",
                    "يتفق صائغ المعدن وبنّاء الأرض على أن الفأس تقطع الحجر، إلا إذا ثُبّتت القاعدة أولاً.",
                    "Earth Mason and Metal Forger test whether you understand generation before restraint.",
                    choices = listOf(
                        ch("fe3_a", "رتّب الدورة بالترتيب الصحيح: خشب ← نار ← أرض ← معدن ← ماء", "Arrange the nourishing order: Wood -> Fire -> Earth -> Metal -> Water",
                            "أثنيت على دورة التوليد الكاملة، فابتسم الشيخان.",
                            "Both elders praise your grasp of the generative cycle.",
                            fx = StoryEffects(comprehensionDelta = 4, jianghuRepDelta = 3)),
                        ch("fe3_b", "ساعدهم في نقل صخرة الأساس", "Help carry the cornerstone cleanly",
                            "احترموا قوتك وتواضعك.",
                            "Your steady strength earns their trust.",
                            minHealth = 60, fx = StoryEffects(healthDelta = 3, localRepDelta = 3))
                    )),
                NodeSpec(4, "تسلم التذكارات الخمسة", "Receiving the Five Relics",
                    "في فجر المصالحة تجلب كل عائلة تذكارها لتستقر الموارد الخمسة أمام الموقد المشترك.",
                    "At dawn of reconciliation, each lineage lays its elemental relic beside the shared hearth.",
                    choices = listOf(
                        ch("fe4_a", "استلم «بذرة الحجر» وبقية تذكارات العناصر الخمسة", "Receive all five elemental treasures",
                            "جمعتَ: بذرة الشجرة في حجر، جمرة الفرن الأول، قطرة النبع، حبيبة قلب الأرض، وشظية المرآة المعدنية!",
                            "Collected all five elemental reagents cleanly!",
                            fx = StoryEffects(
                                grantResourceId = "res_stone_sprout_seed",
                                addFlags = listOf("FE_SUPPORT_READY"),
                                dantianPurityDelta = 4
                            ))
                    )),
                NodeSpec(5, "صياغة الدورة المساعدة", "Harmonizing the Four Supporting Vessels",
                    "تضع الجمرة وقطرة النبع وحبيبة الأرض وشظية المرآة في حلقة خماسية متصلة ببذرة الحجر.",
                    "Arrange ember, spring drop, earth grain, and metal mirror in an unbroken five-point ring.",
                    choices = listOf(
                        ch("fe5_a", "ثبّت الموارد المساعدة الأربعة في الصندوق الخماسي", "Seal the four supporting reagents in sequence",
                            "اكتمل العقد الخماسي بين يديك دون تنافر.",
                            "All four supporting five-element reagents lock into place.",
                            fx = StoryEffects(
                                grantResourceId = "res_first_furnace_ember",
                                grantResourceId2 = "res_submountain_spring_drop",
                                addFlags = listOf("FE_VESSELS_LINKED")
                            ))
                    )),
                NodeSpec(6, "الحلقة الأخيرة للأرض والمعدن", "Earth & Metal Completion",
                    "بقيت خطوة تثبيت «حبيبة قلب الأرض» و«شظية المرآة المعدنية» لتكتمل الحلقة كلها.",
                    "Complete the ring with Earth Heart Grain and Metal Mirror Shard.",
                    choices = listOf(
                        ch("fe6_a", "أتمم تثبيت المعدن والأرض في الدائرة", "Lock Earth and Metal into the five-point hearth",
                            "صارت الدورة الخماسية جاهزة للاختتام.",
                            "All five elemental reagents now hum in unison.",
                            fx = StoryEffects(
                                grantResourceId = "res_earth_heart_grain",
                                grantResourceId2 = "res_metal_mirror_shard",
                                dantianStabilityDelta = 5
                            ))
                    )),
                NodeSpec(7, "تشكّل جذر عودة العناصر الخمسة", "Forging Return of Five Elements Root",
                    "تنمو البذرة داخل الحجر وتنغلق العناصر الخمسة في دورة توليد مستمرة!",
                    "The stone-sprouted seed blooms—linking Wood, Fire, Earth, Metal, and Water into one Supreme Root!",
                    choices = listOf(
                        ch("fe7_forge", "أتمم تشكيل جذر عودة العناصر الخمسة", "Forge the Return of Five Elements Root",
                            "تشكّل «جذر عودة العناصر الخمسة» بنقاء فائق!",
                            "Forged the Supreme Pure Return of Five Elements Root!",
                            reqResourceId = "res_stone_sprout_seed",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_FIVE_ELEMENTS", jianghuRepDelta = 10, comprehensionDelta = 5))
                    ))
            )
        ),

        // 4. ROOT_VIOLET_LIGHTNING (7 nodes) - Example د at Node 05
        buildArc(
            arcId = "ROOT_VIOLET_LIGHTNING",
            backgroundId = null,
            titleAr = "الصاعقة التي لم يسمعها أحد (البرق البنفسجي)",
            titleEn = "The Silent Bolt (Violet Lightning Root)",
            hintAr = "تتبع صاعقة بنفسجية صامتة فوق المرتفع الحديدي لجمع مسمار الرعد وقلب السحابة.",
            hintEn = "Investigate a soundless violet storm ridge to craft the Violet Lightning Root.",
            specs = listOf(
                NodeSpec(1, "وميض بلا رعد", "Flash Without Thunder",
                    "يشاهد أهل القرية ليلاً وميض برق بنفسجي يضرب قمة الجرف دون أن يصدر صوت رعد واحد.",
                    "Villagers watch violet lightning strike a ridge at night without a single clap of thunder.",
                    choices = listOf(
                        ch("vl1_a", "اصعد الجرف عند انقشاع الضباب", "Climb the ridge as the mist clears",
                            "وجدت رمالاً منصهرة تلمع بوهج بنفسجي بارد.",
                            "You find fused violet glass crystals along the ledge.",
                            fx = StoryEffects(comprehensionDelta = 2)),
                        ch("vl1_b", "اسأل راعي الماعز عن توقيت السحب", "Ask the goatherd when the storm recurs",
                            "أخبرك أنها تعود كل ثلاثة أيام عند الفجر.",
                            "He explains the quiet storm gathers every third dawn.",
                            fx = StoryEffects(localRepDelta = 3))
                    )),
                NodeSpec(2, "الحطام الصامت", "The Quiet Wreckage",
                    "المعادن على الجرف لم تصدأ بل زادت صلابتها؛ الكهرباء الروحية مكتومة تحت السطح.",
                    "Metal along the ridge has not rusted—it holds compressed silent charge.",
                    choices = listOf(
                        ch("vl2_a", "لفّ يدك بحرير جاف واختبر المجال", "Test the field carefully with dry silk wrap",
                            "لاحظت مسار التفريغ الطبيعي نحو الشمال.",
                            "You map the natural grounding line cleanly.",
                            minSmarts = 42, fx = StoryEffects(comprehensionDelta = 3)),
                        ch("vl2_b", "راقب طيور الوادي وهي تتجنب القمة", "Observe mountain birds avoiding the ledge",
                            "تجنبتَ صعقة مفاجئة في الوقت المناسب.",
                            "You dodge an unexpected discharge cleanly.",
                            fx = StoryEffects(healthDelta = 2))
                    )),
                NodeSpec(3, "مسمار الرعد الصامت", "Silent Thunder Nail",
                    "تحت شجرة محترقة من الداخل فقط يغوص «مسمار الرعد الصامت» دون خدش واحد.",
                    "Inside a hollow tree gleams the unblemished Silent Thunder Nail.",
                    choices = listOf(
                        ch("vl3_a", "اسحب المسمار بقبضة مستقرة لا ترتجف", "Draw the nail with a calm, grounded grip",
                            "حصلت على «مسمار الرعد الصامت».",
                            "Obtained the Silent Thunder Nail!",
                            minHealth = 60, fx = StoryEffects(grantResourceId = "res_silent_thunder_nail")),
                        ch("vl3_b", "أفرغ شحنة الأرض بعود رطب قبل السحب", "Ground the charge with damp branches first",
                            "نجحتَ في سحب «مسمار الرعد الصامت» بأمان تام.",
                            "Safely grounded, you pull the Silent Thunder Nail free.",
                            fx = StoryEffects(grantResourceId = "res_silent_thunder_nail", dantianStabilityDelta = 3))
                    )),
                NodeSpec(4, "ريشة طائر العاصفة الأعمى", "Blind Stormbird Feather",
                    "في وادي الرياح يترك طائر العاصفة الأعمى ريشة بنفسجية تتحسس نبض الغيوم لا الضوء.",
                    "In Wind Canyon, a blind stormbird sheds a feather tuned to thunder rather than light.",
                    choices = listOf(
                        ch("vl4_a", "اتبع صدى الريح والتقط الريشة الساقطة", "Follow the canyon draft and catch the fallen feather",
                            "نلتَ «ريشة طائر العاصفة الأعمى»!",
                            "Obtained the Blind Stormbird Feather!",
                            fx = StoryEffects(grantResourceId = "res_blind_storm_feather", jianghuRepDelta = 3)),
                        ch("vl4_b", "قدّم حبوب الصنوبر للطائر حتى يسقطها بهدوء", "Offer pine seeds until it drops a plume calmly",
                            "التقطتَ «ريشة طائر العاصفة الأعمى» دون قتال.",
                            "You gather the Blind Stormbird Feather peacefully.",
                            fx = StoryEffects(grantResourceId = "res_blind_storm_feather", karmaDelta = 2))
                    )),
                NodeSpec(5, "توقيت نزول نواة العاصفة (اختبار الاستيعاب والموهبة)", "Timing the Storm Core (Section 10.4 Check)",
                    "وسط الضباب الكثيف لا يسقط «قلب السحابة البنفسجية» إلا لثوانٍ معدودة. إما أن تحسب موجة التفريغ بالاستيعاب وسرعة الفهم، أو تثبّت مسمار الرعد بالترصد الطويل.",
                    "In thick violet fog, the Violet Cloud Core descends only briefly. Time it by sharp comprehension—or anchor the ridge with patience.",
                    choices = listOf(
                        ch("vl5_comp", "احسب تردد السحابة الدقيقة (استيعاب 24+)", "Calculate discharge timing (Comprehension >= 24)",
                            "التقطت «قلب السحابة البنفسجية» قبل تشتته!",
                            "You seize the Violet Cloud Core right at peak condensation!",
                            minComprehension = 24, fx = StoryEffects(grantResourceId = "res_violet_cloud_core", comprehensionDelta = 4)),
                        ch("vl5_tal", "حدس سرعة البديهة (موهبة سرعة الفهم / حاسة الخطر)", "Catch the silent rhythm via Innate Talent",
                            "انتزعت «قلب السحابة البنفسجية» بثبات رائع!",
                            "Your innate intuition catches the Violet Cloud Core cleanly!",
                            reqTalentId = "FAST_COMPREHENSION", fx = StoryEffects(grantResourceId = "res_violet_cloud_core", comprehensionDelta = 3)),
                        ch("vl5_alt", "اغرس مسمار الرعد في الصخر وانتظر تفريغ الموجة التالية", "Plant Silent Thunder Nail to draw the next arc safely",
                            "استقطب المسمارُ الصاعقةَ فجنيتَ «قلب السحابة البنفسجية» بعد عناء طويل.",
                            "The nail draws the strike cleanly, yielding the Violet Cloud Core.",
                            reqResourceId = "res_silent_thunder_nail", fx = StoryEffects(grantResourceId = "res_violet_cloud_core", healthDelta = -4))
                    )),
                NodeSpec(6, "تهدئة الشحنة الحادة", "Calming the Sharp Charge",
                    "يحذرك الحداد لو من أن الشحنة البنفسجية قد تجرح القنوات الضيقة إن لم تُخفّض حدتها أولاً.",
                    "Blacksmith Lu warns that unbridled violet bolts fray narrow channels.",
                    choices = listOf(
                        ch("vl6_a", "أدر الشحنة عبر قمع الماء والمعدن أولاً", "Step down the voltage through water and iron",
                            "هدأ النبض البنفسجي واستقر.",
                            "The fierce arc softens into a disciplined pulse.",
                            fx = StoryEffects(dantianStabilityDelta = 5, qiDelta = 4))
                    )),
                NodeSpec(7, "تشكّل جذر البرق البنفسجي", "Forging the Violet Lightning Root",
                    "تلتقي نواة السحابة بالمسمار والريشة في وميض بنفسجي صامت — سريع ومكثف!",
                    "Core, nail, and storm feather fuse in soundless violet brilliance!",
                    choices = listOf(
                        ch("vl7_forge", "أتمم تشكيل جذر البرق البنفسجي", "Forge the Violet Lightning Root",
                            "تشكّل «جذر البرق البنفسجي» النقي في دانتيانك!",
                            "Forged the Pure Violet Lightning Root!",
                            reqResourceId = "res_violet_cloud_core",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_VIOLET_LIGHTNING", jianghuRepDelta = 7, qiDelta = 6))
                    ))
            )
        ),

        // 5. ROOT_LUNAR_FROST (7 nodes) - «البحيرة التي نسيت الصيف»
        buildArc(
            arcId = "ROOT_LUNAR_FROST",
            backgroundId = null,
            titleAr = "البحيرة التي نسيت الصيف (الصقيع القمري)",
            titleEn = "The Lake That Forgot Summer (Lunar Frost)",
            hintAr = "اكشف لغز برودة القرية الصيفية واجمع مرآة الثلج وزنبق الليل ونواة البحيرة.",
            hintEn = "Investigate an unseasonal chill to forge the Lunar Frost Root.",
            specs = listOf(
                NodeSpec(1, "ندى متجمّد في عزّ الصيف", "Midsummer Frost",
                    "في منتصف الصيف تنخفض حرارة قرية هادئة ليلاً، وتغطي طبقة جليد رقيقة حواف الآبار.",
                    "In midsummer heat, one quiet hamlet freezes over each midnight.",
                    choices = listOf(
                        ch("lf1_a", "تتبع الهواء البارد شمالاً نحو الغابة", "Trace the night draft north into the woods",
                            "عثرت على خريطة قديمة تشير لبحيرة محذوفة.",
                            "You uncover an old map showing an erased alpine lake.",
                            fx = StoryEffects(comprehensionDelta = 2)),
                        ch("lf1_b", "وزّع البطاطين على كبار القرية أولاً", "Deliver warm blankets to village elders first",
                            "أعطاك المختار فانوساً مقاوماً للبرد.",
                            "The elder gifts you a windproof oil lantern.",
                            fx = StoryEffects(karmaDelta = 3, localRepDelta = 4))
                    )),
                NodeSpec(2, "مرآة الثلج الأسود", "Black Snow Mirror",
                    "في كوخ صياد مهجور تجد «مرآة الثلج الأسود» التي تعكس التيارات الباردة الخفية.",
                    "Inside a frost-rimed hunter cabin rests the Black Snow Mirror.",
                    choices = listOf(
                        ch("lf2_a", "خذ المرآة واقرأ انعكاسها عند الغروب", "Take the mirror and read its dusk reflection",
                            "حصلت على «مرآة الثلج الأسود»!",
                            "Obtained the Black Snow Mirror!",
                            fx = StoryEffects(grantResourceId = "res_black_snow_mirror"))
                    )),
                NodeSpec(3, "كبح الهروب المندفع", "Restraining the Rush",
                    "البرد حول الوادي يربك أنفاس المتسرعين؛ استقرارك البدني هو حصنك.",
                    "Subzero drafts punish breathless haste.",
                    choices = listOf(
                        ch("lf3_a", "تماسك بالدفء الداخلي والتحكم الجسدي", "Steady your chest with controlled warmth",
                            "تقدمت دون قضمة صقيع.",
                            "You advance unharmed through the cold gale.",
                            minHealth = 58, fx = StoryEffects(healthDelta = 2, dantianStabilityDelta = 3)),
                        ch("lf3_b", "استعمل عشبة دافئة وصوفاً جافاً", "Use warming herbs and wool wraps",
                            "تجاوزت الوادي بأمان.",
                            "You cross the frost gap safely.",
                            fx = StoryEffects(silverDelta = -20L, dantianStabilityDelta = 2))
                    )),
                NodeSpec(4, "بتلة زنبق منتصف الليل", "Midnight Lily Petal",
                    "عند حافة البركة الجليدية يتفتح زنبق أزرق مع اكتمال القمر؛ لمسة غليظة تكسر بتلته.",
                    "A silver-blue lily blooms under the full moon; clumsy hands shatter its frost petals.",
                    choices = listOf(
                        ch("lf4_a", "التقط البتلة برفق عند قمة ضوء القمر", "Pluck the petal gently at moon peak",
                            "حصلت على «بتلة زنبق منتصف الليل».",
                            "Obtained the Midnight Lily Petal!",
                            fx = StoryEffects(grantResourceId = "res_midnight_lily_petal", comprehensionDelta = 2))
                    )),
                NodeSpec(5, "نواة بحيرة لا تذوب", "Unmelting Lake Core",
                    "في وسط البحيرة تستقر النواة المتجمدة؛ استخرجها بدقة قبل أن يبتلعها الجليد العميق.",
                    "At the lake center glimmers the Unmelting Lake Core.",
                    choices = listOf(
                        ch("lf5_a", "وجّه انعكاس المرآة واقتنص النواة", "Align the mirror reflection and extract the core",
                            "حصلت على «نواة بحيرة لا تذوب»!",
                            "Obtained the Unmelting Lake Core!",
                            minComprehension = 24, fx = StoryEffects(grantResourceId = "res_unmelting_lake_core")),
                        ch("lf5_b", "استخدم دفء الأعشاب والزنبق لإرخاء الغلاف الجليدي", "Use Lily warmth balance to free the core steadily",
                            "حرّرت «نواة بحيرة لا تذوب» دون تشقق.",
                            "The Unmelting Lake Core slips free cleanly.",
                            reqResourceId = "res_midnight_lily_petal", fx = StoryEffects(grantResourceId = "res_unmelting_lake_core", healthDelta = -3))
                    )),
                NodeSpec(6, "طرد التصلّب", "Preventing Meridian Frostbite",
                    "حذارِ من تجمّد القنوات؛ التنقية المستمرة تحفظ الليونة.",
                    "Keep circulation fluid so ice crystal clarity never freezes your pulse.",
                    choices = listOf(
                        ch("lf6_a", "أجرِ دورة تنقية لطيفة حول النواة", "Circulate gentle purification around the core",
                            "اندمج البرد مع الين في صفاء نادر.",
                            "Frost and Yin settle into mirror calm.",
                            fx = StoryEffects(dantianPurityDelta = 5))
                    )),
                NodeSpec(7, "تشكّل جذر الصقيع القمري", "Forging the Lunar Frost Root",
                    "ينصهر البرد القاسي إلى بلورة قمرية هادئة؛ اكتمل جذر الصقيع القمري!",
                    "Harsh frost refines into luminous lunar ice—the Lunar Frost Root awakens!",
                    choices = listOf(
                        ch("lf7_forge", "أتمم تشكيل جذر الصقيع القمري", "Forge the Lunar Frost Root",
                            "تشكّل «جذر الصقيع القمري» النقي!",
                            "Forged the Pure Lunar Frost Root!",
                            reqResourceId = "res_unmelting_lake_core",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_LUNAR_FROST", jianghuRepDelta = 7))
                    ))
            )
        ),

        // 6. ROOT_QUIET_VOID (8 nodes) - «الباب الذي لا يؤدي إلى مكان»
        buildArc(
            arcId = "ROOT_QUIET_VOID",
            backgroundId = null,
            titleAr = "الباب الذي لا يؤدي إلى مكان (الفراغ الهادئ)",
            titleEn = "The Door Leading Nowhere (Quiet Void)",
            hintAr = "اكتشف الممرات المطوية واجمع حصاة اللا مكان وخيط المسافة وغبار الباب المغلق.",
            hintEn = "Uncover folded corridors to forge the Celestial Quiet Void Root.",
            specs = listOf(
                NodeSpec(1, "الزقاق الذي تختفي نهايته", "The Vanishing Alley",
                    "بين جدارين في الحي القديم يظهر باب خشبي مغلق عند الفجر ويختفي وقت الظهيرة.",
                    "Between old slate walls, a wooden door appears at dawn and vanishes by noon.",
                    choices = listOf(
                        ch("qv1_a", "ارسم خط الطباشير حول عتبة الباب وراقبها", "Mark the threshold with chalk and watch",
                            "ثبّتّ موضع الانطواء المكاني البسيط.",
                            "You pin down the subtle spatial fold.",
                            fx = StoryEffects(comprehensionDelta = 3)),
                        ch("qv1_b", "اسأل نقّاش الأختام القريب عن تاريخ الزقاق", "Ask the nearby seal engraver about the alley",
                            "أخبرك أن المكان كان مخزن خرائط قبل التقويم الحالي.",
                            "He recalls it once housed pre-calendar maps.",
                            fx = StoryEffects(localRepDelta = 2))
                    )),
                NodeSpec(2, "قياس المسافة المفقودة", "Measuring the Missing Span",
                    "المسافة من داخل الجدار تقل ثلاث خطوات عن المسافة من خارجه!",
                    "Inside the courtyard, wall length measures three paces shorter than outside!",
                    choices = listOf(
                        ch("qv2_a", "قس المسافات بالحبل المشدود", "Measure the discrepancy with taut cord",
                            "أدركت أن الفراغ هنا فاصل صامت لا فراغ مدمر.",
                            "You see Void as quiet separation rather than destruction.",
                            minSmarts = 48, fx = StoryEffects(comprehensionDelta = 4))
                    )),
                NodeSpec(3, "حصاة من مكان غير موجود", "Pebble from Nowhere",
                    "فوق العتبة الحجرية تستقر حصاة رمادية بلا وزن وبلا ظل رغم نور الصباح.",
                    "Upon the stone sill rests a shadowless, weightless gray pebble.",
                    choices = listOf(
                        ch("qv3_a", "التقط «حصاة من مكان غير موجود»", "Pick up the Pebble from Nowhere",
                            "حصلت على «حصاة من مكان غير موجود»!",
                            "Obtained the Pebble from Nowhere!",
                            fx = StoryEffects(grantResourceId = "res_placeless_pebble"))
                    )),
                NodeSpec(4, "خيط المسافة المطوية", "Folded Distance Thread",
                    "يعرض نقّاش الأختام صندوقاً صغيراً طوله إصبع واحد لكنه يحتوي بكرة خيط أطول من عشر أذرع.",
                    "The seal engraver opens a finger-length box holding ten spans of coiled thread.",
                    present = listOf("نقاش الأختام قو"),
                    choices = listOf(
                        ch("qv4_a", "فك اللغز الختمي لنيل الخيط", "Solve the seal riddle for the thread",
                            "نلتَ «خيط المسافة المطوية»!",
                            "Obtained the Folded Distance Thread!",
                            minComprehension = 26, fx = StoryEffects(grantResourceId = "res_folded_distance_thread")),
                        ch("qv4_b", "اشتره بسخاء مع تعهد حفظ السر", "Purchase it fairly and pledge discretion",
                            "سلمك الخيط ملفوفاً بحرير معتم.",
                            "You obtain the Folded Distance Thread.",
                            minSilver = 50L, fx = StoryEffects(silverDelta = -50L, grantResourceId = "res_folded_distance_thread"))
                    )),
                NodeSpec(5, "العتبة المختومة", "The Sealed Threshold",
                    "عند عبور الباب ترى صالة فارغة صامتة تماماً، لا يعلو فيها صدى خطوة ولا يضطرب غبارها.",
                    "Beyond the threshold lies an utterly silent hall where dust hangs suspended.",
                    choices = listOf(
                        ch("qv5_a", "استمع للصمت دون خوف أو ضجيج", "Listen to the silence without panic",
                            "استوعبت حدود الفراغ الهادئ.",
                            "Your awareness settles into quiet spaciousness.",
                            fx = StoryEffects(dantianStabilityDelta = 5))
                    )),
                NodeSpec(6, "غبار الباب المغلق", "Closed Door Dust",
                    "على إطار البوابة الداخلية يتجمع غبار أبيض قديم من زمن ما قبل التقويم الحالي.",
                    "Along the inner lintel lies pale dust older than the current calendar.",
                    choices = listOf(
                        ch("qv6_a", "اجمع «غبار الباب المغلق» في قارورة زجاجية", "Seal Closed Door Dust inside a glass vial",
                            "جمعتَ «غبار الباب المغلق»!",
                            "Collected Closed Door Dust!",
                            fx = StoryEffects(grantResourceId = "res_closed_door_dust"))
                    )),
                NodeSpec(7, "تحذير الابتلاع", "Warning Against Void Rush",
                    "تؤكد المخطوطة أن الفراغ الهادئ لا يمنح انتقالاً آنياً، ومن يخلطه بطاقات عدائية يمزق استقراره.",
                    "The inscription warns: Quiet Void grants no instant teleportation, and resists chaotic elements.",
                    choices = listOf(
                        ch("qv7_a", "احفظ حد الفاصل الساكن", "Anchor the boundary respectfully",
                            "صار وعيك مهيأً لجذر شاذ منضبط.",
                            "Your mind steadies for the aberrant root.",
                            fx = StoryEffects(comprehensionDelta = 4))
                    )),
                NodeSpec(8, "تشكّل جذر الفراغ الهادئ", "Forging the Quiet Void Root",
                    "تذوب الحصاة في الخيط والغبار داخل فراغ ناعم غير مضطرب؛ وُلد جذر الفراغ الهادئ!",
                    "Pebble, thread, and dust dissolve into tranquil space—forging the Celestial Quiet Void Root!",
                    choices = listOf(
                        ch("qv8_forge", "أتمم تشكيل جذر الفراغ الهادئ", "Forge the Quiet Void Root",
                            "تشكّل «جذر الفراغ الهادئ» بدرجة سماوية!",
                            "Forged the Celestial Quiet Void Root!",
                            reqResourceId = "res_placeless_pebble",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_QUIET_VOID", jianghuRepDelta = 8))
                    ))
            )
        ),

        // 7. ROOT_LIFE_DEATH (8 nodes) - «البستاني الذي لم يزرع قبراً»
        buildArc(
            arcId = "ROOT_LIFE_DEATH",
            backgroundId = null,
            titleAr = "البستاني الذي لم يزرع قبراً (الحياة والموت)",
            titleEn = "The Gardener Who Planted No Grave (Life & Death)",
            hintAr = "توازن النمو والذبول لجمع بذرة شجرة القبرين وندى آخر ورقة وتراب الحديقة.",
            hintEn = "Balance growth and quiet passing to forge the Celestial Life & Death Root.",
            specs = listOf(
                NodeSpec(1, "البستان الصامت بين ضريحين", "Orchard Between Two Tombs",
                    "تقف أمام بستان قديم يزهر نصفه ربيعاً بينما يذبل نصفه الآخر في السكون نفسه.",
                    "An orchard blooms in emerald spring on one slope while its twin half rests in autumn silence.",
                    present = listOf("البستاني ليانغ"),
                    choices = listOf(
                        ch("ld1_a", "اسأل البستاني عن سر هذا الفصلين", "Ask Old Gardener Liang about the split seasons",
                            "قال إن الذبول لا ينافي الحياة ما دام يُتم الدورة.",
                            "Withering completes growth rather than betraying it, he replies.",
                            fx = StoryEffects(comprehensionDelta = 3))
                    )),
                NodeSpec(2, "عمل الحديقة", "Tending the Soil",
                    "تساعد البستاني في تشذيب الأغصان اليابسة لحماية البراعم الجديدة.",
                    "Help prune dead wood cleanly so new shoots can breathe.",
                    choices = listOf(
                        ch("ld2_a", "شذّب اليابس دون إيذاء اللحاء الحي", "Prune dry boughs without bruising living bark",
                            "تعلّمت متى تترك الشيء يرحل ليحيا الباقي.",
                            "You learn when letting go preserves life.",
                            fx = StoryEffects(karmaDelta = 3, comprehensionDelta = 3))
                    )),
                NodeSpec(3, "بذرة شجرة القبرين", "Twin-Tomb Tree Seed",
                    "تحت تربة رطبة بين الضريحين تنبت بذرة سليمة بيضاء وخضراء في آنٍ واحد.",
                    "Between two quiet tombs sprouts a green-and-ivory seed.",
                    choices = listOf(
                        ch("ld3_a", "احفظ «بذرة شجرة القبرين» بعناية", "Gather the Twin-Tomb Tree Seed gently",
                            "حصلت على «بذرة شجرة القبرين»!",
                            "Obtained the Twin-Tomb Tree Seed!",
                            fx = StoryEffects(grantResourceId = "res_twin_tomb_seed"))
                    )),
                NodeSpec(4, "ندى آخر ورقة", "Last Leaf Dew",
                    "من شجرة روحية معمّرة تسقط آخر ورقة خريفية حاملة قطرة ندى صافية.",
                    "From an ancient spirit tree drifts the final leaf bearing one pure drop of dew.",
                    choices = listOf(
                        ch("ld4_a", "التقط «ندى آخر ورقة» قبل أن تمس التراب", "Catch the Last Leaf Dew in porcelain",
                            "نلتَ «ندى آخر ورقة»!",
                            "Obtained Last Leaf Dew!",
                            fx = StoryEffects(grantResourceId = "res_last_leaf_dew"))
                    )),
                NodeSpec(5, "حدود الدورة (لا إحياء للموتى)", "Limit of the Cycle",
                    "يخبرك البستاني بصرامة: جذر الحياة والموت لا يعيد الموتى ولا يسرق الأعمار، بل يرى أصل التعافي والذبول.",
                    "Liang reminds you firmly: this root never resurrects the dead—it illuminates healing and decay.",
                    choices = listOf(
                        ch("ld5_a", "تقبّل القانون الطبيعي باحترام", "Accept the cycle's boundary with clarity",
                            "اتسع إدراكك للجسد والدانتيان والروح.",
                            "Your understanding of vitality deepens.",
                            fx = StoryEffects(dantianPurityDelta = 5, soulProgressDelta = 15))
                    )),
                NodeSpec(6, "علاج الجذر المصاب", "Healing a Withered Root",
                    "شجرة صغيرة يحتضر جذعها بفطر داكن؛ تستعمل علمك لإيقاف العفن دون حرق الجذور السليمة.",
                    "A sapling suffers dark rot; halt decay without scorching healthy roots.",
                    choices = listOf(
                        ch("ld6_a", "اجمع بين التشذيب والندى لعلاجها", "Balance pruning and dew to cure it",
                            "نجت الشجرة واستعادت اخضرارها.",
                            "The sapling recovers clean green shoots.",
                            minComprehension = 24, fx = StoryEffects(karmaDelta = 4, dantianStabilityDelta = 4)),
                        ch("ld6_b", "استعمل عشبة مطهرة بمساعدة البستاني", "Use purifying herb paste with Liang",
                            "انحسر الفطر بهدوء.",
                            "The rot recedes quietly.",
                            fx = StoryEffects(silverDelta = -20L, dantianStabilityDelta = 3))
                    )),
                NodeSpec(7, "تراب الحديقة التي لم تذبل", "Unwilted Garden Soil",
                    "في زاوية البستان يعطيك البستاني حفنة من «تراب الحديقة التي لم تذبل».",
                    "At farewell, Old Liang hands you a pouch of Unwilted Garden Soil.",
                    choices = listOf(
                        ch("ld7_a", "تسلّم «تراب الحديقة التي لم تذبل»", "Receive the Unwilted Garden Soil",
                            "اكتملت مكونات جذر الحياة والموت!",
                            "Obtained Unwilted Garden Soil!",
                            fx = StoryEffects(grantResourceId = "res_unwilted_garden_soil"))
                    )),
                NodeSpec(8, "تشكّل جذر الحياة والموت", "Forging the Life & Death Cycle Root",
                    "تغرس البذرة في التراب وتُسقى بقطرة الندى الأخيرة — فتلتف الحياة والذبول في جذر واحد متزن!",
                    "Seed, soil, and last-leaf dew unite—awakening the Celestial Life & Death Cycle Root!",
                    choices = listOf(
                        ch("ld8_forge", "أتمم تشكيل جذر الحياة والموت", "Forge the Life & Death Cycle Root",
                            "تشكّل «جذر الحياة والموت» بدرجة سماوية!",
                            "Forged the Celestial Life & Death Cycle Root!",
                            reqResourceId = "res_twin_tomb_seed",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_LIFE_DEATH", jianghuRepDelta = 8))
                    ))
            )
        ),

        // 8. ROOT_SEVEN_STARS (7 nodes) - «الراصد الذي محا سماءه»
        buildArc(
            arcId = "ROOT_SEVEN_STARS",
            backgroundId = null,
            titleAr = "الراصد الذي محا سماءه (النجوم السبعة)",
            titleEn = "The Astronomer Who Erased His Sky (Seven Stars)",
            hintAr = "تتبع خريطة فلكي قديم واجمع حبر السماء المقلوبة وبوصلة الراصد وشظية النجم السابع.",
            hintEn = "Decode erased star charts to forge the Seven Stars Root.",
            specs = listOf(
                NodeSpec(1, "الأطلس الممحو", "The Erased Atlas",
                    "في مكتبة برج قديم تعثر على خريطة سماء كُشط منها النجم السابع عمداً.",
                    "In a ruined tower archive lies a sky chart whose seventh star was scraped away.",
                    choices = listOf(
                        ch("ss1_a", "أعد رسم الزوايا الهندسية للنجم المفقود", "Reconstruct the missing star coordinates",
                            "اكتشفت أن النجم لم يختفِ بل كان يُقرأ بالانعكاس.",
                            "You realize the star is read through reflection.",
                            minSmarts = 45, fx = StoryEffects(comprehensionDelta = 4)),
                        ch("ss1_b", "اسأل مؤرخ البلدة عن سقوط نيزك قديم", "Ask the town chronicler about ancient starfalls",
                            "حدّد لك بئراً جافة سقطت قربها شظية قديمة.",
                            "He points toward a dry well outside town.",
                            fx = StoryEffects(localRepDelta = 3))
                    )),
                NodeSpec(2, "نصح الراصد العجوز", "Counsel of the Old Observer",
                    "يقول الراصد العجوز مينغ: النجوم لا تتنبأ بالغيب المجاني، لكنها تكشف انتظام الطاقة العليا.",
                    "Old Astronomer Ming explains that stars yield geometry and resonance—never cheap prophecy.",
                    present = listOf("الراصد مينغ"),
                    choices = listOf(
                        ch("ss2_a", "دوّن قواعد القياس الفلكي السباعي", "Record the sevenfold star bearings",
                            "صارت قراءتك للأختام النجمية دقيقة.",
                            "Your astral formation comprehension improves.",
                            fx = StoryEffects(comprehensionDelta = 4))
                    )),
                NodeSpec(3, "حبر خريطة السماء المقلوبة", "Inverted Sky Map Ink",
                    "عند حوض ماء ساكن في الفناء يبرز في الخريطة حبر فضي لا يُرى في الهواء الجاف.",
                    "Reflected over still water, invisible silver star-ink emerges on the parchment.",
                    choices = listOf(
                        ch("ss3_a", "اجمع قارورة «حبر خريطة السماء المقلوبة» من الورشة", "Secure the Inverted Sky Map Ink",
                            "نلتَ «حبر خريطة السماء المقلوبة»!",
                            "Obtained Inverted Sky Map Ink!",
                            fx = StoryEffects(grantResourceId = "res_inverted_sky_ink"))
                    )),
                NodeSpec(4, "البئر الجافة وبوصلة الراصد الأخير", "Dry Well & Last Observer's Compass",
                    "في قاع البئر الجافة تستقر بوصلة نحاسية لا تشير للشمال بل لمواقع النجوم القديمة.",
                    "At the bottom of a dry well sits a brass compass pointing to ancient star alignments.",
                    choices = listOf(
                        ch("ss4_a", "انزل بالحبل وأخرج «بوصلة الراصد الأخير»", "Descend by rope and recover the Last Observer's Compass",
                            "نلتَ «بوصلة الراصد الأخير»!",
                            "Obtained Last Observer's Compass!",
                            fx = StoryEffects(grantResourceId = "res_last_observer_compass", healthDelta = 1))
                    )),
                NodeSpec(5, "فوهة النيزك وشظية النجم السابع", "Crater & Seventh Star Shard",
                    "تحدد البوصلة موقع حفرة قديمة مغطاة بالرمال؛ هناك ترقد «شظية النجم السابع».",
                    "The compass leads to a sand-filled crater cradling the Seventh Star Shard.",
                    choices = listOf(
                        ch("ss5_a", "نظف الشظية بالماء الصافي واحتفظ بها", "Cleanse the meteor shard gently",
                            "حصلت على «شظية النجم السابع»!",
                            "Obtained the Seventh Star Shard!",
                            minComprehension = 24, fx = StoryEffects(grantResourceId = "res_seventh_star_shard")),
                        ch("ss5_b", "ارسم حولها ختم التثبيت بالحبر المقلوب أولاً", "Draw a calming seal with Inverted Sky Ink first",
                            "هدأ وميض الشظية والتقطتها بأمان.",
                            "The seal quiets the shard so you collect it safely.",
                            reqResourceId = "res_inverted_sky_ink", fx = StoryEffects(grantResourceId = "res_seventh_star_shard"))
                    )),
                NodeSpec(6, "تعديل الدانتيان وفق النقاط السبع", "Seven-Point Calibration",
                    "تصل بين سبع نقاط من قمة الرأس إلى الكفين لتحمل الوميض النجمي بثبات.",
                    "Align seven meridian pivots so astral resonance never scatters.",
                    choices = listOf(
                        ch("ss6_a", "ثبّت النقاط السبع بالتنفس الهادئ", "Anchor the seven points calmly",
                            "صفت القنوات لالتقاط طاقة النجوم.",
                            "Your channels align cleanly for stellar Qi.",
                            fx = StoryEffects(dantianStabilityDelta = 5, dantianPurityDelta = 4))
                    )),
                NodeSpec(7, "تشكّل جذر النجوم السبعة", "Forging the Seven Stars Root",
                    "تتوهج الشظية مع الحبر والبوصلة في تشكيل سباعي دقيق — وتكتمل صياغة جذر النجوم السبعة!",
                    "Shard, ink, and compass lock into sevenfold symmetry—forging the Supreme Pure Seven Stars Root!",
                    choices = listOf(
                        ch("ss7_forge", "أتمم تشكيل جذر النجوم السبعة", "Forge the Seven Stars Root",
                            "تشكّل «جذر النجوم السبعة» بدرجة فائقة النقاء!",
                            "Forged the Supreme Pure Seven Stars Root!",
                            reqResourceId = "res_seventh_star_shard",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_SEVEN_STARS", jianghuRepDelta = 8))
                    ))
            )
        ),

        // 9. ROOT_BLOOD_TIDE (8 nodes) - «العهد الذي بقي في الخرزة» (no killing/harmful coercion!)
        buildArc(
            arcId = "ROOT_BLOOD_TIDE",
            backgroundId = null,
            titleAr = "العهد الذي بقي في الخرزة (المد الدموي)",
            titleEn = "The Vow Preserved in the Bead (Blood Tide Root)",
            hintAr = "سلالة وعهد طوعي محفوظ داخل خرزة النبض دون أذى أو تضحية قسرية.",
            hintEn = "Honor an ancestral oath sealed in a crimson bead without harming innocents.",
            specs = listOf(
                NodeSpec(1, "خرزة النبض الأحمر", "Red Pulse Bead",
                    "يعرض تاجر تحف خرزة حمراء دافئة تنبض بإيقاع هادئ كلما اقتربت يدك منها؛ كانت أمانة قديمة مفقودة.",
                    "An antique dealer holds a warm red bead pulsing softly—a lost ancestral keepsake.",
                    choices = listOf(
                        ch("bt1_a", "اشترِ الخرزة وتتعهد بالبحث عن قصتها الأصلية", "Buy the bead and vow to learn its true lineage",
                            "نلتَ «خرزة النبض الأحمر»!",
                            "Obtained the Red Pulse Bead!",
                            fx = StoryEffects(silverDelta = -20L, grantResourceId = "res_red_pulse_bead")),
                        ch("bt1_b", "أقنع التاجر بتحليل نقوشها معه", "Examine its etched oath lines with the dealer",
                            "أعطاك «خرزة النبض الأحمر» لتوصيلها لوريث المعبد.",
                            "He entrusts the Red Pulse Bead to you to trace its shrine.",
                            minSmarts = 40, fx = StoryEffects(grantResourceId = "res_red_pulse_bead"))
                    )),
                NodeSpec(2, "سجل القبرين المتصالحين", "Chronicle of the Reconciled Houses",
                    "تكشف السجلات أن الخرزة ترمز لعهد صلح وحماية، لا لسفك دماء، وأن محتالاً شوه اسم السلالة.",
                    "Old chronicles show the bead marks a protective oath—never bloodshed—distorted by a later impostor.",
                    choices = listOf(
                        ch("bt2_a", "انسخ نص العهد الأصلي كاملاً", "Copy the original protective oath in full",
                            "عرفت أن الدم الحيوي هنا هو عهد وحياة لا قسوة.",
                            "You see this branch draws on preserved vitality and vows, not cruelty.",
                            fx = StoryEffects(comprehensionDelta = 3, karmaDelta = 2))
                    )),
                NodeSpec(3, "القبو المختوم وقطرة السلالة الأولى", "Sealed Vault & First Lineage Drop",
                    "داخل قبو المعبد المهجور لا ينفتح إلا بخرزة النبض، تستقر قارورة بلورية محفوظة طوعاً منذ قرون.",
                    "Unlocked only by the pulsing bead, a sealed vault holds a crystal ampoule preserved willingly centuries ago.",
                    choices = listOf(
                        ch("bt3_a", "استلم «قطرة السلالة الأولى» باحترام", "Collect the sealed First Lineage Drop respectfully",
                            "حصلت على «قطرة السلالة الأولى» دون أذى لأي مخلوق!",
                            "Obtained the sealed First Lineage Drop peacefully!",
                            fx = StoryEffects(grantResourceId = "res_first_lineage_drop", localRepDelta = 3))
                    )),
                NodeSpec(4, "اختبار حجر العهد", "Test of the Vow Stone",
                    "أمام حجر العهد القرمزي يتقدم متهور يحاول إرغامك على إيذاء عابر سبيل ظناً أنه الطقس المطلوب.",
                    "At the Vow Stone, a reckless rogue insists only hurting an innocent will awaken the flower.",
                    choices = listOf(
                        ch("bt4_a", "ارفض الأذى واصده؛ العهد الحقيقي يتفتح بالوفاء لا الظلم", "Refuse harm and repel him; only true loyalty blooms the flower",
                            "صددتَه وحضرت الوفاء مع شاهد صادق، فتفتحت «زهرة العهد القرمزي»!",
                            "Repelling cruelty, your honest pledge causes the Crimson Oath Flower to bloom!",
                            fx = StoryEffects(grantResourceId = "res_crimson_oath_flower", karmaDelta = 6, jianghuRepDelta = 5)),
                        ch("bt4_b", "اعرض النص الأصلي للعهد أمام الشهود فينكشف جهله", "Read the true oath scroll aloud before witnesses",
                            "خجل المتمرد وغادر، وتفتحت «زهرة العهد القرمزي»!",
                            "Shamed by the genuine scroll, he leaves as the Crimson Oath Flower opens!",
                            fx = StoryEffects(grantResourceId = "res_crimson_oath_flower", karmaDelta = 5, localRepDelta = 4))
                    )),
                NodeSpec(5, "ضبط النبض الحيوي", "Regulating Vital Pulse",
                    "الطاقة الحيوية سريعة الاندفاع؛ إن لم توضع لها حدود واضحة لوّثت الدانتيان.",
                    "Vital energy surges quickly; clear discipline keeps Dantian clean.",
                    choices = listOf(
                        ch("bt5_a", "أجرِ تنفس تهدئة وضبط للشوائب", "Run steady pulse regulation",
                            "انضبطت الحركة الحيوية دون اندفاع.",
                            "Your pulse settles firmly without turbulence.",
                            fx = StoryEffects(dantianPurityDelta = 4, dantianStabilityDelta = 4))
                    )),
                NodeSpec(6, "كف الأذى والعهد المكتمل", "Pledge of Restraint",
                    "تقرأ شرط الختم: استخدام هذا الجذر للإفراط أو الأذى يفسد الدانتيان بالملوثات فوراً.",
                    "The final line reads clear: reckless cruelty fouls the Dantian with impurities.",
                    choices = listOf(
                        ch("bt6_a", "تعهّد بالانضباط في استخدام الطاقة الحيوية", "Pledge disciplined mastery over vital Qi",
                            "ارتفع استقرارك النفسي والجسدي.",
                            "Discipline fortifies your Dantian.",
                            fx = StoryEffects(karmaDelta = 3, dantianStabilityDelta = 3))
                    )),
                NodeSpec(7, "توحيد الخرزة والزهرة والقارورة", "Uniting Bead, Flower & Ampoule",
                    "تتوحد نبضات الخرزة مع رحيق الزهرة والقارورة المختومة.",
                    "The bead's cadence locks cleanly into the flower and ancient ampoule.",
                    choices = listOf(
                        ch("bt7_a", "أتمم تحضير الحلقة الحيوية", "Complete the vital circle preparation",
                            "اكتملت مكونات جذر المد الدموي النظيف!",
                            "All reagents align cleanly!",
                            minHealth = 60, fx = StoryEffects(healthDelta = 2, qiDelta = 4))
                    )),
                NodeSpec(8, "تشكّل جذر المد الدموي", "Forging the Blood Tide Root",
                    "يندمج العهد القديم مع خرزة النبض دون قطرة ظلم — ويستيقظ «جذر المد الدموي» النقي!",
                    "Ancient vow, pulsing bead, and crimson bloom fuse cleanly into the Pure Blood Tide Root!",
                    choices = listOf(
                        ch("bt8_forge", "أتمم تشكيل جذر المد الدموي", "Forge the Blood Tide Root",
                            "تشكّل «جذر المد الدموي» النقي في دانتيانك!",
                            "Forged the Pure Blood Tide Root!",
                            reqResourceId = "res_first_lineage_drop",
                            fx = StoryEffects(grantSpecialRootId = "ROOT_BLOOD_TIDE", jianghuRepDelta = 7))
                    ))
            )
        )
    )
}
