package com.example.ui.components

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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material3.Icon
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
import com.example.data.model.AgentMemory
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.DeedKind
import com.example.data.model.FamilyAgentState
import com.example.data.model.RegionId
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.abs

/**
 * Phase 2: family/clan agents, for the people screen.
 *
 * Read-only over [Character]: renders `character.expansion.ai.families`
 * — stance toward the player, honor/resources/cohesion, the heir,
 * feud/alliance links to other houses, the last strategic move as a
 * whisper, and the strongest memory the house holds. Embeddable plain
 * [Column]; integrator places it unconditionally (empty state included).
 */
@Composable
fun FamilySection(character: Character) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val ai = character.expansion.ai

    val ordered = remember(ai.families) {
        ai.families.sortedWith(
            compareBy<FamilyAgentState> { it.stanceToPlayer }
                .thenByDescending { it.resources }
        )
    }
    val byId = remember(ai.families) { ai.families.associateBy { it.familyId } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "家", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = familyTri(lang, "Families & Clans", "العائلات والعشائر", "家族与宗族"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = familyTri(
                        lang,
                        "Houses that remember what was done to their kin — and act on it.",
                        "بيوت تتذكّر ما فُعل بأهلها — وتتصرّف على أساسه.",
                        "记得亲人遭遇、并据此行动的家族。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        if (ordered.isEmpty()) {
            EmptyState(
                title = familyTri(lang, "No House Has Taken Notice", "لا بيت التفت إليك بعد", "尚无家族留意你"),
                message = familyTri(
                    lang,
                    "When families feud, ally, or raise heirs around you, their stance and memories will be kept here.",
                    "حين تتشاجر العائلات أو تتحالف أو تربّي ورثة حولك، سيُحفظ موقفها وذكرياتها هنا.",
                    "当家族在你周围结仇、结盟或培养继承人时，其立场与记忆将在此呈现。"
                ),
                sealChar = "家"
            )
        } else {
            ordered.forEach { family ->
                FamilyCard(
                    family = family,
                    byId = byId,
                    currentAge = character.currentAge,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
        }
    }
}

@Composable
private fun FamilyCard(
    family: FamilyAgentState,
    byId: Map<String, FamilyAgentState>,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val stance = family.stanceToPlayer.coerceIn(-100, 100)
    val accent = when {
        stance <= -50 -> palette.cinnabar
        stance < -15 -> palette.warningText
        stance >= 50 -> palette.positiveText
        stance > 15 -> palette.accentGold
        else -> palette.textSecondary
    }
    val strongest = remember(family.memories) {
        family.memories.maxWithOrNull(
            compareBy<AgentMemory> { it.salience }.thenBy { abs(it.valence) }
        )
    }
    val houseName = familyDisplayName(family, lang)

    WuxiaSurfaceCard(
        elevated = stance <= -50 || stance >= 50,
        borderColor = accent.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_card_${family.familyId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (stance < 0) Icons.Default.HeartBroken else Icons.Default.Favorite,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = houseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FamilyPill(
                    text = familyStanceLabel(stance, lang),
                    color = accent,
                    palette = palette
                )
            }

            // Stance bar: centre = neutral, fills toward feud or kinship.
            FamilyStanceBar(stance = stance, accent = accent, palette = palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = familyTri(lang, "Blood feud", "ثأر دموي", "血仇"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
                Text(
                    text = "${familyTri(lang, "Stance", "الموقف", "立场")} " +
                        formatNumber(stance, arabicNumerals),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = familyTri(lang, "Sworn kin", "أهل بالقسم", "结义亲族"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
            }

            FamilyMeter(
                label = familyTri(lang, "Honor", "الشرف", "声望"),
                value = family.honor, color = palette.accentGold,
                arabicNumerals = arabicNumerals, palette = palette
            )
            FamilyMeter(
                label = familyTri(lang, "Resources", "الموارد", "资源"),
                value = family.resources, color = palette.positiveText,
                arabicNumerals = arabicNumerals, palette = palette
            )
            FamilyMeter(
                label = familyTri(lang, "Cohesion", "التماسك", "凝聚"),
                value = family.cohesion, color = palette.textSecondary,
                arabicNumerals = arabicNumerals, palette = palette
            )

            // Heir / seat / size line.
            val meta = remember(family, currentAge, lang, arabicNumerals) {
                buildList {
                    if (family.heirName.isNotBlank()) {
                        val heirAge = if (family.heirBornAge >= 0) {
                            (currentAge - family.heirBornAge).coerceAtLeast(0)
                        } else null
                        add(
                            familyTri(lang, "Heir", "الوريث", "继承人") + ": " + family.heirName +
                                (heirAge?.let {
                                    " (" + formatNumber(it, arabicNumerals) + ")"
                                } ?: "")
                        )
                    }
                    familyRegionLabel(family.regionId, lang)?.let { add(it) }
                    if (family.memberIds.isNotEmpty()) {
                        add(
                            formatNumber(family.memberIds.size, arabicNumerals) + " " +
                                familyTri(lang, "kin", "من الأهل", "位族人")
                        )
                    }
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            // Feud / alliance chips (feud wins, per model contract).
            val feudNames = family.feudFamilyIds.map { id ->
                byId[id]?.let { familyDisplayName(it, lang) } ?: familyHumanize(id)
            }
            val alliedNames = family.alliedFamilyIds
                .filter { it !in family.feudFamilyIds }
                .map { id ->
                    byId[id]?.let { familyDisplayName(it, lang) } ?: familyHumanize(id)
                }
            if (feudNames.isNotEmpty() || alliedNames.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    feudNames.take(3).forEach { name ->
                        FamilyPill(
                            text = familyTri(lang, "Feud", "ثأر", "结仇") + ": " + name,
                            color = palette.cinnabar, palette = palette
                        )
                    }
                    alliedNames.take(3).forEach { name ->
                        FamilyPill(
                            text = familyTri(lang, "Allied", "حليف", "结盟") + ": " + name,
                            color = palette.positiveText, palette = palette
                        )
                    }
                }
            }

            if (family.lastMove.isNotBlank()) {
                Text(
                    text = familyMoveWhisper(houseName, family.lastMove.uppercase(), lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }

            strongest?.let { memory ->
                Text(
                    text = familyMemoryLine(memory, currentAge, lang, arabicNumerals),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (memory.valence < 0) palette.warningText else palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun FamilyStanceBar(stance: Int, accent: Color, palette: WuxiaPalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(palette.elevated)
    ) {
        // Centre tick.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = 2.dp, height = 8.dp)
                .background(palette.textTertiary.copy(alpha = 0.7f))
        )
        val fraction = abs(stance) / 200f
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .align(if (stance < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun FamilyMeter(
    label: String,
    value: Int,
    color: Color,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val clamped = value.coerceIn(0, 100)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.size(width = 72.dp, height = 16.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette.elevated)
        ) {
            if (clamped > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
        Text(
            text = formatNumber(clamped, arabicNumerals),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FamilyPill(text: String, color: Color, palette: WuxiaPalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        contentColor = color
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun familyTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private fun familyDisplayName(family: FamilyAgentState, lang: AppLanguage): String {
    val surname = family.surname.trim()
    if (surname.isEmpty()) return familyHumanize(family.familyId)
    return when (lang) {
        AppLanguage.CHINESE -> surname + "家"
        AppLanguage.ARABIC -> "عائلة $surname"
        AppLanguage.ENGLISH -> "House $surname"
    }
}

private fun familyHumanize(id: String): String =
    id.removePrefix("family_").removePrefix("fam_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        .ifBlank { id }

private fun familyRegionLabel(regionId: String, lang: AppLanguage): String? {
    val region = runCatching { RegionId.valueOf(regionId.trim().uppercase()) }
        .getOrNull()?.canonical() ?: return null
    return when (lang) {
        AppLanguage.ARABIC -> region.labelAr
        AppLanguage.ENGLISH -> region.labelEn
        AppLanguage.CHINESE -> region.labelZh
    }
}

private fun familyStanceLabel(stance: Int, lang: AppLanguage): String = when {
    stance <= -50 -> familyTri(lang, "Blood feud", "ثأر دموي", "血仇")
    stance < -15 -> familyTri(lang, "Hostile", "عدائي", "敌对")
    stance >= 50 -> familyTri(lang, "Sworn kin", "أهل بالقسم", "结义亲族")
    stance > 15 -> familyTri(lang, "Warm", "ودود", "亲近")
    else -> familyTri(lang, "Neutral", "محايد", "中立")
}

private fun familyMoveWhisper(name: String, move: String, lang: AppLanguage): String = when (move) {
    "SEEK_MARRIAGE_ALLIANCE" -> familyTri(lang, "Word is $name seeks a marriage alliance.", "يُقال إن $name تبحث عن تحالف بالمصاهرة.", "听说${name}在寻求联姻。")
    "DEMAND_COMPENSATION" -> familyTri(lang, "$name is demanding compensation — the tablet is written.", "$name تطالب بتعويض — اللوح مكتوب.", "${name}在索要赔偿——木牌已写好。")
    "AVENGE_KIN" -> familyTri(lang, "$name swears to avenge its kin.", "$name أقسمت أن تثأر لأهلها.", "${name}发誓为亲人报仇。")
    "OFFER_AID" -> familyTri(lang, "$name is offering aid to those it calls its own.", "$name تعرض العون على من تعتبرهم أهلها.", "${name}在向自家人伸出援手。")
    "EXPAND_TRADE" -> familyTri(lang, "$name is expanding its trade, road by road.", "$name توسّع تجارتها طريقًا بعد طريق.", "${name}在一条条商路上扩张贸易。")
    "FEUD_RAID" -> familyTri(lang, "$name raided its feud rivals — the lanes still talk.", "$name أغارت على خصومها — والأزقة ما زالت تتحدث.", "${name}袭击了仇家——街巷仍在议论。")
    "RECONCILE" -> familyTri(lang, "$name is seeking reconciliation, quietly.", "$name تبحث عن الصلح بهدوء.", "${name}在悄悄寻求和解。")
    "RAISE_HEIR" -> familyTri(lang, "$name is raising its heir behind closed gates.", "$name تربّي وريثها خلف أبواب مغلقة.", "${name}在闭门培养继承人。")
    "LIE_LOW" -> familyTri(lang, "$name has gone quiet behind its gates.", "$name صمتت خلف أبوابها.", "${name}闭门沉寂。")
    else -> familyTri(lang, "$name is moving — the teahouses are guessing why.", "$name تتحرك — والمقاهي تخمّن السبب.", "${name}有所动作——茶馆里众说纷纭。")
}

private fun familyMemoryLine(
    memory: AgentMemory,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val deed = familyDeedLabel(memory.kind, lang)
    val yearsAgo = (currentAge - memory.age).coerceAtLeast(0)
    val whenText = when {
        yearsAgo == 0 -> familyTri(lang, "this year", "هذا العام", "今年")
        yearsAgo == 1 -> familyTri(lang, "last year", "العام الماضي", "去年")
        else -> familyTri(
            lang,
            "${formatNumber(yearsAgo, arabicNumerals)} years ago",
            "قبل ${formatNumber(yearsAgo, arabicNumerals)} سنة",
            "${formatNumber(yearsAgo, arabicNumerals)}年前"
        )
    }
    return if (memory.valence < 0) {
        familyTri(
            lang,
            "The house still remembers: $deed ($whenText).",
            "الدار ما زالت تتذكّر: $deed ($whenText).",
            "这户人家仍记得：$deed（$whenText）。"
        )
    } else {
        familyTri(
            lang,
            "The house remembers with warmth: $deed ($whenText).",
            "الدار تتذكّر بودّ: $deed ($whenText).",
            "这户人家温暖地记得：$deed（$whenText）。"
        )
    }
}

private fun familyDeedLabel(kind: DeedKind, lang: AppLanguage): String = when (kind) {
    DeedKind.RESCUE -> familyTri(lang, "a rescue", "إنقاذ", "一次救援")
    DeedKind.MERCY -> familyTri(lang, "an act of mercy", "رحمة", "一次仁慈")
    DeedKind.BETRAYAL -> familyTri(lang, "a betrayal", "خيانة", "一次背叛")
    DeedKind.THEFT -> familyTri(lang, "a theft", "سرقة", "一次盗窃")
    DeedKind.MURDER -> familyTri(lang, "a killing", "قتل", "一次杀戮")
    DeedKind.DUEL_WIN -> familyTri(lang, "a duel won", "مبارزة رُبحت", "一场胜出的决斗")
    DeedKind.DUEL_LOSS -> familyTri(lang, "a duel lost", "مبارزة خُسرت", "一场败北的决斗")
    DeedKind.GENEROSITY -> familyTri(lang, "generosity", "كرم", "慷慨")
    DeedKind.OATH_KEPT -> familyTri(lang, "an oath kept", "قسم وُفي به", "守诺")
    DeedKind.OATH_BROKEN -> familyTri(lang, "an oath broken", "قسم نُقض", "破誓")
    DeedKind.SECT_SERVICE -> familyTri(lang, "service to a sect", "خدمة لطائفة", "为门派效力")
    DeedKind.SECT_DEFIANCE -> familyTri(lang, "defiance of a sect", "تحدٍّ لطائفة", "违抗门派")
    DeedKind.TEACHING -> familyTri(lang, "teaching given", "تعليم قُدّم", "传授指点")
    DeedKind.HUMILIATION -> familyTri(lang, "a humiliation", "إهانة", "一次羞辱")
    DeedKind.CRIME -> familyTri(lang, "a crime", "جريمة", "一桩罪行")
    DeedKind.HELP -> familyTri(lang, "help given", "مساعدة قُدّمت", "一次相助")
    DeedKind.HARM -> familyTri(lang, "harm done", "أذى وقع", "一次伤害")
    DeedKind.NEUTRAL -> familyTri(lang, "an old matter", "أمر قديم", "一桩旧事")
}
