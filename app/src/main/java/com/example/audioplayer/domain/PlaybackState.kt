package com.example.audioplayer.domain

sealed class PlaybackState {
    object Idle : PlaybackState()
    data class Playing(val track: Track, val positionMs: Long) : PlaybackState()
    data class Paused(val track: Track, val positionMs: Long) : PlaybackState()
    data class Buffering(val track: Track) : PlaybackState()
    object Completed : PlaybackState()
    data class Error(val message: String) : PlaybackState()
}