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

internal fun compactActivityCost(
    act: ActivityInfo,
    arabicNumerals: Boolean,
    lang: AppLanguage
): Pair<ImageVector, String> {
    val apTag = when (act.category.uppercase()) {
        "COMBAT", "ADVENTURE", "CRIME" -> if (lang == AppLanguage.ARABIC) "أحمر" else "Red"
        "SOCIAL" -> if (lang == AppLanguage.ARABIC) "أزرق" else "Blue"
        else -> if (lang == AppLanguage.ARABIC) "أخضر" else "Green"
    }
    return when {
        act.wealthCost > 0L -> Icons.Default.MonetizationOn to "$apTag · ${formatNumber(act.wealthCost, arabicNumerals)}"
        act.qiCost > 0 -> Icons.Default.Bolt to "$apTag · ${formatNumber(act.qiCost, arabicNumerals)}"
        else -> {
            val yrUnit = when (lang) {
                AppLanguage.ARABIC -> "س"
                AppLanguage.ENGLISH -> "y"
                AppLanguage.CHINESE -> "年"
            }
            Icons.Default.Schedule to "$apTag · ${formatNumber(act.yearsCost, arabicNumerals)}$yrUnit"
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InspectedItemDetails(
    item: InspectedItem,
    character: Character,
    favoriteIds: Set<String>,
    favDesc: String,
    onToggleFavorite: (String) -> Unit,
    onExecuteActivity: (ActivityInfo) -> Unit,
    onTravelRegion: (RegionInfo, Int) -> Unit,
    onJoinSect: (SectInfo) -> Unit,
    onLearnTechnique: (TechniqueInfo) -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val ap = character.expansion.actionPoints

    when (item) {
        is InspectedItem.Activity -> {
            ActivityInspectorContent(
                character = character,
                act = item.info,
                isFavorite = item.info.id in favoriteIds,
                favDesc = favDesc,
                onToggleFavorite = { onToggleFavorite(item.info.id) },
                onExecute = { onExecuteActivity(item.info) }
            )
        }

        is InspectedItem.Region -> {
            val reg = item.info
            val hasRed = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
            val isSameRegion = reg.id == character.location.region.name
            val nascentUnlocked = isSameRegion || character.cultivation.realm.allowsInterRegionTravel
            val realmMet = character.cultivation.realm.order >= reg.requiredRealmOrder
            val reqRealmLabel = Realm.entries.firstOrNull { it.order == reg.requiredRealmOrder }?.let { r ->
                when (lang) {
                    AppLanguage.ARABIC -> r.labelAr
                    AppLanguage.ENGLISH -> r.labelEn
                    AppLanguage.CHINESE -> r.labelZh
                }
            } ?: "${formatNumber(reg.requiredRealmOrder, arabicNumerals)}"

            Text(
                text = reg.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "الخطورة ${formatNumber(reg.dangerLevel, arabicNumerals)}/10 · يتطلب: $reqRealmLabel"
                    AppLanguage.ENGLISH -> "Danger ${formatNumber(reg.dangerLevel, arabicNumerals)}/10 · Req: $reqRealmLabel"
                    AppLanguage.CHINESE -> "危险度 ${formatNumber(reg.dangerLevel, arabicNumerals)}/10 · 境界要求: $reqRealmLabel"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.dangerText
            )
            Text(reg.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            if (!nascentUnlocked) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "السفر خارج إقليمك مقفل حتى الوصول لرتبة الروح الوليدة (الرتبة ٤)."
                    } else {
                        "Inter-region travel unlocks at Nascent Soul (Realm 4)."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.dangerText,
                    fontWeight = FontWeight.Bold
                )
            } else if (!realmMet) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "رتبتك الحالية أقل من متطلب هذا الإقليم ($reqRealmLabel)."
                    } else {
                        "Your current realm is below this region's requirement ($reqRealmLabel)."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.dangerText,
                    fontWeight = FontWeight.Bold
                )
            }
            CloudDivider()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reg.locations.forEachIndexed { cIdx, loc ->
                    val canTravel = hasRed && character.stats.wealth >= reg.travelCost && (isSameRegion || (nascentUnlocked && realmMet))
                    WuxiaButton(
                        onClick = { onTravelRegion(reg, cIdx) },
                        text = "${loc.name(lang)} (${formatNumber(reg.travelCost, arabicNumerals)})",
                        variant = WuxiaButtonVariant.Secondary,
                        enabled = canTravel,
                        showDisabledSeal = !canTravel,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        is InspectedItem.Sect -> {
            val sect = item.info
            val isMember = character.sectId == sect.id
            val blockedByBounty = character.bounty >= 200L && sect.isRighteousSect()
            val eligible = !isMember &&
                !blockedByBounty &&
                character.currentAge >= sect.minAge &&
                character.stats.reputation >= sect.minReputation &&
                (!sect.femaleOnly || character.gender.name == "FEMALE")
            Text(
                text = sect.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "الراتب: ${formatNumber(sect.stipend, arabicNumerals)}/سنة"
                    AppLanguage.ENGLISH -> "Stipend: ${formatNumber(sect.stipend, arabicNumerals)}/yr"
                    AppLanguage.CHINESE -> "俸禄：${formatNumber(sect.stipend, arabicNumerals)}/年"
                },
                style = MaterialTheme.typography.labelLarge,
                color = palette.positiveText
            )
            Text(sect.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            val reqText = when (lang) {
                AppLanguage.ARABIC -> "أدنى عمر ${formatNumber(sect.minAge, arabicNumerals)} · أدنى سمعة ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · للنساء فقط" else ""}"
                AppLanguage.ENGLISH -> "Min Age ${formatNumber(sect.minAge, arabicNumerals)} · Min Rep ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · Female Only" else ""}"
                AppLanguage.CHINESE -> "最低年龄 ${formatNumber(sect.minAge, arabicNumerals)} · 最低声望 ${formatNumber(sect.minReputation, arabicNumerals)}${if (sect.femaleOnly) " · 仅限女性" else ""}"
            }
            Text(reqText, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
            if (blockedByBounty && !isMember) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) {
                        "مرفوض بسبب المطاردة (${formatNumber(character.bounty, arabicNumerals)} فضة): سوّ سجلّك من قائمة الجريمة أو انضم لطائفة غير صالحة."
                    } else {
                        "Rejected due to Wanted bounty (${character.bounty} Silver). Clear your bounty in Crime first."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.dangerText
                )
            }
            CloudDivider()
            if (isMember) {
                Text(
                    text = stringResource(R.string.sects_joined, sect.rankLabel(character.sectRankIndex, lang)),
                    color = palette.accentGold,
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                WuxiaButton(
                    onClick = { onJoinSect(sect) },
                    text = stringResource(R.string.sects_join),
                    variant = WuxiaButtonVariant.Primary,
                    enabled = eligible,
                    showDisabledSeal = !eligible,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        is InspectedItem.Technique -> {
            val tech = item.info
            val engine = remember { GameEngine() }
            val learned = character.techniques.find { it.techniqueId == tech.id }
            val blocker = engine.techniqueLearnBlocker(character, tech)
            val cost = engine.techniqueSilverCost(tech, character)
            val isSectTech = tech.style.startsWith("sect_")
            val tCatLabel = runCatching { TechniqueCategory.valueOf(tech.category) }
                .getOrNull()
                ?.let {
                    when (lang) {
                        AppLanguage.ARABIC -> it.labelAr
                        AppLanguage.ENGLISH -> it.labelEn
                        AppLanguage.CHINESE -> it.labelZh
                    }
                } ?: tech.category

            val rStyle = talentRarityStyle(tech.rarity)
            Text(
                text = tech.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = rStyle.borderColor,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "${tech.rarity.label(lang)} · $tCatLabel · هجوم ${formatNumber(tech.power, arabicNumerals)} · التشي ${formatNumber(tech.qiCost, arabicNumerals)}" +
                        (if (tech.dodgeBonus > 0.0) " · تفادٍ +${(tech.dodgeBonus * 100).toInt()}%" else "") +
                        (tech.statusEffect?.let { " · ${it.label(lang)} ${(tech.statusChance * 100).toInt()}%" } ?: "")
                    AppLanguage.ENGLISH -> "${tech.rarity.label(lang)} · $tCatLabel · Power ${formatNumber(tech.power, arabicNumerals)} · Qi ${formatNumber(tech.qiCost, arabicNumerals)}" +
                        (if (tech.dodgeBonus > 0.0) " · Dodge +${(tech.dodgeBonus * 100).toInt()}%" else "") +
                        (tech.statusEffect?.let { " · ${it.label(lang)} ${(tech.statusChance * 100).toInt()}%" } ?: "")
                    AppLanguage.CHINESE -> "${tech.rarity.label(lang)} · $tCatLabel · 威力 ${formatNumber(tech.power, arabicNumerals)} · 真气 ${formatNumber(tech.qiCost, arabicNumerals)}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Text(tech.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)

            if (!tech.buff.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.positiveText.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, palette.positiveText.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "التأثير: ${tech.buff}" else "Effect: ${tech.buff}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.positiveText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (!tech.debuff.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.warningText.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, palette.warningText.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "الأثر الجانبي: ${tech.debuff}" else "Tradeoff: ${tech.debuff}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.warningText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            CloudDivider()
            if (learned != null) {
                Text(
                    text = "${learned.masteryTier(lang)} (${formatNumber(learned.proficiency, arabicNumerals)}%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.positiveText
                )
            } else {
                val blockerLabel = when (blocker) {
                    "SECT_LOCKED" -> if (lang == AppLanguage.ARABIC) "حصرية لأعضاء الطائفة المالكة — لا تُباع في السوق" else "Exclusive to owning sect"
                    "SECT_RANK_LOCKED" -> if (lang == AppLanguage.ARABIC) "تتطلب الترقية لرتبة أعلى داخل طائفتك" else "Requires higher sect rank"
                    "NO_ROOT" -> if (lang == AppLanguage.ARABIC) "تتطلب وجود جذر روحي" else "Requires a Spiritual Root"
                    "MERIDIAN_CLOSED" -> if (lang == AppLanguage.ARABIC) "افتح خطوط طولك أولاً" else "Open meridians first"
                    "MERIDIAN_HARMONIOUS" -> if (lang == AppLanguage.ARABIC) "تتطلب خطوط الطول المتناغمة (المرحلة ٣)" else "Requires Harmonious Meridians (Stage 3)"
                    "STATS" -> if (lang == AppLanguage.ARABIC) "تتطلب تشي ${tech.minQi}+ وذكاء ${tech.minSmarts}+" else "Requires Qi ${tech.minQi}+ & Smarts ${tech.minSmarts}+"
                    "SILVER" -> if (lang == AppLanguage.ARABIC) "تحتاج ${formatNumber(cost, arabicNumerals)} فضة" else "Needs $cost Silver"
                    else -> null
                }
                if (blockerLabel != null) {
                    Text(
                        text = blockerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.dangerText
                    )
                }
                val btnText = when {
                    blocker == "SECT_LOCKED" -> if (lang == AppLanguage.ARABIC) "مقفل — خاص بطائفة أخرى" else "Sect Exclusive"
                    isSectTech -> if (lang == AppLanguage.ARABIC) "تعلّم من أرشيف الطائفة (مجاني)" else "Learn Sect Art (Free)"
                    else -> if (lang == AppLanguage.ARABIC) "دراسة المخطوطة (${formatNumber(cost, arabicNumerals)} فضة)" else "Study Manual ($cost Silver)"
                }
                WuxiaButton(
                    onClick = { onLearnTechnique(tech) },
                    text = btnText,
                    variant = WuxiaButtonVariant.Primary,
                    enabled = blocker == null,
                    showDisabledSeal = blocker != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun ActivityInspectorContent(
    character: Character,
    act: ActivityInfo,
    isFavorite: Boolean,
    favDesc: String,
    onToggleFavorite: () -> Unit,
    onExecute: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val cd = character.activityCooldowns[act.id] ?: 0
    val canRun = isActivityAvailableWithAp(character, act)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CooldownRing(cooldownRemaining = cd, maxCooldown = act.cooldown, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = act.name(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
            val costLine = when (lang) {
                AppLanguage.ARABIC -> "${stringResource(R.string.activities_cost)}: ${formatNumber(act.yearsCost, arabicNumerals)} سنة · ${formatNumber(act.wealthCost, arabicNumerals)} فضة · ${formatNumber(act.qiCost, arabicNumerals)} تشي"
                AppLanguage.ENGLISH -> "${stringResource(R.string.activities_cost)}: ${formatNumber(act.yearsCost, arabicNumerals)} yr · ${formatNumber(act.wealthCost, arabicNumerals)} Silver · ${formatNumber(act.qiCost, arabicNumerals)} Qi"
                AppLanguage.CHINESE -> "${stringResource(R.string.activities_cost)}：${formatNumber(act.yearsCost, arabicNumerals)} 年 · ${formatNumber(act.wealthCost, arabicNumerals)} 银两 · ${formatNumber(act.qiCost, arabicNumerals)} 真气"
            }
            Text(
                text = costLine,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = favDesc,
                tint = if (isFavorite) palette.accentGold else palette.textTertiary
            )
        }
    }

    Text(act.description(lang), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)

    CloudDivider()

    ActivityRiskMeter(act = act)

    Text(
        text = when (lang) {
            AppLanguage.ARABIC -> "معاينة قبل ← بعد"
            AppLanguage.ENGLISH -> "Before → After Preview"
            AppLanguage.CHINESE -> "预期变化预览"
        },
        style = MaterialTheme.typography.labelLarge,
        color = palette.accentGold
    )
    ActivityBeforeAfterGrid(character = character, act = act)

    Text(
        text = stringResource(R.string.activities_requirements),
        style = MaterialTheme.typography.labelLarge,
        color = palette.accentGold
    )
    ActivityRequirementChecklist(character = character, act = act)

    val apNeeded = requiredApForActivity(act)
    val hasAp = hasApForActivity(character, act)
    Text(
        text = if (lang == AppLanguage.ARABIC) {
            "التكلفة اليومية المطلوبة: ${apNeeded.labelAr}"
        } else {
            "Daily AP Required: ${apNeeded.labelEn}"
        },
        style = MaterialTheme.typography.labelLarge,
        color = if (hasAp) palette.accentGold else palette.dangerText
    )

    Spacer(modifier = Modifier.height(4.dp))
    WuxiaButton(
        onClick = onExecute,
        text = stringResource(R.string.activities_execute),
        variant = WuxiaButtonVariant.Primary,
        enabled = canRun,
        showDisabledSeal = !canRun,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("execute_activity_button")
    )
}

@Composable
internal fun LivingOpportunitiesAndRealmsList(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onClaimOpportunity: (String) -> Unit,
    onEnterSecretRealm: (String) -> Unit
) {
    val palette = WuxiaTheme.colors
    val world = character.expansion.worldState
    val ap = character.expansion.actionPoints

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize().testTag("opportunities_realms_list")
    ) {
        item(key = "opps_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "الفرص الزمنية العابرة" else "Timed Opportunities",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
        }
        items(world.opportunities, key = { it.id }) { opp ->
            val hasAp = when (opp.requiredAp) {
                ActionPointType.GREEN -> ap.greenRemaining > 0
                ActionPointType.RED -> ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
                ActionPointType.BLUE -> ap.blueRemaining > 0
            }
            val canClaim = !opp.isClaimed && !opp.isMissed && hasAp
            WuxiaSurfaceCard(
                elevated = canClaim,
                borderColor = when {
                    opp.isClaimed -> palette.positiveText.copy(alpha = 0.5f)
                    opp.isMissed -> palette.dangerText.copy(alpha = 0.4f)
                    canClaim -> palette.accentGold.copy(alpha = 0.55f)
                    else -> palette.hairline
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.alpha(if (canClaim || opp.isClaimed) 1f else 0.52f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (lang == AppLanguage.ARABIC) opp.titleAr else opp.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = when {
                                opp.isClaimed -> if (lang == AppLanguage.ARABIC) "تم الاغتنام" else "Claimed"
                                opp.isMissed -> if (lang == AppLanguage.ARABIC) "فاتت (${opp.claimedByRivalName ?: ""})" else "Missed"
                                else -> if (lang == AppLanguage.ARABIC) "متبقي ${formatNumber(opp.remainingDays, arabicNumerals)} أيام" else "${opp.remainingDays}d left"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (opp.isMissed) palette.dangerText else palette.accentGold
                        )
                    }
                    Text(
                        text = if (lang == AppLanguage.ARABIC) opp.descriptionAr else opp.descriptionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) "المكافأة: ${opp.rewardSummaryAr}" else "Reward: ${opp.rewardSummaryEn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.positiveText
                    )
                    if (!opp.isClaimed && !opp.isMissed) {
                        WuxiaButton(
                            onClick = { onClaimOpportunity(opp.id) },
                            text = if (lang == AppLanguage.ARABIC) "اغتنام الفرصة (${opp.requiredAp.labelAr})" else "Claim (${opp.requiredAp.labelEn})",
                            variant = WuxiaButtonVariant.Primary,
                            enabled = canClaim,
                            showDisabledSeal = !canClaim,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("claim_opp_${opp.id}")
                        )
                    }
                }
            }
        }

        item(key = "realms_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "العوالم السرية المؤقتة" else "Limited-Time Secret Realms",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() }
            )
        }
        items(world.secretRealms, key = { it.id }) { sr ->
            val hasRed = ap.redRemaining > 0 || (ap.canSubstituteRedWithGreen && ap.greenRemaining > 0)
            val canEnter = sr.isOpen && hasRed
            WuxiaSurfaceCard(
                elevated = canEnter,
                borderColor = if (canEnter) palette.accentGold.copy(alpha = 0.55f) else palette.hairline,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.alpha(if (canEnter) 1f else 0.52f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) sr.nameAr else sr.nameEn,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.ARABIC) sr.descriptionAr else sr.descriptionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = if (sr.isOpen) {
                            if (lang == AppLanguage.ARABIC) {
                                "مفتوح لـ ${formatNumber(sr.openDaysRemaining, arabicNumerals)} أيام · المنافسون: ${sr.rivalContenders.joinToString("، ")}"
                            } else "Open ${sr.openDaysRemaining}d · Rivals: ${sr.rivalContenders.joinToString()}"
                        } else {
                            sr.closedOutcomeAr ?: if (lang == AppLanguage.ARABIC) "مغلق حالياً" else "Closed"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sr.isOpen) palette.warningText else palette.textTertiary
                    )
                    if (sr.isOpen) {
                        WuxiaButton(
                            onClick = { onEnterSecretRealm(sr.id) },
                            text = if (lang == AppLanguage.ARABIC) "دخول العالم السري (نقطة حمراء)" else "Enter Secret Realm (Red AP)",
                            variant = WuxiaButtonVariant.Primary,
                            enabled = canEnter,
                            showDisabledSeal = !canEnter,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("enter_realm_${sr.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InjuriesAndWorldMemoryList(
    character: Character,
    lang: AppLanguage,
    arabicNumerals: Boolean,
    onTreatInjury: (String) -> Unit
) {
    val palette = WuxiaTheme.colors
    val injuries = character.expansion.injuries
    val world = character.expansion.worldState

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize().testTag("injuries_world_list")
    ) {
        item(key = "inj_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "الإصابات طويلة الأمد والعواقب" else "Long-Term Injuries",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (injuries.isEmpty()) {
            item(key = "no_inj") {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "جسدك خالٍ من الإصابات المزمنة حالياً." else "No active long-term injuries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.positiveText
                )
            }
        } else {
            items(injuries, key = { it.id }) { inj ->
                val canTreat = character.stats.wealth >= inj.treatmentCost
                WuxiaSurfaceCard(
                    elevated = canTreat,
                    borderColor = palette.dangerText.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.alpha(if (canTreat) 1f else 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${inj.name(lang)} (الحدة ${formatNumber(inj.severity, arabicNumerals)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.dangerText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) {
                                "متبقي ${formatNumber(inj.remainingDays, arabicNumerals)} أيام · خصم الدقة ${inj.accuracyPenalty}% · خصم التدريب ${inj.trainingEfficiencyPenalty}%"
                            } else {
                                "${inj.remainingDays}d left · Accuracy -${inj.accuracyPenalty}% · Training -${inj.trainingEfficiencyPenalty}%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        WuxiaButton(
                            onClick = { onTreatInjury(inj.id) },
                            text = if (lang == AppLanguage.ARABIC) "علاج الإصابة (${formatNumber(inj.treatmentCost, arabicNumerals)} فضة)" else "Treat (${inj.treatmentCost} Silver)",
                            variant = WuxiaButtonVariant.Secondary,
                            enabled = canTreat,
                            showDisabledSeal = !canTreat,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("treat_injury_${inj.id}")
                        )
                    }
                }
            }
        }

        item(key = "sects_crisis_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "أحداث الطوائف المتطورة" else "Dynamic Sects Status",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() }
            )
        }
        items(world.dynamicSects, key = { it.sectId }) { ds ->
            WuxiaSurfaceCard(shape = RoundedCornerShape(10.dp), borderColor = palette.hairline) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${ds.sectId} · الأعضاء ${formatNumber(ds.memberCount, arabicNumerals)} · النفوذ ${formatNumber(ds.influence, arabicNumerals)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    ds.activeCrisisAr?.let { crisis ->
                        Text(
                            text = "أزمة جارية (${ds.crisisDaysLeft} أيام): $crisis",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warningText
                        )
                    }
                }
            }
        }

        item(key = "world_mem_header") {
            Text(
                text = if (lang == AppLanguage.ARABIC) "ذاكرة العالم الدائمة" else "Persistent World Memory",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentGold,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() }
            )
        }
        if (world.worldMemories.isEmpty()) {
            item(key = "no_wm") {
                Text(
                    text = if (lang == AppLanguage.ARABIC) "لم تُنقش آثار كبرى في ذاكرة العالم بعد." else "No permanent world memories engraved yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary
                )
            }
        } else {
            items(world.worldMemories, key = { it.id }) { wm ->
                WuxiaSurfaceCard(shape = RoundedCornerShape(10.dp), borderColor = palette.accentGold.copy(alpha = 0.35f)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${wm.heroName} (الجيل ${formatNumber(wm.generation, arabicNumerals)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentGold
                        )
                        Text(
                            text = if (lang == AppLanguage.ARABIC) wm.summaryAr else wm.summaryEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
