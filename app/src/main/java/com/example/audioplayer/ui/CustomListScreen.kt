package com.example.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.CustomLists

/**
 * Lists built from rules he writes himself.
 *
 * A list is a name, a choice of whether every rule or any rule has to hold, and the rules. Nothing
 * is stored about the tracks themselves: opening a list reads the rules against the library as it
 * is now, so a list is always current and never needs rebuilding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomListScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val lists by viewModel.customLists.collectAsState()
    val tracks by viewModel.tracks.collectAsState()
    val message by viewModel.customListMessage.collectAsState()
    var name by remember { mutableStateOf("") }
    var matchAll by remember { mutableStateOf(true) }
    var field by remember { mutableStateOf(CustomLists.Field.TITLE) }
    var match by remember { mutableStateOf(CustomLists.Match.CONTAINS) }
    var value by remember { mutableStateOf("") }
    val draftRules = remember { mutableStateListOf<CustomLists.Rule>() }
    var openListId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadCustomLists() }

    val opened = lists.firstOrNull { it.id == openListId }
    val openedTracks = if (opened == null) emptyList() else CustomLists.tracks(opened, tracks)

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (opened == null) "Your lists" else opened.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (opened != null) {
                    TextButton(onClick = { openListId = null }) { Text("Lists") }
                }
                TextButton(onClick = onBack) { Text("Back") }
            }

            if (opened == null) {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        if (lists.isEmpty()) {
                            "No lists yet. A list is a rule or two, and it fills itself."
                        } else {
                            lists.size.toString() + " lists. Open one to see what it holds today."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    lists.forEach { list ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(list.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    list.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { openListId = list.id }) { Text("Open") }
                            TextButton(onClick = { viewModel.deleteCustomList(list.id) }) {
                                Text("Delete")
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Build a list", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = matchAll,
                            onClick = { matchAll = true },
                            label = { Text("Every rule") }
                        )
                        FilterChip(
                            selected = !matchAll,
                            onClick = { matchAll = false },
                            label = { Text("Any rule") }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Field", style = MaterialTheme.typography.bodySmall, color = ZR7Theme.tokens.textMuted)
                    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        CustomLists.Field.values().toList().chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { option ->
                                    FilterChip(
                                        selected = field == option,
                                        onClick = { field = option },
                                        label = { Text(option.label) }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Comparison", style = MaterialTheme.typography.bodySmall, color = ZR7Theme.tokens.textMuted)
                    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        CustomLists.Match.values().toList().chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { option ->
                                    FilterChip(
                                        selected = match == option,
                                        onClick = { match = option },
                                        label = { Text(option.label) }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text(if (field.isNumeric) "A number" else "What to look for") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                draftRules.add(CustomLists.Rule(field, match, value))
                                value = ""
                            },
                            enabled = value.isNotBlank()
                        ) { Text("Add rule") }
                        Button(
                            onClick = {
                                viewModel.saveCustomList(name, draftRules.toList(), matchAll)
                                name = ""
                                draftRules.clear()
                            },
                            enabled = draftRules.isNotEmpty() && name.isNotBlank()
                        ) { Text("Save list") }
                    }
                    Spacer(Modifier.height(8.dp))
                    draftRules.forEachIndexed { index, rule ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                rule.field.label + " " + rule.match.label + " " + rule.value,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { draftRules.removeAt(index) }) { Text("Drop") }
                        }
                    }
                    val note = message
                    if (note != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                note,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZR7Theme.tokens.textMuted,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.dismissCustomListMessage() }) {
                                Text("Close")
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        opened.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                    Text(
                        if (openedTracks.isEmpty()) {
                            "Nothing in the library matches this list right now."
                        } else {
                            openedTracks.size.toString() + " tracks match right now."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(openedTracks, key = { it.id }) { track ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist + " · " + track.album,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { viewModel.playTrack(track, openedTracks) }) {
                                Text("Play")
                            }
                        }
                    }
                }
            }
        }
    }
}
