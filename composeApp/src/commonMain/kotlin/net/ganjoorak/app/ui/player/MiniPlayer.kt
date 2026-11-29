package net.ganjoorak.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.unit.sp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.Recitation
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.player.PlayerState
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.ui.components.LocalPillColors
import net.ganjoorak.app.ui.components.ToggleColorSpringSpec
import net.ganjoorak.app.util.toPersianDigits

/** Whether the mini-player's recitation list is open. Hoisted so the poem play button can open it on long-press. */
class RecitationListHost {
    var open by mutableStateOf(false)
}

val LocalRecitationListHost = staticCompositionLocalOf { RecitationListHost() }

/** Compact now-playing pill, matching the website reading bar. Media controls stay LTR.
 *
 * On phone this renders only off the poem screens: on the Feed / Poem
 * routes the unified floating bar in [net.ganjoorak.app.ui.poem.PoemFloatingControls]
 * owns the player (stuck to the poem controls in one container), so the
 * shell passes an empty [miniPlayer] there and this pill never duplicates
 * the play controls. [PlayerBar] is shared with that bar. The pill itself
 * is Twine's dark pill (see [LocalPillColors]), like the nav pill and the
 * unified bar — one pill language across the app. */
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
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        PlayerBar(
                            player = player,
                            state = state,
                            listOpen = listHost.open,
                            onToggleList = { listHost.open = !listHost.open },
                            onOpenPoem = onOpenPoem,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerBar(
    player: PlayerController,
    state: PlayerState,
    listOpen: Boolean,
    onToggleList: () -> Unit,
    onOpenPoem: (PoemRef) -> Unit,
) {
    // Both hosts are dark pills (the unified poem bar and the mini-player),
    // so every colour here is a pill colour, not the scheme's: the scheme's
    // primary/onSurfaceVariant would vanish on the dark container. The
    // desktop wide bar does not use this composable (it has its own row).
    val pill = LocalPillColors.current
    val settingsStore = AppGraph.instance.settings
    val settings by settingsStore.settings.collectAsState()
    val followVerses = settings.autoScrollWithAudio
    val compact = !usesSideNavigation
    val iconSize = if (compact) 36.dp else 40.dp
    val playSize = if (compact) 40.dp else 44.dp

    // Twine's toggle: the play button's background lerps between the
    // inactive and active inner pills with the playing state.
    val playTransition = updateTransition(state.isPlaying, label = "play")
    val playBackground by playTransition.animateColor(transitionSpec = { ToggleColorSpringSpec }) {
        if (it) pill.innerActive else pill.innerInactive
    }
    val playContent by playTransition.animateColor(transitionSpec = { ToggleColorSpringSpec }) {
        if (it) pill.innerActiveContent else pill.content
    }

    Row(
        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = player::playPrevious,
            enabled = state.hasPreviousRecitation,
            modifier = Modifier.size(iconSize),
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = pill.contentVariant,
                disabledContentColor = pill.contentVariant.copy(alpha = 0.38f),
            ),
        ) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "خوانش قبلی")
        }
        FilledIconButton(
            onClick = player::toggle,
            modifier = Modifier.size(playSize),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = playBackground,
                contentColor = playContent,
            ),
        ) {
            if (state.isBuffering && state.isPlaying) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = playContent,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "توقف" else "پخش",
                )
            }
        }
        IconButton(
            onClick = player::playNext,
            enabled = state.hasNextRecitation,
            modifier = Modifier.size(iconSize),
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = pill.contentVariant,
                disabledContentColor = pill.contentVariant.copy(alpha = 0.38f),
            ),
        ) {
            Icon(Icons.Filled.SkipNext, contentDescription = "خوانش بعدی")
        }
        val eye = @Composable {
            Icon(
                if (followVerses) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (followVerses) "خاموش کردن دنبال کردن بیت‌ها" else "دنبال کردن بیت‌ها هنگام خوانش",
            )
        }
        if (followVerses) {
            FilledTonalIconButton(
                onClick = { settingsStore.update { it.copy(autoScrollWithAudio = false) } },
                modifier = Modifier.size(iconSize),
                shape = MaterialTheme.shapes.medium,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = pill.innerInactive,
                    contentColor = pill.content,
                ),
            ) { eye() }
        } else {
            IconButton(
                onClick = { settingsStore.update { it.copy(autoScrollWithAudio = true) } },
                modifier = Modifier.size(iconSize),
                colors = IconButtonDefaults.iconButtonColors(contentColor = pill.contentVariant),
            ) { eye() }
        }
        SeekSlider(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            onSeek = player::seekTo,
            onDarkPill = true,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Text(
            "${formatClock(state.positionMs)} / ${formatClock(state.durationMs)}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 11.sp else 12.sp, letterSpacing = 0.01.sp),
            color = pill.contentVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clickable(enabled = state.poemRef != null) { state.poemRef?.let(onOpenPoem) }
                .padding(horizontal = 4.dp),
        )
        val listButton = @Composable {
            Icon(Icons.Filled.FormatListBulleted, contentDescription = if (listOpen) "بستن فهرست خوانش‌ها" else "خوانش‌ها")
        }
        if (listOpen) {
            FilledTonalIconButton(
                onClick = onToggleList,
                modifier = Modifier.size(iconSize),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = pill.innerInactive,
                    contentColor = pill.content,
                ),
            ) { listButton() }
        } else {
            IconButton(
                onClick = onToggleList,
                modifier = Modifier.size(iconSize),
                colors = IconButtonDefaults.iconButtonColors(contentColor = pill.contentVariant),
            ) { listButton() }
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
