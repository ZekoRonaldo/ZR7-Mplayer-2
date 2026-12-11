package com.example.audioplayer

import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.data.MediaStoreScanner
import com.example.audioplayer.data.PlaylistRepository
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private fun createTrack(id: Long) = Track(
        id = id, title = "Track $id", artist = "Artist", album = "Album",
        durationMs = 180000, filePath = "/storage/emulated/0/Music/Track $id.mp3"
    )

    @Test
    fun `playTrack delegates to player`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = mock<TrackRepository>()
            whenever(repository.getAllTracks()).thenReturn(flowOf(emptyList()))
            val player = mock<PlaybackController>()
            whenever(player.playbackState).thenReturn(MutableStateFlow(PlaybackState.Idle))
            val scanner = mock<MediaStoreScanner>()
            val playlists = mock<PlaylistRepository>()
            whenever(playlists.getAllPlaylists()).thenReturn(flowOf(emptyList()))
            val viewModel = MainViewModel(repository, player, scanner, playlists)
            val track = createTrack(1)
            viewModel.playTrack(track)
            verify(player).loadTrack(track, autoPlay = true)
        } finally { Dispatchers.resetMain() }
    }

    @Test
    fun `playback state starts idle`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = mock<TrackRepository>()
            whenever(repository.getAllTracks()).thenReturn(flowOf(emptyList()))
            val player = mock<PlaybackController>()
            whenever(player.playbackState).thenReturn(MutableStateFlow(PlaybackState.Idle))
            val scanner = mock<MediaStoreScanner>()
            val playlists = mock<PlaylistRepository>()
            whenever(playlists.getAllPlaylists()).thenReturn(flowOf(emptyList()))
            val viewModel = MainViewModel(repository, player, scanner, playlists)
            assertEquals(PlaybackState.Idle, viewModel.playbackState.value)
        } finally { Dispatchers.resetMain() }
    }
}
