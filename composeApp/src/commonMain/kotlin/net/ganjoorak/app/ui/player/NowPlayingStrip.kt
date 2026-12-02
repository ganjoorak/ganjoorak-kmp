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
// the reciter's name docked on top of the reader's action pill, with a
// hairline that fills with progress. Play/pause lives in the pill row under
// it; this strip is only the author. Tapping it opens the player. Stop shows
// while a recitation is loaded. The strip also shows when the poem on screen
// has a recitation that is not playing yet.

package net.ganjoorak.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
val NowPlayingStripHeight = 45.dp

private val StripButtonSize = 32.dp

/**
 * The reciter's name on top of the pill. [progress] is null while nothing is
 * loaded (the poem's recitation is only offered): the hairline is then a
 * plain divider. [expanded] only changes the click label — the row is the
 * same one the player grows out of.
 */
@Composable
fun NowPlayingStrip(
    label: String,
    isPlaying: Boolean,
    progress: Float?,
    expanded: Boolean,
    onClick: () -> Unit,
    onStopClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val pill = LocalPillColors.current
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = if (expanded) "جمع کردن پخش‌کننده" else "باز کردن پخش‌کننده"
                }
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
        ) {
            Text(
                label,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp)
                    .align(Alignment.Center)
                    .then(if (isPlaying) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
                style = MaterialTheme.typography.labelLarge,
                color = pill.content,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onStopClick != null) {
                Box(Modifier.align(Alignment.CenterEnd)) {
                    StripButton(Icons.Filled.Close, "بستن پخش‌کننده", pill.contentVariant, null, onStopClick)
                }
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

@Composable
private fun StripButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    background: Color?,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(StripButtonSize)
            .clip(CircleShape)
            .then(if (background != null) Modifier.background(background) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
