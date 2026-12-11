package com.example.audioplayer

import com.example.audioplayer.audio.PlaybackMedia
import com.example.audioplayer.audio.PlaybackNotification
import com.example.audioplayer.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The notification and the lock screen read their title, artist and artwork from the media item
 * metadata. A bare MediaItem.fromUri carries none of it, which is why the notification was blank.
 */
class PlaybackMediaTest {

    private fun track(artUri: String? = "content://media/external/audio/albumart/7") = Track(
        id = 7L,
        title = "Song title",
        artist = "Song artist",
        album = "Song album",
        durationMs = 210000L,
        filePath = "/music/song.mp3",
        albumArtUri = artUri
    )

    @Test
    fun metadataCarriesTitleArtistAndAlbum() {
        val metadata = PlaybackMedia.metadataFor(track())

        assertEquals("Song title", metadata.title)
        assertEquals("Song artist", metadata.artist)
        assertEquals("Song album", metadata.albumTitle)
    }

    @Test
    fun metadataCarriesArtworkWhenTheTrackHasIt() {
        val metadata = PlaybackMedia.metadataFor(track())

        assertEquals("content://media/external/audio/albumart/7", metadata.artworkUri.toString())
    }

    @Test
    fun metadataHasNoArtworkWhenTheTrackHasNone() {
        val metadata = PlaybackMedia.metadataFor(track(artUri = null))

        assertNull(metadata.artworkUri)
    }

    @Test
    fun mediaItemUsesTheTrackFileAndItsMetadata() {
        val item = PlaybackMedia.mediaItemFor(track())

        assertEquals("/music/song.mp3", item.localConfiguration?.uri.toString())
        assertEquals("Song title", item.mediaMetadata.title)
        assertEquals("7", item.mediaId)
    }

    @Test
    fun notificationContentNamesTheTrack() {
        val (title, text) = PlaybackNotification.contentFor(track())

        assertEquals("Song title", title)
        assertEquals("Song artist", text)
    }

    @Test
    fun notificationContentWithoutATrackIsExplicit() {
        val (title, text) = PlaybackNotification.contentFor(null)

        assertEquals("Nothing playing", title)
        assertEquals("Tap to open the player", text)
    }
}
