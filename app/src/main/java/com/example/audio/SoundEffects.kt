package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.example.data.SoundEffectType
import com.example.data.SoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ultra-low-latency multi-pack sound engine backed by native Android SoundPool (USAGE_GAME fast path).
 *
 * Key latency optimizations:
 * - AudioAttributes.USAGE_GAME routes through Android's FastMixer thread (minimal tap-to-sound delay)
 * - Zero leading silence + 0.4ms transient attack so audio strikes on the exact millisecond of touch
 * - Silent zero-volume warm-up pulse keeps the audio mixer ready from app launch
 * - Active pack loads first during Application.onCreate; remaining packs pre-cache in background
 * - Hardware pitch-shifting reuses cached buffers for stars, subtasks, and playback speed
 */
object SoundEffects {
    private const val SAMPLE_RATE = 44_100
    private const val CACHE_DIR_NAME = "sfx_v5"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initialized = AtomicBoolean(false)
    private val warmedUp = AtomicBoolean(false)
    private val soundIds = ConcurrentHashMap<String, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    var activePack: SoundPack = SoundPack.PLAYFUL

    @Volatile
    var mutedEffects: Set<String> = emptySet()

    @Volatile
    var effectPacks: Map<String, SoundPack> = emptyMap()

    fun isEffectMuted(effect: SoundEffectType): Boolean = mutedEffects.contains(effect.key)

    fun packFor(effect: SoundEffectType): SoundPack = effectPacks[effect.key] ?: activePack

    @Volatile
    private var lastMicroTapMs: Long = 0L

    @Volatile
    private var pendingSplash: Boolean = false

    private fun allowMicroTap(minGapMs: Long = 18L): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastMicroTapMs < minGapMs) return false
        lastMicroTapMs = now
        return true
    }

    private fun clipKey(pack: SoundPack, name: String): String = "${pack.key}_$name"

    fun init(context: Context, initialPack: SoundPack = activePack) {
        activePack = initialPack
        if (!initialized.compareAndSet(false, true)) return
        val appCtx = context.applicationContext

        val pool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()

        pool.setOnLoadCompleteListener { sp, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
                // Warm up the FastMixer once silently so even the very first tap has minimal latency
                if (warmedUp.compareAndSet(false, true) && soundIds[clipKey(activePack, "tap")] == sampleId) {
                    sp.play(sampleId, 0f, 0f, 0, 0, 1.0f)
                }
                if (pendingSplash && soundIds[clipKey(packFor(SoundEffectType.SPLASH), "splash")] == sampleId && !isMuted && !isEffectMuted(SoundEffectType.SPLASH)) {
                    pendingSplash = false
                    sp.play(sampleId, 0.88f, 0.88f, 2, 0, 1.0f)
                }
            }
        }
        soundPool = pool

        scope.launch {
            runCatching {
                val dir = File(appCtx.cacheDir, CACHE_DIR_NAME)
                if (!dir.exists()) dir.mkdirs()
                appCtx.cacheDir.listFiles()?.forEach { f ->
                    if (f.isDirectory && f.name.startsWith("sfx_") && f.name != CACHE_DIR_NAME) {
                        f.deleteRecursively()
                    }
                }

                // Load active pack FIRST for instant splash + taps
                loadPack(pool, dir, activePack)

                // Pre-cache remaining packs silently so switching/previewing in Settings is 0ms instant
                SoundPack.entries.filter { it != activePack }.forEach { pack ->
                    loadPack(pool, dir, pack)
                }
            }
        }
    }

    private fun loadPack(pool: SoundPool, dir: File, pack: SoundPack) {
        loadClip(pool, dir, pack, "splash") { buildSplash(pack) }
        loadClip(pool, dir, pack, "tap") { buildTap(pack) }
        loadClip(pool, dir, pack, "tab") { buildTab(pack) }
        loadClip(pool, dir, pack, "day") { buildDay(pack) }
        loadClip(pool, dir, pack, "sheet") { buildSheet(pack) }
        loadClip(pool, dir, pack, "splash_dot") { buildSplashDot(pack) }
        loadClip(pool, dir, pack, "theme_dark") { buildTheme(pack, isDark = true) }
        loadClip(pool, dir, pack, "theme_light") { buildTheme(pack, isDark = false) }
        loadClip(pool, dir, pack, "color") { buildColor(pack) }
        loadClip(pool, dir, pack, "star_base") { buildStarBase(pack) }
        loadClip(pool, dir, pack, "subtask_base") { buildSubtaskBase(pack) }
        loadClip(pool, dir, pack, "complete") { buildComplete(pack) }
        loadClip(pool, dir, pack, "undo") { buildUndo(pack) }
        loadClip(pool, dir, pack, "mode") { buildMode(pack) }
        loadClip(pool, dir, pack, "save") { buildSave(pack) }
        loadClip(pool, dir, pack, "delete") { buildDelete(pack) }
        loadClip(pool, dir, pack, "pomo_start") { buildPomoStart(pack) }
        loadClip(pool, dir, pack, "pomo_pause") { buildPomoPause(pack) }
        loadClip(pool, dir, pack, "pomo_reset") { buildPomoReset(pack) }
        loadClip(pool, dir, pack, "quiz_ok") { buildQuizCorrect(pack) }
        loadClip(pool, dir, pack, "quiz_no") { buildQuizWrong(pack) }
        loadClip(pool, dir, pack, "flip") { buildFlip(pack) }
        loadClip(pool, dir, pack, "seek_fwd") { buildSeek(pack, forward = true) }
        loadClip(pool, dir, pack, "seek_back") { buildSeek(pack, forward = false) }
        loadClip(pool, dir, pack, "split_add") { buildSplitAdd(pack) }
    }

    private fun loadClip(pool: SoundPool, dir: File, pack: SoundPack, name: String, gen: () -> ShortArray) {
        val key = clipKey(pack, name)
        val file = File(dir, "$key.wav")
        if (!file.exists() || file.length() <= 44L) {
            writeWav(file, gen())
        }
        val id = pool.load(file.absolutePath, 1)
        if (id > 0) soundIds[key] = id
    }

    private fun play(
        name: String,
        volume: Float = 0.76f,
        rate: Float = 1.0f,
        priority: Int = 1,
        muted: Boolean = isMuted,
        pack: SoundPack = activePack,
        effect: SoundEffectType? = null
    ) {
        val effMuted = muted || (effect != null && mutedEffects.contains(effect.key))
        if (effMuted) return
        val effPack = if (effect != null) (effectPacks[effect.key] ?: pack) else pack
        val sp = soundPool ?: return
        val id = soundIds[clipKey(effPack, name)] ?: return
        if (!loadedIds.contains(id)) return
        val v = volume.coerceIn(0f, 1f)
        val r = rate.coerceIn(0.5f, 2.0f)
        sp.play(id, v, v, priority, 0, r)
    }

    // ===== Public Instant Triggers =====

    /** Plays the chosen pack's signature preview chime immediately (for Settings picker). */
    fun previewPack(pack: SoundPack) {
        play("complete", volume = 0.85f, priority = 2, muted = false, pack = pack, effect = null)
    }

    /** Plays a single effect using a specific pack regardless of mute state (for Settings per-effect preview). */
    fun previewEffect(effect: SoundEffectType, pack: SoundPack) {
        play(effect.previewClip, volume = 0.84f, priority = 2, muted = false, pack = pack, effect = null)
    }

    fun playSplashStartup(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.SPLASH)) return
        val sp = soundPool
        val id = soundIds[clipKey(packFor(SoundEffectType.SPLASH), "splash")]
        if (sp != null && id != null && loadedIds.contains(id)) {
            sp.play(id, 0.88f, 0.88f, 2, 0, 1.0f)
        } else {
            pendingSplash = true
        }
    }

    fun playSplashDotSoft(muted: Boolean = isMuted) {
        play("splash_dot", volume = 0.58f, muted = muted, effect = SoundEffectType.SPLASH)
    }

    fun playTap(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.TAP) || !allowMicroTap(18L)) return
        play("tap", volume = 0.62f, muted = muted, effect = SoundEffectType.TAP)
    }

    fun playTabSwitch(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.TAB) || !allowMicroTap(24L)) return
        play("tab", volume = 0.64f, muted = muted, effect = SoundEffectType.TAB)
    }

    fun playDaySwitch(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.DAY) || !allowMicroTap(22L)) return
        play("day", volume = 0.60f, muted = muted, effect = SoundEffectType.DAY)
    }

    fun playSheetOpen(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.SHEET) || !allowMicroTap(28L)) return
        play("sheet", volume = 0.56f, muted = muted, effect = SoundEffectType.SHEET)
    }

    fun playThemeToggle(isDark: Boolean, muted: Boolean = isMuted) {
        play(if (isDark) "theme_dark" else "theme_light", volume = 0.72f, muted = muted, effect = SoundEffectType.THEME)
    }

    fun playColorSelect(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.THEME) || !allowMicroTap(22L)) return
        play("color", volume = 0.66f, muted = muted, effect = SoundEffectType.THEME)
    }

    fun playStar(rating: Int, muted: Boolean = isMuted) {
        val rates = floatArrayOf(1.00f, 1.122f, 1.260f, 1.498f, 1.682f)
        val r = rates[(rating - 1).coerceIn(0, rates.lastIndex)]
        play("star_base", volume = 0.72f, rate = r, muted = muted, effect = SoundEffectType.STAR)
    }

    fun playSubtask(stepIndex: Int, muted: Boolean = isMuted) {
        val rates = floatArrayOf(1.00f, 1.260f, 1.498f, 1.782f)
        val r = rates[stepIndex.coerceIn(0, rates.lastIndex)]
        play("subtask_base", volume = 0.74f, rate = r, muted = muted, effect = SoundEffectType.SUBTASK)
    }

    fun playComplete(muted: Boolean = isMuted) {
        play("complete", volume = 0.86f, priority = 2, muted = muted, effect = SoundEffectType.COMPLETE)
    }

    fun playUndo(muted: Boolean = isMuted) {
        play("undo", volume = 0.60f, muted = muted, effect = SoundEffectType.UNDO)
    }

    fun playModeSwitch(muted: Boolean = isMuted) {
        play("mode", volume = 0.68f, muted = muted, effect = SoundEffectType.MODE)
    }

    fun playSave(muted: Boolean = isMuted) {
        play("save", volume = 0.68f, muted = muted, effect = SoundEffectType.SAVE)
    }

    fun playDelete(muted: Boolean = isMuted) {
        play("delete", volume = 0.58f, muted = muted, effect = SoundEffectType.DELETE)
    }

    fun playPomoStart(muted: Boolean = isMuted) {
        play("pomo_start", volume = 0.78f, priority = 2, muted = muted, effect = SoundEffectType.POMO)
    }

    fun playPomoPause(muted: Boolean = isMuted) {
        play("pomo_pause", volume = 0.62f, muted = muted, effect = SoundEffectType.POMO)
    }

    fun playPomoReset(muted: Boolean = isMuted) {
        play("pomo_reset", volume = 0.62f, muted = muted, effect = SoundEffectType.POMO)
    }

    fun playQuizCorrect(muted: Boolean = isMuted) {
        play("quiz_ok", volume = 0.80f, priority = 2, muted = muted, effect = SoundEffectType.QUIZ)
    }

    fun playQuizWrong(muted: Boolean = isMuted) {
        play("quiz_no", volume = 0.66f, muted = muted, effect = SoundEffectType.QUIZ)
    }

    fun playCardFlip(muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.QUIZ) || !allowMicroTap(24L)) return
        play("flip", volume = 0.56f, muted = muted, effect = SoundEffectType.QUIZ)
    }

    fun playSpeedChange(speed: Double, muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.VIDEO) || !allowMicroTap(24L)) return
        val r = (0.78 + (speed.coerceIn(0.5, 2.5) - 0.5) * 0.34).toFloat()
        play("tap", volume = 0.54f, rate = r, muted = muted, effect = SoundEffectType.VIDEO)
    }

    fun playSeek(forward: Boolean, muted: Boolean = isMuted) {
        if (muted || isEffectMuted(SoundEffectType.VIDEO) || !allowMicroTap(22L)) return
        play(if (forward) "seek_fwd" else "seek_back", volume = 0.52f, muted = muted, effect = SoundEffectType.VIDEO)
    }

    fun playSplitAdd(muted: Boolean = isMuted) {
        play("split_add", volume = 0.70f, muted = muted, effect = SoundEffectType.VIDEO)
    }

    // ===== 4 Distinct Sound Pack Recipes =====

    private fun buildSplash(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(
            listOf(
                Tone(261.63, 0.00, 0.58, 0.24, decay = 4.2, h2 = 0.24, lpHz = 1400.0),
                Tone(523.25, 0.00, 0.44, 0.36, decay = 5.0, h2 = 0.30, h3 = 0.12, lpHz = 5400.0),
                Tone(659.25, 0.08, 0.48, 0.34, decay = 4.8, h2 = 0.26, h3 = 0.10, lpHz = 5800.0),
                Tone(783.99, 0.16, 0.54, 0.34, decay = 4.4, h2 = 0.22, h3 = 0.08, lpHz = 6200.0),
                Tone(1046.50, 0.25, 0.80, 0.38, decay = 3.2, h2 = 0.18, h3 = 0.06, detune = 3.0, lpHz = 6800.0),
                Tone(1174.66, 0.34, 0.68, 0.15, decay = 3.8, h2 = 0.08, lpHz = 6600.0)
            ),
            echoWet = 0.22, peak = 0.80
        )
        SoundPack.CLASSIC_ACOUSTIC -> render(
            listOf(
                // Exact signature of the previous acoustic wood & glass pack
                Tone(174.61, 0.00, 1.25, 0.24, attack = 0.08, decay = 2.0, h2 = 0.18, lpHz = 380.0),
                Tone(261.63, 0.06, 1.15, 0.16, attack = 0.06, decay = 2.3, h2 = 0.14, lpHz = 540.0),
                Tone(349.23, 0.00, 0.95, 0.24, attack = 0.003, decay = 3.4, h2 = 0.26, h3 = 0.06, noise = 0.04, lpHz = 1850.0),
                Tone(523.25, 0.18, 1.05, 0.28, attack = 0.003, decay = 3.0, h2 = 0.22, h3 = 0.07, detune = 1.8, noise = 0.045, lpHz = 2400.0),
                Tone(783.99, 0.36, 1.15, 0.22, attack = 0.004, decay = 2.8, h2 = 0.14, h3 = 0.03, detune = 2.2, noise = 0.03, lpHz = 2800.0)
            ),
            echoWet = 0.30, peak = 0.72
        )
        SoundPack.PIANO_MINIMAL -> render(
            listOf(
                Tone(261.63, 0.00, 0.95, 0.32, attack = 0.002, decay = 2.8, h2 = 0.34, h3 = 0.12, lpHz = 2200.0),
                Tone(329.63, 0.06, 0.88, 0.26, attack = 0.002, decay = 3.0, h2 = 0.28, h3 = 0.08, lpHz = 2400.0),
                Tone(392.00, 0.12, 0.92, 0.28, attack = 0.002, decay = 2.9, h2 = 0.24, lpHz = 2600.0),
                Tone(493.88, 0.20, 1.00, 0.26, attack = 0.002, decay = 2.6, h2 = 0.18, lpHz = 2900.0),
                Tone(523.25, 0.28, 1.10, 0.30, attack = 0.002, decay = 2.4, h2 = 0.16, detune = 1.5, lpHz = 3100.0)
            ),
            echoWet = 0.24, peak = 0.76
        )
        SoundPack.RETRO_ARCADE -> render(
            listOf(
                Tone(523.25, 0.00, 0.09, 0.34, wave = Wave.TRI, decay = 4.0, lpHz = 4800.0),
                Tone(659.25, 0.07, 0.09, 0.34, wave = Wave.TRI, decay = 4.0, lpHz = 5200.0),
                Tone(783.99, 0.14, 0.09, 0.34, wave = Wave.TRI, decay = 4.0, lpHz = 5600.0),
                Tone(1046.50, 0.21, 0.36, 0.38, wave = Wave.SQUARE_SOFT, decay = 3.2, lpHz = 3800.0),
                Tone(1318.51, 0.21, 0.32, 0.20, wave = Wave.TRI, decay = 3.6, lpHz = 5600.0)
            ),
            echoWet = 0.06, peak = 0.74
        )
    }

    private fun buildSplashDot(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(1318.51, 0.0, 0.16, 0.34, endFreq = 1567.98, decay = 9.0, h2 = 0.12, lpHz = 6500.0)), 0.16, 0.60)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(1046.50, 0.0, 0.36, 0.22, decay = 6.2, h2 = 0.08, noise = 0.02, lpHz = 2400.0)), 0.24, 0.52)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(1046.50, 0.0, 0.38, 0.28, decay = 4.8, h2 = 0.20, lpHz = 3000.0)), 0.20, 0.58)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(1046.50, 0.0, 0.08, 0.34, endFreq = 1567.98, wave = Wave.TRI, decay = 8.0, lpHz = 5600.0)), 0.0, 0.62)
    }

    private fun buildTap(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(460.0, 0.0, 0.038, 0.50, endFreq = 820.0, decay = 11.0, h2 = 0.12, lpHz = 4600.0)), 0.0, 0.66)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(320.0, 0.0, 0.034, 0.44, endFreq = 145.0, decay = 17.0, h2 = 0.10, noise = 0.18, lpHz = 1050.0)), 0.0, 0.58)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(523.25, 0.0, 0.085, 0.40, decay = 10.0, h2 = 0.24, lpHz = 2400.0)), 0.04, 0.58)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(680.0, 0.0, 0.036, 0.42, endFreq = 920.0, wave = Wave.TRI, decay = 12.0, lpHz = 4800.0)), 0.0, 0.62)
    }

    private fun buildTab(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(
            listOf(
                Tone(500.0, 0.0, 0.056, 0.42, endFreq = 660.0, decay = 9.5, h2 = 0.20, lpHz = 3800.0),
                Tone(783.99, 0.012, 0.075, 0.16, decay = 10.5, lpHz = 4800.0)
            ), 0.04, 0.64
        )
        SoundPack.CLASSIC_ACOUSTIC -> render(
            listOf(
                Tone(250.0, 0.0, 0.040, 0.42, endFreq = 120.0, decay = 15.0, h2 = 0.12, noise = 0.14, lpHz = 900.0),
                Tone(523.25, 0.010, 0.085, 0.14, decay = 11.0, lpHz = 1400.0)
            ), 0.08, 0.58
        )
        SoundPack.PIANO_MINIMAL -> render(
            listOf(
                Tone(392.00, 0.0, 0.13, 0.34, decay = 7.8, h2 = 0.26, lpHz = 2200.0),
                Tone(523.25, 0.025, 0.16, 0.22, decay = 7.2, h2 = 0.18, lpHz = 2600.0)
            ), 0.10, 0.58
        )
        SoundPack.RETRO_ARCADE -> render(
            listOf(
                Tone(523.25, 0.0, 0.045, 0.38, endFreq = 783.99, wave = Wave.TRI, decay = 9.5, lpHz = 4600.0)
            ), 0.0, 0.62
        )
    }

    private fun buildDay(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(620.0, 0.0, 0.044, 0.44, endFreq = 880.0, decay = 11.0, h2 = 0.14, lpHz = 4600.0)), 0.03, 0.60)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(390.0, 0.0, 0.042, 0.40, endFreq = 210.0, decay = 14.0, noise = 0.12, lpHz = 1150.0)), 0.05, 0.56)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(587.33, 0.0, 0.10, 0.36, decay = 9.2, h2 = 0.22, lpHz = 2500.0)), 0.05, 0.56)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(740.0, 0.0, 0.040, 0.38, endFreq = 980.0, wave = Wave.TRI, decay = 11.0, lpHz = 5000.0)), 0.0, 0.58)
    }

    private fun buildSheet(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(340.0, 0.0, 0.088, 0.38, endFreq = 600.0, decay = 6.8, h2 = 0.16, lpHz = 3400.0)), 0.10, 0.56)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(260.0, 0.0, 0.085, 0.28, endFreq = 390.0, decay = 8.5, noise = 0.08, lpHz = 980.0)), 0.12, 0.50)
        SoundPack.PIANO_MINIMAL -> render(
            listOf(
                Tone(329.63, 0.0, 0.14, 0.28, decay = 6.5, h2 = 0.22, lpHz = 2000.0),
                Tone(493.88, 0.03, 0.18, 0.24, decay = 6.0, h2 = 0.18, lpHz = 2400.0)
            ), 0.14, 0.54
        )
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(440.0, 0.0, 0.075, 0.34, endFreq = 880.0, wave = Wave.TRI, decay = 7.0, lpHz = 4600.0)), 0.0, 0.58)
    }

    private fun buildTheme(pack: SoundPack, isDark: Boolean): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> if (isDark) render(
            listOf(Tone(659.25, 0.0, 0.18, 0.34, decay = 6.0, h2 = 0.18, lpHz = 3600.0), Tone(493.88, 0.05, 0.26, 0.32, decay = 5.0, h2 = 0.16, lpHz = 3000.0), Tone(392.0, 0.10, 0.34, 0.30, decay = 4.2, h2 = 0.14, lpHz = 2600.0)), 0.16, 0.68
        ) else render(
            listOf(Tone(392.0, 0.0, 0.18, 0.32, decay = 6.0, h2 = 0.18, lpHz = 3600.0), Tone(587.33, 0.05, 0.24, 0.34, decay = 5.2, h2 = 0.18, lpHz = 4600.0), Tone(783.99, 0.10, 0.34, 0.32, decay = 4.2, h2 = 0.14, lpHz = 5600.0)), 0.16, 0.68
        )
        SoundPack.CLASSIC_ACOUSTIC -> if (isDark) render(
            listOf(Tone(523.25, 0.0, 0.22, 0.26, decay = 5.4, h2 = 0.16, lpHz = 1500.0), Tone(349.23, 0.04, 0.34, 0.28, decay = 4.2, h2 = 0.14, lpHz = 1100.0)), 0.20, 0.60
        ) else render(
            listOf(Tone(349.23, 0.0, 0.18, 0.26, decay = 5.6, h2 = 0.16, lpHz = 1600.0), Tone(523.25, 0.04, 0.30, 0.28, decay = 4.4, h2 = 0.14, lpHz = 2100.0)), 0.20, 0.60
        )
        SoundPack.PIANO_MINIMAL -> if (isDark) render(
            listOf(Tone(440.0, 0.0, 0.32, 0.30, decay = 4.2, h2 = 0.26, lpHz = 2200.0), Tone(329.63, 0.06, 0.42, 0.28, decay = 3.6, h2 = 0.22, lpHz = 1900.0)), 0.20, 0.64
        ) else render(
            listOf(Tone(329.63, 0.0, 0.28, 0.28, decay = 4.4, h2 = 0.24, lpHz = 2200.0), Tone(493.88, 0.06, 0.40, 0.30, decay = 3.8, h2 = 0.22, lpHz = 2700.0)), 0.20, 0.64
        )
        SoundPack.RETRO_ARCADE -> if (isDark) render(
            listOf(Tone(659.25, 0.0, 0.07, 0.34, wave = Wave.TRI, decay = 6.0), Tone(392.0, 0.06, 0.16, 0.36, wave = Wave.SQUARE_SOFT, decay = 5.0, lpHz = 2400.0)), 0.04, 0.66
        ) else render(
            listOf(Tone(392.0, 0.0, 0.07, 0.34, wave = Wave.TRI, decay = 6.0), Tone(783.99, 0.06, 0.16, 0.36, wave = Wave.SQUARE_SOFT, decay = 5.0, lpHz = 3600.0)), 0.04, 0.66
        )
    }

    private fun buildColor(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(783.99, 0.0, 0.16, 0.36, decay = 7.5, h2 = 0.20, lpHz = 5400.0), Tone(1174.66, 0.035, 0.24, 0.28, decay = 6.0, h2 = 0.12, lpHz = 6200.0)), 0.14, 0.64)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(659.25, 0.0, 0.20, 0.28, decay = 7.2, h2 = 0.14, noise = 0.05, lpHz = 2000.0), Tone(987.77, 0.035, 0.24, 0.20, decay = 6.8, h2 = 0.08, lpHz = 2300.0)), 0.22, 0.56)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(659.25, 0.0, 0.24, 0.32, decay = 5.6, h2 = 0.22, lpHz = 2800.0), Tone(987.77, 0.04, 0.32, 0.24, decay = 4.8, h2 = 0.16, lpHz = 3200.0)), 0.18, 0.60)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(783.99, 0.0, 0.06, 0.34, wave = Wave.TRI, decay = 7.0), Tone(1046.50, 0.05, 0.12, 0.34, wave = Wave.SQUARE_SOFT, decay = 6.0, lpHz = 3600.0)), 0.04, 0.64)
    }

    private fun buildStarBase(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(523.25, 0.0, 0.28, 0.40, decay = 5.6, h2 = 0.24, h3 = 0.08, lpHz = 5400.0), Tone(1046.50, 0.01, 0.20, 0.18, decay = 7.5, lpHz = 6000.0)), 0.12, 0.68)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(392.0, 0.0, 0.24, 0.36, decay = 6.0, h2 = 0.18, noise = 0.06, lpHz = 1900.0)), 0.18, 0.60)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(440.0, 0.0, 0.34, 0.36, decay = 4.4, h2 = 0.28, lpHz = 2600.0)), 0.18, 0.62)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(523.25, 0.0, 0.12, 0.36, endFreq = 659.25, wave = Wave.TRI, decay = 6.5, lpHz = 5000.0)), 0.02, 0.66)
    }

    private fun buildSubtaskBase(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(listOf(Tone(523.25, 0.0, 0.15, 0.42, endFreq = 587.33, decay = 7.5, h2 = 0.22, lpHz = 4800.0), Tone(1046.50, 0.015, 0.16, 0.22, decay = 8.0, lpHz = 5800.0)), 0.10, 0.68)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(392.0, 0.0, 0.17, 0.36, decay = 8.0, h2 = 0.18, noise = 0.07, lpHz = 1650.0), Tone(588.0, 0.025, 0.19, 0.16, decay = 7.5, lpHz = 1900.0)), 0.14, 0.60)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(440.0, 0.0, 0.22, 0.34, decay = 6.0, h2 = 0.26, lpHz = 2500.0), Tone(659.25, 0.025, 0.24, 0.20, decay = 5.6, h2 = 0.18, lpHz = 2800.0)), 0.14, 0.62)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(587.33, 0.0, 0.055, 0.36, wave = Wave.TRI, decay = 7.5), Tone(880.0, 0.04, 0.12, 0.36, wave = Wave.SQUARE_SOFT, decay = 6.5, lpHz = 3800.0)), 0.03, 0.66)
    }

    private fun buildComplete(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.PLAYFUL -> render(
            listOf(
                Tone(523.25, 0.00, 0.22, 0.36, decay = 5.2, h2 = 0.26, h3 = 0.08, lpHz = 5200.0),
                Tone(659.25, 0.06, 0.26, 0.36, decay = 4.8, h2 = 0.24, h3 = 0.08, lpHz = 5600.0),
                Tone(783.99, 0.12, 0.30, 0.36, decay = 4.5, h2 = 0.22, h3 = 0.08, lpHz = 6000.0),
                Tone(1046.50, 0.18, 0.56, 0.42, decay = 3.2, h2 = 0.20, h3 = 0.06, detune = 3.2, lpHz = 6800.0),
                Tone(1318.51, 0.22, 0.50, 0.22, decay = 3.6, h2 = 0.12, lpHz = 6800.0)
            ), 0.22, 0.82
        )
        SoundPack.CLASSIC_ACOUSTIC -> render(
            listOf(
                Tone(392.00, 0.00, 0.26, 0.30, decay = 5.0, h2 = 0.20, noise = 0.05, lpHz = 1700.0),
                Tone(493.88, 0.055, 0.30, 0.28, decay = 4.6, h2 = 0.18, noise = 0.04, lpHz = 1900.0),
                Tone(587.33, 0.11, 0.36, 0.30, decay = 4.2, h2 = 0.16, lpHz = 2100.0),
                Tone(783.99, 0.17, 0.54, 0.28, decay = 3.5, h2 = 0.12, detune = 1.8, lpHz = 2400.0)
            ), 0.26, 0.74
        )
        SoundPack.PIANO_MINIMAL -> render(
            listOf(
                Tone(261.63, 0.00, 0.65, 0.30, decay = 3.2, h2 = 0.30, h3 = 0.10, lpHz = 2200.0),
                Tone(329.63, 0.05, 0.62, 0.28, decay = 3.2, h2 = 0.26, lpHz = 2400.0),
                Tone(392.00, 0.10, 0.64, 0.28, decay = 3.2, h2 = 0.22, lpHz = 2600.0),
                Tone(523.25, 0.16, 0.78, 0.36, decay = 2.6, h2 = 0.20, detune = 1.6, lpHz = 3200.0),
                Tone(659.25, 0.22, 0.72, 0.24, decay = 2.8, h2 = 0.14, lpHz = 3400.0)
            ), 0.24, 0.80
        )
        SoundPack.RETRO_ARCADE -> render(
            listOf(
                Tone(523.25, 0.00, 0.075, 0.34, wave = Wave.TRI, decay = 4.2),
                Tone(659.25, 0.065, 0.075, 0.34, wave = Wave.TRI, decay = 4.2),
                Tone(783.99, 0.13, 0.075, 0.36, wave = Wave.TRI, decay = 4.2),
                Tone(1046.50, 0.195, 0.30, 0.40, wave = Wave.SQUARE_SOFT, decay = 3.2, lpHz = 4000.0),
                Tone(1567.98, 0.26, 0.28, 0.22, wave = Wave.TRI, decay = 3.8)
            ), 0.06, 0.78
        )
    }

    private fun buildUndo(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(349.23, 0.0, 0.08, 0.30, decay = 9.0, h2 = 0.14, lpHz = 1100.0), Tone(261.63, 0.035, 0.13, 0.30, decay = 7.5, h2 = 0.12, lpHz = 900.0)), 0.10, 0.56)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(520.0, 0.0, 0.09, 0.36, endFreq = 260.0, wave = Wave.TRI, decay = 7.5)), 0.02, 0.58)
        else -> render(listOf(Tone(520.0, 0.0, 0.10, 0.40, endFreq = 320.0, decay = 7.5, h2 = 0.14, lpHz = 2800.0)), 0.05, 0.58)
    }

    private fun buildMode(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(329.63, 0.0, 0.16, 0.28, decay = 6.2, h2 = 0.16, lpHz = 1400.0), Tone(493.88, 0.05, 0.24, 0.26, decay = 5.0, h2 = 0.14, lpHz = 1750.0)), 0.18, 0.58)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(392.0, 0.0, 0.18, 0.30, decay = 5.6, h2 = 0.24, lpHz = 2200.0), Tone(587.33, 0.055, 0.26, 0.30, decay = 4.8, h2 = 0.20, lpHz = 2700.0)), 0.16, 0.62)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(440.0, 0.0, 0.06, 0.34, wave = Wave.TRI, decay = 7.5), Tone(659.25, 0.05, 0.12, 0.36, wave = Wave.SQUARE_SOFT, decay = 6.0, lpHz = 3600.0)), 0.03, 0.64)
        SoundPack.PLAYFUL -> render(listOf(Tone(440.0, 0.0, 0.11, 0.36, decay = 7.5, h2 = 0.20, lpHz = 3800.0), Tone(659.25, 0.05, 0.18, 0.38, decay = 5.8, h2 = 0.20, lpHz = 4800.0)), 0.10, 0.66)
    }

    private fun buildSave(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(440.0, 0.0, 0.13, 0.28, decay = 7.5, h2 = 0.15, lpHz = 1600.0), Tone(659.25, 0.045, 0.24, 0.28, decay = 5.4, h2 = 0.12, lpHz = 2000.0)), 0.18, 0.58)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(659.25, 0.0, 0.06, 0.34, wave = Wave.TRI, decay = 7.0), Tone(987.77, 0.05, 0.14, 0.36, wave = Wave.SQUARE_SOFT, decay = 5.8, lpHz = 4000.0)), 0.03, 0.64)
        else -> render(listOf(Tone(659.25, 0.0, 0.14, 0.34, decay = 7.0, h2 = 0.18, lpHz = 4800.0), Tone(880.0, 0.05, 0.26, 0.38, decay = 5.0, h2 = 0.16, lpHz = 5600.0)), 0.14, 0.66)
    }

    private fun buildDelete(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(240.0, 0.0, 0.095, 0.42, endFreq = 115.0, decay = 9.0, noise = 0.12, lpHz = 720.0)), 0.08, 0.54)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(380.0, 0.0, 0.11, 0.38, endFreq = 120.0, wave = Wave.SQUARE_SOFT, decay = 8.0, lpHz = 1800.0)), 0.02, 0.58)
        else -> render(listOf(Tone(390.0, 0.0, 0.095, 0.44, endFreq = 160.0, decay = 8.5, h2 = 0.16, lpHz = 2200.0)), 0.04, 0.58)
    }

    private fun buildPomoStart(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(392.0, 0.0, 0.52, 0.30, decay = 3.6, h2 = 0.18, detune = 1.6, lpHz = 1450.0), Tone(587.33, 0.06, 0.60, 0.26, decay = 3.2, h2 = 0.12, detune = 1.8, lpHz = 1800.0)), 0.28, 0.68)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(392.0, 0.0, 0.46, 0.32, decay = 3.6, h2 = 0.26, lpHz = 2400.0), Tone(587.33, 0.07, 0.58, 0.34, decay = 3.2, h2 = 0.20, lpHz = 2900.0)), 0.24, 0.72)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(523.25, 0.0, 0.07, 0.34, wave = Wave.TRI), Tone(783.99, 0.06, 0.07, 0.34, wave = Wave.TRI), Tone(1046.5, 0.12, 0.22, 0.38, wave = Wave.SQUARE_SOFT, decay = 4.0, lpHz = 4000.0)), 0.04, 0.72)
        SoundPack.PLAYFUL -> render(listOf(Tone(783.99, 0.0, 0.26, 0.36, decay = 4.6, h2 = 0.22, h3 = 0.06, lpHz = 5200.0), Tone(1046.5, 0.08, 0.46, 0.40, decay = 3.6, h2 = 0.18, detune = 2.6, lpHz = 6000.0)), 0.20, 0.72)
    }

    private fun buildPomoPause(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(392.0, 0.0, 0.17, 0.28, decay = 6.2, lpHz = 1200.0), Tone(293.66, 0.055, 0.22, 0.28, decay = 5.2, lpHz = 950.0)), 0.16, 0.56)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(783.99, 0.0, 0.07, 0.34, wave = Wave.TRI), Tone(523.25, 0.06, 0.12, 0.34, wave = Wave.TRI)), 0.02, 0.60)
        else -> render(listOf(Tone(783.99, 0.0, 0.15, 0.32, decay = 6.2, h2 = 0.14, lpHz = 3800.0), Tone(587.33, 0.06, 0.20, 0.32, decay = 5.4, h2 = 0.12, lpHz = 3200.0)), 0.12, 0.60)
    }

    private fun buildPomoReset(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(440.0, 0.0, 0.13, 0.24, decay = 6.5, lpHz = 1200.0), Tone(329.63, 0.045, 0.16, 0.24, decay = 6.0, lpHz = 1000.0), Tone(261.63, 0.09, 0.24, 0.22, decay = 5.0, lpHz = 850.0)), 0.16, 0.56)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(659.25, 0.0, 0.055, 0.30, wave = Wave.TRI), Tone(493.88, 0.045, 0.055, 0.30, wave = Wave.TRI), Tone(329.63, 0.09, 0.11, 0.32, wave = Wave.TRI)), 0.02, 0.58)
        else -> render(listOf(Tone(659.25, 0.0, 0.09, 0.30, decay = 8.0, lpHz = 3600.0), Tone(523.25, 0.045, 0.11, 0.30, decay = 7.5, lpHz = 3200.0), Tone(392.0, 0.09, 0.16, 0.32, decay = 6.0, lpHz = 2800.0)), 0.10, 0.60)
    }

    private fun buildQuizCorrect(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(523.25, 0.0, 0.18, 0.30, decay = 6.2, h2 = 0.16, noise = 0.05, lpHz = 1900.0), Tone(659.25, 0.045, 0.24, 0.28, decay = 5.4, h2 = 0.14, lpHz = 2100.0), Tone(783.99, 0.09, 0.34, 0.28, decay = 4.6, h2 = 0.10, lpHz = 2400.0)), 0.20, 0.68)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(987.77, 0.0, 0.075, 0.36, wave = Wave.SQUARE_SOFT, lpHz = 4200.0), Tone(1318.51, 0.065, 0.24, 0.38, wave = Wave.SQUARE_SOFT, decay = 4.2, lpHz = 4600.0)), 0.04, 0.74)
        SoundPack.PIANO_MINIMAL -> render(listOf(Tone(523.25, 0.0, 0.26, 0.34, decay = 4.8, h2 = 0.26, lpHz = 2800.0), Tone(783.99, 0.07, 0.40, 0.36, decay = 3.8, h2 = 0.20, lpHz = 3400.0)), 0.20, 0.72)
        SoundPack.PLAYFUL -> render(listOf(Tone(659.25, 0.0, 0.20, 0.38, decay = 5.8, h2 = 0.24, h3 = 0.08, lpHz = 5600.0), Tone(987.77, 0.068, 0.36, 0.42, decay = 4.2, h2 = 0.20, h3 = 0.06, detune = 2.4, lpHz = 6400.0)), 0.16, 0.76)
    }

    private fun buildQuizWrong(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(233.08, 0.0, 0.14, 0.34, decay = 6.5, h2 = 0.20, lpHz = 720.0), Tone(196.0, 0.07, 0.20, 0.34, decay = 5.5, h2 = 0.18, lpHz = 620.0)), 0.10, 0.58)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(260.0, 0.0, 0.10, 0.36, endFreq = 190.0, wave = Wave.SQUARE_SOFT, lpHz = 1400.0), Tone(200.0, 0.08, 0.16, 0.36, endFreq = 140.0, wave = Wave.SQUARE_SOFT, lpHz = 1200.0)), 0.02, 0.60)
        else -> render(listOf(Tone(310.0, 0.0, 0.12, 0.38, endFreq = 250.0, decay = 6.2, h2 = 0.22, lpHz = 1400.0), Tone(255.0, 0.08, 0.16, 0.38, endFreq = 196.0, decay = 5.2, h2 = 0.20, lpHz = 1200.0)), 0.06, 0.62)
    }

    private fun buildFlip(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(280.0, 0.0, 0.044, 0.36, endFreq = 520.0, decay = 12.0, noise = 0.22, lpHz = 1400.0)), 0.06, 0.52)
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(400.0, 0.0, 0.045, 0.34, endFreq = 860.0, wave = Wave.TRI, decay = 10.5)), 0.0, 0.54)
        else -> render(listOf(Tone(360.0, 0.0, 0.050, 0.38, endFreq = 720.0, decay = 10.0, h2 = 0.14, lpHz = 3600.0)), 0.04, 0.54)
    }

    private fun buildSeek(pack: SoundPack, forward: Boolean): ShortArray = when (pack) {
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(if (forward) 580.0 else 500.0, 0.0, 0.040, 0.34, endFreq = if (forward) 840.0 else 320.0, wave = Wave.TRI, decay = 11.5)), 0.0, 0.52)
        else -> render(listOf(Tone(if (forward) 560.0 else 520.0, 0.0, 0.040, 0.36, endFreq = if (forward) 780.0 else 350.0, decay = 11.5, lpHz = if (pack == SoundPack.CLASSIC_ACOUSTIC) 1300.0 else 4200.0)), 0.0, 0.50)
    }

    private fun buildSplitAdd(pack: SoundPack): ShortArray = when (pack) {
        SoundPack.RETRO_ARCADE -> render(listOf(Tone(987.77, 0.0, 0.06, 0.34, wave = Wave.TRI), Tone(1318.51, 0.045, 0.16, 0.36, wave = Wave.SQUARE_SOFT, decay = 5.5, lpHz = 4200.0)), 0.03, 0.66)
        SoundPack.CLASSIC_ACOUSTIC -> render(listOf(Tone(523.25, 0.0, 0.14, 0.28, decay = 7.2, h2 = 0.14, lpHz = 1900.0), Tone(783.99, 0.035, 0.24, 0.26, decay = 5.6, h2 = 0.10, lpHz = 2200.0)), 0.18, 0.58)
        else -> render(listOf(Tone(783.99, 0.0, 0.13, 0.34, decay = 7.0, h2 = 0.20, lpHz = 5200.0), Tone(1046.50, 0.045, 0.24, 0.38, decay = 5.2, h2 = 0.16, lpHz = 6000.0)), 0.14, 0.66)
    }

    // ===== Fast Offline DSP Synthesizer + RIFF WAV Writer =====

    private enum class Wave { SINE, TRI, SQUARE_SOFT }

    private data class Tone(
        val freq: Double,
        val start: Double,
        val dur: Double,
        val amp: Double,
        val endFreq: Double? = null,
        val wave: Wave = Wave.SINE,
        val attack: Double = 0.0004, // ~17 samples: instant crisp hit, zero sluggish lag!
        val decay: Double = 5.5,
        val h2: Double = 0.0,
        val h3: Double = 0.0,
        val detune: Double = 0.0,
        val noise: Double = 0.0,
        val lpHz: Double = 5200.0
    )

    private fun osc(wave: Wave, phase: Double): Double = when (wave) {
        Wave.SINE -> sin(phase)
        Wave.TRI -> {
            val u = (phase / (2.0 * PI)) % 1.0
            val p = if (u < 0.0) u + 1.0 else u
            1.0 - 4.0 * abs(p - 0.5)
        }
        Wave.SQUARE_SOFT -> {
            val s = sin(phase)
            (s + 0.33 * sin(phase * 3.0) + 0.14 * sin(phase * 5.0)).coerceIn(-1.2, 1.2)
        }
    }

    private fun render(tones: List<Tone>, echoWet: Double, peak: Double): ShortArray {
        val tail = if (echoWet > 0.02) 0.18 else 0.015
        val totalSec = tones.maxOf { it.start + it.dur } + tail
        val n = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val dry = DoubleArray(n)
        val dt = 1.0 / SAMPLE_RATE
        val rng = Random(42)

        for (tone in tones) {
            val startIdx = (tone.start * SAMPLE_RATE).toInt()
            val len = (tone.dur * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val atk = (tone.attack * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val rel = (0.014 * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val detRatio = if (tone.detune > 0.0) 2.0.pow(tone.detune / 1200.0) else 1.0
            val rc = 1.0 / (2.0 * PI * tone.lpHz.coerceIn(220.0, 14000.0))
            val alphaLp = dt / (rc + dt)

            var phase = 0.0
            var phaseDet = 0.0
            var lp = 0.0

            for (i in 0 until len) {
                val outIdx = startIdx + i
                if (outIdx >= n) break
                val t = i.toDouble() / len.toDouble()
                val f = if (tone.endFreq != null) tone.freq * (tone.endFreq / tone.freq).pow(t) else tone.freq
                phase += 2.0 * PI * f * dt
                var s = osc(tone.wave, phase)
                if (tone.h2 > 0.0) s += tone.h2 * sin(phase * 2.0) * exp(-2.4 * t)
                if (tone.h3 > 0.0) s += tone.h3 * sin(phase * 3.0) * exp(-3.8 * t)
                if (tone.detune > 0.0) {
                    phaseDet += 2.0 * PI * f * detRatio * dt
                    s = s * 0.78 + sin(phaseDet) * 0.22
                }
                if (tone.noise > 0.0 && i < SAMPLE_RATE * 0.010) {
                    val noiseEnv = exp(-i / (SAMPLE_RATE * 0.0024))
                    s += (rng.nextDouble() * 2.0 - 1.0) * tone.noise * noiseEnv
                }
                lp += alphaLp * (s - lp)

                val envA = if (i < atk) 0.5 * (1.0 - cos(PI * i / atk)) else 1.0
                val rem = len - i
                val envR = if (rem < rel) 0.5 * (1.0 - cos(PI * rem / rel)) else 1.0
                val envD = exp(-tone.decay * t)
                dry[outIdx] += lp * tone.amp * envA * envD * envR
            }
        }

        val out = if (echoWet > 0.02) {
            val mixed = DoubleArray(n)
            val d1 = (0.056 * SAMPLE_RATE).toInt()
            val d2 = (0.094 * SAMPLE_RATE).toInt()
            val b1 = DoubleArray(d1)
            val b2 = DoubleArray(d2)
            var i1 = 0
            var i2 = 0
            for (i in 0 until n) {
                val x = dry[i]
                val r1 = b1[i1]
                val r2 = b2[i2]
                b1[i1] = x + r1 * 0.30
                b2[i2] = x + r2 * 0.24
                i1 = (i1 + 1) % d1
                i2 = (i2 + 1) % d2
                mixed[i] = x + (r1 + r2) * 0.5 * echoWet
            }
            mixed
        } else {
            dry
        }

        var maxAbs = 0.0
        for (i in 0 until n) {
            val a = abs(out[i])
            if (a > maxAbs) maxAbs = a
        }
        val gain = if (maxAbs > 1e-6) peak / maxAbs else 1.0
        val pcm = ShortArray(n)
        for (i in 0 until n) {
            pcm[i] = (out[i] * gain * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val payload = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) payload.putShort(sample)

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(payload.array())
        }
    }
}
