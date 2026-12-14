package com.example.audioplayer.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * The app's motion, in one place, so a duration is a decision rather than a number buried in a
 * screen.
 *
 * Two rules hold wherever this is used. Every animation is state driven, so it is interruptible by
 * construction: a track skipped twice, or a list scrolled fast, starts the next change from where
 * the screen already is instead of queueing work behind it. And the system's reduced-motion setting
 * is honoured: with animations turned off in the system settings, every duration here becomes zero,
 * which means a screen cuts instead of moving.
 */
object Motion {

    /** A track change: the cover and the title fade into the next one. */
    const val TRACK_CHANGE_MS = 220

    /** The row that is playing: its marker and its tint ease in and out. */
    const val ROW_FOCUS_MS = 160

    /** A row's artwork: a cover arriving, or one track giving way to the next. */
    const val ARTWORK_MS = 200

    /**
     * Whether the system is animating right now.
     *
     * Read from the animator duration scale, which is what "Remove animations" in the accessibility
     * settings sets to zero on every Android version this app supports. A device that refuses to
     * answer is treated as animating, because a fade is the normal case.
     */
    fun animationsEnabled(context: Context?): Boolean {
        if (context == null) return true
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }

    /**
     * The duration to use, in milliseconds.
     *
     * Zero when the system has animations turned off, and never negative, so a caller cannot ask for
     * a duration Compose would refuse.
     */
    fun durationMs(requested: Int, enabled: Boolean = true): Int {
        if (!enabled) return 0
        return requested.coerceAtLeast(0)
    }
}

/** The same answer for a screen: read the system setting once, not on every recomposition. */
@Composable
fun rememberMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) { Motion.animationsEnabled(context) }
}
