package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BloodlineRecord
import com.example.data.model.Character
import com.example.data.model.InteractionAction
import com.example.data.model.NpcGoal
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.LocalRomanceIntensity
import com.example.ui.audio.LocalViolenceIntensity
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private enum class InteractionIntent(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val icon: ImageVector
) {
    FRIENDLY("Friendly", "ودي", "友好", Icons.Default.Forum),
    ROMANTIC("Romantic", "عاطفي", "情缘", Icons.Default.Favorite),
    HOSTILE("Hostile", "عدائي", "交锋", Icons.Default.SportsMartialArts),
    BUSINESS("Business", "أعمال", "往来", Icons.Default.BusinessCenter),
    MENTORING("Mentoring", "توجيه", "授业", Icons.Default.School);

    @Composable
    fun accentColor(): Color {
        val palette = WuxiaTheme.colors
        return when (this) {
            FRIENDLY -> palette.positiveText
            ROMANTIC -> if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
            HOSTILE -> palette.dangerText
            BUSINESS -> palette.accentGold
            MENTORING -> palette.warningText
        }
    }
}

private data class IntentActionItem(
    val title: String,
    val previewEffect: String,
    val costLabel: String,
    val enabled: Boolean = true,
    val variant: WuxiaButtonVariant = WuxiaButtonVariant.Secondary,
    val onClick: () -> Unit
)

/**
 * Compact NPC Detail inspector shared by the phone BottomSheet and tablet two-pane right panel.
 * Displays compact identity + meter, segmented intent tabs (Friendly / Romantic / Hostile /
 * Business / Mentoring), and collapsible bio/memories.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NpcDetailInspector(
    character: Character,
    npc: NpcRelationship,
    sects: List<SectInfo>,
    onInteract: (String, InteractionAction) -> Unit,
    onProposeMarriage: (String) -> Unit,
    onHaveChild: () -> Unit,
    onSendChildToSect: (String, String) -> Unit,
    onSparDuel: (NpcRelationship) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val romanceIntensity = LocalRomanceIntensity.current
    val violenceIntensity = LocalViolenceIntensity.current
    val feedback = rememberWuxiaFeedback()

    var selectedIntent by remember(npc.npcId) { mutableStateOf(InteractionIntent.FRIENDLY) }
    var showBioAndMemories by remember(npc.npcId) { mutableStateOf(false) }

    val typeLabel = when (lang) {
        AppLanguage.ARABIC -> npc.type.labelAr
        AppLanguage.ENGLISH -> npc.type.labelEn
        AppLanguage.CHINESE -> npc.type.labelZh
    }
    val realmLabel = when (lang) {
        AppLanguage.ARABIC -> npc.cultivationRealm.labelAr
        AppLanguage.ENGLISH -> npc.cultivationRealm.labelEn
        AppLanguage.CHINESE -> npc.cultivationRealm.labelZh
    }
    val sectName = npc.sectId?.let { sid -> sects.find { it.id == sid }?.name(lang) ?: sid }
    val relColor = relationshipTypeColor(npc.type, palette)
    val ageText = formatNumber(npc.age, arabicNumerals)
    val localizedAge = when (lang) {
        AppLanguage.ARABIC -> "$ageText سنة"
        AppLanguage.ENGLISH -> "$ageText yrs"
        AppLanguage.CHINESE -> "${ageText}岁"
    }

    val goalDiscovered = npc.meter >= 25 || npc.history.size >= 2 || npc.type in listOf(
        RelationshipType.FAMILY,
        RelationshipType.PARENT,
        RelationshipType.SIBLING,
        RelationshipType.SPOUSE,
        RelationshipType.CHILD,
        RelationshipType.MASTER
    )
    val goalEnum = runCatching { NpcGoal.valueOf(npc.goal.uppercase()) }.getOrDefault(NpcGoal.CULTIVATION)
    val goalLabel = when (lang) {
        AppLanguage.ARABIC -> goalEnum.labelAr
        AppLanguage.ENGLISH -> goalEnum.labelEn
        AppLanguage.CHINESE -> goalEnum.labelZh
    }
    val bioText = remember(npc, lang, sectName, arabicNumerals) {
        val sectClause = sectName?.let {
            when (lang) {
                AppLanguage.ARABIC -> "ينتمي إلى $it"
                AppLanguage.ENGLISH -> "aligned with $it"
                AppLanguage.CHINESE -> "出身$it"
            }
        } ?: when (lang) {
            AppLanguage.ARABIC -> "يجوب الجيانغهو حراً"
            AppLanguage.ENGLISH -> "wandering the Jianghu independently"
            AppLanguage.CHINESE -> "独行江湖"
        }
        when (lang) {
            AppLanguage.ARABIC -> "$typeLabel في عمر $ageText، يبلغ مقام $realmLabel وهو $sectClause."
            AppLanguage.ENGLISH -> "A $ageText-year-old $typeLabel cultivating at $realmLabel, currently $sectClause."
            AppLanguage.CHINESE -> "${ageText}岁的${typeLabel}，修为已至${realmLabel}，如今${sectClause}。"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("npc_detail_inspector"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Identity + Meter Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NpcAvatar(npc = npc, size = 50.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = npc.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() }
                    )
                    NpcStatusIconsRow(npc = npc)
                }
                val npcTitle = npc.title(lang)
                if (npcTitle.isNotBlank()) {
                    Text(
                        text = npcTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = relColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$typeLabel · $localizedAge · $realmLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatNumber(npc.meter, arabicNumerals),
                style = MaterialTheme.typography.titleMedium,
                color = relColor,
                fontWeight = FontWeight.Bold
            )
        }

        val npcBio = npc.bio(lang)
        if (npcBio.isNotBlank()) {
            Text(
                text = npcBio,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        HeartAndBladeMeter(npc = npc, compact = true)

        if (npc.isAlive) {
            // Segmented Intent Groups in ONE horizontal row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val availableIntents = InteractionIntent.entries.filter { intent ->
                    !(intent == InteractionIntent.ROMANTIC && romanceIntensity == 0)
                }
                availableIntents.forEach { intent ->
                    val iLabel = when (lang) {
                        AppLanguage.ARABIC -> intent.labelAr
                        AppLanguage.ENGLISH -> intent.labelEn
                        AppLanguage.CHINESE -> intent.labelZh
                    }
                    val selected = selectedIntent == intent
                    val accent = intent.accentColor()
                    FilterChip(
                        selected = selected,
                        onClick = {
                            feedback.tapTick()
                            selectedIntent = intent
                        },
                        leadingIcon = {
                            Icon(intent.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = {
                            Text(
                                text = iLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.25f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = palette.hairline,
                            selectedBorderColor = accent.copy(alpha = 0.6f),
                            borderWidth = 0.5.dp,
                            selectedBorderWidth = 0.8.dp
                        ),
                        modifier = Modifier.testTag("intent_chip_${intent.name}")
                    )
                }
            }

            val actions = buildIntentActions(
                intent = selectedIntent,
                character = character,
                npc = npc,
                sects = sects,
                lang = lang,
                arabicNumerals = arabicNumerals,
                violenceIntensity = violenceIntensity,
                onInteract = onInteract,
                onProposeMarriage = onProposeMarriage,
                onHaveChild = onHaveChild,
                onSendChildToSect = onSendChildToSect,
                onSparDuel = onSparDuel
            )

            if (actions.isEmpty()) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا تتوفر خيارات لهذه النية مع هذه الشخصية حالياً."
                        AppLanguage.ENGLISH -> "No actions available under this intent for this bond."
                        AppLanguage.CHINESE -> "当前关系尚无此类别的可行互动。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.forEachIndexed { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.elevated,
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.5.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text(item.previewEffect, style = MaterialTheme.typography.labelSmall, color = palette.positiveText)
                                    Text(item.costLabel, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                                }
                                WuxiaButton(
                                    onClick = item.onClick,
                                    text = stringResource(R.string.event_continue),
                                    variant = item.variant,
                                    enabled = item.enabled,
                                    showDisabledSeal = !item.enabled,
                                    modifier = Modifier.testTag("npc_action_${selectedIntent.name}_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Bio, Ambition & Memory Log disclosure row
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.elevated,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, palette.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    feedback.tapTick()
                    showBioAndMemories = !showBioAndMemories
                }
                .testTag("npc_bio_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "السيرة، الغاية والذكريات"
                            AppLanguage.ENGLISH -> "Bio, Ambition & Memory Log"
                            AppLanguage.CHINESE -> "生平、志向与往事"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                }
                Icon(
                    imageVector = if (showBioAndMemories) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = palette.accentGold
                )
            }
        }

        AnimatedVisibility(
            visible = showBioAndMemories,
            enter = expandVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeIn(WuxiaMotion.fastSpec(reducedMotion)),
            exit = shrinkVertically(WuxiaMotion.fastSpec(reducedMotion)) + fadeOut(WuxiaMotion.fastSpec(reducedMotion))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(bioText, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (goalDiscovered) Icons.Default.AutoAwesome else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (goalDiscovered) palette.accentGold else palette.textTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (goalDiscovered) goalLabel else when (lang) {
                            AppLanguage.ARABIC -> "الغاية مخفية (+${formatNumber(25, arabicNumerals)})"
                            AppLanguage.ENGLISH -> "Ambition hidden (+${formatNumber(25, arabicNumerals)})"
                            AppLanguage.CHINESE -> "志向未明（需情义 +${formatNumber(25, arabicNumerals)}）"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (goalDiscovered) palette.accentGold else palette.textTertiary
                    )
                }
                if (npc.history.isNotEmpty()) {
                    CloudDivider()
                    npc.history.forEach { rec ->
                        val deltaNum = formatNumber(rec.delta, arabicNumerals)
                        val deltaStr = if (rec.delta >= 0) "+$deltaNum" else deltaNum
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatNumber(rec.age, arabicNumerals)}: ${rec.summary(lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = deltaStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rec.delta >= 0) palette.positiveText else palette.dangerText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-page NPC Detail screen (not a modal sheet) with BackHandler, bio, personality traits,
 * discovered goals, memory log, and intent-grouped interaction menu with cost & effect previews.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NpcDetailPage(
    character: Character,
    npc: NpcRelationship,
    sects: List<SectInfo>,
    onBack: () -> Unit,
    onInteract: (String, InteractionAction) -> Unit,
    onProposeMarriage: (String) -> Unit,
    onHaveChild: () -> Unit,
    onSendChildToSect: (String, String) -> Unit,
    onSparDuel: (NpcRelationship) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val romanceIntensity = LocalRomanceIntensity.current
    val violenceIntensity = LocalViolenceIntensity.current
    val feedback = rememberWuxiaFeedback()
    var selectedIntent by remember(npc.npcId) { mutableStateOf(InteractionIntent.FRIENDLY) }

    val typeLabel = when (lang) {
        AppLanguage.ARABIC -> npc.type.labelAr
        AppLanguage.ENGLISH -> npc.type.labelEn
        AppLanguage.CHINESE -> npc.type.labelZh
    }
    val realmLabel = when (lang) {
        AppLanguage.ARABIC -> npc.cultivationRealm.labelAr
        AppLanguage.ENGLISH -> npc.cultivationRealm.labelEn
        AppLanguage.CHINESE -> npc.cultivationRealm.labelZh
    }
    val sectName = npc.sectId?.let { sid -> sects.find { it.id == sid }?.name(lang) ?: sid }

    val goalDiscovered = npc.meter >= 25 || npc.history.size >= 2 || npc.type in listOf(
        RelationshipType.FAMILY,
        RelationshipType.PARENT,
        RelationshipType.SIBLING,
        RelationshipType.SPOUSE,
        RelationshipType.CHILD,
        RelationshipType.MASTER
    )
    val goalEnum = runCatching { NpcGoal.valueOf(npc.goal.uppercase()) }.getOrDefault(NpcGoal.CULTIVATION)
    val goalLabel = when (lang) {
        AppLanguage.ARABIC -> goalEnum.labelAr
        AppLanguage.ENGLISH -> goalEnum.labelEn
        AppLanguage.CHINESE -> goalEnum.labelZh
    }

    val ageText = formatNumber(npc.age, arabicNumerals)
    val bioText = remember(npc, lang, sectName, arabicNumerals) {
        val sectClause = sectName?.let {
            when (lang) {
                AppLanguage.ARABIC -> "ينتمي إلى $it"
                AppLanguage.ENGLISH -> "aligned with $it"
                AppLanguage.CHINESE -> "出身$it"
            }
        } ?: when (lang) {
            AppLanguage.ARABIC -> "يجوب الجيانغهو حراً"
            AppLanguage.ENGLISH -> "wandering the Jianghu independently"
            AppLanguage.CHINESE -> "独行江湖"
        }
        when (lang) {
            AppLanguage.ARABIC -> "$typeLabel في عمر $ageText، يبلغ مقام $realmLabel وهو $sectClause."
            AppLanguage.ENGLISH -> "A $ageText-year-old $typeLabel cultivating at $realmLabel, currently $sectClause."
            AppLanguage.CHINESE -> "${ageText}岁的${typeLabel}，修为已至${realmLabel}，如今${sectClause}。"
        }
    }

    val relColor = relationshipTypeColor(npc.type, palette)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            item(key = "topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            feedback.tapTick()
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("npc_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = when (lang) {
                                AppLanguage.ARABIC -> "رجوع"
                                AppLanguage.ENGLISH -> "Back"
                                AppLanguage.CHINESE -> "返回"
                            },
                            tint = palette.accentGold
                        )
                    }
                    Text(
                        text = npc.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accentGold,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    NpcStatusIconsRow(npc = npc)
                }
            }

            // Hero Identity Card
            item(key = "hero") {
                WuxiaSurfaceCard(
                    elevated = true,
                    borderColor = relColor.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NpcAvatar(npc = npc, size = 76.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val localizedAge = when (lang) {
                                    AppLanguage.ARABIC -> "$ageText سنة"
                                    AppLanguage.ENGLISH -> "$ageText yrs"
                                    AppLanguage.CHINESE -> "${ageText}岁"
                                }
                                Text(
                                    text = "$typeLabel · $localizedAge",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                RealmAuraPill(realm = npc.cultivationRealm, label = realmLabel)
                                Text(
                                    text = "${npc.meterTier(lang)} (${formatNumber(npc.meter, arabicNumerals)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = relColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HeartAndBladeMeter(npc = npc)
                        CloudDivider()
                        Text(bioText, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

                        if (npc.traits.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                npc.traits.forEach { t ->
                                    val tLabel = when (lang) {
                                        AppLanguage.ARABIC -> t.labelAr
                                        AppLanguage.ENGLISH -> t.labelEn
                                        AppLanguage.CHINESE -> t.labelZh
                                    }
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(tLabel, style = MaterialTheme.typography.labelSmall, color = palette.accentGold) },
                                        colors = AssistChipDefaults.assistChipColors(containerColor = palette.base),
                                        border = BorderStroke(0.5.dp, palette.hairline)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Discovered Ambition / Goal
            item(key = "ambition") {
                WuxiaSurfaceCard(
                    borderColor = if (goalDiscovered) palette.accentGold.copy(alpha = 0.5f) else palette.hairline,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (goalDiscovered) Icons.Default.AutoAwesome else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (goalDiscovered) palette.accentGold else palette.textTertiary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الغاية المكتشفة"
                                    AppLanguage.ENGLISH -> "Discovered Ambition"
                                    AppLanguage.CHINESE -> "已探明志向"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textSecondary
                            )
                            Text(
                                text = if (goalDiscovered) goalLabel else when (lang) {
                                    AppLanguage.ARABIC -> "مخفية — عمّق العلاقة أو تحدّث أكثر لاكتشافها"
                                    AppLanguage.ENGLISH -> "Hidden — raise bond (+${formatNumber(25, arabicNumerals)}) or interact more to uncover"
                                    AppLanguage.CHINESE -> "尚未探明——加深交情或多次互动后方可洞悉"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (goalDiscovered) palette.accentGold else palette.textTertiary
                            )
                        }
                    }
                }
            }

            // Interaction Menu Grouped by Intent
            if (npc.isAlive) {
                item(key = "actions") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "التفاعل حسب النية"
                                    AppLanguage.ENGLISH -> "Actions by Intent"
                                    AppLanguage.CHINESE -> "互动抉择"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val availableIntents = InteractionIntent.entries.filter { intent ->
                                    !(intent == InteractionIntent.ROMANTIC && romanceIntensity == 0)
                                }
                                availableIntents.forEach { intent ->
                                    val iLabel = when (lang) {
                                        AppLanguage.ARABIC -> intent.labelAr
                                        AppLanguage.ENGLISH -> intent.labelEn
                                        AppLanguage.CHINESE -> intent.labelZh
                                    }
                                    val selected = selectedIntent == intent
                                    val accent = intent.accentColor()
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            feedback.tapTick()
                                            selectedIntent = intent
                                        },
                                        leadingIcon = {
                                            Icon(intent.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text(iLabel, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.25f),
                                            selectedLabelColor = accent,
                                            selectedLeadingIconColor = accent,
                                            containerColor = palette.elevated,
                                            labelColor = palette.textSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = palette.hairline,
                                            selectedBorderColor = accent.copy(alpha = 0.6f),
                                            borderWidth = 0.5.dp,
                                            selectedBorderWidth = 0.8.dp
                                        ),
                                        modifier = Modifier.testTag("intent_chip_${intent.name}")
                                    )
                                }
                            }

                            val actions = buildIntentActions(
                                intent = selectedIntent,
                                character = character,
                                npc = npc,
                                sects = sects,
                                lang = lang,
                                arabicNumerals = arabicNumerals,
                                violenceIntensity = violenceIntensity,
                                onInteract = onInteract,
                                onProposeMarriage = onProposeMarriage,
                                onHaveChild = onHaveChild,
                                onSendChildToSect = onSendChildToSect,
                                onSparDuel = onSparDuel
                            )

                            if (actions.isEmpty()) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "لا تتوفر خيارات لهذه النية مع هذه الشخصية حالياً."
                                        AppLanguage.ENGLISH -> "No actions available under this intent for this bond."
                                        AppLanguage.CHINESE -> "当前关系尚无此类别的可行互动。"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textTertiary
                                )
                            } else {
                                actions.forEachIndexed { idx, item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.elevated,
                                        shadowElevation = 0.dp,
                                        border = BorderStroke(0.5.dp, palette.hairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                                Text(item.previewEffect, style = MaterialTheme.typography.labelSmall, color = palette.positiveText)
                                                Text(item.costLabel, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                                            }
                                            WuxiaButton(
                                                onClick = item.onClick,
                                                text = stringResource(R.string.event_continue),
                                                variant = item.variant,
                                                enabled = item.enabled,
                                                showDisabledSeal = !item.enabled,
                                                modifier = Modifier.testTag("npc_action_${selectedIntent.name}_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chronological Memory Log
            item(key = "history") {
                WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "سجل الذكريات المشتركة"
                                    AppLanguage.ENGLISH -> "Memory Log"
                                    AppLanguage.CHINESE -> "往事记忆"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        if (npc.history.isEmpty()) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "لا توجد ذكريات مسجلة بعد."
                                    AppLanguage.ENGLISH -> "No shared memories recorded yet."
                                    AppLanguage.CHINESE -> "尚无共历往事记载。"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textTertiary
                            )
                        } else {
                            npc.history.forEach { rec ->
                                val deltaNum = formatNumber(rec.delta, arabicNumerals)
                                val deltaStr = if (rec.delta >= 0) "+$deltaNum" else deltaNum
                                val recAgeText = when (lang) {
                                    AppLanguage.ARABIC -> "عمر ${formatNumber(rec.age, arabicNumerals)}"
                                    AppLanguage.ENGLISH -> "Age ${formatNumber(rec.age, arabicNumerals)}"
                                    AppLanguage.CHINESE -> "${formatNumber(rec.age, arabicNumerals)}岁"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$recAgeText: ${rec.summary(lang)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = deltaStr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (rec.delta >= 0) palette.positiveText else palette.dangerText,
                                        fontWeight = FontWeight.Bold
                                    )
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
private fun buildIntentActions(
    intent: InteractionIntent,
    character: Character,
    npc: NpcRelationship,
    sects: List<SectInfo>,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    violenceIntensity: Int,
    onInteract: (String, InteractionAction) -> Unit,
    onProposeMarriage: (String) -> Unit,
    onHaveChild: () -> Unit,
    onSendChildToSect: (String, String) -> Unit,
    onSparDuel: (NpcRelationship) -> Unit
): List<IntentActionItem> {
    val free = when (lang) {
        AppLanguage.ARABIC -> "التكلفة: مجاني"
        AppLanguage.ENGLISH -> "Cost: Free"
        AppLanguage.CHINESE -> "消耗：无"
    }
    fun n(v: Int): String = formatNumber(v, arabicNumerals)

    return when (intent) {
        InteractionIntent.FRIENDLY -> buildList {
            add(
                IntentActionItem(
                    title = stringResource(R.string.people_interact_spend_time),
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "+${n(5)} رابطة"
                        AppLanguage.ENGLISH -> "+${n(5)} Bond"
                        AppLanguage.CHINESE -> "+${n(5)} 情义"
                    },
                    costLabel = free,
                    onClick = { onInteract(npc.npcId, InteractionAction.SpendTime()) }
                )
            )
            add(
                IntentActionItem(
                    title = stringResource(R.string.people_interact_compliment),
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "+${n(4)} رابطة · +${n(1)} جاذبية"
                        AppLanguage.ENGLISH -> "+${n(4)} Bond · +${n(1)} Charisma"
                        AppLanguage.CHINESE -> "+${n(4)} 情义 · +${n(1)} 魅力"
                    },
                    costLabel = free,
                    onClick = { onInteract(npc.npcId, InteractionAction.Compliment) }
                )
            )
            add(
                IntentActionItem(
                    title = stringResource(R.string.people_interact_explain_gossip),
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "+${n(7)} رابطة · +${n(1)} جاذبية"
                        AppLanguage.ENGLISH -> "+${n(7)} Bond · +${n(1)} Charisma"
                        AppLanguage.CHINESE -> "+${n(7)} 情义 · +${n(1)} 魅力"
                    },
                    costLabel = free,
                    onClick = { onInteract(npc.npcId, InteractionAction.ExplainGossip) }
                )
            )
            if (npc.meter < 20) {
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_apologize),
                        previewEffect = if (npc.meter < 0) {
                            when (lang) {
                                AppLanguage.ARABIC -> "+${n(10)} رابطة · +${n(1)} كارما"
                                AppLanguage.ENGLISH -> "+${n(10)} Bond · +${n(1)} Karma"
                                AppLanguage.CHINESE -> "+${n(10)} 情义 · +${n(1)} 业力"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "+${n(3)} رابطة · +${n(1)} كارما"
                                AppLanguage.ENGLISH -> "+${n(3)} Bond · +${n(1)} Karma"
                                AppLanguage.CHINESE -> "+${n(3)} 情义 · +${n(1)} 业力"
                            }
                        },
                        costLabel = free,
                        variant = WuxiaButtonVariant.Ghost,
                        onClick = { onInteract(npc.npcId, InteractionAction.Apologize(wasWronged = npc.meter < 0)) }
                    )
                )
            }
        }

        InteractionIntent.ROMANTIC -> buildList {
            if (npc.type == RelationshipType.LOVER && character.currentAge >= 18) {
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_propose),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "+${n(20)} رابطة · +${n(10)} سمعة · زواج"
                            AppLanguage.ENGLISH -> "+${n(20)} Bond · +${n(10)} Reputation · Spouse"
                            AppLanguage.CHINESE -> "+${n(20)} 情义 · +${n(10)} 声望 · 结为道侣"
                        },
                        costLabel = when (lang) {
                            AppLanguage.ARABIC -> "التكلفة: ${n(500)} فضة (المتطلب: رابطة ${n(50)}+، مغازلة ${n(60)}+)"
                            AppLanguage.ENGLISH -> "Cost: ${n(500)} Silver (Req: Bond ${n(50)}+, Courtship ${n(60)}+)"
                            AppLanguage.CHINESE -> "消耗：${n(500)} 银两（需情义 ${n(50)}+、倾心 ${n(60)}+）"
                        },
                        enabled = character.stats.wealth >= 500L,
                        variant = WuxiaButtonVariant.Primary,
                        onClick = { onProposeMarriage(npc.npcId) }
                    )
                )
            }
            if (npc.type == RelationshipType.SPOUSE) {
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_have_child),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "وريث جديد للسلالة"
                            AppLanguage.ENGLISH -> "New Lineage Heir"
                            AppLanguage.CHINESE -> "延续家族新血脉"
                        },
                        costLabel = when (lang) {
                            AppLanguage.ARABIC -> "المتطلب: العمر ${n(18)}–${n(55)}"
                            AppLanguage.ENGLISH -> "Req: Age ${n(18)}–${n(55)}"
                            AppLanguage.CHINESE -> "条件：年龄 ${n(18)}–${n(55)} 岁"
                        },
                        enabled = character.currentAge in 18..55,
                        variant = WuxiaButtonVariant.Primary,
                        onClick = onHaveChild
                    )
                )
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_divorce),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "-${n(40)} رابطة · -${n(4)} كارما"
                            AppLanguage.ENGLISH -> "-${n(40)} Bond · -${n(4)} Karma"
                            AppLanguage.CHINESE -> "-${n(40)} 情义 · -${n(4)} 业力"
                        },
                        costLabel = free,
                        variant = WuxiaButtonVariant.Danger,
                        onClick = { onInteract(npc.npcId, InteractionAction.Divorce) }
                    )
                )
            }
        }

        InteractionIntent.HOSTILE -> buildList {
            add(
                IntentActionItem(
                    title = stringResource(R.string.people_interact_argue),
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "-${n(10)} رابطة"
                        AppLanguage.ENGLISH -> "-${n(10)} Bond"
                        AppLanguage.CHINESE -> "-${n(10)} 情义"
                    },
                    costLabel = free,
                    variant = WuxiaButtonVariant.Danger,
                    onClick = { onInteract(npc.npcId, InteractionAction.Argue()) }
                )
            )
            if (npc.age >= 14 && violenceIntensity >= 1) {
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_duel),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "+${n(60)} فضة · +${n(8)} سمعة (عند النصر)"
                            AppLanguage.ENGLISH -> "+${n(60)} Silver · +${n(8)} Rep (on Victory)"
                            AppLanguage.CHINESE -> "胜者获 +${n(60)} 银两 · +${n(8)} 声望"
                        },
                        costLabel = when (lang) {
                            AppLanguage.ARABIC -> "مواجهة قتالية"
                            AppLanguage.ENGLISH -> "Combat Encounter"
                            AppLanguage.CHINESE -> "切磋交锋"
                        },
                        variant = WuxiaButtonVariant.Danger,
                        onClick = { onSparDuel(npc) }
                    )
                )
            }
            if (violenceIntensity >= 2) {
                add(
                    IntentActionItem(
                        title = when (lang) {
                            AppLanguage.ARABIC -> "خيانة الثقة"
                            AppLanguage.ENGLISH -> "Betray Trust"
                            AppLanguage.CHINESE -> "背信弃义"
                        },
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "-${n(50)} رابطة · -${n(20)} كارما"
                            AppLanguage.ENGLISH -> "-${n(50)} Bond · -${n(20)} Karma"
                            AppLanguage.CHINESE -> "-${n(50)} 情义 · -${n(20)} 业力"
                        },
                        costLabel = free,
                        variant = WuxiaButtonVariant.Danger,
                        onClick = { onInteract(npc.npcId, InteractionAction.Betray) }
                    )
                )
            }
        }

        InteractionIntent.BUSINESS -> buildList {
            add(
                IntentActionItem(
                    title = stringResource(R.string.people_interact_gift),
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "+${n(5)}..${n(20)} رابطة"
                        AppLanguage.ENGLISH -> "+${n(5)}..${n(20)} Bond"
                        AppLanguage.CHINESE -> "+${n(5)}..${n(20)} 情义"
                    },
                    costLabel = when (lang) {
                        AppLanguage.ARABIC -> "التكلفة: ${n(50)} فضة"
                        AppLanguage.ENGLISH -> "Cost: ${n(50)} Silver"
                        AppLanguage.CHINESE -> "消耗：${n(50)} 银两"
                    },
                    enabled = character.stats.wealth >= 50L,
                    onClick = { onInteract(npc.npcId, InteractionAction.Gift(50L)) }
                )
            )
            add(
                IntentActionItem(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "مد يد العون"
                        AppLanguage.ENGLISH -> "Lend Critical Aid"
                        AppLanguage.CHINESE -> "施恩相助"
                    },
                    previewEffect = when (lang) {
                        AppLanguage.ARABIC -> "+${n(30)} رابطة · +${n(12)} كارما"
                        AppLanguage.ENGLISH -> "+${n(30)} Bond · +${n(12)} Karma"
                        AppLanguage.CHINESE -> "+${n(30)} 情义 · +${n(12)} 业力"
                    },
                    costLabel = free,
                    variant = WuxiaButtonVariant.Primary,
                    onClick = { onInteract(npc.npcId, InteractionAction.Save) }
                )
            )
        }

        InteractionIntent.MENTORING -> buildList {
            if (npc.type in listOf(RelationshipType.CHILD, RelationshipType.DISCIPLE) && npc.age >= 10) {
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_teach),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "+${n(8)} رابطة"
                            AppLanguage.ENGLISH -> "+${n(8)} Bond"
                            AppLanguage.CHINESE -> "+${n(8)} 情义"
                        },
                        costLabel = when (lang) {
                            AppLanguage.ARABIC -> "التكلفة: ${n(2)} تشي"
                            AppLanguage.ENGLISH -> "Cost: ${n(2)} Qi"
                            AppLanguage.CHINESE -> "消耗：${n(2)} 真气"
                        },
                        enabled = character.stats.qi >= 2,
                        onClick = { onInteract(npc.npcId, InteractionAction.Teach("Basic Qi")) }
                    )
                )
            }
            if (npc.type == RelationshipType.MASTER) {
                add(
                    IntentActionItem(
                        title = when (lang) {
                            AppLanguage.ARABIC -> "طلب الإرشاد من المعلم"
                            AppLanguage.ENGLISH -> "Seek Master's Guidance"
                            AppLanguage.CHINESE -> "请教武学心法"
                        },
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "+${n(6)} رابطة"
                            AppLanguage.ENGLISH -> "+${n(6)} Bond"
                            AppLanguage.CHINESE -> "+${n(6)} 情义"
                        },
                        costLabel = free,
                        onClick = { onInteract(npc.npcId, InteractionAction.Learn("Dao Insight")) }
                    )
                )
            }
            if (npc.type == RelationshipType.CHILD && npc.age >= 12 && npc.sectId == null && sects.isNotEmpty()) {
                val sectTitle = sects.first().name(lang)
                add(
                    IntentActionItem(
                        title = stringResource(R.string.people_interact_send_sect),
                        previewEffect = when (lang) {
                            AppLanguage.ARABIC -> "يلتحق بطائفة $sectTitle"
                            AppLanguage.ENGLISH -> "Enrolls in $sectTitle"
                            AppLanguage.CHINESE -> "拜入 $sectTitle"
                        },
                        costLabel = free,
                        variant = WuxiaButtonVariant.Primary,
                        onClick = { onSendChildToSect(npc.npcId, sects.first().id) }
                    )
                )
            }
        }
    }
}

/**
 * Full-page interactive pan/zoom Family Tree with generational bloodline ancestors,
 * current generation relatives, descendants, and golden heirloom markers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyTreePage(
    character: Character,
    onBack: () -> Unit,
    onSelectNpc: (NpcRelationship) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val parents = character.relationships.filter { it.type == RelationshipType.PARENT || it.type == RelationshipType.FAMILY }
    val spouses = character.relationships.filter { it.type == RelationshipType.SPOUSE }
    val siblings = character.relationships.filter { it.type == RelationshipType.SIBLING }
    val children = character.relationships.filter { it.type == RelationshipType.CHILD }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    feedback.tapTick()
                    onBack()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("family_tree_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = when (lang) {
                        AppLanguage.ARABIC -> "رجوع"
                        AppLanguage.ENGLISH -> "Back"
                        AppLanguage.CHINESE -> "返回"
                    },
                    tint = palette.accentGold
                )
            }
            Icon(Icons.Default.AccountTree, contentDescription = null, tint = palette.accentGold)
            Text(
                text = stringResource(R.string.profile_lineage),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.accentGold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            IconButton(
                onClick = {
                    feedback.tapTick()
                    zoom = 1f
                    pan = Offset.Zero
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("family_tree_reset")
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = when (lang) {
                        AppLanguage.ARABIC -> "إعادة ضبط التكبير"
                        AppLanguage.ENGLISH -> "Reset zoom"
                        AppLanguage.CHINESE -> "重置缩放"
                    },
                    tint = palette.accentGold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        WuxiaSurfaceCard(
            borderColor = palette.accentGold.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, drag, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.75f, 1.85f)
                            pan = Offset(
                                x = (pan.x + drag.x).coerceIn(-300f, 300f),
                                y = (pan.y + drag.y).coerceIn(-300f, 300f)
                            )
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        }
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Ancestor generations from bloodlineHistory
                    if (character.bloodlineHistory.isNotEmpty()) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الأسلاف والموروث العائلي"
                                AppLanguage.ENGLISH -> "Ancestral Lineage & Heirlooms"
                                AppLanguage.CHINESE -> "先祖世系与传家之宝"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold
                        )
                        character.bloodlineHistory.forEach { rec ->
                            AncestorTreeCard(record = rec)
                            LineageConnectorStem()
                        }
                    }

                    // Parents row
                    if (parents.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            parents.forEach { p ->
                                TreeNpcNode(npc = p, onClick = { onSelectNpc(p) })
                            }
                        }
                        LineageConnectorStem()
                    }

                    // Current Generation: Siblings + Hero + Spouse
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الجيل ${formatNumber(character.generation, arabicNumerals)}"
                            AppLanguage.ENGLISH -> "Generation ${formatNumber(character.generation, arabicNumerals)}"
                            AppLanguage.CHINESE -> "第 ${formatNumber(character.generation, arabicNumerals)} 代"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentGold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        maxItemsInEachRow = 3
                    ) {
                        // Hero center node with heirloom badge if ribbons/techniques exist
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.elevated,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, palette.accentGold)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                WuxiaAvatar(character = character, size = 56.dp)
                                Text(character.name, style = MaterialTheme.typography.titleSmall, color = palette.accentGold)
                                val heroAge = when (lang) {
                                    AppLanguage.ARABIC -> "${formatNumber(character.currentAge, arabicNumerals)} سنة"
                                    AppLanguage.ENGLISH -> "${formatNumber(character.currentAge, arabicNumerals)} yrs"
                                    AppLanguage.CHINESE -> "${formatNumber(character.currentAge, arabicNumerals)}岁"
                                }
                                Text(
                                    text = "$heroAge · ${character.cultivation.realm.labelZh}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                if (character.ribbons.isNotEmpty() || character.techniques.isNotEmpty()) {
                                    val heirloomCount = formatNumber(character.ribbons.size + character.techniques.size, arabicNumerals)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = CinnabarPrimary.copy(alpha = 0.85f),
                                        shadowElevation = 0.dp
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "✦ إرث ($heirloomCount)"
                                                AppLanguage.ENGLISH -> "✦ Heirloom ($heirloomCount)"
                                                AppLanguage.CHINESE -> "✦ 传家 ($heirloomCount)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RicePaper,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        spouses.forEach { s -> TreeNpcNode(npc = s, onClick = { onSelectNpc(s) }) }
                        siblings.forEach { s -> TreeNpcNode(npc = s, onClick = { onSelectNpc(s) }) }
                    }

                    // Descendants (Children)
                    if (children.isNotEmpty()) {
                        LineageConnectorStem()
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الأبناء والورثة"
                                AppLanguage.ENGLISH -> "Descendants & Heirs"
                                AppLanguage.CHINESE -> "子嗣传人"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.positiveText
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            children.forEach { ch ->
                                TreeNpcNode(npc = ch, hasHeirloomMarker = ch.isAlive, onClick = { onSelectNpc(ch) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AncestorTreeCard(record: BloodlineRecord) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val genStr = formatNumber(record.generation, arabicNumerals)
    val yearsStr = "${formatNumber(record.birthYear, arabicNumerals)}–${formatNumber(record.deathYear, arabicNumerals)}"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "祖", size = 30.dp, rotationDeg = -4f)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "الجيل $genStr · ${record.name}"
                        AppLanguage.ENGLISH -> "Gen $genStr · ${record.name}"
                        AppLanguage.CHINESE -> "第${genStr}代 · ${record.name}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = "$yearsStr · ${record.realmLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                if (record.ribbon.isNotBlank()) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "✦ إرث: ${record.ribbon}"
                            AppLanguage.ENGLISH -> "✦ Heirloom: ${record.ribbon}"
                            AppLanguage.CHINESE -> "✦ 传家宝：${record.ribbon}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeNpcNode(
    npc: NpcRelationship,
    hasHeirloomMarker: Boolean = false,
    onClick: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val role = when (lang) {
        AppLanguage.ARABIC -> npc.type.labelAr
        AppLanguage.ENGLISH -> npc.type.labelEn
        AppLanguage.CHINESE -> npc.type.labelZh
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.8.dp, relationshipTypeColor(npc.type, palette).copy(alpha = 0.65f)),
        modifier = Modifier
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                feedback.tapTick()
                onClick()
            }
            .testTag("tree_npc_${npc.npcId}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NpcAvatar(npc = npc, size = 46.dp)
            Text(npc.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text(
                text = "$role · ${formatNumber(npc.age, arabicNumerals)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
            if (hasHeirloomMarker) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "✦ وريث"
                        AppLanguage.ENGLISH -> "✦ Heir"
                        AppLanguage.CHINESE -> "✦ 传人"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LineageConnectorStem() {
    val gold = WuxiaTheme.colors.accentGold.copy(alpha = 0.65f)
    Box(
        modifier = Modifier
            .size(width = 4.dp, height = 22.dp)
            .clearAndSetSemantics {}
            .drawWithCache {
                val strokeW = 1.6.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                val start = Offset(size.width / 2f, 0f)
                val end = Offset(size.width / 2f, size.height)
                onDrawBehind {
                    drawLine(
                        color = gold,
                        start = start,
                        end = end,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                        pathEffect = dash
                    )
                }
            }
    )
}
