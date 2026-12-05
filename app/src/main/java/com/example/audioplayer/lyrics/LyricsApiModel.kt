package com.example.audioplayer.lyrics

data class GeniusSongResponse(
    val response: GeniusResponse
)

data class GeniusResponse(
    val song: GeniusSong
)

data class GeniusSong(
    val id: Long,
    val title: String,
    val artist: GeniusArtist,
    val lyrics: String?,
    val url: String?,
    val album: GeniusAlbum?
)

data class GeniusArtist(
    val id: Long,
    val name: String
)

data class GeniusAlbum(
    val id: Long,
    val name: String?,
    val cover_art_url: String?
)