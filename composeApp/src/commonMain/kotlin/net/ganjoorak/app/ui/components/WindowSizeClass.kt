package net.ganjoorak.app.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The Material 3 window width buckets (600dp / 840dp breaks — the same
 * bounds Twine reads as `WIDTH_DP_LARGE_LOWER_BOUND` /
 * `WIDTH_DP_EXPANDED_LOWER_BOUND`). Twine gets them from
 * material3-adaptive's `currentWindowAdaptiveInfoV2()`, which needs a newer
 * material3 than our pinned 1.9.0; this is our own plumbing with the same
 * semantics and no new dependency: the root measures the window width and
 * provides the bucket, and anything below (sheets, navigation) reads it.
 * Phone portrait is Compact; tablets / unfolded foldables / desktop windows
 * are Medium or Expanded.
 */
enum class WindowWidthSizeClass { Compact, Medium, Expanded }

val LocalWindowWidthSizeClass = staticCompositionLocalOf { WindowWidthSizeClass.Compact }

/** Provides [LocalWindowWidthSizeClass] from the current window width. Wrap the shell in it once, at the root. */
@Composable
fun WindowSizeClassProvider(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthClass = when {
            maxWidth < 600.dp -> WindowWidthSizeClass.Compact
            maxWidth < 840.dp -> WindowWidthSizeClass.Medium
            else -> WindowWidthSizeClass.Expanded
        }
        CompositionLocalProvider(LocalWindowWidthSizeClass provides widthClass) { content() }
    }
}
