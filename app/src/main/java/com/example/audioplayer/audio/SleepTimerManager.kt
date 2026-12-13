package com.example.audioplayer.audio

import android.content.Context
import com.example.audioplayer.data.SettingsDataStore
import com.example.audioplayer.domain.SleepFade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Counts down to a wall-clock end time and pauses playback when it gets there.
 *
 * The end time is what gets saved, not the number of minutes, so a timer survives the app being
 * closed: [restore] picks a running timer back up where it should be, and drops one that already
 * ran out while the app was gone.
 */
class SleepTimerManager private constructor(
    private val context: Context,
    private val exoPlayer: ExoPlayerWrapper
) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var job: Job? = null

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    interface Listener {
        fun onTimerTick(remainingSeconds: Long)
        fun onTimerFinished()
    }

    private var listener: Listener? = null

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    fun getRemainingSeconds(): Long = _remainingSeconds.value

    fun isRunning(): Boolean = _running.value

    fun start(minutes: Int) {
        if (minutes <= 0) return
        val endsAt = System.currentTimeMillis() + minutes.toLong() * 60 * 1000
        startUntil(endsAt)
        scope.launch {
            SettingsDataStore.saveSleepTimer(context, minutes)
            SettingsDataStore.saveSleepTimerEnd(context, endsAt)
        }
    }

    /** Resumes a timer that was still running when the app last closed. */
    fun restore() {
        if (job?.isActive == true) return
        scope.launch {
            val endsAt = runCatching { SettingsDataStore.getSleepTimerEndFlow(context).first() }.getOrNull() ?: 0L
            when {
                endsAt <= 0L -> Unit
                endsAt <= System.currentTimeMillis() -> {
                    SettingsDataStore.saveSleepTimerEnd(context, 0L)
                    SettingsDataStore.saveSleepTimer(context, 0)
                }
                else -> startUntil(endsAt)
            }
        }
    }

    private fun startUntil(endsAt: Long) {
        job?.cancel()
        job = scope.launch {
            _running.value = true
            var fading = false
            while (true) {
                val remaining = ((endsAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0L)
                _remainingSeconds.value = remaining
                listener?.onTimerTick(remaining)
                // The last few seconds are the fade itself, so the stop is heard as the volume
                // coming down rather than as the music being cut off.
                val target = SleepFade.volumeFor(remaining, fadeSeconds)
                if (target < 1f) {
                    exoPlayer.setVolume(target)
                    fading = true
                } else if (fading) {
                    exoPlayer.setVolume(1f)
                    fading = false
                }
                if (remaining <= 0L) break
                delay(FADE_STEP_MS)
            }
            exoPlayer.setVolume(0f)
            exoPlayer.pause()
            exoPlayer.setVolume(1f)
            _running.value = false
            SettingsDataStore.saveSleepTimerEnd(context, 0L)
            SettingsDataStore.saveSleepTimer(context, 0)
            finishTimer()
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        // A timer stopped in the middle of the fade leaves the volume where the fade had got to.
        exoPlayer.setVolume(1f)
        _running.value = false
        _remainingSeconds.value = 0L
        listener?.onTimerTick(0L)
        scope.launch {
            SettingsDataStore.saveSleepTimer(context, 0)
            SettingsDataStore.saveSleepTimerEnd(context, 0L)
        }
    }

    /** The fade already happened during the countdown, so this only tells the screen it is over. */
    private fun finishTimer() {
        listener?.onTimerFinished()
    }

    /** How long the volume takes to come down before the timer stops playback. */
    val fadeSeconds: Int get() = FADE_SECONDS

    fun release() {
        stop()
    }

    companion object {
        /** Ten seconds is long enough to hear, and short enough not to swallow a whole track. */
        const val FADE_SECONDS = 10

        /** Half-second steps, so the fade follows the countdown evenly. */
        private const val FADE_STEP_MS = 500L

        @Volatile
        private var INSTANCE: SleepTimerManager? = null

        fun getInstance(context: Context, exoPlayer: ExoPlayerWrapper): SleepTimerManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SleepTimerManager(context.applicationContext, exoPlayer).also { INSTANCE = it }
            }
        }
    }
}
