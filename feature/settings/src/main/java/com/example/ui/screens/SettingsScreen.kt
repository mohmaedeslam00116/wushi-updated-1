package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.repository.UserPreferences
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    hasActiveCharacter: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onDyslexiaFontChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onTypewriterSpeedChange: (Int) -> Unit,
    onAutoAdvanceDefaultChange: (Boolean) -> Unit,
    onArabicNumeralsChange: (Boolean) -> Unit,
    onColorblindModeChange: (Boolean) -> Unit,
    onRomanceIntensityChange: (Int) -> Unit,
    onViolenceIntensityChange: (Int) -> Unit,
    onSaveNow: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onRequestExportJson: ((String?) -> Unit) -> Unit,
    onImportJson: (String, (Boolean) -> Unit) -> Unit,
    onReplayOnboarding: () -> Unit,
    onResetAllData: () -> Unit,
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
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var exportedJson by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val backLabel = when (lang) {
        AppLanguage.ARABIC -> "رجوع"
        AppLanguage.ENGLISH -> "Back"
        AppLanguage.CHINESE -> "返回"
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp)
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
                    modifier = Modifier.size(48.dp).testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel, tint = palette.accentGold)
                }
                Text(
                    text = stringResource(R.string.profile_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            if (isLoading) {
                LoadingState(
                    message = when (lang) {
                        AppLanguage.ARABIC -> "جاري تحميل الإعدادات..."
                        AppLanguage.ENGLISH -> "Loading settings..."
                        AppLanguage.CHINESE -> "正在加载设置..."
                    }
                )
                return@Column
            }

            if (!errorMessage.isNullOrBlank()) {
                ErrorState(
                    title = stringResource(R.string.profile_settings),
                    message = errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Language & Numerals
                item(key = "settings_language") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppLanguage.entries.forEach { option ->
                                    FilterChip(
                                        selected = preferences.language == option,
                                        onClick = {
                                            feedback.tapTick()
                                            onLanguageChange(option)
                                        },
                                        label = { Text(option.displayName) },
                                        modifier = Modifier.testTag("lang_${option.code}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AntiqueGold,
                                            selectedLabelColor = InkBase,
                                            containerColor = palette.elevated,
                                            labelColor = palette.textSecondary
                                        )
                                    )
                                }
                            }
                            SettingsSwitchRow(
                                title = stringResource(R.string.settings_arabic_numerals),
                                checked = preferences.arabicNumerals,
                                onCheckedChange = {
                                    feedback.tapTick()
                                    onArabicNumeralsChange(it)
                                }
                            )
                        }
                    }
                }

                // 2. Display & Accessibility
                item(key = "settings_accessibility") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "العرض وسهولة الوصول"
                                    AppLanguage.ENGLISH -> "Display & Accessibility"
                                    AppLanguage.CHINESE -> "显示与无障碍"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            val scalePct = formatNumber((preferences.textScale * 100).roundToInt(), arabicNumerals)
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "حجم النص: $scalePct%"
                                    AppLanguage.ENGLISH -> "Text Size: $scalePct%"
                                    AppLanguage.CHINESE -> "字体缩放：$scalePct%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Slider(
                                value = preferences.textScale,
                                onValueChange = onTextScaleChange,
                                valueRange = 0.85f..1.30f,
                                steps = 8,
                                modifier = Modifier.testTag("settings_text_scale_slider"),
                                colors = SliderDefaults.colors(thumbColor = palette.accentGold, activeTrackColor = palette.accentGold)
                            )
                            SettingsSwitchRow(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "خط سهل القراءة لعسر القراءة"
                                    AppLanguage.ENGLISH -> "Dyslexia-Friendly Font (Lexend)"
                                    AppLanguage.CHINESE -> "阅读障碍友好字体"
                                },
                                checked = preferences.dyslexiaFontEnabled,
                                onCheckedChange = {
                                    feedback.tapTick()
                                    onDyslexiaFontChange(it)
                                },
                                switchModifier = Modifier.testTag("settings_dyslexia_switch")
                            )
                            SettingsSwitchRow(
                                title = stringResource(R.string.settings_reduced_motion),
                                checked = preferences.reducedMotion,
                                onCheckedChange = {
                                    feedback.tapTick()
                                    onReducedMotionChange(it)
                                },
                                switchModifier = Modifier.testTag("settings_reduced_motion_switch")
                            )
                            SettingsSwitchRow(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "وضع ملائم لعمى الألوان"
                                    AppLanguage.ENGLISH -> "Colorblind-Friendly Mode"
                                    AppLanguage.CHINESE -> "色盲友好高对比模式"
                                },
                                checked = preferences.colorblindMode,
                                onCheckedChange = {
                                    feedback.tapTick()
                                    onColorblindModeChange(it)
                                },
                                switchModifier = Modifier.testTag("settings_colorblind_switch")
                            )
                        }
                    }
                }

                // 3. Sensory, Audio & Narrative Pacing
                item(key = "settings_audio_sensory") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الصوت والاهتزاز وسرعة السرد"
                                    AppLanguage.ENGLISH -> "Sensory, Audio & Narrative"
                                    AppLanguage.CHINESE -> "触感、音效与叙事节奏"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            SettingsSwitchRow(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "الاهتزاز التفاعلي (Haptics)"
                                    AppLanguage.ENGLISH -> "Haptics Feedback"
                                    AppLanguage.CHINESE -> "震动触感反馈"
                                },
                                checked = preferences.hapticsEnabled,
                                onCheckedChange = {
                                    onHapticsChange(it)
                                    if (it) feedback.tapTick()
                                },
                                switchModifier = Modifier.testTag("settings_haptics_switch")
                            )
                            val masterPct = formatNumber((preferences.masterVolume * 100).roundToInt(), arabicNumerals)
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مستوى الصوت الرئيسي: $masterPct%"
                                    AppLanguage.ENGLISH -> "Master Volume: $masterPct%"
                                    AppLanguage.CHINESE -> "主音量：$masterPct%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Slider(
                                value = preferences.masterVolume,
                                onValueChange = onMasterVolumeChange,
                                onValueChangeFinished = { feedback.tapTick() },
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("settings_master_volume_slider"),
                                colors = SliderDefaults.colors(thumbColor = palette.accentGold, activeTrackColor = palette.accentGold)
                            )
                            val sfxPct = formatNumber((preferences.soundVolume * 100).roundToInt(), arabicNumerals)
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "صوت التأثيرات (SFX): $sfxPct%"
                                    AppLanguage.ENGLISH -> "SFX Volume: $sfxPct%"
                                    AppLanguage.CHINESE -> "音效音量 (SFX)：$sfxPct%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Slider(
                                value = preferences.soundVolume,
                                onValueChange = onSoundVolumeChange,
                                onValueChangeFinished = { feedback.tapTick() },
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("settings_sfx_volume_slider"),
                                colors = SliderDefaults.colors(thumbColor = QiJadeCyan, activeTrackColor = QiJadeCyan)
                            )
                            val musicPct = formatNumber((preferences.musicVolume * 100).roundToInt(), arabicNumerals)
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مستوى الموسيقى والأجواء: $musicPct%"
                                    AppLanguage.ENGLISH -> "Music & Ambience Volume: $musicPct%"
                                    AppLanguage.CHINESE -> "配乐与环境音量：$musicPct%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Slider(
                                value = preferences.musicVolume,
                                onValueChange = onMusicVolumeChange,
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("settings_music_volume_slider"),
                                colors = SliderDefaults.colors(thumbColor = palette.accentGold, activeTrackColor = palette.accentGold)
                            )

                            CloudDivider()
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "سرعة الآلة الكاتبة"
                                    AppLanguage.ENGLISH -> "Typewriter Speed"
                                    AppLanguage.CHINESE -> "文字逐字显示速度"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val speedLabels = when (lang) {
                                    AppLanguage.ARABIC -> listOf(1 to "بطيء", 2 to "متوسط", 3 to "سريع")
                                    AppLanguage.ENGLISH -> listOf(1 to "Slow", 2 to "Normal", 3 to "Fast")
                                    AppLanguage.CHINESE -> listOf(1 to "缓墨", 2 to "适中", 3 to "疾书")
                                }
                                speedLabels.forEach { (speedVal, label) ->
                                    FilterChip(
                                        selected = preferences.typewriterSpeed == speedVal,
                                        onClick = {
                                            feedback.tapTick()
                                            onTypewriterSpeedChange(speedVal)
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

                            SettingsSwitchRow(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "تفعيل التقدم التلقائي للأحداث"
                                    AppLanguage.ENGLISH -> "Auto-Advance Single Events"
                                    AppLanguage.CHINESE -> "默认自动推进单选事件"
                                },
                                checked = preferences.autoAdvanceDefault,
                                onCheckedChange = {
                                    feedback.tapTick()
                                    onAutoAdvanceDefaultChange(it)
                                }
                            )
                        }
                    }
                }

                // 4. Content Intensity Toggles
                item(key = "settings_intensity") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "تفضيلات شدة المحتوى"
                                    AppLanguage.ENGLISH -> "Content Intensity Filters"
                                    AppLanguage.CHINESE -> "内容尺度偏好"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الخطوط العاطفية"
                                    AppLanguage.ENGLISH -> "Romance Intensity"
                                    AppLanguage.CHINESE -> "情缘线表现"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val rOptions = when (lang) {
                                    AppLanguage.ARABIC -> listOf(0 to "معطل", 1 to "لطيف", 2 to "كامل")
                                    AppLanguage.ENGLISH -> listOf(0 to "Off", 1 to "Mild", 2 to "Full")
                                    AppLanguage.CHINESE -> listOf(0 to "关闭", 1 to "含蓄", 2 to "完整")
                                }
                                rOptions.forEach { (lvl, lbl) ->
                                    FilterChip(
                                        selected = preferences.romanceIntensity == lvl,
                                        onClick = {
                                            feedback.tapTick()
                                            onRomanceIntensityChange(lvl)
                                        },
                                        label = { Text(lbl) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AntiqueGold,
                                            selectedLabelColor = InkBase,
                                            containerColor = palette.elevated,
                                            labelColor = palette.textSecondary
                                        )
                                    )
                                }
                            }
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "شدة القتال والصراع"
                                    AppLanguage.ENGLISH -> "Combat & Conflict Intensity"
                                    AppLanguage.CHINESE -> "江湖冲突强度"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val vOptions = when (lang) {
                                    AppLanguage.ARABIC -> listOf(0 to "ودي", 1 to "قياسي", 2 to "مكثف")
                                    AppLanguage.ENGLISH -> listOf(0 to "Mild", 1 to "Standard", 2 to "Intense")
                                    AppLanguage.CHINESE -> listOf(0 to "温和", 1 to "标准", 2 to "凌厉")
                                }
                                vOptions.forEach { (lvl, lbl) ->
                                    FilterChip(
                                        selected = preferences.violenceIntensity == lvl,
                                        onClick = {
                                            feedback.tapTick()
                                            onViolenceIntensityChange(lvl)
                                        },
                                        label = { Text(lbl) },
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

                // 5. Save Management, JSON Export/Import, Onboarding Replay & Reset
                item(key = "settings_saves_reset") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.load_saved_lives),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!hasActiveCharacter) {
                                EmptyState(
                                    title = when (lang) {
                                        AppLanguage.ARABIC -> "لا توجد حياة نشطة"
                                        AppLanguage.ENGLISH -> "No Active Chronicle"
                                        AppLanguage.CHINESE -> "暂无进行中的江湖人生"
                                    },
                                    message = when (lang) {
                                        AppLanguage.ARABIC -> "افتح خانات الحفظ أو استورد مخطوطة JSON للاستئناف."
                                        AppLanguage.ENGLISH -> "Open Save Slots or import a chronicle JSON to resume."
                                        AppLanguage.CHINESE -> "可前往存档管理或导入 JSON 存档继续冒险。"
                                    },
                                    sealChar = "卷"
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hasActiveCharacter) {
                                    WuxiaButton(
                                        onClick = onSaveNow,
                                        text = stringResource(R.string.settings_save_now),
                                        variant = WuxiaButtonVariant.Primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                WuxiaButton(
                                    onClick = onOpenSaveSlots,
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "خانات الحفظ"
                                        AppLanguage.ENGLISH -> "Save Slots"
                                        AppLanguage.CHINESE -> "管理存档"
                                    },
                                    icon = Icons.Default.FolderOpen,
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier.weight(1f).testTag("settings_save_slots_button")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WuxiaButton(
                                    onClick = {
                                        onRequestExportJson { json ->
                                            if (json != null) exportedJson = json
                                        }
                                    },
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "تصدير JSON"
                                        AppLanguage.ENGLISH -> "Export JSON"
                                        AppLanguage.CHINESE -> "导出存档"
                                    },
                                    icon = Icons.Default.Upload,
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier.weight(1f).testTag("settings_export_json_button")
                                )
                                WuxiaButton(
                                    onClick = {
                                        importInput = ""
                                        importError = false
                                        showImportDialog = true
                                    },
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "استيراد JSON"
                                        AppLanguage.ENGLISH -> "Import JSON"
                                        AppLanguage.CHINESE -> "导入存档"
                                    },
                                    icon = Icons.Default.Download,
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier.weight(1f).testTag("settings_import_json_button")
                                )
                            }

                            CloudDivider()

                            WuxiaButton(
                                onClick = {
                                    onReplayOnboarding()
                                    onBack()
                                },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "إعادة عرض الدليل التفاعلي"
                                    AppLanguage.ENGLISH -> "Replay Interactive Guide"
                                    AppLanguage.CHINESE -> "重温新手引导"
                                },
                                icon = Icons.AutoMirrored.Filled.HelpOutline,
                                variant = WuxiaButtonVariant.Ghost,
                                modifier = Modifier.fillMaxWidth().testTag("settings_replay_onboarding")
                            )

                            WuxiaButton(
                                onClick = { showResetConfirm = true },
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مسح كل البيانات"
                                    AppLanguage.ENGLISH -> "Reset All Chronicles"
                                    AppLanguage.CHINESE -> "清空全部记录"
                                },
                                icon = Icons.Default.DeleteForever,
                                variant = WuxiaButtonVariant.Danger,
                                modifier = Modifier.fillMaxWidth().testTag("settings_reset_all_button")
                            )
                        }
                    }
                }
            }
        }
    }

    // Export JSON Dialog (Copy + Share)
    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJson = null },
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تصدير المخطوطة (JSON)"
                        AppLanguage.ENGLISH -> "Export Save (JSON)"
                        AppLanguage.CHINESE -> "导出存档文本 (JSON)"
                    },
                    color = palette.accentGold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = json,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WuxiaButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(json))
                                exportedJson = null
                            },
                            text = when (lang) {
                                AppLanguage.ARABIC -> "نسخ"
                                AppLanguage.ENGLISH -> "Copy"
                                AppLanguage.CHINESE -> "复制"
                            },
                            icon = Icons.Default.ContentCopy,
                            variant = WuxiaButtonVariant.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        WuxiaButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    type = "text/plain"
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Export WuxiaLife Save")) }
                            },
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مشاركة"
                                AppLanguage.ENGLISH -> "Share"
                                AppLanguage.CHINESE -> "分享"
                            },
                            icon = Icons.Default.Share,
                            variant = WuxiaButtonVariant.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { exportedJson = null }) {
                    Text(stringResource(R.string.event_continue), color = palette.accentGold)
                }
            },
            containerColor = palette.surface
        )
    }

    // Import JSON Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "استيراد ملف حفظ JSON"
                        AppLanguage.ENGLISH -> "Paste Save JSON"
                        AppLanguage.CHINESE -> "粘贴存档 JSON"
                    },
                    color = palette.accentGold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importInput,
                        onValueChange = {
                            importInput = it
                            importError = false
                        },
                        maxLines = 6,
                        label = { Text("JSON") },
                        modifier = Modifier.fillMaxWidth().testTag("import_json_input")
                    )
                    if (importError) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "صيغة JSON غير صالحة."
                                AppLanguage.ENGLISH -> "Invalid save JSON format."
                                AppLanguage.CHINESE -> "存档格式无效，请检查后重试。"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dangerText
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportJson(importInput) { ok ->
                            if (ok) showImportDialog = false
                            else importError = true
                        }
                    }
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "استيراد"
                            AppLanguage.ENGLISH -> "Import"
                            AppLanguage.CHINESE -> "导入"
                        },
                        color = palette.positiveText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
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

    // Reset All Confirmation
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تأكيد مسح جميع البيانات؟"
                        AppLanguage.ENGLISH -> "Erase All Save Data?"
                        AppLanguage.CHINESE -> "确认清空所有数据？"
                    },
                    color = palette.dangerText
                )
            },
            text = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "سيتم حذف جميع الشخصيات والسجلات المحفوظة نهائياً."
                        AppLanguage.ENGLISH -> "All saved characters, chronicles, and gossips will be permanently removed."
                        AppLanguage.CHINESE -> "所有角色、存档与江湖记录将被永久清除。"
                    },
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    }
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تأكيد المسح"
                            AppLanguage.ENGLISH -> "Erase Everything"
                            AppLanguage.CHINESE -> "确认清空"
                        },
                        color = palette.dangerText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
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
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchModifier)
    }
}
