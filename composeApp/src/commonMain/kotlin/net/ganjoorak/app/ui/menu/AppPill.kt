// The phone's one bottom panel, after Twine's reader panel
// (reader/ui/ReaderScreen.kt + ReaderViewBottomBar.kt, github.com/msasikanth/twine,
// GPL-3.0): the action pill — menu, and with a poem on screen like, share
// and the poet — and, docked on top of it, Twine's now-playing strip. The
// strip shows while a recitation is loaded and, when the poem on screen has
// a recitation, to offer it; the play button lives there, above the menu,
// never in the action row. Tapping the strip expands this same pill into the
// recitation menu (not a separate sheet); the play button shared-element
// morphs into the expanded transport so only one play control is on screen.
// While picking مصرع to share the whole pill turns into the selection bar
// (PoemSelectionRow).

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillPanelShape
import net.ganjoorak.app.ui.components.PillSizeSpringSpec
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.player.ExpandedPlayer
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.player.NowPlayingStrip
import net.ganjoorak.app.ui.player.RecitationQueue
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.ui.poem.PoemChrome
import net.ganjoorak.app.ui.poem.PoemChromeHost
import net.ganjoorak.app.ui.poem.PoemSelectionChrome
import net.ganjoorak.app.ui.poem.PoemSelectionRow
import net.ganjoorak.app.ui.theme.LocalPillColors
import net.ganjoorak.app.ui.theme.MotionTokens

private val ItemEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandHorizontally(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Start)

private val ItemExit = fadeOut(tween(durationMillis = 100)) +
    shrinkHorizontally(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Start)

private val StripEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandVertically(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Bottom)

private val StripExit = fadeOut(tween(durationMillis = 100)) +
    shrinkVertically(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Bottom)

private const val PlaySharedKey = "pillPlay"

@OptIn(ExperimentalSharedTransitionApi::class)
private val PlayBoundsTransform = BoundsTransform { _, _ -> MotionTokens.spatial() }

/** Whether [AppPill] shows its now-playing strip; the shell reserves its height under content then. */
@Composable
fun nowPlayingStripVisible(host: PoemChromeHost): Boolean {
    val state by AppGraph.instance.player.state.collectAsState()
    val chrome = host.current
    if (chrome?.selection != null) return false
    return state.isActive || (chrome != null && chrome.poem.recitations.isNotEmpty())
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppPill(
    onOpenMenu: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPoem: (PoemRef) -> Unit = {},
) {
    val player = AppGraph.instance.player
    val state by player.state.collectAsState()
    val host = LocalPoemChromeHost.current
    val listHost = LocalRecitationListHost.current
    val published = host.current
    var lastChrome by remember { mutableStateOf<PoemChrome?>(null) }
    if (published != null) lastChrome = published
    val chrome = published ?: lastChrome
    val selection = published?.selection
    var lastSelection by remember { mutableStateOf<PoemSelectionChrome?>(null) }
    if (selection != null) lastSelection = selection
    val showStrip = nowPlayingStripVisible(host)
    val recitations = if (state.isActive && state.recitations.isNotEmpty()) {
        state.recitations
    } else {
        chrome?.poem?.recitations.orEmpty()
    }
    val canExpand = showStrip && recitations.isNotEmpty() && selection == null
    val expanded = listHost.open && canExpand
    val pill = LocalPillColors.current

    LaunchedEffect(selection != null) {
        if (selection != null) listHost.open = false
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = expanded,
        onBackCompleted = { listHost.open = false },
    )

    val onPlayPause: () -> Unit = {
        if (state.isActive) player.toggle() else chrome?.onPlay?.invoke()
    }

    SharedTransitionLayout(modifier) {
        Surface(
            modifier = Modifier
                .animateContentSize(MotionTokens.spatial<IntSize>())
                .then(if (expanded) Modifier.fillMaxWidth() else Modifier.wrapContentWidth().widthIn(min = StripMinWidth)),
            shape = PillPanelShape,
            color = pill.container,
            contentColor = pill.content,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, pill.border),
        ) {
            Column(
                Modifier.animateContentSize(MotionTokens.spatial<IntSize>()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(
                    targetState = expanded,
                    transitionSpec = {
                        fadeIn(tween(durationMillis = 90, delayMillis = 30)) togetherWith
                            fadeOut(tween(durationMillis = 70)) using
                            SizeTransform(clip = false) { _, _ -> MotionTokens.spatial() }
                    },
                    label = "pillPlayer",
                ) { isExpanded ->
                    val playModifier = Modifier.sharedElement(
                        rememberSharedContentState(key = PlaySharedKey),
                        animatedVisibilityScope = this,
                        boundsTransform = PlayBoundsTransform,
                    )
                    if (isExpanded) {
                        Column(Modifier.fillMaxWidth()) {
                            if (state.isActive) {
                                ExpandedPlayer(
                                    player = player,
                                    state = state,
                                    onOpenPoem = onOpenPoem,
                                    playButtonModifier = playModifier,
                                    onPlayClick = onPlayPause,
                                )
                            } else {
                                NowPlayingStrip(
                                    label = chrome?.poem?.recitations?.firstOrNull()?.artist
                                        ?.takeIf { it.isNotBlank() } ?: "پخش خوانش",
                                    isPlaying = false,
                                    isBuffering = false,
                                    progress = null,
                                    onOpenClick = { listHost.open = false },
                                    onPlayPauseClick = onPlayPause,
                                    onPlayPauseLongClick = null,
                                    onStopClick = { listHost.open = false },
                                    playButtonModifier = playModifier,
                                )
                            }
                            RecitationQueue(
                                recitations = recitations,
                                currentId = state.recitation?.id,
                                isPlaying = state.isPlaying,
                                onDarkPill = true,
                                onSelect = { chosen ->
                                    if (state.isActive) player.playRecitation(chosen)
                                    else chrome?.poem?.let { player.play(it, chosen) }
                                },
                            )
                        }
                    } else if (showStrip) {
                        if (state.isActive) {
                            NowPlayingStrip(
                                label = state.recitation?.artist?.takeIf { it.isNotBlank() }
                                    ?: state.poemTitle.ifBlank { "در حال پخش" },
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                progress = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f,
                                onOpenClick = onOpenPlayer,
                                onPlayPauseClick = onPlayPause,
                                onPlayPauseLongClick = onOpenPlayer,
                                onStopClick = player::stop,
                                playButtonModifier = playModifier,
                            )
                        } else if (chrome != null) {
                            val reciter = chrome.poem.recitations.firstOrNull()?.artist.orEmpty()
                            NowPlayingStrip(
                                label = reciter.ifBlank { "پخش خوانش" },
                                isPlaying = false,
                                isBuffering = false,
                                progress = null,
                                onOpenClick = onOpenPlayer,
                                onPlayPauseClick = onPlayPause,
                                onPlayPauseLongClick = { onOpenPlayer() },
                                onStopClick = null,
                                playButtonModifier = playModifier,
                            )
                        }
                    }
                }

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
        }
    }
}

/** The strip's narrowest width, for when the action row is just the menu: room for the name. */
private val StripMinWidth = 200.dp
