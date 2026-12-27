package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: the apothecary apprentice who stole a recipe (ages 10-35).
 * Choice order per stage: [kind, cruel, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun apothecaryApprenticeChain() = CausalChain(
    id = "chain_apothecary_apprentice", minAge = 10, maxAge = 35, weight = 0.9,
    npcNames = listOf("الصبي آه لو", "متدرب الصيدلية", "سارق الوصفات الصغير"),
    stages = listOf(
        ChainStage(
            eventId = "lw_apothecary_apprentice_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { _, npc ->
            lwEvent(
                "lw_apothecary_apprentice_0", "HEALTH",
                "وصفة مسروقة", "The Stolen Recipe", "被偷的药方",
                "أمسكتَ $npc ينسخ وصفة دوائك خلسة، يداه ترتجفان: «أمي مريضة والصيدلي لا يعلّم الفقراء. لم أسرق مالًا، سرقت علمًا.»",
                "You caught $npc secretly copying your medicine recipe, hands trembling: \"My mother is sick and the apothecary does not teach the poor. I stole no money, only knowledge.\"",
                "你抓到${npc}偷抄药方，他说母亲病重。",
                listOf(
                    lwChoice("سامحه وعلّمه الوصفة كاملة بأمان", "Forgive him and teach the recipe fully and safely", "原谅并完整传授",
                        EventConsequences(karma = 3, smarts = 1, reputation = 1)),
                    lwChoice("سلّمه للحاكم وفضحه في السوق", "Hand him to the magistrate and shame him in the market", "送官示众",
                        EventConsequences(reputation = 1, karma = -3)),
                    lwChoice("خذ النسخة وحذّره وانصرف", "Take the copy, warn him, and leave", "收走抄本警告离去",
                        EventConsequences(smarts = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_apothecary_apprentice_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "شفى $npc أمه وصار يعالج حيّ الفقراء، ووصفتك مكتوبة على جدار عيادته باسمك: «العلم الذي يُعطى لا يُسرق.»" to
                    "$npc healed his mother and now treats the poor quarter, your recipe written on his clinic wall under your name: \"Knowledge given is never stolen.\""
                EchoBranch.CRUEL -> "خرج $npc من العقاب بيد مشوّهة وقلب أسود، وصار يبيع أدوية مغشوشة في الأزقة باسم قريب من اسمك." to
                    "$npc left punishment with a maimed hand and a black heart, selling adulterated medicine in alleys under a name close to yours."
                else -> "علّم $npc نفسه من نصف وصفة حفظها، فأخطأ الجرعة وأمرض مريضًا. أهله يطرقون بابك: «أنت صاحب الوصفة.»" to
                    "$npc taught himself from half a remembered recipe, misjudged a dose, and sickened a patient. The family knocks at your door: \"The recipe was yours.\""
            }
            lwEvent(
                "lw_apothecary_apprentice_1", "HEALTH",
                "اسم على جدار العيادة", "A Name on the Clinic Wall", "诊所墙上之名",
                descAr, descEn, "药方的回声。",
                listOf(
                    lwChoice("علّمه وصفات أعمق وشاركه العيادة", "Teach him deeper recipes and share the clinic", "传授更深药方",
                        EventConsequences(smarts = 2, health = 2, reputation = 2)),
                    lwChoice("طارد الأدوية المغشوشة وأتلفها", "Hunt down the adulterated medicine and destroy it", "追查销毁假药",
                        EventConsequences(reputation = 2, karma = 1), chance = 0.75,
                        failure = EventConsequences(health = -5, reputation = -2)),
                    lwChoice("عالج المريض وعلّم الصبي الصواب", "Treat the patient and teach the boy correctly", "救治病人并纠正他",
                        EventConsequences(karma = 3, health = 1, wealth = -30))
                )
            )
        },
        ChainStage(
            eventId = "lw_apothecary_apprentice_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "في عام الحمّى، فتحت عيادة $npc أبوابها ليلًا ونهارًا، وأنت بجانبه تطحن الأعشاب كما في أول درس." to
                    "In the fever year, $npc's clinic stayed open night and day, and you ground herbs beside him as in the first lesson."
                EchoBranch.CRUEL -> "مات مريض بدواء مغشوش يحمل اسمًا يشبه اسمك، والحشد عند بابك يطالب بالحقيقة أو الثأر." to
                    "A patient died from adulterated medicine bearing a name like yours; the crowd at your door demands truth or vengeance."
                else -> "صار $npc صيدليًّا محترمًا يعلّم الفقراء مجانًا، وأول دروسه: «لا تسرق وصفة، اسأل صاحبها.»" to
                    "$npc became a respected apothecary teaching the poor free; his first lesson: \"Never steal a recipe — ask its owner.\""
            }
            lwEvent(
                "lw_apothecary_apprentice_2", "HEALTH",
                "عام الحمّى", "The Fever Year", "热病之年",
                descAr, descEn, "热病之年。",
                listOf(
                    lwChoice("اعمل في العيادة حتى تنتهي الحمّى", "Work in the clinic until the fever ends", "在诊所工作到热病结束",
                        EventConsequences(karma = 3, reputation = 3, health = -3)),
                    lwChoice("اكشف الحقيقة أمام الحشد وبرّئ اسمك", "Reveal the truth before the crowd and clear your name", "当众揭露真相",
                        EventConsequences(reputation = 2, smarts = 1), chance = 0.7,
                        failure = EventConsequences(reputation = -3, health = -4)),
                    lwChoice("تبرّع بأعشابك لمدرسته المجانية", "Donate your herbs to his free school", "捐药草给免费学校",
                        EventConsequences(wealth = -60, karma = 3, reputation = 2))
                )
            )
        }
    )
)
