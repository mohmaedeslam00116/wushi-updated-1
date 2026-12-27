package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

/**
 * Phase 2: compact wanted/prison chip for the life screen header.
 *
 * Read-only over [Character]. Hidden entirely when no authority has
 * any heat on the player and they are not imprisoned, so the
 * integrator can place it unconditionally. Prison state wins over
 * heat; otherwise the hottest record's heat (and total bounty when
 * there is one) is shown, coloured by heat band.
 */
@Composable
fun WantedChip(character: Character) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current

    val maxHeat = remember(character.expansion.ai.wanted) {
        character.expansion.ai.wanted.maxOfOrNull { it.heat } ?: 0
    }
    val inPrison = character.prisonYearsLeft > 0
    if (!inPrison && maxHeat <= 0) return

    val accent = when {
        inPrison -> palette.cinnabar
        maxHeat >= 75 -> palette.cinnabar
        maxHeat >= 50 -> palette.warningText
        maxHeat >= 25 -> palette.accentGold
        else -> palette.textSecondary
    }
    val label = if (inPrison) {
        wantedChipTri(lang, "Imprisoned", "مسجون", "身陷囹圄") + " · " +
            formatNumber(character.prisonYearsLeft, arabicNumerals) + " " +
            wantedChipTri(lang, "year(s) left", "سنة متبقية", "年剩余")
    } else {
        buildString {
            append(wantedChipTri(lang, "Wanted", "مطلوب", "通缉"))
            append(" · ")
            append(wantedChipTri(lang, "heat", "حرارة", "热度"))
            append(" ")
            append(formatNumber(maxHeat, arabicNumerals))
            if (character.bounty > 0L) {
                append(" · ")
                append(formatNumber(character.bounty, arabicNumerals))
                append(" ")
                append(wantedChipTri(lang, "silver", "فضة", "两银"))
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        contentColor = accent,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.testTag("wanted_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (inPrison) Icons.Default.Lock else Icons.Default.Gavel,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun wantedChipTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}
