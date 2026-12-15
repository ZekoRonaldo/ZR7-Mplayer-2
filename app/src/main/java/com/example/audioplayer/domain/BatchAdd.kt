package com.example.audioplayer.domain

/**
 * What happened when several tracks were put into a playlist at once.
 *
 * Picking ten tracks and finding three of them already there is normal, so the answer has to say
 * both numbers. Saying only "added" would hide the three, and saying only "already there" would
 * make the other seven look lost.
 */
object BatchAdd {

    data class Outcome(val added: Int, val skipped: Int) {
        val total: Int get() = added + skipped
    }

    fun message(added: Int, skipped: Int, playlistName: String): String {
        if (added == 0 && skipped == 0) return "Nothing to add."
        if (added == 0) {
            return if (skipped == 1) {
                "That track was already in " + playlistName + "."
            } else {
                "All " + skipped + " were already in " + playlistName + "."
            }
        }
        val put = if (added == 1) {
            "Added 1 track to " + playlistName + "."
        } else {
            "Added " + added + " tracks to " + playlistName + "."
        }
        if (skipped == 0) return put
        val left = if (skipped == 1) "1 was already there." else skipped.toString() + " were already there."
        return put + " " + left
    }
}
