package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object SoundEffects {
    private const val SAMPLE_RATE = 22_050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playComplete(muted: Boolean) {
        if (muted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneSpec(587.33, 0.0, 0.11, 0.25),
                    ToneSpec(880.0, 0.07, 0.16, 0.26),
                    ToneSpec(1174.66, 0.14, 0.26, 0.20)
                )
            )
        }
    }

    fun playSubtask(stepIndex: Int, muted: Boolean) {
        if (muted) return
        val base = doubleArrayOf(480.0, 540.0, 620.0, 720.0)[stepIndex.coerceIn(0, 3)]
        scope.launch {
            playSequence(listOf(ToneSpec(base, 0.0, 0.09, 0.22, slideTo = base * 1.2)))
        }
    }

    fun playUndo(muted: Boolean) {
        if (muted) return
        scope.launch {
            playSequence(listOf(ToneSpec(400.0, 0.0, 0.10, 0.18, slideTo = 270.0)))
        }
    }

    fun playModeSwitch(muted: Boolean) {
        if (muted) return
        scope.launch {
            playSequence(
                listOf(
                    ToneSpec(440.0, 0.0, 0.14, 0.18),
                    ToneSpec(659.25, 0.06, 0.20, 0.18)
                )
            )
        }
    }

    private data class ToneSpec(
        val freq: Double,
        val startSec: Double,
        val durationSec: Double,
        val volume: Double,
        val slideTo: Double? = null
    )

    private fun playSequence(tones: List<ToneSpec>) {
        if (tones.isEmpty()) return
        val totalSec = tones.maxOf { it.startSec + it.durationSec } + 0.02
        val totalSamples = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val pcm = ShortArray(totalSamples)

        for (tone in tones) {
            val startIdx = (tone.startSec * SAMPLE_RATE).toInt()
            val len = (tone.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            var phase = 0.0
            for (i in 0 until len) {
                val outIdx = startIdx + i
                if (outIdx >= totalSamples) break
                val t = i.toDouble() / len.toDouble()
                val freq = if (tone.slideTo != null) {
                    tone.freq * (tone.slideTo / tone.freq).pow(t)
                } else {
                    tone.freq
                }
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val attack = (i / (SAMPLE_RATE * 0.01)).coerceAtMost(1.0)
                val decay = exp(-3.8 * t)
                val sample = sin(phase) * tone.volume * attack * decay
                val mixed = (pcm[outIdx] / 32767.0) + sample
                pcm[outIdx] = (mixed.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
            }
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((totalSec * 1000).toLong() + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Audio unavailable on headless/emulator environments — fail silently.
        }
    }
}
