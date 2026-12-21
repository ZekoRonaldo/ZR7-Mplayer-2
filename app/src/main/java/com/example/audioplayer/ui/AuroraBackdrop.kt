package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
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
                    0f to Color(0xFFE4DCF9),
                    0.34f to Color(0xFFEDE7FB),
                    0.68f to Color(0xFFDCD3F0),
                    1f to Color(0xFFC9C2DF)
                )
            )
        )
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
            // the far corner: where they meet, the light goes soft rather than banded.
            // Four hues, at four different strengths, in four different places: the board's sky is
            // not one colour darkened. Violet and blue up top, pink and peach where the light falls
            // low, and a deep violet in the far corner to hold it down.
            bloom(Offset(-0.08f, 0.30f), 0.62f, Color(0x997260FC))
            bloom(Offset(1.10f, 0.42f), 0.58f, Color(0x805EA9FC))
            bloom(Offset(0.26f, 0.70f), 0.52f, Color(0x73EE8FB9))
            bloom(Offset(0.92f, 0.86f), 0.56f, Color(0x66DBA68F))
            bloom(Offset(0.04f, 1.10f), 0.58f, Color(0x664E5A96))
            // Light falling from above, so the top of the page is lit rather than merely pale.
            bloom(Offset(0.52f, -0.06f), 0.52f, Color(0x73FFFFFF))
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
