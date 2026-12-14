package com.example.audioplayer

import com.example.audioplayer.domain.Loudness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * The measurement that replaces the missing ReplayGain tags.
 *
 * A full-scale 1 kHz sine is the reference every loudness meter agrees on: about -3 LUFS in one
 * channel. If this reads that, the filters and the gating are doing what the standard says.
 */
class LoudnessTest {

    private fun sine(amplitude: Double, seconds: Double = 3.0, sampleRate: Int = 48_000): FloatArray {
        val frames = (seconds * sampleRate).toInt()
        return FloatArray(frames) { index ->
            (amplitude * sin(2.0 * PI * 1000.0 * index / sampleRate)).toFloat()
        }
    }

    @Test
    fun `a full scale sine measures about minus three LUFS`() {
        val lufs = Loudness.integratedLufs(sine(1.0), 48_000, 1)
        assertEquals(-3.0, lufs, 0.7)
    }

    @Test
    fun `twenty decibels quieter measures about twenty lower`() {
        val loud = Loudness.integratedLufs(sine(1.0), 48_000, 1)
        val quiet = Loudness.integratedLufs(sine(0.1), 48_000, 1)
        assertEquals(20.0, loud - quiet, 1.0)
    }

    @Test
    fun `stereo at the same level measures about three higher than one channel`() {
        val mono = sine(0.5)
        val stereo = FloatArray(mono.size * 2)
        for (index in mono.indices) {
            stereo[index * 2] = mono[index]
            stereo[index * 2 + 1] = mono[index]
        }
        val difference = Loudness.integratedLufs(stereo, 48_000, 2) - Loudness.integratedLufs(mono, 48_000, 1)
        assertEquals(3.0, difference, 0.7)
    }

    @Test
    fun `silence is not a level, and leaves the gain alone`() {
        val silence = FloatArray(48_000 * 2)
        val lufs = Loudness.integratedLufs(silence, 48_000, 1)
        assertTrue(!lufs.isFinite() || lufs <= Loudness.SILENCE_LUFS)
        assertEquals(1f, Loudness.gainFor(lufs), 0.0001f)
        assertEquals(0.0, Loudness.gainDbFor(lufs), 0.0001)
    }

    @Test
    fun `a track at the target is left exactly as it is`() {
        assertEquals(1f, Loudness.gainFor(Loudness.TARGET_LUFS), 0.0001f)
    }

    @Test
    fun `a quiet track is brought up and a loud one brought down`() {
        assertTrue(Loudness.gainFor(-26.0) > 1f)
        assertTrue(Loudness.gainFor(-10.0) < 1f)
        assertEquals(8.0, Loudness.gainDbFor(-26.0), 0.001)
        assertEquals(-8.0, Loudness.gainDbFor(-10.0), 0.001)
    }

    @Test
    fun `the gain never runs away in either direction`() {
        assertEquals(Loudness.MAX_GAIN_DB, Loudness.gainDbFor(-60.0), 0.001)
        assertEquals(-Loudness.MAX_GAIN_DB, Loudness.gainDbFor(0.0), 0.001)
    }

    @Test
    fun `a very short clip still measures instead of dividing by zero`() {
        val short = sine(1.0, seconds = 0.05)
        val lufs = Loudness.integratedLufs(short, 48_000, 1)
        assertTrue(lufs.isFinite())
    }
}
