package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 16-bit PCM Audio Engine synthesizing traditional Persian instruments:
 * - Tar / Setar: Karplus-Strong plucked lute resonance
 * - Santoor: Hammered metallic double-string shimmer
 * - Ney: Breathy bamboo reed flute with subtle vibrato
 * - Tombak / Daf: Low 'Tom' skin thump, crisp 'Bak' rim slap, and Daf jingle rings
 *
 * Uses authentic Iranian modal intervals (Dastgah-e Homayoun & Chahargah)
 * including microtonal Koron (~quarter-flat) ratios.
 */
class PersianAudioEngine {

    enum class MusicMood {
        SANCTUARY, // Serene Ney & Santoor on Title/Codex
        RUN,       // Driving Tombak + Tar ostinato during endless surface sprint
        BOSS,      // Intense Daf war-rhythm & Chahargah motif during Boss battles
        PAUSED     // Quiet ambient drone / paused
    }

    enum class SfxType {
        JUMP,
        DOUBLE_JUMP,
        SLIDE,
        SLASH,
        COIN,
        HEART,
        FARR_SURGE,
        HIT_ENEMY,
        PLAYER_DAMAGE,
        BOSS_ROAR,
        BOSS_DEFEATED
    }

    private val sampleRate = 22050
    private val isRunning = AtomicBoolean(false)
    private val isMusicEnabled = AtomicBoolean(true)
    private val isSfxEnabled = AtomicBoolean(true)
    private val currentMood = AtomicReference(MusicMood.SANCTUARY)

    @Volatile
    private var tempoMultiplier: Float = 1.0f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private data class Voice(
        val type: Int, // 0=Tar, 1=Santoor, 2=Ney, 3=TombakTom, 4=TombakBak, 5=DafRing, 6=SfxSweep
        val freq: Float,
        val freqEnd: Float = freq,
        val amp: Float,
        var ageSamples: Int = 0,
        val durationSamples: Int,
        var phase: Float = 0f,
        var phase2: Float = 0f,
        var delayBuffer: FloatArray? = null,
        var delayIdx: Int = 0,
        var prevSample: Float = 0f
    )

    private val activeVoices = mutableListOf<Voice>()
    private val pendingVoices = ConcurrentLinkedQueue<Voice>()

    // Dastgah-e Homayoun frequencies (in Hz, centered around D4 = 293.66 Hz with authentic E-koron ~319 Hz, F#4 ~370 Hz, G4 ~392 Hz, A4 ~440 Hz, Bb4 ~466 Hz, C5 ~523 Hz, D5 ~587 Hz)
    private val homayounScale = floatArrayOf(
        293.66f, // D4 (Shahed / Base)
        319.20f, // Eb-koron4 (Quarter-flat characteristic interval!)
        369.99f, // F#4
        392.00f, // G4
        440.00f, // A4
        466.16f, // Bb4
        523.25f, // C5
        587.33f, // D5
        638.40f  // Eb-koron5
    )

    // Dastgah-e Chahargah (Heroic / Martial Boss mode: C4, D-koron4, E4, F4, G4, A-koron4, B4, C5)
    private val chahargahScale = floatArrayOf(
        261.63f, // C4
        284.40f, // Db-koron4
        329.63f, // E4
        349.23f, // F4
        392.00f, // G4
        426.00f, // Ab-koron4
        493.88f, // B4
        523.25f, // C5
        568.80f  // Db-koron5
    )

    private val santoorRunPattern = intArrayOf(0, 2, 3, 4, 3, 2, 1, 0, 2, 4, 6, 7, 5, 4, 3, 1)
    private val tarOstinatoPattern = intArrayOf(0, 0, 4, 3, 2, 1, 0, 4)
    private val bossMotifPattern = intArrayOf(0, 1, 2, 4, 5, 4, 2, 1, 0, 2, 4, 7, 6, 4, 2, 1)

    fun start() {
        if (isRunning.getAndSet(true)) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        try {
            track.play()
        } catch (_: Throwable) {
            isRunning.set(false)
            return
        }

        audioThread = Thread(::renderLoop, "PersianAudioThread").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        isRunning.set(false)
        try {
            audioThread?.join(300)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Throwable) {
        }
        audioTrack = null
        activeVoices.clear()
        pendingVoices.clear()
    }

    fun setMood(mood: MusicMood) {
        currentMood.set(mood)
    }

    fun setTempoMultiplier(mult: Float) {
        tempoMultiplier = mult.coerceIn(0.85f, 1.45f)
    }

    fun setMusicEnabled(enabled: Boolean) {
        isMusicEnabled.set(enabled)
    }

    fun setSfxEnabled(enabled: Boolean) {
        isSfxEnabled.set(enabled)
    }

    fun playSfx(sfx: SfxType) {
        if (!isSfxEnabled.get() || !isRunning.get()) return
        when (sfx) {
            SfxType.JUMP -> {
                queueSweep(392f, 659f, 0.16f, 0.14f)
                queueSantoor(homayounScale[3] * 1.5f, 0.11f, 0.22f)
            }
            SfxType.DOUBLE_JUMP -> {
                queueSweep(523f, 880f, 0.18f, 0.16f)
                queueSantoor(homayounScale[7], 0.13f, 0.25f)
            }
            SfxType.SLIDE -> {
                queueTombakBak(0.15f)
                queueSweep(300f, 150f, 0.12f, 0.13f)
            }
            SfxType.SLASH -> {
                queueTar(homayounScale[4], 0.18f, 0.24f)
                queueSweep(920f, 260f, 0.18f, 0.11f)
            }
            SfxType.COIN -> {
                queueSantoor(homayounScale[7] * 1.5f, 0.15f, 0.24f)
            }
            SfxType.HEART -> {
                queueSantoor(homayounScale[4], 0.14f, 0.30f)
                queueSantoor(homayounScale[7], 0.16f, 0.40f)
            }
            SfxType.FARR_SURGE -> {
                queueSantoor(homayounScale[0] * 2f, 0.18f, 0.45f)
                queueSantoor(homayounScale[2] * 2f, 0.16f, 0.45f)
                queueDafRing(0.22f)
            }
            SfxType.HIT_ENEMY -> {
                queueTombakTom(0.22f)
                queueTar(chahargahScale[4], 0.16f, 0.28f)
            }
            SfxType.PLAYER_DAMAGE -> {
                queueTombakTom(0.32f)
                queueSweep(220f, 95f, 0.28f, 0.25f)
            }
            SfxType.BOSS_ROAR -> {
                queueTombakTom(0.34f)
                queueDafRing(0.26f)
                queueSweep(165f, 82f, 0.30f, 0.42f)
            }
            SfxType.BOSS_DEFEATED -> {
                queueDafRing(0.28f)
                queueSantoor(homayounScale[0] * 2f, 0.20f, 0.50f)
                queueSantoor(homayounScale[4] * 2f, 0.18f, 0.55f)
                queueTar(homayounScale[7], 0.20f, 0.60f)
            }
        }
    }

    private fun queueTar(freq: Float, amp: Float, durationSec: Float) {
        val period = (sampleRate / freq).toInt().coerceIn(16, 1024)
        val buf = FloatArray(period) { (Random.nextFloat() * 2f - 1f) * 0.85f }
        pendingVoices.add(
            Voice(
                type = 0,
                freq = freq,
                amp = amp,
                durationSamples = (sampleRate * durationSec).toInt(),
                delayBuffer = buf
            )
        )
    }

    private fun queueSantoor(freq: Float, amp: Float, durationSec: Float) {
        pendingVoices.add(
            Voice(
                type = 1,
                freq = freq,
                amp = amp,
                durationSamples = (sampleRate * durationSec).toInt()
            )
        )
    }

    private fun queueNey(freq: Float, amp: Float, durationSec: Float) {
        pendingVoices.add(
            Voice(
                type = 2,
                freq = freq,
                amp = amp,
                durationSamples = (sampleRate * durationSec).toInt()
            )
        )
    }

    private fun queueTombakTom(amp: Float) {
        pendingVoices.add(
            Voice(
                type = 3,
                freq = 128f,
                freqEnd = 62f,
                amp = amp,
                durationSamples = (sampleRate * 0.22f).toInt()
            )
        )
    }

    private fun queueTombakBak(amp: Float) {
        pendingVoices.add(
            Voice(
                type = 4,
                freq = 390f,
                amp = amp,
                durationSamples = (sampleRate * 0.09f).toInt()
            )
        )
    }

    private fun queueDafRing(amp: Float) {
        pendingVoices.add(
            Voice(
                type = 5,
                freq = 1850f,
                amp = amp,
                durationSamples = (sampleRate * 0.26f).toInt()
            )
        )
    }

    private fun queueSweep(freqStart: Float, freqEnd: Float, amp: Float, durationSec: Float) {
        pendingVoices.add(
            Voice(
                type = 6,
                freq = freqStart,
                freqEnd = freqEnd,
                amp = amp,
                durationSamples = (sampleRate * durationSec).toInt()
            )
        )
    }

    private fun renderLoop() {
        val chunkSamples = 512
        val pcmBuffer = ShortArray(chunkSamples)
        var sampleCounter = 0L
        var stepIndex = 0
        var nextStepSample = 0L

        while (isRunning.get()) {
            // Drain pending SFX/music notes
            while (true) {
                val v = pendingVoices.poll() ?: break
                if (activeVoices.size < 28) {
                    activeVoices.add(v)
                }
            }

            val mood = currentMood.get()
            if (isMusicEnabled.get() && mood != MusicMood.PAUSED) {
                if (sampleCounter >= nextStepSample) {
                    val stepSec = when (mood) {
                        MusicMood.SANCTUARY -> 0.42f
                        MusicMood.RUN -> 0.175f / tempoMultiplier
                        MusicMood.BOSS -> 0.145f / tempoMultiplier
                        MusicMood.PAUSED -> 0.5f
                    }
                    nextStepSample = sampleCounter + (sampleRate * stepSec).toLong()
                    scheduleMusicStep(mood, stepIndex)
                    stepIndex++
                }
            }

            for (i in 0 until chunkSamples) {
                var mix = 0f
                val iter = activeVoices.iterator()
                while (iter.hasNext()) {
                    val v = iter.next()
                    val sample = synthesizeSample(v)
                    mix += sample
                    v.ageSamples++
                    if (v.ageSamples >= v.durationSamples) {
                        iter.remove()
                    }
                }
                // Soft clip saturation to keep retro mix warm and never crackle
                val clamped = (mix * 0.72f).coerceIn(-0.98f, 0.98f)
                pcmBuffer[i] = (clamped * 32767f).toInt().toShort()
                sampleCounter++
            }

            try {
                audioTrack?.write(pcmBuffer, 0, chunkSamples)
            } catch (_: Throwable) {
                break
            }
        }
    }

    private fun scheduleMusicStep(mood: MusicMood, step: Int) {
        when (mood) {
            MusicMood.SANCTUARY -> {
                val s = step % 16
                if (s == 0 || s == 8) {
                    queueTar(homayounScale[0] * 0.5f, 0.10f, 1.4f) // Deep Tar drone
                }
                if (s % 2 == 0) {
                    val noteIdx = santoorRunPattern[s]
                    queueSantoor(homayounScale[noteIdx], 0.08f, 0.75f)
                }
                if (s == 2 || s == 10) {
                    val neyNote = if (s == 2) homayounScale[4] else homayounScale[2]
                    queueNey(neyNote, 0.09f, 1.5f)
                }
                if (s % 4 == 0) {
                    queueTombakTom(0.08f)
                }
            }

            MusicMood.RUN -> {
                val s = step % 16
                // 6/8 or 4/4 Persian Tombak groove
                when (s % 4) {
                    0 -> queueTombakTom(0.16f)
                    1 -> queueTombakBak(0.09f)
                    2 -> if (s % 8 == 2) queueTombakTom(0.12f) else queueTombakBak(0.08f)
                    3 -> queueTombakBak(0.11f)
                }
                // Tar bassline ostinato
                if (s % 2 == 0) {
                    val tarIdx = tarOstinatoPattern[(s / 2) % tarOstinatoPattern.size]
                    queueTar(homayounScale[tarIdx] * 0.5f, 0.12f, 0.45f)
                }
                // Santoor shimmering melody
                val melIdx = santoorRunPattern[s]
                queueSantoor(homayounScale[melIdx], 0.09f, 0.34f)
                // Atmospheric Ney phrase on measure downbeats
                if (s == 0) {
                    queueNey(homayounScale[4], 0.07f, 0.9f)
                } else if (s == 8) {
                    queueNey(homayounScale[3], 0.07f, 0.9f)
                }
            }

            MusicMood.BOSS -> {
                val s = step % 16
                // Driving Daf + Tombak war rhythm
                if (s % 2 == 0) queueTombakTom(0.19f) else queueTombakBak(0.13f)
                if (s % 4 == 0) queueDafRing(0.13f)

                val idx = bossMotifPattern[s]
                queueTar(chahargahScale[idx] * 0.5f, 0.14f, 0.35f)
                queueSantoor(chahargahScale[idx], 0.10f, 0.28f)
                if (s == 4 || s == 12) {
                    queueNey(chahargahScale[5], 0.09f, 0.65f)
                }
            }

            MusicMood.PAUSED -> Unit
        }
    }

    private fun synthesizeSample(v: Voice): Float {
        val t = v.ageSamples.toFloat() / v.durationSamples.toFloat()
        return when (v.type) {
            0 -> {
                // Tar / Setar: Karplus-Strong plucked string with damping
                val buf = v.delayBuffer ?: return 0f
                val idx = v.delayIdx
                val raw = buf[idx]
                val filtered = 0.992f * 0.5f * (raw + v.prevSample)
                v.prevSample = raw
                buf[idx] = filtered
                v.delayIdx = (idx + 1) % buf.size
                val env = (1f - t).coerceAtLeast(0f)
                filtered * v.amp * env * 1.4f
            }

            1 -> {
                // Santoor: Metallic dual harmonic chime (fundamental + 2x + faint 3.01x shimmer)
                val env = exp(-t * 5.2f) * (v.ageSamples / 60f).coerceAtMost(1f)
                val step = (2f * PI.toFloat() * v.freq) / sampleRate
                v.phase += step
                v.phase2 += step * 2.004f
                val body = sin(v.phase) * 0.72f + sin(v.phase2) * 0.28f
                body * v.amp * env
            }

            2 -> {
                // Ney: Breathy bamboo flute with slow vibrato & breath attack
                val attack = (t / 0.18f).coerceAtMost(1f)
                val release = ((1f - t) / 0.25f).coerceAtMost(1f)
                val env = attack * release
                val vibrato = 1f + 0.012f * sin(2f * PI.toFloat() * 5.2f * (v.ageSamples / sampleRate.toFloat()))
                val step = (2f * PI.toFloat() * v.freq * vibrato) / sampleRate
                v.phase += step
                val breathNoise = (Random.nextFloat() * 2f - 1f) * 0.08f
                val fluteTone = sin(v.phase) * 0.8f + sin(v.phase * 2f) * 0.16f + breathNoise
                fluteTone * v.amp * env
            }

            3 -> {
                // Tombak Tom: Pitch-dropping deep membrane resonance
                val env = exp(-t * 9f)
                val instFreq = v.freq + (v.freqEnd - v.freq) * (t * 0.7f).coerceAtMost(1f)
                v.phase += (2f * PI.toFloat() * instFreq) / sampleRate
                sin(v.phase) * v.amp * env
            }

            4 -> {
                // Tombak Bak: Crisp wooden rim slap
                val env = exp(-t * 22f)
                v.phase += (2f * PI.toFloat() * v.freq) / sampleRate
                val noise = (Random.nextFloat() * 2f - 1f) * 0.65f
                (sin(v.phase) * 0.45f + noise) * v.amp * env
            }

            5 -> {
                // Daf brass jingle rings
                val env = exp(-t * 8f)
                v.phase += (2f * PI.toFloat() * v.freq) / sampleRate
                val noise = (Random.nextFloat() * 2f - 1f) * 0.55f
                (sin(v.phase) * 0.5f + sin(v.phase * 1.43f) * 0.4f + noise) * v.amp * env
            }

            else -> {
                // Retro 8/16-bit SFX sweep
                val env = (1f - t) * (v.ageSamples / 40f).coerceAtMost(1f)
                val instFreq = v.freq + (v.freqEnd - v.freq) * t
                v.phase += (2f * PI.toFloat() * instFreq) / sampleRate
                // Soft square-sine hybrid for authentic retro punch
                val s = sin(v.phase)
                val retro = (s * 0.6f + (if (s >= 0f) 0.4f else -0.4f))
                retro * v.amp * env
            }
        }
    }
}
