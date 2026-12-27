package net.ganjoorak.app.ui.menu

import androidx.compose.animation.core.animate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * A screen header (the mode filter, the poem title and the chips under it) that follows Material's
 * enter-always top app bar behaviour: it collapses as the content scrolls down and comes straight back
 * on any scroll up. Put [connection] on the scrolling content's parent, translate the header by
 * [offset] (zero to minus its height), report its height through [setHeight] and pad the content by
 * [contentTop] so the verses follow the header's lower edge, as under a Scaffold's top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class HeaderScroll(private val behavior: TopAppBarScrollBehavior) {
    val connection: NestedScrollConnection get() = behavior.nestedScrollConnection
    val offset: Float get() = behavior.state.heightOffset

    fun setHeight(px: Float) {
        behavior.state.heightOffsetLimit = -px
    }

    /** The content's top padding in px for a header of [headerPx]: it shrinks as the header collapses. */
    fun contentTop(headerPx: Int, active: Boolean = true): Float =
        (headerPx + if (active) offset else 0f).coerceAtLeast(0f)

    suspend fun show() {
        val state = behavior.state
        if (state.heightOffset != 0f) {
            animate(state.heightOffset, 0f, animationSpec = MotionTokens.spatial()) { value, _ -> state.heightOffset = value }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberHeaderScroll(): HeaderScroll {
    val behavior = TopAppBarDefaults.enterAlwaysScrollBehavior(snapAnimationSpec = MotionTokens.spatial())
    return remember(behavior) { HeaderScroll(behavior) }
}
