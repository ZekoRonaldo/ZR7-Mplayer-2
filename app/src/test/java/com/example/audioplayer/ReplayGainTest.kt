package com.example.audioplayer

import com.example.audioplayer.domain.ReplayGain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Reading the gain a file says it has.
 *
 * Nothing here measures audio: the point is that a file which says nothing is left alone, and a
 * file that says "-6.30 dB" is understood rather than half-read.
 */
class ReplayGainTest {

    @Test
    fun `a decibel value is read`() {
        assertEquals(-6.3f, ReplayGain.parseGain("-6.30 dB"))
        assertEquals(2.1f, ReplayGain.parseGain("+2.1 dB"))
    }

    @Test
    fun `a value that is not a number is ignored`() {
        assertNull(ReplayGain.parseGain("loud"))
        assertNull(ReplayGain.parseGain(""))
        assertNull(ReplayGain.parseGain(null))
    }

    @Test
    fun `six decibels down is about half the volume`() {
        val factor = ReplayGain.factor(-6.0f)
        assertTrue(factor > 0.49f && factor < 0.51f)
    }

    @Test
    fun `no gain in the file is reported as none`() {
        assertNull(ReplayGain.trackGain(ByteArray(64)))
    }

    @Test
    fun `an ID3 TXXX frame carries the gain`() {
        val value = "REPLAYGAIN_TRACK_GAIN\u0000-6.30 dB"
        val body = value.toByteArray(Charsets.ISO_8859_1)
        val frame = ArrayList<Byte>()
        frame.addAll("TXXX".toByteArray(Charsets.ISO_8859_1).toList())
        val size = body.size
        frame.add(((size shr 24) and 0xFF).toByte())
        frame.add(((size shr 16) and 0xFF).toByte())
        frame.add(((size shr 8) and 0xFF).toByte())
        frame.add((size and 0xFF).toByte())
        frame.add(0)
        frame.add(0)
        frame.addAll(body.toList())

        val header = ArrayList<Byte>()
        header.addAll("ID3".toByteArray(Charsets.ISO_8859_1).toList())
        header.add(3)
        header.add(0)
        header.add(0)
        header.addAll(listOf(0, 0, 0, 0).map { it.toByte() })

        val bytes = (header + frame).toByteArray()
        assertEquals(-6.3f, ReplayGain.trackGain(bytes))
    }

    @Test
    fun `a Vorbis comment carries the gain`() {
        val text = "artist=Someone\u0000REPLAYGAIN_TRACK_GAIN=-3.25 dB\u0000"
        val bytes = text.toByteArray(Charsets.ISO_8859_1)
        assertEquals(-3.25f, ReplayGain.trackGain(bytes))
    }

    @Test
    fun `a Vorbis comment with no gain reports none`() {
        val bytes = "artist=Someone\u0000title=A Track\u0000".toByteArray(Charsets.ISO_8859_1)
        assertNull(ReplayGain.trackGain(bytes))
    }
}
