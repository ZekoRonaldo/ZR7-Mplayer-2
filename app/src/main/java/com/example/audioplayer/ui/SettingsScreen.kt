package com.example.audioplayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.BuildConfig
import com.example.audioplayer.data.SettingsDataStore
import kotlinx.coroutines.launch

/**
 * Settings, in the app's language: a title, then one card per group.
 *
 * Same controls as before - the dark mode switch, the "use the system theme again" button, the
 * sleep timer button, the version line and the build stamp. Nothing was added and nothing removed.
 */
@Composable
fun SettingsScreen(onSleepTimerClick: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storedTheme by SettingsDataStore.getThemeModeOrNullFlow(context).collectAsState(initial = null)
    val themeId by SettingsDataStore.getThemeIdFlow(context).collectAsState(initial = "concept")
    val systemDark = isSystemInDarkTheme()
    val darkMode = storedTheme ?: systemDark

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Text(
            "Settings",
            style = ZR7Theme.type.headline,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            "Appearance, playback and this build",
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        Spacer(Modifier.height(20.dp))
        SettingsCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Dark mode", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (storedTheme == null) "Following the system setting" else "Set here",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                Switch(
                    checked = darkMode,
                    onCheckedChange = { dark ->
                        scope.launch { SettingsDataStore.saveThemeMode(context, dark) }
                    }
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Theme", style = ZR7Theme.type.rowTitle)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "concept" to "Concept",
                    "editorial" to "Editorial",
                    "industrial" to "Instrument"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = themeId == id,
                        onClick = { scope.launch { SettingsDataStore.saveThemeId(context, id) } },
                        label = { Text(label) }
                    )
                }
            }
            if (storedTheme != null) {
                TextButton(
                    onClick = { scope.launch { SettingsDataStore.clearThemeMode(context) } },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("Use the system theme again")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Playback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Stop playback after a set time.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSleepTimerClick, modifier = Modifier.fillMaxWidth()) {
                Text("Open sleep timer")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("About", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Modern Audio Player v1.0.0", style = MaterialTheme.typography.bodyMedium)
            // The build stamp: which commit and when, so a phone report can name the build it ran.
            Text(
                "Build ${BuildConfig.GIT_COMMIT.take(7)} · ${formatBuildTime(BuildConfig.BUILD_TIME)}",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** One group of settings, on the same surface and corner radius the rest of the app uses. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val tokens = ZR7Theme.tokens
    val design = ZR7Theme.design
    // A theme that groups with rules gets no filled card and no rounded box: the content sits on the
    // page and a hairline underneath does the separating.
    val ruled = design.containerStyle == ContainerStyle.RULE
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (ruled) {
                    Modifier.drawBehind {
                        val y = size.height - 0.5f
                        drawLine(tokens.border, androidx.compose.ui.geometry.Offset(0f, y),
                            androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1f)
                    }
                } else {
                    Modifier.border(design.shape.border, tokens.border, RoundedCornerShape(design.shape.card))
                }
            ),
        shape = RoundedCornerShape(if (ruled) 0.dp else design.shape.card),
        colors = CardDefaults.cardColors(
            containerColor = if (ruled) androidx.compose.ui.graphics.Color.Transparent else tokens.card
        )
    ) {
        Column(Modifier.padding(if (ruled) 0.dp else 16.dp)) { content() }
    }
}


/** The build time as a date, so the stamp reads as a build rather than as a number. */
private fun formatBuildTime(epochMillis: String): String {
    val millis = epochMillis.toLongOrNull() ?: return epochMillis
    val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
    return format.format(java.util.Date(millis))
}


