package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.TechniqueInfo
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.AchievementsCatalogTab
import com.example.ui.components.CultivationOrb
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FamilyTreePage
import com.example.ui.components.JournalTimelineTab
import com.example.ui.components.LegacyChronicleTab
import com.example.ui.components.LoadingState
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.StatRadarChart
import com.example.ui.components.TraitSealsRow
import com.example.ui.components.WuxiaAvatar
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber

enum class ProfileTab(
    val labelEn: String,
    val labelAr: String,
    val labelZh: String,
    val icon: ImageVector
) {
    OVERVIEW("Overview", "نظرة عامة", "总览", Icons.Default.Analytics),
    ACHIEVEMENTS("Achievements", "الإنجازات", "成就", Icons.Default.EmojiEvents),
    LEGACY("Legacy", "الإرث", "传承", Icons.Default.AccountTree),
    JOURNAL("Journal", "اليوميات", "日志", Icons.Default.Book),
    GOSSIP("Gossip", "الشائعات", "风闻", Icons.Default.Campaign)
}

@Composable
fun ProfileScreen(
    character: Character,
    gossipList: List<GossipItem>,
    allTechniques: List<TechniqueInfo>,
    savedCharacters: Collection<Character>,
    onCounterGossipPublic: (String) -> Unit,
    onCounterGossipBribe: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val feedback = rememberWuxiaFeedback()
    val realmAura = character.cultivation.realm.auraColor()

    var selectedTab by rememberSaveable { mutableStateOf(ProfileTab.OVERVIEW) }
    var showFamilyTree by rememberSaveable { mutableStateOf(false) }

    if (isLoading) {
        LoadingState(
            message = when (lang) {
                AppLanguage.ARABIC -> "جاري استدعاء سجل الشخصية..."
                AppLanguage.ENGLISH -> "Unfurling character dossier..."
                AppLanguage.CHINESE -> "正在整理侠客生平卷宗..."
            },
            modifier = modifier
        )
        return
    }

    if (errorMessage != null) {
        ErrorState(
            title = character.name,
            message = errorMessage,
            onRetry = onRetry,
            modifier = modifier
        )
        return
    }

    if (showFamilyTree) {
        FamilyTreePage(
            character = character,
            onBack = { showFamilyTree = false },
            onSelectNpc = { showFamilyTree = false },
            modifier = modifier
        )
        return
    }

    if (onBack != null && !showFamilyTree) {
        BackHandler(onBack = onBack)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isCompactPhone = maxWidth < 360.dp
        val horizontalPad = 12.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .padding(horizontal = horizontalPad)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Compact Hero Profile Banner
            WuxiaSurfaceCard(
                borderColor = realmAura.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = {
                                feedback.pageTurn()
                                onBack()
                            },
                            modifier = Modifier.size(48.dp).testTag("profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = when (lang) {
                                    AppLanguage.ARABIC -> "رجوع"
                                    AppLanguage.ENGLISH -> "Back"
                                    AppLanguage.CHINESE -> "返回"
                                },
                                tint = palette.accentGold
                            )
                        }
                    }
                    WuxiaAvatar(character = character, size = if (isCompactPhone) 44.dp else 50.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .semantics { heading() }
                            )
                            SealStamp(
                                text = character.cultivation.realm.labelZh.take(1).ifEmpty { "武" },
                                size = 24.dp,
                                rotationDeg = -6f
                            )
                        }
                        RealmAuraPill(
                            realm = character.cultivation.realm,
                            label = character.cultivation.displayName(lang)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    CultivationOrb(
                        realm = character.cultivation.realm,
                        progressPercent = character.cultivation.progress,
                        qiCurrent = character.cultivation.qiCurrent,
                        qiPool = character.cultivation.qiPool,
                        isBreakthroughReady = character.cultivation.progress >= 100,
                        size = if (isCompactPhone) 44.dp else 50.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5-Tab Bar: Overview | Achievements | Legacy | Journal | Gossip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileTab.entries.forEach { tab ->
                    val label = when (lang) {
                        AppLanguage.ARABIC -> tab.labelAr
                        AppLanguage.ENGLISH -> tab.labelEn
                        AppLanguage.CHINESE -> tab.labelZh
                    }
                    val selected = selectedTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            feedback.tapTick()
                            selectedTab = tab
                        },
                        leadingIcon = {
                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("profile_tab_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinnabarPrimary,
                            selectedLabelColor = RicePaper,
                            selectedLeadingIconColor = RicePaper,
                            containerColor = palette.elevated,
                            labelColor = palette.textSecondary,
                            iconColor = palette.textSecondary
                        )
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().testTag("profile_content_pane")) {
                when (selectedTab) {
                    ProfileTab.OVERVIEW -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "profile_stats_card") {
                                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.profile_stats),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.accentGold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        StatRadarChart(character = character)
                                        if (character.traits.isNotEmpty()) {
                                            CloudDivider()
                                            Text(
                                                text = stringResource(R.string.traits_rolled_label),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.accentGold
                                            )
                                            TraitSealsRow(character = character)
                                        }
                                    }
                                }
                            }

                            item(key = "profile_equipment_economy_card") {
                                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.profile_equipment),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.accentGold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        val wQuality = when (lang) {
                                            AppLanguage.ARABIC -> character.equipment.weaponQuality.labelAr
                                            AppLanguage.ENGLISH -> character.equipment.weaponQuality.labelEn
                                            AppLanguage.CHINESE -> character.equipment.weaponQuality.labelZh
                                        }
                                        val aQuality = when (lang) {
                                            AppLanguage.ARABIC -> character.equipment.armorQuality.labelAr
                                            AppLanguage.ENGLISH -> character.equipment.armorQuality.labelEn
                                            AppLanguage.CHINESE -> character.equipment.armorQuality.labelZh
                                        }
                                        Text(
                                            text = "${stringResource(R.string.profile_weapon)}: ${character.equipment.weaponName(lang)} [$wQuality · ${character.equipment.weaponQuality.modifier}x]",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${stringResource(R.string.profile_armor)}: ${character.equipment.armorName(lang)} [$aQuality · ${character.equipment.armorQuality.modifier}x]",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary
                                        )

                                        CloudDivider()
                                        Text(
                                            text = stringResource(R.string.profile_economy),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.accentGold
                                        )
                                        val careerName = when (lang) {
                                            AppLanguage.ARABIC -> character.careerTitleAr
                                            AppLanguage.ENGLISH -> character.careerTitleEn
                                            AppLanguage.CHINESE -> character.careerTitleZh
                                        }
                                        val yrUnit = when (lang) {
                                            AppLanguage.ARABIC -> "سنة"
                                            AppLanguage.ENGLISH -> "yr"
                                            AppLanguage.CHINESE -> "年"
                                        }
                                        if (!careerName.isNullOrBlank()) {
                                            Text(
                                                text = "${stringResource(R.string.profile_career)}: $careerName (+${formatNumber(character.careerSalary, arabicNumerals)}/$yrUnit)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.positive
                                            )
                                        }
                                        Text(
                                            text = "${stringResource(R.string.profile_property)}: ${formatNumber(character.propertyValue, arabicNumerals)} (+${formatNumber((character.propertyValue * 0.08).toLong(), arabicNumerals)}/$yrUnit)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                        if (character.debt > 0L) {
                                            Text(
                                                text = "${stringResource(R.string.profile_debt)}: ${formatNumber(character.debt, arabicNumerals)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.danger
                                            )
                                        }
                                        if (character.bounty > 0L) {
                                            Text(
                                                text = "${stringResource(R.string.profile_bounty)}: ${formatNumber(character.bounty, arabicNumerals)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.danger
                                            )
                                        }

                                        if (character.consequenceFlags.isNotEmpty()) {
                                            CloudDivider()
                                            Text(
                                                text = stringResource(R.string.profile_consequences),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.accentGold
                                            )
                                            character.consequenceFlags.forEach { cf ->
                                                val desc = when (lang) {
                                                    AppLanguage.ARABIC -> cf.descriptionAr
                                                    AppLanguage.ENGLISH -> cf.descriptionEn
                                                    AppLanguage.CHINESE -> cf.descriptionZh
                                                }.ifBlank { cf.id }
                                                val exp = cf.expiresAt?.let { " → ${formatNumber(it, arabicNumerals)}" } ?: ""
                                                Text(
                                                    text = "• $desc (${formatNumber(cf.setAtAge, arabicNumerals)}$exp)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "profile_techniques_inventory_card") {
                                if (character.techniques.isEmpty() && character.inventory.isEmpty()) {
                                    EmptyState(
                                        title = stringResource(R.string.profile_techniques),
                                        message = when (lang) {
                                            AppLanguage.ARABIC -> "لم تتعلم تقنيات قتالية أو تحصل على مقتنيات نادرة بعد."
                                            AppLanguage.ENGLISH -> "No martial techniques or artifacts acquired yet."
                                            AppLanguage.CHINESE -> "尚未习得武学招式，行囊亦尚空空如也。"
                                        },
                                        sealChar = "囊"
                                    )
                                } else {
                                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (character.techniques.isNotEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.profile_techniques),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = palette.accentGold,
                                                    modifier = Modifier.semantics { heading() }
                                                )
                                                character.techniques.forEach { lt ->
                                                    val info = allTechniques.find { it.id == lt.techniqueId }
                                                    Text(
                                                        text = "• ${info?.name(lang) ?: lt.techniqueId} — ${lt.masteryTier(lang)} (${formatNumber(lt.proficiency, arabicNumerals)}%)",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }
                                            if (character.inventory.isNotEmpty()) {
                                                if (character.techniques.isNotEmpty()) {
                                                    CloudDivider()
                                                }
                                                Text(
                                                    text = stringResource(R.string.profile_inventory),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.accentGold
                                                )
                                                character.inventory.forEach { item ->
                                                    Text(
                                                        text = "• ${item.displayName(lang)} ×${formatNumber(item.quantity, arabicNumerals)}",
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

                    ProfileTab.ACHIEVEMENTS -> {
                        AchievementsCatalogTab(character = character)
                    }

                    ProfileTab.LEGACY -> {
                        LegacyChronicleTab(
                            character = character,
                            savedCharacters = savedCharacters,
                            onOpenFamilyTree = { showFamilyTree = true }
                        )
                    }

                    ProfileTab.JOURNAL -> {
                        JournalTimelineTab(character = character)
                    }

                    ProfileTab.GOSSIP -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (gossipList.isEmpty()) {
                                item(key = "gossip_empty") {
                                    EmptyState(
                                        title = stringResource(R.string.profile_gossip),
                                        message = when (lang) {
                                            AppLanguage.ARABIC -> "اسمك لم يتردد في حانات الشاي والمقاطعات بعد."
                                            AppLanguage.ENGLISH -> "Teahouses have not started whispering about you yet."
                                            AppLanguage.CHINESE -> "茶肆酒楼尚无关于你的江湖风闻。"
                                        },
                                        sealChar = "闻"
                                    )
                                }
                            } else {
                                items(gossipList, key = { it.id }) { g ->
                                    val sentimentColor = if (g.sentiment == GossipSentiment.POSITIVE) semantic.positive else semantic.danger
                                    WuxiaSurfaceCard(
                                        borderColor = sentimentColor.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val typeLabel = when (lang) {
                                                AppLanguage.ARABIC -> g.type.labelAr
                                                AppLanguage.ENGLISH -> g.type.labelEn
                                                AppLanguage.CHINESE -> g.type.labelZh
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(typeLabel, style = MaterialTheme.typography.labelLarge, color = sentimentColor)
                                                val spreadText = when (lang) {
                                                    AppLanguage.ARABIC -> "الانتشار ×${formatNumber(g.spreadCount, arabicNumerals)}"
                                                    AppLanguage.ENGLISH -> "Spread ×${formatNumber(g.spreadCount, arabicNumerals)}"
                                                    AppLanguage.CHINESE -> "流传 ×${formatNumber(g.spreadCount, arabicNumerals)}"
                                                }
                                                Text(
                                                    text = spreadText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textTertiary
                                                )
                                            }
                                            Text(g.content(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                            if (g.sentiment == GossipSentiment.NEGATIVE) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    WuxiaButton(
                                                        onClick = { onCounterGossipPublic(g.id) },
                                                        text = stringResource(R.string.gossip_counter_public),
                                                        variant = WuxiaButtonVariant.Secondary
                                                    )
                                                    WuxiaButton(
                                                        onClick = { onCounterGossipBribe(g.id) },
                                                        text = stringResource(R.string.gossip_counter_bribe),
                                                        variant = WuxiaButtonVariant.Secondary,
                                                        enabled = character.stats.wealth >= 120L,
                                                        showDisabledSeal = character.stats.wealth < 120L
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
            }
        }
    }
}

