package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.LifeLogEntry
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.SectInfo
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.data.model.AscensionEndingState
import com.example.ui.components.AscensionAnnouncementDialog
import com.example.ui.components.AscensionSealSheet
import com.example.ui.components.AscensionSealStatusCard
import com.example.ui.components.AutoAdvanceStopRule
import com.example.ui.components.CharacterHeader
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LifeFeedCard
import com.example.ui.components.LoadingState
import com.example.ui.components.SealPressButton
import com.example.ui.components.SeasonTransitionBanner
import com.example.ui.components.WantedChip
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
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

    // Year Transition Season Banner & Staggered Feed Entrance
    var lastObservedAge by remember(character.id) { mutableIntStateOf(character.currentAge) }
    var recentTransitionAge by remember(character.id) { mutableStateOf<Int?>(null) }
    var showSeasonBanner by remember(character.id) { mutableStateOf(false) }
    var showAscensionSheet by remember { mutableStateOf(false) }
    var announcementDismissed by remember(character.id) { mutableStateOf(false) }
    val sealState = character.expansion.ascensionSeal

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

    // Only keep events from the last 5 years
    val recentFiveYearLog by remember(character.lifeLog, character.currentAge) {
        derivedStateOf {
            val minAge = (character.currentAge - 4).coerceAtLeast(0)
            character.lifeLog.withIndex().filter { (_, entry) -> entry.age >= minAge }
        }
    }

    val groupedLog by remember(recentFiveYearLog) {
        derivedStateOf {
            recentFiveYearLog.groupBy { it.value.age }
        }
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
                // LEFT PANE: Header + 4 Stat Cards + Daily HUD + Bottom-Center Age Seal & AP
                Box(
                    modifier = Modifier
                        .weight(0.45f)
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
                        // Phase 2: wanted/heat chip under the header.
                        WantedChip(character = character)
                        SeasonTransitionBanner(
                            visible = showSeasonBanner,
                            age = character.currentAge,
                            year = character.birthYear + character.currentAge,
                            region = character.location.region,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 108.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!errorMessage.isNullOrBlank()) {
                                item(key = "life_error_banner") {
                                    ErrorState(
                                        title = when (lang) {
                                            AppLanguage.ARABIC -> "تعذر التحديث"
                                            AppLanguage.ENGLISH -> "Update Error"
                                            AppLanguage.CHINESE -> "状态异常"
                                        },
                                        message = errorMessage,
                                        onRetry = onRetry
                                    )
                                }
                            }
                            item(key = "stat_faces_grid") {
                                StatFacesGridCard(
                                    character = character,
                                    lang = lang,
                                    arabicNumerals = arabicNumerals
                                )
                            }
                            if (sealState.millennialTrialActive || sealState.endingState != AscensionEndingState.NONE) {
                                item(key = "wide_ascension_seal_card") {
                                    AscensionSealStatusCard(
                                        sealState = sealState,
                                        onOpenDetails = { showAscensionSheet = true }
                                    )
                                }
                            }
                        }
                    }

                    BottomCenterAgeAndApDock(
                        character = character,
                        hasBlockingOverlay = hasBlockingOverlay,
                        autoAdvanceRule = autoAdvanceRule,
                        onAgeUp = onAgeUp,
                        onSelectAutoAdvance = { autoAdvanceRule = it },
                        onStopAutoAdvance = { autoAdvanceRule = null },
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    )
                }

                // RIGHT PANE: Recent Events Chronicle (last 5 years, no redundant summary bar)
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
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
            // PHONE / COMPACT SCREEN (< 840dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = horizontalPad)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SeasonTransitionBanner(
                        visible = showSeasonBanner,
                        age = character.currentAge,
                        year = character.birthYear + character.currentAge,
                        region = character.location.region,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )
                    // Phase 2: wanted/heat chip in the compact header.
                    WantedChip(character = character)

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("life_feed_list"),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 114.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!errorMessage.isNullOrBlank()) {
                            item(key = "life_error_banner") {
                                ErrorState(
                                    title = when (lang) {
                                        AppLanguage.ARABIC -> "تعذر التحديث"
                                        AppLanguage.ENGLISH -> "Update Error"
                                        AppLanguage.CHINESE -> "状态异常"
                                    },
                                    message = errorMessage,
                                    onRetry = onRetry
                                )
                            }
                        }

                        item(key = "phone_stat_faces_grid") {
                            StatFacesGridCard(
                                character = character,
                                lang = lang,
                                arabicNumerals = arabicNumerals
                            )
                        }
                        if (sealState.millennialTrialActive || sealState.endingState != AscensionEndingState.NONE) {
                            item(key = "phone_ascension_seal_card") {
                                AscensionSealStatusCard(
                                    sealState = sealState,
                                    onOpenDetails = { showAscensionSheet = true }
                                )
                            }
                        }

                        timelineFeedItems(
                            groupedLog = groupedLog,
                            highlightNames = highlightNames,
                            recentTransitionAge = recentTransitionAge,
                            reducedMotion = reducedMotion,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            palette = palette
                        )
                    }
                }

                // Bottom-Center Age-Up Seal + 3 AP counters
                BottomCenterAgeAndApDock(
                    character = character,
                    hasBlockingOverlay = hasBlockingOverlay,
                    autoAdvanceRule = autoAdvanceRule,
                    onAgeUp = onAgeUp,
                    onSelectAutoAdvance = { autoAdvanceRule = it },
                    onStopAutoAdvance = { autoAdvanceRule = null },
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                )
            }
        }
    }

    if (showAscensionSheet) {
        AscensionSealSheet(
            sealState = sealState,
            onDismiss = { showAscensionSheet = false }
        )
    }

    if (sealState.millennialTrialActive && !sealState.announcementShown && !announcementDismissed && !hasBlockingOverlay) {
        AscensionAnnouncementDialog(
            worldYear = sealState.worldAgeYear,
            onDismiss = { announcementDismissed = true }
        )
    }
}

@Composable
private fun StatFacesGridCard(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val powerLabel = when (lang) {
        AppLanguage.ARABIC -> "القوة"
        AppLanguage.ENGLISH -> "Power"
        AppLanguage.CHINESE -> "力量"
    }
    val healthLabel = when (lang) {
        AppLanguage.ARABIC -> "الصحة"
        AppLanguage.ENGLISH -> "Health"
        AppLanguage.CHINESE -> "健康"
    }
    val smartsLabel = when (lang) {
        AppLanguage.ARABIC -> "الذكاء"
        AppLanguage.ENGLISH -> "Smarts"
        AppLanguage.CHINESE -> "智慧"
    }
    val charismaLabel = when (lang) {
        AppLanguage.ARABIC -> "الجاذبية"
        AppLanguage.ENGLISH -> "Charisma"
        AppLanguage.CHINESE -> "魅力"
    }

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.40f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stat_faces_grid_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMetricTile(
                label = powerLabel,
                value = character.stats.qi,
                maxValue = 150,
                accent = semantic.qi,
                icon = Icons.Default.Bolt,
                arabicNumerals = arabicNumerals,
                modifier = Modifier.weight(1f)
            )
            StatMetricTile(
                label = healthLabel,
                value = character.stats.health,
                maxValue = 100,
                accent = HealthCinnabar,
                icon = Icons.Default.Favorite,
                arabicNumerals = arabicNumerals,
                modifier = Modifier.weight(1f)
            )
            StatMetricTile(
                label = smartsLabel,
                value = character.stats.smarts,
                maxValue = 150,
                accent = semantic.warning,
                icon = Icons.Default.Psychology,
                arabicNumerals = arabicNumerals,
                modifier = Modifier.weight(1f)
            )
            StatMetricTile(
                label = charismaLabel,
                value = character.stats.charisma,
                maxValue = 150,
                accent = semantic.charm,
                icon = Icons.Default.AutoAwesome,
                arabicNumerals = arabicNumerals,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatMetricTile(
    label: String,
    value: Int,
    accent: Color,
    icon: ImageVector,
    arabicNumerals: Boolean,
    modifier: Modifier = Modifier,
    maxValue: Int = 150
) {
    val palette = WuxiaTheme.colors
    val safeMax = maxValue.coerceAtLeast(1)
    val progress = (value.coerceIn(0, safeMax)) / safeMax.toFloat()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = formatNumber(value, arabicNumerals),
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun BottomCenterAgeAndApDock(
    character: Character,
    hasBlockingOverlay: Boolean,
    autoAdvanceRule: AutoAdvanceStopRule?,
    onAgeUp: () -> Unit,
    onSelectAutoAdvance: (AutoAdvanceStopRule) -> Unit,
    onStopAutoAdvance: () -> Unit,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val ap = character.expansion.actionPoints

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, palette.accentGold.copy(alpha = 0.55f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("bottom_center_age_ap_dock")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactApBadge(
                label = when (lang) {
                    AppLanguage.ARABIC -> "تدريب"
                    AppLanguage.ENGLISH -> "Train"
                    AppLanguage.CHINESE -> "修"
                },
                remaining = ap.greenRemaining,
                max = ap.maxGreen,
                tint = palette.positiveText,
                arabicNumerals = arabicNumerals
            )
            CompactApBadge(
                label = when (lang) {
                    AppLanguage.ARABIC -> "قتال"
                    AppLanguage.ENGLISH -> "Duel"
                    AppLanguage.CHINESE -> "战"
                },
                remaining = ap.redRemaining,
                max = ap.maxRed,
                tint = palette.dangerText,
                arabicNumerals = arabicNumerals
            )

            SealPressButton(
                enabled = character.isAlive && !hasBlockingOverlay,
                autoAdvanceRule = autoAdvanceRule,
                onTapAdvance = onAgeUp,
                onSelectAutoAdvance = onSelectAutoAdvance,
                onStopAutoAdvance = onStopAutoAdvance,
                compactFloating = true
            )

            CompactApBadge(
                label = when (lang) {
                    AppLanguage.ARABIC -> "تفاعل"
                    AppLanguage.ENGLISH -> "Social"
                    AppLanguage.CHINESE -> "交"
                },
                remaining = ap.blueRemaining,
                max = ap.maxBlue,
                tint = Color(0xFF4BA3E3),
                arabicNumerals = arabicNumerals
            )
        }
    }
}

@Composable
private fun CompactApBadge(
    label: String,
    remaining: Int,
    max: Int,
    tint: Color,
    arabicNumerals: Boolean
) {
    val palette = WuxiaTheme.colors
    val safeMax = max.coerceAtLeast(1)
    val safeRemaining = remaining.coerceIn(0, safeMax)
    val isExhausted = safeRemaining == 0
    val countText = "${formatNumber(safeRemaining, arabicNumerals)}/${formatNumber(safeMax, arabicNumerals)}"
    val descText = "$label $countText"

    Column(
        modifier = Modifier
            .alpha(if (isExhausted) 0.42f else 1f)
            .semantics(mergeDescendants = true) {
                contentDescription = descText
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isExhausted) palette.textTertiary else tint,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isExhausted) palette.elevated.copy(alpha = 0.35f) else tint.copy(alpha = 0.18f),
            border = BorderStroke(
                width = 0.7.dp,
                color = if (isExhausted) palette.hairline else tint.copy(alpha = 0.75f)
            )
        ) {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isExhausted) palette.textTertiary else tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.timelineFeedItems(
    groupedLog: Map<Int, List<IndexedValue<LifeLogEntry>>>,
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
                title = when (lang) {
                    AppLanguage.ARABIC -> "السنوات الأولى"
                    AppLanguage.ENGLISH -> "Early Chapters"
                    AppLanguage.CHINESE -> "初涉尘世"
                },
                message = stringResource(R.string.life_feed_empty),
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
