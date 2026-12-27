package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.SectInfo
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.abs

/**
 * WP-E (AI Phase 1): the living chronicle section for the profile.
 *
 * Read-only over [Character]: everything renders from
 * `character.expansion.ai` ([com.example.data.model.AiCoreState]) —
 * the permanent chronicle timeline (newest first, importance filter),
 * per-audience reputation (all nine [Audience]s, diverging bars), and
 * hinted intentions telegraphed by NPC agents (`intent`) and sect agents
 * (`lastMove`). No callbacks, no dummy controls: the only interactive
 * elements are the importance filter chips, and they filter.
 *
 * Embeddable: this is a plain [Column], not a lazy list, so the integrator
 * can drop it into an existing `LazyColumn` item or a scrolling tab.
 * [sects] only resolves sect ids to localized names; ids are humanized
 * when the catalog is not supplied.
 */
@Composable
fun AiChronicleSection(
    character: Character,
    sects: List<SectInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val ai = character.expansion.ai

    var filter by remember(character.id) { mutableStateOf(ChronicleImportanceFilter.ALL) }
    var showAllChronicle by remember(character.id) { mutableStateOf(false) }

    val npcNames = remember(character.relationships) {
        character.relationships.associate { it.npcId to it.name }
    }
    val sectNames = remember(sects, lang) { sects.associate { it.id to it.name(lang) } }

    // Newest first; same-age entries keep reverse insertion order.
    val timeline = remember(ai.chronicle) {
        ai.chronicle.withIndex()
            .sortedWith(compareByDescending<IndexedValue<ChronicleEntry>> { it.value.age }
                .thenByDescending { it.index })
            .map { it.value }
    }
    val filtered = remember(timeline, filter) {
        timeline.filter { filter.accepts(it.importance) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_chronicle_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AiChronicleHeader(tension = ai.director.tension, lang = lang, arabicNumerals = arabicNumerals, palette = palette)

        AiAudienceReputationCard(
            reputation = ai.audienceReputation,
            lang = lang,
            arabicNumerals = arabicNumerals,
            palette = palette
        )

        AiHintedIntentionsCard(
            character = character,
            npcNames = npcNames,
            sectNames = sectNames,
            lang = lang,
            arabicNumerals = arabicNumerals,
            palette = palette
        )

        // Importance filter — real filtering over the timeline below.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChronicleImportanceFilter.entries.forEach { option ->
                val count = timeline.count { option.accepts(it.importance) }
                FilterChip(
                    selected = filter == option,
                    onClick = {
                        feedback.tapTick()
                        filter = option
                    },
                    label = {
                        Text(
                            text = "${option.label(lang)} · ${formatNumber(count, arabicNumerals)}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinnabarPrimary,
                        selectedLabelColor = RicePaper,
                        containerColor = palette.elevated,
                        labelColor = palette.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == option,
                        borderColor = palette.hairline,
                        selectedBorderColor = CinnabarPrimary,
                        borderWidth = 0.5.dp,
                        selectedBorderWidth = 0.8.dp
                    ),
                    modifier = Modifier.testTag("ai_chronicle_filter_${option.name}")
                )
            }
        }

        when {
            timeline.isEmpty() -> EmptyState(
                title = aiChronicleTri(lang, "The Chronicle Is Still Blank", "السجل ما زال فارغاً", "编年史尚是空白"),
                message = aiChronicleTri(
                    lang,
                    "Deeds worth remembering — rescues, betrayals, oaths kept or broken — will be written here as the Jianghu witnesses them.",
                    "الأفعال التي تستحق الذكر — إنقاذ، خيانة، عهود تُوفى أو تُنكث — ستُدوَّن هنا حين يشهدها الجيانغهو.",
                    "值得铭记之事——相救、背叛、守誓或毁约——将在江湖见证之时载入此册。"
                ),
                sealChar = "史"
            )
            filtered.isEmpty() -> Text(
                text = aiChronicleTri(
                    lang,
                    "Nothing in the chronicle rises to this importance yet.",
                    "لا شيء في السجل يبلغ هذه الأهمية بعد.",
                    "编年史中尚无达到此等分量之事。"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            )
            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Cap displayed rows at the latest 25; show-all expands.
                val displayed = if (showAllChronicle) filtered else filtered.take(25)
                displayed.forEach { entry ->
                    AiChronicleTimelineRow(
                        entry = entry,
                        birthYear = character.birthYear,
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        palette = palette
                    )
                }
                if (filtered.size > 25) {
                    TextButton(
                        onClick = {
                            feedback.tapTick()
                            showAllChronicle = !showAllChronicle
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_chronicle_show_all")
                    ) {
                        Text(
                            text = if (showAllChronicle) {
                                aiChronicleTri(lang, "Show less", "عرض أقل", "收起")
                            } else {
                                aiChronicleTri(
                                    lang,
                                    "Show all ${formatNumber(filtered.size, arabicNumerals)} entries",
                                    "عرض كل القيود (${formatNumber(filtered.size, arabicNumerals)})",
                                    "显示全部 ${formatNumber(filtered.size, arabicNumerals)} 条"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accentGold
                        )
                    }
                }
            }
        }

        // World history book (Phase 3): the land's history, era by
        // era — separate from the personal chronicle above.
        CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
        WorldHistorySection(character = character, sects = sects)
    }
}

// ---------------------------------------------------------------------------
// Header + Jianghu tension
// ---------------------------------------------------------------------------

@Composable
private fun AiChronicleHeader(
    tension: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val clamped = tension.coerceIn(0, 100)
    val tensionWord = when {
        clamped >= 75 -> aiChronicleTri(lang, "boiling — a storm is due", "يغلي — عاصفة على الأبواب", "沸腾——风暴将至")
        clamped >= 50 -> aiChronicleTri(lang, "simmering with old grudges", "يغلي على نار هادئة من الأحقاد", "旧怨暗涌")
        clamped >= 25 -> aiChronicleTri(lang, "stirring, but calm on the surface", "يتحرك تحت سطح هادئ", "暗流初动")
        else -> aiChronicleTri(lang, "quiet years", "سنوات هادئة", "风平浪静")
    }
    ScrollCard(accentColor = palette.accentGold, backgroundColor = palette.elevated) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SealStamp(text = "史", size = 34.dp, rotationDeg = -5f)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = aiChronicleTri(lang, "Chronicle of Deeds & Echoes", "سجل الأفعال والصدى", "江湖编年史"),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = aiChronicleTri(
                            lang,
                            "What the world saw, remembers, and whispers about you.",
                            "ما رآه العالم، وما يتذكره، وما يهمس به عنك.",
                            "世人所见、所记、所私语者，皆在此册。"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Default.HistoryEdu,
                    contentDescription = null,
                    tint = palette.accentGold.copy(alpha = 0.8f),
                    modifier = Modifier.size(22.dp)
                )
            }
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = aiChronicleTri(lang, "Jianghu tension", "توتر الجيانغهو", "江湖张力"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
                AiChronicleMeterBar(
                    fraction = clamped / 100f,
                    color = when {
                        clamped >= 75 -> palette.dangerText
                        clamped >= 50 -> palette.warningText
                        else -> palette.positiveText
                    },
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${formatNumber(clamped, arabicNumerals)} · $tensionWord",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Audience reputation
// ---------------------------------------------------------------------------

@Composable
private fun AiAudienceReputationCard(
    reputation: Map<String, Int>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    // All nine audiences always shown (missing = unknown, 0); loudest first.
    val rows = remember(reputation) {
        Audience.entries
            .map { it to (reputation[it.name] ?: 0).coerceIn(-100, 100) }
            .sortedWith(compareByDescending<Pair<Audience, Int>> { abs(it.second) }
                .thenByDescending { it.second })
    }
    WuxiaSurfaceCard(
        borderColor = palette.accentGold.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = aiChronicleTri(lang, "How Each Audience Judges You", "كيف يحكم عليك كل جمهور", "各方如何看你"),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }
            Text(
                text = aiChronicleTri(
                    lang,
                    "One deed, many verdicts — the same act can crown you in one hall and condemn you in another.",
                    "فعل واحد وأحكام كثيرة — قد يُتوَّج الفعل نفسه في مجلس ويُدان في آخر.",
                    "同一桩事，众口异判——此堂加冕，彼堂定罪。"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary
            )
            rows.forEach { (audience, value) ->
                AiAudienceReputationRow(audience, value, lang, arabicNumerals, palette)
            }
        }
    }
}

@Composable
private fun AiAudienceReputationRow(
    audience: Audience,
    value: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val label = audienceLabel(audience, lang)
    val verdict = audienceVerdict(value, lang)
    val signed = "${if (value > 0) "+" else ""}${formatNumber(value, arabicNumerals)}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $verdict, $signed"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(118.dp)
        )
        AiChronicleDivergingBar(
            value = value,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(64.dp)) {
            Text(
                text = signed,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    value >= 10 -> palette.positiveText
                    value <= -10 -> palette.dangerText
                    else -> palette.textTertiary
                },
                maxLines = 1
            )
            Text(
                text = verdict,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Center-origin bar for -100..100, following the [com.example.ui.components.decor.YinYangKarmaBar]
 * convention: positive extends toward the end side, negative toward the start
 * side, mirrored correctly in RTL.
 */
@Composable
private fun AiChronicleDivergingBar(
    value: Int,
    palette: WuxiaPalette,
    modifier: Modifier = Modifier
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val clamped = value.coerceIn(-100, 100)
    val fillColor = when {
        clamped >= 10 -> palette.positiveText
        clamped <= -10 -> palette.dangerText
        else -> palette.accentGold.copy(alpha = 0.55f)
    }
    val trackColor = palette.elevated
    val hairlineColor = palette.hairline
    Box(
        modifier = modifier
            .height(14.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val barH = 7.dp.toPx()
                val top = (h - barH) * 0.5f
                val cx = w * 0.5f
                val radius = CornerRadius(barH * 0.5f, barH * 0.5f)
                val magnitude = abs(clamped) / 100f
                val fillWidth = (w * 0.5f) * magnitude
                val extendsRight = if (isRtl) clamped < 0 else clamped >= 0
                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, top),
                        size = Size(w, barH),
                        cornerRadius = radius
                    )
                    if (fillWidth > 0.5f) {
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(if (extendsRight) cx else cx - fillWidth, top),
                            size = Size(fillWidth, barH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                    // Center pivot diamond.
                    val r = 3.2.dp.toPx()
                    drawCircle(color = hairlineColor, radius = r, center = Offset(cx, h * 0.5f))
                }
            }
    )
}

@Composable
private fun AiChronicleMeterBar(
    fraction: Float,
    color: Color,
    palette: WuxiaPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(palette.base)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
    }
}

// ---------------------------------------------------------------------------
// Hinted intentions (NPC intent + sect lastMove)
// ---------------------------------------------------------------------------

private data class AiWhisper(
    val icon: ImageVector,
    val tint: Color,
    val text: String,
    val sinceLabel: String
)

@Composable
private fun AiHintedIntentionsCard(
    character: Character,
    npcNames: Map<String, String>,
    sectNames: Map<String, String>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val ai = character.expansion.ai
    val whispers = remember(ai.npcAgents, ai.sectAgents, npcNames, sectNames, lang, character.currentAge, palette) {
        val npcWhispers = ai.npcAgents
            .filter { it.intent.isNotBlank() }
            .sortedByDescending { it.intentSinceAge }
            .map { agent ->
                val name = npcNames[agent.npcId] ?: humanizeAiId(agent.npcId)
                AiWhisper(
                    icon = Icons.Default.Visibility,
                    tint = npcIntentTint(agent.intent, palette),
                    text = npcIntentWhisper(name, agent.intent, lang),
                    sinceLabel = sinceAgeLabel(agent.intentSinceAge, character.currentAge, lang, arabicNumerals)
                )
            }
        val sectWhispers = ai.sectAgents
            .filter { it.lastMove.isNotBlank() }
            .sortedByDescending { it.lastMoveAge }
            .map { agent ->
                val name = sectNames[agent.sectId] ?: humanizeAiId(agent.sectId)
                AiWhisper(
                    icon = Icons.Default.Campaign,
                    tint = sectMoveTint(agent.lastMove, palette),
                    text = sectMoveWhisper(name, agent.lastMove, lang),
                    sinceLabel = sinceAgeLabel(agent.lastMoveAge, character.currentAge, lang, arabicNumerals)
                )
            }
        npcWhispers + sectWhispers
    }

    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SealStamp(text = "风", size = 26.dp, rotationDeg = 4f)
                Text(
                    text = aiChronicleTri(lang, "Whispers & Hinted Intentions", "همسات ونوايا مُلمَّحة", "风声与心思"),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }
            if (whispers.isEmpty()) {
                Text(
                    text = aiChronicleTri(
                        lang,
                        "No one is visibly moving against — or for — you. For now, the teahouses talk of other people.",
                        "لا أحد يتحرك ظاهراً ضدك — أو لصالحك. حالياً تتحدث المقاهي عن غيرك.",
                        "无人明着对你有所动作——茶馆里谈的，还是别人。"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary
                )
            } else {
                whispers.take(8).forEach { whisper ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = whisper.icon,
                            contentDescription = null,
                            tint = whisper.tint,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = whisper.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            if (whisper.sinceLabel.isNotBlank()) {
                                Text(
                                    text = whisper.sinceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                        }
                    }
                }
                if (whispers.size > 8) {
                    Text(
                        text = aiChronicleTri(
                            lang,
                            "+${formatNumber(whispers.size - 8, arabicNumerals)} more whispers",
                            "+${formatNumber(whispers.size - 8, arabicNumerals)} همسات أخرى",
                            "还有 ${formatNumber(whispers.size - 8, arabicNumerals)} 条风声"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        modifier = Modifier.testTag("ai_whispers_more")
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Timeline rows
// ---------------------------------------------------------------------------

@Composable
private fun AiChronicleTimelineRow(
    entry: ChronicleEntry,
    birthYear: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val importance = entry.importance.coerceIn(1, 3)
    val accent = when (importance) {
        3 -> palette.cinnabar
        2 -> palette.accentGold
        else -> palette.positiveText
    }
    val body = chronicleEntryText(entry, lang)
    val kindLabel = chronicleKindLabel(entry.kind, lang)
    val ageLabel = when (lang) {
        AppLanguage.ARABIC -> "عمر ${formatNumber(entry.age, arabicNumerals)}"
        AppLanguage.ENGLISH -> "Age ${formatNumber(entry.age, arabicNumerals)}"
        AppLanguage.CHINESE -> "${formatNumber(entry.age, arabicNumerals)}岁"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Ink spine with age node, mirroring LifeFeedCard.
        Column(
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(6.dp)
                    .background(palette.hairline)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (importance >= 3) accent else palette.elevated)
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.85f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatNumber(entry.age, arabicNumerals),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (importance >= 3) RicePaper else palette.textPrimary,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .weight(1f)
                    .background(palette.hairline)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        val cardContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$ageLabel (${formatNumber(birthYear + entry.age, arabicNumerals)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.elevated,
                        shadowElevation = 0.dp,
                        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = kindLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (importance >= 3) {
                        SealStamp(text = chronicleKindGlyph(entry.kind), size = 24.dp, rotationDeg = -6f)
                    }
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(3) { index ->
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (index < importance) accent else palette.hairline)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = importanceLabel(importance, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
            }
        }

        if (importance >= 2) {
            ScrollCard(
                modifier = Modifier.weight(1f),
                accentColor = accent,
                backgroundColor = if (importance >= 3) palette.elevated else palette.surface,
                showCorners = importance >= 3
            ) { cardContent() }
        } else {
            WuxiaSurfaceCard(
                modifier = Modifier.weight(1f),
                borderColor = palette.hairline,
                shape = RoundedCornerShape(10.dp)
            ) { cardContent() }
        }
    }
}

// ---------------------------------------------------------------------------
// Trilingual labels (existing pattern: inline when(lang), no string resources)
// ---------------------------------------------------------------------------

private fun aiChronicleTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private enum class ChronicleImportanceFilter {
    ALL, TAVERN, NOTABLE, SHAKING;

    fun accepts(importance: Int): Boolean = when (this) {
        ALL -> true
        TAVERN -> importance <= 1
        NOTABLE -> importance >= 2
        SHAKING -> importance >= 3
    }

    fun label(lang: AppLanguage): String = when (this) {
        ALL -> aiChronicleTri(lang, "All", "الكل", "全部")
        TAVERN -> aiChronicleTri(lang, "Tavern talk", "حديث المقاهي", "茶馆闲话")
        NOTABLE -> aiChronicleTri(lang, "Notable+", "يستحق الذكر+", "值得一记+")
        SHAKING -> aiChronicleTri(lang, "Shakes the Jianghu", "يهز الجيانغهو", "震动江湖")
    }
}

private fun importanceLabel(importance: Int, lang: AppLanguage): String = when (importance) {
    3 -> aiChronicleTri(lang, "Shakes the Jianghu", "يهز الجيانغهو", "震动江湖")
    2 -> aiChronicleTri(lang, "Notable", "يستحق الذكر", "值得一记")
    else -> aiChronicleTri(lang, "Tavern talk", "حديث المقاهي", "茶馆闲话")
}

private fun audienceLabel(audience: Audience, lang: AppLanguage): String = when (audience) {
    Audience.LOCAL_CITY -> aiChronicleTri(lang, "Local City", "المدينة المحلية", "本地城池")
    Audience.PLAYER_SECT -> aiChronicleTri(lang, "Your Sect", "طائفتك", "你的门派")
    Audience.RIGHTEOUS_SECTS -> aiChronicleTri(lang, "Righteous Sects", "الطوائف المستقيمة", "正道门派")
    Audience.UNORTHODOX_SECTS -> aiChronicleTri(lang, "Unorthodox Sects", "الطوائف غير التقليدية", "旁门左道")
    Audience.MERCHANTS -> aiChronicleTri(lang, "Merchants", "التجار", "商贾")
    Audience.JIANGHU -> aiChronicleTri(lang, "The Jianghu", "الجيانغهو", "江湖")
    Audience.IMPERIAL_COURT -> aiChronicleTri(lang, "Imperial Court", "البلاط الإمبراطوري", "朝廷")
    Audience.UNDERWORLD -> aiChronicleTri(lang, "Underworld", "العالم السفلي", "黑道")
    Audience.FAMILY -> aiChronicleTri(lang, "Family", "العائلة", "家族")
}

private fun audienceVerdict(value: Int, lang: AppLanguage): String = when {
    value >= 60 -> aiChronicleTri(lang, "Revered", "مُبجَّل", "敬若神明")
    value >= 25 -> aiChronicleTri(lang, "Honored", "مُكرَّم", "备受尊敬")
    value >= 10 -> aiChronicleTri(lang, "Well spoken of", "حسن السمعة", "口碑不错")
    value > -10 -> aiChronicleTri(lang, "Barely known", "بالكاد معروف", "鲜为人知")
    value > -25 -> aiChronicleTri(lang, "Frowned upon", "مستهجَن", "颇有微词")
    value > -60 -> aiChronicleTri(lang, "Condemned", "مُدان", "声名狼藉")
    else -> aiChronicleTri(lang, "Reviled", "منبوذ", "人人喊打")
}

private fun chronicleEntryText(entry: ChronicleEntry, lang: AppLanguage): String {
    val preferred = when (lang) {
        AppLanguage.ARABIC -> entry.textAr
        AppLanguage.ENGLISH -> entry.textEn
        AppLanguage.CHINESE -> entry.textZh
    }
    return preferred.ifBlank { entry.textEn }
        .ifBlank { entry.textAr }
        .ifBlank { entry.textZh }
}

private fun chronicleKindLabel(kind: String, lang: AppLanguage): String = when (kind.uppercase()) {
    "DEED" -> aiChronicleTri(lang, "Deed", "فعل", "事迹")
    "SECT_WAR" -> aiChronicleTri(lang, "Sect War", "حرب طوائف", "门派之战")
    "REVENGE" -> aiChronicleTri(lang, "Revenge", "ثأر", "复仇")
    "ALLIANCE" -> aiChronicleTri(lang, "Alliance", "تحالف", "结盟")
    "BETRAYAL" -> aiChronicleTri(lang, "Betrayal", "خيانة", "背叛")
    "RESCUE" -> aiChronicleTri(lang, "Rescue", "إنقاذ", "相救")
    "DUEL" -> aiChronicleTri(lang, "Duel", "مبارزة", "决斗")
    "OATH" -> aiChronicleTri(lang, "Oath", "عهد", "誓约")
    "RUMOR" -> aiChronicleTri(lang, "Rumor", "شائعة", "传闻")
    "DEBT" -> aiChronicleTri(lang, "Debt", "دَين", "恩债")
    "SANCTION" -> aiChronicleTri(lang, "Sanction", "عقوبة", "惩戒")
    "CONSEQUENCE" -> aiChronicleTri(lang, "Echo", "صدى", "回响")
    "MILESTONE" -> aiChronicleTri(lang, "Milestone", "معلم", "里程碑")
    else -> humanizeAiId(kind)
}

private fun chronicleKindGlyph(kind: String): String = when (kind.uppercase()) {
    "SECT_WAR" -> "战"
    "REVENGE" -> "仇"
    "ALLIANCE" -> "盟"
    "BETRAYAL" -> "叛"
    "RESCUE" -> "救"
    "DUEL" -> "决"
    "OATH" -> "誓"
    "DEBT" -> "债"
    else -> "史"
}

/** "sect_azure_peak" -> "Azure Peak"; fallback when no catalog name exists. */
private fun humanizeAiId(id: String): String =
    id.removePrefix("sect_").removePrefix("npc_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { id }

private fun sinceAgeLabel(
    sinceAge: Int,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    if (sinceAge <= 0) return ""
    val years = (currentAge - sinceAge).coerceAtLeast(0)
    return when {
        years == 0 -> aiChronicleTri(lang, "Stirring this year", "يتحرك هذا العام", "今年初有动静")
        years == 1 -> aiChronicleTri(lang, "Stirring since last year", "يتحرك منذ العام الماضي", "自去年起便有动静")
        else -> when (lang) {
            AppLanguage.ARABIC -> "يتحرك منذ ${formatNumber(years, arabicNumerals)} سنوات"
            AppLanguage.ENGLISH -> "Stirring for ${formatNumber(years, arabicNumerals)} years"
            AppLanguage.CHINESE -> "已暗中筹谋${formatNumber(years, arabicNumerals)}年"
        }
    }
}

// Hinted NPC intentions: whispered, never certain. Keys are NpcActionKind names.
private fun npcIntentWhisper(name: String, intent: String, lang: AppLanguage): String =
    when (intent.uppercase()) {
        "HARM_PLAYER" -> aiChronicleTri(lang, "Word is $name is quietly preparing to move against you.", "يُقال إن $name يستعد بهدوء للتحرك ضدك.", "听说${name}正悄悄准备对你下手。")
        "REVENGE" -> aiChronicleTri(lang, "$name has been asking after your whereabouts — old scores are being counted.", "$name يسأل عن مكانك — حسابات قديمة تُصفّى.", "${name}四处打听你的下落——旧账正在清算。")
        "SCHEME" -> aiChronicleTri(lang, "$name is weaving something in the shadows; your name keeps surfacing.", "$name ينسج شيئاً في الظل؛ واسمك يتردد.", "${name}在暗处谋划着什么；你的名字频频出现。")
        "CHALLENGE_RIVAL" -> aiChronicleTri(lang, "$name is sharpening for a challenge — pride demands an audience.", "$name يستعد لتحدٍّ — الكبرياء يطلب جمهوراً.", "${name}正磨剑备战——傲气需要观众。")
        "AID_PLAYER" -> aiChronicleTri(lang, "$name seems ready to stand with you when it matters.", "يبدو أن $name مستعد للوقوف معك حين يهم الأمر.", "${name}似乎准备在关键时刻与你站在一起。")
        "REPAY_FAVOR" -> aiChronicleTri(lang, "$name has not forgotten what you did — a repayment is being prepared.", "$name لم ينسَ ما فعلته — ردٌّ للجميل يُجهَّز.", "${name}没有忘记你的恩情——正在准备报答。")
        "GIFT" -> aiChronicleTri(lang, "$name is preparing a gift with your name on it.", "$name يُجهّز هدية تحمل اسمك.", "${name}正备一份写着你名字的礼物。")
        "SPREAD_WORD" -> aiChronicleTri(lang, "$name has been telling your story in the teahouses.", "$name يروي قصتك في المقاهي.", "${name}在茶馆里讲述你的故事。")
        "COURT_ALLY" -> aiChronicleTri(lang, "$name is courting allies — and watching who you stand with.", "$name يستقطب الحلفاء — ويراقب مع من تقف.", "${name}正在拉拢盟友——也在留意你的立场。")
        "RECRUIT" -> aiChronicleTri(lang, "$name is gathering people; an invitation may reach you.", "$name يجمع الأنصار؛ وقد تصلك دعوة.", "${name}正在招揽人手；邀约或许将至。")
        "TRAIN_DISCIPLE" -> aiChronicleTri(lang, "$name is pouring years into a disciple's training.", "$name يسكب سنواته في تدريب تلميذ.", "${name}正倾注心血培养弟子。")
        "SEEK_RESOURCE" -> aiChronicleTri(lang, "$name is hunting for something rare — and may cross your path.", "$name يطارد شيئاً نادراً — وقد يتقاطع مع طريقك.", "${name}在寻觅稀罕之物——或与你狭路相逢。")
        "MIGRATE" -> aiChronicleTri(lang, "$name is packing for a long road away from here.", "$name يحزم أمتعته لطريق طويل بعيداً عن هنا.", "${name}正收拾行装，准备远行。")
        "LIE_LOW" -> aiChronicleTri(lang, "$name has gone quiet, keeping well out of sight.", "$name صمت واختفى عن الأنظار.", "${name}沉寂下来，避人耳目。")
        "CULTIVATE" -> aiChronicleTri(lang, "$name has withdrawn to cultivate in earnest.", "$name انسحب للزراعة بجدية.", "${name}已闭关潜心修炼。")
        else -> aiChronicleTri(lang, "$name is up to something — the teahouses are guessing.", "$name يدبّر شيئاً — والمقاهي تخمّن.", "${name}有所图谋——茶馆里众说纷纭。")
    }

private fun npcIntentTint(intent: String, palette: WuxiaPalette): Color = when (intent.uppercase()) {
    "HARM_PLAYER", "REVENGE" -> palette.dangerText
    "SCHEME", "CHALLENGE_RIVAL" -> palette.warningText
    "AID_PLAYER", "REPAY_FAVOR", "GIFT", "SPREAD_WORD" -> palette.positiveText
    else -> palette.accentGold
}

// Sect last moves, whispered the same way. Keys are SectMoveKind names.
private fun sectMoveWhisper(name: String, move: String, lang: AppLanguage): String =
    when (move.uppercase()) {
        "DECLARE_WAR" -> aiChronicleTri(lang, "$name has declared open war — banners are moving.", "$name أعلنت حرباً مفتوحة — الرايات تتحرك.", "${name}已公开宣战——旌旗正在移动。")
        "RAID_RIVAL" -> aiChronicleTri(lang, "$name raided a rival's grounds; the Jianghu holds its breath.", "$name أغارت على أراضي منافس؛ والجيانغهو يحبس أنفاسه.", "${name}突袭了对手地盘；江湖屏息。")
        "SANCTION_PLAYER" -> aiChronicleTri(lang, "$name has moved to sanction you — doors there are closing.", "$name تحركت لمعاقبتك — أبوابها تُغلق في وجهك.", "${name}已着手惩戒你——其门正对你关闭。")
        "COURT_PLAYER" -> aiChronicleTri(lang, "$name is courting you openly; envoys carry gifts and flattery.", "$name تتودد إليك علناً؛ مبعوثوها يحملون الهدايا والإطراء.", "${name}正公开拉拢你；使者带着礼物与恭维。")
        "FORGE_ALLIANCE" -> aiChronicleTri(lang, "$name forged a new alliance — the map of loyalties shifted.", "$name عقدت تحالفاً جديداً — خريطة الولاءات تغيّرت.", "${name}缔结了新盟约——势力版图为之一变。")
        "BREAK_ALLIANCE" -> aiChronicleTri(lang, "$name broke an old alliance; former friends now watch each other.", "$name نقضت تحالفاً قديماً؛ الأصدقاء القدامى يترقبون بعضهم.", "${name}撕毁了旧盟约；昔日盟友彼此戒备。")
        "MAKE_PEACE" -> aiChronicleTri(lang, "$name sued for peace — swords are being sheathed, for now.", "$name طلبت الصلح — السيوف تُغمَد، مؤقتاً.", "${name}求和了——刀剑暂且入鞘。")
        "EXPAND_TERRITORY" -> aiChronicleTri(lang, "$name is expanding its territory, hall by hall.", "$name توسّع أراضيها قاعةً بعد قاعة.", "${name}正在扩张地盘，一堂接一堂。")
        "RECRUIT" -> aiChronicleTri(lang, "$name is recruiting widely — gates open to promising youths.", "$name تستقطب على نطاق واسع — أبوابها مفتوحة للواعدين.", "${name}大开山门，广招弟子。")
        "HOST_TOURNAMENT" -> aiChronicleTri(lang, "$name will host a tournament; invitations are being written.", "$name ستستضيف بطولة؛ الدعوات تُكتب.", "${name}将举办比武大会；请柬正在书写。")
        "SEEK_RELIC" -> aiChronicleTri(lang, "$name hunts a lost relic — its scouts are everywhere.", "$name تطارد أثراً مفقوداً — كشّافتها في كل مكان.", "${name}在寻觅失落的宝物——探子遍布各处。")
        "PURGE_CORRUPTION" -> aiChronicleTri(lang, "$name is purging corruption within its own halls.", "$name تطهّر الفساد داخل قاعاتها.", "${name}正在清理门内腐败。")
        "RAISE_TAXES" -> aiChronicleTri(lang, "$name raised its levies — merchants grumble, coffers fill.", "$name رفعت جباياتها — التجار يتذمرون والخزائن تمتلئ.", "${name}提高了赋税——商贾抱怨，库房渐满。")
        "LOWER_TAXES" -> aiChronicleTri(lang, "$name lowered its levies to win the people's hearts.", "$name خفّضت جباياتها لكسب قلوب الناس.", "${name}降低赋税以收民心。")
        "LIE_LOW" -> aiChronicleTri(lang, "$name has gone quiet behind its gates.", "$name صمتت خلف أبوابها.", "${name}闭门沉寂。")
        else -> aiChronicleTri(lang, "$name is moving — the teahouses are guessing why.", "$name تتحرك — والمقاهي تخمّن السبب.", "${name}有所动作——茶馆里众说纷纭。")
    }

private fun sectMoveTint(move: String, palette: WuxiaPalette): Color = when (move.uppercase()) {
    "DECLARE_WAR", "RAID_RIVAL", "SANCTION_PLAYER" -> palette.dangerText
    "BREAK_ALLIANCE", "RAISE_TAXES" -> palette.warningText
    "COURT_PLAYER", "MAKE_PEACE", "FORGE_ALLIANCE", "LOWER_TAXES" -> palette.positiveText
    else -> palette.accentGold
}
