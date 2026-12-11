package com.example.audioplayer.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.crash.CrashLog
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lastCrash = CrashLog.read(this)
        setContent {
            AudioPlayerTheme {
                if (lastCrash != null) {
                    CrashScreen(lastCrash, onDismiss = { CrashLog.clear(this) })
                } else {
                    AppNavGraph()
                }
            }
        }
    }
}

@Composable
private fun CrashScreen(crash: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())
    ) {
        Text("The app crashed last time", style = MaterialTheme.typography.titleLarge)
        Text(
            text = crash.lineSequence().take(14).joinToString("\n"),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = "Full log: ${CrashLog.file(context).absolutePath}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 12.dp)
        )
        Button(onClick = onDismiss, modifier = Modifier.padding(top = 16.dp)) {
            Text("Dismiss and continue")
        }
    }
}
