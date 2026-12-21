package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audioplayer.R
import kotlinx.coroutines.delay

/**
 * The opening screen: the aurora, the mark, the app's name, and a quiet sign that it is working.
 *
 * The name is read from the one string the app keeps it in, so the splash never carries a second
 * copy of it. The waves are drawn, not an image: they are the same light the rest of the app sits in.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1200)
        onFinished()
    }

    Box(Modifier.fillMaxSize()) {
        // Three soft waves rising from the bottom, in the accent's own light.
        Canvas(Modifier.fillMaxSize()) {
            fun wave(offsetY: Float, alpha: Float, width: Float) {
                val path = Path()
                val startY = size.height * offsetY
                path.moveTo(0f, startY)
                path.cubicTo(
                    size.width * 0.28f, startY - size.height * 0.06f,
                    size.width * 0.62f, startY + size.height * 0.05f,
                    size.width, startY - size.height * 0.02f
                )
                path.lineTo(size.width, size.height)
                path.lineTo(0f, size.height)
                path.close()
                drawPath(path, color = Color(0xFF7260FC).copy(alpha = alpha), style = androidx.compose.ui.graphics.drawscope.Fill)
                drawLine(
                    color = Color(0xFFFFFFFF).copy(alpha = alpha * 0.9f),
                    start = Offset(0f, startY),
                    end = Offset(size.width, startY - size.height * 0.02f),
                    strokeWidth = width
                )
            }
            wave(0.82f, 0.05f, 2f)
            wave(0.88f, 0.08f, 2f)
            wave(0.94f, 0.12f, 3f)
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // The mark: a rounded square of the app's own gradient with the play glyph in it.
            Box(
                Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF7260FC), Color(0xFF368CFA), Color(0xFF43C9E9)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Zr7Icon(
                    Zr7Icons.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = ZR7Theme.tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                "Feel the Music",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier.width(132.dp).height(4.dp).clip(CircleShape),
                color = ZR7Theme.tokens.accent,
                trackColor = Color(0x337260FC)
            )
            Text(
                "Loading your library",
                style = MaterialTheme.typography.labelSmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}
