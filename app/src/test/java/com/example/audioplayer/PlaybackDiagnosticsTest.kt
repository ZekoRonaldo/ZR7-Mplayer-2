package com.example.audioplayer

import com.example.audioplayer.audio.diagnosticsLine
import org.junit.Assert.assertEquals
import org.junit.Test

/** The diagnostics line has to name the route and what that route holds, or it tells us nothing. */
class PlaybackDiagnosticsTest {

    @Test
    fun theLineNamesThePathAndTheQueue() {
        val line = diagnosticsLine(
            path = "session",
            queueSize = 12,
            startIndex = 4,
            itemCount = 12,
            currentIndex = 5
        )

        assertEquals("path=session queue=12 start=4 items=12 at=5", line)
    }

    @Test
    fun aSingleItemIsVisibleAsASingleItem() {
        val line = diagnosticsLine(
            path = "in-process",
            queueSize = 1,
            startIndex = 0,
            itemCount = 1,
            currentIndex = 0
        )

        assertEquals("path=in-process queue=1 start=0 items=1 at=0", line)
    }
}
