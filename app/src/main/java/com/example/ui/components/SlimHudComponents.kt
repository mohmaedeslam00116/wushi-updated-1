package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.ReputationTier
import com.example.data.model.SectInfo
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.components.decor.YinYangKarmaBar
import com.example.ui.navigation.ROUTE_ACTIVITIES
import com.example.ui.navigation.ROUTE_PEOPLE
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber

/**
 * Slim 56dp max top bar consolidating character name, age, realm seal, and 4 mini stat rings
 * (Qi, Health, Smarts, Looks). Tapping anywhere opens the FullCharacterStatsSheet.
 */
@Composable
fun SlimCharacterTopBar(
    character: Character,
    canBreakthrough: Boolean,
    onTapExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val realmAura = character.cultivation.realm.auraColor()
    val realmSealChar = character.cultivation.realm.labelZh.take(1).ifEmpty { "武" }
    val interactionSource = remember { MutableInteractionSource() }

    val expandHint = when (lang) {
        AppLanguage.ARABIC -> "افتح لوحة الخصائص الكاملة"
        AppLanguage.ENGLISH -> "Tap to expand full character stats"
        AppLanguage.CHINESE -> "点击展开完整人物属性"
    }

    Surface(
        color = palette.surface,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val fontScale = LocalDensity.current.fontScale
                val tight = maxWidth < 340.dp || fontScale > 1.45f
                val ringSize = if (tight) 22.dp else 26.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 56.dp)
                        .wuxiaPressFeedback(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = expandHint
                        ) {
                            feedback.scrollOpen()
                            onTapExpand()
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${character.name}, ${formatNumber(character.currentAge, arabicNumerals)} — $expandHint"
                        }
                        .testTag("slim_top_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 8.dp)
                ) {
                    SealStamp(
                        text = realmSealChar,
                        size = if (tight) 24.dp else 28.dp,
                        rotationDeg = -5f
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (canBreakthrough) palette.cinnabar else realmAura.copy(alpha = 0.18f),
                                shadowElevation = 0.dp
                            ) {
                                Text(
                                    text = "${formatNumber(character.currentAge, arabicNumerals)}岁",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canBreakthrough) RicePaper else palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (tight) 4.dp else 6.dp)
                    ) {
                        MiniStatRing(
                            label = stringResource(R.string.stat_qi),
                            shortTag = if (lang == AppLanguage.CHINESE) "气" else "Q",
                            value = character.stats.qi,
                            color = semantic.qi,
                            size = ringSize
                        )
                        MiniStatRing(
                            label = stringResource(R.string.stat_health),
                            shortTag = if (lang == AppLanguage.CHINESE) "血" else "H",
                            value = character.stats.health,
                            color = semantic.dangerText,
                            size = ringSize
                        )
                        MiniStatRing(
                            label = stringResource(R.string.stat_smarts),
                            shortTag = if (lang == AppLanguage.CHINESE) "智" else "S",
                            value = character.stats.smarts,
                            color = semantic.warning,
                            size = ringSize
                        )
                        MiniStatRing(
                            label = stringResource(R.string.stat_looks),
                            shortTag = if (lang == AppLanguage.CHINESE) "貌" else "L",
                            value = character.stats.looks,
                            color = semantic.charm,
                            size = ringSize
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }
    }
}

@Composable
private fun MiniStatRing(
    label: String,
    shortTag: String,
    value: Int,
    color: Color,
    size: Dp
) {
    val palette = WuxiaTheme.colors
    val arabicNumerals = LocalArabicNumerals.current
    val clamped = value.coerceIn(0, 100)
    val trackColor = palette.hairline

    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = "$label ${formatNumber(clamped, arabicNumerals)}%" }
            .drawWithCache {
                val strokeWidth = 2.2.dp.toPx()
                val bgStroke = Stroke(width = strokeWidth)
                val fgStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val sweep = 360f * (clamped / 100f)
                onDrawBehind {
                    drawCircle(color = trackColor, style = bgStroke)
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = fgStroke
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = shortTag,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Full character header, 8 stats, karma, wealth, situation & breakthrough/deviation controls
 * disclosed inside a modal BottomSheet when tapping the slim 56dp top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCharacterStatsSheet(
    character: Character,
    sect: SectInfo?,
    canBreakthrough: Boolean,
    breakthroughBlocker: String?,
    onBreakthroughClick: () -> Unit,
    onTreatDeviationClick: () -> Unit,
    onNavigateTab: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val sectLabel = sect?.let { "${it.name(lang)} · ${it.rankLabel(character.sectRankIndex, lang)}" }
    val repTier = ReputationTier.fromStats(character.stats.reputation, character.stats.karma)
    val repLabel = when (lang) {
        AppLanguage.ARABIC -> repTier.labelAr
        AppLanguage.ENGLISH -> repTier.labelEn
        AppLanguage.CHINESE -> repTier.labelZh
    }

    WuxiaBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("full_stats_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CharacterHeader(
                character = character,
                sectName = sectLabel,
                canBreakthrough = canBreakthrough,
                breakthroughBlocker = breakthroughBlocker,
                onBreakthroughClick = {
                    onDismiss()
                    onBreakthroughClick()
                },
                onTreatDeviationClick = {
                    onDismiss()
                    onTreatDeviationClick()
                },
                collapsed = false
            )

            WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_stats),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    StatBar(
                        label = stringResource(R.string.stat_qi),
                        value = character.stats.qi,
                        color = semantic.qi,
                        icon = Icons.Default.Bolt
                    )
                    StatBar(
                        label = stringResource(R.string.stat_health),
                        value = character.stats.health,
                        color = semantic.dangerText,
                        icon = Icons.Default.Favorite
                    )
                    StatBar(
                        label = stringResource(R.string.stat_smarts),
                        value = character.stats.smarts,
                        color = semantic.warning,
                        icon = Icons.Default.Psychology
                    )
                    StatBar(
                        label = stringResource(R.string.stat_looks),
                        value = character.stats.looks,
                        color = semantic.charm,
                        icon = Icons.Default.AutoAwesome
                    )
                    StatBar(
                        label = stringResource(R.string.stat_charisma),
                        value = character.stats.charisma,
                        color = palette.accentGold,
                        icon = Icons.Default.Star
                    )

                    CloudDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${stringResource(R.string.stat_wealth)}: ${formatNumber(character.stats.wealth, arabicNumerals)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${formatNumber(character.stats.reputation, arabicNumerals)} · $repLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    YinYangKarmaBar(karma = character.stats.karma)
                }
            }

            // Quick status / urgent action prompts
            if (character.stats.health < 35 || character.cultivation.deviation != QiDeviationSeverity.NONE || character.relationships.isEmpty()) {
                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (character.cultivation.deviation != QiDeviationSeverity.NONE) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.qi_deviation_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.dangerText
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WuxiaButton(
                                text = stringResource(R.string.tab_activities),
                                variant = WuxiaButtonVariant.Secondary,
                                onClick = {
                                    onDismiss()
                                    onNavigateTab(ROUTE_ACTIVITIES)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WuxiaButton(
                                text = stringResource(R.string.tab_people),
                                variant = WuxiaButtonVariant.Secondary,
                                onClick = {
                                    onDismiss()
                                    onNavigateTab(ROUTE_PEOPLE)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Overflow navigation sheet opened from the "More" tab in the 64dp bottom bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuxiaMoreOverflowSheet(
    language: AppLanguage,
    onOpenProfile: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenLegacyHall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onOpenStyleGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    WuxiaBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("more_overflow_sheet"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "المزيد"
                    AppLanguage.ENGLISH -> "More"
                    AppLanguage.CHINESE -> "更多"
                },
                style = MaterialTheme.typography.titleLarge,
                color = palette.accentGold,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .semantics { heading() }
            )
            CloudDivider()

            MoreSheetRow(
                title = stringResource(R.string.tab_profile),
                icon = Icons.Default.AccountCircle,
                tag = "more_profile",
                onClick = {
                    onDismiss()
                    onOpenProfile()
                }
            )
            MoreSheetRow(
                title = stringResource(R.string.load_saved_lives),
                icon = Icons.Default.FolderOpen,
                tag = "more_save_slots",
                onClick = {
                    onDismiss()
                    onOpenSaveSlots()
                }
            )
            MoreSheetRow(
                title = when (language) {
                    AppLanguage.ARABIC -> "قاعة الأنساب والإرث"
                    AppLanguage.ENGLISH -> "Legacy Hall"
                    AppLanguage.CHINESE -> "传承祖堂"
                },
                icon = Icons.Default.AccountTree,
                tag = "more_legacy_hall",
                onClick = {
                    onDismiss()
                    onOpenLegacyHall()
                }
            )
            MoreSheetRow(
                title = stringResource(R.string.profile_settings),
                icon = Icons.Default.Settings,
                tag = "more_settings",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
            MoreSheetRow(
                title = when (language) {
                    AppLanguage.ARABIC -> "القائمة الرئيسية"
                    AppLanguage.ENGLISH -> "Main Menu"
                    AppLanguage.CHINESE -> "主菜单"
                },
                icon = Icons.Default.Home,
                tag = "more_main_menu",
                onClick = {
                    onDismiss()
                    onOpenMainMenu()
                }
            )
            MoreSheetRow(
                title = when (language) {
                    AppLanguage.ARABIC -> "دليل التصميم"
                    AppLanguage.ENGLISH -> "Style Guide"
                    AppLanguage.CHINESE -> "界面规范"
                },
                icon = Icons.Default.Palette,
                tag = "more_style_guide",
                onClick = {
                    onDismiss()
                    onOpenStyleGuide()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MoreSheetRow(
    title: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val feedback = rememberWuxiaFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, palette.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                feedback.pageTurn()
                onClick()
            }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
