// The phone's one bottom pill, after Twine's ReaderActionPill
// (reader/ui/ReaderViewBottomBar.kt, github.com/msasikanth/twine, GPL-3.0):
// a wrap-content dark pill that changes shape in place instead of stacking
// panels. The menu button is always there. A poem on screen adds like, share
// and the poet; a poem with a recitation adds the play toggle; while a
// recitation is loaded the pill becomes Twine's mini-player — the portrait
// ring and the play/pause toggle next to the menu — and like / share / poet
// slide away.

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillShape
import net.ganjoorak.app.ui.components.PillSizeSpringSpec
import net.ganjoorak.app.ui.components.PillToggleButton
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.player.NowPlayingRing
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.ui.poem.PoemChrome
import net.ganjoorak.app.ui.theme.LocalPillColors

private val ItemEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandHorizontally(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Start)

private val ItemExit = fadeOut(tween(durationMillis = 100)) +
    shrinkHorizontally(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Start)

@Composable
fun AppPill(
    onOpenMenu: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = AppGraph.instance.player
    val playerState by player.state.collectAsState()
    val isActive by remember { derivedStateOf { playerState.isActive } }
    val isPlaying by remember { derivedStateOf { playerState.isPlaying } }

    val published = LocalPoemChromeHost.current.current
    var lastChrome by remember { mutableStateOf<PoemChrome?>(null) }
    if (published != null) lastChrome = published
    val chrome = published ?: lastChrome

    val hasPoem = published != null
    val canPlayPoem = published != null && published.poem.recitations.isNotEmpty()
    val showToggle = isActive || canPlayPoem
    val showActions = hasPoem && !isActive
    val pill = LocalPillColors.current

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = pill.container,
        contentColor = pill.content,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, pill.border),
    ) {
        Row(
            Modifier
                .wrapContentWidth()
                .height(PillBarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillIconButton("منو", Icons.Filled.Menu, onOpenMenu, minWidth = PillBarSlotWidth)

            AnimatedVisibility(visible = isActive, enter = ItemEnter, exit = ItemExit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    NowPlayingRing(player = player, onOpen = onOpenPlayer)
                }
            }

            AnimatedVisibility(visible = showToggle, enter = ItemEnter, exit = ItemExit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    if (isActive) {
                        PillToggleButton(
                            label = if (isPlaying) "توقف" else "پخش",
                            icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            onClick = player::toggle,
                            active = isPlaying,
                        )
                    } else {
                        PillToggleButton(
                            label = "پخش خوانش",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { chrome?.onPlay?.invoke() },
                            onLongClick = { chrome?.onPlayLongPress?.invoke() },
                            active = false,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showActions, enter = ItemEnter, exit = ItemExit) {
                if (chrome != null) {
                    Row(
                        Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PillIconButton(
                            if (chrome.isSaved) "حذف از پسندیده‌ها" else "پسندیدن",
                            if (chrome.isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            chrome.onToggleSave,
                            tint = if (chrome.isSaved) pill.error else null,
                            minWidth = PillBarSlotWidth,
                        )
                        PillIconButton("هم‌رسانی", Icons.Filled.Share, chrome.onShare, minWidth = PillBarSlotWidth)
                        val key = chrome.poem.poetKey
                        val openPoet = chrome.onOpenPoet
                        if (key != null && openPoet != null) {
                            PillItemButton(onClick = { openPoet(key) }, description = chrome.poem.poetName, minWidth = PillBarSlotWidth) {
                                PoetAvatar(chrome.poem.poetName, chrome.poem.poetImageUrl, 30.dp, container = pill.innerInactive, content = pill.content)
                            }
                        }
                    }
                }
            }
        }
    }
}
