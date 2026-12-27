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

// The pill language of Twine's ReaderActionPill
// (reader/ui/ReaderViewBottomBar.kt), adapted to this app: the icon slot's
// custom min-width layout is Twine's BottomBarIconButton, kept verbatim in
// mechanism; the colours come from our own [PillColors] (always dark), the
// icons and labels are ours, the desktop-only tooltip is dropped (our pills
// are phone-only), and the icon is a plain Icon instead of Twine's
// drawBehind painter.

package net.ganjoorak.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Twine's PillShape: the stadium shape of a single-row pill. */
val PillShape = RoundedCornerShape(50)

/** Twine's ReaderActionsPanelShape: the outer panel of a multi-row pill bar. */
val PillPanelShape = RoundedCornerShape(36.dp)

/** Twine's BottomBarHeight: every pill row is 64dp tall. */
val PillBarHeight = 64.dp

/** Twine's IconSlotWidth: the minimum slot of a plain icon button in a pill. */
val PillIconSlotWidth = 52.dp

/** Icon slots in the phone pill: Twine's 52dp. */
val PillBarSlotWidth = PillIconSlotWidth

/** Twine's PillModeSizeTransform: the spring for a pill growing/shrinking around its content (the selected destination gaining its label). */
val PillSizeSpringSpec = spring<IntSize>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)

/** The round touch target inside a pill slot: a circle, however wide the slot. */
val PillButtonSize = 44.dp

/**
 * Twine's PillIconButton: a plain icon in a pill row — a 24dp icon in a
 * [minWidth] slot, tinted with the pill's variant content colour (or [tint]).
 * No background of its own; it sits directly on the pill container, and its
 * press ripple is a [PillButtonSize] circle centred in the slot.
 */
@Composable
fun PillIconButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color? = null,
    minWidth: Dp = PillIconSlotWidth,
    verticalPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    val pill = LocalPillColors.current
    PillItemButton(onClick, label, minWidth, verticalPadding, modifier) {
        Icon(icon, contentDescription = null, tint = tint ?: pill.contentVariant, modifier = Modifier.size(24.dp))
    }
}

/**
 * Any content in a pill icon slot — the poet portrait in the poem bar.
 * Same geometry as [PillIconButton], the caller draws the content.
 * [verticalPadding] is measured from a 24dp icon, as in Twine, so the slot
 * keeps its height while the circle reaches past the icon.
 */
@Composable
fun PillItemButton(
    onClick: () -> Unit,
    description: String,
    minWidth: Dp = PillIconSlotWidth,
    verticalPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .padding(vertical = (verticalPadding - (PillButtonSize - 24.dp) / 2).coerceAtLeast(0.dp))
            .layout { measurable, constraints ->
                // Never report a size outside the incoming constraints: a slot
                // that forces itself wider than the row crashes measurement
                // on a narrow phone (min width > max width).
                val minWidthPx = minWidth.roundToPx()
                    .coerceAtLeast(constraints.minWidth)
                    .coerceAtMost(constraints.maxWidth)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = minWidthPx,
                        maxWidth = maxOf(constraints.maxWidth, minWidthPx),
                    ),
                )
                val width = placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth)
                val height = placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(width, height) { placeable.placeRelative(0, 0) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(PillButtonSize)
                .clip(CircleShape)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
