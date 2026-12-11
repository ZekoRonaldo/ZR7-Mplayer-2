package com.example.audioplayer.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.domain.Track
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
 * every placed widget whenever any of them changes.
 */
object WidgetUpdater {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    @Volatile
    private var collecting = false

    private const val MAX_ARTWORK_PIXELS = 256

    private val artworkCache = object : LinkedHashMap<String, Bitmap?>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap?>): Boolean = size > 8
    }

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
            val artwork = withContext(Dispatchers.IO) { loadArtwork(app, track) }
            val manager = AppWidgetManager.getInstance(app) ?: return@launch
            val ids = manager.getAppWidgetIds(ComponentName(app, MusicAppWidgetProvider::class.java))
            for (id in ids) {
                MusicAppWidgetProvider.render(app, manager, id, track, playing, artwork)
            }
        }
    }

    private fun loadArtwork(context: Context, track: Track?): Bitmap? {
        if (track == null) return null
        synchronized(artworkCache) { artworkCache[track.filePath] }?.let { return it }
        val bitmap = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                val source = track.albumArtUri?.takeIf { it.isNotBlank() } ?: track.filePath
                if (source.startsWith("content://") || source.startsWith("file://")) {
                    retriever.setDataSource(context, Uri.parse(source))
                } else {
                    retriever.setDataSource(source)
                }
                retriever.embeddedPicture?.let { decodeScaled(it) }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
        synchronized(artworkCache) { artworkCache[track.filePath] = bitmap }
        return bitmap
    }

    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_ARTWORK_PIXELS && bounds.outHeight / (sample * 2) >= MAX_ARTWORK_PIXELS) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
