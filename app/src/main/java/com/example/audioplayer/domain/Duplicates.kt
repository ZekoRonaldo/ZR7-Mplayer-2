package com.example.audioplayer.domain

import java.text.Normalizer

/**
 * The same recording twice in the library.
 *
 * Two files are only called copies when the title and the artist match and their lengths are close:
 * a live version and a studio version share a name but not a length, so they are left alone. The
 * finder never removes anything by itself. It shows the groups, says which copy looks like the one
 * to keep, and waits.
 */
object Duplicates {

    /** How far two files' lengths may differ and still be the same recording. */
    const val DURATION_TOLERANCE_MS = 3_000L

    data class Group(val title: String, val artist: String, val copies: List<Track>) {
        val size: Int get() = copies.size
        val extraCopies: Int get() = (copies.size - 1).coerceAtLeast(0)
    }

    /** Every group of copies, in title order. A track that appears once is not a group. */
    fun groups(tracks: List<Track>): List<Group> {
        val buckets = LinkedHashMap<String, MutableList<Track>>()
        tracks.forEach { track ->
            val key = normalise(track.title) + "|" + normalise(track.artist)
            buckets.getOrPut(key) { mutableListOf() }.add(track)
        }
        val found = ArrayList<Group>()
        buckets.values.forEach { bucket ->
            if (bucket.size < 2) return@forEach
            val sorted = bucket.sortedBy { it.durationMs }
            var run = mutableListOf<Track>()
            val runs = ArrayList<MutableList<Track>>()
            sorted.forEach { track ->
                if (run.isEmpty() ||
                    track.durationMs - run.last().durationMs <= DURATION_TOLERANCE_MS
                ) {
                    run.add(track)
                } else {
                    runs.add(run)
                    run = mutableListOf(track)
                }
            }
            if (run.isNotEmpty()) runs.add(run)
            runs.filter { it.size > 1 }.forEach { copies ->
                found.add(
                    Group(
                        title = copies.first().title,
                        artist = copies.first().artist,
                        copies = copies.sortedBy { it.id }
                    )
                )
            }
        }
        return found.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { group: Group -> group.title }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { group: Group -> group.artist }
        )
    }

    /**
     * The copy that looks worth keeping: the one he has played most, then the longest, then the one
     * the library has had longest. It is a suggestion the screen offers, never a decision it takes.
     */
    fun keeper(group: Group): Track =
        group.copies.maxWithOrNull(
            compareBy<Track> { it.playCount }
                .thenBy { it.durationMs }
                .thenByDescending { it.id }
        ) ?: group.copies.first()

    /** The other copies in the group. */
    fun extras(group: Group): List<Track> = group.copies.filter { it.id != keeper(group).id }

    /** What the screen says above the list. */
    fun summary(groups: List<Group>): String {
        if (groups.isEmpty()) {
            return "No duplicates. Every track in the library is the only copy of itself."
        }
        val extras = groups.sumOf { it.extraCopies }
        val groupsText = if (groups.size == 1) {
            "1 group of copies"
        } else {
            groups.size.toString() + " groups of copies"
        }
        val extrasText = if (extras == 1) "1 extra copy" else extras.toString() + " extra copies"
        return groupsText + ", " + extrasText + ". Nothing is removed until you say so."
    }

    /** Case, accents and spacing, so "Nour El Aïn" and "nour el ain" land in the same group. */
    fun normalise(text: String): String {
        val decomposed = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        val withoutMarks = buildString {
            decomposed.forEach { character ->
                val type = Character.getType(character)
                if (type != Character.NON_SPACING_MARK.toInt() &&
                    type != Character.COMBINING_SPACING_MARK.toInt()
                ) {
                    append(character)
                }
            }
        }
        return withoutMarks.replace(Regex("\\s+"), " ").trim()
    }
}
