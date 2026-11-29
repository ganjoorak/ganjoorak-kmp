/*
 * Copyright 2026 Sasikanth Miriyampalli
 *
 * Licensed under the GPL, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.gnu.org/licenses/gpl-3.0.en.html
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

// Adapted from Twine's NowPlayingChip
// (media/ui/NowPlayingChip.kt, github.com/msasikanth/twine, GPL-3.0),
// kept verbatim in structure and behaviour: the artwork with its circular
// progress ring, the container colour animating with the playing state, the
// tap-to-open / long-press-to-stop artwork, the compact and expanded rows,
// the haptics. What changed is only the data and the look: the artwork is
// our poet portrait ([PoetAvatar]) instead of a podcast cover, the title is
// the poem and the artist the poet, and the colours are our dark pill
// colours ([LocalPillColors]) instead of Twine's scheme — playing animates
// to the active inner pill, paused to the inactive one. The chip is the
// mini player: it appears only while a recitation is loaded, in the unified
// poem bar and in the shell mini-player alike.

package net.ganjoorak.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.ui.theme.LocalPillColors
import net.ganjoorak.app.ui.components.PoetAvatar

/**
 * Twine's now-playing chip for our recitations. Visible only while a
 * recitation is loaded ([AnimatedVisibility] on `hasTrack`, fade +
 * horizontal expand). Tap opens the full player (the caller toggles the
 * expanded panel); long-press on the portrait stops playback. The container
 * colour animates with the playing state; the portrait carries Twine's
 * circular progress ring.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingChip(
    player: PlayerController,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by player.state.collectAsState()
    val hasTrack = state.isActive
    val isPlaying = state.isPlaying
    val progress =
        if (state.durationMs > 0) {
            (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }

    AnimatedVisibility(
        visible = hasTrack,
        enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
        exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
        modifier = modifier,
    ) {
        val pill = LocalPillColors.current
        val haptic = LocalHapticFeedback.current
        val controlLabel = if (isPlaying) "توقف" else "پخش"
        val openLabel = "باز کردن پخش‌کننده"
        val stopLabel = "توقف خوانش"

        val transition = updateTransition(isPlaying, label = "nowPlaying")
        val containerColor by
            transition.animateColor(label = "chipContainer") {
                if (it) pill.innerActive else pill.innerInactive
            }
        val contentColor by
            transition.animateColor(label = "chipContent") {
                if (it) pill.innerActiveContent else pill.content
            }

        val artwork =
            @Composable {
                Artwork(
                    poetName = state.poetName,
                    poetImageUrl = state.poetImageUrl,
                    isBuffering = state.isBuffering,
                    progress = progress,
                    interactive = !expanded,
                    ringColor = if (expanded) containerColor else contentColor,
                    trackColor =
                        if (expanded) {
                            pill.contentVariant.copy(alpha = RING_TRACK_ALPHA)
                        } else {
                            contentColor.copy(alpha = RING_TRACK_ALPHA)
                        },
                    openLabel = openLabel,
                    stopLabel = stopLabel,
                    onOpenClick = onToggleExpanded,
                    onStopClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStop()
                    },
                )
            }

        if (expanded) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .combinedClickable(
                            onClick = onToggleExpanded,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStop()
                            },
                            onLongClickLabel = stopLabel,
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = openLabel
                        }
                        .padding(horizontal = 8.dp, vertical = CONTAINER_PADDING),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                artwork()

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.poemTitle.isNotBlank()) {
                        Text(
                            modifier =
                                if (isPlaying) {
                                    Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                } else {
                                    Modifier
                                },
                            text = state.poemTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = pill.content,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (state.poetName.isNotBlank()) {
                        Text(
                            text = state.poetName,
                            style = MaterialTheme.typography.labelSmall,
                            color = pill.contentVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(modifier = Modifier.size(ARTWORK_SLOT_SIZE), contentAlignment = Alignment.Center) {
                    PlayPauseButton(
                        isPlaying = isPlaying,
                        contentColor = contentColor,
                        backgroundColor = containerColor,
                        label = controlLabel,
                        onClick = player::toggle,
                    )
                }
            }
        } else {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(CircleShape)
                        .background(containerColor)
                        .padding(CONTAINER_PADDING),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                artwork()

                PlayPauseButton(
                    isPlaying = isPlaying,
                    contentColor = contentColor,
                    backgroundColor = null,
                    label = controlLabel,
                    onClick = player::toggle,
                )
            }
        }
    }
}

@Composable
private fun Artwork(
    poetName: String,
    poetImageUrl: String?,
    isBuffering: Boolean,
    progress: Float,
    interactive: Boolean,
    ringColor: Color,
    trackColor: Color,
    openLabel: String,
    stopLabel: String,
    onOpenClick: () -> Unit,
    onStopClick: () -> Unit,
) {
    Box(
        modifier =
            // Our Compose version has no keyed drawWithCache overload (Twine
            // passes `progress` as a cache key); the progress read inside
            // onDrawBehind still invalidates the draw when it changes.
            Modifier.size(ARTWORK_SLOT_SIZE).drawWithCache {
                val strokeWidth = RING_STROKE_WIDTH.toPx()
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)

                onDrawBehind {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke,
                    )

                    val sweep = progress * 360f
                    if (sweep > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.requiredSize(ARTWORK_SIZE)
                    .clip(CircleShape)
                    .then(
                        if (interactive) {
                            Modifier.combinedClickable(
                                onClick = onOpenClick,
                                onLongClick = onStopClick,
                                onLongClickLabel = stopLabel,
                            )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = openLabel
                                }
                        } else {
                            Modifier
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            PoetAvatar(poetName, poetImageUrl, ARTWORK_SIZE)

            if (isBuffering) {
                Box(modifier = Modifier.requiredSize(ARTWORK_SIZE).background(SCRIM))
                CircularProgressIndicator(
                    modifier = Modifier.requiredSize(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    contentColor: Color,
    backgroundColor: Color?,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.requiredSize(44.dp)
                .clip(CircleShape)
                .then(if (backgroundColor != null) Modifier.background(backgroundColor) else Modifier)
                .clickable(onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.requiredSize(if (isPlaying) 22.dp else 26.dp),
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = contentColor,
        )
    }
}

private val SCRIM = Color.Black.copy(alpha = 0.45f)
private val CONTAINER_PADDING = 4.dp
private val ARTWORK_SIZE = 48.dp
private val ARTWORK_SLOT_SIZE = 54.dp
private val RING_STROKE_WIDTH = 2.dp
private const val RING_TRACK_ALPHA = 0.3f
