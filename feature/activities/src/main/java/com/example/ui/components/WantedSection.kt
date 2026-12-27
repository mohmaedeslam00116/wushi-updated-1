package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AuthorityKind
import com.example.data.model.Character
import com.example.data.model.RegionId
import com.example.data.model.WantedRecord
import com.example.domain.engine.LawAndWantedEngine
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.WuxiaPalette
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber

/**
 * Phase 2: law / wanted records, for the activities screen.
 *
 * Read-only over [Character] except the bribe button, which reports
 * through [onBribe]. The button appears only when the imperial
 * watch actually hunts the player in the CURRENT region (that is
 * the only hunt a bribe here can cool), and shows the exact cost
 * from [LawAndWantedEngine.bribeCostSilver] plus the 1 BLUE action
 * point the wrapper spends. The headline bounty is the highest
 * single record (the legacy mirror is a max, never a sum).
 * Renders `character.expansion.ai.wanted` per region/authority
 * (heat, evidence, investigation, statute, safe haven) plus the
 * prison summary. Embeddable plain [Column].
 */
@Composable
fun WantedSection(
    character: Character,
    onBribe: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val ai = character.expansion.ai

    val records = remember(ai.wanted) {
        ai.wanted
            .filter { it.heat > 0 || it.bountySilver > 0L || it.safeHaven }
            .sortedWith(
                compareByDescending<WantedRecord> { it.heat }
                    .thenByDescending { it.bountySilver }
            )
    }
    // Mirror semantics: the bounty is the highest record, not a sum.
    val totalBounty = remember(records, character.bounty) {
        maxOf(
            character.bounty,
            records.maxOfOrNull { it.bountySilver } ?: 0L
        )
    }
    val inPrison = character.prisonYearsLeft > 0
    val currentRegion = remember(character.location.region) {
        character.location.region.canonical().name
    }
    // Non-null only with imperial heat in the current region.
    val bribeCost = remember(ai.wanted, character.bounty, currentRegion) {
        LawAndWantedEngine.bribeCostSilver(character)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wanted_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SealStamp(text = "捕", size = 32.dp, rotationDeg = -5f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = wantedTri(lang, "Law & Wanted", "القانون والمطلوبون", "律法与通缉"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accentGold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = wantedTri(
                        lang,
                        "Who hunts you, where, and how close the file is to breaking open.",
                        "من يطاردك وأين، وكم اقترب الملف من الانكشاف.",
                        "谁在何处追捕你，案卷离真相还有多远。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.Gavel,
                contentDescription = null,
                tint = palette.accentGold.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }

        if (inPrison) {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = palette.cinnabar.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wanted_prison_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = palette.cinnabar,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = wantedTri(lang, "Imprisoned", "مسجون", "身陷囹圄"),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.cinnabar
                        )
                        Text(
                            text = wantedTri(
                                lang,
                                "${formatNumber(character.prisonYearsLeft, arabicNumerals)} year(s) left to serve. The file cools while you wait.",
                                "تبقّى ${formatNumber(character.prisonYearsLeft, arabicNumerals)} سنة. الملف يبرد أثناء الانتظار.",
                                "还剩 ${formatNumber(character.prisonYearsLeft, arabicNumerals)} 年。等待期间案卷会冷却。"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        if (records.isEmpty() && !inPrison) {
            EmptyState(
                title = wantedTri(lang, "A Clean Record", "سجل نظيف", "清白之身"),
                message = wantedTri(
                    lang,
                    "No authority is hunting you. Keep it that way — or don't, and this page will remember.",
                    "لا سلطة تطاردك. حافظ على ذلك — أو لا تفعل، وهذه الصفحة ستتذكّر.",
                    "没有官府在追捕你。保持下去——或者不，这页会记住。"
                ),
                sealChar = "清"
            )
        } else {
            if (totalBounty > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = palette.cinnabar,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = wantedTri(lang, "Highest bounty", "أعلى مكافأة", "最高赏金") + ": " +
                            formatNumber(totalBounty, arabicNumerals) + " " +
                            wantedTri(lang, "silver", "فضة", "两银"),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.cinnabar,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            records.forEach { record ->
                WantedRecordCard(
                    record = record,
                    isCurrentRegion = record.regionId == currentRegion,
                    currentAge = character.currentAge,
                    lang = lang,
                    arabicNumerals = arabicNumerals,
                    palette = palette
                )
            }
            CloudDivider(color = palette.accentGold.copy(alpha = 0.45f))
        }

        if (bribeCost != null && !inPrison) {
            Button(
                onClick = {
                    feedback.tapTick()
                    onBribe()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.cinnabar,
                    contentColor = palette.base
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wanted_bribe_button")
            ) {
                Text(
                    text = wantedTri(
                        lang,
                        "Bribe the watch here: ${formatNumber(bribeCost, arabicNumerals)} silver + 1 BLUE AP",
                        "ارشِ الدورية هنا: ${formatNumber(bribeCost, arabicNumerals)} فضة + نقطة زرقاء",
                        "在此行贿官府：${formatNumber(bribeCost, arabicNumerals)} 两银 + 1 蓝色行动点"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = wantedTri(
                    lang,
                    "Silver talks, but it also leaves a smell. Only the imperial hunt in this region cools; other regions and sect law do not.",
                    "الفضة تتكلم، لكنها تترك رائحة أيضًا. تبرد مطاردة الإمبراطورية في هذه المنطقة فقط؛ لا المناطق الأخرى ولا قانون الطوائف.",
                    "银子能说话，也会留下气味。只有本地区的监察司追捕会冷却；其他地区与门派律法不会。"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary
            )
        }
    }
}

@Composable
private fun WantedRecordCard(
    record: WantedRecord,
    isCurrentRegion: Boolean,
    currentAge: Int,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val heat = record.heat.coerceIn(0, 100)
    val accent = wantedHeatColor(heat, palette)

    WuxiaSurfaceCard(
        elevated = isCurrentRegion && heat > 0,
        borderColor = accent.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wanted_record_${record.regionId}_${record.authorityId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = wantedRegionLabel(record.regionId, lang) +
                            if (isCurrentRegion) {
                                " · " + wantedTri(lang, "you are here", "أنت هنا", "你在此地")
                            } else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = wantedAuthorityLabel(record.authorityId, lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (record.safeHaven) {
                    WantedPill(
                        text = wantedTri(lang, "Safe haven", "ملاذ آمن", "避风港"),
                        color = palette.positiveText,
                        palette = palette
                    )
                }
                WantedPill(
                    text = wantedStatusLabel(record.status, heat, lang),
                    color = accent,
                    palette = palette
                )
            }

            WantedMeter(
                label = wantedTri(lang, "Heat", "الحرارة", "热度"),
                value = heat, color = accent,
                arabicNumerals = arabicNumerals, palette = palette
            )
            WantedMeter(
                label = wantedTri(lang, "Evidence", "الأدلة", "证据"),
                value = record.evidence, color = palette.warningText,
                arabicNumerals = arabicNumerals, palette = palette
            )
            WantedMeter(
                label = wantedTri(lang, "Investigation", "التحقيق", "调查"),
                value = record.investigation, color = palette.cinnabar,
                arabicNumerals = arabicNumerals, palette = palette
            )

            val meta = remember(record, currentAge, lang, arabicNumerals) {
                buildList {
                    if (record.bountySilver > 0L) {
                        add(
                            wantedTri(lang, "Bounty", "المكافأة", "赏金") + ": " +
                                formatNumber(record.bountySilver, arabicNumerals)
                        )
                    }
                    if (record.statuteAge >= 0) {
                        val left = record.statuteAge - currentAge
                        add(
                            if (left > 0) {
                                wantedTri(
                                    lang,
                                    "Statute in ${formatNumber(left, arabicNumerals)} year(s)",
                                    "التقادم بعد ${formatNumber(left, arabicNumerals)} سنة",
                                    "${formatNumber(left, arabicNumerals)}年后过追诉期"
                                )
                            } else {
                                wantedTri(lang, "Statute passed", "انقضى التقادم", "已过追诉期")
                            }
                        )
                    }
                    if (record.lastCrimeAge >= 0) {
                        val ago = (currentAge - record.lastCrimeAge).coerceAtLeast(0)
                        add(
                            wantedTri(
                                lang,
                                "Last crime ${formatNumber(ago, arabicNumerals)} year(s) ago",
                                "آخر جريمة قبل ${formatNumber(ago, arabicNumerals)} سنة",
                                "上次犯案在${formatNumber(ago, arabicNumerals)}年前"
                            )
                        )
                    }
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            if (record.safeHaven) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = palette.positiveText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = wantedTri(
                            lang,
                            "This region shelters you from this authority.",
                            "هذه المنطقة تحميك من هذه السلطة.",
                            "此地庇护你，免于该官府追捕。"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.positiveText
                    )
                }
            }
        }
    }
}

@Composable
private fun WantedMeter(
    label: String,
    value: Int,
    color: Color,
    arabicNumerals: Boolean,
    palette: WuxiaPalette
) {
    val clamped = value.coerceIn(0, 100)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.size(width = 92.dp, height = 16.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.elevated)
        ) {
            if (clamped > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }
        Text(
            text = formatNumber(clamped, arabicNumerals),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WantedPill(text: String, color: Color, palette: WuxiaPalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        contentColor = color
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun wantedTri(lang: AppLanguage, en: String, ar: String, zh: String): String = when (lang) {
    AppLanguage.ARABIC -> ar
    AppLanguage.ENGLISH -> en
    AppLanguage.CHINESE -> zh
}

private fun wantedHeatColor(heat: Int, palette: WuxiaPalette): Color = when {
    heat >= 75 -> palette.cinnabar
    heat >= 50 -> palette.warningText
    heat >= 25 -> palette.accentGold
    heat > 0 -> palette.textSecondary
    else -> palette.positiveText
}

private fun wantedStatusLabel(status: String, heat: Int, lang: AppLanguage): String =
    when (status.uppercase()) {
        "HUNTED" -> wantedTri(lang, "Hunted", "مُطارَد", "被追捕")
        "HOT" -> wantedTri(lang, "Hot", "ساخن", "火热")
        "WARM" -> wantedTri(lang, "Warm", "دافئ", "温热")
        "CLEARED" -> wantedTri(lang, "Cleared", "مُبرَّأ", "已清白")
        "COLD" -> wantedTri(lang, "Cold", "بارد", "冷却")
        else -> when {
            heat >= 75 -> wantedTri(lang, "Hunted", "مُطارَد", "被追捕")
            heat >= 50 -> wantedTri(lang, "Hot", "ساخن", "火热")
            heat >= 25 -> wantedTri(lang, "Warm", "دافئ", "温热")
            heat > 0 -> wantedTri(lang, "Cold", "بارد", "冷却")
            else -> wantedTri(lang, "Cleared", "مُبرَّأ", "已清白")
        }
    }

private fun wantedAuthorityLabel(authorityId: String, lang: AppLanguage): String =
    when (runCatching { AuthorityKind.valueOf(authorityId.trim().uppercase()) }.getOrNull()) {
        AuthorityKind.IMPERIAL_WATCH ->
            wantedTri(lang, "Imperial Watch", "الرقابة الإمبراطورية", "监察司")
        AuthorityKind.SECT_LAW ->
            wantedTri(lang, "Sect Law", "قانون الطائفة", "门派律法")
        AuthorityKind.CITY_GUARD ->
            wantedTri(lang, "City Guard", "حرس المدينة", "城防军")
        null -> wantedHumanize(authorityId) +
            " · " + wantedTri(lang, "sect law", "قانون طائفة", "门派律法")
    }

private fun wantedRegionLabel(regionId: String, lang: AppLanguage): String {
    val region = runCatching { RegionId.valueOf(regionId.trim().uppercase()) }
        .getOrNull()?.canonical() ?: return wantedHumanize(regionId)
    return when (lang) {
        AppLanguage.ARABIC -> region.labelAr
        AppLanguage.ENGLISH -> region.labelEn
        AppLanguage.CHINESE -> region.labelZh
    }
}

private fun wantedHumanize(id: String): String =
    id.split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        .ifBlank { id }
