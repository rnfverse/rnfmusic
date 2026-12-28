package com.rnfverse.media3.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.rnfverse.domain.mediaservice.player.AudioSpectrum
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Master switch for the visualiser's audio measurement. If audio ever misbehaves, set this to false: the chain then
 * is exactly the one SimpMusic uses and the visualiser falls back to its idle wave.
 */
const val LEVEL_METER_ENABLED = true

/**
 * A listening post at the end of the audio chain: the samples pass through untouched while a short
 * FFT of them is turned into [AudioSpectrum.BANDS] loudness bands for the Now Playing visualiser, so
 * the bars follow the music itself, its beats and its bass, instead of a made-up animation.
 *
 * - 1024-sample Hann-windowed blocks, one measurement every 512 samples (about 86 a second at 44.1 kHz).
 * - Bands are log-spaced from 40 Hz to 14 kHz; each is scaled in decibels (-60 dB to 0 dB -> 0..1).
 * - A fast attack and a slower fall keep a kick drum snappy without the bars flickering.
 * - Always active, like the sleep fade: it never changes the audio, and the work per buffer is small.
 * - PCM 16-bit only; any other encoding leaves the processor out of the chain.
 */
@UnstableApi
class LevelMeterAudioProcessor : BaseAudioProcessor() {
    private val fft = Fft(SIZE)
    private val window = DoubleArray(SIZE) { 0.5 - 0.5 * cos(2.0 * PI * it / (SIZE - 1)) }
    private val real = DoubleArray(SIZE)
    private val imaginary = DoubleArray(SIZE)
    private val ring = FloatArray(SIZE)
    private var pos = 0
    private var filled = 0
    private var sinceMeasure = 0
    private val bands = FloatArray(AudioSpectrum.BANDS)
    private var binStart = IntArray(AudioSpectrum.BANDS)
    private var binEnd = IntArray(AudioSpectrum.BANDS)
    private var channels = 2

    private var analyse16 = false

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Whatever the format, the processor is a pure pass-through: it accepts it and hands it on unchanged, so it can
        // never stop the audio chain from configuring. Only 16-bit PCM is measured; anything else is passed untouched.
        analyse16 = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT
        channels = max(1, inputAudioFormat.channelCount)
        val binHz = max(1, inputAudioFormat.sampleRate).toDouble() / SIZE
        val top = min(14_000.0, max(1000.0, inputAudioFormat.sampleRate / 2.0 - binHz))
        for (b in 0 until AudioSpectrum.BANDS) {
            val lo = 40.0 * (top / 40.0).pow(b.toDouble() / AudioSpectrum.BANDS)
            val hi = 40.0 * (top / 40.0).pow((b + 1).toDouble() / AudioSpectrum.BANDS)
            val start = max(1, (lo / binHz).toInt())
            binStart[b] = start
            binEnd[b] = max(start + 1, (hi / binHz).toInt())
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        if (analyse16) {
            // The measurement must never be able to interrupt the sound: any problem in it is simply ignored.
            try {
                measure(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
            } catch (_: Throwable) {
            }
        }
        val output = replaceOutputBuffer(remaining)
        output.put(inputBuffer)
        output.flip()
    }

    private fun measure(buffer: ByteBuffer) {
        val frameBytes = 2 * channels
        while (buffer.remaining() >= frameBytes) {
            var sum = 0f
            for (c in 0 until channels) sum += buffer.short / 32768f
            ring[pos] = sum / channels
            pos = (pos + 1) % SIZE
            if (filled < SIZE) filled++
            sinceMeasure++
            if (sinceMeasure >= HOP && filled >= SIZE) {
                sinceMeasure = 0
                analyse()
            }
        }
    }

    private fun analyse() {
        // The ring holds the last SIZE samples, oldest at [pos].
        for (i in 0 until SIZE) {
            real[i] = ring[(pos + i) % SIZE] * window[i]
            imaginary[i] = 0.0
        }
        fft.forward(real, imaginary)
        val out = FloatArray(AudioSpectrum.BANDS)
        for (b in 0 until AudioSpectrum.BANDS) {
            var peak = 0.0
            for (k in binStart[b] until min(binEnd[b], SIZE / 2)) {
                val magnitude = sqrt(real[k] * real[k] + imaginary[k] * imaginary[k]) / (SIZE / 4.0)
                if (magnitude > peak) peak = magnitude
            }
            // Music loses about 3 dB per octave toward the treble, so left alone the right-hand bands barely move and the
            // visualiser looks narrower than it is. A tilt of up to 20 dB across the bands gives every part of it life.
            val tilt = 20.0 * b / (AudioSpectrum.BANDS - 1)
            val db = 20.0 * log10(peak + 1e-9) + tilt
            val target = ((db + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
            // Fast up, slower down.
            bands[b] = if (target > bands[b]) bands[b] + (target - bands[b]) * 0.75f else bands[b] + (target - bands[b]) * 0.22f
            out[b] = bands[b]
        }
        AudioSpectrum.publish(out)
    }

    override fun onFlush() {
        pos = 0
        filled = 0
        sinceMeasure = 0
        bands.fill(0f)
        AudioSpectrum.silence()
    }

    override fun onReset() {
        onFlush()
    }

    private companion object {
        const val SIZE = 1024
        const val HOP = 512
    }
}
