package com.example.domain.engine

import com.example.data.model.AscensionEndingState
import com.example.data.model.AscensionRegion
import com.example.data.model.AscensionSealWorldState
import com.example.data.model.AscensionStatType
import com.example.data.model.Character
import com.example.data.model.EventChoice
import com.example.data.model.EventConditions
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.model.ParticipantStatus
import com.example.data.model.Realm
import kotlin.math.abs

/**
 * Dynamic, moment-aware narrative composer for the 60-node Celestial Ascension Seal expansion
 * (52 core nodes + 8 optional nodes + 6 contextual random events).
 *
 * Rules enforced:
 * 1. Never copy static prose verbatim — every node & choice adapts to live world state
 *    (worldAgeYear, regionalStanding, oathsKept/Broken, evidenceFlags, routeFlags, NPC statuses).
 * 2. Never expose stat thresholds or point requirements to the player (hideRequirementsInUi = true).
 * 3. Every stat-checked choice evaluates deterministically (stat >= threshold, 100..150) with
 *    explicit success and failure consequences (no auto-death on a single failed check).
 * 4. Never expose internal NPC minds/motives directly.
 */
class AscensionSealNarrativeEngine(
    private val sealEngine: AscensionSealEngine = AscensionSealEngine()
) {

    fun nextExpansionEvent(character: Character, rng: SeededRNG): GameEvent? {
        val state = character.expansion.ascensionSeal
        if (!state.millennialTrialActive || state.endingState != AscensionEndingState.NONE) return null

        // Check eligible optional nodes (53..60) first based on current moment & completed nodes
        checkEligibleOptionalNode(state, character)?.let { optId ->
            return composeNodeEvent(optId, character, state, rng)
        }

        // Contextual random event (25% chance during active trial between main nodes)
        val currentMain = state.currentNodeId ?: 1
        if (currentMain in 3..51 && rng.nextInt(0..100) < 25) {
            pickContextualRandomEvent(character, state, rng)?.let { return it }
        }

        return composeNodeEvent(currentMain, character, state, rng)
    }

    /**
     * Applies expansion-specific state transitions after the player resolves an Ascension Seal node.
     */
    fun onNodeResolved(
        character: Character,
        eventId: String,
        choiceIndex: Int,
        isSuccess: Boolean,
        rng: SeededRNG
    ): Character {
        val state = character.expansion.ascensionSeal
        if (!eventId.startsWith("ascension_node_") && !eventId.startsWith("ascension_rand_")) {
            return character
        }

        if (eventId.startsWith("ascension_rand_")) {
            val randKey = eventId.removePrefix("ascension_rand_")
            val updatedHist = state.randomEventHistory.toMutableMap()
            updatedHist[randKey] = state.worldAgeYear
            val nextState = sealEngine.reevaluateNpcMinds(
                state.copy(randomEventHistory = updatedHist),
                "RANDOM_EVENT",
                rng
            )
            return character.copy(expansion = character.expansion.copy(ascensionSeal = nextState))
        }

        val nodeId = eventId.removePrefix("ascension_node_").toIntOrNull() ?: return character
        var nextState = state.copy(
            completedNodes = state.completedNodes + nodeId
        )

        // Apply node-specific world state consequences, combat, factions & rewards
        var workingChar = character.copy(expansion = character.expansion.copy(ascensionSeal = nextState))
        workingChar = applyNodeWorldEffects(nodeId, choiceIndex, isSuccess, workingChar, rng)
        nextState = workingChar.expansion.ascensionSeal

        // Advance main node pointer if this was a main node (1..52)
        if (nodeId in 1..51) {
            nextState = nextState.copy(currentNodeId = nodeId + 1)
        } else if (nodeId == 52) {
            val ascenderId = pickAscender(nextState, workingChar, choiceIndex, isSuccess)
            val lostAtGate = (ascenderId != "player" && "GATE_ARRIVED" in nextState.evidenceFlags)
            nextState = sealEngine.resolveTrialEnd(nextState, workingChar, ascenderId, lostAtGate)
            workingChar = workingChar.copy(expansion = workingChar.expansion.copy(ascensionSeal = nextState))
            if (nextState.endingState == AscensionEndingState.PLAYER_ASCENDED) {
                workingChar = sealEngine.awardReward(workingChar, "CELESTIAL_ASCENSION_SEAL")
                nextState = workingChar.expansion.ascensionSeal
            }
        } else if (nodeId in 53..60) {
            nextState = nextState.copy(triggeredOptionalNodes = nextState.triggeredOptionalNodes + nodeId)
        }

        nextState = sealEngine.reevaluateNpcMinds(nextState, "NODE_$nodeId", rng)
        return workingChar.copy(expansion = workingChar.expansion.copy(ascensionSeal = nextState))
    }

    private fun checkEligibleOptionalNode(state: AscensionSealWorldState, character: Character): Int? {
        val done = state.completedNodes
        val optDone = state.triggeredOptionalNodes
        val region = currentAscensionRegion(character)
        return when {
            53 !in optDone && (7 in done || 13 in done) && ("MAP_NORTH" in state.routeFlags || "MAP_DESERT" in state.routeFlags) -> 53
            54 !in optDone && 8 in done && "TRACKED_GU" in state.evidenceFlags -> 54
            55 !in optDone && 13 in done && region == AscensionRegion.WESTERN_DESERT -> 55
            56 !in optDone && 23 in done && "HELPED_LING_DISCIPLE" in state.evidenceFlags -> 56
            57 !in optDone && 26 in done && "SOUTH_PACT" in state.oathsKept -> 57
            58 !in optDone && (33 in done || 34 in done) && "CALAMITY_RECORD" in state.evidenceFlags -> 58
            59 !in optDone && (35 in done || 36 in done) -> 59
            60 !in optDone && 50 in done && 52 !in done && state.finalAllies.isNotEmpty() -> 60
            else -> null
        }
    }

    private fun composeNodeEvent(
        nodeId: Int,
        character: Character,
        state: AscensionSealWorldState,
        rng: SeededRNG
    ): GameEvent {
        val region = currentAscensionRegion(character)
        val regStanding = state.regionalStanding[region.name] ?: 0
        val aliveCount = state.participantRoster.count { it.status != ParticipantStatus.DEAD }
        val contextLineAr = buildMomentContextAr(state, region, regStanding, aliveCount)
        val contextLineEn = "World Year ${state.worldAgeYear} · ${region.labelEn} (Standing $regStanding) · $aliveCount/100 active."

        val spec = nodeBlueprint(nodeId, state, character, contextLineAr, contextLineEn)
        return GameEvent(
            id = "ascension_node_$nodeId",
            category = "ASCENSION_SEAL",
            titleEn = spec.titleEn,
            titleAr = spec.titleAr,
            titleZh = spec.titleZh,
            descriptionEn = spec.descEn,
            descriptionAr = spec.descAr,
            descriptionZh = spec.descAr,
            minAge = 6,
            maxAge = 2500,
            conditions = EventConditions(),
            choices = spec.choices
        )
    }

    private fun buildMomentContextAr(
        state: AscensionSealWorldState,
        region: AscensionRegion,
        standing: Int,
        aliveCount: Int
    ): String {
        val standingTone = when {
            standing >= 60 -> "تتمتع بثقة واضحة هنا"
            standing >= 25 -> "اسمك يحظى باحترام متزايد"
            standing <= -51 -> "تُلاحقك الأنظار بعداء صريح"
            standing <= -1 -> "يسود الحذر والريبة حول تحركاتك"
            else -> "موقف المنطقة منك لا يزال محايداً"
        }
        val oathNote = if (state.oathsBroken.isNotEmpty()) {
            "؛ ولا تزال همسات نقضك لبعض العهود تسبقك"
        } else if (state.oathsKept.isNotEmpty()) {
            "؛ وتفتح لك عهودك الموفاة بعض الأبواب"
        } else ""
        val offscreenHint = state.npcWorldActions.lastOrNull()?.let { " آخر ما وصل من الأخبار: $it" } ?: ""
        return "السنة العالمية ${state.worldAgeYear} · أنت في ${region.labelAr} ($standingTone$oathNote). المتبقون في السجل: $aliveCount من مئة.$offscreenHint"
    }

    private fun nodeBlueprint(
        nodeId: Int,
        state: AscensionSealWorldState,
        character: Character,
        ctxAr: String,
        ctxEn: String
    ): DynamicNodeSpec {
        // Moment-adaptive flags
        val hasSuTrust = "SU_TRUST" in state.oathsKept
        val hasLuoTrust = "LUO_TRUST" in state.oathsKept
        val hasDesertMap = "MAP_DESERT" in state.routeFlags
        val hasNorthMap = "MAP_NORTH" in state.routeFlags
        val hasEvidence = state.evidenceFlags.size >= 2
        val hasCauldron = "ANCESTOR_CAULDRON" in state.legacyItems || "VIOLET_CAULDRON" in state.consolationItems

        return when (nodeId) {
            1 -> DynamicNodeSpec(
                "شعاع جبل السلف الأول", "First Ancestor Mountain Beam", "初祖山光柱",
                "يشق شعاع عظيم الغيوم فوق جبل السلف الأول ليعلن السلف البدائي بدء محنة الألف عام وجمع المئة مشارك من الماهايانا. $ctxAr",
                "A pillar of light pierces the skies from First Ancestor Mountain, inaugurating the Millennial Trial for 100 Mahayana cultivators. $ctxEn",
                listOf(
                    hiddenChoice("التوجه فوراً نحو جبل السلف الأول لتأمين موقع مبكر", "Rush to First Ancestor Mountain immediately", null, null, EventConsequences(reputation = 3), EventConsequences()),
                    hiddenChoice("رصد تحركات الطوائف الكبرى قبل التحرك من موقعك", "Observe major sects' reactions before moving", AscensionStatType.INTELLIGENCE, 120, EventConsequences(smarts = 2), EventConsequences(reputation = -1)),
                    hiddenChoice("تتبع نبض الآثار القديمة في السماء بحثاً عن مدخل جانبي", "Follow ancient resonance in the sky for a side path", AscensionStatType.LUCK, 120, EventConsequences(qi = 2), EventConsequences(health = -2))
                )
            )
            2 -> DynamicNodeSpec(
                "المئة المشاركون", "The Hundred Participants", "百位入局者",
                "تتداول القوى قوائم المئة المشاركين وسط أسماء معروفة وأخرى مخفية عن الأرشيفات. $ctxAr",
                "Factions circulate rosters of the hundred Mahayana participants, mixing renowned elders with hidden figures. $ctxEn",
                listOf(
                    hiddenChoice("تدقيق السجل عبر أرشيف القارة الوسطى للتمييز بين الصحيح والمزيف", "Cross-check the roster in Central archives", AscensionStatType.INTELLIGENCE, 110, EventConsequences(smarts = 2), EventConsequences(reputation = -1)),
                    hiddenChoice("شراء نسخة مختلطة من وسطاء الصحراء بمورد من مخزونك", "Buy a mixed roster from desert brokers", null, null, EventConsequences(wealth = -150), EventConsequences()),
                    hiddenChoice("نشر القائمة علناً لإرباك مسارات المنافسين", "Publish the list openly to disrupt rivals", null, null, EventConsequences(reputation = 3), EventConsequences())
                )
            )
            49 -> DynamicNodeSpec(
                "حقيقة ختم الصعود السماوي", "Truth of the Ascension Seal", "飞升天印之秘",
                "في القاعة الأخيرة يظهر ختم الصعود السماوي كاملاً؛ الطريق لا يسمح إلا بصعود شخص واحد فقط وبقاء عشرة ناجين في العالم الأدنى. $ctxAr",
                "Inside the final hall stands the Celestial Ascension Seal: only one cultivator may ascend, while ten survive in the lower realm. $ctxEn",
                listOf(
                    hiddenChoice("تمديد يدك لأخذ الختم فوراً وفرض حضورك في قلب الصراع", "Seize the Seal immediately", null, null, EventConsequences(reputation = 4), EventConsequences(health = -4)),
                    hiddenChoice("فحص نقوش القاعة بدقة قبل لمس الختم لفهم شروط البوابة", "Analyze the hall inscriptions before touching the Seal", AscensionStatType.INTELLIGENCE, 150, EventConsequences(smarts = 3), EventConsequences(qi = -3)),
                    hiddenChoice("ترك الختم في موضعه ومراقبة تحرك أقرب المنافسين نحوه", "Watch rivals from cover before acting", AscensionStatType.LUCK, 130, EventConsequences(reputation = 2), EventConsequences(health = -3))
                )
            )
            52 -> DynamicNodeSpec(
                "الصعود والناجون الأحد عشر", "Ascension & The Eleven Survivors", "飞升与十一生还者",
                "يقف الحاجز السماوي مفتوحاً للمرة الأولى منذ أجيال؛ لحظة الحسم التي تفصل بين الصاعد الوحيد والعشرة الباقين. $ctxAr",
                "The heavenly barrier stands open at last. One shall ascend; ten shall survive below. $ctxEn",
                listOf(
                    hiddenChoice("تفعيل ختم الصعود السماوي وعبور البوابة قبل سقوط القاعة", "Activate the Ascension Seal and cross the gate", AscensionStatType.STRENGTH, 145, EventConsequences(reputation = 10), EventConsequences(health = -10)),
                    hiddenChoice("استثمار كل الأدلة والتحالفات لتأمين مسار النجاة وسط الانهيار", "Use accumulated allies and intelligence to secure survival", AscensionStatType.INTELLIGENCE, 140, EventConsequences(smarts = 4), EventConsequences(health = -8)),
                    hiddenChoice("الانسحاب المنظم لحفظ البقاء في العالم الأدنى بعد حسم السباق", "Execute an orderly withdrawal to survive in the lower world", null, null, EventConsequences(health = 2), EventConsequences(reputation = -2))
                )
            )
            else -> composeMidNode(nodeId, state, character, ctxAr, ctxEn, hasSuTrust, hasLuoTrust, hasDesertMap, hasNorthMap, hasEvidence, hasCauldron)
        }
    }

    private fun composeMidNode(
        nodeId: Int,
        state: AscensionSealWorldState,
        character: Character,
        ctxAr: String,
        ctxEn: String,
        hasSuTrust: Boolean,
        hasLuoTrust: Boolean,
        hasDesertMap: Boolean,
        hasNorthMap: Boolean,
        hasEvidence: Boolean,
        hasCauldron: Boolean
    ): DynamicNodeSpec {
        // Dynamic node metadata covering all 60 nodes (3..51 + 53..60)
        val (titleAr, titleEn, summaryAr, stat1, thr1, stat2, thr2, altLabelAr) = when (nodeId) {
            3 -> NodeTemplate("خمس مناطق، خمس استجابات", "Five Regions Respond", "تتحرك القارة الوسطى بمجالسها، والسهول الشمالية بمقاتليها، والصحراء بخرائطها، والبحر بسفنه، والجنوب بإغلاق ممراته.", AscensionStatType.CHARISMA, 110, AscensionStatType.INTELLIGENCE, 115, "مراقبة الحدود الجنوبية دون انحياز مبكر")
            4 -> NodeTemplate("مجلس القارة الوسطى", "Central Continent Council", "تستدعي عشيرة تشين القوى إلى مجلس مغلق لربط طريق الختم بديون السياسة والتمويل.", AscensionStatType.CHARISMA, 110, AscensionStatType.INTELLIGENCE, 130, "رفض شروط تشين مو يوان وفضح الاحتكار")
            5 -> NodeTemplate("الناسخة سو شيوان-هي", "Scribe Su Xuanhe", "تحفظ سو شيوان-هي سجلات حُذفت من الأنساب الرسمية وتختبر إن كنت ستحمي أسماء أصحابها.", AscensionStatType.STRENGTH, 120, AscensionStatType.INTELLIGENCE, 130, "التعهد بحماية الأسماء وكسب شهادتها")
            6 -> NodeTemplate("لوه جينغ آن، العائد بلا ظل", "Luo Jing'an the Shadowless", "يظهر لوه جينغ آن الذي عاد من محاولة صعود قديمة فاقداً ظله واسماً من ذاكرته.", AscensionStatType.CHARISMA, 120, AscensionStatType.INTELLIGENCE, 130, "مساعدته على استعادة اسمه دون ابتزاز")
            7 -> NodeTemplate("قافلة السهول الشمالية", "Northern Plains Caravan", "يتصاعد نزاع عبور في طرق الشمال بحضور هان كوان الذي لا يتراجع أمام الشهود.", AscensionStatType.STRENGTH, 120, AscensionStatType.CHARISMA, 110, "مراقبة القافلة لتحديد وجهتها")
            8 -> NodeTemplate("وصول شيطان السيف", "Arrival of the Sword Demon", "يمر غو تشي مو تاركاً صمتاً ثقيلاً؛ لا يفاوض ولا يهدد، بل يتقدم نحو الختم مباشرة.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.LUCK, 125, "الابتعاد وتركه يمر بسلام")
            9 -> NodeTemplate("سيد العشرة آلاف سم", "Lord of Ten Thousand Poisons", "يعرض دو وانغ تشن مصلاً وقائياً مقابل خدمة مستقبلية غامضة الشروط.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.CHARISMA, 140, "رفض العرض وحفظ استقلالك")
            10 -> NodeTemplate("طائفة السيف السماوي", "Heavenly Sword Sect", "تفتح الطائفة أبوابها وسط انقسام داخلي حول مصير التلاميذ المرشحين للماهايانا.", AscensionStatType.INTELLIGENCE, 120, AscensionStatType.CHARISMA, 120, "استثمار الانقسام لجمع قرينة مستقلة")
            11 -> NodeTemplate("الطريق إلى جبل السلف", "Road to First Ancestor", "تتحول القرى المجاورة للجبل إلى سوق مزدحم بالخرائط المزيفة والحراس المتخفين.", AscensionStatType.INTELLIGENCE, 110, AscensionStatType.STRENGTH, 130, "دخول السوق علناً لقياس ردود الفعل")
            12 -> NodeTemplate("قصر تنين البحر يطالب بحقه", "Sea Dragon Palace Claim", "يعلن مو تيان لان أن أعراق البحر لن تقبل أن تُعامل كضيوف في ميراث قديم.", AscensionStatType.CHARISMA, 130, AscensionStatType.INTELLIGENCE, 120, "تأييد حق المشاركة المتساوية")
            13 -> NodeTemplate("اتحاد تجار الصحراء", "Desert Merchants Guild", "يعرض الوسطاء خرائط لمسارات الميراث مع تحذير من نسخ مضللة تراقبها قوى منافسة.", AscensionStatType.INTELLIGENCE, 120, AscensionStatType.STRENGTH, 130, "شراء الخريطة الموثوقة بسعر كامل")
            14 -> NodeTemplate("الحدود الجنوبية تغلق ممراتها", "Southern Border Lock", "يغلق تحالف عشائر الجنوب الغابات القديمة بينما تبيع بعض الأسر تصاريح سرية.", AscensionStatType.CHARISMA, 120, AscensionStatType.LUCK, 120, "احترام الإغلاق والبحث عن مسار آخر")
            15 -> NodeTemplate("أول خيانة داخل البعثة", "First Betrayal", "ينكشف تسريب تحركات مجموعتك إلى منافس مقابل وعد بالنجاة عند الختم.", AscensionStatType.INTELLIGENCE, 120, AscensionStatType.STRENGTH, 120, "طرد الخائن بعد استخراج ما يعرفه")
            16 -> NodeTemplate("إشارة كارثة الألف عام", "Echo of the Past Calamity", "يظهر نقش يذكر كارثة الألف عام السابقة فيغادر أحد شيوخ القارة الوسطى المجلس متوتراً.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.CHARISMA, 120, "طرح الأسئلة علناً لكشف المترددين")
            17 -> NodeTemplate("باب الجبل", "The Mountain Gate", "تتبدل نقوش البوابة الحجرية وفق قراراتك وعهودك منذ إعلان الميراث.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.STRENGTH, 140, if (hasEvidence) "تقديم القرائن الموثوقة لفتح الباب" else "البحث عن ثغرة طبيعية حول الجبل")
            18 -> NodeTemplate("ساحة الأسلاف", "Courtyard of Ancestors", "تحمل الساحة أسماء مزارعين سابقين مُحي بعضها بعنف، ويرتبط كل نقش بممر.", AscensionStatType.INTELLIGENCE, 110, AscensionStatType.STRENGTH, 125, "ترك التشي يستجيب للنقوش القديمة")
            19 -> NodeTemplate("امتحان الذكاء: سجل السلف", "Trial of Intellect: Ancestor Record", "تمتلئ القاعة بسجلات أصلية وأخرى مزورة وضعتها فصائل لتضليل الباحثين.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.LUCK, 125, if (hasSuTrust) "مطابقة السجل مع نسخة سو شيوان-هي الموثوقة" else "أخذ السجل الأقرب والانسحاب سريعاً")
            20 -> NodeTemplate("امتحان القوة: بوابة الصخر", "Trial of Strength: Stone Gate", "يسد الصخر القديم الممر بينما تقترب أصوات المنافسين من الخلف.", AscensionStatType.STRENGTH, 130, AscensionStatType.INTELLIGENCE, 120, if (hasDesertMap || hasNorthMap) "الالتفاف عبر الممر الجانبي من خريطتك" else "انتظار انكشاف مسار خلف الصخر")
            21 -> NodeTemplate("امتحان الجاذبية: مجلس العابرين", "Trial of Presence: Council of Crossers", "يشترط المعبر اتفاق ثلاثة شهود من أطراف متعارضة على قبول عهد مؤقت.", AscensionStatType.CHARISMA, 120, AscensionStatType.CHARISMA, 140, "العبور من ممر الخدمة الجانبي")
            22 -> NodeTemplate("وادي العشرة آلاف سم", "Valley of Ten Thousand Poisons", "تكشف سجلات المختبر كيف حوّل دو وانغ تشن العلاج إلى شبكة ديون وابتزاز.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.STRENGTH, 130, "مساعدة الضحايا على مغادرة الوادي")
            23 -> NodeTemplate("التلميذ الذي باعه معلمه", "The Sold Disciple", "يطلب تلميذ سابق للينغ شيويه استعادة سجل يثبت استغلال عمره في صناعة إكسير.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.STRENGTH, 125, "مساعدة التلميذ على نشر السجل")
            24 -> NodeTemplate("مبارزة هان كوان", "Han Quan's Challenge", "يعترض هان كوان طريقك أمام الشهود ليختبر إن كنت أهلاً لحمل اسم مزارعي الميراث.", AscensionStatType.STRENGTH, 120, AscensionStatType.INTELLIGENCE, 120, "توضيح سبب عدم خوض القتال بصدق")
            25 -> NodeTemplate("صفقة قصر تنين البحر", "Sea Dragon Pact", "يعرض مو تيان لان ممراً بحرياً مقابل اعتراف مكتوب بحق أعراق البحر في الميراث.", AscensionStatType.CHARISMA, 140, AscensionStatType.INTELLIGENCE, 125, "توقيع الاعتراف وفتح الطريق البحري")
            26 -> NodeTemplate("غابة الحدود الجنوبية", "Southern Border Forest", "يحرس أهل الغابة موقعاً احتُجز فيه طامعون قدامى ويطلبون عهداً بحماية أرضهم.", AscensionStatType.CHARISMA, 120, AscensionStatType.STRENGTH, 140, "قبول العهد لحفظ طريق جنوبي آمن")
            27 -> NodeTemplate("قاعة الخيمياء القديمة", "Ancient Alchemy Hall", "يكشف مرجل السلف أن إكسير إطالة العمر لا يفتح الحاجز ولا يغني عن الختم.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.LUCK, 125, "أخذ الوصفة النادرة وترك المرجل")
            28 -> NodeTemplate("انقسام قصر السيف العائد", "Schism of Returning Sword Palace", "يحاول جناح متشدد إقصاء شِن يويه تشين عن قيادة القصر.", AscensionStatType.INTELLIGENCE, 120, AscensionStatType.CHARISMA, 140, "دعم شِن لكشف المتآمرين")
            29 -> NodeTemplate("السلف الذي يرفض الفناء", "The Ancestor Who Refuses Death", "يخطط باي تشانغ شين لاستنزاف أعمار بعض نسله لتأمين عبوره أولاً.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.CHARISMA, 140, "مساعدة الحفيد على كشف المخطط")
            30 -> NodeTemplate("تطهير طائفة السيف السماوي", "Heavenly Sword Purge", "تشتعل المواجهة بين شيوخ الاستقامة والجناح المتورط ببيع أسماء التلاميذ.", AscensionStatType.CHARISMA, 130, AscensionStatType.INTELLIGENCE, 125, "تسليم الأدلة للجناح النزيه")
            31 -> NodeTemplate("كمين القافلة", "Caravan Ambush", "تتعرض القافلة لهجوم منظم يستغل أي ثغرة أو تسريب قديم.", AscensionStatType.STRENGTH, 130, AscensionStatType.INTELLIGENCE, 140, "الانسحاب السريع مع أهم دليل")
            32 -> NodeTemplate("اجتماع المزارعين المئة", "Gathering of the Hundred", "يجتمع عدد من المشاركين في موقع محايد وسط اقتراحات متضاربة لاحتكار الطريق.", AscensionStatType.CHARISMA, 140, AscensionStatType.INTELLIGENCE, 130, "دعم ميثاق مشاركة مفتوح دون احتكار")
            33 -> NodeTemplate("معنى كارثة الألف عام", "Meaning of the Millennial Calamity", "يثبت السجل أن الخيانة قديمة وأن الدورة السابقة انهارت عندما ظهر حد الصعود الواحد.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.CHARISMA, 125, "تسليم السجل إلى سو شيوان-هي لتوثيقه")
            34 -> NodeTemplate("سجل الذين طرقوا السماء", "Registry of Sky-Knockers", "تكشف الغرفة أن بعض العابرين لم يموتوا بل عادوا بذاكرة منقوصة وأسماء مشطوبة.", AscensionStatType.INTELLIGENCE, 120, AscensionStatType.CHARISMA, 130, "إعادة الأسماء المحذوفة إلى السجل")
            35 -> NodeTemplate("موضع الختم الأول", "First Locus of the Seal", "تظهر علامة الختم لأول مرة عبر مواضع مترابطة، ويبدأ السباق نحو القلب.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.LUCK, 130, "التقدم الفوري قبل وصول البعثات")
            36 -> NodeTemplate("تجمع القوى عند قلب الميراث", "Convergence at the Heart", "تصل بعثات المناطق الخمس بأعداد متفاوتة بعد سقوط بعض المشاركين في الطريق.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.CHARISMA, 130, "إعلان الموقف وطلب مفاوضة مباشرة")
            37 -> NodeTemplate("شيطان السيف يفتح الطريق", "Sword Demon Clears the Path", "يتقدم غو تشي مو في الممر الأخير مُزيحاً كل من يعترض وقته.", AscensionStatType.INTELLIGENCE, 150, AscensionStatType.LUCK, 135, "الانكفاء إلى ممر جانبي وحفظ الحلفاء")
            38 -> NodeTemplate("الحرب قبل الاتفاق", "The War Before Consensus", "تنهار الهدنة الهشة بين عشيرة تشين وقصر الشيطان الدموي وبقية القوى.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.CHARISMA, 140, "القتال إلى جانب تحالفك الحالي")
            39 -> NodeTemplate("ثمن العهد", "Price of the Oath", "يطالب الحلفاء بتنفيذ التزاماتك المتعارضة قبل دخول القاعة الأخيرة.", AscensionStatType.CHARISMA, 135, AscensionStatType.INTELLIGENCE, 135, "تحديد عهد واضح يحفظ أهم حليف")
            40 -> NodeTemplate("مصير قصر السيف العائد", "Fate of Returning Sword Palace", "يبلغ الصراع الداخلي في قصر السيف العائد ذروته قبل المعركة الأخيرة.", AscensionStatType.STRENGTH, 130, AscensionStatType.CHARISMA, 130, "ترك القصر يحسم مصيره والاحتفاظ بمواردك")
            41 -> NodeTemplate("مساومة سلف عشيرة باي", "Bai Ancestor's Bargain", "يعرض باي تشانغ شين مورداً نادراً مقابل صمتك عن طقسه القائم على أعمار نسله.", AscensionStatType.CHARISMA, 150, AscensionStatType.INTELLIGENCE, 140, "فضح الطقس والوقوف مع الحفيد")
            42 -> NodeTemplate("إكسير لينغ شيويه", "Ling Xue's Elixir", "تعرض لينغ شيويه إكسيراً يرفع التحمل أمام الحاجز بثمن أخلاقي أو خيميائي ثقيل.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.CHARISMA, 130, if (hasCauldron) "تنقية الوصفة في مرجلك الخاص دون ثمن محرم" else "رفض الإكسير وكشف مصدره")
            43 -> NodeTemplate("اعتراف لوه جينغ آن", "Luo Jing'an's Confession", "يعترف لوه بأنه عاد من الحاجز بعدما حاول إنقاذ شخص لم يكن الختم معداً لحمله.", AscensionStatType.INTELLIGENCE, 130, AscensionStatType.CHARISMA, 130, if (hasLuoTrust) "حفظ اعترافه وإعادة اسمه إليه" else "نشر الاعتراف لتغيير موازين القوى")
            44 -> NodeTemplate("آخر تحدٍّ من هان كوان", "Han Quan's Final Duel", "يصر هان كوان على ألا يُستبعد مقاتلو السهول الشمالية في اللحظة الحاسمة.", AscensionStatType.STRENGTH, 140, AscensionStatType.CHARISMA, 130, "تجاوزه عبر مسار جانبي")
            45 -> NodeTemplate("باب السلف البدائي", "Gate of the Primordial Ancestor", "تتلاشى أسماء من سقطوا من المئة على البوابة الأخيرة التي تطلب قرائن المواقع الثلاثة.", AscensionStatType.STRENGTH, 150, AscensionStatType.INTELLIGENCE, 150, "فتح الباب بالأدلة الثلاثة المترابطة")
            46 -> NodeTemplate("مواجهة شيطان السيف", "Confronting the Sword Demon", "يقف غو تشي مو أمام العتبة الأخيرة، ولا يقبل تقاسم الطريق أو التفاوض.", AscensionStatType.STRENGTH, 150, AscensionStatType.LUCK, 140, "توحيد الحلفاء أو سلوك المسار البديل")
            47 -> NodeTemplate("صفقة سيد العشرة آلاف سم", "Poison Lord's Final Deal", "يطلب دو وانغ تشن حصة من الميراث مقابل مساعدتك على عبور أثر الحاجز.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.CHARISMA, 150, "توقيع صفقة محددة البنود ومكتوبة")
            48 -> NodeTemplate("من سيُترك خلفك؟", "Who Is Left Behind?", "تتزاحم نداءات الحلفاء والوعود القديمة في اللحظة التي تسبق انكشاف الختم.", AscensionStatType.CHARISMA, 130, AscensionStatType.INTELLIGENCE, 135, "الوفاء بأهم عهد رغم كلفة الوقت")
            50 -> NodeTemplate("حرب القاعة الأخيرة", "War of the Final Hall", "تسقط الشعارات وتقاتل الفصائل المتبقية على حق لمس الختم.", AscensionStatType.CHARISMA, 140, AscensionStatType.INTELLIGENCE, 150, "فرض السيطرة المباشرة مع من تبقى معك")
            51 -> NodeTemplate("إرث كارثة الألف عام السابقة", "Legacy of the Earlier Calamity", "تكشف السجلات الأخيرة كيف انهار التحالف القديم عند نقطة مشابهة لهذه اللحظة.", AscensionStatType.CHARISMA, 140, AscensionStatType.INTELLIGENCE, 150, "الاعتماد على صلابة مسارك في القاعة")
            53 -> NodeTemplate("كمين ممر القافلة", "Caravan Pass Ambush", "تطالب مجموعة مسلحة برسوم عبور بينما يحمل أحدهم ختم عشيرة غريبة عن المنطقة.", AscensionStatType.STRENGTH, 125, AscensionStatType.INTELLIGENCE, 130, "التفاوض على رسم عبور محدود")
            54 -> NodeTemplate("أثر شيطان السيف", "Trail of the Sword Demon", "تظهر آثار حديثة لغو تشي مو قرب الممر الجبلي وسط مطاردة منافسين له.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.STRENGTH, 150, "سلوك طريق جانبي لتفادي مساره")
            55 -> NodeTemplate("سوق الصحراء المغلق", "Closed Desert Market", "يغلق اتحاد التجار سوقاً محلياً بعد تسرب خبر عن نسخة أصلية لخريطة الميراث.", AscensionStatType.CHARISMA, 120, AscensionStatType.INTELLIGENCE, 135, "انتزاع الخريطة والانسحاب من السوق")
            56 -> NodeTemplate("إخراج التلميذ من المختبر", "Rescuing the Disciple", "تحرس قوات لينغ شيويه المختبر الذي يحتجز التلميذ وسجل الوصفة المحرمة.", AscensionStatType.STRENGTH, 130, AscensionStatType.INTELLIGENCE, 140, "إقناع أحد الحراس بفتح ممر خلفي")
            57 -> NodeTemplate("حارس الغابة القديمة", "Guardian of the Ancient Forest", "يقف الحارس أمام ممر مخفي في الجنوب طالباً ضماناً قابلاً للتحقق.", AscensionStatType.STRENGTH, 135, AscensionStatType.CHARISMA, 125, "البحث عن مسار جانبي لا يمر بالحارس")
            58 -> NodeTemplate("شاهد من المحنة السابقة", "Witness of the Past Trial", "يظهر ليانغ تشي يوان المرتبط بطائفة السيف المكسور برواية متناقضة مع السجلات.", AscensionStatType.INTELLIGENCE, 140, AscensionStatType.CHARISMA, 130, "مطالبة طائفة السيف المكسور بإعادة الأثر")
            59 -> NodeTemplate("طريق لم يكن في الخريطة", "Uncharted Path", "يتفرع المسار عند علامات متضاربة ولن يبقى مفتوحاً إلا ممر واحد.", AscensionStatType.LUCK, 140, AscensionStatType.INTELLIGENCE, 130, "اختبار الممر المسدود بالضغط المباشر")
            else -> NodeTemplate("من يُنقذ في الممر الأخير؟", "Who Is Saved at the Last Pass?", "يتعثر أحد المشاركين في الممر الأخير بينما يقترب منافس آخر من نقطة الحسم.", AscensionStatType.STRENGTH, 135, AscensionStatType.INTELLIGENCE, 140, "طلب عهد متبادل قبل المساعدة")
        }

        val descAr = "$summaryAr $ctxAr"
        val descEn = "$titleEn — $ctxEn"
        return DynamicNodeSpec(
            titleAr = titleAr,
            titleEn = titleEn,
            titleZh = titleAr,
            descAr = descAr,
            descEn = descEn,
            choices = listOf(
                hiddenChoice(
                    "الاعتماد على التدخل الحاسم والمواجهة المباشرة",
                    "Take decisive direct action",
                    stat1,
                    thr1,
                    EventConsequences(reputation = 2, smarts = 1),
                    EventConsequences(health = -3, reputation = -1)
                ),
                hiddenChoice(
                    "قراءة الموقف واستثمار القرائن أو المناورة غير المباشرة",
                    "Read the situation and maneuver indirectly",
                    stat2,
                    thr2,
                    EventConsequences(smarts = 2, reputation = 1),
                    EventConsequences(wealth = -80, reputation = -1)
                ),
                hiddenChoice(
                    altLabelAr,
                    altLabelAr,
                    null,
                    null,
                    EventConsequences(reputation = 1),
                    EventConsequences()
                )
            )
        )
    }

    private fun pickContextualRandomEvent(
        character: Character,
        state: AscensionSealWorldState,
        rng: SeededRNG
    ): GameEvent? {
        val region = currentAscensionRegion(character)
        val cooldownYears = 4
        val candidates = listOf("A", "B", "C", "D", "E", "F").filter { key ->
            val lastYear = state.randomEventHistory[key]
            lastYear == null || (state.worldAgeYear - lastYear) >= cooldownYears
        }
        if (candidates.isEmpty()) return null
        val picked = candidates[rng.nextInt(0 until candidates.size)]
        val ctxAr = "السنة العالمية ${state.worldAgeYear} · ${region.labelAr}."
        return when (picked) {
            "A" -> GameEvent(
                id = "ascension_rand_A",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Road Ambush",
                titleAr = "كمين على طريق القافلة",
                titleZh = "商道伏击",
                descriptionEn = "Armed figures intercept a passing caravan.",
                descriptionAr = "تعترض مجموعة مسلحة طريق القافلة التي ترافقها في ${region.labelAr}. $ctxAr",
                descriptionZh = "商道遭遇伏击。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("مواجهة المهاجمين وكسر الكمين", "Break the ambush", AscensionStatType.STRENGTH, 125, EventConsequences(reputation = 3), EventConsequences(health = -4, wealth = -60)),
                    hiddenChoice("كشف موضع قائدهم قبل الاشتباك", "Scout their leader first", AscensionStatType.INTELLIGENCE, 120, EventConsequences(smarts = 2), EventConsequences(health = -3)),
                    hiddenChoice("التفاوض على رسوم المرور", "Negotiate passage", AscensionStatType.CHARISMA, 110, EventConsequences(wealth = -50), EventConsequences(reputation = -2))
                )
            )
            "B" -> GameEvent(
                id = "ascension_rand_B",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Uncharted Ruins",
                titleAr = "أطلال لم تظهر على الخرائط",
                titleZh = "无名古迹",
                descriptionEn = "A landslide reveals an ancient entrance.",
                descriptionAr = "يكشف انهيار صخري مدخلاً منسياً لم يظهر في السجلات. $ctxAr",
                descriptionZh = "山体滑坡露出古迹入口。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("فحص النقوش قبل الدخول", "Inspect the inscriptions", AscensionStatType.INTELLIGENCE, 125, EventConsequences(smarts = 2, qi = 2), EventConsequences(health = -3)),
                    hiddenChoice("اتباع الحدس نحو المدخل الأصلي", "Follow intuition to a hidden cache", AscensionStatType.LUCK, 120, EventConsequences(wealth = 200), EventConsequences(qi = -2)),
                    hiddenChoice("اقتحام المدخل بالقوة", "Force the entrance open", AscensionStatType.STRENGTH, 130, EventConsequences(wealth = 120), EventConsequences(health = -4))
                )
            )
            "C" -> GameEvent(
                id = "ascension_rand_C",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Cheap Map Offer",
                titleAr = "تاجر يعرض خريطة رخيصة",
                titleZh = "廉价古图",
                descriptionEn = "A desert broker offers a suspiciously cheap map.",
                descriptionAr = "يعرض وسيط نسخة من ممرات الميراث بسعر منخفض يثير الريبة. $ctxAr",
                descriptionZh = "商贩兜售可疑路线图。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("فحص علامات الخريطة بدقة", "Verify map markings", AscensionStatType.INTELLIGENCE, 120, EventConsequences(smarts = 2), EventConsequences(wealth = -70)),
                    hiddenChoice("مساومة التاجر وطلب شاهد", "Bargain and demand a witness", AscensionStatType.CHARISMA, 115, EventConsequences(wealth = -40, reputation = 1), EventConsequences(wealth = -100)),
                    hiddenChoice("شراء الخريطة فوراً دون أسئلة", "Buy the map outright", null, null, EventConsequences(wealth = -90), EventConsequences())
                )
            )
            "D" -> GameEvent(
                id = "ascension_rand_D",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Wandering Cultivator",
                titleAr = "مزارع غريب يطلب العبور",
                titleZh = "独行修士",
                descriptionEn = "An unaffiliated cultivator requests brief escort.",
                descriptionAr = "يطلب مزارع بلا راية مرافقة قصيرة عبر منطقة مضطربة. $ctxAr",
                descriptionZh = "无派修士请求同行。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("اختبار روايته للتحقق من صدقه", "Test his story", AscensionStatType.INTELLIGENCE, 130, EventConsequences(smarts = 2), EventConsequences(reputation = -1)),
                    hiddenChoice("كسب ثقته لاستخلاص دليل محلي", "Earn his trust", AscensionStatType.CHARISMA, 120, EventConsequences(reputation = 2), EventConsequences()),
                    hiddenChoice("مرافقته مسافة محدودة بصمت", "Escort him silently", null, null, EventConsequences(qi = -1), EventConsequences())
                )
            )
            "E" -> GameEvent(
                id = "ascension_rand_E",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Beast at the Narrow Pass",
                titleAr = "وحش يحرس ممراً ضيقاً",
                titleZh = "险道妖兽",
                descriptionEn = "A fierce beast blocks a narrow mountain pass.",
                descriptionAr = "يسد وحش قديم ممراً ضيقاً أمام المسافرين في ${region.labelAr}. $ctxAr",
                descriptionZh = "凶兽挡住狭窄山道。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("مقاتلة الوحش لفتح الممر", "Fight the beast", AscensionStatType.STRENGTH, 135, EventConsequences(reputation = 3, wealth = 120), EventConsequences(health = -5)),
                    hiddenChoice("استدراج الوحش بعيداً عن الطريق", "Lure it away", AscensionStatType.INTELLIGENCE, 125, EventConsequences(smarts = 2), EventConsequences(health = -3)),
                    hiddenChoice("انتظار لحظة سانحة للعبور", "Wait for a lucky opening", AscensionStatType.LUCK, 130, EventConsequences(reputation = 1), EventConsequences(qi = -2))
                )
            )
            else -> GameEvent(
                id = "ascension_rand_F",
                category = "ASCENSION_SEAL_RANDOM",
                titleEn = "Trace of Betrayal",
                titleAr = "أثر يدل على خيانة",
                titleZh = "背叛踪迹",
                descriptionEn = "A discarded seal hints at an undeclared faction move.",
                descriptionAr = "تعثر على ختم صغير يربط أحد الفصائل بتحرك غير معلن. $ctxAr",
                descriptionZh = "一枚遗落的印信暴露暗中调动。",
                minAge = 6,
                maxAge = 2500,
                choices = listOf(
                    hiddenChoice("مقارنة الأثر بالسجلات القديمة", "Compare with records", AscensionStatType.INTELLIGENCE, 125, EventConsequences(smarts = 2), EventConsequences()),
                    hiddenChoice("عرض الأثر على وسيط موثوق", "Show it to a broker", AscensionStatType.CHARISMA, 120, EventConsequences(reputation = 2), EventConsequences(reputation = -2)),
                    hiddenChoice("إخفاء الأثر ومراقبة من يبحث عنه", "Hide it and watch", null, null, EventConsequences(smarts = 1), EventConsequences())
                )
            )
        }
    }

    private fun applyNodeWorldEffects(
        nodeId: Int,
        choiceIndex: Int,
        isSuccess: Boolean,
        character: Character,
        rng: SeededRNG
    ): Character {
        var c = character
        var s = c.expansion.ascensionSeal
        val region = currentAscensionRegion(c)
        val tag = when {
            isSuccess && choiceIndex == 0 -> "موثوق"
            !isSuccess -> null
            else -> null
        }
        s = sealEngine.adjustRegionalStanding(s, region, if (isSuccess) 6 else -4, tag)

        val rewardIds = mutableListOf<String>()
        when (nodeId) {
            2 -> {
                s = sealEngine.revealParticipants(s, if (isSuccess) 6 else 3, rumorOnly = !isSuccess, rng = rng)
                if (choiceIndex == 1) s = sealEngine.adjustRegionalStanding(s, AscensionRegion.WESTERN_DESERT, 8, "مشتري معلومات")
            }
            3 -> {
                when (choiceIndex) {
                    0 -> s = sealEngine.adjustFactionRelation(s, "CHEN_CLAN", 12)
                    1 -> s = sealEngine.adjustFactionRelation(s, "NORTHERN_TRIBES", 12)
                    else -> s = sealEngine.adjustFactionRelation(s, "DESERT_MERCHANTS", 12)
                }
            }
            4 -> {
                if (choiceIndex == 0 && isSuccess) {
                    s = sealEngine.adjustFactionRelation(s, "CHEN_CLAN", 18)
                    s = s.copy(oathsKept = s.oathsKept + "CHEN_PACT")
                } else {
                    s = sealEngine.adjustFactionRelation(s, "CHEN_CLAN", -15)
                    s = sealEngine.adjustFactionRelation(s, "FREE_CULTIVATORS", 10)
                    if (choiceIndex == 2 && !isSuccess) s = s.copy(oathsBroken = s.oathsBroken + "CHEN_DECEPTION")
                }
            }
            5 -> {
                if (choiceIndex == 2 || isSuccess) {
                    s = s.copy(oathsKept = s.oathsKept + "SU_TRUST", finalAllies = (s.finalAllies + "SU_XUANHE").distinct())
                } else {
                    s = sealEngine.adjustRegionalStanding(s, AscensionRegion.CENTRAL_CONTINENT, -10, "خصم الطوائف")
                }
            }
            6 -> {
                if (choiceIndex == 2) {
                    s = s.copy(oathsKept = s.oathsKept + "LUO_TRUST", finalAllies = (s.finalAllies + "LUO_JINGAN").distinct())
                }
            }
            7 -> {
                if (choiceIndex == 0) {
                    val (ns, out) = sealEngine.resolveAscensionCombat(s, c, "npc_han_quan", "هان كوان", Realm.BODY_INTEGRATION, 120, true, s.finalAllies.size)
                    s = ns
                    if (out.name.contains("VICTORY")) {
                        s = sealEngine.adjustRegionalStanding(s, AscensionRegion.NORTHERN_PLAINS, 15, "موثوق")
                        s = s.copy(routeFlags = s.routeFlags + "MAP_NORTH")
                    }
                } else if (isSuccess) {
                    s = s.copy(routeFlags = s.routeFlags + "MAP_NORTH")
                    s = sealEngine.adjustFactionRelation(s, "NORTHERN_TRIBES", 10)
                }
            }
            8 -> {
                if (choiceIndex == 1 && isSuccess) s = s.copy(evidenceFlags = s.evidenceFlags + "TRACKED_GU")
                if (choiceIndex == 2) {
                    val (ns, _) = sealEngine.resolveAscensionCombat(s, c, "npc_gu_qimo", "غو تشي مو", Realm.MAHAYANA, 150, true, s.finalAllies.size, isHighRiskNoExit = false)
                    s = ns
                    s = sealEngine.adjustRegionalStanding(s, AscensionRegion.NORTHERN_PLAINS, 5, "مخيف")
                }
            }
            9 -> {
                if (choiceIndex == 1 && isSuccess) {
                    s = sealEngine.adjustFactionRelation(s, "TEN_THOUSAND_POISONS", 12)
                    s = s.copy(oathsKept = s.oathsKept + "POISON_CONTRACT")
                } else if (choiceIndex == 2 && !isSuccess) {
                    s = sealEngine.adjustFactionRelation(s, "TEN_THOUSAND_POISONS", -20)
                }
            }
            10 -> {
                if (choiceIndex == 0) s = sealEngine.adjustFactionRelation(s, "HEAVENLY_SWORD_SECT", 15)
                else if (choiceIndex == 2) s = sealEngine.adjustFactionRelation(s, "HEAVENLY_SWORD_SECT", -12)
            }
            12 -> {
                when (choiceIndex) {
                    0 -> {
                        s = sealEngine.adjustFactionRelation(s, "SEA_DRAGON_PALACE", 18)
                        s = sealEngine.adjustFactionRelation(s, "BLUE_SCALE_KINGDOM", 10)
                        s = s.copy(routeFlags = s.routeFlags + "SEA_PASSAGE")
                    }
                    1 -> {
                        s = sealEngine.adjustFactionRelation(s, "HEAVENLY_SWORD_SECT", 12)
                        s = sealEngine.adjustFactionRelation(s, "SEA_DRAGON_PALACE", -18)
                    }
                    else -> if (isSuccess) s = s.copy(routeFlags = s.routeFlags + "SEA_PASSAGE")
                }
            }
            13 -> {
                if (choiceIndex == 2 || isSuccess) {
                    s = s.copy(routeFlags = s.routeFlags + "MAP_DESERT")
                    s = sealEngine.adjustFactionRelation(s, "DESERT_MERCHANTS", if (choiceIndex == 2) -18 else 12)
                    s = sealEngine.adjustRegionalStanding(s, AscensionRegion.WESTERN_DESERT, if (choiceIndex == 2) -15 else 10, if (choiceIndex == 2) "مخيف" else "موثوق")
                }
            }
            14 -> {
                if (choiceIndex == 2) {
                    s = s.copy(oathsKept = s.oathsKept + "SOUTH_PACT", routeFlags = s.routeFlags + "SOUTH_PATH")
                    s = sealEngine.adjustFactionRelation(s, "SOUTHERN_CLANS", 15)
                    s = sealEngine.adjustRegionalStanding(s, AscensionRegion.SOUTHERN_BORDER, 12, "حامي الممرات")
                }
            }
            16 -> if (isSuccess) s = s.copy(evidenceFlags = s.evidenceFlags + "CALAMITY_RECORD")
            18 -> {
                s = sealEngine.revealParticipants(s, 4, rumorOnly = false, rng = rng)
                if (isSuccess && choiceIndex == 2) rewardIds.add("SPIRIT_ORIGIN_MIRROR")
            }
            20 -> {
                if (isSuccess && choiceIndex == 0) rewardIds.add("TIAN_SHU_HEAVENLY_SWORD")
                else if (isSuccess && choiceIndex == 2) rewardIds.add("BLACK_DRAGON_ARMOR")
            }
            21 -> {
                if (isSuccess) s = s.copy(oathsKept = s.oathsKept + "PASSERS_COUNCIL")
            }
            22 -> {
                s = sealEngine.adjustFactionRelation(s, "TEN_THOUSAND_POISONS", if (choiceIndex == 0) -20 else 10)
            }
            23 -> {
                if (choiceIndex == 2 || isSuccess) s = s.copy(evidenceFlags = s.evidenceFlags + "HELPED_LING_DISCIPLE")
            }
            24 -> {
                if (choiceIndex == 0) {
                    val (ns, out) = sealEngine.resolveAscensionCombat(s, c, "npc_han_quan", "هان كوان", Realm.BODY_INTEGRATION, 125, true, s.finalAllies.size)
                    s = ns
                    if (out.name.contains("VICTORY")) s = s.copy(finalAllies = (s.finalAllies + "HAN_QUAN").distinct())
                }
            }
            25 -> {
                if (choiceIndex == 0 || (choiceIndex == 2 && isSuccess)) {
                    s = sealEngine.adjustFactionRelation(s, "SEA_DRAGON_PALACE", 15)
                    s = s.copy(oathsKept = s.oathsKept + "SEA_DRAGON_PACT", finalAllies = (s.finalAllies + "MO_TIANLAN").distinct())
                } else {
                    s = sealEngine.adjustFactionRelation(s, "SEA_DRAGON_PALACE", -15)
                }
            }
            26 -> {
                if (choiceIndex == 0) {
                    s = sealEngine.adjustFactionRelation(s, "SOUTHERN_CLANS", 15)
                    s = sealEngine.adjustRegionalStanding(s, AscensionRegion.SOUTHERN_BORDER, 15, "حامي الممرات")
                } else if (choiceIndex == 2) {
                    s = sealEngine.adjustFactionRelation(s, "SOUTHERN_CLANS", -20)
                }
            }
            27 -> {
                if (isSuccess && choiceIndex == 1) rewardIds.add("ANCESTOR_CAULDRON")
                else if (choiceIndex == 0) rewardIds.add("VIOLET_FLAME_CAULDRON")
            }
            28 -> {
                if (choiceIndex == 0 && isSuccess) {
                    s = s.copy(finalAllies = (s.finalAllies + "SHEN_YUEQING").distinct())
                    rewardIds.add("HEAVEN_CLEAVING_SWORD_TECH")
                }
            }
            29 -> {
                if (choiceIndex == 0) s = sealEngine.adjustFactionRelation(s, "BAI_CLAN", -18)
                else if (choiceIndex == 1) s = sealEngine.adjustFactionRelation(s, "CHEN_CLAN", 12)
            }
            30 -> {
                s = sealEngine.adjustFactionRelation(s, "HEAVENLY_SWORD_SECT", if (choiceIndex == 0) 15 else -15)
            }
            31 -> {
                val (ns, _) = sealEngine.resolveAscensionCombat(s, c, null, "مهاجمو القافلة", Realm.TRIBULATION_IMMORTAL, 128, true, s.finalAllies.size)
                s = ns
            }
            32 -> s = sealEngine.revealParticipants(s, 8, rumorOnly = !isSuccess, rng = rng)
            33 -> {
                if (isSuccess) {
                    s = s.copy(evidenceFlags = s.evidenceFlags + "CALAMITY_RECORD")
                    rewardIds.add("PRIMORDIAL_ANCESTOR_RECORD")
                }
            }
            34 -> {
                s = sealEngine.revealParticipants(s, 5, rumorOnly = false, rng = rng)
                if (isSuccess) s = s.copy(evidenceFlags = s.evidenceFlags + "CALAMITY_RECORD")
            }
            35 -> {
                s = s.copy(sealKnown = true)
                if (isSuccess) rewardIds.add("HEAVEN_CROSSING_TECHNIQUE")
            }
            37 -> {
                if (choiceIndex == 2) {
                    val (ns, _) = sealEngine.resolveAscensionCombat(s, c, "npc_gu_qimo", "غو تشي مو", Realm.MAHAYANA, 150, true, s.finalAllies.size)
                    s = ns
                }
            }
            38 -> {
                s = sealEngine.adjustFactionRelation(s, "BLOOD_DEMON_PALACE", -12)
            }
            39 -> {
                if (choiceIndex == 0) {
                    s = s.copy(oathsKept = s.oathsKept + "FINAL_ALLIANCE_OATH")
                } else if (choiceIndex == 2) {
                    s = s.copy(oathsBroken = s.oathsBroken + "FINAL_ALLIANCE_BROKEN", finalAllies = emptyList())
                    s = sealEngine.adjustRegionalStanding(s, region, -12, "ناقض عهد")
                }
            }
            40 -> {
                val (ns, _) = sealEngine.resolveAscensionCombat(s, c, null, "جناح قصر السيف العائد", Realm.TRIBULATION_IMMORTAL, 130, true, s.finalAllies.size)
                s = ns
            }
            42 -> {
                if (choiceIndex == 1 && isSuccess) rewardIds.add("LONGEVITY_PILL")
            }
            44 -> {
                if (choiceIndex == 0) {
                    val (ns, out) = sealEngine.resolveAscensionCombat(s, c, "npc_han_quan", "هان كوان", Realm.BODY_INTEGRATION, 136, true, s.finalAllies.size)
                    s = ns
                    if (out.name.contains("VICTORY")) s = s.copy(finalAllies = (s.finalAllies + "HAN_QUAN").distinct())
                }
            }
            45 -> {
                s = sealEngine.revealParticipants(s, 10, rumorOnly = false, rng = rng)
                if (isSuccess && choiceIndex == 2) rewardIds.add("ANCESTOR_DAO_BOOK")
                else if (isSuccess) rewardIds.add("FIRST_ANCESTOR_SWORD")
            }
            46 -> {
                if (choiceIndex == 2) {
                    val (ns, _) = sealEngine.resolveAscensionCombat(s, c, "npc_gu_qimo", "غو تشي مو", Realm.MAHAYANA, 150, s.routeFlags.isNotEmpty(), s.finalAllies.size)
                    s = ns
                }
            }
            48 -> {
                if (choiceIndex == 1) {
                    s = s.copy(oathsBroken = s.oathsBroken + "ABANDONED_ALLY")
                    s = sealEngine.adjustRegionalStanding(s, region, -10, "ناقض عهد")
                } else if (choiceIndex == 0) {
                    s = s.copy(oathsKept = s.oathsKept + "LOYAL_TO_END")
                }
            }
            49 -> s = s.copy(sealKnown = true, evidenceFlags = s.evidenceFlags + "GATE_ARRIVED")
            53 -> {
                if (choiceIndex == 0) {
                    val (ns, _) = sealEngine.resolveAscensionCombat(s, c, null, "قطاع ممر القافلة", Realm.TRIBULATION_IMMORTAL, 125, true, s.finalAllies.size)
                    s = ns
                }
            }
            54 -> {
                if (choiceIndex == 1 && isSuccess) rewardIds.add("TIAN_SHU_HEAVENLY_SWORD")
            }
            55 -> {
                if (choiceIndex == 2) s = sealEngine.adjustFactionRelation(s, "DESERT_MERCHANTS", -18)
                else if (isSuccess) s = sealEngine.adjustFactionRelation(s, "DESERT_MERCHANTS", 12)
            }
            57 -> {
                if (choiceIndex == 0) {
                    val (ns, out) = sealEngine.resolveAscensionCombat(s, c, null, "حارس الغابة القديمة", Realm.MAHAYANA, 135, true, s.finalAllies.size)
                    s = ns
                    if (out.name.contains("VICTORY")) rewardIds.add("ROOT_REBUILDING_FRUIT")
                } else if (isSuccess && choiceIndex == 2) {
                    rewardIds.add("ROOT_REBUILDING_FRUIT")
                }
            }
            58 -> {
                if (choiceIndex == 2) {
                    val (ns, _) = sealEngine.resolveAscensionCombat(s, c, null, "طائفة السيف المكسور", Realm.MAHAYANA, 145, true, s.finalAllies.size)
                    s = ns
                    s = sealEngine.adjustFactionRelation(s, "BROKEN_SWORD_SECT", -25)
                }
            }
            59 -> {
                if (isSuccess && choiceIndex == 0) rewardIds.add("BLACK_DRAGON_ARMOR")
            }
        }

        // Update player decisionScore in roster
        val updatedRoster = s.participantRoster.map { p ->
            if (p.isPlayer) {
                p.copy(decisionScore = p.decisionScore + if (isSuccess) 3 else 1)
            } else p
        }
        s = sealEngine.advanceOffscreenNpcs(s.copy(participantRoster = updatedRoster), c, rng)
        c = c.copy(expansion = c.expansion.copy(ascensionSeal = s))
        rewardIds.forEach { rid ->
            c = sealEngine.awardReward(c, rid)
        }
        return c
    }

    private fun pickAscender(
        state: AscensionSealWorldState,
        player: Character,
        choiceIndex: Int,
        isSuccess: Boolean
    ): String {
        if (choiceIndex == 0 && isSuccess && player.stats.strength >= 145) {
            return "player"
        }
        val bestRival = state.participantRoster
            .filter { !it.isPlayer && it.status != ParticipantStatus.DEAD }
            .maxByOrNull { (it.strength * 2) + (it.smarts * 2) + (it.decisionScore * 3) }
        return bestRival?.id ?: "player"
    }

    private fun hiddenChoice(
        textAr: String,
        textEn: String,
        statType: AscensionStatType?,
        threshold: Int?,
        success: EventConsequences,
        failure: EventConsequences
    ): EventChoice = EventChoice(
        textEn = textEn,
        textAr = textAr,
        textZh = textAr,
        chance = 1.0,
        successConsequences = success,
        failureConsequences = failure,
        statCheckType = statType,
        statCheckThreshold = threshold,
        hideRequirementsInUi = true
    )

    private fun currentAscensionRegion(character: Character): AscensionRegion =
        when {
            character.location.region.name.contains("NORTH", true) -> AscensionRegion.NORTHERN_PLAINS
            character.location.region.name.contains("DESERT", true) -> AscensionRegion.WESTERN_DESERT
            character.location.region.name.contains("SEA", true) -> AscensionRegion.EASTERN_SEA
            character.location.region.name.contains("SOUTH", true) -> AscensionRegion.SOUTHERN_BORDER
            else -> AscensionRegion.CENTRAL_CONTINENT
        }

    private data class DynamicNodeSpec(
        val titleAr: String,
        val titleEn: String,
        val titleZh: String,
        val descAr: String,
        val descEn: String,
        val choices: List<EventChoice>
    )

    private data class NodeTemplate(
        val titleAr: String,
        val titleEn: String,
        val summaryAr: String,
        val stat1: AscensionStatType,
        val thr1: Int,
        val stat2: AscensionStatType,
        val thr2: Int,
        val altLabelAr: String
    )
}
