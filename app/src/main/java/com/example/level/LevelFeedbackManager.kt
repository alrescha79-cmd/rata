package com.example.level

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class LevelFeedbackManager(context: Context) {

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private var toneGenerator: ToneGenerator? = null

    // Pre-computed crisp 880 Hz chime PCM buffer (140 ms at 22,050 Hz, zero allocation per beep)
    private val chimePcm: ShortArray by lazy {
        val sampleRate = CHIME_SAMPLE_RATE
        val durationSec = 0.14
        val count = (sampleRate * durationSec).toInt()
        ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            // Fast 4 ms fade-in + smooth exponential decay to prevent clicks/pops
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val decay = exp(-18.0 * t)
            val sample = sin(2.0 * PI * CHIME_FREQ_HZ * t) * attack * decay
            (sample * Short.MAX_VALUE * 0.85).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Volatile
    private var activeTrack: AudioTrack? = null

    fun playLevelBeep() {
        val playedViaTrack = tryPlayChimeTrack()
        if (!playedViaTrack) {
            tryPlayToneGenerator()
        }
    }

    private fun tryPlayChimeTrack(): Boolean {
        return try {
            val samples = chimePcm
            val byteSize = samples.size * 2

            // Reuse single static track safely
            val prev = activeTrack
            if (prev != null) {
                try {
                    prev.stop()
                    prev.release()
                } catch (_: Throwable) {
                    // Ignore release failures on previous chime.
                }
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(CHIME_SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            activeTrack = track
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun tryPlayToneGenerator() {
        try {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_SYSTEM, 95).also {
                toneGenerator = it
            }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 130)
        } catch (_: Throwable) {
            // Audio output may be unavailable in virtualized/headless environments.
        }
    }

    fun triggerHaptic(strong: Boolean = false) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            val durationMs = if (strong) 75L else 55L
            val amplitude = if (strong) 245 else 210

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (v.hasAmplitudeControl()) {
                    VibrationEffect.createOneShot(durationMs, amplitude)
                } else {
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    v.vibrate(
                        effect,
                        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    v.vibrate(effect, audioAttrs)
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Ignore hardware vibration failures safely.
        }
    }

    fun release() {
        try {
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Throwable) {
            // Ignore release errors.
        } finally {
            activeTrack = null
        }
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // Ignore release errors.
        } finally {
            toneGenerator = null
        }
    }

    private companion object {
        const val CHIME_SAMPLE_RATE = 22050
        const val CHIME_FREQ_HZ = 880.0
    }
}
