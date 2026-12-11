package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ExploreOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RelationshipType
import com.example.data.model.Trait
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.theme.DarkWuxiaPalette
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Projects an NpcRelationship into a deterministic Character so the pure Compose Canvas
 * WuxiaAvatar renders each NPC consistently across cards, constellation nodes, and detail pages.
 */
@Composable
fun NpcAvatar(
    npc: NpcRelationship,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val projected = remember(npc.npcId, npc.name, npc.gender, npc.age, npc.cultivationRealm, npc.sectId, npc.traits) {
        Character(
            id = npc.npcId,
            name = npc.name,
            gender = npc.gender,
            birthYear = 1120 - npc.age,
            currentAge = npc.age,
            seed = npc.npcId.hashCode().toLong() * 6364136223846793005L + npc.name.hashCode().toLong(),
            traits = npc.traits,
            cultivation = Cultivation(realm = npc.cultivationRealm),
            sectId = npc.sectId,
            isAlive = npc.isAlive
        )
    }
    WuxiaAvatar(
        character = projected,
        size = size,
        inkFadeProgress = if (npc.isAlive) 0f else 0.72f,
        modifier = modifier
    )
}

fun relationshipTypeColor(
    type: RelationshipType,
    palette: WuxiaPalette = DarkWuxiaPalette
): Color {
    val lightSafePlum = if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
    val lightSafeCyan = if (palette.isDark) Color(0xFF4FB0C6) else Color(0xFF0E6478)
    return when (type) {
        RelationshipType.SPOUSE, RelationshipType.LOVER -> lightSafePlum
        RelationshipType.FAMILY, RelationshipType.PARENT, RelationshipType.SIBLING, RelationshipType.CHILD -> palette.accentGold
        RelationshipType.MASTER, RelationshipType.DISCIPLE -> palette.positiveText
        RelationshipType.FRIEND, RelationshipType.ACQUAINTANCE -> lightSafeCyan
        RelationshipType.RIVAL -> palette.warningText
        RelationshipType.ENEMY -> palette.dangerText
    }
}

fun deriveAffectionAndRespect(npc: NpcRelationship): Pair<Int, Int> {
    val base = ((npc.meter + 100) / 2f).roundToInt().coerceIn(0, 100)
    val affectionBoost = when (npc.type) {
        RelationshipType.SPOUSE, RelationshipType.LOVER -> 22
        RelationshipType.CHILD, RelationshipType.PARENT, RelationshipType.SIBLING, RelationshipType.FAMILY -> 15
        RelationshipType.FRIEND -> 10
        RelationshipType.RIVAL, RelationshipType.ENEMY -> -18
        else -> 0
    }
    val respectBoost = when (npc.type) {
        RelationshipType.MASTER -> 28
        RelationshipType.RIVAL -> 18
        RelationshipType.DISCIPLE -> 14
        RelationshipType.ENEMY -> -12
        else -> 0
    } + (npc.cultivationRealm.order * 3)
    val affection = (base + affectionBoost + (npc.courtshipProgress / 5)).coerceIn(0, 100)
    val respect = (base + respectBoost - (npc.neglectedYears * 3)).coerceIn(0, 100)
    return affection to respect
}

/**
 * Dual Heart-and-Blade indicator comparing Affection (Heart) vs Respect (Blade).
 */
@Composable
fun HeartAndBladeMeter(
    npc: NpcRelationship,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val affectionColor = if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
    val respectColor = palette.positiveText
    val (affection, respect) = remember(npc.meter, npc.type, npc.cultivationRealm, npc.courtshipProgress, npc.neglectedYears) {
        deriveAffectionAndRespect(npc)
    }

    val affLabel = when (lang) {
        AppLanguage.ARABIC -> "المودة"
        AppLanguage.ENGLISH -> "Affection"
        AppLanguage.CHINESE -> "情谊"
    }
    val resLabel = when (lang) {
        AppLanguage.ARABIC -> "الهيبة"
        AppLanguage.ENGLISH -> "Respect"
        AppLanguage.CHINESE -> "敬意"
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        // Heart (Affection)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = affLabel,
                tint = affectionColor,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            if (!compact) {
                Text(affLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.width(64.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 5.dp else 7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.elevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(affection / 100f)
                        .height(if (compact) 5.dp else 7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(affectionColor)
                )
            }
            Text(
                text = formatNumber(affection, arabicNumerals),
                style = MaterialTheme.typography.labelSmall,
                color = affectionColor,
                fontWeight = FontWeight.Bold
            )
        }

        // Blade (Respect)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Default.SportsMartialArts,
                contentDescription = resLabel,
                tint = respectColor,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            if (!compact) {
                Text(resLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.width(64.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 5.dp else 7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.elevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(respect / 100f)
                        .height(if (compact) 5.dp else 7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(respectColor)
                )
            }
            Text(
                text = formatNumber(respect, arabicNumerals),
                style = MaterialTheme.typography.labelSmall,
                color = respectColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NpcStatusIconsRow(npc: NpcRelationship, modifier: Modifier = Modifier) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (npc.isAlive) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = when (lang) {
                    AppLanguage.ARABIC -> "على قيد الحياة"
                    AppLanguage.ENGLISH -> "Alive"
                    AppLanguage.CHINESE -> "健在"
                },
                tint = palette.positiveText,
                modifier = Modifier.size(14.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Default.HeartBroken,
                contentDescription = when (lang) {
                    AppLanguage.ARABIC -> "متوفى"
                    AppLanguage.ENGLISH -> "Deceased"
                    AppLanguage.CHINESE -> "已故"
                },
                tint = palette.dangerText,
                modifier = Modifier.size(14.dp)
            )
        }
        if (npc.isAlive && npc.neglectedYears >= 3) {
            Icon(
                imageVector = Icons.Default.ExploreOff,
                contentDescription = when (lang) {
                    AppLanguage.ARABIC -> "بعيد / مفقود الأثر"
                    AppLanguage.ENGLISH -> "Distant / Missing"
                    AppLanguage.CHINESE -> "久未联络"
                },
                tint = palette.warningText,
                modifier = Modifier.size(14.dp)
            )
        }
        if (npc.sectId != null) {
            Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = when (lang) {
                    AppLanguage.ARABIC -> "في طائفة"
                    AppLanguage.ENGLISH -> "Sect Disciple"
                    AppLanguage.CHINESE -> "宗门弟子"
                },
                tint = palette.accentGold,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Interactive pinch/zoom Constellation Graph:
 * - Hero anchored at center
 * - NPCs positioned radially by closeness (higher meter -> closer orbit)
 * - Node color reflects RelationshipType; node size reflects cultivation importance
 * - Pinch to zoom (0.65x..2.4x) & drag to pan; tap any NPC node to open full NpcDetailPage
 */
@Composable
fun RelationshipConstellationView(
    character: Character,
    npcs: List<NpcRelationship>,
    onSelectNpc: (NpcRelationship) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val density = LocalDensity.current
    val feedback = rememberWuxiaFeedback()

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val orbitStroke = remember(density) {
        Stroke(
            width = with(density) { 0.8.dp.toPx() },
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
        )
    }

    WuxiaSurfaceCard(
        borderColor = palette.accentGold.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Constellation Legend + Reset zoom control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "كوكبة الروابط · قرّب باللمس"
                        AppLanguage.ENGLISH -> "Bond Constellation · Pinch & Drag"
                        AppLanguage.CHINESE -> "人脉星图 · 双指缩放拖拽"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentGold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        feedback.tapTick()
                        zoom = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("constellation_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = when (lang) {
                            AppLanguage.ARABIC -> "إعادة ضبط العرض"
                            AppLanguage.ENGLISH -> "Reset view"
                            AppLanguage.CHINESE -> "重置视图"
                        },
                        tint = palette.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(palette.base.copy(alpha = 0.65f))
                    .pointerInput(npcs.size) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.65f, 2.3f)
                            panOffset = Offset(
                                x = (panOffset.x + pan.x).coerceIn(-420f, 420f),
                                y = (panOffset.y + pan.y).coerceIn(-420f, 420f)
                            )
                        }
                    }
                    .testTag("constellation_canvas")
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val center = Offset(widthPx * 0.5f + panOffset.x, heightPx * 0.5f + panOffset.y)
                val maxOrbit = (minOf(widthPx, heightPx) * 0.42f) * zoom

                val nodePositions = remember(npcs, widthPx, heightPx, zoom, panOffset) {
                    npcs.mapIndexed { index, npc ->
                        val closenessNorm = ((npc.meter + 100) / 200f).coerceIn(0f, 1f)
                        val distanceFactor = (1f - closenessNorm * 0.64f).coerceIn(0.28f, 0.96f)
                        val orbitRadius = maxOrbit * distanceFactor
                        val angleRad = ((index.toDouble() / npcs.size.coerceAtLeast(1)) * 2.0 * PI) +
                            (abs(npc.npcId.hashCode()) % 37) * 0.03
                        val pos = Offset(
                            x = center.x + (cos(angleRad) * orbitRadius).toFloat(),
                            y = center.y + (sin(angleRad) * orbitRadius).toFloat()
                        )
                        npc to pos
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Concentric orbit rings
                    listOf(0.35f, 0.65f, 0.95f).forEach { factor ->
                        drawCircle(
                            color = palette.hairline.copy(alpha = 0.45f),
                            radius = maxOrbit * factor,
                            center = center,
                            style = orbitStroke
                        )
                    }
                    // Tether lines from Hero center to each NPC
                    nodePositions.forEach { (npc, pos) ->
                        val lineColor = relationshipTypeColor(npc.type, palette)
                        drawLine(
                            color = lineColor.copy(alpha = if (npc.isAlive) 0.48f else 0.20f),
                            start = center,
                            end = pos,
                            strokeWidth = if (npc.meter >= 50) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Hero node at center
                val heroSize = (54f * zoom.coerceIn(0.85f, 1.35f)).dp
                val heroHalfPx = with(density) { (heroSize / 2).toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (center.x - heroHalfPx).roundToInt(),
                                (center.y - heroHalfPx).roundToInt()
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    WuxiaAvatar(character = character, size = heroSize)
                }

                // NPC constellation nodes
                nodePositions.forEach { (npc, pos) ->
                    val importanceDp = (34f + npc.cultivationRealm.order * 2.4f + if (npc.type in listOf(RelationshipType.SPOUSE, RelationshipType.MASTER)) 6f else 0f)
                        .coerceIn(36f, 58f) * zoom.coerceIn(0.8f, 1.3f)
                    val nodeSize = importanceDp.dp
                    val halfPx = with(density) { (nodeSize / 2).toPx() }
                    val borderTint = relationshipTypeColor(npc.type, palette)
                    val nodeInteraction = remember(npc.npcId) { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pos.x - halfPx - with(density) { 18.dp.toPx() }).roundToInt(),
                                    (pos.y - halfPx).roundToInt()
                                )
                            }
                            .width(nodeSize + 36.dp)
                            .wuxiaPressFeedback(nodeInteraction)
                            .clickable(interactionSource = nodeInteraction, indication = null) {
                                feedback.tapTick()
                                onSelectNpc(npc)
                            }
                            .testTag("constellation_node_${npc.npcId}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(nodeSize)
                                .clip(CircleShape)
                                .border(2.dp, borderTint, CircleShape)
                        ) {
                            NpcAvatar(npc = npc, size = nodeSize)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.elevated.copy(alpha = 0.90f),
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.5.dp, borderTint.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = npc.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@WuxiaComponentPreviews
@Composable
private fun PeopleComponentsPreview() {
    val npc = NpcRelationship(
        npcId = "npc_master_1",
        name = "Master Qingfeng",
        gender = Gender.MALE,
        age = 58,
        type = RelationshipType.MASTER,
        meter = 72,
        cultivationRealm = Realm.ORIGIN_PALACE,
        sectId = "wudang",
        traits = listOf(Trait.BRAVE, Trait.GENIUS)
    )
    WuxiaPreviewBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NpcAvatar(npc = npc, size = 56.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(npc.name, style = MaterialTheme.typography.titleMedium, color = WuxiaTheme.colors.textPrimary)
                    NpcStatusIconsRow(npc = npc)
                }
                HeartAndBladeMeter(npc = npc)
            }
        }
    }
}
