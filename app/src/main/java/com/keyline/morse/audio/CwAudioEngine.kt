package com.keyline.morse.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.Process
import com.keyline.morse.core.MorseEvent
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Low-latency CW sine-wave synthesizer with raised-cosine (5 ms) attack/release
 * envelopes to eliminate key clicks.
 *
 * Supports both:
 *  - Real-time interactive keying via [setLiveTone]
 *  - Sample-accurate sequenced playback via [playSequence]
 */
class CwAudioEngine {

    private val sampleRate = 44100
    private val chunkSamples = 256 // ~5.8 ms per buffer slice
    private val rampRate = 1.0 / (sampleRate * 0.005) // 5 ms smooth CW envelope

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private val liveToneOn = AtomicBoolean(false)
    private val soundEnabled = AtomicBoolean(true)
    private val frequencyHz = AtomicInteger(650)
    private val volumeBits = AtomicInteger(java.lang.Float.floatToRawIntBits(0.85f))

    private class PlaybackJob(
        val events: List<MorseEvent>,
        val onEvent: (MorseEvent) -> Unit,
        val onDone: () -> Unit,
        val cancelled: AtomicBoolean = AtomicBoolean(false)
    )

    private val activeJob = AtomicReference<PlaybackJob?>(null)
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun setFrequency(hz: Int) {
        frequencyHz.set(hz.coerceIn(350, 1100))
    }

    fun setVolume(vol: Float) {
        volumeBits.set(java.lang.Float.floatToRawIntBits(vol.coerceIn(0f, 1f)))
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled.set(enabled)
    }

    fun setLiveTone(active: Boolean) {
        liveToneOn.set(active)
    }

    fun start() {
        if (running.getAndSet(true)) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkSamples * 4)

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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        runCatching { track.play() }

        audioThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            renderLoop(track)
        }, "Keyline-CW-Audio").apply {
            isDaemon = true
            start()
        }
    }

    fun playSequence(
        events: List<MorseEvent>,
        onEvent: (MorseEvent) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        stopSequence()
        if (events.isEmpty()) {
            mainHandler.post(onDone)
            return
        }
        val job = PlaybackJob(events, onEvent, onDone)
        activeJob.set(job)
    }

    fun stopSequence() {
        val old = activeJob.getAndSet(null)
        old?.cancelled?.set(true)
    }

    fun isPlayingSequence(): Boolean = activeJob.get() != null

    fun release() {
        stopSequence()
        liveToneOn.set(false)
        if (!running.getAndSet(false)) return
        runCatching { audioThread?.join(250) }
        audioThread = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }

    private fun renderLoop(track: AudioTrack) {
        val buffer = ShortArray(chunkSamples)
        var phase = 0.0
        var env = 0.0

        var currentJob: PlaybackJob? = null
        var eventIndex = 0
        var remainingSamplesInEvent = 0L

        while (running.get()) {
            val pending = activeJob.get()
            if (pending !== currentJob) {
                currentJob = pending
                eventIndex = 0
                remainingSamplesInEvent = 0L
            }

            val freq = frequencyHz.get().toDouble()
            val phaseStep = 2.0 * PI * freq / sampleRate
            val vol = java.lang.Float.intBitsToFloat(volumeBits.get())
            val allowAudio = soundEnabled.get()

            for (i in buffer.indices) {
                var wantTone = liveToneOn.get()

                val job = currentJob
                if (job != null) {
                    if (job.cancelled.get()) {
                        activeJob.compareAndSet(job, null)
                        currentJob = null
                    } else {
                        while (remainingSamplesInEvent <= 0L && eventIndex < job.events.size) {
                            val ev = job.events[eventIndex]
                            eventIndex++
                            remainingSamplesInEvent = ((ev.durationMs * sampleRate) / 1000L).coerceAtLeast(1L)
                            mainHandler.post {
                                if (!job.cancelled.get()) {
                                    job.onEvent(ev)
                                }
                            }
                            if (remainingSamplesInEvent > 0L) {
                                break
                            }
                        }
                        if (eventIndex >= job.events.size && remainingSamplesInEvent <= 0L) {
                            activeJob.compareAndSet(job, null)
                            currentJob = null
                            val finished = job
                            mainHandler.post {
                                if (!finished.cancelled.get()) {
                                    finished.onDone()
                                }
                            }
                        } else {
                            val activeEvent = job.events[(eventIndex - 1).coerceAtLeast(0)]
                            wantTone = activeEvent.isToneOn || liveToneOn.get()
                            remainingSamplesInEvent--
                        }
                    }
                }

                // Linear ramp mapped through raised-cosine curve for silky CW shaping
                env = if (wantTone && allowAudio) {
                    (env + rampRate).coerceAtMost(1.0)
                } else {
                    (env - rampRate).coerceAtLeast(0.0)
                }

                val sampleVal = if (env > 0.0001) {
                    val shaped = 0.5 * (1.0 - cos(PI * env))
                    val s = sin(phase) * shaped * vol * 0.72
                    phase += phaseStep
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                } else {
                    0
                }
                buffer[i] = sampleVal
            }

            runCatching {
                track.write(buffer, 0, buffer.size)
            }
        }
    }
}
