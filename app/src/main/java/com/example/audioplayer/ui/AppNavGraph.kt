package com.example.audioplayer.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

object Screens {
    const val Library = "library"
    const val NowPlaying = "now_playing"
    const val Playlists = "playlists"
    const val Equalizer = "equalizer"
    const val Settings = "settings"
    const val PlaylistDetail = "playlist_detail"
    const val SleepTimer = "sleep_timer"
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val viewModel: MainViewModel = hiltViewModel()
    Scaffold(bottomBar = { MiniPlayer(viewModel) }) { padding ->
        NavHost(navController = navController, startDestination = Screens.Library, modifier = Modifier.padding(padding)) {
            composable(Screens.Library) { LibraryScreen(viewModel) }
            composable(Screens.NowPlaying) { NowPlayingScreen() }
            composable(Screens.Playlists) { PlaylistScreen(viewModel) }
            composable(Screens.Equalizer) { EqualizerScreen() }
            composable(Screens.Settings) { SettingsScreen(onSleepTimerClick = { navController.navigate(Screens.SleepTimer) }) }
            composable(Screens.SleepTimer) { SleepTimerScreen() }
            composable(Screens.PlaylistDetail) { PlaylistDetailScreen(0L, viewModel) }
        }
    }
}
