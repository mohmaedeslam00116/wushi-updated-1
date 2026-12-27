package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: the salt smuggler's debt (ages 18-45).
 * Choice order per stage: [kind, cunning, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun saltCaravanChain() = CausalChain(
    id = "chain_salt_caravan", minAge = 18, maxAge = 45, weight = 0.85,
    npcNames = listOf("مهرب الملح باي", "التاجر ليو الأعور", "حمال الليل تشين"),
    stages = listOf(
        ChainStage(
            eventId = "lw_salt_caravan_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 5..8)
            )
        ) { _, npc ->
            lwEvent(
                "lw_salt_caravan_0", "CRIME",
                "أكياس الملح في الظلام", "Salt Sacks in the Dark", "暗夜盐袋",
                "دورية التفتيش تقترب، و$npc يجرّ أكياس ملح مهرب نحو بئرك المهجورة: «ليلة واحدة فقط، وأدين لك بحياتي.» الملح بلا ختم يعني السجن لمن يخفيه.",
                "An inspection patrol approaches while $npc drags smuggled salt sacks toward your abandoned well: \"One night only, and I owe you my life.\" Unsealed salt means prison for whoever hides it.",
                "巡检队逼近，${npc}拖着私盐求你藏一夜。",
                listOf(
                    lwChoice("أخفِ الأكياس وأطعمه حتى الفجر", "Hide the sacks and feed him until dawn", "藏盐并留他到天明",
                        EventConsequences(karma = 2, wealth = -15, reputation = 1), chance = 0.85,
                        failure = EventConsequences(bountyDelta = 80, reputation = -2)),
                    lwChoice("أخفِها مقابل ثلث الربح ودفتر أسمائه", "Hide them for a third of the profit and his ledger of names", "藏盐换三分利与名册",
                        EventConsequences(wealth = 150, karma = -2)),
                    lwChoice("أغلق بابك، لا شأن لك بالمهربين", "Bar your door; smugglers are not your affair", "关门不管",
                        EventConsequences(smarts = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_salt_caravan_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "عاد $npc على رأس قافلة مرخّصة، ملحها مختوم وأعلامها نظيفة: «بدأتُ من بئرك. خذ حصتك من الطريق الذي فتحته لي.»" to
                    "$npc returned at the head of a licensed caravan, salt sealed and banners clean: \"I started from your well. Take your share of the road you opened for me.\""
                EchoBranch.CUNNING -> "ظهر اسمك في دفتر $npc الذي صادرته الدورية. يهمس لك في السوق: «الصمت الآن أغلى من الملح يا شريكي.»" to
                    "Your name surfaced in $npc's ledger, seized by the patrol. He whispers in the market: \"Silence costs more than salt now, partner.\""
                else -> "قُبض على $npc تلك الليلة، وجاءت زوجته بطفلها تطلب شاهدًا يقول إنه لم يكن وحده في الطريق." to
                    "$npc was caught that night; his wife came with their child, begging a witness to say he was not alone on the road."
            }
            lwEvent(
                "lw_salt_caravan_1", "CRIME",
                "دفتر الملح", "The Salt Ledger", "盐账本",
                descAr, descEn, "盐商归来。",
                listOf(
                    lwChoice("اقبل الشراكة النظيفة ووسّع تجارتك", "Accept the clean partnership and grow your trade", "接受清白合伙",
                        EventConsequences(wealth = 120, reputation = 2, karma = 1)),
                    lwChoice("ادفع ثمن الصمت واقطع كل صلة", "Pay for silence and cut every tie", "付封口费断绝往来",
                        EventConsequences(wealth = -180, karma = -1)),
                    lwChoice("اشهد بالحقيقة مهما كلّفتك", "Testify to the truth whatever it costs you", "如实作证",
                        EventConsequences(karma = 3, reputation = 1), chance = 0.7,
                        failure = EventConsequences(bountyDelta = 100, reputation = -2))
                )
            )
        },
        ChainStage(
            eventId = "lw_salt_caravan_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "في عام شحّ الملح، دخلت قوافل $npc المدينة الجائعة بسعر عادل، واسمك منقوش على أول عربة: «لمن فتح البئر في الظلام.»" to
                    "In the salt-famine year, $npc's caravans entered the hungry city at a fair price, your name carved on the first cart: \"For who opened the well in the dark.\""
                EchoBranch.CUNNING -> "أغار المفتشون على مخزنك بدفتر قديم. $npc اختفى، وبقي اسمك وحده على الصفحة." to
                    "Inspectors raided your storehouse with an old ledger. $npc vanished, leaving your name alone on the page."
                else -> "خرج $npc من السجن أشيب، ووقف عند بئرك المهجورة طويلًا دون أن يطرق بابك." to
                    "$npc left prison grey-haired and stood long by your abandoned well without knocking."
            }
            lwEvent(
                "lw_salt_caravan_2", "CRIME",
                "عام شحّ الملح", "The Salt-Famine Year", "盐荒之年",
                descAr, descEn, "盐荒之年。",
                listOf(
                    lwChoice("وزّع حصتك على الفقراء بسعر الكلفة", "Sell your share to the poor at cost", "平价售予穷人",
                        EventConsequences(karma = 3, reputation = 3, wealth = -40)),
                    lwChoice("اهرب من المدينة قبل المحاكمة", "Flee the city before the trial", "审判前逃离",
                        EventConsequences(wealth = -80, reputation = -2), chance = 0.75,
                        failure = EventConsequences(prisonYears = 2, bountyDelta = 150)),
                    lwChoice("ادعُه إلى طعامك أخيرًا", "Invite him to your table at last", "终于请他吃饭",
                        EventConsequences(karma = 2, charisma = 1, wealth = -20))
                )
            )
        }
    )
)
