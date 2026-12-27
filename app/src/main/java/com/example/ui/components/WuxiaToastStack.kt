package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.GameUiState
import com.example.ui.animation.WuxiaMotion
import com.example.ui.navigation.ROUTE_CULTIVATION
import com.example.ui.navigation.ROUTE_LIFE
import com.example.ui.navigation.ROUTE_PEOPLE
import com.example.ui.navigation.ROUTE_PROFILE
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.SmartsAmber
import com.example.ui.theme.WuxiaTheme
import kotlinx.coroutines.delay

enum class WuxiaToastKind {
    ACHIEVEMENT,
    GOSSIP,
    BREAKTHROUGH,
    NPC_DEATH,
    INFO
}

data class WuxiaToastItem(
    val id: String,
    val kind: WuxiaToastKind,
    val title: String,
    val body: String,
    val targetRoute: String
)

class WuxiaToastController {
    val items = mutableStateListOf<WuxiaToastItem>()

    fun enqueue(item: WuxiaToastItem) {
        if (items.any { it.id == item.id }) return
        items.add(0, item)
        if (items.size > 3) {
            items.removeAt(items.lastIndex)
        }
    }

    fun dismiss(id: String) {
        items.removeAll { it.id == id }
    }
}

/**
 * Observes GameUiState deltas in the UI presentation layer without modifying GameViewModel,
 * emitting top-anchored notifications for achievements, gossip, breakthroughs, NPC deaths, and banners.
 */
@Composable
fun rememberWuxiaToastController(
    state: GameUiState,
    onClearBanner: () -> Unit
): WuxiaToastController {
    val controller = remember { WuxiaToastController() }
    val lang = LocalAppLanguage.current

    var trackedCharId by remember { mutableStateOf<String?>(null) }
    var knownAchievements by remember { mutableStateOf<Set<String>>(emptySet()) }
    var knownGossip by remember { mutableStateOf<Set<String>>(emptySet()) }
    var knownDeadNpcs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastBreakthroughKey by remember { mutableStateOf<String?>(null) }

    val character = state.character
    LaunchedEffect(character?.id, character?.achievements, character?.relationships, state.gossipList) {
        if (character == null) {
            trackedCharId = null
            knownAchievements = emptySet()
            knownGossip = emptySet()
            knownDeadNpcs = emptySet()
            return@LaunchedEffect
        }

        val currentAch = character.achievements.map { it.id }.toSet()
        val currentGossip = state.gossipList.map { it.id }.toSet()
        val currentDead = character.relationships.filter { !it.isAlive }.map { it.npcId }.toSet()

        if (trackedCharId != character.id) {
            // Initial load or slot switch: seed baselines without flooding notifications
            trackedCharId = character.id
            knownAchievements = currentAch
            knownGossip = currentGossip
            knownDeadNpcs = currentDead
            return@LaunchedEffect
        }

        // 1. Newly unlocked achievements
        character.achievements.filter { it.id !in knownAchievements }.forEach { ach ->
            controller.enqueue(
                WuxiaToastItem(
                    id = "ach_${ach.id}",
                    kind = WuxiaToastKind.ACHIEVEMENT,
                    title = when (lang) {
                        AppLanguage.ARABIC -> "إنجاز جديد"
                        AppLanguage.ENGLISH -> "Achievement Unlocked"
                        AppLanguage.CHINESE -> "成就解锁"
                    },
                    body = ach.title(lang),
                    targetRoute = ROUTE_PROFILE
                )
            )
        }

        // 2. Incoming gossip
        state.gossipList.filter { it.id !in knownGossip }.forEach { g ->
            controller.enqueue(
                WuxiaToastItem(
                    id = "gossip_${g.id}",
                    kind = WuxiaToastKind.GOSSIP,
                    title = when (lang) {
                        AppLanguage.ARABIC -> "همسات الجيانغهو"
                        AppLanguage.ENGLISH -> "Jianghu Gossip"
                        AppLanguage.CHINESE -> "江湖传闻"
                    },
                    body = g.content(lang),
                    targetRoute = ROUTE_PROFILE
                )
            )
        }

        // 3. Newly deceased NPCs
        character.relationships.filter { !it.isAlive && it.npcId !in knownDeadNpcs }.forEach { npc ->
            controller.enqueue(
                WuxiaToastItem(
                    id = "npc_death_${npc.npcId}_${character.currentAge}",
                    kind = WuxiaToastKind.NPC_DEATH,
                    title = when (lang) {
                        AppLanguage.ARABIC -> "رحيل أحد المعارف"
                        AppLanguage.ENGLISH -> "Passing in the Jianghu"
                        AppLanguage.CHINESE -> "故人辞世"
                    },
                    body = npc.name,
                    targetRoute = ROUTE_PEOPLE
                )
            )
        }

        knownAchievements = currentAch
        knownGossip = currentGossip
        knownDeadNpcs = currentDead
    }

    // 4. Realm Breakthrough result notification
    LaunchedEffect(state.activeBreakthroughResult) {
        val res = state.activeBreakthroughResult ?: return@LaunchedEffect
        val key = "${res.newCultivation.realm.name}_${res.newCultivation.progress}_${res.success}_${res.summaryEn.hashCode()}"
        if (key != lastBreakthroughKey) {
            lastBreakthroughKey = key
            val body = when (lang) {
                AppLanguage.ARABIC -> res.summaryAr
                AppLanguage.ENGLISH -> res.summaryEn
                AppLanguage.CHINESE -> res.summaryZh
            }
            controller.enqueue(
                WuxiaToastItem(
                    id = "bt_$key",
                    kind = WuxiaToastKind.BREAKTHROUGH,
                    title = when (lang) {
                        AppLanguage.ARABIC -> if (res.success) "اختراق روحي ناجح" else "انتكاس في التشي"
                        AppLanguage.ENGLISH -> if (res.success) "Realm Breakthrough" else "Qi Deviation"
                        AppLanguage.CHINESE -> if (res.success) "境界突破" else "走火入魔"
                    },
                    body = body,
                    targetRoute = ROUTE_CULTIVATION
                )
            )
        }
    }

    // 5. General ViewModel bannerMessage routed through the top-anchored stack
    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage ?: return@LaunchedEffect
        controller.enqueue(
            WuxiaToastItem(
                id = "info_${msg.hashCode()}_${System.nanoTime()}",
                kind = WuxiaToastKind.INFO,
                title = when (lang) {
                    AppLanguage.ARABIC -> "ملاحظة المخطوطة"
                    AppLanguage.ENGLISH -> "Chronicle Notice"
                    AppLanguage.CHINESE -> "江湖简报"
                },
                body = msg,
                targetRoute = ROUTE_LIFE
            )
        )
        onClearBanner()
    }

    return controller
}

/**
 * Top-anchored notification banner stack with auto-dismiss, swipe-to-dismiss, and tap routing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuxiaToastStack(
    toasts: List<WuxiaToastItem>,
    onDismiss: (String) -> Unit,
    onTap: (WuxiaToastItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        toasts.forEach { toast ->
            LaunchedEffect(toast.id) {
                delay(4200L)
                onDismiss(toast.id)
            }

            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    if (value != SwipeToDismissBoxValue.Settled) {
                        onDismiss(toast.id)
                        true
                    } else false
                }
            )

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(WuxiaMotion.fastSpec(reducedMotion)) +
                    slideInVertically(WuxiaMotion.normalSpec(reducedMotion)) { -it },
                exit = fadeOut(WuxiaMotion.fastSpec(reducedMotion)) +
                    slideOutVertically(WuxiaMotion.fastSpec(reducedMotion)) { -it }
            ) {
                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {},
                    modifier = Modifier.widthIn(max = 560.dp)
                ) {
                    WuxiaToastBanner(
                        toast = toast,
                        onTap = {
                            onTap(toast)
                            onDismiss(toast.id)
                        },
                        onClose = { onDismiss(toast.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WuxiaToastBanner(
    toast: WuxiaToastItem,
    onTap: () -> Unit,
    onClose: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val (accent, icon) = toastAccentAndIcon(toast.kind, palette, semantic)
    val dismissLabel = when (lang) {
        AppLanguage.ARABIC -> "إغلاق الإشعار"
        AppLanguage.ENGLISH -> "Dismiss notification"
        AppLanguage.CHINESE -> "关闭通知"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onTap)
            .testTag("wuxia_toast_${toast.kind.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = toast.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = toast.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("wuxia_toast_dismiss_${toast.kind.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = dismissLabel,
                    tint = palette.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun toastAccentAndIcon(
    kind: WuxiaToastKind,
    palette: com.example.ui.theme.WuxiaPalette,
    semantic: com.example.ui.theme.WuxiaSemanticColors
): Pair<Color, ImageVector> = when (kind) {
    WuxiaToastKind.ACHIEVEMENT -> palette.accentGold to Icons.Default.EmojiEvents
    WuxiaToastKind.GOSSIP -> palette.warningText to Icons.Default.Campaign
    WuxiaToastKind.BREAKTHROUGH -> palette.positiveText to Icons.Default.AutoAwesome
    WuxiaToastKind.NPC_DEATH -> palette.dangerText to Icons.Default.HeartBroken
    WuxiaToastKind.INFO -> (if (palette.isDark) semantic.charm else Color(0xFF6B3AA8)) to Icons.Default.Info
}

@WuxiaComponentPreviews
@Composable
private fun WuxiaToastStackPreview() {
    val samples = listOf(
        WuxiaToastItem(
            id = "t1",
            kind = WuxiaToastKind.ACHIEVEMENT,
            title = "Achievement Unlocked",
            body = "Sword Heart Awakened — Mastered 3 martial arts",
            targetRoute = ROUTE_PROFILE
        ),
        WuxiaToastItem(
            id = "t2",
            kind = WuxiaToastKind.BREAKTHROUGH,
            title = "Realm Breakthrough",
            body = "Ascended to Qi Accumulation · Early",
            targetRoute = ROUTE_CULTIVATION
        ),
        WuxiaToastItem(
            id = "t3",
            kind = WuxiaToastKind.NPC_DEATH,
            title = "Passing in the Jianghu",
            body = "Elder Shen has passed away.",
            targetRoute = ROUTE_PEOPLE
        )
    )
    WuxiaPreviewBox {
        WuxiaToastStack(
            toasts = samples,
            onDismiss = {},
            onTap = {}
        )
    }
}
