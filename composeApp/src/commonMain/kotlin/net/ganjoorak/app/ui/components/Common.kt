package net.ganjoorak.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.Image
import coil3.compose.AsyncImage

/** What the loading shimmer stands in for. */
enum class LoadingSkeleton { Poem, List, Row }

/**
 * A light band sweeping across a placeholder. A repeating tween, not a spatial
 * spring: it has to loop for as long as the content is missing.
 */
@Composable
fun Modifier.shimmer(): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerShift",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceBright
    val travel = progress.value
    return drawBehind {
        val width = size.width
        val brush = Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(width * (travel - 0.6f), 0f),
            end = Offset(width * (travel + 0.4f), size.height),
        )
        drawRect(brush)
    }
}

@Composable
fun ShimmerBlock(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    Box(modifier.clip(shape).shimmer())
}

/** Placeholder drawn where content is still loading, instead of a spinner. */
@Composable
fun LoadingBox(
    modifier: Modifier = Modifier,
    skeleton: LoadingSkeleton = LoadingSkeleton.Poem,
) {
    val body = Modifier.semantics { contentDescription = "در حال بارگذاری" }
    when (skeleton) {
        LoadingSkeleton.Poem -> PoemShimmer(modifier.then(body).fillMaxSize())
        LoadingSkeleton.List -> ListShimmer(modifier.then(body).fillMaxWidth(), rows = 4)
        LoadingSkeleton.Row -> ListShimmer(modifier.then(body).fillMaxWidth(), rows = 1)
    }
}

@Composable
private fun PoemShimmer(modifier: Modifier) {
    Column(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 32.dp, top = 56.dp, end = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShimmerBlock(Modifier.width(168.dp).height(22.dp))
        ShimmerBlock(Modifier.width(96.dp).height(12.dp))
        Spacer(Modifier.height(10.dp))
        repeat(6) { index ->
            ShimmerBlock(Modifier.fillMaxWidth(if (index % 2 == 0) 0.84f else 0.58f).height(16.dp))
        }
    }
}

@Composable
private fun ListShimmer(modifier: Modifier, rows: Int) {
    Column(
        modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(rows) {
            // Fixed bar widths. weight() crashes when this row is measured
            // with an infinite max width, which a lazy item can hand down.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ShimmerBlock(Modifier.size(48.dp), CircleShape)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBlock(Modifier.width(148.dp).height(14.dp))
                    ShimmerBlock(Modifier.width(96.dp).height(12.dp))
                }
            }
        }
    }
}

@Composable
fun MessageBox(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EmptyStateIcon(icon)
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (body != null) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            action?.invoke()
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    MessageBox(
        icon = Icons.Filled.CloudOff,
        title = message,
        modifier = modifier,
        action = {
            FilledTonalButton(onClick = onRetry) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text("تلاش دوباره", modifier = Modifier.padding(start = 8.dp))
            }
        },
    )
}

/** Circular poet portrait with the name's initial underneath as a fallback. */
@Composable
fun PoetAvatar(
    name: String,
    imageUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    /** Receives the loaded image (for portrait-colour extraction); null when it fails. */
    onImageLoaded: ((Image) -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    /** Poet key; when set, the portrait travels to the poet page (and back) on navigation. */
    sharedKey: String? = null,
) {
    Box(
        modifier
            .then(if (sharedKey != null) Modifier.navSharedElement("poet-$sharedKey") else Modifier)
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.take(1),
            style = if (size >= 64.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            color = content,
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onSuccess = { state -> onImageLoaded?.invoke(state.result.image) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** The large tonal badge that heads every empty and error state. */
@Composable
fun EmptyStateIcon(icon: ImageVector) {
    TonalIcon(
        icon,
        size = 72.dp,
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}

/** A full-width section heading; same look as [SectionLabel], without the reading-width cap. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}
