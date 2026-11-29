package net.ganjoorak.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.Recitation
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.player.PlayerState
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.ui.components.LocalPillColors
import net.ganjoorak.app.util.toPersianDigits

/** Whether the expanded player (transport + recitation list) is open. Hoisted so the poem play button can open it on long-press, and the chip can open it on tap. */
class RecitationListHost {
    var open by mutableStateOf(false)
}

val LocalRecitationListHost = staticCompositionLocalOf { RecitationListHost() }

/** Compact now-playing pill, matching the website reading bar.
 *
 * On phone this renders only off the poem screens: on the Feed / Poem
 * routes the unified floating bar in [net.ganjoorak.app.ui.poem.PoemFloatingControls]
 * owns the player (stuck to the poem controls in one container), so the
 * shell passes an empty [miniPlayer] there and this pill never duplicates
 * the play controls. The player itself is Twine's: the [NowPlayingChip]
 * (portrait ring + play/pause, tap to expand) on the bottom, the full
 * [ExpandedPlayer] (scrubber, speed, ±30s, sleep timer) plus the
 * recitation queue above it when expanded. The pill itself is Twine's
 * dark pill (see [LocalPillColors]), like the nav pill and the unified
 * bar — one pill language across the app. */
@Composable
fun MiniPlayer(player: PlayerController, onOpenPoem: (PoemRef) -> Unit, modifier: Modifier = Modifier) {
    val state by player.state.collectAsState()
    val listHost = LocalRecitationListHost.current
    if (!state.isActive) listHost.open = false

    AnimatedVisibility(
        visible = state.isActive,
        modifier = modifier.fillMaxWidth(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        // The floating pill row below consumes the system-bars inset, so
        // the player only needs its own 8dp gap above the pill.
        Box(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = if (usesSideNavigation) 16.dp else 8.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val expanded = listHost.open && state.recitations.isNotEmpty()
            val pill = LocalPillColors.current
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = if (expanded) MaterialTheme.shapes.extraLarge else RoundedCornerShape(percent = 50),
                color = pill.container,
                contentColor = pill.content,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, pill.border),
            ) {
                Column {
                    AnimatedVisibility(visible = expanded) {
                        Column {
                            ExpandedPlayer(
                                player = player,
                                state = state,
                                onOpenPoem = onOpenPoem,
                            )
                            RecitationQueue(
                                recitations = state.recitations,
                                currentId = state.recitation?.id,
                                isPlaying = state.isPlaying,
                                onDarkPill = true,
                                onSelect = {
                                    player.playRecitation(it)
                                    listHost.open = false
                                },
                            )
                        }
                    }
                    NowPlayingChip(
                        player = player,
                        expanded = expanded,
                        onToggleExpanded = { listHost.open = !listHost.open },
                        onStop = player::stop,
                    )
                }
            }
        }
    }
}

/** Native Material 3 Slider. Lives in the LTR media-controls row, so it stays LTR in RTL chrome. Internal: reused by the desktop wide bar. */
@Composable
internal fun SeekSlider(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    /** True in the dark pills (unified bar, mini-player): the thumb and the played track go light, or the scheme's dark primary would vanish on the dark container. Desktop passes false and keeps the scheme defaults. */
    onDarkPill: Boolean = false,
) {
    val pill = LocalPillColors.current
    var dragging by remember { mutableStateOf<Float?>(null) }
    val fraction = dragging
        ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Slider(
        value = fraction,
        onValueChange = { value ->
            if (durationMs <= 0) return@Slider
            dragging = value
            onSeek((value * durationMs).toLong())
        },
        onValueChangeFinished = { dragging = null },
        enabled = durationMs > 0,
        colors = if (onDarkPill) {
            SliderDefaults.colors(
                thumbColor = pill.content,
                activeTrackColor = pill.content,
                inactiveTrackColor = pill.contentVariant.copy(alpha = 0.35f),
            )
        } else {
            SliderDefaults.colors()
        },
        modifier = modifier,
    )
}

// Internal: reused by the desktop wide bar.
@Composable
internal fun RecitationQueue(
    recitations: List<Recitation>,
    currentId: Int?,
    isPlaying: Boolean,
    onSelect: (Recitation) -> Unit,
    /** True in the dark pills (unified bar, mini-player): rows go transparent / inner-active instead of the scheme's light surface / secondaryContainer, which would read as white slabs on the dark container. Desktop passes false and keeps the scheme defaults. */
    onDarkPill: Boolean = false,
) {
    val pill = LocalPillColors.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("خوانش‌ها", style = MaterialTheme.typography.titleSmall)
                Text(
                    recitations.size.toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onDarkPill) pill.contentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            recitations.forEach { recitation ->
                val selected = recitation.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelect(recitation) }
                        .background(
                            if (onDarkPill) {
                                if (selected) pill.innerActive else Color.Transparent
                            } else {
                                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            recitation.artist.ifBlank { recitation.title },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (recitation.title.isNotBlank() && recitation.title != recitation.artist) {
                            Text(
                                recitation.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (onDarkPill) pill.contentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (selected && isPlaying) {
                        Icon(
                            Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (onDarkPill) pill.innerActiveContent else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        HorizontalDivider()
    }
}

/** Website-style `m:ss`, Western digits, LTR media clocks. Internal: reused by the desktop wide bar. */
internal fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
