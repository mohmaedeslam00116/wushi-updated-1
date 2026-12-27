package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.DantianState
import com.example.data.model.SpiritualRootType
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DantianVisualCard(
    character: Character,
    onCultivateDantian: () -> Unit,
    onPurifyDantian: () -> Unit,
    onOpenDantian: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val dantian = character.expansion.dantian
    val ap = character.expansion.actionPoints
    val birthEngine = androidx.compose.runtime.remember { com.example.domain.engine.BirthDestinyEngine() }
    val hasRoot = birthEngine.hasSpiritualRoot(character)
    val meridianStage = character.expansion.meridianProfile.stage
    val meridiansOpen = meridianStage != com.example.data.model.MeridianStage.CLOSED
    val canOpenDantian = !dantian.dantianOpened && hasRoot && meridiansOpen && character.stats.wealth >= 30L

    val learnedIds = character.techniques.map { it.techniqueId }.toSet()
    val effectivePurifyCost = when {
        "tech_emei_golden_needle_art" in learnedIds -> (25L * 0.65).toLong().coerceAtLeast(10L)
        "tech_jade_cauldron_alchemy" in learnedIds -> (25L * 0.70).toLong().coerceAtLeast(10L)
        else -> 25L
    }

    val rootTitle = when (lang) {
        AppLanguage.ARABIC -> dantian.rootType.labelAr
        AppLanguage.ENGLISH -> dantian.rootType.labelEn
        AppLanguage.CHINESE -> dantian.rootType.labelZh
    }

    val dantianStatusText = when {
        dantian.dantianOpened -> when (lang) {
            AppLanguage.ARABIC -> "مفتوح"
            AppLanguage.ENGLISH -> "Opened"
            AppLanguage.CHINESE -> "已开辟"
        }
        hasRoot && meridiansOpen -> when (lang) {
            AppLanguage.ARABIC -> "مغلق — جاهز للفتح"
            AppLanguage.ENGLISH -> "Locked — Ready to Open"
            AppLanguage.CHINESE -> "未开辟 — 可开启"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "مغلق — يتطلب جذراً ومسارات مفتوحة"
            AppLanguage.ENGLISH -> "Locked — Needs Root & Open Meridians"
            AppLanguage.CHINESE -> "未开辟 — 需灵根并打通经脉"
        }
    }

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dantian_visual_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "بحر الدانتيان والجذر الروحي"
                            AppLanguage.ENGLISH -> "Visual Dantian & Spiritual Root"
                            AppLanguage.CHINESE -> "丹田气海与灵根图"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "$rootTitle · $dantianStatusText",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dantian.dantianOpened) palette.positiveText else palette.warningText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.elevated,
                    border = BorderStroke(
                        0.5.dp,
                        if (dantian.qiCondensationUnlocked) palette.positiveText else palette.warningText
                    )
                ) {
                    Text(
                        text = if (dantian.qiCondensationUnlocked) {
                            when (lang) {
                                AppLanguage.ARABIC -> "تكثيف التشي مفتوح"
                                AppLanguage.ENGLISH -> "Qi Cond. Ready"
                                AppLanguage.CHINESE -> "炼气已开"
                            }
                        } else if (dantian.dantianOpened) {
                            when (lang) {
                                AppLanguage.ARABIC -> "قبل تكثيف التشي"
                                AppLanguage.ENGLISH -> "Pre-Condensation"
                                AppLanguage.CHINESE -> "筑气蓄基"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "مغلق"
                                AppLanguage.ENGLISH -> "Sealed"
                                AppLanguage.CHINESE -> "未辟"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dantian.qiCondensationUnlocked) palette.positiveText else palette.warningText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Custom Canvas drawing twisted/branching root fibers growing from edge toward center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center
            ) {
                DantianRootCanvas(
                    dantian = dantian,
                    modifier = Modifier
                        .size(164.dp)
                        .semantics {
                            contentDescription = "Dantian visualization: $rootTitle, growth ${dantian.rootGrowthProgress}%"
                        }
                        .testTag("dantian_canvas")
                )
            }

            // Purity / Impurities / Stability / Capacity / Root Growth bars
            DantianMetricRow(
                label = when (lang) {
                    AppLanguage.ARABIC -> "نمو الألياف إلى المركز"
                    AppLanguage.ENGLISH -> "Root Fiber Growth"
                    AppLanguage.CHINESE -> "灵根脉络生长"
                },
                value = dantian.rootGrowthProgress,
                color = palette.accentGold,
                arabicNumerals = arabicNumerals
            )
            DantianMetricRow(
                label = when (lang) {
                    AppLanguage.ARABIC -> "نقاء الدانتيان"
                    AppLanguage.ENGLISH -> "Purity"
                    AppLanguage.CHINESE -> "丹田纯净度"
                },
                value = dantian.purity,
                color = palette.positiveText,
                arabicNumerals = arabicNumerals
            )
            DantianMetricRow(
                label = when (lang) {
                    AppLanguage.ARABIC -> "الاستقرار الداخلي"
                    AppLanguage.ENGLISH -> "Stability"
                    AppLanguage.CHINESE -> "气海稳定度"
                },
                value = dantian.stability,
                color = if (dantian.stability < 55) palette.dangerText else Color(0xFF4FB6A8),
                arabicNumerals = arabicNumerals
            )
            DantianMetricRow(
                label = when (lang) {
                    AppLanguage.ARABIC -> "الشوائب والتلوث"
                    AppLanguage.ENGLISH -> "Impurities & Contamination"
                    AppLanguage.CHINESE -> "杂质与污染"
                },
                value = (dantian.impurities + dantian.contamination).coerceAtMost(100),
                color = palette.dangerText,
                arabicNumerals = arabicNumerals
            )

            if (dantian.instabilityReasons.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.dangerText.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, palette.dangerText.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = palette.dangerText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = dantian.instabilityReasons.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.dangerText
                        )
                    }
                }
            }

            CloudDivider()

            if (!dantian.dantianOpened) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.base.copy(alpha = 0.6f),
                    border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val reqHint = when {
                            !hasRoot -> when (lang) {
                                AppLanguage.ARABIC -> "بحر الدانتيان مغلق: يجب أن تمتلك جذراً روحياً أولاً لتتمكن من فتحه."
                                AppLanguage.ENGLISH -> "Dantian is locked: A Spiritual Root is required before awakening the Dantian sea."
                                AppLanguage.CHINESE -> "丹田未辟：需先具备灵根方可开辟气海。"
                            }
                            !meridiansOpen -> when (lang) {
                                AppLanguage.ARABIC -> "بحر الدانتيان مغلق: افتح خطوط الطول (المرحلة ٢+) أولاً لتمرير التشي."
                                AppLanguage.ENGLISH -> "Dantian is locked: Open your Meridians (Stage 2+) first to channel Qi."
                                AppLanguage.CHINESE -> "丹田未辟：请先打通经脉（第2阶段以上）。"
                            }
                            character.stats.wealth < 30L -> when (lang) {
                                AppLanguage.ARABIC -> "جاهز للفتح عند توفر ${formatNumber(30, arabicNumerals)} فضة لطقس فتح الدانتيان."
                                AppLanguage.ENGLISH -> "Requires ${formatNumber(30, arabicNumerals)} silver to perform the Dantian opening ritual."
                                AppLanguage.CHINESE -> "需准备 ${formatNumber(30, arabicNumerals)} 银两举行辟海仪式。"
                            }
                            else -> when (lang) {
                                AppLanguage.ARABIC -> "المتطلبات مكتملة: جذر روحي + مسارات مفتوحة + ${formatNumber(30, arabicNumerals)} فضة."
                                AppLanguage.ENGLISH -> "Requirements met: Spiritual Root + Open Meridians + ${formatNumber(30, arabicNumerals)} silver."
                                AppLanguage.CHINESE -> "条件已足：灵根 + 已通经脉 + ${formatNumber(30, arabicNumerals)} 银两。"
                            }
                        }
                        Text(
                            text = reqHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (canOpenDantian) palette.positiveText else palette.warningText
                        )
                        WuxiaButton(
                            onClick = onOpenDantian,
                            text = when (lang) {
                                AppLanguage.ARABIC -> "فتح بحر الدانتيان (${formatNumber(30, arabicNumerals)} فضة)"
                                AppLanguage.ENGLISH -> "Open Dantian Sea (${formatNumber(30, arabicNumerals)} Ag)"
                                AppLanguage.CHINESE -> "开辟丹田气海 (${formatNumber(30, arabicNumerals)}银)"
                            },
                            icon = Icons.Default.SelfImprovement,
                            variant = WuxiaButtonVariant.Primary,
                            enabled = canOpenDantian,
                            showDisabledSeal = !canOpenDantian,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_dantian_button")
                        )
                    }
                }
            }

            val canTrain = dantian.dantianOpened && hasRoot && meridiansOpen && ap.greenRemaining > 0
            val canPurify = dantian.dantianOpened && hasRoot && ap.greenRemaining > 0 && character.stats.wealth >= effectivePurifyCost

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WuxiaButton(
                    onClick = onCultivateDantian,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تدريب الدانتيان (نقطة عمل)"
                        AppLanguage.ENGLISH -> "Train Dantian (Green)"
                        AppLanguage.CHINESE -> "温养丹田 (绿点)"
                    },
                    icon = Icons.Default.SelfImprovement,
                    variant = WuxiaButtonVariant.Primary,
                    enabled = canTrain,
                    showDisabledSeal = !canTrain,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cultivate_dantian_button")
                )
                WuxiaButton(
                    onClick = onPurifyDantian,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تنقية (${formatNumber(effectivePurifyCost, arabicNumerals)} فضة + نقطة عمل)"
                        AppLanguage.ENGLISH -> "Purify (${formatNumber(effectivePurifyCost, arabicNumerals)} Ag + Green)"
                        AppLanguage.CHINESE -> "淬炼洗髓 (${formatNumber(effectivePurifyCost, arabicNumerals)}银 + 绿点)"
                    },
                    icon = Icons.Default.CleaningServices,
                    variant = WuxiaButtonVariant.Secondary,
                    enabled = canPurify,
                    showDisabledSeal = !canPurify,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("purify_dantian_button")
                )
            }
        }
    }
}

@Composable
private fun DantianMetricRow(
    label: String,
    value: Int,
    color: Color,
    arabicNumerals: Boolean
) {
    val palette = WuxiaTheme.colors
    val clamped = value.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text(
                text = "${formatNumber(clamped, arabicNumerals)}%",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = palette.elevated
        )
    }
}

@Composable
private fun DantianRootCanvas(
    dantian: DantianState,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val primaryRootColor = when (dantian.rootType) {
        SpiritualRootType.FIRE -> Color(0xFFE0533C)
        SpiritualRootType.WATER -> Color(0xFF4BA3E3)
        SpiritualRootType.WOOD -> Color(0xFF4CA86B)
        SpiritualRootType.METAL -> Color(0xFFD6DCE5)
        SpiritualRootType.EARTH -> Color(0xFFC89B54)
        SpiritualRootType.DUAL_FIRE_WATER -> Color(0xFFE0533C)
        SpiritualRootType.PURE_HEAVENLY -> Color(0xFFF0C95A)
        SpiritualRootType.NONE -> palette.textTertiary
    }
    val secondaryRootColor = when (dantian.rootType) {
        SpiritualRootType.DUAL_FIRE_WATER -> Color(0xFF4BA3E3)
        SpiritualRootType.PURE_HEAVENLY -> Color(0xFFFFF2B2)
        else -> primaryRootColor.copy(alpha = 0.65f)
    }
    val growthFrac = (dantian.rootGrowthProgress.coerceIn(0, 100) / 100f)
    val purityFrac = (dantian.purity.coerceIn(0, 100) / 100f)
    val unstableOrContaminated = dantian.contamination > 15 || dantian.stability < 65 || dantian.impurities > 50

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outerR = size.minDimension * 0.46f
        val coreR = outerR * (0.18f + 0.16f * purityFrac)

        // Outer Dantian aura glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryRootColor.copy(alpha = 0.28f * purityFrac + 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = outerR
            ),
            radius = outerR,
            center = Offset(cx, cy)
        )

        // Dantian containment ring
        drawCircle(
            color = primaryRootColor.copy(alpha = 0.45f),
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Branching twisted root fibers growing from edges inward toward the center
        val strandCount = when (dantian.rootType) {
            SpiritualRootType.NONE -> 3
            SpiritualRootType.PURE_HEAVENLY -> 8
            SpiritualRootType.DUAL_FIRE_WATER -> 8
            else -> 6
        }
        val activeGrowth = if (dantian.rootType == SpiritualRootType.NONE) {
            (growthFrac * 0.45f).coerceAtLeast(0.12f)
        } else {
            growthFrac.coerceAtLeast(0.18f)
        }

        for (i in 0 until strandCount) {
            val baseAngle = (i * (360f / strandCount)) * (PI / 180.0)
            val startX = cx + (outerR * cos(baseAngle)).toFloat()
            val startY = cy + (outerR * sin(baseAngle)).toFloat()

            val targetDist = outerR * (1f - activeGrowth * 0.85f)
            val endX = cx + (targetDist * cos(baseAngle)).toFloat()
            val endY = cy + (targetDist * sin(baseAngle)).toFloat()

            val midDist = (outerR + targetDist) * 0.5f
            val twistAngle = baseAngle + (if (i % 2 == 0) 0.28 else -0.28)
            val ctrlX = cx + (midDist * cos(twistAngle)).toFloat()
            val ctrlY = cy + (midDist * sin(twistAngle)).toFloat()

            val strandColor = if (i % 2 == 1) secondaryRootColor else primaryRootColor
            val path = Path().apply {
                moveTo(startX, startY)
                quadraticTo(ctrlX, ctrlY, endX, endY)
            }
            drawPath(
                path = path,
                color = strandColor.copy(alpha = 0.85f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Secondary sub-branch off each fiber
            if (activeGrowth > 0.35f) {
                val branchAngle = baseAngle + if (i % 2 == 0) -0.42 else 0.42
                val bx = ctrlX + (outerR * 0.22f * activeGrowth * cos(branchAngle)).toFloat()
                val by = ctrlY + (outerR * 0.22f * activeGrowth * sin(branchAngle)).toFloat()
                drawLine(
                    color = strandColor.copy(alpha = 0.55f),
                    start = Offset(ctrlX, ctrlY),
                    end = Offset(bx, by),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Inner Dantian core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryRootColor.copy(alpha = 0.85f),
                    primaryRootColor.copy(alpha = 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = coreR * 1.4f
            ),
            radius = coreR,
            center = Offset(cx, cy)
        )

        // Contamination / instability dark cracks and spots
        if (unstableOrContaminated) {
            val crackColor = Color(0xFF2B1B24)
            drawLine(
                color = crackColor,
                start = Offset(cx - coreR * 0.9f, cy - coreR * 0.6f),
                end = Offset(cx + coreR * 0.7f, cy + coreR * 0.8f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = crackColor.copy(alpha = 0.7f),
                radius = 4.dp.toPx(),
                center = Offset(cx + outerR * 0.42f, cy - outerR * 0.28f)
            )
        }
    }
}
