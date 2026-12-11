package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.db.SaveMetadataEntity
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveSlotsScreen(
    saveSlots: List<SaveMetadataEntity>,
    savedCharactersMap: Map<String, Character>,
    slotPlaytimeSeconds: Map<String, Long>,
    activeCharacterId: String?,
    onLoadSlot: (String) -> Unit,
    onDeleteSlot: (String, String) -> Unit,
    onStartNewInSlot: () -> Unit,
    onBack: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    var pendingDelete by remember { mutableStateOf<SaveMetadataEntity?>(null) }

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري استدعاء السجلات المحفوظة..."
                AppLanguage.ENGLISH -> "Opening chronicle archives..."
                AppLanguage.CHINESE -> "正在翻阅江湖存档名录..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = stringResource(R.string.load_saved_lives),
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    val totalDisplayCount = maxOf(3, saveSlots.size + 1)
    val displaySlots: List<SaveMetadataEntity?> = remember(saveSlots, totalDisplayCount) {
        List(totalDisplayCount) { index -> saveSlots.getOrNull(index) }
    }

    val backDesc = when (lang) {
        AppLanguage.ARABIC -> "رجوع"
        AppLanguage.ENGLISH -> "Back"
        AppLanguage.CHINESE -> "返回"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val horizontalPad = if (maxWidth < 600.dp) 12.dp else 16.dp
        val isCompactWidth = maxWidth < 400.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = horizontalPad, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        feedback.pageTurn()
                        onBack()
                    },
                    modifier = Modifier.size(48.dp).testTag("save_slots_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc, tint = palette.accentGold)
                }
                Text(
                    text = stringResource(R.string.load_saved_lives),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                if (isCompactWidth) {
                    IconButton(
                        onClick = onStartNewInSlot,
                        modifier = Modifier.size(48.dp).testTag("save_slots_new_life")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.settings_new_life),
                            tint = palette.accentGold
                        )
                    }
                } else {
                    WuxiaButton(
                        onClick = onStartNewInSlot,
                        text = stringResource(R.string.settings_new_life),
                        icon = Icons.Default.Add,
                        variant = WuxiaButtonVariant.Secondary,
                        modifier = Modifier.testTag("save_slots_new_life")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (saveSlots.isEmpty()) {
                    item(key = "save_slots_empty_header") {
                        EmptyState(
                            title = when (lang) {
                                AppLanguage.ARABIC -> "لا توجد مخطوطات محفوظة بعد"
                                AppLanguage.ENGLISH -> "No Saved Chronicles Yet"
                                AppLanguage.CHINESE -> "暂无江湖存档"
                            },
                            message = when (lang) {
                                AppLanguage.ARABIC -> "اختر أي خانة أدناه لنسج حياة جديدة في عالم الفنون القتالية."
                                AppLanguage.ENGLISH -> "Choose any blank scroll slot below to begin your first martial chronicle."
                                AppLanguage.CHINESE -> "点击下方任意空白档位，即可书写你的第一段江湖传奇。"
                            },
                            sealChar = "卷"
                        )
                    }
                }

                itemsIndexed(
                    items = displaySlots,
                    key = { idx, slot -> slot?.slotId ?: "empty_$idx" }
                ) { index, slot ->
                    if (slot == null) {
                        EmptySaveSlotCard(
                            slotNumber = index + 1,
                            lang = lang,
                            arabicNumerals = arabicNumerals,
                            onCreateNew = {
                                feedback.tapTick()
                                onStartNewInSlot()
                            }
                        )
                    } else {
                        val charObj = savedCharactersMap[slot.characterId]
                        val playtimeSec = slotPlaytimeSeconds[slot.characterId] ?: 0L
                        val isCurrent = slot.characterId == activeCharacterId
                        PopulatedSaveSlotCard(
                            slotNumber = index + 1,
                            slot = slot,
                            character = charObj,
                            playtimeSeconds = playtimeSec,
                            isCurrent = isCurrent,
                            arabicNumerals = arabicNumerals,
                            lang = lang,
                            onLoad = { onLoadSlot(slot.characterId) },
                            onDelete = {
                                feedback.tapTick()
                                pendingDelete = slot
                            }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "حذف السجل؟"
                        AppLanguage.ENGLISH -> "Erase Chronicle?"
                        AppLanguage.CHINESE -> "删除此存档？"
                    },
                    color = palette.accentGold
                )
            },
            text = {
                val ageLine = when (lang) {
                    AppLanguage.ARABIC -> "${formatNumber(target.currentAge, arabicNumerals)} سنة"
                    AppLanguage.ENGLISH -> "Age ${formatNumber(target.currentAge, arabicNumerals)}"
                    AppLanguage.CHINESE -> "${formatNumber(target.currentAge, arabicNumerals)} 岁"
                }
                Text(
                    text = "${target.characterName} ($ageLine)",
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        feedback.tapTick()
                        onDeleteSlot(target.slotId, target.characterId)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "حذف"
                            AppLanguage.ENGLISH -> "Delete"
                            AppLanguage.CHINESE -> "删除"
                        },
                        color = palette.dangerText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "إلغاء"
                            AppLanguage.ENGLISH -> "Cancel"
                            AppLanguage.CHINESE -> "取消"
                        },
                        color = palette.textSecondary
                    )
                }
            },
            containerColor = palette.surface
        )
    }
}

@Composable
private fun PopulatedSaveSlotCard(
    slotNumber: Int,
    slot: SaveMetadataEntity,
    character: Character?,
    playtimeSeconds: Long,
    isCurrent: Boolean,
    arabicNumerals: Boolean,
    lang: AppLanguage,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val dateFormatted = remember(slot.saveDate) {
        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(slot.saveDate))
    }
    val playtimeText = formatPlaytime(playtimeSeconds, lang, arabicNumerals)
    val deleteDesc = when (lang) {
        AppLanguage.ARABIC -> "حذف السجل"
        AppLanguage.ENGLISH -> "Delete save"
        AppLanguage.CHINESE -> "删除存档"
    }

    WuxiaSurfaceCard(
        elevated = isCurrent,
        borderColor = if (isCurrent) palette.accentGold.copy(alpha = 0.78f) else palette.hairline,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (character != null) {
                    WuxiaAvatar(
                        character = character,
                        size = 58.dp,
                        inkFadeProgress = if (character.isAlive) 0f else 0.7f
                    )
                } else {
                    SealStamp(text = "卷", size = 48.dp, rotationDeg = -4f)
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = slot.characterName,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.accentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrent) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.positiveText.copy(alpha = 0.16f),
                                border = BorderStroke(0.5.dp, palette.positiveText.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "نشط"
                                        AppLanguage.ENGLISH -> "Active"
                                        AppLanguage.CHINESE -> "当前"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.positiveText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val slotMeta = when (lang) {
                        AppLanguage.ARABIC -> "خانة ${formatNumber(slotNumber, arabicNumerals)} · ${formatNumber(slot.currentAge, arabicNumerals)} سنة · الجيل ${formatNumber(slot.generation, arabicNumerals)}"
                        AppLanguage.ENGLISH -> "Slot ${formatNumber(slotNumber, arabicNumerals)} · Age ${formatNumber(slot.currentAge, arabicNumerals)} · Gen ${formatNumber(slot.generation, arabicNumerals)}"
                        AppLanguage.CHINESE -> "档位 ${formatNumber(slotNumber, arabicNumerals)} · ${formatNumber(slot.currentAge, arabicNumerals)} 岁 · 第${formatNumber(slot.generation, arabicNumerals)}代"
                    }
                    Text(
                        text = slotMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )

                    if (character != null) {
                        RealmAuraPill(realm = character.cultivation.realm, label = slot.realmLabel)
                    } else {
                        Text(slot.realmLabel, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "$playtimeText · $dateFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp).testTag("delete_slot_$slotNumber")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = deleteDesc, tint = palette.dangerText)
                    }
                    WuxiaButton(
                        onClick = onLoad,
                        text = stringResource(R.string.event_continue),
                        icon = Icons.Default.PlayArrow,
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier.testTag("load_slot_$slotNumber")
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySaveSlotCard(
    slotNumber: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onCreateNew: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val numText = formatNumber(slotNumber, arabicNumerals)
    val newLifeDesc = when (lang) {
        AppLanguage.ARABIC -> "بدء حياة جديدة"
        AppLanguage.ENGLISH -> "Start new life"
        AppLanguage.CHINESE -> "开启新人生"
    }

    WuxiaSurfaceCard(
        borderColor = palette.hairline,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onCreateNew)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "مخطوطة فارغة #$numText"
                        AppLanguage.ENGLISH -> "Empty Chronicle Slot #$numText"
                        AppLanguage.CHINESE -> "空白档位 #$numText"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "اضغط لبدء حياة قتالية جديدة"
                        AppLanguage.ENGLISH -> "Tap to forge a new martial destiny"
                        AppLanguage.CHINESE -> "轻触开启全新江湖人生"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
            }
            Icon(Icons.Default.Add, contentDescription = newLifeDesc, tint = palette.accentGold)
        }
    }
}

private fun formatPlaytime(seconds: Long, lang: AppLanguage, arabicNumerals: Boolean): String {
    val mins = (seconds / 60L).toInt()
    val hrs = mins / 60
    val remMins = mins % 60
    val remSecs = (seconds % 60L).toInt()
    return when {
        hrs > 0 -> "${formatNumber(hrs, arabicNumerals)}h ${formatNumber(remMins, arabicNumerals)}m"
        mins > 0 -> "${formatNumber(mins, arabicNumerals)}m ${formatNumber(remSecs, arabicNumerals)}s"
        else -> when (lang) {
            AppLanguage.ARABIC -> "${formatNumber(remSecs, arabicNumerals)} ث"
            AppLanguage.ENGLISH -> "${formatNumber(remSecs, arabicNumerals)}s"
            AppLanguage.CHINESE -> "${formatNumber(remSecs, arabicNumerals)}秒"
        }
    }
}

