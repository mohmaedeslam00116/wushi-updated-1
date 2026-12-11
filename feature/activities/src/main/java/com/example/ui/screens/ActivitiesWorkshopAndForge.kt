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

private sealed interface InspectedItem {
    data class Activity(val info: ActivityInfo) : InspectedItem
    data class Region(val info: RegionInfo) : InspectedItem
    data class Sect(val info: SectInfo) : InspectedItem
    data class Technique(val info: TechniqueInfo) : InspectedItem
}

private enum class ActivitiesChipSelection {
    ALL_ACTIVITIES,
    REGIONS_EXPLORATION,
    ALCHEMY,
    AUCTION_FORGE,
    TOURNAMENTS,
    MANUALS,
    INJURIES_WORLD
}

private enum class ActivitiesQuickModal {
    CRIME,
    SECTS,
    OPPORTUNITIES_REALMS
}

internal fun AlchemyWorkshopSection(
    character: Character,
    alchemyEngine: AlchemyEngine,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onBrewPill: (String) -> Unit,
    onConsumePill: (String) -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val herbCount = character.inventory.filter { it.id == "herb_spirit" }.sumOf { it.quantity }
    val ownedPills = character.inventory.filter { it.type == "pill" && it.quantity > 0 }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("alchemy_workshop_list")
    ) {
        item(key = "alchemy_header_card") {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = palette.accentGold.copy(alpha = 0.50f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AlchemyCauldronVectorIcon(tint = palette.accentGold, flameTint = CinnabarPrimary, size = 34.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) "فرن الخيمياء وصناعة الحبوب" else "Alchemy Cauldron & Pill Refining",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "خبرة الخيمياء ${formatNumber(character.expansion.alchemyMasteryXp, arabicNumerals)} · الاستيعاب ${formatNumber(character.cultivation.comprehension, arabicNumerals)} · أعشاب روحية ${formatNumber(herbCount, arabicNumerals)}"
                            } else {
                                "Mastery XP ${character.expansion.alchemyMasteryXp} · Comp ${character.cultivation.comprehension} · Spirit Herbs $herbCount"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        if (character.expansion.pendingBreakthroughPillBonus > 0) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "مكافأة حبوب نشطة للاختراق القادم: +${formatNumber(character.expansion.pendingBreakthroughPillBonus, arabicNumerals)}%"
                                } else {
                                    "Active Breakthrough Pill Bonus: +${character.expansion.pendingBreakthroughPillBonus}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.positive,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (ownedPills.isNotEmpty()) {
            item(key = "owned_pills_header") {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "حقيبة الحبوب الجاهزة (${formatNumber(ownedPills.sumOf { it.quantity }, arabicNumerals)})" else "Your Pill Pouch",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accentGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(ownedPills, key = { "owned_${it.id}" }) { item ->
                val (_, quality) = AlchemyEngine.parsePillIdAndQuality(item.id)
                val qTint = when (quality) {
                    PillQuality.PERFECT -> palette.accentGold
                    PillQuality.PURE -> semantic.positive
                    PillQuality.NORMAL -> palette.textSecondary
                    PillQuality.IMPURE -> palette.warningText
                }
                WuxiaSurfaceCard(
                    elevated = false,
                    borderColor = qTint.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${item.displayName(lang)} ×${formatNumber(item.quantity, arabicNumerals)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "${quality.labelAr} · قوة التأثير ${quality.potencyMult}x"
                                    AppLanguage.ENGLISH -> "${quality.labelEn} · ${quality.potencyMult}x Potency"
                                    AppLanguage.CHINESE -> "${quality.labelZh} · ${quality.potencyMult}x"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = qTint
                            )
                        }
                        WuxiaButton(
                            onClick = { onConsumePill(item.id) },
                            text = if (lang == AppLanguage.ARABIC) "تناول" else "Consume",
                            variant = WuxiaButtonVariant.Primary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("consume_pill_${item.id}")
                        )
                    }
                }
            }
        }

        item(key = "recipes_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "وصفات التقطير وصقل الحبوب" else "Elixir Recipes",
                style = MaterialTheme.typography.titleSmall,
                color = palette.accentGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(AlchemyEngine.recipes, key = { it.id }) { recipe ->
            val forecast = alchemyEngine.calculateBrewForecast(character, recipe)
            val successPct = (forecast.successChance * 100).toInt()
            val highPct = (forecast.highGradeChance * 100).toInt()
            val burnPct = (forecast.burnRisk * 100).toInt()

            WuxiaSurfaceCard(
                elevated = forecast.canBrew,
                borderColor = if (forecast.canBrew) palette.accentGold.copy(alpha = 0.55f) else palette.hairline,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.alpha(if (forecast.canBrew) 1f else 0.72f)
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
                        Text(
                            text = recipe.name(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (forecast.hasSilver) palette.accentGold.copy(alpha = 0.14f) else palette.dangerText.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "${formatNumber(recipe.silverCost, arabicNumerals)} فضة"
                                } else {
                                    "${recipe.silverCost} Silver"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (forecast.hasSilver) palette.accentGold else palette.dangerText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = recipe.desc(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = recipe.effect(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.positive,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "نجاح $successPct%" else "Success $successPct%",
                            tint = semantic.positive
                        )
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "نقاء عالٍ $highPct%" else "High-Grade $highPct%",
                            tint = palette.accentGold
                        )
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "احتراق $burnPct%" else "Burn $burnPct%",
                            tint = palette.dangerText
                        )
                        CompactMetaPill(
                            text = (if (lang == AppLanguage.ARABIC) forecast.matchingReagentLabelAr else forecast.matchingReagentLabelEn)
                                ?: "",
                            tint = if (forecast.hasReagent) semantic.positive else palette.dangerText
                        )
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "استيعاب ${recipe.minComprehension}+" else "Comp ${recipe.minComprehension}+",
                            tint = if (forecast.meetsComprehension) palette.textSecondary else palette.dangerText
                        )
                    }

                    WuxiaButton(
                        onClick = { onBrewPill(recipe.id) },
                        text = if (lang == AppLanguage.ARABIC) "صهر وتقطير الحبة" else "Refine Pill",
                        variant = WuxiaButtonVariant.Primary,
                        enabled = forecast.canBrew,
                        showDisabledSeal = !forecast.canBrew,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("brew_pill_${recipe.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuctionAndForgeSection(
    character: Character,
    worldSimulationEngine: WorldSimulationEngine,
    birthDestinyEngine: BirthDestinyEngine,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onPlaceAuctionBid: (String, Long) -> Unit,
    onTemperEquipment: (Boolean, Boolean) -> Unit,
    onBindWeaponToRoot: () -> Unit,
    onBuyEquipment: (String) -> Unit,
    onCraftSpecialRoot: (String) -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val eq = character.equipment
    val populatedWorld = remember(character.expansion.worldState.auctionLots, character.expansion.actionPoints.currentDay) {
        worldSimulationEngine.ensureAuctionLotsPopulated(character).expansion.worldState
    }
    val lots = populatedWorld.auctionLots
    val hasRoot = birthDestinyEngine.hasSpiritualRoot(character)
    val root = birthDestinyEngine.effectiveRootProfile(character)
    val primaryRootEl = root.elements.firstOrNull()

    val weaponCost = 35L + eq.weaponTemperLevel * 20L
    val armorCost = 35L + eq.armorTemperLevel * 20L
    val stones = character.expansion.spiritStones
    val weaponModText = String.format(Locale.US, "%.2fx", eq.effectiveWeaponModifier())
    val armorModText = String.format(Locale.US, "%.2fx", eq.effectiveArmorModifier())

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("auction_forge_list")
    ) {
        item(key = "special_roots_forge") {
            SpecialResourcesAndCraftingCard(
                character = character,
                onCraftSpecialRoot = onCraftSpecialRoot
            )
        }
        item(key = "forge_section_header") {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = palette.accentGold.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForgeAnvilVectorIcon(tint = palette.accentGold, sparkTint = CinnabarPrimary, size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "حدادة الصقل والربط الروحي" else "Artifact Forge & Root Binding",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "الفضة ${formatNumber(character.stats.wealth, arabicNumerals)} · الأحجار الروحية ${formatNumber(stones, arabicNumerals)}"
                                } else {
                                    "${character.stats.wealth} Silver · $stones Spirit Stones"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    CloudDivider()

                    // Weapon Forging & Root Binding Card
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "السلاح: ${eq.weaponName(lang)} (+${formatNumber(eq.weaponTemperLevel, arabicNumerals)})"
                                } else {
                                    "Weapon: ${eq.weaponName(lang)} (+${eq.weaponTemperLevel})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetaPill(text = weaponModText, tint = palette.accentGold)
                        }
                        val boundEl = eq.weaponElement
                        if (boundEl != null) {
                            CompactMetaPill(
                                text = if (lang == AppLanguage.ARABIC) "عنصر مدمج: ${boundEl.labelAr}" else "Bound: ${boundEl.labelEn}",
                                tint = elementColor(boundEl)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canTemperW = eq.weaponTemperLevel < 10 && character.stats.wealth >= weaponCost
                            WuxiaButton(
                                onClick = { onTemperEquipment(false, false) },
                                text = if (lang == AppLanguage.ARABIC) "صقل +١ ($weaponCost فضة)" else "Temper +1 ($weaponCost)",
                                variant = WuxiaButtonVariant.Primary,
                                enabled = canTemperW,
                                showDisabledSeal = !canTemperW,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("forge_temper_weapon")
                            )
                            val canTemperWStone = eq.weaponTemperLevel < 10 && character.stats.wealth >= weaponCost && stones >= 1L
                            WuxiaButton(
                                onClick = { onTemperEquipment(false, true) },
                                text = if (lang == AppLanguage.ARABIC) "+٢ (١ حجر)" else "+2 (1 Stone)",
                                variant = WuxiaButtonVariant.Secondary,
                                enabled = canTemperWStone,
                                showDisabledSeal = !canTemperWStone,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("forge_temper_weapon_stone")
                            )
                        }
                        val alreadyBoundToMain = boundEl != null && boundEl == primaryRootEl
                        val canBind = hasRoot && primaryRootEl != null && !alreadyBoundToMain && character.stats.wealth >= 60L && stones >= 1L
                        WuxiaButton(
                            onClick = onBindWeaponToRoot,
                            text = when {
                                !hasRoot || primaryRootEl == null ->
                                    if (lang == AppLanguage.ARABIC) "الربط يتطلب جذراً روحياً مفتوحاً" else "Requires Spiritual Root"
                                alreadyBoundToMain ->
                                    if (lang == AppLanguage.ARABIC) "متناغم مع جذرك (${primaryRootEl.labelAr})" else "Bound to ${primaryRootEl.labelEn}"
                                else ->
                                    if (lang == AppLanguage.ARABIC) "ربط السلاح بعنصر ${primaryRootEl.labelAr} (٦٠ فضة + ١ حجر)" else "Bind ${primaryRootEl.labelEn} (60 Silver + 1 Stone)"
                            },
                            variant = WuxiaButtonVariant.Secondary,
                            enabled = canBind,
                            showDisabledSeal = !canBind && !alreadyBoundToMain,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("forge_bind_weapon_root")
                        )
                    }

                    CloudDivider()

                    // Armor Forging Card
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) {
                                    "الدرع: ${eq.armorName(lang)} (+${formatNumber(eq.armorTemperLevel, arabicNumerals)})"
                                } else {
                                    "Armor: ${eq.armorName(lang)} (+${eq.armorTemperLevel})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetaPill(text = armorModText, tint = semantic.positive)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canTemperA = eq.armorTemperLevel < 10 && character.stats.wealth >= armorCost
                            WuxiaButton(
                                onClick = { onTemperEquipment(true, false) },
                                text = if (lang == AppLanguage.ARABIC) "صقل +١ ($armorCost فضة)" else "Temper +1 ($armorCost)",
                                variant = WuxiaButtonVariant.Primary,
                                enabled = canTemperA,
                                showDisabledSeal = !canTemperA,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("forge_temper_armor")
                            )
                            val canTemperAStone = eq.armorTemperLevel < 10 && character.stats.wealth >= armorCost && stones >= 1L
                            WuxiaButton(
                                onClick = { onTemperEquipment(true, true) },
                                text = if (lang == AppLanguage.ARABIC) "+٢ (١ حجر)" else "+2 (1 Stone)",
                                variant = WuxiaButtonVariant.Secondary,
                                enabled = canTemperAStone,
                                showDisabledSeal = !canTemperAStone,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("forge_temper_armor_stone")
                            )
                        }
                    }
                }
            }
        }

        item(key = "regional_armory_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "ترسانة الأقاليم والأسلحة والدروع" else "Regional Armory — Weapons & Armor",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) {
                            "أسلحة ودروع إقليمية متنوعة تتطلب رتبة مناسبة (خصم إضافي في موطن الصنع)"
                        } else {
                            "Diverse regional weapons & armor gated by realm (save Spirit Stones in native regions)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        items(EquipmentCatalog.allEquipment, key = { "eq_${it.id}" }) { spec ->
            val currentName = if (spec.slot == EquipmentSlot.WEAPON) eq.weaponName(lang) else eq.armorName(lang)
            val isEquipped = currentName == spec.name(lang)
            val realmOk = character.cultivation.realm.order >= spec.minRealmOrder
            val silverOk = character.stats.wealth >= spec.silverCost
            val stoneOk = stones >= spec.spiritStoneCost
            val canBuy = !isEquipped && realmOk && silverOk && stoneOk
            val qualityLabel = when (lang) {
                AppLanguage.ARABIC -> spec.quality.labelAr
                AppLanguage.ENGLISH -> spec.quality.labelEn
                AppLanguage.CHINESE -> spec.quality.labelZh
            }
            val regionLabel = spec.preferredRegion?.let { r ->
                when (lang) {
                    AppLanguage.ARABIC -> r.labelAr
                    AppLanguage.ENGLISH -> r.labelEn
                    AppLanguage.CHINESE -> r.labelZh
                }
            }
            val reqRealmName = Realm.entries.firstOrNull { it.order == spec.minRealmOrder }?.let { r ->
                when (lang) {
                    AppLanguage.ARABIC -> r.labelAr
                    AppLanguage.ENGLISH -> r.labelEn
                    AppLanguage.CHINESE -> r.labelZh
                }
            } ?: spec.minRealmOrder.toString()

            WuxiaSurfaceCard(
                elevated = isEquipped || realmOk,
                borderColor = when {
                    isEquipped -> palette.positiveText.copy(alpha = 0.7f)
                    realmOk -> palette.accentGold.copy(alpha = 0.45f)
                    else -> palette.hairline
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (realmOk || isEquipped) 1f else 0.75f)
                    .testTag("armory_card_${spec.id}")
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
                                imageVector = if (spec.slot == EquipmentSlot.WEAPON) Icons.Default.Gavel else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (spec.slot == EquipmentSlot.WEAPON) CinnabarPrimary else palette.accentGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = spec.name(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = qualityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = spec.description(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.5.dp, palette.accentGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = if (spec.slot == EquipmentSlot.WEAPON) {
                                    if (lang == AppLanguage.ARABIC) "سلاح ×${spec.quality.modifier}" else "Weapon ×${spec.quality.modifier}"
                                } else {
                                    if (lang == AppLanguage.ARABIC) "درع ×${spec.quality.modifier}" else "Armor ×${spec.quality.modifier}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        spec.element?.let { el ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.5.dp, palette.positiveText.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> el.labelAr
                                        AppLanguage.ENGLISH -> el.labelEn
                                        AppLanguage.CHINESE -> el.labelZh
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.positiveText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        regionLabel?.let { rLbl ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.elevated,
                                border = BorderStroke(0.5.dp, palette.hairline)
                            ) {
                                Text(
                                    text = rLbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.elevated,
                            border = BorderStroke(0.5.dp, (if (realmOk) palette.positiveText else palette.dangerText).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ARABIC) "رتبة $reqRealmName+" else "$reqRealmName+",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (realmOk) palette.positiveText else palette.dangerText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val priceText = buildString {
                        append(formatNumber(spec.silverCost, arabicNumerals))
                        append(if (lang == AppLanguage.ARABIC) " فضة" else " Silver")
                        if (spec.spiritStoneCost > 0) {
                            append(" + ")
                            append(formatNumber(spec.spiritStoneCost, arabicNumerals))
                            append(if (lang == AppLanguage.ARABIC) " حجر روحي" else " Stones")
                        }
                    }

                    WuxiaButton(
                        onClick = { onBuyEquipment(spec.id) },
                        text = when {
                            isEquipped -> if (lang == AppLanguage.ARABIC) "مجهز حالياً ✓" else "Currently Equipped ✓"
                            !realmOk -> if (lang == AppLanguage.ARABIC) "مقفل — يتطلب $reqRealmName" else "Locked — Req $reqRealmName"
                            else -> if (lang == AppLanguage.ARABIC) "شراء وتجهيز ($priceText)" else "Buy & Equip ($priceText)"
                        },
                        variant = if (canBuy) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Secondary,
                        enabled = canBuy,
                        showDisabledSeal = !isEquipped && !canBuy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("buy_equipment_${spec.id}")
                    )
                }
            }
        }

        item(key = "auction_house_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                AuctionHammerVectorIcon(tint = palette.accentGold, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "دار المزادات الكبرى" else "Grand Auction House",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "زايد ضد المنافسين أو اشترِ فوراً قبل انتهاء الجلسة" else "Outbid rival cultivators or buy out seasonal treasures",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        items(lots, key = { it.id }) { lot ->
            val minNextBid = if (lot.isPlayerWinning || lot.highestBidderName != null) {
                lot.currentBidSilver + 15L
            } else {
                lot.startingBidSilver
            }
            val escrowRefund = if (lot.isPlayerWinning) lot.currentBidSilver else 0L
            val additionalBidCost = minNextBid - escrowRefund
            val additionalBuyoutCost = lot.buyoutSilver - escrowRefund
            val canBid = !lot.settled && !lot.isPlayerWinning && character.stats.wealth >= additionalBidCost && minNextBid < lot.buyoutSilver
            val canBuyout = !lot.settled && character.stats.wealth >= additionalBuyoutCost

            val catLabel = when (lot.category) {
                AuctionCategory.MANUAL_FRAGMENT -> if (lang == AppLanguage.ARABIC) "شظية مخطوطة" else "Fragment"
                AuctionCategory.RARE_HERB -> if (lang == AppLanguage.ARABIC) "مورد نادر" else "Rare Reagent"
                AuctionCategory.ELIXIR -> if (lang == AppLanguage.ARABIC) "إكسير روحي" else "Elixir"
                AuctionCategory.ARTIFACT -> if (lang == AppLanguage.ARABIC) "سلاح مصقول" else "Artifact"
            }

            WuxiaSurfaceCard(
                elevated = !lot.settled,
                borderColor = when {
                    lot.settled && lot.isPlayerWinning -> semantic.positive.copy(alpha = 0.6f)
                    lot.isPlayerWinning -> palette.accentGold.copy(alpha = 0.7f)
                    else -> palette.hairline
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.alpha(if (lot.settled) 0.65f else 1f)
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
                        Text(
                            text = if (lang == AppLanguage.ARABIC) lot.titleAr else lot.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetaPill(text = catLabel, tint = palette.accentGold)
                    }
                    Text(
                        text = if (lang == AppLanguage.ARABIC) lot.descAr else lot.descEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "السعر الحالي: ${formatNumber(lot.currentBidSilver, arabicNumerals)} فضة" else "Current: ${lot.currentBidSilver}",
                            tint = palette.accentGold
                        )
                        CompactMetaPill(
                            text = if (lang == AppLanguage.ARABIC) "متبقي ${formatNumber(lot.remainingDays, arabicNumerals)} أيام" else "${lot.remainingDays}d left",
                            tint = palette.textSecondary
                        )
                        if (lot.highestBidderName != null) {
                            CompactMetaPill(
                                text = if (lot.isPlayerWinning) {
                                    if (lang == AppLanguage.ARABIC) "أنت المتصدر" else "You Lead"
                                } else {
                                    if (lang == AppLanguage.ARABIC) "المتصدر: ${lot.highestBidderName}" else "Lead: ${lot.highestBidderName}"
                                },
                                tint = if (lot.isPlayerWinning) semantic.positive else palette.warningText
                            )
                        }
                    }

                    if (!lot.settled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WuxiaButton(
                                onClick = { onPlaceAuctionBid(lot.id, minNextBid) },
                                text = if (lot.isPlayerWinning) {
                                    if (lang == AppLanguage.ARABIC) "متصدر ($minNextBid)" else "Leading"
                                } else {
                                    if (lang == AppLanguage.ARABIC) "مزايدة (${formatNumber(minNextBid, arabicNumerals)})" else "Bid ($minNextBid)"
                                },
                                variant = WuxiaButtonVariant.Secondary,
                                enabled = canBid,
                                showDisabledSeal = !canBid && !lot.isPlayerWinning,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("auction_bid_${lot.id}")
                            )
                            WuxiaButton(
                                onClick = { onPlaceAuctionBid(lot.id, lot.buyoutSilver) },
                                text = if (lang == AppLanguage.ARABIC) "فوري (${formatNumber(lot.buyoutSilver, arabicNumerals)})" else "Buyout (${lot.buyoutSilver})",
                                variant = WuxiaButtonVariant.Primary,
                                enabled = canBuyout,
                                showDisabledSeal = !canBuyout,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("auction_buyout_${lot.id}")
                            )
                        }
                    } else {
                        Text(
                            text = if (lot.isPlayerWinning) {
                                if (lang == AppLanguage.ARABIC) "تم الفوز بالمعروض وإضافته لممتلكاتك." else "Won & claimed!"
                            } else {
                                if (lang == AppLanguage.ARABIC) "انتهى المزاد." else "Auction settled."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lot.isPlayerWinning) semantic.positive else palette.textTertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactMetaPill(
    text: String,
    tint: Color
) {
    val palette = WuxiaTheme.colors
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
