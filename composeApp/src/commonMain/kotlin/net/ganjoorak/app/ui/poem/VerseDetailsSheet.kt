package net.ganjoorak.app.ui.poem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemBlock
import net.ganjoorak.app.data.Verse
import net.ganjoorak.app.data.account.quoteLineIndex
import net.ganjoorak.app.data.meaningForCouplet
import net.ganjoorak.app.ui.components.AdaptiveSheet
import net.ganjoorak.app.ui.theme.LocalPoemStyle

/** The beyt a tapped mesra belongs to: its lines, their quote-line indices and the couplet's 0-based index. */
data class BeytTarget(val lines: List<String>, val quoteLineIndices: Set<Int>, val pairIndex: Int)

fun Poem.beytFor(verse: Verse): BeytTarget {
    var pair = 0
    for (block in blocks) {
        if (block is PoemBlock.Couplet || block is PoemBlock.Centered) {
            if (block.verses.any { it.order == verse.order }) {
                val lines = block.verses.map { it.text.trim() }.filter { it.isNotEmpty() }
                return BeytTarget(lines, block.verses.mapNotNull { quoteLineIndex(it) }.toSet(), pair)
            }
            pair++
        } else if (block.verses.any { it.order == verse.order }) {
            val lines = block.verses.map { it.text.trim() }.filter { it.isNotEmpty() }
            return BeytTarget(lines, block.verses.mapNotNull { quoteLineIndex(it) }.toSet(), pair)
        } else if (block is PoemBlock.Line) {
            pair++
        }
    }
    return BeytTarget(listOf(verse.text.trim()), setOfNotNull(quoteLineIndex(verse)), 0)
}

/** The website's verse dialog: the beyt, its meaning when Ganjoor has one, and the تکه / کپی / تصویر actions. */
@Composable
fun VerseDetailsSheet(
    poem: Poem,
    beyt: BeytTarget,
    onDismiss: () -> Unit,
    onQuote: () -> Unit,
    onCopy: () -> Unit,
    onShareImage: () -> Unit,
) {
    val graph = AppGraph.instance
    var loading by remember(beyt) { mutableStateOf(true) }
    var meaning by remember(beyt) { mutableStateOf<String?>(null) }
    LaunchedEffect(poem.ref.key, beyt) {
        meaning = meaningForCouplet(graph.repository.coupletMeanings(poem.ref), beyt.lines, beyt.pairIndex)
        loading = false
    }
    val colors = MaterialTheme.colorScheme
    AdaptiveSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerLowest,
        contentColor = colors.onSurface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("بیت", style = MaterialTheme.typography.titleLarge)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                beyt.lines.forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = LocalPoemStyle.current.fontFamily),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("در حال گرفتن معنی بیت…", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            } else if (meaning != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("معنی بیت", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    Text(meaning!!, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Justify)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SheetAction("تکه", Icons.Outlined.FormatQuote, onQuote)
                SheetAction("کپی", Icons.Outlined.ContentCopy, onCopy)
                SheetAction("تصویر", Icons.Filled.Image, onShareImage)
            }
        }
    }
}

@Composable
private fun SheetAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
        Text(label)
    }
}
