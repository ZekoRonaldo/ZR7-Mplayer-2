package com.example.audioplayer.ui

import android.media.MediaMetadataRetriever
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import java.io.File

/**
 * What the file behind the current track actually is.
 *
 * Every value here is read from the file itself: the size and the name from the file system, the
 * bitrate, sample rate and format from the file's own metadata. Nothing is inferred and nothing is
 * filled in when the file does not report it; a row with no answer says so, because a made-up
 * bitrate is worse than an empty one.
 */
@Composable
fun AudioInfoScreen(
    viewModel: MainViewModel,
    track: Track? = null,
    onBack: () -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }
    val playbackState by viewModel.playbackState.collectAsState()
    val showAlbumArt by viewModel.showAlbumArt.collectAsState()
    val current = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> track
    }
    val facts = remember(current?.filePath) { AudioFacts.of(current) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuroraIconButton(
                icon = Zr7Icons.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                size = 40.dp,
                fill = Color.Transparent
            )
            Text(
                panelHeading("Audio Info"),
                style = ZR7Theme.type.headline,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
            // His top bar carries a three-dot: the track's own actions, not the screen's.
            Box {
                AuroraIconButton(
                    icon = Zr7Icons.MoreVert,
                    contentDescription = "Track actions",
                    onClick = { menuOpen = true },
                    size = 40.dp,
                    fill = Color.Transparent
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Play next") },
                        onClick = {
                            menuOpen = false
                            current?.let { viewModel.playNext(it) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Play now") },
                        onClick = {
                            menuOpen = false
                            current?.let { viewModel.playTrack(it) }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // The sleeve, when he has album art turned on. Off, the title simply moves up.
        if (showAlbumArt && current != null) {
            val seed = current.filePath.ifEmpty { current.title }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (current.albumArtUri != null) {
                    AuroraArtworkContainer(
                        model = current.albumArtUri,
                        modifier = Modifier.size(180.dp),
                        corner = AuroraRadius.card,
                        contentDescription = "Album artwork",
                        seed = seed
                    )
                } else {
                    // No cover: the app's own placeholder, the same one every list uses, rather
                    // than an empty white square that reads as a broken picture.
                    Box(
                        Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(AuroraRadius.card))
                    ) {
                        ArtworkPlaceholder(seed, Modifier.fillMaxSize()) {
                            androidx.compose.material3.Icon(
                                Zr7Icons.Album,
                                contentDescription = "Album artwork",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Text(
            current?.title ?: "Nothing playing",
            style = ZR7Theme.type.headline,
            fontWeight = FontWeight.Bold,
            color = ZR7Theme.tokens.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        if (current != null) {
            Text(
                current.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(18.dp))

        InfoRow(Zr7Icons.Folder, "File Name", facts.fileName)
        InfoRow(Zr7Icons.Album, "File Size", facts.fileSize)
        InfoRow(Zr7Icons.PlayArrow, "Duration", facts.duration)
        InfoRow(Zr7Icons.Equalizer, "Bitrate", facts.bitrate)
        InfoRow(Zr7Icons.QueueMusic, "Sample Rate", facts.sampleRate)
        InfoRow(Zr7Icons.LibraryMusic, "Format", facts.format)

    }
}

/** One fact: a glyph, the name of it, and what the file says. */
@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // His rows carry a bare mark, not a boxed one.
        Zr7Icon(
            icon,
            contentDescription = null,
            tint = ZR7Theme.tokens.accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = ZR7Theme.type.rowSubtitle,
                fontWeight = FontWeight.SemiBold,
                color = ZR7Theme.tokens.textPrimary
            )
            Text(
                value,
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * The facts one file reports about itself.
 *
 * The metadata reader is closed as soon as it has answered, and every read is guarded: a file that
 * has been moved, is on a card that has gone away, or simply carries no bitrate gives the same
 * answer as any other missing value, which is the word "Unknown" rather than a guess.
 */
private data class AudioFacts(
    val fileName: String,
    val fileSize: String,
    val duration: String,
    val bitrate: String,
    val sampleRate: String,
    val format: String
) {
    companion object {
        private const val UNKNOWN = "Not reported by this file"

        fun of(track: Track?): AudioFacts {
            if (track == null) {
                return AudioFacts(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN)
            }
            val file = track.filePath.takeIf { it.isNotBlank() }?.let { File(it) }
            val fileName = file?.name?.takeIf { it.isNotBlank() } ?: UNKNOWN
            val size = file?.takeIf { it.exists() }?.length() ?: 0L
            val duration = formatDuration(track.durationMs)

            var bitrate = UNKNOWN
            var sampleRate = UNKNOWN
            var format = UNKNOWN
            if (file != null && file.exists()) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        ?.toLongOrNull()
                        ?.let { bitrate = "${it / 1000} kbps" }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toIntOrNull()
                        ?.let { sampleRate = "%.1f kHz".format(it / 1000f) }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                        ?.let { format = readableFormat(it) }
                } catch (error: Exception) {
                    // A file that cannot be read leaves every row saying so, which is the truth.
                } finally {
                    runCatching { retriever.release() }
                }
            }

            return AudioFacts(
                fileName = fileName,
                fileSize = if (size > 0L) formatSize(size) else UNKNOWN,
                duration = duration,
                bitrate = bitrate,
                sampleRate = sampleRate,
                format = format
            )
        }

        private fun formatDuration(ms: Long): String {
            if (ms <= 0L) return UNKNOWN
            val totalSeconds = ms / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "%d:%02d".format(minutes, seconds)
        }

        private fun formatSize(bytes: Long): String =
            if (bytes >= 1024L * 1024L) "%.1f MB".format(bytes / (1024f * 1024f))
            else "%.0f KB".format(bytes / 1024f)

        /** The file's own mime type, said the way a person reads it. */
        private fun readableFormat(mime: String): String = when {
            mime.contains("mpeg", true) -> "MPEG Layer III"
            mime.contains("mp4", true) || mime.contains("aac", true) -> "AAC"
            mime.contains("flac", true) -> "FLAC"
            mime.contains("wav", true) || mime.contains("x-wav", true) -> "WAV"
            mime.contains("ogg", true) -> "Ogg Vorbis"
            mime.contains("opus", true) -> "Opus"
            else -> mime.substringAfter('/', mime)
        }
    }
}
