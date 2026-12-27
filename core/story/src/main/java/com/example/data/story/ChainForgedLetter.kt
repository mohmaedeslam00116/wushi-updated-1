package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: the forged recommendation letter (ages 16-55).
 * Choice order per stage: [kind, cunning, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun forgedLetterChain() = CausalChain(
    id = "chain_forged_letter", minAge = 16, maxAge = 55, weight = 0.85,
    npcNames = listOf("الكاتب الفقير شو", "طالب الباب المغلق", "الحالم بالطائفة"),
    stages = listOf(
        ChainStage(
            eventId = "lw_forged_letter_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { _, npc ->
            lwEvent(
                "lw_forged_letter_0", "POLITICS",
                "خطاب لم تكتبه", "A Letter You Did Not Write", "伪造的推荐信",
                "جاءك $npc بخطاب توصية مكتوب بخط جميل يحمل اسمك، ينقصه ختمك فقط: «باب الطائفة لا يُفتح للفقراء، وخطابك يفتحه.»",
                "$npc came with a beautifully written recommendation bearing your name, lacking only your seal: \"The sect gate does not open for the poor; your letter opens it.\"",
                "${npc}拿着写有你名字的推荐信求盖章。",
                listOf(
                    lwChoice("ارفض الختم واكتب خطابًا صادقًا ودرّسه", "Refuse the seal, write an honest letter, and tutor him", "拒绝盖章，写诚实信并辅导",
                        EventConsequences(karma = 3, smarts = 1, reputation = 1, wealth = -20)),
                    lwChoice("اختم مقابل فضة، فالخط جميل فعلًا", "Seal it for silver; the handwriting is truly fine", "收银盖章",
                        EventConsequences(wealth = 180, karma = -3)),
                    lwChoice("ردّه بلطف، فالأختام مسؤولية", "Turn him away gently; seals are a responsibility", "婉拒",
                        EventConsequences(smarts = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_forged_letter_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..8),
                ChainChoiceBranch(EchoBranch.CUNNING, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "قُبل $npc بخطابك الصادق بعد عامين من الدرس، وصار يرسل لك كتبًا نادرة: «الباب الذي فُتح بصدق لا يُغلق.»" to
                    "$npc was accepted on your honest letter after two years of study and sends you rare books: \"A gate opened honestly never closes.\""
                EchoBranch.CUNNING -> "اكتشفت الطائفة أن خطاب $npc مزوّر، وختمك على الورقة واضح. محقق الطائفة يطلب لقاءك." to
                    "The sect discovered $npc's letter was forged, and your seal on the page is clear. The sect investigator requests a meeting."
                else -> "رُدّ $npc عن الباب، فصار كاتب عرائض في السوق يكتب للفقراء مجانًا... ويذكر اسمك بمرارة." to
                    "$npc was turned from the gate and became a market petition-writer for the poor, free of charge... mentioning your name bitterly."
            }
            lwEvent(
                "lw_forged_letter_1", "POLITICS",
                "ختمك على الورقة", "Your Seal on the Page", "纸上之印",
                descAr, descEn, "推荐信的回声。",
                listOf(
                    lwChoice("ادرس الكتب وشاركه علمك", "Study the books and share your learning with him", "研读并分享学识",
                        EventConsequences(smarts = 3, reputation = 1)),
                    lwChoice("اعترف وادفع غرامة الطائفة", "Confess and pay the sect's fine", "坦白交罚款",
                        EventConsequences(wealth = -250, karma = 1, reputation = -2)),
                    lwChoice("موّل مكتب عرائضه للفقراء", "Fund his petition desk for the poor", "资助其代写摊",
                        EventConsequences(wealth = -70, karma = 3, reputation = 2))
                )
            )
        },
        ChainStage(
            eventId = "lw_forged_letter_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CUNNING, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "صار $npc مسؤول قبول الطلاب، وأول قراراته: باب جانبي لأبناء الفقراء بخطابات صادقة، وسمّاه باسمك." to
                    "$npc became keeper of admissions; his first decree: a side gate for poor students with honest letters, named after you."
                EchoBranch.CUNNING -> "طُرد $npc ولاحقته الديون، فوقف عند بابك: «ختمك فتح الباب وأغلق حياتي. أصلح ما فعلت.»" to
                    "$npc was expelled and hounded by debts; he stood at your door: \"Your seal opened the gate and closed my life. Fix what you did.\""
                else -> "في شيخوخته كتب $npc مذكراته، وفصل كامل عن «الرجل الذي رفض الختم» — لا مدحًا ولا ذمًّا، بل درسًا." to
                    "In old age $npc wrote his memoirs, a whole chapter on \"the man who refused the seal\" — neither praise nor blame, but a lesson."
            }
            lwEvent(
                "lw_forged_letter_2", "POLITICS",
                "الباب الجانبي", "The Side Gate", "侧门",
                descAr, descEn, "侧门。",
                listOf(
                    lwChoice("افتتح الباب الجانبي بنفسك", "Open the side gate yourself", "亲自开启侧门",
                        EventConsequences(reputation = 3, karma = 2, charisma = 1)),
                    lwChoice("سدّد ديونه وآوِه حتى يقف", "Pay his debts and shelter him until he stands", "还债收留",
                        EventConsequences(wealth = -200, karma = 3)),
                    lwChoice("اقرأ الفصل واكتب ردًّا صادقًا", "Read the chapter and write an honest reply", "读后诚实回信",
                        EventConsequences(smarts = 2, karma = 1))
                )
            )
        }
    )
)
