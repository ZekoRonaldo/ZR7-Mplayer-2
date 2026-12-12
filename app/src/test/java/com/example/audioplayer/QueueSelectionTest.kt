package com.example.audioplayer

import com.example.audioplayer.audio.startIndexFor
import com.example.audioplayer.audio.trackForMediaId
import com.example.audioplayer.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The queue is what gives next and previous somewhere to go, so the tapped track has to resolve to
 * its position in the list, and the player's media item back to a track once it moves.
 */
class QueueSelectionTest {

    private fun track(id: Long) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        durationMs = 180000L,
        filePath = "/music/track$id.mp3"
    )

    private val queue = listOf(track(1), track(2), track(3))

    @Test
    fun tappedTrackResolvesToItsPositionInTheList() {
        assertEquals(0, startIndexFor(queue, track(1)))
        assertEquals(1, startIndexFor(queue, track(2)))
        assertEquals(2, startIndexFor(queue, track(3)))
    }

    @Test
    fun trackOutsideTheListStartsAtTheBeginning() {
        assertEquals(0, startIndexFor(queue, track(99)))
        assertEquals(0, startIndexFor(emptyList(), track(1)))
    }

    @Test
    fun mediaIdMapsBackToItsTrack() {
        assertEquals("Track 2", trackForMediaId(queue, "2")?.title)
        assertEquals(3L, trackForMediaId(queue, "3")?.id)
    }

    @Test
    fun unknownOrMissingMediaIdMapsToNoTrack() {
        assertNull(trackForMediaId(queue, "99"))
        assertNull(trackForMediaId(queue, null))
        assertNull(trackForMediaId(emptyList(), "1"))
    }
}
