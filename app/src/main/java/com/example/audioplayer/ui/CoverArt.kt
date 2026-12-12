package com.example.audioplayer.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A cover drawn to fill its box, with any flat bars in the picture itself taken out.
 *
 * Album art is often a video still padded to a square, so the file carries black bands above and
 * below the picture. Scaling cannot remove those bands: they are pixels in the file. This measures
 * the picture inside the file, crops to it, then fills the box with what is left, so a padded cover
 * fills the panel and an ordinary square cover comes through untouched.
 */
@Composable
internal fun CoverArt(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    var picture by remember(model) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(model) { mutableStateOf(false) }

    LaunchedEffect(model) {
        val loaded = withContext(Dispatchers.IO) { loadPicture(context, model) }
        picture = loaded
        failed = loaded == null
    }

    val shown = picture
    when {
        shown != null -> Image(
            bitmap = shown,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        failed -> fallback()
        else -> Box(modifier.background(ZR7Theme.tokens.elevated))
    }
}

private suspend fun loadPicture(context: Context, model: Any?): ImageBitmap? {
    if (model == null) return null
    val request = ImageRequest.Builder(context)
        .data(model)
        // The pixels are read to find the bars, so the bitmap cannot live only on the GPU.
        .allowHardware(false)
        .size(1200)
        .build()
    val result = context.imageLoader.execute(request)
    val drawable = (result as? SuccessResult)?.drawable ?: return null
    val source = drawable.toBitmapOrNull() ?: return null
    val cropped = cropToPicture(source)
    return cropped.asImageBitmap()
}

/** Drawable to bitmap, without pulling in an extension the module may not have. */
private fun android.graphics.drawable.Drawable.toBitmapOrNull(): Bitmap? {
    val width = intrinsicWidth
    val height = intrinsicHeight
    if (width <= 0 || height <= 0) return null
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

/**
 * The picture inside [source], with flat bars trimmed off.
 *
 * A band counts as a bar when nearly every pixel sampled along it is close to black. The search
 * stops a third of the way in from each edge, and a crop that would keep under 40% of the image is
 * thrown away, so a genuinely dark photograph is left alone.
 */
internal fun cropToPicture(source: Bitmap): Bitmap {
    val width = source.width
    val height = source.height
    val columnStep = (width / 32).coerceAtLeast(1)
    val rowStep = (height / 32).coerceAtLeast(1)

    fun rowIsBar(y: Int): Boolean {
        var dark = 0
        var seen = 0
        var x = 0
        while (x < width) {
            if (luma(source.getPixel(x, y)) < 26) dark++
            seen++
            x += columnStep
        }
        return seen > 0 && dark.toFloat() / seen > 0.98f
    }

    fun columnIsBar(x: Int): Boolean {
        var dark = 0
        var seen = 0
        var y = 0
        while (y < height) {
            if (luma(source.getPixel(x, y)) < 26) dark++
            seen++
            y += rowStep
        }
        return seen > 0 && dark.toFloat() / seen > 0.98f
    }

    var top = 0
    while (top < height / 3 && rowIsBar(top)) top++
    var bottom = height - 1
    while (bottom > height * 2 / 3 && rowIsBar(bottom)) bottom--
    var left = 0
    while (left < width / 3 && columnIsBar(left)) left++
    var right = width - 1
    while (right > width * 2 / 3 && columnIsBar(right)) right--

    val keptWidth = right - left + 1
    val keptHeight = bottom - top + 1
    if (keptWidth < width * 0.4f || keptHeight < height * 0.4f) return source
    if (keptWidth == width && keptHeight == height) return source
    return Bitmap.createBitmap(source, left, top, keptWidth, keptHeight)
}

private fun luma(color: Int): Int {
    val red = (color shr 16) and 0xFF
    val green = (color shr 8) and 0xFF
    val blue = color and 0xFF
    return (red * 299 + green * 587 + blue * 114) / 1000
}
