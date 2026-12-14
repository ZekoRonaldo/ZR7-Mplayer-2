package com.example.audioplayer.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.audioplayer.domain.Loudness
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Measures one track by decoding a window of it.
 *
 * The whole file would take half a minute per track and minutes for a library; the middle twelve
 * seconds is enough to put two tracks at the same level, and it keeps the memory the decoder needs
 * to a few megabytes. Nothing is written anywhere: the result goes to the loudness table and the
 * file itself is only ever read.
 */
@Singleton
class LoudnessMeter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** Integrated loudness in LUFS, or negative infinity when the file could not be read. */
    suspend fun measure(path: String): Double = withContext(Dispatchers.IO) {
        runCatching { measureBlocking(path) }.getOrDefault(Double.NEGATIVE_INFINITY)
    }

    private fun measureBlocking(path: String): Double {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, Uri.parse(path), null)
            var audioTrack = -1
            var chosen: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(index)
                val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = index
                    chosen = candidate
                    break
                }
            }
            val format = chosen ?: return Double.NEGATIVE_INFINITY
            if (audioTrack < 0) return Double.NEGATIVE_INFINITY
            extractor.selectTrack(audioTrack)

            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                runCatching { format.getLong(MediaFormat.KEY_DURATION) }.getOrDefault(0L)
            } else {
                0L
            }
            val windowUs = WINDOW_SECONDS * 1_000_000L
            if (durationUs > windowUs * 2) {
                extractor.seekTo((durationUs - windowUs) / 2, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return Double.NEGATIVE_INFINITY
            val codec = MediaCodec.createDecoderByType(mime)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val decoded = decodeWindow(codec, extractor) ?: return Double.NEGATIVE_INFINITY
                return Loudness.integratedLufs(decoded.first, decoded.second, decoded.third)
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
            }
        } finally {
            runCatching { extractor.release() }
        }
    }

    /** Samples, sample rate and channel count of the window, or null when nothing came out. */
    private fun decodeWindow(codec: MediaCodec, extractor: MediaExtractor): Triple<FloatArray, Int, Int>? {
        val info = MediaCodec.BufferInfo()
        var sampleRate = 0
        var channels = 0
        var samples = FloatArray(0)
        var written = 0
        var inputDone = false
        var outputDone = false

        while (!outputDone) {
            if (!inputDone) {
                val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inputIndex >= 0) {
                    val buffer = codec.getInputBuffer(inputIndex)
                    val size = if (buffer == null) -1 else extractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            when (val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)) {
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val output = codec.outputFormat
                    sampleRate = output.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = output.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (sampleRate <= 0 || channels <= 0) return null
                    samples = FloatArray(WINDOW_SECONDS * sampleRate * channels)
                }
                MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                else -> if (outputIndex >= 0) {
                    val buffer = codec.getOutputBuffer(outputIndex)
                    if (buffer != null && info.size > 0 && channels > 0 && samples.isNotEmpty()) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        buffer.order(ByteOrder.nativeOrder())
                        val shorts = buffer.asShortBuffer()
                        var count = shorts.remaining()
                        if (written + count > samples.size) count = samples.size - written
                        for (index in 0 until count) {
                            samples[written + index] = shorts.get(index) / 32768f
                        }
                        written += count
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    if (written >= samples.size) outputDone = true
                }
            }
        }

        if (written <= 0 || sampleRate <= 0 || channels <= 0) return null
        return Triple(samples.copyOf(written), sampleRate, channels)
    }

    private companion object {
        /** How much of the track is measured, taken from the middle of it. */
        const val WINDOW_SECONDS = 12

        /** How long the decoder may block before giving up on a step. */
        const val TIMEOUT_US = 10_000L
    }
}
