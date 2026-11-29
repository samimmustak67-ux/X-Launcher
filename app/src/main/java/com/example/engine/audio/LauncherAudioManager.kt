package com.example.engine.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.LauncherConsoleMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin

/**
 * High-performance, zero-latency UI Sound Effects & Haptics Engine for X Launcher.
 * Strictly SoundPool only (no background music).
 * Supports distinct procedural sound packs per console mode:
 * - PS5: Ethereal soft harmonic chimes
 * - PAD: Tactile glass droplet clicks
 * - XBOX: Deep resonant bassy pulses
 * - SWITCH: Snappy dual-tone mechanical clicks
 * - MACOS: Crisp airy woodblock/glass taps
 * - PC: Precision mechanical switch acoustics
 */
class LauncherAudioManager private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: LauncherAudioManager? = null

        fun getInstance(context: Context): LauncherAudioManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LauncherAudioManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    enum class SoundEffect {
        NAVIGATE,
        SELECT,
        BACK,
        LAUNCH,
        MODE_SWITCH,
        CHAT_SEND,
        CHAT_RECEIVE
    }

    private var soundPool: SoundPool? = null
    // Keyed by Pair(LauncherConsoleMode, SoundEffect)
    private val soundIds = mutableMapOf<Pair<LauncherConsoleMode, SoundEffect>, Int>()
    private var isSfxLoaded = false

    private val audioScope = CoroutineScope(Dispatchers.Default)

    private var activePack: LauncherConsoleMode = LauncherConsoleMode.PS5
    private var isSfxEnabled: Boolean = true
    private var sfxVolume: Float = 0.80f
    private var hapticsEnabled: Boolean = true

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(audioAttributes)
            .build()

        audioScope.launch(Dispatchers.IO) {
            try {
                LauncherConsoleMode.entries.forEach { mode ->
                    SoundEffect.entries.forEach { effect ->
                        val wavFile = generateModePcmWav(mode, effect)
                        val id = soundPool?.load(wavFile.absolutePath, 1) ?: 0
                        soundIds[mode to effect] = id
                    }
                }
                isSfxLoaded = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun configureAudio(
        mode: LauncherConsoleMode,
        enabled: Boolean,
        volume: Float,
        haptics: Boolean
    ) {
        activePack = mode
        isSfxEnabled = enabled
        sfxVolume = volume.coerceIn(0f, 1f)
        hapticsEnabled = haptics
    }

    fun setSoundPack(mode: LauncherConsoleMode) {
        activePack = mode
    }

    fun toggleSfx(enabled: Boolean) {
        isSfxEnabled = enabled
    }

    fun setSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun playSfx(effect: SoundEffect, volumeFactor: Float = 1.0f) {
        if (hapticsEnabled) {
            triggerHaptic(effect)
        }
        if (!isSfxEnabled || sfxVolume <= 0.01f) return
        val soundId = soundIds[activePack to effect]
            ?: soundIds[LauncherConsoleMode.PS5 to effect]
            ?: return
        val vol = (sfxVolume * volumeFactor).coerceIn(0f, 1f)
        soundPool?.play(soundId, vol, vol, 1, 0, 1.0f)
    }

    private fun triggerHaptic(effect: SoundEffect) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator?.hasVibrator() == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val durationMs = when (effect) {
                    SoundEffect.NAVIGATE -> 10L
                    SoundEffect.SELECT -> 18L
                    SoundEffect.BACK -> 15L
                    SoundEffect.LAUNCH -> 38L
                    SoundEffect.MODE_SWITCH -> 28L
                    SoundEffect.CHAT_SEND, SoundEffect.CHAT_RECEIVE -> 14L
                }
                val amplitude = when (effect) {
                    SoundEffect.NAVIGATE -> 55
                    SoundEffect.LAUNCH -> 160
                    else -> 95
                }
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            }
        } catch (e: Exception) {
            // Ignore in test/sandbox environments
        }
    }

    private fun generateModePcmWav(mode: LauncherConsoleMode, effect: SoundEffect): File {
        val file = File(context.cacheDir, "sfx_v2_${mode.id}_${effect.name.lowercase()}.wav")
        if (file.exists() && file.length() > 0) return file

        val sampleRate = 44100
        val durationMs = when (effect) {
            SoundEffect.NAVIGATE -> 45
            SoundEffect.SELECT -> 95
            SoundEffect.BACK -> 85
            SoundEffect.LAUNCH -> 320
            SoundEffect.MODE_SWITCH -> 220
            SoundEffect.CHAT_SEND -> 110
            SoundEffect.CHAT_RECEIVE -> 160
        }

        // Mode-specific base pitch & harmonic character
        val pitchScale = when (mode) {
            LauncherConsoleMode.PS5 -> 1.0f       // Warm airy crystalline fifth
            LauncherConsoleMode.PAD -> 1.18f      // Glassy high droplet
            LauncherConsoleMode.XBOX -> 0.78f     // Deep resonant synth pulse
            LauncherConsoleMode.SWITCH -> 1.35f   // Snappy high-tech dual click
            LauncherConsoleMode.MACOS -> 1.10f    // Clean studio acoustic tap
            LauncherConsoleMode.PC -> 0.92f       // Crisp mechanical tactile
        }

        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val pcmData = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples
            val decay = (1.0 - progress) * (1.0 - progress)

            val rawSample: Double = when (effect) {
                SoundEffect.NAVIGATE -> {
                    val f1 = 740.0 * pitchScale
                    val f2 = if (mode == LauncherConsoleMode.SWITCH) 1480.0 * pitchScale else 1110.0 * pitchScale
                    (sin(2.0 * Math.PI * f1 * t) * 0.65 + sin(2.0 * Math.PI * f2 * t) * 0.35) * decay
                }
                SoundEffect.SELECT -> {
                    val f = (580.0 + 320.0 * progress) * pitchScale
                    (sin(2.0 * Math.PI * f * t) * 0.7 + sin(2.0 * Math.PI * f * 1.5 * t) * 0.3) * decay
                }
                SoundEffect.BACK -> {
                    val f = (520.0 - 210.0 * progress) * pitchScale
                    sin(2.0 * Math.PI * f * t) * (1.0 - progress)
                }
                SoundEffect.LAUNCH -> {
                    val root = 440.0 * pitchScale
                    val third = root * 1.25
                    val fifth = root * 1.5
                    val octave = root * 2.0
                    (sin(2.0 * Math.PI * root * t) * 0.4 +
                        sin(2.0 * Math.PI * third * t) * 0.3 +
                        sin(2.0 * Math.PI * fifth * t) * 0.2 +
                        sin(2.0 * Math.PI * octave * t) * 0.15) * (1.0 - progress * 0.85)
                }
                SoundEffect.MODE_SWITCH -> {
                    val sweep = (380.0 + 820.0 * sin(Math.PI * progress)) * pitchScale
                    (sin(2.0 * Math.PI * sweep * t) * 0.65 +
                        sin(2.0 * Math.PI * (sweep * 1.5) * t) * 0.35) * (1.0 - progress)
                }
                SoundEffect.CHAT_SEND -> {
                    val f = (660.0 + 440.0 * progress) * pitchScale
                    sin(2.0 * Math.PI * f * t) * decay
                }
                SoundEffect.CHAT_RECEIVE -> {
                    val f1 = 880.0 * pitchScale
                    val f2 = 1320.0 * pitchScale
                    val activeFreq = if (progress < 0.45) f1 else f2
                    sin(2.0 * Math.PI * activeFreq * t) * (1.0 - progress)
                }
            }

            pcmData[i] = (rawSample * 22000.0).toInt().coerceIn(-32768, 32767).toShort()
        }

        FileOutputStream(file).use { out ->
            writeWavHeader(out, sampleRate, 1, numSamples * 2)
            val byteBuffer = ByteArray(numSamples * 2)
            for (i in 0 until numSamples) {
                byteBuffer[i * 2] = (pcmData[i].toInt() and 0xFF).toByte()
                byteBuffer[i * 2 + 1] = ((pcmData[i].toInt() shr 8) and 0xFF).toByte()
            }
            out.write(byteBuffer)
        }

        return file
    }

    private fun writeWavHeader(out: FileOutputStream, sampleRate: Int, channels: Int, dataSize: Int) {
        val totalSize = 36 + dataSize
        val byteRate = sampleRate * channels * 2
        val header = ByteArray(44).apply {
            this[0] = 'R'.code.toByte(); this[1] = 'I'.code.toByte(); this[2] = 'F'.code.toByte(); this[3] = 'F'.code.toByte()
            this[4] = (totalSize and 0xff).toByte()
            this[5] = ((totalSize shr 8) and 0xff).toByte()
            this[6] = ((totalSize shr 16) and 0xff).toByte()
            this[7] = ((totalSize shr 24) and 0xff).toByte()
            this[8] = 'W'.code.toByte(); this[9] = 'A'.code.toByte(); this[10] = 'V'.code.toByte(); this[11] = 'E'.code.toByte()
            this[12] = 'f'.code.toByte(); this[13] = 'm'.code.toByte(); this[14] = 't'.code.toByte(); this[15] = ' '.code.toByte()
            this[16] = 16; this[17] = 0; this[18] = 0; this[19] = 0
            this[20] = 1; this[21] = 0
            this[22] = (channels and 0xff).toByte(); this[23] = ((channels shr 8) and 0xff).toByte()
            this[24] = (sampleRate and 0xff).toByte()
            this[25] = ((sampleRate shr 8) and 0xff).toByte()
            this[26] = ((sampleRate shr 16) and 0xff).toByte()
            this[27] = ((sampleRate shr 24) and 0xff).toByte()
            this[28] = (byteRate and 0xff).toByte()
            this[29] = ((byteRate shr 8) and 0xff).toByte()
            this[30] = ((byteRate shr 16) and 0xff).toByte()
            this[31] = ((byteRate shr 24) and 0xff).toByte()
            this[32] = (channels * 2).toByte(); this[33] = 0
            this[34] = 16; this[35] = 0
            this[36] = 'd'.code.toByte(); this[37] = 'a'.code.toByte(); this[38] = 't'.code.toByte(); this[39] = 'a'.code.toByte()
            this[40] = (dataSize and 0xff).toByte()
            this[41] = ((dataSize shr 8) and 0xff).toByte()
            this[42] = ((dataSize shr 16) and 0xff).toByte()
            this[43] = ((dataSize shr 24) and 0xff).toByte()
        }
        out.write(header)
    }

    fun release() {
        soundPool?.release()
        soundPool = null
    }
}
