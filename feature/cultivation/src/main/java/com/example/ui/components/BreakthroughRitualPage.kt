package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.MeridianStage
import com.example.data.model.QiDeviationSeverity
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.Stage
import com.example.data.model.Trait
import com.example.domain.engine.BirthDestinyEngine
import com.example.domain.engine.CultivationEngine
import com.example.ui.animation.WuxiaMotion
import com.example.ui.animation.wuxiaPressFeedback
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor
import com.example.ui.theme.formatNumber
import kotlin.math.roundToInt

/**
 * Full-page Breakthrough Ritual chamber with requirements checklist, risk meter,
 * interactive resource previews (owned pills, location aura, master blessing),
 * and dramatic animated ceremony for success, failure, and Qi deviation.
 */
@Composable
fun BreakthroughRitualPage(
    character: Character,
    cultivationEngine: CultivationEngine,
    activeResult: BreakthroughResult?,
    onAttemptBreakthrough: () -> Unit,
    onDismissResult: () -> Unit,
    onTreatDeviation: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = {
        if (activeResult != null) onDismissResult() else onBack()
    })

    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()

    val c = character.cultivation
    val pillCount = character.inventory.filter { it.id == "pill_qi" }.sumOf { it.quantity }
    val hasPill = pillCount > 0
    val livingMaster = character.relationships.firstOrNull { it.type == RelationshipType.MASTER && it.isAlive }
    val requiresPill = cultivationEngine.requiresPillForNextBreakthrough(character)
    val canBreakthrough = cultivationEngine.canAttemptBreakthrough(character)
    val exactChancePct = (cultivationEngine.calculateBreakthroughChance(character) * 100).roundToInt()

    var previewPill by remember(hasPill) { mutableStateOf(hasPill) }
    var previewMaster by remember(livingMaster != null) { mutableStateOf(livingMaster != null) }
    var previewLocationAura by remember { mutableStateOf(true) }

    val basePct = ((0.56 + (c.comprehension / 360.0) + (c.bodyPurity / 450.0) +
        (if (Trait.AMBITIOUS in character.traits) 0.05 else 0.0) +
        (if (Trait.GENIUS in character.traits) 0.07 else 0.0)) * 100).roundToInt()
    val simulatedPct = (basePct +
        (if (previewPill) 14 else 0) +
        (if (previewMaster) 10 else 0)).coerceIn(25, 95)

    val locationAuraDesc = when (character.location.region) {
        RegionId.MOUNTAINS -> when (lang) {
            AppLanguage.ARABIC -> "ذروة الجبل المقدس · رنين روحي مركز"
            AppLanguage.ENGLISH -> "Sacred Mountain Qi Peak · Focused Spirit Resonance"
            AppLanguage.CHINESE -> "仙山灵脉 · 凝神聚气之地"
        }
        RegionId.FORESTS -> when (lang) {
            AppLanguage.ARABIC -> "مظلة الخيزران الضبابية · تنفس متزن"
            AppLanguage.ENGLISH -> "Misty Bamboo Canopy · Calm Breath Alignment"
            AppLanguage.CHINESE -> "翠竹林海 · 清风吐纳相宜"
        }
        RegionId.COASTS -> when (lang) {
            AppLanguage.ARABIC -> "ضباب المد الشرقي · انسجام المسارات"
            AppLanguage.ENGLISH -> "Eastern Tide Mist · Flowing Meridian Harmony"
            AppLanguage.CHINESE -> "东海潮雾 · 经脉行气如流"
        }
        RegionId.DESERTS -> when (lang) {
            AppLanguage.ARABIC -> "رمال الشمس الحارقة · إرادة يانغ مصقولة"
            AppLanguage.ENGLISH -> "Scorching Sun Sands · Yang Tempered Will"
            AppLanguage.CHINESE -> "大漠烈阳 · 阳刚淬炼心志"
        }
        RegionId.COLD_LANDS -> when (lang) {
            AppLanguage.ARABIC -> "الشمال الجليدي · صفاء وسكون نقي"
            AppLanguage.ENGLISH -> "Glacial North · Pure Stillness Concentration"
            AppLanguage.CHINESE -> "极北冰原 · 冰心净念入定"
        }
        RegionId.CENTRAL_PLAINS -> when (lang) {
            AppLanguage.ARABIC -> "السهول الوسطى · أساس فاني متوازن"
            AppLanguage.ENGLISH -> "Central Plains · Balanced Mortal Foundation"
            AppLanguage.CHINESE -> "中原沃土 · 根基稳固平和"
        }
        RegionId.EASTERN_SPIRIT_CONTINENT -> when (lang) {
            AppLanguage.ARABIC -> "قارة الروح الشرقية · عروق التنين وتشي كثيف"
            AppLanguage.ENGLISH -> "Eastern Spirit Continent · Dragon Vein Aura"
            AppLanguage.CHINESE -> "东灵大陆 · 龙脉灵气充盈"
        }
        RegionId.HEAVENLY_SOUTH_EXPANSE -> when (lang) {
            AppLanguage.ARABIC -> "الجنوب السماوي · نيران المراجل وتدفق صافي"
            AppLanguage.ENGLISH -> "Heavenly South Expanse · Furnace Vein Clarity"
            AppLanguage.CHINESE -> "天南圣域 · 地火丹脉澄澈"
        }
        RegionId.ABYSSAL_DEMON_SEA -> when (lang) {
            AppLanguage.ARABIC -> "بحر الشياطين السحيق · رنين صاعق وصقل عنيف"
            AppLanguage.ENGLISH -> "Abyssal Demon Sea · Tempestuous Star Qi"
            AppLanguage.CHINESE -> "乱星魔海 · 星海雷元激荡"
        }
        RegionId.IMMORTAL_SKY_DOMINION -> when (lang) {
            AppLanguage.ARABIC -> "قبة السماء الخالدة · هالة قوانين الداو العليا"
            AppLanguage.ENGLISH -> "Immortal Sky Dominion · Celestial Law Resonance"
            AppLanguage.CHINESE -> "九天仙域 · 仙灵道韵共鸣"
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (activeResult != null) {
            BreakthroughCeremonyOverlay(
                result = activeResult,
                reducedMotion = reducedMotion,
                onDismiss = onDismissResult
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                feedback.tapTick()
                                onBack()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("breakthrough_back")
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
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "طقس الاختراق الروحي"
                                AppLanguage.ENGLISH -> "Breakthrough Ritual Chamber"
                                AppLanguage.CHINESE -> "闭关破境仪式"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.accentGold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                }

                // Success & Risk Gauge
                item(key = "risk_gauge") {
                    val realmAura = c.realm.auraColor()
                    val chanceColor = if (exactChancePct >= 70) palette.positiveText else palette.warningText
                    WuxiaSurfaceCard(
                        elevated = true,
                        borderColor = realmAura.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CultivationOrb(
                                realm = c.realm,
                                progressPercent = c.progress,
                                qiCurrent = c.qiCurrent,
                                qiPool = c.qiPool,
                                isBreakthroughReady = canBreakthrough,
                                size = 96.dp
                            )
                            Text(
                                text = c.displayName(lang),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "فرصة النجاح: ${formatNumber(exactChancePct, arabicNumerals)}٪"
                                        AppLanguage.ENGLISH -> "Actual Success Odds: ${formatNumber(exactChancePct, arabicNumerals)}%"
                                        AppLanguage.CHINESE -> "实际破境成功率：${formatNumber(exactChancePct, arabicNumerals)}%"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = chanceColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "خطر الانحراف: ${formatNumber(100 - exactChancePct, arabicNumerals)}٪"
                                        AppLanguage.ENGLISH -> "Deviation Risk: ${formatNumber(100 - exactChancePct, arabicNumerals)}%"
                                        AppLanguage.CHINESE -> "走火风险：${formatNumber(100 - exactChancePct, arabicNumerals)}%"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.dangerText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (exactChancePct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = chanceColor,
                                trackColor = palette.dangerText.copy(alpha = 0.25f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Requirements Checklist
                item(key = "requirements") {
                    val qiRequired = (c.qiPool * 0.80).toInt()
                    val atMax = c.realm == Realm.TRIBULATION_IMMORTAL && c.stage == Stage.PEAK && c.rank >= 9
                    val hasRoot = remember(character) { BirthDestinyEngine().hasSpiritualRoot(character) }
                    val meridiansOpen = character.expansion.meridianProfile.stage.order >= MeridianStage.OPEN.order
                    val checks = buildList {
                        add(
                            hasRoot to when (lang) {
                                AppLanguage.ARABIC -> "امتلاك جذر روحي فعّال (${if (hasRoot) character.expansion.rootProfile.displayName(lang) else "بلا جذر"})"
                                AppLanguage.ENGLISH -> "Active Spiritual Root (${if (hasRoot) character.expansion.rootProfile.displayName(lang) else "None"})"
                                AppLanguage.CHINESE -> "拥有灵根"
                            }
                        )
                        add(
                            meridiansOpen to when (lang) {
                                AppLanguage.ARABIC -> "انفتاح خطوط الطول (المرحلة ٢+ · الحالي: ${character.expansion.meridianProfile.stage.labelAr})"
                                AppLanguage.ENGLISH -> "Open Meridians (Stage 2+ · Current: ${character.expansion.meridianProfile.stage.labelEn})"
                                AppLanguage.CHINESE -> "经脉初通（第2境+）"
                            }
                        )
                        add(
                            (c.progress >= 100) to when (lang) {
                                AppLanguage.ARABIC -> "تقدم الزراعة ١٠٠٪ (الحالي ${formatNumber(c.progress, arabicNumerals)}٪)"
                                AppLanguage.ENGLISH -> "Cultivation Progress ${formatNumber(100, arabicNumerals)}% (Current ${formatNumber(c.progress, arabicNumerals)}%)"
                                AppLanguage.CHINESE -> "修为进度需达 ${formatNumber(100, arabicNumerals)}%（当前 ${formatNumber(c.progress, arabicNumerals)}%）"
                            }
                        )
                        add(
                            (c.qiCurrent >= qiRequired) to when (lang) {
                                AppLanguage.ARABIC -> "احتياطي التشي ٨٠٪+ (${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(qiRequired, arabicNumerals)})"
                                AppLanguage.ENGLISH -> "Qi Pool ${formatNumber(80, arabicNumerals)}%+ (${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(qiRequired, arabicNumerals)})"
                                AppLanguage.CHINESE -> "真气充盈 ${formatNumber(80, arabicNumerals)}%+（${formatNumber(c.qiCurrent, arabicNumerals)}/${formatNumber(qiRequired, arabicNumerals)}）"
                            }
                        )
                        add(
                            (character.stats.qi >= 25) to when (lang) {
                                AppLanguage.ARABIC -> "مؤشر التشي ٢٥+ (الحالي ${formatNumber(character.stats.qi, arabicNumerals)})"
                                AppLanguage.ENGLISH -> "Qi Stat ${formatNumber(25, arabicNumerals)}+ (Current ${formatNumber(character.stats.qi, arabicNumerals)})"
                                AppLanguage.CHINESE -> "真气属性 ${formatNumber(25, arabicNumerals)}+（当前 ${formatNumber(character.stats.qi, arabicNumerals)}）"
                            }
                        )
                        add(
                            (character.currentAge >= 12) to when (lang) {
                                AppLanguage.ARABIC -> "العمر ١٢+ (الحالي ${formatNumber(character.currentAge, arabicNumerals)})"
                                AppLanguage.ENGLISH -> "Age ${formatNumber(12, arabicNumerals)}+ (Current ${formatNumber(character.currentAge, arabicNumerals)})"
                                AppLanguage.CHINESE -> "年龄需满 ${formatNumber(12, arabicNumerals)} 岁（当前 ${formatNumber(character.currentAge, arabicNumerals)}）"
                            }
                        )
                        add(
                            (c.deviation == QiDeviationSeverity.NONE) to when (lang) {
                                AppLanguage.ARABIC -> "مسارات خالية من انحراف التشي"
                                AppLanguage.ENGLISH -> "No active Qi Deviation"
                                AppLanguage.CHINESE -> "无走火入魔隐患"
                            }
                        )
                        if (requiresPill) {
                            add(
                                hasPill to when (lang) {
                                    AppLanguage.ARABIC -> "حبة تكثيف التشي مطلوبة لرتبة ٩ (${formatNumber(pillCount, arabicNumerals)} متوفرة)"
                                    AppLanguage.ENGLISH -> "Qi Condensation Pill required at Rank ${formatNumber(9, arabicNumerals)} (Owned: ${formatNumber(pillCount, arabicNumerals)})"
                                    AppLanguage.CHINESE -> "九重破大境需聚气丹 ${formatNumber(1, arabicNumerals)} 颗（拥有 ${formatNumber(pillCount, arabicNumerals)}）"
                                }
                            )
                        }
                        if (atMax) {
                            add(
                                false to when (lang) {
                                    AppLanguage.ARABIC -> "بلغتَ ذروة الخلود بالفعل"
                                    AppLanguage.ENGLISH -> "Already at Immortal Peak"
                                    AppLanguage.CHINESE -> "已至武道巅峰"
                                }
                            )
                        }
                    }

                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.activities_requirements),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.accentGold,
                                modifier = Modifier.semantics { heading() }
                            )
                            checks.forEach { (met, label) ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = if (met) palette.positiveText else palette.dangerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (met) palette.textPrimary else palette.dangerText
                                    )
                                }
                            }
                            if (c.deviation != QiDeviationSeverity.NONE) {
                                WuxiaButton(
                                    onClick = onTreatDeviation,
                                    text = stringResource(R.string.qi_deviation_treat),
                                    variant = WuxiaButtonVariant.Danger,
                                    enabled = character.stats.wealth >= 100L,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("treat_deviation_button")
                                )
                            }
                        }
                    }
                }

                // Interactive Resource Selection & Aura Preview
                item(key = "resource_preview") {
                    WuxiaSurfaceCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "معاينة موارد الطقس والبيئة"
                                        AppLanguage.ENGLISH -> "Ritual Factors & Resource Preview"
                                        AppLanguage.CHINESE -> "护法资源与天时地利预览"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.accentGold,
                                    maxLines = 2,
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { heading() }
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "محاكاة: ${formatNumber(simulatedPct, arabicNumerals)}٪"
                                        AppLanguage.ENGLISH -> "Sim: ${formatNumber(simulatedPct, arabicNumerals)}%"
                                        AppLanguage.CHINESE -> "模拟：${formatNumber(simulatedPct, arabicNumerals)}%"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.positiveText
                                )
                            }

                            ResourcePreviewRow(
                                icon = Icons.Default.Medication,
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "حبة تكثيف التشي (المملوك: ${formatNumber(pillCount, arabicNumerals)})"
                                    AppLanguage.ENGLISH -> "Qi Condensation Pill (Owned: ${formatNumber(pillCount, arabicNumerals)})"
                                    AppLanguage.CHINESE -> "聚气丹（拥有：${formatNumber(pillCount, arabicNumerals)}）"
                                },
                                subtitle = if (hasPill) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "+${formatNumber(14, arabicNumerals)}٪ فرصة نجاح (تُستهلك تلقائياً عند المحاولة)"
                                        AppLanguage.ENGLISH -> "+${formatNumber(14, arabicNumerals)}% Breakthrough Odds (Auto-consumed on attempt)"
                                        AppLanguage.CHINESE -> "成功率 +${formatNumber(14, arabicNumerals)}%（突破时自动消耗）"
                                    }
                                } else {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "غير متوفرة · اشترها من متجر الثروة (+${formatNumber(14, arabicNumerals)}٪)"
                                        AppLanguage.ENGLISH -> "Not in inventory · Purchase in Wealth shop (+${formatNumber(14, arabicNumerals)}%)"
                                        AppLanguage.CHINESE -> "行囊中暂无 · 可在财富坊市购得（+${formatNumber(14, arabicNumerals)}%）"
                                    }
                                },
                                checked = previewPill,
                                activeOwned = hasPill,
                                tag = "preview_pill_row",
                                onToggle = {
                                    feedback.tapTick()
                                    previewPill = it
                                }
                            )
                            ResourcePreviewRow(
                                icon = Icons.Default.Landscape,
                                title = character.location.displayName(lang),
                                subtitle = locationAuraDesc,
                                checked = previewLocationAura,
                                activeOwned = true,
                                tag = "preview_location_row",
                                onToggle = {
                                    feedback.tapTick()
                                    previewLocationAura = it
                                }
                            )
                            ResourcePreviewRow(
                                icon = Icons.Default.School,
                                title = livingMaster?.let {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "إرشاد المعلم: ${it.name}"
                                        AppLanguage.ENGLISH -> "Master Guidance: ${it.name}"
                                        AppLanguage.CHINESE -> "师尊护法：${it.name}"
                                    }
                                } ?: when (lang) {
                                    AppLanguage.ARABIC -> "إرشاد المعلم"
                                    AppLanguage.ENGLISH -> "Master Guidance"
                                    AppLanguage.CHINESE -> "师尊护法"
                                },
                                subtitle = if (livingMaster != null) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "هالة الحماية نشطة (+${formatNumber(10, arabicNumerals)}٪)"
                                        AppLanguage.ENGLISH -> "+${formatNumber(10, arabicNumerals)}% Guardian Aura active"
                                        AppLanguage.CHINESE -> "护法灵光已激活（+${formatNumber(10, arabicNumerals)}%）"
                                    }
                                } else {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "لا يوجد شيفو حي مرتبط (+${formatNumber(10, arabicNumerals)}٪ عند الإرشاد)"
                                        AppLanguage.ENGLISH -> "No living Shifu bonded (+${formatNumber(10, arabicNumerals)}% when guided)"
                                        AppLanguage.CHINESE -> "暂无在世师尊（有师尊护法 +${formatNumber(10, arabicNumerals)}%）"
                                    }
                                },
                                checked = previewMaster,
                                activeOwned = livingMaster != null,
                                tag = "preview_master_row",
                                onToggle = {
                                    feedback.tapTick()
                                    previewMaster = it
                                }
                            )
                        }
                    }
                }

                item(key = "breakthrough_cta") {
                    WuxiaButton(
                        onClick = onAttemptBreakthrough,
                        text = stringResource(R.string.cultivation_breakthrough),
                        icon = Icons.Default.AutoAwesome,
                        variant = WuxiaButtonVariant.Primary,
                        enabled = canBreakthrough,
                        showDisabledSeal = !canBreakthrough,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("breakthrough_button")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ResourcePreviewRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    activeOwned: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    val palette = WuxiaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val activeTint = palette.positiveText
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, if (activeOwned) activeTint.copy(alpha = 0.5f) else palette.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .wuxiaPressFeedback(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) { onToggle(!checked) }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (activeOwned) activeTint else palette.textTertiary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
            Checkbox(
                checked = checked,
                onCheckedChange = onToggle,
                colors = CheckboxDefaults.colors(checkedColor = activeTint, uncheckedColor = palette.textTertiary)
            )
        }
    }
}

@Composable
private fun BreakthroughCeremonyOverlay(
    result: BreakthroughResult,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val anim = remember(result) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(result, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(1f)
        } else {
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = tween(900, easing = WuxiaMotion.SlowEasing))
        }
    }

    val burstColor = if (result.success) palette.accentGold else palette.dangerText
    val secondaryBurst = if (result.success) result.newCultivation.realm.auraColor() else CinnabarPrimary
    val summary = when (lang) {
        AppLanguage.ARABIC -> result.summaryAr
        AppLanguage.ENGLISH -> result.summaryEn
        AppLanguage.CHINESE -> result.summaryZh
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        // Cached shockwave Canvas scaled smoothly via GPU graphicsLayer (zero per-frame allocations)
        Box(
            modifier = Modifier
                .size(280.dp)
                .clearAndSetSemantics {}
                .graphicsLayer {
                    val s = anim.value.coerceAtLeast(0.05f)
                    scaleX = s
                    scaleY = s
                    alpha = (1f - anim.value * 0.2f).coerceIn(0f, 1f)
                }
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = (size.minDimension * 0.45f).coerceAtLeast(8f)
                    val shockBrush = Brush.radialGradient(
                        colors = listOf(burstColor.copy(alpha = 0.38f), secondaryBurst.copy(alpha = 0.16f), Color.Transparent),
                        center = center,
                        radius = r
                    )
                    val ringStroke = Stroke(width = 2.5.dp.toPx())
                    val ringColor = burstColor.copy(alpha = 0.85f)
                    onDrawBehind {
                        drawCircle(brush = shockBrush, radius = r, center = center)
                        drawCircle(
                            color = ringColor,
                            radius = (r * 0.78f).coerceAtLeast(4f),
                            center = center,
                            style = ringStroke
                        )
                    }
                }
        )

        AnimatedVisibility(visible = anim.value > 0.2f, enter = fadeIn(WuxiaMotion.normalSpec(reducedMotion))) {
            WuxiaSurfaceCard(
                elevated = true,
                borderColor = burstColor.copy(alpha = 0.75f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (result.success) {
                        SealStamp(text = "破", size = 46.dp, rotationDeg = -6f)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.dangerText.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = palette.dangerText, modifier = Modifier.size(28.dp))
                        }
                    }

                    Text(
                        text = if (result.success) stringResource(R.string.cultivation_breakthrough) else stringResource(R.string.qi_deviation_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = burstColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )

                    CloudDivider(color = burstColor.copy(alpha = 0.5f))

                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = result.newCultivation.displayName(lang),
                        style = MaterialTheme.typography.titleMedium,
                        color = secondaryBurst
                    )

                    WuxiaButton(
                        onClick = onDismiss,
                        text = stringResource(R.string.event_continue),
                        variant = if (result.success) WuxiaButtonVariant.Primary else WuxiaButtonVariant.Danger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("breakthrough_ceremony_continue")
                    )
                }
            }
        }
    }
}
