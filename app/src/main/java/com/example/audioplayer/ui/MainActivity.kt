package com.example.audioplayer.ui


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.crash.CrashLog
import com.example.audioplayer.crash.PlaybackLog
import com.example.audioplayer.data.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class MainActivity : ComponentActivity() {


    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 12 and later paint the launch screen from the theme; this hands over to the app
        // theme as soon as the first frame is ready.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Draw behind the status and gesture bars; the Scaffold in AppNavGraph pads the content
        // back inside them, so nothing slides under a system bar.
        enableEdgeToEdge()
        val lastCrash = CrashLog.read(this)
        setContent {
            // The settings switch writes this value; until it is set the app follows the system.
            val storedTheme by SettingsDataStore.getThemeModeOrNullFlow(this).collectAsState(initial = null)
            // The theme decides its own light and dark; the switch above picks which of the two.
            val themeId by SettingsDataStore.getThemeIdFlow(this).collectAsState(initial = "concept")
            // His two display settings, read once here and applied by the theme itself.
            val fontScale by SettingsDataStore.getFontScaleFlow(this).collectAsState(initial = 1f)
            val accentHex by SettingsDataStore.getAccentColorFlow(this).collectAsState(initial = "")
            val roundedCorners by SettingsDataStore.getRoundedCornersFlow(this).collectAsState(initial = true)
            val blurEffect by SettingsDataStore.getBlurEffectFlow(this).collectAsState(initial = true)
            AudioPlayerTheme(
                darkTheme = storedTheme ?: isSystemInDarkTheme(),
                designId = themeId,
                fontScale = fontScale,
                roundedCorners = roundedCorners,
                blurEffect = blurEffect,
                accentColor = accentHex.takeIf { it.isNotBlank() }?.let {
                    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
                }
            ) {
                RequestNotificationPermission()
                if (lastCrash != null) {
                    CrashScreen(lastCrash, onDismiss = { CrashLog.clear(this) })
                } else {
                    val playbackEvent by PlaybackLog.last.collectAsState()
                    Box(Modifier.fillMaxSize()) {
                        AppNavGraph()
                        val warning = playbackEvent
                        if (warning != null &&
                            (warning.contains("FAILED") || warning.contains("error"))
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "Playback: $warning",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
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

