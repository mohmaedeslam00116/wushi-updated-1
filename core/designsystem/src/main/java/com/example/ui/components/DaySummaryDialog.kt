package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@Composable
fun DaySummaryDialog(
    currentDay: Int,
    summaryLines: List<String>,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val dayStr = formatNumber(currentDay, arabicNumerals)

    WuxiaDialog(onDismissRequest = onDismiss) {
        WuxiaSurfaceCard(
            elevated = true,
            borderColor = palette.accentGold.copy(alpha = 0.6f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .testTag("day_summary_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SealStamp(text = "日", size = 30.dp, rotationDeg = -4f)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "فجر اليوم $dayStr — ملخص تحركات العالم"
                                AppLanguage.ENGLISH -> "Day $dayStr Dawn — World Summary"
                                AppLanguage.CHINESE -> "第 $dayStr 日 · 江湖动态"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تجددت نقاطك اليومية: ٣ خضراء، ١ حمراء، ١ زرقاء"
                                AppLanguage.ENGLISH -> "Daily Action Points refreshed: 3 Green, 1 Red, 1 Blue"
                                AppLanguage.CHINESE -> "每日行动点已刷新：绿3 / 红1 / 蓝1"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.positiveText
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.WbTwilight,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(22.dp)
                    )
                }

                CloudDivider()

                summaryLines.forEach { line ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.5.dp, palette.hairline)
                    ) {
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                WuxiaButton(
                    onClick = onDismiss,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "متابعة اليوم الجديد"
                        AppLanguage.ENGLISH -> "Begin New Day"
                        AppLanguage.CHINESE -> "开启新的一日"
                    },
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("day_summary_continue_button")
                )
            }
        }
    }
}
