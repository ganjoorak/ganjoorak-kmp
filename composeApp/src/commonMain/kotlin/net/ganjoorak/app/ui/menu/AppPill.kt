// The phone's one bottom panel, after Twine's reader panel
// (reader/ui/ReaderScreen.kt + ReaderViewBottomBar.kt, github.com/msasikanth/twine,
// GPL-3.0): the action pill — menu, and with a poem on screen like, share
// and the poet — and, docked on top of it, Twine's now-playing strip. The
// strip shows while a recitation is loaded and, when the poem on screen has
// a recitation, to offer it; the play button lives there, above the menu,
// never in the action row. While picking مصرع to share the whole pill turns
// into the selection bar (PoemSelectionRow).

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillPanelShape
import net.ganjoorak.app.ui.components.PillSizeSpringSpec
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.player.NowPlayingStrip
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.ui.poem.PoemChrome
import net.ganjoorak.app.ui.poem.PoemChromeHost
import net.ganjoorak.app.ui.poem.PoemSelectionChrome
import net.ganjoorak.app.ui.poem.PoemSelectionRow
import net.ganjoorak.app.ui.theme.LocalPillColors

private val ItemEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandHorizontally(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Start)

private val ItemExit = fadeOut(tween(durationMillis = 100)) +
    shrinkHorizontally(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Start)

private val StripEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandVertically(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Bottom)

private val StripExit = fadeOut(tween(durationMillis = 100)) +
    shrinkVertically(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Bottom)

/** Whether [AppPill] shows its now-playing strip; the shell reserves its height under content then. */
@Composable
fun nowPlayingStripVisible(host: PoemChromeHost): Boolean {
    val state by AppGraph.instance.player.state.collectAsState()
    val chrome = host.current
    if (chrome?.selection != null) return false
    return state.isActive || (chrome != null && chrome.poem.recitations.isNotEmpty())
}

@Composable
fun AppPill(
    onOpenMenu: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = AppGraph.instance.player
    val state by player.state.collectAsState()
    val host = LocalPoemChromeHost.current
    val published = host.current
    var lastChrome by remember { mutableStateOf<PoemChrome?>(null) }
    if (published != null) lastChrome = published
    val chrome = published ?: lastChrome
    val selection = published?.selection
    var lastSelection by remember { mutableStateOf<PoemSelectionChrome?>(null) }
    if (selection != null) lastSelection = selection
    val showStrip = nowPlayingStripVisible(host)
    val pill = LocalPillColors.current

    Surface(
        modifier = modifier,
        shape = PillPanelShape,
        color = pill.container,
        contentColor = pill.content,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, pill.border),
    ) {
        // With a strip the pill widens to Twine's docked width ([StripMaxWidth])
        // and centres the action row; the strip's play button is inset by the
        // row's offset so it still sits right above the menu button.
        val strip: @Composable (Dp) -> Unit = { inset ->
            Box {
                AnimatedVisibility(visible = showStrip, enter = StripEnter, exit = StripExit) {
                    if (state.isActive) {
                        NowPlayingStrip(
                            poetName = state.poetName,
                            poetImageUrl = state.poetImageUrl,
                            label = listOf(state.poemTitle, state.recitation?.artist.orEmpty())
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                                .ifBlank { "در حال پخش" },
                            isPlaying = state.isPlaying,
                            isBuffering = state.isBuffering,
                            progress = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f,
                            onOpenClick = onOpenPlayer,
                            onPlayPauseClick = player::toggle,
                            onPlayPauseLongClick = onOpenPlayer,
                            onStopClick = player::stop,
                            startInset = inset,
                        )
                    } else if (chrome != null) {
                        val reciter = chrome.poem.recitations.firstOrNull()?.artist.orEmpty()
                        NowPlayingStrip(
                            poetName = chrome.poem.poetName,
                            poetImageUrl = chrome.poem.poetImageUrl,
                            label = if (reciter.isBlank()) "پخش خوانش" else "پخش خوانش • $reciter",
                            isPlaying = false,
                            isBuffering = false,
                            progress = null,
                            onOpenClick = chrome.onPlay,
                            onPlayPauseClick = chrome.onPlay,
                            onPlayPauseLongClick = chrome.onPlayLongPress,
                            onStopClick = null,
                            startInset = inset,
                        )
                    }
                }
            }
        }
        val row: @Composable () -> Unit = {
            AnimatedContent(
                targetState = selection != null,
                transitionSpec = { fadeIn(tween(180, delayMillis = 60)) togetherWith fadeOut(tween(100)) using SizeTransform(clip = false) },
                label = "pillMode",
            ) { selecting ->
                val picking = lastSelection
                if (selecting && picking != null) {
                    PoemSelectionRow(picking)
                } else {
                    Row(
                        Modifier
                            .wrapContentWidth()
                            .height(PillBarHeight)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillIconButton("منو", Icons.Filled.Menu, onOpenMenu, minWidth = PillBarSlotWidth)

                        AnimatedVisibility(visible = published != null, enter = ItemEnter, exit = ItemExit) {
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
                                            PoetAvatar(chrome.poem.poetName, chrome.poem.poetImageUrl, 32.dp, container = pill.innerInactive, content = pill.content)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        SubcomposeLayout(Modifier.animateContentSize(PillSizeSpringSpec)) { constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val rowPlaceable = subcompose("row", row).first().measure(loose)
            val stripWidth = maxOf(rowPlaceable.width, StripMaxWidth.roundToPx()).coerceAtMost(constraints.maxWidth)
            val rowX = (stripWidth - rowPlaceable.width) / 2
            val stripPlaceable = subcompose("strip") { strip(rowX.toDp()) }.first()
                .measure(loose.copy(minWidth = stripWidth, maxWidth = stripWidth))
            val hasStrip = stripPlaceable.height > 0
            val width = if (hasStrip) stripWidth else rowPlaceable.width
            layout(width, stripPlaceable.height + rowPlaceable.height) {
                stripPlaceable.placeRelative(0, 0)
                rowPlaceable.placeRelative(if (hasStrip) rowX else 0, stripPlaceable.height)
            }
        }
    }
}

/** Twine's docked now-playing strip width (`DockedNowPlayingStrip`), narrowed only by the screen. */
private val StripMaxWidth = 332.dp
