package com.example.audioplayer.domain

/**
 * Lists he builds himself out of rules.
 *
 * A rule is a field, a comparison and a value: "rating is at least 4", "genre contains rock",
 * "times played is at most 0". Rules are read against the tracks already in memory, so a list costs
 * nothing to keep and nothing to change: there is no second index that can fall out of step with
 * the library, and nothing about his files is touched.
 */
object CustomLists {

    enum class Field(val id: String, val label: String) {
        TITLE("title", "Title"),
        ARTIST("artist", "Artist"),
        ALBUM("album", "Album"),
        GENRE("genre", "Genre"),
        RATING("rating", "Rating"),
        PLAY_COUNT("play_count", "Times played"),
        FAVOURITE("favourite", "Favourite");

        val isNumeric: Boolean get() = this == RATING || this == PLAY_COUNT
    }

    enum class Match(val id: String, val label: String) {
        CONTAINS("contains", "contains"),
        IS("is", "is"),
        AT_LEAST("at_least", "is at least"),
        AT_MOST("at_most", "is at most");

        companion object {
            fun of(id: String?): Match? = values().firstOrNull { it.id == id }
        }
    }

    data class Rule(val field: Field, val match: Match, val value: String)

    data class CustomList(
        val id: String,
        val name: String,
        val rules: List<Rule>,
        val matchAll: Boolean
    ) {
        val summary: String
            get() {
                if (rules.isEmpty()) return "No rules yet"
                val joined = rules.joinToString(if (matchAll) " and " else " or ") {
                    it.field.label + " " + it.match.label + " " + it.value
                }
                return if (matchAll) joined else "any of: " + joined
            }
    }

    /** Whether one rule holds for one track. A rule that cannot be read matches nothing. */
    fun matches(track: Track, rule: Rule): Boolean {
        val wanted = LibrarySearch.normalize(rule.value)
        if (wanted.isEmpty()) return false
        return when (rule.field) {
            Field.TITLE -> compareText(track.title, rule.match, wanted)
            Field.ARTIST -> compareText(track.artist, rule.match, wanted)
            Field.ALBUM -> compareText(track.album, rule.match, wanted)
            Field.GENRE -> compareText(track.genre.orEmpty(), rule.match, wanted)
            Field.RATING -> compareNumber(track.rating.toLong(), rule.match, wanted)
            Field.PLAY_COUNT -> compareNumber(track.playCount.toLong(), rule.match, wanted)
            Field.FAVOURITE -> when (rule.match) {
                Match.IS -> track.isFavorite == isYes(wanted)
                else -> false
            }
        }
    }

    /**
     * The tracks a list holds, in title order.
     *
     * A list with no rules holds nothing rather than everything: a list that quietly showed the
     * whole library would look like it worked when it does not.
     */
    fun tracks(list: CustomList, tracks: List<Track>): List<Track> {
        if (list.rules.isEmpty()) return emptyList()
        return tracks
            .filter { track ->
                if (list.matchAll) {
                    list.rules.all { matches(track, it) }
                } else {
                    list.rules.any { matches(track, it) }
                }
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    /** What is wrong with a list he is about to save, or null when it can be saved. */
    fun problem(name: String, rules: List<Rule>): String? {
        if (name.trim().isEmpty()) return "A list needs a name."
        if (rules.isEmpty()) return "A list needs at least one rule."
        rules.forEach { rule ->
            if (rule.value.trim().isEmpty()) return "Every rule needs a value."
            if (rule.field.isNumeric && rule.value.trim().toLongOrNull() == null) {
                return rule.field.label + " needs a number, not " + rule.value.trim() + "."
            }
            if (rule.field == Field.FAVOURITE && !isYesOrNo(rule.value)) {
                return "Favourite is either yes or no."
            }
        }
        return null
    }

    private fun compareText(value: String, match: Match, wanted: String): Boolean {
        val have = LibrarySearch.normalize(value)
        return when (match) {
            Match.IS -> have == wanted
            Match.CONTAINS -> have.contains(wanted)
            Match.AT_LEAST -> have >= wanted
            Match.AT_MOST -> have <= wanted
        }
    }

    private fun compareNumber(value: Long, match: Match, wanted: String): Boolean {
        val number = wanted.toLongOrNull() ?: return false
        return when (match) {
            Match.AT_LEAST -> value >= number
            Match.AT_MOST -> value <= number
            Match.IS -> value == number
            Match.CONTAINS -> value.toString().contains(number.toString())
        }
    }

    private fun isYes(value: String): Boolean =
        value == "yes" || value == "true" || value == "1"

    private fun isYesOrNo(value: String): Boolean {
        val wanted = LibrarySearch.normalize(value)
        return wanted == "yes" || wanted == "no" || wanted == "true" || wanted == "false"
    }
}
