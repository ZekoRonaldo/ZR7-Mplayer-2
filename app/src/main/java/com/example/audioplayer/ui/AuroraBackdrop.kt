package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
                    0f to Color(0xFF3B1470),
                    0.35f to Color(0xFF2A1055),
                    0.7f to Color(0xFF16102F),
                    1f to Color(0xFF0B1026)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x778B5CF6), Color(0x008B5CF6)),
                    center = androidx.compose.ui.geometry.Offset(180f, 120f),
                    radius = 820f
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x55EC4899), Color(0x00EC4899)),
                    center = androidx.compose.ui.geometry.Offset(900f, 1900f),
                    radius = 760f
                )
            )
        )
        content()
    }
}

/**
 * A frosted panel: the glass card the redesign is built from.
 *
 * Translucent white, a hairline of light along the edge, a soft shadow underneath, and a large
 * corner radius. Nothing inside it changes: a panel is a surface, not a new kind of content.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 28.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x66000000),
                spotColor = Color(0x99000000)
            )
            .background(Color(0x1FFFFFFF), shape)
            .border(1.dp, Color(0x33FFFFFF), shape)
    ) { content() }
}
