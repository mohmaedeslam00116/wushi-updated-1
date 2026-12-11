package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.db.SaveMetadataEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.NpcRelationship
import com.example.data.model.RegionInfo
import com.example.data.model.ReincarnationUpgradeId
import com.example.data.model.RelationshipType
import com.example.data.model.Trait
import com.example.domain.engine.DantianAndSoulEngine
import com.example.domain.engine.LegacyAndGossipEngine
import com.example.domain.engine.ReincarnationResult
import com.example.domain.engine.VesselCandidate
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewLifeDialog(
    regions: List<RegionInfo>,
    saveSlots: List<SaveMetadataEntity>,
    canDismiss: Boolean,
    onStartNewLife: (String, Gender, RegionInfo, List<Trait>, Long?) -> Unit,
    onLoadSlot: (String) -> Unit,
    onDeleteSlot: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    var name by remember { mutableStateOf("Lin Feng") }
    var gender by remember { mutableStateOf(Gender.MALE) }
    var selectedRegion by remember(regions) { mutableStateOf(regions.firstOrNull()) }
    var traits by remember { mutableStateOf(Trait.entries.shuffled().take(2)) }
    var seedInput by remember { mutableStateOf("") }
    val deleteLabel = when (lang) {
        AppLanguage.ARABIC -> "حذف الحفظ"
        AppLanguage.ENGLISH -> "Delete save"
        AppLanguage.CHINESE -> "删除存档"
    }

    WuxiaDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = canDismiss, dismissOnClickOutside = canDismiss)
    ) {
        WuxiaSurfaceCard(
            elevated = false,
            borderColor = palette.accentGold.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SealStamp(text = "命", size = 32.dp, rotationDeg = -5f)
                    Text(
                        text = stringResource(R.string.new_life_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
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
                    color = palette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            modifier = Modifier.testTag("new_life_gender_${g.name.lowercase()}"),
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

                if (regions.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.starting_region_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        regions.forEach { reg ->
                            FilterChip(
                                selected = selectedRegion?.id == reg.id,
                                onClick = {
                                    feedback.tapTick()
                                    selectedRegion = reg
                                },
                                modifier = Modifier.testTag("new_life_region_${reg.id}"),
                                label = { Text(reg.name(lang), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold,
                                    selectedLabelColor = InkBase,
                                    containerColor = palette.elevated,
                                    labelColor = palette.textSecondary
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.traits_rolled_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    WuxiaButton(
                        onClick = { traits = Trait.entries.shuffled(Random(System.nanoTime())).take(2) },
                        text = stringResource(R.string.reroll_traits),
                        icon = Icons.Default.Casino,
                        variant = WuxiaButtonVariant.Secondary,
                        modifier = Modifier.testTag("reroll_traits_button")
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    traits.forEach { t ->
                        val label = when (lang) {
                            AppLanguage.ARABIC -> t.labelAr
                            AppLanguage.ENGLISH -> t.labelEn
                            AppLanguage.CHINESE -> t.labelZh
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(label, color = palette.accentGold) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = palette.elevated),
                            border = BorderStroke(0.5.dp, palette.hairline)
                        )
                    }
                }

                OutlinedTextField(
                    value = seedInput,
                    onValueChange = { seedInput = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = { Text(stringResource(R.string.custom_seed_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_seed_input")
                )

                WuxiaButton(
                    onClick = {
                        val region = selectedRegion ?: return@WuxiaButton
                        val parsedSeed = seedInput.toLongOrNull()
                        onStartNewLife(name, gender, region, traits, parsedSeed)
                    },
                    text = stringResource(R.string.start_journey),
                    variant = WuxiaButtonVariant.Primary,
                    enabled = selectedRegion != null,
                    showDisabledSeal = selectedRegion == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("start_journey_button")
                )

                if (saveSlots.isNotEmpty()) {
                    CloudDivider()
                    Text(
                        text = stringResource(R.string.load_saved_lives),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold
                    )
                    saveSlots.take(4).forEach { slot ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.elevated,
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.5.dp, palette.hairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.characterName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${stringResource(R.string.age_years, slot.currentAge)} · ${slot.realmLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textTertiary
                                    )
                                }
                                WuxiaButton(
                                    onClick = { onLoadSlot(slot.characterId) },
                                    text = stringResource(R.string.event_continue),
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier.testTag("load_slot_${slot.slotId}")
                                )
                                IconButton(
                                    onClick = {
                                        feedback.tapTick()
                                        onDeleteSlot(slot.slotId, slot.characterId)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_slot_${slot.slotId}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = deleteLabel, tint = palette.dangerText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BreakthroughResultDialog(
    result: BreakthroughResult,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val msg = when (lang) {
        AppLanguage.ARABIC -> result.summaryAr
        AppLanguage.ENGLISH -> result.summaryEn
        AppLanguage.CHINESE -> result.summaryZh
    }
    val accent = if (result.success) palette.accentGold else palette.dangerText
    WuxiaDialog(onDismissRequest = onDismiss) {
        WuxiaSurfaceCard(
            elevated = false,
            borderColor = accent.copy(alpha = 0.6f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cultivation_seal),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = if (result.success) stringResource(R.string.cultivation_breakthrough) else stringResource(R.string.qi_deviation_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    modifier = Modifier.semantics { heading() }
                )
                CloudDivider(color = accent.copy(alpha = 0.5f))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                WuxiaButton(
                    onClick = onDismiss,
                    text = stringResource(R.string.event_continue),
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("breakthrough_continue_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeathAndLegacyDialog(
    character: Character,
    legacyEngine: LegacyAndGossipEngine,
    onContinueAsHeir: (NpcRelationship) -> Unit,
    onStartNewLife: () -> Unit,
    vesselCandidates: List<VesselCandidate> = emptyList(),
    reincarnationResult: ReincarnationResult? = null,
    onAttemptRebirth: () -> Unit = {},
    onAttemptVessel: (VesselCandidate) -> Unit = {},
    onClearReincarnationResult: () -> Unit = {},
    legacyPoints: Int = 0,
    reincarnationUpgrades: Map<String, Int> = emptyMap(),
    onPurchaseUpgrade: (ReincarnationUpgradeId) -> Unit = {}
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val children = character.relationships.filter { it.type == RelationshipType.CHILD && it.isAlive }
    val taxSummary = remember(character) { legacyEngine.calculateInheritance(character) }
    val legacyBreakdown = remember(character) { legacyEngine.calculateLegacyBreakdown(character) }
    val soulEngine = remember { DantianAndSoulEngine() }
    val soul = character.expansion.soul
    val entryPower = soul.playerPowerAtReincarnationEntry ?: soulEngine.calculatePowerScore(character)
    val rebirthChancePct = (soulEngine.calculateReincarnationChance(character) * 100).toInt()

    val epitaph = remember(character.id, character.achievements, character.cultivation.realm, lang) {
        generateDeathEpitaph(character, lang)
    }

    var showLegacy by remember(character.id, reducedMotion) { mutableStateOf(reducedMotion) }
    val inkFade = remember(character.id, reducedMotion) {
        androidx.compose.animation.core.Animatable(if (reducedMotion) 0.90f else 0f)
    }

    androidx.compose.runtime.LaunchedEffect(character.id, reducedMotion) {
        if (reducedMotion) {
            inkFade.snapTo(0.90f)
            showLegacy = true
            return@LaunchedEffect
        }
        inkFade.snapTo(0f)
        inkFade.animateTo(
            targetValue = 0.90f,
            animationSpec = androidx.compose.animation.core.tween(1600, easing = WuxiaMotion.SlowEasing)
        )
        kotlinx.coroutines.delay(950L)
        showLegacy = true
    }

    val birthStr = formatNumber(character.birthYear, arabicNumerals)
    val deathStr = formatNumber(character.birthYear + character.currentAge, arabicNumerals)

    WuxiaDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(InkBase.copy(alpha = 0.88f + inkFade.value * 0.10f))
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!showLegacy) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            feedback.tapTick()
                            showLegacy = true
                        }
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SealStamp(text = "終", size = 40.dp, rotationDeg = -6f)
                    WuxiaAvatar(
                        character = character,
                        size = 116.dp,
                        inkFadeProgress = inkFade.value
                    )
                    Text(
                        text = "${character.name} · $birthStr–$deathStr",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary.copy(alpha = (1f - inkFade.value * 0.35f).coerceIn(0.4f, 1f)),
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "\"$epitaph\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    character.causeOfDeath?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textTertiary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "اضغط للانتقال إلى سجل الإرث"
                            AppLanguage.ENGLISH -> "Tap to enter the Legacy Hall"
                            AppLanguage.CHINESE -> "轻触步入宗祠承嗣"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
            } else {
                AnimatedVisibility(visible = true, enter = fadeIn(WuxiaMotion.slowSpec(reducedMotion))) {
                    WuxiaSurfaceCard(
                        elevated = false,
                        borderColor = palette.accentGold.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WuxiaAvatar(
                                    character = character,
                                    size = 54.dp,
                                    inkFadeProgress = 0.78f
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.death_title),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.accentGold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = "${character.name} ($birthStr–$deathStr) · ${stringResource(R.string.age_years, character.currentAge)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                }
                                SealStamp(text = "終", size = 32.dp, rotationDeg = -5f)
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.elevated,
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "\"$epitaph\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.accentGold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            character.causeOfDeath?.let {
                                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = palette.dangerText)
                            }
                            Text(
                                text = character.cultivation.displayName(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )

                            if (character.ribbons.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    character.ribbons.forEach { r ->
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(r, color = palette.accentGold) },
                                            colors = AssistChipDefaults.assistChipColors(containerColor = palette.elevated),
                                            border = BorderStroke(0.5.dp, palette.hairline)
                                        )
                                    }
                                }
                            }

                            CloudDivider()

                            if (children.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.death_tax_summary),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.accentGold
                                )
                                val grossStr = formatNumber(taxSummary.grossWealth, arabicNumerals)
                                val netStr = formatNumber(taxSummary.netWealth, arabicNumerals)
                                val taxStr = formatNumber(taxSummary.wealthTax, arabicNumerals)
                                val techStr = formatNumber(taxSummary.inheritedTechniquesCount, arabicNumerals)
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الثروة: $grossStr ← $netStr (الضريبة: $taxStr) · التقنيات الموروثة: $techStr"
                                        AppLanguage.ENGLISH -> "Wealth: $grossStr → $netStr (Tax: $taxStr) · Inherited Techs: $techStr"
                                        AppLanguage.CHINESE -> "遗产：$grossStr → $netStr（税赋：$taxStr）· 传承功法：$techStr"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = stringResource(R.string.death_select_heir),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                                children.forEach { child ->
                                    WuxiaButton(
                                        onClick = { onContinueAsHeir(child) },
                                        text = "${child.name} (${stringResource(R.string.age_years, child.age)})",
                                        variant = WuxiaButtonVariant.Secondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("heir_button_${child.npcId}")
                                    )
                                }
                            }

                            CloudDivider()

                            // Soul Cultivation Reincarnation Panel (Rules 16.1 - 16.6)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("death_soul_reincarnation_panel")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val soulRealmLabel = when (lang) {
                                        AppLanguage.ARABIC -> soul.soulRealm.labelAr
                                        AppLanguage.ENGLISH -> soul.soulRealm.labelEn
                                        AppLanguage.CHINESE -> soul.soulRealm.labelZh
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "تناسخ الروح — المرتبة ${formatNumber(soul.rank, arabicNumerals)}: $soulRealmLabel"
                                        } else {
                                            "Soul Reincarnation — Rank ${formatNumber(soul.rank, arabicNumerals)}: $soulRealmLabel"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accentGold
                                    )

                                    reincarnationResult?.let { res ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (res.succeeded) palette.positiveText.copy(alpha = 0.14f) else palette.dangerText.copy(alpha = 0.14f),
                                            border = BorderStroke(0.6.dp, if (res.succeeded) palette.positiveText else palette.dangerText),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onClearReincarnationResult() }
                                                .testTag("reincarnation_feedback_banner")
                                        ) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (res.succeeded) palette.positiveText else palette.dangerText,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    if (soul.rank < 5) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "مراتب الروح ١–٤ مخصّصة للدفاع ضد الهجمات الروحية فقط ولا تسمح بالتناسخ بعد الموت (يُفتح من المرتبة ٥)."
                                            } else {
                                                "Soul Ranks 1-4 defend against soul attacks only and cannot trigger reincarnation after death (unlocks at Rank 5)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.testTag("reincarnation_blocked_notice")
                                        )
                                    } else {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "فرصة التناسخ الحالية: ${formatNumber(rebirthChancePct, arabicNumerals)}% (أقل من ١٠٠٪ — غير مضمونة) · قوتك عند دخول الدورة: ${formatNumber(entryPower, arabicNumerals)}"
                                            } else {
                                                "Rebirth Odds: ${formatNumber(rebirthChancePct, arabicNumerals)}% (<100%, not guaranteed) · Entry Power: ${formatNumber(entryPower, arabicNumerals)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )

                                        WuxiaButton(
                                            onClick = onAttemptRebirth,
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "محاولة التناسخ عبر صدى الروح (${formatNumber(rebirthChancePct, arabicNumerals)}%)"
                                            } else {
                                                "Attempt Soul Echo Rebirth (${formatNumber(rebirthChancePct, arabicNumerals)}%)"
                                            },
                                            variant = WuxiaButtonVariant.Secondary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("attempt_soul_rebirth_button")
                                        )

                                        if (soul.rank >= 8 && vesselCandidates.isNotEmpty()) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) {
                                                    if (soul.rank >= 12) "أوعية التناسخ (الأجساد الميتة + الأجساد الحية الأضعف/المساوية):"
                                                    else "أوعية التناسخ (الأجساد الميتة الصالحة):"
                                                } else {
                                                    if (soul.rank >= 12) "Vessel Candidates (Deceased + Weaker/Equal Living Hosts):"
                                                    else "Vessel Candidates (Suitable Deceased Bodies):"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.accentGold
                                            )
                                            vesselCandidates.forEach { vessel ->
                                                val forbiddenLiving = vessel.isLiving && (vessel.hostPowerBeforeCycle > entryPower || vessel.hasProtectiveSeal)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = palette.surface,
                                                    border = BorderStroke(
                                                        0.6.dp,
                                                        if (forbiddenLiving) palette.dangerText.copy(alpha = 0.45f) else palette.hairline
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("vessel_card_${vessel.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "${vessel.name} · ${if (lang == AppLanguage.ARABIC) vessel.realmLabelAr else vessel.realmLabelEn}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (forbiddenLiving) palette.textTertiary else palette.textPrimary
                                                        )
                                                        Text(
                                                            text = if (lang == AppLanguage.ARABIC) {
                                                                "${vessel.conditionAr} (قوة الوعاء: ${formatNumber(vessel.hostPowerBeforeCycle, arabicNumerals)})"
                                                            } else {
                                                                "${vessel.conditionEn} (Host Power: ${formatNumber(vessel.hostPowerBeforeCycle, arabicNumerals)})"
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (forbiddenLiving) palette.dangerText else palette.textSecondary
                                                        )
                                                        WuxiaButton(
                                                            onClick = { onAttemptVessel(vessel) },
                                                            text = when {
                                                                forbiddenLiving -> if (lang == AppLanguage.ARABIC) "مرفوض — أقوى من قوتك أو محمي" else "Rejected — Stronger/Sealed Host"
                                                                vessel.isLiving -> if (lang == AppLanguage.ARABIC) "تلبّس الجسد الحي (مواجهة روحية)" else "Possess Living Vessel (Soul Clash)"
                                                                else -> if (lang == AppLanguage.ARABIC) "دخول هذا الجسد الميت" else "Enter Deceased Vessel"
                                                            },
                                                            enabled = !forbiddenLiving,
                                                            variant = if (forbiddenLiving) WuxiaButtonVariant.Secondary else WuxiaButtonVariant.Primary,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 48.dp)
                                                                .testTag("enter_vessel_${vessel.id}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            CloudDivider()

                            // Legacy Points Earned & Reincarnation Upgrades Shop
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.8.dp, palette.accentGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("death_reincarnation_upgrades_panel")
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
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "نقاط الإرث وتطويرات التناسخ"
                                            } else {
                                                "Legacy Points & Reincarnation Upgrades"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "الرصيد: ${formatNumber(legacyPoints, arabicNumerals)}"
                                            } else {
                                                "Balance: ${formatNumber(legacyPoints, arabicNumerals)}"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.positiveText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "إرث هذه الحياة: +${formatNumber(legacyBreakdown.totalPoints, arabicNumerals)} (رتبة ${formatNumber(legacyBreakdown.realmPoints, arabicNumerals)} · جسد/بوابات ${formatNumber(legacyBreakdown.bodyPoints + legacyBreakdown.gatesPoints, arabicNumerals)} · روح/إنجازات ${formatNumber(legacyBreakdown.soulPoints + legacyBreakdown.achievementPoints, arabicNumerals)})"
                                        } else {
                                            "Earned This Life: +${legacyBreakdown.totalPoints} (Realm ${legacyBreakdown.realmPoints} · Body/Gates ${legacyBreakdown.bodyPoints + legacyBreakdown.gatesPoints} · Soul/Feats ${legacyBreakdown.soulPoints + legacyBreakdown.achievementPoints})"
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
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.surface,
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
                                                    onClick = { onPurchaseUpgrade(upgrade) },
                                                    text = when {
                                                        maxed -> if (lang == AppLanguage.ARABIC) "أقصى" else "MAX"
                                                        else -> if (lang == AppLanguage.ARABIC) "تطوير ($nextCost)" else "Upgrade ($nextCost)"
                                                    },
                                                    variant = if (canBuy) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                                                    enabled = canBuy,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("upgrade_reinc_${upgrade.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            WuxiaButton(
                                onClick = onStartNewLife,
                                text = stringResource(R.string.death_new_life),
                                variant = WuxiaButtonVariant.Primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("reincarnate_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun generateDeathEpitaph(character: Character, lang: AppLanguage): String {
    val topFeat = character.achievements.maxByOrNull { it.unlockedAge }
    if (topFeat != null) {
        val featTitle = topFeat.title(lang)
        return when (lang) {
            AppLanguage.ARABIC -> "ذُكر اسمه في أرجاء الجيانغهو لإنجازه: $featTitle."
            AppLanguage.ENGLISH -> "Remembered across the Jianghu for: $featTitle."
            AppLanguage.CHINESE -> "名垂江湖，生平最盛之功莫过于：$featTitle。"
        }
    }
    val realmName = when (lang) {
        AppLanguage.ARABIC -> character.cultivation.realm.labelAr
        AppLanguage.ENGLISH -> character.cultivation.realm.labelEn
        AppLanguage.CHINESE -> character.cultivation.realm.labelZh
    }
    return when (lang) {
        AppLanguage.ARABIC -> "سار في طريق الفنون حتى بلغ مقام $realmName، ثم عاد رماده إلى الحبر والريح."
        AppLanguage.ENGLISH -> "Walked the martial Dao to $realmName before returning to ink and mountain mist."
        AppLanguage.CHINESE -> "修至${realmName}之境，终随江湖烟雨归于墨卷。"
    }
}
