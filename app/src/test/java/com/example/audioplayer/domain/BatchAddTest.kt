package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchAddTest {

    @Test
    fun countsWhatWasPicked() {
        val outcome = BatchAdd.Outcome(added = 7, skipped = 3)
        assertEquals(10, outcome.total)
    }

    @Test
    fun saysBothNumbersWhenSomeWereAlreadyThere() {
        assertEquals(
            "Added 7 tracks to Road trip. 3 were already there.",
            BatchAdd.message(7, 3, "Road trip")
        )
    }

    @Test
    fun oneTrackIsNotPluralised() {
        assertEquals("Added 1 track to Gym.", BatchAdd.message(1, 0, "Gym"))
        assertEquals("Added 4 tracks to Gym. 1 was already there.", BatchAdd.message(4, 1, "Gym"))
    }

    @Test
    fun allAlreadyThereSaysSoInsteadOfClaimingSuccess() {
        assertEquals("All 3 were already in Gym.", BatchAdd.message(0, 3, "Gym"))
        assertEquals("That track was already in Gym.", BatchAdd.message(0, 1, "Gym"))
    }

    @Test
    fun nothingPickedSaysNothingWasAdded() {
        assertEquals("Nothing to add.", BatchAdd.message(0, 0, "Gym"))
    }
}
