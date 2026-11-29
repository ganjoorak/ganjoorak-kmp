// The phone's one bottom pill, after Twine's reader actions panel
// (ReaderActionPill + DockedNowPlayingStrip in ReaderViewBottomBar.kt,
// github.com/msasikanth/twine, GPL-3.0).
//
// Idle: a wrap-content bar — menu, and when a poem is on screen the play
// toggle (if it has a recitation), like, share and the poet.
// While a recitation is loaded the same container grows upward into Twine's
// docked strip: portrait ring, title, play/pause and close, with the action
// row staying underneath. The actions are not replaced by a mini-player.

package net.ganjoorak.app.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillItemButton
import net.ganjoorak.app.ui.components.PillSizeSpringSpec
import net.ganjoorak.app.ui.components.PillToggleButton
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.player.NowPlayingRing
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.ui.poem.PoemChrome
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Twine's docked strip: 12 top + 34 artwork + 10 bottom + 1 divider. */
val DockedNowPlayingHeight = 57.dp

private val PanelShape = RoundedCornerShape(36.dp)

private val ItemEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandHorizontally(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Start)

private val ItemExit = fadeOut(tween(durationMillis = 100)) +
    shrinkHorizontally(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Start)

private val StripEnter = fadeIn(tween(durationMillis = 180, delayMillis = 60)) +
    expandVertically(animationSpec = PillSizeSpringSpec, expandFrom = Alignment.Bottom)

private val StripExit = fadeOut(tween(durationMillis = 100)) +
    shrinkVertically(animationSpec = PillSizeSpringSpec, shrinkTowards = Alignment.Bottom)

@Composable
fun AppPill(
    onOpenMenu: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = AppGraph.instance.player
    val playerState by player.state.collectAsState()
    val isActive = playerState.isActive
    val isPlaying = playerState.isPlaying

    val published = LocalPoemChromeHost.current.current
    var lastChrome by remember { mutableStateOf<PoemChrome?>(null) }
    if (published != null) lastChrome = published
    val chrome = published ?: lastChrome

    val hasPoem = published != null
    val canPlayPoem = published != null && published.poem.recitations.isNotEmpty()
    val showToggle = isActive || canPlayPoem
    val pill = LocalPillColors.current

    Surface(
        modifier = modifier,
        shape = PanelShape,
        color = pill.container,
        contentColor = pill.content,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, pill.border),
    ) {
        Column(
            modifier = if (isActive) {
                Modifier.widthIn(min = 280.dp, max = 400.dp).fillMaxWidth()
            } else {
                Modifier
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(visible = isActive, enter = StripEnter, exit = StripExit) {
                DockedNowPlaying(
                    title = listOf(playerState.poemTitle, playerState.poetName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                        .ifBlank { "در حال پخش" },
                    isPlaying = isPlaying,
                    onOpen = onOpenPlayer,
                    onToggle = player::toggle,
                    onStop = player::stop,
                )
            }
            Row(
                Modifier.height(PillBarHeight).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillIconButton("منو", Icons.Filled.Menu, onOpenMenu, minWidth = PillBarSlotWidth)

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
                                active = true,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = hasPoem, enter = ItemEnter, exit = ItemExit) {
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
                                PillItemButton(
                                    onClick = { openPoet(key) },
                                    description = chrome.poem.poetName,
                                    minWidth = PillBarSlotWidth,
                                ) {
                                    PoetAvatar(chrome.poem.poetName, chrome.poem.poetImageUrl, 28.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockedNowPlaying(
    title: String,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onStop: () -> Unit,
) {
    val pill = LocalPillColors.current
    val player = AppGraph.instance.player
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .semantics {
                    role = Role.Button
                    contentDescription = "باز کردن پخش‌کننده"
                }
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NowPlayingRing(
                player = player,
                onOpen = onOpen,
                artworkSize = 28.dp,
                slotSize = 34.dp,
                interactive = false,
                ringColor = MaterialTheme.colorScheme.primary,
            )
            Text(
                title,
                modifier = Modifier.weight(1f).then(
                    if (isPlaying) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = pill.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StripIconButton(
                label = if (isPlaying) "توقف" else "پخش",
                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                tint = pill.content,
                onClick = onToggle,
            )
            StripIconButton(
                label = "بستن",
                icon = Icons.Filled.Close,
                tint = pill.contentVariant,
                onClick = onStop,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(1.dp)
                .background(pill.border),
        )
    }
}

@Composable
private fun StripIconButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
