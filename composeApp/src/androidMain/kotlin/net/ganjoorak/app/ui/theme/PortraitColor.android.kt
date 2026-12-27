package net.ganjoorak.app.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.Color
import coil3.BitmapImage
import coil3.Image

/**
 * Android: dominant colour of the Coil bitmap — the average of saturated,
 * mid-tone pixels of a 32px downscale. Returns null when the image is not a
 * bitmap or too few pixels qualify (grey/white portraits fall back neutral).
 *
 * Coil decodes to a hardware bitmap by default. [Bitmap.getPixels] and a
 * software scale both throw on that config, which crashed the poet page as
 * soon as the portrait arrived. Copy to ARGB_8888 first, and swallow any
 * leftover bitmap failure so a portrait never takes the page down.
 */
actual fun dominantColor(image: Image): Color? {
    val source = (image as? BitmapImage)?.bitmap ?: return null
    if (source.isRecycled || source.width < 1 || source.height < 1) return null
    val owned = ArrayList<Bitmap>(2)
    return try {
        val software = softwareBitmap(source, owned) ?: return null
        val scaled = if (software.width == 32 && software.height == 32) {
            software
        } else {
            Bitmap.createScaledBitmap(software, 32, 32, true).also { created ->
                if (created !== software) owned += created
            }
        }
        averageSaturated(scaled)
    } catch (_: RuntimeException) {
        null
    } finally {
        for (bitmap in owned) {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}

/** A software bitmap we can read pixels from. Hardware sources are copied; the copy is tracked in [owned]. */
private fun softwareBitmap(source: Bitmap, owned: MutableList<Bitmap>): Bitmap? {
    val hardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE
    if (!hardware) return source
    return source.copy(Bitmap.Config.ARGB_8888, false)?.also { owned += it }
}

private fun averageSaturated(scaled: Bitmap): Color? {
    val pixels = IntArray(32 * 32)
    scaled.getPixels(pixels, 0, 32, 0, 0, 32, 32)
    var r = 0L
    var g = 0L
    var b = 0L
    var count = 0L
    for (pixel in pixels) {
        val a = pixel ushr 24 and 0xFF
        if (a < 128) continue
        val pr = pixel ushr 16 and 0xFF
        val pg = pixel ushr 8 and 0xFF
        val pb = pixel and 0xFF
        val max = maxOf(pr, pg, pb)
        val min = minOf(pr, pg, pb)
        if (max - min < 24) continue // near-grey: no hue to take
        val lum = (pr + pg + pb) / 3
        if (lum < 24 || lum > 232) continue // near-black / near-white
        r += pr
        g += pg
        b += pb
        count++
    }
    if (count < 100) return null // less than ~10% of pixels qualify
    return Color(
        red = (r / count).toInt() / 255f,
        green = (g / count).toInt() / 255f,
        blue = (b / count).toInt() / 255f,
        alpha = 1f,
    )
}
