package com.example.audioplayer.audio

import android.content.Context
import com.example.audioplayer.data.SettingsDataStore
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
            while (true) {
                val remaining = ((endsAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0L)
                _remainingSeconds.value = remaining
                listener?.onTimerTick(remaining)
                if (remaining <= 0L) break
                delay(1000)
            }
            _running.value = false
            SettingsDataStore.saveSleepTimerEnd(context, 0L)
            SettingsDataStore.saveSleepTimer(context, 0)
            finishTimer()
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _running.value = false
        _remainingSeconds.value = 0L
        listener?.onTimerTick(0L)
        scope.launch {
            SettingsDataStore.saveSleepTimer(context, 0)
            SettingsDataStore.saveSleepTimerEnd(context, 0L)
        }
    }

    private fun finishTimer() {
        // Fade the volume out over three seconds so the stop is not abrupt.
        scope.launch {
            val steps = 30
            val stepDelay = 100L
            for (i in steps downTo 0) {
                val volume = i.toFloat() / steps
                exoPlayer.setVolume(volume)
                delay(stepDelay)
            }
            exoPlayer.pause()
            exoPlayer.setVolume(1f)
            listener?.onTimerFinished()
        }
    }

    fun release() {
        stop()
    }

    companion object {
        @Volatile
        private var INSTANCE: SleepTimerManager? = null

        fun getInstance(context: Context, exoPlayer: ExoPlayerWrapper): SleepTimerManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SleepTimerManager(context.applicationContext, exoPlayer).also { INSTANCE = it }
            }
        }
    }
}
