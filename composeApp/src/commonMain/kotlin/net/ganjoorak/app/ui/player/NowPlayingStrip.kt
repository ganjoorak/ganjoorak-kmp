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

// Based on Twine's DockedNowPlayingStrip
// (reader/ui/ReaderViewBottomBar.kt, github.com/msasikanth/twine, GPL-3.0):
// the mini-player docked on top of the reader's action pill, trimmed down to
// play/pause, the reciter's name and a hairline that fills with progress.
// Play/pause leads the row so it sits right above the pill's menu button;
// stop only shows while a recitation is loaded. The strip also shows when the
// poem on screen has a recitation that is not playing yet.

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Height of the strip including its hairline; the shell reserves it under content while the strip shows. */
val NowPlayingStripHeight = 53.dp

private val StripButtonSize = 36.dp

/**
 * [progress] is null while nothing is loaded (the poem's recitation is only
 * offered): the hairline is then a plain divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingStrip(
    label: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float?,
    onOpenClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPlayPauseLongClick: (() -> Unit)?,
    onStopClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    playButtonModifier: Modifier = Modifier,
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StripButton(
                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                label = if (isPlaying) "توقف" else "پخش",
                tint = pill.innerActiveContent,
                background = pill.innerActive,
                busy = isBuffering,
                onClick = onPlayPauseClick,
                onLongClick = onPlayPauseLongClick,
                modifier = playButtonModifier,
            )
            Text(
                label,
                modifier = Modifier
                    .weight(1f)
                    .then(if (isPlaying) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
                style = MaterialTheme.typography.labelLarge,
                color = pill.content,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onStopClick != null) {
                StripButton(Icons.Filled.Close, "بستن پخش‌کننده", pill.contentVariant, null, false, onStopClick, null)
            } else {
                Spacer(Modifier.size(StripButtonSize))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(1.dp)
                .background(pill.border),
        ) {
            if (progress != null) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(pill.content),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StripButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    background: Color?,
    busy: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(StripButtonSize)
            .clip(CircleShape)
            .then(if (background != null) Modifier.background(background) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), color = tint, strokeWidth = 2.dp)
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}
