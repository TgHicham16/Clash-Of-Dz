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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 100% Original, Royalty-Free Calm Algerian Chaabi / Andalusi Heritage Soundtrack.
 *
 * Procedurally synthesized in real time on a background thread (zero copyrighted samples):
 * - 74 BPM soothing evening Casbah tempo in traditional Algerian Chaabi Maqam (D Nahawand / Hijaz cadence)
 * - Algerian Mandole (double-course plucked warm metallic strings) rhythmic arpeggio ostinato
 * - Warm wooden Oud bass-mid accompaniment
 * - Airy, memorable Qanun / soft Nay flute Chaabi melody that lingers calmly in the player's mind
 * - Ultra-gentle muted Bendir frame-drum pulse ("Doum ... Tak-Tak")
 * - Zero-CPU seamless hardware loop via AudioTrack.MODE_STATIC + user-adjustable volume slider (0..1)
 */
class GameMusicPlayer(
    initialEnabled: Boolean = true,
    initialVolume: Float = 0.72f,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()

    @Volatile
    var isEnabled: Boolean = initialEnabled
        private set

    @Volatile
    var userVolume: Float = initialVolume.coerceIn(0f, 1f)
        private set

    @Volatile
    private var appInForeground: Boolean = true

    @Volatile
    private var inBattleMode: Boolean = false

    private var audioTrack: AudioTrack? = null
    private var synthesisStarted = false
    private var released = false

    fun startIfEnabled() {
        synchronized(lock) {
            if (released) return
            if (!synthesisStarted) {
                synthesisStarted = true
                scope.launch {
                    val pcm = runCatching { synthesizeChaabiHeritagePcm() }
                        .onFailure { Log.w(TAG, "Chaabi soundtrack synthesis failed", it) }
                        .getOrNull() ?: return@launch
                    installAndMaybePlay(pcm)
                }
            } else {
                updatePlaybackLocked()
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        synchronized(lock) {
            isEnabled = enabled
            if (enabled && !synthesisStarted && !released) {
                startIfEnabled()
            } else {
                updatePlaybackLocked()
            }
        }
    }

    fun setVolume(volume: Float) {
        synchronized(lock) {
            userVolume = volume.coerceIn(0f, 1f)
            applyVolumeLocked()
            updatePlaybackLocked()
        }
    }

    fun setBattleMode(inBattle: Boolean) {
        synchronized(lock) {
            if (inBattleMode == inBattle) return
            inBattleMode = inBattle
            applyVolumeLocked()
        }
    }

    fun onAppPaused() {
        synchronized(lock) {
            appInForeground = false
            updatePlaybackLocked()
        }
    }

    fun onAppResumed() {
        synchronized(lock) {
            appInForeground = true
            updatePlaybackLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            }
            audioTrack = null
        }
        scope.cancel()
    }

    private fun installAndMaybePlay(pcm: ShortArray) {
        synchronized(lock) {
            if (released) return
            val byteSize = pcm.size * 2
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    .setBufferSizeInBytes(byteSize)
                    .build()
            }.onFailure { err ->
                Log.w(TAG, "AudioTrack creation failed", err)
            }.getOrNull() ?: return

            val written = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
            if (written <= 0) {
                runCatching { track.release() }
                return
            }

            runCatching {
                track.setLoopPoints(0, pcm.size, -1)
            }
            audioTrack = track
            applyVolumeLocked()
            updatePlaybackLocked()
        }
    }

    private fun applyVolumeLocked() {
        val baseGain = if (inBattleMode) BATTLE_BASE_VOLUME else LOBBY_BASE_VOLUME
        val effectiveGain = (baseGain * userVolume).coerceIn(0f, 1f)
        runCatching { audioTrack?.setVolume(effectiveGain) }
    }

    private fun updatePlaybackLocked() {
        val track = audioTrack ?: return
        val shouldPlay = (isEnabled && (userVolume > 0.01f) && appInForeground && !released)
        runCatching {
            if (shouldPlay) {
                applyVolumeLocked()
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
            } else {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "AudioTrack state update failed", err)
        }
    }

    /**
     * Synthesizes an 8-bar (~25.95s) original calm Algerian Chaabi instrumental loop:
     * Maqam Nahawand / Andalusi Chaabi progression in D minor (Dm - Gm - A7 - Dm | Bb - C - Gm - A7).
     */
    private fun synthesizeChaabiHeritagePcm(): ShortArray {
        val beatsPerMinute = 74.0
        val secPerBeat = 60.0 / beatsPerMinute
        val totalBeats = 32 // 8 bars of 4/4 (classic Algerian Chaabi Istikhbar/Berouali sway)
        val totalSec = totalBeats * secPerBeat
        val totalSamples = (totalSec * SAMPLE_RATE).toInt()
        val mix = DoubleArray(totalSamples)

        @Suppress("ArrayInDataClass")
        data class ChaabiBar(
            val barIndex: Int,
            val oudBassMidi: Int,
            val oudFifthMidi: Int,
            val padNotes: IntArray,
            val mandoleArp: IntArray
        )

        // Traditional Algerian Chaabi / Andalusi chord motion with warm leading-tone C# on A7
        val bars = listOf(
            // Phrase 1: Casbah Twilight (Dm -> Gm -> A7 -> Dm)
            ChaabiBar(0, 38, 45, intArrayOf(50, 57, 62, 65), intArrayOf(50, 57, 62, 65, 64, 62, 57, 53)), // Dm
            ChaabiBar(1, 43, 50, intArrayOf(50, 55, 58, 62), intArrayOf(55, 58, 62, 67, 65, 62, 58, 55)), // Gm
            ChaabiBar(2, 45, 52, intArrayOf(49, 55, 57, 64), intArrayOf(52, 57, 61, 64, 67, 64, 61, 57)), // A7 (Hijaz-Andalusi flavor)
            ChaabiBar(3, 38, 45, intArrayOf(50, 57, 62, 65), intArrayOf(50, 57, 62, 65, 69, 65, 62, 57)), // Dm resolve
            // Phrase 2: Sea Breeze Answer (Bb -> C -> Gm -> A7 -> Dm)
            ChaabiBar(4, 34, 41, intArrayOf(46, 53, 58, 62), intArrayOf(46, 53, 58, 62, 65, 62, 58, 53)), // BbMaj
            ChaabiBar(5, 36, 43, intArrayOf(48, 55, 60, 64), intArrayOf(48, 55, 60, 64, 67, 64, 60, 55)), // C
            ChaabiBar(6, 43, 50, intArrayOf(50, 55, 58, 62), intArrayOf(50, 55, 58, 62, 65, 62, 58, 55)), // Gm
            ChaabiBar(7, 45, 52, intArrayOf(49, 55, 57, 64), intArrayOf(45, 52, 57, 61, 64, 61, 57, 52))  // A7 -> Dm loop
        )

        for (bar in bars) {
            val startBeat = bar.barIndex * 4.0

            // 1. Warm Oud bass foundation (Doum resonance on beats 1 and 3)
            addOudPluck(mix, startBeat * secPerBeat, 2.3 * secPerBeat, midiToFreq(bar.oudBassMidi), 0.175)
            addOudPluck(mix, (startBeat + 2.0) * secPerBeat, 1.9 * secPerBeat, midiToFreq(bar.oudFifthMidi), 0.125)

            // 2. Soft Andalusi String Pad (velvet atmospheric warmth)
            for (n in bar.padNotes) {
                addWarmAndalusiPad(mix, startBeat * secPerBeat, 4.15 * secPerBeat, midiToFreq(n), 0.036)
            }

            // 3. Algerian Mandole (double-string warm acoustic pluck with subtle Chaabi syncopation)
            for (step in 0 until 8) {
                val swingOffset = if (step % 2 == 1) 0.035 else 0.0 // Gentle Maghrebi lilt
                val noteTime = (startBeat + step * 0.5 + swingOffset) * secPerBeat
                val accent = when (step) {
                    0 -> 0.145
                    3 -> 0.125
                    4 -> 0.115
                    6 -> 0.105
                    else -> 0.082
                }
                addMandolePluck(mix, noteTime, 1.45 * secPerBeat, midiToFreq(bar.mandoleArp[step]), accent)
            }

            // 4. Soft Muted Bendir / Derbouka Chaabi Rhythm (calm & grounded, never intrusive)
            addBendirDoum(mix, startBeat * secPerBeat, 0.095)
            addBendirTak(mix, (startBeat + 1.5) * secPerBeat, 0.042)
            addBendirDoum(mix, (startBeat + 2.0) * secPerBeat, 0.070)
            addBendirTak(mix, (startBeat + 3.0) * secPerBeat, 0.048)
            addBendirTak(mix, (startBeat + 3.5) * secPerBeat, 0.036)
        }

        // 5. Calm Original Chaabi-Andalusi Lead Melody (Soft Nay Flute + Qanun shimmer)
        // Format: Triple(startBeat, durationBeats, midiNote)
        val chaabiMelody = listOf(
            // Bar 1-2: Gentle Nahawand opening (A4 -> Bb4-A4-G4 -> F4 -> G4-A4 -> Bb4 -> A4-G4)
            Triple(0.0, 1.25, 69),   // A4
            Triple(1.25, 0.5, 70),   // Bb4
            Triple(1.75, 0.5, 69),   // A4
            Triple(2.25, 0.75, 67),  // G4
            Triple(3.0, 1.0, 65),    // F4
            Triple(4.0, 1.25, 67),   // G4
            Triple(5.25, 0.5, 69),   // A4
            Triple(5.75, 0.75, 70),  // Bb4
            Triple(6.5, 1.5, 67),    // G4 (soft breath)

            // Bar 3-4: Signature Chaabi C# cadence resolving peacefully to D
            Triple(8.25, 0.75, 69),  // A4
            Triple(9.0, 0.75, 67),   // G4
            Triple(9.75, 0.75, 65),  // F4
            Triple(10.5, 0.75, 64),  // E4
            Triple(11.25, 0.75, 61), // C#4 (authentic Chaabi-Andalusi ornament!)
            Triple(12.0, 2.2, 62),   // D4 (warm home resolution)
            Triple(14.5, 1.2, 65),   // F4 (pickup)

            // Bar 5-6: Uplifting Casbah terrace phrase (D5 -> C5-Bb4 -> A4 -> C5 -> Bb4-A4-G4)
            Triple(16.0, 1.25, 74),  // D5
            Triple(17.25, 0.5, 72),  // C5
            Triple(17.75, 0.75, 70), // Bb4
            Triple(18.5, 1.25, 69),  // A4
            Triple(20.0, 1.25, 72),  // C5
            Triple(21.25, 0.5, 70),  // Bb4
            Triple(21.75, 0.75, 69), // A4
            Triple(22.5, 1.4, 67),   // G4

            // Bar 7-8: Nostalgic Chaabi descent to peaceful D4
            Triple(24.0, 1.0, 70),   // Bb4
            Triple(25.0, 0.75, 69),  // A4
            Triple(25.75, 0.75, 67), // G4
            Triple(26.5, 1.25, 65),  // F4
            Triple(28.0, 1.0, 64),   // E4
            Triple(29.0, 0.75, 61),  // C#4 (classic Chaabi turnaround)
            Triple(29.75, 2.1, 62)   // D4
        )

        for ((beat, dur, midi) in chaabiMelody) {
            val freq = midiToFreq(midi)
            addSoftNayFlute(mix, beat * secPerBeat, dur * secPerBeat, freq, 0.145)
            // Delicate Mandole-Qanun doubling whisper on phrase starts for unmistakable Chaabi warmth
            addMandolePluck(mix, beat * secPerBeat, (dur * 0.9) * secPerBeat, freq, 0.055)
        }

        // 6. Seamless Circular Courtyard Reverb (wraps across loop edge — zero click)
        val wet = DoubleArray(totalSamples)
        val taps = intArrayOf(
            (0.175 * SAMPLE_RATE).toInt(),
            (0.270 * SAMPLE_RATE).toInt(),
            (0.395 * SAMPLE_RATE).toInt(),
            (0.545 * SAMPLE_RATE).toInt()
        )
        val tapGains = doubleArrayOf(0.25, 0.18, 0.12, 0.07)
        for (i in 0 until totalSamples) {
            var acc = mix[i]
            for (t in taps.indices) {
                var src = i - taps[t]
                if (src < 0) src += totalSamples
                acc += mix[src] * tapGains[t]
            }
            wet[i] = acc
        }

        // 7. Silky Warm One-Pole Low-Pass Filter (relaxed, zero ear fatigue)
        val filtered = DoubleArray(totalSamples)
        var prev = wet[totalSamples - 1]
        val alpha = 0.40
        for (i in 0 until totalSamples) {
            prev += alpha * (wet[i] - prev)
            filtered[i] = prev
        }
        for (i in 0 until 512.coerceAtMost(totalSamples)) {
            prev += alpha * (wet[i] - prev)
            filtered[i] = prev
        }

        // 8. Soft Analog Limiter -> 16-bit PCM
        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val shaped = tanh(filtered[i] * 0.90) * 0.84
            pcm[i] = (shaped * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return pcm
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /**
     * Algerian Mandole: signature double-course plucked strings (pair detuned ~0.28% for authentic shimmer).
     */
    private fun addMandolePluck(
        buf: DoubleArray,
        startSec: Double,
        durationSec: Double,
        freq: Double,
        gain: Double
    ) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (durationSec * SAMPLE_RATE).toInt()
        val attackSamples = (0.008 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val w1 = 2.0 * PI * freq / SAMPLE_RATE
        val w2 = 2.0 * PI * (freq * 1.0028) / SAMPLE_RATE // Double-string Chaabi mandole chorus!

        for (n in 0 until len) {
            val t = n.toDouble() / SAMPLE_RATE
            val attack = if (n < attackSamples) n.toDouble() / attackSamples else 1.0
            val env = attack * exp(-t * 3.35)
            val s1 = sin(w1 * n) + 0.42 * sin(w1 * 2.0 * n) * exp(-t * 5.0) + 0.16 * sin(w1 * 3.0 * n) * exp(-t * 8.5)
            val s2 = sin(w2 * n) + 0.36 * sin(w2 * 2.0 * n) * exp(-t * 5.5)
            val sample = (0.58 * s1 + 0.42 * s2) * env * gain
            val idx = (startIdx + n) % total
            buf[idx] += sample
        }
    }

    /**
     * Warm woody Oud bass-mid resonance.
     */
    private fun addOudPluck(
        buf: DoubleArray,
        startSec: Double,
        durationSec: Double,
        freq: Double,
        gain: Double
    ) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (durationSec * SAMPLE_RATE).toInt()
        val attackSamples = (0.018 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val w = 2.0 * PI * freq / SAMPLE_RATE

        for (n in 0 until len) {
            val t = n.toDouble() / SAMPLE_RATE
            val attack = if (n < attackSamples) n.toDouble() / attackSamples else 1.0
            val env = attack * exp(-t * 1.55)
            val sample = (sin(w * n) + 0.28 * sin(w * 2.0 * n) * exp(-t * 3.4) + 0.08 * sin(w * 3.0 * n) * exp(-t * 6.0)) * env * gain
            val idx = (startIdx + n) % total
            buf[idx] += sample
        }
    }

    /**
     * Soft airy Nay flute with gentle expressive vibrato.
     */
    private fun addSoftNayFlute(
        buf: DoubleArray,
        startSec: Double,
        durationSec: Double,
        freq: Double,
        gain: Double
    ) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (durationSec * SAMPLE_RATE).toInt()
        val attackSamples = (0.070 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val releaseSamples = (0.24 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val baseW = 2.0 * PI * freq / SAMPLE_RATE
        var phase = 0.0

        for (n in 0 until len) {
            val t = n.toDouble() / SAMPLE_RATE
            val attack = if (n < attackSamples) sin((n.toDouble() / attackSamples) * (PI / 2.0)) else 1.0
            val release = if (n > len - releaseSamples) {
                ((len - n).toDouble() / releaseSamples).coerceIn(0.0, 1.0)
            } else 1.0
            val vibDepth = 0.0035 * (t / 0.35).coerceIn(0.0, 1.0)
            phase += baseW * (1.0 + vibDepth * sin(2.0 * PI * 5.1 * t))
            val tone = sin(phase) + 0.22 * sin(phase * 2.0) * exp(-t * 1.4) + 0.05 * sin(phase * 3.0)
            val sample = tone * attack * release * (0.62 + 0.38 * exp(-t * 0.9)) * gain
            val idx = (startIdx + n) % total
            buf[idx] += sample
        }
    }

    private fun addWarmAndalusiPad(
        buf: DoubleArray,
        startSec: Double,
        durationSec: Double,
        freq: Double,
        gain: Double
    ) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (durationSec * SAMPLE_RATE).toInt()
        val f1 = 2.0 * PI * freq / SAMPLE_RATE
        val f2 = 2.0 * PI * (freq * 1.0025) / SAMPLE_RATE

        for (n in 0 until len) {
            val u = n.toDouble() / len
            val env = sin(PI * u)
            val sample = (sin(f1 * n) + 0.65 * sin(f2 * n)) * 0.58 * env * gain
            val idx = (startIdx + n) % total
            buf[idx] += sample
        }
    }

    private fun addBendirDoum(buf: DoubleArray, startSec: Double, gain: Double) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (0.26 * SAMPLE_RATE).toInt()
        var phase = 0.0
        for (n in 0 until len) {
            val t = n.toDouble() / SAMPLE_RATE
            val pitch = 74.0 + 48.0 * exp(-t * 26.0)
            phase += 2.0 * PI * pitch / SAMPLE_RATE
            val env = exp(-t * 13.5)
            val idx = (startIdx + n) % total
            buf[idx] += sin(phase) * env * gain
        }
    }

    private fun addBendirTak(buf: DoubleArray, startSec: Double, gain: Double) {
        val total = buf.size
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (0.11 * SAMPLE_RATE).toInt()
        var phase = 0.0
        for (n in 0 until len) {
            val t = n.toDouble() / SAMPLE_RATE
            val pitch = 215.0 + 95.0 * exp(-t * 45.0)
            phase += 2.0 * PI * pitch / SAMPLE_RATE
            val env = exp(-t * 32.0)
            val idx = (startIdx + n) % total
            buf[idx] += (sin(phase) + 0.3 * sin(phase * 1.6)) * env * gain
        }
    }

    companion object {
        private const val TAG = "GameMusicPlayer"
        private const val SAMPLE_RATE = 22050
        private const val LOBBY_BASE_VOLUME = 0.52f
        private const val BATTLE_BASE_VOLUME = 0.34f
    }
}
