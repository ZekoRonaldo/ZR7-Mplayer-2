package com.example.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Internet radio, kept as a list of addresses.
 *
 * A stream is not a file, so it cannot live in the library: it is a name and an address that the
 * player plays the same way it plays a track. The screen is the list, one field for the address and
 * one for a name, and nothing else.
 */
@Composable
fun RadioScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val stations by viewModel.radioStations.collectAsState()
    val message by viewModel.extraMessage.collectAsState()
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadRadioStations() }

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Radio",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    if (stations.isEmpty()) {
                        "No stations yet. Add the address of a stream and it plays like anything else."
                    } else {
                        stations.size.toString() + " stations. Each one plays through the player, so " +
                            "the buttons and the lock screen work on it too."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, or leave it empty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.addRadioStation(name, url)
                        name = ""
                        url = ""
                    },
                    enabled = url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add station")
                }
                if (message != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            message ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissExtraMessage() }) { Text("Dismiss") }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stations, key = { it.id }) { station ->
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = ZR7Theme.tokens.page,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ZR7Theme.tokens.border)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    station.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    station.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { viewModel.playStream(station) }) { Text("Play") }
                            TextButton(onClick = { viewModel.removeRadioStation(station.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}
