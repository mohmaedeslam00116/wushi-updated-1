package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.ActionPointType
import com.example.data.model.ActivityCategory
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.AuctionCategory
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.CultivationZoneId
import com.example.data.model.EquipmentCatalog
import com.example.data.model.EquipmentQuality
import com.example.data.model.EquipmentSlot
import com.example.data.model.PillQuality
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueCategory
import com.example.data.model.TechniqueInfo
import com.example.data.model.TournamentType
import com.example.domain.engine.AlchemyEngine
import com.example.domain.engine.BirthDestinyEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.WorldSimulationEngine
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.ActivityBeforeAfterGrid
import com.example.ui.components.ActivityFilterMode
import com.example.ui.components.ActivityRequirementChecklist
import com.example.ui.components.ActivityRiskMeter
import com.example.ui.components.AlchemyCauldronVectorIcon
import com.example.ui.components.AuctionHammerVectorIcon
import com.example.ui.components.BlackMarketVectorIcon
import com.example.ui.components.CooldownRing
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.ForgeAnvilVectorIcon
import com.example.ui.components.LoadingState
import com.example.ui.components.MarketSection
import com.example.ui.components.SpecialResourcesAndCraftingCard
import com.example.ui.components.TournamentVectorIcon
import com.example.ui.components.WantedSection
import com.example.ui.components.WuxiaBottomSheet
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.activityCategoryIcon
import com.example.ui.components.activityCategoryTint
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.elementColor
import com.example.ui.components.isActivityRunnable
import com.example.ui.components.talentRarityStyle
import com.example.ui.theme.InkBase
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import java.util.Locale

internal sealed interface InspectedItem {
    data class Activity(val info: ActivityInfo) : InspectedItem
    data class Region(val info: RegionInfo) : InspectedItem
    data class Sect(val info: SectInfo) : InspectedItem
    data class Technique(val info: TechniqueInfo) : InspectedItem
}

internal enum class ActivitiesChipSelection {
    ALL_ACTIVITIES,
    REGIONS_EXPLORATION,
    ALCHEMY,
    AUCTION_FORGE,
    TOURNAMENTS,
    MANUALS,
    INJURIES_WORLD
}

internal enum class ActivitiesQuickModal {
    CRIME,
    SECTS,
    OPPORTUNITIES_REALMS
}

internal fun requiredApForActivity(act: ActivityInfo): ActionPointType = when (act.category.uppercase()) {
    "COMBAT", "ADVENTURE", "CRIME" -> ActionPointType.RED
    "SOCIAL" -> ActionPointType.BLUE
    else -> ActionPointType.GREEN
}

internal fun hasApForActivity(character: Character, act: ActivityInfo): Boolean {
    val ap = character.expansion.actionPoints
    return when (requiredApForActivity(act)) {
        ActionPointType.GREEN -> ap.greenRemaining > 0
        ActionPointType.RED -> ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
        ActionPointType.BLUE -> ap.blueRemaining > 0
    }
}

internal fun isActivityAvailableWithAp(character: Character, act: ActivityInfo): Boolean =
    isActivityRunnable(character, act) && hasApForActivity(character, act)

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
    onClaimOpportunity: (String) -> Unit = {},
    onEnterSecretRealm: (String) -> Unit = {},
    onTreatInjury: (String) -> Unit = {},
    onExploreZone: (CultivationZoneId) -> Unit = {},
    onEnterTournament: (TournamentType, String?) -> Unit = { _, _ -> },
    onBuyBlackMarketOffer: (String) -> Unit = {},
    onAcceptUnderworldContract: (String) -> Unit = {},
    onBribeWatchBounty: () -> Unit = {},
    onTradeCommodity: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    onBrewPill: (String) -> Unit = {},
    onConsumePill: (String) -> Unit = {},
    onPlaceAuctionBid: (String, Long) -> Unit = { _, _ -> },
    onTemperEquipment: (Boolean, Boolean) -> Unit = { _, _ -> },
    onBindWeaponToRoot: () -> Unit = {},
    onBuyEquipment: (String) -> Unit = {},
    onCraftSpecialRoot: (String) -> Unit = {},
    bannerMessage: String? = null,
    onDismissBanner: () -> Unit = {},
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
    var selectedTechCategory by rememberSaveable { mutableStateOf<TechniqueCategory?>(null) }
    var selectedTechRarity by rememberSaveable { mutableStateOf<TalentRarity?>(null) }
    var selectedTechSecretOnly by rememberSaveable { mutableStateOf(false) }
    var inspectedItem by remember { mutableStateOf<InspectedItem?>(null) }
    var quickModal by rememberSaveable { mutableStateOf<ActivitiesQuickModal?>(null) }
    val gameEngine = remember { GameEngine() }
    val worldSimulationEngine = remember { WorldSimulationEngine() }
    val alchemyEngine = remember { AlchemyEngine() }
    val birthDestinyEngine = remember { BirthDestinyEngine() }

    var showSearchAndFilter by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(ActivityFilterMode.ALL) }
    var favoriteIds by rememberSaveable { mutableStateOf(setOf<String>()) }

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
        character.expansion.actionPoints,
        lang
    ) {
        derivedStateOf {
            val baseList = if (selectedCategory != null) {
                activities.filter { it.category == selectedCategory!!.name }
            } else {
                // Keep Crime inside the dedicated Crime modal/category rather than cluttering daily activities unless filtered
                activities.filter { it.category !in setOf(ActivityCategory.CRIME.name, ActivityCategory.CAREER.name, ActivityCategory.SPIRITUALITY.name, ActivityCategory.CULTIVATION.name, ActivityCategory.TRAVEL.name) }
            }
            baseList.filter { act ->
                val matchesSearch = searchQuery.isBlank() ||
                    act.name(lang).contains(searchQuery, ignoreCase = true) ||
                    act.description(lang).contains(searchQuery, ignoreCase = true)
                val runnable = isActivityAvailableWithAp(character, act)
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
            Column(modifier = paneModifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Compact top header with slot counter and Search/Filter toggle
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

                if (!bannerMessage.isNullOrBlank()) {
                    WuxiaSurfaceCard(
                        elevated = true,
                        borderColor = palette.accentGold.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activities_banner_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentGold,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dismiss_banner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = clearDesc,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // First 3 Simple Quick Buttons: Crime, Sects, Opportunities & Secret Realms
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activities_top_three_buttons"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SimpleTopActivityButton(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الجريمة"
                            AppLanguage.ENGLISH -> "Crime"
                            AppLanguage.CHINESE -> "黑道"
                        },
                        icon = Icons.Default.Gavel,
                        tint = palette.dangerText,
                        onClick = {
                            feedback.tapTick()
                            quickModal = ActivitiesQuickModal.CRIME
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activities_quick_crime")
                    )
                    SimpleTopActivityButton(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الطوائف"
                            AppLanguage.ENGLISH -> "Sects"
                            AppLanguage.CHINESE -> "宗门"
                        },
                        icon = Icons.Default.AccountBalance,
                        tint = palette.accentGold,
                        onClick = {
                            feedback.tapTick()
                            quickModal = ActivitiesQuickModal.SECTS
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activities_quick_sects")
                    )
                    SimpleTopActivityButton(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الفرص والعوالم"
                            AppLanguage.ENGLISH -> "Opportunities"
                            AppLanguage.CHINESE -> "机缘秘境"
                        },
                        icon = Icons.Default.Explore,
                        tint = palette.positiveText,
                        onClick = {
                            feedback.tapTick()
                            quickModal = ActivitiesQuickModal.OPPORTUNITIES_REALMS
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activities_quick_opportunities")
                    )
                }

                // Primary Section Switcher (8 clear destinations ordered by gameplay priority)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activities_category_row")
                ) {
                    item(key = "cat_all") {
                        val selected = sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "الأنشطة اليومية"
                                AppLanguage.ENGLISH -> "Daily"
                                AppLanguage.CHINESE -> "日常活动"
                            },
                            selected = selected,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.ALL_ACTIVITIES
                            },
                            modifier = Modifier.testTag("activities_chip_all")
                        )
                    }
                    item(key = "cat_regions_exploration") {
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "المناطق والاستكشاف"
                                AppLanguage.ENGLISH -> "Regions & Explore"
                                AppLanguage.CHINESE -> "疆域探索"
                            },
                            selected = sectionMode == ActivitiesChipSelection.REGIONS_EXPLORATION,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.REGIONS_EXPLORATION
                            },
                            modifier = Modifier.testTag("activities_subtab_exploration")
                        )
                    }
                    item(key = "cat_alchemy") {
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "الخيمياء والحبوب"
                                AppLanguage.ENGLISH -> "Alchemy"
                                AppLanguage.CHINESE -> "炼丹"
                            },
                            selected = sectionMode == ActivitiesChipSelection.ALCHEMY,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.ALCHEMY
                            },
                            modifier = Modifier.testTag("activities_subtab_alchemy")
                        )
                    }
                    item(key = "cat_auction_forge") {
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "الصناعة والمزاد"
                                AppLanguage.ENGLISH -> "Crafting & Auction"
                                AppLanguage.CHINESE -> "工坊拍卖"
                            },
                            selected = sectionMode == ActivitiesChipSelection.AUCTION_FORGE,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.AUCTION_FORGE
                            },
                            modifier = Modifier.testTag("activities_subtab_auction_forge")
                        )
                    }
                    item(key = "cat_tournaments") {
                        CompactCategoryChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "البطولات"
                                AppLanguage.ENGLISH -> "Tournaments"
                                AppLanguage.CHINESE -> "武林大会"
                            },
                            selected = sectionMode == ActivitiesChipSelection.TOURNAMENTS,
                            onClick = {
                                feedback.tapTick()
                                sectionMode = ActivitiesChipSelection.TOURNAMENTS
                            },
                            modifier = Modifier.testTag("activities_subtab_tournaments")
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

                // Secondary Daily Activity Category Strip (only visible in Daily Activities)
                if (sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES) {
                    val orderedDailyCats = ActivityCategory.visibleDailyCategories
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activities_daily_subfilter_row")
                    ) {
                        item(key = "daily_sub_all") {
                            CompactCategoryChip(
                                label = when (lang) {
                                    AppLanguage.ARABIC -> "الكل"
                                    AppLanguage.ENGLISH -> "All"
                                    AppLanguage.CHINESE -> "全部"
                                },
                                selected = selectedCategory == null,
                                onClick = {
                                    feedback.tapTick()
                                    selectedCategory = null
                                }
                            )
                        }
                        items(orderedDailyCats, key = { it.name }) { cat ->
                            val selected = selectedCategory == cat
                            val label = if (cat == ActivityCategory.TRAVEL) {
                                when (lang) {
                                    AppLanguage.ARABIC -> "مغامرة برية"
                                    AppLanguage.ENGLISH -> "Wilds"
                                    AppLanguage.CHINESE -> "荒野探险"
                                }
                            } else {
                                when (lang) {
                                    AppLanguage.ARABIC -> cat.labelAr
                                    AppLanguage.ENGLISH -> cat.labelEn
                                    AppLanguage.CHINESE -> cat.labelZh
                                }
                            }
                            CompactCategoryChip(
                                label = label,
                                selected = selected,
                                onClick = {
                                    feedback.tapTick()
                                    selectedCategory = if (selected) null else cat
                                },
                                modifier = Modifier.testTag("activities_chip_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                // Collapsible Search & Availability Filter bar
                AnimatedVisibility(
                    visible = sectionMode == ActivitiesChipSelection.ALL_ACTIVITIES &&
                        (showSearchAndFilter || searchQuery.isNotEmpty() || filterMode != ActivityFilterMode.ALL),
                    enter = expandVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeIn(WuxiaMotion.fastSpec(reducedMotion)),
                    exit = shrinkVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeOut(WuxiaMotion.fastSpec(reducedMotion))
                ) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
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

                // Content Area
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
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredActs, key = { it.id }) { act ->
                                        val runnable = isActivityAvailableWithAp(character, act)
                                        val (costIcon, costText) = compactActivityCost(act, arabicNumerals, lang)
                                        val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Activity)?.info?.id == act.id
                                        val cat = runCatching { ActivityCategory.valueOf(act.category) }.getOrNull()
                                        val apType = requiredApForActivity(act)
                                        val (apLabel, apTint) = when (apType) {
                                            ActionPointType.GREEN -> (when (lang) {
                                                AppLanguage.ARABIC -> "١ نقطة عمل"
                                                AppLanguage.ENGLISH -> "1 Green"
                                                AppLanguage.CHINESE -> "1绿"
                                            }) to palette.positiveText
                                            ActionPointType.RED -> (when (lang) {
                                                AppLanguage.ARABIC -> "١ أحمر"
                                                AppLanguage.ENGLISH -> "1 Red"
                                                AppLanguage.CHINESE -> "1红"
                                            }) to palette.dangerText
                                            ActionPointType.BLUE -> (when (lang) {
                                                AppLanguage.ARABIC -> "١ أزرق"
                                                AppLanguage.ENGLISH -> "1 Blue"
                                                AppLanguage.CHINESE -> "1蓝"
                                            }) to Color(0xFF4BA3E3)
                                        }
                                        WuxiaRichActivityCard(
                                            title = act.name(lang),
                                            subtitle = act.description(lang),
                                            leadingIcon = cat?.let { activityCategoryIcon(it) } ?: Icons.Default.Explore,
                                            leadingTint = cat?.let { activityCategoryTint(it) } ?: palette.accentGold,
                                            costIcon = costIcon,
                                            costLabel = costText,
                                            costTint = if (runnable) palette.accentGold else palette.dangerText,
                                            apBadgeLabel = apLabel,
                                            apBadgeTint = apTint,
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

                        ActivitiesChipSelection.ALCHEMY -> {
                            AlchemyWorkshopSection(
                                character = character,
                                alchemyEngine = alchemyEngine,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onBrewPill = onBrewPill,
                                onConsumePill = onConsumePill
                            )
                        }

                        ActivitiesChipSelection.AUCTION_FORGE -> {
                            AuctionAndForgeSection(
                                character = character,
                                worldSimulationEngine = worldSimulationEngine,
                                birthDestinyEngine = birthDestinyEngine,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onPlaceAuctionBid = onPlaceAuctionBid,
                                onTemperEquipment = onTemperEquipment,
                                onBindWeaponToRoot = onBindWeaponToRoot,
                                onBuyEquipment = onBuyEquipment,
                                onCraftSpecialRoot = onCraftSpecialRoot
                            )
                        }

                        ActivitiesChipSelection.TOURNAMENTS -> {
                            GrandTournamentsList(
                                character = character,
                                worldSimulationEngine = worldSimulationEngine,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onEnterTournament = onEnterTournament
                            )
                        }

                        ActivitiesChipSelection.REGIONS_EXPLORATION -> {
                            RegionsAndExplorationSection(
                                character = character,
                                regions = regions,
                                isWideTwoPane = isWideTwoPane,
                                inspectedItem = inspectedItem,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onExploreZone = onExploreZone,
                                onTravelRegion = onTravelRegion,
                                onInspectRegion = { reg ->
                                    feedback.tapTick()
                                    inspectedItem = InspectedItem.Region(reg)
                                }
                            )
                        }

                        ActivitiesChipSelection.MANUALS -> {
                            val filteredTechs = remember(
                                techniques,
                                selectedTechCategory,
                                selectedTechRarity,
                                selectedTechSecretOnly
                            ) {
                                techniques.filter { tech ->
                                    val catOk = selectedTechCategory == null || tech.category == selectedTechCategory!!.name
                                    val rarOk = selectedTechRarity == null || tech.rarity == selectedTechRarity
                                    val secOk = !selectedTechSecretOnly || tech.isSecret
                                    catOk && rarOk && secOk
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "tech_cat_all") {
                                        CompactCategoryChip(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "الكل"
                                                AppLanguage.ENGLISH -> "All"
                                                AppLanguage.CHINESE -> "全部"
                                            },
                                            selected = selectedTechCategory == null,
                                            onClick = {
                                                feedback.tapTick()
                                                selectedTechCategory = null
                                            }
                                        )
                                    }
                                    items(TechniqueCategory.entries, key = { it.name }) { tCat ->
                                        val label = when (lang) {
                                            AppLanguage.ARABIC -> tCat.labelAr
                                            AppLanguage.ENGLISH -> tCat.labelEn
                                            AppLanguage.CHINESE -> tCat.labelZh
                                        }
                                        CompactCategoryChip(
                                            label = label,
                                            selected = selectedTechCategory == tCat,
                                            onClick = {
                                                feedback.tapTick()
                                                selectedTechCategory = if (selectedTechCategory == tCat) null else tCat
                                            }
                                        )
                                    }
                                    item(key = "tech_secret_only") {
                                        CompactCategoryChip(
                                            label = if (lang == AppLanguage.ARABIC) "سرية فقط" else "Secret Only",
                                            selected = selectedTechSecretOnly,
                                            onClick = {
                                                feedback.tapTick()
                                                selectedTechSecretOnly = !selectedTechSecretOnly
                                            }
                                        )
                                    }
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "tech_rar_all") {
                                        CompactCategoryChip(
                                            label = if (lang == AppLanguage.ARABIC) "كل الندرات (٧)" else "All Rarities (7)",
                                            selected = selectedTechRarity == null,
                                            onClick = {
                                                feedback.tapTick()
                                                selectedTechRarity = null
                                            }
                                        )
                                    }
                                    items(TalentRarity.entries, key = { it.name }) { rarity ->
                                        CompactCategoryChip(
                                            label = rarity.label(lang),
                                            selected = selectedTechRarity == rarity,
                                            onClick = {
                                                feedback.tapTick()
                                                selectedTechRarity = if (selectedTechRarity == rarity) null else rarity
                                            }
                                        )
                                    }
                                }

                                if (filteredTechs.isEmpty()) {
                                    EmptyState(
                                        title = stringResource(R.string.profile_techniques),
                                        message = when (lang) {
                                            AppLanguage.ARABIC -> "لا توجد تقنيات في هذا التصنيف حالياً."
                                            AppLanguage.ENGLISH -> "No combat techniques match this filter."
                                            AppLanguage.CHINESE -> "此类暂无收录武学。"
                                        },
                                        sealChar = "武"
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 16.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        items(filteredTechs, key = { it.id }) { tech ->
                                            val blocker = gameEngine.techniqueLearnBlocker(character, tech)
                                            val learned = blocker == "ALREADY_LEARNED"
                                            val canLearnNow = blocker == null
                                            val cost = gameEngine.techniqueSilverCost(tech, character)
                                            val isSectTech = tech.style.startsWith("sect_")
                                            val rStyle = talentRarityStyle(tech.rarity)
                                            val tCatLabel = runCatching { TechniqueCategory.valueOf(tech.category) }
                                                .getOrNull()
                                                ?.let {
                                                    when (lang) {
                                                        AppLanguage.ARABIC -> it.labelAr
                                                        AppLanguage.ENGLISH -> it.labelEn
                                                        AppLanguage.CHINESE -> it.labelZh
                                                    }
                                                } ?: tech.category
                                            val costText = when {
                                                learned -> if (lang == AppLanguage.ARABIC) "متقنة" else "Learned"
                                                blocker == "SECT_LOCKED" -> if (lang == AppLanguage.ARABIC) "حصرية لطائفة" else "Sect Only"
                                                isSectTech -> if (lang == AppLanguage.ARABIC) "طائفتك (مجاني)" else "Sect Free"
                                                else -> formatNumber(cost, arabicNumerals)
                                            }
                                            val subtitle = buildString {
                                                append("[${tech.rarity.label(lang)} · $tCatLabel]")
                                                if (tech.isSecret) append(if (lang == AppLanguage.ARABIC) " · سري" else " · Secret")
                                                if (tech.dodgeBonus > 0.0) append(if (lang == AppLanguage.ARABIC) " · تفادٍ +${(tech.dodgeBonus * 100).toInt()}%" else " · Dodge +${(tech.dodgeBonus * 100).toInt()}%")
                                                tech.statusEffect?.let { st -> append(" · ${st.label(lang)}") }
                                                if (!tech.buff.isNullOrBlank()) append(" · +${tech.buff}")
                                                append(" — ${tech.description(lang)}")
                                            }
                                            val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Technique)?.info?.id == tech.id
                                            WuxiaRichActivityCard(
                                                title = tech.name(lang),
                                                subtitle = subtitle,
                                                leadingIcon = Icons.Default.MenuBook,
                                                leadingTint = when {
                                                    learned -> palette.positiveText
                                                    blocker == "SECT_LOCKED" -> palette.dangerText
                                                    else -> rStyle.borderColor
                                                },
                                                costIcon = if (blocker == "SECT_LOCKED") Icons.Default.Lock else Icons.Default.MenuBook,
                                                costLabel = costText,
                                                costTint = when {
                                                    learned -> palette.positiveText
                                                    canLearnNow -> palette.accentGold
                                                    else -> palette.dangerText
                                                },
                                                enabled = learned || canLearnNow,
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

                        ActivitiesChipSelection.INJURIES_WORLD -> {
                            InjuriesAndWorldMemoryList(
                                character = character,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onTreatInjury = onTreatInjury
                            )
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

        if (!isWideTwoPane) {
            inspectedItem?.let { item ->
                BackHandler { inspectedItem = null }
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

        quickModal?.let { modal ->
            BackHandler { quickModal = null }
            WuxiaBottomSheet(
                onDismissRequest = { quickModal = null },
                modifier = Modifier.testTag("activities_quick_sheet_${modal.name.lowercase()}")
            ) {
                when (modal) {
                    ActivitiesQuickModal.CRIME -> {
                        val crimeActs = activities.filter { it.category == ActivityCategory.CRIME.name }
                        val world = character.expansion.worldState
                        val ap = character.expansion.actionPoints
                        val hasRedAp = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
                        val hasBlueAp = ap.blueRemaining > 0
                        val bribeCost = (character.bounty / 2L).coerceIn(60L, 450L)

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
                        ) {
                            item(key = "crime_hdr") {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "الجريمة والسوق السوداء والمطاردة" else "Crime, Black Market & Pursuit",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.dangerText,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Wanted / Bounty & Bribe Watch Status Card
                            item(key = "wanted_status_card") {
                                val wanted = character.bounty > 0L
                                WuxiaSurfaceCard(
                                    elevated = wanted,
                                    borderColor = if (wanted) palette.dangerText.copy(alpha = 0.7f) else palette.positiveText.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("crime_wanted_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (wanted) Icons.Default.Warning else Icons.Default.Security,
                                                contentDescription = null,
                                                tint = if (wanted) palette.dangerText else palette.positiveText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (wanted) {
                                                    if (lang == AppLanguage.ARABIC) {
                                                        "حالة المطاردة: مطلوب (${formatNumber(character.bounty, arabicNumerals)} فضة)"
                                                    } else {
                                                        "Wanted Status: Bounty ${character.bounty} Silver"
                                                    }
                                                } else {
                                                    if (lang == AppLanguage.ARABIC) {
                                                        "السجل نظيف: لست مطلوباً للدوريات"
                                                    } else {
                                                        "Clean Record: No active Imperial Bounty"
                                                    }
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (wanted) palette.dangerText else palette.positiveText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (wanted) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    if (character.bounty >= 200L) {
                                                        "تحذير حرج: الطوائف الصالحة ترفض قبولك حالياً، ودوريات الإمبراطورية قد تنصب لك كميناً عند التقدم بالعمر!"
                                                    } else {
                                                        "تزايد المطاردة يجذب صائدي الجوائز والدوريات؛ يمكن تسوية السجل سرّاً برشوة الدورية."
                                                    }
                                                } else {
                                                    if (character.bounty >= 200L) {
                                                        "Critical: Righteous sects refuse entry while wanted >= 200 silver, and patrols may ambush you on +1 Age."
                                                    } else {
                                                        "High bounty draws patrols and bounty hunters. Bribe the city watch privately to erase records."
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                            val canBribe = character.stats.wealth >= bribeCost && hasBlueAp
                                            WuxiaButton(
                                                onClick = {
                                                    onBribeWatchBounty()
                                                },
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    "رشوة الدورية ومسح المطاردة (${formatNumber(bribeCost, arabicNumerals)} فضة · نقطة زرقاء)"
                                                } else {
                                                    "Bribe Watch ($bribeCost Silver · 1 Blue AP)"
                                                },
                                                variant = WuxiaButtonVariant.Secondary,
                                                enabled = canBribe,
                                                showDisabledSeal = !canBribe,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bribe_watch_button")
                                            )
                                        }
                                    }
                                }
                            }

                            // Phase 2: regional market + wanted records,
                            // beside the legacy bounty/bribe card above.
                            item(key = "phase2_market") {
                                MarketSection(
                                    character = character,
                                    sects = sects,
                                    onTradeCommodity = onTradeCommodity
                                )
                            }
                            item(key = "phase2_wanted") {
                                WantedSection(
                                    character = character,
                                    onBribe = onBribeWatchBounty
                                )
                            }

                            // Rotating Black Market Deals
                            item(key = "bm_hdr") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    BlackMarketVectorIcon(tint = palette.accentGold, size = 24.dp)
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) "السوق السوداء المتجددة" else "Rotating Black Market",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            items(world.blackMarketOffers, key = { it.id }) { offer ->
                                val canBuy = !offer.purchased &&
                                    character.stats.wealth >= offer.priceSilver &&
                                    character.expansion.spiritStones >= offer.priceStones &&
                                    hasBlueAp
                                WuxiaSurfaceCard(
                                    elevated = canBuy,
                                    borderColor = if (offer.purchased) palette.positiveText.copy(alpha = 0.5f) else palette.accentGold.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.alpha(if (offer.purchased || canBuy) 1f else 0.58f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) offer.titleAr else offer.titleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (offer.purchased) {
                                                    if (lang == AppLanguage.ARABIC) "مُقتنى" else "Sold"
                                                } else {
                                                    if (lang == AppLanguage.ARABIC) "${formatNumber(offer.priceSilver, arabicNumerals)} فضة · ${formatNumber(offer.remainingDays, arabicNumerals)}د" else "${offer.priceSilver} Ag · ${offer.remainingDays}d"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (offer.purchased) palette.positiveText else palette.accentGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) offer.descAr else offer.descEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        if (!offer.purchased) {
                                            WuxiaButton(
                                                onClick = { onBuyBlackMarketOffer(offer.id) },
                                                text = if (lang == AppLanguage.ARABIC) "شراء عبر السوق السوداء (نقطة زرقاء)" else "Purchase (1 Blue AP)",
                                                icon = Icons.Default.ShoppingBag,
                                                enabled = canBuy,
                                                showDisabledSeal = !canBuy,
                                                variant = WuxiaButtonVariant.Primary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bm_buy_${offer.id}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Underworld Contracts
                            item(key = "contracts_hdr") {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "عقود العالم السفلي" else "Underworld Contracts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.dangerText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(world.underworldContracts, key = { it.id }) { contract ->
                                val canTake = !contract.completed && hasRedAp
                                WuxiaSurfaceCard(
                                    elevated = canTake,
                                    borderColor = if (contract.completed) palette.positiveText.copy(alpha = 0.5f) else palette.dangerText.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.alpha(if (contract.completed || canTake) 1f else 0.58f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) contract.titleAr else contract.titleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (contract.completed) {
                                                    if (lang == AppLanguage.ARABIC) "منجز" else "Done"
                                                } else {
                                                    if (lang == AppLanguage.ARABIC) "خطر ${formatNumber(contract.riskLevel, arabicNumerals)} · ${formatNumber(contract.remainingDays, arabicNumerals)}د" else "Risk ${contract.riskLevel} · ${contract.remainingDays}d"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.warningText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) contract.targetDescAr else contract.targetDescEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "العائد: +${formatNumber(contract.rewardSilver, arabicNumerals)} فضة، +${formatNumber(contract.rewardStones, arabicNumerals)} حجر · مطاردة +${formatNumber(contract.bountyAdded, arabicNumerals)}"
                                            } else {
                                                "Pay: +${contract.rewardSilver} Silver, +${contract.rewardStones} Stones · Bounty +${contract.bountyAdded}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.positiveText
                                        )
                                        if (!contract.completed) {
                                            WuxiaButton(
                                                onClick = { onAcceptUnderworldContract(contract.id) },
                                                text = if (lang == AppLanguage.ARABIC) "تنفيذ العقد (نقطة حمراء)" else "Execute Contract (1 Red AP)",
                                                icon = Icons.Default.Gavel,
                                                enabled = canTake,
                                                showDisabledSeal = !canTake,
                                                variant = WuxiaButtonVariant.Secondary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("uw_contract_${contract.id}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Classic Crime Activities
                            item(key = "crime_acts_hdr") {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "أعمال الجريمة المباشرة" else "Direct Street Crimes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(crimeActs, key = { it.id }) { act ->
                                val runnable = isActivityAvailableWithAp(character, act)
                                val (costIcon, costText) = compactActivityCost(act, arabicNumerals, lang)
                                WuxiaRichActivityCard(
                                    title = act.name(lang),
                                    subtitle = act.description(lang),
                                    leadingIcon = Icons.Default.Gavel,
                                    leadingTint = palette.dangerText,
                                    costIcon = costIcon,
                                    costLabel = costText,
                                    costTint = if (runnable) palette.accentGold else palette.dangerText,
                                    enabled = runnable,
                                    selected = false,
                                    onClick = {
                                        if (runnable) {
                                            practicedThisYearIds = practicedThisYearIds + act.id
                                            onExecuteActivity(act)
                                            quickModal = null
                                        }
                                    },
                                    modifier = Modifier.testTag("crime_modal_item_${act.id}")
                                )
                            }
                        }
                    }

                    ActivitiesQuickModal.SECTS -> {
                        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                            SectsCardList(
                                character = character,
                                sects = sects,
                                isWideTwoPane = false,
                                inspectedItem = inspectedItem,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                onSelectSect = { sect ->
                                    val blockedByBounty = character.bounty >= 200L && sect.isRighteousSect()
                                    val eligible = character.sectId != sect.id &&
                                        !blockedByBounty &&
                                        character.currentAge >= sect.minAge &&
                                        character.stats.reputation >= sect.minReputation &&
                                        (!sect.femaleOnly || character.gender.name == "FEMALE")
                                    if (eligible) {
                                        onJoinSect(sect)
                                        quickModal = null
                                    } else {
                                        quickModal = null
                                        inspectedItem = InspectedItem.Sect(sect)
                                    }
                                }
                            )
                        }
                    }

                    ActivitiesQuickModal.OPPORTUNITIES_REALMS -> {
                        val wildActs = activities.filter { it.category == ActivityCategory.TRAVEL.name }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 540.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (wildActs.isNotEmpty()) {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "مغامرة برية" else "Wilderness Adventure",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.accentGold
                                )
                                wildActs.forEach { act ->
                                    val runnable = isActivityAvailableWithAp(character, act)
                                    val (costIcon, costText) = compactActivityCost(act, arabicNumerals, lang)
                                    WuxiaRichActivityCard(
                                        title = act.name(lang),
                                        subtitle = act.description(lang),
                                        leadingIcon = Icons.Default.Explore,
                                        leadingTint = palette.accentGold,
                                        costIcon = costIcon,
                                        costLabel = costText,
                                        costTint = if (runnable) palette.accentGold else palette.dangerText,
                                        enabled = runnable,
                                        selected = false,
                                        onClick = {
                                            if (runnable) {
                                                practicedThisYearIds = practicedThisYearIds + act.id
                                                onExecuteActivity(act)
                                                quickModal = null
                                            }
                                        }
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f, fill = false)) {
                                LivingOpportunitiesAndRealmsList(
                                    character = character,
                                    lang = lang,
                                    arabicNumerals = arabicNumerals,
                                    onClaimOpportunity = onClaimOpportunity,
                                    onEnterSecretRealm = onEnterSecretRealm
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
internal fun SimpleTopActivityButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.elevated,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CompactCategoryChip(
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
internal fun WuxiaRichActivityCard(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    costIcon: ImageVector,
    costLabel: String,
    costTint: Color,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    apBadgeLabel: String? = null,
    apBadgeTint: Color = costTint
) {
    val palette = WuxiaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    WuxiaSurfaceCard(
        elevated = selected || enabled,
        borderColor = when {
            selected -> palette.accentGold
            enabled -> leadingTint.copy(alpha = 0.45f)
            else -> palette.hairline
        },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled || selected) 1f else 0.48f)
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(leadingTint.copy(alpha = if (enabled) 0.16f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) leadingTint else palette.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) palette.textPrimary else palette.textTertiary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.elevated,
                    border = BorderStroke(0.5.dp, costTint.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = costIcon,
                            contentDescription = null,
                            tint = costTint,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = costLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = costTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (!apBadgeLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = apBadgeTint.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, apBadgeTint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = apBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = apBadgeTint,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
