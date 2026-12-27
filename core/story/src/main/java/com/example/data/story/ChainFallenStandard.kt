package com.example.data.story

import com.example.data.model.EchoBranch
import com.example.data.model.EventConsequences

/**
 * Causal chain: returning a fallen unit's banner (ages 20-60).
 * Choice order per stage: [kind, cruel, neutral].
 * KIND seeds a favor obligation, CRUEL a grudge (engine auto-effects).
 */
internal fun fallenStandardChain() = CausalChain(
    id = "chain_fallen_standard", minAge = 20, maxAge = 60, weight = 0.8,
    npcNames = listOf("الأرملة تشاو", "المحارب العجوز قوه", "ابن حامل الراية"),
    stages = listOf(
        ChainStage(
            eventId = "lw_fallen_standard_0",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..7),
                ChainChoiceBranch(EchoBranch.CRUEL, 3..6),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 5..8)
            )
        ) { _, npc ->
            lwEvent(
                "lw_fallen_standard_0", "COMBAT",
                "راية الوحدة الساقطة", "The Fallen Unit's Banner", "阵亡者的旗帜",
                "بعد معركة على الحدود وجدتَ راية وحدة سقطت كلها، قماشها مثقوب وأسماء جنودها مطرزة على الحافة. $npc تطلب: «أعدها إلى أهلها، فالأسماء لا تُترك في الوحل.»",
                "After a border battle you found the banner of a unit that fell to a man, cloth pierced, soldiers' names embroidered on the edge. $npc begs: \"Return it to their families; names are not left in the mud.\"",
                "边境战后，你拾到全军覆没的旗帜，${npc}求你归还家属。",
                listOf(
                    lwChoice("احمل الراية إلى أهلها بنفسك", "Carry the banner to their families yourself", "亲自送旗回家",
                        EventConsequences(karma = 3, reputation = 2, wealth = -40, health = -2)),
                    lwChoice("بع القماش المطرز لجامع تحف", "Sell the embroidered cloth to a collector", "卖给收藏家",
                        EventConsequences(wealth = 220, karma = -3, reputation = -1)),
                    lwChoice("سلّمها لأقرب معسكر وامضِ", "Hand it to the nearest camp and walk on", "交附近军营",
                        EventConsequences(karma = 1))
                )
            )
        },
        ChainStage(
            eventId = "lw_fallen_standard_1",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 4..8),
                ChainChoiceBranch(EchoBranch.CRUEL, 4..7),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 4..7)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "علّقت الأسر الراية في قاعة القرية، وصار أبناؤها يتدربون تحتها. $npc أرسلت لك سيف زوجها: «لمن حمل الأسماء إلى بيوتها.»" to
                    "The families hung the banner in the village hall; their sons train beneath it. $npc sent you her husband's sword: \"For who carried the names home.\""
                EchoBranch.CRUEL -> "عُرضت الراية في مزاد بوصفها «قماش معركة نادرًا»، وتعرّف عليها المحاربون القدامى. أسماء البائع صارت معروفة أيضًا." to
                    "The banner was auctioned as \"rare battle cloth\" and old soldiers recognized it. The seller's name became known too."
                else -> "بقيت الراية في مخزن المعسكر سنوات، و$npc ما زالت تسأل عنها كل موسم دون جواب." to
                    "The banner sat in a camp storehouse for years; $npc still asks after it every season, unanswered."
            }
            lwEvent(
                "lw_fallen_standard_1", "COMBAT",
                "أسماء على الحافة", "Names on the Edge", "旗边之名",
                descAr, descEn, "旗帜的回声。",
                listOf(
                    lwChoice("درّب أبناءهم تحت الراية", "Train their sons beneath the banner", "在旗下训练子弟",
                        EventConsequences(qi = 2, reputation = 3, karma = 1)),
                    lwChoice("اشترِ الراية من المزاد وأعدها", "Buy the banner back at auction and return it", "拍回归还",
                        EventConsequences(wealth = -300, karma = 2, reputation = 1)),
                    lwChoice("ابحث عنها في المخازن بنفسك", "Search the storehouses for it yourself", "亲自搜寻仓库",
                        EventConsequences(smarts = 1, karma = 2), chance = 0.75,
                        failure = EventConsequences(wealth = -30))
                )
            )
        },
        ChainStage(
            eventId = "lw_fallen_standard_2",
            branches = listOf(
                ChainChoiceBranch(EchoBranch.KIND, 1..1),
                ChainChoiceBranch(EchoBranch.CRUEL, 1..1),
                ChainChoiceBranch(EchoBranch.NEUTRAL, 1..1)
            )
        ) { branch, npc ->
            val (descAr, descEn) = when (branch) {
                EchoBranch.KIND -> "حين هاجم قطاع الطرق القرية، رُفعت الراية القديمة على السور، وقاتل أبناء الساقطين كأن آباءهم معهم. وكنتَ في الصف الأول." to
                    "When bandits attacked the village, the old banner rose on the wall and the fallen men's sons fought as if their fathers stood with them. You were in the first rank."
                EchoBranch.CRUEL -> "واجهك قدامى المحاربين عند باب المدينة: «من باع الأسماء لا يعبر بيننا.» سيوفهم في أغمادها... بعد." to
                    "Old soldiers faced you at the city gate: \"Who sold the names does not pass among us.\" Their swords stayed sheathed... for now."
                else -> "وُجدت الراية أخيرًا متعفنة الحواف، فخاطتها الأسر من جديد اسمًا اسمًا، ودعتك لتحملها في موكب الذكرى." to
                    "The banner was found at last, edges rotted; the families re-stitched it name by name and invited you to carry it in the memorial procession."
            }
            lwEvent(
                "lw_fallen_standard_2", "COMBAT",
                "الراية على السور", "The Banner on the Wall", "城墙上的旗",
                descAr, descEn, "城墙上的旗。",
                listOf(
                    lwChoice("قاتل في الصف الأول تحت الراية", "Fight in the first rank beneath the banner", "在旗下第一排作战",
                        EventConsequences(reputation = 3, qi = 2, health = -4)),
                    lwChoice("اركع واعتذر أمام القدامى", "Kneel and apologize before the veterans", "向老兵跪歉",
                        EventConsequences(karma = 2, reputation = -1, charisma = 1)),
                    lwChoice("احملها في الموكب بصمت", "Carry it in the procession in silence", "沉默地举旗游行",
                        EventConsequences(karma = 3, reputation = 2))
                )
            )
        }
    )
)
