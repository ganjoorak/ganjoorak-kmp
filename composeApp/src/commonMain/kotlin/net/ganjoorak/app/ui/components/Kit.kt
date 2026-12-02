package net.ganjoorak.app.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.graphics.shapes.Morph
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.account.StoryPerson
import net.ganjoorak.app.ui.theme.MotionTokens
import net.ganjoorak.app.util.toPersianDigits

/** What every screen can ask of the shell: search and, when present, the stories viewer. */
class AppActions(
    val openMenu: () -> Unit = {},
    val openSearch: () -> Unit,
    val openStories: (List<StoryPerson>, Int) -> Unit = { _, _ -> },
)

val LocalAppActions = staticCompositionLocalOf { AppActions(openSearch = {}) }

/** A round tonal icon button that floats over content; [active] fills it with the primary colour. */
@Composable
fun FloatingIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (active) colors.primary else colors.surfaceContainerHigh, MotionTokens.fast())
    val content by animateColorAsState(if (active) colors.onPrimary else colors.onSurfaceVariant, MotionTokens.fast())
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
        }
    }
}

/** A pill-shaped single-choice switch, like the feed's «همه / علاقه‌مندی‌ها». */
@Composable
fun <T> SegmentedSwitch(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleGroup(options, selected, label, onSelect, modifier, count = { null })
}

/**
 * Minimal text tabs across the full width: the selected label is bold, with a short bar
 * under it that slides between tabs, over a hairline. The feed's top switch.
 */
@Composable
fun <T> UnderlineTabs(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val index = options.indexOf(selected).coerceAtLeast(0)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(tabWidth * index, MotionTokens.fast())
        Row(Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val active = option == selected
                val content by animateColorAsState(if (active) colors.onSurface else colors.onSurfaceVariant, MotionTokens.fast())
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .selectable(selected = active, role = Role.Tab, onClick = { if (!active) onSelect(option) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(option),
                        color = content,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .padding(horizontal = tabWidth * 0.2f)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(colors.onSurface),
        )
    }
}

/** Page tabs: the same pill group as [SegmentedSwitch], where each tab may carry a small count. */
@Composable
fun <T> AppTabs(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    count: (T) -> Int? = { null },
) {
    ToggleGroup(options, selected, label, onSelect, modifier, count)
}

@Composable
private fun <T> ToggleGroup(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    count: (T) -> Int?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            val background by animateColorAsState(if (active) colors.primary else Color.Transparent, MotionTokens.fast())
            val content by animateColorAsState(if (active) colors.onPrimary else colors.onSurfaceVariant, MotionTokens.fast())
            Row(
                Modifier
                    .height(36.dp)
                    .defaultMinSize(minWidth = 56.dp)
                    .clip(CircleShape)
                    .background(background)
                    .selectable(selected = active, role = Role.Tab, onClick = { if (!active) onSelect(option) })
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Text(label(option), color = content, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                count(option)?.takeIf { it > 0 }?.let {
                    Text(it.toPersianDigits(), color = content.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** A filter chip; the active one is filled with the primary colour and shows a check. */
@Composable
fun TopicChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (active) colors.primary else Color.Transparent, MotionTokens.fast())
    val content by animateColorAsState(if (active) colors.onPrimary else colors.onSurfaceVariant, MotionTokens.fast())
    val border by animateColorAsState(if (active) colors.primary else colors.outlineVariant, MotionTokens.fast())
    Row(
        modifier
            .height(36.dp)
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, border, MaterialTheme.shapes.small)
            .background(background)
            .selectable(selected = active, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (active) Icon(Icons.Filled.Check, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        Text(label, color = content, style = textStyle, maxLines = 1)
    }
}

/** A filled card on [color]; every card in the app goes through this so they share shape and tone. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, contentColor = contentColor, border = border) {
            content()
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, contentColor = contentColor, border = border) { content() }
    }
}

/** A list row: leading visual, title with a muted line, trailing slot; its ripple is rounded. */
@Composable
fun AppRow(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    // The cap goes first: a caller's fillMaxWidth would otherwise force the row past it.
    Row(
        Modifier
            .widthIn(max = 720.dp)
            .then(modifier)
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.large)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            if (meta != null) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
        if (trailing != null) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                trailing()
            }
        }
    }
}

/** An icon on a tonal circle, the leading visual of rows and empty states. */
@Composable
fun TonalIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Box(modifier.size(size).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

/** Play buttons on the wide desktop layout: round while paused, a squircle while playing, squeezed while pressed. */
@Composable
fun playButtonShape(playing: Boolean, pressed: Boolean = false): Shape {
    val percent by animateFloatAsState(
        targetValue = when {
            pressed -> 22f
            playing -> 32f
            else -> 50f
        },
        animationSpec = MotionTokens.fast(),
    )
    return RoundedCornerShape(percent.roundToInt().coerceIn(0, 50))
}

/**
 * Draws a play button's backdrop: a circle while paused that morphs into a nine sided cookie
 * while playing, turning slowly (one turn in six seconds) for as long as it plays. The icon
 * and the touch target stay put; only the backdrop moves.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.playButtonBackground(playing: Boolean, color: Color): Modifier {
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val progress = animateFloatAsState(if (playing) 1f else 0f, MotionTokens.spatial(), label = "playButtonMorph")
    val angle = if (playing) {
        rememberInfiniteTransition(label = "playButtonTurn").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
            label = "playButtonAngle",
        )
    } else {
        null
    }
    return drawWithCache {
        val path = Path()
        onDrawBehind {
            path.rewind()
            val s = size.minDimension
            var first = true
            morph.forEachCubic(progress.value.coerceIn(0f, 1f)) { c ->
                if (first) {
                    path.moveTo(c.anchor0X * s, c.anchor0Y * s)
                    first = false
                }
                path.cubicTo(c.control0X * s, c.control0Y * s, c.control1X * s, c.control1Y * s, c.anchor1X * s, c.anchor1Y * s)
            }
            path.close()
            rotate(angle?.value ?: 0f) { drawPath(path, color) }
        }
    }
}

/** The app's search input: a filled pill with a search icon and a clear button. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) { Icon(Icons.Filled.Clear, contentDescription = "پاک کردن") }
            }
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedContainerColor = colors.surfaceContainerHigh,
            disabledContainerColor = colors.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}
