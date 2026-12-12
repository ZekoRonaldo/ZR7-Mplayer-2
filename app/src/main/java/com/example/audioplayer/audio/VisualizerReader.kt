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

    /** The rate capture was started at, in milliHertz, 0 until it starts. */
    @Volatile
    private var captureRateMilliHz = 0

    /** What Visualizer.setEnabled returned last: it reports failure through this value, not a throw. */
    @Volatile
    private var lastEnableStatus = Int.MIN_VALUE

    private val _frames = MutableStateFlow(0)

    /** How many captures have arrived, so the screen can show that data is really flowing. */
    val frames: StateFlow<Int> = _frames.asStateFlow()

    private val _callbacks = MutableStateFlow(0)

    /**
     * Every waveform callback, counted even while the reader is disabled.
     *
     * Together with [frames] this separates "no audio is arriving at all" from "audio arrives and
     * is being discarded", which are different bugs on the device.
     */
    val callbacks: StateFlow<Int> = _callbacks.asStateFlow()

    /** The capture rate in milliHertz, 0 before capture starts. */
    val captureRate: Int get() = captureRateMilliHz

    /** The status Visualizer.setEnabled returned last, so the screen can name the failure. */
    val enableStatus: Int get() = lastEnableStatus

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
        lastEnableStatus = try {
            visualizer?.setEnabled(enabled) ?: STATUS_NOT_BOUND
        } catch (_: RuntimeException) {
            STATUS_THREW
        }
        if (!enabled) {
            _waveform.value = ByteArray(0)
            _fft.value = ByteArray(0)
        }
    }


    fun startCapture() {
        val effect = visualizer ?: return
        captureRateMilliHz = Visualizer.getMaxCaptureRate() / 2
        try {
            effect.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(
                    visualizer: Visualizer,
                    waveform: ByteArray,
                    samplingRate: Int
                ) {
                    _callbacks.value = _callbacks.value + 1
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
            }, captureRateMilliHz, true, true)
            lastEnableStatus = effect.setEnabled(enabled)
        } catch (_: RuntimeException) {
            lastEnableStatus = STATUS_THREW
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
        captureRateMilliHz = 0
        _frames.value = 0
        _callbacks.value = 0
        _waveform.value = ByteArray(0)
        _fft.value = ByteArray(0)
    }


    companion object {
        /** setEnabled was asked for while no visualizer was attached. */
        private const val STATUS_NOT_BOUND = -100

        /** The platform threw from setEnabled or setDataCaptureListener. */
        private const val STATUS_THREW = -101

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


/**
 * What a Visualizer status code means, for the on-screen line.
 *
 * Visualizer reports failure through setEnabled's return value instead of throwing, so a silent
 * visualizer and a refused one look identical unless this is shown.
 */
internal fun visualizerStatusName(status: Int): String = when (status) {
    Visualizer.SUCCESS -> "SUCCESS"
    Visualizer.ERROR -> "ERROR"
    Visualizer.ERROR_NO_INIT -> "NO_INIT"
    Visualizer.ERROR_BAD_VALUE -> "BAD_VALUE"
    Visualizer.ERROR_INVALID_OPERATION -> "INVALID_OP"
    -6 -> "NO_MEMORY"
    -9 -> "DEAD_OBJECT"
    -100 -> "NOT_BOUND"
    -101 -> "THREW"
    Int.MIN_VALUE -> "NEVER"
    else -> "status=$status"
}


/** Signed amplitude of each capture byte, -1..1, with silence (0x80) sitting at zero. */
internal fun waveformAmplitudes(waveform: ByteArray): FloatArray =
    FloatArray(waveform.size) { index -> ((waveform[index].toInt() and 0xFF) - 128) / 128f }

