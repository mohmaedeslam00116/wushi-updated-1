package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: the ferry family's toll monopoly (ages 12-50).
 * Choice order per stage: [kind, cruel, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun ferryTollChain() = CausalChain(
    id = "chain_ferry_toll", minAge = 12, maxAge = 50, weight = 0.8,
    npcNames = listOf("عائلة المعدّية", "الربّان العجوز ما", "أبناء ضفة النهر"),
    stages = listOf(
        ChainStage(
            eventId = "lw_ferry_toll_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 3..6),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { _, npc ->
            lwEvent(
                "lw_ferry_toll_0", "POLITICS",
                "رسم العبور المضاعف", "The Doubled Ferry Toll", "渡费翻倍",
                "ضاعفت $npc رسم العبور فجأة، فتكدّس الفقراء على الضفة وبضائعهم تفسد في الشمس. الربّان يقول: «النهر لنا منذ مئة عام.»",
                "$npc suddenly doubled the crossing toll; the poor pile up on the bank, goods spoiling in the sun. The ferryman says: \"The river has been ours for a hundred years.\"",
                "${npc}渡费翻倍，穷人滞留河岸。",
                listOf(
                    lwChoice("تفاوض على رسم عادل وادفع عن العاجزين", "Negotiate a fair toll and pay for those who cannot", "谈判公平渡费并代付",
                        EventConsequences(karma = 3, reputation = 2, wealth = -50, charisma = 1)),
                    lwChoice("هدّد بحرق القارب إن لم يعبروا مجانًا", "Threaten to burn the boat unless they cross free", "威胁烧船",
                        EventConsequences(reputation = 2, karma = -3), chance = 0.7,
                        failure = EventConsequences(health = -6, bountyDelta = 70)),
                    lwChoice("ادفع رسمك واعبر وحدك", "Pay your own toll and cross alone", "付费独自过河",
                        EventConsequences(wealth = -20))
                )
            )
        },
        ChainStage(
            eventId = "lw_ferry_toll_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "صار رسم $npc عادلًا ومكتوبًا على لوح، وعبورك مجاني مدى الحياة: «من أنصف النهر أنصفه النهر.»" to
                    "$npc's toll became fair and written on a board; your crossing is free for life: \"Who is fair to the river, the river is fair to.\""
                EchoBranch.CRUEL -> "أُحرق قارب $npc في ليلة مجهولة، وكل الأصابع تشير إليك. ابن الربّان ينتظرك عند الضفة بعصا غليظة." to
                    "$npc's boat burned on an unknown night, and every finger points at you. The ferryman's son waits on the bank with a thick staff."
                else -> "تضاعف الرسم مرة أخرى، وانقطعت قرى الضفة عن السوق. أطفال يعبرون سباحةً في التيار الخطر." to
                    "The toll doubled again and bank villages were cut from the market. Children now swim the dangerous current."
            }
            lwEvent(
                "lw_ferry_toll_1", "POLITICS",
                "لوح الرسم", "The Toll Board", "渡费牌",
                descAr, descEn, "渡口回声。",
                listOf(
                    lwChoice("موّل قاربًا ثانيًا للفقراء", "Fund a second boat for the poor", "资助第二条船",
                        EventConsequences(wealth = -140, karma = 3, reputation = 2)),
                    lwChoice("واجه الابن واعتذر عن التهديد", "Face the son and apologize for the threat", "面对其子道歉",
                        EventConsequences(karma = 2, reputation = -1), chance = 0.75,
                        failure = EventConsequences(health = -7)),
                    lwChoice("نظّم عبورًا جماعيًّا بالحبال", "Organize a rope crossing for everyone", "组织绳索渡河",
                        EventConsequences(smarts = 2, reputation = 2, health = -3), chance = 0.8,
                        failure = EventConsequences(health = -8, reputation = -1))
                )
            )
        },
        ChainStage(
            eventId = "lw_ferry_toll_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "في فيضان العام، أنقذت قوارب $npc قريتين كاملتين، واسمك محفور على مقدمة أكبر قارب." to
                    "In the flood year, $npc's boats saved two whole villages, your name carved on the largest boat's prow."
                EchoBranch.CRUEL -> "في الفيضان رفضت $npc عبورك: «النهر يتذكر من هدّد قاربه.» الماء يرتفع خلفك." to
                    "In the flood, $npc refused your crossing: \"The river remembers who threatened its boat.\" Water rises behind you."
                else -> "بُني جسر حجري أخيرًا، وآخر عبور بالمعدّية كان احتفالًا. الربّان العجوز بحث عنك في الحشد." to
                    "A stone bridge was finally built; the last ferry crossing was a celebration. The old ferryman searched the crowd for you."
            }
            lwEvent(
                "lw_ferry_toll_2", "POLITICS",
                "عام الفيضان", "The Flood Year", "洪水之年",
                descAr, descEn, "洪水之年。",
                listOf(
                    lwChoice("قُد قارب إنقاذ بنفسك", "Steer a rescue boat yourself", "亲自驾救援船",
                        EventConsequences(karma = 3, reputation = 3, health = -3)),
                    lwChoice("اعبر سباحةً متحديًا التيار", "Swim the current in defiance", "泅渡激流",
                        EventConsequences(qi = 2, reputation = 2), chance = 0.6,
                        failure = EventConsequences(health = -12)),
                    lwChoice("ادفع رسمًا أخيرًا سخيًّا وودّعهم", "Pay a generous final toll and bid them farewell", "付丰厚告别费",
                        EventConsequences(wealth = -60, karma = 2, charisma = 1))
                )
            )
        }
    )
)
