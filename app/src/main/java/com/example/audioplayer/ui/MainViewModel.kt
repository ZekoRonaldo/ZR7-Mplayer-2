package com.example.audioplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.data.MediaStoreScanner
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.data.TrackRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val trackRepository: TrackRepository,
    private val exoPlayer: PlaybackController,
    private val mediaStoreScanner: MediaStoreScanner
) : ViewModel() {

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val positionMs: StateFlow<Long> = exoPlayer.positionMs
    val durationMs: StateFlow<Long> = exoPlayer.durationMs

    init {
        viewModelScope.launch {
            exoPlayer.playbackState.collect { _playbackState.value = it }
        }
        loadTracks()
    }

    fun loadTracks() {
        viewModelScope.launch {
            _isLoading.value = true
            trackRepository.getAllTracks().collect { entities ->
                _tracks.value = entities.map { e ->
                    Track(
                        id = e.id,
                        title = e.title,
                        artist = e.artist,
                        album = e.album,
                        durationMs = e.durationMs,
                        filePath = e.filePath,
                        albumArtUri = e.albumArtUri,
                        genre = e.genre,
                        dateAdded = e.dateAdded,
                        isFavorite = e.isFavorite
                    )
                }
                _isLoading.value = false
            }
        }
    }

    /** Reads the device library from MediaStore and replaces what is stored locally. */
    fun scanLibrary() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val scanned = mediaStoreScanner.scan()
                trackRepository.replaceAllTracks(scanned)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun playTrack(track: Track) {
        exoPlayer.loadTrack(track, autoPlay = true)
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
    }

    fun seekToNext() {
        exoPlayer.seekToNext()
    }

    fun seekToPrevious() {
        exoPlayer.seekToPrevious()
    }

    fun togglePlayback() {
        when (val state = exoPlayer.playbackState.value) {
            is PlaybackState.Playing -> exoPlayer.pause()
            is PlaybackState.Paused -> exoPlayer.play()
            else -> { /* do nothing */ }
        }
    }
}

