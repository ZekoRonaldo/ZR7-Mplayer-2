package com.example.audioplayer.domain

/**
 * Adding a track to a playlist, and saying plainly what happened.
 *
 * A playlist is a set of tracks in an order, so adding something it already holds must not create a
 * second copy: the screen has to tell him it is already there instead of adding quietly.
 */
object PlaylistAdd {

    enum class Outcome { ADDED, ALREADY_THERE }

    /** Where a new entry goes: after the last one, or at the start of an empty playlist. */
    fun nextPosition(existingPositions: List<Int>): Int =
        (existingPositions.maxOrNull() ?: -1) + 1

    fun outcome(alreadyIn: Boolean): Outcome =
        if (alreadyIn) Outcome.ALREADY_THERE else Outcome.ADDED

    fun message(outcome: Outcome, playlistName: String): String = when (outcome) {
        Outcome.ADDED -> "Added to $playlistName"
        Outcome.ALREADY_THERE -> "Already in $playlistName"
    }
}
