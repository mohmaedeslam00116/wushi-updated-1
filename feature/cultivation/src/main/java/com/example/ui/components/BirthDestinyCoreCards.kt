package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.InnateTalentId
import com.example.data.model.InnateTalentSpec
import com.example.data.model.MeridianStage
import com.example.data.model.PhysiqueRarity
import com.example.data.model.RootCategory
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.TalentRarity
import com.example.domain.engine.BirthDestinyEngine
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpiritualRootDetailCard(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val root: SpiritualRootProfile = remember(character.expansion.rootProfile, character.expansion.dantian.rootType) {
        BirthDestinyEngine().effectiveRootProfile(character)
    }
    val hasRoot = root.hasRoot()
    val rootTheme = remember(root) { rootThemePalette(root) }
    val borderColor = if (hasRoot) rootTheme.primary.copy(alpha = 0.72f) else palette.hairline
    val absorbPct = (root.quality.captureRateMod * 100).toInt()
    val controlPct = (root.quality.controlMod * 100).toInt()

    WuxiaSurfaceCard(
        elevated = hasRoot,
        borderColor = borderColor,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("spiritual_root_detail_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            rootTheme.glow,
                            palette.surface.copy(alpha = 0.0f)
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    RootElementVectorEmblem(
                        element = root.elements.firstOrNull(),
                        hasRoot = hasRoot,
                        tint = rootTheme.primary,
                        size = 34.dp
                    )
                    Column {
                        Text(
                            text = root.displayName(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (hasRoot) rootTheme.primary else palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${root.category.label(lang)} · ${root.quality.label(lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
                if (hasRoot) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = rootTheme.badgeBg,
                        border = BorderStroke(0.6.dp, rootTheme.primary.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "نقاء ${formatNumber(root.purity, arabicNumerals)}%"
                            } else {
                                "Purity ${formatNumber(root.purity, arabicNumerals)}%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = rootTheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (hasRoot) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    root.elements.forEach { el ->
                        val elColor = elementColor(el)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = elColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.6.dp, elColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = el.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = elColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = rootTheme.badgeBg,
                        border = BorderStroke(0.6.dp, rootTheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الامتصاص ${formatNumber(absorbPct, arabicNumerals)}% · التحكم ${formatNumber(controlPct, arabicNumerals)}%"
                            } else {
                                "Absorption ${formatNumber(absorbPct, arabicNumerals)}% · Control ${formatNumber(controlPct, arabicNumerals)}%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = rootTheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = if (lang == AppLanguage.ARABIC) root.descAr else root.descEn,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "الأثر المباشر: ${root.effectsSummaryAr}"
                } else {
                    "Direct Effects: ${root.effectsSummaryEn}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (hasRoot) rootTheme.primary else semantic.positive,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "القيود/نقاط الضعف: ${root.weaknessesAr}"
                } else {
                    "Limits: ${root.weaknessesEn}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.warning
            )

            val srcText = if (lang == AppLanguage.ARABIC) root.acquiredSourceAr else root.acquiredSourceEn
            if (!srcText.isNullOrBlank()) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "مصدر الاستيقاظ: $srcText"
                    } else {
                        "Awakening Source: $srcText"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = rootTheme.primary
                )
            }
        }
    }
}

@Composable
fun MeridianStageCard(
    character: Character,
    onAdvanceMeridian: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val profile = character.expansion.meridianProfile
    val currentStage = profile.stage

    WuxiaSurfaceCard(
        elevated = true,
        borderColor = palette.accentGold.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("meridian_stage_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    MeridianVectorEmblem(
                        stageOrder = currentStage.order,
                        tint = palette.accentGold,
                        size = 28.dp
                    )
                    Column {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مراحل خطوط الطول (${formatNumber(currentStage.order, arabicNumerals)}/٤)"
                                AppLanguage.ENGLISH -> "Meridian Stages (${currentStage.order}/4)"
                                AppLanguage.CHINESE -> "经脉四境 (${currentStage.order}/4)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = currentStage.label(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.elevated,
                    border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "استقرار ${formatNumber(profile.controlStability, arabicNumerals)}%"
                        } else {
                            "Stability ${formatNumber(profile.controlStability, arabicNumerals)}%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 4-step segmented meridian progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MeridianStage.entries.forEach { st ->
                    val reached = currentStage.order >= st.order
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (reached) palette.accentGold
                                else palette.elevated
                            )
                    )
                }
            }

            // 4-stage timeline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MeridianStage.entries.forEach { st ->
                    val reached = currentStage.order >= st.order
                    val isCurrent = currentStage == st
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurrent) palette.elevated else palette.surface,
                        border = BorderStroke(
                            width = if (isCurrent) 1.dp else 0.5.dp,
                            color = when {
                                isCurrent -> palette.accentGold
                                reached -> semantic.positive.copy(alpha = 0.55f)
                                else -> palette.hairline
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meridian_stage_row_${st.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (reached) Icons.Default.CheckCircle else Icons.Default.Lock,
                                contentDescription = null,
                                tint = when {
                                    isCurrent -> palette.accentGold
                                    reached -> semantic.positive
                                    else -> palette.textTertiary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${formatNumber(st.order, arabicNumerals)}. ${st.label(lang)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (reached) palette.textPrimary else palette.textTertiary,
                                modifier = Modifier.weight(1f)
                            )
                            if (st.order >= 2) {
                                Text(
                                    text = "${formatNumber((st.qiPassEfficiency * 100).toInt(), arabicNumerals)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            CloudDivider()

            Text(
                text = if (lang == AppLanguage.ARABIC) currentStage.descAr else currentStage.descEn,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "المسموح حالياً: ${currentStage.allowedAr}"
                } else {
                    "Unlocked now: ${currentStage.allowedEn}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.positive
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "المقفل حالياً: ${currentStage.lockedAr}"
                } else {
                    "Still locked: ${currentStage.lockedEn}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.warning
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "شرط الترقية التالية: ${currentStage.nextReqAr}"
                } else {
                    "Next stage requirement: ${currentStage.nextReqEn}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )

            val rollLog = if (lang == AppLanguage.ARABIC) profile.celestialRollLogAr else profile.celestialRollLogEn
            if (!rollLog.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.elevated,
                    border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = rollLog,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentGold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (currentStage != MeridianStage.CELESTIAL) {
                WuxiaButton(
                    onClick = onAdvanceMeridian,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "صقل وترقية خطوط الطول"
                        AppLanguage.ENGLISH -> "Refine & Advance Meridians"
                        AppLanguage.CHINESE -> "淬炼突破经脉"
                    },
                    icon = Icons.Default.AutoAwesome,
                    variant = WuxiaButtonVariant.Primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("advance_meridian_button")
                )
            }
        }
    }
}

@Composable
fun SpecialPhysiqueCard(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val active = character.expansion.specialPhysique
    val spec = active?.let { BirthAndPhysiqueCatalog.physiquesById[it.physiqueId] }

    WuxiaSurfaceCard(
        elevated = spec != null,
        borderColor = if (spec != null) palette.accentGold.copy(alpha = 0.65f) else palette.hairline,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("special_physique_card")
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
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (spec != null) palette.accentGold else palette.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (spec != null) spec.name(lang) else when (lang) {
                            AppLanguage.ARABIC -> "البنية الجسدية المميزة (لم توقظ بعد)"
                            AppLanguage.ENGLISH -> "Special Physique (Dormant)"
                            AppLanguage.CHINESE -> "特殊体质（尚未觉醒）"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                if (spec != null) {
                    val badgeColor = when (spec.rarity) {
                        PhysiqueRarity.COMMON -> palette.textSecondary
                        PhysiqueRarity.RARE -> semantic.positive
                        PhysiqueRarity.VERY_RARE -> palette.accentGold
                        PhysiqueRarity.LEGENDARY -> semantic.danger
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevated,
                        border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${spec.rarity.label(lang)} · Lv${formatNumber(active.evolvedStage, arabicNumerals)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (spec == null || active == null) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا تُمنح البنية الجسدية المميزة عند الولادة. تُفتح لمرة واحدة عند بلوغ «الخطوط السماوية» (المرحلة ٤) أو عبر مسارات سرية نادرة (حد أقصى بنية واحدة فقط، ولا تمنح جذراً روحياً تلقائياً)."
                        AppLanguage.ENGLISH -> "Special Physiques never roll at birth. One awakens upon reaching Celestial Meridians (Stage 4) or completing a secret physique arc (max 1 active physique; does not auto-grant Qi)."
                        AppLanguage.CHINESE -> "特殊体质不会在出生时赋予，需达到天脉境（第4境）或完成隐秘奇遇后觉醒，且每人最多仅持有一具。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                Text(
                    text = if (lang == AppLanguage.ARABIC) spec.descAr else spec.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
                Text(
                    text = if (lang == AppLanguage.ARABIC) "التأثيرات: ${spec.effectsAr}" else "Effects: ${spec.effectsEn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.positive
                )
                Text(
                    text = if (lang == AppLanguage.ARABIC) "القيود: ${spec.limitsAr}" else "Limits: ${spec.limitsEn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.warning
                )
                val origin = if (lang == AppLanguage.ARABIC) active.sourceAr else active.sourceEn
                if (origin.isNotBlank()) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "المصدر: $origin (العمر ${formatNumber(active.acquiredAge, arabicNumerals)})"
                        } else {
                            "Origin: $origin (Age ${formatNumber(active.acquiredAge, arabicNumerals)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                }
                if (active.hasSubmissionChain) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "تنبيه: خضعت للختم الشيطاني الموروث — توجد تبعية قاسية تؤثر على الاستقلال."
                        } else {
                            "Warning: Bound by the inherited demonic seal — autonomy severely constrained."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.danger
                    )
                }
                if (active.evolutionHistory.isNotEmpty()) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "سجل التطور: ${active.evolutionHistory.last()}"
                        } else {
                            "Evolution log: ${active.evolutionHistory.last()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGold
                    )
                }
            }
        }
    }
}

@Composable
fun FateStarCard(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val star = character.expansion.fateStar ?: return

    WuxiaSurfaceCard(
        elevated = false,
        borderColor = palette.accentGold.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fate_star_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FateStarVectorEmblem(
                    tint = palette.accentGold,
                    size = 24.dp
                )
                Text(
                    text = star.name(lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                text = if (lang == AppLanguage.ARABIC) star.descAr else star.descEn,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "إشارة الطالع: ${star.omenHintAr}"
                } else {
                    "Omen: ${star.omenHintEn}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun BirthChronicleCard(
    character: Character,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val chronicle = if (lang == AppLanguage.ARABIC) {
        character.expansion.birthBackstoryAr
    } else {
        character.expansion.birthBackstoryEn
    }
    if (chronicle.isBlank()) return

    WuxiaSurfaceCard(
        elevated = false,
        borderColor = palette.accentGold.copy(alpha = 0.4f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("birth_chronicle_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SealStamp(text = "序", size = 26.dp, rotationDeg = -4f)
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "ملحمة النشأة والطالع"
                        AppLanguage.ENGLISH -> "Birth Chronicle"
                        AppLanguage.CHINESE -> "生平初卷"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                text = chronicle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
        }
    }
}

@Immutable
