package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.Realm
import com.example.data.model.TechniqueInfo
import com.example.ui.animation.InkSpreadReveal
import com.example.ui.audio.LocalViolenceIntensity
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.InkBase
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
    onClose: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val violenceIntensity = LocalViolenceIntensity.current
    val feedback = rememberWuxiaFeedback()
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
            modifier = Modifier.widthIn(max = 580.dp)
        ) {
            ScrollCard(
                accentColor = CinnabarPrimary,
                backgroundColor = palette.surface,
                showCorners = true
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SealStamp(text = "戰", size = 34.dp, rotationDeg = -6f)
                        Column(modifier = Modifier.weight(1f)) {
                            val combatHeading = if (violenceIntensity == 0) {
                                when (lang) {
                                    AppLanguage.ARABIC -> "مبارزة ودية"
                                    AppLanguage.ENGLISH -> "Friendly Martial Spar"
                                    AppLanguage.CHINESE -> "点到为止切磋"
                                }
                            } else stringResource(R.string.combat_title)
                            val roundText = "${formatNumber(session.tournamentRound, arabicNumerals)}/${formatNumber(session.tournamentTotalRounds, arabicNumerals)}"
                            Text(
                                text = if (session.isTournament) {
                                    "$combatHeading · $roundText"
                                } else combatHeading,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            val terrainLabel = when (lang) {
                                AppLanguage.ARABIC -> session.terrain.labelAr
                                AppLanguage.ENGLISH -> session.terrain.labelEn
                                AppLanguage.CHINESE -> session.terrain.labelZh
                            }
                            Text(
                                text = buildString {
                                    append(stringResource(R.string.combat_terrain, terrainLabel))
                                    if (session.activeModifiersSummary.isNotBlank()) {
                                        append(" · ")
                                        append(session.activeModifiersSummary)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    if (session.isTournament && session.tournamentBracketNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.elevated, RoundedCornerShape(8.dp))
                                .border(0.5.dp, palette.hairline, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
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

                    Spacer(modifier = Modifier.height(10.dp))

                    // Opponent Card
                    val enemyRealm = Realm.entries.find { it.order == session.enemyRealmOrder }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.elevated, RoundedCornerShape(10.dp))
                            .border(0.5.dp, CinnabarPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = session.enemyName(lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (enemyRealm != null) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> enemyRealm.labelAr
                                        AppLanguage.ENGLISH -> enemyRealm.labelEn
                                        AppLanguage.CHINESE -> enemyRealm.labelZh
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        StatBar(
                            label = stringResource(R.string.stat_health),
                            value = session.enemyHealth,
                            color = HealthCinnabar,
                            icon = Icons.Default.Favorite,
                            maxValue = session.enemyMaxHealth.coerceAtLeast(1)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Player Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.elevated, RoundedCornerShape(10.dp))
                            .border(0.5.dp, palette.hairline, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatBar(
                            label = character.name,
                            value = character.stats.health,
                            color = HealthCinnabar,
                            icon = Icons.Default.Favorite
                        )
                        StatBar(
                            label = stringResource(R.string.stat_qi),
                            value = character.cultivation.qiCurrent,
                            color = QiJadeCyan,
                            icon = Icons.Default.Bolt,
                            maxValue = character.cultivation.qiPool.coerceAtLeast(1)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!session.isFinished) {
                        Text(
                            text = stringResource(R.string.combat_stance_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CombatStance.entries.forEach { stance ->
                                val label = when (lang) {
                                    AppLanguage.ARABIC -> stance.labelAr
                                    AppLanguage.ENGLISH -> stance.labelEn
                                    AppLanguage.CHINESE -> stance.labelZh
                                }
                                FilterChip(
                                    selected = selectedStance == stance,
                                    onClick = {
                                        feedback.tapTick()
                                        selectedStance = stance
                                    },
                                    modifier = Modifier.testTag("combat_stance_${stance.name.lowercase()}"),
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinnabarPrimary,
                                        selectedLabelColor = RicePaper,
                                        containerColor = palette.elevated,
                                        labelColor = palette.textSecondary
                                    )
                                )
                            }
                        }

                        if (learnedTechs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.combat_technique_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accentGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                learnedTechs.forEach { tech ->
                                    val isCombo = session.lastTechniqueId != null && tech.combos.contains(session.lastTechniqueId)
                                    val comboTag = when (lang) {
                                        AppLanguage.ARABIC -> " ★ تتابع"
                                        AppLanguage.ENGLISH -> " ★ Combo"
                                        AppLanguage.CHINESE -> " ★ 连招"
                                    }
                                    val label = buildString {
                                        append(tech.name(lang))
                                        if (isCombo) append(comboTag)
                                    }
                                    FilterChip(
                                        selected = selectedTech?.id == tech.id,
                                        onClick = {
                                            feedback.tapTick()
                                            selectedTech = tech
                                        },
                                        modifier = Modifier.testTag("combat_tech_${tech.id}"),
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AntiqueGold,
                                            selectedLabelColor = InkBase,
                                            containerColor = palette.elevated,
                                            labelColor = palette.textSecondary
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
                            Spacer(modifier = Modifier.height(6.dp))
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
                                if (character.stats.wealth >= session.bribeCost && session.bribeCost < 5000) {
                                    WuxiaButton(
                                        onClick = onBribe,
                                        text = "${stringResource(R.string.combat_bribe)} (${formatNumber(session.bribeCost, arabicNumerals)})",
                                        variant = WuxiaButtonVariant.Ghost,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("combat_bribe_button")
                                    )
                                }
                            }
                        }
                    } else {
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
                        Spacer(modifier = Modifier.height(8.dp))
                        CloudDivider(color = CinnabarPrimary.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(session.logs) { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodyMedium,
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
