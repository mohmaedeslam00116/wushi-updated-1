package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.BodyTemperingMethod
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.CultivationMethodSpec
import com.example.data.model.CultivationZoneId
import com.example.data.model.SoulRealm
import com.example.data.model.TechniqueInfo
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.DantianAndSoulEngine
import com.example.domain.engine.GameEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.BodyTemperingAndGatesSection
import com.example.ui.components.BreakthroughRitualPage
import com.example.ui.components.CultivationManualsSection
import com.example.ui.components.CultivationMethodsSection
import com.example.ui.components.CultivationOrb
import com.example.ui.components.DantianVisualCard
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.MeridianBodySilhouette
import com.example.ui.components.MeridianStageCard
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.SpecialPhysiqueCard
import com.example.ui.components.SpiritualRootDetailCard
import com.example.ui.components.TechniquesComboGrid
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber

@Composable
fun CultivationScreen(
    character: Character,
    allTechniques: List<TechniqueInfo>,
    cultivationEngine: CultivationEngine,
    activeBreakthroughResult: BreakthroughResult?,
    onAttemptBreakthrough: () -> Unit,
    onDismissBreakthroughResult: () -> Unit,
    onTreatDeviation: () -> Unit,
    onLearnTechnique: (TechniqueInfo) -> Unit,
    onRitualOpenChange: (Boolean) -> Unit = {},
    onOpenDantian: () -> Unit = {},
    onCultivateDantian: () -> Unit = {},
    onPurifyDantian: () -> Unit = {},
    onExploreZone: (CultivationZoneId) -> Unit = {},
    onTrainSoul: () -> Unit = {},
    onSplitSoulFragment: () -> Unit = {},
    onRecallSoulFragment: (String) -> Unit = {},
    onSetSoulDomain: (String) -> Unit = {},
    onArchiveSoulMemory: () -> Unit = {},
    onAdvanceMeridian: () -> Unit = {},
    onCraftSpecialRoot: (String) -> Unit = {},
    allManuals: List<CultivationManualInfo> = CultivationManualCatalog.all,
    totalPower: Int = 0,
    onLearnManual: (CultivationManualInfo) -> Unit = {},
    onEquipManual: (String?) -> Unit = {},
    onPracticeMethod: (CultivationMethodSpec) -> Unit = {},
    onTemperBody: (BodyTemperingMethod) -> Unit = {},
    onOpenBodyGate: (Int, String?) -> Unit = { _, _ -> },
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()

    var subSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Path, 1 = Techniques, 2 = Meridians
    var showBreakthroughRitual by rememberSaveable { mutableStateOf(false) }

    val openRitual: (Boolean) -> Unit = { open ->
        showBreakthroughRitual = open
        onRitualOpenChange(open)
    }

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري موازنة الدانتيان والمسارات..."
                AppLanguage.ENGLISH -> "Harmonizing Dantian and Qi meridians..."
                AppLanguage.CHINESE -> "正在调息运功、感知丹田..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = stringResource(R.string.tab_cultivation),
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    if (showBreakthroughRitual) {
        BreakthroughRitualPage(
            character = character,
            cultivationEngine = cultivationEngine,
            activeResult = activeBreakthroughResult,
            onAttemptBreakthrough = onAttemptBreakthrough,
            onDismissResult = onDismissBreakthroughResult,
            onTreatDeviation = onTreatDeviation,
            onBack = { openRitual(false) },
            modifier = modifier
        )
        return
    }

    val c = character.cultivation
    val realmAura = c.realm.auraColor()
    val canBreakthrough = cultivationEngine.canAttemptBreakthrough(character)
    val effectivePower = androidx.compose.runtime.remember(totalPower, character, allTechniques, allManuals) {
        if (totalPower > 0) totalPower else GameEngine().calculateTotalPower(character, allTechniques, allManuals)
    }

    val subTabs = listOf(
        when (lang) {
            AppLanguage.ARABIC -> "المسارات وطرق الزراعة"
            AppLanguage.ENGLISH -> "Paths & Methods"
            AppLanguage.CHINESE -> "经脉与修炼"
        },
        when (lang) {
            AppLanguage.ARABIC -> "دلائل الزراعة (٧٢)"
            AppLanguage.ENGLISH -> "Cultivation Manuals (72)"
            AppLanguage.CHINESE -> "修炼功法 (72)"
        },
        when (lang) {
            AppLanguage.ARABIC -> "صقل الجسد والبوابات (١٢)"
            AppLanguage.ENGLISH -> "Body & Gates (12)"
            AppLanguage.CHINESE -> "炼体十二门"
        },
        when (lang) {
            AppLanguage.ARABIC -> "التقنيات القتالية (١٢٠)"
            AppLanguage.ENGLISH -> "Combat Techs (120)"
            AppLanguage.CHINESE -> "战斗武学 (120)"
        },
        when (lang) {
            AppLanguage.ARABIC -> "الروح (١٢)"
            AppLanguage.ENGLISH -> "Soul (12)"
            AppLanguage.CHINESE -> "神魂十二境"
        }
    )
    if (subSection >= subTabs.size) subSection = 0

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("cultivation_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideTwoPane = maxWidth >= 840.dp
        val isCompactWidth = maxWidth < 360.dp
        val orbSize = if (isCompactWidth) 68.dp else 82.dp

        val heroCard: @Composable () -> Unit = {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = realmAura.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CultivationOrb(
                            realm = c.realm,
                            progressPercent = c.progress,
                            qiCurrent = c.qiCurrent,
                            qiPool = c.qiPool,
                            isBreakthroughReady = canBreakthrough,
                            size = orbSize
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RealmAuraPill(realm = c.realm, label = c.displayName(lang))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.elevated,
                                    border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("cultivation_total_power_pill")
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "إجمالي القوة ${formatNumber(effectivePower, arabicNumerals)}"
                                        } else {
                                            "Power ${formatNumber(effectivePower, arabicNumerals)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> c.dao.labelAr
                                    AppLanguage.ENGLISH -> c.dao.labelEn
                                    AppLanguage.CHINESE -> c.dao.labelZh
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val qiLabel = when (lang) {
                                AppLanguage.ARABIC -> "التشي ${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(c.qiPool, arabicNumerals)} · ${formatNumber(c.progress, arabicNumerals)}%"
                                AppLanguage.ENGLISH -> "Qi ${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(c.qiPool, arabicNumerals)} · ${formatNumber(c.progress, arabicNumerals)}%"
                                AppLanguage.CHINESE -> "真气 ${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(c.qiPool, arabicNumerals)} · ${formatNumber(c.progress, arabicNumerals)}%"
                            }
                            Text(
                                text = qiLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.positiveText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    WuxiaButton(
                        onClick = { openRitual(true) },
                        text = when (lang) {
                            AppLanguage.ARABIC -> "دخول حجرة الاختراق"
                            AppLanguage.ENGLISH -> "Breakthrough Ritual"
                            AppLanguage.CHINESE -> "破境闭关室"
                        },
                        icon = Icons.Default.AutoAwesome,
                        variant = if (canBreakthrough) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_breakthrough_ritual_button")
                    )
                }
            }
        }

        val tabsRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("cultivation_tabs_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subTabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subSection == idx,
                        onClick = {
                            feedback.tapTick()
                            subSection = idx
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cultivation_subtab_$idx"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = subSection == idx,
                            borderColor = palette.hairline,
                            selectedBorderColor = palette.accentGold.copy(alpha = 0.55f),
                            borderWidth = 0.5.dp,
                            selectedBorderWidth = 0.5.dp
                        )
                    )
                }
            }
        }

        val activeSectionContent: @Composable () -> Unit = {
            when (subSection) {
                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CultivationMethodsSection(
                        character = character,
                        onPracticeMethod = onPracticeMethod
                    )
                    DantianVisualCard(
                        character = character,
                        onCultivateDantian = onCultivateDantian,
                        onPurifyDantian = onPurifyDantian,
                        onOpenDantian = onOpenDantian
                    )
                    SpiritualRootDetailCard(character = character)
                    MeridianStageCard(
                        character = character,
                        onAdvanceMeridian = onAdvanceMeridian
                    )
                    MeridianBodySilhouette(
                        cultivation = c,
                        wealth = character.stats.wealth,
                        onTreatDeviation = onTreatDeviation
                    )
                    SpecialPhysiqueCard(character = character)
                }
                1 -> CultivationManualsSection(
                    character = character,
                    allManuals = allManuals,
                    cultivationEngine = cultivationEngine,
                    onLearnManual = onLearnManual,
                    onEquipManual = onEquipManual
                )
                2 -> BodyTemperingAndGatesSection(
                    character = character,
                    onTemperBody = onTemperBody,
                    onOpenBodyGate = onOpenBodyGate
                )
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FragmentedManualsSection(
                            character = character,
                            lang = lang,
                            arabicNumerals = arabicNumerals
                        )
                        if (allTechniques.isEmpty()) {
                            EmptyState(
                                title = stringResource(R.string.profile_techniques),
                                message = when (lang) {
                                    AppLanguage.ARABIC -> "لم تُفتح أي لفائف تقنية بعد."
                                    AppLanguage.ENGLISH -> "No martial techniques cataloged yet."
                                    AppLanguage.CHINESE -> "暂未收录任何武学招式。"
                                },
                                sealChar = "诀"
                            )
                        } else {
                            TechniquesComboGrid(
                                character = character,
                                allTechniques = allTechniques,
                                onLearnTechnique = onLearnTechnique
                            )
                        }
                    }
                }
                else -> SoulCultivationSection(
                    character = character,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    onTrainSoul = onTrainSoul,
                    onSplitSoulFragment = onSplitSoulFragment,
                    onRecallSoulFragment = onRecallSoulFragment,
                    onSetSoulDomain = onSetSoulDomain,
                    onArchiveSoulMemory = onArchiveSoulMemory
                )
            }
        }

        if (isWideTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tab_cultivation),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    heroCard()
                    tabsRow()
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                        .testTag("cultivation_detail_pane"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "cultivation_section_$subSection") {
                        activeSectionContent()
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp)
                    .testTag("cultivation_content_list"),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "cultivation_hero_orb") {
                    heroCard()
                }
                item(key = "cultivation_subtabs") {
                    tabsRow()
                }
                item(key = "cultivation_section_$subSection") {
                    activeSectionContent()
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun FragmentedManualsSection(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean
) {
    val palette = WuxiaTheme.colors
    val manuals = character.expansion.manualFragments
    val rootLabel = when (lang) {
        AppLanguage.ARABIC -> character.expansion.dantian.rootType.labelAr
        AppLanguage.ENGLISH -> character.expansion.dantian.rootType.labelEn
        AppLanguage.CHINESE -> character.expansion.dantian.rootType.labelZh
    }

    WuxiaSurfaceCard(
        elevated = false,
        borderColor = palette.accentGold.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "المخطوطات المجزأة وتوافق الجذر"
                        AppLanguage.ENGLISH -> "Fragmented Manuals & Root Match"
                        AppLanguage.CHINESE -> "残卷典籍与灵根契合"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.elevated,
                    border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = rootLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (manuals.isEmpty()) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا توجد أجزاء مخطوطات مكتشفة بعد — استكشف الكهوف والقصص والمناطق لجمع الأجزاء (١/٤ ← ٤/٤) دون حصول تلقائي عند الاختراق."
                        AppLanguage.ENGLISH -> "No manual fragments gathered yet. Explore story paths and cultivation zones to assemble parts (1/4 → 4/4); techniques are never auto-granted on breakthrough."
                        AppLanguage.CHINESE -> "尚未收集到残卷碎片。探索剧情与秘境收集残页（1/4→4/4），突破不再自动赠予功法。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                manuals.forEach { manual ->
                    val title = when (lang) {
                        AppLanguage.ARABIC -> manual.nameAr
                        AppLanguage.ENGLISH -> manual.nameEn
                        AppLanguage.CHINESE -> manual.nameZh
                    }
                    val rarityStr = when (lang) {
                        AppLanguage.ARABIC -> "${manual.rarity.labelAr} (${manual.subTier.labelAr})"
                        AppLanguage.ENGLISH -> "${manual.rarity.labelEn} (${manual.subTier.labelEn})"
                        AppLanguage.CHINESE -> "${manual.rarity.labelZh}·${manual.subTier.labelZh}"
                    }
                    val partsDone = formatNumber(manual.collectedParts.size, arabicNumerals)
                    val partsTotal = formatNumber(manual.totalParts, arabicNumerals)
                    val ratio = (manual.collectedParts.size.toFloat() / manual.totalParts.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.5.dp, if (manual.isCompleted) palette.positiveText.copy(alpha = 0.6f) else palette.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_fragment_${manual.manualId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (manual.isCompleted) {
                                        when (lang) {
                                            AppLanguage.ARABIC -> "مكتملة ($partsDone/$partsTotal)"
                                            AppLanguage.ENGLISH -> "Complete ($partsDone/$partsTotal)"
                                            AppLanguage.CHINESE -> "已补全 ($partsDone/$partsTotal)"
                                        }
                                    } else {
                                        "$partsDone/$partsTotal"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (manual.isCompleted) palette.positiveText else palette.accentGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = rarityStr + if (manual.isDemonic) {
                                    if (lang == AppLanguage.ARABIC) " · شيطانية (قد تزيد الشوائب)" else " · Demonic (adds impurities)"
                                } else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (manual.isDemonic) palette.dangerText else palette.textTertiary
                            )
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (manual.isCompleted) palette.positiveText else palette.accentGold,
                                trackColor = palette.surface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoulCultivationSection(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onTrainSoul: () -> Unit,
    onSplitSoulFragment: () -> Unit,
    onRecallSoulFragment: (String) -> Unit,
    onSetSoulDomain: (String) -> Unit,
    onArchiveSoulMemory: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val feedback = rememberWuxiaFeedback()
    val soul = character.expansion.soul
    val realm = soul.soulRealm
    val realmTitle = when (lang) {
        AppLanguage.ARABIC -> realm.labelAr
        AppLanguage.ENGLISH -> realm.labelEn
        AppLanguage.CHINESE -> realm.labelZh
    }
    val rankStr = formatNumber(soul.rank, arabicNumerals)
    val maxRankStr = formatNumber(12, arabicNumerals)
    val energyStr = "${formatNumber(soul.soulEnergy, arabicNumerals)}/${formatNumber(soul.maxSoulEnergy, arabicNumerals)}"
    val integrityStr = "${formatNumber(soul.integrity, arabicNumerals)}%"
    val oddsPct = formatNumber((DantianAndSoulEngine().calculateReincarnationChance(character) * 100).toInt(), arabicNumerals)

    val domainOptions = listOf(
        "SWORD" to (if (lang == AppLanguage.ARABIC) "السيف" else "Sword"),
        "ILLUSION" to (if (lang == AppLanguage.ARABIC) "الوهم" else "Illusion"),
        "SUPPRESSION" to (if (lang == AppLanguage.ARABIC) "الضغط" else "Suppression"),
        "MEMORY" to (if (lang == AppLanguage.ARABIC) "الذاكرة" else "Memory")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WuxiaSurfaceCard(
            elevated = true,
            borderColor = Color(0xFF9067C6).copy(alpha = 0.65f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = Color(0xFFB388EB)
                        )
                        Column {
                            Text(
                                text = "$realmTitle ($rankStr/$maxRankStr)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = if (lang == AppLanguage.ARABIC) realm.descAr else realm.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { (soul.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFB388EB),
                    trackColor = palette.elevated
                )

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "طاقة الروح: $energyStr · التماسك: $integrityStr · الدفاع الروحي: ${formatNumber(soul.soulDefense, arabicNumerals)} · فرصة التناسخ: $oddsPct%"
                        AppLanguage.ENGLISH -> "Soul Energy: $energyStr · Integrity: $integrityStr · Soul Defense: ${formatNumber(soul.soulDefense, arabicNumerals)} · Rebirth Odds: $oddsPct%"
                        AppLanguage.CHINESE -> "魂力：$energyStr · 完整度：$integrityStr · 魂防：${formatNumber(soul.soulDefense, arabicNumerals)} · 转生概率：$oddsPct%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )

                if (soul.rank in 1..4) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "المراتب ١–٤ مخصّصة للدفاع ضد الهجمات الروحية ولا تمنح التناسخ بعد الموت (يبدأ من المرتبة ٥)."
                        } else {
                            "Ranks 1-4 defend against soul strikes only; reincarnation unlocks starting at Rank 5."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warningText
                    )
                }

                val hasGreenAp = character.expansion.actionPoints.greenRemaining > 0
                WuxiaButton(
                    onClick = {
                        feedback.tapTick()
                        onTrainSoul()
                    },
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تأمل وصقل الروح (١ نقطة خضراء)"
                        AppLanguage.ENGLISH -> "Cultivate Soul (1 Green AP)"
                        AppLanguage.CHINESE -> "修炼神魂 (1日常绿点)"
                    },
                    enabled = hasGreenAp,
                    showDisabledSeal = !hasGreenAp,
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("train_soul_button")
                )
            }
        }

        // Soul Split & Fragments (strictly bounded)
        WuxiaSurfaceCard(
            elevated = false,
            borderColor = palette.hairline,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "فنون الروح: الشظايا (${formatNumber(soul.activeFragments.size, arabicNumerals)}) وأرشيف الذاكرة"
                    } else {
                        "Soul Arts: Fragments (${formatNumber(soul.activeFragments.size, arabicNumerals)}) & Memory Archive"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accentGold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WuxiaButton(
                        onClick = onSplitSoulFragment,
                        text = if (lang == AppLanguage.ARABIC) "فصل شظية (رتبة ٤+)" else "Split Shard (R4+)",
                        enabled = soul.rank >= 4 && soul.soulEnergy >= 25,
                        showDisabledSeal = !(soul.rank >= 4 && soul.soulEnergy >= 25),
                        variant = WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("split_soul_button")
                    )
                    WuxiaButton(
                        onClick = onArchiveSoulMemory,
                        text = if (lang == AppLanguage.ARABIC) "أرشفة ذكرى (رتبة ٥+)" else "Archive Memory (R5+)",
                        enabled = soul.rank >= 5,
                        showDisabledSeal = soul.rank < 5,
                        variant = WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("archive_soul_memory_button")
                    )
                }

                soul.activeFragments.forEach { frag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.5.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${frag.tier}: ${if (lang == AppLanguage.ARABIC) frag.purposeAr else frag.purposeEn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) {
                                        "استهلاك يومي: ${frag.energyDrainPerDay} · مدى: ${frag.distanceLimit}"
                                    } else {
                                        "Daily drain: ${frag.energyDrainPerDay} · Range: ${frag.distanceLimit}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            WuxiaButton(
                                onClick = { onRecallSoulFragment(frag.id) },
                                text = if (lang == AppLanguage.ARABIC) "استرجاع" else "Recall",
                                variant = WuxiaButtonVariant.Secondary,
                                modifier = Modifier.testTag("recall_fragment_${frag.id}")
                            )
                        }
                    }
                }

                if (soul.rank >= 8) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "تخصص المجال الروحي:" else "Soul Domain Specialty:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        domainOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = soul.domainSpecialty == key,
                                onClick = { onSetSoulDomain(key) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF7B4FBF),
                                    selectedLabelColor = RicePaper,
                                    containerColor = palette.elevated,
                                    labelColor = palette.textSecondary
                                )
                            )
                        }
                    }
                }

                if (soul.memoryArchive.isNotEmpty()) {
                    CloudDivider()
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "الذكريات المحفوظة عبر التناسخ:" else "Archived Soul Memories:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentGold
                    )
                    soul.memoryArchive.takeLast(4).forEach { mem ->
                        Text(
                            text = "• $mem",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

