package com.example.audioplayer

import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.data.MediaStoreScanner
import com.example.audioplayer.data.PlaylistRepository
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import android.content.Context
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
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
            // The view model restores its queue and its shuffle on start, so the player has to
            // answer with flows rather than null.
            whenever(player.queue).thenReturn(MutableStateFlow(emptyList()))
            whenever(player.queueIndex).thenReturn(MutableStateFlow(0))
            whenever(player.positionMs).thenReturn(MutableStateFlow(0L))
            whenever(player.durationMs).thenReturn(MutableStateFlow(0L))
            val scanner = mock<MediaStoreScanner>()
            val playlists = mock<PlaylistRepository>()
            whenever(playlists.getAllPlaylists()).thenReturn(flowOf(emptyList()))
            // The view model also reads song counts now, and a Mockito mock answers a flow with
            // null unless it is told what to answer.
            whenever(playlists.getTrackCounts()).thenReturn(flowOf(emptyMap()))
            // A real application context, not a mock: the view model reads the chosen folders and
            // the album art preference through it, and a mock cannot answer a DataStore.
            val context = RuntimeEnvironment.getApplication()
            val viewModel = MainViewModel(repository, player, scanner, playlists, context)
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
            // The view model restores its queue and its shuffle on start, so the player has to
            // answer with flows rather than null.
            whenever(player.queue).thenReturn(MutableStateFlow(emptyList()))
            whenever(player.queueIndex).thenReturn(MutableStateFlow(0))
            whenever(player.positionMs).thenReturn(MutableStateFlow(0L))
            whenever(player.durationMs).thenReturn(MutableStateFlow(0L))
            val scanner = mock<MediaStoreScanner>()
            val playlists = mock<PlaylistRepository>()
            whenever(playlists.getAllPlaylists()).thenReturn(flowOf(emptyList()))
            // The view model also reads song counts now, and a Mockito mock answers a flow with
            // null unless it is told what to answer.
            whenever(playlists.getTrackCounts()).thenReturn(flowOf(emptyMap()))
            // A real application context, not a mock: the view model reads the chosen folders and
            // the album art preference through it, and a mock cannot answer a DataStore.
            val context = RuntimeEnvironment.getApplication()
            val viewModel = MainViewModel(repository, player, scanner, playlists, context)
            assertEquals(PlaybackState.Idle, viewModel.playbackState.value)
        } finally { Dispatchers.resetMain() }
    }
}
