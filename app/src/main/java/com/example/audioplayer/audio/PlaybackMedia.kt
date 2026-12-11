package com.example.audioplayer.audio

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.audioplayer.domain.Track

/**
 * Builds the player's media items with the metadata the notification, the lock screen and Bluetooth
 * read. A bare MediaItem.fromUri carries none of it, which is why the notification had no title.
 */
object PlaybackMedia {

    fun mediaItemFor(track: Track): MediaItem = MediaItem.Builder()
        .setUri(track.filePath)
        .setMediaId(track.id.toString())
        .setMediaMetadata(metadataFor(track))
        .build()

    fun metadataFor(track: Track): MediaMetadata = MediaMetadata.Builder()
        .setTitle(track.title)
        .setArtist(track.artist)
        .setAlbumTitle(track.album)
        .setArtworkUri(track.albumArtUri?.takeIf { it.isNotBlank() }?.let(Uri::parse))
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .build()
}
