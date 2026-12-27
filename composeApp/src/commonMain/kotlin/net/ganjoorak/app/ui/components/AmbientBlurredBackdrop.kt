package net.ganjoorak.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Dimension
import coil3.size.Size

/**
 * Twine-style ambient backdrop: the content image (here the poet's portrait)
 * is requested downscaled from Coil, blurred with a [BlurEffect] render
 * effect, saturation-adjusted, and faded vertically into the theme
 * background, so the top of the page carries the image's colours without
 * ever sitting behind readable text at full strength.
 *
 * When there is no image (or it fails to load) a tonal gradient in the theme
 * colours stands in, mirroring Twine's tonal fallback. [alpha] lets the
 * caller fade the whole layer out, e.g. as the poem scrolls.
 */
@Composable
fun AmbientBlurredBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    height: Dp = 300.dp,
    alpha: Float = 1f,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val density = LocalDensity.current
    val blurEffect = remember(density) {
        val radiusPx = with(density) { AmbientBlurRadius.toPx() }
        BlurEffect(radiusX = radiusPx, radiusY = radiusPx, edgeTreatment = TileMode.Decal)
    }
    val colorFilter = remember(isDark) {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(if (isDark) 1f else 1.1f) },
        )
    }
    var loaded by remember(imageUrl) { mutableStateOf(false) }
    val imageAlpha by animateFloatAsState(
        targetValue = if (loaded) AmbientImageMaxAlpha else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "ambientBackdropImageAlpha",
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) },
    ) {
        // Tonal fallback: always present under the image, and all that shows
        // when there is no portrait or the load fails.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f),
                        0.55f to colors.surfaceContainerHigh.copy(alpha = 0.6f),
                        1f to colors.background,
                    ),
                ),
        )
        if (!imageUrl.isNullOrBlank()) {
            val context = LocalPlatformContext.current
            val request = remember(imageUrl, context) {
                ImageRequest.Builder(context)
                    .data(imageUrl)
                    // Downscaled on purpose: the blur hides the softness and
                    // the decode stays cheap, like Twine's 100px-tall request.
                    .size(Size(Dimension.Undefined, height = AmbientBlurImageHeightPx))
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        renderEffect = blurEffect
                        this.alpha = imageAlpha
                    },
            )
            // Vertical fade into the background (below) keeps verses that
            // scroll under the top area readable.
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.background.copy(alpha = 0.18f),
                        0.55f to colors.background.copy(alpha = 0.55f),
                        1f to colors.background,
                    ),
                ),
        )
    }
}

private val AmbientBlurRadius = 48.dp
private const val AmbientBlurImageHeightPx = 100
private const val AmbientImageMaxAlpha = 0.85f
