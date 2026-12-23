package com.example.audioplayer

import com.example.audioplayer.ui.SEARCH_ALBUM
import com.example.audioplayer.ui.SEARCH_ARTIST
import com.example.audioplayer.ui.SEARCH_FOLDER
import com.example.audioplayer.ui.browseRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The crash that shipped in the first build handed over: the Quick Access tiles ask for the whole
 * list of artists or albums, which reached the route builder as an empty name, and an empty path
 * segment matches no destination, so navigation threw and the app died on the tap.
 */
@RunWith(RobolectricTestRunner::class)
class BrowseRouteTest {

    @Test
    fun aBlankNameGoesToTheKindOnlyRoute() {
        assertEquals("browse_kind/artist", browseRoute(SEARCH_ARTIST, ""))
        assertEquals("browse_kind/album", browseRoute(SEARCH_ALBUM, ""))
        assertEquals("browse_kind/folder", browseRoute(SEARCH_FOLDER, "   "))
    }

    @Test
    fun aNamedItemKeepsItsOwnRoute() {
        assertEquals("browse_target/artist/Amr%20Diab", browseRoute(SEARCH_ARTIST, "Amr Diab"))
        assertEquals("browse_target/album/Tamally%20Maak", browseRoute(SEARCH_ALBUM, "Tamally Maak"))
    }

    @Test
    fun noRouteEverCarriesAnEmptySegment() {
        val kinds = listOf(SEARCH_ARTIST, SEARCH_ALBUM, SEARCH_FOLDER)
        val names = listOf("", " ", "Amr Diab", "AC/DC", "Unknown artist")
        for (kind in kinds) {
            for (name in names) {
                val route = browseRoute(kind, name)
                assertFalse(route, route.endsWith("/"))
                assertFalse(route, route.contains("//"))
            }
        }
    }
}
