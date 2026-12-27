package net.ganjoorak.app.ui.menu

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Our own glue for Twine's hide-on-scroll behaviour (see
 * [BottomBarScrollBehavior], copied verbatim from Twine). Twine's bar sets the
 * hide limit from its own `onSizeChanged`; the phone chrome does the same
 * with the pill's measured height (pill + bottom margin), so the pill slides
 * fully off-screen. The offset setter coerces into `[limit, 0]`, so a
 * growing pill self-corrects instead of peeking out.
 */
internal class BottomBarHideState(val behavior: BottomBarScrollBehavior) {
    fun setChromeHeightPx(heightPx: Float) {
        behavior.state.heightOffsetLimit = -heightPx
    }
}

/**
 * Provided by the shell in `AppShell`; the phone chrome reads it. The default is inert (no scroll behaviour, limit
 * unsettled) and only exists so previews and the desktop rail — which never
 * touch the bottom stack — do not need a provider.
 */
internal val LocalBottomBarHideState = staticCompositionLocalOf {
    BottomBarHideState(
        BottomBarScrollBehavior(
            BottomBarState(-Float.MAX_VALUE, 0f, 0f),
            snapAnimationSpec = null,
            flingAnimationSpec = null,
        ),
    )
}
