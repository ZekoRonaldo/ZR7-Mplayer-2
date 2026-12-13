package com.example.audioplayer.audio

import android.content.Context
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

/**
 * The app's renderers, with [WaveformTapProcessor] sitting in the audio sink.
 *
 * It is the only way to see the samples before they reach the output: the sink builds its own
 * effect chain, and a processor added there gets every buffer the player renders.
 */
class WaveformRenderersFactory(context: Context) : DefaultRenderersFactory(context) {

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
        enableOffload: Boolean
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setAudioProcessorChain(
            DefaultAudioSink.DefaultAudioProcessorChain(WaveformTapProcessor())
        )
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
        .setEnableOffload(enableOffload)
        .build()
}
