package com.example.ui.navigation

import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.GameViewModel
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.BindWuxiaAudioHost
import com.example.ui.audio.LocalAutoAdvanceDefault
import com.example.ui.audio.LocalHapticsEnabled
import com.example.ui.audio.LocalMasterVolume
import com.example.ui.audio.LocalMusicVolume
import com.example.ui.audio.LocalRomanceIntensity
import com.example.ui.audio.LocalSoundVolume
import com.example.ui.audio.LocalTypewriterSpeed
import com.example.ui.audio.LocalViolenceIntensity
import com.example.ui.audio.LocalWuxiaAudioEngine
import com.example.ui.audio.rememberWuxiaAudioEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.BreakthroughResultDialog
import com.example.ui.components.CombatDialog
import com.example.ui.components.ContextualHintCard
import com.example.ui.components.DeathAndLegacyDialog
import com.example.ui.components.ErrorState
import com.example.ui.components.EventDialog
import com.example.ui.components.EventResultDialog
import com.example.ui.components.FullCharacterStatsSheet
import com.example.ui.components.LoadingState
import com.example.ui.components.MechanicTipSpec
import com.example.ui.components.OnboardingCoachMarksOverlay
import com.example.ui.components.SlimCharacterTopBar
import com.example.ui.components.WuxiaMoreOverflowSheet
import com.example.ui.components.WuxiaToastStack
import com.example.ui.components.rememberWuxiaToastController
import com.example.ui.components.wuxiaBackdropBlur
import com.example.ui.components.wuxiaDesaturate
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.CharacterCreationScreen
import com.example.ui.screens.CultivationScreen
import com.example.ui.screens.LegacyHallScreen
import com.example.ui.screens.LifeScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SaveSlotsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StyleGuideScreen
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.InkWashBackground
import com.example.ui.theme.WuxiaLifeTheme
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import kotlinx.coroutines.delay
import java.util.Locale

const val ROUTE_LIFE = "life"
const val ROUTE_ACTIVITIES = "activities"
const val ROUTE_PEOPLE = "people"
const val ROUTE_CULTIVATION = "cultivation"
const val ROUTE_PROFILE = "profile"

private enum class AppShellMode {
    MAIN_MENU,
    IN_GAME,
    CHAR_CREATION,
    SAVE_SLOTS,
    SETTINGS,
    LEGACY_HALL
}

internal data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

internal val PRIMARY_NAV_TABS = listOf(
    NavTab(ROUTE_LIFE, R.string.tab_life, Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    NavTab(ROUTE_ACTIVITIES, R.string.tab_activities, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTab(ROUTE_PEOPLE, R.string.tab_people, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavTab(ROUTE_CULTIVATION, R.string.tab_cultivation, Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement)
)

private val RAIL_NAV_TABS = PRIMARY_NAV_TABS + NavTab(
    ROUTE_PROFILE,
    R.string.tab_profile,
    Icons.Filled.AccountCircle,
    Icons.Outlined.AccountCircle
)

@Composable
fun WuxiaApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, prefs.language) {
        createLocalizedContext(baseContext, prefs.language)
    }
    val layoutDirection = if (prefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    var showStyleGuide by rememberSaveable { mutableStateOf(false) }
    var isRitualChamberOpen by rememberSaveable { mutableStateOf(false) }

    // Open Main Menu on launch (with Continue when a saved character exists)
    var shellMode by rememberSaveable { mutableStateOf(AppShellMode.MAIN_MENU) }
    var returnShellMode by rememberSaveable { mutableStateOf(AppShellMode.MAIN_MENU) }

    LaunchedEffect(state.showNewLifeDialog) {
        if (state.showNewLifeDialog) {
            shellMode = AppShellMode.CHAR_CREATION
        }
    }

    val activeChar = state.character
    val audioEngine = rememberWuxiaAudioEngine()
    var isAudioDucked by remember { mutableStateOf(false) }

    LaunchedEffect(shellMode) {
        if (shellMode != AppShellMode.IN_GAME) {
            isAudioDucked = false
        }
    }

    BindWuxiaAudioHost(
        engine = audioEngine,
        masterVolume = prefs.masterVolume,
        musicVolume = prefs.musicVolume,
        soundVolume = prefs.soundVolume,
        region = activeChar?.location?.region,
        hasModalOpen = isAudioDucked
    )

    // Playtime ticker while actively playing
    LaunchedEffect(shellMode, activeChar?.id, activeChar?.isAlive) {
        if (shellMode == AppShellMode.IN_GAME && activeChar != null && activeChar.isAlive) {
            while (true) {
                delay(10_000L)
                viewModel.addSessionPlaytime(10L)
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection,
        LocalHapticsEnabled provides prefs.hapticsEnabled,
        LocalMasterVolume provides prefs.masterVolume,
        LocalSoundVolume provides prefs.soundVolume,
        LocalMusicVolume provides prefs.musicVolume,
        LocalTypewriterSpeed provides prefs.typewriterSpeed,
        LocalAutoAdvanceDefault provides prefs.autoAdvanceDefault,
        LocalRomanceIntensity provides prefs.romanceIntensity,
        LocalViolenceIntensity provides prefs.violenceIntensity,
        LocalWuxiaAudioEngine provides audioEngine
    ) {
        WuxiaLifeTheme(
            language = prefs.language,
            reducedMotion = prefs.reducedMotion,
            arabicNumerals = prefs.arabicNumerals,
            dyslexiaFontEnabled = prefs.dyslexiaFontEnabled,
            textScale = prefs.textScale,
            colorblindMode = prefs.colorblindMode
        ) {
            if (state.isLoading) {
                InkWashBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingState(message = stringResource(R.string.app_name))
                    }
                }
                return@WuxiaLifeTheme
            }

            if (state.initError != null) {
                InkWashBackground {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(
                            title = stringResource(R.string.app_name),
                            message = state.initError ?: "",
                            onRetry = viewModel::retryInitialization
                        )
                    }
                }
                return@WuxiaLifeTheme
            }

            val palette = WuxiaTheme.colors
            val feedback = rememberWuxiaFeedback()
            val toastController = rememberWuxiaToastController(
                state = state,
                onClearBanner = viewModel::clearBanner
            )
            val realmAura = activeChar?.cultivation?.realm?.auraColor()

            val effectiveLastEpitaph = remember(prefs.lastEpitaph, state.savedCharactersMap, prefs.language) {
                prefs.lastEpitaph ?: state.savedCharactersMap.values
                    .filter { !it.isAlive }
                    .maxByOrNull { it.birthYear + it.currentAge }
                    ?.let { hero ->
                        val feat = hero.achievements.maxByOrNull { it.unlockedAge }?.title(prefs.language)
                        "${hero.name}: ${feat ?: hero.cultivation.displayName(prefs.language)}"
                    }
            }

            val retryAction = {
                viewModel.clearActionError()
                viewModel.retryInitialization()
            }

            InkWashBackground(realmAura = realmAura) {
                when (shellMode) {
                    AppShellMode.MAIN_MENU -> {
                        MainMenuScreen(
                            activeCharacter = activeChar,
                            saveCount = state.saveSlots.size,
                            lastEpitaph = effectiveLastEpitaph,
                            onContinue = {
                                if (activeChar != null) shellMode = AppShellMode.IN_GAME
                                else shellMode = AppShellMode.SAVE_SLOTS
                            },
                            onNewLife = {
                                returnShellMode = AppShellMode.MAIN_MENU
                                shellMode = AppShellMode.CHAR_CREATION
                            },
                            onOpenSaveSlots = {
                                returnShellMode = AppShellMode.MAIN_MENU
                                shellMode = AppShellMode.SAVE_SLOTS
                            },
                            onOpenLegacyHall = {
                                shellMode = AppShellMode.LEGACY_HALL
                            },
                            onOpenSettings = {
                                returnShellMode = AppShellMode.MAIN_MENU
                                shellMode = AppShellMode.SETTINGS
                            },
                            isLoading = false,
                            errorMessage = state.contentError,
                            onRetry = retryAction,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    AppShellMode.CHAR_CREATION -> {
                        CharacterCreationScreen(
                            regions = state.regions,
                            canDismiss = activeChar != null || returnShellMode == AppShellMode.MAIN_MENU || returnShellMode == AppShellMode.SAVE_SLOTS,
                            onStartNewLife = { name, gender, region, traits, seed, wealthBonus, omenTriple ->
                                viewModel.startNewLife(name, gender, region, traits, seed, wealthBonus, omenTriple)
                                shellMode = AppShellMode.IN_GAME
                            },
                            onDismiss = {
                                viewModel.dismissNewLifeCreator()
                                shellMode = if (returnShellMode == AppShellMode.IN_GAME && activeChar != null) {
                                    AppShellMode.IN_GAME
                                } else AppShellMode.MAIN_MENU
                            },
                            isLoading = false,
                            errorMessage = state.contentError,
                            onRetry = retryAction,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    AppShellMode.SAVE_SLOTS -> {
                        SaveSlotsScreen(
                            saveSlots = state.saveSlots,
                            savedCharactersMap = state.savedCharactersMap,
                            slotPlaytimeSeconds = prefs.slotPlaytimeSeconds,
                            activeCharacterId = activeChar?.id,
                            onLoadSlot = { charId ->
                                viewModel.loadSaveSlot(charId)
                                shellMode = AppShellMode.IN_GAME
                            },
                            onDeleteSlot = viewModel::deleteSaveSlot,
                            onStartNewInSlot = {
                                returnShellMode = AppShellMode.SAVE_SLOTS
                                shellMode = AppShellMode.CHAR_CREATION
                            },
                            onBack = { shellMode = returnShellMode },
                            isLoading = false,
                            errorMessage = state.contentError,
                            onRetry = retryAction,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    AppShellMode.LEGACY_HALL -> {
                        LegacyHallScreen(
                            savedCharacters = state.savedCharactersMap.values,
                            lastEpitaph = effectiveLastEpitaph,
                            onBack = { shellMode = AppShellMode.MAIN_MENU },
                            isLoading = false,
                            errorMessage = state.contentError,
                            onRetry = retryAction,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    AppShellMode.SETTINGS -> {
                        SettingsScreen(
                            preferences = prefs,
                            hasActiveCharacter = activeChar != null,
                            onLanguageChange = viewModel::setLanguage,
                            onTextScaleChange = viewModel::setTextScale,
                            onDyslexiaFontChange = viewModel::setDyslexiaFontEnabled,
                            onReducedMotionChange = viewModel::setReducedMotion,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onMasterVolumeChange = viewModel::setMasterVolume,
                            onSoundVolumeChange = viewModel::setSoundVolume,
                            onMusicVolumeChange = viewModel::setMusicVolume,
                            onTypewriterSpeedChange = viewModel::setTypewriterSpeed,
                            onAutoAdvanceDefaultChange = viewModel::setAutoAdvanceDefault,
                            onArabicNumeralsChange = viewModel::setArabicNumerals,
                            onColorblindModeChange = viewModel::setColorblindMode,
                            onRomanceIntensityChange = viewModel::setRomanceIntensity,
                            onViolenceIntensityChange = viewModel::setViolenceIntensity,
                            onSaveNow = viewModel::saveNow,
                            onOpenSaveSlots = {
                                returnShellMode = AppShellMode.SETTINGS
                                shellMode = AppShellMode.SAVE_SLOTS
                            },
                            onRequestExportJson = { cb ->
                                viewModel.exportSaveJson(activeChar?.id, cb)
                            },
                            onImportJson = { json, cb ->
                                viewModel.importSaveJson(json) { ok ->
                                    if (ok) shellMode = AppShellMode.IN_GAME
                                    cb(ok)
                                }
                            },
                            onReplayOnboarding = {
                                viewModel.replayOnboarding()
                                if (activeChar != null) shellMode = AppShellMode.IN_GAME
                            },
                            onResetAllData = {
                                viewModel.resetAllData()
                                shellMode = AppShellMode.MAIN_MENU
                            },
                            onBack = {
                                shellMode = if (returnShellMode == AppShellMode.IN_GAME && activeChar == null) {
                                    AppShellMode.MAIN_MENU
                                } else returnShellMode
                            },
                            isLoading = false,
                            errorMessage = state.contentError,
                            onRetry = retryAction,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    AppShellMode.IN_GAME -> {
                        if (activeChar == null) {
                            LaunchedEffect(Unit) { shellMode = AppShellMode.MAIN_MENU }
                        } else {
                            val navController = rememberNavController()
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentDestination = navBackStackEntry?.destination
                            val currentRoute = currentDestination?.route ?: ROUTE_LIFE
                            val canBreakthrough = viewModel.engine.cultivationEngine.canAttemptBreakthrough(activeChar)
                            val showStandaloneBreakthroughModal = state.activeBreakthroughResult != null &&
                                !(isRitualChamberOpen && currentRoute == ROUTE_CULTIVATION)

                            val hasModalOpen = !showStyleGuide && (
                                !activeChar.isAlive ||
                                    state.activeCombatSession != null ||
                                    state.activeEventResult != null ||
                                    state.activeEventQueue.isNotEmpty() ||
                                    showStandaloneBreakthroughModal
                                )

                            LaunchedEffect(hasModalOpen) {
                                isAudioDucked = hasModalOpen
                            }

                            val isDeathSequence = !activeChar.isAlive && !showStyleGuide
                            val deathSaturation by animateFloatAsState(
                                targetValue = if (isDeathSequence) 0f else 1f,
                                animationSpec = tween(durationMillis = WuxiaMotion.duration(1200, prefs.reducedMotion)),
                                label = "death_screen_saturation"
                            )

                            val activeTip = remember(currentRoute, canBreakthrough, prefs.seenHints, prefs.onboardingCompleted) {
                                if (!prefs.onboardingCompleted) null
                                else pickContextualTip(currentRoute, canBreakthrough, prefs.seenHints)
                            }

                            var showFullStatsSheet by rememberSaveable { mutableStateOf(false) }
                            var showMoreSheet by rememberSaveable { mutableStateOf(false) }
                            var topBarVisible by rememberSaveable(currentRoute) { mutableStateOf(true) }
                            val topBarNestedScroll = remember {
                                object : NestedScrollConnection {
                                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                        if (available.y < -8f) topBarVisible = false
                                        else if (available.y > 8f) topBarVisible = true
                                        return Offset.Zero
                                    }
                                }
                            }
                            val navigateToRoute: (String) -> Unit = { route ->
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }

                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useNavRail = maxWidth >= 600.dp

                                Scaffold(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .wuxiaDesaturate(deathSaturation)
                                        .wuxiaBackdropBlur(hasModalOpen),
                                    containerColor = Color.Transparent,
                                    contentWindowInsets = if (useNavRail) {
                                        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                                    } else {
                                        WindowInsets(0, 0, 0, 0)
                                    },
                                    topBar = {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(palette.surface)
                                                .windowInsetsPadding(WindowInsets.statusBars)
                                        ) {
                                            AnimatedVisibility(
                                                visible = topBarVisible,
                                                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                                                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                                            ) {
                                                SlimCharacterTopBar(
                                                    character = activeChar,
                                                    canBreakthrough = canBreakthrough,
                                                    onTapExpand = { showFullStatsSheet = true }
                                                )
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        if (!useNavRail) {
                                            WuxiaSlimBottomBar(
                                                tabs = PRIMARY_NAV_TABS,
                                                currentRoute = currentRoute,
                                                isMoreSelected = showMoreSheet || currentRoute == ROUTE_PROFILE,
                                                language = prefs.language,
                                                onSelectTab = { route ->
                                                    feedback.pageTurn()
                                                    navigateToRoute(route)
                                                },
                                                onOpenMore = {
                                                    feedback.scrollOpen()
                                                    showMoreSheet = true
                                                }
                                            )
                                        }
                                    }
                                ) { innerPadding ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding)
                                    ) {
                                        if (useNavRail) {
                                            NavigationRail(containerColor = palette.surface) {
                                                RAIL_NAV_TABS.forEach { tab ->
                                                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                                    val label = stringResource(tab.labelRes)
                                                    NavigationRailItem(
                                                        selected = selected,
                                                        onClick = {
                                                            feedback.pageTurn()
                                                            navigateToRoute(tab.route)
                                                        },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = label
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = label,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("nav_rail_${tab.route}"),
                                                        colors = NavigationRailItemDefaults.colors(
                                                            selectedIconColor = palette.accentGold,
                                                            selectedTextColor = palette.accentGold,
                                                            indicatorColor = CinnabarPrimary,
                                                            unselectedIconColor = palette.textTertiary,
                                                            unselectedTextColor = palette.textTertiary
                                                        )
                                                    )
                                                }
                                                NavigationRailItem(
                                                    selected = showMoreSheet,
                                                    onClick = {
                                                        feedback.scrollOpen()
                                                        showMoreSheet = true
                                                    },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (showMoreSheet) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                                                            contentDescription = when (prefs.language) {
                                                                AppLanguage.ARABIC -> "المزيد"
                                                                AppLanguage.ENGLISH -> "More"
                                                                AppLanguage.CHINESE -> "更多"
                                                            }
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = when (prefs.language) {
                                                                AppLanguage.ARABIC -> "المزيد"
                                                                AppLanguage.ENGLISH -> "More"
                                                                AppLanguage.CHINESE -> "更多"
                                                            },
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("nav_rail_more"),
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = palette.accentGold,
                                                        selectedTextColor = palette.accentGold,
                                                        indicatorColor = CinnabarPrimary,
                                                        unselectedIconColor = palette.textTertiary,
                                                        unselectedTextColor = palette.textTertiary
                                                    )
                                                )
                                            }
                                            VerticalDivider(
                                                modifier = Modifier.fillMaxHeight(),
                                                thickness = 0.5.dp,
                                                color = palette.hairline
                                            )
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .nestedScroll(topBarNestedScroll)
                                        ) {
                                            ContextualHintCard(
                                                tip = activeTip,
                                                onDismiss = viewModel::markHintSeen
                                            )

                                            NavHost(
                                                navController = navController,
                                                startDestination = ROUTE_LIFE,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .testTag("in_game_main_content")
                                            ) {
                                                composable(ROUTE_LIFE) {
                                                    val sect = state.sects.find { it.id == activeChar.sectId }
                                                    LifeScreen(
                                                        character = activeChar,
                                                        sect = sect,
                                                        canBreakthrough = canBreakthrough,
                                                        breakthroughBlocker = viewModel.engine.cultivationEngine.breakthroughBlocker(activeChar),
                                                        onAgeUp = viewModel::ageUp,
                                                        onBreakthrough = viewModel::attemptBreakthrough,
                                                        onTreatDeviation = viewModel::treatQiDeviation,
                                                        hasBlockingOverlay = hasModalOpen,
                                                        onNavigateTab = navigateToRoute,
                                                        isLoading = false,
                                                        errorMessage = state.contentError,
                                                        onRetry = retryAction
                                                    )
                                                }
                                                composable(ROUTE_ACTIVITIES) {
                                                    ActivitiesScreen(
                                                        character = activeChar,
                                                        activities = state.activities,
                                                        regions = state.regions,
                                                        sects = state.sects,
                                                        techniques = state.techniques,
                                                        onExecuteActivity = viewModel::performActivity,
                                                        onTravelRegion = viewModel::travelToRegion,
                                                        onJoinSect = viewModel::joinSect,
                                                        onLearnTechnique = viewModel::learnTechnique,
                                                        isLoading = false,
                                                        errorMessage = state.contentError,
                                                        onRetry = retryAction
                                                    )
                                                }
                                                composable(ROUTE_PEOPLE) {
                                                    PeopleScreen(
                                                        character = activeChar,
                                                        sects = state.sects,
                                                        onInteract = viewModel::interactWithNpc,
                                                        onProposeMarriage = viewModel::proposeMarriage,
                                                        onHaveChild = viewModel::tryHaveChild,
                                                        onSendChildToSect = viewModel::sendChildToSect,
                                                        onSparDuel = viewModel::startSparDuel,
                                                        isLoading = false,
                                                        errorMessage = state.contentError,
                                                        onRetry = retryAction
                                                    )
                                                }
                                                composable(ROUTE_CULTIVATION) {
                                                    CultivationScreen(
                                                        character = activeChar,
                                                        allTechniques = state.techniques,
                                                        cultivationEngine = viewModel.engine.cultivationEngine,
                                                        activeBreakthroughResult = state.activeBreakthroughResult,
                                                        onAttemptBreakthrough = viewModel::attemptBreakthrough,
                                                        onDismissBreakthroughResult = viewModel::dismissBreakthroughResult,
                                                        onTreatDeviation = viewModel::treatQiDeviation,
                                                        onLearnTechnique = viewModel::learnTechnique,
                                                        onRitualOpenChange = { isRitualChamberOpen = it },
                                                        isLoading = false,
                                                        errorMessage = state.contentError,
                                                        onRetry = retryAction
                                                    )
                                                }
                                                composable(ROUTE_PROFILE) {
                                                    ProfileScreen(
                                                        character = activeChar,
                                                        gossipList = state.gossipList,
                                                        allTechniques = state.techniques,
                                                        savedCharacters = state.savedCharactersMap.values,
                                                        onCounterGossipPublic = viewModel::counterGossipPublic,
                                                        onCounterGossipBribe = viewModel::counterGossipBribe,
                                                        onBack = { navController.popBackStack() },
                                                        isLoading = false,
                                                        errorMessage = state.contentError,
                                                        onRetry = retryAction
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (showFullStatsSheet) {
                                    val sect = state.sects.find { it.id == activeChar.sectId }
                                    FullCharacterStatsSheet(
                                        character = activeChar,
                                        sect = sect,
                                        canBreakthrough = canBreakthrough,
                                        breakthroughBlocker = viewModel.engine.cultivationEngine.breakthroughBlocker(activeChar),
                                        onBreakthroughClick = viewModel::attemptBreakthrough,
                                        onTreatDeviationClick = viewModel::treatQiDeviation,
                                        onNavigateTab = navigateToRoute,
                                        onDismiss = { showFullStatsSheet = false }
                                    )
                                }

                                if (showMoreSheet) {
                                    WuxiaMoreOverflowSheet(
                                        language = prefs.language,
                                        onOpenProfile = { navigateToRoute(ROUTE_PROFILE) },
                                        onOpenSaveSlots = {
                                            returnShellMode = AppShellMode.IN_GAME
                                            shellMode = AppShellMode.SAVE_SLOTS
                                        },
                                        onOpenLegacyHall = { shellMode = AppShellMode.LEGACY_HALL },
                                        onOpenSettings = {
                                            returnShellMode = AppShellMode.IN_GAME
                                            shellMode = AppShellMode.SETTINGS
                                        },
                                        onOpenMainMenu = { shellMode = AppShellMode.MAIN_MENU },
                                        onOpenStyleGuide = { showStyleGuide = true },
                                        onDismiss = { showMoreSheet = false }
                                    )
                                }

                                // Top-Anchored Notification Stack
                                if (!showStyleGuide && toastController.items.isNotEmpty()) {
                                    WuxiaToastStack(
                                        toasts = toastController.items,
                                        onDismiss = toastController::dismiss,
                                        onTap = { toast ->
                                            navController.navigate(toast.targetRoute) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .windowInsetsPadding(WindowInsets.statusBars)
                                    )
                                }

                                // 5-Step Interactive Onboarding Coach Marks (First life or replayed)
                                if (!showStyleGuide && !prefs.onboardingCompleted && !hasModalOpen) {
                                    OnboardingCoachMarksOverlay(
                                        onComplete = viewModel::completeOnboarding
                                    )
                                }

                                // Active Gameplay Dialogs
                                if (!showStyleGuide) {
                                    if (!activeChar.isAlive) {
                                        DeathAndLegacyDialog(
                                            character = activeChar,
                                            legacyEngine = viewModel.engine.legacyAndGossipEngine,
                                            onContinueAsHeir = viewModel::continueAsHeir,
                                            onStartNewLife = {
                                                returnShellMode = AppShellMode.MAIN_MENU
                                                viewModel.openNewLifeCreator()
                                            }
                                        )
                                    } else if (state.activeCombatSession != null) {
                                        CombatDialog(
                                            character = activeChar,
                                            session = state.activeCombatSession!!,
                                            allTechniques = state.techniques,
                                            onStrike = viewModel::executeCombatStrike,
                                            onFlee = viewModel::combatFlee,
                                            onNegotiate = viewModel::combatNegotiate,
                                            onBribe = viewModel::combatBribe,
                                            onClose = viewModel::closeCombatDialog
                                        )
                                    } else if (state.activeEventResult != null) {
                                        EventResultDialog(
                                            result = state.activeEventResult!!,
                                            onContinue = viewModel::dismissEventResult
                                        )
                                    } else if (state.activeEventQueue.isNotEmpty()) {
                                        EventDialog(
                                            event = state.activeEventQueue.first(),
                                            character = activeChar,
                                            eventEngine = viewModel.engine.eventEngine,
                                            onSelectChoice = { choice ->
                                                viewModel.resolveEventChoice(state.activeEventQueue.first(), choice)
                                            }
                                        )
                                    } else if (showStandaloneBreakthroughModal) {
                                        BreakthroughResultDialog(
                                            result = state.activeBreakthroughResult!!,
                                            onDismiss = viewModel::dismissBreakthroughResult
                                        )
                                    }
                                }

                                // Hidden StyleGuide Debug Overlay (opened via long-press on app title)
                                if (showStyleGuide) {
                                    StyleGuideScreen(
                                        onClose = { showStyleGuide = false },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .windowInsetsPadding(WindowInsets.safeDrawing)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun pickContextualTip(
    route: String,
    canBreakthrough: Boolean,
    seenHints: Set<String>
): MechanicTipSpec? {
    return when {
        route == ROUTE_LIFE && canBreakthrough && "hint_breakthrough" !in seenHints -> MechanicTipSpec(
            key = "hint_breakthrough",
            titleEn = "Tip: Breakthrough Available",
            titleAr = "نصيحة: الاختراق متاح",
            titleZh = "提示：破境契机已至",
            bodyEn = "Your Cultivation Orb is glowing! Visit the Cultivation tab to assemble pills and perform the breakthrough ritual.",
            bodyAr = "كرة الزراعة متوهجة! افتح تبويب الزراعة لتجهيز الحبوب وإجراء طقوس الاختراق.",
            bodyZh = "灵球已然圆满！前往「修行」页准备丹药并举行破境仪式。"
        )
        route == ROUTE_ACTIVITIES && "hint_activities_map" !in seenHints -> MechanicTipSpec(
            key = "hint_activities_map",
            titleEn = "Tip: Map of Paths",
            titleAr = "نصيحة: خريطة المسارات",
            titleZh = "提示：江湖行历图",
            bodyEn = "Select any path tile to inspect costs, risk meter, and before→after stat previews before committing an annual slot.",
            bodyAr = "اختر أي مسار لمعاينة التكلفة ومؤشر المخاطرة وتأثير الخصائص قبل التنفيذ.",
            bodyZh = "点选任意行历板块，可先预览消耗、风险与属性前后变化。"
        )
        route == ROUTE_PEOPLE && "hint_constellation" !in seenHints -> MechanicTipSpec(
            key = "hint_constellation",
            titleEn = "Tip: Constellation View",
            titleAr = "نصيحة: عرض الكوكبة",
            titleZh = "提示：人脉星图",
            bodyEn = "Tap the Constellation icon in the header to visualize closeness and relationship networks spatially.",
            bodyAr = "اضغط على أيقونة الكوكبة في الأعلى لاستعراض شبكة العلاقات مكانياً.",
            bodyZh = "点击顶部星图按钮，即可缩放查看与众人的亲疏星宿图。"
        )
        route == ROUTE_CULTIVATION && "hint_meridians" !in seenHints -> MechanicTipSpec(
            key = "hint_meridians",
            titleEn = "Tip: Meridians & Combos",
            titleAr = "نصيحة: مسارات الطاقة والتوليفات",
            titleZh = "提示：经脉穴位与连招",
            bodyEn = "Study techniques that link into combos and monitor your acupoints awakening as you ascend realms.",
            bodyAr = "تعلّم تقنيات مترابطة وراقب تفتّح نقاط الطاقة مع ارتقاء مقامك.",
            bodyZh = "留意招式之间的连携金线，并随境界提升点亮周天穴位。"
        )
        route == ROUTE_PROFILE && "hint_profile_tabs" !in seenHints -> MechanicTipSpec(
            key = "hint_profile_tabs",
            titleEn = "Tip: 5-Tab Chronicle",
            titleAr = "نصيحة: ملفك الكامل",
            titleZh = "提示：五卷人物档案",
            bodyEn = "Switch between Overview radar, Achievements, Legacy tombstones, searchable Journal, and Gossip above.",
            bodyAr = "تنقل بين النظرة العامة والإنجازات والإرث واليوميات القابلة للبحث والشائعات.",
            bodyZh = "上方可切换总览雷达图、成就图鉴、世系传承、可检索日志与江湖风闻。"
        )
        else -> null
    }
}

@Composable
internal fun WuxiaSlimBottomBar(
    tabs: List<NavTab>,
    currentRoute: String,
    isMoreSelected: Boolean,
    language: AppLanguage,
    onSelectTab: (String) -> Unit,
    onOpenMore: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val moreLabel = when (language) {
        AppLanguage.ARABIC -> "المزيد"
        AppLanguage.ENGLISH -> "More"
        AppLanguage.CHINESE -> "更多"
    }

    Surface(
        color = palette.surface,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(63.dp)
                    .testTag("wuxia_bottom_bar"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = !isMoreSelected && currentRoute == tab.route
                    val label = stringResource(tab.labelRes)
                    SlimBottomNavItem(
                        label = label,
                        icon = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        selected = isSelected,
                        onClick = { onSelectTab(tab.route) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_${tab.route}")
                    )
                }
                SlimBottomNavItem(
                    label = moreLabel,
                    icon = if (isMoreSelected) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                    selected = isMoreSelected,
                    onClick = onOpenMore,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("nav_more")
                )
            }
        }
    }
}

@Composable
private fun SlimBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val fontScale = LocalDensity.current.fontScale
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (selected) palette.accentGold else palette.textTertiary
    val iconSize = if (selected && fontScale > 1.5f) 18.dp else if (selected) 21.dp else 23.dp
    val labelSize = if (fontScale > 1.5f) 9.sp else 11.sp

    Column(
        modifier = modifier
            .wuxiaPressFeedback(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClickLabel = label,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) CinnabarPrimary else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
        if (selected) {
            Text(
                text = label,
                fontSize = labelSize,
                lineHeight = labelSize,
                fontWeight = FontWeight.SemiBold,
                color = palette.accentGold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun createLocalizedContext(base: Context, language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.code)
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
}
