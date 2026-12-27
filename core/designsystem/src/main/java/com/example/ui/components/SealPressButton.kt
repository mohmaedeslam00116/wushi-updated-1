package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.example.ui.audio.rememberWuxiaFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.ui.animation.WuxiaMotion
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ArabicCairoFont
import com.example.ui.theme.CinnabarBright
import com.example.ui.theme.CinnabarDeep
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.RicePaper
import com.example.ui.theme.SmartsAmber
import com.example.ui.theme.WuxiaDisplayFont
import com.example.ui.theme.WuxiaTheme
import kotlinx.coroutines.launch

enum class AutoAdvanceStopRule(
    val icon: ImageVector,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descEn: String,
    val descAr: String,
    val descZh: String
) {
    ANY_EVENT(
        icon = Icons.AutoMirrored.Filled.EventNote,
        titleEn = "Stop on Any Event",
        titleAr = "التوقف عند أي حدث",
        titleZh = "遇任何事件停止",
        descEn = "Pause immediately whenever an encounter or event triggers.",
        descAr = "يتوقف تلقائياً فور ظهور أي حدث أو مواجهة.",
        descZh = "一旦触发任何奇遇或事件即刻停步。"
    ),
    MAJOR_EVENT(
        icon = Icons.Default.Star,
        titleEn = "Stop on Major Event",
        titleAr = "التوقف عند الأحداث الكبرى",
        titleZh = "遇重大事件停止",
        descEn = "Skip quiet years; pause for multi-choice events, combat, or milestones.",
        descAr = "يتجاوز السنوات الهادئة ويتوقف للمعارك والمحطات الكبرى.",
        descZh = "跳过平淡流年，仅在战斗或重要抉择时停下。"
    ),
    BREAKTHROUGH(
        icon = Icons.Default.Bolt,
        titleEn = "Stop on Breakthrough Ready",
        titleAr = "التوقف عند جاهزية الاختراق",
        titleZh = "可突破境界时停止",
        descEn = "Advance until Qi & cultivation reach breakthrough threshold.",
        descAr = "يتقدم حتى يصبح اختراق المستوى الروحي متاحاً.",
        descZh = "持续推进直至满足破境条件。"
    ),
    DANGER(
        icon = Icons.Default.Warning,
        titleEn = "Stop on Danger",
        titleAr = "التوقف عند الخطر",
        titleZh = "遇险境立即停止",
        descEn = "Halt if Health drops below 30%, Qi deviates, or combat erupts.",
        descAr = "يتوقف عند انخفاض الصحة، انحراف التشي، أو اندلاع قتال.",
        descZh = "生命垂危、走火入魔或遇袭时立即停止。"
    )
}

/**
 * Floating bottom-center circular Imperial Seal ("推进一年" + Arabic "تقدم عاماً")
 * with stamp-slam + ink-ring ripple on tap and hold-to-open Auto-Advance options.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SealPressButton(
    enabled: Boolean,
    autoAdvanceRule: AutoAdvanceStopRule?,
    onTapAdvance: () -> Unit,
    onSelectAutoAdvance: (AutoAdvanceStopRule) -> Unit,
    onStopAutoAdvance: () -> Unit,
    compactFloating: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val scope = rememberCoroutineScope()

    var showAutoSheet by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val stampBurst = remember { Animatable(0f) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.90f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "seal_press_scale"
    )

    val autoSpin = if (autoAdvanceRule != null && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "auto_seal_spin")
        val a by inf.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
            label = "auto_pulse"
        )
        a
    } else 1f

    val sealBrush = remember(enabled, palette.elevated, palette.surface) {
        if (enabled) {
            Brush.radialGradient(listOf(CinnabarBright, CinnabarPrimary, CinnabarDeep))
        } else {
            Brush.radialGradient(listOf(palette.elevated, palette.surface))
        }
    }
    val clickDesc = when (lang) {
        AppLanguage.ARABIC -> if (autoAdvanceRule != null) "إيقاف التقدم التلقائي" else "تقدم عاماً واحداً"
        AppLanguage.ENGLISH -> if (autoAdvanceRule != null) "Stop auto-advance" else "Advance 1 Year"
        AppLanguage.CHINESE -> if (autoAdvanceRule != null) "停止自动流年" else "推进一年"
    }
    val longClickDesc = when (lang) {
        AppLanguage.ARABIC -> "خيارات التقدم التلقائي"
        AppLanguage.ENGLISH -> "Auto-advance options"
        AppLanguage.CHINESE -> "自动流年设置"
    }

    val sealDiameter = if (compactFloating) 68.dp else 80.dp
    val containerDiameter = if (compactFloating) 74.dp else 94.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compactFloating) 4.dp else 6.dp)
    ) {
        if (autoAdvanceRule != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.elevated,
                shadowElevation = 0.dp,
                border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.75f)),
                onClick = {
                    feedback.tapTick()
                    onStopAutoAdvance()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.FastForward, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(13.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "${autoAdvanceRule.titleAr} · إيقاف"
                            AppLanguage.ENGLISH -> "${autoAdvanceRule.titleEn} · Stop"
                            AppLanguage.CHINESE -> "${autoAdvanceRule.titleZh} · 停止"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(containerDiameter)
        ) {
            if (stampBurst.value > 0.01f && !reducedMotion) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = size.minDimension * (0.36f + stampBurst.value * 0.22f)
                    drawCircle(
                        color = CinnabarBright.copy(alpha = (1f - stampBurst.value) * 0.75f),
                        radius = radius,
                        style = Stroke(width = (3.5f * (1f - stampBurst.value) + 1f).dp.toPx())
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(sealDiameter)
                    .scale(pressScale)
                    .clip(CircleShape)
                    .background(brush = sealBrush, alpha = if (isPressed && enabled) 0.88f else 1f)
                    .border(
                        width = if (autoAdvanceRule != null) 2.dp else 1.4.dp,
                        color = if (enabled) AntiqueGold.copy(alpha = 0.9f * autoSpin) else palette.hairline,
                        shape = CircleShape
                    )
                    .semantics { contentDescription = "$clickDesc ($longClickDesc)" }
                    .combinedClickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = clickDesc,
                        onLongClickLabel = longClickDesc,
                        onClick = {
                            feedback.sealPress()
                            if (autoAdvanceRule != null) {
                                onStopAutoAdvance()
                            } else {
                                if (!reducedMotion) {
                                    scope.launch {
                                        stampBurst.snapTo(0f)
                                        stampBurst.animateTo(1f, tween(WuxiaMotion.SlowMs))
                                        stampBurst.snapTo(0f)
                                    }
                                }
                                onTapAdvance()
                            }
                        },
                        onLongClick = {
                            feedback.scrollOpen()
                            showAutoSheet = true
                        }
                    )
                    .testTag("age_up_button")
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = RicePaper.copy(alpha = if (enabled) 0.36f else 0.14f),
                        radius = size.minDimension * 0.43f,
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    if (autoAdvanceRule != null) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop auto advance",
                            tint = RicePaper,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "+١ عام"
                                AppLanguage.ENGLISH -> "+1 Year"
                                AppLanguage.CHINESE -> "推进一年"
                            },
                            fontFamily = if (lang == AppLanguage.CHINESE) WuxiaDisplayFont else ArabicCairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compactFloating) 13.sp else 15.sp,
                            lineHeight = if (compactFloating) 15.sp else 17.sp,
                            color = if (enabled) RicePaper else palette.textTertiary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = if (autoAdvanceRule != null) {
                            when (lang) {
                                AppLanguage.ARABIC -> "إيقاف"
                                AppLanguage.ENGLISH -> "Stop"
                                AppLanguage.CHINESE -> "停止"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "تقدم"
                                AppLanguage.ENGLISH -> "Age"
                                AppLanguage.CHINESE -> "流年"
                            }
                        },
                        fontFamily = ArabicCairoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compactFloating) 9.sp else 10.sp,
                        lineHeight = if (compactFloating) 11.sp else 13.sp,
                        color = if (enabled) AntiqueGold else palette.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        if (!compactFloating && autoAdvanceRule == null && enabled) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "اضغط للتقدم · اضغط مطولاً للتلقائي"
                    AppLanguage.ENGLISH -> "Tap: +1 Year · Hold: Auto"
                    AppLanguage.CHINESE -> "点按推进 · 长按自动流年"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
    }

    if (showAutoSheet) {
        WuxiaBottomSheet(onDismissRequest = { showAutoSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.FastForward, contentDescription = null, tint = AntiqueGold)
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "التقدم التلقائي في السنوات"
                            AppLanguage.ENGLISH -> "Auto-Advance Chronicle"
                            AppLanguage.CHINESE -> "自动流年设置"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accentGold
                    )
                }
                CloudDivider()

                AutoAdvanceStopRule.entries.forEach { rule ->
                    val title = when (lang) {
                        AppLanguage.ARABIC -> rule.titleAr
                        AppLanguage.ENGLISH -> rule.titleEn
                        AppLanguage.CHINESE -> rule.titleZh
                    }
                    val desc = when (lang) {
                        AppLanguage.ARABIC -> rule.descAr
                        AppLanguage.ENGLISH -> rule.descEn
                        AppLanguage.CHINESE -> rule.descZh
                    }
                    val accent = when (rule) {
                        AutoAdvanceStopRule.ANY_EVENT -> AntiqueGold
                        AutoAdvanceStopRule.MAJOR_EVENT -> QiJadeCyan
                        AutoAdvanceStopRule.BREAKTHROUGH -> SmartsAmber
                        AutoAdvanceStopRule.DANGER -> HealthCinnabar
                    }
                    WuxiaSurfaceCard(
                        elevated = true,
                        borderColor = accent.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        showAutoSheet = false
                                        onSelectAutoAdvance(rule)
                                    }
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(rule.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(desc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                        }
                    }
                }

                if (autoAdvanceRule != null) {
                    WuxiaButton(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "إيقاف التقدم التلقائي"
                            AppLanguage.ENGLISH -> "Stop Auto-Advance"
                            AppLanguage.CHINESE -> "停止自动流年"
                        },
                        variant = WuxiaButtonVariant.Danger,
                        onClick = {
                            onStopAutoAdvance()
                            showAutoSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun SealPressButtonPreview() {
    WuxiaPreviewBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SealPressButton(
                enabled = true,
                autoAdvanceRule = null,
                onTapAdvance = {},
                onSelectAutoAdvance = {},
                onStopAutoAdvance = {}
            )
            SealPressButton(
                enabled = true,
                autoAdvanceRule = AutoAdvanceStopRule.BREAKTHROUGH,
                onTapAdvance = {},
                onSelectAutoAdvance = {},
                onStopAutoAdvance = {}
            )
        }
    }
}
