package com.example.audioplayer

import com.example.audioplayer.data.PlaylistCoverStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A picked cover is only kept when it is really a picture.
 *
 * The picker usually hands over an image, but not always, and a file that is not one used to be
 * copied anyway and then drawn as nothing. These are the first bytes of each format the app draws.
 */
class PlaylistCoverCheckTest {

    @Test
    fun `a jpeg is a picture`() {
        assertTrue(PlaylistCoverStore.isPicture(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00)))
    }

    @Test
    fun `a png is a picture`() {
        assertTrue(
            PlaylistCoverStore.isPicture(
                byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D)
            )
        )
    }

    @Test
    fun `a gif is a picture`() {
        assertTrue(PlaylistCoverStore.isPicture("GIF89a".toByteArray()))
    }

    @Test
    fun `a webp is a picture`() {
        val head = "RIFF".toByteArray() + byteArrayOf(0, 0, 0, 0) + "WEBP".toByteArray()
        assertTrue(PlaylistCoverStore.isPicture(head))
    }

    @Test
    fun `a text file is not a picture`() {
        assertFalse(PlaylistCoverStore.isPicture("#EXTM3U\nsong.mp3".toByteArray()))
    }

    @Test
    fun `an empty or very short file is not a picture`() {
        assertFalse(PlaylistCoverStore.isPicture(ByteArray(0)))
        assertFalse(PlaylistCoverStore.isPicture(byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
    }
}
