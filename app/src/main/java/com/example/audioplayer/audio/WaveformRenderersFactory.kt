package com.example.audioplayer.audio

import android.content.Context
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

/**
 * The app's renderers, with [WaveformTapProcessor] sitting in the audio sink.
 *
 * It is the only place to see the samples before they reach the output: the sink builds its own
 * effect chain, and a processor added there gets every buffer the player renders. The default
 * chain still adds silence skipping and speed adjustment after it, so nothing else changes.
 */
class WaveformRenderersFactory(context: Context) : DefaultRenderersFactory(context) {

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
        enableOffload: Boolean
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setAudioProcessors(arrayOf<AudioProcessor>(WaveformTapProcessor(), ChannelBalanceProcessor()))
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
        .setOffloadMode(
            if (enableOffload) {
                DefaultAudioSink.OFFLOAD_MODE_ENABLED_GAPLESS_REQUIRED
            } else {
                DefaultAudioSink.OFFLOAD_MODE_DISABLED
            }
        )
        .build()
}
