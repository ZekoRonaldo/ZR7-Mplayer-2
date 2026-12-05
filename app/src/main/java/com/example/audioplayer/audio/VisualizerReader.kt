package com.example.audioplayer.audio

import android.content.Context
import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Optional visualizer: unavailable/permission-restricted devices fall back to empty samples. */
class VisualizerReader private constructor(audioSessionId: Int) {
    private val visualizer: Visualizer? = try {
        Visualizer(audioSessionId)
    } catch (_: RuntimeException) {
        null
    }

    private val _waveform = MutableStateFlow(ByteArray(128))
    val waveform: StateFlow<ByteArray> = _waveform.asStateFlow()
    private val _fft = MutableStateFlow(ByteArray(256))
    val fft: StateFlow<ByteArray> = _fft.asStateFlow()
    private var enabled = false

    init {
        visualizer?.let { effect ->
            try {
                effect.setCaptureSize(Visualizer.getCaptureSizeRange()[1])
                effect.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED)
                effect.enabled = false
            } catch (_: RuntimeException) {
                try { effect.release() } catch (_: RuntimeException) { }
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        try { visualizer?.enabled = enabled } catch (_: RuntimeException) { }
        if (!enabled) {
            _waveform.value = ByteArray(128)
            _fft.value = ByteArray(256)
        }
    }

    fun startCapture() {
        val effect = visualizer ?: return
        try {
            effect.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(visualizer: Visualizer, waveform: ByteArray, samplingRate: Int) {
                    if (enabled) _waveform.value = waveform.copyOf()
                }
                override fun onFftDataCapture(visualizer: Visualizer, fft: ByteArray, samplingRate: Int) {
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
    }

    companion object {
        @Volatile private var instance: VisualizerReader? = null
        fun getInstance(context: Context, audioSessionId: Int): VisualizerReader =
            instance ?: synchronized(this) {
                instance ?: VisualizerReader(audioSessionId).also { instance = it }
            }
    }
}
