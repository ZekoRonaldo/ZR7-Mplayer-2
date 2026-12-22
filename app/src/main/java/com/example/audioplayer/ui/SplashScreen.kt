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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audioplayer.R
import kotlinx.coroutines.delay


/**
 * The opening screen: the app arriving.
 *
 * Every colour here was sampled off the board's own splash: the pale periwinkle page that turns to
 * deep navy at the bottom, the flowing ribbons that cross the lower third, and the mark's gradient,
 * which runs violet, blue, pink and peach rather than a blue-cyan fade.
 *
 * The mark is sized to the board's proportion, near half the screen width, so it reads as the
 * app's identity rather than an icon in the middle of an empty page.
 *
 * The name is read from the one string the app keeps it in, so the splash never carries a second
 * copy of it.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1200)
        onFinished()
    }


    Box(Modifier.fillMaxSize()) {
        // The board's own page: light periwinkle above, deep navy where the light gathers below.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xFFF0F3FF),
                    0.40f to Color(0xFFCBD2FC),
                    0.70f to Color(0xFFB7BDF6),
                    0.86f to Color(0xFF3A4A9E),
                    1f to Color(0xFF10225F)
                )
            )
        )


        // The ribbons: cyan on the left, violet and pink crossing them, the way the board's wave runs.
        // They are drawn bright enough to read against the navy, which is the only place they show.
        Canvas(Modifier.fillMaxSize()) {
            fun ribbon(
                heightFraction: Float,
                amplitude: Float,
                colour: Color,
                width: Float,
                alpha: Float
            ) {
                val base = size.height * heightFraction
                val path = Path()
                path.moveTo(0f, base)
                path.cubicTo(
                    size.width * 0.30f, base - size.height * amplitude,
                    size.width * 0.66f, base + size.height * amplitude,
                    size.width, base - size.height * amplitude * 0.65f
                )
                drawPath(path, color = colour.copy(alpha = alpha), style = Stroke(width))
            }
            ribbon(0.71f, 0.045f, Color(0xFF5EA9FC), 9f, 0.90f)
            ribbon(0.755f, 0.055f, Color(0xFF7C6BF0), 8f, 0.85f)
            ribbon(0.80f, 0.050f, Color(0xFFC78BFD), 8f, 0.82f)
            ribbon(0.85f, 0.040f, Color(0xFFEE8FB9), 7f, 0.78f)
        }


        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // The mark: the board's gradient, violet into blue into pink into peach, with the play
            // glyph in it. It is the shape the app will keep once the wordmark is decided.
            Box(
                Modifier
                    .size(184.dp)
                    .clip(RoundedCornerShape(52.dp))
                    .background(
                        Brush.linearGradient(
                            0f to Color(0xFF7280FC),
                            0.35f to Color(0xFF91B2F9),
                            0.70f to Color(0xFFC78BFD),
                            1f to Color(0xFFDBA68F)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Zr7Icon(
                    Zr7Icons.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFFF7F4FB),
                    modifier = Modifier.size(76.dp)
                )
            }


            Spacer(Modifier.height(34.dp))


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
            Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier.width(132.dp).height(4.dp).clip(CircleShape),
                color = Color(0xFFA9B8FF),
                trackColor = Color(0x33FFFFFF)
            )
            Text(
                "Loading your library",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xCCE8ECFF),
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}
