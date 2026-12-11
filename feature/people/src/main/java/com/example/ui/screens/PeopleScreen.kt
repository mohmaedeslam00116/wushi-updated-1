package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PeopleAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.alpha
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.DynamicPersonalityTrait
import com.example.data.model.InteractionAction
import com.example.data.model.NpcRelationship
import com.example.data.model.ProgressionTier
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
import com.example.domain.engine.RivalActionType
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FamilyTreePage
import com.example.ui.components.LoadingState
import com.example.ui.components.NpcAvatar
import com.example.ui.components.NpcDetailInspector
import com.example.ui.components.RelationshipConstellationView
import com.example.ui.components.WuxiaBottomSheet
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.relationshipTypeColor
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private enum class PeopleViewMode {
    LIST,
    CONSTELLATION,
    RIVALS_DISCIPLES,
    REPUTATION_PERSONALITY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
    character: Character,
    sects: List<SectInfo>,
    onInteract: (String, InteractionAction) -> Unit,
    onProposeMarriage: (String) -> Unit,
    onHaveChild: () -> Unit,
    onSendChildToSect: (String, String) -> Unit,
    onSparDuel: (NpcRelationship) -> Unit,
    onRecruitDisciple: () -> Unit = {},
    onTrainDisciple: (String) -> Unit = {},
    onInteractRival: (String, RivalActionType) -> Unit = { _, _ -> },
    onDuelRival: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()

    var viewMode by rememberSaveable { mutableStateOf(PeopleViewMode.LIST) }
    var selectedNpcId by rememberSaveable { mutableStateOf<String?>(null) }
    var showFamilyTree by rememberSaveable { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }

    val selectedNpc = remember(character.relationships, selectedNpcId) {
        selectedNpcId?.let { id -> character.relationships.find { it.npcId == id } }
    }

    if (showFamilyTree) {
        FamilyTreePage(
            character = character,
            onBack = { showFamilyTree = false },
            onSelectNpc = { npc ->
                showFamilyTree = false
                selectedNpcId = npc.npcId
            },
            modifier = modifier
        )
        return
    }

    val family = remember(character.relationships) {
        character.relationships.filter {
            it.type in listOf(
                RelationshipType.FAMILY,
                RelationshipType.PARENT,
                RelationshipType.SIBLING,
                RelationshipType.SPOUSE,
                RelationshipType.CHILD
            )
        }
    }
    val masters = remember(character.relationships) {
        character.relationships.filter { it.type == RelationshipType.MASTER }
    }
    val circle = remember(character.relationships) {
        character.relationships.filter {
            it.type in listOf(
                RelationshipType.FRIEND,
                RelationshipType.LOVER,
                RelationshipType.RIVAL,
                RelationshipType.ENEMY,
                RelationshipType.ACQUAINTANCE,
                RelationshipType.DISCIPLE
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("people_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideTwoPane = maxWidth >= 840.dp
        val isCompactWidth = maxWidth < 360.dp

        if (isLoading) {
            LoadingState(
                message = when (lang) {
                    AppLanguage.ARABIC -> "جاري استدعاء معارف الجيانغهو..."
                    AppLanguage.ENGLISH -> "Gathering Jianghu relationships..."
                    AppLanguage.CHINESE -> "正在整理江湖故交名录..."
                },
                modifier = Modifier.align(Alignment.Center)
            )
            return@BoxWithConstraints
        }

        val leftPaneContent: @Composable (Modifier) -> Unit = { paneMod ->
            Column(
                modifier = paneMod.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Single 48dp header row with one Actions menu replacing stacked buttons + chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.people_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )

                    Box {
                        val actionsLabel = when (lang) {
                            AppLanguage.ARABIC -> "إجراءات"
                            AppLanguage.ENGLISH -> "Actions"
                            AppLanguage.CHINESE -> "操作"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    feedback.tapTick()
                                    showActionsMenu = true
                                }
                                .testTag("people_actions_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = actionsLabel,
                                    tint = palette.accentGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = actionsLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentGold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showActionsMenu,
                            onDismissRequest = { showActionsMenu = false },
                            modifier = Modifier.background(palette.surface)
                        ) {
                            val listLabel = when (lang) {
                                AppLanguage.ARABIC -> "عرض القائمة"
                                AppLanguage.ENGLISH -> "List View"
                                AppLanguage.CHINESE -> "名录视图"
                            }
                            val constellationLabel = when (lang) {
                                AppLanguage.ARABIC -> "خريطة الكوكبة"
                                AppLanguage.ENGLISH -> "Constellation"
                                AppLanguage.CHINESE -> "星图关系"
                            }
                            val treeLabel = when (lang) {
                                AppLanguage.ARABIC -> "شجرة العائلة"
                                AppLanguage.ENGLISH -> "Family Tree"
                                AppLanguage.CHINESE -> "家族世系图"
                            }
                            val rivalsLabel = when (lang) {
                                AppLanguage.ARABIC -> "المنافسون والتلاميذ"
                                AppLanguage.ENGLISH -> "Rivals & Disciples"
                                AppLanguage.CHINESE -> "劲敌与弟子"
                            }
                            val reputationLabel = when (lang) {
                                AppLanguage.ARABIC -> "السمعة والشخصية"
                                AppLanguage.ENGLISH -> "Reputation & Traits"
                                AppLanguage.CHINESE -> "声望与性格"
                            }
                            DropdownMenuItem(
                                text = { Text(listLabel, color = palette.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, tint = palette.accentGold)
                                },
                                trailingIcon = {
                                    if (viewMode == PeopleViewMode.LIST) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.positiveText)
                                    }
                                },
                                onClick = {
                                    feedback.tapTick()
                                    viewMode = PeopleViewMode.LIST
                                    showActionsMenu = false
                                },
                                modifier = Modifier.testTag("people_toggle_list")
                            )
                            DropdownMenuItem(
                                text = { Text(constellationLabel, color = palette.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Hub, contentDescription = null, tint = palette.accentGold)
                                },
                                trailingIcon = {
                                    if (viewMode == PeopleViewMode.CONSTELLATION) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.positiveText)
                                    }
                                },
                                onClick = {
                                    feedback.tapTick()
                                    viewMode = PeopleViewMode.CONSTELLATION
                                    showActionsMenu = false
                                },
                                modifier = Modifier.testTag("people_toggle_constellation")
                            )
                            DropdownMenuItem(
                                text = { Text(rivalsLabel, color = palette.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.PeopleAlt, contentDescription = null, tint = palette.accentGold)
                                },
                                trailingIcon = {
                                    if (viewMode == PeopleViewMode.RIVALS_DISCIPLES) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.positiveText)
                                    }
                                },
                                onClick = {
                                    feedback.tapTick()
                                    viewMode = PeopleViewMode.RIVALS_DISCIPLES
                                    showActionsMenu = false
                                },
                                modifier = Modifier.testTag("people_toggle_rivals_disciples")
                            )
                            DropdownMenuItem(
                                text = { Text(reputationLabel, color = palette.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = palette.accentGold)
                                },
                                trailingIcon = {
                                    if (viewMode == PeopleViewMode.REPUTATION_PERSONALITY) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.positiveText)
                                    }
                                },
                                onClick = {
                                    feedback.tapTick()
                                    viewMode = PeopleViewMode.REPUTATION_PERSONALITY
                                    showActionsMenu = false
                                },
                                modifier = Modifier.testTag("people_toggle_reputation")
                            )
                            DropdownMenuItem(
                                text = { Text(treeLabel, color = palette.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.AccountTree, contentDescription = null, tint = palette.accentGold)
                                },
                                onClick = {
                                    feedback.scrollOpen()
                                    showActionsMenu = false
                                    showFamilyTree = true
                                },
                                modifier = Modifier.testTag("open_family_tree_button")
                            )
                        }
                    }
                }

                // Quick mode selector strip (mirrors Actions menu for instant discovery)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("people_mode_row")
                ) {
                    val modeItems = listOf(
                        PeopleViewMode.LIST to when (lang) {
                            AppLanguage.ARABIC -> "المعارف"
                            AppLanguage.ENGLISH -> "Contacts"
                            AppLanguage.CHINESE -> "名录"
                        },
                        PeopleViewMode.CONSTELLATION to when (lang) {
                            AppLanguage.ARABIC -> "الكوكبة"
                            AppLanguage.ENGLISH -> "Constellation"
                            AppLanguage.CHINESE -> "星图"
                        },
                        PeopleViewMode.RIVALS_DISCIPLES to when (lang) {
                            AppLanguage.ARABIC -> "المنافسون والتلاميذ"
                            AppLanguage.ENGLISH -> "Rivals & Disciples"
                            AppLanguage.CHINESE -> "劲敌与弟子"
                        },
                        PeopleViewMode.REPUTATION_PERSONALITY to when (lang) {
                            AppLanguage.ARABIC -> "السمعة والشخصية"
                            AppLanguage.ENGLISH -> "Reputation"
                            AppLanguage.CHINESE -> "声望性格"
                        }
                    )
                    items(modeItems, key = { it.first.name }) { (mode, modeLabel) ->
                        val active = viewMode == mode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) palette.cinnabar else palette.elevated,
                            border = BorderStroke(
                                width = if (active) 0.8.dp else 0.5.dp,
                                color = if (active) palette.accentGold.copy(alpha = 0.7f) else palette.hairline
                            ),
                            modifier = Modifier
                                .clickable {
                                    feedback.tapTick()
                                    viewMode = mode
                                }
                                .testTag("people_mode_chip_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) com.example.ui.theme.RicePaper else palette.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    ErrorState(
                        title = stringResource(R.string.people_title),
                        message = errorMessage,
                        onRetry = onRetry
                    )
                }

                if (viewMode == PeopleViewMode.RIVALS_DISCIPLES) {
                    RivalsAndDisciplesPane(
                        character = character,
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        onRecruitDisciple = onRecruitDisciple,
                        onTrainDisciple = onTrainDisciple,
                        onInteractRival = onInteractRival,
                        onDuelRival = onDuelRival,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else if (viewMode == PeopleViewMode.REPUTATION_PERSONALITY) {
                    ReputationAndPersonalityPane(
                        character = character,
                        lang = lang,
                        arabicNumerals = arabicNumerals,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else if (character.relationships.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.people_title),
                        message = stringResource(R.string.people_empty),
                        sealChar = "緣"
                    )
                } else if (viewMode == PeopleViewMode.CONSTELLATION) {
                    RelationshipConstellationView(
                        character = character,
                        npcs = character.relationships,
                        onSelectNpc = { npc -> selectedNpcId = npc.npcId },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("people_list"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (family.isNotEmpty()) {
                            item(key = "family_header") {
                                PeopleSectionHeader(
                                    title = stringResource(R.string.people_family),
                                    topPad = 0.dp
                                )
                            }
                            items(family, key = { it.npcId }) { npc ->
                                CompactNpcRow(
                                    npc = npc,
                                    selected = isWideTwoPane && npc.npcId == selectedNpcId,
                                    compactMeterWidth = isCompactWidth,
                                    arabicNumerals = arabicNumerals,
                                    onClick = {
                                        feedback.tapTick()
                                        selectedNpcId = npc.npcId
                                    }
                                )
                            }
                        }

                        if (masters.isNotEmpty()) {
                            item(key = "masters_header") {
                                PeopleSectionHeader(
                                    title = stringResource(R.string.people_master),
                                    topPad = if (family.isNotEmpty()) 8.dp else 0.dp
                                )
                            }
                            items(masters, key = { it.npcId }) { npc ->
                                CompactNpcRow(
                                    npc = npc,
                                    selected = isWideTwoPane && npc.npcId == selectedNpcId,
                                    compactMeterWidth = isCompactWidth,
                                    arabicNumerals = arabicNumerals,
                                    onClick = {
                                        feedback.tapTick()
                                        selectedNpcId = npc.npcId
                                    }
                                )
                            }
                        }

                        if (circle.isNotEmpty()) {
                            item(key = "circle_header") {
                                PeopleSectionHeader(
                                    title = stringResource(R.string.people_jianghu),
                                    topPad = if (family.isNotEmpty() || masters.isNotEmpty()) 8.dp else 0.dp
                                )
                            }
                            items(circle, key = { it.npcId }) { npc ->
                                CompactNpcRow(
                                    npc = npc,
                                    selected = isWideTwoPane && npc.npcId == selectedNpcId,
                                    compactMeterWidth = isCompactWidth,
                                    arabicNumerals = arabicNumerals,
                                    onClick = {
                                        feedback.tapTick()
                                        selectedNpcId = npc.npcId
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isWideTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                leftPaneContent(
                    Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                )

                Box(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .padding(vertical = 12.dp)
                ) {
                    if (selectedNpc != null) {
                        WuxiaSurfaceCard(
                            elevated = true,
                            borderColor = palette.accentGold.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                NpcDetailInspector(
                                    character = character,
                                    npc = selectedNpc,
                                    sects = sects,
                                    onInteract = { npcId, action ->
                                        onInteract(npcId, action)
                                        if (action is InteractionAction.Divorce) {
                                            selectedNpcId = null
                                        }
                                    },
                                    onProposeMarriage = onProposeMarriage,
                                    onHaveChild = onHaveChild,
                                    onSendChildToSect = onSendChildToSect,
                                    onSparDuel = { npc ->
                                        selectedNpcId = null
                                        onSparDuel(npc)
                                    }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "تفاصيل الشخصية"
                                    AppLanguage.ENGLISH -> "Relationship Chronicle"
                                    AppLanguage.CHINESE -> "人物详情"
                                },
                                message = when (lang) {
                                    AppLanguage.ARABIC -> "اختر أحد أفراد العائلة أو المعلمين أو رفاق الجيانغهو للتفاعل معه."
                                    AppLanguage.ENGLISH -> "Select any family member, master, or Jianghu acquaintance on the left to converse, gift, or spar."
                                    AppLanguage.CHINESE -> "请在左侧选择任意亲友、师长或江湖故交以查看详情并互动。"
                                },
                                sealChar = "交"
                            )
                        }
                    }
                }
            }
        } else {
            leftPaneContent(
                Modifier
                    .fillMaxSize()
                    .widthIn(max = 740.dp)
                    .padding(horizontal = 12.dp)
            )
            if (selectedNpc != null) {
                PhoneNpcBottomSheet(
                    selectedNpc = selectedNpc,
                    character = character,
                    sects = sects,
                    onDismiss = { selectedNpcId = null },
                    onInteract = { npcId, action ->
                        onInteract(npcId, action)
                        if (action is InteractionAction.Divorce) {
                            selectedNpcId = null
                        }
                    },
                    onProposeMarriage = onProposeMarriage,
                    onHaveChild = onHaveChild,
                    onSendChildToSect = onSendChildToSect,
                    onSparDuel = { npc ->
                        selectedNpcId = null
                        onSparDuel(npc)
                    }
                )
            }
        }
    }
}

@Composable
private fun PeopleSectionHeader(
    title: String,
    topPad: Dp
) {
    val palette = WuxiaTheme.colors
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = palette.accentGold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(top = topPad)
            .semantics { heading() }
    )
}

@Composable
private fun CompactNpcRow(
    npc: NpcRelationship,
    selected: Boolean,
    compactMeterWidth: Boolean,
    arabicNumerals: Boolean,
    onClick: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val interactionSource = remember { MutableInteractionSource() }
    val typeLabel = when (lang) {
        AppLanguage.ARABIC -> npc.type.labelAr
        AppLanguage.ENGLISH -> npc.type.labelEn
        AppLanguage.CHINESE -> npc.type.labelZh
    }
    val typeTint = relationshipTypeColor(npc.type, palette)
    val meterFraction = ((npc.meter + 100f) / 200f).coerceIn(0.05f, 1f)
    val ageNum = formatNumber(npc.age, arabicNumerals)
    val barWidth = if (compactMeterWidth) 44.dp else 64.dp

    WuxiaSurfaceCard(
        elevated = selected,
        borderColor = if (selected) palette.accentGold else typeTint.copy(alpha = 0.38f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("npc_card_${npc.npcId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NpcAvatar(npc = npc, size = 38.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = npc.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$typeLabel · $ageNum",
                    style = MaterialTheme.typography.labelSmall,
                    color = typeTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.elevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(meterFraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(typeTint)
                    )
                }
                Text(
                    text = formatNumber(npc.meter, arabicNumerals),
                    style = MaterialTheme.typography.labelSmall,
                    color = typeTint,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneNpcBottomSheet(
    selectedNpc: NpcRelationship,
    character: Character,
    sects: List<SectInfo>,
    onDismiss: () -> Unit,
    onInteract: (String, InteractionAction) -> Unit,
    onProposeMarriage: (String) -> Unit,
    onHaveChild: () -> Unit,
    onSendChildToSect: (String, String) -> Unit,
    onSparDuel: (NpcRelationship) -> Unit
) {
    WuxiaBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("npc_detail_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            NpcDetailInspector(
                character = character,
                npc = selectedNpc,
                sects = sects,
                onInteract = onInteract,
                onProposeMarriage = onProposeMarriage,
                onHaveChild = onHaveChild,
                onSendChildToSect = onSendChildToSect,
                onSparDuel = onSparDuel
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RivalsAndDisciplesPane(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onRecruitDisciple: () -> Unit,
    onTrainDisciple: (String) -> Unit,
    onInteractRival: (String, RivalActionType) -> Unit,
    onDuelRival: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val rivals = character.expansion.worldState.rivals
    val disciples = character.expansion.disciples
    val ap = character.expansion.actionPoints
    val hasBlue = ap.blueRemaining > 0
    val hasRed = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
    val hasGreen = ap.greenRemaining > 0
    val canRecruit = hasBlue &&
        character.expansion.progressionTier != ProgressionTier.FANI &&
        disciples.size < 4

    LazyColumn(
        modifier = modifier.testTag("rivals_disciples_list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "rivals_header") {
            PeopleSectionHeader(
                title = when (lang) {
                    AppLanguage.ARABIC -> "المنافسون المستقلون في العالم (${formatNumber(rivals.size, arabicNumerals)})"
                    AppLanguage.ENGLISH -> "Autonomous World Rivals (${formatNumber(rivals.size, arabicNumerals)})"
                    AppLanguage.CHINESE -> "自主成长的江湖劲敌 (${formatNumber(rivals.size, arabicNumerals)})"
                },
                topPad = 0.dp
            )
        }
        if (rivals.isEmpty()) {
            item(key = "rivals_empty") {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "يتحرك المنافسون في الخلفية مع تقدم الأيام." else "Rivals act autonomously as days advance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            items(rivals, key = { it.id }) { rival ->
                WuxiaSurfaceCard(
                    elevated = false,
                    borderColor = if (rival.isAllyNow) palette.positiveText.copy(alpha = 0.55f) else palette.accentGold.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rival_card_${rival.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rival.name} · ${formatNumber(rival.age, arabicNumerals)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "قوة: ${formatNumber(rival.powerScore, arabicNumerals)}"
                                } else {
                                    "Power: ${formatNumber(rival.powerScore, arabicNumerals)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${if (lang == AppLanguage.ARABIC) rival.backgroundLabelAr else rival.backgroundLabelEn} · ${rivalArchetypeLabel(rival.archetype, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "المودة: ${formatNumber(rival.relationWithPlayer, arabicNumerals)}"
                                } else {
                                    "Relation: ${formatNumber(rival.relationWithPlayer, arabicNumerals)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    rival.relationWithPlayer >= 25 -> semantic.positive
                                    rival.relationWithPlayer <= -20 -> semantic.danger
                                    else -> palette.textSecondary
                                }
                            )
                            if (rival.isAllyNow) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "حليف نشط"
                                        AppLanguage.ENGLISH -> "Active Ally"
                                        AppLanguage.CHINESE -> "活跃盟友"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.positive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الهدف: ${rival.goalAr} • نقطة الضعف: ${rival.weaknessAr}"
                            } else {
                                "Goal: ${rival.goalEn} • Weakness: ${rival.weaknessEn}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الموهبة: ${formatNumber(rival.talent, arabicNumerals)} · الفضة: ${formatNumber(rival.silver, arabicNumerals)}"
                            } else {
                                "Talent: ${formatNumber(rival.talent, arabicNumerals)} · Silver: ${formatNumber(rival.silver, arabicNumerals)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.positiveText
                        )
                        rival.recentActions.lastOrNull()?.let { act ->
                            Text(
                                text = "• $act",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.warningText
                            )
                        }
                        CloudDivider()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            WuxiaButton(
                                onClick = { onInteractRival(rival.id, RivalActionType.PROBE) },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "جسّ نبض (١ أزرق)"
                                    AppLanguage.ENGLISH -> "Probe (1 Blue)"
                                    AppLanguage.CHINESE -> "探查 (1蓝)"
                                },
                                icon = Icons.Default.Visibility,
                                variant = WuxiaButtonVariant.Secondary,
                                enabled = hasBlue,
                                showDisabledSeal = !hasBlue,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .alpha(if (hasBlue) 1f else 0.55f)
                                    .testTag("probe_rival_${rival.id}")
                            )
                            WuxiaButton(
                                onClick = { onInteractRival(rival.id, RivalActionType.BEFRIEND) },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "تقارب (١ أزرق)"
                                    AppLanguage.ENGLISH -> "Befriend (1 Blue)"
                                    AppLanguage.CHINESE -> "结交 (1蓝)"
                                },
                                icon = Icons.Default.Favorite,
                                variant = WuxiaButtonVariant.Secondary,
                                enabled = hasBlue,
                                showDisabledSeal = !hasBlue,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .alpha(if (hasBlue) 1f else 0.55f)
                                    .testTag("befriend_rival_${rival.id}")
                            )
                            WuxiaButton(
                                onClick = { onInteractRival(rival.id, RivalActionType.SABOTAGE) },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "عرقلة (١ أحمر)"
                                    AppLanguage.ENGLISH -> "Sabotage (1 Red)"
                                    AppLanguage.CHINESE -> "暗算阻挠 (1红)"
                                },
                                icon = Icons.Default.Gavel,
                                variant = WuxiaButtonVariant.Danger,
                                enabled = hasRed,
                                showDisabledSeal = !hasRed,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .alpha(if (hasRed) 1f else 0.55f)
                                    .testTag("sabotage_rival_${rival.id}")
                            )
                            WuxiaButton(
                                onClick = { onDuelRival(rival.id) },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مبارزة (١ أحمر)"
                                    AppLanguage.ENGLISH -> "Duel (1 Red)"
                                    AppLanguage.CHINESE -> "切磋决斗 (1红)"
                                },
                                icon = Icons.Default.Bolt,
                                variant = WuxiaButtonVariant.Primary,
                                enabled = hasRed,
                                showDisabledSeal = !hasRed,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .alpha(if (hasRed) 1f else 0.55f)
                                    .testTag("duel_rival_${rival.id}")
                            )
                        }
                    }
                }
            }
        }

        item(key = "disciples_header") {
            CloudDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeopleSectionHeader(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "التلاميذ (${formatNumber(disciples.size, arabicNumerals)})"
                        AppLanguage.ENGLISH -> "Disciples (${formatNumber(disciples.size, arabicNumerals)})"
                        AppLanguage.CHINESE -> "门下弟子 (${formatNumber(disciples.size, arabicNumerals)})"
                    },
                    topPad = 0.dp
                )
                WuxiaButton(
                    onClick = onRecruitDisciple,
                    text = if (lang == AppLanguage.ARABIC) "ضم تلميذ (١ أزرق)" else "Recruit (1 Blue)",
                    variant = WuxiaButtonVariant.Primary,
                    enabled = canRecruit,
                    showDisabledSeal = !canRecruit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .alpha(if (canRecruit) 1f else 0.55f)
                        .testTag("recruit_disciple_button")
                )
            }
        }

        if (disciples.isEmpty()) {
            item(key = "disciples_empty") {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "لم تقبل تلاميذ بعد. يمكنك قبول تلاميذ جدد وتدريبهم في مسارات متباينة."
                    } else {
                        "No disciples recruited yet. Recruit and mentor disciples to build your lineage."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            items(disciples, key = { it.id }) { disc ->
                WuxiaSurfaceCard(
                    elevated = false,
                    borderColor = palette.hairline,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("disciple_card_${disc.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = disc.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "ولاء ${formatNumber(disc.loyalty, arabicNumerals)}%"
                                } else {
                                    "Loyalty ${formatNumber(disc.loyalty, arabicNumerals)}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.positiveText
                            )
                        }
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الطبع: ${disc.temperamentAr} · الهدف: ${disc.goalAr} · الموهبة: ${formatNumber(disc.talent, arabicNumerals)}"
                            } else {
                                "Temperament: ${disc.temperamentEn} · Goal: ${disc.goalEn} · Talent: ${formatNumber(disc.talent, arabicNumerals)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        LinearProgressIndicator(
                            progress = { (disc.masteryProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = palette.accentGold,
                            trackColor = palette.elevated
                        )
                        WuxiaButton(
                            onClick = { onTrainDisciple(disc.id) },
                            text = if (lang == AppLanguage.ARABIC) "توجيه التلميذ (١ نقطة خضراء)" else "Mentor Disciple (1 Green)",
                            variant = WuxiaButtonVariant.Secondary,
                            enabled = hasGreen,
                            showDisabledSeal = !hasGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .alpha(if (hasGreen) 1f else 0.55f)
                                .testTag("train_disciple_${disc.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReputationAndPersonalityPane(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val rep = character.expansion.factionReputation
    val titles = character.expansion.earnedTitles
    val scores = character.expansion.personalityScores

    val repScopes = listOf(
        (if (lang == AppLanguage.ARABIC) "السمعة المحلية" else "Local Reputation") to rep.local,
        (if (lang == AppLanguage.ARABIC) "سمعة الجيانغهو" else "Jianghu Fame") to rep.jianghu,
        (if (lang == AppLanguage.ARABIC) "الطوائف الصالحة" else "Righteous Sects") to rep.righteousSects,
        (if (lang == AppLanguage.ARABIC) "الطوائف الشيطانية" else "Demonic Sects") to rep.demonicSects,
        (if (lang == AppLanguage.ARABIC) "التجار والعائلات" else "Merchants & Clans") to rep.merchantsFamilies,
        (if (lang == AppLanguage.ARABIC) "الجهات الخفية" else "Hidden Circles") to rep.hiddenSecret
    )

    LazyColumn(
        modifier = modifier.testTag("reputation_personality_list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "rep_scopes_card") {
            WuxiaSurfaceCard(
                elevated = false,
                borderColor = palette.accentGold.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "السمعة المتفرعة (٦ نطاقات)" else "Multi-Scope Reputation (6 Factions)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                    repScopes.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = formatNumber(value, arabicNumerals),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (value >= 0) palette.positiveText else palette.dangerText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item(key = "titles_card") {
            WuxiaSurfaceCard(
                elevated = false,
                borderColor = palette.hairline,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "الألقاب المكتسبة (${formatNumber(titles.size, arabicNumerals)})" else "Earned Titles (${formatNumber(titles.size, arabicNumerals)})",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accentGold
                    )
                    if (titles.isEmpty()) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) "الألقاب تُمنح وفق قراراتك وسمعتك المتراكمة." else "Titles are awarded from significant deeds and faction standing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        titles.forEach { t ->
                            Text(
                                text = "【${t.title(lang)}】 — ${if (lang == AppLanguage.ARABIC) t.reasonAr else t.reasonEn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        item(key = "personality_card") {
            WuxiaSurfaceCard(
                elevated = false,
                borderColor = palette.hairline,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "السمات النفسية المتغيرة (١٠ سمات)" else "Dynamic Personality (10 Traits)",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accentGold
                    )
                    DynamicPersonalityTrait.entries.forEach { trait ->
                        val v = (scores[trait.name] ?: 50).coerceIn(0, 100)
                        val tLabel = when (lang) {
                            AppLanguage.ARABIC -> trait.labelAr
                            AppLanguage.ENGLISH -> trait.labelEn
                            AppLanguage.CHINESE -> trait.labelZh
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.width(86.dp)
                            )
                            LinearProgressIndicator(
                                progress = { v / 100f },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = palette.accentGold,
                                trackColor = palette.elevated
                            )
                            Text(
                                text = formatNumber(v, arabicNumerals),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun rivalArchetypeLabel(archetype: String, lang: AppLanguage): String = when (archetype.uppercase()) {
    "TALENTED_RASH" -> when (lang) {
        AppLanguage.ARABIC -> "موهوب متهور"
        AppLanguage.ENGLISH -> "Talented & Rash"
        AppLanguage.CHINESE -> "年少轻狂"
    }
    "PATIENT_OPPORTUNIST" -> when (lang) {
        AppLanguage.ARABIC -> "انتهازي صبور"
        AppLanguage.ENGLISH -> "Patient Opportunist"
        AppLanguage.CHINESE -> "隐忍枭雄"
    }
    "NOBLE_RESOURCEFUL" -> when (lang) {
        AppLanguage.ARABIC -> "نبيل واسع الحيلة"
        AppLanguage.ENGLISH -> "Resourceful Noble"
        AppLanguage.CHINESE -> "世家谋士"
    }
    "DEMONIC_RISKY" -> when (lang) {
        AppLanguage.ARABIC -> "طريق شيطاني مجازف"
        AppLanguage.ENGLISH -> "Ruthless Maverick"
        AppLanguage.CHINESE -> "魔道狂徒"
    }
    "RIGHTEOUS_DISCIPLINED" -> when (lang) {
        AppLanguage.ARABIC -> "مستقيم منضبط"
        AppLanguage.ENGLISH -> "Righteous & Disciplined"
        AppLanguage.CHINESE -> "正道严谨"
    }
    else -> archetype.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
