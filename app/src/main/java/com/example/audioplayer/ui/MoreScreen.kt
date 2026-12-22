package com.example.audioplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The fourth destination: everything the bar cannot hold.
 *
 * The bar carries four places. Every other screen the app has is listed here, so nothing that was
 * reachable before the bar changed is out of reach now. The list is the app's own destinations, not
 * a new set of settings.
 */
@Composable
fun MoreScreen(onNavigate: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            panelHeading("More"),
            style = ZR7Theme.type.headline,
            color = ZR7Theme.tokens.textPrimary
        )
        Text(
            "Playlists, sound and the tools around the library.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(14.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                MoreRow("Playlists", "Your saved and smart lists", Screens.Playlists, onNavigate)
                MoreRow("Equalizer", "Curve, presets, bass boost", Screens.Equalizer, onNavigate)
                MoreRow("Audio effects", "Surround, bass, room", Screens.AudioEffects, onNavigate)
                MoreRow("Sleep timer", "Stop playing after a set time", Screens.SleepTimer, onNavigate)
                MoreRow("History", "What has been played", Screens.History, onNavigate)
            }
        }

        Spacer(Modifier.height(12.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                MoreRow("Radio", "Stations from your library", Screens.Radio, onNavigate)
                MoreRow("Bookmarks", "Places kept in tracks", Screens.Bookmarks, onNavigate)
                MoreRow("Duplicate finder", "The same track twice", Screens.Duplicates, onNavigate)
                MoreRow("Custom lists", "Lists you made yourself", Screens.CustomLists, onNavigate)
            }
        }

        Spacer(Modifier.height(12.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                MoreRow("Names to review", "Guessed titles and artists", Screens.Names, onNavigate)
                MoreRow("Self check", "What the app can see and do", Screens.SelfCheck, onNavigate)
                MoreRow("Settings", "Playback, theme, library", Screens.Settings, onNavigate)
            }
        }

        // Room under the last card, so the final row is not sitting on the bar.
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MoreRow(
    title: String,
    subtitle: String,
    route: String,
    onNavigate: (String) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onNavigate(route) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = ZR7Theme.type.rowTitle,
                color = ZR7Theme.tokens.textPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
        }
        Zr7Icon(
            Zr7Icons.KeyboardArrowRight,
            contentDescription = null,
            tint = ZR7Theme.tokens.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
