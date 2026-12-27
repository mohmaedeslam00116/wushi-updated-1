package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.AchievementsCatalogTab
import com.example.ui.components.BirthChronicleCard
import com.example.ui.components.CultivationOrb
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.FamilyTreePage
import com.example.ui.components.FateStarCard
import com.example.ui.components.InnateTalentDetailCards
import com.example.ui.components.JournalTimelineTab
import com.example.ui.components.LegacyChronicleTab
import com.example.ui.components.LoadingState
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.SpecialPhysiqueCard
import com.example.ui.components.SpiritualRootDetailCard
import com.example.ui.components.StatRadarChart
import com.example.ui.components.TraitSealsRow
import com.example.ui.components.UnifiedCharacterBiographyCard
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
    REPUTATION("Reputation", "السمعة والشخصية", "声望性格", Icons.Default.EmojiEvents),
    BIOGRAPHY("Biography", "السيرة الذاتية", "人物生平", Icons.Default.AccountBox),
    ACHIEVEMENTS("Achievements", "الإنجازات", "成就", Icons.Default.EmojiEvents),
    LEGACY("Legacy", "الإرث", "传承", Icons.Default.AccountTree),
    JOURNAL("Journal", "اليوميات", "日志", Icons.Default.Book),
    GOSSIP("Gossip", "الشائعات", "风闻", Icons.Default.Campaign)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    character: Character,
    gossipList: List<GossipItem>,
    allTechniques: List<TechniqueInfo>,
    savedCharacters: Collection<Character>,
    onCounterGossipPublic: (String) -> Unit,
    onCounterGossipBribe: (String) -> Unit,
    sect: SectInfo? = null,
    onBack: (() -> Unit)? = null,
    totalPower: Int = 0,
    legacyPoints: Int = 0,
    onEndLifeAndClaimLegacy: () -> Unit = {},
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
    val legacySects = remember(sect) { listOfNotNull(sect) }
    var showFamilyTree by rememberSaveable { mutableStateOf(false) }
    var showEndLifeConfirm by rememberSaveable { mutableStateOf(false) }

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

    if (showEndLifeConfirm) {
        AlertDialog(
            onDismissRequest = { showEndLifeConfirm = false },
            containerColor = palette.surface,
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إنهاء الحياة الحالية واحتساب الإرث"
                        AppLanguage.ENGLISH -> "End Current Life & Claim Legacy"
                        AppLanguage.CHINESE -> "主动了结此世并结算传承"
                    },
                    color = palette.accentGold
                )
            },
            text = {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "سيتم طيّ هذه الحياة الحالية فوراً واحتساب نقاط الإرث بناءً على إنجازاتك وعالمك ومهاراتك لفتح تطويرات التناسخ. هل تود المتابعة؟"
                        AppLanguage.ENGLISH -> "This will conclude your current life immediately and award Legacy Points based on your realm and achievements for Reincarnation Upgrades. Continue?"
                        AppLanguage.CHINESE -> "确认立即结束当前人生并根据境界与成就结算传承点数用于轮回强化吗？"
                    },
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndLifeConfirm = false
                        onEndLifeAndClaimLegacy()
                    }
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تأكيد واحتساب الإرث"
                            AppLanguage.ENGLISH -> "Confirm & Claim"
                            AppLanguage.CHINESE -> "确认结算"
                        },
                        color = semantic.danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndLifeConfirm = false }) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تراجع"
                            AppLanguage.ENGLISH -> "Cancel"
                            AppLanguage.CHINESE -> "取消"
                        },
                        color = palette.textSecondary
                    )
                }
            }
        )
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (totalPower > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.elevated,
                                    border = androidx.compose.foundation.BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "إجمالي القوة: ${formatNumber(totalPower, arabicNumerals)}"
                                            AppLanguage.ENGLISH -> "Total Power: $totalPower"
                                            AppLanguage.CHINESE -> "总战力: $totalPower"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.elevated,
                                border = androidx.compose.foundation.BorderStroke(0.6.dp, semantic.positive.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الإرث: ${formatNumber(legacyPoints, arabicNumerals)}"
                                        AppLanguage.ENGLISH -> "Legacy: $legacyPoints"
                                        AppLanguage.CHINESE -> "传承: $legacyPoints"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.positive,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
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
                    ProfileTab.REPUTATION -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "profile_faction_rep") {
                                val rep = character.expansion.factionReputation
                                val repScopes = listOf(
                                    (if (lang == AppLanguage.ARABIC) "السمعة المحلية" else "Local") to rep.local,
                                    (if (lang == AppLanguage.ARABIC) "سمعة الجيانغهو" else "Jianghu") to rep.jianghu,
                                    (if (lang == AppLanguage.ARABIC) "الطوائف الصالحة" else "Righteous Sects") to rep.righteousSects,
                                    (if (lang == AppLanguage.ARABIC) "الطوائف الشيطانية" else "Demonic Sects") to rep.demonicSects,
                                    (if (lang == AppLanguage.ARABIC) "التجار والعائلات" else "Merchants & Clans") to rep.merchantsFamilies,
                                    (if (lang == AppLanguage.ARABIC) "الجهات الخفية" else "Hidden Powers") to rep.hiddenSecret
                                )
                                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) "السمعة المتفرعة" else "Faction Reputation",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentGold
                                        )
                                        repScopes.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { (label, score) ->
                                                    Surface(
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = palette.elevated,
                                                        border = BorderStroke(0.5.dp, palette.hairline)
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(
                                                                text = formatNumber(score, arabicNumerals),
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = if (score >= 0) semantic.positive else palette.dangerText
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "profile_earned_titles") {
                                val titles = character.expansion.earnedTitles
                                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) "الألقاب المكتسبة (${titles.size})" else "Earned Titles (${titles.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentGold
                                        )
                                        if (titles.isEmpty()) {
                                            Text(
                                                text = if (lang == AppLanguage.ARABIC) "تُمنح الألقاب وفق قراراتك وسمعتك المتراكمة في الجيانغهو." else "Titles are earned through your choices and reputation.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                titles.forEach { t ->
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = palette.cinnabar.copy(alpha = 0.22f),
                                                        border = BorderStroke(0.6.dp, palette.accentGold.copy(alpha = 0.6f))
                                                    ) {
                                                        Text(
                                                            text = t.title(lang),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = palette.accentGold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "profile_personality_traits") {
                                val pScores = character.expansion.personalityScores
                                WuxiaSurfaceCard(shape = RoundedCornerShape(12.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) "السمات النفسية المتغيرة" else "Dynamic Personality Traits",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentGold
                                        )
                                        com.example.data.model.DynamicPersonalityTrait.entries.forEach { trait ->
                                            val value = (pScores[trait.name] ?: 50).coerceIn(0, 100)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) trait.labelAr else trait.labelEn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textPrimary,
                                                    modifier = Modifier.width(104.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                LinearProgressIndicator(
                                                    progress = { value / 100f },
                                                    modifier = Modifier.weight(1f).height(6.dp),
                                                    color = palette.accentGold,
                                                    trackColor = palette.elevated
                                                )
                                                Text(
                                                    text = formatNumber(value, arabicNumerals),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "الإحصائيات والسمات"
                                                AppLanguage.ENGLISH -> "Attributes & Stats"
                                                AppLanguage.CHINESE -> "属性与潜力"
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.accentGold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        StatRadarChart(character = character)
                                        if (character.traits.isNotEmpty()) {
                                            CloudDivider()
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "الصفات الفطرية المختارة"
                                                    AppLanguage.ENGLISH -> "Chosen Character Traits"
                                                    AppLanguage.CHINESE -> "性格特质"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.accentGold
                                            )
                                            TraitSealsRow(character = character)
                                        }
                                        if (character.isAlive) {
                                            CloudDivider()
                                            WuxiaButton(
                                                onClick = { showEndLifeConfirm = true },
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "إنهاء الحياة الحالية واحتساب الإرث"
                                                    AppLanguage.ENGLISH -> "End Current Life & Claim Legacy"
                                                    AppLanguage.CHINESE -> "了结此世并结算轮回传承"
                                                },
                                                variant = WuxiaButtonVariant.Secondary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("end_life_claim_legacy_button")
                                            )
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
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "العتاد والممتلكات"
                                                AppLanguage.ENGLISH -> "Equipment"
                                                AppLanguage.CHINESE -> "随身装备"
                                            },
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
                                        val weaponTitle = when (lang) {
                                            AppLanguage.ARABIC -> "السلاح"
                                            AppLanguage.ENGLISH -> "Weapon"
                                            AppLanguage.CHINESE -> "兵器"
                                        }
                                        val armorTitle = when (lang) {
                                            AppLanguage.ARABIC -> "الدرع"
                                            AppLanguage.ENGLISH -> "Armor"
                                            AppLanguage.CHINESE -> "护甲"
                                        }
                                        Text(
                                            text = "$weaponTitle: ${character.equipment.weaponName(lang)} [$wQuality · ${character.equipment.weaponQuality.modifier}x]",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "$armorTitle: ${character.equipment.armorName(lang)} [$aQuality · ${character.equipment.armorQuality.modifier}x]",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary
                                        )

                                        CloudDivider()
                                        Text(
                                            text = when (lang) {
                                                AppLanguage.ARABIC -> "الاقتصاد والمعيشة"
                                                AppLanguage.ENGLISH -> "Economy & Standing"
                                                AppLanguage.CHINESE -> "生计与财产"
                                            },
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
                                            val careerLabel = when (lang) {
                                                AppLanguage.ARABIC -> "المهنة"
                                                AppLanguage.ENGLISH -> "Career"
                                                AppLanguage.CHINESE -> "职业"
                                            }
                                            Text(
                                                text = "$careerLabel: $careerName (+${formatNumber(character.careerSalary, arabicNumerals)}/$yrUnit)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.positive
                                            )
                                        }
                                        val propLabel = when (lang) {
                                            AppLanguage.ARABIC -> "العقار"
                                            AppLanguage.ENGLISH -> "Property"
                                            AppLanguage.CHINESE -> "田宅产业"
                                        }
                                        Text(
                                            text = "$propLabel: ${formatNumber(character.propertyValue, arabicNumerals)} (+${formatNumber((character.propertyValue * 0.08).toLong(), arabicNumerals)}/$yrUnit)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                        if (character.debt > 0L) {
                                            val debtLabel = when (lang) {
                                                AppLanguage.ARABIC -> "الدين"
                                                AppLanguage.ENGLISH -> "Debt"
                                                AppLanguage.CHINESE -> "债务"
                                            }
                                            Text(
                                                text = "$debtLabel: ${formatNumber(character.debt, arabicNumerals)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.danger
                                            )
                                        }
                                        if (character.bounty > 0L) {
                                            val bountyLabel = when (lang) {
                                                AppLanguage.ARABIC -> "مكافأة المطاردة"
                                                AppLanguage.ENGLISH -> "Bounty"
                                                AppLanguage.CHINESE -> "悬赏金"
                                            }
                                            Text(
                                                text = "$bountyLabel: ${formatNumber(character.bounty, arabicNumerals)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = semantic.danger
                                            )
                                        }

                                        if (character.consequenceFlags.isNotEmpty()) {
                                            CloudDivider()
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "تبعات القرارات"
                                                    AppLanguage.ENGLISH -> "Active Consequences"
                                                    AppLanguage.CHINESE -> "因果影响"
                                                },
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
                                val techHeader = when (lang) {
                                    AppLanguage.ARABIC -> "التقنيات القتالية والداخلية"
                                    AppLanguage.ENGLISH -> "Learned Techniques"
                                    AppLanguage.CHINESE -> "已习武学"
                                }
                                if (character.techniques.isEmpty() && character.inventory.isEmpty()) {
                                    EmptyState(
                                        title = techHeader,
                                        message = when (lang) {
                                            AppLanguage.ARABIC -> "لم تتعلم تقنيات أو تحصل على مقتنيات نادرة بعد."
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
                                                    text = techHeader,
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
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "الحقيبة والمقتنيات"
                                                        AppLanguage.ENGLISH -> "Inventory"
                                                        AppLanguage.CHINESE -> "随身行囊"
                                                    },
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

                    ProfileTab.BIOGRAPHY -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "unified_biography") {
                                UnifiedCharacterBiographyCard(
                                    character = character,
                                    sect = sect
                                )
                            }
                            item(key = "biography_birth_chronicle") {
                                BirthChronicleCard(character = character)
                            }
                            item(key = "biography_root_and_destiny") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SpiritualRootDetailCard(character = character)
                                    FateStarCard(character = character)
                                    SpecialPhysiqueCard(character = character)
                                    InnateTalentDetailCards(character = character)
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
                            onOpenFamilyTree = { showFamilyTree = true },
                            sects = legacySects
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
                                        title = when (lang) {
                                            AppLanguage.ARABIC -> "الشائعات"
                                            AppLanguage.ENGLISH -> "Jianghu Gossip"
                                            AppLanguage.CHINESE -> "江湖风闻"
                                        },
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
                                                        text = when (lang) {
                                                            AppLanguage.ARABIC -> "دحض علني"
                                                            AppLanguage.ENGLISH -> "Public Denial"
                                                            AppLanguage.CHINESE -> "公开辟谣"
                                                        },
                                                        variant = WuxiaButtonVariant.Secondary
                                                    )
                                                    WuxiaButton(
                                                        onClick = { onCounterGossipBribe(g.id) },
                                                        text = when (lang) {
                                                            AppLanguage.ARABIC -> "إسكات بالفضة"
                                                            AppLanguage.ENGLISH -> "Bribe Brokers"
                                                            AppLanguage.CHINESE -> "银两封口"
                                                        },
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

