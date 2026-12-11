package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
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
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BirthDestinyBundle
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.BirthOmenSpec
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.Gender
import com.example.data.model.InnateTalentSpec
import com.example.data.model.Location
import com.example.data.model.MeridianStage
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.ReincarnationUpgradeId
import com.example.data.model.SpiritualRootType
import com.example.data.model.TalentRarity
import com.example.data.model.Trait
import com.example.domain.engine.BirthDestinyEngine
import com.example.domain.engine.SeededRNG
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.BirthOmenVectorIcon
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FateStarVectorEmblem
import com.example.ui.components.LoadingState
import com.example.ui.components.MeridianVectorEmblem
import com.example.ui.components.RootElementVectorEmblem
import com.example.ui.components.TalentDetailDialog
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.components.elementColor
import com.example.ui.components.rootThemePalette
import com.example.ui.components.talentRarityStyle
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BirthOmenSpec.themedAccent(): Color {
    val palette = WuxiaTheme.colors
    return when (id) {
        "omen_crane" -> palette.positiveText
        "omen_comet" -> palette.dangerText
        "omen_lotus" -> palette.accentGold
        "omen_thunder" -> palette.warningText
        "omen_jade_mist" -> palette.positiveText
        else -> palette.cinnabar
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable

internal fun Spacer8() {
    androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(8.dp))
}

internal fun buildTopBackgroundDeltaHint(
    bg: CharacterBackground,
    lang: AppLanguage,
    arabicNumerals: Boolean
): String {
    val parts = buildList {
        if (bg.physiqueMod != 0) {
            val s = if (bg.physiqueMod > 0) "+" else ""
            add((if (lang == AppLanguage.ARABIC) "صحة " else "HP ") + "$s${formatNumber(bg.physiqueMod, arabicNumerals)}")
        }
        if (bg.smartsMod != 0) {
            val s = if (bg.smartsMod > 0) "+" else ""
            add((if (lang == AppLanguage.ARABIC) "ذكاء " else "INT ") + "$s${formatNumber(bg.smartsMod, arabicNumerals)}")
        }
        if (bg.silverMod != 0L) {
            val s = if (bg.silverMod > 0) "+" else ""
            add((if (lang == AppLanguage.ARABIC) "فضة " else "Ag ") + "$s${formatNumber(bg.silverMod, arabicNumerals)}")
        }
    }
    return if (parts.isEmpty()) bg.summary(lang) else parts.take(2).joinToString(" · ")
}

internal fun CharacterBackground.summary(lang: AppLanguage): String =
    if (lang == AppLanguage.ARABIC) summaryAr else summaryEn

@Composable
internal fun BirthChartRow(label: String, value: String) {
    val palette = WuxiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textTertiary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 260.dp)
        )
    }
}

@Composable
internal fun StatEffectPill(label: String, delta: Int, arabicNumerals: Boolean) {
    val palette = WuxiaTheme.colors
    val tint = if (delta >= 0) palette.positiveText else palette.dangerText
    val sign = if (delta >= 0) "+" else ""
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.surface,
        border = BorderStroke(0.5.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = "$label $sign${formatNumber(delta, arabicNumerals)}",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
