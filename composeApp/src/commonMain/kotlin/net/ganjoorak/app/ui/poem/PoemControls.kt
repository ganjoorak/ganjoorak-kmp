package net.ganjoorak.app.ui.poem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.ui.components.LocalAppActions
import net.ganjoorak.app.ui.theme.LocalPillColors
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillPanelShape
import net.ganjoorak.app.ui.components.PillToggleButton
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.menu.LocalBottomBarHideState
import net.ganjoorak.app.ui.menu.LocalPersistentNavPadding
import net.ganjoorak.app.ui.player.ExpandedPlayer
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.player.NowPlayingChip
import net.ganjoorak.app.ui.player.RecitationQueue

/** Height the floating bar takes at the bottom when nothing is playing (controls row only); poem lists pad their end by this much. Twine's pill row is 64dp + the 10dp top/bottom margins. */
val PoemControlsHeight = 84.dp

/**
 * Height the floating bar takes while a recitation is playing: the chip
 * row (62dp) + divider + controls row (64dp) + the 10dp margins.
 * [poemChromeBottomSpace] switches to this so verses are never hidden
 * under the attached player.
 */
val PoemControlsHeightPlaying = 147.dp

/** Actions for the poem currently on screen, published so the desktop side nav can host them. */

data class PoemChrome(
    val poem: Poem,
    val isSaved: Boolean,
    val isPlaying: Boolean,
    val onToggleSave: () -> Unit,
    val onShare: () -> Unit,
    val onPlay: () -> Unit,
    val onOpenPoet: ((String) -> Unit)?,
)

class PoemChromeHost {
    var current by mutableStateOf<PoemChrome?>(null)
}

val LocalPoemChromeHost = staticCompositionLocalOf { PoemChromeHost() }

/**
 * Space reserved under a poem so verses are not hidden by the floating bar.
 * Desktop has no bottom chrome (actions sit in the rail column), so it only needs
 * the persistent nav padding. On phone the reserve follows the player: the
 * bar grows by one row when a recitation is playing, so the reserve grows
 * with it (84dp idle, 147dp playing); the recitation queue expanding is a
 * transient overlay on top and is not reserved.
 */
@Composable
fun poemChromeBottomSpace(): Dp {
    val persistent = LocalPersistentNavPadding.current.calculateBottomPadding()
    if (usesSideNavigation) return persistent
    val playerState by AppGraph.instance.player.state.collectAsState()
    val bar = if (playerState.isActive) PoemControlsHeightPlaying else PoemControlsHeight
    return bar + persistent
}

/**
 * Dispatches to the phone unified bar (menu / play / share-like-poet, with
 * the player stuck on top of it in the same container while playing) or
 * publishes the desktop poem actions for the side rail column (play /
 * share-like-poet; destinations stay in the rail).
 */
@Composable
fun BoxScope.PoemFloatingControls(
    poem: Poem?,
    isSaved: Boolean,
    isPlaying: Boolean,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onPlay: () -> Unit,
    onOpenPoet: ((String) -> Unit)?,
    onPlayLongPress: () -> Unit = {},
    extra: (@Composable RowScope.() -> Unit)? = null,
    /** Opens the playing poem when the player clock is tapped. */
    onOpenPoem: ((PoemRef) -> Unit)? = null,
) {
    if (usesSideNavigation) {
        DesktopPoemFloatingControls(poem, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet, onPlayLongPress, extra)
    } else {
        PhonePoemFloatingControls(poem, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet, onPlayLongPress, extra, onOpenPoem)
    }
}

/**
 * Phone controls: ONE unified floating bar (Hadi 2026-11-28 — the player is
 * stuck to the controls, in the spirit of the reference screenshot): a
 * single dark pill container holding, top to bottom, the expanded player
 * (Twine's MediaControls: scrubber, speed, ±30s, sleep timer) plus the
 * recitation queue when the chip is tapped open, Twine's [NowPlayingChip]
 * (portrait ring + play/pause) while a recitation is playing, and the
 * controls row — menu / play / share-like-poet, right to left, exactly as
 * before round 3. When nothing is playing the bar is just the controls
 * row; the chip attaches on top the moment playback starts, so the play
 * controls are never duplicated. The bottom destination pill
 * (PhoneAppChrome) sits below this bar, in flow.
 *
 * The play capsule in the controls row is the way to start THIS poem's
 * recitation: it shows whenever this poem is not the one playing (idle, or
 * another poem is playing). When this poem is playing, the player row's
 * play/pause is the only play control. Long-press on play opens the
 * recitation list, as before. The menu chip stays visible even when there
 * is no poem (empty or «دنبال‌شده‌ها» feed) — it is the only entry to the
 * menu sheet.
 *
 * Width (Hadi 2026-11-29 — the fa7749c build's full-width bar was a wide
 * empty capsule with a pill inside it, covering verses): like Twine's
 * ReaderActionPill the bar hugs its contents. Idle it is just the controls
 * row, so it wraps to the row's width and sits centered; while a recitation
 * plays the chip / expanded player / queue need the width, so the bar goes
 * full-width. The size change animates instead of jumping. The controls
 * are never nested inside a second pill — menu, play, share, heart and the
 * poet portrait sit directly on the one panel.
 */
@Composable
private fun BoxScope.PhonePoemFloatingControls(
    poem: Poem?,
    isSaved: Boolean,
    isPlaying: Boolean,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onPlay: () -> Unit,
    onOpenPoet: ((String) -> Unit)?,
    onPlayLongPress: () -> Unit = {},
    extra: (@Composable RowScope.() -> Unit)?,
    onOpenPoem: ((PoemRef) -> Unit)? = null,
) {
    val app = LocalAppActions.current
    val colors = MaterialTheme.colorScheme
    val player = AppGraph.instance.player
    val playerState by player.state.collectAsState()
    val listHost = LocalRecitationListHost.current
    if (!playerState.isActive) listHost.open = false
    val playingThisPoem = playerState.isActive && poem != null && playerState.poemRef == poem.ref
    val showPlayCapsule = poem != null && poem.recitations.isNotEmpty() && !playingThisPoem
    val queueExpanded = listHost.open && playerState.recitations.isNotEmpty()

    // Hide-on-scroll (Twine's bottom bar): the bar slides down with the
    // destination pill as one stack, following the scroll offset, and reports
    // its measured height so the hide limit covers the whole stack. When the
    // bar leaves the composition (leaving Feed/Poem) its height resets so the
    // pill alone still hides fully.
    val hideState = LocalBottomBarHideState.current
    val hideBehavior = hideState.behavior
    DisposableEffect(hideState) {
        onDispose { hideState.setBarHeightPx(0f) }
    }

    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .graphicsLayer { translationY = -hideBehavior.state.heightOffset }
            .onSizeChanged { hideState.setBarHeightPx(it.height.toFloat()) }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Twine's ReaderActionPill is wrap-content: the pill hugs its items.
        // Idle the bar is just the controls row, so it wraps to the row's
        // width and sits centered instead of stretching into a wide empty
        // capsule (the fa7749c screenshot defect); while a recitation plays
        // the chip / expanded player / queue need the width, so the bar goes
        // full-width. The size change animates instead of jumping.
        val barWidth = if (playerState.isActive) Modifier.fillMaxWidth() else Modifier.wrapContentWidth()
        val pill = LocalPillColors.current
        Surface(
            modifier = barWidth.animateContentSize(),
            shape = PillPanelShape,
            color = pill.container,
            contentColor = pill.content,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, pill.border),
        ) {
            Column(barWidth, horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedVisibility(visible = queueExpanded) {
                    Column {
                        ExpandedPlayer(
                            player = player,
                            state = playerState,
                            onOpenPoem = onOpenPoem,
                        )
                        RecitationQueue(
                            recitations = playerState.recitations,
                            currentId = playerState.recitation?.id,
                            isPlaying = playerState.isPlaying,
                            onDarkPill = true,
                            onSelect = {
                                player.playRecitation(it)
                                listHost.open = false
                            },
                        )
                    }
                }
                if (playerState.isActive) {
                    NowPlayingChip(
                        player = player,
                        expanded = queueExpanded,
                        onToggleExpanded = { listHost.open = !listHost.open },
                        onStop = player::stop,
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                }
                // Twine's pill row, flat: no sub-group pills anymore — the menu,
                // the play toggle, share, heart and the poet portrait sit
                // directly on the panel, 8dp apart, 12dp from the edges. The
                // row wraps its contents, so this is also the pill's width:
                // five items on a 360dp phone are 4×48dp slots + the 72dp play
                // toggle + 4×8dp gaps + 24dp padding = 320dp; fewer items (no
                // recitation, no poet) make a narrower pill.
                Row(
                    Modifier
                        .wrapContentWidth()
                        .height(PillBarHeight)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    extra?.invoke(this)
                    PillIconButton("منو", Icons.Filled.Menu, app.openMenu, minWidth = PillBarSlotWidth)
                    if (poem != null) {
                        if (showPlayCapsule) {
                            PillToggleButton(
                                label = if (isPlaying) "توقف خوانش" else "پخش خوانش",
                                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                onClick = onPlay,
                                // Fixed-active, like Twine's watch button in the
                                // video pill: the primary action always reads
                                // as the lighter inner pill. 72dp, not 88dp,
                                // so the five items still fit a 360dp phone.
                                active = true,
                                onLongClick = onPlayLongPress,
                                activeWidth = 72.dp,
                                inactiveWidth = 72.dp,
                            )
                        }
                        PillIconButton("هم‌رسانی", Icons.Filled.Share, onShare, minWidth = PillBarSlotWidth)
                        PillIconButton(
                            if (isSaved) "حذف از پسندیده‌ها" else "پسندیدن",
                            if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            onToggleSave,
                            tint = if (isSaved) pill.error else null,
                            minWidth = PillBarSlotWidth,
                        )
                        val key = poem.poetKey
                        if (key != null && onOpenPoet != null) {
                            PillItemButton(onClick = { onOpenPoet(key) }, description = poem.poetName, minWidth = PillBarSlotWidth) {
                                PoetAvatar(poem.poetName, poem.poetImageUrl, 28.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Desktop: publish the current poem's actions so the floating side nav can draw
 * them as a compact vertical group in the rail column. No bottom pill here; that
 * belongs only to the phone chip bar.
 */
@Composable
private fun BoxScope.DesktopPoemFloatingControls(
    poem: Poem?,
    isSaved: Boolean,
    isPlaying: Boolean,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onPlay: () -> Unit,
    onOpenPoet: ((String) -> Unit)?,
    @Suppress("UNUSED_PARAMETER") onPlayLongPress: () -> Unit = {},
    extra: (@Composable RowScope.() -> Unit)?,
) {
    // [extra] is phone-only (the v0.1.2 chip); desktop does not render it here.
    // Long-press on play is phone-only too: the desktop rail has no recitation list.
    PublishPoemChrome(poem, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet)
}

@Composable
private fun PublishPoemChrome(
    poem: Poem?,
    isSaved: Boolean,
    isPlaying: Boolean,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onPlay: () -> Unit,
    onOpenPoet: ((String) -> Unit)?,
) {
    val host = LocalPoemChromeHost.current
    DisposableEffect(poem, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet) {
        host.current = poem?.let {
            PoemChrome(it, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet)
        }
        onDispose { host.current = null }
    }
}
