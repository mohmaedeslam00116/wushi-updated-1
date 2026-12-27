package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.EventChoice
import com.example.data.model.EventResult
import com.example.data.model.GameEvent
import com.example.domain.engine.EventEngine
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.LocalAutoAdvanceDefault
import com.example.ui.audio.LocalTypewriterSpeed
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.InkBase
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicNumerals
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.RicePaper
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.formatNumber
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun EventDialog(
    event: GameEvent,
    character: Character,
    eventEngine: EventEngine,
    onSelectChoice: (EventChoice) -> Unit
) {
    val palette = WuxiaTheme.colors
    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val typewriterSpeed = LocalTypewriterSpeed.current
    val autoAdvanceDefault = LocalAutoAdvanceDefault.current
    val feedback = rememberWuxiaFeedback()
    val fullDesc = event.description(lang)
    val catTint = remember(event.category) { eventCategoryTint(event.category) }
    var visibleChars by remember(event.id) { mutableIntStateOf(if (reducedMotion) fullDesc.length else 0) }
    var autoAdvance by remember(event.id, autoAdvanceDefault) { mutableStateOf(autoAdvanceDefault) }

    val unrollProgress = remember(event.id, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0.08f)
    }

    LaunchedEffect(event.id, reducedMotion) {
        if (reducedMotion) {
            unrollProgress.snapTo(1f)
            visibleChars = fullDesc.length
            return@LaunchedEffect
        }
        unrollProgress.snapTo(0.08f)
        unrollProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(WuxiaMotion.InkSpreadMs, easing = WuxiaMotion.InkSpreadEasing)
        )
    }

    LaunchedEffect(event.id, reducedMotion, typewriterSpeed) {
        if (reducedMotion) {
            visibleChars = fullDesc.length
            return@LaunchedEffect
        }
        val charDelayMs = when (typewriterSpeed) {
            1 -> 44L
            3 -> 10L
            else -> 24L
        }
        val charsPerStep = if (typewriterSpeed == 3) 4 else 2
        visibleChars = 0
        delay(200L)
        while (visibleChars < fullDesc.length) {
            delay(charDelayMs)
            visibleChars = (visibleChars + charsPerStep).coerceAtMost(fullDesc.length)
        }
    }

    LaunchedEffect(visibleChars, autoAdvance) {
        if (autoAdvance && visibleChars >= fullDesc.length && event.choices.size == 1) {
            delay(700L)
            val onlyChoice = event.choices.first()
            if (eventEngine.isChoiceAvailable(onlyChoice, character)) {
                onSelectChoice(onlyChoice)
            }
        }
    }

    WuxiaDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = palette.surface,
            modifier = Modifier
                .fillMaxSize()
                .testTag("event_full_screen")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                catTint.copy(alpha = 0.14f),
                                palette.surface,
                                palette.base
                            )
                        )
                    )
                    .systemBarsPadding()
                    .padding(12.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val maxChoicesHeight = maxHeight * 0.40f
                val showScene = maxHeight >= 460.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .drawWithContent {
                            val p = unrollProgress.value.coerceIn(0f, 1f)
                            if (p >= 0.995f) {
                                drawContent()
                            } else {
                                val half = (size.height * 0.5f) * p
                                val cy = size.height * 0.5f
                                clipRect(
                                    top = (cy - half).coerceAtLeast(0f),
                                    bottom = (cy + half).coerceAtMost(size.height)
                                ) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Event Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SealStamp(text = "緣", size = 30.dp, rotationDeg = -6f)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title(lang),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.accentGold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = event.category.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = catTint
                            )
                        }
                        FilterChip(
                            selected = autoAdvance,
                            onClick = {
                                feedback.tapTick()
                                autoAdvance = !autoAdvance
                            },
                            modifier = Modifier.testTag("event_auto_advance_chip"),
                            label = {
                                Text(
                                    text = stringResource(R.string.event_auto_advance),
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
                    }

                    // Top Scrollable Description Area (takes all remaining height)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .testTag("event_description_pane"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showScene) {
                            ProceduralEventScene(
                                category = event.category,
                                region = character.location.region
                            )
                        }

                        CloudDivider(color = catTint.copy(alpha = 0.55f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (visibleChars < fullDesc.length) {
                                        feedback.tapTick()
                                        visibleChars = fullDesc.length
                                    }
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = fullDesc.take(visibleChars),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary
                            )
                            if (visibleChars < fullDesc.length) {
                                TextButton(
                                    onClick = {
                                        feedback.tapTick()
                                        visibleChars = fullDesc.length
                                    },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("event_skip_typing_button")
                                ) {
                                    Text(stringResource(R.string.event_skip_typing), color = palette.accentGold)
                                }
                            }
                        }
                    }

                    CloudDivider(color = catTint.copy(alpha = 0.55f))

                    // Fixed Bottom Choices Area (max 40% height, scrolls independently)
                    val showChoices = visibleChars >= fullDesc.length || reducedMotion
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxChoicesHeight)
                            .verticalScroll(rememberScrollState())
                            .testTag("event_choices_pane"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        event.choices.forEachIndexed { idx, choice ->
                            AnimatedVisibility(
                                visible = showChoices,
                                enter = if (reducedMotion) {
                                    fadeIn(WuxiaMotion.fastSpec(true))
                                } else {
                                    fadeIn(tween(WuxiaMotion.NormalMs, delayMillis = idx * 80)) +
                                        slideInVertically(tween(WuxiaMotion.NormalMs, delayMillis = idx * 80)) { it / 3 }
                                }
                            ) {
                                val available = eventEngine.isChoiceAvailable(choice, character)
                                ChoiceButton(
                                    choice = choice,
                                    character = character,
                                    isAvailable = available,
                                    onSelect = { onSelectChoice(choice) },
                                    modifier = Modifier.testTag("event_choice_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventResultDialog(
    result: EventResult,
    onContinue: () -> Unit
) {
    val palette = WuxiaTheme.colors
    val semantic = WuxiaTheme.semanticColors
    val lang = LocalAppLanguage.current
    val arabicNumerals = LocalArabicNumerals.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    val shakeOffset = remember { Animatable(0f) }
    var chipsRevealed by remember(result) { mutableStateOf(reducedMotion) }

    LaunchedEffect(result, reducedMotion) {
        if (result.isSuccess) feedback.successChime() else feedback.warningCue()
        if (!result.isSuccess && !reducedMotion) {
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(45))
            }
        }
        chipsRevealed = true
    }

    fun signedValue(n: Number): String {
        val longVal = n.toLong()
        val formatted = formatNumber(kotlin.math.abs(longVal), arabicNumerals)
        return if (longVal > 0) "+$formatted" else "-$formatted"
    }

    val cons = result.applied
    val badges = buildList {
        if (cons.qi != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "تشي"
                AppLanguage.ENGLISH -> "Qi"
                AppLanguage.CHINESE -> "真气"
            }
            add("$lbl ${signedValue(cons.qi)}" to (cons.qi > 0))
        }
        if (cons.health != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "صحة"
                AppLanguage.ENGLISH -> "Health"
                AppLanguage.CHINESE -> "气血"
            }
            add("$lbl ${signedValue(cons.health)}" to (cons.health > 0))
        }
        if (cons.smarts != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "ذكاء"
                AppLanguage.ENGLISH -> "Smarts"
                AppLanguage.CHINESE -> "悟性"
            }
            add("$lbl ${signedValue(cons.smarts)}" to (cons.smarts > 0))
        }
        if (cons.reputation != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "السمعة"
                AppLanguage.ENGLISH -> "Rep"
                AppLanguage.CHINESE -> "声望"
            }
            add("$lbl ${signedValue(cons.reputation)}" to (cons.reputation > 0))
        }
        if (cons.karma != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "الكارما"
                AppLanguage.ENGLISH -> "Karma"
                AppLanguage.CHINESE -> "善恶"
            }
            add("$lbl ${signedValue(cons.karma)}" to (cons.karma > 0))
        }
        if (cons.wealth != 0L) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "فضة"
                AppLanguage.ENGLISH -> "Silver"
                AppLanguage.CHINESE -> "银两"
            }
            add("$lbl ${signedValue(cons.wealth)}" to (cons.wealth > 0))
        }
        if (cons.comprehension != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "بصيرة"
                AppLanguage.ENGLISH -> "Insight"
                AppLanguage.CHINESE -> "感悟"
            }
            add("$lbl +${formatNumber(cons.comprehension, arabicNumerals)}" to true)
        }
        if (cons.cultivationProgress != 0) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "الزراعة"
                AppLanguage.ENGLISH -> "Cultivation"
                AppLanguage.CHINESE -> "修为"
            }
            add("$lbl ${signedValue(cons.cultivationProgress)}%" to (cons.cultivationProgress > 0))
        }
        if (cons.relationshipDelta != 0) {
            val relName = cons.relationshipType ?: when (lang) {
                AppLanguage.ARABIC -> "علاقة"
                AppLanguage.ENGLISH -> "Bond"
                AppLanguage.CHINESE -> "情谊"
            }
            add("$relName ${signedValue(cons.relationshipDelta)}" to (cons.relationshipDelta > 0))
        }
        if (cons.bountyDelta != 0L) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "مكافأة"
                AppLanguage.ENGLISH -> "Bounty"
                AppLanguage.CHINESE -> "悬赏"
            }
            add("$lbl ${signedValue(cons.bountyDelta)}" to (cons.bountyDelta < 0))
        }
        if (cons.prisonYears > 0) {
            val yrs = formatNumber(cons.prisonYears, arabicNumerals)
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "سجن +$yrs سنة"
                AppLanguage.ENGLISH -> "Prison +$yrs yr"
                AppLanguage.CHINESE -> "入狱 +${yrs}年"
            }
            add(lbl to false)
        }
        if (cons.learnTechniqueId != null) {
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "تقنية: ${cons.learnTechniqueId}"
                AppLanguage.ENGLISH -> "Technique: ${cons.learnTechniqueId}"
                AppLanguage.CHINESE -> "武学：${cons.learnTechniqueId}"
            }
            add(lbl to true)
        }
        cons.addItems.forEach { itemName ->
            add("+ $itemName" to true)
        }
        cons.addFlags.forEach { flag ->
            val lbl = when (lang) {
                AppLanguage.ARABIC -> "سمة: ${flag.replace('_', ' ')}"
                AppLanguage.ENGLISH -> "Flag: ${flag.replace('_', ' ')}"
                AppLanguage.CHINESE -> "印记：${flag.replace('_', ' ')}"
            }
            add(lbl to result.isSuccess)
        }
    }

    val outcomeAccent = if (result.isSuccess) semantic.positive else palette.dangerText

    WuxiaDialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBase.copy(alpha = 0.86f))
                .systemBarsPadding()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                ScrollCard(
                    accentColor = outcomeAccent,
                    backgroundColor = palette.surface,
                    showCorners = true
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SealStamp(
                                text = if (result.isSuccess) "吉" else "劫",
                                size = 32.dp,
                                rotationDeg = -5f
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = outcomeAccent.copy(alpha = 0.18f),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.5.dp, outcomeAccent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (result.isSuccess) stringResource(R.string.event_success_badge) else stringResource(R.string.event_failure_badge),
                                    color = outcomeAccent,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = result.event.title(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.accentGold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val appliedCons = if (result.isSuccess) result.choice.successConsequences else result.choice.failureConsequences
                        // outcome(lang) covers outcomeZh for Chinese; the
                        // generated fallback only fills packs without a
                        // rich outcome in the current language.
                        val richOutcome = appliedCons.outcome(lang)
                            ?: when (lang) {
                                AppLanguage.ARABIC -> if (result.isSuccess) {
                                    "في حدث «${result.event.title(lang)}»، قررتَ أن «${result.choice.text(lang)}»؛ وقد نفّذتَ قرارك بثبات ونجحتَ في توجيه الموقف لصالحك."
                                } else {
                                    "في حدث «${result.event.title(lang)}»، حاولتَ أن «${result.choice.text(lang)}»؛ غير أن الظروف عاكستك ولم تسر الخطة كما أردت."
                                }
                                AppLanguage.ENGLISH -> if (result.isSuccess) {
                                    "During '${result.event.title(lang)}', you chose to ${result.choice.text(lang)} and carried it out decisively."
                                } else {
                                    "During '${result.event.title(lang)}', you attempted to ${result.choice.text(lang)}, but circumstances turned against you."
                                }
                                AppLanguage.CHINESE -> if (result.isSuccess) {
                                    "在「${result.event.title(lang)}」中，你选择了「${result.choice.text(lang)}」，并果断地将其付诸行动。"
                                } else {
                                    "在「${result.event.title(lang)}」中，你试图「${result.choice.text(lang)}」，但局势逆转，计划未能如愿。"
                                }
                            }
                        Text(
                            text = richOutcome,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )

                        if (badges.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CloudDivider(color = outcomeAccent.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                badges.forEachIndexed { idx, (label, positive) ->
                                    AnimatedVisibility(
                                        visible = chipsRevealed,
                                        enter = if (reducedMotion) {
                                            fadeIn(WuxiaMotion.fastSpec(true))
                                        } else {
                                            fadeIn(tween(WuxiaMotion.NormalMs, delayMillis = idx * 65)) +
                                                slideInVertically(tween(WuxiaMotion.NormalMs, delayMillis = idx * 65)) { it / 2 }
                                        }
                                    ) {
                                        AssistChip(
                                            onClick = {},
                                            label = {
                                                Text(
                                                    text = label,
                                                    color = if (positive) semantic.positive else palette.dangerText,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(containerColor = palette.elevated),
                                            border = BorderStroke(0.5.dp, palette.hairline)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        WuxiaButton(
                            onClick = onContinue,
                            text = stringResource(R.string.event_continue),
                            variant = WuxiaButtonVariant.Primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_continue_button")
                        )
                    }
                }
            }
        }
    }
}
