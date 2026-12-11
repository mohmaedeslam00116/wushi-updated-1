package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BirthDestinyBundle
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.BirthOmenSpec
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.Gender
import com.example.data.model.InnateTalentSpec
import com.example.data.model.Location
import com.example.data.model.MeridianStage
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.ReincarnationUpgradeId
import com.example.data.model.SpiritualRootType
import com.example.data.model.TalentRarity
import com.example.data.model.Trait
import com.example.domain.engine.BirthDestinyEngine
import com.example.domain.engine.SeededRNG
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.BirthOmenVectorIcon
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FateStarVectorEmblem
import com.example.ui.components.LoadingState
import com.example.ui.components.MeridianVectorEmblem
import com.example.ui.components.RootElementVectorEmblem
import com.example.ui.components.TalentDetailDialog
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.components.elementColor
import com.example.ui.components.rootThemePalette
import com.example.ui.components.talentRarityStyle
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCreationScreen(
    regions: List<RegionInfo>,
    canDismiss: Boolean,
    onStartNewLife: (
        String,
        Gender,
        RegionInfo,
        List<Trait>,
        Long?,
        Long,
        Triple<String, String, String>,
        CharacterBackground,
        SpiritualRootType,
        BirthDestinyBundle?,
        Int,
        Int,
        String?
    ) -> Unit,
    onDismiss: () -> Unit,
    legacyPoints: Int = 0,
    reincarnationUpgrades: Map<String, Int> = emptyMap(),
    onPurchaseUpgrade: (ReincarnationUpgradeId) -> Unit = {},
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

    var step by rememberSaveable { mutableIntStateOf(0) } // 0..4 (5 steps)
    var name by rememberSaveable { mutableStateOf("Lin Feng") }
    var gender by rememberSaveable { mutableStateOf(Gender.MALE) }
    var selectedRegionId by rememberSaveable { mutableStateOf(regions.firstOrNull()?.id ?: "central") }
    val selectedRegion = remember(regions, selectedRegionId) {
        regions.find { it.id == selectedRegionId } ?: regions.firstOrNull()
    }
    var selectedBackground by rememberSaveable { mutableStateOf(CharacterBackground.ORPHAN) }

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

    val birthDestinyEngine = remember { BirthDestinyEngine() }
    val rerollsUsed = (3 - rerollsLeft).coerceIn(0, 3)
    val destinyLuckBonus = reincarnationUpgrades[ReincarnationUpgradeId.DESTINY_LUCK.name] ?: 0
    val activeBundle = remember(selectedBackground, traits, effectiveSeed, rerollsUsed, destinyLuckBonus) {
        birthDestinyEngine.rollBirthBundle(
            background = selectedBackground,
            selectedTraits = traits,
            seed = effectiveSeed,
            rollIndex = rerollsUsed,
            luckTierBonus = destinyLuckBonus
        )
    }

    val triggerBundleReroll: () -> Unit = {
        if (rerollsLeft > 0) {
            feedback.tapTick()
            traits = Trait.entries.shuffled(kotlin.random.Random(System.nanoTime())).take(2)
            rerollsLeft = (rerollsLeft - 1).coerceAtLeast(0)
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

    val currentOmen = remember(activeBundle.birthOmenId) {
        BirthOmenCatalog.findOrDefault(activeBundle.birthOmenId)
    }
    val omenAccent = currentOmen.themedAccent()

    BackHandler(enabled = step > 0 || canDismiss) {
        if (step > 0) step-- else if (canDismiss) onDismiss()
    }

    val inkDropAnim = remember { Animatable(1f) }
    val scrollUnrollAnim = remember { Animatable(if (reducedMotion) 1f else 0.12f) }

    val dropletVectors = remember {
        List(5) { i ->
            val angle = (i * 72.0) * Math.PI / 180.0
            cos(angle).toFloat() to sin(angle).toFloat()
        }
    }

    LaunchedEffect(step) {
        if (step == 2 && !reducedMotion) {
            inkDropAnim.snapTo(0.15f)
            inkDropAnim.animateTo(1f, tween(WuxiaMotion.SlowMs))
        }
        if (step == 4) {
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

    val stepTitles = when (lang) {
        AppLanguage.ARABIC -> listOf("الهوية", "الأصل", "الطالع", "المصير", "الميثاق")
        AppLanguage.ENGLISH -> listOf("Identity", "Origin", "Omen", "Destiny", "Charter")
        AppLanguage.CHINESE -> listOf("名讳", "出身", "吉兆", "命格", "契约")
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val horizontalPad = if (maxWidth < 600.dp) 12.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = horizontalPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Imperial Wizard Header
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
                SealStamp(text = "命", size = 32.dp, rotationDeg = -5f)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.new_life_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${stepTitles[step]} · ${formatNumber(step + 1, arabicNumerals)} / ${formatNumber(5, arabicNumerals)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
            }

            // Interactive 5-Step Seal Stepper
            WuxiaSurfaceCard(
                elevated = false,
                borderColor = palette.accentGold.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stepTitles.forEachIndexed { idx, label ->
                        val isCurrent = idx == step
                        val isCompleted = idx < step
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = idx <= step) {
                                    feedback.tapTick()
                                    step = idx
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isCurrent -> CinnabarPrimary
                                    isCompleted -> palette.accentGold.copy(alpha = 0.25f)
                                    else -> palette.elevated
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCurrent -> palette.accentGold
                                        isCompleted -> palette.accentGold.copy(alpha = 0.7f)
                                        else -> palette.hairline
                                    }
                                ),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = palette.accentGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Text(
                                            text = formatNumber(idx + 1, arabicNumerals),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) RicePaper else palette.textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) palette.accentGold else palette.textTertiary,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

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
                        // STEP 1: Name & Gender + Ornate Portrait Frame
                        0 -> {
                            ScrollCard(
                                accentColor = palette.accentGold,
                                backgroundColor = palette.surface.copy(alpha = 0.96f),
                                showCorners = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(114.dp)
                                            .clip(CircleShape)
                                            .background(palette.accentGold.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        WuxiaAvatar(character = previewChar, size = 98.dp)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "سجّل اسمك وهيئتك"
                                                AppLanguage.ENGLISH -> "Inscribe Name & Aspect"
                                                AppLanguage.CHINESE -> "题名立像"
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "يتشكل مظهرك الأولي تلقائياً مع اسمك وجنسك"
                                                AppLanguage.ENGLISH -> "Your likeness forms dynamically with your name and aspect"
                                                AppLanguage.CHINESE -> "容貌将随姓名与性别自动生成"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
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
                                            val selected = gender == g
                                            val label = when (lang) {
                                                AppLanguage.ARABIC -> g.labelAr
                                                AppLanguage.ENGLISH -> g.labelEn
                                                AppLanguage.CHINESE -> g.labelZh
                                            }
                                            Surface(
                                                onClick = {
                                                    feedback.tapTick()
                                                    gender = g
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) CinnabarPrimary.copy(alpha = 0.22f) else palette.elevated,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) palette.accentGold else palette.hairline
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 52.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (g == Gender.MALE) Icons.Default.Male else Icons.Default.Female,
                                                        contentDescription = null,
                                                        tint = if (selected) palette.accentGold else palette.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer8()
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (selected) palette.accentGold else palette.textPrimary,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Reincarnation Legacy Upgrades Card (spend earned Legacy Points before entering life)
                            WuxiaSurfaceCard(
                                elevated = false,
                                borderColor = palette.accentGold.copy(alpha = 0.50f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("creation_reincarnation_upgrades_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "تطويرات التناسخ الدائمة"
                                            } else {
                                                "Reincarnation Upgrades"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "نقاط الإرث: ${formatNumber(legacyPoints, arabicNumerals)}"
                                            } else {
                                                "Legacy: ${formatNumber(legacyPoints, arabicNumerals)}"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.positiveText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "تُكسب نقاط الإرث من إنجازات الحياة السابقة عند الموت أو إنهاء الحياة. حد المواهب هو ٣ كحد أقصى."
                                        } else {
                                            "Earn Legacy Points from past-life feats upon death or ending life. Maximum Talent cap is 3."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    ReincarnationUpgradeId.entries.forEach { upgrade ->
                                        val lvl = reincarnationUpgrades[upgrade.name] ?: 0
                                        val maxed = lvl >= upgrade.maxLevel
                                        val nextCost = upgrade.costForNextLevel(lvl)
                                        val canBuy = !maxed && legacyPoints >= nextCost
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.elevated,
                                            border = BorderStroke(0.6.dp, if (canBuy) palette.accentGold.copy(alpha = 0.55f) else palette.hairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "${upgrade.label(lang)} (${formatNumber(lvl, arabicNumerals)}/${formatNumber(upgrade.maxLevel, arabicNumerals)})",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = palette.textPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = if (lang == AppLanguage.ARABIC) upgrade.descAr else upgrade.descEn,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                WuxiaButton(
                                                    onClick = {
                                                        feedback.tapTick()
                                                        onPurchaseUpgrade(upgrade)
                                                    },
                                                    text = if (maxed) {
                                                        if (lang == AppLanguage.ARABIC) "مكتمل" else "MAX"
                                                    } else {
                                                        if (lang == AppLanguage.ARABIC) "تطوير ($nextCost)" else "Buy ($nextCost)"
                                                    },
                                                    variant = if (canBuy) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                                                    enabled = canBuy,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("creation_upgrade_reinc_${upgrade.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: Starting Region & 12 Origin Backgrounds (main stats only, zero spoilers)
                        1 -> {
                            WuxiaSurfaceCard(
                                elevated = true,
                                borderColor = palette.accentGold.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.starting_region_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold,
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
                                }
                            }

                            WuxiaSurfaceCard(
                                elevated = false,
                                borderColor = palette.accentGold.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "اختر خلفيتك (١٢ أصلاً)"
                                            AppLanguage.ENGLISH -> "Choose Origin Background (12 Origins)"
                                            AppLanguage.CHINESE -> "选择出身背景（12种出身）"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics { heading() }
                                    )

                                    // 2-column grid of Origin Background tiles
                                    val chunkedBgs = remember { CharacterBackground.entries.chunked(2) }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        chunkedBgs.forEach { rowBgs ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                rowBgs.forEach { bg ->
                                                    val isSelected = selectedBackground == bg
                                                    Surface(
                                                        onClick = {
                                                            feedback.tapTick()
                                                            selectedBackground = bg
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (isSelected) CinnabarPrimary.copy(alpha = 0.22f) else palette.elevated,
                                                        border = BorderStroke(
                                                            width = if (isSelected) 1.2.dp else 0.6.dp,
                                                            color = if (isSelected) palette.accentGold else palette.hairline
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 56.dp)
                                                            .testTag("bg_option_${bg.name}")
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            val bgName = when (lang) {
                                                                AppLanguage.ARABIC -> bg.labelAr
                                                                AppLanguage.ENGLISH -> bg.labelEn
                                                                AppLanguage.CHINESE -> bg.labelZh
                                                            }
                                                            Text(
                                                                text = bgName,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (isSelected) palette.accentGold else palette.textPrimary,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            val topStatHint = buildTopBackgroundDeltaHint(bg, lang, arabicNumerals)
                                                            Text(
                                                                text = topStatHint,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isSelected) palette.positiveText else palette.textTertiary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                if (rowBgs.size == 1) {
                                                    Box(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }

                                    // Selected Origin Main-Stat Preview (no Qi!)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val selectedBgName = when (lang) {
                                                AppLanguage.ARABIC -> selectedBackground.labelAr
                                                AppLanguage.ENGLISH -> selectedBackground.labelEn
                                                AppLanguage.CHINESE -> selectedBackground.labelZh
                                            }
                                            Text(
                                                text = selectedBgName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.accentGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) selectedBackground.summaryAr else selectedBackground.summaryEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                StatEffectPill(
                                                    label = if (lang == AppLanguage.ARABIC) "الصحة" else "Health",
                                                    delta = selectedBackground.physiqueMod,
                                                    arabicNumerals = arabicNumerals
                                                )
                                                StatEffectPill(
                                                    label = if (lang == AppLanguage.ARABIC) "الذكاء" else "Smarts",
                                                    delta = selectedBackground.smartsMod,
                                                    arabicNumerals = arabicNumerals
                                                )
                                                StatEffectPill(
                                                    label = if (lang == AppLanguage.ARABIC) "الجاذبية" else "Charisma",
                                                    delta = selectedBackground.charismaMod,
                                                    arabicNumerals = arabicNumerals
                                                )
                                                StatEffectPill(
                                                    label = if (lang == AppLanguage.ARABIC) "الفضة" else "Silver",
                                                    delta = selectedBackground.silverMod.toInt(),
                                                    arabicNumerals = arabicNumerals
                                                )
                                                if (selectedBackground.reputationMod != 0) {
                                                    StatEffectPill(
                                                        label = if (lang == AppLanguage.ARABIC) "السمعة" else "Rep",
                                                        delta = selectedBackground.reputationMod,
                                                        arabicNumerals = arabicNumerals
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: Destiny Seed & Fated Omen Preview (Omen is rolled automatically as part of Destiny)
                        2 -> {
                            WuxiaSurfaceCard(
                                elevated = false,
                                borderColor = omenAccent.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "بذرة القدر وطالع الميلاد المقدّر"
                                            AppLanguage.ENGLISH -> "Destiny Seed & Fated Omen"
                                            AppLanguage.CHINESE -> "命格种子与天命吉兆"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics { heading() }
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "لا يُختار طالع الميلاد يدوياً؛ بل يتشكّل قدراً مع جذرك الروحي ونجم مصيرك في المرحلة التالية عند تدوير القدر."
                                                AppLanguage.ENGLISH -> "Your Birth Omen cannot be hand-picked—it is woven by fate alongside your Spiritual Root and Fate Star in the next step."
                                                AppLanguage.CHINESE -> "生辰吉兆不可自选，将在下一步随灵根与命星一同天命注定。"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    // Destiny Seed Ink-Drop Altar Preview
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(1.dp, omenAccent.copy(alpha = 0.6f)),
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
                                                    .height(92.dp),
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
                                                                    omenAccent.copy(alpha = 0.42f),
                                                                    Color.Transparent
                                                                ),
                                                                center = Offset.Zero,
                                                                radius = dropletRadius
                                                            )
                                                            val ringStroke = Stroke(width = 1.2.dp.toPx())
                                                            val ringColor = omenAccent.copy(alpha = 0.52f)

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
                                                FateStarVectorEmblem(tint = omenAccent, size = 44.dp)
                                            }

                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "مرآة الطالع المقدّر"
                                                    AppLanguage.ENGLISH -> "Mirror of Fated Omen"
                                                    AppLanguage.CHINESE -> "天命星象仪"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = omenAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "اضغط التالي لكشف طالع ولادتك وجذرك الروحي وخطوط طولك المقدّرة لهذه البذرة."
                                                    AppLanguage.ENGLISH -> "Proceed to unveil the Birth Omen, Spiritual Root, Meridians, and Innate Talents sealed inside this seed."
                                                    AppLanguage.CHINESE -> "点击下一步，揭晓此种子所承载的天兆、灵根与经脉命格。"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            WuxiaButton(
                                                onClick = {
                                                    feedback.tapTick()
                                                    traits = Trait.entries.shuffled(kotlin.random.Random(System.nanoTime())).take(2)
                                                    scope.launch {
                                                        if (reducedMotion) inkDropAnim.snapTo(1f)
                                                        else {
                                                            inkDropAnim.snapTo(0.05f)
                                                            inkDropAnim.animateTo(1f, tween(WuxiaMotion.SlowMs))
                                                        }
                                                    }
                                                },
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "تمويج حبر البذرة"
                                                    AppLanguage.ENGLISH -> "Ripple Destiny Ink"
                                                    AppLanguage.CHINESE -> "激荡命格星墨"
                                                },
                                                icon = Icons.Default.AutoAwesome,
                                                variant = WuxiaButtonVariant.Secondary,
                                                modifier = Modifier.testTag("cast_destiny_roll_button")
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

                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "البذرة الفعالة: ${formatNumber(effectiveSeed, arabicNumerals)}"
                                            AppLanguage.ENGLISH -> "Active Seed: ${formatNumber(effectiveSeed, arabicNumerals)}"
                                            AppLanguage.CHINESE -> "当前命格种子：${formatNumber(effectiveSeed, arabicNumerals)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.positiveText
                                    )
                                }
                            }
                        }

                        // STEP 4: Visual Destiny Region — Fated Omen + Dynamic Root Altar + Meridian Stepper + Fate Star + Talents
                        3 -> {
                            val rootProfile = activeBundle.rootProfile
                            val hasRoot = rootProfile.hasRoot()
                            val rootTheme = remember(rootProfile) { rootThemePalette(rootProfile) }
                            val absorbPct = (rootProfile.quality.captureRateMod * 100).toInt()
                            val controlPct = (rootProfile.quality.controlMod * 100).toInt()

                            ScrollCard(
                                accentColor = if (hasRoot) rootTheme.primary else palette.accentGold,
                                backgroundColor = palette.surface.copy(alpha = 0.96f),
                                showCorners = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                            FateStarVectorEmblem(
                                                tint = if (hasRoot) rootTheme.primary else palette.accentGold,
                                                size = 30.dp
                                            )
                                            Column {
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "لوحة المصير والجذر الروحي"
                                                        AppLanguage.ENGLISH -> "Destiny, Omen & Spiritual Root"
                                                        AppLanguage.CHINESE -> "天命吉兆与灵根命格"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.accentGold,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.semantics { heading() }
                                                )
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "إعادة التدوير المتبقية: ${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                        AppLanguage.ENGLISH -> "Rerolls left: ${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                        AppLanguage.CHINESE -> "剩余重掷次数：${formatNumber(rerollsLeft, arabicNumerals)} / ${formatNumber(3, arabicNumerals)}"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textTertiary
                                                )
                                            }
                                        }
                                        WuxiaButton(
                                            onClick = triggerBundleReroll,
                                            text = if (lang == AppLanguage.ARABIC) "إعادة التدوير" else "Reroll",
                                            icon = Icons.Default.Casino,
                                            variant = WuxiaButtonVariant.Secondary,
                                            enabled = rerollsLeft > 0,
                                            showDisabledSeal = rerollsLeft == 0,
                                            modifier = Modifier.testTag("reroll_destiny_bundle_button")
                                        )
                                    }

                                    CloudDivider()

                                    // 0) Fated Birth Omen Card
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(1.dp, omenAccent.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("fated_birth_omen_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(omenAccent.copy(alpha = 0.14f), Color.Transparent)
                                                    )
                                                )
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            BirthOmenVectorIcon(
                                                omenId = currentOmen.id,
                                                tint = omenAccent,
                                                size = 38.dp
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) "طالع الميلاد المقدّر" else "Fated Birth Omen",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = omenAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = currentOmen.name(lang),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = palette.textPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = currentOmen.lore(lang),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                                Text(
                                                    text = currentOmen.effectSummary(lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.positiveText,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    // 1) Dynamic Elemental Spiritual Root Altar Card
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(
                                            width = if (hasRoot) 1.3.dp else 0.8.dp,
                                            color = if (hasRoot) rootTheme.primary.copy(alpha = 0.85f) else palette.hairline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("birth_destiny_bundle_card")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(rootTheme.glow, Color.Transparent)
                                                    )
                                                )
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    RootElementVectorEmblem(
                                                        element = rootProfile.elements.firstOrNull(),
                                                        hasRoot = hasRoot,
                                                        tint = rootTheme.primary,
                                                        size = 38.dp
                                                    )
                                                    Column {
                                                        Text(
                                                            text = if (lang == AppLanguage.ARABIC) "١) الجذر الروحي" else "1) Spiritual Root",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = rootTheme.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = rootProfile.displayName(lang),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = if (hasRoot) rootTheme.primary else palette.textPrimary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = rootTheme.badgeBg,
                                                    border = BorderStroke(0.6.dp, rootTheme.primary.copy(alpha = 0.6f))
                                                ) {
                                                    Text(
                                                        text = "${rootProfile.quality.label(lang)} · ${formatNumber(rootProfile.purity, arabicNumerals)}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = rootTheme.primary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) rootProfile.descAr else rootProfile.descEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary
                                            )

                                            if (hasRoot) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    rootProfile.elements.forEach { el ->
                                                        val elColor = elementColor(el)
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = elColor.copy(alpha = 0.16f),
                                                            border = BorderStroke(0.6.dp, elColor.copy(alpha = 0.6f))
                                                        ) {
                                                            Text(
                                                                text = if (lang == AppLanguage.ARABIC) el.labelAr else el.labelEn,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = elColor,
                                                                fontWeight = FontWeight.SemiBold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = rootTheme.badgeBg,
                                                        border = BorderStroke(0.6.dp, rootTheme.primary.copy(alpha = 0.45f))
                                                    ) {
                                                        Text(
                                                            text = if (lang == AppLanguage.ARABIC) {
                                                                "الالتقاط ${formatNumber(absorbPct, arabicNumerals)}% · التحكم ${formatNumber(controlPct, arabicNumerals)}%"
                                                            } else {
                                                                "Capture ${formatNumber(absorbPct, arabicNumerals)}% · Control ${formatNumber(controlPct, arabicNumerals)}%"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = rootTheme.primary,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    "التأثير: ${rootProfile.effectsSummaryAr}"
                                                } else {
                                                    "Effect: ${rootProfile.effectsSummaryEn}"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (hasRoot) rootTheme.primary else palette.textSecondary,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    "القيود: ${rootProfile.weaknessesAr}"
                                                } else {
                                                    "Limits: ${rootProfile.weaknessesEn}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.warningText
                                            )
                                        }
                                    }

                                    // 2) Meridian Opening Stage Card (Visual Stepper + Efficiency & Effects)
                                    val mProfile = activeBundle.meridianProfile
                                    val mStage = mProfile.stage
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.50f)),
                                        modifier = Modifier.fillMaxWidth()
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
                                                    MeridianVectorEmblem(
                                                        stageOrder = mStage.order,
                                                        tint = palette.accentGold,
                                                        size = 30.dp
                                                    )
                                                    Column {
                                                        Text(
                                                            text = if (lang == AppLanguage.ARABIC) {
                                                                "٢) مرحلة فتح خطوط الطول (${formatNumber(mStage.order, arabicNumerals)}/٤)"
                                                            } else {
                                                                "2) Meridian Opening (${mStage.order}/4)"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.accentGold,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = mStage.label(lang),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = palette.textPrimary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = palette.surface,
                                                    border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                                                ) {
                                                    Text(
                                                        text = if (lang == AppLanguage.ARABIC) {
                                                            "نفاذية ${formatNumber((mStage.qiPassEfficiency * 100).toInt(), arabicNumerals)}% · ثبات ${formatNumber(mProfile.controlStability, arabicNumerals)}%"
                                                        } else {
                                                            "Flow ${(mStage.qiPassEfficiency * 100).toInt()}% · Stab ${mProfile.controlStability}%"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.accentGold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MeridianStage.entries.forEach { st ->
                                                    val reached = mStage.order >= st.order
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(
                                                                if (reached) palette.accentGold
                                                                else palette.surface
                                                            )
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    "المسموح: ${mStage.allowedAr}"
                                                } else {
                                                    "Unlocked: ${mStage.allowedEn}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.positiveText
                                            )
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    "للانتقال للمرحلة التالية: ${mStage.nextReqAr}"
                                                } else {
                                                    "Next stage: ${mStage.nextReqEn}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }

                                    // 3) Fate Star Card
                                    val fate = activeBundle.fateStar
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevated,
                                        border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            FateStarVectorEmblem(tint = palette.accentGold, size = 30.dp)
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) "٣) نجم المصير" else "3) Fate Star",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accentGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = fate.name(lang),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = palette.textPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) fate.descAr else fate.descEn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) "الأثر الخفي: ${fate.omenHintAr}" else "Omen Hint: ${fate.omenHintEn}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accentGold
                                                )
                                            }
                                        }
                                    }

                                    // 4) Innate Talents (7 distinct rarity card themes + tap for full dossier)
                                    var inspectedTalent by remember { mutableStateOf<InnateTalentSpec?>(null) }
                                    inspectedTalent?.let { tSpec ->
                                        TalentDetailDialog(spec = tSpec, onDismiss = { inspectedTalent = null })
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) "٤) المواهب الفطرية وتأثيراتها (اضغط للتفاصيل)" else "4) Innate Talents & Concrete Effects (Tap for Dossier)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        activeBundle.innateTalentIds.forEach { tid ->
                                            val spec = BirthAndPhysiqueCatalog.specFor(tid)
                                            val rStyle = talentRarityStyle(spec.rarity)
                                            val isApex = spec.rarity == TalentRarity.APEX
                                            Surface(
                                                shape = RoundedCornerShape(if (isApex) 14.dp else 11.dp),
                                                color = rStyle.cardTint,
                                                border = BorderStroke(
                                                    rStyle.borderWidthDp.dp,
                                                    rStyle.borderColor.copy(alpha = if (isApex) 0.92f else 0.72f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable {
                                                        feedback.tapTick()
                                                        inspectedTalent = spec
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                colors = if (isApex) {
                                                                    listOf(
                                                                        rStyle.secondaryGlow,
                                                                        Color(0xFFFFD166).copy(alpha = 0.14f),
                                                                        Color.Transparent
                                                                    )
                                                                } else {
                                                                    listOf(rStyle.secondaryGlow, Color.Transparent)
                                                                }
                                                            )
                                                        )
                                                        .padding(11.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                                            SealStamp(text = rStyle.sealGlyph, size = 24.dp, rotationDeg = -4f)
                                                            Text(
                                                                text = spec.name(lang),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = if (isApex) Color(0xFFFFD166) else palette.textPrimary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = rStyle.badgeBg,
                                                            border = BorderStroke(0.6.dp, rStyle.borderColor.copy(alpha = 0.65f))
                                                        ) {
                                                            Text(
                                                                text = spec.rarity.label(lang),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isApex) Color(0xFFFFD166) else rStyle.borderColor,
                                                                fontWeight = FontWeight.SemiBold,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = if (lang == AppLanguage.ARABIC) spec.visibleDescAr else spec.visibleDescEn,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                    Text(
                                                        text = if (lang == AppLanguage.ARABIC) {
                                                            "التأثير الفعلي: ${spec.mechanicalEffectAr}"
                                                        } else {
                                                            "Mechanical Effect: ${spec.mechanicalEffectEn}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.positiveText,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = if (lang == AppLanguage.ARABIC) {
                                                            "القيد: ${spec.limitsAndFlawsAr}"
                                                        } else {
                                                            "Limit: ${spec.limitsAndFlawsEn}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.warningText
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "ملاحظة: البنيات الجسدية المميزة لا تُمنح عند الولادة، وتفتح فقط عند بلوغ المرحلة ٤ أو عبر المسارات السرية."
                                        } else {
                                            "Note: Special Physiques never roll at birth—only at Stage 4 Celestial Meridians or rare hidden arcs."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textTertiary
                                    )
                                }
                            }
                        }

                        // STEP 5: Final Imperial Birth Chart Summary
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
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "ميثاق المولد والطالع"
                                                AppLanguage.ENGLISH -> "Imperial Birth Charter"
                                                AppLanguage.CHINESE -> "生辰命格卷轴"
                                            },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        WuxiaAvatar(character = previewChar, size = 86.dp)
                                        Text(
                                            text = name.ifBlank { "Lin Feng" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        CloudDivider()

                                        BirthChartRow(
                                            label = stringResource(R.string.starting_region_label),
                                            value = selectedRegion?.name(lang) ?: "Central Plains"
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "الخلفية"
                                                AppLanguage.ENGLISH -> "Background"
                                                AppLanguage.CHINESE -> "出身"
                                            },
                                            value = when (lang) {
                                                AppLanguage.ARABIC -> selectedBackground.labelAr
                                                AppLanguage.ENGLISH -> selectedBackground.labelEn
                                                AppLanguage.CHINESE -> selectedBackground.labelZh
                                            }
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "طابع الميلاد"
                                                    AppLanguage.ENGLISH -> "Birth Omen"
                                                    AppLanguage.CHINESE -> "生辰吉兆"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textTertiary
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                BirthOmenVectorIcon(
                                                    omenId = currentOmen.id,
                                                    tint = omenAccent,
                                                    size = 20.dp
                                                )
                                                Text(
                                                    text = currentOmen.name(lang),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.textPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "١) الجذر الروحي"
                                                AppLanguage.ENGLISH -> "1) Spiritual Root"
                                                AppLanguage.CHINESE -> "1) 灵根"
                                            },
                                            value = "${activeBundle.rootProfile.displayName(lang)} (${activeBundle.rootProfile.quality.label(lang)})"
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "٢) خطوط الطول"
                                                AppLanguage.ENGLISH -> "2) Meridians"
                                                AppLanguage.CHINESE -> "2) 经脉"
                                            },
                                            value = activeBundle.meridianProfile.stage.label(lang)
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "٣) المواهب الفطرية"
                                                AppLanguage.ENGLISH -> "3) Innate Talents"
                                                AppLanguage.CHINESE -> "3) 天赋"
                                            },
                                            value = activeBundle.innateTalentIds.joinToString(" · ") {
                                                BirthAndPhysiqueCatalog.specFor(it).name(lang)
                                            }
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "٤) نجم المصير"
                                                AppLanguage.ENGLISH -> "4) Fate Star"
                                                AppLanguage.CHINESE -> "4) 命星"
                                            },
                                            value = activeBundle.fateStar.name(lang)
                                        )
                                        BirthChartRow(
                                            label = when (lang) {
                                                AppLanguage.ARABIC -> "البذرة"
                                                AppLanguage.ENGLISH -> "Seed"
                                                AppLanguage.CHINESE -> "命格种子"
                                            },
                                            value = formatNumber(effectiveSeed, arabicNumerals)
                                        )

                                        CloudDivider()

                                        val (chronicleAr, chronicleEn) = remember(
                                            name, selectedBackground, activeBundle
                                        ) {
                                            birthDestinyEngine.buildBirthNarratives(
                                                name = name.ifBlank { "Lin Feng" },
                                                background = selectedBackground,
                                                root = activeBundle.rootProfile,
                                                meridian = activeBundle.meridianProfile,
                                                talentIds = activeBundle.innateTalentIds,
                                                fateStar = activeBundle.fateStar,
                                                baseHealth = (85 + selectedBackground.physiqueMod).coerceIn(50, 100),
                                                baseSmarts = (55 + selectedBackground.smartsMod).coerceIn(15, 100)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.elevated,
                                            border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth().testTag("birth_chronicle_preview")
                                        ) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) chronicleAr else chronicleEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Wizard Navigation Controls
            HorizontalDivider(color = palette.hairline)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    WuxiaButton(
                        onClick = { step-- },
                        text = when (lang) {
                            AppLanguage.ARABIC -> "السابق"
                            AppLanguage.ENGLISH -> "Previous"
                            AppLanguage.CHINESE -> "上一步"
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        variant = WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    )
                }
                if (step < 4) {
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
                            .weight(if (step > 0) 1.4f else 1f)
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("creator_next_button")
                    )
                } else {
                    WuxiaButton(
                        onClick = {
                            val region = selectedRegion ?: return@WuxiaButton
                            val omenTriple = Triple(
                                "Birth Omen (${currentOmen.nameEn}): ${currentOmen.effectEn}",
                                "طالع الميلاد (${currentOmen.nameAr}): ${currentOmen.effectAr}",
                                "生辰吉兆（${currentOmen.nameZh}）：${currentOmen.effectEn}"
                            )
                            onStartNewLife(
                                name.ifBlank { "Lin Feng" },
                                gender,
                                region,
                                traits,
                                effectiveSeed,
                                0L,
                                omenTriple,
                                selectedBackground,
                                activeBundle.rootProfile.toLegacyRootType(),
                                activeBundle,
                                rerollsUsed,
                                rerollsLeft,
                                currentOmen.id
                            )
                        },
                        text = stringResource(R.string.start_journey),
                        icon = Icons.Default.Check,
                        variant = WuxiaButtonVariant.Primary,
                        enabled = selectedRegion != null,
                        modifier = Modifier
                            .weight(1.6f)
                            .heightIn(min = 52.dp)
                            .testTag("start_journey_button")
                    )
                }
            }
        }
    }
}
