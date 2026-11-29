package net.ganjoorak.app.ui.menu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Our own glue for Twine's hide-on-scroll behaviour (see
 * [BottomBarScrollBehavior], copied verbatim from Twine). Twine's bar is one
 * composable, so it sets the hide limit from its own `onSizeChanged`; our
 * bottom stack is split across two subtrees — the shell chrome (mini-player
 * + destination pill, measured in [PhoneAppChrome]) and the unified poem bar
 * (measured in `PhonePoemFloatingControls`) — so the limit is the sum of
 * both measured heights and the whole stack slides fully off-screen as one
 * unit. The offset setter coerces into `[limit, 0]`, so a growing bar (a
 * recitation starting) self-corrects instead of peeking out.
 */
internal class BottomBarHideState(val behavior: BottomBarScrollBehavior) {
    // Backing fields are named differently from the setters below: a
    // `private var chromeHeightPx` would generate a private
    // setChromeHeightPx(F)V that clashes on the JVM with the explicit
    // setter of the same signature.
    private var chromeHeightPxValue by mutableFloatStateOf(0f)
    private var barHeightPxValue by mutableFloatStateOf(0f)

    fun setChromeHeightPx(heightPx: Float) {
        if (chromeHeightPxValue == heightPx) return
        chromeHeightPxValue = heightPx
        updateLimit()
    }

    fun setBarHeightPx(heightPx: Float) {
        if (barHeightPxValue == heightPx) return
        barHeightPxValue = heightPx
        updateLimit()
    }

    private fun updateLimit() {
        behavior.state.heightOffsetLimit = -(chromeHeightPxValue + barHeightPxValue)
    }
}

/**
 * Provided by the shell in `AppShell`; the phone chrome and the unified poem
 * bar both read it. The default is inert (no scroll behaviour, limit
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
