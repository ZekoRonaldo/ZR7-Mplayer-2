package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The aurora the app sits on: a violet night with two soft lights in it.
 *
 * It is painted once, behind everything, so every screen shares the same light instead of each one
 * inventing its own. Screens draw on top of it with translucent surfaces, which is what makes the
 * glass read as glass rather than as a grey card.
 */
@Composable
fun AuroraBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    // The board's colour: deep violet at the top, indigo in the middle, magenta
                    // gathering at the bottom. It is meant to be seen through the sheet, so it is
                    // saturated rather than tinted.
                    0f to Color(0xFF6D28D9),
                    0.28f to Color(0xFF4C1D95),
                    0.58f to Color(0xFF312E81),
                    0.82f to Color(0xFF7E22CE),
                    1f to Color(0xFFBE185D)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x99C084FC), Color(0x00C084FC)),
                    center = androidx.compose.ui.geometry.Offset(180f, 120f),
                    radius = 820f
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x77F472B6), Color(0x00F472B6)),
                    center = androidx.compose.ui.geometry.Offset(900f, 1900f),
                    radius = 760f
                )
            )
        )
        AuroraSheet { content() }
    }
}

/**
 * The frosted sheet the app sits on.
 *
 * The board is light glass over a saturated aurora, not dark ink over purple: a near-white
 * translucent sheet with the light coming through it, big rounded top corners, and a hairline of
 * white along the edge. Everything the screens draw sits on this, which is why the ink on it is
 * dark.
 */
@Composable
fun AuroraSheet(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    Box(
        modifier
            .fillMaxSize()
            .padding(top = 26.dp)
            .shadow(
                elevation = 24.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x66000000),
                spotColor = Color(0x99000000)
            )
            .clip(shape)
            // Thin enough that the aurora keeps its colour through it. Contrast is carried by the
            // cards, which are nearly solid white, not by washing the page out.
            .background(Color(0x73FFFFFF), shape)
            .border(1.dp, Color(0xB3FFFFFF), shape)
    ) { content() }
}

/**
 * A frosted panel: the glass card the redesign is built from.
 *
 * Translucent white, a hairline of light along the edge, a soft shadow underneath and a large
 * corner radius. Nothing inside it changes: a panel is a surface, not a new kind of content.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x55000000),
                spotColor = Color(0x88000000)
            )
            .clip(shape)
            // The panel's own fill comes from the design: near-solid white on the light half, a
            // light film on the dark half. A hard-coded white card is what left a pale card with
            // light ink on it on the dark screen.
            .background(ZR7Theme.tokens.elevated, shape)
            .border(1.dp, ZR7Theme.tokens.border, shape)
    ) { content() }
}
