package com.example.audioplayer

import com.example.audioplayer.domain.MetadataInference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * What can be worked out from a name and a folder, and what cannot.
 *
 * Every value here becomes a suggestion, never a fact, so the rules have to be conservative: it is
 * better to suggest nothing than to put the wrong artist on a track.
 */
class MetadataInferenceTest {

    @Test
    fun `artist and title from a name with a dash`() {
        val (artist, title) = MetadataInference.fromFileName("Amr Diab - Nour El Ain.mp3")
        assertEquals("Amr Diab", artist?.value)
        assertEquals("Nour El Ain", title?.value)
    }

    @Test
    fun `a leading track number is dropped`() {
        val (artist, title) = MetadataInference.fromFileName("01 - Fairuz - Li Beirut.flac")
        assertEquals("Fairuz", artist?.value)
        assertEquals("Li Beirut", title?.value)
    }

    @Test
    fun `the last separator splits artist from title`() {
        val (artist, title) = MetadataInference.fromFileName("Fairuz - Live at Baalbeck - Li Beirut.mp3")
        assertEquals("Live at Baalbeck", artist?.value)
        assertEquals("Li Beirut", title?.value)
    }

    @Test
    fun `a name with no dash suggests a title but no artist`() {
        val (artist, title) = MetadataInference.fromFileName("01 Nour El Ain.mp3")
        assertNull(artist)
        assertEquals("Nour El Ain", title?.value)
    }

    @Test
    fun `a bracketed note is dropped from the name`() {
        val (_, title) = MetadataInference.fromFileName("Fairuz - Li Beirut (Live).mp3")
        assertEquals("Li Beirut", title?.value)
    }

    @Test
    fun `a numeric left side is not taken as an artist`() {
        val (artist, _) = MetadataInference.fromFileName("02 - Nour El Ain.mp3")
        assertNull(artist)
    }

    @Test
    fun `an empty name suggests nothing`() {
        val (artist, title) = MetadataInference.fromFileName("")
        assertNull(artist)
        assertNull(title)
    }

    @Test
    fun `the folder above the file suggests an artist and the file's folder an album`() {
        val (artist, album) = MetadataInference.fromFolder("Music/Amr Diab/Nour El Ain")
        assertEquals("Amr Diab", artist?.value)
        assertEquals("Nour El Ain", album?.value)
    }

    @Test
    fun `a single folder suggests an album and no artist`() {
        val (artist, album) = MetadataInference.fromFolder("WhatsApp Audio")
        assertNull(artist)
        assertEquals("WhatsApp Audio", album?.value)
    }

    @Test
    fun `every suggestion carries its reason`() {
        val (artist, _) = MetadataInference.fromFileName("Fairuz - Li Beirut.mp3")
        assertNotNull(artist)
        assertEquals(true, artist?.reason?.isNotBlank())
        assertEquals(true, (artist?.confidence ?: 0) in 1..100)
    }
}
