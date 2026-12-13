package com.example.audioplayer.lyrics

/**
 * Turns a track's tags into the artist and title a lyrics site is likely to hold.
 *
 * Tags carry more than a song's name: "Artist feat. Someone", "Artist & Other", "Song - Remastered
 * 2011", "Song (Live)". The lyrics lookup needs the plain form, so both sides are cut back to it
 * before the search. Kept here, away from the network code, so the rules can be tested.
 */
object LyricsMatching {

    private val BRACKETED = Regex("""\s*[\[(].*?[\])]""")

    private val ARTIST_MARKERS = listOf(
        " feat.", " feat ", " ft.", " ft ", " featuring ", " & ", " x "
    )

    /** "Artist feat. Someone" becomes "Artist"; anything already plain is left alone. */
    fun artist(tag: String): String {
        var value = tag
        for (marker in ARTIST_MARKERS) {
            val cut = value.indexOf(marker, ignoreCase = true)
            if (cut > 0) value = value.substring(0, cut)
        }
        return value.trim().ifBlank { tag.trim() }
    }

    /** "Song - Remastered 2011" and "Song (Live)" both become "Song". */
    fun title(tag: String): String {
        val withoutDash = tag.substringBefore(" - ")
        val withoutBrackets = withoutDash.replace(BRACKETED, "")
        return withoutBrackets.trim().ifBlank { tag.trim() }
    }
}
