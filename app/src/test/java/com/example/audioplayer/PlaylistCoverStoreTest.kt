package com.example.audioplayer

import com.example.audioplayer.data.PlaylistCoverStore
import org.junit.Test
import kotlin.test.assertEquals

/**
 * A picked picture is stored under the type it actually is, and anything unexpected is stored as the
 * common case rather than refused: a cover is decoration, and a playlist without one is worse than
 * one stored as a jpeg.
 */
class PlaylistCoverStoreTest {

    @Test
    fun `the common picture types keep their own extension`() {
        assertEquals("png", PlaylistCoverStore.extensionFor("image/png"))
        assertEquals("webp", PlaylistCoverStore.extensionFor("image/webp"))
        assertEquals("gif", PlaylistCoverStore.extensionFor("image/gif"))
        assertEquals("jpg", PlaylistCoverStore.extensionFor("image/jpeg"))
    }

    @Test
    fun `an unknown or missing type is stored as the common case`() {
        assertEquals("jpg", PlaylistCoverStore.extensionFor(null))
        assertEquals("jpg", PlaylistCoverStore.extensionFor("application/octet-stream"))
        assertEquals("jpg", PlaylistCoverStore.extensionFor(""))
    }

    @Test
    fun `the type is read without caring about case`() {
        assertEquals("png", PlaylistCoverStore.extensionFor("IMAGE/PNG"))
    }
}
