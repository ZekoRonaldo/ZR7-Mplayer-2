package com.example.audioplayer.audio

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.audioplayer.domain.Track

/**
 * Builds the media item for a track, with the metadata the media session needs.
 *
 * The session publishes its notification from the current media item, so the title, artist, album
 * and artwork have to travel with it; the URI alone would leave the notification blank.
 */
internal fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(filePath)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri?.let { Uri.parse(it) })
            .build()
    )
    .build()
