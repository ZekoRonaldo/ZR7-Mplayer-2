package com.example.audioplayer.domain

/**
 * The queue edits, worked out as plain lists so they can be tested without a player.
 *
 * Every edit answers two things: the queue afterwards, and which item is playing afterwards. That
 * second answer is the part that goes wrong quietly: removing the track above the one playing must
 * not make the player jump to the track below it.
 */
object QueueEdits {

    /** The queue and the index that is playing, after an edit. */
    data class Edited(val queue: List<Track>, val currentIndex: Int)

    /** Puts [track] straight after the one playing, which is where "play next" belongs. */
    fun insertNext(queue: List<Track>, currentIndex: Int, track: Track): Edited {
        if (queue.isEmpty()) return Edited(listOf(track), 0)
        val at = (currentIndex + 1).coerceIn(0, queue.size)
        val updated = queue.toMutableList().apply { add(at, track) }
        val current = if (at <= currentIndex) currentIndex + 1 else currentIndex
        return Edited(updated, current.coerceIn(0, updated.lastIndex))
    }

    /**
     * Drops one item.
     *
     * Removing something above the playing track keeps him on the same track; removing the playing
     * track moves on to what took its place, or back one when it was the last.
     */
    fun remove(queue: List<Track>, currentIndex: Int, index: Int): Edited {
        if (index !in queue.indices) return Edited(queue, currentIndex)
        val updated = queue.toMutableList().apply { removeAt(index) }
        if (updated.isEmpty()) return Edited(emptyList(), -1)
        val current = when {
            index < currentIndex -> currentIndex - 1
            index > currentIndex -> currentIndex
            else -> index.coerceAtMost(updated.lastIndex)
        }
        return Edited(updated, current.coerceIn(0, updated.lastIndex))
    }

    /** Moves one item, and keeps the playing item playing wherever it lands. */
    fun move(queue: List<Track>, currentIndex: Int, from: Int, to: Int): Edited {
        if (from !in queue.indices || to !in queue.indices || from == to) {
            return Edited(queue, currentIndex)
        }
        val updated = queue.toMutableList()
        val moved = updated.removeAt(from)
        updated.add(to, moved)
        val current = when {
            currentIndex == from -> to
            from < currentIndex && to >= currentIndex -> currentIndex - 1
            from > currentIndex && to <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        return Edited(updated, current.coerceIn(0, updated.lastIndex))
    }
}
