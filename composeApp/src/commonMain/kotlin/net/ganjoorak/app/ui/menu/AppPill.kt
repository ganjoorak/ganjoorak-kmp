// The phone's one bottom panel, after Twine's reader panel
// (reader/ui/ReaderScreen.kt + ReaderViewBottomBar.kt, github.com/msasikanth/twine,
// GPL-3.0): the action pill — menu, and with a poem on screen like, share
// and the poet — and, docked on top of it, the reciter's name. When the poem
// has a recitation the play button sits in the action row. Tapping the name
// grows this same surface into the player; it is not a second sheet. There is
// only ever one play button: it moves between the action row and the player as
// a shared element, so the player never shows a second one.

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillButtonSize
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillPanelShape
import net.ganjoorak.app.ui.components.PillSizeSpringSpec
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.components.playButtonBackground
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

/** Marks the one play button, in whichever place it currently shows, as the same shared element. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.playShared(visibility: AnimatedVisibilityScope): Modifier =
    Modifier.sharedElement(
        rememberSharedContentState(key = PlaySharedKey),
        animatedVisibilityScope = visibility,
        boundsTransform = PlayBoundsTransform,
    )

/** Whether [AppPill] shows its author strip; the shell reserves its height under content then. */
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
    onOpenPoem: (PoemRef) -> Unit,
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
    val listHost = LocalRecitationListHost.current
    val showPlayer = listHost.open && state.isActive && selection == null
    val poemOnScreen = published?.takeIf { it.poem.poetKey != null }
    val showPoet = listHost.poetOpen && poemOnScreen != null && selection == null && !showPlayer
    val pill = LocalPillColors.current
    val navigationEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)

    LaunchedEffect(state.isActive) {
        if (!state.isActive) listHost.open = false
    }
    LaunchedEffect(poemOnScreen == null, selection != null) {
        if (poemOnScreen == null || selection != null) listHost.poetOpen = false
    }
    NavigationBackHandler(
        state = navigationEventState,
        isBackEnabled = showPlayer || showPoet,
        onBackCompleted = { listHost.open = false; listHost.poetOpen = false },
    )

    val poemHasAudio = published != null && chrome != null && chrome.poem.recitations.isNotEmpty()
    val showPlay = state.isActive || poemHasAudio
    fun openPlayer() {
        if (!state.isActive) chrome?.onPlay?.invoke()
        if (player.state.value.isActive) listHost.open = true
    }
    fun onAuthorClick() {
        if (showPlayer) listHost.open = false else openPlayer()
    }
    fun onPlayClick() {
        if (state.isActive) player.toggle() else chrome?.onPlay?.invoke()
    }
    fun onPlayLongClick() {
        val poem = chrome?.poem
        if (poem != null && poem.recitations.isNotEmpty() && state.poemRef != poem.ref) {
            chrome.onPlayLongPress()
        } else if (!state.isActive) {
            chrome?.onPlayLongPress?.invoke()
            if (player.state.value.isActive) listHost.open = true
        } else {
            listHost.open = true
        }
    }

    CompositionLocalProvider(LocalContentColor provides pill.content) {
        // The layout carries the caller's modifier (alignment, padding, hide on
        // scroll); the surface inside it is what grows.
        SharedTransitionLayout(modifier) {
            // Clip sits outside the size animation so the player is revealed as
            // this surface grows up and out from the pill, instead of popping in
            // at full size. The shadow and border track the animated bounds.
            Box(
                Modifier
                    .shadow(16.dp, PillPanelShape)
                    .border(1.dp, pill.border, PillPanelShape)
                    .clip(PillPanelShape)
                    .animateContentSize(PillSizeSpringSpec, alignment = Alignment.BottomCenter)
                    .background(pill.container)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    Modifier.then(if (showPlayer || showPoet) Modifier.widthIn(max = 560.dp).fillMaxWidth() else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = showPlayer,
                        enter = fadeIn(tween(durationMillis = 180, delayMillis = 40)),
                        exit = fadeOut(tween(durationMillis = 90)),
                    ) {
                        PillPlayer(onOpenPoem, playShared(this))
                    }
                    AnimatedVisibility(
                        visible = showPoet,
                        enter = fadeIn(tween(durationMillis = 180, delayMillis = 40)),
                        exit = fadeOut(tween(durationMillis = 90)),
                    ) {
                        poemOnScreen?.let { c ->
                            PoetPillPanel(c.poem, c.onOpenPoet, c.onOpenCategory) { listHost.poetOpen = false }
                        }
                    }
                    AnimatedContent(
                        targetState = selection != null,
                        contentAlignment = Alignment.BottomCenter,
                        transitionSpec = {
                            (fadeIn(tween(180, delayMillis = 60)) togetherWith fadeOut(tween(100)))
                                .using(SizeTransform(clip = false) { _, _ -> snap() })
                        },
                        label = "pillMode",
                    ) { selecting ->
                        val picking = lastSelection
                        if (selecting && picking != null) {
                            PoemSelectionRow(picking)
                        } else {
                            PillActions(
                                showStrip = showStrip,
                                showPlayer = showPlayer,
                                expandedWidth = showPlayer || showPoet,
                                label = authorLabel(state.isActive, state.recitation?.artist, state.poemTitle, chrome),
                                isPlaying = state.isPlaying,
                                progress = if (state.isActive && state.durationMs > 0) {
                                    state.positionMs.toFloat() / state.durationMs
                                } else {
                                    null
                                },
                                onAuthorClick = ::onAuthorClick,
                                showPlay = showPlay,
                                playing = state.isPlaying,
                                buffering = state.isActive && state.isBuffering,
                                onPlayClick = ::onPlayClick,
                                onPlayLongClick = ::onPlayLongClick,
                                onOpenMenu = onOpenMenu,
                                published = published,
                                chrome = chrome,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedTransitionScope.PillPlayer(
    onOpenPoem: (PoemRef) -> Unit,
    playButtonModifier: Modifier,
) {
    val player = AppGraph.instance.player
    val state by player.state.collectAsState()
    val listHost = LocalRecitationListHost.current
    // Queue first, transport last: the panel is bottom-anchored, so the
    // controls are what emerge directly above the author strip.
    Column(Modifier.fillMaxWidth()) {
        if (state.recitations.isNotEmpty()) {
            RecitationQueue(
                recitations = state.recitations,
                currentId = state.recitation?.id,
                isPlaying = state.isPlaying,
                onDarkPill = true,
                onSelect = { player.playRecitation(it) },
            )
        }
        ExpandedPlayer(
            player = player,
            state = state,
            onOpenPoem = {
                listHost.open = false
                onOpenPoem(it)
            },
            playButtonModifier = playButtonModifier,
        )
    }
}

@Composable
private fun SharedTransitionScope.PillActions(
    showStrip: Boolean,
    showPlayer: Boolean,
    expandedWidth: Boolean,
    label: String,
    isPlaying: Boolean,
    progress: Float?,
    onAuthorClick: () -> Unit,
    showPlay: Boolean,
    playing: Boolean,
    buffering: Boolean,
    onPlayClick: () -> Unit,
    onPlayLongClick: () -> Unit,
    onOpenMenu: () -> Unit,
    published: PoemChrome?,
    chrome: PoemChrome?,
) {
    val listHost = LocalRecitationListHost.current
    val pill = LocalPillColors.current
    val strip: @Composable () -> Unit = {
        Box {
            AnimatedVisibility(visible = showStrip, enter = StripEnter, exit = StripExit) {
                NowPlayingStrip(
                    label = label,
                    isPlaying = isPlaying,
                    progress = progress,
                    expanded = showPlayer,
                    onClick = onAuthorClick,
                )
            }
        }
    }
    val row: @Composable () -> Unit = {
        Row(
            Modifier
                .height(PillBarHeight)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillIconButton("منو", Icons.Filled.Menu, onOpenMenu, minWidth = PillBarSlotWidth)
            // Hidden while the player is open: its big button is this one, moved up.
            AnimatedVisibility(visible = showPlay && !showPlayer, enter = ItemEnter, exit = ItemExit) {
                PillPlayButton(playing, buffering, onPlayClick, onPlayLongClick, playShared(this))
            }
            AnimatedVisibility(visible = published != null, enter = ItemEnter, exit = ItemExit) {
                if (chrome != null) {
                    Row(
                        Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillIconButton(
                            if (chrome.isSaved) "حذف از پسندیده‌ها" else "پسندیدن",
                            if (chrome.isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            chrome.onToggleSave,
                            tint = if (chrome.isSaved) pill.error else null,
                            minWidth = PillBarSlotWidth,
                        )
                        PillIconButton(
                            "هم‌رسانی",
                            Icons.Filled.Share,
                            chrome.onShare,
                            minWidth = PillBarSlotWidth,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                        val key = chrome.poem.poetKey
                        val openPoet = chrome.onOpenPoet
                        if (key != null) {
                            PillItemButton(
                                onClick = {
                                    if (showPlayer) listHost.open = false
                                    listHost.poetOpen = !listHost.poetOpen
                                },
                                description = chrome.poem.poetName,
                                minWidth = PillBarSlotWidth,
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                PoetAvatar(
                                    chrome.poem.poetName,
                                    chrome.poem.poetImageUrl,
                                    32.dp,
                                    container = pill.innerInactive,
                                    content = pill.content,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    Layout(content = {
        strip()
        row()
    }) { measurables, constraints ->
        val rowPlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
        val stripWidth = if (expandedWidth) {
            constraints.maxWidth
        } else {
            maxOf(rowPlaceable.width, StripMinWidth.roundToPx()).coerceAtMost(constraints.maxWidth)
        }
        val stripPlaceable = measurables[0].measure(
            constraints.copy(minWidth = stripWidth, maxWidth = stripWidth, minHeight = 0),
        )
        val width = if (expandedWidth) {
            constraints.maxWidth
        } else if (stripPlaceable.height > 0) {
            maxOf(stripWidth, rowPlaceable.width)
        } else {
            rowPlaceable.width
        }
        // A narrow phone can be tighter than the action row. Stay inside the
        // incoming constraints; the row scrolls instead of failing measurement.
        val layoutWidth = width.coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = (stripPlaceable.height + rowPlaceable.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {
            val rowX = ((layoutWidth - rowPlaceable.width) / 2).coerceAtLeast(0)
            stripPlaceable.placeRelative(0, 0)
            rowPlaceable.placeRelative(rowX, stripPlaceable.height)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillPlayButton(
    playing: Boolean,
    buffering: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    sharedModifier: Modifier,
) {
    val pill = LocalPillColors.current
    val interaction = remember { MutableInteractionSource() }
    val emphasized = playing || buffering
    Box(
        Modifier
            .padding(start = 8.dp)
            .then(sharedModifier)
            .size(PillButtonSize)
            .playButtonBackground(emphasized, if (emphasized) pill.accent else pill.innerInactive)
            .clip(CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = if (playing) "توقف خوانش" else "پخش خوانش"
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = if (emphasized) pill.onAccent else pill.content),
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (buffering) {
            CircularProgressIndicator(
                Modifier.size(18.dp),
                color = pill.onAccent,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = if (emphasized) pill.onAccent else pill.content,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private fun authorLabel(active: Boolean, artist: String?, poemTitle: String, chrome: PoemChrome?): String {
    if (active) {
        return artist?.takeIf { it.isNotBlank() } ?: poemTitle.ifBlank { "در حال پخش" }
    }
    return chrome?.poem?.recitations?.firstOrNull()?.artist?.takeIf { it.isNotBlank() } ?: "پخش خوانش"
}

/** The strip's narrowest width, for when the action row is just the menu: room for the name. */
private val StripMinWidth = 200.dp
