package com.example.audioplayer.domain

/**
 * An internet radio stream, treated like anything else that can be played.
 *
 * A stream has no file and no length, so it cannot be a track: it is a name and an address. What it
 * shares with a track is that the player plays it, the notification shows it and the lock screen can
 * pause it, which is what makes it worth having at all.
 */
data class RadioStation(
    val id: String,
    val name: String,
    val url: String
) {
    val isPlayable: Boolean get() = RadioStationRules.isStreamUrl(url)
}

object RadioStationRules {

    /** Only an address the player can open is a stream: no file paths, no other schemes. */
    fun isStreamUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        val host = trimmed.removePrefix("http://").removePrefix("https://").substringBefore('/')
        return host.isNotEmpty() && host.contains('.')
    }

    /** The name to show: what he typed, or the address's own host when he typed nothing. */
    fun displayName(name: String, url: String): String {
        val typed = name.trim()
        if (typed.isNotEmpty()) return typed
        val host = url.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        return host.ifEmpty { "Stream" }
    }

    /** One station, or null when the address is not one the player could open. */
    fun create(name: String, url: String, id: String): RadioStation? {
        if (!isStreamUrl(url)) return null
        return RadioStation(id = id, name = displayName(name, url), url = url.trim())
    }
}
