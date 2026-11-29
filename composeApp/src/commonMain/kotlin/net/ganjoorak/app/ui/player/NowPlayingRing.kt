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

// The artwork of Twine's pill mini-player (CircularProgressArtwork in
// reader/ui/ReaderViewBottomBar.kt, github.com/msasikanth/twine, GPL-3.0):
// the cover in a circle with a progress ring around it, a scrim and a spinner
// while buffering. Here the cover is the poet portrait. Tap opens the full
// player; long-press stops playback (Twine's NowPlayingChip gesture).

package net.ganjoorak.app.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.theme.LocalPillColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingRing(
    player: PlayerController,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    artworkSize: Dp = DefaultArtworkSize,
    slotSize: Dp = DefaultSlotSize,
    interactive: Boolean = true,
    ringColor: Color? = null,
) {
    val state by player.state.collectAsState()
    val pill = LocalPillColors.current
    val haptic = LocalHapticFeedback.current
    val arcColor = ringColor ?: pill.content
    val trackColor = pill.contentVariant.copy(alpha = RING_TRACK_ALPHA)
    val openLabel = "باز کردن پخش‌کننده"
    val stopLabel = "توقف خوانش"

    Box(
        modifier = modifier.size(slotSize).drawBehind {
            val strokeWidth = RING_STROKE_WIDTH.toPx()
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            val progress =
                if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
            if (progress > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .requiredSize(artworkSize)
                .clip(CircleShape)
                .then(
                    if (interactive) {
                        Modifier
                            .combinedClickable(
                                onClick = onOpen,
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    player.stop()
                                },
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
            PoetAvatar(state.poetName, state.poetImageUrl, artworkSize)
            if (state.isBuffering) {
                Box(Modifier.requiredSize(artworkSize).background(SCRIM))
                CircularProgressIndicator(
                    modifier = Modifier.requiredSize(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

private val SCRIM = Color.Black.copy(alpha = 0.45f)
private val DefaultArtworkSize = 36.dp
private val DefaultSlotSize = 42.dp
private val RING_STROKE_WIDTH = 2.dp
private const val RING_TRACK_ALPHA = 0.3f
