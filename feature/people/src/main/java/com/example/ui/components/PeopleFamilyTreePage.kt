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
import com.wuxialife.wushi.core.designsystem.R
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
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = RicePaper,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "إرث ($heirloomCount)"
                                                    AppLanguage.ENGLISH -> "Heirloom ($heirloomCount)"
                                                    AppLanguage.CHINESE -> "传家 ($heirloomCount)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RicePaper
                                            )
                                        }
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إرث: ${record.ribbon}"
                                AppLanguage.ENGLISH -> "Heirloom: ${record.ribbon}"
                                AppLanguage.CHINESE -> "传家宝：${record.ribbon}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold
                        )
                    }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "وريث"
                            AppLanguage.ENGLISH -> "Heir"
                            AppLanguage.CHINESE -> "传人"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                }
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
