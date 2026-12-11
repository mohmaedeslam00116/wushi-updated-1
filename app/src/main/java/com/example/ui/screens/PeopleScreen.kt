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
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.InteractionAction
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.data.model.SectInfo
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
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.relationshipTypeColor
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

private enum class PeopleViewMode {
    LIST,
    CONSTELLATION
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

                if (!errorMessage.isNullOrBlank()) {
                    ErrorState(
                        title = stringResource(R.string.people_title),
                        message = errorMessage,
                        onRetry = onRetry
                    )
                }

                if (character.relationships.isEmpty()) {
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
                val npcTitle = npc.title(lang)
                val deceasedSuffix = if (!npc.isAlive) {
                    when (lang) {
                        AppLanguage.ARABIC -> " (راحل)"
                        AppLanguage.ENGLISH -> " (Deceased)"
                        AppLanguage.CHINESE -> "（已故）"
                    }
                } else ""
                Text(
                    text = npc.name + deceasedSuffix,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (npc.isAlive) palette.textPrimary else palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (npcTitle.isNotBlank()) {
                    Text(
                        text = npcTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
