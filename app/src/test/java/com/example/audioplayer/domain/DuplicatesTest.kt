package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicatesTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "Amadou Balake",
        durationMs: Long = 214_000L,
        playCount: Int = 0,
        path: String = "/music/" + id + ".mp3"
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Live",
        durationMs = durationMs,
        filePath = path,
        playCount = playCount
    )

    @Test
    fun theSameTitleAndArtistAreOneGroup() {
        val groups = Duplicates.groups(
            listOf(track(1, "Balaya"), track(2, "Balaya", path = "/other/2.mp3"), track(3, "Other"))
        )
        assertEquals(1, groups.size)
        assertEquals(2, groups.single().size)
        assertEquals(1, groups.single().extraCopies)
    }

    @Test
    fun aLiveVersionIsNotACopyOfTheStudioOne() {
        val groups = Duplicates.groups(
            listOf(track(1, "Balaya", durationMs = 214_000L), track(2, "Balaya", durationMs = 380_000L))
        )
        assertTrue(groups.isEmpty())
    }

    @Test
    fun accentsAndCaseDoNotSplitAGroup() {
        val groups = Duplicates.groups(
            listOf(
                track(1, "Nour El Aïn", artist = "Amr Diab"),
                track(2, "nour el ain", artist = "amr diab", path = "/other/2.mp3")
            )
        )
        assertEquals(1, groups.size)
    }

    @Test
    fun theMostPlayedCopyIsTheOneSuggestedToKeep() {
        val group = Duplicates.groups(
            listOf(track(1, "Balaya"), track(2, "Balaya", playCount = 9, path = "/other/2.mp3"))
        ).single()
        assertEquals(2L, Duplicates.keeper(group).id)
        assertEquals(listOf(1L), Duplicates.extras(group).map { it.id })
    }

    @Test
    fun theSummarySaysNothingIsRemovedOnItsOwn() {
        val groups = Duplicates.groups(listOf(track(1, "A"), track(2, "A", path = "/x/2.mp3")))
        assertEquals(
            "1 group of copies, 1 extra copy. Nothing is removed until you say so.",
            Duplicates.summary(groups)
        )
        assertEquals(
            "No duplicates. Every track in the library is the only copy of itself.",
            Duplicates.summary(emptyList())
        )
    }
}
