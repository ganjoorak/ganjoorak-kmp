package net.ganjoorak.app.ui.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Poet and book/section path, shown inside the bottom pill like the player. */
@Composable
fun PoetPillPanel(
    poem: Poem,
    onOpenPoet: ((String) -> Unit)?,
    onOpenCategory: ((Int) -> Unit)?,
    onClose: () -> Unit,
) {
    val pill = LocalPillColors.current
    // The breadcrumb trail starts with the poet root; what follows is the book and its sections.
    val trail = poem.breadcrumbs.drop(1)
    val openPoet = poem.poetKey?.let { key -> onOpenPoet?.let { { onClose(); it(key) } } }
    val categoryClick: (CategoryRef) -> (() -> Unit)? = { crumb ->
        if (onOpenCategory != null && poem.source == PoetSource.Ganjoor && crumb.id > 0) ({ onClose(); onOpenCategory(crumb.id) }) else null
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            // Report 6dp less height so the action row below sits closer; the row's own top padding keeps the gap even.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val overlap = 6.dp.roundToPx()
                layout(placeable.width, (placeable.height - overlap).coerceAtLeast(0)) {
                    placeable.placeRelative(0, 0)
                }
            },
            ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PoetAvatar(
                poem.poetName,
                poem.poetImageUrl,
                40.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .then(if (openPoet != null) Modifier.clickable(onClick = openPoet) else Modifier),
                container = pill.innerInactive,
                content = pill.content,
            )
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    poem.poetName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = pill.content,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .then(if (openPoet != null) Modifier.clickable(onClick = openPoet) else Modifier)
                        .padding(vertical = 4.dp),
                )
                trail.forEach { crumb ->
                    val open = categoryClick(crumb)
                    Text(
                        "\u2039",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pill.contentVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Text(
                        crumb.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = pill.content,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .then(if (open != null) Modifier.clickable(onClick = open) else Modifier)
                            .padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

