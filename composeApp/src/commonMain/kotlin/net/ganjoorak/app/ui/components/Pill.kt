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
// (reader/ui/ReaderViewBottomBar.kt), adapted to this app: the toggle's
// custom min-width/min-height layout and the 72→88dp spring are Twine's
// BottomBarToggleIconButton / BottomBarIconButton, kept verbatim in
// mechanism; the colours come from our own [PillColors] (always dark), the
// icons and labels are ours, the desktop-only tooltip is dropped (our pills
// are phone-only), and the icon is a plain Icon instead of Twine's
// drawBehind painter. One language for every pill in the app: the floating
// nav pill, the unified poem bar, the mini-player.

package net.ganjoorak.app.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

/**
 * The poem bar holds five items on a 360dp phone, so its icon slots are
 * 48dp — the M3 minimum touch target — instead of Twine's 52dp: 4×48 + the
 * 72dp play toggle + 4×8dp gaps + 24dp padding = 320dp of 336dp.
 */
val PillBarSlotWidth = 48.dp

/** Twine's ToggleSpringSpec: the bouncy spring of the active item's width. */
val ToggleSpringSpec = spring<Dp>(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy)

/** The same spring for the active item's background/content colours. */
val ToggleColorSpringSpec = spring<Color>(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy)

/** Twine's PillModeSizeTransform: the spring for a pill growing/shrinking around its content (the selected destination gaining its label). */
val PillSizeSpringSpec = spring<IntSize>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)

/**
 * Twine's PillIconButton: a plain icon in a pill row — a 20dp icon in a
 * [minWidth] slot with [verticalPadding] above and below, tinted with the
 * pill's variant content colour (or [tint]). No background of its own; it
 * sits directly on the pill container.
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
    Box(
        modifier = modifier
            .padding(vertical = verticalPadding)
            .layout { measurable, constraints ->
                val minWidthPx = minWidth.roundToPx().coerceAtLeast(constraints.minWidth)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = minWidthPx,
                        maxWidth = maxOf(constraints.maxWidth, minWidthPx),
                    ),
                )
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            }
            .clip(PillShape)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: pill.contentVariant, modifier = Modifier.size(20.dp))
    }
}

/**
 * Any content in a pill icon slot — the poet portrait in the poem bar.
 * Same geometry as [PillIconButton], the caller draws the content.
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
            .padding(vertical = verticalPadding)
            .layout { measurable, constraints ->
                val minWidthPx = minWidth.roundToPx().coerceAtLeast(constraints.minWidth)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = minWidthPx,
                        maxWidth = maxOf(constraints.maxWidth, minWidthPx),
                    ),
                )
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            }
            .clip(PillShape)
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

/**
 * Twine's BottomBarToggleIconButton: THE active item of a pill. Its width
 * springs between [inactiveWidth] (72dp) and [activeWidth] (88dp) and its
 * background lerps between the inactive and active inner pills, both on the
 * same bouncy spring; the icon is 20dp and the pill is at least 40dp tall.
 * The play capsule is the fixed-active form (like Twine's watch button in
 * the video pill): always [active], so it always reads as the primary
 * action. Long-press is supported for the play capsule (opens the
 * recitation list); plain tap otherwise.
 */
@Composable
fun PillToggleButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    active: Boolean,
    onLongClick: (() -> Unit)? = null,
    activeWidth: Dp = 88.dp,
    inactiveWidth: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    val pill = LocalPillColors.current
    val transition = updateTransition(active, label = "pillToggle")
    val width by transition.animateDp(transitionSpec = { ToggleSpringSpec }) { if (it) activeWidth else inactiveWidth }
    val verticalPadding by transition.animateDp(transitionSpec = { ToggleSpringSpec }) { if (it) 8.dp else 12.dp }
    val background by transition.animateColor(transitionSpec = { ToggleColorSpringSpec }) { if (it) pill.innerActive else pill.innerInactive }
    val contentColor by transition.animateColor(transitionSpec = { ToggleColorSpringSpec }) { if (it) pill.innerActiveContent else pill.content }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .layout { measurable, constraints ->
                val vPadPx = verticalPadding.roundToPx()
                val minHeightPx = 40.dp.roundToPx()
                val targetHeight = (constraints.maxHeight - vPadPx * 2).coerceAtLeast(minHeightPx)
                val minWidthPx = width.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = minWidthPx,
                        maxWidth = maxOf(constraints.maxWidth, minWidthPx),
                        minHeight = targetHeight,
                        maxHeight = targetHeight,
                    ),
                )
                val layoutHeight = maxOf(constraints.maxHeight, placeable.height + vPadPx * 2)
                layout(placeable.width, layoutHeight) {
                    placeable.placeRelative(0, (layoutHeight - placeable.height) / 2)
                }
            }
            .clip(PillShape)
            .background(background)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable { onClick() }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
    }
}
