package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    fun playDiceTick() = playTone(freq = 360.0 + (0..240).random(), durationMs = 40, gain = 0.14f)
    fun playDiceLand() = playTone(freq = 680.0, durationMs = 120, gain = 0.22f)
    fun playStep() = playTone(freq = 480.0, durationMs = 45, gain = 0.15f)
    fun playCoin() {
        scope.launch {
            playToneSync(988.0, 75, 0.2f)
            playToneSync(1319.0, 140, 0.22f)
        }
    }
    fun playBuild() {
        scope.launch {
            playToneSync(523.0, 70, 0.2f)
            playToneSync(659.0, 70, 0.2f)
            playToneSync(784.0, 120, 0.22f)
        }
    }
    fun playLadder() {
        scope.launch {
            listOf(440.0, 523.0, 659.0, 784.0, 988.0).forEach {
                playToneSync(it, 55, 0.18f)
            }
        }
    }
    fun playSnake() {
        scope.launch {
            listOf(620.0, 520.0, 420.0, 310.0, 220.0).forEach {
                playToneSync(it, 65, 0.18f)
            }
        }
    }
    fun playCapture() {
        scope.launch {
            playToneSync(784.0, 60, 0.2f)
            playToneSync(523.0, 90, 0.2f)
        }
    }
    fun playAlert() = playTone(freq = 260.0, durationMs = 140, gain = 0.18f)
    fun playWinFanfare() {
        scope.launch {
            playToneSync(523.25, 110, 0.22f)
            playToneSync(659.25, 110, 0.22f)
            playToneSync(783.99, 110, 0.22f)
            playToneSync(1046.5, 260, 0.25f)
        }
    }

    private fun playTone(freq: Double, durationMs: Int, gain: Float) {
        if (isMuted) return
        scope.launch { playToneSync(freq, durationMs, gain) }
    }

    private fun playToneSync(freq: Double, durationMs: Int, gain: Float) {
        if (isMuted) return
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val env = 1.0 - (i.toDouble() / count)
                val angle = 2.0 * PI * i * freq / sampleRate
                samples[i] = (sin(angle) * Short.MAX_VALUE * gain * env).toInt().toShort()
            }
            val bufferSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 20L)
            track.release()
        } catch (_: Throwable) {
        }
    }
}
