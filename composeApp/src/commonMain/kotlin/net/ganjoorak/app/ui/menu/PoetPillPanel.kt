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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Poet and book/section path, shown inside the bottom pill like the player. */
@OptIn(ExperimentalLayoutApi::class)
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
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PoetAvatar(
                poem.poetName,
                poem.poetImageUrl,
                48.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .then(if (openPoet != null) Modifier.clickable(onClick = openPoet) else Modifier),
                container = pill.innerInactive,
                content = pill.content,
            )
            FlowRow(
                Modifier.weight(1f),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    poem.poetName,
                    style = MaterialTheme.typography.titleLarge,
                    color = pill.content,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .then(if (openPoet != null) Modifier.clickable(onClick = openPoet) else Modifier)
                        .padding(vertical = 4.dp),
                )
                trail.forEach { crumb ->
                    val open = categoryClick(crumb)
                    Text(
                        " \u200E\u00BB\u200E ",
                        style = MaterialTheme.typography.titleMedium,
                        color = pill.contentVariant,
                    )
                    Text(
                        crumb.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (open != null) pill.content else pill.contentVariant,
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

