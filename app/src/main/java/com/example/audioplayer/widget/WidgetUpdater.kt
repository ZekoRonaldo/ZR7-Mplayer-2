package com.example.audioplayer.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.audioplayer.audio.ArtworkLoader
import com.example.audioplayer.audio.ExoPlayerWrapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Keeps the home-screen widget in step with the player.
 *
 * The widget used to show the placeholder text baked into the layout, because nothing ever pushed
 * the player's state into it. This collects the player's track, state and playing flag and redraws
 * every placed widget whenever any of them changes. Artwork comes from the shared ArtworkLoader,
 * which the notification uses too.
 */
object WidgetUpdater {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    @Volatile
    private var collecting = false

    /** Starts watching the player once per process. Safe to call from every entry point. */
    fun start(context: Context) {
        if (collecting) return
        collecting = true
        val app = context.applicationContext
        val player = ExoPlayerWrapper.getInstance(app)
        scope.launch {
            combine(player.currentTrack, player.playbackState, player.isPlaying) { track, _, playing ->
                track to playing
            }.collect { refresh(app) }
        }
    }

    /** Redraws every placed widget from the player's current state. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        val player = ExoPlayerWrapper.getInstance(app)
        val track = player.currentTrack.value
        val playing = player.isPlaying.value
        scope.launch {
            val artwork = withContext(Dispatchers.IO) { ArtworkLoader.load(app, track) }
            val manager = AppWidgetManager.getInstance(app) ?: return@launch
            val ids = manager.getAppWidgetIds(ComponentName(app, MusicAppWidgetProvider::class.java))
            for (id in ids) {
                MusicAppWidgetProvider.render(app, manager, id, track, playing, artwork)
            }
        }
    }
}
