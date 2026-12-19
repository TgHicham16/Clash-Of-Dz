package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

enum class BattleSfxType {
    TOWER_PLACE,
    TOWER_UPGRADE,
    ENEMY_HIT,
    ULTIMATE_CAST,
    VICTORY,
    DEFEAT
}

/**
 * Lightweight, 100% original royalty-free procedural Battle Sound Effects engine.
 * Volume and mute state are independently adjustable from the Profile audio mixer.
 */
class BattleSoundEffects(
    initialEnabled: Boolean = true,
    initialVolume: Float = 0.80f,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isEnabled: Boolean = initialEnabled
        private set

    @Volatile
    var volume: Float = initialVolume.coerceIn(0f, 1f)
        private set

    @Volatile
    private var lastHitMs: Long = 0L

    private val cachedClips: Map<BattleSfxType, ShortArray> by lazy {
        mapOf(
            BattleSfxType.TOWER_PLACE to buildSweepTone(280.0, 520.0, 0.11, 0.55),
            BattleSfxType.TOWER_UPGRADE to buildChordChime(doubleArrayOf(523.25, 659.25, 783.99), 0.22, 0.50),
            BattleSfxType.ENEMY_HIT to buildSweepTone(420.0, 140.0, 0.08, 0.42),
            BattleSfxType.ULTIMATE_CAST to buildSweepTone(180.0, 62.0, 0.32, 0.65),
            BattleSfxType.VICTORY to buildChordChime(doubleArrayOf(587.33, 739.99, 880.0, 1174.66), 0.42, 0.52),
            BattleSfxType.DEFEAT to buildSweepTone(260.0, 110.0, 0.36, 0.50),
        )
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun play(type: BattleSfxType) {
        val currentVol = volume
        if (!isEnabled || (currentVol <= 0.01f)) return
        if (type == BattleSfxType.ENEMY_HIT) {
            val now = System.currentTimeMillis()
            if ((now - lastHitMs) < 130L) return
            lastHitMs = now
        }

        scope.launch {
            runCatching {
                val pcm = cachedClips[type] ?: return@launch
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume((currentVol * 0.65f).coerceIn(0f, 1f))
                track.play()
                val durationMs = ((pcm.size * 1000L) / SAMPLE_RATE) + 45L
                kotlinx.coroutines.delay(durationMs.milliseconds)
                track.stop()
                track.release()
            }.onFailure { err ->
                Log.w(TAG, "SFX playback failed for $type", err)
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun buildSweepTone(startHz: Double, endHz: Double, durSec: Double, gain: Double): ShortArray {
        val nSamples = (durSec * SAMPLE_RATE).toInt()
        val out = ShortArray(nSamples)
        var phase = 0.0
        for (i in 0 until nSamples) {
            val u = i.toDouble() / nSamples
            val freq = startHz + ((endHz - startHz) * u)
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val env = sin((PI * u.coerceAtMost(0.15)) / 0.15).coerceAtMost(1.0) * exp(-u * 3.8)
            val s = (sin(phase) + (0.25 * sin(phase * 2.0))) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildChordChime(freqs: DoubleArray, durSec: Double, gain: Double): ShortArray {
        val nSamples = (durSec * SAMPLE_RATE).toInt()
        val out = ShortArray(nSamples)
        val step = nSamples / (freqs.size + 1)
        for (i in 0 until nSamples) {
            var acc = 0.0
            for (idx in freqs.indices) {
                val offset = i - (idx * (step / 2))
                if (offset >= 0) {
                    val t = offset.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 5.5) * (offset / 80.0).coerceAtMost(1.0)
                    acc += sin(2.0 * PI * freqs[idx] * t) * env
                }
            }
            val s = (acc / freqs.size) * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    companion object {
        private const val TAG = "BattleSoundEffects"
        private const val SAMPLE_RATE = 22050
    }
}
