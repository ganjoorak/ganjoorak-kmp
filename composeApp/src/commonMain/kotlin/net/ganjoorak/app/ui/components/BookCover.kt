package net.ganjoorak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.local.PoemFont
import net.ganjoorak.app.ui.theme.fontFamilyFor

/** The deep tones of the site's twelve cover palettes (poetBookShelf.ts), in the same order. */
private val DeepTones = longArrayOf(
    0xFF4F5D48, 0xFF6E4A42, 0xFF3E4D5C, 0xFF6B5340, 0xFF2F4F4C, 0xFF4A3A50,
    0xFF5A4E38, 0xFF3A4060, 0xFF6A4034, 0xFF35545C, 0xFF6B4A40, 0xFF3F5238,
)

/** The site's deterministic 32-bit FNV-1a hash of "title|author". */
private fun hashCoverKey(title: String, author: String): Long {
    var hash = 2166136261L.toInt()
    for (ch in "${title.trim()}|${author.trim()}") {
        hash = (hash xor ch.code) * 16777619
    }
    return hash.toLong() and 0xFFFFFFFFL
}

/**
 * The palette index of each title on one shelf, exactly as the site picks them: the hash picks one,
 * and a palette already used by an earlier book on the shelf moves on to the next free one.
 */
fun shelfCoverPalettes(titles: List<String>, author: String): List<Int> {
    val used = HashSet<Int>()
    return titles.map { title ->
        var palette = (hashCoverKey(title, author) % DeepTones.size).toInt()
        var guard = 0
        while (palette in used && guard < DeepTones.size) {
            palette = (palette + 1) % DeepTones.size
            guard += 1
        }
        used += palette
        palette
    }
}

/** Linen cloth in near-charcoal: the palette's deep tone with a faint trace of its hue. */
private fun clothColor(palette: Int): Color {
    val c = Color(DeepTones[palette])
    val r = c.red * 255f
    val g = c.green * 255f
    val b = c.blue * 255f
    val gray = 0.2126f * r + 0.7152f * g + 0.0722f * b
    fun ch(v: Float) = (((gray + (v - gray) * 0.5f) * 0.62f).coerceIn(0f, 255f)) / 255f
    return Color(ch(r), ch(g), ch(b))
}

private val Ink = Color(0xFFEAE7D6)
private val Trim = Color(0xFFD9D3BF)
private val Frame = Color(0xFFEAE3CF)

/**
 * The site's cloth-bound book cover (PoetBookCoverFace): linen cloth, an inset frame, the title
 * centred over a rule with a small diamond, the author near the foot and the spine shaded on the
 * right edge, where RTL books bind. Always drawn the same in light and dark themes.
 */
@Composable
fun BookCover(title: String, author: String, palette: Int, modifier: Modifier = Modifier) {
    val cloth = remember(palette) { clothColor(palette) }
    val shape = AbsoluteRoundedCornerShape(topLeft = 10.dp, topRight = 5.dp, bottomRight = 5.dp, bottomLeft = 10.dp)
    val font = fontFamilyFor(PoemFont.Parastoo)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(5f / 7f)
            .shadow(3.dp, shape)
            .clip(shape)
            .border(1.dp, Color.Black.copy(alpha = 0.12f), shape),
    ) {
        val density = LocalDensity.current
        val width = maxWidth
        val unit = width / 100f
        fun sp(cqw: Float) = with(density) { (unit * cqw).toSp() }
        Canvas(Modifier.fillMaxSize()) { drawCloth(cloth) }
        // The band stops short of the spine, as on the site.
        Box(Modifier.fillMaxSize().padding(end = width * 0.076f), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().padding(horizontal = width * 0.12f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title,
                    style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = sp(12f), lineHeight = sp(12f * 1.35f)),
                    color = Ink,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(unit * 5.5f))
                Canvas(Modifier.fillMaxWidth(0.32f).height(unit * 2.6f)) {
                    val y = size.height / 2
                    val line = Trim.copy(alpha = 0.7f)
                    drawLine(line, Offset(0f, y), Offset(size.width * 0.42f, y), 1.dp.toPx())
                    drawLine(line, Offset(size.width * 0.58f, y), Offset(size.width, y), 1.dp.toPx())
                    val d = size.height
                    rotate(45f, Offset(size.width / 2, y)) {
                        drawRect(Trim.copy(alpha = 0.75f), Offset(size.width / 2 - d / 2, y - d / 2), Size(d, d))
                    }
                }
            }
            Text(
                author,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = unit * 15f),
                style = TextStyle(fontFamily = font, fontSize = sp(6f)),
                color = Ink.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloth(cloth: Color) {
    val w = size.width
    val h = size.height
    drawRect(cloth)
    // Linen: fine horizontal weft lines, light and dark, with a slightly lighter warp.
    val step = 2.dp.toPx()
    var y = 0f
    var i = 0
    while (y < h) {
        val light = (i * 7919 % 5) / 5f
        drawRect(
            if (i % 2 == 0) Color.White.copy(alpha = 0.02f + 0.03f * light) else Color.Black.copy(alpha = 0.03f + 0.04f * light),
            Offset(0f, y),
            Size(w, 1f.coerceAtLeast(step / 2)),
        )
        y += step
        i += 1
    }
    var x = 0f
    i = 0
    while (x < w) {
        drawRect(Color.White.copy(alpha = 0.006f * (1 + i * 31 % 3)), Offset(x, 0f), Size(1f, h))
        x += 3.dp.toPx()
        i += 1
    }
    drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Black.copy(alpha = 0.1f)), Offset.Zero, Offset(w, h)))
    // Spine on the right edge.
    drawRect(
        Brush.horizontalGradient(
            0f to Color.Transparent,
            0.92f to Color.Transparent,
            0.92f to Color.Black.copy(alpha = 0.18f),
            0.924f to Color.Black.copy(alpha = 0.18f),
            0.924f to Color.White.copy(alpha = 0.08f),
            0.96f to Color.Black.copy(alpha = 0.06f),
            1f to Color.Black.copy(alpha = 0.14f),
        ),
    )
    // Debossed frame: inset 5.4% top and bottom, 7.6% from the open edge and 13.2% from the spine.
    val topLeft = Offset(w * 0.076f, h * 0.054f)
    val frameSize = Size(w * (1f - 0.076f - 0.132f), h * (1f - 2 * 0.054f))
    val r = CornerRadius(2.dp.toPx())
    drawRoundRect(Color.Black.copy(alpha = 0.22f), topLeft + Offset(1.dp.toPx(), 1.dp.toPx()), frameSize, r, Stroke(1.dp.toPx()))
    drawRoundRect(Frame.copy(alpha = 0.42f), topLeft, frameSize, r, Stroke(1.dp.toPx()))
}
