package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.Trait
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.WuxiaCharacterCatalog
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private enum class FamilyWealthTier(
    val bonusSilver: Long,
    val labelEn: String,
    val labelAr: String,
    val labelZh: String
) {
    DESTITUTE(-30L, "Struggling Orphan (-30)", "يتيم فقير (-٣٠)", "寒门孤雏 (-30)"),
    ARTISAN(0L, "Artisan Household (+0)", "أسرة حرفية (+٠)", "市井匠户 (+0)"),
    MERCHANT(120L, "Merchant Guild (+120)", "عائلة تجارية (+١٢٠)", "商贾世家 (+120)"),
    NOBLE(300L, "Martial Aristocracy (+300)", "سلالة نبيلة (+٣٠٠)", "武林世家 (+300)")
}

private enum class OmenAccentRole { POSITIVE, DANGER, GOLD, WARNING }

private data class BirthOmen(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descEn: String,
    val descAr: String,
    val descZh: String,
    val silverBonus: Long,
    val glyph: String,
    val accentRole: OmenAccentRole
)

@Composable
private fun BirthOmen.themedAccent(): Color {
    val palette = WuxiaTheme.colors
    return when (accentRole) {
        OmenAccentRole.POSITIVE -> palette.positiveText
        OmenAccentRole.DANGER -> palette.dangerText
        OmenAccentRole.GOLD -> palette.accentGold
        OmenAccentRole.WARNING -> palette.warningText
    }
}

private val BIRTH_OMENS = listOf(
    BirthOmen(
        id = "omen_crane",
        titleEn = "White Crane Descending", titleAr = "هبوط الكركي الأبيض", titleZh = "白鹤临门",
        descEn = "A white crane circled the roof at dawn, heralding clarity of mind.",
        descAr = "حلّق كركي أبيض فوق السقف عند الفجر مبشراً بصفاء الذهن.",
        descZh = "破晓白鹤盘旋檐角，主心境澄明、悟性超然。",
        silverBonus = 40L, glyph = "鹤", accentRole = OmenAccentRole.POSITIVE
    ),
    BirthOmen(
        id = "omen_comet",
        titleEn = "Crimson Star Alignment", titleAr = "اقتران النجم القرمزي", titleZh = "赤星照命",
        descEn = "A crimson comet streaked the night sky—fierce trials and fierce glory await.",
        descAr = "شهاب قرمزي شقّ السماء ليل ميلادك؛ محن قاسية ومجد أعظم ينتظرك.",
        descZh = "赤星划破长空，预示一生多砺多劫，亦成绝代风流。",
        silverBonus = 0L, glyph = "星", accentRole = OmenAccentRole.DANGER
    ),
    BirthOmen(
        id = "omen_lotus",
        titleEn = "Golden Lotus Rain", titleAr = "مطر اللوتس الذهبي", titleZh = "金莲瑞雨",
        descEn = "Warm spring rain bathed the courtyard in golden mist and auspicious fortune.",
        descAr = "هطل مطر ربيعي دافئ غمر الدار بضباب ذهبي وطالع ميمون.",
        descZh = "春雨如丝、金雾缭绕庭院，主福缘深厚、贵人相助。",
        silverBonus = 80L, glyph = "莲", accentRole = OmenAccentRole.GOLD
    ),
    BirthOmen(
        id = "omen_thunder",
        titleEn = "Distant Valley Thunder", titleAr = "رعد الوادي البعيد", titleZh = "空谷春雷",
        descEn = "Thunder rolled without clouds as you drew your first breath.",
        descAr = "دوّى رعد من سماء صافية لحظة ولادتك الأولى.",
        descZh = "晴空惊雷落于幽谷，主筋骨刚猛、破境锐利。",
        silverBonus = 20L, glyph = "雷", accentRole = OmenAccentRole.WARNING
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCreationScreen(
    regions: List<RegionInfo>,
    canDismiss: Boolean,
    onStartNewLife: (String, Gender, RegionInfo, List<Trait>, Long?, Long, Triple<String, String, String>) -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val scope = rememberCoroutineScope()

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري تهيئة لفافة الولادة والأقاليم..."
                AppLanguage.ENGLISH -> "Preparing the Imperial Birth Chart..."
                AppLanguage.CHINESE -> "正在铺展生辰命格卷轴..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = stringResource(R.string.new_life_title),
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    if (regions.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.new_life_title),
            message = when (lang) {
                AppLanguage.ARABIC -> "تعذر تحميل أقاليم البداية. أعد المحاولة."
                AppLanguage.ENGLISH -> "No starting regions are currently available."
                AppLanguage.CHINESE -> "暂未加载出生地疆域数据，请重试。"
            },
            sealChar = "命",
            modifier = modifier
        )
        return
    }

    var step by rememberSaveable { mutableIntStateOf(0) } // 0..3
    var name by rememberSaveable { mutableStateOf("Lin Feng") }
    var gender by rememberSaveable { mutableStateOf(Gender.MALE) }
    var selectedRegionId by rememberSaveable { mutableStateOf(regions.firstOrNull()?.id ?: "central") }
    val selectedRegion = remember(regions, selectedRegionId) {
        regions.find { it.id == selectedRegionId } ?: regions.firstOrNull()
    }
    var wealthTier by rememberSaveable { mutableStateOf(FamilyWealthTier.ARTISAN) }
    var omenIdx by rememberSaveable { mutableIntStateOf(0) }
    var destinyRolled by rememberSaveable { mutableStateOf(false) }

    var traits by remember { mutableStateOf(Trait.entries.shuffled().take(2)) }
    var rerollsLeft by rememberSaveable { mutableIntStateOf(3) }
    var useDailySeed by rememberSaveable { mutableStateOf(false) }
    var seedInput by rememberSaveable { mutableStateOf("") }

    val dailySeed = remember {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        (y * 10000L + m * 100L + d) * 131L + 77L
    }

    val effectiveSeed = remember(useDailySeed, seedInput, name, gender, traits, dailySeed) {
        when {
            useDailySeed -> dailySeed
            seedInput.toLongOrNull() != null -> seedInput.toLong()
            else -> SeededRNG.generateLifeSeed(name.ifBlank { "Wanderer" }, gender, 1042, traits)
        }
    }

    val previewChar = remember(name, gender, selectedRegion, traits, effectiveSeed) {
        Character(
            id = "preview",
            name = name.ifBlank { "Lin Feng" },
            gender = gender,
            birthYear = 1042,
            currentAge = 18,
            seed = effectiveSeed,
            traits = traits,
            location = Location(region = selectedRegion?.id?.let { rid ->
                RegionId.entries.find { it.name.equals(rid, ignoreCase = true) } ?: RegionId.CENTRAL_PLAINS
            } ?: RegionId.CENTRAL_PLAINS)
        )
    }

    val currentOmen = BIRTH_OMENS[omenIdx.coerceIn(0, BIRTH_OMENS.lastIndex)]
    val omenAccent = currentOmen.themedAccent()

    BackHandler(enabled = step > 0 || canDismiss) {
        if (step > 0) step-- else if (canDismiss) onDismiss()
    }

    val inkDropAnim = remember { Animatable(if (destinyRolled) 1f else 0f) }
    val scrollUnrollAnim = remember { Animatable(if (reducedMotion) 1f else 0.12f) }

    val dropletVectors = remember {
        List(5) { i ->
            val angle = (i * 72.0) * Math.PI / 180.0
            cos(angle).toFloat() to sin(angle).toFloat()
        }
    }

    LaunchedEffect(step) {
        if (step == 3) {
            if (reducedMotion) {
                scrollUnrollAnim.snapTo(1f)
            } else {
                scrollUnrollAnim.snapTo(0.12f)
                scrollUnrollAnim.animateTo(1f, tween(WuxiaMotion.InkSpreadMs, easing = WuxiaMotion.InkSpreadEasing))
            }
        }
    }

    val backDesc = when (lang) {
        AppLanguage.ARABIC -> "رجوع"
        AppLanguage.ENGLISH -> "Back"
        AppLanguage.CHINESE -> "返回"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val horizontalPad = if (maxWidth < 600.dp) 12.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = horizontalPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top step navigation header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (step > 0 || canDismiss) {
                    IconButton(
                        onClick = {
                            feedback.pageTurn()
                            if (step > 0) step-- else onDismiss()
                        },
                        modifier = Modifier.size(48.dp).testTag("creator_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc, tint = palette.accentGold)
                    }
                }
                SealStamp(text = "命", size = 30.dp, rotationDeg = -5f)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.new_life_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الخطوة ${formatNumber(step + 1, arabicNumerals)} من ${formatNumber(4, arabicNumerals)}"
                            AppLanguage.ENGLISH -> "Step ${formatNumber(step + 1, arabicNumerals)} of ${formatNumber(4, arabicNumerals)}"
                            AppLanguage.CHINESE -> "第 ${formatNumber(step + 1, arabicNumerals)} / ${formatNumber(4, arabicNumerals)} 步"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.accentGold,
                trackColor = palette.elevated
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    fadeIn(WuxiaMotion.fastSpec(reducedMotion)) togetherWith fadeOut(WuxiaMotion.fastSpec(reducedMotion))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "creation_step_transition"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentStep) {
                        // STEP 1: Name & Gender + Live Procedural Avatar
                        0 -> {
                            WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WuxiaAvatar(character = previewChar, size = 94.dp)
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "اختر اسمك وهيئتك"
                                            AppLanguage.ENGLISH -> "Identity & Aspect"
                                            AppLanguage.CHINESE -> "侠名与仪容"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "شخصيات جاهزة مصممة (اختياري)"
                                            AppLanguage.ENGLISH -> "Crafted Hero Archetypes (Optional)"
                                            AppLanguage.CHINESE -> "预设侠客身世（可选）"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary,
                                        modifier = Modifier.align(Alignment.Start)
                                    )
                                    val selectedPreset = WuxiaCharacterCatalog.heroPresets.find {
                                        name == it.name(lang) && gender == it.gender
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WuxiaCharacterCatalog.heroPresets.forEach { preset ->
                                            val isSelected = selectedPreset?.id == preset.id
                                            val chipChar = remember(preset.id, lang) {
                                                Character(
                                                    id = preset.id,
                                                    name = preset.name(lang),
                                                    gender = preset.gender,
                                                    birthYear = 1120,
                                                    currentAge = 16,
                                                    seed = preset.id.hashCode().toLong(),
                                                    traits = preset.traits
                                                )
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    feedback.tapTick()
                                                    name = preset.name(lang)
                                                    gender = preset.gender
                                                    traits = preset.traits
                                                    regions.find { it.id == preset.regionId.name }?.let {
                                                        selectedRegionId = it.id
                                                    }
                                                },
                                                leadingIcon = {
                                                    WuxiaAvatar(character = chipChar, size = 28.dp)
                                                },
                                                label = {
                                                    Column {
                                                        Text(preset.name(lang), style = MaterialTheme.typography.labelMedium)
                                                        Text(preset.title(lang), style = MaterialTheme.typography.labelSmall)
                                                    }
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CinnabarPrimary,
                                                    selectedLabelColor = RicePaper,
                                                    containerColor = palette.elevated,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }
                                    if (selectedPreset != null) {
                                        Surface(
                                            color = palette.elevated,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = selectedPreset.backstory(lang),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                                if (selectedPreset.bonusSilver > 0L) {
                                                    val silverLabel = when (lang) {
                                                        AppLanguage.ARABIC -> "فضة بداية إضافية: +${formatNumber(selectedPreset.bonusSilver, arabicNumerals)}"
                                                        AppLanguage.ENGLISH -> "Starting Bonus: +${formatNumber(selectedPreset.bonusSilver, arabicNumerals)} Silver"
                                                        AppLanguage.CHINESE -> "初始银两加成：+${formatNumber(selectedPreset.bonusSilver, arabicNumerals)}"
                                                    }
                                                    Text(
                                                        text = silverLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.accentGold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text(stringResource(R.string.character_name_label)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("hero_name_input")
                                    )
                                    Text(
                                        text = stringResource(R.string.gender_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.align(Alignment.Start)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Gender.entries.forEach { g ->
                                            val label = when (lang) {
                                                AppLanguage.ARABIC -> g.labelAr
                                                AppLanguage.ENGLISH -> g.labelEn
                                                AppLanguage.CHINESE -> g.labelZh
                                            }
                                            FilterChip(
                                                selected = gender == g,
                                                onClick = {
                                                    feedback.tapTick()
                                                    gender = g
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.weight(1f),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CinnabarPrimary,
                                                    selectedLabelColor = RicePaper,
                                                    containerColor = palette.elevated,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: Birth Circumstances + Destiny Ink-Drop Roll
                        1 -> {
                            WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.starting_region_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        regions.forEach { reg ->
                                            FilterChip(
                                                selected = selectedRegion?.id == reg.id,
                                                onClick = {
                                                    feedback.tapTick()
                                                    selectedRegionId = reg.id
                                                },
                                                label = { Text(reg.name(lang), style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CinnabarPrimary,
                                                    selectedLabelColor = RicePaper,
                                                    containerColor = palette.elevated,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }

                                    CloudDivider()

                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "خلفية العائلة والثروة"
                                            AppLanguage.ENGLISH -> "Family Circumstances"
                                            AppLanguage.CHINESE -> "家世背景"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FamilyWealthTier.entries.forEach { tier ->
                                            val tLabel = when (lang) {
                                                AppLanguage.ARABIC -> tier.labelAr
                                                AppLanguage.ENGLISH -> tier.labelEn
                                                AppLanguage.CHINESE -> tier.labelZh
                                            }
                                            FilterChip(
                                                selected = wealthTier == tier,
                                                onClick = {
                                                    feedback.tapTick()
                                                    wealthTier = tier
                                                },
                                                label = { Text(tLabel, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CinnabarPrimary,
                                                    selectedLabelColor = RicePaper,
                                                    containerColor = palette.elevated,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }

                                    CloudDivider()

                                    // Destiny Roll Ink-Drop Canvas (cached brush + stroke, zero per-frame allocations)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(0.8.dp, omenAccent.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(106.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clearAndSetSemantics {}
                                                        .drawWithCache {
                                                            val maxR = size.minDimension * 0.45f
                                                            val dropletRadius = (maxR * 0.65f).coerceAtLeast(1f)
                                                            val dropletBrush = Brush.radialGradient(
                                                                colors = listOf(
                                                                    omenAccent.copy(alpha = 0.38f),
                                                                    Color.Transparent
                                                                ),
                                                                center = Offset.Zero,
                                                                radius = dropletRadius
                                                            )
                                                            val ringStroke = Stroke(width = 1.2.dp.toPx())
                                                            val ringColor = omenAccent.copy(alpha = 0.45f)

                                                            onDrawBehind {
                                                                val progress = inkDropAnim.value.coerceIn(0f, 1f)
                                                                val cx = size.width * 0.5f
                                                                val cy = size.height * 0.5f
                                                                val dist = maxR * 0.52f * progress
                                                                dropletVectors.forEach { (ux, uy) ->
                                                                    val dx = cx + dist * ux
                                                                    val dy = cy + dist * uy
                                                                    translate(left = dx, top = dy) {
                                                                        drawCircle(
                                                                            brush = dropletBrush,
                                                                            radius = dropletRadius,
                                                                            center = Offset.Zero,
                                                                            alpha = progress
                                                                        )
                                                                    }
                                                                }
                                                                drawCircle(
                                                                    color = ringColor,
                                                                    radius = maxR * (0.35f + 0.45f * progress),
                                                                    center = Offset(cx, cy),
                                                                    style = ringStroke
                                                                )
                                                            }
                                                        }
                                                )
                                                SealStamp(text = currentOmen.glyph, size = 40.dp, rotationDeg = -4f)
                                            }

                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> currentOmen.titleAr
                                                    AppLanguage.ENGLISH -> currentOmen.titleEn
                                                    AppLanguage.CHINESE -> currentOmen.titleZh
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = omenAccent
                                            )
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> currentOmen.descAr
                                                    AppLanguage.ENGLISH -> currentOmen.descEn
                                                    AppLanguage.CHINESE -> currentOmen.descZh
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            WuxiaButton(
                                                onClick = {
                                                    omenIdx = (omenIdx + 1 + kotlin.random.Random.nextInt(1, BIRTH_OMENS.size)) % BIRTH_OMENS.size
                                                    destinyRolled = true
                                                    scope.launch {
                                                        if (reducedMotion) inkDropAnim.snapTo(1f)
                                                        else {
                                                            inkDropAnim.snapTo(0.05f)
                                                            inkDropAnim.animateTo(1f, tween(WuxiaMotion.SlowMs))
                                                        }
                                                    }
                                                },
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "نثر حبر الطالع"
                                                    AppLanguage.ENGLISH -> "Cast Destiny Roll"
                                                    AppLanguage.CHINESE -> "滴墨卜命"
                                                },
                                                icon = Icons.Default.AutoAwesome,
                                                variant = WuxiaButtonVariant.Secondary,
                                                modifier = Modifier.testTag("cast_destiny_roll_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: Traits (limited reroll) + Seed + Daily Shared Seed
                        2 -> {
                            WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.traits_rolled_label),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.accentGold,
                                                modifier = Modifier.semantics { heading() }
                                            )
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "المحاولات المتبقية: ${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                    AppLanguage.ENGLISH -> "Rerolls left: ${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                    AppLanguage.CHINESE -> "剩余重骰次数：${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textTertiary
                                            )
                                        }
                                        WuxiaButton(
                                            onClick = {
                                                if (rerollsLeft > 0) {
                                                    traits = Trait.entries.shuffled(kotlin.random.Random(System.nanoTime())).take(2)
                                                    rerollsLeft--
                                                }
                                            },
                                            text = stringResource(R.string.reroll_traits),
                                            icon = Icons.Default.Casino,
                                            variant = WuxiaButtonVariant.Secondary,
                                            enabled = rerollsLeft > 0,
                                            showDisabledSeal = rerollsLeft == 0,
                                            modifier = Modifier.testTag("reroll_traits_button")
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Trait.entries.forEach { t ->
                                            val label = when (lang) {
                                                AppLanguage.ARABIC -> t.labelAr
                                                AppLanguage.ENGLISH -> t.labelEn
                                                AppLanguage.CHINESE -> t.labelZh
                                            }
                                            val picked = t in traits
                                            FilterChip(
                                                selected = picked,
                                                onClick = {
                                                    feedback.tapTick()
                                                    traits = if (picked && traits.size > 1) {
                                                        traits - t
                                                    } else if (!picked) {
                                                        (traits.takeLast(1) + t).distinct()
                                                    } else traits
                                                },
                                                label = { Text(label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = CinnabarPrimary,
                                                    selectedLabelColor = RicePaper,
                                                    containerColor = palette.elevated,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }

                                    CloudDivider()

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
                                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(18.dp))
                                            Column {
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "بذرة اليوم المشتركة"
                                                        AppLanguage.ENGLISH -> "Daily / Shared Seed"
                                                        AppLanguage.CHINESE -> "每日共享命格种子"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "بذرة موحدة لجميع اللاعبين اليوم"
                                                        AppLanguage.ENGLISH -> "Same destiny seed for everyone today"
                                                        AppLanguage.CHINESE -> "今日全服同源种子，可与友同修"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textTertiary
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = useDailySeed,
                                            onCheckedChange = {
                                                feedback.tapTick()
                                                useDailySeed = it
                                            }
                                        )
                                    }

                                    if (!useDailySeed) {
                                        OutlinedTextField(
                                            value = seedInput,
                                            onValueChange = { seedInput = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                            label = { Text(stringResource(R.string.custom_seed_label)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    val seedText = when (lang) {
                                        AppLanguage.ARABIC -> "البذرة الفعالة: ${formatNumber(effectiveSeed, arabicNumerals)}"
                                        AppLanguage.ENGLISH -> "Active Seed: ${formatNumber(effectiveSeed, arabicNumerals)}"
                                        AppLanguage.CHINESE -> "当前命格种子：${formatNumber(effectiveSeed, arabicNumerals)}"
                                    }
                                    Text(
                                        text = seedText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.positiveText
                                    )
                                }
                            }
                        }

                        // STEP 4: Birth Chart Scroll Summary
                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawWithContent {
                                        val p = scrollUnrollAnim.value.coerceIn(0f, 1f)
                                        if (p >= 0.99f) drawContent()
                                        else {
                                            val cy = size.height * 0.5f
                                            val half = cy * p
                                            clipRect(
                                                top = (cy - half).coerceAtLeast(0f),
                                                bottom = (cy + half).coerceAtMost(size.height)
                                            ) {
                                                this@drawWithContent.drawContent()
                                            }
                                        }
                                    }
                            ) {
                                ScrollCard(
                                    accentColor = palette.accentGold,
                                    backgroundColor = palette.surface,
                                    showCorners = true,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "مخطوطة المولد والطالع"
                                                AppLanguage.ENGLISH -> "Imperial Birth Chart"
                                                AppLanguage.CHINESE -> "生辰命格卷轴"
                                            },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = palette.accentGold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        WuxiaAvatar(character = previewChar, size = 84.dp)
                                        Text(
                                            text = name.ifBlank { "Lin Feng" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.textPrimary
                                        )
                                        CloudDivider()

                                        BirthChartRow(
                                            label = stringResource(R.string.starting_region_label),
                                            value = selectedRegion?.name(lang) ?: "Central Plains"
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "العائلة"
                                                AppLanguage.ENGLISH -> "Lineage Tier"
                                                AppLanguage.CHINESE -> "家世"
                                            },
                                            value = when (lang) {
                                                AppLanguage.ARABIC -> wealthTier.labelAr
                                                AppLanguage.ENGLISH -> wealthTier.labelEn
                                                AppLanguage.CHINESE -> wealthTier.labelZh
                                            }
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "طالع الميلاد"
                                                AppLanguage.ENGLISH -> "Birth Omen"
                                                AppLanguage.CHINESE -> "生辰吉兆"
                                            },
                                            value = when (lang) {
                                                AppLanguage.ARABIC -> currentOmen.titleAr
                                                AppLanguage.ENGLISH -> currentOmen.titleEn
                                                AppLanguage.CHINESE -> currentOmen.titleZh
                                            }
                                        )
                                        BirthChartRow(
                                            label = stringResource(R.string.traits_rolled_label),
                                            value = traits.joinToString(" · ") {
                                                when (lang) {
                                                    AppLanguage.ARABIC -> it.labelAr
                                                    AppLanguage.ENGLISH -> it.labelEn
                                                    AppLanguage.CHINESE -> it.labelZh
                                                }
                                            }
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "البذرة"
                                                AppLanguage.ENGLISH -> "Seed"
                                                AppLanguage.CHINESE -> "命格种子"
                                            },
                                            value = formatNumber(effectiveSeed, arabicNumerals)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Wizard Navigation Controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step < 3) {
                    WuxiaButton(
                        onClick = { step++ },
                        text = when (lang) {
                            AppLanguage.ARABIC -> "التالي"
                            AppLanguage.ENGLISH -> "Next Step"
                            AppLanguage.CHINESE -> "下一步"
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("creator_next_button")
                    )
                } else {
                    WuxiaButton(
                        onClick = {
                            val region = selectedRegion ?: return@WuxiaButton
                            val totalBonus = wealthTier.bonusSilver + currentOmen.silverBonus
                            val omenTriple = Triple(
                                "Birth Omen (${currentOmen.titleEn}): ${currentOmen.descEn}",
                                "طالع الميلاد (${currentOmen.titleAr}): ${currentOmen.descAr}",
                                "生辰吉兆（${currentOmen.titleZh}）：${currentOmen.descZh}"
                            )
                            onStartNewLife(name.ifBlank { "Lin Feng" }, gender, region, traits, effectiveSeed, totalBonus, omenTriple)
                        },
                        text = stringResource(R.string.start_journey),
                        icon = Icons.Default.Check,
                        variant = WuxiaButtonVariant.Primary,
                        enabled = selectedRegion != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("start_journey_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun BirthChartRow(label: String, value: String) {
    val palette = WuxiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textTertiary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
    }
}

