package net.ganjoorak.app.ui.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.theme.LocalPillColors

/** Poet, book/section path and descriptions, shown inside the bottom pill like the player. */
@Composable
fun PoetPillPanel(
    poem: Poem,
    onOpenPoet: ((String) -> Unit)?,
    onOpenCategory: ((Int) -> Unit)?,
    onClose: () -> Unit,
) {
    val pill = LocalPillColors.current
    val graph = AppGraph.instance
    var poetBio by remember(poem.ref.key) { mutableStateOf<String?>(null) }
    var bookBio by remember(poem.ref.key) { mutableStateOf<String?>(null) }
    // The breadcrumb trail starts with the poet root; the book is the first category under it.
    val trail = poem.breadcrumbs.drop(1)
    val book = trail.firstOrNull { it.id > 0 }
    LaunchedEffect(poem.ref.key) {
        poem.poetKey?.let { key ->
            runCatching { graph.repository.poet(key).poet.description }.getOrNull()?.let { poetBio = it.trim().ifEmpty { null } }
        }
        book?.let { b ->
            runCatching { graph.repository.category(b.id).description }.getOrNull()?.let { bookBio = it.trim().ifEmpty { null } }
        }
    }
    val maxHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.6f
    val openPoet = poem.poetKey?.let { key -> onOpenPoet?.let { { onClose(); it(key) } } }
    val categoryClick: (CategoryRef) -> (() -> Unit)? = { crumb ->
        if (onOpenCategory != null && poem.source == PoetSource.Ganjoor && crumb.id > 0) ({ onClose(); onOpenCategory(crumb.id) }) else null
    }

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .then(if (openPoet != null) Modifier.clickable(onClick = openPoet) else Modifier)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PoetAvatar(poem.poetName, poem.poetImageUrl, 48.dp, container = pill.innerInactive, content = pill.content)
            Text(
                poem.poetName,
                style = MaterialTheme.typography.titleLarge,
                color = pill.content,
            )
        }
        if (trail.isNotEmpty()) {
            Column {
                trail.forEach { crumb ->
                    val open = categoryClick(crumb)
                    Text(
                        crumb.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (open != null) pill.content else pill.contentVariant,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .then(if (open != null) Modifier.clickable(onClick = open) else Modifier)
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }
        poetBio?.let { PanelText(it) }
        bookBio?.takeIf { it != poetBio }?.let { text ->
            Column {
                book?.let {
                    Text(
                        "دربارهٔ ${it.title}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pill.contentVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                PanelText(text)
            }
        }
    }
}

@Composable
private fun PanelText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalPillColors.current.content,
        textAlign = TextAlign.Justify,
    )
}
