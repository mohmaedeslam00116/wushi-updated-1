package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.CombatStatusEffect
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueInfo
import com.example.domain.engine.GameEngine
import com.example.ui.animation.InkSpreadReveal
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.LocalViolenceIntensity
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CombatDialog(
    character: Character,
    session: CombatSession,
    allTechniques: List<TechniqueInfo>,
    onStrike: (CombatStance, TechniqueInfo?) -> Unit,
    onFlee: () -> Unit,
    onNegotiate: () -> Unit,
    onBribe: () -> Unit,
    onClose: () -> Unit,
    totalPower: Int = 0
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val violenceIntensity = LocalViolenceIntensity.current
    val feedback = rememberWuxiaFeedback()
    val effectivePlayerPower = remember(totalPower, character, allTechniques) {
        if (totalPower > 0) totalPower else GameEngine().calculateTotalPower(character, allTechniques)
    }
    val learnedTechs = remember(character.techniques, allTechniques) {
        character.techniques.mapNotNull { lt -> allTechniques.find { it.id == lt.techniqueId } }
    }
    var selectedStance by remember { mutableStateOf(CombatStance.BALANCED) }
    var selectedTech by remember(learnedTechs) { mutableStateOf(learnedTechs.firstOrNull()) }

    WuxiaDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        InkSpreadReveal(
            triggerKey = session.enemyNameEn,
            ringColor = CinnabarPrimary,
            modifier = Modifier.widthIn(max = 600.dp)
        ) {
            ScrollCard(
                accentColor = CinnabarPrimary,
                backgroundColor = palette.surface,
                showCorners = true
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Arena Header Banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.8.dp, CinnabarPrimary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            CinnabarPrimary.copy(alpha = 0.16f),
                                            palette.elevated,
                                            AntiqueGold.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SealStamp(text = "戰", size = 38.dp, rotationDeg = -6f)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val combatHeading = if (violenceIntensity == 0) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "مبارزة ودية"
                                        AppLanguage.ENGLISH -> "Friendly Martial Spar"
                                        AppLanguage.CHINESE -> "点到为止切磋"
                                    }
                                } else stringResource(R.string.combat_title)
                                val roundText = "${formatNumber(session.tournamentRound, arabicNumerals)}/${formatNumber(session.tournamentTotalRounds, arabicNumerals)}"
                                Text(
                                    text = if (session.isTournament) "$combatHeading · $roundText" else combatHeading,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.accentGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.semantics { heading() }
                                )
                                val terrainLabel = when (lang) {
                                    AppLanguage.ARABIC -> session.terrain.labelAr
                                    AppLanguage.ENGLISH -> session.terrain.labelEn
                                    AppLanguage.CHINESE -> session.terrain.labelZh
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Landscape,
                                        contentDescription = null,
                                        tint = palette.accentGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.combat_terrain, terrainLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (session.activeModifiersSummary.isNotBlank()) {
                                    Text(
                                        text = session.activeModifiersSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.warningText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (session.isTournament && session.tournamentBracketNames.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.elevated, RoundedCornerShape(10.dp))
                                .border(0.6.dp, palette.accentGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.combat_bracket_title, session.tournamentRound, session.tournamentTotalRounds),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                            if (session.tournamentMatchesLog.isNotEmpty()) {
                                Text(
                                    text = session.tournamentMatchesLog.takeLast(2).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    // Dual Arena Combatant Cards (Enemy vs Player)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Opponent Arena Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.elevated,
                            border = BorderStroke(1.dp, CinnabarPrimary.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CinnabarPrimary.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SportsMartialArts,
                                                contentDescription = null,
                                                tint = CinnabarPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = session.enemyName(lang),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${when (lang) {
                                                    AppLanguage.ARABIC -> session.terrain.labelAr
                                                    AppLanguage.ENGLISH -> session.terrain.labelEn
                                                    AppLanguage.CHINESE -> session.terrain.labelZh
                                                }} · ${if (lang == AppLanguage.ARABIC) "رتبة" else "Tier"} ${formatNumber(session.enemyRealmOrder, arabicNumerals)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.dangerText
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surface,
                                        border = BorderStroke(0.5.dp, palette.dangerText.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "قوة ${formatNumber(session.enemyPower, arabicNumerals)}"
                                            } else {
                                                "PWR ${formatNumber(session.enemyPower, arabicNumerals)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.dangerText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                StatBar(
                                    label = "${stringResource(R.string.stat_health)} (${formatNumber(session.enemyHealth, arabicNumerals)}/${formatNumber(session.enemyMaxHealth, arabicNumerals)})",
                                    value = session.enemyHealth,
                                    color = HealthCinnabar,
                                    icon = Icons.Default.Favorite,
                                    maxValue = session.enemyMaxHealth.coerceAtLeast(1)
                                )
                                if (session.enemyStatuses.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        session.enemyStatuses.forEach { (key, turns) ->
                                            val st = runCatching { CombatStatusEffect.valueOf(key) }.getOrNull()
                                            val label = st?.label(lang) ?: key
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.dangerText.copy(alpha = 0.16f),
                                                border = BorderStroke(0.5.dp, palette.dangerText.copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = "$label · ${formatNumber(turns, arabicNumerals)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.dangerText,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // VS Divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CloudDivider(color = palette.hairline, modifier = Modifier.weight(1f))
                            Surface(
                                shape = CircleShape,
                                color = CinnabarPrimary,
                                border = BorderStroke(0.8.dp, AntiqueGold)
                            ) {
                                Text(
                                    text = "VS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RicePaper,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            CloudDivider(color = palette.hairline, modifier = Modifier.weight(1f))
                        }

                        // Player Arena Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.elevated,
                            border = BorderStroke(1.dp, palette.accentGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = character.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = character.cultivation.displayName(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.positiveText
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surface,
                                        border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("combat_player_total_power")
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "قوتك ${formatNumber(effectivePlayerPower, arabicNumerals)}"
                                            } else {
                                                "PWR ${formatNumber(effectivePlayerPower, arabicNumerals)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                StatBar(
                                    label = "${stringResource(R.string.stat_health)} (${formatNumber(character.stats.health, arabicNumerals)}/100)",
                                    value = character.stats.health,
                                    color = HealthCinnabar,
                                    icon = Icons.Default.Favorite
                                )
                                StatBar(
                                    label = "${stringResource(R.string.stat_qi)} (${formatNumber(character.cultivation.qiCurrent, arabicNumerals)}/${formatNumber(character.cultivation.qiPool, arabicNumerals)})",
                                    value = character.cultivation.qiCurrent,
                                    color = QiJadeCyan,
                                    icon = Icons.Default.Bolt,
                                    maxValue = character.cultivation.qiPool.coerceAtLeast(1)
                                )
                                if (session.playerShieldTurns > 0 || session.playerDodgeBonusTurns > 0) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (session.playerShieldTurns > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.positiveText.copy(alpha = 0.16f),
                                                border = BorderStroke(0.5.dp, palette.positiveText.copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = "${CombatStatusEffect.SHIELD.label(lang)} · ${formatNumber(session.playerShieldTurns, arabicNumerals)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.positiveText,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (session.playerDodgeBonusTurns > 0) {
                                            val extraPct = (session.playerExtraDodge * 100).toInt()
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = QiJadeCyan.copy(alpha = 0.16f),
                                                border = BorderStroke(0.5.dp, QiJadeCyan.copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) {
                                                        "تفادٍ +$extraPct% (${formatNumber(session.playerDodgeBonusTurns, arabicNumerals)})"
                                                    } else {
                                                        "Dodge +$extraPct% (${session.playerDodgeBonusTurns})"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QiJadeCyan,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!session.isFinished) {
                        Text(
                            text = stringResource(R.string.combat_stance_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentGold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CombatStance.entries.forEach { stance ->
                                val selected = selectedStance == stance
                                val label = when (lang) {
                                    AppLanguage.ARABIC -> stance.labelAr
                                    AppLanguage.ENGLISH -> stance.labelEn
                                    AppLanguage.CHINESE -> stance.labelZh
                                }
                                val stanceHint = when (stance) {
                                    CombatStance.AGGRESSIVE -> if (lang == AppLanguage.ARABIC) "هجوم +٢٠٪" else "ATK +20%"
                                    CombatStance.DEFENSIVE -> if (lang == AppLanguage.ARABIC) "دفاع +٢٠٪" else "DEF +20%"
                                    CombatStance.BALANCED -> if (lang == AppLanguage.ARABIC) "اتزان" else "Balanced"
                                    CombatStance.EVASIVE -> if (lang == AppLanguage.ARABIC) "تفادٍ +١٥٪" else "Dodge +15%"
                                }
                                val stanceIcon = when (stance) {
                                    CombatStance.AGGRESSIVE -> Icons.Default.Bolt
                                    CombatStance.DEFENSIVE -> Icons.Default.Shield
                                    CombatStance.BALANCED -> Icons.Default.Balance
                                    CombatStance.EVASIVE -> Icons.Default.Air
                                }
                                val interactionSource = remember(stance) { MutableInteractionSource() }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) CinnabarPrimary else palette.elevated,
                                    border = BorderStroke(
                                        width = if (selected) 1.2.dp else 0.6.dp,
                                        color = if (selected) AntiqueGold else palette.hairline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .wuxiaPressFeedback(interactionSource)
                                        .clickable(interactionSource = interactionSource, indication = null) {
                                            feedback.tapTick()
                                            selectedStance = stance
                                        }
                                        .testTag("combat_stance_${stance.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = stanceIcon,
                                            contentDescription = null,
                                            tint = if (selected) RicePaper else palette.accentGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) RicePaper else palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stanceHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) RicePaper.copy(alpha = 0.85f) else palette.textTertiary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (learnedTechs.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.combat_technique_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accentGold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                learnedTechs.forEach { tech ->
                                    val isSelected = selectedTech?.id == tech.id
                                    val isCombo = session.lastTechniqueId != null && tech.combos.contains(session.lastTechniqueId)
                                    val hasQi = character.cultivation.qiCurrent >= tech.qiCost
                                    val rStyle = talentRarityStyle(tech.rarity)
                                    val interactionSource = remember(tech.id) { MutableInteractionSource() }
                                    val extraTag = buildString {
                                        if (tech.dodgeBonus > 0.0) {
                                            append(" · +${(tech.dodgeBonus * 100).toInt()}%")
                                        }
                                        tech.statusEffect?.let { st ->
                                            append(" · ${st.label(lang)}")
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            isSelected -> AntiqueGold
                                            hasQi -> rStyle.cardTint
                                            else -> palette.base.copy(alpha = 0.65f)
                                        },
                                        border = BorderStroke(
                                            width = if (isCombo || isSelected) 1.2.dp else rStyle.borderWidthDp.dp,
                                            color = when {
                                                isCombo -> AntiqueGold
                                                isSelected -> CinnabarPrimary
                                                else -> rStyle.borderColor.copy(alpha = 0.7f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .alpha(if (hasQi) 1f else 0.55f)
                                            .clickable(
                                                enabled = hasQi,
                                                interactionSource = interactionSource,
                                                indication = null
                                            ) {
                                                feedback.tapTick()
                                                selectedTech = tech
                                            }
                                            .testTag("combat_tech_${tech.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isCombo) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = if (isSelected) CinnabarPrimary else palette.accentGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = "${tech.name(lang)} (${formatNumber(tech.power, arabicNumerals)})$extraTag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) palette.base else palette.textPrimary,
                                                fontWeight = if (isSelected || isCombo) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WuxiaButton(
                                onClick = {
                                    feedback.sealPress()
                                    onStrike(selectedStance, selectedTech)
                                },
                                text = stringResource(R.string.combat_strike),
                                icon = Icons.Default.SportsMartialArts,
                                variant = WuxiaButtonVariant.Primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("combat_strike_button")
                            )

                            if (!session.isTournament) {
                                WuxiaButton(
                                    onClick = onFlee,
                                    text = stringResource(R.string.combat_flee),
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier.testTag("combat_flee_button")
                                )
                            }
                        }

                        if (!session.isTournament) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WuxiaButton(
                                    onClick = onNegotiate,
                                    text = stringResource(R.string.combat_negotiate),
                                    variant = WuxiaButtonVariant.Secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("combat_negotiate_button")
                                )
                                val canBribe = character.stats.wealth >= session.bribeCost && session.bribeCost < 5000
                                if (session.bribeCost < 5000) {
                                    WuxiaButton(
                                        onClick = onBribe,
                                        text = "${stringResource(R.string.combat_bribe)} (${formatNumber(session.bribeCost, arabicNumerals)})",
                                        variant = WuxiaButtonVariant.Ghost,
                                        enabled = canBribe,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("combat_bribe_button")
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (session.playerWon == true) {
                                palette.positiveText.copy(alpha = 0.14f)
                            } else {
                                palette.dangerText.copy(alpha = 0.14f)
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (session.playerWon == true) palette.positiveText else palette.dangerText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    session.playerWon == true && lang == AppLanguage.ARABIC -> "حُسم النزال لصالحك!"
                                    session.playerWon == true -> "Duel Victory!"
                                    lang == AppLanguage.ARABIC -> "انتهى النزال."
                                    else -> "Encounter Concluded."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (session.playerWon == true) palette.positiveText else palette.dangerText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        WuxiaButton(
                            onClick = onClose,
                            text = stringResource(R.string.event_continue),
                            variant = if (session.playerWon == true) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Danger,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("combat_close_button")
                        )
                    }

                    if (session.logs.isNotEmpty()) {
                        CloudDivider(color = CinnabarPrimary.copy(alpha = 0.5f))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.base.copy(alpha = 0.65f),
                            border = BorderStroke(0.5.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(session.logs) { line ->
                                    Text(
                                        text = "• $line",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun enemyTypeLabel(type: String, lang: AppLanguage): String = when (type.uppercase()) {
    "BANDIT" -> if (lang == AppLanguage.ARABIC) "قاطع طريق" else "Brigand"
    "BEAST" -> if (lang == AppLanguage.ARABIC) "وحش بري" else "Spirit Beast"
    "SECT_ENEMY" -> if (lang == AppLanguage.ARABIC) "خصم طائفي" else "Sect Rival"
    "ASSASSIN" -> if (lang == AppLanguage.ARABIC) "قاتل مأجور" else "Shadow Assassin"
    "GUARD" -> if (lang == AppLanguage.ARABIC) "حارس صارم" else "Warden"
    else -> type
}

