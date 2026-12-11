package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.Character
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.TombstoneRecordCard
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    activeCharacter: Character?,
    saveCount: Int,
    lastEpitaph: String?,
    onContinue: () -> Unit,
    onNewLife: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenLegacyHall: () -> Unit,
    onOpenSettings: () -> Unit,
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

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري فتح بوابة الجيانغهو..."
                AppLanguage.ENGLISH -> "Unfurling the Jianghu scroll..."
                AppLanguage.CHINESE -> "正在开启江湖画卷..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = stringResource(R.string.app_name),
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    val mistShift = if (reducedMotion) {
        0.3f
    } else {
        val inf = rememberInfiniteTransition(label = "menu_parallax")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse),
            label = "mist_drift"
        )
        v
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth < 600.dp) 14.dp else 20.dp
        val accentGold = palette.accentGold

        // Atmospheric Ink-Wash Landscape & Celestial Compass Backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics {}
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val skyBrush = Brush.verticalGradient(
                        colors = listOf(
                            palette.base,
                            palette.surface.copy(alpha = 0.94f),
                            palette.base
                        )
                    )
                    val moonGlowRadius = (w * 0.30f).coerceAtLeast(1f)
                    val moonDiscRadius = w * 0.072f
                    val moonBrush = Brush.radialGradient(
                        colors = listOf(accentGold.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset.Zero,
                        radius = moonGlowRadius
                    )
                    val moonDiscColor = accentGold.copy(alpha = 0.44f)
                    val haloStroke = Stroke(width = 1.dp.toPx())
                    val haloColor = accentGold.copy(alpha = 0.16f)

                    val farRidge = Path().apply {
                        moveTo(-w * 0.2f, h * 0.68f)
                        lineTo(w * 0.15f, h * 0.42f)
                        lineTo(w * 0.42f, h * 0.56f)
                        lineTo(w * 0.68f, h * 0.37f)
                        lineTo(w * 0.95f, h * 0.53f)
                        lineTo(w * 1.2f, h * 0.68f)
                        lineTo(w * 1.2f, h)
                        lineTo(-w * 0.2f, h)
                        close()
                    }
                    val midRidge = Path().apply {
                        moveTo(-w * 0.25f, h * 0.78f)
                        lineTo(w * 0.22f, h * 0.55f)
                        lineTo(w * 0.50f, h * 0.67f)
                        lineTo(w * 0.80f, h * 0.50f)
                        lineTo(w * 1.25f, h * 0.76f)
                        lineTo(w * 1.25f, h)
                        lineTo(-w * 0.25f, h)
                        close()
                    }
                    val foreRidge = Path().apply {
                        moveTo(-w * 0.25f, h * 0.88f)
                        lineTo(w * 0.28f, h * 0.73f)
                        lineTo(w * 0.62f, h * 0.84f)
                        lineTo(w * 0.90f, h * 0.70f)
                        lineTo(w * 1.25f, h * 0.86f)
                        lineTo(w * 1.25f, h)
                        lineTo(-w * 0.25f, h)
                        close()
                    }

                    val farColor = if (palette.isDark) Color(0xFF1A1816).copy(alpha = 0.72f) else palette.elevated.copy(alpha = 0.55f)
                    val midColor = if (palette.isDark) Color(0xFF131110).copy(alpha = 0.84f) else palette.surface.copy(alpha = 0.75f)
                    val foreColor = if (palette.isDark) palette.base.copy(alpha = 0.96f) else palette.elevated.copy(alpha = 0.92f)

                    val mistBrush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accentGold.copy(alpha = 0.08f), Color.Transparent),
                        startY = 0f,
                        endY = 140f
                    )
                    val mistSize = Size(w, 140f)

                    onDrawBehind {
                        drawRect(brush = skyBrush)

                        val moonX = w * (0.76f - mistShift * 0.03f)
                        val moonY = h * 0.16f
                        translate(left = moonX, top = moonY) {
                            drawCircle(brush = moonBrush, radius = moonGlowRadius, center = Offset.Zero)
                            drawCircle(color = moonDiscColor, radius = moonDiscRadius, center = Offset.Zero)
                            drawCircle(color = haloColor, radius = moonDiscRadius * 1.9f, center = Offset.Zero, style = haloStroke)
                            drawCircle(color = haloColor, radius = moonDiscRadius * 2.6f, center = Offset.Zero, style = haloStroke)
                        }

                        val farDrift = (mistShift - 0.5f) * w * 0.04f
                        translate(left = farDrift) { drawPath(farRidge, color = farColor) }

                        val midDrift = (mistShift - 0.5f) * w * 0.08f
                        translate(left = -midDrift) { drawPath(midRidge, color = midColor) }

                        val mistY = h * 0.60f + sin(mistShift * Math.PI).toFloat() * 14f
                        translate(top = mistY - 70f) {
                            drawRect(brush = mistBrush, topLeft = Offset.Zero, size = mistSize)
                        }

                        val foreDrift = (mistShift - 0.5f) * w * 0.12f
                        translate(left = foreDrift) { drawPath(foreRidge, color = foreColor) }
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Imperial Crest Emblem
                Surface(
                    shape = CircleShape,
                    color = palette.surface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.accentGold.copy(alpha = 0.45f)),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SealStamp(text = "武", size = 56.dp, rotationDeg = -6f)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.accentGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CinnabarPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(0.6.dp, CinnabarPrimary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "سِجِلّ السيف والتشي والمصير"
                                AppLanguage.ENGLISH -> "Chronicles of Blade, Qi & Lineage"
                                AppLanguage.CHINESE -> "一卷墨染山河 · 江湖百世传奇"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }

                // Active Hero Chronicle Gate
                if (activeCharacter != null) {
                    ScrollCard(
                        accentColor = palette.accentGold,
                        backgroundColor = palette.surface.copy(alpha = 0.94f),
                        showCorners = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(palette.accentGold.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    WuxiaAvatar(character = activeCharacter, size = 50.dp)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = activeCharacter.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.accentGold.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> activeCharacter.expansion.background.labelAr
                                                    AppLanguage.ENGLISH -> activeCharacter.expansion.background.labelEn
                                                    AppLanguage.CHINESE -> activeCharacter.expansion.background.labelZh
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accentGold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    val ageText = when (lang) {
                                        AppLanguage.ARABIC -> "${formatNumber(activeCharacter.currentAge, arabicNumerals)} سنة"
                                        AppLanguage.ENGLISH -> "Age ${formatNumber(activeCharacter.currentAge, arabicNumerals)}"
                                        AppLanguage.CHINESE -> "${formatNumber(activeCharacter.currentAge, arabicNumerals)} 岁"
                                    }
                                    Text(
                                        text = "$ageText · ${activeCharacter.cultivation.displayName(lang)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activeCharacter.expansion.rootProfile.displayName(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.positiveText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            WuxiaButton(
                                onClick = onContinue,
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "متابعة الرحلة الحالية"
                                    AppLanguage.ENGLISH -> "Continue Chronicle"
                                    AppLanguage.CHINESE -> "继续江湖路"
                                },
                                icon = Icons.Default.PlayArrow,
                                variant = WuxiaButtonVariant.Primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("menu_continue_button")
                            )
                        }
                    }
                } else if (saveCount == 0) {
                    ScrollCard(
                        accentColor = palette.accentGold,
                        backgroundColor = palette.surface.copy(alpha = 0.92f),
                        showCorners = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EmptyState(
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "مخطوطة بيضاء تنتظر اسمك"
                                    AppLanguage.ENGLISH -> "Your Blank Scroll Awaits"
                                    AppLanguage.CHINESE -> "竹简待书"
                                },
                                message = when (lang) {
                                    AppLanguage.ARABIC -> "اختر خلفيتك ونجم مصيرك لتخطّ سيرة بطلٍ جديد في عالم الأنهار والبحيرات."
                                    AppLanguage.ENGLISH -> "Choose your origin and destiny star to begin carving a legend across the Jianghu."
                                    AppLanguage.CHINESE -> "选定出身与命星，开启你的武林新章。"
                                },
                                sealChar = "始"
                            )
                            WuxiaButton(
                                onClick = onNewLife,
                                text = stringResource(R.string.settings_new_life),
                                icon = Icons.Default.AutoAwesome,
                                variant = WuxiaButtonVariant.Primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("menu_new_life_button")
                            )
                        }
                    }
                }

                // Primary & Secondary Gates
                WuxiaSurfaceCard(
                    elevated = false,
                    borderColor = palette.accentGold.copy(alpha = 0.40f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeCharacter != null || saveCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MenuTileButton(
                                    title = stringResource(R.string.settings_new_life),
                                    subtitle = when (lang) {
                                        AppLanguage.ARABIC -> "بطل وخلفية جديدة"
                                        AppLanguage.ENGLISH -> "Fresh Origin & Fate"
                                        AppLanguage.CHINESE -> "重塑出身"
                                    },
                                    icon = Icons.Default.AddCircleOutline,
                                    accent = CinnabarPrimary,
                                    onClick = {
                                        feedback.tapTick()
                                        onNewLife()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("menu_new_life_button")
                                )
                                MenuTileButton(
                                    title = stringResource(R.string.load_saved_lives),
                                    subtitle = when (lang) {
                                        AppLanguage.ARABIC -> "${formatNumber(saveCount, arabicNumerals)} سجلات محفوظة"
                                        AppLanguage.ENGLISH -> "${formatNumber(saveCount, arabicNumerals)} Saved"
                                        AppLanguage.CHINESE -> "${formatNumber(saveCount, arabicNumerals)} 份存档"
                                    },
                                    icon = Icons.Default.FolderOpen,
                                    accent = palette.accentGold,
                                    onClick = {
                                        feedback.tapTick()
                                        onOpenSaveSlots()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("menu_save_slots_button")
                                )
                            }
                        } else {
                            WuxiaButton(
                                onClick = onOpenSaveSlots,
                                text = "${stringResource(R.string.load_saved_lives)} (${formatNumber(saveCount, arabicNumerals)})",
                                icon = Icons.Default.FolderOpen,
                                variant = WuxiaButtonVariant.Secondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("menu_save_slots_button")
                            )
                        }

                        if (!lastEpitaph.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.base.copy(alpha = 0.6f),
                                border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "أثر الحياة السابقة"
                                            AppLanguage.ENGLISH -> "Echo of Past Life"
                                            AppLanguage.CHINESE -> "前世余响"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textTertiary
                                    )
                                    Text(
                                        text = "\"$lastEpitaph\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.accentGold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        CloudDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WuxiaButton(
                                onClick = onOpenLegacyHall,
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "قاعة الإرث"
                                    AppLanguage.ENGLISH -> "Legacy Hall"
                                    AppLanguage.CHINESE -> "先祖祠堂"
                                },
                                icon = Icons.Default.AccountTree,
                                variant = WuxiaButtonVariant.Ghost,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("menu_legacy_hall_button")
                            )
                            WuxiaButton(
                                onClick = onOpenSettings,
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الإعدادات"
                                    AppLanguage.ENGLISH -> "Settings"
                                    AppLanguage.CHINESE -> "系统设置"
                                },
                                icon = Icons.Default.Settings,
                                variant = WuxiaButtonVariant.Ghost,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("menu_settings_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.elevated,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier.heightIn(min = 74.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LegacyHallScreen(
    savedCharacters: Collection<Character>,
    lastEpitaph: String?,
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

    val legacyTitle = when (lang) {
        AppLanguage.ARABIC -> "قاعة الإرث والأسلاف"
        AppLanguage.ENGLISH -> "Hall of Ancestral Legacy"
        AppLanguage.CHINESE -> "宗祠英灵殿"
    }

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري فتح سجلات الأسلاف..."
                AppLanguage.ENGLISH -> "Lighting incense in the Ancestral Hall..."
                AppLanguage.CHINESE -> "正在开启宗祠英灵名录..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = legacyTitle,
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    val allAncestors = savedCharacters
        .flatMap { it.bloodlineHistory }
        .distinctBy { "${it.generation}_${it.name}_${it.deathYear}" }
    val deceasedHeroes = savedCharacters
        .filter { !it.isAlive }
        .sortedByDescending { it.birthYear + it.currentAge }
    val livingHeroes = savedCharacters.filter { it.isAlive }

    val backDesc = when (lang) {
        AppLanguage.ARABIC -> "رجوع"
        AppLanguage.ENGLISH -> "Back"
        AppLanguage.CHINESE -> "返回"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val horizontalPad = if (maxWidth < 600.dp) 12.dp else 16.dp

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
                    modifier = Modifier.size(48.dp).testTag("legacy_hall_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc, tint = palette.accentGold)
                }
                Text(
                    text = legacyTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.accentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!lastEpitaph.isNullOrBlank()) {
                    item(key = "legacy_last_epitaph") {
                        WuxiaSurfaceCard(borderColor = palette.accentGold.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "النقش الأخير"
                                        AppLanguage.ENGLISH -> "Most Recent Epitaph"
                                        AppLanguage.CHINESE -> "最近铭文"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentGold
                                )
                                Text("\"$lastEpitaph\"", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            }
                        }
                    }
                }

                if (deceasedHeroes.isEmpty() && allAncestors.isEmpty() && livingHeroes.isEmpty()) {
                    item(key = "legacy_empty") {
                        EmptyState(
                            title = when (lang) {
                                AppLanguage.ARABIC -> "قاعة الإرث خالية"
                                AppLanguage.ENGLISH -> "The Hall Awaits Legends"
                                AppLanguage.CHINESE -> "祠堂尚待英豪留名"
                            },
                            message = when (lang) {
                                AppLanguage.ARABIC -> "ابدأ حياة جديدة لتسجيل أول بطل في تاريخ الجيانغهو."
                                AppLanguage.ENGLISH -> "Begin a life to carve your bloodline into Jianghu history."
                                AppLanguage.CHINESE -> "开启一世武侠人生，方可在祠堂留下传世碑记。"
                            },
                            sealChar = "祠"
                        )
                    }
                } else {
                    items(deceasedHeroes, key = { "deceased_${it.id}" }) { hero ->
                        val epitaph = hero.achievements.maxByOrNull { it.unlockedAge }?.title(lang)
                            ?: (hero.causeOfDeath ?: hero.cultivation.displayName(lang))
                        TombstoneRecordCard(
                            name = hero.name,
                            years = "${formatNumber(hero.birthYear, arabicNumerals)}–${formatNumber(hero.birthYear + hero.currentAge, arabicNumerals)}",
                            realmLabel = hero.cultivation.displayName(lang),
                            epitaph = epitaph,
                            avatarCharacter = hero
                        )
                    }
                    items(
                        items = allAncestors,
                        key = { rec -> "ancestor_${rec.generation}_${rec.name}_${rec.deathYear}" }
                    ) { rec ->
                        TombstoneRecordCard(
                            name = rec.name,
                            years = "${formatNumber(rec.birthYear, arabicNumerals)}–${formatNumber(rec.deathYear, arabicNumerals)}",
                            realmLabel = rec.realmLabel,
                            epitaph = when (lang) {
                                AppLanguage.ARABIC -> "الجيل ${formatNumber(rec.generation, arabicNumerals)} · ${rec.ribbon}"
                                AppLanguage.ENGLISH -> "Gen ${formatNumber(rec.generation, arabicNumerals)} · ${rec.ribbon}"
                                AppLanguage.CHINESE -> "第${formatNumber(rec.generation, arabicNumerals)}代 · ${rec.ribbon}"
                            },
                            avatarCharacter = null
                        )
                    }
                    if (livingHeroes.isNotEmpty()) {
                        item(key = "legacy_living_header") {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الأبطال الأحياء حالياً"
                                    AppLanguage.ENGLISH -> "Living Legends"
                                    AppLanguage.CHINESE -> "现世传奇"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.positiveText,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        items(livingHeroes, key = { "living_${it.id}" }) { hero ->
                            WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WuxiaAvatar(character = hero, size = 48.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(hero.name, style = MaterialTheme.typography.titleMedium, color = palette.accentGold)
                                        val ageText = when (lang) {
                                            AppLanguage.ARABIC -> "${formatNumber(hero.currentAge, arabicNumerals)} سنة"
                                            AppLanguage.ENGLISH -> "Age ${formatNumber(hero.currentAge, arabicNumerals)}"
                                            AppLanguage.CHINESE -> "${formatNumber(hero.currentAge, arabicNumerals)} 岁"
                                        }
                                        Text(
                                            text = "$ageText · ${hero.cultivation.displayName(lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    SealStamp(text = "存", size = 28.dp, rotationDeg = -4f)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
