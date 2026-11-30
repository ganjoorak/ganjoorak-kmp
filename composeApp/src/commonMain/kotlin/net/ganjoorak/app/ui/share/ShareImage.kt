package net.ganjoorak.app.ui.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Share-card templates. [glow] lights the centre, [ornament] draws the frame, star and dividers. */
enum class ShareTheme(
    val label: String,
    val background: Color,
    val glow: Color,
    val vignette: Color,
    val title: Color,
    val text: Color,
    val muted: Color,
    val ornament: Color,
    val grain: Color,
) {
    Night(
        "شب",
        background = Color(0xFF121212),
        glow = Color(0xFF2A2A2A),
        vignette = Color(0xFF050505),
        title = Color(0xFFF2F2F2),
        text = Color(0xFFEDEDED),
        muted = Color(0x99FFFFFF),
        ornament = Color(0x47FFFFFF),
        grain = Color(0x0DFFFFFF),
    ),
    Paper(
        "کاغذ",
        background = Color(0xFFF1E4CB),
        glow = Color(0xFFFAF2E2),
        vignette = Color(0xFFDCC7A0),
        title = Color(0xFF3B2716),
        text = Color(0xFF3F2C1C),
        muted = Color(0xB03B2716),
        ornament = Color(0x80785A32),
        grain = Color(0x14583A1C),
    ),
    Ink(
        "مرکب",
        background = Color(0xFFF6F5F1),
        glow = Color(0xFFFFFFFF),
        vignette = Color(0xFFE4E2DC),
        title = Color(0xFF15171A),
        text = Color(0xFF1C1E22),
        muted = Color(0xA015171A),
        ornament = Color(0x5215171A),
        grain = Color(0x0F15171A),
    ),
}

enum class ShareLayout(val label: String) { Single("تک‌ستون"), Couplet("دوستون") }

const val SHARE_IMAGE_WIDTH = 1080
const val SHARE_IMAGE_HEIGHT = 1350
private const val SIDE_MARGIN = 130f
private const val COUPLET_MARGIN = 88f
private const val TEXT_TOP = 300f
private const val TEXT_BOTTOM = SHARE_IMAGE_HEIGHT - 300f

/** A measurer at 1px = 1sp so the image is laid out in its own pixel space, independent of the screen. */
fun shareTextMeasurer(resolver: FontFamily.Resolver) =
    TextMeasurer(resolver, Density(1f), LayoutDirection.Rtl)

/**
 * Draws the 1080×1350 share card: a lit, lightly grained ground in a double
 * hairline frame, the poet under a small شمسه, the verses large in the
 * middle over a faint star, and the title and site under an ornamental rule.
 */
fun renderShareImage(
    measurer: TextMeasurer,
    title: String,
    poet: String,
    lines: List<String>,
    theme: ShareTheme,
    font: FontFamily,
    layout: ShareLayout,
): ImageBitmap {
    val width = SHARE_IMAGE_WIDTH.toFloat()
    val height = SHARE_IMAGE_HEIGHT.toFloat()
    val bitmap = ImageBitmap(SHARE_IMAGE_WIDTH, SHARE_IMAGE_HEIGHT)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Rtl, Canvas(bitmap), Size(width, height)) {
        drawGround(theme)
        drawFrame(theme)
        val centre = Offset(width / 2, (TEXT_TOP + TEXT_BOTTOM) / 2)
        drawStar(centre, 400f, theme.ornament.copy(alpha = theme.ornament.alpha * 0.22f), Stroke(2f))
        drawStar(centre, 330f, theme.ornament.copy(alpha = theme.ornament.alpha * 0.14f), Stroke(1.5f))

        val contentWidth = (width - 2 * SIDE_MARGIN).toInt()
        drawStar(Offset(width / 2, 150f), 18f, theme.ornament, null)
        val poetLayout = measurer.measure(
            poet,
            style(font, 40, theme.title, FontWeight.Bold, lineHeightRatio = 1.3f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints.fixedWidth(contentWidth),
        )
        drawText(poetLayout, topLeft = Offset(SIDE_MARGIN, 185f))

        when (layout) {
            ShareLayout.Single -> drawSingleColumn(measurer, lines, theme, font, contentWidth)
            ShareLayout.Couplet -> drawCouplets(measurer, lines, theme, font, (width - 2 * COUPLET_MARGIN).toInt())
        }

        drawRule(Offset(width / 2, height - 238f), theme.ornament)
        val titleLayout = measurer.measure(
            title,
            style(font, 30, theme.muted, lineHeightRatio = 1.3f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints.fixedWidth(contentWidth),
        )
        drawText(titleLayout, topLeft = Offset(SIDE_MARGIN, height - 210f))
        val brand = measurer.measure(
            "ganjoorak.ir",
            style(FontFamily.Default, 22, theme.muted.copy(alpha = theme.muted.alpha * 0.75f), lineHeightRatio = 1.2f)
                .copy(letterSpacing = 3.sp, textDirection = TextDirection.Ltr),
            constraints = Constraints.fixedWidth(contentWidth),
        )
        drawText(brand, topLeft = Offset(SIDE_MARGIN, height - 140f))
    }
    return bitmap
}

private fun style(font: FontFamily, size: Int, color: Color, weight: FontWeight = FontWeight.Normal, lineHeightRatio: Float = 1.7f) =
    TextStyle(
        fontFamily = font,
        fontSize = size.sp,
        lineHeight = (size * lineHeightRatio).sp,
        fontWeight = weight,
        color = color,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
    )

/** The background: flat colour, a soft light behind the verses, darker edges, and a fixed fine grain. */
private fun DrawScope.drawGround(theme: ShareTheme) {
    drawRect(theme.background)
    val centre = Offset(size.width / 2, size.height * 0.46f)
    drawRect(Brush.radialGradient(0f to theme.glow, 1f to Color.Transparent, center = centre, radius = size.width * 0.72f))
    drawRect(
        Brush.radialGradient(
            0.55f to Color.Transparent,
            1f to theme.vignette.copy(alpha = 0.85f),
            center = Offset(size.width / 2, size.height / 2),
            radius = size.height * 0.78f,
        ),
    )
    val random = Random(1350)
    val points = List(14_000) { Offset(random.nextFloat() * size.width, random.nextFloat() * size.height) }
    drawPoints(points, PointMode.Points, theme.grain, strokeWidth = 2f, cap = StrokeCap.Round)
}

/** Two hairline frames with a small diamond at each corner of the inner one. */
private fun DrawScope.drawFrame(theme: ShareTheme) {
    val outer = 44f
    val inner = 58f
    drawRect(theme.ornament.copy(alpha = theme.ornament.alpha * 0.6f), Offset(outer, outer), Size(size.width - 2 * outer, size.height - 2 * outer), style = Stroke(1.5f))
    drawRect(theme.ornament, Offset(inner, inner), Size(size.width - 2 * inner, size.height - 2 * inner), style = Stroke(2f))
    listOf(
        Offset(inner, inner),
        Offset(size.width - inner, inner),
        Offset(inner, size.height - inner),
        Offset(size.width - inner, size.height - inner),
    ).forEach { drawDiamond(it, 9f, theme.ornament) }
}

private fun DrawScope.drawDiamond(centre: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(centre.x, centre.y - radius)
        lineTo(centre.x + radius, centre.y)
        lineTo(centre.x, centre.y + radius)
        lineTo(centre.x - radius, centre.y)
        close()
    }
    drawPath(path, color)
}

/** An eight-pointed star (two overlapping squares, the شمسه / khatam), filled when [stroke] is null. */
private fun DrawScope.drawStar(centre: Offset, radius: Float, color: Color, stroke: Stroke?) {
    val innerRadius = radius * 0.7654f
    val path = Path()
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angle = -PI / 2 + i * PI / 8
        val point = Offset(centre.x + (r * cos(angle)).toFloat(), centre.y + (r * sin(angle)).toFloat())
        if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    if (stroke == null) drawPath(path, color) else drawPath(path, color, style = stroke)
}

/** — ◆ — : a centred rule broken by a diamond. */
private fun DrawScope.drawRule(centre: Offset, color: Color) {
    val half = 90f
    val gap = 22f
    drawLine(color, Offset(centre.x - half, centre.y), Offset(centre.x - gap, centre.y), strokeWidth = 2f)
    drawLine(color, Offset(centre.x + gap, centre.y), Offset(centre.x + half, centre.y), strokeWidth = 2f)
    drawDiamond(centre, 8f, color)
}

/** Couplets stacked, each couplet's two مصرع close together and a breath between couplets. */
private fun DrawScope.drawSingleColumn(measurer: TextMeasurer, lines: List<String>, theme: ShareTheme, font: FontFamily, width: Int) {
    val maxHeight = TEXT_BOTTOM - TEXT_TOP
    val couplets = lines.chunked(2)

    fun measure(size: Int) = couplets.map { couplet ->
        measurer.measure(couplet.joinToString("\n"), style(font, size, theme.text, lineHeightRatio = 1.65f), constraints = Constraints.fixedWidth(width))
    }

    val (blocks, gap) = fit(52, 24, unwrapFloor = 34, gapRatio = 0.9f, maxHeight = maxHeight) { size ->
        measure(size).map { listOf(Placed(it, SIDE_MARGIN)) }
    }
    drawStacked(blocks, gap, maxHeight)
}

/**
 * Each couplet staggered the way divans are printed: the first مصرع set to
 * the right, the second to the left on the line below, so the type stays
 * large where side-by-side halves would not fit.
 */
private fun DrawScope.drawCouplets(measurer: TextMeasurer, lines: List<String>, theme: ShareTheme, font: FontFamily, width: Int) {
    val maxHeight = TEXT_BOTTOM - TEXT_TOP
    val boxWidth = (width * 0.8f).toInt()
    val pairs = lines.chunked(2)

    fun rows(size: Int) = pairs.map { pair ->
        val base = style(font, size, theme.text, lineHeightRatio = 1.6f)
        val right = measurer.measure(pair[0], base.copy(textAlign = TextAlign.Right), constraints = Constraints.fixedWidth(boxWidth))
        val left = pair.getOrNull(1)?.let { measurer.measure(it, base.copy(textAlign = TextAlign.Left), constraints = Constraints.fixedWidth(boxWidth)) }
        listOfNotNull(
            Placed(right, COUPLET_MARGIN + width - boxWidth),
            left?.let { Placed(it, COUPLET_MARGIN, dy = right.size.height.toFloat()) },
        )
    }

    val (chosen, gap) = fit(48, 24, unwrapFloor = 32, gapRatio = 0.75f, maxHeight = maxHeight, measure = ::rows)
    drawStacked(chosen, gap, maxHeight)
}

private class Placed(val layout: TextLayoutResult, val x: Float, val dy: Float = 0f) {
    val bottom: Float get() = dy + layout.size.height
}

private typealias Rows = List<List<Placed>>

/**
 * The largest size from [largest] down to [smallest] whose rows fit the
 * height, preferring one with every مصرع on a single line as long as that
 * keeps the type at [unwrapFloor] or above; failing both, [smallest].
 */
private inline fun fit(
    largest: Int,
    smallest: Int,
    unwrapFloor: Int,
    gapRatio: Float,
    maxHeight: Float,
    measure: (Int) -> Rows,
): Pair<Rows, Float> {
    var wrapped: Pair<Rows, Float>? = null
    var last: Pair<Rows, Float>? = null
    for (size in largest downTo smallest step 2) {
        val rows = measure(size)
        val gap = size * gapRatio
        last = rows to gap
        val height = rows.sumOf { row -> row.maxOf { it.bottom }.toDouble() }.toFloat() + gap * (rows.size - 1).coerceAtLeast(0)
        if (height > maxHeight) continue
        val unwrapped = rows.all { row -> row.all { it.layout.lineCount == it.layout.layoutInput.text.text.count { c -> c == '\n' } + 1 } }
        if (unwrapped) return rows to gap
        if (wrapped == null) wrapped = rows to gap
        if (size <= unwrapFloor) return wrapped
    }
    return wrapped ?: last ?: (emptyList<List<Placed>>() to 0f)
}

/** Draws [rows] vertically centred in the text area, dropping rows that would overflow it. */
private fun DrawScope.drawStacked(rows: Rows, gap: Float, maxHeight: Float) {
    var used = 0f
    val visible = rows.takeWhile { row ->
        val rowHeight = row.maxOf { it.bottom }
        val extra = if (used > 0f) gap else 0f
        (used + extra + rowHeight <= maxHeight || used == 0f).also { fits -> if (fits) used += extra + rowHeight }
    }
    var y = TEXT_TOP + (maxHeight - used).coerceAtLeast(0f) / 2
    visible.forEach { row ->
        row.forEach { drawText(it.layout, topLeft = Offset(it.x, y + it.dy)) }
        y += row.maxOf { it.bottom } + gap
    }
}
