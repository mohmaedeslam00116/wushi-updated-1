package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.animation.WuxiaMotion
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private data class CoachStep(
    val alignment: Alignment,
    val icon: ImageVector,
    val seal: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val bodyEn: String,
    val bodyAr: String,
    val bodyZh: String
)

private val COACH_STEPS = listOf(
    CoachStep(
        alignment = Alignment.TopCenter,
        icon = Icons.Default.AutoStories,
        seal = "命",
        titleEn = "1 · Hero Header & Situation",
        titleAr = "١ · بطاقة البطل والوضع الحالي",
        titleZh = "一 · 侠客面板与当前境遇",
        bodyEn = "Track your vitality, Qi, age, and up to 3 urgent goals right at the top of your Life Chronicle.",
        bodyAr = "تابع صحتك وطاقة التشي وعمرك وأهم ٣ أهداف عاجلة في أعلى سجل حياتك.",
        bodyZh = "随时掌握气血、真气、岁数与最多三项紧要目标。"
    ),
    CoachStep(
        alignment = Alignment.BottomCenter,
        icon = Icons.Default.TouchApp,
        seal = "印",
        titleEn = "2 · Seal Press (+1 Year)",
        titleAr = "٢ · الختم الإمبراطوري (تقدم عاماً)",
        titleZh = "二 · 印信推进流年",
        bodyEn = "Tap the crimson Seal Press to advance one year through the seasons. Hold it to configure Auto-Advance.",
        bodyAr = "اضغط على الختم القرمزي للتقدم عاماً عبر الفصول، واضغط مطولاً للتقدم التلقائي.",
        bodyZh = "轻点朱红印信推进一岁，长按可设置自动流年条件。"
    ),
    CoachStep(
        alignment = Alignment.BottomCenter,
        icon = Icons.Default.Explore,
        seal = "行",
        titleEn = "3 · Map of Paths (Activities)",
        titleAr = "٣ · خريطة المسارات والأنشطة",
        titleZh = "三 · 百业游历与门派",
        bodyEn = "Train, work, travel across provinces, or apply to martial sects before advancing the year.",
        bodyAr = "تدرّب واعمل وسافر بين الأقاليم أو انضم إلى الطوائف القتالية.",
        bodyZh = "在流年前习武、营生、游历九州或拜入武林名门。"
    ),
    CoachStep(
        alignment = Alignment.BottomCenter,
        icon = Icons.Default.Groups,
        seal = "情",
        titleEn = "4 · Bonds & Constellation",
        titleAr = "٤ · كوكبة العلاقات والسلالة",
        titleZh = "四 · 江湖人脉星图",
        bodyEn = "Toggle between list and Constellation web views to nurture alliances, rivalries, marriage, and heirs.",
        bodyAr = "بدّل بين القائمة وعرض الكوكبة لبناء التحالفات والزواج وتأمين الورثة.",
        bodyZh = "支持列表与星图视图，缔结良缘、收徒交友并绵延血脉。"
    ),
    CoachStep(
        alignment = Alignment.Center,
        icon = Icons.Default.SelfImprovement,
        seal = "道",
        titleEn = "5 · Cultivation Chamber",
        titleAr = "٥ · خلوة الزراعة الروحية",
        titleZh = "五 · 闭关修行秘境",
        bodyEn = "Ascend the nine realms, link technique combos, awaken acupoints, and perform breakthrough rituals.",
        bodyAr = "ارتقِ في المقامات التسعة وأيقظ نقاط الطاقة وأدِّ طقوس الاختراق.",
        bodyZh = "登临九重境界、连携招式、打通经脉并举办破境仪式。"
    )
)

@Composable
fun OnboardingCoachMarksOverlay(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    var stepIdx by remember { mutableIntStateOf(0) }
    val step = COACH_STEPS[stepIdx]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InkBase.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 72.dp)
    ) {
        ScrollCard(
            accentColor = palette.accentGold,
            backgroundColor = palette.surface,
            showCorners = true,
            modifier = Modifier
                .align(step.alignment)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SealStamp(text = step.seal, size = 32.dp, rotationDeg = -5f)
                    Icon(step.icon, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> step.titleAr
                            AppLanguage.ENGLISH -> step.titleEn
                            AppLanguage.CHINESE -> step.titleZh
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                }

                CloudDivider()

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> step.bodyAr
                        AppLanguage.ENGLISH -> step.bodyEn
                        AppLanguage.CHINESE -> step.bodyZh
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تخطي"
                                AppLanguage.ENGLISH -> "Skip Guide"
                                AppLanguage.CHINESE -> "跳过引导"
                            },
                            color = palette.textSecondary
                        )
                    }
                    val stepCounter = "${formatNumber(stepIdx + 1, arabicNumerals)}/${formatNumber(COACH_STEPS.size, arabicNumerals)}"
                    WuxiaButton(
                        onClick = {
                            if (stepIdx < COACH_STEPS.lastIndex) stepIdx++
                            else onComplete()
                        },
                        text = if (stepIdx < COACH_STEPS.lastIndex) {
                            when (lang) {
                                AppLanguage.ARABIC -> "التالي ($stepCounter)"
                                AppLanguage.ENGLISH -> "Next ($stepCounter)"
                                AppLanguage.CHINESE -> "下一条 ($stepCounter)"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "ابدأ الرحلة"
                                AppLanguage.ENGLISH -> "Begin!"
                                AppLanguage.CHINESE -> "开始！"
                            }
                        },
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier.testTag("onboarding_next_button")
                    )
                }
            }
        }
    }
}

data class MechanicTipSpec(
    val key: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val bodyEn: String,
    val bodyAr: String,
    val bodyZh: String
)

@Composable
fun ContextualHintCard(
    tip: MechanicTipSpec?,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val dismissLabel = when (lang) {
        AppLanguage.ARABIC -> "إخفاء التلميح"
        AppLanguage.ENGLISH -> "Dismiss tip"
        AppLanguage.CHINESE -> "关闭提示"
    }

    AnimatedVisibility(
        visible = tip != null,
        enter = fadeIn(WuxiaMotion.fastSpec(reducedMotion)) + slideInVertically { -it / 2 },
        exit = fadeOut(WuxiaMotion.fastSpec(reducedMotion)),
        modifier = modifier
    ) {
        if (tip != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.elevated,
                shadowElevation = 0.dp,
                border = BorderStroke(0.8.dp, palette.positiveText.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> tip.titleAr
                                AppLanguage.ENGLISH -> tip.titleEn
                                AppLanguage.CHINESE -> tip.titleZh
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.positiveText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> tip.bodyAr
                                AppLanguage.ENGLISH -> tip.bodyEn
                                AppLanguage.CHINESE -> tip.bodyZh
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(tip.key) },
                        modifier = Modifier.size(48.dp).testTag("dismiss_hint_${tip.key}")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = dismissLabel, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
