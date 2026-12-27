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
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.EraRecord
import com.example.data.model.EraState
import com.example.data.model.RegionId
import com.example.data.model.SectInfo
import com.example.data.model.WorldHistoryEntry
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

/**
 * WP-E (AI Phase 3): the world history book — the land's counterpart
 * to the personal chronicle in [AiChronicleSection]. Where the
 * chronicle records what the Jianghu saw *you* do, this records what
 * happened to the world itself: regions taken and contested, truces,
 * calamities, migrations, and the turning of eras.
 *
 * Read-only over [Character] (`character.expansion.ai.worldHistory`,
 * `era`, `eraHistory`); [sects] only resolves actor ids to localized
 * names. Entries group by era — current era first, then finished
 * eras newest-first, then anything older than every recorded era —
 * newest first inside each group, importance 3 highlighted as
 * permanent history. The importance filter chips reuse the
 * chronicle's pattern and really filter. Rendering is bounded to
 * the latest [WORLD_HISTORY_UI_CAP] matching entries, with the true
 * total stated. Embeddable plain [Column], no callbacks.
 */
@Composable
fun WorldHistorySection(
    character: Character,
    sects: List<SectInfo> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val ai = character.expansion.ai

    var filter by remember(character.id) { mutableStateOf(WorldHistoryFilter.ALL) }

    val sectNames = remember(sects, lang) { sects.associate { it.id to it.name(lang) } }
    val filteredCount = remember(ai.worldHistory, filter) {
        ai.worldHistory.count { filter.accepts(it.importance) }
    }
    val groups = remember(ai.worldHistory, ai.era, ai.eraHistory, filter) {
        worldHistoryGroups(
            entries = ai.worldHistory,
            era = ai.era,
            eraHistory = ai.eraHistory,
            minImportance = filter.minImportance,
            cap = WORLD_HISTORY_UI_CAP
        )
    }
    val shownCount = remember(groups) { groups.sumOf { it.entries.size } }
    val filterCounts = remember(ai.worldHistory) {
        WorldHistoryFilter.entries.associateWith { option ->
            ai.worldHistory.count { option.accepts(it.importance) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("world_history_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "纪", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = worldHistoryTri(lang, "Book of World History", "كتاب تاريخ العالم", "天下史册"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = worldHistoryTri(
                        lang,
                        "What befell the land itself — not your deeds, but the world's.",
                        "ما حلّ بالأرض نفسها — ليست أفعالك، بل أفعال العالم.",
                        "记天下之事——非你一人之行，而是世道之变。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        if (ai.worldHistory.isEmpty()) {
            EmptyState(
                title = worldHistoryTri(lang, "The First Page Is Blank", "الصفحة الأولى فارغة", "史册未启"),
                message = worldHistoryTri(
                    lang,
                    "When regions change hands, calamities strike, or an age turns, " +
                        "the world will write its own history here — era by era.",
                    "حين تتبدل الأقاليم أيديها، أو تضرب الكوارث، أو ينقلب عصر، " +
                        "سيكتب العالم تاريخه هنا — عصراً بعد عصر.",
                    "当疆土易主、灾祸降临或时代转折之时，天下将自书其史——一世接一世。"
                ),
                sealChar = "纪"
            )
        } else {
            // Importance filter — real filtering, chronicle pattern.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorldHistoryFilter.entries.forEach { option ->
                    val count = filterCounts[option] ?: 0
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
                        modifier = Modifier.testTag("world_history_filter_${option.name}")
                    )
                }
            }

            if (groups.isEmpty()) {
                Text(
                    text = worldHistoryTri(
                        lang,
                        "Nothing in the world's history rises to this importance yet.",
                        "لا شيء في تاريخ العالم يبلغ هذه الأهمية بعد.",
                        "天下史中尚无达到此等分量之事。"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                )
            } else {
                groups.forEach { group ->
                    key(
                        group.eraKind, group.startedAge,
                        group.endedAge, group.isCurrent
                    ) {
                        WorldHistoryEraGroup(
                            group = group,
                            birthYear = character.birthYear,
                            sectNames = sectNames,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            palette = palette
                        )
                    }
                }
                if (filteredCount > shownCount) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC ->
                                "تُعرض أحدث ${formatNumber(shownCount, arabicNumerals)} من " +
                                    "${formatNumber(filteredCount, arabicNumerals)} قيداً."
                            AppLanguage.ENGLISH ->
                                "Showing the latest ${formatNumber(shownCount, arabicNumerals)} of " +
                                    "${formatNumber(filteredCount, arabicNumerals)} entries."
                            AppLanguage.CHINESE ->
                                "显示最近 ${formatNumber(shownCount, arabicNumerals)} 条，" +
                                    "共 ${formatNumber(filteredCount, arabicNumerals)} 条。"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("world_history_bounded_note")
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Era group + entry rows
// ---------------------------------------------------------------------------

@Composable
private fun WorldHistoryEraGroup(
    group: WorldEraGroup,
    birthYear: Int,
    sectNames: Map<String, String>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val accent = worldEraAccent(group.eraKind, palette)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_history_era_${group.eraKind.ifBlank { "EARLIER" }}_${group.startedAge ?: "x"}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SealStamp(text = "世", size = 26.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (group.eraKind.isBlank()) {
                        worldHistoryTri(lang, "Earlier Ages", "عصور أقدم", "更早的岁月")
                    } else {
                        worldEraLabel(group.eraKind, lang)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = worldEraRangeLabel(group, lang, arabicNumerals),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
            }
            if (group.isCurrent) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                    shadowElevation = 0.dp,
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = worldHistoryTri(lang, "Current age", "العصر الحالي", "当世"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = formatNumber(group.entries.size, arabicNumerals),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
        CloudDivider(color = accent.copy(alpha = 0.4f))
        group.entries.forEachIndexed { index, entry ->
            // Index keeps the key unique even for exact-duplicate
            // entries in an unsanitized save.
            key(
                index, entry.age, entry.kind, entry.regionId,
                entry.actorId, entry.textEn
            ) {
                WorldHistoryEntryRow(
                    entry = entry,
                    birthYear = birthYear,
                    sectNames = sectNames,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun WorldHistoryEntryRow(
    entry: WorldHistoryEntry,
    birthYear: Int,
    sectNames: Map<String, String>,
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
    val body = worldHistoryEntryText(entry, lang)
    val kindLabel = worldHistoryKindLabel(entry.kind, lang)
    val regionLabel = worldHistoryRegionLabel(entry.regionId, lang)
    val actorLabel = worldHistoryActorLabel(entry.actorId, sectNames, lang)
    // Negative ages are pre-birth history (heir rebase): show the
    // calendar year instead of a nonsensical negative age.
    val whenLabel = if (entry.age >= 0) {
        when (lang) {
            AppLanguage.ARABIC ->
                "عمر ${formatNumber(entry.age, arabicNumerals)} " +
                    "(${formatNumber(birthYear + entry.age, arabicNumerals)})"
            AppLanguage.ENGLISH ->
                "Age ${formatNumber(entry.age, arabicNumerals)} " +
                    "(${formatNumber(birthYear + entry.age, arabicNumerals)})"
            AppLanguage.CHINESE ->
                "${formatNumber(entry.age, arabicNumerals)}岁" +
                    "（${formatNumber(birthYear + entry.age, arabicNumerals)}年）"
        }
    } else {
        when (lang) {
            AppLanguage.ARABIC ->
                "قبل مولدك · ${formatNumber(birthYear + entry.age, arabicNumerals)}"
            AppLanguage.ENGLISH ->
                "Before your birth · ${formatNumber(birthYear + entry.age, arabicNumerals)}"
            AppLanguage.CHINESE ->
                "你出生之前 · ${formatNumber(birthYear + entry.age, arabicNumerals)}年"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("world_history_entry_${entry.kind}_${entry.age}"),
        verticalAlignment = Alignment.Top
    ) {
        // Ink spine with year/age node, mirroring the chronicle rows.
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
                    .border(width = 1.dp, color = accent.copy(alpha = 0.85f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (entry.age >= 0) {
                        formatNumber(entry.age, arabicNumerals)
                    } else {
                        "前"
                    },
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
                        text = whenLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (importance >= 3) {
                        SealStamp(text = worldHistoryKindGlyph(entry.kind), size = 24.dp, rotationDeg = -6f)
                    }
                }
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
                val meta = listOfNotNull(regionLabel, actorLabel)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        text = worldImportanceLabel(importance, lang),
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
// Pure helpers (internal so a future feature test source set can cover
// them; the feature modules currently have no test harness — see the
// WP-E report. No Compose, no state: inputs in, groups/labels out.)
// ---------------------------------------------------------------------------

/** Latest matching entries the book renders; the total is stated. */
internal const val WORLD_HISTORY_UI_CAP = 30

/** One era's slice of the book; blank [eraKind] = earlier ages. */
internal data class WorldEraGroup(
    val eraKind: String,
    val startedAge: Int?,
    val endedAge: Int?,
    val isCurrent: Boolean,
    val entries: List<WorldHistoryEntry>
)

internal enum class WorldHistoryFilter(val minImportance: Int) {
    ALL(1), REGIONAL(2), PERMANENT(3);

    fun accepts(importance: Int): Boolean = importance >= minImportance

    fun label(lang: AppLanguage): String = when (this) {
        ALL -> worldHistoryTri(lang, "All", "الكل", "全部")
        REGIONAL -> worldHistoryTri(lang, "Regional news+", "أخبار الأقاليم+", "地方大事+")
        PERMANENT -> worldHistoryTri(lang, "Permanent history", "تاريخ دائم", "永载史册")
    }
}

/**
 * Groups [entries] by era: current era first (age >= era start),
 * then finished eras from [eraHistory] newest-first (started <= age
 * < ended, latest end first), then an "earlier ages" group for
 * anything no recorded era covers. Assignment is by age range, not
 * the entry's stamped eraKind, so a repeated era kind never merges
 * two different ages. Only entries at [minImportance]+ are kept,
 * bounded to the latest [cap] of them; inside a group entries are
 * newest first (same age: reverse insertion). Empty groups drop.
 */
internal fun worldHistoryGroups(
    entries: List<WorldHistoryEntry>,
    era: EraState,
    eraHistory: List<EraRecord>,
    minImportance: Int,
    cap: Int
): List<WorldEraGroup> {
    val bounded = entries.withIndex()
        .filter { it.value.importance >= minImportance }
        .sortedWith(
            compareByDescending<IndexedValue<WorldHistoryEntry>> { it.value.age }
                .thenByDescending { it.index }
        )
        .take(cap.coerceAtLeast(0))
        .map { it.value }
    if (bounded.isEmpty()) return emptyList()

    val finished = eraHistory
        .filter { it.kind.isNotBlank() }
        .sortedWith(
            compareByDescending<EraRecord> { it.endedAge }
                .thenByDescending { it.startedAge }
        )
    val assigned = BooleanArray(bounded.size)
    val groups = mutableListOf<WorldEraGroup>()

    fun takeGroup(
        eraKind: String,
        startedAge: Int?,
        endedAge: Int?,
        isCurrent: Boolean,
        matches: (WorldHistoryEntry) -> Boolean
    ) {
        val picked = bounded.filterIndexed { index, entry ->
            !assigned[index] && matches(entry)
        }
        if (picked.isEmpty()) return
        bounded.forEachIndexed { index, entry ->
            if (!assigned[index] && matches(entry)) assigned[index] = true
        }
        groups += WorldEraGroup(eraKind, startedAge, endedAge, isCurrent, picked)
    }

    takeGroup(era.kind, era.startedAge, null, isCurrent = true) { entry ->
        entry.age >= era.startedAge
    }
    finished.forEach { record ->
        takeGroup(record.kind, record.startedAge, record.endedAge, isCurrent = false) { entry ->
            entry.age >= record.startedAge && entry.age < record.endedAge
        }
    }
    takeGroup("", null, null, isCurrent = false) { true }
    return groups
}

internal fun worldHistoryTri(lang: AppLanguage, en: String, ar: String, zh: String): String =
    when (lang) {
        AppLanguage.ARABIC -> ar
        AppLanguage.ENGLISH -> en
        AppLanguage.CHINESE -> zh
    }

/** "sect_azure_cloud" -> "Azure Cloud"; fallback when no catalog name. */
internal fun worldHistoryHumanize(id: String): String =
    id.removePrefix("sect_").removePrefix("npc_").removePrefix("fam_")
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
        .ifBlank { id }

/** EraKind vocabulary -> trilingual age name; unknown kinds humanize. */
internal fun worldEraLabel(kind: String, lang: AppLanguage): String =
    when (kind.trim().uppercase()) {
        "PROSPERITY" -> worldHistoryTri(lang, "Age of Prosperity", "عصر الرخاء", "盛世")
        "TURMOIL" -> worldHistoryTri(lang, "Age of Turmoil", "عصر الاضطراب", "乱世")
        "STAGNATION" -> worldHistoryTri(lang, "Age of Stagnation", "عصر الركود", "停滞之世")
        "RECOVERY" -> worldHistoryTri(lang, "Age of Recovery", "عصر التعافي", "复苏之世")
        else -> worldHistoryHumanize(kind)
    }

private fun worldEraAccent(kind: String, palette: WuxiaPalette): Color =
    when (kind.trim().uppercase()) {
        "TURMOIL" -> palette.cinnabar
        "PROSPERITY" -> palette.positiveText
        "RECOVERY" -> palette.accentGold
        else -> palette.warningText
    }

internal fun worldEraRangeLabel(
    group: WorldEraGroup,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val started = group.startedAge
    val ended = group.endedAge
    return when {
        group.isCurrent && started != null -> when (lang) {
            AppLanguage.ARABIC -> "منذ عمر ${formatNumber(started, arabicNumerals)}"
            AppLanguage.ENGLISH -> "Since age ${formatNumber(started, arabicNumerals)}"
            AppLanguage.CHINESE -> "始于${formatNumber(started, arabicNumerals)}岁"
        }
        started != null && ended != null -> when (lang) {
            AppLanguage.ARABIC ->
                "عمر ${formatNumber(started, arabicNumerals)} – ${formatNumber(ended, arabicNumerals)}"
            AppLanguage.ENGLISH ->
                "Ages ${formatNumber(started, arabicNumerals)} – ${formatNumber(ended, arabicNumerals)}"
            AppLanguage.CHINESE ->
                "${formatNumber(started, arabicNumerals)}岁 – ${formatNumber(ended, arabicNumerals)}岁"
        }
        else -> worldHistoryTri(
            lang,
            "Before the recorded eras",
            "قبل العصور المسجلة",
            "有史记载之前"
        )
    }
}

internal fun worldImportanceLabel(importance: Int, lang: AppLanguage): String =
    when (importance.coerceIn(1, 3)) {
        3 -> worldHistoryTri(lang, "Permanent history", "تاريخ دائم", "永载史册")
        2 -> worldHistoryTri(lang, "Regional news", "خبر إقليمي", "地方大事")
        else -> worldHistoryTri(lang, "Local talk", "حديث محلي", "乡里闲话")
    }

internal fun worldHistoryEntryText(entry: WorldHistoryEntry, lang: AppLanguage): String {
    val preferred = when (lang) {
        AppLanguage.ARABIC -> entry.textAr
        AppLanguage.ENGLISH -> entry.textEn
        AppLanguage.CHINESE -> entry.textZh
    }
    return preferred.ifBlank { entry.textEn }
        .ifBlank { entry.textAr }
        .ifBlank { entry.textZh }
}

/** Region label for a stored id (legacy ids canonicalize); null if none. */
internal fun worldHistoryRegionLabel(regionId: String, lang: AppLanguage): String? {
    if (regionId.isBlank()) return null
    val region = runCatching { RegionId.valueOf(regionId.trim().uppercase()) }
        .getOrNull()?.canonical() ?: return worldHistoryHumanize(regionId)
    return when (lang) {
        AppLanguage.ARABIC -> region.labelAr
        AppLanguage.ENGLISH -> region.labelEn
        AppLanguage.CHINESE -> region.labelZh
    }
}

/** Actor label: the player, a catalog sect, or a humanized id. */
internal fun worldHistoryActorLabel(
    actorId: String,
    sectNames: Map<String, String>,
    lang: AppLanguage
): String? {
    val id = actorId.trim()
    if (id.isBlank()) return null
    if (id.equals("player", ignoreCase = true)) {
        return worldHistoryTri(lang, "By your hand", "بيدك", "出自你手")
    }
    return sectNames[id] ?: worldHistoryHumanize(id)
}

/**
 * World-history kind vocabulary -> trilingual label. The vocabulary
 * is open String by contract, so unknown kinds humanize instead of
 * breaking; add new engine kinds here as they land.
 */
internal fun worldHistoryKindLabel(kind: String, lang: AppLanguage): String =
    when (kind.trim().uppercase()) {
        "TERRITORY_TAKEN" -> worldHistoryTri(lang, "Region Taken", "سقوط إقليم", "疆土易主")
        "TERRITORY_LOST" -> worldHistoryTri(lang, "Region Lost", "ضياع إقليم", "失地")
        "TERRITORY_CONTESTED", "CONTEST_STARTED" ->
            worldHistoryTri(lang, "Contest Begins", "بدء المنازعة", "争夺开启")
        "CONTEST_SETTLED", "TERRITORY_SETTLED" ->
            worldHistoryTri(lang, "Contest Settled", "حسم المنازعة", "争夺落定")
        "WAR_DECLARED", "SECT_WAR" -> worldHistoryTri(lang, "War Declared", "إعلان حرب", "宣战")
        "TRUCE", "TRUCE_SIGNED", "PEACE" -> worldHistoryTri(lang, "Truce", "هدنة", "停战")
        "DISASTER_STARTED", "DISASTER" -> worldHistoryTri(lang, "Calamity", "كارثة", "灾祸")
        "DISASTER_ENDED", "DISASTER_RECOVERY" ->
            worldHistoryTri(lang, "Calamity Passes", "انقضاء الكارثة", "灾祸平息")
        "DROUGHT" -> worldHistoryTri(lang, "Drought", "جفاف", "干旱")
        "FLOOD" -> worldHistoryTri(lang, "Flood", "فيضان", "洪水")
        "PLAGUE" -> worldHistoryTri(lang, "Plague", "وباء", "瘟疫")
        "FAMINE" -> worldHistoryTri(lang, "Famine", "مجاعة", "饥荒")
        "ERA_TURNED", "ERA_STARTED", "ERA_CHANGED" ->
            worldHistoryTri(lang, "Age Turns", "انقلاب العصر", "时代转折")
        "MIGRATION", "MIGRATION_WAVE" -> worldHistoryTri(lang, "Migration", "هجرة", "迁徙")
        "OMENS" -> worldHistoryTri(lang, "Omens", "علامات غريبة", "异象")
        "ALLIANCE", "SECT_ALLIANCE" -> worldHistoryTri(lang, "Alliance", "تحالف", "结盟")
        "ALLIANCE_BROKEN", "SECT_ALLIANCE_BROKEN" ->
            worldHistoryTri(lang, "Alliance Broken", "نقض تحالف", "盟约破裂")
        "SECT_FOUNDED" -> worldHistoryTri(lang, "Sect Founded", "تأسيس طائفة", "立派")
        "SECT_FALLEN" -> worldHistoryTri(lang, "Sect Fallen", "سقوط طائفة", "灭门")
        "TOURNAMENT" -> worldHistoryTri(lang, "Tournament", "بطولة", "比武大会")
        "RELIC" -> worldHistoryTri(lang, "Relic Surfaces", "ظهور أثر", "宝物现世")
        else -> worldHistoryHumanize(kind)
    }

internal fun worldHistoryKindGlyph(kind: String): String =
    when (kind.trim().uppercase()) {
        "TERRITORY_TAKEN", "TERRITORY_LOST", "WAR_DECLARED", "SECT_WAR" -> "战"
        "TRUCE", "TRUCE_SIGNED", "PEACE", "ALLIANCE", "SECT_ALLIANCE" -> "盟"
        "DISASTER_STARTED", "DISASTER", "DROUGHT", "FLOOD", "PLAGUE", "FAMINE" -> "灾"
        "ERA_TURNED", "ERA_STARTED", "ERA_CHANGED" -> "世"
        "MIGRATION", "MIGRATION_WAVE" -> "徙"
        "OMENS" -> "兆"
        else -> "纪"
    }
