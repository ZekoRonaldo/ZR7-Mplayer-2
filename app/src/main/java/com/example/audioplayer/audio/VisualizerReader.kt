package com.example.audioplayer.audio


import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


/**
 * Optional visualizer, attached to the audio session that is actually playing.
 *
 * The session id is not known until the player has an audio track. ExoPlayer reports 0 before that,
 * and a Visualizer built on session 0 listens to the global output mix rather than to this app's
 * playback, which leaves the bars flat for the whole track. The reader therefore attaches on
 * demand and re-attaches when the player reports a different session.
 */
class VisualizerReader private constructor() {


    private val _waveform = MutableStateFlow(ByteArray(0))
    val waveform: StateFlow<ByteArray> = _waveform.asStateFlow()


    private val _fft = MutableStateFlow(ByteArray(0))
    val fft: StateFlow<ByteArray> = _fft.asStateFlow()


    private var visualizer: Visualizer? = null
    private var boundSessionId: Int = 0
    private var enabled = false

    private val _frames = MutableStateFlow(0)

    /** How many captures have arrived, so the screen can show that data is really flowing. */
    val frames: StateFlow<Int> = _frames.asStateFlow()

    /** The session the effect is attached to, 0 when it is not attached. */
    val attachedSessionId: Int get() = boundSessionId


    /** True when a capture-capable visualizer is attached to a real session. */
    val isBound: Boolean get() = visualizer != null


    /**
     * Attaches to [audioSessionId], releasing any earlier attachment first.
     *
     * Returns true when a visualizer is attached afterwards. Session 0 means the player has no
     * audio track yet, so nothing is attached and the caller retries when the session changes.
     */
    fun bindTo(audioSessionId: Int): Boolean {
        if (!needsRebind(boundSessionId, audioSessionId)) return visualizer != null
        release()
        if (audioSessionId == 0) return false
        val effect = try {
            Visualizer(audioSessionId)
        } catch (_: RuntimeException) {
            null
        } ?: return false
        try {
            effect.setCaptureSize(Visualizer.getCaptureSizeRange()[1])
            effect.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED)
            effect.enabled = false
        } catch (_: RuntimeException) {
            try { effect.release() } catch (_: RuntimeException) { }
            return false
        }
        visualizer = effect
        boundSessionId = audioSessionId
        return true
    }


    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        try { visualizer?.enabled = enabled } catch (_: RuntimeException) { }
        if (!enabled) {
            _waveform.value = ByteArray(0)
            _fft.value = ByteArray(0)
        }
    }


    fun startCapture() {
        val effect = visualizer ?: return
        try {
            effect.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(
                    visualizer: Visualizer,
                    waveform: ByteArray,
                    samplingRate: Int
                ) {
                    if (enabled) {
                        _waveform.value = waveform.copyOf()
                        _frames.value = _frames.value + 1
                    }
                }


                override fun onFftDataCapture(
                    visualizer: Visualizer,
                    fft: ByteArray,
                    samplingRate: Int
                ) {
                    if (enabled) _fft.value = fft.copyOf()
                }
            }, Visualizer.getMaxCaptureRate() / 2, true, true)
            effect.enabled = enabled
        } catch (_: RuntimeException) {
            setEnabled(false)
        }
    }


    fun stopCapture() {
        try {
            visualizer?.enabled = false
            visualizer?.setDataCaptureListener(null, 0, false, false)
        } catch (_: RuntimeException) { }
    }


    fun release() {
        stopCapture()
        try { visualizer?.release() } catch (_: RuntimeException) { }
        visualizer = null
        boundSessionId = 0
        enabled = false
        _frames.value = 0
        _waveform.value = ByteArray(0)
        _fft.value = ByteArray(0)
    }


    companion object {
        @Volatile
        private var instance: VisualizerReader? = null


        fun getInstance(): VisualizerReader =
            instance ?: synchronized(this) {
                instance ?: VisualizerReader().also { instance = it }
            }
    }
}


/**
 * Whether the visualizer has to be attached again.
 *
 * A session of 0 is not a session: the player has no audio track yet, and attaching to it would
 * capture the wrong thing for the rest of the track.
 */
internal fun needsRebind(boundSessionId: Int, requestedSessionId: Int): Boolean =
    requestedSessionId != 0 && requestedSessionId != boundSessionId


/** Signed amplitude of each capture byte, -1..1, with silence (0x80) sitting at zero. */
internal fun waveformAmplitudes(waveform: ByteArray): FloatArray =
    FloatArray(waveform.size) { index -> ((waveform[index].toInt() and 0xFF) - 128) / 128f }
