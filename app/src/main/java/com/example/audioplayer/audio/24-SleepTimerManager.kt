package com.example.audioplayer.audio

import android.content.Context
import com.example.audioplayer.data.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

class SleepTimerManager private constructor(
    private val context: Context,
    private val exoPlayer: ExoPlayerWrapper
) {

    private var job: Job? = null
    private var scope: CoroutineScope = CoroutineScope(Dispatchers.Main)
    private var remainingMinutes: Int = 0

    interface Listener {
        fun onTimerTick(remainingSeconds: Long)
        fun onTimerFinished()
    }

    private var listener: Listener? = null

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    fun getRemainingSeconds(): Long {
        return remainingMinutes.toLong() * 60
    }

    fun isRunning(): Boolean = job?.isActive == true

    fun start(minutes: Int) {
        stop()
        this.remainingMinutes = minutes

        job = scope.launch {
            val endTime = System.currentTimeMillis() + (minutes.toLong() * 60 * 1000)
            while (System.currentTimeMillis() < endTime) {
                val remaining = (endTime - System.currentTimeMillis()) / 1000
                listener?.onTimerTick(remaining.coerceAtLeast(0))
                delay(1000)
            }
            remainingMinutes = 0
            finishTimer()
        }

        scope.launch { SettingsDataStore.saveSleepTimer(context, minutes) }
    }

    fun stop() {
        job?.cancel()
        job = null
        remainingMinutes = 0
        listener?.onTimerTick(0)
        scope.launch { SettingsDataStore.saveSleepTimer(context, 0) }
    }

    private fun finishTimer() {
        // Fade out volume over 3 seconds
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
                INSTANCE = SleepTimerManager(context.applicationContext, exoPlayer)
                INSTANCE!!
            }
        }
    }
}
