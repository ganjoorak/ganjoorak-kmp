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

// Twine's DockedNowPlayingStrip and CircularProgressArtwork
// (reader/ui/ReaderViewBottomBar.kt, github.com/msasikanth/twine, GPL-3.0):
// the mini-player docked on top of the reader's action pill — artwork in a
// progress ring, a marquee "title • artist" label, play/pause and stop, then
// a hairline divider above the actions. Here the artwork is the poet
// portrait; play/pause leads the row so it sits right above the pill's menu
// button and stop sits above the poet; and the strip also shows (without
// progress or stop) when the poem on screen has a recitation that is not
// playing yet.

package net.ganjoorak.app.ui.player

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Height of the strip including its divider; the shell reserves it under content while the strip shows. */
val NowPlayingStripHeight = 61.dp

/**
 * [progress] is null while nothing is loaded (the poem's recitation is only
 * offered): the ring then shows its track alone and there is no stop button.
 * [startInset] pushes the play button in, to line it up over a centred row below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingStrip(
    poetName: String,
    poetImageUrl: String?,
    label: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float?,
    onOpenClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPlayPauseLongClick: (() -> Unit)?,
    onStopClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
) {
    val pill = LocalPillColors.current
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    contentDescription = "باز کردن پخش‌کننده"
                }
                .clickable(onClick = onOpenClick)
                .padding(start = 12.dp + startInset, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StripButton(
                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                label = if (isPlaying) "توقف" else "پخش",
                tint = pill.innerActiveContent,
                background = pill.innerActive,
                onClick = onPlayPauseClick,
                onLongClick = onPlayPauseLongClick,
            )
            ProgressArtwork(poetName, poetImageUrl, progress, isBuffering)
            Text(
                label,
                modifier = Modifier
                    .weight(1f)
                    .then(if (isPlaying) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
                style = MaterialTheme.typography.labelMedium,
                color = pill.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onStopClick != null) {
                StripButton(Icons.Filled.Close, "بستن پخش‌کننده", pill.contentVariant, null, onStopClick, null)
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StripButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    background: Color?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .then(if (background != null) Modifier.background(background) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ProgressArtwork(poetName: String, poetImageUrl: String?, progress: Float?, isBuffering: Boolean) {
    val pill = LocalPillColors.current
    val ringColor = pill.content
    val trackColor = pill.contentVariant.copy(alpha = 0.25f)
    Box(
        Modifier.size(SLOT_SIZE).drawBehind {
            val strokeWidth = RING_STROKE_WIDTH.toPx()
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(trackColor, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            val sweep = (progress ?: 0f).coerceIn(0f, 1f) * 360f
            if (sweep > 0f) {
                drawArc(ringColor, -90f, sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.requiredSize(ARTWORK_SIZE).clip(CircleShape), contentAlignment = Alignment.Center) {
            PoetAvatar(poetName, poetImageUrl, ARTWORK_SIZE, container = pill.innerInactive, content = pill.content)
            if (isBuffering) {
                Box(Modifier.requiredSize(ARTWORK_SIZE).background(SCRIM))
                CircularProgressIndicator(Modifier.requiredSize(14.dp), color = Color.White, strokeWidth = 2.dp)
            }
        }
    }
}

private val SCRIM = Color.Black.copy(alpha = 0.45f)
private val ARTWORK_SIZE: Dp = 28.dp
private val SLOT_SIZE: Dp = 34.dp
private val RING_STROKE_WIDTH: Dp = 2.dp
