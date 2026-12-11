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
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.TechniqueInfo
import com.example.domain.engine.CultivationEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.BreakthroughRitualPage
import com.example.ui.components.CultivationOrb
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.MeridianBodySilhouette
import com.example.ui.components.MountainPathLadder
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.TechniquesComboGrid
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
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

    val subTabs = listOf(
        when (lang) {
            AppLanguage.ARABIC -> "مسار القمم"
            AppLanguage.ENGLISH -> "Realm Path"
            AppLanguage.CHINESE -> "问道山阶"
        },
        when (lang) {
            AppLanguage.ARABIC -> "التقنيات"
            AppLanguage.ENGLISH -> "Techniques"
            AppLanguage.CHINESE -> "武学招式"
        },
        when (lang) {
            AppLanguage.ARABIC -> "المسارات"
            AppLanguage.ENGLISH -> "Meridians"
            AppLanguage.CHINESE -> "经脉穴位"
        }
    )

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
                            RealmAuraPill(realm = c.realm, label = c.displayName(lang))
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

                    val blocker = cultivationEngine.breakthroughBlocker(character)
                    if (!canBreakthrough && blocker != null && blocker != "DEV") {
                        val blockerRes = when (blocker) {
                            "PILL" -> R.string.breakthrough_need_pill
                            "STAT_QI" -> R.string.breakthrough_need_stat_qi
                            "MAX" -> R.string.breakthrough_max_realm
                            else -> R.string.breakthrough_need_qi
                        }
                        Text(
                            text = stringResource(blockerRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold
                        )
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
                0 -> MountainPathLadder(
                    currentRealm = c.realm,
                    currentStage = c.stage,
                    currentRank = c.rank
                )
                1 -> {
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
                else -> MeridianBodySilhouette(
                    cultivation = c,
                    wealth = character.stats.wealth,
                    onTreatDeviation = onTreatDeviation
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
