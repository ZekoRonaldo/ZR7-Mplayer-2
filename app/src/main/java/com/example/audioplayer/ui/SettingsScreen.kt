package com.example.audioplayer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(onSleepTimerClick: () -> Unit = {}) {
    var darkMode by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Dark mode", style = MaterialTheme.typography.titleMedium)
            Switch(checked = darkMode, onCheckedChange = { darkMode = it })
        }
        Spacer(Modifier.height(20.dp))
        Text("Sleep timer", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onSleepTimerClick) { Text("Open sleep timer") }
        Spacer(Modifier.height(24.dp))
        Text("About", style = MaterialTheme.typography.titleMedium)
        Text("Modern Audio Player v1.0.0", style = MaterialTheme.typography.bodyMedium)
    }
}
