package com.example.audioplayer.domain

/**
 * What the home-screen widget shows, worked out away from the widget itself.
 *
 * The widget can only be judged on a phone, so everything that can be decided without a phone is
 * decided here and tested: which layout fits the width it was given, and what the two lines say
 * when something is playing and when nothing is.
 */
object WidgetState {

    /** Below this width there is no room for previous and next as well as the track. */
    const val WIDE_MIN_WIDTH_DP = 220

    enum class Size { SMALL, WIDE }

    fun sizeFor(minWidthDp: Int): Size =
        if (minWidthDp >= WIDE_MIN_WIDTH_DP) Size.WIDE else Size.SMALL

    fun title(track: Track?): String = track?.title ?: "Nothing playing"

    fun subtitle(track: Track?): String =
        track?.let { it.artist.ifBlank { it.album } } ?: "Tap to open the player"

    /** Whether a transport tap has something to act on, or should open the app instead. */
    fun canControl(track: Track?): Boolean = track != null
}
