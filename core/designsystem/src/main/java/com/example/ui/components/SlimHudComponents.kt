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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber

/**
 * Slim 56dp max top bar consolidating character name, age, realm seal, and 4 mini stat rings
 * (Qi, Health, Smarts, Looks). Tapping anywhere opens the character Profile screen.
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
        AppLanguage.ARABIC -> "افتح الملف الشخصي للشخصية"
        AppLanguage.ENGLISH -> "Open character profile"
        AppLanguage.CHINESE -> "打开人物档案"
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
                    WuxiaAvatar(
                        character = character,
                        size = if (tight) 34.dp else 38.dp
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
                        val realmName = when (lang) {
                            AppLanguage.ARABIC -> character.cultivation.realm.labelAr
                            AppLanguage.ENGLISH -> character.cultivation.realm.labelEn
                            AppLanguage.CHINESE -> character.cultivation.realm.labelZh
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = realmAura.copy(alpha = 0.16f),
                            border = BorderStroke(0.6.dp, realmAura.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (tight) 6.dp else 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = realmSealChar,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = realmAura,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (!tight) {
                                    Text(
                                        text = realmName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "${formatNumber(character.stats.wealth, arabicNumerals)} فضة"
                                    AppLanguage.ENGLISH -> "${formatNumber(character.stats.wealth, arabicNumerals)} Ag"
                                    AppLanguage.CHINESE -> "${formatNumber(character.stats.wealth, arabicNumerals)}银"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = expandHint,
                            tint = palette.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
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
                title = when (language) {
                    AppLanguage.ARABIC -> "سجلات الحياة المحفوظة"
                    AppLanguage.ENGLISH -> "Saved Lives"
                    AppLanguage.CHINESE -> "存档人生"
                },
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
                title = when (language) {
                    AppLanguage.ARABIC -> "الإعدادات"
                    AppLanguage.ENGLISH -> "Settings"
                    AppLanguage.CHINESE -> "系统设置"
                },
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
