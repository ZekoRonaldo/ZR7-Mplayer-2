package com.example.audioplayer.ui

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audioplayer.domain.LibraryBrowse

/**
 * Folders, on their own page, the way his board has it: one row per folder with its mark, its name
 * and how many songs are in it, and the storage root named at the foot.
 *
 * A row opens the folder in Browse, which is where a folder's tracks and subfolders are listed. The
 * three-dot plays the whole folder without opening it.
 */
@Composable
fun FoldersScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {}
) {
    val tracks by viewModel.tracks.collectAsState()
    val folders = remember(tracks) { LibraryBrowse.folders(tracks) }
    val root = remember { Environment.getExternalStorageDirectory()?.absolutePath ?: "/storage/emulated/0" }

    Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuroraIconButton(
                icon = Zr7Icons.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                size = 40.dp,
                fill = Color.Transparent
            )
            Text(
                panelHeading("Folders"),
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        if (folders.isEmpty()) {
            Text(
                "No folders yet. A scan fills this page.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(folders, key = { it.path }) { folder ->
                FolderRow(
                    folder = folder,
                    onOpen = { onOpenFolder(folder.path) },
                    onPlay = {
                        if (folder.tracks.isNotEmpty()) {
                            viewModel.playTrack(folder.tracks.first(), folder.tracks)
                        }
                    }
                )
            }
        }

        // The storage root, named at the foot of the page, the way his board has it.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(AuroraRadius.chip))
                .background(Color(0x8CFFFFFF))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Zr7Icon(
                Zr7Icons.Folder,
                contentDescription = null,
                tint = ZR7Theme.tokens.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                root,
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Zr7Icon(
                Zr7Icons.KeyboardArrowRight,
                contentDescription = null,
                tint = ZR7Theme.tokens.textMuted
            )
        }
    }
}

@Composable
private fun FolderRow(
    folder: LibraryBrowse.FolderNode,
    onOpen: () -> Unit,
    onPlay: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0x8CFFFFFF))
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // His folder mark is the plain yellow folder, not a folder in a tile.
        Zr7Icon(
            Zr7Icons.Folder,
            contentDescription = null,
            tint = Color(0xFFF5B841),
            modifier = Modifier.size(46.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                ),
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (folder.trackCount == 1) "(1 song)" else "(${folder.trackCount} songs)",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp),
                color = ZR7Theme.tokens.textPrimary.copy(alpha = 0.78f)
            )
        }
        Box {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(50)).clickable { menuOpen = true },
                contentAlignment = Alignment.Center
            ) {
                Zr7Icon(
                    Zr7Icons.MoreVert,
                    contentDescription = "Folder actions",
                    tint = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Open") },
                    onClick = { menuOpen = false; onOpen() }
                )
                DropdownMenuItem(
                    text = { Text("Play folder") },
                    onClick = { menuOpen = false; onPlay() }
                )
            }
        }
    }
}
