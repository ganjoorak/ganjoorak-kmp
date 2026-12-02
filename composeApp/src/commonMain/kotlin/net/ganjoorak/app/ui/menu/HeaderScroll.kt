package net.ganjoorak.app.ui.menu

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * Hide-on-scroll for a screen's header (the poem title and the rows under it), reusing the pill's
 * [BottomBarScrollBehavior]: it hides while the content scrolls down and comes straight back on any
 * scroll up. Put [connection] on the scrolling content's parent, translate the header by [offset]
 * (zero to minus its height) and report that height through [setHeight].
 */
internal class HeaderScroll(private val behavior: BottomBarScrollBehavior) {
    val connection: NestedScrollConnection get() = behavior.nestedScrollConnection
    val offset: Float get() = behavior.state.heightOffset

    fun setHeight(px: Float) {
        behavior.state.heightOffsetLimit = -px
    }

    suspend fun show() {
        val state = behavior.state
        if (state.heightOffset != 0f) {
            animate(state.heightOffset, 0f, animationSpec = MotionTokens.spatial()) { value, _ -> state.heightOffset = value }
        }
    }
}

@Composable
internal fun rememberHeaderScroll(): HeaderScroll {
    val behavior = rememberBottomBarScrollBehavior(snapAnimationSpec = MotionTokens.spatial())
    return remember(behavior) { HeaderScroll(behavior) }
}
