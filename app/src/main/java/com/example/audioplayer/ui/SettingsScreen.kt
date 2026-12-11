package com.example.audioplayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.data.SettingsDataStore
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onSleepTimerClick: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storedTheme by SettingsDataStore.getThemeModeOrNullFlow(context).collectAsState(initial = null)
    val systemDark = isSystemInDarkTheme()
    val darkMode = storedTheme ?: systemDark

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text("Dark mode", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (storedTheme == null) "Following the system setting" else "Set here",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = darkMode,
                onCheckedChange = { dark ->
                    scope.launch { SettingsDataStore.saveThemeMode(context, dark) }
                }
            )
        }
        if (storedTheme != null) {
            TextButton(onClick = { scope.launch { SettingsDataStore.clearThemeMode(context) } }) {
                Text("Use the system theme again")
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Sleep timer", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onSleepTimerClick) { Text("Open sleep timer") }

        Spacer(Modifier.height(24.dp))
        Text("About", style = MaterialTheme.typography.titleMedium)
        Text("Modern Audio Player v1.0.0", style = MaterialTheme.typography.bodyMedium)
    }
}
