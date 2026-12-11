package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.model.ActivityCategory
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.ActivityBeforeAfterGrid
import com.example.ui.components.ActivityFilterMode
import com.example.ui.components.ActivityRequirementChecklist
import com.example.ui.components.ActivityRiskMeter
import com.example.ui.components.CooldownRing
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.WuxiaBottomSheet
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.isActivityRunnable
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private sealed interface InspectedItem {
    data class Activity(val info: ActivityInfo) : InspectedItem
    data class Region(val info: RegionInfo) : InspectedItem
    data class Sect(val info: SectInfo) : InspectedItem
    data class Technique(val info: TechniqueInfo) : InspectedItem
}

private enum class ActivitiesChipSelection {
    ALL_ACTIVITIES,
    TRAVEL,
    SECTS,
    MANUALS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitiesScreen(
    character: Character,
    activities: List<ActivityInfo>,
    regions: List<RegionInfo>,
    sects: List<SectInfo>,
    techniques: List<TechniqueInfo>,
    onExecuteActivity: (ActivityInfo) -> Unit,
    onTravelRegion: (RegionInfo, Int) -> Unit,
    onJoinSect: (SectInfo) -> Unit,
    onLearnTechnique: (TechniqueInfo) -> Unit,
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

    var sectionMode by rememberSaveable { mutableStateOf(ActivitiesChipSelection.ALL_ACTIVITIES) }
    var selectedCategory by rememberSaveable { mutableStateOf<ActivityCategory?>(null) }
    var inspectedItem by remember { mutableStateOf<InspectedItem?>(null) }

    var showSearchAndFilter by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(ActivityFilterMode.ALL) }
    var favoriteIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    // Track practiced activities for the current character + age year
    var trackedYearKey by remember(character.id) { mutableStateOf("${character.id}_${character.currentAge}") }
    var practicedThisYearIds by remember(character.id) { mutableStateOf(setOf<String>()) }
    val currentYearKey = "${character.id}_${character.currentAge}"
    if (trackedYearKey != currentYearKey) {
        trackedYearKey = currentYearKey
        practicedThisYearIds = emptySet()
    }

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري استحضار مسارات الجيانغهو..."
                AppLanguage.ENGLISH -> "Gathering paths of the Jianghu..."
                AppLanguage.CHINESE -> "正在展开江湖百业卷轴..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = stringResource(R.string.activities_title),
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    val filteredActs by remember(
        activities,
        selectedCategory,
        searchQuery,
        filterMode,
        favoriteIds,
        character.currentAge,
        character.stats.wealth,
        character.cultivation.qiCurrent,
        character.activityCooldowns,
        character.prisonYearsLeft,
        character.debt,
        lang
    ) {
        derivedStateOf {
            val baseList = if (selectedCategory != null) {
                activities.filter { it.category == selectedCategory!!.name }
            } else {
                activities
            }
            baseList.filter { act ->
                val matchesSearch = searchQuery.isBlank() ||
                    act.name(lang).contains(searchQuery, ignoreCase = true) ||
                    act.description(lang).contains(searchQuery, ignoreCase = true)
                val runnable = isActivityRunnable(character, act)
                val matchesMode = when (filterMode) {
                    ActivityFilterMode.ALL -> true
                    ActivityFilterMode.AVAILABLE -> runnable
                    ActivityFilterMode.LOCKED -> !runnable
                    ActivityFilterMode.FAVORITES -> act.id in favoriteIds
                }
                matchesSearch && matchesMode
            }
        }
    }

    val clearDesc = when (lang) {
        AppLanguage.ARABIC -> "مسح البحث"
        AppLanguage.ENGLISH -> "Clear search"
        AppLanguage.CHINESE -> "清除搜索"
    }
    val favDesc = when (lang) {
        AppLanguage.ARABIC -> "مفضلة"
        AppLanguage.ENGLISH -> "Favorite"
        AppLanguage.CHINESE -> "收藏"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWideTwoPane = maxWidth >= 840.dp
        val containerMaxWidth = if (isWideTwoPane) 1180.dp else 760.dp

        val listPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(modifier = paneModifier) {
                // Compact 48dp top header with slot counter and Search/Filter toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.activities_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.elevated,
                        shadowElevation = 0.dp,
                        border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${formatNumber(practicedThisYearIds.size.coerceAtMost(3), arabicNumerals)}/${formatNumber(3, arabicNumerals)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            feedback.tapTick()
                            showSearchAndFilter = !showSearchAndFilter
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("activities_filter_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearchAndFilter || searchQuery.isNotEmpty() || filterMode != ActivityFilterMode.ALL) {
                                Icons.Default.FilterList
                            } else {
                                Icons.Default.Search
                            },
                            contentDescription = clearDesc,
                            tint = if (showSearchAndFilter || searchQuery.isNotEmpty() || filterMode != ActivityFilterMode.ALL) {
                                palette.accentGold
                            } else {
                                palette.textSecondary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Single horizontal scroll row of category + travel/sect/manual chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activities_category_row")
                ) {
                    item(key = "cat_all") {
                        val selected = sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES && selectedCategory == null
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "الكل"
                                AppLanguage.ENGLISH -> "All"
                                AppLanguage.CHINESE -> "全部"
                            },
                            selected = selected,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.ALL_ACTIVITIES
                                selectedCategory = null
                            },
                            modifier = Modifier.testTag("activities_chip_all")
                        )
                    }
                    items(ActivityCategory.entries, key = { it.name }) { cat ->
                        val selected = sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES && selectedCategory == cat
                        val label = when (lang) {
                            AppLanguage.ARABIC -> cat.labelAr
                            AppLanguage.ENGLISH -> cat.labelEn
                            AppLanguage.CHINESE -> cat.labelZh
                        }
                        CompactCategoryChip(
                            label = label,
                            selected = selected,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.ALL_ACTIVITIES
                                selectedCategory = if (selected) null else cat
                            },
                            modifier = Modifier.testTag("activities_chip_${cat.name.lowercase()}")
                        )
                    }
                    item(key = "cat_travel") {
                        CompactCategoryChip(
                            label = stringResource(R.string.travel_title),
                            selected = sectionMode == ActivitiesChipSelection.TRAVEL,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.TRAVEL
                            },
                            modifier = Modifier.testTag("activities_subtab_1")
                        )
                    }
                    item(key = "cat_sects") {
                        CompactCategoryChip(
                            label = stringResource(R.string.sects_title),
                            selected = sectionMode == ActivitiesChipSelection.SECTS,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.SECTS
                            },
                            modifier = Modifier.testTag("activities_subtab_2")
                        )
                    }
                    item(key = "cat_manuals") {
                        CompactCategoryChip(
                            label = stringResource(R.string.profile_techniques),
                            selected = sectionMode == ActivitiesChipSelection.MANUALS,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.MANUALS
                            },
                            modifier = Modifier.testTag("activities_subtab_3")
                        )
                    }
                }

                // Collapsible Search & Availability Filter bar (hidden by default)
                AnimatedVisibility(
                    visible = sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES &&
                        (showSearchAndFilter || searchQuery.isNotEmpty() || filterMode != ActivityFilterMode.ALL),
                    enter = expandVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeIn(WuxiaMotion.fastSpec(reducedMotion)),
                    exit = shrinkVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeOut(WuxiaMotion.fastSpec(reducedMotion))
                ) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentGold) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            feedback.tapTick()
                                            searchQuery = ""
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = clearDesc, tint = palette.textTertiary)
                                    }
                                }
                            },
                            placeholder = {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "ابحث عن نشاط..."
                                        AppLanguage.ENGLISH -> "Search activities..."
                                        AppLanguage.CHINESE -> "搜索活动..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentGold,
                                unfocusedBorderColor = palette.hairline,
                                focusedContainerColor = palette.surface,
                                unfocusedContainerColor = palette.surface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activities_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val modes = listOf(
                                ActivityFilterMode.ALL to when (lang) { AppLanguage.ARABIC -> "الكل"; AppLanguage.ENGLISH -> "All"; AppLanguage.CHINESE -> "全部" },
                                ActivityFilterMode.AVAILABLE to when (lang) { AppLanguage.ARABIC -> "متاح"; AppLanguage.ENGLISH -> "Available"; AppLanguage.CHINESE -> "可行" },
                                ActivityFilterMode.LOCKED to when (lang) { AppLanguage.ARABIC -> "مقفل"; AppLanguage.ENGLISH -> "Locked"; AppLanguage.CHINESE -> "未解锁" },
                                ActivityFilterMode.FAVORITES to when (lang) { AppLanguage.ARABIC -> "المفضلة"; AppLanguage.ENGLISH -> "Favorites"; AppLanguage.CHINESE -> "收藏" }
                            )
                            items(modes, key = { it.first.name }) { (mode, label) ->
                                CompactCategoryChip(
                                    label = label,
                                    selected = filterMode == mode,
                                    onClick = {
                                        feedback.tapTick()
                                        filterMode = mode
                                    },
                                    modifier = Modifier.testTag("activity_filter_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact One-Line Rows Content Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("activities_content_list")
                ) {
                    when (sectionMode) {
                        ActivitiesChipSelection.ALL_ACTIVITIES -> {
                            if (filteredActs.isEmpty()) {
                                EmptyState(
                                    title = stringResource(R.string.activities_title),
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "لا توجد أنشطة تطابق بحثك."
                                        AppLanguage.ENGLISH -> "No paths match your current filter."
                                        AppLanguage.CHINESE -> "暂无符合条件的活动。"
                                    },
                                    sealChar = "途"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredActs, key = { it.id }) { act ->
                                        val runnable = isActivityRunnable(character, act)
                                        val (costIcon, costText) = compactActivityCost(act, arabicNumerals, lang)
                                        val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Activity)?.info?.id == act.id
                                        CompactOneLineActionRow(
                                            title = act.name(lang),
                                            costIcon = costIcon,
                                            costLabel = costText,
                                            costTint = if (runnable) palette.accentGold else palette.dangerText,
                                            enabled = runnable,
                                            selected = isSelected,
                                            onClick = {
                                                feedback.tapTick()
                                                inspectedItem = InspectedItem.Activity(act)
                                            },
                                            modifier = Modifier.testTag("activity_item_${act.id}")
                                        )
                                    }
                                }
                            }
                        }

                        ActivitiesChipSelection.TRAVEL -> {
                            if (regions.isEmpty()) {
                                EmptyState(
                                    title = stringResource(R.string.travel_title),
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "لا توجد أقاليم متاحة للسفر حالياً."
                                        AppLanguage.ENGLISH -> "No regions are currently charted for travel."
                                        AppLanguage.CHINESE -> "当前暂无可前往的江湖疆域。"
                                    },
                                    sealChar = "行"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(regions, key = { it.id }) { reg ->
                                        val isCurrent = character.location.region.name == reg.id
                                        val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Region)?.info?.id == reg.id
                                        CompactOneLineActionRow(
                                            title = reg.name(lang),
                                            costIcon = Icons.Default.Explore,
                                            costLabel = formatNumber(reg.travelCost, arabicNumerals),
                                            costTint = if (isCurrent) palette.positiveText else palette.accentGold,
                                            enabled = true,
                                            selected = isSelected || isCurrent,
                                            onClick = {
                                                feedback.tapTick()
                                                inspectedItem = InspectedItem.Region(reg)
                                            },
                                            modifier = Modifier.testTag("region_item_${reg.id}")
                                        )
                                    }
                                }
                            }
                        }

                        ActivitiesChipSelection.SECTS -> {
                            if (sects.isEmpty()) {
                                EmptyState(
                                    title = stringResource(R.string.sects_title),
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "لا توجد طوائف مفتوحة للانتساب حالياً."
                                        AppLanguage.ENGLISH -> "No martial sects are currently recruiting."
                                        AppLanguage.CHINESE -> "当前暂无招收弟子的门派。"
                                    },
                                    sealChar = "派"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(sects, key = { it.id }) { sect ->
                                        val isMember = character.sectId == sect.id
                                        val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Sect)?.info?.id == sect.id
                                        CompactOneLineActionRow(
                                            title = sect.name(lang),
                                            costIcon = Icons.Default.AccountBalance,
                                            costLabel = "+${formatNumber(sect.stipend, arabicNumerals)}",
                                            costTint = if (isMember) palette.positiveText else palette.accentGold,
                                            enabled = true,
                                            selected = isSelected || isMember,
                                            onClick = {
                                                feedback.tapTick()
                                                inspectedItem = InspectedItem.Sect(sect)
                                            },
                                            modifier = Modifier.testTag("sect_item_${sect.id}")
                                        )
                                    }
                                }
                            }
                        }

                        ActivitiesChipSelection.MANUALS -> {
                            if (techniques.isEmpty()) {
                                EmptyState(
                                    title = stringResource(R.string.profile_techniques),
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "لا توجد تقنيات قتالية في المكتبة حالياً."
                                        AppLanguage.ENGLISH -> "No martial manuals are currently cataloged."
                                        AppLanguage.CHINESE -> "藏经阁暂无收录武学典籍。"
                                    },
                                    sealChar = "武"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(techniques, key = { it.id }) { tech ->
                                        val learned = character.techniques.any { it.techniqueId == tech.id }
                                        val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Technique)?.info?.id == tech.id
                                        CompactOneLineActionRow(
                                            title = tech.name(lang),
                                            costIcon = Icons.AutoMirrored.Filled.MenuBook,
                                            costLabel = if (learned) "✓" else formatNumber(100, arabicNumerals),
                                            costTint = if (learned) palette.positiveText else palette.accentGold,
                                            enabled = true,
                                            selected = isSelected || learned,
                                            onClick = {
                                                feedback.tapTick()
                                                inspectedItem = InspectedItem.Technique(tech)
                                            },
                                            modifier = Modifier.testTag("manual_item_${tech.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = containerMaxWidth)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            if (isWideTwoPane) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    listPane(Modifier.weight(0.50f).fillMaxHeight())
                    Box(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                            .testTag("activities_detail_pane")
                    ) {
                        val current = inspectedItem
                        if (current == null) {
                            WuxiaSurfaceCard(
                                elevated = false,
                                borderColor = palette.hairline,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                EmptyState(
                                    title = when (lang) {
                                        AppLanguage.ARABIC -> "معاينة التفاصيل"
                                        AppLanguage.ENGLISH -> "Detail Inspector"
                                        AppLanguage.CHINESE -> "详情预览"
                                    },
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "اختر أي عنصر من القائمة لعرض تفاصيله وتنفيذه."
                                        AppLanguage.ENGLISH -> "Select any item on the left to inspect requirements and take action."
                                        AppLanguage.CHINESE -> "从左侧选择任意项目以查看详情并执行。"
                                    },
                                    sealChar = "察",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            WuxiaSurfaceCard(
                                elevated = true,
                                borderColor = palette.accentGold.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    InspectedItemDetails(
                                        item = current,
                                        character = character,
                                        favoriteIds = favoriteIds,
                                        favDesc = favDesc,
                                        onToggleFavorite = { actId ->
                                            feedback.tapTick()
                                            favoriteIds = if (actId in favoriteIds) favoriteIds - actId else favoriteIds + actId
                                        },
                                        onExecuteActivity = { act ->
                                            practicedThisYearIds = practicedThisYearIds + act.id
                                            onExecuteActivity(act)
                                        },
                                        onTravelRegion = onTravelRegion,
                                        onJoinSect = onJoinSect,
                                        onLearnTechnique = onLearnTechnique
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                listPane(Modifier.fillMaxSize())
            }
        }

        // Phone / Compact BottomSheet Inspector (details only in bottom sheet on tap)
        if (!isWideTwoPane) {
            inspectedItem?.let { item ->
                WuxiaBottomSheet(
                    onDismissRequest = { inspectedItem = null },
                    modifier = Modifier.testTag("activity_detail_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InspectedItemDetails(
                            item = item,
                            character = character,
                            favoriteIds = favoriteIds,
                            favDesc = favDesc,
                            onToggleFavorite = { actId ->
                                feedback.tapTick()
                                favoriteIds = if (actId in favoriteIds) favoriteIds - actId else favoriteIds + actId
                            },
                            onExecuteActivity = { act ->
                                practicedThisYearIds = practicedThisYearIds + act.id
                                onExecuteActivity(act)
                                inspectedItem = null
                            },
                            onTravelRegion = { reg, cIdx ->
                                onTravelRegion(reg, cIdx)
                                inspectedItem = null
                            },
                            onJoinSect = { sect ->
                                onJoinSect(sect)
                                inspectedItem = null
                            },
                            onLearnTechnique = { tech ->
                                onLearnTechnique(tech)
                                inspectedItem = null
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false
            )
        },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CinnabarPrimary,
            selectedLabelColor = RicePaper,
            containerColor = palette.elevated,
            labelColor = palette.textSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.hairline,
            selectedBorderColor = palette.accentGold.copy(alpha = 0.55f),
            borderWidth = 0.5.dp,
            selectedBorderWidth = 0.8.dp
        )
    )
}

@Composable
private fun CompactOneLineActionRow(
    title: String,
    costIcon: ImageVector,
    costLabel: String,
    costTint: Color,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    WuxiaSurfaceCard(
        elevated = selected,
        borderColor = when {
            selected -> palette.accentGold
            enabled -> palette.hairline
            else -> palette.dangerText.copy(alpha = 0.35f)
        },
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) palette.textPrimary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = costIcon,
                    contentDescription = null,
                    tint = costTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = costLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = costTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun compactActivityCost(
    act: ActivityInfo,
    arabicNumerals: Boolean,
    lang: AppLanguage
): Pair<ImageVector, String> {
    return when {
        act.wealthCost > 0L -> Icons.Default.MonetizationOn to formatNumber(act.wealthCost, arabicNumerals)
        act.qiCost > 0 -> Icons.Default.Bolt to formatNumber(act.qiCost, arabicNumerals)
        else -> {
            val yrUnit = when (lang) {
                AppLanguage.ARABIC -> "س"
                AppLanguage.ENGLISH -> "y"
                AppLanguage.CHINESE -> "年"
            }
            Icons.Default.Schedule to "${formatNumber(act.yearsCost, arabicNumerals)}$yrUnit"
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectedItemDetails(
    item: InspectedItem,
    character: Character,
    favoriteIds: Set<String>,
    favDesc: String,
    onToggleFavorite: (String) -> Unit,
    onExecuteActivity: (ActivityInfo) -> Unit,
    onTravelRegion: (RegionInfo, Int) -> Unit,
    onJoinSect: (SectInfo) -> Unit,
    onLearnTechnique: (TechniqueInfo) -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current

    when (item) {
        is InspectedItem.Activity -> {
            ActivityInspectorContent(
                character = character,
                act = item.info,
                isFavorite = item.info.id in favoriteIds,
                favDesc = favDesc,
                onToggleFavorite = { onToggleFavorite(item.info.id) },
                onExecute = { onExecuteActivity(item.info) }
            )
        }

        is InspectedItem.Region -> {
            val reg = item.info
            Text(
                text = reg.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "الخطورة ${formatNumber(reg.dangerLevel, arabicNumerals)}/10"
                    AppLanguage.ENGLISH -> "Danger ${formatNumber(reg.dangerLevel, arabicNumerals)}/10"
                    AppLanguage.CHINESE -> "危险度 ${formatNumber(reg.dangerLevel, arabicNumerals)}/10"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.dangerText
            )
            Text(reg.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            CloudDivider()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reg.locations.forEachIndexed { cIdx, loc ->
                    WuxiaButton(
                        onClick = { onTravelRegion(reg, cIdx) },
                        text = "${loc.name(lang)} (${formatNumber(reg.travelCost, arabicNumerals)})",
                        variant = WuxiaButtonVariant.Secondary,
                        enabled = character.stats.wealth >= reg.travelCost
                    )
                }
            }
        }

        is InspectedItem.Sect -> {
            val sect = item.info
            val isMember = character.sectId == sect.id
            Text(
                text = sect.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "الراتب: ${formatNumber(sect.stipend, arabicNumerals)}/سنة"
                    AppLanguage.ENGLISH -> "Stipend: ${formatNumber(sect.stipend, arabicNumerals)}/yr"
                    AppLanguage.CHINESE -> "俸禄：${formatNumber(sect.stipend, arabicNumerals)}/年"
                },
                style = MaterialTheme.typography.labelLarge,
                color = palette.positiveText
            )
            Text(sect.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            val reqText = when (lang) {
                AppLanguage.ARABIC -> "أدنى عمر ${formatNumber(sect.minAge, arabicNumerals)} · أدنى سمعة ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · للنساء فقط" else ""}"
                AppLanguage.ENGLISH -> "Min Age ${formatNumber(sect.minAge, arabicNumerals)} · Min Rep ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · Female Only" else ""}"
                AppLanguage.CHINESE -> "最低年龄 ${formatNumber(sect.minAge, arabicNumerals)} · 最低声望 ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · 仅限女性" else ""}"
            }
            Text(reqText, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
            CloudDivider()
            if (isMember) {
                Text(
                    text = stringResource(R.string.sects_joined, sect.rankLabel(character.sectRankIndex, lang)),
                    color = palette.accentGold,
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                WuxiaButton(
                    onClick = { onJoinSect(sect) },
                    text = stringResource(R.string.sects_join),
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        is InspectedItem.Technique -> {
            val tech = item.info
            val learned = character.techniques.find { it.techniqueId == tech.id }
            Text(
                text = tech.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "القوة ${formatNumber(tech.power, arabicNumerals)} · التشي ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.ENGLISH -> "Power ${formatNumber(tech.power, arabicNumerals)} · Qi ${formatNumber(tech.qiCost, arabicNumerals)}"
                    AppLanguage.CHINESE -> "威力 ${formatNumber(tech.power, arabicNumerals)} · 真气 ${formatNumber(tech.qiCost, arabicNumerals)}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Text(tech.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            CloudDivider()
            if (learned != null) {
                Text(
                    text = "${learned.masteryTier(lang)} (${formatNumber(learned.proficiency, arabicNumerals)}%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.positiveText
                )
            } else {
                WuxiaButton(
                    onClick = { onLearnTechnique(tech) },
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تعلّم (${formatNumber(100, arabicNumerals)} فضة · تشي ${formatNumber(tech.minQi, arabicNumerals)}+)"
                        AppLanguage.ENGLISH -> "Learn (${formatNumber(100, arabicNumerals)} Silver · Qi ${formatNumber(tech.minQi, arabicNumerals)}+)"
                        AppLanguage.CHINESE -> "修习（${formatNumber(100, arabicNumerals)} 银两 · 真气 ${formatNumber(tech.minQi, arabicNumerals)}+）"
                    },
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ActivityInspectorContent(
    character: Character,
    act: ActivityInfo,
    isFavorite: Boolean,
    favDesc: String,
    onToggleFavorite: () -> Unit,
    onExecute: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val cd = character.activityCooldowns[act.id] ?: 0
    val canRun = isActivityRunnable(character, act)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CooldownRing(cooldownRemaining = cd, maxCooldown = act.cooldown, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = act.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            val costLine = when (lang) {
                AppLanguage.ARABIC -> "${stringResource(R.string.activities_cost)}: ${formatNumber(act.yearsCost, arabicNumerals)} سنة · ${formatNumber(act.wealthCost, arabicNumerals)} فضة · ${formatNumber(act.qiCost, arabicNumerals)} تشي"
                AppLanguage.ENGLISH -> "${stringResource(R.string.activities_cost)}: ${formatNumber(act.yearsCost, arabicNumerals)} yr · ${formatNumber(act.wealthCost, arabicNumerals)} Silver · ${formatNumber(act.qiCost, arabicNumerals)} Qi"
                AppLanguage.CHINESE -> "${stringResource(R.string.activities_cost)}：${formatNumber(act.yearsCost, arabicNumerals)} 年 · ${formatNumber(act.wealthCost, arabicNumerals)} 银两 · ${formatNumber(act.qiCost, arabicNumerals)} 真气"
            }
            Text(
                text = costLine,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = favDesc,
                tint = if (isFavorite) palette.accentGold else palette.textTertiary
            )
        }
    }

    Text(act.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)

    CloudDivider()

    ActivityRiskMeter(act = act)

    Text(
        text = when (lang) {
            AppLanguage.ARABIC -> "معاينة قبل ← بعد"
            AppLanguage.ENGLISH -> "Before → After Preview"
            AppLanguage.CHINESE -> "预期变化预览"
        },
        style = MaterialTheme.typography.labelLarge,
        color = palette.accentGold
    )
    ActivityBeforeAfterGrid(character = character, act = act)

    Text(
        text = stringResource(R.string.activities_requirements),
        style = MaterialTheme.typography.labelLarge,
        color = palette.accentGold
    )
    ActivityRequirementChecklist(character = character, act = act)

    Spacer(modifier = Modifier.height(4.dp))
    WuxiaButton(
        onClick = onExecute,
        text = stringResource(R.string.activities_execute),
        variant = WuxiaButtonVariant.Primary,
        enabled = canRun,
        showDisabledSeal = !canRun,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("execute_activity_button")
    )
}
