package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.LifeLogEntry
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.ReputationTier
import com.example.data.model.SectInfo
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.WuxiaFeedbackController
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.AutoAdvanceStopRule
import com.example.ui.components.CharacterHeader
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FeedEntryCategory
import com.example.ui.components.LifeFeedCard
import com.example.ui.components.LifeSummarySheet
import com.example.ui.components.LoadingState
import com.example.ui.components.SealPressButton
import com.example.ui.components.SeasonTransitionBanner
import com.example.ui.components.StatBar
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.categoryTint
import com.example.ui.components.classifyEntry
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.YinYangKarmaBar
import com.example.ui.navigation.ROUTE_ACTIVITIES
import com.example.ui.navigation.ROUTE_PEOPLE
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle
import kotlinx.coroutines.delay

@Immutable
private data class ActiveGoalItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun LifeScreen(
    character: Character,
    sect: SectInfo?,
    canBreakthrough: Boolean,
    breakthroughBlocker: String? = null,
    onAgeUp: () -> Unit,
    onBreakthrough: () -> Unit,
    onTreatDeviation: () -> Unit,
    hasBlockingOverlay: Boolean = false,
    onNavigateTab: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val sectLabel = sect?.let { "${it.name(lang)} · ${it.rankLabel(character.sectRankIndex, lang)}" }
    val listState = rememberLazyListState()

    // Search, Category Filter & Summary Sheet
    var searchQuery by remember(character.id) { mutableStateOf("") }
    var selectedCategory by remember(character.id) { mutableStateOf<FeedEntryCategory?>(null) }
    var showSearchField by remember(character.id) { mutableStateOf(false) }
    var showFilterChips by remember(character.id) { mutableStateOf(false) }
    var showLifeSummary by remember { mutableStateOf(false) }

    // Year Transition Season Banner & Staggered Feed Entrance
    var lastObservedAge by remember(character.id) { mutableIntStateOf(character.currentAge) }
    var recentTransitionAge by remember(character.id) { mutableStateOf<Int?>(null) }
    var showSeasonBanner by remember(character.id) { mutableStateOf(false) }

    LaunchedEffect(character.currentAge) {
        if (character.currentAge > lastObservedAge) {
            lastObservedAge = character.currentAge
            recentTransitionAge = character.currentAge
            showSeasonBanner = true
            delay(1700L)
            showSeasonBanner = false
        } else {
            lastObservedAge = character.currentAge
        }
    }

    // Auto-Advance Loop
    var autoAdvanceRule by remember(character.id) { mutableStateOf<AutoAdvanceStopRule?>(null) }
    LaunchedEffect(
        autoAdvanceRule,
        character.currentAge,
        character.isAlive,
        hasBlockingOverlay,
        canBreakthrough,
        character.stats.health,
        character.cultivation.deviation
    ) {
        val rule = autoAdvanceRule ?: return@LaunchedEffect
        if (!character.isAlive) {
            autoAdvanceRule = null
            return@LaunchedEffect
        }
        val shouldStop = when (rule) {
            AutoAdvanceStopRule.ANY_EVENT -> hasBlockingOverlay
            AutoAdvanceStopRule.MAJOR_EVENT -> hasBlockingOverlay
            AutoAdvanceStopRule.BREAKTHROUGH -> canBreakthrough || hasBlockingOverlay
            AutoAdvanceStopRule.DANGER ->
                hasBlockingOverlay ||
                    character.stats.health < 30 ||
                    character.cultivation.deviation != QiDeviationSeverity.NONE
        }
        if (shouldStop) {
            autoAdvanceRule = null
            return@LaunchedEffect
        }
        delay(760L)
        onAgeUp()
    }

    val highlightNames = remember(character.name, character.relationships, sectLabel) {
        buildList {
            if (character.name.isNotBlank()) add(character.name)
            character.relationships.forEach { if (it.name.isNotBlank()) add(it.name) }
            sect?.name(lang)?.let { if (it.isNotBlank()) add(it) }
        }.distinct()
    }

    val filteredLog by remember(character.lifeLog, searchQuery, selectedCategory, lang) {
        derivedStateOf {
            val q = searchQuery.trim()
            character.lifeLog.withIndex().filter { (_, entry) ->
                val catOk = selectedCategory == null || classifyEntry(entry) == selectedCategory
                val queryOk = q.isEmpty() || entry.text(lang).contains(q, ignoreCase = true)
                catOk && queryOk
            }
        }
    }

    val groupedLog by remember(filteredLog) {
        derivedStateOf {
            filteredLog.groupBy { it.value.age }
        }
    }

    val situationSummary = remember(character, sect, lang, arabicNumerals) {
        buildSituationSummary(character, sect, lang, arabicNumerals)
    }

    val activeGoals = remember(character, sect, canBreakthrough, lang, arabicNumerals, palette) {
        buildActiveGoals(
            character = character,
            sect = sect,
            canBreakthrough = canBreakthrough,
            lang = lang,
            arabicNumerals = arabicNumerals,
            palette = palette,
            onBreakthrough = onBreakthrough,
            onTreatDeviation = onTreatDeviation,
            onNavigateTab = onNavigateTab
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideTwoPane = maxWidth >= 840.dp
        val horizontalPad = 12.dp

        if (isLoading) {
            LoadingState(
                message = when (lang) {
                    AppLanguage.ARABIC -> "جاري استحضار سجل الحياة..."
                    AppLanguage.ENGLISH -> "Unrolling life chronicle..."
                    AppLanguage.CHINESE -> "正在展开生平画卷..."
                },
                modifier = Modifier.align(Alignment.Center)
            )
            return@BoxWithConstraints
        }

        if (isWideTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT PANE: Hero Header + Quick Stats + Situation + Floating 72dp Seal
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CharacterHeader(
                            character = character,
                            sectName = sectLabel,
                            canBreakthrough = canBreakthrough,
                            breakthroughBlocker = breakthroughBlocker,
                            onBreakthroughClick = onBreakthrough,
                            onTreatDeviationClick = onTreatDeviation,
                            collapsed = false
                        )
                        SeasonTransitionBanner(
                            visible = showSeasonBanner,
                            age = character.currentAge,
                            year = character.birthYear + character.currentAge,
                            region = character.location.region,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (!errorMessage.isNullOrBlank()) {
                                item(key = "life_error_banner") {
                                    ErrorState(
                                        title = stringResource(R.string.life_feed_title),
                                        message = errorMessage,
                                        onRetry = onRetry
                                    )
                                }
                            }
                            item(key = "quick_stats_strip") {
                                QuickStatsStripCard(
                                    character = character,
                                    lang = lang,
                                    arabicNumerals = arabicNumerals
                                )
                            }
                            item(key = "current_situation_card") {
                                CurrentSituationCard(
                                    situationSummary = situationSummary,
                                    activeGoals = activeGoals,
                                    lang = lang,
                                    feedback = feedback
                                )
                            }
                        }
                    }

                    SealPressButton(
                        enabled = character.isAlive,
                        autoAdvanceRule = autoAdvanceRule,
                        onTapAdvance = onAgeUp,
                        onSelectAutoAdvance = { rule -> autoAdvanceRule = rule },
                        onStopAutoAdvance = { autoAdvanceRule = null },
                        compactFloating = true,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    )
                }

                // RIGHT PANE: Slim Chronicle Toolbar + Sticky Ink Timeline Feed
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    FeedToolbarSection(
                        lang = lang,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        showSearchField = showSearchField,
                        onToggleSearch = { showSearchField = !showSearchField },
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        showFilterChips = showFilterChips,
                        onToggleFilters = { showFilterChips = !showFilterChips },
                        onOpenSummary = { showLifeSummary = true },
                        feedback = feedback
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("life_feed_list"),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        timelineFeedItems(
                            groupedLog = groupedLog,
                            hasAnyLog = character.lifeLog.isNotEmpty(),
                            highlightNames = highlightNames,
                            recentTransitionAge = recentTransitionAge,
                            reducedMotion = reducedMotion,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            palette = palette
                        )
                    }
                }
            }
        } else {
            // PHONE / COMPACT SCREEN (< 840dp): Slim toolbar + sticky-year feed + 72dp floating seal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = horizontalPad)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    FeedToolbarSection(
                        lang = lang,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        showSearchField = showSearchField,
                        onToggleSearch = { showSearchField = !showSearchField },
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        showFilterChips = showFilterChips,
                        onToggleFilters = { showFilterChips = !showFilterChips },
                        onOpenSummary = { showLifeSummary = true },
                        feedback = feedback
                    )

                    SeasonTransitionBanner(
                        visible = showSeasonBanner,
                        age = character.currentAge,
                        year = character.birthYear + character.currentAge,
                        region = character.location.region,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("life_feed_list"),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!errorMessage.isNullOrBlank()) {
                            item(key = "life_error_banner") {
                                ErrorState(
                                    title = stringResource(R.string.life_feed_title),
                                    message = errorMessage,
                                    onRetry = onRetry
                                )
                            }
                        }

                        timelineFeedItems(
                            groupedLog = groupedLog,
                            hasAnyLog = character.lifeLog.isNotEmpty(),
                            highlightNames = highlightNames,
                            recentTransitionAge = recentTransitionAge,
                            reducedMotion = reducedMotion,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            palette = palette
                        )
                    }
                }

                // Floating 72dp circular seal over content — no full-width bar eating space
                SealPressButton(
                    enabled = character.isAlive,
                    autoAdvanceRule = autoAdvanceRule,
                    onTapAdvance = onAgeUp,
                    onSelectAutoAdvance = { rule -> autoAdvanceRule = rule },
                    onStopAutoAdvance = { autoAdvanceRule = null },
                    compactFloating = true,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                )
            }
        }
    }

    if (showLifeSummary) {
        LifeSummarySheet(
            character = character,
            sect = sect,
            onDismiss = { showLifeSummary = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickStatsStripCard(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBar(
                    label = stringResource(R.string.stat_qi),
                    value = character.stats.qi,
                    color = semantic.qi,
                    icon = Icons.Default.Bolt,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                StatBar(
                    label = stringResource(R.string.stat_health),
                    value = character.stats.health,
                    color = semantic.dangerText,
                    icon = Icons.Default.Favorite,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                StatBar(
                    label = stringResource(R.string.stat_smarts),
                    value = character.stats.smarts,
                    color = semantic.warning,
                    icon = Icons.Default.Psychology,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                StatBar(
                    label = stringResource(R.string.stat_looks),
                    value = character.stats.looks,
                    color = semantic.charm,
                    icon = Icons.Default.AutoAwesome,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            }

            CloudDivider()

            val repTier = ReputationTier.fromStats(character.stats.reputation, character.stats.karma)
            val repLabel = when (lang) {
                AppLanguage.ARABIC -> repTier.labelAr
                AppLanguage.ENGLISH -> repTier.labelEn
                AppLanguage.CHINESE -> repTier.labelZh
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SecondaryMetricChip(
                    icon = Icons.Default.MonetizationOn,
                    label = "${stringResource(R.string.stat_wealth)}: ${formatNumber(character.stats.wealth, arabicNumerals)}",
                    tint = palette.accentGold
                )
                SecondaryMetricChip(
                    icon = Icons.Default.MilitaryTech,
                    label = "${stringResource(R.string.stat_reputation)}: ${formatNumber(character.stats.reputation, arabicNumerals)} ($repLabel)",
                    tint = palette.accentGold
                )
            }

            YinYangKarmaBar(karma = character.stats.karma)
        }
    }
}

@Composable
private fun CurrentSituationCard(
    situationSummary: String,
    activeGoals: List<ActiveGoalItem>,
    lang: AppLanguage,
    feedback: WuxiaFeedbackController
) {
    val palette = WuxiaTheme.colors
    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "الوضع الراهن"
                        AppLanguage.ENGLISH -> "Current Situation"
                        AppLanguage.CHINESE -> "当前境遇"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            Text(
                text = situationSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (activeGoals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeGoals.forEach { goal ->
                        val interactionSource = remember(goal.id) { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.5.dp, goal.accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .wuxiaPressFeedback(interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        feedback.tapTick()
                                        goal.onClick()
                                    }
                                )
                                .testTag("life_goal_${goal.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = goal.icon,
                                    contentDescription = null,
                                    tint = goal.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = goal.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedToolbarSection(
    lang: AppLanguage,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showSearchField: Boolean,
    onToggleSearch: () -> Unit,
    selectedCategory: FeedEntryCategory?,
    onSelectCategory: (FeedEntryCategory?) -> Unit,
    showFilterChips: Boolean,
    onToggleFilters: () -> Unit,
    onOpenSummary: () -> Unit,
    feedback: WuxiaFeedbackController
) {
    val palette = WuxiaTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val clearLabel = when (lang) {
        AppLanguage.ARABIC -> "مسح البحث"
        AppLanguage.ENGLISH -> "Clear search"
        AppLanguage.CHINESE -> "清空搜索"
    }
    val searchLabel = when (lang) {
        AppLanguage.ARABIC -> "بحث"
        AppLanguage.ENGLISH -> "Search chronicle"
        AppLanguage.CHINESE -> "搜索"
    }
    val filterLabel = when (lang) {
        AppLanguage.ARABIC -> "تصفية"
        AppLanguage.ENGLISH -> "Filter events"
        AppLanguage.CHINESE -> "筛选"
    }
    val summaryLabel = when (lang) {
        AppLanguage.ARABIC -> "ملخص الحياة"
        AppLanguage.ENGLISH -> "Life Summary"
        AppLanguage.CHINESE -> "生平总览"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp, max = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.HistoryEdu,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.life_feed_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        feedback.tapTick()
                        onToggleSearch()
                    },
                    modifier = Modifier.size(48.dp).testTag("life_search_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = searchLabel,
                        tint = if (showSearchField || searchQuery.isNotEmpty()) palette.accentGold else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        feedback.tapTick()
                        onToggleFilters()
                    },
                    modifier = Modifier.size(48.dp).testTag("life_filter_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = filterLabel,
                        tint = if (showFilterChips || selectedCategory != null) palette.accentGold else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        feedback.scrollOpen()
                        onOpenSummary()
                    },
                    modifier = Modifier.size(48.dp).testTag("life_summary_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Summarize,
                        contentDescription = summaryLabel,
                        tint = palette.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSearchField || searchQuery.isNotEmpty(),
            enter = expandVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeIn(WuxiaMotion.fastSpec(reducedMotion)),
            exit = shrinkVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeOut(WuxiaMotion.fastSpec(reducedMotion))
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "ابحث في السجل..."
                            AppLanguage.ENGLISH -> "Search chronicle..."
                            AppLanguage.CHINESE -> "搜索江湖记事..."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentGold)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                feedback.tapTick()
                                onSearchChange("")
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = clearLabel, tint = palette.textTertiary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentGold,
                    unfocusedBorderColor = palette.hairline,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("life_search_input")
            )
        }

        AnimatedVisibility(
            visible = showFilterChips || selectedCategory != null,
            enter = expandVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeIn(WuxiaMotion.fastSpec(reducedMotion)),
            exit = shrinkVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeOut(WuxiaMotion.fastSpec(reducedMotion))
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "filter_all") {
                    val selected = selectedCategory == null
                    FilterChip(
                        selected = selected,
                        onClick = {
                            feedback.tapTick()
                            onSelectCategory(null)
                        },
                        label = {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الكل"
                                    AppLanguage.ENGLISH -> "All"
                                    AppLanguage.CHINESE -> "全部"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        )
                    )
                }
                items(FeedEntryCategory.entries, key = { it.name }) { cat ->
                    val selected = selectedCategory == cat
                    val catTint = categoryTint(cat, palette)
                    val catLabel = when (lang) {
                        AppLanguage.ARABIC -> cat.labelAr
                        AppLanguage.ENGLISH -> cat.labelEn
                        AppLanguage.CHINESE -> cat.labelZh
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            feedback.tapTick()
                            onSelectCategory(if (selected) null else cat)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selected) RicePaper else catTint,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catTint.copy(alpha = 0.85f),
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.timelineFeedItems(
    groupedLog: Map<Int, List<IndexedValue<LifeLogEntry>>>,
    hasAnyLog: Boolean,
    highlightNames: List<String>,
    recentTransitionAge: Int?,
    reducedMotion: Boolean,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    if (groupedLog.isEmpty()) {
        item(key = "empty_feed") {
            EmptyState(
                title = stringResource(R.string.life_feed_title),
                message = if (!hasAnyLog) {
                    stringResource(R.string.life_feed_empty)
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "لا توجد سجلات تطابق البحث الحالي."
                        AppLanguage.ENGLISH -> "No chronicle entries match this filter."
                        AppLanguage.CHINESE -> "暂无符合筛选条件的记事。"
                    }
                },
                sealChar = "史"
            )
        }
    } else {
        groupedLog.forEach { (age, entriesForAge) ->
            stickyHeader(key = "age_header_$age") {
                Surface(
                    color = palette.base.copy(alpha = 0.94f),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.elevated,
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${formatNumber(age, arabicNumerals)}岁 · ${stringResource(R.string.age_years, age)}",
                                style = ornamentalNumeralStyle(lang == AppLanguage.ARABIC, palette).copy(
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentGold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        CloudDivider(
                            color = palette.hairline,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            itemsIndexed(
                items = entriesForAge,
                key = { _, indexed -> "${indexed.index}_${indexed.value.age}_${indexed.value.textEn.hashCode()}" }
            ) { idxInYear, indexed ->
                val isNewYearEntry = recentTransitionAge == indexed.value.age
                var cardVisible by remember(indexed.index, recentTransitionAge, reducedMotion) {
                    mutableStateOf(!isNewYearEntry || reducedMotion)
                }
                LaunchedEffect(indexed.index, recentTransitionAge, reducedMotion) {
                    if (isNewYearEntry && !reducedMotion) {
                        cardVisible = false
                        delay((idxInYear * 95L).coerceAtMost(450L))
                        cardVisible = true
                    }
                }

                AnimatedVisibility(
                    visible = cardVisible,
                    enter = fadeIn(WuxiaMotion.normalSpec(reducedMotion)) +
                        slideInVertically(WuxiaMotion.normalSpec(reducedMotion)) { it / 4 }
                ) {
                    LifeFeedCard(
                        entry = indexed.value,
                        highlightNames = highlightNames
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryMetricChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    val palette = WuxiaTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
        }
    }
}

private fun buildSituationSummary(
    character: Character,
    sect: SectInfo?,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val ageNum = formatNumber(character.currentAge, arabicNumerals)
    if (character.prisonYearsLeft > 0) {
        val prisonNum = formatNumber(character.prisonYearsLeft, arabicNumerals)
        return when (lang) {
            AppLanguage.ARABIC -> "سجين في الزنزانة ($prisonNum سنوات متبقية) · ${character.location.displayName(lang)}"
            AppLanguage.ENGLISH -> "Imprisoned ($prisonNum yrs remaining) · ${character.location.displayName(lang)}"
            AppLanguage.CHINESE -> "身陷囹圄（尚余${prisonNum}年）· ${character.location.displayName(lang)}"
        }
    }
    if (sect != null) {
        val rank = sect.rankLabel(character.sectRankIndex, lang)
        return when (lang) {
            AppLanguage.ARABIC -> "تلميذ في ${sect.name(lang)} · $rank · السنة $ageNum"
            AppLanguage.ENGLISH -> "Disciple of ${sect.name(lang)} · $rank · Year $ageNum"
            AppLanguage.CHINESE -> "${sect.name(lang)}弟子 · $rank · 历练第${ageNum}年"
        }
    }
    return when (lang) {
        AppLanguage.ARABIC -> "فنان قتالي متجول في ${character.location.displayName(lang)} · السنة $ageNum"
        AppLanguage.ENGLISH -> "Wandering Jianghu in ${character.location.displayName(lang)} · Year $ageNum"
        AppLanguage.CHINESE -> "游历${character.location.displayName(lang)} · 江湖第${ageNum}年"
    }
}

private fun buildActiveGoals(
    character: Character,
    sect: SectInfo?,
    canBreakthrough: Boolean,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette,
    onBreakthrough: () -> Unit,
    onTreatDeviation: () -> Unit,
    onNavigateTab: (String) -> Unit
): List<ActiveGoalItem> {
    val goals = mutableListOf<ActiveGoalItem>()
    val pct = formatNumber(character.cultivation.progress, arabicNumerals)

    if (character.cultivation.deviation != QiDeviationSeverity.NONE) {
        goals += ActiveGoalItem(
            id = "goal_deviation",
            title = when (lang) {
                AppLanguage.ARABIC -> "علاج انحراف التشي العاجل"
                AppLanguage.ENGLISH -> "Purge Qi Deviation immediately"
                AppLanguage.CHINESE -> "急需调理走火入魔"
            },
            icon = Icons.Default.Warning,
            accent = palette.dangerText,
            onClick = onTreatDeviation
        )
    }

    if (canBreakthrough) {
        goals += ActiveGoalItem(
            id = "goal_breakthrough",
            title = when (lang) {
                AppLanguage.ARABIC -> "اختراق المستوى الروحي متاح الآن"
                AppLanguage.ENGLISH -> "Attempt Realm Breakthrough now"
                AppLanguage.CHINESE -> "境界圆满，立即破境"
            },
            icon = Icons.Default.Bolt,
            accent = palette.accentGold,
            onClick = onBreakthrough
        )
    } else {
        goals += ActiveGoalItem(
            id = "goal_cultivate",
            title = when (lang) {
                AppLanguage.ARABIC -> "تدرب لتصل إلى ١٠٠٪ للتقدم الروحي ($pct%)"
                AppLanguage.ENGLISH -> "Cultivate toward next realm ($pct%)"
                AppLanguage.CHINESE -> "潜心修炼冲击下重境界（$pct%）"
            },
            icon = Icons.Default.SelfImprovement,
            accent = palette.positiveText,
            onClick = { onNavigateTab(ROUTE_ACTIVITIES) }
        )
    }

    if (sect == null && character.currentAge >= 12) {
        goals += ActiveGoalItem(
            id = "goal_sect",
            title = when (lang) {
                AppLanguage.ARABIC -> "انضم إلى طائفة قتالية لتلقي التدريب"
                AppLanguage.ENGLISH -> "Seek and join a Martial Sect"
                AppLanguage.CHINESE -> "拜入名门正派习武"
            },
            icon = Icons.Default.Explore,
            accent = palette.warningText,
            onClick = { onNavigateTab(ROUTE_ACTIVITIES) }
        )
    }

    if (character.relationships.isEmpty() || character.relationships.any { it.neglectedYears >= 3 && it.isAlive }) {
        goals += ActiveGoalItem(
            id = "goal_bonds",
            title = when (lang) {
                AppLanguage.ARABIC -> "تواصل مع رفاقك وعائلتك في الجيانغهو"
                AppLanguage.ENGLISH -> "Visit allies and nurture Jianghu bonds"
                AppLanguage.CHINESE -> "拜访故交，维系江湖情谊"
            },
            icon = Icons.Default.Groups,
            accent = palette.accentGold,
            onClick = { onNavigateTab(ROUTE_PEOPLE) }
        )
    }

    return goals.take(3)
}
