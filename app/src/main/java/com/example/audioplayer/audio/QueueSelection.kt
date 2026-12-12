package com.example.audioplayer.audio


import com.example.audioplayer.domain.Track


/**
 * Which track a queue starts on, and which track a media item belongs to.
 *
 * These are the two places the queue has to be translated: the tapped track into a position in the
 * list, and the player's current media item back into a track once next or previous has moved.
 */

/** Position of the tapped track in the list it was tapped in; 0 when it is not in that list. */
internal fun startIndexFor(tracks: List<Track>, track: Track): Int {
    val index = tracks.indexOfFirst { it.id == track.id }
    return if (index >= 0) index else 0
}


/** The track behind a media item id, or null when the id belongs to no loaded track. */
internal fun trackForMediaId(tracks: List<Track>, mediaId: String?): Track? {
    if (mediaId == null) return null
    return tracks.firstOrNull { it.id.toString() == mediaId }
}
