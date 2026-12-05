package com.example.audioplayer.domain

data class Playlist(
    val id: Long = 0,
    val name: String,
    val coverArtUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val trackIds: List<Long> = emptyList()
)

data class PlaylistWithTracks(
    val playlist: Playlist,
    val tracks: List<Track>
)