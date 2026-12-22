package com.example.audioplayer.ui

/**
 * The one character a playlist wears on its card.
 *
 * These come from the phone's own emoji font, so they cost the app nothing: no image files, no
 * downloads, nothing to keep in step with the board. A playlist made before playlists had icons has
 * an empty string here and the card draws the app's own coloured tile for it instead.
 */
object PlaylistEmoji {
    /** What a new playlist starts on, so it has a face before he picks one. */
    const val DEFAULT = "🎵"

    /** The ones offered in the create dialog. A short row, not a whole keyboard. */
    val choices = listOf(
        "🎵", "❤️", "🌴", "💪", "🚗", "🎉",
        "🌸", "🔥", "🌙", "☀️", "🎧", "⭐"
    )
}
