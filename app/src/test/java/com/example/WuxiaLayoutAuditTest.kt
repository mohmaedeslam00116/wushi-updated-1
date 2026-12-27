package com.example

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DatabaseModule
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.EventChoice
import com.example.data.model.EventConsequences
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.example.data.repository.ContentRepository
import com.example.data.repository.UserPreferences
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.EventEngine
import com.example.ui.components.EventDialog
import com.example.ui.components.SlimCharacterTopBar
import com.example.ui.components.WuxiaMoreOverflowSheet
import com.example.ui.navigation.PRIMARY_NAV_TABS
import com.example.ui.navigation.ROUTE_ACTIVITIES
import com.example.ui.navigation.ROUTE_CULTIVATION
import com.example.ui.navigation.ROUTE_LIFE
import com.example.ui.navigation.ROUTE_PEOPLE
import com.example.ui.navigation.ROUTE_PROFILE
import com.example.ui.navigation.WuxiaSlimBottomBar
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.CultivationScreen
import com.example.ui.screens.LifeScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SaveSlotsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WuxiaLifeTheme
import com.example.ui.theme.WuxiaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class WuxiaLayoutAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var contentRepo: ContentRepository
    private lateinit var sampleChar: Character
    private val cultivationEngine = CultivationEngine()
    private val eventEngine = EventEngine()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = DatabaseModule.provideDatabase(context)
        contentRepo = ContentRepository(context, db.eventDao())
        runBlocking { contentRepo.ensureLoaded() }

        val logs = (6..24).map { age ->
            LifeLogEntry(
                age = age,
                textEn = "Year $age: Trained sword forms in the courtyard and meditated beneath the cedar tree until dawn.",
                textAr = "العام $age: تدربت على السيف في الفناء وتأملت تحت شجرة الأرز حتى الفجر.",
                textZh = "${age}岁：于庭院演练剑法，并在古松下打坐吐纳至黎明。",
                isMilestone = age % 5 == 0
            )
        }
        val npcs = listOf(
            NpcRelationship(
                npcId = "npc_master",
                name = "Elder Qingfeng",
                gender = Gender.MALE,
                age = 54,
                type = RelationshipType.MASTER,
                meter = 65,
                cultivationRealm = Realm.GOLDEN_CORE,
                sectId = contentRepo.getSects().firstOrNull()?.id
            ),
            NpcRelationship(
                npcId = "npc_friend",
                name = "Su Yan",
                gender = Gender.FEMALE,
                age = 22,
                type = RelationshipType.FRIEND,
                meter = 48,
                cultivationRealm = Realm.QI_CONDENSATION
            ),
            NpcRelationship(
                npcId = "npc_rival",
                name = "Duan Lie",
                gender = Gender.MALE,
                age = 25,
                type = RelationshipType.RIVAL,
                meter = -32,
                cultivationRealm = Realm.FOUNDATION_ESTABLISHMENT
            )
        )
        sampleChar = Character(
            id = "hero_test",
            name = "Lin Feng",
            gender = Gender.MALE,
            birthYear = 1042,
            currentAge = 24,
            seed = 777L,
            stats = Stats(
                qi = 62,
                health = 88,
                smarts = 71,
                looks = 64,
                reputation = 45,
                karma = 18,
                wealth = 350L,
                charisma = 55
            ),
            traits = listOf(Trait.BRAVE, Trait.GENIUS),
            cultivation = Cultivation(
                realm = Realm.QI_CONDENSATION,
                rank = 4,
                progress = 68,
                qiPool = 120,
                qiCurrent = 104,
                comprehension = 44,
                bodyPurity = 60,
                meridians = 45
            ),
            sectId = contentRepo.getSects().firstOrNull()?.id,
            relationships = npcs,
            lifeLog = logs
        )
    }

    @Test
    fun `phone 360x640 main content exceeds 55 percent across all screens and chrome obeys limits`() {
        var currentRoute by mutableStateOf(ROUTE_LIFE)
        var showTopBar by mutableStateOf(true)
        var showMoreSheet by mutableStateOf(false)

        composeRule.setContent {
            WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                val palette = WuxiaTheme.colors
                val nestedScroll = remember {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (available.y < -8f) showTopBar = false
                            else if (available.y > 8f) showTopBar = true
                            return Offset.Zero
                        }
                    }
                }
                Box(modifier = Modifier.size(360.dp, 640.dp)) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = palette.base,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                            ) {
                                AnimatedVisibility(
                                    visible = showTopBar,
                                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                                ) {
                                    SlimCharacterTopBar(
                                        character = sampleChar,
                                        canBreakthrough = false,
                                        onTapExpand = {
                                            currentRoute = if (currentRoute == ROUTE_PROFILE) ROUTE_LIFE else ROUTE_PROFILE
                                        }
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            WuxiaSlimBottomBar(
                                tabs = PRIMARY_NAV_TABS,
                                currentRoute = currentRoute,
                                isMoreSelected = showMoreSheet,
                                language = AppLanguage.ENGLISH,
                                onSelectTab = { currentRoute = it },
                                onOpenMore = { showMoreSheet = true }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .nestedScroll(nestedScroll)
                                .testTag("in_game_main_content")
                        ) {
                            when (currentRoute) {
                                ROUTE_LIFE -> LifeScreen(
                                    character = sampleChar,
                                    sect = contentRepo.getSects().firstOrNull(),
                                    canBreakthrough = false,
                                    breakthroughBlocker = null,
                                    onAgeUp = {},
                                    onBreakthrough = {},
                                    onTreatDeviation = {},
                                    onNavigateTab = { currentRoute = it }
                                )
                                ROUTE_ACTIVITIES -> ActivitiesScreen(
                                    character = sampleChar,
                                    activities = contentRepo.getActivities(),
                                    regions = contentRepo.getRegions(),
                                    sects = contentRepo.getSects(),
                                    techniques = contentRepo.getTechniques(),
                                    onExecuteActivity = {},
                                    onTravelRegion = { _, _ -> },
                                    onJoinSect = {},
                                    onLearnTechnique = {}
                                )
                                ROUTE_PEOPLE -> PeopleScreen(
                                    character = sampleChar,
                                    sects = contentRepo.getSects(),
                                    onInteract = { _, _ -> },
                                    onProposeMarriage = {},
                                    onHaveChild = {},
                                    onSendChildToSect = { _, _ -> },
                                    onSparDuel = {}
                                )
                                ROUTE_CULTIVATION -> CultivationScreen(
                                    character = sampleChar,
                                    allTechniques = contentRepo.getTechniques(),
                                    cultivationEngine = cultivationEngine,
                                    activeBreakthroughResult = null,
                                    onAttemptBreakthrough = {},
                                    onDismissBreakthroughResult = {},
                                    onTreatDeviation = {},
                                    onLearnTechnique = {}
                                )
                                ROUTE_PROFILE -> ProfileScreen(
                                    character = sampleChar,
                                    gossipList = emptyList(),
                                    allTechniques = contentRepo.getTechniques(),
                                    savedCharacters = listOf(sampleChar),
                                    onCounterGossipPublic = {},
                                    onCounterGossipBribe = {},
                                    onBack = { currentRoute = ROUTE_LIFE }
                                )
                            }
                        }
                    }

                    if (showMoreSheet) {
                        WuxiaMoreOverflowSheet(
                            language = AppLanguage.ENGLISH,
                            onOpenSaveSlots = { showMoreSheet = false },
                            onOpenLegacyHall = { showMoreSheet = false },
                            onOpenSettings = { showMoreSheet = false },
                            onOpenMainMenu = { showMoreSheet = false },
                            onOpenStyleGuide = { showMoreSheet = false },
                            onDismiss = { showMoreSheet = false }
                        )
                    }
                }
            }
        }

        val topBarHeight = composeRule.onNodeWithTag("slim_top_bar").getUnclippedBoundsInRoot().height
        val bottomBarHeight = composeRule.onNodeWithTag("wuxia_bottom_bar").getUnclippedBoundsInRoot().height
        assertTrue("Top bar height $topBarHeight exceeded 56dp", topBarHeight.value <= 56.5f)
        assertTrue("Bottom bar height $bottomBarHeight exceeded 64dp", bottomBarHeight.value <= 64.5f)

        val screens = listOf(
            ROUTE_LIFE to "life_feed_list",
            ROUTE_ACTIVITIES to "activities_content_list",
            ROUTE_PEOPLE to "people_list",
            ROUTE_CULTIVATION to "cultivation_content_list",
            ROUTE_PROFILE to "profile_content_pane"
        )

        screens.forEach { (route, contentTag) ->
            currentRoute = route
            composeRule.waitForIdle()
            val containerBounds = composeRule.onNodeWithTag("in_game_main_content").getUnclippedBoundsInRoot()
            val contentBounds = composeRule.onNodeWithTag(contentTag).getUnclippedBoundsInRoot()
            val pct = (containerBounds.height.value / 640f) * 100f
            val innerPct = (contentBounds.height.value / 640f) * 100f
            println("LAYOUT_AUDIT|$route|top=${topBarHeight.value}dp|bottom=${bottomBarHeight.value}dp|mainContainer=${containerBounds.height.value}dp(${pct.toInt()}%)|scrollViewport=${contentBounds.height.value}dp(${innerPct.toInt()}%)")
            assertTrue("$route main content ${containerBounds.height} < 352dp (55%)", containerBounds.height.value >= 352f)
            assertTrue("$route scroll viewport ${contentBounds.height} <= 0", contentBounds.height.value > 250f)
        }

        // Scroll hide/show on LifeScreen
        currentRoute = ROUTE_LIFE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("life_feed_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertTrue("Expected top bar to hide on scroll down", !showTopBar)
        composeRule.onNodeWithTag("life_feed_list").performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertTrue("Expected top bar to reappear on scroll up", showTopBar)

        // Tap slim top bar -> ProfileScreen
        composeRule.onNodeWithTag("slim_top_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_content_pane").assertIsDisplayed()
        currentRoute = ROUTE_LIFE
        composeRule.waitForIdle()

        // Tap More -> WuxiaMoreOverflowSheet
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_overflow_sheet").assertIsDisplayed()
        showMoreSheet = false
        composeRule.waitForIdle()

        // LifeScreen bottom AP/Age dock visible
        currentRoute = ROUTE_LIFE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bottom_center_age_ap_dock").assertIsDisplayed()

        // Activities progressive disclosure: primary & secondary filters + tap first row -> BottomSheet
        currentRoute = ROUTE_ACTIVITIES
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activities_category_row").assertIsDisplayed()
        composeRule.onNodeWithTag("activities_daily_subfilter_row").assertIsDisplayed()
        assertTrue("Expected enriched activities >= 32", contentRepo.getActivities().size >= 32)
        assertTrue("Expected enriched events >= 66", contentRepo.getEvents().size >= 66)
        val firstActId = contentRepo.getActivities().first().id
        composeRule.onNodeWithTag("activity_item_$firstActId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activity_detail_sheet").assertIsDisplayed()

        // Tap merged Regions & Exploration tab -> displays regions_exploration_list
        composeRule.onNodeWithTag("activities_subtab_exploration").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("regions_exploration_list").assertIsDisplayed()

        // Tap Profile -> tap trait/talent chip -> opens talent_detail_dialog
        currentRoute = ROUTE_PROFILE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_trait_chip_brave").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("talent_detail_dialog").assertIsDisplayed()

        // People progressive disclosure: quick mode row + Actions menu + NPC BottomSheet with intent groups
        currentRoute = ROUTE_PEOPLE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("people_mode_row").assertIsDisplayed()
        composeRule.onNodeWithTag("people_actions_button").assertIsDisplayed()
        composeRule.onNodeWithTag("npc_card_npc_master").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("npc_detail_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("intent_chip_ROMANTIC").assertIsDisplayed()
        composeRule.onNodeWithTag("intent_chip_HOSTILE").assertIsDisplayed()
    }

    @Test
    fun `event dialog is full screen with choices capped at 40 percent and collapsible requirements`() {
        val sampleEvent = GameEvent(
            id = "evt_audit",
            category = "ADVENTURE",
            titleEn = "Fog on Emerald Ridge",
            titleAr = "ضباب فوق القمة الزمردية",
            titleZh = "翠岭迷雾",
            descriptionEn = "A Jade Pavilion courier collapses near the mountain shrine with a sealed scroll clutched to his chest. Footsteps echo from the bamboo thicket below.",
            descriptionAr = "يسقط رسول من جناح اليشم قرب المزار الجبلي ممسكاً بلفافة مختومة.",
            descriptionZh = "翡翠阁信使倒在山神庙前，怀中紧护密卷，竹林下传来急促脚步声。",
            minAge = 10,
            maxAge = 80,
            choices = listOf(
                EventChoice(
                    textEn = "Aid the courier and inspect the seal",
                    textAr = "مساعدة الرسول",
                    textZh = "救助信使并查验密印",
                    minQi = 20,
                    minSmarts = 40,
                    chance = 0.85,
                    successConsequences = EventConsequences(reputation = 6)
                ),
                EventChoice(
                    textEn = "Slip quietly into the mist",
                    textAr = "التسلل بصمت",
                    textZh = "隐入山雾悄然离去",
                    chance = 1.0
                )
            )
        )

        composeRule.setContent {
            WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                EventDialog(
                    event = sampleEvent,
                    character = sampleChar,
                    eventEngine = eventEngine,
                    onSelectChoice = {}
                )
            }
        }

        val fullBounds = composeRule.onNodeWithTag("event_full_screen").getUnclippedBoundsInRoot()
        val choicesBounds = composeRule.onNodeWithTag("event_choices_pane").getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("event_description_pane").assertIsDisplayed()
        println("LAYOUT_AUDIT|event_full_screen=${fullBounds.width.value}x${fullBounds.height.value}dp|choicesPane=${choicesBounds.height.value}dp")
        assertTrue("EventDialog choices pane ${choicesBounds.height} exceeded 40% of 640dp (256dp)", choicesBounds.height.value <= 257f)

        // Requirements collapsed initially; expand on tap
        composeRule.onAllNodesWithTag("choice_requirements_toggle").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("choice_requirements_expanded").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun `narrow 320dp width renders Life, SaveSlots, and Settings without clipping`() {
        var mode by mutableStateOf(0)

        composeRule.setContent {
            WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                when (mode) {
                    0 -> Scaffold(
                        containerColor = WuxiaTheme.colors.base,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = { SlimCharacterTopBar(sampleChar, canBreakthrough = true, onTapExpand = {}) },
                        bottomBar = { WuxiaSlimBottomBar(PRIMARY_NAV_TABS, ROUTE_LIFE, false, AppLanguage.ENGLISH, {}, {}) }
                    ) { pad ->
                        Box(Modifier.fillMaxSize().padding(pad)) {
                            LifeScreen(sampleChar, contentRepo.getSects().firstOrNull(), false, null, {}, {}, {})
                        }
                    }
                    1 -> SaveSlotsScreen(
                        saveSlots = emptyList(),
                        savedCharactersMap = emptyMap(),
                        slotPlaytimeSeconds = emptyMap(),
                        activeCharacterId = null,
                        onLoadSlot = {},
                        onDeleteSlot = { _, _ -> },
                        onStartNewInSlot = {},
                        onBack = {}
                    )
                    else -> SettingsScreen(
                        preferences = UserPreferences(),
                        hasActiveCharacter = true,
                        onLanguageChange = {},
                        onTextScaleChange = {},
                        onDyslexiaFontChange = {},
                        onReducedMotionChange = {},
                        onHapticsChange = {},
                        onMasterVolumeChange = {},
                        onSoundVolumeChange = {},
                        onMusicVolumeChange = {},
                        onTypewriterSpeedChange = {},
                        onAutoAdvanceDefaultChange = {},
                        onArabicNumeralsChange = {},
                        onColorblindModeChange = {},
                        onRomanceIntensityChange = {},
                        onViolenceIntensityChange = {},
                        onSaveNow = {},
                        onOpenSaveSlots = {},
                        onRequestExportJson = {},
                        onImportJson = { _, _ -> },
                        onReplayOnboarding = {},
                        onResetAllData = {},
                        onBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("wuxia_bottom_bar").assertIsDisplayed()
        assertTrue(composeRule.onNodeWithTag("slim_top_bar").getUnclippedBoundsInRoot().width.value <= 320.5f)

        mode = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_slots_new_life").assertIsDisplayed()

        mode = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
    }

    @Test
    fun `200 percent font scale renders SlimTopBar, BottomBar, and People cleanly`() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, 2.0f)) {
                WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                    Scaffold(
                        containerColor = WuxiaTheme.colors.base,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = { SlimCharacterTopBar(sampleChar, canBreakthrough = false, onTapExpand = {}) },
                        bottomBar = { WuxiaSlimBottomBar(PRIMARY_NAV_TABS, ROUTE_PEOPLE, false, AppLanguage.ENGLISH, {}, {}) }
                    ) { pad ->
                        Box(Modifier.fillMaxSize().padding(pad).testTag("in_game_main_content")) {
                            PeopleScreen(
                                character = sampleChar,
                                sects = contentRepo.getSects(),
                                onInteract = { _, _ -> },
                                onProposeMarriage = {},
                                onHaveChild = {},
                                onSendChildToSect = { _, _ -> },
                                onSparDuel = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("wuxia_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("people_list").assertIsDisplayed()
        assertTrue(composeRule.onNodeWithTag("slim_top_bar").getUnclippedBoundsInRoot().height.value <= 56.5f)
        assertTrue(composeRule.onNodeWithTag("wuxia_bottom_bar").getUnclippedBoundsInRoot().height.value <= 64.5f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
    fun `landscape 640x360 renders Cultivation and EventDialog cleanly`() {
        var showEvent by mutableStateOf(false)
        val sampleEvent = GameEvent(
            id = "evt_land",
            category = "ADVENTURE",
            titleEn = "Mountain Bridge",
            titleAr = "جسر الجبل",
            titleZh = "山桥遇险",
            descriptionEn = "Rival sect disciples block the narrow stone bridge.",
            descriptionAr = "تلاميذ طائفة منافسة يقطعون الجسر الحجري الضيق.",
            descriptionZh = "敌对门派弟子拦住了窄窄的石桥。",
            minAge = 10,
            maxAge = 80,
            choices = listOf(EventChoice("Step forward", "تقدم", "向前一步", chance = 0.9))
        )

        composeRule.setContent {
            WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                if (!showEvent) {
                    CultivationScreen(
                        character = sampleChar,
                        allTechniques = contentRepo.getTechniques(),
                        cultivationEngine = cultivationEngine,
                        activeBreakthroughResult = null,
                        onAttemptBreakthrough = {},
                        onDismissBreakthroughResult = {},
                        onTreatDeviation = {},
                        onLearnTechnique = {}
                    )
                } else {
                    EventDialog(
                        event = sampleEvent,
                        character = sampleChar,
                        eventEngine = eventEngine,
                        onSelectChoice = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("cultivation_tabs_row").assertIsDisplayed()

        showEvent = true
        composeRule.waitForIdle()
        val choicesBounds = composeRule.onNodeWithTag("event_choices_pane").getUnclippedBoundsInRoot()
        assertTrue("Landscape choices ${choicesBounds.height} exceeded 40% of 360dp (144dp)", choicesBounds.height.value <= 145f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h700dp-xxhdpi")
    fun `tablet 900x700 renders two-pane layouts across Activities, People, and Cultivation`() {
        var tab by mutableStateOf(0)
        composeRule.setContent {
            WuxiaLifeTheme(language = AppLanguage.ENGLISH, reducedMotion = true) {
                when (tab) {
                    0 -> ActivitiesScreen(
                        character = sampleChar,
                        activities = contentRepo.getActivities(),
                        regions = contentRepo.getRegions(),
                        sects = contentRepo.getSects(),
                        techniques = contentRepo.getTechniques(),
                        onExecuteActivity = {},
                        onTravelRegion = { _, _ -> },
                        onJoinSect = {},
                        onLearnTechnique = {}
                    )
                    1 -> PeopleScreen(
                        character = sampleChar,
                        sects = contentRepo.getSects(),
                        onInteract = { _, _ -> },
                        onProposeMarriage = {},
                        onHaveChild = {},
                        onSendChildToSect = { _, _ -> },
                        onSparDuel = {}
                    )
                    else -> CultivationScreen(
                        character = sampleChar,
                        allTechniques = contentRepo.getTechniques(),
                        cultivationEngine = cultivationEngine,
                        activeBreakthroughResult = null,
                        onAttemptBreakthrough = {},
                        onDismissBreakthroughResult = {},
                        onTreatDeviation = {},
                        onLearnTechnique = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("activities_content_list").assertIsDisplayed()
        composeRule.onNodeWithTag("activities_detail_pane").assertIsDisplayed()

        tab = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("people_list").assertIsDisplayed()
        composeRule.onNodeWithTag("npc_card_npc_master").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("npc_detail_inspector").assertIsDisplayed()

        tab = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cultivation_tabs_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cultivation_detail_pane").assertIsDisplayed()
    }
}
