package net.ganjoorak.app.ui.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.platform.isDesktop
import net.ganjoorak.app.ui.components.LocalAppActions
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.player.NowPlayingStripHeight
import net.ganjoorak.app.ui.player.PlayerSheet

/** Gap between the pill and the bottom edge, above the system gesture bar. */
val FloatingNavBottomMargin = 12.dp

/** Extra breathing room kept under scrolling content so the last item clears the pill. */
private val ContentClearance = 8.dp

/**
 * Space the shell reserves under content for the floating pill: pill height
 * (+ the now-playing strip while it shows) + bottom margin + the
 * navigation-bars inset (+ a little clearance). Screens read it through
 * [LocalPersistentNavPadding], so no verse or list item is ever hidden
 * behind the pill.
 */
@Composable
fun floatingNavBottomReserve(stripVisible: Boolean): Dp {
    val navBars = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val strip = if (stripVisible) NowPlayingStripHeight else 0.dp
    return PillBarHeight + strip + FloatingNavBottomMargin + navBars + ContentClearance
}

@Composable
fun persistentBottomReserve(stripVisible: Boolean): Dp = floatingNavBottomReserve(stripVisible)

/**
 * Phone (and the desktop `GANJOORAK_NAV=bar` QA hook): the content fills the
 * screen and ONE pill floats above the bottom edge, Twine style — see
 * [AppPill]. Destinations live in the menu sheet the pill opens. The pill
 * slides down on scroll and returns on scroll up ([BottomBarScrollBehavior],
 * copied verbatim from Twine, through [LocalBottomBarHideState]); while a
 * recitation is loaded it never hides, so the player stays reachable. The
 * full player opens as a sheet from the pill's now-playing strip.
 */
@Composable
fun PhoneAppChrome(
    onOpenPoem: (PoemRef) -> Unit,
    navContent: @Composable () -> Unit,
) {
    val hideState = LocalBottomBarHideState.current
    val behavior = hideState.behavior
    val actions = LocalAppActions.current
    val listHost = LocalRecitationListHost.current
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    DisposableEffect(hideState) {
        onDispose { hideState.setChromeHeightPx(0f) }
    }

    Box(Modifier.fillMaxSize().nestedScroll(behavior.nestedScrollConnection)) {
        navContent()
        AppPill(
            onOpenMenu = actions.openMenu,
            onOpenPlayer = { listHost.open = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { translationY = -behavior.state.heightOffset }
                .onSizeChanged { hideState.setChromeHeightPx(it.height.toFloat()) }
                .padding(horizontal = 12.dp)
                .padding(bottom = if (isDesktop) 16.dp else FloatingNavBottomMargin + navBarsBottom),
        )
        PlayerSheet(onOpenPoem = onOpenPoem)
    }
}
