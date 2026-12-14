package com.example.audioplayer.domain

/**
 * The state the app believes it is in, as the facts a report is made from.
 *
 * Everything here is something the app already knows. Nothing is inferred and nothing is guessed:
 * a value the app does not have is left empty and the report says "unknown" rather than filling the
 * gap with a plausible answer.
 */
data class AppFacts(
    val versionName: String,
    val commit: String,
    val buildTime: String,
    val permissionGranted: Boolean,
    val foldersChosen: Int,
    val libraryTracks: Int,
    val shownTracks: Int,
    val missingTracks: Int,
    val playlists: Int,
    val favourites: Int,
    val playbackState: String,
    val outputRoute: String,
    val equaliserSupported: Boolean,
    val equaliserEnabled: Boolean,
    val scanMessage: String,
    val diagnostics: String
)

/**
 * The self-check he can paste back when something is wrong.
 *
 * Plain text, one fact per line, so a message that would otherwise be "it crashed" arrives with the
 * build, the permission, the folders, the counts, the output and the last scan already in it.
 *
 * What it deliberately does not carry: file paths, folder names, track titles, account details, or
 * anything about the network. Those would make a report personal, and none of them is needed to
 * work out why the app is misbehaving.
 */
object AppReport {

    fun text(facts: AppFacts): String = buildString {
        appendLine("ZR7 Mplayer self-check")
        appendLine(
            "App " + known(facts.versionName) +
                " · commit " + shortCommit(facts.commit) +
                " · built " + known(facts.buildTime)
        )
        appendLine("Music permission: " + if (facts.permissionGranted) "granted" else "not granted")
        appendLine("Folders chosen: " + facts.foldersChosen)
        appendLine("Library tracks: " + facts.libraryTracks)
        appendLine("Showing now: " + facts.shownTracks)
        appendLine("Missing files: " + facts.missingTracks)
        appendLine("Playlists: " + facts.playlists)
        appendLine("Favourites: " + facts.favourites)
        appendLine("Playback: " + known(facts.playbackState))
        appendLine("Output: " + known(facts.outputRoute))
        appendLine("Equaliser: " + equaliser(facts))
        appendLine("Last scan: " + known(facts.scanMessage))
        appendLine("Diagnostics: " + known(facts.diagnostics))
    }

    /** A fact the app does not have says so, instead of leaving a line that looks like a zero. */
    private fun known(value: String): String = if (value.isBlank()) "unknown" else value.trim()

    /** Seven characters is what names a build without turning the line into noise. */
    private fun shortCommit(commit: String): String =
        if (commit.isBlank()) "unknown" else commit.trim().take(7)

    private fun equaliser(facts: AppFacts): String = when {
        !facts.equaliserSupported -> "not supported on this output"
        facts.equaliserEnabled -> "on"
        else -> "off"
    }
}
