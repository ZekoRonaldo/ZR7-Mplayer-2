package com.example.audioplayer.audio

import androidx.media3.common.audio.AudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer

/**
 * Copies the PCM the player is about to render into a shape the card can draw.
 *
 * The platform Visualizer taps the audio session's effect chain, which only exists when the output
 * goes through the mixer: on a device that renders the track on a direct or offloaded path it
 * enables successfully and then never delivers a byte, which is exactly what the on-screen
 * diagnostic showed. Sitting inside the audio sink instead means we see every sample the player
 * produces, whatever the output path does with it afterwards.
 */
object WaveformTap {

    /** How many values the card draws, matching the platform visualizer's capture size. */
    const val POINTS = 128

    /** At most one new frame every this many nanoseconds, so Compose is not redrawn per buffer. */
    private const val FRAME_INTERVAL_NANOS = 50_000_000L

    private val _waveform = MutableStateFlow(ByteArray(0))
    val waveform: StateFlow<ByteArray> = _waveform.asStateFlow()

    private val _frames = MutableStateFlow(0)
    val frames: StateFlow<Int> = _frames.asStateFlow()

    private var pending = ByteArray(POINTS)
    private var filled = 0
    private var lastFrameAt = 0L

    /** Total samples copied, so a caller can tell "no audio arrived" from "nothing was drawn". */
    @Volatile
    var samplesSeen: Long = 0L
        private set

    fun frameCount(): Int = _frames.value

    /** Forgets everything, so a new track starts from an empty card. */
    fun reset() {
        synchronized(this) {
            pending = ByteArray(POINTS)
            filled = 0
            lastFrameAt = 0L
            samplesSeen = 0L
            _waveform.value = ByteArray(0)
            _frames.value = 0
        }
    }

    /**
     * Takes the 16-bit samples in [buffer] without consuming it.
     *
     * The card only needs a shape, so each sample is folded to one unsigned byte centred on 128,
     * which is the same form the platform visualizer hands over.
     */
    fun accept(buffer: ByteBuffer) {
        val copy = buffer.duplicate()
        val size = copy.remaining()
        if (size < 2) return
        synchronized(this) {
            var index = 0
            while (index + 1 < size) {
                val low = copy.get(index).toInt() and 0xFF
                val high = copy.get(index + 1).toInt()
                val sample = (high shl 8) or low
                pending[filled] = (sample / 256 + 128).coerceIn(0, 255).toByte()
                filled++
                samplesSeen++
                index += 2
                if (filled == POINTS) {
                    val now = System.nanoTime()
                    if (now - lastFrameAt >= FRAME_INTERVAL_NANOS) {
                        lastFrameAt = now
                        _waveform.value = pending.copyOf()
                        _frames.value = _frames.value + 1
                    }
                    filled = 0
                }
            }
        }
    }
}

/**
 * A pass-through [AudioProcessor] that hands every buffer to [WaveformTap] first.
 *
 * It never changes the audio: the buffer it is given is the buffer the sink renders.
 */
class WaveformTapProcessor : AudioProcessor {

    private var inputEnded = false
    private var output: ByteBuffer = AudioProcessor.EMPTY_BUFFER

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        inputAudioFormat

    override fun isActive(): Boolean = true

    override fun queueInput(inputBuffer: ByteBuffer) {
        WaveformTap.accept(inputBuffer)
        output = inputBuffer
    }

    override fun onQueueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val buffer = output
        output = AudioProcessor.EMPTY_BUFFER
        return buffer
    }

    override fun isEnded(): Boolean = inputEnded && output === AudioProcessor.EMPTY_BUFFER

    override fun flush() {
        output = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
    }

    override fun reset() = flush()
}
