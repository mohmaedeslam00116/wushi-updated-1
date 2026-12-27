package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.ActionPointType
import com.example.data.model.ActivityCategory
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.AuctionCategory
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.Character
import com.example.data.model.CultivationZoneId
import com.example.data.model.EquipmentCatalog
import com.example.data.model.EquipmentQuality
import com.example.data.model.EquipmentSlot
import com.example.data.model.PillQuality
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueCategory
import com.example.data.model.TechniqueInfo
import com.example.data.model.TournamentType
import com.example.domain.engine.AlchemyEngine
import com.example.domain.engine.BirthDestinyEngine
import com.example.domain.engine.GameEngine
import com.example.domain.engine.WorldSimulationEngine
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.ActivityBeforeAfterGrid
import com.example.ui.components.ActivityFilterMode
import com.example.ui.components.ActivityRequirementChecklist
import com.example.ui.components.ActivityRiskMeter
import com.example.ui.components.AlchemyCauldronVectorIcon
import com.example.ui.components.AuctionHammerVectorIcon
import com.example.ui.components.BlackMarketVectorIcon
import com.example.ui.components.CooldownRing
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.ForgeAnvilVectorIcon
import com.example.ui.components.LoadingState
import com.example.ui.components.SectDiplomacySection
import com.example.ui.components.TerritoryMapSection
import com.example.ui.components.SpecialResourcesAndCraftingCard
import com.example.ui.components.TournamentVectorIcon
import com.example.ui.components.WuxiaBottomSheet
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.activityCategoryIcon
import com.example.ui.components.activityCategoryTint
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.elementColor
import com.example.ui.components.isActivityRunnable
import com.example.ui.components.talentRarityStyle
import com.example.ui.theme.InkBase
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import java.util.Locale

@Composable
internal fun SectsCardList(
    character: Character,
    sects: List<SectInfo>,
    isWideTwoPane: Boolean,
    inspectedItem: InspectedItem?,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onSelectSect: (SectInfo) -> Unit
) {
    val palette = WuxiaTheme.colors
    if (sects.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.sects_title),
            message = when (lang) {
                AppLanguage.ARABIC -> "لا توجد طوائف مفتوحة للانتساب حالياً."
                AppLanguage.ENGLISH -> "No martial sects are currently recruiting."
                AppLanguage.CHINESE -> "当前暂无招收弟子的门派。"
            },
            sealChar = "派"
        )
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(sects, key = { it.id }) { sect ->
                val isMember = character.sectId == sect.id
                val blockedByBounty = character.bounty >= 200L && sect.isRighteousSect()
                val eligible = isMember || (
                    !blockedByBounty &&
                        character.currentAge >= sect.minAge &&
                        character.stats.reputation >= sect.minReputation &&
                        (!sect.femaleOnly || character.gender.name == "FEMALE")
                    )
                val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Sect)?.info?.id == sect.id
                WuxiaRichActivityCard(
                    title = sect.name(lang),
                    subtitle = if (blockedByBounty && !isMember) {
                        if (lang == AppLanguage.ARABIC) {
                            "مغلق: مطلوب للعدالة (${formatNumber(character.bounty, arabicNumerals)} فضة) — سوّ المطاردة في الجريمة أولاً."
                        } else {
                            "Blocked: Wanted (${character.bounty} Silver) — clear bounty first."
                        }
                    } else {
                        sect.description(lang)
                    },
                    leadingIcon = Icons.Default.AccountBalance,
                    leadingTint = if (isMember) palette.positiveText else if (blockedByBounty) palette.dangerText else palette.accentGold,
                    costIcon = if (blockedByBounty && !isMember) Icons.Default.Lock else Icons.Default.AccountBalance,
                    costLabel = when {
                        isMember -> if (lang == AppLanguage.ARABIC) "عضو" else "Joined"
                        blockedByBounty -> if (lang == AppLanguage.ARABIC) "مطاردة" else "Wanted"
                        else -> "+${formatNumber(sect.stipend, arabicNumerals)}"
                    },
                    costTint = if (isMember) palette.positiveText else if (eligible) palette.accentGold else palette.dangerText,
                    enabled = eligible,
                    selected = isSelected || isMember,
                    onClick = { onSelectSect(sect) },
                    modifier = Modifier.testTag("sect_item_${sect.id}")
                )
            }
            // Sect diplomacy (AI agents): last item of the same lazy
            // list, so it scrolls inside the height-capped sects modal
            // instead of nesting a second scroll container.
            item(key = "sect_diplomacy") {
                SectDiplomacySection(character = character, sects = sects)
            }
            // Territory map (Phase 3): era banner + who holds/contests
            // each region. Read-only here — this list receives the
            // sect catalog (for localized controller names) but no
            // regions/travel callback; TerritoryMapSection grows a
            // gated travel button if an integrator passes them.
            item(key = "territory_map") {
                TerritoryMapSection(character = character, sects = sects)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrandTournamentsList(
    character: Character,
    worldSimulationEngine: WorldSimulationEngine,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onEnterTournament: (TournamentType, String?) -> Unit
) {
    val palette = WuxiaTheme.colors
    val feedback = rememberWuxiaFeedback()
    val world = character.expansion.worldState
    val ap = character.expansion.actionPoints
    val hasRedAp = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_tournaments_list")
    ) {
        item(key = "tournaments_banner") {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = palette.accentGold.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "بطولات الجيانغهو الكبرى (٤ أنواع)"
                            } else {
                                "Grand Jianghu Tournaments (4 Types)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "تُعلن موسمياً مع التقدم بالعمر ويمكنك دخولها من هنا؛ البطولات المتوجة: ${formatNumber(world.tournamentChampionshipsWon, arabicNumerals)}"
                            } else {
                                "Announced seasonally via +1 Age & joinable here. Championships won: ${world.tournamentChampionshipsWon}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        items(TournamentType.entries, key = { it.name }) { tType ->
            val seasonal = world.activeTournaments.find { it.type == tType }
            val (canBasic, blockerReason) = worldSimulationEngine.canEnterTournament(character, tType)
            val canEnter = canBasic && hasRedAp
            val accent = when (tType) {
                TournamentType.YOUTH_ARENA -> palette.positiveText
                TournamentType.SECT_ASSEMBLY -> palette.accentGold
                TournamentType.BLOOD_ARENA -> palette.dangerText
                TournamentType.IMMORTAL_DAO_PEAK -> Color(0xFF38BDF8)
            }
            val contenders = if (seasonal != null && seasonal.rivalContenderIds.isNotEmpty()) {
                world.rivals.filter { it.id in seasonal.rivalContenderIds }
            } else {
                world.rivals.take(2)
            }

            WuxiaSurfaceCard(
                elevated = seasonal != null || canEnter,
                borderColor = if (seasonal != null) accent.copy(alpha = 0.78f) else accent.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (canEnter || seasonal != null) 1f else 0.70f)
                    .testTag("tournament_card_${tType.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TournamentVectorIcon(
                            categoryKey = tType.name,
                            tint = accent,
                            size = 34.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tType.title(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "${formatNumber(tType.rounds, arabicNumerals)} جولات · الرسوم ${formatNumber(tType.entryCostSilver, arabicNumerals)} فضة · العمر ${formatNumber(tType.minAge, arabicNumerals)}+"
                                } else {
                                    "${tType.rounds} Rounds · Fee ${tType.entryCostSilver} Silver · Age ${tType.minAge}+"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        if (seasonal != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(0.6.dp, accent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) {
                                        "مفتوحة (${formatNumber(seasonal.remainingDays, arabicNumerals)}د)"
                                    } else {
                                        "Live (${seasonal.remainingDays}d)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = tType.description(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )

                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "الجوائز: +${formatNumber(tType.rewardSilverBase, arabicNumerals)} فضة · +${formatNumber(tType.rewardStonesBase, arabicNumerals)} حجر روحي · +${formatNumber(tType.rewardRepBase, arabicNumerals)} سمعة ولقب"
                        } else {
                            "Prizes: +${tType.rewardSilverBase} Silver · +${tType.rewardStonesBase} Stones · +${tType.rewardRepBase} Rep & Title"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.positiveText,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (contenders.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            contenders.forEach { rival ->
                                val grudgeHint = if (rival.grudgeLevel > 0) {
                                    if (lang == AppLanguage.ARABIC) " · ضغينة ${formatNumber(rival.grudgeLevel, arabicNumerals)}" else " · Grudge ${rival.grudgeLevel}"
                                } else ""
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.elevated,
                                    border = BorderStroke(0.5.dp, palette.hairline)
                                ) {
                                    Text(
                                        text = "${rival.name}$grudgeHint",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rival.grudgeLevel > 0) palette.dangerText else palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!canBasic && blockerReason.isNotBlank()) {
                        Text(
                            text = blockerReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.dangerText
                        )
                    } else if (!hasRedAp) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) "تحتاج نقطة استكشاف حمراء للمشاركة." else "Requires 1 Red AP.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.warningText
                        )
                    }

                    WuxiaButton(
                        onClick = {
                            feedback.tapTick()
                            onEnterTournament(tType, seasonal?.id)
                        },
                        text = if (seasonal?.enteredByPlayer == true) {
                            if (lang == AppLanguage.ARABIC) "خوض جولة إضافية (نقطة حمراء)" else "Re-enter Bracket (1 Red AP)"
                        } else {
                            if (lang == AppLanguage.ARABIC) "دخول البطولة الآن (نقطة حمراء)" else "Enter Tournament (1 Red AP)"
                        },
                        icon = Icons.Default.EmojiEvents,
                        enabled = canEnter,
                        showDisabledSeal = !canEnter,
                        variant = if (canEnter) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("enter_tournament_${tType.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RegionsAndExplorationSection(
    character: Character,
    regions: List<RegionInfo>,
    isWideTwoPane: Boolean,
    inspectedItem: InspectedItem?,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onExploreZone: (CultivationZoneId) -> Unit,
    onTravelRegion: (RegionInfo, Int) -> Unit,
    onInspectRegion: (RegionInfo) -> Unit
) {
    val palette = WuxiaTheme.colors
    val feedback = rememberWuxiaFeedback()
    val ap = character.expansion.actionPoints
    val hasRedAp = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
    val zones = character.expansion.zoneProgress.sortedBy { it.zoneId.order }
    val unlockedZones = zones.filter { it.unlocked }
    val currentRegion = regions.find { it.id == character.location.region.name }
    val nascentUnlocked = character.cultivation.realm.allowsInterRegionTravel

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("regions_exploration_list")
    ) {
        if (currentRegion != null) {
            item(key = "current_region_card") {
                WuxiaSurfaceCard(
                    elevated = true,
                    borderColor = palette.accentGold.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("current_region_card")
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
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = null,
                                    tint = palette.accentGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) {
                                        "إقليمك الحالي: ${currentRegion.name(lang)}"
                                    } else {
                                        "Current Region: ${currentRegion.name(lang)}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.accentGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = character.location.displayName(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.positiveText
                            )
                        }
                        Text(
                            text = currentRegion.description(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "التنقل داخل مدن الإقليم متاح في أي وقت:"
                            } else {
                                "Move between cities inside your current region:"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentRegion.locations.forEachIndexed { idx, loc ->
                                val isHere = character.location.cityId == loc.id
                                val canMoveLocal = !isHere && hasRedAp && character.stats.wealth >= currentRegion.travelCost
                                WuxiaButton(
                                    onClick = {
                                        feedback.tapTick()
                                        onTravelRegion(currentRegion, idx)
                                    },
                                    text = if (isHere) {
                                        "${loc.name(lang)} ✓"
                                    } else {
                                        "${loc.name(lang)} (${formatNumber(currentRegion.travelCost, arabicNumerals)})"
                                    },
                                    variant = if (isHere) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                                    enabled = canMoveLocal,
                                    showDisabledSeal = !isHere && !canMoveLocal,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("local_city_${currentRegion.id}_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "random_explore_banner") {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = palette.accentGold.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "الاستكشاف العشوائي والمناطق السرية"
                        } else {
                            "Random Exploration & Secret Zones"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "استكشف المناطق السرية لجمع الموارد النادرة، مواجهة الوحوش، وصقل جذرك الروحي."
                        } else {
                            "Explore secret cultivation zones to gather rare herbs, confront beasts, and refine your spiritual root."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    WuxiaButton(
                        onClick = {
                            feedback.tapTick()
                            val pick = unlockedZones.randomOrNull()?.zoneId ?: CultivationZoneId.CHI_FOREST
                            onExploreZone(pick)
                        },
                        text = if (lang == AppLanguage.ARABIC) {
                            "استكشاف عشوائي الآن (١ نقطة حمراء)"
                        } else {
                            "Random Exploration Now (1 Red AP)"
                        },
                        icon = Icons.Default.Shuffle,
                        enabled = hasRedAp && unlockedZones.isNotEmpty(),
                        showDisabledSeal = !(hasRedAp && unlockedZones.isNotEmpty()),
                        variant = WuxiaButtonVariant.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("random_explore_button")
                    )
                }
            }
        }

        items(zones, key = { "zone_${it.zoneId.name}" }) { zp ->
            val zone = zp.zoneId
            val name = when (lang) {
                AppLanguage.ARABIC -> zone.labelAr
                AppLanguage.ENGLISH -> zone.labelEn
                AppLanguage.CHINESE -> zone.labelZh
            }
            val desc = if (lang == AppLanguage.ARABIC) zone.descAr else zone.descEn
            val progStr = formatNumber(zp.explorationProgress, arabicNumerals)
            val resourceIds = when (zone) {
                CultivationZoneId.CHI_FOREST -> listOf("res_stone_sprout_seed", "res_submountain_spring_drop", "res_earth_heart_grain", "res_last_leaf_dew")
                CultivationZoneId.GHOST_VALLEY -> listOf("res_midnight_lily_petal", "res_sunken_moon_drop", "res_twin_tomb_seed", "res_closed_door_dust")
                CultivationZoneId.FLAME_MOUNTAINS -> listOf("res_first_furnace_ember", "res_unrisen_sun_ash", "res_dark_heart_flame", "res_violet_cloud_core")
                CultivationZoneId.VOID_SEA -> listOf("res_placeless_pebble", "res_folded_distance_thread", "res_pre_element_shard", "res_unformed_sea_drop")
            }
            val enemiesHint = when (zone) {
                CultivationZoneId.CHI_FOREST -> if (lang == AppLanguage.ARABIC) "وحوش وأعداء: خنزير الوادي الجبلي، كشاف قطاع الطرق" else "Foes: Ravine Boar, Bandit Scout"
                CultivationZoneId.GHOST_VALLEY -> if (lang == AppLanguage.ARABIC) "وحوش وأعداء: شبح وادي الأشباح، وحش الروح، مطارد الكهوف" else "Foes: Ghost Wraith, Spirit Beast"
                CultivationZoneId.FLAME_MOUNTAINS -> if (lang == AppLanguage.ARABIC) "وحوش وأعداء: حارس جبل اللهب، منافس طائفة محترق" else "Foes: Flame Guardian, Sect Rival"
                CultivationZoneId.VOID_SEA -> if (lang == AppLanguage.ARABIC) "وحوش وأعداء: وحش بحر الفراغ، قاتل الظل" else "Foes: Void Leviathan, Shadow Assassin"
            }
            val canExplore = zp.unlocked && hasRedAp

            WuxiaSurfaceCard(
                elevated = zp.unlocked,
                borderColor = when {
                    zp.completed -> palette.positiveText.copy(alpha = 0.65f)
                    zp.unlocked -> palette.accentGold.copy(alpha = 0.55f)
                    else -> palette.hairline
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (zp.unlocked) 1f else 0.52f)
                    .testTag("zone_card_${zone.name.lowercase()}")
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (zp.unlocked) Icons.Default.Explore else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (zp.unlocked) palette.accentGold else palette.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${formatNumber(zone.order, arabicNumerals)}. $name",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (zp.unlocked) palette.textPrimary else palette.textTertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = when {
                                zp.completed -> if (lang == AppLanguage.ARABIC) "مكتملة" else "Completed"
                                zp.unlocked -> "$progStr%"
                                else -> if (lang == AppLanguage.ARABIC) "مغلقة" else "Locked"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                zp.completed -> palette.positiveText
                                zp.unlocked -> palette.accentGold
                                else -> palette.textTertiary
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        resourceIds.forEach { rid ->
                            val rSpec = BirthAndPhysiqueCatalog.resourcesById[rid]
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.5.dp, palette.positiveText.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = rSpec?.name(lang) ?: rid,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.positiveText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = enemiesHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.dangerText
                    )

                    LinearProgressIndicator(
                        progress = { (zp.explorationProgress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (zp.completed) palette.positiveText else palette.accentGold,
                        trackColor = palette.surface
                    )

                    WuxiaButton(
                        onClick = {
                            feedback.tapTick()
                            onExploreZone(zone)
                        },
                        text = if (zp.unlocked) {
                            when (lang) {
                                AppLanguage.ARABIC -> "استكشاف المنطقة (١ نقطة حمراء)"
                                AppLanguage.ENGLISH -> "Explore Zone (1 Red AP)"
                                AppLanguage.CHINESE -> "探索秘境 (1探索点)"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "مغلق — أتمّ ما قبله"
                                AppLanguage.ENGLISH -> "Locked — Complete Prior"
                                AppLanguage.CHINESE -> "未解锁"
                            }
                        },
                        enabled = canExplore,
                        showDisabledSeal = !canExplore,
                        variant = if (canExplore && !zp.completed) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("explore_zone_${zone.name.lowercase()}")
                    )
                }
            }
        }

        item(key = "inter_region_travel_header") {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = (if (nascentUnlocked) palette.positiveText else palette.dangerText).copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "السفر بين الأقاليم والقارات الخارجية"
                        } else {
                            "Inter-Region & Outer Continent Travel"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (nascentUnlocked) {
                            if (lang == AppLanguage.ARABIC) {
                                "رتبة الروح الوليدة مفتوحة! يمكنك الآن الطيران والسفر عبر جميع الأقاليم والقارات."
                            } else {
                                "Nascent Soul unlocked! You can now soar across regions and distant outer continents."
                            }
                        } else {
                            if (lang == AppLanguage.ARABIC) {
                                "مقفل: يتطلب الوصول إلى رتبة الروح الوليدة (الرتبة ٤) لمغادرة إقليمك الحالي."
                            } else {
                                "Locked: Requires Nascent Soul (Realm 4) before traveling beyond your home region."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (nascentUnlocked) palette.positiveText else palette.dangerText
                    )
                }
            }
        }

        val activeIds = RegionId.activeRegions.map { it.name }.toSet()
        items(regions.filter { it.id in activeIds }, key = { "reg_${it.id}" }) { reg ->
            val isCurrent = reg.id == character.location.region.name
            val realmMet = character.cultivation.realm.order >= reg.requiredRealmOrder
            val unlocked = isCurrent || (nascentUnlocked && realmMet)
            val isSelected = isWideTwoPane && (inspectedItem as? InspectedItem.Region)?.info?.id == reg.id
            val regionEnum = runCatching { RegionId.valueOf(reg.id) }.getOrNull()
            val reqRealmLabel = Realm.entries.firstOrNull { it.order == reg.requiredRealmOrder }?.let { r ->
                when (lang) {
                    AppLanguage.ARABIC -> r.labelAr
                    AppLanguage.ENGLISH -> r.labelEn
                    AppLanguage.CHINESE -> r.labelZh
                }
            } ?: "${formatNumber(reg.requiredRealmOrder, arabicNumerals)}"

            WuxiaSurfaceCard(
                elevated = unlocked || isSelected,
                borderColor = when {
                    isSelected -> palette.accentGold
                    isCurrent -> palette.positiveText.copy(alpha = 0.65f)
                    unlocked -> palette.accentGold.copy(alpha = 0.35f)
                    else -> palette.hairline
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (unlocked) 1f else 0.72f)
                    .clickable {
                        feedback.tapTick()
                        onInspectRegion(reg)
                    }
                    .testTag("region_item_${reg.id}")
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.Explore else Icons.Default.Lock,
                                contentDescription = null,
                                tint = when {
                                    isCurrent -> palette.positiveText
                                    unlocked -> palette.accentGold
                                    else -> palette.dangerText
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = reg.name(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (regionEnum?.isOuterContinent == true) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.ARABIC) "قارة خارجية" else "Outer Continent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = reg.description(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "الخطورة ${formatNumber(reg.dangerLevel, arabicNumerals)}/10 · الرسوم ${formatNumber(reg.travelCost, arabicNumerals)} فضة"
                            } else {
                                "Danger ${formatNumber(reg.dangerLevel, arabicNumerals)}/10 · Fee ${formatNumber(reg.travelCost, arabicNumerals)} Silver"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary
                        )
                        Text(
                            text = when {
                                isCurrent -> if (lang == AppLanguage.ARABIC) "موقعك الحالي" else "Here"
                                !nascentUnlocked -> if (lang == AppLanguage.ARABIC) "يتطلب الروح الوليدة" else "Requires Nascent Soul"
                                !realmMet -> if (lang == AppLanguage.ARABIC) "يتطلب: $reqRealmLabel" else "Req: $reqRealmLabel"
                                else -> if (lang == AppLanguage.ARABIC) "مفتوح للسفر ◄" else "Travel Open ►"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isCurrent || unlocked -> palette.positiveText
                                else -> palette.dangerText
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

