package com.example.audioplayer.domain

import kotlin.math.pow

/**
 * The ReplayGain a file carries in its own tags, if it carries one.
 *
 * This reads what the file says about itself. It measures nothing: a track whose tags say nothing
 * about gain is played exactly as it is, and the screen says so rather than implying the app
 * listened to the audio and evened it out.
 */
object ReplayGain {

    /** How many bytes of a file are worth reading to find its tags. */
    const val HEAD_BYTES = 256 * 1024

    /** A value like "-6.30 dB" or "+2.1 dB" turned into a number, or null when it is not one. */
    fun parseGain(value: String?): Float? {
        if (value.isNullOrBlank()) return null
        val text = value.trim().removeSuffix("dB").removeSuffix("db").trim()
        return text.toFloatOrNull()
    }

    /** The linear volume factor for a gain in decibels, so -6 dB is about 0.5. */
    fun factor(gainDb: Float): Float = 10f.pow(gainDb / 20f)

    /**
     * A track gain from the start of a file, whether it is an ID3v2 tagged file or a Vorbis comment.
     *
     * Returns null when the file says nothing, which is the common case and is not an error.
     */
    fun trackGain(bytes: ByteArray): Float? {
        return fromId3(bytes) ?: fromVorbis(bytes)
    }

    /** ID3v2: TXXX frames whose description is REPLAYGAIN_TRACK_GAIN. */
    fun fromId3(bytes: ByteArray): Float? {
        if (bytes.size < 10) return null
        if (bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() || bytes[2] != '3'.code.toByte()) {
            return null
        }
        val major = bytes[3].toInt()
        var offset = 10
        while (offset + 10 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.ISO_8859_1)
            if (id.isBlank() || id[0] == '\u0000') return null
            val size = if (major >= 4) syncSafe(bytes, offset + 4) else plainSize(bytes, offset + 4)
            if (size <= 0 || offset + 10 + size > bytes.size) return null
            if (id == "TXXX") {
                val body = String(bytes, offset + 10, size, Charsets.ISO_8859_1)
                val parts = body.split('\u0000')
                if (parts.size >= 2 && parts[0].equals("REPLAYGAIN_TRACK_GAIN", ignoreCase = true)) {
                    return parseGain(parts[1])
                }
            }
            offset += 10 + size
        }
        return null
    }

    /** Vorbis comments, which is how FLAC and Ogg files carry the same value. */
    fun fromVorbis(bytes: ByteArray): Float? {
        val text = String(bytes, Charsets.ISO_8859_1)
        val marker = "REPLAYGAIN_TRACK_GAIN="
        val at = text.indexOf(marker, ignoreCase = true)
        if (at < 0) return null
        val rest = text.substring(at + marker.length)
        val value = rest.takeWhile { it != '\u0000' && it != '\n' && it != '\r' }
        return parseGain(value)
    }

    private fun plainSize(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0xFF) shl 24) or
            ((bytes[at + 1].toInt() and 0xFF) shl 16) or
            ((bytes[at + 2].toInt() and 0xFF) shl 8) or
            (bytes[at + 3].toInt() and 0xFF)

    private fun syncSafe(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0x7F) shl 21) or
            ((bytes[at + 1].toInt() and 0x7F) shl 14) or
            ((bytes[at + 2].toInt() and 0x7F) shl 7) or
            (bytes[at + 3].toInt() and 0x7F)
}
