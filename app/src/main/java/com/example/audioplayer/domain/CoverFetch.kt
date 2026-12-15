package com.example.audioplayer.domain

/**
 * Finding covers for the albums that have none.
 *
 * A bulk pass is only worth having if it says what it is doing and can be stopped. A hundred albums
 * with no cover is a long run, and a run he cannot see is one he cannot trust, so the pass counts
 * what it has done and reports what it kept.
 */
object CoverFetch {

    /** One album, as the pass needs to see it: what to search for, and whether it needs anything. */
    data class Album(
        val key: String,
        val artist: String,
        val album: String,
        val hasCover: Boolean
    )

    /** The albums with no cover, in the order the library lists them. */
    fun missing(albums: List<Album>): List<Album> = albums.filter { !it.hasCover }

    /** "12 of 40 albums", or the line for a library that needs nothing. */
    fun progressLabel(done: Int, total: Int): String =
        if (total == 0) {
            "Every album already has a cover."
        } else {
            done.toString() + " of " + total + " albums"
        }

    /** What the pass ended with, in plain words. A pass that kept nothing says so. */
    fun summary(kept: Int, tried: Int, stopped: Boolean): String {
        if (tried == 0) return "Every album already has a cover."
        val albums = if (tried == 1) "1 album" else tried.toString() + " albums"
        val covers = if (kept == 1) "1 cover" else kept.toString() + " covers"
        if (stopped) {
            return "Stopped after " + albums + ", having kept " + covers + "."
        }
        if (kept == 0) {
            return "Looked at " + albums + " and found no cover for them."
        }
        return "Kept " + covers + " for " + albums + " that had none."
    }
}

/** How a bulk cover pass is going, so the screen can say it and offer to stop it. */
data class CoverFetchState(
    val done: Int,
    val total: Int,
    val kept: Int,
    val finished: Boolean,
    val message: String?
)
