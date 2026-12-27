package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BodyGateCatalog
import com.example.data.model.BodyTemperingMethod
import com.example.data.model.BodyTemperingRealm
import com.example.data.model.Character
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.CultivationMethodSpec
import com.example.data.model.TalentRarity
import com.example.domain.engine.CultivationEngine
import com.example.domain.engine.DantianAndSoulEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@Composable
fun CultivationMethodsSection(
    character: Character,
    onPracticeMethod: (CultivationMethodSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val hasActiveManual = character.expansion.activeCultivationManualId != null
    val activeManual = remember(character.expansion.activeCultivationManualId) {
        character.expansion.activeCultivationManualId?.let { CultivationManualCatalog.byId(it) }
    }

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.50f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cultivation_methods_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SelfImprovement,
                    contentDescription = null,
                    tint = palette.accentGold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "طرق الزراعة والتأمل"
                            AppLanguage.ENGLISH -> "Cultivation Methods & Meditation"
                            AppLanguage.CHINESE -> "修炼吐纳法门"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = activeManual?.let { m ->
                            if (lang == AppLanguage.ARABIC) {
                                "الدليل المفعّل: ${m.nameAr} (+${(m.qiSpeedBonus * 100).toInt()}% سرعة)"
                            } else {
                                "Active Manual: ${m.nameEn} (+${(m.qiSpeedBonus * 100).toInt()}% speed)"
                            }
                        } ?: if (lang == AppLanguage.ARABIC) {
                            "لا يوجد دليل زراعة مفعّل حالياً (يمكنك تفعيله من تبويب دلائل الزراعة)."
                        } else {
                            "No active Cultivation Manual equipped (equip one in Cultivation Manuals)."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasActiveManual) palette.positiveText else palette.textSecondary
                    )
                }
            }

            CloudDivider()

            CultivationMethodSpec.entries.forEach { method ->
                val needsManual = method.requiresManual && !hasActiveManual
                val enoughSilver = character.stats.wealth >= method.silverCost
                val hasRootAndOpenMeridians = character.expansion.rootProfile.hasRoot() &&
                    character.expansion.meridianProfile.stage != com.example.data.model.MeridianStage.CLOSED
                val enoughEnergy = character.expansion.fatigue + method.fatigueGain <= 105
                val canPractice = !needsManual && enoughSilver && enoughEnergy && hasRootAndOpenMeridians

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.elevated,
                    border = BorderStroke(
                        0.8.dp,
                        if (canPractice) palette.accentGold.copy(alpha = 0.45f) else palette.hairline
                    ),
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
                            Text(
                                text = method.label(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (method.silverCost == 0L) {
                                    if (lang == AppLanguage.ARABIC) "مجاني" else "Free"
                                } else {
                                    if (lang == AppLanguage.ARABIC) {
                                        "${formatNumber(method.silverCost, arabicNumerals)} فضة"
                                    } else {
                                        "${formatNumber(method.silverCost, arabicNumerals)} Ag"
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (enoughSilver) palette.accentGold else palette.dangerText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (lang == AppLanguage.ARABIC) method.descAr else method.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "تشي +${formatNumber(method.qiGainBase, arabicNumerals)} · تقدم +${formatNumber(method.progressGainBase, arabicNumerals)}% · نقاء +${formatNumber(method.purityGain, arabicNumerals)} · إجهاد +${formatNumber(method.fatigueGain, arabicNumerals)}"
                            } else {
                                "Qi +${method.qiGainBase} · Progress +${method.progressGainBase}% · Purity +${method.purityGain} · Fatigue +${method.fatigueGain}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.positiveText
                        )

                        val btnLabel = when {
                            !hasRootAndOpenMeridians -> if (lang == AppLanguage.ARABIC) "يتطلب جذراً ومسارات مفتوحة" else "Needs Root & Open Meridians"
                            needsManual -> if (lang == AppLanguage.ARABIC) "فعّل دليل زراعة أولاً" else "Equip a Manual First"
                            !enoughSilver -> if (lang == AppLanguage.ARABIC) "نقص الفضة" else "Insufficient Silver"
                            !enoughEnergy -> if (lang == AppLanguage.ARABIC) "الجسد مرهق جداً" else "Too Fatigued"
                            else -> if (lang == AppLanguage.ARABIC) "بدء الزراعة بهذه الطريقة" else "Cultivate Now"
                        }

                        WuxiaButton(
                            onClick = {
                                feedback.tapTick()
                                onPracticeMethod(method)
                            },
                            text = btnLabel,
                            variant = if (canPractice) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                            enabled = canPractice,
                            showDisabledSeal = !canPractice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("practice_method_${method.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CultivationManualsSection(
    character: Character,
    allManuals: List<CultivationManualInfo>,
    cultivationEngine: CultivationEngine,
    onLearnManual: (CultivationManualInfo) -> Unit,
    onEquipManual: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()

    var selectedRarity by remember { mutableStateOf<TalentRarity?>(null) }
    var secretOnly by remember { mutableStateOf(false) }
    var ownedOnly by remember { mutableStateOf(false) }

    val learnedIds = character.expansion.learnedManuals.toSet()
    val activeId = character.expansion.activeCultivationManualId
    val activeManual = remember(activeId, allManuals) {
        activeId?.let { id -> allManuals.find { it.id == id } ?: CultivationManualCatalog.byId(id) }
    }

    val filteredManuals = remember(allManuals, selectedRarity, secretOnly, ownedOnly, learnedIds) {
        allManuals.filter { manual ->
            val rarityOk = selectedRarity == null || manual.rarity == selectedRarity
            val secretOk = !secretOnly || manual.isSecret
            val ownedOk = !ownedOnly || manual.id in learnedIds
            rarityOk && secretOk && ownedOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cultivation_manuals_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Equipped Manual Summary Banner
        WuxiaSurfaceCard(
            elevated = true,
            borderColor = palette.accentGold.copy(alpha = 0.6f),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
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
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.accentGold)
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "دلائل الزراعة (${formatNumber(allManuals.size, arabicNumerals)})"
                                AppLanguage.ENGLISH -> "Cultivation Manuals (${allManuals.size})"
                                AppLanguage.CHINESE -> "修炼功法总录 (${allManuals.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    Text(
                        text = "${formatNumber(learnedIds.size, arabicNumerals)}/${formatNumber(allManuals.size, arabicNumerals)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.positiveText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = activeManual?.let { m ->
                        val btPct = (m.breakthroughBonus * 100).toInt()
                        val spdPct = (m.qiSpeedBonus * 100).toInt()
                        if (lang == AppLanguage.ARABIC) {
                            "المفعّل حالياً: ${m.nameAr} · سرعة التشي +$spdPct% · اختراق +$btPct% · قوة +${m.powerContribution}"
                        } else {
                            "Equipped: ${m.nameEn} · Qi Speed +$spdPct% · Breakthrough +$btPct% · Power +${m.powerContribution}"
                        }
                    } ?: if (lang == AppLanguage.ARABIC) {
                        "لا يوجد دليل زراعة مفعّل. تعلّم دليلاً وفعّله لمضاعفة سرعة الزراعة ونسبة الاختراق."
                    } else {
                        "No Cultivation Manual equipped. Study and equip a manual to boost cultivation speed and breakthrough odds."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activeManual != null) palette.positiveText else palette.textSecondary
                )

                // Filters: Owned, Secret, and 7 Rarities
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = ownedOnly,
                        onClick = {
                            feedback.tapTick()
                            ownedOnly = !ownedOnly
                        },
                        label = {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "المتقنة فقط" else "Learned Only",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.positiveText,
                            selectedLabelColor = InkBase,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        ),
                        modifier = Modifier.testTag("manual_filter_owned")
                    )
                    FilterChip(
                        selected = secretOnly,
                        onClick = {
                            feedback.tapTick()
                            secretOnly = !secretOnly
                        },
                        label = {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "دلائل سرية" else "Secret Manuals",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF7B2CBF),
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        ),
                        modifier = Modifier.testTag("manual_filter_secret")
                    )
                    FilterChip(
                        selected = selectedRarity == null,
                        onClick = {
                            feedback.tapTick()
                            selectedRarity = null
                        },
                        label = {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "كل الندرات" else "All Rarities",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary
                        )
                    )
                    TalentRarity.entries.forEach { rarity ->
                        val rStyle = talentRarityStyle(rarity)
                        FilterChip(
                            selected = selectedRarity == rarity,
                            onClick = {
                                feedback.tapTick()
                                selectedRarity = if (selectedRarity == rarity) null else rarity
                            },
                            label = { Text(rarity.label(lang), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rStyle.borderColor,
                                selectedLabelColor = InkBase,
                                containerColor = palette.elevated,
                                labelColor = rStyle.borderColor
                            ),
                            modifier = Modifier.testTag("manual_rarity_filter_${rarity.name.lowercase()}")
                        )
                    }
                }
            }
        }

        val manualPageSize = 6
        val manualTotalPages = ((filteredManuals.size + manualPageSize - 1) / manualPageSize).coerceAtLeast(1)
        var manualPage by rememberSaveable(filteredManuals.size) { mutableIntStateOf(0) }
        val safeManualPage = manualPage.coerceIn(0, manualTotalPages - 1)
        val pagedManuals = filteredManuals.drop(safeManualPage * manualPageSize).take(manualPageSize)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { if (safeManualPage > 0) manualPage = safeManualPage - 1 },
                enabled = safeManualPage > 0
            ) {
                Text(if (lang == AppLanguage.ARABIC) "السابق" else "Prev")
            }
            Text(
                text = if (lang == AppLanguage.ARABIC) "صفحة ${safeManualPage + 1} / $manualTotalPages (٦ في الصفحة)" else "Page ${safeManualPage + 1} / $manualTotalPages",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentGold
            )
            TextButton(
                onClick = { if (safeManualPage < manualTotalPages - 1) manualPage = safeManualPage + 1 },
                enabled = safeManualPage < manualTotalPages - 1
            ) {
                Text(if (lang == AppLanguage.ARABIC) "التالي" else "Next")
            }
        }

        pagedManuals.forEach { manual ->
            val isLearned = manual.id in learnedIds
            val isEquipped = activeId == manual.id
            val blocker = cultivationEngine.manualLearnBlocker(character, manual)
            val rStyle = talentRarityStyle(manual.rarity)
            val isApex = manual.rarity == TalentRarity.APEX

            Surface(
                shape = RoundedCornerShape(if (isApex) 14.dp else 12.dp),
                color = if (isEquipped) palette.elevated else rStyle.cardTint,
                border = BorderStroke(
                    if (isEquipped) 1.5.dp else rStyle.borderWidthDp.dp,
                    if (isEquipped) palette.positiveText else rStyle.borderColor.copy(alpha = 0.72f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_card_${manual.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(rStyle.secondaryGlow.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            SealStamp(text = rStyle.sealGlyph, size = 26.dp, rotationDeg = -4f)
                            Column {
                                Text(
                                    text = manual.name(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isApex) Color(0xFFFFD166) else palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${manual.rarity.label(lang)} · ${manual.primaryElement}" +
                                        if (manual.isSecret) {
                                            if (lang == AppLanguage.ARABIC) " · سري" else " · Secret"
                                        } else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rStyle.borderColor
                                )
                            }
                        }
                        if (isEquipped) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.positiveText.copy(alpha = 0.2f),
                                border = BorderStroke(0.6.dp, palette.positiveText)
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "مفعّل" else "Equipped",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.positiveText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = manual.desc(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    val qiPct = (manual.qiSpeedBonus * 100).toInt()
                    val btPct = (manual.breakthroughBonus * 100).toInt()
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "سرعة الزراعة +$qiPct% · اختراق +$btPct% · نقاء +${manual.purityBonus} · قوة +${manual.powerContribution}"
                        } else {
                            "Speed +$qiPct% · Breakthrough +$btPct% · Purity +${manual.purityBonus} · Power +${manual.powerContribution}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.positiveText,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (!isLearned) {
                        val reqText = when (blocker) {
                            "NO_ROOT" -> if (lang == AppLanguage.ARABIC) {
                                "يتطلب جذراً روحياً"
                            } else {
                                "Requires Spiritual Root"
                            }
                            "MERIDIAN_CLOSED" -> if (lang == AppLanguage.ARABIC) {
                                "افتح خطوط الطول أولاً"
                            } else {
                                "Open Meridians First"
                            }
                            "REALM_LOW" -> if (lang == AppLanguage.ARABIC) {
                                "يتطلب رتبة زراعة ${manual.minRealmOrder}+"
                            } else {
                                "Requires Realm ${manual.minRealmOrder}+"
                            }
                            "COMPREHENSION_LOW" -> if (lang == AppLanguage.ARABIC) {
                                "يتطلب الفهم الروحي ${manual.minComprehension}+"
                            } else {
                                "Requires Comprehension ${manual.minComprehension}+"
                            }
                            "SILVER" -> if (lang == AppLanguage.ARABIC) {
                                "يحتاج ${formatNumber(manual.silverCost, arabicNumerals)} فضة"
                            } else {
                                "Needs ${manual.silverCost} Silver"
                            }
                            else -> if (lang == AppLanguage.ARABIC) {
                                "تعلّم الدليل (${formatNumber(manual.silverCost, arabicNumerals)} فضة)"
                            } else {
                                "Learn Manual (${manual.silverCost} Ag)"
                            }
                        }
                        WuxiaButton(
                            onClick = {
                                feedback.tapTick()
                                onLearnManual(manual)
                            },
                            text = reqText,
                            variant = if (blocker == null) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                            enabled = blocker == null,
                            showDisabledSeal = blocker != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("learn_manual_${manual.id}")
                        )
                    } else {
                        WuxiaButton(
                            onClick = {
                                feedback.tapTick()
                                onEquipManual(if (isEquipped) null else manual.id)
                            },
                            text = if (isEquipped) {
                                if (lang == AppLanguage.ARABIC) "إلغاء التفعيل" else "Unequip"
                            } else {
                                if (lang == AppLanguage.ARABIC) "تفعيل كدليل زراعة" else "Equip Manual"
                            },
                            variant = if (isEquipped) WuxiaButtonVariant.Secondary else WuxiaButtonVariant.Primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("equip_manual_${manual.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyTemperingAndGatesSection(
    character: Character,
    onTemperBody: (BodyTemperingMethod) -> Unit,
    onOpenBodyGate: (Int, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val dantianEngine = remember { DantianAndSoulEngine() }

    val bt = character.expansion.bodyTempering
    val currentBodyRealm = BodyTemperingRealm.fromOrder(bt.realmOrder)
    val eligibleAllies = remember(character.relationships, character.cultivation.realm) {
        dantianEngine.eligibleGateAssistNpcs(character)
    }
    var selectedAllyId by remember(eligibleAllies) {
        mutableStateOf(eligibleAllies.firstOrNull()?.npcId)
    }
    val selectedAlly = remember(eligibleAllies, selectedAllyId) {
        eligibleAllies.find { it.npcId == selectedAllyId }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("body_tempering_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1) 12 Body Tempering Realms Overview
        WuxiaSurfaceCard(
            elevated = true,
            borderColor = Color(0xFFE07A5F).copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = Color(0xFFE07A5F))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "صقل الجسد (١٢ عالماً): ${currentBodyRealm.label(lang)}"
                            } else {
                                "Body Tempering (12 Realms): ${currentBodyRealm.label(lang)}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "العالم ${formatNumber(bt.realmOrder, arabicNumerals)}/${formatNumber(12, arabicNumerals)} · التقدم ${formatNumber(bt.progress, arabicNumerals)}% · القوة البدنية +${formatNumber(currentBodyRealm.powerPerRealm, arabicNumerals)}"
                            } else {
                                "Realm ${bt.realmOrder}/12 · Progress ${bt.progress}% · Body Power +${currentBodyRealm.powerPerRealm}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.positiveText
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { ((bt.realmOrder * 100 + bt.progress) / 1200f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFE07A5F),
                    trackColor = palette.elevated
                )

                // Warning: all body tempering methods and gate opening consume HP!
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.dangerText.copy(alpha = 0.14f),
                    border = BorderStroke(0.6.dp, palette.dangerText.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "تحذير: جميع طرق صقل الجسد وفتح بوابات الجسد تستهلك نقاط الصحة والفضة. وصول الصحة إلى ٠ يُنهي الحياة الحالية!"
                            } else {
                                "Warning: All Body Tempering methods and Body Gate attempts consume Health and Silver. Reaching 0 HP ends your life!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dangerText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                CloudDivider()

                // 4 Body Tempering Methods
                BodyTemperingMethod.entries.forEach { method ->
                    val silverCost = dantianEngine.bodyTemperSilverCost(character, method)
                    val hpCost = dantianEngine.bodyTemperHealthCost(character, method)
                    val maxed = bt.realmOrder >= 12
                    val canAfford = !maxed && character.stats.wealth >= silverCost

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.7.dp, if (canAfford) Color(0xFFE07A5F).copy(alpha = 0.5f) else palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = method.label(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) {
                                        "${formatNumber(silverCost, arabicNumerals)} فضة · -${formatNumber(hpCost, arabicNumerals)} صحة"
                                    } else {
                                        "$silverCost Ag · -$hpCost HP"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canAfford) palette.dangerText else palette.textTertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (lang == AppLanguage.ARABIC) method.descAr else method.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            WuxiaButton(
                                onClick = {
                                    feedback.tapTick()
                                    onTemperBody(method)
                                },
                                text = when {
                                    maxed -> if (lang == AppLanguage.ARABIC) "بلغت الذروة ١٢/١٢" else "Max Realm 12/12"
                                    !canAfford -> if (lang == AppLanguage.ARABIC) "نقص الفضة ($silverCost)" else "Need $silverCost Silver"
                                    else -> if (lang == AppLanguage.ARABIC) {
                                        "تنفيذ الصقل (+${formatNumber(method.progressGain, arabicNumerals)}% · -${formatNumber(hpCost, arabicNumerals)} صحة)"
                                    } else {
                                        "Temper Body (+${method.progressGain}% · -$hpCost HP)"
                                    }
                                },
                                variant = if (canAfford) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                                enabled = canAfford,
                                showDisabledSeal = !canAfford,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("temper_body_${method.id}")
                            )
                        }
                    }
                }
            }
        }

        // 2) Ally Qi Push Selector (Relationships >= 80 & higher realm)
        WuxiaSurfaceCard(
            elevated = false,
            borderColor = palette.accentGold.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.People, contentDescription = null, tint = palette.accentGold)
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "بوابات الجسد الـ١٢ ومعونة المعارف (علاقة ٨٠+ ومقام أعلى)"
                        } else {
                            "12 Body Gates & Ally Qi Assistance (80+ Relation & Stronger)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "فتح كل بوابة يمنح قفزة هائلة في إجمالي القوة، لكن فرصته الأولية منخفضة. كل محاولة فاشلة ترفع الفرصة +٢٪ (بحد أقصى ٥ محاولات = +١٠٪)، ويمكن للمعارف الأقوى منك بعلاقة ٨٠+ دفع التشي داخل جسدك لرفع الفرصة."
                    } else {
                        "Opening each gate grants massive Total Power, though initial odds are low. Each failure adds +2% (capped at 5 = +10%), and stronger allies (80+ relation) can push Qi into your body to raise odds."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                if (eligibleAllies.isEmpty()) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "لا يوجد معارف حالياً بمستوى علاقة ٨٠+ ومقام أعلى منك."
                        } else {
                            "No acquaintances currently meet 80+ relation and higher realm requirements."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.warningText
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedAllyId == null,
                            onClick = { selectedAllyId = null },
                            label = {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "دون مساعدة" else "Solo",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        eligibleAllies.forEach { ally ->
                            FilterChip(
                                selected = selectedAllyId == ally.npcId,
                                onClick = {
                                    selectedAllyId = if (selectedAllyId == ally.npcId) null else ally.npcId
                                },
                                label = {
                                    Text(
                                        text = "${ally.name} (${formatNumber(ally.meter, arabicNumerals)} ❤️ · T${ally.cultivationRealm.order})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.positiveText,
                                    selectedLabelColor = InkBase,
                                    containerColor = palette.elevated,
                                    labelColor = palette.textPrimary
                                ),
                                modifier = Modifier.testTag("gate_assist_npc_${ally.npcId}")
                            )
                        }
                    }
                }
            }
        }

        // 3) 12 Body Gates List
        val nextLockedGate = BodyGateCatalog.gates.firstOrNull { it.index !in bt.openedGates }
        if (nextLockedGate == null) {
            Text(
                text = if (lang == AppLanguage.ARABIC) "تم فتح جميع البوابات الاثنتي عشرة بنجاح!" else "All 12 Body Gates Unlocked!",
                style = MaterialTheme.typography.titleSmall,
                color = palette.positiveText
            )
        }
        listOfNotNull(nextLockedGate).forEach { gate ->
            val isOpened = gate.index in bt.openedGates
            val failStreak = (bt.gateFailStreaks[gate.index] ?: 0).coerceIn(0, 5)
            val realmReady = bt.realmOrder >= gate.minBodyRealm
            val silverReady = character.stats.wealth >= gate.silverCost
            val canAttempt = !isOpened && realmReady && silverReady
            val chancePct = (dantianEngine.calculateGateOpenChance(character, gate.index, selectedAlly) * 100).toInt()

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isOpened) palette.elevated else palette.surface,
                border = BorderStroke(
                    if (isOpened) 1.2.dp else 0.7.dp,
                    if (isOpened) palette.positiveText.copy(alpha = 0.7f) else palette.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("body_gate_card_${gate.index}")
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isOpened) Icons.Default.CheckCircle else if (realmReady) Icons.Default.Bolt else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isOpened) palette.positiveText else if (realmReady) palette.accentGold else palette.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${formatNumber(gate.index, arabicNumerals)}. ${gate.name(lang)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isOpened) palette.positiveText else palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "+${formatNumber(gate.powerBonus, arabicNumerals)} قوة"
                            } else {
                                "+${gate.powerBonus} Power"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (lang == AppLanguage.ARABIC) gate.descAr else gate.descEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    if (!isOpened) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الفرصة: ${formatNumber(chancePct, arabicNumerals)}% (فشل متراكم ${formatNumber(failStreak, arabicNumerals)}/٥ = +${formatNumber(failStreak * 2, arabicNumerals)}%) · التكلفة: ${formatNumber(gate.silverCost, arabicNumerals)} فضة، -${formatNumber(gate.healthCost, arabicNumerals)} صحة"
                            } else {
                                "Success: $chancePct% (Fail bonus $failStreak/5 = +${failStreak * 2}%) · Cost: ${gate.silverCost} Ag, -${gate.healthCost} HP"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (realmReady) palette.warningText else palette.textTertiary
                        )

                        val btnText = when {
                            !realmReady -> if (lang == AppLanguage.ARABIC) {
                                "يتطلب عالم صقل الجسد ${formatNumber(gate.minBodyRealm, arabicNumerals)}"
                            } else {
                                "Requires Body Realm ${gate.minBodyRealm}"
                            }
                            !silverReady -> if (lang == AppLanguage.ARABIC) {
                                "نقص الفضة (${gate.silverCost})"
                            } else {
                                "Need ${gate.silverCost} Silver"
                            }
                            else -> if (lang == AppLanguage.ARABIC) {
                                "محاولة فتح البوابة (${formatNumber(chancePct, arabicNumerals)}%)"
                            } else {
                                "Attempt Gate Opening ($chancePct%)"
                            }
                        }

                        WuxiaButton(
                            onClick = {
                                feedback.sealPress()
                                onOpenBodyGate(gate.index, selectedAlly?.npcId)
                            },
                            text = btnText,
                            variant = if (canAttempt) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                            enabled = canAttempt,
                            showDisabledSeal = !canAttempt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_body_gate_${gate.index}")
                        )
                    }
                }
            }
        }
    }
}
