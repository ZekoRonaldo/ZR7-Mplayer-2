package com.example.audioplayer.audio


/**
 * One line describing what the playback path is doing, shown on the Now Playing screen.
 *
 * The device is the only place this seam can be judged, and from a phone there is no logcat, so the
 * screen says which route is live and what the player on that route actually holds.
 */
internal fun diagnosticsLine(
    path: String,
    queueSize: Int,
    startIndex: Int,
    itemCount: Int,
    currentIndex: Int
): String = "path=$path queue=$queueSize start=$startIndex items=$itemCount at=$currentIndex"

