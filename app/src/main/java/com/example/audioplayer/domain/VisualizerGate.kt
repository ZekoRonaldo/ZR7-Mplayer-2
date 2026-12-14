package com.example.audioplayer.domain

/**
 * When the visualiser should be capturing.
 *
 * It used to capture for exactly as long as the Now Playing screen was open, so the bars died the
 * moment he left that screen even though the music kept playing. Capture belongs to the music
 * rather than to a screen, but it is still work: it needs the recording permission, a real audio
 * session, and audio actually playing. Paused, sessionless, or refused, there is nothing to draw and
 * nothing to spend.
 */
object VisualizerGate {

    fun shouldCapture(permitted: Boolean, playing: Boolean, sessionId: Int): Boolean =
        permitted && playing && sessionId != 0
}
