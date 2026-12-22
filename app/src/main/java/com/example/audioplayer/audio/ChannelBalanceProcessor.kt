package com.example.audioplayer.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer

/**
 * Left and right, weighted against each other.
 *
 * Balance is not an audio effect: there is no platform object for it, and the player only offers
 * one overall volume. So it is done the one way that works on every device, by scaling the two
 * channels of the samples on their way out. The two gains sum to unity, so moving the balance does
 * not change how loud the track is, only where it sits.
 */
object ChannelBalance {

    /** Gain applied to the left channel, 0..1. */
    @Volatile
    var leftGain: Float = 1f
        private set

    /** Gain applied to the right channel, 0..1. */
    @Volatile
    var rightGain: Float = 1f
        private set

    /** Where the balance sits, -1 hard left to +1 hard right, 0 centred. */
    @Volatile
    var position: Float = 0f
        private set

    fun set(position: Float) {
        val clamped = position.coerceIn(-1f, 1f)
        this.position = clamped
        leftGain = if (clamped <= 0f) 1f else 1f - clamped
        rightGain = if (clamped >= 0f) 1f else 1f + clamped
    }

    fun reset() = set(0f)

    /** True when the samples would come out unchanged, so the processor can skip the copy. */
    fun isCentred(): Boolean = leftGain > 0.999f && rightGain > 0.999f
}

/**
 * Applies [ChannelBalance] to the PCM the player is about to render.
 *
 * It sits in the same sink as the waveform tap, so it sees every sample whatever output path the
 * device takes. Only 16-bit PCM is scaled; anything else passes through untouched rather than
 * being quietly mangled.
 */
class ChannelBalanceProcessor : AudioProcessor {

    private var channels: Int = 0
    private var encoding: Int = C.ENCODING_INVALID
    private var inputEnded = false
    private var output: ByteBuffer = AudioProcessor.EMPTY_BUFFER

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        channels = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun isActive(): Boolean = true

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (channels == 2 && encoding == C.ENCODING_PCM_16BIT && !ChannelBalance.isCentred()) {
            val left = ChannelBalance.leftGain
            val right = ChannelBalance.rightGain
            val shorts = inputBuffer.asShortBuffer()
            val count = shorts.remaining()
            if (count > 0) {
                val data = ShortArray(count)
                shorts.get(data)
                for (index in 0 until count) {
                    val gain = if (index % 2 == 0) left else right
                    val scaled = (data[index] * gain).toInt().coerceIn(-32768, 32767)
                    data[index] = scaled.toShort()
                }
                shorts.clear()
                shorts.put(data)
                shorts.clear()
                inputBuffer.position(inputBuffer.limit())
            }
        }
        output = inputBuffer
    }

    override fun queueEndOfStream() {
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
