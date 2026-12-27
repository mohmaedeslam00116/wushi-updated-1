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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AscensionEndingState
import com.example.data.model.AscensionFactionCatalog
import com.example.data.model.AscensionRegion
import com.example.data.model.AscensionRewardCatalog
import com.example.data.model.AscensionSealWorldState
import com.example.data.model.ParticipantStatus
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

@Composable
fun AscensionSealStatusCard(
    sealState: AscensionSealWorldState,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!sealState.millennialTrialActive && sealState.endingState == AscensionEndingState.NONE) return

    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val aliveCount = sealState.participantRoster.count { it.status == ParticipantStatus.ALIVE }
    val totalCount = sealState.participantCount.coerceAtLeast(sealState.participantRoster.size)

    val subtitle = when (sealState.endingState) {
        AscensionEndingState.PLAYER_ASCENDED ->
            if (lang == AppLanguage.ARABIC) "فتحتَ الحاجز وصعدتَ بختم الصعود السماوي" else "You opened the barrier and ascended"
        AscensionEndingState.RIVAL_ASCENDED_PLAYER_SURVIVED ->
            if (lang == AppLanguage.ARABIC) "صعد منافس وبقيتَ ضمن الناجين العشرة" else "A rival ascended; you survived among the Ten"
        AscensionEndingState.RIVAL_ASCENDED_PLAYER_PERISHED ->
            if (lang == AppLanguage.ARABIC) "أُغلقت الدورة ولم تكن من الأحد عشر" else "The cycle closed; you perished in the trial"
        AscensionEndingState.PLAYER_LOST_SEAL_AT_GATE ->
            if (lang == AppLanguage.ARABIC) "بلغتَ البوابة لكن منافساً سبقك لتفعيل الختم" else "Reached the gate, but a rival activated the seal first"
        AscensionEndingState.NONE ->
            if (lang == AppLanguage.ARABIC) {
                "سنة العالم ${formatNumber(sealState.worldAgeYear, arabicNumerals)} • الأحياء ${formatNumber(aliveCount, arabicNumerals)}/${formatNumber(totalCount, arabicNumerals)}"
            } else {
                "World Year ${sealState.worldAgeYear} • Alive $aliveCount/$totalCount"
            }
    }

    WuxiaSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails),
        borderColor = palette.accentGold.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "محنة الألف عام — ختم الصعود السماوي" else "Millennial Trial — Ascension Seal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.accentGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.accentGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "السجل" else "Details",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentGold,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun AscensionAnnouncementDialog(
    worldYear: Int,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.accentGold,
        textContentColor = palette.textPrimary,
        title = {
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "شعاع جبل السلف الأول (سنة ${formatNumber(worldYear, arabicNumerals)})"
                } else {
                    "Beam of First Ancestor Mountain (Year $worldYear)"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "«همم... لقد طال انتظار هذا اليوم. اكتمل العدد: مئة مزارع بلغوا الماهايانا. بموجب إرادة السلف البدائي، يُفتح الآن ميراث السلف البدائي، وتبدأ محنة الألف عام! من أراد الصعود فليثبت أنه قادر على البقاء.»"
                } else {
                    "\"Hmm... this day has been long awaited. One hundred Mahayana cultivators have gathered. By the will of the Primordial Ancestor, the Inheritance opens and the Millennial Trial begins!\""
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "متابعة" else "Continue",
                    color = palette.accentGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AscensionSealSheet(
    sealState: AscensionSealWorldState,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = if (lang == AppLanguage.ARABIC) {
        listOf("المناطق الخمس", "المئة", "الفصائل والعهود", "الميراث والسجل")
    } else {
        listOf("5 Regions", "100 Roster", "Factions & Oaths", "Legacy & Log")
    }

    WuxiaBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (lang == AppLanguage.ARABIC) "سجل محنة الألف عام" else "Millennial Trial Chronicle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = if (lang == AppLanguage.ARABIC) {
                    "سنة العالم: ${formatNumber(sealState.worldAgeYear, arabicNumerals)} • الدورة: ${formatNumber(sealState.inheritanceCycleYear, arabicNumerals)}"
                } else {
                    "World Year: ${sealState.worldAgeYear} • Cycle: ${sealState.inheritanceCycleYear}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = idx },
                        color = if (active) palette.accentGold.copy(alpha = 0.18f) else palette.elevated,
                        border = BorderStroke(1.dp, if (active) palette.accentGold else palette.hairline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accentGold else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        items(AscensionRegion.entries) { reg ->
                            val score = sealState.regionalStanding[reg.name] ?: 0
                            val tags = sealState.regionalTags[reg.name].orEmpty()
                            val statusLabel = standingLabel(score, lang)
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = reg.label(lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${formatNumber(score, arabicNumerals)} • $statusLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (score >= 25) palette.accentGold else palette.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ((score + 100) / 200f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = palette.accentGold,
                                        trackColor = palette.elevated
                                    )
                                    if (tags.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            tags.forEach { tag ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = palette.elevated
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val known = sealState.participantRoster.filter { it.knownToPlayer }
                        val unknownCount = (sealState.participantRoster.size - known.size).coerceAtLeast(0)
                        val aliveCount = sealState.participantRoster.count { it.status == ParticipantStatus.ALIVE }
                        item {
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "الأحياء: ${formatNumber(aliveCount, arabicNumerals)} / ${formatNumber(sealState.participantRoster.size, arabicNumerals)} • المجهولون: ${formatNumber(unknownCount, arabicNumerals)}"
                                        } else {
                                            "Alive: $aliveCount / ${sealState.participantRoster.size} • Unknown: $unknownCount"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    if (sealState.endingState != AscensionEndingState.NONE) {
                                        val ascender = sealState.participantRoster.firstOrNull { it.id == sealState.ascenderId }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "الصاعد الوحيد: ${ascender?.nameAr ?: "-"} • الناجون العشرة: ${formatNumber(sealState.survivorRoster.size, arabicNumerals)}"
                                            } else {
                                                "Ascender: ${ascender?.nameEn ?: "-"} • Survivors: ${sealState.survivorRoster.size}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.accentGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        items(known) { p ->
                            val isAscender = p.id == sealState.ascenderId
                            val isSurvivor = p.id in sealState.survivorRoster
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) {
                                                "${p.nameAr}${if (p.titleAr.isNotBlank()) " — ${p.titleAr}" else ""}"
                                            } else {
                                                "${p.nameEn}${if (p.titleEn.isNotBlank()) " — ${p.titleEn}" else ""}"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${p.originRegion.label(lang)} • ${if (p.rumorOnly) (if (lang == AppLanguage.ARABIC) "شائعة" else "Rumor") else (if (lang == AppLanguage.ARABIC) "موثق" else "Confirmed")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isAscender -> if (lang == AppLanguage.ARABIC) "الصاعد" else "Ascender"
                                            isSurvivor -> if (lang == AppLanguage.ARABIC) "ناجٍ" else "Survivor"
                                            p.status == ParticipantStatus.DEAD -> if (lang == AppLanguage.ARABIC) "سقط" else "Dead"
                                            p.status == ParticipantStatus.WITHDRAWN -> if (lang == AppLanguage.ARABIC) "انسحب" else "Withdrawn"
                                            else -> if (lang == AppLanguage.ARABIC) "حي" else "Alive"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAscender || isSurvivor) palette.accentGold else palette.textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "العهود الموفاة: ${formatNumber(sealState.oathsKept.size, arabicNumerals)} • المنقوضة: ${formatNumber(sealState.oathsBroken.size, arabicNumerals)} • الأدلة: ${formatNumber(sealState.evidenceFlags.size, arabicNumerals)}"
                                        } else {
                                            "Oaths Kept: ${sealState.oathsKept.size} • Broken: ${sealState.oathsBroken.size} • Evidence: ${sealState.evidenceFlags.size}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        items(AscensionFactionCatalog.factions) { fac ->
                            val rel = sealState.factionsRelation[fac.id] ?: 0
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) fac.nameAr else fac.nameEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = fac.region.label(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = formatNumber(rel, arabicNumerals),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rel >= 0) palette.accentGold else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val ownedIds = sealState.legacyItems + sealState.consolationItems
                        item {
                            WuxiaSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (lang == AppLanguage.ARABIC) {
                                            "الميراث الحقيقي (${formatNumber(sealState.legacyItems.size, arabicNumerals)}/7) • التعويضات (${formatNumber(sealState.consolationItems.size, arabicNumerals)}/6)"
                                        } else {
                                            "True Inheritance (${sealState.legacyItems.size}/7) • Consolation (${sealState.consolationItems.size}/6)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentGold
                                    )
                                    if (ownedIds.isEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) "لم تحصل على كنوز الميراث بعد." else "No inheritance relics claimed yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    } else {
                                        ownedIds.forEach { id ->
                                            val def = AscensionRewardCatalog.byId(id)
                                            if (def != null) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "• ${if (lang == AppLanguage.ARABIC) def.nameAr else def.nameEn}: ${if (lang == AppLanguage.ARABIC) def.descAr else def.descEn}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (sealState.combatHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "سجل المواجهات" else "Combat Chronicle",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            items(sealState.combatHistory.reversed()) { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (sealState.npcWorldActions.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "تحركات العالم" else "World Movements",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            items(sealState.npcWorldActions.takeLast(10).reversed()) { act ->
                                Text(
                                    text = "• $act",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            WuxiaButton(
                text = if (lang == AppLanguage.ARABIC) "إغلاق" else "Close",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun standingLabel(score: Int, lang: AppLanguage): String = when {
    score <= -51 -> if (lang == AppLanguage.ARABIC) "عداء واسع" else "Hostile"
    score <= -1 -> if (lang == AppLanguage.ARABIC) "ريبة وحذر" else "Suspicious"
    score <= 24 -> if (lang == AppLanguage.ARABIC) "محايد" else "Neutral"
    score <= 59 -> if (lang == AppLanguage.ARABIC) "قبول واحترام" else "Respected"
    else -> if (lang == AppLanguage.ARABIC) "مكانة عالية" else "High Standing"
}
