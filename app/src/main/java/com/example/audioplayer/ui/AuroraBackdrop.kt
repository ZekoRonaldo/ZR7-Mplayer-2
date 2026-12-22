package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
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
        // The page the board shows: a pale wash lit from four places, not a straight line of two
        // colours. Everything in it fades out to nothing, so no part of it has an edge.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    // Sampled off his home screen: #E0D8F8 under the greeting, #D8D0E8 through the
                    // list, #CAC7DF at the bottom, so the page darkens as it goes down and the
                    // colour lives in the light rather than in the paint.
                    // The colour gathers at the top and the edges; the list area itself is almost
                    // white, which is what makes his rows read as objects on a light page.
                    0f to Color(0xFFE7DFFA),
                    0.18f to Color(0xFFEFE9FC),
                    0.42f to Color(0xFFF8F6FE),
                    0.72f to Color(0xFFFBFAFE),
                    1f to Color(0xFFF4F2FA)
                )
            )
        )
        // The photograph slot. The board's home is led by an image at the top of the page; this is
        // where that image goes once he says which one. Nothing is drawn in it yet on purpose: the
        // aurora underneath carries the page, and no stock picture is passed off as his.
        Box(Modifier.fillMaxWidth().height(240.dp))

        Canvas(Modifier.fillMaxSize()) {
            fun bloom(centre: Offset, reach: Float, colour: Color) {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(colour, colour.copy(alpha = 0f)),
                        center = Offset(size.width * centre.x, size.height * centre.y),
                        radius = size.maxDimension * reach
                    )
                )
            }
            // Violet high on the left, blue on the right, magenta low on the left, deep violet in
            // the far corner: where they meet, the light goes soft rather than banded. The blooms
            // are pulled up and out to the frame so the middle of the page stays almost white; a
            // bloom whose radius covers the list is what tinted the whole page lavender.
            bloom(Offset(-0.08f, 0.16f), 0.40f, Color(0x4D7260FC))
            bloom(Offset(1.06f, 0.30f), 0.38f, Color(0x3D4E5A96))
            bloom(Offset(-0.02f, 0.98f), 0.34f, Color(0x40D9A8D0))
            bloom(Offset(1.02f, 1.00f), 0.32f, Color(0x333A3F78))
            // The white that keeps the list a light page: a veil over the middle of the screen,
            // fading out towards the frame so the colour stays where the edges are.
            drawRect(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0x8CFFFFFF),
                        Color(0x66FFFFFF),
                        Color(0x00FFFFFF)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.55f),
                    radius = size.maxDimension * 0.85f
                )
            )
        }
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
            // Barely there: on a lit page the sheet is a breath of white, not a panel.
            .background(Color(0x2EFFFFFF), shape)
            .border(1.dp, Color(0x4DFFFFFF), shape)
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
                elevation = 22.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x334C1D95),
                spotColor = Color(0x556D28D9)
            )
            .clip(shape)
            // The panel's own fill comes from the design: near-solid white on the light half, a
            // light film on the dark half. A hard-coded white card is what left a pale card with
            // light ink on it on the dark screen.
            // Glass, not a white box: the aurora comes through at about half strength, with a
            // hairline of light along the edge and a soft shadow so the card sits above the page.
            .background(Color(0x8CF6F2FF), shape)
            .border(1.dp, Color(0xCCFFFFFF), shape)
    ) { content() }
}
