package com.example.audioplayer.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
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
    val currentRoute by navController.currentBackStackEntryAsState()
    Scaffold(
        containerColor = ZR7Theme.tokens.page,
        bottomBar = {
            Column {
                MiniPlayer(viewModel, onOpenNowPlaying = { navController.navigateTo(Screens.NowPlaying) })
                NavigationBar(
                    containerColor = ZR7Theme.tokens.card,
                    contentColor = ZR7Theme.tokens.textMuted,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute?.destination?.route == Screens.Library,
                        onClick = { navController.navigateTo(Screens.Library) },
                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Library") },
                        label = { Text("Library") }
                    )
                    NavigationBarItem(
                        selected = currentRoute?.destination?.route == Screens.Playlists,
                        onClick = { navController.navigateTo(Screens.Playlists) },
                        icon = { Icon(Icons.Default.QueueMusic, contentDescription = "Playlists") },
                        label = { Text("Playlists") }
                    )
                    NavigationBarItem(
                        selected = currentRoute?.destination?.route == Screens.Equalizer,
                        onClick = { navController.navigateTo(Screens.Equalizer) },
                        icon = { Icon(Icons.Default.Equalizer, contentDescription = "Equalizer") },
                        label = { Text("Equalizer") }
                    )
                    NavigationBarItem(
                        selected = currentRoute?.destination?.route == Screens.Settings,
                        onClick = { navController.navigateTo(Screens.Settings) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screens.Library,
            modifier = Modifier.padding(padding),
            // Short and quiet: a fade with a few pixels of lift, so moving between screens reads as
            // one app rather than a page swap.
            enterTransition = {
                fadeIn(animationSpec = tween(220)) +
                    slideInVertically(animationSpec = tween(220)) { it / 28 }
            },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220)) +
                    slideInVertically(animationSpec = tween(220)) { -it / 28 }
            },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            composable(Screens.Library) { LibraryScreen(viewModel) }
            composable(Screens.NowPlaying) { NowPlayingScreen(viewModel) }
            composable(Screens.Playlists) {
                PlaylistScreen(viewModel, onOpenPlaylist = { id -> navController.navigate("${Screens.PlaylistDetail}/$id") })
            }
            composable(Screens.Equalizer) { EqualizerScreen() }
            composable(Screens.Settings) { SettingsScreen(onSleepTimerClick = { navController.navigate(Screens.SleepTimer) }) }
            composable(Screens.SleepTimer) { SleepTimerScreen() }
            composable(
                route = "${Screens.PlaylistDetail}/{playlistId}",
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) { entry ->
                PlaylistDetailScreen(entry.arguments?.getLong("playlistId") ?: 0L, viewModel)
            }
        }
    }
}

/** Moves to a top-level screen without stacking the same destination twice. */
private fun androidx.navigation.NavController.navigateTo(route: String) {
    navigate(route) { launchSingleTop = true }
}


