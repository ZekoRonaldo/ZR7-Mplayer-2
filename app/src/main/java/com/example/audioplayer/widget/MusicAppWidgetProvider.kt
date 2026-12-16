package com.example.audioplayer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.example.audioplayer.R
import com.example.audioplayer.domain.Track
import com.example.audioplayer.domain.WidgetState
import com.example.audioplayer.ui.MainActivity

/**
 * Home-screen widget: the current track, its artwork, and the transport buttons.
 *
 * All state comes from [WidgetUpdater], which watches the player, so the widget shows the real
 * track instead of the placeholder text the layout ships with.
 */
class MusicAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetUpdater.start(context)
        WidgetUpdater.refresh(context)
    }

    /**
     * A resize changes which layout fits. Without this the widget kept the layout it was placed
     * with until the next track change, so widening it left it looking like the small one.
     */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        WidgetUpdater.refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.start(context)
        WidgetUpdater.refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            WidgetUpdater.refresh(context)
        }
    }

    companion object {

        /** Draws one widget instance from a state snapshot. Called by [WidgetUpdater]. */
        fun render(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            track: Track?,
            isPlaying: Boolean,
            artwork: Bitmap?
        ) {
            // Two layouts: two cells get artwork, the track and play/pause; three cells and wider
            // also get previous and next. The launcher reports the width the widget actually has.
            val options = manager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val wide = WidgetState.sizeFor(minWidth) == WidgetState.Size.WIDE
            val views = RemoteViews(
                context.packageName,
                if (wide) R.layout.widget_wide else R.layout.widget_small
            )

            views.setTextViewText(R.id.widget_title, WidgetState.title(track))
            views.setTextViewText(R.id.widget_artist, WidgetState.subtitle(track))
            if (artwork != null) {
                views.setImageViewBitmap(R.id.widget_album_art, artwork)
            } else {
                views.setImageViewResource(R.id.widget_album_art, R.drawable.ic_widget_album)
            }
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                broadcast(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, appWidgetId, 0)
            )
            if (wide) {
                views.setOnClickPendingIntent(
                    R.id.widget_next,
                    broadcast(context, WidgetActionReceiver.ACTION_NEXT, appWidgetId, 1)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_previous,
                    broadcast(context, WidgetActionReceiver.ACTION_PREVIOUS, appWidgetId, 2)
                )
            }
            // Anywhere on the widget opens the app, not only the artwork and the two lines.
            views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 6))
            views.setOnClickPendingIntent(R.id.widget_album_art, openApp(context, 3))
            views.setOnClickPendingIntent(R.id.widget_title, openApp(context, 4))
            views.setOnClickPendingIntent(R.id.widget_artist, openApp(context, 5))

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun broadcast(context: Context, action: String, appWidgetId: Int, requestCode: Int): PendingIntent {
            val intent = Intent(context, WidgetActionReceiver::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        private fun openApp(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
