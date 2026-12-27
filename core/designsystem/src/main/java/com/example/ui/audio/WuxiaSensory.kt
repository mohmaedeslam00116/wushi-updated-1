package com.example.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.RegionId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections

val LocalHapticsEnabled = compositionLocalOf { true }
val LocalMasterVolume = compositionLocalOf { 0.85f }
val LocalSoundVolume = compositionLocalOf { 0.70f }
val LocalMusicVolume = compositionLocalOf { 0.45f }
val LocalTypewriterSpeed = compositionLocalOf { 2 }
val LocalAutoAdvanceDefault = compositionLocalOf { false }
val LocalRomanceIntensity = compositionLocalOf { 2 }
val LocalViolenceIntensity = compositionLocalOf { 2 }
val LocalWuxiaAudioEngine = compositionLocalOf<WuxiaAudioEngine?> { null }

enum class WuxiaSfx(@RawRes val resId: Int) {
    SEAL_STAMP(R.raw.sfx_seal_stamp),
    SCROLL_OPEN(R.raw.sfx_scroll_open),
    STAT_UP(R.raw.sfx_stat_up),
    STAT_DOWN(R.raw.sfx_stat_down),
    BREAKTHROUGH_GONG(R.raw.sfx_breakthrough_gong),
    SWORD_CLASH(R.raw.sfx_sword_clash),
    COIN(R.raw.sfx_coin),
    PAGE_TURN(R.raw.sfx_page_turn),
    DEATH_BELL(R.raw.sfx_death_bell)
}

enum class AmbientMood(@RawRes val resId: Int) {
    WIND(R.raw.amb_wind),
    BIRDS(R.raw.amb_birds),
    DESERT(R.raw.amb_desert),
    WAVES(R.raw.amb_waves),
    SNOW(R.raw.amb_snow),
    RAIN(R.raw.amb_rain);

    companion object {
        fun forRegion(region: RegionId?): AmbientMood = when (region) {
            RegionId.MOUNTAINS, RegionId.IMMORTAL_SKY_DOMINION -> WIND
            RegionId.FORESTS, RegionId.HEAVENLY_SOUTH_EXPANSE, RegionId.SOUTHERN_BORDER,
            RegionId.VERDANT_BASIN -> BIRDS
            RegionId.DESERTS, RegionId.ASHEN_WASTES -> DESERT
            RegionId.COASTS, RegionId.ABYSSAL_DEMON_SEA, RegionId.JADE_ARCHIPELAGO -> WAVES
            RegionId.COLD_LANDS, RegionId.NORTHERN_PLAINS -> SNOW
            RegionId.CENTRAL_PLAINS, RegionId.EASTERN_SPIRIT_CONTINENT, null -> RAIN
        }
    }
}

enum class WuxiaHapticPattern(
    val timings: LongArray,
    val amplitudes: IntArray,
    val fallbackType: HapticFeedbackType
) {
    TAP_TICK(longArrayOf(0L, 12L), intArrayOf(0, 70), HapticFeedbackType.TextHandleMove),
    SEAL_PRESS(longArrayOf(0L, 18L, 26L, 36L), intArrayOf(0, 140, 0, 210), HapticFeedbackType.LongPress),
    SCROLL_OPEN(longArrayOf(0L, 14L, 22L, 16L), intArrayOf(0, 85, 0, 115), HapticFeedbackType.TextHandleMove),
    STAT_UP(longArrayOf(0L, 12L, 28L, 20L), intArrayOf(0, 100, 0, 160), HapticFeedbackType.TextHandleMove),
    STAT_DOWN(longArrayOf(0L, 34L), intArrayOf(0, 180), HapticFeedbackType.LongPress),
    BREAKTHROUGH_GONG(longArrayOf(0L, 26L, 42L, 54L, 62L, 30L), intArrayOf(0, 180, 0, 240, 0, 140), HapticFeedbackType.LongPress),
    SWORD_CLASH(longArrayOf(0L, 22L, 18L, 30L), intArrayOf(0, 220, 0, 190), HapticFeedbackType.LongPress),
    COIN(longArrayOf(0L, 10L, 22L, 12L), intArrayOf(0, 110, 0, 130), HapticFeedbackType.TextHandleMove),
    PAGE_TURN(longArrayOf(0L, 8L), intArrayOf(0, 55), HapticFeedbackType.TextHandleMove),
    DEATH_BELL(longArrayOf(0L, 55L, 85L, 85L), intArrayOf(0, 210, 0, 140), HapticFeedbackType.LongPress)
}

/**
 * Pure audio state calculator exposed for unit testing & deterministic ducking/volume math.
 */
object WuxiaAudioMix {
    const val DUCK_FACTOR = 0.32f
    const val AMBIENT_RATIO = 0.55f

    fun effectiveSfxVolume(master: Float, sfx: Float): Float =
        (master.coerceIn(0f, 1f) * sfx.coerceIn(0f, 1f)).coerceIn(0f, 1f)

    fun effectiveMusicVolume(master: Float, music: Float, ducked: Boolean): Float {
        val base = master.coerceIn(0f, 1f) * music.coerceIn(0f, 1f)
        return (if (ducked) base * DUCK_FACTOR else base).coerceIn(0f, 1f)
    }

    fun effectiveAmbientVolume(master: Float, music: Float, ducked: Boolean): Float {
        return (effectiveMusicVolume(master, music, ducked) * AMBIENT_RATIO).coerceIn(0f, 1f)
    }

    @Suppress("DEPRECATION")
    fun isSystemHapticsEnabled(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        true
    } else {
        runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) != 0
        }.getOrDefault(true)
    }
}

/**
 * Coordinates SoundPool SFX (9 cues), dual-MediaPlayer regional ambient crossfading (6 moods),
 * and 3 calm guzheng/flute pentatonic loops with automatic modal ducking and lifecycle pause/resume.
 */
class WuxiaAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val bgmTracks = intArrayOf(
        R.raw.bgm_guzheng_1,
        R.raw.bgm_flute_2,
        R.raw.bgm_moonlight_3
    )

    private var soundPool: SoundPool? = null
    private val loadedSfxIds = mutableMapOf<WuxiaSfx, Int>()
    private val readySfxIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())

    private var bgmPlayer: MediaPlayer? = null
    private var bgmTrackIndex: Int = 0
    private var bgmStartJob: Job? = null

    private var ambientPlayer: MediaPlayer? = null
    private var outgoingAmbientPlayer: MediaPlayer? = null
    private var currentAmbientMood: AmbientMood? = null
    private var ambientCrossfadeJob: Job? = null

    private var masterVolume: Float = 0.85f
    private var musicVolume: Float = 0.45f
    private var sfxVolume: Float = 0.70f
    private var isDucked: Boolean = false
    private var isPausedByLifecycle: Boolean = false
    private var released: Boolean = false

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && !released) {
                    readySfxIds.add(sampleId)
                }
            }
            WuxiaSfx.entries.forEach { cue ->
                val sid = runCatching { pool.load(context, cue.resId, 1) }.getOrDefault(0)
                if (sid != 0) loadedSfxIds[cue] = sid
            }
            soundPool = pool
        }
    }

    fun updateVolumes(master: Float, music: Float, sfx: Float) {
        masterVolume = master.coerceIn(0f, 1f)
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        applyMusicAndAmbientState()
    }

    fun setDucked(ducked: Boolean) {
        if (isDucked == ducked) return
        isDucked = ducked
        applyCurrentVolumes()
    }

    fun setRegion(region: RegionId?) {
        val targetMood = AmbientMood.forRegion(region)
        if (targetMood == currentAmbientMood && ambientPlayer != null) return
        crossfadeAmbientTo(targetMood)
    }

    fun playSfx(cue: WuxiaSfx) {
        if (released) return
        val vol = WuxiaAudioMix.effectiveSfxVolume(masterVolume, sfxVolume)
        if (vol <= 0.01f) return
        val pool = soundPool ?: return
        val soundId = loadedSfxIds[cue] ?: return
        if (soundId !in readySfxIds) return
        runCatching {
            pool.play(soundId, vol, vol, 1, 0, 1.0f)
        }
    }

    fun onLifecyclePause() {
        isPausedByLifecycle = true
        runCatching { if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause() }
        runCatching { if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause() }
        runCatching { if (outgoingAmbientPlayer?.isPlaying == true) outgoingAmbientPlayer?.pause() }
    }

    fun onLifecycleResume() {
        if (released) return
        isPausedByLifecycle = false
        applyMusicAndAmbientState()
    }

    private fun applyMusicAndAmbientState() {
        if (released || isPausedByLifecycle) return
        val mVol = WuxiaAudioMix.effectiveMusicVolume(masterVolume, musicVolume, isDucked)
        if (mVol <= 0.01f) {
            runCatching { if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause() }
            runCatching { if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause() }
            return
        }
        ensureBgmStarted()
        if (currentAmbientMood == null) {
            crossfadeAmbientTo(AmbientMood.RAIN)
        } else {
            runCatching { if (ambientPlayer?.isPlaying == false) ambientPlayer?.start() }
        }
        applyCurrentVolumes()
    }

    private fun ensureBgmStarted() {
        if (bgmPlayer != null) {
            runCatching { if (bgmPlayer?.isPlaying == false) bgmPlayer?.start() }
            return
        }
        if (bgmStartJob?.isActive == true) return
        startBgmTrack(bgmTrackIndex)
    }

    private suspend fun createPreparedPlayerAsync(@RawRes resId: Int): MediaPlayer? =
        withContext(Dispatchers.IO) {
            runCatching {
                MediaPlayer.create(context, resId)?.apply {
                    setOnErrorListener { _, _, _ -> true }
                }
            }.getOrNull()
        }

    private fun startBgmTrack(index: Int) {
        if (released || isPausedByLifecycle) return
        val safeIdx = ((index % bgmTracks.size) + bgmTracks.size) % bgmTracks.size
        bgmTrackIndex = safeIdx
        bgmStartJob?.cancel()
        val old = bgmPlayer
        bgmPlayer = null
        runCatching { old?.release() }

        bgmStartJob = scope.launch {
            val mp = createPreparedPlayerAsync(bgmTracks[safeIdx]) ?: return@launch
            if (released || isPausedByLifecycle) {
                runCatching { mp.release() }
                return@launch
            }
            val vol = WuxiaAudioMix.effectiveMusicVolume(masterVolume, musicVolume, isDucked)
            runCatching {
                mp.isLooping = false
                mp.setVolume(vol, vol)
                mp.setOnCompletionListener {
                    if (!released) {
                        startBgmTrack((bgmTrackIndex + 1) % bgmTracks.size)
                    }
                }
                if (!isPausedByLifecycle && vol > 0.01f) {
                    mp.start()
                }
            }
            bgmPlayer = mp
        }
    }

    private fun crossfadeAmbientTo(mood: AmbientMood) {
        currentAmbientMood = mood
        ambientCrossfadeJob?.cancel()

        val prevOut = outgoingAmbientPlayer
        if (prevOut != null) {
            runCatching { prevOut.release() }
            outgoingAmbientPlayer = null
        }

        val previous = ambientPlayer
        outgoingAmbientPlayer = previous
        ambientPlayer = null

        ambientCrossfadeJob = scope.launch {
            val next = createPreparedPlayerAsync(mood.resId)
            if (next == null || released) {
                runCatching { next?.release() }
                runCatching { previous?.release() }
                outgoingAmbientPlayer = null
                return@launch
            }

            val targetVol = WuxiaAudioMix.effectiveAmbientVolume(masterVolume, musicVolume, isDucked)
            runCatching {
                next.isLooping = true
                next.setVolume(0f, 0f)
                if (!isPausedByLifecycle && targetVol > 0.01f) {
                    next.start()
                }
            }
            ambientPlayer = next

            val steps = 10
            val stepDelay = 65L
            for (i in 1..steps) {
                if (released) return@launch
                val t = i / steps.toFloat()
                val liveTarget = WuxiaAudioMix.effectiveAmbientVolume(masterVolume, musicVolume, isDucked)
                val inVol = liveTarget * t
                val outVol = liveTarget * (1f - t)
                runCatching { next.setVolume(inVol, inVol) }
                runCatching { outgoingAmbientPlayer?.setVolume(outVol, outVol) }
                delay(stepDelay)
            }
            runCatching {
                outgoingAmbientPlayer?.let { out ->
                    if (out.isPlaying) out.stop()
                    out.release()
                }
            }
            outgoingAmbientPlayer = null
        }
    }

    private fun applyCurrentVolumes() {
        val mVol = WuxiaAudioMix.effectiveMusicVolume(masterVolume, musicVolume, isDucked)
        val aVol = WuxiaAudioMix.effectiveAmbientVolume(masterVolume, musicVolume, isDucked)
        runCatching { bgmPlayer?.setVolume(mVol, mVol) }
        runCatching { ambientPlayer?.setVolume(aVol, aVol) }
    }

    fun release() {
        if (released) return
        released = true
        bgmStartJob?.cancel()
        ambientCrossfadeJob?.cancel()
        scope.cancel()
        runCatching { bgmPlayer?.release() }
        runCatching { ambientPlayer?.release() }
        runCatching { outgoingAmbientPlayer?.release() }
        runCatching { soundPool?.release() }
        bgmPlayer = null
        ambientPlayer = null
        outgoingAmbientPlayer = null
        soundPool = null
        loadedSfxIds.clear()
        readySfxIds.clear()
    }
}

@Composable
fun rememberWuxiaAudioEngine(): WuxiaAudioEngine {
    val context = LocalContext.current.applicationContext
    val engine = remember(context) { WuxiaAudioEngine(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, engine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> engine.onLifecycleResume()
                Lifecycle.Event.ON_PAUSE -> engine.onLifecyclePause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            engine.release()
        }
    }
    return engine
}

@Composable
fun BindWuxiaAudioHost(
    engine: WuxiaAudioEngine,
    masterVolume: Float,
    musicVolume: Float,
    soundVolume: Float,
    region: RegionId?,
    hasModalOpen: Boolean
) {
    LaunchedEffect(region) {
        engine.setRegion(region)
    }
    LaunchedEffect(masterVolume, musicVolume, soundVolume) {
        engine.updateVolumes(masterVolume, musicVolume, soundVolume)
    }
    LaunchedEffect(hasModalOpen) {
        engine.setDucked(hasModalOpen)
    }
}

@Immutable
class WuxiaFeedbackController(
    private val context: Context,
    private val haptics: HapticFeedback,
    private val hapticsEnabled: Boolean,
    private val audioEngine: WuxiaAudioEngine?
) {
    fun tapTick() {
        performHaptic(WuxiaHapticPattern.TAP_TICK)
        audioEngine?.playSfx(WuxiaSfx.PAGE_TURN)
    }

    fun sealPress() {
        performHaptic(WuxiaHapticPattern.SEAL_PRESS)
        audioEngine?.playSfx(WuxiaSfx.SEAL_STAMP)
    }

    fun scrollOpen() {
        performHaptic(WuxiaHapticPattern.SCROLL_OPEN)
        audioEngine?.playSfx(WuxiaSfx.SCROLL_OPEN)
    }

    fun statUp() {
        performHaptic(WuxiaHapticPattern.STAT_UP)
        audioEngine?.playSfx(WuxiaSfx.STAT_UP)
    }

    fun statDown() {
        performHaptic(WuxiaHapticPattern.STAT_DOWN)
        audioEngine?.playSfx(WuxiaSfx.STAT_DOWN)
    }

    fun breakthroughGong() {
        performHaptic(WuxiaHapticPattern.BREAKTHROUGH_GONG)
        audioEngine?.playSfx(WuxiaSfx.BREAKTHROUGH_GONG)
    }

    fun swordClash() {
        performHaptic(WuxiaHapticPattern.SWORD_CLASH)
        audioEngine?.playSfx(WuxiaSfx.SWORD_CLASH)
    }

    fun coin() {
        performHaptic(WuxiaHapticPattern.COIN)
        audioEngine?.playSfx(WuxiaSfx.COIN)
    }

    fun pageTurn() {
        performHaptic(WuxiaHapticPattern.PAGE_TURN)
        audioEngine?.playSfx(WuxiaSfx.PAGE_TURN)
    }

    fun deathBell() {
        performHaptic(WuxiaHapticPattern.DEATH_BELL)
        audioEngine?.playSfx(WuxiaSfx.DEATH_BELL)
    }

    fun successChime() = statUp()

    fun warningCue() = statDown()

    private fun performHaptic(pattern: WuxiaHapticPattern) {
        if (!hapticsEnabled || !WuxiaAudioMix.isSystemHapticsEnabled(context)) return
        runCatching { haptics.performHapticFeedback(pattern.fallbackType) }
        vibratePattern(pattern)
    }

    @Suppress("DEPRECATION")
    private fun vibratePattern(pattern: WuxiaHapticPattern) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                vibrator.vibrate(pattern.timings, -1)
            }
        }
    }
}

@Composable
fun rememberWuxiaFeedback(): WuxiaFeedbackController {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val audioEngine = LocalWuxiaAudioEngine.current
    return remember(context, haptics, hapticsEnabled, audioEngine) {
        WuxiaFeedbackController(
            context = context,
            haptics = haptics,
            hapticsEnabled = hapticsEnabled,
            audioEngine = audioEngine
        )
    }
}
