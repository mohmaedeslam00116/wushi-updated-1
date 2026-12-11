package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.Realm
import com.example.ui.animation.InkSpreadReveal
import com.example.ui.animation.WuxiaMotion
import com.example.ui.audio.rememberWuxiaFeedback
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingState
import com.example.ui.components.RealmAuraPill
import com.example.ui.components.WuxiaButton
import com.example.ui.components.WuxiaButtonVariant
import com.example.ui.components.WuxiaSurfaceCard
import com.example.ui.components.decor.CloudDivider
import com.example.ui.components.decor.CornerOrnament
import com.example.ui.components.decor.InkBorder
import com.example.ui.components.decor.ScrollCard
import com.example.ui.components.decor.SealStamp
import com.example.ui.components.decor.YinYangKarmaBar
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ArabicCairoFont
import com.example.ui.theme.CinnabarDeep
import com.example.ui.theme.CinnabarGradientBrush
import com.example.ui.theme.CinnabarPrimary
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldSoftGlow
import com.example.ui.theme.HealthCinnabar
import com.example.ui.theme.InkBase
import com.example.ui.theme.InkElevated
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkWashBackground
import com.example.ui.theme.KarmaDark
import com.example.ui.theme.KarmaLight
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.QiJadeCyan
import com.example.ui.theme.ReputationGold
import com.example.ui.theme.RicePaper
import com.example.ui.theme.RicePaper55
import com.example.ui.theme.RicePaper75
import com.example.ui.theme.SmartsAmber
import com.example.ui.theme.auraColor
import kotlin.math.roundToInt

/**
 * Hidden debug StyleGuide screen unlocked via long-press on the persistent app title.
 * Showcases theme tokens, 9 realm auras, 10 typography styles (+ isolated Arabic Cairo),
 * decorative components, Yin-Yang Karma bar, and interactive WuxiaMotion demos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StyleGuideScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val lang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberWuxiaFeedback()
    var karmaSlider by remember { mutableFloatStateOf(35f) }
    var fastActive by remember { mutableStateOf(false) }
    var normalActive by remember { mutableStateOf(false) }
    var slowActive by remember { mutableStateOf(false) }
    var inkSpreadTrigger by remember { mutableIntStateOf(0) }

    InkWashBackground(modifier = modifier.testTag("style_guide_screen")) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // Header
                Surface(
                    color = InkSurface,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SealStamp(text = "印", size = 32.dp, rotationDeg = -6f)
                                Column {
                                    Text(
                                        text = "WuxiaLife StyleGuide",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = AntiqueGold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = "水墨 + 金印 · Ink-Wash Scroll & Gilded Imperial Seal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RicePaper55
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    feedback.pageTurn()
                                    onClose()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("style_guide_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = when (lang) {
                                        AppLanguage.ARABIC -> "إغلاق دليل النمط"
                                        AppLanguage.ENGLISH -> "Close StyleGuide"
                                        AppLanguage.CHINESE -> "关闭风格指南"
                                    },
                                    tint = AntiqueGold
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = GoldHairline)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Background Depth & Elevation without Shadows
                    item(key = "sg_depth") {
                        SectionHeading("1. Layered Depth & Gold Hairline (0dp Shadow)")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Elevation uses luminance stepping + 0.5dp Antique Gold hairlines (30% alpha) + 4% procedural Xuan-paper grain.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RicePaper75
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DepthSwatch("Base", "#0A0A0A", InkBase, Modifier.weight(1f))
                                    DepthSwatch("Surface", "#141210", InkSurface, Modifier.weight(1f))
                                    DepthSwatch("Elevated", "#1E1A16", InkElevated, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // 2. Primary, Accent & Text Hierarchy
                    item(key = "sg_colors") {
                        SectionHeading("2. Cinnabar, Antique Gold & Rice Paper")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CinnabarGradientBrush)
                                        .border(0.5.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "Primary Cinnabar Gradient (#B3261E → #7A0F0F)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RicePaper
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ColorChip("Antique Gold #D4AF37", AntiqueGold)
                                    ColorChip("Gold Glow #F0D57A", GoldGlow)
                                    ColorChip("Soft Glow 22%", GoldSoftGlow)
                                    ColorChip("Cinnabar #B3261E", CinnabarPrimary)
                                    ColorChip("Deep Seal #7A0F0F", CinnabarDeep)
                                }
                                CloudDivider()
                                Text("Rice Paper 100% (#EDE6D3) — Primary Ink", style = MaterialTheme.typography.bodyLarge, color = RicePaper)
                                Text("Rice Paper 75% — Secondary Chronicle Copy", style = MaterialTheme.typography.bodyMedium, color = RicePaper75)
                                Text("Rice Paper 55% — Tertiary Metadata & Captions", style = MaterialTheme.typography.labelSmall, color = RicePaper55)
                            }
                        }
                    }

                    // 3. Semantic Stat Colors & Dual-Tone Yin-Yang Karma Bar
                    item(key = "sg_stats") {
                        SectionHeading("3. Semantic Stats & Yin-Yang Karma")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ColorChip("Qi #3FB8AF", QiJadeCyan)
                                    ColorChip("Health #B3261E", HealthCinnabar)
                                    ColorChip("Smarts #E09F3E", SmartsAmber)
                                    ColorChip("Looks #9B5DE5", LooksPlum)
                                    ColorChip("Reputation #D4AF37", ReputationGold)
                                    ColorChip("Yang #F2EDE0", KarmaLight)
                                    ColorChip("Yin #1B1917", KarmaDark)
                                }
                                CloudDivider()
                                YinYangKarmaBar(karma = karmaSlider.roundToInt())
                                Slider(
                                    value = karmaSlider,
                                    onValueChange = { karmaSlider = it },
                                    valueRange = -100f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = AntiqueGold,
                                        activeTrackColor = AntiqueGold,
                                        inactiveTrackColor = InkElevated
                                    )
                                )
                            }
                        }
                    }

                    // 4. Nine Cultivation Realm Aura Colors
                    item(key = "sg_realms") {
                        SectionHeading("4. Nine Cultivation Realm Auras")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            FlowRow(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Realm.entries.forEach { realm ->
                                    val label = when (lang) {
                                        AppLanguage.ARABIC -> "${realm.order}. ${realm.labelAr}"
                                        AppLanguage.ENGLISH -> "${realm.order}. ${realm.labelEn}"
                                        AppLanguage.CHINESE -> "${realm.order}. ${realm.labelZh}"
                                    }
                                    RealmAuraPill(realm = realm, label = label)
                                }
                            }
                        }
                    }

                    // 5. All 10 Typography Styles + Arabic Cairo Isolation
                    item(key = "sg_typography") {
                        SectionHeading("5. Typography Scale (10 Styles + Cairo Isolation)")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val styles = listOf(
                                    "displayLarge (32/40)" to MaterialTheme.typography.displayLarge,
                                    "displayMedium (26/34)" to MaterialTheme.typography.displayMedium,
                                    "headlineLarge (24/32)" to MaterialTheme.typography.headlineLarge,
                                    "headlineMedium (20/28)" to MaterialTheme.typography.headlineMedium,
                                    "titleLarge (18/26)" to MaterialTheme.typography.titleLarge,
                                    "titleMedium (16/24)" to MaterialTheme.typography.titleMedium,
                                    "bodyLarge (16/25)" to MaterialTheme.typography.bodyLarge,
                                    "bodyMedium (14/21)" to MaterialTheme.typography.bodyMedium,
                                    "labelLarge (14/20)" to MaterialTheme.typography.labelLarge,
                                    "labelSmall (11/16)" to MaterialTheme.typography.labelSmall
                                )
                                styles.forEach { (name, style) ->
                                    Column {
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = RicePaper55)
                                        Text(
                                            text = "WuxiaLife · 武侠人生 1234",
                                            style = style
                                        )
                                    }
                                }
                                CloudDivider()
                                Text(
                                    text = "Arabic Cairo Verification (No Chinese fallback):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                                Text(
                                    text = "حياة وشيا — سجل الجيانغهو والختم الإمبراطوري المذهب ١٢٣٤",
                                    style = TextStyle(
                                        fontFamily = ArabicCairoFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        color = RicePaper
                                    )
                                )
                            }
                        }
                    }

                    // 6. Decorative Primitives
                    item(key = "sg_decor") {
                        SectionHeading("6. Decorative Primitives (ui/components/decor)")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            WuxiaSurfaceCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("SealStamp Variants", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        SealStamp(text = "武", size = 40.dp, rotationDeg = -6f)
                                        SealStamp(text = "印", size = 36.dp, rotationDeg = 5f)
                                        SealStamp(text = "緣", size = 36.dp, rotationDeg = -4f)
                                        SealStamp(text = "戰", size = 36.dp, rotationDeg = 7f)
                                    }

                                    Text("CloudDivider (祥云)", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                                    CloudDivider()

                                    Text("InkBorder (Custom Irregular Brush Path)", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                                    InkBorder(
                                        borderColor = AntiqueGold.copy(alpha = 0.7f),
                                        backgroundColor = InkElevated
                                    ) {
                                        Text(
                                            text = "Calligraphy stroke border with subtle hand-drawn irregularity and dry-brush feather.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RicePaper
                                        )
                                    }

                                    Text("CornerOrnament", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                                    CornerOrnament(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(InkElevated, RoundedCornerShape(6.dp))
                                            .padding(18.dp)
                                    ) {
                                        Text(
                                            text = "Gilded key-fret L-brackets reserved for hero, event, and combat panels.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RicePaper75
                                        )
                                    }
                                }
                            }

                            ScrollCard(accentColor = AntiqueGold) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "ScrollCard (Hanging Scroll Frame)",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = "Rolled gilded dowels top and bottom + CornerOrnament + 0.5dp gold hairline border.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RicePaper75
                                    )
                                }
                            }
                        }
                    }

                    // 7. Motion Spec Playground
                    item(key = "sg_motion") {
                        SectionHeading("7. WuxiaMotion Spec (ReducedMotion = $reducedMotion)")
                        Spacer(Modifier.height(8.dp))
                        WuxiaSurfaceCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MotionDemoRow(
                                    label = "Fast (${WuxiaMotion.FastMs}ms)",
                                    active = fastActive,
                                    durationMs = WuxiaMotion.FastMs,
                                    reducedMotion = reducedMotion,
                                    onToggle = { fastActive = !fastActive }
                                )
                                MotionDemoRow(
                                    label = "Normal (${WuxiaMotion.NormalMs}ms)",
                                    active = normalActive,
                                    durationMs = WuxiaMotion.NormalMs,
                                    reducedMotion = reducedMotion,
                                    onToggle = { normalActive = !normalActive }
                                )
                                MotionDemoRow(
                                    label = "Slow (${WuxiaMotion.SlowMs}ms)",
                                    active = slowActive,
                                    durationMs = WuxiaMotion.SlowMs,
                                    reducedMotion = reducedMotion,
                                    onToggle = { slowActive = !slowActive }
                                )

                                CloudDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ink Spread (${WuxiaMotion.InkSpreadMs}ms Radial Reveal)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AntiqueGold
                                    )
                                    WuxiaButton(
                                        onClick = { inkSpreadTrigger++ },
                                        text = "Replay",
                                        icon = Icons.Default.PlayArrow,
                                        variant = WuxiaButtonVariant.Primary,
                                        modifier = Modifier.testTag("style_guide_replay_ink_spread")
                                    )
                                }

                                InkSpreadReveal(triggerKey = inkSpreadTrigger) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InkElevated)
                                            .border(0.5.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .padding(14.dp)
                                    ) {
                                        Text(
                                            text = "墨韵扩散 · Radial ink-bloom reveal from center over 600ms (instant when ReducedMotion is ON).",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RicePaper
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 8. State Feedback (Loading / Empty / Error)
                    item(key = "sg_state_feedback") {
                        SectionHeading("8. State Feedback (Loading / Empty / Error)")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            WuxiaSurfaceCard {
                                LoadingState(
                                    message = "Harmonizing Dantian & Ink...",
                                    modifier = Modifier.height(170.dp)
                                )
                            }
                            WuxiaSurfaceCard {
                                EmptyState(
                                    title = "Empty Chronicle",
                                    message = "No scrolls have been inscribed here yet.",
                                    sealChar = "空",
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            WuxiaSurfaceCard {
                                ErrorState(
                                    title = "Scroll Interrupted",
                                    message = "Unable to synchronize chronicle records.",
                                    onRetry = { feedback.tapTick() },
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = AntiqueGold,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun DepthSwatch(name: String, hex: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .border(0.5.dp, GoldHairline, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = RicePaper)
        Text(hex, style = MaterialTheme.typography.labelSmall, color = RicePaper55)
    }
}

@Composable
private fun ColorChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = InkElevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, GoldHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(0.5.dp, GoldHairline, CircleShape)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = RicePaper)
        }
    }
}

@Composable
private fun MotionDemoRow(
    label: String,
    active: Boolean,
    durationMs: Int,
    reducedMotion: Boolean,
    onToggle: () -> Unit
) {
    val offsetX by animateDpAsState(
        targetValue = if (active) 90.dp else 0.dp,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = WuxiaMotion.duration(durationMs, reducedMotion),
            easing = WuxiaMotion.NormalEasing
        ),
        label = "motion_demo_$label"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = RicePaper)
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(120.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(InkElevated)
                    .border(0.5.dp, GoldHairline, RoundedCornerShape(7.dp))
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(AntiqueGold)
                )
            }
        }
        WuxiaButton(
            onClick = onToggle,
            text = if (active) "Reset" else "Play",
            variant = WuxiaButtonVariant.Secondary
        )
    }
}
