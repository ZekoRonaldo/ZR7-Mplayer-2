package com.example.audioplayer.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

object Screens {
    const val Splash = "splash"
    const val Library = "library"
    const val Search = "search"
    const val More = "more"
    const val NowPlaying = "now_playing"
    const val Playlists = "playlists"
    const val Equalizer = "equalizer"
    const val AudioEffects = "audio_effects"
    const val AudioInfo = "audio_info"
    const val Settings = "settings"
    const val SettingsPageRoute = "settings_page"
    const val PlaylistDetail = "playlist_detail"
    const val SleepTimer = "sleep_timer"
    const val Lyrics = "lyrics"
    const val Queue = "queue"
    const val History = "history"
    const val Browse = "browse"
    const val SelfCheck = "self_check"
    const val Names = "names"
    const val SmartPlaylist = "smart_playlist"
    const val BrowseTarget = "browse_target"

    /** Browse a whole kind, with no item named: the Quick Access tiles open this one. */
    const val BrowseKind = "browse_kind"
    const val Radio = "radio"
    const val Bookmarks = "bookmarks"
    const val Duplicates = "duplicates"
    const val CustomLists = "custom_lists"
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val viewModel: MainViewModel = hiltViewModel()
    val currentRoute by navController.currentBackStackEntryAsState()
    val ruled = ZR7Theme.design.containerStyle == ContainerStyle.RULE
    val block = ZR7Theme.design.containerStyle == ContainerStyle.BLOCK
    val editorialColors = if (ruled || block) NavigationBarItemDefaults.colors(
        selectedIconColor = if (block) ZR7Theme.tokens.accent else ZR7Theme.tokens.textPrimary,
        selectedTextColor = ZR7Theme.tokens.textPrimary,
        indicatorColor = Color.Transparent,
        unselectedIconColor = ZR7Theme.tokens.textMuted,
        unselectedTextColor = ZR7Theme.tokens.textMuted
    ) else NavigationBarItemDefaults.colors()
    // The board's bar: the active destination is the one thing in violet, everything else quiet.
    val glassBarColors = NavigationBarItemDefaults.colors(
        selectedIconColor = ZR7Theme.tokens.accent,
        selectedTextColor = ZR7Theme.tokens.accent,
        indicatorColor = Color.Transparent,
        unselectedIconColor = ZR7Theme.tokens.textMuted,
        unselectedTextColor = ZR7Theme.tokens.textMuted
    )
    val barColors = if (ZR7Theme.design.glassCards) glassBarColors else editorialColors
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // The opening screen carries no navigation: it is the app arriving, not a place in it.
            if (currentRoute?.destination?.route == Screens.Splash) return@Scaffold
            // The equalizer is a pushed screen with its own back arrow, the way the board shows it,
            // so the bar goes with the screens it belongs to and not with this one.
            if (currentRoute?.destination?.route == Screens.Equalizer) return@Scaffold
            if (currentRoute?.destination?.route == Screens.AudioEffects) return@Scaffold
            if (currentRoute?.destination?.route == Screens.AudioInfo) return@Scaffold
            // Queue is pushed from Now Playing, with its own back arrow, so the bar stays behind.
            if (currentRoute?.destination?.route == Screens.Queue ||
                currentRoute?.destination?.route == Screens.SleepTimer ||
                currentRoute?.destination?.route == Screens.Lyrics
            ) return@Scaffold
            // Settings opens from More as a pushed page with its own back arrow, the way his board
            // shows it, so the bar stays with the tab it was opened from.
            if (currentRoute?.destination?.route == Screens.Settings) return@Scaffold
            // A settings page is pushed from the hub, so the bar stays with the hub.
            if (currentRoute?.destination?.route?.startsWith(Screens.SettingsPageRoute) == true) {
                return@Scaffold
            }
            Column {
                // The list runs under this edge, and a row cut off by a hard line reads as a
                // broken tile. A short fade into the page's own light ends the scroll instead.
                Box(
                    Modifier.fillMaxWidth().height(22.dp).background(
                        Brush.verticalGradient(
                            listOf(Color(0x00FBFAFE), Color(0xF2FBFAFE))
                        )
                    )
                )
                MiniPlayer(viewModel, onOpenNowPlaying = { navController.navigateTo(Screens.NowPlaying) })
                // The bar itself lives in one composable, so the same glass bar is what the app
                // shows and what a screen is rendered with.
                GlassBottomBar(
                    currentRoute = currentRoute?.destination?.route,
                    onNavigate = { navController.navigateTo(it) }
                )
            }
        }
    ) { padding ->
        AuroraBackdrop {
        NavHost(
            navController = navController,
            startDestination = Screens.Splash,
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
            composable(Screens.Splash) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(Screens.Library) {
                            popUpTo(Screens.Splash) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screens.Library) {
                LibraryScreen(
                    viewModel,
                    onOpenPlaylist = { id -> navController.navigate("${Screens.PlaylistDetail}/$id") },
                    onOpenBrowse = { navController.navigateTo(Screens.Browse) },
                    onOpenBrowseTarget = { kind, value ->
                        navController.navigate(browseRoute(kind, value))
                    },
                    onOpenSearch = { navController.navigateTo(Screens.Search) },
                    onOpenMore = { navController.navigateTo(Screens.More) }
                )
            }
            composable(Screens.NowPlaying) {
                // The one dark screen: its artwork fills the frame, so it takes the light ink half
                // of the glass language while the rest of the app keeps dark ink on light glass.
                DarkGlassTheme {
                    NowPlayingScreen(
                        viewModel,
                        onOpenQueue = { navController.navigateTo(Screens.Queue) },
                        onOpenAudioInfo = { navController.navigateTo(Screens.AudioInfo) },
                        onOpenLyrics = { navController.navigateTo(Screens.Lyrics) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(Screens.Playlists) {
                PlaylistScreen(
                    viewModel,
                    onOpenPlaylist = { id -> navController.navigate("${Screens.PlaylistDetail}/$id") },
                    onOpenSmart = { kind -> navController.navigate(Screens.SmartPlaylist + "/" + kind) }
                )
            }
            composable(
                route = "${Screens.SmartPlaylist}/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType })
            ) { entry ->
                SmartPlaylistScreen(
                    kindId = entry.arguments?.getString("kind"),
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenArtist = { name ->
                        navController.navigate(browseRoute(SEARCH_ARTIST, name))
                    }
                )
            }
            composable(Screens.Search) {
                SearchScreen(
                    viewModel = viewModel,
                    onOpenNowPlaying = { navController.navigateTo(Screens.NowPlaying) }
                )
            }
            composable(Screens.More) {
                MoreScreen(onNavigate = { navController.navigateTo(it) })
            }
            composable(Screens.AudioInfo) {
                AudioInfoScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Equalizer) { EqualizerScreen(onBack = { navController.popBackStack() }) }
            composable(Screens.AudioEffects) { AudioEffectsScreen(onBack = { navController.popBackStack() }) }
            composable(Screens.Settings) {
                SettingsScreen(
                    viewModel = viewModel,
                    onOpenPage = { page ->
                        navController.navigate(Screens.SettingsPageRoute + "/" + page.name)
                    },
                    onSleepTimerClick = { navController.navigate(Screens.SleepTimer) },
                    onHistoryClick = { navController.navigateTo(Screens.History) },
                    onSelfCheckClick = { navController.navigateTo(Screens.SelfCheck) },
                    onNamesClick = { navController.navigateTo(Screens.Names) },
                    onRadioClick = { navController.navigateTo(Screens.Radio) },
                    onBookmarksClick = { navController.navigateTo(Screens.Bookmarks) },
                    onDuplicatesClick = { navController.navigateTo(Screens.Duplicates) },
                    onCustomListsClick = { navController.navigateTo(Screens.CustomLists) }
                )
            }
            // The settings pages are pushed, with their own back arrow and no bar, the way his
            // board shows a door opening onto its own page.
            composable(Screens.SettingsPageRoute + "/{page}") { entry ->
                val pageName = entry.arguments?.getString("page")
                val page = SettingsPage.values().firstOrNull { it.name == pageName }
                    ?: SettingsPage.Root
                SettingsScreen(
                    viewModel = viewModel,
                    page = page,
                    onBack = { navController.popBackStack() },
                    onSleepTimerClick = { navController.navigate(Screens.SleepTimer) },
                    onHistoryClick = { navController.navigateTo(Screens.History) },
                    onSelfCheckClick = { navController.navigateTo(Screens.SelfCheck) },
                    onNamesClick = { navController.navigateTo(Screens.Names) },
                    onRadioClick = { navController.navigateTo(Screens.Radio) },
                    onBookmarksClick = { navController.navigateTo(Screens.Bookmarks) },
                    onDuplicatesClick = { navController.navigateTo(Screens.Duplicates) },
                    onCustomListsClick = { navController.navigateTo(Screens.CustomLists) }
                )
            }
            composable(Screens.Radio) {
                RadioScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Bookmarks) {
                BookmarksScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Duplicates) {
                DuplicateScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.CustomLists) {
                CustomListScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Lyrics) {
                LyricsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenQueue = { navController.navigateTo(Screens.Queue) },
                    onOpenAudioInfo = { navController.navigateTo(Screens.AudioInfo) }
                )
            }
            composable(Screens.SleepTimer) {
                SleepTimerScreen(onBack = { navController.popBackStack() })
            }
            composable(Screens.Browse) {
                BrowseScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(
                route = "${Screens.BrowseTarget}/{kind}/{value}",
                arguments = listOf(
                    navArgument("kind") { type = NavType.StringType },
                    navArgument("value") { type = NavType.StringType }
                )
            ) { entry ->
                BrowseScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    openKind = entry.arguments?.getString("kind"),
                    openValue = entry.arguments?.getString("value")?.let { android.net.Uri.decode(it) }
                )
            }
            composable(
                route = "${Screens.BrowseKind}/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType })
            ) { entry ->
                BrowseScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    openKind = entry.arguments?.getString("kind"),
                    openValue = null
                )
            }
            composable(Screens.History) {
                HistoryScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.SelfCheck) {
                SelfCheckScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Names) {
                MetadataReviewScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screens.Queue) {
                QueueScreen(viewModel, onBack = { navController.popBackStack() })
            }
            composable(
                route = "${Screens.PlaylistDetail}/{playlistId}",
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) { entry ->
                PlaylistDetailScreen(entry.arguments?.getLong("playlistId") ?: 0L, viewModel)
            }
        }
        }
    }
}

/**
 * The route that opens a browse list.
 *
 * A route carries its value in a path segment, and an empty segment matches nothing: the Quick
 * Access tiles ask for the whole list of artists or albums, which arrived here as an empty name
 * and crashed the app when it was pasted into the path. A blank value now goes to the kind-only
 * destination, which shows the whole list.
 */
internal fun browseRoute(kind: String, value: String): String =
    if (value.isBlank()) Screens.BrowseKind + "/" + kind
    else Screens.BrowseTarget + "/" + kind + "/" + android.net.Uri.encode(value)

/** Moves to a top-level screen without stacking the same destination twice. */
private fun androidx.navigation.NavController.navigateTo(route: String) {
    navigate(route) { launchSingleTop = true }
}



@Composable
private fun DestinationLabel(title: String, marked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(panelHeading(title))
        if (marked) Box(Modifier.padding(top = 2.dp).width(22.dp).height(if (ZR7Theme.design.containerStyle == ContainerStyle.BLOCK) 3.dp else 1.dp).background(ZR7Theme.tokens.accent))
    }
}

/**
 * The bottom bar: a floating glass slab with the active destination in violet.
 *
 * Every destination it holds is one the app already has. Pulled out of the scaffold so a screen can
 * be rendered with the real bar under it rather than a drawing of one.
 */
@Composable
fun GlassBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    // His bar is a flat translucent strip across the bottom, not a floating pill: the corners
    // are the screen's own, the fill lets the page through, and the lift is a hairline rather
    // than a cast shadow.
    // The mockup's bar floats: a rounded slab with air either side, a hairline top light and a
    // soft cast shadow, not a strip welded to the screen edge.
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(16.dp, shape, clip = false, ambientColor = Zr7Tokens.glassShadow, spotColor = Zr7Tokens.glassShadow)
            .clip(shape)
            .background(Zr7Tokens.glassCard.copy(alpha = 0.92f), shape)
            .border(1.dp, Zr7Tokens.glassBorder, shape)
            .padding(vertical = 8.dp)
    ) {
        // Drawn here rather than through a navigation component: the active item is simply a
        // violet icon and a violet label, with no pill behind it and no rule under it.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            BarItem("Home", Zr7Icons.Home, Screens.Library, currentRoute, onNavigate)
            BarItem("Search", Zr7Icons.Search, Screens.Search, currentRoute, onNavigate)
            BarItem("Library", Zr7Icons.LibraryMusic, Screens.Browse, currentRoute, onNavigate)
            BarItem("More", Zr7Icons.MoreVert, Screens.More, currentRoute, onNavigate)
        }
    }
}

@Composable
private fun BarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    route: String,
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val active = currentRoute == route
    val ink = if (active) ZR7Theme.tokens.accent else ZR7Theme.tokens.textMuted
    Column(
        Modifier.clip(RoundedCornerShape(18.dp))
            // The mockup marks the current tab with a violet pill behind the mark and its label,
            // not with colour alone.
            .background(if (active) Zr7Tokens.primary.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable { onNavigate(route) }
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = ink, modifier = Modifier.size(22.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomDestination(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    route: String,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    colors: androidx.compose.material3.NavigationBarItemColors
) {
    NavigationBarItem(
        selected = currentRoute == route,
        onClick = { onNavigate(route) },
        icon = { Icon(icon, contentDescription = label) },
        colors = colors,
        label = { DestinationLabel(label, true) }
    )
}
