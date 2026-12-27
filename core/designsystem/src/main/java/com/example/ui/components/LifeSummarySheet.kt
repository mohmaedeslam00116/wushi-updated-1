package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.LifeLogEntry
import com.example.data.model.SectInfo
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber
import com.example.ui.theme.ornamentalNumeralStyle

/**
 * Modal timeline overview sheet opened via the "Life Summary" button on LifeScreen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LifeSummarySheet(
    character: Character,
    sect: SectInfo?,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val realmAura = character.cultivation.realm.auraColor()

    val milestones = remember(character.lifeLog) {
        val ms = character.lifeLog.filter { it.isMilestone }
        if (ms.isNotEmpty()) ms else character.lifeLog.take(6)
    }

    WuxiaBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WuxiaAvatar(character = character, size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "ملخص المسيرة القتالية"
                            AppLanguage.ENGLISH -> "Chronicle Overview"
                            AppLanguage.CHINESE -> "平生纪略"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${character.name} · ${character.cultivation.displayName(lang)}${sect?.let { " · ${it.name(lang)}" } ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                SealStamp(
                    text = character.cultivation.realm.labelZh.take(1).ifEmpty { "传" },
                    size = 32.dp,
                    rotationDeg = -5f
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SummaryStatChip(
                    icon = Icons.Default.HistoryEdu,
                    label = "${formatNumber(character.lifeLog.size, arabicNumerals)} " + when (lang) {
                        AppLanguage.ARABIC -> "سجلات"
                        AppLanguage.ENGLISH -> "Entries"
                        AppLanguage.CHINESE -> "记事"
                    }
                )
                SummaryStatChip(
                    icon = Icons.Default.EmojiEvents,
                    label = "${formatNumber(character.achievements.size, arabicNumerals)} " + when (lang) {
                        AppLanguage.ARABIC -> "إنجازات"
                        AppLanguage.ENGLISH -> "Feats"
                        AppLanguage.CHINESE -> "成就"
                    }
                )
                SummaryStatChip(
                    icon = Icons.Default.Groups,
                    label = "${formatNumber(character.relationships.count { it.isAlive }, arabicNumerals)} " + when (lang) {
                        AppLanguage.ARABIC -> "روابط"
                        AppLanguage.ENGLISH -> "Bonds"
                        AppLanguage.CHINESE -> "人脉"
                    }
                )
                SummaryStatChip(
                    icon = Icons.Default.MonetizationOn,
                    label = formatNumber(character.stats.wealth, arabicNumerals)
                )
            }

            CloudDivider(color = realmAura.copy(alpha = 0.5f))

            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "أبرز المحطات في الخط الزمني"
                    AppLanguage.ENGLISH -> "Key Turning Points"
                    AppLanguage.CHINESE -> "生平重要节点"
                },
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold
            )

            if (milestones.isEmpty()) {
                Text(
                    text = stringResource(R.string.life_feed_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(milestones) { entry: LifeLogEntry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (entry.isMilestone) palette.accentGold else palette.elevated)
                                    .border(0.6.dp, realmAura.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatNumber(entry.age, arabicNumerals),
                                    style = ornamentalNumeralStyle(lang == AppLanguage.ARABIC, palette).copy(
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        color = if (entry.isMilestone) InkBase else palette.textPrimary
                                    )
                                )
                            }
                            Text(
                                text = entry.text(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (entry.isMilestone) palette.textPrimary else palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            WuxiaButton(
                text = stringResource(R.string.event_continue),
                variant = WuxiaButtonVariant.Secondary,
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("life_summary_continue_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SummaryStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    val palette = WuxiaTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = palette.positiveText, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Medium)
        }
    }
}
