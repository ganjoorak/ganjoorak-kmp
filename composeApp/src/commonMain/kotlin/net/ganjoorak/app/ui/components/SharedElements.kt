package net.ganjoorak.app.ui.components

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * The shared-transition scope around the NavDisplay, provided by the app shell. Null outside
 * it (sheets, the pill, previews), where [navSharedElement] and [navSharedBounds] do nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalNavSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val NavBoundsTransform = BoundsTransform { _, _ -> MotionTokens.spatial() }

/** The same [key] on two destinations makes this element travel between them (an image that keeps its look). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.navSharedElement(key: String): Modifier {
    val scope = LocalNavSharedTransitionScope.current ?: return this
    return with(scope) {
        sharedElement(
            rememberSharedContentState(key),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = NavBoundsTransform,
        )
    }
}

/** Like [navSharedElement] for content that differs between the two sides, such as a title at two sizes. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.navSharedBounds(key: String): Modifier {
    val scope = LocalNavSharedTransitionScope.current ?: return this
    return with(scope) {
        sharedBounds(
            rememberSharedContentState(key),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = NavBoundsTransform,
        )
    }
}
