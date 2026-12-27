package net.ganjoorak.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.ui.player.DesktopPlayerBar

/**
 * Desktop window chrome, Twine-style: an inline navigation pane flush to
 * the physical right (RTL leading) edge sits in a row beside the content.
 * Expanding it pushes the content (and the wide player bar, which spans
 * only the content column) narrower instead of overlaying it; there is no
 * scrim in inline mode. On narrow windows the pane stays a collapsed rail
 * and the expanded drawer becomes a modal-like overlay with a scrim, so
 * the content keeps a usable width. Poem actions live in the pane (see
 * [AppInlineSideNav]). The phone MiniPlayer pill is replaced here by the
 * wide [DesktopPlayerBar]; the shared `miniPlayer` slot is only used by
 * the phone-chrome fallback (see [AppLayoutChrome]).
 */
@Composable
fun DesktopAppChrome(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    navContent: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Below this the expanded drawer would leave the content too
            // narrow, so it overlays instead of pushing.
            val inline = maxWidth >= InlineNavMinWindowWidth
            Row(Modifier.fillMaxSize()) {
                AppInlineSideNav(
                    current = current,
                    favoritesCount = favoritesCount,
                    hasUnseenStories = hasUnseenStories,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    inline = inline,
                    onSelect = onSelect,
                    onOpenSearch = onOpenSearch,
                )
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Box(Modifier.weight(1f)) { navContent() }
                    DesktopPlayerBar(player = AppGraph.instance.player)
                }
            }
            if (!inline && expanded) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { expanded = false },
                )
                AppExpandedNavDrawer(
                    current = current,
                    favoritesCount = favoritesCount,
                    hasUnseenStories = hasUnseenStories,
                    onSelect = onSelect,
                    onOpenSearch = onOpenSearch,
                    onCollapse = { expanded = false },
                    dismissOnSelection = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(DesktopDrawerWidth)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

/** Windows narrower than this get the overlay drawer instead of inline expansion. */
private val InlineNavMinWindowWidth = 760.dp
