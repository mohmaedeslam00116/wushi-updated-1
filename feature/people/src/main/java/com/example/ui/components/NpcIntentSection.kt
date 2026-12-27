package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentGoal
import com.example.data.model.AgentMemory
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.NpcRelationship
import com.example.data.model.PersonalityAxis
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.abs

/**
 * WP-E (AI Phase 1): per-NPC hinted intention + strongest memory, for the
 * people detail pages.
 *
 * Read-only over [Character]: renders from the [npc]'s agent state in
 * `character.expansion.ai.npcAgents` — the telegraphed `intent`, the
 * highest-salience [AgentMemory], the leading long-term goal, and the
 * dominant personality axis when one stands out. Intentions are phrased
 * as whispers ("word is…"), never as certainties.
 *
 * Renders nothing when this NPC has no agent state yet, so the integrator
 * can place it unconditionally inside `NpcDetailInspector` /
 * `NpcDetailPage`. When an agent exists but nothing is telegraphed, the
 * card says so plainly instead of disappearing.
 */
@Composable
fun NpcIntentSection(
    character: Character,
    npc: NpcRelationship,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current

    val agent = remember(character.expansion.ai.npcAgents, npc.npcId) {
        character.expansion.ai.npcAgents.find { it.npcId == npc.npcId }
    } ?: return

    val strongestMemory = remember(agent.memories) {
        agent.memories.maxWithOrNull(
            compareBy<AgentMemory> { it.salience }.thenBy { abs(it.valence) }
        )
    }
    val leadingGoal = remember(agent.goals) {
        agent.goals.maxByOrNull { it.progress }
    }
    val dominantAxis = remember(agent.personality) {
        agent.personality.entries
            .mapNotNull { (name, score) ->
                runCatching { PersonalityAxis.valueOf(name) }.getOrNull()?.let { it to score }
            }
            .maxByOrNull { it.second }
            ?.takeIf { it.second >= 65 }
    }
    val targetNames = remember(character.relationships) {
        character.relationships.associate { it.npcId to it.name }
    }

    val intent = agent.intent.uppercase()
    val accent = npcIntentAccent(intent, palette)

    WuxiaSurfaceCard(
        borderColor = accent.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("npc_intent_section_${npc.npcId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SealStamp(text = "意", size = 28.dp, rotationDeg = -5f)
                Text(
                    text = npcIntentTri(lang, "Hinted Intention", "نية مُلمَّحة", "隐约心思"),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                dominantAxis?.let { (axis, _) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.elevated,
                        shadowElevation = 0.dp,
                        border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = personalityAxisLabel(axis, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Telegraphed intent, or an honest quiet line.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(17.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (intent.isBlank()) {
                            npcIntentTri(
                                lang,
                                "${npc.name} shows no readable intention right now — whatever they plan, they keep it behind their eyes.",
                                "${npc.name} لا يُظهر نية مقروءة الآن — مهما خطط، يخفيه خلف عينيه.",
                                "${npc.name}此刻心思难测——无论谋划什么，都藏在眼底。"
                            )
                        } else {
                            npcIntentWhisper(npc.name, intent, lang)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    if (intent.isNotBlank() && agent.intentSinceAge > 0) {
                        Text(
                            text = npcIntentSinceLabel(
                                agent.intentSinceAge,
                                character.currentAge,
                                lang,
                                arabicNumerals
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary
                        )
                    }
                }
            }

            strongestMemory?.let { memory ->
                CloudDivider(color = palette.accentGold.copy(alpha = 0.4f))
                NpcStrongestMemoryLine(
                    memory = memory,
                    npcName = npc.name,
                    playerName = character.name,
                    targetNames = targetNames,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }

            leadingGoal?.let { goal ->
                NpcLeadingGoalLine(
                    goal = goal,
                    targetNames = targetNames,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun NpcStrongestMemoryLine(
    memory: AgentMemory,
    npcName: String,
    playerName: String,
    targetNames: Map<String, String>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val valence = memory.valence.coerceIn(-100, 100)
    val tint = when {
        valence >= 15 -> palette.positiveText
        valence <= -15 -> palette.dangerText
        else -> palette.accentGold
    }
    val subjectName = when {
        memory.subjectId.isBlank() || memory.subjectId == "player" -> null
        else -> targetNames[memory.subjectId] ?: humanizeNpcIntentId(memory.subjectId)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = when {
                valence >= 15 -> Icons.Default.Favorite
                valence <= -15 -> Icons.Default.HeartBroken
                else -> Icons.Default.History
            },
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = npcIntentTri(lang, "Remembers most", "أقوى ما يتذكره", "记忆最深"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = strongestMemorySentence(memory, npcName, playerName, subjectName, lang, arabicNumerals),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.base)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((memory.salience.coerceIn(0, 100)) / 100f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(tint)
                    )
                }
                Text(
                    text = salienceWord(memory.salience, lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NpcLeadingGoalLine(
    goal: AgentGoal,
    targetNames: Map<String, String>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val targetName = when {
        goal.targetId.isBlank() -> null
        goal.targetId == "player" -> npcIntentTri(lang, "you", "أنت", "你")
        else -> targetNames[goal.targetId] ?: humanizeNpcIntentId(goal.targetId)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = npcIntentTri(lang, "Long pursuit", "مسعى طويل", "长久所求"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.accentGold
            )
            Text(
                text = agentGoalLabel(goal.kind.name, targetName, lang),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${formatNumber(goal.progress.coerceIn(0, 100), arabicNumerals)}%",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
        LinearProgressIndicator(
            progress = { (goal.progress.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = palette.accentGold.copy(alpha = 0.8f),
            trackColor = palette.base
        )
    }
}

// ---------------------------------------------------------------------------
// Trilingual labels (existing pattern: inline when(lang), no string resources)
// ---------------------------------------------------------------------------

private fun npcIntentTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private fun humanizeNpcIntentId(id: String): String =
    id.removePrefix("sect_").removePrefix("npc_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { id }

private fun npcIntentSinceLabel(
    sinceAge: Int,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val years = (currentAge - sinceAge).coerceAtLeast(0)
    return when {
        years == 0 -> npcIntentTri(lang, "Stirring this year", "يتحرك هذا العام", "今年初有动静")
        years == 1 -> npcIntentTri(lang, "Stirring since last year", "يتحرك منذ العام الماضي", "自去年起便有动静")
        else -> when (lang) {
            AppLanguage.ARABIC -> "يتحرك منذ ${formatNumber(years, arabicNumerals)} سنوات"
            AppLanguage.ENGLISH -> "Stirring for ${formatNumber(years, arabicNumerals)} years"
            AppLanguage.CHINESE -> "已暗中筹谋${formatNumber(years, arabicNumerals)}年"
        }
    }
}

private fun npcIntentAccent(intent: String, palette: WuxiaPalette): Color = when (intent) {
    "HARM_PLAYER", "REVENGE" -> palette.dangerText
    "SCHEME", "CHALLENGE_RIVAL" -> palette.warningText
    "AID_PLAYER", "REPAY_FAVOR", "GIFT", "SPREAD_WORD" -> palette.positiveText
    else -> palette.accentGold
}

// Keys are NpcActionKind names; phrasing stays a whisper, never a certainty.
private fun npcIntentWhisper(name: String, intent: String, lang: AppLanguage): String =
    when (intent) {
        "HARM_PLAYER" -> npcIntentTri(lang, "Word is $name is quietly preparing to move against you.", "يُقال إن $name يستعد بهدوء للتحرك ضدك.", "听说${name}正悄悄准备对你下手。")
        "REVENGE" -> npcIntentTri(lang, "$name has been asking after your whereabouts — old scores are being counted.", "$name يسأل عن مكانك — حسابات قديمة تُصفّى.", "${name}四处打听你的下落——旧账正在清算。")
        "SCHEME" -> npcIntentTri(lang, "$name is weaving something in the shadows; your name keeps surfacing.", "$name ينسج شيئاً في الظل؛ واسمك يتردد.", "${name}在暗处谋划着什么；你的名字频频出现。")
        "CHALLENGE_RIVAL" -> npcIntentTri(lang, "$name is sharpening for a challenge — pride demands an audience.", "$name يستعد لتحدٍّ — الكبرياء يطلب جمهوراً.", "${name}正磨剑备战——傲气需要观众。")
        "AID_PLAYER" -> npcIntentTri(lang, "$name seems ready to stand with you when it matters.", "يبدو أن $name مستعد للوقوف معك حين يهم الأمر.", "${name}似乎准备在关键时刻与你站在一起。")
        "REPAY_FAVOR" -> npcIntentTri(lang, "$name has not forgotten what you did — a repayment is being prepared.", "$name لم ينسَ ما فعلته — ردٌّ للجميل يُجهَّز.", "${name}没有忘记你的恩情——正在准备报答。")
        "GIFT" -> npcIntentTri(lang, "$name is preparing a gift with your name on it.", "$name يُجهّز هدية تحمل اسمك.", "${name}正备一份写着你名字的礼物。")
        "SPREAD_WORD" -> npcIntentTri(lang, "$name has been telling your story in the teahouses.", "$name يروي قصتك في المقاهي.", "${name}在茶馆里讲述你的故事。")
        "COURT_ALLY" -> npcIntentTri(lang, "$name is courting allies — and watching who you stand with.", "$name يستقطب الحلفاء — ويراقب مع من تقف.", "${name}正在拉拢盟友——也在留意你的立场。")
        "RECRUIT" -> npcIntentTri(lang, "$name is gathering people; an invitation may reach you.", "$name يجمع الأنصار؛ وقد تصلك دعوة.", "${name}正在招揽人手；邀约或许将至。")
        "TRAIN_DISCIPLE" -> npcIntentTri(lang, "$name is pouring years into a disciple's training.", "$name يسكب سنواته في تدريب تلميذ.", "${name}正倾注心血培养弟子。")
        "SEEK_RESOURCE" -> npcIntentTri(lang, "$name is hunting for something rare — and may cross your path.", "$name يطارد شيئاً نادراً — وقد يتقاطع مع طريقك.", "${name}在寻觅稀罕之物——或与你狭路相逢。")
        "MIGRATE" -> npcIntentTri(lang, "$name is packing for a long road away from here.", "$name يحزم أمتعته لطريق طويل بعيداً عن هنا.", "${name}正收拾行装，准备远行。")
        "LIE_LOW" -> npcIntentTri(lang, "$name has gone quiet, keeping well out of sight.", "$name صمت واختفى عن الأنظار.", "${name}沉寂下来，避人耳目。")
        "CULTIVATE" -> npcIntentTri(lang, "$name has withdrawn to cultivate in earnest.", "$name انسحب للزراعة بجدية.", "${name}已闭关潜心修炼。")
        else -> npcIntentTri(lang, "$name is up to something — the teahouses are guessing.", "$name يدبّر شيئاً — والمقاهي تخمّن.", "${name}有所图谋——茶馆里众说纷纭。")
    }

private fun deedKindPhrase(kind: DeedKind, lang: AppLanguage): String = when (kind) {
    DeedKind.RESCUE -> npcIntentTri(lang, "a rescue", "عملية إنقاذ", "一次相救")
    DeedKind.MERCY -> npcIntentTri(lang, "an act of mercy", "فعل رحمة", "一次宽恕")
    DeedKind.BETRAYAL -> npcIntentTri(lang, "a betrayal", "خيانة", "一次背叛")
    DeedKind.THEFT -> npcIntentTri(lang, "a theft", "سرقة", "一次盗窃")
    DeedKind.MURDER -> npcIntentTri(lang, "a killing", "قتلاً", "一次杀戮")
    DeedKind.DUEL_WIN -> npcIntentTri(lang, "a duel won", "مبارزة فاز بها", "一场胜出的决斗")
    DeedKind.DUEL_LOSS -> npcIntentTri(lang, "a duel lost", "مبارزة خسرها", "一场落败的决斗")
    DeedKind.GENEROSITY -> npcIntentTri(lang, "an act of generosity", "فعل كرم", "一次慷慨")
    DeedKind.OATH_KEPT -> npcIntentTri(lang, "an oath kept", "عهداً أُوفي به", "一次守誓")
    DeedKind.OATH_BROKEN -> npcIntentTri(lang, "an oath broken", "عهداً نُكث", "一次毁约")
    DeedKind.SECT_SERVICE -> npcIntentTri(lang, "service to a sect", "خدمة لطائفة", "为门派效力")
    DeedKind.SECT_DEFIANCE -> npcIntentTri(lang, "defiance of a sect", "تحدياً لطائفة", "忤逆门派")
    DeedKind.TEACHING -> npcIntentTri(lang, "a teaching shared", "تعليماً قُدّم", "一次传授")
    DeedKind.HUMILIATION -> npcIntentTri(lang, "a humiliation", "إذلالاً", "一次羞辱")
    DeedKind.CRIME -> npcIntentTri(lang, "a crime", "جريمة", "一桩罪行")
    DeedKind.HELP -> npcIntentTri(lang, "help given", "مساعدة قُدّمت", "一次援手")
    DeedKind.HARM -> npcIntentTri(lang, "harm done", "أذى لحق", "一次伤害")
    DeedKind.NEUTRAL -> npcIntentTri(lang, "an encounter", "لقاءً", "一次相遇")
}

private fun strongestMemorySentence(
    memory: AgentMemory,
    npcName: String,
    playerName: String,
    subjectName: String?,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val deed = deedKindPhrase(memory.kind, lang)
    val ageText = formatNumber(memory.age, arabicNumerals)
    val about = subjectName?.let {
        npcIntentTri(lang, " involving $it", " يتعلق بـ$it", "，牵涉$it")
    } ?: ""
    return when {
        memory.valence >= 15 -> when (lang) {
            AppLanguage.ARABIC -> "في عمرك $ageText: $deed$about — و$npcName يحملها لك جميلاً لا يُنسى."
            AppLanguage.ENGLISH -> "At your age $ageText: $deed$about — $npcName carries it as a debt of gratitude to $playerName."
            AppLanguage.CHINESE -> "你${ageText}岁时：$deed$about——${npcName}铭记于心，视为欠${playerName}的恩情。"
        }
        memory.valence <= -15 -> when (lang) {
            AppLanguage.ARABIC -> "في عمرك $ageText: $deed$about — و$npcName لم يغفرها بعد."
            AppLanguage.ENGLISH -> "At your age $ageText: $deed$about — $npcName has not forgiven it."
            AppLanguage.CHINESE -> "你${ageText}岁时：$deed$about——${npcName}至今未曾原谅。"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "في عمرك $ageText: $deed$about — ما زالت عالقة في ذهن $npcName."
            AppLanguage.ENGLISH -> "At your age $ageText: $deed$about — it still sits in $npcName's mind."
            AppLanguage.CHINESE -> "你${ageText}岁时：$deed$about——至今仍萦绕在${npcName}心头。"
        }
    }
}

private fun salienceWord(salience: Int, lang: AppLanguage): String = when {
    salience >= 75 -> npcIntentTri(lang, "Burned in", "محفورة بالنار", "刻骨铭心")
    salience >= 50 -> npcIntentTri(lang, "Vivid", "حيّة في الذهن", "历历在目")
    salience >= 25 -> npcIntentTri(lang, "Fading slowly", "تخبو ببطء", "渐渐淡去")
    else -> npcIntentTri(lang, "Almost forgotten", "كادت تُنسى", "几近遗忘")
}

// Keys are AgentGoalKind names.
private fun agentGoalLabel(kind: String, targetName: String?, lang: AppLanguage): String {
    val target = targetName?.let { " — $it" } ?: ""
    val base = when (kind.uppercase()) {
        "CULTIVATE" -> npcIntentTri(lang, "Cultivate to a higher realm", "الزراعة نحو مقام أعلى", "修炼至更高境界")
        "SEEK_REVENGE" -> npcIntentTri(lang, "Settle an old revenge", "تصفية ثأر قديم", "了结旧仇")
        "REPAY_DEBT" -> npcIntentTri(lang, "Repay a debt of gratitude", "ردّ جميل مستحق", "报答恩情")
        "PROTECT_PLAYER" -> npcIntentTri(lang, "Protect you from harm", "حمايتك من الأذى", "护你周全")
        "SUPPLANT_RIVAL" -> npcIntentTri(lang, "Supplant a rival", "إزاحة منافس", "取对手而代之")
        "JOIN_SECT" -> npcIntentTri(lang, "Join a sect", "الانضمام إلى طائفة", "拜入宗门")
        "AMASS_WEALTH" -> npcIntentTri(lang, "Amass wealth", "جمع الثروة", "积攒财富")
        "FIND_MASTER" -> npcIntentTri(lang, "Find a master", "إيجاد معلّم", "寻访名师")
        "AVENGE_KIN" -> npcIntentTri(lang, "Avenge fallen kin", "الثأر لأهل سقطوا", "为亲人报仇")
        "RETIRE" -> npcIntentTri(lang, "Retire from the Jianghu", "اعتزال الجيانغهو", "退出江湖")
        "COURT_ALLY" -> npcIntentTri(lang, "Win a powerful ally", "كسب حليف قوي", "结交强援")
        else -> humanizeNpcIntentId(kind)
    }
    return base + target
}

private fun personalityAxisLabel(axis: PersonalityAxis, lang: AppLanguage): String = when (axis) {
    PersonalityAxis.AMBITION -> npcIntentTri(lang, "Ambitious", "طموح", "野心勃勃")
    PersonalityAxis.COMPASSION -> npcIntentTri(lang, "Compassionate", "رحيم", "心怀仁慈")
    PersonalityAxis.CUNNING -> npcIntentTri(lang, "Cunning", "دهية", "深谋远虑")
    PersonalityAxis.PRIDE -> npcIntentTri(lang, "Proud", "فخور", "傲气凛然")
    PersonalityAxis.LOYALTY -> npcIntentTri(lang, "Loyal", "وفيّ", "忠心耿耿")
    PersonalityAxis.VENGEANCE -> npcIntentTri(lang, "Vengeful", "حقود", "睚眦必报")
    PersonalityAxis.GREED -> npcIntentTri(lang, "Greedy", "طمّاع", "贪得无厌")
}
