package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: sheltering an expelled disciple (ages 14-40).
 * Choice order per stage: [kind, cruel, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun expelledDiscipleChain() = CausalChain(
    id = "chain_expelled_disciple", minAge = 14, maxAge = 40, weight = 0.9,
    npcNames = listOf("المطرود هان شياو", "تلميذ الباب الخلفي", "الهارب من الطائفة"),
    stages = listOf(
        ChainStage(
            eventId = "lw_expelled_disciple_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { _, npc ->
            lwEvent(
                "lw_expelled_disciple_0", "SOCIAL",
                "مطرود على عتبتك", "Expelled at Your Door", "被逐弟子",
                "وجدتَ $npc نائمًا عند عتبتك، رداء طائفته ممزق الشعار وجرح في كتفه. صيادو طائفته يفتشون الحي، ومكافأة لمن يدلّ عليه.",
                "You found $npc asleep at your door, sect robe torn at the emblem, shoulder wounded. His sect's hunters search the quarter, with a reward for whoever points him out.",
                "${npc}睡在你门前，宗门猎手正在搜寻。",
                listOf(
                    lwChoice("آوِه وعالج جرحه وعلّمه ما تعرف", "Shelter him, treat his wound, teach what you know", "收留疗伤传艺",
                        EventConsequences(karma = 3, wealth = -25, reputation = 1)),
                    lwChoice("دلّ الصيادين عليه وخذ المكافأة", "Point the hunters to him and take the reward", "告发领赏",
                        EventConsequences(wealth = 160, karma = -3, reputation = -1)),
                    lwChoice("أعطه خبزًا ودلّه على طريق الخروج", "Give him bread and the road out of town", "给面包指路",
                        EventConsequences(wealth = -5, karma = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_expelled_disciple_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..8),
                ChainChoiceBranch(EchoBranch.CRUEL, 4..7),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "عاد $npc معالجًا جوّالًا يحمل صندوق أدوية لا سيفًا: «طائفتي طردتني، وأنت آويتني. جئت أعلّمك ما تعلمته في الطرق.»" to
                    "$npc returned a wandering healer carrying a medicine box, not a sword: \"My sect expelled me; you sheltered me. I came to teach what the roads taught me.\""
                EchoBranch.CRUEL -> "هرب $npc من عقاب طائفته بندبة جديدة، وصار يروي في كل مقهى اسم من باعه عند العتبة." to
                    "$npc escaped his sect's punishment with a new scar, and now tells every teahouse the name of who sold him at the doorstep."
                else -> "صار $npc حمّالًا في الميناء. حين رآك لمس الخبز في جيبه: «ما زلت أحمل دين الرغيف.»" to
                    "$npc became a dock porter. Seeing you, he touched the bread in his pocket: \"I still carry the debt of that loaf.\""
            }
            lwEvent(
                "lw_expelled_disciple_1", "SOCIAL",
                "عودة المطرود", "The Expelled Returns", "被逐者归来",
                descAr, descEn, "被逐者归来。",
                listOf(
                    lwChoice("تعلّم منه وافتحا عيادة للفقراء", "Learn from him and open a clinic for the poor", "向他学习开义诊",
                        EventConsequences(smarts = 2, health = 2, reputation = 2, wealth = -40)),
                    lwChoice("اعتذر علنًا وادفع تعويضًا", "Apologize publicly and pay compensation", "公开道歉赔偿",
                        EventConsequences(karma = 2, wealth = -120, reputation = -1)),
                    lwChoice("وظّفه عندك بأجر عادل", "Hire him at a fair wage", "以公平工钱雇他",
                        EventConsequences(karma = 2, wealth = -30, charisma = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_expelled_disciple_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "حين مرضتَ مرضًا أقعَدك، جلس $npc عند سريرك أربعين ليلة: «العتبة التي آوتني صارت بيتي، وصاحبها أخي.»" to
                    "When illness laid you low, $npc sat by your bed forty nights: \"The doorstep that sheltered me became my home, and its owner my brother.\""
                EchoBranch.CRUEL -> "تحدّاك $npc أمام تلاميذه الجدد لاسترداد اسمه: «المكافأة التي أخذتها كانت ثمني، واليوم أستردّه.»" to
                    "$npc challenged you before his new students to reclaim his name: \"The reward you took was my price; today I take it back.\""
                else -> "اشترى $npc مخبزًا صغيرًا وسمّاه «رغيف العتبة»، وكل جائع يأكل فيه مجانًا باسمك." to
                    "$npc bought a small bakery and named it \"Doorstep Loaf\"; every hungry soul eats free there in your name."
            }
            lwEvent(
                "lw_expelled_disciple_2", "SOCIAL",
                "رغيف العتبة", "The Doorstep Loaf", "门前之饼",
                descAr, descEn, "门前之饼。",
                listOf(
                    lwChoice("اقبل رعايته وشاركه بيته الجديد", "Accept his care and share his new home", "接受照料",
                        EventConsequences(health = 3, karma = 2)),
                    lwChoice("قاتله بشرف أمام الجميع", "Fight him honorably before everyone", "当众堂堂一战",
                        EventConsequences(reputation = 3, qi = 2), chance = 0.6,
                        failure = EventConsequences(health = -9, reputation = -2)),
                    lwChoice("موّل مخبزه ليطعم حيًّا كاملًا", "Fund his bakery to feed a whole quarter", "资助面包房",
                        EventConsequences(wealth = -100, karma = 3, reputation = 2))
                )
            )
        }
    )
)
