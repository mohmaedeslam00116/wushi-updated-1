package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.NpcActionKind

/**
 * Chronicle (AI Phase 1, WP-C): the permanent, player-readable history.
 *
 * Entries are trilingual and importance-scored (1 = tavern talk,
 * 3 = shakes the Jianghu). The list is capped at [AiTuning.MAX_CHRONICLE]
 * with importance-first retention: when space runs out the least important,
 * oldest lines are forgotten first, so a long life keeps its turning
 * points instead of its most recent trivia. Appending is idempotent for an
 * identical entry, so re-running a tick never duplicates history.
 */
object ChronicleEngine {

    /** Severity (0..100) -> chronicle importance (1..3). */
    fun importanceForSeverity(severity: Int): Int = when {
        severity >= 80 -> 3
        severity >= 50 -> 2
        else -> 1
    }

    /**
     * Append [entry] to a chronicle list: exact duplicates are ignored,
     * the result is chronological (stable for same-age entries) and pruned
     * to [cap] importance-first.
     */
    fun appendEntry(
        entries: List<ChronicleEntry>,
        entry: ChronicleEntry,
        cap: Int = AiTuning.MAX_CHRONICLE
    ): List<ChronicleEntry> {
        val normalized = entry.copy(importance = entry.importance.coerceIn(1, 3))
        if (entries.any { sameEntry(it, normalized) }) return prune(entries, cap)
        return prune(entries + normalized, cap)
    }

    /** Append [entry] to the character's persisted chronicle. */
    fun append(character: Character, entry: ChronicleEntry): Character {
        val ai = character.expansion.ai
        val updated = appendEntry(ai.chronicle, entry)
        if (updated == ai.chronicle) return character
        return character.copy(expansion = character.expansion.copy(ai = ai.copy(chronicle = updated)))
    }

    /**
     * Importance-first prune: while over [cap], drop the entry with the
     * lowest importance, then the oldest age, then the earliest position.
     * Survivors keep chronological order.
     */
    fun prune(
        entries: List<ChronicleEntry>,
        cap: Int = AiTuning.MAX_CHRONICLE
    ): List<ChronicleEntry> {
        val limit = cap.coerceAtLeast(0)
        if (limit == 0) return emptyList()
        if (entries.size <= limit) return entries.sortedBy { it.age }
        // Single pass: rank once (lowest importance, oldest, earliest),
        // drop the excess, keep survivors chronological.
        val dropIndices = entries.indices
            .sortedWith(
                compareBy<Int>(
                    { entries[it].importance.coerceIn(1, 3) },
                    { entries[it].age },
                    { it }
                )
            )
            .take(entries.size - limit)
            .toSet()
        return entries.filterIndexed { index, _ -> index !in dropIndices }
            .sortedBy { it.age }
    }

    /** Trilingual chronicle line for a recorded (or leaked) deed. */
    fun deedEntry(characterName: String, deed: DeedRecord, leaked: Boolean = false): ChronicleEntry {
        val (en, ar, zh) = kindPhrase(deed.kind)
        val name = characterName.ifBlank { "The wanderer" }
        return ChronicleEntry(
            age = deed.age,
            kind = if (leaked) "DEED_LEAKED" else "DEED",
            actorId = deed.actorId,
            deedId = deed.id,
            textEn = if (leaked) {
                "Word finally leaked out: at ${deed.age}, $name $en."
            } else {
                "At ${deed.age}, $name $en."
            },
            textAr = if (leaked) {
                "تسرّب الخبر أخيرًا: في سن ${deed.age}، $name $ar."
            } else {
                "في سن ${deed.age}، $name $ar."
            },
            textZh = if (leaked) {
                "消息终究走漏：${deed.age}岁时，$name$zh。"
            } else {
                "${deed.age}岁时，$name$zh。"
            },
            importance = importanceForSeverity(deed.severity)
        )
    }

    /**
     * Hinted intentions: telegraphed NPC plans ([com.example.data.model.NpcAgentState.intent])
     * rendered as chronicle-style lines the UI can surface as rumors of
     * intent. Stale hints (older than [AiTuning.INTENT_MAX_YEARS]) and
     * blank intents are skipped; hostile preparations rank first.
     * These are hints only — appending them is the caller's choice.
     */
    fun hintedIntentions(character: Character, limit: Int = 3): List<ChronicleEntry> {
        val age = character.currentAge
        return character.expansion.ai.npcAgents
            .filter { it.intent.isNotBlank() }
            .filter { age - it.intentSinceAge in 0..AiTuning.INTENT_MAX_YEARS }
            .mapNotNull { agent ->
                val action = NpcActionKind.entries.firstOrNull { it.name == agent.intent }
                    ?: return@mapNotNull null
                val (en, ar, zh) = intentPhrase(action)
                ChronicleEntry(
                    age = age,
                    kind = "INTENT_HINT",
                    actorId = agent.npcId,
                    deedId = "",
                    textEn = "Word is ${agent.npcId} $en.",
                    textAr = "يُقال إن ${agent.npcId} $ar.",
                    textZh = "风闻${agent.npcId}$zh。",
                    importance = when (action) {
                        NpcActionKind.REVENGE, NpcActionKind.HARM_PLAYER -> 3
                        NpcActionKind.AID_PLAYER, NpcActionKind.GIFT,
                        NpcActionKind.REPAY_FAVOR, NpcActionKind.CHALLENGE_RIVAL -> 2
                        else -> 1
                    }
                ) to agent.intentSinceAge
            }
            .sortedWith(
                compareByDescending<Pair<ChronicleEntry, Int>> { it.first.importance }
                    .thenByDescending { it.second }
                    .thenBy { it.first.actorId }
            )
            .take(limit.coerceIn(0, 10))
            .map { it.first }
    }

    /** Verb phrase per deed kind, as (en, ar, zh) following the actor's name. */
    fun kindPhrase(kind: DeedKind): Triple<String, String, String> = when (kind) {
        DeedKind.RESCUE -> Triple("rescued someone in mortal danger", "أنقذ شخصًا من خطر مميت", "救人于危难")
        DeedKind.MERCY -> Triple("showed mercy when vengeance was within reach", "عفا حين كان الانتقام في متناوله", "在可报仇时选择宽恕")
        DeedKind.BETRAYAL -> Triple("betrayed a trust", "خان ثقةً وُضعت فيه", "辜负了一份信任")
        DeedKind.THEFT -> Triple("stole what was not theirs", "سرق ما ليس له", "窃取了不属于自己的东西")
        DeedKind.MURDER -> Triple("took a life", "أزهق روحًا", "夺走了一条性命")
        DeedKind.DUEL_WIN -> Triple("won a duel before witnesses", "فاز في مبارزة أمام الشهود", "在众目睽睽下赢得决斗")
        DeedKind.DUEL_LOSS -> Triple("lost a duel before witnesses", "خسر مبارزة أمام الشهود", "在众目睽睽下输掉决斗")
        DeedKind.GENEROSITY -> Triple("gave generously without being asked", "أعطى بسخاء دون أن يُطلب منه", "未待人求便慷慨相赠")
        DeedKind.OATH_KEPT -> Triple("kept a sworn oath at real cost", "وفى بقسمٍ رغم كلفته", "不惜代价信守誓言")
        DeedKind.OATH_BROKEN -> Triple("broke a sworn oath", "نقض قسمًا أقسمه", "违背了立下的誓言")
        DeedKind.SECT_SERVICE -> Triple("served the sect with distinction", "خدم طائفته بامتياز", "为门派立下功劳")
        DeedKind.SECT_DEFIANCE -> Triple("defied the sect openly", "تحدّى طائفته علنًا", "公然违抗门派")
        DeedKind.TEACHING -> Triple("taught another the way of the fist", "علّم غيره طريق القبضة", "授人以拳法之道")
        DeedKind.HUMILIATION -> Triple("humiliated another before the Jianghu", "أهان غيره أمام أهل الجيانغهو", "当众羞辱了他人")
        DeedKind.CRIME -> Triple("committed a crime the law remembers", "ارتكب جريمة لا ينساها القانون", "犯下了律法难忘的罪行")
        DeedKind.HELP -> Triple("lent a hand where it mattered", "مدّ يد العون حيث احتيج إليها", "在关键处伸出援手")
        DeedKind.HARM -> Triple("did real harm to another", "ألحق أذى حقيقيًا بغيره", "对他人造成了实实在在的伤害")
        DeedKind.NEUTRAL -> Triple("was seen doing something people still mention", "شوهد يفعل ما زال الناس يذكرونه", "做了一件至今仍被人提起的事")
    }

    private fun intentPhrase(action: NpcActionKind): Triple<String, String, String> = when (action) {
        NpcActionKind.CULTIVATE -> Triple("is in closed-door cultivation", "في خلوة تدريب مغلقة", "正在闭关修炼")
        NpcActionKind.TRAIN_DISCIPLE -> Triple("is raising a disciple in earnest", "يربّي تلميذًا بجدّية", "正在用心培养弟子")
        NpcActionKind.SCHEME -> Triple("is quietly scheming something", "يدبّر شيئًا في الخفاء", "正在暗中谋划")
        NpcActionKind.AID_PLAYER -> Triple("means to lend you aid", "ينوي مدّ يد العون لك", "有意相助于你")
        NpcActionKind.HARM_PLAYER -> Triple("means you harm", "يضمر لك الأذى", "对你心怀恶意")
        NpcActionKind.SPREAD_WORD -> Triple("is spreading word about you", "ينشر الكلام عنك", "正在散布关于你的消息")
        NpcActionKind.SEEK_RESOURCE -> Triple("is hunting a rare resource", "يبحث عن مورد نادر", "正在寻觅稀有资源")
        NpcActionKind.CHALLENGE_RIVAL -> Triple("is preparing to challenge a rival", "يستعد لتحدّي خصم", "正在准备挑战对手")
        NpcActionKind.LIE_LOW -> Triple("has gone quiet and lies low", "اختفى عن الأنظار ويلزم الصمت", "已销声匿迹，蛰伏不出")
        NpcActionKind.COURT_ALLY -> Triple("is courting a new ally", "يسعى لكسب حليف جديد", "正在结交新盟友")
        NpcActionKind.GIFT -> Triple("is preparing a gift", "يجهّز هدية", "正在准备一份礼物")
        NpcActionKind.REVENGE -> Triple("is preparing revenge", "يستعد للانتقام", "正在筹备复仇")
        NpcActionKind.RECRUIT -> Triple("is recruiting followers", "يجنّد أتباعًا", "正在招揽门人")
        NpcActionKind.MIGRATE -> Triple("means to leave these lands", "ينوي مغادرة هذه الديار", "有意离开此地")
        NpcActionKind.REPAY_FAVOR -> Triple("means to repay a favor", "ينوي ردّ جميل", "有意报恩")
    }

    private fun sameEntry(a: ChronicleEntry, b: ChronicleEntry): Boolean =
        a.age == b.age && a.kind == b.kind && a.actorId == b.actorId &&
            a.deedId == b.deedId && a.textEn == b.textEn
}
