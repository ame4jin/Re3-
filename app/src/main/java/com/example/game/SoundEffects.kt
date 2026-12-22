package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency sound effects engine for Shade Step combat:
 *  - Spear Block: Crisp steel-blade parry ring + solid ashwood shaft clack
 *  - Hit Impact: Deep sub-bass thud + leather/armor impact crunch
 *  - Spear Attack: Fast aerodynamic thrust whoosh + steel tip whistle
 *  - Spear Break: Sharp ashwood snap/crack + splinter crunch + metallic rattle
 *  - Perfect Dodge: Uploaded custom MP3 asset (R.raw.perfect_dodge_fx)
 *  - Enemy Knocked Down: Uploaded custom MP3 asset (R.raw.enemy_knocked_down_fx)
 *  - Escape: Uploaded custom MP3 asset (R.raw.escape_fx)
 *  - Objective Chime: Synthesized harmonic chime for Prison Keys
 */
object SoundEffects {
    private const val SAMPLE_RATE = 22050
    private val audioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ShadeStep-Audio").apply { isDaemon = true }
    }

    @Volatile
    private var appContext: Context? = null

    private var soundPool: SoundPool? = null
    private var perfectDodgeSoundId: Int = 0
    private var enemyKnockdownSoundId: Int = 0
    private val loadedSoundIds = mutableSetOf<Int>()
    private var escapePlayer: MediaPlayer? = null

    private var blockPcm: ShortArray? = null
    private var hitPcm: ShortArray? = null
    private var attackPcm: ShortArray? = null
    private var breakPcm: ShortArray? = null
    private var perfectDodgePcm: ShortArray? = null

    private var blockTrack: AudioTrack? = null
    private var hitTrack: AudioTrack? = null
    private var attackTrack: AudioTrack? = null
    private var breakTrack: AudioTrack? = null
    private var objectiveChimeTrack: AudioTrack? = null

    private val initLock = Any()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        synchronized(initLock) {
            if (soundPool == null) {
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val pool = SoundPool.Builder()
                        .setMaxStreams(4)
                        .setAudioAttributes(attrs)
                        .build()
                    pool.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            synchronized(initLock) {
                                loadedSoundIds.add(sampleId)
                            }
                        }
                    }
                    perfectDodgeSoundId = pool.load(ctx, R.raw.perfect_dodge_fx, 1)
                    enemyKnockdownSoundId = pool.load(ctx, R.raw.enemy_knocked_down_fx, 1)
                    soundPool = pool
                } catch (_: Throwable) {
                    soundPool = null
                }
            }
        }
        audioExecutor.execute { ensureInitialized() }
    }

    private fun ensureInitialized() {
        if (blockPcm != null) return
        synchronized(initLock) {
            if (blockPcm != null) return
            val bPcm = synthesizeSpearBlock()
            val hPcm = synthesizeHitImpact()
            val aPcm = synthesizeSpearAttack()
            val kPcm = synthesizeSpearBreak()
            val pdPcm = synthesizePerfectDodge()
            blockPcm = bPcm
            hitPcm = hPcm
            attackPcm = aPcm
            breakPcm = kPcm
            perfectDodgePcm = pdPcm
            blockTrack = createStaticTrack(bPcm)
            hitTrack = createStaticTrack(hPcm)
            attackTrack = createStaticTrack(aPcm)
            breakTrack = createStaticTrack(kPcm)
            objectiveChimeTrack = createStaticTrack(pdPcm)
        }
    }

    fun playSpearBlock() {
        audioExecutor.execute {
            ensureInitialized()
            playStaticTrack(blockTrack)
        }
    }

    fun playHitImpact() {
        audioExecutor.execute {
            ensureInitialized()
            playStaticTrack(hitTrack)
        }
    }

    fun playSpearAttack() {
        audioExecutor.execute {
            ensureInitialized()
            playStaticTrack(attackTrack)
        }
    }

    fun playSpearBreak() {
        audioExecutor.execute {
            ensureInitialized()
            playStaticTrack(breakTrack)
        }
    }

    fun playObjectiveChime() {
        audioExecutor.execute {
            ensureInitialized()
            playStaticTrack(objectiveChimeTrack)
        }
    }

    fun playPerfectDodge() {
        playRawOrFallback(
            soundIdProvider = { perfectDodgeSoundId },
            resId = R.raw.perfect_dodge_fx
        )
    }

    fun playEnemyKnockedDown() {
        playRawOrFallback(
            soundIdProvider = { enemyKnockdownSoundId },
            resId = R.raw.enemy_knocked_down_fx
        )
    }

    fun playEnemyKnockedDown(context: Context) {
        if (appContext == null) {
            init(context)
        }
        playEnemyKnockedDown()
    }

    /** Plays the uploaded full-length escape MP3 via MediaPlayer (avoids SoundPool PCM size limit). */
    fun playEscape() {
        val ctx = appContext ?: return
        audioExecutor.execute {
            try {
                stopEscapeInternal()
                val mp = MediaPlayer.create(ctx, R.raw.escape_fx) ?: return@execute
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setOnCompletionListener { player ->
                    synchronized(initLock) {
                        if (escapePlayer === player) escapePlayer = null
                    }
                    player.release()
                }
                mp.setOnErrorListener { player, _, _ ->
                    synchronized(initLock) {
                        if (escapePlayer === player) escapePlayer = null
                    }
                    player.release()
                    true
                }
                synchronized(initLock) {
                    escapePlayer = mp
                }
                mp.start()
            } catch (_: Throwable) {
                // Ignore transient audio focus errors
            }
        }
    }

    fun stopEscape() {
        audioExecutor.execute { stopEscapeInternal() }
    }

    private fun stopEscapeInternal() {
        val mp = synchronized(initLock) {
            val prev = escapePlayer
            escapePlayer = null
            prev
        }
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Throwable) {
            }
            try {
                mp.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun playRawOrFallback(soundIdProvider: () -> Int, resId: Int) {
        val pool = soundPool
        val sId = soundIdProvider()
        val isLoaded = synchronized(initLock) { sId != 0 && sId in loadedSoundIds }
        if (pool != null && isLoaded) {
            val streamId = pool.play(sId, 1f, 1f, 1, 0, 1f)
            if (streamId != 0) return
        }
        val ctx = appContext ?: return
        audioExecutor.execute {
            try {
                val mp = MediaPlayer.create(ctx, resId) ?: return@execute
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.setOnCompletionListener { it.release() }
                mp.setOnErrorListener { player, _, _ ->
                    player.release()
                    true
                }
                mp.start()
            } catch (_: Throwable) {
                // Ignore transient audio focus errors
            }
        }
    }

    private fun createStaticTrack(pcm: ShortArray): AudioTrack? {
        return try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track
        } catch (_: Throwable) {
            null
        }
    }

    private fun playStaticTrack(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
            }
            track.flush()
            track.setPlaybackHeadPosition(0)
            track.play()
        } catch (_: Throwable) {
            // Ignore transient audio focus / state errors cleanly
        }
    }

    private fun synthesizeSpearBlock(): ShortArray {
        val durationSec = 0.36f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(4107)
        var lpNoise = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val twoPiT = (2.0 * PI * t).toFloat()

            // Bright metallic parry clang (iron spear socket / shaft parry harmonics)
            val ringEnv = exp(-t * 11.5f)
            val ring = (
                sin(twoPiT * 1240f) * 0.42f +
                    sin(twoPiT * 1890f) * 0.32f +
                    sin(twoPiT * 2720f) * 0.22f +
                    sin(twoPiT * 615f) * 0.28f
                ) * ringEnv

            // Solid hardwood spear shaft clack (rapid pitch drop + sharp attack transient)
            val woodFreq = 260f - 130f * (t / 0.08f).coerceIn(0f, 1f)
            val wood = sin(twoPiT * woodFreq) * exp(-t * 28f) * 0.55f

            val rawNoise = rng.nextFloat() * 2f - 1f
            lpNoise = lpNoise * 0.45f + rawNoise * 0.55f
            val clack = lpNoise * exp(-t * 65f) * 0.65f

            val sample = (ring * 0.62f + wood * 0.48f + clack * 0.45f).coerceIn(-0.98f, 0.98f)
            out[i] = (sample * 29000f).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHitImpact(): ShortArray {
        val durationSec = 0.24f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(8821)
        var lpNoise = 0f
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            // Heavy chest/armor impact punch: rapid low-end pitch drop
            val freq = 155f * exp(-t * 18f) + 46f
            phase += (2.0 * PI * freq / SAMPLE_RATE).toFloat()
            val bodyThud = sin(phase) * exp(-t * 14.5f)

            // Short leather/brigandine crunch transient
            val rawNoise = rng.nextFloat() * 2f - 1f
            lpNoise = lpNoise * 0.72f + rawNoise * 0.28f
            val crunch = lpNoise * exp(-t * 36f)

            val sample = (bodyThud * 0.84f + crunch * 0.48f).coerceIn(-0.98f, 0.98f)
            out[i] = (sample * 30500f).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSpearAttack(): ShortArray {
        val durationSec = 0.30f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1337)
        var lp1 = 0f
        var lp2 = 0f
        var bladePhase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val u = (t / durationSec).coerceIn(0f, 1f)
            // Fast whoosh envelope peaking around u = 0.35 (thrust snap)
            val env = sin(u * PI.toFloat()) * exp(-u * 1.1f)

            // Band-pass filtered air swoosh sweeping pitch upward then dropping
            val cutoff = 0.14f + 0.34f * sin(u * PI.toFloat())
            val rawNoise = rng.nextFloat() * 2f - 1f
            lp1 += cutoff * (rawNoise - lp1)
            lp2 += cutoff * 0.65f * (lp1 - lp2)
            val bpNoise = lp1 - lp2

            // Subtle steel spearhead air slice whistle
            val whistleFreq = 860f - 280f * u
            bladePhase += (2.0 * PI * whistleFreq / SAMPLE_RATE).toFloat()
            val steelSlice = sin(bladePhase) * env * 0.14f

            val sample = (bpNoise * env * 1.55f + steelSlice).coerceIn(-0.98f, 0.98f)
            out[i] = (sample * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSpearBreak(): ShortArray {
        val durationSec = 0.56f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(9913)
        var lpWood = 0f
        var hpPrev = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val twoPiT = (2.0 * PI * t).toFloat()
            val rawNoise = rng.nextFloat() * 2f - 1f

            // Initial sharp dry ashwood snap transient
            val snapEnv = exp(-t * 44f)
            val hp = rawNoise - hpPrev * 0.68f
            hpPrev = rawNoise
            val woodSnap = (hp * 0.90f + sin(twoPiT * (380f - 210f * (t / 0.09f).coerceIn(0f, 1f))) * 0.62f) * snapEnv

            // Secondary splitting crack ~75ms later
            val t2 = (t - 0.075f).coerceAtLeast(0f)
            val crack2 = if (t >= 0.075f) {
                lpWood = lpWood * 0.35f + rawNoise * 0.65f
                (lpWood * 0.72f + sin(twoPiT * 245f) * 0.45f) * exp(-t2 * 30f)
            } else 0f

            // Detached iron spearhead clattering briefly on stone
            val t3 = (t - 0.14f).coerceAtLeast(0f)
            val clatter = if (t >= 0.14f) {
                (sin(twoPiT * 1420f) * 0.28f + sin(twoPiT * 2180f) * 0.22f + sin(twoPiT * 890f) * 0.20f) *
                    exp(-t3 * 12f)
            } else 0f

            val sample = (woodSnap * 0.85f + crack2 * 0.65f + clatter * 0.48f).coerceIn(-0.98f, 0.98f)
            out[i] = (sample * 30500f).toInt().toShort()
        }
        return out
    }

    private fun synthesizePerfectDodge(): ShortArray {
        val durationSec = 0.44f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val rng = Random(6061)
        var lp1 = 0f
        var lp2 = 0f
        var glidePhase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val u = (t / durationSec).coerceIn(0f, 1f)
            val twoPiT = (2.0 * PI * t).toFloat()

            // Swift shadow-step air snap transient
            val rawNoise = rng.nextFloat() * 2f - 1f
            val cutoff = 0.22f + 0.45f * exp(-t * 14f)
            lp1 += cutoff * (rawNoise - lp1)
            lp2 += cutoff * 0.55f * (lp1 - lp2)
            val airSnap = (lp1 - lp2) * exp(-t * 19f) * 1.45f

            // Rising ethereal resonance glide (420 Hz -> 980 Hz)
            val glideFreq = 420f + 560f * (1f - exp(-t * 11f))
            glidePhase += (2.0 * PI * glideFreq / SAMPLE_RATE).toFloat()
            val glide = sin(glidePhase) * exp(-t * 9.5f) * 0.36f

            // Crisp crystalline bell harmonics (dual dagger flash chime)
            val attackRamp = (t / 0.012f).coerceIn(0f, 1f)
            val chimeEnv = attackRamp * exp(-t * 7.8f)
            val chime = (
                sin(twoPiT * 1046.5f) * 0.38f +
                    sin(twoPiT * 1568.0f) * 0.32f +
                    sin(twoPiT * 2349.3f) * 0.20f +
                    sin(twoPiT * 3136.0f) * 0.12f
                ) * chimeEnv

            // Soft tail fade-out on final 10%
            val tailFade = if (u > 0.88f) ((1f - u) / 0.12f).coerceIn(0f, 1f) else 1f
            val sample = ((airSnap * 0.48f + glide + chime * 0.72f) * tailFade).coerceIn(-0.98f, 0.98f)
            out[i] = (sample * 30000f).toInt().toShort()
        }
        return out
    }
}
