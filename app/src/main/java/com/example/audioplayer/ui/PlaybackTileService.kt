package com.example.audioplayer.ui

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.audioplayer.audio.ExoPlayerWrapper

/**
 * The play and pause button in the quick settings shade.
 *
 * It drives the same in-process player the widget and the notification use, so the tile is a view of
 * what is actually playing rather than a second player with its own idea. It updates from the
 * player's own state changes, so a track that ends on its own turns the tile back to Play without
 * anyone opening the app.
 */
class PlaybackTileService : TileService() {

    private val player: ExoPlayerWrapper by lazy {
        ExoPlayerWrapper.getInstance(applicationContext)
    }

    private val stateListener: () -> Unit = { updateTile() }

    override fun onStartListening() {
        super.onStartListening()
        runCatching { player.registerListener(stateListener) }
        updateTile()
    }

    override fun onStopListening() {
        runCatching { player.unregisterListener(stateListener) }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        runCatching {
            if (player.isPlaying.value) player.pause() else player.play()
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val playing = runCatching { player.isPlaying.value }.getOrDefault(false)
        tile.state = if (playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.contentDescription = if (playing) "Pause" else "Play"
        runCatching { tile.updateTile() }
    }
}
