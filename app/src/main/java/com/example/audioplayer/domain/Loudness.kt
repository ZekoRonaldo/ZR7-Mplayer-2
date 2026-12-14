package com.example.audioplayer.domain

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.tan

/**
 * How loud a track actually is, measured here rather than read from a tag.
 *
 * His files carry no ReplayGain, so the levelling switch had nothing to work with. This is the
 * measurement itself: the K-weighting and gating of ITU-R BS.1770, reduced to what a phone needs to
 * put two tracks at the same level. It measures a window of the track, not the whole file, so it
 * costs a couple of seconds per track instead of half a minute.
 *
 * Everything here is arithmetic on samples, so it is testable without a device; the decoding that
 * feeds it is not.
 */
object Loudness {

    /** The level every measured track is brought to, matching the ReplayGain reference. */
    const val TARGET_LUFS = -18.0

    /** Never boost or cut more than this, so one quiet recording cannot blow the rest away. */
    const val MAX_GAIN_DB = 12.0

    /** A track quieter than this is treated as silence and left alone. */
    const val SILENCE_LUFS = -70.0

    private const val BLOCK_MS = 400
    private const val STEP_MS = 100

    /**
     * The gain to play a measured track at, as a linear multiplier.
     *
     * A track at the target comes back as 1, a quiet one above 1, a loud one below.
     */
    fun gainFor(integratedLufs: Double): Float {
        if (!integratedLufs.isFinite() || integratedLufs <= SILENCE_LUFS) return 1f
        val db = (TARGET_LUFS - integratedLufs).coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB)
        return 10.0.pow(db / 20.0).toFloat()
    }

    /** The gain in decibels, for showing a number to a person. */
    fun gainDbFor(integratedLufs: Double): Double {
        if (!integratedLufs.isFinite() || integratedLufs <= SILENCE_LUFS) return 0.0
        return (TARGET_LUFS - integratedLufs).coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB)
    }

    /**
     * Integrated loudness of interleaved samples, in LUFS.
     *
     * K-weighted, in 400 ms blocks overlapping by three quarters, with the absolute -70 gate and the
     * relative -10 gate applied in that order, which is what the standard asks for.
     */
    fun integratedLufs(samples: FloatArray, sampleRate: Int, channels: Int): Double {
        if (samples.isEmpty() || sampleRate <= 0 || channels <= 0) return Double.NEGATIVE_INFINITY
        val frames = samples.size / channels
        if (frames <= 0) return Double.NEGATIVE_INFINITY

        val shelf = Biquad.highShelf(sampleRate)
        val highPass = Biquad.highPass(sampleRate)
        val weighted = FloatArray(samples.size)
        for (channel in 0 until channels) {
            var shelfState = BiquadState()
            var passState = BiquadState()
            var index = channel
            while (index < samples.size) {
                val first = shelf.process(samples[index], shelfState)
                weighted[index] = highPass.process(first, passState)
                index += channels
            }
        }

        val blockFrames = maxOf(1, sampleRate * BLOCK_MS / 1000)
        val stepFrames = maxOf(1, sampleRate * STEP_MS / 1000)
        if (frames < blockFrames) return blockLoudness(weighted, 0, frames, channels)

        val blockLoudness = ArrayList<Double>()
        var start = 0
        while (start + blockFrames <= frames) {
            val value = blockLoudness(weighted, start, blockFrames, channels)
            if (value.isFinite()) blockLoudness.add(value)
            start += stepFrames
        }
        if (blockLoudness.isEmpty()) return Double.NEGATIVE_INFINITY

        // Absolute gate first: anything under -70 LUFS is silence, not quiet music.
        val aboveAbsolute = blockLoudness.filter { it > SILENCE_LUFS }
        if (aboveAbsolute.isEmpty()) return Double.NEGATIVE_INFINITY

        // Then the relative gate: blocks more than 10 LU below the ungated average are dropped, so a
        // long quiet passage cannot drag the whole track's level down.
        val ungated = meanLoudness(aboveAbsolute)
        val relativeGate = ungated - 10.0
        val aboveRelative = aboveAbsolute.filter { it > relativeGate }
        return if (aboveRelative.isEmpty()) ungated else meanLoudness(aboveRelative)
    }

    /** The loudness of one block of already weighted samples, in LUFS. */
    private fun blockLoudness(weighted: FloatArray, startFrame: Int, frames: Int, channels: Int): Double {
        var sum = 0.0
        for (channel in 0 until channels) {
            var channelSum = 0.0
            var frame = startFrame
            val end = startFrame + frames
            while (frame < end) {
                val value = weighted[frame * channels + channel]
                channelSum += value.toDouble() * value.toDouble()
                frame++
            }
            sum += channelSum / frames
        }
        if (sum <= 0.0) return Double.NEGATIVE_INFINITY
        return -0.691 + 10.0 * log10(sum)
    }

    private fun meanLoudness(values: List<Double>): Double {
        var total = 0.0
        for (value in values) total += 10.0.pow((value + 0.691) / 10.0)
        val mean = total / values.size
        if (mean <= 0.0) return Double.NEGATIVE_INFINITY
        return -0.691 + 10.0 * log10(mean)
    }

    private class BiquadState {
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
    }

    /** The two filters the K-weighting curve is made of, built for the rate of the samples at hand. */
    private class Biquad(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double
    ) {
        fun process(input: Float, state: BiquadState): Float {
            val x = input.toDouble()
            val y = b0 * x + b1 * state.x1 + b2 * state.x2 - a1 * state.y1 - a2 * state.y2
            state.x2 = state.x1
            state.x1 = x
            state.y2 = state.y1
            state.y1 = y
            return y.toFloat()
        }

        companion object {
            /** The shelf that lifts the top end, from the standard's own numbers. */
            fun highShelf(sampleRate: Int): Biquad {
                val f0 = 1681.974450955533
                val gainDb = 3.999843853973347
                val q = 0.7071752369554196
                val k = tan(PI * f0 / sampleRate)
                val vh = 10.0.pow(gainDb / 20.0)
                val vb = vh.pow(0.4996667741545416)
                val a0 = 1.0 + k / q + k * k
                return Biquad(
                    b0 = (vh + vb * k / q + k * k) / a0,
                    b1 = 2.0 * (k * k - vh) / a0,
                    b2 = (vh - vb * k / q + k * k) / a0,
                    a1 = 2.0 * (k * k - 1.0) / a0,
                    a2 = (1.0 - k / q + k * k) / a0
                )
            }

            /** The high pass at the bottom, which takes out rumble the ear does not hear as level. */
            fun highPass(sampleRate: Int): Biquad {
                val f0 = 38.13547087602444
                val q = 0.5003270373238773
                val k = tan(PI * f0 / sampleRate)
                val a0 = 1.0 + k / q + k * k
                return Biquad(
                    b0 = 1.0,
                    b1 = -2.0,
                    b2 = 1.0,
                    a1 = 2.0 * (k * k - 1.0) / a0,
                    a2 = (1.0 - k / q + k * k) / a0
                )
            }
        }
    }
}
